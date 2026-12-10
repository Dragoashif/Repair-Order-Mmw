package com.example.domain.calculator

import com.example.model.AdvanceEntry
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.StaffCalendarDayUi
import com.example.model.StaffMember
import com.example.model.WeekDayCellUi
import com.example.model.WeekStaffRowUi
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * Pure JVM + Android API 24 compatible calculations and date helpers for workshop staff
 * attendance, advances, and weekly wage settlement.
 *
 * Wage & overtime formulas:
 * - Daily base earned = dailyWage * presentDays + round(dailyWage * 0.5 * halfDays)
 * - Hourly rate for overtime = dailyWage / 8.0 (standard 8-hour workshop shift)
 * - Overtime pay = round(overtimeHours * (dailyWage / 8.0))
 * - Earned = daily base earned + overtime pay
 * - Normal worker:
 *   - Weekly net advance = advances given in the week - repayments recorded in the week
 *   - Net to pay = Earned - Weekly net advance (signed; negative means "Owes you ₹X")
 *   - Overall running advance balance = all advances given - all repayments
 * - Worker with worksAgainstAdvance == true:
 *   - Wages earned are automatically deducted against their advance balance rather than paid in cash
 *   - Weekly Net to pay stays ₹0
 *   - Remaining advance balance = max(0, cumulative advances - cumulative repayments - cumulative earned)
 */
object StaffCalculations {

    private const val MILLIS_PER_DAY = 86_400_000L
    private const val STANDARD_HOURS_PER_DAY = 8.0

