package com.example.domain.calculator

import com.example.model.MaterialItem
import com.example.model.MaterialSizeKind
import com.example.model.RepairOrder
import com.example.model.UNCATEGORIZED_CATEGORY
import com.example.model.VendorCarPurchase
import com.example.model.VendorProfile
import com.example.model.VendorSummary
import java.util.Locale

fun collectAllVendorCategories(
    customCategories: List<String>,
    savedVendors: List<VendorProfile>,
    orders: List<RepairOrder>,
    materials: List<MaterialItem> = emptyList()
): List<String> {
    val seen = LinkedHashSet<String>()
    fun addClean(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isNotEmpty() && seen.none { it.equals(trimmed, ignoreCase = true) }) {
            seen.add(trimmed)
        }
    }
    customCategories.forEach(::addClean)
    savedVendors.forEach { addClean(it.category) }
    materials.forEach { addClean(it.category) }
    orders.forEach { order ->
        order.parts.forEach { part -> addClean(part.vendorCategory) }
        order.materialUsages.forEach { mat -> addClean(mat.category) }
    }
    if (seen.none { it.equals(UNCATEGORIZED_CATEGORY, ignoreCase = true) }) {
        seen.add(UNCATEGORIZED_CATEGORY)
    }
    return seen.toList()
}

private val NO_TOKEN_REGEX = Regex("\\bno\\b|no\\.")
private val INCH_TOKEN_REGEX = Regex("\\binch(es)?\\b|\\bin\\b|\"")
private val LOCK_WORD_REGEX = Regex("\\blocks?\\b")

fun inferMaterialSizeKind(name: String, category: String = ""): MaterialSizeKind {
    val cleanName = name.trim().lowercase(Locale.ROOT)
    val cleanCat = category.trim().lowercase(Locale.ROOT)

    fun checkText(text: String): MaterialSizeKind? {
        if (text.isEmpty()) return null
        if (text.contains("push lock") ||
            text.contains("push-lock") ||
            text.contains("pushlock") ||
            text.contains("padlock") ||
            text.contains("pad lock") ||
            text.contains("pad-lock") ||
            LOCK_WORD_REGEX.containsMatchIn(text)
        ) {
            return MaterialSizeKind.LOCK_NO_SIZE
        }
        if (text.contains("nut") || text.contains("bolt") || text.contains("washer")) {
            return MaterialSizeKind.NUT_BOLT_WASHER_NO
        }
        if (text.contains("screw")) {
            return MaterialSizeKind.SCREW_INCHES
        }
        return null
    }

    return checkText(cleanName) ?: checkText(cleanCat) ?: MaterialSizeKind.CUSTOM
}

fun isSizeAllowedForKind(size: String, kind: MaterialSizeKind): Boolean {
    val clean = size.trim().lowercase(Locale.ROOT)
    if (clean.isEmpty()) return false
    return when (kind) {
        MaterialSizeKind.LOCK_NO_SIZE -> false
        MaterialSizeKind.SCREW_INCHES -> {
            !NO_TOKEN_REGEX.containsMatchIn(clean) && !clean.equals("oem trim", ignoreCase = true)
        }
        MaterialSizeKind.NUT_BOLT_WASHER_NO -> {
            !INCH_TOKEN_REGEX.containsMatchIn(clean) && !clean.equals("oem trim", ignoreCase = true)
        }
        MaterialSizeKind.CUSTOM -> true
    }
}

fun sanitizeMaterialForSizeKind(item: MaterialItem): MaterialItem {
    val kind = inferMaterialSizeKind(item.name, item.category)
    return when (kind) {
        MaterialSizeKind.LOCK_NO_SIZE -> item.copy(
            sizeVariant = "",
            sizeRates = emptyMap()
        )
        MaterialSizeKind.SCREW_INCHES,
        MaterialSizeKind.NUT_BOLT_WASHER_NO -> {
            val filteredRates = item.sizeRates.entries
                .filter { (k, _) -> isSizeAllowedForKind(k, kind) }
                .associate { (k, v) -> k.trim() to roundCurrency(v.coerceAtLeast(0.0)) }
            val validDefaultSize = item.sizeVariant.trim().takeIf { isSizeAllowedForKind(it, kind) }
                ?: filteredRates.keys.firstOrNull().orEmpty()
            item.copy(
                sizeVariant = validDefaultSize,
                sizeRates = filteredRates
            )
        }
        MaterialSizeKind.CUSTOM -> item
    }
}

