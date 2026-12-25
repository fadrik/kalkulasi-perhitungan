package com.example.ui.i18n

object IndonesianStrings : AppStrings {
    override val code = "id"

    // Navigation
    override val navKredit = "Kredit"
    override val navBunga = "Bunga"
    override val navAsuransi = "Asuransi"
    override val navPdf = "PDF"
    override val navScanner = "Scanner"

    // Common
    override val settingsAndInfo = "Pengaturan & Info"
    override val reset = "Reset"
    override val back = "Kembali"
    override val share = "Bagikan"
    override val copy = "Salin"
    override val cancel = "Batal"
    override val save = "Simpan"
    override val delete = "Hapus"
    override val open = "Buka"
    override val close = "Tutup"
    override val edit = "Edit"
    override val apply = "Terapkan"
    override val expandCollapse = "Perluas / Ciutkan"
    override val yearShort = "th"
    override val monthShort = "Bln"
    override val monthsLabel = "Bulan"
    override val yearsLabel = "Tahun"
    override val pagesLabel = "halaman"
    override val pageLabel = "Halaman"
    override val ofLabel = "dari"

    // Splash
    override val splashSubtitle = "Kredit  •  Bunga  •  Asuransi  •  PDF"
    override val splashVersionPrefix = "Versi"
    override val splashLogoDesc = "Logo Kalkulasi"

    // Settings
    override val settingsTitle = "Pengaturan & Info"
    override val themeSectionTitle = "Tema Tampilan"
    override val accentColorLabel = "Warna Aksen"
    override val languageSectionTitle = "Bahasa"
    override val colorSelectedDesc: (String) -> String = { "Warna $it dipilih" }
    override val appInfoTitle = "Info Aplikasi"
    override val infoCreditTitle = "Simulasi Kredit"
    override val infoCreditDesc = "Hitung angsuran, TDP, DP murni, bunga flat, opsi ADDM/ADDB, kapitalisasi biaya ke Pokok Hutang (PH), label All Risk/TLO/Kombinasi, bagikan detail & ekspor/pratinjau PDF."
    override val infoInterestTitle = "Konversi Bunga"
    override val infoInterestDesc = "Konversi suku bunga Flat ↔ Efektif untuk skema ADDM dan ADDB menggunakan metode Newton-Raphson presisi 4 angka desimal."
    override val infoInsuranceTitle = "Asuransi Pro"
    override val infoInsuranceDesc = "Proyeksi tarif asuransi OJK per tahun hingga 8 tahun berdasarkan kategori kendaraan & wilayah, lengkap dengan perbandingan All Risk vs TLO (+TJH) dan selisih premi."
    override val infoPdfTitle = "PDF Viewer"
    override val infoPdfDesc = "Buka & baca dokumen PDF dari perangkat dengan zoom cubit, navigasi halaman, dan berbagi file."
    override val infoScannerTitle = "Scanner Dokumen"
    override val infoScannerDesc = "Pindai otomatis, kamera biasa, atau pilih banyak gambar, edit crop/filter, lalu simpan & bagikan sebagai PDF."
    override val appVersionLabel = "Versi Aplikasi"
    override val supportLabel = "Support"
    override val supportSubjectPrefix = "Support Kalkulasi"
    override val noEmailAppToast = "Tidak ada aplikasi email"
    override val supportCopiedToast = "Email support disalin"
    override val copySupportEmailDesc = "Salin email support"

