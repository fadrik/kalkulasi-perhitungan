package com.example.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.domain.ConversionMode
import com.example.domain.InstallmentTiming
import com.example.domain.ScanFilter
import com.example.model.InsuranceRider
import com.example.model.JenisAsuransi
import com.example.model.KategoriKendaraan
import com.example.model.MetodePerhitungan
import com.example.model.PaketKredit
import com.example.model.TjhOption
import com.example.model.Wilayah
import com.example.ui.theme.AppAccentColor
import com.example.ui.theme.AppDesignModel
import com.example.ui.theme.AppFontOption
import com.example.ui.theme.ThemeMode
import java.util.Locale

enum class AppLanguage(val code: String, val label: String, val localeTag: String) {
    INDONESIAN("id", "Indonesia", "id-ID"),
    ENGLISH("en", "English", "en-US");

    val locale: Locale
        get() = Locale.forLanguageTag(localeTag)

    fun strings(): AppStrings = when (this) {
        INDONESIAN -> IndonesianStrings
        ENGLISH -> EnglishStrings
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.INDONESIAN }
val LocalAppStrings = staticCompositionLocalOf<AppStrings> { IndonesianStrings }

@Composable
@ReadOnlyComposable
fun appStrings(): AppStrings = LocalAppStrings.current

@Composable
@ReadOnlyComposable
fun appLanguage(): AppLanguage = LocalAppLanguage.current

/**
 * Interface-backed string table to avoid ART/DEX VerifyError caused by
 * data-class constructors exceeding the 255 parameter-register limit.
 */
@Immutable
interface AppStrings {
    val code: String

    // Navigation Tabs
    val navKredit: String
    val navBunga: String
    val navAsuransi: String
    val navPdf: String
    val navScanner: String

    // Common
    val settingsAndInfo: String
    val reset: String
    val back: String
    val share: String
    val copy: String
    val cancel: String
    val save: String
    val delete: String
    val open: String
    val close: String
    val edit: String
    val apply: String
    val expandCollapse: String
    val yearShort: String
    val monthShort: String
    val monthsLabel: String
    val yearsLabel: String
    val pagesLabel: String
    val pageLabel: String
    val ofLabel: String

    // Splash Screen
    val splashSubtitle: String
    val splashVersionPrefix: String
    val splashLogoDesc: String

    // Settings Sheet
    val settingsTitle: String
    val themeSectionTitle: String
    val designModelSectionTitle: String
    val designModelHint: String
    val fontSectionTitle: String
    val fontSelectorSubtitle: String
    val fontSamplePreview: String
    val accentColorLabel: String
    val languageSectionTitle: String
    val colorSelectedDesc: (String) -> String
    val appInfoTitle: String
    val infoCreditTitle: String
    val infoCreditDesc: String
    val infoInterestTitle: String
    val infoInterestDesc: String
    val infoInsuranceTitle: String
    val infoInsuranceDesc: String
    val infoPdfTitle: String
    val infoPdfDesc: String
    val infoScannerTitle: String
    val infoScannerDesc: String
    val appVersionLabel: String
    val aboutKalkulasiTitle: String
    val aboutKalkulasiSubtitle: String
    val aboutKalkulasiIntro: String
    val aboutKalkulasiFeaturesTitle: String
    val supportLabel: String
    val supportSubjectPrefix: String
    val noEmailAppToast: String
    val supportCopiedToast: String
    val copySupportEmailDesc: String

    // Gemini AI Assistant
    val aiAssistantTitle: String
    val aiAssistantSubtitle: String
    val aiOpenDesc: String
    val aiInputPlaceholder: String
    val aiSendDesc: String
    val aiClearChatDesc: String
    val aiEmptyHint: String
    val aiSuggestionAnalyze: String
    val aiSuggestionCompareAddm: String
    val aiSuggestionInsurance: String
    val aiSuggestionVoiceCredit: String
    val aiSuggestionVoiceInterest: String
    val aiContextBadge: (String) -> String
    val aiRetryBtn: String
    val aiTimeoutError: String
    val aiEmptyResponseError: String
    val aiGenericError: String
    val infoAiTitle: String
    val infoAiDesc: String
    val aiMicStartDesc: String
    val aiMicStopDesc: String
    val aiMicCancelDesc: String
    val aiListeningStatus: String
    val aiVoiceProcessingText: String
    val aiVoiceLabel: String
    val aiMicPermissionDenied: String
    val aiMicUnavailableError: String
    val aiTtsOnDesc: String
    val aiTtsOffDesc: String
    val aiOpenResultBtn: String
    val aiCalcCardCreditTitle: String
    val aiCalcCardInterestTitle: String
    val aiCalcCardInsuranceTitle: String
    val aiCalcCardInstallmentLabel: String
    val aiCalcCardTdpLabel: String
    val aiCalcCardAllRiskLabel: String
    val aiCalcCardTloLabel: String

