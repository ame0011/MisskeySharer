package com.amesingularity.misskeysharer.ui

import android.content.Intent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.amesingularity.misskeysharer.MainActivity
import com.amesingularity.misskeysharer.MisskeySharerApplication
import com.amesingularity.misskeysharer.R
import com.amesingularity.misskeysharer.errorDetailForDisplay
import io.github.hlcaptain.symbols.material.Icons
import io.github.hlcaptain.symbols.material.rounded.vectors.Close
import io.github.hlcaptain.symbols.material.rounded.vectors.Send
import io.github.hlcaptain.symbols.material.rounded.vectors.Settings
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareScreen(initialText: String, onFinish: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val container = remember(context) {
        (context.applicationContext as MisskeySharerApplication).container
    }
    val shareViewModel: ShareViewModel = viewModel(
        factory = ShareViewModel.Factory(container, initialText)
    )
    val uiState by shareViewModel.uiState.collectAsState()

    // 通知・エラー文言は合成中に取得しておく（locale 変更時に再計算され、LocaleContext の警告を回避）
    val toastPosted = stringResource(R.string.toast_posted)
    val errorPostFailedFormat = stringResource(R.string.error_post_failed)

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(shareViewModel) {
        shareViewModel.events.collect { event ->
            when (event) {
                ShareUiEvent.PostSucceeded -> {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    // 成功時は直後にActivityが閉じるためSnackbarは表示されない。
                    // よって成功通知はシステムレベルのToastを使う。
                    Toast.makeText(context, toastPosted, Toast.LENGTH_SHORT).show()
                    onFinish()
                }

                is ShareUiEvent.ShowError -> {
                    // エラーはSnackbarで表示する。
                    // 別コルーチンでlaunchしイベント処理をブロックしない（さもないと
                    // エラー表示中の再投稿成功などがSnackbarを閉じるまで遅延してしまう）。
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(
                            message = event.message,
                            withDismissAction = true,
                            duration = SnackbarDuration.Long
                        )
                    }
                }
            }
        }
    }

    val acc = uiState.account
    if (uiState.isLoaded && acc == null) {
        NoAccountScreen()
        return
    }

    // MaterialTheme.motionScheme は @Composable コンテキストでのみ読み取れるため、
    // transitionSpec などの非 composable ラムダ内から参照するローカル値に保持する
    val motionScheme = MaterialTheme.motionScheme

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.share_to)) },
                actions = {
                    // 共有ターゲットとして起動される画面なので、右上に閉じる（キャンセル）ボタンを置く
                    IconButton(onClick = onFinish) {
                        Icon(
                            imageVector = Icons.Rounded.Filled.Close,
                            contentDescription = stringResource(R.string.close_button)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        // 読み込み完了時に共有フォームをフェードイン＋下からスライドアップで出現させる。
        // 初期状態（isLoaded=false）から true への変化で AnimatedContent がアニメーションする
        AnimatedContent(
            targetState = uiState.isLoaded,
            transitionSpec = {
                (
                    fadeIn(motionScheme.defaultEffectsSpec()) +
                        slideInVertically(motionScheme.defaultSpatialSpec()) { it / 10 }
                    ) togetherWith fadeOut(motionScheme.defaultEffectsSpec())
            },
            label = "shareContent"
        ) { isLoaded ->
            if (!isLoaded) {
                Box(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (acc != null) {
                BoxWithConstraints(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                ) {
                    // 横画面など高さが足りない場合はスクロール可能にし、ボタンが画面外に押し出されるのを防ぐ
                    val compactHeight = maxHeight < 480.dp
                    val scrollState = rememberScrollState()

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (compactHeight) Modifier.verticalScroll(scrollState) else Modifier)
                            // IME表示時はウィンドウを縮めず(adjustNothing)、下部要素はキーボードの下に隠れる。
                            // adjustResizeだとキーボード表示時にテキストフィールドが縮んで内容が非常に読みにくくなってしまうため。
                            .padding(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.post_destination, accountHandle(acc.username, acc.instance)),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        OutlinedTextField(
                            value = uiState.text,
                            onValueChange = shareViewModel::onTextChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (compactHeight) Modifier.heightIn(min = 120.dp)
                                    else Modifier.weight(1f)
                                )
                                .padding(horizontal = 16.dp),
                            label = { Text(stringResource(R.string.note_label)) },
                            supportingText = { if (uiState.text.isBlank()) Text(stringResource(R.string.note_required)) },
                            enabled = !uiState.posting
                        )

                        // 文字数と上限の表示。
                        // 上限接近（90%以上）で警告色、超過でerror色にする。
                        val charCount = uiState.charCount
                        Text(
                            text = pluralStringResource(R.plurals.char_count, charCount, charCount, NOTE_CHAR_LIMIT),
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                uiState.isOverLimit -> MaterialTheme.colorScheme.error
                                charCount >= NOTE_CHAR_LIMIT * 9 / 10 -> LocalWarningColor.current
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            textAlign = TextAlign.End
                        )

                        Text(
                            stringResource(R.string.visibility_label),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        VisibilitySegmentedRow(
                            selected = uiState.visibility,
                            onSelected = shareViewModel::onVisibilityChange,
                            modifier = Modifier.padding(horizontal = 16.dp),
                            enabled = !uiState.posting
                        )

                        LocalOnlyToggleRow(
                            checked = uiState.localOnly,
                            onCheckedChange = shareViewModel::onLocalOnlyChange,
                            enabled = !uiState.posting
                        )

                        // ボタン行は常時composedのままにする。投稿中にノードが置き換わると
                        // TalkBackのフォーカスが失われるため、投稿中はdisabledにして状態を伝える
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TextButton(
                                onClick = onFinish,
                                modifier = Modifier.weight(1f),
                                // 投稿中は画面を閉じない（投稿の取り消しができないため）
                                enabled = !uiState.posting
                            ) {
                                Text(stringResource(R.string.cancel))
                            }
                            Button(
                                onClick = {
                                    shareViewModel.post(
                                        errorFormat = errorPostFailedFormat,
                                        formatError = { e -> errorDetailForDisplay(context, e) },
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                // 文字数上限超過時は投稿しない（APIエラーになる前にUI側で防ぐ）
                                enabled = !uiState.posting && uiState.text.isNotBlank() && !uiState.isOverLimit,
                                contentPadding = ButtonDefaults.ButtonWithIconContentPadding
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Filled.Send,
                                    contentDescription = null
                                )
                                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                Text(stringResource(R.string.post_button))
                            }
                        }

                        // 投稿状態の表示。常時composedのTextにliveRegionを付け、
                        // 「投稿中…」への内容変化でTalkBackなどのアクセシビリティサービスにannounceさせる。
                        // 非投稿中は空文字なので視覚・聴覚への影響はない。
                        // スピナーは展開/畳み込み＋フェードで出現・消滅させる（Textの常時composedは維持する）
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedVisibility(
                                visible = uiState.posting,
                                enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                                    expandIn(MaterialTheme.motionScheme.defaultSpatialSpec()),
                                exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                                    shrinkOut(MaterialTheme.motionScheme.defaultSpatialSpec()),
                                label = "postingIndicator"
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                    Spacer(Modifier.size(8.dp))
                                }
                            }
                            Text(
                                text = if (uiState.posting) stringResource(R.string.posting) else "",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 未連携のときに表示する案内画面 */
@Composable
fun NoAccountScreen() {
    val context = LocalContext.current
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.no_account_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.no_account_body),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = {
                context.startActivity(
                    Intent(context, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                (context as? ComponentActivity)?.finish()
            }) {
                Icon(
                    imageVector = Icons.Rounded.Filled.Settings,
                    contentDescription = null
                )
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.open_settings))
            }
        }
    }
}
