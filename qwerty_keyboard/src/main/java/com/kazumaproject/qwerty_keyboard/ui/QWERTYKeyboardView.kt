package com.kazumaproject.qwerty_keyboard.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.os.SystemClock
import android.text.Spannable
import android.text.SpannableString
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.util.AttributeSet
import android.util.DisplayMetrics
import android.util.Log
import android.util.SparseArray
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import com.kazumaproject.core.SafeAccessibilityManager
import android.widget.ImageView
import android.widget.PopupWindow
import android.widget.TextView
import androidx.appcompat.widget.AppCompatButton
import androidx.appcompat.widget.AppCompatImageButton
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.util.isNotEmpty
import androidx.core.util.size
import androidx.core.view.isVisible
import androidx.core.widget.ImageViewCompat
import com.google.android.material.color.DynamicColors
import com.google.android.material.textview.MaterialTextView
import com.kazumaproject.core.data.qwerty.CapsLockState
import com.kazumaproject.core.data.qwerty.QWERTYKeys
import com.kazumaproject.core.data.qwerty.VariationInfo
import com.kazumaproject.core.domain.extensions.dpToPx
import com.kazumaproject.core.domain.extensions.setBorder
import com.kazumaproject.core.domain.extensions.setDrawableAlpha
import com.kazumaproject.core.domain.extensions.setDrawableSolidColor
import com.kazumaproject.core.domain.extensions.setMarginEnd
import com.kazumaproject.core.domain.extensions.setMarginStart
import com.kazumaproject.core.domain.extensions.toAccessibilityName
import com.kazumaproject.core.domain.extensions.toZenkaku
import com.kazumaproject.core.domain.listener.QWERTYKeyListener
import com.kazumaproject.core.domain.qwerty.QWERTYKey
import com.kazumaproject.core.domain.qwerty.QWERTYKeyInfo
import com.kazumaproject.core.domain.qwerty.QWERTYKeyMap
import com.kazumaproject.core.domain.state.QWERTYMode
import com.kazumaproject.qwerty_keyboard.R
import com.kazumaproject.qwerty_keyboard.databinding.QwertyLayoutBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

class QWERTYKeyboardView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : ConstraintLayout(context, attrs, defStyleAttr) {

    private lateinit var binding: QwertyLayoutBinding
    private val qwertyKeyMap = QWERTYKeyMap()
    private var capsLockState = CapsLockState()
    val isCapsLockOn: Boolean
        get() = capsLockState.capsLockOn

    private var themeMode: String = "default"
    private var isNightMode: Boolean = false
    private var isDynamicColorEnabled: Boolean = true
    private var customBgColor: Int = 0
    private var customKeyColor: Int = 0
    private var customSpecialKeyColor: Int = 0
    private var customKeyTextColor: Int = 0
    private var customSpecialKeyTextColor: Int = 0
    private var liquidGlassEnable: Boolean = false
    private var customBorderEnable: Boolean = false
    private var customBorderColor: Int = 0
    private var liquidGlassKeyAlphaEnable: Int = 0
    private var borderWidth: Int = 0

    private var keyVerticalMarginDp: Float = 0f
    private var keyHorizontalGapDp: Float = 0f
    private var keyIndentLargeDp: Float = 23f
    private var keyIndentSmallDp: Float = 9f
    private var keySideMarginDp: Float = 4f
    private var keyTextSizeSp: Float = 20f

    private var isNumberKeysShow = false
    private var isSymbolKeymapShow = false
    private var showPopupView = true
    private var enableFlickUpDetection = true
    private var enableFlickDownDetection = true
    private var enableDeleteLeftFlick = true
    private var isCursorMode = false

    // Drag tracking variables for QWERTYKeyCursorRight
    private var isDraggingRightCursor = false
    private var rightCursorDragStartX = 0f
    private var rightCursorDragEndX = 0f
    private var rightCursorDragStartY = 0f
    private var rightCursorDragEndY = 0f
    private var rightCursorDragTopY = 0f
    private var isLineStartAnnounced = false
    private var isLineEndAnnounced = false
    private var isLineUpAnnounced = false
    private var isLineDownAnnounced = false
    private var touchSlideInEntryTime = 0L
    private var touchSlideInEntryX = 0f
    private var touchSlideInEntryY = 0f

    // Drag tracking variables for QWERTYKeyCursorLeft
    private var isDraggingLeftCursor = false
    private var leftCursorDragStartX = 0f
    private var leftCursorDragEndX = 0f
    private var leftCursorDragStartY = 0f
    private var leftCursorDragEndY = 0f
    private var leftCursorDragTopY = 0f
    private var isLeftLineStartAnnounced = false
    private var isLeftLineEndAnnounced = false
    private var isLeftLineUpAnnounced = false
    private var isLeftLineDownAnnounced = false
    private var leftTouchSlideInEntryTime = 0L
    private var leftTouchSlideInEntryX = 0f
    private var leftTouchSlideInEntryY = 0f

    // Drag tracking variables for QWERTYKeyDelete
    private var isDraggingDeleteKey = false
    private var deleteKeyDragStartX = 0f
    private var deleteKeyDragEndX = 0f
    private var deleteKeyDragStartY = 0f
    private var deleteKeyDragEndY = 0f
    private var deleteKeyDragTopY = 0f
    private var isDeleteLeftAnnounced = false
    private var isDeleteRightAnnounced = false
    private var deleteTouchSlideInEntryTime = 0L
    private var deleteTouchSlideInEntryX = 0f
    private var deleteTouchSlideInEntryY = 0f

    // Drag tracking variables for QWERTYKeySpace
    private var isDraggingSpaceKey = false
    private var spaceKeyDragStartX = 0f
    private var spaceKeyDragEndX = 0f
    private var spaceKeyDragStartY = 0f
    private var spaceKeyDragEndY = 0f
    private var isSpaceDownAnnounced = false
    private var isSpaceUpAnnounced = false
    private var isSpaceRightAnnounced = false
    private var spaceTouchSlideInEntryTime = 0L
    private var spaceTouchSlideInEntryX = 0f
    private var spaceTouchSlideInEntryY = 0f

    // Drag tracking variables for QWERTYKeyReadAloud
    private var isDraggingReadAloudKey = false
    private var readAloudKeyDragStartX = 0f
    private var readAloudKeyDragEndX = 0f
    private var readAloudKeyDragStartY = 0f
    private var readAloudKeyDragEndY = 0f
    private var readAloudKeyDragTopY = 0f
    private var isReadAloudLeftAnnounced = false
    private var isReadAloudUpAnnounced = false
    private var isReadAloudRightAnnounced = false
    private var isReadAloudDownAnnounced = false
    private var readAloudTouchSlideInEntryTime = 0L
    private var readAloudTouchSlideInEntryX = 0f
    private var readAloudTouchSlideInEntryY = 0f

    private var pressedKeyInitialX = 0f
    private var pressedKeyInitialY = 0f

    private val _romajiModeState = MutableStateFlow(true)
    private val romajiModeState = _romajiModeState.asStateFlow()

    private var isRomajiKeyboard = false

    private val _qwertyMode = MutableStateFlow<QWERTYMode>(QWERTYMode.Default)
    val qwertyMode: StateFlow<QWERTYMode> = _qwertyMode.asStateFlow()

    private var qwertyKeyListener: QWERTYKeyListener? = null
    private var onDeleteLeftFlickListener: (() -> Unit)? = null
    private var onShowGestureListListener: (() -> Unit)? = null
    var isGestureEnabled: Boolean = false
    private val fourFingerStartPositions = mutableMapOf<Int, Pair<Float, Float>>()
    private var isFourFingerGestureActive: Boolean = false
    private var isFourFingerGestureTriggered: Boolean = false
    private val fourFingerSwipeThresholdPx: Float = 40f * context.resources.displayMetrics.density

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private var lastClickedKey: QWERTYKey? = null
    private var lastClickedTime: Long = 0L

    private var isVelocityFilterEnabled: Boolean = true
    private var velocityTracker: VelocityTracker? = null

    fun setFlickVelocityFilter(enabled: Boolean) {
        isVelocityFilterEnabled = enabled
    }

    var onKeySelected: (() -> Unit)? = null
    var onKeyInput: (() -> Unit)? = null
    private var lastAccessibilitySelectedKey: QWERTYKey? = null
    private var lastAccessibilitySelectedTime: Long = 0L

    var isAyameMode: Boolean = false
        set(value) {
            field = value
            lastClickedKey = null
            lastClickedTime = 0L
            lastAccessibilitySelectedKey = null
            lastAccessibilitySelectedTime = 0L
            setupAccessibilityDelegates(this)
        }

    interface OnPassthroughHoldSwipeListener {
        fun onCursorLeft()
        fun onCursorRight()
        fun onCursorUp()
        fun onCursorDown()
        fun onCursorStartOfLine()
        fun onCursorEndOfLine()
        fun onCursorStartOfText()
        fun onCursorEndOfText()
        fun onToggleSelectMode()
        fun onStartVoiceInput()
        fun onSelectAll()
        fun onCut()
        fun onCopy()
        fun onPaste()
        fun onShowGestureList()
    }

    private data class PassthroughSecondaryPointer(
        val pointerId: Int,
        val startX: Float,
        val startY: Float,
        var lastX: Float,
        var lastY: Float
    )

    var onPassthroughRegionChanged: ((Rect?) -> Unit)? = null
    var isPassthroughServiceConnected: (() -> Boolean)? = null
    var onUpperAreaExploreMove: ((screenX: Float, screenY: Float) -> Unit)? = null
    var onUpperAreaExploreFinish: (() -> Unit)? = null
    var onPassthroughHoldSwipeListener: OnPassthroughHoldSwipeListener? = null

    private var passthroughActivePointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var passthroughPrimaryDownTime: Long = 0L
    private var passthroughPrimaryStartX: Float = 0f
    private var passthroughPrimaryStartY: Float = 0f
    private val passthroughSecondaryPointers = mutableMapOf<Int, PassthroughSecondaryPointer>()
    private var maxSecondaryCountInBatch: Int = 0
    private var anchorRefX: Float = 0f
    private var anchorRefY: Float = 0f
    private var hadAnchorBeforeSecondaryUp: Boolean = false
    private var savedAnchorViewForSecondary: View? = null
    private var pendingHoldSwipeHoldDir: Int = 0 // 0=なし, 1=左(行頭), 2=右(行末), 3=上(文頭), 4=下(文末)
    private var holdSwipeHoldAnchorX: Float = 0f
    private var holdSwipeHoldAnchorY: Float = 0f
    private var isCurrentHoldSwipeHoldExecuted: Boolean = false
    private var isHoldThenHoldExecuted: Boolean = false
    private var isTwoFingerLongPressExecuted: Boolean = false
    private var isHoldTwoFingerSwipeExecuted: Boolean = false
    private var isFourFingerSwipeExecuted: Boolean = false
    private var isExploringUpperArea: Boolean = false
    private var hasSplitTapInputOccurred: Boolean = false
    private var isPassthroughDispatch: Boolean = false
    private var passthroughOverrideScreenX: Float = 0f
    private var passthroughOverrideScreenY: Float = 0f
    private var passthroughDownTime: Long = 0L
    private var normalFirstPointerDownTime: Long = 0L
    private var isNormalTwoFingerLongPressScheduled: Boolean = false
    private var isNormalTwoFingerLongPressTriggered: Boolean = false

    private val holdSwipeThresholdPx: Float = 40f * context.resources.displayMetrics.density
    private val holdSwipeHoldMoveSlopPx: Float = 12f * context.resources.displayMetrics.density
    private val holdSwipeHoldTimeoutMs: Long = 400L
    private val simultaneousTwoFingerThresholdMs: Long = 150L
    private val twoFingerLongPressTimeoutMs: Long = 450L

    private var announceTextRunnable: Runnable? = null

    private val twoFingerLongPressRunnable = Runnable {
        if (passthroughActivePointerId != MotionEvent.INVALID_POINTER_ID &&
            passthroughSecondaryPointers.size == 1 &&
            !hadAnchorBeforeSecondaryUp &&
            !isExploringUpperArea &&
            !isCurrentHoldSwipeHoldExecuted &&
            !isHoldThenHoldExecuted &&
            !isTwoFingerLongPressExecuted &&
            !isHoldTwoFingerSwipeExecuted &&
            !isFourFingerSwipeExecuted
        ) {
            val sec = passthroughSecondaryPointers.values.first()
            val dx = sec.lastX - sec.startX
            val dy = sec.lastY - sec.startY
            if (abs(dx) <= holdSwipeThresholdPx && abs(dy) <= holdSwipeThresholdPx) {
                isTwoFingerLongPressExecuted = true
                hasSplitTapInputOccurred = true
                resetDragVariables()
                announceTextRunnable?.let { removeCallbacks(it) }
                onPassthroughHoldSwipeListener?.onStartVoiceInput()
            }
        }
    }

