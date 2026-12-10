package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.PerfTestActivity
import com.example.model.OrderCardUiModel
import com.example.ui.components.RepairOrderSummaryCard
import com.example.ui.theme.StatusGreenLight
import com.example.ui.theme.WorkshopRed
import com.example.ui.theme.WorkshopYellow

private enum class PerfTestMode(val label: String) {
    MODE_A("A"),
    MODE_B("B"),
    MODE_C("C"),
    MODE_D("D")
}

private val PerfRowShape = RoundedCornerShape(10.dp)
private val PerfChipShape = RoundedCornerShape(8.dp)

@Composable
fun PerfTestScreen(
    sampleOrderUiModel: OrderCardUiModel?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    var mode by remember { mutableStateOf(PerfTestMode.MODE_A) }
    val cardModel = remember(sampleOrderUiModel) {
        sampleOrderUiModel ?: createFallbackPerfOrderUiModel()
    }
    val launchBareActivity = remember(context) {
        {
            context.startActivity(Intent(context, PerfTestActivity::class.java))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(36.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, PerfChipShape)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, PerfChipShape)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 10.dp)
                    .testTag("perf_test_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            PerfTestMode.entries.forEach { entry ->
                val selected = mode == entry
                val bgColor = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
                val fgColor = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .background(bgColor, PerfChipShape)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, PerfChipShape)
                        .clickable {
                            mode = entry
                            if (entry == PerfTestMode.MODE_D) {
                                launchBareActivity()
                            }
                        }
                        .testTag("perf_mode_${entry.label}")
                ) {
                    Text(
                        text = entry.label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = fgColor,
                        maxLines = 1
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(36.dp)
                    .background(WorkshopYellow, PerfChipShape)
                    .clickable(onClick = launchBareActivity)
                    .padding(horizontal = 10.dp)
                    .testTag("perf_open_bare_test")
            ) {
                Text(
                    text = "Open bare test",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        when (mode) {
            PerfTestMode.MODE_A -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(
                        count = 80,
                        key = { index -> "perf_a_$index" },
                        contentType = { "perf_a" }
                    ) { index ->
                        Text(text = "Row ${index + 1}")
                    }
                }
            }

            PerfTestMode.MODE_B -> {
                val surfaceColor = MaterialTheme.colorScheme.surface
                val borderColor = MaterialTheme.colorScheme.outlineVariant
                val btnBg = MaterialTheme.colorScheme.surfaceVariant
                val onSurface = MaterialTheme.colorScheme.onSurface
                val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        count = 80,
                        key = { index -> "perf_b_$index" },
                        contentType = { "perf_b" }
                    ) { index ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(surfaceColor, PerfRowShape)
                                .border(1.dp, borderColor, PerfRowShape)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Row ${index + 1} • MH 12 AB ${1000 + index}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Customer Sample • Service & Painting",
                                fontSize = 12.sp,
                                color = onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Total ₹12,500 • Paid ₹8,000 • Due ₹4,500",
                                fontSize = 12.sp,
                                color = onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("Btn 1", "Btn 2", "Btn 3").forEach { btnLabel ->
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(30.dp)
                                            .background(btnBg, PerfChipShape)
                                            .border(1.dp, borderColor, PerfChipShape)
                                            .clickable {}
                                    ) {
                                        Text(
                                            text = btnLabel,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            PerfTestMode.MODE_C -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        count = 30,
                        key = { index -> "perf_c_$index" },
                        contentType = { "perf_c_order_card" }
                    ) {
                        RepairOrderSummaryCard(
                            uiModel = cardModel,
                            isDark = isDark,
                            onOpenTab = { _, _ -> },
                            onDuplicate = {},
                            onTogglePin = {},
                            onQuickStatusChange = { _, _ -> },
                            onMarkPaid = { _, _ -> },
                            onOpenReceiptScreen = {},
                            onNotifyMessage = {}
                        )
                    }
                }
            }

            PerfTestMode.MODE_D -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Bare Activity Test (Mode D)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Opens PerfTestActivity with default MaterialTheme and 80 plain Text rows without Scaffold.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(44.dp)
                            .background(WorkshopYellow, PerfChipShape)
                            .clickable(onClick = launchBareActivity)
                            .padding(horizontal = 18.dp)
                    ) {
                        Text(
                            text = "Open bare test",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondary
                        )
                    }
                }
            }
        }
    }
}

