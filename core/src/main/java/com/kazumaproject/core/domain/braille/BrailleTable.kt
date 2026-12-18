package com.kazumaproject.core.domain.braille

import com.kazumaproject.core.domain.braille.BrailleDot.DOT_1
import com.kazumaproject.core.domain.braille.BrailleDot.DOT_2
import com.kazumaproject.core.domain.braille.BrailleDot.DOT_3
import com.kazumaproject.core.domain.braille.BrailleDot.DOT_4
import com.kazumaproject.core.domain.braille.BrailleDot.DOT_5
import com.kazumaproject.core.domain.braille.BrailleDot.DOT_6
import com.kazumaproject.core.domain.braille.BrailleDot.DOT_7
import com.kazumaproject.core.domain.braille.BrailleDot.DOT_8

/**
 * 点字コード（8ビット: 6点＋ハンスペース同時押しによる⑦⑧拡張）と文字のマッピングおよび合成ロジック
 */
object BrailleTable {

    // 前置符の点字コード
    const val CODE_DAKUTEN = DOT_5                          // 16: ⑤
    const val CODE_HANDAKUTEN = DOT_6                       // 32: ⑥
    const val CODE_YOUON = DOT_4                            // 8:  ④
    const val CODE_YOU_DAKUTEN = DOT_4 or DOT_5             // 24: ④⑤
    const val CODE_YOU_HANDAKUTEN = DOT_4 or DOT_6          // 40: ④⑥
    const val CODE_SPECIAL_YOUON = DOT_2 or DOT_6           // 34: ②⑥ (特殊音符・合拗音符)
    const val CODE_SPECIAL_YOU_DAKUTEN = DOT_2 or DOT_5 or DOT_6 // 50: ②⑤⑥ (特殊濁音符・合拗濁音符)
    const val CODE_YOU_SPECIAL_DAKUTEN = DOT_4 or DOT_5 or DOT_6 // 56: ④⑤⑥ (特殊拗濁音符: でゅ・ゔゃ・ゔゅ・ゔょ)
    const val CODE_NUMBER_PREFIX = DOT_3 or DOT_4 or DOT_5 or DOT_6 // 60: ③④⑤⑥
    const val CODE_FOREIGN_PREFIX = DOT_5 or DOT_6          // 48: ⑤⑥

