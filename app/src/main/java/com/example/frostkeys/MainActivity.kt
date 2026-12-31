package com.example.frostkeys

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvSetupStatus: TextView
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

        tvSetupStatus = findViewById(R.id.tvSetupStatus)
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

        findViewById<View>(R.id.btnQuickSetup).setOnClickListener { showSetupDialog() }
        buildTestFieldChips()
        applyTintedGlassBadges()

        findViewById<View>(R.id.fabTestKeyboard).setOnClickListener {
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
        bindRow(R.id.tileQuickTheme, SettingsDetailActivity.PAGE_APPEARANCE)
        bindRow(R.id.tileQuickAnim, SettingsDetailActivity.PAGE_ANIMATIONS)
        bindRow(R.id.tileQuickResize, SettingsDetailActivity.PAGE_LAYOUT_EDITOR)

        // All Settings Rows
        bindRow(R.id.rowLanguages, SettingsDetailActivity.PAGE_LANGUAGES)
        bindRow(R.id.rowLayoutInput, SettingsDetailActivity.PAGE_LAYOUT_INPUT)
        bindRow(R.id.rowLayoutEditor, SettingsDetailActivity.PAGE_LAYOUT_EDITOR)
        bindRow(R.id.rowTypingWriting, SettingsDetailActivity.PAGE_TYPING)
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
        refreshDashboardValues()
        renderMiniKeyboardPreview()
        FrostFontHelper.applyToHierarchy(window.decorView, this)
    }

    private fun applyTintedGlassBadges() {
        val d = resources.displayMetrics.density
        // Authentic Apple iOS Settings vibrant gradient squircle icon tiles!
        val specs = listOf(
            Triple(R.id.badgeLanguages, "#2CA4FF", "#0A74FF"),
            Triple(R.id.badgeLayoutInput, "#7B79FF", "#5250D8"),
            Triple(R.id.badgeLayoutEditor, "#48C4FF", "#1C96D6"),
            Triple(R.id.badgeTypingWriting, "#D279FF", "#A644DC"),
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
        val isLight = FrostPrefs.isLightTheme(this)
        val topR = (FrostPrefs.getEffectiveKbCornerRadiusDp(this) * 0.58f).coerceAtLeast(4f) * d
        val botR = (FrostPrefs.getEffectiveKbBottomCornerRadiusDp(this) * 0.58f).coerceAtLeast(4f) * d
        val keyR = (FrostPrefs.getKeyRadiusDp(this) * 0.62f).coerceIn(2f, 8f) * d

        val (deckColor, deckStroke, keyColor, keyFg) = when (effTheme) {
            "Light" -> listOf(Color.parseColor("#DCE0E8"), Color.WHITE, Color.WHITE, Color.parseColor("#181A1F"))
            "BlurGlassLight" -> listOf(Color.argb(170, 232, 239, 248), Color.argb(180, 255, 255, 255), Color.argb(210, 255, 255, 255), Color.parseColor("#181A1F"))
            "BlurGlass" -> listOf(Color.argb(120, 20, 34, 54), Color.argb(90, 180, 224, 255), Color.argb(95, 165, 185, 210), Color.WHITE)
            "Oled" -> listOf(Color.BLACK, Color.parseColor("#2A2C34"), Color.parseColor("#202126"), Color.WHITE)
            "Frost" -> listOf(Color.parseColor("#142336"), Color.parseColor("#4778AA"), Color.parseColor("#243E5C"), Color.WHITE)
            else -> listOf(Color.parseColor("#212123"), Color.parseColor("#48484E"), Color.parseColor("#444446"), Color.WHITE)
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
            labels.forEach { (txt, w) ->
                val isAccent = txt == "↵"
                val tv = TextView(this).apply {
                    text = txt
                    textSize = 9.5f
                    gravity = Gravity.CENTER
                    setTextColor(if (isAccent) Color.WHITE else keyFg)
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = keyR
                        setColor(if (isAccent) Color.parseColor("#0A84FF") else keyColor)
                    }
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, w).apply {
                        setMargins(m, 0, m, 0)
                    }
                }
                container.addView(tv)
            }
        }

        val sugTint = if (isLight) Color.parseColor("#464A54") else Color.parseColor("#B0B4BE")
        findViewById<TextView>(R.id.previewSug1)?.setTextColor(sugTint)
        findViewById<TextView>(R.id.previewSug2)?.setTextColor(sugTint)
        findViewById<TextView>(R.id.previewSug3)?.setTextColor(sugTint)
        fillMiniRow(previewRow1, listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").map { it to 1f })
        fillMiniRow(previewRow2, listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").map { it to 1f })
        fillMiniRow(
            previewRow3,
            if (FrostPrefs.isEmojiKeyOnRow4Enabled(this)) {
                listOf("123" to 1.3f, "☺" to 1.15f, "Frost Keys" to 4.9f, "↵" to 2.15f)
            } else {
                listOf("123" to 2.2f, "Frost Keys" to 5.2f, "↵" to 2.2f)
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
                setTextColor(if (selected) Color.WHITE else Color.parseColor("#9FB0C4"))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 14f * d
                    setColor(if (selected) Color.parseColor("#0A84FF") else Color.parseColor("#1D2636"))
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
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        val isEnabled = imm.enabledInputMethodList.any { it.packageName == packageName }
        tvSetupStatus.text = if (isEnabled) "Active & Ready · Tap Test Keys below" else "Not enabled yet · Tap Setup"
        tvSetupStatus.setTextColor(if (isEnabled) Color.parseColor("#6EE7B7") else Color.parseColor("#90A4BC"))

        val topR = FrostPrefs.getEffectiveKbCornerRadiusDp(this)
        val botR = FrostPrefs.getEffectiveKbBottomCornerRadiusDp(this)
        tvHeroThemeChip.text = FrostPrefs.getThemeDisplayLabel(this)
        tvHeroCornersChip.text = "Top ${topR}dp · Bottom ${botR}dp"

        val activeLangCount = FrostPrefs.getActiveLanguages(this).size
        valLanguages.text = "$activeLangCount active"

        valLayoutInput.text = FrostPrefs.getLayoutDisplayLabel(this)
        valLayoutEditor.text = "${FrostPrefs.getKeyHeightDp(this)}dp"
        valTypingWriting.text = if (FrostPrefs.isOtpEnabled(this)) "OTP On" else "Standard"
        valAppearance.text = FrostPrefs.getThemeDisplayLabel(this)
        valAnimations.text = FrostPrefs.getAnimationSummaryLabel(this)
        valSoundVibration.text = if (FrostPrefs.isSoundEnabled(this)) FrostPrefs.getSoundPackLabel(this) else "Muted"
        valVoiceInput.text = if (FrostPrefs.isVoiceMicVisible(this)) "On" else "Hidden"
        valClipboard.text = if (FrostPrefs.isClipPillEnabled(this)) "Pill On" else "Off"
        valSnippets.text = "${FrostPrefs.getSnippets(this).size} saved"
        valDictionaryPrivacy.text = "${FrostPrefs.getLearnedWords(this).size} words"
    }
}
