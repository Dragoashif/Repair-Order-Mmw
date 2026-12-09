package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.VendorCatalogState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.workshopDataStore by preferencesDataStore(name = "workshop_prefs")

enum class ThemePreference(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(raw: String?): ThemePreference =
            entries.firstOrNull { it.key == raw } ?: SYSTEM
    }
}

class WorkshopPreferences(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val offlineModeKey = booleanPreferencesKey("offline_mode_selected")
    private val vendorCatalogKey = stringPreferencesKey("vendor_catalog_json")
    private val deletedOrderIdsKey = stringSetPreferencesKey("deleted_order_ids")
    private val pendingUploadIdsKey = stringSetPreferencesKey("pending_upload_order_ids")
    private val deletedMaterialIdsKey = stringSetPreferencesKey("deleted_material_ids")
    private val ordersTipDismissedKey = booleanPreferencesKey("orders_tip_dismissed")

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val catalogAdapter = moshi.adapter(VendorCatalogState::class.java)

    val themePreference: Flow<ThemePreference> = context.workshopDataStore.data.map { prefs ->
        ThemePreference.fromKey(prefs[themeKey])
    }

    val offlineModeSelected: Flow<Boolean> = context.workshopDataStore.data.map { prefs ->
        prefs[offlineModeKey] ?: false
    }

    val ordersTipDismissed: Flow<Boolean> = context.workshopDataStore.data.map { prefs ->
        prefs[ordersTipDismissedKey] ?: false
    }

    val vendorCatalog: Flow<VendorCatalogState> = context.workshopDataStore.data.map { prefs ->
        val raw = prefs[vendorCatalogKey]
        if (raw.isNullOrBlank()) {
            VendorCatalogState()
        } else {
            runCatching { catalogAdapter.fromJson(raw) }.getOrNull() ?: VendorCatalogState()
        }
    }

    val deletedOrderIds: Flow<Set<String>> = context.workshopDataStore.data.map { prefs ->
        prefs[deletedOrderIdsKey] ?: emptySet()
    }

    val pendingUploadIds: Flow<Set<String>> = context.workshopDataStore.data.map { prefs ->
        prefs[pendingUploadIdsKey] ?: emptySet()
    }

    val deletedMaterialIds: Flow<Set<String>> = context.workshopDataStore.data.map { prefs ->
        prefs[deletedMaterialIdsKey] ?: emptySet()
    }

    suspend fun getDeletedOrderIdsOnce(): Set<String> = deletedOrderIds.first()

    suspend fun getPendingUploadIdsOnce(): Set<String> = pendingUploadIds.first()

    suspend fun getDeletedMaterialIdsOnce(): Set<String> = deletedMaterialIds.first()

    suspend fun markOrderPendingUpload(orderId: String) {
        context.workshopDataStore.edit { prefs ->
            val currentPending = prefs[pendingUploadIdsKey] ?: emptySet()
            val currentDeleted = prefs[deletedOrderIdsKey] ?: emptySet()
            prefs[pendingUploadIdsKey] = currentPending + orderId
            prefs[deletedOrderIdsKey] = currentDeleted - orderId
        }
    }

    suspend fun clearOrderPendingUpload(orderId: String) {
        context.workshopDataStore.edit { prefs ->
            val currentPending = prefs[pendingUploadIdsKey] ?: emptySet()
            prefs[pendingUploadIdsKey] = currentPending - orderId
        }
    }

    suspend fun markOrderDeleted(orderId: String) {
        context.workshopDataStore.edit { prefs ->
            val currentDeleted = prefs[deletedOrderIdsKey] ?: emptySet()
            val currentPending = prefs[pendingUploadIdsKey] ?: emptySet()
            prefs[deletedOrderIdsKey] = currentDeleted + orderId
            prefs[pendingUploadIdsKey] = currentPending - orderId
        }
    }

    suspend fun clearOrderDeletedTombstone(orderId: String) {
        context.workshopDataStore.edit { prefs ->
            val currentDeleted = prefs[deletedOrderIdsKey] ?: emptySet()
            prefs[deletedOrderIdsKey] = currentDeleted - orderId
        }
    }

    suspend fun markMaterialDeleted(materialId: String) {
        context.workshopDataStore.edit { prefs ->
            val currentDeleted = prefs[deletedMaterialIdsKey] ?: emptySet()
            prefs[deletedMaterialIdsKey] = currentDeleted + materialId
        }
    }

    suspend fun clearMaterialDeletedTombstone(materialId: String) {
        context.workshopDataStore.edit { prefs ->
            val currentDeleted = prefs[deletedMaterialIdsKey] ?: emptySet()
            prefs[deletedMaterialIdsKey] = currentDeleted - materialId
        }
    }

    suspend fun pruneDeletedTombstones(activeRemoteIds: Set<String>) {
        // Keep tombstones across devices; cleared only explicitly on Undo or JSON Backup Restore
        if (activeRemoteIds.isEmpty()) return
    }

    suspend fun setThemePreference(pref: ThemePreference) {
        context.workshopDataStore.edit { prefs ->
            prefs[themeKey] = pref.key
        }
    }

    suspend fun setOfflineModeSelected(selected: Boolean) {
        context.workshopDataStore.edit { prefs ->
            prefs[offlineModeKey] = selected
        }
    }

    suspend fun setOrdersTipDismissed(dismissed: Boolean) {
        context.workshopDataStore.edit { prefs ->
            prefs[ordersTipDismissedKey] = dismissed
        }
    }

    suspend fun saveVendorCatalog(state: VendorCatalogState) {
        val json = catalogAdapter.toJson(state)
        context.workshopDataStore.edit { prefs ->
            prefs[vendorCatalogKey] = json
        }
    }
}

