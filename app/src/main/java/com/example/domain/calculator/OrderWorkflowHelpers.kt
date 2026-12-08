package com.example.domain.calculator

import androidx.compose.runtime.Immutable
import com.example.model.AdditionalWorkLine
import com.example.model.FollowUpStatus
import com.example.model.JobType
import com.example.model.LumpSumReceiptMode
import com.example.model.MaterialSizeKind
import com.example.model.MaterialStage
import com.example.model.PartLine
import com.example.model.PartStatus
import com.example.model.PaymentLine
import com.example.model.PaymentMode
import com.example.model.PolicyType
import com.example.model.RepairOrder
import com.example.model.SurveyStage
import com.example.model.TaskProgressStatus
import com.example.model.UNCATEGORIZED_CATEGORY
import com.example.model.WorkLine
import com.example.model.WorkStatus
import java.util.Locale
import java.util.UUID

fun generateNextOrderNo(existingOrders: List<RepairOrder>): String {
    var maxNum = 0
    val regex = Regex("^RO-(\\d+)$", RegexOption.IGNORE_CASE)
    for (order in existingOrders) {
        val match = regex.matchEntire(order.orderNo.trim())
        if (match != null) {
            val num = match.groupValues[1].toIntOrNull() ?: 0
            if (num > maxNum) maxNum = num
        }
    }
    return "RO-${maxNum + 1}"
}

fun createBlankOrder(existingOrders: List<RepairOrder>): RepairOrder {
    val today = todayDateString()
    val blankWorkLines = List(5) { WorkLine() }
    val now = System.currentTimeMillis()
    return RepairOrder(
        id = UUID.randomUUID().toString(),
        orderNo = generateNextOrderNo(existingOrders),
        date = today,
        entryDate = today,
        workStatus = WorkStatus.ESTIMATE_GIVEN.label,
        workLines = blankWorkLines,
        additionalWorkLines = emptyList(),
        parts = emptyList(),
        payments = emptyList(),
        createdAtMillis = now,
        updatedAtMillis = now
    )
}

fun RepairOrder.compactForStorage(): RepairOrder {
    val activeWork = workLines.filter {
        it.description.isNotBlank() || it.type.isNotBlank() || it.amount > 0.001
    }.map {
        it.copy(
            description = it.description.trim(),
            type = it.type.trim(),
            amount = roundCurrency(it.amount.coerceAtLeast(0.0))
        )
    }
    val activeExtra = additionalWorkLines.filter {
        it.description.isNotBlank() || it.amount > 0.001 || it.dateAdded.isNotBlank()
    }.map {
        it.copy(
            description = it.description.trim(),
            dateAdded = it.dateAdded.trim(),
            amount = roundCurrency(it.amount.coerceAtLeast(0.0))
        )
    }
    val activeParts = parts.filter {
        it.partName.isNotBlank() || it.rate > 0.001 || it.vendorName.isNotBlank()
    }.map {
        it.copy(
            partName = it.partName.trim(),
            qty = roundCurrency(it.qty.coerceAtLeast(0.0)),
            rate = roundCurrency(it.rate.coerceAtLeast(0.0)),
            vendorName = it.vendorName.trim(),
            vendorCategory = it.vendorCategory.trim()
        )
    }
    val activePayments = payments.filter {
        it.amount > 0.001 || it.reference.isNotBlank() || it.receivedBy.isNotBlank()
    }.map {
        it.copy(
            mode = PaymentMode.fromLabel(it.mode).label,
            reference = it.reference.trim(),
            receivedBy = it.receivedBy.trim(),
            amount = roundCurrency(it.amount.coerceAtLeast(0.0)),
            timestamp = it.timestamp.trim()
        )
    }
    val activeMaterials = materialUsages.filter {
        it.materialName.isNotBlank() || it.qty > 0.001 || it.unitRate > 0.001 || (it.overrideTotalAmount ?: 0.0) > 0.001
    }.map {
        val kind = inferMaterialSizeKind(it.materialName, it.category)
        val trimmedSize = it.sizeVariant.trim()
        val sanitizedSize = when {
            kind == MaterialSizeKind.LOCK_NO_SIZE -> ""
            trimmedSize.isEmpty() -> ""
            isSizeAllowedForKind(trimmedSize, kind) -> trimmedSize
            else -> ""
        }
        it.copy(
            materialName = it.materialName.trim(),
            category = it.category.trim().ifBlank { UNCATEGORIZED_CATEGORY },
            sizeVariant = sanitizedSize,
            stage = MaterialStage.fromLabel(it.stage).label,
            qty = roundCurrency(it.qty.coerceAtLeast(0.0)),
            unitRate = roundCurrency(it.unitRate.coerceAtLeast(0.0)),
            overrideTotalAmount = it.overrideTotalAmount?.let { ov -> roundCurrency(ov.coerceAtLeast(0.0)) }
        )
    }
    val normalizedPhone = sanitizeIndianPhoneInput(phone).ifBlank { phone.trim() }
    val normalizedSurveyorPhone = sanitizeIndianPhoneInput(surveyorPhone).ifBlank { surveyorPhone.trim() }
    return copy(
        orderNo = orderNo.trim().uppercase(Locale.ROOT),
        date = date.trim(),
        customerName = customerName.trim(),
        phone = normalizedPhone,
        address = address.trim(),
        vehicleRegNo = sanitizeVehicleRegInput(vehicleRegNo),
        claimRefNo = claimRefNo.trim().uppercase(Locale.ROOT),
        chassisNo = sanitizeVehicleRegInput(chassisNo),
        engineNo = sanitizeVehicleRegInput(engineNo),
        carModel = carModel.trim(),
        colour = colour.trim(),
        kmsDriven = kmsDriven.filter { it.isDigit() },
        entryDate = entryDate.trim(),
        exitDate = exitDate.trim(),
        followUpNotes = followUpNotes.trim(),
        jobType = JobType.fromLabel(jobType).label,
        policyType = PolicyType.fromLabel(policyType).label,
        insuranceCompany = insuranceCompany.trim(),
        policyNumber = policyNumber.trim().uppercase(Locale.ROOT),
        policyExpiryDate = policyExpiryDate.trim(),
        surveyorName = surveyorName.trim(),
        surveyorPhone = normalizedSurveyorPhone,
        surveyStage = SurveyStage.fromLabel(surveyStage).label,
        workLines = activeWork,
        additionalWorkLines = activeExtra,
        parts = activeParts,
        materialUsages = activeMaterials,
        isLumpSumDeal = isLumpSumDeal,
        lumpSumAmount = roundCurrency(lumpSumAmount.coerceAtLeast(0.0)),
        lumpSumReceiptMode = LumpSumReceiptMode.fromValue(lumpSumReceiptMode).name,
        payments = activePayments
    )
}

