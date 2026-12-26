package com.amesingularity.misskeysharer.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.amesingularity.misskeysharer.Account
import com.amesingularity.misskeysharer.InstanceUrl
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** アカウント・認証待ち状態の永続化 */
class AccountRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.settingsDataStore

    val accountFlow: Flow<Account?> = dataStore.data.map { prefs ->
        val instance = prefs[SettingsKeys.INSTANCE] ?: return@map null
        val token = prefs[SettingsKeys.TOKEN] ?: return@map null
        Account(
            instance = InstanceUrl.normalize(instance),
            token = token,
            username = prefs[SettingsKeys.USERNAME],
            avatarUrl = prefs[SettingsKeys.AVATAR_URL],
        )
    }

    val pendingAuthFlow: Flow<Pair<String, String>?> = dataStore.data.map { prefs ->
        val instance = prefs[SettingsKeys.PENDING_INSTANCE] ?: return@map null
        val session = prefs[SettingsKeys.PENDING_SESSION] ?: return@map null
        InstanceUrl.normalize(instance) to session
    }

    suspend fun getAccount(): Account? = accountFlow.first()

    suspend fun saveAccount(instance: String, token: String, username: String?, avatarUrl: String?) {
        dataStore.edit { prefs ->
            prefs[SettingsKeys.INSTANCE] = InstanceUrl.normalize(instance)
            prefs[SettingsKeys.TOKEN] = token
            if (username == null) prefs.remove(SettingsKeys.USERNAME) else prefs[SettingsKeys.USERNAME] = username
            if (avatarUrl == null) prefs.remove(SettingsKeys.AVATAR_URL) else prefs[SettingsKeys.AVATAR_URL] = avatarUrl
            // 認証が完了したので保留状態はクリア
            prefs.remove(SettingsKeys.PENDING_INSTANCE)
            prefs.remove(SettingsKeys.PENDING_SESSION)
        }
    }

    suspend fun clearAccount() {
        dataStore.edit { prefs ->
            prefs.remove(SettingsKeys.INSTANCE)
            prefs.remove(SettingsKeys.TOKEN)
            prefs.remove(SettingsKeys.USERNAME)
            prefs.remove(SettingsKeys.AVATAR_URL)
        }
    }

    /** アバターURLのみを更新する（アバタータップ時の再取得用）。null の場合はキーを削除する */
    suspend fun updateAvatarUrl(avatarUrl: String?) {
        dataStore.edit { prefs ->
            if (avatarUrl == null) prefs.remove(SettingsKeys.AVATAR_URL) else prefs[SettingsKeys.AVATAR_URL] = avatarUrl
        }
    }

    suspend fun getPendingAuth(): Pair<String, String>? = pendingAuthFlow.first()

    suspend fun setPendingAuth(instance: String, session: String) {
        dataStore.edit { prefs ->
            prefs[SettingsKeys.PENDING_INSTANCE] = InstanceUrl.normalize(instance)
            prefs[SettingsKeys.PENDING_SESSION] = session
        }
    }

    suspend fun clearPendingAuth() {
        dataStore.edit { prefs ->
            prefs.remove(SettingsKeys.PENDING_INSTANCE)
            prefs.remove(SettingsKeys.PENDING_SESSION)
        }
    }
}