    // 日本語基本仮名点字テーブル (6ビットコード -> かな)
    val JAPANESE_KANA_MAP: Map<Int, String> = mapOf(
        // あ行
        DOT_1 to "あ",
        DOT_1 or DOT_2 to "い",
        DOT_1 or DOT_4 to "う",
        DOT_1 or DOT_2 or DOT_4 to "え",
        DOT_2 or DOT_4 to "お",

        // か行 (+⑥)
        DOT_1 or DOT_6 to "か",
        DOT_1 or DOT_2 or DOT_6 to "き",
        DOT_1 or DOT_4 or DOT_6 to "く",
        DOT_1 or DOT_2 or DOT_4 or DOT_6 to "け",
        DOT_2 or DOT_4 or DOT_6 to "こ",

        // さ行 (+⑤⑥)
        DOT_1 or DOT_5 or DOT_6 to "さ",
        DOT_1 or DOT_2 or DOT_5 or DOT_6 to "し",
        DOT_1 or DOT_4 or DOT_5 or DOT_6 to "す",
        DOT_1 or DOT_2 or DOT_4 or DOT_5 or DOT_6 to "せ",
        DOT_2 or DOT_4 or DOT_5 or DOT_6 to "そ",

        // た行 (+③⑤)
        DOT_1 or DOT_3 or DOT_5 to "た",
        DOT_1 or DOT_2 or DOT_3 or DOT_5 to "ち",
        DOT_1 or DOT_3 or DOT_4 or DOT_5 to "つ",
        DOT_1 or DOT_2 or DOT_3 or DOT_4 or DOT_5 to "て",
        DOT_2 or DOT_3 or DOT_4 or DOT_5 to "と",

        // な行 (+③)
        DOT_1 or DOT_3 to "な",
        DOT_1 or DOT_2 or DOT_3 to "に",
        DOT_1 or DOT_3 or DOT_4 to "ぬ",
        DOT_1 or DOT_2 or DOT_3 or DOT_4 to "ね",
        DOT_2 or DOT_3 or DOT_4 to "の",

        // は行 (+③⑥)
        DOT_1 or DOT_3 or DOT_6 to "は",
        DOT_1 or DOT_2 or DOT_3 or DOT_6 to "ひ",
        DOT_1 or DOT_3 or DOT_4 or DOT_6 to "ふ",
        DOT_1 or DOT_2 or DOT_3 or DOT_4 or DOT_6 to "へ",
        DOT_2 or DOT_3 or DOT_4 or DOT_6 to "ほ",

        // ま行 (+③⑤⑥)
        DOT_1 or DOT_3 or DOT_5 or DOT_6 to "ま",
        DOT_1 or DOT_2 or DOT_3 or DOT_5 or DOT_6 to "み",
        DOT_1 or DOT_3 or DOT_4 or DOT_5 or DOT_6 to "む",
        DOT_1 or DOT_2 or DOT_3 or DOT_4 or DOT_5 or DOT_6 to "め",
        DOT_2 or DOT_3 or DOT_4 or DOT_5 or DOT_6 to "も",

        // ら行 (+⑤)
        DOT_1 or DOT_5 to "ら",
        DOT_1 or DOT_2 or DOT_5 to "り",
        DOT_1 or DOT_4 or DOT_5 to "る",
        DOT_1 or DOT_2 or DOT_4 or DOT_5 to "れ",
        DOT_2 or DOT_4 or DOT_5 to "ろ",

        // や行
        DOT_3 or DOT_4 to "や",
        DOT_3 or DOT_4 or DOT_6 to "ゆ",
        DOT_3 or DOT_4 or DOT_5 to "よ",

        // わ行
        DOT_3 to "わ",
        DOT_3 or DOT_5 to "を",
        DOT_3 or DOT_5 or DOT_6 to "ん",

        // 記号（基本6点）
        DOT_2 or DOT_5 to "ー",                                   // 長音符 (②⑤)
        DOT_2 to "っ",                                            // 促音符 (②)
        DOT_2 or DOT_3 or DOT_5 to "！",                           // 感嘆符 (②③⑤)
        DOT_2 or DOT_3 to "；",                                    // セミコロン (②③)
        DOT_3 or DOT_6 to "－",                                    // ハイフン・マイナス (③⑥)
        DOT_2 or DOT_3 or DOT_5 or DOT_6 to "＝",                  // イコール (②③⑤⑥)

        // 記号（⑦⑧独自拡張: 1打目同時押し=⑦, 2打目同時押し=⑧）
        // 括弧類は「開き=⑦、閉じ=⑧」で統一
        DOT_5 or DOT_6 or DOT_8 to "、",                           // 読点 (⑤⑥⑧: 外字符⑤⑥との競合回避)
        DOT_2 or DOT_5 or DOT_6 or DOT_8 to "。",                  // 句点 (②⑤⑥⑧)
        DOT_2 or DOT_6 or DOT_8 to "？",                           // 疑問符 (②⑥⑧)
        DOT_5 or DOT_8 to "・",                                    // 中点 (⑤⑧: 濁点⑤との競合回避)
        DOT_4 or DOT_5 or DOT_6 or DOT_8 to "＿",                  // アンダースコア (④⑤⑥⑧: 特殊拗濁音符④⑤⑥との競合回避)
        DOT_3 or DOT_6 or DOT_7 to "「",                           // 始めかぎ括弧 (③⑥⑦)
        DOT_3 or DOT_6 or DOT_8 to "」",                           // 終わりかぎ括弧 (③⑥⑧)
        DOT_2 or DOT_3 or DOT_6 or DOT_7 to "『",                  // 始め二重かぎ括弧 (②③⑥⑦)
        DOT_2 or DOT_3 or DOT_6 or DOT_8 to "』",                  // 終わり二重かぎ括弧 (②③⑥⑧)
        DOT_2 or DOT_3 or DOT_5 or DOT_6 or DOT_7 to "（",         // 始め丸括弧 (②③⑤⑥⑦)
        DOT_2 or DOT_3 or DOT_5 or DOT_6 or DOT_8 to "）",         // 終わり丸括弧 (②③⑤⑥⑧)
        DOT_3 or DOT_5 or DOT_6 or DOT_7 to "【",                  // 始めすみ付き括弧 (③⑤⑥⑦)
        DOT_3 or DOT_5 or DOT_6 or DOT_8 to "】",                  // 終わりすみ付き括弧 (③⑤⑥⑧)
        DOT_2 or DOT_6 or DOT_7 to "［",                           // 始め角括弧 (②⑥⑦)
        DOT_3 or DOT_5 or DOT_8 to "］",                           // 終わり角括弧 (③⑤⑧)
        DOT_1 or DOT_2 or DOT_6 or DOT_7 to "＜",                  // 小なり (①②⑥⑦)
        DOT_3 or DOT_4 or DOT_5 or DOT_8 to "＞",                  // 大なり (③④⑤⑧)
        DOT_2 or DOT_5 or DOT_8 to "〜",                           // 波ダッシュ (②⑤⑧)
        DOT_2 or DOT_5 or DOT_7 to "…",                           // 三点リーダー (②⑤⑦)
        DOT_2 or DOT_5 or DOT_7 or DOT_8 to "：",                  // コロン (②⑤⑦⑧)
        DOT_2 or DOT_3 or DOT_5 or DOT_8 to "＋",                  // プラス (②③⑤⑧)
        DOT_1 or DOT_6 or DOT_8 to "×",                           // 掛ける (①⑥⑧)
        DOT_3 or DOT_4 or DOT_7 to "÷",                           // 割る (③④⑦)
        DOT_3 or DOT_4 or DOT_8 to "／",                           // スラッシュ (③④⑧)
        DOT_4 or DOT_8 to "＠",                                    // アットマーク (④⑧)
        DOT_3 or DOT_4 or DOT_5 or DOT_6 or DOT_8 to "＃",         // シャープ (③④⑤⑥⑧)
        DOT_1 or DOT_4 or DOT_6 or DOT_8 to "％",                  // パーセント (①④⑥⑧)
        DOT_1 or DOT_2 or DOT_3 or DOT_4 or DOT_6 or DOT_8 to "＆", // アンド (①②③④⑥⑧)
        DOT_1 or DOT_6 or DOT_7 to "＊",                           // アスタリスク (①⑥⑦)
        DOT_1 or DOT_2 or DOT_5 or DOT_6 or DOT_8 to "￥",         // 円記号 (①②⑤⑥⑧)
        DOT_3 or DOT_7 to "’",                                    // シングルクォート (③⑦)
        DOT_6 or DOT_8 to "”"                                     // ダブルクォート (⑥⑧)
    )

