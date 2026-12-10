package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.calculator.OrderValidationResult
import com.example.domain.calculator.buildSurveyorWhatsAppMessage
import com.example.domain.calculator.buildWhatsAppUpdateMessage
import com.example.domain.calculator.collectAllVendorCategories
import com.example.domain.calculator.currentTimeString
import com.example.domain.calculator.dateOffsetFromToday
import com.example.domain.calculator.duplicateAdditionalWorkLine
import com.example.domain.calculator.duplicatePartLine
import com.example.domain.calculator.duplicateWorkLine
import com.example.domain.calculator.findVehicleMatch
import com.example.domain.calculator.formatAmountInput
import com.example.domain.calculator.formatInr
import com.example.domain.calculator.formatQty
import com.example.domain.calculator.inferMaterialSizeKind
import com.example.domain.calculator.isInsuranceClaim
import com.example.domain.calculator.isSizeAllowedForKind
import com.example.domain.calculator.parseAmount
import com.example.domain.calculator.roundCurrency
import com.example.domain.calculator.sanitizeIndianPhoneInput
import com.example.domain.calculator.sanitizeVehicleRegInput
import com.example.domain.calculator.summarizeCumulativeMaterials
import com.example.domain.calculator.todayDateString
import com.example.model.AdditionalWorkLine
import com.example.model.DEFAULT_VENDOR_CATEGORIES
import com.example.model.FollowUpStatus
import com.example.model.JobType
import com.example.model.LumpSumReceiptMode
import com.example.model.MaterialItem
import com.example.model.MaterialSizeKind
import com.example.model.MaterialStage
import com.example.model.OrderMaterialUsage
import com.example.model.OrderTotals
import com.example.model.PartLine
import com.example.model.PartStatus
import com.example.model.PartSuppliedBy
import com.example.model.PaymentLine
import com.example.model.PaymentMode
import com.example.model.PolicyType
import com.example.model.RepairOrder
import com.example.model.SurveyStage
import com.example.model.TaskProgressStatus
import com.example.model.TaskProgressSummary
import com.example.model.UNCATEGORIZED_CATEGORY
import com.example.model.VendorProfile
import com.example.model.WorkLine
import com.example.model.WorkStatus
import com.example.model.WorkType
import com.example.ui.components.DateFieldWithPicker
import com.example.ui.components.FastWrapRow
import com.example.ui.components.FollowUpPillBadge
import com.example.ui.components.MaterialHardwareVectorBadge
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.SectionCard
import com.example.ui.components.StreamlinedSearchBar
import com.example.ui.components.TaskProgressPillSwitcher
import com.example.ui.components.WorkshopDropdownField
import com.example.ui.components.WorkshopFastOutlinedField
import com.example.ui.components.WorkshopTextField
import com.example.ui.components.launchDialCustomer
import com.example.ui.components.launchWhatsAppCustomer
import com.example.ui.components.workTypeIconAndColor
import com.example.ui.theme.StatusGreenDark
import com.example.ui.theme.StatusGreenLight
import com.example.ui.theme.WorkshopBlack
import com.example.ui.theme.WorkshopOrangeAccent
import com.example.ui.theme.WorkshopRed
import com.example.ui.theme.WorkshopYellow
import java.util.Locale
import kotlin.math.abs

private val FormCardRadius10 = RoundedCornerShape(10.dp)
private val FormRadius9 = RoundedCornerShape(9.dp)
private val FormRadius8 = RoundedCornerShape(8.dp)
private val FormRadius7 = RoundedCornerShape(7.dp)
private val FormRadius6 = RoundedCornerShape(6.dp)
private val FormRadius5 = RoundedCornerShape(5.dp)
private val FormRadius4 = RoundedCornerShape(4.dp)

@Composable
private fun FormQuickChip(
    label: String,
    bold: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chipBg = MaterialTheme.colorScheme.surfaceVariant
        .copy(alpha = 0.55f)
        .compositeOver(MaterialTheme.colorScheme.surface)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 30.dp)
            .background(chipBg, FormRadius8)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormRadius8)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
fun RupeeAmountField(
    lineKey: String,
    amount: Double,
    label: String,
    onAmountChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    showClearButton: Boolean = true,
    testTag: String? = null
) {
    var text by remember(lineKey) { mutableStateOf(formatAmountInput(amount)) }

    LaunchedEffect(lineKey, amount) {
        if (abs(parseAmount(text) - roundCurrency(amount)) > 0.005) {
            text = formatAmountInput(amount)
        }
    }

    WorkshopFastOutlinedField(
        value = text,
        onValueChange = { incoming ->
            val filtered = incoming.filter { it.isDigit() || it == '.' }
            val parts = filtered.split('.')
            val sanitized = if (parts.size > 2) "${parts[0]}.${parts.drop(1).joinToString("")}" else filtered
            text = sanitized
            onAmountChange(parseAmount(sanitized))
        },
        label = label,
        placeholder = "0",
        prefixText = "₹",
        keyboardType = KeyboardType.Decimal,
        showClearButton = showClearButton,
        focusRequester = focusRequester,
        testTag = testTag,
        modifier = modifier
    )
}

@Composable
fun DecimalQtyField(
    lineKey: String,
    qty: Double,
    onQtyChange: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember(lineKey) { mutableStateOf(formatQty(qty)) }

    LaunchedEffect(lineKey, qty) {
        if (abs(parseAmount(text) - roundCurrency(qty)) > 0.005) {
            text = formatQty(qty)
        }
    }

    WorkshopFastOutlinedField(
        value = text,
        onValueChange = { incoming ->
            val filtered = incoming.filter { it.isDigit() || it == '.' }
            text = filtered
            onQtyChange(parseAmount(filtered))
        },
        label = "Qty",
        placeholder = "1",
        keyboardType = KeyboardType.Decimal,
        showClearButton = false,
        modifier = modifier
    )
}

