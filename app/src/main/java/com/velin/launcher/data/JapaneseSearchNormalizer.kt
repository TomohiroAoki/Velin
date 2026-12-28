package com.velin.launcher.data

import java.text.Normalizer
import java.util.Locale

/**
 * 日本語（ひらがな・カタカナ・全角半角）および英数字を正規化し、
 * 「かめら」→「カメラ」、「ch」→「Chrome」のような直感的なインクリメンタル検索を実現するユーティリティ。
 */
object JapaneseSearchNormalizer {

    /**
     * 検索比較用に文字列を正規化する。
     * - NFKC正規化（全角英数→半角、半角カナ→全角カナ）
     * - 英字の小文字化
     * - カタカナ→ひらがな統一
     * - 空白類の除去
     */
    fun normalize(text: String): String {
        if (text.isBlank()) return ""
        val nfkc = Normalizer.normalize(text, Normalizer.Form.NFKC)
            .lowercase(Locale.ROOT)
        val sb = StringBuilder(nfkc.length)
        for (ch in nfkc) {
            if (ch.isWhitespace()) continue
            // カタカナ (ァ..ヶ: U+30A1..U+30F6) を ひらがな (ぁ..ゖ: U+3041..U+3096) に変換
            val converted = if (ch in '\u30A1'..'\u30F6') {
                (ch.code - 0x60).toChar()
            } else {
                ch
            }
            sb.append(converted)
        }
        return sb.toString()
    }

    /**
     * 元のアプリ名とカスタム表示名の両方でヒットする検索インデックス文字列を生成する。
     */
    fun buildSearchTarget(originalLabel: String, customLabel: String?): String {
        val normOriginal = normalize(originalLabel)
        val normCustom = customLabel?.takeIf { it.isNotBlank() }?.let(::normalize)
        return if (normCustom != null && normCustom != normOriginal) {
            "$normCustom $normOriginal"
        } else {
            normOriginal
        }
    }

    /**
     * クエリが対象アプリの検索インデックスにマッチするか判定する。
     */
    fun matches(normalizedTarget: String, rawQuery: String): Boolean {
        val normQuery = normalize(rawQuery)
        if (normQuery.isEmpty()) return true
        return normalizedTarget.contains(normQuery)
    }

    /**
     * ドロワー（書籍の索引風リスト）の見出し文字を抽出する。
     * かな → 五十音行（あ・か・さ・た・な・は・ま・や・ら・わ）
     * 英字 → A〜Z
     * 漢字 → 漢
     * その他 → #
     */
    fun extractIndexHeading(label: String): String {
        val trimmed = label.trim()
        if (trimmed.isEmpty()) return "#"
        val normalizedFirst = Normalizer.normalize(trimmed.substring(0, 1), Normalizer.Form.NFKC)[0]
        val hira = if (normalizedFirst in '\u30A1'..'\u30F6') {
            (normalizedFirst.code - 0x60).toChar()
        } else {
            normalizedFirst
        }

        return when {
            hira in 'a'..'z' || hira in 'A'..'Z' -> hira.uppercaseChar().toString()
            hira in 'ぁ'..'お' || hira == 'ゔ' -> "あ"
            hira in 'か'..'ご' || hira == 'ゕ' || hira == 'ゖ' -> "か"
            hira in 'さ'..'ぞ' -> "さ"
            hira in 'た'..'ど' -> "た"
            hira in 'な'..'の' -> "な"
            hira in 'は'..'ぽ' -> "は"
            hira in 'ま'..'も' -> "ま"
            hira in 'ゃ'..'よ' -> "や"
            hira in 'ら'..'ろ' -> "ら"
            hira in 'ゎ'..'ん' -> "わ"
            Character.UnicodeBlock.of(hira) == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS -> "漢"
            else -> "#"
        }
    }
}
