package com.campushub.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChatMessageDto(
    val id: Int = 0,
    val sender: String = "assistant",
    val message: String = "",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class ChatHistoryResponse(
    val messages: List<ChatMessageDto> = emptyList()
)

@Serializable
data class AskChatbotRequest(
    val message: String
)

@Serializable
data class AskChatbotResponse(
    val userMessage: ChatMessageDto? = null,
    val assistantMessage: ChatMessageDto? = null,
    val mode: String? = null
)
