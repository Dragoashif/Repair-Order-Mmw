package com.example.viewmodel

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.OrderBackupManager
import com.example.data.local.LocalOrderRepository
import com.example.data.local.WorkshopPreferences
import com.example.data.remote.FirestoreOrderRepository
import com.example.data.remote.FirestoreOrdersSnapshot
import com.example.data.repository.WorkshopRepository
import com.example.domain.calculator.buildDefaultWorkshopMaterials
import com.example.domain.calculator.buildOrdersCsv
import com.example.domain.calculator.buildVendorSummaries
import com.example.domain.calculator.buildWhatsAppUpdateMessage
import com.example.domain.calculator.calculateOrderTotals
import com.example.domain.calculator.calculateTaskProgress
import com.example.domain.calculator.compactForStorage
import com.example.domain.calculator.computeMaterialStockDeltas
import com.example.domain.calculator.createBlankOrder
import com.example.domain.calculator.createDuplicateOrderDraft
import com.example.domain.calculator.createSettlementPaymentOrder
import com.example.domain.calculator.formatInr
import com.example.domain.calculator.formatQty
import com.example.domain.calculator.inferMaterialSizeKind
import com.example.domain.calculator.isFollowUpScheduledToday
import com.example.domain.calculator.isInsuranceClaim
import com.example.domain.calculator.isSizeAllowedForKind
import com.example.domain.calculator.matchesSearchQuery
import com.example.domain.calculator.needsCustomerFollowUp
import com.example.domain.calculator.reassignCategoryInMaterial
import com.example.domain.calculator.reassignCategoryInOrder
import com.example.domain.calculator.renameCategoryInMaterial
import com.example.domain.calculator.renameCategoryInOrder
import com.example.domain.calculator.renameSizeInMaterial
import com.example.domain.calculator.roundCurrency
import com.example.domain.calculator.sanitizeMaterialForSizeKind
import com.example.domain.calculator.sortOrdersWithManualPins
import com.example.model.DEFAULT_NUT_BOLT_WASHER_NO_SIZES
import com.example.model.DEFAULT_SCREW_INCH_SIZES
import com.example.model.DEFAULT_VENDOR_CATEGORIES
import com.example.model.FollowUpStatus
import com.example.model.MaterialCardUiModel
import com.example.model.MaterialFeedEntry
import com.example.model.MaterialItem
import com.example.model.MaterialRateChipUi
import com.example.model.MaterialSizeKind
import com.example.model.OrderCardUiModel
import com.example.model.OrderListFilter
import com.example.model.OrdersFeedUiState
import com.example.model.OrderTotals
import com.example.model.PaymentMode
import com.example.model.PaymentStatus
import com.example.model.PolicyType
import com.example.model.RepairOrder
import com.example.model.SurveyStage
import com.example.model.TaskProgressSummary
import com.example.model.UNCATEGORIZED_CATEGORY
import com.example.model.VendorCatalogState
import com.example.model.VendorProfile
import com.example.model.VendorSummary
import com.example.model.WorkStatus
import com.example.model.WorkshopDashboardStats
import com.example.ui.theme.DarkOnSurface
import com.example.ui.theme.DarkOnSurfaceVariant
import com.example.ui.theme.DarkOutlineVariant
import com.example.ui.theme.LightOnSurface
import com.example.ui.theme.LightOnSurfaceVariant
import com.example.ui.theme.LightOutlineVariant
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LightSurfaceVariant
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
import com.example.ui.theme.WorkshopDarkSurface
import com.example.ui.theme.WorkshopDarkSurfaceElevated
import com.example.ui.theme.WorkshopOrangeAccent
import com.example.ui.theme.WorkshopRed
import com.example.ui.theme.WorkshopRedBright
import com.example.ui.theme.WorkshopYellow
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

@Immutable
sealed interface OrdersUiState {
    data object Loading : OrdersUiState
    @Immutable
    data class Success(val orders: List<RepairOrder>) : OrdersUiState
    @Immutable
    data class Error(val message: String) : OrdersUiState
}

enum class SyncIndicatorState {
    SYNCED,
    SYNCING,
    OFFLINE_QUEUE,
    LOCAL_ONLY
}

enum class OrderDetailTab(val label: String) {
    CUSTOMER("Customer"),
    WORK("Work"),
    PARTS("Parts"),
    PAYMENTS("Payments")
}

@Immutable
sealed interface UndoPayload {
    data class RestoreDeletedOrder(val order: RepairOrder) : UndoPayload
    data class RevertOrderState(val previousOrder: RepairOrder, val message: String) : UndoPayload
}

@Immutable
data class FeedbackMessage(
    val id: Long = System.nanoTime(),
    val text: String,
    val undoPayload: UndoPayload? = null,
    val savedNewOrderId: String? = null
)

