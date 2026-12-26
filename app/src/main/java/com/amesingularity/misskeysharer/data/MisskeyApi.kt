package com.amesingularity.misskeysharer.data

import com.amesingularity.misskeysharer.MiAuthResult
import com.amesingularity.misskeysharer.Visibility

/** Misskey連携API */
interface MisskeyApi {
    fun miAuthUrl(instance: String, session: String): String

    suspend fun checkMiAuth(instance: String, session: String): MiAuthResult

    /**
     * `/api/i` から現在のアカウントのプロフィール画像URLを取得する。
     * 旧バージョン連携など avatarUrl を保存していないアカウントの再取得に使う。
     * サーバーが avatarUrl を返さない場合は null。失敗時は MisskeyException。
     */
    suspend fun fetchAvatarUrl(instance: String, token: String): String?

    suspend fun createNote(
        instance: String,
        token: String,
        text: String,
        visibility: Visibility,
        localOnly: Boolean
    )
}
