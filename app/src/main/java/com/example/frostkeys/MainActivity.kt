package com.example.frostkeys

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import kotlin.math.sin

class MainActivity : AppCompatActivity() {

    private lateinit var mainAppRoot: FrameLayout
    private lateinit var ambientAuroraGlow: View
    private lateinit var mainScrollView: ScrollView
    private lateinit var heroGlassCard: LinearLayout
    private lateinit var tvAppBrandTitle: TextView
    private lateinit var tvBrandVersionChip: TextView
    private lateinit var tvSetupStatus: TextView
    private lateinit var tvHeroThemeChip: TextView
    private lateinit var tvHeroCornersChip: TextView
    private lateinit var miniKeyboardPreview: LinearLayout
    private lateinit var previewRow1: LinearLayout
    private lateinit var previewRow2: LinearLayout
    private lateinit var previewRow3: LinearLayout

    private lateinit var lblQuickSetup: TextView
    private lateinit var cardQuickSetup: LinearLayout
    private lateinit var btnEnableKeyboard: TextView
    private lateinit var btnSwitchKeyboard: TextView
    private lateinit var lblLiveTest: TextView
    private lateinit var testBoxCard: LinearLayout
    private lateinit var testFieldChips: LinearLayout
    private lateinit var etLiveTest: EditText
    private lateinit var lblHomeQuickPrefs: TextView
    private lateinit var cardHomeQuickPrefs: LinearLayout

    private lateinit var tabPageHome: LinearLayout
    private lateinit var tabPageStyle: LinearLayout
    private lateinit var tabPageTyping: LinearLayout
    private lateinit var tabPageTools: LinearLayout

    private lateinit var liquidGlassTabDock: FrameLayout
    private lateinit var liquidTabIndicator: View
    private lateinit var liquidTabRow: LinearLayout
    private lateinit var tabIcons: List<ImageView>
    private lateinit var tabLabels: List<TextView>
    private lateinit var tabPages: List<LinearLayout>

    private lateinit var appTheme: AppThemeSpec
    private var activeTabIndex = 0
    private var selectedTestMode = 0
    private var hasPlayedLaunchCascade = false
    private var auroraAnimator: ObjectAnimator? = null
    private var pillSlideAnimator: ValueAnimator? = null

