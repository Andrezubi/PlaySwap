package ucb.playswap.feature.auth.presentation.component

import ucb.playswap.feature.auth.domain.model.GeoLocation

internal const val MAP_BRIDGE_NAME = "PlaySwapMap"

internal fun parseMapLocation(
    message: String
): GeoLocation? {

    val parts = message.split(",")

    if (parts.size != 2) {
        return null
    }

    val latitude = parts[0].toDoubleOrNull()
        ?: return null

    val longitude = parts[1].toDoubleOrNull()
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

            val coordinates =
                message.removePrefix("location:")

            parseMapLocation(coordinates)?.let {

                onLocationSelected(it)
            }
        }
    }
}

internal fun buildMapHtml(
    initialLocation: GeoLocation?
): String {

    val location = initialLocation?.takeIf {
        it.isValid()
    }

    // Default map center: Cochabamba, Bolivia.

    val latitude =
        location?.latitude ?: -17.3895

    val longitude =
        location?.longitude ?: -66.1568

    val hasSelection = location != null

    val zoom = if (hasSelection) 16 else 13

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

                html,
                body {
                    margin: 0;
                    padding: 0;
                    width: 100%;
                    height: 100%;
                    overflow: hidden;
                    background: #121218;
                }

                #map {
                    width: 100%;
                    height: 100%;
                    background: #202029;
                }

                .leaflet-control-zoom a {
                    color: #121218;
                }

                .leaflet-container {
                    font-family: Arial, sans-serif;
                }

                .leaflet-control-attribution {
                    font-size: 10px;
                }

            </style>

        </head>

        <body>

            <div id="map"></div>

            <script>

                "use strict";

                function sendMessage(message) {

                    // Android WebView bridge.

                    if (
                        window.PlaySwapMap &&
                        typeof window.PlaySwapMap.send === "function"
                    ) {

                        window.PlaySwapMap.send(message);

                        return;
                    }

                    // iOS WKWebView bridge.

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
                                    "&copy; OpenStreetMap contributors"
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

                        let marker = null;

                        function updateMarker(latlng) {

                            if (marker === null) {

                                marker = L.marker(
                                    latlng,
                                    {
                                        draggable: true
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

                        // Restore a previously selected point.

                        if (hasSelection) {

                            updateMarker(

                                L.latLng(
                                    initialLatitude,
                                    initialLongitude
                                )
                            );
                        }

                        // Select a location by touching the map.

                        map.on(
                            "click",
                            function (event) {

                                selectLocation(
                                    event.latlng
                                );
                            }
                        );

                        // Adapt the map to changes in view size.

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