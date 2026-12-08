package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.OrderListFilter
import com.example.model.OrdersFeedUiState
import com.example.ui.components.OrdersLoadingSkeleton
import com.example.ui.components.RepairOrderSummaryCard
import com.example.ui.components.StreamlinedSearchBar
import com.example.ui.components.WorkshopEmptyStateView
import com.example.ui.components.WorkshopLiveTrackerCard
import com.example.ui.theme.HeaderSlateBottom
import com.example.ui.theme.HeaderSlateTop
import com.example.ui.theme.StatusAmberTextLight
import com.example.ui.theme.WorkshopBlack
import com.example.ui.theme.WorkshopOrangeAccent
import com.example.ui.theme.WorkshopRed
import com.example.ui.theme.WorkshopYellow
import com.example.viewmodel.OrderDetailTab

private val PrintTopBrush = Brush.horizontalGradient(listOf(HeaderSlateTop, HeaderSlateBottom))
private val NewOrderButtonBrush = Brush.horizontalGradient(listOf(WorkshopRed, WorkshopOrangeAccent))

private val Shape10 = RoundedCornerShape(10.dp)
private val Shape9 = RoundedCornerShape(9.dp)
private val Shape8 = RoundedCornerShape(8.dp)

/**
 * Main repair orders list screen.
 *
 * Scroll performance verification:
 *   1. Install the release build (`./gradlew :app:installRelease` or sideload `app-release.apk`).
 *   2. Scroll the orders list up and down across multiple flings.
 *   3. Confirm low/zero jank in frame timings via:
 *      `adb shell dumpsys gfxinfo com.aistudio.repairorders.mmwpnr framestats`
 */
