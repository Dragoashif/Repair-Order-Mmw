package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.backup.OrderBackupManager
import com.example.domain.calculator.compactForStorage
import com.example.domain.calculator.roundCurrency
import com.example.model.LumpSumReceiptMode
import com.example.model.MaterialItem
import com.example.model.RepairOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@Entity(tableName = "repair_orders")
data class RepairOrderEntity(
    @PrimaryKey val id: String,
    val orderJson: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val isLumpSumDeal: Boolean = false,
    val lumpSumAmount: Double = 0.0,
    val lumpSumReceiptMode: String = LumpSumReceiptMode.COMBINED_PACKAGE.name
)

@Entity(tableName = "workshop_materials")
data class MaterialEntity(
    @PrimaryKey val id: String,
    val materialJson: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "deleted_order_tombstones")
data class DeletedOrderEntity(
    @PrimaryKey val orderId: String,
    val deletedAtMillis: Long
)

@Entity(tableName = "deleted_material_tombstones")
data class DeletedMaterialEntity(
    @PrimaryKey val materialId: String,
    val deletedAtMillis: Long
)

@Dao
interface RepairOrderDao {
    @Query("SELECT * FROM repair_orders ORDER BY createdAtMillis DESC, updatedAtMillis DESC")
    fun observeAll(): Flow<List<RepairOrderEntity>>

    @Query("SELECT * FROM repair_orders ORDER BY createdAtMillis DESC")
    suspend fun getAllOnce(): List<RepairOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RepairOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<RepairOrderEntity>)

    @Query("DELETE FROM repair_orders WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface WorkshopMaterialDao {
    @Query("SELECT * FROM workshop_materials ORDER BY createdAtMillis DESC, updatedAtMillis DESC")
    fun observeAll(): Flow<List<MaterialEntity>>

    @Query("SELECT * FROM workshop_materials ORDER BY createdAtMillis DESC")
    suspend fun getAllOnce(): List<MaterialEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MaterialEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<MaterialEntity>)

    @Query("DELETE FROM workshop_materials WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface DeletedOrderDao {
    @Query("SELECT * FROM deleted_order_tombstones")
    fun observeAll(): Flow<List<DeletedOrderEntity>>

    @Query("SELECT * FROM deleted_order_tombstones")
    suspend fun getAllOnce(): List<DeletedOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DeletedOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<DeletedOrderEntity>)

    @Query("DELETE FROM deleted_order_tombstones WHERE orderId = :orderId")
    suspend fun deleteById(orderId: String)
}

@Dao
interface DeletedMaterialDao {
    @Query("SELECT * FROM deleted_material_tombstones")
    fun observeAll(): Flow<List<DeletedMaterialEntity>>

    @Query("SELECT * FROM deleted_material_tombstones")
    suspend fun getAllOnce(): List<DeletedMaterialEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DeletedMaterialEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<DeletedMaterialEntity>)

    @Query("DELETE FROM deleted_material_tombstones WHERE materialId = :materialId")
    suspend fun deleteById(materialId: String)
}

