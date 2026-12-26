package com.amesingularity.misskeysharer

import android.content.Context
import com.amesingularity.misskeysharer.data.AccountRepository
import com.amesingularity.misskeysharer.data.AuthRepository
import com.amesingularity.misskeysharer.data.MisskeyApi
import com.amesingularity.misskeysharer.data.SettingsRepository

/** アプリ共通の依存を組み立てる手動DIコンテナ */
class AppContainer(context: Context) {
    val misskeyApi: MisskeyApi = MisskeyClient.default()
    val accountRepository: AccountRepository = AccountRepository(context)
    val settingsRepository: SettingsRepository = SettingsRepository(context)
    val authRepository: AuthRepository = AuthRepository(accountRepository, misskeyApi)
}
