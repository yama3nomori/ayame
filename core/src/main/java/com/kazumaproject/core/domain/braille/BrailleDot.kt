package com.kazumaproject.core.domain.braille

/**
 * 8点点字（6点＋ハンスペース同時押しによる⑦⑧拡張）の各点のビットマスクおよび関連定数
 */
object BrailleDot {
    // 8点点字の点ビットマスク (Unicode 点字パターン U+2800..U+28FF と同一ビット配置)
    const val DOT_NONE = 0
    const val DOT_1 = 1 shl 0 // 1   (左上)
    const val DOT_2 = 1 shl 1 // 2   (左中)
    const val DOT_3 = 1 shl 2 // 4   (左下)
    const val DOT_4 = 1 shl 3 // 8   (右上)
    const val DOT_5 = 1 shl 4 // 16  (右中)
    const val DOT_6 = 1 shl 5 // 32  (右下)
    const val DOT_7 = 1 shl 6 // 64  (左最下: 1打目のキー1〜3＋ハンスペース同時押し)
    const val DOT_8 = 1 shl 7 // 128 (右最下: 2打目のキー1〜3＋ハンスペース同時押し)

    // 列マスク
    const val LEFT_COLUMN_MASK = DOT_1 or DOT_2 or DOT_3 or DOT_7   // 1 | 2 | 4 | 64 = 71
    const val RIGHT_COLUMN_MASK = DOT_4 or DOT_5 or DOT_6 or DOT_8  // 8 | 16 | 32 | 128 = 184

    /**
     * キー番号（1〜3）から第1ストローク（左列: ①②③）のビットを計算
     */
    fun keyToLeftDot(keyIndex: Int): Int {
        return when (keyIndex) {
            1 -> DOT_1
            2 -> DOT_2
            3 -> DOT_3
            else -> DOT_NONE
        }
    }

    /**
     * キー番号（1〜3）から第2ストローク（右列: ④⑤⑥）のビットを計算
     */
    fun keyToRightDot(keyIndex: Int): Int {
        return when (keyIndex) {
            1 -> DOT_4
            2 -> DOT_5
            3 -> DOT_6
            else -> DOT_NONE
        }
    }
}

/**
 * 点字入力モード
 */
enum class BrailleInputMode {
    JAPANESE,   // 日本語（仮名点字）
    ENGLISH,    // 英語（英字点字）
    NUMBER      // 数字
}

/**
 * 前置符の状態
 */
enum class BraillePrefixState {
    NONE,               // 通常
    DAKUTEN,            // 濁点符 (点5)
    HANDAKUTEN,         // 半濁点符 (点6)
    YOUON,              // 拗音符 (点4)
    YOU_DAKUTEN,        // 拗濁音符 (点4, 5)
    YOU_HANDAKUTEN,     // 拗半濁音符 (点4, 6)
    SPECIAL_YOUON,      // 特殊音符・合拗音符 (点2, 6: うぃ・うぇ・ふぁ等)
    SPECIAL_YOU_DAKUTEN,// 特殊濁音符・合拗濁音符 (点2, 5, 6: ゔぁ・ぐぁ・どぅ等)
    YOU_SPECIAL_DAKUTEN,// 特殊拗濁音符 (点4, 5, 6: でゅ・ゔゃ・ゔゅ・ゔょ)
    NUMBER_MODE,        // 数符 (点3, 4, 5, 6)
    FOREIGN_MODE,       // 外字符 (点5, 6)
    JAPANESE_MODE,      // 日本語モード切替符 (点4, 5, 6: 英語モードから日本語モードへ)
    ENGLISH_DOT5,       // 情報処理用点字 2マス記号前置符 (点5: : ? ` _ ~)
    ENGLISH_EQUALS,     // 情報処理用点字 2マス記号前置符 (点2, 5: =)
    ENGLISH_LESS,       // 情報処理用点字 2マス記号前置符 (点3, 5: <)
    ENGLISH_GREATER,    // 情報処理用点字 2マス記号前置符 (点2, 6: >)
    ENGLISH_CAPS,       // 英語キャプス (点6: 次の1文字を大文字 / 連続点6でキャプスロックオン)
    ENGLISH_CAPS_LOCK_ON,  // 英語キャプスロックオン (点6, 8 または 点6→点6)
    ENGLISH_CAPS_LOCK_OFF, // 英語キャプスロックオフ (点5, 6)
    NUMBER_DOT5,        // 数学・理科点字 前置符 (点5: × ÷ : ± ∓ ・ { } ~ ∞)
    NUMBER_EQUALS,      // 数学・理科点字 等号・矢印前置符 (点2, 5: = ≠ ≒ ≡ → ← ⇄)
    NUMBER_DOT4,        // 数学・理科点字 不等号・図形前置符 (点4: < > ≦ ≧ ∠ △ ⊥ ∥ ∽ ∴ ∵)
    NUMBER_UNIT,        // 数学・理科点字 単位・記号前置符 (点5, 6: % ‰ ° ℃ ′ ″ # $ ¥)
    NUMBER_GREEK        // 数学・理科点字 ギリシャ文字符 (点4, 6: 全24文字 α〜Ω)
}

/**
 * 2ストロークの入力ステップ
 */
enum class BrailleStrokeStep {
    FIRST_STROKE,   // 1打目: 左側列 (①②③)
    SECOND_STROKE   // 2打目: 右側列 (④⑤⑥)
}