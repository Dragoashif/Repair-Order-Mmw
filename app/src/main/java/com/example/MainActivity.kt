package com.example

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutUser
import com.example.data.local.LocalOrderDatabase
import com.example.data.local.LocalOrderRepository
import com.example.data.local.StaffDatabase
import com.example.data.local.StaffRepository
import com.example.data.local.ThemePreference
import com.example.data.local.WorkshopPreferences
import com.example.data.remote.FirestoreOrderRepository
import com.example.model.PaymentLine
import com.example.model.RepairOrder
import com.example.ui.components.AuthScreen
import com.example.ui.components.StartupLogoImage
import com.example.ui.components.StaticWorkshopAccentBrush
import com.example.ui.components.WorkshopBrandHeader
import com.example.ui.screens.MaterialsScreen
import com.example.ui.screens.OrderFormScreen
import com.example.ui.screens.OrderPrintPreviewScreen
import com.example.ui.screens.OrdersListScreen
import com.example.ui.screens.StaffScreen
import com.example.ui.screens.VendorsScreen
import com.example.ui.theme.HeaderSlateBottom
import com.example.ui.theme.RepairOrdersTheme
import com.example.ui.theme.WorkshopBlack
import com.example.ui.theme.WorkshopRed
import com.example.ui.theme.WorkshopYellow
import com.example.viewmodel.OrdersUiState
import com.example.viewmodel.OrdersViewModel
import com.example.viewmodel.StaffViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
        configurePeakDisplayRefreshRate()
        setContent {
            RepairOrdersAppRoot()
        }
    }

    private fun configurePeakDisplayRefreshRate() {
        val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        } ?: return

        val currentMode = currentDisplay.mode
        val bestMode = currentDisplay.supportedModes
            .filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
            ?: currentDisplay.supportedModes.maxByOrNull { it.refreshRate }

        if (bestMode != null && bestMode.modeId != currentMode.modeId) {
            window.attributes = window.attributes.apply {
                preferredDisplayModeId = bestMode.modeId
            }
        }
    }
}

