package com.amesingularity.misskeysharer

/** 連携済みのMisskeyアカウント情報 */
data class Account(
    val instance: String,
    val token: String,
    val username: String?,
    /** プロフィール画像のURL。MiAuth checkレスポンスのuser.avatarUrl。旧バージョン連携ではnull */
    val avatarUrl: String? = null,
)