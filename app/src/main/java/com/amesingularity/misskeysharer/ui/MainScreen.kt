package com.amesingularity.misskeysharer.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.core.net.toUri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.amesingularity.misskeysharer.InstanceUrl
import com.amesingularity.misskeysharer.MisskeySharerApplication
import com.amesingularity.misskeysharer.NoSuchSessionException
import com.amesingularity.misskeysharer.R
import com.amesingularity.misskeysharer.errorDetailForDisplay
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(onAbout: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val container = remember(context) {
        (context.applicationContext as MisskeySharerApplication).container
    }
    val accountRepository = container.accountRepository
    val settingsRepository = container.settingsRepository
    val misskeyApi = container.misskeyApi

    var account by remember { mutableStateOf(accountRepository.getAccount()) }
    var pending by remember { mutableStateOf(accountRepository.getPendingAuth()) }
    var instanceInput by rememberSaveable {
        mutableStateOf(account?.instance ?: "https://misskey.io")
    }
    var checking by remember { mutableStateOf(false) }
    var visibility by rememberSaveable(stateSaver = visibilitySaver()) {
        mutableStateOf(settingsRepository.defaultVisibility())
    }
    var localOnly by rememberSaveable { mutableStateOf(settingsRepository.defaultLocalOnly()) }
    var pureBlack by rememberSaveable { mutableStateOf(settingsRepository.pureBlackMode()) }
    var showClearConfirm by remember { mutableStateOf(false) }

    // 通知・エラー文言は合成中に取得しておく（locale 変更時に再計算され、LocaleContext の警告を回避）
    val toastInstanceUrlRequired = stringResource(R.string.toast_instance_url_required)
    val toastInstanceUrlInvalid = stringResource(R.string.toast_instance_url_invalid)
    val toastBrowserNotFound = stringResource(R.string.toast_browser_not_found)
    val toastLoggedIn = stringResource(R.string.toast_logged_in)
    val errorAuthCheckFormat = stringResource(R.string.error_auth_check)

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun startAuth() {
        if (instanceInput.isBlank()) {
            toast(toastInstanceUrlRequired)
            return
        }
        if (!InstanceUrl.isValid(instanceInput)) {
            toast(toastInstanceUrlInvalid)
            return
        }
        val instance = InstanceUrl.normalize(instanceInput)
        val session = UUID.randomUUID().toString()
        accountRepository.setPendingAuth(instance, session)
        pending = accountRepository.getPendingAuth()
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, misskeyApi.miAuthUrl(instance, session).toUri())
            )
        } catch (e: ActivityNotFoundException) {
            accountRepository.clearPendingAuth()
            pending = null
            toast(toastBrowserNotFound)
        }
    }

    fun checkAuth() {
        val p = pending ?: return
        checking = true
        scope.launch {
            try {
                val result = misskeyApi.checkMiAuth(p.first, p.second)
                accountRepository.saveAccount(p.first, result.token, result.username)
                account = accountRepository.getAccount()
                toast(toastLoggedIn)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // 存在しないセッションは再確認しても成功しないので pending をクリアしておく
                if (e is NoSuchSessionException) accountRepository.clearPendingAuth()
                toast(String.format(errorAuthCheckFormat, errorDetailForDisplay(context, e)))
            } finally {
                checking = false
                pending = accountRepository.getPendingAuth()
            }
        }
    }

    fun togglePureBlack() {
        val next = !pureBlack
        pureBlack = next
        settingsRepository.setPureBlackMode(next)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                actions = {
                    IconButton(onClick = onAbout) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = stringResource(R.string.about_button)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                // edge-to-edgeではIMEがコンテンツの後ろに重なるため、スクロール前にIME分 padding を適用する
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ================= アカウント =================
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        stringResource(R.string.account_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    val acc = account
                    if (acc == null) {
                        Text(
                            stringResource(R.string.account_not_connected),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedTextField(
                            value = instanceInput,
                            onValueChange = { instanceInput = it },
                            label = { Text(stringResource(R.string.instance_url_label)) },
                            placeholder = { Text(stringResource(R.string.instance_url_placeholder)) },
                            singleLine = true,
                            enabled = !checking,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { startAuth() },
                            enabled = !checking && instanceInput.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.auth_button))
                        }

                        if (pending != null) {
                            Text(
                                stringResource(R.string.auth_pending_hint),
                                style = MaterialTheme.typography.bodySmall
                            )
                            OutlinedButton(
                                onClick = { checkAuth() },
                                enabled = !checking,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (checking) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(8.dp))
                                }
                                Text(stringResource(R.string.check_auth_button))
                            }
                            TextButton(
                                onClick = {
                                    accountRepository.clearPendingAuth()
                                    pending = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.cancel_auth_button))
                            }
                        }
                    } else {
                        Text(
                            accountHandle(acc.username, acc.instance),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            stringResource(R.string.account_connected),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = { showClearConfirm = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.unlink_button))
                        }
                    }
                }
            }

            // ================= 投稿のデフォルト設定 =================
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        stringResource(R.string.defaults_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(16.dp)
                    )

                    Text(
                        stringResource(R.string.visibility_label), style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp, start = 16.dp, end = 16.dp)
                    )

                    VisibilitySegmentedRow(
                        selected = visibility,
                        onSelected = { value ->
                            visibility = value
                            settingsRepository.setDefaultVisibility(value)
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )

                    LocalOnlyToggleRow(
                        checked = localOnly,
                        onCheckedChange = { next ->
                            localOnly = next
                            settingsRepository.setDefaultLocalOnly(next)
                        }
                    )
                }
            }

            // ================= 使い方 =================
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        stringResource(R.string.howto_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        stringResource(R.string.howto_step1),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        stringResource(R.string.howto_step2),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        stringResource(R.string.howto_step3),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // ================= 外観 =================
            Text(
                stringResource(R.string.appearance_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(16.dp)
            )
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = { togglePureBlack() })
                            .semantics(mergeDescendants = true) {}
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.pure_black_label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Switch(
                            checked = pureBlack,
                            onCheckedChange = { togglePureBlack() },
                            thumbContent = {
                                Icon(
                                    imageVector = if (pureBlack) Icons.Filled.Check else Icons.Filled.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.unlink_dialog_title)) },
            text = { Text(stringResource(R.string.unlink_dialog_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        accountRepository.clearAccount()
                        account = null
                        showClearConfirm = false
                    }
                ) {
                    Text(
                        stringResource(R.string.unlink_confirm),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
