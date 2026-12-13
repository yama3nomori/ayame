package com.kazumaproject.markdownhelperkeyboard.setting_activity

import com.kazumaproject.markdownhelperkeyboard.ime_service.state.KeyboardType

object KeyboardGestureMappingHelper {

    fun replaceTenkeyGesture(
        order: List<KeyboardType>,
        enabled: Boolean,
        isDebug: Boolean
    ): List<KeyboardType> {
        if (isDebug) return order
        return order.map { type ->
            when {
                enabled && type == KeyboardType.TENKEY -> KeyboardType.TENKEY_BETA
                enabled && type == KeyboardType.NUMERIC -> KeyboardType.NUMERIC_BETA
                !enabled && type == KeyboardType.TENKEY_BETA -> KeyboardType.TENKEY
                !enabled && type == KeyboardType.NUMERIC_BETA -> KeyboardType.NUMERIC
                else -> type
            }
        }.distinct()
    }

    fun replaceQwertyGesture(
        order: List<KeyboardType>,
        enabled: Boolean,
        isDebug: Boolean
    ): List<KeyboardType> {
        if (isDebug) return order
        return order.map { type ->
            when {
                enabled && type == KeyboardType.QWERTY -> KeyboardType.QWERTY_BETA
                enabled && type == KeyboardType.ROMAJI -> KeyboardType.ROMAJI_BETA
                !enabled && type == KeyboardType.QWERTY_BETA -> KeyboardType.QWERTY
                !enabled && type == KeyboardType.ROMAJI_BETA -> KeyboardType.ROMAJI
                else -> type
            }
        }.distinct()
    }

    fun applyGesturePreferences(
        order: List<KeyboardType>,
        tenkeyGestureEnabled: Boolean,
        qwertyGestureEnabled: Boolean,
        isDebug: Boolean
    ): List<KeyboardType> {
        if (isDebug) return order
        val afterTenkey = replaceTenkeyGesture(
            order = order,
            enabled = tenkeyGestureEnabled,
            isDebug = false
        )
        return replaceQwertyGesture(
            order = afterTenkey,
            enabled = qwertyGestureEnabled,
            isDebug = false
        )
    }

    fun getSelectableKeyboardTypes(
        isAndroid11OrHigher: Boolean,
        tenkeyGestureEnabled: Boolean,
        qwertyGestureEnabled: Boolean,
        isDebug: Boolean
    ): List<KeyboardType> {
        val effectiveTenkeyGesture = isAndroid11OrHigher && tenkeyGestureEnabled
        val effectiveQwertyGesture = isAndroid11OrHigher && qwertyGestureEnabled
        return KeyboardType.entries.filter { type ->
            if (type == KeyboardType.CUSTOM) return@filter false
            if (!isAndroid11OrHigher && type == KeyboardType.BRAILLE) return@filter false
            if (isDebug) {
                true
            } else {
                when (type) {
                    KeyboardType.TABLET_KANA,
                    KeyboardType.AYAME_TABLET_KANA -> false

                    KeyboardType.TENKEY,
                    KeyboardType.NUMERIC -> !effectiveTenkeyGesture
                    KeyboardType.TENKEY_BETA,
                    KeyboardType.NUMERIC_BETA -> effectiveTenkeyGesture

                    KeyboardType.QWERTY,
                    KeyboardType.ROMAJI -> !effectiveQwertyGesture

                    KeyboardType.QWERTY_BETA,
                    KeyboardType.ROMAJI_BETA -> effectiveQwertyGesture

                    else -> true
                }
            }
        }
    }
}
