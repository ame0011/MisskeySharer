package com.amesingularity.misskeysharer.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

internal const val SETTINGS_DATASTORE_NAME = "misskey_sharer_settings"

internal object SettingsKeys {
    val INSTANCE = stringPreferencesKey("instance")
    val TOKEN = stringPreferencesKey("token")
    val USERNAME = stringPreferencesKey("username")
    val AVATAR_URL = stringPreferencesKey("avatar_url")
    val PENDING_INSTANCE = stringPreferencesKey("pending_instance")
    val PENDING_SESSION = stringPreferencesKey("pending_session")
    val DEFAULT_VISIBILITY = stringPreferencesKey("default_visibility")
    val DEFAULT_LOCAL_ONLY = booleanPreferencesKey("default_local_only")
    val PURE_BLACK_MODE = booleanPreferencesKey("pure_black_mode")
}

private const val LEGACY_PREFS_FILE = "misskey_sharer_prefs"

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = SETTINGS_DATASTORE_NAME,
    produceMigrations = { context ->
        listOf(SharedPreferencesMigration(context, LEGACY_PREFS_FILE))
    }
)
