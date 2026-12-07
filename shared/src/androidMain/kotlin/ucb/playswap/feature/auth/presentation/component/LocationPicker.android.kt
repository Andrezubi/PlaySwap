package ucb.playswap.feature.auth.presentation.component

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import ucb.playswap.feature.auth.domain.model.GeoLocation

private class AndroidMapBridge(
    private val webView: WebView,
    private val onMessage: (String) -> Unit
) {

    @JavascriptInterface
    fun send(message: String) {

        if (message.length > 128) {
            return
        }

        webView.post {

            onMessage(message)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal actual fun PlatformLocationMap(
    initialLocation: GeoLocation?,
    onLocationSelected: (GeoLocation) -> Unit,
    onStatusChanged: (MapStatus) -> Unit,
    modifier: Modifier
) {

    val palette = currentMapPalette()

    val backgroundColor =
        MaterialTheme.colorScheme.surface.toArgb()

    val currentLocationCallback =
        rememberUpdatedState(onLocationSelected)

    val currentStatusCallback =
        rememberUpdatedState(onStatusChanged)

    key(palette) {

        AndroidView(
            modifier = modifier,

            factory = { context ->

                WebView(context).apply {

                    setBackgroundColor(backgroundColor)

                    settings.apply {

                        javaScriptEnabled = true

                        domStorageEnabled = true

                        allowFileAccess = false

                        allowContentAccess = false

                        mixedContentMode =
                            WebSettings.MIXED_CONTENT_NEVER_ALLOW

                        javaScriptCanOpenWindowsAutomatically =
                            false

                        setSupportMultipleWindows(false)

                        builtInZoomControls = false

                        displayZoomControls = false

                        cacheMode =
                            WebSettings.LOAD_DEFAULT

                        userAgentString =
                            userAgentString +
                                    " PlaySwap/1.0 (Android; ucb.playswap)"
                    }

                    webViewClient =
                        object : WebViewClient() {

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {

                                return true
                            }
                        }

                    addJavascriptInterface(

                        AndroidMapBridge(
                            webView = this,
                            onMessage = { message ->

                                handleMapMessage(
                                    message = message,
                                    onLocationSelected = {

                                        currentLocationCallback
                                            .value(it)
                                    },
                                    onStatusChanged = {

                                        currentStatusCallback
                                            .value(it)
                                    }
                                )
                            }
                        ),

                        MAP_BRIDGE_NAME
                    )

                    loadDataWithBaseURL(
                        null,
                        buildMapHtml(
                            initialLocation = initialLocation,
                            palette = palette
                        ),
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            },

            onRelease = { webView ->

                webView.stopLoading()

                webView.removeJavascriptInterface(
                    MAP_BRIDGE_NAME
                )

                webView.destroy()
            }
        )
    }
}