fun LazyListScope.customerAndVehicleItems(
    order: RepairOrder,
    existingOrders: List<RepairOrder> = emptyList(),
    onOrderChange: (RepairOrder) -> Unit,
    onNotifyMessage: (String) -> Unit = {},
    validation: OrderValidationResult = OrderValidationResult(),
    isWide: Boolean = false,
    isCompactWidth: Boolean = false,
    isDark: Boolean = false
) {
    item(key = "order_ref_header", contentType = "section_header") {
        VirtualSectionHeaderBanner(
            title = "Order Reference & Job Type",
            subtitle = "Choose Cash / Regular or Insurance Claim"
        )
    }

    item(key = "order_job_type_row", contentType = "job_type_row") {
        val haptic = LocalHapticFeedback.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            JobType.entries.forEach { type ->
                val selected = JobType.fromLabel(order.jobType) == type
                val accentBg = if (type == JobType.INSURANCE) Color(0xFF1565C0) else WorkshopBlack
                val pillBg = if (selected) {
                    accentBg
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                        .copy(alpha = 0.55f)
                        .compositeOver(MaterialTheme.colorScheme.surface)
                }
                val borderColor = if (selected) {
                    if (type == JobType.INSURANCE) Color(0xFF42A5F5) else WorkshopYellow
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .background(pillBg, FormRadius9)
                        .border(if (selected) 1.5.dp else 1.dp, borderColor, FormRadius9)
                        .clickable {
                            if (!selected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOrderChange(order.copy(jobType = type.label))
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag(
                            if (type == JobType.INSURANCE) "job_type_insurance_button" else "job_type_cash_button"
                        ),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = if (type == JobType.INSURANCE) Color.White else WorkshopYellow,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = type.label,
                        fontSize = if (isCompactWidth) 11.5.sp else 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    item(key = "order_ref_fields_row", contentType = "form_row") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (isWide) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    WorkshopTextField(
                        value = order.orderNo,
                        onValueChange = { onOrderChange(order.copy(orderNo = it.uppercase())) },
                        label = "Order No",
                        capitalization = KeyboardCapitalization.Characters,
                        showClearButton = true,
                        testTag = "input_order_no",
                        modifier = Modifier.weight(0.9f)
                    )
                    DateFieldWithPicker(
                        value = order.date,
                        onValueChange = { onOrderChange(order.copy(date = it)) },
                        label = "Order Date",
                        modifier = Modifier.weight(1f)
                    )
                    WorkshopDropdownField(
                        label = "Work Status",
                        selectedValue = order.workStatus,
                        options = WorkStatus.options,
                        onSelected = { onOrderChange(order.copy(workStatus = it)) },
                        testTag = "dropdown_work_status",
                        modifier = Modifier.weight(1.15f)
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    WorkshopTextField(
                        value = order.orderNo,
                        onValueChange = { onOrderChange(order.copy(orderNo = it.uppercase())) },
                        label = "Order No",
                        capitalization = KeyboardCapitalization.Characters,
                        showClearButton = true,
                        testTag = "input_order_no",
                        modifier = Modifier.weight(0.95f)
                    )
                    DateFieldWithPicker(
                        value = order.date,
                        onValueChange = { onOrderChange(order.copy(date = it)) },
                        label = "Order Date",
                        modifier = Modifier.weight(1.05f)
                    )
                }
            }
        }
    }

    if (!isWide) {
        item(key = "order_work_status_row", contentType = "form_row") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer()
                    .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
                    .padding(8.dp)
            ) {
                WorkshopDropdownField(
                    label = "Work Status",
                    selectedValue = order.workStatus,
                    options = WorkStatus.options,
                    onSelected = { onOrderChange(order.copy(workStatus = it)) },
                    testTag = "dropdown_work_status"
                )
            }
        }
    }

    item(key = "customer_info_header", contentType = "section_header") {
        VirtualSectionHeaderBanner(
            title = "Customer Information",
            subtitle = "Name * & Vehicle Reg. No. * required"
        )
    }

    item(key = "customer_name_phone_row", contentType = "form_row") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (!isCompactWidth) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    WorkshopTextField(
                        value = order.customerName,
                        onValueChange = { onOrderChange(order.copy(customerName = it)) },
                        label = "Customer Name",
                        capitalization = KeyboardCapitalization.Words,
                        isRequired = true,
                        isError = validation.customerNameError != null,
                        supportingText = validation.customerNameError,
                        showClearButton = true,
                        testTag = "input_customer_name",
                        modifier = Modifier.weight(1.15f)
                    )
                    WorkshopTextField(
                        value = order.phone,
                        onValueChange = { onOrderChange(order.copy(phone = sanitizeIndianPhoneInput(it))) },
                        label = "Phone (Optional)",
                        placeholder = "10-digit mobile",
                        keyboardType = KeyboardType.Phone,
                        isError = validation.phoneError != null,
                        supportingText = validation.phoneError,
                        showClearButton = true,
                        testTag = "input_phone",
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                WorkshopTextField(
                    value = order.customerName,
                    onValueChange = { onOrderChange(order.copy(customerName = it)) },
                    label = "Customer Name",
                    capitalization = KeyboardCapitalization.Words,
                    isRequired = true,
                    isError = validation.customerNameError != null,
                    supportingText = validation.customerNameError,
                    showClearButton = true,
                    testTag = "input_customer_name"
                )
                WorkshopTextField(
                    value = order.phone,
                    onValueChange = { onOrderChange(order.copy(phone = sanitizeIndianPhoneInput(it))) },
                    label = "Phone (Optional)",
                    placeholder = "10-digit mobile",
                    keyboardType = KeyboardType.Phone,
                    isError = validation.phoneError != null,
                    supportingText = validation.phoneError,
                    showClearButton = true,
                    testTag = "input_phone"
                )
            }
        }
    }

    item(key = "customer_address_row", contentType = "form_row") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
                .padding(8.dp)
        ) {
            WorkshopTextField(
                value = order.address,
                onValueChange = { onOrderChange(order.copy(address = it)) },
                label = "Customer Address (Optional)",
                capitalization = KeyboardCapitalization.Sentences,
                singleLine = true,
                maxLines = 2,
                showClearButton = true
            )
        }
    }

    item(key = "vehicle_info_header", contentType = "section_header") {
        VirtualSectionHeaderBanner(
            title = "Vehicle Information",
            subtitle = "Reg. No. * mandatory; engine, chassis & dates optional"
        )
    }

    item(key = "vehicle_reg_model_row", contentType = "form_row") {
        val haptic = LocalHapticFeedback.current
        val vehicleMatch = remember(order.vehicleRegNo, existingOrders, order.id) {
            findVehicleMatch(order.vehicleRegNo, existingOrders, order.id)
        }
        val missingName = order.customerName.isBlank()
        val missingPhone = order.phone.isBlank()
        val missingModel = order.carModel.isBlank()
        val missingColour = order.colour.isBlank()
        val missingEngine = order.engineNo.isBlank()
        val missingChassis = order.chassisNo.isBlank()
        val hasDiffFromMatch = remember(vehicleMatch, missingName, missingPhone, missingModel, missingColour, missingEngine, missingChassis) {
            vehicleMatch != null && (
                (vehicleMatch.customerName.isNotBlank() && missingName) ||
                    (vehicleMatch.phone.isNotBlank() && missingPhone) ||
                    (vehicleMatch.carModel.isNotBlank() && missingModel) ||
                    (vehicleMatch.colour.isNotBlank() && missingColour) ||
                    (vehicleMatch.engineNo.isNotBlank() && missingEngine) ||
                    (vehicleMatch.chassisNo.isNotBlank() && missingChassis)
                )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                WorkshopTextField(
                    value = order.vehicleRegNo,
                    onValueChange = {
                        onOrderChange(order.copy(vehicleRegNo = sanitizeVehicleRegInput(it)))
                    },
                    label = "Vehicle Reg. No.",
                    placeholder = "BR11AB1234",
                    capitalization = KeyboardCapitalization.Characters,
                    isRequired = true,
                    isError = validation.vehicleRegNoError != null,
                    supportingText = validation.vehicleRegNoError,
                    showClearButton = true,
                    testTag = "input_reg_no",
                    modifier = Modifier.weight(1f)
                )
                WorkshopTextField(
                    value = order.carModel,
                    onValueChange = { onOrderChange(order.copy(carModel = it)) },
                    label = "Car Model",
                    capitalization = KeyboardCapitalization.Words,
                    showClearButton = true,
                    testTag = "input_car_model",
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(
                visible = vehicleMatch != null && hasDiffFromMatch,
                enter = expandVertically(tween(150)) + fadeIn(tween(150)),
                exit = shrinkVertically(tween(120)) + fadeOut(tween(120))
            ) {
                val m = vehicleMatch ?: return@AnimatedVisibility
                val matchBg = if (isDark) Color(0xFF19304A) else Color(0xFFE3F2FD)
                val matchBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f).compositeOver(matchBg)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(matchBg, FormRadius9)
                        .border(1.dp, matchBorder, FormRadius9)
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = "Returning vehicle • ${m.pastOrderCount} past order(s)",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = listOf(m.customerName, m.phone, m.carModel)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • "),
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOrderChange(
                                order.copy(
                                    customerName = order.customerName.ifBlank { m.customerName },
                                    phone = order.phone.ifBlank { m.phone },
                                    carModel = order.carModel.ifBlank { m.carModel },
                                    colour = order.colour.ifBlank { m.colour },
                                    engineNo = order.engineNo.ifBlank { m.engineNo },
                                    chassisNo = order.chassisNo.ifBlank { m.chassisNo }
                                )
                            )
                            onNotifyMessage("Auto-filled customer & vehicle details")
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WorkshopRed,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .heightIn(min = 32.dp)
                            .testTag("autofill_vehicle_button")
                    ) {
                        Text("Auto-Fill", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }

    item(key = "vehicle_engine_chassis_row", contentType = "form_row") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            WorkshopTextField(
                value = order.engineNo,
                onValueChange = { onOrderChange(order.copy(engineNo = sanitizeVehicleRegInput(it))) },
                label = "Engine No.",
                capitalization = KeyboardCapitalization.Characters,
                showClearButton = true,
                testTag = "input_engine_no",
                modifier = Modifier.weight(1f)
            )
            WorkshopTextField(
                value = order.chassisNo,
                onValueChange = { onOrderChange(order.copy(chassisNo = sanitizeVehicleRegInput(it))) },
                label = "Chassis No.",
                capitalization = KeyboardCapitalization.Characters,
                showClearButton = true,
                modifier = Modifier.weight(1f)
            )
        }
    }

    item(key = "vehicle_colour_kms_row", contentType = "form_row") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            WorkshopTextField(
                value = order.colour,
                onValueChange = { onOrderChange(order.copy(colour = it)) },
                label = "Colour",
                capitalization = KeyboardCapitalization.Words,
                showClearButton = true,
                modifier = Modifier.weight(1f)
            )
            WorkshopTextField(
                value = order.kmsDriven,
                onValueChange = { incoming ->
                    onOrderChange(order.copy(kmsDriven = incoming.filter { it.isDigit() }))
                },
                label = "KMs Driven",
                keyboardType = KeyboardType.Number,
                showClearButton = true,
                modifier = Modifier.weight(1f)
            )
        }
    }

    item(key = "vehicle_entry_exit_row", contentType = "form_row") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            DateFieldWithPicker(
                value = order.entryDate,
                onValueChange = { onOrderChange(order.copy(entryDate = it)) },
                label = "Entry Date",
                modifier = Modifier.weight(1f)
            )
            DateFieldWithPicker(
                value = order.exitDate,
                onValueChange = { onOrderChange(order.copy(exitDate = it)) },
                label = "Exit Date",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

fun LazyListScope.insuranceAndSurveyorItems(
    order: RepairOrder,
    onOrderChange: (RepairOrder) -> Unit,
    onNotifyMessage: (String) -> Unit,
    validation: OrderValidationResult = OrderValidationResult(),
    isCompactWidth: Boolean = false,
    isDark: Boolean = false
) {
    if (!order.isInsuranceClaim()) return

    item(key = "insurance_policy_header", contentType = "section_header") {
        val activePolicyType = PolicyType.fromLabel(order.policyType)
        VirtualSectionHeaderBanner(
            title = "Insurance Claim & Policy",
            subtitle = "Policy type, insurer & policy number",
            headerAction = {
                val insBg = Color(0xFF1565C0)
                    .copy(alpha = if (isDark) 0.35f else 0.12f)
                    .compositeOver(MaterialTheme.colorScheme.surface)
                val insBorder = Color(0xFF1565C0).copy(alpha = 0.45f).compositeOver(insBg)
                Box(
                    modifier = Modifier
                        .background(insBg, FormRadius7)
                        .border(1.dp, insBorder, FormRadius7)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = activePolicyType.label,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color(0xFF90CAF9) else Color(0xFF1565C0)
                    )
                }
            }
        )
    }

    item(key = "insurance_policy_fields", contentType = "form_row") {
        val haptic = LocalHapticFeedback.current
        val activePolicyType = PolicyType.fromLabel(order.policyType)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PolicyType.entries.forEach { type ->
                    val selected = activePolicyType == type
                    val policyBg = if (selected) {
                        Color(0xFF1565C0)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                            .copy(alpha = 0.5f)
                            .compositeOver(MaterialTheme.colorScheme.surface)
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 36.dp)
                            .background(policyBg, FormRadius8)
                            .border(
                                1.dp,
                                if (selected) Color(0xFF42A5F5) else MaterialTheme.colorScheme.outlineVariant,
                                FormRadius8
                            )
                            .clickable {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOrderChange(order.copy(policyType = type.label))
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag(
                                if (type == PolicyType.CASHLESS) "policy_type_cashless" else "policy_type_normal"
                            ),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = type.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            WorkshopTextField(
                value = order.insuranceCompany,
                onValueChange = { onOrderChange(order.copy(insuranceCompany = it)) },
                label = "Insurance Company Name",
                placeholder = "e.g. ICICI Lombard, HDFC ERGO",
                capitalization = KeyboardCapitalization.Words,
                showClearButton = true,
                testTag = "input_insurance_company"
            )
        }
    }

    item(key = "insurance_claim_policy_row", contentType = "form_row") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            WorkshopTextField(
                value = order.claimRefNo,
                onValueChange = { onOrderChange(order.copy(claimRefNo = it.uppercase())) },
                label = "Claim Number",
                capitalization = KeyboardCapitalization.Characters,
                showClearButton = true,
                testTag = "input_claim_no",
                modifier = Modifier.weight(1f)
            )
            WorkshopTextField(
                value = order.policyNumber,
                onValueChange = { onOrderChange(order.copy(policyNumber = it.uppercase())) },
                label = "Policy Number",
                capitalization = KeyboardCapitalization.Characters,
                showClearButton = true,
                testTag = "input_policy_no",
                modifier = Modifier.weight(1f)
            )
        }
    }

    item(key = "insurance_policy_expiry_row", contentType = "form_row") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
                .padding(8.dp)
        ) {
            DateFieldWithPicker(
                value = order.policyExpiryDate,
                onValueChange = { onOrderChange(order.copy(policyExpiryDate = it)) },
                label = "Policy Expiry Date",
                testTag = "input_policy_expiry"
            )
        }
    }

    item(key = "insurance_surveyor_header", contentType = "section_header") {
        VirtualSectionHeaderBanner(
            title = "Surveyor & Claim Stage",
            subtitle = "Surveyor contact & approval progress"
        )
    }

    item(key = "insurance_surveyor_fields", contentType = "form_row") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (!isCompactWidth) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    WorkshopTextField(
                        value = order.surveyorName,
                        onValueChange = { onOrderChange(order.copy(surveyorName = it)) },
                        label = "Surveyor Name",
                        capitalization = KeyboardCapitalization.Words,
                        showClearButton = true,
                        testTag = "input_surveyor_name",
                        modifier = Modifier.weight(1.1f)
                    )
                    WorkshopTextField(
                        value = order.surveyorPhone,
                        onValueChange = { onOrderChange(order.copy(surveyorPhone = sanitizeIndianPhoneInput(it))) },
                        label = "Surveyor Mobile",
                        placeholder = "10-digit mobile",
                        keyboardType = KeyboardType.Phone,
                        isError = validation.surveyorPhoneError != null,
                        supportingText = validation.surveyorPhoneError,
                        showClearButton = true,
                        testTag = "input_surveyor_phone",
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                WorkshopTextField(
                    value = order.surveyorName,
                    onValueChange = { onOrderChange(order.copy(surveyorName = it)) },
                    label = "Surveyor Name",
                    capitalization = KeyboardCapitalization.Words,
                    showClearButton = true,
                    testTag = "input_surveyor_name"
                )
                WorkshopTextField(
                    value = order.surveyorPhone,
                    onValueChange = { onOrderChange(order.copy(surveyorPhone = sanitizeIndianPhoneInput(it))) },
                    label = "Surveyor Mobile",
                    placeholder = "10-digit mobile",
                    keyboardType = KeyboardType.Phone,
                    isError = validation.surveyorPhoneError != null,
                    supportingText = validation.surveyorPhoneError,
                    showClearButton = true,
                    testTag = "input_surveyor_phone"
                )
            }
        }
    }

    item(key = "insurance_surveyor_stage_row", contentType = "form_row") {
        val context = LocalContext.current
        val haptic = LocalHapticFeedback.current
        val activeStage = SurveyStage.fromLabel(order.surveyStage)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Button(
                    onClick = { launchDialCustomer(context, order.surveyorPhone, onNotifyMessage) },
                    shape = FormRadius9,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1565C0),
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .testTag("call_surveyor_button")
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Call Surveyor", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                Button(
                    onClick = {
                        launchWhatsAppCustomer(
                            context = context,
                            phone = order.surveyorPhone,
                            message = buildSurveyorWhatsAppMessage(order),
                            onError = onNotifyMessage
                        )
                    },
                    shape = FormRadius9,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) Color(0xFF1B5E20) else Color(0xFF128C7E),
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .testTag("whatsapp_surveyor_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("WhatsApp", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            Text(
                text = "Survey Stage",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FastWrapRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalGap = 6.dp,
                verticalGap = 6.dp
            ) {
                SurveyStage.entries.forEach { stage ->
                    val selected = activeStage == stage
                    val stageColor = when (stage) {
                        SurveyStage.INTIMATED -> Color(0xFF1565C0)
                        SurveyStage.SURVEY_PENDING -> WorkshopOrangeAccent
                        SurveyStage.WORK_APPROVED -> if (isDark) StatusGreenDark else StatusGreenLight
                        SurveyStage.REINSPECTION_DONE -> Color(0xFF6A1B9A)
                        SurveyStage.DO_ISSUED -> Color(0xFF00695C)
                    }
                    val stageBg = if (selected) {
                        stageColor
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                            .copy(alpha = 0.45f)
                            .compositeOver(MaterialTheme.colorScheme.surface)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .background(stageBg, FormRadius8)
                            .border(
                                1.dp,
                                if (selected) stageColor else MaterialTheme.colorScheme.outlineVariant,
                                FormRadius8
                            )
                            .clickable {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOrderChange(order.copy(surveyStage = stage.label))
                                }
                            }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                            .testTag("survey_stage_${stage.name.lowercase()}")
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = stage.label,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

fun LazyListScope.customerFollowUpItems(
    order: RepairOrder,
    onOrderChange: (RepairOrder) -> Unit,
    onNotifyMessage: (String) -> Unit,
    isCompactWidth: Boolean = false,
    isDark: Boolean = false
) {
    item(key = "customer_followup_header", contentType = "section_header") {
        VirtualSectionHeaderBanner(
            title = "Customer Follow-Up & Call Log",
            subtitle = "Reminders, call log & quick messages",
            headerAction = {
                FollowUpPillBadge(
                    followUpStatus = order.followUpStatus,
                    followUpDate = order.followUpDate,
                    isDark = isDark
                )
            }
        )
    }

    item(key = "customer_followup_actions", contentType = "form_row") {
        val context = LocalContext.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (order.phone.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Button(
                        onClick = { launchDialCustomer(context, order.phone, onNotifyMessage) },
                        shape = FormRadius9,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .testTag("call_customer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Call",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = {
                            launchWhatsAppCustomer(
                                context = context,
                                phone = order.phone,
                                message = buildWhatsAppUpdateMessage(order),
                                onError = onNotifyMessage
                            )
                        },
                        shape = FormRadius9,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDark) Color(0xFF1B5E20) else Color(0xFF128C7E),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .testTag("whatsapp_customer_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "WhatsApp",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            WorkshopDropdownField(
                label = "Follow-Up Status",
                selectedValue = order.followUpStatus,
                options = FollowUpStatus.options,
                optionDescription = { raw ->
                    when (FollowUpStatus.fromLabel(raw)) {
                        FollowUpStatus.NONE -> "No follow-up needed right now"
                        FollowUpStatus.PENDING_CALL -> "Customer needs a callback or status check"
                        FollowUpStatus.ESTIMATE_SENT -> "Quote shared; waiting for customer reply"
                        FollowUpStatus.AWAITING_APPROVAL -> "Waiting for customer or insurer go-ahead"
                        FollowUpStatus.READY_FOR_PICKUP -> "Car is ready; inform customer for delivery"
                        FollowUpStatus.PAYMENT_DUE -> "Follow up for pending balance payment"
                        FollowUpStatus.COMPLETED -> "Customer follow-up closed"
                    }
                },
                onSelected = { onOrderChange(order.copy(followUpStatus = it)) },
                testTag = "dropdown_followup_status"
            )
        }
    }

    item(key = "customer_followup_dates_notes", contentType = "form_row") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (!isCompactWidth) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    DateFieldWithPicker(
                        value = order.followUpDate,
                        onValueChange = { onOrderChange(order.copy(followUpDate = it)) },
                        label = "Next Follow-Up",
                        testTag = "input_followup_date",
                        modifier = Modifier.weight(1f)
                    )
                    DateFieldWithPicker(
                        value = order.lastContactedDate,
                        onValueChange = { onOrderChange(order.copy(lastContactedDate = it)) },
                        label = "Last Contacted",
                        testTag = "input_last_contacted",
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    DateFieldWithPicker(
                        value = order.followUpDate,
                        onValueChange = { onOrderChange(order.copy(followUpDate = it)) },
                        label = "Next Follow-Up Date",
                        testTag = "input_followup_date"
                    )
                    DateFieldWithPicker(
                        value = order.lastContactedDate,
                        onValueChange = { onOrderChange(order.copy(lastContactedDate = it)) },
                        label = "Last Contacted",
                        testTag = "input_last_contacted"
                    )
                }
            }

            FastWrapRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalGap = 6.dp,
                verticalGap = 5.dp
            ) {
                FormQuickChip(
                    label = "Today",
                    onClick = {
                        onOrderChange(
                            order.copy(
                                followUpDate = dateOffsetFromToday(0),
                                followUpStatus = if (order.followUpStatus == FollowUpStatus.NONE.label) {
                                    FollowUpStatus.PENDING_CALL.label
                                } else order.followUpStatus
                            )
                        )
                    }
                )
                FormQuickChip(
                    label = "Tomorrow",
                    onClick = {
                        onOrderChange(
                            order.copy(
                                followUpDate = dateOffsetFromToday(1),
                                followUpStatus = if (order.followUpStatus == FollowUpStatus.NONE.label) {
                                    FollowUpStatus.PENDING_CALL.label
                                } else order.followUpStatus
                            )
                        )
                    }
                )
                FormQuickChip(
                    label = "+3 Days",
                    onClick = {
                        onOrderChange(
                            order.copy(
                                followUpDate = dateOffsetFromToday(3),
                                followUpStatus = if (order.followUpStatus == FollowUpStatus.NONE.label) {
                                    FollowUpStatus.PENDING_CALL.label
                                } else order.followUpStatus
                            )
                        )
                    }
                )
                FormQuickChip(
                    label = "Called Today",
                    bold = true,
                    onClick = {
                        onOrderChange(order.copy(lastContactedDate = todayDateString()))
                    },
                    modifier = Modifier.testTag("called_today_chip")
                )
                if (order.followUpDate.isNotBlank()) {
                    FormQuickChip(
                        label = "Clear",
                        onClick = { onOrderChange(order.copy(followUpDate = "")) }
                    )
                }
            }
        }
    }

    item(key = "customer_followup_notes_row", contentType = "form_row") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
                .padding(8.dp)
        ) {
            WorkshopTextField(
                value = order.followUpNotes,
                onValueChange = { onOrderChange(order.copy(followUpNotes = it)) },
                label = "Follow-Up Notes / Call Log",
                placeholder = "e.g. Customer approved ₹15,000 estimate, delivery Friday",
                capitalization = KeyboardCapitalization.Sentences,
                singleLine = true,
                maxLines = 2,
                showClearButton = true,
                testTag = "input_followup_notes"
            )
        }
    }
}

