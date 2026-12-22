package com.example.data.repository

import com.example.data.model.Asset
import com.example.data.model.AssetCategory
import com.example.data.model.AssetCondition
import com.example.data.model.AssetStatus
import com.example.data.model.CheckFrequency
import com.example.data.model.CheckInLog
import com.example.data.model.CheckOutcome
import com.example.data.model.CurrencyOption
import com.example.data.model.UserProfile
import com.example.data.model.ValuationEntry
import com.example.data.model.ValuationSource
import com.example.data.util.Formatters
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AssetRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your vault.")
        if (expectedUserId != null && expectedUserId != uid) {
            throw IllegalStateException("Signed-in account changed; please try again.")
        }
        return uid
    }

    private fun usersDoc(userId: String) = db.collection("users").document(userId)
    private fun assetsCol(userId: String) = usersDoc(userId).collection("assets")
    private fun checkInsCol(userId: String) = usersDoc(userId).collection("check_ins")
    private fun valuationsCol(userId: String) = usersDoc(userId).collection("valuations")

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            usersDoc(uid).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeAssets(userId: String): Flow<List<Asset>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/assets"
        emitAll(
            assetsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Asset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeCheckIns(userId: String): Flow<List<CheckInLog>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/check_ins"
        emitAll(
            checkInsCol(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(150)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CheckInLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeValuations(userId: String): Flow<List<ValuationEntry>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/valuations"
        emitAll(
            valuationsCol(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ValuationEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = usersDoc(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Asset Owner" }.take(100)
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "currencyCode" to CurrencyOption.USD.code,
                        "dailyGoalPercent" to 100L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        userId: String,
        displayName: String,
        currency: CurrencyOption,
        dailyGoalPercent: Int
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeName = displayName.trim().ifBlank { "Asset Owner" }.take(100)
            val safeGoal = dailyGoalPercent.coerceIn(10, 100).toLong()
            usersDoc(uid).update(
                mapOf(
                    "displayName" to safeName,
                    "currencyCode" to currency.code,
                    "dailyGoalPercent" to safeGoal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createAsset(
        userId: String,
        name: String,
        brand: String,
        model: String,
        serialNumber: String,
        category: AssetCategory,
        location: String,
        purchasePrice: Double,
        currentValue: Double,
        annualDepreciationPct: Double,
        purchaseDateMillis: Long,
        warrantyExpiryMillis: Long?,
        condition: AssetCondition,
        status: AssetStatus,
        checkFrequency: CheckFrequency,
        notes: String,
        localPhotoUri: String
    ): Result<String> {
        val path = "users/$userId/assets"
        return try {
            val uid = requireUserId(userId)
            val trimmedName = name.trim().take(120)
            require(trimmedName.isNotEmpty()) { "Asset name is required." }
            val safePurchase = purchasePrice.coerceIn(0.0, 100_000_000.0)
            val safeCurrent = currentValue.coerceIn(0.0, 100_000_000.0)
            val safeDep = annualDepreciationPct.coerceIn(0.0, 95.0)
            val safePurchaseDate = purchaseDateMillis.coerceIn(0L, 4_102_444_800_000L)
            val safeWarranty = warrantyExpiryMillis?.takeIf { it > 0L }?.coerceIn(0L, 4_102_444_800_000L)

            val docRef = assetsCol(uid).document()
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "name" to trimmedName,
                "brand" to brand.trim().take(80),
                "model" to model.trim().take(80),
                "serialNumber" to serialNumber.trim().take(100),
                "category" to category.name,
                "location" to location.trim().take(100),
                "purchasePrice" to safePurchase,
                "currentValue" to safeCurrent,
                "annualDepreciationPct" to safeDep,
                "purchaseDateMillis" to safePurchaseDate,
                "warrantyExpiryMillis" to safeWarranty,
                "condition" to condition.name,
                "status" to status.name,
                "checkFrequency" to checkFrequency.name,
                "notes" to notes.trim().take(1000),
                "localPhotoUri" to localPhotoUri.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()

            // Create initial valuation entry so trend charts start immediately
            val valPayload = mapOf(
                "userId" to uid,
                "assetId" to docRef.id,
                "assetName" to trimmedName,
                "value" to safeCurrent,
                "previousValue" to safePurchase,
                "source" to ValuationSource.INITIAL.name,
                "recordedDateKey" to Formatters.todayDateKey(),
                "note" to "Initial baseline value",
                "createdAt" to FieldValue.serverTimestamp()
            )
            valuationsCol(uid).document().set(valPayload).await()

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAsset(
        userId: String,
        asset: Asset,
        name: String,
        brand: String,
        model: String,
        serialNumber: String,
        category: AssetCategory,
        location: String,
        purchasePrice: Double,
        currentValue: Double,
        annualDepreciationPct: Double,
        purchaseDateMillis: Long,
        warrantyExpiryMillis: Long?,
        condition: AssetCondition,
        status: AssetStatus,
        checkFrequency: CheckFrequency,
        notes: String,
        localPhotoUri: String
    ): Result<Unit> {
        val path = "users/$userId/assets/${asset.id}"
        return try {
            val uid = requireUserId(userId)
            require(asset.id.isNotBlank()) { "Asset ID missing." }
            val trimmedName = name.trim().take(120)
            require(trimmedName.isNotEmpty()) { "Asset name is required." }
            val safePurchase = purchasePrice.coerceIn(0.0, 100_000_000.0)
            val safeCurrent = currentValue.coerceIn(0.0, 100_000_000.0)
            val safeDep = annualDepreciationPct.coerceIn(0.0, 95.0)
            val safePurchaseDate = purchaseDateMillis.coerceIn(0L, 4_102_444_800_000L)
            val safeWarranty = warrantyExpiryMillis?.takeIf { it > 0L }?.coerceIn(0L, 4_102_444_800_000L)

            val updates = mutableMapOf<String, Any?>(
                "name" to trimmedName,
                "brand" to brand.trim().take(80),
                "model" to model.trim().take(80),
                "serialNumber" to serialNumber.trim().take(100),
                "category" to category.name,
                "location" to location.trim().take(100),
                "purchasePrice" to safePurchase,
                "currentValue" to safeCurrent,
                "annualDepreciationPct" to safeDep,
                "purchaseDateMillis" to safePurchaseDate,
                "condition" to condition.name,
                "status" to status.name,
                "checkFrequency" to checkFrequency.name,
                "notes" to notes.trim().take(1000),
                "localPhotoUri" to localPhotoUri.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (safeWarranty != null) {
                updates["warrantyExpiryMillis"] = safeWarranty
            } else if (asset.warrantyExpiryMillis != null) {
                updates["warrantyExpiryMillis"] = FieldValue.delete()
            }

            assetsCol(uid).document(asset.id).update(updates).await()

            if (kotlin.math.abs(safeCurrent - asset.currentValue) >= 0.01) {
                valuationsCol(uid).document().set(
                    mapOf(
                        "userId" to uid,
                        "assetId" to asset.id,
                        "assetName" to trimmedName,
                        "value" to safeCurrent,
                        "previousValue" to asset.currentValue,
                        "source" to ValuationSource.MANUAL.name,
                        "recordedDateKey" to Formatters.todayDateKey(),
                        "note" to "Updated while editing asset",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun logCheckIn(
        userId: String,
        asset: Asset,
        outcome: CheckOutcome,
        condition: AssetCondition,
        location: String,
        note: String
    ): Result<Unit> {
        val path = "users/$userId/check_ins"
        return try {
            val uid = requireUserId(userId)
            require(asset.id.isNotBlank()) { "Asset ID missing." }
            val dateKey = Formatters.todayDateKey()
            val safeLocation = location.trim().ifBlank { asset.location }.take(100)
            val safeNote = note.trim().take(500)
            val nextStatus = when (outcome) {
                CheckOutcome.MISSING -> AssetStatus.MISSING
                CheckOutcome.ISSUE -> if (asset.statusEnum == AssetStatus.ACTIVE) AssetStatus.IN_REPAIR else asset.statusEnum
                CheckOutcome.OK -> if (asset.statusEnum == AssetStatus.MISSING || asset.statusEnum == AssetStatus.IN_REPAIR) AssetStatus.ACTIVE else asset.statusEnum
            }

            val batch = db.batch()
            val assetRef = assetsCol(uid).document(asset.id)
            batch.update(
                assetRef,
                mapOf(
                    "lastCheckedDateKey" to dateKey,
                    "lastCheckStatus" to outcome.name,
                    "lastCheckedAt" to FieldValue.serverTimestamp(),
                    "condition" to condition.name,
                    "location" to safeLocation,
                    "status" to nextStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val logRef = checkInsCol(uid).document()
            batch.set(
                logRef,
                mapOf(
                    "userId" to uid,
                    "assetId" to asset.id,
                    "assetName" to asset.name.take(120),
                    "dateKey" to dateKey,
                    "outcome" to outcome.name,
                    "condition" to condition.name,
                    "location" to safeLocation,
                    "note" to safeNote,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordValuation(
        userId: String,
        asset: Asset,
        newValue: Double,
        annualDepreciationPct: Double,
        source: ValuationSource,
        note: String
    ): Result<Unit> {
        val path = "users/$userId/valuations"
        return try {
            val uid = requireUserId(userId)
            require(asset.id.isNotBlank()) { "Asset ID missing." }
            val safeNew = newValue.coerceIn(0.0, 100_000_000.0)
            val safeDep = annualDepreciationPct.coerceIn(0.0, 95.0)
            val safeNote = note.trim().take(300)

            val batch = db.batch()
            val assetRef = assetsCol(uid).document(asset.id)
            batch.update(
                assetRef,
                mapOf(
                    "currentValue" to safeNew,
                    "annualDepreciationPct" to safeDep,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val valRef = valuationsCol(uid).document()
            batch.set(
                valRef,
                mapOf(
                    "userId" to uid,
                    "assetId" to asset.id,
                    "assetName" to asset.name.take(120),
                    "value" to safeNew,
                    "previousValue" to asset.currentValue,
                    "source" to source.name,
                    "recordedDateKey" to Formatters.todayDateKey(),
                    "note" to safeNote,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAsset(userId: String, assetId: String): Result<Unit> {
        val path = "users/$userId/assets/$assetId"
        return try {
            val uid = requireUserId(userId)
            require(assetId.isNotBlank()) { "Asset ID missing." }
            assetsCol(uid).document(assetId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            deleteCollectionInChunks(checkInsCol(uid), "users/$uid/check_ins")
            deleteCollectionInChunks(valuationsCol(uid), "users/$uid/valuations")
            deleteCollectionInChunks(assetsCol(uid), "users/$uid/assets")
            usersDoc(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteCollectionInChunks(
        col: com.google.firebase.firestore.CollectionReference,
        path: String
    ) {
        try {
            val snapshot = col.get().await()
            val refs = snapshot.documents.map { it.reference }
            refs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    private fun logStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
