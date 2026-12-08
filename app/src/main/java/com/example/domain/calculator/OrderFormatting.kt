package com.example.domain.calculator

import com.example.model.JobType
import com.example.model.LumpSumReceiptMode
import com.example.model.OrderTotals
import com.example.model.PolicyType
import com.example.model.RepairOrder
import com.example.model.SurveyStage
import com.example.model.TaskProgressSummary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object WorkshopInfo {
    const val NAME = "Repair Order"
    const val TAGLINE = "Auto Body, Denting & Painting"
    const val GSTIN = "10ICAPM1557C1Z6"
    const val ADDRESS = "Girja Chowk, Purnea, Bihar 854301"
    const val MOBILE = "8797980634"
    const val EMAIL = "mithumallikworkshop@gmail.com"

    val TERMS_COLUMN_LEFT = listOf(
        "1. Full payment is due at the time of delivery.",
        "2. For insurance claims, the customer pays the excess, depreciation, and any items the insurer does not cover.",
        "3. Vehicle is held until all dues are cleared. Vehicles not collected within 3 days of intimation attract daily parking charges.",
        "4. Extra work requested later is recorded under Additional Work and billed separately."
    )

    val TERMS_COLUMN_RIGHT = listOf(
        "5. Paint and body work carries a 6-month workmanship warranty. It does not cover accidents, scratches, stone chips, or misuse.",
        "6. Slight shade variation on repainted panels is possible, especially on metallic and pearl colours.",
        "7. Workshop is not liable for pre-existing damage not recorded at intake, or for items left in the vehicle.",
        "8. Disputes are subject to Purnea, Bihar jurisdiction."
    )
}

fun todayDateString(): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
    return sdf.format(Date())
}

fun currentTimeString(): String {
    val sdf = SimpleDateFormat("hh:mm a", Locale.US)
    return sdf.format(Date())
}

fun dateOffsetFromToday(days: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, days)
    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
    return sdf.format(cal.time)
}

fun roundCurrency(amount: Double): Double =
    (amount * 100.0).roundToLong() / 100.0

fun formatInr(amount: Double): String {
    val isNegative = amount < -0.004
    val absVal = abs(amount)
    val totalPaise = (absVal * 100.0).roundToLong()
    val rupees = totalPaise / 100
    val paise = (totalPaise % 100).toInt()

    val formattedRupees = formatIndianGrouping(rupees)
    val prefix = if (isNegative) "-₹" else "₹"
    return if (paise == 0) {
        "$prefix$formattedRupees"
    } else {
        val paiseStr = paise.toString().padStart(2, '0')
        "$prefix$formattedRupees.$paiseStr"
    }
}

fun formatIndianGrouping(number: Long): String {
    val raw = number.toString()
    if (raw.length <= 3) return raw
    val lastThree = raw.takeLast(3)
    val rest = raw.dropLast(3)
    val sb = StringBuilder()
    var count = 0
    for (i in rest.length - 1 downTo 0) {
        sb.append(rest[i])
        count++
        if (count == 2 && i > 0) {
            sb.append(',')
            count = 0
        }
    }
    return sb.reverse().toString() + "," + lastThree
}

fun formatQty(qty: Double): String {
    val rounded = qty.roundToLong()
    return if (abs(qty - rounded.toDouble()) < 0.001) {
        rounded.toString()
    } else {
        String.format(Locale.US, "%.2f", qty)
    }
}

fun formatAmountInput(amount: Double): String {
    if (amount == 0.0) return ""
    val rounded = amount.roundToLong()
    return if (abs(amount - rounded.toDouble()) < 0.001) {
        rounded.toString()
    } else {
        String.format(Locale.US, "%.2f", amount)
    }
}

fun parseAmount(raw: String): Double {
    val cleaned = raw.trim().replace(",", "")
    if (cleaned.isEmpty()) return 0.0
    return cleaned.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
}

/**
 * Normalizes Indian mobile numbers to native 10-digit format without requiring +91.
 */
fun sanitizeIndianPhoneInput(raw: String): String {
    val trimmed = raw.trim()
    val digits = trimmed.filter { it.isDigit() }
    return when {
        trimmed.startsWith("+91") && digits.length >= 12 -> digits.drop(2).take(10)
        digits.length == 12 && digits.startsWith("91") -> digits.drop(2).take(10)
        digits.length == 11 && digits.startsWith("0") -> digits.drop(1).take(10)
        else -> digits.take(10)
    }
}

/**
 * Auto-formats vehicle registration numbers to uppercase without stray spaces.
 */
fun sanitizeVehicleRegInput(raw: String): String =
    raw.uppercase(Locale.ROOT).filter { !it.isWhitespace() }

