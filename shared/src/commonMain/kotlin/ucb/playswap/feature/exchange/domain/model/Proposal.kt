package ucb.playswap.feature.exchange.domain.model

const val MAX_EXCHANGE_DAYS = 90

data class Copy(val id: Long, val ownerId: Long, val ownerName: String, val title: String, val console: String)
data class Comparison(val target: Copy, val ownWishlist: List<String>, val theirWishlist: List<String>, val compatibility: Int)
data class Proposal(val receiverId: Long, val offered: List<Long>, val requested: List<Long>, val days: Int) {
    fun valid(): Boolean {
        val ids = offered + requested
        return receiverId > 0 && offered.isNotEmpty() && requested.isNotEmpty() && days in 1..MAX_EXCHANGE_DAYS &&
            ids.all { it > 0 } && ids.distinct().size == ids.size
    }
}
data class ExchangeRow(val id: Long, val status: String, val counterpart: String, val offered: List<String>,
    val requested: List<String>, val canAccept: Boolean, val dueDate: String?)