    private val normalTwoFingerLongPressRunnable = Runnable {
        if (isNormalTwoFingerLongPressScheduled &&
            !isNormalTwoFingerLongPressTriggered &&
            !isFourFingerGestureActive
        ) {
            isNormalTwoFingerLongPressScheduled = false
            isNormalTwoFingerLongPressTriggered = true
            val now = android.os.SystemClock.uptimeMillis()
            val cancelEvent = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0f, 0f, 0)
            super.dispatchTouchEvent(cancelEvent)
            cancelEvent.recycle()
            resetDragVariables()
            onPassthroughHoldSwipeListener?.onStartVoiceInput()
        }
    }

    private val holdThenHoldRunnable = Runnable {
        if (passthroughActivePointerId != MotionEvent.INVALID_POINTER_ID &&
            passthroughSecondaryPointers.size == 1 &&
            !hadAnchorBeforeSecondaryUp &&
            !isExploringUpperArea &&
            !isCurrentHoldSwipeHoldExecuted &&
            !isHoldThenHoldExecuted &&
            !isTwoFingerLongPressExecuted &&
            !isHoldTwoFingerSwipeExecuted
        ) {
            val sec = passthroughSecondaryPointers.values.first()
            val dx = sec.lastX - sec.startX
            val dy = sec.lastY - sec.startY
            if (abs(dx) <= holdSwipeThresholdPx && abs(dy) <= holdSwipeThresholdPx) {
                isHoldThenHoldExecuted = true
                hasSplitTapInputOccurred = true
                resetDragVariables()
                announceTextRunnable?.let { removeCallbacks(it) }
                onPassthroughHoldSwipeListener?.onToggleSelectMode()
            }
        }
    }

    private val holdAndSwipeHoldRunnable = Runnable {
        if (passthroughActivePointerId != MotionEvent.INVALID_POINTER_ID &&
            passthroughSecondaryPointers.size == 1 &&
            !hadAnchorBeforeSecondaryUp &&
            !isExploringUpperArea &&
            !isCurrentHoldSwipeHoldExecuted &&
            !isHoldThenHoldExecuted &&
            !isTwoFingerLongPressExecuted &&
            !isHoldTwoFingerSwipeExecuted
        ) {
            val sec = passthroughSecondaryPointers.values.first()
            val dx = sec.lastX - sec.startX
            val dy = sec.lastY - sec.startY
            if (abs(dx) > holdSwipeThresholdPx || abs(dy) > holdSwipeThresholdPx) {
                isCurrentHoldSwipeHoldExecuted = true
                hasSplitTapInputOccurred = true
                pendingHoldSwipeHoldDir = 0
                resetDragVariables()
                announceTextRunnable?.let { removeCallbacks(it) }
                if (abs(dx) > abs(dy)) {
                    if (dx < -holdSwipeThresholdPx) {
                        onPassthroughHoldSwipeListener?.onCursorStartOfLine()
                    } else if (dx > holdSwipeThresholdPx) {
                        onPassthroughHoldSwipeListener?.onCursorEndOfLine()
                    }
                } else {
                    if (dy < -holdSwipeThresholdPx) {
                        onPassthroughHoldSwipeListener?.onCursorStartOfText()
                    } else if (dy > holdSwipeThresholdPx) {
                        onPassthroughHoldSwipeListener?.onCursorEndOfText()
                    }
                }
            }
        }
    }

    private fun cancelTwoFingerLongPress() {
        removeCallbacks(twoFingerLongPressRunnable)
    }

    private fun cancelNormalTwoFingerLongPress() {
        isNormalTwoFingerLongPressScheduled = false
        removeCallbacks(normalTwoFingerLongPressRunnable)
    }

    private fun cancelHoldThenHold() {
        removeCallbacks(holdThenHoldRunnable)
    }

    private fun cancelHoldAndSwipeHold() {
        pendingHoldSwipeHoldDir = 0
        removeCallbacks(holdAndSwipeHoldRunnable)
    }

    private fun performHoldSwipeCursor(dx: Float, dy: Float) {
        hasSplitTapInputOccurred = true
        resetDragVariables()
        announceTextRunnable?.let { removeCallbacks(it) }
        if (abs(dx) > abs(dy)) {
            if (dx < -holdSwipeThresholdPx) {
                onPassthroughHoldSwipeListener?.onCursorLeft()
            } else if (dx > holdSwipeThresholdPx) {
                onPassthroughHoldSwipeListener?.onCursorRight()
            }
        } else {
            if (dy > holdSwipeThresholdPx) {
                onPassthroughHoldSwipeListener?.onCursorDown()
            } else if (dy < -holdSwipeThresholdPx) {
                onPassthroughHoldSwipeListener?.onCursorUp()
            }
        }
    }

    private fun performHoldTwoFingerSwipe(dx: Float, dy: Float) {
        hasSplitTapInputOccurred = true
        resetDragVariables()
        announceTextRunnable?.let { removeCallbacks(it) }
        if (abs(dx) > abs(dy)) {
            if (dx < -holdSwipeThresholdPx) {
                onPassthroughHoldSwipeListener?.onSelectAll()
            } else if (dx > holdSwipeThresholdPx) {
                onPassthroughHoldSwipeListener?.onPaste()
            }
        } else {
            if (dy < -holdSwipeThresholdPx) {
                onPassthroughHoldSwipeListener?.onCut()
            } else if (dy > holdSwipeThresholdPx) {
                onPassthroughHoldSwipeListener?.onCopy()
            }
        }
    }

    private fun performSplitTapInput() {
        if (isExploringUpperArea) return
        val targetView = currentTargetView ?: return
        val targetKey = qwertyButtonMap[targetView] ?: return
        announceTextRunnable?.let { removeCallbacks(it) }
        hasSplitTapInputOccurred = true
        resetDragVariables()
        performKeyInput(targetView, targetKey)
    }

    var isPassthroughMode: Boolean = false
        set(value) {
            val changed = field != value
            field = value
            if (changed) {
                resetPassthroughExploreState()
                updateSystemGestureExclusion()
                setupAccessibilityDelegates(this)
                if (value) {
                    post { syncPassthroughRegion() }
                } else {
                    onPassthroughRegionChanged?.invoke(null)
                }
            } else if (value) {
                post { syncPassthroughRegion() }
            }
        }

    fun isPassthroughActive(): Boolean {
        return isPassthroughMode &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            (isPassthroughServiceConnected?.invoke() == true)
    }

    fun onPassthroughServiceStateChanged() {
        if (!isPassthroughMode) return
        setupAccessibilityDelegates(this)
        syncPassthroughRegion()
    }

    fun syncPassthroughRegion() {
        if (!isPassthroughMode) return
        if (!isShown || visibility != View.VISIBLE || windowVisibility != View.VISIBLE || width <= 0 || height <= 0) {
            onPassthroughRegionChanged?.invoke(null)
            return
        }
        val loc = IntArray(2)
        getLocationOnScreen(loc)
        onPassthroughRegionChanged?.invoke(
            Rect(loc[0], loc[1], loc[0] + width, loc[1] + height)
        )
    }

    private fun updateSystemGestureExclusion() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            systemGestureExclusionRects = if (isPassthroughMode && width > 0 && height > 0) {
                listOf(Rect(0, 0, width, height))
            } else {
                emptyList()
            }
        }
    }

    private fun resetPassthroughExploreState() {
        cancelHoldAndSwipeHold()
        cancelHoldThenHold()
        cancelTwoFingerLongPress()
        cancelNormalTwoFingerLongPress()
        announceTextRunnable?.let { removeCallbacks(it) }
        if (isExploringUpperArea) {
            onUpperAreaExploreFinish?.invoke()
            isExploringUpperArea = false
        }
        passthroughActivePointerId = MotionEvent.INVALID_POINTER_ID
        passthroughPrimaryDownTime = 0L
        passthroughPrimaryStartX = 0f
        passthroughPrimaryStartY = 0f
        passthroughSecondaryPointers.clear()
        maxSecondaryCountInBatch = 0
        hadAnchorBeforeSecondaryUp = false
        savedAnchorViewForSecondary = null
        isCurrentHoldSwipeHoldExecuted = false
        isHoldThenHoldExecuted = false
        isTwoFingerLongPressExecuted = false
        isHoldTwoFingerSwipeExecuted = false
        isFourFingerSwipeExecuted = false
        hasSplitTapInputOccurred = false
        isPassthroughDispatch = false
        velocityTracker?.recycle()
        velocityTracker = null
        resetDragVariables()
        currentTargetView = null
    }

    private fun isAnySpecialKeyDragging(): Boolean {
        return isDraggingRightCursor || isDraggingLeftCursor || isDraggingDeleteKey ||
            isDraggingSpaceKey || isDraggingReadAloudKey
    }

    var isInputComposing: Boolean = false
        set(value) {
            val changed = field != value
            field = value
            if (changed && isAyameMode) {
                setupAccessibilityDelegates(this)
            }
        }

    private val accessibilityManager = SafeAccessibilityManager(
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    )

    private var isCalledFromHoverEvent = false
    private var currentTargetView: View? = null
    private var pendingInputJob: Job? = null

    private var cachedKeyRects: List<Pair<Rect, View>>? = null
    private var lastWidth: Int = 0
    private var lastHeight: Int = 0

    private val qwertyButtonMap: Map<View, QWERTYKey> by lazy {
        mutableMapOf<View, QWERTYKey>().apply {
            put(binding.key1, QWERTYKey.QWERTYKeySwitchMode)
            put(binding.key2, QWERTYKey.QWERTYKey2)
            put(binding.key3, QWERTYKey.QWERTYKey3)
            put(binding.key4, QWERTYKey.QWERTYKey4)
            put(binding.key5, QWERTYKey.QWERTYKey5)
            put(binding.key6, QWERTYKey.QWERTYKey6)
            put(binding.key7, QWERTYKey.QWERTYKey7)
            put(binding.key8, QWERTYKey.QWERTYKey8)
            put(binding.key9, QWERTYKey.QWERTYKey9)
            put(binding.key0, QWERTYKey.QWERTYKeyReturn)
            put(binding.keyQ, QWERTYKey.QWERTYKeyQ)
            put(binding.keyW, QWERTYKey.QWERTYKeyW)
            put(binding.keyE, QWERTYKey.QWERTYKeyE)
            put(binding.keyR, QWERTYKey.QWERTYKeyR)
            put(binding.keyT, QWERTYKey.QWERTYKeyT)
            put(binding.keyY, QWERTYKey.QWERTYKeyY)
            put(binding.keyU, QWERTYKey.QWERTYKeyU)
            put(binding.keyI, QWERTYKey.QWERTYKeyI)
            put(binding.keyO, QWERTYKey.QWERTYKeyO)
            put(binding.keyP, QWERTYKey.QWERTYKeyP)
            put(binding.keyA, QWERTYKey.QWERTYKeyA)
            put(binding.keyS, QWERTYKey.QWERTYKeyS)
            put(binding.keyD, QWERTYKey.QWERTYKeyD)
            put(binding.keyF, QWERTYKey.QWERTYKeyF)
            put(binding.keyG, QWERTYKey.QWERTYKeyG)
            put(binding.keyH, QWERTYKey.QWERTYKeyH)
            put(binding.keyJ, QWERTYKey.QWERTYKeyJ)
            put(binding.keyK, QWERTYKey.QWERTYKeyK)
            put(binding.keyL, QWERTYKey.QWERTYKeyL)
            put(binding.keyZ, QWERTYKey.QWERTYKeyZ)
            put(binding.keyX, QWERTYKey.QWERTYKeyX)
            put(binding.keyC, QWERTYKey.QWERTYKeyC)
            put(binding.keyV, QWERTYKey.QWERTYKeyV)
            put(binding.keyB, QWERTYKey.QWERTYKeyB)
            put(binding.keyN, QWERTYKey.QWERTYKeyN)
            put(binding.keyM, QWERTYKey.QWERTYKeyM)
            put(binding.keyApostropheDash, QWERTYKey.QWERTYKeyApostropheDash)
            put(binding.keyAtMark, QWERTYKey.QWERTYKeyAtMark)
            put(binding.keyDelete, QWERTYKey.QWERTYKeyDelete)
            put(binding.keyShift, QWERTYKey.QWERTYKeyShift)
            put(binding.keySpace, QWERTYKey.QWERTYKeySpace)
            put(binding.keyTouten, QWERTYKey.QWERTYKeyTouten)
            put(binding.keyKuten, QWERTYKey.QWERTYKeyKuten)
            binding.cursorLeft?.let { put(it, QWERTYKey.QWERTYKeyCursorLeft) }
            binding.cursorRight?.let { put(it, QWERTYKey.QWERTYKeyCursorRight) }
            binding.switchRomajiEnglish?.let { put(it, QWERTYKey.QWERTYKeySwitchRomajiEnglish) }
            binding.switchNumberLayout?.let { put(it, QWERTYKey.QWERTYKeySwitchNumberKey) }
            binding.keyReadAloud?.let { put(it, QWERTYKey.QWERTYKeyReadAloud) }
            binding.keyEmoji?.let { put(it, QWERTYKey.QWERTYKeyEmoji) }
        }
    }

    init {
        val inflater = LayoutInflater.from(context)
        binding = QwertyLayoutBinding.inflate(inflater, this)
        setPadding(0, 0, 0, 0)
        val currentNightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        this.isNightMode = (currentNightMode == Configuration.UI_MODE_NIGHT_YES)
        scope.launch {
            qwertyMode.collectLatest { state ->
                applyLayoutForMode(state)
                applyContentForMode(state)
                updateShiftKeyAppearance()
            }
        }

        // 全てのボタン部品を検索してアクセシビリティ設定を強制適用（漏れを防止）
        setupAccessibilityDelegates(this)

        updateShiftKeyAppearance()
        setEmojiKeyMode(false)
    }

    private fun setupAccessibilityDelegates(view: View) {
        val passthroughActive = isPassthroughActive()
        if (view === this) {
            if (passthroughActive) {
                this.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                this.isFocusable = false
                this.isClickable = false
            } else {
                this.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
            }
        }
        if (view is android.widget.Button || view is android.widget.ImageButton || view is QWERTYButton) {
            if (passthroughActive) {
                view.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                view.isClickable = false
                view.isFocusable = false
                view.setOnClickListener(null)
                androidx.core.view.ViewCompat.setAccessibilityDelegate(view, null)
                return
            }
            view.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            val key = qwertyButtonMap[view]
            if (key != null) {
                view.isClickable = true
                view.isFocusable = true
                view.setOnClickListener {
                    if (isAyameMode) {
                        if (accessibilityManager.isTouchExplorationEnabled) {
                            performKeyInput(view, key)
                        } else {
                            val currentTime = SystemClock.uptimeMillis()
                            if (key == lastClickedKey && currentTime - lastClickedTime < 500) {
                                performKeyInput(view, key)
                                lastClickedKey = null
                                lastClickedTime = 0L
                            } else {
                                lastClickedKey = key
                                lastClickedTime = currentTime
                                onKeySelected?.invoke()
                            }
                        }
                    } else if (accessibilityManager.isTouchExplorationEnabled) {
                        performKeyInput(view, key)
                    }
                }
            }

            androidx.core.view.ViewCompat.setAccessibilityDelegate(view, object : androidx.core.view.AccessibilityDelegateCompat() {
                override fun sendAccessibilityEvent(host: View, eventType: Int) {
                    super.sendAccessibilityEvent(host, eventType)
                    if (isAyameMode && key != null && (eventType == AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED || eventType == AccessibilityEvent.TYPE_VIEW_HOVER_ENTER)) {
                        val now = SystemClock.uptimeMillis()
                        if (key != lastAccessibilitySelectedKey || now - lastAccessibilitySelectedTime > 150) {
                            lastAccessibilitySelectedKey = key
                            lastAccessibilitySelectedTime = now
                            onKeySelected?.invoke()
                        }
                    }
                }

                override fun onInitializeAccessibilityNodeInfo(host: View, info: androidx.core.view.accessibility.AccessibilityNodeInfoCompat) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    
                    val description = host.contentDescription ?: (host as? TextView)?.text
                    if (!description.isNullOrEmpty()) {
                        info.text = description
                        info.contentDescription = description
                    }

                    if (isAyameMode) {
                        info.className = "android.widget.Button"
                        info.isClickable = true
                        info.isLongClickable = true

                        if (key != null) {
                            when (key) {
                                QWERTYKey.QWERTYKeyCursorRight, QWERTYKey.QWERTYKeyCursorLeft -> {
                                    info.addAction(androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(com.kazumaproject.core.R.id.action_flick_left, "行頭移動 (左フリック)"))
                                    info.addAction(androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(com.kazumaproject.core.R.id.action_flick_right, "行末移動 (右フリック)"))
                                    info.addAction(androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(com.kazumaproject.core.R.id.action_flick_top, "上カーソル (上フリック)"))
                                    info.addAction(androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(com.kazumaproject.core.R.id.action_flick_bottom, "下カーソル (下フリック)"))
                                }
                                QWERTYKey.QWERTYKeyDelete -> {
                                    val leftLabel = if (isInputComposing) "一括削除 (左フリック)" else "行頭まで削除 (左フリック)"
                                    info.addAction(androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(com.kazumaproject.core.R.id.action_flick_left, leftLabel))
                                    info.addAction(androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(com.kazumaproject.core.R.id.action_flick_right, "行末まで削除 (右フリック)"))
                                }
                                QWERTYKey.QWERTYKeySpace -> {
                                    if (isInputComposing) {
                                        info.addAction(androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(com.kazumaproject.core.R.id.action_flick_bottom, "予測変換 (下フリック)"))
                                        val label = if (romajiModeState.value) "全角カタカナ変換 (上フリック)" else "全角英語変換 (上フリック)"
                                        info.addAction(androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(com.kazumaproject.core.R.id.action_flick_top, label))
                                        if (romajiModeState.value) {
                                            info.addAction(androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(com.kazumaproject.core.R.id.action_flick_right, "半角カタカナ変換 (右フリック)"))
                                        }
                                    }
                                }
                                QWERTYKey.QWERTYKeyReadAloud -> {
                                    info.addAction(androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(com.kazumaproject.core.R.id.action_flick_left, "詳細読み上げ (左フリック)"))
                                    info.addAction(androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(com.kazumaproject.core.R.id.action_flick_top, "文頭から読み上げ (上フリック)"))
                                    info.addAction(androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(com.kazumaproject.core.R.id.action_flick_right, "文末まで読み上げ (右フリック)"))
                                    info.addAction(androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(com.kazumaproject.core.R.id.action_flick_bottom, "カーソル位置読み上げ (下フリック)"))
                                }
                                QWERTYKey.QWERTYKeySwitchDefaultLayout -> {
                                    info.addAction(
                                        androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                                            androidx.core.view.accessibility.AccessibilityNodeInfoCompat.ACTION_LONG_CLICK,
                                            "キーボード一覧を表示"
                                        )
                                    )
                                }
                                else -> {
                                    val romajiMode = romajiModeState.value
                                    val qMode = qwertyMode.value
                                    val qKeyInfo = when (qMode) {
                                        is QWERTYMode.Default -> if (romajiMode) qwertyKeyMap.getKeyInfoDefaultJP(key) else qwertyKeyMap.getKeyInfoDefault(key)
                                        is QWERTYMode.Number -> if (romajiMode) qwertyKeyMap.getKeyInfoNumberJP(key) else qwertyKeyMap.getKeyInfoNumber(key)
                                        is QWERTYMode.Symbol -> if (romajiMode) qwertyKeyMap.getKeyInfoSymbolJP(key) else qwertyKeyMap.getKeyInfoSymbol(key)
                                    }

                                    if (qKeyInfo is QWERTYKeyInfo.QWERTYVariation) {
                                        val isUpper = (host as? TextView)?.text?.toString()?.firstOrNull()?.isUpperCase() == true
                                        val variationsList = (if (isUpper) qKeyInfo.capVariations ?: qKeyInfo.variations else qKeyInfo.variations) ?: emptyList()
                                        
                                        val variationActionIds = listOf(
                                            com.kazumaproject.core.R.id.action_qwerty_variation_0,
                                            com.kazumaproject.core.R.id.action_qwerty_variation_1,
                                            com.kazumaproject.core.R.id.action_qwerty_variation_2,
                                            com.kazumaproject.core.R.id.action_qwerty_variation_3,
                                            com.kazumaproject.core.R.id.action_qwerty_variation_4,
                                            com.kazumaproject.core.R.id.action_qwerty_variation_5,
                                            com.kazumaproject.core.R.id.action_qwerty_variation_6,
                                            com.kazumaproject.core.R.id.action_qwerty_variation_7,
                                            com.kazumaproject.core.R.id.action_qwerty_variation_8,
                                            com.kazumaproject.core.R.id.action_qwerty_variation_9,
                                            com.kazumaproject.core.R.id.action_qwerty_variation_10,
                                            com.kazumaproject.core.R.id.action_qwerty_variation_11,
                                            com.kazumaproject.core.R.id.action_qwerty_variation_12,
                                            com.kazumaproject.core.R.id.action_qwerty_variation_13,
                                            com.kazumaproject.core.R.id.action_qwerty_variation_14,
                                            com.kazumaproject.core.R.id.action_qwerty_variation_15
                                        )

                                        variationsList.forEachIndexed { idx, vChar ->
                                            if (idx < variationActionIds.size) {
                                                info.addAction(
                                                    androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                                                        variationActionIds[idx],
                                                        "$vChar (選択)"
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        if (key == QWERTYKey.QWERTYKeyEmoji) {
                            info.className = "android.widget.Button"
                            info.isClickable = true
                            info.isLongClickable = true
                        } else if (key == QWERTYKey.QWERTYKeySwitchDefaultLayout) {
                            info.className = "android.widget.Button"
                            info.isClickable = true
                            info.isLongClickable = true
                            info.addAction(
                                androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                                    androidx.core.view.accessibility.AccessibilityNodeInfoCompat.ACTION_LONG_CLICK,
                                    "キーボード一覧を表示"
                                )
                            )
                        } else {
                            info.className = ""
                            info.setRoleDescription("\u200B")
                            info.isClickable = false
                            info.removeAction(androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK)
                            info.removeAction(androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_LONG_CLICK)
                        }
                    }
                }

                override fun performAccessibilityAction(
                    host: View,
                    action: Int,
                    args: android.os.Bundle?
                ): Boolean {
                    if (key == QWERTYKey.QWERTYKeySwitchDefaultLayout &&
                        action == androidx.core.view.accessibility.AccessibilityNodeInfoCompat.ACTION_LONG_CLICK
                    ) {
                        qwertyKeyListener?.onLongPressQWERTYKey(key)
                        return true
                    }
                    if (isAyameMode && key != null) {
                        val variationActionIds = listOf(
                            com.kazumaproject.core.R.id.action_qwerty_variation_0,
                            com.kazumaproject.core.R.id.action_qwerty_variation_1,
                            com.kazumaproject.core.R.id.action_qwerty_variation_2,
                            com.kazumaproject.core.R.id.action_qwerty_variation_3,
                            com.kazumaproject.core.R.id.action_qwerty_variation_4,
                            com.kazumaproject.core.R.id.action_qwerty_variation_5,
                            com.kazumaproject.core.R.id.action_qwerty_variation_6,
                            com.kazumaproject.core.R.id.action_qwerty_variation_7,
                            com.kazumaproject.core.R.id.action_qwerty_variation_8,
                            com.kazumaproject.core.R.id.action_qwerty_variation_9,
                            com.kazumaproject.core.R.id.action_qwerty_variation_10,
                            com.kazumaproject.core.R.id.action_qwerty_variation_11,
                            com.kazumaproject.core.R.id.action_qwerty_variation_12,
                            com.kazumaproject.core.R.id.action_qwerty_variation_13,
                            com.kazumaproject.core.R.id.action_qwerty_variation_14,
                            com.kazumaproject.core.R.id.action_qwerty_variation_15
                        )

                        val varIndex = variationActionIds.indexOf(action)
                        if (varIndex >= 0) {
                            val romajiMode = romajiModeState.value
                            val qMode = qwertyMode.value
                            val qKeyInfo = when (qMode) {
                                is QWERTYMode.Default -> if (romajiMode) qwertyKeyMap.getKeyInfoDefaultJP(key) else qwertyKeyMap.getKeyInfoDefault(key)
                                is QWERTYMode.Number -> if (romajiMode) qwertyKeyMap.getKeyInfoNumberJP(key) else qwertyKeyMap.getKeyInfoNumber(key)
                                is QWERTYMode.Symbol -> if (romajiMode) qwertyKeyMap.getKeyInfoSymbolJP(key) else qwertyKeyMap.getKeyInfoSymbol(key)
                            }

                            if (qKeyInfo is QWERTYKeyInfo.QWERTYVariation) {
                                val isUpper = (host as? TextView)?.text?.toString()?.firstOrNull()?.isUpperCase() == true
                                val variationsList = (if (isUpper) qKeyInfo.capVariations ?: qKeyInfo.variations else qKeyInfo.variations) ?: emptyList()
                                if (varIndex < variationsList.size) {
                                    val targetChar = variationsList[varIndex]
                                    qwertyKeyListener?.onReleasedQWERTYKey(key, targetChar, null)
                                    return true
                                }
                            }
                        }

                        val gesture = when (action) {
                            com.kazumaproject.core.R.id.action_flick_left -> com.kazumaproject.core.domain.state.GestureType.FlickLeft
                            com.kazumaproject.core.R.id.action_flick_top -> com.kazumaproject.core.domain.state.GestureType.FlickTop
                            com.kazumaproject.core.R.id.action_flick_right -> com.kazumaproject.core.domain.state.GestureType.FlickRight
                            com.kazumaproject.core.R.id.action_flick_bottom -> com.kazumaproject.core.domain.state.GestureType.FlickBottom
                            else -> null
                        }
                        if (gesture != null) {
                            triggerAyameFlickAction(key, gesture)
                            return true
                        }
                    }
                    return super.performAccessibilityAction(host, action, args)
                }
            })
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                setupAccessibilityDelegates(view.getChildAt(i))
            }
        }
    }

    private fun triggerAyameFlickAction(key: QWERTYKey, gesture: com.kazumaproject.core.domain.state.GestureType) {
        when (key) {
            QWERTYKey.QWERTYKeyCursorRight, QWERTYKey.QWERTYKeyCursorLeft -> {
                val charCode = when (gesture) {
                    com.kazumaproject.core.domain.state.GestureType.FlickLeft -> '\u0001'
                    com.kazumaproject.core.domain.state.GestureType.FlickRight -> '\u0002'
                    com.kazumaproject.core.domain.state.GestureType.FlickTop -> '\u0003'
                    com.kazumaproject.core.domain.state.GestureType.FlickBottom -> '\u0004'
                    else -> null
                }
                if (charCode != null) {
                    qwertyKeyListener?.onReleasedQWERTYKey(key, charCode, null)
                }
            }
            QWERTYKey.QWERTYKeyDelete -> {
                val charCode = when (gesture) {
                    com.kazumaproject.core.domain.state.GestureType.FlickLeft -> '\u0005'
                    com.kazumaproject.core.domain.state.GestureType.FlickRight -> '\u0007'
                    else -> null
                }
                if (charCode != null) {
                    qwertyKeyListener?.onReleasedQWERTYKey(key, charCode, null)
                }
            }
            QWERTYKey.QWERTYKeySpace -> {
                val charCode = when (gesture) {
                    com.kazumaproject.core.domain.state.GestureType.FlickBottom -> '\u0014'
                    com.kazumaproject.core.domain.state.GestureType.FlickTop -> '\u0015'
                    com.kazumaproject.core.domain.state.GestureType.FlickRight -> '\u0016'
                    else -> null
                }
                if (charCode != null) {
                    qwertyKeyListener?.onReleasedQWERTYKey(key, charCode, null)
                }
            }
            QWERTYKey.QWERTYKeyReadAloud -> {
                val charCode = when (gesture) {
                    com.kazumaproject.core.domain.state.GestureType.FlickLeft -> '\u0011'
                    com.kazumaproject.core.domain.state.GestureType.FlickTop -> '\u0012'
                    com.kazumaproject.core.domain.state.GestureType.FlickRight -> '\u0013'
                    com.kazumaproject.core.domain.state.GestureType.FlickBottom -> '\u0017'
                    else -> null
                }
                if (charCode != null) {
                    qwertyKeyListener?.onReleasedQWERTYKey(key, charCode, null)
                }
            }
            else -> {}
        }
    }

    private fun performKeyInput(view: View, key: QWERTYKey) {
        pendingInputJob?.cancel()

        if (key == QWERTYKey.QWERTYKeyShift) {
            handleShiftClick()
            return
        }

        if (isPassthroughActive()) {
            announceTextRunnable?.let { removeCallbacks(it) }
            val text = (view as? TextView)?.text?.toString() ?: ""
            val char = text.firstOrNull()
            qwertyKeyListener?.onReleasedQWERTYKey(key, char, null)

            if (capsLockState.shiftOn) {
                capsLockState = CapsLockState(shiftOn = false, capsLockOn = false)
                updateShiftKeyAppearance()
                applyContentForMode(qwertyMode.value)
            }
            return
        }

        if (accessibilityManager.isTouchExplorationEnabled && isCalledFromHoverEvent) {
            // TalkBackでの「指を離して確定」の場合は、わずかに遅延させてから確定する。
            pendingInputJob = scope.launch {
                delay(100)
                val text = (view as? TextView)?.text?.toString() ?: ""
                val char = text.firstOrNull()
                qwertyKeyListener?.onReleasedQWERTYKey(key, char, null)
                announceKey(view)

                if (capsLockState.shiftOn) {
                    capsLockState = CapsLockState(shiftOn = false, capsLockOn = false)
                    updateShiftKeyAppearance()
                    applyContentForMode(qwertyMode.value)
                }
            }
        } else {
            // ダブルタップやTalkBackオフ時は即座に確定
            val text = (view as? TextView)?.text?.toString() ?: ""
            val char = text.firstOrNull()
            qwertyKeyListener?.onReleasedQWERTYKey(key, char, null)
            if (accessibilityManager.isTouchExplorationEnabled) {
                announceKey(view)
            }

            if (capsLockState.shiftOn) {
                capsLockState = CapsLockState(shiftOn = false, capsLockOn = false)
                updateShiftKeyAppearance()
                applyContentForMode(qwertyMode.value)
            }
        }
    }

    private fun handleShiftClick() {
        val currentMode = qwertyMode.value
        val romajiMode = romajiModeState.value
        if (romajiMode && currentMode is QWERTYMode.Default) {
            qwertyKeyListener?.onReleasedQWERTYKey(QWERTYKey.QWERTYKeyShift, null, null)
            return
        }

        if (currentMode is QWERTYMode.Number) {
            setQwertyMode(QWERTYMode.Symbol)
            announceForAccessibility("他の記号を表示")
            onKeyInput?.invoke()
            return
        } else if (currentMode is QWERTYMode.Symbol) {
            setQwertyMode(QWERTYMode.Number)
            announceForAccessibility("数字と記号を表示")
            onKeyInput?.invoke()
            return
        }

        capsLockState = when {
            capsLockState.shiftOn -> CapsLockState(shiftOn = false, capsLockOn = true)
            capsLockState.capsLockOn -> CapsLockState(shiftOn = false, capsLockOn = false)
            else -> CapsLockState(shiftOn = true, capsLockOn = false)
        }
        updateShiftKeyAppearance()
        applyContentForMode(qwertyMode.value)

        val announceText = when {
            capsLockState.capsLockOn -> "キャプスロックオン"
            capsLockState.shiftOn -> "シフトオン"
            else -> "シフトオフ"
        }
        if (accessibilityManager.isTouchExplorationEnabled) {
            accessibilityManager.interrupt()
        }
        announceForAccessibility(announceText)
        onKeyInput?.invoke()
    }

    private fun updateShiftKeyAppearance() {
        val mode = qwertyMode.value
        if (mode is QWERTYMode.Number || mode is QWERTYMode.Symbol) {
            val iconRes = if (mode is QWERTYMode.Symbol) {
                com.kazumaproject.core.R.drawable.shift_fill_24px
            } else {
                com.kazumaproject.core.R.drawable.shift_24px
            }
            binding.keyShift.setImageResource(iconRes)
            val tintColor = context.getColor(com.kazumaproject.core.R.color.keyboard_icon_color)
            binding.keyShift.setColorFilter(tintColor)

            val description = if (mode is QWERTYMode.Symbol) "数字と記号" else "他の記号"
            binding.keyShift.contentDescription = description
            return
        }

        val iconRes = when {
            capsLockState.capsLockOn -> com.kazumaproject.core.R.drawable.caps_lock
            capsLockState.shiftOn -> com.kazumaproject.core.R.drawable.shift_fill_24px
            else -> com.kazumaproject.core.R.drawable.shift_24px
        }
        binding.keyShift.setImageResource(iconRes)
        val tintColor = context.getColor(com.kazumaproject.core.R.color.keyboard_icon_color)
        binding.keyShift.setColorFilter(tintColor)

        val description = when {
            capsLockState.capsLockOn -> "キャプスロックオン"
            capsLockState.shiftOn -> "シフトオン"
            else -> "シフトキー"
        }
        binding.keyShift.contentDescription = description
    }

    private fun applyLayoutForMode(mode: QWERTYMode) {
        val constraintSet = ConstraintSet()
        constraintSet.clone(this)
        updateGlobalMargins()
        when (mode) {
            is QWERTYMode.Symbol -> {
                displayOrHideNumberKeys(false)
                isSymbolKeymapShow = true
            }
            else -> {
                isSymbolKeymapShow = false
                displayOrHideNumberKeys(isNumberKeysShow)
            }
        }
        constraintSet.applyTo(this)
    }

    private fun updateGlobalMargins() {
        val vMargin = context.dpToPx(keyVerticalMarginDp).toInt()
        val hGap = context.dpToPx(keyHorizontalGapDp).toInt()
        val allButtons = listOf(
            binding.keyQ, binding.keyW, binding.keyE, binding.keyR, binding.keyT,
            binding.keyY, binding.keyU, binding.keyI, binding.keyO, binding.keyP,
            binding.keyA, binding.keyS, binding.keyD, binding.keyF, binding.keyG,
            binding.keyH, binding.keyJ, binding.keyK, binding.keyL,
            binding.keyShift, binding.keyZ, binding.keyX, binding.keyC,
            binding.keyV, binding.keyB, binding.keyN, binding.keyM, binding.keyDelete,
            binding.key1, binding.key2, binding.key3, binding.key4, binding.key5,
            binding.key6, binding.key7, binding.key8, binding.key9, binding.key0,
            binding.keyAtMark, binding.keySpace, binding.keyTouten, binding.keyKuten
        ) + listOfNotNull(
            binding.cursorLeft, binding.cursorRight,
            binding.switchRomajiEnglish, binding.switchNumberLayout,
            binding.keyReadAloud, binding.keyEmoji
        )
        allButtons.forEach { view ->
            val lp = view.layoutParams as LayoutParams
            lp.setMargins(hGap / 2, vMargin, hGap / 2, vMargin)
            view.layoutParams = lp
        }
    }
    internal fun applyContentForMode(mode: QWERTYMode) {
        val romajiMode = romajiModeState.value

        // 全てのキーラベルを更新
        qwertyButtonMap.forEach { (view, key) ->
            if (key == QWERTYKey.QWERTYKeyReadAloud) return@forEach
            if (view is TextView) {
                val info = when (mode) {
                    is QWERTYMode.Default -> if (romajiMode) qwertyKeyMap.getKeyInfoDefaultJP(key) else qwertyKeyMap.getKeyInfoDefault(key)
                    is QWERTYMode.Number -> if (romajiMode) qwertyKeyMap.getKeyInfoNumberJP(key) else qwertyKeyMap.getKeyInfoNumber(key)
                    is QWERTYMode.Symbol -> if (romajiMode) qwertyKeyMap.getKeyInfoSymbolJP(key) else qwertyKeyMap.getKeyInfoSymbol(key)
                }

                if (info is QWERTYKeyInfo.QWERTYVariation) {
                    // 「数字」ボタン（key1）はモードに応じて表示を変える
                    if (key == QWERTYKey.QWERTYKeySwitchMode) {
                        view.text = when (mode) {
                            is QWERTYMode.Number, is QWERTYMode.Symbol -> "文字"
                            else -> "数字"
                        }
                    } else {
                        info.tap?.let {
                            val isShift = capsLockState.shiftOn || capsLockState.capsLockOn
                            val text = if (isShift && mode is QWERTYMode.Default) {
                                info.capChar?.toString() ?: it.uppercaseChar().toString()
                            } else {
                                it.toString()
                            }
                            view.text = text
                            view.contentDescription = if (text.length == 1) {
                                text.first().toAccessibilityName()
                            } else {
                                text
                            }
                        }
                    }
                }
            }
        }

        if (romajiMode) {
            binding.keySpace.text = resources.getString(com.kazumaproject.core.R.string.space_japanese)
            binding.switchNumberLayout?.text = "あa1"
            binding.key0.text = "エンター"
            if (mode is QWERTYMode.Default) {
                binding.keyKuten.text = "。"
                binding.keyTouten.text = "、"
                val isShift = capsLockState.shiftOn || capsLockState.capsLockOn
                val row4Labels = listOf(
                    binding.key2 to (if (isShift) "：" else "～"),
                    binding.key3 to (if (isShift) "＆" else "…"),
                    binding.key4 to (if (isShift) "「" else "（"),
                    binding.key5 to (if (isShift) "」" else "）"),
                    binding.key6 to (if (isShift) "※" else "！"),
                    binding.key7 to (if (isShift) "＜" else "、"),
                    binding.key8 to (if (isShift) "＞" else "。"),
                    binding.key9 to (if (isShift) "・" else "？")
                )
                row4Labels.forEach { (button, label) ->
                    button.text = label
                    button.contentDescription = label.first().toAccessibilityName()
                }
            } else {
                binding.keyKuten.text = "."
                binding.keyTouten.text = ","
            }
        } else {
            binding.keySpace.text = resources.getString(com.kazumaproject.core.R.string.space_english)
            binding.switchNumberLayout?.text = "123"
            binding.keyKuten.text = "."
            binding.keyTouten.text = ","
            binding.key0.text = "Enter"
            if (mode is QWERTYMode.Default || mode is QWERTYMode.Number) {
                val isShift = mode is QWERTYMode.Default && (capsLockState.shiftOn || capsLockState.capsLockOn)
                val row4Labels = listOf(
                    binding.key2 to (if (isShift) "%" else "@"),
                    binding.key3 to (if (isShift) "~" else "#"),
                    binding.key4 to (if (isShift) "&" else "_"),
                    binding.key5 to (if (isShift) "/" else ":"),
                    binding.key6 to (if (isShift) "=" else "-"),
                    binding.key7 to (if (isShift) "+" else ","),
                    binding.key8 to (if (isShift) "*" else "."),
                    binding.key9 to (if (isShift) "!" else "?")
                )
                row4Labels.forEach { (button, label) ->
                    button.text = label
                    button.contentDescription = label.first().toAccessibilityName()
                }
            }
        }
        setRomajiEnglishSwitchKeyTextWithStyle(romajiMode)
        setNumberSwitchKeyTextStyle(!isNumberKeysShow)
    }

    fun setRomajiEnglishSwitchKeyTextWithStyle(showRomajiEnglishKey: Boolean) {
        val text = "あa"
        val spannableString = SpannableString(text)
        if (showRomajiEnglishKey) {
            spannableString.setSpan(StyleSpan(Typeface.BOLD), 0, 1, Spannable.SPAN_INCLUSIVE_INCLUSIVE)
            spannableString.setSpan(StyleSpan(Typeface.NORMAL), 1, 2, Spannable.SPAN_INCLUSIVE_INCLUSIVE)
        } else {
            spannableString.setSpan(StyleSpan(Typeface.NORMAL), 0, 1, Spannable.SPAN_INCLUSIVE_INCLUSIVE)
            spannableString.setSpan(StyleSpan(Typeface.BOLD), 1, 2, Spannable.SPAN_INCLUSIVE_INCLUSIVE)
        }
        binding.switchRomajiEnglish?.text = spannableString
    }

    fun setNumberSwitchKeyTextStyle(excludeNumber: Boolean) {
        val text = if (excludeNumber) "あa" else "あa1"
        val spannableString = SpannableString(text)
        spannableString.setSpan(StyleSpan(Typeface.NORMAL), 0, 1, Spannable.SPAN_INCLUSIVE_EXCLUSIVE)
        spannableString.setSpan(StyleSpan(Typeface.BOLD), 1, 2, Spannable.SPAN_INCLUSIVE_EXCLUSIVE)
        spannableString.setSpan(RelativeSizeSpan(1.5f), 1, 2, Spannable.SPAN_INCLUSIVE_EXCLUSIVE)
        if (!excludeNumber) {
            spannableString.setSpan(StyleSpan(Typeface.NORMAL), 2, 3, Spannable.SPAN_INCLUSIVE_EXCLUSIVE)
        }
        binding.switchNumberLayout?.text = spannableString
    }

    private fun displayOrHideNumberKeys(state: Boolean) {
        listOf(
            binding.key1, binding.key2, binding.key3, binding.key4, binding.key5,
            binding.key6, binding.key7, binding.key8, binding.key9, binding.key0
        ).forEach { it.isVisible = state }

        val constraintSet = ConstraintSet()
        constraintSet.clone(this)
        
        // 最上段の数字行の領域を切り替え (0.20f で表示、0.0f で非表示)
        val numberRowPercent = if (state) 0.20f else 0.0f
        constraintSet.setGuidelinePercent(R.id.guideline_number_row, numberRowPercent)
        
        // Z行より下の高さ調整
        val percent = if (state) 0.80f else 0.60f
        constraintSet.setGuidelinePercent(R.id.guideline_z_row, percent)
        
        constraintSet.applyTo(this)
    }

    fun setOnQWERTYKeyListener(listener: QWERTYKeyListener) {
        this.qwertyKeyListener = listener
    }

    fun resetQWERTYKeyboard(enterText: String = "") {
        isRomajiKeyboard = false
        _qwertyMode.update { QWERTYMode.Default }
        setRomajiMode(false)
        updateShiftKeyAppearance()
    }

    fun setSpecialKeyVisibility(showCursors: Boolean, showSwitchKey: Boolean, showKutouten: Boolean) {
        binding.cursorLeft?.isVisible = showCursors
        binding.cursorRight?.isVisible = showCursors
        binding.keyEmoji?.isVisible = showSwitchKey
        binding.keyKuten?.isVisible = showKutouten
        binding.keyTouten?.isVisible = showKutouten
    }

    fun setEmojiKeyMode(isInputting: Boolean) {
        val btn = binding.keyEmoji ?: return
        if (isInputting) {
            btn.text = "スペース"
            btn.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0)
            btn.contentDescription = "スペース"
        } else {
            btn.text = ""
            val drawable = ContextCompat.getDrawable(context, com.kazumaproject.core.R.drawable.baseline_emoji_emotions_24)
            drawable?.setTint(ContextCompat.getColor(context, com.kazumaproject.core.R.color.keyboard_icon_color))
            btn.setCompoundDrawablesWithIntrinsicBounds(drawable, null, null, null)
            btn.contentDescription = context.getString(com.kazumaproject.core.R.string.string_symbol)
        }
        btn.sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED)
    }

    fun updateSymbolKeymapState(state: Boolean) { this.isSymbolKeymapShow = state }
    fun updateNumberKeyState(state: Boolean) {
        this.isNumberKeysShow = state
        displayOrHideNumberKeys(state)
    }
    fun setPopUpViewState(state: Boolean) { this.showPopupView = state }
    fun setFlickUpDetectionEnabled(enabled: Boolean) { this.enableFlickUpDetection = enabled }
    fun setFlickDownDetectionEnabled(enabled: Boolean) { this.enableFlickDownDetection = enabled }
    fun setDeleteLeftFlickEnabled(enabled: Boolean) { this.enableDeleteLeftFlick = enabled }

    fun setKeyMargins(verticalDp: Float, horizontalGapDp: Float, indentLargeDp: Float, indentSmallDp: Float, sideMarginDp: Float, textSizeSp: Float) {
        this.keyVerticalMarginDp = verticalDp
        this.keyHorizontalGapDp = horizontalGapDp
        this.keyIndentLargeDp = indentLargeDp
        this.keyIndentSmallDp = indentSmallDp
        this.keySideMarginDp = sideMarginDp
        this.keyTextSizeSp = textSizeSp
        applyLayoutForMode(qwertyMode.value)
    }

    fun setRomajiKeyboard(enterKeyText: String) {
        isRomajiKeyboard = true
        _qwertyMode.update { QWERTYMode.Default }
        setRomajiMode(true)
        updateShiftKeyAppearance()
    }
    fun setSpaceKeyText(text: String) { binding.keySpace.text = text }

    fun applyKeyboardTheme(
        themeMode: String, currentNightMode: Int, isDynamicColorEnabled: Boolean, customBgColor: Int, customKeyColor: Int, customSpecialKeyColor: Int,
        customKeyTextColor: Int, customSpecialKeyTextColor: Int, liquidGlassEnable: Boolean, customBorderEnable: Boolean,
        customBorderColor: Int, liquidGlassKeyAlphaEnable: Int, borderWidth: Int
    ) {
        this.themeMode = themeMode
        this.isNightMode = (currentNightMode == Configuration.UI_MODE_NIGHT_YES)
        this.isDynamicColorEnabled = isDynamicColorEnabled
        this.customBgColor = customBgColor
        this.customKeyColor = customKeyColor
        this.customSpecialKeyColor = customSpecialKeyColor
        this.customKeyTextColor = customKeyTextColor
        this.customSpecialKeyTextColor = customSpecialKeyTextColor
        this.liquidGlassEnable = liquidGlassEnable
        this.customBorderEnable = customBorderEnable
        this.customBorderColor = customBorderColor
        this.liquidGlassKeyAlphaEnable = liquidGlassKeyAlphaEnable
        this.borderWidth = borderWidth
        setMaterialYouTheme(this.isNightMode, true)
    }

    fun setCursorMode(enabled: Boolean) { this.isCursorMode = enabled }

    fun setOnDeleteLeftFlickListener(listener: (() -> Unit)?) {
        this.onDeleteLeftFlickListener = listener
    }

    fun setOnShowGestureListListener(listener: (() -> Unit)?) {
        this.onShowGestureListListener = listener
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (changed) {
            cachedKeyRects = null
        }
        updateSystemGestureExclusion()
        if (isPassthroughMode) {
            post { syncPassthroughRegion() }
        }
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (isPassthroughMode) {
            if (visibility == View.VISIBLE && isShown) {
                post { syncPassthroughRegion() }
            } else {
                resetPassthroughExploreState()
                onPassthroughRegionChanged?.invoke(null)
            }
        }
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (isPassthroughMode) {
            if (visibility == View.VISIBLE && isShown) {
                post { syncPassthroughRegion() }
            } else {
                resetPassthroughExploreState()
                onPassthroughRegionChanged?.invoke(null)
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (isPassthroughMode) {
            setupAccessibilityDelegates(this)
            post { syncPassthroughRegion() }
        }
    }

    override fun onDetachedFromWindow() {
        cancelNormalTwoFingerLongPress()
        if (isPassthroughMode) {
            resetPassthroughExploreState()
            onPassthroughRegionChanged?.invoke(null)
        }
        cancelHoldAndSwipeHold()
        cancelHoldThenHold()
        cancelTwoFingerLongPress()
        announceTextRunnable?.let { removeCallbacks(it) }
        super.onDetachedFromWindow()
    }

    override fun onInterceptTouchEvent(event: MotionEvent?): Boolean {
        if (isPassthroughActive() && accessibilityManager.isTouchExplorationEnabled) {
            return true
        }
        return super.onInterceptTouchEvent(event)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (isPassthroughActive() && accessibilityManager.isTouchExplorationEnabled) {
            parent?.requestDisallowInterceptTouchEvent(true)
            return super.dispatchTouchEvent(ev)
        }
        if (isGestureEnabled) {
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    cancelNormalTwoFingerLongPress()
                    fourFingerStartPositions.clear()
                    isFourFingerGestureActive = false
                    isFourFingerGestureTriggered = false
                    isNormalTwoFingerLongPressTriggered = false
                    normalFirstPointerDownTime = ev.eventTime
                    fourFingerStartPositions[ev.getPointerId(0)] = Pair(ev.getX(0), ev.getY(0))
                }
                MotionEvent.ACTION_POINTER_DOWN -> {
                    val idx = ev.actionIndex
                    fourFingerStartPositions[ev.getPointerId(idx)] = Pair(ev.getX(idx), ev.getY(idx))
                    if (isNormalTwoFingerLongPressTriggered) {
                        return true
                    }
                    if (ev.pointerCount == 2 && !isFourFingerGestureActive) {
                        val firstStart = fourFingerStartPositions[ev.getPointerId(0)]
                        val firstMoved = firstStart != null && (
                            abs(ev.getX(0) - firstStart.first) > holdSwipeThresholdPx ||
                                abs(ev.getY(0) - firstStart.second) > holdSwipeThresholdPx
                            )
                        if ((ev.eventTime - normalFirstPointerDownTime) < simultaneousTwoFingerThresholdMs && !firstMoved) {
                            cancelNormalTwoFingerLongPress()
                            isNormalTwoFingerLongPressScheduled = true
                            postDelayed(normalTwoFingerLongPressRunnable, twoFingerLongPressTimeoutMs)
                        }
                    } else {
                        cancelNormalTwoFingerLongPress()
                    }
                    if (ev.pointerCount >= 4 && !isFourFingerGestureActive) {
                        isFourFingerGestureActive = true
                        isFourFingerGestureTriggered = false
                        parent?.requestDisallowInterceptTouchEvent(true)
                        val cancelEvent = MotionEvent.obtain(ev).apply {
                            action = MotionEvent.ACTION_CANCEL
                        }
                        super.dispatchTouchEvent(cancelEvent)
                        cancelEvent.recycle()
                        return true
                    }
                }
                MotionEvent.ACTION_MOVE -> {
                    if (isNormalTwoFingerLongPressTriggered) {
                        return true
                    }
                    if (isNormalTwoFingerLongPressScheduled) {
                        for (i in 0 until ev.pointerCount) {
                            val start = fourFingerStartPositions[ev.getPointerId(i)] ?: continue
                            if (abs(ev.getX(i) - start.first) > holdSwipeThresholdPx ||
                                abs(ev.getY(i) - start.second) > holdSwipeThresholdPx
                            ) {
                                cancelNormalTwoFingerLongPress()
                                break
                            }
                        }
                    }
                    if (isFourFingerGestureActive) {
                        if (!isFourFingerGestureTriggered) {
                            var swipedUpCount = 0
                            for (i in 0 until ev.pointerCount) {
                                val start = fourFingerStartPositions[ev.getPointerId(i)] ?: continue
                                val dx = ev.getX(i) - start.first
                                val dy = ev.getY(i) - start.second
                                if (dy < -fourFingerSwipeThresholdPx && abs(dy) > abs(dx)) {
                                    swipedUpCount++
                                }
                            }
                            if (swipedUpCount >= 2) {
                                isFourFingerGestureTriggered = true
                                onShowGestureListListener?.invoke()
                            }
                        }
                        return true
                    }
                }
                MotionEvent.ACTION_POINTER_UP -> {
                    cancelNormalTwoFingerLongPress()
                    if (isNormalTwoFingerLongPressTriggered) {
                        return true
                    }
                    if (isFourFingerGestureActive) {
                        if (!isFourFingerGestureTriggered) {
                            val idx = ev.actionIndex
                            val start = fourFingerStartPositions[ev.getPointerId(idx)]
                            if (start != null) {
                                val dx = ev.getX(idx) - start.first
                                val dy = ev.getY(idx) - start.second
                                if (dy < -fourFingerSwipeThresholdPx && abs(dy) > abs(dx)) {
                                    isFourFingerGestureTriggered = true
                                    onShowGestureListListener?.invoke()
                                }
                            }
                        }
                        return true
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    cancelNormalTwoFingerLongPress()
                    if (isNormalTwoFingerLongPressTriggered) {
                        fourFingerStartPositions.clear()
                        isNormalTwoFingerLongPressTriggered = false
                        return true
                    }
                    if (isFourFingerGestureActive) {
                        if (ev.actionMasked == MotionEvent.ACTION_UP && !isFourFingerGestureTriggered) {
                            val start = fourFingerStartPositions[ev.getPointerId(0)]
                            if (start != null) {
                                val dx = ev.getX(0) - start.first
                                val dy = ev.getY(0) - start.second
                                if (dy < -fourFingerSwipeThresholdPx && abs(dy) > abs(dx)) {
                                    isFourFingerGestureTriggered = true
                                    onShowGestureListListener?.invoke()
                                }
                            }
                        }
                        fourFingerStartPositions.clear()
                        isFourFingerGestureActive = false
                        isFourFingerGestureTriggered = false
                        return true
                    }
                    fourFingerStartPositions.clear()
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    fun setRomajiMode(state: Boolean) {
        _romajiModeState.update { state }
        applyContentForMode(qwertyMode.value)
        setEmojiKeyMode(false)
    }
    fun getRomajiMode(): Boolean = romajiModeState.value
    fun setQwertyMode(mode: QWERTYMode) { _qwertyMode.update { mode } }
    fun setSwitchNumberLayoutKeyVisibility(state: Boolean) { binding.switchNumberLayout?.isVisible = state }
    fun setRomajiEnglishSwitchKeyVisibility(state: Boolean) { binding.switchRomajiEnglish?.isVisible = state }
    fun setReturnKeyText(text: String) {}
    fun setMaterialYouTheme(isNight: Boolean, isDynamic: Boolean) {}

    override fun onInterceptHoverEvent(event: MotionEvent): Boolean {
        if (isAyameMode) {
            return false
        }
        if (accessibilityManager.isTouchExplorationEnabled) {
            return true
        }
        return super.onInterceptHoverEvent(event)
    }

    override fun onHoverEvent(event: MotionEvent): Boolean {
        if (isAyameMode) {
            return super.onHoverEvent(event)
        }
        if (accessibilityManager.isTouchExplorationEnabled && event.pointerCount == 1) {
            val action = when (event.action) {
                MotionEvent.ACTION_HOVER_ENTER -> MotionEvent.ACTION_DOWN
                MotionEvent.ACTION_HOVER_MOVE -> MotionEvent.ACTION_MOVE
                MotionEvent.ACTION_HOVER_EXIT -> {
                    val buffer = 2f
                    val isSlideOff = event.x <= buffer || 
                                   event.x >= (width.toFloat() - buffer) || 
                                   event.y <= buffer || 
                                   event.y >= (height.toFloat() - buffer)
                    if (isSlideOff) MotionEvent.ACTION_CANCEL else MotionEvent.ACTION_UP
                }
                else -> return super.onHoverEvent(event)
            }
            
            val touchEvent = MotionEvent.obtain(
                event.downTime,
                event.eventTime,
                action,
                event.x,
                event.y,
                event.metaState
            )
            
            isCalledFromHoverEvent = true
            val result = onTouchEvent(touchEvent)
            isCalledFromHoverEvent = false
            touchEvent.recycle()
            return result
        }
        return super.onHoverEvent(event)
    }

    private fun dispatchNormalizedPassthroughEvent(
        sourceEvent: MotionEvent,
        pointerIndex: Int,
        normalizedAction: Int
    ): Boolean {
        val evX = sourceEvent.getX(pointerIndex)
        val evY = sourceEvent.getY(pointerIndex)
        val loc = IntArray(2)
        getLocationOnScreen(loc)
        passthroughOverrideScreenX = evX + loc[0]
        passthroughOverrideScreenY = evY + loc[1]

        val downTime = if (normalizedAction == MotionEvent.ACTION_DOWN) {
            passthroughDownTime = sourceEvent.eventTime
            sourceEvent.eventTime
        } else {
            if (passthroughDownTime > 0L) passthroughDownTime else sourceEvent.downTime
        }
        val syntheticEvent = MotionEvent.obtain(
            downTime,
            sourceEvent.eventTime,
            normalizedAction,
            evX,
            evY,
            sourceEvent.metaState
        )
        isPassthroughDispatch = true
        val result = try {
            onTouchEvent(syntheticEvent)
        } finally {
            isPassthroughDispatch = false
            syntheticEvent.recycle()
        }
        return result
    }

    private fun handlePassthroughTouchEvent(event: MotionEvent): Boolean {
        val actionMasked = event.actionMasked
        if (actionMasked == MotionEvent.ACTION_CANCEL) {
            resetPassthroughExploreState()
            return true
        }

        when (actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                cancelHoldAndSwipeHold()
                cancelHoldThenHold()
                cancelTwoFingerLongPress()
                passthroughActivePointerId = event.getPointerId(0)
                passthroughPrimaryDownTime = event.eventTime
                passthroughPrimaryStartX = event.getX(0)
                passthroughPrimaryStartY = event.getY(0)
                passthroughSecondaryPointers.clear()
                maxSecondaryCountInBatch = 0
                hadAnchorBeforeSecondaryUp = false
                savedAnchorViewForSecondary = null
                isCurrentHoldSwipeHoldExecuted = false
                isHoldThenHoldExecuted = false
                isTwoFingerLongPressExecuted = false
                isHoldTwoFingerSwipeExecuted = false
                isFourFingerSwipeExecuted = false
                hasSplitTapInputOccurred = false
                isExploringUpperArea = false
                return dispatchNormalizedPassthroughEvent(event, 0, MotionEvent.ACTION_DOWN)
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                cancelHoldAndSwipeHold()
                cancelHoldThenHold()
                cancelTwoFingerLongPress()
                if (passthroughActivePointerId != MotionEvent.INVALID_POINTER_ID && !isExploringUpperArea) {
                    val secIdx = event.actionIndex
                    val secId = event.getPointerId(secIdx)
                    val sx = event.getX(secIdx)
                    val sy = event.getY(secIdx)
                    val isNewBatch = passthroughSecondaryPointers.isEmpty()
                    var isSimultaneousTwoFinger = false
                    if (isNewBatch) {
                        isCurrentHoldSwipeHoldExecuted = false
                        isHoldThenHoldExecuted = false
                        isTwoFingerLongPressExecuted = false
                        isHoldTwoFingerSwipeExecuted = false
                        isFourFingerSwipeExecuted = false
                        maxSecondaryCountInBatch = 0
                        val activeIdx = event.findPointerIndex(passthroughActivePointerId)
                        if (activeIdx >= 0) {
                            anchorRefX = event.getX(activeIdx)
                            anchorRefY = event.getY(activeIdx)
                            val primaryMovedBeforeSecond =
                                abs(anchorRefX - passthroughPrimaryStartX) > holdSwipeThresholdPx ||
                                    abs(anchorRefY - passthroughPrimaryStartY) > holdSwipeThresholdPx
                            isSimultaneousTwoFinger = !hasSplitTapInputOccurred &&
                                !hadAnchorBeforeSecondaryUp &&
                                (event.eventTime - passthroughPrimaryDownTime) < simultaneousTwoFingerThresholdMs &&
                                !primaryMovedBeforeSecond
                        }
                    }
                    passthroughSecondaryPointers[secId] = PassthroughSecondaryPointer(
                        pointerId = secId,
                        startX = sx,
                        startY = sy,
                        lastX = sx,
                        lastY = sy
                    )
                    if (passthroughSecondaryPointers.size > maxSecondaryCountInBatch) {
                        maxSecondaryCountInBatch = passthroughSecondaryPointers.size
                    }
                    if (passthroughSecondaryPointers.size == 1 &&
                        !isCurrentHoldSwipeHoldExecuted &&
                        !isHoldThenHoldExecuted &&
                        !isTwoFingerLongPressExecuted &&
                        !isHoldTwoFingerSwipeExecuted
                    ) {
                        if (isSimultaneousTwoFinger) {
                            postDelayed(twoFingerLongPressRunnable, twoFingerLongPressTimeoutMs)
                        } else {
                            postDelayed(holdThenHoldRunnable, holdSwipeHoldTimeoutMs)
                        }
                    }
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (passthroughSecondaryPointers.isNotEmpty()) {
                    for (i in 0 until event.pointerCount) {
                        val pid = event.getPointerId(i)
                        val sec = passthroughSecondaryPointers[pid]
                        if (sec != null) {
                            sec.lastX = event.getX(i)
                            sec.lastY = event.getY(i)
                        }
                    }
                    if (passthroughSecondaryPointers.size == 1 && !hadAnchorBeforeSecondaryUp && !isExploringUpperArea) {
                        val sec = passthroughSecondaryPointers.values.first()
                        val sDx = sec.lastX - sec.startX
                        val sDy = sec.lastY - sec.startY
                        val activeIdx = event.findPointerIndex(passthroughActivePointerId)
                        val anchorMoved = if (activeIdx >= 0) {
                            abs(event.getX(activeIdx) - anchorRefX) > holdSwipeThresholdPx ||
                                abs(event.getY(activeIdx) - anchorRefY) > holdSwipeThresholdPx
                        } else {
                            false
                        }
                        if (abs(sDx) > holdSwipeThresholdPx || abs(sDy) > holdSwipeThresholdPx || anchorMoved) {
                            cancelHoldThenHold()
                            cancelTwoFingerLongPress()
                        }
                        val dir = if (abs(sDx) > abs(sDy)) {
                            if (sDx < -holdSwipeThresholdPx) 1 else if (sDx > holdSwipeThresholdPx) 2 else 0
                        } else {
                            if (sDy < -holdSwipeThresholdPx) 3 else if (sDy > holdSwipeThresholdPx) 4 else 0
                        }
                        if (dir != 0 && !anchorMoved) {
                            if (!isCurrentHoldSwipeHoldExecuted && !isHoldThenHoldExecuted && !isTwoFingerLongPressExecuted && !isHoldTwoFingerSwipeExecuted) {
                                if (pendingHoldSwipeHoldDir != dir) {
                                    pendingHoldSwipeHoldDir = dir
                                    holdSwipeHoldAnchorX = sec.lastX
                                    holdSwipeHoldAnchorY = sec.lastY
                                    removeCallbacks(holdAndSwipeHoldRunnable)
                                    postDelayed(holdAndSwipeHoldRunnable, holdSwipeHoldTimeoutMs)
                                } else if (abs(sec.lastX - holdSwipeHoldAnchorX) > holdSwipeHoldMoveSlopPx ||
                                    abs(sec.lastY - holdSwipeHoldAnchorY) > holdSwipeHoldMoveSlopPx
                                ) {
                                    holdSwipeHoldAnchorX = sec.lastX
                                    holdSwipeHoldAnchorY = sec.lastY
                                    removeCallbacks(holdAndSwipeHoldRunnable)
                                    postDelayed(holdAndSwipeHoldRunnable, holdSwipeHoldTimeoutMs)
                                }
                            }
                        } else {
                            cancelHoldAndSwipeHold()
                        }
                    } else {
                        cancelHoldAndSwipeHold()
                        cancelHoldThenHold()
                        cancelTwoFingerLongPress()
                    }
                    return true
                }
                if (passthroughActivePointerId == MotionEvent.INVALID_POINTER_ID) return true
                if (event.pointerCount > 1) return true
                val idx = event.findPointerIndex(passthroughActivePointerId)
                if (idx < 0) return true
                return dispatchNormalizedPassthroughEvent(event, idx, MotionEvent.ACTION_MOVE)
            }
            MotionEvent.ACTION_POINTER_UP -> {
                cancelHoldAndSwipeHold()
                cancelHoldThenHold()
                cancelTwoFingerLongPress()
                val liftedId = event.getPointerId(event.actionIndex)
                val liftedSec = passthroughSecondaryPointers.remove(liftedId)
                if (liftedSec != null) {
                    liftedSec.lastX = event.getX(event.actionIndex)
                    liftedSec.lastY = event.getY(event.actionIndex)
                    val dx = liftedSec.lastX - liftedSec.startX
                    val dy = liftedSec.lastY - liftedSec.startY

                    if (!isExploringUpperArea &&
                        !isCurrentHoldSwipeHoldExecuted &&
                        !isHoldThenHoldExecuted &&
                        !isTwoFingerLongPressExecuted &&
                        !isHoldTwoFingerSwipeExecuted &&
                        !isFourFingerSwipeExecuted
                    ) {
                        if (maxSecondaryCountInBatch >= 3) {
                            if (dy < -holdSwipeThresholdPx && abs(dy) > abs(dx)) {
                                isFourFingerSwipeExecuted = true
                                hasSplitTapInputOccurred = true
                                resetDragVariables()
                                announceTextRunnable?.let { removeCallbacks(it) }
                                onPassthroughHoldSwipeListener?.onShowGestureList()
                            }
                        } else if (maxSecondaryCountInBatch >= 2) {
                            if (abs(dx) > holdSwipeThresholdPx || abs(dy) > holdSwipeThresholdPx) {
                                isHoldTwoFingerSwipeExecuted = true
                                performHoldTwoFingerSwipe(dx, dy)
                            }
                        } else {
                            if (abs(dx) > holdSwipeThresholdPx || abs(dy) > holdSwipeThresholdPx) {
                                performHoldSwipeCursor(dx, dy)
                            } else {
                                performSplitTapInput()
                            }
                        }
                    }

                    if (passthroughSecondaryPointers.isEmpty()) {
                        isCurrentHoldSwipeHoldExecuted = false
                        isHoldThenHoldExecuted = false
                        isTwoFingerLongPressExecuted = false
                        isHoldTwoFingerSwipeExecuted = false
                        isFourFingerSwipeExecuted = false
                        maxSecondaryCountInBatch = 0
                        val activeIdx = event.findPointerIndex(passthroughActivePointerId)
                        if (activeIdx >= 0) {
                            val ax = event.getX(activeIdx)
                            val ay = event.getY(activeIdx)
                            val loc = IntArray(2)
                            getLocationOnScreen(loc)
                            pressedKeyInitialX = ax + loc[0]
                            pressedKeyInitialY = ay + loc[1]
                            velocityTracker?.recycle()
                            velocityTracker = VelocityTracker.obtain()
                            val tempEvent = MotionEvent.obtain(
                                event.downTime,
                                event.eventTime,
                                MotionEvent.ACTION_DOWN,
                                ax,
                                ay,
                                event.metaState
                            )
                            velocityTracker?.addMovement(tempEvent)
                            tempEvent.recycle()
                        }
                    }
                    return true
                }
                if (liftedId == passthroughActivePointerId) {
                    if (passthroughSecondaryPointers.isNotEmpty()) {
                        savedAnchorViewForSecondary = currentTargetView
                        hadAnchorBeforeSecondaryUp = true
                        passthroughActivePointerId = MotionEvent.INVALID_POINTER_ID
                        resetDragVariables()
                        currentTargetView = null
                        return true
                    }
                    passthroughActivePointerId = MotionEvent.INVALID_POINTER_ID
                    return dispatchNormalizedPassthroughEvent(event, event.actionIndex, MotionEvent.ACTION_UP)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                cancelHoldAndSwipeHold()
                cancelHoldThenHold()
                cancelTwoFingerLongPress()
                if (passthroughSecondaryPointers.isNotEmpty() && hadAnchorBeforeSecondaryUp) {
                    val liftedId = event.getPointerId(0)
                    val liftedSec = passthroughSecondaryPointers[liftedId] ?: passthroughSecondaryPointers.values.first()
                    val secIdx = event.findPointerIndex(liftedSec.pointerId).takeIf { it >= 0 } ?: 0
                    liftedSec.lastX = event.getX(secIdx)
                    liftedSec.lastY = event.getY(secIdx)
                    val dx = liftedSec.lastX - liftedSec.startX
                    val dy = liftedSec.lastY - liftedSec.startY
                    val savedView = savedAnchorViewForSecondary
                    val alreadyExecuted = isCurrentHoldSwipeHoldExecuted || isHoldThenHoldExecuted || isTwoFingerLongPressExecuted || isHoldTwoFingerSwipeExecuted || isFourFingerSwipeExecuted
                    val batchCount = maxSecondaryCountInBatch
                    val wasExploringUpper = isExploringUpperArea
                    resetPassthroughExploreState()
                    if (!alreadyExecuted && !wasExploringUpper) {
                        if (batchCount >= 3) {
                            if (dy < -holdSwipeThresholdPx && abs(dy) > abs(dx)) {
                                onPassthroughHoldSwipeListener?.onShowGestureList()
                            }
                        } else if (abs(dx) > holdSwipeThresholdPx || abs(dy) > holdSwipeThresholdPx) {
                            if (batchCount >= 2) {
                                performHoldTwoFingerSwipe(dx, dy)
                            } else {
                                performHoldSwipeCursor(dx, dy)
                            }
                        } else if (batchCount == 1 && savedView != null) {
                            announceTextRunnable?.let { removeCallbacks(it) }
                            qwertyButtonMap[savedView]?.let { key ->
                                performKeyInput(savedView, key)
                            }
                        }
                    }
                    return true
                }
                if (passthroughActivePointerId == MotionEvent.INVALID_POINTER_ID) return true
                val idx = event.findPointerIndex(passthroughActivePointerId).takeIf { it >= 0 } ?: 0
                passthroughActivePointerId = MotionEvent.INVALID_POINTER_ID
                return dispatchNormalizedPassthroughEvent(event, idx, MotionEvent.ACTION_UP)
            }
            else -> return true
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isAyameMode) {
            return false
        }
        if (accessibilityManager.isTouchExplorationEnabled && isPassthroughActive() && !isCalledFromHoverEvent && !isPassthroughDispatch) {
            return handlePassthroughTouchEvent(event)
        }
        // If TalkBack is enabled, we only process touches that came from onHoverEvent conversion.
        // This implements "Confirm on Lift" (Slide to type).
        if (accessibilityManager.isTouchExplorationEnabled && !isCalledFromHoverEvent && !isPassthroughDispatch) {
            return true
        }

        if (event.action == MotionEvent.ACTION_DOWN) {
            velocityTracker?.recycle()
            velocityTracker = VelocityTracker.obtain()
        }
        val action = event.action and MotionEvent.ACTION_MASK
        if (action != MotionEvent.ACTION_UP && action != MotionEvent.ACTION_POINTER_UP && action != MotionEvent.ACTION_CANCEL) {
            velocityTracker?.addMovement(event)
        }

        try {
            val x = event.x.toInt()
            val y = event.y.toInt()
            val screenX = if (isPassthroughDispatch) passthroughOverrideScreenX else try { event.rawX } catch (e: Exception) { event.x }
            val screenY = if (isPassthroughDispatch) passthroughOverrideScreenY else try { event.rawY } catch (e: Exception) { event.y }
            val target = findChildViewAt(x, y)

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                pendingInputJob?.cancel()
                if (target != currentTargetView) {
                    currentTargetView = target
                    target?.let { view ->
                        qwertyButtonMap[view]?.let { key ->
                            qwertyKeyListener?.onPressedQWERTYKey(key)

                            pressedKeyInitialX = screenX
                            pressedKeyInitialY = screenY

                            when (key) {
                                QWERTYKey.QWERTYKeyCursorRight -> {
                                    isDraggingRightCursor = true
                                    isLineStartAnnounced = false
                                    isLineEndAnnounced = false
                                    isLineUpAnnounced = false
                                    isLineDownAnnounced = false
                                    rightCursorDragStartX = screenX
                                    rightCursorDragEndX = screenX
                                    rightCursorDragStartY = screenY
                                    rightCursorDragEndY = screenY
                                    rightCursorDragTopY = screenY

                                    isDraggingLeftCursor = false
                                    isDraggingDeleteKey = false
                                    isDraggingSpaceKey = false
                                    isSpaceDownAnnounced = false
                                    isDraggingReadAloudKey = false
                                }
                                QWERTYKey.QWERTYKeyCursorLeft -> {
                                    isDraggingLeftCursor = true
                                    isLeftLineStartAnnounced = false
                                    isLeftLineEndAnnounced = false
                                    isLeftLineUpAnnounced = false
                                    isLeftLineDownAnnounced = false
                                    leftCursorDragStartX = screenX
                                    leftCursorDragEndX = screenX
                                    leftCursorDragStartY = screenY
                                    leftCursorDragEndY = screenY
                                    leftCursorDragTopY = screenY

                                    isDraggingRightCursor = false
                                    isDraggingDeleteKey = false
                                    isDraggingSpaceKey = false
                                    isSpaceDownAnnounced = false
                                    isDraggingReadAloudKey = false
                                }
                                QWERTYKey.QWERTYKeyDelete -> {
                                    isDraggingDeleteKey = true
                                    isDeleteLeftAnnounced = false
                                    isDeleteRightAnnounced = false
                                    deleteKeyDragStartX = screenX
                                    deleteKeyDragEndX = screenX
                                    deleteKeyDragStartY = screenY
                                    deleteKeyDragEndY = screenY
                                    deleteKeyDragTopY = screenY

                                    isDraggingRightCursor = false
                                    isDraggingLeftCursor = false
                                    isDraggingSpaceKey = false
                                    isSpaceDownAnnounced = false
                                    isDraggingReadAloudKey = false
                                }
                                QWERTYKey.QWERTYKeySpace -> {
                                    isDraggingSpaceKey = true
                                    isSpaceDownAnnounced = false
                                    isSpaceUpAnnounced = false
                                    isSpaceRightAnnounced = false
                                    spaceKeyDragStartX = screenX
                                    spaceKeyDragEndX = screenX
                                    spaceKeyDragStartY = screenY
                                    spaceKeyDragEndY = screenY

                                    isDraggingRightCursor = false
                                    isDraggingLeftCursor = false
                                    isDraggingDeleteKey = false
                                    isDraggingReadAloudKey = false
                                }
                                QWERTYKey.QWERTYKeyReadAloud -> {
                                    isDraggingReadAloudKey = true
                                    isReadAloudLeftAnnounced = false
                                    isReadAloudUpAnnounced = false
                                    isReadAloudRightAnnounced = false
                                    isReadAloudDownAnnounced = false
                                    readAloudKeyDragStartX = screenX
                                    readAloudKeyDragEndX = screenX
                                    readAloudKeyDragStartY = screenY
                                    readAloudKeyDragEndY = screenY
                                    readAloudKeyDragTopY = screenY

                                    isDraggingRightCursor = false
                                    isDraggingLeftCursor = false
                                    isDraggingDeleteKey = false
                                    isDraggingSpaceKey = false
                                    isSpaceDownAnnounced = false
                                }
                                else -> {
                                    resetDragVariables()
                                }
                            }
                        }
                        announceKey(view)
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val currentKey = target?.let { qwertyButtonMap[it] }

                val density = context.resources.displayMetrics.density
                val swipeThreshold = 500f * density
                velocityTracker?.computeCurrentVelocity(1000)
                val xVel = velocityTracker?.getXVelocity(0) ?: 0f
                val yVel = velocityTracker?.getYVelocity(0) ?: 0f
                val speed = kotlin.math.sqrt(xVel * xVel + yVel * yVel)
                val elapsed = event.eventTime - event.downTime
                val isFlicking = speed > swipeThreshold || elapsed < 250L

                if (isPassthroughDispatch) {
                    if (isExploringUpperArea) {
                        if (event.y >= 0f) {
                            onUpperAreaExploreFinish?.invoke()
                            isExploringUpperArea = false
                        } else {
                            onUpperAreaExploreMove?.invoke(screenX, screenY)
                            return true
                        }
                    } else if (!isAnySpecialKeyDragging() && !isFlicking && event.y < 0f) {
                        isExploringUpperArea = true
                        resetDragVariables()
                        currentTargetView = null
                        announceTextRunnable?.let { removeCallbacks(it) }
                        onUpperAreaExploreMove?.invoke(screenX, screenY)
                        return true
                    }
                }

                // --- Slide-in / Slide-out transitions ---
                if (currentKey == QWERTYKey.QWERTYKeyCursorRight) {
                    if (!isDraggingRightCursor) {
                        if (touchSlideInEntryTime == 0L) {
                            touchSlideInEntryTime = System.currentTimeMillis()
                            touchSlideInEntryX = screenX
                            touchSlideInEntryY = screenY
                        } else {
                            val movementThreshold = 10f
                            val dx = screenX - touchSlideInEntryX
                            val dy = screenY - touchSlideInEntryY
                            if (abs(dx) > movementThreshold || abs(dy) > movementThreshold) {
                                touchSlideInEntryTime = System.currentTimeMillis()
                                touchSlideInEntryX = screenX
                                touchSlideInEntryY = screenY
                            } else {
                                val elapsed = System.currentTimeMillis() - touchSlideInEntryTime
                                if (elapsed >= 500L) {
                                    isDraggingRightCursor = true
                                    rightCursorDragStartX = screenX
                                    rightCursorDragEndX = screenX
                                    rightCursorDragStartY = screenY
                                    rightCursorDragEndY = screenY
                                    rightCursorDragTopY = screenY
                                    isLineStartAnnounced = false
                                    isLineEndAnnounced = false
                                    isLineUpAnnounced = false
                                    isLineDownAnnounced = false
                                    touchSlideInEntryTime = 0L
                                }
                            }
                        }
                    }
                } else {
                    touchSlideInEntryTime = 0L
                    if (isDraggingRightCursor && currentKey != null && !isFlicking) {
                        isDraggingRightCursor = false
                        isLineStartAnnounced = false
                        isLineEndAnnounced = false
                        isLineUpAnnounced = false
                        isLineDownAnnounced = false
                    }
                }

                if (currentKey == QWERTYKey.QWERTYKeyCursorLeft) {
                    if (!isDraggingLeftCursor) {
                        if (leftTouchSlideInEntryTime == 0L) {
                            leftTouchSlideInEntryTime = System.currentTimeMillis()
                            leftTouchSlideInEntryX = screenX
                            leftTouchSlideInEntryY = screenY
                        } else {
                            val movementThreshold = 10f
                            val dx = screenX - leftTouchSlideInEntryX
                            val dy = screenY - leftTouchSlideInEntryY
                            if (abs(dx) > movementThreshold || abs(dy) > movementThreshold) {
                                leftTouchSlideInEntryTime = System.currentTimeMillis()
                                leftTouchSlideInEntryX = screenX
                                leftTouchSlideInEntryY = screenY
                            } else {
                                val elapsed = System.currentTimeMillis() - leftTouchSlideInEntryTime
                                if (elapsed >= 500L) {
                                    isDraggingLeftCursor = true
                                    leftCursorDragStartX = screenX
                                    leftCursorDragEndX = screenX
                                    leftCursorDragStartY = screenY
                                    leftCursorDragEndY = screenY
                                    leftCursorDragTopY = screenY
                                    isLeftLineStartAnnounced = false
                                    isLeftLineEndAnnounced = false
                                    isLeftLineUpAnnounced = false
                                    isLeftLineDownAnnounced = false
                                    leftTouchSlideInEntryTime = 0L
                                }
                            }
                        }
                    }
                } else {
                    leftTouchSlideInEntryTime = 0L
                    if (isDraggingLeftCursor && currentKey != null && !isFlicking) {
                        isDraggingLeftCursor = false
                        isLeftLineStartAnnounced = false
                        isLeftLineEndAnnounced = false
                        isLeftLineUpAnnounced = false
                        isLeftLineDownAnnounced = false
                    }
                }

                if (currentKey == QWERTYKey.QWERTYKeyDelete) {
                    if (!isDraggingDeleteKey) {
                        if (deleteTouchSlideInEntryTime == 0L) {
                            deleteTouchSlideInEntryTime = System.currentTimeMillis()
                            deleteTouchSlideInEntryX = screenX
                            deleteTouchSlideInEntryY = screenY
                        } else {
                            val movementThreshold = 10f
                            val dx = screenX - deleteTouchSlideInEntryX
                            val dy = screenY - deleteTouchSlideInEntryY
                            if (abs(dx) > movementThreshold || abs(dy) > movementThreshold) {
                                deleteTouchSlideInEntryTime = System.currentTimeMillis()
                                deleteTouchSlideInEntryX = screenX
                                deleteTouchSlideInEntryY = screenY
                            } else {
                                val elapsed = System.currentTimeMillis() - deleteTouchSlideInEntryTime
                                if (elapsed >= 500L) {
                                    isDraggingDeleteKey = true
                                    deleteKeyDragStartX = screenX
                                    deleteKeyDragEndX = screenX
                                    deleteKeyDragStartY = screenY
                                    deleteKeyDragEndY = screenY
                                    deleteKeyDragTopY = screenY
                                    isDeleteLeftAnnounced = false
                                    isDeleteRightAnnounced = false
                                    deleteTouchSlideInEntryTime = 0L
                                }
                            }
                        }
                    }
                } else {
                    deleteTouchSlideInEntryTime = 0L
                    if (isDraggingDeleteKey && currentKey != null && !isFlicking) {
                        isDraggingDeleteKey = false
                        isDeleteLeftAnnounced = false
                        isDeleteRightAnnounced = false
                    }
                }

                if (currentKey == QWERTYKey.QWERTYKeySpace) {
                    if (!isDraggingSpaceKey) {
                        if (spaceTouchSlideInEntryTime == 0L) {
                            spaceTouchSlideInEntryTime = System.currentTimeMillis()
                            spaceTouchSlideInEntryX = screenX
                            spaceTouchSlideInEntryY = screenY
                        } else {
                            val movementThreshold = 10f
                            val dx = screenX - spaceTouchSlideInEntryX
                            val dy = screenY - spaceTouchSlideInEntryY
                            if (abs(dx) > movementThreshold || abs(dy) > movementThreshold) {
                                spaceTouchSlideInEntryTime = System.currentTimeMillis()
                                spaceTouchSlideInEntryX = screenX
                                spaceTouchSlideInEntryY = screenY
                            } else {
                                val elapsed = System.currentTimeMillis() - spaceTouchSlideInEntryTime
                                if (elapsed >= 500L) {
                                    isDraggingSpaceKey = true
                                    spaceKeyDragStartX = screenX
                                    spaceKeyDragEndX = screenX
                                    spaceKeyDragStartY = screenY
                                    spaceKeyDragEndY = screenY
                                    isSpaceDownAnnounced = false
                                    isSpaceUpAnnounced = false
                                    isSpaceRightAnnounced = false
                                    spaceTouchSlideInEntryTime = 0L
                                }
                            }
                        }
                    }
                } else {
                    spaceTouchSlideInEntryTime = 0L
                    if (isDraggingSpaceKey && currentKey != null && !isFlicking) {
                        isDraggingSpaceKey = false
                        isSpaceDownAnnounced = false
                        isSpaceUpAnnounced = false
                        isSpaceRightAnnounced = false
                    }
                }

                if (currentKey == QWERTYKey.QWERTYKeyReadAloud) {
                    if (!isDraggingReadAloudKey) {
                        if (readAloudTouchSlideInEntryTime == 0L) {
                            readAloudTouchSlideInEntryTime = System.currentTimeMillis()
                            readAloudTouchSlideInEntryX = screenX
                            readAloudTouchSlideInEntryY = screenY
                        } else {
                            val movementThreshold = 10f
                            val dx = screenX - readAloudTouchSlideInEntryX
                            val dy = screenY - readAloudTouchSlideInEntryY
                            if (abs(dx) > movementThreshold || abs(dy) > movementThreshold) {
                                readAloudTouchSlideInEntryTime = System.currentTimeMillis()
                                readAloudTouchSlideInEntryX = screenX
                                readAloudTouchSlideInEntryY = screenY
                            } else {
                                val elapsed = System.currentTimeMillis() - readAloudTouchSlideInEntryTime
                                if (elapsed >= 500L) {
                                    isDraggingReadAloudKey = true
                                    readAloudKeyDragStartX = screenX
                                    readAloudKeyDragEndX = screenX
                                    readAloudKeyDragStartY = screenY
                                    readAloudKeyDragEndY = screenY
                                    readAloudKeyDragTopY = screenY
                                    isReadAloudLeftAnnounced = false
                                    isReadAloudUpAnnounced = false
                                    isReadAloudRightAnnounced = false
                                    isReadAloudDownAnnounced = false
                                    readAloudTouchSlideInEntryTime = 0L
                                }
                            }
                        }
                    }
                } else {
                    readAloudTouchSlideInEntryTime = 0L
                    if (isDraggingReadAloudKey && currentKey != null && !isFlicking) {
                        isDraggingReadAloudKey = false
                        isReadAloudLeftAnnounced = false
                        isReadAloudUpAnnounced = false
                        isReadAloudRightAnnounced = false
                        isReadAloudDownAnnounced = false
                    }
                }

                // --- Drag and Hold thresholds ---
                val threshold = 35f
                val cancelThreshold = 150f
                val cancelXThreshold = 60f
                val cancelYThreshold = 60f

                if (isDraggingRightCursor) {
                    if (!isLineStartAnnounced && !isLineEndAnnounced && !isLineUpAnnounced && !isLineDownAnnounced) {
                        if (screenX > rightCursorDragStartX) rightCursorDragStartX = screenX
                        if (screenX < rightCursorDragEndX) rightCursorDragEndX = screenX
                        if (screenY > rightCursorDragEndY) rightCursorDragEndY = screenY
                        if (screenY < rightCursorDragTopY) rightCursorDragTopY = screenY
                    }
                    val dxStart = screenX - rightCursorDragStartX
                    val dxEnd = screenX - rightCursorDragEndX
                    val dyUp = screenY - rightCursorDragEndY
                    val dyDown = screenY - rightCursorDragTopY

                    if (dxStart < -threshold && dxStart >= -cancelThreshold && abs(screenY - rightCursorDragStartY) <= cancelYThreshold) {
                        if (!isLineStartAnnounced && !isLineEndAnnounced && !isLineUpAnnounced && !isLineDownAnnounced) {
                            isLineStartAnnounced = true
                            announceForAccessibility("行頭")
                            android.widget.Toast.makeText(context, "行頭", android.widget.Toast.LENGTH_SHORT).show()
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else if (dxEnd > threshold && dxEnd <= cancelThreshold && abs(screenY - rightCursorDragStartY) <= cancelYThreshold) {
                        if (!isLineStartAnnounced && !isLineEndAnnounced && !isLineUpAnnounced && !isLineDownAnnounced) {
                            isLineEndAnnounced = true
                            announceForAccessibility("行末")
                            android.widget.Toast.makeText(context, "行末", android.widget.Toast.LENGTH_SHORT).show()
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else if (dyUp < -threshold && dyUp >= -cancelThreshold && abs(screenX - rightCursorDragStartX) <= cancelXThreshold) {
                        if (!isLineStartAnnounced && !isLineEndAnnounced && !isLineUpAnnounced && !isLineDownAnnounced) {
                            isLineUpAnnounced = true
                            announceForAccessibility("上カーソル")
                            android.widget.Toast.makeText(context, "上カーソル", android.widget.Toast.LENGTH_SHORT).show()
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else if (dyDown > threshold && dyDown <= cancelThreshold && abs(screenX - rightCursorDragStartX) <= cancelXThreshold) {
                        if (!isLineStartAnnounced && !isLineEndAnnounced && !isLineUpAnnounced && !isLineDownAnnounced) {
                            isLineDownAnnounced = true
                            announceForAccessibility("下カーソル")
                            android.widget.Toast.makeText(context, "下カーソル", android.widget.Toast.LENGTH_SHORT).show()
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else {
                        val returnedToCenter = if (isLineStartAnnounced) {
                            dxStart >= -threshold
                        } else if (isLineEndAnnounced) {
                            dxEnd <= threshold
                        } else if (isLineUpAnnounced) {
                            dyUp >= -threshold
                        } else if (isLineDownAnnounced) {
                            dyDown <= threshold
                        } else {
                            false
                        }

                        if (returnedToCenter) {
                            isLineStartAnnounced = false
                            isLineEndAnnounced = false
                            isLineUpAnnounced = false
                            isLineDownAnnounced = false

                            rightCursorDragStartX = screenX
                            rightCursorDragEndX = screenX
                            rightCursorDragStartY = screenY
                            rightCursorDragEndY = screenY
                            rightCursorDragTopY = screenY

                            val button = qwertyButtonMap.filterValues { it == QWERTYKey.QWERTYKeyCursorRight }.keys.firstOrNull()
                            button?.let { view ->
                                val textStr = (view as? TextView)?.text?.toString() ?: view.contentDescription?.toString() ?: "右移動"
                                if (accessibilityManager.isTouchExplorationEnabled) {
                                    accessibilityManager.interrupt()
                                }
                                announceForAccessibility(textStr)
                                android.widget.Toast.makeText(context, textStr, android.widget.Toast.LENGTH_SHORT).show()
                                performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                            }
                        } else {
                            val shouldCancel = if (isLineStartAnnounced) {
                                (dxStart < -cancelThreshold) || (abs(screenY - rightCursorDragStartY) > cancelYThreshold)
                            } else if (isLineEndAnnounced) {
                                (dxEnd > cancelThreshold) || (abs(screenY - rightCursorDragStartY) > cancelYThreshold)
                            } else if (isLineUpAnnounced) {
                                (dyUp < -cancelThreshold) || (abs(screenX - rightCursorDragStartX) > cancelXThreshold)
                            } else if (isLineDownAnnounced) {
                                (dyDown > cancelThreshold) || (abs(screenX - rightCursorDragStartX) > cancelXThreshold)
                            } else {
                                (dxStart < -cancelThreshold) || (dxEnd > cancelThreshold) || (dyUp < -cancelThreshold) || (dyDown > cancelThreshold) ||
                                (abs(screenY - rightCursorDragStartY) > cancelYThreshold && abs(screenX - rightCursorDragStartX) > cancelXThreshold)
                            }
                            if (shouldCancel) {
                                isLineStartAnnounced = false
                                isLineEndAnnounced = false
                                isLineUpAnnounced = false
                                isLineDownAnnounced = false
                                isDraggingRightCursor = false
                            }
                        }
                    }
                }

                if (isDraggingLeftCursor) {
                    if (!isLeftLineStartAnnounced && !isLeftLineEndAnnounced && !isLeftLineUpAnnounced && !isLeftLineDownAnnounced) {
                        if (screenX > leftCursorDragStartX) leftCursorDragStartX = screenX
                        if (screenX < leftCursorDragEndX) leftCursorDragEndX = screenX
                        if (screenY > leftCursorDragEndY) leftCursorDragEndY = screenY
                        if (screenY < leftCursorDragTopY) leftCursorDragTopY = screenY
                    }
                    val dxStart = screenX - leftCursorDragStartX
                    val dxEnd = screenX - leftCursorDragEndX
                    val dyUp = screenY - leftCursorDragEndY
                    val dyDown = screenY - leftCursorDragTopY

                    if (dxStart < -threshold && dxStart >= -cancelThreshold && abs(screenY - leftCursorDragStartY) <= cancelYThreshold) {
                        if (!isLeftLineStartAnnounced && !isLeftLineEndAnnounced && !isLeftLineUpAnnounced && !isLeftLineDownAnnounced) {
                            isLeftLineStartAnnounced = true
                            announceForAccessibility("行頭")
                            android.widget.Toast.makeText(context, "行頭", android.widget.Toast.LENGTH_SHORT).show()
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else if (dxEnd > threshold && dxEnd <= cancelThreshold && abs(screenY - leftCursorDragStartY) <= cancelYThreshold) {
                        if (!isLeftLineStartAnnounced && !isLeftLineEndAnnounced && !isLeftLineUpAnnounced && !isLeftLineDownAnnounced) {
                            isLeftLineEndAnnounced = true
                            announceForAccessibility("行末")
                            android.widget.Toast.makeText(context, "行末", android.widget.Toast.LENGTH_SHORT).show()
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else if (dyUp < -threshold && dyUp >= -cancelThreshold && abs(screenX - leftCursorDragStartX) <= cancelXThreshold) {
                        if (!isLeftLineStartAnnounced && !isLeftLineEndAnnounced && !isLeftLineUpAnnounced && !isLeftLineDownAnnounced) {
                            isLeftLineUpAnnounced = true
                            announceForAccessibility("上カーソル")
                            android.widget.Toast.makeText(context, "上カーソル", android.widget.Toast.LENGTH_SHORT).show()
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else if (dyDown > threshold && dyDown <= cancelThreshold && abs(screenX - leftCursorDragStartX) <= cancelXThreshold) {
                        if (!isLeftLineStartAnnounced && !isLeftLineEndAnnounced && !isLeftLineUpAnnounced && !isLeftLineDownAnnounced) {
                            isLeftLineDownAnnounced = true
                            announceForAccessibility("下カーソル")
                            android.widget.Toast.makeText(context, "下カーソル", android.widget.Toast.LENGTH_SHORT).show()
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else {
                                                val returnedToCenter = if (isLeftLineStartAnnounced) {
                            dxStart >= -threshold
                        } else if (isLeftLineEndAnnounced) {
                            dxEnd <= threshold
                        } else if (isLeftLineUpAnnounced) {
                            dyUp >= -threshold
                        } else if (isLeftLineDownAnnounced) {
                            dyDown <= threshold
                        } else {
                            false
                        }

                        if (returnedToCenter) {
                            isLeftLineStartAnnounced = false
                            isLeftLineEndAnnounced = false
                            isLeftLineUpAnnounced = false
                            isLeftLineDownAnnounced = false

                            leftCursorDragStartX = screenX
                            leftCursorDragEndX = screenX
                            leftCursorDragStartY = screenY
                            leftCursorDragEndY = screenY
                            leftCursorDragTopY = screenY

                            val button = qwertyButtonMap.filterValues { it == QWERTYKey.QWERTYKeyCursorLeft }.keys.firstOrNull()
                            button?.let { view ->
                                val textStr = (view as? TextView)?.text?.toString() ?: view.contentDescription?.toString() ?: "左移動"
                                if (accessibilityManager.isTouchExplorationEnabled) {
                                    accessibilityManager.interrupt()
                                }
                                announceForAccessibility(textStr)
                                android.widget.Toast.makeText(context, textStr, android.widget.Toast.LENGTH_SHORT).show()
                                performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                            }
                        } else {
                            val shouldCancel = if (isLeftLineStartAnnounced) {
                                (dxStart < -cancelThreshold) || (abs(screenY - leftCursorDragStartY) > cancelYThreshold)
                            } else if (isLeftLineEndAnnounced) {
                                (dxEnd > cancelThreshold) || (abs(screenY - leftCursorDragStartY) > cancelYThreshold)
                            } else if (isLeftLineUpAnnounced) {
                                (dyUp < -cancelThreshold) || (abs(screenX - leftCursorDragStartX) > cancelXThreshold)
                            } else if (isLeftLineDownAnnounced) {
                                (dyDown > cancelThreshold) || (abs(screenX - leftCursorDragStartX) > cancelXThreshold)
                            } else {
                                (dxStart < -cancelThreshold) || (dxEnd > cancelThreshold) || (dyUp < -cancelThreshold) || (dyDown > cancelThreshold) ||
                                (abs(screenY - leftCursorDragStartY) > cancelYThreshold && abs(screenX - leftCursorDragStartX) > cancelXThreshold)
                            }
                            if (shouldCancel) {
                                isLeftLineStartAnnounced = false
                                isLeftLineEndAnnounced = false
                                isLeftLineUpAnnounced = false
                                isLeftLineDownAnnounced = false
                                isDraggingLeftCursor = false
                            }
                        }
                    }
                }

                if (isDraggingDeleteKey) {
                    if (!isDeleteLeftAnnounced && !isDeleteRightAnnounced) {
                        if (screenX < deleteKeyDragEndX) deleteKeyDragEndX = screenX
                    }
                    val dxStart = screenX - deleteKeyDragStartX

                    if (dxStart < -threshold && dxStart >= -cancelThreshold && abs(screenY - deleteKeyDragStartY) <= cancelYThreshold) {
                        if (!isDeleteLeftAnnounced && !isDeleteRightAnnounced) {
                            isDeleteLeftAnnounced = true
                            val annText = "一括削除"
                            announceForAccessibility(annText)
                            android.widget.Toast.makeText(context, annText, android.widget.Toast.LENGTH_SHORT).show()
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else if (dxStart > threshold && dxStart <= cancelThreshold && abs(screenY - deleteKeyDragStartY) <= cancelYThreshold) {
                        if (!isDeleteRightAnnounced && !isDeleteLeftAnnounced) {
                            isDeleteRightAnnounced = true
                            val annText = "行末まで削除"
                            announceForAccessibility(annText)
                            android.widget.Toast.makeText(context, annText, android.widget.Toast.LENGTH_SHORT).show()
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else {
                        val returnedToCenter = if (isDeleteLeftAnnounced) {
                            dxStart >= -threshold
                        } else if (isDeleteRightAnnounced) {
                            dxStart <= threshold
                        } else {
                            false
                        }

                        if (returnedToCenter) {
                            isDeleteLeftAnnounced = false
                            isDeleteRightAnnounced = false

                            deleteKeyDragStartX = screenX
                            deleteKeyDragEndX = screenX
                            deleteKeyDragStartY = screenY
                            deleteKeyDragEndY = screenY
                            deleteKeyDragTopY = screenY

                            val button = qwertyButtonMap.filterValues { it == QWERTYKey.QWERTYKeyDelete }.keys.firstOrNull()
                            button?.let { view ->
                                val textStr = (view as? TextView)?.text?.toString() ?: view.contentDescription?.toString() ?: "削除"
                                if (accessibilityManager.isTouchExplorationEnabled) {
                                    accessibilityManager.interrupt()
                                }
                                announceForAccessibility(textStr)
                                android.widget.Toast.makeText(context, textStr, android.widget.Toast.LENGTH_SHORT).show()
                                performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                            }
                        } else {
                            val shouldCancel = if (isDeleteLeftAnnounced) {
                                (dxStart < -cancelThreshold) || (abs(screenY - deleteKeyDragStartY) > cancelYThreshold)
                            } else if (isDeleteRightAnnounced) {
                                (dxStart > cancelThreshold) || (abs(screenY - deleteKeyDragStartY) > cancelYThreshold)
                            } else {
                                (dxStart < -cancelThreshold) || (dxStart > cancelThreshold) || (abs(screenY - deleteKeyDragStartY) > cancelYThreshold)
                            }
                            if (shouldCancel) {
                                isDeleteLeftAnnounced = false
                                isDeleteRightAnnounced = false
                                isDraggingDeleteKey = false
                            }
                        }
                    }
                }

                if (isDraggingSpaceKey) {
                    val dyStart = screenY - spaceKeyDragStartY
                    val dxStart = screenX - spaceKeyDragStartX
                    val dragUpThreshold = -35f
                    val dragRightThreshold = 35f

                    if (dyStart > threshold && dyStart <= cancelThreshold && abs(screenX - spaceKeyDragStartX) <= cancelXThreshold) {
                        if (!isSpaceDownAnnounced && !isSpaceUpAnnounced && !isSpaceRightAnnounced) {
                            isSpaceDownAnnounced = true
                            val annText = "予測変換"
                            announceForAccessibility(annText)
                            android.widget.Toast.makeText(context, annText, android.widget.Toast.LENGTH_SHORT).show()
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else if (dyStart < dragUpThreshold && dyStart >= -cancelThreshold && abs(screenX - spaceKeyDragStartX) <= cancelXThreshold) {
                        if (!isSpaceDownAnnounced && !isSpaceUpAnnounced && !isSpaceRightAnnounced) {
                            isSpaceUpAnnounced = true
                            val annText = if (romajiModeState.value) "カタカナ変換" else "全角英語変換"
                            announceForAccessibility(annText)
                            android.widget.Toast.makeText(context, annText, android.widget.Toast.LENGTH_SHORT).show()
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else if (romajiModeState.value && dxStart > dragRightThreshold && dxStart <= cancelThreshold && abs(screenY - spaceKeyDragStartY) <= cancelXThreshold) {
                        if (!isSpaceDownAnnounced && !isSpaceUpAnnounced && !isSpaceRightAnnounced) {
                            isSpaceRightAnnounced = true
                            val annText = "半角カタカナ"
                            announceForAccessibility(annText)
                            android.widget.Toast.makeText(context, annText, android.widget.Toast.LENGTH_SHORT).show()
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else {
                        val returnedToCenter = when {
                            isSpaceDownAnnounced -> dyStart <= threshold
                            isSpaceUpAnnounced -> dyStart >= dragUpThreshold
                            isSpaceRightAnnounced -> dxStart <= dragRightThreshold
                            else -> false
                        }

                        if (returnedToCenter) {
                            isSpaceDownAnnounced = false
                            isSpaceUpAnnounced = false
                            isSpaceRightAnnounced = false

                            spaceKeyDragStartX = screenX
                            spaceKeyDragEndX = screenX
                            spaceKeyDragStartY = screenY
                            spaceKeyDragEndY = screenY

                            val button = qwertyButtonMap.filterValues { it == QWERTYKey.QWERTYKeySpace }.keys.firstOrNull()
                            button?.let { view ->
                                val textStr = (view as? TextView)?.text?.toString() ?: view.contentDescription?.toString() ?: "スペース"
                                if (accessibilityManager.isTouchExplorationEnabled) {
                                    accessibilityManager.interrupt()
                                }
                                announceForAccessibility(textStr)
                                android.widget.Toast.makeText(context, textStr, android.widget.Toast.LENGTH_SHORT).show()
                                performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                            }
                        } else {
                            val shouldCancel = when {
                                isSpaceDownAnnounced -> (dyStart > cancelThreshold) || (abs(screenX - spaceKeyDragStartX) > cancelXThreshold)
                                isSpaceUpAnnounced -> (dyStart < -cancelThreshold) || (abs(screenX - spaceKeyDragStartX) > cancelXThreshold)
                                isSpaceRightAnnounced -> (dxStart > cancelThreshold) || (abs(screenY - spaceKeyDragStartY) > cancelXThreshold)
                                else -> {
                                    (dyStart > cancelThreshold) || (dyStart < -cancelThreshold) || (dxStart > cancelThreshold) || (abs(screenX - spaceKeyDragStartX) > cancelXThreshold && dyStart > threshold) || (abs(screenX - spaceKeyDragStartX) > cancelXThreshold && dyStart < dragUpThreshold) || (abs(screenY - spaceKeyDragStartY) > cancelXThreshold && dxStart > dragRightThreshold)
                                }
                            }
                            if (shouldCancel) {
                                isSpaceDownAnnounced = false
                                isSpaceUpAnnounced = false
                                isSpaceRightAnnounced = false
                                isDraggingSpaceKey = false
                            }
                        }
                    }
                }

                if (isDraggingReadAloudKey) {
                    if (!isReadAloudLeftAnnounced && !isReadAloudUpAnnounced && !isReadAloudRightAnnounced && !isReadAloudDownAnnounced) {
                        if (screenX > readAloudKeyDragStartX) readAloudKeyDragStartX = screenX
                        if (screenX < readAloudKeyDragEndX) readAloudKeyDragEndX = screenX
                        if (screenY > readAloudKeyDragEndY) readAloudKeyDragEndY = screenY
                        if (screenY < readAloudKeyDragTopY) readAloudKeyDragTopY = screenY
                    }
                    val dxStart = screenX - readAloudKeyDragStartX
                    val dxEnd = screenX - readAloudKeyDragEndX
                    val dyUp = screenY - readAloudKeyDragEndY
                    val dyDown = screenY - readAloudKeyDragTopY

                    if (dxStart < -threshold && dxStart >= -cancelThreshold && abs(screenY - readAloudKeyDragStartY) <= cancelYThreshold) {
                        if (!isReadAloudLeftAnnounced && !isReadAloudUpAnnounced && !isReadAloudRightAnnounced && !isReadAloudDownAnnounced) {
                            isReadAloudLeftAnnounced = true
                            val annText = "詳細読み上げ"
                            announceForAccessibility(annText)
                            android.widget.Toast.makeText(context, annText, android.widget.Toast.LENGTH_SHORT).show()
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else if (dxEnd > threshold && dxEnd <= cancelThreshold && abs(screenY - readAloudKeyDragStartY) <= cancelYThreshold) {
                        if (!isReadAloudLeftAnnounced && !isReadAloudUpAnnounced && !isReadAloudRightAnnounced && !isReadAloudDownAnnounced) {
                            isReadAloudRightAnnounced = true
                            val annText = "文末まで読み上げ"
                            announceForAccessibility(annText)
                            android.widget.Toast.makeText(context, annText, android.widget.Toast.LENGTH_SHORT).show()
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else if (dyUp < -threshold && dyUp >= -cancelThreshold && abs(screenX - readAloudKeyDragStartX) <= cancelXThreshold) {
                        if (!isReadAloudLeftAnnounced && !isReadAloudUpAnnounced && !isReadAloudRightAnnounced && !isReadAloudDownAnnounced) {
                            isReadAloudUpAnnounced = true
                            val annText = "文頭から読み上げ"
                            announceForAccessibility(annText)
                            android.widget.Toast.makeText(context, annText, android.widget.Toast.LENGTH_SHORT).show()
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else if (dyDown > threshold && dyDown <= cancelThreshold && abs(screenX - readAloudKeyDragStartX) <= cancelXThreshold) {
                        if (!isReadAloudLeftAnnounced && !isReadAloudUpAnnounced && !isReadAloudRightAnnounced && !isReadAloudDownAnnounced) {
                            isReadAloudDownAnnounced = true
                            val annText = "カーソル位置"
                            announceForAccessibility(annText)
                            android.widget.Toast.makeText(context, annText, android.widget.Toast.LENGTH_SHORT).show()
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else {
                        val returnedToCenter = if (isReadAloudLeftAnnounced) {
                            dxStart >= -threshold
                        } else if (isReadAloudRightAnnounced) {
                            dxEnd <= threshold
                        } else if (isReadAloudUpAnnounced) {
                            dyUp >= -threshold
                        } else if (isReadAloudDownAnnounced) {
                            dyDown <= threshold
                        } else {
                            false
                        }

                        if (returnedToCenter) {
                            isReadAloudLeftAnnounced = false
                            isReadAloudUpAnnounced = false
                            isReadAloudRightAnnounced = false
                            isReadAloudDownAnnounced = false

                            readAloudKeyDragStartX = screenX
                            readAloudKeyDragEndX = screenX
                            readAloudKeyDragStartY = screenY
                            readAloudKeyDragEndY = screenY
                            readAloudKeyDragTopY = screenY

                            val button = qwertyButtonMap.filterValues { it == QWERTYKey.QWERTYKeyReadAloud }.keys.firstOrNull()
                            button?.let { view ->
                                val textStr = (view as? TextView)?.text?.toString() ?: view.contentDescription?.toString() ?: "読み上げ"
                                if (accessibilityManager.isTouchExplorationEnabled) {
                                    accessibilityManager.interrupt()
                                }
                                announceForAccessibility(textStr)
                                android.widget.Toast.makeText(context, textStr, android.widget.Toast.LENGTH_SHORT).show()
                                performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                            }
                        } else {
                            val shouldCancel = if (isReadAloudLeftAnnounced) {
                                (dxStart < -cancelThreshold) || (abs(screenY - readAloudKeyDragStartY) > cancelYThreshold)
                            } else if (isReadAloudRightAnnounced) {
                                (dxEnd > cancelThreshold) || (abs(screenY - readAloudKeyDragStartY) > cancelYThreshold)
                            } else if (isReadAloudUpAnnounced) {
                                (dyUp < -cancelThreshold) || (abs(screenX - readAloudKeyDragStartX) > cancelXThreshold)
                            } else if (isReadAloudDownAnnounced) {
                                (dyDown > cancelThreshold) || (abs(screenX - readAloudKeyDragStartX) > cancelXThreshold)
                            } else {
                                (dxStart < -cancelThreshold) || (dxEnd > cancelThreshold) || (dyUp < -cancelThreshold) || (dyDown > cancelThreshold) ||
                                (abs(screenY - readAloudKeyDragStartY) > cancelYThreshold && abs(screenX - readAloudKeyDragStartX) > cancelXThreshold)
                            }
                            if (shouldCancel) {
                                isReadAloudLeftAnnounced = false
                                isReadAloudUpAnnounced = false
                                isReadAloudRightAnnounced = false
                                isReadAloudDownAnnounced = false
                                isDraggingReadAloudKey = false
                            }
                        }
                    }
                }

                if (target != currentTargetView) {
                    currentTargetView = target
                    if (target != null) {
                        target.let { view ->
                            if (accessibilityManager.isTouchExplorationEnabled) {
                                view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                            }
                            qwertyButtonMap[view]?.let { key ->
                                qwertyKeyListener?.onPressedQWERTYKey(key)
                            }
                            announceKey(view)
                        }
                    }
                }
            }

            MotionEvent.ACTION_UP -> {
                if (isPassthroughDispatch) {
                    announceTextRunnable?.let { removeCallbacks(it) }
                    if (isExploringUpperArea) {
                        onUpperAreaExploreFinish?.invoke()
                        isExploringUpperArea = false
                        hasSplitTapInputOccurred = false
                        resetDragVariables()
                        currentTargetView = null
                        return true
                    }
                }
                var handledGesture = false
                var gestureChar: Char? = null

                val activeKey = currentTargetView?.let { qwertyButtonMap[it] }

                if (activeKey != null) {
                    // 1) Check Drag and Hold confirmation
                    when (activeKey) {
                        QWERTYKey.QWERTYKeyCursorRight -> {
                            if (isDraggingRightCursor) {
                                isDraggingRightCursor = false
                                if (isLineStartAnnounced) {
                                    gestureChar = '\u0001'
                                    handledGesture = true
                                } else if (isLineEndAnnounced) {
                                    gestureChar = '\u0002'
                                    handledGesture = true
                                } else if (isLineUpAnnounced) {
                                    gestureChar = '\u0003'
                                    handledGesture = true
                                } else if (isLineDownAnnounced) {
                                    gestureChar = '\u0004'
                                    handledGesture = true
                                }
                            }
                        }
                        QWERTYKey.QWERTYKeyCursorLeft -> {
                            if (isDraggingLeftCursor) {
                                isDraggingLeftCursor = false
                                if (isLeftLineStartAnnounced) {
                                    gestureChar = '\u0001'
                                    handledGesture = true
                                } else if (isLeftLineEndAnnounced) {
                                    gestureChar = '\u0002'
                                    handledGesture = true
                                } else if (isLeftLineUpAnnounced) {
                                    gestureChar = '\u0003'
                                    handledGesture = true
                                } else if (isLeftLineDownAnnounced) {
                                    gestureChar = '\u0004'
                                    handledGesture = true
                                }
                            }
                        }
                        QWERTYKey.QWERTYKeyDelete -> {
                            if (isDraggingDeleteKey) {
                                isDraggingDeleteKey = false
                                if (isDeleteLeftAnnounced) {
                                    gestureChar = '\u0005'
                                    handledGesture = true
                                } else if (isDeleteRightAnnounced) {
                                    gestureChar = '\u0007'
                                    handledGesture = true
                                }
                            }
                        }
                        QWERTYKey.QWERTYKeySpace -> {
                            if (isDraggingSpaceKey) {
                                isDraggingSpaceKey = false
                                when {
                                    isSpaceDownAnnounced -> {
                                        gestureChar = '\u0014'
                                        handledGesture = true
                                    }
                                    isSpaceUpAnnounced -> {
                                        gestureChar = '\u0015'
                                        handledGesture = true
                                    }
                                    isSpaceRightAnnounced -> {
                                        gestureChar = '\u0016'
                                        handledGesture = true
                                    }
                                }
                                isSpaceDownAnnounced = false
                                isSpaceUpAnnounced = false
                                isSpaceRightAnnounced = false
                            }
                        }
                        QWERTYKey.QWERTYKeyReadAloud -> {
                            if (isDraggingReadAloudKey) {
                                isDraggingReadAloudKey = false
                                if (isReadAloudLeftAnnounced) {
                                    gestureChar = '\u0011'
                                    handledGesture = true
                                } else if (isReadAloudUpAnnounced) {
                                    gestureChar = '\u0012'
                                    handledGesture = true
                                } else if (isReadAloudRightAnnounced) {
                                    gestureChar = '\u0013'
                                    handledGesture = true
                                } else if (isReadAloudDownAnnounced) {
                                    gestureChar = '\u0017'
                                    handledGesture = true
                                }
                            }
                        }
                        else -> {}
                    }

                    // 2) Fast flick fallback if drag gesture wasn't already confirmed
                    if (!handledGesture) {
                        val fastFlickChar = getFastFlickChar(event, activeKey)
                        if (fastFlickChar != null) {
                            gestureChar = fastFlickChar
                            handledGesture = true
                        }
                    }
                }

                // Reset drag states
                resetDragVariables()

                val suppressPlainTapOnLift = isPassthroughDispatch && hasSplitTapInputOccurred
                hasSplitTapInputOccurred = false

                if (accessibilityManager.isTouchExplorationEnabled) {
                    currentTargetView?.let { view ->
                        qwertyButtonMap[view]?.let { key ->
                            if (handledGesture) {
                                qwertyKeyListener?.onReleasedQWERTYKey(key, gestureChar, null)
                            } else if (!suppressPlainTapOnLift) {
                                performKeyInput(view, key)
                            }
                            Unit
                        }
                    }
                } else {
                    target?.let { view ->
                        qwertyButtonMap[view]?.let { key ->
                            if (handledGesture) {
                                qwertyKeyListener?.onReleasedQWERTYKey(key, gestureChar, null)
                            } else {
                                performKeyInput(view, key)
                            }
                        }
                    }
                }
                isCalledFromHoverEvent = false
                currentTargetView = null
            }

            MotionEvent.ACTION_CANCEL -> {
                resetDragVariables()
                isCalledFromHoverEvent = false
                currentTargetView = null
            }
        }
        } finally {
            if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
                velocityTracker?.recycle()
                velocityTracker = null
            }
        }
        return true
    }

    override fun announceForAccessibility(text: CharSequence?) {
        if (text == null) return
        if (isPassthroughActive()) {
            if (accessibilityManager.isEnabled) {
                announceTextRunnable?.let { removeCallbacks(it) }
                val runnable = Runnable {
                    try {
                        if (!isAttachedToWindow || !isShown) return@Runnable
                        try {
                            accessibilityManager.interrupt()
                        } catch (e: Exception) {
                            Log.e("QWERTYKeyboardView", "Failed to interrupt TalkBack", e)
                        }
                        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_ANNOUNCEMENT)
                        event.text.add(text)
                        event.packageName = context.packageName
                        event.className = javaClass.name
                        event.isEnabled = true
                        sendAccessibilityEventUnchecked(event)
                    } catch (e: Exception) {
                        Log.e("QWERTYKeyboardView", "Failed to send accessibility announcement", e)
                    }
                }
                announceTextRunnable = runnable
                postDelayed(runnable, 10)
            }
            return
        }
        super.announceForAccessibility(text)
    }

    private fun announceKey(view: View) {
        if (isPassthroughActive()) {
            val textStr = (view as? TextView)?.text?.toString()
            val announcement = when {
                !textStr.isNullOrEmpty() -> if (textStr.length == 1) textStr.first().toAccessibilityName() else textStr
                else -> view.contentDescription?.toString()
            } ?: return
            if (announcement.isNotEmpty()) {
                announceForAccessibility(announcement)
            }
            return
        }
        // アヤメローマ字入力モード時は、IMEService側のannounceChar（変換後文字の読み上げ）に
        // 一本化するため、ここではTYPE_VIEW_HOVER_ENTERを送らない。
        // 送ってしまうとTalkBackが"a"を読み上げ、"あ"との衝突が発生する。
        if (isAyameMode && romajiModeState.value) return

        val textStr = (view as? TextView)?.text?.toString()
        val announcement = if (!textStr.isNullOrEmpty()) {
            textStr
        } else {
            view.contentDescription?.toString()
        } ?: return
        
        if (announcement.isNotEmpty()) {
            // TalkBackのフォーカス移動を維持
            view.sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_VIEW_HOVER_ENTER)
        }
    }

    private fun resetDragVariables() {
        isDraggingRightCursor = false
        isLineStartAnnounced = false
        isLineEndAnnounced = false
        isLineUpAnnounced = false
        isLineDownAnnounced = false
        touchSlideInEntryTime = 0L

        isDraggingLeftCursor = false
        isLeftLineStartAnnounced = false
        isLeftLineEndAnnounced = false
        isLeftLineUpAnnounced = false
        isLeftLineDownAnnounced = false
        leftTouchSlideInEntryTime = 0L

        isDraggingDeleteKey = false
        isDeleteLeftAnnounced = false
        isDeleteRightAnnounced = false
        deleteTouchSlideInEntryTime = 0L

        isDraggingSpaceKey = false
        isSpaceDownAnnounced = false
        isSpaceUpAnnounced = false
        isSpaceRightAnnounced = false
        spaceTouchSlideInEntryTime = 0L

        isDraggingReadAloudKey = false
        isReadAloudLeftAnnounced = false
        isReadAloudUpAnnounced = false
        isReadAloudRightAnnounced = false
        isReadAloudDownAnnounced = false
        readAloudTouchSlideInEntryTime = 0L
    }

    private fun getKeyCenter(key: QWERTYKey, useRaw: Boolean): Pair<Float, Float>? {
        val button = qwertyButtonMap.filterValues { it == key }.keys.firstOrNull() ?: return null
        return if (useRaw) {
            val location = IntArray(2)
            button.getLocationOnScreen(location)
            val cx = location[0] + button.width / 2f
            val cy = location[1] + button.height / 2f
            cx to cy
        } else {
            val cx = button.x + button.width / 2f
            val cy = button.y + button.height / 2f
            cx to cy
        }
    }

    private fun getFastFlickChar(event: MotionEvent, key: QWERTYKey): Char? {
        var useRaw = true
        val screenX = if (isPassthroughDispatch) {
            passthroughOverrideScreenX
        } else {
            try {
                event.rawX
            } catch (e: Exception) {
                useRaw = false
                event.x
            }
        }
        val screenY = if (isPassthroughDispatch) {
            passthroughOverrideScreenY
        } else {
            try {
                event.rawY
            } catch (e: Exception) {
                useRaw = false
                event.y
            }
        }

        val dX1 = screenX - pressedKeyInitialX
        val dY1 = screenY - pressedKeyInitialY

        val keyCenter = getKeyCenter(key, useRaw)
        val dX2 = if (keyCenter != null) screenX - keyCenter.first else dX1
        val dY2 = if (keyCenter != null) screenY - keyCenter.second else dY1

        val distanceX = if (abs(dX1) > abs(dX2)) dX1 else dX2
        val distanceY = if (abs(dY1) > abs(dY2)) dY1 else dY2

        val buttonView = qwertyButtonMap.entries.find { it.value == key }?.key
        val threshold = if (buttonView != null) {
            val keyWidth = buttonView.width.toFloat()
            val keyHeight = buttonView.height.toFloat()
            if (keyWidth > 0f && keyHeight > 0f) {
                kotlin.math.min(keyWidth / 6f, keyHeight / 6f)
            } else {
                35f
            }
        } else {
            35f
        }
        val cancelThreshold = 60f

        var isFastX = true
        var isFastY = true
        if (isVelocityFilterEnabled) {
            velocityTracker?.computeCurrentVelocity(1000)
            val xVel = velocityTracker?.xVelocity ?: 0f
            val yVel = velocityTracker?.yVelocity ?: 0f
            val density = context.resources.displayMetrics.density
            val swipeThreshold = 500f * density
            isFastX = abs(xVel) > swipeThreshold
            isFastY = abs(yVel) > swipeThreshold
        }

        return when (key) {
            QWERTYKey.QWERTYKeyCursorRight, QWERTYKey.QWERTYKeyCursorLeft -> {
                if (abs(distanceY) <= cancelThreshold && isFastX) {
                    if (distanceX < -threshold) '\u0001'
                    else if (distanceX > threshold) '\u0002'
                    else null
                } else if (abs(distanceX) <= cancelThreshold && isFastY) {
                    if (distanceY < -threshold) '\u0003'
                    else if (distanceY > threshold && abs(distanceX) < abs(distanceY) / 2f) '\u0004'
                    else null
                } else null
            }
            QWERTYKey.QWERTYKeyDelete -> {
                if (abs(distanceY) <= cancelThreshold && isFastX) {
                    if (distanceX < -threshold) '\u0005'
                    else if (distanceX > threshold) '\u0007'
                    else null
                } else null
            }
            QWERTYKey.QWERTYKeySpace -> {
                if (abs(distanceX) <= cancelThreshold && distanceY > threshold && isFastY && abs(distanceX) < abs(distanceY) / 2f) {
                    '\u0014'
                } else null
            }
            QWERTYKey.QWERTYKeyReadAloud -> {
                if (abs(distanceY) <= cancelThreshold && isFastX) {
                    if (distanceX < -threshold) '\u0011'
                    else if (distanceX > threshold) '\u0013'
                    else null
                } else if (abs(distanceX) <= cancelThreshold && isFastY) {
                    if (distanceY < -threshold) '\u0012'
                    else if (distanceY > threshold && abs(distanceX) < abs(distanceY) / 2f) '\u0017'
                    else null
                } else null
            }
            else -> null
        }
    }

    private fun findChildViewAt(x: Int, y: Int): View? {
        if (cachedKeyRects == null || width != lastWidth || height != lastHeight) {
            lastWidth = width
            lastHeight = height
            cachedKeyRects = qwertyButtonMap.keys.filter { it.isVisible }.map { child ->
                val rect = Rect()
                child.getHitRect(rect)
                rect to child
            }
        }

        // 1) 最初に、完全に矩形内に指があるかチェック（従来通りの厳格判定）
        cachedKeyRects?.forEach { (rect, child) ->
            if (rect.contains(x, y)) {
                return child
            }
        }

        // 2) TalkBackでのなぞり操作中の場合のみ、最も近いキーを探索（テンキー同等の近接アルゴリズム）
        if (accessibilityManager.isTouchExplorationEnabled && (isCalledFromHoverEvent || isPassthroughDispatch)) {
            val nearest = cachedKeyRects?.minByOrNull { (rect, _) ->
                val cx = (rect.left + rect.right) / 2
                val cy = (rect.top + rect.bottom) / 2
                val dx = x - cx
                val dy = y - cy
                (dx * dx + dy * dy)
            }?.second
            return nearest
        }

        return null
    }
}
