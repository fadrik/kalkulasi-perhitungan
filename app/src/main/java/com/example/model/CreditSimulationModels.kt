package com.example.model

import androidx.compose.runtime.Immutable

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
    TJH_100(100_000L, "Rp 100.000/thn (UP 10jt)"),
    TJH_150(150_000L, "Rp 150.000/thn (UP 15jt)"),
    TJH_375(375_000L, "Rp 375.000/thn (UP 50jt)")
}

const val MAX_INSURANCE_RIDERS = 3

/**
 * Standard Indonesian motor vehicle insurance extensions (SEOJK No. 6/SEOJK.05/2017).
 * Rate-based riders use official lower-bound tariff rates matching [Wilayah] and coverage type;
 * PA riders use standard leasing fixed nominal sums insured per year.
 */
enum class InsuranceRider(
    val code: String,
    val label: String,
    val shortLabel: String,
    val fixedAnnualNominal: Long = 0L
) {
    FLOOD_WIND(
        code = "TSFHL",
        label = "Banjir & Angin Topan",
        shortLabel = "Banjir"
    ),
    EARTHQUAKE(
        code = "EQVET",
        label = "Gempa Bumi & Tsunami",
        shortLabel = "Gempa"
    ),
    SRCC(
        code = "SRCC",
        label = "Huru-Hara / Kerusuhan",
        shortLabel = "SRCC"
    ),
    TERRORISM(
        code = "TS",
        label = "Terorisme & Sabotase",
        shortLabel = "Terorisme"
    ),
    PA_DRIVER(
        code = "PA-D",
        label = "Kecelakaan Diri Pengemudi (UP 10jt)",
        shortLabel = "PA Pengemudi",
        fixedAnnualNominal = 50_000L // 0.50% x Rp 10.000.000
    ),
    PA_PASSENGER(
        code = "PA-P",
        label = "Kecelakaan Diri Penumpang (4×10jt)",
        shortLabel = "PA Penumpang",
        fixedAnnualNominal = 40_000L // 4 seats x 0.10% x Rp 10.000.000
    );

    val isRateBased: Boolean
        get() = fixedAnnualNominal == 0L

    fun rateAllRisk(wilayah: Wilayah): Double = when (this) {
        FLOOD_WIND -> when (wilayah) {
            Wilayah.WILAYAH_1 -> 0.00075
            Wilayah.WILAYAH_2 -> 0.0010
            Wilayah.WILAYAH_3 -> 0.00075
        }
        EARTHQUAKE -> when (wilayah) {
            Wilayah.WILAYAH_1 -> 0.0012
            Wilayah.WILAYAH_2 -> 0.0010
            Wilayah.WILAYAH_3 -> 0.00075
        }
        SRCC -> 0.0005
        TERRORISM -> 0.0005
        PA_DRIVER, PA_PASSENGER -> 0.0
    }

    fun rateTlo(wilayah: Wilayah): Double = when (this) {
        FLOOD_WIND -> when (wilayah) {
            Wilayah.WILAYAH_1 -> 0.0005
            Wilayah.WILAYAH_2 -> 0.00075
            Wilayah.WILAYAH_3 -> 0.0005
        }
        EARTHQUAKE -> when (wilayah) {
            Wilayah.WILAYAH_1 -> 0.00085
            Wilayah.WILAYAH_2 -> 0.00075
            Wilayah.WILAYAH_3 -> 0.0005
        }
        SRCC -> 0.00035
        TERRORISM -> 0.00035
        PA_DRIVER, PA_PASSENGER -> 0.0
    }

    fun annualCost(vehicleValue: Double, wilayah: Wilayah, isAllRisk: Boolean): Double =
        if (isRateBased) {
            vehicleValue * if (isAllRisk) rateAllRisk(wilayah) else rateTlo(wilayah)
        } else {
            fixedAnnualNominal.toDouble()
        }
}

const val MAX_CREDIT_TENOR_YEARS = 7

@Immutable
data class CreditSimulationInput(
    val paket: PaketKredit = PaketKredit.PAKET_A,
    val wilayah: Wilayah = Wilayah.WILAYAH_3,
    val kategori: KategoriKendaraan = KategoriKendaraan.LCV,
    val namaUnit: String = "",
    val otrText: String = "",
    val tenorBulan: Int = 12,
    val jenisAsuransi: JenisAsuransi = JenisAsuransi.TLO,
    val bungaText: String = "0",
    val provisiText: String = "0",
    val bungaPerTenor: Map<Int, String> = emptyMap(),
    val provisiPerTenor: Map<Int, String> = emptyMap(),
    val adminText: String = "0",
    val tjhOption: TjhOption = TjhOption.NONE,
    val selectedRiders: Set<InsuranceRider> = emptySet(),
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
    val tenorTahun: Int get() = (tenorBulan / 12).coerceIn(1, MAX_CREDIT_TENOR_YEARS)
    val isSmartcash: Boolean get() = paket == PaketKredit.SMARTCASH
    val isAdminPhEnabled: Boolean get() = paket == PaketKredit.PAKET_C
    val isAsuPhEnabled: Boolean get() = !isSmartcash
    val isAddbEnabled: Boolean get() = !(isSmartcash && tenorBulan == 12)
    val isFullAsuPH: Boolean get() = paket == PaketKredit.PAKET_C && kategori == KategoriKendaraan.PC
    val effectiveJenisAsuransi: JenisAsuransi
        get() = if (isSmartcash && jenisAsuransi == JenisAsuransi.KOMBINASI) JenisAsuransi.ALL_RISK else jenisAsuransi

    fun bungaForYear(year: Int): String {
        bungaPerTenor[year]?.let { return it }
        return if (bungaPerTenor.isEmpty()) bungaText else "0"
    }

    fun effectiveBungaForYear(year: Int): String =
        if (isSmartcash) "0" else bungaForYear(year)

    fun provisiForYear(year: Int): String {
        provisiPerTenor[year]?.let { return it }
        return if (provisiPerTenor.isEmpty()) provisiText else "0"
    }
}

@Immutable
data class YearlyInsuranceDetail(
    val tahunKe: Int,
    val tipe: JenisAsuransi,
    val rate: Double,
    val depresiasiFactor: Double,
    val premi: Double,
    val riderRate: Double = 0.0,
    val riderPremi: Double = 0.0
) {
    val totalRate: Double get() = rate + riderRate

    val tipeLabel: String
        get() = when (tipe) {
            JenisAsuransi.ALL_RISK -> "ALL RISK"
            JenisAsuransi.TLO -> "TLO"
            JenisAsuransi.KOMBINASI -> "KOMBINASI"
        }
}

@Immutable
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

@Immutable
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
    val selectedRiders: List<InsuranceRider> = emptyList(),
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

    val isFreeInsurance: Boolean
        get() = input.paket == PaketKredit.SMARTCASH

    val hasSelectedTjh: Boolean
        get() = input.tjhOption != TjhOption.NONE

    val unitDisplay: String
        get() = input.namaUnit.trim().ifEmpty { "-" }
}
