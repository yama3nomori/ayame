package com.kazumaproject.markdownhelperkeyboard.setting_activity.ui.setting

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityManager
import androidx.appcompat.app.AlertDialog
import com.kazumaproject.markdownhelperkeyboard.R
import com.kazumaproject.markdownhelperkeyboard.braille.BraillePassthroughAccessibilityService
import timber.log.Timber

object GestureAccessibilityHelper {

    fun isAndroid11OrHigher(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
    }

    fun isAyameAccessibilityServiceEnabled(context: Context): Boolean {
        if (BraillePassthroughAccessibilityService.isServiceConnected()) {
            return true
        }

        val expectedComponent = ComponentName(
            context,
            BraillePassthroughAccessibilityService::class.java
        )

        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        val enabledServices = am?.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK
        )
        if (enabledServices != null) {
            for (info in enabledServices) {
                val serviceInfo = info.resolveInfo?.serviceInfo ?: continue
                if (serviceInfo.packageName == expectedComponent.packageName &&
                    serviceInfo.name == expectedComponent.className
                ) {
                    return true
                }
            }
        }

        return try {
            val accessibilityEnabled = Settings.Secure.getInt(
                context.contentResolver,
                Settings.Secure.ACCESSIBILITY_ENABLED,
                0
            )
            if (accessibilityEnabled != 1) {
                return false
            }
            val enabledSetting = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false

            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledSetting)
            while (splitter.hasNext()) {
                val component = ComponentName.unflattenFromString(splitter.next())
                if (component != null && component == expectedComponent) {
                    return true
                }
            }
            false
        } catch (e: Exception) {
            Timber.e(e, "Failed to check enabled accessibility services")
            false
        }
    }

    fun showAccessibilityPermissionDialog(
        context: Context,
        messageResId: Int = R.string.gesture_accessibility_dialog_message,
        onOpenSettings: (() -> Unit)? = null
    ) {
        AlertDialog.Builder(context)
            .setTitle(R.string.gesture_accessibility_dialog_title)
            .setMessage(messageResId)
            .setPositiveButton(R.string.gesture_accessibility_dialog_open_settings) { _, _ ->
                onOpenSettings?.invoke()
                openAccessibilitySettings(context)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    fun openAccessibilitySettings(context: Context, newTask: Boolean = false) {
        try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                if (newTask) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Timber.e(e, "Failed to open ACTION_ACCESSIBILITY_SETTINGS, falling back to ACTION_SETTINGS")
            try {
                val fallbackIntent = Intent(Settings.ACTION_SETTINGS).apply {
                    if (newTask) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(fallbackIntent)
            } catch (e2: Exception) {
                Timber.e(e2, "Failed to open ACTION_SETTINGS")
            }
        }
    }
}
