package com.example.domain

import com.example.model.CalculationDetails
import com.example.model.CreditSimulationInput
import com.example.model.CreditSimulationResult
import com.example.model.JenisAsuransi
import com.example.model.KategoriKendaraan
import com.example.model.MetodePerhitungan
import com.example.model.Wilayah
import com.example.model.YearlyInsuranceDetail
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToLong

object CreditCalculator {

    private val indonesiaLocale = Locale.forLanguageTag("id-ID")
    private val groupingSymbols = DecimalFormatSymbols(indonesiaLocale).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    private data class RateTier(val maxOtr: Double, val rate: Double)

    private val pcAllRiskRates: Map<Int, List<RateTier>> = mapOf(
        1 to listOf(
            RateTier(125_000_000.0, 0.0382),
            RateTier(200_000_000.0, 0.0267),
            RateTier(400_000_000.0, 0.0218),
            RateTier(800_000_000.0, 0.0120),
            RateTier(Double.POSITIVE_INFINITY, 0.0105)
        ),
        2 to listOf(
            RateTier(125_000_000.0, 0.0326),
            RateTier(200_000_000.0, 0.0247),
            RateTier(400_000_000.0, 0.0208),
            RateTier(800_000_000.0, 0.0120),
            RateTier(Double.POSITIVE_INFINITY, 0.0105)
        ),
        3 to listOf(
            RateTier(125_000_000.0, 0.0253),
            RateTier(200_000_000.0, 0.0269),
            RateTier(400_000_000.0, 0.0179),
            RateTier(800_000_000.0, 0.0114),
            RateTier(Double.POSITIVE_INFINITY, 0.0105)
        )
    )

    private val pcTloRates: Map<Int, List<RateTier>> = mapOf(
        1 to listOf(
            RateTier(125_000_000.0, 0.0047),
            RateTier(200_000_000.0, 0.0063),
            RateTier(400_000_000.0, 0.0041),
            RateTier(800_000_000.0, 0.0025),
            RateTier(Double.POSITIVE_INFINITY, 0.0020)
        ),
        2 to listOf(
            RateTier(125_000_000.0, 0.0065),
            RateTier(200_000_000.0, 0.0044),
            RateTier(400_000_000.0, 0.0038),
            RateTier(800_000_000.0, 0.0025),
            RateTier(Double.POSITIVE_INFINITY, 0.0020)
        ),
        3 to listOf(
            RateTier(125_000_000.0, 0.0051),
            RateTier(200_000_000.0, 0.0044),
            RateTier(400_000_000.0, 0.0029),
            RateTier(800_000_000.0, 0.0023),
            RateTier(Double.POSITIVE_INFINITY, 0.0020)
        )
    )

    private val lcvAllRisk = listOf(0.0, 0.0242, 0.0239, 0.0223)
    private val lcvTlo = listOf(0.0, 0.0088, 0.0168, 0.0081)
    private val busAllRisk = listOf(0.0, 0.0104, 0.0104, 0.0088)
    private val busTlo = listOf(0.0, 0.0023, 0.0023, 0.0018)

    private val depreciationSchedule = listOf(1.0, 0.95, 0.90, 0.85, 0.80, 0.75, 0.70, 0.65)

    fun getInsuranceRate(
        category: KategoriKendaraan,
        type: JenisAsuransi,
        otr: Double,
        region: Wilayah
    ): Double {
        val reg = region.code
        val resolvedType = if (type == JenisAsuransi.KOMBINASI) JenisAsuransi.ALL_RISK else type
        return when (category) {
            KategoriKendaraan.PC -> {
                val map = if (resolvedType == JenisAsuransi.ALL_RISK) pcAllRiskRates else pcTloRates
                val tiers = map[reg] ?: map.getValue(2)
                tiers.firstOrNull { otr <= it.maxOtr }?.rate ?: tiers.last().rate
            }
            KategoriKendaraan.LCV -> {
                if (resolvedType == JenisAsuransi.ALL_RISK) lcvAllRisk[reg] else lcvTlo[reg]
            }
            KategoriKendaraan.BUS -> {
                if (resolvedType == JenisAsuransi.ALL_RISK) busAllRisk[reg] else busTlo[reg]
            }
        }
    }

