package com.amesingularity.misskeysharer

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.amesingularity.misskeysharer.data.MisskeyApi
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

/** Misskey API由来のエラー。message はサーバー由来の文言であり、表示時は原文をそのまま使う。 */
open class MisskeyException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** MiAuthセッションがまだ承認されていない（表示文言はUI側で R.string.error_not_authorized から選択する） */
class NotAuthorizedException : MisskeyException("not authorized")

/** MiAuthセッションが存在しない（未登録 or 取り消し済み）。表示時はサーバーからのメッセージをそのまま使う。 */
class NoSuchSessionException(message: String) : MisskeyException(message)

/**
 * エンドポイントに必要な権限がトークンにない（Misskeyの error.code が PERMISSION_DENIED）。
 * 旧バージョン連携で発行されたトークンは read:account を持たないため、
 * UI側では再認証を促す専用文言を表示する。message はサーバー由来の原文。
 */
class PermissionDeniedException(message: String) : MisskeyException(message)

/** 通信の失敗。detail は技術的な原因の原文（英語等）であり、表示文言はUI側で R.string.error_network から選択する。 */
class NetworkErrorException(val detail: String?, cause: Throwable? = null) :
    MisskeyException(detail ?: "network error", cause)

/** MiAuth check の結果 */
data class MiAuthResult(
    val token: String,
    val username: String?,
    /** プロフィール画像のURL。表示用。サーバーが返さない場合はnull */
    val avatarUrl: String? = null,
)

/** Misskey API クライアント (MiAuth確認 / ノート作成)。OkHttpClientはコンストラクタで注入する。 */
class MisskeyClient(private val http: OkHttpClient) : MisskeyApi {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /** URL組み立てはインスタンス状態に依存しないため、companion の同名の純粋関数に委譲する */
    override fun miAuthUrl(instance: String, session: String): String =
        Companion.miAuthUrl(instance, session)

    /**
     * MiAuthセッションの承認状況を確認し、アクセストークンを返す。
     * 
     * - 未承認 -> NotAuthorizedException
     * - セッションが存在しない -> NoSuchSessionException
     * - 通信に失敗した場合 -> NetworkErrorException
     */
    override suspend fun checkMiAuth(instance: String, session: String): MiAuthResult =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$instance/api/miauth/$session/check")
                .post("{}".toRequestBody(jsonMediaType))
                .build()

            try {
                http.newCall(request).execute().use { response ->
                    parseCheckResponse(response.code, response.body.string())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: MisskeyException) {
                throw e
            } catch (e: Exception) {
                throw NetworkErrorException(e.message, e)
            }
        }

    /**
     * `/api/i` で現在のアカウントのプロフィール画像URLを取得する。
     * 失敗時は MisskeyException（トークン無効・サーバー障害など）。
     */
    override suspend fun fetchAvatarUrl(instance: String, token: String): String? =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply { put("i", token) }
            val request = Request.Builder()
                .url("$instance/api/i")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            try {
                http.newCall(request).execute().use { response ->
                    parseAvatarUrlResponse(response.code, response.body.string())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: MisskeyException) {
                throw e
            } catch (e: Exception) {
                throw NetworkErrorException(e.message, e)
            }
        }

