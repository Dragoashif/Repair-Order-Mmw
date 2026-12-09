package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.LumpSumReceiptMode
import com.example.model.PaymentLine
import com.example.model.PaymentStatus
import com.example.model.RepairOrder
import com.example.domain.calculator.WorkshopInfo
import com.example.domain.calculator.calculateOrderTotals
import com.example.domain.calculator.convertAmountToIndianWords
import com.example.domain.calculator.formatInr
import com.example.domain.calculator.formatQty
import com.example.domain.calculator.todayDateString
import com.example.print.A4PrintHelper
import com.example.ui.components.EmptyBoxArt
import com.example.ui.components.OrdersLoadingSkeleton
import com.example.ui.components.launchWhatsAppCustomer
import com.example.ui.theme.Dimens
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightBackgroundBottom
import com.example.ui.theme.WorkshopBlack
import com.example.ui.theme.WorkshopOrangeAccent
import com.example.ui.theme.WorkshopPitchBlack
import com.example.ui.theme.WorkshopRed
import com.example.ui.theme.WorkshopYellow
import com.example.viewmodel.OrdersUiState

private val DarkPreviewPageBrush = Brush.verticalGradient(listOf(WorkshopPitchBlack, Color(0xFF141822)))
private val LightPreviewPageBrush = Brush.verticalGradient(listOf(LightBackground, LightBackgroundBottom))
private val PrintPreviewActionBrush = Brush.horizontalGradient(listOf(WorkshopRed, WorkshopOrangeAccent))
private val ReceiptDividerAccentBrush = Brush.horizontalGradient(listOf(WorkshopRed, WorkshopOrangeAccent, WorkshopYellow))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderPrintPreviewScreen(
    ordersState: OrdersUiState,
    selectedOrderId: String?,
    onSelectOrderId: (String) -> Unit,
    onEditOrder: (RepairOrder) -> Unit,
    onNewOrder: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    selectedOrderOverride: RepairOrder? = null,
    initialPaymentId: String? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pageBrush = if (isDark) DarkPreviewPageBrush else LightPreviewPageBrush
    val workshopLogoBitmap = remember(context) {
        runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_workshop_logo)
                ?.asImageBitmap()
                ?.apply { prepareToDraw() }
        }.getOrNull()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(pageBrush),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedContent(
            targetState = ordersState,
            contentKey = { it::class },
            transitionSpec = {
                fadeIn(tween(180)) togetherWith fadeOut(tween(120))
            },
            label = "printPreviewStateTransition",
            modifier = Modifier.fillMaxSize()
        ) { state ->
            when (state) {
                is OrdersUiState.Loading -> {
                    OrdersLoadingSkeleton(modifier = Modifier.padding(14.dp))
                }
                is OrdersUiState.Error -> {
                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(24.dp)
                    )
                }
                is OrdersUiState.Success -> {
                    val orders = state.orders
                if (orders.isEmpty() && selectedOrderOverride == null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                    ) {
                        EmptyBoxArt()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No receipts to print yet",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Create a repair order first, then preview and print its Payment Receipt as an A4 PDF.",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onNewOrder,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WorkshopRed,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Order", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    val selectedOrder = remember(orders, selectedOrderId, selectedOrderOverride) {
                        when {
                            selectedOrderOverride != null &&
                                (selectedOrderId == null || selectedOrderOverride.id == selectedOrderId) -> selectedOrderOverride
                            else -> orders.firstOrNull { it.id == selectedOrderId }
                                ?: selectedOrderOverride
                                ?: orders.first()
                        }
                    }
                    val selectorOrders = remember(orders, selectedOrderOverride) {
                        if (selectedOrderOverride != null && orders.none { it.id == selectedOrderOverride.id }) {
                            listOf(selectedOrderOverride) + orders
                        } else {
                            orders
                        }
                    }
                    var dropdownExpanded by remember { mutableStateOf(false) }
                    var selectedPaymentId by remember(initialPaymentId, selectedOrder.id) { mutableStateOf(initialPaymentId) }
                    val validPayments = remember(selectedOrder) {
                        selectedOrder.payments.filter { it.amount > 0.0 || it.reference.isNotBlank() }
                    }
                    val chosenPayment = remember(validPayments, selectedPaymentId) {
                        if (selectedPaymentId == null) null
                        else validPayments.firstOrNull { it.id == selectedPaymentId }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 920.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top Print Screen Control Bar
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (onBack != null) {
                                        IconButton(
                                            onClick = onBack,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("print_back_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Back to Orders"
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Payment Receipt & Print",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "A4 PDF Payment Receipt • Ready to print",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                ExposedDropdownMenuBox(
                                    expanded = dropdownExpanded,
                                    onExpandedChange = { dropdownExpanded = !dropdownExpanded },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val selectedLabel = buildString {
                                        append(selectedOrder.orderNo.ifBlank { "Order" })
                                        if (selectedOrder.vehicleRegNo.isNotBlank()) {
                                            append(" • ${selectedOrder.vehicleRegNo}")
                                        }
                                        if (selectedOrder.customerName.isNotBlank()) {
                                            append(" • ${selectedOrder.customerName}")
                                        }
                                    }
                                    OutlinedTextField(
                                        value = selectedLabel,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Select Order", fontSize = 13.sp) },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                                        shape = RoundedCornerShape(10.dp),
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier
                                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                            .fillMaxWidth()
                                            .testTag("print_order_selector")
                                    )
                                    if (dropdownExpanded) {
                                        ExposedDropdownMenu(
                                            expanded = true,
                                            onDismissRequest = { dropdownExpanded = false }
                                        ) {
                                            selectorOrders.forEach { ord ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Column {
                                                            Text(
                                                                text = "${ord.orderNo.ifBlank { "Order" }} • ${ord.vehicleRegNo.ifBlank { "No Reg. No." }}",
                                                                fontSize = 14.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            Text(
                                                                text = "${ord.customerName.ifBlank { "Customer" }} • ${ord.workStatus}",
                                                                fontSize = 12.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    },
                                                    onClick = {
                                                        onSelectOrderId(ord.id)
                                                        selectedPaymentId = null
                                                        dropdownExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Receipt payment scope selector
                                if (validPayments.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = chosenPayment == null,
                                            onClick = { selectedPaymentId = null },
                                            label = { Text("Combined (${validPayments.size})", fontSize = 12.sp) },
                                            modifier = Modifier.heightIn(min = 40.dp)
                                        )
                                        validPayments.forEachIndexed { idx, p ->
                                            FilterChip(
                                                selected = chosenPayment?.id == p.id,
                                                onClick = { selectedPaymentId = p.id },
                                                label = {
                                                    Text("#${idx + 1} ${p.mode} • ${formatInr(p.amount)}", fontSize = 12.sp)
                                                },
                                                modifier = Modifier.heightIn(min = 40.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val printInteraction = remember { MutableInteractionSource() }
                                    val printPressed by printInteraction.collectIsPressedAsState()
                                    val printScale by animateFloatAsState(
                                        targetValue = if (printPressed) 0.96f else 1f,
                                        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
                                        label = "printPreviewBtnScale"
                                    )

                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1.3f)
                                            .heightIn(min = 48.dp)
                                            .graphicsLayer {
                                                scaleX = printScale
                                                scaleY = printScale
                                            }
                                            .background(PrintPreviewActionBrush, RoundedCornerShape(10.dp))
                                            .clickable(interactionSource = printInteraction, indication = null) {
                                                A4PrintHelper.printPaymentReceipt(
                                                    context = context,
                                                    order = selectedOrder,
                                                    selectedPayment = chosenPayment,
                                                    onError = onNotifyMessage
                                                )
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .testTag("print_screen_print_button")
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Print,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Print Receipt",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (selectedOrder.phone.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                val msg = buildReceiptWhatsAppMessage(selectedOrder, chosenPayment)
                                                launchWhatsAppCustomer(
                                                    context = context,
                                                    phone = selectedOrder.phone,
                                                    message = msg,
                                                    onError = onNotifyMessage
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                                contentDescription = "Share WhatsApp",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { onEditOrder(selectedOrder) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit order",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Edit",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // A4 Payment Receipt Visual Preview Sheet
                        PaymentReceiptPreviewSheet(
                            order = selectedOrder,
                            selectedPayment = chosenPayment,
                            workshopLogoBitmap = workshopLogoBitmap
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun PreviewSubSection(title: String, content: @Composable () -> Unit) {
    Surface(
        color = Color(0xFFFAFAFC),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Color(0xFFE0E4EC)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(title, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4A505E))
            content()
        }
    }
}

@Composable
private fun PreviewKV(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = Color(0xFF374151),
            modifier = Modifier.weight(0.9f)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF13151B),
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.1f)
        )
    }
}

private fun buildReceiptWhatsAppMessage(order: RepairOrder, selectedPayment: PaymentLine?): String {
    val totals = calculateOrderTotals(order)
    val amt = selectedPayment?.amount ?: totals.totalReceived
    val mode = selectedPayment?.mode?.ifBlank { "Cash" } ?: "Payment"
    val lumpSumMode = LumpSumReceiptMode.fromValue(order.lumpSumReceiptMode)
    val activeWork = order.workLines.filter {
        it.description.isNotBlank() || it.type.isNotBlank() || it.amount > 0.0
    }
    val activeExtra = order.additionalWorkLines.filter {
        it.description.isNotBlank() || it.dateAdded.isNotBlank() || it.amount > 0.0
    }
    val activeBilledParts = order.parts.filter {
        !it.isCustomerSupplied && (it.partName.isNotBlank() || it.rate > 0.0)
    }

    return buildString {
        append("*PAYMENT RECEIPT — ${WorkshopInfo.NAME}*\n")
        append("Receipt No: RCP-${order.orderNo}\n")
        append("Customer: ${order.customerName.ifBlank { "Customer" }}\n")
        if (order.vehicleRegNo.isNotBlank()) append("Vehicle: ${order.vehicleRegNo}\n")
        append("Received: *${formatInr(amt)}* ($mode)\n")
        append("Amount in Words: ${convertAmountToIndianWords(amt)}\n")
        if (order.isLumpSumDeal) {
            val hasItems = activeWork.isNotEmpty() || activeExtra.isNotEmpty() || activeBilledParts.isNotEmpty()
            if (lumpSumMode == LumpSumReceiptMode.COMBINED_PACKAGE) {
                if (hasItems) {
                    append("*Work & Parts:*\n")
                    activeWork.forEach { append("• ${it.description.ifBlank { it.type.ifBlank { "Repair Job" } }}\n") }
                    activeExtra.forEach { append("• ${it.description.ifBlank { "Additional Work" }}\n") }
                    activeBilledParts.forEach { append("• ${it.partName.ifBlank { "Part" }} (${formatQty(it.qty)}x)\n") }
                }
                append("Package Total: ${formatInr(totals.baseRepairCost)}\n")
            } else {
                if (hasItems) {
                    append("*Work & Parts:*\n")
                    activeWork.forEach { append("• ${it.description.ifBlank { it.type.ifBlank { "Repair Job" } }}: ${formatInr(it.amount)}\n") }
                    activeExtra.forEach { append("• ${it.description.ifBlank { "Additional Work" }}: ${formatInr(it.amount)}\n") }
                    activeBilledParts.forEach { append("• ${it.partName.ifBlank { "Part" }} (${formatQty(it.qty)}x): ${formatInr(it.lineAmount)}\n") }
                }
                val adjLabel = if (totals.packageAdjustment < -0.004) "Package Discount" else "Package Adjustment"
                val adjPrefix = if (totals.packageAdjustment > 0.004) "+" else ""
                append("Itemized: ${formatInr(totals.itemizedSubtotal)} | $adjLabel: $adjPrefix${formatInr(totals.packageAdjustment)}\n")
                append("Package Total: ${formatInr(totals.baseRepairCost)}\n")
            }
        }
        append("Total Bill: ${formatInr(totals.totalAmount)} | Balance Due: *${formatInr(totals.balanceDue)}*\n")
        append("Thank you! (${WorkshopInfo.MOBILE})")
    }
}

@Composable
private fun PaymentReceiptPreviewSheet(
    order: RepairOrder,
    selectedPayment: PaymentLine?,
    workshopLogoBitmap: ImageBitmap?
) {
    val totals = remember(order) { calculateOrderTotals(order) }
    val lumpSumMode = remember(order.lumpSumReceiptMode) {
        LumpSumReceiptMode.fromValue(order.lumpSumReceiptMode)
    }
    val activeWork = remember(order) {
        order.workLines.filter { it.description.isNotBlank() || it.type.isNotBlank() || it.amount > 0.0 }
    }
    val activeExtra = remember(order) {
        order.additionalWorkLines.filter { it.description.isNotBlank() || it.dateAdded.isNotBlank() || it.amount > 0.0 }
    }
    val activeBilledParts = remember(order) {
        order.parts.filter { !it.isCustomerSupplied && (it.partName.isNotBlank() || it.rate > 0.0) }
    }
    val filledPayments = remember(order) {
        order.payments.filter { it.amount > 0.0 || it.reference.isNotBlank() }
    }
    val includedMaterials = remember(order) {
        if (!order.includeMaterialsInReceipt) {
            emptyList()
        } else {
            order.materialUsages.filter {
                it.materialName.isNotBlank() || it.qty > 0.0 || it.effectiveAmount > 0.0
            }
        }
    }
    val rowsToPrint = remember(filledPayments, selectedPayment) {
        if (selectedPayment != null) listOf(selectedPayment) else filledPayments
    }
    val receiptAmount = selectedPayment?.amount ?: totals.totalReceived
    val receiptDate = selectedPayment?.date?.ifBlank { null }
        ?: filledPayments.lastOrNull()?.date?.ifBlank { null }
        ?: order.date.ifBlank { todayDateString() }
    val statusBadge = when (totals.paymentStatus) {
        PaymentStatus.PAID -> "PAID IN FULL"
        PaymentStatus.PART_PAID -> "PART PAID"
        PaymentStatus.UNPAID -> "UNPAID"
    }

    Surface(
        color = Color.White,
        contentColor = Color(0xFF13151B),
        shape = Dimens.CardShape,
        border = BorderStroke(1.dp, Color(0xFFD5D9E2)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text("GSTIN", fontSize = 10.sp, color = Color(0xFF5F6368))
                    Text(WorkshopInfo.GSTIN, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF13151B))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Receipt No: RCP-${order.orderNo}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF13151B))
                    Text("Date: $receiptDate", fontSize = 10.sp, color = Color(0xFF4A505E))
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (workshopLogoBitmap != null) {
                    Image(
                        bitmap = workshopLogoBitmap,
                        contentDescription = WorkshopInfo.NAME,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .widthIn(min = 96.dp, max = 136.dp)
                            .height(42.dp)
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_workshop_logo),
                        contentDescription = WorkshopInfo.NAME,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .widthIn(min = 96.dp, max = 136.dp)
                            .height(42.dp)
                    )
                }
                Text(
                    text = WorkshopInfo.NAME.uppercase(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF13151B)
                )
                Text(
                    text = WorkshopInfo.ADDRESS,
                    fontSize = 10.sp,
                    color = Color(0xFF5F6368),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Mobile: ${WorkshopInfo.MOBILE} • ${WorkshopInfo.EMAIL}",
                    fontSize = 10.sp,
                    color = Color(0xFF5F6368),
                    textAlign = TextAlign.Center
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "PAYMENT RECEIPT",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF13151B)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(2.5.dp)
                        .background(ReceiptDividerAccentBrush)
                )
                Surface(
                    color = Color(0xFFF3F4F6),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFD0D5DD))
                ) {
                    Text(
                        text = statusBadge,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF13151B),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Surface(
                color = Color(0xFFFAFAFC),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Color(0xFFE0E4EC)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PreviewKV(
                        "Received From",
                        listOf(order.customerName, order.phone).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Not provided" }
                    )
                    if (order.address.isNotBlank()) PreviewKV("Address", order.address)
                    PreviewKV(
                        "Vehicle",
                        listOf(order.vehicleRegNo, order.carModel).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Not provided" }
                    )
                    if (order.chassisNo.isNotBlank() || order.engineNo.isNotBlank()) {
                        PreviewKV(
                            "Chassis / Engine",
                            listOf(order.chassisNo, order.engineNo).filter { it.isNotBlank() }.joinToString(" / ")
                        )
                    }
                    PreviewKV(
                        "Order Ref.",
                        listOf(order.orderNo.ifBlank { "Pending" }, order.workStatus.ifBlank { "Pending" }).joinToString(" • ")
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF13151B), RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("PAYMENT PARTICULARS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("AMOUNT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                if (rowsToPrint.isEmpty()) {
                    Text(
                        text = "No payments recorded on this order yet.",
                        fontSize = 11.sp,
                        color = Color(0xFF6B7280),
                        modifier = Modifier.padding(8.dp)
                    )
                } else {
                    rowsToPrint.forEachIndexed { idx, pay ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (idx % 2 == 1) Color(0xFFF7F8FA) else Color.White)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${idx + 1}. ${pay.date.ifBlank { receiptDate }} • ${pay.mode}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF13151B)
                                )
                                if (pay.reference.isNotBlank() || pay.receivedBy.isNotBlank()) {
                                    Text(
                                        text = listOf(pay.reference, pay.receivedBy.takeIf { it.isNotBlank() }?.let { "By $it" })
                                            .filterNotNull()
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • "),
                                        fontSize = 10.sp,
                                        color = Color(0xFF5F6368)
                                    )
                                }
                            }
                            Text(
                                text = formatInr(pay.amount),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF13151B)
                            )
                        }
                        HorizontalDivider(color = Color(0xFFE5E7EB))
                    }
                }
            }

            if (order.isLumpSumDeal) {
                val isCombined = lumpSumMode == LumpSumReceiptMode.COMBINED_PACKAGE
                val hasScopeItems = activeWork.isNotEmpty() || activeExtra.isNotEmpty() || activeBilledParts.isNotEmpty()
                PreviewSubSection(
                    title = if (isCombined) {
                        "PACKAGE WORK & PARTS"
                    } else {
                        "WORK & PARTS BREAKDOWN"
                    }
                ) {
                    if (!hasScopeItems) {
                        Text(
                            text = "Workshop repair & service package",
                            fontSize = 11.sp,
                            color = Color(0xFF4A505E)
                        )
                    } else {
                        var lineNum = 1
                        activeWork.forEach { line ->
                            val title = line.description.ifBlank { line.type.ifBlank { "Repair Job" } }
                            val tag = if (line.type.isNotBlank() && line.description.isNotBlank()) " (${line.type})" else ""
                            PreviewKV(
                                label = "${lineNum++}. $title$tag",
                                value = if (isCombined) "Included" else formatInr(line.amount)
                            )
                        }
                        activeExtra.forEach { extra ->
                            val title = extra.description.ifBlank { "Additional Work" }
                            PreviewKV(
                                label = "${lineNum++}. $title (Additional)",
                                value = if (isCombined) "Included" else formatInr(extra.amount)
                            )
                        }
                        activeBilledParts.forEach { part ->
                            val title = part.partName.ifBlank { "Part" }
                            PreviewKV(
                                label = "${lineNum++}. $title (${formatQty(part.qty)}x)",
                                value = if (isCombined) "Included" else formatInr(part.lineAmount)
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFFE0E4EC), modifier = Modifier.padding(vertical = 3.dp))
                    if (!isCombined) {
                        PreviewKV("Itemized Total", formatInr(totals.itemizedSubtotal))
                        val adjLabel = if (totals.packageAdjustment < -0.004) {
                            "Package Discount"
                        } else {
                            "Package Adjustment"
                        }
                        val adjText = if (totals.packageAdjustment > 0.004) {
                            "+${formatInr(totals.packageAdjustment)}"
                        } else {
                            formatInr(totals.packageAdjustment)
                        }
                        PreviewKV(adjLabel, adjText)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Package Total",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF13151B),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatInr(totals.baseRepairCost),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF13151B)
                        )
                    }
                }
            }

            if (includedMaterials.isNotEmpty()) {
                PreviewSubSection(title = "WORKSHOP MATERIALS (${includedMaterials.size})") {
                    includedMaterials.forEachIndexed { idx, mat ->
                        val sizePart = if (mat.sizeVariant.isNotBlank()) " (${mat.sizeVariant})" else ""
                        PreviewKV(
                            "${idx + 1}. ${mat.materialName.ifBlank { "Material" }}$sizePart • ${formatQty(mat.qty)}x",
                            formatInr(mat.effectiveAmount)
                        )
                    }
                }
            }

            // Yellow Highlight Box matching template
            Surface(
                color = WorkshopYellow,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("AMOUNT RECEIVED", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WorkshopBlack)
                        Text(
                            text = formatInr(receiptAmount),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = WorkshopBlack
                        )
                    }
                    Text(
                        text = convertAmountToIndianWords(receiptAmount),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WorkshopBlack
                    )
                    if (order.isLumpSumDeal) {
                        val matSuffix = if (order.includeMaterialsInReceipt && totals.materialsCost > 0.004) {
                            " • Materials: ${formatInr(totals.materialsCost)}"
                        } else ""
                        Text(
                            text = "Package Total: ${formatInr(totals.baseRepairCost)}$matSuffix",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = WorkshopBlack
                        )
                    } else if (order.includeMaterialsInReceipt && totals.materialsCost > 0.004) {
                        Text(
                            text = "Base Bill: ${formatInr(totals.baseRepairCost)} • Materials: ${formatInr(totals.materialsCost)}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = WorkshopBlack
                        )
                    }
                    Text(
                        text = "Order Total: ${formatInr(totals.totalAmount)} • Total Paid: ${formatInr(totals.totalReceived)} • Balance Due: ${formatInr(totals.balanceDue)}",
                        fontSize = 10.sp,
                        color = WorkshopBlack
                    )
                }
            }

            Text(
                text = "Prints on A4 with Repair Order declaration, customer & authorised signatures.",
                fontSize = 10.sp,
                color = Color(0xFF6B7280),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
