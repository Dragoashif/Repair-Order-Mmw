package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MiscellaneousServices
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.domain.calculator.inferMaterialSizeKind
import com.example.model.FollowUpStatus
import com.example.model.MaterialSizeKind
import com.example.model.PaymentStatus
import com.example.model.TaskProgressStatus
import com.example.model.WorkStatus
import com.example.model.WorkType
import com.example.viewmodel.SyncIndicatorState
import com.example.ui.theme.HeaderSlateBottom
import com.example.ui.theme.HeaderSlateTop
import com.example.ui.theme.LocalStartupLogoBitmap
import com.example.ui.theme.StatusAmberBgDark
import com.example.ui.theme.StatusAmberBgLight
import com.example.ui.theme.StatusAmberTextDark
import com.example.ui.theme.StatusAmberTextLight
import com.example.ui.theme.StatusBlueBgDark
import com.example.ui.theme.StatusBlueBgLight
import com.example.ui.theme.StatusBlueTextDark
import com.example.ui.theme.StatusBlueTextLight
import com.example.ui.theme.StatusGreenBgDark
import com.example.ui.theme.StatusGreenBgLight
import com.example.ui.theme.StatusGreenDark
import com.example.ui.theme.StatusGreenLight
import com.example.ui.theme.StatusOrangeBgDark
import com.example.ui.theme.StatusOrangeBgLight
import com.example.ui.theme.StatusOrangeTextDark
import com.example.ui.theme.StatusOrangeTextLight
import com.example.ui.theme.WorkshopAmber
import com.example.ui.theme.WorkshopBlack
import com.example.ui.theme.WorkshopOrangeAccent
import com.example.ui.theme.WorkshopRed
import com.example.ui.theme.WorkshopYellow
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DarkSectionHeaderBg = Color(0xFF212531)
private val LightSectionHeaderBg = Color(0xFFF4F6FA)
val StaticWorkshopAccentBrush: Brush = SolidColor(WorkshopRed)

private val BadgeRadius9 = RoundedCornerShape(9.dp)
private val BadgeRadius8 = RoundedCornerShape(8.dp)
private val BadgeRadius7 = RoundedCornerShape(7.dp)
private val BadgeRadius6 = RoundedCornerShape(6.dp)
private val BadgeRadius4 = RoundedCornerShape(4.dp)
private val SectionCardRadius = RoundedCornerShape(10.dp)
private val SectionCardHeaderRadius = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
private val AccentPillRadius = RoundedCornerShape(3.dp)
private val FastFieldRadius = RoundedCornerShape(9.dp)
private val HardwareBadgeRadius = RoundedCornerShape(10.dp)

fun Modifier.animatedWorkshopAccentStripe(): Modifier = this.background(WorkshopRed)

@Composable
fun AnimatedWorkshopAccentBar(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(WorkshopRed)
    )
}

/**
 * Lightweight flat dark header fill (zero shader switching or gradient allocation).
 */
fun Modifier.animatedDarkHeaderGlow(shape: Shape = RectangleShape): Modifier =
    this.background(HeaderSlateBottom, shape)

@Composable
fun PulsingLiveDot(
    color: Color,
    modifier: Modifier = Modifier,
    backdrop: Color = HeaderSlateBottom
) {
    val haloColor = color.copy(alpha = 0.28f).compositeOver(backdrop)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(haloColor, CircleShape)
        )
        Box(
            modifier = Modifier
                .size(5.4.dp)
                .background(color, CircleShape)
        )
    }
}