    // Amortization Schedule (Flat Rate)
    val amortOpenDesc: String
    val amortTitle: String
    val amortSubtitle: (Int, String) -> String
    val amortPrincipalLabel: String
    val amortTotalInterestLabel: String
    val amortTotalPaymentLabel: String
    val amortAddmNote: (Int) -> String
    val amortRoundingNote: (String) -> String
    val amortColMonth: String
    val amortColInstallment: String
    val amortColPrincipal: String
    val amortColInterest: String
    val amortColBalance: String
    val amortTotalRowLabel: String
    val amortPaidOffLabel: String
    val amortShareSubject: String
    val amortShareChooser: String
    val amortViewPdfBtn: String
    val amortExportPdfBtn: String
    val amortPdfDocTitle: (String) -> String
    val amortPdfExportFailed: String

    // Input Screen (Simulasi Kredit)
    val creditTitle: String
    val creditSubtitle: String
    val calculateSimulationBtn: String
    val phSectionTitle: String
    val phSectionSubtitle: String
    val packageCNotice: String
    val adminPhLabel: String
    val adminPhEnabledHelper: String
    val adminPhDisabledHelper: String
    val provisiPhLabel: String
    val asuransiPhLabel: String
    val asuransiPhFullHelper: String
    val asuransiPhPartialHelper: String
    val asuransiPhFreeHelper: String
    val smartcashSummaryNotice: String
    val smartcashTenorHelper: String
    val smartcashInsuranceHelper: String
    val smartcashTjhFreeHelper: String
    val smartcashRateHelper: String
    val addbLabel: String
    val addbEnabledHelper: String
    val addbDisabledHelper: String
    val vehicleSectionTitle: String
    val vehicleSectionSubtitle: String
    val packageLabel: String
    val regionLabel: String
    val vehicleCategoryLabel: String
    val unitNameLabel: String
    val unitNamePlaceholder: String
    val otrPriceLabel: String
    val otrPricePlaceholder: String
    val tenorLabel: String
    val insuranceTypeLabel: String
    val financingSectionTitle: String
    val financingSectionSubtitle: String
    val interestLabel: String
    val provisionLabel: String
    val interestAndProvisionPerTenorTitle: String
    val interestShortLabel: String
    val provisionShortLabel: String
    val tenorPillLabel: (Int) -> String
    val resultTenorSelectorLabel: String
    val adminFeeLabel: String
    val tjhLabel: String
    val otherInsuranceLabel: String
    val calculationMethodLabel: String
    val dpPercentLabel: String
    val targetTdpLabel: String
    val targetTdpPlaceholder: String
    val targetInstallmentLabel: String
    val targetInstallmentPlaceholder: String

