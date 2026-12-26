package com.amesingularity.misskeysharer.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.amesingularity.misskeysharer.MisskeySharerApplication
import com.amesingularity.misskeysharer.R
import com.amesingularity.misskeysharer.errorDetailForDisplay
import io.github.hlcaptain.symbols.material.Icons
import io.github.hlcaptain.symbols.material.rounded.vectors.Check
import io.github.hlcaptain.symbols.material.rounded.vectors.Close
import io.github.hlcaptain.symbols.material.rounded.vectors.Info
import io.github.hlcaptain.symbols.material.rounded.vectors.Person
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(onAbout: () -> Unit = {}) {
    val context = LocalContext.current
    val container = remember(context) {
        (context.applicationContext as MisskeySharerApplication).container
    }
    val mainViewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(container))
    val uiState by mainViewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    // 通知・エラー文言は合成中に取得しておく（locale 変更時に再計算され、LocaleContext の警告を回避）
    val toastInstanceUrlRequired = stringResource(R.string.toast_instance_url_required)
    val toastInstanceUrlInvalid = stringResource(R.string.toast_instance_url_invalid)
    val toastBrowserNotFound = stringResource(R.string.toast_browser_not_found)
    val toastLoggedIn = stringResource(R.string.toast_logged_in)
    val errorAuthCheckFormat = stringResource(R.string.error_auth_check)
    val errorAvatarRefresh = stringResource(R.string.error_avatar_refresh)
    val errorAvatarRefreshPermission = stringResource(R.string.error_avatar_refresh_permission)
    val toastNoAvatar = stringResource(R.string.toast_no_avatar)
    val toastAvatarRefreshed = stringResource(R.string.toast_avatar_refreshed)

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(mainViewModel) {
        mainViewModel.events.collect { event ->
            when (event) {
                is MainUiEvent.ShowToast -> {
                    // 通知はSnackbarで表示する。
                    // 別コルーチンでlaunchしイベント処理をブロックしない（さもないと
                    // ブラウザ起動などがSnackbarを閉じるまで遅延してしまう）。
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(event.message)
                    }
                }

                is MainUiEvent.OpenBrowser -> {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, event.url.toUri()))
                    } catch (e: ActivityNotFoundException) {
                        mainViewModel.onBrowserLaunchFailed(toastBrowserNotFound)
                    }
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, mainViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) mainViewModel.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // アカウントカードの表示状態（AnimatedContent の遷移ターゲット）
    val accountCardState = when {
        !uiState.isLoaded -> AccountCardState.Loading
        uiState.account == null -> AccountCardState.NotLinked
        else -> AccountCardState.Linked
    }

    // MaterialTheme.motionScheme は @Composable コンテキストでのみ読み取れるため、
    // transitionSpec などの非 composable ラムダ内から参照するローカル値に保持する
    val motionScheme = MaterialTheme.motionScheme

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                actions = {
                    IconButton(onClick = onAbout) {
                        Icon(
                            imageVector = Icons.Rounded.Filled.Info,
                            contentDescription = stringResource(R.string.about_button)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                // edge-to-edgeではIMEがコンテンツの後ろに重なるため、スクロール前にIME分 padding を適用する
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // ================= アカウント =================
            SettingsSection(stringResource(R.string.account_title), index = 0) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    // ロード中 / 未連携 / 連携済みの切り替えをフェード+小幅スライドで遷移させる
                    AnimatedContent(
                        targetState = accountCardState,
                        transitionSpec = {
                            (
                                fadeIn(motionScheme.defaultEffectsSpec()) +
                                    slideInVertically(motionScheme.fastSpatialSpec()) { it / 8 }
                                ) togetherWith (
                                fadeOut(motionScheme.defaultEffectsSpec()) +
                                    slideOutVertically(motionScheme.fastSpatialSpec()) { -it / 8 }
                            )
                        },
                        label = "accountCard"
                    ) { state ->
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (state) {
                                AccountCardState.Loading -> {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                    }
                                }

                                AccountCardState.NotLinked -> {
                                    Text(
                                        stringResource(R.string.account_not_connected),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    // 「認証する」ボタンとIMEのDoneアクションで共有する
                                    val onStartAuth = {
                                        if (!uiState.checking) {
                                            mainViewModel.startAuth(
                                                requiredMessage = toastInstanceUrlRequired,
                                                invalidMessage = toastInstanceUrlInvalid,
                                                browserNotFoundMessage = toastBrowserNotFound,
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = uiState.instanceInput,
                                        onValueChange = mainViewModel::onInstanceInputChange,
                                        label = { Text(stringResource(R.string.instance_url_label)) },
                                        placeholder = { Text(stringResource(R.string.instance_url_placeholder)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Uri,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = { onStartAuth() }
                                        ),
                                        enabled = !uiState.checking,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = onStartAuth,
                                        enabled = !uiState.checking && uiState.instanceInput.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(stringResource(R.string.auth_button))
                                    }

                                    // 認証待ちブロックは展開/畳み込みアニメーションで表示・非表示にする
                                    AnimatedVisibility(
                                        visible = uiState.pendingAuth != null,
                                        enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                                            expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
                                        exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                                            shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
                                        label = "pendingAuth"
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Text(
                                                stringResource(R.string.auth_pending_hint),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            OutlinedButton(
                                                onClick = {
                                                    mainViewModel.checkAuth(
                                                        loggedInMessage = toastLoggedIn,
                                                        errorFormat = errorAuthCheckFormat,
                                                        formatError = { e -> errorDetailForDisplay(context, e) },
                                                    )
                                                },
                                                enabled = !uiState.checking,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                if (uiState.checking) {
                                                    CircularProgressIndicator(modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.size(8.dp))
                                                }
                                                Text(stringResource(R.string.check_auth_button))
                                            }
                                            TextButton(
                                                onClick = mainViewModel::onCancelPendingAuth,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(stringResource(R.string.cancel_auth_button))
                                            }
                                        }
                                    }
                                }

                                AccountCardState.Linked -> {
                                    val acc = uiState.account
                                    if (acc != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            // アバタータップで /api/i から再取得（旧バージョン連携の avatarUrl 不足を補う）
                                            AccountAvatar(
                                                avatarUrl = acc.avatarUrl,
                                                refreshing = uiState.refreshingAvatar,
                                                refreshLabel = stringResource(R.string.avatar_refresh_button),
                                                onClick = {
                                                    mainViewModel.onRefreshAvatar(
                                                        errorFormat = errorAvatarRefresh,
                                                        permissionDeniedMessage = errorAvatarRefreshPermission,
                                                        noAvatarMessage = toastNoAvatar,
                                                        refreshedMessage = toastAvatarRefreshed,
                                                        formatError = { e -> errorDetailForDisplay(context, e) },
                                                    )
                                                },
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    accountHandle(acc.username, acc.instance),
                                                    style = MaterialTheme.typography.bodyLarge
                                                )
                                                Text(
                                                    stringResource(R.string.account_connected),
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        }
                                        // 破壊的操作なので error ロールで塗る（error/onError は M3 がコントラストを保証するペア）
                                        Button(
                                            onClick = mainViewModel::onShowClearConfirm,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.error,
                                                contentColor = MaterialTheme.colorScheme.onError
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(stringResource(R.string.unlink_button))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ================= 投稿のデフォルト設定 =================
            SettingsSection(stringResource(R.string.defaults_title), index = 1) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            stringResource(R.string.visibility_label), style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 16.dp, start = 16.dp, end = 16.dp)
                        )

                        VisibilitySegmentedRow(
                            selected = uiState.visibility,
                            onSelected = mainViewModel::onVisibilityChange,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )

                        LocalOnlyToggleRow(
                            checked = uiState.localOnly,
                            onCheckedChange = mainViewModel::onLocalOnlyChange,
                        )
                    }
                }
            }

            // ================= 使い方 =================
            SettingsSection(stringResource(R.string.howto_title), index = 2) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
            }

            // ================= 外観 =================
            SettingsSection(stringResource(R.string.appearance_title), index = 3) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = { mainViewModel.onPureBlackChange(!uiState.pureBlack) })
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
                                checked = uiState.pureBlack,
                                onCheckedChange = mainViewModel::onPureBlackChange,
                                thumbContent = {
                                    Icon(
                                        imageVector = if (uiState.pureBlack) Icons.Rounded.Filled.Check else Icons.Rounded.Filled.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (uiState.showClearConfirm) {
        AlertDialog(
            onDismissRequest = mainViewModel::onDismissClearConfirm,
            title = { Text(stringResource(R.string.unlink_dialog_title)) },
            text = { Text(stringResource(R.string.unlink_dialog_text)) },
            confirmButton = {
                TextButton(onClick = mainViewModel::onClearAccount) {
                    Text(
                        stringResource(R.string.unlink_confirm),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = mainViewModel::onDismissClearConfirm) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

/**
 * 見出しとカードで構成される設定セクション。見出しはカードの左端（画面端から16dp）に揃える。
 *
 * [index] 番目のセクションとしてスタガー entrance アニメーション
 * （フェードイン＋下からスライドアップ）で表示される。
 */
@Composable
private fun SettingsSection(title: String, index: Int, content: @Composable () -> Unit) {
    val entrance = rememberEntranceAnimatable(index * Motion.STAGGER_DELAY_MS)
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.graphicsLayer {
            alpha = entrance.value
            translationY = (1f - entrance.value) * Motion.ENTRANCE_SLIDE_DP.dp.toPx()
        }
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        content()
    }
}

/**
 * アカウントアバター。URLが無い・読み込み中・失敗時は人型アイコンのプレースホルダを示す。
 * 読み込み成功時はAsyncImageがプレースホルダを覆う。
 *
 * タップで [onClick]（=/api/i からのアバター再取得）。再取得中はアバターを暗転して
 * スピナーを表示する。[refreshLabel] はTalkBack用の説明。
 */
@Composable
private fun AccountAvatar(
    avatarUrl: String?,
    refreshing: Boolean,
    refreshLabel: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .semantics { contentDescription = refreshLabel }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Filled.Person,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        if (refreshing) {
            // 再取得中であることを示すためアバターを暗転してスピナーを重ねる
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.inverseOnSurface
                )
            }
        }
    }
}

/** アカウントカードの表示状態 */
private enum class AccountCardState {
    /** アカウント情報の読み込み中 */
    Loading,

    /** 未連携（インスタンスURL入力・認証） */
    NotLinked,

    /** 連携済み */
    Linked
}
