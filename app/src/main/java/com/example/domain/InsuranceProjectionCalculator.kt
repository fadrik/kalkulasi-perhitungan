package com.example.domain

import com.example.model.JenisAsuransi
import com.example.model.KategoriKendaraan
import com.example.model.Wilayah

data class InsuranceProjectionInput(
    val kategori: KategoriKendaraan = KategoriKendaraan.PC,
    val wilayah: Wilayah = Wilayah.WILAYAH_3,
    val otrText: String = "",
    val tjhText: String = "0",
    val tenorTahun: Int = 1
)

data class InsuranceYearProjection(
    val tahunKe: Int,
    val nilaiPertanggunganPersen: Int,
    val hargaPasarUnit: Double,
    val rateAllRisk: Double,
    val rateTlo: Double,
    val premiAllRisk: Double,
    val premiTlo: Double,
    val selisihPremi: Double
)

data class InsuranceProjectionResult(
    val input: InsuranceProjectionInput,
    val hargaOtr: Double,
    val tjhNominal: Double,
    val tenorTahun: Int,
    val years: List<InsuranceYearProjection>,
    val totalAllRisk: Double,
    val totalTlo: Double
) {
    val totalSelisih: Double get() = totalAllRisk - totalTlo
}

object InsuranceProjectionCalculator {

    // Data Nilai Sisa Kendaraan (Market Value %) selama 8 Tahun — sesuai kalkulator_asuransi_1a1300db.html
    val depRates = listOf(1.00, 0.90, 0.80, 0.70, 0.65, 0.60, 0.55, 0.50)

    fun calculate(input: InsuranceProjectionInput): Result<InsuranceProjectionResult> {
        val price = CreditCalculator.parseRupiah(input.otrText)
        val tjh = CreditCalculator.parseRupiah(input.tjhText)
        val tenor = input.tenorTahun.coerceIn(1, 8)

        if (price <= 0.0) {
            return Result.failure(IllegalArgumentException("Masukkan Harga OTR yang valid."))
        }

        val years = mutableListOf<InsuranceYearProjection>()
        var totalAllRisk = 0.0
        var totalTlo = 0.0

        for (i in 0 until tenor) {
            val year = i + 1
            val dep = depRates[i]
            val currentVal = price * dep
            val displayPercent = kotlin.math.round(dep * 100.0).toInt()

            val rateAR = CreditCalculator.getInsuranceRate(
                category = input.kategori,
                type = JenisAsuransi.ALL_RISK,
                otr = currentVal,
                region = input.wilayah
            )
            val rateTLO = CreditCalculator.getInsuranceRate(
                category = input.kategori,
                type = JenisAsuransi.TLO,
                otr = currentVal,
                region = input.wilayah
            )

            val premiumAR = (currentVal * rateAR) + tjh
            val premiumTLO = (currentVal * rateTLO) + tjh

            totalAllRisk += premiumAR
            totalTlo += premiumTLO

            years.add(
                InsuranceYearProjection(
                    tahunKe = year,
                    nilaiPertanggunganPersen = displayPercent,
                    hargaPasarUnit = currentVal,
                    rateAllRisk = rateAR,
                    rateTlo = rateTLO,
                    premiAllRisk = premiumAR,
                    premiTlo = premiumTLO,
                    selisihPremi = premiumAR - premiumTLO
                )
            )
        }

        return Result.success(
            InsuranceProjectionResult(
                input = input.copy(tenorTahun = tenor),
                hargaOtr = price,
                tjhNominal = tjh,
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
            appendLine("*TJH Pihak ke-3* : ${CreditCalculator.formatRupiah(result.tjhNominal)}")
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
