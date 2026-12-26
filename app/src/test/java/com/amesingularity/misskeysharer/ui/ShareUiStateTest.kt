package com.amesingularity.misskeysharer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** ShareUiState の文字数カウントと上限超過判定の単体テスト */
class ShareUiStateTest {

    @Test
    fun charCountCountsCodePoints() {
        // サロゲートペア（絵文字等）は1文字として数える
        assertEquals(1, ShareUiState(text = "🎉").charCount)
        assertEquals(3, ShareUiState(text = "あいう").charCount)
    }

    @Test
    fun charCountTrimsText() {
        // 投稿時はtrimされるため、trim後の長さを返す
        assertEquals(2, ShareUiState(text = "  あい  ").charCount)
    }

    @Test
    fun emptyTextHasZeroChars() {
        assertEquals(0, ShareUiState().charCount)
        assertFalse(ShareUiState().isOverLimit)
    }

    @Test
    fun isNotOverLimitAtExactLimit() {
        // 上限ちょうどは許可される
        val exact = "あ".repeat(NOTE_CHAR_LIMIT)
        assertEquals(NOTE_CHAR_LIMIT, ShareUiState(text = exact).charCount)
        assertFalse(ShareUiState(text = exact).isOverLimit)
    }

    @Test
    fun isOverLimitWhenExceedingCharLimit() {
        val over = "あ".repeat(NOTE_CHAR_LIMIT + 1)
        assertTrue(ShareUiState(text = over).isOverLimit)
    }
}