package com.amesingularity.misskeysharer

import org.junit.Test
import org.junit.Assert.assertEquals

/** InstanceUrl の正規化・検証の単体テスト */
class InstanceUrlTest {

    @Test
    fun addsHttpsWhenSchemeMissing() {
        assertEquals("https://misskey.io", InstanceUrl.normalize("misskey.io"))
    }

    @Test
    fun keepsExistingScheme() {
        assertEquals("https://misskey.io", InstanceUrl.normalize("https://misskey.io"))
        assertEquals("http://localhost:3000", InstanceUrl.normalize("http://localhost:3000"))
    }

    @Test
    fun trimsWhitespaceAndTrailingSlash() {
        assertEquals("https://misskey.io", InstanceUrl.normalize("  https://misskey.io/  "))
    }

    @Test
    fun returnsEmptyForBlankInput() {
        assertEquals("", InstanceUrl.normalize("   "))
    }

    @Test
    fun acceptsNormalizedInstanceUrls() {
        assertEquals(true, InstanceUrl.isValid("misskey.io"))
        assertEquals(true, InstanceUrl.isValid("https://misskey.io/"))
        assertEquals(true, InstanceUrl.isValid("http://localhost:3000"))
        assertEquals(true, InstanceUrl.isValid("https://example.com/misskey"))
    }

    @Test
    fun rejectsUrlsWithoutHostOrWithExtraParts() {
        assertEquals(false, InstanceUrl.isValid(""))
        assertEquals(false, InstanceUrl.isValid("   "))
        assertEquals(false, InstanceUrl.isValid("あ"))
        assertEquals(false, InstanceUrl.isValid("https://"))
        assertEquals(false, InstanceUrl.isValid("ftp://"))
        assertEquals(false, InstanceUrl.isValid("ftp://misskey.io"))
        assertEquals(false, InstanceUrl.isValid("javascript:alert(1)"))
        assertEquals(false, InstanceUrl.isValid("https://misskey.io/?foo=bar"))
        assertEquals(false, InstanceUrl.isValid("https://misskey.io/#top"))
        assertEquals(false, InstanceUrl.isValid("https://user@misskey.io"))
    }
}
