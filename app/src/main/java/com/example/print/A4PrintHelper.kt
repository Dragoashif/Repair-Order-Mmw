package com.example.print

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.example.R
import com.example.model.AdditionalWorkLine
import com.example.model.LumpSumReceiptMode
import com.example.model.PartLine
import com.example.model.PaymentLine
import com.example.model.PaymentStatus
import com.example.model.PolicyType
import com.example.model.RepairOrder
import com.example.model.SurveyStage
import com.example.model.WorkLine
import com.example.domain.calculator.WorkshopInfo
import com.example.domain.calculator.calculateOrderTotals
import com.example.domain.calculator.convertAmountToIndianWords
import com.example.domain.calculator.formatInr
import com.example.domain.calculator.formatQty
import com.example.domain.calculator.isInsuranceClaim
import com.example.domain.calculator.todayDateString
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.max

object A4PrintHelper {

    private const val PAGE_WIDTH = 595f
    private const val PAGE_HEIGHT = 842f
    private const val MARGIN = 28f
    private const val FOOTER_RESERVE = 22f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2f
    private const val BOTTOM_LIMIT = PAGE_HEIGHT - MARGIN - FOOTER_RESERVE

    private fun clipText(text: String, paint: TextPaint, maxW: Float): String {
        return TextUtils.ellipsize(text, paint, maxW.coerceAtLeast(12f), TextUtils.TruncateAt.END).toString()
    }

    internal fun wrapCommaTokensForPdf(text: String): String {
        if (text.isEmpty() || !text.contains(',')) return text
        val sb = StringBuilder(text.length + 12)
        for (i in text.indices) {
            val ch = text[i]
            sb.append(ch)
            if (ch == ',' && i + 1 < text.length) {
                val next = text[i + 1]
                if (!next.isWhitespace() && next != '\u200B') {
                    sb.append('\u200B')
                }
            }
        }
        return sb.toString()
    }

    internal data class TwoColumnCardRowBounds(
        val maxValW: Float,
        val valueLeftBound: Float,
        val valueRightBound: Float
    )

    internal fun computeTwoColumnCardBounds(
        cardX: Float,
        cardW: Float,
        cardPad: Float,
        labelW: Float
    ): TwoColumnCardRowBounds {
        val maxValW = (cardW - cardPad * 2f - labelW - 10f - 3f).coerceAtLeast(56f)
        val valueLeftBound = cardX + cardPad + labelW + 6f
        val valueRightBound = cardX + cardW - cardPad
        return TwoColumnCardRowBounds(
            maxValW = maxValW,
            valueLeftBound = valueLeftBound,
            valueRightBound = valueRightBound
        )
    }

    internal data class ReceiptCardRowMetrics(
        val label: String,
        val rawValue: String,
        val wrappedValue: String,
        val labelLeftX: Float,
        val labelRightX: Float,
        val valueLeftX: Float,
        val valueRightX: Float,
        val cardLeftBound: Float,
        val cardRightBound: Float
    )

    internal data class ReceiptBillSummaryRowMetrics(
        val label: String,
        val value: String,
        val isBoldLabel: Boolean,
        val labelAlignLeft: Boolean,
        val valueAlignRight: Boolean,
        val labelLeftX: Float,
        val valueRightAnchorX: Float,
        val cardLeftBound: Float,
        val cardRightBound: Float
    )

    internal data class PaymentReceiptLayoutAuditReport(
        val pageWidth: Float,
        val pageHeight: Float,
        val margin: Float,
        val leftInfoRows: List<ReceiptCardRowMetrics>,
        val rightInfoRows: List<ReceiptCardRowMetrics>,
        val billSummaryRows: List<ReceiptBillSummaryRowMetrics>,
        val packageTotalRightAnchorX: Float?
    )

    internal fun buildReceiptBillRows(order: RepairOrder): Pair<List<Pair<String, String>>, Int> {
        val totals = calculateOrderTotals(order)
        val isLumpSum = order.isLumpSumDeal
        val lumpSumMode = LumpSumReceiptMode.fromValue(order.lumpSumReceiptMode)
        val isCombinedPackage = isLumpSum && lumpSumMode == LumpSumReceiptMode.COMBINED_PACKAGE
        val workLabour = totals.denting + totals.painting + totals.mechanical + totals.wiring +
            totals.interior + totals.exterior + totals.other
        val includeMatReceiptLine = order.includeMaterialsInReceipt && totals.materialsCost > 0.004
        val billRows: List<Pair<String, String>> = when {
            isLumpSum && isCombinedPackage -> buildList {
                add("Package Total" to formatInr(totals.baseRepairCost))
                if (includeMatReceiptLine) {
                    add("Workshop Materials" to formatInr(totals.materialsCost))
                }
                add("Total Order Bill" to formatInr(totals.totalAmount))
                add("Total Paid Till Date" to formatInr(totals.totalReceived))
                add("Balance Due" to formatInr(totals.balanceDue))
            }
            isLumpSum -> buildList {
                add("Work & Labour" to formatInr(workLabour))
                add("Additional Work" to formatInr(totals.additionalWork))
                add("Parts Billed" to formatInr(totals.partsBilled))
                add("Itemized Total" to formatInr(totals.itemizedSubtotal))
                val adjLabel = if (totals.packageAdjustment < -0.004) {
                    "Package Discount"
                } else {
                    "Package Adjustment"
                }
                val adjValue = if (totals.packageAdjustment > 0.004) {
                    "+${formatInr(totals.packageAdjustment)}"
                } else {
                    formatInr(totals.packageAdjustment)
                }
                add(adjLabel to adjValue)
                add("Package Total" to formatInr(totals.baseRepairCost))
                if (includeMatReceiptLine) {
                    add("Workshop Materials" to formatInr(totals.materialsCost))
                }
                add("Total Order Bill" to formatInr(totals.totalAmount))
                add("Total Paid Till Date" to formatInr(totals.totalReceived))
                add("Balance Due" to formatInr(totals.balanceDue))
            }
            else -> buildList {
                add("Work & Labour" to formatInr(workLabour))
                add("Additional Work" to formatInr(totals.additionalWork))
                add("Parts Billed" to formatInr(totals.partsBilled))
                if (includeMatReceiptLine) {
                    add("Workshop Materials" to formatInr(totals.materialsCost))
                }
                add("Total Order Bill" to formatInr(totals.totalAmount))
                add("Total Paid Till Date" to formatInr(totals.totalReceived))
                add("Balance Due" to formatInr(totals.balanceDue))
            }
        }
        val boldBillRowStartIdx = when {
            isLumpSum && isCombinedPackage -> if (includeMatReceiptLine) 2 else 1
            isLumpSum -> 5
            else -> if (includeMatReceiptLine) 4 else 3
        }
        return billRows to boldBillRowStartIdx
    }

    internal fun buildReceiptInfoCardItems(order: RepairOrder): Pair<List<Pair<String, String>>, List<Pair<String, String>>> {
        val leftItems = buildList {
            add("Customer Name" to order.customerName.ifBlank { "Not provided" })
            add("Phone" to order.phone.ifBlank { "Not provided" })
            if (order.address.isNotBlank()) add("Address" to order.address)
            add("Order Ref." to order.orderNo.ifBlank { "Pending" })
            add("Work Status" to order.workStatus.ifBlank { "Pending" })
        }
        val rightItems = buildList {
            add("Reg. Number" to order.vehicleRegNo.ifBlank { "Not provided" })
            val modelColour = listOf(order.carModel, order.colour).filter { it.isNotBlank() }.joinToString(" • ")
            if (modelColour.isNotBlank()) add("Model / Colour" to modelColour)
            if (order.engineNo.isNotBlank()) add("Engine No." to order.engineNo)
            if (order.chassisNo.isNotBlank()) add("Chassis No." to order.chassisNo)
            add("Order Date" to order.date.ifBlank { todayDateString() })
        }
        return leftItems to rightItems
    }

    /**
     * Pure JVM layout verification mirror of [executePaymentReceiptLayout] & [drawTwoColumnInfoCards]
     * using the exact column math, paint-isolation rules, and wrapping bounds without requiring native Canvas.
     */
    internal fun auditPaymentReceiptLayoutGeometry(
        order: RepairOrder,
        measureText: (text: String, textSize: Float, isBold: Boolean) -> Float = { txt, sz, bold ->
            txt.length * sz * (if (bold) 0.58f else 0.54f)
        }
    ): PaymentReceiptLayoutAuditReport {
        val (leftItems, rightItems) = buildReceiptInfoCardItems(order)
        val colGap = 10f
        val cardW = (CONTENT_WIDTH - colGap) / 2f
        val leftCardX = MARGIN
        val rightCardX = MARGIN + cardW + colGap
        val cardPad = 8f
        val maxLabelW = (cardW - cardPad * 2f) * 0.44f

        fun auditCard(cardX: Float, items: List<Pair<String, String>>): List<ReceiptCardRowMetrics> {
            return items.map { (lbl, rawVal) ->
                val cleanVal = rawVal.ifBlank { "Not provided" }
                val wrapped = wrapCommaTokensForPdf(cleanVal)
                val labelW = measureText(lbl, 7.6f, false).coerceAtMost(maxLabelW)
                val bounds = computeTwoColumnCardBounds(cardX, cardW, cardPad, labelW)
                val rawMeasuredW = measureText(wrapped, 7.7f, true)
                val renderedW = rawMeasuredW.coerceAtMost(bounds.maxValW)
                val valX = max(bounds.valueLeftBound, bounds.valueRightBound - renderedW)
                val valRight = (valX + renderedW).coerceAtMost(bounds.valueRightBound)
                ReceiptCardRowMetrics(
                    label = lbl,
                    rawValue = cleanVal,
                    wrappedValue = wrapped,
                    labelLeftX = cardX + cardPad,
                    labelRightX = cardX + cardPad + labelW,
                    valueLeftX = valX,
                    valueRightX = valRight,
                    cardLeftBound = cardX,
                    cardRightBound = cardX + cardW
                )
            }
        }

        val leftSumW = CONTENT_WIDTH * 0.48f
        val leftSumX = MARGIN
        val (billRows, boldStartIdx) = buildReceiptBillRows(order)
        val billMetrics = billRows.mapIndexed { idx, (lbl, value) ->
            // Mirrors isolated billLabelPaint/billLabelBoldPaint (always LEFT) and billValuePaint (always RIGHT)
            ReceiptBillSummaryRowMetrics(
                label = lbl,
                value = value,
                isBoldLabel = idx >= boldStartIdx,
                labelAlignLeft = true,
                valueAlignRight = true,
                labelLeftX = leftSumX + 10f,
                valueRightAnchorX = leftSumX + leftSumW - 10f,
                cardLeftBound = leftSumX,
                cardRightBound = leftSumX + leftSumW
            )
        }
        val pkgAnchor = billMetrics.firstOrNull { it.label == "Package Total" }?.valueRightAnchorX
        return PaymentReceiptLayoutAuditReport(
            pageWidth = PAGE_WIDTH,
            pageHeight = PAGE_HEIGHT,
            margin = MARGIN,
            leftInfoRows = auditCard(leftCardX, leftItems),
            rightInfoRows = auditCard(rightCardX, rightItems),
            billSummaryRows = billMetrics,
            packageTotalRightAnchorX = pkgAnchor
        )
    }

    fun printRepairOrder(
        context: Context,
        order: RepairOrder,
        onError: (String) -> Unit = {}
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            onError("Print service is not available on this device.")
            return
        }

