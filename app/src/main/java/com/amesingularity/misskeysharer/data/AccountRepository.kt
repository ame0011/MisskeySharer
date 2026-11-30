package com.amesingularity.misskeysharer.data

import android.content.Context
import com.amesingularity.misskeysharer.Account
import com.amesingularity.misskeysharer.Prefs

/** アカウント・認証待ち状態の永続化 */
class AccountRepository(context: Context) {
    private val appContext = context.applicationContext

    fun getAccount(): Account? = Prefs.account(appContext)

    fun saveAccount(instance: String, token: String, username: String?) {
        Prefs.saveAccount(appContext, instance, token, username)
    }

    fun clearAccount() {
        Prefs.clearAccount(appContext)
    }

    fun getPendingAuth(): Pair<String, String>? = Prefs.pendingAuth(appContext)

    fun setPendingAuth(instance: String, session: String) {
        Prefs.setPendingAuth(appContext, instance, session)
    }

    fun clearPendingAuth() {
        Prefs.clearPendingAuth(appContext)
    }
}
