package com.amesingularity.misskeysharer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.amesingularity.misskeysharer.Account
import com.amesingularity.misskeysharer.AppContainer
import com.amesingularity.misskeysharer.InstanceUrl
import com.amesingularity.misskeysharer.Visibility
import com.amesingularity.misskeysharer.data.AccountRepository
import com.amesingularity.misskeysharer.data.AuthRepository
import com.amesingularity.misskeysharer.data.MiAuthCheckResult
import com.amesingularity.misskeysharer.data.MisskeyApi
import com.amesingularity.misskeysharer.data.SettingsRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

data class MainUiState(
    val account: Account? = null,
    val pendingAuth: Pair<String, String>? = null,
    val instanceInput: String = "https://misskey.io",
    val checking: Boolean = false,
    val visibility: Visibility = Visibility.HOME,
    val localOnly: Boolean = false,
    val pureBlack: Boolean = false,
    val showClearConfirm: Boolean = false,
    val isLoaded: Boolean = false,
    /** アバターを /api/i から再取得中（アバタータップ時） */
    val refreshingAvatar: Boolean = false,
)

sealed interface MainUiEvent {
    data class ShowToast(val message: String) : MainUiEvent
    data class OpenBrowser(val url: String) : MainUiEvent
}

class MainViewModel(
    private val accountRepository: AccountRepository,
    private val settingsRepository: SettingsRepository,
    private val authRepository: AuthRepository,
    private val misskeyApi: MisskeyApi,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = Channel<MainUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val account = accountRepository.getAccount()
            _uiState.update {
                it.copy(
                    account = account,
                    pendingAuth = accountRepository.getPendingAuth(),
                    instanceInput = if (it.instanceInput == "https://misskey.io") {
                        account?.instance ?: it.instanceInput
                    } else {
                        it.instanceInput
                    },
                    visibility = settingsRepository.getDefaultVisibility(),
                    localOnly = settingsRepository.getDefaultLocalOnly(),
                    pureBlack = settingsRepository.getPureBlackMode(),
                    isLoaded = true,
                )
            }
        }
    }

    fun onInstanceInputChange(value: String) {
        _uiState.update { it.copy(instanceInput = value) }
    }

    fun onVisibilityChange(value: Visibility) {
        _uiState.update { it.copy(visibility = value) }
        viewModelScope.launch { settingsRepository.setDefaultVisibility(value) }
    }

    fun onLocalOnlyChange(value: Boolean) {
        _uiState.update { it.copy(localOnly = value) }
        viewModelScope.launch { settingsRepository.setDefaultLocalOnly(value) }
    }

    fun onPureBlackChange(value: Boolean) {
        _uiState.update { it.copy(pureBlack = value) }
        viewModelScope.launch { settingsRepository.setPureBlackMode(value) }
    }

    fun onShowClearConfirm() {
        _uiState.update { it.copy(showClearConfirm = true) }
    }

    fun onDismissClearConfirm() {
        _uiState.update { it.copy(showClearConfirm = false) }
    }

    fun onClearAccount() {
        viewModelScope.launch {
            accountRepository.clearAccount()
            _uiState.update { it.copy(account = null, showClearConfirm = false) }
        }
    }

    /**
     * アバターを `/api/i` から再取得する（アバタータップ時）。
     * 旧バージョン連携で avatarUrl を保存していないアカウントでも、再認証なしで取得できる。
     * 成功時は保存して表示を更新。サーバーにアバターが未設定の場合は [noAvatarMessage] を通知する。
     */
    fun onRefreshAvatar(errorFormat: String, noAvatarMessage: String, formatError: (Throwable) -> String) {
        val account = _uiState.value.account ?: return
        if (_uiState.value.refreshingAvatar) return
        _uiState.update { it.copy(refreshingAvatar = true) }
        viewModelScope.launch {
            try {
                val avatarUrl = misskeyApi.fetchAvatarUrl(account.instance, account.token)
                accountRepository.updateAvatarUrl(avatarUrl)
                _uiState.update { it.copy(account = it.account?.copy(avatarUrl = avatarUrl)) }
                if (avatarUrl == null) sendEvent(MainUiEvent.ShowToast(noAvatarMessage))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                sendEvent(MainUiEvent.ShowToast(String.format(errorFormat, formatError(e))))
            } finally {
                _uiState.update { it.copy(refreshingAvatar = false) }
            }
        }
    }

    fun onCancelPendingAuth() {
        viewModelScope.launch {
            accountRepository.clearPendingAuth()
            _uiState.update { it.copy(pendingAuth = null) }
        }
    }

    fun startAuth(requiredMessage: String, invalidMessage: String, browserNotFoundMessage: String) {
        val input = _uiState.value.instanceInput
        if (input.isBlank()) {
            sendEvent(MainUiEvent.ShowToast(requiredMessage))
            return
        }
        if (!InstanceUrl.isValid(input)) {
            sendEvent(MainUiEvent.ShowToast(invalidMessage))
            return
        }
        val instance = InstanceUrl.normalize(input)
        val session = UUID.randomUUID().toString()
        viewModelScope.launch {
            accountRepository.setPendingAuth(instance, session)
            _uiState.update { it.copy(pendingAuth = accountRepository.getPendingAuth()) }
            sendEvent(MainUiEvent.OpenBrowser(misskeyApi.miAuthUrl(instance, session)))
        }
    }

    fun onBrowserLaunchFailed(browserNotFoundMessage: String) {
        viewModelScope.launch {
            accountRepository.clearPendingAuth()
            _uiState.update { it.copy(pendingAuth = null) }
            sendEvent(MainUiEvent.ShowToast(browserNotFoundMessage))
        }
    }

    fun checkAuth(loggedInMessage: String, errorFormat: String, formatError: (Throwable) -> String) {
        val pending = _uiState.value.pendingAuth ?: return
        _uiState.update { it.copy(checking = true) }
        viewModelScope.launch {
            try {
                when (authRepository.completeMiAuth(pending.first, pending.second)) {
                    is MiAuthCheckResult.Success -> {
                        _uiState.update {
                            it.copy(
                                account = accountRepository.getAccount(),
                                pendingAuth = accountRepository.getPendingAuth(),
                            )
                        }
                        sendEvent(MainUiEvent.ShowToast(loggedInMessage))
                    }

                    MiAuthCheckResult.AlreadyProcessing -> Unit
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                sendEvent(MainUiEvent.ShowToast(String.format(errorFormat, formatError(e))))
            } finally {
                _uiState.update {
                    it.copy(
                        checking = false,
                        pendingAuth = accountRepository.getPendingAuth(),
                    )
                }
            }
        }
    }

    private fun sendEvent(event: MainUiEvent) {
        viewModelScope.launch { _events.send(event) }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                return MainViewModel(
                    accountRepository = container.accountRepository,
                    settingsRepository = container.settingsRepository,
                    authRepository = container.authRepository,
                    misskeyApi = container.misskeyApi,
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
