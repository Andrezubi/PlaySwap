package ucb.playswap.feature.chat.presentation.screen

import java.text.DateFormat
import java.util.Date
import kotlin.time.Instant

actual fun messageTime(utc: String): String = runCatching {
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        .format(Date(Instant.parse(utc).toEpochMilliseconds()))
}.getOrDefault(utc)