    // Result Screen
    val resultTitle: String
    val resultShareSubject: String
    val resultShareChooser: String
    val resultCopiedMsg: String
    val resultPreviewShareDesc: String
    val resultBreakdownPhTitle: String
    val resultPrincipalLabel: String
    val resultProvisionPhLabel: (String) -> String
    val resultAdminPhLabel: String
    val resultVehicleInsPhFull: (Int) -> String
    val resultTjhPhFull: (Int) -> String
    val resultOtherInsPhFull: (Int) -> String
    val resultVehicleInsPhRange: (Int) -> String
    val resultTjhPhRange: (Int) -> String
    val resultOtherInsPhRange: (Int) -> String
    val resultTotalPhFormula: (String) -> String
    val resultBreakdownInterestTitle: String
    val resultTotalFlatInterestLabel: String
    val resultFlatInterestFormula: (String, String, Int, String) -> String
    val resultRawInstallmentLabel: String
    val resultRawInstallmentFormula: (Int, String) -> String
    val resultBreakdownInsuranceTitle: String
    val resultCoverageTypeLabel: String
    val resultYearN: (Int) -> String
    val resultRateLabel: (String) -> String
    val resultTjhPerYear: String
    val resultOtherInsPerYear: String
    val resultTotalInsOnlyFormula: (String) -> String
    val resultBreakdownTdpTitle: String
    val resultPureDpLabel: String
    val resultInsTdpWithTjh: (String) -> String
    val resultInsTdpUpfront: String
    val resultInPhZero: String
    val resultInPhTag: String
    val resultPayUpfrontTag: String
    val resultFirstInstallment: (String) -> String
    val resultTdpBeforeRoundFormula: (String) -> String
    val resultShareBtn: String
    val resultCopyShortBtn: String
    val resultPreviewShareBtn: String
    val resultViewPdfBtn: String
    val resultPrintPdfBtn: String
    val resultBackToInputBtn: String
    val resultFailedOpenPdf: String
    val resultShareSheetTitle: String
    val resultShareSheetSubtitle: String
    val resultCopyTextBtn: String
    val resultHeroInstallment: (String) -> String
    val resultHeroMonthCount: (Int, String) -> String
    val resultHeroTdp: String
    val resultHeroPureDp: (String) -> String
    val resultTableTitle: String
    val resultTablePackage: String
    val resultTableUnit: String
    val resultTableOtr: String
    val resultTablePureDp: String
    val resultTableTenor: String
    val resultTableInsuranceType: String
    val resultTableProvision: String
    val resultTableAdmin: String
    val resultTableFlatInterest: String
    val resultTableInstallment: String
    val resultTableTdp: String
    val resultTableInstallmentVal: (String, Int) -> String
    val resultInPhParenthetical: String
    val resultZeroInPh: String
    val resultFreeLabel: String
    val resultFreeInsuranceValue: String
    val resultFreePlusExtras: (String) -> String
    val resultFreeInsuranceRateLabel: String
    val resultFreeInsuranceFormula: String
    val resultPdfDocTitle: (String) -> String

    // Interest Converter Screen
    val interestTitle: String
    val interestSubtitle: String
    val interestCardTitle: String
    val interestCardSubtitle: String
    val interestModeLabel: String
    val interestTimingLabel: String
    val interestRateLabel: String
    val interestTenorLabel: String
    val interestCalculateBtn: String
    val interestSchemeTenorLabel: String
    val interestSwapBtn: String
    val interestCopyResultBtn: String
    val interestCopiedMsg: String
    val interestEffAnnual: String
    val interestFlatAnnual: String

    // Insurance Projection Screen
    val insuranceTitle: String
    val insuranceSubtitle: String
    val insuranceCardTitle: String
    val insuranceCardSubtitle: String
    val insuranceVehicleTypeLabel: String
    val insuranceOtrPlaceholder: String
    val insuranceManualOtherLabel: String
    val insuranceOtherPlaceholder: String
    val insuranceExtOtherShort: String
    val riderFieldLabel: (Int) -> String
    val riderNoneSelected: String
    val riderRegionHelper: (Int, String) -> String
    val riderMaxReachedHelper: (Int) -> String
    val riderSheetTitle: String
    val riderSheetSubtitle: (String) -> String
    val riderClearBtn: String
    val insuranceCalculateBtn: String
    val insuranceShareSubject: (Int) -> String
    val insuranceShareChooser: String
    val insuranceTotalAllRisk: (Int) -> String
    val insuranceTotalTlo: (Int) -> String
    val insuranceYearHeading: (Int) -> String
    val insuranceCoverageBadge: (Int) -> String
    val insuranceMarketValueLabel: String
    val insurancePremiumDiffLabel: String

