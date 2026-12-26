package com.amesingularity.misskeysharer.data

import com.amesingularity.misskeysharer.MiAuthResult
import com.amesingularity.misskeysharer.NoSuchSessionException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.cancellation.CancellationException

sealed interface MiAuthCheckResult {
    data class Success(val result: MiAuthResult) : MiAuthCheckResult
    data object AlreadyProcessing : MiAuthCheckResult
}

/** MiAuth認証確認の調整と永続化 */
class AuthRepository(
    private val accountRepository: AccountRepository,
    private val misskeyApi: MisskeyApi,
) {
    private val mutex = Mutex()
    private var processingSession: String? = null

    /**
     * MiAuthセッションを確認し、成功時はアカウントを保存する。
     * 同一セッションの確認が進行中の場合は [MiAuthCheckResult.AlreadyProcessing] を返す。
     */
    suspend fun completeMiAuth(instance: String, session: String): MiAuthCheckResult {
        val shouldProcess = mutex.withLock {
            if (processingSession == session) {
                false
            } else {
                processingSession = session
                true
            }
        }
        if (!shouldProcess) return MiAuthCheckResult.AlreadyProcessing

        try {
            val result = misskeyApi.checkMiAuth(instance, session)
            accountRepository.saveAccount(instance, result.token, result.username, result.avatarUrl)
            return MiAuthCheckResult.Success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoSuchSessionException) {
            accountRepository.clearPendingAuth()
            throw e
        } finally {
            mutex.withLock {
                if (processingSession == session) processingSession = null
            }
        }
    }
}
