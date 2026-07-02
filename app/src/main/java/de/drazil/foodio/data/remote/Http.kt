package de.drazil.foodio.data.remote

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Ein gemeinsamer [OkHttpClient] für alle Quellen des Kochportals. OkHttp
 * empfiehlt genau eine Instanz pro App: Verbindungs- und Thread-Pool werden so
 * über alle Quellen geteilt (statt je Quelle eigene Pools anzulegen), und
 * Keep-Alive-Verbindungen werden wiederverwendet.
 */
internal object Http {

    /** Mobiler User-Agent, damit die Seiten wie für ihre eigenen Apps antworten. */
    const val USER_AGENT = "Mozilla/5.0 (Linux; Android 16) Foodio/0.1 (recipe import)"

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}
