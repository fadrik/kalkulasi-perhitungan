package com.example.ai

import com.example.domain.ConversionMode
import com.example.domain.InstallmentTiming
import com.example.domain.InsuranceProjectionCalculator
import com.example.domain.InsuranceProjectionInput
import com.example.domain.InsuranceProjectionResult
import com.example.domain.InterestConversionInput
import com.example.domain.InterestConversionResult
import com.example.domain.InterestConverter
import com.example.domain.CreditCalculator
import com.example.model.CreditSimulationInput
import com.example.model.CreditSimulationResult
import com.example.model.InsuranceRider
import com.example.model.JenisAsuransi
import com.example.model.KategoriKendaraan
import com.example.model.MAX_INSURANCE_RIDERS
import com.example.model.MetodePerhitungan
import com.example.model.PaketKredit
import com.example.model.TjhOption
import com.example.model.Wilayah
import com.google.firebase.ai.type.Schema
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

enum class AiTargetFeature {
    CREDIT,
    INTEREST,
    INSURANCE
}

sealed interface AiCalculationAction {
    val feature: AiTargetFeature

    data class Credit(
        val input: CreditSimulationInput,
        val result: CreditSimulationResult
    ) : AiCalculationAction {
        override val feature: AiTargetFeature = AiTargetFeature.CREDIT
    }

    data class Interest(
        val input: InterestConversionInput,
        val result: InterestConversionResult
    ) : AiCalculationAction {
        override val feature: AiTargetFeature = AiTargetFeature.INTEREST
    }

    data class Insurance(
        val input: InsuranceProjectionInput,
        val result: InsuranceProjectionResult
    ) : AiCalculationAction {
        override val feature: AiTargetFeature = AiTargetFeature.INSURANCE
    }
}

data class AiParsedOutcome(
    val transcript: String?,
    val replyText: String,
    val calculatedAction: AiCalculationAction?
)

private val VALID_CREDIT_TENORS = listOf(12, 24, 36, 48, 60, 72, 84)

private val CALC_ACTION_VERBS = listOf(
    "hitung", "hitungkan", "hitungin", "simulasi", "simulasikan",
    "konversi", "konversikan", "ubah ", "ganti ", "tambahin ",
    "calculate", "compute", "convert", "simulate", "recalculate"
)

private val CALC_DOMAIN_TERMS = listOf(
    "cicilan", "angsuran", "tdp", "dp", "otr", "kredit", "tenor",
    "bunga", "flat", "efektif", "effective", "asuransi", "premi",
    "tjh", "all risk", "allrisk", "tlo", "kombinasi", "banjir", "gempa", "srcc",
    "loan", "installment", "premium", "insurance", "juta", "jt", "tahun", "bulan", "thn", "bln"
)

private val CONCEPTUAL_QUESTION_PREFIXES = listOf(
    "apa beda", "apa perbedaan", "perbedaan ", "apa itu", "jelaskan", "kapan pilih",
    "kenapa", "mengapa", "bagaimana cara kerja", "what is", "difference between",
    "explain", "why ", "when to choose"
)

private val DIGIT_REGEX = Regex("\\d")

fun looksLikeCalculationCommand(prompt: String): Boolean {
    val lower = prompt.lowercase(Locale.ROOT).trim()
    val hasExplicitAction = CALC_ACTION_VERBS.any { it in lower }
    if (hasExplicitAction) return true
    if (CONCEPTUAL_QUESTION_PREFIXES.any { lower.startsWith(it) || it in lower }) {
        return false
    }
    val hasNumbers = DIGIT_REGEX.containsMatchIn(lower)
    val hasDomainTerm = CALC_DOMAIN_TERMS.any { it in lower }
    return hasNumbers && hasDomainTerm
}