@Database(
    entities = [
        RepairOrderEntity::class,
        MaterialEntity::class,
        DeletedOrderEntity::class,
        DeletedMaterialEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class LocalOrderDatabase : RoomDatabase() {
    abstract fun repairOrderDao(): RepairOrderDao
    abstract fun materialDao(): WorkshopMaterialDao
    abstract fun deletedOrderDao(): DeletedOrderDao
    abstract fun deletedMaterialDao(): DeletedMaterialDao

    companion object {
        @Volatile
        private var INSTANCE: LocalOrderDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Kept only so v1 -> v2 -> v3 -> v4 upgrade chain stays intact without data loss
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS vendor_bills")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `workshop_materials` (
                        `id` TEXT NOT NULL,
                        `materialJson` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `deleted_order_tombstones` (
                        `orderId` TEXT NOT NULL,
                        `deletedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`orderId`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `deleted_material_tombstones` (
                        `materialId` TEXT NOT NULL,
                        `deletedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`materialId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `repair_orders` ADD COLUMN `isLumpSumDeal` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `repair_orders` ADD COLUMN `lumpSumAmount` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `repair_orders` ADD COLUMN `lumpSumReceiptMode` TEXT NOT NULL DEFAULT 'COMBINED_PACKAGE'")
            }
        }

        fun getInstance(context: Context): LocalOrderDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LocalOrderDatabase::class.java,
                    "mithu_mallik_repair_orders.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class LocalOrderRepository(
    private val dao: RepairOrderDao,
    private val materialDao: WorkshopMaterialDao? = null,
    private val deletedDao: DeletedOrderDao? = null,
    private val deletedMaterialDao: DeletedMaterialDao? = null
) {
    private fun deserializeOrderEntity(entity: RepairOrderEntity): RepairOrder? {
        val parsed = runCatching { OrderBackupManager.deserializeSingleOrder(entity.orderJson) }
            .getOrNull() ?: return null
        val parsedMode = LumpSumReceiptMode.fromValue(parsed.lumpSumReceiptMode)
        val entityMode = LumpSumReceiptMode.fromValue(entity.lumpSumReceiptMode)
        val resolvedMode = if (parsedMode != LumpSumReceiptMode.COMBINED_PACKAGE) {
            parsedMode
        } else {
            entityMode
        }
        return parsed.copy(
            isLumpSumDeal = parsed.isLumpSumDeal || entity.isLumpSumDeal,
            lumpSumAmount = roundCurrency(
                if (parsed.lumpSumAmount > 0.0) parsed.lumpSumAmount else entity.lumpSumAmount
            ),
            lumpSumReceiptMode = resolvedMode.name
        )
    }

    fun observeOrders(): Flow<List<RepairOrder>> = dao.observeAll().map { entities ->
        entities.mapNotNull(::deserializeOrderEntity)
    }

    suspend fun getAllOrdersOnce(): List<RepairOrder> = dao.getAllOnce().mapNotNull(::deserializeOrderEntity)

    suspend fun saveOrder(order: RepairOrder): Result<Unit> = runCatching {
        val safeId = OrderBackupManager.sanitizeDocId(order.id)
        val now = System.currentTimeMillis()
        val normalized = order.compactForStorage().copy(
            id = safeId,
            updatedAtMillis = now
        )
        val entity = RepairOrderEntity(
            id = safeId,
            orderJson = OrderBackupManager.serializeSingleOrder(normalized),
            createdAtMillis = normalized.createdAtMillis,
            updatedAtMillis = normalized.updatedAtMillis,
            isLumpSumDeal = normalized.isLumpSumDeal,
            lumpSumAmount = normalized.lumpSumAmount,
            lumpSumReceiptMode = LumpSumReceiptMode.fromValue(normalized.lumpSumReceiptMode).name
        )
        dao.upsert(entity)
    }

    suspend fun importOrders(orders: List<RepairOrder>): Result<Int> = runCatching {
        val entities = orders.map { order ->
            val safeId = OrderBackupManager.sanitizeDocId(order.id)
            val normalized = order.compactForStorage().copy(id = safeId)
            RepairOrderEntity(
                id = safeId,
                orderJson = OrderBackupManager.serializeSingleOrder(normalized),
                createdAtMillis = normalized.createdAtMillis,
                updatedAtMillis = normalized.updatedAtMillis,
                isLumpSumDeal = normalized.isLumpSumDeal,
                lumpSumAmount = normalized.lumpSumAmount,
                lumpSumReceiptMode = LumpSumReceiptMode.fromValue(normalized.lumpSumReceiptMode).name
            )
        }
        dao.upsertAll(entities)
        entities.size
    }

    suspend fun deleteOrder(orderId: String): Result<Unit> = runCatching {
        val safeId = OrderBackupManager.sanitizeDocId(orderId)
        dao.deleteById(orderId)
        if (safeId != orderId) {
            dao.deleteById(safeId)
        }
    }

    fun observeDeletedTombstones(): Flow<Map<String, Long>> =
        deletedDao?.observeAll()?.map { list ->
            list.associate { OrderBackupManager.sanitizeDocId(it.orderId) to it.deletedAtMillis }
        } ?: flowOf(emptyMap())

    suspend fun getDeletedTombstonesOnce(): Map<String, Long> =
        deletedDao?.getAllOnce()
            ?.associate { OrderBackupManager.sanitizeDocId(it.orderId) to it.deletedAtMillis }
            ?: emptyMap()

    suspend fun recordDeletedTombstone(orderId: String, deletedAtMillis: Long) {
        val safeId = OrderBackupManager.sanitizeDocId(orderId)
        deletedDao?.upsert(DeletedOrderEntity(orderId = safeId, deletedAtMillis = deletedAtMillis))
    }

    suspend fun recordDeletedTombstones(tombstones: Map<String, Long>) {
        if (tombstones.isEmpty()) return
        val entities = tombstones.entries.map { (id, ts) ->
            DeletedOrderEntity(
                orderId = OrderBackupManager.sanitizeDocId(id),
                deletedAtMillis = ts
            )
        }
        deletedDao?.upsertAll(entities)
    }

    suspend fun clearDeletedTombstone(orderId: String) {
        val safeId = OrderBackupManager.sanitizeDocId(orderId)
        deletedDao?.deleteById(safeId)
    }

    suspend fun reconcileWithRemote(
        remoteOrders: List<RepairOrder>,
        deletedTombstones: Map<String, Long>,
        pendingUploadIds: Set<String>,
        userId: String
    ) = runCatching {
        val remoteIds = remoteOrders.map { OrderBackupManager.sanitizeDocId(it.id) }.toSet()
        val localExisting = dao.getAllOnce()
        for (entity in localExisting) {
            val safeId = OrderBackupManager.sanitizeDocId(entity.id)
            val parsed = runCatching { OrderBackupManager.deserializeSingleOrder(entity.orderJson) }.getOrNull()
            val deletedMillis = deletedTombstones[safeId]
            if (deletedMillis != null && (parsed == null || parsed.updatedAtMillis <= deletedMillis)) {
                dao.deleteById(entity.id)
                continue
            }
            if (safeId !in remoteIds && safeId !in pendingUploadIds) {
                if (parsed == null || parsed.userId.isBlank() || parsed.userId == userId) {
                    dao.deleteById(entity.id)
                }
            }
        }
        val toCache = remoteOrders.filterNot { ord ->
            val safeId = OrderBackupManager.sanitizeDocId(ord.id)
            val deletedMillis = deletedTombstones[safeId]
            (deletedMillis != null && ord.updatedAtMillis <= deletedMillis) ||
                safeId in pendingUploadIds
        }
        if (toCache.isNotEmpty()) {
            importOrders(toCache)
        }
    }

    // ---- Workshop Materials CRUD ----

    fun observeMaterials(): Flow<List<MaterialItem>> =
        materialDao?.observeAll()?.map { entities ->
            entities.mapNotNull { entity ->
                runCatching { OrderBackupManager.deserializeMaterial(entity.materialJson) }.getOrNull()
            }
        } ?: flowOf(emptyList())

    suspend fun getAllMaterialsOnce(): List<MaterialItem> =
        materialDao?.getAllOnce()?.mapNotNull { entity ->
            runCatching { OrderBackupManager.deserializeMaterial(entity.materialJson) }.getOrNull()
        }.orEmpty()

    suspend fun saveMaterial(item: MaterialItem): Result<MaterialItem> = runCatching {
        val safeId = OrderBackupManager.sanitizeDocId(item.id)
        val now = System.currentTimeMillis()
        val clean = item.copy(
            id = safeId,
            name = item.name.trim(),
            category = item.category.trim(),
            sizeVariant = item.sizeVariant.trim(),
            unitRate = roundCurrency(item.unitRate.coerceAtLeast(0.0)),
            stockQty = roundCurrency(item.stockQty.coerceAtLeast(0.0)),
            lowStockThreshold = roundCurrency(item.lowStockThreshold.coerceAtLeast(0.0)),
            notes = item.notes.trim(),
            createdAtMillis = if (item.createdAtMillis > 0L) item.createdAtMillis else now,
            updatedAtMillis = if (item.updatedAtMillis > 0L) item.updatedAtMillis else now
        )
        materialDao?.upsert(
            MaterialEntity(
                id = safeId,
                materialJson = OrderBackupManager.serializeMaterial(clean),
                createdAtMillis = clean.createdAtMillis,
                updatedAtMillis = clean.updatedAtMillis
            )
        )
        clean
    }

    suspend fun upsertMaterials(items: List<MaterialItem>): Result<Int> = runCatching {
        val entities = items.map { item ->
            val safeId = OrderBackupManager.sanitizeDocId(item.id)
            val clean = item.copy(id = safeId)
            MaterialEntity(
                id = safeId,
                materialJson = OrderBackupManager.serializeMaterial(clean),
                createdAtMillis = clean.createdAtMillis,
                updatedAtMillis = clean.updatedAtMillis
            )
        }
        materialDao?.upsertAll(entities)
        entities.size
    }

    suspend fun deleteMaterial(materialId: String): Result<Unit> = runCatching {
        val safeId = OrderBackupManager.sanitizeDocId(materialId)
        materialDao?.deleteById(materialId)
        if (safeId != materialId) {
            materialDao?.deleteById(safeId)
        }
    }

    fun observeDeletedMaterialTombstones(): Flow<Map<String, Long>> =
        deletedMaterialDao?.observeAll()?.map { list ->
            list.associate { OrderBackupManager.sanitizeDocId(it.materialId) to it.deletedAtMillis }
        } ?: flowOf(emptyMap())

    suspend fun getDeletedMaterialTombstonesOnce(): Map<String, Long> =
        deletedMaterialDao?.getAllOnce()
            ?.associate { OrderBackupManager.sanitizeDocId(it.materialId) to it.deletedAtMillis }
            ?: emptyMap()

    suspend fun recordDeletedMaterialTombstone(materialId: String, deletedAtMillis: Long) {
        val safeId = OrderBackupManager.sanitizeDocId(materialId)
        deletedMaterialDao?.upsert(DeletedMaterialEntity(materialId = safeId, deletedAtMillis = deletedAtMillis))
    }

    suspend fun recordDeletedMaterialTombstones(tombstones: Map<String, Long>) {
        if (tombstones.isEmpty()) return
        val entities = tombstones.entries.map { (id, ts) ->
            DeletedMaterialEntity(
                materialId = OrderBackupManager.sanitizeDocId(id),
                deletedAtMillis = ts
            )
        }
        deletedMaterialDao?.upsertAll(entities)
    }

    suspend fun clearDeletedMaterialTombstone(materialId: String) {
        val safeId = OrderBackupManager.sanitizeDocId(materialId)
        deletedMaterialDao?.deleteById(safeId)
    }

    suspend fun reconcileMaterialsWithRemote(
        remoteMaterials: List<MaterialItem>,
        deletedTombstones: Map<String, Long> = emptyMap(),
        userId: String
    ) = runCatching {
        val daoMat = materialDao ?: return@runCatching
        val remoteIds = remoteMaterials.map { OrderBackupManager.sanitizeDocId(it.id) }.toSet()
        val localExisting = daoMat.getAllOnce()
        for (entity in localExisting) {
            val safeId = OrderBackupManager.sanitizeDocId(entity.id)
            val parsed = runCatching { OrderBackupManager.deserializeMaterial(entity.materialJson) }.getOrNull()
            val deletedMillis = deletedTombstones[safeId]
            if (deletedMillis != null && (parsed == null || parsed.updatedAtMillis <= deletedMillis)) {
                daoMat.deleteById(entity.id)
                continue
            }
            if (safeId !in remoteIds) {
                if (parsed == null || parsed.userId == userId) {
                    daoMat.deleteById(entity.id)
                }
            }
        }
        val toCache = remoteMaterials.filterNot { mat ->
            val safeId = OrderBackupManager.sanitizeDocId(mat.id)
            val deletedMillis = deletedTombstones[safeId]
            deletedMillis != null && mat.updatedAtMillis <= deletedMillis
        }
        if (toCache.isNotEmpty()) {
            upsertMaterials(toCache)
        }
    }
}
