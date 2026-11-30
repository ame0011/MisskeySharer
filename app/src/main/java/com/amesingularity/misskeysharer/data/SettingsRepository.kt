package com.amesingularity.misskeysharer.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.amesingularity.misskeysharer.Visibility
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** ユーザー設定の永続化 */
class SettingsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.settingsDataStore

    val visibilityFlow: Flow<Visibility> = dataStore.data.map { prefs ->
        Visibility.fromStoredValue(prefs[SettingsKeys.DEFAULT_VISIBILITY])
    }

    val localOnlyFlow: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[SettingsKeys.DEFAULT_LOCAL_ONLY] ?: false
    }

    val pureBlackModeFlow: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[SettingsKeys.PURE_BLACK_MODE] ?: false
    }

    suspend fun getDefaultVisibility(): Visibility = visibilityFlow.first()

    suspend fun setDefaultVisibility(value: Visibility) {
        dataStore.edit { it[SettingsKeys.DEFAULT_VISIBILITY] = value.value }
    }

    suspend fun getDefaultLocalOnly(): Boolean = localOnlyFlow.first()

    suspend fun setDefaultLocalOnly(value: Boolean) {
        dataStore.edit { it[SettingsKeys.DEFAULT_LOCAL_ONLY] = value }
    }

    suspend fun getPureBlackMode(): Boolean = pureBlackModeFlow.first()

    suspend fun setPureBlackMode(value: Boolean) {
        dataStore.edit { it[SettingsKeys.PURE_BLACK_MODE] = value }
    }
}
