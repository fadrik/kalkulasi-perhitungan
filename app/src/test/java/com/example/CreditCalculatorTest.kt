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

    @Test
    fun calculateAllTenorsAppliesPerYearInterestAndProvisionRatesUpTo7Years() {
        val input = CreditSimulationInput(
            paket = PaketKredit.PAKET_A,
            wilayah = Wilayah.WILAYAH_2,
            kategori = KategoriKendaraan.PC,
            otrText = "400.000.000",
            tenorBulan = 84,
            jenisAsuransi = JenisAsuransi.ALL_RISK,
            bungaPerTenor = mapOf(
                1 to "2.5",
                2 to "3.0",
                3 to "3.5",
                4 to "4.2",
                5 to "4.8",
                6 to "5.2",
                7 to "5.7"
            ),
            provisiPerTenor = mapOf(
                1 to "0.5",
                2 to "1.0",
                3 to "1.5",
                4 to "2.0",
                5 to "2.5",
                6 to "3.0",
                7 to "3.5"
            ),
            adminText = "2.500.000",
            metode = MetodePerhitungan.PERSEN,
            dpPersenText = "20"
        )

        val results = CreditCalculator.calculateAllTenors(input).getOrThrow()
        assertEquals(setOf(1, 2, 3, 4, 5, 6, 7), results.keys)

        val y3 = results.getValue(3)
        val y5 = results.getValue(5)
        val y7 = results.getValue(7)

        assertEquals(36, y3.tenorBulan)
        assertEquals(3.5, y3.bungaTahunanPersen, 1e-6)
        assertEquals(1.5, y3.provisiPersen, 1e-6)

        assertEquals(60, y5.tenorBulan)
        assertEquals(4.8, y5.bungaTahunanPersen, 1e-6)
        assertEquals(2.5, y5.provisiPersen, 1e-6)

        assertEquals(84, y7.tenorBulan)
        assertEquals(5.7, y7.bungaTahunanPersen, 1e-6)
        assertEquals(3.5, y7.provisiPersen, 1e-6)

        assertTrue(y3.angsuranBulat > y5.angsuranBulat)
        assertTrue(y5.angsuranBulat > y7.angsuranBulat)
        assertTrue(y3.tdpBulat != y5.tdpBulat)
        assertTrue(y5.tdpBulat != y7.tdpBulat)
    }

    @Test
    fun smartcashGivesFreeInsuranceZeroInterestAnd12MonthAddmForPcAndLcv() {
        val pcAllRisk = CreditCalculator.calculate(
            CreditSimulationInput(
                paket = PaketKredit.SMARTCASH,
                wilayah = Wilayah.WILAYAH_2,
                kategori = KategoriKendaraan.PC,
                namaUnit = "Xpander Cross",
                otrText = "350.000.000",
                tenorBulan = 36,
                jenisAsuransi = JenisAsuransi.KOMBINASI,
                bungaText = "5.5",
                provisiText = "1.0",
                adminText = "2.500.000",
                dpPersenText = "50",
                asuransiMasukPH = true,
                pakaiADDB = true
            )
        ).getOrThrow()

        assertTrue(pcAllRisk.isFreeInsurance)
        assertEquals(12, pcAllRisk.tenorBulan)
        assertEquals(1, pcAllRisk.tenorTahun)
        assertEquals(11, pcAllRisk.tenorDisplayBulan)
        assertEquals("ADDM", pcAllRisk.skemaPembayaranSingkat)
        assertEquals(JenisAsuransi.ALL_RISK, pcAllRisk.input.jenisAsuransi)
        assertEquals(0.0, pcAllRisk.bungaTahunanPersen, 1e-6)
        assertEquals(0.0, pcAllRisk.details.bungaFlatTotal, 1e-6)
        assertEquals(0.0, pcAllRisk.totalPremiAsuransi, 1e-6)
        assertEquals(0.0, pcAllRisk.asuransiTampilNominal, 1e-6)
        assertEquals(0.0, pcAllRisk.details.asuransiUpfront, 1e-6)
        assertFalse(pcAllRisk.input.asuransiMasukPH)
        assertTrue(pcAllRisk.shareText.contains("Gratis (Rp 0)"))

        val lcvTlo = CreditCalculator.calculate(
            CreditSimulationInput(
                paket = PaketKredit.SMARTCASH,
                wilayah = Wilayah.WILAYAH_3,
                kategori = KategoriKendaraan.LCV,
                namaUnit = "L300 Pick Up",
                otrText = "240.000.000",
                tenorBulan = 24,
                jenisAsuransi = JenisAsuransi.TLO,
                bungaText = "6.0",
                adminText = "2.000.000",
                dpPersenText = "50"
            )
        ).getOrThrow()

        assertTrue(lcvTlo.isFreeInsurance)
        assertEquals(JenisAsuransi.TLO, lcvTlo.input.jenisAsuransi)
        assertEquals("TLO", lcvTlo.keteranganJenisAsuransi)
        assertEquals(0.0, lcvTlo.bungaTahunanPersen, 1e-6)
        assertEquals(0.0, lcvTlo.totalPremiAsuransi, 1e-6)
        assertEquals(0.0, lcvTlo.asuransiTampilNominal, 1e-6)
        assertEquals(12, lcvTlo.tenorBulan)
        assertTrue(lcvTlo.shareText.contains("Gratis (Rp 0)"))

        val allTenors = CreditCalculator.calculateAllTenors(
            CreditSimulationInput(
                paket = PaketKredit.SMARTCASH,
                kategori = KategoriKendaraan.LCV,
                otrText = "240.000.000",
                tenorBulan = 60,
                jenisAsuransi = JenisAsuransi.ALL_RISK
            )
        ).getOrThrow()
        assertEquals(setOf(1), allTenors.keys)

        val smartcashWithTjhAndExtras = CreditCalculator.calculate(
            CreditSimulationInput(
                paket = PaketKredit.SMARTCASH,
                wilayah = Wilayah.WILAYAH_2,
                kategori = KategoriKendaraan.PC,
                otrText = "300.000.000",
                jenisAsuransi = JenisAsuransi.ALL_RISK,
                tjhOption = TjhOption.TJH_375,
                selectedRiders = setOf(com.example.model.InsuranceRider.FLOOD_WIND),
                asuransiLainText = "500.000",
                dpPersenText = "50"
            )
        ).getOrThrow()

        // Base All Risk and TJH are FREE (0), while Flood rider (0.10% * 300jt = 300.000) & manual extra (500.000) ARE charged
        assertTrue(smartcashWithTjhAndExtras.isFreeInsurance)
        assertTrue(smartcashWithTjhAndExtras.hasSelectedTjh)
        assertEquals(0.0, smartcashWithTjhAndExtras.tjhPerTahun, 1e-6)
        assertEquals(300_000.0, smartcashWithTjhAndExtras.totalPremiAsuransi, 0.01)
        assertEquals(500_000.0, smartcashWithTjhAndExtras.asuransiLainPerTahun, 0.01)
        assertEquals(800_000.0, smartcashWithTjhAndExtras.asuransiTampilNominal, 0.01)
        assertEquals(800_000.0, smartcashWithTjhAndExtras.details.asuransiUpfront, 0.01)
        assertEquals("All Risk + TJH + Banjir + Asuransi Lain", smartcashWithTjhAndExtras.keteranganJenisAsuransi)
        assertTrue(smartcashWithTjhAndExtras.shareText.contains("Gratis (+ Tambahan Rp 800.000)"))
    }

    @Test
    fun formatDecimalTwoAndInsuranceRatePercentFormatAccurately() {
        assertEquals("5.123.456,78", CreditCalculator.formatDecimalTwo(5_123_456.78))
        assertEquals("500.000,00", CreditCalculator.formatDecimalTwo(500_000.0))
        assertEquals("2.08%", CreditCalculator.formatInsuranceRatePercent(2.08))
        assertEquals("0.38%", CreditCalculator.formatInsuranceRatePercent(0.38))
        assertEquals("0.075%", CreditCalculator.formatInsuranceRatePercent(0.075))
        assertEquals("0.455%", CreditCalculator.formatInsuranceRatePercent(0.455))
    }

    @Test
    fun creditSimulationDefaultsToLcvAndTlo() {
        val defaultInput = CreditSimulationInput()
        assertEquals(KategoriKendaraan.LCV, defaultInput.kategori)
        assertEquals(JenisAsuransi.TLO, defaultInput.jenisAsuransi)
    }

    @Test
    fun rejectsInvalidTenorAndNegativeInputs() {
        assertTrue(CreditCalculator.calculate(CreditSimulationInput(otrText = "250000000", tenorBulan = 0)).isFailure)
        assertTrue(CreditCalculator.calculate(CreditSimulationInput(otrText = "250000000", bungaText = "-2")).isFailure)
        assertTrue(CreditCalculator.calculate(CreditSimulationInput(otrText = "250000000", provisiText = "-1")).isFailure)
        assertTrue(CreditCalculator.calculate(CreditSimulationInput(otrText = "250000000", adminText = "-500000")).isFailure)
        assertTrue(CreditCalculator.calculate(CreditSimulationInput(otrText = "250000000", asuransiLainText = "-100000")).isFailure)
    }
}