    // Gemini AI Assistant
    override val aiAssistantTitle = "Asisten AI"
    override val aiAssistantSubtitle = "Tanya simulasi kredit, bunga & asuransi"
    override val aiOpenDesc = "Buka Asisten AI"
    override val aiInputPlaceholder = "Tanyakan tentang kredit, bunga, atau asuransi..."
    override val aiSendDesc = "Kirim pertanyaan"
    override val aiClearChatDesc = "Hapus percakapan"
    override val aiEmptyHint = "Tanyakan apa saja seputar perhitungan kredit kendaraan, perbedaan ADDM/ADDB, bunga flat vs efektif, atau pilihan asuransi."
    override val aiSuggestionAnalyze = "Analisis hasil simulasi saya"
    override val aiSuggestionCompareAddm = "Apa beda ADDM dan ADDB?"
    override val aiSuggestionInsurance = "Kapan pilih All Risk vs TLO vs Kombinasi?"
    override val aiContextBadge: (String) -> String = { "Konteks terlampir: $it" }
    override val aiRetryBtn = "Coba Lagi"
    override val aiTimeoutError = "Permintaan melebihi batas waktu. Silakan coba lagi."
    override val aiEmptyResponseError = "AI mengembalikan jawaban kosong."
    override val aiGenericError = "Gagal memproses permintaan AI."
    override val infoAiTitle = "Asisten AI"
    override val infoAiDesc = "Tanya & analisis hasil simulasi kredit, skema bunga flat/efektif, serta pilihan asuransi kendaraan secara instan."

    // Amortization Schedule (Flat Rate)
    override val amortOpenDesc = "Lihat tabel amortisasi"
    override val amortTitle = "Tabel Amortisasi"
    override val amortSubtitle: (Int, String) -> String = { mo, scheme -> "Bunga Flat • $mo Bulan • $scheme" }
    override val amortPrincipalLabel = "Pokok (PH)"
    override val amortTotalInterestLabel = "Total Bunga"
    override val amortTotalPaymentLabel = "Total Bayar"
    override val amortAddmNote: (Int) -> String = { rem -> "Angsuran ke-1 masuk TDP (ADDM), sisa $rem× cicilan bulanan." }
    override val amortRoundingNote: (String) -> String = { amt -> "Angsuran dibulatkan di ringkasan: $amt/bln" }
    override val amortColMonth = "Bln"
    override val amortColInstallment = "Angsuran"
    override val amortColPrincipal = "Pokok"
    override val amortColInterest = "Bunga"
    override val amortColBalance = "Sisa Pokok"
    override val amortTotalRowLabel = "TOTAL"
    override val amortShareSubject = "Tabel Amortisasi (Bunga Flat)"
    override val amortShareChooser = "Bagikan Tabel Amortisasi"

    // Input Screen
    override val creditTitle = "Simulasi Kredit"
    override val creditSubtitle = "Hitung angsuran & TDP kredit kendaraan"
    override val calculateSimulationBtn = "HITUNG SIMULASI"
    override val phSectionTitle = "Pengaturan Biaya Masuk PH"
    override val phSectionSubtitle = "Atur komponen yang dikapitalisasi ke Pokok Hutang"
    override val packageCNotice = "Paket C (PC): seluruh premi asuransi, TJH & asuransi lain otomatis masuk Pokok Hutang."
    override val adminPhLabel = "Admin masuk Pokok Hutang"
    override val adminPhEnabledHelper = "Tersedia untuk Paket C"
    override val adminPhDisabledHelper = "Hanya aktif pada Paket C"
    override val provisiPhLabel = "Provisi masuk Pokok Hutang"
    override val asuransiPhLabel = "Asuransi masuk Pokok Hutang"
    override val asuransiPhFullHelper = "Otomatis full semua tahun (Paket C PC)"
    override val asuransiPhPartialHelper = "Tahun 2 s/d akhir tenor masuk PH"
    override val addbLabel = "ADDB (Angsuran Dibayar Di Belakang)"
    override val addbEnabledHelper = "Aktifkan bila angsuran ke-1 tidak masuk TDP"
    override val addbDisabledHelper = "Nonaktif untuk Smartcash 12 bulan"
    override val vehicleSectionTitle = "Paket & Kendaraan"
    override val vehicleSectionSubtitle = "Data unit, wilayah, dan tenor kredit"
    override val packageLabel = "Paket Kredit"
    override val regionLabel = "Wilayah"
    override val vehicleCategoryLabel = "Kategori Kendaraan"
    override val unitNameLabel = "Nama Unit (Opsional)"
    override val unitNamePlaceholder = "Contoh: Pajero Sport"
    override val otrPriceLabel = "Harga OTR"
    override val otrPricePlaceholder = "Masukkan Harga"
    override val tenorLabel = "Tenor"
    override val insuranceTypeLabel = "Jenis Asuransi"
    override val financingSectionTitle = "Pembiayaan & Opsi Hitung"
    override val financingSectionSubtitle = "Bunga, biaya tambahan, dan target perhitungan"
    override val interestLabel = "Bunga"
    override val provisionLabel = "Provisi"
    override val adminFeeLabel = "Biaya Admin"
    override val tjhLabel = "TJH (Tanggung Jawab Hukum)"
    override val otherInsuranceLabel = "Asuransi Lain (per Tahun)"
    override val calculationMethodLabel = "Opsi Perhitungan"
    override val dpPercentLabel = "DP (%)"
    override val targetTdpLabel = "Target TDP (Rp)"
    override val targetTdpPlaceholder = "Masukkan target TDP"
    override val targetInstallmentLabel = "Target Angsuran (Rp)"
    override val targetInstallmentPlaceholder = "Masukkan target angsuran"

