package com.example.frostkeys

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvSetupStatus: TextView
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
    private lateinit var etLiveTest: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvSetupStatus = findViewById(R.id.tvSetupStatus)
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
        etLiveTest = findViewById(R.id.etLiveTest)

        findViewById<View>(R.id.btnQuickSetup).setOnClickListener { showSetupDialog() }

        findViewById<ImageButton>(R.id.fabTestKeyboard).setOnClickListener {
            if (testBoxCard.visibility == View.VISIBLE) {
                testBoxCard.visibility = View.GONE
                val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                imm.hideSoftInputFromWindow(etLiveTest.windowToken, 0)
            } else {
                testBoxCard.visibility = View.VISIBLE
                etLiveTest.requestFocus()
                etLiveTest.postDelayed({
                    val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                    imm.showSoftInput(etLiveTest, InputMethodManager.SHOW_IMPLICIT)
                }, 80L)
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
        refreshDashboardValues()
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
