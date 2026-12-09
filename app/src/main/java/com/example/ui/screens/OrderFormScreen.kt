package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.calculator.OrderValidationResult
import com.example.domain.calculator.calculateOrderTotals
import com.example.domain.calculator.collectAllVendorCategories
import com.example.domain.calculator.createSettlementPaymentOrder
import com.example.domain.calculator.formatInr
import com.example.domain.calculator.isLogicallyModifiedComparedTo
import com.example.domain.calculator.validateRequiredOrderFields
import com.example.model.MaterialItem
import com.example.model.MaterialSizeKind
import com.example.model.PaymentLine
import com.example.model.RepairOrder
import com.example.model.VendorCatalogState
import com.example.model.VendorProfile
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.StaticWorkshopAccentBrush
import com.example.ui.components.copyToClipboardWithToast
import com.example.ui.theme.Dimens
import com.example.ui.theme.HeaderSlateBottom
import com.example.ui.theme.HeaderSlateTop
import com.example.ui.theme.WorkshopBlack
import com.example.ui.theme.WorkshopOrangeAccent
import com.example.ui.theme.WorkshopRed
import com.example.ui.theme.WorkshopYellow
import com.example.viewmodel.OrderDetailTab
import kotlinx.coroutines.delay

private val StickyHeaderBrush = Brush.horizontalGradient(listOf(HeaderSlateTop, HeaderSlateBottom))
private val TotalYellowBrush = Brush.horizontalGradient(listOf(WorkshopYellow, Color(0xFFFFD54F)))
private val SaveActiveBrush = Brush.horizontalGradient(listOf(WorkshopRed, WorkshopOrangeAccent))
private val SaveBusyBrush = Brush.horizontalGradient(listOf(Color.Gray, Color.Gray))
private val FormTabShape = RoundedCornerShape(9.dp)
private val FormBadgeShape4 = RoundedCornerShape(4.dp)
private val FormButtonShape8 = RoundedCornerShape(8.dp)
private val FormButtonShape9 = RoundedCornerShape(9.dp)

private fun OrderDetailTab.icon(): ImageVector = when (this) {
    OrderDetailTab.CUSTOMER -> Icons.Default.Person
    OrderDetailTab.WORK -> Icons.Default.Build
    OrderDetailTab.PARTS -> Icons.Default.Inventory2
    OrderDetailTab.PAYMENTS -> Icons.Default.Payments
}

private fun OrderDetailTab.testTag(): String = when (this) {
    OrderDetailTab.CUSTOMER -> "form_tab_customer"
    OrderDetailTab.WORK -> "form_tab_work"
    OrderDetailTab.PARTS -> "form_tab_parts"
    OrderDetailTab.PAYMENTS -> "form_tab_payments"
}