    // Result Screen
    override val resultTitle = "Hasil Simulasi"
    override val resultShareSubject = "Hasil Simulasi Kredit"
    override val resultShareChooser = "Bagikan Hasil Simulasi"
    override val resultCopiedMsg = "Teks simulasi berhasil disalin"
    override val resultPreviewShareDesc = "Pratinjau pesan bagikan"
    override val resultBreakdownPhTitle = "1. Rincian Pokok Hutang (PH)"
    override val resultPrincipalLabel = "Pokok Awal (OTR - DP Murni)"
    override val resultProvisionPhLabel: (String) -> String = { "Provisi Masuk PH ($it)" }
    override val resultAdminPhLabel = "Admin Masuk PH"
    override val resultVehicleInsPhFull: (Int) -> String = { "Asuransi Kendaraan Masuk PH (Full $it Thn)" }
    override val resultTjhPhFull: (Int) -> String = { "TJH Masuk PH (Full $it Thn)" }
    override val resultOtherInsPhFull: (Int) -> String = { "Asuransi Lain Masuk PH (Full $it Thn)" }
    override val resultVehicleInsPhRange: (Int) -> String = { "Asuransi Kendaraan Masuk PH (Thn 2-$it)" }
    override val resultTjhPhRange: (Int) -> String = { "TJH Masuk PH (Thn 2-$it)" }
    override val resultOtherInsPhRange: (Int) -> String = { "Asuransi Lain Masuk PH (Thn 2-$it)" }
    override val resultTotalPhFormula: (String) -> String = { "TOTAL PH = Pokok Awal + Komponen Kapitalisasi\n= $it" }
    override val resultBreakdownInterestTitle = "2. Rincian Bunga & Angsuran"
    override val resultTotalFlatInterestLabel = "Bunga Flat Total:"
    override val resultFlatInterestFormula: (String, String, Int, String) -> String = { ph, rate, yr, total -> "PH ($ph) × $rate × $yr Thn\n= $total" }
    override val resultRawInstallmentLabel = "Angsuran Murni (sebelum pembulatan):"
    override val resultRawInstallmentFormula: (Int, String) -> String = { mo, raw -> "(PH + Total Bunga) / $mo Bln\n= Rp $raw" }
    override val resultBreakdownInsuranceTitle = "3. Rincian Asuransi Berjalan"
    override val resultCoverageTypeLabel = "Jenis Perlindungan"
    override val resultYearN: (Int) -> String = { "Tahun $it" }
    override val resultRateLabel: (String) -> String = { "Rate $it" }
    override val resultTjhPerYear = "TJH / Tahun"
    override val resultOtherInsPerYear = "Asuransi Lain / Tahun"
    override val resultTotalInsOnlyFormula: (String) -> String = { "Total Premi Asuransi saja (diluar TJH/Lain):\n$it" }
    override val resultBreakdownTdpTitle = "4. Rincian TDP (Pembayaran Pertama)"
    override val resultPureDpLabel = "DP Murni"
    override val resultInsTdpWithTjh: (String) -> String = { "Asuransi & Lain Thn 1 (+ TJH $it)" }
    override val resultInsTdpUpfront = "Asuransi & Lain-lain Thn 1 (Upfront)"
    override val resultInPhZero = "Rp 0 (Masuk PH)"
    override val resultInPhTag = "(Masuk PH)"
    override val resultPayUpfrontTag = "(Bayar di Depan)"
    override val resultFirstInstallment: (String) -> String = { "Angsuran ke-1 ($it)" }
    override val resultTdpBeforeRoundFormula: (String) -> String = { "TDP Final Sebelum Pembulatan Khusus:\n$it" }
    override val resultShareBtn = "BAGIKAN (WA/TEKS)"
    override val resultCopyShortBtn = "Salin"
    override val resultPreviewShareBtn = "Lihat pratinjau pesan bagikan"
    override val resultViewPdfBtn = "LIHAT PDF"
    override val resultPrintPdfBtn = "CETAK / PDF"
    override val resultBackToInputBtn = "HALAMAN INPUT"
    override val resultFailedOpenPdf = "Gagal membuka PDF"
    override val resultShareSheetTitle = "Pratinjau Pesan Bagikan"
    override val resultShareSheetSubtitle = "Ringkasan simulasi sesuai tabel hasil. Provisi tidak ikut dibagikan."
    override val resultCopyTextBtn = "Salin Teks"
    override val resultHeroInstallment: (String) -> String = { "Angsuran / Bulan ($it)" }
    override val resultHeroMonthCount: (Int, String) -> String = { mo, ins -> "× $mo Bulan  •  $ins" }
    override val resultHeroTdp = "Total DP (TDP)"
    override val resultHeroPureDp: (String) -> String = { "DP Murni ($it)" }
    override val resultTableTitle = "Hasil Simulasi"
    override val resultTablePackage = "Paket"
    override val resultTableUnit = "Unit"
    override val resultTableOtr = "Harga OTR"
    override val resultTablePureDp = "DP Murni"
    override val resultTableTenor = "Tenor"
    override val resultTableInsuranceType = "Jenis Asuransi"
    override val resultTableProvision = "Provisi"
    override val resultTableAdmin = "Admin"
    override val resultTableFlatInterest = "Bunga Flat/Tahun"
    override val resultTableInstallment = "Angsuran/Bulan"
    override val resultTableTdp = "TDP"
    override val resultTableInstallmentVal: (String, Int) -> String = { amt, mo -> "$amt x $mo Bulan" }
    override val resultInPhParenthetical = "(Masuk PH)"
    override val resultZeroInPh = "Rp 0 (Masuk PH)"
    override val resultPdfDocTitle: (String) -> String = { "Simulasi Kredit - $it" }