@Composable
fun RepairOrdersAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { WorkshopPreferences(context.applicationContext) }
    val themePref by prefs.themePreference.collectAsStateWithLifecycle(initialValue = ThemePreference.SYSTEM)
    val offlineModeSelected by prefs.offlineModeSelected.collectAsStateWithLifecycle(initialValue = false)

    val systemDark = isSystemInDarkTheme()
    val isDark = when (themePref) {
        ThemePreference.SYSTEM -> systemDark
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val authUserFlow by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    val activeUser = authUserFlow ?: currentUser

    var startupPrefsResolved by remember { mutableStateOf(false) }
    var showStartupSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val minSplashJob = launch { delay(200) }
        val offline = withTimeoutOrNull(500L) {
            prefs.offlineModeSelected.first()
        } ?: false
        startupPrefsResolved = true
        if (!offline && Firebase.auth.currentUser == null) {
            val cm = CredentialManager.create(context)
            attemptAutoSignIn(
                context = context,
                credentialManager = cm,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
        minSplashJob.join()
        showStartupSplash = false
        (context as? android.app.Activity)?.window?.setBackgroundDrawable(null)
    }

    val onToggleTheme: () -> Unit = {
        scope.launch {
            val next = if (isDark) ThemePreference.LIGHT else ThemePreference.DARK
            prefs.setThemePreference(next)
        }
    }

    RepairOrdersTheme(darkTheme = isDark) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (startupPrefsResolved) {
                val rootKey = when {
                    activeUser != null -> "cloud:${activeUser.uid}"
                    offlineModeSelected -> "local"
                    else -> "auth"
                }

                AnimatedContent(
                    targetState = rootKey,
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(160))
                    },
                    label = "rootAuthTransition"
                ) { targetRoot ->
                    when {
                        targetRoot.startsWith("cloud:") && activeUser != null -> {
                            val uid = activeUser.uid
                            key(uid) {
                                val vm: OrdersViewModel = viewModel(
                                    key = uid,
                                    factory = viewModelFactory {
                                        initializer {
                                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                                "APPLICATION_KEY missing from CreationExtras"
                                            }
                                            val db = LocalOrderDatabase.getInstance(app)
                                            val localRepo = LocalOrderRepository(
                                                db.repairOrderDao(),
                                                db.materialDao(),
                                                db.deletedOrderDao(),
                                                db.deletedMaterialDao()
                                            )
                                            val databaseId = app.getString(R.string.firestore_database_id)
                                            val firestoreDb = FirebaseFirestore.getInstance(databaseId)
                                            OrdersViewModel(
                                                localRepo = localRepo,
                                                firestoreRepo = FirestoreOrderRepository(firestoreDb),
                                                currentUserId = uid,
                                                prefs = prefs
                                            )
                                        }
                                    }
                                )
                                RepairOrdersAppShell(
                                    viewModel = vm,
                                    prefs = prefs,
                                    isDarkMode = isDark,
                                    isCloudSignedIn = true,
                                    userEmail = activeUser.email,
                                    onToggleTheme = onToggleTheme,
                                    onSignOut = {
                                        val cm = CredentialManager.create(context)
                                        signOutUser(cm, scope) {
                                            scope.launch { prefs.setOfflineModeSelected(false) }
                                            currentUser = null
                                        }
                                    },
                                    onSignedIn = { currentUser = Firebase.auth.currentUser }
                                )
                            }
                        }

                        targetRoot == "local" -> {
                            key("local") {
                                val vm: OrdersViewModel = viewModel(
                                    key = "local",
                                    factory = viewModelFactory {
                                        initializer {
                                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                                "APPLICATION_KEY missing from CreationExtras"
                                            }
                                            val db = LocalOrderDatabase.getInstance(app)
                                            val localRepo = LocalOrderRepository(
                                                db.repairOrderDao(),
                                                db.materialDao(),
                                                db.deletedOrderDao(),
                                                db.deletedMaterialDao()
                                            )
                                            OrdersViewModel(
                                                localRepo = localRepo,
                                                firestoreRepo = null,
                                                currentUserId = null,
                                                prefs = prefs
                                            )
                                        }
                                    }
                                )
                                RepairOrdersAppShell(
                                    viewModel = vm,
                                    prefs = prefs,
                                    isDarkMode = isDark,
                                    isCloudSignedIn = false,
                                    userEmail = null,
                                    onToggleTheme = onToggleTheme,
                                    onSignOut = {},
                                    onSignedIn = {
                                        scope.launch { prefs.setOfflineModeSelected(false) }
                                        currentUser = Firebase.auth.currentUser
                                    }
                                )
                            }
                        }

                        else -> {
                            if (!showStartupSplash) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.background)
                                        .statusBarsPadding()
                                ) {
                                    AuthScreen(
                                        onAuthSuccess = {
                                            scope.launch { prefs.setOfflineModeSelected(false) }
                                            currentUser = Firebase.auth.currentUser
                                        },
                                        onContinueOffline = {
                                            scope.launch { prefs.setOfflineModeSelected(true) }
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    IconButton(
                                        onClick = onToggleTheme,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 8.dp, end = 12.dp)
                                            .size(44.dp)
                                            .testTag("theme_toggle_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                            contentDescription = if (isDark) "Switch to Light Mode" else "Switch to Dark Mode",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Single clean startup animation overlay
            AnimatedVisibility(
                visible = showStartupSplash,
                exit = fadeOut(tween(200))
            ) {
                val reveal = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    reveal.animateTo(1f, animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF010101))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.graphicsLayer {
                            val t = reveal.value
                            val s = 0.94f + 0.06f * t
                            scaleX = s
                            scaleY = s
                            alpha = t
                        }
                    ) {
                        StartupLogoImage(
                            contentDescription = "Repair Order Startup Logo",
                            modifier = Modifier
                                .fillMaxWidth(0.42f)
                                .widthIn(min = 120.dp, max = 200.dp)
                                .aspectRatio(1f)
                        )
                        Box(
                            modifier = Modifier
                                .width(116.dp)
                                .height(3.dp)
                                .background(WorkshopRed, RoundedCornerShape(2.dp))
                        )
                        Text(
                            text = "Repair Order",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 0.6.sp
                        )
                    }
                }
            }
        }
    }
}

private enum class MainTab(
    val label: String,
    val icon: ImageVector,
    val testTag: String
) {
    ORDERS("Orders", Icons.Default.Build, "tab_orders"),
    MATERIALS("Materials", Icons.Default.Inventory2, "tab_materials"),
    VENDORS("Vendors", Icons.Default.Storefront, "tab_vendors"),
    STAFF("Staff", Icons.Default.Group, "tab_staff")
}