@Composable
fun StartupLogoImage(
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val cachedBitmap = LocalStartupLogoBitmap.current
    if (cachedBitmap != null) {
        Image(
            bitmap = cachedBitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.img_startup_logo),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WorkshopBrandHeader(
    isDarkMode: Boolean,
    syncStatus: SyncIndicatorState,
    userEmail: String?,
    onToggleTheme: () -> Unit,
    onAccountAction: () -> Unit,
    onTitleLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer()
            .background(HeaderSlateBottom)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .sizeIn(minWidth = 28.dp, maxWidth = 36.dp, minHeight = 28.dp, maxHeight = 36.dp)
                    .height(32.dp)
                    .aspectRatio(1f)
                    .background(Color(0xFF0A0C10), BadgeRadius8)
                    .border(1.dp, Color(0xFF33394A), BadgeRadius8)
                    .padding(2.dp)
            ) {
                StartupLogoImage(
                    contentDescription = "Repair Order Logo",
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            val titleRowModifier = if (onTitleLongClick != null) {
                Modifier
                    .weight(1f)
                    .combinedClickable(
                        onClick = {},
                        onLongClick = onTitleLongClick
                    )
                    .testTag("workshop_brand_title_row")
            } else {
                Modifier
                    .weight(1f)
                    .testTag("workshop_brand_title_row")
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = titleRowModifier
            ) {
                Text(
                    text = "Repair Order",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(6.dp))
                HeaderMark()
            }

            val (syncBg, syncBorder, syncTint) = when (syncStatus) {
                SyncIndicatorState.SYNCED -> Triple(Color(0xFF153820), Color(0xFF66BB6A), Color(0xFF81C784))
                SyncIndicatorState.SYNCING -> Triple(Color(0xFF19304A), Color(0xFF64B5F6), Color(0xFF90CAF9))
                SyncIndicatorState.OFFLINE_QUEUE -> Triple(Color(0xFF3A2812), WorkshopOrangeAccent, WorkshopYellow)
                SyncIndicatorState.LOCAL_ONLY -> Triple(Color(0xFF282D3B), Color(0xFFC2950A), WorkshopYellow)
            }
            val syncIcon = when (syncStatus) {
                SyncIndicatorState.SYNCED -> Icons.Default.CloudDone
                SyncIndicatorState.SYNCING -> Icons.Default.CloudSync
                SyncIndicatorState.OFFLINE_QUEUE -> Icons.Default.CloudQueue
                SyncIndicatorState.LOCAL_ONLY -> Icons.Default.CloudOff
            }
            val syncDescription = when (syncStatus) {
                SyncIndicatorState.SYNCED -> "Cloud synced${if (!userEmail.isNullOrBlank()) " ($userEmail)" else ""}"
                SyncIndicatorState.SYNCING -> "Syncing to cloud"
                SyncIndicatorState.OFFLINE_QUEUE -> "Offline queue waiting to sync"
                SyncIndicatorState.LOCAL_ONLY -> "Offline local storage"
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .background(syncBg, CircleShape)
                    .border(1.dp, syncBorder, CircleShape)
                    .clickable { onAccountAction() }
                    .testTag("sync_account_button")
            ) {
                Icon(
                    imageVector = syncIcon,
                    contentDescription = syncDescription,
                    tint = syncTint,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(2.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clickable(onClick = onToggleTheme)
                    .testTag("theme_toggle_button")
            ) {
                Icon(
                    imageVector = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = if (isDarkMode) "Switch to Light Mode" else "Switch to Dark Mode",
                    tint = WorkshopYellow,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        AnimatedWorkshopAccentBar()
    }
}

@Composable
fun OrdersLoadingSkeleton(modifier: Modifier = Modifier) {
    val baseColor = MaterialTheme.colorScheme.surfaceVariant
    val skeletonTrackerShape = RoundedCornerShape(10.dp)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Dark workshop tracker skeleton matching live dashboard geometry
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(HeaderSlateBottom, skeletonTrackerShape)
                .border(1.dp, Color(0xFF33394A), skeletonTrackerShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(WorkshopRed)
            )
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PulsingLiveDot(color = WorkshopYellow)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "LOADING WORKSHOP TRACKER…",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD0D6E4),
                            letterSpacing = 0.7.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(68.dp)
                            .height(14.dp)
                            .background(Color(0xFF2D3342), BadgeRadius4)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .background(Color(0xFF232836), BadgeRadius8)
                        )
                    }
                }
            }
        }

        // Filter chip placeholders
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(4) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .background(baseColor, BadgeRadius8)
                )
            }
        }

        // Order card skeletons with accent strip
        repeat(3) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer()
                    .background(MaterialTheme.colorScheme.surface, SectionCardRadius)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, SectionCardRadius)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(WorkshopRed)
                )
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(142.dp)
                                .height(16.dp)
                                .background(baseColor, BadgeRadius4)
                        )
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(20.dp)
                                .background(baseColor, BadgeRadius6)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(13.dp)
                            .background(baseColor, BadgeRadius4)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .height(24.dp)
                                .background(baseColor, BadgeRadius7)
                        )
                        Box(
                            modifier = Modifier
                                .width(72.dp)
                                .height(24.dp)
                                .background(baseColor, BadgeRadius7)
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .width(92.dp)
                                .height(14.dp)
                                .background(baseColor, BadgeRadius4)
                        )
                        Box(
                            modifier = Modifier
                                .width(76.dp)
                                .height(14.dp)
                                .background(baseColor, BadgeRadius4)
                        )
                    }
                }
            }
        }
    }
}