@Composable
private fun SectionTaskProgressBanner(summary: TaskProgressSummary) {
    if (summary.total == 0) return
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val trackColor = MaterialTheme.colorScheme.surface
    val fillColor = if (summary.completed == summary.total) {
        if (isDark) StatusGreenDark else StatusGreenLight
    } else {
        WorkshopOrangeAccent
    }
    val progress = summary.progressFraction.coerceIn(0f, 1f)

    val bannerBg = MaterialTheme.colorScheme.surfaceVariant
        .copy(alpha = 0.5f)
        .compositeOver(MaterialTheme.colorScheme.surface)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(bannerBg, FormCardRadius10)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${summary.inProgress} In Progress • ${summary.pending} Pending",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (summary.inProgress > 0) WorkshopOrangeAccent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${summary.completed}/${summary.total} Completed",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (summary.completed == summary.total) {
                    if (isDark) StatusGreenDark else StatusGreenLight
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                softWrap = false
            )
        }
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .drawBehind {
                    val radius = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(color = trackColor, cornerRadius = radius)
                    if (progress > 0f) {
                        drawRoundRect(
                            color = fillColor,
                            size = Size(width = size.width * progress, height = size.height),
                            cornerRadius = radius
                        )
                    }
                }
        )
    }
}

@Composable
private fun VirtualSectionHeaderBanner(
    title: String,
    subtitle: String? = null,
    summary: TaskProgressSummary? = null,
    headerAction: @Composable (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer()
            .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
            .padding(horizontal = 11.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .height(18.dp)
                        .background(WorkshopRed, FormRadius4)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (headerAction != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(modifier = Modifier.wrapContentWidth()) {
                    headerAction()
                }
            }
        }
        if (summary != null && summary.total > 0) {
            SectionTaskProgressBanner(summary = summary)
        }
    }
}