    fun parseRupiah(raw: String): Double {
        val cleaned = raw.trim().replace(".", "").replace(",", ".")
        return cleaned.toDoubleOrNull() ?: 0.0
    }

    fun parseDecimal(raw: String): Double {
        val cleaned = raw.trim().replace(",", ".")
        return cleaned.toDoubleOrNull() ?: 0.0
    }

    fun formatRupiahInput(raw: String): String {
        val digitsOnly = raw.filter { it.isDigit() }
        if (digitsOnly.isEmpty()) return ""
        val trimmed = digitsOnly.trimStart('0').ifEmpty { "0" }
        val value = trimmed.toLongOrNull() ?: return digitsOnly
        return formatNumber(value)
    }

    fun formatNumber(value: Long): String {
        val df = DecimalFormat("#,##0", groupingSymbols)
        return df.format(value)
    }

    fun formatRupiah(value: Double): String {
        return "Rp ${formatNumber(value.roundToLong())}"
    }

    fun formatRupiah(value: Long): String {
        return "Rp ${formatNumber(value)}"
    }

    fun formatPercent(value: Double): String {
        return String.format(Locale.US, "%.2f%%", value)
    }

    fun formatDecimalTwo(value: Double): String {
        return String.format(Locale.US, "%.2f", value)
    }

    /** Matches JS `roundUpToNearestThousand(value)` which rounds up to nearest 100. */
    fun roundInstallment(value: Double): Long {
        return (ceil(value / 100.0) * 100.0).roundToLong()
    }

    /** Matches JS `roundTdpUp(value)`. */
    fun roundTdpUp(value: Double): Long {
        val remainder = value % 1000.0
        val base = value - remainder
        return (if (remainder <= 500.0) base + 500.0 else base + 1000.0).roundToLong()
    }

    fun getCalculationDetails(
        otr: Double,
        dpMurni: Double,
        bungaTahunan: Double,
        tenorBulan: Int,
        provisiPersen: Double,
        admin: Double,
        tjhPerTahun: Double,
        asuransiLainPerTahun: Double,
        isADDB: Boolean,
        asuPH: Boolean,
        adminPH: Boolean,
        provPH: Boolean,
        totalPremiAsuransi: Double,
        premiTahunPertama: Double,
        isFullAsuPH: Boolean
    ): CalculationDetails {
        val pokokAwal = otr - dpMurni
        var biayaMasukPH = 0.0
        val tahun = tenorBulan / 12.0

        if (isFullAsuPH) {
            biayaMasukPH += totalPremiAsuransi + (tjhPerTahun * tahun) + (asuransiLainPerTahun * tahun)
        } else if (asuPH) {
            biayaMasukPH += (totalPremiAsuransi - premiTahunPertama) +
                (tjhPerTahun * (tahun - 1.0)) +
                (asuransiLainPerTahun * (tahun - 1.0))
        }

        if (adminPH) biayaMasukPH += admin
        val nominalProvisi = pokokAwal * provisiPersen
        if (provPH) biayaMasukPH += nominalProvisi

        val pokokHutang = pokokAwal + biayaMasukPH
        val bungaFlatTotal = pokokHutang * bungaTahunan * tahun
        val angsuranMurni = (pokokHutang + bungaFlatTotal) / tenorBulan

        val biayaAdminUpfront = if (adminPH) 0.0 else admin
        val provisiUpfront = if (provPH) 0.0 else nominalProvisi

        val asuransiUpfront = when {
            isFullAsuPH -> 0.0
            asuPH -> premiTahunPertama + tjhPerTahun + asuransiLainPerTahun
            else -> totalPremiAsuransi + (tjhPerTahun * tahun) + (asuransiLainPerTahun * tahun)
        }

        val angsuranPertama = if (isADDB) 0.0 else angsuranMurni
        val tdpMurni = dpMurni + biayaAdminUpfront + provisiUpfront + asuransiUpfront + angsuranPertama

        return CalculationDetails(
            dpMurni = dpMurni,
            pokokAwal = pokokAwal,
            biayaMasukPH = biayaMasukPH,
            nominalProvisi = nominalProvisi,
            pokokHutang = pokokHutang,
            bungaFlatTotal = bungaFlatTotal,
            angsuranMurni = angsuranMurni,
            tdpMurni = tdpMurni,
            provisiUpfront = provisiUpfront,
            biayaAdminUpfront = biayaAdminUpfront,
            asuransiUpfront = asuransiUpfront,
            premiTahunPertama = premiTahunPertama
        )
    }

