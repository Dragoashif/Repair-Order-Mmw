package com.example.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import com.squareup.moshi.JsonClass
import java.util.UUID
import kotlin.math.roundToLong

enum class WorkType(val label: String, val hint: String) {
    NONE("", "Uncategorised job (counted under Other)"),
    DENTING("Denting", "Panel beating, dents & body alignment"),
    PAINTING("Painting", "Primer, colour coat, clearcoat & touch-up"),
    MECHANICAL("Mechanical", "Engine, suspension, brakes & AC repair"),
    WIRING("Wiring", "Battery, lights, sensors & electrical"),
    INTERIOR("Interior", "Seats, dashboard, trims & cabin care"),
    EXTERIOR("Exterior", "Bumpers, glass, mirrors & fittings"),
    OTHER("Other", "General labour, washing & misc jobs");

    companion object {
        fun fromLabel(raw: String?): WorkType =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: NONE

        val dropdownOptions: List<String> = listOf(
            "",
            "Denting",
            "Painting",
            "Mechanical",
            "Wiring",
            "Interior",
            "Exterior",
            "Other"
        )
    }
}

enum class TaskProgressStatus(val label: String) {
    PENDING("Pending"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed");

    companion object {
        fun fromLabel(raw: String?): TaskProgressStatus =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: PENDING

        val options: List<String> = entries.map { it.label }
    }
}

enum class FollowUpStatus(val label: String) {
    NONE("None"),
    PENDING_CALL("Pending Call"),
    ESTIMATE_SENT("Estimate Sent"),
    AWAITING_APPROVAL("Awaiting Approval"),
    READY_FOR_PICKUP("Ready for Pickup"),
    PAYMENT_DUE("Payment Follow-Up"),
    COMPLETED("Completed");

    companion object {
        fun fromLabel(raw: String?): FollowUpStatus =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: NONE

        val options: List<String> = entries.map { it.label }
    }
}

enum class WorkStatus(val label: String) {
    ESTIMATE_GIVEN("Estimate Given"),
    APPROVED("Approved"),
    IN_PROGRESS("In Progress"),
    READY("Ready"),
    DELIVERED("Delivered");

    companion object {
        fun fromLabel(raw: String?): WorkStatus =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: ESTIMATE_GIVEN

        val options: List<String> = entries.map { it.label }
    }
}

enum class PartSuppliedBy(val label: String) {
    WORKSHOP("Workshop"),
    INSURER("Insurer"),
    CUSTOMER("Customer");

    companion object {
        fun fromLabel(raw: String?): PartSuppliedBy =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: WORKSHOP

        val options: List<String> = entries.map { it.label }
    }
}

enum class PartStatus(val label: String) {
    TO_ORDER("To Order"),
    ORDERED("Ordered"),
    RECEIVED("Received"),
    FITTED("Fitted");

    companion object {
        fun fromLabel(raw: String?): PartStatus =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: TO_ORDER

        val options: List<String> = entries.map { it.label }
    }
}

enum class PaymentMode(val label: String) {
    CASH("Cash"),
    UPI("UPI / QR"),
    BANK_TRANSFER("Bank Transfer"),
    CHEQUE("Cheque"),
    CARD("Card");

    companion object {
        fun fromLabel(raw: String?): PaymentMode {
            val cleaned = raw?.trim().orEmpty()
            if (cleaned.equals("UPI", ignoreCase = true) ||
                cleaned.equals("UPI / QR", ignoreCase = true)
            ) {
                return UPI
            }
            return entries.firstOrNull { it.label.equals(cleaned, ignoreCase = true) } ?: CASH
        }

        val options: List<String> = entries.map { it.label }
    }
}

enum class PaymentStatus(val label: String) {
    UNPAID("Unpaid"),
    PART_PAID("Part Paid"),
    PAID("Paid")
}

enum class JobType(val label: String) {
    CASH("Cash / Regular"),
    INSURANCE("Insurance Claim");

    companion object {
        fun fromLabel(raw: String?): JobType =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: CASH

        val options: List<String> = entries.map { it.label }
    }
}

enum class PolicyType(val label: String) {
    CASHLESS("Cashless"),
    NORMAL("Normal");

    companion object {
        fun fromLabel(raw: String?): PolicyType =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: CASHLESS

        val options: List<String> = entries.map { it.label }
    }
}

enum class SurveyStage(val label: String) {
    INTIMATED("Intimated"),
    SURVEY_PENDING("Survey Pending"),
    WORK_APPROVED("Work Approved"),
    REINSPECTION_DONE("Re-Inspection Done"),
    DO_ISSUED("DO / Liability Issued");

