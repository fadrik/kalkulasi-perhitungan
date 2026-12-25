package com.example.ui.i18n

object EnglishStrings : AppStrings {
    override val code = "en"

    // Navigation
    override val navKredit = "Credit"
    override val navBunga = "Rate"
    override val navAsuransi = "Insurance"
    override val navPdf = "PDF"
    override val navScanner = "Scanner"

    // Common
    override val settingsAndInfo = "Settings & Info"
    override val reset = "Reset"
    override val back = "Back"
    override val share = "Share"
    override val copy = "Copy"
    override val cancel = "Cancel"
    override val save = "Save"
    override val delete = "Delete"
    override val open = "Open"
    override val close = "Close"
    override val edit = "Edit"
    override val apply = "Apply"
    override val expandCollapse = "Expand / Collapse"
    override val yearShort = "y"
    override val monthShort = "Mo"
    override val monthsLabel = "Months"
    override val yearsLabel = "Years"
    override val pagesLabel = "pages"
    override val pageLabel = "Page"
    override val ofLabel = "of"

    // Splash
    override val splashSubtitle = "Credit  •  Rate  •  Insurance  •  PDF"
    override val splashVersionPrefix = "Version"
    override val splashLogoDesc = "Kalkulasi Logo"

    // Settings
    override val settingsTitle = "Settings & Info"
    override val themeSectionTitle = "Appearance"
    override val accentColorLabel = "Accent Color"
    override val languageSectionTitle = "Language"
    override val colorSelectedDesc: (String) -> String = { "$it color selected" }
    override val appInfoTitle = "App Info"
    override val infoCreditTitle = "Credit Simulation"
    override val infoCreditDesc = "Calculate installments, TDP, pure DP, flat rate, ADDM/ADDB options, financed fees (PH), All Risk/TLO/Combination labels, share details & PDF export."
    override val infoInterestTitle = "Interest Converter"
    override val infoInterestDesc = "Convert Flat ↔ Effective interest rates for ADDM and ADDB schemes using 4-decimal Newton-Raphson precision."
    override val infoInsuranceTitle = "Insurance Pro"
    override val infoInsuranceDesc = "Project annual OJK insurance rates up to 8 years by vehicle category & region, comparing All Risk vs TLO (+TPL) and premium difference."
    override val infoPdfTitle = "PDF Viewer"
    override val infoPdfDesc = "Open & read PDF documents from your device with pinch zoom, page navigation, and file sharing."
    override val infoScannerTitle = "Document Scanner"
    override val infoScannerDesc = "Auto scan, standard camera, or multi-image import with crop/filter editing, then save & share as PDF."
    override val appVersionLabel = "App Version"
    override val supportLabel = "Support"
    override val supportSubjectPrefix = "Kalkulasi Support"
    override val noEmailAppToast = "No email app found"
    override val supportCopiedToast = "Support email copied"
    override val copySupportEmailDesc = "Copy support email"

    // Gemini AI Assistant
    override val aiAssistantTitle = "AI Assistant"
    override val aiAssistantSubtitle = "Ask about loans, rates & insurance"
    override val aiOpenDesc = "Open AI Assistant"
    override val aiInputPlaceholder = "Ask about car loans, rates, or insurance..."
    override val aiSendDesc = "Send question"
    override val aiClearChatDesc = "Clear conversation"
    override val aiEmptyHint = "Ask anything about vehicle loan calculations, ADDM vs ADDB, flat vs effective rates, or insurance coverage options."
    override val aiSuggestionAnalyze = "Analyze my simulation result"
    override val aiSuggestionCompareAddm = "What is the difference between ADDM and ADDB?"
    override val aiSuggestionInsurance = "All Risk vs TLO vs Combination?"
    override val aiContextBadge: (String) -> String = { "Context attached: $it" }
    override val aiRetryBtn = "Retry"
    override val aiTimeoutError = "Request timed out. Please try again."
    override val aiEmptyResponseError = "The model returned an empty response."
    override val aiGenericError = "Failed to process AI request."
    override val infoAiTitle = "AI Assistant"
    override val infoAiDesc = "Ask questions and get instant analysis of credit simulations, flat/effective rates, and vehicle insurance options."

