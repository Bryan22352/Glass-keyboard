package com.example.glasskeyboard

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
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
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.math.abs

class GlassKeyboardService : InputMethodService() {

    private enum class KeyboardMode { ALPHA, SYMBOLS_1, SYMBOLS_2 }

    private var mode = KeyboardMode.ALPHA
    private var isShifted = false
    private var isCapsLock = false
    private var isEmojiOpen = false
    private var selectedEmojiTab = 1
    private var lastShiftTapTime = 0L
    private var lastSpaceTapTime = 0L

    private lateinit var rootView: View
    private lateinit var mainKeysContainer: View
    private lateinit var emojiDrawerContainer: View
    private lateinit var row1: LinearLayout
    private lateinit var row2: LinearLayout
    private lateinit var row3: LinearLayout
    private lateinit var btnShiftContainer: FrameLayout
    private lateinit var imgShift: ImageView
    private lateinit var txtShiftSymbol: TextView
    private lateinit var btnSymbols: TextView
    private lateinit var sugViews: List<TextView>
    private lateinit var emojiGrid: GridView
    private lateinit var emojiCategoryTabs: LinearLayout

    private lateinit var predictor: WordPredictor
    private lateinit var audioManager: AudioManager

    private lateinit var popupWindow: PopupWindow
    private lateinit var popupText: TextView

    private val letterKeys = mutableListOf<TextView>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var hidePopupRunnable: Runnable? = null; private var suggestRunnable: Runnable? = null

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
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        rootView = layoutInflater.inflate(R.layout.keyboard_view, null)

        mainKeysContainer = rootView.findViewById(R.id.mainKeysContainer)
        emojiDrawerContainer = rootView.findViewById(R.id.emojiDrawerContainer)
        row1 = rootView.findViewById(R.id.row1)
        row2 = rootView.findViewById(R.id.row2)
        row3 = rootView.findViewById(R.id.row3)
        btnShiftContainer = rootView.findViewById(R.id.btnShiftContainer)
        imgShift = rootView.findViewById(R.id.imgShift)
        txtShiftSymbol = rootView.findViewById(R.id.txtShiftSymbol)
        btnSymbols = rootView.findViewById(R.id.btnSymbols)
        emojiGrid = rootView.findViewById(R.id.emojiGrid)
        emojiCategoryTabs = rootView.findViewById(R.id.emojiCategoryTabs)

        sugViews = listOf(
            rootView.findViewById(R.id.sug1),
            rootView.findViewById(R.id.sug2),
            rootView.findViewById(R.id.sug3)
        )

        setupEdgeToEdgeInsets()
        setupPopupBubble()
        buildKeyRows()
        setupSuggestionClicks()
        setupControlKeys()
        setupEmojiDrawer()

