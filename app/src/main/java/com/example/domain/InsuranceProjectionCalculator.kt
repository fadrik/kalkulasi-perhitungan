package com.example.domain

import androidx.compose.runtime.Immutable
import com.example.model.InsuranceRider
import com.example.model.JenisAsuransi
import com.example.model.KategoriKendaraan
import com.example.model.MAX_INSURANCE_RIDERS
import com.example.model.TjhOption
import com.example.model.Wilayah

@Immutable
data class InsuranceProjectionInput(
    val kategori: KategoriKendaraan = KategoriKendaraan.PC,
    val wilayah: Wilayah = Wilayah.WILAYAH_3,
    val otrText: String = "",
    val tjhOption: TjhOption = TjhOption.NONE,
    val selectedRiders: Set<InsuranceRider> = emptySet(),
    val asuransiLainText: String = "0",
    val tenorTahun: Int = 1
)

@Immutable
data class InsuranceYearProjection(
    val tahunKe: Int,
    val nilaiPertanggunganPersen: Int,
    val hargaPasarUnit: Double,
    val rateAllRisk: Double,
    val rateTlo: Double,
    val riderRateAllRisk: Double = 0.0,
    val riderRateTlo: Double = 0.0,
    val riderPremiAllRisk: Double = 0.0,
    val riderPremiTlo: Double = 0.0,
    val premiAllRisk: Double,
    val premiTlo: Double,
    val selisihPremi: Double
) {
    val totalRateAllRisk: Double get() = rateAllRisk + riderRateAllRisk
    val totalRateTlo: Double get() = rateTlo + riderRateTlo
}

@Immutable
data class InsuranceProjectionResult(
    val input: InsuranceProjectionInput,
    val hargaOtr: Double,
    val tjhNominal: Double,
    val selectedRiders: List<InsuranceRider>,
    val asuransiLainNominal: Double,
    val tenorTahun: Int,
    val years: List<InsuranceYearProjection>,
    val totalAllRisk: Double,
    val totalTlo: Double
) {
    val totalSelisih: Double get() = totalAllRisk - totalTlo
}

object InsuranceProjectionCalculator {

    // Shared depreciation schedule with CreditCalculator so both tabs produce identical premiums.
    val depRates: List<Double>
        get() = CreditCalculator.depreciationSchedule

