package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.calculator.StaffCalculations
import com.example.domain.calculator.formatInr
import com.example.model.AttendanceStatus
import com.example.model.StaffDetailUiState
import com.example.model.StaffMember
import com.example.model.StaffPersonSummaryUi
import com.example.model.StaffSubTab
import com.example.model.TodayStaffRowUi
import com.example.model.TodayStaffUiState
import com.example.model.WeekStaffRowUi
import com.example.model.WeekStaffUiState
import com.example.ui.components.WorkshopEmptyStateView
import com.example.ui.theme.Dimens
import com.example.ui.theme.StatusAmberBgDark
import com.example.ui.theme.StatusAmberBgLight
import com.example.ui.theme.StatusAmberTextDark
import com.example.ui.theme.StatusAmberTextLight
import com.example.ui.theme.StatusBlueBgDark
import com.example.ui.theme.StatusBlueBgLight
import com.example.ui.theme.StatusBlueTextDark
import com.example.ui.theme.StatusBlueTextLight
import com.example.ui.theme.StatusGreenBgDark
import com.example.ui.theme.StatusGreenBgLight
import com.example.ui.theme.StatusGreenDark
import com.example.ui.theme.StatusGreenLight
import com.example.ui.theme.WorkshopBlack
import com.example.ui.theme.WorkshopRed
import com.example.ui.theme.WorkshopRedBright
import com.example.ui.theme.WorkshopRedContainerDark
import com.example.ui.theme.WorkshopRedTint
import com.example.ui.theme.WorkshopYellow

