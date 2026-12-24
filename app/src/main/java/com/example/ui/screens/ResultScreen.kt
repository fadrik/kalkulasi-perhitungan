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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CreditCalculator
import com.example.domain.SimulationPdfExporter
import com.example.model.CreditSimulationResult
import com.example.model.JenisAsuransi
import com.example.ui.components.InsuranceTypeBadge
import com.example.ui.components.PdfSource
import com.example.ui.components.PdfViewerDialog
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
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToInput)

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showSharePreview by remember { mutableStateOf(false) }
    var previewPdfFile by remember { mutableStateOf<File?>(null) }

    var expandPh by remember { mutableStateOf(true) }
    var expandBunga by remember { mutableStateOf(false) }
    var expandAsuransi by remember { mutableStateOf(true) }
    var expandTdp by remember { mutableStateOf(false) }

    fun triggerShare() {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_SUBJECT, "Hasil Simulasi Kredit - ${result.unitDisplay}")
            putExtra(Intent.EXTRA_TEXT, result.shareText)
            type = "text/plain"
        }
        val chooser = Intent.createChooser(sendIntent, "Bagikan Hasil Simulasi")
        context.startActivity(chooser)
    }

    fun copyShareText() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Hasil Simulasi Kredit", result.shareText))
        scope.launch {
            snackbarHostState.showSnackbar("Teks simulasi detail berhasil disalin")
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
                        text = "Hasil Simulasi",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackToInput,
                        modifier = Modifier.testTag("top_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showSharePreview = true },
                        modifier = Modifier.testTag("preview_share_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = stringResource(R.string.cd_preview_share),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { triggerShare() },
                        modifier = Modifier.testTag("top_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.cd_share),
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
                    title = "1. Rincian Pokok Hutang (PH)",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    expanded = expandPh,
                    onToggle = { expandPh = !expandPh },
                    testTag = "card_breakdown_ph"
                ) {
                    DetailLine("Pokok Awal (OTR - DP Murni)", CreditCalculator.formatRupiah(result.details.pokokAwal))
                    if (result.input.provisiMasukPH) {
                        DetailLine(
                            "Provisi Masuk PH (${CreditCalculator.formatPercent(result.provisiPersen)})",
                            CreditCalculator.formatRupiah(result.details.nominalProvisi)
                        )
                    }
                    if (result.input.adminMasukPH) {
                        DetailLine("Admin Masuk PH", CreditCalculator.formatRupiah(result.admin))
                    }
                    if (result.isFullAsuPH) {
                        DetailLine(
                            "Asuransi Kendaraan Masuk PH (Full ${result.tenorTahun} Thn)",
                            CreditCalculator.formatRupiah(result.totalPremiAsuransi)
                        )
                        if (result.tjhPerTahun > 0.0) {
                            DetailLine(
                                "TJH Masuk PH (Full ${result.tenorTahun} Thn)",
                                CreditCalculator.formatRupiah(result.tjhPerTahun * result.tenorTahun)
                            )
                        }
                        if (result.asuransiLainPerTahun > 0.0) {
                            DetailLine(
                                "Asuransi Lain Masuk PH (Full ${result.tenorTahun} Thn)",
                                CreditCalculator.formatRupiah(result.asuransiLainPerTahun * result.tenorTahun)
                            )
                        }
                    } else if (result.input.asuransiMasukPH && result.tenorTahun > 1) {
                        val asuSisa = result.totalPremiAsuransi - result.details.premiTahunPertama
                        val tjhSisa = result.tjhPerTahun * (result.tenorTahun - 1)
                        val lainSisa = result.asuransiLainPerTahun * (result.tenorTahun - 1)
                        if (asuSisa > 0.0) {
                            DetailLine(
                                "Asuransi Kendaraan Masuk PH (Thn 2-${result.tenorTahun})",
                                CreditCalculator.formatRupiah(asuSisa)
                            )
                        }
                        if (tjhSisa > 0.0) {
                            DetailLine(
                                "TJH Masuk PH (Thn 2-${result.tenorTahun})",
                                CreditCalculator.formatRupiah(tjhSisa)
                            )
                        }
                        if (lainSisa > 0.0) {
                            DetailLine(
                                "Asuransi Lain Masuk PH (Thn 2-${result.tenorTahun})",
                                CreditCalculator.formatRupiah(lainSisa)
                            )
                        }
                    }
                    FormulaBox(
                        text = "TOTAL PH = Pokok Awal + Komponen Kapitalisasi\n= ${CreditCalculator.formatRupiah(result.details.pokokHutang)}"
                    )
                }

                ExpandableBreakdownCard(
                    title = "2. Rincian Bunga & Angsuran",
                    icon = Icons.Rounded.Percent,
                    expanded = expandBunga,
                    onToggle = { expandBunga = !expandBunga },
                    testTag = "card_breakdown_bunga"
                ) {
                    Text(
                        text = "Bunga Flat Total:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FormulaBox(
                        text = "PH (${CreditCalculator.formatRupiah(result.details.pokokHutang)}) × " +
                            "${CreditCalculator.formatPercent(result.bungaTahunanPersen)} × ${result.tenorTahun} Thn\n" +
                            "= ${CreditCalculator.formatRupiah(result.details.bungaFlatTotal)}"
                    )
                    Text(
                        text = "Angsuran Murni (sebelum pembulatan):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FormulaBox(
                        text = "(PH + Total Bunga) / ${result.tenorBulan} Bln\n" +
                            "= Rp ${CreditCalculator.formatDecimalTwo(result.details.angsuranMurni)}"
                    )
                }

                ExpandableBreakdownCard(
                    title = "3. Rincian Asuransi Berjalan",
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
                            text = "Jenis Perlindungan",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        InsuranceTypeBadge(
                            jenis = result.input.jenisAsuransi,
                            label = result.keteranganJenisAsuransiSingkat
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
                                    text = "Tahun ${item.tahunKe}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                InsuranceTypeBadge(
                                    jenis = item.tipe,
                                    label = item.tipeLabel
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CreditCalculator.formatRupiah(item.premi),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Rate ${CreditCalculator.formatPercent(item.rate * 100)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    if (result.tjhPerTahun > 0.0) {
                        DetailLine(
                            "TJH / Tahun",
                            CreditCalculator.formatRupiah(result.tjhPerTahun)
                        )
                    }
                    if (result.asuransiLainPerTahun > 0.0) {
                        DetailLine(
                            "Asuransi Lain / Tahun",
                            CreditCalculator.formatRupiah(result.asuransiLainPerTahun)
                        )
                    }
                    FormulaBox(
                        text = "Total Premi Asuransi saja (diluar TJH/Lain):\n${CreditCalculator.formatRupiah(result.totalPremiAsuransi)}"
                    )
                }

                ExpandableBreakdownCard(
                    title = "4. Rincian TDP (Pembayaran Pertama)",
                    icon = Icons.Rounded.ReceiptLong,
                    expanded = expandTdp,
                    onToggle = { expandTdp = !expandTdp },
                    testTag = "card_breakdown_tdp"
                ) {
                    DetailLine("DP Murni", CreditCalculator.formatRupiah(result.details.dpMurni))
                    val labelAsuTdp = if (result.tjhPerTahun > 0.0) {
                        "Asuransi & Lain Thn 1 (+ TJH ${CreditCalculator.formatRupiah(result.tjhPerTahun)})"
                    } else {
                        "Asuransi & Lain-lain Thn 1 (Upfront)"
                    }
                    DetailLine(
                        labelAsuTdp,
                        if (result.isFullAsuPH) "Rp 0 (Masuk PH)"
                        else CreditCalculator.formatRupiah(result.details.asuransiUpfront)
                    )
                    DetailLine(
                        "Provisi ${if (result.input.provisiMasukPH) "(Masuk PH)" else "(Bayar di Depan)"}",
                        if (result.input.provisiMasukPH) "Rp 0"
                        else CreditCalculator.formatRupiah(result.details.nominalProvisi)
                    )
                    DetailLine(
                        "Admin ${if (result.input.adminMasukPH) "(Masuk PH)" else "(Bayar di Depan)"}",
                        if (result.input.adminMasukPH) "Rp 0"
                        else CreditCalculator.formatRupiah(result.admin)
                    )
                    DetailLine(
                        "Angsuran ke-1 (${result.skemaPembayaranSingkat})",
                        if (result.input.pakaiADDB) "Rp 0 (ADDB)"
                        else CreditCalculator.formatRupiah(result.angsuranBulat)
                    )
                    FormulaBox(
                        text = "TDP Final Sebelum Pembulatan Khusus:\n${CreditCalculator.formatRupiah(result.details.tdpMurni)}"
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
                            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 16.dp),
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
                                text = "BAGIKAN (WA/TEKS)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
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
                                contentDescription = stringResource(R.string.cd_copy),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Salin",
                                style = MaterialTheme.typography.labelLarge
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
                        Text("Lihat pratinjau pesan bagikan yang lebih detail")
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
                                            snackbarHostState.showSnackbar(err.message ?: "Gagal membuka PDF")
                                        }
                                    }
                            },
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 14.dp),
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
                                text = "LIHAT PDF",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = { SimulationPdfExporter.printOrSavePdf(context, result) },
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldAction,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 14.dp),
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
                                text = "CETAK / PDF",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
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
                            text = "HALAMAN INPUT",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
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
                    text = "Pratinjau Pesan Bagikan",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Berisi detail lengkap jenis asuransi (${result.keteranganJenisAsuransiSingkat}), skema, DP, angsuran & TDP. Provisi otomatis disembunyikan.",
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
                        Text("Salin Teks")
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
                        Text("Bagikan")
                    }
                }
            }
        }
    }
    previewPdfFile?.let { file ->
        PdfViewerDialog(
            initialSource = PdfSource.LocalFile(
                file = file,
                title = "Simulasi Kredit - ${result.unitDisplay}"
            ),
            onDismiss = { previewPdfFile = null },
            onPrint = { SimulationPdfExporter.printOrSavePdf(context, result) },
            onShareFile = { pdf ->
                SimulationPdfExporter.sharePdfFile(context, pdf, "Hasil Simulasi Kredit - ${result.unitDisplay}")
            }
        )
    }
}

