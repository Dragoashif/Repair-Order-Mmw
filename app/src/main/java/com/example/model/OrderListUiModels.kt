package com.example.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString

object OrderListFilter {
    const val ALL = "All"
    const val INSURANCE = "Insurance"
    const val PENDING_WORK = "Pending Work"
    const val FOLLOW_UPS = "Follow-Ups"
    const val TODAY_FOLLOWUPS = "Today's Follow-ups"
    const val DUE_UNPAID = "Unpaid"
    const val PAID = "Paid"

    val chips: List<String> = listOf(
        ALL,
        WorkStatus.IN_PROGRESS.label,
        INSURANCE,
        DUE_UNPAID,
        TODAY_FOLLOWUPS,
        FOLLOW_UPS,
        PENDING_WORK,
        PAID,
        WorkStatus.ESTIMATE_GIVEN.label,
        WorkStatus.APPROVED.label,
        WorkStatus.READY.label,
        WorkStatus.DELIVERED.label
    )
}

@Immutable
data class WorkshopDashboardStats(
    val totalOrders: Int = 0,
    val inProgressCount: Int = 0,
    val pendingCount: Int = 0,
    val followUpCount: Int = 0,
    val totalDue: Double = 0.0,
    val totalDueFormatted: String = "₹0",
    val totalMaterialsCost: Double = 0.0,
    val totalMaterialsCostFormatted: String = "₹0"
)

@Immutable
data class OrderCardUiModel(
    val orderId: String,
    val orderKeyLabel: String,
    val orderNoDisplay: String,
    val orderNoCopyValue: String,
    val isPinned: Boolean,
    val cardSurfaceColor: Color,
    val cardBorderColor: Color,
    val pinnedBgColor: Color,
    val pinnedTextColor: Color,
    val pinIconBgColor: Color,
    val pinIconTintColor: Color,
    val regDisplay: String,
    val regCopyValue: String,
    val subtitleDisplay: String,
    val customerNameDisplay: String,
    val phone: String,
    val isInsurance: Boolean,
    val policyLabel: String,
    val policyBgColor: Color,
    val policyTextColor: Color,
    val stageLabel: String,
    val insuranceCompanyDisplay: String,
    val workStatusLabel: String,
    val workStatusBgColor: Color,
    val workStatusTextColor: Color,
    val paymentStatusLabel: String,
    val paymentStatusBgColor: Color,
    val paymentStatusTextColor: Color,
    val hasTasks: Boolean,
    val progressFraction: Float,
    val progressTrackColor: Color,
    val progressFillColor: Color,
    val progressStatusText: String,
    val progressStatusColor: Color,
    val progressDoneText: String,
    val progressDoneColor: Color,
    val showFollowUp: Boolean,
    val followUpLabel: String,
    val followUpBgColor: Color,
    val followUpTextColor: Color,
    val showMarkPaid: Boolean,
    val markPaidBgColor: Color,
    val markPaidTextColor: Color,
    val actionNeutralBgColor: Color,
    val actionNeutralIconColor: Color,
    val actionNeutralTextColor: Color,
    val receiptBgColor: Color,
    val receiptContentColor: Color,
    val callBgColor: Color,
    val callTextColor: Color,
    val whatsAppBgColor: Color,
    val whatsAppTextColor: Color,
    val noteDisplay: String,
    val noteTextColor: Color,
    val hasMaterialsCost: Boolean,
    val materialsLabel: String,
    val materialsFormatted: String,
    val materialsBgColor: Color,
    val materialsTextColor: Color,
    val dividerColor: Color,
    val onSurfaceColor: Color,
    val onSurfaceVariantColor: Color,
    val totalAnnotated: AnnotatedString,
    val paidAnnotated: AnnotatedString,
    val dueAnnotated: AnnotatedString,
    val markPaidLabels: List<Pair<String, String>>,
    val whatsAppMessage: String = ""
)

@Immutable
sealed interface OrdersFeedUiState {
    data object Loading : OrdersFeedUiState
    @Immutable
    data class Error(val message: String) : OrdersFeedUiState
    @Immutable
    data class Success(
        val allOrdersCount: Int,
        val dashboardMetrics: WorkshopDashboardStats,
        val selectedFilter: String,
        val pinnedCount: Int,
        val hiddenSearchMatchCount: Int,
        val uiModels: List<OrderCardUiModel>
    ) : OrdersFeedUiState
}

@Immutable
data class MaterialRateChipUi(
    val size: String,
    val label: String,
    val isDefault: Boolean
)

@Immutable
data class MaterialCardUiModel(
    val id: String,
    val name: String,
    val categoryLabel: String,
    val sizeKind: MaterialSizeKind,
    val showSizes: Boolean,
    val visibleDefaultSize: String,
    val unitRateFormatted: String,
    val perUnitLabel: String,
    val allowedRates: List<MaterialRateChipUi>,
    val notes: String,
    val isLowStock: Boolean,
    val stockText: String,
    val alertText: String,
    val stockColor: Color,
    val stockBadgeBg: Color,
    val stockBadgeBorder: Color,
    val sizeKindBg: Color,
    val defaultSizeBg: Color,
    val rateDefaultBg: Color,
    val rateNormalBg: Color,
    val dividerColor: Color,
    val badgeBg: Color,
    val badgeBorder: Color
)

@Immutable
data class MaterialFeedEntry(
    val item: MaterialItem,
    val ui: MaterialCardUiModel
)

