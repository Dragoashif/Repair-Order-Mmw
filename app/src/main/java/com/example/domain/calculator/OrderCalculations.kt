package com.example.domain.calculator

import androidx.compose.runtime.Immutable
import com.example.model.FollowUpStatus
import com.example.model.JobType
import com.example.model.MaterialStage
import com.example.model.OrderMaterialUsage
import com.example.model.OrderTotals
import com.example.model.PaymentStatus
import com.example.model.RepairOrder
import com.example.model.TaskProgressStatus
import com.example.model.TaskProgressSummary
import com.example.model.WorkStatus
import com.example.model.WorkType
import java.util.Locale
import kotlin.math.abs

fun calculateOrderTotals(order: RepairOrder): OrderTotals {
    var denting = 0.0
    var painting = 0.0
    var mechanical = 0.0
    var wiring = 0.0
    var interior = 0.0
    var exterior = 0.0
    var other = 0.0

    for (line in order.workLines) {
        val amt = roundCurrency(line.amount.coerceAtLeast(0.0))
        when (WorkType.fromLabel(line.type)) {
            WorkType.DENTING -> denting += amt
            WorkType.PAINTING -> painting += amt
            WorkType.MECHANICAL -> mechanical += amt
            WorkType.WIRING -> wiring += amt
            WorkType.INTERIOR -> interior += amt
            WorkType.EXTERIOR -> exterior += amt
            WorkType.OTHER, WorkType.NONE -> other += amt
        }
    }

    denting = roundCurrency(denting)
    painting = roundCurrency(painting)
    mechanical = roundCurrency(mechanical)
    wiring = roundCurrency(wiring)
    interior = roundCurrency(interior)
    exterior = roundCurrency(exterior)
    other = roundCurrency(other)

    val additionalWork = roundCurrency(
        order.additionalWorkLines.sumOf { roundCurrency(it.amount.coerceAtLeast(0.0)) }
    )
    val partsBilled = roundCurrency(
        order.parts
            .filter { !it.isCustomerSupplied }
            .sumOf { roundCurrency(it.qty.coerceAtLeast(0.0) * it.rate.coerceAtLeast(0.0)) }
    )

    val itemizedSubtotal = roundCurrency(
        denting + painting + mechanical + wiring + interior + exterior + other +
            additionalWork + partsBilled
    )
    val agreedPackageAmount = roundCurrency(order.lumpSumAmount.coerceAtLeast(0.0))
    val packageAdjustment = if (order.isLumpSumDeal) {
        roundCurrency(agreedPackageAmount - itemizedSubtotal)
    } else {
        0.0
    }
    val baseRepairCost = if (order.isLumpSumDeal) agreedPackageAmount else itemizedSubtotal
    val materialsCost = roundCurrency(
        order.materialUsages.sumOf { it.effectiveAmount }
    )
    val totalWithMaterials = roundCurrency(baseRepairCost + materialsCost)
    val totalAmount = if (order.includeMaterialsInReceipt) totalWithMaterials else baseRepairCost
    val totalReceived = roundCurrency(
        order.payments.sumOf { roundCurrency(it.amount.coerceAtLeast(0.0)) }
    )
    val balanceDue = roundCurrency(totalAmount - totalReceived)

    val paymentStatus = when {
        totalReceived <= 0.004 -> PaymentStatus.UNPAID
        totalAmount > 0.004 && totalReceived >= totalAmount - 0.004 -> PaymentStatus.PAID
        totalAmount <= 0.004 && totalReceived > 0.004 -> PaymentStatus.PAID
        else -> PaymentStatus.PART_PAID
    }

    return OrderTotals(
        denting = denting,
        painting = painting,
        mechanical = mechanical,
        wiring = wiring,
        interior = interior,
        exterior = exterior,
        other = other,
        additionalWork = additionalWork,
        partsBilled = partsBilled,
        baseRepairCost = baseRepairCost,
        materialsCost = materialsCost,
        totalWithMaterials = totalWithMaterials,
        totalAmount = totalAmount,
        totalReceived = totalReceived,
        balanceDue = balanceDue,
        paymentStatus = paymentStatus,
        itemizedSubtotal = itemizedSubtotal,
        packageAdjustment = packageAdjustment
    )
}

fun calculateTaskProgress(order: RepairOrder): TaskProgressSummary {
    var pending = 0
    var inProgress = 0
    var completed = 0

    for (line in order.workLines) {
        val hasContent = line.description.isNotBlank() || line.type.isNotBlank() || line.amount > 0.0
        if (!hasContent) continue
        when (TaskProgressStatus.fromLabel(line.taskStatus)) {
            TaskProgressStatus.PENDING -> pending++
            TaskProgressStatus.IN_PROGRESS -> inProgress++
            TaskProgressStatus.COMPLETED -> completed++
        }
    }
    for (extra in order.additionalWorkLines) {
        val hasContent = extra.description.isNotBlank() || extra.amount > 0.0
        if (!hasContent) continue
        when (TaskProgressStatus.fromLabel(extra.taskStatus)) {
            TaskProgressStatus.PENDING -> pending++
            TaskProgressStatus.IN_PROGRESS -> inProgress++
            TaskProgressStatus.COMPLETED -> completed++
        }
    }
    return TaskProgressSummary(
        pending = pending,
        inProgress = inProgress,
        completed = completed
    )
}

fun needsCustomerFollowUp(
    order: RepairOrder,
    totals: OrderTotals? = null
): Boolean {
    val fStatus = FollowUpStatus.fromLabel(order.followUpStatus)
    if (fStatus != FollowUpStatus.NONE && fStatus != FollowUpStatus.COMPLETED) return true
    if (order.followUpDate.isNotBlank() && fStatus != FollowUpStatus.COMPLETED) return true
    val resolvedTotals = totals ?: calculateOrderTotals(order)
    val work = WorkStatus.fromLabel(order.workStatus)
    return (work == WorkStatus.ESTIMATE_GIVEN || work == WorkStatus.READY) ||
        (resolvedTotals.balanceDue > 0.004 && work == WorkStatus.DELIVERED)
}