    // Interest Converter
    override val interestTitle = "Konversi Bunga"
    override val interestSubtitle = "Ubah suku bunga Flat ↔ Efektif"
    override val interestCardTitle = "Konversi Bunga Kredit"
    override val interestCardSubtitle = "Metode Newton-Raphson presisi 4 desimal"
    override val interestModeLabel = "Jenis Perhitungan"
    override val interestTimingLabel = "Tipe Angsuran"
    override val interestRateLabel = "Bunga (%)"
    override val interestTenorLabel = "Tenor (Bulan)"
    override val interestCalculateBtn = "HITUNG KONVERSI"
    override val interestSchemeTenorLabel = "Skema & Tenor"
    override val interestSwapBtn = "Balik Arah"
    override val interestCopyResultBtn = "Salin Hasil"
    override val interestCopiedMsg = "Hasil konversi berhasil disalin"
    override val interestEffAnnual = "Effective Rate Tahunan"
    override val interestFlatAnnual = "Flat Rate Tahunan"

    // Insurance Projection
    override val insuranceTitle = "Asuransi Pro"
    override val insuranceSubtitle = "Proyeksi detail wilayah & tenor 8 tahun"
    override val insuranceCardTitle = "Parameter Proyeksi"
    override val insuranceCardSubtitle = "Bandingkan tarif All Risk vs TLO hingga 8 tahun"
    override val insuranceVehicleTypeLabel = "Jenis Kendaraan"
    override val insuranceOtrPlaceholder = "Contoh: 250.000.000"
    override val insuranceTjhLabel = "TJH Pihak ke-3"
    override val insuranceTjhPlaceholder = "Contoh: 10.000.000"
    override val insuranceCalculateBtn = "HITUNG PROYEKSI"
    override val insuranceShareSubject: (Int) -> String = { "Proyeksi Asuransi $it Tahun" }
    override val insuranceShareChooser = "Bagikan Proyeksi Asuransi"
    override val insuranceTotalAllRisk: (Int) -> String = { "Total All Risk ($it Thn)" }
    override val insuranceTotalTlo: (Int) -> String = { "Total TLO ($it Thn)" }
    override val insuranceYearHeading: (Int) -> String = { "Tahun ke-$it" }
    override val insuranceCoverageBadge: (Int) -> String = { "Pertanggungan $it%" }
    override val insuranceMarketValueLabel = "Harga Pasar Unit"
    override val insurancePremiumDiffLabel = "Selisih Premi"

