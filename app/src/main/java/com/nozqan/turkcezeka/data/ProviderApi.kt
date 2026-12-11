package com.nozqan.turkcezeka.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

@Serializable
data class ApiMessage(val role: String, val content: String)

@Serializable
data class ChatCompletionRequest(
    val model: String,
    val messages: List<ApiMessage>,
    val temperature: Double,
    @SerialName("top_p") val topP: Double,
    @SerialName("max_tokens") val maxTokens: Int,
    val stream: Boolean = false,
    @SerialName("stream_options") val streamOptions: Map<String, Boolean>? = null
)

@Serializable
data class ChatCompletionResponse(
    val choices: List<Choice> = emptyList(),
    val usage: ApiUsage? = null,
    val error: ApiError? = null
) {
    @Serializable
    data class Choice(val message: ApiMessage? = null, val delta: ApiMessage? = null)
}

@Serializable
data class ApiUsage(
    @SerialName("prompt_tokens") val promptTokens: Int? = null,
    @SerialName("completion_tokens") val completionTokens: Int? = null,
    @SerialName("total_tokens") val totalTokens: Int? = null
)

@Serializable
data class ApiError(val message: String? = null, val type: String? = null, val code: String? = null)

interface OpenAiService {
    @POST("v1/chat/completions")
    suspend fun complete(@Body request: ChatCompletionRequest): Response<ChatCompletionResponse>
}

data class GeneratedAnswer(
    val text: String,
    val inputTokens: Int,
    val outputTokens: Int,
    val estimated: Boolean,
    val provider: String,
    val model: String
)

@Serializable
data class BackendTokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String = "bearer",
    @SerialName("expires_in") val expiresIn: Int
)

class AssistantException(
    val userMessage: String,
    val requestId: String? = null,
    cause: Throwable? = null
) : Exception(userMessage, cause)
