package com.kazumaproject.markdownhelperkeyboard.ime_service

import com.kazumaproject.core.domain.state.InputMode
import com.kazumaproject.markdownhelperkeyboard.ime_service.state.KeyboardType
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyboardAnnouncementHelperTest {

    @Test
    fun testTenkeyJapaneseMode() {
        // テンキー 日本語モード - ひらがな
        val descHiragana = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.TENKEY,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("テンキー ひらがな", descHiragana)

        // テンキー 日本語モード - カタカナ (全角)
        val descKatakana1 = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.TENKEY,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 1,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("テンキー カタカナ", descKatakana1)

        // テンキー 日本語モード - カタカナ (半角)
        val descKatakana2 = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.TENKEY,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 2,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("テンキー カタカナ", descKatakana2)
    }

    @Test
    fun testAyameTenkeyJapaneseMode() {
        // アヤメテンキー 日本語モード - ひらがな
        val descHiragana = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.AYAME_TENKEY,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("アヤメテンキー ひらがな", descHiragana)

        // アヤメテンキー 日本語モード - カタカナ
        val descKatakana = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.AYAME_TENKEY,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 1,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("アヤメテンキー カタカナ", descKatakana)
    }

    @Test
    fun testRomajiMode() {
        // ローマ字入力 - ひらがな
        val descHiragana = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.ROMAJI,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("ローマ字入力 ひらがな", descHiragana)

        // ローマ字入力 - カタカナ
        val descKatakana = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.ROMAJI,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 1,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("ローマ字入力 カタカナ", descKatakana)
    }

    @Test
    fun testAyameRomajiMode() {
        // アヤメローマ字入力 - ひらがな
        val descHiragana = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.AYAME_ROMAJI,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("アヤメローマ字入力 ひらがな", descHiragana)

        // アヤメローマ字入力 - カタカナ
        val descKatakana = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.AYAME_ROMAJI,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 1,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("アヤメローマ字入力 カタカナ", descKatakana)
    }

    @Test
    fun testTenkeyEnglishMode() {
        // テンキー 英語モード - キャプスロックオフ
        val descNormal = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.TENKEY,
            tenkeyInputMode = InputMode.ModeEnglish,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("テンキー", descNormal)

        // テンキー 英語モード - キャプスロックオン
        val descCaps = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.TENKEY,
            tenkeyInputMode = InputMode.ModeEnglish,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = true,
            isQwertyCapsLock = false
        )
        assertEquals("テンキー キャプスロック", descCaps)
    }

    @Test
    fun testAyameTenkeyEnglishMode() {
        // アヤメテンキー 英語モード - キャプスロックオフ
        val descNormal = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.AYAME_TENKEY,
            tenkeyInputMode = InputMode.ModeEnglish,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("アヤメテンキー", descNormal)

        // アヤメテンキー 英語モード - キャプスロックオン
        val descCaps = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.AYAME_TENKEY,
            tenkeyInputMode = InputMode.ModeEnglish,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = true,
            isQwertyCapsLock = false
        )
        assertEquals("アヤメテンキー キャプスロック", descCaps)
    }

    @Test
    fun testQwertyMode() {
        // qwerty - キャプスロックオフ
        val descNormal = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.QWERTY,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("英語", descNormal)

        // qwerty - キャプスロックオン
        val descCaps = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.QWERTY,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = true
        )
        assertEquals("英語 キャプスロック", descCaps)
    }

    @Test
    fun testAyameQwertyMode() {
        // アヤメqwerty - キャプスロックオフ
        val descNormal = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.AYAME_QWERTY,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("アヤメ英語", descNormal)

        // アヤメqwerty - キャプスロックオン
        val descCaps = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.AYAME_QWERTY,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = true
        )
        assertEquals("アヤメ英語 キャプスロック", descCaps)
    }

    @Test
    fun testTenkeyBetaMode() {
        // テンキージェスチャー 日本語モード - ひらがな
        val descHiragana = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.TENKEY_BETA,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("テンキージェスチャー ひらがな", descHiragana)

        // テンキージェスチャー 日本語モード - カタカナ (全角)
        val descKatakana1 = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.TENKEY_BETA,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 1,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("テンキージェスチャー カタカナ", descKatakana1)

        // テンキージェスチャー 日本語モード - カタカナ (半角)
        val descKatakana2 = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.TENKEY_BETA,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 2,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("テンキージェスチャー カタカナ", descKatakana2)

        // テンキージェスチャー 英語モード - キャプスロックオフ
        val descEnglishNormal = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.TENKEY_BETA,
            tenkeyInputMode = InputMode.ModeEnglish,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("テンキージェスチャー", descEnglishNormal)

        // テンキージェスチャー 英語モード - キャプスロックオン
        val descEnglishCaps = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.TENKEY_BETA,
            tenkeyInputMode = InputMode.ModeEnglish,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = true,
            isQwertyCapsLock = false
        )
        assertEquals("テンキージェスチャー キャプスロック", descEnglishCaps)

        // テンキージェスチャー 数字モード
        val descNumber = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.TENKEY_BETA,
            tenkeyInputMode = InputMode.ModeNumber,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("テンキージェスチャー", descNumber)
    }

    @Test
    fun testQwertyBetaMode() {
        val descNormal = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.QWERTY_BETA,
            tenkeyInputMode = InputMode.ModeEnglish,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("英語ジェスチャー", descNormal)

        val descCaps = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.QWERTY_BETA,
            tenkeyInputMode = InputMode.ModeEnglish,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = true
        )
        assertEquals("英語ジェスチャー キャプスロック", descCaps)
    }

    @Test
    fun testRomajiBetaMode() {
        val descHiragana = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.ROMAJI_BETA,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("ローマ字ジェスチャー ひらがな", descHiragana)

        val descKatakana = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.ROMAJI_BETA,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 1,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("ローマ字ジェスチャー カタカナ", descKatakana)
    }

    @Test
    fun testOtherKeyboardsUnchanged() {
        // テンキー 数字モード
        val descNumeric = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.TENKEY,
            tenkeyInputMode = InputMode.ModeNumber,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("テンキー", descNumeric)

        // 数字専用キーボード
        val descNumKey = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.NUMERIC,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("数字専用キーボード", descNumKey)

        // 数字専用ジェスチャー
        val descNumBetaKey = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.NUMERIC_BETA,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("数字専用ジェスチャー", descNumBetaKey)

        // タブレット用かなレイアウト
        val descTabletKana = KeyboardAnnouncementHelper.getKeyboardAnnouncement(
            type = KeyboardType.TABLET_KANA,
            tenkeyInputMode = InputMode.ModeJapanese,
            preInputKatakanaMode = 0,
            isTenKeyCapsLock = false,
            isQwertyCapsLock = false
        )
        assertEquals("タブレット用かなレイアウト", descTabletKana)
    }
}
