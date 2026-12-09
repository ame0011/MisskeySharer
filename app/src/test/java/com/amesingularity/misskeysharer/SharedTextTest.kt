package com.amesingularity.misskeysharer

import org.junit.Assert.assertEquals
import org.junit.Test

/** SharedText の共有本文解決の単体テスト */
class SharedTextTest {

    @Test
    fun plainTextIgnoresSubject() {
        // ただの文字列の共有では、EXTRA_SUBJECT（ページタイトルや「共有方法」等のラベル）を挿入しない
        assertEquals("ただの文字列", SharedText.resolve("ただの文字列", "共有方法"))
    }

    @Test
    fun joinsSubjectWhenTextIsUrl() {
        // ブラウザのページ共有（本文が URL）では従来どおりタイトルを先頭に結合する
        assertEquals("タイトル\nhttps://example.com", SharedText.resolve("https://example.com", "タイトル"))
    }

    @Test
    fun doesNotDoubleJoinWhenSubjectAlreadyInText() {
        // 本文がすでに件名を含んでいる場合は二重に結合しない
        assertEquals("タイトル\nhttps://example.com", SharedText.resolve("タイトル\nhttps://example.com", "タイトル"))
    }

    @Test
    fun returnsTextWhenNoSubject() {
        assertEquals("ただの文字列", SharedText.resolve("ただの文字列", null))
        assertEquals("ただの文字列", SharedText.resolve("ただの文字列", "   "))
    }

    @Test
    fun returnsSubjectWhenNoText() {
        assertEquals("タイトル", SharedText.resolve(null, "タイトル"))
    }

    @Test
    fun returnsEmptyWhenBothBlank() {
        assertEquals("", SharedText.resolve(null, null))
        assertEquals("", SharedText.resolve("", "  "))
    }

    @Test
    fun trimsBeforeUrlCheck() {
        // URL の前後に空白があっても URL と判定して結合する（出力は元の文字列のまま）
        assertEquals("タイトル\n  https://example.com  ", SharedText.resolve("  https://example.com  ", "タイトル"))
    }

    @Test
    fun ignoresSubjectForTextMentioningUrl() {
        // 本文が URL を含めても本文自体が URL でなければ結合しない
        assertEquals("参考: https://example.com です", SharedText.resolve("参考: https://example.com です", "共有方法"))
    }
}