    // Amortization Schedule (Flat Rate)
    override val amortOpenDesc = "View amortization schedule"
    override val amortTitle = "Amortization Schedule"
    override val amortSubtitle: (Int, String) -> String = { mo, scheme -> "Flat Rate • $mo Months • $scheme" }
    override val amortPrincipalLabel = "Principal (PH)"
    override val amortTotalInterestLabel = "Total Interest"
    override val amortTotalPaymentLabel = "Total Paid"
    override val amortAddmNote: (Int) -> String = { rem -> "1st installment included in TDP (ADDM), $rem× monthly payments left." }
    override val amortRoundingNote: (String) -> String = { amt -> "Rounded installment in summary: $amt/mo" }
    override val amortColMonth = "Mo"
    override val amortColInstallment = "Payment"
    override val amortColPrincipal = "Principal"
    override val amortColInterest = "Interest"
    override val amortColBalance = "Balance"
    override val amortTotalRowLabel = "TOTAL"
    override val amortShareSubject = "Amortization Schedule (Flat Rate)"
    override val amortShareChooser = "Share Amortization Schedule"

    // Input Screen
    override val creditTitle = "Credit Simulation"
    override val creditSubtitle = "Calculate vehicle installments & TDP"
    override val calculateSimulationBtn = "CALCULATE"
    override val phSectionTitle = "Financed Fee Settings (PH)"
    override val phSectionSubtitle = "Choose fees capitalized into loan principal"
    override val packageCNotice = "Package C (PC): all insurance premiums, TPL & other insurance are included in loan principal."
    override val adminPhLabel = "Admin fee in principal (PH)"
    override val adminPhEnabledHelper = "Available for Package C"
    override val adminPhDisabledHelper = "Active only for Package C"
    override val provisiPhLabel = "Provision fee in principal (PH)"
    override val asuransiPhLabel = "Insurance in principal (PH)"
    override val asuransiPhFullHelper = "All years included automatically (Pkg C PC)"
    override val asuransiPhPartialHelper = "Year 2 to end of tenor included in PH"
    override val addbLabel = "ADDB (Installment in Arrears)"
    override val addbEnabledHelper = "Enable if 1st installment is excluded from TDP"
    override val addbDisabledHelper = "Disabled for 12-month Smartcash"
    override val vehicleSectionTitle = "Package & Vehicle"
    override val vehicleSectionSubtitle = "Unit details, region, and loan tenor"
    override val packageLabel = "Credit Package"
    override val regionLabel = "Region"
    override val vehicleCategoryLabel = "Vehicle Category"
    override val unitNameLabel = "Unit Name (Optional)"
    override val unitNamePlaceholder = "e.g., Pajero Sport"
    override val otrPriceLabel = "OTR Price"
    override val otrPricePlaceholder = "Enter Price"
    override val tenorLabel = "Tenor"
    override val insuranceTypeLabel = "Insurance Type"
    override val financingSectionTitle = "Financing & Target"
    override val financingSectionSubtitle = "Interest rate, fees, and calculation target"
    override val interestLabel = "Rate"
    override val provisionLabel = "Provision"
    override val adminFeeLabel = "Admin Fee"
    override val tjhLabel = "TPL (Third-Party Liability)"
    override val otherInsuranceLabel = "Other Insurance (per Year)"
    override val calculationMethodLabel = "Calculation Mode"
    override val dpPercentLabel = "DP (%)"
    override val targetTdpLabel = "Target TDP (Rp)"
    override val targetTdpPlaceholder = "Enter target TDP"
    override val targetInstallmentLabel = "Target Installment (Rp)"
    override val targetInstallmentPlaceholder = "Enter target installment"

