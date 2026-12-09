package com.amesingularity.misskeysharer

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.amesingularity.misskeysharer.ui.AppTheme
import com.amesingularity.misskeysharer.ui.ShareScreen

/**
 * 他アプリからの共有 (ACTION_SEND, text/plain) を受け取り、
 * 確認画面を経由してMisskeyに投稿するアクティビティ。
 */
class ShareActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // システムバーを透明にし、ライト/ダークテーマに応じてアイコン色を自動調整する
        enableEdgeToEdge()

        val textExtra = intent?.getStringExtra(Intent.EXTRA_TEXT)
        val subjectExtra = intent?.getStringExtra(Intent.EXTRA_SUBJECT)
        val sharedText = SharedText.resolve(textExtra, subjectExtra)

        setContent {
            AppTheme {
                ShareScreen(initialText = sharedText, onFinish = { finish() })
            }
        }
    }
}
