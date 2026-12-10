package com.example.model

import androidx.compose.runtime.Immutable
import java.util.UUID

enum class StaffRole(val label: String) {
    PAINTER("Painter"),
    DENTER("Denter"),
    HELPER("Helper"),
    OTHER("Other");

    companion object {
        fun fromNameOrLabel(raw: String): StaffRole =
            entries.firstOrNull {
                it.name.equals(raw.trim(), ignoreCase = true) ||
                    it.label.equals(raw.trim(), ignoreCase = true)
            } ?: OTHER
    }
}

enum class AttendanceStatus(val label: String, val shortCode: String) {
    PRESENT("Present", "P"),
    ABSENT("Absent", "A"),
    HALF_DAY("Half", "H"),
    LEAVE("Leave", "L");

    companion object {
        fun fromNameOrNull(raw: String?): AttendanceStatus? =
            if (raw.isNullOrBlank()) null
            else entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
    }
}

@Immutable
data class StaffMember(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val phone: String = "",
    val role: StaffRole = StaffRole.HELPER,
    val dailyWage: Int = 500,
    val isActive: Boolean = true,
    val worksAgainstAdvance: Boolean = false,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Immutable
data class AttendanceRecord(
    val id: String = UUID.randomUUID().toString(),
    val staffId: String,
    val dateEpochDay: Long,
    val status: AttendanceStatus,
    val overtimeHours: Float = 0f,
    val note: String = ""
)

@Immutable
data class AdvanceEntry(
    val id: String = UUID.randomUUID().toString(),
    val staffId: String,
    val dateEpochDay: Long,
    val amount: Int,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

enum class StaffSubTab(val label: String, val testTag: String) {
    TODAY("Today", "staff_tab_today"),
    WEEK("Week", "staff_tab_week"),
    PEOPLE("People", "staff_tab_people")
}

@Immutable
data class TodayStaffRowUi(
    val member: StaffMember,
    val status: AttendanceStatus?,
    val overtimeHours: Float,
    val note: String,
    val runningAdvanceBalance: Int,
    val advanceStatusText: String,
    val isAdvanceSettled: Boolean
)

@Immutable
data class TodayStaffUiState(
    val selectedEpochDay: Long,
    val dateLabel: String,
    val isToday: Boolean,
    val presentCount: Int,
    val absentCount: Int,
    val halfCount: Int,
    val leaveCount: Int,
    val notMarkedCount: Int,
    val rows: List<TodayStaffRowUi>
)

@Immutable
data class WeekDayCellUi(
    val epochDay: Long,
    val dayLetter: String,
    val badgeCode: String,
    val status: AttendanceStatus?
)

@Immutable
data class WeekStaffRowUi(
    val member: StaffMember,
    val presentDays: Int,
    val halfDays: Int,
    val absentDays: Int,
    val leaveDays: Int,
    val overtimeHours: Float,
    val earned: Int,
    val advancesGivenThisWeek: Int,
    val repaymentsThisWeek: Int,
    val weeklyNetAdvance: Int,
    val netToPay: Int,
    val owesYouAmount: Int,
    val overallRunningBalance: Int,
    val adjustedAgainstAdvance: Int,
    val advanceAdjustmentNote: String,
    val dayCells: List<WeekDayCellUi>
)

@Immutable
data class WeekStaffUiState(
    val weekStartEpochDay: Long,
    val weekEndEpochDay: Long,
    val weekRangeLabel: String,
    val rows: List<WeekStaffRowUi>,
    val totalEarned: Int,
    val totalAdvancesThisWeek: Int,
    val totalNetToPay: Int
)

@Immutable
data class StaffPersonSummaryUi(
    val member: StaffMember,
    val runningAdvanceBalance: Int,
    val totalEarnedAllTime: Int,
    val totalAdvancesAllTime: Int,
    val totalRepaymentsAllTime: Int
)

@Immutable
data class StaffCalendarDayUi(
    val dayOfMonth: Int,
    val epochDay: Long,
    val status: AttendanceStatus?,
    val overtimeHours: Float
)

@Immutable
data class StaffDetailUiState(
    val member: StaffMember,
    val monthYearEpochDay: Long,
    val monthTitle: String,
    val leadingEmptyCells: Int,
    val calendarDays: List<StaffCalendarDayUi>,
    val advances: List<AdvanceEntry>,
    val runningAdvanceBalance: Int,
    val totalEarnedAllTime: Int,
    val totalAdvancesAllTime: Int,
    val totalRepaymentsAllTime: Int
)
