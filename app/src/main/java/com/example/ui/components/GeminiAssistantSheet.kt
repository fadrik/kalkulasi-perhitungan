package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AiCalculationAction
import com.example.ai.AiChatMessage
import com.example.ai.AiResponseState
import com.example.ai.AiTargetFeature
import com.example.ai.GeminiAssistantViewModel
import com.example.domain.CreditCalculator
import com.example.domain.InsuranceProjectionInput
import com.example.domain.InterestConversionInput
import com.example.domain.InterestConverter
import com.example.model.CreditSimulationInput
import com.example.ui.i18n.appLanguage
import com.example.ui.i18n.appStrings
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

private const val MAX_RECORDING_SECONDS = 45

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GeminiAssistantSheet(
    viewModel: GeminiAssistantViewModel,
    activeFeature: AiTargetFeature = AiTargetFeature.CREDIT,
    creditInput: CreditSimulationInput = CreditSimulationInput(),
    interestInput: InterestConversionInput = InterestConversionInput(),
    insuranceInput: InsuranceProjectionInput = InsuranceProjectionInput(),
    contextLabel: String? = null,
    simulationContext: String? = null,
    onActionCalculated: (AiCalculationAction) -> Unit = {},
    onOpenCalculatedResult: (AiCalculationAction) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val s = appStrings()
    val lang = appLanguage()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()

    var inputText by rememberSaveable { mutableStateOf("") }
    var ttsEnabled by rememberSaveable { mutableStateOf(true) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }

    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var activeRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingFile by remember { mutableStateOf<File?>(null) }
    var micError by remember { mutableStateOf<String?>(null) }

    val isBusy = uiState.responseState is AiResponseState.Loading ||
        uiState.responseState is AiResponseState.Streaming

    // Initialize and cleanly release TextToSpeech
    DisposableEffect(context) {
        var localTts: TextToSpeech? = null
        localTts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
            }
        }
        ttsInstance = localTts
        onDispose {
            ttsReady = false
            localTts.stop()
            localTts.shutdown()
            ttsInstance = null
        }
    }

    // Release any dangling recorder and temp audio file if sheet closes
    DisposableEffect(Unit) {
        onDispose {
            try {
                activeRecorder?.apply {
                    stop()
                    release()
                }
            } catch (_: Exception) {
                try {
                    activeRecorder?.release()
                } catch (_: Exception) {
                }
            }
            activeRecorder = null
            recordingFile?.delete()
            recordingFile = null
        }
    }

    // Speak assistant voice replies once when TTS is enabled
    LaunchedEffect(uiState.pendingSpeakEvent, ttsReady, ttsEnabled, lang) {
        val speakEvent = uiState.pendingSpeakEvent ?: return@LaunchedEffect
        if (ttsEnabled && ttsReady) {
            val tts = ttsInstance
            if (tts != null) {
                tts.language = lang.locale
                tts.speak(
                    speakEvent.text,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "kalkulasi_ai_${speakEvent.id}"
                )
            }
        }
        viewModel.consumeSpeakEvent()
    }

    LaunchedEffect(uiState.messages.size, uiState.responseState) {
        val totalItems = uiState.messages.size +
            if (uiState.responseState !is AiResponseState.Idle) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    fun cleanupRecorder(deleteFile: Boolean) {
        try {
            activeRecorder?.release()
        } catch (_: Exception) {
        }
        activeRecorder = null
        if (deleteFile) {
            recordingFile?.delete()
            recordingFile = null
        }
        isRecording = false
        recordingSeconds = 0
    }

    fun startRecording() {
        if (isBusy || isRecording) return
        micError = null
        ttsInstance?.stop()

        val tempFile = File(context.cacheDir, "ai_voice_${System.currentTimeMillis()}.m4a")
        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        try {
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(32_000)
                setAudioSamplingRate(16_000)
                setOutputFile(tempFile.absolutePath)
                prepare()
                start()
            }
            activeRecorder = recorder
            recordingFile = tempFile
            recordingSeconds = 0
            isRecording = true
        } catch (_: Exception) {
            try {
                recorder.release()
            } catch (_: Exception) {
            }
            tempFile.delete()
            isRecording = false
            micError = s.aiMicUnavailableError
        }
    }

    fun cancelRecording() {
        try {
            activeRecorder?.stop()
        } catch (_: Exception) {
        }
        cleanupRecorder(deleteFile = true)
    }

    fun stopAndSubmitRecording() {
        val recorder = activeRecorder
        val file = recordingFile
        var capturedBytes = ByteArray(0)
        try {
            recorder?.stop()
            if (file != null && file.exists()) {
                capturedBytes = file.readBytes()
            }
        } catch (_: Exception) {
            micError = s.aiMicUnavailableError
        } finally {
            cleanupRecorder(deleteFile = true)
        }

        if (capturedBytes.isNotEmpty()) {
            viewModel.sendVoiceAudio(
                audioBytes = capturedBytes,
                mimeType = "audio/mp4",
                placeholderTranscript = s.aiVoiceProcessingText,
                activeFeature = activeFeature,
                creditInput = creditInput,
                interestInput = interestInput,
                insuranceInput = insuranceInput,
                simulationContext = simulationContext,
                languageCode = lang.code,
                timeoutErrorMessage = s.aiTimeoutError,
                emptyResponseMessage = s.aiEmptyResponseError,
                genericErrorMessage = s.aiGenericError,
                onActionCalculated = onActionCalculated
            )
        }
    }

    // Recording elapsed timer + safety cap so inline audio stays well below size limits
    LaunchedEffect(isRecording) {
        if (!isRecording) return@LaunchedEffect
        while (isRecording) {
            delay(1_000L)
            recordingSeconds += 1
            if (recordingSeconds >= MAX_RECORDING_SECONDS) {
                stopAndSubmitRecording()
                break
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecording()
        } else {
            micError = s.aiMicPermissionDenied
        }
    }

    fun onMicClicked() {
        if (isBusy) return
        if (isRecording) {
            stopAndSubmitRecording()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startRecording()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun submitText(prompt: String) {
        micError = null
        viewModel.sendMessage(
            userPrompt = prompt,
            activeFeature = activeFeature,
            creditInput = creditInput,
            interestInput = interestInput,
            insuranceInput = insuranceInput,
            simulationContext = simulationContext,
            languageCode = lang.code,
            timeoutErrorMessage = s.aiTimeoutError,
            emptyResponseMessage = s.aiEmptyResponseError,
            genericErrorMessage = s.aiGenericError,
            onActionCalculated = onActionCalculated,
            isRetry = false
        )
        inputText = ""
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (isRecording) cancelRecording()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(38.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.aiAssistantTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = s.aiAssistantSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        val next = !ttsEnabled
                        ttsEnabled = next
                        if (!next) ttsInstance?.stop()
                    },
                    modifier = Modifier.testTag("ai_tts_toggle_button")
                ) {
                    Icon(
                        imageVector = if (ttsEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = if (ttsEnabled) s.aiTtsOnDesc else s.aiTtsOffDesc,
                        tint = if (ttsEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (uiState.messages.isNotEmpty() && !isBusy && !isRecording) {
                    IconButton(
                        onClick = {
                            ttsInstance?.stop()
                            viewModel.clearConversation()
                        },
                        modifier = Modifier.testTag("ai_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = s.aiClearChatDesc,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = {
                        if (isRecording) cancelRecording()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("ai_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = s.close,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!contextLabel.isNullOrBlank() && !simulationContext.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = s.aiContextBadge(contextLabel),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Messages or Empty Suggestions
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 220.dp, max = 380.dp)
            ) {
                if (uiState.messages.isEmpty() && uiState.responseState is AiResponseState.Idle) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = s.aiEmptyHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (!simulationContext.isNullOrBlank()) {
                                AssistChip(
                                    onClick = { submitText(s.aiSuggestionAnalyze) },
                                    label = {
                                        Text(
                                            text = s.aiSuggestionAnalyze,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("ai_chip_analyze")
                                )
                            }
                            AssistChip(
                                onClick = { submitText(s.aiSuggestionVoiceCredit) },
                                label = {
                                    Text(
                                        text = s.aiSuggestionVoiceCredit,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("ai_chip_voice_credit")
                            )
                            AssistChip(
                                onClick = { submitText(s.aiSuggestionVoiceInterest) },
                                label = {
                                    Text(
                                        text = s.aiSuggestionVoiceInterest,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("ai_chip_voice_interest")
                            )
                            AssistChip(
                                onClick = { submitText(s.aiSuggestionCompareAddm) },
                                label = {
                                    Text(
                                        text = s.aiSuggestionCompareAddm,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("ai_chip_addm")
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uiState.messages, key = { it.id }) { msg ->
                            ChatBubble(
                                message = msg,
                                voiceBadgeLabel = s.aiVoiceLabel,
                                onOpenCalculatedResult = onOpenCalculatedResult
                            )
                        }

                        when (val state = uiState.responseState) {
                            AiResponseState.Idle -> Unit
                            AiResponseState.Loading -> {
                                item(key = "ai_loading") {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Text(
                                                text = "...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            is AiResponseState.Streaming -> {
                                item(key = "ai_streaming") {
                                    ChatBubble(
                                        message = AiChatMessage(
                                            id = -1L,
                                            isUser = false,
                                            text = state.text
                                        ),
                                        voiceBadgeLabel = s.aiVoiceLabel,
                                        onOpenCalculatedResult = onOpenCalculatedResult
                                    )
                                }
                            }
                            is AiResponseState.Error -> {
                                item(key = "ai_error") {
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ErrorOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = state.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (uiState.canRetry) {
                                                TextButton(
                                                    onClick = {
                                                        viewModel.retryLastRequest(
                                                            timeoutErrorMessage = s.aiTimeoutError,
                                                            emptyResponseMessage = s.aiEmptyResponseError,
                                                            genericErrorMessage = s.aiGenericError,
                                                            onActionCalculated = onActionCalculated
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("ai_retry_button")
                                                ) {
                                                    Text(
                                                        text = s.aiRetryBtn,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (micError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = micError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Input Row OR Live Voice Recording Bar
            if (isRecording) {
                VoiceRecordingBar(
                    seconds = recordingSeconds,
                    statusLabel = s.aiListeningStatus,
                    cancelDesc = s.aiMicCancelDesc,
                    stopDesc = s.aiMicStopDesc,
                    onCancel = { cancelRecording() },
                    onStopAndSend = { stopAndSubmitRecording() }
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                text = s.aiInputPlaceholder,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        maxLines = 3,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_prompt_input")
                    )
                    FilledTonalIconButton(
                        onClick = { onMicClicked() },
                        enabled = !isBusy,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_mic_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = s.aiMicStartDesc
                        )
                    }
                    FilledIconButton(
                        onClick = { submitText(inputText) },
                        enabled = !isBusy && inputText.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = s.aiSendDesc
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun VoiceRecordingBar(
    seconds: Int,
    statusLabel: String,
    cancelDesc: String,
    stopDesc: String,
    onCancel: () -> Unit,
    onStopAndSend: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "voice_pulse")
    val dotColor by pulse.animateColor(
        initialValue = MaterialTheme.colorScheme.error,
        targetValue = MaterialTheme.colorScheme.error.copy(alpha = 0.28f),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_color"
    )
    val formattedTime = String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60)

    Surface(
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "$statusLabel $formattedTime",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            IconButton(
                onClick = onCancel,
                modifier = Modifier.testTag("ai_mic_cancel_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = cancelDesc,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledIconButton(
                onClick = onStopAndSend,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("ai_mic_stop_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = stopDesc
                )
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: AiChatMessage,
    voiceBadgeLabel: String,
    onOpenCalculatedResult: (AiCalculationAction) -> Unit
) {
    val alignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart
    val containerColor = if (message.isUser) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }
    val contentColor = if (message.isUser) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val shape = RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = if (message.isUser) 16.dp else 4.dp,
        bottomEnd = if (message.isUser) 4.dp else 16.dp
    )

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        Surface(
            color = containerColor,
            shape = shape,
            modifier = Modifier.widthIn(max = 328.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (message.isUser && message.isVoiceInput) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = contentColor.copy(alpha = 0.78f),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = voiceBadgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.78f)
                        )
                    }
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor
                )
                message.calculatedAction?.let { action ->
                    CalculatedActionCard(
                        action = action,
                        onOpen = { onOpenCalculatedResult(action) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CalculatedActionCard(
    action: AiCalculationAction,
    onOpen: () -> Unit
) {
    val s = appStrings()
    val (title, icon) = when (action) {
        is AiCalculationAction.Credit -> s.aiCalcCardCreditTitle to Icons.Rounded.DirectionsCar
        is AiCalculationAction.Interest -> s.aiCalcCardInterestTitle to Icons.Rounded.Percent
        is AiCalculationAction.Insurance -> s.aiCalcCardInsuranceTitle to Icons.Rounded.Shield
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            when (action) {
                is AiCalculationAction.Credit -> {
                    val res = action.result
                    ResultRowPair(
                        label = s.aiCalcCardInstallmentLabel,
                        value = CreditCalculator.formatRupiah(res.angsuranBulat.toDouble())
                    )
                    ResultRowPair(
                        label = s.aiCalcCardTdpLabel,
                        value = CreditCalculator.formatRupiah(res.tdpBulat.toDouble())
                    )
                    Text(
                        text = "${res.input.paket.label} • ${res.tenorBulan} ${s.monthShort} • ${res.skemaPembayaranSingkat}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                is AiCalculationAction.Interest -> {
                    val res = action.result
                    ResultRowPair(
                        label = res.inputLabel,
                        value = InterestConverter.formatRate4(res.inputRateAnnual)
                    )
                    ResultRowPair(
                        label = res.outputLabel,
                        value = InterestConverter.formatRate4(res.outputRateAnnual)
                    )
                    Text(
                        text = "${res.timing.shortLabel} • ${res.tenorBulan} ${s.monthShort}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                is AiCalculationAction.Insurance -> {
                    val res = action.result
                    ResultRowPair(
                        label = s.aiCalcCardAllRiskLabel,
                        value = CreditCalculator.formatRupiah(res.totalAllRisk)
                    )
                    ResultRowPair(
                        label = s.aiCalcCardTloLabel,
                        value = CreditCalculator.formatRupiah(res.totalTlo)
                    )
                    Text(
                        text = "${res.input.wilayah.shortLabel} • ${res.tenorTahun} ${s.yearsLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FilledTonalButton(
                onClick = onOpen,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("ai_open_result_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = s.aiOpenResultBtn,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ResultRowPair(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}