class OrdersViewModel(
    private val repository: WorkshopRepository
) : ViewModel() {

    constructor(
        localRepo: LocalOrderRepository,
        firestoreRepo: FirestoreOrderRepository?,
        currentUserId: String?,
        prefs: WorkshopPreferences? = null
    ) : this(WorkshopRepository(localRepo, firestoreRepo, currentUserId, prefs))

    private val localRepo: LocalOrderRepository get() = repository.localRepo
    private val firestoreRepo: FirestoreOrderRepository? get() = repository.firestoreRepo
    private val currentUserId: String? get() = repository.currentUserId
    private val prefs: WorkshopPreferences? get() = repository.prefs
    private val isCloudMode: Boolean get() = repository.isCloudMode

    private val _hasPendingCloudWrites = MutableStateFlow(false)
    private val _isFromCache = MutableStateFlow(false)
    private val _isSyncingNow = MutableStateFlow(false)
    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedStatusFilter = MutableStateFlow(OrderListFilter.ALL)
    val selectedStatusFilter: StateFlow<String> = _selectedStatusFilter.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(false)

    private val _feedbackEvent = MutableStateFlow<FeedbackMessage?>(null)
    val feedbackEvent: StateFlow<FeedbackMessage?> = _feedbackEvent.asStateFlow()

    // Persisted active editor state in ViewModel so switching to WhatsApp / Phone dialer never drops edits
    private val _activeOrderDraft = MutableStateFlow<RepairOrder?>(null)
    val activeOrderDraft: StateFlow<RepairOrder?> = _activeOrderDraft.asStateFlow()

    private val _baselineOrder = MutableStateFlow<RepairOrder?>(null)
    val baselineOrder: StateFlow<RepairOrder?> = _baselineOrder.asStateFlow()

    private val _isEditingExistingOrder = MutableStateFlow(false)
    val isEditingExistingOrder: StateFlow<Boolean> = _isEditingExistingOrder.asStateFlow()

    private val _activeOrderTab = MutableStateFlow(OrderDetailTab.CUSTOMER)
    val activeOrderTab: StateFlow<OrderDetailTab> = _activeOrderTab.asStateFlow()

    private val mergedTombstonesFlow = repository.observeOrderTombstones()
    private val mergedMaterialTombstonesFlow = repository.observeMaterialTombstones()

    val ordersState: StateFlow<OrdersUiState> = if (isCloudMode) {
        combine(
            repository.observeCloudOrdersWithMetadata(),
            mergedTombstonesFlow
        ) { snap: FirestoreOrdersSnapshot, tombstones: Map<String, Long> ->
            snap to tombstones
        }
            .onEach { (snap, tombstones) ->
                _hasPendingCloudWrites.value = snap.hasPendingWrites
                _isFromCache.value = snap.isFromCache
                if (!snap.isFromCache && !snap.hasPendingWrites) {
                    viewModelScope.launch {
                        val pendingIds = prefs?.getPendingUploadIdsOnce().orEmpty()
                        repository.reconcileRemoteOrders(
                            remoteOrders = snap.orders,
                            deletedTombstones = tombstones,
                            pendingUploadIds = pendingIds
                        )
                    }
                }
            }
            .map<Pair<FirestoreOrdersSnapshot, Map<String, Long>>, OrdersUiState> { (snap, tombstones) ->
                val visible = snap.orders.filterNot { ord ->
                    val safeId = OrderBackupManager.sanitizeDocId(ord.id)
                    val deletedTs = tombstones[safeId]
                    deletedTs != null && ord.updatedAtMillis <= deletedTs
                }
                OrdersUiState.Success(sortOrdersWithManualPins(visible))
            }
            .flowOn(Dispatchers.Default)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing cloud orders", rootError)
                emit(OrdersUiState.Error(rootError.message ?: "Failed to load orders from cloud"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = OrdersUiState.Loading
            )
    } else {
        combine(
            repository.observeLocalOrders(),
            mergedTombstonesFlow
        ) { orders, tombstones ->
            orders.filterNot { ord ->
                val safeId = OrderBackupManager.sanitizeDocId(ord.id)
                val deletedTs = tombstones[safeId]
                deletedTs != null && ord.updatedAtMillis <= deletedTs
            }
        }
            .map<List<RepairOrder>, OrdersUiState> { visible ->
                OrdersUiState.Success(sortOrdersWithManualPins(visible))
            }
            .flowOn(Dispatchers.Default)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing local orders", error)
                emit(OrdersUiState.Error(error.message ?: "Failed to load local orders"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = OrdersUiState.Loading
            )
    }

    /**
     * Precomputed immutable feed model for OrdersListScreen (stats, filters, sorting,
     * pre-formatted INR strings & AnnotatedStrings) computed off the main thread.
     */
    val ordersFeedState: StateFlow<OrdersFeedUiState> = combine(
        ordersState,
        _searchQuery,
        _selectedStatusFilter,
        _isDarkTheme
    ) { state, query, statusFilter, isDark ->
        when (state) {
            is OrdersUiState.Loading -> OrdersFeedUiState.Loading
            is OrdersUiState.Error -> OrdersFeedUiState.Error(state.message)
            is OrdersUiState.Success -> buildOrdersFeedUiState(
                allOrders = state.orders,
                searchQuery = query,
                selectedStatusFilter = statusFilter,
                isDark = isDark
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = OrdersFeedUiState.Loading
        )

    val syncStatus: StateFlow<SyncIndicatorState> = if (isCloudMode) {
        combine(
            _isSyncingNow,
            _hasPendingCloudWrites,
            _isFromCache,
            prefs?.pendingUploadIds ?: flowOf(emptySet())
        ) { syncing, pendingWrites, fromCache, pendingIds ->
            when {
                syncing -> SyncIndicatorState.SYNCING
                fromCache && (pendingWrites || pendingIds.isNotEmpty()) -> SyncIndicatorState.OFFLINE_QUEUE
                pendingWrites || pendingIds.isNotEmpty() -> SyncIndicatorState.SYNCING
                fromCache -> SyncIndicatorState.OFFLINE_QUEUE
                else -> SyncIndicatorState.SYNCED
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = SyncIndicatorState.SYNCING
        )
    } else {
        MutableStateFlow(SyncIndicatorState.LOCAL_ONLY).asStateFlow()
    }

    private val _memoryCatalog = MutableStateFlow(VendorCatalogState())
    val vendorCatalog: StateFlow<VendorCatalogState> = combine(
        prefs?.vendorCatalog ?: _memoryCatalog,
        repository.observeCloudVendorCatalog()
    ) { localState, remoteState ->
        if (remoteState != null && (
                remoteState.vendors.isNotEmpty() ||
                remoteState.deletedVendorKeys.isNotEmpty() ||
                remoteState.seededDefaultMaterials ||
                remoteState.customCategories != DEFAULT_VENDOR_CATEGORIES ||
                remoteState.screwSizes != DEFAULT_SCREW_INCH_SIZES ||
                remoteState.nutBoltSizes != DEFAULT_NUT_BOLT_WASHER_NO_SIZES
            )
        ) {
            remoteState
        } else {
            localState
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = VendorCatalogState()
        )

    val vendorSummariesState: StateFlow<List<VendorSummary>> = combine(
        ordersState,
        vendorCatalog
    ) { state, catalog ->
        val orders = (state as? OrdersUiState.Success)?.orders.orEmpty()
        buildVendorSummaries(orders, catalog.vendors, catalog.deletedVendorKeys)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val materialsState: StateFlow<List<MaterialItem>> = if (isCloudMode) {
        combine(
            repository.observeCloudMaterials(),
            mergedMaterialTombstonesFlow
        ) { remoteList, tombstones ->
            remoteList to tombstones
        }
            .onEach { (remoteList, tombstones) ->
                viewModelScope.launch {
                    repository.reconcileRemoteMaterials(
                        remoteMaterials = remoteList,
                        deletedTombstones = tombstones
                    )
                }
            }
            .map { (remoteList, tombstones) ->
                remoteList.filterNot { mat ->
                    val safeId = OrderBackupManager.sanitizeDocId(mat.id)
                    val deletedTs = tombstones[safeId]
                    deletedTs != null && mat.updatedAtMillis <= deletedTs
                }
            }
            .flowOn(Dispatchers.Default)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing cloud materials", firestoreError ?: error)
                emit(repository.getAllMaterialsOnce())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )
    } else {
        combine(
            repository.observeLocalMaterials(),
            mergedMaterialTombstonesFlow
        ) { mats, tombstones ->
            mats.filterNot { mat ->
                val safeId = OrderBackupManager.sanitizeDocId(mat.id)
                val deletedTs = tombstones[safeId]
                deletedTs != null && mat.updatedAtMillis <= deletedTs
            }
        }
            .flowOn(Dispatchers.Default)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing local materials", error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )
    }

    val lowStockMaterials: StateFlow<List<MaterialItem>> = materialsState
        .map { items -> items.filter { it.isLowStock }.sortedBy { it.stockQty } }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val materialFeedState: StateFlow<List<MaterialFeedEntry>> = combine(
        materialsState,
        _isDarkTheme
    ) { items, isDark ->
        items.map { item ->
            MaterialFeedEntry(
                item = item,
                ui = buildMaterialCardUiModel(item = item, isDark = isDark)
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private var didAttemptMaterialSeeding = false
    private var didMigrateHardwareSizes = false

    init {
        if (isCloudMode) {
            autoSyncLocalDataInBackground()
        } else {
            seedDefaultMaterialsIfNeeded()
        }
        viewModelScope.launch {
            val loaded = materialsState.firstOrNull { it.isNotEmpty() }.orEmpty()
            if (loaded.isNotEmpty()) {
                migrateLegacyDefaultHardwareSizesIfNeeded(loaded)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectStatusFilter(filter: String) {
        _selectedStatusFilter.value = filter
    }

    fun setDarkTheme(isDark: Boolean) {
        if (_isDarkTheme.value != isDark) {
            _isDarkTheme.value = isDark
        }
    }

    fun clearFeedbackEvent() {
        _feedbackEvent.value = null
    }

    fun showFeedback(
        message: String,
        undoPayload: UndoPayload? = null,
        savedNewOrderId: String? = null
    ) {
        _feedbackEvent.value = FeedbackMessage(
            text = message,
            undoPayload = undoPayload,
            savedNewOrderId = savedNewOrderId
        )
    }

    private suspend fun migrateLegacyDefaultHardwareSizesIfNeeded(items: List<MaterialItem>) {
        if (didMigrateHardwareSizes) return
        didMigrateHardwareSizes = true
        val legacyIds = setOf(
            "mat-default-10no-nut-bolts",
            "mat-default-10no-washers",
            "mat-default-maruti-push-locks",
            "mat-default-mahindra-push-locks"
        )
        for (mat in items) {
            val safeId = OrderBackupManager.sanitizeDocId(mat.id)
            val needsCheck = safeId in legacyIds ||
                mat.sizeVariant.equals("OEM Trim", ignoreCase = true)
            if (!needsCheck) continue
            val sanitized = sanitizeMaterialForSizeKind(mat)
            if (sanitized.sizeVariant != mat.sizeVariant || sanitized.sizeRates != mat.sizeRates) {
                val updated = sanitized.copy(
                    userId = currentUserId ?: mat.userId,
                    updatedAtMillis = System.currentTimeMillis()
                )
                repository.saveMaterial(updated)
            }
        }
    }

    private fun seedDefaultMaterialsIfNeeded() {
        if (didAttemptMaterialSeeding) return
        didAttemptMaterialSeeding = true
        viewModelScope.launch {
            val existingLocal = runCatching { repository.getAllMaterialsOnce() }.getOrDefault(emptyList())
            val localCat = prefs?.vendorCatalog?.firstOrNull() ?: _memoryCatalog.value
            val remoteCat = repository.loadRemoteVendorCatalogOnce()
            val effectiveCat = remoteCat ?: localCat
            val remoteMaterials = if (isCloudMode) {
                runCatching { firestoreRepo!!.observeMaterials(currentUserId!!).firstOrNull() }.getOrNull().orEmpty()
            } else emptyList()

            val materialTombstones = repository.getDeletedMaterialTombstonesOnce()
            val hasAnyNonDeletedRemote = remoteMaterials.any {
                val sid = OrderBackupManager.sanitizeDocId(it.id)
                val ts = materialTombstones[sid]
                ts == null || it.updatedAtMillis > ts
            }

            if (!effectiveCat.seededDefaultMaterials && existingLocal.isEmpty() && !hasAnyNonDeletedRemote && materialTombstones.isEmpty()) {
                val defaults = buildDefaultWorkshopMaterials(userId = currentUserId.orEmpty())
                localRepo.upsertMaterials(defaults)
                if (isCloudMode) {
                    defaults.forEach { item ->
                        firestoreRepo!!.saveMaterial(currentUserId!!, item)
                    }
                }
                val updatedCat = effectiveCat.copy(seededDefaultMaterials = true)
                _memoryCatalog.value = updatedCat
                repository.saveVendorCatalog(updatedCat)
            } else {
                val combinedToCheck = if (remoteMaterials.isNotEmpty()) remoteMaterials else existingLocal
                if (combinedToCheck.isNotEmpty()) {
                    migrateLegacyDefaultHardwareSizesIfNeeded(combinedToCheck)
                }
                if (!effectiveCat.seededDefaultMaterials && (existingLocal.isNotEmpty() || remoteMaterials.isNotEmpty())) {
                    val updatedCat = effectiveCat.copy(seededDefaultMaterials = true)
                    _memoryCatalog.value = updatedCat
                    repository.saveVendorCatalog(updatedCat)
                }
            }
        }
    }

    private fun autoSyncLocalDataInBackground() {
        if (!isCloudMode) return
        viewModelScope.launch {
            _isSyncingNow.value = true
            val uid = currentUserId ?: run {
                _isSyncingNow.value = false
                return@launch
            }
            val repo = firestoreRepo ?: run {
                _isSyncingNow.value = false
                return@launch
            }
            val localOrders = runCatching { repository.getAllOrdersOnce() }.getOrDefault(emptyList())
            val localTombstones = repository.getDeletedOrderTombstonesOnce()
            val pendingIds = prefs?.getPendingUploadIdsOnce().orEmpty()
            val syncResult = repo.syncLocalOrdersIfNeeded(
                userId = uid,
                localOrders = localOrders,
                localTombstones = localTombstones,
                pendingUploadIds = pendingIds
            )
            val (syncedOrders, mergedTombstones) = syncResult.getOrDefault(0 to localTombstones)

            if (mergedTombstones.isNotEmpty()) {
                localRepo.recordDeletedTombstones(mergedTombstones)
                for ((safeId, tombTs) in mergedTombstones) {
                    val localOrd = localOrders.firstOrNull { OrderBackupManager.sanitizeDocId(it.id) == safeId }
                    if (localOrd != null && localOrd.updatedAtMillis <= tombTs) {
                        localRepo.deleteOrder(safeId)
                    }
                }
            }

            for (ord in localOrders) {
                val safeId = OrderBackupManager.sanitizeDocId(ord.id)
                val deletedTs = mergedTombstones[safeId]
                if (safeId in pendingIds && (deletedTs == null || ord.updatedAtMillis > deletedTs)) {
                    prefs?.clearOrderPendingUpload(safeId)
                }
            }

            // Sync offline-created materials and propagate material deletion tombstones across devices
            val localMats = runCatching { repository.getAllMaterialsOnce() }.getOrDefault(emptyList())
            val localMatTombstones = repository.getDeletedMaterialTombstonesOnce()
            if (localMats.isNotEmpty() || localMatTombstones.isNotEmpty()) {
                val matSyncResult = repo.syncLocalMaterialsIfNeeded(uid, localMats, localMatTombstones)
                val (_, mergedMatTombstones) = matSyncResult.getOrDefault(0 to localMatTombstones)
                if (mergedMatTombstones.isNotEmpty()) {
                    localRepo.recordDeletedMaterialTombstones(mergedMatTombstones)
                    for ((safeMatId, tombTs) in mergedMatTombstones) {
                        val localMat = localMats.firstOrNull { OrderBackupManager.sanitizeDocId(it.id) == safeMatId }
                        if (localMat != null && localMat.updatedAtMillis <= tombTs) {
                            localRepo.deleteMaterial(safeMatId)
                        }
                    }
                }
            }

            val localCat = prefs?.vendorCatalog?.firstOrNull()
            if (localCat != null && (
                    localCat.vendors.isNotEmpty() ||
                    localCat.deletedVendorKeys.isNotEmpty() ||
                    localCat.seededDefaultMaterials ||
                    localCat.customCategories != DEFAULT_VENDOR_CATEGORIES ||
                    localCat.screwSizes != DEFAULT_SCREW_INCH_SIZES ||
                    localCat.nutBoltSizes != DEFAULT_NUT_BOLT_WASHER_NO_SIZES
                )
            ) {
                val remoteCat = repository.loadRemoteVendorCatalogOnce()
                if (remoteCat == null) {
                    repo.saveVendorCatalog(uid, localCat)
                }
            }
            seedDefaultMaterialsIfNeeded()
            _isSyncingNow.value = false
            if (syncedOrders > 0) {
                showFeedback("Synced $syncedOrders order(s) to cloud")
            }
        }
    }

    fun newDraftOrder(): RepairOrder {
        val currentOrders = (ordersState.value as? OrdersUiState.Success)?.orders.orEmpty()
        return createBlankOrder(currentOrders)
    }

    fun openNewOrder() {
        val fresh = newDraftOrder()
        _isEditingExistingOrder.value = false
        _baselineOrder.value = fresh
        _activeOrderDraft.value = fresh
        _activeOrderTab.value = OrderDetailTab.CUSTOMER
    }

    fun openExistingOrder(order: RepairOrder, initialTab: OrderDetailTab = OrderDetailTab.CUSTOMER) {
        _isEditingExistingOrder.value = true
        _baselineOrder.value = order
        _activeOrderDraft.value = order
        _activeOrderTab.value = initialTab
    }

    private fun findLoadedOrderById(orderId: String): RepairOrder? {
        return (ordersState.value as? OrdersUiState.Success)
            ?.orders
            ?.firstOrNull { it.id == orderId }
    }

    fun openOrderById(orderId: String, initialTab: OrderDetailTab = OrderDetailTab.CUSTOMER): Boolean {
        val found = findLoadedOrderById(orderId)
        return if (found != null) {
            openExistingOrder(found, initialTab)
            true
        } else {
            false
        }
    }

    fun openExistingOrderById(orderId: String, initialTab: OrderDetailTab = OrderDetailTab.CUSTOMER) {
        val found = findLoadedOrderById(orderId) ?: return
        openExistingOrder(found, initialTab)
    }

    fun duplicateOrder(source: RepairOrder) {
        val currentOrders = (ordersState.value as? OrdersUiState.Success)?.orders.orEmpty()
        val cloned = createDuplicateOrderDraft(source, currentOrders)
        _isEditingExistingOrder.value = false
        _baselineOrder.value = cloned
        _activeOrderDraft.value = cloned
        _activeOrderTab.value = OrderDetailTab.CUSTOMER
        showFeedback("Created copy ${cloned.orderNo} from ${source.orderNo.ifBlank { "order" }}")
    }

    fun duplicateOrderById(orderId: String) {
        val found = findLoadedOrderById(orderId) ?: return
        duplicateOrder(found)
    }

    fun updateActiveDraft(updated: RepairOrder) {
        _activeOrderDraft.value = updated
    }

    fun selectOrderTab(tab: OrderDetailTab) {
        _activeOrderTab.value = tab
    }

    fun closeActiveOrder() {
        _activeOrderDraft.value = null
        _baselineOrder.value = null
        _isEditingExistingOrder.value = false
        _activeOrderTab.value = OrderDetailTab.CUSTOMER
    }

    fun updateOrderWorkStatus(order: RepairOrder, newStatus: String) {
        val cleanStatus = WorkStatus.fromLabel(newStatus).label
        if (order.workStatus == cleanStatus) return
        saveOrder(order.copy(workStatus = cleanStatus), customSuccessMessage = "${order.orderNo} → $cleanStatus")
    }

    fun updateOrderWorkStatusById(orderId: String, newStatus: String) {
        val found = findLoadedOrderById(orderId) ?: return
        updateOrderWorkStatus(found, newStatus)
    }

    fun toggleOrderPin(order: RepairOrder) {
        val nextPinned = !order.pinned
        saveOrder(
            order = order.copy(pinned = nextPinned),
            customSuccessMessage = if (nextPinned) {
                "Pinned ${order.orderNo.ifBlank { "order" }}"
            } else {
                "Unpinned ${order.orderNo.ifBlank { "order" }}"
            }
        )
    }

    fun toggleOrderPinById(orderId: String) {
        val found = findLoadedOrderById(orderId) ?: return
        toggleOrderPin(found)
    }

    fun markOrderPaid(order: RepairOrder, paymentMode: String = PaymentMode.CASH.label) {
        if (_isBusy.value) return
        val settled = createSettlementPaymentOrder(order, paymentMode)
        if (settled.payments.size == order.payments.size) {
            showFeedback("${order.orderNo.ifBlank { "Order" }} is already Paid")
            return
        }
        saveOrder(
            order = settled,
            customSuccessMessage = "${order.orderNo.ifBlank { "Order" }} marked Paid ($paymentMode)",
            undoPayload = UndoPayload.RevertOrderState(
                previousOrder = order,
                message = "Reverted settlement on ${order.orderNo.ifBlank { "order" }}"
            )
        )
    }

    fun markOrderPaidById(orderId: String, paymentMode: String = PaymentMode.CASH.label) {
        val found = findLoadedOrderById(orderId) ?: return
        markOrderPaid(found, paymentMode)
    }

    fun addVendorCategory(rawName: String) {
        val clean = rawName.trim().take(64)
        if (clean.isEmpty()) return
        val current = vendorCatalog.value
        if (current.customCategories.any { it.equals(clean, ignoreCase = true) }) {
            showFeedback("Category \"$clean\" already exists")
            return
        }
        val next = current.copy(customCategories = current.customCategories + clean)
        persistVendorCatalog(next, "Added category \"$clean\"")
    }

    fun renameVendorCategory(oldName: String, rawNewName: String) {
        val cleanOld = oldName.trim()
        val cleanNew = rawNewName.trim().take(64)
        if (cleanOld.isEmpty() || cleanNew.isEmpty()) return
        if (cleanOld.equals(UNCATEGORIZED_CATEGORY, ignoreCase = true)) {
            showFeedback("\"$UNCATEGORIZED_CATEGORY\" cannot be renamed")
            return
        }
        if (cleanOld == cleanNew) return

        viewModelScope.launch {
            val current = vendorCatalog.value
            val replaced = current.customCategories.map { cat ->
                if (cat.equals(cleanOld, ignoreCase = true)) cleanNew else cat
            }
            val nextCategories = LinkedHashSet<String>().apply {
                replaced.forEach { cat ->
                    if (none { it.equals(cat, ignoreCase = true) }) add(cat)
                }
                if (none { it.equals(cleanNew, ignoreCase = true) }) add(cleanNew)
            }.toList()

            val nextVendors = current.vendors.map { v ->
                if (v.category.trim().equals(cleanOld, ignoreCase = true)) {
                    v.copy(category = cleanNew)
                } else v
            }
            val nextCatalog = current.copy(
                customCategories = nextCategories,
                vendors = nextVendors
            )
            _memoryCatalog.value = nextCatalog
            repository.saveVendorCatalog(nextCatalog)

            val allMaterials = materialsState.value.ifEmpty { repository.getAllMaterialsOnce() }
            for (mat in allMaterials) {
                val renamed = renameCategoryInMaterial(mat, cleanOld, cleanNew)
                if (renamed != null) {
                    repository.saveMaterial(renamed)
                }
            }

            val allOrders = (ordersState.value as? OrdersUiState.Success)?.orders
                ?: repository.getAllOrdersOnce()
            for (ord in allOrders) {
                val renamed = renameCategoryInOrder(ord, cleanOld, cleanNew)
                if (renamed != null) {
                    localRepo.saveOrder(renamed)
                    if (isCloudMode) {
                        firestoreRepo!!.saveOrder(currentUserId!!, renamed)
                    }
                }
            }

            _activeOrderDraft.value?.let { draft ->
                renameCategoryInOrder(draft, cleanOld, cleanNew)?.let { updatedDraft ->
                    _activeOrderDraft.value = updatedDraft
                }
            }
            _baselineOrder.value?.let { base ->
                renameCategoryInOrder(base, cleanOld, cleanNew)?.let { updatedBase ->
                    _baselineOrder.value = updatedBase
                }
            }

            showFeedback("Renamed \"$cleanOld\" to \"$cleanNew\"")
        }
    }

    fun deleteVendorCategory(categoryName: String) {
        val target = categoryName.trim()
        if (target.isEmpty() || target.equals(UNCATEGORIZED_CATEGORY, ignoreCase = true)) {
            showFeedback("\"$UNCATEGORIZED_CATEGORY\" cannot be deleted")
            return
        }
        viewModelScope.launch {
            val current = vendorCatalog.value
            val remaining = current.customCategories
                .filterNot { it.equals(target, ignoreCase = true) }
                .let { list ->
                    if (list.any { it.equals(UNCATEGORIZED_CATEGORY, ignoreCase = true) }) list
                    else list + UNCATEGORIZED_CATEGORY
                }
            val updatedVendors = current.vendors.map { v ->
                if (v.category.trim().equals(target, ignoreCase = true)) {
                    v.copy(category = "")
                } else v
            }
            val nextCatalog = current.copy(
                customCategories = remaining,
                vendors = updatedVendors
            )
            _memoryCatalog.value = nextCatalog
            repository.saveVendorCatalog(nextCatalog)

            // Safely reassign affected materials to Uncategorized
            val allMaterials = materialsState.value.ifEmpty { repository.getAllMaterialsOnce() }
            for (mat in allMaterials) {
                val reassigned = reassignCategoryInMaterial(mat, target)
                if (reassigned != null) {
                    repository.saveMaterial(reassigned)
                }
            }

            // Safely reassign affected repair orders to Uncategorized without breaking any records
            val allOrders = (ordersState.value as? OrdersUiState.Success)?.orders
                ?: repository.getAllOrdersOnce()
            for (ord in allOrders) {
                val reassigned = reassignCategoryInOrder(ord, target)
                if (reassigned != null) {
                    localRepo.saveOrder(reassigned)
                    if (isCloudMode) {
                        firestoreRepo!!.saveOrder(currentUserId!!, reassigned)
                    }
                }
            }

            // Also update active unsaved draft if open
            _activeOrderDraft.value?.let { draft ->
                reassignCategoryInOrder(draft, target)?.let { updatedDraft ->
                    _activeOrderDraft.value = updatedDraft
                }
            }
            _baselineOrder.value?.let { base ->
                reassignCategoryInOrder(base, target)?.let { updatedBase ->
                    _baselineOrder.value = updatedBase
                }
            }

            showFeedback("Deleted \"$target\" • Linked items moved to $UNCATEGORIZED_CATEGORY")
        }
    }

    fun addSizePreset(kind: MaterialSizeKind, rawSize: String) {
        val clean = rawSize.trim().take(64)
        if (clean.isEmpty()) return
        if (kind == MaterialSizeKind.SCREW_INCHES && !isSizeAllowedForKind(clean, kind)) {
            showFeedback("Screws use inches only (e.g. 1.5 inch)")
            return
        }
        if (kind == MaterialSizeKind.NUT_BOLT_WASHER_NO && !isSizeAllowedForKind(clean, kind)) {
            showFeedback("Nut bolts & washers use No. sizes only (e.g. 10 No.)")
            return
        }
        val current = vendorCatalog.value
        val existingList = when (kind) {
            MaterialSizeKind.SCREW_INCHES -> current.screwSizes
            MaterialSizeKind.NUT_BOLT_WASHER_NO -> current.nutBoltSizes
            else -> return
        }
        if (existingList.any { it.equals(clean, ignoreCase = true) }) {
            showFeedback("Size \"$clean\" already exists")
            return
        }
        val nextList = existingList + clean
        val nextCatalog = if (kind == MaterialSizeKind.SCREW_INCHES) {
            current.copy(screwSizes = nextList)
        } else {
            current.copy(nutBoltSizes = nextList)
        }
        persistVendorCatalog(nextCatalog, "Added size \"$clean\"")
    }

    fun renameSizePreset(kind: MaterialSizeKind, oldSize: String, rawNewSize: String) {
        val cleanOld = oldSize.trim()
        val cleanNew = rawNewSize.trim().take(64)
        if (cleanOld.isEmpty() || cleanNew.isEmpty() || cleanOld == cleanNew) return
        if (kind == MaterialSizeKind.SCREW_INCHES && !isSizeAllowedForKind(cleanNew, kind)) {
            showFeedback("Screws use inches only (e.g. 1.5 inch)")
            return
        }
        if (kind == MaterialSizeKind.NUT_BOLT_WASHER_NO && !isSizeAllowedForKind(cleanNew, kind)) {
            showFeedback("Nut bolts & washers use No. sizes only (e.g. 10 No.)")
            return
        }
        viewModelScope.launch {
            val current = vendorCatalog.value
            val existingList = when (kind) {
                MaterialSizeKind.SCREW_INCHES -> current.screwSizes
                MaterialSizeKind.NUT_BOLT_WASHER_NO -> current.nutBoltSizes
                else -> return@launch
            }
            val updatedList = LinkedHashSet<String>().apply {
                existingList.forEach { sz ->
                    val candidate = if (sz.equals(cleanOld, ignoreCase = true)) cleanNew else sz
                    if (none { it.equals(candidate, ignoreCase = true) }) add(candidate)
                }
                if (none { it.equals(cleanNew, ignoreCase = true) }) add(cleanNew)
            }.toList()

            val nextCatalog = if (kind == MaterialSizeKind.SCREW_INCHES) {
                current.copy(screwSizes = updatedList)
            } else {
                current.copy(nutBoltSizes = updatedList)
            }
            _memoryCatalog.value = nextCatalog
            repository.saveVendorCatalog(nextCatalog)

            // Cascade rename to catalog materials of this hardware kind
            val allMaterials = materialsState.value.ifEmpty { repository.getAllMaterialsOnce() }
            for (mat in allMaterials) {
                val updatedMat = renameSizeInMaterial(mat, kind, cleanOld, cleanNew)
                if (updatedMat != null) {
                    repository.saveMaterial(updatedMat)
                }
            }
            showFeedback("Updated size \"$cleanOld\" to \"$cleanNew\"")
        }
    }

    fun deleteSizePreset(kind: MaterialSizeKind, size: String) {
        val target = size.trim()
        if (target.isEmpty()) return
        val current = vendorCatalog.value
        val nextCatalog = when (kind) {
            MaterialSizeKind.SCREW_INCHES -> current.copy(
                screwSizes = current.screwSizes.filterNot { it.equals(target, ignoreCase = true) }
            )
            MaterialSizeKind.NUT_BOLT_WASHER_NO -> current.copy(
                nutBoltSizes = current.nutBoltSizes.filterNot { it.equals(target, ignoreCase = true) }
            )
            else -> return
        }
        persistVendorCatalog(nextCatalog, "Deleted size \"$target\"")
    }

    fun saveMaterialItem(item: MaterialItem) {
        val cleanName = item.name.trim()
        if (cleanName.isEmpty()) {
            showFeedback("Material name is required")
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val safeId = OrderBackupManager.sanitizeDocId(
                item.id.ifBlank { "mat-${UUID.randomUUID()}" }
            )
            val cleanCat = item.category.trim().ifBlank { UNCATEGORIZED_CATEGORY }.take(64)
            val currentCatalog = vendorCatalog.value
            if (cleanCat != UNCATEGORIZED_CATEGORY &&
                currentCatalog.customCategories.none { it.equals(cleanCat, ignoreCase = true) }
            ) {
                val nextCat = currentCatalog.copy(customCategories = currentCatalog.customCategories + cleanCat)
                _memoryCatalog.value = nextCat
                repository.saveVendorCatalog(nextCat)
            }

            val rawCleanSizeRates = item.sizeRates.entries
                .mapNotNull { (rawSize, rawRate) ->
                    val k = rawSize.trim().take(64)
                    if (k.isEmpty()) null else k to roundCurrency(rawRate.coerceAtLeast(0.0))
                }
                .take(40)
                .toMap()
            val rawDefaultSize = item.sizeVariant.trim().take(64)
            val preSanitized = item.copy(
                name = cleanName.take(150),
                category = cleanCat,
                sizeVariant = rawDefaultSize,
                sizeRates = rawCleanSizeRates
            )
            val sizeSanitized = sanitizeMaterialForSizeKind(preSanitized)
            val effectiveDefaultRate = if (item.unitRate > 0.0) {
                roundCurrency(item.unitRate)
            } else {
                sizeSanitized.sizeRates[sizeSanitized.sizeVariant] ?: 0.0
            }

            val cleanItem = sizeSanitized.copy(
                id = safeId,
                userId = currentUserId.orEmpty(),
                unitRate = effectiveDefaultRate,
                stockQty = roundCurrency(item.stockQty.coerceAtLeast(0.0)),
                lowStockThreshold = roundCurrency(item.lowStockThreshold.coerceAtLeast(0.0)),
                notes = item.notes.trim().take(300),
                createdAtMillis = if (item.createdAtMillis > 0L) item.createdAtMillis else now,
                updatedAtMillis = now
            )
            repository.saveMaterial(cleanItem)
            val stockAlertSuffix = if (cleanItem.isLowStock) " • Low Stock Alert!" else ""
            showFeedback("Saved ${cleanItem.name}$stockAlertSuffix")
        }
    }

    fun restockMaterial(item: MaterialItem, addedQty: Double) {
        val cleanAdd = roundCurrency(addedQty.coerceAtLeast(0.0))
        if (cleanAdd <= 0.0) return
        val nextQty = roundCurrency(item.stockQty + cleanAdd)
        saveMaterialItem(
            item.copy(
                stockQty = nextQty,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun deleteMaterialItem(materialId: String) {
        val safeId = OrderBackupManager.sanitizeDocId(materialId)
        val existingName = materialsState.value.firstOrNull {
            OrderBackupManager.sanitizeDocId(it.id) == safeId
        }?.name.orEmpty()
        viewModelScope.launch {
            val deletedAtMillis = System.currentTimeMillis()
            val result = repository.deleteMaterial(safeId, deletedAtMillis)
            if (result.isSuccess) {
                showFeedback("Deleted ${existingName.ifBlank { "material" }}")
            } else {
                showFeedback("Deleted ${existingName.ifBlank { "material" }} on device • Cloud delete queued")
            }
        }
    }

    private suspend fun applyStockDeltasForOrderChange(
        previousOrder: RepairOrder?,
        updatedOrder: RepairOrder?
    ): List<MaterialItem> {
        val deltas = computeMaterialStockDeltas(previousOrder, updatedOrder)
        if (deltas.isEmpty()) return emptyList()
        val catalog = materialsState.value.ifEmpty { repository.getAllMaterialsOnce() }
        val newlyLowStock = mutableListOf<MaterialItem>()
        val now = System.currentTimeMillis()

        for ((rawMatId, deductQty) in deltas) {
            val safeMatId = OrderBackupManager.sanitizeDocId(rawMatId)
            val mat = catalog.firstOrNull {
                OrderBackupManager.sanitizeDocId(it.id) == safeMatId
            } ?: continue
            val nextQty = roundCurrency((mat.stockQty - deductQty).coerceAtLeast(0.0))
            if (nextQty == mat.stockQty) continue
            val updatedMat = mat.copy(
                userId = currentUserId ?: mat.userId,
                stockQty = nextQty,
                updatedAtMillis = now
            )
            repository.saveMaterial(updatedMat)
            if (deductQty > 0.0 && updatedMat.isLowStock) {
                newlyLowStock.add(updatedMat)
            }
        }
        return newlyLowStock
    }

    fun saveVendorProfile(vendor: VendorProfile, silent: Boolean = false) {
        val cleanName = vendor.name.trim()
        if (cleanName.isEmpty()) return
        val cleanCat = vendor.category.trim()
        val current = vendorCatalog.value
        val nextCats = if (cleanCat.isNotEmpty() && current.customCategories.none { it.equals(cleanCat, ignoreCase = true) }) {
            current.customCategories + cleanCat
        } else {
            current.customCategories
        }
        val existingIdx = current.vendors.indexOfFirst {
            it.id == vendor.id || it.name.equals(cleanName, ignoreCase = true)
        }
        val cleanProfile = vendor.copy(
            name = cleanName,
            category = cleanCat,
            phone = vendor.phone.trim(),
            notes = vendor.notes.trim()
        )
        val nextVendors = if (existingIdx >= 0) {
            current.vendors.toMutableList().apply { set(existingIdx, cleanProfile) }
        } else {
            current.vendors + cleanProfile
        }
        val cleanKey = cleanName.lowercase()
        val nextDeletedKeys = current.deletedVendorKeys.filterNot { it.equals(cleanKey, ignoreCase = true) }
        persistVendorCatalog(
            current.copy(
                customCategories = nextCats,
                vendors = nextVendors,
                deletedVendorKeys = nextDeletedKeys
            ),
            if (silent) null else "Saved vendor \"$cleanName\""
        )
    }

    fun deleteVendor(vendorName: String) {
        val cleanName = vendorName.trim()
        if (cleanName.isEmpty()) return
        val cleanKey = cleanName.lowercase()
        val current = vendorCatalog.value
        val nextVendors = current.vendors.filterNot { it.name.trim().equals(cleanName, ignoreCase = true) }
        val nextDeletedKeys = if (current.deletedVendorKeys.any { it.equals(cleanKey, ignoreCase = true) }) {
            current.deletedVendorKeys
        } else {
            current.deletedVendorKeys + cleanKey
        }
        persistVendorCatalog(
            current.copy(
                vendors = nextVendors,
                deletedVendorKeys = nextDeletedKeys
            ),
            "Removed vendor \"$cleanName\""
        )
    }

    private fun persistVendorCatalog(state: VendorCatalogState, successMsg: String?) {
        viewModelScope.launch {
            _memoryCatalog.value = state
            repository.saveVendorCatalog(state)
            if (!successMsg.isNullOrBlank()) {
                showFeedback(successMsg)
            }
        }
    }

    fun saveOrder(
        order: RepairOrder,
        customSuccessMessage: String? = null,
        undoPayload: UndoPayload? = null,
        onSaved: (RepairOrder) -> Unit = {}
    ) {
        if (_isBusy.value) return
        _isBusy.value = true
        _isSyncingNow.value = true
        viewModelScope.launch {
            val safeId = OrderBackupManager.sanitizeDocId(order.id)
            val previousOrder = (ordersState.value as? OrdersUiState.Success)
                ?.orders
                ?.firstOrNull { OrderBackupManager.sanitizeDocId(it.id) == safeId }
                ?: _baselineOrder.value?.takeIf {
                    _isEditingExistingOrder.value && OrderBackupManager.sanitizeDocId(it.id) == safeId
                }
            val isBrandNewOrder = previousOrder == null && !_isEditingExistingOrder.value

            val updated = order.compactForStorage().copy(
                id = safeId,
                userId = currentUserId.orEmpty(),
                updatedAtMillis = System.currentTimeMillis()
            )
            // Deduct / adjust inventory stock based on material qty delta
            val lowStockTriggered = applyStockDeltasForOrderChange(previousOrder, updated)
            val result = repository.saveOrder(updated)
            if (result.isSuccess) {
                if (_activeOrderDraft.value?.id == safeId) {
                    _isEditingExistingOrder.value = true
                    _baselineOrder.value = updated
                    _activeOrderDraft.value = updated
                }
                val baseMsg = customSuccessMessage ?: "Saved ${updated.orderNo.ifBlank { "order" }}"
                val finalMsg = if (lowStockTriggered.isNotEmpty()) {
                    "$baseMsg • Low Stock: ${lowStockTriggered.joinToString { it.name }}"
                } else {
                    baseMsg
                }
                showFeedback(
                    message = finalMsg,
                    undoPayload = undoPayload,
                    savedNewOrderId = if (isBrandNewOrder && customSuccessMessage == null && undoPayload == null) {
                        updated.id
                    } else {
                        null
                    }
                )
                onSaved(updated)
            } else {
                val err = result.exceptionOrNull()
                showFeedback("Saved locally • Cloud sync queued (${err?.localizedMessage ?: "offline"})")
                onSaved(updated)
            }
            _isSyncingNow.value = false
            _isBusy.value = false
        }
    }

    fun deleteOrder(orderId: String, onDeleted: () -> Unit = {}) {
        if (_isBusy.value) return
        val safeId = OrderBackupManager.sanitizeDocId(orderId)
        val snapshotToRestore = (ordersState.value as? OrdersUiState.Success)
            ?.orders
            ?.firstOrNull { OrderBackupManager.sanitizeDocId(it.id) == safeId }
            ?: _activeOrderDraft.value?.takeIf { OrderBackupManager.sanitizeDocId(it.id) == safeId }

        _isBusy.value = true
        _isSyncingNow.value = true
        viewModelScope.launch {
            val deletedAtMillis = System.currentTimeMillis()
            val result = repository.deleteOrder(safeId, deletedAtMillis)

            // Restore logged material quantities back to catalog stock when order is deleted
            if (snapshotToRestore != null) {
                applyStockDeltasForOrderChange(snapshotToRestore, null)
            }

            if (_activeOrderDraft.value?.id?.let { OrderBackupManager.sanitizeDocId(it) } == safeId) {
                closeActiveOrder()
            }
            onDeleted()
            if (result.isSuccess) {
                showFeedback(
                    message = "Deleted ${snapshotToRestore?.orderNo?.ifBlank { "order" } ?: "order"}",
                    undoPayload = snapshotToRestore?.let { UndoPayload.RestoreDeletedOrder(it) }
                )
            } else {
                showFeedback(
                    message = "Deleted on device • Cloud delete queued",
                    undoPayload = snapshotToRestore?.let { UndoPayload.RestoreDeletedOrder(it) }
                )
            }
            _isSyncingNow.value = false
            _isBusy.value = false
        }
    }

    fun performUndo(payload: UndoPayload) {
        when (payload) {
            is UndoPayload.RestoreDeletedOrder -> {
                val safeId = OrderBackupManager.sanitizeDocId(payload.order.id)
                viewModelScope.launch {
                    repository.clearOrderTombstone(safeId)
                    saveOrder(
                        order = payload.order.copy(createdAt = null, updatedAt = null),
                        customSuccessMessage = "Restored ${payload.order.orderNo.ifBlank { "order" }}"
                    )
                }
            }
            is UndoPayload.RevertOrderState -> {
                saveOrder(
                    order = payload.previousOrder,
                    customSuccessMessage = payload.message
                )
            }
        }
    }

    fun exportBackupJson(): String {
        val currentOrders = (ordersState.value as? OrdersUiState.Success)?.orders.orEmpty()
        return OrderBackupManager.exportOrdersToJson(currentOrders)
    }

    fun exportOrdersCsv(): String {
        val currentOrders = (ordersState.value as? OrdersUiState.Success)?.orders.orEmpty()
        return buildOrdersCsv(currentOrders)
    }

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _isSyncingNow.value = true
            val parsed = OrderBackupManager.importOrdersFromJson(json)
            parsed.onSuccess { restoredOrders ->
                if (restoredOrders.isEmpty()) {
                    showFeedback("No orders found in backup file")
                } else {
                    restoredOrders.forEach { ord ->
                        val safeId = OrderBackupManager.sanitizeDocId(ord.id)
                        localRepo.clearDeletedTombstone(safeId)
                        prefs?.clearOrderDeletedTombstone(safeId)
                    }
                    val withUid = restoredOrders.map { it.copy(userId = currentUserId.orEmpty()) }
                    localRepo.importOrders(withUid)
                    val saveResult = if (isCloudMode) {
                        firestoreRepo!!.importOrders(currentUserId!!, withUid)
                    } else {
                        Result.success(withUid.size)
                    }
                    saveResult.onSuccess { count ->
                        showFeedback("Imported $count repair order(s)")
                    }.onFailure { err ->
                        showFeedback("Imported locally • Cloud sync error: ${err.localizedMessage ?: "Error"}")
                    }
                }
            }.onFailure { err ->
                showFeedback("Invalid backup file: ${err.localizedMessage ?: "Parse error"}")
            }
            _isSyncingNow.value = false
            _isBusy.value = false
        }
    }

    companion object {
        private const val TAG = "OrdersVM"

        private class ComputedOrderEntry(
            val order: RepairOrder,
            val totals: OrderTotals,
            val progress: TaskProgressSummary
        )

        fun buildOrdersFeedUiState(
            allOrders: List<RepairOrder>,
            searchQuery: String,
            selectedStatusFilter: String,
            isDark: Boolean
        ): OrdersFeedUiState.Success {
            val mutedColor = if (isDark) DarkOnSurfaceVariant else LightOnSurfaceVariant
            val surfaceColor = if (isDark) DarkOnSurface else LightOnSurface
            val cardSurfaceColor = if (isDark) WorkshopDarkSurface else LightSurface
            val surfaceVariantColor = if (isDark) WorkshopDarkSurfaceElevated else LightSurfaceVariant
            val outlineVariantColor = if (isDark) DarkOutlineVariant else LightOutlineVariant
            val paidColor = if (isDark) StatusGreenDark else StatusGreenLight
            val primaryColor = if (isDark) WorkshopRedBright else WorkshopRed

            val pinnedTagBg = if (isDark) Color(0xFF2E221A) else Color(0xFFFFEDE0)
            val pinIconActiveBg = if (isDark) Color(0xFF3A271B) else Color(0xFFFFE4CE)
            val receiptBg = if (isDark) Color(0xFF3E351A) else Color(0xFFFFF1C2)
            val receiptFg = if (isDark) WorkshopYellow else WorkshopBlack
            val markPaidBg = if (isDark) Color(0xFF15321C) else Color(0xFFE6F4EA)
            val noteColor = if (isDark) StatusAmberTextDark else LightOnSurfaceVariant
            val matWarmBg = if (isDark) Color(0xFF2D211A) else Color(0xFFFFEFE3)

            var inProgressOrders = 0
            var pendingWorkOrders = 0
            var followUpOrders = 0
            var totalDue = 0.0
            var totalMaterialsCost = 0.0
            var totalSearchMatches = 0

            val filteredEntries = ArrayList<ComputedOrderEntry>(allOrders.size)

            for (order in allOrders) {
                val totals = calculateOrderTotals(order)
                val progress = calculateTaskProgress(order)
                totalDue += totals.balanceDue.coerceAtLeast(0.0)
                totalMaterialsCost += totals.materialsCost.coerceAtLeast(0.0)

                val isInProgress = order.workStatus == WorkStatus.IN_PROGRESS.label || progress.inProgress > 0
                val isPending = order.workStatus == WorkStatus.ESTIMATE_GIVEN.label ||
                    order.workStatus == WorkStatus.APPROVED.label ||
                    progress.pending > 0
                val isFollowUp = needsCustomerFollowUp(order, totals)

                if (isInProgress) inProgressOrders++
                if (isPending) pendingWorkOrders++
                if (isFollowUp) followUpOrders++

                val matchesSearch = order.matchesSearchQuery(searchQuery)
                if (matchesSearch) {
                    totalSearchMatches++
                    val matchesFilter = when (selectedStatusFilter) {
                        OrderListFilter.ALL -> true
                        OrderListFilter.INSURANCE -> order.isInsuranceClaim()
                        OrderListFilter.PENDING_WORK -> isPending
                        OrderListFilter.FOLLOW_UPS -> isFollowUp
                        OrderListFilter.TODAY_FOLLOWUPS -> isFollowUpScheduledToday(order)
                        OrderListFilter.DUE_UNPAID -> totals.balanceDue > 0.004
                        OrderListFilter.PAID -> totals.paymentStatus == PaymentStatus.PAID
                        WorkStatus.IN_PROGRESS.label -> isInProgress
                        else -> order.workStatus == selectedStatusFilter
                    }
                    if (matchesFilter) {
                        filteredEntries.add(ComputedOrderEntry(order = order, totals = totals, progress = progress))
                    }
                }
            }

            val sortedEntries = filteredEntries.sortedWith(
                compareByDescending<ComputedOrderEntry> { it.order.pinned }
                    .thenByDescending { it.order.createdAtMillis }
            )
            val hiddenSearchMatchCount = if (searchQuery.isNotBlank() && selectedStatusFilter != OrderListFilter.ALL) {
                (totalSearchMatches - sortedEntries.size).coerceAtLeast(0)
            } else {
                0
            }

            var pinnedCount = 0
            val uiModels = sortedEntries.map { entry ->
                val order = entry.order
                val totals = entry.totals
                val progress = entry.progress
                if (order.pinned) pinnedCount++
                val followUpEnum = FollowUpStatus.fromLabel(order.followUpStatus)
                val showFollowUp = followUpEnum != FollowUpStatus.NONE ||
                    order.followUpDate.isNotBlank() ||
                    order.followUpNotes.isNotBlank()
                val followUpLabel = if (showFollowUp) {
                    buildString {
                        append(if (followUpEnum != FollowUpStatus.NONE) followUpEnum.label else "Follow-Up")
                        if (order.followUpDate.isNotBlank()) append(" • ${order.followUpDate}")
                    }
                } else {
                    ""
                }
                val (followUpBgColor, followUpTextColor) = when (followUpEnum) {
                    FollowUpStatus.COMPLETED -> if (isDark) StatusGreenBgDark to StatusGreenDark else StatusGreenBgLight to StatusGreenLight
                    FollowUpStatus.PAYMENT_DUE -> if (isDark) Color(0xFF4E1616) to Color(0xFFFF8A80) else Color(0xFFFFEBEE) to Color(0xFFB71C1C)
                    FollowUpStatus.READY_FOR_PICKUP -> if (isDark) StatusBlueBgDark to StatusBlueTextDark else StatusBlueBgLight to StatusBlueTextLight
                    else -> if (isDark) StatusAmberBgDark to StatusAmberTextDark else StatusAmberBgLight to StatusAmberTextLight
                }

                val workStatusEnum = WorkStatus.fromLabel(order.workStatus)
                val workStatusLabel = order.workStatus.ifBlank { WorkStatus.ESTIMATE_GIVEN.label }
                val (workStatusBgColor, workStatusTextColor) = when (workStatusEnum) {
                    WorkStatus.ESTIMATE_GIVEN -> if (isDark) Color(0xFF2B303C) to Color(0xFFE4E7EF) else Color(0xFFEAEEF5) to Color(0xFF232732)
                    WorkStatus.APPROVED -> if (isDark) StatusBlueBgDark to StatusBlueTextDark else StatusBlueBgLight to StatusBlueTextLight
                    WorkStatus.IN_PROGRESS -> if (isDark) StatusOrangeBgDark to StatusOrangeTextDark else StatusOrangeBgLight to StatusOrangeTextLight
                    WorkStatus.READY -> if (isDark) StatusGreenBgDark to StatusGreenDark else StatusGreenBgLight to StatusGreenLight
                    WorkStatus.DELIVERED -> if (isDark) Color(0xFF13151B) to WorkshopYellow else WorkshopBlack to WorkshopYellow
                }

                val (paymentBgColor, paymentTextColor) = when (totals.paymentStatus) {
                    PaymentStatus.UNPAID -> if (isDark) Color(0xFF4E1616) to Color(0xFFFF8A80) else Color(0xFFFFEBEE) to Color(0xFFB71C1C)
                    PaymentStatus.PART_PAID -> if (isDark) StatusAmberBgDark to StatusAmberTextDark else StatusAmberBgLight to StatusAmberTextLight
                    PaymentStatus.PAID -> if (isDark) StatusGreenBgDark to StatusGreenDark else StatusGreenBgLight to StatusGreenLight
                }

                val orderKeyLabel = order.orderNo.ifBlank { order.id }
                val regDisplay = order.vehicleRegNo.ifBlank { "No Reg. No." }
                val modelDisplay = order.carModel.ifBlank { "Model pending" }
                val customerDisplay = order.customerName.ifBlank { "Walk-in Customer" }
                val totalFormatted = formatInr(totals.totalAmount)
                val paidFormatted = formatInr(totals.totalReceived)
                val dueFormatted = formatInr(totals.balanceDue)
                val showMarkPaid = totals.balanceDue > 0.004

                val isInsurance = order.isInsuranceClaim()
                val policyType = if (isInsurance) PolicyType.fromLabel(order.policyType) else PolicyType.CASHLESS
                val isCashless = policyType == PolicyType.CASHLESS
                val policyBgColor = when {
                    !isInsurance -> Color.Transparent
                    isCashless && isDark -> StatusBlueBgDark
                    isCashless -> StatusBlueBgLight
                    isDark -> StatusAmberBgDark
                    else -> StatusAmberBgLight
                }
                val policyTextColor = when {
                    !isInsurance -> Color.Transparent
                    isCashless && isDark -> StatusBlueTextDark
                    isCashless -> StatusBlueTextLight
                    isDark -> StatusAmberTextDark
                    else -> StatusAmberTextLight
                }
                val stageLabel = if (isInsurance) SurveyStage.fromLabel(order.surveyStage).label else ""

                val hasTasks = progress.total > 0
                val isProgressAllDone = hasTasks && progress.completed == progress.total
                val progressFraction = if (hasTasks) progress.progressFraction.coerceIn(0f, 1f) else 0f
                val progressFillColor = if (isProgressAllDone) paidColor else WorkshopOrangeAccent
                val progressStatusColor = if (progress.inProgress > 0) WorkshopOrangeAccent else mutedColor
                val progressDoneColor = if (isProgressAllDone) paidColor else mutedColor

                val hasMatCost = totals.materialsCost > 0.004
                val matLabel = if (hasMatCost) {
                    "Workshop Materials (${if (order.includeMaterialsInReceipt) "In Receipt" else "Internal"})"
                } else {
                    "Workshop Materials"
                }
                val totalAnnotated = buildAnnotatedString {
                    withStyle(SpanStyle(fontSize = 10.5.sp, color = mutedColor)) { append("Total: ") }
                    withStyle(SpanStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = surfaceColor)) { append(totalFormatted) }
                }
                val paidAnnotated = buildAnnotatedString {
                    withStyle(SpanStyle(fontSize = 10.5.sp, color = mutedColor)) { append("Paid: ") }
                    withStyle(SpanStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = paidColor)) { append(paidFormatted) }
                }
                val dueColor = if (showMarkPaid) primaryColor else paidColor
                val dueAnnotated = buildAnnotatedString {
                    withStyle(SpanStyle(fontSize = 11.sp, color = mutedColor)) { append("Due: ") }
                    withStyle(SpanStyle(fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = dueColor)) { append(dueFormatted) }
                }
                val whatsAppMessage = buildWhatsAppUpdateMessage(
                    order = order,
                    totals = totals,
                    progress = progress
                )

                OrderCardUiModel(
                    orderId = order.id,
                    orderKeyLabel = orderKeyLabel,
                    orderNoDisplay = order.orderNo.ifBlank { "Order" },
                    orderNoCopyValue = order.orderNo,
                    isPinned = order.pinned,
                    cardSurfaceColor = cardSurfaceColor,
                    cardBorderColor = if (order.pinned) WorkshopOrangeAccent else outlineVariantColor,
                    pinnedBgColor = pinnedTagBg,
                    pinnedTextColor = WorkshopOrangeAccent,
                    pinIconBgColor = if (order.pinned) pinIconActiveBg else surfaceVariantColor,
                    pinIconTintColor = if (order.pinned) WorkshopOrangeAccent else mutedColor,
                    regDisplay = regDisplay,
                    regCopyValue = order.vehicleRegNo,
                    subtitleDisplay = "$modelDisplay • $customerDisplay${if (order.phone.isNotBlank()) " (${order.phone})" else ""}",
                    customerNameDisplay = customerDisplay,
                    phone = order.phone,
                    isInsurance = isInsurance,
                    policyLabel = policyType.label,
                    policyBgColor = policyBgColor,
                    policyTextColor = policyTextColor,
                    stageLabel = stageLabel,
                    insuranceCompanyDisplay = if (isInsurance) order.insuranceCompany else "",
                    workStatusLabel = workStatusLabel,
                    workStatusBgColor = workStatusBgColor,
                    workStatusTextColor = workStatusTextColor,
                    paymentStatusLabel = totals.paymentStatus.label,
                    paymentStatusBgColor = paymentBgColor,
                    paymentStatusTextColor = paymentTextColor,
                    hasTasks = hasTasks,
                    progressFraction = progressFraction,
                    progressTrackColor = surfaceVariantColor,
                    progressFillColor = progressFillColor,
                    progressStatusText = if (hasTasks) "${progress.inProgress} In Progress • ${progress.pending} Pending" else "",
                    progressStatusColor = progressStatusColor,
                    progressDoneText = if (hasTasks) "${progress.completed}/${progress.total} Done" else "",
                    progressDoneColor = progressDoneColor,
                    showFollowUp = showFollowUp,
                    followUpLabel = followUpLabel,
                    followUpBgColor = followUpBgColor,
                    followUpTextColor = followUpTextColor,
                    showMarkPaid = showMarkPaid,
                    markPaidBgColor = markPaidBg,
                    markPaidTextColor = paidColor,
                    actionNeutralBgColor = surfaceVariantColor,
                    actionNeutralIconColor = mutedColor,
                    actionNeutralTextColor = surfaceColor,
                    receiptBgColor = receiptBg,
                    receiptContentColor = receiptFg,
                    callBgColor = surfaceVariantColor,
                    callTextColor = primaryColor,
                    whatsAppBgColor = markPaidBg,
                    whatsAppTextColor = paidColor,
                    noteDisplay = if (order.followUpNotes.isNotBlank()) "Note: ${order.followUpNotes}" else "",
                    noteTextColor = noteColor,
                    hasMaterialsCost = hasMatCost,
                    materialsLabel = matLabel,
                    materialsFormatted = formatInr(totals.materialsCost),
                    materialsBgColor = if (hasMatCost) matWarmBg else surfaceVariantColor,
                    materialsTextColor = if (hasMatCost) WorkshopOrangeAccent else mutedColor,
                    dividerColor = outlineVariantColor,
                    onSurfaceColor = surfaceColor,
                    onSurfaceVariantColor = mutedColor,
                    totalAnnotated = totalAnnotated,
                    paidAnnotated = paidAnnotated,
                    dueAnnotated = dueAnnotated,
                    markPaidLabels = if (showMarkPaid) {
                        PaymentMode.options.map { mode -> mode to "Mark Paid via $mode ($dueFormatted)" }
                    } else {
                        emptyList()
                    },
                    whatsAppMessage = whatsAppMessage
                )
            }

            return OrdersFeedUiState.Success(
                allOrdersCount = allOrders.size,
                dashboardMetrics = WorkshopDashboardStats(
                    totalOrders = allOrders.size,
                    inProgressCount = inProgressOrders,
                    pendingCount = pendingWorkOrders,
                    followUpCount = followUpOrders,
                    totalDue = totalDue,
                    totalDueFormatted = formatInr(totalDue),
                    totalMaterialsCost = totalMaterialsCost,
                    totalMaterialsCostFormatted = formatInr(totalMaterialsCost)
                ),
                selectedFilter = selectedStatusFilter,
                pinnedCount = pinnedCount,
                hiddenSearchMatchCount = hiddenSearchMatchCount,
                uiModels = uiModels
            )
        }

        fun buildMaterialCardUiModel(
            item: MaterialItem,
            isDark: Boolean
        ): MaterialCardUiModel {
            val cardSurface = if (isDark) WorkshopDarkSurface else LightSurface
            val surfaceVar = if (isDark) WorkshopDarkSurfaceElevated else LightSurfaceVariant
            val outlineVar = if (isDark) DarkOutlineVariant else LightOutlineVariant
            val primaryColor = if (isDark) WorkshopRedBright else WorkshopRed

            val sizeKind = inferMaterialSizeKind(item.name, item.category)
            val showSizes = sizeKind != MaterialSizeKind.LOCK_NO_SIZE
            val visibleDefaultSize = if (showSizes && isSizeAllowedForKind(item.sizeVariant, sizeKind)) {
                item.sizeVariant
            } else {
                ""
            }
            val allowedRates = if (!showSizes) {
                emptyList()
            } else {
                item.sizeRates.entries
                    .filter { isSizeAllowedForKind(it.key, sizeKind) }
                    .map { (sz, rt) ->
                        MaterialRateChipUi(
                            size = sz,
                            label = "$sz: ${formatInr(rt)}",
                            isDefault = sz.equals(visibleDefaultSize, ignoreCase = true)
                        )
                    }
            }
            val stockColor = when {
                item.isLowStock -> WorkshopRed
                isDark -> StatusGreenDark
                else -> StatusGreenLight
            }
            val stockBadgeBg = stockColor.copy(alpha = 0.13f).compositeOver(cardSurface)
            val stockBadgeBorder = stockColor.copy(alpha = 0.45f).compositeOver(stockBadgeBg)
            val sizeKindBg = primaryColor.copy(alpha = 0.1f).compositeOver(cardSurface)
            val defaultSizeBg = WorkshopYellow.copy(alpha = if (isDark) 0.18f else 0.35f).compositeOver(cardSurface)
            val rateDefaultBg = WorkshopYellow.copy(alpha = if (isDark) 0.22f else 0.35f).compositeOver(cardSurface)
            val rateNormalBg = surfaceVar.copy(alpha = 0.5f).compositeOver(cardSurface)
            val dividerColor = outlineVar.copy(alpha = 0.7f).compositeOver(cardSurface)

            val tintAccent = when (sizeKind) {
                MaterialSizeKind.SCREW_INCHES -> WorkshopAmber
                MaterialSizeKind.NUT_BOLT_WASHER_NO -> WorkshopOrangeAccent
                MaterialSizeKind.LOCK_NO_SIZE -> Color(0xFF42A5F5)
                MaterialSizeKind.CUSTOM -> primaryColor
            }
            val badgeBorder = if (item.isLowStock) WorkshopRed else tintAccent.copy(alpha = 0.45f).compositeOver(cardSurface)
            val badgeBg = if (item.isLowStock) {
                WorkshopRed.copy(alpha = 0.14f).compositeOver(cardSurface)
            } else {
                tintAccent.copy(alpha = 0.12f).compositeOver(cardSurface)
            }

            return MaterialCardUiModel(
                id = item.id,
                name = item.name,
                categoryLabel = item.category.ifBlank { UNCATEGORIZED_CATEGORY },
                sizeKind = sizeKind,
                showSizes = showSizes,
                visibleDefaultSize = visibleDefaultSize,
                unitRateFormatted = formatInr(item.unitRate),
                perUnitLabel = when {
                    !showSizes -> "per piece"
                    allowedRates.size > 1 -> "${allowedRates.size} sizes"
                    else -> "per unit"
                },
                allowedRates = allowedRates,
                notes = item.notes,
                isLowStock = item.isLowStock,
                stockText = "Stock: ${formatQty(item.stockQty)}",
                alertText = "Alert ≤ ${formatQty(item.lowStockThreshold)}",
                stockColor = stockColor,
                stockBadgeBg = stockBadgeBg,
                stockBadgeBorder = stockBadgeBorder,
                sizeKindBg = sizeKindBg,
                defaultSizeBg = defaultSizeBg,
                rateDefaultBg = rateDefaultBg,
                rateNormalBg = rateNormalBg,
                dividerColor = dividerColor,
                badgeBg = badgeBg,
                badgeBorder = badgeBorder
            )
        }
    }
}
