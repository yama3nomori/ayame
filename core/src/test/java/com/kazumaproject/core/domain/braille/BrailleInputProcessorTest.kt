package com.kazumaproject.core.domain.braille

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BrailleInputProcessorTest {

    private lateinit var processor: BrailleInputProcessor

    @Before
    fun setUp() {
        processor = BrailleInputProcessor()
    }

    @Test
    fun testInputHiraganaA() {
        // 「あ」: ① (1打目: キー1, 2打目: ハンスペース)
        val result1 = processor.processStroke(isHalfSpace = false, keyIndices = setOf(1))
        assertTrue(result1 is BrailleInputResult.StrokeAdvance)
        assertEquals(BrailleStrokeStep.SECOND_STROKE, processor.currentStep)

        val result2 = processor.processStroke(isHalfSpace = true, keyIndices = emptySet())
        assertTrue(result2 is BrailleInputResult.Character)
        assertEquals("あ", (result2 as BrailleInputResult.Character).text)
        assertEquals(BrailleStrokeStep.FIRST_STROKE, processor.currentStep)
    }

    @Test
    fun testInputHiraganaI() {
        // 「い」: ①② (1打目: キー1 + キー2, 2打目: ハンスペース)
        val result1 = processor.processStroke(isHalfSpace = false, keyIndices = setOf(1, 2))
        assertTrue(result1 is BrailleInputResult.StrokeAdvance)

        val result2 = processor.processStroke(isHalfSpace = true, keyIndices = emptySet())
        assertTrue(result2 is BrailleInputResult.Character)
        assertEquals("い", (result2 as BrailleInputResult.Character).text)
    }

    @Test
    fun testInputHiraganaU() {
        // 「う」: ①④ (1打目: キー1, 2打目: キー1)
        val result1 = processor.processStroke(isHalfSpace = false, keyIndices = setOf(1))
        assertTrue(result1 is BrailleInputResult.StrokeAdvance)

        val result2 = processor.processStroke(isHalfSpace = false, keyIndices = setOf(1))
        assertTrue(result2 is BrailleInputResult.Character)
        assertEquals("う", (result2 as BrailleInputResult.Character).text)
    }

    @Test
    fun testInputHiraganaKa() {
        // 「か」: ①⑥ (1打目: キー1, 2打目: キー3)
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(1))
        val result = processor.processStroke(isHalfSpace = false, keyIndices = setOf(3))
        assertTrue(result is BrailleInputResult.Character)
        assertEquals("か", (result as BrailleInputResult.Character).text)
    }

    @Test
    fun testInputDakutenGa() {
        // 濁点符: ⑤ (1打目: ハンスペース, 2打目: キー2)
        val prefix1 = processor.processStroke(isHalfSpace = true, keyIndices = emptySet())
        assertTrue(prefix1 is BrailleInputResult.StrokeAdvance)
        val prefix2 = processor.processStroke(isHalfSpace = false, keyIndices = setOf(2))
        assertTrue(prefix2 is BrailleInputResult.PrefixSet)
        assertEquals(BraillePrefixState.DAKUTEN, (prefix2 as BrailleInputResult.PrefixSet).prefix)

        // 次に「か」(①⑥)
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(1))
        val result = processor.processStroke(isHalfSpace = false, keyIndices = setOf(3))
        assertTrue(result is BrailleInputResult.Character)
        assertEquals("が", (result as BrailleInputResult.Character).text)
        assertEquals(BraillePrefixState.NONE, processor.currentPrefix)
    }

    @Test
    fun testInputHandakutenPa() {
        // 半濁点符: ⑥ (1打目: ハンスペース, 2打目: キー3)
        processor.processStroke(isHalfSpace = true, keyIndices = emptySet())
        val prefix = processor.processStroke(isHalfSpace = false, keyIndices = setOf(3))
        assertTrue(prefix is BrailleInputResult.PrefixSet)
        assertEquals(BraillePrefixState.HANDAKUTEN, (prefix as BrailleInputResult.PrefixSet).prefix)

        // 「は」(①③⑥: 1打目=1,3 / 2打目=3)
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(1, 3))
        val result = processor.processStroke(isHalfSpace = false, keyIndices = setOf(3))
        assertTrue(result is BrailleInputResult.Character)
        assertEquals("ぱ", (result as BrailleInputResult.Character).text)
    }

    @Test
    fun testInputYouonKya() {
        // 拗音符: ④ (1打目: ハンスペース, 2打目: キー1)
        processor.processStroke(isHalfSpace = true, keyIndices = emptySet())
        val prefix = processor.processStroke(isHalfSpace = false, keyIndices = setOf(1))
        assertTrue(prefix is BrailleInputResult.PrefixSet)
        assertEquals(BraillePrefixState.YOUON, (prefix as BrailleInputResult.PrefixSet).prefix)

        // 「き」(①②⑥: 1打目=1,2 / 2打目=3)
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(1, 2))
        val result = processor.processStroke(isHalfSpace = false, keyIndices = setOf(3))
        assertTrue(result is BrailleInputResult.Character)
        assertEquals("きゃ", (result as BrailleInputResult.Character).text)
    }

    @Test
    fun testDoubleHalfSpaceOutputsSpace() {
        // 1打目: ハンスペース, 2打目: ハンスペース -> スペース
        processor.processStroke(isHalfSpace = true, keyIndices = emptySet())
        val result = processor.processStroke(isHalfSpace = true, keyIndices = emptySet())
        assertTrue(result is BrailleInputResult.Space)
    }

    @Test
    fun testResetStroke() {
        // 1打目を入力
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(1))
        assertEquals(BrailleStrokeStep.SECOND_STROKE, processor.currentStep)

        // リセット実行
        val resetResult = processor.resetStroke()
        assertTrue(resetResult)
        assertEquals(BrailleStrokeStep.FIRST_STROKE, processor.currentStep)
        assertEquals(BrailleDot.DOT_NONE, processor.leftDots)
    }

    @Test
    fun testResetStrokeEnglishCapsOption() {
        processor.inputMode = BrailleInputMode.ENGLISH
        processor.englishCapsState = 1

        // resetEnglishCaps = false の場合はキャプス状態を維持する（上スワイプのキャプス切替用）
        val keepResult = processor.resetStroke(resetEnglishCaps = false)
        assertEquals(false, keepResult)
        assertEquals(1, processor.englishCapsState)

        // デフォルト（resetEnglishCaps = true）の場合はキャプス状態をリセットする（削除スワイプ用）
        val resetResult = processor.resetStroke()
        assertTrue(resetResult)
        assertEquals(0, processor.englishCapsState)
    }

    @Test
    fun testEnglishMode() {
        processor.switchMode() // JAPANESE -> ENGLISH
        assertEquals(BrailleInputMode.ENGLISH, processor.inputMode)

        // 'c': ①④ (1打目: 1, 2打目: 1)
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(1))
        val result = processor.processStroke(isHalfSpace = false, keyIndices = setOf(1))
        assertTrue(result is BrailleInputResult.Character)
        assertEquals("c", (result as BrailleInputResult.Character).text)
    }

    @Test
    fun testNumberMode() {
        processor.switchMode() // ENGLISH
        processor.switchMode() // NUMBER
        assertEquals(BrailleInputMode.NUMBER, processor.inputMode)

        // '3': ①④ (1打目: 1, 2打目: 1)
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(1))
        val result = processor.processStroke(isHalfSpace = false, keyIndices = setOf(1))
        assertTrue(result is BrailleInputResult.Character)
        assertEquals("3", (result as BrailleInputResult.Character).text)
    }

    @Test
    fun testJapaneseToutenAndForeignPrefixDoNotCollide() {
        // 読点「、」: ⑤⑥⑧ (1打目: ハンスペース単独, 2打目: キー2+3+ハンスペース同時押し)
        val step1 = processor.processStroke(isHalfSpace = true, keyIndices = emptySet())
        assertTrue(step1 is BrailleInputResult.StrokeAdvance)
        val touten = processor.processStroke(isHalfSpace = true, keyIndices = setOf(2, 3))
        assertTrue(touten is BrailleInputResult.Character)
        assertEquals("、", (touten as BrailleInputResult.Character).text)
        assertEquals(BrailleInputMode.JAPANESE, processor.inputMode)

        // 外字符: ⑤⑥ (1打目: ハンスペース単独, 2打目: キー2+3) -> 英語モードへ切替
        processor.processStroke(isHalfSpace = true, keyIndices = emptySet())
        val foreign = processor.processStroke(isHalfSpace = false, keyIndices = setOf(2, 3))
        assertTrue(foreign is BrailleInputResult.PrefixSet)
        assertEquals(BraillePrefixState.FOREIGN_MODE, (foreign as BrailleInputResult.PrefixSet).prefix)
        assertEquals(BrailleInputMode.ENGLISH, processor.inputMode)
    }

    @Test
    fun testJapaneseMoHyphenEqualsAndBrackets() {
        // 「も」: ②③④⑤⑥ (1打目: 2+3, 2打目: 1+2+3)
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(2, 3))
        val mo = processor.processStroke(isHalfSpace = false, keyIndices = setOf(1, 2, 3))
        assertEquals("も", (mo as BrailleInputResult.Character).text)

        // 「－」: ③⑥ (1打目: 3, 2打目: 3)
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(3))
        val hyphen = processor.processStroke(isHalfSpace = false, keyIndices = setOf(3))
        assertEquals("－", (hyphen as BrailleInputResult.Character).text)

        // 「＝」: ②③⑤⑥ (1打目: 2+3, 2打目: 2+3)
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(2, 3))
        val equals = processor.processStroke(isHalfSpace = false, keyIndices = setOf(2, 3))
        assertEquals("＝", (equals as BrailleInputResult.Character).text)

        // 「「」: ③⑥⑦ (1打目: 3+ハンスペース, 2打目: 3)
        processor.processStroke(isHalfSpace = true, keyIndices = setOf(3))
        val openCorner = processor.processStroke(isHalfSpace = false, keyIndices = setOf(3))
        assertEquals("「", (openCorner as BrailleInputResult.Character).text)

        // 「」」: ③⑥⑧ (1打目: 3, 2打目: 3+ハンスペース)
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(3))
        val closeCorner = processor.processStroke(isHalfSpace = true, keyIndices = setOf(3))
        assertEquals("」", (closeCorner as BrailleInputResult.Character).text)

        // 「（」: ②③⑤⑥⑦ (1打目: 2+3+ハンスペース, 2打目: 2+3)
        processor.processStroke(isHalfSpace = true, keyIndices = setOf(2, 3))
        val openParen = processor.processStroke(isHalfSpace = false, keyIndices = setOf(2, 3))
        assertEquals("（", (openParen as BrailleInputResult.Character).text)

        // 「）」: ②③⑤⑥⑧ (1打目: 2+3, 2打目: 2+3+ハンスペース)
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(2, 3))
        val closeParen = processor.processStroke(isHalfSpace = true, keyIndices = setOf(2, 3))
        assertEquals("）", (closeParen as BrailleInputResult.Character).text)
    }

    @Test
    fun testJapaneseDot7AndDot8CombinedSymbols() {
        // 「：」: ②⑤⑦⑧ (1打目: 2+ハンスペース, 2打目: 2+ハンスペース)
        val step1 = processor.processStroke(isHalfSpace = true, keyIndices = setOf(2))
        assertEquals(
            BrailleDot.DOT_2 or BrailleDot.DOT_7,
            (step1 as BrailleInputResult.StrokeAdvance).leftDots
        )
        val colon = processor.processStroke(isHalfSpace = true, keyIndices = setOf(2))
        assertEquals("：", (colon as BrailleInputResult.Character).text)

        // 「『」: ②③⑥⑦ (1打目: 2+3+ハンスペース, 2打目: 3)
        processor.processStroke(isHalfSpace = true, keyIndices = setOf(2, 3))
        val openDoubleCorner = processor.processStroke(isHalfSpace = false, keyIndices = setOf(3))
        assertEquals("『", (openDoubleCorner as BrailleInputResult.Character).text)

        // 「』」: ②③⑥⑧ (1打目: 2+3, 2打目: 3+ハンスペース)
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(2, 3))
        val closeDoubleCorner = processor.processStroke(isHalfSpace = true, keyIndices = setOf(3))
        assertEquals("』", (closeDoubleCorner as BrailleInputResult.Character).text)

        // 「【」: ③⑤⑥⑦ (1打目: 3+ハンスペース, 2打目: 2+3)
        processor.processStroke(isHalfSpace = true, keyIndices = setOf(3))
        val openBlackBracket = processor.processStroke(isHalfSpace = false, keyIndices = setOf(2, 3))
        assertEquals("【", (openBlackBracket as BrailleInputResult.Character).text)

        // 「】」: ③⑤⑥⑧ (1打目: 3, 2打目: 2+3+ハンスペース)
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(3))
        val closeBlackBracket = processor.processStroke(isHalfSpace = true, keyIndices = setOf(2, 3))
        assertEquals("】", (closeBlackBracket as BrailleInputResult.Character).text)

        // 「［」: ②⑥⑦ / 「］」: ③⑤⑧
        processor.processStroke(isHalfSpace = true, keyIndices = setOf(2))
        val openSquare = processor.processStroke(isHalfSpace = false, keyIndices = setOf(3))
        assertEquals("［", (openSquare as BrailleInputResult.Character).text)

        processor.processStroke(isHalfSpace = false, keyIndices = setOf(3))
        val closeSquare = processor.processStroke(isHalfSpace = true, keyIndices = setOf(2))
        assertEquals("］", (closeSquare as BrailleInputResult.Character).text)

        // 「。」: ②⑤⑥⑧ / 「？」: ②⑥⑧ / 「÷」: ③④⑦ / 「／」: ③④⑧
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(2))
        val kuten = processor.processStroke(isHalfSpace = true, keyIndices = setOf(2, 3))
        assertEquals("。", (kuten as BrailleInputResult.Character).text)

        processor.processStroke(isHalfSpace = false, keyIndices = setOf(2))
        val question = processor.processStroke(isHalfSpace = true, keyIndices = setOf(3))
        assertEquals("？", (question as BrailleInputResult.Character).text)

        processor.processStroke(isHalfSpace = true, keyIndices = setOf(3))
        val divide = processor.processStroke(isHalfSpace = false, keyIndices = setOf(1))
        assertEquals("÷", (divide as BrailleInputResult.Character).text)

        processor.processStroke(isHalfSpace = false, keyIndices = setOf(3))
        val slash = processor.processStroke(isHalfSpace = true, keyIndices = setOf(1))
        assertEquals("／", (slash as BrailleInputResult.Character).text)
    }

    @Test
    fun testJapaneseSpecialSounds() {
        val kanaToCode = BrailleTable.JAPANESE_KANA_MAP.entries.associate { (k, v) -> v to k }

        // 特殊音・合拗音 (前置符 ②⑥ + 基本仮名): うぃ・うぇ・ふぁ・くぁ・つぁ・とぅ 等
        for ((baseKana, expected) in BrailleTable.SPECIAL_YOUON_MAP) {
            val baseCode = requireNotNull(kanaToCode[baseKana]) { "Missing kana $baseKana" }
            val p1 = inputCell(processor, BrailleTable.CODE_SPECIAL_YOUON)
            assertTrue(p1 is BrailleInputResult.PrefixSet)
            assertEquals(BraillePrefixState.SPECIAL_YOUON, (p1 as BrailleInputResult.PrefixSet).prefix)
            val p2 = inputCell(processor, baseCode)
            assertEquals(expected, (p2 as BrailleInputResult.Character).text)
            assertEquals(BraillePrefixState.NONE, processor.currentPrefix)
        }

        // 特殊濁音・合拗濁音 (前置符 ②⑤⑥ + 基本仮名): ゔぁ〜ゔぉ・ぐぁ〜ぐぉ・どぅ
        for ((baseKana, expected) in BrailleTable.SPECIAL_YOU_DAKUTEN_MAP) {
            val baseCode = requireNotNull(kanaToCode[baseKana]) { "Missing kana $baseKana" }
            val p1 = inputCell(processor, BrailleTable.CODE_SPECIAL_YOU_DAKUTEN)
            assertTrue(p1 is BrailleInputResult.PrefixSet)
            assertEquals(BraillePrefixState.SPECIAL_YOU_DAKUTEN, (p1 as BrailleInputResult.PrefixSet).prefix)
            val p2 = inputCell(processor, baseCode)
            assertEquals(expected, (p2 as BrailleInputResult.Character).text)
            assertEquals(BraillePrefixState.NONE, processor.currentPrefix)
        }

        // 特殊拗濁音 (前置符 ④⑤⑥ + 基本仮名): でゅ・ゔゃ・ゔゅ・ゔょ
        for ((baseKana, expected) in BrailleTable.YOU_SPECIAL_DAKUTEN_MAP) {
            val baseCode = requireNotNull(kanaToCode[baseKana]) { "Missing kana $baseKana" }
            val p1 = inputCell(processor, BrailleTable.CODE_YOU_SPECIAL_DAKUTEN)
            assertTrue(p1 is BrailleInputResult.PrefixSet)
            assertEquals(BraillePrefixState.YOU_SPECIAL_DAKUTEN, (p1 as BrailleInputResult.PrefixSet).prefix)
            val p2 = inputCell(processor, baseCode)
            assertEquals(expected, (p2 as BrailleInputResult.Character).text)
            assertEquals(BraillePrefixState.NONE, processor.currentPrefix)
        }

        // アンダースコア「＿」: ④⑤⑥⑧ (前置符 ④⑤⑥ と競合しないこと)
        val underscore = inputCell(
            processor,
            BrailleDot.DOT_4 or BrailleDot.DOT_5 or BrailleDot.DOT_6 or BrailleDot.DOT_8
        )
        assertEquals("＿", (underscore as BrailleInputResult.Character).text)

        // 拗音・拗濁音・拗半濁音系の特殊音 (いぇ・すぃ・てぃ・ずぃ・でぃ・てゅ・ふゃ・ふゅ・ふょ)
        val otherSpecialCases = listOf(
            Triple(BrailleTable.CODE_YOUON, "え", "いぇ"),
            Triple(BrailleTable.CODE_YOUON, "し", "すぃ"),
            Triple(BrailleTable.CODE_YOUON, "ち", "てぃ"),
            Triple(BrailleTable.CODE_YOU_DAKUTEN, "し", "ずぃ"),
            Triple(BrailleTable.CODE_YOU_DAKUTEN, "ち", "でぃ"),
            Triple(BrailleTable.CODE_YOU_DAKUTEN, "つ", "ぢゅ"),
            Triple(BrailleTable.CODE_YOU_DAKUTEN, "あ", "ぁ"),
            Triple(BrailleTable.CODE_YOU_DAKUTEN, "い", "ぃ"),
            Triple(BrailleTable.CODE_YOU_DAKUTEN, "う", "ぅ"),
            Triple(BrailleTable.CODE_YOU_DAKUTEN, "え", "ぇ"),
            Triple(BrailleTable.CODE_YOU_DAKUTEN, "お", "ぉ"),
            Triple(BrailleTable.CODE_YOU_DAKUTEN, "や", "ゃ"),
            Triple(BrailleTable.CODE_YOU_DAKUTEN, "ゆ", "ゅ"),
            Triple(BrailleTable.CODE_YOU_DAKUTEN, "よ", "ょ"),
            Triple(BrailleTable.CODE_YOU_HANDAKUTEN, "つ", "てゅ"),
            Triple(BrailleTable.CODE_YOU_HANDAKUTEN, "や", "ふゃ"),
            Triple(BrailleTable.CODE_YOU_HANDAKUTEN, "ゆ", "ふゅ"),
            Triple(BrailleTable.CODE_YOU_HANDAKUTEN, "よ", "ふょ")
        )
        for ((prefixCode, baseKana, expected) in otherSpecialCases) {
            val baseCode = requireNotNull(kanaToCode[baseKana]) { "Missing kana $baseKana" }
            val p1 = inputCell(processor, prefixCode)
            assertTrue(p1 is BrailleInputResult.PrefixSet)
            val p2 = inputCell(processor, baseCode)
            assertEquals(expected, (p2 as BrailleInputResult.Character).text)
            assertEquals(BraillePrefixState.NONE, processor.currentPrefix)
        }
    }

    private fun inputCell(p: BrailleInputProcessor, code: Int): BrailleInputResult {
        val leftKeys = mutableSetOf<Int>()
        if ((code and BrailleDot.DOT_1) != 0) leftKeys.add(1)
        if ((code and BrailleDot.DOT_2) != 0) leftKeys.add(2)
        if ((code and BrailleDot.DOT_3) != 0) leftKeys.add(3)
        val hasDot7 = (code and BrailleDot.DOT_7) != 0

        val rightKeys = mutableSetOf<Int>()
        if ((code and BrailleDot.DOT_4) != 0) rightKeys.add(1)
        if ((code and BrailleDot.DOT_5) != 0) rightKeys.add(2)
        if ((code and BrailleDot.DOT_6) != 0) rightKeys.add(3)
        val hasDot8 = (code and BrailleDot.DOT_8) != 0

        val r1 = p.processStroke(isHalfSpace = leftKeys.isEmpty() || hasDot7, keyIndices = leftKeys)
        assertTrue(r1 is BrailleInputResult.StrokeAdvance)
        return p.processStroke(isHalfSpace = rightKeys.isEmpty() || hasDot8, keyIndices = rightKeys)
    }

    @Test
    fun testEnglishJapaneseComputerBrailleSymbols() {
        processor.inputMode = BrailleInputMode.ENGLISH

        // 1マス記号（情報処理用点字）
        assertEquals("@", (inputCell(processor, BrailleDot.DOT_2 or BrailleDot.DOT_4 or BrailleDot.DOT_6) as BrailleInputResult.Character).text)
        assertEquals("#", (inputCell(processor, BrailleDot.DOT_1 or BrailleDot.DOT_4 or BrailleDot.DOT_6) as BrailleInputResult.Character).text)
        assertEquals("\\", (inputCell(processor, BrailleDot.DOT_1 or BrailleDot.DOT_2 or BrailleDot.DOT_4 or BrailleDot.DOT_6) as BrailleInputResult.Character).text)
        assertEquals("$", (inputCell(processor, BrailleDot.DOT_1 or BrailleDot.DOT_4 or BrailleDot.DOT_5 or BrailleDot.DOT_6) as BrailleInputResult.Character).text)
        assertEquals("%", (inputCell(processor, BrailleDot.DOT_1 or BrailleDot.DOT_2 or BrailleDot.DOT_4 or BrailleDot.DOT_5 or BrailleDot.DOT_6) as BrailleInputResult.Character).text)
        assertEquals("|", (inputCell(processor, BrailleDot.DOT_1 or BrailleDot.DOT_2 or BrailleDot.DOT_5 or BrailleDot.DOT_6) as BrailleInputResult.Character).text)
        assertEquals("\"", (inputCell(processor, BrailleDot.DOT_2 or BrailleDot.DOT_3 or BrailleDot.DOT_5 or BrailleDot.DOT_6) as BrailleInputResult.Character).text)
        assertEquals("(", (inputCell(processor, BrailleDot.DOT_2 or BrailleDot.DOT_3 or BrailleDot.DOT_6) as BrailleInputResult.Character).text)
        assertEquals(")", (inputCell(processor, BrailleDot.DOT_3 or BrailleDot.DOT_5 or BrailleDot.DOT_6) as BrailleInputResult.Character).text)
        assertEquals("[", (inputCell(processor, BrailleDot.DOT_1 or BrailleDot.DOT_2 or BrailleDot.DOT_3 or BrailleDot.DOT_5 or BrailleDot.DOT_6) as BrailleInputResult.Character).text)
        assertEquals("]", (inputCell(processor, BrailleDot.DOT_2 or BrailleDot.DOT_3 or BrailleDot.DOT_4 or BrailleDot.DOT_5 or BrailleDot.DOT_6) as BrailleInputResult.Character).text)
        assertEquals("{", (inputCell(processor, BrailleDot.DOT_1 or BrailleDot.DOT_2 or BrailleDot.DOT_6) as BrailleInputResult.Character).text)
        assertEquals("}", (inputCell(processor, BrailleDot.DOT_3 or BrailleDot.DOT_4 or BrailleDot.DOT_5) as BrailleInputResult.Character).text)

        // 2マス記号（前置符 ⑤ + 2マス目: : ? ` _ ~）
        val dot5Cases = listOf(
            BrailleDot.DOT_2 to ":",
            (BrailleDot.DOT_2 or BrailleDot.DOT_3 or BrailleDot.DOT_6) to "?",
            (BrailleDot.DOT_1 or BrailleDot.DOT_5) to "`",
            (BrailleDot.DOT_3 or BrailleDot.DOT_6) to "_",
            (BrailleDot.DOT_1 or BrailleDot.DOT_4) to "~"
        )
        for ((secondCell, expected) in dot5Cases) {
            val p1 = inputCell(processor, BrailleTable.CODE_EN_DOT5_PREFIX)
            assertTrue(p1 is BrailleInputResult.PrefixSet)
            assertEquals(BraillePrefixState.ENGLISH_DOT5, (p1 as BrailleInputResult.PrefixSet).prefix)
            val p2 = inputCell(processor, secondCell)
            assertEquals(expected, (p2 as BrailleInputResult.Character).text)
            assertEquals(BraillePrefixState.NONE, processor.currentPrefix)
        }

        // 2マス記号（同一マス2回: = < >）
        val repeatCases = listOf(
            Triple(BrailleTable.CODE_EN_EQUALS_PREFIX, BraillePrefixState.ENGLISH_EQUALS, "="),
            Triple(BrailleTable.CODE_EN_LESS_PREFIX, BraillePrefixState.ENGLISH_LESS, "<"),
            Triple(BrailleTable.CODE_EN_GREATER_PREFIX, BraillePrefixState.ENGLISH_GREATER, ">")
        )
        for ((cell, expectedPrefix, expectedChar) in repeatCases) {
            val p1 = inputCell(processor, cell)
            assertTrue(p1 is BrailleInputResult.PrefixSet)
            assertEquals(expectedPrefix, (p1 as BrailleInputResult.PrefixSet).prefix)
            val p2 = inputCell(processor, cell)
            assertEquals(expectedChar, (p2 as BrailleInputResult.Character).text)
            assertEquals(BraillePrefixState.NONE, processor.currentPrefix)
        }

        // 英語モード: キャプス (⑥), キャプスロックオン (⑥⑥ / ⑥⑧), キャプスロックオフ (⑤⑥)
        val caps = inputCell(processor, BrailleTable.CODE_EN_CAPS)
        assertTrue(caps is BrailleInputResult.PrefixSet)
        assertEquals(BraillePrefixState.ENGLISH_CAPS, (caps as BrailleInputResult.PrefixSet).prefix)
        assertEquals(1, processor.englishCapsState)
        assertEquals("A", (inputCell(processor, BrailleDot.DOT_1) as BrailleInputResult.Character).text)
        assertEquals(0, processor.englishCapsState)
        assertEquals("b", (inputCell(processor, BrailleDot.DOT_1 or BrailleDot.DOT_2) as BrailleInputResult.Character).text)

        // ⑥ → ⑥ でキャプスロックオン
        assertEquals(
            BraillePrefixState.ENGLISH_CAPS,
            (inputCell(processor, BrailleTable.CODE_EN_CAPS) as BrailleInputResult.PrefixSet).prefix
        )
        assertEquals(
            BraillePrefixState.ENGLISH_CAPS_LOCK_ON,
            (inputCell(processor, BrailleTable.CODE_EN_CAPS) as BrailleInputResult.PrefixSet).prefix
        )
        assertEquals(2, processor.englishCapsState)
        assertEquals("A", (inputCell(processor, BrailleDot.DOT_1) as BrailleInputResult.Character).text)
        assertEquals("B", (inputCell(processor, BrailleDot.DOT_1 or BrailleDot.DOT_2) as BrailleInputResult.Character).text)

        // ⑤⑥ でキャプスロックオフ
        assertEquals(
            BraillePrefixState.ENGLISH_CAPS_LOCK_OFF,
            (inputCell(processor, BrailleTable.CODE_EN_CAPS_LOCK_OFF) as BrailleInputResult.PrefixSet).prefix
        )
        assertEquals(0, processor.englishCapsState)
        assertEquals("a", (inputCell(processor, BrailleDot.DOT_1) as BrailleInputResult.Character).text)

        // ⑥⑧ でキャプスロックオン -> ⑤⑥ でオフ
        assertEquals(
            BraillePrefixState.ENGLISH_CAPS_LOCK_ON,
            (inputCell(processor, BrailleTable.CODE_EN_CAPS_LOCK_ON) as BrailleInputResult.PrefixSet).prefix
        )
        assertEquals(2, processor.englishCapsState)
        assertEquals("C", (inputCell(processor, BrailleDot.DOT_1 or BrailleDot.DOT_4) as BrailleInputResult.Character).text)
        assertEquals(
            BraillePrefixState.ENGLISH_CAPS_LOCK_OFF,
            (inputCell(processor, BrailleTable.CODE_EN_CAPS_LOCK_OFF) as BrailleInputResult.PrefixSet).prefix
        )
        assertEquals(0, processor.englishCapsState)

        // 英語モード -> 日本語モード切替 (④⑤⑥)
        val toJa = inputCell(processor, BrailleTable.CODE_EN_JAPANESE_MODE)
        assertTrue(toJa is BrailleInputResult.PrefixSet)
        assertEquals(BraillePrefixState.JAPANESE_MODE, (toJa as BrailleInputResult.PrefixSet).prefix)
        assertEquals(BrailleInputMode.JAPANESE, processor.inputMode)
        assertEquals(BraillePrefixState.NONE, processor.currentPrefix)
        val kanaA = inputCell(processor, BrailleDot.DOT_1)
        assertEquals("あ", (kanaA as BrailleInputResult.Character).text)

        // 数字モード（日本の算数・数学・理科の点字記号）
        processor.inputMode = BrailleInputMode.NUMBER

        // 1マス基本記号: 小数点(②), 位取り点(③), +(②⑥), -(③⑤), /(③④), ^(④⑤), √(③④⑤), ((②③⑥), )(③⑤⑥)
        assertEquals(".", (inputCell(processor, BrailleDot.DOT_2) as BrailleInputResult.Character).text)
        assertEquals(",", (inputCell(processor, BrailleDot.DOT_3) as BrailleInputResult.Character).text)
        assertEquals("+", (inputCell(processor, BrailleDot.DOT_2 or BrailleDot.DOT_6) as BrailleInputResult.Character).text)
        assertEquals("-", (inputCell(processor, BrailleDot.DOT_3 or BrailleDot.DOT_5) as BrailleInputResult.Character).text)
        assertEquals("/", (inputCell(processor, BrailleDot.DOT_3 or BrailleDot.DOT_4) as BrailleInputResult.Character).text)
        assertEquals("^", (inputCell(processor, BrailleDot.DOT_4 or BrailleDot.DOT_5) as BrailleInputResult.Character).text)
        assertEquals("√", (inputCell(processor, BrailleDot.DOT_3 or BrailleDot.DOT_4 or BrailleDot.DOT_5) as BrailleInputResult.Character).text)
        assertEquals("(", (inputCell(processor, BrailleDot.DOT_2 or BrailleDot.DOT_3 or BrailleDot.DOT_6) as BrailleInputResult.Character).text)
        assertEquals(")", (inputCell(processor, BrailleDot.DOT_3 or BrailleDot.DOT_5 or BrailleDot.DOT_6) as BrailleInputResult.Character).text)

        // 2マス記号（全5種の前置符テーブルを網羅検証）
        assertEquals(24, BrailleTable.NUMBER_GREEK_MAP.size)
        val numberPrefixTables = listOf(
            Triple(BrailleTable.CODE_NUM_DOT5_PREFIX, BraillePrefixState.NUMBER_DOT5, BrailleTable.NUMBER_DOT5_MAP),
            Triple(BrailleTable.CODE_NUM_EQUALS_PREFIX, BraillePrefixState.NUMBER_EQUALS, BrailleTable.NUMBER_EQUALS_MAP),
            Triple(BrailleTable.CODE_NUM_DOT4_PREFIX, BraillePrefixState.NUMBER_DOT4, BrailleTable.NUMBER_DOT4_MAP),
            Triple(BrailleTable.CODE_NUM_UNIT_PREFIX, BraillePrefixState.NUMBER_UNIT, BrailleTable.NUMBER_UNIT_MAP),
            Triple(BrailleTable.CODE_NUM_GREEK_PREFIX, BraillePrefixState.NUMBER_GREEK, BrailleTable.NUMBER_GREEK_MAP)
        )
        for ((prefixCode, expectedPrefix, secondMap) in numberPrefixTables) {
            for ((secondCode, expectedChar) in secondMap) {
                val p1 = inputCell(processor, prefixCode)
                assertTrue(p1 is BrailleInputResult.PrefixSet)
                assertEquals(expectedPrefix, (p1 as BrailleInputResult.PrefixSet).prefix)
                val p2 = inputCell(processor, secondCode)
                assertEquals(expectedChar, (p2 as BrailleInputResult.Character).text)
                assertEquals(BraillePrefixState.NONE, processor.currentPrefix)
            }
        }
    }

    @Test
    fun testAllTableEntriesAreInputtableAndConflictFree() {
        val jpPrefixes = setOf(
            BrailleTable.CODE_DAKUTEN,
            BrailleTable.CODE_HANDAKUTEN,
            BrailleTable.CODE_YOUON,
            BrailleTable.CODE_YOU_DAKUTEN,
            BrailleTable.CODE_YOU_HANDAKUTEN,
            BrailleTable.CODE_SPECIAL_YOUON,
            BrailleTable.CODE_SPECIAL_YOU_DAKUTEN,
            BrailleTable.CODE_YOU_SPECIAL_DAKUTEN,
            BrailleTable.CODE_NUMBER_PREFIX,
            BrailleTable.CODE_FOREIGN_PREFIX
        )

        val enPrefixes = setOf(
            BrailleTable.CODE_EN_DOT5_PREFIX,
            BrailleTable.CODE_EN_EQUALS_PREFIX,
            BrailleTable.CODE_EN_LESS_PREFIX,
            BrailleTable.CODE_EN_GREATER_PREFIX,
            BrailleTable.CODE_EN_CAPS,
            BrailleTable.CODE_EN_CAPS_LOCK_ON,
            BrailleTable.CODE_EN_CAPS_LOCK_OFF,
            BrailleTable.CODE_EN_JAPANESE_MODE
        )

        val numPrefixes = setOf(
            BrailleTable.CODE_NUM_DOT5_PREFIX,
            BrailleTable.CODE_NUM_EQUALS_PREFIX,
            BrailleTable.CODE_NUM_DOT4_PREFIX,
            BrailleTable.CODE_NUM_UNIT_PREFIX,
            BrailleTable.CODE_NUM_GREEK_PREFIX
        )

        // 日本語テーブルの各コードが前置符と競合しないこと
        for ((code, ch) in BrailleTable.JAPANESE_KANA_MAP) {
            assertTrue("Japanese char '$ch' collides with prefix ($code)", code !in jpPrefixes)
        }

        // 英語テーブルの各コードが2マス記号前置符と競合しないこと
        for ((code, ch) in BrailleTable.ENGLISH_MAP) {
            assertTrue("English char '$ch' collides with 2-cell prefix ($code)", code !in enPrefixes)
        }

        // 数字テーブルの各コードが2マス記号前置符と競合しないこと
        for ((code, ch) in BrailleTable.NUMBER_MAP) {
            assertTrue("Number char '$ch' collides with 2-cell prefix ($code)", code !in numPrefixes)
        }

        // 英語モードで全ASCII記号32種が網羅されていること
        val allAsciiSymbols = "!\"#\$%&'()*+,-./:;<=>?@[\\]^_`{|}~"
        val coveredEnglishSymbols = BrailleTable.ENGLISH_MAP.values.toSet() +
            BrailleTable.ENGLISH_DOT5_MAP.values.toSet() +
            setOf("=", "<", ">")
        for (sym in allAsciiSymbols) {
            assertTrue("Missing ASCII symbol '$sym' in English mode", sym.toString() in coveredEnglishSymbols)
        }

        // 全モードの全エントリが processStroke で実際に入力でき、期待文字と一致すること
        val modeTables = listOf(
            BrailleInputMode.JAPANESE to BrailleTable.JAPANESE_KANA_MAP,
            BrailleInputMode.ENGLISH to BrailleTable.ENGLISH_MAP,
            BrailleInputMode.NUMBER to BrailleTable.NUMBER_MAP
        )

        for ((mode, table) in modeTables) {
            for ((code, expected) in table) {
                val leftKeys = mutableSetOf<Int>()
                if ((code and BrailleDot.DOT_1) != 0) leftKeys.add(1)
                if ((code and BrailleDot.DOT_2) != 0) leftKeys.add(2)
                if ((code and BrailleDot.DOT_3) != 0) leftKeys.add(3)
                val hasDot7 = (code and BrailleDot.DOT_7) != 0
                assertTrue(
                    "Invalid DOT_7 without DOT_1..3 for '$expected' in $mode",
                    !hasDot7 || leftKeys.isNotEmpty()
                )

                val rightKeys = mutableSetOf<Int>()
                if ((code and BrailleDot.DOT_4) != 0) rightKeys.add(1)
                if ((code and BrailleDot.DOT_5) != 0) rightKeys.add(2)
                if ((code and BrailleDot.DOT_6) != 0) rightKeys.add(3)
                val hasDot8 = (code and BrailleDot.DOT_8) != 0
                assertTrue(
                    "Invalid DOT_8 without DOT_4..6 for '$expected' in $mode",
                    !hasDot8 || rightKeys.isNotEmpty()
                )

                val p = BrailleInputProcessor(mode)
                val r2 = inputCell(p, code)
                assertTrue("Expected Character for '$expected' ($code) in $mode, got $r2", r2 is BrailleInputResult.Character)
                assertEquals(expected, (r2 as BrailleInputResult.Character).text)
            }
        }
    }
}