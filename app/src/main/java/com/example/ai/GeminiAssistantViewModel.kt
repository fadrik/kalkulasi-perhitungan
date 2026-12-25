package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAssistantVM"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String
)

sealed interface AiResponseState {
    data object Idle : AiResponseState
    data object Loading : AiResponseState
    data class Streaming(val text: String) : AiResponseState
    data class Error(val message: String) : AiResponseState
}

data class GeminiAssistantUiState(
    val messages: List<AiChatMessage> = emptyList(),
    val responseState: AiResponseState = AiResponseState.Idle,
    val lastFailedPrompt: String? = null
)

class GeminiAssistantViewModel : ViewModel() {

    private var nextMessageId = 1L
    private val conversationHistory = mutableListOf<Content>()

    private val sharedSystemInstruction: Content by lazy {
        content {
            text(
                "You are a concise, accurate vehicle financing and insurance assistant inside the Kalkulasi app. " +
                    "Help users understand Indonesian vehicle credit simulations (OTR, DP murni, TDP, Pokok Hutang/PH, " +
                    "provisi, admin, angsuran), ADDM vs ADDB, flat vs effective interest rates, and All Risk/TLO/Combination " +
                    "insurance. Reply in the same language as the user's message (Indonesian or English), keeping answers " +
                    "clear, structured, and easy to scan on a mobile screen."
            )
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    // Lazy initialization ensures Firebase.ai is only accessed on first request, never during startup.
    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow(GeminiAssistantUiState())
    val uiState: StateFlow<GeminiAssistantUiState> = _uiState.asStateFlow()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun sendMessage(
        userPrompt: String,
        simulationContext: String? = null,
        timeoutErrorMessage: String = "Request timed out. Please try again.",
        emptyResponseMessage: String = "The model returned an empty response.",
        genericErrorMessage: String = "Failed to process AI request.",
        isRetry: Boolean = false
    ) {
        val trimmed = userPrompt.trim()
        if (trimmed.isEmpty()) return
        if (_uiState.value.responseState is AiResponseState.Loading ||
            _uiState.value.responseState is AiResponseState.Streaming
        ) {
            return
        }

        val promptForModel = if (!simulationContext.isNullOrBlank() && conversationHistory.isEmpty()) {
            "$trimmed\n\nSimulation data:\n$simulationContext"
        } else {
            trimmed
        }

        if (!isRetry) {
            val userMsg = AiChatMessage(
                id = nextMessageId++,
                isUser = true,
                text = trimmed
            )
            _uiState.update { state ->
                state.copy(
                    messages = state.messages + userMsg,
                    responseState = AiResponseState.Loading,
                    lastFailedPrompt = null
                )
            }
        } else {
            _uiState.update { it.copy(responseState = AiResponseState.Loading, lastFailedPrompt = null) }
        }

        val historySnapshot = conversationHistory.toList()

        viewModelScope.launch {
            try {
                val replyText = runWithFallback { model ->
                    _uiState.update { it.copy(responseState = AiResponseState.Loading) }
                    val chat = model.startChat(history = historySnapshot)
                    val accumulated = StringBuilder()
                    chat.sendMessageStream(promptForModel).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _uiState.update {
                                it.copy(responseState = AiResponseState.Streaming(accumulated.toString()))
                            }
                        }
                    }
                    accumulated.toString()
                }

                if (replyText.isNotBlank()) {
                    conversationHistory.add(content("user") { text(promptForModel) })
                    conversationHistory.add(content("model") { text(replyText) })
                    val assistantMsg = AiChatMessage(
                        id = nextMessageId++,
                        isUser = false,
                        text = replyText
                    )
                    _uiState.update { state ->
                        state.copy(
                            messages = state.messages + assistantMsg,
                            responseState = AiResponseState.Idle,
                            lastFailedPrompt = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            responseState = AiResponseState.Error(emptyResponseMessage),
                            lastFailedPrompt = trimmed
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out after fallback attempt", e)
                _uiState.update {
                    it.copy(
                        responseState = AiResponseState.Error(timeoutErrorMessage),
                        lastFailedPrompt = trimmed
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI generation failed", e)
                _uiState.update {
                    it.copy(
                        responseState = AiResponseState.Error(
                            e.localizedMessage ?: genericErrorMessage
                        ),
                        lastFailedPrompt = trimmed
                    )
                }
            }
        }
    }

    fun clearConversation() {
        conversationHistory.clear()
        _uiState.value = GeminiAssistantUiState()
    }
}