    // PDF Viewer Screen & Dialog
    val pdfViewerTitle: String
    val pdfViewerSubtitle: String
    val pdfDefaultDocName: String
    val pdfPageOf: (Int, Int) -> String
    val pdfShareDesc: String
    val pdfCloseDesc: String
    val pdfPickFabLabel: String
    val pdfEmptyTitle: String
    val pdfEmptyDesc: String
    val pdfPickAnotherBtn: String
    val pdfOpenError: String
    val pdfNoPagesError: String
    val pdfRenderError: String
    val pdfPageImageDesc: (Int) -> String
    val pdfPrevPageDesc: String
    val pdfNextPageDesc: String
    val pdfResetZoomDesc: String
    val pdfPrintOrSaveDesc: String
    val pdfHistorySectionTitle: String
    val pdfHistoryCountBadge: (Int, Int) -> String
    val pdfHistoryClearAllBtn: String
    val pdfHistoryClearAllTitle: String
    val pdfHistoryClearAllMsg: String
    val pdfHistoryDeleteTitle: String
    val pdfHistoryDeleteMsg: (String) -> String
    val pdfHistoryRenameTitle: String
    val pdfHistoryRenamedMsg: String
    val pdfHistoryRemovedMsg: String
    val pdfHistoryMoreOptionsDesc: String
    val pdfHistoryHistoryDesc: String

    // Scanner Screen
    val scannerTitle: String
    val scannerSubtitleEmpty: String
    val scannerSubtitleReady: (Int) -> String
    val scannerPhotoAdded: (Int) -> String
    val scannerCameraReadError: String
    val scannerCameraUnavailable: String
    val scannerCameraPermissionMsg: String
    val scannerPagesAdded: (Int) -> String
    val scannerLoadImagesError: String
    val scannerSavedToDevice: String
    val scannerSaveCopyError: String
    val scannerScannedAdded: (Int) -> String
    val scannerReadScanError: String
    val scannerProcessScanError: String
    val scannerAutoScanFailed: String
    val scannerStandardCameraBtn: String
    val scannerAutoScanBtn: String
    val scannerPickFileBtn: String
    val scannerSavedMsg: (String) -> String
    val scannerSaveError: String
    val scannerShareError: String
    val scannerSavedDocsTitle: String
    val scannerFileCount: (Int) -> String
    val scannerCloseMenuDesc: String
    val scannerAddDocDesc: String
    val scannerProcessingDoc: String
    val scannerRenameDraftTitle: String
    val scannerRenameSavedTitle: String
    val scannerRenamedMsg: String
    val scannerRenameError: String
    val scannerDeleteTitle: String
    val scannerDeleteMsg: (String) -> String
    val scannerClearDraftTitle: String
    val scannerClearDraftMsg: String
    val scannerClearDraftConfirm: String
    val scannerEmptyTitle: String
    val scannerEmptyDesc: String
    val scannerDraftTitle: (Int) -> String
    val scannerRenameDocDesc: String
    val scannerClearDraftDesc: String
    val scannerSavePdfBtn: String
    val scannerPageDesc: (Int) -> String
    val scannerDeletePageDesc: (Int) -> String
    val scannerMoveLeftDesc: String
    val scannerMoveRightDesc: String
    val scannerMenuMoreDesc: String
    val scannerMenuRename: String
    val scannerMenuSaveToDevice: String
    val scannerFileNameLabel: String

    // Scan Page Editor Dialog
    val editorCancelDesc: String
    val editorTitle: (Int) -> String
    val editorTabFilter: String
    val editorTabCrop: String
    val editorPreviewDesc: (Int) -> String
    val editorRotateLeftDesc: String
    val editorRotateRightDesc: String
    val editorBrightnessLabel: String
    val editorContrastLabel: String
    val editorCropHint: String
    val editorFullCropBtn: String

    // Form Collapse, Reset Guard, Search & Insurance Summary
    val creditExtraInsSectionTitle: String
    val creditExtraInsNoneSummary: String
    val creditPhDefaultSummary: String
    val creditPhPackageCSummary: String
    val resetConfirmTitle: String
    val resetConfirmMsg: String
    val resetConfirmBtn: String
    val pdfHistorySearchPlaceholder: String
    val pdfHistorySearchEmpty: (String) -> String
    val scannerSearchPlaceholder: String
    val scannerSearchEmpty: (String) -> String
    val clearSearchDesc: String
    val insuranceSummaryTitle: (Int) -> String
    val insuranceTotalDiffLabel: String

