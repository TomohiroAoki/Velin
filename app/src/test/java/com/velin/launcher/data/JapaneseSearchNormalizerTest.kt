package com.velin.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JapaneseSearchNormalizerTest {

    @Test
    fun `matches katakana app label with hiragana query`() {
        val target = JapaneseSearchNormalizer.buildSearchTarget("カメラ", null)
        assertTrue(JapaneseSearchNormalizer.matches(target, "かめら"))
        assertTrue(JapaneseSearchNormalizer.matches(target, "カメ"))
        assertFalse(JapaneseSearchNormalizer.matches(target, "めーる"))
    }

    @Test
    fun `matches case-insensitive and full-width alphanumeric queries`() {
        val target = JapaneseSearchNormalizer.buildSearchTarget("Google Chrome", null)
        assertTrue(JapaneseSearchNormalizer.matches(target, "chrome"))
        assertTrue(JapaneseSearchNormalizer.matches(target, "ＣＨＲ"))
        assertTrue(JapaneseSearchNormalizer.matches(target, "googlechrome"))
    }

    @Test
    fun `matches both custom label and original label`() {
        val target = JapaneseSearchNormalizer.buildSearchTarget("Google Chrome", "読書ブラウザ")
        assertTrue(JapaneseSearchNormalizer.matches(target, "読書"))
        assertTrue(JapaneseSearchNormalizer.matches(target, "ぶらうざ"))
        assertTrue(JapaneseSearchNormalizer.matches(target, "chrome"))
    }

    @Test
    fun `extracts expected index headings for Japanese and English labels`() {
        assertEquals("か", JapaneseSearchNormalizer.extractIndexHeading("カメラ"))
        assertEquals("か", JapaneseSearchNormalizer.extractIndexHeading("ギャラリー"))
        assertEquals("は", JapaneseSearchNormalizer.extractIndexHeading("ブラウザ"))
        assertEquals("あ", JapaneseSearchNormalizer.extractIndexHeading("アラーム"))
        assertEquals("ま", JapaneseSearchNormalizer.extractIndexHeading("マップ"))
        assertEquals("C", JapaneseSearchNormalizer.extractIndexHeading("Chrome"))
        assertEquals("漢", JapaneseSearchNormalizer.extractIndexHeading("設定"))
        assertEquals("漢", JapaneseSearchNormalizer.extractIndexHeading("電話"))
        assertEquals("#", JapaneseSearchNormalizer.extractIndexHeading("1Password"))
    }
}
