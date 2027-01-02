package com.example.domain

import com.example.model.CalculationDetails
import com.example.model.CreditSimulationInput
import com.example.model.CreditSimulationResult
import com.example.model.JenisAsuransi
import com.example.model.KategoriKendaraan
import com.example.model.MAX_INSURANCE_RIDERS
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

    val depreciationSchedule = listOf(1.0, 0.95, 0.90, 0.85, 0.80, 0.75, 0.70, 0.65)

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

    private val rupiahFormatter = object : ThreadLocal<DecimalFormat>() {
        override fun initialValue(): DecimalFormat = DecimalFormat("#,##0", groupingSymbols)
    }

    private val rupiahDecimalFormatter = object : ThreadLocal<DecimalFormat>() {
        override fun initialValue(): DecimalFormat = DecimalFormat("#,##0.00", groupingSymbols)
    }

    fun formatRupiahInput(raw: String): String {
        val digitsOnly = raw.filter { it.isDigit() }
        if (digitsOnly.isEmpty()) return ""
        val trimmed = digitsOnly.trimStart('0').ifEmpty { "0" }
        val value = trimmed.toLongOrNull() ?: return digitsOnly
        return formatNumber(value)
    }

    fun formatNumber(value: Long): String {
        val df = rupiahFormatter.get() ?: DecimalFormat("#,##0", groupingSymbols)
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

    fun formatInsuranceRatePercent(value: Double): String {
        val scaledThousandths = (value * 1000.0).roundToLong()
        return if (scaledThousandths % 10L != 0L) {
            String.format(Locale.US, "%.3f%%", value)
        } else {
            String.format(Locale.US, "%.2f%%", value)
        }
    }

    fun formatDecimalTwo(value: Double): String {
        val df = rupiahDecimalFormatter.get() ?: DecimalFormat("#,##0.00", groupingSymbols)
        return df.format(value)
    }

    /** Rounds installment up to the nearest Rp 1.000 (standard Indonesian auto-leasing rounding). */
    fun roundInstallment(value: Double): Long {
        if (value <= 0.0) return 0L
        return (ceil(value / 1000.0) * 1000.0).roundToLong()
    }

    /** Rounds TDP up to the nearest Rp 500 / Rp 1.000, leaving exact multiples of Rp 1.000 unchanged. */
    fun roundTdpUp(value: Double): Long {
        if (value <= 0.0) return 0L
        val remainder = value % 1000.0
        val base = value - remainder
        return when {
            remainder <= 1e-6 -> base.roundToLong()
            remainder >= 999.999999 -> (base + 1000.0).roundToLong()
            remainder <= 500.0 -> (base + 500.0).roundToLong()
            else -> (base + 1000.0).roundToLong()
        }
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

        val isSmartcash = input.isSmartcash
        val tenorBulan = if (isSmartcash) 12 else input.tenorBulan
        if (tenorBulan <= 0) {
            return Result.failure(IllegalArgumentException("Tenor kredit harus lebih dari 0 bulan."))
        }
        val tenorTahun = (tenorBulan / 12).coerceAtLeast(1)
        val effectiveJenisAsuransi = input.effectiveJenisAsuransi
        val bungaPersenInput = if (isSmartcash) 0.0 else parseDecimal(input.bungaForYear(tenorTahun))
        val provisiPersenInput = parseDecimal(input.provisiForYear(tenorTahun))
        if (!bungaPersenInput.isFinite() || bungaPersenInput < 0.0) {
            return Result.failure(IllegalArgumentException("Bunga tidak boleh negatif."))
        }
        if (!provisiPersenInput.isFinite() || provisiPersenInput < 0.0) {
            return Result.failure(IllegalArgumentException("Provisi tidak boleh negatif."))
        }
        val bungaTahunan = bungaPersenInput / 100.0
        val provisiPersen = provisiPersenInput / 100.0
        val admin = parseRupiah(input.adminText)
        val selectedTjh = input.tjhOption != com.example.model.TjhOption.NONE
        val tjhPerTahun = if (isSmartcash) 0.0 else input.tjhOption.nominal.toDouble()
        val asuransiLainPerTahun = parseRupiah(input.asuransiLainText)
        if (!admin.isFinite() || admin < 0.0) {
            return Result.failure(IllegalArgumentException("Biaya admin tidak boleh negatif."))
        }
        if (!asuransiLainPerTahun.isFinite() || asuransiLainPerTahun < 0.0) {
            return Result.failure(IllegalArgumentException("Biaya asuransi lain tidak boleh negatif."))
        }
        val effectiveAdminPH = input.isAdminPhEnabled && input.adminMasukPH
        val effectiveAsuPH = input.isAsuPhEnabled && input.asuransiMasukPH
        val effectiveADDB = if (isSmartcash) false else input.isAddbEnabled && input.pakaiADDB
        val isFullAsuPH = input.isFullAsuPH

        // Validasi target untuk metode TDP / Angsuran
        if (input.metode == MetodePerhitungan.TDP && parseRupiah(input.tdpTargetText) <= 0.0) {
            return Result.failure(IllegalArgumentException("Masukkan target TDP yang valid."))
        }
        if (input.metode == MetodePerhitungan.ANGSURAN && parseRupiah(input.angsuranTargetText) <= 0.0) {
            return Result.failure(IllegalArgumentException("Masukkan target Angsuran yang valid."))
        }

        val activeRiders = input.selectedRiders
            .sortedBy { it.ordinal }
            .take(MAX_INSURANCE_RIDERS)

        // Hitung Premi Asuransi per Tahun (+ perluasan SEOJK yang dipilih)
        val rincianAsuransi = mutableListOf<YearlyInsuranceDetail>()
        var premiTahunPertama = 0.0
        var totalPremiAsuransi = 0.0

        for (i in 0 until tenorTahun) {
            val tipeTahun = when {
                effectiveJenisAsuransi == JenisAsuransi.KOMBINASI && i == 0 -> JenisAsuransi.ALL_RISK
                effectiveJenisAsuransi == JenisAsuransi.KOMBINASI -> JenisAsuransi.TLO
                else -> effectiveJenisAsuransi
            }
            val isAllRiskYear = tipeTahun == JenisAsuransi.ALL_RISK
            val rate = if (isSmartcash) 0.0 else getInsuranceRate(input.kategori, tipeTahun, otr, input.wilayah)
            val dep = depreciationSchedule.getOrElse(i) { depreciationSchedule.last() }
            val currentVal = otr * dep
            val basePremi = if (isSmartcash) 0.0 else currentVal * rate
            val riderRate = activeRiders.sumOf {
                if (isAllRiskYear) it.rateAllRisk(input.wilayah) else it.rateTlo(input.wilayah)
            }
            val riderPremi = activeRiders.sumOf {
                it.annualCost(currentVal, input.wilayah, isAllRisk = isAllRiskYear)
            }
            val premi = basePremi + riderPremi
            if (i == 0) premiTahunPertama = premi
            totalPremiAsuransi += premi
            rincianAsuransi.add(
                YearlyInsuranceDetail(
                    tahunKe = i + 1,
                    tipe = tipeTahun,
                    rate = rate,
                    depresiasiFactor = dep,
                    premi = premi,
                    riderRate = riderRate,
                    riderPremi = riderPremi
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
                val atDp0 = getCalculationDetails(
                    otr, 0.0, bungaTahunan, tenorBulan, provisiPersen, admin,
                    tjhPerTahun, asuransiLainPerTahun, effectiveADDB,
                    effectiveAsuPH, effectiveAdminPH, input.provisiMasukPH,
                    totalPremiAsuransi, premiTahunPertama, isFullAsuPH
                )
                val atDpFull = getCalculationDetails(
                    otr, otr, bungaTahunan, tenorBulan, provisiPersen, admin,
                    tjhPerTahun, asuransiLainPerTahun, effectiveADDB,
                    effectiveAsuPH, effectiveAdminPH, input.provisiMasukPH,
                    totalPremiAsuransi, premiTahunPertama, isFullAsuPH
                )
                val minTdp = minOf(atDp0.tdpMurni, atDpFull.tdpMurni)
                val maxTdp = maxOf(atDp0.tdpMurni, atDpFull.tdpMurni)
                if (target + 1.0 < minTdp) {
                    return Result.failure(
                        IllegalArgumentException(
                            "Target TDP terlalu kecil. Minimal sekitar ${formatRupiah(roundTdpUp(minTdp))}."
                        )
                    )
                }
                if (target - 1.0 > maxTdp) {
                    return Result.failure(
                        IllegalArgumentException(
                            "Target TDP terlalu besar. Maksimal sekitar ${formatRupiah(maxTdp)}."
                        )
                    )
                }
                var low = 0.0
                var high = otr
                repeat(100) {
                    val mid = (low + high) / 2.0
                    val res = getCalculationDetails(
                        otr, mid, bungaTahunan, tenorBulan, provisiPersen, admin,
                        tjhPerTahun, asuransiLainPerTahun, effectiveADDB,
                        effectiveAsuPH, effectiveAdminPH, input.provisiMasukPH,
                        totalPremiAsuransi, premiTahunPertama, isFullAsuPH
                    )
                    if (res.tdpMurni < target) low = mid else high = mid
                }
                high
            }
            MetodePerhitungan.ANGSURAN -> {
                val target = parseRupiah(input.angsuranTargetText)
                val atDp0 = getCalculationDetails(
                    otr, 0.0, bungaTahunan, tenorBulan, provisiPersen, admin,
                    tjhPerTahun, asuransiLainPerTahun, effectiveADDB,
                    effectiveAsuPH, effectiveAdminPH, input.provisiMasukPH,
                    totalPremiAsuransi, premiTahunPertama, isFullAsuPH
                )
                val atDpFull = getCalculationDetails(
                    otr, otr, bungaTahunan, tenorBulan, provisiPersen, admin,
                    tjhPerTahun, asuransiLainPerTahun, effectiveADDB,
                    effectiveAsuPH, effectiveAdminPH, input.provisiMasukPH,
                    totalPremiAsuransi, premiTahunPertama, isFullAsuPH
                )
                val minAng = minOf(atDp0.angsuranMurni, atDpFull.angsuranMurni)
                val maxAng = maxOf(atDp0.angsuranMurni, atDpFull.angsuranMurni)
                if (target - 1.0 > maxAng) {
                    return Result.failure(
                        IllegalArgumentException(
                            "Target Angsuran terlalu besar. Maksimal sekitar ${formatRupiah(roundInstallment(maxAng))}."
                        )
                    )
                }
                if (target + 1.0 < minAng) {
                    return Result.failure(
                        IllegalArgumentException(
                            "Target Angsuran terlalu kecil. Minimal sekitar ${formatRupiah(roundInstallment(minAng))}."
                        )
                    )
                }
                var low = 0.0
                var high = otr
                repeat(100) {
                    val mid = (low + high) / 2.0
                    val res = getCalculationDetails(
                        otr, mid, bungaTahunan, tenorBulan, provisiPersen, admin,
                        tjhPerTahun, asuransiLainPerTahun, effectiveADDB,
                        effectiveAsuPH, effectiveAdminPH, input.provisiMasukPH,
                        totalPremiAsuransi, premiTahunPertama, isFullAsuPH
                    )
                    if (res.angsuranMurni > target) low = mid else high = mid
                }
                high
            }
        }

        val effectiveInput = input.copy(
            tenorBulan = tenorBulan,
            jenisAsuransi = effectiveJenisAsuransi,
            selectedRiders = activeRiders.toSet(),
            adminMasukPH = effectiveAdminPH,
            asuransiMasukPH = effectiveAsuPH,
            pakaiADDB = effectiveADDB
        )

        val details = getCalculationDetails(
            otr, dpFinal, bungaTahunan, tenorBulan, provisiPersen, admin,
            tjhPerTahun, asuransiLainPerTahun, effectiveADDB,
            effectiveAsuPH, effectiveAdminPH, input.provisiMasukPH,
            totalPremiAsuransi, premiTahunPertama, isFullAsuPH
        )

        val angsuranBulat = roundInstallment(details.angsuranMurni)
        val tdpBulat = roundTdpUp(details.tdpMurni)
        val dpPersenAktual = if (otr > 0.0) (details.dpMurni / otr) * 100.0 else 0.0
        val tenorDisplayBulan = if (effectiveADDB) tenorBulan else tenorBulan - 1
        val hasExtraInsurance = asuransiLainPerTahun > 0.0 || activeRiders.isNotEmpty()

        val asuransiLabelTabel = when {
            selectedTjh && hasExtraInsurance -> "Premi Asu, TJH & Lain"
            selectedTjh -> "Premi Asu & TJH"
            hasExtraInsurance -> "Premi Asu & Lain"
            else -> "Premi Asuransi"
        }

        val asuransiTampilNominal = when {
            isFullAsuPH -> 0.0
            effectiveAsuPH -> details.premiTahunPertama + tjhPerTahun + asuransiLainPerTahun
            else -> totalPremiAsuransi + (tjhPerTahun * tenorTahun) + (asuransiLainPerTahun * tenorTahun)
        }

        val asuransiStatusRingkas = when {
            isSmartcash -> "Gratis Asuransi & TJH (1 Thn)"
            isFullAsuPH -> "Masuk PH (Full $tenorTahun Thn)"
            effectiveAsuPH && tenorTahun > 1 -> "Thn 1 di Depan, Thn 2-$tenorTahun Masuk PH"
            effectiveAsuPH -> "Bayar di Depan ($tenorTahun Thn)"
            else -> "Bayar di Depan (Full $tenorTahun Thn)"
        }

        val (keteranganLengkap, keteranganSingkat) = buildInsuranceDescriptions(
            jenis = effectiveJenisAsuransi,
            hasTjh = selectedTjh,
            activeRiders = activeRiders,
            asuransiLainPerTahun = asuransiLainPerTahun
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
            selectedRiders = activeRiders,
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

    fun calculateAllTenors(input: CreditSimulationInput): Result<Map<Int, CreditSimulationResult>> {
        val maxYear = if (input.isSmartcash) 1 else input.tenorTahun
        val primaryResult = calculate(
            input.copy(
                tenorBulan = maxYear * 12,
                bungaText = input.effectiveBungaForYear(maxYear),
                provisiText = input.provisiForYear(maxYear)
            )
        ).getOrElse { return Result.failure(it) }

        val results = linkedMapOf<Int, CreditSimulationResult>()
        for (year in 1 until maxYear) {
            val yearInput = input.copy(
                tenorBulan = year * 12,
                bungaText = input.bungaForYear(year),
                provisiText = input.provisiForYear(year)
            )
            calculate(yearInput).onSuccess { res ->
                results[year] = res
            }
        }
        results[maxYear] = primaryResult
        return Result.success(results)
    }

    private fun buildInsuranceDescriptions(
        jenis: JenisAsuransi,
        hasTjh: Boolean,
        activeRiders: List<com.example.model.InsuranceRider>,
        asuransiLainPerTahun: Double
    ): Pair<String, String> {
        val base = when (jenis) {
            JenisAsuransi.ALL_RISK -> "All Risk"
            JenisAsuransi.TLO -> "TLO"
            JenisAsuransi.KOMBINASI -> "Kombinasi"
        }
        val extras = buildList {
            if (hasTjh) add("TJH")
            activeRiders.forEach { add(it.shortLabel) }
            if (asuransiLainPerTahun > 0.0) add("Asuransi Lain")
        }
        val full = if (extras.isEmpty()) base else "$base + ${extras.joinToString(" + ")}"
        return full to full.uppercase(indonesiaLocale)
    }

    /**
     * Builds WhatsApp/plain-text share message matching the original HTML `shareHasil()`.
     * Deliberately excludes Provisi and uses simple All Risk / TLO / Kombinasi label.
     */
    fun buildDetailedShareText(result: CreditSimulationResult): String = buildString {
        appendLine("*HASIL SIMULASI KREDIT*")
        appendLine("-------------------------")
        appendLine("*Paket* : ${result.input.paket.label}")
        appendLine("*Unit* : ${result.unitDisplay}")
        appendLine("*Harga OTR* : ${formatRupiah(result.otr)}")
        appendLine("*DP Murni* : ${formatPercent(result.dpPersenAktual)} ${formatRupiah(result.details.dpMurni)}")
        appendLine("*Tenor* : ${result.tenorTahun} Tahun")
        appendLine("*Jenis Asuransi* : ${result.keteranganJenisAsuransi}")
        val asuransiText = when {
            result.isFreeInsurance && result.asuransiTampilNominal <= 0.0 -> "Gratis (Rp 0)"
            result.isFreeInsurance -> "Gratis (+ Tambahan ${formatRupiah(result.asuransiTampilNominal)})"
            result.isFullAsuPH -> "Rp 0 (Masuk PH)"
            else -> formatRupiah(result.asuransiTampilNominal)
        }
        appendLine("*${result.asuransiLabelTabel}* : $asuransiText")
        val adminText = if (result.input.adminMasukPH) {
            "Rp 0 (Masuk PH)"
        } else {
            formatRupiah(result.admin)
        }
        appendLine("*Admin* : $adminText")
        appendLine("*Bunga Flat/Tahun* : ${formatPercent(result.bungaTahunanPersen)}")
        appendLine("*Angsuran/Bulan* : ${formatRupiah(result.angsuranBulat)} x ${result.tenorDisplayBulan} Bulan")
        append("*TDP* : ${formatRupiah(result.tdpBulat)}")
    }
}
