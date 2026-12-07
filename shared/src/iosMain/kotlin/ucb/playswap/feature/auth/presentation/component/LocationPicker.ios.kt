package ucb.playswap.feature.auth.presentation.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSObject
import platform.UIKit.UIColor
import platform.WebKit.WKScriptMessage
import platform.WebKit.WKScriptMessageHandlerProtocol
import platform.WebKit.WKUserContentController
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import ucb.playswap.feature.auth.domain.model.GeoLocation

@OptIn(ExperimentalForeignApi::class)
private class IosMapBridge(
    private val onMessage: (String) -> Unit
) : NSObject(),
    WKScriptMessageHandlerProtocol {

    override fun userContentController(
        userContentController: WKUserContentController,
        didReceiveScriptMessage: WKScriptMessage
    ) {

        if (
            didReceiveScriptMessage.name !=
            MAP_BRIDGE_NAME
        ) {
            return
        }

        if (!didReceiveScriptMessage.frameInfo.mainFrame) {
            return
        }

        val message =
            didReceiveScriptMessage.body as? String
                ?: return

        if (message.length > 128) {
            return
        }

        onMessage(message)
    }
}

@OptIn(
    ExperimentalForeignApi::class,
    ExperimentalComposeUiApi::class
)
@Composable
internal actual fun PlatformLocationMap(
    initialLocation: GeoLocation?,
    onLocationSelected: (GeoLocation) -> Unit,
    onStatusChanged: (MapStatus) -> Unit,
    modifier: Modifier
) {

    val palette = currentMapPalette()

    val surfaceColor =
        MaterialTheme.colorScheme.surface

    val currentLocationCallback =
        rememberUpdatedState(onLocationSelected)

    val currentStatusCallback =
        rememberUpdatedState(onStatusChanged)

    key(palette) {

        UIKitView(
            modifier = modifier,

            factory = {

                val configuration =
                    WKWebViewConfiguration()

                val controller =
                    WKUserContentController()

                controller.addScriptMessageHandler(

                    IosMapBridge(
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

                    name = MAP_BRIDGE_NAME
                )

                configuration.userContentController =
                    controller

                configuration.applicationNameForUserAgent =
                    "PlaySwap/1.0 (iOS; ucb.playswap)"

                configuration.preferences
                    .javaScriptCanOpenWindowsAutomatically =
                    false

                WKWebView(
                    frame = CGRectMake(
                        0.0,
                        0.0,
                        0.0,
                        0.0
                    ),
                    configuration = configuration
                ).apply {

                    backgroundColor = UIColor(
                        red = surfaceColor.red.toDouble(),
                        green = surfaceColor.green.toDouble(),
                        blue = surfaceColor.blue.toDouble(),
                        alpha = surfaceColor.alpha.toDouble()
                    )

                    opaque = false

                    scrollView.backgroundColor =
                        backgroundColor

                    allowsBackForwardNavigationGestures =
                        false

                    scrollView.scrollEnabled = false

                    scrollView.bounces = false

                    loadHTMLString(
                        string = buildMapHtml(
                            initialLocation = initialLocation,
                            palette = palette
                        ),
                        baseURL = null
                    )
                }
            },

            onRelease = { webView ->

                webView.stopLoading()

                webView.configuration
                    .userContentController
                    .removeScriptMessageHandlerForName(
                        MAP_BRIDGE_NAME
                    )
            }
        )
    }
}