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

        val tvBlurLabel = findViewById<TextView>(R.id.tvBlurLabel)
        val seekBlur = findViewById<SeekBar>(R.id.seekBlur)
        val tvTintLabel = findViewById<TextView>(R.id.tvTintLabel)
        val seekTint = findViewById<SeekBar>(R.id.seekTint)

        val initBlur = KeyboardPrefs.getBlurRadius(this)
        seekBlur.progress = initBlur
        tvBlurLabel.text = "Glass Blur Strength: $initBlur"
        seekBlur.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                tvBlurLabel.text = "Glass Blur Strength: $progress"
                KeyboardPrefs.setBlurRadius(this@MainActivity, progress)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        val initTint = KeyboardPrefs.getTintPercent(this)
        seekTint.progress = initTint
        tvTintLabel.text = "Dark Glass Tint: $initTint%"
        seekTint.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val safe = progress.coerceAtLeast(15)
                tvTintLabel.text = "Dark Glass Tint: $safe%"
                KeyboardPrefs.setTintPercent(this@MainActivity, safe)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        val swPopups = findViewById<Switch>(R.id.swPopups)
        val swHaptics = findViewById<Switch>(R.id.swHaptics)
        val swSound = findViewById<Switch>(R.id.swSound)
        val swAutoCap = findViewById<Switch>(R.id.swAutoCap)

        swPopups.isChecked = KeyboardPrefs.isPopupsEnabled(this)
        swHaptics.isChecked = KeyboardPrefs.isHapticsEnabled(this)
        swSound.isChecked = KeyboardPrefs.isSoundEnabled(this)
        swAutoCap.isChecked = KeyboardPrefs.isAutoCapEnabled(this)

        swPopups.setOnCheckedChangeListener { _, isChecked ->
            KeyboardPrefs.setPopupsEnabled(this, isChecked)
        }
        swHaptics.setOnCheckedChangeListener { _, isChecked ->
            KeyboardPrefs.setHapticsEnabled(this, isChecked)
        }
        swSound.setOnCheckedChangeListener { _, isChecked ->
            KeyboardPrefs.setSoundEnabled(this, isChecked)
        }
        swAutoCap.setOnCheckedChangeListener { _, isChecked ->
            KeyboardPrefs.setAutoCapEnabled(this, isChecked)
        }
    }
}