    // 濁点合成マップ (基本文字 -> 濁音)
    private val DAKUTEN_MAP: Map<String, String> = mapOf(
        "か" to "が", "き" to "ぎ", "く" to "ぐ", "け" to "げ", "こ" to "ご",
        "さ" to "ざ", "し" to "じ", "す" to "ず", "せ" to "ぜ", "そ" to "ぞ",
        "た" to "だ", "ち" to "ぢ", "つ" to "づ", "て" to "で", "と" to "ど",
        "は" to "ば", "ひ" to "び", "ふ" to "ぶ", "へ" to "べ", "ほ" to "ぼ",
        "う" to "ゔ"
    )

    // 半濁点合成マップ (基本文字 -> 半濁音)
    private val HANDAKUTEN_MAP: Map<String, String> = mapOf(
        "は" to "ぱ", "ひ" to "ぴ", "ふ" to "ぷ", "へ" to "ぺ", "ほ" to "ぽ"
    )

    // 拗音合成マップ (基本文字 -> 拗音・開拗音系特殊音)
    private val YOUON_MAP: Map<String, String> = mapOf(
        "え" to "いぇ",
        "か" to "きゃ", "き" to "きゃ", "く" to "きゅ", "け" to "きぇ", "こ" to "きょ",
        "さ" to "しゃ", "し" to "すぃ", "す" to "しゅ", "せ" to "しぇ", "そ" to "しょ",
        "た" to "ちゃ", "ち" to "てぃ", "つ" to "ちゅ", "て" to "ちぇ", "と" to "ちょ",
        "な" to "にゃ", "に" to "にゃ", "ぬ" to "にゅ", "ね" to "にぇ", "の" to "にょ",
        "は" to "ひゃ", "ひ" to "ひゃ", "ふ" to "ひゅ", "へ" to "ひぇ", "ほ" to "ひょ",
        "ま" to "みゃ", "み" to "みゃ", "む" to "みゅ", "め" to "みぇ", "も" to "みょ",
        "ら" to "りゃ", "り" to "りゃ", "る" to "りゅ", "れ" to "りぇ", "ろ" to "りょ"
    )

    // 拗濁音合成マップ (基本文字 -> 拗濁音・開拗濁音系特殊音・小書き文字)
    private val YOU_DAKUTEN_MAP: Map<String, String> = mapOf(
        "あ" to "ぁ", "い" to "ぃ", "う" to "ぅ", "え" to "ぇ", "お" to "ぉ",
        "か" to "ぎゃ", "き" to "ぎゃ", "く" to "ぎゅ", "け" to "ぎぇ", "こ" to "ぎょ",
        "さ" to "じゃ", "し" to "ずぃ", "す" to "じゅ", "せ" to "じぇ", "そ" to "じょ",
        "た" to "ぢゃ", "ち" to "でぃ", "つ" to "ぢゅ", "て" to "ぢぇ", "と" to "ぢょ",
        "は" to "びゃ", "ひ" to "びゃ", "ふ" to "びゅ", "へ" to "びぇ", "ほ" to "びょ",
        "や" to "ゃ", "ゆ" to "ゅ", "よ" to "ょ"
    )

