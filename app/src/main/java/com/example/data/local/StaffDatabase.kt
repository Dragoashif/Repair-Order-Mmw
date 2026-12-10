package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.AdvanceEntry
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.StaffMember
import com.example.model.StaffRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

@Entity(tableName = "staff_members")
data class StaffMemberEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val role: String,
    val dailyWage: Int,
    val isActive: Boolean,
    val worksAgainstAdvance: Boolean,
    val notes: String,
    val createdAtMillis: Long
)

@Entity(
    tableName = "attendance_records",
    indices = [Index(value = ["staffId", "dateEpochDay"], unique = true)]
)
data class AttendanceRecordEntity(
    @PrimaryKey val id: String,
    val staffId: String,
    val dateEpochDay: Long,
    val status: String,
    val overtimeHours: Float,
    val note: String
)

@Entity(
    tableName = "advance_entries",
    indices = [Index(value = ["staffId", "dateEpochDay"])]
)
data class AdvanceEntryEntity(
    @PrimaryKey val id: String,
    val staffId: String,
    val dateEpochDay: Long,
    val amount: Int,
    val note: String,
    val createdAtMillis: Long
)

@Dao
interface StaffMemberDao {
    @Query("SELECT * FROM staff_members ORDER BY isActive DESC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<StaffMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StaffMemberEntity)

    @Query("DELETE FROM staff_members WHERE id = :staffId")
    suspend fun deleteById(staffId: String)
}

@Dao
interface AttendanceRecordDao {
    @Query("SELECT * FROM attendance_records ORDER BY dateEpochDay DESC")
    fun observeAll(): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records WHERE staffId = :staffId AND dateEpochDay = :dateEpochDay LIMIT 1")
    suspend fun getByStaffAndDay(staffId: String, dateEpochDay: Long): AttendanceRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AttendanceRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AttendanceRecordEntity>)

    @Query("DELETE FROM attendance_records WHERE staffId = :staffId AND dateEpochDay = :dateEpochDay")
    suspend fun deleteByStaffAndDay(staffId: String, dateEpochDay: Long)
}

@Dao
interface AdvanceEntryDao {
    @Query("SELECT * FROM advance_entries ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    fun observeAll(): Flow<List<AdvanceEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AdvanceEntryEntity)

    @Query("DELETE FROM advance_entries WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(
    entities = [
        StaffMemberEntity::class,
        AttendanceRecordEntity::class,
        AdvanceEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class StaffDatabase : RoomDatabase() {
    abstract fun staffMemberDao(): StaffMemberDao
    abstract fun attendanceRecordDao(): AttendanceRecordDao
    abstract fun advanceEntryDao(): AdvanceEntryDao

    companion object {
        @Volatile
        private var INSTANCE: StaffDatabase? = null

        fun getInstance(context: Context): StaffDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StaffDatabase::class.java,
                    "staff_workshop.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class StaffRepository(private val db: StaffDatabase) {

    val staffMembers: Flow<List<StaffMember>> = db.staffMemberDao()
        .observeAll()
        .map { rows -> rows.map { it.toModel() } }

    val attendanceRecords: Flow<List<AttendanceRecord>> = db.attendanceRecordDao()
        .observeAll()
        .map { rows -> rows.mapNotNull { it.toModelOrNull() } }

    val advanceEntries: Flow<List<AdvanceEntry>> = db.advanceEntryDao()
        .observeAll()
        .map { rows -> rows.map { it.toModel() } }

    suspend fun saveStaffMember(member: StaffMember) {
        db.staffMemberDao().upsert(member.toEntity())
    }

    /** Deletes only the staff_members row so attendance_records and advance_entries history remain intact. */
    suspend fun deleteStaffMemberKeepingHistory(staffId: String) {
        db.staffMemberDao().deleteById(staffId)
    }

    suspend fun setAttendance(
        staffId: String,
        dateEpochDay: Long,
        status: AttendanceStatus,
        overtimeHours: Float = 0f,
        note: String = ""
    ) {
        val dao = db.attendanceRecordDao()
        val existing = dao.getByStaffAndDay(staffId, dateEpochDay)
        val entity = AttendanceRecordEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            staffId = staffId,
            dateEpochDay = dateEpochDay,
            status = status.name,
            overtimeHours = overtimeHours.coerceAtLeast(0f),
            note = note.trim()
        )
        dao.upsert(entity)
    }

    suspend fun clearAttendance(staffId: String, dateEpochDay: Long) {
        db.attendanceRecordDao().deleteByStaffAndDay(staffId, dateEpochDay)
    }

    suspend fun markAllPresent(staffIds: List<String>, dateEpochDay: Long) {
        if (staffIds.isEmpty()) return
        val dao = db.attendanceRecordDao()
        val entities = staffIds.map { staffId ->
            val existing = dao.getByStaffAndDay(staffId, dateEpochDay)
            AttendanceRecordEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                staffId = staffId,
                dateEpochDay = dateEpochDay,
                status = AttendanceStatus.PRESENT.name,
                overtimeHours = existing?.overtimeHours ?: 0f,
                note = existing?.note ?: ""
            )
        }
        dao.upsertAll(entities)
    }

    suspend fun addAdvanceEntry(entry: AdvanceEntry) {
        db.advanceEntryDao().upsert(entry.toEntity())
    }

    suspend fun deleteAdvanceEntry(id: String) {
        db.advanceEntryDao().deleteById(id)
    }
}

private fun StaffMemberEntity.toModel(): StaffMember = StaffMember(
    id = id,
    name = name,
    phone = phone,
    role = StaffRole.fromNameOrLabel(role),
    dailyWage = dailyWage,
    isActive = isActive,
    worksAgainstAdvance = worksAgainstAdvance,
    notes = notes,
    createdAtMillis = createdAtMillis
)

private fun StaffMember.toEntity(): StaffMemberEntity = StaffMemberEntity(
    id = id,
    name = name.trim(),
    phone = phone.trim(),
    role = role.name,
    dailyWage = dailyWage.coerceAtLeast(0),
    isActive = isActive,
    worksAgainstAdvance = worksAgainstAdvance,
    notes = notes.trim(),
    createdAtMillis = createdAtMillis
)

private fun AttendanceRecordEntity.toModelOrNull(): AttendanceRecord? {
    val parsedStatus = AttendanceStatus.fromNameOrNull(status) ?: return null
    return AttendanceRecord(
        id = id,
        staffId = staffId,
        dateEpochDay = dateEpochDay,
        status = parsedStatus,
        overtimeHours = overtimeHours,
        note = note
    )
}

private fun AdvanceEntryEntity.toModel(): AdvanceEntry = AdvanceEntry(
    id = id,
    staffId = staffId,
    dateEpochDay = dateEpochDay,
    amount = amount,
    note = note,
    createdAtMillis = createdAtMillis
)

private fun AdvanceEntry.toEntity(): AdvanceEntryEntity = AdvanceEntryEntity(
    id = id,
    staffId = staffId,
    dateEpochDay = dateEpochDay,
    amount = amount,
    note = note.trim(),
    createdAtMillis = createdAtMillis
)