fun copyToClipboardWithToast(
    context: Context,
    haptic: HapticFeedback?,
    label: String,
    value: String,
    onNotify: (String) -> Unit
) {
    val clean = value.trim()
    if (clean.isEmpty()) return
    runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, clean))
        haptic?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onNotify("Copied $label: $clean")
    }
}

@Composable
fun StreamlinedSearchBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .heightIn(min = 38.dp)
            .background(MaterialTheme.colorScheme.surface, FastFieldRadius)
            .border(1.dp, MaterialTheme.colorScheme.outline, FastFieldRadius)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = placeholder,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier.weight(1f)
        ) {
            if (searchQuery.isEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            )
        }
        if (searchQuery.isNotEmpty()) {
            IconButton(
                onClick = { onSearchChange("") },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = "Clear search",
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun WorkshopFastOutlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    prefixText: String? = null,
    isRequired: Boolean = false,
    isError: Boolean = false,
    supportingText: String? = null,
    showClearButton: Boolean = false,
    focusRequester: FocusRequester? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    testTag: String? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val borderColor = when {
        isError -> colors.error
        isFocused -> colors.primary
        else -> colors.outline
    }
    val labelColor = when {
        isError -> colors.error
        isFocused -> colors.primary
        else -> colors.onSurfaceVariant
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = if (isRequired) "$label *" else label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = labelColor,
            modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
        )
        Row(
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (singleLine) 42.dp else 62.dp)
                .background(colors.surface, FastFieldRadius)
                .border(if (isFocused) 1.5.dp else 1.dp, borderColor, FastFieldRadius)
                .padding(
                    start = if (prefixText != null) 8.dp else 10.dp,
                    end = if (prefixText != null) 7.dp else 10.dp,
                    top = if (singleLine) 6.dp else 8.dp,
                    bottom = if (singleLine) 6.dp else 8.dp
                )
        ) {
            if (prefixText != null) {
                Text(
                    text = prefixText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    modifier = Modifier.padding(end = 2.dp)
                )
            }
            Box(
                contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
                modifier = Modifier.weight(1f)
            ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    val placeholderColor = remember(colors.onSurfaceVariant, colors.surface) {
                        colors.onSurfaceVariant.copy(alpha = 0.72f).compositeOver(colors.surface)
                    }
                    Text(
                        text = placeholder,
                        fontSize = 13.5.sp,
                        color = placeholderColor
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    maxLines = maxLines,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 14.sp,
                        color = colors.onSurface
                    ),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = keyboardType,
                        capitalization = capitalization
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                        .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
                        .let { if (testTag != null) it.testTag(testTag) else it }
                )
            }
            if (trailingIcon != null) {
                trailingIcon()
            } else if (showClearButton && value.isNotEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clickable { onValueChange("") }
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Clear $label",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        if (!supportingText.isNullOrBlank()) {
            Text(
                text = supportingText,
                fontSize = 11.sp,
                color = if (isError) colors.error else colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp, top = 2.dp)
            )
        }
    }
}