    // 拗半濁音合成マップ (基本文字 -> 拗半濁音・特殊音: てゅ・ふゃ・ふゅ・ふょ)
    private val YOU_HANDAKUTEN_MAP: Map<String, String> = mapOf(
        "つ" to "てゅ",
        "は" to "ぴゃ", "ひ" to "ぴゃ", "ふ" to "ぴゅ", "へ" to "ぴぇ", "ほ" to "ぴょ",
        "や" to "ふゃ", "ゆ" to "ふゅ", "よ" to "ふょ"
    )

    // 特殊音・合拗音合成マップ（前置符 ②⑥ + 基本仮名）
    val SPECIAL_YOUON_MAP: Map<String, String> = mapOf(
        "あ" to "うぁ", "い" to "うぃ", "え" to "うぇ", "お" to "うぉ",
        "か" to "くぁ", "き" to "くぃ", "け" to "くぇ", "こ" to "くぉ",
        "た" to "つぁ", "ち" to "つぃ", "つ" to "とぅ", "て" to "つぇ", "と" to "つぉ",
        "は" to "ふぁ", "ひ" to "ふぃ", "へ" to "ふぇ", "ほ" to "ふぉ"
    )

    // 特殊濁音・合拗濁音合成マップ（前置符 ②⑤⑥ + 基本仮名）
    val SPECIAL_YOU_DAKUTEN_MAP: Map<String, String> = mapOf(
        "か" to "ぐぁ", "き" to "ぐぃ", "け" to "ぐぇ", "こ" to "ぐぉ",
        "つ" to "どぅ",
        "は" to "ゔぁ", "ひ" to "ゔぃ", "へ" to "ゔぇ", "ほ" to "ゔぉ"
    )

    // 特殊拗濁音合成マップ（前置符 ④⑤⑥ + 基本仮名）
    val YOU_SPECIAL_DAKUTEN_MAP: Map<String, String> = mapOf(
        "つ" to "でゅ",
        "や" to "ゔゃ", "ゆ" to "ゔゅ", "よ" to "ゔょ"
    )

    // 情報処理用点字（日本の6点コンピュータ点字）英語モード2マス記号の前置符コード
    const val CODE_EN_DOT5_PREFIX = DOT_5                   // 16: ⑤ (: ? ` _ ~)
    const val CODE_EN_EQUALS_PREFIX = DOT_2 or DOT_5        // 18: ②⑤ (= の1マス目)
    const val CODE_EN_LESS_PREFIX = DOT_3 or DOT_5          // 20: ③⑤ (< の1マス目)
    const val CODE_EN_GREATER_PREFIX = DOT_2 or DOT_6       // 34: ②⑥ (> の1マス目)
    const val CODE_EN_CAPS = DOT_6                          // 32: ⑥ (キャプス: 次の1文字大文字 / 連続 ⑥→⑥ でキャプスロックオン)
    const val CODE_EN_CAPS_LOCK_ON = DOT_6 or DOT_8         // 160: ⑥⑧ (キャプスロックオン)
    const val CODE_EN_CAPS_LOCK_OFF = DOT_5 or DOT_6        // 48: ⑤⑥ (キャプスロックオフ)
    const val CODE_EN_JAPANESE_MODE = DOT_4 or DOT_5 or DOT_6 // 56: ④⑤⑥ (日本語モードへ切替)

