package ucb.playswap.feature.auth.presentation.component

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import playswap.shared.generated.resources.*
import edu.ucb.ds.components.buttons.PrimaryButton
import ucb.playswap.core.theme.PlaySwapSpacing
import ucb.playswap.feature.auth.domain.model.GeoLocation
import kotlin.math.round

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

    val colors = MaterialTheme.colorScheme

    val typography = MaterialTheme.typography

    var mapVisible by remember {
        mutableStateOf(false)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(
            PlaySwapSpacing.Medium
        )
    ) {

        if (location == null) {

            Text(
                text = stringResource(
                    Res.string.register_location_not_selected
                ),
                style = typography.bodySmall,
                color = colors.onSurfaceVariant
            )

        } else {

            Text(
                text = stringResource(
                    Res.string.register_location_selected
                ),
                style = typography.titleSmall,
                color = colors.secondary
            )

            CoordinateText(location)
        }

        OutlinedButton(
            onClick = { mapVisible = true },
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register.location.open"),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = colors.secondary
            )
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
                    color = colors.secondary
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

    val colors = MaterialTheme.colorScheme

    val typography = MaterialTheme.typography

    val uriHandler = LocalUriHandler.current

    var selectedLocation by remember {
        mutableStateOf(initialLocation)
    }

    var status by remember {
        mutableStateOf(MapStatus.Loading)
    }

    var mapAttempt by remember {
        mutableStateOf(0)
    }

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
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.surface,
            contentColor = colors.onSurface
        ) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(PlaySwapSpacing.Large),
                verticalArrangement =
                    Arrangement.spacedBy(
                        PlaySwapSpacing.Medium
                    )
            ) {

                Text(
                    text = stringResource(
                        Res.string.register_map_title
                    ),
                    style = typography.titleLarge,
                    color = colors.onSurface
                )

                Text(
                    text = stringResource(
                        Res.string.register_map_instructions
                    ),
                    style = typography.bodySmall,
                    color = colors.onSurfaceVariant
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

                    when (status) {

                        MapStatus.Loading -> {

                            Surface(
                                color = colors.surface,
                                shape = MaterialTheme.shapes.medium
                            ) {

                                Column(
                                    modifier = Modifier.padding(
                                        PlaySwapSpacing.Large
                                    ),
                                    horizontalAlignment =
                                        Alignment.CenterHorizontally,
                                    verticalArrangement =
                                        Arrangement.spacedBy(
                                            PlaySwapSpacing.Small
                                        )
                                ) {

                                    CircularProgressIndicator(
                                        color = colors.secondary
                                    )

                                    Text(
                                        text = stringResource(
                                            Res.string.register_map_loading
                                        ),
                                        style = typography.bodySmall,
                                        color = colors.onSurface
                                    )
                                }
                            }
                        }

                        MapStatus.Error -> {

                            Column(
                                horizontalAlignment =
                                    Alignment.CenterHorizontally,
                                verticalArrangement =
                                    Arrangement.spacedBy(
                                        PlaySwapSpacing.Medium
                                    )
                            ) {

                                Text(
                                    text = stringResource(
                                        Res.string.register_map_error
                                    ),
                                    style = typography.bodyMedium,
                                    color = colors.error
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

                        MapStatus.Ready -> Unit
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
                        style = typography.labelSmall,
                        color = colors.secondary
                    )
                }

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {

                    Text(
                        stringResource(
                            Res.string.register_map_cancel
                        )
                    )
                }

                PrimaryButton(
                    label = stringResource(
                        Res.string.register_map_confirm
                    ),
                    enabled =
                        selectedLocation != null &&
                                status == MapStatus.Ready,
                    modifier = Modifier.testTag(
                        "register.location.confirm"
                    ),
                    onClick = {

                        selectedLocation?.let {

                            onConfirm(it)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun CoordinateText(
    location: GeoLocation
) {

    val colors = MaterialTheme.colorScheme

    val typography = MaterialTheme.typography

    Column(
        modifier = Modifier.testTag(
            "register.location.coordinates"
        )
    ) {

        Text(
            text = stringResource(
                Res.string.register_latitude
            ) + ": " + coordinateText(
                location.latitude
            ),
            style = typography.bodySmall,
            color = colors.onSurfaceVariant
        )

        Text(
            text = stringResource(
                Res.string.register_longitude
            ) + ": " + coordinateText(
                location.longitude
            ),
            style = typography.bodySmall,
            color = colors.onSurfaceVariant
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