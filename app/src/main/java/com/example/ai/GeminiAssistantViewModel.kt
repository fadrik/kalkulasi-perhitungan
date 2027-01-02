package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.InsuranceProjectionInput
import com.example.domain.InterestConversionInput
import com.example.model.CreditSimulationInput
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
import kotlinx.coroutines.Job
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
private const val MAX_HISTORY_MESSAGES = 20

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
    val text: String,
    val isVoiceInput: Boolean = false,
    val calculatedAction: AiCalculationAction? = null
)

sealed interface AiResponseState {
    data object Idle : AiResponseState
    data object Loading : AiResponseState
    data class Streaming(val text: String) : AiResponseState
    data class Error(val message: String) : AiResponseState
}

sealed interface PendingRetryRequest {
    data class Text(
        val prompt: String,
        val activeFeature: AiTargetFeature,
        val creditInput: CreditSimulationInput,
        val interestInput: InterestConversionInput,
        val insuranceInput: InsuranceProjectionInput,
        val simulationContext: String?,
        val languageCode: String
    ) : PendingRetryRequest

    data class Voice(
        val audioBytes: ByteArray,
        val mimeType: String,
        val activeFeature: AiTargetFeature,
        val creditInput: CreditSimulationInput,
        val interestInput: InterestConversionInput,
        val insuranceInput: InsuranceProjectionInput,
        val simulationContext: String?,
        val languageCode: String
    ) : PendingRetryRequest
}

data class AiSpeakEvent(
    val id: Long,
    val text: String
)

data class GeminiAssistantUiState(
    val messages: List<AiChatMessage> = emptyList(),
    val responseState: AiResponseState = AiResponseState.Idle,
    val canRetry: Boolean = false,
    val pendingSpeakEvent: AiSpeakEvent? = null
)

class GeminiAssistantViewModel : ViewModel() {

    private var nextMessageId = 1L
    private var nextSpeakEventId = 1L
    private val conversationHistory = mutableListOf<Content>()
    private var pendingRetryRequest: PendingRetryRequest? = null
    private var activeRequestJob: Job? = null

    private fun appendHistoryTurn(userText: String, modelText: String) {
        conversationHistory.add(content("user") { text(userText) })
        conversationHistory.add(content("model") { text(modelText) })
        while (conversationHistory.size > MAX_HISTORY_MESSAGES) {
            conversationHistory.removeAt(0)
        }
    }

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

    private val structuredSystemInstruction: Content by lazy {
        content {
            text(
                "You are the voice & text calculation dispatcher inside the Kalkulasi Android app (Indonesian & English). " +
                    "Parse the user's speech or message and determine if they want to run one of 3 calculators or just chat:\n" +
                    "1. 'credit' (Simulasi Kredit): needs OTR in IDR (e.g., '300 juta'=300000000, '250 jt'=250000000). " +
                    "Maps: paket (PAKET_A, PAKET_B, PAKET_C, SMARTCASH[12mo, bunga=0, ADDM, AllRisk/TLO only, free base insurance & TJH; riders & extra insurance remain paid], SPESIAL_RATE, PAKET_BUNGA_SPESIAL, PAKET_BUNGA_NOL, NON_PAKET), " +
                    "wilayah (WILAYAH_1=Sumatera, WILAYAH_2=DKI/Jabar/Banten, WILAYAH_3=Jateng/Jatim/Bali/lainnya), " +
                    "kategori (PC=penumpang/MPV/SUV/sedan, LCV=truk/pickup, BUS=bus), tenorBulan (years*12: 12..84), " +
                    "jenisAsuransi (ALL_RISK, TLO, KOMBINASI), bungaTahunan (%), provisiPersen (%), admin (IDR), " +
                    "tjhOption (NONE, TJH_100=100rb/10jt, TJH_150=150rb/15jt, TJH_375=375rb/di atas 25jt/50jt), " +
                    "riders (up to 3: FLOOD_WIND=banjir/angin, EARTHQUAKE=gempa/tsunami, SRCC=huru-hara/kerusuhan, " +
                    "TERRORISM=terorisme/sabotase, PA_DRIVER=PA pengemudi/sopir, PA_PASSENGER=PA penumpang), " +
                    "metode (PERSEN for DP %, TDP for target TDP, ANGSURAN for target installment), pakaiADDB (true=ADDB, false=ADDM).\n" +
                    "2. 'interest' (Konversi Bunga): mode (FLAT_TO_EFF or EFF_TO_FLAT), timing (ADDM or ADDB), rate (%), tenorBulan.\n" +
                    "3. 'insurance' (Asuransi Pro): kategori, wilayah, otr (IDR), tjhOption, riders (max 3), asuransiLainManual (IDR), tenorTahun (1..8).\n" +
                    "4. 'chat': If the user asks a conceptual question or asks to calculate Credit/Insurance when OTR is still missing/0 in both their request and the current form state.\n" +
                    "When audio is provided, transcribe what the user said accurately in 'transcript'. " +
                    "For follow-up edits ('ganti tenor jadi 5 tahun', 'pakai ADDB', 'tambah banjir'), set only the changed fields and action matching the active/implied calculator."
            )
        }
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val voiceCommandSchema by lazy { buildVoiceCommandSchema() }

    private fun createStructuredModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = voiceCommandSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = structuredSystemInstruction
        )