fun RepairOrder.isLogicallyModifiedComparedTo(baseline: RepairOrder): Boolean {
    val a = this.compactForStorage().copy(
        updatedAtMillis = 0L,
        createdAtMillis = 0L,
        createdAt = null,
        updatedAt = null
    )
    val b = baseline.compactForStorage().copy(
        updatedAtMillis = 0L,
        createdAtMillis = 0L,
        createdAt = null,
        updatedAt = null
    )
    return a != b
}

@Immutable
data class VehicleAutoFillMatch(
    val vehicleRegNo: String,
    val customerName: String,
    val phone: String,
    val carModel: String,
    val colour: String,
    val engineNo: String,
    val chassisNo: String,
    val pastOrderCount: Int
)

fun findVehicleMatch(
    regNo: String,
    existingOrders: List<RepairOrder>,
    excludeOrderId: String = ""
): VehicleAutoFillMatch? {
    val key = sanitizeVehicleRegInput(regNo).replace("-", "")
    if (key.length < 4) return null
    val matches = existingOrders
        .filter { ord ->
            ord.id != excludeOrderId &&
                sanitizeVehicleRegInput(ord.vehicleRegNo).replace("-", "") == key
        }
        .sortedByDescending { it.createdAtMillis }
    if (matches.isEmpty()) return null
    val latest = matches.first()
    return VehicleAutoFillMatch(
        vehicleRegNo = latest.vehicleRegNo,
        customerName = matches.firstOrNull { it.customerName.isNotBlank() }?.customerName.orEmpty(),
        phone = matches.firstOrNull { it.phone.isNotBlank() }?.phone.orEmpty(),
        carModel = matches.firstOrNull { it.carModel.isNotBlank() }?.carModel.orEmpty(),
        colour = matches.firstOrNull { it.colour.isNotBlank() }?.colour.orEmpty(),
        engineNo = matches.firstOrNull { it.engineNo.isNotBlank() }?.engineNo.orEmpty(),
        chassisNo = matches.firstOrNull { it.chassisNo.isNotBlank() }?.chassisNo.orEmpty(),
        pastOrderCount = matches.size
    )
}

fun duplicateWorkLine(source: WorkLine): WorkLine =
    source.copy(id = UUID.randomUUID().toString())

fun duplicateAdditionalWorkLine(source: AdditionalWorkLine): AdditionalWorkLine =
    source.copy(id = UUID.randomUUID().toString())

fun duplicatePartLine(source: PartLine): PartLine =
    source.copy(id = UUID.randomUUID().toString())

