package com.amesingularity.misskeysharer

/**
 * 共有インテントの EXTRA_TEXT / EXTRA_SUBJECT から投稿本文を解決する。
 *
 * ブラウザ共有ではタイトルが EXTRA_SUBJECT、URL が EXTRA_TEXT に入ることが
 * 多いため、両方があり本文が件名を含まない場合は件名を先頭に結合する。
 */
internal object SharedText {
    fun resolve(textExtra: String?, subjectExtra: String?): String {
        return when {
            !textExtra.isNullOrBlank() && !subjectExtra.isNullOrBlank() &&
                !textExtra.contains(subjectExtra) -> subjectExtra + "\n" + textExtra

            !textExtra.isNullOrBlank() -> textExtra
            !subjectExtra.isNullOrBlank() -> subjectExtra
            else -> ""
        }
    }
}