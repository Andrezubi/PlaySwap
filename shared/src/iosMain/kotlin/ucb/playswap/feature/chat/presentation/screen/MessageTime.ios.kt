package ucb.playswap.feature.chat.presentation.screen

import platform.Foundation.*
import kotlin.time.Instant

actual fun messageTime(utc: String): String = runCatching {
    NSDateFormatter.localizedStringFromDate(NSDate(timeIntervalSince1970 = Instant.parse(utc).epochSeconds.toDouble()),
        NSDateFormatterShortStyle, NSDateFormatterShortStyle)
}.getOrDefault(utc)