fun sortOrdersWithManualPins(orders: List<RepairOrder>): List<RepairOrder> =
    orders.sortedWith(
        compareByDescending<RepairOrder> { it.pinned }
            .thenByDescending { it.createdAtMillis }
    )

fun isFollowUpScheduledToday(
    order: RepairOrder,
    today: String = todayDateString()
): Boolean {
    val fStatus = FollowUpStatus.fromLabel(order.followUpStatus)
    return order.followUpDate.trim() == today && fStatus != FollowUpStatus.COMPLETED
}

fun RepairOrder.isInsuranceClaim(): Boolean =
    JobType.fromLabel(jobType) == JobType.INSURANCE

fun RepairOrder.matchesSearchQuery(query: String): Boolean {
    val q = query.trim().lowercase(Locale.ROOT)
    if (q.isEmpty()) return true
    return customerName.lowercase(Locale.ROOT).contains(q) ||
        vehicleRegNo.lowercase(Locale.ROOT).contains(q) ||
        phone.lowercase(Locale.ROOT).contains(q) ||
        orderNo.lowercase(Locale.ROOT).contains(q) ||
        carModel.lowercase(Locale.ROOT).contains(q) ||
        engineNo.lowercase(Locale.ROOT).contains(q) ||
        chassisNo.lowercase(Locale.ROOT).contains(q) ||
        claimRefNo.lowercase(Locale.ROOT).contains(q) ||
        insuranceCompany.lowercase(Locale.ROOT).contains(q) ||
        policyNumber.lowercase(Locale.ROOT).contains(q) ||
        surveyorName.lowercase(Locale.ROOT).contains(q) ||
        surveyorPhone.lowercase(Locale.ROOT).contains(q) ||
        surveyStage.lowercase(Locale.ROOT).contains(q) ||
        policyType.lowercase(Locale.ROOT).contains(q) ||
        followUpNotes.lowercase(Locale.ROOT).contains(q) ||
        followUpStatus.lowercase(Locale.ROOT).contains(q)
}

/**
 * Computes stock deduction deltas keyed by catalog `materialId`.
 * Positive value => deduct from stock; negative value => restore back to stock.
 */
fun computeMaterialStockDeltas(
    previousOrder: RepairOrder?,
    updatedOrder: RepairOrder?
): Map<String, Double> {
    val prevMap = LinkedHashMap<String, Double>()
    previousOrder?.materialUsages.orEmpty().forEach { usage ->
        val id = usage.materialId.trim()
        if (id.isNotEmpty() && usage.qty > 0.0) {
            prevMap[id] = roundCurrency((prevMap[id] ?: 0.0) + usage.qty)
        }
    }
    val nextMap = LinkedHashMap<String, Double>()
    updatedOrder?.materialUsages.orEmpty().forEach { usage ->
        val id = usage.materialId.trim()
        if (id.isNotEmpty() && usage.qty > 0.0) {
            nextMap[id] = roundCurrency((nextMap[id] ?: 0.0) + usage.qty)
        }
    }
    val allIds = prevMap.keys + nextMap.keys
    val deltas = LinkedHashMap<String, Double>()
    for (id in allIds) {
        val delta = roundCurrency((nextMap[id] ?: 0.0) - (prevMap[id] ?: 0.0))
        if (abs(delta) > 0.0001) {
            deltas[id] = delta
        }
    }
    return deltas
}

@Immutable
data class CumulativeMaterialSummary(
    val key: String,
    val materialName: String,
    val sizeVariant: String,
    val totalQty: Double,
    val arrivalQty: Double,
    val repairQty: Double,
    val totalAmount: Double
)

fun summarizeCumulativeMaterials(usages: List<OrderMaterialUsage>): List<CumulativeMaterialSummary> {
    data class Acc(
        val name: String,
        val size: String,
        var totalQty: Double = 0.0,
        var arrivalQty: Double = 0.0,
        var repairQty: Double = 0.0,
        var totalAmount: Double = 0.0
    )
    val grouped = LinkedHashMap<String, Acc>()
    for (u in usages) {
        if (u.materialName.isBlank() && u.qty <= 0.0 && u.effectiveAmount <= 0.0) continue
        val key = "${u.materialId.ifBlank { u.materialName.trim().lowercase(Locale.ROOT) }}|${u.sizeVariant.trim().lowercase(Locale.ROOT)}"
        val acc = grouped.getOrPut(key) {
            Acc(name = u.materialName.ifBlank { "Unnamed Material" }, size = u.sizeVariant.trim())
        }
        acc.totalQty = roundCurrency(acc.totalQty + u.qty.coerceAtLeast(0.0))
        if (MaterialStage.fromLabel(u.stage) == MaterialStage.ON_ARRIVAL) {
            acc.arrivalQty = roundCurrency(acc.arrivalQty + u.qty.coerceAtLeast(0.0))
        } else {
            acc.repairQty = roundCurrency(acc.repairQty + u.qty.coerceAtLeast(0.0))
        }
        acc.totalAmount = roundCurrency(acc.totalAmount + u.effectiveAmount)
    }
    return grouped.entries.map { (key, a) ->
        CumulativeMaterialSummary(
            key = key,
            materialName = a.name,
            sizeVariant = a.size,
            totalQty = a.totalQty,
            arrivalQty = a.arrivalQty,
            repairQty = a.repairQty,
            totalAmount = a.totalAmount
        )
    }
}