    fun todayEpochDay(): Long {
        val local = Calendar.getInstance()
        return ymdToEpochDay(
            year = local.get(Calendar.YEAR),
            monthZeroBased = local.get(Calendar.MONTH),
            dayOfMonth = local.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun ymdToEpochDay(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
        }
        return utc.timeInMillis / MILLIS_PER_DAY
    }

    fun epochDayFromUtcMillis(utcMillis: Long): Long =
        Math.floorDiv(utcMillis, MILLIS_PER_DAY)

    fun utcMillisFromEpochDay(epochDay: Long): Long = epochDay * MILLIS_PER_DAY

    fun epochDayToYearMonthDay(epochDay: Long): Triple<Int, Int, Int> {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MILLIS_PER_DAY
        }
        return Triple(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH)
        )
    }

    /** Returns 0 = Monday .. 6 = Sunday. (1970-01-01 was Thursday = 3) */
    fun dayOfWeekMon0(epochDay: Long): Int =
        (((epochDay + 3L) % 7L + 7L) % 7L).toInt()

    fun weekStartMonday(epochDay: Long): Long =
        epochDay - dayOfWeekMon0(epochDay).toLong()

    fun weekEndSunday(epochDay: Long): Long =
        weekStartMonday(epochDay) + 6L

    fun monthStartEpochDay(epochDay: Long): Long {
        val (year, month, _) = epochDayToYearMonthDay(epochDay)
        return ymdToEpochDay(year, month, 1)
    }

    fun shiftMonthEpochDay(epochDay: Long, deltaMonths: Int): Long {
        val (year, month, _) = epochDayToYearMonthDay(epochDay)
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return utc.timeInMillis / MILLIS_PER_DAY
    }

    fun formatDateFull(epochDay: Long): String {
        val sdf = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(epochDay * MILLIS_PER_DAY))
    }

    fun formatDateShort(epochDay: Long): String {
        val sdf = SimpleDateFormat("dd MMM", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(epochDay * MILLIS_PER_DAY))
    }

    fun formatWeekRange(weekStartEpochDay: Long): String {
        val weekEnd = weekStartEpochDay + 6L
        val (startYear, _, _) = epochDayToYearMonthDay(weekStartEpochDay)
        val (endYear, _, _) = epochDayToYearMonthDay(weekEnd)
        val startFmt = SimpleDateFormat(
            if (startYear != endYear) "dd MMM yyyy" else "dd MMM",
            Locale.US
        ).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val endFmt = SimpleDateFormat("dd MMM yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return "${startFmt.format(Date(weekStartEpochDay * MILLIS_PER_DAY))} – ${endFmt.format(Date(weekEnd * MILLIS_PER_DAY))}"
    }

    fun formatMonthTitle(monthEpochDay: Long): String {
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(monthStartEpochDay(monthEpochDay) * MILLIS_PER_DAY))
    }

    fun calculateEarningsForRecords(
        dailyWage: Int,
        records: List<AttendanceRecord>
    ): Int {
        if (dailyWage <= 0) return 0
        var presentDays = 0
        var halfDays = 0
        var overtimeHours = 0.0
        for (record in records) {
            when (record.status) {
                AttendanceStatus.PRESENT -> presentDays++
                AttendanceStatus.HALF_DAY -> halfDays++
                AttendanceStatus.ABSENT, AttendanceStatus.LEAVE -> Unit
            }
            if (record.overtimeHours > 0f) {
                overtimeHours += record.overtimeHours.toDouble()
            }
        }
        val hourlyRate = dailyWage.toDouble() / STANDARD_HOURS_PER_DAY
        val rawEarned = (dailyWage.toDouble() * presentDays) +
            (dailyWage.toDouble() * 0.5 * halfDays) +
            (overtimeHours * hourlyRate)
        return rawEarned.roundToInt()
    }

    fun calculateRunningAdvanceBalance(
        member: StaffMember,
        allAttendance: List<AttendanceRecord>,
        allAdvances: List<AdvanceEntry>,
        upToEpochDayInclusive: Long = Long.MAX_VALUE
    ): Int {
        val advancesNet = allAdvances
            .filter { it.staffId == member.id && it.dateEpochDay <= upToEpochDayInclusive }
            .sumOf { it.amount }
        if (!member.worksAgainstAdvance) {
            return advancesNet
        }
        val staffRecords = allAttendance.filter {
            it.staffId == member.id && it.dateEpochDay <= upToEpochDayInclusive
        }
        val totalEarned = calculateEarningsForRecords(member.dailyWage, staffRecords)
        return (advancesNet - totalEarned).coerceAtLeast(0)
    }

    fun computeWeeklyRow(
        member: StaffMember,
        weekStartEpochDay: Long,
        allAttendance: List<AttendanceRecord>,
        allAdvances: List<AdvanceEntry>
    ): WeekStaffRowUi {
        val weekEndEpochDay = weekStartEpochDay + 6L
        val staffRecords = allAttendance.filter { it.staffId == member.id }
        val weekRecordByDay = HashMap<Long, AttendanceRecord>(7)
        var presentDays = 0
        var halfDays = 0
        var absentDays = 0
        var leaveDays = 0
        var overtimeHours = 0f

        for (rec in staffRecords) {
            if (rec.dateEpochDay in weekStartEpochDay..weekEndEpochDay) {
                weekRecordByDay[rec.dateEpochDay] = rec
                when (rec.status) {
                    AttendanceStatus.PRESENT -> presentDays++
                    AttendanceStatus.HALF_DAY -> halfDays++
                    AttendanceStatus.ABSENT -> absentDays++
                    AttendanceStatus.LEAVE -> leaveDays++
                }
                if (rec.overtimeHours > 0f) {
                    overtimeHours += rec.overtimeHours
                }
            }
        }

        val weekRecords = weekRecordByDay.values.toList()
        val earned = calculateEarningsForRecords(member.dailyWage, weekRecords)

        val staffAdvances = allAdvances.filter { it.staffId == member.id }
        var advancesGivenWeek = 0
        var repaymentsWeek = 0
        for (adv in staffAdvances) {
            if (adv.dateEpochDay in weekStartEpochDay..weekEndEpochDay) {
                if (adv.amount >= 0) advancesGivenWeek += adv.amount
                else repaymentsWeek += -adv.amount
            }
        }
        val weeklyNetAdvance = advancesGivenWeek - repaymentsWeek

        val runningBalanceAtWeekEnd = calculateRunningAdvanceBalance(
            member = member,
            allAttendance = staffRecords,
            allAdvances = staffAdvances,
            upToEpochDayInclusive = weekEndEpochDay
        )

        val netToPay: Int
        val owesYou: Int
        val adjustedAgainstAdvance: Int
        val adjustmentNote: String

        if (member.worksAgainstAdvance) {
            netToPay = 0
            owesYou = 0
            adjustedAgainstAdvance = earned
            adjustmentNote = if (runningBalanceAtWeekEnd > 0) {
                "Wages adjusted against advance: ${formatInr(earned.toDouble())}; remaining advance ${formatInr(runningBalanceAtWeekEnd.toDouble())}"
            } else {
                "Wages adjusted against advance: ${formatInr(earned.toDouble())}; advance settled"
            }
        } else {
            netToPay = earned - weeklyNetAdvance
            owesYou = if (netToPay < 0) -netToPay else 0
            adjustedAgainstAdvance = 0
            adjustmentNote = ""
        }

        val dayLetters = arrayOf("M", "T", "W", "T", "F", "S", "S")
        val cells = (0..6).map { offset ->
            val day = weekStartEpochDay + offset.toLong()
            val status = weekRecordByDay[day]?.status
            WeekDayCellUi(
                epochDay = day,
                dayLetter = dayLetters[offset],
                badgeCode = status?.shortCode ?: "-",
                status = status
            )
        }

        return WeekStaffRowUi(
            member = member,
            presentDays = presentDays,
            halfDays = halfDays,
            absentDays = absentDays,
            leaveDays = leaveDays,
            overtimeHours = overtimeHours,
            earned = earned,
            advancesGivenThisWeek = advancesGivenWeek,
            repaymentsThisWeek = repaymentsWeek,
            weeklyNetAdvance = weeklyNetAdvance,
            netToPay = netToPay,
            owesYouAmount = owesYou,
            overallRunningBalance = runningBalanceAtWeekEnd,
            adjustedAgainstAdvance = adjustedAgainstAdvance,
            advanceAdjustmentNote = adjustmentNote,
            dayCells = cells
        )
    }

    fun buildMonthCalendar(
        monthEpochDay: Long,
        staffAttendance: List<AttendanceRecord>
    ): Pair<Int, List<StaffCalendarDayUi>> {
        val (year, month, _) = epochDayToYearMonthDay(monthEpochDay)
        val firstDay = ymdToEpochDay(year, month, 1)
        val leadingEmpty = dayOfWeekMon0(firstDay)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val byDay = staffAttendance.associateBy { it.dateEpochDay }

        val days = (1..daysInMonth).map { dayNum ->
            val epoch = firstDay + (dayNum - 1).toLong()
            val rec = byDay[epoch]
            StaffCalendarDayUi(
                dayOfMonth = dayNum,
                epochDay = epoch,
                status = rec?.status,
                overtimeHours = rec?.overtimeHours ?: 0f
            )
        }
        return leadingEmpty to days
    }
}
