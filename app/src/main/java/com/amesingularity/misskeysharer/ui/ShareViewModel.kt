package com.amesingularity.misskeysharer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.amesingularity.misskeysharer.Account
import com.amesingularity.misskeysharer.AppContainer
import com.amesingularity.misskeysharer.Visibility
import com.amesingularity.misskeysharer.data.AccountRepository
import com.amesingularity.misskeysharer.data.MisskeyApi
import com.amesingularity.misskeysharer.data.SettingsRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/** Misskeyノートの文字数上限（Unicodeコードポイント）。標準実装では3000文字で固定 */
const val NOTE_CHAR_LIMIT = 3000

data class ShareUiState(
    val account: Account? = null,
    val text: String = "",
    val visibility: Visibility = Visibility.HOME,
    val localOnly: Boolean = false,
    val posting: Boolean = false,
    val isLoaded: Boolean = false,
) {
    /**
     * 投稿文字数。MisskeyはUnicodeコードポイントで数える（サロゲートペアを1文字）。
     * 投稿時はtrimされるため、そのままの長さではなくtrim後の長さを返す。
     */
    val charCount: Int
        get() {
            val trimmed = text.trim()
            return trimmed.codePointCount(0, trimmed.length)
        }

    /** 文字数上限超過かどうか。超過時は投稿ボタンを無効化する */
    val isOverLimit: Boolean
        get() = charCount > NOTE_CHAR_LIMIT
}

sealed interface ShareUiEvent {
    data object PostSucceeded : ShareUiEvent
    data class ShowError(val message: String) : ShareUiEvent
}

class ShareViewModel(
    private val accountRepository: AccountRepository,
    private val settingsRepository: SettingsRepository,
    private val misskeyApi: MisskeyApi,
    initialText: String,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShareUiState(text = initialText))
    val uiState: StateFlow<ShareUiState> = _uiState.asStateFlow()

    private val _events = Channel<ShareUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    account = accountRepository.getAccount(),
                    visibility = settingsRepository.getDefaultVisibility(),
                    localOnly = settingsRepository.getDefaultLocalOnly(),
                    isLoaded = true,
                )
            }
        }
    }

    fun onTextChange(value: String) {
        _uiState.update { it.copy(text = value) }
    }

    fun onVisibilityChange(value: Visibility) {
        _uiState.update { it.copy(visibility = value) }
    }

    fun onLocalOnlyChange(value: Boolean) {
        _uiState.update { it.copy(localOnly = value) }
    }

    fun post(errorFormat: String, formatError: (Throwable) -> String) {
        val state = _uiState.value
        val account = state.account ?: return
        if (state.posting || state.text.isBlank()) return

        _uiState.update { it.copy(posting = true) }
        viewModelScope.launch {
            try {
                misskeyApi.createNote(
                    instance = account.instance,
                    token = account.token,
                    text = state.text.trim(),
                    visibility = state.visibility,
                    localOnly = state.localOnly,
                )
                _events.send(ShareUiEvent.PostSucceeded)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(posting = false) }
                _events.send(ShareUiEvent.ShowError(String.format(errorFormat, formatError(e))))
            }
        }
    }

    class Factory(
        private val container: AppContainer,
        private val initialText: String,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ShareViewModel::class.java)) {
                return ShareViewModel(
                    accountRepository = container.accountRepository,
                    settingsRepository = container.settingsRepository,
                    misskeyApi = container.misskeyApi,
                    initialText = initialText,
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
