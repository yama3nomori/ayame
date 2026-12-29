package com.kazumaproject.markdownhelperkeyboard.braille

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.graphics.Region
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import com.kazumaproject.markdownhelperkeyboard.R
import timber.log.Timber

/**
 * キーボードの指定タッチエリア限定でTalkBackのタッチ探索およびジェスチャー検出をパススルーし、
 * キーボード自身のマルチタッチ・フリック・スワイプジェスチャーをダイレクトに動作させるためのユーザー補助サービス。
 */
class BraillePassthroughAccessibilityService : AccessibilityService() {

    companion object {
        const val OWNER_BRAILLE = "braille"
        const val OWNER_TENKEY_BETA = "tenkey_beta"
        const val OWNER_QWERTY_BETA = "qwerty_beta"
        const val OWNER_NUMERIC_BETA = "numeric_beta"

        private const val TOGGLE_ANNOUNCE_DELAY_MS = 300L

        @Volatile
        private var instance: BraillePassthroughAccessibilityService? = null

        @Volatile
        private var currentPassthroughRegion: Region = Region()

        @Volatile
        private var currentOwner: String? = null

        @Volatile
        private var suspendedPassthroughRegion: Region? = null

        @Volatile
        private var suspendedOwner: String? = null

        @Volatile
        var onConnectionChanged: ((Boolean) -> Unit)? = null

        @Volatile
        var announcementDispatcher: ((String) -> Boolean)? = null

        private val mainHandler = Handler(Looper.getMainLooper())
        private var pendingToggleAnnouncementRunnable: Runnable? = null

        /**
         * パススルー対応のユーザー補助サービスが接続済みかつOSサポート対象(API 30+)かを返す
         */
        fun isServiceConnected(): Boolean {
            return instance != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        }

        /**
         * パススルー対象エリアの画面上領域を更新する。
         * 空の Region() を渡すとパススルーを解除し、画面全体でTalkBackジェスチャーが通常動作する。
         */
        fun updatePassthroughRegion(region: Region, owner: String = OWNER_BRAILLE) {
            suspendedPassthroughRegion = null
            suspendedOwner = null
            currentOwner = if (region.isEmpty) null else owner
            currentPassthroughRegion = Region(region)
            instance?.applyRegion(currentPassthroughRegion)
        }

        /**
         * パススルー領域を即座にクリア（解除）する。
         * owner を指定した場合は、その owner が現在保持中の領域である場合のみクリアする。
         * owner が null の場合は無条件にクリアする。
         */
        fun clearPassthroughRegion(owner: String? = null) {
            if (owner == null) {
                suspendedPassthroughRegion = null
                suspendedOwner = null
            } else if (suspendedOwner == owner) {
                suspendedPassthroughRegion = null
                suspendedOwner = null
            }
            if (owner != null && currentOwner != null && currentOwner != owner) {
                return
            }
            currentOwner = null
            currentPassthroughRegion = Region()
            instance?.applyRegion(Region())
        }

        /**
         * ポップアップ表示中など一時的にパススルー領域を退避・解除する。
         */
        fun suspendPassthroughRegion() {
            if (!currentPassthroughRegion.isEmpty) {
                suspendedPassthroughRegion = Region(currentPassthroughRegion)
                suspendedOwner = currentOwner
                currentOwner = null
                currentPassthroughRegion = Region()
                instance?.applyRegion(Region())
            }
        }

        /**
         * 一時退避したパススルー領域を復元する（別キーボードへの切替等が発生していない場合のみ）。
         */
        fun resumePassthroughRegion() {
            val region = suspendedPassthroughRegion
            val owner = suspendedOwner
            suspendedPassthroughRegion = null
            suspendedOwner = null
            if (region != null && !region.isEmpty && currentOwner == null && currentPassthroughRegion.isEmpty) {
                currentOwner = owner
                currentPassthroughRegion = Region(region)
                instance?.applyRegion(currentPassthroughRegion)
            }
        }

        private fun scheduleToggleAnnouncement(context: Context, enabled: Boolean) {
            val appContext = context.applicationContext
            pendingToggleAnnouncementRunnable?.let { mainHandler.removeCallbacks(it) }
            val runnable = Runnable {
                pendingToggleAnnouncementRunnable = null
                val am = appContext.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
                    ?: return@Runnable
                if (!isSpokenFeedbackEnabled(appContext, am)) return@Runnable
                val message = appContext.getString(
                    if (enabled) R.string.accessibility_service_turned_on
                    else R.string.accessibility_service_turned_off
                )
                if (announcementDispatcher?.invoke(message) == true) {
                    return@Runnable
                }
                sendSystemAnnouncement(appContext, message)
            }
            pendingToggleAnnouncementRunnable = runnable
            mainHandler.postDelayed(runnable, TOGGLE_ANNOUNCE_DELAY_MS)
        }

        fun sendSystemAnnouncement(context: Context, message: String) {
            if (message.isEmpty()) return
            val appContext = context.applicationContext
            val am = appContext.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
                ?: return
            if (!isSpokenFeedbackEnabled(appContext, am)) return
            try {
                @Suppress("DEPRECATION")
                val event = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    AccessibilityEvent(AccessibilityEvent.TYPE_ANNOUNCEMENT)
                } else {
                    AccessibilityEvent.obtain(AccessibilityEvent.TYPE_ANNOUNCEMENT)
                }
                event.text.add(message)
                event.packageName = appContext.packageName
                event.className = BraillePassthroughAccessibilityService::class.java.name
                event.eventTime = SystemClock.uptimeMillis()
                event.isEnabled = true
                am.sendAccessibilityEvent(event)
            } catch (e: Exception) {
                Timber.e(e, "Failed to send accessibility service state announcement")
            }
        }