fun buildVoiceCommandSchema(): Schema {
    val riderEnum = Schema.enumeration(
        values = InsuranceRider.entries.map { it.name },
        description = "SEOJK insurance rider extension"
    )
    val creditSchema = Schema.obj(
        properties = mapOf(
            "paket" to Schema.enumeration(PaketKredit.entries.map { it.name }),
            "wilayah" to Schema.enumeration(Wilayah.entries.map { it.name }),
            "kategori" to Schema.enumeration(KategoriKendaraan.entries.map { it.name }),
            "namaUnit" to Schema.string(description = "Vehicle model name if mentioned, e.g., Avanza, Pajero"),
            "otr" to Schema.double(description = "Vehicle OTR price in Indonesian Rupiah, e.g. 300000000 for 300 juta"),
            "tenorBulan" to Schema.integer(description = "Loan tenor in months (12, 24, 36, 48, 60, 72, or 84 for 1 to 7 years)"),
            "jenisAsuransi" to Schema.enumeration(JenisAsuransi.entries.map { it.name }),
            "bungaTahunan" to Schema.double(description = "Annual flat interest rate percent, e.g. 4.5"),
            "provisiPersen" to Schema.double(description = "Provision percentage, e.g. 1.0"),
            "admin" to Schema.double(description = "Admin fee in Rupiah, e.g. 2500000"),
            "tjhOption" to Schema.enumeration(TjhOption.entries.map { it.name }),
            "riders" to Schema.array(items = riderEnum, description = "Up to 3 SEOJK riders (FLOOD_WIND, EARTHQUAKE, SRCC, TERRORISM, PA_DRIVER, PA_PASSENGER)"),
            "asuransiLainManual" to Schema.double(description = "Optional extra manual annual insurance fee in Rupiah"),
            "metode" to Schema.enumeration(MetodePerhitungan.entries.map { it.name }),
            "dpPersen" to Schema.double(description = "Down payment percentage when metode is PERSEN, e.g. 20.0"),
            "tdpTarget" to Schema.double(description = "Target TDP in Rupiah when metode is TDP"),
            "angsuranTarget" to Schema.double(description = "Target monthly installment in Rupiah when metode is ANGSURAN"),
            "adminMasukPH" to Schema.boolean(description = "Capitalize admin into PH (only applies to PAKET_C)"),
            "provisiMasukPH" to Schema.boolean(description = "Capitalize provision fee into PH"),
            "asuransiMasukPH" to Schema.boolean(description = "Capitalize insurance into PH"),
            "pakaiADDB" to Schema.boolean(description = "true for ADDB (installment in arrears), false for ADDM (advance in TDP)")
        ),
        optionalProperties = listOf(
            "paket", "wilayah", "kategori", "namaUnit", "otr", "tenorBulan",
            "jenisAsuransi", "bungaTahunan", "provisiPersen", "admin",
            "tjhOption", "riders", "asuransiLainManual", "metode",
            "dpPersen", "tdpTarget", "angsuranTarget",
            "adminMasukPH", "provisiMasukPH", "asuransiMasukPH", "pakaiADDB"
        )
    )

    val interestSchema = Schema.obj(
        properties = mapOf(
            "mode" to Schema.enumeration(ConversionMode.entries.map { it.name }),
            "timing" to Schema.enumeration(InstallmentTiming.entries.map { it.name }),
            "rate" to Schema.double(description = "Annual interest rate percent, e.g., 4.5 or 10.25"),
            "tenorBulan" to Schema.integer(description = "Tenor in months, e.g., 36")
        ),
        optionalProperties = listOf("mode", "timing", "rate", "tenorBulan")
    )

    val insuranceSchema = Schema.obj(
        properties = mapOf(
            "kategori" to Schema.enumeration(KategoriKendaraan.entries.map { it.name }),
            "wilayah" to Schema.enumeration(Wilayah.entries.map { it.name }),
            "otr" to Schema.double(description = "Vehicle OTR price in Rupiah, e.g., 250000000"),
            "tjhOption" to Schema.enumeration(TjhOption.entries.map { it.name }),
            "riders" to Schema.array(items = riderEnum, description = "Up to 3 SEOJK riders"),
            "asuransiLainManual" to Schema.double(description = "Optional extra manual annual insurance fee in Rupiah"),
            "tenorTahun" to Schema.integer(description = "Insurance projection duration in years (1 to 8)")
        ),
        optionalProperties = listOf(
            "kategori", "wilayah", "otr", "tjhOption",
            "riders", "asuransiLainManual", "tenorTahun"
        )
    )

    return Schema.obj(
        properties = mapOf(
            "action" to Schema.enumeration(
                values = listOf("credit", "interest", "insurance", "chat"),
                description = "Which app calculator to run, or 'chat' for Q&A / missing required numbers"
            ),
            "transcript" to Schema.string(
                description = "Verbatim transcription of user speech when audio is supplied; empty for text prompts",
                nullable = true
            ),
            "reply" to Schema.string(
                description = "Short, friendly response in the user's language explaining what will be calculated or answering their question"
            ),
            "credit" to creditSchema,
            "interest" to interestSchema,
            "insurance" to insuranceSchema
        ),
        optionalProperties = listOf("transcript", "credit", "interest", "insurance")
    )
}

