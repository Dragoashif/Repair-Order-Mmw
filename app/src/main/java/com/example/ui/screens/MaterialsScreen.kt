package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.MaterialCalculatorLine
import com.example.model.MaterialItem
import com.example.model.MaterialSizeKind
import com.example.model.RepairOrder
import com.example.model.UNCATEGORIZED_CATEGORY
import com.example.model.VendorCatalogState
import com.example.domain.calculator.collectAllVendorCategories
import com.example.domain.calculator.formatInr
import com.example.domain.calculator.formatQty
import com.example.domain.calculator.inferMaterialSizeKind
import com.example.domain.calculator.isSizeAllowedForKind
import com.example.domain.calculator.parseAmount
import com.example.domain.calculator.roundCurrency
import com.example.domain.calculator.sanitizeMaterialForSizeKind
import com.example.ui.components.EmptyBoxArt
import com.example.ui.components.MaterialHardwareVectorBadge
import com.example.ui.components.PulsingLiveDot
import com.example.ui.components.StreamlinedSearchBar
import com.example.ui.components.WorkshopDropdownField
import com.example.ui.components.WorkshopEmptyStateView
import com.example.ui.components.WorkshopTextField
import com.example.ui.components.animatedDarkHeaderGlow
import com.example.ui.components.copyToClipboardWithToast
import com.example.ui.theme.Dimens
import com.example.ui.theme.HeaderSlateBottom
import com.example.ui.theme.StatusGreenDark
import com.example.ui.theme.StatusGreenLight
import com.example.ui.theme.WorkshopBlack
import com.example.ui.theme.WorkshopOrangeAccent
import com.example.ui.theme.WorkshopRed
import com.example.ui.theme.WorkshopYellow
import java.util.Locale

private val MatCardShape = Dimens.CardShape
private val MatItemShape = Dimens.CardShape
private val MatPillShape = RoundedCornerShape(8.dp)
private val MatActionBrush = Brush.horizontalGradient(listOf(WorkshopRed, WorkshopOrangeAccent))