    /**
     * /api/notes/create でノートを投稿する。
     * 失敗時は MisskeyException。
     *
     * 成功レスポンスのボディは利用しないためパースしない。
     * ここでパース失敗を例外にすると、サーバー側で投稿済みなのに失敗と表示され、
     * 再投稿による重複の原因になる。
     */
    override suspend fun createNote(
        instance: String,
        token: String,
        text: String,
        visibility: Visibility,
        localOnly: Boolean
    ) = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("i", token)
            put("text", text)
            put("visibility", visibility.value)
            if (localOnly) put("localOnly", true)
        }

        val request = Request.Builder()
            .url("$instance/api/notes/create")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        try {
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val body = response.body.string()
                    throw MisskeyException(parseApiError(body, response.code))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: MisskeyException) {
            throw e
        } catch (e: Exception) {
            throw NetworkErrorException(e.message, e)
        }
    }

    companion object {
        private const val APP_NAME = "Misskey Sharer"
        private const val CALLBACK_URL = "misskeysharer://miauth"

        /** 本番のタイムアウト設定でクライアントを生成する */
        fun default(): MisskeyClient = MisskeyClient(
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .build()
        )

        /**
         * MiAuth認証ページのURLを組み立てる。
         * ブラウザで「許可する」を押すと misskeysharer://miauth に
         * ?session=<uuid>&instance=<instance> 付きでリダイレクトされる。
         *
         * 権限は write:notes（ノート投稿）に加え read:account（アカウント情報閲覧）を要求する。
         * read:account は /api/i からのアバター再取得に必要。permission は逗号区切り。
         */
        fun miAuthUrl(instance: String, session: String): String {
            val instanceEncoded = URLEncoder.encode(instance, "UTF-8")
            val callback = URLEncoder.encode("$CALLBACK_URL?instance=$instanceEncoded", "UTF-8")
            val name = URLEncoder.encode(APP_NAME, "UTF-8")
            return "$instance/miauth/$session?name=$name&permission=write:notes,read:account&callback=$callback"
        }

        /**
         * `/api/miauth/<session>/check` のステータスコードとボディから結果を判定する。
         * 「まだ承認されていない」は 2xx かつ ok=false の場合のみとし、
         * セッション未登録（404 または error.code が NO_SUCH_SESSION）と
         * サーバー障害・通信異常は別の例外として区別する。
         */
        internal fun parseCheckResponse(code: Int, body: String): MiAuthResult {
            val json = try {
                JSONObject(body)
            } catch (e: Throwable) {
                // JSONException はもちろん、深層ネストJSONによる StackOverflowError も
                // 「JSONでない」として通信異常・HTTPコード扱いに落とすため Throwable を捕捉する
                null
            }

            if (code !in 200..299) {
                val errorCode = json?.optJSONObject("error")?.optString("code")
                val message = parseApiError(body, code)
                if (code == 404 || errorCode == "NO_SUCH_SESSION") {
                    throw NoSuchSessionException(message)
                }
                throw MisskeyException(message)
            }

            // 2xx なのに JSON でないのはプロキシ等の通信異常とみなす
            if (json == null) throw NetworkErrorException("invalid response")

            val token = json.optString("token")
            if (json.optBoolean("ok", false) && token.isNotEmpty()) {
                val user = json.optJSONObject("user")
                val username = user?.optString("username")?.takeIf { it.isNotEmpty() }
                val avatarUrl = user?.optString("avatarUrl")?.takeIf { it.isNotEmpty() }
                return MiAuthResult(token = token, username = username, avatarUrl = avatarUrl)
            }
            throw NotAuthorizedException()
        }

        /**
         * `/api/i` のステータスコードとボディから avatarUrl を判定する。
         * レスポンスは User オブジェクト（MeDetailed）そのもので、avatarUrl はトップレベルフィールド。
         * サーバーが avatarUrl を返さない場合（アバター未設定）は null。
         */
        internal fun parseAvatarUrlResponse(code: Int, body: String): String? {
            val json = try {
                JSONObject(body)
            } catch (e: Throwable) {
                // parseCheckResponse と同じく Throwable を捕捉して「JSONでない」として扱う
                null
            }

            if (code !in 200..299) {
                val errorCode = json?.optJSONObject("error")?.optString("code")
                val message = parseApiError(body, code)
                // PERMISSION_DENIED はトークンにエンドポイントに必要な権限がない場合のMisskeyのコード
                // （旧バージョン連携のトークンは read:account を持たない）。UI側で再認証を促すため
                // 専用の例外として切り出す。ROLE_PERMISSION_DENIED とは別コードなので完全一致で判定する。
                if (errorCode == "PERMISSION_DENIED") {
                    throw PermissionDeniedException(message)
                }
                throw MisskeyException(message)
            }

            // 2xx なのに JSON でないのはプロキシ等の通信異常とみなす
            if (json == null) throw NetworkErrorException("invalid response")

            return json.optString("avatarUrl").takeIf { it.isNotEmpty() }
        }

        internal fun parseApiError(body: String, code: Int): String = try {
            val error = JSONObject(body).optJSONObject("error")
            error?.optString("message")?.takeIf { it.isNotEmpty() } ?: "HTTP $code"
        } catch (e: Throwable) {
            // JSONException はもちろん、深層ネストJSONによる StackOverflowError も
            // HTTPコードにフォールバックするため Throwable を捕捉する
            "HTTP $code"
        }
    }
}
