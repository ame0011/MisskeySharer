package com.amesingularity.misskeysharer

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** MisskeyClient のHTTP実行経路テスト（MockWebServer） */
@RunWith(RobolectricTestRunner::class)
class MisskeyClientHttpTest {

    private lateinit var server: MockWebServer
    private lateinit var originalClient: OkHttpClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        originalClient = MisskeyClient.http
        MisskeyClient.http = OkHttpClient.Builder().build()
    }

    @After
    fun tearDown() {
        MisskeyClient.http = originalClient
        server.close()
    }

    private fun instanceUrl(): String = server.url("/").toString().trimEnd('/')

    @Test
    fun checkMiAuth_returnsTokenUsernameAndAvatar() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"ok":true,"token":"tk-1","user":{"username":"alice","avatarUrl":"https://example.com/a.png"}}""")
                .build()
        )

        val result = MisskeyClient.checkMiAuth(instanceUrl(), "session-1")

        assertEquals("tk-1", result.token)
        assertEquals("alice", result.username)
        assertEquals("https://example.com/a.png", result.avatarUrl)
        val request = server.takeRequest()
        assertEquals("/api/miauth/session-1/check", request.url.encodedPath)
        assertEquals("POST", request.method)
    }

    @Test
    fun checkMiAuth_throwsNotAuthorizedWhenPending() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"ok":false}""")
                .build()
        )

        try {
            MisskeyClient.checkMiAuth(instanceUrl(), "session-1")
            fail("NotAuthorizedException expected")
        } catch (e: NotAuthorizedException) {
            // expected
        }
    }

    @Test
    fun checkMiAuth_throwsNoSuchSessionOn404() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(404)
                .body("""{"error":{"code":"NO_SUCH_SESSION","message":"No such session"}}""")
                .build()
        )

        try {
            MisskeyClient.checkMiAuth(instanceUrl(), "session-1")
            fail("NoSuchSessionException expected")
        } catch (e: NoSuchSessionException) {
            assertEquals("No such session", e.message)
        }
    }

    @Test
    fun checkMiAuth_wrapsNetworkFailure() = runBlocking {
        server.close() // 接続失敗を発生させる

        try {
            MisskeyClient.checkMiAuth(instanceUrl(), "session-1")
            fail("NetworkErrorException expected")
        } catch (e: NetworkErrorException) {
            assertTrue(e.cause is Exception)
        }
    }

    @Test
    fun fetchAvatarUrl_postsTokenAndReturnsAvatar() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"id":"abc","username":"alice","avatarUrl":"https://example.com/a.png"}""")
                .build()
        )

        val result = MisskeyClient.fetchAvatarUrl(instanceUrl(), "token-1")

        assertEquals("https://example.com/a.png", result)
        val request = server.takeRequest()
        assertEquals("/api/i", request.url.encodedPath)
        assertEquals("POST", request.method)
        assertTrue(request.body?.utf8().orEmpty().contains("\"i\":\"token-1\""))
    }

    @Test
    fun fetchAvatarUrl_returnsNullWhenServerOmitsAvatar() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"id":"abc","username":"alice"}""")
                .build()
        )

        assertEquals(null, MisskeyClient.fetchAvatarUrl(instanceUrl(), "token-1"))
    }

    @Test
    fun fetchAvatarUrl_throwsMisskeyExceptionOnApiError() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(401)
                .body("""{"error":{"message":"Invalid token"}}""")
                .build()
        )

        try {
            MisskeyClient.fetchAvatarUrl(instanceUrl(), "token-1")
            fail("MisskeyException expected")
        } catch (e: MisskeyException) {
            assertEquals("Invalid token", e.message)
            assertTrue(e !is NetworkErrorException)
        }
    }

    @Test
    fun fetchAvatarUrl_throwsPermissionDeniedOnAppPermissionError() = runBlocking {
        // 旧バージョン連携のトークン（read:account なし）で /api/i を呼んだときのレスポンス
        server.enqueue(
            MockResponse.Builder()
                .code(403)
                .body("""{"error":{"code":"PERMISSION_DENIED","message":"Your app does not have the necessary permissions to use this endpoint.","kind":"permission"}}""")
                .build()
        )

        try {
            MisskeyClient.fetchAvatarUrl(instanceUrl(), "token-1")
            fail("PermissionDeniedException expected")
        } catch (e: PermissionDeniedException) {
            assertEquals("Your app does not have the necessary permissions to use this endpoint.", e.message)
        }
    }

    @Test
    fun createNote_postsPayloadAndAcceptsSuccess() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("not-json-success-body")
                .build()
        )

        MisskeyClient.createNote(
            instance = instanceUrl(),
            token = "token-1",
            text = "hello",
            visibility = Visibility.HOME,
            localOnly = true
        )

        val request = server.takeRequest()
        assertEquals("/api/notes/create", request.url.encodedPath)
        val body = request.body?.utf8().orEmpty()
        assertTrue(body.contains("\"i\":\"token-1\""))
        assertTrue(body.contains("\"text\":\"hello\""))
        assertTrue(body.contains("\"visibility\":\"home\""))
        assertTrue(body.contains("\"localOnly\":true"))
    }

    @Test
    fun createNote_throwsMisskeyExceptionOnApiError() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(400)
                .body("""{"error":{"message":"Character count exceeded"}}""")
                .build()
        )

        try {
            MisskeyClient.createNote(instanceUrl(), "token-1", "hello", Visibility.HOME, false)
            fail("MisskeyException expected")
        } catch (e: MisskeyException) {
            assertEquals("Character count exceeded", e.message)
            assertTrue(e !is NetworkErrorException)
        }
    }

    @Test
    fun createNote_wrapsNetworkFailure() = runBlocking {
        server.close()

        try {
            MisskeyClient.createNote(instanceUrl(), "token-1", "hello", Visibility.HOME, false)
            fail("NetworkErrorException expected")
        } catch (e: NetworkErrorException) {
            assertTrue(e.cause is Exception)
        }
    }
}
