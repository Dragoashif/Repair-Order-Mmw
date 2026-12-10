package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.StaffRepository
import com.example.domain.calculator.StaffCalculations
import com.example.domain.calculator.formatInr
import com.example.model.AdvanceEntry
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.StaffDetailUiState
import com.example.model.StaffMember
import com.example.model.StaffPersonSummaryUi
import com.example.model.StaffSubTab
import com.example.model.TodayStaffRowUi
import com.example.model.TodayStaffUiState
import com.example.model.WeekStaffUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class StaffViewModel(
    private val repository: StaffRepository
) : ViewModel() {

    private val initialTodayEpochDay = StaffCalculations.todayEpochDay()

    private val _selectedSubTab = MutableStateFlow(StaffSubTab.TODAY)
    val selectedSubTab: StateFlow<StaffSubTab> = _selectedSubTab.asStateFlow()

    private val _selectedEpochDay = MutableStateFlow(initialTodayEpochDay)
    private val _selectedWeekStartEpochDay = MutableStateFlow(
        StaffCalculations.weekStartMonday(initialTodayEpochDay)
    )
    private val _selectedDetailStaffId = MutableStateFlow<String?>(null)
    private val _selectedDetailMonthEpochDay = MutableStateFlow(
        StaffCalculations.monthStartEpochDay(initialTodayEpochDay)
    )

    val allStaffMembers: StateFlow<List<StaffMember>> = repository.staffMembers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayUiState: StateFlow<TodayStaffUiState> = combine(
        repository.staffMembers,
        repository.attendanceRecords,
        repository.advanceEntries,
        _selectedEpochDay
    ) { members, attendance, advances, epochDay ->
        val activeMembers = members.filter { it.isActive }
        val dayRecordsByStaff = HashMap<String, AttendanceRecord>(activeMembers.size)
        for (rec in attendance) {
            if (rec.dateEpochDay == epochDay) {
                dayRecordsByStaff[rec.staffId] = rec
            }
        }

        var presentCount = 0
        var absentCount = 0
        var halfCount = 0
        var leaveCount = 0
        var notMarkedCount = 0

        val rows = activeMembers.map { member ->
            val record = dayRecordsByStaff[member.id]
            val status = record?.status
            when (status) {
                AttendanceStatus.PRESENT -> presentCount++
                AttendanceStatus.ABSENT -> absentCount++
                AttendanceStatus.HALF_DAY -> halfCount++
                AttendanceStatus.LEAVE -> leaveCount++
                null -> notMarkedCount++
            }
            val runningBalance = StaffCalculations.calculateRunningAdvanceBalance(
                member = member,
                allAttendance = attendance,
                allAdvances = advances
            )
            val isSettled = runningBalance <= 0
            val advanceStatusText = when {
                runningBalance > 0 -> "Advance due: ${formatInr(runningBalance.toDouble())}"
                runningBalance < 0 -> "Credit: ${formatInr((-runningBalance).toDouble())}"
                else -> "Settled"
            }
            TodayStaffRowUi(
                member = member,
                status = status,
                overtimeHours = record?.overtimeHours ?: 0f,
                note = record?.note ?: "",
                runningAdvanceBalance = runningBalance,
                advanceStatusText = advanceStatusText,
                isAdvanceSettled = isSettled
            )
        }

        TodayStaffUiState(
            selectedEpochDay = epochDay,
            dateLabel = StaffCalculations.formatDateFull(epochDay),
            isToday = epochDay == StaffCalculations.todayEpochDay(),
            presentCount = presentCount,
            absentCount = absentCount,
            halfCount = halfCount,
            leaveCount = leaveCount,
            notMarkedCount = notMarkedCount,
            rows = rows
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            TodayStaffUiState(
                selectedEpochDay = initialTodayEpochDay,
                dateLabel = StaffCalculations.formatDateFull(initialTodayEpochDay),
                isToday = true,
                presentCount = 0,
                absentCount = 0,
                halfCount = 0,
                leaveCount = 0,
                notMarkedCount = 0,
                rows = emptyList()
            )
        )

    val weekUiState: StateFlow<WeekStaffUiState> = combine(
        repository.staffMembers,
        repository.attendanceRecords,
        repository.advanceEntries,
        _selectedWeekStartEpochDay
    ) { members, attendance, advances, weekStart ->
        val weekEnd = weekStart + 6L
        val staffIdsWithWeekRecords = HashSet<String>()
        for (rec in attendance) {
            if (rec.dateEpochDay in weekStart..weekEnd) staffIdsWithWeekRecords.add(rec.staffId)
        }
        for (adv in advances) {
            if (adv.dateEpochDay in weekStart..weekEnd) staffIdsWithWeekRecords.add(adv.staffId)
        }

        val relevantMembers = members.filter { it.isActive || it.id in staffIdsWithWeekRecords }
        val rows = relevantMembers.map { member ->
            StaffCalculations.computeWeeklyRow(
                member = member,
                weekStartEpochDay = weekStart,
                allAttendance = attendance,
                allAdvances = advances
            )
        }

        val totalEarned = rows.sumOf { it.earned }
        val totalAdvances = rows.sumOf { it.advancesGivenThisWeek }
        val totalNetToPay = rows.sumOf { row ->
            if (row.member.worksAgainstAdvance) 0 else row.netToPay
        }

        WeekStaffUiState(
            weekStartEpochDay = weekStart,
            weekEndEpochDay = weekEnd,
            weekRangeLabel = StaffCalculations.formatWeekRange(weekStart),
            rows = rows,
            totalEarned = totalEarned,
            totalAdvancesThisWeek = totalAdvances,
            totalNetToPay = totalNetToPay
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            WeekStaffUiState(
                weekStartEpochDay = StaffCalculations.weekStartMonday(initialTodayEpochDay),
                weekEndEpochDay = StaffCalculations.weekEndSunday(initialTodayEpochDay),
                weekRangeLabel = StaffCalculations.formatWeekRange(StaffCalculations.weekStartMonday(initialTodayEpochDay)),
                rows = emptyList(),
                totalEarned = 0,
                totalAdvancesThisWeek = 0,
                totalNetToPay = 0
            )
        )

    val peopleSummaries: StateFlow<List<StaffPersonSummaryUi>> = combine(
        repository.staffMembers,
        repository.attendanceRecords,
        repository.advanceEntries
    ) { members, attendance, advances ->
        members.map { member ->
            val staffAtt = attendance.filter { it.staffId == member.id }
            val staffAdv = advances.filter { it.staffId == member.id }
            val given = staffAdv.filter { it.amount > 0 }.sumOf { it.amount }
            val repaid = staffAdv.filter { it.amount < 0 }.sumOf { -it.amount }
            val earned = StaffCalculations.calculateEarningsForRecords(member.dailyWage, staffAtt)
            val balance = StaffCalculations.calculateRunningAdvanceBalance(
                member = member,
                allAttendance = staffAtt,
                allAdvances = staffAdv
            )
            StaffPersonSummaryUi(
                member = member,
                runningAdvanceBalance = balance,
                totalEarnedAllTime = earned,
                totalAdvancesAllTime = given,
                totalRepaymentsAllTime = repaid
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val detailUiState: StateFlow<StaffDetailUiState?> = combine(
        repository.staffMembers,
        repository.attendanceRecords,
        repository.advanceEntries,
        _selectedDetailStaffId,
        _selectedDetailMonthEpochDay
    ) { members, attendance, advances, staffId, monthEpoch ->
        val member = members.firstOrNull { it.id == staffId } ?: return@combine null
        val staffAtt = attendance.filter { it.staffId == member.id }
        val staffAdv = advances
            .filter { it.staffId == member.id }
            .sortedWith(compareByDescending<AdvanceEntry> { it.dateEpochDay }.thenByDescending { it.createdAtMillis })

        val (leadingEmpty, calendarDays) = StaffCalculations.buildMonthCalendar(monthEpoch, staffAtt)
        val given = staffAdv.filter { it.amount > 0 }.sumOf { it.amount }
        val repaid = staffAdv.filter { it.amount < 0 }.sumOf { -it.amount }
        val earned = StaffCalculations.calculateEarningsForRecords(member.dailyWage, staffAtt)
        val balance = StaffCalculations.calculateRunningAdvanceBalance(
            member = member,
            allAttendance = staffAtt,
            allAdvances = staffAdv
        )

        StaffDetailUiState(
            member = member,
            monthYearEpochDay = monthEpoch,
            monthTitle = StaffCalculations.formatMonthTitle(monthEpoch),
            leadingEmptyCells = leadingEmpty,
            calendarDays = calendarDays,
            advances = staffAdv,
            runningAdvanceBalance = balance,
            totalEarnedAllTime = earned,
            totalAdvancesAllTime = given,
            totalRepaymentsAllTime = repaid
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun selectSubTab(tab: StaffSubTab) {
        _selectedSubTab.value = tab
    }

    fun selectEpochDay(epochDay: Long) {
        _selectedEpochDay.value = epochDay
    }

    fun shiftSelectedDay(deltaDays: Int) {
        _selectedEpochDay.value = _selectedEpochDay.value + deltaDays.toLong()
    }

    fun shiftSelectedWeek(deltaWeeks: Int) {
        _selectedWeekStartEpochDay.value = _selectedWeekStartEpochDay.value + (deltaWeeks * 7L)
    }

    fun openPersonDetail(staffId: String) {
        _selectedDetailMonthEpochDay.value = StaffCalculations.monthStartEpochDay(_selectedEpochDay.value)
        _selectedDetailStaffId.value = staffId
    }

    fun closePersonDetail() {
        _selectedDetailStaffId.value = null
    }

    fun shiftDetailMonth(deltaMonths: Int) {
        _selectedDetailMonthEpochDay.value = StaffCalculations.shiftMonthEpochDay(
            _selectedDetailMonthEpochDay.value,
            deltaMonths
        )
    }

    fun setAttendance(
        staffId: String,
        status: AttendanceStatus,
        epochDay: Long = _selectedEpochDay.value,
        overtimeHours: Float? = null,
        note: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentRow = todayUiState.value.rows.firstOrNull { it.member.id == staffId }
            val resolvedOt = overtimeHours ?: if (_selectedEpochDay.value == epochDay) currentRow?.overtimeHours ?: 0f else 0f
            val resolvedNote = note ?: if (_selectedEpochDay.value == epochDay) currentRow?.note ?: "" else ""
            repository.setAttendance(
                staffId = staffId,
                dateEpochDay = epochDay,
                status = status,
                overtimeHours = resolvedOt,
                note = resolvedNote
            )
        }
    }

    fun updateOvertimeAndNote(
        staffId: String,
        currentStatus: AttendanceStatus?,
        overtimeHours: Float,
        note: String,
        epochDay: Long = _selectedEpochDay.value
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setAttendance(
                staffId = staffId,
                dateEpochDay = epochDay,
                status = currentStatus ?: AttendanceStatus.PRESENT,
                overtimeHours = overtimeHours.coerceAtLeast(0f),
                note = note
            )
        }
    }

    fun markAllPresentForSelectedDay() {
        val activeIds = todayUiState.value.rows.map { it.member.id }
        val day = _selectedEpochDay.value
        if (activeIds.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.markAllPresent(activeIds, day)
        }
    }

    fun saveStaffMember(member: StaffMember) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveStaffMember(member)
        }
    }

    fun deleteStaffMemberKeepingHistory(staffId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (_selectedDetailStaffId.value == staffId) {
                _selectedDetailStaffId.value = null
            }
            repository.deleteStaffMemberKeepingHistory(staffId)
        }
    }

    fun recordAdvanceOrRepayment(
        staffId: String,
        amount: Int,
        note: String,
        epochDay: Long = StaffCalculations.todayEpochDay()
    ) {
        if (amount == 0) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.addAdvanceEntry(
                AdvanceEntry(
                    id = UUID.randomUUID().toString(),
                    staffId = staffId,
                    dateEpochDay = epochDay,
                    amount = amount,
                    note = note.trim()
                )
            )
        }
    }

    fun deleteAdvanceEntry(entryId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteAdvanceEntry(entryId)
        }
    }

    fun buildWeeklyShareText(): String {
        val state = weekUiState.value
        return buildString {
            append("Staff Weekly Pay (${state.weekRangeLabel})\n")
            for (row in state.rows) {
                val otText = if (row.overtimeHours > 0f) " ${formatOtHours(row.overtimeHours)}OT" else ""
                append("- ${row.member.name} (${row.member.role.label}): ")
                append("${row.presentDays}P ${row.halfDays}H ${row.absentDays}A$otText | ")
                append("Earned ${formatInr(row.earned.toDouble())} | ")
                append("Adv ${formatInr(row.advancesGivenThisWeek.toDouble())} | ")
                when {
                    row.member.worksAgainstAdvance -> {
                        append("Net Pay ₹0 (Adv bal ${formatInr(row.overallRunningBalance.toDouble())})")
                    }
                    row.owesYouAmount > 0 -> {
                        append("Owes you ${formatInr(row.owesYouAmount.toDouble())}")
                    }
                    else -> {
                        append("Net Pay ${formatInr(row.netToPay.toDouble())}")
                    }
                }
                append('\n')
            }
            append("Total Earned: ${formatInr(state.totalEarned.toDouble())} | ")
            append("Total Net to Pay: ${formatInr(state.totalNetToPay.toDouble())}")
        }.trim()
    }

    private fun formatOtHours(hours: Float): String {
        val rounded = hours.toInt()
        return if (hours == rounded.toFloat()) "${rounded}h" else "${hours}h"
    }
}
