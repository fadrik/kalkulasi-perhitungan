package com.example.domain

import com.example.model.CreditSimulationResult
import kotlin.math.roundToLong

data class AmortizationRow(
    val month: Int,
    val principal: Long,
    val interest: Long,
    val installment: Long,
    val remainingPrincipal: Long,
    val includedInTdp: Boolean
)

data class AmortizationSchedule(
    val rows: List<AmortizationRow>,
    val totalPrincipal: Long,
    val totalInterest: Long,
    val totalPayment: Long,
    val tenorMonths: Int,
    val isAddb: Boolean,
    val monthlyRoundedInstallment: Long
) {
    val hasRoundingDifference: Boolean
        get() {
            val first = rows.firstOrNull()?.installment ?: return false
            return first != monthlyRoundedInstallment
        }
}

object AmortizationCalculator {

    /**
     * Generates a flat-rate amortization schedule from [result].
     * Any integer rounding remainder is absorbed in the final installment so the
     * ending balance is strictly Rp 0 and column totals match PH and total flat interest.
     */
    fun buildFlatSchedule(result: CreditSimulationResult): AmortizationSchedule {
        val tenor = result.tenorBulan.coerceAtLeast(1)
        val totalPrincipal = result.details.pokokHutang.roundToLong().coerceAtLeast(0L)
        val totalInterest = result.details.bungaFlatTotal.roundToLong().coerceAtLeast(0L)
        val isAddb = result.input.pakaiADDB

        val basePrincipal = totalPrincipal / tenor
        val baseInterest = totalInterest / tenor

        var remaining = totalPrincipal
        var interestAcc = 0L

        val rows = ArrayList<AmortizationRow>(tenor)
        for (month in 1..tenor) {
            val isLast = month == tenor
            val principal = if (isLast) remaining else basePrincipal
            val interest = if (isLast) (totalInterest - interestAcc).coerceAtLeast(0L) else baseInterest
            remaining = (remaining - principal).coerceAtLeast(0L)
            interestAcc += interest

            rows.add(
                AmortizationRow(
                    month = month,
                    principal = principal,
                    interest = interest,
                    installment = principal + interest,
                    remainingPrincipal = remaining,
                    includedInTdp = !isAddb && month == 1
                )
            )
        }

        return AmortizationSchedule(
            rows = rows,
            totalPrincipal = totalPrincipal,
            totalInterest = totalInterest,
            totalPayment = totalPrincipal + totalInterest,
            tenorMonths = tenor,
            isAddb = isAddb,
            monthlyRoundedInstallment = result.angsuranBulat
        )
    }

    fun formatShareText(
        schedule: AmortizationSchedule,
        unitDisplay: String,
        flatRatePercent: Double,
        isEnglish: Boolean
    ): String = buildString {
        if (isEnglish) {
            appendLine("*Amortization Schedule (Flat Rate)*")
            appendLine("Unit: $unitDisplay")
            appendLine("Tenor: ${schedule.tenorMonths} Months (${if (schedule.isAddb) "ADDB" else "ADDM"})")
            appendLine("Flat Rate/Year: ${CreditCalculator.formatPercent(flatRatePercent)}")
            appendLine("Principal (PH): ${CreditCalculator.formatRupiah(schedule.totalPrincipal)}")
            appendLine("Total Interest: ${CreditCalculator.formatRupiah(schedule.totalInterest)}")
            appendLine("Total Payment: ${CreditCalculator.formatRupiah(schedule.totalPayment)}")
            appendLine()
            appendLine("Mo | Installment | Principal | Interest | Balance")
        } else {
            appendLine("*Tabel Amortisasi (Bunga Flat)*")
            appendLine("Unit: $unitDisplay")
            appendLine("Tenor: ${schedule.tenorMonths} Bulan (${if (schedule.isAddb) "ADDB" else "ADDM"})")
            appendLine("Bunga Flat/Tahun: ${CreditCalculator.formatPercent(flatRatePercent)}")
            appendLine("Pokok Hutang (PH): ${CreditCalculator.formatRupiah(schedule.totalPrincipal)}")
            appendLine("Total Bunga: ${CreditCalculator.formatRupiah(schedule.totalInterest)}")
            appendLine("Total Pembayaran: ${CreditCalculator.formatRupiah(schedule.totalPayment)}")
            appendLine()
            appendLine("Bln | Angsuran | Pokok | Bunga | Sisa Pokok")
        }
        for (row in schedule.rows) {
            val tag = if (row.includedInTdp) " (TDP)" else ""
            appendLine(
                "${row.month}$tag | ${CreditCalculator.formatRupiah(row.installment)} | " +
                    "${CreditCalculator.formatRupiah(row.principal)} | " +
                    "${CreditCalculator.formatRupiah(row.interest)} | " +
                    CreditCalculator.formatRupiah(row.remainingPrincipal)
            )
        }
    }
}
