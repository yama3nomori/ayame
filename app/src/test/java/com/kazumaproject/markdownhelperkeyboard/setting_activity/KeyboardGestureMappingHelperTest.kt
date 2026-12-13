package com.kazumaproject.markdownhelperkeyboard.setting_activity

import com.kazumaproject.markdownhelperkeyboard.ime_service.state.KeyboardType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardGestureMappingHelperTest {

    @Test
    fun release_tenkeyGestureOn_replacesTenkeyAndNumeric() {
        val initial = listOf(
            KeyboardType.TENKEY,
            KeyboardType.AYAME_TENKEY,
            KeyboardType.QWERTY,
            KeyboardType.ROMAJI,
            KeyboardType.NUMERIC,
            KeyboardType.AYAME_NUMERIC
        )
        val result = KeyboardGestureMappingHelper.replaceTenkeyGesture(
            order = initial,
            enabled = true,
            isDebug = false
        )
        assertEquals(
            listOf(
                KeyboardType.TENKEY_BETA,
                KeyboardType.AYAME_TENKEY,
                KeyboardType.QWERTY,
                KeyboardType.ROMAJI,
                KeyboardType.NUMERIC_BETA,
                KeyboardType.AYAME_NUMERIC
            ),
            result
        )
    }

    @Test
    fun release_tenkeyGestureOff_restoresTenkeyAndNumeric() {
        val initial = listOf(
            KeyboardType.TENKEY_BETA,
            KeyboardType.AYAME_TENKEY,
            KeyboardType.QWERTY_BETA,
            KeyboardType.ROMAJI_BETA,
            KeyboardType.NUMERIC_BETA,
            KeyboardType.AYAME_NUMERIC
        )
        val result = KeyboardGestureMappingHelper.replaceTenkeyGesture(
            order = initial,
            enabled = false,
            isDebug = false
        )
        assertEquals(
            listOf(
                KeyboardType.TENKEY,
                KeyboardType.AYAME_TENKEY,
                KeyboardType.QWERTY_BETA,
                KeyboardType.ROMAJI_BETA,
                KeyboardType.NUMERIC,
                KeyboardType.AYAME_NUMERIC
            ),
            result
        )
    }

    @Test
    fun release_qwertyGestureOn_replacesQwertyAndRomajiOnly() {
        val initial = listOf(
            KeyboardType.TENKEY,
            KeyboardType.QWERTY,
            KeyboardType.ROMAJI,
            KeyboardType.AYAME_QWERTY,
            KeyboardType.AYAME_ROMAJI
        )
        val result = KeyboardGestureMappingHelper.replaceQwertyGesture(
            order = initial,
            enabled = true,
            isDebug = false
        )
        assertEquals(
            listOf(
                KeyboardType.TENKEY,
                KeyboardType.QWERTY_BETA,
                KeyboardType.ROMAJI_BETA,
                KeyboardType.AYAME_QWERTY,
                KeyboardType.AYAME_ROMAJI
            ),
            result
        )
    }

    @Test
    fun release_qwertyGestureOff_restoresQwertyAndRomajiOnly() {
        val initial = listOf(
            KeyboardType.TENKEY_BETA,
            KeyboardType.QWERTY_BETA,
            KeyboardType.ROMAJI_BETA,
            KeyboardType.AYAME_QWERTY,
            KeyboardType.AYAME_ROMAJI
        )
        val result = KeyboardGestureMappingHelper.replaceQwertyGesture(
            order = initial,
            enabled = false,
            isDebug = false
        )
        assertEquals(
            listOf(
                KeyboardType.TENKEY_BETA,
                KeyboardType.QWERTY,
                KeyboardType.ROMAJI,
                KeyboardType.AYAME_QWERTY,
                KeyboardType.AYAME_ROMAJI
            ),
            result
        )
    }

    @Test
    fun debug_doesNotReplaceAnyKeyboards() {
        val initial = listOf(
            KeyboardType.TENKEY,
            KeyboardType.NUMERIC,
            KeyboardType.QWERTY,
            KeyboardType.ROMAJI,
            KeyboardType.TENKEY_BETA,
            KeyboardType.NUMERIC_BETA,
            KeyboardType.QWERTY_BETA,
            KeyboardType.ROMAJI_BETA
        )
        assertEquals(
            initial,
            KeyboardGestureMappingHelper.replaceTenkeyGesture(initial, enabled = true, isDebug = true)
        )
        assertEquals(
            initial,
            KeyboardGestureMappingHelper.replaceTenkeyGesture(initial, enabled = false, isDebug = true)
        )
        assertEquals(
            initial,
            KeyboardGestureMappingHelper.replaceQwertyGesture(initial, enabled = true, isDebug = true)
        )
        assertEquals(
            initial,
            KeyboardGestureMappingHelper.replaceQwertyGesture(initial, enabled = false, isDebug = true)
        )
        assertEquals(
            initial,
            KeyboardGestureMappingHelper.applyGesturePreferences(
                order = initial,
                tenkeyGestureEnabled = true,
                qwertyGestureEnabled = true,
                isDebug = true
            )
        )
    }

    @Test
    fun release_deduplicatesWhenBothExist() {
        val initial = listOf(
            KeyboardType.TENKEY,
            KeyboardType.TENKEY_BETA,
            KeyboardType.NUMERIC,
            KeyboardType.NUMERIC_BETA,
            KeyboardType.QWERTY,
            KeyboardType.QWERTY_BETA
        )
        val result = KeyboardGestureMappingHelper.applyGesturePreferences(
            order = initial,
            tenkeyGestureEnabled = true,
            qwertyGestureEnabled = false,
            isDebug = false
        )
        assertEquals(
            listOf(KeyboardType.TENKEY_BETA, KeyboardType.NUMERIC_BETA, KeyboardType.QWERTY),
            result
        )
    }

    @Test
    fun selectableKeyboardTypes_releaseAndDebug() {
        val releaseBothOn = KeyboardGestureMappingHelper.getSelectableKeyboardTypes(
            isAndroid11OrHigher = true,
            tenkeyGestureEnabled = true,
            qwertyGestureEnabled = true,
            isDebug = false
        )
        assertTrue(KeyboardType.TENKEY_BETA in releaseBothOn)
        assertTrue(KeyboardType.NUMERIC_BETA in releaseBothOn)
        assertTrue(KeyboardType.QWERTY_BETA in releaseBothOn)
        assertTrue(KeyboardType.ROMAJI_BETA in releaseBothOn)
        assertTrue(KeyboardType.BRAILLE in releaseBothOn)
        assertTrue(KeyboardType.AYAME_NUMERIC in releaseBothOn)
        assertFalse(KeyboardType.TENKEY in releaseBothOn)
        assertFalse(KeyboardType.NUMERIC in releaseBothOn)
        assertFalse(KeyboardType.QWERTY in releaseBothOn)
        assertFalse(KeyboardType.ROMAJI in releaseBothOn)
        assertFalse(KeyboardType.TABLET_KANA in releaseBothOn)
        assertFalse(KeyboardType.AYAME_TABLET_KANA in releaseBothOn)

        val releaseBothOff = KeyboardGestureMappingHelper.getSelectableKeyboardTypes(
            isAndroid11OrHigher = true,
            tenkeyGestureEnabled = false,
            qwertyGestureEnabled = false,
            isDebug = false
        )
        assertTrue(KeyboardType.TENKEY in releaseBothOff)
        assertTrue(KeyboardType.NUMERIC in releaseBothOff)
        assertTrue(KeyboardType.QWERTY in releaseBothOff)
        assertTrue(KeyboardType.ROMAJI in releaseBothOff)
        assertTrue(KeyboardType.BRAILLE in releaseBothOff)
        assertTrue(KeyboardType.AYAME_NUMERIC in releaseBothOff)
        assertFalse(KeyboardType.TENKEY_BETA in releaseBothOff)
        assertFalse(KeyboardType.NUMERIC_BETA in releaseBothOff)
        assertFalse(KeyboardType.QWERTY_BETA in releaseBothOff)
        assertFalse(KeyboardType.ROMAJI_BETA in releaseBothOff)
        assertFalse(KeyboardType.TABLET_KANA in releaseBothOff)
        assertFalse(KeyboardType.AYAME_TABLET_KANA in releaseBothOff)

        val releasePreAndroid11 = KeyboardGestureMappingHelper.getSelectableKeyboardTypes(
            isAndroid11OrHigher = false,
            tenkeyGestureEnabled = true,
            qwertyGestureEnabled = true,
            isDebug = false
        )
        assertTrue(KeyboardType.TENKEY in releasePreAndroid11)
        assertTrue(KeyboardType.NUMERIC in releasePreAndroid11)
        assertTrue(KeyboardType.QWERTY in releasePreAndroid11)
        assertTrue(KeyboardType.ROMAJI in releasePreAndroid11)
        assertFalse(KeyboardType.TENKEY_BETA in releasePreAndroid11)
        assertFalse(KeyboardType.NUMERIC_BETA in releasePreAndroid11)
        assertFalse(KeyboardType.QWERTY_BETA in releasePreAndroid11)
        assertFalse(KeyboardType.ROMAJI_BETA in releasePreAndroid11)
        assertFalse(KeyboardType.BRAILLE in releasePreAndroid11)
        assertFalse(KeyboardType.TABLET_KANA in releasePreAndroid11)
        assertFalse(KeyboardType.AYAME_TABLET_KANA in releasePreAndroid11)

        val debugTypes = KeyboardGestureMappingHelper.getSelectableKeyboardTypes(
            isAndroid11OrHigher = true,
            tenkeyGestureEnabled = true,
            qwertyGestureEnabled = true,
            isDebug = true
        )
        assertTrue(KeyboardType.TENKEY in debugTypes)
        assertTrue(KeyboardType.TENKEY_BETA in debugTypes)
        assertTrue(KeyboardType.NUMERIC in debugTypes)
        assertTrue(KeyboardType.NUMERIC_BETA in debugTypes)
        assertTrue(KeyboardType.QWERTY in debugTypes)
        assertTrue(KeyboardType.QWERTY_BETA in debugTypes)
        assertTrue(KeyboardType.ROMAJI in debugTypes)
        assertTrue(KeyboardType.ROMAJI_BETA in debugTypes)
        assertTrue(KeyboardType.BRAILLE in debugTypes)
        assertTrue(KeyboardType.TABLET_KANA in debugTypes)
        assertTrue(KeyboardType.AYAME_TABLET_KANA in debugTypes)
    }
}
