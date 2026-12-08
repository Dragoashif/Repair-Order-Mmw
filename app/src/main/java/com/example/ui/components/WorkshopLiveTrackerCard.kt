package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.OrderListFilter
import com.example.model.WorkStatus
import com.example.model.WorkshopDashboardStats
import com.example.ui.theme.WorkshopBlack
import com.example.ui.theme.WorkshopOrangeAccent
import com.example.ui.theme.WorkshopRed
import com.example.ui.theme.WorkshopYellow

private val TrackerCardShape = RoundedCornerShape(10.dp)
private val TrackerTileShape = RoundedCornerShape(7.dp)
private val TrackerBadgeShape = RoundedCornerShape(6.dp)
private val TrackerPinnedShape = RoundedCornerShape(4.dp)

private val TrackerDarkBg = Color(0xFF141822)
private val TrackerBorderColor = Color(0xFF33394A)
private val TrackerMaterialsBg = Color(0xFF1A1E2B)
private val TrackerTileBg = Color(0xFF212531)
private val TrackerPinnedBgTint = Color(0x38FF6F00)
private val TrackerMaterialsBorderTint = Color(0x73FF6F00)

@Composable
fun WorkshopLiveTrackerCard(
    stats: WorkshopDashboardStats,
    visibleOrdersCount: Int,
    pinnedCount: Int,
    selectedFilter: String,
    onSelectFilter: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val onToggleDueFilter = remember(selectedFilter, onSelectFilter) {
        {
            onSelectFilter(
                if (selectedFilter == OrderListFilter.DUE_UNPAID) OrderListFilter.ALL
                else OrderListFilter.DUE_UNPAID
            )
        }
    }
    val onToggleInProgressFilter = remember(selectedFilter, onSelectFilter) {
        {
            onSelectFilter(
                if (selectedFilter == WorkStatus.IN_PROGRESS.label) OrderListFilter.ALL
                else WorkStatus.IN_PROGRESS.label
            )
        }
    }
    val onTogglePendingFilter = remember(selectedFilter, onSelectFilter) {
        {
            onSelectFilter(
                if (selectedFilter == OrderListFilter.PENDING_WORK) OrderListFilter.ALL
                else OrderListFilter.PENDING_WORK
            )
        }
    }
    val onToggleFollowUpFilter = remember(selectedFilter, onSelectFilter) {
        {
            onSelectFilter(
                if (selectedFilter == OrderListFilter.FOLLOW_UPS) OrderListFilter.ALL
                else OrderListFilter.FOLLOW_UPS
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(TrackerDarkBg, TrackerCardShape)
            .border(1.dp, TrackerBorderColor, TrackerCardShape)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_vector_car),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .width(24.dp)
                        .height(14.dp)
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(
                            if (stats.inProgressCount > 0) WorkshopOrangeAccent else Color(0xFF66BB6A),
                            CircleShape
                        )
                )
                Text(
                    text = "LIVE TRACKER • $visibleOrdersCount/${stats.totalOrders}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFC4CAD8),
                    letterSpacing = 0.4.sp
                )
                if (pinnedCount > 0) {
                    Text(
                        text = "$pinnedCount pinned",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = WorkshopOrangeAccent,
                        modifier = Modifier
                            .background(TrackerPinnedBgTint, TrackerPinnedShape)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Due: ${stats.totalDueFormatted}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (selectedFilter == OrderListFilter.DUE_UNPAID) Color.White else WorkshopBlack,
                modifier = Modifier
                    .background(
                        if (selectedFilter == OrderListFilter.DUE_UNPAID) WorkshopRed else WorkshopYellow,
                        TrackerBadgeShape
                    )
                    .clickable(onClick = onToggleDueFilter)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            TrackerStatTile(
                title = "In Progress",
                count = stats.inProgressCount,
                accentColor = Color(0xFFFF8A65),
                icon = Icons.Default.Build,
                isSelected = selectedFilter == WorkStatus.IN_PROGRESS.label,
                onClick = onToggleInProgressFilter,
                modifier = Modifier.weight(1f)
            )
            TrackerStatTile(
                title = "Pending",
                count = stats.pendingCount,
                accentColor = WorkshopYellow,
                icon = Icons.Default.HourglassTop,
                isSelected = selectedFilter == OrderListFilter.PENDING_WORK,
                onClick = onTogglePendingFilter,
                modifier = Modifier.weight(1f)
            )
            TrackerStatTile(
                title = "Follow-Up",
                count = stats.followUpCount,
                accentColor = Color(0xFF81C784),
                icon = Icons.Default.NotificationsActive,
                isSelected = selectedFilter == OrderListFilter.FOLLOW_UPS,
                onClick = onToggleFollowUpFilter,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TrackerMaterialsBg, TrackerBadgeShape)
                .border(1.dp, TrackerMaterialsBorderTint, TrackerBadgeShape)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Workshop Materials Total",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFD5DAE6),
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stats.totalMaterialsCostFormatted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = WorkshopOrangeAccent,
                modifier = Modifier.testTag("tracker_materials_total")
            )
        }
    }
}

@Composable
private fun TrackerStatTile(
    title: String,
    count: Int,
    accentColor: Color,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 38.dp)
            .background(
                if (isSelected) accentColor.copy(alpha = 0.22f) else TrackerTileBg,
                TrackerTileShape
            )
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) accentColor else TrackerBorderColor,
                shape = TrackerTileShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = count.toString(),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        Text(
            text = title,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = accentColor,
            textAlign = TextAlign.Center,
            lineHeight = 12.sp
        )
    }
}