@Composable
fun OrdersListScreen(
    feedState: OrdersFeedUiState,
    searchQuery: String,
    selectedStatusFilter: String,
    onSelectStatusFilter: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onNewOrder: () -> Unit,
    onOpenOrder: (String, OrderDetailTab) -> Unit,
    onDuplicateOrder: (String) -> Unit = {},
    onQuickStatusChange: (String, String) -> Unit = { _, _ -> },
    onTogglePin: (String) -> Unit = {},
    onMarkOrderPaid: (String, String) -> Unit = { _, _ -> },
    onOpenReceiptScreen: (String) -> Unit = {},
    onOpenFirstReceipt: () -> Unit = {},
    onExportBackup: () -> Unit,
    onExportCsv: () -> Unit = {},
    onImportBackup: () -> Unit,
    onNotifyMessage: (String) -> Unit = {},
    selectedOrderIdForHighlight: String? = null,
    modifier: Modifier = Modifier
) {
    var activeStatusMenuOrderId by remember { mutableStateOf<String?>(null) }
    var activeMarkPaidMenuOrderId by remember { mutableStateOf<String?>(null) }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val maxWidthDp = LocalConfiguration.current.screenWidthDp.dp
    val horizontalPad = if (maxWidthDp < 360.dp) 8.dp else 10.dp
    val isNarrow = maxWidthDp < 370.dp
    val columns = when {
        maxWidthDp >= 960.dp -> 3
        maxWidthDp >= 580.dp -> 2
        else -> 1
    }

    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    val onRequestStatusMenu = remember { { id: String? -> activeStatusMenuOrderId = id } }
    val onRequestMarkPaidMenu = remember { { id: String? -> activeMarkPaidMenuOrderId = id } }
    val onShowAllFilter = remember(onSelectStatusFilter) { { onSelectStatusFilter(OrderListFilter.ALL) } }
    val onClearFiltersAndSearch = remember(onSelectStatusFilter, onSearchChange) {
        {
            onSelectStatusFilter(OrderListFilter.ALL)
            onSearchChange("")
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .semantics { testTagsAsResourceId = true },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1360.dp)
                .padding(horizontal = horizontalPad, vertical = 4.dp)
        ) {
            OrdersActionHeader(
                searchQuery = searchQuery,
                isNarrow = isNarrow,
                onSearchChange = onSearchChange,
                onNewOrder = onNewOrder,
                onExportBackup = onExportBackup,
                onExportCsv = onExportCsv,
                onImportBackup = onImportBackup,
                onOpenFirstReceipt = onOpenFirstReceipt
            )

            Spacer(modifier = Modifier.height(4.dp))

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (feedState) {
                    is OrdersFeedUiState.Loading -> {
                        OrdersLoadingSkeleton(modifier = Modifier.fillMaxSize())
                    }

                    is OrdersFeedUiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primaryContainer, Shape10)
                        ) {
                            Text(
                                text = feedState.message,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    is OrdersFeedUiState.Success -> {
                        if (feedState.allOrdersCount == 0) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                WorkshopEmptyStateView(
                                    title = "No repair orders yet",
                                    subtitle = "Tap \"New\" above to create your first job card, or import a JSON backup.",
                                    action = {
                                        OutlinedButton(
                                            onClick = onNewOrder,
                                            shape = Shape9
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Create First Order", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                )
                            }
                        } else if (columns == 1) {
                            LazyColumn(
                                state = listState,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(bottom = 14.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("orders_list")
                            ) {
                                item(key = "tracker", contentType = "header") {
                                    WorkshopLiveTrackerCard(
                                        stats = feedState.dashboardMetrics,
                                        visibleOrdersCount = feedState.uiModels.size,
                                        pinnedCount = feedState.pinnedCount,
                                        selectedFilter = selectedStatusFilter,
                                        onSelectFilter = onSelectStatusFilter
                                    )
                                }

                                item(key = "filters", contentType = "filters") {
                                    OrdersFilterChipsRow(
                                        selectedStatusFilter = selectedStatusFilter,
                                        onSelectStatusFilter = onSelectStatusFilter
                                    )
                                }

                                if (feedState.hiddenSearchMatchCount > 0) {
                                    item(key = "hidden_matches", contentType = "warning_banner") {
                                        HiddenSearchMatchesBanner(
                                            selectedStatusFilter = selectedStatusFilter,
                                            hiddenSearchMatchCount = feedState.hiddenSearchMatchCount,
                                            isDark = isDark,
                                            onShowAll = onShowAllFilter
                                        )
                                    }
                                }

                                if (feedState.uiModels.isEmpty()) {
                                    item(key = "empty_filtered", contentType = "empty_state") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 18.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            WorkshopEmptyStateView(
                                                title = if (feedState.hiddenSearchMatchCount > 0) {
                                                    "Matches exist in other filters"
                                                } else {
                                                    "No matching repair orders"
                                                },
                                                subtitle = "Reset filters or clear the search text to view all orders.",
                                                action = {
                                                    OutlinedButton(
                                                        onClick = onClearFiltersAndSearch,
                                                        shape = Shape9
                                                    ) {
                                                        Icon(Icons.Default.FilterAltOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("Clear Filters", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                } else {
                                    listItems(
                                        items = feedState.uiModels,
                                        key = { it.orderId },
                                        contentType = { "order_card" }
                                    ) { uiModel ->
                                        RepairOrderSummaryCard(
                                            uiModel = uiModel,
                                            isDark = isDark,
                                            isSelectedInTablet = selectedOrderIdForHighlight == uiModel.orderId,
                                            isStatusMenuOpen = activeStatusMenuOrderId == uiModel.orderId,
                                            isMarkPaidMenuOpen = activeMarkPaidMenuOrderId == uiModel.orderId,
                                            onRequestStatusMenu = onRequestStatusMenu,
                                            onRequestMarkPaidMenu = onRequestMarkPaidMenu,
                                            onOpenTab = onOpenOrder,
                                            onDuplicate = onDuplicateOrder,
                                            onTogglePin = onTogglePin,
                                            onQuickStatusChange = onQuickStatusChange,
                                            onMarkPaid = onMarkOrderPaid,
                                            onOpenReceiptScreen = onOpenReceiptScreen,
                                            onNotifyMessage = onNotifyMessage
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Fixed(columns),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 14.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("orders_list")
                            ) {
                                item(
                                    key = "tracker",
                                    contentType = "header",
                                    span = { GridItemSpan(maxLineSpan) }
                                ) {
                                    WorkshopLiveTrackerCard(
                                        stats = feedState.dashboardMetrics,
                                        visibleOrdersCount = feedState.uiModels.size,
                                        pinnedCount = feedState.pinnedCount,
                                        selectedFilter = selectedStatusFilter,
                                        onSelectFilter = onSelectStatusFilter
                                    )
                                }

                                item(
                                    key = "filters",
                                    contentType = "filters",
                                    span = { GridItemSpan(maxLineSpan) }
                                ) {
                                    OrdersFilterChipsRow(
                                        selectedStatusFilter = selectedStatusFilter,
                                        onSelectStatusFilter = onSelectStatusFilter
                                    )
                                }

                                if (feedState.hiddenSearchMatchCount > 0) {
                                    item(
                                        key = "hidden_matches",
                                        contentType = "warning_banner",
                                        span = { GridItemSpan(maxLineSpan) }
                                    ) {
                                        HiddenSearchMatchesBanner(
                                            selectedStatusFilter = selectedStatusFilter,
                                            hiddenSearchMatchCount = feedState.hiddenSearchMatchCount,
                                            isDark = isDark,
                                            onShowAll = onShowAllFilter
                                        )
                                    }
                                }

                                if (feedState.uiModels.isEmpty()) {
                                    item(
                                        key = "empty_filtered",
                                        contentType = "empty_state",
                                        span = { GridItemSpan(maxLineSpan) }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 18.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            WorkshopEmptyStateView(
                                                title = if (feedState.hiddenSearchMatchCount > 0) {
                                                    "Matches exist in other filters"
                                                } else {
                                                    "No matching repair orders"
                                                },
                                                subtitle = "Reset filters or clear the search text to view all orders.",
                                                action = {
                                                    OutlinedButton(
                                                        onClick = onClearFiltersAndSearch,
                                                        shape = Shape9
                                                    ) {
                                                        Icon(Icons.Default.FilterAltOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("Clear Filters", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                } else {
                                    items(
                                        items = feedState.uiModels,
                                        key = { it.orderId },
                                        contentType = { "order_card" }
                                    ) { uiModel ->
                                        RepairOrderSummaryCard(
                                            uiModel = uiModel,
                                            isDark = isDark,
                                            isSelectedInTablet = selectedOrderIdForHighlight == uiModel.orderId,
                                            isStatusMenuOpen = activeStatusMenuOrderId == uiModel.orderId,
                                            isMarkPaidMenuOpen = activeMarkPaidMenuOrderId == uiModel.orderId,
                                            onRequestStatusMenu = onRequestStatusMenu,
                                            onRequestMarkPaidMenu = onRequestMarkPaidMenu,
                                            onOpenTab = onOpenOrder,
                                            onDuplicate = onDuplicateOrder,
                                            onTogglePin = onTogglePin,
                                            onQuickStatusChange = onQuickStatusChange,
                                            onMarkPaid = onMarkOrderPaid,
                                            onOpenReceiptScreen = onOpenReceiptScreen,
                                            onNotifyMessage = onNotifyMessage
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

@Composable
private fun HiddenSearchMatchesBanner(
    selectedStatusFilter: String,
    hiddenSearchMatchCount: Int,
    isDark: Boolean,
    onShowAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(WorkshopYellow.copy(alpha = if (isDark) 0.14f else 0.28f), Shape8)
            .border(1.dp, WorkshopOrangeAccent.copy(alpha = 0.6f), Shape8)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Default.WarningAmber,
                contentDescription = null,
                tint = if (isDark) WorkshopYellow else StatusAmberTextLight,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "\"$selectedStatusFilter\" hides $hiddenSearchMatchCount other search match(es)",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        TextButton(
            onClick = onShowAll,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            modifier = Modifier.heightIn(min = 28.dp)
        ) {
            Text("Show All", fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun OrdersActionHeader(
    searchQuery: String,
    isNarrow: Boolean,
    onSearchChange: (String) -> Unit,
    onNewOrder: () -> Unit,
    onExportBackup: () -> Unit,
    onExportCsv: () -> Unit,
    onImportBackup: () -> Unit,
    onOpenFirstReceipt: () -> Unit
) {
    var exportMenuExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StreamlinedSearchBar(
                searchQuery = searchQuery,
                onSearchChange = onSearchChange,
                placeholder = "Search reg, phone, name, RO#",
                testTag = "search_orders_input",
                modifier = Modifier.weight(1f)
            )
            NewOrderButton(
                compact = isNarrow,
                onNewOrder = onNewOrder
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { exportMenuExpanded = true },
                    shape = Shape8,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 32.dp)
                        .testTag("export_backup_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }

                if (exportMenuExpanded) {
                    DropdownMenu(
                        expanded = true,
                        onDismissRequest = { exportMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            },
                            text = {
                                Column {
                                    Text("Export JSON Backup", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text("Full restore archive", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            },
                            onClick = {
                                exportMenuExpanded = false
                                onExportBackup()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(17.dp))
                            },
                            text = {
                                Column {
                                    Text("Export CSV Sheet", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text("Open in Excel / Sheets", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            },
                            onClick = {
                                exportMenuExpanded = false
                                onExportCsv()
                            }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onImportBackup,
                shape = Shape8,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 32.dp)
                    .testTag("import_backup_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Upload,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Import", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 32.dp)
                    .background(PrintTopBrush, Shape8)
                    .clickable(onClick = onOpenFirstReceipt)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .testTag("main_print_screen_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Print,
                        contentDescription = null,
                        tint = WorkshopYellow,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Receipt",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = WorkshopYellow
                    )
                }
            }
        }
    }
}

@Composable
private fun OrdersFilterChipsRow(
    selectedStatusFilter: String,
    onSelectStatusFilter: (String) -> Unit
) {
    val chipUnselectedBg = MaterialTheme.colorScheme.surface
    val chipUnselectedBorder = MaterialTheme.colorScheme.outlineVariant
    val chipUnselectedText = MaterialTheme.colorScheme.onSurfaceVariant

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("orders_filter_chips_row"),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listItems(
            items = OrderListFilter.chips,
            key = { it },
            contentType = { "filter_chip" }
        ) { status ->
            val isSelected = selectedStatusFilter == status
            val onChipClick = remember(status, onSelectStatusFilter) {
                { onSelectStatusFilter(status) }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = 30.dp)
                    .background(if (isSelected) WorkshopBlack else chipUnselectedBg, Shape8)
                    .border(
                        1.dp,
                        if (isSelected) WorkshopBlack else chipUnselectedBorder,
                        Shape8
                    )
                    .clickable(onClick = onChipClick)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = status,
                    fontSize = 10.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) WorkshopYellow else chipUnselectedText
                )
            }
        }
    }
}

@Composable
private fun NewOrderButton(
    compact: Boolean,
    onNewOrder: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .background(NewOrderButtonBrush, Shape9)
            .clickable(onClick = onNewOrder)
            .padding(vertical = 7.dp)
            .testTag("new_order_button"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = if (compact) 10.dp else 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = if (compact) "New" else "New Order",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}