        configureSeamlessSolidWindow()
        updateSuggestions()
        return rootView
    }

    override fun onWindowShown() {
        super.onWindowShown()
        configureSeamlessSolidWindow()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        configureSeamlessSolidWindow()
        if (isEmojiOpen) toggleEmojiDrawer(false)
        mode = KeyboardMode.ALPHA
        btnSymbols.text = "123"
        buildKeyRows()
        checkAutoCapitalize(info)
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
    }

    private fun setupEdgeToEdgeInsets() {
        val density = resources.displayMetrics.density
        val baseStart = (5 * density).toInt()
        val baseTop = (2 * density).toInt()
        val baseEnd = (5 * density).toInt()
        val baseBottom = (4 * density).toInt()

        ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, insets ->
            val navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            view.setPadding(baseStart, baseTop, baseEnd, baseBottom + navBottom)
            clearParentBackgrounds(view)
            WindowInsetsCompat.CONSUMED
        }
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

    private fun configureSeamlessSolidWindow() {
        val win = window?.window ?: return

        // Keep edge-to-edge transparent nav bar so NO separate black bar appears under the keyboard,
        // while rootView itself is 100% solid opaque matte dark charcoal (bg_keyboard_solid).
        WindowCompat.setDecorFitsSystemWindows(win, false)
        win.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        @Suppress("DEPRECATION")
        win.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
        win.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        win.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        win.setDimAmount(0f)

        @Suppress("DEPRECATION")
        win.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            win.isNavigationBarContrastEnforced = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            win.setBackgroundBlurRadius(0)
        }

        win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        win.decorView.setBackgroundColor(Color.TRANSPARENT)

        if (::rootView.isInitialized) {
            rootView.setBackgroundResource(R.drawable.bg_keyboard_solid)
            clearParentBackgrounds(rootView)
            ViewCompat.requestApplyInsets(rootView)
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
            animationStyle = 0; enterTransition = null; exitTransition = null
        }
    }

    private fun showKeyPopup(anchor: View, label: String) {
        if (!KeyboardPrefs.isPopupsEnabled(this)) return
        if (!rootView.isAttachedToWindow) return

        hidePopupRunnable?.let { mainHandler.removeCallbacks(it) }

        val density = resources.displayMetrics.density
        val popupW = (anchor.width * 1.48f).toInt().coerceAtLeast((46 * density).toInt())
        val popupH = (58 * density).toInt()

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
                performFeedback(it)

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
            performFeedback(it)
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
                }
                KeyboardMode.SYMBOLS_2 -> {
                    mode = KeyboardMode.SYMBOLS_1
                    buildKeyRows()
                }
            }
        }

        val btnBackspace = rootView.findViewById<ImageButton>(R.id.btnBackspace)
        attachBackspaceTouch(btnBackspace)

        btnSymbols.setOnClickListener {
            performFeedback(it)
            mode = if (mode == KeyboardMode.ALPHA) KeyboardMode.SYMBOLS_1 else KeyboardMode.ALPHA
            btnSymbols.text = if (mode == KeyboardMode.ALPHA) "123" else "ABC"
            buildKeyRows()
        }

        val btnSpace = rootView.findViewById<View>(R.id.btnSpace)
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

        rootView.findViewById<ImageButton>(R.id.btnReturn).setOnClickListener {
            performFeedback(it)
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
            performFeedback(it)
            toggleEmojiDrawer(!isEmojiOpen)
        }

        rootView.findViewById<ImageButton>(R.id.btnMic).setOnClickListener {
            performFeedback(it)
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
                    performFeedback(v)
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
        performFeedback(v)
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
        val marginPx = (3.0f * resources.displayMetrics.density).toInt()

        keys.forEach { rawLabel ->
            val keyView = TextView(this).apply {
                text = rawLabel
                textSize = 21.5f
                typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                includeFontPadding = false
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setBackgroundResource(R.drawable.bg_key_selector)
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
                            performFeedback(v)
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
                    tv.textSize = if (upper) 19.5f else 21.5f
                }
            }
            KeyboardMode.SYMBOLS_1 -> {
                imgShift.visibility = View.GONE
                txtShiftSymbol.visibility = View.VISIBLE
                txtShiftSymbol.text = "#+="
                letterKeys.forEach { it.textSize = 20.5f }
            }
            KeyboardMode.SYMBOLS_2 -> {
                imgShift.visibility = View.GONE
                txtShiftSymbol.visibility = View.VISIBLE
                txtShiftSymbol.text = "123"
                letterKeys.forEach { it.textSize = 20.5f }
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

    private fun updateSuggestions() { suggestRunnable?.let { mainHandler.removeCallbacks(it) }; val r = Runnable { runSuggestionUpdate() }; suggestRunnable = r; mainHandler.postDelayed(r, 45L) } private fun runSuggestionUpdate() {
        val before = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString() ?: ""
        val suggestions = predictor.getSuggestions(before)
        sugViews.forEachIndexed { idx, tv ->
            tv.text = suggestions.getOrElse(idx) { "" }
        }
    }

    private fun setupEmojiDrawer() {
        rootView.findViewById<TextView>(R.id.btnEmojiBackAbc).setOnClickListener {
            performFeedback(it)
            toggleEmojiDrawer(false)
        }

        val btnEmojiBackspace = rootView.findViewById<ImageButton>(R.id.btnEmojiBackspace)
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
                    performFeedback(it)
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
                    performFeedback(it)
                    currentInputConnection?.commitText(emoji, 1)
                    KeyboardPrefs.addRecentEmoji(this@GlassKeyboardService, emoji)
                }
                return tv
            }
        }
    }

    private fun performFeedback(view: View) {
        if (KeyboardPrefs.isHapticsEnabled(this)) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        if (KeyboardPrefs.isSoundEnabled(this)) {
            audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.5f)
        }
    }
}
