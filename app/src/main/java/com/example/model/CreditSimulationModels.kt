package com.example.model

enum class PaketKredit(val label: String) {
    PAKET_A("Paket A"),
    PAKET_B("Paket B"),
    PAKET_C("Paket C"),
    SMARTCASH("Smartcash"),
    SPESIAL_RATE("Spesial Rate"),
    PAKET_BUNGA_SPESIAL("Paket Bunga Spesial"),
    PAKET_BUNGA_NOL("Paket Bunga 0%"),
    NON_PAKET("Non Paket")
}

enum class Wilayah(val code: Int, val label: String, val shortLabel: String) {
    WILAYAH_1(1, "Wilayah 1 (Sumatera & Sekitarnya)", "Wilayah 1"),
    WILAYAH_2(2, "Wilayah 2 (DKI, Jabar, Banten)", "Wilayah 2"),
    WILAYAH_3(3, "Wilayah 3 (Jateng, Jatim, Bali, dll)", "Wilayah 3")
}

enum class KategoriKendaraan(val code: String, val label: String, val shortLabel: String) {
    PC("pc", "PC - Penumpang (Non Bus/Truk)", "PC (Penumpang)"),
    LCV("lcv", "LCV - Truk & Pickup", "LCV (Truk/Pickup)"),
    BUS("bus", "BUS", "BUS")
}

enum class JenisAsuransi(val code: String, val label: String, val shortLabel: String) {
    ALL_RISK("allrisk", "All Risk (Comprehensive)", "All Risk"),
    TLO("tlo", "TLO (Total Loss Only)", "TLO"),
    KOMBINASI("kombinasi", "Kombinasi (1 Thn AR + Sisa TLO)", "Kombinasi")
}

enum class MetodePerhitungan(val label: String) {
    PERSEN("DP (%)"),
    TDP("TDP (Rp)"),
    ANGSURAN("Angsuran (Rp)")
}

enum class TjhOption(val nominal: Long, val label: String) {
    NONE(0L, "Tidak Ada (0)"),
    TJH_100(100_000L, "Rp 100.000 / thn"),
    TJH_150(150_000L, "Rp 150.000 / thn")
}

data class CreditSimulationInput(
    val paket: PaketKredit = PaketKredit.PAKET_A,
    val wilayah: Wilayah = Wilayah.WILAYAH_3,
    val kategori: KategoriKendaraan = KategoriKendaraan.PC,
    val namaUnit: String = "",
    val otrText: String = "",
    val tenorBulan: Int = 12,
    val jenisAsuransi: JenisAsuransi = JenisAsuransi.ALL_RISK,
    val bungaText: String = "0",
    val provisiText: String = "0",
    val adminText: String = "0",
    val tjhOption: TjhOption = TjhOption.NONE,
    val asuransiLainText: String = "0",
    val metode: MetodePerhitungan = MetodePerhitungan.PERSEN,
    val dpPersenText: String = "20",
    val tdpTargetText: String = "",
    val angsuranTargetText: String = "",
    val adminMasukPH: Boolean = false,
    val provisiMasukPH: Boolean = false,
    val asuransiMasukPH: Boolean = false,
    val pakaiADDB: Boolean = false
) {
    val isAdminPhEnabled: Boolean get() = paket == PaketKredit.PAKET_C
    val isAddbEnabled: Boolean get() = !(paket == PaketKredit.SMARTCASH && tenorBulan == 12)
    val isFullAsuPH: Boolean get() = paket == PaketKredit.PAKET_C && kategori == KategoriKendaraan.PC
}

data class YearlyInsuranceDetail(
    val tahunKe: Int,
    val tipe: JenisAsuransi,
    val rate: Double,
    val depresiasiFactor: Double,
    val premi: Double
) {
    val tipeLabel: String
        get() = when (tipe) {
            JenisAsuransi.ALL_RISK -> "ALL RISK"
            JenisAsuransi.TLO -> "TLO"
            JenisAsuransi.KOMBINASI -> "KOMBINASI"
        }
}

data class CalculationDetails(
    val dpMurni: Double,
    val pokokAwal: Double,
    val biayaMasukPH: Double,
    val nominalProvisi: Double,
    val pokokHutang: Double,
    val bungaFlatTotal: Double,
    val angsuranMurni: Double,
    val tdpMurni: Double,
    val provisiUpfront: Double,
    val biayaAdminUpfront: Double,
    val asuransiUpfront: Double,
    val premiTahunPertama: Double
)

data class CreditSimulationResult(
    val input: CreditSimulationInput,
    val otr: Double,
    val tenorBulan: Int,
    val tenorTahun: Int,
    val tenorDisplayBulan: Int,
    val bungaTahunanPersen: Double,
    val provisiPersen: Double,
    val admin: Double,
    val tjhPerTahun: Double,
    val asuransiLainPerTahun: Double,
    val isFullAsuPH: Boolean,
    val details: CalculationDetails,
    val angsuranBulat: Long,
    val tdpBulat: Long,
    val dpPersenAktual: Double,
    val totalPremiAsuransi: Double,
    val rincianAsuransi: List<YearlyInsuranceDetail>,
    val asuransiLabelTabel: String,
    val asuransiTampilNominal: Double,
    val asuransiStatusRingkas: String,
    val keteranganJenisAsuransi: String,
    val keteranganJenisAsuransiSingkat: String,
    val shareText: String
) {
    val skemaPembayaranLabel: String
        get() = if (input.pakaiADDB) "ADDB (Angsuran Dibayar Di Belakang)" else "ADDM (Angsuran Dibayar Di Muka)"

    val skemaPembayaranSingkat: String
        get() = if (input.pakaiADDB) "ADDB" else "ADDM"

    val unitDisplay: String
        get() = input.namaUnit.trim().ifEmpty { "-" }
}
