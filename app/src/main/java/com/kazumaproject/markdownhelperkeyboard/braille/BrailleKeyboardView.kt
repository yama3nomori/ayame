package com.kazumaproject.markdownhelperkeyboard.braille

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Rect
import android.graphics.Region
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import com.kazumaproject.core.domain.braille.BrailleDot
import com.kazumaproject.core.domain.braille.BrailleInputMode
import com.kazumaproject.core.domain.braille.BrailleInputProcessor
import com.kazumaproject.core.domain.braille.BrailleInputResult
import com.kazumaproject.core.domain.braille.BraillePrefixState
import com.kazumaproject.core.domain.braille.BrailleStrokeStep
import com.kazumaproject.markdownhelperkeyboard.R
import com.kazumaproject.markdownhelperkeyboard.databinding.BrailleKeyboardLayoutBinding
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

interface OnBrailleInputListener {
    fun onInputText(text: String)
    fun onDelete()
    fun onDeleteLeftGesture()
    fun onDeleteRightGesture()
    fun onSpace()
    fun onEnter()
    fun onNextCandidate()
    fun onPrevCandidate()
    fun onSwitchMode(mode: BrailleInputMode)
    fun onSwitchKeyboard()
    fun onShowSymbolKeyboard()
    fun onStartVoiceInput()
    fun onCursorLeft()
    fun onCursorRight()
    fun onCursorUp()
    fun onCursorDown()
    fun onCursorStartOfLine()
    fun onCursorEndOfLine()
    fun onCursorStartOfText()
    fun onCursorEndOfText()
    fun onReadAloudTap()
    fun onReadAloudLeft()
    fun onReadAloudUp()
    fun onReadAloudRight()
    fun onReadAloudDown()
    fun onToggleSelectMode()
    fun onCloseKeyboard()
    fun onSelectAll()
    fun onCut()
    fun onCopy()
    fun onPaste()
    fun onShowGestureList()
    fun onShowBrailleTableList()
}

class BrailleKeyboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val binding: BrailleKeyboardLayoutBinding =
        BrailleKeyboardLayoutBinding.inflate(LayoutInflater.from(context), this, true)

    val inputProcessor = BrailleInputProcessor()
    var listener: OnBrailleInputListener? = null

    var isAyameMode: Boolean = false
        set(value) {
            field = value
            applyTheme()
        }

    var isSelectMode: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                updatePreview()
            }
        }

    var isKatakanaMode: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                updatePreview()
            }
        }

    // 日本語カタカナモードの全角/半角状態: false = 全角(デフォルト), true = 半角
    var isHankakuKatakanaMode: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                updatePreview()
            }
        }

    // 英語モードの大文字入力状態: 0 = 通常(小文字), 1 = キャプス(次の1文字のみ大文字), 2 = キャプスロック(連続大文字)
    var englishCapsState: Int
        get() = inputProcessor.englishCapsState
        set(value) {
            if (inputProcessor.englishCapsState != value) {
                inputProcessor.englishCapsState = value
                updatePreview()
            }
        }

    // 英語モードの全角/半角状態: false = 半角(デフォルト), true = 全角
    var isZenkakuEnglishMode: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                updatePreview()
            }
        }

    // 数字モードの全角/半角状態: false = 半角(デフォルト), true = 全角
    var isZenkakuNumberMode: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                updatePreview()
            }
        }

    private var customKeyBgColor: Int? = null
    private var customTextColor: Int? = null
    private var customBgColor: Int? = null

    // カスタムキー位置の保存用
    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val defaultPrefs by lazy {
        PreferenceManager.getDefaultSharedPreferences(context)
    }
    private var hasCustomKeyPositions = false
    private val customNormX = FloatArray(4)
    private val customNormY = FloatArray(4)

    // 左から右の4スロットに割り当てられる論理キー番号 (1, 2, 3, 4=ハンスペース)
    private var keyOrder: IntArray = intArrayOf(1, 2, 3, 4)

    private val preferenceChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == KEY_BRAILLE_KEY_ORDER) {
            refreshKeyOrder()
        }
    }

    companion object {
        private const val PREFS_NAME = "braille_keyboard_prefs"
        private const val KEY_HAS_CUSTOM_POS = "has_custom_positions"
        const val KEY_BRAILLE_KEY_ORDER = "braille_key_order_preference"
    }

    // タッチトラッキング
    private data class TouchPointer(
        val pointerId: Int,
        val startX: Float,
        val startY: Float,
        val startTime: Long,
        var lastX: Float,
        var lastY: Float
    )

    private val activePointers = mutableMapOf<Int, TouchPointer>()
    private val strokeKeySet = mutableSetOf<Int>() // 1, 2, 3, 4
    private var maxPointerCount = 0
    private var isGestureRecognized = false
    private var isHoldSwipeExecuted = false
    private var isLongPressExecuted = false
    private var isSwipeHoldExecuted = false
    private var swipeHoldAnchorX = 0f
    private var swipeHoldAnchorY = 0f
    private var isSwipeLeftHoldPending = false
    private var isSwipeRightHoldPending = false
    private var lastNonAnchorSwipeDx = 0f
    private var lastNonAnchorSwipeDy = 0f
    private var hadAnchorAtPointerUp = false
    private var holdAnchorPointerId = MotionEvent.INVALID_POINTER_ID
    private var isHoldThenHoldExecuted = false
    private var isHoldTwoFingerSwipeExecuted = false
    private var pendingHoldSwipeHoldDir = 0 // 0=なし, 1=左(行頭), 2=右(行末), 3=上(文頭), 4=下(文末)
    private var pendingHoldSwipePointerId = MotionEvent.INVALID_POINTER_ID
    private var holdSwipeHoldAnchorX = 0f
    private var holdSwipeHoldAnchorY = 0f
    private var isCurrentHoldSwipeHoldExecuted = false
    private var pendingTwoFingerSwipeHoldDir = 0 // 0=なし, 1=左(全選択), 2=右(貼り付け), 3=上(切り取り), 4=下(コピー)
    private var twoFingerSwipeHoldAnchor0X = 0f
    private var twoFingerSwipeHoldAnchor0Y = 0f
    private var twoFingerSwipeHoldAnchor1X = 0f
    private var twoFingerSwipeHoldAnchor1Y = 0f
    private var isTwoFingerSwipeHoldExecuted = false
    private var isExploringUpperArea = false
    private var currentUpperHoveredView: View? = null
    private var lastPassthroughRect: Rect? = null
    private val delayedSyncPassthroughRunnable = Runnable {
        if (isShown && visibility == View.VISIBLE && windowVisibility == View.VISIBLE) {
            val currentRect = computePassthroughRect()
            if (currentRect != null && currentRect != lastPassthroughRect) {
                syncPassthroughRegion()
            }
        }
    }
    private val globalLayoutListener = ViewTreeObserver.OnGlobalLayoutListener {
        if (isShown && visibility == View.VISIBLE && windowVisibility == View.VISIBLE) {
            val currentRect = computePassthroughRect()
            if (currentRect != null && currentRect != lastPassthroughRect) {
                syncPassthroughRegion()
            }
        }
    }

    private val swipeThresholdPx: Float = 40f * context.resources.displayMetrics.density
    private val swipeHoldMoveSlopPx: Float = 12f * context.resources.displayMetrics.density
    private val longPressTimeoutMs = 450L
    private val swipeHoldTimeoutMs = 400L
    private val sequentialHoldDelayThresholdMs = 150L
    private val longPressHandler = Handler(Looper.getMainLooper())
    private val twoFingerLongPressRunnable = Runnable {
        if (activePointers.size == 2 && !isGestureRecognized && !isHoldSwipeExecuted && !isLongPressExecuted && !isSwipeHoldExecuted && !isHoldThenHoldExecuted) {
            isLongPressExecuted = true
            strokeKeySet.clear()
            clearAllHighlights()
            vibrate(50)
            listener?.onStartVoiceInput()
        }
    }

    private val holdThenHoldRunnable = Runnable {
        if (activePointers.size == 2 && !isLongPressExecuted && !isSwipeHoldExecuted && !isHoldThenHoldExecuted) {
            val pointers = activePointers.values.toList()
            val allStationary = pointers.all { p ->
                abs(p.lastX - p.startX) <= swipeThresholdPx &&
                    abs(p.lastY - p.startY) <= swipeThresholdPx
            }
            if (allStationary) {
                isHoldThenHoldExecuted = true
                isHoldSwipeExecuted = true
                strokeKeySet.clear()
                clearAllHighlights()
                vibrate(50)
                listener?.onToggleSelectMode()
            }
        }
    }

    private val threeFingerLongPressRunnable = Runnable {
        if (activePointers.size == 3 && !isGestureRecognized && !isHoldSwipeExecuted && !isLongPressExecuted && !isSwipeHoldExecuted) {
            isLongPressExecuted = true
            strokeKeySet.clear()
            clearAllHighlights()
            vibrate(50)
            listener?.onReadAloudTap()
        }
    }

    private val fourFingerLongPressRunnable = Runnable {
        if (activePointers.size == 4 && !isGestureRecognized && !isHoldSwipeExecuted && !isLongPressExecuted && !isSwipeHoldExecuted) {
            isLongPressExecuted = true
            strokeKeySet.clear()
            clearAllHighlights()
            inputProcessor.resetStroke()
            updatePreview()
            calibrateFourKeyPositions()
            vibrate(70)
            val message = "点字キーの位置を更新しました"
            announceForAccessibility(message)
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    private val oneFingerLeftSwipeHoldRunnable = Runnable {
        if (activePointers.size == 1 && maxPointerCount == 1 && !isHoldSwipeExecuted && !isLongPressExecuted && !isSwipeHoldExecuted) {
            val tp = activePointers.values.firstOrNull()
            if (tp != null) {
                val dx = tp.lastX - tp.startX
                val dy = tp.lastY - tp.startY
                if (dx < -swipeThresholdPx && abs(dx) > abs(dy)) {
                    isSwipeHoldExecuted = true
                    isSwipeLeftHoldPending = false
                    strokeKeySet.clear()
                    clearAllHighlights()
                    inputProcessor.resetStroke()
                    updatePreview()
                    vibrate(50)
                    listener?.onDeleteLeftGesture()
                }
            }
        }
    }

    private val oneFingerRightSwipeHoldRunnable = Runnable {
        if (activePointers.size == 1 && maxPointerCount == 1 && !isHoldSwipeExecuted && !isLongPressExecuted && !isSwipeHoldExecuted) {
            val tp = activePointers.values.firstOrNull()
            if (tp != null) {
                val dx = tp.lastX - tp.startX
                val dy = tp.lastY - tp.startY
                if (dx > swipeThresholdPx && abs(dx) > abs(dy)) {
                    isSwipeHoldExecuted = true
                    isSwipeRightHoldPending = false
                    strokeKeySet.clear()
                    clearAllHighlights()
                    inputProcessor.resetStroke()
                    updatePreview()
                    vibrate(50)
                    listener?.onDeleteRightGesture()
                }
            }
        }
    }

    private val holdAndSwipeHoldRunnable = Runnable {
        if (activePointers.size == 2 && !isLongPressExecuted && !isSwipeHoldExecuted && !isCurrentHoldSwipeHoldExecuted) {
            val swipingPointer = activePointers[pendingHoldSwipePointerId]
            val anchorPointer = activePointers.values.firstOrNull { it.pointerId != pendingHoldSwipePointerId }
            val isAnchorStationary = anchorPointer != null &&
                abs(anchorPointer.lastX - anchorPointer.startX) <= swipeThresholdPx &&
                abs(anchorPointer.lastY - anchorPointer.startY) <= swipeThresholdPx

            if (swipingPointer != null && isAnchorStationary) {
                val dx = swipingPointer.lastX - swipingPointer.startX
                val dy = swipingPointer.lastY - swipingPointer.startY
                if (abs(dx) > swipeThresholdPx || abs(dy) > swipeThresholdPx) {
                    isCurrentHoldSwipeHoldExecuted = true
                    isHoldSwipeExecuted = true
                    pendingHoldSwipeHoldDir = 0
                    strokeKeySet.clear()
                    clearAllHighlights()
                    vibrate(50)
                    if (abs(dx) > abs(dy)) {
                        if (dx < -swipeThresholdPx) {
                            listener?.onCursorStartOfLine()
                        } else if (dx > swipeThresholdPx) {
                            listener?.onCursorEndOfLine()
                        }
                    } else {
                        if (dy < -swipeThresholdPx) {
                            listener?.onCursorStartOfText()
                        } else if (dy > swipeThresholdPx) {
                            listener?.onCursorEndOfText()
                        }
                    }
                }
            }
        }
    }

    private val twoFingerSwipeHoldRunnable = Runnable {
        if (activePointers.size == 2 && !isLongPressExecuted && !isSwipeHoldExecuted && !isTwoFingerSwipeHoldExecuted && !isHoldSwipeExecuted) {
            val pointers = activePointers.values.toList()
            val p0 = pointers[0]
            val p1 = pointers[1]
            val p0Dx = p0.lastX - p0.startX
            val p0Dy = p0.lastY - p0.startY
            val p1Dx = p1.lastX - p1.startX
            val p1Dy = p1.lastY - p1.startY

            val dir0 = if (abs(p0Dx) > abs(p0Dy)) {
                if (p0Dx < -swipeThresholdPx) 1 else if (p0Dx > swipeThresholdPx) 2 else 0
            } else {
                if (p0Dy < -swipeThresholdPx) 3 else if (p0Dy > swipeThresholdPx) 4 else 0
            }
            val dir1 = if (abs(p1Dx) > abs(p1Dy)) {
                if (p1Dx < -swipeThresholdPx) 1 else if (p1Dx > swipeThresholdPx) 2 else 0
            } else {
                if (p1Dy < -swipeThresholdPx) 3 else if (p1Dy > swipeThresholdPx) 4 else 0
            }

            if (dir0 != 0 && dir0 == dir1) {
                isTwoFingerSwipeHoldExecuted = true
                isSwipeHoldExecuted = true
                pendingTwoFingerSwipeHoldDir = 0
                strokeKeySet.clear()
                clearAllHighlights()
                vibrate(50)
                when (dir0) {
                    1 -> listener?.onSelectAll()
                    2 -> listener?.onPaste()
                    3 -> listener?.onCut()
                    4 -> listener?.onCopy()
                }
            }
        }
    }

    private fun cancelTwoFingerSwipeHold() {
        pendingTwoFingerSwipeHoldDir = 0
        longPressHandler.removeCallbacks(twoFingerSwipeHoldRunnable)
    }

    private fun cancelHoldThenHold() {
        longPressHandler.removeCallbacks(holdThenHoldRunnable)
    }

    private fun cancelHoldAndSwipeHold() {
        pendingHoldSwipeHoldDir = 0
        pendingHoldSwipePointerId = MotionEvent.INVALID_POINTER_ID
        longPressHandler.removeCallbacks(holdAndSwipeHoldRunnable)
    }

    private fun cancelMultiFingerLongPress() {
        longPressHandler.removeCallbacks(twoFingerLongPressRunnable)
        longPressHandler.removeCallbacks(threeFingerLongPressRunnable)
        longPressHandler.removeCallbacks(fourFingerLongPressRunnable)
    }

    private fun cancelOneFingerSwipeHold() {
        isSwipeLeftHoldPending = false
        isSwipeRightHoldPending = false
        longPressHandler.removeCallbacks(oneFingerLeftSwipeHoldRunnable)
        longPressHandler.removeCallbacks(oneFingerRightSwipeHoldRunnable)
    }

    // バイブレーター
    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    init {
        refreshKeyOrder()

        // 上部プレビューバー: TalkBack探索で状態を読み上げ可能にする
        binding.braillePreviewBar.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        binding.braillePreviewBar.isFocusable = true

        // 下部キーエリア: 内部個別ボタンやコンテナ自体へのTalkBackフォーカスを抑止し、
        // 上部の変換候補やショートカットツールバーで1本指スワイプした際にキーボードへフォーカスが吸われないようにする
        binding.brailleKeysContainer.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        binding.brailleKeysContainer.isFocusable = false
        binding.brailleKeysContainer.isClickable = false

        binding.brailleKey1.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        binding.brailleKey2.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        binding.brailleKey3.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        binding.brailleKey4.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS

        // 親ViewGroup自体もフォーカスを奪わず、上部の候補エリアやツールバーでのTalkBackスワイプナビゲーションを阻害しない
        this.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        this.isFocusable = false
        this.isClickable = false

        loadSavedKeyPositions()
        applyTheme()
        updatePreview()
    }

    /**
     * 設定からキーの並び順（左から右の4スロット）を読み込み、表示ラベルを更新する
     */
    fun refreshKeyOrder() {
        val orderPref = try {
            defaultPrefs.getString(KEY_BRAILLE_KEY_ORDER, "1_2_3_space")
        } catch (_: Exception) {
            "1_2_3_space"
        }
        keyOrder = when (orderPref) {
            "space_3_2_1" -> intArrayOf(4, 3, 2, 1)
            "3_2_1_space" -> intArrayOf(3, 2, 1, 4)
            "space_1_2_3" -> intArrayOf(4, 1, 2, 3)
            else -> intArrayOf(1, 2, 3, 4) // "1_2_3_space"
        }

        val titleViews = listOf(
            binding.brailleKey1Title,
            binding.brailleKey2Title,
            binding.brailleKey3Title,
            binding.brailleKey4Title
        )
        val subViews = listOf(
            binding.brailleKey1Sub,
            binding.brailleKey2Sub,
            binding.brailleKey3Sub,
            binding.brailleKey4Sub
        )

        for (slot in 0 until 4) {
            val logicalKey = keyOrder[slot]
            val titleView = titleViews[slot]
            val subView = subViews[slot]
            when (logicalKey) {
                1 -> {
                    titleView.text = "1"
                    titleView.textSize = 26f
                    subView.text = "① / ④"
                }
                2 -> {
                    titleView.text = "2"
                    titleView.textSize = 26f
                    subView.text = "② / ⑤"
                }
                3 -> {
                    titleView.text = "3"
                    titleView.textSize = 26f
                    subView.text = "③ / ⑥"
                }
                4 -> {
                    titleView.text = "半"
                    titleView.textSize = 24f
                    subView.text = "半 / ⑦⑧"
                }
            }
        }
    }

    /**
     * 保存済みの4点キー位置を読み込む
     */
    private fun loadSavedKeyPositions() {
        hasCustomKeyPositions = prefs.getBoolean(KEY_HAS_CUSTOM_POS, false)
        if (hasCustomKeyPositions) {
            for (i in 0 until 4) {
                customNormX[i] = prefs.getFloat("key_${i + 1}_norm_x", (i + 0.5f) / 4f)
                customNormY[i] = prefs.getFloat("key_${i + 1}_norm_y", 0.5f)
            }
        }
    }

    /**
     * 現在押されている4本指の位置に合わせて点字キー（キー1〜4）の位置を更新・保存する
     */
    private fun calibrateFourKeyPositions() {
        val container = binding.brailleKeysContainer
        val cW = container.width
        val cH = container.height
        if (cW <= 0 || cH <= 0 || activePointers.size != 4) return

        val viewLoc = IntArray(2)
        getLocationOnScreen(viewLoc)
        val containerLoc = IntArray(2)
        container.getLocationOnScreen(containerLoc)

        // X座標の昇順（左から右）にソートしてキー1〜4に割り当てる
        val sortedPointers = activePointers.values.sortedBy { it.lastX }
        val editor = prefs.edit()
        editor.putBoolean(KEY_HAS_CUSTOM_POS, true)

        for (i in 0 until 4) {
            val tp = sortedPointers[i]
            val localX = (viewLoc[0] + tp.lastX) - containerLoc[0]
            val localY = (viewLoc[1] + tp.lastY) - containerLoc[1]
            val normX = (localX / cW.toFloat()).coerceIn(0.05f, 0.95f)
            val normY = (localY / cH.toFloat()).coerceIn(0.08f, 0.92f)
            customNormX[i] = normX
            customNormY[i] = normY
            editor.putFloat("key_${i + 1}_norm_x", normX)
            editor.putFloat("key_${i + 1}_norm_y", normY)
        }
        editor.apply()
        hasCustomKeyPositions = true
        applyCustomKeyPositions()
    }

    /**
     * カスタム位置設定時の4スロットの水平境界 [0, b1, b2, b3, cW] を算出する
     */
    private fun computeCustomSlotBounds(cW: Int): IntArray {
        val density = resources.displayMetrics.density
        val minSlotWidth = (44f * density).roundToInt().coerceAtMost((cW / 4).coerceAtLeast(1))
        val bounds = IntArray(5)
        bounds[0] = 0
        bounds[4] = cW
        for (i in 1..3) {
            val rawMid = ((customNormX[i - 1] + customNormX[i]) * 0.5f * cW).roundToInt()
            val minBound = bounds[i - 1] + minSlotWidth
            val maxBound = cW - (4 - i) * minSlotWidth
            bounds[i] = rawMid.coerceIn(minBound, maxBound)
        }
        return bounds
    }

    /**
     * カスタムキー位置が設定されている場合、4つのキーViewを指定位置に再配置する
     * 横位置はキャリブレーション結果に合わせて4分割し、縦幅はキーエリア全域を使用する
     */
    private fun applyCustomKeyPositions() {
        if (!hasCustomKeyPositions) return
        val container = binding.brailleKeysContainer
        val cW = container.width
        val cH = container.height
        if (cW <= 0 || cH <= 0) return

        val density = resources.displayMetrics.density
        val keys = listOf(
            binding.brailleKey1,
            binding.brailleKey2,
            binding.brailleKey3,
            binding.brailleKey4
        )

        val bounds = computeCustomSlotBounds(cW)
        val hMargin = (3f * density).roundToInt()
        val vMargin = (3f * density).roundToInt()
        val keyHeight = (cH - vMargin * 2).coerceAtLeast(1)
        val top = vMargin.coerceIn(0, max(0, cH - keyHeight))

        for (i in 0 until 4) {
            val keyView = keys[i]
            val slotLeft = bounds[i]
            val slotRight = bounds[i + 1]
            val slotWidth = (slotRight - slotLeft).coerceAtLeast(1)
            val keyWidth = (slotWidth - hMargin * 2).coerceAtLeast(1)
            val left = slotLeft + ((slotWidth - keyWidth) / 2)

            val lp = keyView.layoutParams as? LinearLayout.LayoutParams
            if (lp != null && (
                lp.width != keyWidth ||
                lp.height != keyHeight ||
                lp.weight != 0f ||
                lp.leftMargin != hMargin ||
                lp.rightMargin != hMargin ||
                lp.topMargin != vMargin ||
                lp.bottomMargin != vMargin
            )) {
                lp.width = keyWidth
                lp.height = keyHeight
                lp.weight = 0f
                lp.setMargins(hMargin, vMargin, hMargin, vMargin)
                keyView.layoutParams = lp
            }
            keyView.measure(
                MeasureSpec.makeMeasureSpec(keyWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(keyHeight, MeasureSpec.EXACTLY)
            )
            keyView.layout(left, top, left + keyWidth, top + keyHeight)
        }
    }

    /**
     * 現在の点字キーボード全域（上部プレビューバー・左右端・下端余白を含む）のスクリーン座標矩形を算出する
     */
    private fun computePassthroughRect(): Rect? {
        if (width <= 0 || height <= 0) {
            return null
        }
        val viewLoc = IntArray(2)
        getLocationOnScreen(viewLoc)
        val left = viewLoc[0]
        val top = viewLoc[1]
        val right = viewLoc[0] + width
        val bottom = viewLoc[1] + height
        if (right <= left || bottom <= top) return null
        return Rect(left, top, right, bottom)
    }

    private fun scheduleSyncPassthroughRegion() {
        removeCallbacks(delayedSyncPassthroughRunnable)
        post { syncPassthroughRegion() }
        postDelayed(delayedSyncPassthroughRunnable, 350L)
    }

    /**
     * 点字キーボードの表示状態・座標に応じて、TalkBackパススルー領域を更新または解除する
     */
    fun syncPassthroughRegion() {
        if (!isShown || visibility != View.VISIBLE || windowVisibility != View.VISIBLE) {
            removeCallbacks(delayedSyncPassthroughRunnable)
            lastPassthroughRect = null
            BraillePassthroughAccessibilityService.clearPassthroughRegion(
                BraillePassthroughAccessibilityService.OWNER_BRAILLE
            )
            return
        }
        val rect = computePassthroughRect()
        if (rect == null) {
            lastPassthroughRect = null
            BraillePassthroughAccessibilityService.clearPassthroughRegion(
                BraillePassthroughAccessibilityService.OWNER_BRAILLE
            )
            return
        }
        lastPassthroughRect = Rect(rect)
        BraillePassthroughAccessibilityService.updatePassthroughRegion(
            Region(rect),
            BraillePassthroughAccessibilityService.OWNER_BRAILLE
        )
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility == View.VISIBLE && isShown) {
            refreshKeyOrder()
            scheduleSyncPassthroughRegion()
        } else {
            removeCallbacks(delayedSyncPassthroughRunnable)
            lastPassthroughRect = null
            BraillePassthroughAccessibilityService.clearPassthroughRegion(
                BraillePassthroughAccessibilityService.OWNER_BRAILLE
            )
        }
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == View.VISIBLE && isShown) {
            refreshKeyOrder()
            scheduleSyncPassthroughRegion()
        } else {
            removeCallbacks(delayedSyncPassthroughRunnable)
            lastPassthroughRect = null
            BraillePassthroughAccessibilityService.clearPassthroughRegion(
                BraillePassthroughAccessibilityService.OWNER_BRAILLE
            )
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        this.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        this.isFocusable = false
        this.isClickable = false
        try {
            defaultPrefs.registerOnSharedPreferenceChangeListener(preferenceChangeListener)
        } catch (_: Exception) {}
        try {
            viewTreeObserver.addOnGlobalLayoutListener(globalLayoutListener)
        } catch (_: Exception) {}
        refreshKeyOrder()
        scheduleSyncPassthroughRegion()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(delayedSyncPassthroughRunnable)
        try {
            viewTreeObserver.removeOnGlobalLayoutListener(globalLayoutListener)
        } catch (_: Exception) {}
        try {
            defaultPrefs.unregisterOnSharedPreferenceChangeListener(preferenceChangeListener)
        } catch (_: Exception) {}
        lastPassthroughRect = null
        BraillePassthroughAccessibilityService.clearPassthroughRegion(
            BraillePassthroughAccessibilityService.OWNER_BRAILLE
        )
        super.onDetachedFromWindow()
    }

    /**
     * テーマ設定
     */
    fun setKeyboardTheme(
        backgroundColor: Int,
        keyBackgroundColor: Int,
        textColor: Int
    ) {
        customBgColor = backgroundColor
        customKeyBgColor = keyBackgroundColor
        customTextColor = textColor
        applyTheme()
    }

    private fun applyTheme() {
        val keyBgColor = customKeyBgColor ?: if (isAyameMode) {
            Color.parseColor("#2D3133")
        } else {
            Color.parseColor("#3C4043")
        }

        val textColor = customTextColor ?: Color.WHITE
        val rootBgColor = customBgColor ?: if (isAyameMode) {
            Color.parseColor("#1B1B1F")
        } else {
            Color.parseColor("#202124")
        }

        binding.brailleRootLayout.setBackgroundColor(rootBgColor)

        // 各キーの背景を描画
        val keyViews = listOf(
            binding.brailleKey1,
            binding.brailleKey2,
            binding.brailleKey3,
            binding.brailleKey4
        )

        for (keyView in keyViews) {
            val shape = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 16f * resources.displayMetrics.density
                setColor(keyBgColor)
            }
            keyView.background = shape
        }

        // テキスト色の適用
        val textViews = listOf(
            binding.brailleKey1Title, binding.brailleKey1Sub,
            binding.brailleKey2Title, binding.brailleKey2Sub,
            binding.brailleKey3Title, binding.brailleKey3Sub,
            binding.brailleKey4Title, binding.brailleKey4Sub,
            binding.brailleModeBadge, binding.brailleStatusBadge
        )
        for (tv in textViews) {
            tv.setTextColor(textColor)
        }
    }

    private fun setKeyHighlight(keyIndex: Int, isPressed: Boolean) {
        val slotIndex = keyOrder.indexOf(keyIndex)
        val keyView = when (slotIndex) {
            0 -> binding.brailleKey1
            1 -> binding.brailleKey2
            2 -> binding.brailleKey3
            3 -> binding.brailleKey4
            else -> return
        }

        val baseColor = customKeyBgColor ?: if (isAyameMode) {
            Color.parseColor("#2D3133")
        } else {
            Color.parseColor("#3C4043")
        }

        val highlightColor = if (isPressed) {
            Color.parseColor("#5C6B73")
        } else {
            baseColor
        }

        val shape = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 16f * resources.displayMetrics.density
            setColor(highlightColor)
        }
        keyView.background = shape
    }

    private fun clearAllHighlights() {
        for (i in 1..4) {
            setKeyHighlight(i, false)
        }
    }

    /**
     * 座標から論理キー番号 (1〜4) を判定
     * 縦方向はキーエリア全域を有効とし、横方向（X座標）で4つの点を隙間なく判定する
     */
    private fun getKeyIndexAtPosition(
        x: Float,
        y: Float,
        allowOutsideVerticalBounds: Boolean = false
    ): Int {
        if (!allowOutsideVerticalBounds && !isTouchInKeysArea(x, y)) {
            return 0
        }
        val container = binding.brailleKeysContainer
        val cW = container.width
        if (cW <= 0) return 0

        val containerLeft = binding.brailleRootLayout.left + container.left
        val localX = (x - containerLeft).coerceIn(0f, cW.toFloat())

        val slot = if (hasCustomKeyPositions) {
            val bounds = computeCustomSlotBounds(cW)
            var foundSlot = 3
            for (i in 0 until 4) {
                if (localX < bounds[i + 1] || i == 3) {
                    foundSlot = i
                    break
                }
            }
            foundSlot
        } else {
            ((localX / cW.toFloat()) * 4f).toInt().coerceIn(0, 3)
        }
        return keyOrder[slot]
    }

    /**
     * 座標 (x, y) が点字キーボードの入力エリア（上部プレビューバー・左右端・下端余白を含む全域）内にあるかを判定
     */
    private fun isTouchInKeysArea(x: Float, y: Float): Boolean {
        if (width <= 0 || height <= 0) {
            return false
        }
        return x >= 0f && x <= width.toFloat() && y >= 0f && y <= height.toFloat()
    }

    /**
     * 座標 (x, y) が上部プレビューバーを除いた 4点キーコンテナ領域内にあるかを判定（ホバー探索用）
     * ホバー探索時にプレビューバーの「点字入力 x打目」読み上げを保持するために使用する
     */
    private fun isTouchInKeysContainer(x: Float, y: Float): Boolean {
        val container = binding.brailleKeysContainer
        if (width <= 0 || height <= 0 || container.width <= 0 || container.height <= 0) {
            return false
        }
        val containerTop = (binding.brailleRootLayout.top + container.top).toFloat()
        return x >= 0f && x <= width.toFloat() && y >= containerTop && y <= height.toFloat()
    }

    /**
     * 座標 (x, y) が変換候補エリア・ショートカットツールバーエリア等のキーボード上部領域に入ったかを判定
     */
    private fun isTouchInUpperToolbarOrCandidatesArea(x: Float, y: Float): Boolean {
        val viewLoc = IntArray(2)
        getLocationOnScreen(viewLoc)
        val screenY = viewLoc[1] + y
        // BrailleKeyboardView の上端（y < 0）より上に出た場合（変換候補エリア・候補タブ・ショートカットツールバーエリア）
        return screenY < viewLoc[1]
    }

    /**
     * 画面座標 (screenX, screenY) の下にある変換候補エリアまたはショートカットツールバー内の操作対象Viewを検索する
     */
    private fun findUpperAreaTargetViewAt(screenX: Float, screenY: Float): View? {
        val root = parent as? ViewGroup ?: return null
        val targetContainerIds = intArrayOf(
            R.id.suggestionView_parent,
            R.id.candidate_tab_layout,
            R.id.shortcut_toolbar_recyclerview,
            R.id.candidates_row_view
        )
        for (id in targetContainerIds) {
            val container = root.findViewById<View>(id) ?: continue
            if (!container.isShown || container.visibility != View.VISIBLE) continue
            val found = findAccessibleViewAtRecursive(container, screenX, screenY)
            if (found != null) return found
        }
        return null
    }

    private fun findAccessibleViewAtRecursive(view: View, screenX: Float, screenY: Float): View? {
        if (!view.isShown || view.visibility != View.VISIBLE) return null
        val id = view.id
        if (id == R.id.suggestion_focus_loop_start ||
            id == R.id.suggestion_focus_loop_end ||
            id == R.id.accessibility_announcement_view
        ) {
            return null
        }

        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        val left = loc[0].toFloat()
        val top = loc[1].toFloat()
        val right = left + view.width
        val bottom = top + view.height
        if (screenX < left || screenX > right || screenY < top || screenY > bottom) {
            return null
        }

        if (view is ViewGroup) {
            for (i in view.childCount - 1 downTo 0) {
                val child = view.getChildAt(i)
                val found = findAccessibleViewAtRecursive(child, screenX, screenY)
                if (found != null) return found
            }
        }

        // RecyclerView や ConstraintLayout などの大枠コンテナ自体は除外し、実際のアイテム・ボタンを対象とする
        if (id == R.id.suggestionView_parent ||
            id == R.id.suggestion_recycler_view ||
            id == R.id.shortcut_toolbar_recyclerview ||
            id == R.id.candidates_row_view ||
            id == R.id.candidate_tab_layout ||
            id == R.id.empty_icons_container
        ) {
            return null
        }

        val hasA11yContent = !view.contentDescription.isNullOrEmpty() ||
            (view is TextView && !view.text.isNullOrEmpty())
        val isInteractiveItem = view.isClickable || view.isFocusable ||
            (view.importantForAccessibility == View.IMPORTANT_FOR_ACCESSIBILITY_YES && hasA11yContent)

        return if (isInteractiveItem) view else null
    }

    /**
     * 上部エリア（変換候補・ショートカットツールバー）への1本指ドラッグ中のTalkBackフォーカス更新
     */
    private fun updateUpperAreaExploration(x: Float, y: Float) {
        val viewLoc = IntArray(2)
        getLocationOnScreen(viewLoc)
        val screenX = viewLoc[0] + x
        val screenY = viewLoc[1] + y

        val targetView = findUpperAreaTargetViewAt(screenX, screenY)
        if (targetView != currentUpperHoveredView) {
            currentUpperHoveredView?.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_HOVER_EXIT)
            currentUpperHoveredView = targetView
            if (targetView != null) {
                targetView.performAccessibilityAction(
                    AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS,
                    null
                )
                targetView.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_HOVER_ENTER)
                vibrate(15)
            }
        }
    }

    private fun finishUpperAreaExploration() {
        currentUpperHoveredView?.let { target ->
            target.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_HOVER_EXIT)
            target.performAccessibilityAction(
                AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS,
                null
            )
        }
        currentUpperHoveredView = null
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (isTouchInKeysArea(ev.x, ev.y)) {
            parent?.requestDisallowInterceptTouchEvent(true)
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchHoverEvent(event: MotionEvent): Boolean {
        if (isTouchInKeysContainer(event.x, event.y)) {
            return onHoverEvent(event)
        }
        if (isHoverActive || strokeKeySet.isNotEmpty() || hoverKey != 0 || isHoverGestureRecognized) {
            clearAllHighlights()
            strokeKeySet.clear()
            hoverKey = 0
            isHoverActive = false
            isHoverGestureRecognized = false
        }
        return super.dispatchHoverEvent(event)
    }

    private var hoverStartX = 0f
    private var hoverStartY = 0f
    private var hoverLastX = 0f
    private var hoverLastY = 0f
    private var hoverKey = 0
    private var isHoverActive = false
    private var isHoverGestureRecognized = false

    private fun startHoverSession(x: Float, y: Float) {
        hoverStartX = x
        hoverStartY = y
        hoverLastX = x
        hoverLastY = y
        isHoverActive = true
        isHoverGestureRecognized = false
        strokeKeySet.clear()

        hoverKey = getKeyIndexAtPosition(x, y)
        if (hoverKey > 0) {
            strokeKeySet.add(hoverKey)
            setKeyHighlight(hoverKey, true)
            announceKey(hoverKey)
            vibrate(15)
        }
    }

    override fun onHoverEvent(event: MotionEvent): Boolean {
        if (!isTouchInKeysContainer(event.x, event.y)) {
            clearAllHighlights()
            strokeKeySet.clear()
            hoverKey = 0
            isHoverActive = false
            isHoverGestureRecognized = false
            return super.onHoverEvent(event)
        }

        when (event.action) {
            MotionEvent.ACTION_HOVER_ENTER -> {
                startHoverSession(event.x, event.y)
                return true
            }

            MotionEvent.ACTION_HOVER_MOVE -> {
                if (!isHoverActive) {
                    startHoverSession(event.x, event.y)
                    return true
                }
                hoverLastX = event.x
                hoverLastY = event.y
                val dx = hoverLastX - hoverStartX
                val dy = hoverLastY - hoverStartY

                if (abs(dx) > swipeThresholdPx || abs(dy) > swipeThresholdPx) {
                    isHoverGestureRecognized = true
                }

                val currentKey = getKeyIndexAtPosition(event.x, event.y)
                if (currentKey > 0 && currentKey != hoverKey && !isHoverGestureRecognized) {
                    clearAllHighlights()
                    hoverKey = currentKey
                    strokeKeySet.clear()
                    strokeKeySet.add(currentKey)
                    setKeyHighlight(currentKey, true)
                    announceKey(currentKey)
                    vibrate(10)
                }
                return true
            }

            MotionEvent.ACTION_HOVER_EXIT -> {
                if (!isHoverActive) {
                    return true
                }
                hoverLastX = event.x
                hoverLastY = event.y
                val dx = hoverLastX - hoverStartX
                val dy = hoverLastY - hoverStartY

                clearAllHighlights()

                val containerTop = binding.brailleRootLayout.top + binding.brailleKeysContainer.top
                val isSlideToUpperArea = event.y <= containerTop + 8f ||
                    isTouchInUpperToolbarOrCandidatesArea(event.x, event.y)

                if (!isSlideToUpperArea) {
                    if (isHoverGestureRecognized || abs(dx) > swipeThresholdPx || abs(dy) > swipeThresholdPx) {
                        handleGesture(dx, dy, 1)
                    } else if (strokeKeySet.isNotEmpty()) {
                        handleTap()
                    }
                }

                strokeKeySet.clear()
                hoverKey = 0
                isHoverActive = false
                isHoverGestureRecognized = false
                return true
            }
        }
        return true
    }

    private fun announceKey(keyIndex: Int) {
        val name = when (keyIndex) {
            1 -> if (inputProcessor.currentStep == BrailleStrokeStep.FIRST_STROKE) "1の点" else "4の点"
            2 -> if (inputProcessor.currentStep == BrailleStrokeStep.FIRST_STROKE) "2の点" else "5の点"
            3 -> if (inputProcessor.currentStep == BrailleStrokeStep.FIRST_STROKE) "3の点" else "6の点"
            4 -> if (inputProcessor.currentStep == BrailleStrokeStep.FIRST_STROKE) "ハンスペース、7の点" else "ハンスペース、8の点"
            else -> return
        }
        announceForAccessibility(name)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        applyCustomKeyPositions()
        val rect = Rect(0, 0, width, height)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            systemGestureExclusionRects = listOf(rect)
        }
        scheduleSyncPassthroughRegion()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        if (action == MotionEvent.ACTION_DOWN && !isTouchInKeysArea(event.getX(0), event.getY(0))) {
            return false
        }
        val actionIndex = event.actionIndex

        when (action) {
            MotionEvent.ACTION_DOWN -> {
                cancelMultiFingerLongPress()
                cancelOneFingerSwipeHold()
                cancelHoldAndSwipeHold()
                cancelHoldThenHold()
                cancelTwoFingerSwipeHold()
                finishUpperAreaExploration()
                activePointers.clear()
                strokeKeySet.clear()
                maxPointerCount = 1
                isGestureRecognized = false
                isHoldSwipeExecuted = false
                isCurrentHoldSwipeHoldExecuted = false
                isHoldThenHoldExecuted = false
                isHoldTwoFingerSwipeExecuted = false
                isTwoFingerSwipeHoldExecuted = false
                isLongPressExecuted = false
                isSwipeHoldExecuted = false
                isExploringUpperArea = false
                lastNonAnchorSwipeDx = 0f
                lastNonAnchorSwipeDy = 0f
                hadAnchorAtPointerUp = false

                val pointerId = event.getPointerId(0)
                val x = event.getX(0)
                val y = event.getY(0)
                holdAnchorPointerId = pointerId
                activePointers[pointerId] = TouchPointer(
                    pointerId = pointerId,
                    startX = x,
                    startY = y,
                    startTime = System.currentTimeMillis(),
                    lastX = x,
                    lastY = y
                )

                val key = getKeyIndexAtPosition(x, y)
                if (key > 0) {
                    strokeKeySet.add(key)
                    setKeyHighlight(key, true)
                }
                vibrate(15)
                return true
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                cancelOneFingerSwipeHold()
                cancelHoldAndSwipeHold()
                cancelHoldThenHold()
                cancelTwoFingerSwipeHold()
                isCurrentHoldSwipeHoldExecuted = false
                isHoldThenHoldExecuted = false
                isTwoFingerSwipeHoldExecuted = false
                if (isExploringUpperArea) {
                    finishUpperAreaExploration()
                    isExploringUpperArea = false
                }
                val pointerId = event.getPointerId(actionIndex)
                val x = event.getX(actionIndex)
                val y = event.getY(actionIndex)
                val now = System.currentTimeMillis()
                activePointers[pointerId] = TouchPointer(
                    pointerId = pointerId,
                    startX = x,
                    startY = y,
                    startTime = now,
                    lastX = x,
                    lastY = y
                )
                maxPointerCount = max(maxPointerCount, event.pointerCount)

                var isSequentialSecondFingerHold = false
                if (activePointers.size == 2) {
                    isHoldTwoFingerSwipeExecuted = false
                    val otherPointer = activePointers.values.firstOrNull { it.pointerId != pointerId }
                    val isOtherStationary = otherPointer != null &&
                        abs(otherPointer.lastX - otherPointer.startX) <= swipeThresholdPx &&
                        abs(otherPointer.lastY - otherPointer.startY) <= swipeThresholdPx
                    if (isOtherStationary && otherPointer != null) {
                        holdAnchorPointerId = otherPointer.pointerId
                        if ((now - otherPointer.startTime) >= sequentialHoldDelayThresholdMs || isHoldSwipeExecuted) {
                            isSequentialSecondFingerHold = true
                        }
                    }
                } else if (activePointers.size == 3) {
                    val existingStationary = activePointers.values.firstOrNull { p ->
                        p.pointerId != pointerId &&
                            abs(p.lastX - p.startX) <= swipeThresholdPx &&
                            abs(p.lastY - p.startY) <= swipeThresholdPx
                    }
                    if (holdAnchorPointerId == MotionEvent.INVALID_POINTER_ID ||
                        !activePointers.containsKey(holdAnchorPointerId)
                    ) {
                        holdAnchorPointerId = existingStationary?.pointerId ?: MotionEvent.INVALID_POINTER_ID
                    }
                } else if (activePointers.size >= 4) {
                    holdAnchorPointerId = MotionEvent.INVALID_POINTER_ID
                }

                val key = getKeyIndexAtPosition(x, y, allowOutsideVerticalBounds = true)
                if (key > 0 && !isHoldSwipeExecuted && !isLongPressExecuted && !isSwipeHoldExecuted) {
                    strokeKeySet.add(key)
                    setKeyHighlight(key, true)
                }
                vibrate(15)

                cancelMultiFingerLongPress()
                if (activePointers.size == 2 && isSequentialSecondFingerHold && !isLongPressExecuted && !isSwipeHoldExecuted) {
                    longPressHandler.postDelayed(holdThenHoldRunnable, swipeHoldTimeoutMs)
                } else if (!isGestureRecognized && !isHoldSwipeExecuted && !isLongPressExecuted && !isSwipeHoldExecuted && !isHoldThenHoldExecuted) {
                    when (activePointers.size) {
                        2 -> longPressHandler.postDelayed(twoFingerLongPressRunnable, longPressTimeoutMs)
                        3 -> longPressHandler.postDelayed(threeFingerLongPressRunnable, longPressTimeoutMs)
                        4 -> longPressHandler.postDelayed(fourFingerLongPressRunnable, longPressTimeoutMs)
                    }
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    val pId = event.getPointerId(i)
                    val tp = activePointers[pId]
                    if (tp != null) {
                        tp.lastX = event.getX(i)
                        tp.lastY = event.getY(i)
                        val dx = tp.lastX - tp.startX
                        val dy = tp.lastY - tp.startY
                        if (abs(dx) > swipeThresholdPx || abs(dy) > swipeThresholdPx) {
                            isGestureRecognized = true
                            cancelMultiFingerLongPress()
                            cancelHoldThenHold()
                        }

                        // キーボードエリアから1本指でドラッグして変換候補エリア・ショートカットツールバーエリアに入った場合、
                        // 点字キーボードのジェスチャー・入力をキャンセルしてTalkBackのタッチ探索（フォーカス＆読み上げ）に切り替える
                        if (activePointers.size == 1 && maxPointerCount == 1 &&
                            !isHoldSwipeExecuted && !isLongPressExecuted && !isSwipeHoldExecuted
                        ) {
                            if (!isExploringUpperArea && isTouchInUpperToolbarOrCandidatesArea(tp.lastX, tp.lastY)) {
                                isExploringUpperArea = true
                                cancelOneFingerSwipeHold()
                                cancelMultiFingerLongPress()
                                strokeKeySet.clear()
                                clearAllHighlights()
                            }
                            if (isExploringUpperArea) {
                                updateUpperAreaExploration(tp.lastX, tp.lastY)
                                continue
                            }
                        }

                        // 1本指の左右スワイプ後の長押し判定
                        if (activePointers.size == 1 && maxPointerCount == 1 &&
                            !isHoldSwipeExecuted && !isLongPressExecuted && !isSwipeHoldExecuted
                        ) {
                            if (dx < -swipeThresholdPx && abs(dx) > abs(dy)) {
                                if (isSwipeRightHoldPending) {
                                    isSwipeRightHoldPending = false
                                    longPressHandler.removeCallbacks(oneFingerRightSwipeHoldRunnable)
                                }
                                if (!isSwipeLeftHoldPending) {
                                    isSwipeLeftHoldPending = true
                                    swipeHoldAnchorX = tp.lastX
                                    swipeHoldAnchorY = tp.lastY
                                    longPressHandler.postDelayed(
                                        oneFingerLeftSwipeHoldRunnable,
                                        swipeHoldTimeoutMs
                                    )
                                } else if (abs(tp.lastX - swipeHoldAnchorX) > swipeHoldMoveSlopPx ||
                                    abs(tp.lastY - swipeHoldAnchorY) > swipeHoldMoveSlopPx
                                ) {
                                    // 指がまだ動いている間は基準座標を更新しタイマーをリセット
                                    swipeHoldAnchorX = tp.lastX
                                    swipeHoldAnchorY = tp.lastY
                                    longPressHandler.removeCallbacks(oneFingerLeftSwipeHoldRunnable)
                                    longPressHandler.postDelayed(
                                        oneFingerLeftSwipeHoldRunnable,
                                        swipeHoldTimeoutMs
                                    )
                                }
                            } else if (dx > swipeThresholdPx && abs(dx) > abs(dy)) {
                                if (isSwipeLeftHoldPending) {
                                    isSwipeLeftHoldPending = false
                                    longPressHandler.removeCallbacks(oneFingerLeftSwipeHoldRunnable)
                                }
                                if (!isSwipeRightHoldPending) {
                                    isSwipeRightHoldPending = true
                                    swipeHoldAnchorX = tp.lastX
                                    swipeHoldAnchorY = tp.lastY
                                    longPressHandler.postDelayed(
                                        oneFingerRightSwipeHoldRunnable,
                                        swipeHoldTimeoutMs
                                    )
                                } else if (abs(tp.lastX - swipeHoldAnchorX) > swipeHoldMoveSlopPx ||
                                    abs(tp.lastY - swipeHoldAnchorY) > swipeHoldMoveSlopPx
                                ) {
                                    // 指がまだ動いている間は基準座標を更新しタイマーをリセット
                                    swipeHoldAnchorX = tp.lastX
                                    swipeHoldAnchorY = tp.lastY
                                    longPressHandler.removeCallbacks(oneFingerRightSwipeHoldRunnable)
                                    longPressHandler.postDelayed(
                                        oneFingerRightSwipeHoldRunnable,
                                        swipeHoldTimeoutMs
                                    )
                                }
                            } else {
                                cancelOneFingerSwipeHold()
                            }
                        } else {
                            cancelOneFingerSwipeHold()
                        }
                    }
                }

                // 1本指ホールド + もう1本指でのスワイプしてホールド（行頭・行末・文頭・文末）の判定
                if (activePointers.size == 2 && !isLongPressExecuted && !isSwipeHoldExecuted && !isExploringUpperArea) {
                    val pointers = activePointers.values.toList()
                    val p0 = pointers[0]
                    val p1 = pointers[1]
                    val p0Moved = abs(p0.lastX - p0.startX) > swipeThresholdPx || abs(p0.lastY - p0.startY) > swipeThresholdPx
                    val p1Moved = abs(p1.lastX - p1.startX) > swipeThresholdPx || abs(p1.lastY - p1.startY) > swipeThresholdPx

                    val swipingPointer = when {
                        p0Moved && !p1Moved -> p0
                        p1Moved && !p0Moved -> p1
                        else -> null
                    }

                    if (swipingPointer != null) {
                        val sDx = swipingPointer.lastX - swipingPointer.startX
                        val sDy = swipingPointer.lastY - swipingPointer.startY
                        val dir = if (abs(sDx) > abs(sDy)) {
                            if (sDx < -swipeThresholdPx) 1 else if (sDx > swipeThresholdPx) 2 else 0
                        } else {
                            if (sDy < -swipeThresholdPx) 3 else if (sDy > swipeThresholdPx) 4 else 0
                        }

                        if (dir != 0) {
                            if (isCurrentHoldSwipeHoldExecuted) {
                                // 既にこのスワイプでホールド動作を実行済み
                            } else if (pendingHoldSwipeHoldDir != dir || pendingHoldSwipePointerId != swipingPointer.pointerId) {
                                pendingHoldSwipeHoldDir = dir
                                pendingHoldSwipePointerId = swipingPointer.pointerId
                                holdSwipeHoldAnchorX = swipingPointer.lastX
                                holdSwipeHoldAnchorY = swipingPointer.lastY
                                longPressHandler.removeCallbacks(holdAndSwipeHoldRunnable)
                                longPressHandler.postDelayed(holdAndSwipeHoldRunnable, swipeHoldTimeoutMs)
                            } else if (abs(swipingPointer.lastX - holdSwipeHoldAnchorX) > swipeHoldMoveSlopPx ||
                                abs(swipingPointer.lastY - holdSwipeHoldAnchorY) > swipeHoldMoveSlopPx
                            ) {
                                // スワイプ指がまだ動いている間は基準座標を更新しタイマーをリセット
                                holdSwipeHoldAnchorX = swipingPointer.lastX
                                holdSwipeHoldAnchorY = swipingPointer.lastY
                                longPressHandler.removeCallbacks(holdAndSwipeHoldRunnable)
                                longPressHandler.postDelayed(holdAndSwipeHoldRunnable, swipeHoldTimeoutMs)
                            }
                        } else {
                            cancelHoldAndSwipeHold()
                        }
                    } else if (p0Moved && p1Moved) {
                        cancelHoldAndSwipeHold()
                        // 2本指スワイプ後にホールド（左:全選択, 上:切り取り, 下:コピー, 右:貼り付け）の判定
                        val p0Dx = p0.lastX - p0.startX
                        val p0Dy = p0.lastY - p0.startY
                        val p1Dx = p1.lastX - p1.startX
                        val p1Dy = p1.lastY - p1.startY

                        val dir0 = if (abs(p0Dx) > abs(p0Dy)) {
                            if (p0Dx < -swipeThresholdPx) 1 else if (p0Dx > swipeThresholdPx) 2 else 0
                        } else {
                            if (p0Dy < -swipeThresholdPx) 3 else if (p0Dy > swipeThresholdPx) 4 else 0
                        }
                        val dir1 = if (abs(p1Dx) > abs(p1Dy)) {
                            if (p1Dx < -swipeThresholdPx) 1 else if (p1Dx > swipeThresholdPx) 2 else 0
                        } else {
                            if (p1Dy < -swipeThresholdPx) 3 else if (p1Dy > swipeThresholdPx) 4 else 0
                        }

                        if (dir0 != 0 && dir0 == dir1) {
                            if (isTwoFingerSwipeHoldExecuted) {
                                // 既にこの2本指スワイプでホールド動作を実行済み
                            } else if (pendingTwoFingerSwipeHoldDir != dir0) {
                                pendingTwoFingerSwipeHoldDir = dir0
                                twoFingerSwipeHoldAnchor0X = p0.lastX
                                twoFingerSwipeHoldAnchor0Y = p0.lastY
                                twoFingerSwipeHoldAnchor1X = p1.lastX
                                twoFingerSwipeHoldAnchor1Y = p1.lastY
                                longPressHandler.removeCallbacks(twoFingerSwipeHoldRunnable)
                                longPressHandler.postDelayed(twoFingerSwipeHoldRunnable, swipeHoldTimeoutMs)
                            } else if (abs(p0.lastX - twoFingerSwipeHoldAnchor0X) > swipeHoldMoveSlopPx ||
                                abs(p0.lastY - twoFingerSwipeHoldAnchor0Y) > swipeHoldMoveSlopPx ||
                                abs(p1.lastX - twoFingerSwipeHoldAnchor1X) > swipeHoldMoveSlopPx ||
                                abs(p1.lastY - twoFingerSwipeHoldAnchor1Y) > swipeHoldMoveSlopPx
                            ) {
                                // まだ指が動いている間は基準座標を更新しタイマーをリセット
                                twoFingerSwipeHoldAnchor0X = p0.lastX
                                twoFingerSwipeHoldAnchor0Y = p0.lastY
                                twoFingerSwipeHoldAnchor1X = p1.lastX
                                twoFingerSwipeHoldAnchor1Y = p1.lastY
                                longPressHandler.removeCallbacks(twoFingerSwipeHoldRunnable)
                                longPressHandler.postDelayed(twoFingerSwipeHoldRunnable, swipeHoldTimeoutMs)
                            }
                        } else {
                            cancelTwoFingerSwipeHold()
                        }
                    } else {
                        cancelHoldAndSwipeHold()
                        cancelTwoFingerSwipeHold()
                    }
                } else {
                    cancelHoldAndSwipeHold()
                    cancelTwoFingerSwipeHold()
                }
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                cancelMultiFingerLongPress()
                cancelOneFingerSwipeHold()
                cancelHoldAndSwipeHold()
                cancelHoldThenHold()
                cancelTwoFingerSwipeHold()
                val pointerId = event.getPointerId(actionIndex)
                val upPointer = activePointers.remove(pointerId)
                if (isLongPressExecuted || isSwipeHoldExecuted || isExploringUpperArea || isHoldThenHoldExecuted || isTwoFingerSwipeHoldExecuted) {
                    return true
                }
                if (isCurrentHoldSwipeHoldExecuted) {
                    // 既に「1本指ホールド + もう1本指でスワイプしてホールド」を実行済みの場合は、
                    // 指を離したときに通常の1文字/1行カーソル移動が重複実行されないようにする
                    isCurrentHoldSwipeHoldExecuted = false
                    hadAnchorAtPointerUp = false
                    return true
                }
                if (upPointer != null) {
                    upPointer.lastX = event.getX(actionIndex)
                    upPointer.lastY = event.getY(actionIndex)
                    val dx = upPointer.lastX - upPointer.startX
                    val dy = upPointer.lastY - upPointer.startY

                    // 残っているポインタの中に静止しているホールド指があるか判定
                    val stationaryPointers = activePointers.values.filter { p ->
                        abs(p.lastX - p.startX) <= swipeThresholdPx &&
                            abs(p.lastY - p.startY) <= swipeThresholdPx
                    }
                    val hasStationaryAnchor = stationaryPointers.isNotEmpty()

                    if (abs(dx) > swipeThresholdPx || abs(dy) > swipeThresholdPx) {
                        if (maxPointerCount <= 3 && hasStationaryAnchor) {
                            if (activePointers.size >= 2) {
                                // 3本指（1本指ホールド + 2本指スワイプ）でのスワイプ指の1本目が離れたケース
                                val otherSwipingPointer = activePointers.values.firstOrNull { p ->
                                    p.pointerId != holdAnchorPointerId &&
                                        !stationaryPointers.any { it.pointerId == p.pointerId }
                                } ?: activePointers.values.firstOrNull { p ->
                                    p.pointerId != stationaryPointers.first().pointerId
                                }
                                if (!isHoldTwoFingerSwipeExecuted && otherSwipingPointer != null) {
                                    isHoldTwoFingerSwipeExecuted = true
                                    isHoldSwipeExecuted = true
                                    strokeKeySet.clear()
                                    clearAllHighlights()
                                    handleHoldAndTwoFingerSwipe(dx, dy)
                                }
                            } else if (isHoldTwoFingerSwipeExecuted) {
                                // 既に「1本指ホールド + 2本指スワイプ」を実行済みの2本目のスワイプ指が離れたケース
                                isHoldTwoFingerSwipeExecuted = false
                            } else {
                                // 1本指ホールド + もう1本指スワイプが確定
                                isHoldSwipeExecuted = true
                                strokeKeySet.clear()
                                handleHoldAndSwipe(dx, dy)
                            }
                        } else {
                            // 2本指同時スワイプ等のため記録しておく
                            lastNonAnchorSwipeDx = dx
                            lastNonAnchorSwipeDy = dy
                            hadAnchorAtPointerUp = false
                        }
                    } else {
                        // 離れた指自体が静止（ホールド指）だった場合、
                        // 残っているスワイプ指が直後に ACTION_UP されるケースに備えて記録
                        hadAnchorAtPointerUp = true
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                cancelMultiFingerLongPress()
                cancelOneFingerSwipeHold()
                cancelHoldAndSwipeHold()
                cancelHoldThenHold()
                cancelTwoFingerSwipeHold()
                val pointerId = event.getPointerId(0)
                val tp = activePointers[pointerId]
                if (tp != null) {
                    tp.lastX = event.getX(0)
                    tp.lastY = event.getY(0)
                }

                val dx = (tp?.lastX ?: 0f) - (tp?.startX ?: 0f)
                val dy = (tp?.lastY ?: 0f) - (tp?.startY ?: 0f)
                val pointerCount = maxPointerCount

                clearAllHighlights()

                if (isExploringUpperArea) {
                    // 上部エリア探索モードで指を離した場合は、最後に指が乗っていた項目にTalkBackフォーカスを残す
                    if (tp != null) {
                        updateUpperAreaExploration(tp.lastX, tp.lastY)
                    }
                    finishUpperAreaExploration()
                } else if (isHoldThenHoldExecuted) {
                    // 既に「1本指ホールド後に1本指ホールド（文字選択モードOn/Off）」を実行済みの場合は何もしない
                } else if (isLongPressExecuted || isSwipeHoldExecuted) {
                    // ロングタップまたはスワイプ後長押しを既に実行済みの場合は何もしない
                } else if (isHoldSwipeExecuted) {
                    // 既に ACTION_POINTER_UP でホールド＋スワイプを実行済み。
                    // ただし最後の指自体もスワイプしていて、かつ直前に離れた指が静止していた場合は追加判定
                    if (!isHoldTwoFingerSwipeExecuted && hadAnchorAtPointerUp && (abs(dx) > swipeThresholdPx || abs(dy) > swipeThresholdPx)) {
                        handleHoldAndSwipe(dx, dy)
                    }
                } else if (pointerCount in 2..3 && hadAnchorAtPointerUp &&
                    (abs(dx) > swipeThresholdPx || abs(dy) > swipeThresholdPx)
                ) {
                    // ホールド指がわずかに先に離れ、直後にスワイプ指が離れたケース
                    if (pointerCount == 3) {
                        handleHoldAndTwoFingerSwipe(dx, dy)
                    } else {
                        handleHoldAndSwipe(dx, dy)
                    }
                } else if (isGestureRecognized || abs(dx) > swipeThresholdPx || abs(dy) > swipeThresholdPx) {
                    // 通常のジェスチャー処理（2本指同時スワイプで最後の指の移動量が小さい場合は先に離れた指の移動量を使用）
                    val gestureDx = if (abs(dx) > swipeThresholdPx || abs(dy) > swipeThresholdPx) dx else lastNonAnchorSwipeDx
                    val gestureDy = if (abs(dx) > swipeThresholdPx || abs(dy) > swipeThresholdPx) dy else lastNonAnchorSwipeDy
                    handleGesture(gestureDx, gestureDy, pointerCount)
                } else {
                    // タップ処理
                    handleTap()
                }

                activePointers.clear()
                strokeKeySet.clear()
                isHoldSwipeExecuted = false
                isCurrentHoldSwipeHoldExecuted = false
                isHoldThenHoldExecuted = false
                isHoldTwoFingerSwipeExecuted = false
                isTwoFingerSwipeHoldExecuted = false
                isLongPressExecuted = false
                isSwipeHoldExecuted = false
                isExploringUpperArea = false
                hadAnchorAtPointerUp = false
                holdAnchorPointerId = MotionEvent.INVALID_POINTER_ID
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                cancelMultiFingerLongPress()
                cancelOneFingerSwipeHold()
                cancelHoldAndSwipeHold()
                cancelHoldThenHold()
                cancelTwoFingerSwipeHold()
                finishUpperAreaExploration()
                clearAllHighlights()
                activePointers.clear()
                strokeKeySet.clear()
                isHoldSwipeExecuted = false
                isCurrentHoldSwipeHoldExecuted = false
                isHoldThenHoldExecuted = false
                isHoldTwoFingerSwipeExecuted = false
                isTwoFingerSwipeHoldExecuted = false
                isLongPressExecuted = false
                isSwipeHoldExecuted = false
                isExploringUpperArea = false
                hadAnchorAtPointerUp = false
                holdAnchorPointerId = MotionEvent.INVALID_POINTER_ID
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    /**
     * 1本指ホールド + もう1本指スワイプ（カーソル移動）の判定と実行
     */
    private fun handleHoldAndSwipe(dx: Float, dy: Float) {
        if (abs(dx) > abs(dy)) {
            if (dx < -swipeThresholdPx) {
                // 左スワイプ: 左カーソル
                vibrate(20)
                listener?.onCursorLeft()
            } else if (dx > swipeThresholdPx) {
                // 右スワイプ: 右カーソル
                vibrate(20)
                listener?.onCursorRight()
            }
        } else {
            if (dy > swipeThresholdPx) {
                // 下スワイプ: 下カーソル
                vibrate(20)
                listener?.onCursorDown()
            } else if (dy < -swipeThresholdPx) {
                // 上スワイプ: 上カーソル
                vibrate(20)
                listener?.onCursorUp()
            }
        }
    }

    /**
     * 1本指ホールド + 2本指スワイプ（全選択・切り取り・コピー・貼り付け）の判定と実行
     */
    private fun handleHoldAndTwoFingerSwipe(dx: Float, dy: Float) {
        if (abs(dx) > abs(dy)) {
            if (dx < -swipeThresholdPx) {
                // 左スワイプ: 全選択
                vibrate(40)
                listener?.onSelectAll()
            } else if (dx > swipeThresholdPx) {
                // 右スワイプ: 貼り付け
                vibrate(40)
                listener?.onPaste()
            }
        } else {
            if (dy < -swipeThresholdPx) {
                // 上スワイプ: 切り取り
                vibrate(40)
                listener?.onCut()
            } else if (dy > swipeThresholdPx) {
                // 下スワイプ: コピー
                vibrate(40)
                listener?.onCopy()
            }
        }
    }

    /**
     * ジェスチャーの判定と実行
     */
    private fun handleGesture(dx: Float, dy: Float, pointerCount: Int) {
        if (abs(dx) > abs(dy)) {
            // 水平スワイプ
            if (dx < -swipeThresholdPx) {
                // 左スワイプ (←)
                when {
                    pointerCount >= 3 -> {
                        // 3本指以上: 読み上げ左ジェスチャー（現在行の詳細読み上げ）
                        vibrate(40)
                        listener?.onReadAloudLeft()
                    }
                    pointerCount == 2 -> {
                        // 2本指: キーボードを閉じる
                        vibrate(40)
                        inputProcessor.resetStroke()
                        updatePreview()
                        listener?.onCloseKeyboard()
                    }
                    else -> {
                        // 1本指: 削除
                        vibrate(30)
                        val wasReset = inputProcessor.resetStroke()
                        updatePreview()
                        if (!wasReset) {
                            listener?.onDelete()
                        }
                    }
                }
            } else if (dx > swipeThresholdPx) {
                // 右スワイプ (→)
                when (pointerCount) {
                    1 -> {
                        // 1本指: スペース / 変換
                        vibrate(25)
                        if (inputProcessor.resetStroke()) {
                            updatePreview()
                        }
                        listener?.onSpace()
                    }
                    2 -> {
                        // 2本指: エンター (確定 / 改行)
                        vibrate(40)
                        if (inputProcessor.resetStroke()) {
                            updatePreview()
                        }
                        listener?.onEnter()
                    }
                    else -> {
                        // 3本指以上: 読み上げ右ジェスチャー（カーソル位置から末尾まで読み上げ）
                        vibrate(40)
                        listener?.onReadAloudRight()
                    }
                }
            }
        } else {
            // 垂直スワイプ
            if (dy > swipeThresholdPx) {
                // 下スワイプ (↓)
                when {
                    pointerCount >= 4 -> {
                        // 4本指以上: 点字一覧を表示
                        vibrate(40)
                        inputProcessor.resetStroke()
                        updatePreview()
                        listener?.onShowBrailleTableList()
                    }
                    pointerCount == 3 -> {
                        // 3本指: 読み上げ下ジェスチャー（カーソル位置の読み上げ）
                        vibrate(40)
                        listener?.onReadAloudDown()
                    }
                    pointerCount == 2 -> {
                        // 2本指: 入力モード切替
                        vibrate(40)
                        val newMode = inputProcessor.switchMode()
                        if (newMode == BrailleInputMode.ENGLISH && englishCapsState == 1) {
                            englishCapsState = 0
                        }
                        updatePreview()
                        listener?.onSwitchMode(newMode)
                        val modeName = when (newMode) {
                            BrailleInputMode.JAPANESE -> {
                                if (isKatakanaMode) {
                                    val widthState = if (isHankakuKatakanaMode) "半角" else "全角"
                                    "日本語モード カタカナ $widthState"
                                } else {
                                    "日本語モード ひらがな"
                                }
                            }
                            BrailleInputMode.ENGLISH -> {
                                val widthState = if (isZenkakuEnglishMode) "全角" else "半角"
                                val capsState = if (englishCapsState == 2) " キャプスロック" else ""
                                "英語モード $widthState$capsState"
                            }
                            BrailleInputMode.NUMBER -> {
                                val widthState = if (isZenkakuNumberMode) "全角" else "半角"
                                "数字モード $widthState"
                            }
                        }
                        announceForAccessibility(modeName)
                    }
                    else -> {
                        // 1本指: 予測変換 / 変換候補を進める
                        vibrate(20)
                        if (inputProcessor.resetStroke(resetEnglishCaps = false)) {
                            updatePreview()
                        }
                        listener?.onNextCandidate()
                    }
                }
            } else if (dy < -swipeThresholdPx) {
                // 上スワイプ (↑)
                when {
                    pointerCount >= 4 -> {
                        // 4本指以上: ジェスチャー一覧を表示
                        vibrate(40)
                        inputProcessor.resetStroke()
                        updatePreview()
                        listener?.onShowGestureList()
                    }
                    pointerCount == 3 -> {
                        // 3本指: 読み上げ上ジェスチャー（全文読み上げ）
                        vibrate(40)
                        listener?.onReadAloudUp()
                    }
                    pointerCount == 2 -> {
                        // 2本指: 記号キーボード表示
                        vibrate(40)
                        listener?.onShowSymbolKeyboard()
                    }
                    else -> {
                        // 1本指: 変換候補を戻す / 英語モードはキャプス切替
                        vibrate(20)
                        if (inputProcessor.resetStroke(resetEnglishCaps = false)) {
                            updatePreview()
                        }
                        listener?.onPrevCandidate()
                    }
                }
            }
        }
    }

    /**
     * タップ入力（1ストローク）の処理
     */
    private fun handleTap() {
        val isHalfSpace = strokeKeySet.contains(4)
        val keyIndices = strokeKeySet.filter { it in 1..3 }.toSet()

        val result = inputProcessor.processStroke(isHalfSpace, keyIndices)
        updatePreview()

        when (result) {
            is BrailleInputResult.StrokeAdvance -> {
                vibrate(15)
            }
            is BrailleInputResult.Character -> {
                vibrate(35)
                val outputText = when (inputProcessor.inputMode) {
                    BrailleInputMode.JAPANESE -> {
                        if (isKatakanaMode) {
                            val zenkakuKatakana = result.text.map { c ->
                                if (c in '\u3041'..'\u3096') (c.code + 0x60).toChar() else c
                            }.joinToString("")
                            if (isHankakuKatakanaMode) {
                                toHankakuKatakanaString(zenkakuKatakana)
                            } else {
                                zenkakuKatakana
                            }
                        } else {
                            result.text
                        }
                    }
                    BrailleInputMode.ENGLISH -> {
                        if (isZenkakuEnglishMode) {
                            result.text.map { c ->
                                if (c in '!'..'~') (c.code + 0xFEE0).toChar() else c
                            }.joinToString("")
                        } else {
                            result.text
                        }
                    }
                    BrailleInputMode.NUMBER -> {
                        if (isZenkakuNumberMode) {
                            result.text.map { c ->
                                if (c in '!'..'~') (c.code + 0xFEE0).toChar() else c
                            }.joinToString("")
                        } else {
                            result.text
                        }
                    }
                }
                listener?.onInputText(outputText)
                announceForAccessibility(outputText)
            }
            is BrailleInputResult.Space -> {
                vibrate(25)
                listener?.onSpace()
                announceForAccessibility("スペース")
            }
            is BrailleInputResult.PrefixSet -> {
                vibrate(20)
                val prefixName = when (result.prefix) {
                    BraillePrefixState.DAKUTEN -> "濁点"
                    BraillePrefixState.HANDAKUTEN -> "半濁点"
                    BraillePrefixState.YOUON -> "拗音"
                    BraillePrefixState.YOU_DAKUTEN -> "拗濁音"
                    BraillePrefixState.YOU_HANDAKUTEN -> "拗半濁音"
                    BraillePrefixState.SPECIAL_YOUON -> "特殊音"
                    BraillePrefixState.SPECIAL_YOU_DAKUTEN -> "特殊濁音"
                    BraillePrefixState.YOU_SPECIAL_DAKUTEN -> "特殊拗濁音"
                    BraillePrefixState.NUMBER_MODE -> {
                        listener?.onSwitchMode(BrailleInputMode.NUMBER)
                        val widthState = if (isZenkakuNumberMode) "全角" else "半角"
                        "数字モード $widthState"
                    }
                    BraillePrefixState.FOREIGN_MODE -> {
                        if (englishCapsState == 1) englishCapsState = 0
                        listener?.onSwitchMode(BrailleInputMode.ENGLISH)
                        val widthState = if (isZenkakuEnglishMode) "全角" else "半角"
                        val capsState = if (englishCapsState == 2) " キャプスロック" else ""
                        "外国語モード $widthState$capsState"
                    }
                    BraillePrefixState.JAPANESE_MODE -> {
                        listener?.onSwitchMode(BrailleInputMode.JAPANESE)
                        if (isKatakanaMode) {
                            val widthState = if (isHankakuKatakanaMode) "半角" else "全角"
                            "日本語モード カタカナ $widthState"
                        } else {
                            "日本語モード ひらがな"
                        }
                    }
                    BraillePrefixState.ENGLISH_DOT5 -> "記号前置"
                    BraillePrefixState.ENGLISH_EQUALS -> "イコール前半"
                    BraillePrefixState.ENGLISH_LESS -> "小なり前半"
                    BraillePrefixState.ENGLISH_GREATER -> "大なり前半"
                    BraillePrefixState.ENGLISH_CAPS -> "キャプス"
                    BraillePrefixState.ENGLISH_CAPS_LOCK_ON -> "キャプスロック"
                    BraillePrefixState.ENGLISH_CAPS_LOCK_OFF -> "キャプスロック解除"
                    BraillePrefixState.NUMBER_DOT5 -> "数学記号前置"
                    BraillePrefixState.NUMBER_EQUALS -> "等号・矢印前置"
                    BraillePrefixState.NUMBER_DOT4 -> "不等号・図形前置"
                    BraillePrefixState.NUMBER_UNIT -> "単位・記号前置"
                    BraillePrefixState.NUMBER_GREEK -> "ギリシャ文字"
                    else -> ""
                }
                if (prefixName.isNotEmpty()) {
                    announceForAccessibility(prefixName)
                }
            }
            else -> {
                vibrate(10)
            }
        }
    }

    /**
     * プレビューバーの表示更新
     */
    fun updatePreview() {
        val state = inputProcessor.getPreviewState()

        // モードバッジ
        binding.brailleModeBadge.text = when (state.mode) {
            BrailleInputMode.JAPANESE -> {
                if (isKatakanaMode) {
                    if (isHankakuKatakanaMode) "カナ(半)" else "カナ(全)"
                } else {
                    "かな"
                }
            }
            BrailleInputMode.ENGLISH -> {
                val w = if (isZenkakuEnglishMode) "全" else "半"
                when (englishCapsState) {
                    1 -> "英語($w/Cap)"
                    2 -> "英語($w/CAP)"
                    else -> "英語($w)"
                }
            }
            BrailleInputMode.NUMBER -> if (isZenkakuNumberMode) "数字(全)" else "数字(半)"
        }

        // ステータスバッジ
        val baseStatusText = when {
            state.prefix != BraillePrefixState.NONE -> {
                when (state.prefix) {
                    BraillePrefixState.DAKUTEN -> "濁点"
                    BraillePrefixState.HANDAKUTEN -> "半濁点"
                    BraillePrefixState.YOUON -> "拗音"
                    BraillePrefixState.YOU_DAKUTEN -> "拗濁音"
                    BraillePrefixState.YOU_HANDAKUTEN -> "拗半濁音"
                    BraillePrefixState.SPECIAL_YOUON -> "特殊音"
                    BraillePrefixState.SPECIAL_YOU_DAKUTEN -> "特殊濁音"
                    BraillePrefixState.YOU_SPECIAL_DAKUTEN -> "特殊拗濁音"
                    BraillePrefixState.NUMBER_MODE -> "数符"
                    BraillePrefixState.FOREIGN_MODE -> "外字符"
                    BraillePrefixState.JAPANESE_MODE -> "日本語"
                    BraillePrefixState.ENGLISH_DOT5 -> "記号(⑤)"
                    BraillePrefixState.ENGLISH_EQUALS -> "=(前半)"
                    BraillePrefixState.ENGLISH_LESS -> "<(前半)"
                    BraillePrefixState.ENGLISH_GREATER -> ">(前半)"
                    BraillePrefixState.NUMBER_DOT5 -> "数学(⑤)"
                    BraillePrefixState.NUMBER_EQUALS -> "等号(②⑤)"
                    BraillePrefixState.NUMBER_DOT4 -> "図形(④)"
                    BraillePrefixState.NUMBER_UNIT -> "単位(⑤⑥)"
                    BraillePrefixState.NUMBER_GREEK -> "ギリシャ(④⑥)"
                    else -> ""
                }
            }
            state.step == BrailleStrokeStep.FIRST_STROKE -> "1打目 (左列)"
            state.step == BrailleStrokeStep.SECOND_STROKE -> "2打目 (右列)"
            else -> ""
        }
        val statusText = if (isSelectMode) {
            if (baseStatusText.isNotEmpty()) "文字選択 / $baseStatusText" else "文字選択"
        } else {
            baseStatusText
        }
        binding.brailleStatusBadge.text = statusText

        // 8点ドットの更新
        val dot1On = (state.leftDots and BrailleDot.DOT_1) != 0
        val dot2On = (state.leftDots and BrailleDot.DOT_2) != 0
        val dot3On = (state.leftDots and BrailleDot.DOT_3) != 0
        val dot7On = (state.leftDots and BrailleDot.DOT_7) != 0

        binding.dot1.setBackgroundResource(if (dot1On) R.drawable.braille_dot_on else R.drawable.braille_dot_off)
        binding.dot2.setBackgroundResource(if (dot2On) R.drawable.braille_dot_on else R.drawable.braille_dot_off)
        binding.dot3.setBackgroundResource(if (dot3On) R.drawable.braille_dot_on else R.drawable.braille_dot_off)
        binding.dot7.setBackgroundResource(if (dot7On) R.drawable.braille_dot_on else R.drawable.braille_dot_off)
        binding.dot4.setBackgroundResource(R.drawable.braille_dot_off)
        binding.dot5.setBackgroundResource(R.drawable.braille_dot_off)
        binding.dot6.setBackgroundResource(R.drawable.braille_dot_off)
        binding.dot8.setBackgroundResource(R.drawable.braille_dot_off)

        binding.braillePreviewBar.contentDescription = "点字入力 ${binding.brailleModeBadge.text} $statusText"
    }

    private fun toHankakuKatakanaString(text: String): String {
        val sb = StringBuilder()
        for (c in text) {
            val h = when (c) {
                'ア' -> "ｱ"; 'イ' -> "ｲ"; 'ウ' -> "ｳ"; 'エ' -> "ｴ"; 'オ' -> "ｵ"
                'カ' -> "ｶ"; 'キ' -> "ｷ"; 'ク' -> "ｸ"; 'ケ' -> "ｹ"; 'コ' -> "ｺ"
                'サ' -> "ｻ"; 'シ' -> "ｼ"; 'ス' -> "ｽ"; 'セ' -> "ｾ"; 'ソ' -> "ｿ"
                'タ' -> "ﾀ"; 'チ' -> "ﾁ"; 'ツ' -> "ﾂ"; 'テ' -> "ﾃ"; 'ト' -> "ﾄ"
                'ナ' -> "ﾅ"; 'ニ' -> "ﾆ"; 'ヌ' -> "ﾇ"; 'ネ' -> "ﾈ"; 'ノ' -> "ﾉ"
                'ハ' -> "ﾊ"; 'ヒ' -> "ﾋ"; 'フ' -> "ﾌ"; 'ヘ' -> "ﾍ"; 'ホ' -> "ﾎ"
                'マ' -> "ﾏ"; 'ミ' -> "ﾐ"; 'ム' -> "ﾑ"; 'メ' -> "ﾒ"; 'モ' -> "ﾓ"
                'ヤ' -> "ﾔ"; 'ユ' -> "ﾕ"; 'ヨ' -> "ﾖ"
                'ラ' -> "ﾗ"; 'リ' -> "ﾘ"; 'ル' -> "ﾙ"; 'レ' -> "ﾚ"; 'ロ' -> "ﾛ"
                'ワ' -> "ﾜ"; 'ヲ' -> "ｦ"; 'ン' -> "ﾝ"
                'ガ' -> "ｶﾞ"; 'ギ' -> "ｷﾞ"; 'グ' -> "ｸﾞ"; 'ゲ' -> "ｹﾞ"; 'ゴ' -> "ｺﾞ"
                'ザ' -> "ｻﾞ"; 'ジ' -> "ｼﾞ"; 'ズ' -> "ｽﾞ"; 'ゼ' -> "ｾﾞ"; 'ゾ' -> "ｿﾞ"
                'ダ' -> "ﾀﾞ"; 'ヂ' -> "ﾁﾞ"; 'ヅ' -> "ﾂﾞ"; 'デ' -> "ﾃﾞ"; 'ド' -> "ﾄﾞ"
                'バ' -> "ﾊﾞ"; 'ビ' -> "ﾋﾞ"; 'ブ' -> "ﾌﾞ"; 'ベ' -> "ﾍﾞ"; 'ボ' -> "ﾎﾞ"
                'パ' -> "ﾊﾟ"; 'ピ' -> "ﾋﾟ"; 'プ' -> "ﾌﾟ"; 'ペ' -> "ﾍﾟ"; 'ポ' -> "ﾎﾟ"
                'ヴ' -> "ｳﾞ"
                'ァ' -> "ｧ"; 'ィ' -> "ｨ"; 'ゥ' -> "ｩ"; 'ェ' -> "ｪ"; 'ォ' -> "ｫ"
                'ャ' -> "ｬ"; 'ュ' -> "ｭ"; 'ョ' -> "ｮ"; 'ッ' -> "ｯ"
                'ー' -> "ｰ"; '。' -> "｡"; '、' -> "､"; '「' -> "｢"; '」' -> "｣"; '・' -> "･"
                else -> c.toString()
            }
            sb.append(h)
        }
        return sb.toString()
    }

    private fun vibrate(durationMs: Long) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(durationMs)
            }
        } catch (_: Exception) {}
    }
}