    // 英語アルファベット・記号テーブル（日本の6点コンピュータ点字＝情報処理用点字準拠）
    val ENGLISH_MAP: Map<Int, String> = mapOf(
        DOT_1 to "a",
        DOT_1 or DOT_2 to "b",
        DOT_1 or DOT_4 to "c",
        DOT_1 or DOT_4 or DOT_5 to "d",
        DOT_1 or DOT_5 to "e",
        DOT_1 or DOT_2 or DOT_4 to "f",
        DOT_1 or DOT_2 or DOT_4 or DOT_5 to "g",
        DOT_1 or DOT_2 or DOT_5 to "h",
        DOT_2 or DOT_4 to "i",
        DOT_2 or DOT_4 or DOT_5 to "j",
        DOT_1 or DOT_3 to "k",
        DOT_1 or DOT_2 or DOT_3 to "l",
        DOT_1 or DOT_3 or DOT_4 to "m",
        DOT_1 or DOT_3 or DOT_4 or DOT_5 to "n",
        DOT_1 or DOT_3 or DOT_5 to "o",
        DOT_1 or DOT_2 or DOT_3 or DOT_4 to "p",
        DOT_1 or DOT_2 or DOT_3 or DOT_4 or DOT_5 to "q",
        DOT_1 or DOT_2 or DOT_3 or DOT_5 to "r",
        DOT_2 or DOT_3 or DOT_4 to "s",
        DOT_2 or DOT_3 or DOT_4 or DOT_5 to "t",
        DOT_1 or DOT_3 or DOT_6 to "u",
        DOT_1 or DOT_2 or DOT_3 or DOT_6 to "v",
        DOT_2 or DOT_4 or DOT_5 or DOT_6 to "w",
        DOT_1 or DOT_3 or DOT_4 or DOT_6 to "x",
        DOT_1 or DOT_3 or DOT_4 or DOT_5 or DOT_6 to "y",
        DOT_1 or DOT_3 or DOT_5 or DOT_6 to "z",
        // 情報処理用点字 1マス記号 (24記号)
        DOT_2 to ",",                                              // コンマ (②)
        DOT_2 or DOT_5 or DOT_6 to ".",                            // ピリオド (②⑤⑥)
        DOT_2 or DOT_3 to ";",                                     // セミコロン (②③)
        DOT_2 or DOT_3 or DOT_5 to "!",                            // 感嘆符 (②③⑤)
        DOT_2 or DOT_4 or DOT_6 to "@",                            // アットマーク (②④⑥)
        DOT_1 or DOT_4 or DOT_6 to "#",                            // シャープ・番号記号 (①④⑥)
        DOT_1 or DOT_2 or DOT_4 or DOT_6 to "\\",                  // バックスラッシュ・円記号 (①②④⑥)
        DOT_1 or DOT_4 or DOT_5 or DOT_6 to "$",                   // ドル記号 (①④⑤⑥)
        DOT_1 or DOT_2 or DOT_4 or DOT_5 or DOT_6 to "%",          // パーセント (①②④⑤⑥)
        DOT_1 or DOT_2 or DOT_3 or DOT_4 or DOT_6 to "&",          // アンパサンド (①②③④⑥)
        DOT_1 or DOT_6 to "*",                                     // アスタリスク (①⑥)
        DOT_1 or DOT_2 or DOT_5 or DOT_6 to "|",                   // 縦線・パイプ (①②⑤⑥)
        DOT_3 or DOT_4 or DOT_6 to "+",                            // プラス (③④⑥)
        DOT_3 or DOT_6 to "-",                                     // ハイフン・マイナス (③⑥)
        DOT_3 or DOT_4 to "/",                                     // スラッシュ (③④)
        DOT_2 or DOT_3 or DOT_5 or DOT_6 to "\"",                  // ダブルクォーテーション (②③⑤⑥)
        DOT_3 to "'",                                              // アポストロフィ (③)
        DOT_4 or DOT_5 to "^",                                     // ハット記号・べき乗 (④⑤)
        DOT_2 or DOT_3 or DOT_6 to "(",                            // 開き丸括弧 (②③⑥)
        DOT_3 or DOT_5 or DOT_6 to ")",                            // 閉じ丸括弧 (③⑤⑥)
        DOT_1 or DOT_2 or DOT_3 or DOT_5 or DOT_6 to "[",          // 開き角括弧 (①②③⑤⑥)
        DOT_2 or DOT_3 or DOT_4 or DOT_5 or DOT_6 to "]",          // 閉じ角括弧 (②③④⑤⑥)
        DOT_1 or DOT_2 or DOT_6 to "{",                            // 開き波括弧 (①②⑥)
        DOT_3 or DOT_4 or DOT_5 to "}"                             // 閉じ波括弧 (③④⑤)
    )

    // 情報処理用点字 英語モード2マス記号マップ（前置符 ⑤ + 2マス目）
    val ENGLISH_DOT5_MAP: Map<Int, String> = mapOf(
        DOT_2 to ":",                                              // コロン (⑤ → ②)
        DOT_2 or DOT_3 or DOT_6 to "?",                            // 疑問符 (⑤ → ②③⑥)
        DOT_1 or DOT_5 to "`",                                     // バッククォート (⑤ → ①⑤)
        DOT_3 or DOT_6 to "_",                                     // アンダースコア (⑤ → ③⑥)
        DOT_1 or DOT_4 to "~"                                      // チルダ (⑤ → ①④)
    )