fun buildFormStateContext(
    activeFeature: AiTargetFeature,
    creditInput: CreditSimulationInput,
    interestInput: InterestConversionInput,
    insuranceInput: InsuranceProjectionInput,
    simulationSummary: String?
): String = buildString {
    appendLine("Active tab feature: ${activeFeature.name}")
    appendLine(
        "Current Simulasi Kredit form: paket=${creditInput.paket.name}, wilayah=${creditInput.wilayah.name}, " +
            "kategori=${creditInput.kategori.name}, unit='${creditInput.namaUnit}', otr=${creditInput.otrText.ifBlank { "0" }}, " +
            "tenorBulan=${creditInput.tenorBulan}, jenisAsuransi=${creditInput.jenisAsuransi.name}, " +
            "bunga=${creditInput.bungaText}%, provisi=${creditInput.provisiText}%, admin=${creditInput.adminText}, " +
            "tjh=${creditInput.tjhOption.name}, riders=${creditInput.selectedRiders.map { it.name }}, " +
            "asuransiLain=${creditInput.asuransiLainText}, metode=${creditInput.metode.name}, " +
            "dpPersen=${creditInput.dpPersenText}%, tdpTarget=${creditInput.tdpTargetText.ifBlank { "0" }}, " +
            "angsuranTarget=${creditInput.angsuranTargetText.ifBlank { "0" }}, " +
            "adminMasukPH=${creditInput.adminMasukPH}, provisiMasukPH=${creditInput.provisiMasukPH}, " +
            "asuransiMasukPH=${creditInput.asuransiMasukPH}, pakaiADDB=${creditInput.pakaiADDB}"
    )
    appendLine(
        "Current Konversi Bunga form: mode=${interestInput.mode.name}, timing=${interestInput.timing.name}, " +
            "rate=${interestInput.rateText.ifBlank { "0" }}%, tenorBulan=${interestInput.tenorBulanText}"
    )
    appendLine(
        "Current Asuransi Pro form: kategori=${insuranceInput.kategori.name}, wilayah=${insuranceInput.wilayah.name}, " +
            "otr=${insuranceInput.otrText.ifBlank { "0" }}, tjh=${insuranceInput.tjhOption.name}, " +
            "riders=${insuranceInput.selectedRiders.map { it.name }}, " +
            "asuransiLain=${insuranceInput.asuransiLainText}, tenorTahun=${insuranceInput.tenorTahun}"
    )
    if (!simulationSummary.isNullOrBlank()) {
        appendLine("Latest calculated summary:\n$simulationSummary")
    }
}

object AiCommandParser {

