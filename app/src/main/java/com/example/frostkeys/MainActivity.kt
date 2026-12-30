package com.example.frostkeys

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvSetupStatus: TextView
    private lateinit var btnQuickSetup: TextView
    private lateinit var fabTestKeyboard: ImageButton
    private lateinit var valLanguages: TextView
    private lateinit var valLayoutInput: TextView
    private lateinit var valLayoutEditor: TextView
    private lateinit var valTypingWriting: TextView
    private lateinit var valAppearance: TextView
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
        btnQuickSetup = findViewById(R.id.btnQuickSetup)
        fabTestKeyboard = findViewById(R.id.fabTestKeyboard)
        valLanguages = findViewById(R.id.valLanguages)
        valLayoutInput = findViewById(R.id.valLayoutInput)
        valLayoutEditor = findViewById(R.id.valLayoutEditor)
        valTypingWriting = findViewById(R.id.valTypingWriting)
        valAppearance = findViewById(R.id.valAppearance)
        valSoundVibration = findViewById(R.id.valSoundVibration)
        valVoiceInput = findViewById(R.id.valVoiceInput)
        valClipboard = findViewById(R.id.valClipboard)
        valSnippets = findViewById(R.id.valSnippets)
        valDictionaryPrivacy = findViewById(R.id.valDictionaryPrivacy)
        testBoxCard = findViewById(R.id.testBoxCard)
        testFieldChips = findViewById(R.id.testFieldChips)
        etLiveTest = findViewById(R.id.etLiveTest)

        btnQuickSetup.setOnClickListener { showSetupDialog() }
        buildTestFieldChips()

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

        bindRow(R.id.rowLanguages, SettingsDetailActivity.PAGE_LANGUAGES)
        bindRow(R.id.rowLayoutInput, SettingsDetailActivity.PAGE_LAYOUT_INPUT)
        bindRow(R.id.rowLayoutEditor, SettingsDetailActivity.PAGE_LAYOUT_EDITOR)
        bindRow(R.id.rowTypingWriting, SettingsDetailActivity.PAGE_TYPING)
        bindRow(R.id.rowAppearance, SettingsDetailActivity.PAGE_APPEARANCE)
        bindRow(R.id.rowSoundVibration, SettingsDetailActivity.PAGE_SOUND)
        bindRow(R.id.rowVoiceInput, SettingsDetailActivity.PAGE_VOICE)
        bindRow(R.id.rowClipboard, SettingsDetailActivity.PAGE_CLIPBOARD)
        bindRow(R.id.rowSnippets, SettingsDetailActivity.PAGE_SNIPPETS)
        bindRow(R.id.rowDictionaryPrivacy, SettingsDetailActivity.PAGE_PRIVACY)
        bindRow(R.id.rowBackupRestore, SettingsDetailActivity.PAGE_BACKUP)
    }

    override fun onResume() {
        super.onResume()
        applyExpressiveAppStyle()
        refreshDashboardValues()
        FrostFontHelper.applyToHierarchy(window.decorView, this)
    }

    private fun applyExpressiveAppStyle() {
        val d = resources.displayMetrics.density
        val m3On = FrostPrefs.isM3ExpressiveEnabled(this) && FrostPrefs.isDynamicColorAppEnabled(this)
        if (m3On) {
            val accentContainer = MaterialExpressiveHelper.getAccentContainerDark(this)
            val accentSoft = MaterialExpressiveHelper.getAccentSoftTint(this)

            btnQuickSetup.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 17f * d
                setColor(accentContainer)
                setStroke((1f * d).toInt().coerceAtLeast(1), accentSoft)
            }
            btnQuickSetup.setTextColor(accentSoft)

            fabTestKeyboard.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(accentContainer)
                setStroke((1.2f * d).toInt().coerceAtLeast(1), accentSoft)
            }
        } else {
            btnQuickSetup.setBackgroundResource(R.drawable.bg_btn_frost)
            btnQuickSetup.setTextColor(Color.parseColor("#D4EEFF"))
            fabTestKeyboard.setBackgroundResource(R.drawable.bg_fab_keyboard)
        }
        buildTestFieldChips()
    }

    private fun buildTestFieldChips() {
        testFieldChips.removeAllViews()
        val d = resources.displayMetrics.density
        val accent = MaterialExpressiveHelper.getAccentColor(this)
        val tf = FrostFontHelper.getMedium(this)
        testModes.forEachIndexed { idx, (label, _, _) ->
            val selected = idx == selectedTestMode
            val chip = TextView(this).apply {
                text = label
                textSize = 12.5f
                typeface = tf
                setTextColor(if (selected) Color.WHITE else Color.parseColor("#A4A6B2"))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 16f * d
                    setColor(if (selected) accent else Color.parseColor("#23242A"))
                }
                setPadding((12 * d).toInt(), (5 * d).toInt(), (12 * d).toInt(), (5 * d).toInt())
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
        tvSetupStatus.text = if (isEnabled) "Frost Keys enabled · Tap icon below to test" else "Not enabled yet · Tap Setup"

        val activeLangCount = FrostPrefs.getActiveLanguages(this).size
        valLanguages.text = "$activeLangCount active"

        valLayoutInput.text = FrostPrefs.getLayoutDisplayLabel(this)
        valLayoutEditor.text = "${FrostPrefs.getKeyHeightDp(this)}dp"
        valTypingWriting.text = if (FrostPrefs.isOtpEnabled(this)) "OTP On" else "Standard"
        valAppearance.text = FrostPrefs.getThemeDisplayLabel(this)
        valSoundVibration.text = if (FrostPrefs.isSoundEnabled(this)) FrostPrefs.getSoundPackLabel(this) else "Muted"
        valVoiceInput.text = if (FrostPrefs.isVoiceMicVisible(this)) "On" else "Hidden"
        valClipboard.text = if (FrostPrefs.isClipPillEnabled(this)) "Pill On" else "Off"
        valSnippets.text = "${FrostPrefs.getSnippets(this).size} saved"
        valDictionaryPrivacy.text = "${FrostPrefs.getLearnedWords(this).size} words"
    }
}
