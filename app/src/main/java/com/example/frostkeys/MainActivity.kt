package com.example.frostkeys

import android.content.Intent
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat

class MainActivity : AppCompatActivity() {

    private lateinit var mainAppRoot: FrameLayout
    private lateinit var heroGlassCard: LinearLayout
    private lateinit var tvSetupStatus: TextView
    private lateinit var btnQuickSetup: TextView
    private lateinit var tvHeroThemeChip: TextView
    private lateinit var tvHeroCornersChip: TextView
    private lateinit var miniKeyboardPreview: LinearLayout
    private lateinit var previewRow1: LinearLayout
    private lateinit var previewRow2: LinearLayout
    private lateinit var previewRow3: LinearLayout

    private lateinit var valLanguages: TextView
    private lateinit var valLayoutInput: TextView
    private lateinit var valLayoutEditor: TextView
    private lateinit var valTypingWriting: TextView
    private lateinit var valThemeMaker: TextView
    private lateinit var valAppearance: TextView
    private lateinit var valAnimations: TextView
    private lateinit var valSoundVibration: TextView
    private lateinit var valVoiceInput: TextView
    private lateinit var valClipboard: TextView
    private lateinit var valSnippets: TextView
    private lateinit var valDictionaryPrivacy: TextView
    private lateinit var testBoxCard: View
    private lateinit var testFieldChips: LinearLayout
    private lateinit var etLiveTest: EditText
    private lateinit var fabTestKeyboard: View
    private var selectedTestMode = 0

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
        heroGlassCard = findViewById(R.id.heroGlassCard)
        tvSetupStatus = findViewById(R.id.tvSetupStatus)
        btnQuickSetup = findViewById(R.id.btnQuickSetup)
        tvHeroThemeChip = findViewById(R.id.tvHeroThemeChip)
        tvHeroCornersChip = findViewById(R.id.tvHeroCornersChip)
        miniKeyboardPreview = findViewById(R.id.miniKeyboardPreview)
        previewRow1 = findViewById(R.id.previewRow1)
        previewRow2 = findViewById(R.id.previewRow2)
        previewRow3 = findViewById(R.id.previewRow3)

        valLanguages = findViewById(R.id.valLanguages)
        valLayoutInput = findViewById(R.id.valLayoutInput)
        valLayoutEditor = findViewById(R.id.valLayoutEditor)
        valTypingWriting = findViewById(R.id.valTypingWriting)
        valThemeMaker = findViewById(R.id.valThemeMaker)
        valAppearance = findViewById(R.id.valAppearance)
        valAnimations = findViewById(R.id.valAnimations)
        valSoundVibration = findViewById(R.id.valSoundVibration)
        valVoiceInput = findViewById(R.id.valVoiceInput)
        valClipboard = findViewById(R.id.valClipboard)
        valSnippets = findViewById(R.id.valSnippets)
        valDictionaryPrivacy = findViewById(R.id.valDictionaryPrivacy)
        testBoxCard = findViewById(R.id.testBoxCard)
        testFieldChips = findViewById(R.id.testFieldChips)
        etLiveTest = findViewById(R.id.etLiveTest)
        fabTestKeyboard = findViewById(R.id.fabTestKeyboard)

        btnQuickSetup.setOnClickListener { showSetupDialog() }
        buildTestFieldChips()
        applyTintedGlassBadges()

        fabTestKeyboard.setOnClickListener {
            if (testBoxCard.visibility == View.VISIBLE) {
                testBoxCard.visibility = View.GONE
                val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                imm.hideSoftInputFromWindow(etLiveTest.windowToken, 0)
            } else {
                testBoxCard.visibility = View.VISIBLE
                applyTestFieldMode(selectedTestMode, showKeyboard = true)
            }
        }

        // Quick Action Bento Tiles
        bindRow(R.id.tileQuickTheme, SettingsDetailActivity.PAGE_THEME_MAKER)
        bindRow(R.id.tileQuickAnim, SettingsDetailActivity.PAGE_ANIMATIONS)
        bindRow(R.id.tileQuickResize, SettingsDetailActivity.PAGE_LAYOUT_EDITOR)

