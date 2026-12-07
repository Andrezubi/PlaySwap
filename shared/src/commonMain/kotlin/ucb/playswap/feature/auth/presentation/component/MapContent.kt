package ucb.playswap.feature.auth.presentation.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import ucb.playswap.feature.auth.domain.model.GeoLocation

internal const val MAP_BRIDGE_NAME = "PlaySwapMap"

internal data class MapPalette(
    val background: String,
    val surface: String,
    val surfaceVariant: String,
    val onSurface: String,
    val onSurfaceVariant: String,
    val primary: String,
    val secondary: String,
    val outline: String
)

private fun Color.toCssColor(): String {

    val rgb = toArgb() and 0x00FFFFFF

    return "#" + rgb.toString(16)
        .padStart(6, '0')
}

@Composable
internal fun currentMapPalette(): MapPalette {

    val colors = MaterialTheme.colorScheme

    return MapPalette(
        background =
            colors.background.toCssColor(),

        surface =
            colors.surface.toCssColor(),

        surfaceVariant =
            colors.surfaceVariant.toCssColor(),

        onSurface =
            colors.onSurface.toCssColor(),

        onSurfaceVariant =
            colors.onSurfaceVariant.toCssColor(),

        primary =
            colors.primary.toCssColor(),

        secondary =
            colors.secondary.toCssColor(),

        outline =
            colors.outlineVariant.toCssColor()
    )
}

internal fun parseMapLocation(
    message: String
): GeoLocation? {

    val parts = message.split(",")

    if (parts.size != 2) {
        return null
    }

    val latitude =
        parts[0].toDoubleOrNull()
            ?: return null

    val longitude =
        parts[1].toDoubleOrNull()
            ?: return null

    return GeoLocation(
        latitude = latitude,
        longitude = longitude
    ).takeIf {

        it.isValid()
    }
}

internal fun handleMapMessage(
    message: String,
    onLocationSelected: (GeoLocation) -> Unit,
    onStatusChanged: (MapStatus) -> Unit
) {

    when {

        message == "ready" -> {

            onStatusChanged(MapStatus.Ready)
        }

        message == "error" -> {

            onStatusChanged(MapStatus.Error)
        }

        message.startsWith("location:") -> {

            parseMapLocation(
                message.removePrefix("location:")
            )?.let {

                onLocationSelected(it)
            }
        }
    }
}

