/*
 * Copyright 2026 bookspirit
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.bookspirit.knowledge.ui.detail

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebChromeClient
import android.webkit.ConsoleMessage
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import java.util.UUID
import java.io.ByteArrayInputStream
import android.graphics.Color as AndroidColor

internal enum class MarkdownWebBlockKind {
    Math,
    Mermaid,
    ;

    companion object {
        fun fromLanguage(language: String?): MarkdownWebBlockKind? =
            when (language?.substringBefore(':')?.trim()?.lowercase()) {
                "math", "latex", "tex" -> Math
                "mermaid", "chart", "diagram" -> Mermaid
                else -> null
            }
    }
}

internal const val MAX_WEB_BLOCK_SOURCE_CHARS = 20_000

/**
 * Renders a single trusted, app-generated document in an isolated WebView.
 *
 * Article text is passed as JSON string data (never interpolated as markup). Network loads,
 * file access, and content access are disabled; requests are served from a strict bundled
 * asset allowlist under a synthetic HTTPS origin. Nothing is sent to a rendering service.
 */

@SuppressLint("SetJavaScriptEnabled")
@Suppress("DEPRECATION") // Explicitly disable the legacy file-origin escape hatches on all supported WebViews.
@Composable
internal fun MarkdownWebBlock(
    kind: MarkdownWebBlockKind,
    source: String,
    textScale: Float,
    modifier: Modifier = Modifier,
    testTag: String = "markdown_web_block",
    onRenderResult: (Boolean) -> Unit = {},
    onDiagnostic: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val dark = androidx.compose.material3.MaterialTheme.colorScheme.background.luminance() < 0.5f
    val key = remember(kind, source, textScale, dark) { "block-${UUID.randomUUID()}" }
    var heightPx by remember(key) { mutableFloatStateOf(MIN_HEIGHT_PX.toFloat()) }
    val heightDp = heightPx.coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP).dp
    val document = remember(key) {
        MarkdownWebBlockHtml.create(
            kind = kind,
            source = source,
            textScale = textScale,
            dark = dark,
            renderId = key,
        )
    }
    val reportResult by rememberUpdatedState { renderId: String, success: Boolean, pixels: Float ->
        if (renderId == key) {
            heightPx = pixels.coerceIn(MIN_HEIGHT_PX.toFloat(), MAX_HEIGHT_PX.toFloat())
            onRenderResult(success)
        }
    }
    val currentDocument by rememberUpdatedState(document)

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp)
            .testTag(testTag),
        factory = {
            WebView(context).apply {
                setBackgroundColor(AndroidColor.TRANSPARENT)
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                overScrollMode = WebView.OVER_SCROLL_NEVER
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.allowFileAccessFromFileURLs = false
                settings.allowUniversalAccessFromFileURLs = false
                settings.blockNetworkLoads = true
                settings.javaScriptCanOpenWindowsAutomatically = false
                settings.setSupportMultipleWindows(false)
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                        onDiagnostic(consoleMessage.message())
                        return true
                    }
                }
                addJavascriptInterface(
                    MarkdownRenderBridge { id, success, pixels -> reportResult(id, success, pixels) },
                    "KnowledgeRenderer",
                )
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView,
                        request: WebResourceRequest,
                    ): WebResourceResponse? {
                        val uri = request.url
                        if (request.isForMainFrame && uri.scheme == "https" &&
                            uri.host == "appassets.androidplatform.net" && uri.path == "/rendering/block.html"
                        ) {
                            return WebResourceResponse("text/html", "UTF-8", ByteArrayInputStream(currentDocument.toByteArray(Charsets.UTF_8)))
                        }
                        val path = uri.path.orEmpty().removePrefix("/rendering/")
                        val allowed = request.method == "GET" && uri.scheme == "https" &&
                            uri.host == "appassets.androidplatform.net" &&
                            uri.path.orEmpty().startsWith("/rendering/") &&
                            (path in setOf("katex/katex.min.js", "katex/katex.min.css", "mermaid/mermaid.tiny.js") ||
                                path.matches(Regex("katex/fonts/[A-Za-z0-9_-]+\\.woff2")))
                        if (allowed) {
                            val mime = when {
                                path.endsWith(".js") -> "application/javascript"
                                path.endsWith(".css") -> "text/css"
                                else -> "font/woff2"
                            }
                            runCatching {
                                return WebResourceResponse(mime, "UTF-8", context.assets.open("rendering/$path"))
                            }
                        }
                        return WebResourceResponse("text/plain", "UTF-8", 403, "Blocked", emptyMap(), ByteArrayInputStream(byteArrayOf()))
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest,
                    ): Boolean = true
                }
                tag = key
                loadUrl("${ASSET_BASE_URL}block.html?id=$key")
            }
        },
        update = { webView ->
            if (webView.tag != key) {
                webView.tag = key
                webView.loadUrl("${ASSET_BASE_URL}block.html?id=$key")
            }
        },
        onRelease = {
            it.stopLoading()
            it.destroy()
        },
    )
}

