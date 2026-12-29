package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.InsuranceRider
import com.example.model.JenisAsuransi
import com.example.model.KategoriKendaraan
import com.example.model.MetodePerhitungan
import com.example.model.PaketKredit
import com.example.model.TjhOption
import com.example.model.Wilayah
import com.example.ui.CreditSimulationUiState
import com.example.ui.components.AppDropdownField
import com.example.ui.components.DecimalTextField
import com.example.ui.components.OptionCheckboxRow
import com.example.ui.components.ResetConfirmationDialog
import com.example.ui.components.RiderMultiSelectField
import com.example.ui.components.RupiahTextField
import com.example.ui.components.SectionCard
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.rememberExpressiveButtonShape

private val TENOR_OPTIONS = listOf(12, 24, 36, 48, 60, 72, 84)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InputScreen(
    uiState: CreditSimulationUiState,
    onPaketChange: (PaketKredit) -> Unit,
    onWilayahChange: (Wilayah) -> Unit,
    onKategoriChange: (KategoriKendaraan) -> Unit,
    onNamaUnitChange: (String) -> Unit,
    onOtrChange: (String) -> Unit,
    onTenorChange: (Int) -> Unit,
    onJenisAsuransiChange: (JenisAsuransi) -> Unit,
    onBungaForYearChange: (Int, String) -> Unit,
    onProvisiForYearChange: (Int, String) -> Unit,
    onAdminChange: (String) -> Unit,
    onTjhChange: (TjhOption) -> Unit,
    onToggleRider: (InsuranceRider) -> Unit,
    onClearRiders: () -> Unit,
    onAsuransiLainChange: (String) -> Unit,
    onMetodeChange: (MetodePerhitungan) -> Unit,
    onDpPersenChange: (String) -> Unit,
    onTdpTargetChange: (String) -> Unit,
    onAngsuranTargetChange: (String) -> Unit,
    onAdminMasukPhChange: (Boolean) -> Unit,
    onProvisiMasukPhChange: (Boolean) -> Unit,
    onAsuransiMasukPhChange: (Boolean) -> Unit,
    onPakaiAddbChange: (Boolean) -> Unit,
    onCalculate: () -> Unit,
    onReset: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenAiAssistant: () -> Unit = {},
    onOpenCloudSync: () -> Unit = {},
    isCloudSignedIn: Boolean = false,
    contentWindowInsets: WindowInsets = WindowInsets.safeDrawing,
    applyBottomBarNavPadding: Boolean = true,
    modifier: Modifier = Modifier
) {
    val input = uiState.input
    val s = appStrings()
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }
    var phSectionExpanded by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = contentWindowInsets,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = s.creditTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = s.creditSubtitle,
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
                        modifier = Modifier.testTag("open_ai_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = s.aiOpenDesc,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onOpenCloudSync,
                        modifier = Modifier.testTag("open_cloud_sync_button")
                    ) {
                        Icon(
                            imageVector = if (isCloudSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudQueue,
                            contentDescription = s.cloudOpenDesc,
                            tint = if (isCloudSignedIn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.testTag("reset_form_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = s.reset,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = s.settingsAndInfo,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val isWide = maxWidth >= 720.dp
            val maxContentWidth = if (isWide) 960.dp else 640.dp
            val listState = rememberLazyListState()
            val otrErrorText = uiState.otrError?.let(s::translateValidationError)
            val targetErrorText = uiState.targetError?.let(s::translateValidationError)
            val phSummary = remember(
                input.isFullAsuPH,
                input.adminMasukPH,
                input.isAdminPhEnabled,
                input.provisiMasukPH,
                input.asuransiMasukPH,
                input.pakaiADDB,
                input.isAddbEnabled,
                s
            ) {
                buildList {
                    if (input.isFullAsuPH) {
                        add(s.creditPhPackageCSummary)
                    } else {
                        if (input.adminMasukPH && input.isAdminPhEnabled) add(s.resultTableAdmin)
                        if (input.provisiMasukPH) add(s.resultTableProvision)
                        if (input.asuransiMasukPH) add(s.navAsuransi)
                    }
                    if (input.pakaiADDB && input.isAddbEnabled) add("ADDB")
                }.let { parts ->
                    if (parts.isEmpty()) s.creditPhDefaultSummary else parts.joinToString(" • ")
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .widthIn(max = maxContentWidth),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (isWide) {
                    item(key = "wide_sections") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                VehicleAndPackageSection(
                                    paket = input.paket,
                                    wilayah = input.wilayah,
                                    kategori = input.kategori,
                                    namaUnit = input.namaUnit,
                                    otrText = input.otrText,
                                    tenorBulan = input.tenorBulan,
                                    effectiveJenisAsuransi = input.effectiveJenisAsuransi,
                                    isSmartcash = input.isSmartcash,
                                    otrError = otrErrorText,
                                    onPaketChange = onPaketChange,
                                    onWilayahChange = onWilayahChange,
                                    onKategoriChange = onKategoriChange,
                                    onNamaUnitChange = onNamaUnitChange,
                                    onOtrChange = onOtrChange,
                                    onTenorChange = onTenorChange,
                                    onJenisAsuransiChange = onJenisAsuransiChange
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                FinancingTermsSection(
                                    input = input,
                                    targetError = targetErrorText,
                                    onBungaForYearChange = onBungaForYearChange,
                                    onProvisiForYearChange = onProvisiForYearChange,
                                    onAdminChange = onAdminChange,
                                    onTjhChange = onTjhChange,
                                    onToggleRider = onToggleRider,
                                    onClearRiders = onClearRiders,
                                    onAsuransiLainChange = onAsuransiLainChange,
                                    onMetodeChange = onMetodeChange,
                                    onDpPersenChange = onDpPersenChange,
                                    onTdpTargetChange = onTdpTargetChange,
                                    onAngsuranTargetChange = onAngsuranTargetChange
                                )
                            }
                        }
                    }
                } else {
                    item(key = "vehicle_section") {
                        VehicleAndPackageSection(
                            paket = input.paket,
                            wilayah = input.wilayah,
                            kategori = input.kategori,
                            namaUnit = input.namaUnit,
                            otrText = input.otrText,
                            tenorBulan = input.tenorBulan,
                            effectiveJenisAsuransi = input.effectiveJenisAsuransi,
                            isSmartcash = input.isSmartcash,
                            otrError = otrErrorText,
                            onPaketChange = onPaketChange,
                            onWilayahChange = onWilayahChange,
                            onKategoriChange = onKategoriChange,
                            onNamaUnitChange = onNamaUnitChange,
                            onOtrChange = onOtrChange,
                            onTenorChange = onTenorChange,
                            onJenisAsuransiChange = onJenisAsuransiChange
                        )
                    }

                    item(key = "financing_section") {
                        FinancingTermsSection(
                            input = input,
                            targetError = targetErrorText,
                            onBungaForYearChange = onBungaForYearChange,
                            onProvisiForYearChange = onProvisiForYearChange,
                            onAdminChange = onAdminChange,
                            onTjhChange = onTjhChange,
                            onToggleRider = onToggleRider,
                            onClearRiders = onClearRiders,
                            onAsuransiLainChange = onAsuransiLainChange,
                            onMetodeChange = onMetodeChange,
                            onDpPersenChange = onDpPersenChange,
                            onTdpTargetChange = onTdpTargetChange,
                            onAngsuranTargetChange = onAngsuranTargetChange
                        )
                    }
                }

                // Pengaturan Biaya Masuk PH (Collapsible)
                item(key = "ph_section") {
                    SectionCard(
                        title = s.phSectionTitle,
                        subtitle = s.phSectionSubtitle,
                        icon = Icons.Rounded.Tune,
                        collapsible = true,
                        expanded = phSectionExpanded,
                        onToggleExpand = { phSectionExpanded = !phSectionExpanded },
                        collapsedSummary = phSummary
                    ) {
                        if (input.isFullAsuPH) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = s.packageCNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        OptionCheckboxRow(
                            label = s.adminPhLabel,
                            checked = input.adminMasukPH,
                            enabled = input.isAdminPhEnabled,
                            helperText = if (input.isAdminPhEnabled) s.adminPhEnabledHelper else s.adminPhDisabledHelper,
                            onCheckedChange = onAdminMasukPhChange,
                            testTag = "checkbox_admin_ph"
                        )
                        OptionCheckboxRow(
                            label = s.provisiPhLabel,
                            checked = input.provisiMasukPH,
                            onCheckedChange = onProvisiMasukPhChange,
                            testTag = "checkbox_provisi_ph"
                        )
                        OptionCheckboxRow(
                            label = s.asuransiPhLabel,
                            checked = if (input.isSmartcash) false else input.asuransiMasukPH,
                            enabled = input.isAsuPhEnabled,
                            helperText = when {
                                input.isSmartcash -> s.asuransiPhFreeHelper
                                input.isFullAsuPH -> s.asuransiPhFullHelper
                                else -> s.asuransiPhPartialHelper
                            },
                            onCheckedChange = onAsuransiMasukPhChange,
                            testTag = "checkbox_asuransi_ph"
                        )
                        OptionCheckboxRow(
                            label = s.addbLabel,
                            checked = input.pakaiADDB,
                            enabled = input.isAddbEnabled,
                            helperText = if (input.isAddbEnabled) s.addbEnabledHelper else s.addbDisabledHelper,
                            onCheckedChange = onPakaiAddbChange,
                            testTag = "checkbox_addb"
                        )
                    }
                }

                item(key = "calculate_button") {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        val (calcBtnShape, calcBtnInteraction) = rememberExpressiveButtonShape(
                            restRadius = 24.dp,
                            pressedRadius = 12.dp
                        )
                        Button(
                            onClick = onCalculate,
                            shape = calcBtnShape,
                            interactionSource = calcBtnInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                                .testTag("calculate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = s.calculateSimulationBtn,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(
                        Modifier
                            .then(if (applyBottomBarNavPadding) Modifier.navigationBarsPadding() else Modifier)
                            .height(16.dp)
                    )
                }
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
private fun VehicleAndPackageSection(
    paket: PaketKredit,
    wilayah: Wilayah,
    kategori: KategoriKendaraan,
    namaUnit: String,
    otrText: String,
    tenorBulan: Int,
    effectiveJenisAsuransi: JenisAsuransi,
    isSmartcash: Boolean,
    otrError: String?,
    onPaketChange: (PaketKredit) -> Unit,
    onWilayahChange: (Wilayah) -> Unit,
    onKategoriChange: (KategoriKendaraan) -> Unit,
    onNamaUnitChange: (String) -> Unit,
    onOtrChange: (String) -> Unit,
    onTenorChange: (Int) -> Unit,
    onJenisAsuransiChange: (JenisAsuransi) -> Unit
) {
    val s = appStrings()
    val paketLabel = remember(s) { { value: PaketKredit -> s.paketLabel(value) } }
    val wilayahLabel = remember(s) { { value: Wilayah -> s.wilayahLabel(value) } }
    val kategoriLabel = remember(s) { { value: KategoriKendaraan -> s.kategoriLabel(value) } }
    val tenorLabel = remember(s) { { value: Int -> "$value ${s.monthsLabel} (${value / 12} ${s.yearsLabel})" } }
    val insuranceLabel = remember(s) { { value: JenisAsuransi -> s.jenisAsuransiDropdownLabel(value) } }
    val tenorOptions = remember(isSmartcash) { if (isSmartcash) listOf(12) else TENOR_OPTIONS }
    val insuranceOptions = remember(isSmartcash) {
        if (isSmartcash) listOf(JenisAsuransi.ALL_RISK, JenisAsuransi.TLO) else JenisAsuransi.entries
    }

    SectionCard(
        title = s.vehicleSectionTitle,
        subtitle = s.vehicleSectionSubtitle,
        icon = Icons.Rounded.DirectionsCar
    ) {
        AppDropdownField(
            label = s.packageLabel,
            selectedValue = paket,
            options = PaketKredit.entries,
            optionLabel = paketLabel,
            onOptionSelected = onPaketChange,
            testTag = "dropdown_paket"
        )

        if (isSmartcash) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = s.smartcashSummaryNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        AppDropdownField(
            label = s.regionLabel,
            selectedValue = wilayah,
            options = Wilayah.entries,
            optionLabel = wilayahLabel,
            onOptionSelected = onWilayahChange,
            testTag = "dropdown_wilayah"
        )

        AppDropdownField(
            label = s.vehicleCategoryLabel,
            selectedValue = kategori,
            options = KategoriKendaraan.entries,
            optionLabel = kategoriLabel,
            onOptionSelected = onKategoriChange,
            testTag = "dropdown_kategori"
        )

        OutlinedTextField(
            value = namaUnit,
            onValueChange = onNamaUnitChange,
            label = {
                Text(
                    text = s.unitNameLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            placeholder = {
                Text(
                    text = s.unitNamePlaceholder,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedLabelColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_nama_unit")
        )

        RupiahTextField(
            label = s.otrPriceLabel,
            value = otrText,
            onValueChange = onOtrChange,
            placeholder = s.otrPricePlaceholder,
            errorText = otrError,
            testTag = "input_otr"
        )

        AppDropdownField(
            label = s.tenorLabel,
            selectedValue = if (isSmartcash) 12 else tenorBulan,
            options = tenorOptions,
            optionLabel = tenorLabel,
            onOptionSelected = onTenorChange,
            supportingText = if (isSmartcash) s.smartcashTenorHelper else null,
            enabled = !isSmartcash,
            testTag = "dropdown_tenor"
        )

        AppDropdownField(
            label = s.insuranceTypeLabel,
            selectedValue = effectiveJenisAsuransi,
            options = insuranceOptions,
            optionLabel = insuranceLabel,
            onOptionSelected = onJenisAsuransiChange,
            supportingText = if (isSmartcash) s.smartcashInsuranceHelper else null,
            testTag = "dropdown_asuransi"
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FinancingTermsSection(
    input: com.example.model.CreditSimulationInput,
    targetError: String?,
    onBungaForYearChange: (Int, String) -> Unit,
    onProvisiForYearChange: (Int, String) -> Unit,
    onAdminChange: (String) -> Unit,
    onTjhChange: (TjhOption) -> Unit,
    onToggleRider: (InsuranceRider) -> Unit,
    onClearRiders: () -> Unit,
    onAsuransiLainChange: (String) -> Unit,
    onMetodeChange: (MetodePerhitungan) -> Unit,
    onDpPersenChange: (String) -> Unit,
    onTdpTargetChange: (String) -> Unit,
    onAngsuranTargetChange: (String) -> Unit
) {
    val s = appStrings()
    SectionCard(
        title = s.financingSectionTitle,
        subtitle = s.financingSectionSubtitle,
        icon = Icons.Rounded.Payments
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = s.interestAndProvisionPerTenorTitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            for (year in 1..input.tenorTahun) {
                key(year) {
                    val onBungaYearChange = remember(year, onBungaForYearChange) {
                        { value: String -> onBungaForYearChange(year, value) }
                    }
                    val onProvisiYearChange = remember(year, onProvisiForYearChange) {
                        { value: String -> onProvisiForYearChange(year, value) }
                    }
                    TenorRateRow(
                        year = year,
                        isPrimaryTenor = year == input.tenorTahun,
                        bungaValue = input.effectiveBungaForYear(year),
                        provisiValue = input.provisiForYear(year),
                        isSmartcash = input.isSmartcash,
                        onBungaChange = onBungaYearChange,
                        onProvisiChange = onProvisiYearChange
                    )
                }
            }
            if (input.isSmartcash) {
                Text(
                    text = s.smartcashRateHelper,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        RupiahTextField(
            label = s.adminFeeLabel,
            value = input.adminText,
            onValueChange = onAdminChange,
            testTag = "input_admin"
        )

        val extraSummary = remember(
            input.tjhOption,
            input.selectedRiders,
            input.asuransiLainText,
            input.isSmartcash,
            s
        ) {
            val otherFeeVal = input.asuransiLainText.filter { it.isDigit() }.toLongOrNull() ?: 0L
            buildList {
                if (input.tjhOption != TjhOption.NONE) {
                    add(if (input.isSmartcash) "TJH (${s.resultFreeLabel})" else "TJH")
                }
                input.selectedRiders.forEach { add(s.riderShortLabel(it)) }
                if (otherFeeVal > 0L) add(s.insuranceExtOtherShort)
            }.let { items ->
                if (items.isEmpty()) s.creditExtraInsNoneSummary else items.joinToString(" + ")
            }
        }
        var extraInsExpanded by rememberSaveable { mutableStateOf(false) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = MaterialTheme.shapes.medium
                )
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable { extraInsExpanded = !extraInsExpanded }
                    .padding(vertical = 4.dp)
                    .testTag("toggle_extra_insurance"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = s.creditExtraInsSectionTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!extraInsExpanded) {
                            Text(
                                text = extraSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (extraSummary == s.creditExtraInsNoneSummary) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                fontWeight = if (extraSummary == s.creditExtraInsNoneSummary) FontWeight.Normal else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                val extraChevronRotation by animateFloatAsState(
                    targetValue = if (extraInsExpanded) 180f else 0f,
                    animationSpec = ExpressiveMotion.iconSpin,
                    label = "extra_ins_chevron"
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = s.expandCollapse,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer { rotationZ = extraChevronRotation }
                )
            }

            AnimatedVisibility(
                visible = extraInsExpanded,
                enter = expandVertically(animationSpec = ExpressiveMotion.spatialDefault),
                exit = shrinkVertically(animationSpec = ExpressiveMotion.spatialDefault)
            ) {
                val tjhLabel = remember(s) { { value: TjhOption -> s.tjhLabel(value) } }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppDropdownField(
                        label = s.tjhLabel,
                        selectedValue = input.tjhOption,
                        options = TjhOption.entries,
                        optionLabel = tjhLabel,
                        onOptionSelected = onTjhChange,
                        supportingText = if (input.isSmartcash) s.smartcashTjhFreeHelper else null,
                        testTag = "dropdown_tjh"
                    )

                    RiderMultiSelectField(
                        selectedRiders = input.selectedRiders,
                        wilayah = input.wilayah,
                        onToggleRider = onToggleRider,
                        onClearRiders = onClearRiders,
                        testTag = "dropdown_riders"
                    )

                    RupiahTextField(
                        label = s.insuranceManualOtherLabel,
                        value = input.asuransiLainText,
                        onValueChange = onAsuransiLainChange,
                        placeholder = s.insuranceOtherPlaceholder,
                        testTag = "input_asuransi_lain"
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = s.calculationMethodLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                MetodePerhitungan.entries.forEachIndexed { index, metode ->
                    SegmentedButton(
                        selected = input.metode == metode,
                        onClick = { onMetodeChange(metode) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = MetodePerhitungan.entries.size
                        ),
                        modifier = Modifier.testTag("metode_${metode.name.lowercase()}")
                    ) {
                        Text(
                            text = s.metodeLabel(metode),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        when (input.metode) {
            MetodePerhitungan.PERSEN -> DecimalTextField(
                label = s.dpPercentLabel,
                value = input.dpPersenText,
                onValueChange = onDpPersenChange,
                placeholder = "20",
                testTag = "input_dp_persen"
            )
            MetodePerhitungan.TDP -> RupiahTextField(
                label = s.targetTdpLabel,
                value = input.tdpTargetText,
                onValueChange = onTdpTargetChange,
                placeholder = s.targetTdpPlaceholder,
                errorText = targetError,
                testTag = "input_tdp_target"
            )
            MetodePerhitungan.ANGSURAN -> RupiahTextField(
                label = s.targetInstallmentLabel,
                value = input.angsuranTargetText,
                onValueChange = onAngsuranTargetChange,
                placeholder = s.targetInstallmentPlaceholder,
                errorText = targetError,
                testTag = "input_angsuran_target"
            )
        }
    }
}

@Composable
private fun TenorRateRow(
    year: Int,
    isPrimaryTenor: Boolean,
    bungaValue: String,
    provisiValue: String,
    isSmartcash: Boolean,
    onBungaChange: (String) -> Unit,
    onProvisiChange: (String) -> Unit
) {
    val s = appStrings()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = if (isPrimaryTenor) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .padding(top = 6.dp)
                .widthIn(min = 52.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Text(
                    text = s.tenorPillLabel(year),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isPrimaryTenor) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isPrimaryTenor) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        DecimalTextField(
            label = s.interestShortLabel,
            value = bungaValue,
            onValueChange = onBungaChange,
            placeholder = if (isSmartcash) "0" else "3.5",
            enabled = !isSmartcash,
            modifier = Modifier.weight(1f),
            testTag = "input_bunga_y$year"
        )
        DecimalTextField(
            label = s.provisionShortLabel,
            value = provisiValue,
            onValueChange = onProvisiChange,
            placeholder = "1.5",
            modifier = Modifier.weight(1f),
            testTag = "input_provisi_y$year"
        )
    }
}