    fun parseAndExecute(
        jsonString: String,
        fallbackCreditInput: CreditSimulationInput = CreditSimulationInput(),
        fallbackInterestInput: InterestConversionInput = InterestConversionInput(),
        fallbackInsuranceInput: InsuranceProjectionInput = InsuranceProjectionInput(),
        languageCode: String = "id"
    ): AiParsedOutcome {
        val root = JSONObject(jsonString)
        val action = root.optString("action", "chat").lowercase(Locale.ROOT)
        val transcript = root.optStringOrNull("transcript")?.trim()?.takeIf { it.isNotEmpty() }
        val baseReply = root.optString("reply", "").trim()

        return when (action) {
            "credit" -> executeCredit(
                creditObj = root.optJSONObject("credit"),
                fallback = fallbackCreditInput,
                transcript = transcript,
                baseReply = baseReply,
                languageCode = languageCode
            )
            "interest" -> executeInterest(
                interestObj = root.optJSONObject("interest"),
                fallback = fallbackInterestInput,
                transcript = transcript,
                baseReply = baseReply,
                languageCode = languageCode
            )
            "insurance" -> executeInsurance(
                insObj = root.optJSONObject("insurance"),
                fallback = fallbackInsuranceInput,
                transcript = transcript,
                baseReply = baseReply,
                languageCode = languageCode
            )
            else -> AiParsedOutcome(
                transcript = transcript,
                replyText = baseReply.ifBlank {
                    if (languageCode == "en") "How can I help with your vehicle calculation?"
                    else "Ada yang bisa saya bantu hitung untuk kredit, bunga, atau asuransi?"
                },
                calculatedAction = null
            )
        }
    }

