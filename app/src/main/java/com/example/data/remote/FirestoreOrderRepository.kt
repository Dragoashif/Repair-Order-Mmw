package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.backup.OrderBackupManager
import com.example.model.DEFAULT_NUT_BOLT_WASHER_NO_SIZES
import com.example.model.DEFAULT_SCREW_INCH_SIZES
import com.example.model.DEFAULT_VENDOR_CATEGORIES
import com.example.model.FollowUpStatus
import com.example.model.JobType
import com.example.model.LumpSumReceiptMode
import com.example.model.MaterialItem
import com.example.model.MaterialStage
import com.example.model.PolicyType
import com.example.model.RepairOrder
import com.example.model.SurveyStage
import com.example.model.TaskProgressStatus
import com.example.model.UNCATEGORIZED_CATEGORY
import com.example.model.VendorCatalogState
import com.example.model.VendorProfile
import com.example.domain.calculator.roundCurrency
import com.example.model.WorkStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class FirestoreOrdersSnapshot(
    val orders: List<RepairOrder>,
    val hasPendingWrites: Boolean,
    val isFromCache: Boolean
)

class FirestoreOrderRepository(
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

    fun observeOrders(userId: String): Flow<List<RepairOrder>> =
        observeOrdersWithMetadata(userId).map { it.orders }

    fun observeOrdersWithMetadata(userId: String): Flow<FirestoreOrdersSnapshot> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/repairOrders"
        emitAll(
            db.collection("users").document(uid).collection("repairOrders")
                .orderBy("createdAtMillis", Query.Direction.DESCENDING)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    val list = snapshot.documents.mapNotNull(::documentToRepairOrder)
                    FirestoreOrdersSnapshot(
                        orders = list,
                        hasPendingWrites = snapshot.metadata.hasPendingWrites(),
                        isFromCache = snapshot.metadata.isFromCache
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

    private fun documentToRepairOrder(doc: DocumentSnapshot): RepairOrder? {
        val parsed = doc.toObject(
            RepairOrder::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        ) ?: return null
        val rawIsLumpSum = doc.getBoolean("isLumpSumDeal")
            ?: doc.getBoolean("lumpSumDeal")
            ?: parsed.isLumpSumDeal
        val rawLumpSumAmount = (doc.get("lumpSumAmount") as? Number)?.toDouble()
            ?: parsed.lumpSumAmount
        val rawMode = doc.getString("lumpSumReceiptMode") ?: parsed.lumpSumReceiptMode
        return parsed.copy(
            isLumpSumDeal = rawIsLumpSum,
            lumpSumAmount = roundCurrency(rawLumpSumAmount.coerceAtLeast(0.0)),
            lumpSumReceiptMode = LumpSumReceiptMode.fromValue(rawMode).name
        )
    }

    fun observeDeletedTombstones(userId: String): Flow<Map<String, Long>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/deletedOrders"
        emitAll(
            db.collection("users").document(uid).collection("deletedOrders")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    snapshot.documents.associate { doc ->
                        val oid = (doc.getString("orderId") ?: doc.id)
                        OrderBackupManager.sanitizeDocId(oid) to (doc.getLong("deletedAtMillis") ?: 0L)
                    }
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
                    emit(emptyMap())
                }
        )
    }

    suspend fun saveOrder(userId: String, order: RepairOrder): Result<Unit> {
        val safeId = OrderBackupManager.sanitizeDocId(order.id)
        var docPath = "users/$userId/repairOrders/$safeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection("users").document(uid).collection("repairOrders").document(safeId)
            docPath = docRef.path

            val alreadyExists = if (order.createdAt != null) {
                true
            } else {
                try {
                    docRef.get().await().exists()
                } catch (_: Exception) {
                    runCatching { docRef.get(Source.CACHE).await().exists() }.getOrDefault(false)
                }
            }

            if (alreadyExists) {
                docRef.update(buildUpdatePayload(order)).await()
            } else {
                docRef.set(buildCreatePayload(uid, order)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun importOrders(userId: String, orders: List<RepairOrder>): Result<Int> {
        return try {
            var count = 0
            for (order in orders) {
                clearDeletedTombstone(userId, order.id)
                val res = saveOrder(userId, order)
                if (res.isSuccess) {
                    count++
                } else {
                    return Result.failure(res.exceptionOrNull() ?: Exception("Failed importing order ${order.orderNo}"))
                }
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncLocalOrdersIfNeeded(
        userId: String,
        localOrders: List<RepairOrder>,
        localTombstones: Map<String, Long> = emptyMap(),
        pendingUploadIds: Set<String> = emptySet()
    ): Result<Pair<Int, Map<String, Long>>> {
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user sync." }
            val existingSnaps = db.collection("users").document(uid).collection("repairOrders")
                .get().await()
            val remoteUpdatedMap = existingSnaps.documents.associate { doc ->
                doc.id to (doc.getLong("updatedAtMillis") ?: 0L)
            }

            val tombSnaps = db.collection("users").document(uid).collection("deletedOrders")
                .get().await()
            val cloudTombstones = tombSnaps.documents.associate { doc ->
                OrderBackupManager.sanitizeDocId(doc.getString("orderId") ?: doc.id) to
                    (doc.getLong("deletedAtMillis") ?: 0L)
            }

            // Merge cloud & local tombstones; push any missing local tombstones to cloud and delete remote doc
            val mergedTombstones = LinkedHashMap<String, Long>(cloudTombstones)
            for ((rawId, localDelTs) in localTombstones) {
                val safeDel = OrderBackupManager.sanitizeDocId(rawId)
                val existingCloudTs = cloudTombstones[safeDel]
                val effectiveTs = maxOf(existingCloudTs ?: 0L, localDelTs)
                mergedTombstones[safeDel] = effectiveTs
                if (existingCloudTs == null || remoteUpdatedMap.containsKey(safeDel)) {
                    runCatching { deleteOrder(uid, safeDel, effectiveTs) }
                }
            }
            // Also delete remote orders if a cloud tombstone timestamp >= remote updatedAtMillis
            for ((safeDel, tombTs) in cloudTombstones) {
                val remoteUpd = remoteUpdatedMap[safeDel]
                if (remoteUpd != null && remoteUpd <= tombTs) {
                    runCatching {
                        db.collection("users").document(uid).collection("repairOrders").document(safeDel)
                            .delete().await()
                    }
                }
            }

            var syncedCount = 0
            for (local in localOrders) {
                val safeId = OrderBackupManager.sanitizeDocId(local.id)
                val deletedTs = mergedTombstones[safeId]
                if (deletedTs != null && local.updatedAtMillis <= deletedTs) {
                    continue
                }
                val remoteMillis = remoteUpdatedMap[safeId]
                val isGenuineLocalOrQueued = local.userId.isBlank() || safeId in pendingUploadIds
                val shouldUpload = when {
                    remoteMillis == null -> isGenuineLocalOrQueued
                    else -> isGenuineLocalOrQueued && local.updatedAtMillis > remoteMillis
                }
                if (shouldUpload) {
                    if (deletedTs != null) {
                        clearDeletedTombstone(uid, safeId)
                    }
                    val res = saveOrder(uid, local.copy(userId = uid))
                    if (res.isSuccess) syncedCount++
                }
            }
            Result.success(syncedCount to mergedTombstones)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(
        userId: String,
        orderId: String,
        deletedAtMillis: Long = System.currentTimeMillis()
    ): Result<Unit> {
        val safeId = OrderBackupManager.sanitizeDocId(orderId)
        var docPath = "users/$userId/repairOrders/$safeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            val userDoc = db.collection("users").document(uid)
            val orderRef = userDoc.collection("repairOrders").document(safeId)
            val tombRef = userDoc.collection("deletedOrders").document(safeId)
            docPath = orderRef.path

            val tombExists = runCatching { tombRef.get().await().exists() }.getOrDefault(false)
            val batch = db.batch()
            batch.delete(orderRef)
            if (tombExists) {
                batch.update(
                    tombRef,
                    mapOf(
                        "deletedAtMillis" to deletedAtMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    tombRef,
                    mapOf(
                        "userId" to uid,
                        "orderId" to safeId,
                        "deletedAtMillis" to deletedAtMillis,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearDeletedTombstone(userId: String, orderId: String): Result<Unit> {
        val safeId = OrderBackupManager.sanitizeDocId(orderId)
        var docPath = "users/$userId/deletedOrders/$safeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val tombRef = db.collection("users").document(uid).collection("deletedOrders").document(safeId)
            docPath = tombRef.path
            tombRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun buildCreatePayload(uid: String, order: RepairOrder): Map<String, Any> {
        val nowMillis = System.currentTimeMillis()
        val createdMillis = if (order.createdAtMillis > 0L) order.createdAtMillis else nowMillis
        val updatedMillis = maxOf(nowMillis, order.updatedAtMillis)
        return buildMutableFields(order, updatedMillis) + mapOf(
            "userId" to uid,
            "createdAtMillis" to createdMillis,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun buildUpdatePayload(order: RepairOrder): Map<String, Any> {
        val updatedMillis = maxOf(System.currentTimeMillis(), order.updatedAtMillis)
        return buildMutableFields(order, updatedMillis) + mapOf(
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun buildMutableFields(order: RepairOrder, updatedMillis: Long): Map<String, Any> {
        return mapOf(
            "orderNo" to order.orderNo.take(64),
            "date" to order.date.take(32),
            "customerName" to order.customerName.take(200),
            "phone" to order.phone.take(40),
            "address" to order.address.take(500),
            "vehicleRegNo" to order.vehicleRegNo.take(64),
            "jobType" to JobType.fromLabel(order.jobType).label,
            "policyType" to PolicyType.fromLabel(order.policyType).label,
            "insuranceCompany" to order.insuranceCompany.take(150),
            "claimRefNo" to order.claimRefNo.take(128),
            "policyNumber" to order.policyNumber.take(128),
            "policyExpiryDate" to order.policyExpiryDate.take(32),
            "surveyorName" to order.surveyorName.take(150),
            "surveyorPhone" to order.surveyorPhone.take(40),
            "surveyStage" to SurveyStage.fromLabel(order.surveyStage).label,
            "chassisNo" to order.chassisNo.take(128),
            "engineNo" to order.engineNo.take(128),
            "carModel" to order.carModel.take(128),
            "colour" to order.colour.take(64),
            "kmsDriven" to order.kmsDriven.take(32),
            "entryDate" to order.entryDate.take(32),
            "exitDate" to order.exitDate.take(32),
            "workStatus" to WorkStatus.fromLabel(order.workStatus).label,
            "followUpDate" to order.followUpDate.take(32),
            "followUpStatus" to FollowUpStatus.fromLabel(order.followUpStatus).label,
            "followUpNotes" to order.followUpNotes.take(500),
            "lastContactedDate" to order.lastContactedDate.take(32),
            "pinned" to order.pinned,
            "workLines" to order.workLines.take(30).map { line ->
                mapOf(
                    "id" to line.id.take(64),
                    "description" to line.description.take(250),
                    "type" to line.type.take(32),
                    "amount" to line.amount.coerceAtLeast(0.0),
                    "taskStatus" to TaskProgressStatus.fromLabel(line.taskStatus).label
                )
            },
            "additionalWorkLines" to order.additionalWorkLines.take(50).map { line ->
                mapOf(
                    "id" to line.id.ifBlank { "" }.take(64),
                    "description" to line.description.take(250),
                    "dateAdded" to line.dateAdded.take(32),
                    "amount" to line.amount.coerceAtLeast(0.0),
                    "taskStatus" to TaskProgressStatus.fromLabel(line.taskStatus).label
                )
            },
            "parts" to order.parts.take(100).map { part ->
                mapOf(
                    "id" to part.id.take(64),
                    "partName" to part.partName.take(200),
                    "qty" to part.qty.coerceAtLeast(0.0),
                    "rate" to part.rate.coerceAtLeast(0.0),
                    "suppliedBy" to part.suppliedBy.take(32),
                    "status" to part.status.take(32),
                    "vendorName" to part.vendorName.take(120),
                    "vendorCategory" to part.vendorCategory.take(64)
                )
            },
            "materialUsages" to order.materialUsages.take(100).map { mat ->
                val m = mutableMapOf<String, Any>(
                    "id" to mat.id.take(64),
                    "materialId" to mat.materialId.take(128),
                    "materialName" to mat.materialName.take(150),
                    "category" to mat.category.ifBlank { UNCATEGORIZED_CATEGORY }.take(64),
                    "sizeVariant" to mat.sizeVariant.take(64),
                    "stage" to MaterialStage.fromLabel(mat.stage).label,
                    "qty" to mat.qty.coerceAtLeast(0.0),
                    "unitRate" to mat.unitRate.coerceAtLeast(0.0)
                )
                mat.overrideTotalAmount?.let { ov ->
                    m["overrideTotalAmount"] = roundCurrency(ov.coerceAtLeast(0.0))
                }
                m
            },
            "includeMaterialsInReceipt" to order.includeMaterialsInReceipt,
            "isLumpSumDeal" to order.isLumpSumDeal,
            "lumpSumAmount" to roundCurrency(order.lumpSumAmount.coerceAtLeast(0.0)),
            "lumpSumReceiptMode" to LumpSumReceiptMode.fromValue(order.lumpSumReceiptMode).name,
            "payments" to order.payments.take(200).map { pay ->
                mapOf(
                    "id" to pay.id.take(64),
                    "date" to pay.date.take(32),
                    "mode" to pay.mode.take(32),
                    "reference" to pay.reference.take(128),
                    "receivedBy" to pay.receivedBy.take(100),
                    "amount" to pay.amount.coerceAtLeast(0.0),
                    "timestamp" to pay.timestamp.take(32)
                )
            },
            "updatedAtMillis" to updatedMillis
        )
    }

    // ---- Workshop Materials Inventory ----

    fun observeMaterials(userId: String): Flow<List<MaterialItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/materials"
        emitAll(
            db.collection("users").document(uid).collection("materials")
                .orderBy("createdAtMillis", Query.Direction.DESCENDING)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    snapshot.toObjects(
                        MaterialItem::class.java,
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

    fun observeDeletedMaterialTombstones(userId: String): Flow<Map<String, Long>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/deletedMaterials"
        emitAll(
            db.collection("users").document(uid).collection("deletedMaterials")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    snapshot.documents.associate { doc ->
                        val mid = (doc.getString("materialId") ?: doc.id)
                        OrderBackupManager.sanitizeDocId(mid) to (doc.getLong("deletedAtMillis") ?: 0L)
                    }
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
                    emit(emptyMap())
                }
        )
    }

    suspend fun saveMaterial(userId: String, item: MaterialItem): Result<Unit> {
        val safeId = OrderBackupManager.sanitizeDocId(item.id)
        var docPath = "users/$userId/materials/$safeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection("users").document(uid).collection("materials").document(safeId)
            docPath = docRef.path

            val alreadyExists = if (item.createdAt != null) {
                true
            } else {
                try {
                    docRef.get().await().exists()
                } catch (_: Exception) {
                    runCatching { docRef.get(Source.CACHE).await().exists() }.getOrDefault(false)
                }
            }

            val nowMillis = System.currentTimeMillis()
            val updatedMillis = maxOf(nowMillis, item.updatedAtMillis)
            val cleanedSizeRates = item.sizeRates.entries
                .mapNotNull { (k, v) ->
                    val key = k.trim().take(64)
                    if (key.isEmpty()) null else key to roundCurrency(v.coerceAtLeast(0.0))
                }
                .take(40)
                .toMap()
            val mutable = mapOf(
                "name" to item.name.trim().ifBlank { "Unnamed Material" }.take(150),
                "category" to item.category.trim().ifBlank { UNCATEGORIZED_CATEGORY }.take(64),
                "sizeVariant" to item.sizeVariant.trim().take(64),
                "unitRate" to roundCurrency(item.unitRate.coerceAtLeast(0.0)),
                "sizeRates" to cleanedSizeRates,
                "stockQty" to roundCurrency(item.stockQty.coerceAtLeast(0.0)),
                "lowStockThreshold" to roundCurrency(item.lowStockThreshold.coerceAtLeast(0.0)),
                "notes" to item.notes.trim().take(300),
                "updatedAtMillis" to updatedMillis,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (alreadyExists) {
                docRef.update(mutable).await()
            } else {
                val createdMillis = if (item.createdAtMillis > 0L) item.createdAtMillis else nowMillis
                docRef.set(
                    mutable + mapOf(
                        "userId" to uid,
                        "createdAtMillis" to createdMillis,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMaterial(
        userId: String,
        materialId: String,
        deletedAtMillis: Long = System.currentTimeMillis()
    ): Result<Unit> {
        val safeId = OrderBackupManager.sanitizeDocId(materialId)
        var docPath = "users/$userId/materials/$safeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            val userDoc = db.collection("users").document(uid)
            val docRef = userDoc.collection("materials").document(safeId)
            val tombRef = userDoc.collection("deletedMaterials").document(safeId)
            docPath = docRef.path

            val tombExists = runCatching { tombRef.get().await().exists() }.getOrDefault(false)
            val batch = db.batch()
            batch.delete(docRef)
            if (tombExists) {
                batch.update(
                    tombRef,
                    mapOf(
                        "deletedAtMillis" to deletedAtMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    tombRef,
                    mapOf(
                        "userId" to uid,
                        "materialId" to safeId,
                        "deletedAtMillis" to deletedAtMillis,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearDeletedMaterialTombstone(userId: String, materialId: String): Result<Unit> {
        val safeId = OrderBackupManager.sanitizeDocId(materialId)
        var docPath = "users/$userId/deletedMaterials/$safeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val tombRef = db.collection("users").document(uid).collection("deletedMaterials").document(safeId)
            docPath = tombRef.path
            tombRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncLocalMaterialsIfNeeded(
        userId: String,
        localMaterials: List<MaterialItem>,
        localTombstones: Map<String, Long> = emptyMap()
    ): Result<Pair<Int, Map<String, Long>>> {
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user sync." }
            val existingSnaps = db.collection("users").document(uid).collection("materials")
                .get().await()
            val remoteMap = existingSnaps.documents.associate { doc ->
                doc.id to (doc.getLong("updatedAtMillis") ?: 0L)
            }
            val tombSnaps = db.collection("users").document(uid).collection("deletedMaterials")
                .get().await()
            val cloudTombstones = tombSnaps.documents.associate { doc ->
                OrderBackupManager.sanitizeDocId(doc.getString("materialId") ?: doc.id) to
                    (doc.getLong("deletedAtMillis") ?: 0L)
            }

            val mergedTombstones = LinkedHashMap<String, Long>(cloudTombstones)
            for ((rawId, localDelTs) in localTombstones) {
                val safeDel = OrderBackupManager.sanitizeDocId(rawId)
                val existingCloudTs = cloudTombstones[safeDel]
                val effectiveTs = maxOf(existingCloudTs ?: 0L, localDelTs)
                mergedTombstones[safeDel] = effectiveTs
                if (existingCloudTs == null || remoteMap.containsKey(safeDel)) {
                    runCatching { deleteMaterial(uid, safeDel, effectiveTs) }
                }
            }
            for ((safeDel, tombTs) in cloudTombstones) {
                val remoteUpd = remoteMap[safeDel]
                if (remoteUpd != null && remoteUpd <= tombTs) {
                    runCatching {
                        db.collection("users").document(uid).collection("materials").document(safeDel)
                            .delete().await()
                    }
                }
            }

            var count = 0
            for (local in localMaterials) {
                val safeId = OrderBackupManager.sanitizeDocId(local.id)
                val deletedTs = mergedTombstones[safeId]
                if (deletedTs != null && local.updatedAtMillis <= deletedTs) {
                    continue
                }
                val remoteMillis = remoteMap[safeId]
                val shouldUpload = (remoteMillis == null && local.userId.isBlank()) ||
                    (remoteMillis != null && local.updatedAtMillis > remoteMillis)
                if (shouldUpload) {
                    if (deletedTs != null) {
                        clearDeletedMaterialTombstone(uid, safeId)
                    }
                    val res = saveMaterial(uid, local.copy(userId = uid))
                    if (res.isSuccess) count++
                }
            }
            Result.success(count to mergedTombstones)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- Vendor & Category Meta ----

    fun observeVendorCatalog(userId: String): Flow<VendorCatalogState?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val docRef = db.collection("users").document(uid).collection("workshopMeta").document("vendors")
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (!snap.exists()) {
                        null
                    } else {
                        val cats = (snap.get("customCategories") as? List<*>)
                            ?.mapNotNull { it as? String }
                            ?: DEFAULT_VENDOR_CATEGORIES
                        val vendorsRaw = snap.get("vendors") as? List<*>
                        val vendors = vendorsRaw?.mapNotNull { entry ->
                            val map = entry as? Map<*, *> ?: return@mapNotNull null
                            VendorProfile(
                                id = (map["id"] as? String).orEmpty(),
                                name = (map["name"] as? String).orEmpty(),
                                category = (map["category"] as? String).orEmpty(),
                                phone = (map["phone"] as? String).orEmpty(),
                                notes = (map["notes"] as? String).orEmpty()
                            )
                        }.orEmpty()
                        val deletedKeys = (snap.get("deletedVendorKeys") as? List<*>)
                            ?.mapNotNull { it as? String }
                            .orEmpty()
                        val screwSizes = if (snap.contains("screwSizes")) {
                            (snap.get("screwSizes") as? List<*>)
                                ?.mapNotNull { it as? String }
                                .orEmpty()
                        } else {
                            DEFAULT_SCREW_INCH_SIZES
                        }
                        val nutBoltSizes = if (snap.contains("nutBoltSizes")) {
                            (snap.get("nutBoltSizes") as? List<*>)
                                ?.mapNotNull { it as? String }
                                .orEmpty()
                        } else {
                            DEFAULT_NUT_BOLT_WASHER_NO_SIZES
                        }
                        val seeded = snap.getBoolean("seededDefaultMaterials") ?: false
                        VendorCatalogState(
                            customCategories = cats,
                            vendors = vendors,
                            deletedVendorKeys = deletedKeys,
                            screwSizes = screwSizes,
                            nutBoltSizes = nutBoltSizes,
                            seededDefaultMaterials = seeded
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    emit(null)
                }
        )
    }

    suspend fun saveVendorCatalog(userId: String, state: VendorCatalogState): Result<Unit> {
        var docPath = "users/$userId/workshopMeta/vendors"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection("users").document(uid).collection("workshopMeta").document("vendors")
            docPath = docRef.path
            val alreadyExists = try {
                docRef.get().await().exists()
            } catch (_: Exception) {
                runCatching { docRef.get(Source.CACHE).await().exists() }.getOrDefault(false)
            }
            val nowMillis = System.currentTimeMillis()
            val common = mapOf(
                "customCategories" to state.customCategories.take(60).map { it.take(64) },
                "vendors" to state.vendors.take(200).map { v ->
                    mapOf(
                        "id" to v.id.take(64),
                        "name" to v.name.take(120),
                        "category" to v.category.take(64),
                        "phone" to v.phone.take(40),
                        "notes" to v.notes.take(200)
                    )
                },
                "deletedVendorKeys" to state.deletedVendorKeys.take(500).map { it.take(120) },
                "screwSizes" to state.screwSizes.take(40).map { it.trim().take(64) },
                "nutBoltSizes" to state.nutBoltSizes.take(40).map { it.trim().take(64) },
                "seededDefaultMaterials" to state.seededDefaultMaterials,
                "updatedAtMillis" to nowMillis,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (alreadyExists) {
                docRef.update(common).await()
            } else {
                docRef.set(
                    common + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
