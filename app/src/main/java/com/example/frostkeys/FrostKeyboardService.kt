package com.example.frostkeys

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Outline
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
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
import android.text.InputType
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.HorizontalScrollView
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs

class FrostKeyboardService : InputMethodService() {

    companion object {
        private val PURE_OTP_REGEX = Regex("^[0-9]{4,8}$")
        private val WHITESPACE_REGEX = Regex("\\s+")
    }

    private enum class KeyboardMode { ALPHA, SYMBOLS_1, SYMBOLS_2 }
    private enum class KeySoundType { LETTER, DELETE, MODIFIER }
    private enum class FieldProfile { NORMAL, EMAIL, URL, NUMBER, PHONE, DATETIME, PASSWORD, NO_SUGGESTIONS }

    private data class ActionButtonSpec(
        val imeAction: Int,
        val isAccentBlue: Boolean,
        val iconRes: Int?,
        val label: String?
    )

    // Hot-path settings snapshot: ZERO SharedPreferences reads while typing!
    private data class HotPrefs(
        val soundEnabled: Boolean = true,
        val soundVol: Float = 0.28f,
        val hapticsEnabled: Boolean = true,
        val vibMs: Long = 10L,
        val popupsEnabled: Boolean = true,
        val doubleSpacePeriod: Boolean = true,
        val spaceCursorSwipe: Boolean = true,
        val smartFieldAdapt: Boolean = true,
        val accessoryToolbarEnabled: Boolean = false,
        val emojiKeyOnRow4: Boolean = false,
        val autoCap: Boolean = true,
        val snippetsAutoExpand: Boolean = true,
        val autoHideSugBar: Boolean = false,
        val longPressNumbers: Boolean = true,
        val smartPunctSpace: Boolean = true,
        val boldText: Boolean = false,
        val isLight: Boolean = false,
        val isIosPro: Boolean = false,
        val isCupertino: Boolean = false,
        val showSubHints: Boolean = false,
        val effectiveTheme: String = "Solid",
        val keyFontSp: Float = 21f,
        val sugHeightDp: Int = 38,
        val kbCornerRadiusDp: Int = 20,
        val kbBottomCornerRadiusDp: Int = 0,
        val ios27GlassSheen: Boolean = true,
        val blueEnterAlways: Boolean = false,
        val darkKeyTint: Boolean = true,
        val keyTintOpacity: Int = 78,
        val blurEngineMode: String = "auto",
        val keyBorderRim: Boolean = true,
        val wallpaperActive: Boolean = false,
        val keyFontWeight: Int = 400,
        val sugBarEnabled: Boolean = true,
        val bottomUtilityBarEnabled: Boolean = true,
        val animMaster: Boolean = true,
        val animSpeedFactor: Float = 1.0f,
        val keyPressAnim: String = "ios_crisp",
        val keyPopupAnim: String = "ios_scale",
        val sugAnim: String = "ios_slide",
        val drawerAnim: String = "ios_smooth",
        val pillAnim: String = "spring_pop",
        val modeTransAnim: Boolean = true
    )

    private val decelInterpolator = IosMotion.APPLE_EASE_OUT
    private val springInterpolator = IosMotion.APPLE_BOUNCY
    private val softSpringInterpolator = IosMotion.APPLE_FLUID
    private val snappyInterpolator = IosMotion.APPLE_SNAPPY
    private val sheetInterpolator = IosMotion.APPLE_SHEET
    private val tmpAnchorLoc = IntArray(2)
    private val tmpCanvasLoc = IntArray(2)
    private val tmpInsetsLoc = IntArray(2)
    private val tmpBlurLoc = IntArray(2)

    private inner class AnimatedSuggestionSlot(
        val container: FrameLayout,
        val viewA: TextView,
        val viewB: TextView
    ) {
        private var showingA = true
        var currentText: String = viewA.text.toString()
            private set

        fun setTextColor(color: Int) {
            viewA.setTextColor(color)
            viewB.setTextColor(color)
        }

        fun setTypeface(tf: Typeface) {
            viewA.typeface = tf
            viewB.typeface = tf
        }

        fun setTextAnimated(newText: String) {
            if (newText == currentText) return
            val prevText = currentText
            currentText = newText

            val activeView = if (showingA) viewA else viewB
            val idleView = if (showingA) viewB else viewA
            val style = if (hot.animMaster) hot.sugAnim else "off"

            // Instant update when animation is off OR while editing active quoted word (“...”)
            val bothQuoted = prevText.startsWith("\u201C") && newText.startsWith("\u201C")
            if (bothQuoted || style == "off") {
                activeView.animate().cancel()
                idleView.animate().cancel()
                idleView.alpha = 0f
                activeView.text = newText
                activeView.alpha = if (newText.isBlank()) 0f else 1f
                activeView.translationX = 0f
                activeView.translationY = 0f
                activeView.scaleX = 1f
                activeView.scaleY = 1f
                return
            }

            val d = resources.displayMetrics.density
            val outView = activeView
            val inView = idleView
            showingA = !showingA

            outView.animate().cancel()
            inView.animate().cancel()
            inView.text = newText
            val targetAlpha = if (newText.isBlank()) 0f else 1f

            when (style) {
                "liquid_morph" -> {
                    if (outView.alpha < 0.7f) outView.alpha = 0f
                    else outView.animate().alpha(0f).translationY(-6f * d).scaleX(0.86f).scaleY(0.86f).setDuration(animDur(75L)).setInterpolator(decelInterpolator).start()
                    inView.alpha = 0f; inView.translationX = 0f; inView.translationY = 8f * d; inView.scaleX = 0.86f; inView.scaleY = 0.86f
                    inView.animate().alpha(targetAlpha).translationY(0f).scaleX(1f).scaleY(1f).setDuration(animDur(145L)).setInterpolator(softSpringInterpolator).start()
                }
                "horizontal_glide" -> {
                    if (outView.alpha < 0.7f) outView.alpha = 0f
                    else outView.animate().alpha(0f).translationX(-10f * d).setDuration(animDur(70L)).setInterpolator(decelInterpolator).start()
                    inView.alpha = 0f; inView.translationX = 12f * d; inView.translationY = 0f; inView.scaleX = 1f; inView.scaleY = 1f
                    inView.animate().alpha(targetAlpha).translationX(0f).setDuration(animDur(115L)).setInterpolator(decelInterpolator).start()
                }
                "soft_fade" -> {
                    if (outView.alpha < 0.7f) outView.alpha = 0f
                    else outView.animate().alpha(0f).setDuration(animDur(70L)).setInterpolator(decelInterpolator).start()
                    inView.alpha = 0f; inView.translationX = 0f; inView.translationY = 0f; inView.scaleX = 1f; inView.scaleY = 1f
                    inView.animate().alpha(targetAlpha).setDuration(animDur(110L)).setInterpolator(decelInterpolator).start()
                }
                else -> {
                    // ios_slide
                    if (outView.alpha < 0.7f) outView.alpha = 0f
                    else outView.animate().alpha(0f).translationY(-5f * d).scaleX(0.95f).scaleY(0.95f).setDuration(animDur(65L)).setInterpolator(decelInterpolator).start()
                    inView.alpha = 0f; inView.translationX = 0f; inView.translationY = 6f * d; inView.scaleX = 0.96f; inView.scaleY = 0.96f
                    inView.animate().alpha(targetAlpha).translationY(0f).scaleX(1f).scaleY(1f).setDuration(animDur(95L)).setInterpolator(decelInterpolator).start()
                }
            }
        }
    }

    private var hot = HotPrefs()
    private var activeThemeSpec: KeyboardThemeSpec? = null
    private var cachedLetterVib: VibrationEffect? = null
    private var cachedModVib: VibrationEffect? = null
    private var cachedUiRegularTf: Typeface = Typeface.SANS_SERIF
    private var cachedUiMediumTf: Typeface = Typeface.SANS_SERIF
    private var cachedKeyTf: Typeface = Typeface.SANS_SERIF

    private var lastLayoutSignature = ""
    private var lastBlurSignature = ""
    private var lastBuiltKeySignature = ""
    private var lastCacheRefreshMs = 0L

    private val predictExecutor = Executors.newSingleThreadExecutor()
    private val predictSeq = AtomicInteger(0)

    // Smooth auto-collapsing suggestion bar state
    private var isSugBarExpanded = true
    private var hasActiveSuggestions = false
    private var sugBarAnimator: ValueAnimator? = null
    private var currentTopPadPx = 0

    // Two-thumb fast rollover & long-press number state
    private var activePressedKey: TextView? = null
    private val subHintMap = mapOf("a" to "À", "s" to "SS", "l" to "Ł", "z" to "Ž", "c" to "Ç", "n" to "Ñ")
    private val subCommitLowerMap = mapOf("a" to "à", "s" to "ß", "l" to "ł", "z" to "ž", "c" to "ç", "n" to "ñ")
    private val subCommitUpperMap = mapOf("a" to "À", "s" to "SS", "l" to "Ł", "z" to "Ž", "c" to "Ç", "n" to "Ñ")
    private var activePressedLabel: String = ""
    private var longPressTriggeredForActiveKey = false
    private var longPressNumRunnable: Runnable? = null
    private var lastAutoSpaceInserted = false

    private var mode = KeyboardMode.ALPHA
    private var fieldProfile = FieldProfile.NORMAL
    private var currentActionSpec = ActionButtonSpec(EditorInfo.IME_ACTION_NONE, false, R.drawable.ic_return, null)
    private var isNumberPadOpen = false
    private var userForcedAlphaOnNumField = false

    private var isShifted = false
    private var isCapsLock = false
    private var isEmojiOpen = false
    private var selectedEmojiTab = 0
    private var activeEmojiFilterName: String? = null
    private var activeEmojiFilterList: List<String>? = null
    private var cachedRecentEmojis: MutableList<String> = mutableListOf()
    private var lastShiftTapTime = 0L
    private var lastSpaceTapTime = 0L
    private var loadedSoundKey = ""

    private var emojiTypeface: Typeface? = null
    private var loadedEmojiFontKey = ""

    private lateinit var imeCanvas: FrameLayout
    private lateinit var outerRootView: View
    private lateinit var keyboardDeckFrame: FrameLayout
    private lateinit var wallpaperClipContainer: RoundedClipFrameLayout
    private lateinit var ivKeyboardWallpaper: ImageView
    private lateinit var wallpaperScrim: View
    private lateinit var rootView: View
    private var loadedWallpaperSignature = ""
    private var cachedWallpaperBitmap: Bitmap? = null
    private var cachedInWindowBlurBitmap: Bitmap? = null
    private var loadedInWindowBlurSig = ""
    private lateinit var floatingAccessoryBar: RelativeLayout
    private lateinit var btnToolbarDone: ImageButton
    private lateinit var btnToolbarNext: ImageButton
    private lateinit var btnToolbarPrev: ImageButton
    private var toolbarPrevEngaged = false
    private lateinit var suggestionBar: FrameLayout
    private lateinit var suggestionsRow: LinearLayout
    private lateinit var sugDiv1: View
    private lateinit var sugDiv2: View
    private lateinit var sugSlots: List<AnimatedSuggestionSlot>
    private lateinit var centerClipContainer: LinearLayout
    private lateinit var centerClipIcon: ImageView
    private lateinit var centerClipText: TextView
    private lateinit var otpPill: LinearLayout
    private lateinit var otpPillLabel: TextView
    private lateinit var otpPillCode: TextView

    private lateinit var mainKeysContainer: View
    private lateinit var numberPadContainer: LinearLayout
    private lateinit var numPadRows: List<LinearLayout>
    private lateinit var btnNumBackAbc: TextView
    private lateinit var tvNumPadModeHint: TextView

    private lateinit var emojiDrawerContainer: View
    private lateinit var emojiSearchBar: LinearLayout
    private lateinit var tvEmojiSearchHint: TextView
    private lateinit var btnClearEmojiSearch: TextView
    private lateinit var emojiQuickSearchRow: HorizontalScrollView
    private lateinit var emojiSearchChips: LinearLayout
    private lateinit var tvEmojiCategoryTitle: TextView
    private lateinit var numberRow: LinearLayout
    private lateinit var row1: LinearLayout
    private lateinit var row2: LinearLayout
    private lateinit var row3Container: LinearLayout
    private lateinit var row3: LinearLayout
    private lateinit var row4Container: LinearLayout
    private lateinit var bottomUtilityBar: RelativeLayout