fun createDuplicateOrderDraft(
    source: RepairOrder,
    existingOrders: List<RepairOrder>
): RepairOrder {
    val today = todayDateString()
    val now = System.currentTimeMillis()
    val clonedWork = source.workLines
        .filter { it.description.isNotBlank() || it.type.isNotBlank() || it.amount > 0.0 }
        .map { it.copy(id = UUID.randomUUID().toString(), taskStatus = TaskProgressStatus.PENDING.label) }
        .ifEmpty { List(5) { WorkLine() } }
    val clonedExtra = source.additionalWorkLines
        .filter { it.description.isNotBlank() || it.amount > 0.0 }
        .map {
            it.copy(
                id = UUID.randomUUID().toString(),
                dateAdded = today,
                taskStatus = TaskProgressStatus.PENDING.label
            )
        }
    val clonedParts = source.parts
        .filter { it.partName.isNotBlank() || it.rate > 0.0 || it.vendorName.isNotBlank() }
        .map { it.copy(id = UUID.randomUUID().toString(), status = PartStatus.TO_ORDER.label) }

    val clonedMaterials = source.materialUsages
        .filter { it.materialName.isNotBlank() || it.qty > 0.0 }
        .map { it.copy(id = UUID.randomUUID().toString()) }

    return source.copy(
        id = UUID.randomUUID().toString(),
        userId = "",
        orderNo = generateNextOrderNo(existingOrders),
        date = today,
        entryDate = today,
        exitDate = "",
        workStatus = WorkStatus.ESTIMATE_GIVEN.label,
        followUpDate = "",
        followUpStatus = FollowUpStatus.NONE.label,
        followUpNotes = "",
        lastContactedDate = "",
        claimRefNo = "",
        surveyStage = SurveyStage.INTIMATED.label,
        workLines = clonedWork,
        additionalWorkLines = clonedExtra,
        parts = clonedParts,
        materialUsages = clonedMaterials,
        includeMaterialsInReceipt = source.includeMaterialsInReceipt,
        isLumpSumDeal = source.isLumpSumDeal,
        lumpSumAmount = roundCurrency(source.lumpSumAmount.coerceAtLeast(0.0)),
        lumpSumReceiptMode = LumpSumReceiptMode.fromValue(source.lumpSumReceiptMode).name,
        payments = emptyList(),
        pinned = false,
        createdAtMillis = now,
        updatedAtMillis = now,
        createdAt = null,
        updatedAt = null
    )
}

fun createSettlementPaymentOrder(
    order: RepairOrder,
    paymentMode: String = PaymentMode.CASH.label,
    receivedBy: String = "Workshop"
): RepairOrder {
    val totals = calculateOrderTotals(order)
    if (totals.balanceDue <= 0.004) return order
    val roundedBalance = roundCurrency(totals.balanceDue)
    val settlement = PaymentLine(
        date = todayDateString(),
        mode = PaymentMode.fromLabel(paymentMode).label,
        reference = "Full Settlement",
        receivedBy = receivedBy.trim(),
        amount = roundedBalance,
        timestamp = currentTimeString()
    )
    return order.copy(
        payments = order.payments + settlement,
        updatedAtMillis = System.currentTimeMillis()
    )
}

@Immutable
data class OrderValidationResult(
    val customerNameError: String? = null,
    val phoneError: String? = null,
    val vehicleRegNoError: String? = null,
    val surveyorPhoneError: String? = null
) {
    val isValid: Boolean
        get() = customerNameError == null &&
            phoneError == null &&
            vehicleRegNoError == null &&
            surveyorPhoneError == null

    val summaryMessage: String
        get() = listOfNotNull(
            customerNameError,
            phoneError,
            vehicleRegNoError,
            surveyorPhoneError
        ).joinToString(" • ")
}

fun validateRequiredOrderFields(order: RepairOrder): OrderValidationResult {
    val nameErr = if (order.customerName.trim().isEmpty()) {
        "Customer Name is required"
    } else null

    val digits = sanitizeIndianPhoneInput(order.phone)
    val phoneErr = if (order.phone.trim().isNotEmpty() && digits.length != 10) {
        "Enter a valid 10-digit Indian mobile number"
    } else null

    val regErr = if (order.vehicleRegNo.trim().isEmpty()) {
        "Vehicle Reg. No. is required"
    } else null

    val surveyorDigits = sanitizeIndianPhoneInput(order.surveyorPhone)
    val surveyorErr = if (order.isInsuranceClaim() &&
        order.surveyorPhone.trim().isNotEmpty() &&
        surveyorDigits.length != 10
    ) {
        "Enter a valid 10-digit surveyor mobile number"
    } else null

    return OrderValidationResult(
        customerNameError = nameErr,
        phoneError = phoneErr,
        vehicleRegNoError = regErr,
        surveyorPhoneError = surveyorErr
    )
}