@Composable
fun MaterialsScreen(
    materials: List<MaterialItem>,
    lowStockMaterials: List<MaterialItem>,
    vendorCatalog: VendorCatalogState,
    orders: List<RepairOrder>,
    onSaveMaterial: (MaterialItem) -> Unit,
    onRestockMaterial: (MaterialItem, Double) -> Unit,
    onDeleteMaterial: (String) -> Unit,
    onAddCategory: (String) -> Unit,
    onRenameCategory: (String, String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onAddSizePreset: (MaterialSizeKind, String) -> Unit,
    onRenameSizePreset: (MaterialSizeKind, String, String) -> Unit,
    onDeleteSizePreset: (MaterialSizeKind, String) -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var editingMaterial by remember { mutableStateOf<MaterialItem?>(null) }
    var restockTarget by remember { mutableStateOf<MaterialItem?>(null) }
    var deleteTarget by remember { mutableStateOf<MaterialItem?>(null) }
    var showCategoriesDialog by remember { mutableStateOf(false) }
    var managerInitialTab by remember { mutableIntStateOf(0) }
    var showCalculatorDialog by remember { mutableStateOf(false) }

    val allCategories = remember(vendorCatalog, orders, materials) {
        collectAllVendorCategories(
            customCategories = vendorCatalog.customCategories,
            savedVendors = vendorCatalog.vendors,
            orders = orders,
            materials = materials
        )
    }

    val filteredMaterials = remember(materials, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        materials.filter { item ->
            val filterPass = when (selectedFilter) {
                "ALL" -> true
                "LOW_STOCK" -> item.isLowStock
                else -> item.category.equals(selectedFilter, ignoreCase = true)
            }
            val searchPass = if (q.isEmpty()) true else {
                item.name.lowercase(Locale.ROOT).contains(q) ||
                    item.category.lowercase(Locale.ROOT).contains(q) ||
                    item.sizeVariant.lowercase(Locale.ROOT).contains(q) ||
                    item.notes.lowercase(Locale.ROOT).contains(q)
            }
            filterPass && searchPass
        }
    }

    val totalStockValue = remember(materials) {
        roundCurrency(materials.sumOf { it.stockValue })
    }

    val categoryCounts = remember(materials) {
        val counts = HashMap<String, Int>(materials.size)
        for (m in materials) {
            val key = m.category.trim().lowercase(Locale.ROOT)
            counts[key] = (counts[key] ?: 0) + 1
        }
        counts
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1360.dp)
                .padding(horizontal = Dimens.ScreenHorizontalPadding, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Obsidian Top Inventory Summary + Calculator & Add Actions
            MaterialsOverviewCard(
                totalCount = materials.size,
                lowStockCount = lowStockMaterials.size,
                totalStockValue = totalStockValue,
                onOpenCalculator = { showCalculatorDialog = true },
                onAddMaterial = {
                    editingMaterial = MaterialItem(
                        category = allCategories.firstOrNull { !it.equals(UNCATEGORIZED_CATEGORY, ignoreCase = true) }
                            ?: UNCATEGORIZED_CATEGORY,
                        lowStockThreshold = 50.0
                    )
                }
            )

            // Prominent Low Stock / Replenish Alert Banner
            AnimatedVisibility(
                visible = lowStockMaterials.isNotEmpty(),
                enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(140)) + fadeOut(tween(140))
            ) {
                LowStockAlertBanner(
                    lowStockItems = lowStockMaterials,
                    onFilterLowStock = { selectedFilter = "LOW_STOCK" },
                    onRestockItem = { restockTarget = it }
                )
            }

            // Search + Categories Manager Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StreamlinedSearchBar(
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    placeholder = "Search screws, bolts, locks, size…",
                    testTag = "search_materials_input",
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        managerInitialTab = 0
                        showCategoriesDialog = true
                    },
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("manage_material_categories_button")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Cat & Sizes",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Category & Low Stock Filter Pills (lightweight Row/Box instead of M3 FilterChip)
            val matPillBg = MaterialTheme.colorScheme.surface
            val matPillBorder = MaterialTheme.colorScheme.outlineVariant
            val matPillText = MaterialTheme.colorScheme.onSurfaceVariant
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val allSelected = selectedFilter == "ALL"
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(32.dp)
                        .background(if (allSelected) WorkshopBlack else matPillBg, MatPillShape)
                        .border(1.dp, if (allSelected) WorkshopBlack else matPillBorder, MatPillShape)
                        .clickable { selectedFilter = "ALL" }
                        .padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = "All (${materials.size})",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (allSelected) WorkshopYellow else matPillText,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val lowSelected = selectedFilter == "LOW_STOCK"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(32.dp)
                        .background(if (lowSelected) WorkshopRed else matPillBg, MatPillShape)
                        .border(1.dp, if (lowSelected) WorkshopRed else matPillBorder, MatPillShape)
                        .clickable {
                            selectedFilter = if (selectedFilter == "LOW_STOCK") "ALL" else "LOW_STOCK"
                        }
                        .padding(horizontal = 10.dp)
                ) {
                    if (lowStockMaterials.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = if (lowSelected) Color.White else WorkshopOrangeAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = "Low Stock (${lowStockMaterials.size})",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (lowSelected) Color.White else matPillText,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                allCategories.forEach { cat ->
                    val count = categoryCounts[cat.trim().lowercase(Locale.ROOT)] ?: 0
                    val isSel = selectedFilter.equals(cat, ignoreCase = true)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(32.dp)
                            .background(if (isSel) WorkshopBlack else matPillBg, MatPillShape)
                            .border(1.dp, if (isSel) WorkshopBlack else matPillBorder, MatPillShape)
                            .clickable { selectedFilter = if (isSel) "ALL" else cat }
                            .padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = "$cat ($count)",
                            fontSize = 11.5.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSel) WorkshopYellow else matPillText,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Inventory List / Grid
            if (filteredMaterials.isEmpty()) {
                WorkshopEmptyStateView(
                    title = if (searchQuery.isNotBlank() || selectedFilter != "ALL") {
                        "No matching materials found"
                    } else {
                        "No workshop materials yet"
                    },
                    subtitle = "Track gypsum screws (inches), nut bolts & washers (No.), padlocks, push locks & workshop consumables.",
                    art = { EmptyBoxArt() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    if (searchQuery.isNotBlank() || selectedFilter != "ALL") {
                        OutlinedButton(
                            onClick = {
                                searchQuery = ""
                                selectedFilter = "ALL"
                            }
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Show All Materials", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                val gridState = rememberLazyGridState()
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    gridItems(
                        items = filteredMaterials,
                        key = { "mat_${it.id}" },
                        contentType = { "material_card" }
                    ) { item ->
                        MaterialCatalogCard(
                            item = item,
                            isDark = isDark,
                            onRestock = { restockTarget = item },
                            onEdit = { editingMaterial = item },
                            onDelete = { deleteTarget = item }
                        )
                    }
                }
            }
        }
    }

    // Add / Edit Material Dialog
    editingMaterial?.let { draftMat ->
        MaterialEditorDialog(
            initialItem = draftMat,
            categories = allCategories,
            screwSizes = vendorCatalog.screwSizes,
            nutBoltSizes = vendorCatalog.nutBoltSizes,
            onDismiss = { editingMaterial = null },
            onAddCategory = onAddCategory,
            onAddSizePreset = onAddSizePreset,
            onOpenManagePresets = { kind ->
                managerInitialTab = when (kind) {
                    MaterialSizeKind.SCREW_INCHES -> 1
                    MaterialSizeKind.NUT_BOLT_WASHER_NO -> 2
                    else -> 0
                }
                showCategoriesDialog = true
            },
            onSave = { saved ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onSaveMaterial(saved)
                editingMaterial = null
            }
        )
    }

    // Restock / Enter Purchased Quantity Dialog
    restockTarget?.let { target ->
        RestockMaterialDialog(
            item = target,
            onDismiss = { restockTarget = null },
            onConfirm = { addQty ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onRestockMaterial(target, addQty)
                restockTarget = null
            }
        )
    }

    // Delete Material Confirmation
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete ${target.name}?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Remove this material from your inventory catalog? Material entries already saved on existing repair orders will remain intact.",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDeleteMaterial(target.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WorkshopRed, contentColor = Color.White)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Category & Hardware Size Management Dialog
    if (showCategoriesDialog) {
        MaterialCategoriesManagerDialog(
            categories = allCategories,
            materials = materials,
            orders = orders,
            screwSizes = vendorCatalog.screwSizes,
            nutBoltSizes = vendorCatalog.nutBoltSizes,
            initialTab = managerInitialTab,
            onAddCategory = onAddCategory,
            onRenameCategory = { oldName, newName ->
                if (selectedFilter.equals(oldName, ignoreCase = true)) {
                    selectedFilter = newName
                }
                onRenameCategory(oldName, newName)
            },
            onDeleteCategory = { cat ->
                if (selectedFilter.equals(cat, ignoreCase = true)) {
                    selectedFilter = UNCATEGORIZED_CATEGORY
                }
                onDeleteCategory(cat)
            },
            onAddSizePreset = onAddSizePreset,
            onRenameSizePreset = onRenameSizePreset,
            onDeleteSizePreset = onDeleteSizePreset,
            onDismiss = { showCategoriesDialog = false }
        )
    }

    // Standalone Quick Estimation Calculator
    if (showCalculatorDialog) {
        MaterialQuickCalculatorDialog(
            catalogMaterials = materials,
            screwSizes = vendorCatalog.screwSizes,
            nutBoltSizes = vendorCatalog.nutBoltSizes,
            onNotifyMessage = onNotifyMessage,
            onDismiss = { showCalculatorDialog = false }
        )
    }
}

@Composable
private fun MaterialsOverviewCard(
    totalCount: Int,
    lowStockCount: Int,
    totalStockValue: Double,
    onOpenCalculator: () -> Unit,
    onAddMaterial: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.HeaderCardMinHeight)
            .animatedDarkHeaderGlow(MatCardShape)
            .border(1.dp, Color(0xFF33394A), MatCardShape)
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PulsingLiveDot(color = if (lowStockCount > 0) WorkshopOrangeAccent else WorkshopYellow)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "WORKSHOP MATERIALS & STOCK",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFC4CAD8),
                        letterSpacing = 0.8.sp
                    )
                }
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatInr(totalStockValue),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = WorkshopYellow
                    )
                    Text(
                        text = "$totalCount items",
                        fontSize = 11.5.sp,
                        color = Color(0xFFB4BCCD),
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }
            if (lowStockCount > 0) {
                val lowBadgeBg = WorkshopRed.copy(alpha = 0.28f).compositeOver(HeaderSlateBottom)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(lowBadgeBg, MatPillShape)
                        .border(1.dp, WorkshopRed, MatPillShape)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = WorkshopYellow,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$lowStockCount Low",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onOpenCalculator,
                shape = RoundedCornerShape(9.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WorkshopYellow,
                    contentColor = WorkshopBlack
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .testTag("open_material_calculator_button")
            ) {
                Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Calculator",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .background(MatActionBrush, RoundedCornerShape(9.dp))
                    .clickable { onAddMaterial() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("add_material_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Add Material",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun LowStockAlertBanner(
    lowStockItems: List<MaterialItem>,
    onFilterLowStock: () -> Unit,
    onRestockItem: (MaterialItem) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isDark) Color(0xFF3E1818) else Color(0xFFFFF3E0), MatItemShape)
            .border(1.2.dp, WorkshopOrangeAccent, MatItemShape)
            .padding(10.dp)
            .testTag("low_stock_alert_banner"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = "Low Stock Alert",
                    tint = WorkshopRed,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Low Stock / Replenish Alert (${lowStockItems.size})",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) WorkshopYellow else Color(0xFF8E2400)
                )
            }
            TextButton(
                onClick = onFilterLowStock,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                modifier = Modifier.heightIn(min = 28.dp)
            ) {
                Text("Filter", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = WorkshopRed)
            }
        }

        val chipBg = MaterialTheme.colorScheme.surface
        val chipBorder = WorkshopRed.copy(alpha = 0.5f).compositeOver(chipBg)
        val chipText = MaterialTheme.colorScheme.onSurface
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            lowStockItems.forEach { item ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(chipBg, MatPillShape)
                        .border(1.dp, chipBorder, MatPillShape)
                        .clickable { onRestockItem(item) }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${item.name}${if (item.sizeVariant.isNotBlank()) " (${item.sizeVariant})" else ""}: ${formatQty(item.stockQty)} left",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = chipText
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "+Restock",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = WorkshopRed,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MaterialCatalogCard(
    item: MaterialItem,
    isDark: Boolean,
    onRestock: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val sizeKind = remember(item.name, item.category) { inferMaterialSizeKind(item.name, item.category) }
    val showSizes = sizeKind != MaterialSizeKind.LOCK_NO_SIZE
    val allowedRates = remember(item.sizeRates, sizeKind) {
        if (!showSizes) emptyMap()
        else item.sizeRates.filterKeys { isSizeAllowedForKind(it, sizeKind) }
    }
    val visibleDefaultSize = remember(item.sizeVariant, sizeKind) {
        if (showSizes && isSizeAllowedForKind(item.sizeVariant, sizeKind)) item.sizeVariant else ""
    }
    val stockColor = when {
        item.isLowStock -> WorkshopRed
        else -> if (isDark) StatusGreenDark else StatusGreenLight
    }

    val badgeShape5 = RoundedCornerShape(5.dp)
    val badgeShape6 = RoundedCornerShape(6.dp)
    val cardSurface = MaterialTheme.colorScheme.surface
    val surfaceVar = MaterialTheme.colorScheme.surfaceVariant
    val outlineVar = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val sizeKindBg = primaryColor.copy(alpha = 0.1f).compositeOver(cardSurface)
    val defaultSizeBg = WorkshopYellow.copy(alpha = if (isDark) 0.18f else 0.35f).compositeOver(cardSurface)
    val rateDefaultBg = WorkshopYellow.copy(alpha = if (isDark) 0.22f else 0.35f).compositeOver(cardSurface)
    val rateNormalBg = surfaceVar.copy(alpha = 0.5f).compositeOver(cardSurface)
    val cardDividerColor = outlineVar.copy(alpha = 0.7f).compositeOver(cardSurface)
    val stockBadgeBg = stockColor.copy(alpha = 0.13f).compositeOver(cardSurface)
    val stockBadgeBorder = stockColor.copy(alpha = 0.45f).compositeOver(stockBadgeBg)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(cardSurface, MatItemShape)
            .border(
                width = if (item.isLowStock) 1.4.dp else 1.dp,
                color = if (item.isLowStock) WorkshopOrangeAccent else outlineVar,
                shape = MatItemShape
            )
            .padding(10.dp)
            .testTag("material_card_${item.id}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.Top
        ) {
            MaterialHardwareVectorBadge(
                name = item.name,
                category = item.category,
                isLowStock = item.isLowStock
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.category.ifBlank { UNCATEGORIZED_CATEGORY },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .background(surfaceVar, badgeShape5)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    if (sizeKind != MaterialSizeKind.CUSTOM) {
                        Text(
                            text = sizeKind.badgeLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor,
                            modifier = Modifier
                                .background(sizeKindBg, badgeShape5)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (visibleDefaultSize.isNotBlank()) {
                        Text(
                            text = visibleDefaultSize,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) WorkshopYellow else WorkshopBlack,
                            modifier = Modifier
                                .background(defaultSizeBg, badgeShape5)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatInr(item.unitRate),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when {
                        !showSizes -> "per piece"
                        allowedRates.size > 1 -> "${allowedRates.size} sizes"
                        else -> "per unit"
                    },
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (allowedRates.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                allowedRates.entries.forEach { (sz, rt) ->
                    val isDefault = sz.equals(visibleDefaultSize, ignoreCase = true)
                    Text(
                        text = "$sz: ${formatInr(rt)}",
                        fontSize = 10.5.sp,
                        fontWeight = if (isDefault) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isDefault && !isDark) WorkshopBlack else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .background(
                                if (isDefault) rateDefaultBg else rateNormalBg,
                                badgeShape6
                            )
                            .border(
                                1.dp,
                                if (isDefault) WorkshopOrangeAccent else outlineVar,
                                badgeShape6
                            )
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }

        if (item.notes.isNotBlank()) {
            Text(
                text = item.notes,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider(color = cardDividerColor)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(stockBadgeBg, badgeShape6)
                        .border(1.dp, stockBadgeBorder, badgeShape6)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    if (item.isLowStock) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = "Low stock",
                            tint = stockColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Text(
                        text = "Stock: ${formatQty(item.stockQty)}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = stockColor
                    )
                }
                Text(
                    text = "Alert ≤ ${formatQty(item.lowStockThreshold)}",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                OutlinedButton(
                    onClick = onRestock,
                    shape = RoundedCornerShape(7.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier
                        .heightIn(min = 32.dp)
                        .testTag("restock_material_${item.id}")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("Stock", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit ${item.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete ${item.name}",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MaterialEditorDialog(
    initialItem: MaterialItem,
    categories: List<String>,
    screwSizes: List<String>,
    nutBoltSizes: List<String>,
    onDismiss: () -> Unit,
    onAddCategory: (String) -> Unit,
    onAddSizePreset: (MaterialSizeKind, String) -> Unit,
    onOpenManagePresets: (MaterialSizeKind) -> Unit,
    onSave: (MaterialItem) -> Unit
) {
    var name by remember(initialItem.id) { mutableStateOf(initialItem.name) }
    var category by remember(initialItem.id) { mutableStateOf(initialItem.category.ifBlank { UNCATEGORIZED_CATEGORY }) }
    var sizeVariant by remember(initialItem.id) { mutableStateOf(initialItem.sizeVariant) }
    var unitRate by remember(initialItem.id) { mutableStateOf(initialItem.unitRate) }
    val sizeRateRows = remember(initialItem.id) {
        mutableStateListOf<Pair<String, Double>>().apply {
            initialItem.sizeRates.entries.forEach { (sz, rt) ->
                add(sz to rt)
            }
        }
    }
    var stockQtyText by remember(initialItem.id) {
        mutableStateOf(if (initialItem.stockQty == 0.0 && initialItem.id.isBlank()) "100" else formatQty(initialItem.stockQty))
    }
    var thresholdText by remember(initialItem.id) {
        mutableStateOf(formatQty(initialItem.lowStockThreshold))
    }
    var notes by remember(initialItem.id) { mutableStateOf(initialItem.notes) }
    var showNewCatInline by remember { mutableStateOf(false) }
    var newCatName by remember { mutableStateOf("") }
    var showNewPresetInline by remember { mutableStateOf(false) }
    var newPresetText by remember { mutableStateOf("") }

    val sizeKind = remember(name, category) { inferMaterialSizeKind(name, category) }
    val activePresets = remember(sizeKind, screwSizes, nutBoltSizes) {
        when (sizeKind) {
            MaterialSizeKind.SCREW_INCHES -> screwSizes.filter { isSizeAllowedForKind(it, MaterialSizeKind.SCREW_INCHES) }
            MaterialSizeKind.NUT_BOLT_WASHER_NO -> nutBoltSizes.filter { isSizeAllowedForKind(it, MaterialSizeKind.NUT_BOLT_WASHER_NO) }
            else -> emptyList()
        }
    }

    fun toggleOrAddSizeRow(presetSize: String) {
        val existingIdx = sizeRateRows.indexOfFirst { it.first.equals(presetSize, ignoreCase = true) }
        if (existingIdx >= 0) {
            sizeRateRows.removeAt(existingIdx)
            if (sizeVariant.equals(presetSize, ignoreCase = true)) {
                sizeVariant = sizeRateRows.firstOrNull()?.first.orEmpty()
            }
        } else {
            sizeRateRows.add(presetSize to unitRate)
            if (sizeVariant.isBlank() || !isSizeAllowedForKind(sizeVariant, sizeKind)) {
                sizeVariant = presetSize
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                MaterialHardwareVectorBadge(name = name, category = category)
                Column {
                    Text(
                        text = if (initialItem.id.isBlank()) "Add Workshop Item" else "Edit Item & Prices",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    Text(
                        text = when (sizeKind) {
                            MaterialSizeKind.SCREW_INCHES -> "Screws • Sized in Inches only"
                            MaterialSizeKind.NUT_BOLT_WASHER_NO -> "Nut Bolts & Washers • Sized in No. only"
                            MaterialSizeKind.LOCK_NO_SIZE -> "Push Locks & Padlocks • Unit rate only (no size)"
                            MaterialSizeKind.CUSTOM -> "Workshop Item"
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WorkshopTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Item Name",
                    placeholder = "e.g. Gypsum Screws, Nut Bolts, Push Locks",
                    capitalization = KeyboardCapitalization.Words,
                    isRequired = true,
                    showClearButton = true,
                    testTag = "material_name_input"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WorkshopDropdownField(
                        label = "Category",
                        selectedValue = category,
                        options = categories,
                        onSelected = { category = it },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { showNewCatInline = !showNewCatInline },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 46.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("New", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (showNewCatInline) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WorkshopTextField(
                            value = newCatName,
                            onValueChange = { newCatName = it },
                            label = "New Category Name",
                            capitalization = KeyboardCapitalization.Words,
                            showClearButton = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val clean = newCatName.trim()
                                if (clean.isNotEmpty()) {
                                    onAddCategory(clean)
                                    category = clean
                                    newCatName = ""
                                    showNewCatInline = false
                                }
                            },
                            modifier = Modifier.heightIn(min = 46.dp)
                        ) {
                            Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (sizeKind == MaterialSizeKind.LOCK_NO_SIZE) {
                    RupeeAmountField(
                        lineKey = "mat_edit_rate_${initialItem.id}",
                        amount = unitRate,
                        label = "Unit Price per Piece (₹)",
                        onAmountChange = { unitRate = it },
                        showClearButton = false
                    )
                    val lockNoteBg = MaterialTheme.colorScheme.surfaceVariant
                        .copy(alpha = 0.45f)
                        .compositeOver(MaterialTheme.colorScheme.surface)
                    Surface(
                        color = lockNoteBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(9.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_vector_lock_clip),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Push Locks & Padlocks have no sizes — the piece rate above applies directly.",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    val defaultSizeLabel = when (sizeKind) {
                        MaterialSizeKind.SCREW_INCHES -> "Default Size (Inch)"
                        MaterialSizeKind.NUT_BOLT_WASHER_NO -> "Default Size (No.)"
                        else -> "Default Size (Optional)"
                    }
                    val defaultSizePlaceholder = when (sizeKind) {
                        MaterialSizeKind.SCREW_INCHES -> "1.5 inch"
                        MaterialSizeKind.NUT_BOLT_WASHER_NO -> "10 No."
                        else -> "Optional size"
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        WorkshopTextField(
                            value = if (isSizeAllowedForKind(sizeVariant, sizeKind)) sizeVariant else "",
                            onValueChange = { sizeVariant = it },
                            label = defaultSizeLabel,
                            placeholder = defaultSizePlaceholder,
                            showClearButton = true,
                            modifier = Modifier.weight(1f)
                        )
                        RupeeAmountField(
                            lineKey = "mat_edit_rate_${initialItem.id}",
                            amount = unitRate,
                            label = "Default Price (₹)",
                            onAmountChange = { unitRate = it },
                            showClearButton = false,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val sizeSectionBg = MaterialTheme.colorScheme.surfaceVariant
                        .copy(alpha = 0.35f)
                        .compositeOver(MaterialTheme.colorScheme.surface)
                    Surface(
                        color = sizeSectionBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (sizeKind) {
                                        MaterialSizeKind.SCREW_INCHES -> "Screw Prices by Inch"
                                        MaterialSizeKind.NUT_BOLT_WASHER_NO -> "Nut Bolt & Washer Prices by No."
                                        else -> "Prices by Variant"
                                    },
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    if (sizeKind == MaterialSizeKind.SCREW_INCHES || sizeKind == MaterialSizeKind.NUT_BOLT_WASHER_NO) {
                                        TextButton(
                                            onClick = { onOpenManagePresets(sizeKind) },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                            modifier = Modifier.heightIn(min = 28.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(13.dp))
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text("Presets", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    TextButton(
                                        onClick = { sizeRateRows.add("" to unitRate) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                        modifier = Modifier.heightIn(min = 28.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text("Row", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text(
                                text = when (sizeKind) {
                                    MaterialSizeKind.SCREW_INCHES -> "Tap any inch chip to add/remove it, then edit its price (e.g. 1 inch = ₹2):"
                                    MaterialSizeKind.NUT_BOLT_WASHER_NO -> "Tap any No. chip to add/remove it, then edit its price (e.g. 10 No. = ₹5):"
                                    else -> "Add custom size or variant prices if this item uses sizes:"
                                },
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (activePresets.isNotEmpty() || sizeKind == MaterialSizeKind.SCREW_INCHES || sizeKind == MaterialSizeKind.NUT_BOLT_WASHER_NO) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    activePresets.forEach { preset ->
                                        val alreadyAdded = sizeRateRows.any { it.first.equals(preset, ignoreCase = true) }
                                        FilterChip(
                                            selected = alreadyAdded,
                                            onClick = { toggleOrAddSizeRow(preset) },
                                            label = { Text(preset, fontSize = 10.5.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = WorkshopYellow,
                                                selectedLabelColor = WorkshopBlack
                                            ),
                                            modifier = Modifier.heightIn(min = 28.dp)
                                        )
                                    }
                                    AssistChip(
                                        onClick = { showNewPresetInline = !showNewPresetInline },
                                        label = {
                                            Text(
                                                text = if (sizeKind == MaterialSizeKind.SCREW_INCHES) "+ New Inch" else "+ New No.",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 28.dp)
                                    )
                                }
                            }

                            if (showNewPresetInline && (sizeKind == MaterialSizeKind.SCREW_INCHES || sizeKind == MaterialSizeKind.NUT_BOLT_WASHER_NO)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    WorkshopTextField(
                                        value = newPresetText,
                                        onValueChange = { newPresetText = it },
                                        label = if (sizeKind == MaterialSizeKind.SCREW_INCHES) "New Screw Inch" else "New No. Size",
                                        placeholder = if (sizeKind == MaterialSizeKind.SCREW_INCHES) "e.g. 3.5 inch" else "e.g. 16 No.",
                                        showClearButton = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            val clean = newPresetText.trim()
                                            if (isSizeAllowedForKind(clean, sizeKind)) {
                                                onAddSizePreset(sizeKind, clean)
                                                toggleOrAddSizeRow(clean)
                                                newPresetText = ""
                                                showNewPresetInline = false
                                            }
                                        },
                                        enabled = isSizeAllowedForKind(newPresetText.trim(), sizeKind),
                                        modifier = Modifier.heightIn(min = 46.dp)
                                    ) {
                                        Text("Save", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            val visibleRows = sizeRateRows.withIndex().filter { (_, pair) ->
                                pair.first.isBlank() || isSizeAllowedForKind(pair.first, sizeKind)
                            }
                            if (visibleRows.isEmpty()) {
                                Text(
                                    text = "Using Default Price (${formatInr(unitRate)}).",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                visibleRows.forEach { (idx, pair) ->
                                    val (rowSize, rowRate) = pair
                                    val rowValid = rowSize.isBlank() || isSizeAllowedForKind(rowSize, sizeKind)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        WorkshopTextField(
                                            value = rowSize,
                                            onValueChange = { nextSize ->
                                                sizeRateRows[idx] = nextSize to rowRate
                                            },
                                            label = when (sizeKind) {
                                                MaterialSizeKind.SCREW_INCHES -> "Inch"
                                                MaterialSizeKind.NUT_BOLT_WASHER_NO -> "No. Size"
                                                else -> "Size"
                                            },
                                            placeholder = defaultSizePlaceholder,
                                            isError = !rowValid,
                                            showClearButton = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        RupeeAmountField(
                                            lineKey = "size_rate_${initialItem.id}_$idx",
                                            amount = rowRate,
                                            label = "Price (₹)",
                                            onAmountChange = { nextRate ->
                                                sizeRateRows[idx] = rowSize to nextRate
                                            },
                                            showClearButton = false,
                                            modifier = Modifier.weight(0.95f)
                                        )
                                        IconButton(
                                            onClick = { sizeRateRows.removeAt(idx) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Remove size price",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    OutlinedTextField(
                        value = stockQtyText,
                        onValueChange = { incoming ->
                            stockQtyText = incoming.filter { it.isDigit() || it == '.' }
                        },
                        label = { Text("Current Stock", fontSize = 12.sp, maxLines = 1) },
                        singleLine = true,
                        shape = RoundedCornerShape(9.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = thresholdText,
                        onValueChange = { incoming ->
                            thresholdText = incoming.filter { it.isDigit() || it == '.' }
                        },
                        label = { Text("Low Alert Below", fontSize = 12.sp, maxLines = 1) },
                        singleLine = true,
                        shape = RoundedCornerShape(9.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(25, 50, 100).forEach { thr ->
                        AssistChip(
                            onClick = { thresholdText = thr.toString() },
                            label = { Text("Alert ≤ $thr", fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 28.dp)
                        )
                    }
                }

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
                    val cleanName = name.trim()
                    if (cleanName.isNotEmpty()) {
                        val cleanedSizeRates = LinkedHashMap<String, Double>()
                        if (sizeKind != MaterialSizeKind.LOCK_NO_SIZE) {
                            sizeRateRows.forEach { (sz, rt) ->
                                val cleanSz = sz.trim().take(64)
                                if (cleanSz.isNotEmpty() && isSizeAllowedForKind(cleanSz, sizeKind)) {
                                    cleanedSizeRates[cleanSz] = roundCurrency(rt.coerceAtLeast(0.0))
                                }
                            }
                        }
                        val cleanDefaultSize = if (sizeKind == MaterialSizeKind.LOCK_NO_SIZE) {
                            ""
                        } else {
                            sizeVariant.trim()
                                .takeIf { isSizeAllowedForKind(it, sizeKind) }
                                ?: cleanedSizeRates.keys.firstOrNull().orEmpty()
                        }
                        val finalDefaultRate = if (unitRate > 0.0) {
                            roundCurrency(unitRate)
                        } else {
                            cleanedSizeRates[cleanDefaultSize] ?: 0.0
                        }
                        val rawBuilt = initialItem.copy(
                            name = cleanName,
                            category = category.trim().ifBlank { UNCATEGORIZED_CATEGORY },
                            sizeVariant = cleanDefaultSize,
                            unitRate = finalDefaultRate,
                            sizeRates = cleanedSizeRates,
                            stockQty = roundCurrency(parseAmount(stockQtyText)),
                            lowStockThreshold = roundCurrency(parseAmount(thresholdText)),
                            notes = notes.trim()
                        )
                        onSave(sanitizeMaterialForSizeKind(rawBuilt))
                    }
                },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = WorkshopRed, contentColor = Color.White),
                modifier = Modifier.testTag("save_material_dialog_button")
            ) {
                Text("Save Material", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun RestockMaterialDialog(
    item: MaterialItem,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var addQtyText by remember(item.id) { mutableStateOf("200") }
    val addQty = parseAmount(addQtyText)
    val nextTotal = roundCurrency(item.stockQty + addQty)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restock ${item.name}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Current Stock: ${formatQty(item.stockQty)} • Threshold: ${formatQty(item.lowStockThreshold)}",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = addQtyText,
                    onValueChange = { incoming ->
                        addQtyText = incoming.filter { it.isDigit() || it == '.' }
                    },
                    label = { Text("Purchased Quantity to Add", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(9.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(50, 100, 200, 500).forEach { preset ->
                        AssistChip(
                            onClick = { addQtyText = preset.toString() },
                            label = { Text("+$preset", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.heightIn(min = 30.dp)
                        )
                    }
                }
                Text(
                    text = "Updated Stock: ${formatQty(nextTotal)}",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (addQty > 0.0) onConfirm(addQty) },
                enabled = addQty > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = WorkshopRed, contentColor = Color.White)
            ) {
                Text("Add Stock", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun MaterialCategoriesManagerDialog(
    categories: List<String>,
    materials: List<MaterialItem>,
    orders: List<RepairOrder> = emptyList(),
    screwSizes: List<String> = emptyList(),
    nutBoltSizes: List<String> = emptyList(),
    initialTab: Int = 0,
    onAddCategory: (String) -> Unit,
    onRenameCategory: (String, String) -> Unit = { _, _ -> },
    onDeleteCategory: (String) -> Unit,
    onAddSizePreset: (MaterialSizeKind, String) -> Unit = { _, _ -> },
    onRenameSizePreset: (MaterialSizeKind, String, String) -> Unit = { _, _, _ -> },
    onDeleteSizePreset: (MaterialSizeKind, String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var newCategoryName by remember { mutableStateOf("") }
    var editingCatOld by remember { mutableStateOf<String?>(null) }
    var editingCatText by remember { mutableStateOf("") }
    var pendingDeleteCat by remember { mutableStateOf<String?>(null) }

    var newSizeInput by remember { mutableStateOf("") }
    var editingSizeOld by remember { mutableStateOf<Pair<MaterialSizeKind, String>?>(null) }
    var editingSizeText by remember { mutableStateOf("") }
    var pendingDeleteSize by remember { mutableStateOf<Pair<MaterialSizeKind, String>?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Manage Categories & Hardware Sizes", fontWeight = FontWeight.Bold, fontSize = 17.sp)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabs = listOf(
                        0 to "Categories",
                        1 to "Screws (in)",
                        2 to "Bolts (No.)"
                    )
                    val unselectedTabBg = MaterialTheme.colorScheme.surfaceVariant
                        .copy(alpha = 0.6f)
                        .compositeOver(MaterialTheme.colorScheme.surface)
                    tabs.forEach { (tabIndex, label) ->
                        val isSelected = activeTab == tabIndex
                        Surface(
                            color = if (isSelected) WorkshopYellow else unselectedTabBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) WorkshopOrangeAccent else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 36.dp)
                                .clickable {
                                    activeTab = tabIndex
                                    newSizeInput = ""
                                    editingCatOld = null
                                    editingSizeOld = null
                                }
                                .testTag("manager_tab_$tabIndex")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) WorkshopBlack else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 370.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (activeTab) {
                        0 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WorkshopTextField(
                                    value = newCategoryName,
                                    onValueChange = { newCategoryName = it },
                                    label = "New Category",
                                    capitalization = KeyboardCapitalization.Words,
                                    showClearButton = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val clean = newCategoryName.trim()
                                        if (clean.isNotEmpty()) {
                                            onAddCategory(clean)
                                            newCategoryName = ""
                                        }
                                    },
                                    enabled = newCategoryName.trim().isNotEmpty(),
                                    modifier = Modifier.heightIn(min = 46.dp)
                                ) {
                                    Text("Add", fontWeight = FontWeight.Bold)
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            categories.forEach { cat ->
                                val isUncategorized = cat.equals(UNCATEGORIZED_CATEGORY, ignoreCase = true)
                                val linkedMatCount = materials.count { it.category.equals(cat, ignoreCase = true) }
                                val linkedOrderCount = orders.count { ord ->
                                    ord.parts.any { it.vendorCategory.equals(cat, ignoreCase = true) } ||
                                        ord.materialUsages.any { it.category.equals(cat, ignoreCase = true) }
                                }
                                val isEditingThis = editingCatOld.equals(cat, ignoreCase = true)

                                val catRowBg = MaterialTheme.colorScheme.surfaceVariant
                                    .copy(alpha = 0.45f)
                                    .compositeOver(MaterialTheme.colorScheme.surface)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            catRowBg,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    if (isEditingThis) {
                                        WorkshopTextField(
                                            value = editingCatText,
                                            onValueChange = { editingCatText = it },
                                            label = "Rename Category",
                                            capitalization = KeyboardCapitalization.Words,
                                            showClearButton = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                val cleanNext = editingCatText.trim()
                                                if (cleanNext.isNotEmpty()) {
                                                    onRenameCategory(cat, cleanNext)
                                                }
                                                editingCatOld = null
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Default.Check, contentDescription = "Save category name", tint = WorkshopRed)
                                        }
                                        IconButton(
                                            onClick = { editingCatOld = null },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Cancel rename")
                                        }
                                    } else {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = cat,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (isUncategorized) {
                                                    "Fallback category ($linkedMatCount items, $linkedOrderCount orders)"
                                                } else {
                                                    "$linkedMatCount item(s) • $linkedOrderCount order(s)"
                                                },
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (!isUncategorized) {
                                            IconButton(
                                                onClick = {
                                                    editingCatOld = cat
                                                    editingCatText = cat
                                                },
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .testTag("edit_category_$cat")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Edit category $cat",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { pendingDeleteCat = cat },
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .testTag("delete_category_$cat")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Delete category $cat",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            val sizeKind = if (activeTab == 1) MaterialSizeKind.SCREW_INCHES else MaterialSizeKind.NUT_BOLT_WASHER_NO
                            val sizeList = if (activeTab == 1) screwSizes else nutBoltSizes
                            val inputTrimmed = newSizeInput.trim()
                            val inputAllowed = inputTrimmed.isNotEmpty() && isSizeAllowedForKind(inputTrimmed, sizeKind)
                            val unitError = inputTrimmed.isNotEmpty() && !inputAllowed

                            Text(
                                text = if (sizeKind == MaterialSizeKind.SCREW_INCHES) {
                                    "Inches are used for Screws only (push locks & nut bolts will not show inches)."
                                } else {
                                    "No. sizes are used for Nut Bolts & Washers only (push locks & screws will not show No.)."
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WorkshopTextField(
                                    value = newSizeInput,
                                    onValueChange = { newSizeInput = it },
                                    label = if (sizeKind == MaterialSizeKind.SCREW_INCHES) "New Screw Inch" else "New No. Size",
                                    placeholder = if (sizeKind == MaterialSizeKind.SCREW_INCHES) "e.g. 3.5 inch" else "e.g. 16 No.",
                                    isError = unitError,
                                    supportingText = if (unitError) {
                                        if (sizeKind == MaterialSizeKind.SCREW_INCHES) "Use inches only for screws"
                                        else "Use No. only for nut bolts & washers"
                                    } else null,
                                    showClearButton = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (inputAllowed) {
                                            onAddSizePreset(sizeKind, inputTrimmed)
                                            newSizeInput = ""
                                        }
                                    },
                                    enabled = inputAllowed,
                                    modifier = Modifier.heightIn(min = 46.dp)
                                ) {
                                    Text("Add", fontWeight = FontWeight.Bold)
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            if (sizeList.isEmpty()) {
                                Text(
                                    text = "No size presets saved yet. Add one above.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                sizeList.forEach { sz ->
                                    val isEditingThis = editingSizeOld?.first == sizeKind && editingSizeOld?.second.equals(sz, ignoreCase = true)
                                    val editTrimmed = editingSizeText.trim()
                                    val editValid = editTrimmed.isNotEmpty() && isSizeAllowedForKind(editTrimmed, sizeKind)
                                    val sizeRowBg = MaterialTheme.colorScheme.surfaceVariant
                                        .copy(alpha = 0.45f)
                                        .compositeOver(MaterialTheme.colorScheme.surface)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                sizeRowBg,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        if (isEditingThis) {
                                            WorkshopTextField(
                                                value = editingSizeText,
                                                onValueChange = { editingSizeText = it },
                                                label = "Edit Size",
                                                isError = editTrimmed.isNotEmpty() && !editValid,
                                                showClearButton = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    if (editValid) {
                                                        onRenameSizePreset(sizeKind, sz, editTrimmed)
                                                        editingSizeOld = null
                                                    }
                                                },
                                                enabled = editValid,
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = "Save size", tint = WorkshopRed)
                                            }
                                            IconButton(
                                                onClick = { editingSizeOld = null },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "Cancel edit")
                                            }
                                        } else {
                                            Text(
                                                text = sz,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    editingSizeOld = sizeKind to sz
                                                    editingSizeText = sz
                                                },
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .testTag("edit_size_$sz")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Edit size $sz",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { pendingDeleteSize = sizeKind to sz },
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .testTag("delete_size_$sz")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Delete size $sz",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", fontWeight = FontWeight.Bold) }
        }
    )

    pendingDeleteCat?.let { cat ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCat = null },
            title = { Text("Delete \"$cat\"?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Any catalog materials or repair order lines using \"$cat\" will be safely moved to \"$UNCATEGORIZED_CATEGORY\" without losing any records.",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(cat)
                        pendingDeleteCat = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WorkshopRed, contentColor = Color.White)
                ) {
                    Text("Delete Category", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCat = null }) { Text("Cancel") }
            }
        )
    }

    pendingDeleteSize?.let { (kind, sz) ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSize = null },
            title = { Text("Delete size \"$sz\"?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Remove \"$sz\" from your quick size preset chips? Existing item prices and saved orders remain untouched.",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSizePreset(kind, sz)
                        pendingDeleteSize = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WorkshopRed, contentColor = Color.White)
                ) {
                    Text("Delete Size", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSize = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MaterialQuickCalculatorDialog(
    catalogMaterials: List<MaterialItem>,
    screwSizes: List<String>,
    nutBoltSizes: List<String>,
    onNotifyMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lines = remember { mutableStateListOf<MaterialCalculatorLine>() }
    var manualOverride by remember { mutableStateOf<Double?>(null) }
    var searchCatalog by remember { mutableStateOf("") }

    val matchingCatalog = remember(catalogMaterials, searchCatalog) {
        val q = searchCatalog.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) catalogMaterials else {
            catalogMaterials.filter {
                it.name.lowercase(Locale.ROOT).contains(q) ||
                    it.sizeVariant.lowercase(Locale.ROOT).contains(q)
            }
        }
    }

    val calculatedTotal = roundCurrency(lines.sumOf { it.lineAmount })
    val finalTotal = manualOverride?.let { roundCurrency(it.coerceAtLeast(0.0)) } ?: calculatedTotal

    fun addFromCatalog(mat: MaterialItem) {
        val kind = inferMaterialSizeKind(mat.name, mat.category)
        val defaultSize = if (kind == MaterialSizeKind.LOCK_NO_SIZE) {
            ""
        } else {
            mat.sizeVariant.takeIf { isSizeAllowedForKind(it, kind) }.orEmpty()
        }
        val defaultRate = mat.rateForSize(defaultSize)
        val idx = lines.indexOfFirst {
            it.materialId == mat.id && it.sizeVariant.equals(defaultSize, ignoreCase = true)
        }
        if (idx >= 0) {
            val existing = lines[idx]
            lines[idx] = existing.copy(qty = roundCurrency(existing.qty + 1.0))
        } else {
            lines.add(
                MaterialCalculatorLine(
                    materialId = mat.id,
                    name = mat.name,
                    category = mat.category,
                    sizeVariant = defaultSize,
                    qty = 1.0,
                    unitRate = defaultRate
                )
            )
        }
    }

    fun formatEstimateShareText(): String = buildString {
        append("*QUICK MATERIAL ESTIMATE*\n")
        lines.forEachIndexed { idx, l ->
            val sizeTag = if (l.sizeVariant.isNotBlank()) " (${l.sizeVariant})" else ""
            append("${idx + 1}. ${l.name.ifBlank { "Material" }}$sizeTag x ${formatQty(l.qty)} @ ${formatInr(l.unitRate)} = ${formatInr(l.lineAmount)}\n")
        }
        append("Calculated Subtotal: ${formatInr(calculatedTotal)}\n")
        if (manualOverride != null) {
            append("*Final Estimate (Adjusted): ${formatInr(finalTotal)}*")
        } else {
            append("*Total Estimate: ${formatInr(finalTotal)}*")
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 680.dp)
                .fillMaxHeight(0.88f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Dark Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HeaderSlateBottom)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Calculate, contentDescription = null, tint = WorkshopYellow, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Quick Material Calculator", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("Walk-in & running work estimates", fontSize = 11.sp, color = Color(0xFFB4BCCD))
                        }
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = WorkshopYellow, fontWeight = FontWeight.Bold)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    StreamlinedSearchBar(
                        searchQuery = searchCatalog,
                        onSearchChange = { searchCatalog = it },
                        placeholder = "Tap catalog item below to add…",
                        testTag = "calc_catalog_search"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        matchingCatalog.forEach { mat ->
                            val kind = inferMaterialSizeKind(mat.name, mat.category)
                            val sizeLabel = if (kind != MaterialSizeKind.LOCK_NO_SIZE && mat.sizeVariant.isNotBlank()) {
                                " • ${mat.sizeVariant}"
                            } else ""
                            AssistChip(
                                onClick = { addFromCatalog(mat) },
                                label = {
                                    Text(
                                        text = "+ ${mat.name}$sizeLabel (${formatInr(mat.unitRate)})",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                modifier = Modifier.heightIn(min = 34.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Estimate Items (${lines.size})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedButton(
                            onClick = {
                                lines.add(MaterialCalculatorLine(name = "Custom Material", qty = 1.0, unitRate = 0.0))
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.heightIn(min = 32.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Custom Item", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (lines.isEmpty()) {
                        val emptyEstBg = MaterialTheme.colorScheme.surfaceVariant
                            .copy(alpha = 0.45f)
                            .compositeOver(MaterialTheme.colorScheme.surface)
                        Surface(
                            color = emptyEstBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Tap any catalog material chip above or tap \"Custom Item\" to calculate a quick estimate.",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        lines.forEachIndexed { idx, line ->
                            val linkedCatalog = remember(catalogMaterials, line.materialId, line.name) {
                                catalogMaterials.firstOrNull {
                                    (line.materialId.isNotBlank() && it.id == line.materialId) ||
                                        (line.name.isNotBlank() && it.name.equals(line.name, ignoreCase = true))
                                }
                            }
                            val effectiveCategory = line.category.ifBlank { linkedCatalog?.category.orEmpty() }
                            val lineSizeKind = remember(line.name, effectiveCategory) {
                                inferMaterialSizeKind(line.name, effectiveCategory)
                            }
                            val lineSizeOptions: List<Pair<String, Double?>> = remember(linkedCatalog, lineSizeKind, screwSizes, nutBoltSizes) {
                                when (lineSizeKind) {
                                    MaterialSizeKind.LOCK_NO_SIZE -> emptyList()
                                    MaterialSizeKind.SCREW_INCHES -> {
                                        val catEntries = linkedCatalog?.sizeRates?.entries
                                            ?.filter { isSizeAllowedForKind(it.key, lineSizeKind) }
                                            ?.map { it.key to it.value }
                                            .orEmpty()
                                        catEntries.ifEmpty { screwSizes.map { it to null } }
                                    }
                                    MaterialSizeKind.NUT_BOLT_WASHER_NO -> {
                                        val catEntries = linkedCatalog?.sizeRates?.entries
                                            ?.filter { isSizeAllowedForKind(it.key, lineSizeKind) }
                                            ?.map { it.key to it.value }
                                            .orEmpty()
                                        catEntries.ifEmpty { nutBoltSizes.map { it to null } }
                                    }
                                    MaterialSizeKind.CUSTOM -> {
                                        linkedCatalog?.sizeRates?.entries?.map { it.key to it.value }.orEmpty()
                                    }
                                }
                            }

                            val lineBg = MaterialTheme.colorScheme.surfaceVariant
                                .copy(alpha = 0.35f)
                                .compositeOver(MaterialTheme.colorScheme.surface)
                            Surface(
                                color = lineBg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(9.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            MaterialHardwareVectorBadge(
                                                name = line.name,
                                                category = effectiveCategory,
                                                modifier = Modifier.size(28.dp)
                                            )
                                            Text(
                                                text = "#${idx + 1} • Subtotal: ${formatInr(line.lineAmount)}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = { lines.removeAt(idx) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Remove line",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        WorkshopTextField(
                                            value = line.name,
                                            onValueChange = { nextName ->
                                                val nextKind = inferMaterialSizeKind(nextName, effectiveCategory)
                                                lines[idx] = line.copy(
                                                    name = nextName,
                                                    sizeVariant = if (nextKind == MaterialSizeKind.LOCK_NO_SIZE) "" else line.sizeVariant
                                                )
                                            },
                                            label = "Item",
                                            modifier = Modifier.weight(1.3f)
                                        )
                                        if (lineSizeKind != MaterialSizeKind.LOCK_NO_SIZE) {
                                            WorkshopTextField(
                                                value = line.sizeVariant,
                                                onValueChange = { lines[idx] = line.copy(sizeVariant = it) },
                                                label = when (lineSizeKind) {
                                                    MaterialSizeKind.SCREW_INCHES -> "Inch"
                                                    MaterialSizeKind.NUT_BOLT_WASHER_NO -> "No."
                                                    else -> "Size"
                                                },
                                                showClearButton = true,
                                                modifier = Modifier.weight(0.75f)
                                            )
                                        }
                                    }
                                    if (lineSizeOptions.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            lineSizeOptions.forEach { (sz, rt) ->
                                                val isSel = line.sizeVariant.equals(sz, ignoreCase = true)
                                                FilterChip(
                                                    selected = isSel,
                                                    onClick = {
                                                        val resolvedRate = rt ?: linkedCatalog?.rateForSize(sz) ?: line.unitRate
                                                        lines[idx] = line.copy(
                                                            sizeVariant = sz,
                                                            unitRate = resolvedRate
                                                        )
                                                    },
                                                    label = {
                                                        Text(
                                                            text = if (rt != null) "$sz (${formatInr(rt)})" else sz,
                                                            fontSize = 10.5.sp
                                                        )
                                                    },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = WorkshopYellow,
                                                        selectedLabelColor = WorkshopBlack
                                                    ),
                                                    modifier = Modifier.heightIn(min = 28.dp)
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = {
                                                lines[idx] = line.copy(qty = (line.qty - 1.0).coerceAtLeast(0.0))
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = "Decrease qty", modifier = Modifier.size(16.dp))
                                        }
                                        DecimalQtyField(
                                            lineKey = "calc_qty_${line.id}",
                                            qty = line.qty,
                                            onQtyChange = { lines[idx] = line.copy(qty = it) },
                                            modifier = Modifier.weight(0.75f)
                                        )
                                        IconButton(
                                            onClick = {
                                                lines[idx] = line.copy(qty = roundCurrency(line.qty + 1.0))
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Increase qty", modifier = Modifier.size(16.dp))
                                        }
                                        RupeeAmountField(
                                            lineKey = "calc_rate_${line.id}",
                                            amount = line.unitRate,
                                            label = "Rate",
                                            onAmountChange = { lines[idx] = line.copy(unitRate = it) },
                                            showClearButton = false,
                                            modifier = Modifier.weight(1.1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RupeeAmountField(
                            lineKey = "calc_manual_override_${manualOverride != null}",
                            amount = manualOverride ?: 0.0,
                            label = "Override Final Total (Optional)",
                            onAmountChange = { amt ->
                                manualOverride = if (amt > 0.0) amt else null
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (manualOverride != null) {
                            TextButton(onClick = { manualOverride = null }) {
                                Text("Reset", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Bottom Yellow Summary + Copy / Share
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(WorkshopYellow)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (manualOverride != null) "FINAL ESTIMATE (OVERRIDDEN)" else "TOTAL ESTIMATE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = WorkshopBlack
                            )
                            Text(
                                text = "Calculated: ${formatInr(calculatedTotal)} • ${lines.size} item(s)",
                                fontSize = 11.sp,
                                color = WorkshopBlack
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatInr(finalTotal),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = WorkshopBlack,
                            modifier = Modifier.testTag("calc_final_total")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { lines.clear(); manualOverride = null },
                            border = BorderStroke(1.dp, WorkshopBlack),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = WorkshopBlack),
                            modifier = Modifier.weight(0.75f)
                        ) {
                            Text("Clear", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                copyToClipboardWithToast(
                                    context = context,
                                    haptic = haptic,
                                    label = "Estimate",
                                    value = formatEstimateShareText(),
                                    onNotify = onNotifyMessage
                                )
                            },
                            enabled = lines.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = WorkshopBlack, contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                runCatching {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, formatEstimateShareText())
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Material Estimate"))
                                }
                            },
                            enabled = lines.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = WorkshopRed, contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