fun buildDefaultWorkshopMaterials(userId: String = ""): List<MaterialItem> {
    val now = System.currentTimeMillis()
    return listOf(
        MaterialItem(
            id = "mat-default-gypsum-screws",
            userId = userId,
            name = "Gypsum Screws",
            category = "Fasteners & Screws",
            sizeVariant = "1 inch",
            unitRate = 2.0,
            sizeRates = linkedMapOf(
                "1 inch" to 2.0,
                "1.5 inch" to 3.0,
                "2 inch" to 4.0,
                "2.5 inch" to 5.0
            ),
            stockQty = 200.0,
            lowStockThreshold = 50.0,
            notes = "Different prices per inch: 1\", 1.5\", 2\", 2.5\"",
            createdAtMillis = now,
            updatedAtMillis = now
        ),
        MaterialItem(
            id = "mat-default-10no-nut-bolts",
            userId = userId,
            name = "10-Number Nut Bolts",
            category = "Fasteners & Screws",
            sizeVariant = "10 No.",
            unitRate = 5.0,
            sizeRates = linkedMapOf(
                "8 No." to 4.0,
                "10 No." to 5.0,
                "12 No." to 8.0
            ),
            stockQty = 150.0,
            lowStockThreshold = 50.0,
            notes = "Nut & bolt set priced by No. size (8 No., 10 No., 12 No.)",
            createdAtMillis = now - 1,
            updatedAtMillis = now - 1
        ),
        MaterialItem(
            id = "mat-default-10no-washers",
            userId = userId,
            name = "10-Number Washers",
            category = "Fasteners & Screws",
            sizeVariant = "10 No.",
            unitRate = 2.0,
            sizeRates = linkedMapOf(
                "8 No." to 1.5,
                "10 No." to 2.0,
                "12 No." to 3.0
            ),
            stockQty = 200.0,
            lowStockThreshold = 50.0,
            notes = "Flat washer priced by No. size",
            createdAtMillis = now - 2,
            updatedAtMillis = now - 2
        ),
        MaterialItem(
            id = "mat-default-maruti-push-locks",
            userId = userId,
            name = "Maruti Suzuki Padlocks & Push Locks",
            category = "Locks & Clips",
            sizeVariant = "",
            unitRate = 15.0,
            sizeRates = emptyMap(),
            stockQty = 120.0,
            lowStockThreshold = 50.0,
            notes = "Bumper, fender & door trim clips (per piece)",
            createdAtMillis = now - 3,
            updatedAtMillis = now - 3
        ),
        MaterialItem(
            id = "mat-default-mahindra-push-locks",
            userId = userId,
            name = "Mahindra Padlocks & Push Locks",
            category = "Locks & Clips",
            sizeVariant = "",
            unitRate = 20.0,
            sizeRates = emptyMap(),
            stockQty = 120.0,
            lowStockThreshold = 50.0,
            notes = "SUV bumper, cladding & trim locks (per piece)",
            createdAtMillis = now - 4,
            updatedAtMillis = now - 4
        )
    )
}

fun reassignCategoryInMaterial(item: MaterialItem, deletedCategory: String): MaterialItem? {
    return if (item.category.trim().equals(deletedCategory.trim(), ignoreCase = true)) {
        item.copy(category = UNCATEGORIZED_CATEGORY, updatedAtMillis = System.currentTimeMillis())
    } else null
}

fun renameCategoryInMaterial(
    item: MaterialItem,
    oldCategory: String,
    newCategory: String
): MaterialItem? {
    val cleanNew = newCategory.trim()
    if (cleanNew.isEmpty()) return null
    return if (item.category.trim().equals(oldCategory.trim(), ignoreCase = true) &&
        !item.category.trim().equals(cleanNew, ignoreCase = false)
    ) {
        item.copy(category = cleanNew, updatedAtMillis = System.currentTimeMillis())
    } else null
}

fun reassignCategoryInOrder(order: RepairOrder, deletedCategory: String): RepairOrder? {
    var changed = false
    val updatedParts = order.parts.map { p ->
        if (p.vendorCategory.trim().equals(deletedCategory.trim(), ignoreCase = true)) {
            changed = true
            p.copy(vendorCategory = UNCATEGORIZED_CATEGORY)
        } else p
    }
    val updatedMaterials = order.materialUsages.map { m ->
        if (m.category.trim().equals(deletedCategory.trim(), ignoreCase = true)) {
            changed = true
            m.copy(category = UNCATEGORIZED_CATEGORY)
        } else m
    }
    return if (changed) {
        order.copy(
            parts = updatedParts,
            materialUsages = updatedMaterials,
            updatedAtMillis = System.currentTimeMillis()
        )
    } else null
}