    // Result Screen
    override val resultTitle = "Simulation Result"
    override val resultShareSubject = "Credit Simulation Result"
    override val resultShareChooser = "Share Simulation Result"
    override val resultCopiedMsg = "Simulation text copied"
    override val resultPreviewShareDesc = "Preview share message"
    override val resultBreakdownPhTitle = "1. Loan Principal (PH)"
    override val resultPrincipalLabel = "Initial Principal (OTR - DP)"
    override val resultProvisionPhLabel: (String) -> String = { "Provision in PH ($it)" }
    override val resultAdminPhLabel = "Admin in PH"
    override val resultVehicleInsPhFull: (Int) -> String = { "Vehicle Ins. in PH (Full $it yr)" }
    override val resultTjhPhFull: (Int) -> String = { "TPL in PH (Full $it yr)" }
    override val resultOtherInsPhFull: (Int) -> String = { "Other Ins. in PH (Full $it yr)" }
    override val resultVehicleInsPhRange: (Int) -> String = { "Vehicle Ins. in PH (Yr 2-$it)" }
    override val resultTjhPhRange: (Int) -> String = { "TPL in PH (Yr 2-$it)" }
    override val resultOtherInsPhRange: (Int) -> String = { "Other Ins. in PH (Yr 2-$it)" }
    override val resultTotalPhFormula: (String) -> String = { "TOTAL PH = Initial Principal + Financed Fees\n= $it" }
    override val resultBreakdownInterestTitle = "2. Interest & Installment"
    override val resultTotalFlatInterestLabel = "Total Flat Interest:"
    override val resultFlatInterestFormula: (String, String, Int, String) -> String = { ph, rate, yr, total -> "PH ($ph) × $rate × $yr yr\n= $total" }
    override val resultRawInstallmentLabel = "Exact Installment (unrounded):"
    override val resultRawInstallmentFormula: (Int, String) -> String = { mo, raw -> "(PH + Total Interest) / $mo mo\n= Rp $raw" }
    override val resultBreakdownInsuranceTitle = "3. Insurance Schedule"
    override val resultCoverageTypeLabel = "Coverage Type"
    override val resultYearN: (Int) -> String = { "Year $it" }
    override val resultRateLabel: (String) -> String = { "Rate $it" }
    override val resultTjhPerYear = "TPL / Year"
    override val resultOtherInsPerYear = "Other Ins. / Year"
    override val resultTotalInsOnlyFormula: (String) -> String = { "Total Insurance Premium only (excl. TPL/Other):\n$it" }
    override val resultBreakdownTdpTitle = "4. TDP (First Payment)"
    override val resultPureDpLabel = "Pure DP"
    override val resultInsTdpWithTjh: (String) -> String = { "Yr 1 Ins. & Other (+ TPL $it)" }
    override val resultInsTdpUpfront = "Yr 1 Ins. & Other (Upfront)"
    override val resultInPhZero = "Rp 0 (In PH)"
    override val resultInPhTag = "(In PH)"
    override val resultPayUpfrontTag = "(Upfront)"
    override val resultFirstInstallment: (String) -> String = { "1st Installment ($it)" }
    override val resultTdpBeforeRoundFormula: (String) -> String = { "Final TDP Before Rounding:\n$it" }
    override val resultShareBtn = "SHARE (TEXT)"
    override val resultCopyShortBtn = "Copy"
    override val resultPreviewShareBtn = "Preview share message"
    override val resultViewPdfBtn = "VIEW PDF"
    override val resultPrintPdfBtn = "PRINT / PDF"
    override val resultBackToInputBtn = "INPUT FORM"
    override val resultFailedOpenPdf = "Failed to open PDF"
    override val resultShareSheetTitle = "Share Message Preview"
    override val resultShareSheetSubtitle = "Matches result summary. Provision fee is excluded when shared."
    override val resultCopyTextBtn = "Copy Text"
    override val resultHeroInstallment: (String) -> String = { "Installment / Month ($it)" }
    override val resultHeroMonthCount: (Int, String) -> String = { mo, ins -> "× $mo Months  •  $ins" }
    override val resultHeroTdp = "Total DP (TDP)"
    override val resultHeroPureDp: (String) -> String = { "Pure DP ($it)" }
    override val resultTableTitle = "Simulation Result"
    override val resultTablePackage = "Package"
    override val resultTableUnit = "Unit"
    override val resultTableOtr = "OTR Price"
    override val resultTablePureDp = "Pure DP"
    override val resultTableTenor = "Tenor"
    override val resultTableInsuranceType = "Insurance Type"
    override val resultTableProvision = "Provision"
    override val resultTableAdmin = "Admin"
    override val resultTableFlatInterest = "Flat Rate/Year"
    override val resultTableInstallment = "Installment/Mo"
    override val resultTableTdp = "TDP"
    override val resultTableInstallmentVal: (String, Int) -> String = { amt, mo -> "$amt x $mo Mo" }
    override val resultInPhParenthetical = "(In PH)"
    override val resultZeroInPh = "Rp 0 (In PH)"
    override val resultPdfDocTitle: (String) -> String = { "Credit Simulation - $it" }