    companion object {
        fun fromLabel(raw: String?): SurveyStage =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: INTIMATED

        val options: List<String> = entries.map { it.label }
    }
}

enum class LumpSumReceiptMode(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    COMBINED_PACKAGE(
        label = "Single Total",
        shortLabel = "Single Total",
        description = "Lists work & parts without individual prices"
    ),
    ITEMIZED_WITH_ADJUSTMENT(
        label = "Itemized + Discount",
        shortLabel = "Itemized + Discount",
        description = "Shows item rates + package adjustment"
    );

    companion object {
        fun fromValue(raw: String?): LumpSumReceiptMode {
            val clean = raw?.trim().orEmpty()
            return when {
                clean.equals("Single Package Total", ignoreCase = true) -> COMBINED_PACKAGE
                clean.equals("Itemized + Package Adjustment", ignoreCase = true) ||
                    clean.equals("Itemized + Adjustment", ignoreCase = true) -> ITEMIZED_WITH_ADJUSTMENT
                else -> entries.firstOrNull {
                    it.name.equals(clean, ignoreCase = true) ||
                        it.label.equals(clean, ignoreCase = true) ||
                        it.shortLabel.equals(clean, ignoreCase = true)
                } ?: COMBINED_PACKAGE
            }
        }
    }
}

@Immutable
@Keep
@IgnoreExtraProperties
@JsonClass(generateAdapter = true)
data class WorkLine(
    val id: String = UUID.randomUUID().toString(),
    val description: String = "",
    val type: String = "",
    val amount: Double = 0.0,
    val taskStatus: String = TaskProgressStatus.PENDING.label
)

@Immutable
@Keep
@IgnoreExtraProperties
@JsonClass(generateAdapter = true)
data class AdditionalWorkLine(
    val id: String = UUID.randomUUID().toString(),
    val description: String = "",
    val dateAdded: String = "",
    val amount: Double = 0.0,
    val taskStatus: String = TaskProgressStatus.PENDING.label
)

@Immutable
@Keep
@IgnoreExtraProperties
@JsonClass(generateAdapter = true)
data class PartLine(
    val id: String = UUID.randomUUID().toString(),
    val partName: String = "",
    val qty: Double = 1.0,
    val rate: Double = 0.0,
    val suppliedBy: String = PartSuppliedBy.WORKSHOP.label,
    val status: String = PartStatus.TO_ORDER.label,
    val vendorName: String = "",
    val vendorCategory: String = ""
) {
    val isCustomerSupplied: Boolean
        get() = suppliedBy.equals(PartSuppliedBy.CUSTOMER.label, ignoreCase = true)

    val lineAmount: Double
        get() = ((qty.coerceAtLeast(0.0) * rate.coerceAtLeast(0.0)) * 100.0).roundToLong() / 100.0
}

const val UNCATEGORIZED_CATEGORY = "Uncategorized"

enum class MaterialStage(val label: String, val shortLabel: String) {
    ON_ARRIVAL("On Arrival", "On Arrival"),
    DURING_REPAIR("During Active Repair", "Active Repair");

    companion object {
        fun fromLabel(raw: String?): MaterialStage {
            val clean = raw?.trim().orEmpty()
            return entries.firstOrNull {
                it.label.equals(clean, ignoreCase = true) ||
                    it.shortLabel.equals(clean, ignoreCase = true)
            } ?: DURING_REPAIR
        }

        val options: List<String> = entries.map { it.label }
    }
}

val DEFAULT_VENDOR_CATEGORIES = listOf(
    "Fasteners & Screws",
    "Locks & Clips",
    "Consumables",
    "Body & Panels",
    "Paint & Consumables",
    "Engine & Mechanical",
    "Electrical & Lights",
    "Glass & Trim",
    "Tyres & Battery"
)

enum class MaterialSizeKind(val badgeLabel: String) {
    SCREW_INCHES("Inches"),
    NUT_BOLT_WASHER_NO("No. Size"),
    LOCK_NO_SIZE("Unit Only"),
    CUSTOM("Variant")
}

val DEFAULT_SCREW_INCH_SIZES = listOf(
    "0.5 inch",
    "1 inch",
    "1.5 inch",
    "2 inch",
    "2.5 inch",
    "3 inch"
)

val DEFAULT_NUT_BOLT_WASHER_NO_SIZES = listOf(
    "6 No.",
    "8 No.",
    "10 No.",
    "12 No.",
    "14 No."
)

@Immutable
@Keep
@IgnoreExtraProperties
@JsonClass(generateAdapter = true)
data class MaterialItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = UNCATEGORIZED_CATEGORY,
    val sizeVariant: String = "",
    val unitRate: Double = 0.0,
    val sizeRates: Map<String, Double> = emptyMap(),
    val stockQty: Double = 0.0,
    val lowStockThreshold: Double = 50.0,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isLowStock: Boolean
        get() = stockQty <= lowStockThreshold.coerceAtLeast(0.0)

