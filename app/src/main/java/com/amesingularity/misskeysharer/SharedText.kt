package com.amesingularity.misskeysharer

/**
 * 共有インテントの EXTRA_TEXT / EXTRA_SUBJECT から投稿本文を解決する。
 *
 * ブラウザのページ共有ではタイトルが EXTRA_SUBJECT、URL が EXTRA_TEXT に入るため、
 * 本文が URL のときは件名を先頭に結合する。
 * 一方、ただの文字列の共有では EXTRA_SUBJECT にページタイトルや
 * 「共有方法」のようなダイアログのラベルが入ることがあり、本文が URL でない
 * 場合は EXTRA_SUBJECT を無視する。
 */
internal object SharedText {
    fun resolve(textExtra: String?, subjectExtra: String?): String {
        return when {
            !textExtra.isNullOrBlank() && !subjectExtra.isNullOrBlank() &&
                isUrl(textExtra) && !textExtra.contains(subjectExtra) ->
                subjectExtra + "\n" + textExtra

            !textExtra.isNullOrBlank() -> textExtra
            !subjectExtra.isNullOrBlank() -> subjectExtra
            else -> ""
        }
    }

    /** 本文が http/https の URL かどうかを判定する */
    private fun isUrl(text: String): Boolean {
        val trimmed = text.trim()
        return trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
    }
}