package com.example

import com.example.ai.AiCalculationAction
import com.example.ai.AiCommandParser
import com.example.ai.looksLikeCalculationCommand
import com.example.domain.ConversionMode
import com.example.domain.InstallmentTiming
import com.example.model.CreditSimulationInput
import com.example.model.InsuranceRider
import com.example.model.JenisAsuransi
import com.example.model.MetodePerhitungan
import com.example.model.PaketKredit
import com.example.model.TjhOption
import com.example.model.Wilayah
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiCommandParserTest {

    @Test
    fun `credit command computes real credit simulation with riders and tjh`() {
        val json = """
            {
              "action": "credit",
              "transcript": "Hitung kredit Avanza harga 300 juta tenor 5 tahun DP 20 persen bunga 4,5 persen tambah TJH 375 ribu dan banjir sama SRCC wilayah 2",
              "reply": "Baik, saya hitungkan simulasi kreditnya.",
              "credit": {
                "paket": "PAKET_A",
                "wilayah": "WILAYAH_2",
                "namaUnit": "Avanza",
                "otr": 300000000,
                "tenorBulan": 60,
                "dpPersen": 20,
                "bungaTahunan": 4.5,
                "jenisAsuransi": "ALL_RISK",
                "tjhOption": "TJH_375",
                "riders": ["FLOOD_WIND", "SRCC"]
              }
            }
        """.trimIndent()

        val outcome = AiCommandParser.parseAndExecute(jsonString = json)

        assertEquals(
            "Hitung kredit Avanza harga 300 juta tenor 5 tahun DP 20 persen bunga 4,5 persen tambah TJH 375 ribu dan banjir sama SRCC wilayah 2",
            outcome.transcript
        )
        val action = outcome.calculatedAction as? AiCalculationAction.Credit
        assertNotNull(action)
        action!!
        assertEquals(Wilayah.WILAYAH_2, action.input.wilayah)
        assertEquals("Avanza", action.input.namaUnit)
        assertEquals("300000000", action.input.otrText)
        assertEquals(60, action.input.tenorBulan)
        assertEquals(TjhOption.TJH_375, action.input.tjhOption)
        assertEquals(setOf(InsuranceRider.FLOOD_WIND, InsuranceRider.SRCC), action.input.selectedRiders)
        assertTrue(action.result.angsuranBulat > 0L)
        assertTrue(action.result.tdpBulat > 0L)
    }

    @Test
    fun `credit follow-up command merges onto existing form state`() {
        val current = CreditSimulationInput(
            paket = PaketKredit.PAKET_C,
            wilayah = Wilayah.WILAYAH_1,
            otrText = "250000000",
            tenorBulan = 36,
            bungaText = "5",
            dpPersenText = "25"
        )
        val json = """
            {
              "action": "credit",
              "transcript": "Ubah jadi 5 tahun dan pakai ADDB",
              "reply": "Diubah menjadi tenor 5 tahun ADDB.",
              "credit": {
                "tenorBulan": 60,
                "pakaiADDB": true
              }
            }
        """.trimIndent()

        val outcome = AiCommandParser.parseAndExecute(
            jsonString = json,
            fallbackCreditInput = current
        )
        val action = outcome.calculatedAction as? AiCalculationAction.Credit
        assertNotNull(action)
        action!!
        assertEquals("250000000", action.input.otrText)
        assertEquals(Wilayah.WILAYAH_1, action.input.wilayah)
        assertEquals(PaketKredit.PAKET_C, action.input.paket)
        assertEquals(60, action.input.tenorBulan)
        assertTrue(action.input.pakaiADDB)
        assertEquals(MetodePerhitungan.PERSEN, action.input.metode)
    }

    @Test
    fun `interest command converts flat to effective rate`() {
        val json = """
            {
              "action": "interest",
              "transcript": "Konversi bunga flat 4,5 persen tenor 36 bulan ADDM ke efektif",
              "reply": "Berikut konversi bunganya.",
              "interest": {
                "mode": "FLAT_TO_EFF",
                "timing": "ADDM",
                "rate": 4.5,
                "tenorBulan": 36
              }
            }
        """.trimIndent()

        val outcome = AiCommandParser.parseAndExecute(jsonString = json)
        val action = outcome.calculatedAction as? AiCalculationAction.Interest
        assertNotNull(action)
        action!!
        assertEquals(ConversionMode.FLAT_TO_EFF, action.result.mode)
        assertEquals(InstallmentTiming.ADDM, action.result.timing)
        assertEquals(36, action.result.tenorBulan)
        assertTrue(action.result.outputRateAnnual > 8.0)
    }

    @Test
    fun `insurance command computes multi-year projection capped at 3 riders`() {
        val json = """
            {
              "action": "insurance",
              "transcript": "Hitung asuransi wilayah 1 OTR 200 juta selama 3 tahun tambah banjir gempa SRCC terorisme",
              "reply": "Ini hasil proyeksi asuransinya.",
              "insurance": {
                "wilayah": "WILAYAH_1",
                "otr": 200000000,
                "tenorTahun": 3,
                "tjhOption": "TJH_150",
                "riders": ["FLOOD_WIND", "EARTHQUAKE", "SRCC", "TERRORISM"]
              }
            }
        """.trimIndent()

        val outcome = AiCommandParser.parseAndExecute(jsonString = json)
        val action = outcome.calculatedAction as? AiCalculationAction.Insurance
        assertNotNull(action)
        action!!
        assertEquals(3, action.result.years.size)
        assertEquals(3, action.result.selectedRiders.size)
        assertEquals(150_000.0, action.result.tjhNominal, 0.01)
        assertTrue(action.result.totalAllRisk > action.result.totalTlo)
    }

    @Test
    fun `missing otr returns null action and asks user cleanly`() {
        val json = """
            {
              "action": "credit",
              "transcript": "Hitung cicilan 5 tahun",
              "reply": "Berapa harga OTR mobilnya?",
              "credit": {
                "tenorBulan": 60
              }
            }
        """.trimIndent()

        val outcome = AiCommandParser.parseAndExecute(jsonString = json)
        assertNull(outcome.calculatedAction)
        assertTrue(outcome.replyText.contains("OTR", ignoreCase = true))
    }

    @Test
    fun `calculation command detector distinguishes questions vs calculations`() {
        assertTrue(looksLikeCalculationCommand("Hitung kredit 300 juta tenor 5 tahun"))
        assertTrue(looksLikeCalculationCommand("Konversi bunga flat 5% ke efektif"))
        assertTrue(!looksLikeCalculationCommand("Apa perbedaan asuransi All Risk dan TLO?"))
    }
}
