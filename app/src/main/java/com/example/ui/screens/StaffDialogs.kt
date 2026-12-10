package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.calculator.StaffCalculations
import com.example.domain.calculator.formatInr
import com.example.domain.calculator.sanitizeIndianPhoneInput
import com.example.model.AttendanceStatus
import com.example.model.StaffCalendarDayUi
import com.example.model.StaffDetailUiState
import com.example.model.StaffMember
import com.example.model.StaffRole
import com.example.ui.components.WorkshopTextField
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

private val DialogPillShape = RoundedCornerShape(8.dp)
private val DialogCardShape = RoundedCornerShape(10.dp)

private fun statusPillColors(
    status: AttendanceStatus?,
    isDark: Boolean,
    colors: androidx.compose.material3.ColorScheme
): Pair<Color, Color> = when (status) {
    AttendanceStatus.PRESENT -> if (isDark) StatusGreenBgDark to StatusGreenDark else StatusGreenBgLight to StatusGreenLight
    AttendanceStatus.HALF_DAY -> if (isDark) StatusAmberBgDark to StatusAmberTextDark else StatusAmberBgLight to StatusAmberTextLight
    AttendanceStatus.ABSENT -> if (isDark) WorkshopRedContainerDark to WorkshopRedBright else WorkshopRedTint to WorkshopRed
    AttendanceStatus.LEAVE -> if (isDark) StatusBlueBgDark to StatusBlueTextDark else StatusBlueBgLight to StatusBlueTextLight
    null -> colors.surfaceVariant to colors.onSurfaceVariant
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StaffMemberEditorDialog(
    initialMember: StaffMember?,
    onDismiss: () -> Unit,
    onSave: (StaffMember) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var name by remember(initialMember?.id) { mutableStateOf(initialMember?.name ?: "") }
    var phone by remember(initialMember?.id) { mutableStateOf(initialMember?.phone ?: "") }
    var role by remember(initialMember?.id) { mutableStateOf(initialMember?.role ?: StaffRole.HELPER) }
    var wageText by remember(initialMember?.id) {
        mutableStateOf(if ((initialMember?.dailyWage ?: 500) > 0) (initialMember?.dailyWage ?: 500).toString() else "")
    }
    var isActive by remember(initialMember?.id) { mutableStateOf(initialMember?.isActive ?: true) }
    var worksAgainstAdvance by remember(initialMember?.id) {
        mutableStateOf(initialMember?.worksAgainstAdvance ?: false)
    }
    var notes by remember(initialMember?.id) { mutableStateOf(initialMember?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialMember == null) "Add Staff Member" else "Edit Staff Member",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WorkshopTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (validationError != null) validationError = null
                    },
                    label = "Name",
                    placeholder = "e.g. Raju Kumar",
                    capitalization = KeyboardCapitalization.Words,
                    isRequired = true,
                    isError = validationError != null,
                    supportingText = validationError,
                    testTag = "staff_editor_name_input"
                )

                WorkshopTextField(
                    value = phone,
                    onValueChange = { phone = sanitizeIndianPhoneInput(it) },
                    label = "Phone (Optional)",
                    placeholder = "10-digit mobile",
                    keyboardType = KeyboardType.Phone,
                    testTag = "staff_editor_phone_input"
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Role",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StaffRole.entries.forEach { r ->
                            val selected = role == r
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .background(
                                        if (selected) WorkshopYellow else colors.surfaceVariant,
                                        DialogPillShape
                                    )
                                    .clickable { role = r }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("staff_role_${r.name.lowercase()}")
                            ) {
                                Text(
                                    text = r.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) WorkshopBlack else colors.onSurface
                                )
                            }
                        }
                    }
                }

                WorkshopTextField(
                    value = wageText,
                    onValueChange = { raw ->
                        wageText = raw.filter { it.isDigit() }.take(5)
                    },
                    label = "Daily Wage (₹/day)",
                    placeholder = "500",
                    prefixText = "₹",
                    keyboardType = KeyboardType.Number,
                    testTag = "staff_editor_wage_input"
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceVariant, DialogCardShape)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Active Staff",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Show on Today's daily attendance list",
                            fontSize = 11.5.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        modifier = Modifier.testTag("staff_editor_active_switch")
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceVariant, DialogCardShape)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Works against advance",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Wages earned automatically cut down their advance balance instead of paying cash",
                            fontSize = 11.5.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = worksAgainstAdvance,
                        onCheckedChange = { worksAgainstAdvance = it },
                        modifier = Modifier.testTag("staff_editor_against_advance_switch")
                    )
                }

                WorkshopTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notes (Optional)",
                    placeholder = "Any workshop note…",
                    singleLine = false,
                    maxLines = 2,
                    testTag = "staff_editor_notes_input"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        validationError = "Please enter staff name"
                        return@Button
                    }
                    val wage = wageText.toIntOrNull()?.coerceAtLeast(0) ?: 0
                    val updated = (initialMember ?: StaffMember()).copy(
                        name = trimmedName,
                        phone = sanitizeIndianPhoneInput(phone),
                        role = role,
                        dailyWage = wage,
                        isActive = isActive,
                        worksAgainstAdvance = worksAgainstAdvance,
                        notes = notes.trim()
                    )
                    onSave(updated)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = WorkshopRed,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("staff_editor_save_btn")
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
internal fun StaffDeleteConfirmDialog(
    member: StaffMember,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Remove ${member.name}?", fontWeight = FontWeight.Bold) },
        text = {
            Text(
                "They will be removed from the Staff list, but all past attendance and advance entries will remain saved in records."
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WorkshopRed,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("staff_confirm_delete_btn")
            ) {
                Text("Remove", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
internal fun StaffOvertimeNoteDialog(
    staffName: String,
    initialHours: Float,
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (Float, String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var hoursText by remember(staffName, initialHours) {
        mutableStateOf(
            if (initialHours <= 0f) ""
            else if (initialHours == initialHours.toInt().toFloat()) initialHours.toInt().toString()
            else initialHours.toString()
        )
    }
    var note by remember(staffName, initialNote) { mutableStateOf(initialNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Overtime & Note • $staffName", fontWeight = FontWeight.Bold, fontSize = 17.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WorkshopTextField(
                    value = hoursText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) {
                            hoursText = cleaned.take(5)
                        }
                    },
                    label = "Overtime Hours (optional)",
                    placeholder = "0",
                    keyboardType = KeyboardType.Decimal,
                    testTag = "staff_ot_hours_input"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("1", "2", "4", "0").forEach { preset ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .background(colors.surfaceVariant, DialogPillShape)
                                .clickable { hoursText = if (preset == "0") "" else preset }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (preset == "0") "Clear" else "+${preset}h",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface
                            )
                        }
                    }
                }
                WorkshopTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = "Daily Note (optional)",
                    placeholder = "Late arrival, extra polish work…",
                    singleLine = false,
                    maxLines = 2,
                    testTag = "staff_ot_note_input"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ot = hoursText.toFloatOrNull()?.coerceIn(0f, 24f) ?: 0f
                    onSave(ot, note.trim())
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = WorkshopRed,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("staff_ot_save_btn")
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StaffQuickActionDialog(
    activeStaff: List<StaffMember>,
    selectedDayLabel: String,
    onDismiss: () -> Unit,
    onGiveAdvance: (staffId: String, amount: Int, note: String) -> Unit,
    onMarkAbsent: (staffId: String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var actionMode by remember { mutableStateOf(0) } // 0 = Give advance, 1 = Mark absent
    var selectedStaffId by remember(activeStaff) { mutableStateOf(activeStaff.firstOrNull()?.id ?: "") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Staff Action", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .background(
                                if (actionMode == 0) WorkshopYellow else colors.surfaceVariant,
                                DialogPillShape
                            )
                            .clickable {
                                actionMode = 0
                                errorMsg = null
                            }
                            .padding(horizontal = 8.dp)
                            .testTag("quick_action_advance_tab")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.Payments,
                                contentDescription = null,
                                tint = if (actionMode == 0) WorkshopBlack else colors.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Give advance",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (actionMode == 0) WorkshopBlack else colors.onSurface
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .background(
                                if (actionMode == 1) WorkshopRed else colors.surfaceVariant,
                                DialogPillShape
                            )
                            .clickable {
                                actionMode = 1
                                errorMsg = null
                            }
                            .padding(horizontal = 8.dp)
                            .testTag("quick_action_absent_tab")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.PersonOff,
                                contentDescription = null,
                                tint = if (actionMode == 1) Color.White else colors.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Mark absent",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (actionMode == 1) Color.White else colors.onSurface
                            )
                        }
                    }
                }

                Text(
                    text = if (actionMode == 0) "Select Staff Member" else "Mark Absent for $selectedDayLabel",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activeStaff.forEach { staff ->
                        val picked = staff.id == selectedStaffId
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .background(
                                    if (picked) colors.primary else colors.surfaceVariant,
                                    DialogPillShape
                                )
                                .clickable { selectedStaffId = staff.id }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = staff.name,
                                fontSize = 13.sp,
                                fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                color = if (picked) colors.onPrimary else colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (actionMode == 0) {
                    WorkshopTextField(
                        value = amountText,
                        onValueChange = { raw ->
                            amountText = raw.filter { it.isDigit() }.take(7)
                            if (errorMsg != null) errorMsg = null
                        },
                        label = "Advance Amount",
                        placeholder = "500",
                        prefixText = "₹",
                        keyboardType = KeyboardType.Number,
                        isRequired = true,
                        isError = errorMsg != null,
                        supportingText = errorMsg,
                        testTag = "quick_advance_amount_input"
                    )
                    WorkshopTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = "Note (optional)",
                        placeholder = "Cash advance, medical, home…",
                        testTag = "quick_advance_note_input"
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedStaffId.isBlank()) {
                        errorMsg = "Select a staff member"
                        return@Button
                    }
                    if (actionMode == 0) {
                        val amt = amountText.toIntOrNull() ?: 0
                        if (amt <= 0) {
                            errorMsg = "Enter amount greater than 0"
                            return@Button
                        }
                        onGiveAdvance(selectedStaffId, amt, note.trim())
                    } else {
                        onMarkAbsent(selectedStaffId)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = WorkshopRed,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("quick_action_confirm_btn")
            ) {
                Text(
                    text = if (actionMode == 0) "Save Advance" else "Mark Absent",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun StaffAdvanceEntryDialog(
    staffName: String,
    isRepayment: Boolean,
    onDismiss: () -> Unit,
    onSave: (amount: Int, note: String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isRepayment) "Add Repayment • $staffName" else "Add Advance • $staffName",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WorkshopTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        amountText = raw.filter { it.isDigit() }.take(7)
                        if (errorText != null) errorText = null
                    },
                    label = if (isRepayment) "Repayment Amount" else "Advance Amount",
                    placeholder = "500",
                    prefixText = "₹",
                    keyboardType = KeyboardType.Number,
                    isRequired = true,
                    isError = errorText != null,
                    supportingText = errorText,
                    testTag = "staff_advance_amount_input"
                )
                WorkshopTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = "Note (optional)",
                    placeholder = if (isRepayment) "Cash returned" else "Cash given",
                    testTag = "staff_advance_note_input"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toIntOrNull() ?: 0
                    if (amt <= 0) {
                        errorText = "Enter amount greater than 0"
                        return@Button
                    }
                    onSave(if (isRepayment) -amt else amt, note.trim())
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = WorkshopRed,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("staff_advance_save_btn")
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StaffPersonDetailSheet(
    detail: StaffDetailUiState,
    onDismiss: () -> Unit,
    onEditMember: (StaffMember) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onSetAttendanceForDate: (epochDay: Long, status: AttendanceStatus) -> Unit,
    onRecordAdvanceOrRepayment: (amount: Int, note: String) -> Unit,
    onDeleteAdvanceEntry: (entryId: String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showAdvanceDialog by remember { mutableStateOf(false) }
    var advanceDialogIsRepayment by remember { mutableStateOf(false) }
    var editingDay by remember { mutableStateOf<StaffCalendarDayUi?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "detail_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = detail.member.name,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )
                            Box(
                                modifier = Modifier
                                    .background(colors.surfaceVariant, DialogPillShape)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = detail.member.role.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        val phonePart = if (detail.member.phone.isNotBlank()) " • ${detail.member.phone}" else ""
                        Text(
                            text = "${formatInr(detail.member.dailyWage.toDouble())}/day$phonePart",
                            fontSize = 13.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { onEditMember(detail.member) },
                        shape = DialogPillShape,
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Edit", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            item(key = "detail_stats") {
                val (balBg, balFg) = if (detail.runningAdvanceBalance > 0) {
                    (if (isDark) WorkshopRedContainerDark else WorkshopRedTint) to (if (isDark) WorkshopRedBright else WorkshopRed)
                } else {
                    (if (isDark) StatusGreenBgDark else StatusGreenBgLight) to (if (isDark) StatusGreenDark else StatusGreenLight)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceVariant, DialogCardShape)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Running Advance Balance",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .background(balBg, DialogPillShape)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = when {
                                    detail.runningAdvanceBalance > 0 -> "Due ${formatInr(detail.runningAdvanceBalance.toDouble())}"
                                    detail.runningAdvanceBalance < 0 -> "Credit ${formatInr((-detail.runningAdvanceBalance).toDouble())}"
                                    else -> "Settled"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = balFg
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("All-Time Earned", fontSize = 11.sp, color = colors.onSurfaceVariant)
                            Text(
                                text = formatInr(detail.totalEarnedAllTime.toDouble()),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Total Advances", fontSize = 11.sp, color = colors.onSurfaceVariant)
                            Text(
                                text = formatInr(detail.totalAdvancesAllTime.toDouble()),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text("Repaid", fontSize = 11.sp, color = colors.onSurfaceVariant)
                            Text(
                                text = formatInr(detail.totalRepaymentsAllTime.toDouble()),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )
                        }
                    }
                }
            }

            item(key = "detail_calendar") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface, DialogCardShape)
                        .border(1.dp, colors.outlineVariant, DialogCardShape)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(
                            onClick = { onShiftMonth(-1) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month")
                        }
                        Text(
                            text = detail.monthTitle,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onShiftMonth(1) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Next month")
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                            Text(
                                text = d,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    val totalCells = detail.leadingEmptyCells + detail.calendarDays.size
                    val rowCount = (totalCells + 6) / 7
                    for (r in 0 until rowCount) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayIdx = cellIndex - detail.leadingEmptyCells
                                if (dayIdx < 0 || dayIdx >= detail.calendarDays.size) {
                                    Spacer(modifier = Modifier.weight(1f).height(40.dp))
                                } else {
                                    val dayUi = detail.calendarDays[dayIdx]
                                    val (cellBg, cellFg) = statusPillColors(dayUi.status, isDark, colors)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .background(cellBg, DialogPillShape)
                                            .clickable { editingDay = dayUi }
                                    ) {
                                        Text(
                                            text = dayUi.dayOfMonth.toString(),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = cellFg
                                        )
                                        Text(
                                            text = dayUi.status?.shortCode ?: "-",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cellFg
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = "Tap any day to mark or change attendance",
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            item(key = "detail_advance_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Advance Ledger",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            advanceDialogIsRepayment = false
                            showAdvanceDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WorkshopRed,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = DialogPillShape,
                        modifier = Modifier.heightIn(min = 40.dp).testTag("detail_add_advance_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add advance", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            advanceDialogIsRepayment = true
                            showAdvanceDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = DialogPillShape,
                        modifier = Modifier.heightIn(min = 40.dp).testTag("detail_add_repayment_btn")
                    ) {
                        Text("Add repayment", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (detail.advances.isEmpty()) {
                item(key = "detail_advances_empty") {
                    Text(
                        text = "No advance or repayment entries yet.",
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                items(
                    items = detail.advances,
                    key = { it.id },
                    contentType = { "advance_ledger_row" }
                ) { entry ->
                    val isAdv = entry.amount >= 0
                    val amtColor = if (isAdv) {
                        if (isDark) WorkshopRedBright else WorkshopRed
                    } else {
                        if (isDark) StatusGreenDark else StatusGreenLight
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surfaceVariant, DialogCardShape)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = StaffCalculations.formatDateFull(entry.dateEpochDay),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface
                            )
                            Text(
                                text = entry.note.ifBlank { if (isAdv) "Advance given" else "Repayment" },
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (isAdv) "+${formatInr(entry.amount.toDouble())}" else "-${formatInr((-entry.amount).toDouble())}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = amtColor
                        )
                        IconButton(
                            onClick = { onDeleteAdvanceEntry(entry.id) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Delete entry",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            item { HorizontalDivider(color = colors.outlineVariant) }
        }
    }

    if (showAdvanceDialog) {
        StaffAdvanceEntryDialog(
            staffName = detail.member.name,
            isRepayment = advanceDialogIsRepayment,
            onDismiss = { showAdvanceDialog = false },
            onSave = { amount, note ->
                onRecordAdvanceOrRepayment(amount, note)
                showAdvanceDialog = false
            }
        )
    }

    val pickedCalendarDay = editingDay
    if (pickedCalendarDay != null) {
        AlertDialog(
            onDismissRequest = { editingDay = null },
            title = {
                Text(
                    text = StaffCalculations.formatDateFull(pickedCalendarDay.epochDay),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AttendanceStatus.entries.forEach { st ->
                        val (bg, fg) = statusPillColors(st, isDark, colors)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .background(bg, DialogPillShape)
                                .clickable {
                                    onSetAttendanceForDate(pickedCalendarDay.epochDay, st)
                                    editingDay = null
                                }
                        ) {
                            Text(
                                text = st.label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = fg
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { editingDay = null }) { Text("Close") }
            }
        )
    }
}
