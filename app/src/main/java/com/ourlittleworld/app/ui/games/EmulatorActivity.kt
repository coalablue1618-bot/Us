package com.ourlittleworld.app.ui.games

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import com.ourlittleworld.app.ui.theme.OurLittleWorldTheme
import java.io.File
import java.net.URLEncoder

class EmulatorActivity : ComponentActivity() {
    companion object {
        const val EXTRA_ROM_FILE = "rom_file"
        const val EXTRA_GAME_NAME = "game_name"
        const val EXTRA_SYSTEM = "system"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val romFile = intent.getStringExtra(EXTRA_ROM_FILE).orEmpty()
        val gameName = intent.getStringExtra(EXTRA_GAME_NAME).orEmpty()
        val system = intent.getStringExtra(EXTRA_SYSTEM).orEmpty()
        val rom = File(File(filesDir, "roms"), romFile)
        if (romFile.isBlank() || !rom.isFile) { finish(); return }
        setContent {
            OurLittleWorldTheme {
                var loading by remember { mutableStateOf(true) }
                var failed by remember { mutableStateOf(false) }
                Column(Modifier.fillMaxSize().background(Color(0xFF101629))) {
                    Row(Modifier.fillMaxWidth().background(Color(0xFF19233A)).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { finish() }) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Voltar", tint = Color(0xFFD2C2FF))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(gameName, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            Text(system, color = Color(0xFFB9D7FF), style = MaterialTheme.typography.labelSmall)
                        }
                        if (loading) CircularProgressIndicator(Modifier.size(22.dp), color = Color(0xFFD2C2FF), strokeWidth = 2.dp)
                    }
                    if (failed) {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text("Não foi possível carregar o motor de jogo. Confira sua conexão com a internet e tente novamente.", color = Color.White)
                        }
                    } else {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { context ->
                                val assetLoader = WebViewAssetLoader.Builder()
                                    .addPathHandler("/roms/", WebViewAssetLoader.InternalStoragePathHandler(context, File(filesDir, "roms")))
                                    .build()
                                WebView(context).apply {
                                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                                    setLayerType(View.LAYER_TYPE_HARDWARE, null)
                                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
                                    isVerticalScrollBarEnabled = false
                                    isHorizontalScrollBarEnabled = false
                                    overScrollMode = View.OVER_SCROLL_NEVER
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.databaseEnabled = true
                                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                                    settings.setSupportZoom(false)
                                    settings.allowFileAccess = false
                                    settings.mediaPlaybackRequiresUserGesture = true
                                    settings.loadWithOverviewMode = true
                                    settings.useWideViewPort = true
                                    webChromeClient = WebChromeClient()
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                                            assetLoader.shouldInterceptRequest(request.url)
                                        override fun onPageFinished(view: WebView, url: String) { loading = false }
                                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                                            if (request.isForMainFrame) { loading = false; failed = true }
                                        }
                                    }
                                    val encoded = URLEncoder.encode(rom.name, "UTF-8")
                                    val core = when (system) {
                                        "Nintendo DS" -> "desmume"
                                        "Game Boy Advance" -> "gba"
                                        else -> "gb"
                                    }
                                    val html = """
                                        <!doctype html><html><head>
                                        <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
                                        <meta charset="utf-8"><style>
                                        html,body,#game{margin:0;width:100%;height:100%;background:#101629;overflow:hidden}
                                        body{display:flex;align-items:center;justify-content:center}
                                        </style></head><body><div id="game"></div><script>
                                        window.EJS_player='#game';
                                        window.EJS_gameUrl='https://appassets.androidplatform.net/roms/$encoded';
                                        window.EJS_core='$core';
                                        window.EJS_gameName=${gameName.toJsString()};
                                        window.EJS_pathtodata='https://cdn.emulatorjs.org/stable/data/';
                                        window.EJS_startOnLoaded=true;\n                                        window.EJS_browserMode="mobile";
                                        window.EJS_color='#B9D7FF';
                                        window.EJS_backgroundColor='#101629';
                                        </script><script src="https://cdn.emulatorjs.org/stable/data/loader.js"></script></body></html>
                                    """.trimIndent()
                                    loadDataWithBaseURL("https://appassets.androidplatform.net/assets/", html, "text/html", "UTF-8", null)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun String.toJsString(): String = "\"" + replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ") + "\""