    fun themeModeLabel(mode: ThemeMode): String = when (mode) {
        ThemeMode.SYSTEM -> if (code == "en") "System" else "Sistem"
        ThemeMode.LIGHT -> if (code == "en") "Light" else "Terang"
        ThemeMode.DARK -> if (code == "en") "Dark" else "Gelap"
    }

    fun accentLabel(accent: AppAccentColor): String = when (accent) {
        AppAccentColor.INDIGO -> "Indigo"
        AppAccentColor.OCEAN -> if (code == "en") "Ocean" else "Biru Laut"
        AppAccentColor.EMERALD -> if (code == "en") "Emerald" else "Zamrud"
        AppAccentColor.VIOLET -> if (code == "en") "Violet" else "Ungu"
        AppAccentColor.AMBER -> "Amber"
        AppAccentColor.CRIMSON -> if (code == "en") "Crimson" else "Marun"
        AppAccentColor.BLACK -> if (code == "en") "Black" else "Hitam"
    }

    fun designModelLabel(model: AppDesignModel): String = when (model) {
        AppDesignModel.MATERIAL_3 -> "Material 3"
        AppDesignModel.MINIMAL_CLEAN -> if (code == "en") "Minimalist" else "Minimalis"
        AppDesignModel.BENTO_TEGAS -> if (code == "en") "Bento Crisp" else "Bento Tegas"
    }

    fun designModelDesc(model: AppDesignModel): String = when (model) {
        AppDesignModel.MATERIAL_3 -> if (code == "en") {
            "Expressive rounded corners with soft Material 3 elevation"
        } else {
            "Sudut membulat ekspresif dengan elevasi lembut khas Material 3"
        }
        AppDesignModel.MINIMAL_CLEAN -> if (code == "en") {
            "Clean flat surfaces, hairline borders, and soft-filled inputs"
        } else {
            "Tampilan datar bersih, garis tipis, dan kolom input semi-transparan"
        }
        AppDesignModel.BENTO_TEGAS -> if (code == "en") {
            "Crisp dashboard corners with structured high-contrast borders"
        } else {
            "Sudut tegas bergaya dashboard dengan bingkai garis kontras"
        }
    }

    fun fontLabel(font: AppFontOption): String = when (font) {
        AppFontOption.PLUS_JAKARTA -> "Plus Jakarta"
        AppFontOption.ROBOTO -> "Roboto"
        AppFontOption.POPPINS -> "Poppins"
        AppFontOption.MONTSERRAT -> "Montserrat"
        AppFontOption.OPEN_SANS -> "Open Sans"
        AppFontOption.LATO -> "Lato"
        AppFontOption.INTER -> "Inter"
        AppFontOption.OUTFIT -> "Outfit"
        AppFontOption.SPACE_GROTESK -> "Space Grotesk"
        AppFontOption.ROBOTO_MONO -> "Roboto Mono"
        AppFontOption.SYSTEM -> if (code == "en") "System (Default)" else "Sistem (Bawaan)"
    }

    fun paketLabel(paket: PaketKredit): String = when (paket) {
        PaketKredit.PAKET_A -> if (code == "en") "Package A" else "Paket A"
        PaketKredit.PAKET_B -> if (code == "en") "Package B" else "Paket B"
        PaketKredit.PAKET_C -> if (code == "en") "Package C" else "Paket C"
        PaketKredit.SMARTCASH -> "Smartcash"
        PaketKredit.SPESIAL_RATE -> if (code == "en") "Special Rate" else "Spesial Rate"
        PaketKredit.PAKET_BUNGA_SPESIAL -> if (code == "en") "Special Interest Pkg" else "Paket Bunga Spesial"
        PaketKredit.PAKET_BUNGA_NOL -> if (code == "en") "0% Interest Pkg" else "Paket Bunga 0%"
        PaketKredit.NON_PAKET -> if (code == "en") "Non-Package" else "Non Paket"
    }

