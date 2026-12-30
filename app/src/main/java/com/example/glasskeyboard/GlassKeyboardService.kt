package com.example.glasskeyboard

import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.math.abs

class GlassKeyboardService : InputMethodService() {

    private enum class KeyboardMode { ALPHA, SYMBOLS_1, SYMBOLS_2 }
    private enum class KeySoundType { LETTER, DELETE, MODIFIER }

    private var mode = KeyboardMode.ALPHA
    private var isShifted = false
    private var isCapsLock = false
    private var isEmojiOpen = false
    private var selectedEmojiTab = 1
    private var lastShiftTapTime = 0L
    private var lastSpaceTapTime = 0L

    private lateinit var rootView: View
    private lateinit var suggestionBar: FrameLayout
    private lateinit var suggestionsRow: LinearLayout
    private lateinit var clipboardPill: LinearLayout
    private lateinit var clipboardPillText: TextView

    private lateinit var mainKeysContainer: View
    private lateinit var emojiDrawerContainer: View
    private lateinit var row1: LinearLayout
    private lateinit var row2: LinearLayout
    private lateinit var row3Container: LinearLayout
    private lateinit var row3: LinearLayout
    private lateinit var row4Container: LinearLayout
    private lateinit var bottomUtilityBar: RelativeLayout

    private lateinit var btnShiftContainer: FrameLayout
    private lateinit var btnBackspace: ImageButton
    private lateinit var btnSymbols: TextView
    private lateinit var btnSpace: FrameLayout
    private lateinit var btnReturn: ImageButton
    private lateinit var btnEmojiBackAbc: TextView
    private lateinit var btnEmojiBackspace: ImageButton
    private lateinit var imgShift: ImageView
    private lateinit var txtShiftSymbol: TextView
    private lateinit var sugViews: List<TextView>
    private lateinit var emojiGrid: GridView
    private lateinit var emojiCategoryTabs: LinearLayout

    private lateinit var predictor: WordPredictor
    private var soundPool: SoundPool? = null
    private var soundClickId = 0
    private var soundDeleteId = 0
    private var soundModifierId = 0
    private var vibrator: Vibrator? = null