        // All Settings Rows
        bindRow(R.id.rowLanguages, SettingsDetailActivity.PAGE_LANGUAGES)
        bindRow(R.id.rowLayoutInput, SettingsDetailActivity.PAGE_LAYOUT_INPUT)
        bindRow(R.id.rowLayoutEditor, SettingsDetailActivity.PAGE_LAYOUT_EDITOR)
        bindRow(R.id.rowTypingWriting, SettingsDetailActivity.PAGE_TYPING)
        bindRow(R.id.rowThemeMaker, SettingsDetailActivity.PAGE_THEME_MAKER)
        bindRow(R.id.rowAppearance, SettingsDetailActivity.PAGE_APPEARANCE)
        bindRow(R.id.rowAnimations, SettingsDetailActivity.PAGE_ANIMATIONS)
        bindRow(R.id.rowSoundVibration, SettingsDetailActivity.PAGE_SOUND)
        bindRow(R.id.rowVoiceInput, SettingsDetailActivity.PAGE_VOICE)
        bindRow(R.id.rowClipboard, SettingsDetailActivity.PAGE_CLIPBOARD)
        bindRow(R.id.rowSnippets, SettingsDetailActivity.PAGE_SNIPPETS)
        bindRow(R.id.rowDictionaryPrivacy, SettingsDetailActivity.PAGE_PRIVACY)
        bindRow(R.id.rowBackupRestore, SettingsDetailActivity.PAGE_BACKUP)
    }

    override fun onResume() {
        super.onResume()
        applyCompanionAppTheme()
        refreshDashboardValues()
        renderMiniKeyboardPreview()
        FrostFontHelper.applyToHierarchy(window.decorView, this)
    }

    private fun applyCompanionAppTheme() {
        val appTheme = FrostThemeCatalog.resolveAppTheme(this)
        val d = resources.displayMetrics.density

        @Suppress("DEPRECATION")
        window.statusBarColor = appTheme.bgTop
        @Suppress("DEPRECATION")
        window.navigationBarColor = appTheme.bgBottom
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = appTheme.isLight
        controller.isAppearanceLightNavigationBars = appTheme.isLight

        mainAppRoot.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(appTheme.bgTop, appTheme.bgMid, appTheme.bgBottom)
        )

        heroGlassCard.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(appTheme.heroTop, appTheme.heroBottom)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 26f * d
            setStroke((1f * d).toInt().coerceAtLeast(1), appTheme.heroStroke)
        }

        listOf(R.id.tileQuickTheme, R.id.tileQuickAnim, R.id.tileQuickResize).forEach { id ->
            val tile = findViewById<LinearLayout>(id) ?: return@forEach
            tile.background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(appTheme.cardTop, appTheme.cardBottom)
            ).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 18f * d
                setStroke((0.85f * d).toInt().coerceAtLeast(1), appTheme.cardStroke)
            }
            for (i in 0 until tile.childCount) {
                when (val ch = tile.getChildAt(i)) {
                    is ImageView -> ch.setColorFilter(appTheme.accentColor, PorterDuff.Mode.SRC_IN)
                    is TextView -> ch.setTextColor(appTheme.primaryText)
                }
            }
        }

        listOf(R.id.groupCard1, R.id.groupCard2, R.id.groupCard3, R.id.groupCard4, R.id.testBoxCard).forEach { id ->
            val card = findViewById<ViewGroup>(id) ?: return@forEach
            card.background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(appTheme.cardTop, appTheme.cardBottom)
            ).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 20f * d
                setStroke((0.85f * d).toInt().coerceAtLeast(1), appTheme.cardStroke)
            }
            if (id != R.id.testBoxCard) {
                recolorSettingsCardTexts(card, appTheme)
            }
        }

        recolorHeroHeader(heroGlassCard, appTheme)
        tvHeroThemeChip.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 14f * d
            setColor(appTheme.chipFill)
        }
        tvHeroThemeChip.setTextColor(appTheme.primaryText)
        tvHeroCornersChip.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 14f * d
            setColor(appTheme.chipFill)
        }
        tvHeroCornersChip.setTextColor(appTheme.secondaryText)

        btnQuickSetup.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(FrostThemeCatalog.lighten(appTheme.accentColor, 0.14f), appTheme.accentColor)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 18f * d
            setStroke((0.8f * d).toInt().coerceAtLeast(1), Color.argb(90, 255, 255, 255))
        }
        btnQuickSetup.setTextColor(Color.WHITE)

        fabTestKeyboard.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(FrostThemeCatalog.lighten(appTheme.accentColor, 0.14f), appTheme.accentColor)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 26f * d
            setStroke((1f * d).toInt().coerceAtLeast(1), Color.argb(110, 255, 255, 255))
        }

        etLiveTest.setTextColor(appTheme.primaryText)
        etLiveTest.setHintTextColor(appTheme.secondaryText)
        etLiveTest.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 14f * d
            setColor(if (appTheme.isLight) Color.parseColor("#EEF1F6") else Color.parseColor("#1D2534"))
            setStroke((0.8f * d).toInt().coerceAtLeast(1), appTheme.cardStroke)
        }
        buildTestFieldChips()
    }

    private fun recolorHeroHeader(group: ViewGroup, appTheme: AppThemeSpec) {
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            if (child.id == R.id.miniKeyboardPreview || child.id == R.id.btnQuickSetup) continue
            if (child is TextView) {
                when (child.id) {
                    R.id.tvSetupStatus, R.id.tvHeroThemeChip, R.id.tvHeroCornersChip -> {}
                    else -> {
                        if (child.text.toString() == "iOS 27") {
                            child.setTextColor(appTheme.accentSoftText)
                        } else {
                            child.setTextColor(appTheme.primaryText)
                        }
                    }
                }
            } else if (child is ViewGroup) {
                recolorHeroHeader(child, appTheme)
            }
        }
    }

    private fun recolorSettingsCardTexts(card: ViewGroup, appTheme: AppThemeSpec) {
        for (i in 0 until card.childCount) {
            val child = card.getChildAt(i)
            if (child is ViewGroup) {
                for (j in 0 until child.childCount) {
                    val item = child.getChildAt(j)
                    if (item is TextView) {
                        val isValueLabel = item.id != View.NO_ID
                        if (item.id == R.id.valTypingWriting) {
                            item.setTextColor(Color.parseColor("#34C759"))
                        } else if (item.id == R.id.valAnimations) {
                            item.setTextColor(appTheme.accentColor)
                        } else if (isValueLabel) {
                            item.setTextColor(appTheme.secondaryText)
                        } else {
                            item.setTextColor(appTheme.primaryText)
                        }
                    }
                }
            } else {
                child.setBackgroundColor(appTheme.dividerColor)
            }
        }
    }

    private fun applyTintedGlassBadges() {
        val d = resources.displayMetrics.density
        val specs = listOf(
            Triple(R.id.badgeLanguages, "#2CA4FF", "#0A74FF"),
            Triple(R.id.badgeLayoutInput, "#7B79FF", "#5250D8"),
            Triple(R.id.badgeLayoutEditor, "#48C4FF", "#1C96D6"),
            Triple(R.id.badgeTypingWriting, "#D279FF", "#A644DC"),
            Triple(R.id.badgeThemeMaker, "#FF6E9A", "#A855F7"),
            Triple(R.id.badgeAppearance, "#FF597A", "#E6234B"),
            Triple(R.id.badgeAnimations, "#45E3D6", "#1BB3A6"),
            Triple(R.id.badgeSoundVibration, "#FFB338", "#F08A00"),
            Triple(R.id.badgeVoiceInput, "#FF645A", "#E03126"),
            Triple(R.id.badgeClipboard, "#38A8FF", "#0070EB"),
            Triple(R.id.badgeSnippets, "#F7C948", "#D99B00"),
            Triple(R.id.badgePrivacy, "#4CE06F", "#24B347"),
            Triple(R.id.badgeBackup, "#74DCFF", "#34A9DC")
        )
        specs.forEach { (id, topHex, botHex) ->
            val v = findViewById<FrameLayout>(id) ?: return@forEach
            v.background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor(topHex), Color.parseColor(botHex))
            ).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 10.5f * d
                setStroke((0.65f * d).toInt().coerceAtLeast(1), Color.argb(68, 255, 255, 255))
            }
        }
    }

    private fun renderMiniKeyboardPreview() {
        val d = resources.displayMetrics.density
        val effTheme = FrostPrefs.resolveEffectiveTheme(this)
        val kbSpec = FrostThemeCatalog.resolveKeyboardThemeSpec(this, effTheme)
        val isLight = FrostPrefs.isLightTheme(this)
        val topR = (FrostPrefs.getEffectiveKbCornerRadiusDp(this) * 0.58f).coerceAtLeast(4f) * d
        val botR = (FrostPrefs.getEffectiveKbBottomCornerRadiusDp(this) * 0.58f).coerceAtLeast(4f) * d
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
                deckColor = Color.argb(135, 20, 34, 54)
                deckStroke = Color.argb(90, 180, 224, 255)
                keyColor = Color.argb(95, 165, 185, 210)
                modKeyColor = Color.argb(80, 145, 165, 190)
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
                deckColor = Color.parseColor("#202020")
                deckStroke = Color.parseColor("#3D3D42")
                keyColor = Color.parseColor("#444444")
                modKeyColor = Color.parseColor("#444444")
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
                val isAccent = txt == "✓" && blueEnter
                val isMod = txt == "123" || txt == "☺" || txt == "✓"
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
                }
                container.addView(tv)
            }
        }

        val sugTint = kbSpec?.sugTextColor ?: if (isLight) Color.parseColor("#464A54") else Color.parseColor("#B0B4BE")
        findViewById<TextView>(R.id.previewSug1)?.setTextColor(sugTint)
        findViewById<TextView>(R.id.previewSug2)?.setTextColor(sugTint)
        findViewById<TextView>(R.id.previewSug3)?.setTextColor(sugTint)

        fillMiniRow(previewRow1, listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").map { it to 1f })
        fillMiniRow(previewRow2, listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").map { it to 1f })
        fillMiniRow(
            previewRow3,
            if (FrostPrefs.isEmojiKeyOnRow4Enabled(this)) {
                listOf("123" to 1.18f, "☺" to 1.18f, "" to 5.14f, "✓" to 2.50f)
            } else {
                listOf("123" to 2.2f, "" to 5.2f, "✓" to 2.2f)
            }
        )
    }

    private fun buildTestFieldChips() {
        testFieldChips.removeAllViews()
        val appTheme = FrostThemeCatalog.resolveAppTheme(this)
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

    private fun bindRow(viewId: Int, pageKey: String) {
        findViewById<View>(viewId).setOnClickListener {
            val intent = Intent(this, SettingsDetailActivity::class.java)
            intent.putExtra(SettingsDetailActivity.EXTRA_PAGE, pageKey)
            startActivity(intent)
        }
    }

    private fun showSetupDialog() {
        val options = arrayOf(
            "1. Enable Frost Keys in System Settings",
            "2. Switch Active Keyboard to Frost Keys",
            "3. Enable Notification Access (for OTP Pill)"
        )
        AlertDialog.Builder(this)
            .setTitle("Frost Keys Setup")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                    1 -> {
                        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                        imm.showInputMethodPicker()
                    }
                    2 -> startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun refreshDashboardValues() {
        val appTheme = FrostThemeCatalog.resolveAppTheme(this)
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        val isEnabled = imm.enabledInputMethodList.any { it.packageName == packageName }
        tvSetupStatus.text = if (isEnabled) "Active & Ready · Tap Test Keys below" else "Not enabled yet · Tap Setup"
        tvSetupStatus.setTextColor(if (isEnabled) Color.parseColor("#34C759") else appTheme.secondaryText)

        val topR = FrostPrefs.getEffectiveKbCornerRadiusDp(this)
        tvHeroThemeChip.text = FrostPrefs.getThemeDisplayLabel(this)
        tvHeroCornersChip.text = "App: ${FrostPrefs.getAppThemeDisplayLabel(this)} · ${topR}dp"

        val activeLangCount = FrostPrefs.getActiveLanguages(this).size
        valLanguages.text = "$activeLangCount active"

        valLayoutInput.text = FrostPrefs.getLayoutDisplayLabel(this)
        valLayoutEditor.text = "${FrostPrefs.getKeyHeightDp(this)}dp"
        valTypingWriting.text = if (FrostPrefs.isOtpEnabled(this)) "OTP On" else "Standard"
        val customCount = FrostPrefs.getCustomThemes(this).size
        valThemeMaker.text = if (customCount > 0) "$customCount custom" else "${FrostThemeCatalog.presetThemes.size} presets"
        valAppearance.text = FrostPrefs.getThemeDisplayLabel(this)
        valAnimations.text = FrostPrefs.getAnimationSummaryLabel(this)
        valSoundVibration.text = if (FrostPrefs.isSoundEnabled(this)) "${FrostPrefs.getSoundVolume(this)}% Vol" else "Muted"
        valVoiceInput.text = if (FrostPrefs.isVoiceMicVisible(this)) "On" else "Hidden"
        valClipboard.text = if (FrostPrefs.isClipPillEnabled(this)) "Pill On" else "Off"
        valSnippets.text = "${FrostPrefs.getSnippets(this).size} saved"
        valDictionaryPrivacy.text = "${FrostPrefs.getLearnedWords(this).size} words"
    }
}
