package com.example

import com.example.domain.calculator.StaffCalculations
import com.example.model.AdvanceEntry
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.StaffMember
import com.example.model.StaffRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StaffCalculationsTest {

    // Monday 2026-12-07 UTC epoch day
    private val mondayEpochDay = StaffCalculations.ymdToEpochDay(2026, 11, 7)

    private fun worker(
        id: String = "s1",
        wage: Int = 600,
        worksAgainstAdvance: Boolean = false
    ) = StaffMember(
        id = id,
        name = "Raju",
        phone = "9876543210",
        role = StaffRole.PAINTER,
        dailyWage = wage,
        isActive = true,
        worksAgainstAdvance = worksAgainstAdvance
    )

    @Test
    fun mondayToSundayBoundsAreCorrect() {
        assertEquals(0, StaffCalculations.dayOfWeekMon0(mondayEpochDay))
        assertEquals(mondayEpochDay, StaffCalculations.weekStartMonday(mondayEpochDay + 3))
        assertEquals(mondayEpochDay + 6, StaffCalculations.weekEndSunday(mondayEpochDay + 3))
    }

    @Test
    fun fullWeekPresentCalculatesCorrectPay() {
        val m = worker(wage = 600)
        val records = (0L..6L).map { offset ->
            AttendanceRecord(
                staffId = m.id,
                dateEpochDay = mondayEpochDay + offset,
                status = AttendanceStatus.PRESENT
            )
        }
        val row = StaffCalculations.computeWeeklyRow(m, mondayEpochDay, records, emptyList())
        assertEquals(7, row.presentDays)
        assertEquals(0, row.halfDays)
        assertEquals(0, row.absentDays)
        assertEquals(4200, row.earned)
        assertEquals(4200, row.netToPay)
        assertEquals(0, row.owesYouAmount)
    }

    @Test
    fun oneAbsentDeductsOneDayWage() {
        val m = worker(wage = 600)
        val records = (0L..6L).map { offset ->
            AttendanceRecord(
                staffId = m.id,
                dateEpochDay = mondayEpochDay + offset,
                status = if (offset == 6L) AttendanceStatus.ABSENT else AttendanceStatus.PRESENT
            )
        }
        val row = StaffCalculations.computeWeeklyRow(m, mondayEpochDay, records, emptyList())
        assertEquals(6, row.presentDays)
        assertEquals(1, row.absentDays)
        assertEquals(3600, row.earned)
        assertEquals(3600, row.netToPay)
    }

    @Test
    fun halfDayAddsFiftyPercentDailyWage() {
        val m = worker(wage = 500)
        val records = listOf(
            AttendanceRecord(staffId = m.id, dateEpochDay = mondayEpochDay, status = AttendanceStatus.PRESENT),
            AttendanceRecord(staffId = m.id, dateEpochDay = mondayEpochDay + 1, status = AttendanceStatus.PRESENT),
            AttendanceRecord(staffId = m.id, dateEpochDay = mondayEpochDay + 2, status = AttendanceStatus.PRESENT),
            AttendanceRecord(staffId = m.id, dateEpochDay = mondayEpochDay + 3, status = AttendanceStatus.PRESENT),
            AttendanceRecord(staffId = m.id, dateEpochDay = mondayEpochDay + 4, status = AttendanceStatus.PRESENT),
            AttendanceRecord(staffId = m.id, dateEpochDay = mondayEpochDay + 5, status = AttendanceStatus.HALF_DAY)
        )
        val row = StaffCalculations.computeWeeklyRow(m, mondayEpochDay, records, emptyList())
        assertEquals(5, row.presentDays)
        assertEquals(1, row.halfDays)
        assertEquals(2750, row.earned)
        assertEquals(2750, row.netToPay)
    }

    @Test
    fun overtimeHoursPayAtEightHourHourlyRate() {
        val m = worker(wage = 800)
        val records = listOf(
            AttendanceRecord(
                staffId = m.id,
                dateEpochDay = mondayEpochDay,
                status = AttendanceStatus.PRESENT,
                overtimeHours = 4f
            )
        )
        val row = StaffCalculations.computeWeeklyRow(m, mondayEpochDay, records, emptyList())
        assertEquals(4f, row.overtimeHours, 0.001f)
        // 800 daily + (4 * (800 / 8)) = 800 + 400 = 1200
        assertEquals(1200, row.earned)
        assertEquals(1200, row.netToPay)
    }

    @Test
    fun advanceGreaterThanEarningsShowsNegativeNetAndOwesYou() {
        val m = worker(wage = 500)
        val records = listOf(
            AttendanceRecord(staffId = m.id, dateEpochDay = mondayEpochDay, status = AttendanceStatus.PRESENT),
            AttendanceRecord(staffId = m.id, dateEpochDay = mondayEpochDay + 1, status = AttendanceStatus.PRESENT)
        )
        val advances = listOf(
            AdvanceEntry(
                staffId = m.id,
                dateEpochDay = mondayEpochDay,
                amount = 2500,
                note = "Family emergency"
            )
        )
        val row = StaffCalculations.computeWeeklyRow(m, mondayEpochDay, records, advances)
        assertEquals(1000, row.earned)
        assertEquals(2500, row.advancesGivenThisWeek)
        assertEquals(-1500, row.netToPay)
        assertEquals(1500, row.owesYouAmount)
    }

    @Test
    fun worksAgainstAdvanceReducesAdvanceBalanceAutomaticallyAndKeepsNetPayZero() {
        val m = worker(wage = 500, worksAgainstAdvance = true)
        val records = (0L..6L).map { offset ->
            AttendanceRecord(
                staffId = m.id,
                dateEpochDay = mondayEpochDay + offset,
                status = AttendanceStatus.PRESENT
            )
        }
        val advances = listOf(
            AdvanceEntry(
                staffId = m.id,
                dateEpochDay = mondayEpochDay - 3,
                amount = 5000,
                note = "Festival advance"
            )
        )
        val row = StaffCalculations.computeWeeklyRow(m, mondayEpochDay, records, advances)
        assertEquals(3500, row.earned)
        assertEquals(0, row.netToPay)
        assertEquals(3500, row.adjustedAgainstAdvance)
        assertEquals(1500, row.overallRunningBalance)
        assertTrue(row.advanceAdjustmentNote.contains("Wages adjusted against advance"))
        assertTrue(row.advanceAdjustmentNote.contains("₹3,500"))
        assertTrue(row.advanceAdjustmentNote.contains("₹1,500"))
    }
}