internal fun buildMapHtml(
    initialLocation: GeoLocation?,
    palette: MapPalette? = null
): String {

    val location = initialLocation?.takeIf {
        it.isValid()
    }

    val latitude =
        location?.latitude ?: -17.3895

    val longitude =
        location?.longitude ?: -66.1568

    val hasSelection =
        location != null

    val zoom =
        if (hasSelection) 16 else 13

    val background =
        palette?.background ?: "transparent"

    val surface =
        palette?.surface ?: "transparent"

    val surfaceVariant =
        palette?.surfaceVariant ?: "transparent"

    val onSurface =
        palette?.onSurface ?: "inherit"

    val onSurfaceVariant =
        palette?.onSurfaceVariant ?: "inherit"

    val secondary =
        palette?.secondary ?: "currentColor"

    val outline =
        palette?.outline ?: "currentColor"

    return """
        <!DOCTYPE html>
        <html>
        <head>

            <meta charset="UTF-8">

            <meta name="viewport"
                  content="width=device-width,
                           initial-scale=1.0,
                           maximum-scale=1.0,
                           user-scalable=no">

            <meta http-equiv="Content-Security-Policy"
                  content="
                    default-src 'none';
                    script-src 'unsafe-inline' https://unpkg.com;
                    style-src 'unsafe-inline' https://unpkg.com;
                    img-src data: https://unpkg.com https://tile.openstreetmap.org;
                    connect-src https://tile.openstreetmap.org;
                    frame-src 'none';
                    object-src 'none';
                    base-uri 'none';
                    form-action 'none';
                  ">

            <link
                rel="stylesheet"
                href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"
                integrity="sha256-p4NxAoJBhIIN+hmNHrzRCf9tD/miZyoHS5obTRR9BMY="
                crossorigin="anonymous"
            />

            <script
                src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"
                integrity="sha256-20nQCchB9co0qIjJZRGuk2/Z9VM+kNiyxNV1lvTlZBo="
                crossorigin="anonymous">
            </script>

            <style>

                :root {
                    --ps-background: $background;
                    --ps-surface: $surface;
                    --ps-surface-variant: $surfaceVariant;
                    --ps-on-surface: $onSurface;
                    --ps-on-surface-variant: $onSurfaceVariant;
                    --ps-secondary: $secondary;
                    --ps-outline: $outline;
                }

                html,
                body {
                    margin: 0;
                    padding: 0;
                    width: 100%;
                    height: 100%;
                    overflow: hidden;
                    background: var(--ps-background);
                    color: var(--ps-on-surface);
                }

                #map {
                    width: 100%;
                    height: 100%;
                    background: var(--ps-surface-variant);
                }

                .leaflet-container {
                    font-family: system-ui, sans-serif;
                }

                .leaflet-bar {
                    border-color: var(--ps-outline);
                }

                .leaflet-control-zoom a {
                    background: var(--ps-surface);
                    color: var(--ps-on-surface);
                    border-color: var(--ps-outline);
                }

                .leaflet-control-zoom a:hover {
                    background: var(--ps-surface-variant);
                    color: var(--ps-secondary);
                }

                .leaflet-control-zoom a.leaflet-disabled {
                    background: var(--ps-surface-variant);
                    color: var(--ps-on-surface-variant);
                }

                .leaflet-container
                .leaflet-control-attribution {

                    background: var(--ps-surface);

                    color: var(--ps-on-surface-variant);

                    font-size: 10px;
                }

                .leaflet-control-attribution a {
                    color: var(--ps-secondary);
                }

                .playswap-map-pin {
                    background: var(--ps-secondary);
                    border: 3px solid var(--ps-surface);
                    border-radius: 50% 50% 50% 0;
                    transform: rotate(-45deg);
                    box-sizing: border-box;
                    width: 28px;
                    height: 28px;
                }

            </style>

        </head>

        <body>

            <div id="map"></div>

            <script>

                "use strict";

                function sendMessage(message) {

                    if (
                        window.PlaySwapMap &&
                        typeof window.PlaySwapMap.send === "function"
                    ) {

                        window.PlaySwapMap.send(message);

                        return;
                    }

                    if (
                        window.webkit &&
                        window.webkit.messageHandlers &&
                        window.webkit.messageHandlers.PlaySwapMap
                    ) {

                        window.webkit.messageHandlers
                            .PlaySwapMap.postMessage(message);
                    }
                }

                try {

                    if (typeof L === "undefined") {

                        sendMessage("error");

                    } else {

                        const initialLatitude = $latitude;

                        const initialLongitude = $longitude;

                        const hasSelection = $hasSelection;

                        const initialZoom = $zoom;

                        const map = L.map("map", {

                            zoomControl: true,

                            attributionControl: true,

                            minZoom: 3,

                            maxZoom: 19,

                            worldCopyJump: true

                        }).setView(

                            [
                                initialLatitude,
                                initialLongitude
                            ],

                            initialZoom
                        );

                        map.attributionControl
                            .setPrefix(false);

                        const tiles = L.tileLayer(

                            "https://tile.openstreetmap.org/{z}/{x}/{y}.png",

                            {
                                maxZoom: 19,

                                attribution:
                                    '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap contributors</a>'
                            }
                        );

                        let mapReady = false;

                        tiles.on("tileload", function () {

                            if (!mapReady) {

                                mapReady = true;

                                sendMessage("ready");
                            }
                        });

                        tiles.addTo(map);

                        const markerIcon = L.divIcon({

                            className: "",

                            html:
                                '<div class="playswap-map-pin"></div>',

                            iconSize: [28, 28],

                            iconAnchor: [14, 28]
                        });

                        let marker = null;

                        function updateMarker(latlng) {

                            if (marker === null) {

                                marker = L.marker(

                                    latlng,

                                    {
                                        draggable: true,

                                        icon: markerIcon
                                    }

                                ).addTo(map);

                                marker.on(
                                    "dragend",
                                    function () {

                                        selectLocation(
                                            marker.getLatLng()
                                        );
                                    }
                                );

                            } else {

                                marker.setLatLng(latlng);
                            }
                        }

                        function selectLocation(latlng) {

                            const point = map.wrapLatLng(latlng);

                            const latitude = point.lat;

                            const longitude = point.lng;

                            if (
                                !Number.isFinite(latitude) ||
                                !Number.isFinite(longitude) ||
                                latitude < -90 ||
                                latitude > 90 ||
                                longitude < -180 ||
                                longitude > 180
                            ) {

                                return;
                            }

                            updateMarker(point);

                            const result =
                                latitude.toFixed(7) +
                                "," +
                                longitude.toFixed(7);

                            sendMessage(
                                "location:" + result
                            );
                        }

                        if (hasSelection) {

                            updateMarker(

                                L.latLng(
                                    initialLatitude,
                                    initialLongitude
                                )
                            );
                        }

                        map.on(

                            "click",

                            function (event) {

                                selectLocation(
                                    event.latlng
                                );
                            }
                        );

                        window.addEventListener(

                            "resize",

                            function () {

                                map.invalidateSize();
                            }
                        );

                        setTimeout(

                            function () {

                                map.invalidateSize();

                            },

                            150
                        );
                    }

                } catch (error) {

                    sendMessage("error");
                }

            </script>

        </body>

        </html>

    """.trimIndent()
}