fun LazyListScope.workDetailsItems(
    workLines: List<WorkLine>,
    newlyAddedLineId: String?,
    onNewlyAddedHandled: (String) -> Unit,
    onSetNewlyAddedLineId: (String?) -> Unit,
    onWorkLinesChange: (List<WorkLine>) -> Unit,
    onDeleteWithUndo: (String, List<WorkLine>) -> Unit
) {
    item(key = "work_header_banner", contentType = "section_header") {
        val progressSummary = remember(workLines) {
            var pending = 0
            var inProgress = 0
            var completed = 0
            for (l in workLines) {
                if (l.description.isNotBlank() || l.type.isNotBlank() || l.amount > 0.0) {
                    when (TaskProgressStatus.fromLabel(l.taskStatus)) {
                        TaskProgressStatus.PENDING -> pending++
                        TaskProgressStatus.IN_PROGRESS -> inProgress++
                        TaskProgressStatus.COMPLETED -> completed++
                    }
                }
            }
            TaskProgressSummary(pending = pending, inProgress = inProgress, completed = completed)
        }
        VirtualSectionHeaderBanner(
            title = "Work & Panel Details",
            subtitle = "${workLines.size} / 30 lines • Category & status",
            summary = progressSummary
        )
    }

    itemsIndexed(
        items = workLines,
        key = { _, line -> "work_${line.id}" },
        contentType = { _, _ -> "work_line_card" }
    ) { index, line ->
        val currentWorkLines by rememberUpdatedState(workLines)
        val currentOnWorkLinesChange by rememberUpdatedState(onWorkLinesChange)
        val currentOnNewlyAddedHandled by rememberUpdatedState(onNewlyAddedHandled)
        val currentOnSetNewlyAddedLineId by rememberUpdatedState(onSetNewlyAddedLineId)
        val currentOnDeleteWithUndo by rememberUpdatedState(onDeleteWithUndo)
        val lineId = line.id

        WorkLineCardItem(
            index = index,
            line = line,
            canDuplicate = currentWorkLines.size < 30,
            isNewlyAdded = newlyAddedLineId == lineId,
            onNewlyAddedHandled = remember(lineId) { { currentOnNewlyAddedHandled(lineId) } },
            onUpdateLine = remember(lineId) {
                { updated ->
                    currentOnWorkLinesChange(currentWorkLines.map { if (it.id == lineId) updated else it })
                }
            },
            onDuplicateLine = remember(lineId) {
                {
                    val list = currentWorkLines
                    val pos = list.indexOfFirst { it.id == lineId }
                    val source = if (pos >= 0) list[pos] else line
                    val cloned = duplicateWorkLine(source)
                    val nextList = list.toMutableList().apply {
                        add(if (pos >= 0) pos + 1 else size, cloned)
                    }
                    currentOnSetNewlyAddedLineId(cloned.id)
                    currentOnWorkLinesChange(nextList)
                }
            },
            onConfirmDelete = remember(lineId, index) {
                {
                    currentOnDeleteWithUndo(
                        "Removed work line #${index + 1}",
                        currentWorkLines.filterNot { it.id == lineId }
                    )
                }
            }
        )
    }

    if (workLines.size < 30) {
        item(key = "work_add_footer", contentType = "add_button") {
            OutlinedButton(
                onClick = {
                    val added = WorkLine()
                    onSetNewlyAddedLineId(added.id)
                    onWorkLinesChange(workLines + added)
                },
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .testTag("add_work_line_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Add Work Line", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkLineCardItem(
    index: Int,
    line: WorkLine,
    canDuplicate: Boolean,
    isNewlyAdded: Boolean,
    onNewlyAddedHandled: () -> Unit,
    onUpdateLine: (WorkLine) -> Unit,
    onDuplicateLine: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showDeleteConfirm by remember(line.id) { mutableStateOf(false) }
    val bringIntoViewRequester = remember(line.id) { BringIntoViewRequester() }
    val focusRequester = remember(line.id) { FocusRequester() }

    LaunchedEffect(isNewlyAdded, line.id) {
        if (isNewlyAdded) {
            bringIntoViewRequester.bringIntoView()
            runCatching { focusRequester.requestFocus() }
            onNewlyAddedHandled()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer()
            .bringIntoViewRequester(bringIntoViewRequester)
            .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "#${index + 1}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false
            )
            WorkTypeSelectorPill(
                selectedType = line.type,
                onSelectType = { newType -> onUpdateLine(line.copy(type = newType)) },
                modifier = Modifier.weight(1f)
            )
            if (canDuplicate) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDuplicateLine()
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Duplicate work line ${index + 1}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            IconButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier
                    .size(32.dp)
                    .testTag("remove_work_line_$index")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Remove work line ${index + 1}",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth < 400.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WorkshopTextField(
                        value = line.description,
                        onValueChange = { desc -> onUpdateLine(line.copy(description = desc)) },
                        label = "Work / Panel / Part",
                        capitalization = KeyboardCapitalization.Sentences,
                        singleLine = true,
                        maxLines = 2,
                        showClearButton = true,
                        testTag = "work_desc_$index",
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                    RupeeAmountField(
                        lineKey = line.id,
                        amount = line.amount,
                        label = "Amount",
                        onAmountChange = { amt -> onUpdateLine(line.copy(amount = amt)) },
                        showClearButton = false,
                        testTag = "work_amount_$index",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WorkshopTextField(
                        value = line.description,
                        onValueChange = { desc -> onUpdateLine(line.copy(description = desc)) },
                        label = "Work / Panel / Part",
                        capitalization = KeyboardCapitalization.Sentences,
                        singleLine = true,
                        maxLines = 2,
                        showClearButton = true,
                        testTag = "work_desc_$index",
                        modifier = Modifier
                            .weight(1.3f)
                            .focusRequester(focusRequester)
                    )
                    RupeeAmountField(
                        lineKey = line.id,
                        amount = line.amount,
                        label = "Amount",
                        onAmountChange = { amt -> onUpdateLine(line.copy(amount = amt)) },
                        showClearButton = false,
                        testTag = "work_amount_$index",
                        modifier = Modifier.weight(1.0f)
                    )
                }
            }
        }

        TaskProgressPillSwitcher(
            currentStatus = line.taskStatus,
            onStatusChange = { newStatus -> onUpdateLine(line.copy(taskStatus = newStatus)) }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Remove Work Line #${index + 1}?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    line.description.ifBlank { "This work line will be removed from the order." },
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onConfirmDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WorkshopRed, contentColor = Color.White)
                ) {
                    Text("Remove", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun WorkTypeSelectorPill(
    selectedType: String,
    onSelectType: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val currentType = WorkType.fromLabel(selectedType)
    val (typeIcon, typeColor) = workTypeIconAndColor(currentType)
    val displayLabel = if (currentType == WorkType.NONE) "General / Other" else currentType.label

    val surfaceColor = MaterialTheme.colorScheme.surface
    val pillBg = typeColor.copy(alpha = 0.11f).compositeOver(surfaceColor)
    val pillBorder = typeColor.copy(alpha = 0.35f).compositeOver(pillBg)
    val iconBg = typeColor.copy(alpha = 0.16f).compositeOver(pillBg)

    Box(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 34.dp)
                .background(pillBg, FormRadius8)
                .border(1.dp, pillBorder, FormRadius8)
                .clickable { expanded = true }
                .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(20.dp)
                    .background(iconBg, FormRadius5)
            ) {
                Icon(
                    imageVector = typeIcon,
                    contentDescription = null,
                    tint = typeColor,
                    modifier = Modifier.size(13.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = displayLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Choose work category",
                tint = typeColor,
                modifier = Modifier.size(16.dp)
            )
        }

        if (expanded) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { expanded = false }
            ) {
                WorkType.dropdownOptions.forEach { option ->
                    val optionType = WorkType.fromLabel(option)
                    val (optIcon, optColor) = workTypeIconAndColor(optionType)
                    val isSelected = selectedType.equals(option, ignoreCase = true)
                    val optLabel = if (option.isBlank()) "General / Other" else option
                    val optBg = optColor.copy(alpha = 0.14f).compositeOver(surfaceColor)
                    DropdownMenuItem(
                        leadingIcon = {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(optBg, FormRadius6)
                            ) {
                                Icon(
                                    imageVector = optIcon,
                                    contentDescription = null,
                                    tint = optColor,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        },
                        text = {
                            Column {
                                Text(
                                    text = optLabel,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) optColor else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = optionType.hint,
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = optColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        onClick = {
                            expanded = false
                            onSelectType(option)
                        }
                    )
                }
            }
        }
    }
}

fun LazyListScope.additionalWorkItems(
    additionalLines: List<AdditionalWorkLine>,
    newlyAddedId: String?,
    onNewlyAddedHandled: (String) -> Unit,
    onSetNewlyAddedId: (String?) -> Unit,
    onAdditionalChange: (List<AdditionalWorkLine>) -> Unit,
    onDeleteWithUndo: (String, List<AdditionalWorkLine>) -> Unit
) {
    item(key = "additional_work_header", contentType = "section_header") {
        val progressSummary = remember(additionalLines) {
            var pending = 0
            var inProgress = 0
            var completed = 0
            for (l in additionalLines) {
                if (l.description.isNotBlank() || l.amount > 0.0) {
                    when (TaskProgressStatus.fromLabel(l.taskStatus)) {
                        TaskProgressStatus.PENDING -> pending++
                        TaskProgressStatus.IN_PROGRESS -> inProgress++
                        TaskProgressStatus.COMPLETED -> completed++
                    }
                }
            }
            TaskProgressSummary(pending = pending, inProgress = inProgress, completed = completed)
        }
        VirtualSectionHeaderBanner(
            title = "Additional Work After Agreement",
            subtitle = "Extra jobs requested later (included in total)",
            summary = progressSummary
        )
    }

    if (additionalLines.isEmpty()) {
        item(key = "additional_work_empty", contentType = "empty_hint") {
            Text(
                text = "No additional work added.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    } else {
        itemsIndexed(
            items = additionalLines,
            key = { _, line -> "extra_${line.id}" },
            contentType = { _, _ -> "additional_work_card" }
        ) { index, line ->
            val currentAdditional by rememberUpdatedState(additionalLines)
            val currentOnAdditionalChange by rememberUpdatedState(onAdditionalChange)
            val currentOnNewlyAddedHandled by rememberUpdatedState(onNewlyAddedHandled)
            val currentOnSetNewlyAddedId by rememberUpdatedState(onSetNewlyAddedId)
            val currentOnDeleteWithUndo by rememberUpdatedState(onDeleteWithUndo)
            val lineId = line.id

            AdditionalWorkCardItem(
                index = index,
                line = line,
                isNewlyAdded = newlyAddedId == lineId,
                onNewlyAddedHandled = remember(lineId) { { currentOnNewlyAddedHandled(lineId) } },
                onUpdateLine = remember(lineId) {
                    { updated ->
                        currentOnAdditionalChange(currentAdditional.map { if (it.id == lineId) updated else it })
                    }
                },
                onDuplicateLine = remember(lineId) {
                    {
                        val list = currentAdditional
                        val pos = list.indexOfFirst { it.id == lineId }
                        val source = if (pos >= 0) list[pos] else line
                        val cloned = duplicateAdditionalWorkLine(source)
                        val nextList = list.toMutableList().apply {
                            add(if (pos >= 0) pos + 1 else size, cloned)
                        }
                        currentOnSetNewlyAddedId(cloned.id)
                        currentOnAdditionalChange(nextList)
                    }
                },
                onConfirmDelete = remember(lineId, index) {
                    {
                        currentOnDeleteWithUndo(
                            "Removed extra work #${index + 1}",
                            currentAdditional.filterNot { it.id == lineId }
                        )
                    }
                }
            )
        }
    }

    item(key = "additional_work_add_footer", contentType = "add_button") {
        OutlinedButton(
            onClick = {
                val added = AdditionalWorkLine(dateAdded = todayDateString())
                onSetNewlyAddedId(added.id)
                onAdditionalChange(additionalLines + added)
            },
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .testTag("add_additional_work_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text("Add Extra Work", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AdditionalWorkCardItem(
    index: Int,
    line: AdditionalWorkLine,
    isNewlyAdded: Boolean,
    onNewlyAddedHandled: () -> Unit,
    onUpdateLine: (AdditionalWorkLine) -> Unit,
    onDuplicateLine: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showDeleteConfirm by remember(line.id) { mutableStateOf(false) }
    val bringIntoViewRequester = remember(line.id) { BringIntoViewRequester() }
    val focusRequester = remember(line.id) { FocusRequester() }

    LaunchedEffect(isNewlyAdded, line.id) {
        if (isNewlyAdded) {
            bringIntoViewRequester.bringIntoView()
            runCatching { focusRequester.requestFocus() }
            onNewlyAddedHandled()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer()
            .bringIntoViewRequester(bringIntoViewRequester)
            .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Extra #${index + 1}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDuplicateLine()
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Duplicate additional work ${index + 1}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove additional work ${index + 1}",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        WorkshopTextField(
            value = line.description,
            onValueChange = { desc -> onUpdateLine(line.copy(description = desc)) },
            label = "Additional Work Description",
            capitalization = KeyboardCapitalization.Sentences,
            singleLine = true,
            maxLines = 2,
            showClearButton = true,
            modifier = Modifier.focusRequester(focusRequester)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            DateFieldWithPicker(
                value = line.dateAdded,
                onValueChange = { dt -> onUpdateLine(line.copy(dateAdded = dt)) },
                label = "Date Added",
                modifier = Modifier.weight(1f)
            )
            RupeeAmountField(
                lineKey = line.id,
                amount = line.amount,
                label = "Amount",
                onAmountChange = { amt -> onUpdateLine(line.copy(amount = amt)) },
                showClearButton = false,
                modifier = Modifier.weight(1f)
            )
        }

        TaskProgressPillSwitcher(
            currentStatus = line.taskStatus,
            onStatusChange = { newStatus -> onUpdateLine(line.copy(taskStatus = newStatus)) }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Remove Extra #${index + 1}?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    line.description.ifBlank { "This additional work line will be removed." },
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onConfirmDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WorkshopRed, contentColor = Color.White)
                ) {
                    Text("Remove", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

fun LazyListScope.partsSectionItems(
    parts: List<PartLine>,
    newlyAddedId: String?,
    onNewlyAddedHandled: (String) -> Unit,
    onSetNewlyAddedId: (String?) -> Unit,
    onPartsChange: (List<PartLine>) -> Unit,
    onDeleteWithUndo: (String, List<PartLine>) -> Unit,
    vendorCategories: List<String>,
    savedVendors: List<VendorProfile>,
    catalogMaterials: List<MaterialItem> = emptyList(),
    ordersForCategories: List<RepairOrder> = emptyList(),
    screwSizes: List<String> = emptyList(),
    nutBoltSizes: List<String> = emptyList(),
    onQuickAddCategory: (String) -> Unit,
    onRenameCategory: (String, String) -> Unit = { _, _ -> },
    onDeleteCategory: (String) -> Unit = {},
    onAddSizePreset: (MaterialSizeKind, String) -> Unit = { _, _ -> },
    onRenameSizePreset: (MaterialSizeKind, String, String) -> Unit = { _, _, _ -> },
    onDeleteSizePreset: (MaterialSizeKind, String) -> Unit = { _, _ -> },
    onQuickAddVendor: (VendorProfile) -> Unit = {},
    isCompactWidth: Boolean
) {
    val billedParts = parts.filter { !it.isCustomerSupplied }
    val customerParts = parts.filter { it.isCustomerSupplied }
    val allCategories = buildList {
        addAll(collectAllVendorCategories(vendorCategories, savedVendors, emptyList(), catalogMaterials))
        parts.forEach { p ->
            val c = p.vendorCategory.trim()
            if (c.isNotEmpty() && none { it.equals(c, ignoreCase = true) }) {
                add(c)
            }
        }
    }

    item(key = "parts_header_banner", contentType = "section_header") {
        VirtualSectionHeaderBanner(
            title = "Parts & Suppliers",
            subtitle = "Track parts by shop, category & vehicle"
        )
    }

    if (parts.isEmpty()) {
        item(key = "parts_empty", contentType = "empty_hint") {
            Text(
                text = "No parts added yet.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }

    if (billedParts.isNotEmpty()) {
        item(key = "parts_billed_subheading", contentType = "subheading") {
            Text(
                text = "Billed Parts (Workshop / Insurer)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
        itemsIndexed(
            items = billedParts,
            key = { _, part -> "part_${part.id}" },
            contentType = { _, _ -> "part_editor_card" }
        ) { idx, part ->
            val currentParts by rememberUpdatedState(parts)
            val currentOnPartsChange by rememberUpdatedState(onPartsChange)
            val currentOnNewlyAddedHandled by rememberUpdatedState(onNewlyAddedHandled)
            val currentOnSetNewlyAddedId by rememberUpdatedState(onSetNewlyAddedId)
            val currentOnDeleteWithUndo by rememberUpdatedState(onDeleteWithUndo)
            val partId = part.id
            val label = "Part #${idx + 1}"
            PartEditorCard(
                indexLabel = label,
                part = part,
                isCustomerSupplied = false,
                isNewlyAdded = newlyAddedId == partId,
                onFocusHandled = remember(partId) { { currentOnNewlyAddedHandled(partId) } },
                partCategories = allCategories,
                savedVendors = savedVendors,
                catalogMaterials = catalogMaterials,
                ordersForCategories = ordersForCategories,
                screwSizes = screwSizes,
                nutBoltSizes = nutBoltSizes,
                onQuickAddCategory = onQuickAddCategory,
                onRenameCategory = onRenameCategory,
                onDeleteCategory = onDeleteCategory,
                onAddSizePreset = onAddSizePreset,
                onRenameSizePreset = onRenameSizePreset,
                onDeleteSizePreset = onDeleteSizePreset,
                onQuickAddVendor = onQuickAddVendor,
                onUpdate = remember(partId) {
                    { updated ->
                        currentOnPartsChange(currentParts.map { if (it.id == partId) updated else it })
                    }
                },
                onDuplicate = remember(partId) {
                    {
                        val list = currentParts
                        val pos = list.indexOfFirst { it.id == partId }
                        val source = if (pos >= 0) list[pos] else part
                        val cloned = duplicatePartLine(source)
                        val nextList = list.toMutableList().apply { add(if (pos >= 0) pos + 1 else size, cloned) }
                        currentOnSetNewlyAddedId(cloned.id)
                        currentOnPartsChange(nextList)
                    }
                },
                onConfirmRemove = remember(partId, label) {
                    {
                        currentOnDeleteWithUndo(
                            "Removed $label",
                            currentParts.filterNot { it.id == partId }
                        )
                    }
                }
            )
        }
    }

    if (customerParts.isNotEmpty()) {
        item(key = "parts_customer_subheading", contentType = "subheading") {
            val custPartBg = MaterialTheme.colorScheme.tertiaryContainer
                .copy(alpha = 0.6f)
                .compositeOver(MaterialTheme.colorScheme.background)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(custPartBg, FormRadius7)
                    .border(1.dp, WorkshopYellow, FormRadius7)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Customer-Supplied Parts (Not Billed)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
        itemsIndexed(
            items = customerParts,
            key = { _, part -> "part_cust_${part.id}" },
            contentType = { _, _ -> "part_editor_card" }
        ) { idx, part ->
            val currentParts by rememberUpdatedState(parts)
            val currentOnPartsChange by rememberUpdatedState(onPartsChange)
            val currentOnNewlyAddedHandled by rememberUpdatedState(onNewlyAddedHandled)
            val currentOnSetNewlyAddedId by rememberUpdatedState(onSetNewlyAddedId)
            val currentOnDeleteWithUndo by rememberUpdatedState(onDeleteWithUndo)
            val partId = part.id
            val label = "Customer Part #${idx + 1}"
            PartEditorCard(
                indexLabel = label,
                part = part,
                isCustomerSupplied = true,
                isNewlyAdded = newlyAddedId == partId,
                onFocusHandled = remember(partId) { { currentOnNewlyAddedHandled(partId) } },
                partCategories = allCategories,
                savedVendors = savedVendors,
                catalogMaterials = catalogMaterials,
                ordersForCategories = ordersForCategories,
                screwSizes = screwSizes,
                nutBoltSizes = nutBoltSizes,
                onQuickAddCategory = onQuickAddCategory,
                onRenameCategory = onRenameCategory,
                onDeleteCategory = onDeleteCategory,
                onAddSizePreset = onAddSizePreset,
                onRenameSizePreset = onRenameSizePreset,
                onDeleteSizePreset = onDeleteSizePreset,
                onQuickAddVendor = onQuickAddVendor,
                onUpdate = remember(partId) {
                    { updated ->
                        currentOnPartsChange(currentParts.map { if (it.id == partId) updated else it })
                    }
                },
                onDuplicate = remember(partId) {
                    {
                        val list = currentParts
                        val pos = list.indexOfFirst { it.id == partId }
                        val source = if (pos >= 0) list[pos] else part
                        val cloned = duplicatePartLine(source)
                        val nextList = list.toMutableList().apply { add(if (pos >= 0) pos + 1 else size, cloned) }
                        currentOnSetNewlyAddedId(cloned.id)
                        currentOnPartsChange(nextList)
                    }
                },
                onConfirmRemove = remember(partId, label) {
                    {
                        currentOnDeleteWithUndo(
                            "Removed $label",
                            currentParts.filterNot { it.id == partId }
                        )
                    }
                }
            )
        }
    }

    item(key = "parts_add_footer", contentType = "add_button") {
        OutlinedButton(
            onClick = {
                val added = PartLine()
                onSetNewlyAddedId(added.id)
                onPartsChange(parts + added)
            },
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .testTag("add_part_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text("Add Part", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PartEditorCard(
    indexLabel: String,
    part: PartLine,
    isCustomerSupplied: Boolean,
    isNewlyAdded: Boolean,
    onFocusHandled: () -> Unit,
    partCategories: List<String>,
    savedVendors: List<VendorProfile>,
    catalogMaterials: List<MaterialItem>,
    ordersForCategories: List<RepairOrder>,
    screwSizes: List<String>,
    nutBoltSizes: List<String>,
    onQuickAddCategory: (String) -> Unit,
    onRenameCategory: (String, String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onAddSizePreset: (MaterialSizeKind, String) -> Unit,
    onRenameSizePreset: (MaterialSizeKind, String, String) -> Unit,
    onDeleteSizePreset: (MaterialSizeKind, String) -> Unit,
    onQuickAddVendor: (VendorProfile) -> Unit,
    onUpdate: (PartLine) -> Unit,
    onDuplicate: () -> Unit,
    onConfirmRemove: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showManageCatDialog by remember(part.id) { mutableStateOf(false) }
    var showDeleteConfirm by remember(part.id) { mutableStateOf(false) }
    val bringIntoViewRequester = remember(part.id) { BringIntoViewRequester() }
    val focusRequester = remember(part.id) { FocusRequester() }

    LaunchedEffect(isNewlyAdded, part.id) {
        if (isNewlyAdded) {
            bringIntoViewRequester.bringIntoView()
            runCatching { focusRequester.requestFocus() }
            onFocusHandled()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer()
            .bringIntoViewRequester(bringIntoViewRequester)
            .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = indexLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isCustomerSupplied) "Not Billed" else formatInr(part.lineAmount),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCustomerSupplied) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDuplicate()
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Duplicate $indexLabel",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove $indexLabel",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Dedicated 2-row layout prevents Qty and Rate numbers from clipping on any phone width
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            WorkshopTextField(
                value = part.partName,
                onValueChange = { onUpdate(part.copy(partName = it)) },
                label = "Part Name",
                capitalization = KeyboardCapitalization.Words,
                showClearButton = true,
                modifier = Modifier.focusRequester(focusRequester)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                DecimalQtyField(
                    lineKey = "${part.id}_qty",
                    qty = part.qty,
                    onQtyChange = { onUpdate(part.copy(qty = it)) },
                    modifier = Modifier.weight(0.8f)
                )
                RupeeAmountField(
                    lineKey = "${part.id}_rate",
                    amount = part.rate,
                    label = "Rate (₹)",
                    onAmountChange = { onUpdate(part.copy(rate = it)) },
                    showClearButton = false,
                    testTag = "part_rate_${part.id}",
                    modifier = Modifier.weight(1.45f)
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            WorkshopDropdownField(
                label = "Supplied By",
                selectedValue = part.suppliedBy,
                options = PartSuppliedBy.options,
                onSelected = { onUpdate(part.copy(suppliedBy = it)) },
                modifier = Modifier.weight(1f)
            )
            WorkshopDropdownField(
                label = "Status",
                selectedValue = part.status,
                options = PartStatus.options,
                onSelected = { onUpdate(part.copy(status = it)) },
                modifier = Modifier.weight(1f)
            )
        }

        val partDividerColor = MaterialTheme.colorScheme.outlineVariant
            .copy(alpha = 0.6f)
            .compositeOver(MaterialTheme.colorScheme.surface)
        HorizontalDivider(color = partDividerColor)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WorkshopDropdownField(
                label = "Part / Material Category",
                selectedValue = part.vendorCategory,
                options = listOf("") + partCategories,
                emptyOptionLabel = "Select Category",
                onSelected = { onUpdate(part.copy(vendorCategory = it)) },
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = { showManageCatDialog = true },
                shape = FormRadius9,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 46.dp)
                    .testTag("manage_part_categories_${part.id}")
            ) {
                Icon(Icons.Default.Category, contentDescription = "Manage Categories", modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Edit", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }

        SearchableVendorDropdownField(
            value = part.vendorName,
            savedVendors = savedVendors,
            onValueChange = { onUpdate(part.copy(vendorName = it)) },
            onQuickAddVendor = { vendorName ->
                onQuickAddVendor(VendorProfile(name = vendorName))
                onUpdate(part.copy(vendorName = vendorName))
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Remove $indexLabel?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    part.partName.ifBlank { "This part line will be removed from the order." },
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onConfirmRemove()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WorkshopRed, contentColor = Color.White)
                ) {
                    Text("Remove", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showManageCatDialog) {
        MaterialCategoriesManagerDialog(
            categories = partCategories,
            materials = catalogMaterials,
            orders = ordersForCategories,
            screwSizes = screwSizes,
            nutBoltSizes = nutBoltSizes,
            onAddCategory = { added ->
                onQuickAddCategory(added)
                onUpdate(part.copy(vendorCategory = added))
            },
            onRenameCategory = { oldName, newName ->
                if (part.vendorCategory.equals(oldName, ignoreCase = true)) {
                    onUpdate(part.copy(vendorCategory = newName))
                }
                onRenameCategory(oldName, newName)
            },
            onDeleteCategory = { deleted ->
                if (part.vendorCategory.equals(deleted, ignoreCase = true)) {
                    onUpdate(part.copy(vendorCategory = UNCATEGORIZED_CATEGORY))
                }
                onDeleteCategory(deleted)
            },
            onAddSizePreset = onAddSizePreset,
            onRenameSizePreset = onRenameSizePreset,
            onDeleteSizePreset = onDeleteSizePreset,
            onDismiss = { showManageCatDialog = false }
        )
    }
}

@Composable
private fun SearchableVendorDropdownField(
    value: String,
    savedVendors: List<VendorProfile>,
    onValueChange: (String) -> Unit,
    onQuickAddVendor: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val filteredVendors = remember(savedVendors, value) {
        val q = value.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) savedVendors else {
            savedVendors.filter {
                it.name.lowercase(Locale.ROOT).contains(q) ||
                    it.phone.contains(q)
            }
        }
    }
    val exactMatchExists = remember(savedVendors, value) {
        val q = value.trim()
        q.isNotEmpty() && savedVendors.any { it.name.trim().equals(q, ignoreCase = true) }
    }
    val showMenu = expanded && (filteredVendors.isNotEmpty() || (value.trim().isNotEmpty() && !exactMatchExists))
    val colors = MaterialTheme.colorScheme

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Vendor / Shop Name (Search or Pick)",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (isFocused || expanded) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .background(colors.surface, FormRadius9)
                    .border(
                        if (isFocused || expanded) 1.5.dp else 1.dp,
                        if (isFocused || expanded) colors.primary else colors.outline,
                        FormRadius9
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Storefront,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier.weight(1f)
                ) {
                    if (value.isEmpty()) {
                        val hintColor = colors.onSurfaceVariant.copy(alpha = 0.72f).compositeOver(colors.surface)
                        Text(
                            text = "Type shop name or choose…",
                            fontSize = 13.5.sp,
                            color = hintColor
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = { incoming ->
                            onValueChange(incoming)
                            expanded = true
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 14.sp,
                            color = colors.onSurface
                        ),
                        cursorBrush = SolidColor(colors.primary),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused }
                            .testTag("searchable_vendor_dropdown")
                    )
                }
                if (value.isNotEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clickable {
                                onValueChange("")
                                expanded = true
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear vendor",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clickable { expanded = !expanded }
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = "Toggle vendor list",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (showMenu) {
                DropdownMenu(
                    expanded = true,
                    onDismissRequest = { expanded = false }
                ) {
                    filteredVendors.forEach { vendor ->
                        val isSelected = value.trim().equals(vendor.name.trim(), ignoreCase = true)
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isSelected) Icons.Default.Check else Icons.Default.Storefront,
                                    contentDescription = null,
                                    tint = if (isSelected) colors.primary else colors.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            text = {
                                Column {
                                    Text(
                                        text = vendor.name,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                    if (vendor.phone.isNotBlank()) {
                                        Text(
                                            text = vendor.phone,
                                            fontSize = 11.sp,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onValueChange(vendor.name)
                                expanded = false
                            }
                        )
                    }
                    val typed = value.trim()
                    if (typed.isNotEmpty() && !exactMatchExists) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = WorkshopRed,
                                    modifier = Modifier.size(17.dp)
                                )
                            },
                            text = {
                                Text(
                                    text = "Add \"$typed\" to Vendors",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WorkshopRed
                                )
                            },
                            onClick = {
                                onQuickAddVendor(typed)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

fun LazyListScope.advancePaymentsItems(
    payments: List<PaymentLine>,
    totals: OrderTotals,
    isBusy: Boolean,
    newlyAddedPaymentId: String?,
    onNewlyAddedHandled: (String) -> Unit,
    onSetNewlyAddedId: (String?) -> Unit,
    onPaymentsChange: (List<PaymentLine>) -> Unit,
    onDeleteWithUndo: (String, List<PaymentLine>) -> Unit,
    onMarkPaid: (String) -> Unit,
    onPrintReceipt: (PaymentLine?) -> Unit
) {
    item(key = "payments_header_banner", contentType = "section_header") {
        val haptic = LocalHapticFeedback.current
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        var markPaidMenuExpanded by remember { mutableStateOf(false) }

        fun applyQuickFillAmount(amountValue: Double) {
            val rounded = roundCurrency(amountValue.coerceAtLeast(0.0))
            if (rounded <= 0.004) return
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val blankLast = payments.lastOrNull()?.takeIf { it.amount <= 0.004 }
            if (blankLast != null) {
                onSetNewlyAddedId(blankLast.id)
                onPaymentsChange(
                    payments.dropLast(1) + blankLast.copy(
                        date = blankLast.date.ifBlank { todayDateString() },
                        amount = rounded,
                        timestamp = blankLast.timestamp.ifBlank { currentTimeString() }
                    )
                )
            } else {
                val newLine = PaymentLine(
                    date = todayDateString(),
                    amount = rounded,
                    timestamp = currentTimeString()
                )
                onSetNewlyAddedId(newLine.id)
                onPaymentsChange(payments + newLine)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            VirtualSectionHeaderBanner(
                title = "Payments & Receipts",
                subtitle = "Auto-marks Paid once received payments cover the bill"
            )

            if (totals.balanceDue > 0.004) {
                val dueBannerBg = WorkshopYellow
                    .copy(alpha = if (isDark) 0.14f else 0.25f)
                    .compositeOver(MaterialTheme.colorScheme.background)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(dueBannerBg, FormRadius9)
                        .border(1.dp, WorkshopYellow, FormRadius9)
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Balance Due: ${formatInr(totals.balanceDue)}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tap Mark Paid or use quick-fill chips",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Box {
                        Button(
                            onClick = { markPaidMenuExpanded = true },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDark) StatusGreenDark else StatusGreenLight,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("form_mark_paid_button")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Mark Paid", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                        if (markPaidMenuExpanded) {
                            DropdownMenu(
                                expanded = true,
                                onDismissRequest = { markPaidMenuExpanded = false }
                            ) {
                                PaymentMode.options.forEach { mode ->
                                    DropdownMenuItem(
                                        text = {
                                            Text("Paid via $mode (${formatInr(totals.balanceDue)})", fontWeight = FontWeight.SemiBold)
                                        },
                                        onClick = {
                                            markPaidMenuExpanded = false
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onMarkPaid(mode)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // 1-tap quick-fill payment chips
                FastWrapRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalGap = 6.dp,
                    verticalGap = 5.dp
                ) {
                    FormQuickChip(
                        label = "Full (${formatInr(totals.balanceDue)})",
                        bold = true,
                        onClick = { applyQuickFillAmount(totals.balanceDue) }
                    )
                    val halfBalance = roundCurrency(totals.balanceDue / 2.0)
                    if (halfBalance >= 100.0) {
                        FormQuickChip(
                            label = "50% (${formatInr(halfBalance)})",
                            onClick = { applyQuickFillAmount(halfBalance) }
                        )
                    }
                    FormQuickChip(
                        label = "+₹500",
                        onClick = { applyQuickFillAmount(500.0) }
                    )
                    FormQuickChip(
                        label = "+₹1,000",
                        onClick = { applyQuickFillAmount(1000.0) }
                    )
                }
            } else if (totals.totalAmount > 0.004 || totals.totalReceived > 0.004) {
                val greenTint = if (isDark) StatusGreenDark else StatusGreenLight
                val greenBg = greenTint.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.background)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(greenBg, FormRadius9)
                        .border(1.dp, greenTint, FormRadius9)
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = greenTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Order automatically marked Paid in Full",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = greenTint,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (payments.isEmpty()) {
        item(key = "payments_empty", contentType = "empty_hint") {
            Text(
                text = "No payments recorded yet.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    } else {
        itemsIndexed(
            items = payments,
            key = { _, pay -> "pay_${pay.id}" },
            contentType = { _, _ -> "payment_line_card" }
        ) { index, pay ->
            val currentPayments by rememberUpdatedState(payments)
            val currentOnPaymentsChange by rememberUpdatedState(onPaymentsChange)
            val currentOnNewlyAddedHandled by rememberUpdatedState(onNewlyAddedHandled)
            val currentOnPrintReceipt by rememberUpdatedState(onPrintReceipt)
            val currentOnDeleteWithUndo by rememberUpdatedState(onDeleteWithUndo)
            val payId = pay.id

            PaymentLineCardItem(
                index = index,
                pay = pay,
                isNewlyAdded = newlyAddedPaymentId == payId,
                onNewlyAddedHandled = remember(payId) { { currentOnNewlyAddedHandled(payId) } },
                onUpdatePay = remember(payId) {
                    { updated ->
                        currentOnPaymentsChange(currentPayments.map { if (it.id == payId) updated else it })
                    }
                },
                onPrintReceipt = remember(payId, pay) { { currentOnPrintReceipt(pay) } },
                onConfirmDelete = remember(payId, index) {
                    {
                        currentOnDeleteWithUndo(
                            "Removed payment #${index + 1}",
                            currentPayments.filterNot { it.id == payId }
                        )
                    }
                }
            )
        }
    }

    item(key = "payments_add_footer", contentType = "add_button") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val added = PaymentLine(
                        date = todayDateString(),
                        timestamp = currentTimeString()
                    )
                    onSetNewlyAddedId(added.id)
                    onPaymentsChange(payments + added)
                },
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .testTag("add_payment_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Add Payment",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (payments.any { it.amount > 0.001 }) {
                Button(
                    onClick = { onPrintReceipt(null) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WorkshopBlack,
                        contentColor = WorkshopYellow
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .testTag("form_print_receipt_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Receipt",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PaymentLineCardItem(
    index: Int,
    pay: PaymentLine,
    isNewlyAdded: Boolean,
    onNewlyAddedHandled: () -> Unit,
    onUpdatePay: (PaymentLine) -> Unit,
    onPrintReceipt: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    var showDeleteConfirm by remember(pay.id) { mutableStateOf(false) }
    val bringIntoViewRequester = remember(pay.id) { BringIntoViewRequester() }
    val amountFocusRequester = remember(pay.id) { FocusRequester() }

    LaunchedEffect(isNewlyAdded, pay.id) {
        if (isNewlyAdded) {
            bringIntoViewRequester.bringIntoView()
            runCatching { amountFocusRequester.requestFocus() }
            onNewlyAddedHandled()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer()
            .bringIntoViewRequester(bringIntoViewRequester)
            .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Text(
                    text = "Payment #${index + 1}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (pay.timestamp.isNotBlank()) {
                    Text(
                        text = pay.timestamp,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surfaceVariant, FormRadius4)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (pay.amount > 0.001) {
                    TextButton(
                        onClick = onPrintReceipt,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.heightIn(min = 32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                            contentDescription = "Receipt for payment ${index + 1}",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Receipt", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove payment ${index + 1}",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            DateFieldWithPicker(
                value = pay.date,
                onValueChange = { dt -> onUpdatePay(pay.copy(date = dt)) },
                label = "Date",
                modifier = Modifier.weight(1f)
            )
            WorkshopDropdownField(
                label = "Mode",
                selectedValue = pay.mode,
                options = PaymentMode.options,
                onSelected = { mode -> onUpdatePay(pay.copy(mode = mode)) },
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            WorkshopTextField(
                value = pay.reference,
                onValueChange = { ref -> onUpdatePay(pay.copy(reference = ref)) },
                label = "Reference / Note",
                showClearButton = true,
                modifier = Modifier.weight(1.1f)
            )
            WorkshopTextField(
                value = pay.receivedBy,
                onValueChange = { rec -> onUpdatePay(pay.copy(receivedBy = rec)) },
                label = "Received By",
                capitalization = KeyboardCapitalization.Words,
                showClearButton = true,
                modifier = Modifier.weight(0.9f)
            )
        }

        RupeeAmountField(
            lineKey = pay.id,
            amount = pay.amount,
            label = "Amount Received",
            onAmountChange = { amt ->
                onUpdatePay(
                    pay.copy(
                        amount = amt,
                        timestamp = pay.timestamp.ifBlank { currentTimeString() }
                    )
                )
            },
            focusRequester = amountFocusRequester,
            testTag = "payment_amount_$index"
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Remove Payment #${index + 1}?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Remove ${formatInr(pay.amount)} (${pay.mode}) from this order?",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onConfirmDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WorkshopRed, contentColor = Color.White)
                ) {
                    Text("Remove", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun DualCostSummaryCard(
    totals: OrderTotals,
    includeMaterialsInReceipt: Boolean,
    isLumpSumDeal: Boolean = false,
    onToggleIncludeInReceipt: ((Boolean) -> Unit)? = null,
    isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f
) {
    SectionCard(
        title = if (isLumpSumDeal) "Package & Cost Summary" else "Cost Breakdown",
        subtitle = if (includeMaterialsInReceipt) {
            "Materials included in receipt"
        } else {
            "Materials tracked internally"
        },
        isDark = isDark,
        headerAction = {
            val badgeBg = if (includeMaterialsInReceipt) {
                (if (isDark) StatusGreenDark else StatusGreenLight)
                    .copy(alpha = 0.16f)
                    .compositeOver(MaterialTheme.colorScheme.surface)
            } else {
                WorkshopYellow
                    .copy(alpha = if (isDark) 0.18f else 0.35f)
                    .compositeOver(MaterialTheme.colorScheme.surface)
            }
            Box(
                modifier = Modifier
                    .background(badgeBg, FormRadius7)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (includeMaterialsInReceipt) "In Receipt" else "Internal Only",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (includeMaterialsInReceipt) {
                        if (isDark) StatusGreenDark else StatusGreenLight
                    } else {
                        if (isDark) WorkshopYellow else WorkshopBlack
                    }
                )
            }
        }
    ) {
        val cardTileBg = MaterialTheme.colorScheme.surfaceVariant
            .copy(alpha = 0.5f)
            .compositeOver(MaterialTheme.colorScheme.surface)
        val totalMatBannerBg = WorkshopYellow
            .copy(alpha = if (isDark) 0.16f else 0.35f)
            .compositeOver(MaterialTheme.colorScheme.surface)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(cardTileBg, FormRadius9)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormRadius9)
                        .padding(horizontal = 9.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (isLumpSumDeal) "Package Total" else "Base Repair Cost",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isLumpSumDeal) {
                            "Itemized: ${formatInr(totals.itemizedSubtotal)}"
                        } else {
                            "(Without Materials)"
                        },
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formatInr(totals.baseRepairCost),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("dual_base_repair_cost")
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(cardTileBg, FormRadius9)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormRadius9)
                        .padding(horizontal = 9.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Additional Materials",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (includeMaterialsInReceipt) "(Added to Receipt)" else "(Internal Cost)",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formatInr(totals.materialsCost),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = WorkshopOrangeAccent,
                        modifier = Modifier.testTag("dual_materials_cost")
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(totalMatBannerBg, FormRadius9)
                    .border(1.dp, WorkshopYellow, FormRadius9)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Total Cost (With Materials)",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Customer Receipt Total: ${formatInr(totals.totalAmount)}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatInr(totals.totalWithMaterials),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.testTag("dual_total_with_materials")
                )
            }

            if (onToggleIncludeInReceipt != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleIncludeInReceipt(!includeMaterialsInReceipt) }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Include Materials in Customer Receipt",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (includeMaterialsInReceipt) {
                                "ON: Logged materials appear on customer receipt & total"
                            } else {
                                "OFF: Tracked internally without billing on receipt"
                            },
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = includeMaterialsInReceipt,
                        onCheckedChange = onToggleIncludeInReceipt,
                        colors = SwitchDefaults.colors(checkedTrackColor = WorkshopRed),
                        modifier = Modifier.testTag("switch_include_materials_receipt")
                    )
                }
            }
        }
    }
}

fun LazyListScope.orderMaterialsSectionItems(
    materialUsages: List<OrderMaterialUsage>,
    includeMaterialsInReceipt: Boolean,
    catalogMaterials: List<MaterialItem>,
    categories: List<String>,
    ordersForCategories: List<RepairOrder> = emptyList(),
    screwSizes: List<String> = emptyList(),
    nutBoltSizes: List<String> = emptyList(),
    onQuickAddCategory: (String) -> Unit = {},
    onRenameCategory: (String, String) -> Unit = { _, _ -> },
    onDeleteCategory: (String) -> Unit = {},
    onAddSizePreset: (MaterialSizeKind, String) -> Unit = { _, _ -> },
    onRenameSizePreset: (MaterialSizeKind, String, String) -> Unit = { _, _, _ -> },
    onDeleteSizePreset: (MaterialSizeKind, String) -> Unit = { _, _ -> },
    onToggleIncludeInReceipt: (Boolean) -> Unit,
    onUsagesChange: (List<OrderMaterialUsage>) -> Unit,
    onDeleteWithUndo: (String, List<OrderMaterialUsage>) -> Unit
) {
    val cumulative = summarizeCumulativeMaterials(materialUsages)
    val totalMaterialsCost = roundCurrency(materialUsages.sumOf { it.effectiveAmount })

    item(key = "order_materials_header_banner", contentType = "section_header") {
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        var showManagerDialog by remember { mutableStateOf(false) }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            VirtualSectionHeaderBanner(
                title = "Workshop Materials Used",
                subtitle = "Screws (in), nut-bolts & washers (No.), locks & consumables",
                headerAction = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val mgrBorder = WorkshopYellow.copy(alpha = 0.6f).compositeOver(MaterialTheme.colorScheme.surface)
                        OutlinedButton(
                            onClick = { showManagerDialog = true },
                            shape = FormRadius7,
                            contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp),
                            border = BorderStroke(1.dp, mgrBorder),
                            modifier = Modifier
                                .heightIn(min = 28.dp)
                                .testTag("order_materials_manage_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Edit Categories and Sizes",
                                tint = WorkshopYellow,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Categories / Sizes", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = WorkshopYellow, maxLines = 1, softWrap = false)
                        }
                        Text(
                            text = formatInr(totalMaterialsCost),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = WorkshopOrangeAccent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            )

            if (showManagerDialog) {
                MaterialCategoriesManagerDialog(
                    categories = categories,
                    materials = catalogMaterials,
                    orders = ordersForCategories,
                    screwSizes = screwSizes,
                    nutBoltSizes = nutBoltSizes,
                    onAddCategory = onQuickAddCategory,
                    onRenameCategory = { oldName, newName ->
                        onRenameCategory(oldName, newName)
                        onUsagesChange(
                            materialUsages.map {
                                if (it.category.equals(oldName, ignoreCase = true)) it.copy(category = newName) else it
                            }
                        )
                    },
                    onDeleteCategory = { deleted ->
                        onDeleteCategory(deleted)
                        onUsagesChange(
                            materialUsages.map {
                                if (it.category.equals(deleted, ignoreCase = true)) it.copy(category = UNCATEGORIZED_CATEGORY) else it
                            }
                        )
                    },
                    onAddSizePreset = onAddSizePreset,
                    onRenameSizePreset = { kind, oldSize, newSize ->
                        onRenameSizePreset(kind, oldSize, newSize)
                        onUsagesChange(
                            materialUsages.map { u ->
                                if (inferMaterialSizeKind(u.materialName, u.category) == kind &&
                                    u.sizeVariant.trim().equals(oldSize.trim(), ignoreCase = true)
                                ) {
                                    u.copy(sizeVariant = newSize)
                                } else {
                                    u
                                }
                            }
                        )
                    },
                    onDeleteSizePreset = onDeleteSizePreset,
                    onDismiss = { showManagerDialog = false }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer()
                    .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
                    .border(
                        1.dp,
                        if (includeMaterialsInReceipt) WorkshopRed else MaterialTheme.colorScheme.outlineVariant,
                        FormCardRadius10
                    )
                    .clickable { onToggleIncludeInReceipt(!includeMaterialsInReceipt) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add Materials to Customer Receipt",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (includeMaterialsInReceipt) {
                            "ON • Included in customer bill & receipt"
                        } else {
                            "OFF • Tracked for workshop only (hidden on receipt)"
                        },
                        fontSize = 10.5.sp,
                        color = if (includeMaterialsInReceipt) WorkshopRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = includeMaterialsInReceipt,
                    onCheckedChange = onToggleIncludeInReceipt,
                    colors = SwitchDefaults.colors(checkedTrackColor = WorkshopRed),
                    modifier = Modifier.testTag("materials_tab_receipt_switch")
                )
            }

            if (cumulative.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isDark) Color(0xFF1F2430) else Color(0xFFF6F8FC), FormRadius9)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormRadius9)
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Summary (${cumulative.size} item${if (cumulative.size == 1) "" else "s"})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    cumulative.forEach { sum ->
                        val sumKind = inferMaterialSizeKind(sum.materialName, "")
                        val sizeLabel = if (sumKind != MaterialSizeKind.LOCK_NO_SIZE && sum.sizeVariant.isNotBlank()) " (${sum.sizeVariant})" else ""
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${sum.materialName}$sizeLabel × ${formatQty(sum.totalQty)}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = formatInr(sum.totalAmount),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }

    if (materialUsages.isEmpty()) {
        item(key = "order_materials_empty", contentType = "empty_hint") {
            Text(
                text = "Tap \"Pick Item\" to add screws, bolts, washers, or locks, or tap \"Custom\" to enter any item.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    } else {
        itemsIndexed(
            items = materialUsages,
            key = { _, usage -> "omat_${usage.id}" },
            contentType = { _, _ -> "order_material_card" }
        ) { idx, usage ->
            val currentUsages by rememberUpdatedState(materialUsages)
            val currentOnUsagesChange by rememberUpdatedState(onUsagesChange)
            val currentOnDeleteWithUndo by rememberUpdatedState(onDeleteWithUndo)
            val usageId = usage.id

            val linkedCatalog = catalogMaterials.firstOrNull {
                (usage.materialId.isNotBlank() && it.id == usage.materialId) ||
                    (usage.materialName.isNotBlank() && it.name.equals(usage.materialName, ignoreCase = true))
            }
            OrderMaterialUsageCard(
                index = idx,
                usage = usage,
                catalogItem = linkedCatalog,
                catalogMaterials = catalogMaterials,
                ordersForCategories = ordersForCategories,
                categories = categories,
                screwSizes = screwSizes,
                nutBoltSizes = nutBoltSizes,
                onQuickAddCategory = onQuickAddCategory,
                onRenameCategory = onRenameCategory,
                onDeleteCategory = onDeleteCategory,
                onAddSizePreset = onAddSizePreset,
                onRenameSizePreset = onRenameSizePreset,
                onDeleteSizePreset = onDeleteSizePreset,
                onUpdate = remember(usageId) {
                    { updated ->
                        currentOnUsagesChange(currentUsages.map { if (it.id == usageId) updated else it })
                    }
                },
                onDelete = remember(usageId, idx) {
                    {
                        val label = currentUsages.firstOrNull { it.id == usageId }?.materialName?.ifBlank { null }
                            ?: "material #${idx + 1}"
                        currentOnDeleteWithUndo(
                            "Removed $label",
                            currentUsages.filterNot { it.id == usageId }
                        )
                    }
                }
            )
        }
    }

    item(key = "order_materials_add_footer", contentType = "add_button") {
        OrderMaterialPickerFooter(
            catalogMaterials = catalogMaterials,
            onAddFromCatalog = { mat, chosenSize ->
                val matKind = inferMaterialSizeKind(mat.name, mat.category)
                val rawSize = chosenSize?.takeIf { it.isNotBlank() } ?: mat.sizeVariant
                val resolvedSize = if (matKind == MaterialSizeKind.LOCK_NO_SIZE || !isSizeAllowedForKind(rawSize, matKind)) {
                    ""
                } else {
                    rawSize
                }
                val resolvedRate = mat.rateForSize(resolvedSize)
                val added = OrderMaterialUsage(
                    materialId = mat.id,
                    materialName = mat.name,
                    category = mat.category.ifBlank { UNCATEGORIZED_CATEGORY },
                    sizeVariant = resolvedSize,
                    stage = MaterialStage.DURING_REPAIR.label,
                    qty = 1.0,
                    unitRate = resolvedRate
                )
                onUsagesChange(materialUsages + added)
            },
            onAddCustom = {
                val custom = OrderMaterialUsage(
                    materialName = "",
                    category = UNCATEGORIZED_CATEGORY,
                    stage = MaterialStage.DURING_REPAIR.label,
                    qty = 1.0,
                    unitRate = 0.0
                )
                onUsagesChange(materialUsages + custom)
            }
        )
    }
}

@Composable
private fun OrderMaterialPickerFooter(
    catalogMaterials: List<MaterialItem>,
    onAddFromCatalog: (MaterialItem, String?) -> Unit,
    onAddCustom: () -> Unit
) {
    var showCatalogDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Button(
            onClick = { showCatalogDialog = true },
            colors = ButtonDefaults.buttonColors(
                containerColor = WorkshopBlack,
                contentColor = WorkshopYellow
            ),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier
                .weight(1.2f)
                .heightIn(min = 42.dp)
                .testTag("pick_catalog_material_button")
        ) {
            Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text("Pick Item", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
            onClick = onAddCustom,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .weight(0.9f)
                .heightIn(min = 42.dp)
                .testTag("add_custom_material_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text("Custom", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        }
    }

    if (showCatalogDialog) {
        var search by remember { mutableStateOf("") }
        val filtered = remember(catalogMaterials, search) {
            val q = search.trim().lowercase(Locale.ROOT)
            if (q.isEmpty()) catalogMaterials else {
                catalogMaterials.filter {
                    it.name.lowercase(Locale.ROOT).contains(q) ||
                        it.sizeVariant.lowercase(Locale.ROOT).contains(q) ||
                        it.category.lowercase(Locale.ROOT).contains(q)
                }
            }
        }
        Dialog(
            onDismissRequest = { showCatalogDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth(0.93f)
                    .padding(vertical = 24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = "Pick Workshop Item",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Tap an item or pick a size directly",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = { showCatalogDialog = false }) {
                            Text("Close", maxLines = 1, softWrap = false)
                        }
                    }

                    StreamlinedSearchBar(
                        searchQuery = search,
                        onSearchChange = { search = it },
                        placeholder = "Search screws, bolts, washers, locks…",
                        testTag = "order_catalog_picker_search"
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (filtered.isEmpty()) {
                            Text(
                                text = "No matching items in Materials list.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        } else {
                            filtered.forEach { mat ->
                                val matKind = inferMaterialSizeKind(mat.name, mat.category)
                                val visibleSizeRates = if (matKind == MaterialSizeKind.LOCK_NO_SIZE) {
                                    emptyList()
                                } else {
                                    mat.sizeRates.entries.filter { (sz, _) -> isSizeAllowedForKind(sz, matKind) }
                                }
                                val matItemBg = MaterialTheme.colorScheme.surfaceVariant
                                    .copy(alpha = 0.45f)
                                    .compositeOver(MaterialTheme.colorScheme.surface)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(matItemBg, FormRadius9)
                                        .border(
                                            1.dp,
                                            if (mat.isLowStock) WorkshopOrangeAccent else MaterialTheme.colorScheme.outlineVariant,
                                            FormRadius9
                                        )
                                        .clickable {
                                            onAddFromCatalog(mat, null)
                                            showCatalogDialog = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MaterialHardwareVectorBadge(
                                            name = mat.name,
                                            category = mat.category,
                                            isLowStock = mat.isLowStock,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            val singleSizeHint = if (
                                                matKind != MaterialSizeKind.LOCK_NO_SIZE &&
                                                mat.sizeVariant.isNotBlank() &&
                                                visibleSizeRates.isEmpty() &&
                                                isSizeAllowedForKind(mat.sizeVariant, matKind)
                                            ) {
                                                " (${mat.sizeVariant})"
                                            } else {
                                                ""
                                            }
                                            Text(
                                                text = mat.name + singleSizeHint,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Stock: ${formatQty(mat.stockQty)}",
                                                    fontSize = 11.sp,
                                                    color = if (mat.isLowStock) WorkshopRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = if (mat.isLowStock) FontWeight.Bold else FontWeight.Normal,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                if (mat.isLowStock) {
                                                    Icon(
                                                        imageVector = Icons.Default.WarningAmber,
                                                        contentDescription = "Low Stock",
                                                        tint = WorkshopRed,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = formatInr(mat.rateForSize(if (matKind == MaterialSizeKind.LOCK_NO_SIZE) "" else mat.sizeVariant)),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    if (visibleSizeRates.isNotEmpty()) {
                                        FastWrapRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalGap = 5.dp,
                                            verticalGap = 4.dp
                                        ) {
                                            val sizePillBg = WorkshopYellow
                                                .copy(alpha = 0.35f)
                                                .compositeOver(MaterialTheme.colorScheme.surface)
                                            visibleSizeRates.forEach { (sz, rt) ->
                                                Box(
                                                    modifier = Modifier
                                                        .background(sizePillBg, FormRadius6)
                                                        .border(1.dp, WorkshopOrangeAccent, FormRadius6)
                                                        .clickable {
                                                            onAddFromCatalog(mat, sz)
                                                            showCatalogDialog = false
                                                        }
                                                        .padding(horizontal = 7.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = "+ $sz • ${formatInr(rt)}",
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = WorkshopBlack
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderMaterialUsageCard(
    index: Int,
    usage: OrderMaterialUsage,
    catalogItem: MaterialItem?,
    catalogMaterials: List<MaterialItem>,
    ordersForCategories: List<RepairOrder>,
    categories: List<String>,
    screwSizes: List<String>,
    nutBoltSizes: List<String>,
    onQuickAddCategory: (String) -> Unit,
    onRenameCategory: (String, String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onAddSizePreset: (MaterialSizeKind, String) -> Unit,
    onRenameSizePreset: (MaterialSizeKind, String, String) -> Unit,
    onDeleteSizePreset: (MaterialSizeKind, String) -> Unit,
    onUpdate: (OrderMaterialUsage) -> Unit,
    onDelete: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var catMenuExpanded by remember { mutableStateOf(false) }
    var manageDialogInitialTab by remember(usage.id) { mutableStateOf<Int?>(null) }
    val sizeKind = remember(usage.materialName, usage.category) {
        inferMaterialSizeKind(usage.materialName, usage.category)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer()
            .background(MaterialTheme.colorScheme.surface, FormCardRadius10)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormCardRadius10)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Compact header: Hardware Vector + # + Category chip + Total + Remove
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                MaterialHardwareVectorBadge(
                    name = usage.materialName,
                    category = usage.category,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "#${index + 1}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false
                )
                Box(modifier = Modifier.weight(1f, fill = false)) {
                    val catPillBg = MaterialTheme.colorScheme.surfaceVariant
                        .copy(alpha = 0.7f)
                        .compositeOver(MaterialTheme.colorScheme.surface)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(catPillBg, FormRadius6)
                            .clickable { catMenuExpanded = true }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = usage.category.ifBlank { UNCATEGORIZED_CATEGORY },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Change category",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    if (catMenuExpanded) {
                        DropdownMenu(
                            expanded = true,
                            onDismissRequest = { catMenuExpanded = false }
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat, fontSize = 13.sp) },
                                    onClick = {
                                        catMenuExpanded = false
                                        val nextKind = inferMaterialSizeKind(usage.materialName, cat)
                                        val nextSize = if (nextKind == MaterialSizeKind.LOCK_NO_SIZE || !isSizeAllowedForKind(usage.sizeVariant, nextKind)) "" else usage.sizeVariant
                                        onUpdate(usage.copy(category = cat, sizeVariant = nextSize))
                                    }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Manage Categories & Sizes…", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WorkshopRed) },
                                leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, tint = WorkshopRed, modifier = Modifier.size(16.dp)) },
                                onClick = {
                                    catMenuExpanded = false
                                    manageDialogInitialTab = 0
                                }
                            )
                        }
                    }
                }
                if (usage.isOverridden) {
                    val customBg = WorkshopYellow.copy(alpha = 0.3f).compositeOver(MaterialTheme.colorScheme.surface)
                    Text(
                        text = "Custom ₹",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) WorkshopYellow else WorkshopBlack,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .background(customBg, FormRadius4)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatInr(usage.effectiveAmount),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove material ${index + 1}",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        // Item Name & Size (strict unit enforcement: locks have NO size; screws use inches; bolts/washers use No.)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WorkshopTextField(
                value = usage.materialName,
                onValueChange = { nextName ->
                    val nextKind = inferMaterialSizeKind(nextName, usage.category)
                    val nextSize = if (nextKind == MaterialSizeKind.LOCK_NO_SIZE || !isSizeAllowedForKind(usage.sizeVariant, nextKind)) {
                        ""
                    } else {
                        usage.sizeVariant
                    }
                    onUpdate(usage.copy(materialName = nextName, sizeVariant = nextSize))
                },
                label = "Item Name",
                capitalization = KeyboardCapitalization.Words,
                showClearButton = true,
                modifier = Modifier.weight(1.35f)
            )
            if (sizeKind != MaterialSizeKind.LOCK_NO_SIZE) {
                WorkshopTextField(
                    value = usage.sizeVariant,
                    onValueChange = { nextSize ->
                        val clean = nextSize.trim()
                        if (clean.isNotEmpty() && !isSizeAllowedForKind(clean, sizeKind)) {
                            return@WorkshopTextField
                        }
                        val mappedRate = catalogItem?.takeIf {
                            it.sizeRates.entries.any { e -> e.key.equals(clean, ignoreCase = true) }
                        }?.rateForSize(nextSize)
                        onUpdate(
                            usage.copy(
                                sizeVariant = nextSize,
                                unitRate = mappedRate ?: usage.unitRate,
                                overrideTotalAmount = if (mappedRate != null) null else usage.overrideTotalAmount
                            )
                        )
                    },
                    label = when (sizeKind) {
                        MaterialSizeKind.SCREW_INCHES -> "Size (Inch)"
                        MaterialSizeKind.NUT_BOLT_WASHER_NO -> "Size (No.)"
                        else -> "Size (Opt.)"
                    },
                    showClearButton = true,
                    modifier = Modifier.weight(0.85f)
                )
            }
        }

        if (sizeKind == MaterialSizeKind.LOCK_NO_SIZE) {
            Text(
                text = "Push Lock / Padlock • Fixed unit rate (no size needed)",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val sizeEntries: List<Pair<String, Double?>> = remember(catalogItem, sizeKind, screwSizes, nutBoltSizes) {
                val catalogFiltered = catalogItem?.sizeRates?.entries
                    ?.filter { (sz, _) -> isSizeAllowedForKind(sz, sizeKind) }
                    ?.map { it.key to it.value }
                    .orEmpty()
                if (catalogFiltered.isNotEmpty()) {
                    catalogFiltered
                } else {
                    when (sizeKind) {
                        MaterialSizeKind.SCREW_INCHES -> screwSizes.filter { isSizeAllowedForKind(it, sizeKind) }.map { it to null }
                        MaterialSizeKind.NUT_BOLT_WASHER_NO -> nutBoltSizes.filter { isSizeAllowedForKind(it, sizeKind) }.map { it to null }
                        else -> emptyList()
                    }
                }
            }
            if (sizeEntries.isNotEmpty() || sizeKind == MaterialSizeKind.SCREW_INCHES || sizeKind == MaterialSizeKind.NUT_BOLT_WASHER_NO) {
                FastWrapRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalGap = 5.dp,
                    verticalGap = 5.dp
                ) {
                    val unselectedChipBg = MaterialTheme.colorScheme.surfaceVariant
                        .copy(alpha = 0.5f)
                        .compositeOver(MaterialTheme.colorScheme.surface)
                    sizeEntries.forEach { (sz, szRate) ->
                        val isSelected = usage.sizeVariant.trim().equals(sz.trim(), ignoreCase = true)
                        val chipLabel = if (szRate != null) "$sz • ${formatInr(szRate)}" else sz
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 28.dp)
                                .background(
                                    if (isSelected) WorkshopYellow else unselectedChipBg,
                                    FormRadius7
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) WorkshopOrangeAccent else MaterialTheme.colorScheme.outlineVariant,
                                    FormRadius7
                                )
                                .clickable {
                                    val newRate = szRate ?: catalogItem?.rateForSize(sz) ?: usage.unitRate
                                    onUpdate(
                                        usage.copy(
                                            sizeVariant = sz,
                                            unitRate = newRate,
                                            overrideTotalAmount = null
                                        )
                                    )
                                }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = chipLabel,
                                fontSize = 10.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) WorkshopBlack else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    if (sizeKind == MaterialSizeKind.SCREW_INCHES || sizeKind == MaterialSizeKind.NUT_BOLT_WASHER_NO) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 28.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outline, FormRadius7)
                                .clickable {
                                    manageDialogInitialTab = if (sizeKind == MaterialSizeKind.SCREW_INCHES) 1 else 2
                                }
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Edit Sizes",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Responsive Qty / Price / Custom ₹ layout so numbers never clip on compact widths
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth < 400.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DecimalQtyField(
                            lineKey = "mat_u_qty_${usage.id}",
                            qty = usage.qty,
                            onQtyChange = { onUpdate(usage.copy(qty = it)) },
                            modifier = Modifier.weight(0.85f)
                        )
                        RupeeAmountField(
                            lineKey = "mat_u_rate_${usage.id}_${usage.sizeVariant}",
                            amount = usage.unitRate,
                            label = "Price (₹)",
                            onAmountChange = { onUpdate(usage.copy(unitRate = it)) },
                            showClearButton = false,
                            modifier = Modifier.weight(1.15f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RupeeAmountField(
                            lineKey = "mat_u_override_${usage.id}_${usage.overrideTotalAmount != null}",
                            amount = usage.overrideTotalAmount ?: 0.0,
                            label = "Custom ₹",
                            onAmountChange = { amt ->
                                onUpdate(usage.copy(overrideTotalAmount = if (amt > 0.0) amt else null))
                            },
                            showClearButton = false,
                            modifier = Modifier.weight(1f)
                        )
                        if (usage.overrideTotalAmount != null) {
                            TextButton(
                                onClick = { onUpdate(usage.copy(overrideTotalAmount = null)) },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.heightIn(min = 36.dp)
                            ) {
                                Text("Auto", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DecimalQtyField(
                        lineKey = "mat_u_qty_${usage.id}",
                        qty = usage.qty,
                        onQtyChange = { onUpdate(usage.copy(qty = it)) },
                        modifier = Modifier.weight(0.75f)
                    )
                    RupeeAmountField(
                        lineKey = "mat_u_rate_${usage.id}_${usage.sizeVariant}",
                        amount = usage.unitRate,
                        label = "Price (₹)",
                        onAmountChange = { onUpdate(usage.copy(unitRate = it)) },
                        showClearButton = false,
                        modifier = Modifier.weight(1f)
                    )
                    RupeeAmountField(
                        lineKey = "mat_u_override_${usage.id}_${usage.overrideTotalAmount != null}",
                        amount = usage.overrideTotalAmount ?: 0.0,
                        label = "Custom ₹",
                        onAmountChange = { amt ->
                            onUpdate(usage.copy(overrideTotalAmount = if (amt > 0.0) amt else null))
                        },
                        showClearButton = false,
                        modifier = Modifier.weight(1.05f)
                    )
                    if (usage.overrideTotalAmount != null) {
                        TextButton(
                            onClick = { onUpdate(usage.copy(overrideTotalAmount = null)) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.heightIn(min = 36.dp)
                        ) {
                            Text("Auto", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    manageDialogInitialTab?.let { tab ->
        MaterialCategoriesManagerDialog(
            categories = categories,
            materials = catalogMaterials,
            orders = ordersForCategories,
            screwSizes = screwSizes,
            nutBoltSizes = nutBoltSizes,
            initialTab = tab,
            onAddCategory = { added ->
                onQuickAddCategory(added)
                onUpdate(usage.copy(category = added))
            },
            onRenameCategory = { oldName, newName ->
                if (usage.category.equals(oldName, ignoreCase = true)) {
                    onUpdate(usage.copy(category = newName))
                }
                onRenameCategory(oldName, newName)
            },
            onDeleteCategory = { deleted ->
                if (usage.category.equals(deleted, ignoreCase = true)) {
                    onUpdate(usage.copy(category = UNCATEGORIZED_CATEGORY))
                }
                onDeleteCategory(deleted)
            },
            onAddSizePreset = onAddSizePreset,
            onRenameSizePreset = { kind, oldSize, newSize ->
                if (sizeKind == kind && usage.sizeVariant.trim().equals(oldSize.trim(), ignoreCase = true)) {
                    onUpdate(usage.copy(sizeVariant = newSize))
                }
                onRenameSizePreset(kind, oldSize, newSize)
            },
            onDeleteSizePreset = onDeleteSizePreset,
            onDismiss = { manageDialogInitialTab = null }
        )
    }
}

@Composable
fun LumpSumPackageDealCard(
    orderId: String,
    isLumpSumDeal: Boolean,
    lumpSumAmount: Double,
    lumpSumReceiptMode: String,
    totals: OrderTotals,
    onToggleLumpSum: (Boolean) -> Unit,
    onLumpSumAmountChange: (Double) -> Unit,
    onReceiptModeChange: (LumpSumReceiptMode) -> Unit,
    isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f
) {
    val activeMode = LumpSumReceiptMode.fromValue(lumpSumReceiptMode)
    val haptic = LocalHapticFeedback.current
    val activeGreen = if (isDark) StatusGreenDark else StatusGreenLight

    SectionCard(
        title = "Package Deal",
        subtitle = "Flat total for all listed work & parts",
        isDark = isDark,
        headerAction = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isLumpSumDeal) {
                    val pkgBadgeBg = WorkshopYellow
                        .copy(alpha = if (isDark) 0.22f else 0.45f)
                        .compositeOver(MaterialTheme.colorScheme.surface)
                    Box(
                        modifier = Modifier
                            .background(pkgBadgeBg, FormRadius7)
                            .border(1.dp, WorkshopOrangeAccent, FormRadius7)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "PACKAGE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) WorkshopYellow else WorkshopBlack,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Switch(
                    checked = isLumpSumDeal,
                    onCheckedChange = { checked ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleLumpSum(checked)
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = WorkshopRed),
                    modifier = Modifier.testTag("switch_lump_sum_deal")
                )
            }
        }
    ) {
        AnimatedVisibility(
            visible = isLumpSumDeal,
            enter = expandVertically(tween(200)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RupeeAmountField(
                    lineKey = "${orderId}_lump_sum",
                    amount = lumpSumAmount,
                    label = "Package Total (₹)",
                    onAmountChange = onLumpSumAmountChange,
                    showClearButton = true,
                    testTag = "input_lump_sum_amount"
                )

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "Receipt Display",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        LumpSumReceiptMode.entries.forEach { mode ->
                            val isSelected = activeMode == mode
                            val borderColor = if (isSelected) WorkshopOrangeAccent else MaterialTheme.colorScheme.outlineVariant
                            val bgColor = (if (isSelected) {
                                WorkshopYellow.copy(alpha = if (isDark) 0.16f else 0.28f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            }).compositeOver(MaterialTheme.colorScheme.surface)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .background(bgColor, FormRadius9)
                                    .border(if (isSelected) 1.5.dp else 1.dp, borderColor, FormRadius9)
                                    .clickable {
                                        if (!isSelected) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onReceiptModeChange(mode)
                                        }
                                    }
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                                    .testTag(
                                        if (mode == LumpSumReceiptMode.COMBINED_PACKAGE) {
                                            "lump_sum_mode_combined"
                                        } else {
                                            "lump_sum_mode_itemized"
                                        }
                                    ),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = mode.shortLabel,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isSelected) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = WorkshopOrangeAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = mode.description,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Compact comparison strip: Itemized vs Package
                val adj = totals.packageAdjustment
                val hasDiscount = adj < -0.004
                val hasMarkup = adj > 0.004
                val adjColor = when {
                    hasDiscount -> activeGreen
                    hasMarkup -> WorkshopOrangeAccent
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val formattedAdj = if (hasMarkup) "+${formatInr(adj)}" else formatInr(adj)
                val compBg = MaterialTheme.colorScheme.surfaceVariant
                    .copy(alpha = 0.5f)
                    .compositeOver(MaterialTheme.colorScheme.surface)
                val adjBg = adjColor.copy(alpha = 0.14f).compositeOver(compBg)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(compBg, FormRadius9)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FormRadius9)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Itemized: ${formatInr(totals.itemizedSubtotal)}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .testTag("lump_sum_itemized_subtotal")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Package: ${formatInr(lumpSumAmount)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.testTag("lump_sum_agreed_amount")
                        )
                        if (kotlin.math.abs(adj) > 0.004) {
                            Box(
                                modifier = Modifier
                                    .background(adjBg, FormRadius7)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = formattedAdj,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = adjColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.testTag("lump_sum_adjustment_badge")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TotalsBreakdownSection(
    totals: OrderTotals,
    includeMaterialsInReceipt: Boolean = false,
    isLumpSumDeal: Boolean = false,
    lumpSumReceiptMode: String = LumpSumReceiptMode.COMBINED_PACKAGE.name,
    isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f
) {
    val activeMode = LumpSumReceiptMode.fromValue(lumpSumReceiptMode)
    SectionCard(
        title = "Live Totals & Payment Summary",
        subtitle = if (isLumpSumDeal) {
            "Package Deal • ${activeMode.shortLabel}"
        } else {
            "Category breakdown"
        },
        isDark = isDark,
        headerAction = { PaymentStatusBadge(status = totals.paymentStatus, isDark = isDark) }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactCategoryTile(WorkType.DENTING, totals.denting, modifier = Modifier.weight(1f))
                CompactCategoryTile(WorkType.PAINTING, totals.painting, modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactCategoryTile(WorkType.MECHANICAL, totals.mechanical, modifier = Modifier.weight(1f))
                CompactCategoryTile(WorkType.WIRING, totals.wiring, modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactCategoryTile(WorkType.INTERIOR, totals.interior, modifier = Modifier.weight(1f))
                CompactCategoryTile(WorkType.EXTERIOR, totals.exterior, modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactCategoryTile(WorkType.OTHER, totals.other, modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(2.dp))
            TotalRow("Additional Work", totals.additionalWork)
            TotalRow("Parts Billed (Workshop & Insurer)", totals.partsBilled)
            if (isLumpSumDeal) {
                TotalRow("Itemized Total", totals.itemizedSubtotal)
                TotalRow(
                    label = if (totals.packageAdjustment < -0.004) {
                        "Package Discount"
                    } else {
                        "Package Adjustment"
                    },
                    amount = totals.packageAdjustment
                )
                TotalRow("Package Total", totals.baseRepairCost, bold = true)
            } else {
                TotalRow("Base Repair Cost (Without Materials)", totals.baseRepairCost, bold = true)
            }
            TotalRow(
                label = if (includeMaterialsInReceipt) {
                    "Additional Materials (Included in Receipt)"
                } else {
                    "Additional Materials (Internal Tracking Only)"
                },
                amount = totals.materialsCost
            )
            TotalRow("Total Cost (With Materials)", totals.totalWithMaterials)

            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WorkshopYellow, FormRadius9)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            isLumpSumDeal && includeMaterialsInReceipt -> "PACKAGE + MATERIALS"
                            isLumpSumDeal -> "PACKAGE TOTAL"
                            includeMaterialsInReceipt -> "RECEIPT TOTAL (WITH MATERIALS)"
                            else -> "CUSTOMER BILL TOTAL"
                        },
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = WorkshopBlack,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatInr(totals.totalAmount),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = WorkshopBlack,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("totals_total_amount")
                    )
                }
            }

            TotalRow("Total Received", totals.totalReceived, bold = true)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Balance Due",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatInr(totals.balanceDue),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.testTag("totals_balance_due")
                )
            }
        }
    }
}

@Composable
private fun CompactCategoryTile(
    workType: WorkType,
    amount: Double,
    modifier: Modifier = Modifier
) {
    val (icon, tint) = workTypeIconAndColor(workType)
    val tileBg = MaterialTheme.colorScheme.surfaceVariant
        .copy(alpha = 0.4f)
        .compositeOver(MaterialTheme.colorScheme.surface)
    val iconTileBg = tint.copy(alpha = 0.14f).compositeOver(tileBg)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(tileBg, FormRadius8)
            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, FormRadius8)
            .padding(horizontal = 7.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(20.dp)
                    .background(iconTileBg, FormRadius5)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(12.dp)
                )
            }
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = workType.label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = formatInr(amount),
            fontSize = 12.sp,
            fontWeight = if (amount > 0.0) FontWeight.Bold else FontWeight.Medium,
            color = if (amount > 0.0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun TotalRow(label: String, amount: Double, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = formatInr(amount),
            fontSize = 13.5.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false
        )
    }
}