    // 数学・理科点字（日本の算数・数学・理科の点字記号）2マス記号の前置符コード
    const val CODE_NUM_DOT5_PREFIX = DOT_5                  // 16: ⑤ (× ÷ : ± ∓ ・ { } ~ ∞)
    const val CODE_NUM_EQUALS_PREFIX = DOT_2 or DOT_5       // 18: ②⑤ (= ≠ ≒ ≡ → ← ⇄)
    const val CODE_NUM_DOT4_PREFIX = DOT_4                  // 8:  ④ (< > ≦ ≧ ∠ △ ⊥ ∥ ∽ ∴ ∵)
    const val CODE_NUM_UNIT_PREFIX = DOT_5 or DOT_6         // 48: ⑤⑥ (% ‰ ° ℃ ′ ″ # $ ¥)
    const val CODE_NUM_GREEK_PREFIX = DOT_4 or DOT_6        // 40: ④⑥ (ギリシャ文字符: 全24文字 α〜Ω)

    // 数字テーブル（日本の算数・数学・理科の点字記号準拠）
    val NUMBER_MAP: Map<Int, String> = mapOf(
        DOT_1 to "1",
        DOT_1 or DOT_2 to "2",
        DOT_1 or DOT_4 to "3",
        DOT_1 or DOT_4 or DOT_5 to "4",
        DOT_1 or DOT_5 to "5",
        DOT_1 or DOT_2 or DOT_4 to "6",
        DOT_1 or DOT_2 or DOT_4 or DOT_5 to "7",
        DOT_1 or DOT_2 or DOT_5 to "8",
        DOT_2 or DOT_4 to "9",
        DOT_2 or DOT_4 or DOT_5 to "0",
        // 算数・数学・理科 1マス記号
        DOT_2 to ".",                                              // 小数点 (②)
        DOT_3 to ",",                                              // 位取り点・コンマ (③)
        DOT_2 or DOT_6 to "+",                                     // 足す・正符号 (②⑥)
        DOT_3 or DOT_5 to "-",                                     // 引く・負符号 (③⑤)
        DOT_3 or DOT_4 to "/",                                     // 分数線 (③④)
        DOT_1 or DOT_6 to "*",                                     // 乗算アスタリスク (①⑥)
        DOT_4 or DOT_5 to "^",                                     // 累乗・べき乗 (④⑤)
        DOT_3 or DOT_4 or DOT_5 to "√",                            // 根号・ルート (③④⑤)
        DOT_2 or DOT_3 or DOT_6 to "(",                            // 開き丸括弧 (②③⑥)
        DOT_3 or DOT_5 or DOT_6 to ")",                            // 閉じ丸括弧 (③⑤⑥)
        DOT_1 or DOT_2 or DOT_3 or DOT_5 or DOT_6 to "[",          // 開き角括弧・大括弧 (①②③⑤⑥)
        DOT_2 or DOT_3 or DOT_4 or DOT_5 or DOT_6 to "]",          // 閉じ角括弧・大括弧 (②③④⑤⑥)
        DOT_1 or DOT_2 or DOT_5 or DOT_6 to "|",                   // 絶対値・縦線 (①②⑤⑥)
        DOT_2 or DOT_3 or DOT_5 to "!"                             // 階乗 (②③⑤)
    )

    // 数学・理科 2マス記号マップ（前置符 ⑤ + 2マス目）
    val NUMBER_DOT5_MAP: Map<Int, String> = mapOf(
        DOT_1 or DOT_6 to "×",                                     // 掛ける (⑤ → ①⑥)
        DOT_3 or DOT_4 to "÷",                                     // 割る (⑤ → ③④)
        DOT_2 to ":",                                              // 比の記号 (⑤ → ②)
        DOT_2 or DOT_6 to "±",                                     // プラスマイナス (⑤ → ②⑥)
        DOT_3 or DOT_5 to "∓",                                     // マイナスプラス (⑤ → ③⑤)
        DOT_3 to "・",                                             // 積の中点 (⑤ → ③)
        DOT_1 or DOT_2 or DOT_6 to "{",                            // 開き中括弧 (⑤ → ①②⑥)
        DOT_3 or DOT_4 or DOT_5 to "}",                            // 閉じ中括弧 (⑤ → ③④⑤)
        DOT_1 or DOT_4 to "~",                                     // チルダ・範囲 (⑤ → ①④)
        DOT_1 or DOT_2 or DOT_3 or DOT_4 or DOT_5 or DOT_6 to "∞"  // 無限大 (⑤ → ①②③④⑤⑥)
    )