@Composable
fun OrderFormScreen(
    initialOrder: RepairOrder,
    baselineOrder: RepairOrder = initialOrder,
    initialTab: OrderDetailTab = OrderDetailTab.CUSTOMER,
    isExistingOrder: Boolean,
    isBusy: Boolean,
    onDraftChange: (RepairOrder) -> Unit = {},
    onTabChange: (OrderDetailTab) -> Unit = {},
    onBack: () -> Unit,
    onSave: (RepairOrder) -> Unit,
    onDuplicateOrder: (RepairOrder) -> Unit = {},
    onPrintReceipt: (RepairOrder, PaymentLine?) -> Unit = { _, _ -> },
    onDelete: (String) -> Unit,
    onNotifyMessage: (String) -> Unit = {},
    vendorCatalog: VendorCatalogState = VendorCatalogState(),
    ordersForCategories: List<RepairOrder> = emptyList(),
    onQuickAddVendorCategory: (String) -> Unit = {},
    onRenameVendorCategory: (String, String) -> Unit = { _, _ -> },
    catalogMaterials: List<MaterialItem> = emptyList(),
    onDeleteVendorCategory: (String) -> Unit = {},
    onAddSizePreset: (MaterialSizeKind, String) -> Unit = { _, _ -> },
    onRenameSizePreset: (MaterialSizeKind, String, String) -> Unit = { _, _, _ -> },
    onDeleteSizePreset: (MaterialSizeKind, String) -> Unit = { _, _ -> },
    onQuickAddVendor: (VendorProfile) -> Unit = {},
    externalImeVisible: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var draft by remember(initialOrder.id) { mutableStateOf(initialOrder) }
    var attemptedSave by remember(initialOrder.id) { mutableStateOf(false) }
    var validationResult by remember(initialOrder.id) { mutableStateOf(OrderValidationResult()) }
    var activeTab by remember(initialOrder.id) { mutableStateOf(initialTab) }
    var showUnsavedDialog by remember(initialOrder.id) { mutableStateOf(false) }
    var showDeleteOrderDialog by remember(initialOrder.id) { mutableStateOf(false) }
    var lineUndoState by remember(initialOrder.id) { mutableStateOf<Pair<RepairOrder, String>?>(null) }
    var newlyAddedWorkId by remember(initialOrder.id) { mutableStateOf<String?>(null) }
    var newlyAddedExtraId by remember(initialOrder.id) { mutableStateOf<String?>(null) }
    var newlyAddedPartId by remember(initialOrder.id) { mutableStateOf<String?>(null) }
    var newlyAddedPaymentId by remember(initialOrder.id) { mutableStateOf<String?>(null) }

    // Sync when ViewModel finishes saving/updating the baseline snapshot
    LaunchedEffect(baselineOrder) {
        if (baselineOrder.id == draft.id && baselineOrder != draft) {
            draft = baselineOrder
        }
    }

    LaunchedEffect(initialTab) {
        activeTab = initialTab
    }

    LaunchedEffect(lineUndoState) {
        if (lineUndoState != null) {
            delay(4000L)
            lineUndoState = null
        }
    }

    fun updateDraft(next: RepairOrder) {
        draft = next
        onDraftChange(next)
        if (attemptedSave) {
            validationResult = validateRequiredOrderFields(next)
        }
    }

    fun commitLineDeleteWithUndo(message: String, applyChange: (RepairOrder) -> RepairOrder) {
        val previous = draft
        val next = applyChange(previous)
        updateDraft(next)
        lineUndoState = previous to message
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val hasUnsavedChanges by remember(baselineOrder) {
        derivedStateOf { draft.isLogicallyModifiedComparedTo(baselineOrder) }
    }

    fun handleBackRequest() {
        if (hasUnsavedChanges) {
            showUnsavedDialog = true
        } else {
            onBack()
        }
    }

    BackHandler { handleBackRequest() }

    val allVendorCategories = remember(vendorCatalog, ordersForCategories, catalogMaterials) {
        collectAllVendorCategories(
            customCategories = vendorCatalog.customCategories,
            savedVendors = vendorCatalog.vendors,
            orders = ordersForCategories,
            materials = catalogMaterials
        )
    }

    val totals by remember {
        derivedStateOf { calculateOrderTotals(draft) }
    }

    val activeWorkCount by remember {
        derivedStateOf {
            draft.workLines.count { it.description.isNotBlank() || it.type.isNotBlank() || it.amount > 0.0 } +
                draft.additionalWorkLines.count { it.description.isNotBlank() || it.amount > 0.0 }
        }
    }
    val activePartsCount by remember {
        derivedStateOf {
            draft.parts.count { it.partName.isNotBlank() || it.rate > 0.0 || it.vendorName.isNotBlank() } +
                draft.materialUsages.count { it.materialName.isNotBlank() || it.qty > 0.0 || it.effectiveAmount > 0.0 }
        }
    }
    val activePaymentsCount by remember {
        derivedStateOf {
            draft.payments.count { it.amount > 0.0 || it.reference.isNotBlank() }
        }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val customerListState = rememberLazyListState()
    val workListState = rememberLazyListState()
    val partsListState = rememberLazyListState()
    val paymentsListState = rememberLazyListState()

    fun triggerSave(closeAfterSave: Boolean = false) {
        if (isBusy) return
        val check = validateRequiredOrderFields(draft)
        if (!check.isValid) {
            attemptedSave = true
            validationResult = check
            activeTab = OrderDetailTab.CUSTOMER
            onTabChange(OrderDetailTab.CUSTOMER)
            onNotifyMessage(check.summaryMessage)
        } else {
            validationResult = OrderValidationResult()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onSave(draft)
            if (closeAfterSave) {
                onBack()
            }
        }
    }

    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val maxWidthDp = configuration.screenWidthDp.dp
    val maxHeightDp = configuration.screenHeightDp.dp
    val imeInsets = WindowInsets.ime
    val isImeOpen by remember(density, imeInsets, externalImeVisible) {
        derivedStateOf { externalImeVisible || imeInsets.getBottom(density) > 0 }
    }
    val isWideContent = maxWidthDp >= 480.dp
    val isCompactWidth = maxWidthDp < 360.dp
    val compactImeChrome = isImeOpen && maxHeightDp < 720.dp
    val formBottomPad = if (maxWidthDp >= 880.dp) 104.dp else 20.dp

    Column(
        modifier = modifier.fillMaxSize()
    ) {
            // Clean Top Navigation Header (Back + Tap-to-copy Order Summary + Duplicate + Delete)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = if (compactImeChrome) 2.dp else 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { handleBackRequest() },
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = if (compactImeChrome) 2.dp else 4.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .heightIn(min = if (compactImeChrome) 32.dp else 38.dp)
                            .testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Back", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = draft.vehicleRegNo.isNotBlank() || draft.orderNo.isNotBlank()) {
                                val copyTarget = draft.vehicleRegNo.ifBlank { draft.orderNo }
                                val copyLabel = if (draft.vehicleRegNo.isNotBlank()) "Vehicle Reg" else "Order No"
                                copyToClipboardWithToast(
                                    context = context,
                                    haptic = haptic,
                                    label = copyLabel,
                                    value = copyTarget,
                                    onNotify = onNotifyMessage
                                )
                            }
                            .padding(horizontal = 3.dp, vertical = 2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = buildString {
                                    append(draft.orderNo.ifBlank { "New Order" })
                                    if (draft.vehicleRegNo.isNotBlank()) {
                                        append(" • ${draft.vehicleRegNo}")
                                    }
                                },
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (hasUnsavedChanges) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "UNSAVED",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WorkshopOrangeAccent,
                                    modifier = Modifier
                                        .background(
                                            WorkshopOrangeAccent.copy(alpha = 0.2f).compositeOver(MaterialTheme.colorScheme.surface),
                                            FormBadgeShape4
                                        )
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (!compactImeChrome || maxHeightDp >= 420.dp) {
                            Text(
                                text = draft.customerName.ifBlank { "Customer details pending" },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDuplicateOrder(draft)
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .size(if (compactImeChrome) 32.dp else 38.dp)
                            .testTag("duplicate_order_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Duplicate order",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(if (compactImeChrome) 16.dp else 18.dp)
                        )
                    }

                    if (isExistingOrder) {
                        Button(
                            onClick = { showDeleteOrderDialog = true },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = if (compactImeChrome) 2.dp else 4.dp),
                            modifier = Modifier
                                .heightIn(min = if (compactImeChrome) 32.dp else 38.dp)
                                .testTag("delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete order",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Delete",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Adaptive Segmented 4-Tab Bar: Customer | Work | Parts | Payments
                val horizontalTabLayout = isWideContent || compactImeChrome
                val compactLabelFont = if (isCompactWidth) 10.sp else 10.5.sp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = if (compactImeChrome) 2.dp else 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OrderDetailTab.entries.forEach { tab ->
                        val isSelected = activeTab == tab
                        val countBadge = when (tab) {
                            OrderDetailTab.CUSTOMER -> null
                            OrderDetailTab.WORK -> activeWorkCount.takeIf { it > 0 }
                            OrderDetailTab.PARTS -> activePartsCount.takeIf { it > 0 }
                            OrderDetailTab.PAYMENTS -> activePaymentsCount.takeIf { it > 0 }
                        }
                        val tabBg = if (isSelected) {
                            WorkshopYellow
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                                .copy(alpha = 0.6f)
                                .compositeOver(MaterialTheme.colorScheme.surface)
                        }
                        val tabFg = if (isSelected) WorkshopBlack else MaterialTheme.colorScheme.onSurfaceVariant

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = if (compactImeChrome) 32.dp else 42.dp)
                                .background(tabBg, FormTabShape)
                                .border(
                                    1.dp,
                                    if (isSelected) WorkshopOrangeAccent else MaterialTheme.colorScheme.outlineVariant,
                                    FormTabShape
                                )
                                .clickable {
                                    activeTab = tab
                                    onTabChange(tab)
                                }
                                .testTag(tab.testTag())
                        ) {
                            if (horizontalTabLayout) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = if (compactImeChrome) 4.dp else 7.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = tab.icon(),
                                        contentDescription = null,
                                        tint = tabFg,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (countBadge != null) "${tab.label} ($countBadge)" else tab.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = tabFg,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp, vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = tab.icon(),
                                            contentDescription = null,
                                            tint = tabFg,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        if (countBadge != null) {
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Box(
                                                modifier = Modifier
                                                    .background(
                                                        if (isSelected) WorkshopBlack.copy(alpha = 0.14f).compositeOver(tabBg)
                                                        else WorkshopOrangeAccent.copy(alpha = 0.18f).compositeOver(tabBg),
                                                        FormBadgeShape4
                                                    )
                                                    .padding(horizontal = 4.dp, vertical = 0.5.dp)
                                            ) {
                                                Text(
                                                    text = countBadge.toString(),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) WorkshopBlack else WorkshopOrangeAccent
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tab.label,
                                        fontSize = compactLabelFont,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = tabFg,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            // Focused Tab Content Area (Direct switch avoids dual-list AnimatedContent composition)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                when (activeTab) {
                    OrderDetailTab.CUSTOMER -> {
                            LazyColumn(
                                state = customerListState,
                                contentPadding = PaddingValues(
                                    start = Dimens.ScreenHorizontalPadding,
                                    end = Dimens.ScreenHorizontalPadding,
                                    top = 8.dp,
                                    bottom = formBottomPad
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 860.dp)
                            ) {
                                customerAndVehicleItems(
                                    order = draft,
                                    existingOrders = ordersForCategories,
                                    onOrderChange = { updateDraft(it) },
                                    onNotifyMessage = onNotifyMessage,
                                    validation = validationResult,
                                    isWide = isWideContent,
                                    isCompactWidth = isCompactWidth,
                                    isDark = isDark
                                )
                                insuranceAndSurveyorItems(
                                    order = draft,
                                    onOrderChange = { updateDraft(it) },
                                    onNotifyMessage = onNotifyMessage,
                                    validation = validationResult,
                                    isCompactWidth = isCompactWidth,
                                    isDark = isDark
                                )
                                customerFollowUpItems(
                                    order = draft,
                                    onOrderChange = { updateDraft(it) },
                                    onNotifyMessage = onNotifyMessage,
                                    isCompactWidth = isCompactWidth,
                                    isDark = isDark
                                )
                                item(key = "dual_cost_summary_section", contentType = "section_card") {
                                    DualCostSummaryCard(
                                        totals = totals,
                                        includeMaterialsInReceipt = draft.includeMaterialsInReceipt,
                                        isLumpSumDeal = draft.isLumpSumDeal,
                                        onToggleIncludeInReceipt = { include ->
                                            updateDraft(draft.copy(includeMaterialsInReceipt = include))
                                        },
                                        isDark = isDark
                                    )
                                }
                                item(key = "customer_bottom_spacer", contentType = "spacer") {
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                            }
                        }

                    OrderDetailTab.WORK -> {
                        LazyColumn(
                            state = workListState,
                            contentPadding = PaddingValues(
                                start = Dimens.ScreenHorizontalPadding,
                                end = Dimens.ScreenHorizontalPadding,
                                top = 8.dp,
                                bottom = formBottomPad
                            ),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 860.dp)
                        ) {
                            workDetailsItems(
                                workLines = draft.workLines,
                                newlyAddedLineId = newlyAddedWorkId,
                                onNewlyAddedHandled = { id -> if (newlyAddedWorkId == id) newlyAddedWorkId = null },
                                onSetNewlyAddedLineId = { id -> newlyAddedWorkId = id },
                                onWorkLinesChange = { updateDraft(draft.copy(workLines = it)) },
                                onDeleteWithUndo = { msg, nextWork ->
                                    commitLineDeleteWithUndo(msg) { it.copy(workLines = nextWork) }
                                }
                            )
                            item(key = "work_section_divider", contentType = "spacer") {
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            additionalWorkItems(
                                additionalLines = draft.additionalWorkLines,
                                newlyAddedId = newlyAddedExtraId,
                                onNewlyAddedHandled = { id -> if (newlyAddedExtraId == id) newlyAddedExtraId = null },
                                onSetNewlyAddedId = { id -> newlyAddedExtraId = id },
                                onAdditionalChange = { updateDraft(draft.copy(additionalWorkLines = it)) },
                                onDeleteWithUndo = { msg, nextExtra ->
                                    commitLineDeleteWithUndo(msg) { it.copy(additionalWorkLines = nextExtra) }
                                }
                            )
                            item(key = "work_lump_sum_card", contentType = "section_card") {
                                LumpSumPackageDealCard(
                                    orderId = draft.id,
                                    isLumpSumDeal = draft.isLumpSumDeal,
                                    lumpSumAmount = draft.lumpSumAmount,
                                    lumpSumReceiptMode = draft.lumpSumReceiptMode,
                                    totals = totals,
                                    onToggleLumpSum = { enabled ->
                                        updateDraft(draft.copy(isLumpSumDeal = enabled))
                                    },
                                    onLumpSumAmountChange = { amt ->
                                        updateDraft(draft.copy(lumpSumAmount = amt))
                                    },
                                    onReceiptModeChange = { mode ->
                                        updateDraft(draft.copy(lumpSumReceiptMode = mode.name))
                                    },
                                    isDark = isDark
                                )
                            }
                            item(key = "work_bottom_spacer", contentType = "spacer") {
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }

                    OrderDetailTab.PARTS -> {
                        LazyColumn(
                            state = partsListState,
                            contentPadding = PaddingValues(
                                start = Dimens.ScreenHorizontalPadding,
                                end = Dimens.ScreenHorizontalPadding,
                                top = 8.dp,
                                bottom = formBottomPad
                            ),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 860.dp)
                        ) {
                            partsSectionItems(
                                parts = draft.parts,
                                newlyAddedId = newlyAddedPartId,
                                onNewlyAddedHandled = { id -> if (newlyAddedPartId == id) newlyAddedPartId = null },
                                onSetNewlyAddedId = { id -> newlyAddedPartId = id },
                                onPartsChange = { updateDraft(draft.copy(parts = it)) },
                                onDeleteWithUndo = { msg, nextParts ->
                                    commitLineDeleteWithUndo(msg) { it.copy(parts = nextParts) }
                                },
                                vendorCategories = allVendorCategories,
                                savedVendors = vendorCatalog.vendors,
                                catalogMaterials = catalogMaterials,
                                ordersForCategories = ordersForCategories,
                                screwSizes = vendorCatalog.screwSizes,
                                nutBoltSizes = vendorCatalog.nutBoltSizes,
                                onQuickAddCategory = onQuickAddVendorCategory,
                                onRenameCategory = onRenameVendorCategory,
                                onDeleteCategory = onDeleteVendorCategory,
                                onAddSizePreset = onAddSizePreset,
                                onRenameSizePreset = onRenameSizePreset,
                                onDeleteSizePreset = onDeleteSizePreset,
                                onQuickAddVendor = onQuickAddVendor,
                                isCompactWidth = isCompactWidth
                            )
                            item(key = "parts_materials_divider", contentType = "spacer") {
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            orderMaterialsSectionItems(
                                materialUsages = draft.materialUsages,
                                includeMaterialsInReceipt = draft.includeMaterialsInReceipt,
                                catalogMaterials = catalogMaterials,
                                categories = allVendorCategories,
                                ordersForCategories = ordersForCategories,
                                screwSizes = vendorCatalog.screwSizes,
                                nutBoltSizes = vendorCatalog.nutBoltSizes,
                                onQuickAddCategory = onQuickAddVendorCategory,
                                onRenameCategory = onRenameVendorCategory,
                                onDeleteCategory = onDeleteVendorCategory,
                                onAddSizePreset = onAddSizePreset,
                                onRenameSizePreset = onRenameSizePreset,
                                onDeleteSizePreset = onDeleteSizePreset,
                                onToggleIncludeInReceipt = { include ->
                                    updateDraft(draft.copy(includeMaterialsInReceipt = include))
                                },
                                onUsagesChange = { updateDraft(draft.copy(materialUsages = it)) },
                                onDeleteWithUndo = { msg, nextUsages ->
                                    commitLineDeleteWithUndo(msg) { it.copy(materialUsages = nextUsages) }
                                }
                            )
                            item(key = "parts_bottom_spacer", contentType = "spacer") {
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }

                    OrderDetailTab.PAYMENTS -> {
                        LazyColumn(
                            state = paymentsListState,
                            contentPadding = PaddingValues(
                                start = Dimens.ScreenHorizontalPadding,
                                end = Dimens.ScreenHorizontalPadding,
                                top = 8.dp,
                                bottom = formBottomPad
                            ),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 860.dp)
                        ) {
                            advancePaymentsItems(
                                payments = draft.payments,
                                totals = totals,
                                isBusy = isBusy,
                                newlyAddedPaymentId = newlyAddedPaymentId,
                                onNewlyAddedHandled = { id -> if (newlyAddedPaymentId == id) newlyAddedPaymentId = null },
                                onSetNewlyAddedId = { id -> newlyAddedPaymentId = id },
                                onPaymentsChange = { updateDraft(draft.copy(payments = it)) },
                                onDeleteWithUndo = { msg, nextPayments ->
                                    commitLineDeleteWithUndo(msg) { it.copy(payments = nextPayments) }
                                },
                                onMarkPaid = { mode ->
                                    if (!isBusy) {
                                        val settled = createSettlementPaymentOrder(draft, mode)
                                        updateDraft(settled)
                                        val check = validateRequiredOrderFields(settled)
                                        if (check.isValid) {
                                            validationResult = OrderValidationResult()
                                            onSave(settled)
                                        } else {
                                            attemptedSave = true
                                            validationResult = check
                                            activeTab = OrderDetailTab.CUSTOMER
                                            onTabChange(OrderDetailTab.CUSTOMER)
                                            onNotifyMessage("Settlement added — fill mandatory fields & tap Save")
                                        }
                                    }
                                },
                                onPrintReceipt = { pay -> onPrintReceipt(draft, pay) }
                            )
                            item(key = "payments_lump_sum_card", contentType = "section_card") {
                                LumpSumPackageDealCard(
                                    orderId = draft.id,
                                    isLumpSumDeal = draft.isLumpSumDeal,
                                    lumpSumAmount = draft.lumpSumAmount,
                                    lumpSumReceiptMode = draft.lumpSumReceiptMode,
                                    totals = totals,
                                    onToggleLumpSum = { enabled ->
                                        updateDraft(draft.copy(isLumpSumDeal = enabled))
                                    },
                                    onLumpSumAmountChange = { amt ->
                                        updateDraft(draft.copy(lumpSumAmount = amt))
                                    },
                                    onReceiptModeChange = { mode ->
                                        updateDraft(draft.copy(lumpSumReceiptMode = mode.name))
                                    },
                                    isDark = isDark
                                )
                            }
                            item(key = "totals_breakdown_section", contentType = "totals_card") {
                                TotalsBreakdownSection(
                                    totals = totals,
                                    includeMaterialsInReceipt = draft.includeMaterialsInReceipt,
                                    isLumpSumDeal = draft.isLumpSumDeal,
                                    lumpSumReceiptMode = draft.lumpSumReceiptMode,
                                    isDark = isDark
                                )
                            }
                            item(key = "payments_bottom_spacer", contentType = "spacer") {
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }

        // Inline 4-second Undo toast bar for removed Work/Extra/Part/Payment rows
        AnimatedVisibility(
            visible = lineUndoState != null,
            enter = expandVertically(tween(180)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(160))
        ) {
            val undoEntry = lineUndoState ?: return@AnimatedVisibility
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WorkshopBlack)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = undoEntry.second,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        updateDraft(undoEntry.first)
                        lineUndoState = null
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.heightIn(min = 32.dp)
                ) {
                    Text("Undo", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = WorkshopYellow)
                }
            }
        }

        // Sticky Live Totals + Distinctly Separated Bottom Primary Actions ("Save" & "Print")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(StickyHeaderBrush)
                .let { if (isImeOpen) it else it.navigationBarsPadding() }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(StaticWorkshopAccentBrush)
            )
                if (compactImeChrome) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(TotalYellowBrush, RoundedCornerShape(7.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (totals.balanceDue > 0.004) {
                                    "Total ${formatInr(totals.totalAmount)} • Due ${formatInr(totals.balanceDue)}"
                                } else {
                                    "Total ${formatInr(totals.totalAmount)} • Paid"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = WorkshopBlack
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .background(
                                    brush = if (!isBusy) SaveActiveBrush else SaveBusyBrush,
                                    shape = FormButtonShape8
                                )
                                .clickable(enabled = !isBusy) { triggerSave(closeAfterSave = false) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("save_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Save,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isBusy) "Saving…" else "Save",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, WorkshopYellow.copy(alpha = 0.7f).compositeOver(HeaderSlateBottom)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .testTag("ime_done_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Done typing",
                                tint = WorkshopYellow,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Done",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = WorkshopYellow
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    TotalYellowBrush,
                                    RoundedCornerShape(7.dp)
                                )
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)) {
                                Text(
                                    text = if (draft.isLumpSumDeal) "PACKAGE TOTAL" else "TOTAL AMOUNT",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WorkshopBlack
                                )
                                Text(
                                    text = formatInr(totals.totalAmount),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WorkshopBlack
                                )
                                if (totals.materialsCost > 0.004 && !draft.includeMaterialsInReceipt) {
                                    Text(
                                        text = "+${formatInr(totals.materialsCost)} mat internal",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = WorkshopBlack.copy(alpha = 0.78f).compositeOver(WorkshopYellow)
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "BALANCE DUE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFC4CAD8)
                            )
                            Text(
                                text = formatInr(totals.balanceDue),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        PaymentStatusBadge(status = totals.paymentStatus)
                    }

                    HorizontalDivider(color = Color(0xFF2E3446))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .background(
                                    brush = if (!isBusy) SaveActiveBrush else SaveBusyBrush,
                                    shape = FormButtonShape9
                                )
                                .clickable(enabled = !isBusy) { triggerSave(closeAfterSave = false) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("save_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Save,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (isBusy) "Saving…" else "Save",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        Button(
                            onClick = { onPrintReceipt(draft, null) },
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WorkshopYellow,
                                contentColor = WorkshopBlack
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .testTag("print_a4_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Print,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Print Receipt", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
    }

    if (showDeleteOrderDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteOrderDialog = false },
            title = { Text("Delete ${draft.orderNo.ifBlank { "Order" }}?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This removes the repair order from your active list. You will have 4 seconds to Undo after deleting.",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteOrderDialog = false
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDelete(draft.id)
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = WorkshopRed, contentColor = Color.White)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteOrderDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showUnsavedDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            title = { Text("Unsaved Changes", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Save your changes to ${draft.orderNo.ifBlank { "this order" }} before going back?",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUnsavedDialog = false
                        triggerSave(closeAfterSave = true)
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = WorkshopRed, contentColor = Color.White)
                ) {
                    Text("Save Changes", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            showUnsavedDialog = false
                            onBack()
                        }
                    ) {
                        Text("Discard", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = { showUnsavedDialog = false }) {
                        Text("Keep Editing")
                    }
                }
            }
        )
    }
}
