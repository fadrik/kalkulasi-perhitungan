package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CreditCalculator
import com.example.domain.InsuranceProjectionCalculator
import com.example.domain.InsuranceYearProjection
import com.example.model.InsuranceRider
import com.example.model.JenisAsuransi
import com.example.model.KategoriKendaraan
import com.example.model.TjhOption
import com.example.model.Wilayah
import com.example.ui.InsuranceProjectionUiState
import com.example.ui.components.AppDropdownField
import com.example.ui.components.InsuranceTypeBadge
import com.example.ui.components.ResetConfirmationDialog
import com.example.ui.components.RiderMultiSelectField
import com.example.ui.components.RupiahTextField
import com.example.ui.components.SectionCard
import com.example.ui.components.appCardBorder
import com.example.ui.components.appCardTonalElevation
import com.example.ui.i18n.appStrings
import com.example.ui.theme.AppAccentColor
import com.example.ui.theme.AppDesignModel
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalAccentColor
import com.example.ui.theme.LocalDesignModel
import com.example.ui.theme.rememberExpressiveButtonShape

private val TENOR_YEARS = (1..8).toList()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsuranceProjectionScreen(
    uiState: InsuranceProjectionUiState,
    onKategoriChange: (KategoriKendaraan) -> Unit,
    onWilayahChange: (Wilayah) -> Unit,
    onOtrChange: (String) -> Unit,
    onTjhOptionChange: (TjhOption) -> Unit,
    onToggleRider: (InsuranceRider) -> Unit,
    onClearRiders: () -> Unit,
    onAsuransiLainChange: (String) -> Unit,
    onTenorChange: (Int) -> Unit,
    onCalculate: () -> Unit,
    onReset: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenAiAssistant: () -> Unit = {},
    contentWindowInsets: WindowInsets = WindowInsets.statusBars,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val s = appStrings()
    val input = uiState.input
    val result = uiState.result
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = contentWindowInsets,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = s.insuranceTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = s.insuranceSubtitle,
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
                        modifier = Modifier.testTag("insurance_open_ai_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = s.aiOpenDesc,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (result != null) {
                        IconButton(
                            onClick = {
                                val text = InsuranceProjectionCalculator.buildShareText(result)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_SUBJECT, s.insuranceShareSubject(result.tenorTahun))
                                    putExtra(Intent.EXTRA_TEXT, text)
                                    type = "text/plain"
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(sendIntent, s.insuranceShareChooser))
                                }
                            },
                            modifier = Modifier.testTag("insurance_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = s.share,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.testTag("insurance_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = s.reset,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("insurance_settings_button")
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
            val kategoriLabel = remember(s) { { value: KategoriKendaraan -> s.kategoriLabel(value) } }
            val wilayahLabel = remember(s) { { value: Wilayah -> s.wilayahLabel(value) } }
            val tjhLabel = remember(s) { { value: TjhOption -> s.tjhLabel(value) } }
            val tenorLabel = remember(s) { { value: Int -> "$value ${s.yearsLabel}" } }

            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionCard(
                    title = s.insuranceCardTitle,
                    subtitle = s.insuranceCardSubtitle,
                    icon = Icons.Rounded.Shield
                ) {
                    AppDropdownField(
                        label = s.insuranceVehicleTypeLabel,
                        selectedValue = input.kategori,
                        options = KategoriKendaraan.entries,
                        optionLabel = kategoriLabel,
                        onOptionSelected = onKategoriChange,
                        testTag = "ins_dropdown_kategori"
                    )

                    AppDropdownField(
                        label = s.regionLabel,
                        selectedValue = input.wilayah,
                        options = Wilayah.entries,
                        optionLabel = wilayahLabel,
                        onOptionSelected = onWilayahChange,
                        testTag = "ins_dropdown_wilayah"
                    )

                    RupiahTextField(
                        label = s.otrPriceLabel,
                        value = input.otrText,
                        onValueChange = onOtrChange,
                        placeholder = s.insuranceOtrPlaceholder,
                        errorText = uiState.otrError?.let(s::translateValidationError),
                        testTag = "ins_input_otr"
                    )

                    AppDropdownField(
                        label = s.tjhLabel,
                        selectedValue = input.tjhOption,
                        options = TjhOption.entries,
                        optionLabel = tjhLabel,
                        onOptionSelected = onTjhOptionChange,
                        testTag = "ins_dropdown_tjh"
                    )

                    RiderMultiSelectField(
                        selectedRiders = input.selectedRiders,
                        wilayah = input.wilayah,
                        onToggleRider = onToggleRider,
                        onClearRiders = onClearRiders,
                        testTag = "ins_dropdown_riders"
                    )

                    RupiahTextField(
                        label = s.insuranceManualOtherLabel,
                        value = input.asuransiLainText,
                        onValueChange = onAsuransiLainChange,
                        placeholder = s.insuranceOtherPlaceholder,
                        testTag = "ins_input_asuransi_lain"
                    )

                    AppDropdownField(
                        label = s.tenorLabel,
                        selectedValue = input.tenorTahun,
                        options = TENOR_YEARS,
                        optionLabel = tenorLabel,
                        onOptionSelected = onTenorChange,
                        testTag = "ins_dropdown_tenor"
                    )

                    Spacer(Modifier.height(4.dp))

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
                            .testTag("ins_calculate_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = s.insuranceCalculateBtn,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (result != null) {
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(ExpressiveMotion.effectsDefault) +
                            slideInVertically(ExpressiveMotion.spatialSlide) { it / 6 }
                    ) {
                        InsuranceSummaryGradientCard(
                            title = s.insuranceSummaryTitle(result.tenorTahun),
                            regionLabel = result.input.wilayah.shortLabel,
                            totalAllRiskLabel = s.insuranceTotalAllRisk(result.tenorTahun),
                            totalAllRiskValue = CreditCalculator.formatRupiah(result.totalAllRisk),
                            totalTloLabel = s.insuranceTotalTlo(result.tenorTahun),
                            totalTloValue = CreditCalculator.formatRupiah(result.totalTlo),
                            totalDiffLabel = s.insuranceTotalDiffLabel,
                            totalDiffValue = CreditCalculator.formatRupiah(
                                (result.totalAllRisk - result.totalTlo).coerceAtLeast(0.0)
                            )
                        )
                    }

                    for (yearItem in result.years) {
                        key(yearItem.tahunKe) {
                            YearProjectionCard(
                                item = yearItem,
                                hasTjh = result.tjhNominal > 0.0,
                                ridersCount = result.selectedRiders.size,
                                hasOtherManual = result.asuransiLainNominal > 0.0
                            )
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

@Composable
private fun InsuranceSummaryGradientCard(
    title: String,
    regionLabel: String,
    totalAllRiskLabel: String,
    totalAllRiskValue: String,
    totalTloLabel: String,
    totalTloValue: String,
    totalDiffLabel: String,
    totalDiffValue: String
) {
    val accent = LocalAccentColor.current
    val designModel = LocalDesignModel.current
    val isMinimal = designModel == AppDesignModel.MINIMAL_CLEAN
    val primaryTextColor = if (isMinimal) MaterialTheme.colorScheme.onSurface else Color.White
    val mutedTextColor = if (isMinimal) MaterialTheme.colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.80f)
    val dividerColor = if (isMinimal) MaterialTheme.colorScheme.outlineVariant else Color.White.copy(alpha = 0.22f)
    val highlightValueColor = if (isMinimal) MaterialTheme.colorScheme.primary else Color.White
    val cardShape = MaterialTheme.shapes.extraLarge

    val cardBackgroundModifier = when (designModel) {
        AppDesignModel.MATERIAL_3 -> Modifier
            .clip(cardShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(accent.primaryLight, accent.primaryLightEnd)
                )
            )
            .then(
                if (accent == AppAccentColor.BLACK) {
                    Modifier.border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.14f),
                        shape = cardShape
                    )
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
            .then(cardBackgroundModifier)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = primaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = if (isMinimal) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.2f),
                    shape = if (designModel == AppDesignModel.BENTO_TEGAS) RoundedCornerShape(4.dp) else RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = regionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isMinimal) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            HorizontalDivider(color = dividerColor)

            InsuranceSummaryRow(
                label = totalAllRiskLabel,
                value = totalAllRiskValue,
                primaryTextColor = primaryTextColor,
                mutedTextColor = mutedTextColor
            )
            HorizontalDivider(color = dividerColor)

            InsuranceSummaryRow(
                label = totalTloLabel,
                value = totalTloValue,
                primaryTextColor = primaryTextColor,
                mutedTextColor = mutedTextColor
            )
            HorizontalDivider(color = dividerColor)

            InsuranceSummaryRow(
                label = totalDiffLabel,
                value = totalDiffValue,
                highlight = true,
                primaryTextColor = primaryTextColor,
                mutedTextColor = mutedTextColor,
                highlightValueColor = highlightValueColor
            )
        }
    }
}