    private fun executeCredit(
        creditObj: JSONObject?,
        fallback: CreditSimulationInput,
        transcript: String?,
        baseReply: String,
        languageCode: String
    ): AiParsedOutcome {
        var merged = fallback
        if (creditObj != null) {
            val paket = creditObj.optEnum<PaketKredit>("paket") ?: merged.paket
            val wilayah = creditObj.optEnum<Wilayah>("wilayah") ?: merged.wilayah
            val kategori = creditObj.optEnum<KategoriKendaraan>("kategori") ?: merged.kategori
            val namaUnit = creditObj.optStringOrNull("namaUnit")?.trim() ?: merged.namaUnit
            val otrText = creditObj.optDoubleOrNull("otr")
                ?.takeIf { it > 0.0 }
                ?.roundToLong()?.toString()
                ?: merged.otrText

            val isSmartcash = paket == PaketKredit.SMARTCASH
            val rawTenor = creditObj.optIntOrNull("tenorBulan") ?: merged.tenorBulan
            val snappedTenor = if (isSmartcash) {
                12
            } else {
                snapCreditTenor(rawTenor)
            }

            val rawJenis = creditObj.optEnum<JenisAsuransi>("jenisAsuransi") ?: merged.jenisAsuransi
            val jenisAsuransi = if (isSmartcash && rawJenis == JenisAsuransi.KOMBINASI) {
                JenisAsuransi.ALL_RISK
            } else {
                rawJenis
            }
            val parsedBunga = creditObj.optDoubleOrNull("bungaTahunan")
                ?.takeIf { it >= 0.0 }
                ?.let(::formatDecimalClean)
            val parsedProvisi = creditObj.optDoubleOrNull("provisiPersen")
                ?.takeIf { it >= 0.0 }
                ?.let(::formatDecimalClean)
            val targetYear = (snappedTenor / 12).coerceIn(1, 7)
            val bungaText = if (isSmartcash) "0" else (parsedBunga ?: merged.bungaForYear(targetYear))
            val provisiText = parsedProvisi ?: merged.provisiForYear(targetYear)
            val bungaPerTenor = when {
                isSmartcash -> merged.bungaPerTenor
                parsedBunga != null && merged.bungaPerTenor.isNotEmpty() ->
                    merged.bungaPerTenor + (targetYear to parsedBunga)
                else -> merged.bungaPerTenor
            }
            val provisiPerTenor = when {
                parsedProvisi != null && merged.provisiPerTenor.isNotEmpty() ->
                    merged.provisiPerTenor + (targetYear to parsedProvisi)
                else -> merged.provisiPerTenor
            }
            val adminText = creditObj.optDoubleOrNull("admin")
                ?.takeIf { it >= 0.0 }
                ?.roundToLong()?.toString()
                ?: merged.adminText
            val tjhOption = creditObj.optEnum<TjhOption>("tjhOption") ?: merged.tjhOption
            val riders = creditObj.optRiderSet("riders") ?: merged.selectedRiders
            val asuransiLainText = creditObj.optDoubleOrNull("asuransiLainManual")
                ?.takeIf { it >= 0.0 }
                ?.roundToLong()?.toString()
                ?: merged.asuransiLainText

            val tdpTarget = creditObj.optDoubleOrNull("tdpTarget")?.takeIf { it > 0.0 }
            val angsuranTarget = creditObj.optDoubleOrNull("angsuranTarget")?.takeIf { it > 0.0 }
            val dpPersen = creditObj.optDoubleOrNull("dpPersen")?.takeIf { it >= 0.0 }

            val metode = creditObj.optEnum<MetodePerhitungan>("metode")
                ?: when {
                    tdpTarget != null -> MetodePerhitungan.TDP
                    angsuranTarget != null -> MetodePerhitungan.ANGSURAN
                    dpPersen != null -> MetodePerhitungan.PERSEN
                    else -> merged.metode
                }

            val dpPersenText = dpPersen?.let(::formatDecimalClean) ?: merged.dpPersenText
            val tdpTargetText = tdpTarget?.roundToLong()?.toString() ?: merged.tdpTargetText
            val angsuranTargetText = angsuranTarget?.roundToLong()?.toString() ?: merged.angsuranTargetText

            val adminMasukPH = if (paket == PaketKredit.PAKET_C) {
                creditObj.optBoolOrNull("adminMasukPH") ?: merged.adminMasukPH
            } else {
                false
            }
            val provisiMasukPH = creditObj.optBoolOrNull("provisiMasukPH") ?: merged.provisiMasukPH
            val asuransiMasukPH = if (isSmartcash) {
                false
            } else {
                creditObj.optBoolOrNull("asuransiMasukPH") ?: merged.asuransiMasukPH
            }
            val pakaiADDB = if (isSmartcash && snappedTenor == 12) {
                false
            } else {
                creditObj.optBoolOrNull("pakaiADDB") ?: merged.pakaiADDB
            }

            merged = merged.copy(
                paket = paket,
                wilayah = wilayah,
                kategori = kategori,
                namaUnit = namaUnit,
                otrText = otrText,
                tenorBulan = snappedTenor,
                jenisAsuransi = jenisAsuransi,
                bungaText = bungaText,
                provisiText = provisiText,
                bungaPerTenor = bungaPerTenor,
                provisiPerTenor = provisiPerTenor,
                adminText = adminText,
                tjhOption = tjhOption,
                selectedRiders = riders,
                asuransiLainText = asuransiLainText,
                metode = metode,
                dpPersenText = dpPersenText,
                tdpTargetText = tdpTargetText,
                angsuranTargetText = angsuranTargetText,
                adminMasukPH = adminMasukPH,
                provisiMasukPH = provisiMasukPH,
                asuransiMasukPH = asuransiMasukPH,
                pakaiADDB = pakaiADDB
            )
        }

        val otrVal = CreditCalculator.parseRupiah(merged.otrText)
        if (otrVal <= 0.0) {
            val askOtr = if (languageCode == "en") {
                "Please mention the vehicle OTR price so I can calculate the credit simulation."
            } else {
                "Mohon sebutkan harga OTR kendaraannya agar simulasi kredit bisa dihitung."
            }
            return AiParsedOutcome(
                transcript = transcript,
                replyText = baseReply.ifBlank { askOtr },
                calculatedAction = null
            )
        }

        val calcResult = CreditCalculator.calculate(merged).getOrElse { err ->
            return AiParsedOutcome(
                transcript = transcript,
                replyText = err.message ?: baseReply.ifBlank {
                    if (languageCode == "en") "Unable to calculate credit with those parameters."
                    else "Parameter simulasi kredit belum lengkap atau tidak valid."
                },
                calculatedAction = null
            )
        }

        val summaryReply = if (languageCode == "en") {
            "Credit simulation ready (${calcResult.tenorBulan} mo, ${calcResult.skemaPembayaranSingkat}): " +
                "Installment ${CreditCalculator.formatRupiah(calcResult.angsuranBulat.toDouble())}/mo, " +
                "TDP ${CreditCalculator.formatRupiah(calcResult.tdpBulat.toDouble())}."
        } else {
            "Simulasi kredit selesai (${calcResult.tenorBulan} bln, ${calcResult.skemaPembayaranSingkat}): " +
                "Angsuran ${CreditCalculator.formatRupiah(calcResult.angsuranBulat.toDouble())}/bln, " +
                "TDP ${CreditCalculator.formatRupiah(calcResult.tdpBulat.toDouble())}."
        }

        return AiParsedOutcome(
            transcript = transcript,
            replyText = summaryReply,
            calculatedAction = AiCalculationAction.Credit(merged, calcResult)
        )
    }

