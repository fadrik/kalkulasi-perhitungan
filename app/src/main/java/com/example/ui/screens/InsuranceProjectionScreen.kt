package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import com.example.ui.components.RiderMultiSelectField
import com.example.ui.components.RupiahTextField
import com.example.ui.components.SectionCard
import com.example.ui.i18n.appStrings
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AmberTlo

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
                                context.startActivity(Intent.createChooser(sendIntent, s.insuranceShareChooser))
                            },
                            modifier = Modifier.testTag("insurance_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = s.share,
                                tint = AccentCyan
                            )
                        }
                    }
                    IconButton(
                        onClick = onReset,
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
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        optionLabel = { s.kategoriLabel(it) },
                        onOptionSelected = onKategoriChange,
                        testTag = "ins_dropdown_kategori"
                    )

                    AppDropdownField(
                        label = s.regionLabel,
                        selectedValue = input.wilayah,
                        options = Wilayah.entries,
                        optionLabel = { s.wilayahLabel(it) },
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
                        optionLabel = { s.tjhLabel(it) },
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
                        optionLabel = { "$it ${s.yearsLabel}" },
                        onOptionSelected = onTenorChange,
                        testTag = "ins_dropdown_tenor"
                    )

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = onCalculate,
                        shape = MaterialTheme.shapes.medium,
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

                AnimatedVisibility(
                    visible = result != null,
                    enter = fadeIn() + slideInVertically { it / 6 }
                ) {
                    if (result != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Dual Total Cards
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val accent = com.example.ui.theme.LocalAccentColor.current
                                TotalProjectionCard(
                                    label = s.insuranceTotalAllRisk(result.tenorTahun),
                                    value = CreditCalculator.formatRupiah(result.totalAllRisk),
                                    colors = listOf(accent.primaryLight, accent.primaryLightEnd),
                                    modifier = Modifier.weight(1f)
                                )
                                TotalProjectionCard(
                                    label = s.insuranceTotalTlo(result.tenorTahun),
                                    value = CreditCalculator.formatRupiah(result.totalTlo),
                                    colors = listOf(AmberTlo, Color(0xFFB45309)),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Yearly cards
                            result.years.forEach { yearItem ->
                                YearProjectionCard(
                                    item = yearItem,
                                    hasTjh = result.tjhNominal > 0.0,
                                    ridersCount = result.selectedRiders.size,
                                    hasOtherManual = result.asuransiLainNominal > 0.0
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TotalProjectionCard(
    label: String,
    value: String,
    colors: List<Color>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(Brush.linearGradient(colors = colors))
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
                        text = "$extLabel${CreditCalculator.formatPercent(item.totalRateAllRisk * 100)}",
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
                        text = "$extLabel${CreditCalculator.formatPercent(item.totalRateTlo * 100)}",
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