    // Interest Converter
    override val interestTitle = "Interest Converter"
    override val interestSubtitle = "Convert Flat ↔ Effective rates"
    override val interestCardTitle = "Loan Rate Converter"
    override val interestCardSubtitle = "4-decimal Newton-Raphson precision"
    override val interestModeLabel = "Conversion Mode"
    override val interestTimingLabel = "Payment Timing"
    override val interestRateLabel = "Rate (%)"
    override val interestTenorLabel = "Tenor (Months)"
    override val interestCalculateBtn = "CONVERT RATE"
    override val interestSchemeTenorLabel = "Scheme & Tenor"
    override val interestSwapBtn = "Swap"
    override val interestCopyResultBtn = "Copy Result"
    override val interestCopiedMsg = "Conversion result copied"
    override val interestEffAnnual = "Annual Effective Rate"
    override val interestFlatAnnual = "Annual Flat Rate"

    // Insurance Projection
    override val insuranceTitle = "Insurance Pro"
    override val insuranceSubtitle = "Regional & 8-year projection details"
    override val insuranceCardTitle = "Projection Parameters"
    override val insuranceCardSubtitle = "Compare All Risk vs TLO rates up to 8 years"
    override val insuranceVehicleTypeLabel = "Vehicle Type"
    override val insuranceOtrPlaceholder = "e.g., 250.000.000"
    override val insuranceTjhLabel = "3rd-Party Liability"
    override val insuranceTjhPlaceholder = "e.g., 10.000.000"
    override val insuranceCalculateBtn = "PROJECT RATES"
    override val insuranceShareSubject: (Int) -> String = { "Insurance Projection $it Yr" }
    override val insuranceShareChooser = "Share Insurance Projection"
    override val insuranceTotalAllRisk: (Int) -> String = { "All Risk ($it Yr)" }
    override val insuranceTotalTlo: (Int) -> String = { "TLO ($it Yr)" }
    override val insuranceYearHeading: (Int) -> String = { "Year $it" }
    override val insuranceCoverageBadge: (Int) -> String = { "Coverage $it%" }
    override val insuranceMarketValueLabel = "Market Value"
    override val insurancePremiumDiffLabel = "Premium Diff."

    // PDF Viewer
    override val pdfViewerTitle = "PDF Viewer"
    override val pdfViewerSubtitle = "Open & read PDF documents"
    override val pdfDefaultDocName = "PDF Document"
    override val pdfPageOf: (Int, Int) -> String = { cur, total -> "Page $cur of $total" }
    override val pdfShareDesc = "Share PDF"
    override val pdfCloseDesc = "Close PDF"
    override val pdfPickFabLabel = "Pick PDF"
    override val pdfEmptyTitle = "Simple PDF Viewer"
    override val pdfEmptyDesc = "Tap the floating Pick PDF button below to open a PDF file from your device."
    override val pdfPickAnotherBtn = "Choose Another PDF"
    override val pdfOpenError = "Cannot open PDF file."
    override val pdfNoPagesError = "This PDF document has no pages."
    override val pdfRenderError = "Failed to render PDF page."
    override val pdfPageImageDesc: (Int) -> String = { "PDF page $it" }
    override val pdfPrevPageDesc = "Previous page"
    override val pdfNextPageDesc = "Next page"
    override val pdfResetZoomDesc = "Reset zoom"
    override val pdfPrintOrSaveDesc = "Print or save PDF"

