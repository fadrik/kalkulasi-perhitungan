package com.example.domain

import com.example.model.CreditSimulationResult
import kotlin.math.roundToLong

data class AmortizationRow(
    val key: String,
    val month: Int,
    val principal: Long,
    val interest: Long,
    val installment: Long,
    val remainingPrincipal: Long,
    val includedInTdp: Boolean = false,
    val isPaidOffEmpty: Boolean = false
)

data class AmortizationSchedule(
    val rows: List<AmortizationRow>,
    val totalPrincipal: Long,
    val totalInterest: Long,
    val totalPayment: Long,
    val tenorMonths: Int,
    val activeMonthlyPayments: Int,
    val isAddb: Boolean,
    val monthlyRoundedInstallment: Long
) {
    val hasRoundingDifference: Boolean
        get() {
            val first = rows.firstOrNull { !it.isPaidOffEmpty }?.installment ?: return false
            return first != monthlyRoundedInstallment
        }
}

object AmortizationCalculator {

    /**
     * Generates a flat-rate amortization schedule synced with [result.angsuranBulat]:
     * - Regular active installments display [result.angsuranBulat] whenever mathematically safe
     *   (never creating negative interest or negative balance).
     * - Any rounding remainder is absorbed by the last active installment so column totals match
     *   PH and total flat interest exactly, and the final balance is strictly Rp 0.
     * - For ADDM: the 1st installment is shown as a leading TDP row, months 1..(tenor - 1) carry
     *   the remaining payments (balance hits 0 on month tenor - 1), and month [tenor] is empty.
     */
    fun buildFlatSchedule(result: CreditSimulationResult): AmortizationSchedule {
        val tenor = result.tenorBulan.coerceAtLeast(1)
        val totalPrincipal = result.details.pokokHutang.roundToLong().coerceAtLeast(0L)
        val totalInterest = result.details.bungaFlatTotal.roundToLong().coerceAtLeast(0L)
        val isAddb = result.input.pakaiADDB

        val basePrincipal = totalPrincipal / tenor
        val baseInterest = totalInterest / tenor
        val exactInstallment = basePrincipal + baseInterest
        val targetInstallment = result.angsuranBulat

        // Use rounded installment for regular rows when it matches rounding up to Rp 1.000
        // (allowing up to Rp 2 from integer-division truncation of basePrincipal + baseInterest)
        // and won't exhaust total flat interest before the final active installment.
        val roundingDelta = targetInstallment - exactInstallment
        val canAlignWithRounded = totalInterest > 0L &&
            roundingDelta in 0L..1002L &&
            roundingDelta * (tenor - 1).coerceAtLeast(0) <= totalInterest

        fun regularSplit(remPrincipal: Long, remInterest: Long): Pair<Long, Long> {
            if (!canAlignWithRounded) {
                val p = basePrincipal.coerceIn(0L, remPrincipal)
                val i = baseInterest.coerceIn(0L, remInterest)
                return p to i
            }
            val p = basePrincipal.coerceIn(0L, remPrincipal)
            val desiredInterest = (targetInstallment - p).coerceAtLeast(0L)
            val i = desiredInterest.coerceIn(0L, remInterest)
            return p to i
        }

        var remainingPrincipal = totalPrincipal
        var remainingInterest = totalInterest

        val rows = ArrayList<AmortizationRow>(tenor + if (isAddb) 0 else 1)

        if (isAddb) {
            for (month in 1..tenor) {
                val isLast = month == tenor
                val (principal, interest) = if (isLast) {
                    remainingPrincipal to remainingInterest
                } else {
                    regularSplit(remainingPrincipal, remainingInterest)
                }
                remainingPrincipal = (remainingPrincipal - principal).coerceAtLeast(0L)
                remainingInterest = (remainingInterest - interest).coerceAtLeast(0L)

                rows.add(
                    AmortizationRow(
                        key = "m_$month",
                        month = month,
                        principal = principal,
                        interest = interest,
                        installment = principal + interest,
                        remainingPrincipal = remainingPrincipal
                    )
                )
            }
        } else {
            // Upfront 1st installment included in TDP
            val (firstPrincipal, firstInterest) = if (tenor == 1) {
                remainingPrincipal to remainingInterest
            } else {
                regularSplit(remainingPrincipal, remainingInterest)
            }
            remainingPrincipal = (remainingPrincipal - firstPrincipal).coerceAtLeast(0L)
            remainingInterest = (remainingInterest - firstInterest).coerceAtLeast(0L)

            rows.add(
                AmortizationRow(
                    key = "tdp_0",
                    month = 0,
                    principal = firstPrincipal,
                    interest = firstInterest,
                    installment = firstPrincipal + firstInterest,
                    remainingPrincipal = remainingPrincipal,
                    includedInTdp = true
                )
            )

            // Remaining (tenor - 1) monthly installments
            val lastActiveMonth = tenor - 1
            for (month in 1..lastActiveMonth) {
                val isLast = month == lastActiveMonth
                val (principal, interest) = if (isLast) {
                    remainingPrincipal to remainingInterest
                } else {
                    regularSplit(remainingPrincipal, remainingInterest)
                }
                remainingPrincipal = (remainingPrincipal - principal).coerceAtLeast(0L)
                remainingInterest = (remainingInterest - interest).coerceAtLeast(0L)

                rows.add(
                    AmortizationRow(
                        key = "m_$month",
                        month = month,
                        principal = principal,
                        interest = interest,
                        installment = principal + interest,
                        remainingPrincipal = remainingPrincipal
                    )
                )
            }

            // Final month (e.g., month 60 for 5-year ADDM) is empty / already paid off
            rows.add(
                AmortizationRow(
                    key = "m_$tenor",
                    month = tenor,
                    principal = 0L,
                    interest = 0L,
                    installment = 0L,
                    remainingPrincipal = 0L,
                    isPaidOffEmpty = true
                )
            )
        }

        return AmortizationSchedule(
            rows = rows,
            totalPrincipal = totalPrincipal,
            totalInterest = totalInterest,
            totalPayment = totalPrincipal + totalInterest,
            tenorMonths = tenor,
            activeMonthlyPayments = if (isAddb) tenor else (tenor - 1).coerceAtLeast(0),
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
            when {
                row.includedInTdp -> appendLine(
                    "TDP | ${CreditCalculator.formatRupiah(row.installment)} | " +
                        "${CreditCalculator.formatRupiah(row.principal)} | " +
                        "${CreditCalculator.formatRupiah(row.interest)} | " +
                        CreditCalculator.formatRupiah(row.remainingPrincipal)
                )
                row.isPaidOffEmpty -> appendLine(
                    "${row.month} | - | - | - | ${CreditCalculator.formatRupiah(0L)} (${if (isEnglish) "PAID" else "LUNAS"})"
                )
                else -> appendLine(
                    "${row.month} | ${CreditCalculator.formatRupiah(row.installment)} | " +
                        "${CreditCalculator.formatRupiah(row.principal)} | " +
                        "${CreditCalculator.formatRupiah(row.interest)} | " +
                        CreditCalculator.formatRupiah(row.remainingPrincipal)
                )
            }
        }
    }
}