    // PDF Viewer
    override val pdfViewerTitle = "PDF Viewer"
    override val pdfViewerSubtitle = "Buka & baca dokumen PDF"
    override val pdfDefaultDocName = "Dokumen PDF"
    override val pdfPageOf: (Int, Int) -> String = { cur, total -> "Halaman $cur dari $total" }
    override val pdfShareDesc = "Bagikan PDF"
    override val pdfCloseDesc = "Tutup PDF"
    override val pdfPickFabLabel = "Pilih PDF"
    override val pdfEmptyTitle = "PDF Viewer Sederhana"
    override val pdfEmptyDesc = "Ketuk tombol Pilih PDF yang mengambang di bawah untuk membuka file PDF dari perangkat Anda."
    override val pdfPickAnotherBtn = "Pilih File PDF Lain"
    override val pdfOpenError = "Tidak dapat membuka file PDF."
    override val pdfNoPagesError = "Dokumen PDF tidak memiliki halaman."
    override val pdfRenderError = "Gagal menampilkan halaman PDF."
    override val pdfPageImageDesc: (Int) -> String = { "Halaman PDF $it" }
    override val pdfPrevPageDesc = "Halaman sebelumnya"
    override val pdfNextPageDesc = "Halaman berikutnya"
    override val pdfResetZoomDesc = "Reset zoom"
    override val pdfPrintOrSaveDesc = "Cetak atau simpan PDF"

