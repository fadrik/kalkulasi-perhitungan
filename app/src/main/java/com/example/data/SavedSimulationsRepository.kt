package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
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
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = Firebase.auth
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class SavedSimulation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val note: String? = null,
    val paket: String = PaketKredit.PAKET_A.name,
    val wilayah: String = Wilayah.WILAYAH_3.name,
    val kategori: String = KategoriKendaraan.LCV.name,
    val namaUnit: String = "",
    val otrText: String = "",
    val tenorBulan: Long = 12L,
    val jenisAsuransi: String = JenisAsuransi.TLO.name,
    val bungaText: String = "0",
    val provisiText: String = "0",
    val bungaPerTenor: Map<String, String> = emptyMap(),
    val provisiPerTenor: Map<String, String> = emptyMap(),
    val adminText: String = "0",
    val tjhOption: String = TjhOption.NONE.name,
    val riders: List<String> = emptyList(),
    val asuransiLainText: String = "0",
    val metode: String = MetodePerhitungan.PERSEN.name,
    val dpPersenText: String = "20",
    val tdpTargetText: String = "",
    val angsuranTargetText: String = "",
    val adminMasukPH: Boolean = false,
    val provisiMasukPH: Boolean = false,
    val asuransiMasukPH: Boolean = false,
    val pakaiADDB: Boolean = false,
    val angsuranBulat: Long = 0L,
    val tdpBulat: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreditSimulationInput(): CreditSimulationInput {
        val parsedRiders = riders.mapNotNull { raw ->
            InsuranceRider.entries.firstOrNull { it.name == raw }
        }.distinct().take(MAX_INSURANCE_RIDERS).toSet()

        val bungaMap = bungaPerTenor.mapNotNull { (k, v) ->
            k.toIntOrNull()?.let { year -> year to v }
        }.toMap()
        val provisiMap = provisiPerTenor.mapNotNull { (k, v) ->
            k.toIntOrNull()?.let { year -> year to v }
        }.toMap()

        return CreditSimulationInput(
            paket = enumSafe(paket, PaketKredit.PAKET_A),
            wilayah = enumSafe(wilayah, Wilayah.WILAYAH_3),
            kategori = enumSafe(kategori, KategoriKendaraan.LCV),
            namaUnit = namaUnit,
            otrText = otrText,
            tenorBulan = tenorBulan.toInt().coerceIn(12, 84),
            jenisAsuransi = enumSafe(jenisAsuransi, JenisAsuransi.TLO),
            bungaText = bungaText,
            provisiText = provisiText,
            bungaPerTenor = bungaMap,
            provisiPerTenor = provisiMap,
            adminText = adminText,
            tjhOption = enumSafe(tjhOption, TjhOption.NONE),
            selectedRiders = parsedRiders,
            asuransiLainText = asuransiLainText,
            metode = enumSafe(metode, MetodePerhitungan.PERSEN),
            dpPersenText = dpPersenText,
            tdpTargetText = tdpTargetText,
            angsuranTargetText = angsuranTargetText,
            adminMasukPH = adminMasukPH,
            provisiMasukPH = provisiMasukPH,
            asuransiMasukPH = asuransiMasukPH,
            pakaiADDB = pakaiADDB
        )
    }

    private inline fun <reified T : Enum<T>> enumSafe(raw: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == raw } ?: default
}

class SavedSimulationsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeSavedSimulations(userId: String): Flow<List<SavedSimulation>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch; refusing cross-user query." }
        val path = "users/$uid/saved_simulations"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("saved_simulations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedSimulation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveSimulation(
        userId: String,
        title: String,
        note: String?,
        result: CreditSimulationResult
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_simulations"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val trimmedTitle = title.trim().take(120)
            require(trimmedTitle.isNotEmpty()) { "Judul simulasi tidak boleh kosong." }
            val trimmedNote = note?.trim()?.take(300)?.takeIf { it.isNotEmpty() }

            val input = result.input
            val safeOtr = input.otrText.trim().take(40)
            require(safeOtr.isNotEmpty()) { "Harga OTR wajib diisi sebelum menyimpan." }

            val docRef = db.collection("users")
                .document(uid)
                .collection("saved_simulations")
                .document()
            docPath = docRef.path

            val bungaMap = input.bungaPerTenor.entries.take(7)
                .associate { (k, v) -> k.toString() to v.take(20) }
            val provisiMap = input.provisiPerTenor.entries.take(7)
                .associate { (k, v) -> k.toString() to v.take(20) }
            val riderNames = input.selectedRiders
                .sortedBy { it.ordinal }
                .take(MAX_INSURANCE_RIDERS)
                .map { it.name }

            @Suppress("UNCHECKED_CAST")
            val payload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "title" to trimmedTitle,
                "note" to trimmedNote,
                "paket" to input.paket.name,
                "wilayah" to input.wilayah.name,
                "kategori" to input.kategori.name,
                "namaUnit" to input.namaUnit.trim().take(120),
                "otrText" to safeOtr,
                "tenorBulan" to result.tenorBulan.coerceIn(12, 84).toLong(),
                "jenisAsuransi" to input.jenisAsuransi.name,
                "bungaText" to input.bungaText.take(20),
                "provisiText" to input.provisiText.take(20),
                "bungaPerTenor" to bungaMap.takeIf { it.isNotEmpty() },
                "provisiPerTenor" to provisiMap.takeIf { it.isNotEmpty() },
                "adminText" to input.adminText.take(30),
                "tjhOption" to input.tjhOption.name,
                "riders" to riderNames,
                "asuransiLainText" to input.asuransiLainText.take(30),
                "metode" to input.metode.name,
                "dpPersenText" to input.dpPersenText.take(20),
                "tdpTargetText" to input.tdpTargetText.take(30),
                "angsuranTargetText" to input.angsuranTargetText.take(30),
                "adminMasukPH" to input.adminMasukPH,
                "provisiMasukPH" to input.provisiMasukPH,
                "asuransiMasukPH" to input.asuransiMasukPH,
                "pakaiADDB" to input.pakaiADDB,
                "angsuranBulat" to result.angsuranBulat.coerceAtLeast(0L),
                "tdpBulat" to result.tdpBulat.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSimulationMeta(
        userId: String,
        simulationId: String,
        title: String,
        note: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_simulations/$simulationId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(simulationId.isNotBlank()) { "ID simulasi tidak valid." }
            val trimmedTitle = title.trim().take(120)
            require(trimmedTitle.isNotEmpty()) { "Judul simulasi tidak boleh kosong." }
            val normalizedNote = note?.trim().orEmpty().take(300)

            val docRef = db.collection("users")
                .document(uid)
                .collection("saved_simulations")
                .document(simulationId)
            docPath = docRef.path

            docRef.update(
                mapOf(
                    "title" to trimmedTitle,
                    "note" to normalizedNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSimulation(userId: String, simulationId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_simulations/$simulationId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            require(simulationId.isNotBlank()) { "ID simulasi tidak valid." }

            val docRef = db.collection("users")
                .document(uid)
                .collection("saved_simulations")
                .document(simulationId)
            docPath = docRef.path

            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
