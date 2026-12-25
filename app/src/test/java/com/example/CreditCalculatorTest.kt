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
        assertEquals("All Risk", result.keteranganJenisAsuransi)
        assertEquals("ALL RISK", result.keteranganJenisAsuransiSingkat)
        assertEquals(35, result.tenorDisplayBulan)
        assertTrue(result.shareText.contains("*Tenor* : 3th"))
        assertTrue(result.shareText.contains("*Jenis Asuransi* : All Risk"))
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
        assertTrue(result.shareText.contains("*Tenor* : 2th"))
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
        assertTrue(result.shareText.contains("*Tenor* : 4th"))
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
    fun roundingMatchesJavaScriptExactly() {
        assertEquals(50_001_000L, CreditCalculator.roundTdpUp(50_000_500.4))
        assertEquals(50_000_500L, CreditCalculator.roundTdpUp(50_000_500.0))
        assertEquals(50_000_500L, CreditCalculator.roundTdpUp(50_000_000.0))
        assertEquals(5_123_500L, CreditCalculator.roundInstallment(5_123_401.0))
        assertEquals(5_123_400L, CreditCalculator.roundInstallment(5_123_400.0))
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