    private fun executeInterest(
        interestObj: JSONObject?,
        fallback: InterestConversionInput,
        transcript: String?,
        baseReply: String,
        languageCode: String
    ): AiParsedOutcome {
        var merged = fallback
        if (interestObj != null) {
            val mode = interestObj.optEnum<ConversionMode>("mode") ?: merged.mode
            val timing = interestObj.optEnum<InstallmentTiming>("timing") ?: merged.timing
            val rateText = interestObj.optDoubleOrNull("rate")
                ?.takeIf { it >= 0.0 }
                ?.let(::formatDecimalClean)
                ?: merged.rateText
            val tenorBulanText = interestObj.optIntOrNull("tenorBulan")
                ?.takeIf { it > 0 }
                ?.toString()
                ?: merged.tenorBulanText

            merged = merged.copy(
                mode = mode,
                timing = timing,
                rateText = rateText,
                tenorBulanText = tenorBulanText
            )
        }

        val calcResult = InterestConverter.convert(merged).getOrElse { err ->
            return AiParsedOutcome(
                transcript = transcript,
                replyText = baseReply.ifBlank {
                    err.message ?: if (languageCode == "en") {
                        "Please provide both the interest rate and tenor in months."
                    } else {
                        "Mohon sebutkan nilai bunga (%) dan tenor dalam bulan."
                    }
                },
                calculatedAction = null
            )
        }

        val outType = if (calcResult.mode == ConversionMode.FLAT_TO_EFF) {
            if (languageCode == "en") "Effective" else "Efektif"
        } else {
            "Flat"
        }
        val inType = if (calcResult.mode == ConversionMode.FLAT_TO_EFF) "Flat" else {
            if (languageCode == "en") "Effective" else "Efektif"
        }
        val summaryReply = if (languageCode == "en") {
            "Converted $inType ${InterestConverter.formatRate4(calcResult.inputRateAnnual)} " +
                "(${calcResult.tenorBulan} mo, ${calcResult.timing.shortLabel}) to " +
                "$outType ${InterestConverter.formatRate4(calcResult.outputRateAnnual)} per year."
        } else {
            "Hasil konversi $inType ${InterestConverter.formatRate4(calcResult.inputRateAnnual)} " +
                "(${calcResult.tenorBulan} bln, ${calcResult.timing.shortLabel}): " +
                "Bunga $outType ${InterestConverter.formatRate4(calcResult.outputRateAnnual)} per tahun."
        }

        return AiParsedOutcome(
            transcript = transcript,
            replyText = summaryReply,
            calculatedAction = AiCalculationAction.Interest(merged, calcResult)
        )
    }