private data class PrintPreviewTarget(
    val orderId: String?,
    val paymentId: String? = null,
    val orderSnapshot: RepairOrder? = null
)

@Composable
private fun RepairOrdersAppShell(
    viewModel: OrdersViewModel,
    prefs: WorkshopPreferences,
    isDarkMode: Boolean,
    isCloudSignedIn: Boolean,
    userEmail: String?,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit,
    onSignedIn: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel, isDarkMode) {
        viewModel.setDarkTheme(isDarkMode)
    }

    val lowStockCount by remember(viewModel) {
        viewModel.lowStockMaterials.map { it.size }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = 0)
    val feedbackEvent by viewModel.feedbackEvent.collectAsStateWithLifecycle()
    val ordersTipDismissed by prefs.ordersTipDismissed.collectAsStateWithLifecycle(initialValue = true)
    val onDismissTipBanner = remember(prefs, scope) {
        {
            scope.launch { prefs.setOrdersTipDismissed(true) }
            Unit
        }
    }

    val activeOrderKey by remember(viewModel) {
        viewModel.activeOrderDraft.map { it?.id }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null)
    val hasActiveOrder = activeOrderKey != null

    var showAccountDialog by remember { mutableStateOf(false) }
    var showPerfTestScreen by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(MainTab.ORDERS) }
    var printPreviewTarget by remember { mutableStateOf<PrintPreviewTarget?>(null) }

    BackHandler(enabled = showPerfTestScreen) {
        showPerfTestScreen = false
    }
    BackHandler(enabled = !showPerfTestScreen && printPreviewTarget != null) {
        printPreviewTarget = null
    }
    BackHandler(enabled = !showPerfTestScreen && printPreviewTarget == null && !hasActiveOrder && selectedTab != MainTab.ORDERS) {
        selectedTab = MainTab.ORDERS
    }

    // Auto-dismiss snackbar with optional Undo action or dual save actions
    LaunchedEffect(feedbackEvent?.id) {
        val event = feedbackEvent ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        val dismissDelayMs = if (event.savedNewOrderId != null) 4500L else 4000L
        val actionResult = withTimeoutOrNull(dismissDelayMs) {
            snackbarHostState.showSnackbar(
                message = event.text,
                actionLabel = if (event.undoPayload != null) "Undo" else null,
                duration = SnackbarDuration.Indefinite
            )
        }
        if (actionResult == null) {
            snackbarHostState.currentSnackbarData?.dismiss()
        } else if (actionResult == SnackbarResult.ActionPerformed && event.undoPayload != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.performUndo(event.undoPayload)
        }
        viewModel.clearFeedbackEvent()
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.exportBackupJson()
                val writeResult = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Unable to open destination file")
                    }
                }
                writeResult.onSuccess {
                    viewModel.showFeedback("JSON backup exported successfully")
                }.onFailure { err ->
                    viewModel.showFeedback("Export failed: ${err.localizedMessage ?: "Error"}")
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = viewModel.exportOrdersCsv()
                val writeResult = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("Unable to open destination file")
                    }
                }
                writeResult.onSuccess {
                    viewModel.showFeedback("CSV spreadsheet exported successfully")
                }.onFailure { err ->
                    viewModel.showFeedback("CSV export failed: ${err.localizedMessage ?: "Error"}")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val readResult = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        } ?: error("Unable to read selected file")
                    }
                }
                readResult.onSuccess { json ->
                    viewModel.importBackupJson(json)
                }.onFailure { err ->
                    viewModel.showFeedback("Import failed: ${err.localizedMessage ?: "Error"}")
                }
            }
        }
    }

    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val containerWidthDp = configuration.screenWidthDp.dp
    val containerHeightDp = configuration.screenHeightDp.dp
    val useNavigationRail = containerWidthDp >= 600.dp
    val isTabletSplit = containerWidthDp >= 880.dp

    val imeInsets = WindowInsets.ime
    val isImeVisibleState = remember(density, imeInsets) {
        derivedStateOf { imeInsets.getBottom(density) > 0 }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                val hideTopBrandForIme = isImeVisibleState.value && hasActiveOrder && containerHeightDp < 960.dp
                if (hideTopBrandForIme) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(HeaderSlateBottom)
                            .statusBarsPadding()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(WorkshopRed)
                        )
                    }
                } else {
                    RepairOrderTopBarHost(
                        viewModel = viewModel,
                        isDarkMode = isDarkMode,
                        userEmail = userEmail,
                        onToggleTheme = onToggleTheme,
                        onAccountAction = { showAccountDialog = true },
                        onTitleLongClick = { showPerfTestScreen = true }
                    )
                }
            },
            bottomBar = {
                if (!useNavigationRail && !hasActiveOrder && printPreviewTarget == null && !showPerfTestScreen) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                        MainTab.entries.forEach { tab ->
                            val isSelected = selectedTab == tab
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    if (tab == MainTab.MATERIALS && lowStockCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = WorkshopRed, contentColor = Color.White) {
                                                    Text(lowStockCount.toString(), fontSize = 10.sp)
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = WorkshopBlack,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = WorkshopYellow,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                        }
                    }
                }
            },
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    val savedId = feedbackEvent?.savedNewOrderId
                    if (savedId != null) {
                        Snackbar(
                            modifier = Modifier.padding(8.dp),
                            action = {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(
                                        onClick = {
                                            data.dismiss()
                                            viewModel.clearFeedbackEvent()
                                            printPreviewTarget = PrintPreviewTarget(orderId = savedId)
                                        }
                                    ) {
                                        Text("Print Receipt", color = WorkshopYellow, fontWeight = FontWeight.Bold)
                                    }
                                    TextButton(
                                        onClick = {
                                            data.dismiss()
                                            viewModel.clearFeedbackEvent()
                                            viewModel.openExistingOrderById(
                                                savedId,
                                                com.example.viewmodel.OrderDetailTab.WORK
                                            )
                                        }
                                    ) {
                                        Text("Add Work", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        ) {
                            Text(data.visuals.message)
                        }
                    } else {
                        Snackbar(snackbarData = data)
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            val notifySnackbar: (String) -> Unit = remember(viewModel) {
                { msg -> viewModel.showFeedback(msg) }
            }
            val onOpenOrderCallback: (String, com.example.viewmodel.OrderDetailTab) -> Unit =
                viewModel::openExistingOrderById
            val onOpenReceiptScreenCallback = remember {
                { orderId: String ->
                    printPreviewTarget = PrintPreviewTarget(orderId = orderId)
                }
            }
            val onOpenFirstReceiptCallback = remember(viewModel) {
                {
                    val firstId = (viewModel.ordersState.value as? OrdersUiState.Success)?.orders?.firstOrNull()?.id
                    printPreviewTarget = PrintPreviewTarget(orderId = firstId)
                }
            }
            val onSaveVendorCallback = remember(viewModel) {
                { profile: com.example.model.VendorProfile ->
                    viewModel.saveVendorProfile(profile)
                }
            }
            val onOpenOrderByIdCallback = remember(viewModel, notifySnackbar) {
                { orderId: String ->
                    if (viewModel.openOrderById(orderId)) {
                        selectedTab = MainTab.ORDERS
                    } else {
                        notifySnackbar("Order not found")
                    }
                }
            }
            val onPrintOrderReceiptCallback = remember {
                { orderToReceipt: RepairOrder, pay: PaymentLine? ->
                    printPreviewTarget = PrintPreviewTarget(
                        orderId = orderToReceipt.id,
                        paymentId = pay?.id,
                        orderSnapshot = orderToReceipt
                    )
                }
            }
            val onExportBackupCallback = remember(exportJsonLauncher) {
                {
                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                    exportJsonLauncher.launch("repair_order_backup_$stamp.json")
                }
            }
            val onExportCsvCallback = remember(exportCsvLauncher) {
                {
                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                    exportCsvLauncher.launch("repair_orders_$stamp.csv")
                }
            }
            val onImportBackupCallback = remember(importLauncher) {
                {
                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (useNavigationRail && !showPerfTestScreen && (isTabletSplit || (!hasActiveOrder && printPreviewTarget == null))) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        MainTab.entries.forEach { tab ->
                            val isSelected = selectedTab == tab && printPreviewTarget == null
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = {
                                    printPreviewTarget = null
                                    selectedTab = tab
                                },
                                icon = {
                                    if (tab == MainTab.MATERIALS && lowStockCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = WorkshopRed, contentColor = Color.White) {
                                                    Text(lowStockCount.toString(), fontSize = 10.sp)
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = WorkshopBlack,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = WorkshopYellow
                                ),
                                modifier = Modifier.testTag("${tab.testTag}_rail")
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .imePadding()
                ) {
                    val activePrint = printPreviewTarget
                    val splitKey = activeOrderKey
                    if (showPerfTestScreen) {
                        val ordersFeed by viewModel.ordersFeedState.collectAsStateWithLifecycle()
                        val sampleOrderUi = (ordersFeed as? com.example.model.OrdersFeedUiState.Success)
                            ?.uiModels
                            ?.firstOrNull()
                        com.example.ui.screens.PerfTestScreen(
                            sampleOrderUiModel = sampleOrderUi,
                            onBack = { showPerfTestScreen = false },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (activePrint != null) {
                        PrintPreviewHost(
                            viewModel = viewModel,
                            activePrint = activePrint,
                            onSelectOrderId = { newId ->
                                printPreviewTarget = PrintPreviewTarget(orderId = newId)
                            },
                            onEditOrder = { order ->
                                printPreviewTarget = null
                                selectedTab = MainTab.ORDERS
                                viewModel.openExistingOrder(order)
                            },
                            onNewOrder = {
                                printPreviewTarget = null
                                selectedTab = MainTab.ORDERS
                                viewModel.openNewOrder()
                            },
                            onNotifyMessage = notifySnackbar,
                            onBack = { printPreviewTarget = null }
                        )
                    } else if (isTabletSplit && selectedTab == MainTab.ORDERS && splitKey != null) {
                        // Tablet 2-Pane Master-Detail Layout opens only when an order is actively open/created
                        Row(modifier = Modifier.fillMaxSize()) {
                            OrdersTabHost(
                                viewModel = viewModel,
                                onOpenOrder = onOpenOrderCallback,
                                onOpenReceiptScreen = onOpenReceiptScreenCallback,
                                onOpenFirstReceipt = onOpenFirstReceiptCallback,
                                onExportBackup = onExportBackupCallback,
                                onExportCsv = onExportCsvCallback,
                                onImportBackup = onImportBackupCallback,
                                onNotifyMessage = notifySnackbar,
                                selectedOrderIdForHighlight = splitKey,
                                showTipBanner = !ordersTipDismissed,
                                onDismissTipBanner = onDismissTipBanner,
                                modifier = Modifier
                                    .weight(0.36f)
                                    .fillMaxHeight()
                            )

                            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Box(
                                modifier = Modifier
                                    .weight(0.64f)
                                    .fillMaxHeight()
                            ) {
                                ActiveOrderFormHost(
                                    viewModel = viewModel,
                                    activeOrderKey = splitKey,
                                    isImeVisible = isImeVisibleState.value,
                                    onPrintReceipt = onPrintOrderReceiptCallback,
                                    onNotifyMessage = notifySnackbar
                                )
                            }
                        }
                    } else {
                        AnimatedContent(
                            targetState = activeOrderKey != null,
                            contentKey = { it },
                            transitionSpec = {
                                if (targetState) {
                                    (slideInHorizontally(animationSpec = tween(180)) { it / 4 } + fadeIn(tween(180)))
                                        .togetherWith(slideOutHorizontally(animationSpec = tween(180)) { -it / 6 } + fadeOut(tween(180)))
                                } else {
                                    (slideInHorizontally(animationSpec = tween(180)) { -it / 6 } + fadeIn(tween(180)))
                                        .togetherWith(slideOutHorizontally(animationSpec = tween(180)) { it / 4 } + fadeOut(tween(180)))
                                }
                            },
                            label = "screenTransition"
                        ) { isOrderOpen ->
                            val currentOrderKey = activeOrderKey
                            if (!isOrderOpen || currentOrderKey == null) {
                                when (selectedTab) {
                                    MainTab.ORDERS -> {
                                        OrdersTabHost(
                                            viewModel = viewModel,
                                            onOpenOrder = onOpenOrderCallback,
                                            onOpenReceiptScreen = onOpenReceiptScreenCallback,
                                            onOpenFirstReceipt = onOpenFirstReceiptCallback,
                                            onExportBackup = onExportBackupCallback,
                                            onExportCsv = onExportCsvCallback,
                                            onImportBackup = onImportBackupCallback,
                                            onNotifyMessage = notifySnackbar,
                                            showTipBanner = !ordersTipDismissed,
                                            onDismissTipBanner = onDismissTipBanner,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    MainTab.MATERIALS -> {
                                        MaterialsTabHost(
                                            viewModel = viewModel,
                                            onNotifyMessage = notifySnackbar
                                        )
                                    }

                                    MainTab.VENDORS -> {
                                        VendorsTabHost(
                                            viewModel = viewModel,
                                            onSaveVendor = onSaveVendorCallback,
                                            onOpenOrderById = onOpenOrderByIdCallback,
                                            onNotifyMessage = notifySnackbar
                                        )
                                    }

                                    MainTab.STAFF -> {
                                        StaffTabHost(onNotifyMessage = notifySnackbar)
                                    }
                                }
                            } else {
                                ActiveOrderFormHost(
                                    viewModel = viewModel,
                                    activeOrderKey = currentOrderKey,
                                    isImeVisible = isImeVisibleState.value,
                                    onPrintReceipt = onPrintOrderReceiptCallback,
                                    onNotifyMessage = notifySnackbar
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAccountDialog) {
        AccountStatusDialogHost(
            viewModel = viewModel,
            isCloudSignedIn = isCloudSignedIn,
            userEmail = userEmail,
            onDismiss = { showAccountDialog = false },
            onSignOut = onSignOut,
            onSignedIn = onSignedIn
        )
    }
}

@Composable
private fun RepairOrderTopBarHost(
    viewModel: OrdersViewModel,
    isDarkMode: Boolean,
    userEmail: String?,
    onToggleTheme: () -> Unit,
    onAccountAction: () -> Unit,
    onTitleLongClick: () -> Unit
) {
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    WorkshopBrandHeader(
        isDarkMode = isDarkMode,
        syncStatus = syncStatus,
        userEmail = userEmail,
        onToggleTheme = onToggleTheme,
        onAccountAction = onAccountAction,
        onTitleLongClick = onTitleLongClick
    )
}

@Composable
private fun OrdersTabHost(
    viewModel: OrdersViewModel,
    onOpenOrder: (String, com.example.viewmodel.OrderDetailTab) -> Unit,
    onOpenReceiptScreen: (String) -> Unit,
    onOpenFirstReceipt: () -> Unit,
    onExportBackup: () -> Unit,
    onExportCsv: () -> Unit,
    onImportBackup: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    selectedOrderIdForHighlight: String? = null,
    showTipBanner: Boolean = false,
    onDismissTipBanner: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ordersFeedState by viewModel.ordersFeedState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedStatusFilter by viewModel.selectedStatusFilter.collectAsStateWithLifecycle()

    OrdersListScreen(
        feedState = ordersFeedState,
        searchQuery = searchQuery,
        selectedStatusFilter = selectedStatusFilter,
        onSelectStatusFilter = viewModel::selectStatusFilter,
        onSearchChange = viewModel::updateSearchQuery,
        onNewOrder = viewModel::openNewOrder,
        onOpenOrder = onOpenOrder,
        onDuplicateOrder = viewModel::duplicateOrderById,
        onQuickStatusChange = viewModel::updateOrderWorkStatusById,
        onTogglePin = viewModel::toggleOrderPinById,
        onMarkOrderPaid = viewModel::markOrderPaidById,
        onOpenReceiptScreen = onOpenReceiptScreen,
        onOpenFirstReceipt = onOpenFirstReceipt,
        onExportBackup = onExportBackup,
        onExportCsv = onExportCsv,
        onImportBackup = onImportBackup,
        onNotifyMessage = onNotifyMessage,
        selectedOrderIdForHighlight = selectedOrderIdForHighlight,
        showTipBanner = showTipBanner,
        onDismissTipBanner = onDismissTipBanner,
        modifier = modifier
    )
}

@Composable
private fun MaterialsTabHost(
    viewModel: OrdersViewModel,
    onNotifyMessage: (String) -> Unit
) {
    val materialsState by viewModel.materialsState.collectAsStateWithLifecycle()
    val materialFeedState by viewModel.materialFeedState.collectAsStateWithLifecycle()
    val lowStockMaterials by viewModel.lowStockMaterials.collectAsStateWithLifecycle()
    val vendorCatalog by viewModel.vendorCatalog.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val existingOrders = remember(ordersState) {
        (ordersState as? OrdersUiState.Success)?.orders.orEmpty()
    }

    MaterialsScreen(
        materials = materialsState,
        materialFeedEntries = materialFeedState,
        lowStockMaterials = lowStockMaterials,
        vendorCatalog = vendorCatalog,
        orders = existingOrders,
        onSaveMaterial = viewModel::saveMaterialItem,
        onRestockMaterial = viewModel::restockMaterial,
        onDeleteMaterial = viewModel::deleteMaterialItem,
        onAddCategory = viewModel::addVendorCategory,
        onRenameCategory = viewModel::renameVendorCategory,
        onDeleteCategory = viewModel::deleteVendorCategory,
        onAddSizePreset = viewModel::addSizePreset,
        onRenameSizePreset = viewModel::renameSizePreset,
        onDeleteSizePreset = viewModel::deleteSizePreset,
        onNotifyMessage = onNotifyMessage
    )
}

@Composable
private fun VendorsTabHost(
    viewModel: OrdersViewModel,
    onSaveVendor: (com.example.model.VendorProfile) -> Unit,
    onOpenOrderById: (String) -> Unit,
    onNotifyMessage: (String) -> Unit
) {
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val vendorCatalog by viewModel.vendorCatalog.collectAsStateWithLifecycle()
    val vendorSummariesState by viewModel.vendorSummariesState.collectAsStateWithLifecycle()

    VendorsScreen(
        ordersState = ordersState,
        vendorCatalog = vendorCatalog,
        vendorSummaries = vendorSummariesState,
        onSaveVendor = onSaveVendor,
        onDeleteVendor = viewModel::deleteVendor,
        onOpenOrderById = onOpenOrderById,
        onNotifyMessage = onNotifyMessage
    )
}

@Composable
private fun StaffTabHost(
    onNotifyMessage: (String) -> Unit
) {
    val staffViewModel: StaffViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = StaffDatabase.getInstance(app)
                StaffViewModel(StaffRepository(db))
            }
        }
    )
    val selectedSubTab by staffViewModel.selectedSubTab.collectAsStateWithLifecycle()
    val todayUiState by staffViewModel.todayUiState.collectAsStateWithLifecycle()
    val weekUiState by staffViewModel.weekUiState.collectAsStateWithLifecycle()
    val peopleSummaries by staffViewModel.peopleSummaries.collectAsStateWithLifecycle()
    val detailUiState by staffViewModel.detailUiState.collectAsStateWithLifecycle()
    val allStaff by staffViewModel.allStaffMembers.collectAsStateWithLifecycle()

    StaffScreen(
        selectedSubTab = selectedSubTab,
        todayUiState = todayUiState,
        weekUiState = weekUiState,
        peopleSummaries = peopleSummaries,
        detailUiState = detailUiState,
        allStaff = allStaff,
        onSelectSubTab = staffViewModel::selectSubTab,
        onShiftDay = staffViewModel::shiftSelectedDay,
        onSelectDay = staffViewModel::selectEpochDay,
        onSetAttendance = { staffId, status, epochDay ->
            staffViewModel.setAttendance(staffId = staffId, status = status, epochDay = epochDay)
        },
        onUpdateOvertimeAndNote = { staffId, currentStatus, hours, note ->
            staffViewModel.updateOvertimeAndNote(
                staffId = staffId,
                currentStatus = currentStatus,
                overtimeHours = hours,
                note = note
            )
        },
        onMarkAllPresent = staffViewModel::markAllPresentForSelectedDay,
        onShiftWeek = staffViewModel::shiftSelectedWeek,
        onOpenDetail = staffViewModel::openPersonDetail,
        onCloseDetail = staffViewModel::closePersonDetail,
        onShiftDetailMonth = staffViewModel::shiftDetailMonth,
        onSaveStaffMember = staffViewModel::saveStaffMember,
        onDeleteStaffMember = staffViewModel::deleteStaffMemberKeepingHistory,
        onRecordAdvanceOrRepayment = { staffId, amount, note ->
            staffViewModel.recordAdvanceOrRepayment(staffId = staffId, amount = amount, note = note)
        },
        onDeleteAdvanceEntry = staffViewModel::deleteAdvanceEntry,
        onBuildWeeklyShareText = staffViewModel::buildWeeklyShareText,
        onNotifyMessage = onNotifyMessage
    )
}

@Composable
private fun PrintPreviewHost(
    viewModel: OrdersViewModel,
    activePrint: PrintPreviewTarget,
    onSelectOrderId: (String) -> Unit,
    onEditOrder: (RepairOrder) -> Unit,
    onNewOrder: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    OrderPrintPreviewScreen(
        ordersState = ordersState,
        selectedOrderId = activePrint.orderId,
        onSelectOrderId = onSelectOrderId,
        onEditOrder = onEditOrder,
        onNewOrder = onNewOrder,
        onNotifyMessage = onNotifyMessage,
        selectedOrderOverride = activePrint.orderSnapshot,
        initialPaymentId = activePrint.paymentId,
        onBack = onBack
    )
}

@Composable
private fun AccountStatusDialogHost(
    viewModel: OrdersViewModel,
    isCloudSignedIn: Boolean,
    userEmail: String?,
    onDismiss: () -> Unit,
    onSignOut: () -> Unit,
    onSignedIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!authLoading) onDismiss() },
        title = {
            Text(
                text = if (isCloudSignedIn) "Cloud Sync Active" else "Local Storage Mode",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isCloudSignedIn) {
                    Text(
                        text = "Signed in as: ${userEmail ?: "Google Account"}",
                        fontSize = 14.sp
                    )
                    Text(
                        text = "All repair orders are saved offline and synced automatically via Firebase Firestore.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val count = (ordersState as? OrdersUiState.Success)?.orders?.size ?: 0
                    Text(
                        text = "Orders in cloud: $count",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text(
                        text = "Your orders are saved permanently on this device. Sign in with Google to sync orders across devices via Firebase Firestore.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (authError != null) {
                    Text(
                        text = authError!!,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp
                    )
                }
            }
        },
        confirmButton = {
            if (isCloudSignedIn) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSignOut()
                    }
                ) {
                    Text("Sign Out", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = {
                        authError = null
                        authLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                authLoading = false
                                onDismiss()
                                onSignedIn()
                            },
                            onAuthError = { msg ->
                                authLoading = false
                                authError = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                authLoading = false
                            }
                        )
                    },
                    enabled = !authLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WorkshopRed,
                        contentColor = Color.White
                    )
                ) {
                    Text(if (authLoading) "Signing in…" else "Sign in with Google")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !authLoading
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun ActiveOrderFormHost(
    viewModel: OrdersViewModel,
    activeOrderKey: String,
    isImeVisible: Boolean,
    onPrintReceipt: (RepairOrder, PaymentLine?) -> Unit,
    onNotifyMessage: (String) -> Unit
) {
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val vendorCatalog by viewModel.vendorCatalog.collectAsStateWithLifecycle()
    val materialsState by viewModel.materialsState.collectAsStateWithLifecycle()
    val baselineOrder by viewModel.baselineOrder.collectAsStateWithLifecycle()
    val isEditingExisting by viewModel.isEditingExistingOrder.collectAsStateWithLifecycle()
    val activeOrderTab by viewModel.activeOrderTab.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val initialDraft = remember(activeOrderKey) { viewModel.activeOrderDraft.value } ?: return
    val existingOrders = remember(ordersState) {
        (ordersState as? OrdersUiState.Success)?.orders.orEmpty()
    }

    key(activeOrderKey) {
        OrderFormScreen(
            initialOrder = initialDraft,
            baselineOrder = baselineOrder ?: initialDraft,
            initialTab = activeOrderTab,
            isExistingOrder = isEditingExisting,
            isBusy = isBusy,
            onDraftChange = viewModel::updateActiveDraft,
            onTabChange = viewModel::selectOrderTab,
            onBack = viewModel::closeActiveOrder,
            onSave = { updatedOrder -> viewModel.saveOrder(updatedOrder) },
            onDuplicateOrder = viewModel::duplicateOrder,
            onPrintReceipt = onPrintReceipt,
            onDelete = { orderId -> viewModel.deleteOrder(orderId) },
            onNotifyMessage = onNotifyMessage,
            vendorCatalog = vendorCatalog,
            ordersForCategories = existingOrders,
            onQuickAddVendorCategory = viewModel::addVendorCategory,
            onRenameVendorCategory = viewModel::renameVendorCategory,
            catalogMaterials = materialsState,
            onDeleteVendorCategory = viewModel::deleteVendorCategory,
            onAddSizePreset = viewModel::addSizePreset,
            onRenameSizePreset = viewModel::renameSizePreset,
            onDeleteSizePreset = viewModel::deleteSizePreset,
            onQuickAddVendor = { profile ->
                viewModel.saveVendorProfile(profile, silent = true)
            },
            externalImeVisible = isImeVisible
        )
    }
}

