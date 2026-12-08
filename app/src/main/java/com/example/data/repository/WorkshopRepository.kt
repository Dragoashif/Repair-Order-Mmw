package com.example.data.repository

import com.example.data.backup.OrderBackupManager
import com.example.data.local.LocalOrderRepository
import com.example.data.local.WorkshopPreferences
import com.example.data.remote.FirestoreOrderRepository
import com.example.data.remote.FirestoreOrdersSnapshot
import com.example.model.MaterialItem
import com.example.model.RepairOrder
import com.example.model.VendorCatalogState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf

/**
 * Single-source-of-truth repository coordinating Room local cache,
 * DataStore preferences, Firestore cloud sync, and authoritative
 * cross-device deletion tombstones for orders, materials, and vendors.
 */
class WorkshopRepository(
    val localRepo: LocalOrderRepository,
    val firestoreRepo: FirestoreOrderRepository? = null,
    val currentUserId: String? = null,
    val prefs: WorkshopPreferences? = null
) {
    val isCloudMode: Boolean = !currentUserId.isNullOrBlank() && firestoreRepo != null

    fun observeOrderTombstones(): Flow<Map<String, Long>> = if (isCloudMode) {
        combine(
            firestoreRepo!!.observeDeletedTombstones(currentUserId!!),
            localRepo.observeDeletedTombstones(),
            prefs?.deletedOrderIds ?: flowOf(emptySet())
        ) { cloudMap, roomMap, prefIds ->
            mergeTombstones(roomMap, cloudMap, prefIds)
        }
    } else {
        combine(
            localRepo.observeDeletedTombstones(),
            prefs?.deletedOrderIds ?: flowOf(emptySet())
        ) { roomMap, prefIds ->
            mergeTombstones(roomMap, emptyMap(), prefIds)
        }
    }

    fun observeMaterialTombstones(): Flow<Map<String, Long>> = if (isCloudMode) {
        combine(
            firestoreRepo!!.observeDeletedMaterialTombstones(currentUserId!!),
            localRepo.observeDeletedMaterialTombstones(),
            prefs?.deletedMaterialIds ?: flowOf(emptySet())
        ) { cloudMap, roomMap, prefIds ->
            mergeTombstones(roomMap, cloudMap, prefIds)
        }
    } else {
        combine(
            localRepo.observeDeletedMaterialTombstones(),
            prefs?.deletedMaterialIds ?: flowOf(emptySet())
        ) { roomMap, prefIds ->
            mergeTombstones(roomMap, emptyMap(), prefIds)
        }
    }

    fun observeCloudOrdersWithMetadata(): Flow<FirestoreOrdersSnapshot> {
        check(isCloudMode) { "Cloud mode is not active" }
        return firestoreRepo!!.observeOrdersWithMetadata(currentUserId!!)
    }

    fun observeLocalOrders(): Flow<List<RepairOrder>> = localRepo.observeOrders()

    fun observeCloudMaterials(): Flow<List<MaterialItem>> {
        check(isCloudMode) { "Cloud mode is not active" }
        return firestoreRepo!!.observeMaterials(currentUserId!!)
    }

    fun observeLocalMaterials(): Flow<List<MaterialItem>> = localRepo.observeMaterials()

    fun observeCloudVendorCatalog(): Flow<VendorCatalogState?> = if (isCloudMode) {
        firestoreRepo!!.observeVendorCatalog(currentUserId!!)
    } else {
        flowOf(null)
    }

    suspend fun getAllOrdersOnce(): List<RepairOrder> = localRepo.getAllOrdersOnce()

    suspend fun getAllMaterialsOnce(): List<MaterialItem> = localRepo.getAllMaterialsOnce()

    suspend fun getDeletedOrderTombstonesOnce(): Map<String, Long> {
        val room = runCatching { localRepo.getDeletedTombstonesOnce() }.getOrDefault(emptyMap())
        val prefIds = prefs?.getDeletedOrderIdsOnce().orEmpty()
        return mergeTombstonesForUpload(room, prefIds)
    }

    suspend fun getDeletedMaterialTombstonesOnce(): Map<String, Long> {
        val room = runCatching { localRepo.getDeletedMaterialTombstonesOnce() }.getOrDefault(emptyMap())
        val prefIds = prefs?.getDeletedMaterialIdsOnce().orEmpty()
        return mergeTombstonesForUpload(room, prefIds)
    }

    suspend fun reconcileRemoteOrders(
        remoteOrders: List<RepairOrder>,
        deletedTombstones: Map<String, Long>,
        pendingUploadIds: Set<String>
    ) {
        val uid = currentUserId ?: return
        if (deletedTombstones.isNotEmpty()) {
            localRepo.recordDeletedTombstones(deletedTombstones.filterValues { it < Long.MAX_VALUE })
        }
        localRepo.reconcileWithRemote(
            remoteOrders = remoteOrders,
            deletedTombstones = deletedTombstones,
            pendingUploadIds = pendingUploadIds,
            userId = uid
        )
    }

    suspend fun reconcileRemoteMaterials(
        remoteMaterials: List<MaterialItem>,
        deletedTombstones: Map<String, Long>
    ) {
        val uid = currentUserId ?: return
        if (deletedTombstones.isNotEmpty()) {
            localRepo.recordDeletedMaterialTombstones(deletedTombstones.filterValues { it < Long.MAX_VALUE })
        }
        localRepo.reconcileMaterialsWithRemote(
            remoteMaterials = remoteMaterials,
            deletedTombstones = deletedTombstones,
            userId = uid
        )
    }

    suspend fun saveOrder(order: RepairOrder): Result<Unit> {
        val safeId = OrderBackupManager.sanitizeDocId(order.id)
        localRepo.clearDeletedTombstone(safeId)
        prefs?.clearOrderDeletedTombstone(safeId)
        prefs?.markOrderPendingUpload(safeId)
        localRepo.saveOrder(order)
        val result = if (isCloudMode) {
            firestoreRepo!!.clearDeletedTombstone(currentUserId!!, safeId)
            firestoreRepo.saveOrder(currentUserId, order)
        } else {
            Result.success(Unit)
        }
        if (result.isSuccess) {
            prefs?.clearOrderPendingUpload(safeId)
        }
        return result
    }

    suspend fun deleteOrder(orderId: String, deletedAtMillis: Long): Result<Unit> {
        val safeId = OrderBackupManager.sanitizeDocId(orderId)
        prefs?.markOrderDeleted(safeId)
        localRepo.recordDeletedTombstone(safeId, deletedAtMillis)
        localRepo.deleteOrder(safeId)
        return if (isCloudMode) {
            firestoreRepo!!.deleteOrder(currentUserId!!, safeId, deletedAtMillis)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun clearOrderTombstone(orderId: String) {
        val safeId = OrderBackupManager.sanitizeDocId(orderId)
        localRepo.clearDeletedTombstone(safeId)
        prefs?.clearOrderDeletedTombstone(safeId)
        if (isCloudMode) {
            firestoreRepo!!.clearDeletedTombstone(currentUserId!!, safeId)
        }
    }

    suspend fun saveMaterial(item: MaterialItem): Result<Unit> {
        val safeId = OrderBackupManager.sanitizeDocId(item.id)
        localRepo.clearDeletedMaterialTombstone(safeId)
        prefs?.clearMaterialDeletedTombstone(safeId)
        localRepo.saveMaterial(item)
        return if (isCloudMode) {
            firestoreRepo!!.clearDeletedMaterialTombstone(currentUserId!!, safeId)
            firestoreRepo.saveMaterial(currentUserId, item)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun deleteMaterial(materialId: String, deletedAtMillis: Long): Result<Unit> {
        val safeId = OrderBackupManager.sanitizeDocId(materialId)
        prefs?.markMaterialDeleted(safeId)
        localRepo.recordDeletedMaterialTombstone(safeId, deletedAtMillis)
        localRepo.deleteMaterial(safeId)
        return if (isCloudMode) {
            firestoreRepo!!.deleteMaterial(currentUserId!!, safeId, deletedAtMillis)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun saveVendorCatalog(state: VendorCatalogState) {
        prefs?.saveVendorCatalog(state)
        if (isCloudMode) {
            firestoreRepo!!.saveVendorCatalog(currentUserId!!, state)
        }
    }

    suspend fun loadRemoteVendorCatalogOnce(): VendorCatalogState? =
        if (isCloudMode) runCatching { firestoreRepo!!.observeVendorCatalog(currentUserId!!).firstOrNull() }.getOrNull()
        else null

    companion object {
        fun mergeTombstones(
            roomMap: Map<String, Long>,
            cloudMap: Map<String, Long>,
            prefIds: Set<String>
        ): Map<String, Long> {
            val merged = LinkedHashMap<String, Long>()
            for ((k, v) in roomMap) {
                merged[k] = maxOf(merged[k] ?: 0L, v)
            }
            for ((k, v) in cloudMap) {
                merged[k] = maxOf(merged[k] ?: 0L, v)
            }
            for (rawId in prefIds) {
                val safeId = OrderBackupManager.sanitizeDocId(rawId)
                if (!merged.containsKey(safeId)) {
                    merged[safeId] = Long.MAX_VALUE
                }
            }
            return merged
        }

        private fun mergeTombstonesForUpload(
            roomMap: Map<String, Long>,
            prefIds: Set<String>
        ): Map<String, Long> {
            val merged = LinkedHashMap<String, Long>(roomMap)
            val now = System.currentTimeMillis()
            for (rawId in prefIds) {
                val safeId = OrderBackupManager.sanitizeDocId(rawId)
                if (!merged.containsKey(safeId)) {
                    merged[safeId] = now
                }
            }
            return merged
        }
    }
}
