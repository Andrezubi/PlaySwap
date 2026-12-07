package ucb.playswap.feature.exchange.domain.model

import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

const val MAX_EXCHANGE_DAYS = 90

data class Copy(val id: Long, val ownerId: Long, val ownerName: String, val title: String, val console: String, val matchType: String? = null)
data class Comparison(val target: Copy, val ownWishlist: List<String>, val theirWishlist: List<String>, val compatibility: Int, val theirCopies: List<Copy> = listOf(target))
data class Proposal(val receiverId: Long, val offered: List<Long>, val requested: List<Long>, val days: Int) {
    fun valid(): Boolean {
        val ids = offered + requested
        return receiverId > 0 && offered.isNotEmpty() && requested.isNotEmpty() && days in 1..MAX_EXCHANGE_DAYS &&
            ids.all { it > 0 } && ids.distinct().size == ids.size
    }
}
data class ExchangeRow(val id: Long, val status: String, val counterpart: String, val offered: List<String>,
    val requested: List<String>, val canAccept: Boolean, val dueDate: String?, val returnConfirmedByMe: Boolean = false) {
    fun remainingDays(now: Instant): Int? {
        if (status != "Accepted" || dueDate == null) return null
        val remaining = Instant.parse(dueDate) - now
        if (remaining.isNegative()) return -1
        return kotlin.math.ceil(remaining / 1.days).toInt()
    }
}
