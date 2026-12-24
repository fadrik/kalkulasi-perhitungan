package com.example

import com.example.domain.ConversionMode
import com.example.domain.InstallmentTiming
import com.example.domain.InsuranceProjectionCalculator
import com.example.domain.InsuranceProjectionInput
import com.example.domain.InterestConversionInput
import com.example.domain.InterestConverter
import com.example.model.KategoriKendaraan
import com.example.model.Wilayah
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ToolsCalculatorsTest {

    @Test
    fun insuranceProjectionUses8YearDepRatesAndDepreciatedValueForTierLookup() {
        val input = InsuranceProjectionInput(
            kategori = KategoriKendaraan.PC,
            wilayah = Wilayah.WILAYAH_3,
            otrText = "250000000",
            tjhText = "100000",
            tenorTahun = 8
        )
        val res = InsuranceProjectionCalculator.calculate(input).getOrThrow()
        assertEquals(8, res.years.size)

        // Tahun 1: 100% -> 250jt -> PC W3 AR tier <=400jt = 1.79%
        assertEquals(100, res.years[0].nilaiPertanggunganPersen)
        assertEquals(0.0179, res.years[0].rateAllRisk, 1e-6)
        assertEquals(250_000_000.0 * 0.0179 + 100_000.0, res.years[0].premiAllRisk, 0.01)

        // Tahun 3: 80% -> 200jt -> PC W3 AR tier <=200jt = 2.69% (re-tiered by currentVal!)
        assertEquals(80, res.years[2].nilaiPertanggunganPersen)
        assertEquals(200_000_000.0, res.years[2].hargaPasarUnit, 0.01)
        assertEquals(0.0269, res.years[2].rateAllRisk, 1e-6)

        // Tahun 8: 50% -> 125jt -> PC W3 AR tier <=125jt = 2.53%
        assertEquals(50, res.years[7].nilaiPertanggunganPersen)
        assertEquals(0.0253, res.years[7].rateAllRisk, 1e-6)

        assertTrue(res.totalAllRisk > res.totalTlo)
    }

    @Test
    fun interestConverterRoundTripMatchesForAddmAndAddb() {
        for (timing in InstallmentTiming.entries) {
            val eff = InterestConverter.hitungEffectiveRate(5.0, 36, timing)
            val backToFlat = InterestConverter.hitungFlatRate(eff, 36, timing)
            assertTrue("Expected round-trip ~5.0 for $timing, got $backToFlat", abs(backToFlat - 5.0) < 1e-6)
        }
    }

    @Test
    fun interestConverterHandlesZeroRateAndInvalidTenor() {
        val zeroRes = InterestConverter.convert(
            InterestConversionInput(
                mode = ConversionMode.FLAT_TO_EFF,
                timing = InstallmentTiming.ADDM,
                rateText = "0",
                tenorBulanText = "24"
            )
        ).getOrThrow()
        assertEquals(0.0, zeroRes.outputRateAnnual, 1e-6)

        val invalid = InterestConverter.convert(
            InterestConversionInput(rateText = "5", tenorBulanText = "0")
        )
        assertTrue(invalid.isFailure)
    }
}
