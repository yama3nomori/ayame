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
    fun testJapaneseMoAndParentheses() {
        // 「も」: ②③④⑤⑥ (1打目: 2+3, 2打目: 1+2+3)
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(2, 3))
        val mo = processor.processStroke(isHalfSpace = false, keyIndices = setOf(1, 2, 3))
        assertEquals("も", (mo as BrailleInputResult.Character).text)

        // 「（」: ②③⑤⑥ (1打目: 2+3, 2打目: 2+3)
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(2, 3))
        val openParen = processor.processStroke(isHalfSpace = false, keyIndices = setOf(2, 3))
        assertEquals("（", (openParen as BrailleInputResult.Character).text)

        // 「）」: ②③⑤⑥⑧ (1打目: 2+3, 2打目: 2+3+ハンスペース同時押し)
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

        // 「【」: ②③⑥⑦ (1打目: 2+3+ハンスペース, 2打目: 3)
        processor.processStroke(isHalfSpace = true, keyIndices = setOf(2, 3))
        val openBlackBracket = processor.processStroke(isHalfSpace = false, keyIndices = setOf(3))
        assertEquals("【", (openBlackBracket as BrailleInputResult.Character).text)

        // 「】」: ②③⑥⑦⑧ (1打目: 2+3+ハンスペース, 2打目: 3+ハンスペース)
        processor.processStroke(isHalfSpace = true, keyIndices = setOf(2, 3))
        val closeBlackBracket = processor.processStroke(isHalfSpace = true, keyIndices = setOf(3))
        assertEquals("】", (closeBlackBracket as BrailleInputResult.Character).text)
    }

    @Test
    fun testEnglishAndNumberExtendedSymbols() {
        // 英語モード: '{' (②④⑥⑦) と '}' (①②④⑤⑥⑧) と '|' (④⑤⑥⑧)
        processor.inputMode = BrailleInputMode.ENGLISH
        processor.processStroke(isHalfSpace = true, keyIndices = setOf(2))
        val openBrace = processor.processStroke(isHalfSpace = false, keyIndices = setOf(1, 3))
        assertEquals("{", (openBrace as BrailleInputResult.Character).text)

        processor.processStroke(isHalfSpace = false, keyIndices = setOf(1, 2))
        val closeBrace = processor.processStroke(isHalfSpace = true, keyIndices = setOf(1, 2, 3))
        assertEquals("}", (closeBrace as BrailleInputResult.Character).text)

        processor.processStroke(isHalfSpace = true, keyIndices = emptySet())
        val pipe = processor.processStroke(isHalfSpace = true, keyIndices = setOf(1, 2, 3))
        assertEquals("|", (pipe as BrailleInputResult.Character).text)

        // 数字モード: '+' (③④⑥) と '×' (①⑥⑧) と '÷' (②⑤⑥⑧)
        processor.inputMode = BrailleInputMode.NUMBER
        processor.processStroke(isHalfSpace = false, keyIndices = setOf(3))
        val plus = processor.processStroke(isHalfSpace = false, keyIndices = setOf(1, 3))
        assertEquals("+", (plus as BrailleInputResult.Character).text)

        processor.processStroke(isHalfSpace = false, keyIndices = setOf(1))
        val mul = processor.processStroke(isHalfSpace = true, keyIndices = setOf(3))
        assertEquals("×", (mul as BrailleInputResult.Character).text)

        processor.processStroke(isHalfSpace = false, keyIndices = setOf(2))
        val div = processor.processStroke(isHalfSpace = true, keyIndices = setOf(2, 3))
        assertEquals("÷", (div as BrailleInputResult.Character).text)
    }

    @Test
    fun testAllTableEntriesAreInputtableAndConflictFree() {
        val prefixes = setOf(
            BrailleTable.CODE_DAKUTEN,
            BrailleTable.CODE_HANDAKUTEN,
            BrailleTable.CODE_YOUON,
            BrailleTable.CODE_YOU_DAKUTEN,
            BrailleTable.CODE_YOU_HANDAKUTEN,
            BrailleTable.CODE_NUMBER_PREFIX,
            BrailleTable.CODE_FOREIGN_PREFIX
        )

        // 日本語テーブルの各コードが前置符と競合しないこと
        for ((code, ch) in BrailleTable.JAPANESE_KANA_MAP) {
            assertTrue("Japanese char '$ch' collides with prefix ($code)", code !in prefixes)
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
                val r1 = p.processStroke(
                    isHalfSpace = leftKeys.isEmpty() || hasDot7,
                    keyIndices = leftKeys
                )
                assertTrue(r1 is BrailleInputResult.StrokeAdvance)

                val r2 = p.processStroke(
                    isHalfSpace = rightKeys.isEmpty() || hasDot8,
                    keyIndices = rightKeys
                )
                assertTrue("Expected Character for '$expected' ($code) in $mode, got $r2", r2 is BrailleInputResult.Character)
                assertEquals(expected, (r2 as BrailleInputResult.Character).text)
            }
        }
    }
}