private fun createFallbackPerfOrderUiModel(): OrderCardUiModel {
    return OrderCardUiModel(
        orderId = "perf_sample_1",
        orderKeyLabel = "RO-101",
        orderNoDisplay = "RO-101",
        orderNoCopyValue = "RO-101",
        isPinned = false,
        cardSurfaceColor = androidx.compose.ui.graphics.Color.White,
        cardBorderColor = androidx.compose.ui.graphics.Color(0xFFE0E5EE),
        pinnedBgColor = androidx.compose.ui.graphics.Color(0xFFFFEDE0),
        pinnedTextColor = androidx.compose.ui.graphics.Color(0xFFE65100),
        pinIconBgColor = androidx.compose.ui.graphics.Color(0xFFEDF0F6),
        pinIconTintColor = androidx.compose.ui.graphics.Color(0xFF4A505E),
        regDisplay = "BR11PC6789",
        regCopyValue = "BR11PC6789",
        subtitleDisplay = "Jeep Compass • Red+Black • 10 Dec",
        customerNameDisplay = "Sample Customer",
        phone = "9876543210",
        isInsurance = false,
        policyLabel = "",
        policyBgColor = WorkshopYellow,
        policyTextColor = StatusGreenLight,
        stageLabel = "",
        insuranceCompanyDisplay = "",
        workStatusLabel = "In Progress",
        workStatusBgColor = WorkshopYellow,
        workStatusTextColor = WorkshopRed,
        paymentStatusLabel = "Partial",
        paymentStatusBgColor = WorkshopYellow,
        paymentStatusTextColor = WorkshopRed,
        hasTasks = true,
        progressFraction = 0.6f,
        progressTrackColor = androidx.compose.ui.graphics.Color(0xFFEDF0F6),
        progressFillColor = StatusGreenLight,
        progressStatusText = "3 of 5 tasks done",
        progressStatusColor = StatusGreenLight,
        progressDoneText = "60%",
        progressDoneColor = StatusGreenLight,
        showFollowUp = false,
        followUpLabel = "",
        followUpBgColor = WorkshopYellow,
        followUpTextColor = WorkshopRed,
        showMarkPaid = true,
        markPaidBgColor = androidx.compose.ui.graphics.Color(0xFFE6F4EA),
        markPaidTextColor = StatusGreenLight,
        actionNeutralBgColor = androidx.compose.ui.graphics.Color(0xFFEDF0F6),
        actionNeutralIconColor = androidx.compose.ui.graphics.Color(0xFF4A505E),
        actionNeutralTextColor = androidx.compose.ui.graphics.Color(0xFF13151B),
        receiptBgColor = androidx.compose.ui.graphics.Color(0xFFFFF1C2),
        receiptContentColor = androidx.compose.ui.graphics.Color(0xFF13151B),
        callBgColor = androidx.compose.ui.graphics.Color(0xFFEDF0F6),
        callTextColor = WorkshopRed,
        whatsAppBgColor = androidx.compose.ui.graphics.Color(0xFFE6F4EA),
        whatsAppTextColor = StatusGreenLight,
        noteDisplay = "",
        noteTextColor = androidx.compose.ui.graphics.Color(0xFF4A505E),
        hasMaterialsCost = false,
        materialsLabel = "",
        materialsFormatted = "",
        materialsBgColor = androidx.compose.ui.graphics.Color(0xFFEDF0F6),
        materialsTextColor = androidx.compose.ui.graphics.Color(0xFF4A505E),
        dividerColor = androidx.compose.ui.graphics.Color(0xFFE0E5EE),
        onSurfaceColor = androidx.compose.ui.graphics.Color(0xFF13151B),
        onSurfaceVariantColor = androidx.compose.ui.graphics.Color(0xFF4A505E),
        totalAnnotated = AnnotatedString("Total ₹12,000"),
        paidAnnotated = AnnotatedString("Paid ₹7,000"),
        dueAnnotated = AnnotatedString("Due ₹5,000"),
        markPaidLabels = listOf("Cash" to "Mark Paid (Cash)", "UPI" to "Mark Paid (UPI)"),
        whatsAppMessage = ""
    )
}