@Composable
private fun HeroSummaryCard(result: CreditSimulationResult) {
    val accent = com.example.ui.theme.LocalAccentColor.current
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
                        text = result.input.paket.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = result.unitDisplay,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
                InsuranceTypeBadge(
                    jenis = result.input.jenisAsuransi,
                    label = when (result.input.jenisAsuransi) {
                        JenisAsuransi.ALL_RISK -> "ALL RISK"
                        JenisAsuransi.TLO -> "TLO"
                        JenisAsuransi.KOMBINASI -> "KOMBINASI"
                    },
                    onDarkSurface = true
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Angsuran / Bulan (${result.skemaPembayaranSingkat})",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Text(
                    text = CreditCalculator.formatRupiah(result.angsuranBulat),
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Text(
                    text = "× ${result.tenorDisplayBulan} Bulan  •  Asuransi: ${result.keteranganJenisAsuransiSingkat}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f),
                    fontWeight = FontWeight.Medium
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.2f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HeroStat("Total DP (TDP)", CreditCalculator.formatRupiah(result.tdpBulat))
                HeroStat(
                    "DP Murni (${CreditCalculator.formatPercent(result.dpPersenAktual)})",
                    CreditCalculator.formatRupiah(result.details.dpMurni),
                    alignEnd = true
                )
            }
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String, alignEnd: Boolean = false) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SummaryTableCard(result: CreditSimulationResult) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Hasil Simulasi",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            TableRow("Paket", result.input.paket.label, zebra = false)
            TableRow("Unit", result.unitDisplay, zebra = true)
            TableRow("Harga OTR", CreditCalculator.formatRupiah(result.otr), zebra = false)

            SplitTableRow(
                label = "DP Murni",
                leftText = CreditCalculator.formatPercent(result.dpPersenAktual),
                rightText = CreditCalculator.formatRupiah(result.details.dpMurni),
                zebra = true
            )

            TableRow("Tenor", "${result.tenorTahun}th", zebra = false)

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
                    text = "Jenis Asuransi",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.4f)
                )
                Column(
                    modifier = Modifier.weight(0.6f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    InsuranceTypeBadge(
                        jenis = result.input.jenisAsuransi,
                        label = result.keteranganJenisAsuransiSingkat
                    )
                    Text(
                        text = result.keteranganJenisAsuransi,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            TableRow(
                label = result.asuransiLabelTabel,
                value = if (result.isFullAsuPH) "Rp 0 (Masuk PH)" else CreditCalculator.formatRupiah(result.asuransiTampilNominal),
                zebra = false
            )

            SplitTableRow(
                label = "Provisi",
                leftText = CreditCalculator.formatPercent(result.provisiPersen),
                rightText = if (result.input.provisiMasukPH) "" else CreditCalculator.formatRupiah(result.details.nominalProvisi),
                muted = result.input.provisiMasukPH,
                zebra = true
            )

            TableRow(
                label = "Admin",
                value = if (result.input.adminMasukPH) "Rp 0 (Masuk PH)" else CreditCalculator.formatRupiah(result.admin),
                zebra = false
            )

            TableRow(
                label = "Bunga Flat/Tahun",
                value = CreditCalculator.formatPercent(result.bungaTahunanPersen),
                zebra = true
            )

            TableRow(
                label = "Angsuran/Bulan",
                value = "${CreditCalculator.formatRupiah(result.angsuranBulat)} x ${result.tenorDisplayBulan} Bulan",
                highlight = true,
                zebra = false
            )

            TableRow(
                label = "TDP",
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
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = stringResource(R.string.cd_expand),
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
