package com.example.htmlviewer.web

import android.annotation.SuppressLint
import android.content.ContentResolver
import android.graphics.Color
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.net.http.SslError
import com.example.htmlviewer.data.CatalogBridge
import com.example.htmlviewer.domain.LocalPaths
import com.example.htmlviewer.domain.NavigationTarget
import com.example.htmlviewer.domain.ResourceDecision
import java.io.ByteArrayInputStream

class ViewerHooks {
    var onNavigated: () -> Unit = {}
    var onBlocked: () -> Unit = {}
}

@SuppressLint("SetJavaScriptEnabled")
fun WebView.configureLocalViewer() {
    settings.apply {
        javaScriptEnabled = true
        javaScriptCanOpenWindowsAutomatically = false
        setSupportMultipleWindows(false)
        allowFileAccess = false
        allowContentAccess = false
        @Suppress("DEPRECATION")
        allowFileAccessFromFileURLs = false
        @Suppress("DEPRECATION")
        allowUniversalAccessFromFileURLs = false
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        domStorageEnabled = true
        safeBrowsingEnabled = false
        cacheMode = WebSettings.LOAD_NO_CACHE
        setSupportZoom(true)
        builtInZoomControls = true
        displayZoomControls = false
        useWideViewPort = true
        loadWithOverviewMode = true
        mediaPlaybackRequiresUserGesture = true
        defaultTextEncodingName = "utf-8"
        setGeolocationEnabled(false)
    }
    CookieManager.getInstance().setAcceptCookie(false)
    setBackgroundColor(Color.WHITE)
}

fun localChromeClient(): WebChromeClient = object : WebChromeClient() {
    override fun onPermissionRequest(request: PermissionRequest?) {
        request?.deny()
    }

    override fun onGeolocationPermissionsShowPrompt(
        origin: String?,
        callback: GeolocationPermissions.Callback?,
    ) {
        callback?.invoke(origin, false, false)
    }

    override fun onCreateWindow(
        view: WebView?,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: android.os.Message?,
    ): Boolean = false
}

/**
 * Serves only files the user opened. Every other URL gets an empty blocked response,
 * so the page cannot reach the network even if a permission is added later.
 */
class LocalWebClient(
    private val resolver: ContentResolver,
    private val bridge: CatalogBridge,
    private val hooks: ViewerHooks,
) : WebViewClient() {
    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest,
    ): WebResourceResponse? {
        val url = request.url?.toString() ?: return blocked()
        return when (val decision = LocalPaths.decideResource(url)) {
            ResourceDecision.PassThrough -> null
            ResourceDecision.Block -> blocked()
            is ResourceDecision.Local -> serve(decision.path)
        }
    }

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        if (!request.isForMainFrame) return false
        val url = request.url?.toString() ?: return true
        val documentPath = view.url?.let { current ->
            (LocalPaths.decideResource(current) as? ResourceDecision.Local)?.path
        } ?: "/"
        return when (LocalPaths.decideNavigation(url, documentPath)) {
            is NavigationTarget.LocalPage, NavigationTarget.InWebView -> false
            NavigationTarget.Blocked -> {
                hooks.onBlocked()
                true
            }
        }
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        hooks.onNavigated()
    }

    override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
        hooks.onNavigated()
    }

    override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
        handler?.cancel()
    }

    private fun serve(path: String): WebResourceResponse {
        val files = bridge.files
        val resolved = LocalPaths.resolveExisting(files.keys, path) ?: return notFound()
        val uri = files[resolved] ?: return notFound()
        val stream = try {
            resolver.openInputStream(uri)
        } catch (_: Exception) {
            null
        } ?: return notFound()
        return WebResourceResponse(LocalPaths.mimeType(resolved), null, stream)
    }

    private fun notFound(): WebResourceResponse {
        val body = """
            <!DOCTYPE html><meta charset="utf-8"><title>見つかりません</title>
            <p>このファイルは、開いたフォルダの中にありません。</p>
        """.trimIndent()
        return WebResourceResponse(
            "text/html",
            "utf-8",
            404,
            "Not Found",
            emptyMap(),
            ByteArrayInputStream(body.toByteArray(Charsets.UTF_8)),
        )
    }

    private fun blocked(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "utf-8",
            403,
            "Blocked",
            emptyMap(),
            ByteArrayInputStream(ByteArray(0)),
        )
    }
}