        try {
            val safeOrderNo = order.orderNo.ifBlank { "Order" }
            val jobName = "RepairOrder_$safeOrderNo"
            val attributes = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setResolution(PrintAttributes.Resolution("pdf", "pdf", 300, 300))
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                .build()

            printManager.print(
                jobName,
                A4RepairOrderPrintAdapter(context.applicationContext, order),
                attributes
            )
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Unable to open print preview.")
        }
    }

    fun printPaymentReceipt(
        context: Context,
        order: RepairOrder,
        selectedPayment: PaymentLine? = null,
        onError: (String) -> Unit = {}
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            onError("Print service is not available on this device.")
            return
        }

        try {
            val safeOrderNo = order.orderNo.ifBlank { "Order" }
            val jobName = "RepairOrder_Receipt_$safeOrderNo"
            val attributes = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setResolution(PrintAttributes.Resolution("pdf", "pdf", 300, 300))
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                .build()

            printManager.print(
                jobName,
                A4PaymentReceiptPrintAdapter(context.applicationContext, order, selectedPayment),
                attributes
            )
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Unable to open receipt print preview.")
        }
    }

    private class A4PaymentReceiptPrintAdapter(
        private val context: Context,
        private val order: RepairOrder,
        private val selectedPayment: PaymentLine?
    ) : PrintDocumentAdapter() {

        private var printAttributes: PrintAttributes? = null

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            printAttributes = newAttributes
            val safeOrderNo = order.orderNo.ifBlank { "Order" }
            val pageCount = countPaymentReceiptPages(context, order, selectedPayment)
            val info = PrintDocumentInfo.Builder("RepairOrder_Receipt_$safeOrderNo.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(pageCount)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            val attrs = printAttributes ?: PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()

            val pdfDoc = PrintedPdfDocument(context, attrs)
            try {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                renderPaymentReceiptPdf(context, pdfDoc, order, selectedPayment)
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                FileOutputStream(destination.fileDescriptor).use { out ->
                    pdfDoc.writeTo(out)
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: IOException) {
                callback.onWriteFailed(e.localizedMessage ?: "Failed to write receipt PDF")
            } catch (e: Exception) {
                callback.onWriteFailed(e.localizedMessage ?: "Failed to render receipt A4 page")
            } finally {
                pdfDoc.close()
            }
        }
    }

    private class A4RepairOrderPrintAdapter(
        private val context: Context,
        private val order: RepairOrder
    ) : PrintDocumentAdapter() {

        private var printAttributes: PrintAttributes? = null

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            printAttributes = newAttributes
            val safeOrderNo = order.orderNo.ifBlank { "Order" }
            val pageCount = countRepairOrderPages(context, order)
            val info = PrintDocumentInfo.Builder("RepairOrder_$safeOrderNo.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(pageCount)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            val attrs = printAttributes ?: PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()

            val pdfDoc = PrintedPdfDocument(context, attrs)
            try {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                renderRepairOrderPdf(context, pdfDoc, order)
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                FileOutputStream(destination.fileDescriptor).use { out ->
                    pdfDoc.writeTo(out)
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: IOException) {
                callback.onWriteFailed(e.localizedMessage ?: "Failed to write PDF")
            } catch (e: Exception) {
                callback.onWriteFailed(e.localizedMessage ?: "Failed to render A4 page")
            } finally {
                pdfDoc.close()
            }
        }
    }

    private class PdfPalette {
        val brandBlack = Color.rgb(17, 17, 17)
        val brandRed = Color.rgb(198, 40, 40)
        val brandAmber = Color.rgb(249, 168, 37)
        val highlightYellow = Color.rgb(255, 193, 7)
        val mutedText = Color.rgb(92, 98, 112)
        val cardBorderColor = Color.rgb(214, 218, 226)
        val rowDividerColor = Color.rgb(228, 231, 237)
        val warmDashColor = Color.rgb(232, 212, 168)
        val zebraFill = Color.rgb(249, 250, 252)
        val subHeaderFill = Color.rgb(242, 241, 236)

        val sansRegular: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        val sansBold: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)

        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cardBorderColor
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val rowBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = rowDividerColor
            style = Paint.Style.STROKE
            strokeWidth = 0.55f
        }
        val warmDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = warmDashColor
            style = Paint.Style.STROKE
            strokeWidth = 0.6f
        }
        val blackFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 23, 31)
            style = Paint.Style.FILL
        }
        val zebraFillPaint = Paint().apply {
            color = zebraFill
            style = Paint.Style.FILL
        }
        val subHeaderPaint = Paint().apply {
            color = subHeaderFill
            style = Paint.Style.FILL
        }
        val yellowFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = highlightYellow
            style = Paint.Style.FILL
        }
        val softCreamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(250, 249, 246)
            style = Paint.Style.FILL
        }
        val sigLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(60, 65, 75)
            style = Paint.Style.STROKE
            strokeWidth = 0.85f
        }

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brandBlack
            typeface = sansRegular
            textSize = 8.4f
            isLinearText = true
            isSubpixelText = true
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            typeface = sansRegular
            textSize = 7.6f
            isLinearText = true
            isSubpixelText = true
        }
        val boldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brandBlack
            typeface = sansBold
            textSize = 8.4f
            isLinearText = true
            isSubpixelText = true
        }
        val whiteBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = sansBold
            textSize = 7.8f
            isLinearText = true
            isSubpixelText = true
        }
    }

    private class PaginatedPdfWriter(
        private val pdfDoc: PdfDocument?,
        private val totalPagesKnown: Int,
        private val continuationLabel: String,
        private val p: PdfPalette
    ) {
        var pageIndex = 0
            private set
        var y = MARGIN
        private var currentPage: PdfDocument.Page? = null
        var canvas: Canvas = Canvas()
            private set

        fun startFirstPage() {
            beginPage(drawContinuationHeader = false)
        }

        fun ensureSpace(requiredHeight: Float, onNewPage: (() -> Unit)? = null) {
            if (y + requiredHeight > BOTTOM_LIMIT && y > MARGIN + 40f) {
                startNextPage()
                onNewPage?.invoke()
            }
        }

        fun startNextPage() {
            finishCurrentPage()
            beginPage(drawContinuationHeader = true)
        }

        fun finishAll() {
            finishCurrentPage()
        }

        private fun beginPage(drawContinuationHeader: Boolean) {
            pageIndex += 1
            if (pdfDoc != null) {
                val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH.toInt(), PAGE_HEIGHT.toInt(), pageIndex).create()
                val started = pdfDoc.startPage(info)
                currentPage = started
                canvas = started.canvas
                canvas.drawColor(Color.WHITE)
            }
            y = MARGIN
            if (drawContinuationHeader) {
                if (pdfDoc != null) {
                    val contPaint = TextPaint(p.mutedPaint).apply {
                        textAlign = Paint.Align.LEFT
                        textSize = 7.8f
                        isLinearText = true
                        isSubpixelText = true
                    }
                    val contTitle = clipText("${WorkshopInfo.NAME.uppercase()} • $continuationLabel", contPaint, CONTENT_WIDTH)
                    canvas.drawText(
                        contTitle,
                        MARGIN,
                        y + 9f,
                        contPaint
                    )
                    canvas.drawLine(MARGIN, y + 14f, PAGE_WIDTH - MARGIN, y + 14f, p.rowBorderPaint)
                }
                y += 20f
            }
        }

        private fun finishCurrentPage() {
            val page = currentPage ?: return
            if (pdfDoc != null && totalPagesKnown > 0) {
                val footerLeftPaint = TextPaint(p.mutedPaint).apply {
                    textSize = 7.6f
                    textAlign = Paint.Align.LEFT
                    isLinearText = true
                    isSubpixelText = true
                }
                val footerLeft = clipText("${WorkshopInfo.NAME} • Official Document", footerLeftPaint, CONTENT_WIDTH * 0.65f)
                canvas.drawText(
                    footerLeft,
                    MARGIN,
                    PAGE_HEIGHT - MARGIN + 6f,
                    footerLeftPaint
                )
                val footerRightPaint = TextPaint(p.mutedPaint).apply {
                    textSize = 7.6f
                    textAlign = Paint.Align.RIGHT
                    isLinearText = true
                    isSubpixelText = true
                }
                val footerRight = clipText("Page $pageIndex of $totalPagesKnown", footerRightPaint, CONTENT_WIDTH * 0.35f)
                canvas.drawText(
                    footerRight,
                    PAGE_WIDTH - MARGIN,
                    PAGE_HEIGHT - MARGIN + 6f,
                    footerRightPaint
                )
            }
            pdfDoc?.finishPage(page)
            currentPage = null
        }
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        widthPx: Float,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): StaticLayout {
        val safeW = widthPx.toInt().coerceAtLeast(24)
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, safeW)
            .setAlignment(align)
            .setLineSpacing(1.4f, 1.0f)
            .setIncludePad(false)
            .build()
    }

    private fun drawBoundedDocumentHeader(
        canvas: Canvas?,
        p: PdfPalette,
        logoBitmap: Bitmap?,
        rightLine1: String,
        rightLine2: String,
        docTitle: String,
        statusPillText: String
    ): Float {
        val left = MARGIN
        val right = PAGE_WIDTH - MARGIN
        val sideW = 112f
        val centerLeft = left + sideW + 8f
        val centerRight = right - sideW - 8f
        val centerW = (centerRight - centerLeft).coerceAtLeast(180f)
        val centerX = (centerLeft + centerRight) / 2f

        var y = MARGIN

        // Left bounded column: GSTIN
        if (canvas != null) {
            val gstLabelPaint = TextPaint(p.mutedPaint).apply {
                textAlign = Paint.Align.LEFT
                textSize = 7.2f
                isLinearText = true
                isSubpixelText = true
            }
            canvas.drawText(clipText("GSTIN", gstLabelPaint, sideW), left, y + 8f, gstLabelPaint)
            val gstValuePaint = TextPaint(p.boldPaint).apply {
                textAlign = Paint.Align.LEFT
                textSize = 7.8f
                isLinearText = true
                isSubpixelText = true
            }
            val clippedGstin = clipText(WorkshopInfo.GSTIN, gstValuePaint, sideW)
            canvas.drawText(clippedGstin, left, y + 18f, gstValuePaint)
        }

        // Right bounded column: Order/Receipt No & Date
        val rightColPaintBold = TextPaint(p.boldPaint).apply {
            textSize = 8.0f
            isLinearText = true
            isSubpixelText = true
        }
        val rightColPaintReg = TextPaint(p.textPaint).apply {
            textSize = 7.8f
            isLinearText = true
            isSubpixelText = true
        }
        val rLayout1 = buildLayout(rightLine1, rightColPaintBold, sideW, Layout.Alignment.ALIGN_OPPOSITE)
        val rLayout2 = buildLayout(rightLine2, rightColPaintReg, sideW, Layout.Alignment.ALIGN_OPPOSITE)
        if (canvas != null) {
            canvas.save()
            canvas.translate(right - sideW, y)
            rLayout1.draw(canvas)
            canvas.translate(0f, rLayout1.height + 2f)
            rLayout2.draw(canvas)
            canvas.restore()
        }
        val rightColH = (rLayout1.height + rLayout2.height + 4).toFloat()

        // Center bounded zone: Logo + Title + Address + Contact
        var cy = y
        val titleText = WorkshopInfo.NAME.uppercase()
        var titleSize = 11.8f
        val titlePaint = TextPaint(p.boldPaint).apply {
            textSize = titleSize
            isLinearText = true
            isSubpixelText = true
        }
        while (titlePaint.measureText(titleText) > centerW - 60f && titleSize > 9.0f) {
            titleSize -= 0.4f
            titlePaint.textSize = titleSize
        }

        val titleW = titlePaint.measureText(titleText)
        val logoH = 22f
        val logoW = if (logoBitmap != null) {
            val aspect = logoBitmap.width.toFloat() / logoBitmap.height.coerceAtLeast(1).toFloat()
            (logoH * aspect).coerceAtMost((centerW - titleW - 10f).coerceAtLeast(36f))
        } else 0f

        if (canvas != null) {
            if (logoBitmap != null && logoW + 6f + titleW <= centerW) {
                val groupLeft = centerX - (logoW + 6f + titleW) / 2f
                val destRect = RectF(groupLeft, cy, groupLeft + logoW, cy + logoH)
                canvas.drawBitmap(logoBitmap, null, destRect, null)
                titlePaint.textAlign = Paint.Align.LEFT
                val clippedBrandTitle = clipText(titleText, titlePaint, centerW - logoW - 6f)
                canvas.drawText(clippedBrandTitle, groupLeft + logoW + 6f, cy + 15f, titlePaint)
            } else {
                titlePaint.textAlign = Paint.Align.CENTER
                canvas.drawText(
                    clipText(titleText, titlePaint, centerW),
                    centerX,
                    cy + 15f,
                    titlePaint
                )
            }
        }
        cy += 23f

        val centerMetaPaint = TextPaint(p.mutedPaint).apply {
            textSize = 7.4f
            isLinearText = true
            isSubpixelText = true
        }
        val addrLayout = buildLayout(WorkshopInfo.ADDRESS, centerMetaPaint, centerW, Layout.Alignment.ALIGN_CENTER)
        val contactLayout = buildLayout(
            "Mobile: ${WorkshopInfo.MOBILE} • ${WorkshopInfo.EMAIL}",
            centerMetaPaint,
            centerW,
            Layout.Alignment.ALIGN_CENTER
        )
        if (canvas != null) {
            canvas.save()
            canvas.translate(centerLeft, cy)
            addrLayout.draw(canvas)
            canvas.translate(0f, addrLayout.height + 2f)
            contactLayout.draw(canvas)
            canvas.restore()
        }
        cy += addrLayout.height + contactLayout.height + 4f

        y = max(y + max(rightColH, 26f), cy) + 4f

        // Document Title + Crimson-to-Amber Accent Line + Status Pill
        val bigTitlePaint = TextPaint(p.boldPaint).apply {
            textSize = 13.0f
            textAlign = Paint.Align.LEFT
            isLinearText = true
            isSubpixelText = true
        }
        val pillW = 114f
        val pillH = 16f
        val safeDocTitle = clipText(docTitle, bigTitlePaint, CONTENT_WIDTH - pillW - 14f)
        val titleWidth = bigTitlePaint.measureText(safeDocTitle)
        val pillRect = RectF(right - pillW, y + 1f, right, y + 1f + pillH)
        if (canvas != null) {
            canvas.drawText(safeDocTitle, left, y + 13f, bigTitlePaint)
            canvas.drawRoundRect(pillRect, 8f, 8f, p.cardBorderPaint)
            val pillTextPaint = TextPaint(p.boldPaint).apply {
                textSize = 7.4f
                textAlign = Paint.Align.CENTER
                isLinearText = true
                isSubpixelText = true
            }
            val fm = pillTextPaint.fontMetrics
            val pillCenterY = pillRect.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(
                clipText(statusPillText.uppercase(), pillTextPaint, pillW - 12f),
                pillRect.centerX(),
                pillCenterY,
                pillTextPaint
            )

            val gradStartX = left + titleWidth + 10f
            val gradEndX = pillRect.left - 10f
            if (gradEndX > gradStartX + 12f) {
                val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2.2f
                    shader = LinearGradient(
                        gradStartX, y + 9f, gradEndX, y + 9f,
                        intArrayOf(p.brandRed, Color.rgb(229, 83, 25), p.brandAmber),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawLine(gradStartX, y + 9f, gradEndX, y + 9f, gradPaint)
            }
        }
        return y + 23f
    }

    private fun drawTwoColumnInfoCards(
        canvas: Canvas?,
        p: PdfPalette,
        yTop: Float,
        leftTitle: String,
        leftItems: List<Pair<String, String>>,
        rightTitle: String,
        rightItems: List<Pair<String, String>>
    ): Float {
        val left = MARGIN
        val colGap = 10f
        val cardW = (CONTENT_WIDTH - colGap) / 2f
        val rightCardX = left + cardW + colGap
        val cardPad = 8f

        val cardHeaderPaint = TextPaint(p.mutedPaint).apply {
            textAlign = Paint.Align.LEFT
            textSize = 7.0f
            isLinearText = true
            isSubpixelText = true
        }
        val labelPaint = TextPaint(p.textPaint).apply {
            textSize = 7.6f
            textAlign = Paint.Align.LEFT
            isLinearText = true
            isSubpixelText = true
        }
        val valPaint = TextPaint(p.boldPaint).apply {
            textSize = 7.7f
            isLinearText = true
            isSubpixelText = true
        }

        data class MeasuredRow(
            val label: String,
            val labelW: Float,
            val valueLayout: StaticLayout,
            val height: Float
        )

        val maxLabelW = (cardW - cardPad * 2f) * 0.44f

        fun measureCard(items: List<Pair<String, String>>): Pair<List<MeasuredRow>, Float> {
            val rows = items.map { (lbl, rawVal) ->
                val cleanVal = wrapCommaTokensForPdf(rawVal.ifBlank { "Not provided" })
                val clippedLbl = clipText(lbl, labelPaint, maxLabelW)
                val labelW = labelPaint.measureText(clippedLbl)
                val bounds = computeTwoColumnCardBounds(cardX = 0f, cardW = cardW, cardPad = cardPad, labelW = labelW)
                val layout = buildLayout(cleanVal, valPaint, bounds.maxValW, Layout.Alignment.ALIGN_OPPOSITE)
                val rowH = max(12.5f, layout.height.toFloat() + 4f)
                MeasuredRow(clippedLbl, labelW, layout, rowH)
            }
            val totalH = 19f + rows.sumOf { it.height.toDouble() }.toFloat() + 5f
            return rows to totalH
        }

        val (leftRows, leftH) = measureCard(leftItems)
        val (rightRows, rightH) = measureCard(rightItems)
        val cardH = max(leftH, rightH)

        if (canvas != null) {
            canvas.drawRoundRect(RectF(left, yTop, left + cardW, yTop + cardH), 6f, 6f, p.cardBorderPaint)
            canvas.drawRoundRect(RectF(rightCardX, yTop, rightCardX + cardW, yTop + cardH), 6f, 6f, p.cardBorderPaint)

            fun paintCard(cardX: Float, title: String, rows: List<MeasuredRow>) {
                canvas.drawText(
                    clipText(title, cardHeaderPaint, cardW - cardPad * 2f),
                    cardX + cardPad,
                    yTop + 12f,
                    cardHeaderPaint
                )

                var iy = yTop + 18f
                rows.forEachIndexed { idx, row ->
                    canvas.drawText(row.label, cardX + cardPad, iy + 9.5f, labelPaint)

                    val bounds = computeTwoColumnCardBounds(cardX, cardW, cardPad, row.labelW)
                    val valX = max(bounds.valueLeftBound, bounds.valueRightBound - row.valueLayout.width)
                    canvas.save()
                    canvas.clipRect(bounds.valueLeftBound, iy, bounds.valueRightBound, iy + row.height)
                    canvas.translate(valX, iy + 1.5f)
                    row.valueLayout.draw(canvas)
                    canvas.restore()

                    if (idx < rows.lastIndex) {
                        canvas.drawLine(
                            cardX + cardPad,
                            iy + row.height - 0.5f,
                            cardX + cardW - cardPad,
                            iy + row.height - 0.5f,
                            p.warmDividerPaint
                        )
                    }
                    iy += row.height
                }
            }

            paintCard(left, leftTitle, leftRows)
            paintCard(rightCardX, rightTitle, rightRows)
        }

        return yTop + cardH + 8f
    }

    private fun drawInsuranceClaimCard(
        canvas: Canvas?,
        p: PdfPalette,
        yTop: Float,
        order: RepairOrder
    ): Float {
        val leftItems = buildList {
            add("Policy Type" to PolicyType.fromLabel(order.policyType).label)
            if (order.insuranceCompany.isNotBlank()) add("Insurance Co." to order.insuranceCompany)
            if (order.claimRefNo.isNotBlank()) add("Claim Number" to order.claimRefNo)
            if (order.policyNumber.isNotBlank()) add("Policy Number" to order.policyNumber)
        }
        val rightItems = buildList {
            add("Survey Stage" to SurveyStage.fromLabel(order.surveyStage).label)
            if (order.policyExpiryDate.isNotBlank()) add("Policy Expiry" to order.policyExpiryDate)
            if (order.surveyorName.isNotBlank()) add("Surveyor Name" to order.surveyorName)
            if (order.surveyorPhone.isNotBlank()) add("Surveyor Mobile" to order.surveyorPhone)
        }
        return drawTwoColumnInfoCards(
            canvas = canvas,
            p = p,
            yTop = yTop,
            leftTitle = "INSURANCE POLICY & CLAIM",
            leftItems = leftItems,
            rightTitle = "SURVEYOR & APPROVAL",
            rightItems = rightItems
        )
    }

    private fun measureAndDrawTableRow(
        canvas: Canvas?,
        p: PdfPalette,
        yTop: Float,
        widths: FloatArray,
        texts: List<String>,
        isBlackHeader: Boolean = false,
        isSubBanner: Boolean = false,
        isZebra: Boolean = false,
        boldMask: BooleanArray? = null,
        aligns: Array<Paint.Align>? = null,
        minHeight: Float = 15.5f
    ): Float {
        val left = MARGIN
        val right = PAGE_WIDTH - MARGIN

        if (isSubBanner) {
            val h = 15f
            if (canvas != null) {
                canvas.drawRect(RectF(left, yTop, right, yTop + h), p.subHeaderPaint)
                val bannerPaint = TextPaint(p.boldPaint).apply {
                    textSize = 7.8f
                    textAlign = Paint.Align.LEFT
                    isLinearText = true
                    isSubpixelText = true
                }
                val fm = bannerPaint.fontMetrics
                val textY = yTop + h / 2f - (fm.ascent + fm.descent) / 2f
                val clippedBanner = clipText(texts.firstOrNull().orEmpty(), bannerPaint, CONTENT_WIDTH - 14f)
                canvas.drawText(clippedBanner, left + 7f, textY, bannerPaint)
                canvas.drawRect(RectF(left, yTop, right, yTop + h), p.cardBorderPaint)
            }
            return yTop + h
        }

        val cellPadH = 4f
        val cellPadV = 3.5f
        val layouts = Array<StaticLayout?>(widths.size) { null }
        var rowH = if (isBlackHeader) 17f else minHeight

        for (i in widths.indices) {
            val txt = texts.getOrElse(i) { "" }
            if (txt.isNotBlank()) {
                val cellPaint = when {
                    isBlackHeader -> TextPaint(p.whiteBoldPaint).apply {
                        textSize = 7.6f
                        isLinearText = true
                        isSubpixelText = true
                    }
                    boldMask?.getOrNull(i) == true -> TextPaint(p.boldPaint).apply {
                        textSize = 8.0f
                        isLinearText = true
                        isSubpixelText = true
                    }
                    else -> TextPaint(p.textPaint).apply {
                        textSize = 8.0f
                        isLinearText = true
                        isSubpixelText = true
                    }
                }
                val align = when (aligns?.getOrNull(i) ?: if (isBlackHeader) Paint.Align.CENTER else Paint.Align.LEFT) {
                    Paint.Align.CENTER -> Layout.Alignment.ALIGN_CENTER
                    Paint.Align.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                    Paint.Align.LEFT -> Layout.Alignment.ALIGN_NORMAL
                }
                val availW = (widths[i] - cellPadH * 2f).coerceAtLeast(10f)
                val layout = buildLayout(txt, cellPaint, availW, align)
                layouts[i] = layout
                rowH = max(rowH, layout.height.toFloat() + cellPadV * 2f)
            }
        }

        if (canvas != null) {
            val rowRect = RectF(left, yTop, right, yTop + rowH)
            when {
                isBlackHeader -> canvas.drawRect(rowRect, p.blackFillPaint)
                isZebra -> canvas.drawRect(rowRect, p.zebraFillPaint)
            }

            var x = left
            for (i in widths.indices) {
                val w = widths[i]
                val layout = layouts[i]
                if (layout != null) {
                    val ty = yTop + (rowH - layout.height) / 2f
                    canvas.save()
                    canvas.translate(x + cellPadH, ty)
                    layout.draw(canvas)
                    canvas.restore()
                }
                if (!isBlackHeader && i < widths.lastIndex) {
                    canvas.drawLine(x + w, yTop, x + w, yTop + rowH, p.rowBorderPaint)
                }
                x += w
            }
            if (!isBlackHeader) {
                canvas.drawRect(rowRect, p.rowBorderPaint)
                canvas.drawLine(left, yTop, left, yTop + rowH, p.cardBorderPaint)
                canvas.drawLine(right, yTop, right, yTop + rowH, p.cardBorderPaint)
            }
        }

        return yTop + rowH
    }

    private fun countRepairOrderPages(context: Context, order: RepairOrder): Int {
        val writer = PaginatedPdfWriter(null, 0, "Repair Order ${order.orderNo}", PdfPalette())
        executeRepairOrderLayout(context, writer, order, dryRun = true)
        return writer.pageIndex.coerceAtLeast(1)
    }

    private fun renderRepairOrderPdf(context: Context, pdfDoc: PdfDocument, order: RepairOrder) {
        val totalPages = countRepairOrderPages(context, order)
        val writer = PaginatedPdfWriter(pdfDoc, totalPages, "Repair Order ${order.orderNo}", PdfPalette())
        executeRepairOrderLayout(context, writer, order, dryRun = false)
    }

    private fun executeRepairOrderLayout(
        context: Context,
        writer: PaginatedPdfWriter,
        order: RepairOrder,
        dryRun: Boolean
    ) {
        val p = PdfPalette()
        val totals = calculateOrderTotals(order)
        val isLumpSum = order.isLumpSumDeal
        val lumpSumMode = LumpSumReceiptMode.fromValue(order.lumpSumReceiptMode)
        val hideLinePrices = isLumpSum && lumpSumMode == LumpSumReceiptMode.COMBINED_PACKAGE
        val logoBitmap = if (dryRun) null else runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_workshop_logo)
        }.getOrNull()

        writer.startFirstPage()

        // 1. Bounded 3-column Header & Title Banner
        writer.y = drawBoundedDocumentHeader(
            canvas = if (dryRun) null else writer.canvas,
            p = p,
            logoBitmap = logoBitmap,
            rightLine1 = "Order No: ${order.orderNo.ifBlank { "New" }}",
            rightLine2 = "Date: ${order.date.ifBlank { todayDateString() }}",
            docTitle = "REPAIR ORDER",
            statusPillText = order.workStatus.ifBlank { "Pending" }
        )

        // 2. Customer & Vehicle Details (no "-" placeholders)
        val leftItems = buildList {
            add("Customer Name" to order.customerName.ifBlank { "Not provided" })
            add("Phone" to order.phone.ifBlank { "Not provided" })
            if (order.address.isNotBlank()) add("Address" to order.address)
            if (order.claimRefNo.isNotBlank()) add("Claim / Ref. No." to order.claimRefNo)
            add("Work Status" to order.workStatus.ifBlank { "Pending" })
        }
        val rightItems = buildList {
            add("Order No." to order.orderNo.ifBlank { "Pending" })
            add("Reg. Number" to order.vehicleRegNo.ifBlank { "Not provided" })
            val modelColour = listOf(order.carModel, order.colour).filter { it.isNotBlank() }.joinToString(" • ")
            if (modelColour.isNotBlank()) add("Model / Colour" to modelColour)
            if (order.engineNo.isNotBlank()) add("Engine No." to order.engineNo)
            if (order.chassisNo.isNotBlank()) add("Chassis No." to order.chassisNo)
            val kmsDates = buildString {
                if (order.kmsDriven.isNotBlank()) append("${order.kmsDriven} km")
                val dates = listOf(order.entryDate, order.exitDate).filter { it.isNotBlank() }.joinToString(" to ")
                if (dates.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(dates)
                }
            }
            if (kmsDates.isNotBlank()) add("KMs / Dates" to kmsDates)
        }
        writer.y = drawTwoColumnInfoCards(
            canvas = if (dryRun) null else writer.canvas,
            p = p,
            yTop = writer.y,
            leftTitle = "CUSTOMER DETAILS",
            leftItems = leftItems,
            rightTitle = "VEHICLE & JOB DETAILS",
            rightItems = rightItems
        )

        if (order.isInsuranceClaim()) {
            val insH = drawInsuranceClaimCard(null, p, writer.y, order) - writer.y
            writer.ensureSpace(insH)
            writer.y = drawInsuranceClaimCard(
                canvas = if (dryRun) null else writer.canvas,
                p = p,
                yTop = writer.y,
                order = order
            )
        }

        // 3. Work Details Table
        val filledWork = order.workLines.filter {
            it.description.isNotBlank() || it.type.isNotBlank() || it.amount > 0.0
        }
        val workWidths = floatArrayOf(30f, CONTENT_WIDTH - 30f - 82f - 82f, 82f, 82f)
        val workAligns = arrayOf(Paint.Align.CENTER, Paint.Align.LEFT, Paint.Align.CENTER, Paint.Align.RIGHT)

        fun drawWorkHeader() {
            writer.y = measureAndDrawTableRow(
                canvas = if (dryRun) null else writer.canvas,
                p = p,
                yTop = writer.y,
                widths = workWidths,
                texts = listOf(
                    "S.NO",
                    "WORK DETAILS (PANEL / PART / JOB)",
                    "TYPE",
                    if (hideLinePrices) "BILLING" else "AMOUNT (₹)"
                ),
                isBlackHeader = true,
                aligns = workAligns
            )
        }

        val workRowCount = max(6, filledWork.size)
        writer.ensureSpace(34f)
        drawWorkHeader()
        for (i in 0 until workRowCount) {
            val line: WorkLine? = filledWork.getOrNull(i)
            val rowTexts = listOf(
                (i + 1).toString(),
                line?.description.orEmpty(),
                when {
                    line == null -> ""
                    line.type.isNotBlank() -> line.type
                    line.amount > 0.0 || line.description.isNotBlank() -> "Other"
                    else -> ""
                },
                if (line != null && (line.amount > 0.0 || line.description.isNotBlank())) {
                    if (hideLinePrices) "Included" else formatInr(line.amount)
                } else ""
            )
            val rowH = measureAndDrawTableRow(null, p, writer.y, workWidths, rowTexts, boldMask = booleanArrayOf(false, false, false, true), aligns = workAligns) - writer.y
            writer.ensureSpace(rowH) { drawWorkHeader() }
            writer.y = measureAndDrawTableRow(
                canvas = if (dryRun) null else writer.canvas,
                p = p,
                yTop = writer.y,
                widths = workWidths,
                texts = rowTexts,
                isZebra = i % 2 == 1,
                boldMask = booleanArrayOf(false, false, false, true),
                aligns = workAligns
            )
        }
        writer.y += 6f

        // 4. Additional Work After Agreement
        val filledAdd = order.additionalWorkLines.filter {
            it.description.isNotBlank() || it.dateAdded.isNotBlank() || it.amount > 0.0
        }
        if (filledAdd.isNotEmpty()) {
            val addWidths = floatArrayOf(30f, CONTENT_WIDTH - 30f - 82f - 82f, 82f, 82f)
            val addAligns = arrayOf(Paint.Align.CENTER, Paint.Align.LEFT, Paint.Align.CENTER, Paint.Align.RIGHT)

            fun drawAddBanner() {
                writer.y = measureAndDrawTableRow(
                    canvas = if (dryRun) null else writer.canvas,
                    p = p,
                    yTop = writer.y,
                    widths = floatArrayOf(CONTENT_WIDTH),
                    texts = listOf("ADDITIONAL WORK AFTER AGREEMENT"),
                    isSubBanner = true
                )
            }
            writer.ensureSpace(32f)
            drawAddBanner()
            filledAdd.forEachIndexed { idx, line ->
                val texts = listOf(
                    (idx + 1).toString(),
                    line.description,
                    line.dateAdded,
                    if (hideLinePrices) "Included" else formatInr(line.amount)
                )
                val rowH = measureAndDrawTableRow(null, p, writer.y, addWidths, texts, boldMask = booleanArrayOf(false, false, false, true), aligns = addAligns) - writer.y
                writer.ensureSpace(rowH) { drawAddBanner() }
                writer.y = measureAndDrawTableRow(
                    canvas = if (dryRun) null else writer.canvas,
                    p = p,
                    yTop = writer.y,
                    widths = addWidths,
                    texts = texts,
                    isZebra = idx % 2 == 1,
                    boldMask = booleanArrayOf(false, false, false, true),
                    aligns = addAligns
                )
            }
            writer.y += 6f
        }

        // 5. Parts Billed Table
        val billedParts = order.parts.filter {
            !it.isCustomerSupplied && (it.partName.isNotBlank() || it.rate > 0.0)
        }
        val customerParts = order.parts.filter {
            it.isCustomerSupplied && (it.partName.isNotBlank() || it.rate > 0.0 || it.qty > 0.0)
        }

        if (billedParts.isNotEmpty() || customerParts.isEmpty()) {
            val partWidths = floatArrayOf(30f, CONTENT_WIDTH - 30f - 40f - 58f - 62f - 58f - 70f, 40f, 58f, 62f, 58f, 70f)
            val partAligns = arrayOf(
                Paint.Align.CENTER, Paint.Align.LEFT, Paint.Align.CENTER,
                Paint.Align.RIGHT, Paint.Align.CENTER, Paint.Align.CENTER, Paint.Align.RIGHT
            )

            fun drawPartsHeader(includeBanner: Boolean) {
                if (includeBanner) {
                    writer.y = measureAndDrawTableRow(
                        canvas = if (dryRun) null else writer.canvas,
                        p = p,
                        yTop = writer.y,
                        widths = floatArrayOf(CONTENT_WIDTH),
                        texts = listOf("PARTS (WORKSHOP & INSURER BILLED)"),
                        isSubBanner = true
                    )
                }
                writer.y = measureAndDrawTableRow(
                    canvas = if (dryRun) null else writer.canvas,
                    p = p,
                    yTop = writer.y,
                    widths = partWidths,
                    texts = listOf(
                        "S.NO",
                        "PART NAME",
                        "QTY",
                        if (hideLinePrices) "RATE" else "RATE (₹)",
                        "SUPPLIED BY",
                        "STATUS",
                        if (hideLinePrices) "BILLING" else "AMOUNT (₹)"
                    ),
                    isBlackHeader = true,
                    aligns = partAligns
                )
            }

            val partsRowsCount = max(3, billedParts.size)
            writer.ensureSpace(48f)
            drawPartsHeader(includeBanner = true)
            for (i in 0 until partsRowsCount) {
                val part: PartLine? = billedParts.getOrNull(i)
                val texts = if (part != null) {
                    listOf(
                        (i + 1).toString(),
                        part.partName,
                        formatQty(part.qty),
                        if (hideLinePrices) "—" else formatInr(part.rate),
                        part.suppliedBy,
                        part.status,
                        if (hideLinePrices) "Included" else formatInr(part.lineAmount)
                    )
                } else listOf((i + 1).toString(), "", "", "", "", "", "")
                val rowH = measureAndDrawTableRow(null, p, writer.y, partWidths, texts, boldMask = booleanArrayOf(false, false, false, false, false, false, true), aligns = partAligns) - writer.y
                writer.ensureSpace(rowH) { drawPartsHeader(includeBanner = false) }
                writer.y = measureAndDrawTableRow(
                    canvas = if (dryRun) null else writer.canvas,
                    p = p,
                    yTop = writer.y,
                    widths = partWidths,
                    texts = texts,
                    isZebra = i % 2 == 1,
                    boldMask = booleanArrayOf(false, false, false, false, false, false, true),
                    aligns = partAligns
                )
            }
            writer.y += 6f
        }

        // 6. Customer-Supplied Parts (Not Billed)
        if (customerParts.isNotEmpty()) {
            val cpWidths = floatArrayOf(30f, CONTENT_WIDTH - 30f - 40f - 66f - 62f - 70f, 40f, 66f, 62f, 70f)
            val cpAligns = arrayOf(Paint.Align.CENTER, Paint.Align.LEFT, Paint.Align.CENTER, Paint.Align.CENTER, Paint.Align.CENTER, Paint.Align.RIGHT)

            fun drawCpBanner() {
                writer.y = measureAndDrawTableRow(
                    canvas = if (dryRun) null else writer.canvas,
                    p = p,
                    yTop = writer.y,
                    widths = floatArrayOf(CONTENT_WIDTH),
                    texts = listOf("CUSTOMER-SUPPLIED PARTS (NOT BILLED)"),
                    isSubBanner = true
                )
            }
            writer.ensureSpace(34f)
            drawCpBanner()
            customerParts.forEachIndexed { idx, part ->
                val texts = listOf(
                    (idx + 1).toString(),
                    part.partName,
                    formatQty(part.qty),
                    "Customer",
                    part.status,
                    "Not Billed"
                )
                val rowH = measureAndDrawTableRow(null, p, writer.y, cpWidths, texts, aligns = cpAligns) - writer.y
                writer.ensureSpace(rowH) { drawCpBanner() }
                writer.y = measureAndDrawTableRow(
                    canvas = if (dryRun) null else writer.canvas,
                    p = p,
                    yTop = writer.y,
                    widths = cpWidths,
                    texts = texts,
                    isZebra = idx % 2 == 1,
                    aligns = cpAligns
                )
            }
            writer.y += 6f
        }

        // 6b. Workshop Materials & Consumables (Only when Include Materials in Customer Receipt is ON)
        val includedMaterials = if (order.includeMaterialsInReceipt) {
            order.materialUsages.filter {
                it.materialName.isNotBlank() || it.qty > 0.0 || it.effectiveAmount > 0.0
            }
        } else {
            emptyList()
        }
        if (includedMaterials.isNotEmpty()) {
            val matWidths = floatArrayOf(30f, CONTENT_WIDTH - 30f - 46f - 68f - 78f, 46f, 68f, 78f)
            val matAligns = arrayOf(
                Paint.Align.CENTER, Paint.Align.LEFT,
                Paint.Align.CENTER, Paint.Align.RIGHT, Paint.Align.RIGHT
            )

            fun drawMaterialsHeader(includeBanner: Boolean) {
                if (includeBanner) {
                    writer.y = measureAndDrawTableRow(
                        canvas = if (dryRun) null else writer.canvas,
                        p = p,
                        yTop = writer.y,
                        widths = floatArrayOf(CONTENT_WIDTH),
                        texts = listOf("WORKSHOP MATERIALS & CONSUMABLES"),
                        isSubBanner = true
                    )
                }
                writer.y = measureAndDrawTableRow(
                    canvas = if (dryRun) null else writer.canvas,
                    p = p,
                    yTop = writer.y,
                    widths = matWidths,
                    texts = listOf("S.NO", "MATERIAL & SIZE", "QTY", "RATE (₹)", "AMOUNT (₹)"),
                    isBlackHeader = true,
                    aligns = matAligns
                )
            }

            writer.ensureSpace(46f)
            drawMaterialsHeader(includeBanner = true)
            includedMaterials.forEachIndexed { idx, mat ->
                val label = buildString {
                    append(mat.materialName.ifBlank { "Workshop Material" })
                    if (mat.sizeVariant.isNotBlank()) append(" (${mat.sizeVariant})")
                }
                val texts = listOf(
                    (idx + 1).toString(),
                    label,
                    formatQty(mat.qty),
                    formatInr(mat.unitRate),
                    formatInr(mat.effectiveAmount)
                )
                val rowH = measureAndDrawTableRow(
                    null, p, writer.y, matWidths, texts,
                    boldMask = booleanArrayOf(false, false, false, false, true),
                    aligns = matAligns
                ) - writer.y
                writer.ensureSpace(rowH) { drawMaterialsHeader(includeBanner = false) }
                writer.y = measureAndDrawTableRow(
                    canvas = if (dryRun) null else writer.canvas,
                    p = p,
                    yTop = writer.y,
                    widths = matWidths,
                    texts = texts,
                    isZebra = idx % 2 == 1,
                    boldMask = booleanArrayOf(false, false, false, false, true),
                    aligns = matAligns
                )
            }
            writer.y += 6f
        }

        // 7. Split Charges Breakdown + Grand Total Yellow Highlight Box (generous vertical sizing -> zero overlap)
        val includeMatCharge = order.includeMaterialsInReceipt && totals.materialsCost > 0.004
        val catPairs: List<Pair<String, String>> = when {
            hideLinePrices -> buildList {
                add("Billing Mode" to "Package Deal")
                add("Work Tasks" to "${filledWork.size + filledAdd.size}")
                add("Workshop Parts" to "${billedParts.size}")
                add("Agreed Package" to formatInr(totals.baseRepairCost))
                if (includeMatCharge) {
                    add("Materials" to formatInr(totals.materialsCost))
                }
            }
            isLumpSum -> buildList {
                add("Denting" to formatInr(totals.denting))
                add("Painting" to formatInr(totals.painting))
                add("Mechanical" to formatInr(totals.mechanical))
                add("Wiring" to formatInr(totals.wiring))
                add("Interior" to formatInr(totals.interior))
                add("Exterior" to formatInr(totals.exterior))
                add("Other" to formatInr(totals.other))
                add("Additional Work" to formatInr(totals.additionalWork))
                add("Parts Billed" to formatInr(totals.partsBilled))
                add("Itemized Sum" to formatInr(totals.itemizedSubtotal))
                val adjLabel = if (totals.packageAdjustment < -0.004) "Pkg Discount" else "Pkg Adjustment"
                val adjVal = if (totals.packageAdjustment > 0.004) {
                    "+${formatInr(totals.packageAdjustment)}"
                } else {
                    formatInr(totals.packageAdjustment)
                }
                add(adjLabel to adjVal)
                add("Agreed Package" to formatInr(totals.baseRepairCost))
                if (includeMatCharge) {
                    add("Materials" to formatInr(totals.materialsCost))
                }
            }
            else -> buildList {
                add("Denting" to formatInr(totals.denting))
                add("Painting" to formatInr(totals.painting))
                add("Mechanical" to formatInr(totals.mechanical))
                add("Wiring" to formatInr(totals.wiring))
                add("Interior" to formatInr(totals.interior))
                add("Exterior" to formatInr(totals.exterior))
                add("Other" to formatInr(totals.other))
                add("Additional Work" to formatInr(totals.additionalWork))
                add("Parts Billed" to formatInr(totals.partsBilled))
                if (includeMatCharge) {
                    add("Materials" to formatInr(totals.materialsCost))
                }
            }
        }
        val catRows = (catPairs.size + 1) / 2
        val minSumBoxH = if (includeMatCharge) 114f else 104f
        val sumBoxH = max(minSumBoxH, 34f + catRows * 14.5f)
        writer.ensureSpace(sumBoxH + 8f)
        if (!dryRun) {
            val c = writer.canvas
            val y = writer.y
            val left = MARGIN
            val sumGap = 10f
            val leftSumW = CONTENT_WIDTH * 0.56f
            val rightSumW = CONTENT_WIDTH - leftSumW - sumGap
            val leftSumX = left
            val rightSumX = left + leftSumW + sumGap

            c.drawRoundRect(RectF(leftSumX, y, leftSumX + leftSumW, y + sumBoxH), 6f, 6f, p.cardBorderPaint)
            c.drawRoundRect(RectF(rightSumX, y, rightSumX + rightSumW, y + sumBoxH), 6f, 6f, p.cardBorderPaint)

            val sumSectionPaint = TextPaint(p.mutedPaint).apply {
                textAlign = Paint.Align.LEFT
                textSize = 7.2f
                isLinearText = true
                isSubpixelText = true
            }
            val breakdownTitle = if (hideLinePrices) "PACKAGE BILLING SUMMARY" else "CHARGES BREAKDOWN"
            c.drawText(
                clipText(breakdownTitle, sumSectionPaint, leftSumW - 20f),
                leftSumX + 10f,
                y + 13f,
                sumSectionPaint
            )

            val catLabelPaint = TextPaint(p.textPaint).apply {
                textSize = 7.6f
                textAlign = Paint.Align.LEFT
                isLinearText = true
                isSubpixelText = true
            }
            val catValPaint = TextPaint(p.boldPaint).apply {
                textSize = 7.6f
                textAlign = Paint.Align.RIGHT
                isLinearText = true
                isSubpixelText = true
            }
            val halfSumW = (leftSumW - 28f) / 2f
            catPairs.forEachIndexed { idx, (label, valueText) ->
                val col = idx % 2
                val row = idx / 2
                val cx = leftSumX + 10f + col * (halfSumW + 8f)
                val cy = y + 27f + row * 14.5f
                val safeVal = clipText(valueText, catValPaint, halfSumW * 0.55f)
                val valW = catValPaint.measureText(safeVal)
                val safeLabel = clipText(label, catLabelPaint, halfSumW - valW - 6f)
                c.drawText(safeLabel, cx, cy, catLabelPaint)
                c.drawText(safeVal, cx + halfSumW, cy, catValPaint)
            }

            var ry = y + 17f
            val rPad = 10f
            val kvLabelPaint = TextPaint(p.textPaint).apply {
                textSize = 8.0f
                textAlign = Paint.Align.LEFT
                isLinearText = true
                isSubpixelText = true
            }
            val kvValPaint = TextPaint(p.boldPaint).apply {
                textSize = 8.2f
                textAlign = Paint.Align.RIGHT
                isLinearText = true
                isSubpixelText = true
            }
            fun drawRightKV(label: String, value: String) {
                val maxRowW = rightSumW - rPad * 2f
                val safeVal = clipText(value, kvValPaint, maxRowW * 0.6f)
                val valW = kvValPaint.measureText(safeVal)
                val safeLabel = clipText(label, kvLabelPaint, maxRowW - valW - 6f)
                c.drawText(safeLabel, rightSumX + rPad, ry, kvLabelPaint)
                c.drawText(safeVal, rightSumX + rightSumW - rPad, ry, kvValPaint)
                ry += 15f
            }
            if (isLumpSum) {
                drawRightKV("Agreed Package", formatInr(totals.baseRepairCost))
            }
            drawRightKV("Total Received", formatInr(totals.totalReceived))
            drawRightKV("Balance Due", formatInr(totals.balanceDue))
            drawRightKV("Payment Status", totals.paymentStatus.label)

            val yellowBox = RectF(rightSumX + 8f, y + sumBoxH - 30f, rightSumX + rightSumW - 8f, y + sumBoxH - 6f)
            c.drawRoundRect(yellowBox, 5f, 5f, p.yellowFillPaint)
            val totalValPaint = TextPaint(p.boldPaint).apply {
                textSize = 10.0f
                textAlign = Paint.Align.RIGHT
                isLinearText = true
                isSubpixelText = true
            }
            val totalLblPaint = TextPaint(p.boldPaint).apply {
                textSize = 8.4f
                textAlign = Paint.Align.LEFT
                isLinearText = true
                isSubpixelText = true
            }
            val safeAmtText = clipText(formatInr(totals.totalAmount), totalValPaint, (yellowBox.width() - 18f) * 0.6f)
            val amtW = totalValPaint.measureText(safeAmtText)
            val fmRight = totalValPaint.fontMetrics
            c.drawText(
                safeAmtText,
                yellowBox.right - 9f,
                yellowBox.centerY() - (fmRight.ascent + fmRight.descent) / 2f,
                totalValPaint
            )
            val fmLeft = totalLblPaint.fontMetrics
            val rawTotalLabel = if (isLumpSum && !includeMatCharge) "Agreed Package Total" else "Total Amount"
            val clippedTotalLabel = clipText(rawTotalLabel, totalLblPaint, yellowBox.width() - 18f - amtW - 6f)
            c.drawText(
                clippedTotalLabel,
                yellowBox.left + 9f,
                yellowBox.centerY() - (fmLeft.ascent + fmLeft.descent) / 2f,
                totalLblPaint
            )
        }
        writer.y += sumBoxH + 8f

        // 8. Advance Payments Table
        val filledPayments = order.payments.filter {
            it.amount > 0.0 || it.reference.isNotBlank() || it.receivedBy.isNotBlank()
        }
        val payWidths = floatArrayOf(30f, 64f, 62f, CONTENT_WIDTH - 30f - 64f - 62f - 86f - 74f, 86f, 74f)
        val payAligns = arrayOf(
            Paint.Align.CENTER, Paint.Align.CENTER, Paint.Align.CENTER,
            Paint.Align.LEFT, Paint.Align.LEFT, Paint.Align.RIGHT
        )

        fun drawPaymentsHeader() {
            writer.y = measureAndDrawTableRow(
                canvas = if (dryRun) null else writer.canvas,
                p = p,
                yTop = writer.y,
                widths = payWidths,
                texts = listOf("S.NO", "DATE", "MODE", "ADVANCE PAYMENT / REFERENCE", "RECEIVED BY", "AMOUNT (₹)"),
                isBlackHeader = true,
                aligns = payAligns
            )
        }

        val payRowCount = max(2, filledPayments.size)
        writer.ensureSpace(34f)
        drawPaymentsHeader()
        for (i in 0 until payRowCount) {
            val pay = filledPayments.getOrNull(i)
            val texts = if (pay != null) {
                listOf(
                    (i + 1).toString(),
                    pay.date,
                    pay.mode,
                    pay.reference,
                    pay.receivedBy,
                    formatInr(pay.amount)
                )
            } else listOf((i + 1).toString(), "", "", "", "", "")
            val rowH = measureAndDrawTableRow(null, p, writer.y, payWidths, texts, boldMask = booleanArrayOf(false, false, false, false, false, true), aligns = payAligns) - writer.y
            writer.ensureSpace(rowH) { drawPaymentsHeader() }
            writer.y = measureAndDrawTableRow(
                canvas = if (dryRun) null else writer.canvas,
                p = p,
                yTop = writer.y,
                widths = payWidths,
                texts = texts,
                isZebra = i % 2 == 1,
                boldMask = booleanArrayOf(false, false, false, false, false, true),
                aligns = payAligns
            )
        }
        writer.y += 8f

        // 9. Terms & Conditions (2-column dynamically measured card)
        val termsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(55, 58, 66)
            typeface = p.sansRegular
            textSize = 7.6f
            isLinearText = true
            isSubpixelText = true
        }
        val colW = (CONTENT_WIDTH / 2f - 14f).coerceAtLeast(120f)
        val leftTermsText = WorkshopInfo.TERMS_COLUMN_LEFT.joinToString("\n")
        val rightTermsText = WorkshopInfo.TERMS_COLUMN_RIGHT.joinToString("\n")
        val leftTermsLayout = buildLayout(leftTermsText, termsPaint, colW)
        val rightTermsLayout = buildLayout(rightTermsText, termsPaint, colW)
        val termsBoxH = 22f + max(leftTermsLayout.height, rightTermsLayout.height).toFloat() + 8f

        writer.ensureSpace(termsBoxH + 8f)
        if (!dryRun) {
            val c = writer.canvas
            val y = writer.y
            val left = MARGIN
            val right = PAGE_WIDTH - MARGIN
            c.drawRoundRect(RectF(left, y, right, y + termsBoxH), 6f, 6f, p.cardBorderPaint)
            val termsHdrPaint = TextPaint(p.boldPaint).apply {
                textSize = 7.6f
                textAlign = Paint.Align.LEFT
                isLinearText = true
                isSubpixelText = true
            }
            c.drawText(clipText("TERMS & CONDITIONS", termsHdrPaint, CONTENT_WIDTH - 20f), left + 10f, y + 13f, termsHdrPaint)

            c.save()
            c.translate(left + 10f, y + 19f)
            leftTermsLayout.draw(c)
            c.restore()

            c.save()
            c.translate(left + CONTENT_WIDTH / 2f + 4f, y + 19f)
            rightTermsLayout.draw(c)
            c.restore()
        }
        writer.y += termsBoxH + 12f

        // 10. Signature Block (guaranteed non-overlapping)
        val sigBlockH = 38f
        writer.ensureSpace(sigBlockH)
        if (!dryRun) {
            val c = writer.canvas
            val left = MARGIN
            val right = PAGE_WIDTH - MARGIN
            val sigLineY = writer.y + 22f
            c.drawLine(left, sigLineY, left + 175f, sigLineY, p.sigLinePaint)
            val sigLeftPaint = TextPaint(p.boldPaint).apply {
                textSize = 8.2f
                textAlign = Paint.Align.LEFT
                isLinearText = true
                isSubpixelText = true
            }
            c.drawText(clipText("Customer Signature", sigLeftPaint, CONTENT_WIDTH * 0.48f), left, sigLineY + 11f, sigLeftPaint)

            c.drawLine(right - 205f, sigLineY, right, sigLineY, p.sigLinePaint)
            val sigRightPaint = TextPaint(p.boldPaint).apply {
                textSize = 8.2f
                textAlign = Paint.Align.RIGHT
                isLinearText = true
                isSubpixelText = true
            }
            c.drawText(clipText("Authorised Signature, ${WorkshopInfo.NAME}", sigRightPaint, CONTENT_WIDTH * 0.48f), right, sigLineY + 11f, sigRightPaint)
        }
        writer.y += sigBlockH

        writer.finishAll()
    }

    private fun countPaymentReceiptPages(
        context: Context,
        order: RepairOrder,
        selectedPayment: PaymentLine?
    ): Int {
        val writer = PaginatedPdfWriter(null, 0, "Receipt RCP-${order.orderNo.ifBlank { "01" }}", PdfPalette())
        executePaymentReceiptLayout(context, writer, order, selectedPayment, dryRun = true)
        return writer.pageIndex.coerceAtLeast(1)
    }

    private fun renderPaymentReceiptPdf(
        context: Context,
        pdfDoc: PdfDocument,
        order: RepairOrder,
        selectedPayment: PaymentLine?
    ) {
        val totalPages = countPaymentReceiptPages(context, order, selectedPayment)
        val writer = PaginatedPdfWriter(pdfDoc, totalPages, "Receipt RCP-${order.orderNo.ifBlank { "01" }}", PdfPalette())
        executePaymentReceiptLayout(context, writer, order, selectedPayment, dryRun = false)
    }

    private fun executePaymentReceiptLayout(
        context: Context,
        writer: PaginatedPdfWriter,
        order: RepairOrder,
        selectedPayment: PaymentLine?,
        dryRun: Boolean
    ) {
        val p = PdfPalette()
        val totals = calculateOrderTotals(order)
        val filledPayments = order.payments.filter {
            it.amount > 0.0 || it.reference.isNotBlank() || it.receivedBy.isNotBlank()
        }
        val rowsToPrint = when {
            selectedPayment != null -> listOf(selectedPayment)
            filledPayments.isNotEmpty() -> filledPayments
            else -> emptyList()
        }
        val receiptAmount = selectedPayment?.amount?.coerceAtLeast(0.0) ?: totals.totalReceived.coerceAtLeast(0.0)
        val receiptDate = selectedPayment?.date?.ifBlank { null }
            ?: filledPayments.lastOrNull()?.date?.ifBlank { null }
            ?: order.date.ifBlank { todayDateString() }
        val receiptNo = "RCP-${order.orderNo.ifBlank { "01" }}"

        val logoBitmap = if (dryRun) null else runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_workshop_logo)
        }.getOrNull()

        val statusLabel = when (totals.paymentStatus) {
            PaymentStatus.PAID -> "PAID IN FULL"
            PaymentStatus.PART_PAID -> "PART PAID"
            PaymentStatus.UNPAID -> "UNPAID"
        }

        writer.startFirstPage()

        // 1. Bounded Header
        writer.y = drawBoundedDocumentHeader(
            canvas = if (dryRun) null else writer.canvas,
            p = p,
            logoBitmap = logoBitmap,
            rightLine1 = "Receipt: $receiptNo",
            rightLine2 = "Date: $receiptDate",
            docTitle = "PAYMENT RECEIPT",
            statusPillText = statusLabel
        )

        // 2. Customer & Vehicle Cards (clean, no "-" placeholders)
        val (leftItems, rightItems) = buildReceiptInfoCardItems(order)
        writer.y = drawTwoColumnInfoCards(
            canvas = if (dryRun) null else writer.canvas,
            p = p,
            yTop = writer.y,
            leftTitle = "RECEIVED FROM",
            leftItems = leftItems,
            rightTitle = "VEHICLE DETAILS",
            rightItems = rightItems
        )

        // 3. Payment Particulars Table
        val payWidths = floatArrayOf(32f, 68f, 68f, CONTENT_WIDTH - 32f - 68f - 68f - 94f - 84f, 94f, 84f)
        val payAligns = arrayOf(
            Paint.Align.CENTER, Paint.Align.CENTER, Paint.Align.CENTER,
            Paint.Align.LEFT, Paint.Align.LEFT, Paint.Align.RIGHT
        )

        fun drawReceiptTableHeader() {
            writer.y = measureAndDrawTableRow(
                canvas = if (dryRun) null else writer.canvas,
                p = p,
                yTop = writer.y,
                widths = payWidths,
                texts = listOf("S.NO", "DATE", "MODE", "PAYMENT REFERENCE / NOTES", "RECEIVED BY", "AMOUNT (₹)"),
                isBlackHeader = true,
                aligns = payAligns
            )
        }

        val payRowCount = max(3, rowsToPrint.size)
        writer.ensureSpace(36f)
        drawReceiptTableHeader()
        for (i in 0 until payRowCount) {
            val pay = rowsToPrint.getOrNull(i)
            val texts = if (pay != null) {
                listOf(
                    (i + 1).toString(),
                    pay.date.ifBlank { receiptDate },
                    pay.mode.ifBlank { "Cash" },
                    pay.reference.ifBlank { "Repair & Service Payment" },
                    pay.receivedBy.ifBlank { "Workshop" },
                    formatInr(pay.amount)
                )
            } else listOf((i + 1).toString(), "", "", "", "", "")
            val rowH = measureAndDrawTableRow(null, p, writer.y, payWidths, texts, boldMask = booleanArrayOf(false, false, false, false, false, true), aligns = payAligns, minHeight = 18f) - writer.y
            writer.ensureSpace(rowH) { drawReceiptTableHeader() }
            writer.y = measureAndDrawTableRow(
                canvas = if (dryRun) null else writer.canvas,
                p = p,
                yTop = writer.y,
                widths = payWidths,
                texts = texts,
                isZebra = i % 2 == 1,
                boldMask = booleanArrayOf(false, false, false, false, false, true),
                aligns = payAligns,
                minHeight = 18f
            )
        }
        writer.y += 10f

        val isLumpSum = order.isLumpSumDeal
        val lumpSumMode = LumpSumReceiptMode.fromValue(order.lumpSumReceiptMode)
        val isCombinedPackage = isLumpSum && lumpSumMode == LumpSumReceiptMode.COMBINED_PACKAGE

        // 3a. Package Scope / Work & Parts Breakdown (Shown for Lump-Sum / Package Deal orders)
        if (isLumpSum) {
            val activeWork = order.workLines.filter {
                it.description.isNotBlank() || it.type.isNotBlank() || it.amount > 0.0
            }
            val activeAdd = order.additionalWorkLines.filter {
                it.description.isNotBlank() || it.dateAdded.isNotBlank() || it.amount > 0.0
            }
            val activeParts = order.parts.filter {
                !it.isCustomerSupplied && (it.partName.isNotBlank() || it.rate > 0.0)
            }
            val scopeRows = buildList<Triple<String, String, String>> {
                activeWork.forEach { w ->
                    val desc = w.description.ifBlank { w.type.ifBlank { "Repair Job" } }
                    val category = w.type.ifBlank { "Work" }
                    add(Triple(desc, category, if (isCombinedPackage) "Included" else formatInr(w.amount)))
                }
                activeAdd.forEach { a ->
                    val desc = a.description.ifBlank { "Additional Work" }
                    add(Triple(desc, "Additional", if (isCombinedPackage) "Included" else formatInr(a.amount)))
                }
                activeParts.forEach { pt ->
                    val desc = "${pt.partName.ifBlank { "Part" }} (${formatQty(pt.qty)}x)"
                    add(Triple(desc, pt.suppliedBy, if (isCombinedPackage) "Included" else formatInr(pt.lineAmount)))
                }
            }
            if (scopeRows.isNotEmpty()) {
                val scopeWidths = floatArrayOf(30f, CONTENT_WIDTH - 30f - 86f - 82f, 86f, 82f)
                val scopeAligns = arrayOf(
                    Paint.Align.CENTER, Paint.Align.LEFT, Paint.Align.CENTER, Paint.Align.RIGHT
                )
                val scopeBannerTitle = if (isCombinedPackage) {
                    "PACKAGE WORK & PARTS"
                } else {
                    "WORK & PARTS BREAKDOWN"
                }

                fun drawScopeHeader(includeBanner: Boolean) {
                    if (includeBanner) {
                        writer.y = measureAndDrawTableRow(
                            canvas = if (dryRun) null else writer.canvas,
                            p = p,
                            yTop = writer.y,
                            widths = floatArrayOf(CONTENT_WIDTH),
                            texts = listOf(scopeBannerTitle),
                            isSubBanner = true
                        )
                    }
                    writer.y = measureAndDrawTableRow(
                        canvas = if (dryRun) null else writer.canvas,
                        p = p,
                        yTop = writer.y,
                        widths = scopeWidths,
                        texts = listOf(
                            "S.NO",
                            "WORK TASK / PART",
                            "CATEGORY",
                            if (isCombinedPackage) "BILLING" else "RATE (₹)"
                        ),
                        isBlackHeader = true,
                        aligns = scopeAligns
                    )
                }

                writer.ensureSpace(46f)
                drawScopeHeader(includeBanner = true)
                scopeRows.forEachIndexed { idx, (desc, cat, amtText) ->
                    val texts = listOf((idx + 1).toString(), desc, cat, amtText)
                    val rowH = measureAndDrawTableRow(
                        null, p, writer.y, scopeWidths, texts,
                        boldMask = booleanArrayOf(false, false, false, true),
                        aligns = scopeAligns
                    ) - writer.y
                    writer.ensureSpace(rowH) { drawScopeHeader(includeBanner = false) }
                    writer.y = measureAndDrawTableRow(
                        canvas = if (dryRun) null else writer.canvas,
                        p = p,
                        yTop = writer.y,
                        widths = scopeWidths,
                        texts = texts,
                        isZebra = idx % 2 == 1,
                        boldMask = booleanArrayOf(false, false, false, true),
                        aligns = scopeAligns
                    )
                }
                writer.y += 10f
            }
        }

        // 3b. Workshop Materials (Only when Include Materials in Customer Receipt is ON)
        val receiptMaterials = if (order.includeMaterialsInReceipt) {
            order.materialUsages.filter {
                it.materialName.isNotBlank() || it.qty > 0.0 || it.effectiveAmount > 0.0
            }
        } else {
            emptyList()
        }
        if (receiptMaterials.isNotEmpty()) {
            val matWidths = floatArrayOf(30f, CONTENT_WIDTH - 30f - 46f - 68f - 78f, 46f, 68f, 78f)
            val matAligns = arrayOf(
                Paint.Align.CENTER, Paint.Align.LEFT,
                Paint.Align.CENTER, Paint.Align.RIGHT, Paint.Align.RIGHT
            )

            fun drawReceiptMaterialsHeader(includeBanner: Boolean) {
                if (includeBanner) {
                    writer.y = measureAndDrawTableRow(
                        canvas = if (dryRun) null else writer.canvas,
                        p = p,
                        yTop = writer.y,
                        widths = floatArrayOf(CONTENT_WIDTH),
                        texts = listOf("WORKSHOP MATERIALS & CONSUMABLES"),
                        isSubBanner = true
                    )
                }
                writer.y = measureAndDrawTableRow(
                    canvas = if (dryRun) null else writer.canvas,
                    p = p,
                    yTop = writer.y,
                    widths = matWidths,
                    texts = listOf("S.NO", "MATERIAL & SIZE", "QTY", "RATE (₹)", "AMOUNT (₹)"),
                    isBlackHeader = true,
                    aligns = matAligns
                )
            }

            writer.ensureSpace(46f)
            drawReceiptMaterialsHeader(includeBanner = true)
            receiptMaterials.forEachIndexed { idx, mat ->
                val label = buildString {
                    append(mat.materialName.ifBlank { "Workshop Material" })
                    if (mat.sizeVariant.isNotBlank()) append(" (${mat.sizeVariant})")
                }
                val texts = listOf(
                    (idx + 1).toString(),
                    label,
                    formatQty(mat.qty),
                    formatInr(mat.unitRate),
                    formatInr(mat.effectiveAmount)
                )
                val rowH = measureAndDrawTableRow(
                    null, p, writer.y, matWidths, texts,
                    boldMask = booleanArrayOf(false, false, false, false, true),
                    aligns = matAligns
                ) - writer.y
                writer.ensureSpace(rowH) { drawReceiptMaterialsHeader(includeBanner = false) }
                writer.y = measureAndDrawTableRow(
                    canvas = if (dryRun) null else writer.canvas,
                    p = p,
                    yTop = writer.y,
                    widths = matWidths,
                    texts = texts,
                    isZebra = idx % 2 == 1,
                    boldMask = booleanArrayOf(false, false, false, false, true),
                    aligns = matAligns
                )
            }
            writer.y += 10f
        }

        // 4. Split Order Bill Summary & Amount Received Confirmation Box (measured dynamically for long amount words)
        val sumGap = 12f
        val leftSumW = CONTENT_WIDTH * 0.48f
        val rightSumW = CONTENT_WIDTH - leftSumW - sumGap
        val wordsText = convertAmountToIndianWords(receiptAmount)
        val wordsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.brandBlack
            typeface = p.sansBold
            textSize = 8.4f
            isLinearText = true
            isSubpixelText = true
        }
        val wordsLayout = buildLayout(wordsText, wordsPaint, (rightSumW - 22f).coerceAtLeast(90f))
        val (billRows, boldBillRowStartIdx) = buildReceiptBillRows(order)
        val leftSummaryNeededH = 26f + billRows.size * 15.5f + 10f
        val rightSummaryNeededH = 74f + wordsLayout.height.toFloat() + 14f
        val sumH = max(leftSummaryNeededH, rightSummaryNeededH)

        writer.ensureSpace(sumH + 10f)
        if (!dryRun) {
            val c = writer.canvas
            val y = writer.y
            val leftSumX = MARGIN
            val rightSumX = MARGIN + leftSumW + sumGap

            c.drawRoundRect(RectF(leftSumX, y, leftSumX + leftSumW, y + sumH), 7f, 7f, p.cardBorderPaint)
            c.drawRoundRect(RectF(rightSumX, y, rightSumX + rightSumW, y + sumH), 7f, 7f, p.cardBorderPaint)

            val summaryHeaderPaint = TextPaint(p.mutedPaint).apply {
                textAlign = Paint.Align.LEFT
                textSize = 7.4f
                isLinearText = true
                isSubpixelText = true
            }
            c.drawText(
                clipText("ORDER BILL SUMMARY", summaryHeaderPaint, leftSumW - 20f),
                leftSumX + 10f,
                y + 14f,
                summaryHeaderPaint
            )

            // Dedicated non-shared TextPaint instances so LEFT label never overwrites RIGHT value alignment
            val billLabelPaint = TextPaint(p.textPaint).apply {
                textSize = 8.2f
                textAlign = Paint.Align.LEFT
                isLinearText = true
                isSubpixelText = true
            }
            val billLabelBoldPaint = TextPaint(p.boldPaint).apply {
                textSize = 8.2f
                textAlign = Paint.Align.LEFT
                isLinearText = true
                isSubpixelText = true
            }
            val billValuePaint = TextPaint(p.boldPaint).apply {
                textSize = 8.2f
                textAlign = Paint.Align.RIGHT
                isLinearText = true
                isSubpixelText = true
            }

            var by = y + 28f
            billRows.forEachIndexed { idx, (lbl, v) ->
                val activeLabelPaint = if (idx >= boldBillRowStartIdx) billLabelBoldPaint else billLabelPaint
                val safeV = clipText(v, billValuePaint, leftSumW * 0.55f)
                val valW = billValuePaint.measureText(safeV)
                val safeLbl = clipText(lbl, activeLabelPaint, leftSumW - 20f - valW - 6f)
                c.drawText(safeLbl, leftSumX + 10f, by, activeLabelPaint)
                c.drawText(safeV, leftSumX + leftSumW - 10f, by, billValuePaint)
                by += 15.5f
            }

            c.drawText(
                clipText("PAYMENT CONFIRMATION", summaryHeaderPaint, rightSumW - 20f),
                rightSumX + 10f,
                y + 14f,
                summaryHeaderPaint
            )

            val yellowBar = RectF(rightSumX + 8f, y + 22f, rightSumX + rightSumW - 8f, y + 54f)
            c.drawRoundRect(yellowBar, 6f, 6f, p.yellowFillPaint)
            val recAmtPaint = TextPaint(p.boldPaint).apply {
                textSize = 11.4f
                textAlign = Paint.Align.RIGHT
                isLinearText = true
                isSubpixelText = true
            }
            val recLblPaint = TextPaint(p.boldPaint).apply {
                textSize = 8.8f
                textAlign = Paint.Align.LEFT
                isLinearText = true
                isSubpixelText = true
            }
            val safeRecAmt = clipText(formatInr(receiptAmount), recAmtPaint, (yellowBar.width() - 20f) * 0.65f)
            val amtW = recAmtPaint.measureText(safeRecAmt)
            val fmR = recAmtPaint.fontMetrics
            c.drawText(
                safeRecAmt,
                yellowBar.right - 10f,
                yellowBar.centerY() - (fmR.ascent + fmR.descent) / 2f,
                recAmtPaint
            )
            val fmL = recLblPaint.fontMetrics
            c.drawText(
                clipText("AMOUNT RECEIVED", recLblPaint, yellowBar.width() - 20f - amtW - 6f),
                yellowBar.left + 10f,
                yellowBar.centerY() - (fmL.ascent + fmL.descent) / 2f,
                recLblPaint
            )

            val wordsHdrPaint = TextPaint(p.mutedPaint).apply {
                textAlign = Paint.Align.LEFT
                textSize = 7.2f
                isLinearText = true
                isSubpixelText = true
            }
            c.drawText(
                clipText("AMOUNT IN WORDS", wordsHdrPaint, rightSumW - 20f),
                rightSumX + 10f,
                y + 68f,
                wordsHdrPaint
            )

            c.save()
            c.translate(rightSumX + 10f, y + 73f)
            wordsLayout.draw(c)
            c.restore()
        }
        writer.y += sumH + 12f

        // 5. Receipt Declaration Box
        val orderRefText = order.orderNo.ifBlank { "this job" }
        val regText = order.vehicleRegNo.ifBlank { "Registered Vehicle" }
        val ackText = "Received with thanks from ${order.customerName.ifBlank { "Customer" }} " +
            "against Repair Order $orderRefText ($regText). " +
            "Remaining balance on this order: ${formatInr(totals.balanceDue)}. All disputes subject to Purnea, Bihar jurisdiction."
        val ackPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(55, 58, 66)
            typeface = p.sansRegular
            textSize = 8.0f
            isLinearText = true
            isSubpixelText = true
        }
        val ackLayout = buildLayout(ackText, ackPaint, CONTENT_WIDTH - 22f)
        val ackH = 26f + ackLayout.height.toFloat()

        writer.ensureSpace(ackH + 12f)
        if (!dryRun) {
            val c = writer.canvas
            val y = writer.y
            val ackRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + ackH)
            c.drawRoundRect(ackRect, 7f, 7f, p.softCreamPaint)
            c.drawRoundRect(ackRect, 7f, 7f, p.cardBorderPaint)
            val ackHdrPaint = TextPaint(p.boldPaint).apply {
                textSize = 7.6f
                textAlign = Paint.Align.LEFT
                isLinearText = true
                isSubpixelText = true
            }
            c.drawText(clipText("DECLARATION & NOTE", ackHdrPaint, CONTENT_WIDTH - 20f), MARGIN + 10f, y + 14f, ackHdrPaint)
            c.save()
            c.translate(MARGIN + 10f, y + 20f)
            ackLayout.draw(c)
            c.restore()
        }
        writer.y += ackH + 14f

        // 6. Signature Block
        val sigBlockH = 40f
        writer.ensureSpace(sigBlockH)
        if (!dryRun) {
            val c = writer.canvas
            val left = MARGIN
            val right = PAGE_WIDTH - MARGIN
            val sigLineY = writer.y + 24f
            c.drawLine(left, sigLineY, left + 175f, sigLineY, p.sigLinePaint)
            val sigLeftPaint = TextPaint(p.boldPaint).apply {
                textSize = 8.4f
                textAlign = Paint.Align.LEFT
                isLinearText = true
                isSubpixelText = true
            }
            c.drawText(clipText("Customer Signature", sigLeftPaint, CONTENT_WIDTH * 0.48f), left, sigLineY + 12f, sigLeftPaint)

            c.drawLine(right - 205f, sigLineY, right, sigLineY, p.sigLinePaint)
            val sigRightPaint = TextPaint(p.boldPaint).apply {
                textSize = 8.4f
                textAlign = Paint.Align.RIGHT
                isLinearText = true
                isSubpixelText = true
            }
            c.drawText(clipText("Authorised Signature, ${WorkshopInfo.NAME}", sigRightPaint, CONTENT_WIDTH * 0.48f), right, sigLineY + 12f, sigRightPaint)
        }
        writer.y += sigBlockH

        writer.finishAll()
    }

    fun escapeHtml(input: String?): String {
        if (input.isNullOrEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&#39;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun buildRepairOrderHtml(order: RepairOrder, logoDataUri: String): String {
        val totals = calculateOrderTotals(order)
        val isLumpSum = order.isLumpSumDeal
        val lumpSumMode = LumpSumReceiptMode.fromValue(order.lumpSumReceiptMode)
        val hideLinePrices = isLumpSum && lumpSumMode == LumpSumReceiptMode.COMBINED_PACKAGE

        val filledWork = order.workLines.filter {
            it.description.isNotBlank() || it.type.isNotBlank() || it.amount > 0.0
        }
        val workRowsCount = maxOf(6, filledWork.size)
        val workRowsHtml = buildString {
            for (i in 0 until workRowsCount) {
                val line = filledWork.getOrNull(i)
                val sno = (i + 1).toString()
                val desc = if (line != null) escapeHtml(line.description) else "&nbsp;"
                val type = if (line != null && line.type.isNotBlank()) escapeHtml(line.type) else if (line != null && line.amount > 0.0) "Other" else "&nbsp;"
                val amt = if (line != null && (line.amount > 0.0 || line.description.isNotBlank())) {
                    if (hideLinePrices) "Included" else escapeHtml(formatInr(line.amount))
                } else "&nbsp;"
                append("<tr><td class=\"center\">$sno</td><td>$desc</td><td class=\"center\">$type</td><td class=\"right\">$amt</td></tr>")
            }
        }

        val filledAdd = order.additionalWorkLines.filter {
            it.description.isNotBlank() || it.dateAdded.isNotBlank() || it.amount > 0.0
        }
        val addRowsCount = maxOf(2, filledAdd.size)
        val addRowsHtml = buildString {
            for (i in 0 until addRowsCount) {
                val line = filledAdd.getOrNull(i)
                val sno = (i + 1).toString()
                val desc = if (line != null) escapeHtml(line.description) else "&nbsp;"
                val dt = if (line != null && line.dateAdded.isNotBlank()) escapeHtml(line.dateAdded) else "&nbsp;"
                val amt = if (line != null && (line.amount > 0.0 || line.description.isNotBlank())) {
                    if (hideLinePrices) "Included" else escapeHtml(formatInr(line.amount))
                } else "&nbsp;"
                append("<tr><td class=\"center\">$sno</td><td>$desc</td><td class=\"center\">$dt</td><td class=\"right\">$amt</td></tr>")
            }
        }

        val billedParts = order.parts.filter {
            !it.isCustomerSupplied && (it.partName.isNotBlank() || it.rate > 0.0)
        }
        val customerParts = order.parts.filter {
            it.isCustomerSupplied && (it.partName.isNotBlank() || it.rate > 0.0 || it.qty > 0.0)
        }
        val partsRowsCount = maxOf(3, billedParts.size)
        val partsRowsHtml = buildString {
            for (i in 0 until partsRowsCount) {
                val p = billedParts.getOrNull(i)
                val sno = (i + 1).toString()
                val name = if (p != null) escapeHtml(p.partName) else "&nbsp;"
                val qty = if (p != null) escapeHtml(formatQty(p.qty)) else "&nbsp;"
                val rate = if (p != null) {
                    if (hideLinePrices) "&mdash;" else escapeHtml(formatInr(p.rate))
                } else "&nbsp;"
                val sup = if (p != null) escapeHtml(p.suppliedBy) else "&nbsp;"
                val st = if (p != null) escapeHtml(p.status) else "&nbsp;"
                val amt = if (p != null) {
                    if (hideLinePrices) "Included" else escapeHtml(formatInr(p.lineAmount))
                } else "&nbsp;"
                append("<tr><td class=\"center\">$sno</td><td>$name</td><td class=\"center\">$qty</td><td class=\"right\">$rate</td><td class=\"center\">$sup</td><td class=\"center\">$st</td><td class=\"right\">$amt</td></tr>")
            }
        }

        val customerPartsSection = if (customerParts.isNotEmpty()) {
            val rows = buildString {
                customerParts.forEachIndexed { idx, p ->
                    append("<tr><td class=\"center\">${idx + 1}</td><td>${escapeHtml(p.partName)}</td><td class=\"center\">${escapeHtml(formatQty(p.qty))}</td><td class=\"center\">Customer</td><td class=\"center\">${escapeHtml(p.status)}</td><td class=\"right\">Not Billed</td></tr>")
                }
            }
            "<div class=\"sub-label\">Customer-Supplied Parts (Not Billed)</div><table><tbody>$rows</tbody></table>"
        } else ""

        val filledPayments = order.payments.filter {
            it.amount > 0.0 || it.reference.isNotBlank() || it.receivedBy.isNotBlank()
        }
        val payRowsCount = maxOf(2, filledPayments.size)
        val payRowsHtml = buildString {
            for (i in 0 until payRowsCount) {
                val p = filledPayments.getOrNull(i)
                val sno = (i + 1).toString()
                val dt = if (p != null) escapeHtml(p.date) else "&nbsp;"
                val mode = if (p != null) escapeHtml(p.mode) else "&nbsp;"
                val ref = if (p != null) escapeHtml(p.reference) else "&nbsp;"
                val recBy = if (p != null) escapeHtml(p.receivedBy) else "&nbsp;"
                val amt = if (p != null) escapeHtml(formatInr(p.amount)) else "&nbsp;"
                append("<tr><td class=\"center\">$sno</td><td class=\"center\">$dt</td><td class=\"center\">$mode</td><td>$ref</td><td>$recBy</td><td class=\"right\">$amt</td></tr>")
            }
        }

        val logoImgHtml = if (logoDataUri.isNotEmpty()) {
            """<img src="$logoDataUri" alt="Repair Order" class="logo-img" />"""
        } else ""

        val termsLeftHtml = WorkshopInfo.TERMS_COLUMN_LEFT.joinToString("<br/>") { escapeHtml(it) }
        val termsRightHtml = WorkshopInfo.TERMS_COLUMN_RIGHT.joinToString("<br/>") { escapeHtml(it) }

        val insuranceSectionHtml = if (order.isInsuranceClaim()) {
            val policyTypeLabel = escapeHtml(PolicyType.fromLabel(order.policyType).label)
            val stageLabel = escapeHtml(SurveyStage.fromLabel(order.surveyStage).label)
            val insCo = escapeHtml(order.insuranceCompany.ifBlank { "Not provided" })
            val claimNo = escapeHtml(order.claimRefNo.ifBlank { "Not provided" })
            val policyNo = escapeHtml(order.policyNumber.ifBlank { "Not provided" })
            val expiry = escapeHtml(order.policyExpiryDate.ifBlank { "Not provided" })
            val surveyor = escapeHtml(order.surveyorName.ifBlank { "Not assigned" })
            val surveyorMob = escapeHtml(order.surveyorPhone.ifBlank { "Not provided" })
            """
            <div class="insurance-block">
              <div class="sub-label">Insurance Claim &amp; Surveyor</div>
              <div>Policy Type: $policyTypeLabel | Stage: $stageLabel | Company: $insCo</div>
              <div>Claim No: $claimNo | Policy No: $policyNo | Expiry: $expiry</div>
              <div>Surveyor: $surveyor | Mobile: $surveyorMob</div>
            </div>
            """.trimIndent()
        } else ""

        val includedMaterials = if (order.includeMaterialsInReceipt) {
            order.materialUsages.filter {
                it.materialName.isNotBlank() || it.qty > 0.0 || it.effectiveAmount > 0.0
            }
        } else {
            emptyList()
        }
        val materialsSectionHtml = if (includedMaterials.isNotEmpty()) {
            val rows = buildString {
                includedMaterials.forEachIndexed { idx, mat ->
                    val label = buildString {
                        append(mat.materialName.ifBlank { "Workshop Material" })
                        if (mat.sizeVariant.isNotBlank()) append(" (${mat.sizeVariant})")
                    }
                    append("<tr><td class=\"center\">${idx + 1}</td><td>${escapeHtml(label)}</td><td class=\"center\">${escapeHtml(formatQty(mat.qty))}</td><td class=\"right\">${escapeHtml(formatInr(mat.unitRate))}</td><td class=\"right\">${escapeHtml(formatInr(mat.effectiveAmount))}</td></tr>")
                }
            }
            "<div class=\"sub-label\">Workshop Materials &amp; Consumables</div><table><tbody>$rows</tbody></table>"
        } else ""

        val lumpSumSummaryHtml = when {
            isLumpSum && hideLinePrices -> """
                <div>Billing Mode: Package Deal (Single Total)</div>
                <div>Package Total: ${escapeHtml(formatInr(totals.baseRepairCost))}</div>
            """.trimIndent()
            isLumpSum -> {
                val adjLabel = if (totals.packageAdjustment < -0.004) "Package Discount" else "Package Adjustment"
                val adjVal = if (totals.packageAdjustment > 0.004) "+${formatInr(totals.packageAdjustment)}" else formatInr(totals.packageAdjustment)
                """
                    <div>Itemized Total: ${escapeHtml(formatInr(totals.itemizedSubtotal))}</div>
                    <div>$adjLabel: ${escapeHtml(adjVal)}</div>
                    <div>Package Total: ${escapeHtml(formatInr(totals.baseRepairCost))}</div>
                """.trimIndent()
            }
            else -> ""
        }

        return """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<style>
@page { size: A4; margin: 10mm; }
body { font-family: sans-serif; font-size: 11px; color: #13151B; margin: 0; padding: 0; }
table { width: 100%; table-layout: fixed; border-collapse: collapse; margin-bottom: 8px; }
th, td { border: 1px solid #C8CDD8; padding: 4px 6px; word-break: break-word; overflow-wrap: anywhere; }
.center { text-align: center; }
.right { text-align: right; }
.sub-label { font-weight: bold; margin: 6px 0 3px; font-size: 11px; }
.insurance-block { border: 1px solid #C8CDD8; padding: 6px; margin-bottom: 8px; }
.logo-img { max-height: 44px; width: auto; }
</style>
</head>
<body>
  <div>GSTIN: ${escapeHtml(WorkshopInfo.GSTIN)}</div>
  $logoImgHtml
  <div>${escapeHtml(WorkshopInfo.NAME)} - ${escapeHtml(WorkshopInfo.ADDRESS)}</div>
  <div>Order No: ${escapeHtml(order.orderNo)} | Date: ${escapeHtml(order.date)}</div>
  <div>Customer: ${escapeHtml(order.customerName)} | Reg: ${escapeHtml(order.vehicleRegNo)} | Chassis: ${escapeHtml(order.chassisNo)} | Engine: ${escapeHtml(order.engineNo)}</div>
  $insuranceSectionHtml
  <table><tbody>$workRowsHtml</tbody></table>
  <table><tbody>$addRowsHtml</tbody></table>
  <table><tbody>$partsRowsHtml</tbody></table>
  $customerPartsSection
  $materialsSectionHtml
  $lumpSumSummaryHtml
  <div>TOTAL AMOUNT: ${escapeHtml(formatInr(totals.totalAmount))}</div>
  <table><tbody>$payRowsHtml</tbody></table>
  <div>$termsLeftHtml</div>
  <div>$termsRightHtml</div>
</body>
</html>
        """.trimIndent()
    }
}