@Composable
fun WorkshopTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    prefixText: String? = null,
    isRequired: Boolean = false,
    isError: Boolean = false,
    supportingText: String? = null,
    showClearButton: Boolean = false,
    testTag: String? = null
) {
    WorkshopFastOutlinedField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        placeholder = placeholder,
        keyboardType = keyboardType,
        capitalization = capitalization,
        singleLine = singleLine,
        maxLines = maxLines,
        prefixText = prefixText,
        isRequired = isRequired,
        isError = isError,
        supportingText = supportingText,
        showClearButton = showClearButton,
        testTag = testTag
    )
}

@Composable
fun WorkshopDropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    emptyOptionLabel: String = "Select option",
    optionDescription: ((String) -> String?)? = null,
    testTag: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val displayText = if (selectedValue.isBlank()) emptyOptionLabel else selectedValue
    val colors = MaterialTheme.colorScheme

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (expanded) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .background(colors.surface, FastFieldRadius)
                    .border(if (expanded) 1.5.dp else 1.dp, if (expanded) colors.primary else colors.outline, FastFieldRadius)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .let { if (testTag != null) it.testTag(testTag) else it }
            ) {
                Text(
                    text = displayText,
                    fontSize = 13.5.sp,
                    color = if (selectedValue.isBlank()) colors.onSurfaceVariant else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = "Select $label",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (expanded) {
                DropdownMenu(
                    expanded = true,
                    onDismissRequest = { expanded = false }
                ) {
                    options.forEach { option ->
                        val itemLabel = if (option.isBlank()) emptyOptionLabel else option
                        val sub = optionDescription?.invoke(option)
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = itemLabel,
                                        fontSize = 14.sp,
                                        fontWeight = if (option == selectedValue) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                    if (!sub.isNullOrBlank()) {
                                        Text(
                                            text = sub,
                                            fontSize = 11.sp,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onSelected(option)
                                expanded = false
                            },
                            modifier = Modifier.heightIn(min = 42.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateFieldWithPicker(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    var showPicker by remember { mutableStateOf(false) }

    WorkshopFastOutlinedField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        placeholder = "DD/MM/YYYY",
        trailingIcon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clickable { showPicker = true }
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = "Pick $label",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        },
        modifier = modifier,
        testTag = testTag
    )

    if (showPicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
                            onValueChange(sdf.format(Date(millis)))
                        }
                        showPicker = false
                    }
                ) {
                    Text("OK", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancel", fontSize = 15.sp)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun WorkStatusBadge(
    status: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f
) {
    val (bg, fg) = when (WorkStatus.fromLabel(status)) {
        WorkStatus.ESTIMATE_GIVEN -> if (isDark) Color(0xFF2B303C) to Color(0xFFE4E7EF) else Color(0xFFEAEEF5) to Color(0xFF232732)
        WorkStatus.APPROVED -> if (isDark) StatusBlueBgDark to StatusBlueTextDark else StatusBlueBgLight to StatusBlueTextLight
        WorkStatus.IN_PROGRESS -> if (isDark) StatusOrangeBgDark to StatusOrangeTextDark else StatusOrangeBgLight to StatusOrangeTextLight
        WorkStatus.READY -> if (isDark) StatusGreenBgDark to StatusGreenDark else StatusGreenBgLight to StatusGreenLight
        WorkStatus.DELIVERED -> if (isDark) Color(0xFF13151B) to WorkshopYellow else WorkshopBlack to WorkshopYellow
    }

    val opaqueBorder = fg.copy(alpha = 0.35f).compositeOver(bg)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .let { base ->
                if (onClick != null) {
                    base
                        .background(bg, BadgeRadius9)
                        .border(1.dp, opaqueBorder, BadgeRadius9)
                        .clickable { onClick() }
                } else {
                    base.background(bg, BadgeRadius9)
                }
            }
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(
            text = status.ifBlank { WorkStatus.ESTIMATE_GIVEN.label },
            color = fg,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        if (onClick != null) {
            Spacer(modifier = Modifier.width(3.dp))
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Change status",
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun PaymentStatusBadge(
    status: PaymentStatus,
    modifier: Modifier = Modifier,
    isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f
) {
    val (bg, fg) = when (status) {
        PaymentStatus.UNPAID -> if (isDark) Color(0xFF4E1616) to Color(0xFFFF8A80) else Color(0xFFFFEBEE) to Color(0xFFB71C1C)
        PaymentStatus.PART_PAID -> if (isDark) StatusAmberBgDark to StatusAmberTextDark else StatusAmberBgLight to StatusAmberTextLight
        PaymentStatus.PAID -> if (isDark) StatusGreenBgDark to StatusGreenDark else StatusGreenBgLight to StatusGreenLight
    }

    Box(
        modifier = modifier
            .background(bg, BadgeRadius8)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = status.label,
            color = fg,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun FollowUpPillBadge(
    followUpStatus: String,
    followUpDate: String,
    modifier: Modifier = Modifier,
    isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f
) {
    val status = FollowUpStatus.fromLabel(followUpStatus)
    val label = buildString {
        append(if (status != FollowUpStatus.NONE) status.label else "Follow-Up")
        if (followUpDate.isNotBlank()) append(" • $followUpDate")
    }
    val (bg, fg) = when (status) {
        FollowUpStatus.COMPLETED -> if (isDark) StatusGreenBgDark to StatusGreenDark else StatusGreenBgLight to StatusGreenLight
        FollowUpStatus.PAYMENT_DUE -> if (isDark) Color(0xFF4E1616) to Color(0xFFFF8A80) else Color(0xFFFFEBEE) to Color(0xFFB71C1C)
        FollowUpStatus.READY_FOR_PICKUP -> if (isDark) StatusBlueBgDark to StatusBlueTextDark else StatusBlueBgLight to StatusBlueTextLight
        else -> if (isDark) StatusAmberBgDark to StatusAmberTextDark else StatusAmberBgLight to StatusAmberTextLight
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .background(bg, BadgeRadius8)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = Icons.Default.NotificationsActive,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TaskProgressPillSwitcher(
    currentStatus: String,
    onStatusChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f
) {
    val current = TaskProgressStatus.fromLabel(currentStatus)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val compactMode = maxWidth < 400.dp
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compactMode) 4.dp else 5.dp)
        ) {
            TaskProgressStatus.entries.forEach { item ->
                val selected = item == current
                val (selBg, selFg, icon) = when (item) {
                    TaskProgressStatus.PENDING -> Triple(
                        if (isDark) StatusAmberBgDark else StatusAmberBgLight,
                        if (isDark) StatusAmberTextDark else StatusAmberTextLight,
                        Icons.Default.HourglassTop
                    )
                    TaskProgressStatus.IN_PROGRESS -> Triple(
                        if (isDark) StatusOrangeBgDark else StatusOrangeBgLight,
                        if (isDark) StatusOrangeTextDark else StatusOrangeTextLight,
                        Icons.Default.Build
                    )
                    TaskProgressStatus.COMPLETED -> Triple(
                        if (isDark) StatusGreenBgDark else StatusGreenBgLight,
                        if (isDark) StatusGreenDark else StatusGreenLight,
                        Icons.Default.CheckCircle
                    )
                }

                val bgColor = if (selected) selBg else surfaceColor
                val fgColor = if (selected) selFg else onSurfaceVariant
                val borderColor = if (selected) fgColor.copy(alpha = 0.65f).compositeOver(bgColor) else outlineVariant
                val showLabel = selected || !compactMode

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .background(bgColor, BadgeRadius9)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = borderColor,
                            shape = BadgeRadius9
                        )
                        .clickable { onStatusChange(item.label) }
                        .padding(horizontal = 4.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = if (showLabel) null else item.label,
                        tint = fgColor,
                        modifier = Modifier.size(13.dp)
                    )
                    if (showLabel) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = item.label,
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = fgColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 13.sp
                        )
                    }
                }
            }
        }
    }
}

fun workTypeIconAndColor(workType: WorkType): Pair<ImageVector, Color> {
    return when (workType) {
        WorkType.DENTING -> Icons.Default.Handyman to WorkshopRed
        WorkType.PAINTING -> Icons.Default.FormatPaint to Color(0xFFE65100)
        WorkType.MECHANICAL -> Icons.Default.Build to Color(0xFF1565C0)
        WorkType.WIRING -> Icons.Default.ElectricalServices to WorkshopAmber
        WorkType.INTERIOR -> Icons.Default.EventSeat to Color(0xFF6A1B9A)
        WorkType.EXTERIOR -> Icons.Default.DirectionsCar to Color(0xFF2E7D32)
        WorkType.OTHER, WorkType.NONE -> Icons.Default.MiscellaneousServices to Color(0xFF546E7A)
    }
}

@Composable
fun SectionCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f,
    headerAction: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val headerBg = if (isDark) DarkSectionHeaderBg else LightSectionHeaderBg

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer()
            .background(MaterialTheme.colorScheme.surface, SectionCardRadius)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, SectionCardRadius)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBg, SectionCardHeaderRadius)
                .padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .height(18.dp)
                        .background(
                            WorkshopRed,
                            AccentPillRadius
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (headerAction != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(modifier = Modifier.wrapContentWidth()) {
                    headerAction()
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            content()
        }
    }
}

fun launchDialCustomer(context: Context, phone: String, onError: (String) -> Unit = {}) {
    val clean = phone.filter { it.isDigit() || it == '+' }
    if (clean.isBlank()) {
        onError("Please enter a valid customer phone number first.")
        return
    }
    runCatching {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        onError("Unable to open phone dialer.")
    }
}

fun launchWhatsAppCustomer(
    context: Context,
    phone: String,
    message: String,
    onError: (String) -> Unit = {}
) {
    val digits = phone.filter { it.isDigit() }
    if (digits.length < 10) {
        onError("Enter a valid 10-digit customer phone number for WhatsApp.")
        return
    }
    val internationalDigits = when {
        digits.length == 10 -> "91$digits"
        digits.startsWith("0") && digits.length == 11 -> "91${digits.drop(1)}"
        else -> digits
    }
    val encoded = URLEncoder.encode(message, "UTF-8")
    runCatching {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://wa.me/$internationalDigits?text=$encoded")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        onError("WhatsApp or browser is unavailable to send the message.")
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueOffline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Single crisp login entrance animation (<= 200ms)
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        entrance.animateTo(1f, animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing))
    }

    val authCardShape = remember { RoundedCornerShape(18.dp) }
    val authBannerShape = remember { RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val t = entrance.value
                    alpha = t
                    translationY = (1f - t) * 14f
                }
                .background(MaterialTheme.colorScheme.surface, authCardShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, authCardShape),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HeaderSlateBottom, authBannerShape)
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    WorkshopBannerArt(modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Your workshop, organised.",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WorkshopYellow
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(WorkshopRed)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Repair Order",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Workshop Job Cards & Service Tracker",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WorkshopRed,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "Sign in with Google (Cloud Sync)",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onContinueOffline,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("continue_offline_button")
                    ) {
                        Text(
                            text = "Continue Offline (This Device)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Sign in with Google to sync repair orders in real time across phones and tablets, or work locally with JSON & CSV backup.",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (errorMessage != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage!!,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
        }
    }
}

@Composable
fun MaterialHardwareVectorBadge(
    name: String,
    category: String,
    isLowStock: Boolean = false,
    modifier: Modifier = Modifier,
    precomputedSizeKind: MaterialSizeKind? = null,
    precomputedBgColor: Color? = null,
    precomputedBorderColor: Color? = null
) {
    val sizeKind = precomputedSizeKind ?: remember(name, category) { inferMaterialSizeKind(name, category) }
    val (drawableRes, tintAccent, kindDesc) = when (sizeKind) {
        MaterialSizeKind.SCREW_INCHES -> Triple(R.drawable.ic_vector_screw, WorkshopAmber, "Screw")
        MaterialSizeKind.NUT_BOLT_WASHER_NO -> Triple(R.drawable.ic_vector_nut_bolt, WorkshopOrangeAccent, "Nut Bolt & Washer")
        MaterialSizeKind.LOCK_NO_SIZE -> Triple(R.drawable.ic_vector_lock_clip, Color(0xFF42A5F5), "Push Lock & Padlock")
        MaterialSizeKind.CUSTOM -> Triple(R.drawable.ic_vector_consumable, MaterialTheme.colorScheme.primary, "Workshop Material")
    }
    val surfaceBg = MaterialTheme.colorScheme.surface
    val borderAccent = precomputedBorderColor ?: remember(isLowStock, tintAccent, surfaceBg) {
        if (isLowStock) WorkshopRed else tintAccent.copy(alpha = 0.45f).compositeOver(surfaceBg)
    }
    val bgColor = precomputedBgColor ?: remember(isLowStock, tintAccent, surfaceBg) {
        if (isLowStock) WorkshopRed.copy(alpha = 0.14f).compositeOver(surfaceBg)
        else tintAccent.copy(alpha = 0.12f).compositeOver(surfaceBg)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(38.dp)
            .background(bgColor, HardwareBadgeRadius)
            .border(1.dp, borderAccent, HardwareBadgeRadius)
            .padding(6.dp)
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = kindDesc,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun WorkshopEmptyStateView(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    drawableRes: Int? = null,
    art: (@Composable () -> Unit)? = null,
    action: @Composable (() -> Unit)? = null
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        val emptyCardShape = remember { RoundedCornerShape(18.dp) }
        val artContainerShape = remember { RoundedCornerShape(16.dp) }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .widthIn(max = 420.dp)
                .background(MaterialTheme.colorScheme.surface, emptyCardShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, emptyCardShape)
                .padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .background(
                        if (isDark) Color(0xFF202532) else Color(0xFFF6F7FB),
                        artContainerShape
                    )
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, artContainerShape)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                when {
                    art != null -> art()
                    drawableRes != null -> Image(
                        painter = painterResource(id = drawableRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .width(196.dp)
                            .height(98.dp)
                    )
                    else -> EmptyBoxArt()
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (action != null) {
                Spacer(modifier = Modifier.height(2.dp))
                action()
            }
        }
    }
}

/**
 * Lightweight single-pass wrapping Row using raw [androidx.compose.ui.layout.Layout] (measures each
 * child strictly once, avoiding FlowRow's multi-pass intrinsic overhead while guaranteeing zero
 * text clipping or ellipsis).
 */
@Composable
inline fun FastWrapRow(
    modifier: Modifier = Modifier,
    horizontalGap: androidx.compose.ui.unit.Dp = 5.dp,
    verticalGap: androidx.compose.ui.unit.Dp = 4.dp,
    spaceBetweenSingleRow: Boolean = false,
    content: @Composable () -> Unit
) {
    androidx.compose.ui.layout.Layout(
        content = content,
        modifier = modifier.fillMaxWidth()
    ) { measurables, constraints ->
        val hGapPx = horizontalGap.roundToPx()
        val vGapPx = verticalGap.roundToPx()
        val maxWidth = constraints.maxWidth
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)

        val placeables = ArrayList<androidx.compose.ui.layout.Placeable>(measurables.size)
        for (i in measurables.indices) {
            placeables.add(measurables[i].measure(childConstraints))
        }

        if (placeables.isEmpty()) {
            return@Layout layout(maxWidth, 0) {}
        }

        val xPositions = IntArray(placeables.size)
        val yPositions = IntArray(placeables.size)
        var curX = 0
        var curY = 0
        var rowHeight = 0
        var rowCount = 1
        var rowWidthSum = 0

        for (i in placeables.indices) {
            val p = placeables[i]
            val needed = if (curX == 0) p.width else curX + hGapPx + p.width
            if (curX > 0 && needed > maxWidth) {
                curY += rowHeight + vGapPx
                curX = 0
                rowHeight = 0
                rowCount++
            }
            xPositions[i] = curX
            yPositions[i] = curY
            rowWidthSum += p.width
            curX += p.width + hGapPx
            if (p.height > rowHeight) rowHeight = p.height
        }

        if (spaceBetweenSingleRow && rowCount == 1 && placeables.size > 1 && maxWidth > rowWidthSum) {
            val extraGap = (maxWidth - rowWidthSum) / (placeables.size - 1)
            var x = 0
            for (i in placeables.indices) {
                xPositions[i] = x
                x += placeables[i].width + extraGap
            }
        }

        val totalHeight = (curY + rowHeight).coerceAtLeast(constraints.minHeight)
        layout(maxWidth, totalHeight) {
            for (i in placeables.indices) {
                val p = placeables[i]
                p.placeRelative(xPositions[i], yPositions[i])
            }
        }
    }
}

/**
 * Multi-column equal-height row layout for chunked card rows inside [LazyColumn].
 * Uses [androidx.compose.ui.layout.SubcomposeLayout] instead of IntrinsicSize so children
 * containing custom layouts (such as [FastWrapRow]) never trigger intrinsic measurement errors.
 */
@Composable
fun <T> EqualHeightRow(
    items: List<T>,
    columns: Int,
    modifier: Modifier = Modifier,
    horizontalSpacing: androidx.compose.ui.unit.Dp = 8.dp,
    itemContent: @Composable (T) -> Unit
) {
    val safeCols = columns.coerceAtLeast(1)
    if (safeCols == 1 && items.size <= 1) {
        Box(modifier = modifier.fillMaxWidth()) {
            items.firstOrNull()?.let { item ->
                itemContent(item)
            }
        }
        return
    }
    androidx.compose.ui.layout.SubcomposeLayout(
        modifier = modifier.fillMaxWidth()
    ) { constraints ->
        val maxWidth = constraints.maxWidth
        val gapPx = horizontalSpacing.roundToPx()
        val totalGap = gapPx * (safeCols - 1)
        val colWidth = ((maxWidth - totalGap).coerceAtLeast(0)) / safeCols

        val looseConstraints = constraints.copy(
            minWidth = colWidth,
            maxWidth = colWidth,
            minHeight = 0,
            maxHeight = androidx.compose.ui.unit.Constraints.Infinity
        )

        if (items.size <= 1) {
            val single = items.firstOrNull()?.let { item ->
                subcompose("single_0") { itemContent(item) }.firstOrNull()?.measure(looseConstraints)
            }
            val height = single?.height ?: 0
            return@SubcomposeLayout layout(maxWidth, height) {
                single?.placeRelative(0, 0)
            }
        }

        var maxH = 0
        for (i in items.indices) {
            val item = items[i]
            val measured = subcompose("measure_$i") {
                itemContent(item)
            }.firstOrNull()?.measure(looseConstraints)
            if (measured != null && measured.height > maxH) {
                maxH = measured.height
            }
        }

        val fixedConstraints = androidx.compose.ui.unit.Constraints.fixed(colWidth, maxH)
        val placeables = ArrayList<androidx.compose.ui.layout.Placeable>(items.size)
        for (i in items.indices) {
            val item = items[i]
            val p = subcompose("place_$i") {
                itemContent(item)
            }.firstOrNull()?.measure(fixedConstraints)
            if (p != null) {
                placeables.add(p)
            }
        }

        layout(maxWidth, maxH) {
            var x = 0
            for (i in placeables.indices) {
                placeables[i].placeRelative(x, 0)
                x += colWidth + gapPx
            }
        }
    }
}



