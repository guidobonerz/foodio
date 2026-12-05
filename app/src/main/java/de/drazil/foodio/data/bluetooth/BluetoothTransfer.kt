package de.drazil.foodio.data.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.util.UUID

/** Ein gekoppeltes Bluetooth-Gerät (Anzeigename + MAC-Adresse). */
data class BluetoothPeer(val name: String, val address: String)

/** Das Zielgerät ist nicht erreichbar oder lauscht nicht (Verbindungsaufbau scheiterte). */
class PeerUnreachableException(cause: Throwable) : IOException("Peer not reachable", cause)

/** Die Gegenseite hat etwas anderes als eine Foodio-Übertragung geschickt. */
class InvalidTransferException(message: String) : IOException(message)

/**
 * Überträgt einen Text (das Teilen-JSON) direkt zwischen zwei Foodio-Geräten
 * über klassisches Bluetooth (RFCOMM). Bewusst nur zwischen **gekoppelten**
 * Geräten: Das spart Gerätesuche und Standort-/Scan-Berechtigung, nötig ist
 * allein `BLUETOOTH_CONNECT`.
 *
 * Ablauf: Der Empfänger lauscht mit [receive], der Sender verbindet sich mit
 * [send]. Auf der Leitung: Kennung, Länge, UTF-8-Daten; der Empfänger quittiert
 * mit einem Byte, damit der Sender die Verbindung nicht schließt, bevor alles
 * angekommen ist.
 */
class BluetoothTransfer(context: Context) {

    private val appContext = context.applicationContext

    private val adapter: BluetoothAdapter?
        get() = appContext.getSystemService(BluetoothManager::class.java)?.adapter

    /** Hat das Gerät überhaupt Bluetooth? */
    val isSupported: Boolean get() = adapter != null

    val isEnabled: Boolean get() = adapter?.isEnabled == true

    fun hasPermission(): Boolean =
        appContext.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Gekoppelte Smartphones/Tablets, alphabetisch; leer ohne
     * Berechtigung/Bluetooth. Lautsprecher, Drucker & Co. werden ausgeblendet –
     * auf ihnen läuft kein Foodio, ein Sendeversuch scheitert nur.
     */
    @SuppressLint("MissingPermission")
    fun pairedDevices(): List<BluetoothPeer> {
        if (!hasPermission()) return emptyList()
        return adapter?.bondedDevices.orEmpty()
            .filter { it.isPhoneLike() }
            .map { BluetoothPeer(name = it.name?.takeIf(String::isNotBlank) ?: it.address, address = it.address) }
            .sortedBy { it.name.lowercase() }
    }

    /**
     * Sendet [payload] an das gekoppelte Gerät [address], das gerade mit
     * [receive] lauscht. Wirft bei Verbindungsfehlern; abbrechbar.
     */
    @SuppressLint("MissingPermission")
    suspend fun send(address: String, payload: String) {
        val socket = requireAdapter().getRemoteDevice(address)
            .createRfcommSocketToServiceRecord(SERVICE_UUID)
        closingOnCancel(socket) {
            socket.use {
                try {
                    it.connect()
                } catch (e: IOException) {
                    throw PeerUnreachableException(e)
                }
                val bytes = payload.toByteArray()
                DataOutputStream(it.outputStream).apply {
                    writeInt(MAGIC)
                    writeInt(bytes.size)
                    write(bytes)
                    flush()
                }
                if (it.inputStream.read() != ACK) throw IOException("Transfer not acknowledged")
            }
        }
    }

    /**
     * Lauscht, bis sich ein gekoppeltes Gerät verbindet, und liefert den
     * empfangenen Text. Wirft bei Verbindungsfehlern oder ungültigen Daten;
     * abbrechbar (beendet das Lauschen).
     */
    @SuppressLint("MissingPermission")
    suspend fun receive(): String {
        val adapter = requireAdapter()
        val closer = Closer()
        return closingOnCancel(closer) {
            closer.use {
                val server = closer.add(adapter.listenUsingRfcommWithServiceRecord(SERVICE_NAME, SERVICE_UUID))
                val socket = closer.add(server.accept())
                server.close()
                val input = DataInputStream(socket.inputStream)
                if (input.readInt() != MAGIC) throw InvalidTransferException("Not a Foodio transfer")
                val size = input.readInt()
                if (size !in 1..MAX_PAYLOAD_BYTES) throw InvalidTransferException("Invalid payload size $size")
                val bytes = ByteArray(size)
                input.readFully(bytes)
                socket.outputStream.apply {
                    write(ACK)
                    flush()
                }
                // Warten, bis der Sender schließt – sonst ginge die Quittung
                // beim eigenen Schließen womöglich verloren.
                runCatching { input.read() }
                bytes.decodeToString()
            }
        }
    }

    /**
     * Smartphone oder Tablet? Telefone melden die Geräteklasse „Phone",
     * Tablets meist „Computer"; reine LE-Geräte haben keine Klasse.
     */
    @SuppressLint("MissingPermission")
    private fun BluetoothDevice.isPhoneLike(): Boolean = when (bluetoothClass?.majorDeviceClass) {
        BluetoothClass.Device.Major.PHONE, BluetoothClass.Device.Major.COMPUTER -> true
        else -> false
    }

    private fun requireAdapter(): BluetoothAdapter {
        val adapter = adapter ?: throw IOException("Bluetooth not supported")
        if (!hasPermission() || !adapter.isEnabled) throw IOException("Bluetooth not available")
        return adapter
    }

    /**
     * Führt die blockierende [block] im IO-Dispatcher aus und schließt
     * [resource], sobald die Coroutine abgebrochen wird – Bluetooth-Sockets
     * reagieren nicht auf Thread-Interrupts, nur auf `close()`.
     */
    private suspend fun <T> closingOnCancel(resource: Closeable, block: () -> T): T = coroutineScope {
        val watcher = launch(Dispatchers.IO, start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                runCatching { resource.close() }
            }
        }
        try {
            withContext(Dispatchers.IO) { block() }
        } finally {
            watcher.cancel()
        }
    }

    /** Sammelt Sockets und schließt alle gemeinsam (auch nachträglich hinzugefügte). */
    private class Closer : Closeable {
        private val resources = mutableListOf<Closeable>()
        private var closed = false

        @Synchronized
        fun <C : Closeable> add(resource: C): C {
            if (closed) {
                runCatching { resource.close() }
                throw IOException("Transfer cancelled")
            }
            resources += resource
            return resource
        }

        @Synchronized
        override fun close() {
            closed = true
            resources.forEach { runCatching { it.close() } }
            resources.clear()
        }
    }

    private companion object {
        const val SERVICE_NAME = "FoodioShare"

        /** Feste Dienst-Kennung, über die sich zwei Foodio-Geräte finden. */
        val SERVICE_UUID: UUID = UUID.fromString("6f0c2f5e-9d1b-4a57-8a3e-f00d10c0de01")

        /** „FDIO" – weist fremde Verbindungen ab. */
        const val MAGIC = 0x4644494F
        const val ACK = 0x06
        const val MAX_PAYLOAD_BYTES = 8 * 1024 * 1024
    }
}