        private fun isSpokenFeedbackEnabled(
            context: Context,
            am: AccessibilityManager
        ): Boolean {
            if (!am.isEnabled) return false
            if (am.isTouchExplorationEnabled) return true
            val spokenServices = am.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_SPOKEN
            )
            if (!spokenServices.isNullOrEmpty()) return true
            return try {
                val enabledServices = Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                )
                !enabledServices.isNullOrEmpty() && (
                    enabledServices.contains("talkback", ignoreCase = true) ||
                        enabledServices.contains("screenreader", ignoreCase = true) ||
                        enabledServices.contains("marvin", ignoreCase = true)
                    )
            } catch (_: Exception) {
                false
            }
        }
    }

    private var isServiceActive = false
    private var hasAnnouncedDisconnected = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        isServiceActive = true
        hasAnnouncedDisconnected = false
        instance = this
        Timber.d("BraillePassthroughAccessibilityService connected")
        applyRegion(currentPassthroughRegion)
        mainHandler.post { onConnectionChanged?.invoke(isServiceConnected()) }
        scheduleToggleAnnouncement(applicationContext, enabled = true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // 必要に応じてウィンドウ状態変化時にも現在のRegionを再適用
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onUnbind(intent: Intent?): Boolean {
        handleServiceDisconnected()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        handleServiceDisconnected()
        super.onDestroy()
    }

    private fun handleServiceDisconnected() {
        applyRegion(Region())
        if (instance === this) {
            instance = null
        }
        if (isServiceActive && !hasAnnouncedDisconnected) {
            hasAnnouncedDisconnected = true
            isServiceActive = false
            Timber.d("BraillePassthroughAccessibilityService disconnected")
            mainHandler.post { onConnectionChanged?.invoke(false) }
            scheduleToggleAnnouncement(applicationContext, enabled = false)
        }
    }

    private fun applyRegion(region: Region) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                setTouchExplorationPassthroughRegion(Display.DEFAULT_DISPLAY, region)
                setGestureDetectionPassthroughRegion(Display.DEFAULT_DISPLAY, region)
                Timber.d("Applied passthrough region: ${region.bounds}")
            } catch (e: Exception) {
                Timber.e(e, "Failed to set passthrough region")
            }
        }
    }
}
