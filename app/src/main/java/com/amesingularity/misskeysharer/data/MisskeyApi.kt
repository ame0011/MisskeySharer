package com.amesingularity.misskeysharer.data

import com.amesingularity.misskeysharer.MiAuthResult
import com.amesingularity.misskeysharer.Visibility

/** Misskey連携API */
interface MisskeyApi {
    fun miAuthUrl(instance: String, session: String): String

    suspend fun checkMiAuth(instance: String, session: String): MiAuthResult

    suspend fun createNote(
        instance: String,
        token: String,
        text: String,
        visibility: Visibility,
        localOnly: Boolean
    )
}
