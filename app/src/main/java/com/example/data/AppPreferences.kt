package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.domain.ConversionMode
import com.example.domain.InstallmentTiming
import com.example.domain.InsuranceProjectionInput
import com.example.domain.InterestConversionInput
import com.example.model.CreditSimulationInput
import com.example.model.InsuranceRider
import com.example.model.JenisAsuransi
import com.example.model.KategoriKendaraan
import com.example.model.MAX_INSURANCE_RIDERS
import com.example.model.MetodePerhitungan
import com.example.model.PaketKredit
import com.example.model.TjhOption
import com.example.model.Wilayah
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.AppAccentColor
import com.example.ui.theme.AppDesignModel
import com.example.ui.theme.AppFontOption
import com.example.ui.theme.ThemeMode
import org.json.JSONObject

class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // --- Theme & Navigation ---
    fun loadThemeMode(): ThemeMode {
        val name = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return runCatching { ThemeMode.valueOf(name ?: "") }.getOrDefault(ThemeMode.SYSTEM)
    }

    fun saveThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun loadAccentColor(): AppAccentColor {
        val name = prefs.getString(KEY_ACCENT_COLOR, AppAccentColor.INDIGO.name)
        return runCatching { AppAccentColor.valueOf(name ?: "") }.getOrDefault(AppAccentColor.INDIGO)
    }

    fun saveAccentColor(accent: AppAccentColor) {
        prefs.edit().putString(KEY_ACCENT_COLOR, accent.name).apply()
    }

    fun loadDesignModel(): AppDesignModel {
        val name = prefs.getString(KEY_DESIGN_MODEL, AppDesignModel.MATERIAL_3.name)
        return runCatching { AppDesignModel.valueOf(name ?: "") }.getOrDefault(AppDesignModel.MATERIAL_3)
    }

    fun saveDesignModel(model: AppDesignModel) {
        prefs.edit().putString(KEY_DESIGN_MODEL, model.name).apply()
    }

    fun loadFontOption(): AppFontOption {
        val name = prefs.getString(KEY_FONT_OPTION, AppFontOption.PLUS_JAKARTA.name)
        return runCatching { AppFontOption.valueOf(name ?: "") }.getOrDefault(AppFontOption.PLUS_JAKARTA)
    }

    fun saveFontOption(font: AppFontOption) {
        prefs.edit().putString(KEY_FONT_OPTION, font.name).apply()
    }

    fun loadLastTab(defaultName: String): String {
        return prefs.getString(KEY_LAST_TAB, defaultName) ?: defaultName
    }

    fun saveLastTab(tabName: String) {
        prefs.edit().putString(KEY_LAST_TAB, tabName).apply()
    }

    fun loadLanguage(): AppLanguage {
        val code = prefs.getString(KEY_LANGUAGE, AppLanguage.INDONESIAN.code)
        return AppLanguage.entries.firstOrNull { it.code == code } ?: AppLanguage.INDONESIAN
    }

    fun saveLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
    }

    // --- Credit Simulation ---
    fun loadCreditInput(): CreditSimulationInput {
        val paket = enumOrDefault(prefs.getString(KEY_CR_PAKET, null), PaketKredit.PAKET_A)
        val wilayah = enumOrDefault(prefs.getString(KEY_CR_WILAYAH, null), Wilayah.WILAYAH_3)
        val kategori = enumOrDefault(prefs.getString(KEY_CR_KATEGORI, null), KategoriKendaraan.LCV)
        val jenisAsuransi = enumOrDefault(prefs.getString(KEY_CR_ASURANSI, null), JenisAsuransi.TLO)
        val tjhOption = enumOrDefault(prefs.getString(KEY_CR_TJH, null), TjhOption.NONE)
        val metode = enumOrDefault(prefs.getString(KEY_CR_METODE, null), MetodePerhitungan.PERSEN)
        val ridersRaw = prefs.getString(KEY_CR_RIDERS, "").orEmpty()
        val riders = ridersRaw.split(',')
            .mapNotNull { token ->
                val trimmed = token.trim()
                if (trimmed.isEmpty()) null
                else runCatching { InsuranceRider.valueOf(trimmed) }.getOrNull()
            }
            .distinct()
            .take(MAX_INSURANCE_RIDERS)
            .toSet()

        return CreditSimulationInput(
            paket = paket,
            wilayah = wilayah,
            kategori = kategori,
            namaUnit = prefs.getString(KEY_CR_UNIT, "") ?: "",
            otrText = prefs.getString(KEY_CR_OTR, "") ?: "",
            tenorBulan = prefs.getInt(KEY_CR_TENOR, 12),
            jenisAsuransi = jenisAsuransi,
            bungaText = prefs.getString(KEY_CR_BUNGA, "0") ?: "0",
            provisiText = prefs.getString(KEY_CR_PROVISI, "0") ?: "0",
            bungaPerTenor = decodeRateMap(prefs.getString(KEY_CR_BUNGA_MAP, null)),
            provisiPerTenor = decodeRateMap(prefs.getString(KEY_CR_PROVISI_MAP, null)),
            adminText = prefs.getString(KEY_CR_ADMIN, "0") ?: "0",
            tjhOption = tjhOption,
            selectedRiders = riders,
            asuransiLainText = prefs.getString(KEY_CR_ASU_LAIN, "0") ?: "0",
            metode = metode,
            dpPersenText = prefs.getString(KEY_CR_DP_PERSEN, "20") ?: "20",
            tdpTargetText = prefs.getString(KEY_CR_TDP_TARGET, "") ?: "",
            angsuranTargetText = prefs.getString(KEY_CR_ANGSURAN_TARGET, "") ?: "",
            adminMasukPH = prefs.getBoolean(KEY_CR_ADMIN_PH, false),
            provisiMasukPH = prefs.getBoolean(KEY_CR_PROVISI_PH, false),
            asuransiMasukPH = prefs.getBoolean(KEY_CR_ASU_PH, false),
            pakaiADDB = prefs.getBoolean(KEY_CR_ADDB, false)
        )
    }

    fun saveCreditInput(input: CreditSimulationInput) {
        val ridersStr = input.selectedRiders
            .sortedBy { it.ordinal }
            .take(MAX_INSURANCE_RIDERS)
            .joinToString(",") { it.name }
        prefs.edit()
            .putString(KEY_CR_PAKET, input.paket.name)
            .putString(KEY_CR_WILAYAH, input.wilayah.name)
            .putString(KEY_CR_KATEGORI, input.kategori.name)
            .putString(KEY_CR_UNIT, input.namaUnit)
            .putString(KEY_CR_OTR, input.otrText)
            .putInt(KEY_CR_TENOR, input.tenorBulan)
            .putString(KEY_CR_ASURANSI, input.jenisAsuransi.name)
            .putString(KEY_CR_BUNGA, input.bungaText)
            .putString(KEY_CR_PROVISI, input.provisiText)
            .putString(KEY_CR_BUNGA_MAP, encodeRateMap(input.bungaPerTenor))
            .putString(KEY_CR_PROVISI_MAP, encodeRateMap(input.provisiPerTenor))
            .putString(KEY_CR_ADMIN, input.adminText)
            .putString(KEY_CR_TJH, input.tjhOption.name)
            .putString(KEY_CR_RIDERS, ridersStr)
            .putString(KEY_CR_ASU_LAIN, input.asuransiLainText)
            .putString(KEY_CR_METODE, input.metode.name)
            .putString(KEY_CR_DP_PERSEN, input.dpPersenText)
            .putString(KEY_CR_TDP_TARGET, input.tdpTargetText)
            .putString(KEY_CR_ANGSURAN_TARGET, input.angsuranTargetText)
            .putBoolean(KEY_CR_ADMIN_PH, input.adminMasukPH)
            .putBoolean(KEY_CR_PROVISI_PH, input.provisiMasukPH)
            .putBoolean(KEY_CR_ASU_PH, input.asuransiMasukPH)
            .putBoolean(KEY_CR_ADDB, input.pakaiADDB)
            .apply()
    }

    fun clearCreditInput() {
        prefs.edit()
            .remove(KEY_CR_PAKET)
            .remove(KEY_CR_WILAYAH)
            .remove(KEY_CR_KATEGORI)
            .remove(KEY_CR_UNIT)
            .remove(KEY_CR_OTR)
            .remove(KEY_CR_TENOR)
            .remove(KEY_CR_ASURANSI)
            .remove(KEY_CR_BUNGA)
            .remove(KEY_CR_PROVISI)
            .remove(KEY_CR_BUNGA_MAP)
            .remove(KEY_CR_PROVISI_MAP)
            .remove(KEY_CR_ADMIN)
            .remove(KEY_CR_TJH)
            .remove(KEY_CR_RIDERS)
            .remove(KEY_CR_ASU_LAIN)
            .remove(KEY_CR_METODE)
            .remove(KEY_CR_DP_PERSEN)
            .remove(KEY_CR_TDP_TARGET)
            .remove(KEY_CR_ANGSURAN_TARGET)
            .remove(KEY_CR_ADMIN_PH)
            .remove(KEY_CR_PROVISI_PH)
            .remove(KEY_CR_ASU_PH)
            .remove(KEY_CR_ADDB)
            .apply()
    }

    // --- Insurance Projection ---
    fun loadInsuranceInput(): InsuranceProjectionInput {
        val kategori = enumOrDefault(prefs.getString(KEY_INS_KATEGORI, null), KategoriKendaraan.PC)
        val wilayah = enumOrDefault(prefs.getString(KEY_INS_WILAYAH, null), Wilayah.WILAYAH_3)
        val tjhOption = enumOrDefault(prefs.getString(KEY_INS_TJH_OPTION, null), TjhOption.NONE)
        val ridersRaw = prefs.getString(KEY_INS_RIDERS, "").orEmpty()
        val riders = ridersRaw.split(',')
            .mapNotNull { token ->
                val trimmed = token.trim()
                if (trimmed.isEmpty()) null
                else runCatching { InsuranceRider.valueOf(trimmed) }.getOrNull()
            }
            .distinct()
            .take(MAX_INSURANCE_RIDERS)
            .toSet()
        return InsuranceProjectionInput(
            kategori = kategori,
            wilayah = wilayah,
            otrText = prefs.getString(KEY_INS_OTR, "") ?: "",
            tjhOption = tjhOption,
            selectedRiders = riders,
            asuransiLainText = prefs.getString(KEY_INS_ASU_LAIN, "0") ?: "0",
            tenorTahun = prefs.getInt(KEY_INS_TENOR, 1).coerceIn(1, 8)
        )
    }

    fun saveInsuranceInput(input: InsuranceProjectionInput) {
        val ridersStr = input.selectedRiders
            .sortedBy { it.ordinal }
            .take(MAX_INSURANCE_RIDERS)
            .joinToString(",") { it.name }
        prefs.edit()
            .putString(KEY_INS_KATEGORI, input.kategori.name)
            .putString(KEY_INS_WILAYAH, input.wilayah.name)
            .putString(KEY_INS_OTR, input.otrText)
            .putString(KEY_INS_TJH_OPTION, input.tjhOption.name)
            .putString(KEY_INS_RIDERS, ridersStr)
            .putString(KEY_INS_ASU_LAIN, input.asuransiLainText)
            .putInt(KEY_INS_TENOR, input.tenorTahun)
            .apply()
    }

    fun clearInsuranceInput() {
        prefs.edit()
            .remove(KEY_INS_KATEGORI)
            .remove(KEY_INS_WILAYAH)
            .remove(KEY_INS_OTR)
            .remove(KEY_INS_TJH)
            .remove(KEY_INS_TJH_OPTION)
            .remove(KEY_INS_RIDERS)
            .remove(KEY_INS_ASU_LAIN)
            .remove(KEY_INS_TENOR)
            .apply()
    }

    // --- Interest Converter ---
    fun loadInterestInput(): InterestConversionInput {
        val mode = enumOrDefault(prefs.getString(KEY_INT_MODE, null), ConversionMode.FLAT_TO_EFF)
        val timing = enumOrDefault(prefs.getString(KEY_INT_TIMING, null), InstallmentTiming.ADDM)
        return InterestConversionInput(
            mode = mode,
            timing = timing,
            rateText = prefs.getString(KEY_INT_RATE, "") ?: "",
            tenorBulanText = prefs.getString(KEY_INT_TENOR, "12") ?: "12"
        )
    }

    fun saveInterestInput(input: InterestConversionInput) {
        prefs.edit()
            .putString(KEY_INT_MODE, input.mode.name)
            .putString(KEY_INT_TIMING, input.timing.name)
            .putString(KEY_INT_RATE, input.rateText)
            .putString(KEY_INT_TENOR, input.tenorBulanText)
            .apply()
    }

    fun clearInterestInput() {
        prefs.edit()
            .remove(KEY_INT_MODE)
            .remove(KEY_INT_TIMING)
            .remove(KEY_INT_RATE)
            .remove(KEY_INT_TENOR)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T {
        if (name.isNullOrEmpty()) return default
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }

    private fun encodeRateMap(map: Map<Int, String>): String {
        if (map.isEmpty()) return ""
        val obj = JSONObject()
        map.forEach { (year, value) ->
            obj.put(year.toString(), value)
        }
        return obj.toString()
    }

    private fun decodeRateMap(raw: String?): Map<Int, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = linkedMapOf<Int, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val year = key.toIntOrNull() ?: continue
                result[year] = obj.optString(key, "0")
            }
            result.toMap()
        }.getOrDefault(emptyMap())
    }

    companion object {
        private const val PREFS_NAME = "simulasi_kredit_prefs_v3"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ACCENT_COLOR = "accent_color"
        private const val KEY_DESIGN_MODEL = "design_model"
        private const val KEY_FONT_OPTION = "font_option"
        private const val KEY_LAST_TAB = "last_tab"
        private const val KEY_LANGUAGE = "app_language"

        private const val KEY_CR_PAKET = "cr_paket"
        private const val KEY_CR_WILAYAH = "cr_wilayah"
        private const val KEY_CR_KATEGORI = "cr_kategori"
        private const val KEY_CR_UNIT = "cr_unit"
        private const val KEY_CR_OTR = "cr_otr"
        private const val KEY_CR_TENOR = "cr_tenor"
        private const val KEY_CR_ASURANSI = "cr_asuransi"
        private const val KEY_CR_BUNGA = "cr_bunga"
        private const val KEY_CR_PROVISI = "cr_provisi"
        private const val KEY_CR_BUNGA_MAP = "cr_bunga_map"
        private const val KEY_CR_PROVISI_MAP = "cr_provisi_map"
        private const val KEY_CR_ADMIN = "cr_admin"
        private const val KEY_CR_TJH = "cr_tjh"
        private const val KEY_CR_RIDERS = "cr_riders"
        private const val KEY_CR_ASU_LAIN = "cr_asu_lain"
        private const val KEY_CR_METODE = "cr_metode"
        private const val KEY_CR_DP_PERSEN = "cr_dp_persen"
        private const val KEY_CR_TDP_TARGET = "cr_tdp_target"
        private const val KEY_CR_ANGSURAN_TARGET = "cr_angsuran_target"
        private const val KEY_CR_ADMIN_PH = "cr_admin_ph"
        private const val KEY_CR_PROVISI_PH = "cr_provisi_ph"
        private const val KEY_CR_ASU_PH = "cr_asu_ph"
        private const val KEY_CR_ADDB = "cr_addb"

        private const val KEY_INS_KATEGORI = "ins_kategori"
        private const val KEY_INS_WILAYAH = "ins_wilayah"
        private const val KEY_INS_OTR = "ins_otr"
        private const val KEY_INS_TJH = "ins_tjh"
        private const val KEY_INS_TJH_OPTION = "ins_tjh_option"
        private const val KEY_INS_RIDERS = "ins_riders"
        private const val KEY_INS_ASU_LAIN = "ins_asu_lain"
        private const val KEY_INS_TENOR = "ins_tenor"

        private const val KEY_INT_MODE = "int_mode"
        private const val KEY_INT_TIMING = "int_timing"
        private const val KEY_INT_RATE = "int_rate"
        private const val KEY_INT_TENOR = "int_tenor"
    }
}