    fun wilayahLabel(wilayah: Wilayah): String = when (wilayah) {
        Wilayah.WILAYAH_1 -> if (code == "en") "Region 1 (Sumatra & Surrounding)" else "Wilayah 1 (Sumatera & Sekitarnya)"
        Wilayah.WILAYAH_2 -> if (code == "en") "Region 2 (Jakarta, West Java, Banten)" else "Wilayah 2 (DKI, Jabar, Banten)"
        Wilayah.WILAYAH_3 -> if (code == "en") "Region 3 (Central/East Java, Bali, etc.)" else "Wilayah 3 (Jateng, Jatim, Bali, dll)"
    }

    fun kategoriLabel(kategori: KategoriKendaraan): String = when (kategori) {
        KategoriKendaraan.PC -> if (code == "en") "PC - Passenger (Non Bus/Truck)" else "PC - Penumpang (Non Bus/Truk)"
        KategoriKendaraan.LCV -> if (code == "en") "LCV - Truck & Pickup" else "LCV - Truk & Pickup"
        KategoriKendaraan.BUS -> "BUS"
    }

    fun jenisAsuransiDropdownLabel(jenis: JenisAsuransi): String = when (jenis) {
        JenisAsuransi.ALL_RISK -> "All Risk (Comprehensive)"
        JenisAsuransi.TLO -> "TLO (Total Loss Only)"
        JenisAsuransi.KOMBINASI -> if (code == "en") "Combination (Yr 1 AR + TLO)" else "Kombinasi (1 Thn AR + Sisa TLO)"
    }

    fun jenisAsuransiSimpleLabel(jenis: JenisAsuransi): String = when (jenis) {
        JenisAsuransi.ALL_RISK -> "All Risk"
        JenisAsuransi.TLO -> "TLO"
        JenisAsuransi.KOMBINASI -> if (code == "en") "Combination" else "Kombinasi"
    }

    fun insuranceCoverageWithExtrasLabel(
        jenis: JenisAsuransi,
        hasTjh: Boolean,
        riders: List<InsuranceRider>,
        hasManualOther: Boolean
    ): String {
        val base = jenisAsuransiSimpleLabel(jenis)
        val extras = buildList {
            if (hasTjh) add("TJH")
            riders.forEach { add(riderShortLabel(it)) }
            if (hasManualOther) add(insuranceExtOtherShort)
        }
        return if (extras.isEmpty()) base else "$base + ${extras.joinToString(" + ")}"
    }

    fun metodeLabel(metode: MetodePerhitungan): String = when (metode) {
        MetodePerhitungan.PERSEN -> "DP (%)"
        MetodePerhitungan.TDP -> "TDP (Rp)"
        MetodePerhitungan.ANGSURAN -> if (code == "en") "Installment" else "Angsuran (Rp)"
    }

    fun tjhLabel(option: TjhOption): String = when (option) {
        TjhOption.NONE -> if (code == "en") "None (0)" else "Tidak Ada (0)"
        TjhOption.TJH_100 -> if (code == "en") "Rp 100.000/yr (UP 10jt)" else "Rp 100.000/thn (UP 10jt)"
        TjhOption.TJH_150 -> if (code == "en") "Rp 150.000/yr (UP 15jt)" else "Rp 150.000/thn (UP 15jt)"
        TjhOption.TJH_375 -> if (code == "en") "Rp 375.000/yr (UP 50jt)" else "Rp 375.000/thn (UP 50jt)"
    }

    fun riderLabel(rider: InsuranceRider): String = when (rider) {
        InsuranceRider.FLOOD_WIND -> if (code == "en") "Flood & Windstorm" else "Banjir & Angin Topan"
        InsuranceRider.EARTHQUAKE -> if (code == "en") "Earthquake & Tsunami" else "Gempa Bumi & Tsunami"
        InsuranceRider.SRCC -> if (code == "en") "Riot & Strike" else "Huru-Hara / Kerusuhan"
        InsuranceRider.TERRORISM -> if (code == "en") "Terrorism & Sabotage" else "Terorisme & Sabotase"
        InsuranceRider.PA_DRIVER -> if (code == "en") "Driver PA (UP 10jt)" else "PA Pengemudi (UP 10jt)"
        InsuranceRider.PA_PASSENGER -> if (code == "en") "Passenger PA (4×10jt)" else "PA Penumpang (4×10jt)"
    }

