package com.example.glasskeyboard

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvBlurStatus: TextView
    private lateinit var tvKeyHeight: TextView
    private lateinit var seekKeyHeight: SeekBar
    private lateinit var tvKeyRadius: TextView
    private lateinit var seekKeyRadius: SeekBar
    private lateinit var tvKeyGapH: TextView
    private lateinit var seekKeyGapH: SeekBar
    private lateinit var tvRowGapV: TextView
    private lateinit var seekRowGapV: SeekBar
    private lateinit var tvKeyFontSize: TextView
    private lateinit var seekKeyFontSize: SeekBar
    private lateinit var tvSugHeight: TextView
    private lateinit var seekSugHeight: SeekBar
    private lateinit var tvBottomHeight: TextView
    private lateinit var seekBottomHeight: SeekBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.btnEnableKeyboard).setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        findViewById<Button>(R.id.btnSelectKeyboard).setOnClickListener {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        setupTransparencyControls()
        setupResizeControls()
        setupAudioAndTypingControls()
    }

    override fun onResume() {
        super.onResume()
        if (::tvBlurStatus.isInitialized) {
            tvBlurStatus.text = KeyboardPrefs.getLastBlurStatus(this)
        }
    }

    private fun setupTransparencyControls() {
        val swTransparency = findViewById<Switch>(R.id.swTransparency)
        tvBlurStatus = findViewById(R.id.tvBlurStatus)
        val tvBlurLabel = findViewById<TextView>(R.id.tvBlurLabel)
        val seekBlur = findViewById<SeekBar>(R.id.seekBlur)
        val tvTintLabel = findViewById<TextView>(R.id.tvTintLabel)
        val seekTint = findViewById<SeekBar>(R.id.seekTint)

        swTransparency.isChecked = KeyboardPrefs.isTransparencyEnabled(this)
        tvBlurStatus.text = KeyboardPrefs.getLastBlurStatus(this)

        swTransparency.setOnCheckedChangeListener { _, isChecked ->
            KeyboardPrefs.setTransparencyEnabled(this, isChecked)
            tvBlurStatus.text = if (isChecked) {
                "Enabled — tap Test Box below to apply One UI 8 blur"
            } else {
                "Solid Matte Mode (Transparency Off)"
            }
        }

        val initBlur = KeyboardPrefs.getBlurRadius(this)
        seekBlur.progress = (initBlur - 20).coerceIn(0, 180)
        tvBlurLabel.text = "Blur Strength: $initBlur"
        seekBlur.onChange { p ->
            val v = p + 20
            tvBlurLabel.text = "Blur Strength: $v"
            KeyboardPrefs.setBlurRadius(this, v)
        }

        val initTint = KeyboardPrefs.getTintPercent(this)
        seekTint.progress = initTint
        tvTintLabel.text = "Glass Dark Tint: $initTint%"
        seekTint.onChange { p ->
            val v = p.coerceAtLeast(25)
            tvTintLabel.text = "Glass Dark Tint: $v%"
            KeyboardPrefs.setTintPercent(this, v)
        }
    }

    private fun setupResizeControls() {
        tvKeyHeight = findViewById(R.id.tvKeyHeight)
        seekKeyHeight = findViewById(R.id.seekKeyHeight)
        tvKeyRadius = findViewById(R.id.tvKeyRadius)
        seekKeyRadius = findViewById(R.id.seekKeyRadius)
        tvKeyGapH = findViewById(R.id.tvKeyGapH)
        seekKeyGapH = findViewById(R.id.seekKeyGapH)
        tvRowGapV = findViewById(R.id.tvRowGapV)
        seekRowGapV = findViewById(R.id.seekRowGapV)
        tvKeyFontSize = findViewById(R.id.tvKeyFontSize)
        seekKeyFontSize = findViewById(R.id.seekKeyFontSize)
        tvSugHeight = findViewById(R.id.tvSugHeight)
        seekSugHeight = findViewById(R.id.seekSugHeight)
        tvBottomHeight = findViewById(R.id.tvBottomHeight)
        seekBottomHeight = findViewById(R.id.seekBottomHeight)

        refreshResizeSliders()

        seekKeyHeight.onChange { p ->
            val dp = 32 + p
            tvKeyHeight.text = "Key Height: ${dp}dp"
            KeyboardPrefs.setKeyHeightDp(this, dp)
        }
        seekKeyRadius.onChange { p ->
            val dp = 2 + p
            tvKeyRadius.text = "Key Corner Roundness: ${dp}dp"
            KeyboardPrefs.setKeyRadiusDp(this, dp)
        }
        seekKeyGapH.onChange { p ->
            val dp = 1f + (p * 0.5f)
            tvKeyGapH.text = "Key Width / Side Gap: ${dp}dp"
            KeyboardPrefs.setKeyGapHDp(this, dp)
        }
        seekRowGapV.onChange { p ->
            val dp = 4 + p
            tvRowGapV.text = "Row Vertical Gap: ${dp}dp"
            KeyboardPrefs.setRowGapVDp(this, dp)
        }
        seekKeyFontSize.onChange { p ->
            val sp = 15 + p
            tvKeyFontSize.text = "Key Letter Size: ${sp}sp"
            KeyboardPrefs.setKeyFontSp(this, sp)
        }
        seekSugHeight.onChange { p ->
            val dp = 28 + p
            tvSugHeight.text = "Suggestion Bar Height: ${dp}dp"
            KeyboardPrefs.setSugHeightDp(this, dp)
        }
        seekBottomHeight.onChange { p ->
            val dp = 24 + p
            tvBottomHeight.text = "Bottom Bar Height: ${dp}dp"
            KeyboardPrefs.setBottomHeightDp(this, dp)
        }

        findViewById<Button>(R.id.btnResetSizes).setOnClickListener {
            KeyboardPrefs.resetSizesToDefault(this)
            refreshResizeSliders()
        }
    }

    private fun refreshResizeSliders() {
        val kh = KeyboardPrefs.getKeyHeightDp(this)
        seekKeyHeight.progress = (kh - 32).coerceIn(0, 26)
        tvKeyHeight.text = "Key Height: ${kh}dp"

        val kr = KeyboardPrefs.getKeyRadiusDp(this)
        seekKeyRadius.progress = (kr - 2).coerceIn(0, 12)
        tvKeyRadius.text = "Key Corner Roundness: ${kr}dp"

        val gh = KeyboardPrefs.getKeyGapHDp(this)
        seekKeyGapH.progress = ((gh - 1f) * 2f).toInt().coerceIn(0, 10)
        tvKeyGapH.text = "Key Width / Side Gap: ${gh}dp"

        val gv = KeyboardPrefs.getRowGapVDp(this)
        seekRowGapV.progress = (gv - 4).coerceIn(0, 10)
        tvRowGapV.text = "Row Vertical Gap: ${gv}dp"

        val fs = KeyboardPrefs.getKeyFontSp(this)
        seekKeyFontSize.progress = (fs - 15).coerceIn(0, 12)
        tvKeyFontSize.text = "Key Letter Size: ${fs}sp"

        val sh = KeyboardPrefs.getSugHeightDp(this)
        seekSugHeight.progress = (sh - 28).coerceIn(0, 20)
        tvSugHeight.text = "Suggestion Bar Height: ${sh}dp"

        val bh = KeyboardPrefs.getBottomHeightDp(this)
        seekBottomHeight.progress = (bh - 24).coerceIn(0, 30)
        tvBottomHeight.text = "Bottom Bar Height: ${bh}dp"
    }

    private fun setupAudioAndTypingControls() {
        val swSound = findViewById<Switch>(R.id.swSound)
        val tvSoundVol = findViewById<TextView>(R.id.tvSoundVol)
        val seekSoundVol = findViewById<SeekBar>(R.id.seekSoundVol)

        val swHaptics = findViewById<Switch>(R.id.swHaptics)
        val tvVibStrength = findViewById<TextView>(R.id.tvVibStrength)
        val seekVibStrength = findViewById<SeekBar>(R.id.seekVibStrength)

        val swPopups = findViewById<Switch>(R.id.swPopups)
        val swAutoCap = findViewById<Switch>(R.id.swAutoCap)

        swSound.isChecked = KeyboardPrefs.isSoundEnabled(this)
        swSound.setOnCheckedChangeListener { _, c -> KeyboardPrefs.setSoundEnabled(this, c) }

        val initVol = KeyboardPrefs.getSoundVolume(this)
        seekSoundVol.progress = (initVol - 10).coerceIn(0, 90)
        tvSoundVol.text = "Click Sound Volume: $initVol%"
        seekSoundVol.onChange { p ->
            val v = p + 10
            tvSoundVol.text = "Click Sound Volume: $v%"
            KeyboardPrefs.setSoundVolume(this, v)
        }

        swHaptics.isChecked = KeyboardPrefs.isHapticsEnabled(this)
        swHaptics.setOnCheckedChangeListener { _, c -> KeyboardPrefs.setHapticsEnabled(this, c) }

        val initVib = KeyboardPrefs.getVibrationMs(this)
        seekVibStrength.progress = (initVib - 5).coerceIn(0, 30)
        tvVibStrength.text = "Vibration Duration: ${initVib}ms"
        seekVibStrength.onChange { p ->
            val ms = p + 5
            tvVibStrength.text = "Vibration Duration: ${ms}ms"
            KeyboardPrefs.setVibrationMs(this, ms)
        }

        swPopups.isChecked = KeyboardPrefs.isPopupsEnabled(this)
        swPopups.setOnCheckedChangeListener { _, c -> KeyboardPrefs.setPopupsEnabled(this, c) }

        swAutoCap.isChecked = KeyboardPrefs.isAutoCapEnabled(this)
        swAutoCap.setOnCheckedChangeListener { _, c -> KeyboardPrefs.setAutoCapEnabled(this, c) }
    }

    private fun SeekBar.onChange(callback: (Int) -> Unit) {
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) callback(progress)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
    }
}