@Composable
private fun InsuranceSummaryRow(
    label: String,
    value: String,
    highlight: Boolean = false,
    primaryTextColor: Color = Color.White,
    mutedTextColor: Color = Color.White.copy(alpha = 0.80f),
    highlightValueColor: Color = primaryTextColor
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
            color = if (highlight) primaryTextColor else mutedTextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.48f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (highlight) highlightValueColor else primaryTextColor,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.weight(0.52f)
        )
    }
}

@Composable
private fun YearProjectionCard(
    item: InsuranceYearProjection,
    hasTjh: Boolean,
    ridersCount: Int,
    hasOtherManual: Boolean
) {
    val s = appStrings()
    val tags = buildList {
        if (hasTjh) add("TJH")
        if (ridersCount > 0) add("+$ridersCount")
        if (hasOtherManual) add(s.insuranceExtOtherShort)
    }
    val extLabel = if (tags.isNotEmpty()) "(${tags.joinToString(", ")}) " else ""
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = appCardTonalElevation(),
        border = appCardBorder()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.insuranceYearHeading(item.tahunKe),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = s.insuranceCoverageBadge(item.nilaiPertanggunganPersen),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            ProjectionDataRow(s.insuranceMarketValueLabel, CreditCalculator.formatRupiah(item.hargaPasarUnit))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    InsuranceTypeBadge(jenis = JenisAsuransi.ALL_RISK, label = "ALL RISK")
                    Text(
                        text = "$extLabel${CreditCalculator.formatInsuranceRatePercent(item.totalRateAllRisk * 100)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = CreditCalculator.formatRupiah(item.premiAllRisk),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    InsuranceTypeBadge(jenis = JenisAsuransi.TLO, label = "TLO")
                    Text(
                        text = "$extLabel${CreditCalculator.formatInsuranceRatePercent(item.totalRateTlo * 100)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = CreditCalculator.formatRupiah(item.premiTlo),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ProjectionDataRow(
                label = s.insurancePremiumDiffLabel,
                value = CreditCalculator.formatRupiah(item.selisihPremi),
                highlight = true
            )
        }
    }
}

@Composable
private fun ProjectionDataRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}