fun convertAmountToIndianWords(amount: Double): String {
    val roundedRupees = amount.coerceAtLeast(0.0).roundToLong()
    if (roundedRupees == 0L) return "Rupees Zero Only"

    val ones = arrayOf(
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
        "Seventeen", "Eighteen", "Nineteen"
    )
    val tens = arrayOf(
        "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    )

    fun twoDigits(n: Int): String = when {
        n == 0 -> ""
        n < 20 -> ones[n]
        else -> listOf(tens[n / 10], ones[n % 10]).filter { it.isNotEmpty() }.joinToString(" ")
    }

    fun threeDigits(n: Int): String {
        val h = n / 100
        val rem = n % 100
        val parts = mutableListOf<String>()
        if (h > 0) parts.add("${ones[h]} Hundred")
        if (rem > 0) parts.add(twoDigits(rem))
        return parts.joinToString(" ")
    }

    var n = roundedRupees
    val parts = mutableListOf<String>()
    val crore = (n / 10_000_000L).toInt()
    n %= 10_000_000L
    val lakh = (n / 100_000L).toInt()
    n %= 100_000L
    val thousand = (n / 1_000L).toInt()
    val rest = (n % 1_000L).toInt()

    if (crore > 0) parts.add("${twoDigits(crore)} Crore")
    if (lakh > 0) parts.add("${twoDigits(lakh)} Lakh")
    if (thousand > 0) parts.add("${twoDigits(thousand)} Thousand")
    if (rest > 0) parts.add(threeDigits(rest))

    return "Rupees ${parts.joinToString(" ")} Only"
}

fun buildWhatsAppUpdateMessage(
    order: RepairOrder,
    totals: OrderTotals = calculateOrderTotals(order),
    progress: TaskProgressSummary = calculateTaskProgress(order)
): String {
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
        append("*REPAIR ORDER SUMMARY*\n")
        append("Hello ${order.customerName.ifBlank { "Sir/Madam" }},\n")
        append("RO No: *${order.orderNo.ifBlank { "Pending" }}*")
        if (order.vehicleRegNo.isNotBlank()) append(" | Reg: *${order.vehicleRegNo}*")
        if (order.carModel.isNotBlank()) append(" (${order.carModel})")
        append("\nStatus: *${order.workStatus}*")
        if (order.isInsuranceClaim()) {
            append("\nClaim: *${PolicyType.fromLabel(order.policyType).label}*")
            if (order.insuranceCompany.isNotBlank()) append(" (${order.insuranceCompany})")
            if (order.claimRefNo.isNotBlank()) append(" • Claim #: ${order.claimRefNo}")
            append(" • Stage: *${SurveyStage.fromLabel(order.surveyStage).label}*")
        }
        if (progress.total > 0) {
            append("\nProgress: ${progress.completed}/${progress.total} done")
            if (progress.inProgress > 0) append(", ${progress.inProgress} in progress")
        }

        if (order.isLumpSumDeal) {
            val hasItems = activeWork.isNotEmpty() || activeExtra.isNotEmpty() || activeBilledParts.isNotEmpty()
            if (lumpSumMode == LumpSumReceiptMode.COMBINED_PACKAGE) {
                if (hasItems) {
                    append("\n\n*Work & Parts:*")
                    activeWork.forEach { line ->
                        val title = line.description.ifBlank { line.type.ifBlank { "Repair Job" } }
                        append("\n• $title")
                    }
                    activeExtra.forEach { extra ->
                        val title = extra.description.ifBlank { "Additional Work" }
                        append("\n• $title")
                    }
                    activeBilledParts.forEach { part ->
                        val title = part.partName.ifBlank { "Part" }
                        append("\n• $title (${formatQty(part.qty)}x)")
                    }
                }
                append("\n\n*Package Total:* ${formatInr(totals.baseRepairCost)}")
                if (order.includeMaterialsInReceipt && totals.materialsCost > 0.004) {
                    append("\nMaterials: ${formatInr(totals.materialsCost)}")
                    append("\n*Total Bill:* ${formatInr(totals.totalAmount)}")
                }
            } else {
                if (hasItems) {
                    append("\n\n*Work & Parts:*")
                    activeWork.forEach { line ->
                        val title = line.description.ifBlank { line.type.ifBlank { "Repair Job" } }
                        append("\n• $title: ${formatInr(line.amount)}")
                    }
                    activeExtra.forEach { extra ->
                        val title = extra.description.ifBlank { "Additional Work" }
                        append("\n• $title (Extra): ${formatInr(extra.amount)}")
                    }
                    activeBilledParts.forEach { part ->
                        val title = part.partName.ifBlank { "Part" }
                        append("\n• $title (${formatQty(part.qty)}x): ${formatInr(part.lineAmount)}")
                    }
                }
                append("\n\nItemized: ${formatInr(totals.itemizedSubtotal)}")
                val adjLabel = if (totals.packageAdjustment < -0.004) {
                    "Package Discount"
                } else {
                    "Package Adjustment"
                }
                val adjPrefix = if (totals.packageAdjustment > 0.004) "+" else ""
                append("\n$adjLabel: $adjPrefix${formatInr(totals.packageAdjustment)}")
                append("\n*Package Total:* ${formatInr(totals.baseRepairCost)}")
                if (order.includeMaterialsInReceipt && totals.materialsCost > 0.004) {
                    append("\nMaterials: ${formatInr(totals.materialsCost)}")
                    append("\n*Total Bill:* ${formatInr(totals.totalAmount)}")
                }
            }
            append("\nPaid: ${formatInr(totals.totalReceived)} | Balance Due: *${formatInr(totals.balanceDue)}*")
        } else {
            append("\nTotal: ${formatInr(totals.totalAmount)}")
            append(" | Paid: ${formatInr(totals.totalReceived)}")
            append(" | Balance Due: *${formatInr(totals.balanceDue)}*")
        }

        if (order.followUpNotes.isNotBlank()) {
            append("\nNote: ${order.followUpNotes.trim()}")
        }
    }
}