internal object MarkdownWebBlockHtml {
    fun create(
        kind: MarkdownWebBlockKind,
        source: String,
        textScale: Float,
        dark: Boolean,
        renderId: String = "render",
    ): String {
        val encodedSource = quoteForInlineScript(source)
        val encodedId = quoteForInlineScript(renderId)
        val textColor = if (dark) "#f2f2f2" else "#202124"
        val background = if (dark) "#252525" else "#f4f5f6"
        val fontSize = (16f * textScale.coerceIn(0.7f, 2f)).toInt()
        val rendererScript = when (kind) {
            MarkdownWebBlockKind.Math -> """
                <link rel="stylesheet" href="katex/katex.min.css">
                <script src="katex/katex.min.js"></script>
                <script>
                  window.renderBlock = function() {
                    var target = document.getElementById("render");
                    try {
                      katex.render($encodedSource, target, {
                        displayMode: true,
                        throwOnError: true,
                        strict: "ignore",
                        trust: false,
                        output: "htmlAndMathml"
                      });
                    } catch (e) {
                      target.textContent = $encodedSource;
                      target.className = "fallback";
                    }
                  };
                </script>
            """.trimIndent()
            MarkdownWebBlockKind.Mermaid -> """
                <script src="mermaid/mermaid.tiny.js"></script>
                <script>
                  mermaid.initialize({
                    startOnLoad: false,
                    securityLevel: "strict",
                    theme: "${if (dark) "dark" else "default"}",
                    maxTextSize: 20000,
                    maxEdges: 500,
                    themeVariables: { fontSize: "${fontSize}px" },
                    flowchart: { htmlLabels: false },
                    suppressErrorRendering: true
                  });
                  window.renderBlock = async function() {
                    var target = document.getElementById("render");
                    try {
                      var result = await mermaid.render($encodedId, $encodedSource);
                      target.innerHTML = result.svg;
                    } catch (e) {
                      target.textContent = $encodedSource;
                      target.className = "fallback";
                    }
                  };
                </script>
            """.trimIndent()
        }
        return """
            <!doctype html>
            <html>
              <head>
                <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=3">
                <meta charset="utf-8">
                <meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'unsafe-inline' https://appassets.androidplatform.net; style-src 'unsafe-inline' https://appassets.androidplatform.net; font-src https://appassets.androidplatform.net; img-src 'none'; connect-src 'none'; frame-src 'none'; base-uri 'none'; form-action 'none'">
                <style>
                  * { box-sizing: border-box; }
                  html, body { margin: 0; padding: 0; background: transparent; color: $textColor; }
                  body { font-size: ${fontSize}px; font-family: sans-serif; }
                  #render {
                    display: block;
                    width: 100%;
                    min-height: 40px;
                    padding: 12px;
                    overflow: auto;
                    background: $background;
                    border-radius: 8px;
                  }
                  #render .katex-display { margin: 0.35em 0; overflow-x: auto; overflow-y: hidden; }
                  #render svg { max-width: 100%; height: auto; }
                  #render.fallback { white-space: pre-wrap; overflow-wrap: anywhere; font-family: monospace; }
                </style>
                $rendererScript
              </head>
              <body>
                <div id="render"></div>
                <script>
                  function reportHeight(success) {
                    var h = Math.ceil(document.getElementById("render").getBoundingClientRect().height);
                    KnowledgeRenderer.onRendered($encodedId, success, h);
                  }
                  window.addEventListener("load", function() {
                    Promise.resolve().then(function() {
                      return window.renderBlock();
                    }).then(function() { return document.fonts.ready; }).then(function() {
                      var target = document.getElementById("render");
                      requestAnimationFrame(function() {
                        reportHeight(!target.classList.contains("fallback"));
                      });
                    }).catch(function() {
                      document.getElementById("render").textContent = $encodedSource;
                      document.getElementById("render").className = "fallback";
                      reportHeight(false);
                    });
                  });
                </script>
              </body>
            </html>
        """.trimIndent()
    }

    private fun quoteForInlineScript(value: String): String =
        buildString(value.length + 16) {
            append('"')
            value.forEach { character ->
                when (character) {
                    '"' -> append("\\\"")
                    '\\' -> append("\\\\")
                    '\b' -> append("\\b")
                    '\t' -> append("\\t")
                    '\n' -> append("\\n")
                    '\u000c' -> append("\\f")
                    '\r' -> append("\\r")
                    '<' -> append("\\u003c")
                    '>' -> append("\\u003e")
                    '&' -> append("\\u0026")
                    '\u2028' -> append("\\u2028")
                    '\u2029' -> append("\\u2029")
                    else -> if (character.code < 0x20) {
                        append("\\u")
                        append(character.code.toString(16).padStart(4, '0'))
                    } else {
                        append(character)
                    }
                }
            }
            append('"')
        }
}

private const val ASSET_BASE_URL = "https://appassets.androidplatform.net/rendering/"
private const val MIN_HEIGHT_PX = 60
private const val MAX_HEIGHT_PX = 2400
private const val MIN_HEIGHT_DP = 48f
private const val MAX_HEIGHT_DP = 800f

private class MarkdownRenderBridge(
    private val onRenderResult: (String, Boolean, Float) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onRendered(id: String, success: Boolean, height: Int) {
        mainHandler.post { onRenderResult(id, success, height.toFloat()) }
    }
}
