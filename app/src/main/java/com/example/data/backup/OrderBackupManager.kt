package com.example.data.backup

import com.example.model.AdditionalWorkLine
import com.example.model.BackupPayload
import com.example.model.FollowUpStatus
import com.example.model.JobType
import com.example.model.LumpSumReceiptMode
import com.example.model.MaterialItem
import com.example.model.MaterialItemBackup
import com.example.model.MaterialStage
import com.example.model.OrderMaterialUsage
import com.example.model.PartLine
import com.example.model.PaymentLine
import com.example.model.PolicyType
import com.example.model.RepairOrder
import com.example.model.RepairOrderBackup
import com.example.model.SurveyStage
import com.example.model.TaskProgressStatus
import com.example.model.UNCATEGORIZED_CATEGORY
import com.example.model.WorkLine
import com.example.model.WorkStatus
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.UUID

object OrderBackupManager {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val payloadAdapter = moshi.adapter(BackupPayload::class.java).indent("  ")
    private val singleOrderAdapter = moshi.adapter(RepairOrderBackup::class.java)
    private val singleMaterialAdapter = moshi.adapter(MaterialItemBackup::class.java)
    private val listType = Types.newParameterizedType(List::class.java, RepairOrderBackup::class.java)
    private val orderListAdapter = moshi.adapter<List<RepairOrderBackup>>(listType)

    fun toBackupDto(order: RepairOrder): RepairOrderBackup = RepairOrderBackup(
        id = order.id.ifBlank { UUID.randomUUID().toString() },
        orderNo = order.orderNo,
        date = order.date,
        customerName = order.customerName,
        phone = order.phone,
        address = order.address,
        vehicleRegNo = order.vehicleRegNo,
        claimRefNo = order.claimRefNo,
        chassisNo = order.chassisNo,
        engineNo = order.engineNo,
        carModel = order.carModel,
        colour = order.colour,
        kmsDriven = order.kmsDriven,
        entryDate = order.entryDate,
        exitDate = order.exitDate,
        workStatus = WorkStatus.fromLabel(order.workStatus).label,
        followUpDate = order.followUpDate,
        followUpStatus = FollowUpStatus.fromLabel(order.followUpStatus).label,
        followUpNotes = order.followUpNotes,
        lastContactedDate = order.lastContactedDate,
        jobType = JobType.fromLabel(order.jobType).label,
        policyType = PolicyType.fromLabel(order.policyType).label,
        insuranceCompany = order.insuranceCompany,
        policyNumber = order.policyNumber,
        policyExpiryDate = order.policyExpiryDate,
        surveyorName = order.surveyorName,
        surveyorPhone = order.surveyorPhone,
        surveyStage = SurveyStage.fromLabel(order.surveyStage).label,
        workLines = order.workLines,
        additionalWorkLines = order.additionalWorkLines,
        parts = order.parts,
        materialUsages = order.materialUsages,
        includeMaterialsInReceipt = order.includeMaterialsInReceipt,
        isLumpSumDeal = order.isLumpSumDeal,
        lumpSumAmount = order.lumpSumAmount,
        lumpSumReceiptMode = LumpSumReceiptMode.fromValue(order.lumpSumReceiptMode).name,
        payments = order.payments,
        pinned = order.pinned,
        createdAtMillis = order.createdAtMillis,
        updatedAtMillis = order.updatedAtMillis
    )

    fun fromBackupDto(dto: RepairOrderBackup): RepairOrder {
        val safeId = sanitizeDocId(dto.id)
        return RepairOrder(
            id = safeId,
            orderNo = dto.orderNo,
            date = dto.date,
            customerName = dto.customerName,
            phone = dto.phone,
            address = dto.address,
            vehicleRegNo = dto.vehicleRegNo,
            claimRefNo = dto.claimRefNo,
            chassisNo = dto.chassisNo,
            engineNo = dto.engineNo,
            carModel = dto.carModel,
            colour = dto.colour,
            kmsDriven = dto.kmsDriven,
            entryDate = dto.entryDate,
            exitDate = dto.exitDate,
            workStatus = WorkStatus.fromLabel(dto.workStatus).label,
            followUpDate = dto.followUpDate,
            followUpStatus = FollowUpStatus.fromLabel(dto.followUpStatus).label,
            followUpNotes = dto.followUpNotes,
            lastContactedDate = dto.lastContactedDate,
            jobType = JobType.fromLabel(dto.jobType).label,
            policyType = PolicyType.fromLabel(dto.policyType).label,
            insuranceCompany = dto.insuranceCompany,
            policyNumber = dto.policyNumber,
            policyExpiryDate = dto.policyExpiryDate,
            surveyorName = dto.surveyorName,
            surveyorPhone = dto.surveyorPhone,
            surveyStage = SurveyStage.fromLabel(dto.surveyStage).label,
            workLines = dto.workLines.map {
                WorkLine(
                    id = it.id.ifBlank { UUID.randomUUID().toString() },
                    description = it.description,
                    type = it.type,
                    amount = it.amount.coerceAtLeast(0.0),
                    taskStatus = TaskProgressStatus.fromLabel(it.taskStatus).label
                )
            },
            additionalWorkLines = dto.additionalWorkLines.map {
                AdditionalWorkLine(
                    id = it.id.ifBlank { UUID.randomUUID().toString() },
                    description = it.description,
                    dateAdded = it.dateAdded,
                    amount = it.amount.coerceAtLeast(0.0),
                    taskStatus = TaskProgressStatus.fromLabel(it.taskStatus).label
                )
            },
            parts = dto.parts.map {
                PartLine(
                    id = it.id.ifBlank { UUID.randomUUID().toString() },
                    partName = it.partName,
                    qty = it.qty.coerceAtLeast(0.0),
                    rate = it.rate.coerceAtLeast(0.0),
                    suppliedBy = it.suppliedBy,
                    status = it.status,
                    vendorName = it.vendorName,
                    vendorCategory = it.vendorCategory
                )
            },
            materialUsages = dto.materialUsages.map {
                OrderMaterialUsage(
                    id = it.id.ifBlank { UUID.randomUUID().toString() },
                    materialId = it.materialId,
                    materialName = it.materialName,
                    category = it.category.ifBlank { UNCATEGORIZED_CATEGORY },
                    sizeVariant = it.sizeVariant,
                    stage = MaterialStage.fromLabel(it.stage).label,
                    qty = it.qty.coerceAtLeast(0.0),
                    unitRate = it.unitRate.coerceAtLeast(0.0),
                    overrideTotalAmount = it.overrideTotalAmount?.coerceAtLeast(0.0)
                )
            },
            includeMaterialsInReceipt = dto.includeMaterialsInReceipt,
            isLumpSumDeal = dto.isLumpSumDeal,
            lumpSumAmount = dto.lumpSumAmount.coerceAtLeast(0.0),
            lumpSumReceiptMode = LumpSumReceiptMode.fromValue(dto.lumpSumReceiptMode).name,
            payments = dto.payments.map {
                PaymentLine(
                    id = it.id.ifBlank { UUID.randomUUID().toString() },
                    date = it.date,
                    mode = it.mode,
                    reference = it.reference,
                    receivedBy = it.receivedBy,
                    amount = it.amount.coerceAtLeast(0.0),
                    timestamp = it.timestamp
                )
            },
            pinned = dto.pinned,
            createdAtMillis = dto.createdAtMillis,
            updatedAtMillis = dto.updatedAtMillis
        )
    }