    fun calculate(input: InsuranceProjectionInput): Result<InsuranceProjectionResult> {
        val price = CreditCalculator.parseRupiah(input.otrText)
        val tjhAnnualPremium = input.tjhOption.nominal.toDouble()
        val otherAnnualPremium = CreditCalculator.parseRupiah(input.asuransiLainText)
        val fixedExtrasPerYear = tjhAnnualPremium + otherAnnualPremium
        val activeRiders = input.selectedRiders
            .sortedBy { it.ordinal }
            .take(MAX_INSURANCE_RIDERS)
        val tenor = input.tenorTahun.coerceIn(1, 8)

        if (price <= 0.0) {
            return Result.failure(IllegalArgumentException("Masukkan Harga OTR yang valid."))
        }

        val years = mutableListOf<InsuranceYearProjection>()
        var totalAllRisk = 0.0
        var totalTlo = 0.0

        // Use initial OTR tier lookup to stay strictly consistent with CreditCalculator.
        val rateAR = CreditCalculator.getInsuranceRate(
            category = input.kategori,
            type = JenisAsuransi.ALL_RISK,
            otr = price,
            region = input.wilayah
        )
        val rateTLO = CreditCalculator.getInsuranceRate(
            category = input.kategori,
            type = JenisAsuransi.TLO,
            otr = price,
            region = input.wilayah
        )
        val riderRateAR = activeRiders.sumOf { it.rateAllRisk(input.wilayah) }
        val riderRateTLO = activeRiders.sumOf { it.rateTlo(input.wilayah) }

        for (i in 0 until tenor) {
            val year = i + 1
            val dep = depRates.getOrElse(i) { 0.65 }
            val currentVal = price * dep
            val displayPercent = kotlin.math.round(dep * 100.0).toInt()

            val riderPremiAR = activeRiders.sumOf { it.annualCost(currentVal, input.wilayah, isAllRisk = true) }
            val riderPremiTLO = activeRiders.sumOf { it.annualCost(currentVal, input.wilayah, isAllRisk = false) }

            val premiumAR = (currentVal * rateAR) + riderPremiAR + fixedExtrasPerYear
            val premiumTLO = (currentVal * rateTLO) + riderPremiTLO + fixedExtrasPerYear

            totalAllRisk += premiumAR
            totalTlo += premiumTLO

            years.add(
                InsuranceYearProjection(
                    tahunKe = year,
                    nilaiPertanggunganPersen = displayPercent,
                    hargaPasarUnit = currentVal,
                    rateAllRisk = rateAR,
                    rateTlo = rateTLO,
                    riderRateAllRisk = riderRateAR,
                    riderRateTlo = riderRateTLO,
                    riderPremiAllRisk = riderPremiAR,
                    riderPremiTlo = riderPremiTLO,
                    premiAllRisk = premiumAR,
                    premiTlo = premiumTLO,
                    selisihPremi = premiumAR - premiumTLO
                )
            )
        }

        return Result.success(
            InsuranceProjectionResult(
                input = input.copy(tenorTahun = tenor, selectedRiders = activeRiders.toSet()),
                hargaOtr = price,
                tjhNominal = tjhAnnualPremium,
                selectedRiders = activeRiders,
                asuransiLainNominal = otherAnnualPremium,
                tenorTahun = tenor,
                years = years,
                totalAllRisk = totalAllRisk,
                totalTlo = totalTlo
            )
        )
    }

    fun buildShareText(result: InsuranceProjectionResult): String = buildString {
        appendLine("*PROYEKSI ASURANSI KENDARAAN (${result.tenorTahun} THN)*")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("*Kategori* : ${result.input.kategori.shortLabel}")
        appendLine("*Wilayah* : ${result.input.wilayah.label}")
        appendLine("*Harga OTR* : ${CreditCalculator.formatRupiah(result.hargaOtr)}")
        if (result.tjhNominal > 0.0) {
            appendLine("*TJH Pihak ke-3* : ${CreditCalculator.formatRupiah(result.tjhNominal)}/thn")
        }
        if (result.selectedRiders.isNotEmpty()) {
            val riderNames = result.selectedRiders.joinToString(", ") { it.label }
            appendLine("*Perluasan (${result.selectedRiders.size}/$MAX_INSURANCE_RIDERS)* : $riderNames")
        }
        if (result.asuransiLainNominal > 0.0) {
            appendLine("*Biaya Lain Manual* : ${CreditCalculator.formatRupiah(result.asuransiLainNominal)}/thn")
        }
        appendLine()
        result.years.forEach { y ->
            appendLine("*Tahun ke-${y.tahunKe}* (${y.nilaiPertanggunganPersen}% - ${CreditCalculator.formatRupiah(y.hargaPasarUnit)})")
            appendLine("• All Risk : ${CreditCalculator.formatRupiah(y.premiAllRisk)}")
            appendLine("• TLO : ${CreditCalculator.formatRupiah(y.premiTlo)}")
            appendLine("• Selisih : ${CreditCalculator.formatRupiah(y.selisihPremi)}")
            appendLine()
        }
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("*TOTAL ALL RISK (${result.tenorTahun} Thn)* : *${CreditCalculator.formatRupiah(result.totalAllRisk)}*")
        appendLine("*TOTAL TLO (${result.tenorTahun} Thn)* : *${CreditCalculator.formatRupiah(result.totalTlo)}*")
        append("*Total Selisih* : ${CreditCalculator.formatRupiah(result.totalSelisih)}")
    }
}