    val stockValue: Double
        get() = ((stockQty.coerceAtLeast(0.0) * unitRate.coerceAtLeast(0.0)) * 100.0).roundToLong() / 100.0

    fun rateForSize(size: String): Double {
        val clean = size.trim()
        if (clean.isNotEmpty() && sizeRates.isNotEmpty()) {
            val matched = sizeRates.entries
                .firstOrNull { it.key.trim().equals(clean, ignoreCase = true) }
                ?.value
            if (matched != null) {
                return ((matched.coerceAtLeast(0.0)) * 100.0).roundToLong() / 100.0
            }
        }
        return ((unitRate.coerceAtLeast(0.0)) * 100.0).roundToLong() / 100.0
    }
}

@Immutable
@Keep
@IgnoreExtraProperties
@JsonClass(generateAdapter = true)
data class OrderMaterialUsage(
    val id: String = UUID.randomUUID().toString(),
    val materialId: String = "",
    val materialName: String = "",
    val category: String = UNCATEGORIZED_CATEGORY,
    val sizeVariant: String = "",
    val stage: String = MaterialStage.DURING_REPAIR.label,
    val qty: Double = 1.0,
    val unitRate: Double = 0.0,
    val overrideTotalAmount: Double? = null
) {
    val calculatedAmount: Double
        get() = ((qty.coerceAtLeast(0.0) * unitRate.coerceAtLeast(0.0)) * 100.0).roundToLong() / 100.0

    val effectiveAmount: Double
        get() = overrideTotalAmount
            ?.let { ((it.coerceAtLeast(0.0)) * 100.0).roundToLong() / 100.0 }
            ?: calculatedAmount

    val isOverridden: Boolean
        get() = overrideTotalAmount != null
}

@Immutable
data class MaterialCalculatorLine(
    val id: String = UUID.randomUUID().toString(),
    val materialId: String = "",
    val name: String = "",
    val category: String = "",
    val sizeVariant: String = "",
    val qty: Double = 1.0,
    val unitRate: Double = 0.0
) {
    val lineAmount: Double
        get() = ((qty.coerceAtLeast(0.0) * unitRate.coerceAtLeast(0.0)) * 100.0).roundToLong() / 100.0
}

@Immutable
@Keep
@IgnoreExtraProperties
@JsonClass(generateAdapter = true)
data class VendorProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val category: String = "",
    val phone: String = "",
    val notes: String = ""
)

@Immutable
@Keep
@IgnoreExtraProperties
@JsonClass(generateAdapter = true)
data class VendorCatalogState(
    val customCategories: List<String> = DEFAULT_VENDOR_CATEGORIES,
    val vendors: List<VendorProfile> = emptyList(),
    val deletedVendorKeys: List<String> = emptyList(),
    val screwSizes: List<String> = DEFAULT_SCREW_INCH_SIZES,
    val nutBoltSizes: List<String> = DEFAULT_NUT_BOLT_WASHER_NO_SIZES,
    val seededDefaultMaterials: Boolean = false
)

@Immutable
data class VendorCarPurchase(
    val orderId: String,
    val orderNo: String,
    val vehicleRegNo: String,
    val carModel: String,
    val customerName: String,
    val date: String,
    val partName: String,
    val qty: Double,
    val rate: Double,
    val amount: Double,
    val status: String,
    val vendorCategory: String,
    val suppliedBy: String
)

@Immutable
data class VendorSummary(
    val vendorName: String,
    val primaryCategory: String,
    val phone: String,
    val totalAmount: Double,
    val totalQty: Double,
    val partCount: Int,
    val carCount: Int,
    val purchases: List<VendorCarPurchase>
)

@Immutable
@Keep
@IgnoreExtraProperties
@JsonClass(generateAdapter = true)
data class PaymentLine(
    val id: String = UUID.randomUUID().toString(),
    val date: String = "",
    val mode: String = PaymentMode.CASH.label,
    val reference: String = "",
    val receivedBy: String = "",
    val amount: Double = 0.0,
    val timestamp: String = ""
)