    fun calculate(input: CreditSimulationInput): Result<CreditSimulationResult> {
        val otr = parseRupiah(input.otrText)
        if (otr <= 0.0) {
            return Result.failure(IllegalArgumentException("Masukkan Harga OTR yang valid."))
        }

        val tenorBulan = input.tenorBulan
        val tenorTahun = tenorBulan / 12
        val bungaPersenInput = parseDecimal(input.bungaText)
        val provisiPersenInput = parseDecimal(input.provisiText)
        val bungaTahunan = bungaPersenInput / 100.0
        val provisiPersen = provisiPersenInput / 100.0
        val admin = parseRupiah(input.adminText)
        val tjhPerTahun = input.tjhOption.nominal.toDouble()
        val asuransiLainPerTahun = parseRupiah(input.asuransiLainText)
        val effectiveAdminPH = input.isAdminPhEnabled && input.adminMasukPH
        val effectiveADDB = input.isAddbEnabled && input.pakaiADDB
        val isFullAsuPH = input.isFullAsuPH

        // Validasi target untuk metode TDP / Angsuran
        if (input.metode == MetodePerhitungan.TDP && parseRupiah(input.tdpTargetText) <= 0.0) {
            return Result.failure(IllegalArgumentException("Masukkan target TDP yang valid."))
        }
        if (input.metode == MetodePerhitungan.ANGSURAN && parseRupiah(input.angsuranTargetText) <= 0.0) {
            return Result.failure(IllegalArgumentException("Masukkan target Angsuran yang valid."))
        }

        // Hitung Premi Asuransi per Tahun
        val rincianAsuransi = mutableListOf<YearlyInsuranceDetail>()
        var premiTahunPertama = 0.0
        var totalPremiAsuransi = 0.0

        for (i in 0 until tenorTahun) {
            val tipeTahun = when {
                input.jenisAsuransi == JenisAsuransi.KOMBINASI && i == 0 -> JenisAsuransi.ALL_RISK
                input.jenisAsuransi == JenisAsuransi.KOMBINASI -> JenisAsuransi.TLO
                else -> input.jenisAsuransi
            }
            val rate = getInsuranceRate(input.kategori, tipeTahun, otr, input.wilayah)
            val dep = depreciationSchedule.getOrElse(i) { 0.70 }
            val premi = otr * rate * dep
            if (i == 0) premiTahunPertama = premi
            totalPremiAsuransi += premi
            rincianAsuransi.add(
                YearlyInsuranceDetail(
                    tahunKe = i + 1,
                    tipe = tipeTahun,
                    rate = rate,
                    depresiasiFactor = dep,
                    premi = premi
                )
            )
        }

        // Tentukan DP Murni final
        val dpFinal: Double = when (input.metode) {
            MetodePerhitungan.PERSEN -> {
                val dpPersen = parseDecimal(input.dpPersenText).coerceIn(0.0, 100.0)
                otr * (dpPersen / 100.0)
            }
            MetodePerhitungan.TDP -> {
                val target = parseRupiah(input.tdpTargetText)
                var low = 0.0
                var high = otr
                repeat(100) {
                    val mid = (low + high) / 2.0
                    val res = getCalculationDetails(
                        otr, mid, bungaTahunan, tenorBulan, provisiPersen, admin,
                        tjhPerTahun, asuransiLainPerTahun, effectiveADDB,
                        input.asuransiMasukPH, effectiveAdminPH, input.provisiMasukPH,
                        totalPremiAsuransi, premiTahunPertama, isFullAsuPH
                    )
                    if (res.tdpMurni < target) low = mid else high = mid
                }
                high
            }
            MetodePerhitungan.ANGSURAN -> {
                val target = parseRupiah(input.angsuranTargetText)
                var low = 0.0
                var high = otr
                repeat(100) {
                    val mid = (low + high) / 2.0
                    val res = getCalculationDetails(
                        otr, mid, bungaTahunan, tenorBulan, provisiPersen, admin,
                        tjhPerTahun, asuransiLainPerTahun, effectiveADDB,
                        input.asuransiMasukPH, effectiveAdminPH, input.provisiMasukPH,
                        totalPremiAsuransi, premiTahunPertama, isFullAsuPH
                    )
                    if (res.angsuranMurni > target) low = mid else high = mid
                }
                high
            }
        }

        val effectiveInput = input.copy(
            adminMasukPH = effectiveAdminPH,
            pakaiADDB = effectiveADDB
        )

        val details = getCalculationDetails(
            otr, dpFinal, bungaTahunan, tenorBulan, provisiPersen, admin,
            tjhPerTahun, asuransiLainPerTahun, effectiveADDB,
            input.asuransiMasukPH, effectiveAdminPH, input.provisiMasukPH,
            totalPremiAsuransi, premiTahunPertama, isFullAsuPH
        )

        val angsuranBulat = roundInstallment(details.angsuranMurni)
        val tdpBulat = roundTdpUp(details.tdpMurni)
        val dpPersenAktual = if (otr > 0.0) (details.dpMurni / otr) * 100.0 else 0.0
        val tenorDisplayBulan = if (effectiveADDB) tenorBulan else tenorBulan - 1

        val asuransiLabelTabel = when {
            tjhPerTahun > 0.0 && asuransiLainPerTahun > 0.0 -> "Premi Asu, TJH & Lain"
            tjhPerTahun > 0.0 -> "Premi Asu & TJH"
            asuransiLainPerTahun > 0.0 -> "Premi Asu & Lain"
            else -> "Premi Asuransi"
        }

        val asuransiTampilNominal = when {
            isFullAsuPH -> 0.0
            input.asuransiMasukPH -> details.premiTahunPertama + tjhPerTahun + asuransiLainPerTahun
            else -> totalPremiAsuransi + (tjhPerTahun * tenorTahun) + (asuransiLainPerTahun * tenorTahun)
        }

        val asuransiStatusRingkas = when {
            isFullAsuPH -> "Masuk PH (Full $tenorTahun Thn)"
            input.asuransiMasukPH && tenorTahun > 1 -> "Thn 1 di Depan, Thn 2-$tenorTahun Masuk PH"
            input.asuransiMasukPH -> "Bayar di Depan ($tenorTahun Thn)"
            else -> "Bayar di Depan (Full $tenorTahun Thn)"
        }

        val (keteranganLengkap, keteranganSingkat) = buildInsuranceDescriptions(
            jenis = input.jenisAsuransi,
            tenorTahun = tenorTahun
        )

        val draftResult = CreditSimulationResult(
            input = effectiveInput,
            otr = otr,
            tenorBulan = tenorBulan,
            tenorTahun = tenorTahun,
            tenorDisplayBulan = tenorDisplayBulan,
            bungaTahunanPersen = bungaPersenInput,
            provisiPersen = provisiPersenInput,
            admin = admin,
            tjhPerTahun = tjhPerTahun,
            asuransiLainPerTahun = asuransiLainPerTahun,
            isFullAsuPH = isFullAsuPH,
            details = details,
            angsuranBulat = angsuranBulat,
            tdpBulat = tdpBulat,
            dpPersenAktual = dpPersenAktual,
            totalPremiAsuransi = totalPremiAsuransi,
            rincianAsuransi = rincianAsuransi,
            asuransiLabelTabel = asuransiLabelTabel,
            asuransiTampilNominal = asuransiTampilNominal,
            asuransiStatusRingkas = asuransiStatusRingkas,
            keteranganJenisAsuransi = keteranganLengkap,
            keteranganJenisAsuransiSingkat = keteranganSingkat,
            shareText = ""
        )

        return Result.success(draftResult.copy(shareText = buildDetailedShareText(draftResult)))
    }

