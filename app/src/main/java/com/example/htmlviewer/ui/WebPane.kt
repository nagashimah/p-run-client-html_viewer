package com.example.htmlviewer.ui

import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.htmlviewer.data.CatalogBridge
import com.example.htmlviewer.domain.LocalPaths
import com.example.htmlviewer.domain.ResourceDecision
import com.example.htmlviewer.web.LocalWebClient
import com.example.htmlviewer.web.ViewerHooks
import com.example.htmlviewer.web.configureLocalViewer
import com.example.htmlviewer.web.localChromeClient

class WebController {
    var webView: WebView? = null
        private set
    var canGoBack by mutableStateOf(false)
        private set
    var canGoForward by mutableStateOf(false)
        private set
    var pageTitle by mutableStateOf("")
        private set

    fun attach(view: WebView) {
        webView = view
        updateHistory()
    }

    fun detach(view: WebView) {
        if (webView !== view) return
        webView = null
        canGoBack = false
        canGoForward = false
        pageTitle = ""
    }

    fun updateHistory() {
        val view = webView
        canGoBack = view?.canGoBack() == true
        canGoForward = view?.canGoForward() == true
        val path = view?.url?.let { raw ->
            (LocalPaths.decideResource(raw) as? ResourceDecision.Local)?.path
        }
        if (!path.isNullOrEmpty() && path != "/") {
            val name = path.substringAfterLast('/')
            if (name.isNotEmpty()) pageTitle = name
        }
    }

    fun goBack(): Boolean {
        val view = webView ?: return false
        if (!view.canGoBack()) return false
        view.goBack()
        updateHistory()
        return true
    }

    fun goForward() {
        webView?.goForward()
        updateHistory()
    }

    fun reload() {
        webView?.reload()
    }
}

@Composable
fun LocalHtmlView(
    url: String,
    controller: WebController,
    bridge: CatalogBridge,
    onBlocked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val surfaceColor = MaterialTheme.colorScheme.surface
    val hooks = remember { ViewerHooks() }
    SideEffect {
        hooks.onNavigated = { controller.updateHistory() }
        hooks.onBlocked = onBlocked
    }
    val webView = remember {
        WebView(context).apply {
            configureLocalViewer()
            webViewClient = LocalWebClient(context.contentResolver, bridge, hooks)
            webChromeClient = localChromeClient()
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
    }
    SideEffect {
        webView.setBackgroundColor(surfaceColor.toArgb())
    }
    DisposableEffect(webView) {
        controller.attach(webView)
        onDispose {
            controller.detach(webView)
            webView.destroy()
        }
    }
    LaunchedEffect(url) {
        webView.loadUrl(url)
    }
    AndroidView(
        factory = { webView },
        modifier = modifier.background(surfaceColor),
    )
}
