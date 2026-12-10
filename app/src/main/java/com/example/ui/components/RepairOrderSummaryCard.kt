package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.OrderCardUiModel
import com.example.model.WorkStatus
import com.example.ui.theme.Dimens
import com.example.ui.theme.WorkshopBlack
import com.example.ui.theme.WorkshopYellow
import com.example.viewmodel.OrderDetailTab

private val CardShape10 = Dimens.CardShape
private val CardPill7 = RoundedCornerShape(7.dp)
private val CardPill6 = RoundedCornerShape(6.dp)
private val CardPill5 = RoundedCornerShape(5.dp)
private val CardPill4 = RoundedCornerShape(4.dp)

@Composable
private fun CardActionButton(
    label: String,
    icon: ImageVector,
    contentDescription: String?,
    bgColor: Color,
    fgColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = fgColor,
    bold: Boolean = false,
    borderColor: Color? = null
) {
    val baseModifier = modifier
        .height(32.dp)
        .background(bgColor, CardPill6)
    val borderedModifier = if (borderColor != null) {
        baseModifier.border(1.dp, borderColor, CardPill6)
    } else {
        baseModifier
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = borderedModifier
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = fgColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun RepairOrderSummaryCard(
    uiModel: OrderCardUiModel,
    isDark: Boolean,
    isSelectedInTablet: Boolean = false,
    isStatusMenuOpen: Boolean = false,
    isMarkPaidMenuOpen: Boolean = false,
    onRequestStatusMenu: (String?) -> Unit = {},
    onRequestMarkPaidMenu: (String?) -> Unit = {},
    onOpenTab: (String, OrderDetailTab) -> Unit,
    onDuplicate: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onQuickStatusChange: (String, String) -> Unit,
    onMarkPaid: (String, String) -> Unit,
    onOpenReceiptScreen: (String) -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val orderId = uiModel.orderId
    val orderKeyLabel = uiModel.orderKeyLabel

    val cardBorderColor = if (isSelectedInTablet) MaterialTheme.colorScheme.primary else uiModel.cardBorderColor

    val onCardClick = remember(orderId, onOpenTab) {
        { onOpenTab(orderId, OrderDetailTab.CUSTOMER) }
    }
    val onPinClick = remember(orderId, onTogglePin, haptic) {
        {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onTogglePin(orderId)
        }
    }
    val onStatusMenuOpenClick = remember(orderId, onRequestStatusMenu) {
        { onRequestStatusMenu(orderId) }
    }
    val onDismissStatusMenu = remember(onRequestStatusMenu) {
        { onRequestStatusMenu(null) }
    }
    val onWorkClick = remember(orderId, onOpenTab) {
        { onOpenTab(orderId, OrderDetailTab.WORK) }
    }
    val onPayClick = remember(orderId, onOpenTab) {
        { onOpenTab(orderId, OrderDetailTab.PAYMENTS) }
    }
    val onDuplicateClick = remember(orderId, onDuplicate, haptic) {
        {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onDuplicate(orderId)
        }
    }
    val onMarkPaidMenuOpenClick = remember(orderId, onRequestMarkPaidMenu) {
        { onRequestMarkPaidMenu(orderId) }
    }
    val onDismissMarkPaidMenu = remember(onRequestMarkPaidMenu) {
        { onRequestMarkPaidMenu(null) }
    }
    val onReceiptClick = remember(orderId, onOpenReceiptScreen) {
        { onOpenReceiptScreen(orderId) }
    }
    val onCallClick = remember(orderId, uiModel.phone, onNotifyMessage, context) {
        { launchDialCustomer(context, uiModel.phone, onNotifyMessage) }
    }
    val onWhatsAppClick = remember(orderId, uiModel.phone, uiModel.whatsAppMessage, onNotifyMessage, context) {
        {
            launchWhatsAppCustomer(
                context = context,
                phone = uiModel.phone,
                message = uiModel.whatsAppMessage,
                onError = onNotifyMessage
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(uiModel.cardSurfaceColor, CardShape10)
            .border(1.dp, cardBorderColor, CardShape10)
            .clickable(onClick = onCardClick)
            .padding(Dimens.CardPadding)
            .testTag("order_card_$orderKeyLabel")
    ) {
        // Top header: [PINNED] + Reg No + [Pin Icon] + [Order No]
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (uiModel.isPinned) {
                Text(
                    text = "PINNED",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = uiModel.pinnedTextColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .background(uiModel.pinnedBgColor, CardPill4)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
            Text(
                text = uiModel.regDisplay,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = uiModel.onSurfaceColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.PushPin,
                contentDescription = if (uiModel.isPinned) "Unpin order ${uiModel.orderNoDisplay}" else "Pin order ${uiModel.orderNoDisplay}",
                tint = uiModel.pinIconTintColor,
                modifier = Modifier
                    .size(26.dp)
                    .background(uiModel.pinIconBgColor, CardPill6)
                    .clickable(onClick = onPinClick)
                    .padding(6.dp)
                    .testTag("pin_order_btn_$orderKeyLabel")
            )
            Text(
                text = uiModel.orderNoDisplay,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = WorkshopBlack,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .background(WorkshopYellow, CardPill5)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            )
        }

        // Subtitle: Car Model • Customer (Phone)
        Text(
            text = uiModel.subtitleDisplay,
            fontSize = 12.sp,
            color = uiModel.onSurfaceVariantColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp)
        )

        // Insurance strip (if insurance order)
        if (uiModel.isInsurance) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = uiModel.policyLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = uiModel.policyTextColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .background(uiModel.policyBgColor, CardPill5)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Text(
                    text = uiModel.stageLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = uiModel.onSurfaceVariantColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .background(uiModel.actionNeutralBgColor, CardPill5)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                if (uiModel.insuranceCompanyDisplay.isNotEmpty()) {
                    Text(
                        text = uiModel.insuranceCompanyDisplay,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = uiModel.onSurfaceVariantColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        // Row 1: status dropdown + payment badge (+ follow-up badge if active)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .background(uiModel.workStatusBgColor, CardPill7)
                        .clickable(onClick = onStatusMenuOpenClick)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("card_status_badge_$orderKeyLabel")
                ) {
                    Text(
                        text = uiModel.workStatusLabel,
                        color = uiModel.workStatusTextColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Change status",
                        tint = uiModel.workStatusTextColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (isStatusMenuOpen) {
                    val checkTint = MaterialTheme.colorScheme.primary
                    DropdownMenu(
                        expanded = true,
                        onDismissRequest = onDismissStatusMenu
                    ) {
                        WorkStatus.options.forEach { option ->
                            val isCurrent = option.equals(uiModel.workStatusLabel, ignoreCase = true)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                trailingIcon = if (isCurrent) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = checkTint,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    onDismissStatusMenu()
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onQuickStatusChange(orderId, option)
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = uiModel.paymentStatusLabel,
                color = uiModel.paymentStatusTextColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .background(uiModel.paymentStatusBgColor, CardPill7)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )

            if (uiModel.showFollowUp) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .background(uiModel.followUpBgColor, CardPill7)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = uiModel.followUpTextColor,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = uiModel.followUpLabel,
                        color = uiModel.followUpTextColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        // Row 2: Work, Pay, Receipt, Copy — 4 equal-width buttons via shared CardActionButton
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CardActionButton(
                label = "Work",
                icon = Icons.Default.Build,
                contentDescription = "Open Work tab",
                bgColor = uiModel.actionNeutralBgColor,
                fgColor = uiModel.actionNeutralTextColor,
                iconTint = uiModel.actionNeutralIconColor,
                onClick = onWorkClick,
                modifier = Modifier.weight(1f)
            )
            CardActionButton(
                label = "Pay",
                icon = Icons.Default.Payments,
                contentDescription = "Open Payments tab",
                bgColor = uiModel.actionNeutralBgColor,
                fgColor = uiModel.actionNeutralTextColor,
                iconTint = uiModel.actionNeutralIconColor,
                onClick = onPayClick,
                modifier = Modifier.weight(1f)
            )
            CardActionButton(
                label = "Receipt",
                icon = Icons.Default.Print,
                contentDescription = "Print Receipt ${uiModel.orderNoDisplay}",
                bgColor = uiModel.receiptBgColor,
                fgColor = uiModel.receiptContentColor,
                bold = true,
                onClick = onReceiptClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("card_receipt_btn_$orderKeyLabel")
            )
            CardActionButton(
                label = "Copy",
                icon = Icons.Default.ContentCopy,
                contentDescription = "Duplicate order ${uiModel.orderNoDisplay}",
                bgColor = uiModel.actionNeutralBgColor,
                fgColor = uiModel.actionNeutralTextColor,
                iconTint = uiModel.actionNeutralIconColor,
                onClick = onDuplicateClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("card_duplicate_btn_$orderKeyLabel")
            )
        }

        // Work task progress indicator
        if (uiModel.hasTasks) {
            Spacer(modifier = Modifier.height(5.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .background(uiModel.progressTrackColor, CardPill4)
            ) {
                if (uiModel.progressFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(uiModel.progressFraction)
                            .fillMaxHeight()
                            .background(uiModel.progressFillColor, CardPill4)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = uiModel.progressStatusText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = uiModel.progressStatusColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = uiModel.progressDoneText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = uiModel.progressDoneColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Row 3 (only when relevant): Mark Paid, Call, WhatsApp as equal-width buttons
        if (uiModel.showMarkPaid || uiModel.phone.isNotEmpty()) {
            Spacer(modifier = Modifier.height(5.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (uiModel.showMarkPaid) {
                    Box(modifier = Modifier.weight(1f)) {
                        CardActionButton(
                            label = "Mark Paid",
                            icon = Icons.Default.CheckCircle,
                            contentDescription = null,
                            bgColor = uiModel.markPaidBgColor,
                            fgColor = uiModel.markPaidTextColor,
                            bold = true,
                            onClick = onMarkPaidMenuOpenClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_mark_paid_$orderKeyLabel")
                        )
                        if (isMarkPaidMenuOpen) {
                            DropdownMenu(
                                expanded = true,
                                onDismissRequest = onDismissMarkPaidMenu
                            ) {
                                uiModel.markPaidLabels.forEach { (mode, labelText) ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = labelText,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        onClick = {
                                            onDismissMarkPaidMenu()
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onMarkPaid(orderId, mode)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiModel.phone.isNotEmpty()) {
                    CardActionButton(
                        label = "Call",
                        icon = Icons.Default.Call,
                        contentDescription = "Call ${uiModel.customerNameDisplay}",
                        bgColor = uiModel.callBgColor,
                        fgColor = uiModel.callTextColor,
                        onClick = onCallClick,
                        modifier = Modifier.weight(1f)
                    )
                    CardActionButton(
                        label = "WhatsApp",
                        icon = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = "WhatsApp ${uiModel.customerNameDisplay}",
                        bgColor = uiModel.whatsAppBgColor,
                        fgColor = uiModel.whatsAppTextColor,
                        onClick = onWhatsAppClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (uiModel.noteDisplay.isNotEmpty()) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = uiModel.noteDisplay,
                fontSize = 10.sp,
                color = uiModel.noteTextColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(5.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(uiModel.materialsBgColor, CardPill6)
                .padding(horizontal = 7.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = uiModel.materialsLabel,
                fontSize = 10.sp,
                fontWeight = if (uiModel.hasMaterialsCost) FontWeight.SemiBold else FontWeight.Normal,
                color = uiModel.materialsTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = uiModel.materialsFormatted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = uiModel.materialsTextColor,
                maxLines = 1,
                softWrap = false
            )
        }

        Spacer(modifier = Modifier.height(5.dp))
        HorizontalDivider(color = uiModel.dividerColor)
        Spacer(modifier = Modifier.height(4.dp))

        // Footer totals: 3-column weighted Row without custom Layout
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = uiModel.totalAnnotated,
                textAlign = TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = uiModel.paidAnnotated,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = uiModel.dueAnnotated,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