    // 数学・理科 2マス記号マップ（前置符 ②⑤ + 2マス目: 等号・関係・矢印）
    val NUMBER_EQUALS_MAP: Map<Int, String> = mapOf(
        DOT_2 or DOT_5 to "=",                                     // 等号 (②⑤ → ②⑤)
        DOT_3 or DOT_4 to "≠",                                     // ノットイコール (②⑤ → ③④)
        DOT_1 or DOT_4 to "≒",                                     // ニアリーイコール (②⑤ → ①④)
        DOT_2 or DOT_3 or DOT_5 or DOT_6 to "≡",                   // 合同・恒等 (②⑤ → ②③⑤⑥)
        DOT_1 or DOT_3 or DOT_5 to "→",                            // 右矢印・反応式 (②⑤ → ①③⑤)
        DOT_2 or DOT_4 or DOT_6 to "←",                            // 左矢印 (②⑤ → ②④⑥)
        DOT_2 or DOT_3 or DOT_5 to "⇄"                             // 可逆反応・両方向矢印 (②⑤ → ②③⑤)
    )

    // 数学・理科 2マス記号マップ（前置符 ④ + 2マス目: 不等号・図形・論理）
    val NUMBER_DOT4_MAP: Map<Int, String> = mapOf(
        DOT_3 or DOT_5 to "<",                                     // 小なり (④ → ③⑤)
        DOT_2 or DOT_6 to ">",                                     // 大なり (④ → ②⑥)
        DOT_3 or DOT_5 or DOT_6 to "≦",                            // 小なりイコール (④ → ③⑤⑥)
        DOT_2 or DOT_5 or DOT_6 to "≧",                            // 大なりイコール (④ → ②⑤⑥)
        DOT_2 or DOT_4 or DOT_6 to "∠",                            // 角 (④ → ②④⑥)
        DOT_1 or DOT_5 or DOT_6 to "△",                            // 三角形 (④ → ①⑤⑥)
        DOT_3 or DOT_4 or DOT_5 or DOT_6 to "⊥",                   // 垂直 (④ → ③④⑤⑥)
        DOT_1 or DOT_2 or DOT_5 or DOT_6 to "∥",                   // 平行 (④ → ①②⑤⑥)
        DOT_1 or DOT_4 to "∽",                                     // 相似 (④ → ①④)
        DOT_1 or DOT_6 to "∴",                                     // ゆえに (④ → ①⑥)
        DOT_3 or DOT_4 to "∵"                                      // なぜならば (④ → ③④)
    )

    // 数学・理科 2マス記号マップ（前置符 ⑤⑥ + 2マス目: 単位・割合・通貨）
    val NUMBER_UNIT_MAP: Map<Int, String> = mapOf(
        DOT_1 or DOT_2 or DOT_3 or DOT_4 to "%",                   // パーセント (⑤⑥ → ①②③④)
        DOT_1 or DOT_2 or DOT_3 or DOT_4 or DOT_5 to "‰",          // パーミル (⑤⑥ → ①②③④⑤)
        DOT_1 or DOT_4 or DOT_5 to "°",                            // 度・角度 (⑤⑥ → ①④⑤)
        DOT_1 or DOT_4 to "℃",                                     // 摂氏・度C (⑤⑥ → ①④)
        DOT_3 to "′",                                              // 分・プライム (⑤⑥ → ③)
        DOT_2 or DOT_3 to "″",                                     // 秒・ダブルプライム (⑤⑥ → ②③)
        DOT_1 or DOT_4 or DOT_6 to "#",                            // 番号記号 (⑤⑥ → ①④⑥)
        DOT_1 or DOT_4 or DOT_5 or DOT_6 to "$",                   // ドル (⑤⑥ → ①④⑤⑥)
        DOT_1 or DOT_2 or DOT_4 or DOT_6 to "¥"                    // 円記号 (⑤⑥ → ①②④⑥)
    )

