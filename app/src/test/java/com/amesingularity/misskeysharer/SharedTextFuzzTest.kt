package com.amesingularity.misskeysharer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ファジングテスト: SharedText.resolve による共有インテント (EXTRA_TEXT / EXTRA_SUBJECT)
 * から投稿本文の解決。
 *
 * 純粋関数のため Robolectric なしで実行する (SharedTextTest / UrlFuzzTest と同じ)。
 * 検証するのは「共有された本文が欠損しない」「本文が URL のときだけ件名を結合する」
 * 「空白のみの入力では何も生まない」という不変条件。
 *
 * シードは固定しており、失敗時にシード・反復番号・入力を印字するので再現可能。
 */
class SharedTextFuzzTest {

    /** resolve は例外を投げず、共有された本文を欠損・変形・複製しない */
    @Test
    fun resolveNeverThrowsAndPreservesSharedText() {
        val seed = 2026112415L
        FuzzGenerators.forEachFuzz(seed, FuzzGenerators.ITERATIONS) { rng, i ->
            val textExtra = FuzzGenerators.randomTextExtra(rng)
            val subjectExtra = FuzzGenerators.randomSubjectExtra(rng)
            val ctx = context(seed, i, textExtra, subjectExtra)
            val result = try {
                SharedText.resolve(textExtra, subjectExtra)
            } catch (e: Throwable) {
                throw AssertionError("resolve が例外を投げた ($ctx): ${e::class.java.name}: ${e.message}", e)
            }
            val textLength = textExtra?.length ?: 0
            val subjectLength = subjectExtra?.length ?: 0

            // 本文が渡ってきた場合、その本文は結果にそのまま残っていなければならない
            if (!textExtra.isNullOrBlank()) {
                assertTrue("共有された本文が欠損した ($ctx)", result.contains(textExtra))
            }
            // 本文が空白のみなら件名がそのまま本文になる
            if (textExtra.isNullOrBlank() && !subjectExtra.isNullOrBlank()) {
                assertEquals("本文が空白のときの結果が件名と違う ($ctx)", subjectExtra, result)
            }
            // 両方が空白のときだけ結果も空白
            assertEquals(
                "空白判定と結果の空白判定が一致しない ($ctx)",
                textExtra.isNullOrBlank() && subjectExtra.isNullOrBlank(),
                result.isBlank(),
            )
            // 結合で本文が複製されず、入力の合計長を超えて膨張しない
            assertTrue(
                "結果が入力より長い ($ctx length=${result.length})",
                result.length <= textLength + subjectLength + 1,
            )
        }
    }

    /** 本文が URL のときだけ EXTRA_SUBJECT を先頭に結合する */
    @Test
    fun joinsSubjectOnlyForUrlText() {
        val seed = 2026112416L
        FuzzGenerators.forEachFuzz(seed, FuzzGenerators.ITERATIONS) { rng, i ->
            val textExtra = FuzzGenerators.randomTextExtra(rng)
            val subjectExtra = FuzzGenerators.randomSubjectExtra(rng)
            val ctx = context(seed, i, textExtra, subjectExtra)
            val result = SharedText.resolve(textExtra, subjectExtra)

            if (textExtra.isNullOrBlank()) return@forEachFuzz
            val joinable = !subjectExtra.isNullOrBlank() &&
                isUrlLike(textExtra) &&
                !textExtra.contains(subjectExtra)
            if (joinable) {
                assertEquals("本文が URL のときの結合結果が違う ($ctx)", subjectExtra + "\n" + textExtra, result)
                assertTrue("結合で URL 側が切り詰められた ($ctx)", result.endsWith(textExtra))
            } else {
                // URL でない本文には件名（ページタイトルや「共有方法」等のラベル）を混入させない
                assertEquals("本文が URL でないのに件名が混入した ($ctx)", textExtra, result)
            }
        }
    }

