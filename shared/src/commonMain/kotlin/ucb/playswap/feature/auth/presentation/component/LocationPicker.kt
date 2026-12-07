package ucb.playswap.feature.auth.presentation.component

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import playswap.shared.generated.resources.*
import ucb.playswap.feature.auth.domain.model.GeoLocation
import kotlin.math.round

private val MapGreen = Color(0xFF00D9A6)

internal enum class MapStatus {
    Loading,
    Ready,
    Error
}

@Composable
internal expect fun PlatformLocationMap(
    initialLocation: GeoLocation?,
    onLocationSelected: (GeoLocation) -> Unit,
    onStatusChanged: (MapStatus) -> Unit,
    modifier: Modifier = Modifier
)

@Composable
fun LocationPicker(
    location: GeoLocation?,
    onLocationChanged: (GeoLocation?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {

    var mapVisible by remember {
        mutableStateOf(false)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement =
            Arrangement.spacedBy(10.dp)
    ) {

        if (location == null) {

            Text(
                text = stringResource(
                    Res.string.register_location_not_selected
                ),
                color = Color(0xFFA3A3C2),
                fontSize = 13.sp
            )

        } else {

            Text(
                text = stringResource(
                    Res.string.register_location_selected
                ),
                color = MapGreen,
                fontSize = 14.sp
            )

            CoordinateText(location)
        }

        OutlinedButton(
            onClick = {
                mapVisible = true
            },
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register.location.open"),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MapGreen
            ),
            shape = RoundedCornerShape(12.dp)
        ) {

            Text(
                text = stringResource(
                    if (location == null) {
                        Res.string.register_map_open
                    } else {
                        Res.string.register_map_change
                    }
                )
            )
        }

        if (location != null) {

            TextButton(
                onClick = {
                    onLocationChanged(null)
                },
                enabled = enabled,
                modifier = Modifier.testTag(
                    "register.location.clear"
                )
            ) {

                Text(
                    text = stringResource(
                        Res.string.register_location_clear
                    ),
                    color = MapGreen
                )
            }
        }
    }

    if (mapVisible && enabled) {

        LocationMapDialog(
            initialLocation = location,

            onDismiss = {
                mapVisible = false
            },

            onConfirm = { selected ->

                onLocationChanged(selected)

                mapVisible = false
            }
        )
    }
}

@Composable
private fun LocationMapDialog(
    initialLocation: GeoLocation?,
    onDismiss: () -> Unit,
    onConfirm: (GeoLocation) -> Unit
) {

    var selectedLocation by remember {
        mutableStateOf(initialLocation)
    }

    var status by remember {
        mutableStateOf(MapStatus.Loading)
    }

    var mapAttempt by remember {
        mutableStateOf(0)
    }

    val uriHandler = LocalUriHandler.current

    // Detect a map that never finishes loading.

    LaunchedEffect(mapAttempt, status) {

        if (status == MapStatus.Loading) {

            delay(30_000)

            if (status == MapStatus.Loading) {
                status = MapStatus.Error
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {

        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF121218)
        ) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {

                Text(
                    text = stringResource(
                        Res.string.register_map_title
                    ),
                    style =
                        MaterialTheme.typography.titleLarge,
                    color = Color.White
                )

                Text(
                    text = stringResource(
                        Res.string.register_map_instructions
                    ),
                    color = Color(0xFFA3A3C2),
                    fontSize = 13.sp
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {

                    if (status != MapStatus.Error) {

                        key(mapAttempt) {

                            PlatformLocationMap(
                                initialLocation =
                                    selectedLocation,

                                onLocationSelected = {

                                    if (it.isValid()) {
                                        selectedLocation = it
                                    }
                                },

                                onStatusChanged = {
                                    status = it
                                },

                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag(
                                        "register.location.map"
                                    )
                            )
                        }
                    }

                    if (status == MapStatus.Loading) {

                        Surface(
                            color = Color(0xFF121218),
                            shape = RoundedCornerShape(12.dp)
                        ) {

                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment =
                                    Alignment.CenterHorizontally
                            ) {

                                CircularProgressIndicator(
                                    color = MapGreen
                                )

                                Spacer(
                                    modifier = Modifier.height(8.dp)
                                )

                                Text(
                                    stringResource(
                                        Res.string.register_map_loading
                                    )
                                )
                            }
                        }
                    }

                    if (status == MapStatus.Error) {

                        Column(
                            horizontalAlignment =
                                Alignment.CenterHorizontally,
                            verticalArrangement =
                                Arrangement.spacedBy(12.dp)
                        ) {

                            Text(
                                text = stringResource(
                                    Res.string.register_map_error
                                ),
                                color = Color.White
                            )

                            OutlinedButton(
                                onClick = {

                                    status = MapStatus.Loading

                                    mapAttempt++
                                }
                            ) {

                                Text(
                                    stringResource(
                                        Res.string.register_retry
                                    )
                                )
                            }
                        }
                    }
                }

                selectedLocation?.let {
                    CoordinateText(it)
                }

                TextButton(
                    onClick = {
                        uriHandler.openUri(
                            "https://www.openstreetmap.org/copyright"
                        )
                    }
                ) {

                    Text(
                        text = "© OpenStreetMap contributors",
                        fontSize = 11.sp,
                        color = MapGreen
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.spacedBy(10.dp)
                ) {

                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {

                        Text(
                            stringResource(
                                Res.string.register_map_cancel
                            )
                        )
                    }

                    Button(
                        onClick = {

                            selectedLocation?.let {
                                onConfirm(it)
                            }
                        },
                        enabled = selectedLocation != null &&
                                status == MapStatus.Ready,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(
                                "register.location.confirm"
                            ),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MapGreen,
                            contentColor = Color.Black
                        )
                    ) {

                        Text(
                            stringResource(
                                Res.string.register_map_confirm
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CoordinateText(
    location: GeoLocation
) {

    Column(
        modifier = Modifier.testTag(
            "register.location.coordinates"
        )
    ) {

        Text(
            text = stringResource(
                Res.string.register_latitude
            ) + ": " + coordinateText(location.latitude),
            color = Color(0xFFA3A3C2),
            fontSize = 12.sp
        )

        Text(
            text = stringResource(
                Res.string.register_longitude
            ) + ": " + coordinateText(location.longitude),
            color = Color(0xFFA3A3C2),
            fontSize = 12.sp
        )
    }
}

private fun coordinateText(
    value: Double
): String {

    return (
            round(value * 10_000_000.0) /
                    10_000_000.0
            ).toString()
}