    private val testModes = listOf(
        Triple("Text", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_MULTI_LINE, EditorInfo.IME_ACTION_NONE),
        Triple("Search", InputType.TYPE_CLASS_TEXT, EditorInfo.IME_ACTION_SEARCH),
        Triple("Email", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, EditorInfo.IME_ACTION_NEXT),
        Triple("URL", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI, EditorInfo.IME_ACTION_GO),
        Triple("Number", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL, EditorInfo.IME_ACTION_DONE),
        Triple("Phone", InputType.TYPE_CLASS_PHONE, EditorInfo.IME_ACTION_SEND),
        Triple("Password", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD, EditorInfo.IME_ACTION_DONE)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        mainAppRoot = findViewById(R.id.mainAppRoot)
        ambientAuroraGlow = findViewById(R.id.ambientAuroraGlow)
        mainScrollView = findViewById(R.id.mainScrollView)
        heroGlassCard = findViewById(R.id.heroGlassCard)
        tvAppBrandTitle = findViewById(R.id.tvAppBrandTitle)
        tvBrandVersionChip = findViewById(R.id.tvBrandVersionChip)
        tvSetupStatus = findViewById(R.id.tvSetupStatus)
        tvHeroThemeChip = findViewById(R.id.tvHeroThemeChip)
        tvHeroCornersChip = findViewById(R.id.tvHeroCornersChip)
        miniKeyboardPreview = findViewById(R.id.miniKeyboardPreview)
        previewRow1 = findViewById(R.id.previewRow1)
        previewRow2 = findViewById(R.id.previewRow2)
        previewRow3 = findViewById(R.id.previewRow3)

        lblQuickSetup = findViewById(R.id.lblQuickSetup)
        cardQuickSetup = findViewById(R.id.cardQuickSetup)
        btnEnableKeyboard = findViewById(R.id.btnEnableKeyboard)
        btnSwitchKeyboard = findViewById(R.id.btnSwitchKeyboard)
        lblLiveTest = findViewById(R.id.lblLiveTest)
        testBoxCard = findViewById(R.id.testBoxCard)
        testFieldChips = findViewById(R.id.testFieldChips)
        etLiveTest = findViewById(R.id.etLiveTest)
        lblHomeQuickPrefs = findViewById(R.id.lblHomeQuickPrefs)
        cardHomeQuickPrefs = findViewById(R.id.cardHomeQuickPrefs)

        tabPageHome = findViewById(R.id.tabPageHome)
        tabPageStyle = findViewById(R.id.tabPageStyle)
        tabPageTyping = findViewById(R.id.tabPageTyping)
        tabPageTools = findViewById(R.id.tabPageTools)
        tabPages = listOf(tabPageHome, tabPageStyle, tabPageTyping, tabPageTools)

        liquidGlassTabDock = findViewById(R.id.liquidGlassTabDock)
        liquidTabIndicator = findViewById(R.id.liquidTabIndicator)
        liquidTabRow = findViewById(R.id.liquidTabRow)
        tabIcons = listOf(
            findViewById(R.id.iconTabHome),
            findViewById(R.id.iconTabStyle),
            findViewById(R.id.iconTabTyping),
            findViewById(R.id.iconTabTools)
        )
        tabLabels = listOf(
            findViewById(R.id.labelTabHome),
            findViewById(R.id.labelTabStyle),
            findViewById(R.id.labelTabTyping),
            findViewById(R.id.labelTabTools)
        )

        IosMotion.attachApplePress(btnEnableKeyboard, pressScale = 0.965f)
        IosMotion.attachApplePress(btnSwitchKeyboard, pressScale = 0.965f)

        btnEnableKeyboard.setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        btnSwitchKeyboard.setOnClickListener {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        val tabButtons = listOf<View>(
            findViewById(R.id.navTabHome),
            findViewById(R.id.navTabStyle),
            findViewById(R.id.navTabTyping),
            findViewById(R.id.navTabTools)
        )
        tabButtons.forEachIndexed { idx, btn ->
            IosMotion.attachApplePress(btn, pressScale = 0.92f, pressAlpha = 0.95f, haptic = true)
            btn.setOnClickListener { selectTab(idx, animate = true) }
        }

        liquidTabRow.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            positionTabIndicator(activeTabIndex, animate = false)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshAllUi()
        startAmbientAurora()
        if (!hasPlayedLaunchCascade) {
            hasPlayedLaunchCascade = true
            IosMotion.cascadeEntrance(tabPages[activeTabIndex], slideDirX = 0f)
            liquidGlassTabDock.translationY = 36f * resources.displayMetrics.density
            liquidGlassTabDock.alpha = 0f
            liquidGlassTabDock.animate()
                .translationY(0f)
                .alpha(1f)
                .setStartDelay(90L)
                .setDuration(420L)
                .setInterpolator(IosMotion.APPLE_FLUID)
                .start()
        }
    }

    override fun onPause() {
        super.onPause()
        auroraAnimator?.cancel()
        auroraAnimator = null
    }

    override fun onDestroy() {
        super.onDestroy()
        auroraAnimator?.cancel()
        pillSlideAnimator?.cancel()
    }

    private fun startAmbientAurora() {
        auroraAnimator?.cancel()
        ambientAuroraGlow.alpha = 0.72f
        auroraAnimator = ObjectAnimator.ofPropertyValuesHolder(
            ambientAuroraGlow,
            PropertyValuesHolder.ofFloat(View.ALPHA, 0.58f, 0.96f),
            PropertyValuesHolder.ofFloat(View.SCALE_X, 0.98f, 1.05f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.97f, 1.04f)
        ).apply {
            duration = 4600L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            start()
        }
    }

    private fun refreshAllUi() {
        appTheme = FrostThemeCatalog.resolveAppTheme(this)
        applyCompanionAppTheme()
        refreshHomeDashboard()
        rebuildHomeQuickPrefs()
        rebuildStyleTab()
        rebuildTypingTab()
        rebuildToolsTab()
        updateTabVisualStates(animateIndicator = false)
        FrostFontHelper.applyToHierarchy(window.decorView, this)
    }

    private fun selectTab(index: Int, animate: Boolean) {
        if (index == activeTabIndex && tabPages[index].visibility == View.VISIBLE) {
            // Tapping active tab smoothly scrolls to top like iOS!
            mainScrollView.smoothScrollTo(0, 0)
            IosMotion.popSpring(tabIcons[index], startScale = 0.82f, durationMs = 240L)
            return
        }
        val prevIndex = activeTabIndex
        val dirX = if (index > prevIndex) 1f else -1f
        activeTabIndex = index

        if (index != 0) {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(etLiveTest.windowToken, 0)
        }

        tabPages.forEachIndexed { idx, page ->
            if (idx == index) {
                page.visibility = View.VISIBLE
                page.alpha = 1f
                page.translationY = 0f
                if (animate) {
                    IosMotion.cascadeEntrance(page, slideDirX = dirX)
                }
            } else {
                page.animate().cancel()
                page.visibility = View.GONE
            }
        }
        mainScrollView.scrollTo(0, 0)
        updateTabVisualStates(animateIndicator = animate)
    }

    private fun updateTabVisualStates(animateIndicator: Boolean) {
        val activeCol = if (appTheme.isLight) appTheme.accentColor else Color.WHITE
        val inactiveCol = appTheme.secondaryText

        tabIcons.forEachIndexed { idx, iv ->
            val selected = idx == activeTabIndex
            iv.setColorFilter(if (selected) activeCol else inactiveCol, PorterDuff.Mode.SRC_IN)
            iv.animate().cancel()
            iv.animate()
                .scaleX(if (selected) 1.10f else 0.94f)
                .scaleY(if (selected) 1.10f else 0.94f)
                .translationY(if (selected) -1.2f * resources.displayMetrics.density else 0f)
                .setDuration(240L)
                .setInterpolator(IosMotion.APPLE_FLUID)
                .start()
        }
        tabLabels.forEachIndexed { idx, tv ->
            val selected = idx == activeTabIndex
            tv.setTextColor(if (selected) activeCol else inactiveCol)
        }
        positionTabIndicator(activeTabIndex, animate = animateIndicator)
    }

    /**
     * iOS 27 Liquid Glass Elastic Tab Pill:
     * Slides smoothly with Apple spring physics while dynamically stretching horizontally (liquid jelly morph)
     * mid-flight, then settling into a crisp specular glass capsule.
     */
    private fun positionTabIndicator(index: Int, animate: Boolean) {
        val rowW = liquidTabRow.width
        if (rowW <= 0) return
        val slotW = rowW / 4
        val lp = liquidTabIndicator.layoutParams
        if (lp.width != slotW) {
            lp.width = slotW
            liquidTabIndicator.layoutParams = lp
        }
        val startX = liquidTabIndicator.translationX
        val targetX = (slotW * index).toFloat()
        pillSlideAnimator?.cancel()

        if (!animate || kotlin.math.abs(targetX - startX) < 1f) {
            liquidTabIndicator.translationX = targetX
            liquidTabIndicator.scaleX = 1f
            liquidTabIndicator.scaleY = 1f
            return
        }

        val distanceTabs = (kotlin.math.abs(targetX - startX) / slotW.coerceAtLeast(1)).coerceIn(1f, 3f)
        val peakStretch = 0.14f + (distanceTabs - 1f) * 0.05f

        pillSlideAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 320L
            interpolator = IosMotion.APPLE_FLUID
            addUpdateListener { anim ->
                val rawT = anim.animatedFraction
                val eased = anim.animatedValue as Float
                liquidTabIndicator.translationX = startX + (targetX - startX) * eased
                // Smooth liquid stretch peaking at mid-flight (sin(pi * t))
                val jelly = sin(Math.PI * rawT.toDouble()).toFloat().coerceAtLeast(0f)
                liquidTabIndicator.scaleX = 1f + peakStretch * jelly
                liquidTabIndicator.scaleY = 1f - (peakStretch * 0.42f) * jelly
            }
            start()
        }
    }

