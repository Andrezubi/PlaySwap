package ucb.playswap.feature.chat.data.mapper

import ucb.playswap.feature.chat.data.dto.*
import ucb.playswap.feature.chat.domain.model.*

internal fun ConversationDto.domain() = Conversation(id, counterpartId, counterpartName, exchangeId, unreadCount,
    myTitles, otherTitles, lastMessage, lastMessageIsMine)
internal fun MessageDto.domain() = ChatMessageModel(id, content, sentAt, isRead, isMine)
