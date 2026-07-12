package de.drazil.foodio.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request

/** Jüngstes GitHub-Release des Projekts (für die Update-Prüfung). */
data class LatestRelease(
    /** Versionsnummer ohne führendes „v", z. B. „2.0.7". */
    val version: String,
    /** Release-Seite auf GitHub. */
    val htmlUrl: String,
    /** Direkter Download des APK-Assets, falls vorhanden. */
    val apkUrl: String?,
)

/**
 * Dünner Client für die GitHub-Releases-API (offen, kein API-Key): schlägt das
 * jüngste Release des Foodio-Repositories nach – die Release-Tags (v*) tragen
 * die Versionsnummer, an das Release hängt der Workflow das signierte APK
 * (siehe .github/workflows/release.yml). Gibt `null` zurück, wenn es noch kein
 * Release gibt; wirft bei Netz-/Parse-Fehlern eine [Exception], die die
 * UI-Schicht in eine Fehlermeldung übersetzt.
 */
class AppUpdateApi(
    private val client: OkHttpClient = Http.client,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {

    suspend fun fetchLatest(): LatestRelease? = withContext(Dispatchers.IO) {
        val body = client.newCall(request(LATEST_RELEASE_URL)).execute().use { resp ->
            // Noch kein Release veröffentlicht: die API antwortet mit 404.
            if (resp.code == 404) return@withContext null
            if (!resp.isSuccessful) error("HTTP ${resp.code} für $LATEST_RELEASE_URL")
            resp.body?.string() ?: error("Leere Antwort für $LATEST_RELEASE_URL")
        }
        val root = json.parseToJsonElement(body).jsonObject
        val tag = root["tag_name"]?.jsonPrimitive?.content?.trim()?.takeIf { it.isNotEmpty() }
            ?: return@withContext null
        val htmlUrl = root["html_url"]?.jsonPrimitive?.content ?: return@withContext null
        val apkUrl = root["assets"]?.jsonArray?.firstNotNullOfOrNull { asset ->
            asset.jsonObject["browser_download_url"]?.jsonPrimitive?.content
                ?.takeIf { it.endsWith(".apk", ignoreCase = true) }
        }
        LatestRelease(version = tag.removePrefix("v"), htmlUrl = htmlUrl, apkUrl = apkUrl)
    }

    private fun request(url: String): Request =
        Request.Builder()
            .url(url)
            .header("User-Agent", Http.USER_AGENT)
            .header("Accept", "application/vnd.github+json")
            .build()

    companion object {
        private const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/guidobonerz/foodio/releases/latest"

        /** Führender numerischer Teil einer Version („2.0.7-rc1" → „2.0.7"). */
        private val NUMERIC_VERSION = Regex("""\d+(\.\d+)*""")

        /**
         * True, wenn [latest] eine höhere Version als [current] ist. Verglichen
         * wird komponentenweise numerisch (2.10.0 > 2.9.9); nicht parsebare
         * Versionen gelten nie als neuer.
         */
        fun isNewer(latest: String, current: String): Boolean {
            val latestParts = numericParts(latest) ?: return false
            val currentParts = numericParts(current) ?: return false
            val length = maxOf(latestParts.size, currentParts.size)
            for (i in 0 until length) {
                val l = latestParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (l != c) return l > c
            }
            return false
        }

        private fun numericParts(version: String): List<Int>? =
            NUMERIC_VERSION.find(version.trim().removePrefix("v"))
                ?.value?.split('.')?.map { it.toInt() }
    }
}