fun renameCategoryInOrder(
    order: RepairOrder,
    oldCategory: String,
    newCategory: String
): RepairOrder? {
    val cleanOld = oldCategory.trim()
    val cleanNew = newCategory.trim()
    if (cleanOld.isEmpty() || cleanNew.isEmpty()) return null
    var changed = false
    val updatedParts = order.parts.map { p ->
        if (p.vendorCategory.trim().equals(cleanOld, ignoreCase = true) &&
            !p.vendorCategory.trim().equals(cleanNew, ignoreCase = false)
        ) {
            changed = true
            p.copy(vendorCategory = cleanNew)
        } else p
    }
    val updatedMaterials = order.materialUsages.map { m ->
        if (m.category.trim().equals(cleanOld, ignoreCase = true) &&
            !m.category.trim().equals(cleanNew, ignoreCase = false)
        ) {
            changed = true
            m.copy(category = cleanNew)
        } else m
    }
    return if (changed) {
        order.copy(
            parts = updatedParts,
            materialUsages = updatedMaterials,
            updatedAtMillis = System.currentTimeMillis()
        )
    } else null
}

fun renameSizeInMaterial(
    item: MaterialItem,
    kind: MaterialSizeKind,
    oldSize: String,
    newSize: String
): MaterialItem? {
    val cleanOld = oldSize.trim()
    val cleanNew = newSize.trim()
    if (cleanOld.isEmpty() || cleanNew.isEmpty()) return null
    if (inferMaterialSizeKind(item.name, item.category) != kind) return null
    var changed = false
    val nextVariant = if (item.sizeVariant.trim().equals(cleanOld, ignoreCase = true)) {
        changed = true
        cleanNew
    } else item.sizeVariant

    val nextRates = LinkedHashMap<String, Double>()
    item.sizeRates.forEach { (k, v) ->
        if (k.trim().equals(cleanOld, ignoreCase = true)) {
            changed = true
            if (!nextRates.containsKey(cleanNew)) {
                nextRates[cleanNew] = v
            }
        } else {
            nextRates[k] = v
        }
    }
    return if (changed) {
        item.copy(
            sizeVariant = nextVariant,
            sizeRates = nextRates,
            updatedAtMillis = System.currentTimeMillis()
        )
    } else null
}

fun buildVendorSummaries(
    orders: List<RepairOrder>,
    savedVendors: List<VendorProfile>,
    deletedVendorKeys: List<String> = emptyList()
): List<VendorSummary> {
    data class MutableBucket(
        var displayName: String,
        var phone: String,
        val purchases: MutableList<VendorCarPurchase> = mutableListOf()
    )

    val deletedSet = deletedVendorKeys
        .map { it.trim().lowercase(Locale.ROOT) }
        .filter { it.isNotEmpty() }
        .toSet()

    val buckets = LinkedHashMap<String, MutableBucket>()

    for (v in savedVendors) {
        val trimmed = v.name.trim()
        if (trimmed.isNotEmpty()) {
            val key = trimmed.lowercase(Locale.ROOT)
            if (key !in deletedSet) {
                buckets[key] = MutableBucket(
                    displayName = trimmed,
                    phone = v.phone.trim()
                )
            }
        }
    }

    for (order in orders.sortedByDescending { it.createdAtMillis }) {
        for (part in order.parts) {
            val rawName = part.vendorName.trim()
            if (rawName.isEmpty()) continue
            val key = rawName.lowercase(Locale.ROOT)
            if (key in deletedSet) continue
            val bucket = buckets.getOrPut(key) {
                MutableBucket(
                    displayName = rawName,
                    phone = ""
                )
            }
            bucket.purchases.add(
                VendorCarPurchase(
                    orderId = order.id,
                    orderNo = order.orderNo.ifBlank { "RO" },
                    vehicleRegNo = order.vehicleRegNo.ifBlank { "No Reg. No." },
                    carModel = order.carModel,
                    customerName = order.customerName,
                    date = order.date,
                    partName = part.partName.ifBlank { "Unnamed Part" },
                    qty = part.qty.coerceAtLeast(0.0),
                    rate = part.rate.coerceAtLeast(0.0),
                    amount = part.lineAmount.coerceAtLeast(0.0),
                    status = part.status,
                    vendorCategory = part.vendorCategory,
                    suppliedBy = part.suppliedBy
                )
            )
        }
    }

    return buckets.values.map { b ->
        val carKeys = b.purchases.map {
            val reg = it.vehicleRegNo.trim().lowercase(Locale.ROOT)
            if (reg.isNotEmpty() && reg != "no reg. no.") reg else it.orderId
        }.toSet()

        VendorSummary(
            vendorName = b.displayName,
            primaryCategory = "",
            phone = b.phone,
            totalAmount = b.purchases.sumOf { it.amount },
            totalQty = b.purchases.sumOf { it.qty },
            partCount = b.purchases.size,
            carCount = carKeys.size,
            purchases = b.purchases
        )
    }.sortedWith(
        compareByDescending<VendorSummary> { it.totalAmount }
            .thenByDescending { it.partCount }
            .thenBy { it.vendorName.lowercase(Locale.ROOT) }
    )
}
