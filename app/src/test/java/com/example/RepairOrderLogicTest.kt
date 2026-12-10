package com.example

import com.example.data.backup.OrderBackupManager
import com.example.domain.calculator.buildDefaultWorkshopMaterials
import com.example.domain.calculator.buildOrdersCsv
import com.example.domain.calculator.buildSurveyorWhatsAppMessage
import com.example.domain.calculator.buildVendorSummaries
import com.example.domain.calculator.buildWhatsAppUpdateMessage
import com.example.domain.calculator.calculateOrderTotals
import com.example.domain.calculator.calculateTaskProgress
import com.example.domain.calculator.collectAllVendorCategories
import com.example.domain.calculator.compactForStorage
import com.example.domain.calculator.computeMaterialStockDeltas
import com.example.domain.calculator.convertAmountToIndianWords
import com.example.domain.calculator.createBlankOrder
import com.example.domain.calculator.createDuplicateOrderDraft
import com.example.domain.calculator.createSettlementPaymentOrder
import com.example.domain.calculator.duplicateAdditionalWorkLine
import com.example.domain.calculator.duplicatePartLine
import com.example.domain.calculator.duplicateWorkLine
import com.example.domain.calculator.findVehicleMatch
import com.example.domain.calculator.formatInr
import com.example.domain.calculator.generateNextOrderNo
import com.example.domain.calculator.inferMaterialSizeKind
import com.example.domain.calculator.isFollowUpScheduledToday
import com.example.domain.calculator.isInsuranceClaim
import com.example.domain.calculator.isLogicallyModifiedComparedTo
import com.example.domain.calculator.isSizeAllowedForKind
import com.example.domain.calculator.matchesSearchQuery
import com.example.domain.calculator.needsCustomerFollowUp
import com.example.domain.calculator.reassignCategoryInMaterial
import com.example.domain.calculator.reassignCategoryInOrder
import com.example.domain.calculator.renameCategoryInMaterial
import com.example.domain.calculator.renameCategoryInOrder
import com.example.domain.calculator.renameSizeInMaterial
import com.example.domain.calculator.roundCurrency
import com.example.domain.calculator.sanitizeIndianPhoneInput
import com.example.domain.calculator.sanitizeMaterialForSizeKind
import com.example.domain.calculator.sanitizeVehicleRegInput
import com.example.domain.calculator.sortOrdersWithManualPins
import com.example.domain.calculator.summarizeCumulativeMaterials
import com.example.domain.calculator.todayDateString
import com.example.domain.calculator.validateRequiredOrderFields
import com.example.data.repository.WorkshopRepository
import com.example.model.AdditionalWorkLine
import com.example.model.FollowUpStatus
import com.example.model.JobType
import com.example.model.LumpSumReceiptMode
import com.example.model.MaterialItem
import com.example.model.MaterialSizeKind
import com.example.model.MaterialStage
import com.example.model.OrderListFilter
import com.example.model.OrderMaterialUsage
import com.example.model.PartLine
import com.example.model.PartSuppliedBy
import com.example.model.PaymentLine
import com.example.model.PaymentMode
import com.example.model.PaymentStatus
import com.example.model.PolicyType
import com.example.model.RepairOrder
import com.example.model.SurveyStage
import com.example.model.TaskProgressStatus
import com.example.model.UNCATEGORIZED_CATEGORY
import com.example.model.VendorProfile
import com.example.model.WorkLine
import com.example.model.WorkStatus
import com.example.data.local.LocalOrderRepository
import com.example.data.local.RepairOrderDao
import com.example.data.local.RepairOrderEntity
import com.example.print.A4PrintHelper
import com.example.viewmodel.OrdersViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RepairOrderLogicTest {

    @Test
    fun formatInr_formatsIndianDigitGrouping() {
        assertEquals("₹0", formatInr(0.0))
        assertEquals("₹999", formatInr(999.0))
        assertEquals("₹1,000", formatInr(1000.0))
        assertEquals("₹1,00,000", formatInr(100000.0))
        assertEquals("₹12,34,567", formatInr(1234567.0))
        assertEquals("₹12,345.50", formatInr(12345.5))
        assertEquals("-₹500", formatInr(-500.0))
    }

    @Test
    fun calculateOrderTotals_excludesCustomerPartsAndCountsBlankWorkTypeAsOther() {
        val order = RepairOrder(
            id = "ord-1",
            orderNo = "RO-1",
            workLines = listOf(
                WorkLine(description = "Door dent", type = "Denting", amount = 2000.0),
                WorkLine(description = "Door paint", type = "Painting", amount = 3500.0),
                WorkLine(description = "Alignment", type = "Mechanical", amount = 1000.0),
                WorkLine(description = "Headlamp wire", type = "Wiring", amount = 500.0),
                WorkLine(description = "Seat cover", type = "Interior", amount = 1200.0),
                WorkLine(description = "Rubbing polish", type = "Exterior", amount = 800.0),
                WorkLine(description = "Untyped misc job", type = "", amount = 400.0),
                WorkLine(description = "Explicit other", type = "Other", amount = 600.0)
            ),
            additionalWorkLines = listOf(
                AdditionalWorkLine(description = "Fender liner", dateAdded = "03/12/2026", amount = 750.0)
            ),
            parts = listOf(
                PartLine(partName = "Clip", qty = 4.0, rate = 50.0, suppliedBy = PartSuppliedBy.WORKSHOP.label),
                PartLine(partName = "Bumper", qty = 1.0, rate = 4000.0, suppliedBy = PartSuppliedBy.INSURER.label),
                PartLine(partName = "Tail Lamp", qty = 1.0, rate = 3000.0, suppliedBy = PartSuppliedBy.CUSTOMER.label)
            ),
            payments = listOf(
                PaymentLine(amount = 5000.0),
                PaymentLine(amount = 3000.0)
            )
        )

        val totals = calculateOrderTotals(order)
        assertEquals(2000.0, totals.denting, 0.01)
        assertEquals(3500.0, totals.painting, 0.01)
        assertEquals(1000.0, totals.mechanical, 0.01)
        assertEquals(500.0, totals.wiring, 0.01)
        assertEquals(1200.0, totals.interior, 0.01)
        assertEquals(800.0, totals.exterior, 0.01)
        assertEquals(1000.0, totals.other, 0.01) // 400 blank + 600 Other
        assertEquals(750.0, totals.additionalWork, 0.01)
        assertEquals(4200.0, totals.partsBilled, 0.01) // 200 + 4000 (3000 Customer excluded)
        assertEquals(14950.0, totals.totalAmount, 0.01)
        assertEquals(8000.0, totals.totalReceived, 0.01)
        assertEquals(6950.0, totals.balanceDue, 0.01)
        assertEquals(PaymentStatus.PART_PAID, totals.paymentStatus)
    }

    @Test
    fun createBlankOrder_startsWithFiveBlankLinesAndIncrementsOrderNo() {
        val existing = listOf(
            RepairOrder(id = "1", orderNo = "RO-1"),
            RepairOrder(id = "2", orderNo = "RO-4")
        )
        assertEquals("RO-5", generateNextOrderNo(existing))
        val draft = createBlankOrder(existing)
        assertEquals("RO-5", draft.orderNo)
        assertEquals(5, draft.workLines.size)
        assertTrue(draft.additionalWorkLines.isEmpty())
    }

    @Test
    fun backupRoundTrip_preservesOrders() {
        val order = RepairOrder(
            id = "order-101",
            orderNo = "RO-10",
            customerName = "Amit Sharma",
            vehicleRegNo = "BR-11-XY-9999",
            carModel = "Hyundai i20",
            phone = "9988776655",
            workLines = listOf(WorkLine(description = "Bonnet paint", type = "Painting", amount = 5000.0))
        )
        val json = OrderBackupManager.exportOrdersToJson(listOf(order))
        val imported = OrderBackupManager.importOrdersFromJson(json).getOrThrow()
        assertEquals(1, imported.size)
        assertEquals("RO-10", imported[0].orderNo)
        assertEquals("Amit Sharma", imported[0].customerName)
        assertEquals(5000.0, imported[0].workLines[0].amount, 0.01)
    }

    @Test
    fun a4PrintHtml_escapesUserTextAndIncludesExactTerms() {
        val order = RepairOrder(
            id = "xss-1",
            orderNo = "RO-99",
            customerName = "<script>alert('xss')</script>",
            vehicleRegNo = "BR11<test>",
            parts = listOf(
                PartLine(partName = "Customer Mirror", qty = 1.0, rate = 2000.0, suppliedBy = "Customer")
            )
        )
        val html = A4PrintHelper.buildRepairOrderHtml(order, "")
        assertFalse(html.contains("<script>alert('xss')</script>"))
        assertTrue(html.contains("&lt;script&gt;alert(&#39;xss&#39;)&lt;/script&gt;"))
        assertTrue(html.contains("10ICAPM1557C1Z6"))
        assertTrue(html.contains("Customer-Supplied Parts (Not Billed)"))
        assertTrue(html.contains("8. Disputes are subject to Purnea, Bihar jurisdiction."))
    }

    @Test
    fun searchQuery_matchesAllFiveFields() {
        val order = RepairOrder(
            orderNo = "RO-12",
            customerName = "Suresh Yadav",
            phone = "8877665544",
            vehicleRegNo = "BR-11-AA-4321",
            carModel = "Tata Nexon",
            followUpStatus = FollowUpStatus.AWAITING_APPROVAL.label,
            followUpNotes = "Insurance surveyor inspection pending"
        )
        assertTrue(order.matchesSearchQuery("suresh"))
        assertTrue(order.matchesSearchQuery("4321"))
        assertTrue(order.matchesSearchQuery("887766"))
        assertTrue(order.matchesSearchQuery("ro-12"))
        assertTrue(order.matchesSearchQuery("nexon"))
        assertTrue(order.matchesSearchQuery("surveyor"))
        assertTrue(order.matchesSearchQuery("approval"))
        assertFalse(order.matchesSearchQuery("swift"))
    }

    @Test
    fun calculateTaskProgress_countsActiveLinesOnly() {
        val order = RepairOrder(
            workLines = listOf(
                WorkLine(description = "Bumper dent", type = "Denting", amount = 1500.0, taskStatus = TaskProgressStatus.IN_PROGRESS.label),
                WorkLine(description = "Door paint", type = "Painting", amount = 3000.0, taskStatus = TaskProgressStatus.COMPLETED.label),
                WorkLine(description = "Wiring check", type = "Wiring", amount = 500.0, taskStatus = TaskProgressStatus.PENDING.label),
                WorkLine(description = "", type = "", amount = 0.0, taskStatus = TaskProgressStatus.PENDING.label) // blank ignored
            ),
            additionalWorkLines = listOf(
                AdditionalWorkLine(description = "Wash & polish", amount = 800.0, taskStatus = TaskProgressStatus.IN_PROGRESS.label)
            )
        )
        val summary = calculateTaskProgress(order)
        assertEquals(1, summary.pending)
        assertEquals(2, summary.inProgress)
        assertEquals(1, summary.completed)
        assertEquals(4, summary.total)
        assertEquals(0.5f, summary.progressFraction, 0.01f)
    }

    @Test
    fun followUpAndWhatsAppMessage_workAsExpected() {
        val pendingOrder = RepairOrder(
            orderNo = "RO-20",
            customerName = "Rajesh Kumar",
            vehicleRegNo = "BR-11-CD-5678",
            carModel = "Maruti Swift",
            workStatus = WorkStatus.IN_PROGRESS.label,
            followUpStatus = FollowUpStatus.PENDING_CALL.label,
            followUpDate = "05/12/2026",
            followUpNotes = "Call before painting",
            workLines = listOf(
                WorkLine(description = "Fender paint", type = "Painting", amount = 4500.0, taskStatus = TaskProgressStatus.IN_PROGRESS.label)
            ),
            payments = listOf(PaymentLine(amount = 1500.0))
        )
        assertTrue(needsCustomerFollowUp(pendingOrder))
        val msg = buildWhatsAppUpdateMessage(pendingOrder)
        assertTrue(msg.contains("Rajesh Kumar"))
        assertTrue(msg.contains("RO-20"))
        assertTrue(msg.contains("BR-11-CD-5678"))
        assertTrue(msg.contains("₹3,000"))
        assertTrue(msg.contains("Call before painting"))

        val closedOrder = pendingOrder.copy(
            workStatus = WorkStatus.DELIVERED.label,
            followUpStatus = FollowUpStatus.COMPLETED.label,
            payments = listOf(PaymentLine(amount = 4500.0))
        )
        assertFalse(needsCustomerFollowUp(closedOrder))
    }

    @Test
    fun backupRoundTrip_preservesTaskProgressAndFollowUpFields() {
        val order = RepairOrder(
            id = "order-202",
            orderNo = "RO-22",
            customerName = "Vikash Singh",
            followUpDate = "06/12/2026",
            followUpStatus = FollowUpStatus.ESTIMATE_SENT.label,
            followUpNotes = "Sent WhatsApp quote",
            lastContactedDate = "04/12/2026",
            workLines = listOf(
                WorkLine(
                    description = "Quarter panel denting",
                    type = "Denting",
                    amount = 2800.0,
                    taskStatus = TaskProgressStatus.IN_PROGRESS.label
                )
            ),
            additionalWorkLines = listOf(
                AdditionalWorkLine(
                    description = "Headlight buffing",
                    dateAdded = "04/12/2026",
                    amount = 600.0,
                    taskStatus = TaskProgressStatus.COMPLETED.label
                )
            )
        )
        val json = OrderBackupManager.exportOrdersToJson(listOf(order))
        val imported = OrderBackupManager.importOrdersFromJson(json).getOrThrow()
        assertEquals(1, imported.size)
        val restored = imported[0]
        assertEquals("06/12/2026", restored.followUpDate)
        assertEquals(FollowUpStatus.ESTIMATE_SENT.label, restored.followUpStatus)
        assertEquals("Sent WhatsApp quote", restored.followUpNotes)
        assertEquals("04/12/2026", restored.lastContactedDate)
        assertEquals(TaskProgressStatus.IN_PROGRESS.label, restored.workLines[0].taskStatus)
        assertEquals(TaskProgressStatus.COMPLETED.label, restored.additionalWorkLines[0].taskStatus)
    }

    @Test
    fun validateRequiredOrderFields_requiresNameAndVehicleRegNoWithOptionalPhone() {
        val emptyOrder = RepairOrder()
        val emptyResult = validateRequiredOrderFields(emptyOrder)
        assertFalse(emptyResult.isValid)
        assertTrue(emptyResult.customerNameError != null)
        assertNull(emptyResult.phoneError)
        assertTrue(emptyResult.vehicleRegNoError != null)

        val validWithoutPhone = RepairOrder(
            customerName = "Ramesh Kumar",
            phone = "",
            vehicleRegNo = "BR-11-AB-1234",
            chassisNo = "",
            claimRefNo = "",
            address = "",
            colour = "",
            kmsDriven = ""
        )
        val noPhoneResult = validateRequiredOrderFields(validWithoutPhone)
        assertTrue(noPhoneResult.isValid)
        assertNull(noPhoneResult.customerNameError)
        assertNull(noPhoneResult.phoneError)
        assertNull(noPhoneResult.vehicleRegNoError)

        val invalidPartialPhone = validWithoutPhone.copy(phone = "98765")
        val partialPhoneResult = validateRequiredOrderFields(invalidPartialPhone)
        assertFalse(partialPhoneResult.isValid)
        assertTrue(partialPhoneResult.phoneError != null)

        val validWithPhone = validWithoutPhone.copy(phone = "9876543210")
        val withPhoneResult = validateRequiredOrderFields(validWithPhone)
        assertTrue(withPhoneResult.isValid)
        assertNull(withPhoneResult.phoneError)
    }

    @Test
    fun vendorTracking_collectsCustomCategoriesAndTracksSpendPerCar() {
        val savedVendors = listOf(
            VendorProfile(id = "v1", name = "Sharma Spares", category = "OEM Body Parts", phone = "9800112233"),
            VendorProfile(id = "v2", name = "Purnea Paints", category = "Paint & Primer")
        )
        val order1 = RepairOrder(
            id = "o1",
            orderNo = "RO-10",
            vehicleRegNo = "BR-11-AA-1111",
            carModel = "Swift",
            parts = listOf(
                PartLine(
                    partName = "Front Bumper",
                    qty = 1.0,
                    rate = 3500.0,
                    vendorName = "Sharma Spares",
                    vendorCategory = "OEM Body Parts"
                ),
                PartLine(
                    partName = "Clips",
                    qty = 10.0,
                    rate = 50.0,
                    vendorName = "Sharma Spares",
                    vendorCategory = "Fasteners & Clips"
                )
            )
        )
        val order2 = RepairOrder(
            id = "o2",
            orderNo = "RO-11",
            vehicleRegNo = "BR-11-BB-2222",
            carModel = "Nexon",
            parts = listOf(
                PartLine(
                    partName = "Headlamp",
                    qty = 2.0,
                    rate = 2500.0,
                    vendorName = "sharma spares",
                    vendorCategory = "Electrical & Lights"
                )
            )
        )

        val categories = collectAllVendorCategories(
            customCategories = listOf("OEM Body Parts", "Glass & Windscreen"),
            savedVendors = savedVendors,
            orders = listOf(order1, order2)
        )
        assertTrue(categories.contains("Glass & Windscreen"))
        assertTrue(categories.contains("Paint & Primer"))
        assertTrue(categories.contains("Fasteners & Clips"))
        assertEquals(1, categories.count { it.equals("OEM Body Parts", ignoreCase = true) })

        val summaries = buildVendorSummaries(listOf(order1, order2), savedVendors)
        val sharma = summaries.first { it.vendorName.equals("Sharma Spares", ignoreCase = true) }
        assertEquals(9000.0, sharma.totalAmount, 0.01) // 3500 + 500 + 5000
        assertEquals(13.0, sharma.totalQty, 0.01)
        assertEquals(3, sharma.partCount)
        assertEquals(2, sharma.carCount)
        assertEquals(setOf("BR-11-AA-1111", "BR-11-BB-2222"), sharma.purchases.map { it.vehicleRegNo }.toSet())
    }

    @Test
    fun backupRoundTrip_preservesPartVendorFields() {
        val order = RepairOrder(
            id = "order-303",
            orderNo = "RO-30",
            customerName = "Deepak Jha",
            phone = "9123456780",
            vehicleRegNo = "BR-11-CC-7788",
            parts = listOf(
                PartLine(
                    partName = "Side Mirror",
                    qty = 1.0,
                    rate = 1800.0,
                    vendorName = "Metro Glass House",
                    vendorCategory = "Glass & Windscreen"
                )
            )
        )
        val json = OrderBackupManager.exportOrdersToJson(listOf(order))
        val imported = OrderBackupManager.importOrdersFromJson(json).getOrThrow()
        assertEquals("Metro Glass House", imported[0].parts[0].vendorName)
        assertEquals("Glass & Windscreen", imported[0].parts[0].vendorCategory)
    }

    @Test
    fun engineNo_matchesSearchQueryAndPrintsInHtmlAndRoundTripsInBackup() {
        val order = RepairOrder(
            id = "order-eng-1",
            orderNo = "RO-41",
            customerName = "Manoj Verma",
            phone = "9876543210",
            vehicleRegNo = "br-11-xy-4141",
            chassisNo = "malbb51rlkm123456",
            engineNo = "g4la9m887766",
            workLines = listOf(WorkLine(description = "Engine mount check", type = "Mechanical", amount = 1200.0))
        )
        assertTrue(order.matchesSearchQuery("g4la9m"))
        assertTrue(order.matchesSearchQuery("887766"))

        val html = A4PrintHelper.buildRepairOrderHtml(order, "")
        assertTrue(html.contains("Engine: g4la9m887766"))

        val json = OrderBackupManager.exportOrdersToJson(listOf(order))
        val imported = OrderBackupManager.importOrdersFromJson(json).getOrThrow()
        assertEquals("g4la9m887766", imported[0].engineNo)
    }

    @Test
    fun compactForStorage_trimsStringsUppercasesVehicleIdsAndDropsBlankRows() {
        val raw = RepairOrder(
            id = "compact-1",
            orderNo = "  RO-55  ",
            customerName = "  Sunil Kumar  ",
            vehicleRegNo = " br-11-aa-0055 ",
            chassisNo = " ch12345 ",
            engineNo = " eng98765 ",
            workLines = listOf(
                WorkLine(description = "  Bumper paint  ", type = "Painting", amount = 3000.0),
                WorkLine(description = "   ", type = "", amount = 0.0)
            ),
            additionalWorkLines = listOf(
                AdditionalWorkLine(description = "", dateAdded = "", amount = 0.0),
                AdditionalWorkLine(description = "  Rubbing  ", dateAdded = " 04/12/2026 ", amount = 400.0)
            ),
            parts = listOf(
                PartLine(partName = "", qty = 1.0, rate = 0.0, vendorName = ""),
                PartLine(partName = "  Clip Set ", qty = 2.0, rate = 75.0, vendorName = "  Gupta Auto  ", vendorCategory = " Fasteners ")
            ),
            payments = listOf(
                PaymentLine(amount = 0.0, reference = "", receivedBy = ""),
                PaymentLine(amount = 1000.0, reference = "  UPI-1122 ", receivedBy = " Mithu ")
            )
        )

        val compacted = raw.compactForStorage()
        assertEquals("RO-55", compacted.orderNo)
        assertEquals("Sunil Kumar", compacted.customerName)
        assertEquals("BR-11-AA-0055", compacted.vehicleRegNo)
        assertEquals("CH12345", compacted.chassisNo)
        assertEquals("ENG98765", compacted.engineNo)
        assertEquals(1, compacted.workLines.size)
        assertEquals("Bumper paint", compacted.workLines[0].description)
        assertEquals(1, compacted.additionalWorkLines.size)
        assertEquals("Rubbing", compacted.additionalWorkLines[0].description)
        assertEquals(1, compacted.parts.size)
        assertEquals("Clip Set", compacted.parts[0].partName)
        assertEquals("Gupta Auto", compacted.parts[0].vendorName)
        assertEquals("Fasteners", compacted.parts[0].vendorCategory)
        assertEquals(1, compacted.payments.size)
        assertEquals("UPI-1122", compacted.payments[0].reference)
    }

    @Test
    fun createSettlementPaymentOrder_settlesExactBalanceAndMarksPaid() {
        val partPaid = RepairOrder(
            id = "settle-1",
            orderNo = "RO-60",
            workLines = listOf(WorkLine(description = "Full body paint", type = "Painting", amount = 12500.0)),
            payments = listOf(PaymentLine(amount = 5000.0, mode = "Cash"))
        )
        assertEquals(PaymentStatus.PART_PAID, calculateOrderTotals(partPaid).paymentStatus)

        val settled = createSettlementPaymentOrder(partPaid, paymentMode = "UPI", receivedBy = "Mithu Mallik")
        val totals = calculateOrderTotals(settled)
        assertEquals(2, settled.payments.size)
        assertEquals("UPI / QR", settled.payments[1].mode)
        assertTrue(settled.payments[1].timestamp.isNotBlank())
        assertEquals(7500.0, settled.payments[1].amount, 0.01)
        assertEquals(0.0, totals.balanceDue, 0.01)
        assertEquals(PaymentStatus.PAID, totals.paymentStatus)

        // Calling again when already paid should be a no-op
        val alreadyPaid = createSettlementPaymentOrder(settled, paymentMode = "Cash")
        assertEquals(2, alreadyPaid.payments.size)
    }

    @Test
    fun convertAmountToIndianWords_formatsIndianNumeralsAccurately() {
        assertEquals("Rupees Zero Only", convertAmountToIndianWords(0.0))
        assertEquals("Rupees Five Hundred Twenty Five Only", convertAmountToIndianWords(525.0))
        assertEquals("Rupees Twelve Thousand Three Hundred Forty Five Only", convertAmountToIndianWords(12345.0))
        assertEquals("Rupees One Lakh Twenty Five Thousand Only", convertAmountToIndianWords(125000.0))
        assertEquals("Rupees Two Crore Five Lakh Only", convertAmountToIndianWords(20500000.0))
    }

    @Test
    fun sanitizeIndianPhoneInput_handlesNativeTenDigitsAndCountryCodePrefixes() {
        assertEquals("9876543210", sanitizeIndianPhoneInput("9876543210"))
        assertEquals("9876543210", sanitizeIndianPhoneInput("+91 98765 43210"))
        assertEquals("9876543210", sanitizeIndianPhoneInput("919876543210"))
        assertEquals("9876543210", sanitizeIndianPhoneInput("09876543210"))
        assertEquals("9123456789", sanitizeIndianPhoneInput("91234567890"))

        val shortPhoneOrder = RepairOrder(
            customerName = "Rakesh Roy",
            phone = "98765",
            vehicleRegNo = "BR-11-AA-1234"
        )
        val check = validateRequiredOrderFields(shortPhoneOrder)
        assertFalse(check.isValid)
        assertEquals("Enter a valid 10-digit Indian mobile number", check.phoneError)
    }

    @Test
    fun sortOrdersWithManualPins_prioritizesManuallyPinnedOrdersFirst() {
        val newestUnpinned = RepairOrder(
            id = "o-newest",
            orderNo = "RO-10",
            workStatus = WorkStatus.IN_PROGRESS.label,
            pinned = false,
            createdAtMillis = 5000L
        )
        val olderPinned = RepairOrder(
            id = "o-pinned-old",
            orderNo = "RO-8",
            workStatus = WorkStatus.ESTIMATE_GIVEN.label,
            pinned = true,
            createdAtMillis = 2000L
        )
        val newerPinned = RepairOrder(
            id = "o-pinned-new",
            orderNo = "RO-9",
            workStatus = WorkStatus.READY.label,
            pinned = true,
            createdAtMillis = 3000L
        )

        val sorted = sortOrdersWithManualPins(listOf(newestUnpinned, olderPinned, newerPinned))
        assertEquals(listOf("o-pinned-new", "o-pinned-old", "o-newest"), sorted.map { it.id })
    }

    @Test
    fun backupRoundTrip_preservesManualPinnedFlagAndStripsVendorBills() {
        val pinnedOrder = RepairOrder(
            id = "o-pin-roundtrip",
            orderNo = "RO-70",
            customerName = "Rakesh Roy",
            phone = "+91 98765 00011",
            vehicleRegNo = "BR-11-ZZ-7070",
            engineNo = "ENG7070",
            pinned = true
        )

        val compacted = pinnedOrder.compactForStorage()
        assertEquals("9876500011", compacted.phone)
        assertTrue(compacted.pinned)

        val json = OrderBackupManager.exportOrdersToJson(listOf(compacted))
        val restored = OrderBackupManager.importOrdersFromJson(json).getOrThrow()
        assertEquals(1, restored.size)
        assertEquals("ENG7070", restored[0].engineNo)
        assertTrue(restored[0].pinned)
        assertEquals("9876500011", restored[0].phone)
    }

    @Test
    fun roundCurrencyAndPaymentModeCompat_avoidFloatingPointDrift() {
        assertEquals(0.30, roundCurrency(0.1 + 0.2), 0.0001)
        assertEquals(PaymentMode.UPI, PaymentMode.fromLabel("UPI"))
        assertEquals(PaymentMode.UPI, PaymentMode.fromLabel("UPI / QR"))
    }

    @Test
    fun sanitizeVehicleRegInput_andFindVehicleMatch_workAcrossFormatting() {
        assertEquals("BR11AB1234", sanitizeVehicleRegInput(" br 11 ab 1234 "))

        val older = RepairOrder(
            id = "old-1",
            orderNo = "RO-10",
            customerName = "Rahul Jha",
            phone = "9876543210",
            vehicleRegNo = "BR-11-AB-1234",
            carModel = "Hyundai Creta",
            colour = "White",
            engineNo = "ENG123",
            chassisNo = "CHS123",
            createdAtMillis = 1000L
        )
        val selfOrder = RepairOrder(id = "new-2", vehicleRegNo = "BR11AB1234")

        val match = findVehicleMatch("br11 ab1234", listOf(older, selfOrder), excludeOrderId = "new-2")
        assertTrue(match != null)
        assertEquals("Rahul Jha", match!!.customerName)
        assertEquals("9876543210", match.phone)
        assertEquals("Hyundai Creta", match.carModel)
        assertEquals(1, match.pastOrderCount)
    }

    @Test
    fun duplicateHelpers_resetPaymentStatusAndGenerateFreshIds() {
        val w = WorkLine(id = "w1", description = "Door dent", type = "Denting", amount = 1500.0)
        val wCopy = duplicateWorkLine(w)
        assertTrue(wCopy.id != w.id)
        assertEquals(w.description, wCopy.description)

        val e = AdditionalWorkLine(id = "e1", description = "Polish", amount = 500.0)
        val eCopy = duplicateAdditionalWorkLine(e)
        assertTrue(eCopy.id != e.id)

        val p = PartLine(id = "p1", partName = "Bumper", qty = 1.0, rate = 3500.0)
        val pCopy = duplicatePartLine(p)
        assertTrue(pCopy.id != p.id)

        val source = RepairOrder(
            id = "src-1",
            orderNo = "RO-12",
            customerName = "Ajay Verma",
            phone = "9876543210",
            vehicleRegNo = "BR11XY1212",
            pinned = true,
            workStatus = WorkStatus.DELIVERED.label,
            workLines = listOf(w.copy(taskStatus = TaskProgressStatus.COMPLETED.label)),
            payments = listOf(PaymentLine(amount = 1500.0))
        )
        val cloned = createDuplicateOrderDraft(source, listOf(source))
        assertEquals("RO-13", cloned.orderNo)
        assertFalse(cloned.pinned)
        assertEquals(WorkStatus.ESTIMATE_GIVEN.label, cloned.workStatus)
        assertTrue(cloned.payments.isEmpty())
        assertEquals(TaskProgressStatus.PENDING.label, cloned.workLines[0].taskStatus)
    }

    @Test
    fun isFollowUpScheduledToday_andCsvExport_andLogicalDiffWorkCorrectly() {
        val today = todayDateString()
        val dueToday = RepairOrder(
            id = "f1",
            orderNo = "RO-90",
            customerName = "Karan \"K\", Sinha",
            vehicleRegNo = "BR11CD9900",
            followUpDate = today,
            followUpStatus = FollowUpStatus.PENDING_CALL.label,
            workLines = listOf(WorkLine(description = "Paint job", type = "Painting", amount = 4000.0))
        )
        assertTrue(isFollowUpScheduledToday(dueToday, today))
        assertFalse(isFollowUpScheduledToday(dueToday.copy(followUpStatus = FollowUpStatus.COMPLETED.label), today))

        val csv = buildOrdersCsv(listOf(dueToday))
        assertTrue(csv.contains("\"RO-90\""))
        assertTrue(csv.contains("\"Karan \"\"K\"\", Sinha\""))
        assertTrue(csv.contains("\"4000.0\""))

        val sameLogical = dueToday.copy(updatedAtMillis = 999999L, createdAtMillis = 888888L)
        assertFalse(sameLogical.isLogicallyModifiedComparedTo(dueToday))
        assertTrue(dueToday.copy(customerName = "Changed Name").isLogicallyModifiedComparedTo(dueToday))
    }

    @Test
    fun insuranceClaim_searchValidationBackupCsvAndConditionalPrintWorkCorrectly() {
        val regularOrder = RepairOrder(
            id = "reg-1",
            orderNo = "RO-101",
            customerName = "Anil Das",
            phone = "9876543210",
            vehicleRegNo = "BR11AA1010",
            jobType = JobType.CASH.label,
            surveyorPhone = "123" // Ignored when jobType is Cash / Regular
        )
        assertFalse(regularOrder.isInsuranceClaim())
        assertTrue(validateRequiredOrderFields(regularOrder).isValid)
        val regularHtml = A4PrintHelper.buildRepairOrderHtml(regularOrder, "")
        assertFalse(regularHtml.contains("Insurance Claim &amp; Surveyor"))

        val badSurveyorOrder = regularOrder.copy(
            jobType = JobType.INSURANCE.label,
            surveyorPhone = "12345"
        )
        assertTrue(badSurveyorOrder.isInsuranceClaim())
        val badValidation = validateRequiredOrderFields(badSurveyorOrder)
        assertFalse(badValidation.isValid)
        assertEquals("Enter a valid 10-digit surveyor mobile number", badValidation.surveyorPhoneError)

        val insOrder = RepairOrder(
            id = "ins-1",
            orderNo = "RO-102",
            customerName = "Pooja Kumari",
            phone = "9876543210",
            vehicleRegNo = "BR11INS99",
            carModel = "Mahindra XUV700",
            jobType = JobType.INSURANCE.label,
            policyType = PolicyType.CASHLESS.label,
            insuranceCompany = "ICICI Lombard",
            claimRefNo = "CLM-889900",
            policyNumber = "POL-776655",
            policyExpiryDate = "15/08/2027",
            surveyorName = "Ravi Shankar",
            surveyorPhone = "9123456789",
            surveyStage = SurveyStage.WORK_APPROVED.label
        )
        assertTrue(validateRequiredOrderFields(insOrder).isValid)
        assertTrue(insOrder.matchesSearchQuery("icici"))
        assertTrue(insOrder.matchesSearchQuery("clm-889900"))
        assertTrue(insOrder.matchesSearchQuery("pol-776655"))
        assertTrue(insOrder.matchesSearchQuery("ravi shankar"))

        val surveyorMsg = buildSurveyorWhatsAppMessage(insOrder)
        assertTrue(surveyorMsg.contains("Ravi Shankar"))
        assertTrue(surveyorMsg.contains("CLM-889900"))
        assertTrue(surveyorMsg.contains("Work Approved"))

        val csv = buildOrdersCsv(listOf(insOrder))
        assertTrue(csv.contains("\"Insurance Claim\""))
        assertTrue(csv.contains("\"Cashless\""))
        assertTrue(csv.contains("\"ICICI Lombard\""))
        assertTrue(csv.contains("\"Work Approved\""))

        val json = OrderBackupManager.exportOrdersToJson(listOf(insOrder))
        val restored = OrderBackupManager.importOrdersFromJson(json).getOrThrow().single()
        assertEquals(JobType.INSURANCE.label, restored.jobType)
        assertEquals(PolicyType.CASHLESS.label, restored.policyType)
        assertEquals("ICICI Lombard", restored.insuranceCompany)
        assertEquals("POL-776655", restored.policyNumber)
        assertEquals("15/08/2027", restored.policyExpiryDate)
        assertEquals("Ravi Shankar", restored.surveyorName)
        assertEquals("9123456789", restored.surveyorPhone)
        assertEquals(SurveyStage.WORK_APPROVED.label, restored.surveyStage)

        val insHtml = A4PrintHelper.buildRepairOrderHtml(insOrder, "")
        assertTrue(insHtml.contains("Insurance Claim &amp; Surveyor"))
        assertTrue(insHtml.contains("ICICI Lombard"))
        assertTrue(insHtml.contains("Work Approved"))
    }

    @Test
    fun buildVendorSummaries_respectsDeletedVendorKeysWithoutMutatingOrders() {
        val savedVendors = listOf(
            VendorProfile(id = "v1", name = "Sharma Spares", phone = "9800112233"),
            VendorProfile(id = "v2", name = "Purnea Glass", phone = "9900112233")
        )
        val orders = listOf(
            RepairOrder(
                id = "o1",
                orderNo = "RO-1",
                parts = listOf(
                    PartLine(partName = "Bumper", qty = 1.0, rate = 3500.0, vendorName = "Sharma Spares"),
                    PartLine(partName = "Windshield", qty = 1.0, rate = 6000.0, vendorName = "Purnea Glass")
                )
            )
        )

        val visible = buildVendorSummaries(
            orders = orders,
            savedVendors = savedVendors,
            deletedVendorKeys = listOf("sharma spares")
        )
        assertEquals(1, visible.size)
        assertEquals("Purnea Glass", visible.single().vendorName)
        assertEquals("Sharma Spares", orders.single().parts[0].vendorName)
    }

    @Test
    fun calculateOrderTotals_respectsMaterialReceiptToggleAndManualOverride() {
        val baseOrder = RepairOrder(
            id = "mat-ord-1",
            orderNo = "RO-120",
            workLines = listOf(WorkLine(description = "Door dent & paint", type = "Denting", amount = 2000.0)),
            materialUsages = listOf(
                OrderMaterialUsage(
                    materialId = "m1",
                    materialName = "Gypsum Screws",
                    sizeVariant = "1.5 inch",
                    stage = MaterialStage.ON_ARRIVAL.label,
                    qty = 100.0,
                    unitRate = 2.0 // 200 calculated
                ),
                OrderMaterialUsage(
                    materialId = "m2",
                    materialName = "Mahindra Push Locks",
                    stage = MaterialStage.DURING_REPAIR.label,
                    qty = 10.0,
                    unitRate = 20.0, // 200 calculated -> overridden to 300
                    overrideTotalAmount = 300.0
                )
            ),
            includeMaterialsInReceipt = false,
            payments = listOf(PaymentLine(amount = 2000.0))
        )

        val internalTotals = calculateOrderTotals(baseOrder)
        assertEquals(2000.0, internalTotals.baseRepairCost, 0.01)
        assertEquals(500.0, internalTotals.materialsCost, 0.01)
        assertEquals(2500.0, internalTotals.totalWithMaterials, 0.01)
        assertEquals(2000.0, internalTotals.totalAmount, 0.01)
        assertEquals(0.0, internalTotals.balanceDue, 0.01)
        assertEquals(PaymentStatus.PAID, internalTotals.paymentStatus)

        val hiddenHtml = A4PrintHelper.buildRepairOrderHtml(baseOrder, "")
        assertFalse(hiddenHtml.contains("Workshop Materials &amp; Consumables"))
        assertTrue(hiddenHtml.contains("TOTAL AMOUNT: ₹2,000"))

        val billedOrder = baseOrder.copy(includeMaterialsInReceipt = true)
        val billedTotals = calculateOrderTotals(billedOrder)
        assertEquals(2500.0, billedTotals.totalAmount, 0.01)
        assertEquals(500.0, billedTotals.balanceDue, 0.01)
        assertEquals(PaymentStatus.PART_PAID, billedTotals.paymentStatus)

        val billedHtml = A4PrintHelper.buildRepairOrderHtml(billedOrder, "")
        assertTrue(billedHtml.contains("Workshop Materials &amp; Consumables"))
        assertTrue(billedHtml.contains("Gypsum Screws (1.5 inch)"))
        assertTrue(billedHtml.contains("TOTAL AMOUNT: ₹2,500"))
        assertFalse(billedHtml.contains("On Arrival"))
        assertFalse(billedHtml.contains("During Active Repair"))
    }

    @Test
    fun computeMaterialStockDeltas_andCumulativeSummary_trackArrivalRepairAndDeleteRestore() {
        val arrival = OrderMaterialUsage(
            id = "u1",
            materialId = "mat-screw",
            materialName = "Gypsum Screws",
            sizeVariant = "1 inch",
            stage = MaterialStage.ON_ARRIVAL.label,
            qty = 20.0,
            unitRate = 2.0
        )
        val duringRepair = OrderMaterialUsage(
            id = "u2",
            materialId = "mat-screw",
            materialName = "Gypsum Screws",
            sizeVariant = "1 inch",
            stage = MaterialStage.DURING_REPAIR.label,
            qty = 15.0,
            unitRate = 2.0
        )
        val initialOrder = RepairOrder(
            id = "ord-stock",
            materialUsages = listOf(arrival, duringRepair)
        )

        val cumulative = summarizeCumulativeMaterials(initialOrder.materialUsages)
        assertEquals(1, cumulative.size)
        assertEquals(35.0, cumulative[0].totalQty, 0.01)
        assertEquals(20.0, cumulative[0].arrivalQty, 0.01)
        assertEquals(15.0, cumulative[0].repairQty, 0.01)
        assertEquals(70.0, cumulative[0].totalAmount, 0.01)

        // Initial save deducts 35
        val saveDelta = computeMaterialStockDeltas(null, initialOrder)
        assertEquals(35.0, saveDelta.getValue("mat-screw"), 0.01)

        // Edit increases repair qty from 15 to 25 => net deduction +10
        val editedOrder = initialOrder.copy(
            materialUsages = listOf(arrival, duringRepair.copy(qty = 25.0))
        )
        val editDelta = computeMaterialStockDeltas(initialOrder, editedOrder)
        assertEquals(10.0, editDelta.getValue("mat-screw"), 0.01)

        // Deleting order restores -45
        val deleteDelta = computeMaterialStockDeltas(editedOrder, null)
        assertEquals(-45.0, deleteDelta.getValue("mat-screw"), 0.01)
    }

    @Test
    fun categoryDeletionReassignment_andBackupMaterialRoundTrip_preserveData() {
        val mat = MaterialItem(
            id = "mat-1",
            name = "Gypsum Screws",
            category = "Custom Screws",
            sizeVariant = "2 inch",
            unitRate = 3.0,
            stockQty = 40.0,
            lowStockThreshold = 50.0
        )
        assertTrue(mat.isLowStock)
        val reassignedMat = reassignCategoryInMaterial(mat, "custom screws")
        assertEquals(UNCATEGORIZED_CATEGORY, reassignedMat?.category)

        val ord = RepairOrder(
            id = "ord-cat-1",
            orderNo = "RO-130",
            customerName = "Sunil Verma",
            phone = "9876543210",
            vehicleRegNo = "BR11MM1300",
            parts = listOf(PartLine(partName = "Clip", vendorCategory = "Custom Screws")),
            materialUsages = listOf(
                OrderMaterialUsage(
                    materialId = "mat-1",
                    materialName = "Gypsum Screws",
                    category = "Custom Screws",
                    sizeVariant = "2 inch",
                    stage = MaterialStage.ON_ARRIVAL.label,
                    qty = 30.0,
                    unitRate = 3.0,
                    overrideTotalAmount = 85.0
                )
            ),
            includeMaterialsInReceipt = true
        )
        val reassignedOrd = reassignCategoryInOrder(ord, "Custom Screws")!!
        assertEquals(UNCATEGORIZED_CATEGORY, reassignedOrd.parts[0].vendorCategory)
        assertEquals(UNCATEGORIZED_CATEGORY, reassignedOrd.materialUsages[0].category)

        val json = OrderBackupManager.exportOrdersToJson(listOf(reassignedOrd))
        val restored = OrderBackupManager.importOrdersFromJson(json).getOrThrow().single()
        assertTrue(restored.includeMaterialsInReceipt)
        assertEquals(1, restored.materialUsages.size)
        assertEquals(85.0, restored.materialUsages[0].effectiveAmount, 0.01)
        assertEquals("2 inch", restored.materialUsages[0].sizeVariant)

        val matJson = OrderBackupManager.serializeMaterial(mat)
        val restoredMat = OrderBackupManager.deserializeMaterial(matJson)
        assertEquals(mat.name, restoredMat.name)
        assertEquals(mat.stockQty, restoredMat.stockQty, 0.01)
        assertEquals(mat.lowStockThreshold, restoredMat.lowStockThreshold, 0.01)
    }

    @Test
    fun sizeRates_rateForSize_defaultsAndBackupRoundTrip_workCorrectly() {
        val screws = MaterialItem(
            id = "mat-screws-size",
            name = "Gypsum Screws",
            sizeVariant = "1 inch",
            unitRate = 2.0,
            sizeRates = mapOf(
                "1 inch" to 2.0,
                "1.5 inch" to 3.0,
                "2 inch" to 4.0,
                "2.5 inch" to 5.0
            )
        )
        assertEquals(2.0, screws.rateForSize("1 inch"), 0.01)
        assertEquals(3.0, screws.rateForSize("  1.5 INCH "), 0.01)
        assertEquals(4.0, screws.rateForSize("2 inch"), 0.01)
        assertEquals(5.0, screws.rateForSize("2.5 inch"), 0.01)
        assertEquals(2.0, screws.rateForSize("3 inch"), 0.01) // Falls back to default unitRate

        val defaults = buildDefaultWorkshopMaterials()
        val defaultScrews = defaults.first { it.name == "Gypsum Screws" }
        assertEquals(2.0, defaultScrews.rateForSize("1 inch"), 0.01)
        assertEquals(3.0, defaultScrews.rateForSize("1.5 inch"), 0.01)
        assertEquals(4.0, defaultScrews.rateForSize("2 inch"), 0.01)
        assertEquals(5.0, defaultScrews.rateForSize("2.5 inch"), 0.01)

        val defaultBolts = defaults.first { it.name == "10-Number Nut Bolts" }
        assertEquals(4.0, defaultBolts.rateForSize("8 No."), 0.01)
        assertEquals(5.0, defaultBolts.rateForSize("10 No."), 0.01)
        assertEquals(8.0, defaultBolts.rateForSize("12 No."), 0.01)

        val serialized = OrderBackupManager.serializeMaterial(screws)
        val deserialized = OrderBackupManager.deserializeMaterial(serialized)
        assertEquals(4, deserialized.sizeRates.size)
        assertEquals(3.0, deserialized.rateForSize("1.5 inch"), 0.01)
        assertEquals(5.0, deserialized.rateForSize("2.5 inch"), 0.01)
    }

    @Test
    fun hardwareSizeKindRules_enforceInchesScrews_noNutBoltsWashers_andNoSizeLocks() {
        assertEquals(MaterialSizeKind.SCREW_INCHES, inferMaterialSizeKind("Gypsum Screws", "Screws & Fasteners"))
        assertEquals(MaterialSizeKind.NUT_BOLT_WASHER_NO, inferMaterialSizeKind("10-Number Nut Bolts", "Nuts, Bolts & Washers"))
        assertEquals(MaterialSizeKind.NUT_BOLT_WASHER_NO, inferMaterialSizeKind("Heavy Washers", "Nuts, Bolts & Washers"))
        assertEquals(MaterialSizeKind.LOCK_NO_SIZE, inferMaterialSizeKind("Maruti Suzuki Push Locks", "Locks & Clips"))
        assertEquals(MaterialSizeKind.LOCK_NO_SIZE, inferMaterialSizeKind("Mahindra Padlock Set", "Locks & Clips"))

        assertTrue(isSizeAllowedForKind("1.5 inch", MaterialSizeKind.SCREW_INCHES))
        assertFalse(isSizeAllowedForKind("10 No.", MaterialSizeKind.SCREW_INCHES))
        assertTrue(isSizeAllowedForKind("10 No.", MaterialSizeKind.NUT_BOLT_WASHER_NO))
        assertFalse(isSizeAllowedForKind("1.5 inch", MaterialSizeKind.NUT_BOLT_WASHER_NO))
        assertFalse(isSizeAllowedForKind("1 inch", MaterialSizeKind.LOCK_NO_SIZE))
        assertFalse(isSizeAllowedForKind("10 No.", MaterialSizeKind.LOCK_NO_SIZE))

        val defaults = buildDefaultWorkshopMaterials()
        defaults.forEach { item ->
            val kind = inferMaterialSizeKind(item.name, item.category)
            when (kind) {
                MaterialSizeKind.LOCK_NO_SIZE -> {
                    assertEquals("", item.sizeVariant)
                    assertTrue(item.sizeRates.isEmpty())
                }
                MaterialSizeKind.NUT_BOLT_WASHER_NO -> {
                    assertTrue(item.sizeRates.keys.all { isSizeAllowedForKind(it, MaterialSizeKind.NUT_BOLT_WASHER_NO) })
                }
                MaterialSizeKind.SCREW_INCHES -> {
                    assertTrue(item.sizeRates.keys.all { isSizeAllowedForKind(it, MaterialSizeKind.SCREW_INCHES) })
                }
                MaterialSizeKind.CUSTOM -> Unit
            }
        }

        val pollutedLock = MaterialItem(
            id = "lock-1",
            name = "Maruti Suzuki Push Lock",
            category = "Locks & Clips",
            sizeVariant = "1.5 inch",
            unitRate = 18.0,
            sizeRates = mapOf("1.5 inch" to 20.0)
        )
        val sanitizedLock = sanitizeMaterialForSizeKind(pollutedLock)
        assertEquals("", sanitizedLock.sizeVariant)
        assertTrue(sanitizedLock.sizeRates.isEmpty())

        val pollutedOrder = RepairOrder(
            id = "ord-clean-lock",
            materialUsages = listOf(
                OrderMaterialUsage(
                    materialName = "Mahindra Padlocks",
                    category = "Locks & Clips",
                    sizeVariant = "10 No.",
                    qty = 4.0,
                    unitRate = 25.0
                )
            )
        ).compactForStorage()
        assertEquals("", pollutedOrder.materialUsages.single().sizeVariant)
    }

    @Test
    fun renameCategoryAndSizePreset_propagateAcrossMaterialsAndOrders() {
        val mat = MaterialItem(
            id = "m-ren",
            name = "Gypsum Screws",
            category = "Screws & Fasteners",
            sizeVariant = "1.5 inch",
            unitRate = 3.0,
            sizeRates = mapOf("1 inch" to 2.0, "1.5 inch" to 3.0)
        )
        val renamedMatCat = renameCategoryInMaterial(mat, "screws & fasteners", "Workshop Screws")!!
        assertEquals("Workshop Screws", renamedMatCat.category)

        val renamedMatSize = renameSizeInMaterial(renamedMatCat, MaterialSizeKind.SCREW_INCHES, "1.5 inch", "1.75 inch")!!
        assertEquals("1.75 inch", renamedMatSize.sizeVariant)
        assertEquals(3.0, renamedMatSize.rateForSize("1.75 inch"), 0.01)
        assertFalse(renamedMatSize.sizeRates.containsKey("1.5 inch"))

        val ord = RepairOrder(
            id = "o-ren",
            parts = listOf(PartLine(partName = "Panel", vendorCategory = "Screws & Fasteners")),
            materialUsages = listOf(
                OrderMaterialUsage(
                    materialName = "Gypsum Screws",
                    category = "Screws & Fasteners",
                    sizeVariant = "1.5 inch",
                    qty = 10.0,
                    unitRate = 3.0
                )
            )
        )
        val renamedOrd = renameCategoryInOrder(ord, "Screws & Fasteners", "Workshop Screws")!!
        assertEquals("Workshop Screws", renamedOrd.parts.single().vendorCategory)
        assertEquals("Workshop Screws", renamedOrd.materialUsages.single().category)
    }

    @Test
    fun buildOrdersFeedUiState_computesStatsFiltersPinnedSortAndHiddenSearchMatches() {
        val paidPinned = RepairOrder(
            id = "o-paid",
            orderNo = "RO-1",
            customerName = "Anil Sharma",
            vehicleRegNo = "BR-11-AA-1001",
            workStatus = WorkStatus.IN_PROGRESS.label,
            pinned = true,
            createdAtMillis = 1000L,
            workLines = listOf(
                WorkLine(
                    description = "Dent repair",
                    type = "Denting",
                    amount = 2000.0,
                    taskStatus = TaskProgressStatus.IN_PROGRESS.label
                )
            ),
            materialUsages = listOf(OrderMaterialUsage(materialName = "Gypsum Screws", qty = 50.0, unitRate = 2.0)),
            payments = listOf(PaymentLine(amount = 2000.0))
        )
        val unpaidUnpinned = RepairOrder(
            id = "o-due",
            orderNo = "RO-2",
            customerName = "Anil Kumar",
            vehicleRegNo = "BR-11-BB-2002",
            workStatus = WorkStatus.ESTIMATE_GIVEN.label,
            followUpStatus = FollowUpStatus.PAYMENT_DUE.label,
            pinned = false,
            createdAtMillis = 2000L,
            workLines = listOf(WorkLine(description = "Paint job", type = "Painting", amount = 4500.0)),
            materialUsages = listOf(OrderMaterialUsage(materialName = "Push Lock", qty = 10.0, unitRate = 20.0)),
            includeMaterialsInReceipt = true,
            payments = listOf(PaymentLine(amount = 1000.0))
        )

        val allFeed = OrdersViewModel.buildOrdersFeedUiState(
            allOrders = listOf(paidPinned, unpaidUnpinned),
            searchQuery = "",
            selectedStatusFilter = OrderListFilter.ALL,
            isDark = true
        )
        assertEquals(2, allFeed.allOrdersCount)
        assertEquals(1, allFeed.pinnedCount)
        assertEquals(1, allFeed.dashboardMetrics.inProgressCount)
        assertEquals(1, allFeed.dashboardMetrics.pendingCount)
        assertEquals(1, allFeed.dashboardMetrics.followUpCount)
        assertEquals(3700.0, allFeed.dashboardMetrics.totalDue, 0.01) // (4500 + 200) - 1000
        assertEquals(300.0, allFeed.dashboardMetrics.totalMaterialsCost, 0.01) // 100 + 200
        assertEquals(listOf("o-paid", "o-due"), allFeed.uiModels.map { it.orderId })
        assertEquals("₹100", allFeed.uiModels[0].materialsFormatted)
        assertEquals("Paid", allFeed.uiModels[0].paymentStatusLabel)
        assertEquals("Part Paid", allFeed.uiModels[1].paymentStatusLabel)
        assertTrue(allFeed.uiModels[1].showMarkPaid)
        assertTrue(allFeed.uiModels[1].markPaidLabels.isNotEmpty())
        assertEquals(buildWhatsAppUpdateMessage(paidPinned), allFeed.uiModels[0].whatsAppMessage)
        assertEquals(buildWhatsAppUpdateMessage(unpaidUnpinned), allFeed.uiModels[1].whatsAppMessage)

        val filteredFeed = OrdersViewModel.buildOrdersFeedUiState(
            allOrders = listOf(paidPinned, unpaidUnpinned),
            searchQuery = "Anil",
            selectedStatusFilter = OrderListFilter.DUE_UNPAID,
            isDark = false
        )
        assertEquals(listOf("o-due"), filteredFeed.uiModels.map { it.orderId })
        assertEquals(1, filteredFeed.hiddenSearchMatchCount)
    }

    @Test
    fun mergeTombstones_preservesLatestTimestampsAcrossRoomCloudAndPreferences() {
        val merged = WorkshopRepository.mergeTombstones(
            roomMap = mapOf("ord_1" to 1000L, "mat_1" to 2500L),
            cloudMap = mapOf("ord_1" to 3000L, "ord_2" to 4000L),
            prefIds = setOf("ord_1", "ord_3")
        )
        assertEquals(3000L, merged["ord_1"])
        assertEquals(4000L, merged["ord_2"])
        assertEquals(2500L, merged["mat_1"])
        assertEquals(Long.MAX_VALUE, merged["ord_3"])
    }

    @Test
    fun lumpSumDeal_calculateOrderTotals_computesItemizedSubtotalAdjustmentAndPaymentStatus() {
        val packageDiscountOrder = RepairOrder(
            id = "pkg-1",
            orderNo = "RO-201",
            workLines = listOf(
                WorkLine(description = "Left Door Dent", type = "Denting", amount = 4000.0),
                WorkLine(description = "Full Side Paint", type = "Painting", amount = 6500.0)
            ),
            additionalWorkLines = listOf(
                AdditionalWorkLine(description = "Bumper Touchup", amount = 1000.0)
            ),
            parts = listOf(
                PartLine(partName = "Door Beading", qty = 2.0, rate = 1250.0, suppliedBy = PartSuppliedBy.WORKSHOP.label),
                PartLine(partName = "Owner Emblem", qty = 1.0, rate = 900.0, suppliedBy = PartSuppliedBy.CUSTOMER.label)
            ),
            materialUsages = listOf(
                OrderMaterialUsage(materialId = "m1", materialName = "Putty", qty = 1.0, unitRate = 500.0)
            ),
            includeMaterialsInReceipt = false,
            isLumpSumDeal = true,
            lumpSumAmount = 12000.0,
            lumpSumReceiptMode = LumpSumReceiptMode.COMBINED_PACKAGE.name,
            payments = listOf(PaymentLine(amount = 7000.0))
        )

        val discountTotals = calculateOrderTotals(packageDiscountOrder)
        assertEquals(14000.0, discountTotals.itemizedSubtotal, 0.01) // 4000 + 6500 + 1000 + 2500
        assertEquals(-2000.0, discountTotals.packageAdjustment, 0.01)
        assertEquals(12000.0, discountTotals.baseRepairCost, 0.01)
        assertEquals(12000.0, discountTotals.totalAmount, 0.01)
        assertEquals(500.0, discountTotals.materialsCost, 0.01)
        assertEquals(12500.0, discountTotals.totalWithMaterials, 0.01)
        assertEquals(5000.0, discountTotals.balanceDue, 0.01)
        assertEquals(PaymentStatus.PART_PAID, discountTotals.paymentStatus)

        // Including materials adds materialsCost on top of lumpSumAmount
        val withMaterialsTotals = calculateOrderTotals(packageDiscountOrder.copy(includeMaterialsInReceipt = true))
        assertEquals(12500.0, withMaterialsTotals.totalAmount, 0.01)
        assertEquals(5500.0, withMaterialsTotals.balanceDue, 0.01)

        // Positive adjustment (e.g., work lines entered at ₹0)
        val zeroRatedOrder = packageDiscountOrder.copy(
            workLines = listOf(WorkLine(description = "Full Repaint", type = "Painting", amount = 0.0)),
            additionalWorkLines = emptyList(),
            parts = emptyList(),
            lumpSumAmount = 12000.0,
            payments = listOf(PaymentLine(amount = 12000.0))
        )
        val zeroTotals = calculateOrderTotals(zeroRatedOrder)
        assertEquals(0.0, zeroTotals.itemizedSubtotal, 0.01)
        assertEquals(12000.0, zeroTotals.packageAdjustment, 0.01)
        assertEquals(12000.0, zeroTotals.totalAmount, 0.01)
        assertEquals(0.0, zeroTotals.balanceDue, 0.01)
        assertEquals(PaymentStatus.PAID, zeroTotals.paymentStatus)
    }

    @Test
    fun lumpSumDeal_whatsAppAndPrintHtml_respectCombinedVsItemizedModes() {
        val baseOrder = RepairOrder(
            id = "pkg-msg-1",
            orderNo = "RO-202",
            customerName = "Rohan Gupta",
            vehicleRegNo = "BR-11-PP-1212",
            carModel = "Honda City",
            workLines = listOf(
                WorkLine(description = "Bonnet Denting", type = "Denting", amount = 4500.0),
                WorkLine(description = "Bonnet Painting", type = "Painting", amount = 6500.0)
            ),
            parts = listOf(
                PartLine(partName = "Front Grille", qty = 1.0, rate = 3000.0, suppliedBy = PartSuppliedBy.WORKSHOP.label)
            ),
            isLumpSumDeal = true,
            lumpSumAmount = 12000.0,
            lumpSumReceiptMode = LumpSumReceiptMode.COMBINED_PACKAGE.name,
            payments = listOf(PaymentLine(amount = 5000.0))
        )

        val combinedMsg = buildWhatsAppUpdateMessage(baseOrder)
        assertTrue(combinedMsg.contains("Bonnet Denting"))
        assertTrue(combinedMsg.contains("Front Grille (1x)"))
        assertTrue(combinedMsg.contains("*Package Total:* ₹12,000"))
        assertFalse(combinedMsg.contains("₹4,500"))
        assertFalse(combinedMsg.contains("₹6,500"))
        assertFalse(combinedMsg.contains("₹3,000"))

        val combinedHtml = A4PrintHelper.buildRepairOrderHtml(baseOrder, "")
        assertTrue(combinedHtml.contains("Single Total"))
        assertTrue(combinedHtml.contains("Package Total: ₹12,000"))
        assertTrue(combinedHtml.contains("TOTAL AMOUNT: ₹12,000"))
        assertTrue(combinedHtml.contains(">Included<"))
        assertFalse(combinedHtml.contains("₹4,500"))

        val itemizedOrder = baseOrder.copy(
            lumpSumReceiptMode = LumpSumReceiptMode.ITEMIZED_WITH_ADJUSTMENT.name
        )
        val itemizedMsg = buildWhatsAppUpdateMessage(itemizedOrder)
        assertTrue(itemizedMsg.contains("Bonnet Denting: ₹4,500"))
        assertTrue(itemizedMsg.contains("Front Grille (1x): ₹3,000"))
        assertTrue(itemizedMsg.contains("Itemized: ₹14,000"))
        assertTrue(itemizedMsg.contains("Package Discount: -₹2,000"))
        assertTrue(itemizedMsg.contains("*Package Total:* ₹12,000"))

        val itemizedHtml = A4PrintHelper.buildRepairOrderHtml(itemizedOrder, "")
        assertTrue(itemizedHtml.contains("₹4,500"))
        assertTrue(itemizedHtml.contains("Itemized Total: ₹14,000"))
        assertTrue(itemizedHtml.contains("Package Discount: -₹2,000"))
        assertTrue(itemizedHtml.contains("Package Total: ₹12,000"))

        // Legacy display strings remain backward-compatible
        assertEquals(
            LumpSumReceiptMode.COMBINED_PACKAGE,
            LumpSumReceiptMode.fromValue("Single Package Total")
        )
        assertEquals(
            LumpSumReceiptMode.ITEMIZED_WITH_ADJUSTMENT,
            LumpSumReceiptMode.fromValue("Itemized + Package Adjustment")
        )
    }

    @Test
    fun lumpSumDeal_backupRoundTripAndLegacyDefaults_preserveSafely() {
        val pkgOrder = RepairOrder(
            id = "pkg-bk-1",
            orderNo = "RO-203",
            customerName = "Neha Sinha",
            phone = "9876543210",
            vehicleRegNo = "br11ab2026",
            isLumpSumDeal = true,
            lumpSumAmount = 15500.0,
            lumpSumReceiptMode = LumpSumReceiptMode.ITEMIZED_WITH_ADJUSTMENT.name
        ).compactForStorage()

        assertTrue(pkgOrder.isLumpSumDeal)
        assertEquals(15500.0, pkgOrder.lumpSumAmount, 0.01)
        assertEquals(LumpSumReceiptMode.ITEMIZED_WITH_ADJUSTMENT.name, pkgOrder.lumpSumReceiptMode)

        val json = OrderBackupManager.exportOrdersToJson(listOf(pkgOrder))
        val restored = OrderBackupManager.importOrdersFromJson(json).getOrThrow().single()
        assertTrue(restored.isLumpSumDeal)
        assertEquals(15500.0, restored.lumpSumAmount, 0.01)
        assertEquals(LumpSumReceiptMode.ITEMIZED_WITH_ADJUSTMENT.name, restored.lumpSumReceiptMode)

        // Legacy JSON missing new fields deserializes with safe defaults
        val legacyJson = """
            [{"id":"legacy-1","orderNo":"RO-1","customerName":"Old Client","workLines":[{"description":"Dent","type":"Denting","amount":2000.0}]}]
        """.trimIndent()
        val legacyRestored = OrderBackupManager.importOrdersFromJson(legacyJson).getOrThrow().single()
        assertFalse(legacyRestored.isLumpSumDeal)
        assertEquals(0.0, legacyRestored.lumpSumAmount, 0.01)
        assertEquals(LumpSumReceiptMode.COMBINED_PACKAGE.name, legacyRestored.lumpSumReceiptMode)
        assertEquals(2000.0, calculateOrderTotals(legacyRestored).totalAmount, 0.01)
    }

    @Test
    fun localOrderRepository_persistsLumpSumColumnsAndOptionalPhone() = runBlocking {
        val stored = LinkedHashMap<String, RepairOrderEntity>()
        val flow = MutableStateFlow<List<RepairOrderEntity>>(emptyList())
        val fakeDao = object : RepairOrderDao {
            override fun observeAll(): Flow<List<RepairOrderEntity>> = flow
            override suspend fun getAllOnce(): List<RepairOrderEntity> = stored.values.toList()
            override suspend fun upsert(entity: RepairOrderEntity) {
                stored[entity.id] = entity
                flow.value = stored.values.toList()
            }
            override suspend fun upsertAll(entities: List<RepairOrderEntity>) {
                entities.forEach { stored[it.id] = it }
                flow.value = stored.values.toList()
            }
            override suspend fun deleteById(id: String) {
                stored.remove(id)
                flow.value = stored.values.toList()
            }
        }
        val repo = LocalOrderRepository(fakeDao)
        val pkgOrder = RepairOrder(
            id = "local-pkg-1",
            orderNo = "RO-500",
            customerName = "Amit Sharma",
            phone = "",
            vehicleRegNo = "BR11CD9999",
            workLines = listOf(WorkLine(description = "Side Dent & Paint", type = "Painting", amount = 8500.0)),
            isLumpSumDeal = true,
            lumpSumAmount = 12000.0,
            lumpSumReceiptMode = LumpSumReceiptMode.ITEMIZED_WITH_ADJUSTMENT.name
        )

        repo.saveOrder(pkgOrder).getOrThrow()

        val savedEntity = stored["local-pkg-1"]!!
        assertTrue(savedEntity.isLumpSumDeal)
        assertEquals(12000.0, savedEntity.lumpSumAmount, 0.01)
        assertEquals(LumpSumReceiptMode.ITEMIZED_WITH_ADJUSTMENT.name, savedEntity.lumpSumReceiptMode)

        val loaded = repo.getAllOrdersOnce().single()
        assertEquals("", loaded.phone)
        assertTrue(loaded.isLumpSumDeal)
        assertEquals(12000.0, loaded.lumpSumAmount, 0.01)
        assertEquals(LumpSumReceiptMode.ITEMIZED_WITH_ADJUSTMENT.name, loaded.lumpSumReceiptMode)

        // Simulate v5 -> v6 migrated row where columns hold SQL defaults while orderJson already stores lump-sum fields
        stored["local-pkg-1"] = savedEntity.copy(
            isLumpSumDeal = false,
            lumpSumAmount = 0.0,
            lumpSumReceiptMode = LumpSumReceiptMode.COMBINED_PACKAGE.name
        )
        val migratedLoaded = repo.getAllOrdersOnce().single()
        assertTrue(migratedLoaded.isLumpSumDeal)
        assertEquals(12000.0, migratedLoaded.lumpSumAmount, 0.01)
        assertEquals(LumpSumReceiptMode.ITEMIZED_WITH_ADJUSTMENT.name, migratedLoaded.lumpSumReceiptMode)
    }

    @Test
    fun paymentReceiptLayout_longAddressAndModelColour_alignsAndFitsWithinPageBounds() {
        val longCommaAddress =
            "Plot 42,Sector 7,Near Bus Stand,Main Bazar Road,Line Bazar,Purnea,Bihar,854301"
        assertTrue(longCommaAddress.length >= 75)

        val order = RepairOrder(
            id = "rcp-d4-1",
            orderNo = "RO-318",
            customerName = "Rajesh Kumar",
            phone = "9876543210",
            address = longCommaAddress,
            vehicleRegNo = "BR11PC6789",
            carModel = "JEEP NEW COMPASS LTD D O MT",
            colour = "EXOTICA RED+BLACK",
            workLines = listOf(
                WorkLine(description = "Full Side Dent & Paint", type = "Painting", amount = 14000.0)
            ),
            parts = listOf(
                PartLine(partName = "Door Cladding", qty = 1.0, rate = 3500.0, suppliedBy = PartSuppliedBy.WORKSHOP.label)
            ),
            isLumpSumDeal = true,
            lumpSumAmount = 15000.0,
            lumpSumReceiptMode = LumpSumReceiptMode.ITEMIZED_WITH_ADJUSTMENT.name,
            payments = listOf(
                PaymentLine(date = "10/12/2026", mode = "UPI", reference = "Advance", receivedBy = "Workshop", amount = 8000.0)
            )
        )

        val report = A4PrintHelper.auditPaymentReceiptLayoutGeometry(order)
        val minX = report.margin
        val maxX = report.pageWidth - report.margin

        // 1. All card rows and summary rows stay within printable page bounds
        (report.leftInfoRows + report.rightInfoRows).forEach { row ->
            assertTrue(row.labelLeftX >= minX)
            assertTrue(row.labelLeftX >= row.cardLeftBound)
            assertTrue(row.labelRightX < row.valueLeftX)
            assertTrue(row.valueRightX <= row.cardRightBound - 7.9f)
            assertTrue(row.valueRightX <= maxX)
        }

        // 2. ORDER BILL SUMMARY amounts right-align to exact same X as Package Total (zero shared TextPaint drift)
        val pkgAnchor = report.packageTotalRightAnchorX
        assertTrue(pkgAnchor != null)
        assertTrue(report.billSummaryRows.any { it.label == "Total Order Bill" })
        assertTrue(report.billSummaryRows.any { it.label == "Total Paid Till Date" })
        assertTrue(report.billSummaryRows.any { it.label == "Balance Due" })
        report.billSummaryRows.forEach { row ->
            assertTrue(row.labelAlignLeft)
            assertTrue(row.valueAlignRight)
            assertEquals(pkgAnchor!!, row.valueRightAnchorX, 0.01f)
            assertTrue(row.labelLeftX >= minX)
            assertTrue(row.valueRightAnchorX <= row.cardRightBound - 9f)
            assertTrue(row.valueRightAnchorX <= maxX)
        }

        // 3. Long comma-separated Address wraps safely and sits strictly right of its label
        val addressRow = report.leftInfoRows.first { it.label == "Address" }
        assertTrue(addressRow.wrappedValue.contains(",\u200B"))
        assertTrue(addressRow.labelRightX < addressRow.valueLeftX)
        assertTrue(addressRow.valueRightX <= addressRow.cardRightBound - 7.9f)

        // 4. Long Model / Colour sits strictly right of its label inside the card
        val modelRow = report.rightInfoRows.first { it.label == "Model / Colour" }
        assertEquals("JEEP NEW COMPASS LTD D O MT • EXOTICA RED+BLACK", modelRow.rawValue)
        assertTrue(modelRow.labelRightX < modelRow.valueLeftX)
        assertTrue(modelRow.valueRightX <= modelRow.cardRightBound - 7.9f)
    }
}
