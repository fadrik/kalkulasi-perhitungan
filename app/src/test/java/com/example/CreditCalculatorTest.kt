package com.example

import com.example.domain.CreditCalculator
import com.example.model.CreditSimulationInput
import com.example.model.JenisAsuransi
import com.example.model.KategoriKendaraan
import com.example.model.MetodePerhitungan
import com.example.model.PaketKredit
import com.example.model.TjhOption
import com.example.model.Wilayah
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CreditCalculatorTest {

    @Test
    fun allRiskCalculationAndShareIncludesAllRiskAndExcludesProvisi() {
        val input = CreditSimulationInput(
            paket = PaketKredit.PAKET_A,
            wilayah = Wilayah.WILAYAH_3,
            kategori = KategoriKendaraan.PC,
            namaUnit = "Pajero Sport Dakar",
            otrText = "600.000.000",
            tenorBulan = 36,
            jenisAsuransi = JenisAsuransi.ALL_RISK,
            bungaText = "3.5",
            provisiText = "1.5",
            adminText = "3.000.000",
            tjhOption = TjhOption.TJH_100,
            metode = MetodePerhitungan.PERSEN,
            dpPersenText = "20"
        )

        val result = CreditCalculator.calculate(input).getOrThrow()
        assertEquals("All Risk + TJH", result.keteranganJenisAsuransi)
        assertEquals("ALL RISK + TJH", result.keteranganJenisAsuransiSingkat)
        assertEquals(35, result.tenorDisplayBulan)
        assertTrue(result.shareText.contains("*Tenor* : 3 Tahun"))
        assertTrue(result.shareText.contains("*Jenis Asuransi* : All Risk + TJH"))
        assertTrue(result.shareText.contains("Pajero Sport Dakar"))
        assertTrue(result.shareText.contains("TJH"))
        assertFalse("Share text must exclude Provisi", result.shareText.contains("Provisi", ignoreCase = true))
        assertFalse(result.shareText.contains("RINGKASAN ASURANSI"))
    }

    @Test
    fun tloCalculationShowsTloDetailInResultAndShare() {
        val input = CreditSimulationInput(
            paket = PaketKredit.PAKET_B,
            wilayah = Wilayah.WILAYAH_2,
            kategori = KategoriKendaraan.LCV,
            namaUnit = "Colt L300",
            otrText = "250.000.000",
            tenorBulan = 24,
            jenisAsuransi = JenisAsuransi.TLO,
            bungaText = "5",
            provisiText = "1",
            adminText = "2.500.000",
            pakaiADDB = true,
            metode = MetodePerhitungan.PERSEN,
            dpPersenText = "25"
        )

        val result = CreditCalculator.calculate(input).getOrThrow()
        assertEquals("TLO", result.keteranganJenisAsuransi)
        assertEquals("TLO", result.keteranganJenisAsuransiSingkat)
        assertEquals(24, result.tenorDisplayBulan)
        assertTrue(result.shareText.contains("*Tenor* : 2 Tahun"))
        assertTrue(result.shareText.contains("*Jenis Asuransi* : TLO"))
        assertTrue(result.shareText.contains("x 24 Bulan"))
    }

    @Test
    fun kombinasiListsAllRiskYear1AndTloRemainingYears() {
        val input = CreditSimulationInput(
            paket = PaketKredit.PAKET_C,
            wilayah = Wilayah.WILAYAH_3,
            kategori = KategoriKendaraan.PC,
            namaUnit = "Xpander Ultimate",
            otrText = "320.000.000",
            tenorBulan = 48,
            jenisAsuransi = JenisAsuransi.KOMBINASI,
            bungaText = "4.0",
            adminText = "2.000.000",
            adminMasukPH = true,
            metode = MetodePerhitungan.PERSEN,
            dpPersenText = "20"
        )

        val result = CreditCalculator.calculate(input).getOrThrow()
        assertTrue(result.isFullAsuPH)
        assertEquals(4, result.rincianAsuransi.size)
        assertEquals(JenisAsuransi.ALL_RISK, result.rincianAsuransi[0].tipe)
        assertEquals(JenisAsuransi.TLO, result.rincianAsuransi[1].tipe)
        assertEquals("Kombinasi", result.keteranganJenisAsuransi)
        assertEquals("KOMBINASI", result.keteranganJenisAsuransiSingkat)
        assertTrue(result.shareText.contains("*Tenor* : 4 Tahun"))
        assertTrue(result.shareText.contains("*Jenis Asuransi* : Kombinasi"))
        assertTrue(result.shareText.contains("Rp 0 (Masuk PH)"))
    }

    @Test
    fun tdpBinarySearchMatchesTargetWithinTolerance() {
        val targetTdp = 100_000_000.0
        val input = CreditSimulationInput(
            otrText = "350.000.000",
            tenorBulan = 36,
            bungaText = "4.5",
            provisiText = "1.0",
            adminText = "2.000.000",
            metode = MetodePerhitungan.TDP,
            tdpTargetText = "100.000.000"
        )

        val result = CreditCalculator.calculate(input).getOrThrow()
        assertTrue(kotlin.math.abs(result.details.tdpMurni - targetTdp) < 5_000.0)
    }

    @Test
    fun invalidOtrReturnsFailure() {
        val res = CreditCalculator.calculate(CreditSimulationInput(otrText = "0"))
        assertTrue(res.isFailure)
    }

    @Test
    fun roundingFixesExactTdpMultipleAndRoundsInstallmentToThousand() {
        assertEquals(50_001_000L, CreditCalculator.roundTdpUp(50_000_500.4))
        assertEquals(50_000_500L, CreditCalculator.roundTdpUp(50_000_500.0))
        assertEquals(50_000_000L, CreditCalculator.roundTdpUp(50_000_000.0))
        assertEquals(5_124_000L, CreditCalculator.roundInstallment(5_123_401.0))
        assertEquals(5_123_000L, CreditCalculator.roundInstallment(5_123_000.0))
    }

    @Test
    fun impossibleTargetTdpAndInstallmentReturnClearFailure() {
        val tooLowTdp = CreditCalculator.calculate(
            CreditSimulationInput(
                otrText = "300.000.000",
                tenorBulan = 36,
                bungaText = "4.0",
                adminText = "2.500.000",
                metode = MetodePerhitungan.TDP,
                tdpTargetText = "1.000.000"
            )
        )
        assertTrue(tooLowTdp.isFailure)
        assertTrue(tooLowTdp.exceptionOrNull()?.message?.contains("terlalu kecil") == true)

        val tooHighInstallment = CreditCalculator.calculate(
            CreditSimulationInput(
                otrText = "300.000.000",
                tenorBulan = 36,
                bungaText = "4.0",
                metode = MetodePerhitungan.ANGSURAN,
                angsuranTargetText = "50.000.000"
            )
        )
        assertTrue(tooHighInstallment.isFailure)
        assertTrue(tooHighInstallment.exceptionOrNull()?.message?.contains("terlalu besar") == true)
    }

    @Test
    fun addm5YearAmortizationLeavesMonth60EmptyAndMatchesTotals() {
        val result = CreditCalculator.calculate(
            CreditSimulationInput(
                otrText = "300.000.000",
                tenorBulan = 60,
                bungaText = "4.5",
                dpPersenText = "20",
                pakaiADDB = false
            )
        ).getOrThrow()

        val schedule = com.example.domain.AmortizationCalculator.buildFlatSchedule(result)
        assertEquals(61, schedule.rows.size) // TDP + 1..59 + empty 60
        assertEquals(59, schedule.activeMonthlyPayments)
        assertTrue(schedule.rows.first().includedInTdp)
        assertTrue(schedule.rows.last().isPaidOffEmpty)
        assertEquals(60, schedule.rows.last().month)
        assertEquals(0L, schedule.rows[59].remainingPrincipal) // month 59 finishes balance
        assertEquals(schedule.totalPrincipal, schedule.rows.sumOf { it.principal })
        assertEquals(schedule.totalInterest, schedule.rows.sumOf { it.interest })
        assertEquals(schedule.totalPayment, schedule.rows.sumOf { it.installment })
    }

    @Test
    fun creditSimulationAppliesRegionalRidersPerCoverageYear() {
        val baseInput = CreditSimulationInput(
            wilayah = Wilayah.WILAYAH_2,
            kategori = KategoriKendaraan.PC,
            otrText = "300.000.000",
            tenorBulan = 24,
            jenisAsuransi = JenisAsuransi.KOMBINASI,
            bungaText = "4.0",
            dpPersenText = "20",
            tjhOption = TjhOption.TJH_375
        )
        val withRiders = CreditCalculator.calculate(
            baseInput.copy(
                selectedRiders = setOf(
                    com.example.model.InsuranceRider.FLOOD_WIND,
                    com.example.model.InsuranceRider.EARTHQUAKE,
                    com.example.model.InsuranceRider.SRCC,
                    com.example.model.InsuranceRider.TERRORISM // 4th capped out
                )
            )
        ).getOrThrow()

        assertEquals(3, withRiders.selectedRiders.size)
        // Year 1 is All Risk in Wilayah 2: 0.10% + 0.10% + 0.05% = 0.25%
        assertEquals(0.0025, withRiders.rincianAsuransi[0].riderRate, 1e-6)
        assertEquals(300_000_000.0 * 0.0025, withRiders.rincianAsuransi[0].riderPremi, 0.01)
        // Year 2 is TLO in Wilayah 2 with 95% depreciation: 0.075% + 0.075% + 0.035% = 0.185%
        assertEquals(0.00185, withRiders.rincianAsuransi[1].riderRate, 1e-6)
        assertEquals(300_000_000.0 * 0.95 * 0.00185, withRiders.rincianAsuransi[1].riderPremi, 0.01)
        assertEquals("Premi Asu, TJH & Lain", withRiders.asuransiLabelTabel)
        assertEquals("Kombinasi + TJH + Banjir + Gempa + SRCC", withRiders.keteranganJenisAsuransi)
        assertEquals("KOMBINASI + TJH + BANJIR + GEMPA + SRCC", withRiders.keteranganJenisAsuransiSingkat)
        assertTrue(withRiders.shareText.contains("*Jenis Asuransi* : Kombinasi + TJH + Banjir + Gempa + SRCC"))
    }

    @Test
    fun rawDigitsOtrParsesIdenticallyToFormattedOtr() {
        val rawInput = CreditSimulationInput(otrText = "450000000", tenorBulan = 36, bungaText = "3.9")
        val fmtInput = CreditSimulationInput(otrText = "450.000.000", tenorBulan = 36, bungaText = "3.9")
        val r1 = CreditCalculator.calculate(rawInput).getOrThrow()
        val r2 = CreditCalculator.calculate(fmtInput).getOrThrow()
        assertEquals(r1.angsuranBulat, r2.angsuranBulat)
        assertEquals(r1.tdpBulat, r2.tdpBulat)
    }
}
