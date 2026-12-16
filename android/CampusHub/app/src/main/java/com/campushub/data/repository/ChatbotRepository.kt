package com.campushub.data.repository

import com.campushub.data.remote.ApiClient
import com.campushub.data.remote.ApiService
import com.campushub.data.remote.dto.*

class ChatbotRepository(
    private val api: ApiService = ApiClient.apiService
) {
    suspend fun getHistory(): Result<ChatHistoryResponse> =
        safeApiCall { api.getChatHistory() }

    suspend fun ask(message: String): Result<AskChatbotResponse> =
        safeApiCall { api.askChatbot(AskChatbotRequest(message)) }

    suspend fun clearHistory(): Result<Unit> =
        safeUnitApiCall { api.clearChatHistory() }
}