    private fun executeInsurance(
        insObj: JSONObject?,
        fallback: InsuranceProjectionInput,
        transcript: String?,
        baseReply: String,
        languageCode: String
    ): AiParsedOutcome {
        var merged = fallback
        if (insObj != null) {
            val kategori = insObj.optEnum<KategoriKendaraan>("kategori") ?: merged.kategori
            val wilayah = insObj.optEnum<Wilayah>("wilayah") ?: merged.wilayah
            val otrText = insObj.optDoubleOrNull("otr")
                ?.takeIf { it > 0.0 }
                ?.roundToLong()?.toString()
                ?: merged.otrText
            val tjhOption = insObj.optEnum<TjhOption>("tjhOption") ?: merged.tjhOption
            val riders = insObj.optRiderSet("riders") ?: merged.selectedRiders
            val asuransiLainText = insObj.optDoubleOrNull("asuransiLainManual")
                ?.takeIf { it >= 0.0 }
                ?.roundToLong()?.toString()
                ?: merged.asuransiLainText
            val tenorTahun = insObj.optIntOrNull("tenorTahun")?.coerceIn(1, 8) ?: merged.tenorTahun

            merged = merged.copy(
                kategori = kategori,
                wilayah = wilayah,
                otrText = otrText,
                tjhOption = tjhOption,
                selectedRiders = riders,
                asuransiLainText = asuransiLainText,
                tenorTahun = tenorTahun
            )
        }

        val otrVal = CreditCalculator.parseRupiah(merged.otrText)
        if (otrVal <= 0.0) {
            val askOtr = if (languageCode == "en") {
                "Please mention the vehicle OTR price to calculate the insurance projection."
            } else {
                "Mohon sebutkan harga OTR kendaraannya untuk menghitung proyeksi asuransi."
            }
            return AiParsedOutcome(
                transcript = transcript,
                replyText = baseReply.ifBlank { askOtr },
                calculatedAction = null
            )
        }

        val calcResult = InsuranceProjectionCalculator.calculate(merged).getOrElse { err ->
            return AiParsedOutcome(
                transcript = transcript,
                replyText = err.message ?: baseReply,
                calculatedAction = null
            )
        }

        val summaryReply = if (languageCode == "en") {
            "${calcResult.tenorTahun}-year insurance projection for ${calcResult.input.wilayah.shortLabel}: " +
                "Total All Risk ${CreditCalculator.formatRupiah(calcResult.totalAllRisk)}, " +
                "Total TLO ${CreditCalculator.formatRupiah(calcResult.totalTlo)}."
        } else {
            "Proyeksi asuransi ${calcResult.tenorTahun} tahun (${calcResult.input.wilayah.shortLabel}): " +
                "Total All Risk ${CreditCalculator.formatRupiah(calcResult.totalAllRisk)}, " +
                "Total TLO ${CreditCalculator.formatRupiah(calcResult.totalTlo)}."
        }

        return AiParsedOutcome(
            transcript = transcript,
            replyText = summaryReply,
            calculatedAction = AiCalculationAction.Insurance(merged, calcResult)
        )
    }

    private fun snapCreditTenor(raw: Int): Int {
        if (raw <= 0) return 12
        return VALID_CREDIT_TENORS.minByOrNull { abs(it - raw) } ?: 12
    }

    private fun formatDecimalClean(value: Double): String {
        val roundedLong = value.roundToLong()
        return if (abs(value - roundedLong.toDouble()) < 1e-6) {
            roundedLong.toString()
        } else {
            String.format(Locale.US, "%.4f", value)
                .trimEnd('0')
                .trimEnd('.')
        }
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key, "").takeIf { it.isNotBlank() && it != "null" }
    }

    private fun JSONObject.optDoubleOrNull(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val value = optDouble(key, Double.NaN)
        return value.takeUnless { it.isNaN() || it.isInfinite() }
    }

    private fun JSONObject.optIntOrNull(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        return runCatching { getInt(key) }.getOrNull()
    }

    private fun JSONObject.optBoolOrNull(key: String): Boolean? {
        if (!has(key) || isNull(key)) return null
        return runCatching { getBoolean(key) }.getOrNull()
    }

    private inline fun <reified T : Enum<T>> JSONObject.optEnum(key: String): T? {
        val raw = optStringOrNull(key) ?: return null
        return enumValues<T>().firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
    }

    private fun JSONObject.optRiderSet(key: String): Set<InsuranceRider>? {
        if (!has(key) || isNull(key)) return null
        val array = optJSONArray(key) ?: return null
        val result = linkedSetOf<InsuranceRider>()
        for (i in 0 until array.length()) {
            val raw = array.optString(i, "").trim()
            val match = InsuranceRider.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
            if (match != null) {
                result.add(match)
                if (result.size >= MAX_INSURANCE_RIDERS) break
            }
        }
        return result
    }
}