    fun riderShortLabel(rider: InsuranceRider): String = when (rider) {
        InsuranceRider.FLOOD_WIND -> if (code == "en") "Flood" else "Banjir"
        InsuranceRider.EARTHQUAKE -> if (code == "en") "Earthquake" else "Gempa"
        InsuranceRider.SRCC -> "SRCC"
        InsuranceRider.TERRORISM -> if (code == "en") "Terrorism" else "Terorisme"
        InsuranceRider.PA_DRIVER -> if (code == "en") "Driver PA" else "PA Sopir"
        InsuranceRider.PA_PASSENGER -> if (code == "en") "Pass. PA" else "PA Penump."
    }

    fun conversionModeLabel(mode: ConversionMode): String = when (mode) {
        ConversionMode.FLAT_TO_EFF -> if (code == "en") "Flat → Effective" else "Flat → Efektif"
        ConversionMode.EFF_TO_FLAT -> if (code == "en") "Effective → Flat" else "Efektif → Flat"
    }

    fun installmentTimingLabel(timing: InstallmentTiming): String = when (timing) {
        InstallmentTiming.ADDM -> if (code == "en") "ADDM (Advance)" else "ADDM (Di Muka)"
        InstallmentTiming.ADDB -> if (code == "en") "ADDB (Arrears)" else "ADDB (Di Belakang)"
    }

    fun scanFilterLabel(filter: ScanFilter): String = when (filter) {
        ScanFilter.ORIGINAL -> if (code == "en") "Original" else "Asli"
        ScanFilter.MAGIC -> if (code == "en") "Bright HD" else "Cerah HD"
        ScanFilter.DOCUMENT -> if (code == "en") "Document" else "Dokumen"
        ScanFilter.GRAYSCALE -> if (code == "en") "Grayscale" else "Abu-abu"
    }

    fun insuranceTableLabel(isFullAsuPh: Boolean, isFirstYearInTdp: Boolean): String = when {
        isFullAsuPh -> if (code == "en") "Insurance (In PH)" else "Asuransi (Masuk PH)"
        isFirstYearInTdp -> if (code == "en") "Year 1 Insurance" else "Asuransi Thn 1"
        else -> if (code == "en") "Insurance" else "Asuransi"
    }

    fun translateValidationError(raw: String): String {
        if (code != "en") return raw
        return when {
            raw.contains("Harga OTR terlebih dahulu", ignoreCase = true) -> "Enter OTR price first"
            raw.contains("Harga OTR wajib diisi", ignoreCase = true) -> "OTR price must be greater than 0."
            raw.contains("Masukkan target TDP", ignoreCase = true) -> "Enter target TDP"
            raw.contains("Target TDP wajib diisi", ignoreCase = true) -> "Target TDP must be greater than 0."
            raw.contains("Target TDP terlalu kecil", ignoreCase = true) -> raw.replace("Target TDP terlalu kecil. Minimal sekitar", "Target TDP is too low. Minimum around")
            raw.contains("Target TDP terlalu besar", ignoreCase = true) -> raw.replace("Target TDP terlalu besar. Maksimal sekitar", "Target TDP is too high. Maximum around")
            raw.contains("Masukkan target Angsuran", ignoreCase = true) -> "Enter target installment"
            raw.contains("Target Angsuran wajib diisi", ignoreCase = true) -> "Target installment must be greater than 0."
            raw.contains("Target Angsuran terlalu besar", ignoreCase = true) -> raw.replace("Target Angsuran terlalu besar. Maksimal sekitar", "Target installment is too high. Maximum around")
            raw.contains("Target Angsuran terlalu kecil", ignoreCase = true) -> raw.replace("Target Angsuran terlalu kecil. Minimal sekitar", "Target installment is too low. Minimum around")
            raw.contains("Gagal menghitung simulasi", ignoreCase = true) -> "Failed to calculate simulation."
            raw.contains("angka bunga", ignoreCase = true) -> "Enter a valid interest rate."
            raw.contains("tenor", ignoreCase = true) -> "Enter a valid tenor in months."
            else -> raw
        }
    }
}