    // Lazy initialization ensures Firebase.ai is only accessed on first request, never during startup.
    private val primaryModel by lazy {
        createChatModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createChatModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val primaryStructuredModel by lazy {
        createStructuredModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackStructuredModel by lazy {
        createStructuredModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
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

    private fun formatAiErrorMessage(
        e: Exception,
        languageCode: String,
        genericErrorMessage: String
    ): String {
        val raw = e.localizedMessage ?: e.message ?: genericErrorMessage
        val lower = raw.lowercase()
        val isEnglish = languageCode == "en"
        return when {
            "default firebaseapp is not initialized" in lower -> {
                if (isEnglish) {
                    "Firebase configuration (google-services.json) is missing in this APK build. Rebuild from AI Studio or add google-services.json to your repository.\n($raw)"
                } else {
                    "Konfigurasi Firebase (google-services.json) tidak ditemukan di build APK ini. Bangun APK langsung dari AI Studio atau sertakan google-services.json.\n($raw)"
                }
            }
            "app check" in lower || "403" in lower -> {
                if (isEnglish) {
                    "App Check verification failed for this build. Use an AI Studio build or signed Release APK.\n($raw)"
                } else {
                    "Verifikasi App Check gagal untuk build ini. Gunakan APK dari AI Studio atau build Release bertanda tangan.\n($raw)"
                }
            }
            else -> raw
        }
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryModel,
        fallback: GenerativeModel = fallbackModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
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
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun sendMessage(
        userPrompt: String,
        activeFeature: AiTargetFeature = AiTargetFeature.CREDIT,
        creditInput: CreditSimulationInput = CreditSimulationInput(),
        interestInput: InterestConversionInput = InterestConversionInput(),
        insuranceInput: InsuranceProjectionInput = InsuranceProjectionInput(),
        simulationContext: String? = null,
        languageCode: String = "id",
        timeoutErrorMessage: String = "Request timed out. Please try again.",
        emptyResponseMessage: String = "The model returned an empty response.",
        genericErrorMessage: String = "Failed to process AI request.",
        onActionCalculated: (AiCalculationAction) -> Unit = {},
        isRetry: Boolean = false
    ) {
        val trimmed = userPrompt.trim()
        if (trimmed.isEmpty()) return
        if (_uiState.value.responseState is AiResponseState.Loading ||
            _uiState.value.responseState is AiResponseState.Streaming
        ) {
            return
        }

        val retryPayload = PendingRetryRequest.Text(
            prompt = trimmed,
            activeFeature = activeFeature,
            creditInput = creditInput,
            interestInput = interestInput,
            insuranceInput = insuranceInput,
            simulationContext = simulationContext,
            languageCode = languageCode
        )
        pendingRetryRequest = retryPayload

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
                    canRetry = false
                )
            }
        } else {
            _uiState.update { it.copy(responseState = AiResponseState.Loading, canRetry = false) }
        }

        if (looksLikeCalculationCommand(trimmed)) {
            val formContext = buildFormStateContext(
                activeFeature = activeFeature,
                creditInput = creditInput,
                interestInput = interestInput,
                insuranceInput = insuranceInput,
                simulationSummary = simulationContext
            )
            val structuredPrompt = "$trimmed\n\nApp context:\n$formContext"
            executeStructuredRequest(
                contentInput = content { text(structuredPrompt) },
                creditInput = creditInput,
                interestInput = interestInput,
                insuranceInput = insuranceInput,
                languageCode = languageCode,
                isVoiceRequest = false,
                existingUserMessageId = null,
                timeoutErrorMessage = timeoutErrorMessage,
                emptyResponseMessage = emptyResponseMessage,
                genericErrorMessage = genericErrorMessage,
                onActionCalculated = onActionCalculated
            )
            return
        }

        val promptForModel = if (!simulationContext.isNullOrBlank() && conversationHistory.isEmpty()) {
            "$trimmed\n\nSimulation data:\n$simulationContext"
        } else {
            trimmed
        }

        val historySnapshot = conversationHistory.toList()

        activeRequestJob?.cancel()
        activeRequestJob = viewModelScope.launch {
            try {
                val replyText = runWithFallback(primaryModel, fallbackModel) { model ->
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
                    appendHistoryTurn(promptForModel, replyText)
                    pendingRetryRequest = null
                    val assistantMsg = AiChatMessage(
                        id = nextMessageId++,
                        isUser = false,
                        text = replyText
                    )
                    _uiState.update { state ->
                        state.copy(
                            messages = state.messages + assistantMsg,
                            responseState = AiResponseState.Idle,
                            canRetry = false
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            responseState = AiResponseState.Error(emptyResponseMessage),
                            canRetry = true
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out after fallback attempt", e)
                _uiState.update {
                    it.copy(
                        responseState = AiResponseState.Error(timeoutErrorMessage),
                        canRetry = true
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI generation failed", e)
                _uiState.update {
                    it.copy(
                        responseState = AiResponseState.Error(
                            formatAiErrorMessage(e, languageCode, genericErrorMessage)
                        ),
                        canRetry = true
                    )
                }
            }
        }
    }

    fun sendVoiceAudio(
        audioBytes: ByteArray,
        mimeType: String = "audio/mp4",
        placeholderTranscript: String,
        activeFeature: AiTargetFeature = AiTargetFeature.CREDIT,
        creditInput: CreditSimulationInput = CreditSimulationInput(),
        interestInput: InterestConversionInput = InterestConversionInput(),
        insuranceInput: InsuranceProjectionInput = InsuranceProjectionInput(),
        simulationContext: String? = null,
        languageCode: String = "id",
        timeoutErrorMessage: String = "Request timed out. Please try again.",
        emptyResponseMessage: String = "The model returned an empty response.",
        genericErrorMessage: String = "Failed to process AI request.",
        onActionCalculated: (AiCalculationAction) -> Unit = {}
    ) {
        if (audioBytes.isEmpty()) return
        if (_uiState.value.responseState is AiResponseState.Loading ||
            _uiState.value.responseState is AiResponseState.Streaming
        ) {
            return
        }

        pendingRetryRequest = PendingRetryRequest.Voice(
            audioBytes = audioBytes,
            mimeType = mimeType,
            activeFeature = activeFeature,
            creditInput = creditInput,
            interestInput = interestInput,
            insuranceInput = insuranceInput,
            simulationContext = simulationContext,
            languageCode = languageCode
        )

        val userMsgId = nextMessageId++
        val userMsg = AiChatMessage(
            id = userMsgId,
            isUser = true,
            text = placeholderTranscript,
            isVoiceInput = true
        )
        _uiState.update { state ->
            state.copy(
                messages = state.messages + userMsg,
                responseState = AiResponseState.Loading,
                canRetry = false
            )
        }

        val formContext = buildFormStateContext(
            activeFeature = activeFeature,
            creditInput = creditInput,
            interestInput = interestInput,
            insuranceInput = insuranceInput,
            simulationSummary = simulationContext
        )

        val voiceContent = content {
            inlineData(audioBytes, mimeType)
            text(
                "Transcribe the user's spoken request into 'transcript', then determine the calculator action " +
                    "(credit, interest, insurance, or chat) and extract parameters using the app context below.\n\n" +
                    formContext
            )
        }

        executeStructuredRequest(
            contentInput = voiceContent,
            creditInput = creditInput,
            interestInput = interestInput,
            insuranceInput = insuranceInput,
            languageCode = languageCode,
            isVoiceRequest = true,
            existingUserMessageId = userMsgId,
            timeoutErrorMessage = timeoutErrorMessage,
            emptyResponseMessage = emptyResponseMessage,
            genericErrorMessage = genericErrorMessage,
            onActionCalculated = onActionCalculated
        )
    }

    fun retryLastRequest(
        timeoutErrorMessage: String,
        emptyResponseMessage: String,
        genericErrorMessage: String,
        onActionCalculated: (AiCalculationAction) -> Unit
    ) {
        val pending = pendingRetryRequest ?: return
        when (pending) {
            is PendingRetryRequest.Text -> {
                sendMessage(
                    userPrompt = pending.prompt,
                    activeFeature = pending.activeFeature,
                    creditInput = pending.creditInput,
                    interestInput = pending.interestInput,
                    insuranceInput = pending.insuranceInput,
                    simulationContext = pending.simulationContext,
                    languageCode = pending.languageCode,
                    timeoutErrorMessage = timeoutErrorMessage,
                    emptyResponseMessage = emptyResponseMessage,
                    genericErrorMessage = genericErrorMessage,
                    onActionCalculated = onActionCalculated,
                    isRetry = true
                )
            }
            is PendingRetryRequest.Voice -> {
                if (_uiState.value.responseState is AiResponseState.Loading ||
                    _uiState.value.responseState is AiResponseState.Streaming
                ) {
                    return
                }
                val lastVoiceUserId = _uiState.value.messages.lastOrNull { it.isUser && it.isVoiceInput }?.id
                _uiState.update { it.copy(responseState = AiResponseState.Loading, canRetry = false) }
                val formContext = buildFormStateContext(
                    activeFeature = pending.activeFeature,
                    creditInput = pending.creditInput,
                    interestInput = pending.interestInput,
                    insuranceInput = pending.insuranceInput,
                    simulationSummary = pending.simulationContext
                )
                val voiceContent = content {
                    inlineData(pending.audioBytes, pending.mimeType)
                    text(
                        "Transcribe the user's spoken request into 'transcript', then determine the calculator action " +
                            "(credit, interest, insurance, or chat) and extract parameters using the app context below.\n\n" +
                            formContext
                    )
                }
                executeStructuredRequest(
                    contentInput = voiceContent,
                    creditInput = pending.creditInput,
                    interestInput = pending.interestInput,
                    insuranceInput = pending.insuranceInput,
                    languageCode = pending.languageCode,
                    isVoiceRequest = true,
                    existingUserMessageId = lastVoiceUserId,
                    timeoutErrorMessage = timeoutErrorMessage,
                    emptyResponseMessage = emptyResponseMessage,
                    genericErrorMessage = genericErrorMessage,
                    onActionCalculated = onActionCalculated
                )
            }
        }
    }

    private fun executeStructuredRequest(
        contentInput: Content,
        creditInput: CreditSimulationInput,
        interestInput: InterestConversionInput,
        insuranceInput: InsuranceProjectionInput,
        languageCode: String,
        isVoiceRequest: Boolean,
        existingUserMessageId: Long?,
        timeoutErrorMessage: String,
        emptyResponseMessage: String,
        genericErrorMessage: String,
        onActionCalculated: (AiCalculationAction) -> Unit
    ) {
        activeRequestJob?.cancel()
        activeRequestJob = viewModelScope.launch {
            try {
                val jsonString = runWithFallback(primaryStructuredModel, fallbackStructuredModel) { model ->
                    _uiState.update { it.copy(responseState = AiResponseState.Loading) }
                    val buffer = StringBuilder()
                    model.generateContentStream(contentInput).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                        }
                    }
                    buffer.toString()
                }

                if (jsonString.isBlank()) {
                    _uiState.update {
                        it.copy(
                            responseState = AiResponseState.Error(emptyResponseMessage),
                            canRetry = true
                        )
                    }
                    return@launch
                }

                val outcome = AiCommandParser.parseAndExecute(
                    jsonString = jsonString,
                    fallbackCreditInput = creditInput,
                    fallbackInterestInput = interestInput,
                    fallbackInsuranceInput = insuranceInput,
                    languageCode = languageCode
                )

                outcome.calculatedAction?.let(onActionCalculated)

                val userTextForHistory = outcome.transcript ?: _uiState.value.messages
                    .lastOrNull { it.isUser }?.text.orEmpty()
                if (userTextForHistory.isNotBlank()) {
                    appendHistoryTurn(userTextForHistory, outcome.replyText)
                }

                pendingRetryRequest = null
                val assistantMsg = AiChatMessage(
                    id = nextMessageId++,
                    isUser = false,
                    text = outcome.replyText,
                    calculatedAction = outcome.calculatedAction
                )
                val speakEvent = if (isVoiceRequest && outcome.replyText.isNotBlank()) {
                    AiSpeakEvent(id = nextSpeakEventId++, text = outcome.replyText)
                } else {
                    null
                }

                _uiState.update { state ->
                    val updatedMessages = if (existingUserMessageId != null && !outcome.transcript.isNullOrBlank()) {
                        state.messages.map { msg ->
                            if (msg.id == existingUserMessageId) msg.copy(text = outcome.transcript) else msg
                        }
                    } else {
                        state.messages
                    }
                    state.copy(
                        messages = updatedMessages + assistantMsg,
                        responseState = AiResponseState.Idle,
                        canRetry = false,
                        pendingSpeakEvent = speakEvent ?: state.pendingSpeakEvent
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Structured AI request timed out after fallback attempt", e)
                _uiState.update {
                    it.copy(
                        responseState = AiResponseState.Error(timeoutErrorMessage),
                        canRetry = true
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Structured Firebase AI generation failed", e)
                _uiState.update {
                    it.copy(
                        responseState = AiResponseState.Error(
                            formatAiErrorMessage(e, languageCode, genericErrorMessage)
                        ),
                        canRetry = true
                    )
                }
            }
        }
    }

    fun consumeSpeakEvent() {
        _uiState.update { it.copy(pendingSpeakEvent = null) }
    }

    fun clearConversation() {
        activeRequestJob?.cancel()
        activeRequestJob = null
        conversationHistory.clear()
        pendingRetryRequest = null
        _uiState.value = GeminiAssistantUiState()
    }
}