@Immutable
@Keep
@IgnoreExtraProperties
@JsonClass(generateAdapter = true)
data class RepairOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNo: String = "",
    val date: String = "",
    val customerName: String = "",
    val phone: String = "",
    val address: String = "",
    val vehicleRegNo: String = "",
    val claimRefNo: String = "",
    val chassisNo: String = "",
    val engineNo: String = "",
    val carModel: String = "",
    val colour: String = "",
    val kmsDriven: String = "",
    val entryDate: String = "",
    val exitDate: String = "",
    val workStatus: String = WorkStatus.ESTIMATE_GIVEN.label,
    val followUpDate: String = "",
    val followUpStatus: String = FollowUpStatus.NONE.label,
    val followUpNotes: String = "",
    val lastContactedDate: String = "",
    val jobType: String = JobType.CASH.label,
    val policyType: String = PolicyType.CASHLESS.label,
    val insuranceCompany: String = "",
    val policyNumber: String = "",
    val policyExpiryDate: String = "",
    val surveyorName: String = "",
    val surveyorPhone: String = "",
    val surveyStage: String = SurveyStage.INTIMATED.label,
    val workLines: List<WorkLine> = emptyList(),
    val additionalWorkLines: List<AdditionalWorkLine> = emptyList(),
    val parts: List<PartLine> = emptyList(),
    val materialUsages: List<OrderMaterialUsage> = emptyList(),
    val includeMaterialsInReceipt: Boolean = false,
    @get:PropertyName("isLumpSumDeal")
    @PropertyName("isLumpSumDeal")
    val isLumpSumDeal: Boolean = false,
    val lumpSumAmount: Double = 0.0,
    val lumpSumReceiptMode: String = LumpSumReceiptMode.COMBINED_PACKAGE.name,
    val payments: List<PaymentLine> = emptyList(),
    val pinned: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
data class TaskProgressSummary(
    val pending: Int = 0,
    val inProgress: Int = 0,
    val completed: Int = 0
) {
    val total: Int get() = pending + inProgress + completed
    val progressFraction: Float
        get() = if (total == 0) 0f else (completed + inProgress * 0.5f) / total.toFloat()
}

@Immutable
data class OrderTotals(
    val denting: Double = 0.0,
    val painting: Double = 0.0,
    val mechanical: Double = 0.0,
    val wiring: Double = 0.0,
    val interior: Double = 0.0,
    val exterior: Double = 0.0,
    val other: Double = 0.0,
    val additionalWork: Double = 0.0,
    val partsBilled: Double = 0.0,
    val baseRepairCost: Double = 0.0,
    val materialsCost: Double = 0.0,
    val totalWithMaterials: Double = 0.0,
    val totalAmount: Double = 0.0,
    val totalReceived: Double = 0.0,
    val balanceDue: Double = 0.0,
    val paymentStatus: PaymentStatus = PaymentStatus.UNPAID,
    val itemizedSubtotal: Double = 0.0,
    val packageAdjustment: Double = 0.0
)

@Immutable
@JsonClass(generateAdapter = true)
data class BackupPayload(
    val version: Int = 5,
    val workshop: String = "Repair Order",
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val orders: List<RepairOrderBackup> = emptyList()
)

@Immutable
@JsonClass(generateAdapter = true)
data class RepairOrderBackup(
    val id: String = "",
    val orderNo: String = "",
    val date: String = "",
    val customerName: String = "",
    val phone: String = "",
    val address: String = "",
    val vehicleRegNo: String = "",
    val claimRefNo: String = "",
    val chassisNo: String = "",
    val engineNo: String = "",
    val carModel: String = "",
    val colour: String = "",
    val kmsDriven: String = "",
    val entryDate: String = "",
    val exitDate: String = "",
    val workStatus: String = WorkStatus.ESTIMATE_GIVEN.label,
    val followUpDate: String = "",
    val followUpStatus: String = FollowUpStatus.NONE.label,
    val followUpNotes: String = "",
    val lastContactedDate: String = "",
    val jobType: String = JobType.CASH.label,
    val policyType: String = PolicyType.CASHLESS.label,
    val insuranceCompany: String = "",
    val policyNumber: String = "",
    val policyExpiryDate: String = "",
    val surveyorName: String = "",
    val surveyorPhone: String = "",
    val surveyStage: String = SurveyStage.INTIMATED.label,
    val workLines: List<WorkLine> = emptyList(),
    val additionalWorkLines: List<AdditionalWorkLine> = emptyList(),
    val parts: List<PartLine> = emptyList(),
    val materialUsages: List<OrderMaterialUsage> = emptyList(),
    val includeMaterialsInReceipt: Boolean = false,
    val isLumpSumDeal: Boolean = false,
    val lumpSumAmount: Double = 0.0,
    val lumpSumReceiptMode: String = LumpSumReceiptMode.COMBINED_PACKAGE.name,
    val payments: List<PaymentLine> = emptyList(),
    val pinned: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Immutable
@JsonClass(generateAdapter = true)
data class MaterialItemBackup(
    val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = UNCATEGORIZED_CATEGORY,
    val sizeVariant: String = "",
    val unitRate: Double = 0.0,
    val sizeRates: Map<String, Double> = emptyMap(),
    val stockQty: Double = 0.0,
    val lowStockThreshold: Double = 50.0,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)
