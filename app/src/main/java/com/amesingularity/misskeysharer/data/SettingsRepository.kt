package com.amesingularity.misskeysharer.data

import android.content.Context
import com.amesingularity.misskeysharer.Prefs
import com.amesingularity.misskeysharer.Visibility

/** ユーザー設定の永続化 */
class SettingsRepository(context: Context) {
    private val appContext = context.applicationContext

    fun defaultVisibility(): Visibility = Prefs.defaultVisibility(appContext)

    fun setDefaultVisibility(value: Visibility) {
        Prefs.setDefaultVisibility(appContext, value)
    }

    fun defaultLocalOnly(): Boolean = Prefs.defaultLocalOnly(appContext)

    fun setDefaultLocalOnly(value: Boolean) {
        Prefs.setDefaultLocalOnly(appContext, value)
    }

    fun pureBlackMode(): Boolean = Prefs.pureBlackMode(appContext)

    fun setPureBlackMode(value: Boolean) {
        Prefs.setPureBlackMode(appContext, value)
    }

    fun registerPureBlackModeListener(onChange: () -> Unit): () -> Unit =
        Prefs.registerPureBlackModeListener(appContext, onChange)
}