    private var clipboardManager: ClipboardManager? = null
    private var activeClipText: String? = null
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        mainHandler.post { checkClipboardAndUpdatePill() }
    }

    private lateinit var popupWindow: PopupWindow
    private lateinit var popupText: TextView

    private val letterKeys = mutableListOf<TextView>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var hidePopupRunnable: Runnable? = null
    private var suggestRunnable: Runnable? = null
    private var lastNavBottomInset = 0

    private var deleteTicks = 0
    private val deleteRunnable = object : Runnable {
        override fun run() {
            deleteTicks++
            if (deleteTicks > 18) {
                deletePreviousWord()
                mainHandler.postDelayed(this, 75L)
            } else {
                deleteOneChar()
                mainHandler.postDelayed(this, 35L)
            }
        }
    }

    private val alphaRows = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("z", "x", "c", "v", "b", "n", "m")
    )

    private val symbolRows1 = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("-", "/", ":", ";", "(", ")", "$", "&", "@"),
        listOf(".", ",", "?", "!", "'", "\"", "#")
    )

    private val symbolRows2 = listOf(
        listOf("[", "]", "{", "}", "#", "%", "^", "*", "+", "="),
        listOf("_", "\\", "|", "~", "<", ">", "€", "£", "₹"),
        listOf(".", ",", "?", "!", "'", "`", "°")
    )

    override fun onEvaluateFullscreenMode(): Boolean = false

    @SuppressLint("ClickableViewAccessibility", "InflateParams")
    override fun onCreateInputView(): View {
        predictor = WordPredictor(this)
        initAudioAndHaptics()
        initClipboardWatcher()

        rootView = layoutInflater.inflate(R.layout.keyboard_view, null)

        suggestionBar = rootView.findViewById(R.id.suggestionBar)
        suggestionsRow = rootView.findViewById(R.id.suggestionsRow)
        clipboardPill = rootView.findViewById(R.id.clipboardPill)
        clipboardPillText = rootView.findViewById(R.id.clipboardPillText)

        mainKeysContainer = rootView.findViewById(R.id.mainKeysContainer)
        emojiDrawerContainer = rootView.findViewById(R.id.emojiDrawerContainer)
        row1 = rootView.findViewById(R.id.row1)
        row2 = rootView.findViewById(R.id.row2)
        row3Container = rootView.findViewById(R.id.row3Container)
        row3 = rootView.findViewById(R.id.row3)
        row4Container = rootView.findViewById(R.id.row4Container)
        bottomUtilityBar = rootView.findViewById(R.id.bottomUtilityBar)

        btnShiftContainer = rootView.findViewById(R.id.btnShiftContainer)
        btnBackspace = rootView.findViewById(R.id.btnBackspace)
        btnSymbols = rootView.findViewById(R.id.btnSymbols)
        btnSpace = rootView.findViewById(R.id.btnSpace)
        btnReturn = rootView.findViewById(R.id.btnReturn)
        btnEmojiBackAbc = rootView.findViewById(R.id.btnEmojiBackAbc)
        btnEmojiBackspace = rootView.findViewById(R.id.btnEmojiBackspace)
        imgShift = rootView.findViewById(R.id.imgShift)
        txtShiftSymbol = rootView.findViewById(R.id.txtShiftSymbol)
        emojiGrid = rootView.findViewById(R.id.emojiGrid)
        emojiCategoryTabs = rootView.findViewById(R.id.emojiCategoryTabs)

        sugViews = listOf(
            rootView.findViewById(R.id.sug1),
            rootView.findViewById(R.id.sug2),
            rootView.findViewById(R.id.sug3)
        )

        setupEdgeToEdgeInsets()
        setupPopupBubble()
        setupClipboardPillGestures()
        buildKeyRows()
        setupSuggestionClicks()
        setupControlKeys()
        setupEmojiDrawer()

        applySizingAndAppearance()
        checkClipboardAndUpdatePill()
        updateSuggestions()
        return rootView
    }

    override fun onWindowShown() {
        super.onWindowShown()
        applySizingAndAppearance()
        checkClipboardAndUpdatePill()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (isEmojiOpen) toggleEmojiDrawer(false)
        mode = KeyboardMode.ALPHA
        btnSymbols.text = "123"
        buildKeyRows()
        applySizingAndAppearance()
        checkAutoCapitalize(info)
        checkClipboardAndUpdatePill()
        updateSuggestions()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (::rootView.isInitialized) {
            updateSuggestions()
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        dismissPopupImmediately()
        mainHandler.removeCallbacks(deleteRunnable)
        suggestRunnable?.let { mainHandler.removeCallbacks(it) }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            clipboardManager?.removePrimaryClipChangedListener(clipListener)
        } catch (_: Exception) {
        }
        try {
            soundPool?.release()
        } catch (_: Exception) {
        }
        soundPool = null
    }

    private fun initAudioAndHaptics() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(8)
            .setAudioAttributes(attrs)
            .build().apply {
                soundClickId = load(this@GlassKeyboardService, R.raw.ios_key_click, 1)
                soundDeleteId = load(this@GlassKeyboardService, R.raw.ios_key_delete, 1)
                soundModifierId = load(this@GlassKeyboardService, R.raw.ios_key_modifier, 1)
            }

        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun initClipboardWatcher() {
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        try {
            clipboardManager?.addPrimaryClipChangedListener(clipListener)
        } catch (_: Exception) {
        }
    }

    private fun checkClipboardAndUpdatePill() {
        if (!::clipboardPill.isInitialized) return
        val cm = clipboardManager ?: return
        val rawClip = try {
            val clip = cm.primaryClip
            if (clip != null && clip.itemCount > 0) {
                clip.getItemAt(0).coerceToText(this)?.toString()?.trim()
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }

        val dismissed = KeyboardPrefs.getDismissedClip(this)
        if (!rawClip.isNullOrBlank() && rawClip != dismissed) {
            activeClipText = rawClip
            clipboardPillText.text = rawClip.replace("\n", " ")
            clipboardPill.translationX = 0f
            clipboardPill.translationY = 0f
            clipboardPill.alpha = 1f
            clipboardPill.visibility = View.VISIBLE
            suggestionsRow.visibility = View.INVISIBLE
        } else {
            activeClipText = null
            clipboardPill.visibility = View.GONE
            suggestionsRow.visibility = View.VISIBLE
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupClipboardPillGestures() {
        val density = resources.displayMetrics.density
        val tapSlop = 10f * density
        val dismissX = 52f * density
        val dismissUpY = -26f * density

        var downRawX = 0f
        var downRawY = 0f
        var dragging = false

        clipboardPill.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    dragging = false
                    v.animate().cancel()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!dragging && (abs(dx) > tapSlop || abs(dy) > tapSlop)) {
                        dragging = true
                    }
                    if (dragging) {
                        if (abs(dx) >= abs(dy)) {
                            v.translationX = dx
                            v.translationY = 0f
                            v.alpha = (1f - abs(dx) / (dismissX * 1.8f)).coerceIn(0.15f, 1f)
                        } else if (dy < 0f) {
                            v.translationY = dy
                            v.translationX = 0f
                            v.alpha = (1f - abs(dy) / (abs(dismissUpY) * 1.8f)).coerceIn(0.15f, 1f)
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!dragging) {
                        // Tap pastes the copied item and keeps the pill until swiped away
                        val textToPaste = activeClipText
                        if (!textToPaste.isNullOrEmpty()) {
                            performFeedback(v, KeySoundType.MODIFIER)
                            currentInputConnection?.commitText(textToPaste, 1)
                            v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(45L).withEndAction {
                                v.animate().scaleX(1f).scaleY(1f).setDuration(60L).start()
                            }.start()
                        }
                    } else if (abs(dx) >= dismissX || dy <= dismissUpY) {
                        // Swipe dismiss!
                        performFeedback(v, KeySoundType.DELETE)
                        val targetX = if (abs(dx) >= abs(dy)) (if (dx > 0) 240f * density else -240f * density) else 0f
                        val targetY = if (abs(dx) < abs(dy)) -60f * density else 0f
                        val dismissedVal = activeClipText ?: ""
                        KeyboardPrefs.setDismissedClip(this, dismissedVal)
                        activeClipText = null
                        v.animate()
                            .translationX(targetX)
                            .translationY(targetY)
                            .alpha(0f)
                            .setDuration(95L)
                            .withEndAction {
                                v.visibility = View.GONE
                                v.translationX = 0f
                                v.translationY = 0f
                                v.alpha = 1f
                                suggestionsRow.visibility = View.VISIBLE
                                updateSuggestions()
                            }.start()
                    } else {
                        // Snap back
                        v.animate()
                            .translationX(0f)
                            .translationY(0f)
                            .alpha(1f)
                            .setDuration(90L)
                            .start()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.animate().translationX(0f).translationY(0f).alpha(1f).setDuration(80L).start()
                    true
                }
                else -> false
            }
        }
    }

    private fun setupEdgeToEdgeInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, insets ->
            lastNavBottomInset = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            applyRootPadding()
            clearParentBackgrounds(view)
            view.post { applyWindowTransparency() }
            WindowInsetsCompat.CONSUMED
        }

        rootView.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (KeyboardPrefs.isTransparencyEnabled(this)) {
                applyWindowTransparency()
            }
        }
    }

    private fun applyRootPadding() {
        val d = resources.displayMetrics.density
        rootView.setPadding(
            (5 * d).toInt(),
            (3 * d).toInt(),
            (5 * d).toInt(),
            (4 * d).toInt() + lastNavBottomInset
        )
    }

    private fun clearParentBackgrounds(view: View) {
        var current = view.parent
        var depth = 0
        while (current is View && depth < 5) {
            current.setBackgroundColor(Color.TRANSPARENT)
            if (current.id == android.R.id.inputArea) {
                current.setPadding(0, 0, 0, 0)
            }
            current = current.parent
            depth++
        }
    }

    private fun applySizingAndAppearance() {
        if (!::rootView.isInitialized) return
        val d = resources.displayMetrics.density

        val keyH = (KeyboardPrefs.getKeyHeightDp(this) * d).toInt()
        val rowGap = (KeyboardPrefs.getRowGapVDp(this) * d).toInt()
        val sugH = (KeyboardPrefs.getSugHeightDp(this) * d).toInt()
        val bottomH = (KeyboardPrefs.getBottomHeightDp(this) * d).toInt()
        val keyGapH = (KeyboardPrefs.getKeyGapHDp(this) * d).toInt()
        val radiusPx = KeyboardPrefs.getKeyRadiusDp(this) * d
        val isGlass = KeyboardPrefs.isTransparencyEnabled(this)

        // Resize suggestion bar
        (suggestionBar.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            lp.height = sugH
            suggestionBar.layoutParams = lp
        }

        // Resize key rows & row gaps
        listOf(row1, row2, row3Container).forEach { r ->
            (r.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
                lp.height = keyH
                lp.bottomMargin = rowGap
                r.layoutParams = lp
            }
        }
        (row4Container.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            lp.height = keyH
            lp.bottomMargin = (rowGap * 0.78f).toInt().coerceAtLeast((4 * d).toInt())
            row4Container.layoutParams = lp
        }
        (bottomUtilityBar.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            lp.height = bottomH
            bottomUtilityBar.layoutParams = lp
        }

        // Keep emoji drawer matched to total main keyboard height
        val drawerH = (keyH * 4) + (rowGap * 3) + bottomH + (8 * d).toInt()
        (emojiDrawerContainer.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            lp.height = drawerH
            emojiDrawerContainer.layoutParams = lp
        }

        // Dynamically build keycap drawables matching chosen corner radius + solid/glass look
        letterKeys.forEach { tv ->
            tv.background = createKeyDrawable(radiusPx, isAction = false, isGlass = isGlass)
            (tv.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
                lp.setMargins(keyGapH, 0, keyGapH, 0)
                tv.layoutParams = lp
            }
        }

        btnShiftContainer.background = createKeyDrawable(radiusPx, isAction = true, isGlass = isGlass)
        btnBackspace.background = createKeyDrawable(radiusPx, isAction = true, isGlass = isGlass)
        btnSymbols.background = createKeyDrawable(radiusPx, isAction = true, isGlass = isGlass)
        btnSpace.background = createKeyDrawable(radiusPx, isAction = false, isGlass = isGlass)
        btnReturn.background = createKeyDrawable(radiusPx, isAction = true, isGlass = isGlass)
        btnEmojiBackAbc.background = createKeyDrawable(radiusPx, isAction = true, isGlass = isGlass)
        btnEmojiBackspace.background = createKeyDrawable(radiusPx, isAction = true, isGlass = isGlass)

        refreshKeyLabels()
        applyRootPadding()
        applyWindowTransparency()
    }

    private fun createKeyDrawable(radiusPx: Float, isAction: Boolean, isGlass: Boolean): Drawable {
        val d = resources.displayMetrics.density
        val normalBg = if (isGlass) {
            val shadow = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radiusPx + 0.4f * d
                setColor(Color.argb(64, 0, 0, 0))
            }
            val topRim = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.argb(72, 255, 255, 255), Color.argb(14, 255, 255, 255))
            ).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radiusPx
            }
            val faceTop = if (isAction) Color.argb(76, 130, 134, 144) else Color.argb(92, 142, 146, 156)
            val faceBot = if (isAction) Color.argb(64, 108, 112, 122) else Color.argb(78, 118, 122, 132)
            val face = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(faceTop, faceBot)).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = (radiusPx - 0.3f * d).coerceAtLeast(1f)
            }
            LayerDrawable(arrayOf(shadow, topRim, face)).apply {
                setLayerInset(0, 0, (1f * d).toInt(), 0, 0)
                setLayerInset(1, 0, 0, 0, (0.9f * d).toInt())
                setLayerInset(2, (0.6f * d).toInt(), (0.7f * d).toInt(), (0.6f * d).toInt(), (1.1f * d).toInt())
            }
        } else {
            val shadow = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radiusPx + 0.3f * d
                setColor(Color.parseColor("#151517"))
            }
            val rimTop = if (isAction) Color.parseColor("#505053") else Color.parseColor("#525255")
            val rimBot = if (isAction) Color.parseColor("#424244") else Color.parseColor("#434345")
            val rim = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(rimTop, rimBot)).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radiusPx
            }
            val faceTop = if (isAction) Color.parseColor("#474749") else Color.parseColor("#48484A")
            val faceBot = if (isAction) Color.parseColor("#434345") else Color.parseColor("#444446")
            val face = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(faceTop, faceBot)).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = (radiusPx - 0.2f * d).coerceAtLeast(1f)
            }
            LayerDrawable(arrayOf(shadow, rim, face)).apply {
                setLayerInset(0, 0, (1f * d).toInt(), 0, 0)
                setLayerInset(1, 0, 0, 0, (0.9f * d).toInt())
                setLayerInset(2, 0, (0.6f * d).toInt(), 0, (1f * d).toInt())
            }
        }

        val pressedBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(if (isGlass) Color.argb(150, 175, 178, 188) else Color.parseColor("#646468"))
        }

        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressedBg)
            addState(intArrayOf(), normalBg)
        }
    }

    private fun applyWindowTransparency() {
        val win = window?.window ?: return

        WindowCompat.setDecorFitsSystemWindows(win, false)
        win.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        @Suppress("DEPRECATION")
        win.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
        win.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        win.setDimAmount(0f)

        @Suppress("DEPRECATION")
        win.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            win.isNavigationBarContrastEnforced = false
        }
        win.decorView.setBackgroundColor(Color.TRANSPARENT)
        clearParentBackgrounds(rootView)

        if (!KeyboardPrefs.isTransparencyEnabled(this)) {
            SamsungBlurHelper.clearAllBlur(win, rootView)
            rootView.setBackgroundResource(R.drawable.bg_keyboard_solid)
            KeyboardPrefs.setLastBlurStatus(this, "Solid Matte Mode (Transparency Off)")
        } else {
            val blurRadius = KeyboardPrefs.getBlurRadius(this)
            val tintPercent = KeyboardPrefs.getTintPercent(this)
            val topCornerPx = 20f * resources.displayMetrics.density
            val status = SamsungBlurHelper.applyGlassBlur(
                context = this,
                win = win,
                targetView = rootView,
                blurRadius = blurRadius,
                tintPercent = tintPercent,
                topCornerPx = topCornerPx
            )
            KeyboardPrefs.setLastBlurStatus(this, status)
        }
    }

    @SuppressLint("InflateParams")
    private fun setupPopupBubble() {
        val popupView = layoutInflater.inflate(R.layout.popup_key_preview, null)
        popupText = popupView.findViewById(R.id.popupText)
        popupWindow = PopupWindow(
            popupView,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            false
        ).apply {
            isTouchable = false
            isClippingEnabled = false
            animationStyle = 0
            enterTransition = null
            exitTransition = null
        }
    }

    private fun showKeyPopup(anchor: View, label: String) {
        if (!KeyboardPrefs.isPopupsEnabled(this)) return
        if (!rootView.isAttachedToWindow) return

        hidePopupRunnable?.let { mainHandler.removeCallbacks(it) }

        val density = resources.displayMetrics.density
        val popupW = (anchor.width * 1.48f).toInt().coerceAtLeast((44 * density).toInt())
        val popupH = (54 * density).toInt()

        popupText.text = label
        popupWindow.width = popupW
        popupWindow.height = popupH

        val loc = IntArray(2)
        anchor.getLocationInWindow(loc)

        val margin = (4 * density).toInt()
        val rawX = loc[0] + (anchor.width - popupW) / 2
        val clampedX = rawX.coerceIn(margin, (rootView.width - popupW - margin).coerceAtLeast(margin))
        val targetY = (loc[1] - popupH + (4 * density).toInt()).coerceAtLeast(margin)

        if (popupWindow.isShowing) {
            popupWindow.update(clampedX, targetY, popupW, popupH)
        } else {
            try {
                popupWindow.showAtLocation(rootView, Gravity.NO_GRAVITY, clampedX, targetY)
            } catch (_: Exception) {
            }
        }
    }

    private fun hideKeyPopupDelayed() {
        hidePopupRunnable?.let { mainHandler.removeCallbacks(it) }
        val r = Runnable { dismissPopupImmediately() }
        hidePopupRunnable = r
        mainHandler.postDelayed(r, 16L)
    }

    private fun dismissPopupImmediately() {
        hidePopupRunnable?.let { mainHandler.removeCallbacks(it) }
        if (::popupWindow.isInitialized && popupWindow.isShowing) {
            try {
                popupWindow.dismiss()
            } catch (_: Exception) {
            }
        }
    }

    private fun setupSuggestionClicks() {
        sugViews.forEach { tv ->
            tv.setOnClickListener {
                val chosen = tv.text.toString()
                if (chosen.isBlank()) return@setOnClickListener
                performFeedback(it, KeySoundType.MODIFIER)

                val ic = currentInputConnection ?: return@setOnClickListener
                val before = ic.getTextBeforeCursor(40, 0)?.toString() ?: ""
                val partial = predictor.extractCurrentWord(before)

                if (partial.isNotEmpty()) {
                    ic.deleteSurroundingText(partial.length, 0)
                }
                ic.commitText("$chosen ", 1)
                predictor.learn(chosen)

                if (isShifted && !isCapsLock) {
                    isShifted = false
                    refreshKeyLabels()
                }
                updateSuggestions()
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupControlKeys() {
        btnShiftContainer.setOnClickListener {
            performFeedback(it, KeySoundType.MODIFIER)
            when (mode) {
                KeyboardMode.ALPHA -> {
                    val now = System.currentTimeMillis()
                    if (now - lastShiftTapTime < 350L && isShifted) {
                        isCapsLock = true
                    } else if (isCapsLock) {
                        isCapsLock = false
                        isShifted = false
                    } else {
                        isShifted = !isShifted
                    }
                    lastShiftTapTime = now
                    refreshKeyLabels()
                }
                KeyboardMode.SYMBOLS_1 -> {
                    mode = KeyboardMode.SYMBOLS_2
                    buildKeyRows()
                    applySizingAndAppearance()
                }
                KeyboardMode.SYMBOLS_2 -> {
                    mode = KeyboardMode.SYMBOLS_1
                    buildKeyRows()
                    applySizingAndAppearance()
                }
            }
        }

        attachBackspaceTouch(btnBackspace)

        btnSymbols.setOnClickListener {
            performFeedback(it, KeySoundType.MODIFIER)
            mode = if (mode == KeyboardMode.ALPHA) KeyboardMode.SYMBOLS_1 else KeyboardMode.ALPHA
            btnSymbols.text = if (mode == KeyboardMode.ALPHA) "123" else "ABC"
            buildKeyRows()
            applySizingAndAppearance()
        }

        val swipeStepPx = 14f * resources.displayMetrics.density
        var lastTrackX = 0f
        var didSwipeCursor = false

        btnSpace.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    lastTrackX = event.x
                    didSwipeCursor = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.x - lastTrackX
                    if (abs(dx) >= swipeStepPx) {
                        didSwipeCursor = true
                        val steps = (dx / swipeStepPx).toInt()
                        val keyCode = if (steps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
                        repeat(abs(steps)) {
                            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
                        }
                        if (KeyboardPrefs.isHapticsEnabled(this)) {
                            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                        lastTrackX = event.x
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    if (!didSwipeCursor) {
                        handleSpacebarTap(v)
                    } else {
                        updateSuggestions()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    true
                }
                else -> false
            }
        }

        btnReturn.setOnClickListener {
            performFeedback(it, KeySoundType.MODIFIER)
            learnWordBeforeCursor()
            val imeAction = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
                ?: EditorInfo.IME_ACTION_UNSPECIFIED
            val isMultiLine = (currentInputEditorInfo?.inputType ?: 0) and EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE != 0

            if (!isMultiLine && imeAction != EditorInfo.IME_ACTION_NONE && imeAction != EditorInfo.IME_ACTION_UNSPECIFIED) {
                currentInputConnection?.performEditorAction(imeAction)
            } else {
                currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
            checkAutoCapitalize(currentInputEditorInfo)
            updateSuggestions()
        }

        rootView.findViewById<ImageButton>(R.id.btnEmoji).setOnClickListener {
            performFeedback(it, KeySoundType.MODIFIER)
            toggleEmojiDrawer(!isEmojiOpen)
        }

        rootView.findViewById<ImageButton>(R.id.btnMic).setOnClickListener {
            performFeedback(it, KeySoundType.MODIFIER)
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachBackspaceTouch(button: View) {
        button.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    performFeedback(v, KeySoundType.DELETE)
                    deleteTicks = 0
                    deleteOneChar()
                    mainHandler.postDelayed(deleteRunnable, 240L)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    mainHandler.removeCallbacks(deleteRunnable)
                    true
                }
                else -> false
            }
        }
    }

    private fun handleSpacebarTap(v: View) {
        performFeedback(v, KeySoundType.MODIFIER)
        val ic = currentInputConnection ?: return
        val now = System.currentTimeMillis()
        val before = ic.getTextBeforeCursor(40, 0)?.toString() ?: ""

        val typedWord = predictor.extractCurrentWord(before)
        if (typedWord.isNotEmpty()) {
            predictor.learn(typedWord)
        }

        if (now - lastSpaceTapTime < 320L &&
            before.length >= 2 &&
            before.endsWith(" ") &&
            before[before.length - 2].isLetterOrDigit()
        ) {
            ic.deleteSurroundingText(1, 0)
            ic.commitText(". ", 1)
            lastSpaceTapTime = 0L
            checkAutoCapitalize(currentInputEditorInfo)
        } else {
            ic.commitText(" ", 1)
            lastSpaceTapTime = now
        }
        updateSuggestions()
    }

    private fun deleteOneChar() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            val before = ic.getTextBeforeCursor(2, 0)?.toString() ?: ""
            if (before.length == 2 && Character.isSurrogatePair(before[0], before[1])) {
                ic.deleteSurroundingText(2, 0)
            } else {
                ic.deleteSurroundingText(1, 0)
            }
        }
        checkAutoCapitalize(currentInputEditorInfo)
        updateSuggestions()
    }

    private fun deletePreviousWord() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(30, 0)?.toString() ?: return
        if (before.isEmpty()) return
        var i = before.length - 1
        while (i >= 0 && before[i].isWhitespace()) i--
        while (i >= 0 && !before[i].isWhitespace()) i--
        val count = before.length - 1 - i
        if (count > 0) {
            ic.deleteSurroundingText(count, 0)
            updateSuggestions()
        }
    }

    private fun buildKeyRows() {
        val rows = when (mode) {
            KeyboardMode.ALPHA -> alphaRows
            KeyboardMode.SYMBOLS_1 -> symbolRows1
            KeyboardMode.SYMBOLS_2 -> symbolRows2
        }
        letterKeys.clear()
        populateRow(row1, rows[0])
        populateRow(row2, rows[1])
        populateRow(row3, rows[2])
        refreshKeyLabels()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun populateRow(container: LinearLayout, keys: List<String>) {
        container.removeAllViews()
        val d = resources.displayMetrics.density
        val marginPx = (KeyboardPrefs.getKeyGapHDp(this) * d).toInt()
        val radiusPx = KeyboardPrefs.getKeyRadiusDp(this) * d
        val isGlass = KeyboardPrefs.isTransparencyEnabled(this)

        keys.forEach { rawLabel ->
            val keyView = TextView(this).apply {
                text = rawLabel
                textSize = KeyboardPrefs.getKeyFontSp(this@GlassKeyboardService).toFloat()
                typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                includeFontPadding = false
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                background = createKeyDrawable(radiusPx, isAction = false, isGlass = isGlass)
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    1f
                ).apply {
                    setMargins(marginPx, 0, marginPx, 0)
                }

                setOnTouchListener { v, event ->
                    val labelNow = (v as TextView).text.toString()
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            v.isPressed = true
                            performFeedback(v, KeySoundType.LETTER)
                            showKeyPopup(v, labelNow)
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            v.isPressed = false
                            hideKeyPopupDelayed()
                            commitCharacter(labelNow)
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            v.isPressed = false
                            dismissPopupImmediately()
                            true
                        }
                        else -> false
                    }
                }
            }
            letterKeys.add(keyView)
            container.addView(keyView)
        }
    }

    private fun commitCharacter(charStr: String) {
        val ic = currentInputConnection ?: return
        ic.commitText(charStr, 1)

        if (mode == KeyboardMode.ALPHA && isShifted && !isCapsLock) {
            isShifted = false
            refreshKeyLabels()
        }
        updateSuggestions()
    }

    private fun refreshKeyLabels() {
        val baseSp = KeyboardPrefs.getKeyFontSp(this).toFloat()
        when (mode) {
            KeyboardMode.ALPHA -> {
                imgShift.visibility = View.VISIBLE
                txtShiftSymbol.visibility = View.GONE
                imgShift.setImageResource(
                    when {
                        isCapsLock -> R.drawable.ic_shift_capslock
                        isShifted -> R.drawable.ic_shift_filled
                        else -> R.drawable.ic_shift
                    }
                )
                val upper = isShifted || isCapsLock
                letterKeys.forEach { tv ->
                    val current = tv.text.toString()
                    tv.text = if (upper) current.uppercase() else current.lowercase()
                    tv.textSize = if (upper) (baseSp - 2f).coerceAtLeast(13f) else baseSp
                }
            }
            KeyboardMode.SYMBOLS_1 -> {
                imgShift.visibility = View.GONE
                txtShiftSymbol.visibility = View.VISIBLE
                txtShiftSymbol.text = "#+="
                letterKeys.forEach { it.textSize = (baseSp - 1f).coerceAtLeast(14f) }
            }
            KeyboardMode.SYMBOLS_2 -> {
                imgShift.visibility = View.GONE
                txtShiftSymbol.visibility = View.VISIBLE
                txtShiftSymbol.text = "123"
                letterKeys.forEach { it.textSize = (baseSp - 1f).coerceAtLeast(14f) }
            }
        }
    }

    private fun checkAutoCapitalize(info: EditorInfo?) {
        if (!KeyboardPrefs.isAutoCapEnabled(this) || mode != KeyboardMode.ALPHA || isCapsLock) return
        val ic = currentInputConnection ?: return
        val inputType = info?.inputType ?: 0
        val capsFlag = inputType and (
            EditorInfo.TYPE_TEXT_FLAG_CAP_CHARACTERS or
                EditorInfo.TYPE_TEXT_FLAG_CAP_WORDS or
                EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES
            )
        val shouldCap = if (capsFlag != 0) {
            ic.getCursorCapsMode(inputType) != 0
        } else {
            false
        }

        if (shouldCap != isShifted) {
            isShifted = shouldCap
            refreshKeyLabels()
        }
    }

    private fun learnWordBeforeCursor() {
        val before = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString() ?: return
        val word = predictor.extractCurrentWord(before)
        if (word.isNotEmpty()) predictor.learn(word)
    }

    private fun updateSuggestions() {
        suggestRunnable?.let { mainHandler.removeCallbacks(it) }
        val r = Runnable { runSuggestionUpdate() }
        suggestRunnable = r
        mainHandler.postDelayed(r, 45L)
    }

    private fun runSuggestionUpdate() {
        val before = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString() ?: ""
        val suggestions = predictor.getSuggestions(before)
        sugViews.forEachIndexed { idx, tv ->
            tv.text = suggestions.getOrElse(idx) { "" }
        }
    }

    private fun setupEmojiDrawer() {
        btnEmojiBackAbc.setOnClickListener {
            performFeedback(it, KeySoundType.MODIFIER)
            toggleEmojiDrawer(false)
        }

        attachBackspaceTouch(btnEmojiBackspace)

        emojiCategoryTabs.removeAllViews()
        EmojiData.categories.forEachIndexed { index, category ->
            val tab = TextView(this).apply {
                text = category.icon
                textSize = 18f
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    1f
                )
                setOnClickListener {
                    performFeedback(it, KeySoundType.MODIFIER)
                    selectedEmojiTab = index
                    refreshEmojiCategory()
                }
            }
            emojiCategoryTabs.addView(tab)
        }

        refreshEmojiCategory()
    }

    private fun toggleEmojiDrawer(open: Boolean) {
        isEmojiOpen = open
        dismissPopupImmediately()
        mainKeysContainer.visibility = if (open) View.GONE else View.VISIBLE
        emojiDrawerContainer.visibility = if (open) View.VISIBLE else View.GONE
        if (open) {
            refreshEmojiCategory()
        }
    }

    private fun refreshEmojiCategory() {
        for (i in 0 until emojiCategoryTabs.childCount) {
            val child = emojiCategoryTabs.getChildAt(i)
            child.setBackgroundResource(if (i == selectedEmojiTab) R.drawable.bg_emoji_tab_active else 0)
        }

        val emojis = if (selectedEmojiTab == 0) {
            KeyboardPrefs.getRecentEmojis(this)
        } else {
            EmojiData.categories[selectedEmojiTab].emojis
        }

        emojiGrid.adapter = object : BaseAdapter() {
            override fun getCount(): Int = emojis.size
            override fun getItem(position: Int): Any = emojis[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val tv = (convertView as? TextView) ?: TextView(this@GlassKeyboardService).apply {
                    textSize = 24f
                    gravity = Gravity.CENTER
                    setPadding(0, 10, 0, 10)
                    setBackgroundResource(android.R.drawable.list_selector_background)
                }
                val emoji = emojis[position]
                tv.text = emoji
                tv.setOnClickListener {
                    performFeedback(it, KeySoundType.LETTER)
                    currentInputConnection?.commitText(emoji, 1)
                    KeyboardPrefs.addRecentEmoji(this@GlassKeyboardService, emoji)
                }
                return tv
            }
        }
    }

    private fun performFeedback(view: View, type: KeySoundType) {
        // Real Taptic Vibration (works even if Samsung system touch feedback is turned down)
        if (KeyboardPrefs.isHapticsEnabled(this)) {
            val durMs = KeyboardPrefs.getVibrationMs(this).toLong()
            val vib = vibrator
            if (vib != null && vib.hasVibrator()) {
                try {
                    val amp = if (type == KeySoundType.LETTER) 135 else 165
                    vib.vibrate(VibrationEffect.createOneShot(durMs, amp))
                } catch (_: Exception) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
            } else {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
        }

        // Authentic low-latency iOS keyboard click sound via SoundPool
        if (KeyboardPrefs.isSoundEnabled(this)) {
            val vol = KeyboardPrefs.getSoundVolume(this) / 100f
            val sid = when (type) {
                KeySoundType.LETTER -> soundClickId
                KeySoundType.DELETE -> soundDeleteId
                KeySoundType.MODIFIER -> soundModifierId
            }
            if (sid != 0) {
                soundPool?.play(sid, vol, vol, 1, 0, 1.0f)
            }
        }
    }
}
