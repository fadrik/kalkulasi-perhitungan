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
    fun insuranceProjectionMatchesCreditCalculatorDepreciationTierTjhAndOther() {
        val input = InsuranceProjectionInput(
            kategori = KategoriKendaraan.PC,
            wilayah = Wilayah.WILAYAH_3,
            otrText = "250000000",
            tjhOption = com.example.model.TjhOption.TJH_375, // UP 50jt -> Rp 375rb/thn
            asuransiLainText = "250000", // Rp 250rb/thn manual
            tenorTahun = 8
        )
        val res = InsuranceProjectionCalculator.calculate(input).getOrThrow()
        assertEquals(8, res.years.size)
        assertEquals(375_000.0, res.tjhNominal, 0.01)
        assertEquals(250_000.0, res.asuransiLainNominal, 0.01)

        // Tahun 1: 100% -> 250jt -> PC W3 AR tier <=400jt = 1.79%
        assertEquals(100, res.years[0].nilaiPertanggunganPersen)
        assertEquals(0.0179, res.years[0].rateAllRisk, 1e-6)
        assertEquals(250_000_000.0 * 0.0179 + 625_000.0, res.years[0].premiAllRisk, 0.01)

        // Tahun 3: 90% (shared with CreditCalculator), keeps initial OTR tier (1.79%)
        assertEquals(90, res.years[2].nilaiPertanggunganPersen)
        assertEquals(225_000_000.0, res.years[2].hargaPasarUnit, 0.01)
        assertEquals(0.0179, res.years[2].rateAllRisk, 1e-6)

        // Tahun 8: 65% (shared with CreditCalculator)
        assertEquals(65, res.years[7].nilaiPertanggunganPersen)
        assertEquals(0.0179, res.years[7].rateAllRisk, 1e-6)

        assertTrue(res.totalAllRisk > res.totalTlo)
    }

    @Test
    fun insuranceProjectionAppliesRegionalRidersAndCapsAtThree() {
        val riders = setOf(
            com.example.model.InsuranceRider.FLOOD_WIND,
            com.example.model.InsuranceRider.EARTHQUAKE,
            com.example.model.InsuranceRider.SRCC,
            com.example.model.InsuranceRider.TERRORISM // 4th should be capped out
        )
        val w2Res = InsuranceProjectionCalculator.calculate(
            InsuranceProjectionInput(
                kategori = KategoriKendaraan.PC,
                wilayah = Wilayah.WILAYAH_2,
                otrText = "300000000",
                selectedRiders = riders,
                tenorTahun = 2
            )
        ).getOrThrow()

        // Capped at 3 riders (FLOOD_WIND, EARTHQUAKE, SRCC)
        assertEquals(3, w2Res.selectedRiders.size)
        // Wilayah 2: Flood AR 0.10% + Earthquake AR 0.10% + SRCC AR 0.05% = 0.25%
        assertEquals(0.0025, w2Res.years[0].riderRateAllRisk, 1e-6)
        // Wilayah 2: Flood TLO 0.075% + Earthquake TLO 0.075% + SRCC TLO 0.035% = 0.185%
        assertEquals(0.00185, w2Res.years[0].riderRateTlo, 1e-6)

        // Wilayah 1 Earthquake AR is higher (0.12%) than Wilayah 3 (0.075%)
        val w1Eq = com.example.model.InsuranceRider.EARTHQUAKE.rateAllRisk(Wilayah.WILAYAH_1)
        val w3Eq = com.example.model.InsuranceRider.EARTHQUAKE.rateAllRisk(Wilayah.WILAYAH_3)
        assertEquals(0.0012, w1Eq, 1e-6)
        assertEquals(0.00075, w3Eq, 1e-6)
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

    @Test
    fun interestConverterRejectsNegativeRateExtremeTenorAndOneMonthAddm() {
        assertTrue(
            InterestConverter.convert(
                InterestConversionInput(mode = ConversionMode.FLAT_TO_EFF, timing = InstallmentTiming.ADDM, rateText = "-5", tenorBulanText = "12")
            ).isFailure
        )
        assertTrue(
            InterestConverter.convert(
                InterestConversionInput(mode = ConversionMode.FLAT_TO_EFF, timing = InstallmentTiming.ADDB, rateText = "5", tenorBulanText = "1200")
            ).isFailure
        )
        assertTrue(
            InterestConverter.convert(
                InterestConversionInput(mode = ConversionMode.FLAT_TO_EFF, timing = InstallmentTiming.ADDM, rateText = "5", tenorBulanText = "1")
            ).isFailure
        )
    }
}
