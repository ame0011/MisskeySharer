package com.amesingularity.misskeysharer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.amesingularity.misskeysharer.R
import com.amesingularity.misskeysharer.Visibility
import io.github.hlcaptain.symbols.material.Icons
import io.github.hlcaptain.symbols.material.rounded.vectors.Check
import io.github.hlcaptain.symbols.material.rounded.vectors.Close
import io.github.hlcaptain.symbols.material.rounded.vectors.Home
import io.github.hlcaptain.symbols.material.rounded.vectors.Lock
import io.github.hlcaptain.symbols.material.rounded.vectors.Public

/** 投稿先アカウントの表示用ハンドルを組み立てる */
internal fun accountHandle(username: String?, instance: String): String =
    "@${username ?: "?"}@${instance.removePrefix("https://").removePrefix("http://")}"

internal fun visibilitySaver(): Saver<Visibility, String> =
    Saver(save = { it.value }, restore = { Visibility.fromStoredValue(it) })

/** 公開範囲の選択肢（ラベル, 値）を返す */
@Composable
internal fun visibilityOptions(): List<Pair<String, Visibility>> = listOf(
    stringResource(R.string.visibility_public) to Visibility.PUBLIC,
    stringResource(R.string.visibility_home) to Visibility.HOME,
    stringResource(R.string.visibility_followers) to Visibility.FOLLOWERS
)

/** 公開範囲を表すアイコン（公開＝地球、ホーム＝家、フォロワー＝鍵） */
internal fun visibilityIcon(visibility: Visibility): ImageVector = when (visibility) {
    Visibility.PUBLIC -> Icons.Rounded.Filled.Public
    Visibility.HOME -> Icons.Rounded.Filled.Home
    Visibility.FOLLOWERS -> Icons.Rounded.Filled.Lock
}

/** 公開範囲の選択行 */
@Composable
internal fun VisibilitySegmentedRow(
    selected: Visibility,
    onSelected: (Visibility) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val options = visibilityOptions()
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (label, value) ->
            SegmentedButton(
                selected = selected == value,
                onClick = { onSelected(value) },
                enabled = enabled,
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = options.size
                ),
                // 公開範囲を象徴するアイコンを常時表示する。
                // デフォルトの選択時チェックマークは置き換えられ、選択状態は塗りで示す。
                icon = {
                    Icon(
                        imageVector = visibilityIcon(value),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            ) {
                Text(label)
            }
        }
    }
}

/** ローカルのみ設定のトグル行 */
@Composable
internal fun LocalOnlyToggleRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                onClick = { onCheckedChange(!checked) },
                enabled = enabled
            )
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(16.dp)
        ) {
            Text(stringResource(R.string.local_only_label), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.local_only_sub),
                style = MaterialTheme.typography.bodySmall
            )
        }
        Switch(
            modifier = Modifier.padding(end = 16.dp), // これがないとスイッチが右端に寄りすぎて見栄えが悪い
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            thumbContent = {
                Icon(
                    imageVector = if (checked) Icons.Rounded.Filled.Check else Icons.Rounded.Filled.Close,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize)
                )
            }
        )
    }
}