    // 数学・理科 2マス記号マップ（前置符 ④⑥ = ギリシャ文字符 + 2マス目: 全24文字・国際ギリシャ点字準拠）
    val NUMBER_GREEK_MAP: Map<Int, String> = mapOf(
        DOT_1 to "α",                                              // アルファ (④⑥ → ①)
        DOT_1 or DOT_2 to "β",                                     // ベータ (④⑥ → ①②)
        DOT_1 or DOT_2 or DOT_4 or DOT_5 to "γ",                   // ガンマ (④⑥ → ①②④⑤)
        DOT_1 or DOT_4 or DOT_5 to "Δ",                            // デルタ (④⑥ → ①④⑤)
        DOT_1 or DOT_5 to "ε",                                     // イプシロン (④⑥ → ①⑤)
        DOT_1 or DOT_3 or DOT_5 or DOT_6 to "ζ",                   // ゼータ (④⑥ → ①③⑤⑥)
        DOT_1 or DOT_5 or DOT_6 to "η",                            // イータ (④⑥ → ①⑤⑥)
        DOT_1 or DOT_4 or DOT_5 or DOT_6 to "θ",                   // シータ (④⑥ → ①④⑤⑥)
        DOT_2 or DOT_4 to "ι",                                     // イオタ (④⑥ → ②④)
        DOT_1 or DOT_3 to "κ",                                     // カッパ (④⑥ → ①③)
        DOT_1 or DOT_2 or DOT_3 to "λ",                            // ラムダ (④⑥ → ①②③)
        DOT_1 or DOT_3 or DOT_4 to "μ",                            // マイクロ・ミュー (④⑥ → ①③④)
        DOT_1 or DOT_3 or DOT_4 or DOT_5 to "ν",                   // ニュー (④⑥ → ①③④⑤)
        DOT_1 or DOT_3 or DOT_4 or DOT_6 to "ξ",                   // クサイ (④⑥ → ①③④⑥)
        DOT_1 or DOT_3 or DOT_5 to "ο",                            // オミクロン (④⑥ → ①③⑤)
        DOT_1 or DOT_2 or DOT_3 or DOT_4 to "π",                   // パイ (④⑥ → ①②③④)
        DOT_1 or DOT_2 or DOT_3 or DOT_5 to "ρ",                   // ロー (④⑥ → ①②③⑤)
        DOT_2 or DOT_3 or DOT_4 to "σ",                            // シグマ (④⑥ → ②③④)
        DOT_2 or DOT_3 or DOT_4 or DOT_5 to "τ",                   // タウ (④⑥ → ②③④⑤)
        DOT_1 or DOT_3 or DOT_6 to "υ",                            // ウプシロン (④⑥ → ①③⑥)
        DOT_1 or DOT_2 or DOT_4 to "φ",                            // ファイ (④⑥ → ①②④)
        DOT_1 or DOT_2 or DOT_3 or DOT_4 or DOT_6 to "χ",          // カイ (④⑥ → ①②③④⑥)
        DOT_1 or DOT_3 or DOT_4 or DOT_5 or DOT_6 to "ψ",          // プサイ (④⑥ → ①③④⑤⑥)
        DOT_2 or DOT_4 or DOT_5 or DOT_6 to "Ω"                    // オーム・オメガ (④⑥ → ②④⑤⑥)
    )

    /**
     * 前置符と文字コードから合成文字を取得
     */
    fun decodeJapanese(code: Int, prefix: BraillePrefixState): Pair<String?, BraillePrefixState> {
        val baseChar = JAPANESE_KANA_MAP[code]

        if (baseChar == null) {
            // マップにない場合
            return Pair(null, prefix)
        }

        return when (prefix) {
            BraillePrefixState.NONE -> Pair(baseChar, BraillePrefixState.NONE)
            BraillePrefixState.DAKUTEN -> {
                val combined = DAKUTEN_MAP[baseChar] ?: baseChar
                Pair(combined, BraillePrefixState.NONE)
            }
            BraillePrefixState.HANDAKUTEN -> {
                val combined = HANDAKUTEN_MAP[baseChar] ?: baseChar
                Pair(combined, BraillePrefixState.NONE)
            }
            BraillePrefixState.YOUON -> {
                val combined = YOUON_MAP[baseChar] ?: baseChar
                Pair(combined, BraillePrefixState.NONE)
            }
            BraillePrefixState.YOU_DAKUTEN -> {
                val combined = YOU_DAKUTEN_MAP[baseChar] ?: baseChar
                Pair(combined, BraillePrefixState.NONE)
            }
            BraillePrefixState.YOU_HANDAKUTEN -> {
                val combined = YOU_HANDAKUTEN_MAP[baseChar] ?: baseChar
                Pair(combined, BraillePrefixState.NONE)
            }
            BraillePrefixState.SPECIAL_YOUON -> {
                val combined = SPECIAL_YOUON_MAP[baseChar] ?: baseChar
                Pair(combined, BraillePrefixState.NONE)
            }
            BraillePrefixState.SPECIAL_YOU_DAKUTEN -> {
                val combined = SPECIAL_YOU_DAKUTEN_MAP[baseChar] ?: baseChar
                Pair(combined, BraillePrefixState.NONE)
            }
            BraillePrefixState.YOU_SPECIAL_DAKUTEN -> {
                val combined = YOU_SPECIAL_DAKUTEN_MAP[baseChar] ?: baseChar
                Pair(combined, BraillePrefixState.NONE)
            }
            else -> Pair(baseChar, BraillePrefixState.NONE)
        }
    }
}