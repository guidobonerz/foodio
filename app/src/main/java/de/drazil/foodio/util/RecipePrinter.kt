package de.drazil.foodio.util

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient

/**
 * Druckt ein Rezept über das Android-Druck-Framework (der System-Dialog erlaubt
 * u. a. „Als PDF speichern"). Das HTML wird in eine kurzlebige [WebView] geladen
 * und nach dem Laden als [PrintManager]-Auftrag übergeben.
 */
object RecipePrinter {

    // Referenz halten, bis der Druck angestoßen ist (sonst GC vor onPageFinished).
    private var pending: WebView? = null

    fun print(context: Context, jobName: String, html: String) {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
                val adapter = view.createPrintDocumentAdapter(jobName)
                printManager.print(jobName, adapter, PrintAttributes.Builder().build())
                pending = null
            }
        }
        pending = webView
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }
}