fun buildSurveyorWhatsAppMessage(order: RepairOrder): String {
    val totals = calculateOrderTotals(order)
    return buildString {
        append("*${WorkshopInfo.NAME.uppercase()} — INSURANCE CLAIM UPDATE*\n")
        append("Hello ${order.surveyorName.ifBlank { "Sir" }},\n")
        append("RO No: *${order.orderNo.ifBlank { "Pending" }}*")
        if (order.vehicleRegNo.isNotBlank()) append(" | Reg: *${order.vehicleRegNo}*")
        if (order.carModel.isNotBlank()) append(" (${order.carModel})")
        append("\nPolicy Type: *${PolicyType.fromLabel(order.policyType).label}*")
        if (order.insuranceCompany.isNotBlank()) append(" | Insurer: ${order.insuranceCompany}")
        if (order.claimRefNo.isNotBlank()) append("\nClaim No: *${order.claimRefNo}*")
        if (order.policyNumber.isNotBlank()) append(" | Policy No: ${order.policyNumber}")
        append("\nSurvey Stage: *${SurveyStage.fromLabel(order.surveyStage).label}*")
        append(" | Job Status: ${order.workStatus}")
        append("\nEstimate Total: ${formatInr(totals.totalAmount)}")
    }
}

fun buildOrdersCsv(orders: List<RepairOrder>): String {
    fun csvCell(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    val header = listOf(
        "Order No",
        "Date",
        "Job Type",
        "Policy Type",
        "Insurance Company",
        "Claim No",
        "Policy No",
        "Surveyor",
        "Survey Stage",
        "Work Status",
        "Pinned",
        "Vehicle Reg No",
        "Car Model",
        "Customer Name",
        "Phone",
        "Engine No",
        "Chassis No",
        "Follow-Up Status",
        "Follow-Up Date",
        "Base Repair Cost",
        "Materials Cost",
        "Include Materials In Receipt",
        "Total Amount",
        "Total Received",
        "Balance Due",
        "Payment Status",
        "Work Items",
        "Parts Count"
    ).joinToString(",")

    val rows = orders.map { order ->
        val totals = calculateOrderTotals(order)
        val workSummary = order.workLines
            .filter { it.description.isNotBlank() || it.amount > 0.0 }
            .joinToString(" | ") { "${it.description.ifBlank { it.type }} (${formatInr(it.amount)})" }
        val activeParts = order.parts.count { it.partName.isNotBlank() || it.rate > 0.0 }
        val isIns = order.isInsuranceClaim()

        listOf(
            csvCell(order.orderNo),
            csvCell(order.date),
            csvCell(JobType.fromLabel(order.jobType).label),
            csvCell(if (isIns) PolicyType.fromLabel(order.policyType).label else ""),
            csvCell(if (isIns) order.insuranceCompany else ""),
            csvCell(if (isIns) order.claimRefNo else ""),
            csvCell(if (isIns) order.policyNumber else ""),
            csvCell(if (isIns) order.surveyorName else ""),
            csvCell(if (isIns) SurveyStage.fromLabel(order.surveyStage).label else ""),
            csvCell(order.workStatus),
            csvCell(if (order.pinned) "Yes" else "No"),
            csvCell(order.vehicleRegNo),
            csvCell(order.carModel),
            csvCell(order.customerName),
            csvCell(order.phone),
            csvCell(order.engineNo),
            csvCell(order.chassisNo),
            csvCell(order.followUpStatus),
            csvCell(order.followUpDate),
            csvCell(roundCurrency(totals.baseRepairCost).toString()),
            csvCell(roundCurrency(totals.materialsCost).toString()),
            csvCell(if (order.includeMaterialsInReceipt) "Yes" else "No"),
            csvCell(roundCurrency(totals.totalAmount).toString()),
            csvCell(roundCurrency(totals.totalReceived).toString()),
            csvCell(roundCurrency(totals.balanceDue).toString()),
            csvCell(totals.paymentStatus.label),
            csvCell(workSummary),
            csvCell(activeParts.toString())
        ).joinToString(",")
    }

    return (listOf(header) + rows).joinToString("\n")
}