private val StaffCardShape = Dimens.CardShape
private val StaffPillShape = RoundedCornerShape(8.dp)
private val StaffBtnShape = RoundedCornerShape(9.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffScreen(
    selectedSubTab: StaffSubTab,
    todayUiState: TodayStaffUiState,
    weekUiState: WeekStaffUiState,
    peopleSummaries: List<StaffPersonSummaryUi>,
    detailUiState: StaffDetailUiState?,
    allStaff: List<StaffMember>,
    onSelectSubTab: (StaffSubTab) -> Unit,
    onShiftDay: (Int) -> Unit,
    onSelectDay: (Long) -> Unit,
    onSetAttendance: (staffId: String, status: AttendanceStatus, epochDay: Long) -> Unit,
    onUpdateOvertimeAndNote: (staffId: String, currentStatus: AttendanceStatus?, hours: Float, note: String) -> Unit,
    onMarkAllPresent: () -> Unit,
    onShiftWeek: (Int) -> Unit,
    onOpenDetail: (String) -> Unit,
    onCloseDetail: () -> Unit,
    onShiftDetailMonth: (Int) -> Unit,
    onSaveStaffMember: (StaffMember) -> Unit,
    onDeleteStaffMember: (String) -> Unit,
    onRecordAdvanceOrRepayment: (staffId: String, amount: Int, note: String) -> Unit,
    onDeleteAdvanceEntry: (String) -> Unit,
    onBuildWeeklyShareText: () -> String,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f

    var showDatePicker by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<StaffMember?>(null) }
    var showAddStaffDialog by remember { mutableStateOf(false) }
    var pendingDeleteMember by remember { mutableStateOf<StaffMember?>(null) }
    var editingOtRow by remember { mutableStateOf<TodayStaffRowUi?>(null) }
    var showQuickActionDialog by remember { mutableStateOf(false) }

    val activeStaff = remember(allStaff) { allStaff.filter { it.isActive } }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .padding(horizontal = Dimens.ScreenHorizontalPadding, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 3-tab selector: Today, Week, People
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceVariant, StaffPillShape)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StaffSubTab.entries.forEach { tab ->
                    val isSelected = selectedSubTab == tab
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .background(
                                if (isSelected) WorkshopYellow else Color.Transparent,
                                StaffPillShape
                            )
                            .clickable { onSelectSubTab(tab) }
                            .testTag(tab.testTag)
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 13.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSelected) WorkshopBlack else colors.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            when (selectedSubTab) {
                StaffSubTab.TODAY -> {
                    TodayStaffTabContent(
                        state = todayUiState,
                        isDark = isDark,
                        onPrevDay = { onShiftDay(-1) },
                        onNextDay = { onShiftDay(1) },
                        onOpenDatePicker = { showDatePicker = true },
                        onJumpToday = { onSelectDay(StaffCalculations.todayEpochDay()) },
                        onMarkAllPresent = onMarkAllPresent,
                        onSetStatus = { staffId, status ->
                            onSetAttendance(staffId, status, todayUiState.selectedEpochDay)
                        },
                        onEditOtNote = { row -> editingOtRow = row },
                        onAddFirstStaff = {
                            editingMember = null
                            showAddStaffDialog = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                StaffSubTab.WEEK -> {
                    WeekStaffTabContent(
                        state = weekUiState,
                        isDark = isDark,
                        onPrevWeek = { onShiftWeek(-1) },
                        onNextWeek = { onShiftWeek(1) },
                        onShareWeek = {
                            val text = onBuildWeeklyShareText()
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, "Share Weekly Pay"))
                            }.onFailure {
                                onNotifyMessage("Unable to open share sheet")
                            }
                        },
                        onAddFirstStaff = {
                            editingMember = null
                            showAddStaffDialog = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                StaffSubTab.PEOPLE -> {
                    PeopleStaffTabContent(
                        people = peopleSummaries,
                        isDark = isDark,
                        onAddStaff = {
                            editingMember = null
                            showAddStaffDialog = true
                        },
                        onOpenPerson = onOpenDetail,
                        onEditPerson = { member ->
                            editingMember = member
                            showAddStaffDialog = true
                        },
                        onDeletePerson = { member -> pendingDeleteMember = member },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Floating "+" quick action button for "Give advance" and "Mark absent"
        val fabBottomPadding = if (selectedSubTab == StaffSubTab.WEEK && weekUiState.rows.isNotEmpty()) {
            78.dp
        } else {
            16.dp
        }
        FloatingActionButton(
            onClick = {
                if (activeStaff.isEmpty()) {
                    editingMember = null
                    showAddStaffDialog = true
                } else {
                    showQuickActionDialog = true
                }
            },
            containerColor = WorkshopRed,
            contentColor = Color.White,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = fabBottomPadding)
                .testTag("staff_quick_fab")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = if (activeStaff.isEmpty()) "Add Staff" else "Quick Advance or Absent"
            )
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = StaffCalculations.utcMillisFromEpochDay(todayUiState.selectedEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ms = pickerState.selectedDateMillis
                        if (ms != null) {
                            onSelectDay(StaffCalculations.epochDayFromUtcMillis(ms))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showAddStaffDialog) {
        StaffMemberEditorDialog(
            initialMember = editingMember,
            onDismiss = {
                showAddStaffDialog = false
                editingMember = null
            },
            onSave = { updated ->
                onSaveStaffMember(updated)
                showAddStaffDialog = false
                editingMember = null
                onNotifyMessage("Saved ${updated.name}")
            }
        )
    }

    val deleteTarget = pendingDeleteMember
    if (deleteTarget != null) {
        StaffDeleteConfirmDialog(
            member = deleteTarget,
            onDismiss = { pendingDeleteMember = null },
            onConfirmDelete = {
                onDeleteStaffMember(deleteTarget.id)
                pendingDeleteMember = null
                onNotifyMessage("Removed ${deleteTarget.name}")
            }
        )
    }

    val otRow = editingOtRow
    if (otRow != null) {
        StaffOvertimeNoteDialog(
            staffName = otRow.member.name,
            initialHours = otRow.overtimeHours,
            initialNote = otRow.note,
            onDismiss = { editingOtRow = null },
            onSave = { hours, note ->
                onUpdateOvertimeAndNote(otRow.member.id, otRow.status, hours, note)
                editingOtRow = null
            }
        )
    }

    if (showQuickActionDialog) {
        StaffQuickActionDialog(
            activeStaff = activeStaff,
            selectedDayLabel = todayUiState.dateLabel,
            onDismiss = { showQuickActionDialog = false },
            onGiveAdvance = { staffId, amount, note ->
                onRecordAdvanceOrRepayment(staffId, amount, note)
                showQuickActionDialog = false
                onNotifyMessage("Advance ${formatInr(amount.toDouble())} saved")
            },
            onMarkAbsent = { staffId ->
                onSetAttendance(staffId, AttendanceStatus.ABSENT, todayUiState.selectedEpochDay)
                showQuickActionDialog = false
                onNotifyMessage("Marked absent for ${todayUiState.dateLabel}")
            }
        )
    }

    if (detailUiState != null) {
        StaffPersonDetailSheet(
            detail = detailUiState,
            onDismiss = onCloseDetail,
            onEditMember = { member ->
                editingMember = member
                showAddStaffDialog = true
            },
            onShiftMonth = onShiftDetailMonth,
            onSetAttendanceForDate = { epochDay, status ->
                onSetAttendance(detailUiState.member.id, status, epochDay)
            },
            onRecordAdvanceOrRepayment = { amount, note ->
                onRecordAdvanceOrRepayment(detailUiState.member.id, amount, note)
                onNotifyMessage(if (amount > 0) "Advance added" else "Repayment added")
            },
            onDeleteAdvanceEntry = onDeleteAdvanceEntry
        )
    }
}

@Composable
private fun TodayStaffTabContent(
    state: TodayStaffUiState,
    isDark: Boolean,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenDatePicker: () -> Unit,
    onJumpToday: () -> Unit,
    onMarkAllPresent: () -> Unit,
    onSetStatus: (String, AttendanceStatus) -> Unit,
    onEditOtNote: (TodayStaffRowUi) -> Unit,
    onAddFirstStaff: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Date & summary header card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface, StaffCardShape)
                .border(1.dp, colors.outlineVariant, StaffCardShape)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onPrevDay,
                    modifier = Modifier.size(44.dp).testTag("staff_prev_day_btn")
                ) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Previous day")
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .background(colors.surfaceVariant, StaffPillShape)
                        .clickable(onClick = onOpenDatePicker)
                        .padding(horizontal = 10.dp)
                        .testTag("staff_date_picker_btn")
                ) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = state.dateLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onNextDay,
                    modifier = Modifier.size(44.dp).testTag("staff_next_day_btn")
                ) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Next day")
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Present ${state.presentCount}, Absent ${state.absentCount}, Not marked ${state.notMarkedCount}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface
                    )
                    if (!state.isToday) {
                        Text(
                            text = "Tap to jump back to Today",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                            modifier = Modifier
                                .clickable(onClick = onJumpToday)
                                .padding(top = 2.dp)
                        )
                    }
                }

                if (state.rows.isNotEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .background(WorkshopYellow, StaffBtnShape)
                            .clickable(onClick = onMarkAllPresent)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("staff_mark_all_present_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Default.DoneAll,
                                contentDescription = null,
                                tint = WorkshopBlack,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Mark all present",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = WorkshopBlack
                            )
                        }
                    }
                }
            }
        }

        if (state.rows.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                WorkshopEmptyStateView(
                    title = "No active staff yet",
                    subtitle = "Add your workshop painters, denters, and helpers to mark daily attendance and weekly wages.",
                    art = {
                        Icon(
                            Icons.Default.Group,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(54.dp)
                        )
                    },
                    action = {
                        Button(
                            onClick = onAddFirstStaff,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WorkshopRed,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("staff_empty_add_btn")
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add your first staff member", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        } else {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 84.dp),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                items(
                    items = state.rows,
                    key = { it.member.id },
                    contentType = { "today_staff_card" }
                ) { row ->
                    TodayStaffCard(
                        row = row,
                        isDark = isDark,
                        onSetStatus = { status -> onSetStatus(row.member.id, status) },
                        onEditOtNote = { onEditOtNote(row) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayStaffCard(
    row: TodayStaffRowUi,
    isDark: Boolean,
    onSetStatus: (AttendanceStatus) -> Unit,
    onEditOtNote: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val advBg = when {
        row.runningAdvanceBalance > 0 -> if (isDark) WorkshopRedContainerDark else WorkshopRedTint
        else -> if (isDark) StatusGreenBgDark else StatusGreenBgLight
    }
    val advFg = when {
        row.runningAdvanceBalance > 0 -> if (isDark) WorkshopRedBright else WorkshopRed
        else -> if (isDark) StatusGreenDark else StatusGreenLight
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, StaffCardShape)
            .border(1.dp, colors.outlineVariant, StaffCardShape)
            .padding(10.dp)
            .testTag("today_staff_card_${row.member.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = row.member.name,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .background(colors.surfaceVariant, StaffPillShape)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = row.member.role.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${formatInr(row.member.dailyWage.toDouble())}/day" +
                        if (row.member.worksAgainstAdvance) " • Against Advance" else "",
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .background(advBg, StaffPillShape)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = row.advanceStatusText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = advFg
                )
            }
        }

        // 4 big tap buttons: Present, Absent, Half, Leave
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AttendanceStatus.entries.forEach { st ->
                val selected = row.status == st
                val (bg, fg) = attendanceButtonColors(st, selected, isDark, colors)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .background(bg, StaffBtnShape)
                        .clickable { onSetStatus(st) }
                        .testTag("att_btn_${row.member.id}_${st.name.lowercase()}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = st.label,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = fg,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Optional overtime & daily note strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceVariant, StaffPillShape)
                .clickable(onClick = onEditOtNote)
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .testTag("today_ot_note_${row.member.id}")
        ) {
            Icon(
                Icons.Default.Schedule,
                contentDescription = "Overtime and Note",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            val otSummary = buildString {
                if (row.overtimeHours > 0f) {
                    val hStr = if (row.overtimeHours == row.overtimeHours.toInt().toFloat()) {
                        "${row.overtimeHours.toInt()}h OT"
                    } else {
                        "${row.overtimeHours}h OT"
                    }
                    append(hStr)
                }
                if (row.note.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(row.note)
                }
                if (isEmpty()) append("Add overtime or note (optional)")
            }
            Text(
                text = otSummary,
                fontSize = 12.sp,
                color = if (row.overtimeHours > 0f || row.note.isNotBlank()) colors.onSurface else colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.Default.Edit,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun WeekStaffTabContent(
    state: WeekStaffUiState,
    isDark: Boolean,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onShareWeek: () -> Unit,
    onAddFirstStaff: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Week selector & share header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface, StaffCardShape)
                .border(1.dp, colors.outlineVariant, StaffCardShape)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            IconButton(
                onClick = onPrevWeek,
                modifier = Modifier.size(44.dp).testTag("staff_prev_week_btn")
            ) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous week")
            }
            Text(
                text = state.weekRangeLabel,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onNextWeek,
                modifier = Modifier.size(44.dp).testTag("staff_next_week_btn")
            ) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Next week")
            }
            if (state.rows.isNotEmpty()) {
                IconButton(
                    onClick = onShareWeek,
                    modifier = Modifier.size(44.dp).testTag("staff_share_week_btn")
                ) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = "Share weekly summary",
                        tint = colors.primary
                    )
                }
            }
        }

        if (state.rows.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                WorkshopEmptyStateView(
                    title = "No weekly pay data yet",
                    subtitle = "Add your staff members and mark attendance to see weekly pay and advance deductions.",
                    art = {
                        Icon(
                            Icons.Default.Group,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(54.dp)
                        )
                    },
                    action = {
                        Button(
                            onClick = onAddFirstStaff,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WorkshopRed,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Add your first staff member", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        } else {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                items(
                    items = state.rows,
                    key = { it.member.id },
                    contentType = { "week_staff_card" }
                ) { row ->
                    WeekStaffCard(row = row, isDark = isDark)
                }
            }

            // Bottom totals bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface, StaffCardShape)
                    .border(1.dp, colors.outlineVariant, StaffCardShape)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("week_totals_bar")
            ) {
                Column {
                    Text("Total Earned", fontSize = 11.sp, color = colors.onSurfaceVariant)
                    Text(
                        text = formatInr(state.totalEarned.toDouble()),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Week Advances", fontSize = 11.sp, color = colors.onSurfaceVariant)
                    Text(
                        text = formatInr(state.totalAdvancesThisWeek.toDouble()),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Total Net to Pay", fontSize = 11.sp, color = colors.onSurfaceVariant)
                    Text(
                        text = formatInr(state.totalNetToPay.toDouble()),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.totalNetToPay < 0) {
                            if (isDark) WorkshopRedBright else WorkshopRed
                        } else {
                            if (isDark) StatusGreenDark else StatusGreenLight
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekStaffCard(
    row: WeekStaffRowUi,
    isDark: Boolean
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, StaffCardShape)
            .border(1.dp, colors.outlineVariant, StaffCardShape)
            .padding(10.dp)
            .testTag("week_staff_card_${row.member.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = row.member.name,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .background(colors.surfaceVariant, StaffPillShape)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = row.member.role.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            Text(
                text = "${formatInr(row.member.dailyWage.toDouble())}/day",
                fontSize = 12.sp,
                color = colors.onSurfaceVariant
            )
        }

        val otLabel = if (row.overtimeHours > 0f) {
            val h = if (row.overtimeHours == row.overtimeHours.toInt().toFloat()) {
                "${row.overtimeHours.toInt()}h OT"
            } else {
                "${row.overtimeHours}h OT"
            }
            "  •  $h"
        } else {
            ""
        }
        Text(
            text = "${row.presentDays}P  ${row.halfDays}H  ${row.absentDays}A  ${row.leaveDays}L$otLabel",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariant
        )

        // 7-day Monday..Sunday strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row.dayCells.forEach { cell ->
                val (bg, fg) = when (cell.status) {
                    AttendanceStatus.PRESENT -> if (isDark) StatusGreenBgDark to StatusGreenDark else StatusGreenBgLight to StatusGreenLight
                    AttendanceStatus.HALF_DAY -> if (isDark) StatusAmberBgDark to StatusAmberTextDark else StatusAmberBgLight to StatusAmberTextLight
                    AttendanceStatus.ABSENT -> if (isDark) WorkshopRedContainerDark to WorkshopRedBright else WorkshopRedTint to WorkshopRed
                    AttendanceStatus.LEAVE -> if (isDark) StatusBlueBgDark to StatusBlueTextDark else StatusBlueBgLight to StatusBlueTextLight
                    null -> colors.surfaceVariant to colors.onSurfaceVariant
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .background(bg, StaffPillShape)
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        text = cell.dayLetter,
                        fontSize = 10.sp,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        text = cell.badgeCode,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = fg
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Earned", fontSize = 11.sp, color = colors.onSurfaceVariant)
                Text(
                    text = formatInr(row.earned.toDouble()),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (row.repaymentsThisWeek > 0) "Adv (-Repaid)" else "Advances",
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = if (row.repaymentsThisWeek > 0) {
                        "${formatInr(row.advancesGivenThisWeek.toDouble())} (-${formatInr(row.repaymentsThisWeek.toDouble())})"
                    } else {
                        formatInr(row.advancesGivenThisWeek.toDouble())
                    },
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text("Net to Pay", fontSize = 11.sp, color = colors.onSurfaceVariant)
                when {
                    row.member.worksAgainstAdvance -> {
                        Text(
                            text = "₹0",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                    }
                    row.owesYouAmount > 0 -> {
                        Text(
                            text = "Owes you ${formatInr(row.owesYouAmount.toDouble())}",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) WorkshopRedBright else WorkshopRed
                        )
                    }
                    else -> {
                        Text(
                            text = formatInr(row.netToPay.toDouble()),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) StatusGreenDark else StatusGreenLight
                        )
                    }
                }
            }
        }

        if (row.advanceAdjustmentNote.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isDark) StatusAmberBgDark else StatusAmberBgLight,
                        StaffPillShape
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = row.advanceAdjustmentNote,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) StatusAmberTextDark else StatusAmberTextLight
                )
            }
        } else if (!row.member.worksAgainstAdvance && row.overallRunningBalance > 0) {
            Text(
                text = "Total advance balance: ${formatInr(row.overallRunningBalance.toDouble())}",
                fontSize = 11.5.sp,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PeopleStaffTabContent(
    people: List<StaffPersonSummaryUi>,
    isDark: Boolean,
    onAddStaff: () -> Unit,
    onOpenPerson: (String) -> Unit,
    onEditPerson: (StaffMember) -> Unit,
    onDeletePerson: (StaffMember) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Staff Directory (${people.size})",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            Button(
                onClick = onAddStaff,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WorkshopRed,
                    contentColor = Color.White
                ),
                shape = StaffBtnShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.heightIn(min = 42.dp).testTag("staff_add_person_btn")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Staff", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (people.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                WorkshopEmptyStateView(
                    title = "Add your first staff member",
                    subtitle = "Save staff names, roles, daily wages, and track daily attendance & cash advances.",
                    art = {
                        Icon(
                            Icons.Default.Group,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(54.dp)
                        )
                    },
                    action = {
                        Button(
                            onClick = onAddStaff,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WorkshopRed,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Add Staff", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        } else {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 84.dp),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                items(
                    items = people,
                    key = { it.member.id },
                    contentType = { "people_staff_card" }
                ) { person ->
                    val member = person.member
                    val balBg = if (person.runningAdvanceBalance > 0) {
                        if (isDark) WorkshopRedContainerDark else WorkshopRedTint
                    } else {
                        if (isDark) StatusGreenBgDark else StatusGreenBgLight
                    }
                    val balFg = if (person.runningAdvanceBalance > 0) {
                        if (isDark) WorkshopRedBright else WorkshopRed
                    } else {
                        if (isDark) StatusGreenDark else StatusGreenLight
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surface, StaffCardShape)
                            .border(1.dp, colors.outlineVariant, StaffCardShape)
                            .clickable { onOpenPerson(member.id) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("staff_person_card_${member.id}")
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = member.name,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box(
                                    modifier = Modifier
                                        .background(colors.surfaceVariant, StaffPillShape)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = member.role.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                if (!member.isActive) {
                                    Box(
                                        modifier = Modifier
                                            .background(colors.surfaceVariant, StaffPillShape)
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "Inactive",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            val phoneInfo = if (member.phone.isNotBlank()) " • ${member.phone}" else ""
                            Text(
                                text = "${formatInr(member.dailyWage.toDouble())}/day$phoneInfo" +
                                    if (member.worksAgainstAdvance) " • Advance Worker" else "",
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariant
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(balBg, StaffPillShape)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = when {
                                            person.runningAdvanceBalance > 0 -> "Advance due: ${formatInr(person.runningAdvanceBalance.toDouble())}"
                                            person.runningAdvanceBalance < 0 -> "Credit: ${formatInr((-person.runningAdvanceBalance).toDouble())}"
                                            else -> "Settled"
                                        },
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = balFg
                                    )
                                }
                                Text(
                                    text = "Earned: ${formatInr(person.totalEarnedAllTime.toDouble())}",
                                    fontSize = 11.5.sp,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = { onEditPerson(member) },
                            modifier = Modifier.size(44.dp).testTag("staff_edit_${member.id}")
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Edit ${member.name}",
                                tint = colors.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onDeletePerson(member) },
                            modifier = Modifier.size(44.dp).testTag("staff_delete_${member.id}")
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Remove ${member.name}",
                                tint = WorkshopRed
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun attendanceButtonColors(
    status: AttendanceStatus,
    selected: Boolean,
    isDark: Boolean,
    colors: androidx.compose.material3.ColorScheme
): Pair<Color, Color> {
    if (!selected) return colors.surfaceVariant to colors.onSurfaceVariant
    return when (status) {
        AttendanceStatus.PRESENT -> if (isDark) StatusGreenDark to WorkshopBlack else StatusGreenLight to Color.White
        AttendanceStatus.ABSENT -> if (isDark) WorkshopRedBright to WorkshopBlack else WorkshopRed to Color.White
        AttendanceStatus.HALF_DAY -> WorkshopYellow to WorkshopBlack
        AttendanceStatus.LEAVE -> if (isDark) StatusBlueTextDark to WorkshopBlack else StatusBlueTextLight to Color.White
    }
}