    private fun applyCompanionAppTheme() {
        val t = appTheme
        val d = resources.displayMetrics.density

        @Suppress("DEPRECATION")
        window.statusBarColor = t.bgTop
        @Suppress("DEPRECATION")
        window.navigationBarColor = t.bgBottom
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = t.isLight
        controller.isAppearanceLightNavigationBars = t.isLight

        mainAppRoot.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(t.bgTop, t.bgMid, t.bgBottom)
        )

        // Ambient Top Liquid Glass Aurora Glow
        ambientAuroraGlow.background = GradientDrawable().apply {
            gradientType = GradientDrawable.RADIAL_GRADIENT
            setGradientCenter(0.5f, 0.08f)
            gradientRadius = 290f * d
            colors = intArrayOf(t.glowPrimary, Color.TRANSPARENT)
        }

        // Hero Glass Card with crisp specular border
        heroGlassCard.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(t.heroTop, t.heroBottom)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 28f * d
            setStroke(dp(1), t.heroStroke)
        }
        tvAppBrandTitle.setTextColor(t.primaryText)
        tvAppBrandTitle.letterSpacing = -0.02f
        tvBrandVersionChip.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f * d
            setColor(t.chipFill)
            setStroke(dp(1), t.cardStroke)
        }
        tvBrandVersionChip.setTextColor(t.accentSoftText)

        tvHeroThemeChip.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 14f * d
            setColor(t.chipFill)
        }
        tvHeroThemeChip.setTextColor(t.primaryText)
        tvHeroCornersChip.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 14f * d
            setColor(t.chipFill)
        }
        tvHeroCornersChip.setTextColor(t.secondaryText)

        listOf(lblQuickSetup, lblLiveTest, lblHomeQuickPrefs).forEach { it.setTextColor(t.sectionLabelText) }
        listOf(cardQuickSetup, testBoxCard, cardHomeQuickPrefs).forEach { card ->
            card.background = makeGlassCardDrawable()
        }

        btnEnableKeyboard.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 16f * d
            setColor(if (t.isLight) Color.parseColor("#EEF1F6") else Color.parseColor("#252B37"))
            setStroke(dp(1), t.cardStroke)
        }
        btnEnableKeyboard.setTextColor(t.primaryText)

        btnSwitchKeyboard.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(FrostThemeCatalog.lighten(t.accentColor, 0.16f), t.accentColor)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 16f * d
            setStroke(dp(1), Color.argb(105, 255, 255, 255))
        }
        btnSwitchKeyboard.setTextColor(Color.WHITE)

        etLiveTest.setTextColor(t.primaryText)
        etLiveTest.setHintTextColor(t.secondaryText)
        etLiveTest.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 15f * d
            setColor(if (t.isLight) Color.parseColor("#EEF1F6") else Color.parseColor("#1B2230"))
            setStroke(dp(1), t.cardStroke)
        }

        // Floating Dark Frosted Tab Dock (clean subtle matte border, zero glossy liquid-glass cyan!)
        val dockOuterRim = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                if (t.isLight) Color.argb(235, 220, 225, 234) else Color.argb(56, 255, 255, 255),
                if (t.isLight) Color.argb(165, 206, 212, 222) else Color.argb(22, 255, 255, 255)
            )
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 34f * d
        }
        val dockBody = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            if (t.isLight) {
                intArrayOf(Color.argb(246, 252, 253, 255), Color.argb(248, 240, 243, 249))
            } else {
                intArrayOf(Color.argb(242, 30, 31, 36), Color.argb(246, 22, 23, 27))
            }
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 33f * d
        }
        liquidGlassTabDock.background = LayerDrawable(arrayOf(dockOuterRim, dockBody)).apply {
            setLayerInset(1, dp(1), dp(1), dp(1), dp(1))
        }

        // Sliding Liquid Glass Active Tab Capsule
        liquidTabIndicator.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            if (t.isLight) {
                intArrayOf(
                    Color.argb(52, Color.red(t.accentColor), Color.green(t.accentColor), Color.blue(t.accentColor)),
                    Color.argb(28, Color.red(t.accentColor), Color.green(t.accentColor), Color.blue(t.accentColor))
                )
            } else {
                intArrayOf(
                    Color.argb(82, Color.red(t.accentColor), Color.green(t.accentColor), Color.blue(t.accentColor)),
                    Color.argb(46, Color.red(t.accentColor), Color.green(t.accentColor), Color.blue(t.accentColor))
                )
            }
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 28f * d
            setStroke(
                dp(1),
                if (t.isLight) Color.argb(105, Color.red(t.accentColor), Color.green(t.accentColor), Color.blue(t.accentColor))
                else Color.argb(85, Color.red(t.accentColor), Color.green(t.accentColor), Color.blue(t.accentColor))
            )
        }
    }

    private fun refreshHomeDashboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        val isEnabled = imm.enabledInputMethodList.any { it.packageName == packageName }
        tvSetupStatus.text = if (isEnabled) "Active & Ready · iOS 27 Universal Blur" else "Not enabled yet · Tap step 1 below"
        tvSetupStatus.setTextColor(if (isEnabled) Color.parseColor("#34C759") else appTheme.secondaryText)

        tvHeroThemeChip.text = FrostPrefs.getThemeDisplayLabel(this)
        tvHeroCornersChip.text = "App: ${FrostPrefs.getAppThemeDisplayLabel(this)}"
        buildTestFieldChips()
        renderMiniKeyboardPreview()
    }

    private fun rebuildHomeQuickPrefs() {
        cardHomeQuickPrefs.removeAllViews()
        addQuickSwitchRow(cardHomeQuickPrefs, "Key press popup bubbles", FrostPrefs.isPopupsEnabled(this)) {
            FrostPrefs.setPopupsEnabled(this, it)
        }
        addDivider(cardHomeQuickPrefs)
        addQuickSwitchRow(cardHomeQuickPrefs, "Haptic vibration feedback", FrostPrefs.isHapticsEnabled(this)) {
            FrostPrefs.setHapticsEnabled(this, it)
        }
        addDivider(cardHomeQuickPrefs)
        addQuickSwitchRow(cardHomeQuickPrefs, "Sound on keypress (${FrostPrefs.getSoundVolume(this)}%)", FrostPrefs.isSoundEnabled(this)) {
            FrostPrefs.setSoundEnabled(this, it)
        }
    }

    private fun rebuildStyleTab() {
        tabPageStyle.removeAllViews()
        addTabHeader(tabPageStyle, "Style & Blur", "Dark blur, themes, Theme Maker, corners & motion")

        addSectionLabel(tabPageStyle, "APP THEME")
        val appPillScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(14)
            }
        }
        val appPillRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val curAppId = FrostPrefs.getAppThemeId(this)
        val appChoices = FrostThemeCatalog.appThemes.map { it.id to it.name } + listOf("match_keyboard" to "Match Keyboard")
        appChoices.forEach { (id, label) ->
            val selected = id == curAppId
            val pill = TextView(this).apply {
                text = label
                textSize = 13f
                setTextColor(if (selected) Color.WHITE else appTheme.primaryText)
                setPadding(dp(14), dp(8), dp(14), dp(8))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(18).toFloat()
                    setColor(if (selected) appTheme.accentColor else appTheme.cardTop)
                    setStroke(dp(1), if (selected) appTheme.accentColor else appTheme.cardStroke)
                }
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    marginEnd = dp(8)
                }
                IosMotion.attachApplePress(this, pressScale = 0.94f)
                setOnClickListener {
                    FrostPrefs.setAppThemeId(this@MainActivity, id)
                    refreshAllUi()
                    IosMotion.popSpring(heroGlassCard, startScale = 0.97f, durationMs = 260L)
                }
            }
            appPillRow.addView(pill)
        }
        appPillScroll.addView(appPillRow)
        tabPageStyle.addView(appPillScroll)

        addSectionLabel(tabPageStyle, "CUSTOMIZATION STUDIOS")
        val studioCard = addCard(tabPageStyle)
        val customCount = FrostPrefs.getCustomThemes(this).size
        addNavRow(
            studioCard,
            R.drawable.ic_set_theme_maker, "#FF6E9A", "#A855F7",
            "Themes & Theme Maker",
            if (customCount > 0) "$customCount custom" else "${FrostThemeCatalog.presetThemes.size} presets",
            SettingsDetailActivity.PAGE_THEME_MAKER
        )
        addDivider(studioCard, insetStart = true)
        addNavRow(
            studioCard,
            R.drawable.ic_set_appearance, "#FF597A", "#E6234B",
            "Appearance, Blur & Wallpaper",
            FrostPrefs.getThemeDisplayLabel(this),
            SettingsDetailActivity.PAGE_APPEARANCE
        )
        addDivider(studioCard, insetStart = true)
        addNavRow(
            studioCard,
            R.drawable.ic_set_animations, "#45E3D6", "#1BB3A6",
            "Animations & Motion",
            FrostPrefs.getAnimationSummaryLabel(this),
            SettingsDetailActivity.PAGE_ANIMATIONS
        )

        addSectionLabel(tabPageStyle, "INSTANT STYLE TOGGLES")
        val quickCard = addCard(tabPageStyle, padded = true)
        addQuickSwitchRow(quickCard, "iOS 27 Universal Blur (All Phones)", FrostPrefs.getThemeMode(this) == "BlurGlass") { on ->
            FrostPrefs.setThemeMode(this, if (on) "BlurGlass" else "Solid")
            refreshAllUi()
        }
        addDivider(quickCard)
        addQuickSwitchRow(quickCard, "Always Blue / Accent Enter Button", FrostPrefs.isBlueEnterAlwaysEnabled(this)) {
            FrostPrefs.setBlueEnterAlwaysEnabled(this, it)
            renderMiniKeyboardPreview()
        }
        addDivider(quickCard)
        addQuickSwitchRow(quickCard, "Rounded Bottom Corners", FrostPrefs.isKbBottomRoundedEnabled(this)) {
            FrostPrefs.setKbBottomRoundedEnabled(this, it)
            renderMiniKeyboardPreview()
        }
        addDivider(quickCard)
        addQuickSwitchRow(quickCard, "Subtle Deck Edge Border", FrostPrefs.isIos27GlassSheenEnabled(this)) {
            FrostPrefs.setIos27GlassSheenEnabled(this, it)
        }
        addDivider(quickCard)
        addQuickSwitchRow(quickCard, "Bold Text (App & Keyboard)", FrostPrefs.isBoldTextEnabled(this)) {
            FrostPrefs.setBoldTextEnabled(this, it)
            refreshAllUi()
        }
    }

    private fun rebuildTypingTab() {
        tabPageTyping.removeAllViews()
        addTabHeader(tabPageTyping, "Typing & Layout", "Geometry, letter thickness, languages & haptics")

        addSectionLabel(tabPageTyping, "KEYBOARD CONFIGURATION")
        val cfgCard = addCard(tabPageTyping)
        addNavRow(
            cfgCard,
            R.drawable.ic_set_layout, "#7B79FF", "#5250D8",
            "Layout & Input",
            FrostPrefs.getLayoutDisplayLabel(this),
            SettingsDetailActivity.PAGE_LAYOUT_INPUT
        )
        addDivider(cfgCard, insetStart = true)
        addNavRow(
            cfgCard,
            R.drawable.ic_set_editor, "#48C4FF", "#1C96D6",
            "Keyboard Layout Editor",
            "${FrostPrefs.getKeyHeightDp(this)}dp · ${FrostFontHelper.weightLabel(FrostPrefs.getKeyFontWeight(this))}",
            SettingsDetailActivity.PAGE_LAYOUT_EDITOR
        )
        addDivider(cfgCard, insetStart = true)
        addNavRow(
            cfgCard,
            R.drawable.ic_set_typing, "#D279FF", "#A644DC",
            "Typing & Writing",
            if (FrostPrefs.isOtpEnabled(this)) "OTP On" else "Standard",
            SettingsDetailActivity.PAGE_TYPING
        )
        addDivider(cfgCard, insetStart = true)
        addNavRow(
            cfgCard,
            R.drawable.ic_set_globe, "#2CA4FF", "#0A74FF",
            "Languages",
            "${FrostPrefs.getActiveLanguages(this).size} active",
            SettingsDetailActivity.PAGE_LANGUAGES
        )
        addDivider(cfgCard, insetStart = true)
        addNavRow(
            cfgCard,
            R.drawable.ic_set_sound, "#FFB338", "#F08A00",
            "Sound & Haptics",
            if (FrostPrefs.isSoundEnabled(this)) "${FrostPrefs.getSoundVolume(this)}% Vol" else "Muted",
            SettingsDetailActivity.PAGE_SOUND
        )

        addSectionLabel(tabPageTyping, "INSTANT LAYOUT TOGGLES")
        val quickCard = addCard(tabPageTyping, padded = true)
        addQuickSwitchRow(quickCard, "Emoji Key Next to 123 (Globe Below)", FrostPrefs.isEmojiKeyOnRow4Enabled(this)) {
            FrostPrefs.setEmojiKeyOnRow4Enabled(this, it)
            renderMiniKeyboardPreview()
        }
        addDivider(quickCard)
        addQuickSwitchRow(quickCard, "Dedicated Number Row (1–0)", FrostPrefs.isShowNumberRow(this)) {
            FrostPrefs.setShowNumberRow(this, it)
        }
        addDivider(quickCard)
        addQuickSwitchRow(quickCard, "Long-Press Top Row for Numbers", FrostPrefs.isLongPressNumbersEnabled(this)) {
            FrostPrefs.setLongPressNumbersEnabled(this, it)
        }
        addDivider(quickCard)
        addQuickSwitchRow(quickCard, "Suggestion Bar", FrostPrefs.isSugBarVisibleEnabled(this)) {
            FrostPrefs.setSugBarVisibleEnabled(this, it)
        }
        addDivider(quickCard)
        addQuickSwitchRow(quickCard, "Auto-Capitalize Sentences", FrostPrefs.isAutoCapEnabled(this)) {
            FrostPrefs.setAutoCapEnabled(this, it)
        }
    }

    private fun rebuildToolsTab() {
        tabPageTools.removeAllViews()
        addTabHeader(tabPageTools, "Tools & Data", "Clipboard, snippets, voice, privacy & backup")

        addSectionLabel(tabPageTools, "PRODUCTIVITY & PRIVACY")
        val toolCard = addCard(tabPageTools)
        addNavRow(
            toolCard,
            R.drawable.ic_set_clipboard, "#38A8FF", "#0070EB",
            "Clipboard",
            if (FrostPrefs.isClipPillEnabled(this)) "Center On" else "Off",
            SettingsDetailActivity.PAGE_CLIPBOARD
        )
        addDivider(toolCard, insetStart = true)
        addNavRow(
            toolCard,
            R.drawable.ic_set_snippets, "#F7C948", "#D99B00",
            "Snippets",
            "${FrostPrefs.getSnippets(this).size} saved",
            SettingsDetailActivity.PAGE_SNIPPETS
        )
        addDivider(toolCard, insetStart = true)
        addNavRow(
            toolCard,
            R.drawable.ic_set_voice, "#FF645A", "#E03126",
            "Voice Input",
            if (FrostPrefs.isVoiceMicVisible(this)) "On" else "Hidden",
            SettingsDetailActivity.PAGE_VOICE
        )
        addDivider(toolCard, insetStart = true)
        addNavRow(
            toolCard,
            R.drawable.ic_set_privacy, "#4CE06F", "#24B347",
            "Dictionary & Privacy",
            "${FrostPrefs.getLearnedWords(this).size} words",
            SettingsDetailActivity.PAGE_PRIVACY
        )
        addDivider(toolCard, insetStart = true)
        addNavRow(
            toolCard,
            R.drawable.ic_set_backup, "#74DCFF", "#34A9DC",
            "Backup & Restore",
            "JSON",
            SettingsDetailActivity.PAGE_BACKUP
        )

        addSectionLabel(tabPageTools, "QUICK TOOL TOGGLES")
        val qCard = addCard(tabPageTools, padded = true)
        addQuickSwitchRow(qCard, "Inline Center Clipboard (No Pill)", FrostPrefs.isClipPillEnabled(this)) {
            FrostPrefs.setClipPillEnabled(this, it)
        }
        addDivider(qCard)
        addQuickSwitchRow(qCard, "OTP Auto-Detect Pill", FrostPrefs.isOtpEnabled(this)) {
            FrostPrefs.setOtpEnabled(this, it)
        }
        addDivider(qCard)
        addQuickSwitchRow(qCard, "Bottom Utility Bar (Emoji & Mic)", FrostPrefs.isBottomUtilityBarEnabled(this)) {
            FrostPrefs.setBottomUtilityBarEnabled(this, it)
        }
        addDivider(qCard)
        addQuickSwitchRow(qCard, "Show Voice Mic Button", FrostPrefs.isVoiceMicVisible(this)) {
            FrostPrefs.setVoiceMicVisible(this, it)
        }

        val otpBtn = TextView(this).apply {
            text = "Grant Notification Access (OTP Auto-Detect)"
            textSize = 14.5f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(FrostThemeCatalog.lighten(appTheme.accentColor, 0.14f), appTheme.accentColor)
            ).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(16).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).apply {
                topMargin = dp(10)
            }
            IosMotion.attachApplePress(this, pressScale = 0.965f)
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        }
        tabPageTools.addView(otpBtn)
    }

    private fun renderMiniKeyboardPreview() {
        val d = resources.displayMetrics.density
        val effTheme = FrostPrefs.resolveEffectiveTheme(this)
        val kbSpec = FrostThemeCatalog.resolveKeyboardThemeSpec(this, effTheme)
        val isLight = FrostPrefs.isLightTheme(this)
        val topR = (FrostPrefs.getEffectiveKbCornerRadiusDp(this) * 0.58f).coerceAtLeast(4f) * d
        val botR = (FrostPrefs.getEffectiveKbBottomCornerRadiusDp(this) * 0.58f).coerceAtLeast(0f) * d
        val keyR = (FrostPrefs.getKeyRadiusDp(this) * 0.62f).coerceIn(2f, 8f) * d

        val deckColor: Int
        val deckStroke: Int
        val keyColor: Int
        val modKeyColor: Int
        val accentColor: Int
        val keyFg: Int

        when {
            effTheme == "BlurGlassLight" -> {
                deckColor = Color.argb(175, 232, 239, 248)
                deckStroke = Color.argb(180, 255, 255, 255)
                keyColor = Color.argb(215, 255, 255, 255)
                modKeyColor = Color.argb(195, 235, 239, 246)
                accentColor = Color.parseColor("#0090FD")
                keyFg = Color.parseColor("#181A1F")
            }
            effTheme == "BlurGlass" -> {
                deckColor = Color.parseColor("#1F2022")
                deckStroke = Color.parseColor("#32343C")
                keyColor = Color.parseColor("#444548")
                modKeyColor = Color.parseColor("#424346")
                accentColor = Color.parseColor("#0090FD")
                keyFg = Color.WHITE
            }
            kbSpec != null -> {
                deckColor = kbSpec.deckTop
                deckStroke = kbSpec.deckRim
                keyColor = kbSpec.letterKey
                modKeyColor = kbSpec.modifierKey
                accentColor = kbSpec.accentKey
                keyFg = kbSpec.textColor
            }
            else -> {
                deckColor = Color.parseColor("#212123")
                deckStroke = Color.parseColor("#3C3C40")
                keyColor = Color.parseColor("#464648")
                modKeyColor = Color.parseColor("#454547")
                accentColor = Color.parseColor("#0090FD")
                keyFg = Color.WHITE
            }
        }

        miniKeyboardPreview.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(topR, topR, topR, topR, botR, botR, botR, botR)
            setColor(deckColor)
            setStroke((0.9f * d).toInt().coerceAtLeast(1), deckStroke)
        }

        fun fillMiniRow(container: LinearLayout, labels: List<Pair<String, Float>>) {
            container.removeAllViews()
            val m = (2f * d).toInt()
            val blueEnter = FrostPrefs.isBlueEnterAlwaysEnabled(this)
            labels.forEach { (txt, w) ->
                val isAccent = (txt == "↵" || txt == "✓") && blueEnter
                val isMod = txt == "123" || txt == "☺" || txt == "↵" || txt == "✓"
                val bgCol = when {
                    isAccent -> accentColor
                    isMod -> modKeyColor
                    else -> keyColor
                }
                val txtCol = if (isAccent) {
                    if (FrostThemeCatalog.isColorLight(accentColor)) Color.parseColor("#141518") else Color.WHITE
                } else keyFg

                val tv = TextView(this).apply {
                    text = txt
                    textSize = 9.5f
                    gravity = Gravity.CENTER
                    setTextColor(txtCol)
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = keyR
                        setColor(bgCol)
                    }
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, w).apply {
                        setMargins(m, 0, m, 0)
                    }
                    // Interactive Apple key squish right inside the Hero preview!
                    IosMotion.attachApplePress(this, pressScale = 0.86f, pressAlpha = 0.78f, haptic = true)
                    isClickable = true
                }
                container.addView(tv)
            }
        }

        val sugTint = kbSpec?.sugTextColor ?: if (isLight) Color.parseColor("#464A54") else Color.parseColor("#B4B4BC")
        findViewById<TextView>(R.id.previewSug1)?.setTextColor(sugTint)
        findViewById<TextView>(R.id.previewSug2)?.setTextColor(sugTint)
        findViewById<TextView>(R.id.previewSug3)?.setTextColor(sugTint)

        val enterSym = if (FrostPrefs.isBlueEnterAlwaysEnabled(this)) "✓" else "↵"
        fillMiniRow(previewRow1, listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").map { it to 1f })
        fillMiniRow(previewRow2, listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").map { it to 1f })
        fillMiniRow(
            previewRow3,
            if (FrostPrefs.isEmojiKeyOnRow4Enabled(this)) {
                listOf("123" to 1.18f, "☺" to 1.18f, "EN" to 5.14f, enterSym to 2.50f)
            } else {
                listOf("123" to 2.45f, "EN" to 4.95f, enterSym to 2.45f)
            }
        )
    }

    private fun buildTestFieldChips() {
        testFieldChips.removeAllViews()
        val d = resources.displayMetrics.density
        testModes.forEachIndexed { idx, (label, _, _) ->
            val selected = idx == selectedTestMode
            val chip = TextView(this).apply {
                text = label
                textSize = 12.5f
                setTextColor(if (selected) Color.WHITE else appTheme.secondaryText)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 14f * d
                    setColor(if (selected) appTheme.accentColor else appTheme.chipFill)
                }
                setPadding((11 * d).toInt(), (5 * d).toInt(), (11 * d).toInt(), (5 * d).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (6 * d).toInt()
                }
                IosMotion.attachApplePress(this, pressScale = 0.92f)
                setOnClickListener {
                    selectedTestMode = idx
                    buildTestFieldChips()
                    applyTestFieldMode(idx, showKeyboard = true)
                }
            }
            testFieldChips.addView(chip)
        }
    }

    private fun applyTestFieldMode(idx: Int, showKeyboard: Boolean) {
        val (label, inputType, imeAction) = testModes[idx]
        etLiveTest.setText("")
        etLiveTest.hint = "Testing $label field..."
        etLiveTest.inputType = inputType
        etLiveTest.imeOptions = imeAction
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        etLiveTest.requestFocus()
        imm.restartInput(etLiveTest)
        if (showKeyboard) {
            etLiveTest.postDelayed({
                imm.showSoftInput(etLiveTest, InputMethodManager.SHOW_IMPLICIT)
            }, 60L)
        }
    }

    private fun makeGlassCardDrawable(): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(appTheme.cardTop, appTheme.cardBottom)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(22).toFloat()
            setStroke(dp(1), appTheme.cardStroke)
        }
    }

    private fun addTabHeader(parent: LinearLayout, title: String, subtitle: String) {
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(6), dp(2), dp(6), dp(14))
            }
        }
        val t1 = TextView(this).apply {
            text = title
            textSize = 28f
            letterSpacing = -0.02f
            setTextColor(appTheme.primaryText)
        }
        val t2 = TextView(this).apply {
            text = subtitle
            textSize = 13.5f
            setTextColor(appTheme.secondaryText)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(2)
            }
        }
        wrap.addView(t1)
        wrap.addView(t2)
        parent.addView(wrap)
    }

    private fun addSectionLabel(parent: LinearLayout, text: String) {
        val tv = TextView(this).apply {
            this.text = text
            textSize = 11.5f
            letterSpacing = 0.09f
            setTextColor(appTheme.sectionLabelText)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(14), dp(4), dp(8), dp(8))
            }
        }
        parent.addView(tv)
    }

    private fun addCard(parent: LinearLayout, padded: Boolean = false): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = makeGlassCardDrawable()
            if (padded) setPadding(dp(16), dp(4), dp(16), dp(4))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(16)
            }
        }
        parent.addView(card)
        return card
    }

    private fun addDivider(parent: LinearLayout, insetStart: Boolean = false) {
        val v = View(this).apply {
            setBackgroundColor(appTheme.dividerColor)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply {
                if (insetStart) marginStart = dp(66)
            }
        }
        parent.addView(v)
    }

    private fun addNavRow(
        parent: LinearLayout,
        iconRes: Int,
        topHex: String,
        botHex: String,
        title: String,
        value: String,
        pageKey: String
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(60)
            setPadding(dp(16), 0, dp(14), 0)
            setBackgroundResource(R.drawable.bg_ios_row_selector)
            isClickable = true
            isFocusable = true
            IosMotion.attachApplePress(this, pressScale = 0.985f, pressAlpha = 0.90f, haptic = true)
            setOnClickListener {
                val intent = Intent(this@MainActivity, SettingsDetailActivity::class.java)
                intent.putExtra(SettingsDetailActivity.EXTRA_PAGE, pageKey)
                startActivity(intent)
                IosMotion.applyPushTransition(this@MainActivity)
            }
        }
        val badge = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor(topHex), Color.parseColor(botHex))
            ).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), Color.argb(65, 255, 255, 255))
            }
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)).apply { marginEnd = dp(14) }
        }
        val iv = ImageView(this).apply {
            setImageResource(iconRes)
            layoutParams = FrameLayout.LayoutParams(dp(19), dp(19), Gravity.CENTER)
        }
        badge.addView(iv)

        val tvTitle = TextView(this).apply {
            text = title
            textSize = 15.5f
            setTextColor(appTheme.primaryText)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val tvVal = TextView(this).apply {
            text = value
            textSize = 13.5f
            setTextColor(appTheme.secondaryText)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(6)
            }
        }
        val chev = ImageView(this).apply {
            setImageResource(R.drawable.ic_chevron_right)
            layoutParams = LinearLayout.LayoutParams(dp(16), dp(16))
        }
        row.addView(badge)
        row.addView(tvTitle)
        row.addView(tvVal)
        row.addView(chev)
        parent.addView(row)
    }

    private fun addQuickSwitchRow(parent: LinearLayout, label: String, initial: Boolean, onChange: (Boolean) -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(52)
            setPadding(0, dp(4), 0, dp(4))
        }
        val tv = TextView(this).apply {
            text = label
            textSize = 15f
            setTextColor(appTheme.primaryText)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(12)
            }
        }
        val sw = Switch(this).apply {
            isChecked = initial
            text = ""
            showText = false
            setTrackResource(R.drawable.ios_switch_track)
            setThumbResource(R.drawable.ios_switch_thumb)
            setOnCheckedChangeListener { v, checked ->
                IosMotion.bounceSwitch(v)
                onChange(checked)
            }
        }
        row.setOnClickListener { sw.toggle() }
        row.addView(tv)
        row.addView(sw)
        parent.addView(row)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
