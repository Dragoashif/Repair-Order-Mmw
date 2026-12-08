package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.calculator.formatInr
import com.example.domain.calculator.formatQty
import com.example.domain.calculator.sanitizeIndianPhoneInput
import com.example.model.VendorCatalogState
import com.example.model.VendorProfile
import com.example.model.VendorSummary
import com.example.ui.components.OrdersLoadingSkeleton
import com.example.ui.components.PulsingLiveDot
import com.example.ui.components.StaticWorkshopAccentBrush
import com.example.ui.components.StreamlinedSearchBar
import com.example.ui.components.WorkshopEmptyStateView
import com.example.ui.components.WorkshopTextField
import com.example.ui.components.animatedDarkHeaderGlow
import com.example.ui.components.launchDialCustomer
import com.example.ui.theme.HeaderSlateBottom
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightBackgroundBottom
import com.example.ui.theme.WorkshopOrangeAccent
import com.example.ui.theme.WorkshopPitchBlack
import com.example.ui.theme.WorkshopRed
import com.example.ui.theme.WorkshopYellow
import com.example.viewmodel.OrdersUiState
import java.util.Locale

private val VendorPrimaryActionBrush = Brush.horizontalGradient(
    listOf(WorkshopRed, WorkshopOrangeAccent)
)
private val VendorCardShape = RoundedCornerShape(14.dp)
private val VendorSubItemShape = RoundedCornerShape(10.dp)
private val VendorActionShape = RoundedCornerShape(9.dp)
private val VendorPillShape = RoundedCornerShape(8.dp)