    // Scanner
    override val scannerTitle = "Scanner"
    override val scannerSubtitleEmpty = "Scan & save documents as PDF"
    override val scannerSubtitleReady: (Int) -> String = { "$it page(s) ready to save" }
    override val scannerPhotoAdded: (Int) -> String = { "Photo added ($it pages)" }
    override val scannerCameraReadError = "Failed to read photo from camera"
    override val scannerCameraUnavailable = "Camera is unavailable"
    override val scannerCameraPermissionMsg = "Camera permission is required to scan documents"
    override val scannerPagesAdded: (Int) -> String = { "$it page(s) added" }
    override val scannerLoadImagesError = "Failed to load selected images"
    override val scannerSavedToDevice = "PDF saved to device"
    override val scannerSaveCopyError = "Failed to save PDF copy"
    override val scannerScannedAdded: (Int) -> String = { "$it scanned page(s) added" }
    override val scannerReadScanError = "Failed to read scan result."
    override val scannerProcessScanError = "Scanner failed to process result. Try Camera or update Google Play Services."
    override val scannerAutoScanFailed = "Auto scanner could not complete the result."
    override val scannerStandardCameraBtn = "Camera"
    override val scannerAutoScanBtn = "Auto Scan"
    override val scannerPickFileBtn = "Pick Files"
    override val scannerSavedMsg: (String) -> String = { "Saved: $it.pdf" }
    override val scannerSaveError = "Failed to save PDF"
    override val scannerShareError = "Failed to share PDF"
    override val scannerSavedDocsTitle = "Saved Documents"
    override val scannerFileCount: (Int) -> String = { "$it file(s)" }
    override val scannerCloseMenuDesc = "Close scan menu"
    override val scannerAddDocDesc = "Add document"
    override val scannerProcessingDoc = "Processing document..."
    override val scannerRenameDraftTitle = "Rename Document"
    override val scannerRenameSavedTitle = "Rename PDF File"
    override val scannerRenamedMsg = "File name updated"
    override val scannerRenameError = "Failed to rename file"
    override val scannerDeleteTitle = "Delete Document?"
    override val scannerDeleteMsg: (String) -> String = { "\"$it.pdf\" will be permanently deleted from the app." }
    override val scannerClearDraftTitle = "Clear Draft?"
    override val scannerClearDraftMsg = "All unsaved pages will be removed."
    override val scannerClearDraftConfirm = "Clear"
    override val scannerEmptyTitle = "Document Scanner"
    override val scannerEmptyDesc = "Tap the + button below to capture from Camera or Pick Files (multiple pages supported), edit, then save or share as PDF."
    override val scannerDraftTitle: (Int) -> String = { "PDF Draft ($it pages)" }
    override val scannerRenameDocDesc = "Rename document"
    override val scannerClearDraftDesc = "Clear draft"
    override val scannerSavePdfBtn = "Save PDF"
    override val scannerPageDesc: (Int) -> String = { "Scanned page $it" }
    override val scannerDeletePageDesc: (Int) -> String = { "Delete page $it" }
    override val scannerMoveLeftDesc = "Move left"
    override val scannerMoveRightDesc = "Move right"
    override val scannerMenuMoreDesc = "More options"
    override val scannerMenuRename = "Rename"
    override val scannerMenuSaveToDevice = "Save to Device"
    override val scannerFileNameLabel = "PDF file name"

    // Scan Page Editor
    override val editorCancelDesc = "Cancel edit"
    override val editorTitle: (Int) -> String = { "Edit Page $it" }
    override val editorTabFilter = "Filter & Color"
    override val editorTabCrop = "Crop"
    override val editorPreviewDesc: (Int) -> String = { "Page $it preview" }
    override val editorRotateLeftDesc = "Rotate left 90 degrees"
    override val editorRotateRightDesc = "Rotate right 90 degrees"
    override val editorBrightnessLabel = "Brightness"
    override val editorContrastLabel = "Contrast"
    override val editorCropHint = "Drag the white corner handles above to crop document edges."
    override val editorFullCropBtn = "Full"
}
