package com.javedab.motionlab.scenes

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

// A made-up https origin served from the APK's assets, so WebGL may read the painting (a file:// picture
// would taint the canvas). Nothing leaves the phone: the lab has no internet permission.
private const val ORIGIN = "https://scenes.lab/"

/** Option C: Tatmain_Web's renderer.ts with Three.js in a WebView, behind whatever Compose draws above it. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun WebViewScene(scene: WebScene, stats: FrameStats, held: Float?) {
    val context = LocalContext.current
    val view = remember(scene) {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            setBackgroundColor(android.graphics.Color.BLACK)
            addJavascriptInterface(Lab(stats), "lab")
            webViewClient = AssetClient(context.assets)
            val position = "${(scene.focusX * 100).toInt()}% ${(scene.focusY * 100).toInt()}%"
            loadUrl("${ORIGIN}index.html?place=${scene.place}&painting=${scene.portrait}&position=$position" + (held?.let { "&at=$it" } ?: ""))
        }
    }
    AndroidView({ view }, Modifier.fillMaxSize())
    DisposableEffect(view) { onDispose { view.destroy() } }
}

private class Lab(private val stats: FrameStats) {
    @JavascriptInterface
    fun frame(millis: Double) {
        stats.drew(millis.toFloat(), "WebView, Three.js 0.180")
    }
}

private class AssetClient(private val assets: android.content.res.AssetManager) : WebViewClient() {
    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse {
        val url = request.url.toString()
        check(url.startsWith(ORIGIN)) { "The scene page asked for $url, which the lab does not serve" }
        val name = url.removePrefix(ORIGIN).substringBefore('?')
        // The page and night.js sit in webview/, the paintings one folder up beside the scene data.
        val path = if (name.endsWith(".webp")) "web_scenes/$name" else "web_scenes/webview/$name"
        val type = when {
            name.endsWith(".html") -> "text/html"
            name.endsWith(".js") -> "text/javascript"
            name.endsWith(".webp") -> "image/webp"
            else -> error("Unexpected request $url")
        }
        return WebResourceResponse(type, "utf-8", assets.open(path))
    }
}