    fun serializeSingleOrder(order: RepairOrder): String =
        singleOrderAdapter.toJson(toBackupDto(order))

    fun deserializeSingleOrder(json: String): RepairOrder =
        fromBackupDto(
            requireNotNull(singleOrderAdapter.fromJson(json)) { "Invalid repair order JSON" }
        )

    fun serializeMaterial(item: MaterialItem): String =
        singleMaterialAdapter.toJson(
            MaterialItemBackup(
                id = item.id,
                userId = item.userId,
                name = item.name,
                category = item.category.ifBlank { UNCATEGORIZED_CATEGORY },
                sizeVariant = item.sizeVariant,
                unitRate = item.unitRate.coerceAtLeast(0.0),
                sizeRates = item.sizeRates.entries
                    .mapNotNull { (k, v) ->
                        k.trim().takeIf { it.isNotEmpty() }?.take(64)?.let { it to v.coerceAtLeast(0.0) }
                    }
                    .toMap(),
                stockQty = item.stockQty.coerceAtLeast(0.0),
                lowStockThreshold = item.lowStockThreshold.coerceAtLeast(0.0),
                notes = item.notes,
                createdAtMillis = item.createdAtMillis,
                updatedAtMillis = item.updatedAtMillis
            )
        )

    fun deserializeMaterial(json: String): MaterialItem {
        val dto = requireNotNull(singleMaterialAdapter.fromJson(json)) { "Invalid material JSON" }
        return MaterialItem(
            id = sanitizeDocId(dto.id),
            userId = dto.userId,
            name = dto.name,
            category = dto.category.ifBlank { UNCATEGORIZED_CATEGORY },
            sizeVariant = dto.sizeVariant,
            unitRate = dto.unitRate.coerceAtLeast(0.0),
            sizeRates = dto.sizeRates.entries
                .mapNotNull { (k, v) ->
                    k.trim().takeIf { it.isNotEmpty() }?.take(64)?.let { it to v.coerceAtLeast(0.0) }
                }
                .toMap(),
            stockQty = dto.stockQty.coerceAtLeast(0.0),
            lowStockThreshold = dto.lowStockThreshold.coerceAtLeast(0.0),
            notes = dto.notes,
            createdAtMillis = dto.createdAtMillis,
            updatedAtMillis = dto.updatedAtMillis
        )
    }

    fun exportOrdersToJson(orders: List<RepairOrder>): String {
        val payload = BackupPayload(
            version = 5,
            workshop = "Repair Order",
            exportedAtMillis = System.currentTimeMillis(),
            orders = orders.map { toBackupDto(it) }
        )
        return payloadAdapter.toJson(payload)
    }

    fun importOrdersFromJson(json: String): Result<List<RepairOrder>> {
        return try {
            val trimmed = json.trim()
            if (trimmed.isEmpty()) {
                return Result.failure(IllegalArgumentException("Backup file is empty"))
            }
            val orders = if (trimmed.startsWith("[")) {
                val dtos = orderListAdapter.fromJson(trimmed) ?: emptyList()
                dtos.map { fromBackupDto(it) }
            } else {
                val payload = payloadAdapter.fromJson(trimmed)
                payload?.orders?.map { fromBackupDto(it) }.orEmpty()
            }
            Result.success(orders)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun sanitizeDocId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return if (cleaned.isBlank()) UUID.randomUUID().toString() else cleaned.take(128)
    }
}
