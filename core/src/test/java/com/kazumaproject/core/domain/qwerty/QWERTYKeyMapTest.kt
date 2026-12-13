package com.kazumaproject.core.domain.qwerty

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QWERTYKeyMapTest {

    @Test
    fun testJapaneseQwertyKeyMapping() {
        val keyMap = QWERTYKeyMap()

        // Verify default Japanese layout mapping (listDefaultJP)
        val infoLJP = keyMap.getKeyInfoDefaultJP(QWERTYKey.QWERTYKeyL)
        assertTrue("QWERTYKeyL in listDefaultJP should be a QWERTYVariation", infoLJP is QWERTYKeyInfo.QWERTYVariation)
        assertEquals('l', (infoLJP as QWERTYKeyInfo.QWERTYVariation).tap)

        val infoMinusJP = keyMap.getKeyInfoDefaultJP(QWERTYKey.QWERTYKeyAtMark)
        assertTrue("QWERTYKeyAtMark in listDefaultJP should be a QWERTYVariation", infoMinusJP is QWERTYKeyInfo.QWERTYVariation)
        assertEquals('ー', (infoMinusJP as QWERTYKeyInfo.QWERTYVariation).tap)

        // Verify default Japanese layout with number row mapping (listDefaultJPWithNumberRow)
        val infoLJPWithNum = keyMap.getKeyInfoDefaultJPWithNumberRow(QWERTYKey.QWERTYKeyL)
        assertTrue("QWERTYKeyL in listDefaultJPWithNumberRow should be a QWERTYVariation", infoLJPWithNum is QWERTYKeyInfo.QWERTYVariation)
        assertEquals('l', (infoLJPWithNum as QWERTYKeyInfo.QWERTYVariation).tap)

        val infoMinusJPWithNum = keyMap.getKeyInfoDefaultJPWithNumberRow(QWERTYKey.QWERTYKeyAtMark)
        assertTrue("QWERTYKeyAtMark in listDefaultJPWithNumberRow should be a QWERTYVariation", infoMinusJPWithNum is QWERTYKeyInfo.QWERTYVariation)
        assertEquals('ー', (infoMinusJPWithNum as QWERTYKeyInfo.QWERTYVariation).tap)
    }

    @Test
    fun testEnglishQwertyKeyMapping() {
        val keyMap = QWERTYKeyMap()

        // Verify default English layout mapping (listDefault)
        val infoL = keyMap.getKeyInfoDefault(QWERTYKey.QWERTYKeyL)
        assertTrue("QWERTYKeyL in listDefault should be a QWERTYVariation", infoL is QWERTYKeyInfo.QWERTYVariation)
        assertEquals('l', (infoL as QWERTYKeyInfo.QWERTYVariation).tap)
    }

    @Test
    fun testSymbolAndNumberMapping() {
        val keyMap = QWERTYKeyMap()

        val lists = listOf(
            Pair(keyMap.keysNumber, keyMap::getKeyInfoNumber),
            Pair(keyMap.keysSymbol, keyMap::getKeyInfoSymbol),
            Pair(keyMap.keysNumberJP, keyMap::getKeyInfoNumberJP),
            Pair(keyMap.keysSymbolJP, keyMap::getKeyInfoSymbolJP)
        )

        for ((keys, getKeyInfo) in lists) {
            // Verify QWERTYKeyV maps to KeyEqual ('=')
            assertTrue("QWERTYKeyV should be in key set", keys.contains(QWERTYKey.QWERTYKeyV))
            val infoV = getKeyInfo(QWERTYKey.QWERTYKeyV)
            assertTrue("QWERTYKeyV should map to a variation", infoV is QWERTYKeyInfo.QWERTYVariation)
            assertEquals('=', (infoV as QWERTYKeyInfo.QWERTYVariation).tap)

            // Verify QWERTYKeyB maps to KeyAsterisk ('*')
            assertTrue("QWERTYKeyB should be in key set", keys.contains(QWERTYKey.QWERTYKeyB))
            val infoB = getKeyInfo(QWERTYKey.QWERTYKeyB)
            assertTrue("QWERTYKeyB should map to a variation", infoB is QWERTYKeyInfo.QWERTYVariation)
            assertEquals('*', (infoB as QWERTYKeyInfo.QWERTYVariation).tap)
        }
    }

    @Test
    fun testFourthRowSymbolsEnglishAndRomaji() {
        val keyMap = QWERTYKeyMap()
        val row4Keys = listOf(
            QWERTYKey.QWERTYKey2,
            QWERTYKey.QWERTYKey3,
            QWERTYKey.QWERTYKey4,
            QWERTYKey.QWERTYKey5,
            QWERTYKey.QWERTYKey6,
            QWERTYKey.QWERTYKey7,
            QWERTYKey.QWERTYKey8,
            QWERTYKey.QWERTYKey9,
        )

        val expectedEnglish = listOf('@', '#', '_', ':', '-', ',', '.', '?')
        val expectedEnglishShift = listOf('%', '~', '&', '/', '=', '+', '*', '!')
        val expectedRomaji = listOf('～', '…', '（', '）', '！', '、', '。', '？')
        val expectedRomajiShift = listOf('：', '＆', '「', '」', '※', '＜', '＞', '・')

        row4Keys.forEachIndexed { idx, key ->
            val enDefault = keyMap.getKeyInfoDefault(key) as QWERTYKeyInfo.QWERTYVariation
            assertEquals(expectedEnglish[idx], enDefault.tap)
            assertEquals(expectedEnglishShift[idx], enDefault.capChar)

            val enNumber = keyMap.getKeyInfoNumber(key) as QWERTYKeyInfo.QWERTYVariation
            assertEquals(expectedEnglish[idx], enNumber.tap)

            val jpDefault = keyMap.getKeyInfoDefaultJP(key) as QWERTYKeyInfo.QWERTYVariation
            assertEquals(expectedRomaji[idx], jpDefault.tap)
            assertEquals(expectedRomajiShift[idx], jpDefault.capChar)

            val jpNumber = keyMap.getKeyInfoNumberJP(key) as QWERTYKeyInfo.QWERTYVariation
            assertEquals(expectedRomaji[idx], jpNumber.tap)
        }
    }
}