@Composable
fun VendorsScreen(
    ordersState: OrdersUiState,
    vendorCatalog: VendorCatalogState,
    vendorSummaries: List<VendorSummary>,
    onSaveVendor: (VendorProfile) -> Unit,
    onDeleteVendor: (String) -> Unit,
    onOpenOrderById: (String) -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    var searchQuery by remember { mutableStateOf("") }
    var showAddVendorDialog by remember { mutableStateOf(false) }
    var pendingDeleteVendor by remember { mutableStateOf<VendorSummary?>(null) }
    val expandedVendors = remember { mutableStateMapOf<String, Boolean>() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        when (val state = ordersState) {
            is OrdersUiState.Loading -> {
                OrdersLoadingSkeleton(modifier = Modifier.padding(10.dp))
            }
            is OrdersUiState.Error -> {
                Text(
                    text = state.message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(24.dp)
                )
            }
            is OrdersUiState.Success -> {
                val summaries = vendorSummaries
                val filteredSummaries = remember(summaries, searchQuery) {
                    val q = searchQuery.trim().lowercase(Locale.ROOT)
                    if (q.isEmpty()) {
                        summaries
                    } else {
                        summaries.filter { v ->
                            v.vendorName.lowercase(Locale.ROOT).contains(q) ||
                                v.purchases.any {
                                    it.partName.lowercase(Locale.ROOT).contains(q) ||
                                        it.vehicleRegNo.lowercase(Locale.ROOT).contains(q) ||
                                        it.carModel.lowercase(Locale.ROOT).contains(q) ||
                                        it.orderNo.lowercase(Locale.ROOT).contains(q)
                                }
                        }
                    }
                }

                val totalSpend = remember(summaries) { summaries.sumOf { it.totalAmount } }
                val totalCars = remember(summaries) {
                    summaries.flatMap { s -> s.purchases.map { it.vehicleRegNo.ifBlank { it.orderId } } }.toSet().size
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1360.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VendorSpendOverviewCard(
                        totalSpend = totalSpend,
                        vendorCount = summaries.size,
                        carCount = totalCars
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StreamlinedSearchBar(
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            placeholder = "Search vendor, part, or car reg. no…",
                            testTag = "search_vendors_input",
                            modifier = Modifier.weight(1f)
                        )

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(40.dp)
                                .clip(VendorActionShape)
                                .background(VendorPrimaryActionBrush)
                                .clickable { showAddVendorDialog = true }
                                .padding(horizontal = 12.dp)
                                .testTag("add_vendor_profile_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Storefront, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Add Vendor", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }

                    if (filteredSummaries.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            WorkshopEmptyStateView(
                                title = if (searchQuery.isNotBlank()) "No matching vendors found" else "No vendors added yet",
                                subtitle = "Tap Add Vendor above or enter a shop name on any part inside an order.",
                                action = if (searchQuery.isNotBlank()) {
                                    {
                                        OutlinedButton(
                                            onClick = { searchQuery = "" },
                                            shape = RoundedCornerShape(9.dp)
                                        ) {
                                            Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Clear Search", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else {
                                    null
                                }
                            )
                        }
                    } else {
                        val density = LocalDensity.current
                        val configScreenWidthDp = LocalConfiguration.current.screenWidthDp
                        var listWidthPx by remember { mutableIntStateOf(0) }
                        val listWidthDp = if (listWidthPx > 0) with(density) { listWidthPx.toDp() } else configScreenWidthDp.dp
                        val columns = if (listWidthDp >= 720.dp) 2 else 1
                        val gridState = rememberLazyGridState()
                        val listState = rememberLazyListState()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .onSizeChanged { listWidthPx = it.width }
                        ) {
                            if (columns > 1) {
                                LazyVerticalGrid(
                                    state = gridState,
                                    columns = GridCells.Fixed(columns),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    gridItems(
                                        items = filteredSummaries,
                                        key = { it.vendorName },
                                        contentType = { "vendor_card" }
                                    ) { vendor ->
                                        val isExpanded = expandedVendors[vendor.vendorName]
                                            ?: (filteredSummaries.size <= 3 && vendor.purchases.size <= 6)
                                        VendorTrackingCard(
                                            vendor = vendor,
                                            isExpanded = isExpanded,
                                            onToggleExpand = {
                                                expandedVendors[vendor.vendorName] = !isExpanded
                                            },
                                            onRequestDelete = { pendingDeleteVendor = vendor },
                                            onOpenOrderById = onOpenOrderById,
                                            onNotifyMessage = onNotifyMessage
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 24.dp)
                                ) {
                                    items(
                                        items = filteredSummaries,
                                        key = { it.vendorName },
                                        contentType = { "vendor_card" }
                                    ) { vendor ->
                                        val isExpanded = expandedVendors[vendor.vendorName]
                                            ?: (filteredSummaries.size <= 3 && vendor.purchases.size <= 6)
                                        VendorTrackingCard(
                                            vendor = vendor,
                                            isExpanded = isExpanded,
                                            onToggleExpand = {
                                                expandedVendors[vendor.vendorName] = !isExpanded
                                            },
                                            onRequestDelete = { pendingDeleteVendor = vendor },
                                            onOpenOrderById = onOpenOrderById,
                                            onNotifyMessage = onNotifyMessage
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (showAddVendorDialog) {
                    AddVendorDialog(
                        onDismiss = { showAddVendorDialog = false },
                        onConfirm = { profile ->
                            onSaveVendor(profile)
                            showAddVendorDialog = false
                        }
                    )
                }

                pendingDeleteVendor?.let { vendorToDelete ->
                    AlertDialog(
                        onDismissRequest = { pendingDeleteVendor = null },
                        title = { Text("Delete ${vendorToDelete.vendorName}?", fontWeight = FontWeight.Bold) },
                        text = {
                            Text(
                                "Remove this vendor from your Suppliers list? Existing parts recorded on repair orders will remain intact.",
                                fontSize = 14.sp
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDeleteVendor(vendorToDelete.vendorName)
                                    pendingDeleteVendor = null
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WorkshopRed,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Delete", fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingDeleteVendor = null }) {
                                Text("Cancel")
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun VendorSpendOverviewCard(
    totalSpend: Double,
    vendorCount: Int,
    carCount: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(VendorCardShape)
            .animatedDarkHeaderGlow()
            .border(1.dp, Color(0xFF33394A), VendorCardShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PulsingLiveDot(color = WorkshopYellow)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "VENDOR SPEND TRACKER",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFC4CAD8),
                        letterSpacing = 0.8.sp
                    )
                }
                Text(
                    text = formatInr(totalSpend),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = WorkshopYellow
                )
            }
            Box(
                modifier = Modifier
                    .background(Color(0xFF262B38), VendorPillShape)
                    .border(1.dp, Color(0xFF383F52), VendorPillShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "$vendorCount Vendors",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(Color(0xFF212531), VendorPillShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "$vendorCount Tracked Shops",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF90CAF9)
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(Color(0xFF212531), VendorPillShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "$carCount Cars Supplied",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF81C784)
                )
            }
        }
    }
}

@Composable
private fun VendorTrackingCard(
    vendor: VendorSummary,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onRequestDelete: () -> Unit,
    onOpenOrderById: (String) -> Unit,
    onNotifyMessage: (String) -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(VendorCardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, VendorCardShape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(StaticWorkshopAccentBrush)
        )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = vendor.vendorName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${vendor.partCount} part line(s) • Qty: ${formatQty(vendor.totalQty)} • ${vendor.carCount} car(s)",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (vendor.phone.isNotBlank()) {
                    IconButton(
                        onClick = { launchDialCustomer(context, vendor.phone, onNotifyMessage) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = "Call ${vendor.vendorName}",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("delete_vendor_${vendor.vendorName}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete ${vendor.vendorName}",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatInr(vendor.totalAmount),
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse parts" else "Show parts",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (vendor.purchases.isEmpty()) {
                        Text(
                            text = "No parts logged from this vendor yet.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val subBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        val subBorder = MaterialTheme.colorScheme.outlineVariant
                        vendor.purchases.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(VendorSubItemShape)
                                    .background(subBg, VendorSubItemShape)
                                    .border(1.dp, subBorder, VendorSubItemShape)
                                    .clickable { onOpenOrderById(item.orderId) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_vector_car),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .width(26.dp)
                                        .height(15.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.partName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${item.vehicleRegNo}${if (item.carModel.isNotBlank()) " • ${item.carModel}" else ""} (${item.orderNo})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Qty ${formatQty(item.qty)} × ${formatInr(item.rate)} • ${item.status} • ${item.date}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = formatInr(item.amount),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
}

@Composable
private fun AddVendorDialog(
    onDismiss: () -> Unit,
    onConfirm: (VendorProfile) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Vendor", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WorkshopTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Vendor / Shop Name",
                    placeholder = "e.g. Gupta Auto Spares",
                    capitalization = KeyboardCapitalization.Words,
                    isRequired = true,
                    showClearButton = true,
                    testTag = "input_new_vendor_name"
                )
                WorkshopTextField(
                    value = phone,
                    onValueChange = { phone = sanitizeIndianPhoneInput(it) },
                    label = "Vendor Phone (Optional)",
                    placeholder = "10-digit mobile no.",
                    keyboardType = KeyboardType.Phone,
                    showClearButton = true
                )
                WorkshopTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notes (Optional)",
                    capitalization = KeyboardCapitalization.Sentences,
                    showClearButton = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isNotEmpty()) {
                        onConfirm(
                            VendorProfile(
                                name = name.trim(),
                                category = "",
                                phone = phone.trim(),
                                notes = notes.trim()
                            )
                        )
                    }
                },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = WorkshopRed, contentColor = Color.White)
            ) {
                Text("Save Vendor", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