    private lateinit var btnShiftContainer: FrameLayout
    private lateinit var btnBackspace: ImageButton
    private lateinit var btnSymbols: TextView
    private lateinit var btnEmojiKey: ImageButton
    private lateinit var btnComma: TextView
    private lateinit var btnSpace: FrameLayout
    private lateinit var txtSpaceLang: TextView
    private lateinit var btnPeriod: FrostKeyView
    private lateinit var btnReturnContainer: FrameLayout
    private lateinit var imgReturn: ImageView
    private lateinit var txtReturnLabel: TextView
    private lateinit var btnEmoji: ImageButton
    private lateinit var btnMic: ImageButton
    private lateinit var btnEmojiBackAbc: TextView
    private lateinit var btnEmojiBackspace: ImageButton
    private lateinit var btnEmojiMic: ImageButton
    private lateinit var imgShift: ImageView
    private lateinit var txtShiftSymbol: TextView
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
    private var activeOtpCode: String? = null

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        mainHandler.post { checkClipboardAndOtpPills() }
    }

    private val otpReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val code = intent?.getStringExtra(OtpNotificationListener.EXTRA_OTP_CODE)
            if (!code.isNullOrBlank()) {
                mainHandler.post { showOtpPill(code) }
            }
        }
    }

    private lateinit var popupText: TextView
    private var popupOwnerView: View? = null
    private var popupToken = 0

    private val letterKeys = mutableListOf<FrostKeyView>()
    private val numberKeys = mutableListOf<TextView>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var hidePopupRunnable: Runnable? = null
    private var popupSafetyRunnable: Runnable? = null
    private var suggestRunnable: Runnable? = null
    private var lastNavBottomInset = 0

    private var deleteTicks = 0
    private val deleteRunnable = object : Runnable {
        override fun run() {
            deleteTicks++
            if (deleteTicks > 18) {
                deletePreviousWord()
                playSoundOnly(KeySoundType.DELETE, 0.55f)
                mainHandler.postDelayed(this, 70L)
            } else {
                deleteOneChar()
                if (deleteTicks % 2 == 1) {
                    playSoundOnly(KeySoundType.DELETE, 0.62f)
                }
                mainHandler.postDelayed(this, 34L)
            }
        }
    }

    private val numberRowKeys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")

    private val alphaRowsEn = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("z", "x", "c", "v", "b", "n", "m")
    )

    private val alphaRowsDe = listOf(
        listOf("q", "w", "e", "r", "t", "z", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("y", "x", "c", "v", "b", "n", "m")
    )

    private val alphaRowsFr = listOf(
        listOf("a", "z", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("q", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("w", "x", "c", "v", "b", "n", "m")
    )

    private val alphaRowsEs = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", "ñ"),
        listOf("z", "x", "c", "v", "b", "n", "m")
    )

    private val alphaRowsHi = listOf(
        listOf("क", "ख", "ग", "घ", "च", "ज", "त", "द", "न", "प"),
        listOf("ब", "भ", "म", "य", "र", "ल", "व", "स", "ह"),
        listOf("अ", "आ", "इ", "उ", "ए", "ओ", "ा")
    )

    private val symbolRows1 = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("-", "/", ":", ";", "(", ")", "$", "&", "@"),
        listOf(".", ",", "?", "!", "'", "\"", "#")
    )

    private val cupertinoSymbolRows1 = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("-", "/", ":", ";", "(", ")", "$", "&", "@", "\""),
        listOf(".", ",", "?", "!", "'")
    )

    private val symbolRows2 = listOf(
        listOf("[", "]", "{", "}", "#", "%", "^", "*", "+", "="),
        listOf("_", "\\", "|", "~", "<", ">", "€", "£", "₹"),
        listOf(".", ",", "?", "!", "'", "`", "°")
    )

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onComputeInsets(outInsets: Insets?) {
        super.onComputeInsets(outInsets)
        if (outInsets == null || !::keyboardDeckFrame.isInitialized) return
        val topAnchor: View = if (::floatingAccessoryBar.isInitialized && floatingAccessoryBar.visibility == View.VISIBLE) {
            floatingAccessoryBar
        } else {
            keyboardDeckFrame
        }
        if (topAnchor.height == 0) return
        topAnchor.getLocationInWindow(tmpInsetsLoc)
        val topY = tmpInsetsLoc[1].coerceAtLeast(0)
        outInsets.contentTopInsets = topY
        outInsets.visibleTopInsets = topY
        outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_VISIBLE
    }

    @SuppressLint("ClickableViewAccessibility", "InflateParams")
    override fun onCreateInputView(): View {
        predictor = WordPredictor(this)
        refreshHotPrefs()
        cachedRecentEmojis = FrostPrefs.getRecentEmojis(this)
        initAudioAndHaptics()
        initClipboardAndOtpWatchers()
        ensureEmojiFontLoaded()

        imeCanvas = layoutInflater.inflate(R.layout.keyboard_view, null) as FrameLayout
        outerRootView = imeCanvas.findViewById(R.id.imeOuterRoot)
        keyboardDeckFrame = imeCanvas.findViewById(R.id.keyboardDeckFrame)
        wallpaperClipContainer = imeCanvas.findViewById(R.id.wallpaperClipContainer)
        ivKeyboardWallpaper = imeCanvas.findViewById(R.id.ivKeyboardWallpaper)
        wallpaperScrim = imeCanvas.findViewById(R.id.wallpaperScrim)
        rootView = imeCanvas.findViewById(R.id.keyboardRoot)
        popupText = imeCanvas.findViewById(R.id.keyPopupOverlay)
        floatingAccessoryBar = imeCanvas.findViewById(R.id.floatingAccessoryBar)
        btnToolbarDone = imeCanvas.findViewById(R.id.btnToolbarDone)
        btnToolbarNext = imeCanvas.findViewById(R.id.btnToolbarNext)
        btnToolbarPrev = imeCanvas.findViewById(R.id.btnToolbarPrev)
        currentTopPadPx = (3 * resources.displayMetrics.density).toInt()

        suggestionBar = rootView.findViewById(R.id.suggestionBar)
        suggestionsRow = rootView.findViewById(R.id.suggestionsRow)
        sugDiv1 = rootView.findViewById(R.id.sugDiv1)
        sugDiv2 = rootView.findViewById(R.id.sugDiv2)
        centerClipContainer = rootView.findViewById(R.id.centerClipContainer)
        centerClipIcon = rootView.findViewById(R.id.centerClipIcon)
        centerClipText = rootView.findViewById(R.id.centerClipText)
        otpPill = rootView.findViewById(R.id.otpPill)
        otpPillLabel = rootView.findViewById(R.id.otpPillLabel)
        otpPillCode = rootView.findViewById(R.id.otpPillCode)

        sugSlots = listOf(
            AnimatedSuggestionSlot(
                rootView.findViewById(R.id.sugSlot1),
                rootView.findViewById(R.id.sug1A),
                rootView.findViewById(R.id.sug1B)
            ),
            AnimatedSuggestionSlot(
                rootView.findViewById(R.id.sugSlot2),
                rootView.findViewById(R.id.sug2A),
                rootView.findViewById(R.id.sug2B)
            ),
            AnimatedSuggestionSlot(
                rootView.findViewById(R.id.sugSlot3),
                rootView.findViewById(R.id.sug3A),
                rootView.findViewById(R.id.sug3B)
            )
        )

        mainKeysContainer = rootView.findViewById(R.id.mainKeysContainer)
        numberPadContainer = rootView.findViewById(R.id.numberPadContainer)
        numPadRows = listOf(
            rootView.findViewById(R.id.numPadRow1),
            rootView.findViewById(R.id.numPadRow2),
            rootView.findViewById(R.id.numPadRow3),
            rootView.findViewById(R.id.numPadRow4)
        )
        btnNumBackAbc = rootView.findViewById(R.id.btnNumBackAbc)
        tvNumPadModeHint = rootView.findViewById(R.id.tvNumPadModeHint)

        emojiDrawerContainer = rootView.findViewById(R.id.emojiDrawerContainer)
        emojiSearchBar = rootView.findViewById(R.id.emojiSearchBar)
        tvEmojiSearchHint = rootView.findViewById(R.id.tvEmojiSearchHint)
        btnClearEmojiSearch = rootView.findViewById(R.id.btnClearEmojiSearch)
        emojiQuickSearchRow = rootView.findViewById(R.id.emojiQuickSearchRow)
        emojiSearchChips = rootView.findViewById(R.id.emojiSearchChips)
        tvEmojiCategoryTitle = rootView.findViewById(R.id.tvEmojiCategoryTitle)

        numberRow = rootView.findViewById(R.id.numberRow)
        row1 = rootView.findViewById(R.id.row1)
        row2 = rootView.findViewById(R.id.row2)
        row3Container = rootView.findViewById(R.id.row3Container)
        row3 = rootView.findViewById(R.id.row3)
        row4Container = rootView.findViewById(R.id.row4Container)
        bottomUtilityBar = rootView.findViewById(R.id.bottomUtilityBar)

        btnShiftContainer = rootView.findViewById(R.id.btnShiftContainer)
        btnBackspace = rootView.findViewById(R.id.btnBackspace)
        btnSymbols = rootView.findViewById(R.id.btnSymbols)
        btnEmojiKey = rootView.findViewById(R.id.btnEmojiKey)
        btnComma = rootView.findViewById(R.id.btnComma)
        btnSpace = rootView.findViewById(R.id.btnSpace)
        txtSpaceLang = rootView.findViewById(R.id.txtSpaceLang)
        btnPeriod = rootView.findViewById(R.id.btnPeriod)
        btnReturnContainer = rootView.findViewById(R.id.btnReturnContainer)
        imgReturn = rootView.findViewById(R.id.imgReturn)
        txtReturnLabel = rootView.findViewById(R.id.txtReturnLabel)
        btnEmoji = rootView.findViewById(R.id.btnEmoji)
        btnMic = rootView.findViewById(R.id.btnMic)
        btnEmojiBackAbc = rootView.findViewById(R.id.btnEmojiBackAbc)
        btnEmojiBackspace = rootView.findViewById(R.id.btnEmojiBackspace)
        btnEmojiMic = rootView.findViewById(R.id.btnEmojiMic)
        imgShift = rootView.findViewById(R.id.imgShift)
        txtShiftSymbol = rootView.findViewById(R.id.txtShiftSymbol)
        emojiGrid = rootView.findViewById(R.id.emojiGrid)
        emojiCategoryTabs = rootView.findViewById(R.id.emojiCategoryTabs)

        setupEdgeToEdgeInsets()
        setupPopupBubble()
        setupClipboardPillGestures()
        setupOtpPillGestures()
        buildNumberRow()
        buildKeyRows()
        setupSuggestionClicks()
        setupControlKeys()
        setupEmojiDrawer()

        adaptToTypingField(currentInputEditorInfo)
        applySizingAndAppearance(force = true)
        checkClipboardAndOtpPills(animateBar = false)
        updateSuggestions(immediate = true, animateBar = false)
        return imeCanvas
    }

    override fun onWindowShown() {
        super.onWindowShown()
        refreshHotPrefs()
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastCacheRefreshMs > 1200L) {
            lastCacheRefreshMs = nowMs
            predictor.refreshCache()
        }
        ensureSoundPackLoaded()
        ensureEmojiFontLoaded()
        applySizingAndAppearance(force = false)
        checkClipboardAndOtpPills(animateBar = false)
        animateKeyboardOpen()
        mainHandler.postDelayed({ if (::rootView.isInitialized) checkClipboardAndOtpPills(animateBar = true) }, 140L)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        refreshHotPrefs()
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastCacheRefreshMs > 1200L) {
            lastCacheRefreshMs = nowMs
            predictor.refreshCache()
        }
        ensureSoundPackLoaded()
        ensureEmojiFontLoaded()
        clearActivePressedKey()
        lastAutoSpaceInserted = false
        toolbarPrevEngaged = false
        if (isEmojiOpen) toggleEmojiDrawer(false)
        userForcedAlphaOnNumField = false
        mode = KeyboardMode.ALPHA
        btnSymbols.text = "123"
        adaptToTypingField(info)
        buildKeyRows()
        applySizingAndAppearance(force = false)
        checkAutoCapitalize(info)
        checkClipboardAndOtpPills(animateBar = false)
        updateSuggestions(immediate = true, animateBar = false)
        mainHandler.postDelayed({ if (::rootView.isInitialized) checkClipboardAndOtpPills(animateBar = true) }, 140L)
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
            updateSuggestions(immediate = false, animateBar = true)
        }
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        clearActivePressedKey()
        dismissPopupImmediately()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        clearActivePressedKey()
        dismissPopupImmediately()
        sugBarAnimator?.cancel()
        mainHandler.removeCallbacks(deleteRunnable)
        suggestRunnable?.let { mainHandler.removeCallbacks(it) }
    }

    override fun onDestroy() {
        super.onDestroy()
        predictExecutor.shutdownNow()
        sugBarAnimator?.cancel()
        try {
            clipboardManager?.removePrimaryClipChangedListener(clipListener)
        } catch (_: Exception) {
        }
        try {
            unregisterReceiver(otpReceiver)
        } catch (_: Exception) {
        }
        try {
            soundPool?.release()
        } catch (_: Exception) {
        }
        soundPool = null
        cachedWallpaperBitmap?.recycle()
        cachedWallpaperBitmap = null
        cachedInWindowBlurBitmap?.recycle()
        cachedInWindowBlurBitmap = null
    }

    private fun refreshHotPrefs() {
        val vibMs = FrostPrefs.getVibrationMs(this).toLong()
        val effTheme = FrostPrefs.resolveEffectiveTheme(this)
        hot = HotPrefs(
            soundEnabled = FrostPrefs.isSoundEnabled(this),
            soundVol = FrostPrefs.getSoundVolume(this) / 100f,
            hapticsEnabled = FrostPrefs.isHapticsEnabled(this),
            vibMs = vibMs,
            popupsEnabled = FrostPrefs.isPopupsEnabled(this),
            doubleSpacePeriod = FrostPrefs.isDoubleSpacePeriod(this),
            spaceCursorSwipe = FrostPrefs.isSpaceCursorSwipe(this),
            smartFieldAdapt = FrostPrefs.isSmartFieldAdaptEnabled(this),
            accessoryToolbarEnabled = FrostPrefs.isAccessoryToolbarEnabled(this),
            emojiKeyOnRow4 = FrostPrefs.isEmojiKeyOnRow4Enabled(this),
            autoCap = FrostPrefs.isAutoCapEnabled(this),
            snippetsAutoExpand = FrostPrefs.isSnippetsAutoExpand(this),
            autoHideSugBar = FrostPrefs.isAutoHideSugBarEnabled(this),
            longPressNumbers = FrostPrefs.isLongPressNumbersEnabled(this),
            smartPunctSpace = FrostPrefs.isSmartPunctSpaceEnabled(this),
            boldText = FrostPrefs.isBoldTextEnabled(this),
            isLight = FrostPrefs.isLightTheme(this),
            isIosPro = FrostPrefs.isIosProLayout(this),
            isCupertino = FrostPrefs.isCupertinoVideoLayout(this),
            showSubHints = FrostPrefs.isShowSubHintsEnabled(this),
            effectiveTheme = effTheme,
            keyFontSp = FrostPrefs.getKeyFontSp(this).toFloat(),
            sugHeightDp = FrostPrefs.getSugHeightDp(this),
            kbCornerRadiusDp = FrostPrefs.getEffectiveKbCornerRadiusDp(this),
            kbBottomCornerRadiusDp = FrostPrefs.getEffectiveKbBottomCornerRadiusDp(this),
            ios27GlassSheen = FrostPrefs.isIos27GlassSheenEnabled(this),
            blueEnterAlways = FrostPrefs.isBlueEnterAlwaysEnabled(this),
            darkKeyTint = FrostPrefs.isDarkKeyTintEnabled(this),
            keyTintOpacity = FrostPrefs.getKeyTintOpacity(this),
            keyBorderRim = FrostPrefs.isKeyBorderRimEnabled(this),
            blurEngineMode = FrostPrefs.getBlurEngineMode(this),
            wallpaperActive = FrostPrefs.isWallpaperEnabled(this) && FrostPrefs.getWallpaperPath(this).let { it.isNotBlank() && File(it).exists() },
            keyFontWeight = FrostPrefs.getKeyFontWeight(this),
            sugBarEnabled = FrostPrefs.isSugBarVisibleEnabled(this),
            bottomUtilityBarEnabled = FrostPrefs.isBottomUtilityBarEnabled(this),
            animMaster = FrostPrefs.isAnimationsMasterEnabled(this),
            animSpeedFactor = FrostPrefs.getAnimSpeedPct(this) / 100f,
            keyPressAnim = if (FrostPrefs.isKeyPressAnimEnabled(this)) FrostPrefs.getKeyPressAnim(this) else "off",
            keyPopupAnim = if (FrostPrefs.isKeyPopupAnimEnabled(this)) FrostPrefs.getKeyPopupAnim(this) else "instant",
            sugAnim = if (FrostPrefs.isSugAnimEnabled(this)) FrostPrefs.getSuggestionsAnim(this) else "off",
            drawerAnim = if (FrostPrefs.isDrawerAnimEnabled(this)) FrostPrefs.getDrawersAnim(this) else "off",
            pillAnim = if (FrostPrefs.isPillAnimEnabled(this)) FrostPrefs.getPillsAnim(this) else "off",
            modeTransAnim = FrostPrefs.isModeTransAnimEnabled(this)
        )
        cachedUiRegularTf = FrostFontHelper.getRegular(this)
        cachedUiMediumTf = FrostFontHelper.getMedium(this)
        cachedKeyTf = FrostFontHelper.getKeyTypeface(this)
        activeThemeSpec = FrostThemeCatalog.resolveKeyboardThemeSpec(this, effTheme)
        try {
            cachedLetterVib = VibrationEffect.createOneShot(vibMs, 130)
            cachedModVib = VibrationEffect.createOneShot(vibMs, 160)
        } catch (_: Exception) {
            cachedLetterVib = null
            cachedModVib = null
        }
    }

    // --- Apple iOS 27 Fluid Motion Engine (Zero-Lag, Zero-Allocation) ---
    private fun animDur(baseMs: Long): Long = (baseMs * hot.animSpeedFactor).toLong().coerceIn(16L, 420L)

    private fun animateKeyboardOpen() {
        if (!hot.animMaster || !hot.modeTransAnim || !::keyboardDeckFrame.isInitialized) return
        val d = resources.displayMetrics.density
        keyboardDeckFrame.animate().cancel()
        keyboardDeckFrame.translationY = 12f * d
        keyboardDeckFrame.scaleX = 0.99f
        keyboardDeckFrame.scaleY = 0.99f
        keyboardDeckFrame.alpha = 0.86f
        keyboardDeckFrame.animate()
            .translationY(0f)
            .scaleX(1f)
            .scaleY(1f)
            .alpha(1f)
            .setDuration(animDur(175L))
            .setInterpolator(sheetInterpolator)
            .start()
    }

    private fun animateModeSwitchWave() {
        if (!hot.animMaster || !hot.modeTransAnim) return
        val d = resources.displayMetrics.density
        val rows = listOf(row1, row2, row3)
        rows.forEachIndexed { idx, row ->
            row.animate().cancel()
            row.alpha = 0.62f
            row.scaleX = 0.965f
            row.scaleY = 0.965f
            row.translationY = 4f * d
            row.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationY(0f)
                .setStartDelay((idx * 14L))
                .setDuration(animDur(140L))
                .setInterpolator(snappyInterpolator)
                .start()
        }
    }

    private fun animateKeyDown(v: View) {
        if (!hot.animMaster) return
        when (hot.keyPressAnim) {
            "ios_crisp" -> {
                v.animate().cancel()
                v.animate().scaleX(0.96f).scaleY(0.95f).setDuration(animDur(32L)).setInterpolator(decelInterpolator).start()
            }
            "liquid_bounce" -> {
                v.animate().cancel()
                v.animate().scaleX(0.91f).scaleY(0.89f).setDuration(animDur(38L)).setInterpolator(decelInterpolator).start()
            }
            "glass_glow" -> {
                v.animate().cancel()
                v.animate().alpha(0.76f).scaleX(0.97f).scaleY(0.97f).setDuration(animDur(30L)).setInterpolator(decelInterpolator).start()
            }
            "ripple_lift" -> {
                v.animate().cancel()
                v.animate().translationY(-2.4f * resources.displayMetrics.density).scaleX(0.97f).scaleY(0.97f).setDuration(animDur(38L)).setInterpolator(decelInterpolator).start()
            }
        }
    }

    private fun animateKeyUp(v: View) {
        if (!hot.animMaster || hot.keyPressAnim == "off") {
            if (v.scaleX != 1f || v.scaleY != 1f || v.translationY != 0f || v.alpha != 1f) {
                v.scaleX = 1f; v.scaleY = 1f; v.translationY = 0f; v.alpha = 1f
            }
            return
        }
        v.animate().cancel()
        when (hot.keyPressAnim) {
            "liquid_bounce" -> {
                v.animate().scaleX(1f).scaleY(1f).translationY(0f).alpha(1f).setDuration(animDur(125L)).setInterpolator(springInterpolator).start()
            }
            "ripple_lift" -> {
                v.animate().scaleX(1f).scaleY(1f).translationY(0f).alpha(1f).setDuration(animDur(115L)).setInterpolator(softSpringInterpolator).start()
            }
            else -> {
                v.animate().scaleX(1f).scaleY(1f).translationY(0f).alpha(1f).setDuration(animDur(110L)).setInterpolator(snappyInterpolator).start()
            }
        }
    }

    private fun animatePillShow(pill: View, animate: Boolean) {
        pill.animate().cancel()
        pill.translationX = 0f
        pill.translationY = 0f
        pill.scaleX = 1f
        pill.scaleY = 1f
        pill.alpha = 1f
        pill.visibility = View.VISIBLE
        if (!animate || !hot.animMaster || hot.pillAnim == "off") return

        val d = resources.displayMetrics.density
        when (hot.pillAnim) {
            "spring_pop" -> {
                pill.scaleX = 0.80f; pill.scaleY = 0.80f; pill.alpha = 0f
                pill.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(animDur(180L)).setInterpolator(softSpringInterpolator).start()
            }
            "drop_in" -> {
                pill.translationY = -12f * d; pill.alpha = 0f
                pill.animate().translationY(0f).alpha(1f).setDuration(animDur(155L)).setInterpolator(decelInterpolator).start()
            }
            "liquid_fade" -> {
                pill.scaleX = 0.92f; pill.scaleY = 0.92f; pill.alpha = 0f
                pill.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(animDur(145L)).setInterpolator(decelInterpolator).start()
            }
        }
    }

    private fun animateDrawerReveal(view: View) {
        view.animate().cancel()
        view.alpha = 1f
        view.translationY = 0f
        view.scaleX = 1f
        view.scaleY = 1f
        if (!hot.animMaster || hot.drawerAnim == "off") return

        val d = resources.displayMetrics.density
        when (hot.drawerAnim) {
            "ios_smooth" -> {
                view.alpha = 0f; view.translationY = 14f * d
                view.animate().alpha(1f).translationY(0f).setDuration(animDur(155L)).setInterpolator(decelInterpolator).start()
            }
            "liquid_spring" -> {
                view.alpha = 0f; view.translationY = 20f * d; view.scaleX = 0.96f; view.scaleY = 0.96f
                view.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f).setDuration(animDur(210L)).setInterpolator(softSpringInterpolator).start()
            }
            "zoom_fade" -> {
                view.alpha = 0f; view.scaleX = 0.95f; view.scaleY = 0.95f
                view.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(animDur(150L)).setInterpolator(decelInterpolator).start()
            }
        }
    }

    // --- Smooth Auto-Collapsing Suggestion Bar ("going down when theres no words suggested") ---
    private fun shouldSuggestionBarBeVisible(): Boolean {
        if (isEmojiOpen) return false
        if (otpPill.visibility == View.VISIBLE || !activeClipText.isNullOrEmpty()) return true
        // Stays permanently visible whenever enabled (never auto-hides on empty words)
        return hot.sugBarEnabled
    }

    private fun syncSuggestionBarVisibility(animate: Boolean) {
        if (!::suggestionBar.isInitialized) return
        val shouldExpand = shouldSuggestionBarBeVisible()
        val d = resources.displayMetrics.density
        val targetH = if (shouldExpand) (hot.sugHeightDp * d).toInt() else 0
        val targetBottomMargin = if (shouldExpand) (4 * d).toInt() else 0
        val targetTopPad = if (shouldExpand) (3 * d).toInt() else (8 * d).toInt()

        val lp = suggestionBar.layoutParams as? LinearLayout.LayoutParams ?: return

        // CRITICAL FIX: Never restart or cancel an animation that is ALREADY heading toward the same target state!
        // Previously, rapid typing re-entered this method mid-animation and kept resetting alpha to 0f on every tap!
        if (shouldExpand == isSugBarExpanded) {
            if (sugBarAnimator?.isRunning == true) return
            val expectedVis = if (shouldExpand) View.VISIBLE else View.GONE
            if (lp.height == targetH && suggestionBar.visibility == expectedVis) {
                if (shouldExpand && suggestionBar.alpha < 1f) {
                    suggestionBar.alpha = 1f
                    suggestionBar.translationY = 0f
                }
                return
            }
        }

        isSugBarExpanded = shouldExpand
        sugBarAnimator?.cancel()
        sugBarAnimator = null

        if (!animate || !hot.animMaster || hot.drawerAnim == "off") {
            lp.height = targetH
            lp.bottomMargin = targetBottomMargin
            suggestionBar.layoutParams = lp
            suggestionBar.alpha = if (shouldExpand) 1f else 0f
            suggestionBar.translationY = 0f
            suggestionBar.visibility = if (shouldExpand) View.VISIBLE else View.GONE
            currentTopPadPx = targetTopPad
            applyRootPadding()
            return
        }

        val wasGone = suggestionBar.visibility == View.GONE
        val startH = if (wasGone) 0 else lp.height.coerceAtLeast(0)
        val startMargin = if (wasGone) 0 else lp.bottomMargin
        val startPad = currentTopPadPx
        val startAlpha = if (wasGone) 0f else suggestionBar.alpha.coerceIn(0f, 1f)
        val targetAlpha = if (shouldExpand) 1f else 0f
        val slideOffset = 8f * d
        val startTransY = if (wasGone && shouldExpand) slideOffset else suggestionBar.translationY
        val targetTransY = if (shouldExpand) 0f else slideOffset

        if (shouldExpand) {
            suggestionBar.visibility = View.VISIBLE
            suggestionBar.alpha = startAlpha
            suggestionBar.translationY = startTransY
        }

        var wasCancelled = false
        sugBarAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 145L
            interpolator = decelInterpolator
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                lp.height = (startH + (targetH - startH) * f).toInt()
                lp.bottomMargin = (startMargin + (targetBottomMargin - startMargin) * f).toInt()
                suggestionBar.layoutParams = lp
                suggestionBar.alpha = startAlpha + (targetAlpha - startAlpha) * f
                suggestionBar.translationY = startTransY + (targetTransY - startTransY) * f
                currentTopPadPx = (startPad + (targetTopPad - startPad) * f).toInt()
                applyRootPadding()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationCancel(animation: Animator) {
                    wasCancelled = true
                }

                override fun onAnimationEnd(animation: Animator) {
                    // CRITICAL FIX: A cancelled collapse animation must NEVER hide a newly expanding bar!
                    if (wasCancelled) return
                    sugBarAnimator = null
                    lp.height = targetH
                    lp.bottomMargin = targetBottomMargin
                    suggestionBar.layoutParams = lp
                    if (!shouldExpand) {
                        suggestionBar.visibility = View.GONE
                        suggestionBar.alpha = 0f
                        suggestionBar.translationY = 0f
                    } else {
                        suggestionBar.visibility = View.VISIBLE
                        suggestionBar.alpha = 1f
                        suggestionBar.translationY = 0f
                    }
                    currentTopPadPx = targetTopPad
                    applyRootPadding()
                    if (FrostPrefs.isTransparencyEnabled(this@FrostKeyboardService)) {
                        applyWindowThemeAndBlur(force = false)
                    }
                }
            })
            start()
        }
    }

    // --- Smart Field Adaptation Logic (v10) ---
    private fun adaptToTypingField(info: EditorInfo?) {
        val smartEnabled = hot.smartFieldAdapt
        fieldProfile = if (smartEnabled) detectFieldProfile(info) else FieldProfile.NORMAL
        currentActionSpec = detectActionSpec(info, smartEnabled)

        val wantsNumPad = smartEnabled &&
            !userForcedAlphaOnNumField &&
            (fieldProfile == FieldProfile.NUMBER || fieldProfile == FieldProfile.PHONE || fieldProfile == FieldProfile.DATETIME)

        isNumberPadOpen = wantsNumPad
        if (::mainKeysContainer.isInitialized) {
            if (!isEmojiOpen) {
                mainKeysContainer.visibility = if (isNumberPadOpen) View.GONE else View.VISIBLE
                numberPadContainer.visibility = if (isNumberPadOpen) View.VISIBLE else View.GONE
            }
            if (isNumberPadOpen) {
                buildAdaptiveNumberPad()
            }
            updateActionKeyVisuals()
        updateAccessoryToolbarAppearance()
            updateAccessoryToolbarState(info)
        }
    }

    private fun detectFieldProfile(info: EditorInfo?): FieldProfile {
        val inputType = info?.inputType ?: return FieldProfile.NORMAL
        if (inputType == InputType.TYPE_NULL) return FieldProfile.NO_SUGGESTIONS

        val klass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val flags = inputType and InputType.TYPE_MASK_FLAGS

        return when (klass) {
            InputType.TYPE_CLASS_PHONE -> FieldProfile.PHONE
            InputType.TYPE_CLASS_DATETIME -> FieldProfile.DATETIME
            InputType.TYPE_CLASS_NUMBER -> FieldProfile.NUMBER
            InputType.TYPE_CLASS_TEXT -> {
                when {
                    variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                        variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                        variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD -> FieldProfile.PASSWORD
                    variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                        variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> FieldProfile.EMAIL
                    variation == InputType.TYPE_TEXT_VARIATION_URI ||
                        variation == InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT -> FieldProfile.URL
                    (flags and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0 -> FieldProfile.NO_SUGGESTIONS
                    else -> FieldProfile.NORMAL
                }
            }
            else -> FieldProfile.NORMAL
        }
    }

    private fun detectActionSpec(info: EditorInfo?, smartEnabled: Boolean): ActionButtonSpec {
        val alwaysBlue = hot.blueEnterAlways
        if (info == null || !smartEnabled) {
            return ActionButtonSpec(
                EditorInfo.IME_ACTION_NONE,
                alwaysBlue,
                if (alwaysBlue) R.drawable.ic_action_check else R.drawable.ic_return,
                null
            )
        }
        val imeOptions = info.imeOptions
        val action = imeOptions and EditorInfo.IME_MASK_ACTION
        val noEnterAction = (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        val isMultiLine = (info.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0

        if (noEnterAction || isMultiLine) {
            val icon = if (alwaysBlue && (action == EditorInfo.IME_ACTION_DONE || action == EditorInfo.IME_ACTION_NONE)) {
                R.drawable.ic_action_check
            } else {
                R.drawable.ic_return
            }
            return ActionButtonSpec(EditorInfo.IME_ACTION_NONE, alwaysBlue, icon, null)
        }

        val customLabel = info.actionLabel?.toString()?.trim()
        if (!customLabel.isNullOrEmpty() && customLabel.length <= 8) {
            return ActionButtonSpec(action, true, null, customLabel)
        }

        return when (action) {
            EditorInfo.IME_ACTION_SEARCH -> ActionButtonSpec(action, true, R.drawable.ic_action_search, null)
            EditorInfo.IME_ACTION_SEND -> ActionButtonSpec(action, true, R.drawable.ic_action_send, null)
            EditorInfo.IME_ACTION_GO -> ActionButtonSpec(action, true, null, "Go")
            EditorInfo.IME_ACTION_DONE -> ActionButtonSpec(action, true, R.drawable.ic_action_check, null)
            EditorInfo.IME_ACTION_NEXT -> ActionButtonSpec(action, alwaysBlue, null, "Next")
            EditorInfo.IME_ACTION_PREVIOUS -> ActionButtonSpec(action, alwaysBlue, null, "Prev")
            else -> ActionButtonSpec(
                EditorInfo.IME_ACTION_NONE,
                alwaysBlue,
                if (alwaysBlue) R.drawable.ic_action_check else R.drawable.ic_return,
                null
            )
        }
    }

    private fun isSensitiveOrNoSuggestField(): Boolean {
        val inputType = currentInputEditorInfo?.inputType ?: 0
        val isNumPass = (inputType and InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_NUMBER &&
            (inputType and InputType.TYPE_MASK_VARIATION) == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        return fieldProfile == FieldProfile.PASSWORD ||
            fieldProfile == FieldProfile.NO_SUGGESTIONS ||
            fieldProfile == FieldProfile.NUMBER ||
            fieldProfile == FieldProfile.PHONE ||
            fieldProfile == FieldProfile.DATETIME ||
            isNumPass
    }

    private fun updateActionKeyVisuals() {
        if (!::btnReturnContainer.isInitialized) return
        val d = resources.displayMetrics.density
        val radiusPx = FrostPrefs.getKeyRadiusDp(this) * d
        val theme = hot.effectiveTheme
        val isLight = hot.isLight
        val spec = currentActionSpec

        txtReturnLabel.typeface = cachedUiMediumTf

        if (spec.isAccentBlue) {
            btnReturnContainer.background = createAccentBlueKeyDrawable(radiusPx)
            if (spec.iconRes != null) {
                imgReturn.visibility = View.VISIBLE
                txtReturnLabel.visibility = View.GONE
                val iconFg = if (FrostThemeCatalog.isColorLight(activeThemeSpec?.accentKey ?: Color.parseColor("#0090FD"))) Color.parseColor("#141518") else Color.WHITE
                imgReturn.setImageResource(spec.iconRes)
                imgReturn.setColorFilter(iconFg, PorterDuff.Mode.SRC_IN)
            } else {
                imgReturn.visibility = View.GONE
                txtReturnLabel.visibility = View.VISIBLE
                val labelFg = if (FrostThemeCatalog.isColorLight(activeThemeSpec?.accentKey ?: Color.parseColor("#0090FD"))) Color.parseColor("#141518") else Color.WHITE
                txtReturnLabel.text = spec.label ?: "Go"
                txtReturnLabel.setTextColor(labelFg)
            }
        } else {
            btnReturnContainer.background = obtainKeyDrawable(radiusPx, isAction = true, theme = theme, insetH = 0)
            val fg = if (hot.wallpaperActive || !isLight || (theme == "BlurGlassLight" && hot.darkKeyTint)) Color.WHITE else Color.parseColor("#1C1D22")
            if (spec.iconRes != null) {
                imgReturn.visibility = View.VISIBLE
                txtReturnLabel.visibility = View.GONE
                imgReturn.setImageResource(spec.iconRes)
                imgReturn.setColorFilter(fg, PorterDuff.Mode.SRC_IN)
            } else {
                imgReturn.visibility = View.GONE
                txtReturnLabel.visibility = View.VISIBLE
                txtReturnLabel.text = spec.label ?: "Next"
                txtReturnLabel.setTextColor(fg)
            }
        }
    }

    private fun createAccentBlueKeyDrawable(radiusPx: Float): Drawable {
        val d = resources.displayMetrics.density
        val accentBase = activeThemeSpec?.accentKey ?: Color.parseColor("#0090FD")
        val accentTop = FrostThemeCatalog.lighten(accentBase, 0.06f)
        val accentShadow = FrostThemeCatalog.darken(accentBase, 0.48f)
        val accentPressed = FrostThemeCatalog.darken(accentBase, 0.78f)

        val normal = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(accentTop, accentBase)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
        }
        val shadow = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx + 0.3f * d
            setColor(accentShadow)
        }
        val layeredNormal = LayerDrawable(arrayOf(shadow, normal)).apply {
            setLayerInset(0, 0, (1f * d).toInt(), 0, 0)
            setLayerInset(1, 0, 0, 0, (1f * d).toInt())
        }
        val pressed = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(accentPressed)
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressed)
            addState(intArrayOf(), layeredNormal)
        }
    }

    private fun executeDynamicReturnAction() {
        lastAutoSpaceInserted = false
        toolbarPrevEngaged = false
        if (!isSensitiveOrNoSuggestField()) {
            learnWordBeforeCursor()
        }
        val ic = currentInputConnection ?: return
        val spec = currentActionSpec
        if (spec.imeAction != EditorInfo.IME_ACTION_NONE && spec.imeAction != EditorInfo.IME_ACTION_UNSPECIFIED) {
            val handled = ic.performEditorAction(spec.imeAction)
            if (!handled) {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
        checkAutoCapitalize(currentInputEditorInfo)
        updateSuggestions(immediate = false, animateBar = true)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildAdaptiveNumberPad() {
        val d = resources.displayMetrics.density
        val radiusPx = FrostPrefs.getKeyRadiusDp(this) * d
        val theme = hot.effectiveTheme
        val isLight = hot.isLight
        val fgColor = if (isLight) Color.parseColor("#141518") else Color.WHITE
        val iconTint = if (isLight) Color.parseColor("#1C1D22") else Color.WHITE
        val gap = (3.5f * d).toInt()
        val rowH = ((FrostPrefs.getKeyHeightDp(this) + 4) * d).toInt()

        tvNumPadModeHint.text = when (fieldProfile) {
            FieldProfile.PHONE -> "Phone Pad"
            FieldProfile.DATETIME -> "Date & Time Pad"
            else -> "Number Pad"
        }
        tvNumPadModeHint.typeface = cachedUiRegularTf
        tvNumPadModeHint.setTextColor(if (isLight) Color.parseColor("#6E737D") else Color.parseColor("#8A8D96"))
        btnNumBackAbc.typeface = cachedUiMediumTf
        btnNumBackAbc.setTextColor(fgColor)

        val rightTop1 = when (fieldProfile) {
            FieldProfile.PHONE -> "+"
            FieldProfile.DATETIME -> "/"
            else -> "-"
        }
        val rightTop2 = when (fieldProfile) {
            FieldProfile.PHONE -> "-"
            FieldProfile.DATETIME -> ":"
            else -> "."
        }
        val botLeft = when (fieldProfile) {
            FieldProfile.PHONE -> "*"
            FieldProfile.DATETIME -> "-"
            else -> ","
        }
        val botRight = when (fieldProfile) {
            FieldProfile.PHONE -> "#"
            FieldProfile.DATETIME -> " "
            else -> " "
        }

        val gridSpec = listOf(
            listOf("1", "2", "3", rightTop1),
            listOf("4", "5", "6", rightTop2),
            listOf("7", "8", "9", "__BACK__"),
            listOf(botLeft, "0", botRight, "__ACTION__")
        )

        numPadRows.forEachIndexed { rIdx, rowLayout ->
            rowLayout.removeAllViews()
            (rowLayout.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
                lp.height = rowH
                rowLayout.layoutParams = lp
            }
            gridSpec[rIdx].forEachIndexed { cIdx, token ->
                val isSideCol = cIdx == 3
                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, if (isSideCol) 0.92f else 1f)

                when (token) {
                    "__BACK__" -> {
                        val backBtn = ImageButton(this).apply {
                            setImageResource(R.drawable.ic_backspace)
                            setColorFilter(iconTint, PorterDuff.Mode.SRC_IN)
                            scaleType = ImageView.ScaleType.CENTER_INSIDE
                            background = obtainKeyDrawable(radiusPx, isAction = true, theme = theme, insetH = gap)
                            contentDescription = "Backspace"
                            layoutParams = lp
                        }
                        attachBackspaceTouch(backBtn)
                        rowLayout.addView(backBtn)
                    }
                    "__ACTION__" -> {
                        val spec = currentActionSpec
                        val actionBox = FrameLayout(this).apply {
                            layoutParams = lp
                            isClickable = true
                            isFocusable = true
                            val rawBg = if (spec.isAccentBlue) {
                                createAccentBlueKeyDrawable(radiusPx)
                            } else {
                                obtainKeyDrawable(radiusPx, isAction = true, theme = theme, insetH = 0)
                            }
                            background = InsetDrawable(rawBg, gap, 0, gap, 0)
                        }
                        if (spec.iconRes != null) {
                            val iv = ImageView(this).apply {
                                setImageResource(spec.iconRes)
                                setColorFilter(if (spec.isAccentBlue) Color.WHITE else iconTint, PorterDuff.Mode.SRC_IN)
                                layoutParams = FrameLayout.LayoutParams((20 * d).toInt(), (20 * d).toInt(), Gravity.CENTER)
                            }
                            actionBox.addView(iv)
                        } else {
                            val tv = TextView(this).apply {
                                text = spec.label ?: "Done"
                                textSize = 15f
                                typeface = cachedUiMediumTf
                                setTextColor(if (spec.isAccentBlue) Color.WHITE else fgColor)
                                gravity = Gravity.CENTER
                                layoutParams = FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    FrameLayout.LayoutParams.MATCH_PARENT
                                )
                            }
                            actionBox.addView(tv)
                        }
                        actionBox.setOnTouchListener { v, event ->
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN -> {
                                    v.isPressed = true
                                    performFeedback(v, KeySoundType.MODIFIER)
                                    true
                                }
                                MotionEvent.ACTION_UP -> {
                                    v.isPressed = false
                                    executeDynamicReturnAction()
                                    true
                                }
                                MotionEvent.ACTION_CANCEL -> {
                                    v.isPressed = false
                                    true
                                }
                                else -> false
                            }
                        }
                        rowLayout.addView(actionBox)
                    }
                    else -> {
                        val displayLabel = if (token == " ") "␣" else token
                        val isActionStyle = isSideCol || (rIdx == 3 && (cIdx == 0 || cIdx == 2))
                        val tv = TextView(this).apply {
                            text = displayLabel
                            textSize = if (token in listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9")) 23f else 20f
                            typeface = cachedUiRegularTf
                            includeFontPadding = false
                            setTextColor(fgColor)
                            gravity = Gravity.CENTER
                            background = obtainKeyDrawable(radiusPx, isAction = isActionStyle, theme = theme, insetH = gap)
                            isClickable = true
                            isFocusable = true
                            layoutParams = lp
                            setOnTouchListener { v, event ->
                                when (event.actionMasked) {
                                    MotionEvent.ACTION_DOWN -> {
                                        v.isPressed = true
                                        performFeedback(v, KeySoundType.LETTER)
                                        true
                                    }
                                    MotionEvent.ACTION_UP -> {
                                        v.isPressed = false
                                        currentInputConnection?.commitText(token, 1)
                                        true
                                    }
                                    MotionEvent.ACTION_CANCEL -> {
                                        v.isPressed = false
                                        true
                                    }
                                    else -> false
                                }
                            }
                        }
                        rowLayout.addView(tv)
                    }
                }
            }
        }
    }

    private fun ensureEmojiFontLoaded() {
        val enabled = FrostPrefs.isIosEmojiEnabled(this)
        val customPath = FrostPrefs.getCustomEmojiFontPath(this)
        val key = "$enabled|$customPath"
        if (key == loadedEmojiFontKey) return
        loadedEmojiFontKey = key

        if (!enabled) {
            emojiTypeface = null
            return
        }

        if (customPath.isNotBlank()) {
            val f = File(customPath)
            if (f.exists()) {
                try {
                    emojiTypeface = Typeface.createFromFile(f)
                    return
                } catch (_: Exception) {
                }
            }
        }

        try {
            val assetList = assets.list("fonts")
            if (assetList != null && "AppleColorEmoji.ttf" in assetList) {
                emojiTypeface = Typeface.createFromAsset(assets, "fonts/AppleColorEmoji.ttf")
                return
            }
        } catch (_: Exception) {
        }

        emojiTypeface = null
    }

    private fun initAudioAndHaptics() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(10)
            .setAudioAttributes(attrs)
            .build()
        ensureSoundPackLoaded()

        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun ensureSoundPackLoaded() {
        val sp = soundPool ?: return
        val desiredPack = FrostPrefs.getSoundPack(this)
        val cClick = FrostPrefs.getCustomSoundPath(this)
        val cDel = FrostPrefs.getCustomDeleteSoundPath(this)
        val cMod = FrostPrefs.getCustomModSoundPath(this)
        val key = "$desiredPack|$cClick|$cDel|$cMod"
        if (key == loadedSoundKey && soundClickId != 0) return

        if (soundClickId != 0) sp.unload(soundClickId)
        if (soundDeleteId != 0 && soundDeleteId != soundClickId) sp.unload(soundDeleteId)
        if (soundModifierId != 0 && soundModifierId != soundClickId && soundModifierId != soundDeleteId) sp.unload(soundModifierId)
        loadedSoundKey = key

        if (desiredPack == "custom") {
            soundClickId = if (cClick.isNotBlank() && File(cClick).exists()) {
                sp.load(cClick, 1)
            } else {
                sp.load(this, R.raw.snd_ios_letter, 1)
            }
            soundDeleteId = if (cDel.isNotBlank() && File(cDel).exists()) {
                sp.load(cDel, 1)
            } else if (cClick.isNotBlank() && File(cClick).exists()) {
                soundClickId
            } else {
                sp.load(this, R.raw.snd_ios_delete, 1)
            }
            soundModifierId = if (cMod.isNotBlank() && File(cMod).exists()) {
                sp.load(cMod, 1)
            } else if (cClick.isNotBlank() && File(cClick).exists()) {
                soundClickId
            } else {
                sp.load(this, R.raw.snd_ios_modifier, 1)
            }
            return
        }

        when (desiredPack) {
            "soft" -> {
                soundClickId = sp.load(this, R.raw.snd_soft_letter, 1)
                soundDeleteId = sp.load(this, R.raw.snd_soft_delete, 1)
                soundModifierId = sp.load(this, R.raw.snd_soft_modifier, 1)
            }
            "mech" -> {
                soundClickId = sp.load(this, R.raw.snd_mech_letter, 1)
                soundDeleteId = sp.load(this, R.raw.snd_mech_delete, 1)
                soundModifierId = sp.load(this, R.raw.snd_mech_modifier, 1)
            }
            else -> {
                soundClickId = sp.load(this, R.raw.snd_ios_letter, 1)
                soundDeleteId = sp.load(this, R.raw.snd_ios_delete, 1)
                soundModifierId = sp.load(this, R.raw.snd_ios_modifier, 1)
            }
        }
    }

    private fun initClipboardAndOtpWatchers() {
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        try {
            clipboardManager?.addPrimaryClipChangedListener(clipListener)
        } catch (_: Exception) {
        }
        try {
            ContextCompat.registerReceiver(
                this,
                otpReceiver,
                IntentFilter(OtpNotificationListener.ACTION_OTP_RECEIVED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        } catch (_: Exception) {
        }
    }

    private fun showOtpPill(code: String, animateBar: Boolean = true) {
        if (!::otpPill.isInitialized || !FrostPrefs.isOtpEnabled(this)) return
        activeOtpCode = code
        otpPillCode.text = code
        animatePillShow(otpPill, animate = animateBar)
        hideInlineCenterClipboard()
        suggestionsRow.visibility = View.INVISIBLE
        syncSuggestionBarVisibility(animate = animateBar)
    }

    private fun showInlineCenterClipboard(preview: String, animate: Boolean) {
        if (!::centerClipContainer.isInitialized) return
        val wasVisible = centerClipContainer.visibility == View.VISIBLE
        centerClipText.text = preview
        // Hide normal center word text views while clipboard sits cleanly in the center slot
        val centerSlot = sugSlots[1]
        centerSlot.viewA.visibility = View.INVISIBLE
        centerSlot.viewB.visibility = View.INVISIBLE

        centerClipContainer.animate().cancel()
        centerClipContainer.translationX = 0f
        centerClipContainer.translationY = 0f
        centerClipContainer.visibility = View.VISIBLE
        if (animate && !wasVisible && hot.animMaster && hot.pillAnim != "off") {
            centerClipContainer.alpha = 0f
            centerClipContainer.scaleX = 0.88f
            centerClipContainer.scaleY = 0.88f
            centerClipContainer.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(animDur(175L))
                .setInterpolator(softSpringInterpolator)
                .start()
        } else {
            centerClipContainer.alpha = 1f
            centerClipContainer.scaleX = 1f
            centerClipContainer.scaleY = 1f
        }
    }

    private fun hideInlineCenterClipboard() {
        if (!::centerClipContainer.isInitialized) return
        centerClipContainer.animate().cancel()
        centerClipContainer.visibility = View.GONE
        centerClipContainer.translationX = 0f
        centerClipContainer.translationY = 0f
        centerClipContainer.alpha = 1f
        centerClipContainer.scaleX = 1f
        centerClipContainer.scaleY = 1f
        val centerSlot = sugSlots[1]
        centerSlot.viewA.visibility = View.VISIBLE
        centerSlot.viewB.visibility = View.VISIBLE
    }

    private fun checkClipboardAndOtpPills(animateBar: Boolean = true) {
        if (!::centerClipContainer.isInitialized) return

        val pendingOtp = FrostPrefs.getActiveOtp(this)
        if (!pendingOtp.isNullOrBlank()) {
            showOtpPill(pendingOtp, animateBar = animateBar)
            return
        }

        val cm = clipboardManager
        val rawClip = try {
            val clip = cm?.primaryClip
            if (clip != null && clip.itemCount > 0) {
                val item = clip.getItemAt(0)
                val extracted = item.text?.toString()
                    ?: item.coerceToText(this)?.toString()
                    ?: item.htmlText
                extracted?.trim()
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }

        if (!rawClip.isNullOrBlank()) {
            val clipCopy = rawClip
            predictExecutor.execute { FrostPrefs.addClipHistory(this, clipCopy) }
        }

        if (!rawClip.isNullOrBlank() && !FrostPrefs.isClipDismissed(this, rawClip)) {
            val isPureOtp = rawClip.length <= 8 && rawClip.matches(PURE_OTP_REGEX)
            val extractedOtp = if (isPureOtp) rawClip else if (rawClip.length <= 80) OtpNotificationListener.extractOtp(rawClip) else null
            if (FrostPrefs.isOtpEnabled(this) && !extractedOtp.isNullOrBlank() && rawClip.length <= 48) {
                FrostPrefs.saveIncomingOtp(this, extractedOtp)
                showOtpPill(extractedOtp, animateBar = animateBar)
                return
            }

            if (FrostPrefs.isClipPillEnabled(this)) {
                // Keep FULL copied text in activeClipText; display small clipboard icon + text inline in CENTER slot
                // while LEFT and RIGHT slots continue suggesting words normally!
                activeClipText = rawClip
                val singleLinePreview = rawClip.take(120).replace(WHITESPACE_REGEX, " ").trim()
                otpPill.visibility = View.GONE
                suggestionsRow.visibility = View.VISIBLE
                showInlineCenterClipboard(singleLinePreview, animate = animateBar)
                syncSuggestionBarVisibility(animate = animateBar)
                updateSuggestions(immediate = false, animateBar = false)
                return
            }
        }

        activeClipText = null
        activeOtpCode = null
        otpPill.visibility = View.GONE
        hideInlineCenterClipboard()
        suggestionsRow.visibility = if (isSensitiveOrNoSuggestField()) View.INVISIBLE else View.VISIBLE
        syncSuggestionBarVisibility(animate = animateBar)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupOtpPillGestures() {
        val density = resources.displayMetrics.density
        val tapSlop = 10f * density
        val dismissX = 52f * density
        val dismissUpY = -26f * density
        var downRawX = 0f
        var downRawY = 0f
        var dragging = false

        otpPill.setOnTouchListener { v, event ->
            when (event.actionMasked) {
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
                    if (!dragging && (abs(dx) > tapSlop || abs(dy) > tapSlop)) dragging = true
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
                        val code = activeOtpCode
                        if (!code.isNullOrEmpty()) {
                            performFeedback(v, KeySoundType.MODIFIER)
                            currentInputConnection?.commitText(code, 1)
                            if (FrostPrefs.isOtpAutoDismiss(this)) {
                                FrostPrefs.clearActiveOtp(this)
                                FrostPrefs.setDismissedClip(this, code)
                                activeOtpCode = null
                                v.animate().alpha(0f).scaleX(0.92f).scaleY(0.92f).setDuration(80L).withEndAction {
                                    v.visibility = View.GONE
                                    v.alpha = 1f
                                    v.scaleX = 1f
                                    v.scaleY = 1f
                                    suggestionsRow.visibility = if (isSensitiveOrNoSuggestField()) View.INVISIBLE else View.VISIBLE
                                    updateSuggestions(immediate = true, animateBar = true)
                                }.start()
                            }
                        }
                    } else if (abs(dx) >= dismissX || dy <= dismissUpY) {
                        performFeedback(v, KeySoundType.DELETE)
                        val targetX = if (abs(dx) >= abs(dy)) (if (dx > 0) 240f * density else -240f * density) else 0f
                        val targetY = if (abs(dx) < abs(dy)) -60f * density else 0f
                        activeOtpCode?.let { FrostPrefs.setDismissedClip(this, it) }
                        FrostPrefs.clearActiveOtp(this)
                        activeOtpCode = null
                        v.animate().translationX(targetX).translationY(targetY).alpha(0f).setDuration(90L).withEndAction {
                            v.visibility = View.GONE
                            v.translationX = 0f
                            v.translationY = 0f
                            v.alpha = 1f
                            suggestionsRow.visibility = if (isSensitiveOrNoSuggestField()) View.INVISIBLE else View.VISIBLE
                            updateSuggestions(immediate = true, animateBar = true)
                        }.start()
                    } else {
                        v.animate().translationX(0f).translationY(0f).alpha(1f).setDuration(85L).start()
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

    @SuppressLint("ClickableViewAccessibility")
    private fun setupClipboardPillGestures() {
        // Inline center slot (sugSlot2):
        // - When activeClipText is present: tap pastes full copied text & clears; swipe up/left/right dismisses!
        // - When no copied text is active: tap selects the normal center word suggestion!
        val density = resources.displayMetrics.density
        val tapSlop = 10f * density
        val dismissX = 44f * density
        val dismissUpY = -22f * density
        var downRawX = 0f
        var downRawY = 0f
        var dragging = false

        val centerContainer = sugSlots[1].container
        centerContainer.setOnTouchListener { v, event ->
            val clipNow = activeClipText
            if (clipNow.isNullOrEmpty()) {
                return@setOnTouchListener false
            }
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    dragging = false
                    centerClipContainer.animate().cancel()
                    centerClipContainer.animate().scaleX(0.94f).scaleY(0.94f).setDuration(animDur(45L)).setInterpolator(decelInterpolator).start()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!dragging && (abs(dx) > tapSlop || abs(dy) > tapSlop)) dragging = true
                    if (dragging) {
                        if (abs(dx) >= abs(dy)) {
                            centerClipContainer.translationX = dx
                            centerClipContainer.translationY = 0f
                            centerClipContainer.alpha = (1f - abs(dx) / (dismissX * 1.7f)).coerceIn(0.15f, 1f)
                        } else if (dy < 0f) {
                            centerClipContainer.translationY = dy
                            centerClipContainer.translationX = 0f
                            centerClipContainer.alpha = (1f - abs(dy) / (abs(dismissUpY) * 1.7f)).coerceIn(0.15f, 1f)
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!dragging) {
                        performFeedback(v, KeySoundType.MODIFIER)
                        currentInputConnection?.commitText(clipNow, 1)
                        FrostPrefs.setDismissedClip(this, clipNow)
                        activeClipText = null
                        centerClipContainer.animate().alpha(0f).scaleX(0.90f).scaleY(0.90f).setDuration(animDur(95L)).withEndAction {
                            hideInlineCenterClipboard()
                            updateSuggestions(immediate = true, animateBar = false)
                        }.start()
                    } else if (abs(dx) >= dismissX || dy <= dismissUpY) {
                        performFeedback(v, KeySoundType.DELETE)
                        val targetX = if (abs(dx) >= abs(dy)) (if (dx > 0) 90f * density else -90f * density) else 0f
                        val targetY = if (abs(dx) < abs(dy)) -32f * density else 0f
                        FrostPrefs.setDismissedClip(this, clipNow)
                        activeClipText = null
                        centerClipContainer.animate().translationX(targetX).translationY(targetY).alpha(0f).setDuration(animDur(95L)).withEndAction {
                            hideInlineCenterClipboard()
                            updateSuggestions(immediate = true, animateBar = false)
                        }.start()
                    } else {
                        centerClipContainer.animate().translationX(0f).translationY(0f).scaleX(1f).scaleY(1f).alpha(1f).setDuration(animDur(120L)).setInterpolator(softSpringInterpolator).start()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    centerClipContainer.animate().translationX(0f).translationY(0f).scaleX(1f).scaleY(1f).alpha(1f).setDuration(animDur(100L)).start()
                    true
                }
                else -> false
            }
        }
    }

    private fun setupEdgeToEdgeInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(imeCanvas) { view, insets ->
            val bottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            if (bottom != lastNavBottomInset) {
                lastNavBottomInset = bottom
                applyRootPadding()
            }
            clearParentBackgrounds(view)
            view.post { applyWindowThemeAndBlur(force = false) }
            WindowInsetsCompat.CONSUMED
        }

        rootView.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (FrostPrefs.isTransparencyEnabled(this) && sugBarAnimator?.isRunning != true) {
                applyWindowThemeAndBlur(force = false)
            }
        }
    }

    private fun applyRootPadding() {
        val d = resources.displayMetrics.density
        // Attached directly to the navigation bar & screen edges (zero floating gaps),
        // while keeping both top AND bottom corners smoothly rounded!
        (keyboardDeckFrame.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            if (lp.leftMargin != 0 || lp.rightMargin != 0 || lp.bottomMargin != 0) {
                lp.setMargins(0, 0, 0, 0)
                keyboardDeckFrame.layoutParams = lp
            }
        }

        val innerBottomPad = (4 * d).toInt() + lastNavBottomInset
        rootView.setPadding(
            (5 * d).toInt(),
            currentTopPadPx,
            (5 * d).toInt(),
            innerBottomPad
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

    private fun computeLayoutSignature(): String {
        return listOf(
            FrostPrefs.getKeyHeightDp(this),
            FrostPrefs.getKeyRadiusDp(this),
            FrostPrefs.getKeyGapHDp(this),
            FrostPrefs.getRowGapVDp(this),
            FrostPrefs.getKeyFontSp(this),
            hot.sugHeightDp,
            FrostPrefs.getBottomHeightDp(this),
            hot.effectiveTheme,
            hot.isIosPro,
            hot.isCupertino,
            hot.showSubHints,
            hot.kbCornerRadiusDp,
            hot.kbBottomCornerRadiusDp,
            hot.ios27GlassSheen,
            hot.blueEnterAlways,
            activeThemeSpec?.hashCode() ?: 0,
            hot.keyFontWeight,
            hot.sugBarEnabled,
            hot.bottomUtilityBarEnabled,
            hot.darkKeyTint,
            hot.keyTintOpacity,
            hot.keyBorderRim,
            hot.blurEngineMode,
            hot.wallpaperActive,
            FrostPrefs.getWallpaperPath(this),
            FrostPrefs.getWallpaperDim(this),
            FrostPrefs.getWallpaperBlur(this),
            hot.boldText,
            FrostPrefs.getFontStyle(this),
            FrostPrefs.getCustomUiFontPath(this),
            hot.accessoryToolbarEnabled,
            hot.emojiKeyOnRow4,
            FrostPrefs.isShowNumberRow(this),
            FrostPrefs.isShowCommaPeriod(this),
            FrostPrefs.isVoiceMicVisible(this),
            FrostPrefs.getCurrentLanguage(this),
            fieldProfile.name,
            currentActionSpec.imeAction,
            currentActionSpec.label ?: "",
            mode.name
        ).joinToString("|")
    }

    private fun applySizingAndAppearance(force: Boolean) {
        if (!::rootView.isInitialized) return
        val sig = computeLayoutSignature()
        if (!force && sig == lastLayoutSignature) {
            applyWindowThemeAndBlur(force = false)
            return
        }
        lastLayoutSignature = sig

        val d = resources.displayMetrics.density
        val keyH = (FrostPrefs.getKeyHeightDp(this) * d).toInt()
        val rowGap = (FrostPrefs.getRowGapVDp(this) * d).toInt()
        val sugH = (hot.sugHeightDp * d).toInt()
        val bottomH = (FrostPrefs.getBottomHeightDp(this) * d).toInt()
        val keyGapH = (FrostPrefs.getKeyGapHDp(this) * d).toInt()
        val radiusPx = FrostPrefs.getKeyRadiusDp(this) * d
        val theme = hot.effectiveTheme
        val isLight = hot.isLight
        val isCupertino = hot.isCupertino
        val showNumbers = FrostPrefs.isShowNumberRow(this)

        val showFieldFlanking = fieldProfile == FieldProfile.EMAIL || fieldProfile == FieldProfile.URL
        val showBothFlanking = showFieldFlanking || FrostPrefs.isShowCommaPeriod(this)
        val showLeftComma = showBothFlanking
        val showRightPeriod = showBothFlanking || hot.isIosPro

        when (fieldProfile) {
            FieldProfile.EMAIL -> {
                btnComma.text = "@"
                btnComma.textSize = 17.5f
                btnPeriod.text = "."
                btnPeriod.textSize = 20f
                btnPeriod.subHint = null
            }
            FieldProfile.URL -> {
                btnComma.text = "."
                btnComma.textSize = 20f
                btnPeriod.text = ".com"
                btnPeriod.textSize = 13.5f
                btnPeriod.subHint = if (hot.showSubHints) "/" else null
            }
            else -> {
                btnComma.text = ","
                btnComma.textSize = 19f
                btnPeriod.text = "."
                btnPeriod.textSize = 22f
                btnPeriod.subHint = if (hot.isIosPro && hot.showSubHints && !showLeftComma) "," else null
            }
        }

        val specTheme = activeThemeSpec
        val keysUseDarkSurface = hot.wallpaperActive || !isLight || (theme == "BlurGlassLight" && hot.darkKeyTint)
        val fgColor = when {
            hot.wallpaperActive -> Color.WHITE
            specTheme != null && !FrostPrefs.isTransparencyEnabled(this) -> specTheme.textColor
            keysUseDarkSurface -> Color.WHITE
            else -> Color.parseColor("#141518")
        }
        val sugColor = when {
            hot.wallpaperActive -> Color.parseColor("#D4D6DE")
            specTheme != null && !FrostPrefs.isTransparencyEnabled(this) -> specTheme.sugTextColor
            !isLight -> Color.parseColor("#C2C4CA")
            else -> Color.parseColor("#24262C")
        }
        val divColor = if (isLight) Color.parseColor("#C7CBD4") else Color.parseColor("#33FFFFFF")
        val spaceHintColor = if (isLight) Color.parseColor("#9A9FA8") else Color.parseColor("#9A9AA0")

        val spaceLp = txtSpaceLang.layoutParams as FrameLayout.LayoutParams
        txtSpaceLang.visibility = View.VISIBLE
        if (isCupertino) {
            txtSpaceLang.text = FrostPrefs.getCurrentLanguageFullName(this)
            txtSpaceLang.textSize = 13.5f
            spaceLp.gravity = Gravity.CENTER
            txtSpaceLang.setPadding(0, 0, 0, 0)
        } else {
            // Classic Project X / v4 "EN" indicator in bottom-right of Spacebar
            txtSpaceLang.text = FrostPrefs.getCurrentLanguage(this)
            txtSpaceLang.textSize = 9.5f
            spaceLp.gravity = Gravity.BOTTOM or Gravity.END
            txtSpaceLang.setPadding(0, 0, (8 * d).toInt(), (3 * d).toInt())
        }
        txtSpaceLang.layoutParams = spaceLp
        txtSpaceLang.typeface = cachedUiRegularTf
        txtSpaceLang.setTextColor(spaceHintColor)

        sugSlots.forEach {
            it.setTextColor(sugColor)
            it.setTypeface(cachedUiMediumTf)
        }
        sugDiv1.setBackgroundColor(divColor)
        sugDiv2.setBackgroundColor(divColor)

        centerClipText.typeface = cachedUiRegularTf
        centerClipText.setTextColor(if (isLight && !hot.wallpaperActive) Color.parseColor("#24262C") else Color.parseColor("#D4D6DE"))
        centerClipIcon.setColorFilter(if (isLight && !hot.wallpaperActive) Color.parseColor("#4A4E58") else Color.parseColor("#AEB2BE"), PorterDuff.Mode.SRC_IN)

        otpPill.setBackgroundResource(if (isLight) R.drawable.bg_otp_pill_light else R.drawable.bg_otp_pill)
        otpPillLabel.typeface = cachedUiMediumTf
        otpPillLabel.setTextColor(if (isLight) Color.parseColor("#148557") else Color.parseColor("#88F5C8"))
        otpPillCode.typeface = cachedUiMediumTf
        otpPillCode.setTextColor(if (isLight) Color.parseColor("#0D261C") else Color.WHITE)

        // Row 4 Emoji keycap (default ON like Pic 2) puts Globe on bottom-left utility bar!
        val emojiIconRes = if (isLight || isCupertino) R.drawable.ic_emoji_outlined else R.drawable.ic_emoji
        btnEmojiKey.visibility = if (hot.emojiKeyOnRow4) View.VISIBLE else View.GONE
        btnEmojiKey.setImageResource(emojiIconRes)
        btnEmoji.setImageResource(if (hot.emojiKeyOnRow4) R.drawable.ic_globe_utility else emojiIconRes)
        btnMic.visibility = if (FrostPrefs.isVoiceMicVisible(this)) View.VISIBLE else View.GONE
        btnEmojiMic.visibility = if (FrostPrefs.isVoiceMicVisible(this)) View.VISIBLE else View.GONE

        val iconTint = fgColor
        val mutedIconTint = if (hot.wallpaperActive) Color.parseColor("#EAEAEF") else if (specTheme != null && !FrostPrefs.isTransparencyEnabled(this)) specTheme.textColor else if (!isLight) Color.parseColor("#EAEAEF") else Color.parseColor("#3B3E46")
        imgShift.setColorFilter(iconTint, PorterDuff.Mode.SRC_IN)
        btnBackspace.setColorFilter(iconTint, PorterDuff.Mode.SRC_IN)
        btnEmojiKey.setColorFilter(iconTint, PorterDuff.Mode.SRC_IN)
        btnEmoji.setColorFilter(mutedIconTint, PorterDuff.Mode.SRC_IN)
        btnMic.setColorFilter(mutedIconTint, PorterDuff.Mode.SRC_IN)
        btnEmojiBackspace.setColorFilter(mutedIconTint, PorterDuff.Mode.SRC_IN)
        btnEmojiMic.setColorFilter(mutedIconTint, PorterDuff.Mode.SRC_IN)

        txtShiftSymbol.typeface = cachedKeyTf
        txtShiftSymbol.setTextColor(fgColor)
        btnSymbols.typeface = cachedKeyTf
        btnSymbols.setTextColor(fgColor)
        btnComma.typeface = cachedKeyTf
        btnComma.setTextColor(fgColor)
        btnPeriod.typeface = cachedKeyTf
        btnPeriod.setTextColor(fgColor)
        btnEmojiBackAbc.typeface = cachedUiMediumTf
        btnEmojiBackAbc.setTextColor(fgColor)

        val searchBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 19f * d
            setColor(if (isLight) Color.WHITE else Color.parseColor("#33343A"))
        }
        emojiSearchBar.background = searchBg
        tvEmojiSearchHint.typeface = cachedUiRegularTf
        tvEmojiSearchHint.setTextColor(if (isLight) Color.parseColor("#7D828C") else Color.parseColor("#9A9DA6"))
        tvEmojiCategoryTitle.typeface = cachedUiMediumTf
        tvEmojiCategoryTitle.setTextColor(if (isLight) Color.parseColor("#656A74") else Color.parseColor("#9A9DA6"))

        val popupRadius = if (isCupertino) 18f * d else 11f * d
        val isBlurPopup = theme == "BlurGlass" || theme == "BlurGlassLight" || hot.wallpaperActive
        val popupBg = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            when {
                isLight && !keysUseDarkSurface -> intArrayOf(Color.parseColor("#FFFFFF"), Color.parseColor("#F1F4FA"))
                isBlurPopup -> intArrayOf(Color.argb(242, 62, 65, 72), Color.argb(240, 48, 50, 56))
                else -> intArrayOf(Color.parseColor("#58585D"), Color.parseColor("#47474B"))
            }
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = popupRadius
            setStroke(
                (0.85f * d).toInt().coerceAtLeast(1),
                if (isLight && !keysUseDarkSurface) Color.parseColor("#CFD5E0")
                else Color.argb(46, 255, 255, 255)
            )
        }
        popupText.background = popupBg
        popupText.setTextColor(fgColor)

        numberRow.visibility = if (showNumbers) View.VISIBLE else View.GONE
        val numH = (keyH * 0.84f).toInt().coerceAtLeast((30 * d).toInt())
        (numberRow.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            lp.height = numH
            lp.bottomMargin = (rowGap * 0.8f).toInt().coerceAtLeast((4 * d).toInt())
            numberRow.layoutParams = lp
        }

        btnComma.visibility = if (showLeftComma) View.VISIBLE else View.GONE
        btnPeriod.visibility = if (showRightPeriod) View.VISIBLE else View.GONE
        val isUrlRight = fieldProfile == FieldProfile.URL
        val isProSinglePeriod = showRightPeriod && !showLeftComma

        val hasRow4Emoji = hot.emojiKeyOnRow4
        (btnSymbols.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            lp.weight = when {
                hasRow4Emoji && showBothFlanking -> 1.18f
                hasRow4Emoji -> 1.16f
                isProSinglePeriod -> 1.65f
                showBothFlanking -> 2.1f
                else -> 2.45f
            }
            btnSymbols.layoutParams = lp
        }
        (btnEmojiKey.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            lp.weight = if (showBothFlanking) 1.08f else 1.16f
            btnEmojiKey.layoutParams = lp
        }
        (btnComma.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            lp.weight = if (hasRow4Emoji) 0.92f else 1.0f
            btnComma.layoutParams = lp
        }
        (btnPeriod.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            lp.weight = when {
                isUrlRight -> 1.28f
                isProSinglePeriod -> 0.90f
                hasRow4Emoji -> 0.92f
                else -> 1.0f
            }
            btnPeriod.layoutParams = lp
        }
        (btnSpace.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            lp.weight = when {
                hasRow4Emoji && isProSinglePeriod -> 4.22f
                hasRow4Emoji && !showBothFlanking -> 5.18f
                hasRow4Emoji && isUrlRight -> 3.22f
                hasRow4Emoji -> 3.58f
                isProSinglePeriod -> 5.25f
                !showBothFlanking -> 4.95f
                isUrlRight -> 3.30f
                else -> 3.65f
            }
            btnSpace.layoutParams = lp
        }
        (btnReturnContainer.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            lp.weight = when {
                hasRow4Emoji && showBothFlanking -> 2.10f
                hasRow4Emoji && isProSinglePeriod -> 2.40f
                hasRow4Emoji -> 2.50f
                isProSinglePeriod -> 1.52f
                showBothFlanking -> 2.1f
                else -> 2.45f
            }
            btnReturnContainer.layoutParams = lp
        }

        if (isSugBarExpanded) {
            (suggestionBar.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
                lp.height = sugH
                suggestionBar.layoutParams = lp
            }
        }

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
        bottomUtilityBar.visibility = if (hot.bottomUtilityBarEnabled) View.VISIBLE else View.GONE
        (bottomUtilityBar.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            lp.height = bottomH
            bottomUtilityBar.layoutParams = lp
        }

        val extraNumH = if (showNumbers) (numH + rowGap) else 0
        val drawerH = (keyH * 4) + (rowGap * 3) + bottomH + extraNumH + sugH + (10 * d).toInt()
        (emojiDrawerContainer.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            lp.height = drawerH
            emojiDrawerContainer.layoutParams = lp
        }

        // Zero dead zones: edge-to-edge hitboxes with InsetDrawable visual key gaps!
        numberKeys.forEach { tv ->
            tv.typeface = cachedKeyTf
            tv.setTextColor(fgColor)
            tv.background = obtainKeyDrawable(radiusPx, isAction = false, theme = theme, insetH = keyGapH)
            (tv.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
                lp.setMargins(0, 0, 0, 0)
                tv.layoutParams = lp
            }
        }

        val hintColor = if (isLight) Color.parseColor("#888D97") else Color.parseColor("#8E9198")
        val hintSizePx = 9.5f * resources.displayMetrics.scaledDensity
        btnPeriod.hintInsetRightPx = 0f
        btnPeriod.updateHintStyle(hintColor, hintSizePx, cachedUiRegularTf)

        letterKeys.forEach { tv ->
            tv.typeface = cachedKeyTf
            tv.setTextColor(fgColor)
            tv.hintInsetRightPx = keyGapH.toFloat()
            tv.updateHintStyle(hintColor, hintSizePx, cachedUiRegularTf)
            tv.background = obtainKeyDrawable(radiusPx, isAction = false, theme = theme, insetH = keyGapH)
            (tv.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
                lp.setMargins(0, 0, 0, 0)
                tv.layoutParams = lp
            }
        }

        btnShiftContainer.background = obtainKeyDrawable(radiusPx, isAction = true, theme = theme, insetH = 0)
        btnBackspace.background = obtainKeyDrawable(radiusPx, isAction = true, theme = theme, insetH = 0)
        btnSymbols.background = obtainKeyDrawable(radiusPx, isAction = true, theme = theme, insetH = 0)
        btnEmojiKey.background = obtainKeyDrawable(radiusPx, isAction = true, theme = theme, insetH = 0)
        btnComma.background = obtainKeyDrawable(radiusPx, isAction = true, theme = theme, insetH = 0)
        btnSpace.background = obtainKeyDrawable(radiusPx, isAction = false, theme = theme, insetH = 0)
        btnPeriod.background = obtainKeyDrawable(radiusPx, isAction = true, theme = theme, insetH = 0)

        updateActionKeyVisuals()
        if (isNumberPadOpen) {
            buildAdaptiveNumberPad()
        }
        refreshKeyLabels()
        if (isEmojiOpen) {
            refreshEmojiSearchChips()
            refreshEmojiCategory()
        }
        applyRootPadding()
        applyWindowThemeAndBlur(force = true)
    }

    private fun obtainKeyDrawable(radiusPx: Float, isAction: Boolean, theme: String, insetH: Int): Drawable {
        // Build fresh per key (never call constantState.newDrawable(resources), which re-scales pixel radii & insets by screen density!)
        val effectiveKeyTheme = if (hot.wallpaperActive) "Wallpaper" else theme
        val base = buildKeyDrawable(radiusPx, isAction, effectiveKeyTheme)
        return if (insetH > 0) InsetDrawable(base, insetH, 0, insetH, 0) else base
    }

    private fun buildKeyDrawable(radiusPx: Float, isAction: Boolean, theme: String): Drawable {
        val d = resources.displayMetrics.density
        val normalBg = when (theme) {
            "Light" -> {
                val shadow = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = radiusPx + 0.3f * d
                    setColor(Color.parseColor(if (isAction) "#A8AFB9" else "#B8BEC8"))
                }
                val face = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = radiusPx
                    setColor(Color.parseColor(if (isAction) "#C9CFD9" else "#FFFFFF"))
                }
                LayerDrawable(arrayOf(shadow, face)).apply {
                    setLayerInset(0, 0, (1.1f * d).toInt(), 0, 0)
                    setLayerInset(1, 0, 0, 0, (1.1f * d).toInt())
                }
            }
            "BlurGlassLight" -> {
                val alphaFactor = hot.keyTintOpacity / 100f
                if (hot.darkKeyTint) {
                    // Smoked dark-tinted glass keys on Light Blur Mode
                    val faceA = ((if (isAction) 168 else 190) * alphaFactor).toInt().coerceIn(55, 238)
                    val shadow = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = radiusPx + 0.3f * d
                        setColor(Color.argb(68, 0, 0, 0))
                    }
                    val face = GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(
                            Color.argb(faceA, if (isAction) 24 else 34, if (isAction) 26 else 36, if (isAction) 32 else 43),
                            Color.argb(faceA, if (isAction) 17 else 25, if (isAction) 19 else 27, if (isAction) 24 else 33)
                        )
                    ).apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = radiusPx
                        if (hot.keyBorderRim) {
                            setStroke((0.7f * d).toInt().coerceAtLeast(1), Color.argb(56, 255, 255, 255))
                        }
                    }
                    LayerDrawable(arrayOf(shadow, face)).apply {
                        setLayerInset(0, 0, (1f * d).toInt(), 0, 0)
                        setLayerInset(1, 0, 0, 0, (1f * d).toInt())
                    }
                } else {
                    // Translucent airy frosted white keys so Light Mode blur shines cleanly through
                    val faceA = ((if (isAction) 165 else 195) * alphaFactor).toInt().coerceIn(60, 238)
                    val shadow = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = radiusPx + 0.3f * d
                        setColor(Color.argb(42, 0, 0, 0))
                    }
                    val face = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = radiusPx
                        setColor(if (isAction) Color.argb(faceA, 232, 236, 244) else Color.argb(faceA, 255, 255, 255))
                        if (hot.keyBorderRim) {
                            setStroke((0.7f * d).toInt().coerceAtLeast(1), Color.argb(140, 255, 255, 255))
                        }
                    }
                    LayerDrawable(arrayOf(shadow, face)).apply {
                        setLayerInset(0, 0, (1f * d).toInt(), 0, 0)
                        setLayerInset(1, 0, 0, 0, (1f * d).toInt())
                    }
                }
            }
            "BlurGlass", "Wallpaper" -> {
                val alphaFactor = hot.keyTintOpacity / 100f
                if (hot.darkKeyTint) {
                    // Identical to 1000015794_5.jpg: uniform smoked frosted charcoal keys floating over iOS 27 blur!
                    val faceTopA = ((if (isAction) 182 else 188) * alphaFactor).toInt().coerceIn(64, 236)
                    val faceBotA = ((if (isAction) 172 else 178) * alphaFactor).toInt().coerceIn(58, 230)
                    val shadow = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = radiusPx + 0.3f * d
                        setColor(Color.argb(86, 0, 0, 0))
                    }
                    val face = GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(
                            Color.argb(faceTopA, 74, 75, 78),
                            Color.argb(faceBotA, 63, 64, 67)
                        )
                    ).apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = radiusPx
                        if (hot.keyBorderRim) {
                            setStroke((0.65f * d).toInt().coerceAtLeast(1), Color.argb(38, 255, 255, 255))
                        }
                    }
                    LayerDrawable(arrayOf(shadow, face)).apply {
                        setLayerInset(0, 0, (1.0f * d).toInt(), 0, 0)
                        setLayerInset(1, 0, 0, 0, (1.0f * d).toInt())
                    }
                } else {
                    // Optional lighter soft-tinted grey translucent keys
                    val baseAlpha = if (isAction) 110f else 135f
                    val faceTopA = (baseAlpha * alphaFactor).toInt().coerceIn(45, 210)
                    val faceBotA = ((baseAlpha - 12f) * alphaFactor).toInt().coerceIn(40, 200)
                    val shadow = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = radiusPx + 0.3f * d
                        setColor(Color.argb(64, 0, 0, 0))
                    }
                    val face = GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(
                            Color.argb(faceTopA, 118, 122, 130),
                            Color.argb(faceBotA, 102, 106, 114)
                        )
                    ).apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = radiusPx
                        if (hot.keyBorderRim) {
                            setStroke((0.65f * d).toInt().coerceAtLeast(1), Color.argb(28, 255, 255, 255))
                        }
                    }
                    LayerDrawable(arrayOf(shadow, face)).apply {
                        setLayerInset(0, 0, (1.0f * d).toInt(), 0, 0)
                        setLayerInset(1, 0, 0, 0, (0.95f * d).toInt())
                    }
                }
            }
            "Oled" -> {
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = radiusPx
                    setColor(if (isAction) Color.parseColor("#18181B") else Color.parseColor("#222226"))
                    setStroke((0.7f * d).toInt().coerceAtLeast(1), Color.parseColor("#323238"))
                }
            }
            "Frost" -> {
                GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(
                        Color.parseColor(if (isAction) "#21364E" else "#2A4563"),
                        Color.parseColor(if (isAction) "#1B2D42" else "#223A54")
                    )
                ).apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = radiusPx
                    setStroke((0.8f * d).toInt().coerceAtLeast(1), Color.parseColor("#4775A6"))
                }
            }
            else -> {
                // Supports default iOS Dark Minimal (#444444 over #202020), ALL 12 Presets, and Custom Themes!
                val spec = activeThemeSpec
                val baseKey = if (spec != null) {
                    if (isAction) spec.modifierKey else spec.letterKey
                } else {
                    Color.parseColor("#464648")
                }
                val isLightKey = FrostThemeCatalog.isColorLight(baseKey)
                val shadowColor = if (isLightKey) FrostThemeCatalog.darken(baseKey, 0.72f) else FrostThemeCatalog.darken(baseKey, 0.30f)
                val rimTop = if (isLightKey) Color.WHITE else FrostThemeCatalog.lighten(baseKey, 0.06f)
                val rimBot = FrostThemeCatalog.darken(baseKey, 0.90f)
                val faceTop = if (isLightKey) baseKey else FrostThemeCatalog.lighten(baseKey, 0.02f)
                val faceBot = FrostThemeCatalog.darken(baseKey, 0.97f)

                val shadow = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = radiusPx + 0.3f * d
                    setColor(shadowColor)
                }
                val rim = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(rimTop, rimBot)).apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = radiusPx
                }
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
        }

        val pressedColor = when (theme) {
            "Light", "BlurGlassLight" -> Color.parseColor("#CFD4DE")
            "BlurGlass", "Wallpaper" -> if (hot.darkKeyTint) Color.argb(175, 138, 144, 154) else Color.argb(145, 215, 220, 230)
            "Frost" -> Color.parseColor("#426C99")
            "Oled" -> Color.parseColor("#3A3A42")
            else -> {
                val baseKey = activeThemeSpec?.let { if (isAction) it.modifierKey else it.letterKey } ?: Color.parseColor("#464648")
                if (FrostThemeCatalog.isColorLight(baseKey)) FrostThemeCatalog.darken(baseKey, 0.84f)
                else FrostThemeCatalog.lighten(baseKey, 0.16f)
            }
        }
        val pressedBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(pressedColor)
        }

        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressedBg)
            addState(intArrayOf(), normalBg)
        }
    }

    private fun buildSolidDeckDrawable(
        topCornerPx: Float,
        bottomCornerPx: Float,
        topColor: Int,
        bottomColor: Int,
        rimColor: Int
    ): Drawable {
        val d = resources.displayMetrics.density
        val strokePx = (1f * d).toInt().coerceAtLeast(1)
        val rim = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(
                topCornerPx, topCornerPx, topCornerPx, topCornerPx,
                bottomCornerPx, bottomCornerPx, bottomCornerPx, bottomCornerPx
            )
            setColor(rimColor)
        }
        val innerTopR = if (topCornerPx <= 0f) 0f else (topCornerPx - strokePx).coerceAtLeast(0f)
        val innerBotR = if (bottomCornerPx <= 0f) 0f else (bottomCornerPx - strokePx).coerceAtLeast(0f)
        val body = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(topColor, bottomColor)).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(
                innerTopR, innerTopR, innerTopR, innerTopR,
                innerBotR, innerBotR, innerBotR, innerBotR
            )
        }
        val sideInset = if (bottomCornerPx > 0f && hot.ios27GlassSheen) strokePx else 0
        val botInset = if (bottomCornerPx > 0f) strokePx else 0
        return LayerDrawable(arrayOf(rim, body)).apply {
            setLayerInset(1, sideInset, strokePx, sideInset, botInset)
        }
    }

    private fun applyWindowThemeAndBlur(force: Boolean) {
        val win = window?.window ?: return
        val d = resources.displayMetrics.density
        val effTheme = hot.effectiveTheme
        val blurRadius = FrostPrefs.getBlurRadius(this)
        val tintPercent = FrostPrefs.getTintPercent(this)
        rootView.getLocationInWindow(tmpBlurLoc)
        val wpPath = FrostPrefs.getWallpaperPath(this)
        val wpDim = FrostPrefs.getWallpaperDim(this)
        val wpBlur = FrostPrefs.getWallpaperBlur(this)
        val blurSig = "$effTheme|${activeThemeSpec?.hashCode() ?: 0}|$blurRadius|$tintPercent|${tmpBlurLoc[1]}|${rootView.height}|${hot.kbCornerRadiusDp}|${hot.kbBottomCornerRadiusDp}|${hot.ios27GlassSheen}|${hot.blurEngineMode}|${hot.wallpaperActive}|$wpPath|$wpDim|$wpBlur"
        if (!force && blurSig == lastBlurSignature) return
        lastBlurSignature = blurSig

        val topCornerPx = hot.kbCornerRadiusDp * d
        val bottomCornerPx = hot.kbBottomCornerRadiusDp * d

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

        WindowCompat.getInsetsController(win, win.decorView).isAppearanceLightNavigationBars = hot.isLight

        win.decorView.setBackgroundColor(Color.TRANSPARENT)
        clearParentBackgrounds(imeCanvas)

        updateAccessoryToolbarAppearance()

        // Priority: Custom Wallpaper Behind Keyboard (clipped to exact keyboard corner roundness!)
        if (hot.wallpaperActive) {
            SamsungBlurHelper.clearAllBlur(win, rootView)
            applyCustomWallpaperLayer(wpPath, wpDim, wpBlur, topCornerPx, bottomCornerPx)
            val rimStroke = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadii = floatArrayOf(
                    topCornerPx, topCornerPx, topCornerPx, topCornerPx,
                    bottomCornerPx, bottomCornerPx, bottomCornerPx, bottomCornerPx
                )
                setColor(Color.TRANSPARENT)
                if (topCornerPx > 0f || bottomCornerPx > 0f) {
                    setStroke((0.95f * d).toInt().coerceAtLeast(1), Color.argb(if (hot.ios27GlassSheen) 76 else 52, 255, 255, 255))
                }
            }
            rootView.background = rimStroke
            FrostPrefs.setLastBlurStatus(this, "Custom Wallpaper Active (Dim $wpDim% · Blur $wpBlur)")
            return
        } else {
            wallpaperClipContainer.visibility = View.GONE
        }

        when (effTheme) {
            "BlurGlass" -> {
                val res = SamsungBlurHelper.applyIos27Blur(
                    context = this,
                    win = win,
                    targetView = rootView,
                    blurRadius = blurRadius,
                    tintPercent = tintPercent,
                    topCornerPx = topCornerPx,
                    bottomCornerPx = bottomCornerPx,
                    isLight = false,
                    softBorder = hot.ios27GlassSheen,
                    engineMode = hot.blurEngineMode
                )
                if (res.useInWindowBlur) {
                    applyInWindowSoftBlurLayer(
                        isLight = false,
                        blurRadius = blurRadius,
                        tintPercent = tintPercent,
                        topCornerPx = topCornerPx,
                        bottomCornerPx = bottomCornerPx
                    )
                } else {
                    wallpaperClipContainer.visibility = View.GONE
                }
                FrostPrefs.setLastBlurStatus(this, res.statusText)
            }
            "BlurGlassLight" -> {
                val res = SamsungBlurHelper.applyIos27Blur(
                    context = this,
                    win = win,
                    targetView = rootView,
                    blurRadius = blurRadius,
                    tintPercent = tintPercent,
                    topCornerPx = topCornerPx,
                    bottomCornerPx = bottomCornerPx,
                    isLight = true,
                    softBorder = hot.ios27GlassSheen,
                    engineMode = hot.blurEngineMode
                )
                if (res.useInWindowBlur) {
                    applyInWindowSoftBlurLayer(
                        isLight = true,
                        blurRadius = blurRadius,
                        tintPercent = tintPercent,
                        topCornerPx = topCornerPx,
                        bottomCornerPx = bottomCornerPx
                    )
                } else {
                    wallpaperClipContainer.visibility = View.GONE
                }
                FrostPrefs.setLastBlurStatus(this, res.statusText)
            }
            "Light" -> {
                SamsungBlurHelper.clearAllBlur(win, rootView)
                rootView.background = buildSolidDeckDrawable(
                    topCornerPx = topCornerPx,
                    bottomCornerPx = bottomCornerPx,
                    topColor = Color.parseColor("#E3E6EC"),
                    bottomColor = Color.parseColor("#DCE0E7"),
                    rimColor = Color.parseColor("#F4F6FA")
                )
                FrostPrefs.setLastBlurStatus(this, "iOS Light Mode")
            }
            "Oled" -> {
                SamsungBlurHelper.clearAllBlur(win, rootView)
                rootView.background = buildSolidDeckDrawable(
                    topCornerPx = topCornerPx,
                    bottomCornerPx = bottomCornerPx,
                    topColor = Color.BLACK,
                    bottomColor = Color.BLACK,
                    rimColor = Color.parseColor("#242428")
                )
                FrostPrefs.setLastBlurStatus(this, "OLED Pure Black Mode")
            }
            "Frost" -> {
                SamsungBlurHelper.clearAllBlur(win, rootView)
                rootView.background = buildSolidDeckDrawable(
                    topCornerPx = topCornerPx,
                    bottomCornerPx = bottomCornerPx,
                    topColor = Color.parseColor("#162538"),
                    bottomColor = Color.parseColor("#0F1824"),
                    rimColor = Color.parseColor("#3A638C")
                )
                FrostPrefs.setLastBlurStatus(this, "Frost Ice Theme")
            }
            else -> {
                SamsungBlurHelper.clearAllBlur(win, rootView)
                val spec = activeThemeSpec
                rootView.background = buildSolidDeckDrawable(
                    topCornerPx = topCornerPx,
                    bottomCornerPx = bottomCornerPx,
                    topColor = spec?.deckTop ?: Color.parseColor("#212123"),
                    bottomColor = spec?.deckBottom ?: Color.parseColor("#272729"),
                    rimColor = spec?.deckRim ?: Color.parseColor("#3C3C40")
                )
                FrostPrefs.setLastBlurStatus(this, spec?.name ?: "Project X Matte")
            }
        }
    }

    /**
     * Renders a genuine GPU slight-blurred dark-tinted surface 100% INSIDE the keyboard window.
     * Requires ZERO transparent window support — works identically on Samsung A/M/F/One UI Core
     * and every Android device where cross-window blurs are unavailable or disabled.
     */
    private fun applyInWindowSoftBlurLayer(
        isLight: Boolean,
        blurRadius: Int,
        tintPercent: Int,
        topCornerPx: Float,
        bottomCornerPx: Float
    ) {
        val sig = "$isLight|$blurRadius"
        if (sig != loadedInWindowBlurSig || cachedInWindowBlurBitmap == null) {
            loadedInWindowBlurSig = sig
            val rawBmp = SamsungBlurHelper.generateIos27BackdropBitmap(isLight)
            val finalBmp = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                val factor = (1.5f + (blurRadius / 18f)).coerceIn(1.5f, 6.5f)
                val sw = (rawBmp.width / factor).toInt().coerceAtLeast(24)
                val sh = (rawBmp.height / factor).toInt().coerceAtLeast(16)
                val small = Bitmap.createScaledBitmap(rawBmp, sw, sh, true)
                val blurred = Bitmap.createScaledBitmap(small, rawBmp.width, rawBmp.height, true)
                if (small != rawBmp && small != blurred) small.recycle()
                if (blurred != rawBmp) rawBmp.recycle()
                blurred
            } else {
                rawBmp
            }
            cachedInWindowBlurBitmap?.recycle()
            cachedInWindowBlurBitmap = finalBmp
        }

        // Always re-bind bitmap in case custom wallpaper was previously active on ivKeyboardWallpaper
        cachedInWindowBlurBitmap?.let { ivKeyboardWallpaper.setImageBitmap(it) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val r = ((blurRadius / 80f) * 22f * resources.displayMetrics.density).coerceIn(2f, 44f)
            ivKeyboardWallpaper.setRenderEffect(RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP))
        }

        // Apply rich dark charcoal tint (or clean light frost tint) controlled by Dark Tint Opacity slider
        val scrimAlpha = if (isLight) {
            ((tintPercent / 100f) * 195f).toInt().coerceIn(45, 212)
        } else {
            ((tintPercent / 100f) * 188f).toInt().coerceIn(42, 218)
        }
        wallpaperScrim.setBackgroundColor(
            if (isLight) Color.argb(scrimAlpha, 238, 241, 247)
            else Color.argb(scrimAlpha, 18, 19, 21)
        )

        wallpaperClipContainer.setCornerRadii(topCornerPx, bottomCornerPx)
        wallpaperClipContainer.visibility = View.VISIBLE
    }

    private fun applyCustomWallpaperLayer(path: String, dimPct: Int, blurVal: Int, topCornerPx: Float, bottomCornerPx: Float) {
        val wpFile = File(path)
        if (!wpFile.exists()) {
            wallpaperClipContainer.visibility = View.GONE
            return
        }

        val sig = "$path|${wpFile.lastModified()}|$blurVal"
        if (sig != loadedWallpaperSignature || cachedWallpaperBitmap == null) {
            loadedWallpaperSignature = sig
            try {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, opts)
                var sample = 1
                while (opts.outWidth / sample > 1080 || opts.outHeight / sample > 1080) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                val rawBmp = BitmapFactory.decodeFile(path, decodeOpts)
                if (rawBmp != null) {
                    val finalBmp = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && blurVal > 0) {
                        val factor = (1f + blurVal * 0.65f).coerceAtMost(14f)
                        val sw = (rawBmp.width / factor).toInt().coerceAtLeast(24)
                        val sh = (rawBmp.height / factor).toInt().coerceAtLeast(24)
                        val small = Bitmap.createScaledBitmap(rawBmp, sw, sh, true)
                        val blurred = Bitmap.createScaledBitmap(small, rawBmp.width, rawBmp.height, true)
                        if (small != rawBmp && small != blurred) small.recycle()
                        if (blurred != rawBmp) rawBmp.recycle()
                        blurred
                    } else {
                        rawBmp
                    }
                    cachedWallpaperBitmap?.recycle()
                    cachedWallpaperBitmap = finalBmp
                    ivKeyboardWallpaper.setImageBitmap(finalBmp)
                }
            } catch (_: Exception) {
            }
        }

        cachedWallpaperBitmap?.let { ivKeyboardWallpaper.setImageBitmap(it) }

        // GPU RenderEffect blur on Android 12+ (crisp, real-time, zero RAM overhead)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (blurVal > 0) {
                val r = (blurVal * resources.displayMetrics.density * 0.9f).coerceIn(1f, 60f)
                ivKeyboardWallpaper.setRenderEffect(RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP))
            } else {
                ivKeyboardWallpaper.setRenderEffect(null)
            }
        }

        // Dark dim overlay so white keycaps remain effortlessly readable over bright photos
        val scrimAlpha = ((dimPct / 100f) * 255f).toInt().coerceIn(0, 225)
        wallpaperScrim.setBackgroundColor(Color.argb(scrimAlpha, 0, 0, 0))

        // Clip wallpaper smoothly to BOTH top & bottom corner roundness sliders!
        wallpaperClipContainer.setCornerRadii(topCornerPx, bottomCornerPx)
        wallpaperClipContainer.visibility = View.VISIBLE
    }

    private fun setupPopupBubble() {
        // In-window overlay bound directly inside imeCanvas — zero PopupWindow IPC or lingering sub-windows!
        popupText.visibility = View.GONE
    }

    private fun showKeyPopup(anchor: View, label: String, isEmoji: Boolean = false) {
        if (!hot.popupsEnabled || !::popupText.isInitialized || !::imeCanvas.isInitialized) return

        hidePopupRunnable?.let { mainHandler.removeCallbacks(it) }
        popupSafetyRunnable?.let { mainHandler.removeCallbacks(it) }

        val density = resources.displayMetrics.density
        val isCupertino = hot.isCupertino
        val popupW = if (isEmoji) {
            (54 * density).toInt()
        } else if (isCupertino) {
            (anchor.width * 1.62f).toInt().coerceAtLeast((52 * density).toInt())
        } else {
            (anchor.width * 1.48f).toInt().coerceAtLeast((44 * density).toInt())
        }
        val popupH = if (isEmoji) {
            (54 * density).toInt()
        } else if (isCupertino) {
            (60 * density).toInt()
        } else {
            (54 * density).toInt()
        }

        popupText.typeface = if (isEmoji) emojiTypeface else cachedKeyTf
        popupText.textSize = if (isEmoji) 32f else (if (isCupertino) 30f else 27f)
        popupText.text = label

        val lp = popupText.layoutParams as FrameLayout.LayoutParams
        if (lp.width != popupW || lp.height != popupH) {
            lp.width = popupW
            lp.height = popupH
            popupText.layoutParams = lp
        }

        anchor.getLocationInWindow(tmpAnchorLoc)
        imeCanvas.getLocationInWindow(tmpCanvasLoc)

        val relX = tmpAnchorLoc[0] - tmpCanvasLoc[0]
        val relY = tmpAnchorLoc[1] - tmpCanvasLoc[1]

        val margin = (3 * density).toInt()
        val rawX = relX + (anchor.width - popupW) / 2
        val clampedX = rawX.coerceIn(margin, (imeCanvas.width - popupW - margin).coerceAtLeast(margin))
        val targetY = if (isEmoji) {
            (relY - (10 * density).toInt()).coerceAtLeast(margin)
        } else {
            (relY - popupH + (4 * density).toInt()).coerceAtLeast(margin)
        }

        popupOwnerView = anchor
        val token = ++popupToken
        popupText.animate().cancel()
        popupText.translationX = clampedX.toFloat()
        popupText.visibility = View.VISIBLE

        val popStyle = if (hot.animMaster) hot.keyPopupAnim else "instant"
        when (popStyle) {
            "ios_scale" -> {
                popupText.translationY = targetY + (6f * density)
                popupText.scaleX = 0.84f; popupText.scaleY = 0.84f; popupText.alpha = 0.55f
                popupText.animate().translationY(targetY.toFloat()).scaleX(1f).scaleY(1f).alpha(1f).setDuration(animDur(55L)).setInterpolator(decelInterpolator).start()
            }
            "liquid_spring" -> {
                popupText.translationY = targetY + (9f * density)
                popupText.scaleX = 0.72f; popupText.scaleY = 0.72f; popupText.alpha = 0.4f
                popupText.animate().translationY(targetY.toFloat()).scaleX(1f).scaleY(1f).alpha(1f).setDuration(animDur(95L)).setInterpolator(springInterpolator).start()
            }
            "fade_glide" -> {
                popupText.translationY = targetY + (8f * density)
                popupText.scaleX = 0.96f; popupText.scaleY = 0.96f; popupText.alpha = 0f
                popupText.animate().translationY(targetY.toFloat()).scaleX(1f).scaleY(1f).alpha(1f).setDuration(animDur(65L)).setInterpolator(decelInterpolator).start()
            }
            else -> {
                popupText.translationY = targetY.toFloat()
                popupText.scaleX = 1f; popupText.scaleY = 1f; popupText.alpha = 1f
            }
        }

        // Guaranteed zero-linger watchdog: checks on main thread at 110ms; never stays stuck even if OS drops ACTION_UP!
        val safety = Runnable {
            if (popupToken == token) {
                val owner = popupOwnerView
                if (owner == null || !owner.isPressed || (activePressedKey != null && activePressedKey !== owner)) {
                    dismissPopupImmediately()
                }
            }
        }
        popupSafetyRunnable = safety
        mainHandler.postDelayed(safety, 110L)
    }

    private fun hideKeyPopupDelayed() {
        hidePopupRunnable?.let { mainHandler.removeCallbacks(it) }
        popupSafetyRunnable?.let { mainHandler.removeCallbacks(it) }
        val token = popupToken
        val r = Runnable {
            if (popupToken == token) {
                dismissPopupImmediately()
            }
        }
        hidePopupRunnable = r
        mainHandler.postDelayed(r, 14L)
    }

    private fun dismissPopupImmediately() {
        hidePopupRunnable?.let { mainHandler.removeCallbacks(it) }
        hidePopupRunnable = null
        popupSafetyRunnable?.let { mainHandler.removeCallbacks(it) }
        popupSafetyRunnable = null
        popupOwnerView = null
        if (::popupText.isInitialized) {
            popupText.animate().cancel()
            if (popupText.visibility != View.GONE) {
                popupText.visibility = View.GONE
            }
        }
    }

    private fun setupSuggestionClicks() {
        sugSlots.forEachIndexed { index, slot ->
            slot.container.setOnClickListener { v ->
                if (index == 1 && !activeClipText.isNullOrEmpty()) return@setOnClickListener
                val rawLabel = slot.currentText
                if (rawLabel.isBlank()) return@setOnClickListener
                performFeedback(v, KeySoundType.MODIFIER)

                val chosen = rawLabel.removePrefix("\u201C").removeSuffix("\u201D")
                val ic = currentInputConnection ?: return@setOnClickListener
                val before = ic.getTextBeforeCursor(40, 0)?.toString() ?: ""
                val partial = predictor.extractCurrentWord(before)

                if (partial.isNotEmpty()) {
                    ic.deleteSurroundingText(partial.length, 0)
                }
                ic.commitText("$chosen ", 1)
                lastAutoSpaceInserted = true
                if (!chosen.contains(" ") && !isSensitiveOrNoSuggestField()) predictor.learn(chosen)

                v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(40L).withEndAction {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(animDur(65L)).setInterpolator(decelInterpolator).start()
                }.start()

                if (isShifted && !isCapsLock) {
                    isShifted = false
                    refreshKeyLabels()
                }
                updateSuggestions(immediate = false, animateBar = true)
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupControlKeys() {
        // Instant ACTION_DOWN sound on Shift, 123, Space, Return, Comma, Period, Emoji, Mic!
        btnShiftContainer.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    flushActiveKeyForRollover()
                    v.isPressed = true
                    animateKeyDown(v)
                    performFeedback(v, KeySoundType.MODIFIER)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    animateKeyUp(v)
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
                            if (hot.animMaster && hot.modeTransAnim) {
                                IosMotion.popSpring(imgShift, startScale = 0.72f, durationMs = animDur(180L))
                            }
                        }
                        KeyboardMode.SYMBOLS_1 -> {
                            mode = KeyboardMode.SYMBOLS_2
                            buildKeyRows()
                            applySizingAndAppearance(force = false)
                            animateModeSwitchWave()
                        }
                        KeyboardMode.SYMBOLS_2 -> {
                            mode = KeyboardMode.SYMBOLS_1
                            buildKeyRows()
                            applySizingAndAppearance(force = false)
                            animateModeSwitchWave()
                        }
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    animateKeyUp(v)
                    true
                }
                else -> false
            }
        }

        attachBackspaceTouch(btnBackspace)

        btnSymbols.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    flushActiveKeyForRollover()
                    v.isPressed = true
                    animateKeyDown(v)
                    performFeedback(v, KeySoundType.MODIFIER)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    animateKeyUp(v)
                    mode = if (mode == KeyboardMode.ALPHA) KeyboardMode.SYMBOLS_1 else KeyboardMode.ALPHA
                    btnSymbols.text = if (mode == KeyboardMode.ALPHA) "123" else "ABC"
                    buildKeyRows()
                    applySizingAndAppearance(force = false)
                    animateModeSwitchWave()
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    animateKeyUp(v)
                    true
                }
                else -> false
            }
        }

        btnNumBackAbc.setOnClickListener {
            performFeedback(it, KeySoundType.MODIFIER)
            userForcedAlphaOnNumField = true
            isNumberPadOpen = false
            numberPadContainer.visibility = View.GONE
            mainKeysContainer.visibility = View.VISIBLE
            applySizingAndAppearance(force = false)
        }

        btnComma.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    flushActiveKeyForRollover()
                    v.isPressed = true
                    performFeedback(v, KeySoundType.LETTER)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    commitCharacter(btnComma.text.toString())
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    true
                }
                else -> false
            }
        }

        btnPeriod.setOnTouchListener { v, event ->
            val tv = v as FrostKeyView
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    flushActiveKeyForRollover()
                    tv.isPressed = true
                    activePressedKey = tv
                    activePressedLabel = tv.text.toString()
                    longPressTriggeredForActiveKey = false
                    performFeedback(tv, KeySoundType.LETTER)
                    val altPeriod = tv.subHint
                    if (!altPeriod.isNullOrEmpty() && hot.longPressNumbers) {
                        val lpRun = Runnable {
                            if (activePressedKey === tv) {
                                longPressTriggeredForActiveKey = true
                                activePressedLabel = altPeriod
                                showKeyPopup(tv, altPeriod)
                                if (hot.hapticsEnabled) {
                                    tv.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                            }
                        }
                        longPressNumRunnable = lpRun
                        mainHandler.postDelayed(lpRun, 380L)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    cancelLongPressNumber()
                    tv.isPressed = false
                    hideKeyPopupDelayed()
                    if (activePressedKey === tv) {
                        val toCommit = activePressedLabel
                        activePressedKey = null
                        activePressedLabel = ""
                        longPressTriggeredForActiveKey = false
                        commitCharacter(toCommit)
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    cancelLongPressNumber()
                    tv.isPressed = false
                    if (activePressedKey === tv) {
                        activePressedKey = null
                        activePressedLabel = ""
                        longPressTriggeredForActiveKey = false
                    }
                    dismissPopupImmediately()
                    true
                }
                else -> false
            }
        }

        // Spacebar: instant ACTION_DOWN modifier sound + fast rollover + swipe cursor + long-press language cycle!
        val swipeStepPx = 14f * resources.displayMetrics.density
        var lastTrackX = 0f
        var didSwipeCursor = false
        var didLongPressLang = false
        val longPressLangRunnable = Runnable {
            if (!didSwipeCursor && FrostPrefs.getActiveLanguages(this).size > 1) {
                didLongPressLang = true
                FrostPrefs.cycleLanguage(this)
                performFeedback(btnSpace, KeySoundType.MODIFIER)
                buildKeyRows()
                applySizingAndAppearance(force = false)
            }
        }

        btnSpace.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    flushActiveKeyForRollover()
                    v.isPressed = true
                    animateKeyDown(v)
                    performFeedback(v, KeySoundType.MODIFIER)
                    lastTrackX = event.x
                    didSwipeCursor = false
                    didLongPressLang = false
                    mainHandler.postDelayed(longPressLangRunnable, 480L)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (hot.spaceCursorSwipe) {
                        val dx = event.x - lastTrackX
                        if (abs(dx) >= swipeStepPx) {
                            mainHandler.removeCallbacks(longPressLangRunnable)
                            if (!didSwipeCursor && hot.animMaster) {
                                v.animate().scaleX(0.98f).scaleY(0.94f).alpha(0.86f).setDuration(animDur(80L)).setInterpolator(decelInterpolator).start()
                            }
                            didSwipeCursor = true
                            val steps = (dx / swipeStepPx).toInt()
                            val keyCode = if (steps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
                            repeat(abs(steps)) {
                                currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                                currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
                            }
                            if (hot.hapticsEnabled) {
                                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            lastTrackX = event.x
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    mainHandler.removeCallbacks(longPressLangRunnable)
                    v.isPressed = false
                    animateKeyUp(v)
                    if (!didSwipeCursor && !didLongPressLang) {
                        handleSpacebarTap()
                    } else if (didSwipeCursor) {
                        updateSuggestions(immediate = false, animateBar = true)
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    mainHandler.removeCallbacks(longPressLangRunnable)
                    v.isPressed = false
                    animateKeyUp(v)
                    true
                }
                else -> false
            }
        }

        btnReturnContainer.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    flushActiveKeyForRollover()
                    v.isPressed = true
                    animateKeyDown(v)
                    performFeedback(v, KeySoundType.MODIFIER)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    animateKeyUp(v)
                    executeDynamicReturnAction()
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    animateKeyUp(v)
                    true
                }
                else -> false
            }
        }

        btnEmojiKey.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    flushActiveKeyForRollover()
                    v.isPressed = true
                    animateKeyDown(v)
                    performFeedback(v, KeySoundType.MODIFIER)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    animateKeyUp(v)
                    toggleEmojiDrawer(!isEmojiOpen)
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    animateKeyUp(v)
                    true
                }
                else -> false
            }
        }

        btnEmoji.setOnClickListener {
            flushActiveKeyForRollover()
            if (hot.animMaster) IosMotion.popSpring(it, startScale = 0.80f, durationMs = animDur(180L))
            performFeedback(it, KeySoundType.MODIFIER)
            if (hot.emojiKeyOnRow4) {
                // Bottom-left Globe button (like Pic 2): cycle languages if 2+ active, otherwise open keyboard picker!
                if (FrostPrefs.getActiveLanguages(this).size > 1) {
                    FrostPrefs.cycleLanguage(this)
                    buildKeyRows()
                    applySizingAndAppearance(force = false)
                } else {
                    val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                    imm.showInputMethodPicker()
                }
            } else {
                toggleEmojiDrawer(!isEmojiOpen)
            }
        }

        btnEmoji.setOnLongClickListener {
            if (hot.emojiKeyOnRow4) {
                performFeedback(it, KeySoundType.MODIFIER)
                val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showInputMethodPicker()
                true
            } else {
                false
            }
        }

        btnMic.setOnClickListener {
            flushActiveKeyForRollover()
            if (hot.animMaster) IosMotion.popSpring(it, startScale = 0.80f, durationMs = animDur(180L))
            performFeedback(it, KeySoundType.MODIFIER)
            triggerVoiceInput()
        }

        // Floating iOS Accessory Toolbar: ✓ (Done / Dismiss), ⌄ (Next Field), ⌃ (Previous Field)
        btnToolbarDone.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    flushActiveKeyForRollover()
                    v.isPressed = true
                    performFeedback(v, KeySoundType.MODIFIER)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    dismissPopupImmediately()
                    requestHideSelf(0)
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    true
                }
                else -> false
            }
        }

        btnToolbarNext.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    flushActiveKeyForRollover()
                    v.isPressed = true
                    performFeedback(v, KeySoundType.MODIFIER)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    toolbarPrevEngaged = true
                    navigateToAdjacentField(forward = true)
                    updateAccessoryToolbarState(currentInputEditorInfo)
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    true
                }
                else -> false
            }
        }

        btnToolbarPrev.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    flushActiveKeyForRollover()
                    v.isPressed = true
                    performFeedback(v, KeySoundType.MODIFIER)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    navigateToAdjacentField(forward = false)
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    true
                }
                else -> false
            }
        }
    }

    private fun triggerVoiceInput() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        if (FrostPrefs.isVoiceDirectMode(this)) {
            val enabledImis = imm.enabledInputMethodList
            for (imi in enabledImis) {
                val subtypes = imm.getEnabledInputMethodSubtypeList(imi, true)
                for (st in subtypes) {
                    if (st.mode.equals("voice", ignoreCase = true)) {
                        try {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                switchInputMethod(imi.id, st)
                                return
                            }
                        } catch (_: Exception) {
                        }
                    }
                }
            }
        }
        imm.showInputMethodPicker()
    }

    private fun navigateToAdjacentField(forward: Boolean) {
        val ic = currentInputConnection ?: return
        val editorAction = if (forward) EditorInfo.IME_ACTION_NEXT else EditorInfo.IME_ACTION_PREVIOUS
        val handled = try {
            ic.performEditorAction(editorAction)
        } catch (_: Exception) {
            false
        }
        if (!handled) {
            val now = android.os.SystemClock.uptimeMillis()
            val meta = if (forward) 0 else KeyEvent.META_SHIFT_ON
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_TAB, 0, meta))
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_TAB, 0, meta))
        }
    }

    private fun updateAccessoryToolbarState(info: EditorInfo?) {
        if (!::floatingAccessoryBar.isInitialized) return
        val action = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        val hasPrevFlag = action == EditorInfo.IME_ACTION_PREVIOUS
        btnToolbarDone.alpha = 1.0f
        btnToolbarNext.alpha = 0.96f
        // Match screenshot aesthetic: Up chevron subtly muted until user steps forward or field requests Previous
        btnToolbarPrev.alpha = if (hasPrevFlag || toolbarPrevEngaged) 0.96f else 0.42f
    }

    private fun updateAccessoryToolbarAppearance() {
        if (!::floatingAccessoryBar.isInitialized) return
        val showToolbar = hot.accessoryToolbarEnabled && !isEmojiOpen
        floatingAccessoryBar.visibility = if (showToolbar) View.VISIBLE else View.GONE
        if (!showToolbar) {
            SamsungBlurHelper.clearViewBlur(floatingAccessoryBar)
            return
        }

        val d = resources.displayMetrics.density
        val cornerPx = 20f * d
        val effTheme = hot.effectiveTheme
        val isLight = hot.isLight
        val iconTint = if (isLight) Color.parseColor("#181A1F") else Color.WHITE

        btnToolbarDone.setColorFilter(iconTint, PorterDuff.Mode.SRC_IN)
        btnToolbarNext.setColorFilter(iconTint, PorterDuff.Mode.SRC_IN)
        btnToolbarPrev.setColorFilter(iconTint, PorterDuff.Mode.SRC_IN)

        when (effTheme) {
            "BlurGlass", "BlurGlassLight" -> {
                SamsungBlurHelper.applyFloatingPillBlur(
                    context = this,
                    pillView = floatingAccessoryBar,
                    blurRadius = FrostPrefs.getBlurRadius(this),
                    tintPercent = FrostPrefs.getTintPercent(this),
                    cornerPx = cornerPx,
                    isLight = isLight,
                    engineMode = hot.blurEngineMode
                )
            }
            "Light" -> {
                SamsungBlurHelper.clearViewBlur(floatingAccessoryBar)
                floatingAccessoryBar.background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = cornerPx
                    setColor(Color.parseColor("#F5F7FA"))
                    setStroke((1f * d).toInt().coerceAtLeast(1), Color.parseColor("#CFD5DF"))
                }
            }
            "Oled" -> {
                SamsungBlurHelper.clearViewBlur(floatingAccessoryBar)
                floatingAccessoryBar.background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = cornerPx
                    setColor(Color.parseColor("#0B0B0D"))
                    setStroke((1f * d).toInt().coerceAtLeast(1), Color.parseColor("#28282E"))
                }
            }
            "Frost" -> {
                SamsungBlurHelper.clearViewBlur(floatingAccessoryBar)
                floatingAccessoryBar.background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(Color.parseColor("#182A3F"), Color.parseColor("#122030"))
                ).apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = cornerPx
                    setStroke((1f * d).toInt().coerceAtLeast(1), Color.parseColor("#3E6A96"))
                }
            }
            else -> {
                // Classic dark floating pill matching 1000015951.jpg!
                SamsungBlurHelper.clearViewBlur(floatingAccessoryBar)
                floatingAccessoryBar.background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(Color.parseColor("#1E1E21"), Color.parseColor("#19191C"))
                ).apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = cornerPx
                    setStroke((1f * d).toInt().coerceAtLeast(1), Color.parseColor("#3C3C40"))
                }
            }
        }
        updateAccessoryToolbarState(currentInputEditorInfo)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachBackspaceTouch(button: View) {
        button.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    flushActiveKeyForRollover()
                    v.isPressed = true
                    animateKeyDown(v)
                    performFeedback(v, KeySoundType.DELETE)
                    deleteTicks = 0
                    deleteOneChar()
                    mainHandler.postDelayed(deleteRunnable, 230L)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    animateKeyUp(v)
                    mainHandler.removeCallbacks(deleteRunnable)
                    true
                }
                else -> false
            }
        }
    }

    private fun handleSpacebarTap() {
        lastAutoSpaceInserted = false
        toolbarPrevEngaged = false
        val ic = currentInputConnection ?: return
        val now = System.currentTimeMillis()
        val before = ic.getTextBeforeCursor(40, 0)?.toString() ?: ""

        val sensitive = isSensitiveOrNoSuggestField()
        val disableSmartPunct = sensitive || fieldProfile == FieldProfile.EMAIL || fieldProfile == FieldProfile.URL

        val typedWord = predictor.extractCurrentWord(before)
        if (typedWord.isNotEmpty() && !sensitive) {
            if (hot.snippetsAutoExpand) {
                val expansion = predictor.findExactSnippet(typedWord)
                if (expansion != null) {
                    ic.deleteSurroundingText(typedWord.length, 0)
                    ic.commitText("$expansion ", 1)
                    lastAutoSpaceInserted = true
                    lastSpaceTapTime = now
                    updateSuggestions(immediate = false, animateBar = true)
                    return
                }
            }
            predictor.learn(typedWord)
        }

        if (!disableSmartPunct &&
            hot.doubleSpacePeriod &&
            now - lastSpaceTapTime < 320L &&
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
        updateSuggestions(immediate = false, animateBar = true)
    }

    private fun deleteOneChar() {
        lastAutoSpaceInserted = false
        toolbarPrevEngaged = false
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
        updateSuggestions(immediate = false, animateBar = true)
    }

    private fun deletePreviousWord() {
        lastAutoSpaceInserted = false
        toolbarPrevEngaged = false
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(30, 0)?.toString() ?: return
        if (before.isEmpty()) return
        var i = before.length - 1
        while (i >= 0 && before[i].isWhitespace()) i--
        while (i >= 0 && !before[i].isWhitespace()) i--
        val count = before.length - 1 - i
        if (count > 0) {
            ic.deleteSurroundingText(count, 0)
            updateSuggestions(immediate = false, animateBar = true)
        }
    }

    // Two-thumb fast rollover: commits any still-pressed previous key in exact order before the new key fires!
    private fun flushActiveKeyForRollover(dismissPopup: Boolean = true) {
        cancelLongPressNumber()
        val prev = activePressedKey
        if (prev == null) {
            if (dismissPopup) dismissPopupImmediately()
            return
        }
        val label = activePressedLabel
        activePressedKey = null
        activePressedLabel = ""
        prev.isPressed = false
        animateKeyUp(prev)
        if (dismissPopup) dismissPopupImmediately()
        if (!longPressTriggeredForActiveKey && label.isNotEmpty()) {
            commitCharacter(label)
        }
        longPressTriggeredForActiveKey = false
    }

    private fun clearActivePressedKey() {
        cancelLongPressNumber()
        activePressedKey?.isPressed = false
        activePressedKey = null
        activePressedLabel = ""
        longPressTriggeredForActiveKey = false
    }

    private fun cancelLongPressNumber() {
        longPressNumRunnable?.let { mainHandler.removeCallbacks(it) }
        longPressNumRunnable = null
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildNumberRow() {
        numberRow.removeAllViews()
        numberKeys.clear()
        val d = resources.displayMetrics.density
        val keyGapH = (FrostPrefs.getKeyGapHDp(this) * d).toInt()
        val radiusPx = FrostPrefs.getKeyRadiusDp(this) * d
        val theme = hot.effectiveTheme
        val fgColor = if (hot.isLight) Color.parseColor("#141518") else Color.WHITE

        numberRowKeys.forEach { num ->
            val tv = TextView(this).apply {
                text = num
                textSize = 17.5f
                typeface = cachedKeyTf
                includeFontPadding = false
                setTextColor(fgColor)
                gravity = Gravity.CENTER
                background = obtainKeyDrawable(radiusPx, isAction = false, theme = theme, insetH = keyGapH)
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                            flushActiveKeyForRollover(dismissPopup = false)
                            v.isPressed = true
                            animateKeyDown(v)
                            performFeedback(v, KeySoundType.LETTER)
                            showKeyPopup(v, num)
                            true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                            v.isPressed = false
                            animateKeyUp(v)
                            hideKeyPopupDelayed()
                            commitCharacter(num)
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
            numberKeys.add(tv)
            numberRow.addView(tv)
        }
    }

    private fun getAlphaRowsForLanguage(): List<List<String>> {
        return when (FrostPrefs.getCurrentLanguage(this)) {
            "DE" -> alphaRowsDe
            "FR" -> alphaRowsFr
            "ES" -> alphaRowsEs
            "HI" -> alphaRowsHi
            else -> alphaRowsEn
        }
    }

    private fun buildKeyRows() {
        val isCupertino = hot.isCupertino
        val lang = FrostPrefs.getCurrentLanguage(this)
        val rowSig = "${mode.name}|$lang|$isCupertino|${hot.showSubHints}"
        if (rowSig == lastBuiltKeySignature && letterKeys.isNotEmpty()) {
            refreshKeyLabels()
            return
        }
        lastBuiltKeySignature = rowSig

        val rows = when (mode) {
            KeyboardMode.ALPHA -> getAlphaRowsForLanguage()
            KeyboardMode.SYMBOLS_1 -> if (isCupertino) cupertinoSymbolRows1 else symbolRows1
            KeyboardMode.SYMBOLS_2 -> symbolRows2
        }
        val d = resources.displayMetrics.density
        val r2Pad = if (rows[1].size >= 10) (2 * d).toInt() else (18 * d).toInt()
        row2.setPadding(r2Pad, 0, r2Pad, 0)

        letterKeys.clear()
        populateRow(row1, rows[0], isTopAlphaRow = (mode == KeyboardMode.ALPHA))
        populateRow(row2, rows[1], isTopAlphaRow = false)
        populateRow(row3, rows[2], isTopAlphaRow = false)
        lastLayoutSignature = ""
        refreshKeyLabels()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun populateRow(container: LinearLayout, keys: List<String>, isTopAlphaRow: Boolean) {
        container.removeAllViews()
        val d = resources.displayMetrics.density
        val keyGapH = (FrostPrefs.getKeyGapHDp(this) * d).toInt()
        val radiusPx = FrostPrefs.getKeyRadiusDp(this) * d
        val theme = hot.effectiveTheme
        val fgColor = if (hot.isLight) Color.parseColor("#141518") else Color.WHITE
        val hintColor = if (hot.isLight) Color.parseColor("#888D97") else Color.parseColor("#8E9198")
        val hintSizePx = 9.5f * resources.displayMetrics.scaledDensity

        keys.forEachIndexed { idx, rawLabel ->
            val lowerRaw = rawLabel.lowercase()
            val altDigit = if (isTopAlphaRow && idx < numberRowKeys.size) numberRowKeys[idx] else null
            val displayHint = when {
                !hot.showSubHints || mode != KeyboardMode.ALPHA -> null
                altDigit != null -> altDigit
                else -> subHintMap[lowerRaw]
            }
            val keyView = FrostKeyView(this).apply {
                text = rawLabel
                textSize = hot.keyFontSp
                typeface = cachedKeyTf
                includeFontPadding = false
                setTextColor(fgColor)
                gravity = Gravity.CENTER
                subHint = displayHint
                hintInsetRightPx = keyGapH.toFloat()
                updateHintStyle(hintColor, hintSizePx, cachedUiRegularTf)
                background = obtainKeyDrawable(radiusPx, isAction = false, theme = theme, insetH = keyGapH)
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    1f
                )

                setOnTouchListener { v, event ->
                    val tv = v as FrostKeyView
                    val labelNow = tv.text.toString()
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                            flushActiveKeyForRollover(dismissPopup = false)
                            tv.isPressed = true
                            animateKeyDown(tv)
                            activePressedKey = tv
                            activePressedLabel = labelNow
                            longPressTriggeredForActiveKey = false
                            performFeedback(tv, KeySoundType.LETTER)
                            showKeyPopup(tv, labelNow)

                            val altCommit = when {
                                !hot.longPressNumbers || mode != KeyboardMode.ALPHA -> null
                                altDigit != null -> altDigit
                                isShifted || isCapsLock -> subCommitUpperMap[lowerRaw]
                                else -> subCommitLowerMap[lowerRaw]
                            }
                            if (altCommit != null) {
                                val lpRun = Runnable {
                                    if (activePressedKey === tv) {
                                        longPressTriggeredForActiveKey = true
                                        activePressedLabel = altCommit
                                        showKeyPopup(tv, altCommit)
                                        if (hot.hapticsEnabled) {
                                            tv.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                    }
                                }
                                longPressNumRunnable = lpRun
                                mainHandler.postDelayed(lpRun, 380L)
                            }
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val pad = tv.height * 0.45f
                            val outOfBounds = event.x < -pad || event.x > tv.width + pad ||
                                event.y < -pad || event.y > tv.height + pad
                            if (outOfBounds && activePressedKey === tv) {
                                cancelLongPressNumber()
                                tv.isPressed = false
                                animateKeyUp(tv)
                                activePressedKey = null
                                activePressedLabel = ""
                                longPressTriggeredForActiveKey = false
                                dismissPopupImmediately()
                            }
                            true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                            cancelLongPressNumber()
                            tv.isPressed = false
                            animateKeyUp(tv)
                            if (activePressedKey === tv) {
                                hideKeyPopupDelayed()
                            } else {
                                dismissPopupImmediately()
                            }
                            if (activePressedKey === tv) {
                                val toCommit = activePressedLabel
                                activePressedKey = null
                                activePressedLabel = ""
                                longPressTriggeredForActiveKey = false
                                commitCharacter(toCommit)
                            }
                            true
                        }
                        MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_OUTSIDE -> {
                            cancelLongPressNumber()
                            tv.isPressed = false
                            animateKeyUp(tv)
                            if (activePressedKey === tv) {
                                activePressedKey = null
                                activePressedLabel = ""
                                longPressTriggeredForActiveKey = false
                            }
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

        // Smart punctuation spacing: remove auto-inserted trailing space before . , ! ? : ;
        if (hot.smartPunctSpace && lastAutoSpaceInserted && charStr.length == 1 && charStr[0] in listOf('.', ',', '!', '?', ':', ';')) {
            val before = ic.getTextBeforeCursor(2, 0)?.toString() ?: ""
            if (before.endsWith(" ")) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText("$charStr ", 1)
                lastAutoSpaceInserted = true
                checkAutoCapitalize(currentInputEditorInfo)
                updateSuggestions(immediate = false, animateBar = true)
                return
            }
        }
        lastAutoSpaceInserted = false
        toolbarPrevEngaged = false

        ic.commitText(charStr, 1)

        if (mode == KeyboardMode.ALPHA && isShifted && !isCapsLock) {
            isShifted = false
            refreshKeyLabels()
        }
        updateSuggestions(immediate = false, animateBar = true)
    }

    private fun setTextSizeIfChanged(tv: TextView, sp: Float) {
        val desiredPx = sp * resources.displayMetrics.scaledDensity
        if (abs(tv.textSize - desiredPx) > 0.5f) {
            tv.textSize = sp
        }
    }

    private fun refreshKeyLabels() {
        val baseSp = hot.keyFontSp
        val iconTint = if (hot.wallpaperActive || !hot.isLight || (hot.effectiveTheme == "BlurGlassLight" && hot.darkKeyTint)) Color.WHITE else Color.parseColor("#1C1D22")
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
                imgShift.setColorFilter(iconTint, PorterDuff.Mode.SRC_IN)
                val upper = isShifted || isCapsLock
                val targetSp = if (upper) (baseSp - 2f).coerceAtLeast(13f) else baseSp
                letterKeys.forEach { tv ->
                    val current = tv.text.toString()
                    val next = if (upper) current.uppercase() else current.lowercase()
                    if (next != current) tv.text = next
                    setTextSizeIfChanged(tv, targetSp)
                }
            }
            KeyboardMode.SYMBOLS_1 -> {
                imgShift.visibility = View.GONE
                txtShiftSymbol.visibility = View.VISIBLE
                txtShiftSymbol.text = "#+="
                val targetSp = (baseSp - 1f).coerceAtLeast(14f)
                letterKeys.forEach { setTextSizeIfChanged(it, targetSp) }
            }
            KeyboardMode.SYMBOLS_2 -> {
                imgShift.visibility = View.GONE
                txtShiftSymbol.visibility = View.VISIBLE
                txtShiftSymbol.text = "123"
                val targetSp = (baseSp - 1f).coerceAtLeast(14f)
                letterKeys.forEach { setTextSizeIfChanged(it, targetSp) }
            }
        }
    }

    private fun checkAutoCapitalize(info: EditorInfo?) {
        if (!hot.autoCap || mode != KeyboardMode.ALPHA || isCapsLock) return
        if (fieldProfile == FieldProfile.EMAIL ||
            fieldProfile == FieldProfile.URL ||
            fieldProfile == FieldProfile.PASSWORD ||
            fieldProfile == FieldProfile.NO_SUGGESTIONS
        ) {
            if (isShifted) {
                isShifted = false
                refreshKeyLabels()
            }
            return
        }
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
        if (isSensitiveOrNoSuggestField()) return
        val before = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString() ?: return
        val word = predictor.extractCurrentWord(before)
        if (word.isNotEmpty()) predictor.learn(word)
    }

    // Async background prediction pipeline — ZERO UI-thread stalls!
    private fun updateSuggestions(immediate: Boolean = false, animateBar: Boolean = true) {
        suggestRunnable?.let { mainHandler.removeCallbacks(it) }
        val r = Runnable { dispatchBackgroundSuggestionUpdate(animateBar) }
        suggestRunnable = r
        if (immediate) {
            r.run()
        } else {
            mainHandler.postDelayed(r, 30L)
        }
    }

    private fun dispatchBackgroundSuggestionUpdate(animateBar: Boolean) {
        if (isSensitiveOrNoSuggestField()) {
            hasActiveSuggestions = false
            sugSlots.forEach { it.setTextAnimated("") }
            if (otpPill.visibility != View.VISIBLE && activeClipText.isNullOrEmpty()) {
                suggestionsRow.visibility = View.INVISIBLE
            } else if (!activeClipText.isNullOrEmpty() && otpPill.visibility != View.VISIBLE) {
                suggestionsRow.visibility = View.VISIBLE
            }
            syncSuggestionBarVisibility(animate = animateBar)
            return
        }
        val seq = predictSeq.incrementAndGet()
        val ic = currentInputConnection
        if (ic == null) {
            hasActiveSuggestions = false
            syncSuggestionBarVisibility(animate = animateBar)
            return
        }

        val before = try {
            ic.getTextBeforeCursor(40, 0)?.toString() ?: ""
        } catch (_: Exception) {
            ""
        }

        predictExecutor.execute {
            if (predictSeq.get() != seq) return@execute
            val res = predictor.getSuggestionResult(before)
            if (predictSeq.get() != seq) return@execute
            mainHandler.post {
                if (predictSeq.get() == seq && ::rootView.isInitialized) {
                    hasActiveSuggestions = res.hasSuggestions
                    if (otpPill.visibility != View.VISIBLE) {
                        suggestionsRow.visibility = View.VISIBLE
                    }
                    val hasInlineClip = !activeClipText.isNullOrEmpty() && centerClipContainer.visibility == View.VISIBLE
                    if (hasInlineClip) {
                        // Center slot displays the inline clipboard item; left & right slots suggest words normally!
                        val leftWord = res.items.getOrElse(0) { "" }
                        val rightWord = if (res.isTypingWord && res.items.getOrElse(1) { "" }.isNotBlank()) {
                            res.items[1]
                        } else {
                            res.items.getOrElse(2) { res.items.getOrElse(1) { "" } }
                        }
                        sugSlots[0].setTextAnimated(leftWord)
                        sugSlots[1].setTextAnimated(res.items.getOrElse(1) { "" })
                        sugSlots[2].setTextAnimated(rightWord)
                    } else {
                        sugSlots.forEachIndexed { idx, slot ->
                            slot.setTextAnimated(res.items.getOrElse(idx) { "" })
                        }
                    }
                    syncSuggestionBarVisibility(animate = animateBar)
                }
            }
        }
    }

    private fun setupEmojiDrawer() {
        btnEmojiBackAbc.setOnClickListener {
            performFeedback(it, KeySoundType.MODIFIER)
            toggleEmojiDrawer(false)
        }

        btnEmojiMic.setOnClickListener {
            performFeedback(it, KeySoundType.MODIFIER)
            triggerVoiceInput()
        }

        attachBackspaceTouch(btnEmojiBackspace)

        emojiSearchBar.setOnClickListener {
            performFeedback(it, KeySoundType.MODIFIER)
            val showChips = emojiQuickSearchRow.visibility != View.VISIBLE
            emojiQuickSearchRow.visibility = if (showChips) View.VISIBLE else View.GONE
            if (showChips) refreshEmojiSearchChips()
        }

        btnClearEmojiSearch.setOnClickListener {
            performFeedback(it, KeySoundType.DELETE)
            activeEmojiFilterName = null
            activeEmojiFilterList = null
            tvEmojiSearchHint.text = "Search Emoji"
            btnClearEmojiSearch.visibility = View.GONE
            emojiQuickSearchRow.visibility = View.GONE
            refreshEmojiCategory()
        }

        emojiCategoryTabs.removeAllViews()
        EmojiData.categories.forEachIndexed { index, category ->
            val tab = TextView(this).apply {
                text = category.icon
                textSize = 15.5f
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    1f
                )
                setOnClickListener {
                    performFeedback(it, KeySoundType.MODIFIER)
                    activeEmojiFilterName = null
                    activeEmojiFilterList = null
                    tvEmojiSearchHint.text = "Search Emoji"
                    btnClearEmojiSearch.visibility = View.GONE
                    selectedEmojiTab = index
                    refreshEmojiCategory()
                }
            }
            emojiCategoryTabs.addView(tab)
        }

        refreshEmojiSearchChips()
        refreshEmojiCategory()
    }

    private fun refreshEmojiSearchChips() {
        emojiSearchChips.removeAllViews()
        val d = resources.displayMetrics.density
        val isLight = hot.isLight
        EmojiData.quickSearchFilters.forEach { (name, list) ->
            val selected = activeEmojiFilterName == name
            val chip = TextView(this).apply {
                text = "${list.first()} $name"
                textSize = 12.5f
                typeface = cachedUiMediumTf
                setTextColor(
                    when {
                        selected -> Color.WHITE
                        isLight -> Color.parseColor("#24262C")
                        else -> Color.parseColor("#E4E4EC")
                    }
                )
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 14f * d
                    setColor(
                        when {
                            selected -> Color.parseColor("#2B7CF6")
                            isLight -> Color.WHITE
                            else -> Color.parseColor("#383940")
                        }
                    )
                }
                setPadding((10 * d).toInt(), (4 * d).toInt(), (10 * d).toInt(), (4 * d).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (6 * d).toInt()
                }
                setOnClickListener {
                    performFeedback(it, KeySoundType.MODIFIER)
                    activeEmojiFilterName = name
                    activeEmojiFilterList = list
                    tvEmojiSearchHint.text = "Filter: $name"
                    btnClearEmojiSearch.visibility = View.VISIBLE
                    refreshEmojiSearchChips()
                    refreshEmojiCategory()
                }
            }
            emojiSearchChips.addView(chip)
        }
    }

    private fun toggleEmojiDrawer(open: Boolean) {
        isEmojiOpen = open
        dismissPopupImmediately()
        if (open) {
            sugBarAnimator?.cancel()
            floatingAccessoryBar.visibility = View.GONE
            suggestionBar.visibility = View.GONE
            mainKeysContainer.visibility = View.GONE
            numberPadContainer.visibility = View.GONE
            emojiDrawerContainer.visibility = View.VISIBLE
            animateDrawerReveal(emojiDrawerContainer)
            ensureEmojiFontLoaded()
            refreshEmojiSearchChips()
            refreshEmojiCategory()
        } else {
            emojiDrawerContainer.visibility = View.GONE
            val revealed = if (isNumberPadOpen) numberPadContainer else mainKeysContainer
            mainKeysContainer.visibility = if (isNumberPadOpen) View.GONE else View.VISIBLE
            numberPadContainer.visibility = if (isNumberPadOpen) View.VISIBLE else View.GONE
            animateDrawerReveal(revealed)
            updateAccessoryToolbarAppearance()
            syncSuggestionBarVisibility(animate = false)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun refreshEmojiCategory() {
        val isLight = hot.isLight
        val activeTabBg = if (isLight) R.drawable.bg_emoji_tab_active_light else R.drawable.bg_emoji_tab_active
        val activeTabColor = if (isLight) Color.parseColor("#141518") else Color.WHITE
        val inactiveTabColor = if (isLight) Color.parseColor("#7D828C") else Color.parseColor("#8A8D96")

        for (i in 0 until emojiCategoryTabs.childCount) {
            val child = emojiCategoryTabs.getChildAt(i) as? TextView ?: continue
            val isSel = activeEmojiFilterList == null && i == selectedEmojiTab
            child.setBackgroundResource(if (isSel) activeTabBg else 0)
            child.setTextColor(if (isSel) activeTabColor else inactiveTabColor)
            if (isSel && hot.animMaster && hot.drawerAnim != "off") {
                IosMotion.popSpring(child, startScale = 0.84f, durationMs = animDur(190L))
            }
        }
        if (hot.animMaster && hot.drawerAnim != "off") {
            emojiGrid.animate().cancel()
            emojiGrid.alpha = 0.55f
            emojiGrid.translationY = 5f * resources.displayMetrics.density
            emojiGrid.animate().alpha(1f).translationY(0f).setDuration(animDur(120L)).setInterpolator(snappyInterpolator).start()
        }

        val emojis = when {
            activeEmojiFilterList != null -> {
                tvEmojiCategoryTitle.text = "Search results · ${activeEmojiFilterName ?: ""}"
                activeEmojiFilterList!!
            }
            selectedEmojiTab == 0 -> {
                tvEmojiCategoryTitle.text = EmojiData.categories[0].title
                cachedRecentEmojis
            }
            else -> {
                val cat = EmojiData.categories[selectedEmojiTab]
                tvEmojiCategoryTitle.text = cat.title
                cat.emojis
            }
        }

        val tf = emojiTypeface
        emojiGrid.adapter = object : BaseAdapter() {
            override fun getCount(): Int = emojis.size
            override fun getItem(position: Int): Any = emojis[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val tv = (convertView as? TextView) ?: TextView(this@FrostKeyboardService).apply {
                    textSize = 26f
                    gravity = Gravity.CENTER
                    setPadding(0, 8, 0, 8)
                }
                val emoji = emojis[position]
                tv.typeface = tf
                tv.text = emoji

                tv.setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            performFeedback(v, KeySoundType.LETTER)
                            showKeyPopup(v, emoji, isEmoji = true)
                            v.animate().scaleX(1.22f).scaleY(1.22f).setDuration(animDur(65L)).setInterpolator(snappyInterpolator).start()
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            v.animate().scaleX(1f).scaleY(1f).setDuration(animDur(140L)).setInterpolator(springInterpolator).start()
                            hideKeyPopupDelayed()
                            currentInputConnection?.commitText(emoji, 1)
                            cachedRecentEmojis.remove(emoji)
                            cachedRecentEmojis.add(0, emoji)
                            if (cachedRecentEmojis.size > 32) cachedRecentEmojis.removeAt(cachedRecentEmojis.lastIndex)
                            FrostPrefs.addRecentEmoji(this@FrostKeyboardService, emoji)
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            v.animate().scaleX(1f).scaleY(1f).setDuration(60L).start()
                            dismissPopupImmediately()
                            true
                        }
                        else -> false
                    }
                }
                return tv
            }
        }
    }

    private fun playSoundOnly(type: KeySoundType, gainMultiplier: Float = 1.0f) {
        if (!hot.soundEnabled) return
        val vol = (hot.soundVol * gainMultiplier).coerceIn(0.05f, 1.0f)
        val sid = when (type) {
            KeySoundType.LETTER -> soundClickId
            KeySoundType.DELETE -> soundDeleteId
            KeySoundType.MODIFIER -> soundModifierId
        }
        if (sid != 0) {
            soundPool?.play(sid, vol, vol, 1, 0, 1.0f)
        }
    }

    private fun performFeedback(view: View, type: KeySoundType) {
        if (hot.hapticsEnabled) {
            val vib = vibrator
            val eff = if (type == KeySoundType.LETTER) cachedLetterVib else cachedModVib
            if (vib != null && eff != null) {
                try {
                    vib.vibrate(eff)
                } catch (_: Exception) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
            } else {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
        }
        playSoundOnly(type, 1.0f)
    }
}
