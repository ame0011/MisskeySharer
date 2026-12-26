package com.amesingularity.misskeysharer

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * MisskeyClient.parseAvatarUrlResponse の単体テスト。
 * Android の org.json.JSONObject を使うため Robolectric 環境で実行する。
 */
@RunWith(RobolectricTestRunner::class)
class ParseAvatarUrlResponseTest {

    @Test
    fun avatarUrlIsExtractedFromUserObject() {
        // /api/i のレスポンスは User オブジェクトそのもので、avatarUrl はトップレベルフィールド
        val body = """{"id":"abc","username":"alice","avatarUrl":"https://example.com/a.png"}"""
        assertEquals("https://example.com/a.png", MisskeyClient.parseAvatarUrlResponse(200, body))
    }

    @Test
    fun avatarUrlIsNullWhenServerOmitsIt() {
        // サーバーが avatarUrl を返さない場合（アバター未設定）は null
        val body = """{"id":"abc","username":"alice"}"""
        assertEquals(null, MisskeyClient.parseAvatarUrlResponse(200, body))
    }

    @Test
    fun invalidTokenOn401ThrowsMisskeyException() {
        val body = """{"error":{"code":"INVALID_TOKEN","message":"Invalid token"}}"""
        val e = assertThrows(MisskeyException::class.java) {
            MisskeyClient.parseAvatarUrlResponse(401, body)
        }
        assertEquals("Invalid token", e.message)
    }

    @Test
    fun nonJsonBodyOn200IsNetworkError() {
        assertThrows(NetworkErrorException::class.java) {
            MisskeyClient.parseAvatarUrlResponse(200, "<html>gateway page</html>")
        }
    }

    @Test
    fun serverErrorWithoutJsonFallsBackToHttpCode() {
        val e = assertThrows(MisskeyException::class.java) {
            MisskeyClient.parseAvatarUrlResponse(502, "<html>Bad Gateway</html>")
        }
        assertEquals("HTTP 502", e.message)
    }
}