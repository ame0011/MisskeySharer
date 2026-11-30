package com.amesingularity.misskeysharer

import java.net.Inet6Address
import java.net.InetAddress
import java.net.URL

/** MisskeyインスタンスURLの正規化・検証 */
internal object InstanceUrl {
    private val hostLabelRegex = Regex("^[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?$")

    /** "misskey.io" のような入力を "https://misskey.io" に正規化する */
    fun normalize(raw: String): String {
        var s = raw.trim()
        if (s.isEmpty()) return s
        if (!s.startsWith("http://", ignoreCase = true) &&
            !s.startsWith("https://", ignoreCase = true)
        ) {
            s = "https://$s"
        }
        return s.trimEnd('/')
    }

    /**
     * http/https 以外のスキームが付いた入力かどうかを判定する。
     * 正規化後に末尾スラッシュが除去されると "ftp://" が "https://ftp:/" になり
     * 有効なホストとして通ってしまうため、正規化前にチェックする。
     * "localhost:3000" のような host:port はコロン直後が数字なのでスキーム扱いしない。
     */
    private fun hasUnsupportedScheme(raw: String): Boolean {
        val colon = raw.indexOf(':')
        if (colon <= 0) return false
        val candidate = raw.substring(0, colon)
        if (!candidate.first().isLetter()) return false
        if (candidate.any { !it.isLetterOrDigit() && it !in "+-." }) return false
        if (colon + 1 < raw.length && raw[colon + 1].isDigit()) return false
        return !candidate.equals("http", ignoreCase = true) &&
            !candidate.equals("https", ignoreCase = true)
    }

    /** ASCII のホスト名、または IPv6 リテラルかどうかを判定する */
    private fun isValidHost(host: String): Boolean {
        if (host.isEmpty()) return false
        if (host.startsWith("[") && host.endsWith("]")) {
            val address = host.removePrefix("[").removeSuffix("]")
            // IPv6 リテラルは必ず ':' を含む。これにより [example.com] などの
            // ホスト名に対する DNS 参照をメインスレッドで行わないようにする。
            if (!address.contains(':')) return false
            return try {
                InetAddress.getByName(address) is Inet6Address
            } catch (e: Exception) {
                false
            }
        }
        return host.split('.').all { hostLabelRegex.matches(it) }
    }

    /**
     * 認証に使えるインスタンスURLかどうかを判定する。
     * スキームとホストが必要。クエリ・フラグメント・ユーザー情報は
     * APIパスを連結するときに壊れるため拒否する。
     */
    fun isValid(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        if (hasUnsupportedScheme(trimmed)) return false
        // "ftp://example.com" のような入力を "https://ftp://example.com" にしない
        if (trimmed.indexOf("://") != trimmed.lastIndexOf("://")) return false
        val normalized = normalize(trimmed)
        if (normalized.isEmpty()) return false
        if (normalized.indexOf("://") != normalized.lastIndexOf("://")) return false
        return try {
            val url = URL(normalized)
            (url.protocol.equals("http", ignoreCase = true) ||
                url.protocol.equals("https", ignoreCase = true)) &&
                isValidHost(url.host) &&
                (url.port == -1 || url.port in 1..65535) &&
                url.query == null &&
                url.ref == null &&
                url.userInfo == null
        } catch (e: Exception) {
            false
        }
    }
}