    // Scanner
    override val scannerTitle = "Scanner"
    override val scannerSubtitleEmpty = "Scan & simpan dokumen ke PDF"
    override val scannerSubtitleReady: (Int) -> String = { "$it halaman siap disimpan" }
    override val scannerPhotoAdded: (Int) -> String = { "Foto ditambahkan ($it halaman)" }
    override val scannerCameraReadError = "Gagal membaca foto dari kamera"
    override val scannerCameraUnavailable = "Kamera tidak tersedia"
    override val scannerCameraPermissionMsg = "Izin kamera diperlukan untuk memotret dokumen"
    override val scannerPagesAdded: (Int) -> String = { "$it halaman ditambahkan" }
    override val scannerLoadImagesError = "Gagal memuat gambar yang dipilih"
    override val scannerSavedToDevice = "PDF berhasil disimpan ke perangkat"
    override val scannerSaveCopyError = "Gagal menyimpan salinan PDF"
    override val scannerScannedAdded: (Int) -> String = { "$it halaman hasil scan ditambahkan" }
    override val scannerReadScanError = "Gagal membaca hasil pindai."
    override val scannerProcessScanError = "Pemindai gagal memproses hasil. Coba Kamera Biasa atau perbarui Google Play Services."
    override val scannerAutoScanFailed = "Pemindai otomatis tidak dapat menyelesaikan hasil."
    override val scannerStandardCameraBtn = "Kamera Biasa"
    override val scannerAutoScanBtn = "Scan Otomatis"
    override val scannerPickFileBtn = "Pilih File"
    override val scannerSavedMsg: (String) -> String = { "Tersimpan: $it.pdf" }
    override val scannerSaveError = "Gagal menyimpan PDF"
    override val scannerShareError = "Gagal membagikan PDF"
    override val scannerSavedDocsTitle = "Dokumen Tersimpan"
    override val scannerFileCount: (Int) -> String = { "$it file" }
    override val scannerCloseMenuDesc = "Tutup menu scan"
    override val scannerAddDocDesc = "Tambah dokumen"
    override val scannerProcessingDoc = "Memproses dokumen..."
    override val scannerRenameDraftTitle = "Ganti Nama Dokumen"
    override val scannerRenameSavedTitle = "Ganti Nama File PDF"
    override val scannerRenamedMsg = "Nama file diperbarui"
    override val scannerRenameError = "Gagal mengganti nama"
    override val scannerDeleteTitle = "Hapus Dokumen?"
    override val scannerDeleteMsg: (String) -> String = { "File \"$it.pdf\" akan dihapus permanen dari aplikasi." }
    override val scannerClearDraftTitle = "Kosongkan Draft?"
    override val scannerClearDraftMsg = "Semua halaman yang belum disimpan akan dihapus."
    override val scannerClearDraftConfirm = "Kosongkan"
    override val scannerEmptyTitle = "Scanner Dokumen"
    override val scannerEmptyDesc = "Ketuk tombol + di kanan bawah untuk mengambil foto dari Kamera atau Pilih File (bisa lebih dari satu halaman), edit, lalu simpan atau bagikan sebagai PDF."
    override val scannerDraftTitle: (Int) -> String = { "Draft PDF ($it halaman)" }
    override val scannerRenameDocDesc = "Ganti nama dokumen"
    override val scannerClearDraftDesc = "Kosongkan draft"
    override val scannerSavePdfBtn = "Simpan PDF"
    override val scannerPageDesc: (Int) -> String = { "Halaman scan $it" }
    override val scannerDeletePageDesc: (Int) -> String = { "Hapus halaman $it" }
    override val scannerMoveLeftDesc = "Geser kiri"
    override val scannerMoveRightDesc = "Geser kanan"
    override val scannerMenuMoreDesc = "Menu lainnya"
    override val scannerMenuRename = "Ganti Nama"
    override val scannerMenuSaveToDevice = "Simpan ke Perangkat"
    override val scannerFileNameLabel = "Nama file PDF"

    // Scan Page Editor
    override val editorCancelDesc = "Batal edit"
    override val editorTitle: (Int) -> String = { "Edit Halaman $it" }
    override val editorTabFilter = "Filter & Warna"
    override val editorTabCrop = "Potong"
    override val editorPreviewDesc: (Int) -> String = { "Pratinjau halaman $it" }
    override val editorRotateLeftDesc = "Putar kiri 90 derajat"
    override val editorRotateRightDesc = "Putar kanan 90 derajat"
    override val editorBrightnessLabel = "Kecerahan"
    override val editorContrastLabel = "Kontras"
    override val editorCropHint = "Seret sudut kotak putih di atas untuk memotong pinggiran dokumen."
    override val editorFullCropBtn = "Penuh"
}
