package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ExpandLess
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.example.ui.i18n.appStrings
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.EmeraldAction
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(
    result: CreditSimulationResult,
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

    var expandPh by remember { mutableStateOf(true) }
    var expandBunga by remember { mutableStateOf(false) }
    var expandAsuransi by remember { mutableStateOf(true) }
    var expandTdp by remember { mutableStateOf(false) }

    fun triggerShare() {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_SUBJECT, "${s.resultShareSubject} - ${result.unitDisplay}")
            putExtra(Intent.EXTRA_TEXT, result.shareText)
            type = "text/plain"
        }
        val chooser = Intent.createChooser(sendIntent, s.resultShareChooser)
        context.startActivity(chooser)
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
                        onClick = { triggerShare() },
                        modifier = Modifier.testTag("top_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = s.share,
                            tint = AccentCyan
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Highlight Card with prominent All Risk / TLO / Kombinasi Badge
                HeroSummaryCard(result = result)

                // Structured Summary Table Card
                SummaryTableCard(result = result)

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
                        Text(
                            text = s.resultCoverageTypeLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        InsuranceTypeBadge(
                            jenis = result.input.jenisAsuransi,
                            label = s.jenisAsuransiSimpleLabel(result.input.jenisAsuransi)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    result.rincianAsuransi.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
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
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CreditCalculator.formatRupiah(item.premi),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = s.resultRateLabel(CreditCalculator.formatPercent(item.totalRate * 100)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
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
                    if (result.tjhPerTahun > 0.0) {
                        DetailLine(
                            s.resultTjhPerYear,
                            CreditCalculator.formatRupiah(result.tjhPerTahun)
                        )
                    }
                    if (result.asuransiLainPerTahun > 0.0) {
                        DetailLine(
                            s.resultOtherInsPerYear,
                            CreditCalculator.formatRupiah(result.asuransiLainPerTahun)
                        )
                    }
                    FormulaBox(
                        text = s.resultTotalInsOnlyFormula(CreditCalculator.formatRupiah(result.totalPremiAsuransi))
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
                    val labelAsuTdp = if (result.tjhPerTahun > 0.0) {
                        s.resultInsTdpWithTjh(CreditCalculator.formatRupiah(result.tjhPerTahun))
                    } else {
                        s.resultInsTdpUpfront
                    }
                    DetailLine(
                        labelAsuTdp,
                        if (result.isFullAsuPH) s.resultInPhZero
                        else CreditCalculator.formatRupiah(result.details.asuransiUpfront)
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
                        Button(
                            onClick = { triggerShare() },
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentCyan,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = s.resultShareBtn,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = { copyShareText() },
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 14.dp),
                            modifier = Modifier.testTag("copy_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = s.copy,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = s.resultCopyShortBtn,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    TextButton(
                        onClick = { showSharePreview = true },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("preview_share_text_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = s.resultPreviewShareBtn,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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
                            shape = MaterialTheme.shapes.medium,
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

                        Button(
                            onClick = { SimulationPdfExporter.printOrSavePdf(context, result) },
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldAction,
                                contentColor = Color.White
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

                    OutlinedButton(
                        onClick = onBackToInput,
                        shape = MaterialTheme.shapes.medium,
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
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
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
private fun HeroSummaryCard(result: CreditSimulationResult) {
    val accent = com.example.ui.theme.LocalAccentColor.current
    val s = appStrings()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(
                Brush.linearGradient(
                    colors = listOf(accent.primaryLight, accent.primaryLightEnd)
                )
            )
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.paketLabel(result.input.paket).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = result.unitDisplay,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                InsuranceTypeBadge(
                    jenis = result.input.jenisAsuransi,
                    label = s.jenisAsuransiSimpleLabel(result.input.jenisAsuransi).uppercase(),
                    onDarkSurface = true
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = s.resultHeroInstallment(result.skemaPembayaranSingkat),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = CreditCalculator.formatRupiah(result.angsuranBulat),
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = s.resultHeroMonthCount(result.tenorDisplayBulan, s.jenisAsuransiSimpleLabel(result.input.jenisAsuransi)),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.2f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HeroStat(
                    s.resultHeroTdp,
                    CreditCalculator.formatRupiah(result.tdpBulat),
                    modifier = Modifier.weight(1f)
                )
                HeroStat(
                    s.resultHeroPureDp(CreditCalculator.formatPercent(result.dpPersenAktual)),
                    CreditCalculator.formatRupiah(result.details.dpMurni),
                    alignEnd = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroStat(
    label: String,
    value: String,
    alignEnd: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SummaryTableCard(result: CreditSimulationResult) {
    val s = appStrings()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = s.resultTableTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            TableRow(s.resultTablePackage, s.paketLabel(result.input.paket), zebra = false)
            TableRow(s.resultTableUnit, result.unitDisplay, zebra = true)
            TableRow(s.resultTableOtr, CreditCalculator.formatRupiah(result.otr), zebra = false)

            SplitTableRow(
                label = s.resultTablePureDp,
                leftText = CreditCalculator.formatPercent(result.dpPersenAktual),
                rightText = CreditCalculator.formatRupiah(result.details.dpMurni),
                zebra = true
            )

            TableRow(s.resultTableTenor, "${result.tenorTahun}${s.yearShort}", zebra = false)

            // Prominent dedicated Insurance Type row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = s.resultTableInsuranceType,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(0.45f)
                )
                InsuranceTypeBadge(
                    jenis = result.input.jenisAsuransi,
                    label = s.jenisAsuransiSimpleLabel(result.input.jenisAsuransi)
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            TableRow(
                label = s.insuranceTableLabel(result.isFullAsuPH, !result.isFullAsuPH && result.input.asuransiMasukPH && result.tenorTahun > 1),
                value = if (result.isFullAsuPH) s.resultZeroInPh else CreditCalculator.formatRupiah(result.asuransiTampilNominal),
                zebra = false
            )

            SplitTableRow(
                label = s.resultTableProvision,
                leftText = CreditCalculator.formatPercent(result.provisiPersen),
                rightText = if (result.input.provisiMasukPH) "" else CreditCalculator.formatRupiah(result.details.nominalProvisi),
                muted = result.input.provisiMasukPH,
                zebra = true
            )

            TableRow(
                label = s.resultTableAdmin,
                value = if (result.input.adminMasukPH) s.resultZeroInPh else CreditCalculator.formatRupiah(result.admin),
                zebra = false
            )

            TableRow(
                label = s.resultTableFlatInterest,
                value = CreditCalculator.formatPercent(result.bungaTahunanPersen),
                zebra = true
            )

            TableRow(
                label = s.resultTableInstallment,
                value = s.resultTableInstallmentVal(CreditCalculator.formatRupiah(result.angsuranBulat), result.tenorDisplayBulan),
                highlight = true,
                zebra = false
            )

            TableRow(
                label = s.resultTableTdp,
                value = CreditCalculator.formatRupiah(result.tdpBulat),
                highlight = true,
                zebra = true,
                showDivider = false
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
    zebra: Boolean = false,
    showDivider: Boolean = true
) {
    val bg = when {
        highlight -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        zebra -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        else -> MaterialTheme.colorScheme.surface
    }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bg)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(0.42f)
            )
            Column(
                modifier = Modifier.weight(0.58f),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = value,
                    style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                    fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
                    color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End
                )
                if (subValue != null) {
                    Text(
                        text = subValue,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun SplitTableRow(
    label: String,
    leftText: String,
    rightText: String,
    muted: Boolean = false,
    zebra: Boolean = false
) {
    val bg = if (zebra) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface
    val textColor = if (muted) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bg)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    fontWeight = if (muted) FontWeight.Normal else FontWeight.SemiBold,
                    color = if (muted) textColor else MaterialTheme.colorScheme.primary
                )
                if (rightText.isNotEmpty()) {
                    Text(
                        text = "  |  ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        text = rightText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (muted) FontWeight.Normal else FontWeight.Medium,
                        color = textColor,
                        textAlign = TextAlign.End
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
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
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = appStrings().expandCollapse,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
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