    private fun buildInsuranceDescriptions(
        jenis: JenisAsuransi,
        tenorTahun: Int
    ): Pair<String, String> {
        return when (jenis) {
            JenisAsuransi.ALL_RISK ->
                "All Risk / Comprehensive ($tenorTahun Thn)" to "ALL RISK ($tenorTahun Thn)"
            JenisAsuransi.TLO ->
                "TLO / Total Loss Only ($tenorTahun Thn)" to "TLO ($tenorTahun Thn)"
            JenisAsuransi.KOMBINASI -> {
                val sisaTlo = (tenorTahun - 1).coerceAtLeast(0)
                if (sisaTlo > 0) {
                    "Kombinasi (1 Thn All Risk + $sisaTlo Thn TLO)" to "KOMBINASI: 1 Thn AR + $sisaTlo Thn TLO"
                } else {
                    "Kombinasi (1 Thn All Risk)" to "ALL RISK (1 Thn)"
                }
            }
        }
    }

    /**
     * Builds detailed WhatsApp/plain-text share message.
     * Deliberately excludes Provisi (matches original business rule in shareHasil()).
     */
    fun buildDetailedShareText(result: CreditSimulationResult): String = buildString {
        appendLine("*HASIL SIMULASI KREDIT*")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("*Paket* : ${result.input.paket.label}")
        appendLine("*Unit* : ${result.unitDisplay}")
        appendLine("*Harga OTR* : ${formatRupiah(result.otr)}")
        appendLine("*Tenor* : ${result.tenorTahun}th")
        appendLine("*Skema* : ${result.skemaPembayaranLabel}")
        appendLine()
        appendLine("*RINGKASAN ASURANSI*")
        appendLine("• *Jenis* : ${result.keteranganJenisAsuransi}")
        appendLine("• *Skema Asuransi* : ${result.asuransiStatusRingkas}")
        if (result.tjhPerTahun > 0.0) {
            appendLine("• *TJH* : ${formatRupiah(result.tjhPerTahun)} / tahun")
        }
        if (result.asuransiLainPerTahun > 0.0) {
            appendLine("• *Asuransi Lain* : ${formatRupiah(result.asuransiLainPerTahun)} / tahun")
        }
        if (result.input.jenisAsuransi == JenisAsuransi.KOMBINASI && result.rincianAsuransi.isNotEmpty()) {
            appendLine("• *Rincian Perlindungan* :")
            result.rincianAsuransi.forEach { item ->
                val labelTipe = if (item.tipe == JenisAsuransi.ALL_RISK) "All Risk" else "TLO"
                appendLine("  - Thn ${item.tahunKe}: $labelTipe (${formatRupiah(item.premi)})")
            }
        }
        appendLine()
        appendLine("*RINCIAN PEMBIAYAAN*")
        appendLine("*DP Murni* : ${formatPercent(result.dpPersenAktual)} | ${formatRupiah(result.details.dpMurni)}")
        val asuransiText = if (result.isFullAsuPH) {
            "Rp 0 (Masuk Pokok Hutang)"
        } else {
            val note = if (result.input.asuransiMasukPH && result.tenorTahun > 1) {
                " (Thn 1 di depan, sisa masuk PH)"
            } else {
                ""
            }
            "${formatRupiah(result.asuransiTampilNominal)}$note"
        }
        appendLine("*${result.asuransiLabelTabel}* : $asuransiText")
        val adminText = if (result.input.adminMasukPH) {
            "Rp 0 (Masuk Pokok Hutang)"
        } else {
            formatRupiah(result.admin)
        }
        appendLine("*Biaya Admin* : $adminText")
        appendLine("*Bunga Flat/Tahun* : ${formatPercent(result.bungaTahunanPersen)}")
        appendLine()
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("*ANGSURAN / BULAN* : *${formatRupiah(result.angsuranBulat)} x ${result.tenorDisplayBulan} Bulan*")
        appendLine("*TOTAL DP (TDP)* : *${formatRupiah(result.tdpBulat)}*")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        val catatanPembayaran = if (result.input.pakaiADDB) {
            "Catatan: Skema ADDB (angsuran ke-1 dibayar di akhir bulan pertama)."
        } else {
            "Catatan: Skema ADDM (sudah termasuk angsuran ke-1 di dalam TDP)."
        }
        appendLine(catatanPembayaran)
        append("Perhitungan bersifat estimasi dan dapat berubah sesuai ketentuan berlaku.")
    }
}
