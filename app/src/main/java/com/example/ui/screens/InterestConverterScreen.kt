package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.ConversionMode
import com.example.domain.InstallmentTiming
import com.example.domain.InterestConverter
import com.example.ui.InterestConverterUiState
import com.example.ui.components.CompactOutlinedTextField
import com.example.ui.components.DecimalTextField
import com.example.ui.components.ResetConfirmationDialog
import com.example.ui.components.SectionCard
import com.example.ui.components.appCardBorder
import com.example.ui.i18n.appStrings
import com.example.ui.theme.AppAccentColor
import com.example.ui.theme.AppDesignModel
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAccentColor
import com.example.ui.theme.LocalDesignModel
import com.example.ui.theme.rememberExpressiveButtonShape
import kotlinx.coroutines.launch

private val QUICK_TENOR_MONTHS = listOf(12, 24, 36, 48, 60, 72, 84)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InterestConverterScreen(
    uiState: InterestConverterUiState,
    onModeChange: (ConversionMode) -> Unit,
    onTimingChange: (InstallmentTiming) -> Unit,
    onRateChange: (String) -> Unit,
    onTenorChange: (String) -> Unit,
    onCalculate: () -> Unit,
    onSwapWithResult: () -> Unit,
    onReset: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenAiAssistant: () -> Unit = {},
    contentWindowInsets: WindowInsets = WindowInsets.statusBars,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val s = appStrings()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val input = uiState.input
    val result = uiState.result
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = contentWindowInsets,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = s.interestTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = s.interestSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenAiAssistant,
                        modifier = Modifier.testTag("interest_open_ai_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = s.aiOpenDesc,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.testTag("interest_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = s.reset,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("interest_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = s.settingsAndInfo,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionCard(
                    title = s.interestCardTitle,
                    subtitle = s.interestCardSubtitle,
                    icon = Icons.Rounded.Percent
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = s.interestModeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ConversionMode.entries.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = input.mode == mode,
                                    onClick = { onModeChange(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = ConversionMode.entries.size
                                    ),
                                    modifier = Modifier.testTag("interest_mode_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = s.conversionModeLabel(mode),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = s.interestTimingLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            InstallmentTiming.entries.forEachIndexed { index, timing ->
                                SegmentedButton(
                                    selected = input.timing == timing,
                                    onClick = { onTimingChange(timing) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = InstallmentTiming.entries.size
                                    ),
                                    modifier = Modifier.testTag("interest_timing_${timing.name.lowercase()}")
                                ) {
                                    Text(
                                        text = s.installmentTimingLabel(timing),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DecimalTextField(
                            label = s.interestRateLabel,
                            value = input.rateText,
                            onValueChange = onRateChange,
                            placeholder = "10.5",
                            modifier = Modifier.weight(1f),
                            testTag = "interest_input_rate"
                        )
                        CompactOutlinedTextField(
                            value = input.tenorBulanText,
                            onValueChange = onTenorChange,
                            label = {
                                Text(
                                    text = s.interestTenorLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            placeholder = {
                                Text(
                                    text = "12",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("interest_input_tenor")
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QUICK_TENOR_MONTHS.forEach { months ->
                            FilterChip(
                                selected = input.tenorBulanText == months.toString(),
                                onClick = { onTenorChange(months.toString()) },
                                label = { Text("$months ${s.monthShort}", maxLines = 1, softWrap = false) }
                            )
                        }
                    }

                    if (uiState.errorMessage != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = s.translateValidationError(uiState.errorMessage),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    val (calcShape, calcInteraction) = rememberExpressiveButtonShape(
                        restRadius = 24.dp,
                        pressedRadius = 12.dp
                    )
                    Button(
                        onClick = onCalculate,
                        shape = calcShape,
                        interactionSource = calcInteraction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("interest_calculate_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = s.interestCalculateBtn,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                AnimatedVisibility(
                    visible = result != null,
                    enter = fadeIn(ExpressiveMotion.effectsDefault) +
                        slideInVertically(ExpressiveMotion.spatialSlide) { it / 6 }
                ) {
                    if (result != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val accent = LocalAccentColor.current
                            val designModel = LocalDesignModel.current
                            val isMinimal = designModel == AppDesignModel.MINIMAL_CLEAN
                            val labelColor = if (isMinimal) MaterialTheme.colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.80f)
                            val primaryValueColor = if (isMinimal) MaterialTheme.colorScheme.primary else Color.White
                            val valueColor = if (isMinimal) MaterialTheme.colorScheme.onSurface else Color.White
                            val dividerColor = if (isMinimal) MaterialTheme.colorScheme.outlineVariant else Color.White.copy(alpha = 0.22f)
                            val cardShape = MaterialTheme.shapes.extraLarge
                            val heroModifier = when (designModel) {
                                AppDesignModel.MATERIAL_3 -> Modifier
                                    .clip(cardShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(accent.primaryLight, accent.primaryLightEnd)
                                        )
                                    )
                                    .then(
                                        if (accent == AppAccentColor.BLACK) {
                                            Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), cardShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                AppDesignModel.MINIMAL_CLEAN -> Modifier
                                    .clip(cardShape)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(appCardBorder(), cardShape)
                                AppDesignModel.BENTO_TEGAS -> Modifier
                                    .clip(cardShape)
                                    .background(accent.primaryLight)
                                    .border(
                                        width = 1.5.dp,
                                        color = if (accent == AppAccentColor.BLACK) {
                                            Color.White.copy(alpha = 0.28f)
                                        } else {
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                                        },
                                        shape = cardShape
                                    )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(heroModifier)
                                    .padding(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val outLabel = if (result.mode == ConversionMode.FLAT_TO_EFF) s.interestEffAnnual else s.interestFlatAnnual
                                    val inLabel = if (result.mode == ConversionMode.FLAT_TO_EFF) s.interestFlatAnnual else s.interestEffAnnual
                                    Text(
                                        text = outLabel.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isMinimal) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.82f),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = InterestConverter.formatRate4(result.outputRateAnnual),
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontFamily = JetBrainsMonoFamily
                                        ),
                                        color = primaryValueColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    HorizontalDivider(color = dividerColor)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = inLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = labelColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = InterestConverter.formatRate4(result.inputRateAnnual),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = valueColor,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = s.interestSchemeTenorLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = labelColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${result.timing.shortLabel}  •  ${result.tenorBulan} ${s.monthsLabel}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = valueColor,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val (swapShape, swapInteraction) = rememberExpressiveButtonShape(
                                    restRadius = 22.dp,
                                    pressedRadius = 11.dp
                                )
                                OutlinedButton(
                                    onClick = onSwapWithResult,
                                    shape = swapShape,
                                    interactionSource = swapInteraction,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("interest_swap_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = s.interestSwapBtn,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                val (copyShape, copyInteraction) = rememberExpressiveButtonShape(
                                    restRadius = 22.dp,
                                    pressedRadius = 11.dp
                                )
                                OutlinedButton(
                                    onClick = {
                                        val outLabel = if (result.mode == ConversionMode.FLAT_TO_EFF) s.interestEffAnnual else s.interestFlatAnnual
                                        val inLabel = if (result.mode == ConversionMode.FLAT_TO_EFF) s.interestFlatAnnual else s.interestEffAnnual
                                        val copyText = "${s.conversionModeLabel(result.mode)} (${result.timing.shortLabel}, ${result.tenorBulan} ${s.monthShort})\n" +
                                            "$inLabel: ${InterestConverter.formatRate4(result.inputRateAnnual)}\n" +
                                            "$outLabel: ${InterestConverter.formatRate4(result.outputRateAnnual)}"
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText(s.interestTitle, copyText))
                                        scope.launch {
                                            snackbarHostState.showSnackbar(s.interestCopiedMsg)
                                        }
                                    },
                                    shape = copyShape,
                                    interactionSource = copyInteraction,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("interest_copy_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = s.copy,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = s.interestCopyResultBtn,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showResetConfirm) {
        ResetConfirmationDialog(
            title = s.resetConfirmTitle,
            message = s.resetConfirmMsg,
            confirmText = s.resetConfirmBtn,
            cancelText = s.cancel,
            onConfirm = {
                showResetConfirm = false
                onReset()
            },
            onDismiss = { showResetConfirm = false }
        )
    }
}
