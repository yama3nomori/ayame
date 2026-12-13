package com.kazumaproject.markdownhelperkeyboard.ime_service

import com.kazumaproject.core.domain.state.InputMode
import com.kazumaproject.markdownhelperkeyboard.ime_service.state.KeyboardType

object KeyboardAnnouncementHelper {

    /**
     * キーボード表示時に TalkBack 等で読み上げる文字列を生成する
     *
     * @param type 表示されるキーボードの種別
     * @param tenkeyInputMode テンキーの入力モード（日本語、英語、数字など）
     * @param preInputKatakanaMode カタカナモード状態（0: ひらがな, 1: 全角カタカナ, 2: 半角カタカナ）
     * @param isTenKeyCapsLock テンキー英語モードのキャプスロック状態
     * @param isQwertyCapsLock QWERTYキーボードのキャプスロック状態
     */
    fun getKeyboardAnnouncement(
        type: KeyboardType,
        tenkeyInputMode: InputMode,
        preInputKatakanaMode: Int,
        isTenKeyCapsLock: Boolean,
        isQwertyCapsLock: Boolean
    ): String {
        val kanaMode = if (preInputKatakanaMode == 0) "ひらがな" else "カタカナ"

        return when (type) {
            KeyboardType.TENKEY -> {
                when (tenkeyInputMode) {
                    InputMode.ModeJapanese -> "テンキー $kanaMode"
                    InputMode.ModeEnglish -> if (isTenKeyCapsLock) "テンキー キャプスロック" else "テンキー"
                    else -> "テンキー"
                }
            }
            KeyboardType.AYAME_TENKEY -> {
                when (tenkeyInputMode) {
                    InputMode.ModeJapanese -> "アヤメテンキー $kanaMode"
                    InputMode.ModeEnglish -> if (isTenKeyCapsLock) "アヤメテンキー キャプスロック" else "アヤメテンキー"
                    else -> "アヤメテンキー"
                }
            }
            KeyboardType.ROMAJI -> "ローマ字入力 $kanaMode"
            KeyboardType.AYAME_ROMAJI -> "アヤメローマ字入力 $kanaMode"
            KeyboardType.ROMAJI_BETA -> "ローマ字ジェスチャー $kanaMode"

            KeyboardType.QWERTY -> if (isQwertyCapsLock) "英語 キャプスロック" else "英語"
            KeyboardType.AYAME_QWERTY -> if (isQwertyCapsLock) "アヤメ英語 キャプスロック" else "アヤメ英語"
            KeyboardType.QWERTY_BETA -> if (isQwertyCapsLock) "英語ジェスチャー キャプスロック" else "英語ジェスチャー"

            KeyboardType.CUSTOM -> "カスタム"
            KeyboardType.NUMERIC -> "数字専用キーボード"
            KeyboardType.AYAME_NUMERIC -> "アヤメ数字専用キーボード"
            KeyboardType.NUMERIC_BETA -> "数字専用ジェスチャー"
            KeyboardType.TABLET_KANA -> "タブレット用かなレイアウト"
            KeyboardType.AYAME_TABLET_KANA -> "アヤメタブレット用かなレイアウト"
            KeyboardType.TENKEY_BETA -> {
                when (tenkeyInputMode) {
                    InputMode.ModeJapanese -> "テンキージェスチャー $kanaMode"
                    InputMode.ModeEnglish -> if (isTenKeyCapsLock) "テンキージェスチャー キャプスロック" else "テンキージェスチャー"
                    else -> "テンキージェスチャー"
                }
            }
            KeyboardType.BRAILLE -> ""
        }
    }
}
