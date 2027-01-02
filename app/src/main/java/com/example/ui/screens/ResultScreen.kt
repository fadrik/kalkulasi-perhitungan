package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CreditCalculator
import com.example.domain.SimulationPdfExporter
import com.example.model.CreditSimulationResult
import com.example.model.JenisAsuransi
import com.example.ui.components.AmortizationScheduleSheet
import com.example.ui.components.InsuranceTypeBadge
import com.example.ui.components.PdfSource
import com.example.ui.components.PdfViewerDialog
import com.example.ui.components.appCardBorder
import com.example.ui.components.appCardTonalElevation
import com.example.ui.i18n.appStrings
import com.example.ui.theme.AppAccentColor
import com.example.ui.theme.AppDesignModel
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAccentColor
import com.example.ui.theme.LocalDesignModel
import com.example.ui.theme.rememberExpressiveButtonShape
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(
    result: CreditSimulationResult,
    availableTenorYears: List<Int> = emptyList(),
    selectedTenorYear: Int = result.tenorTahun,
    onSelectTenorYear: (Int) -> Unit = {},
    onBackToInput: () -> Unit,
    onOpenAiAssistant: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToInput)

    val context = LocalContext.current
    val s = appStrings()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showSharePreview by remember { mutableStateOf(false) }
    var showAmortization by remember { mutableStateOf(false) }
    var previewPdfFile by remember { mutableStateOf<File?>(null) }

    var expandPh by remember { mutableStateOf(false) }
    var expandBunga by remember { mutableStateOf(false) }
    var expandAsuransi by remember { mutableStateOf(false) }
    var expandTdp by remember { mutableStateOf(false) }

    fun triggerShare() {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_SUBJECT, "${s.resultShareSubject} - ${result.unitDisplay}")
            putExtra(Intent.EXTRA_TEXT, result.shareText)
            type = "text/plain"
        }
        val chooser = Intent.createChooser(sendIntent, s.resultShareChooser)
        runCatching {
            context.startActivity(chooser)
        }
    }

    fun copyShareText() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(s.resultShareSubject, result.shareText))
        scope.launch {
            snackbarHostState.showSnackbar(s.resultCopiedMsg)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = s.resultTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackToInput,
                        modifier = Modifier.testTag("top_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = s.back
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showAmortization = true },
                        modifier = Modifier.testTag("result_amortization_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TableChart,
                            contentDescription = s.amortOpenDesc,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onOpenAiAssistant,
                        modifier = Modifier.testTag("result_open_ai_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = s.aiOpenDesc,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { showSharePreview = true },
                        modifier = Modifier.testTag("top_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = s.share,
                            tint = MaterialTheme.colorScheme.primary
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
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Single seamless gradient Summary Table Card
                SummaryTableCard(
                    result = result,
                    availableTenorYears = availableTenorYears,
                    selectedTenorYear = selectedTenorYear,
                    onSelectTenorYear = onSelectTenorYear
                )

                // 4 Breakdown Accordion Cards
                ExpandableBreakdownCard(
                        title = s.resultBreakdownPhTitle,
                        icon = Icons.Rounded.AccountBalanceWallet,
                        expanded = expandPh,
                        onToggle = { expandPh = !expandPh },
                        testTag = "card_breakdown_ph"
                    ) {
                    DetailLine(s.resultPrincipalLabel, CreditCalculator.formatRupiah(result.details.pokokAwal))
                    if (result.input.provisiMasukPH) {
                        DetailLine(
                            s.resultProvisionPhLabel(CreditCalculator.formatPercent(result.provisiPersen)),
                            CreditCalculator.formatRupiah(result.details.nominalProvisi)
                        )
                    }
                    if (result.input.adminMasukPH) {
                        DetailLine(s.resultAdminPhLabel, CreditCalculator.formatRupiah(result.admin))
                    }
                    if (result.isFullAsuPH) {
                        DetailLine(
                            s.resultVehicleInsPhFull(result.tenorTahun),
                            CreditCalculator.formatRupiah(result.totalPremiAsuransi)
                        )
                        if (result.tjhPerTahun > 0.0) {
                            DetailLine(
                                s.resultTjhPhFull(result.tenorTahun),
                                CreditCalculator.formatRupiah(result.tjhPerTahun * result.tenorTahun)
                            )
                        }
                        if (result.asuransiLainPerTahun > 0.0) {
                            DetailLine(
                                s.resultOtherInsPhFull(result.tenorTahun),
                                CreditCalculator.formatRupiah(result.asuransiLainPerTahun * result.tenorTahun)
                            )
                        }
                    } else if (result.input.asuransiMasukPH && result.tenorTahun > 1) {
                        val asuSisa = result.totalPremiAsuransi - result.details.premiTahunPertama
                        val tjhSisa = result.tjhPerTahun * (result.tenorTahun - 1)
                        val lainSisa = result.asuransiLainPerTahun * (result.tenorTahun - 1)
                        if (asuSisa > 0.0) {
                            DetailLine(
                                s.resultVehicleInsPhRange(result.tenorTahun),
                                CreditCalculator.formatRupiah(asuSisa)
                            )
                        }
                        if (tjhSisa > 0.0) {
                            DetailLine(
                                s.resultTjhPhRange(result.tenorTahun),
                                CreditCalculator.formatRupiah(tjhSisa)
                            )
                        }
                        if (lainSisa > 0.0) {
                            DetailLine(
                                s.resultOtherInsPhRange(result.tenorTahun),
                                CreditCalculator.formatRupiah(lainSisa)
                            )
                        }
                    }
                    FormulaBox(
                        text = s.resultTotalPhFormula(CreditCalculator.formatRupiah(result.details.pokokHutang))
                    )
                }

                ExpandableBreakdownCard(
                    title = s.resultBreakdownInterestTitle,
                    icon = Icons.Rounded.Percent,
                    expanded = expandBunga,
                    onToggle = { expandBunga = !expandBunga },
                    testTag = "card_breakdown_bunga"
                ) {
                    Text(
                        text = s.resultTotalFlatInterestLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FormulaBox(
                        text = s.resultFlatInterestFormula(
                            CreditCalculator.formatRupiah(result.details.pokokHutang),
                            CreditCalculator.formatPercent(result.bungaTahunanPersen),
                            result.tenorTahun,
                            CreditCalculator.formatRupiah(result.details.bungaFlatTotal)
                        )
                    )
                    Text(
                        text = s.resultRawInstallmentLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FormulaBox(
                        text = s.resultRawInstallmentFormula(
                            result.tenorBulan,
                            CreditCalculator.formatDecimalTwo(result.details.angsuranMurni)
                        )
                    )
                }

                ExpandableBreakdownCard(
                    title = s.resultBreakdownInsuranceTitle,
                    icon = Icons.Rounded.Shield,
                    expanded = expandAsuransi,
                    onToggle = { expandAsuransi = !expandAsuransi },
                    testTag = "card_breakdown_asuransi"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val coverageLabel = s.insuranceCoverageWithExtrasLabel(
                            jenis = result.input.jenisAsuransi,
                            hasTjh = result.hasSelectedTjh,
                            riders = result.selectedRiders,
                            hasManualOther = result.asuransiLainPerTahun > 0.0
                        )
                        Text(
                            text = s.resultCoverageTypeLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(0.42f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier.weight(0.58f),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            InsuranceTypeBadge(
                                jenis = result.input.jenisAsuransi,
                                label = coverageLabel,
                                maxLines = 2
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    result.rincianAsuransi.forEach { item ->
                        val insuredValue = result.otr * item.depresiasiFactor
                        val coveragePct = kotlin.math.round(item.depresiasiFactor * 100.0).toInt()
                        val fixedPaNominal = result.selectedRiders.sumOf { it.fixedAnnualNominal }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(0.52f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = s.resultYearN(item.tahunKe),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    InsuranceTypeBadge(
                                        jenis = item.tipe,
                                        label = s.jenisAsuransiSimpleLabel(item.tipe)
                                    )
                                }
                                Text(
                                    text = "${s.insuranceCoverageBadge(coveragePct)} • ${CreditCalculator.formatRupiah(insuredValue)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(
                                modifier = Modifier.weight(0.48f),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (result.isFreeInsurance && item.premi <= 0.0) {
                                        s.resultFreeInsuranceValue
                                    } else {
                                        CreditCalculator.formatRupiah(item.premi)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (result.isFreeInsurance && item.premi <= 0.0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1
                                )
                                val rateText = buildString {
                                    when {
                                        result.isFreeInsurance && item.premi <= 0.0 -> {
                                            append(s.resultFreeInsuranceRateLabel)
                                        }
                                        result.isFreeInsurance -> {
                                            append(s.resultFreeLabel)
                                            if (item.riderRate > 0.0) {
                                                append(" + ")
                                                append(
                                                    s.resultRateLabel(
                                                        CreditCalculator.formatInsuranceRatePercent(item.riderRate * 100)
                                                    )
                                                )
                                            }
                                            if (fixedPaNominal > 0L) {
                                                append(" + PA ")
                                                append(CreditCalculator.formatRupiah(fixedPaNominal))
                                            }
                                        }
                                        item.riderRate > 0.0 -> {
                                            append(
                                                s.resultRateLabel(
                                                    CreditCalculator.formatInsuranceRatePercent(item.totalRate * 100)
                                                )
                                            )
                                            append(" (")
                                            append(CreditCalculator.formatInsuranceRatePercent(item.rate * 100))
                                            append(" + ")
                                            append(CreditCalculator.formatInsuranceRatePercent(item.riderRate * 100))
                                            append(")")
                                            if (fixedPaNominal > 0L) {
                                                append(" + PA ")
                                                append(CreditCalculator.formatRupiah(fixedPaNominal))
                                            }
                                        }
                                        else -> {
                                            append(
                                                s.resultRateLabel(
                                                    CreditCalculator.formatInsuranceRatePercent(item.rate * 100)
                                                )
                                            )
                                            if (fixedPaNominal > 0L) {
                                                append(" + PA ")
                                                append(CreditCalculator.formatRupiah(fixedPaNominal))
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = rateText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    if (result.selectedRiders.isNotEmpty()) {
                        val riderSummary = result.selectedRiders.joinToString(", ") { s.riderShortLabel(it) }
                        DetailLine(
                            "${s.riderFieldLabel(com.example.model.MAX_INSURANCE_RIDERS).substringBefore(" (")} (${result.selectedRiders.size})",
                            riderSummary
                        )
                    }
                    if (result.hasSelectedTjh) {
                        DetailLine(
                            s.resultTjhPerYear,
                            if (result.isFreeInsurance) s.resultFreeInsuranceValue
                            else CreditCalculator.formatRupiah(result.tjhPerTahun)
                        )
                    }
                    if (result.asuransiLainPerTahun > 0.0) {
                        DetailLine(
                            s.resultOtherInsPerYear,
                            CreditCalculator.formatRupiah(result.asuransiLainPerTahun)
                        )
                    }
                    FormulaBox(
                        text = if (result.isFreeInsurance && result.totalPremiAsuransi <= 0.0) {
                            s.resultFreeInsuranceFormula
                        } else {
                            s.resultTotalInsOnlyFormula(CreditCalculator.formatRupiah(result.totalPremiAsuransi))
                        }
                    )
                }

                ExpandableBreakdownCard(
                    title = s.resultBreakdownTdpTitle,
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    expanded = expandTdp,
                    onToggle = { expandTdp = !expandTdp },
                    testTag = "card_breakdown_tdp"
                ) {
                    DetailLine(s.resultPureDpLabel, CreditCalculator.formatRupiah(result.details.dpMurni))
                    val labelAsuTdp = when {
                        result.isFreeInsurance && result.hasSelectedTjh -> s.resultInsTdpWithTjh(s.resultFreeLabel)
                        result.tjhPerTahun > 0.0 -> s.resultInsTdpWithTjh(CreditCalculator.formatRupiah(result.tjhPerTahun))
                        else -> s.resultInsTdpUpfront
                    }
                    DetailLine(
                        labelAsuTdp,
                        when {
                            result.isFreeInsurance && result.details.asuransiUpfront <= 0.0 -> s.resultFreeInsuranceValue
                            result.isFullAsuPH -> s.resultInPhZero
                            else -> CreditCalculator.formatRupiah(result.details.asuransiUpfront)
                        }
                    )
                    DetailLine(
                        "${s.resultTableProvision} ${if (result.input.provisiMasukPH) s.resultInPhTag else s.resultPayUpfrontTag}",
                        if (result.input.provisiMasukPH) "Rp 0"
                        else CreditCalculator.formatRupiah(result.details.nominalProvisi)
                    )
                    DetailLine(
                        "${s.resultTableAdmin} ${if (result.input.adminMasukPH) s.resultInPhTag else s.resultPayUpfrontTag}",
                        if (result.input.adminMasukPH) "Rp 0"
                        else CreditCalculator.formatRupiah(result.admin)
                    )
                    DetailLine(
                        s.resultFirstInstallment(result.skemaPembayaranSingkat),
                        if (result.input.pakaiADDB) "Rp 0 (ADDB)"
                        else CreditCalculator.formatRupiah(result.angsuranBulat)
                    )
                    FormulaBox(
                        text = s.resultTdpBeforeRoundFormula(CreditCalculator.formatRupiah(result.details.tdpMurni))
                    )
                }

                // Action Buttons
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val (viewPdfShape, viewPdfInteraction) = rememberExpressiveButtonShape(
                            restRadius = 22.dp,
                            pressedRadius = 11.dp
                        )
                        Button(
                            onClick = {
                                runCatching { SimulationPdfExporter.generatePdfFile(context, result) }
                                    .onSuccess { file -> previewPdfFile = file }
                                    .onFailure { err ->
                                        scope.launch {
                                            snackbarHostState.showSnackbar(err.message ?: s.resultFailedOpenPdf)
                                        }
                                    }
                            },
                            shape = viewPdfShape,
                            interactionSource = viewPdfInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("view_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = s.resultViewPdfBtn,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val (printPdfShape, printPdfInteraction) = rememberExpressiveButtonShape(
                            restRadius = 22.dp,
                            pressedRadius = 11.dp
                        )
                        Button(
                            onClick = { SimulationPdfExporter.printOrSavePdf(context, result) },
                            shape = printPdfShape,
                            interactionSource = printPdfInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            ),
                            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = s.resultPrintPdfBtn,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val (backShape, backInteraction) = rememberExpressiveButtonShape(
                        restRadius = 22.dp,
                        pressedRadius = 11.dp
                    )
                    OutlinedButton(
                        onClick = onBackToInput,
                        shape = backShape,
                        interactionSource = backInteraction,
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("back_to_input_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = s.resultBackToInputBtn,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showAmortization) {
        AmortizationScheduleSheet(
            result = result,
            onDismiss = { showAmortization = false }
        )
    }

    if (showSharePreview) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSharePreview = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = s.resultShareSheetTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = s.resultShareSheetSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                ) {
                    Text(
                        text = result.shareText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            copyShareText()
                            showSharePreview = false
                        },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = s.resultCopyTextBtn,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = {
                            showSharePreview = false
                            triggerShare()
                        },
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = s.share,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
    previewPdfFile?.let { file ->
        PdfViewerDialog(
            initialSource = PdfSource.LocalFile(
                file = file,
                title = s.resultPdfDocTitle(result.unitDisplay)
            ),
            onDismiss = { previewPdfFile = null },
            onPrint = { SimulationPdfExporter.printOrSavePdf(context, result) },
            onShareFile = { pdf ->
                SimulationPdfExporter.sharePdfFile(context, pdf, s.resultPdfDocTitle(result.unitDisplay))
            }
        )
    }
}

@Composable
private fun SummaryTableCard(
    result: CreditSimulationResult,
    availableTenorYears: List<Int> = emptyList(),
    selectedTenorYear: Int = result.tenorTahun,
    onSelectTenorYear: (Int) -> Unit = {}
) {
    val s = appStrings()
    val accent = LocalAccentColor.current
    val designModel = LocalDesignModel.current
    val isMinimal = designModel == AppDesignModel.MINIMAL_CLEAN
    val primaryTextColor = if (isMinimal) MaterialTheme.colorScheme.onSurface else Color.White
    val mutedTextColor = if (isMinimal) MaterialTheme.colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.80f)
    val dividerColor = if (isMinimal) MaterialTheme.colorScheme.outlineVariant else Color.White.copy(alpha = 0.22f)
    val highlightValueColor = if (isMinimal) MaterialTheme.colorScheme.primary else Color.White
    val cardShape = MaterialTheme.shapes.extraLarge

    val gradientBrush = remember(accent) {
        Brush.linearGradient(colors = listOf(accent.primaryLight, accent.primaryLightEnd))
    }
    val cardBackgroundModifier = when (designModel) {
        AppDesignModel.MATERIAL_3 -> Modifier
            .clip(cardShape)
            .background(gradientBrush)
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
                    .padding(bottom = if (availableTenorYears.size > 1) 6.dp else 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.resultTableTitle,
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
                        text = result.skemaPembayaranSingkat,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isMinimal) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            if (availableTenorYears.size > 1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = s.resultTenorSelectorLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        availableTenorYears.forEach { year ->
                            val isSelected = year == selectedTenorYear
                            val pillShape = if (designModel == AppDesignModel.BENTO_TEGAS) RoundedCornerShape(4.dp) else RoundedCornerShape(999.dp)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(pillShape)
                                    .clickable { onSelectTenorYear(year) }
                                    .semantics { selected = isSelected }
                                    .testTag("result_tenor_btn_$year"),
                                contentAlignment = Alignment.Center
                            ) {
                                val chipBg = when {
                                    isMinimal && isSelected -> MaterialTheme.colorScheme.primary
                                    isMinimal -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    isSelected -> Color.White
                                    else -> Color.White.copy(alpha = 0.16f)
                                }
                                val chipFg = when {
                                    isMinimal && isSelected -> MaterialTheme.colorScheme.onPrimary
                                    isMinimal -> MaterialTheme.colorScheme.onSurface
                                    isSelected -> accent.primaryLight
                                    else -> Color.White
                                }
                                val chipBorder = when {
                                    isSelected -> null
                                    isMinimal -> BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                                    else -> BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                                }
                                Surface(
                                    color = chipBg,
                                    shape = pillShape,
                                    border = chipBorder
                                ) {
                                    Text(
                                        text = s.tenorPillLabel(year),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = chipFg,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = dividerColor)

            TableRow(
                label = s.resultTablePackage,
                value = s.paketLabel(result.input.paket),
                primaryTextColor = primaryTextColor,
                mutedTextColor = mutedTextColor,
                dividerColor = dividerColor
            )
            TableRow(
                label = s.resultTableUnit,
                value = result.unitDisplay,
                primaryTextColor = primaryTextColor,
                mutedTextColor = mutedTextColor,
                dividerColor = dividerColor
            )
            TableRow(
                label = s.resultTableOtr,
                value = CreditCalculator.formatRupiah(result.otr),
                primaryTextColor = primaryTextColor,
                mutedTextColor = mutedTextColor,
                dividerColor = dividerColor
            )

            SplitTableRow(
                label = s.resultTablePureDp,
                leftText = CreditCalculator.formatPercent(result.dpPersenAktual),
                rightText = CreditCalculator.formatRupiah(result.details.dpMurni),
                primaryTextColor = primaryTextColor,
                mutedTextColor = mutedTextColor,
                dividerColor = dividerColor
            )

            val tenorUnitLabel = if (s.code == "en" && result.tenorTahun == 1) "Year" else s.yearsLabel
            TableRow(
                label = s.resultTableTenor,
                value = "${result.tenorTahun} $tenorUnitLabel",
                primaryTextColor = primaryTextColor,
                mutedTextColor = mutedTextColor,
                dividerColor = dividerColor
            )

            // Insurance Type row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val coverageLabel = s.insuranceCoverageWithExtrasLabel(
                    jenis = result.input.jenisAsuransi,
                    hasTjh = result.hasSelectedTjh,
                    riders = result.selectedRiders,
                    hasManualOther = result.asuransiLainPerTahun > 0.0
                )
                Text(
                    text = s.resultTableInsuranceType,
                    style = MaterialTheme.typography.bodyMedium,
                    color = mutedTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(0.42f)
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier.weight(0.58f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    InsuranceTypeBadge(
                        jenis = result.input.jenisAsuransi,
                        label = coverageLabel,
                        onDarkSurface = !isMinimal,
                        maxLines = 2
                    )
                }
            }
            HorizontalDivider(color = dividerColor)

            TableRow(
                label = s.insuranceTableLabel(result.isFullAsuPH, !result.isFullAsuPH && result.input.asuransiMasukPH && result.tenorTahun > 1),
                value = when {
                    result.isFreeInsurance && result.asuransiTampilNominal <= 0.0 -> s.resultFreeInsuranceValue
                    result.isFreeInsurance -> s.resultFreePlusExtras(CreditCalculator.formatRupiah(result.asuransiTampilNominal))
                    result.isFullAsuPH -> s.resultZeroInPh
                    else -> CreditCalculator.formatRupiah(result.asuransiTampilNominal)
                },
                primaryTextColor = primaryTextColor,
                mutedTextColor = mutedTextColor,
                dividerColor = dividerColor
            )

            SplitTableRow(
                label = s.resultTableProvision,
                leftText = CreditCalculator.formatPercent(result.provisiPersen),
                rightText = if (result.input.provisiMasukPH) "" else CreditCalculator.formatRupiah(result.details.nominalProvisi),
                muted = result.input.provisiMasukPH,
                primaryTextColor = primaryTextColor,
                mutedTextColor = mutedTextColor,
                dividerColor = dividerColor
            )

            TableRow(
                label = s.resultTableAdmin,
                value = if (result.input.adminMasukPH) s.resultZeroInPh else CreditCalculator.formatRupiah(result.admin),
                primaryTextColor = primaryTextColor,
                mutedTextColor = mutedTextColor,
                dividerColor = dividerColor
            )

            TableRow(
                label = s.resultTableFlatInterest,
                value = CreditCalculator.formatPercent(result.bungaTahunanPersen),
                primaryTextColor = primaryTextColor,
                mutedTextColor = mutedTextColor,
                dividerColor = dividerColor
            )

            TableRow(
                label = s.resultTableInstallment,
                value = s.resultTableInstallmentVal(CreditCalculator.formatRupiah(result.angsuranBulat), result.tenorDisplayBulan),
                highlight = true,
                primaryTextColor = primaryTextColor,
                mutedTextColor = mutedTextColor,
                dividerColor = dividerColor,
                highlightValueColor = highlightValueColor
            )

            TableRow(
                label = s.resultTableTdp,
                value = CreditCalculator.formatRupiah(result.tdpBulat),
                highlight = true,
                showDivider = false,
                primaryTextColor = primaryTextColor,
                mutedTextColor = mutedTextColor,
                dividerColor = dividerColor,
                highlightValueColor = highlightValueColor
            )
        }
    }
}

@Composable
private fun TableRow(
    label: String,
    value: String,
    subValue: String? = null,
    highlight: Boolean = false,
    showDivider: Boolean = true,
    primaryTextColor: Color = Color.White,
    mutedTextColor: Color = Color.White.copy(alpha = 0.80f),
    dividerColor: Color = Color.White.copy(alpha = 0.20f),
    highlightValueColor: Color = primaryTextColor
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
                color = if (highlight) primaryTextColor else mutedTextColor,
                modifier = Modifier.weight(0.42f)
            )
            Column(
                modifier = Modifier.weight(0.58f),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = value,
                    style = if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                    fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (highlight) highlightValueColor else primaryTextColor,
                    textAlign = TextAlign.End
                )
                if (subValue != null) {
                    Text(
                        text = subValue,
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedTextColor,
                        textAlign = TextAlign.End
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(color = dividerColor)
        }
    }
}

@Composable
private fun SplitTableRow(
    label: String,
    leftText: String,
    rightText: String,
    muted: Boolean = false,
    primaryTextColor: Color = Color.White,
    mutedTextColor: Color = Color.White.copy(alpha = 0.80f),
    dividerColor: Color = Color.White.copy(alpha = 0.20f)
) {
    val valueColor = if (muted) primaryTextColor.copy(alpha = 0.45f) else primaryTextColor
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = mutedTextColor,
                modifier = Modifier.weight(0.42f)
            )
            Row(
                modifier = Modifier.weight(0.58f),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = leftText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (muted) FontWeight.Normal else FontWeight.Bold,
                    color = valueColor
                )
                if (rightText.isNotEmpty()) {
                    Text(
                        text = "  |  ",
                        style = MaterialTheme.typography.bodySmall,
                        color = primaryTextColor.copy(alpha = 0.40f)
                    )
                    Text(
                        text = rightText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (muted) FontWeight.Normal else FontWeight.SemiBold,
                        color = valueColor,
                        textAlign = TextAlign.End
                    )
                }
            }
        }
        HorizontalDivider(color = dividerColor)
    }
}

@Composable
private fun ExpandableBreakdownCard(
    title: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String = "",
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = appCardTonalElevation(),
        border = appCardBorder()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val chevronRotation by animateFloatAsState(
                    targetValue = if (expanded) 180f else 0f,
                    animationSpec = ExpressiveMotion.iconSpin,
                    label = "breakdown_chevron"
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = appStrings().expandCollapse,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = ExpressiveMotion.spatialDefault),
                exit = shrinkVertically(animationSpec = ExpressiveMotion.spatialDefault)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(2.dp))
                    content()
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.58f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.42f)
        )
    }
}

@Composable
private fun FormulaBox(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(48.dp)
                .background(MaterialTheme.colorScheme.primary)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}