    /** resolve は純関数であり、解決済みテキストをもう一度通しても変わらない */
    @Test
    fun resolvedTextIsStable() {
        val seed = 2026112417L
        FuzzGenerators.forEachFuzz(seed, FuzzGenerators.ITERATIONS) { rng, i ->
            val textExtra = FuzzGenerators.randomTextExtra(rng)
            val subjectExtra = FuzzGenerators.randomSubjectExtra(rng)
            val ctx = context(seed, i, textExtra, subjectExtra)
            val result = SharedText.resolve(textExtra, subjectExtra)
            assertEquals("resolve が決定的でない ($ctx)", result, SharedText.resolve(textExtra, subjectExtra))
            assertEquals("解決済みテキストの再通過で結果が変わった ($ctx)", result, SharedText.resolve(result, null))
        }
    }

    /** 共有本文解決の決定論的なエッジケースコーパス (毎回必ず実行される) */
    @Test
    fun resolveHandlesDeterministicCorpus() {
        val loneSurrogate = 0xD800.toChar().toString()
        val longText = "https://example.com/" + "a".repeat(4000)
        val cases = listOf(
            Triple(null, null, ""),
            Triple("", "  ", ""),
            Triple("   ", null, ""),
            Triple(null, "   ", ""),
            Triple(null, "タイトル", "タイトル"),
            Triple("https://example.com", "タイトル", "タイトル\nhttps://example.com"),
            Triple("https://example.com", "   ", "https://example.com"),
            // 前後の空白があっても URL と判定するが、出力は元の文字列のまま
            Triple("  https://example.com  ", "タイトル", "タイトル\n  https://example.com  "),
            // 本文がすでに件名を含んでいる場合は二重に結合しない
            Triple("タイトル\nhttps://example.com", "タイトル", "タイトル\nhttps://example.com"),
            Triple(" タイトルhttps://example.com ", "タイトル", " タイトルhttps://example.com "),
            // 1文字の件名は本文に部分一致し、結合されない（現状のヒューリスティックの限界）
            Triple("https://example.com", "e", "https://example.com"),
            Triple("http://", "h", "http://"),
            // 本文が URL を含めても本文自体が URL でなければ結合しない
            Triple("参考: https://example.com です", "共有方法", "参考: https://example.com です"),
            // 接頭辞のみの本文、および大文字小文字の異なり
            Triple("https://", "タイトル", "タイトル\nhttps://"),
            Triple("HTTPS://EXAMPLE.COM", "タイトル", "タイトル\nHTTPS://EXAMPLE.COM"),
            // 孤立サロゲートは本文・件名どちらも例外にならず、そのまま出力される
            Triple("https://example.com/$loneSurrogate", "タイトル", "タイトル\nhttps://example.com/$loneSurrogate"),
            Triple("https://example.com", "${loneSurrogate}タイトル", "${loneSurrogate}タイトル\nhttps://example.com"),
            // 件名に改行を含む場合はそのまま結合され、空行が生まれる（現状の挙動）
            Triple("https://example.com", "タイトル\n", "タイトル\n\nhttps://example.com"),
            // 絵文字のサロゲートペアは欠損せず残る
            Triple("https://example.com", "👁🍄", "👁🍄\nhttps://example.com"),
            // 長い本文でも contains のコストが問題にならない規模の入力
            Triple(longText, "タイトル", "タイトル\n$longText"),
        )
        for ((textExtra, subjectExtra, expected) in cases) {
            val ctx = "text=${FuzzGenerators.escape(textExtra?.take(120) ?: "null")} " +
                "subject=${FuzzGenerators.escape(subjectExtra?.take(120) ?: "null")}"
            val result = try {
                SharedText.resolve(textExtra, subjectExtra)
            } catch (e: Throwable) {
                throw AssertionError("resolve が例外を投げた ($ctx): ${e::class.java.name}: ${e.message}", e)
            }
            assertEquals("resolve($ctx)", expected, result)
        }
    }

    /** 本文が http/https の URL かどうかの判定（SharedText.isUrl と同じ規約） */
    private fun isUrlLike(text: String): Boolean {
        val trimmed = text.trim()
        return trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
    }

    private fun context(seed: Long, iteration: Int, text: String?, subject: String?): String =
        "seed=$seed iteration=$iteration " +
            "text=${FuzzGenerators.escape(text?.take(120) ?: "null")} " +
            "subject=${FuzzGenerators.escape(subject?.take(120) ?: "null")}"
}