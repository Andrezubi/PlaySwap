package ucb.playswap

import kotlin.test.*
import ucb.playswap.feature.auth.domain.model.GeoLocation
import ucb.playswap.feature.auth.presentation.component.MapStatus
import ucb.playswap.feature.auth.presentation.component.buildMapHtml
import ucb.playswap.feature.auth.presentation.component.handleMapMessage
import ucb.playswap.feature.auth.presentation.component.parseMapLocation

class LocationPickerTest {

    // =========================================
    // VALID COORDINATES
    // =========================================

    @Test
    fun validCoordinatesAreAccepted() {

        val location = GeoLocation(
            -17.3895,
            -66.1568
        )

        assertTrue(location.isValid())
    }

    // =========================================
    // GEOGRAPHIC BOUNDARIES
    // =========================================

    @Test
    fun geographicBoundariesAreAccepted() {

        assertTrue(
            GeoLocation(
                90.0,
                180.0
            ).isValid()
        )

        assertTrue(
            GeoLocation(
                -90.0,
                -180.0
            ).isValid()
        )

        assertTrue(
            GeoLocation(
                0.0,
                0.0
            ).isValid()
        )
    }

    // =========================================
    // INVALID COORDINATES
    // =========================================

    @Test
    fun outOfRangeCoordinatesAreRejected() {

        val invalid = listOf(
            GeoLocation(90.1, 0.0),
            GeoLocation(-90.1, 0.0),
            GeoLocation(0.0, 180.1),
            GeoLocation(0.0, -180.1)
        )

        invalid.forEach {

            assertFalse(it.isValid())
        }
    }

    // =========================================
    // NON FINITE VALUES
    // =========================================

    @Test
    fun nonFiniteCoordinatesAreRejected() {

        val invalid = listOf(
            GeoLocation(
                Double.NaN,
                0.0
            ),
            GeoLocation(
                0.0,
                Double.NaN
            ),
            GeoLocation(
                Double.POSITIVE_INFINITY,
                0.0
            ),
            GeoLocation(
                0.0,
                Double.NEGATIVE_INFINITY
            )
        )

        invalid.forEach {

            assertFalse(it.isValid())
        }
    }

    // =========================================
    // PARSE JAVASCRIPT COORDINATES
    // =========================================

    @Test
    fun mapCoordinatesAreParsedCorrectly() {

        val location = parseMapLocation(
            "-17.3895000,-66.1568000"
        )

        assertNotNull(location)

        assertEquals(
            -17.3895,
            location.latitude
        )

        assertEquals(
            -66.1568,
            location.longitude
        )
    }

    // =========================================
    // MALFORMED MESSAGES
    // =========================================

    @Test
    fun malformedMapMessagesAreRejected() {

        val invalidMessages = listOf(
            "",
            "invalid",
            "-17.3895",
            ",",
            "abc,def",
            "-17.3895,-66.1568,123",
            "NaN,0",
            "Infinity,0",
            "91,0",
            "0,181"
        )

        invalidMessages.forEach { message ->

            assertNull(
                parseMapLocation(message),
                "Unexpected valid message: $message"
            )
        }
    }

    // =========================================
    // MAP READY EVENT
    // =========================================

    @Test
    fun readyMessageUpdatesMapStatus() {

        var status = MapStatus.Loading

        var selected: GeoLocation? = null

        handleMapMessage(
            message = "ready",
            onLocationSelected = {
                selected = it
            },
            onStatusChanged = {
                status = it
            }
        )

        assertEquals(
            MapStatus.Ready,
            status
        )

        assertNull(selected)
    }

    // =========================================
    // MAP ERROR EVENT
    // =========================================

    @Test
    fun errorMessageUpdatesMapStatus() {

        var status = MapStatus.Loading

        handleMapMessage(
            message = "error",
            onLocationSelected = {},
            onStatusChanged = {
                status = it
            }
        )

        assertEquals(
            MapStatus.Error,
            status
        )
    }

    // =========================================
    // LOCATION EVENT
    // =========================================

    @Test
    fun locationMessageReturnsSelectedCoordinates() {

        var selected: GeoLocation? = null

        handleMapMessage(
            message =
                "location:-17.3895000,-66.1568000",
            onLocationSelected = {
                selected = it
            },
            onStatusChanged = {}
        )

        assertEquals(
            GeoLocation(
                -17.3895,
                -66.1568
            ),
            selected
        )
    }

    // =========================================
    // INVALID LOCATION EVENT
    // =========================================

    @Test
    fun invalidLocationDoesNotReplaceSelection() {

        val previous = GeoLocation(
            -17.3895,
            -66.1568
        )

        var selected = previous

        handleMapMessage(
            message = "location:95,200",
            onLocationSelected = {
                selected = it
            },
            onStatusChanged = {}
        )

        assertEquals(
            previous,
            selected
        )
    }

    // =========================================
    // UNKNOWN JAVASCRIPT EVENT
    // =========================================

    @Test
    fun unknownMapMessageIsIgnored() {

        var calls = 0

        handleMapMessage(
            message = "unknown-event",
            onLocationSelected = {
                calls++
            },
            onStatusChanged = {
                calls++
            }
        )

        assertEquals(
            0,
            calls
        )
    }

    // =========================================
    // DEFAULT MAP LOCATION
    // =========================================

    @Test
    fun defaultMapDoesNotSelectLocationAutomatically() {

        val html = buildMapHtml(null)

        assertTrue(
            html.contains(
                "const initialLatitude = -17.3895;"
            )
        )

        assertTrue(
            html.contains(
                "const initialLongitude = -66.1568;"
            )
        )

        assertTrue(
            html.contains(
                "const hasSelection = false;"
            )
        )
    }

    // =========================================
    // RESTORE SELECTED LOCATION
    // =========================================

    @Test
    fun mapRestoresPreviouslySelectedCoordinates() {

        val html = buildMapHtml(
            GeoLocation(
                -16.4897,
                -68.1193
            )
        )

        assertTrue(
            html.contains(
                "const initialLatitude = -16.4897;"
            )
        )

        assertTrue(
            html.contains(
                "const initialLongitude = -68.1193;"
            )
        )

        assertTrue(
            html.contains(
                "const hasSelection = true;"
            )
        )
    }

    // =========================================
    // INVALID INITIAL LOCATION
    // =========================================

    @Test
    fun invalidInitialLocationUsesDefaultCenter() {

        val html = buildMapHtml(
            GeoLocation(
                95.0,
                200.0
            )
        )

        assertTrue(
            html.contains(
                "const hasSelection = false;"
            )
        )

        assertTrue(
            html.contains(
                "const initialLatitude = -17.3895;"
            )
        )
    }

    // =========================================
    // MAP ATTRIBUTION
    // =========================================

    @Test
    fun mapContainsOpenStreetMapAttribution() {

        val html = buildMapHtml(null)

        assertTrue(
            html.contains(
                "OpenStreetMap contributors"
            )
        )

        assertTrue(
            html.contains(
                "https://tile.openstreetmap.org/"
            )
        )
    }
}