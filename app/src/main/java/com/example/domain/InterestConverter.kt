package com.example.domain

import androidx.compose.runtime.Immutable
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow

enum class ConversionMode(val label: String) {
    FLAT_TO_EFF("Flat → Efektif"),
    EFF_TO_FLAT("Efektif → Flat")
}

enum class InstallmentTiming(val code: String, val label: String, val shortLabel: String) {
    ADDM("m", "ADDM (Di Muka)", "ADDM"),
    ADDB("b", "ADDB (Di Belakang)", "ADDB")
}

@Immutable
data class InterestConversionInput(
    val mode: ConversionMode = ConversionMode.FLAT_TO_EFF,
    val timing: InstallmentTiming = InstallmentTiming.ADDM,
    val rateText: String = "",
    val tenorBulanText: String = "12"
)

@Immutable
data class InterestConversionResult(
    val mode: ConversionMode,
    val timing: InstallmentTiming,
    val inputRateAnnual: Double,
    val tenorBulan: Int,
    val outputRateAnnual: Double
) {
    val outputLabel: String
        get() = when (mode) {
            ConversionMode.FLAT_TO_EFF -> "Effective Rate Tahunan"
            ConversionMode.EFF_TO_FLAT -> "Flat Rate Tahunan"
        }

    val inputLabel: String
        get() = when (mode) {
            ConversionMode.FLAT_TO_EFF -> "Flat Rate Tahunan"
            ConversionMode.EFF_TO_FLAT -> "Effective Rate Tahunan"
        }
}

object InterestConverter {

    /** Matches hitungEffectiveRate in kalkukator_bunga_ffa5375b.html using Newton-Raphson (100 iterations). */
    fun hitungEffectiveRate(
        flatRateAnnual: Double,
        tenor: Int,
        timing: InstallmentTiming
    ): Double {
        if (flatRateAnnual == 0.0) return 0.0
        val flatRateMonthly = flatRateAnnual / 100.0 / 12.0
        val totalFlatInterest = flatRateMonthly * tenor
        val principal = 1.0
        val installment = (principal + totalFlatInterest) / tenor
        val pmt = -installment
        val pv = principal
        val fv = 0.0
        val nper = tenor.toDouble()
        val whenVal = if (timing == InstallmentTiming.ADDM) 1.0 else 0.0
        var rate = 0.01

        for (i in 0 until 100) {
            if (abs(rate) < 1e-12 || 1.0 + rate <= 0.0) break
            val pow = (1.0 + rate).pow(nper)
            if (!pow.isFinite()) break
            val num = pv * pow + pmt * (1.0 + rate * whenVal) * (pow - 1.0) / rate + fv

            val powMinusOne = (1.0 + rate).pow(nper - 1.0)
            val denPart1 = nper * pv * powMinusOne
            val term2Num = nper * powMinusOne * rate - (pow - 1.0)
            val term2Den = rate * rate
            val denPart2 = pmt * (
                (whenVal * (pow - 1.0) / rate) +
                    (1.0 + rate * whenVal) * term2Num / term2Den
                )
            val den = denPart1 + denPart2

            if (abs(den) < 1e-15 || !den.isFinite()) break

            val newRate = rate - num / den
            if (!newRate.isFinite() || newRate <= -1.0) break
            if (abs(newRate - rate) < 1e-10) {
                rate = newRate
                break
            }
            rate = newRate
        }
        return rate * 12.0 * 100.0
    }

    /** Matches hitungFlatRate in kalkukator_bunga_ffa5375b.html exactly. */
    fun hitungFlatRate(
        effRateAnnual: Double,
        tenor: Int,
        timing: InstallmentTiming
    ): Double {
        val effRateMonthly = effRateAnnual / 100.0 / 12.0
        val principal = 1.0
        val whenVal = if (timing == InstallmentTiming.ADDM) 1.0 else 0.0

        val pmt = if (effRateMonthly == 0.0) {
            principal / tenor
        } else {
            principal * effRateMonthly / (
                (1.0 - (1.0 + effRateMonthly).pow(-tenor.toDouble())) *
                    (1.0 + effRateMonthly * whenVal)
                )
        }

        val totalBunga = pmt * tenor - principal
        return (totalBunga / tenor) / principal * 12.0 * 100.0
    }

    fun convert(input: InterestConversionInput): Result<InterestConversionResult> {
        val rate = CreditCalculator.parseDecimal(input.rateText)
        val tenor = input.tenorBulanText.trim().toIntOrNull()
        if (input.rateText.isBlank() || !rate.isFinite() || rate < 0.0 || tenor == null || tenor <= 0 || tenor > 600) {
            return Result.failure(
                IllegalArgumentException("Mohon masukkan nilai bunga dan tenor yang valid.")
            )
        }
        if (input.mode == ConversionMode.FLAT_TO_EFF &&
            input.timing == InstallmentTiming.ADDM &&
            tenor == 1 &&
            rate > 0.0
        ) {
            return Result.failure(
                IllegalArgumentException("Konversi Flat ke Efektif ADDM tidak berlaku untuk tenor 1 bulan.")
            )
        }

        val resultRate = when (input.mode) {
            ConversionMode.FLAT_TO_EFF -> hitungEffectiveRate(rate, tenor, input.timing)
            ConversionMode.EFF_TO_FLAT -> hitungFlatRate(rate, tenor, input.timing)
        }
        if (!resultRate.isFinite() || resultRate < 0.0) {
            return Result.failure(
                IllegalArgumentException("Tidak dapat mengonversi nilai bunga untuk kombinasi input tersebut.")
            )
        }

        return Result.success(
            InterestConversionResult(
                mode = input.mode,
                timing = input.timing,
                inputRateAnnual = rate,
                tenorBulan = tenor,
                outputRateAnnual = resultRate
            )
        )
    }

    fun formatRate4(value: Double): String {
        return String.format(Locale.US, "%.4f%%", value)
    }
}
