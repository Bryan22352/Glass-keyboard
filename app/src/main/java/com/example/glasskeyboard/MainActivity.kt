package com.example.glasskeyboard

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.Switch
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
