package com.kazumaproject.core.domain.braille

/**
 * 点字入力処理結果
 */
sealed class BrailleInputResult {
    /** 1打目が完了し、2打目待ちに進んだ */
    data class StrokeAdvance(val leftDots: Int) : BrailleInputResult()
    /** 文字（仮名・英数・記号）が完成した */
    data class Character(val text: String) : BrailleInputResult()
    /** 空白（マスあけ） */
    data class Space(val text: String = " ") : BrailleInputResult()
    /** 前置符（濁点・拗音等）がセットされた */
    data class PrefixSet(val prefix: BraillePrefixState) : BrailleInputResult()
    /** 1打目ストロークがリセットされた */
    object StrokeReset : BrailleInputResult()
    /** 該当なし / 変化なし */
    object None : BrailleInputResult()
}

/**
 * プレビュー表示用状態データ
 */
data class BraillePreviewState(
    val step: BrailleStrokeStep,
    val leftDots: Int,
    val rightDots: Int,
    val prefix: BraillePrefixState,
    val mode: BrailleInputMode
)

/**
 * 点字入力プロセッサ (2ストローク 8点点字ステートマシン)
 */
class BrailleInputProcessor(
    var inputMode: BrailleInputMode = BrailleInputMode.JAPANESE
) {
    var currentStep: BrailleStrokeStep = BrailleStrokeStep.FIRST_STROKE
        private set

    var leftDots: Int = BrailleDot.DOT_NONE
        private set

    var currentPrefix: BraillePrefixState = BraillePrefixState.NONE
        private set

    // 英語モードの大文字入力状態: 0 = 通常(小文字), 1 = キャプス(次の1文字のみ大文字), 2 = キャプスロック(連続大文字)
    var englishCapsState: Int = 0

    /**
     * ストローク入力を処理する
     * - ハンスペース単独（keyIndices が空）: その列は点なし（空列）
     * - キー1〜3 とハンスペース同時押し: 1打目は +DOT_7、2打目は +DOT_8
     *
     * @param isHalfSpace ハンスペースキーが押されたか
     * @param keyIndices 押下されたキー番号のセット（1, 2, 3）
     */
    fun processStroke(isHalfSpace: Boolean, keyIndices: Set<Int>): BrailleInputResult {
        return if (currentStep == BrailleStrokeStep.FIRST_STROKE) {
            // 第1ストローク（左側列: ①②③ + 同時押し⑦）
            leftDots = if (keyIndices.isEmpty()) {
                BrailleDot.DOT_NONE
            } else {
                var dots = BrailleDot.DOT_NONE
                for (key in keyIndices) {
                    dots = dots or BrailleDot.keyToLeftDot(key)
                }
                if (isHalfSpace && dots != BrailleDot.DOT_NONE) {
                    dots = dots or BrailleDot.DOT_7
                }
                dots
            }
            currentStep = BrailleStrokeStep.SECOND_STROKE
            BrailleInputResult.StrokeAdvance(leftDots)
        } else {
            // 第2ストローク（右側列: ④⑤⑥ + 同時押し⑧）
            val rightDots = if (keyIndices.isEmpty()) {
                BrailleDot.DOT_NONE
            } else {
                var dots = BrailleDot.DOT_NONE
                for (key in keyIndices) {
                    dots = dots or BrailleDot.keyToRightDot(key)
                }
                if (isHalfSpace && dots != BrailleDot.DOT_NONE) {
                    dots = dots or BrailleDot.DOT_8
                }
                dots
            }

            val fullCode = leftDots or rightDots
            // ストロークをリセット
            currentStep = BrailleStrokeStep.FIRST_STROKE
            leftDots = BrailleDot.DOT_NONE

            // 8点コードから文字・操作を解決
            resolveFullCode(fullCode)
        }
    }

    private fun applyEnglishCaps(text: String): String {
        return when (englishCapsState) {
            1 -> {
                englishCapsState = 0
                text.uppercase()
            }
            2 -> text.uppercase()
            else -> text
        }
    }

    private fun resolveFullCode(fullCode: Int): BrailleInputResult {
        // 空マス（2連続ハンスペース）の場合 -> スペース
        if (fullCode == BrailleDot.DOT_NONE) {
            currentPrefix = BraillePrefixState.NONE
            if (englishCapsState == 1) {
                englishCapsState = 0
            }
            return BrailleInputResult.Space()
        }

        return when (inputMode) {
            BrailleInputMode.JAPANESE -> {
                // 前置符の判定（現在前置符が未設定の場合）
                if (currentPrefix == BraillePrefixState.NONE) {
                    when (fullCode) {
                        BrailleTable.CODE_DAKUTEN -> {
                            currentPrefix = BraillePrefixState.DAKUTEN
                            return BrailleInputResult.PrefixSet(currentPrefix)
                        }
                        BrailleTable.CODE_HANDAKUTEN -> {
                            currentPrefix = BraillePrefixState.HANDAKUTEN
                            return BrailleInputResult.PrefixSet(currentPrefix)
                        }
                        BrailleTable.CODE_YOUON -> {
                            currentPrefix = BraillePrefixState.YOUON
                            return BrailleInputResult.PrefixSet(currentPrefix)
                        }
                        BrailleTable.CODE_YOU_DAKUTEN -> {
                            currentPrefix = BraillePrefixState.YOU_DAKUTEN
                            return BrailleInputResult.PrefixSet(currentPrefix)
                        }
                        BrailleTable.CODE_YOU_HANDAKUTEN -> {
                            currentPrefix = BraillePrefixState.YOU_HANDAKUTEN
                            return BrailleInputResult.PrefixSet(currentPrefix)
                        }
                        BrailleTable.CODE_SPECIAL_YOUON -> {
                            currentPrefix = BraillePrefixState.SPECIAL_YOUON
                            return BrailleInputResult.PrefixSet(currentPrefix)
                        }
                        BrailleTable.CODE_SPECIAL_YOU_DAKUTEN -> {
                            currentPrefix = BraillePrefixState.SPECIAL_YOU_DAKUTEN
                            return BrailleInputResult.PrefixSet(currentPrefix)
                        }
                        BrailleTable.CODE_YOU_SPECIAL_DAKUTEN -> {
                            currentPrefix = BraillePrefixState.YOU_SPECIAL_DAKUTEN
                            return BrailleInputResult.PrefixSet(currentPrefix)
                        }
                        BrailleTable.CODE_NUMBER_PREFIX -> {
                            inputMode = BrailleInputMode.NUMBER
                            return BrailleInputResult.PrefixSet(BraillePrefixState.NUMBER_MODE)
                        }
                        BrailleTable.CODE_FOREIGN_PREFIX -> {
                            inputMode = BrailleInputMode.ENGLISH
                            return BrailleInputResult.PrefixSet(BraillePrefixState.FOREIGN_MODE)
                        }
                    }
                }

                // 日本語仮名デコード
                val (char, nextPrefix) = BrailleTable.decodeJapanese(fullCode, currentPrefix)
                currentPrefix = nextPrefix
                if (char != null) {
                    BrailleInputResult.Character(char)
                } else {
                    BrailleInputResult.None
                }
            }

            BrailleInputMode.ENGLISH -> {
                when (currentPrefix) {
                    BraillePrefixState.NONE -> {
                        when (fullCode) {
                            BrailleTable.CODE_EN_DOT5_PREFIX -> {
                                currentPrefix = BraillePrefixState.ENGLISH_DOT5
                                return BrailleInputResult.PrefixSet(currentPrefix)
                            }
                            BrailleTable.CODE_EN_EQUALS_PREFIX -> {
                                currentPrefix = BraillePrefixState.ENGLISH_EQUALS
                                return BrailleInputResult.PrefixSet(currentPrefix)
                            }
                            BrailleTable.CODE_EN_LESS_PREFIX -> {
                                currentPrefix = BraillePrefixState.ENGLISH_LESS
                                return BrailleInputResult.PrefixSet(currentPrefix)
                            }
                            BrailleTable.CODE_EN_GREATER_PREFIX -> {
                                currentPrefix = BraillePrefixState.ENGLISH_GREATER
                                return BrailleInputResult.PrefixSet(currentPrefix)
                            }
                            BrailleTable.CODE_EN_CAPS -> {
                                return if (englishCapsState == 1) {
                                    englishCapsState = 2
                                    BrailleInputResult.PrefixSet(BraillePrefixState.ENGLISH_CAPS_LOCK_ON)
                                } else {
                                    englishCapsState = 1
                                    BrailleInputResult.PrefixSet(BraillePrefixState.ENGLISH_CAPS)
                                }
                            }
                            BrailleTable.CODE_EN_CAPS_LOCK_ON -> {
                                englishCapsState = 2
                                return BrailleInputResult.PrefixSet(BraillePrefixState.ENGLISH_CAPS_LOCK_ON)
                            }
                            BrailleTable.CODE_EN_CAPS_LOCK_OFF -> {
                                englishCapsState = 0
                                return BrailleInputResult.PrefixSet(BraillePrefixState.ENGLISH_CAPS_LOCK_OFF)
                            }
                            BrailleTable.CODE_EN_JAPANESE_MODE -> {
                                if (englishCapsState == 1) englishCapsState = 0
                                inputMode = BrailleInputMode.JAPANESE
                                return BrailleInputResult.PrefixSet(BraillePrefixState.JAPANESE_MODE)
                            }
                        }
                        val char = BrailleTable.ENGLISH_MAP[fullCode]
                        if (char != null) {
                            BrailleInputResult.Character(applyEnglishCaps(char))
                        } else {
                            BrailleInputResult.None
                        }
                    }

                    BraillePrefixState.ENGLISH_DOT5 -> {
                        currentPrefix = BraillePrefixState.NONE
                        val char = BrailleTable.ENGLISH_DOT5_MAP[fullCode]
                        if (char != null) {
                            BrailleInputResult.Character(applyEnglishCaps(char))
                        } else {
                            BrailleInputResult.None
                        }
                    }

                    BraillePrefixState.ENGLISH_EQUALS -> {
                        currentPrefix = BraillePrefixState.NONE
                        if (fullCode == BrailleTable.CODE_EN_EQUALS_PREFIX) {
                            BrailleInputResult.Character(applyEnglishCaps("="))
                        } else {
                            BrailleInputResult.None
                        }
                    }

                    BraillePrefixState.ENGLISH_LESS -> {
                        currentPrefix = BraillePrefixState.NONE
                        if (fullCode == BrailleTable.CODE_EN_LESS_PREFIX) {
                            BrailleInputResult.Character(applyEnglishCaps("<"))
                        } else {
                            BrailleInputResult.None
                        }
                    }

                    BraillePrefixState.ENGLISH_GREATER -> {
                        currentPrefix = BraillePrefixState.NONE
                        if (fullCode == BrailleTable.CODE_EN_GREATER_PREFIX) {
                            BrailleInputResult.Character(applyEnglishCaps(">"))
                        } else {
                            BrailleInputResult.None
                        }
                    }

                    else -> {
                        currentPrefix = BraillePrefixState.NONE
                        val char = BrailleTable.ENGLISH_MAP[fullCode]
                        if (char != null) {
                            BrailleInputResult.Character(applyEnglishCaps(char))
                        } else {
                            BrailleInputResult.None
                        }
                    }
                }
            }

            BrailleInputMode.NUMBER -> {
                when (currentPrefix) {
                    BraillePrefixState.NONE -> {
                        when (fullCode) {
                            BrailleTable.CODE_NUM_DOT5_PREFIX -> {
                                currentPrefix = BraillePrefixState.NUMBER_DOT5
                                return BrailleInputResult.PrefixSet(currentPrefix)
                            }
                            BrailleTable.CODE_NUM_EQUALS_PREFIX -> {
                                currentPrefix = BraillePrefixState.NUMBER_EQUALS
                                return BrailleInputResult.PrefixSet(currentPrefix)
                            }
                            BrailleTable.CODE_NUM_DOT4_PREFIX -> {
                                currentPrefix = BraillePrefixState.NUMBER_DOT4
                                return BrailleInputResult.PrefixSet(currentPrefix)
                            }
                            BrailleTable.CODE_NUM_UNIT_PREFIX -> {
                                currentPrefix = BraillePrefixState.NUMBER_UNIT
                                return BrailleInputResult.PrefixSet(currentPrefix)
                            }
                            BrailleTable.CODE_NUM_GREEK_PREFIX -> {
                                currentPrefix = BraillePrefixState.NUMBER_GREEK
                                return BrailleInputResult.PrefixSet(currentPrefix)
                            }
                        }
                        val char = BrailleTable.NUMBER_MAP[fullCode]
                        if (char != null) {
                            BrailleInputResult.Character(char)
                        } else {
                            BrailleInputResult.None
                        }
                    }

                    BraillePrefixState.NUMBER_DOT5 -> {
                        currentPrefix = BraillePrefixState.NONE
                        val char = BrailleTable.NUMBER_DOT5_MAP[fullCode]
                        if (char != null) {
                            BrailleInputResult.Character(char)
                        } else {
                            BrailleInputResult.None
                        }
                    }

                    BraillePrefixState.NUMBER_EQUALS -> {
                        currentPrefix = BraillePrefixState.NONE
                        val char = BrailleTable.NUMBER_EQUALS_MAP[fullCode]
                        if (char != null) {
                            BrailleInputResult.Character(char)
                        } else {
                            BrailleInputResult.None
                        }
                    }

                    BraillePrefixState.NUMBER_DOT4 -> {
                        currentPrefix = BraillePrefixState.NONE
                        val char = BrailleTable.NUMBER_DOT4_MAP[fullCode]
                        if (char != null) {
                            BrailleInputResult.Character(char)
                        } else {
                            BrailleInputResult.None
                        }
                    }

                    BraillePrefixState.NUMBER_UNIT -> {
                        currentPrefix = BraillePrefixState.NONE
                        val char = BrailleTable.NUMBER_UNIT_MAP[fullCode]
                        if (char != null) {
                            BrailleInputResult.Character(char)
                        } else {
                            BrailleInputResult.None
                        }
                    }

                    BraillePrefixState.NUMBER_GREEK -> {
                        currentPrefix = BraillePrefixState.NONE
                        val char = BrailleTable.NUMBER_GREEK_MAP[fullCode]
                        if (char != null) {
                            BrailleInputResult.Character(char)
                        } else {
                            BrailleInputResult.None
                        }
                    }

                    else -> {
                        currentPrefix = BraillePrefixState.NONE
                        val char = BrailleTable.NUMBER_MAP[fullCode]
                        if (char != null) {
                            BrailleInputResult.Character(char)
                        } else {
                            BrailleInputResult.None
                        }
                    }
                }
            }
        }
    }

    /**
     * 1打目ストローク中であればリセットする
     * @param resetEnglishCaps 英語モードの1文字キャプス状態（englishCapsState == 1）もリセットする場合は true
     * @return 状態をリセットした場合は true、すでにリセット状態なら false
     */
    fun resetStroke(resetEnglishCaps: Boolean = true): Boolean {
        return if (currentStep == BrailleStrokeStep.SECOND_STROKE) {
            currentStep = BrailleStrokeStep.FIRST_STROKE
            leftDots = BrailleDot.DOT_NONE
            true
        } else if (currentPrefix != BraillePrefixState.NONE) {
            currentPrefix = BraillePrefixState.NONE
            true
        } else if (resetEnglishCaps && inputMode == BrailleInputMode.ENGLISH && englishCapsState == 1) {
            englishCapsState = 0
            true
        } else {
            false
        }
    }

    /**
     * モードを順番に切り替える (JAPANESE -> ENGLISH -> NUMBER -> JAPANESE)
     */
    fun switchMode(): BrailleInputMode {
        inputMode = when (inputMode) {
            BrailleInputMode.JAPANESE -> BrailleInputMode.ENGLISH
            BrailleInputMode.ENGLISH -> BrailleInputMode.NUMBER
            BrailleInputMode.NUMBER -> BrailleInputMode.JAPANESE
        }
        currentStep = BrailleStrokeStep.FIRST_STROKE
        leftDots = BrailleDot.DOT_NONE
        currentPrefix = BraillePrefixState.NONE
        if (englishCapsState == 1) {
            englishCapsState = 0
        }
        return inputMode
    }

    /**
     * 現在のプレビュー表示状態を取得
     */
    fun getPreviewState(): BraillePreviewState {
        return BraillePreviewState(
            step = currentStep,
            leftDots = leftDots,
            rightDots = BrailleDot.DOT_NONE,
            prefix = currentPrefix,
            mode = inputMode
        )
    }
}