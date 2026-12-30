package com.example.frostkeys

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class SettingsDetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PAGE = "extra_page"
        const val PAGE_LANGUAGES = "languages"
        const val PAGE_LAYOUT_INPUT = "layout_input"
        const val PAGE_LAYOUT_EDITOR = "layout_editor"
        const val PAGE_TYPING = "typing"
        const val PAGE_APPEARANCE = "appearance"
        const val PAGE_ANIMATIONS = "animations"
        const val PAGE_SOUND = "sound"
        const val PAGE_VOICE = "voice"
        const val PAGE_CLIPBOARD = "clipboard"
        const val PAGE_SNIPPETS = "snippets"
        const val PAGE_PRIVACY = "privacy"
        const val PAGE_BACKUP = "backup"
    }

    private lateinit var detailContent: LinearLayout
    private lateinit var tvDetailTitle: TextView
    private var currentPage = PAGE_LANGUAGES
    private var previewPool: SoundPool? = null

    private var pendingSoundTarget = "letter"

    private val importSoundLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val uri = res.data?.data ?: return@registerForActivityResult
            try {
                val fileName = when (pendingSoundTarget) {
                    "delete" -> "custom_ios_delete.wav"
                    "modifier" -> "custom_ios_modifier.wav"
                    else -> "custom_ios_click.wav"
                }
                val dest = File(filesDir, fileName)
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                when (pendingSoundTarget) {
                    "delete" -> FrostPrefs.setCustomDeleteSoundPath(this, dest.absolutePath)
                    "modifier" -> FrostPrefs.setCustomModSoundPath(this, dest.absolutePath)
                    else -> FrostPrefs.setCustomSoundPath(this, dest.absolutePath)
                }
                FrostPrefs.setSoundPack(this, "custom")
                FrostPrefs.setSoundEnabled(this, true)
                Toast.makeText(this, "Custom $pendingSoundTarget sound imported!", Toast.LENGTH_SHORT).show()
                renderCurrentPage()
            } catch (_: Exception) {
                Toast.makeText(this, "Could not import sound file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val importUiFontLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val uri = res.data?.data ?: return@registerForActivityResult
            try {
                val dest = File(filesDir, "custom_ui_font.ttf")
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                FrostPrefs.setCustomUiFontPath(this, dest.absolutePath)
                FrostPrefs.setFontStyle(this, "custom")
                Toast.makeText(this, "Custom font applied!", Toast.LENGTH_SHORT).show()
                renderCurrentPage()
            } catch (_: Exception) {
                Toast.makeText(this, "Could not import font file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val importWallpaperLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val uri = res.data?.data ?: return@registerForActivityResult
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / sample > 1280 || bounds.outHeight / sample > 1280) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                if (bmp != null) {
                    val dest = File(filesDir, "custom_kb_wallpaper.jpg")
                    dest.outputStream().use { out ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
                    }
                    bmp.recycle()
                    FrostPrefs.setWallpaperPath(this, dest.absolutePath)
                    FrostPrefs.setWallpaperEnabled(this, true)
                    Toast.makeText(this, "Keyboard wallpaper applied!", Toast.LENGTH_SHORT).show()
                    renderCurrentPage()
                } else {
                    Toast.makeText(this, "Could not decode selected image", Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                Toast.makeText(this, "Could not import wallpaper image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val importEmojiFontLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val uri = res.data?.data ?: return@registerForActivityResult
            try {
                val dest = File(filesDir, "custom_ios_emoji.ttf")
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                FrostPrefs.setCustomEmojiFontPath(this, dest.absolutePath)
                FrostPrefs.setIosEmojiEnabled(this, true)
                Toast.makeText(this, "Custom iOS Emoji font loaded!", Toast.LENGTH_SHORT).show()
                renderCurrentPage()
            } catch (_: Exception) {
                Toast.makeText(this, "Could not import font file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val exportBackupLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val uri = res.data?.data ?: return@registerForActivityResult
            try {
                val json = FrostPrefs.exportBackupJson(this)
                contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(this, "Backup saved successfully!", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(this, "Failed to save backup", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val importBackupLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val uri = res.data?.data ?: return@registerForActivityResult
            try {
                val json = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                if (FrostPrefs.importBackupJson(this, json)) {
                    Toast.makeText(this, "Backup restored!", Toast.LENGTH_SHORT).show()
                    renderCurrentPage()
                } else {
                    Toast.makeText(this, "Invalid backup file", Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                Toast.makeText(this, "Could not read backup file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings_detail)

        detailContent = findViewById(R.id.detailContent)
        tvDetailTitle = findViewById(R.id.tvDetailTitle)
        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        currentPage = intent.getStringExtra(EXTRA_PAGE) ?: PAGE_LANGUAGES
        renderCurrentPage()
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            previewPool?.release()
        } catch (_: Exception) {
        }
        previewPool = null
    }

    private fun renderCurrentPage() {
        detailContent.removeAllViews()
        when (currentPage) {
            PAGE_LANGUAGES -> buildLanguagesPage()
            PAGE_LAYOUT_INPUT -> buildLayoutInputPage()
            PAGE_LAYOUT_EDITOR -> buildLayoutEditorPage()
            PAGE_TYPING -> buildTypingPage()
            PAGE_APPEARANCE -> buildAppearancePage()
            PAGE_ANIMATIONS -> buildAnimationsPage()
            PAGE_SOUND -> buildSoundPage()
            PAGE_VOICE -> buildVoicePage()
            PAGE_CLIPBOARD -> buildClipboardPage()
            PAGE_SNIPPETS -> buildSnippetsPage()
            PAGE_PRIVACY -> buildPrivacyPage()
            PAGE_BACKUP -> buildBackupPage()
        }
        FrostFontHelper.applyToHierarchy(window.decorView, this)
    }

    // --- 1. LANGUAGES ---
    private fun buildLanguagesPage() {
        tvDetailTitle.text = "Languages"
        addSectionLabel("ACTIVE KEYBOARD LANGUAGES")
        val card = addGroupCard()
        val allLangs = listOf(
            "EN" to "English (US) — QWERTY",
            "HI" to "Hindi (Devanagari)",
            "ES" to "Spanish — QWERTY + Ñ",
            "FR" to "French — AZERTY",
            "DE" to "German — QWERTZ"
        )
        val active = FrostPrefs.getActiveLanguages(this)

        allLangs.forEachIndexed { idx, (code, label) ->
            if (idx > 0) addDivider(card)
            addSwitchRow(card, label, code in active) { checked ->
                val cur = FrostPrefs.getActiveLanguages(this)
                if (checked) {
                    if (code !in cur) cur.add(code)
                } else {
                    if (cur.size > 1) cur.remove(code)
                    else {
                        Toast.makeText(this, "At least 1 language must stay active", Toast.LENGTH_SHORT).show()
                        renderCurrentPage()
                        return@addSwitchRow
                    }
                }
                FrostPrefs.setActiveLanguages(this, cur)
            }
        }
        addHintText("Tip: When 2 or more languages are enabled, long-press the Spacebar to switch instantly.")
    }

    // --- 2. LAYOUT & INPUT (Includes optional Cupertino Video Layout — NOT default!) ---
    private fun buildLayoutInputPage() {
        tvDetailTitle.text = "Layout & Input"
        addSectionLabel("KEYBOARD LAYOUT STYLE")
        val presetCard = addGroupCard()
        val curStyle = FrostPrefs.getLayoutStyle(this)
        val presets = listOf(
            "iOS" to "iOS (Default · Clean 4-Row Matte)",
            "iOSPro" to "iOS Pro (Sub-Key Hints & . Key)",
            "Cupertino" to "Cupertino (Pill Keys & Wide Symbols)",
            "Compact" to "Compact (Shorter Keys)",
            "NumberRow" to "Full Productivity (Number Row + , .)"
        )
        presets.forEachIndexed { i, (key, title) ->
            if (i > 0) addDivider(presetCard)
            addChoiceRow(presetCard, title, curStyle == key) {
                FrostPrefs.setLayoutStyle(this, key)
                renderCurrentPage()
            }
        }
        addHintText("Cupertino switches to pill-rounded keys, centered 'English (US)' spacebar, large rounded popups, outlined emoji icon, and the 10-key symbol row shown in the video.")

        addSectionLabel("INPUT OPTIONS")
        val optCard = addGroupCard()
        addSwitchRow(optCard, "Emoji Key Next to 123 (Globe on Bottom Bar)", FrostPrefs.isEmojiKeyOnRow4Enabled(this)) {
            FrostPrefs.setEmojiKeyOnRow4Enabled(this, it)
        }
        addDivider(optCard)
        addSwitchRow(optCard, "Floating Accessory Toolbar (✓  ⌄  ⌃)", FrostPrefs.isAccessoryToolbarEnabled(this)) {
            FrostPrefs.setAccessoryToolbarEnabled(this, it)
        }
        addDivider(optCard)
        addSwitchRow(optCard, "Auto-Adjust to Typing Field (Email, URL, Number, Search)", FrostPrefs.isSmartFieldAdaptEnabled(this)) {
            FrostPrefs.setSmartFieldAdaptEnabled(this, it)
        }
        addDivider(optCard)
        addSwitchRow(optCard, "Show Sub-Key Hints (1–0, À, SS, Ł, Ž, Ç, Ñ)", FrostPrefs.isShowSubHintsEnabled(this)) {
            FrostPrefs.setShowSubHintsEnabled(this, it)
        }
        addDivider(optCard)
        addSwitchRow(optCard, "Long-Press Keys for Hints & Numbers", FrostPrefs.isLongPressNumbersEnabled(this)) {
            FrostPrefs.setLongPressNumbersEnabled(this, it)
        }
        addDivider(optCard)
        addSwitchRow(optCard, "Dedicated Number Row (1–0)", FrostPrefs.isShowNumberRow(this)) {
            FrostPrefs.setShowNumberRow(this, it)
        }
        addDivider(optCard)
        addSwitchRow(optCard, "Show Comma & Period Keys", FrostPrefs.isShowCommaPeriod(this)) {
            FrostPrefs.setShowCommaPeriod(this, it)
        }
        addDivider(optCard)
        addSwitchRow(optCard, "Double-Tap Space for Period", FrostPrefs.isDoubleSpacePeriod(this)) {
            FrostPrefs.setDoubleSpacePeriod(this, it)
        }
        addDivider(optCard)
        addSwitchRow(optCard, "Spacebar Swipe Cursor Control", FrostPrefs.isSpaceCursorSwipe(this)) {
            FrostPrefs.setSpaceCursorSwipe(this, it)
        }
    }

    // --- 3. KEYBOARD LAYOUT EDITOR (RESIZE EVERYTHING) ---
    private fun buildLayoutEditorPage() {
        tvDetailTitle.text = "Keyboard Layout Editor"
        addSectionLabel("RESIZE EVERYTHING")
        val card = addGroupCard()

        addSliderRow(card, "Key Height", FrostPrefs.getKeyHeightDp(this), 32, 58, "dp") {
            FrostPrefs.setKeyHeightDp(this, it)
        }
        addDivider(card)
        addSliderRow(card, "Key Corner Roundness", FrostPrefs.getKeyRadiusDp(this), 2, 16, "dp") {
            FrostPrefs.setKeyRadiusDp(this, it)
        }
        addDivider(card)
        addSliderRow(card, "Key Side Gap (Width)", (FrostPrefs.getKeyGapHDp(this) * 2).toInt(), 2, 12, "×0.5dp") {
            FrostPrefs.setKeyGapHDp(this, it / 2f)
        }
        addDivider(card)
        addSliderRow(card, "Row Vertical Gap", FrostPrefs.getRowGapVDp(this), 4, 14, "dp") {
            FrostPrefs.setRowGapVDp(this, it)
        }
        addDivider(card)
        addSliderRow(card, "Key Letter Size", FrostPrefs.getKeyFontSp(this), 15, 27, "sp") {
            FrostPrefs.setKeyFontSp(this, it)
        }
        addDivider(card)
        addSliderRow(card, "Suggestion Bar Height", FrostPrefs.getSugHeightDp(this), 28, 48, "dp") {
            FrostPrefs.setSugHeightDp(this, it)
        }
        addDivider(card)
        addSliderRow(card, "Bottom Utility Bar Height", FrostPrefs.getBottomHeightDp(this), 24, 54, "dp") {
            FrostPrefs.setBottomHeightDp(this, it)
        }
        addDivider(card)
        addSwitchRow(card, "Rounded Top Corners", FrostPrefs.isKbRoundedEnabled(this)) {
            FrostPrefs.setKbRoundedEnabled(this, it)
            renderCurrentPage()
        }
        if (FrostPrefs.isKbRoundedEnabled(this)) {
            addDivider(card)
            addSliderRow(card, "Top Corner Roundness", FrostPrefs.getKbCornerRadiusDp(this), 0, 36, "dp") {
                FrostPrefs.setKbCornerRadiusDp(this, it)
            }
        }
        addDivider(card)
        addSwitchRow(card, "Rounded Bottom Corners (iOS 27 Floating)", FrostPrefs.isKbBottomRoundedEnabled(this)) {
            FrostPrefs.setKbBottomRoundedEnabled(this, it)
            renderCurrentPage()
        }
        if (FrostPrefs.isKbBottomRoundedEnabled(this)) {
            addDivider(card)
            addSliderRow(card, "Bottom Corner Roundness", FrostPrefs.getKbBottomCornerRadiusDp(this), 0, 36, "dp") {
                FrostPrefs.setKbBottomCornerRadiusDp(this, it)
            }
        }

        addActionButton("Reset All Sizes to Default", isDanger = true) {
            FrostPrefs.resetSizesToDefault(this)
            Toast.makeText(this, "Sizes reset to default", Toast.LENGTH_SHORT).show()
            renderCurrentPage()
        }
    }

    // --- 4. TYPING & WRITING + OTP AUTO-DETECT ---
    private fun buildTypingPage() {
        tvDetailTitle.text = "Typing & Writing"
        addSectionLabel("OTP AUTO-DETECT PILL")
        val otpCard = addGroupCard()
        val hasNotifAccess = isNotificationListenerEnabled()
        addInfoRow(otpCard, "Notification Access", if (hasNotifAccess) "Granted ✓" else "Not Granted")
        addDivider(otpCard)
        addSwitchRow(otpCard, "Show OTP Pill in Suggestion Bar", FrostPrefs.isOtpEnabled(this)) {
            FrostPrefs.setOtpEnabled(this, it)
        }
        addDivider(otpCard)
        addSwitchRow(otpCard, "Auto-Dismiss OTP After Tap", FrostPrefs.isOtpAutoDismiss(this)) {
            FrostPrefs.setOtpAutoDismiss(this, it)
        }

        addActionButton("Grant Notification Access (for SMS/App OTPs)", isFrost = true) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        addActionButton("Send Test OTP Pill (482910)") {
            FrostPrefs.saveIncomingOtp(this, "482910")
            val b = Intent(OtpNotificationListener.ACTION_OTP_RECEIVED).apply {
                setPackage(packageName)
                putExtra(OtpNotificationListener.EXTRA_OTP_CODE, "482910")
            }
            sendBroadcast(b)
            Toast.makeText(this, "OTP 482910 sent! Open keyboard to see green OTP pill.", Toast.LENGTH_LONG).show()
        }

        addSectionLabel("SMART TYPING")
        val typeCard = addGroupCard()
        addSwitchRow(typeCard, "Auto-Hide Suggestion Bar When Empty", FrostPrefs.isAutoHideSugBarEnabled(this)) {
            FrostPrefs.setAutoHideSugBarEnabled(this, it)
        }
        addDivider(typeCard)
        addSwitchRow(typeCard, "Smart Punctuation Spacing (word. instead of word .)", FrostPrefs.isSmartPunctSpaceEnabled(this)) {
            FrostPrefs.setSmartPunctSpaceEnabled(this, it)
        }
        addDivider(typeCard)
        addSwitchRow(typeCard, "Live Word Predictions (Animated Bar)", FrostPrefs.isPredictionsEnabled(this)) {
            FrostPrefs.setPredictionsEnabled(this, it)
        }
        addDivider(typeCard)
        addSwitchRow(typeCard, "Key Press Popup Bubbles", FrostPrefs.isPopupsEnabled(this)) {
            FrostPrefs.setPopupsEnabled(this, it)
        }
        addDivider(typeCard)
        addSwitchRow(typeCard, "Auto-Capitalization", FrostPrefs.isAutoCapEnabled(this)) {
            FrostPrefs.setAutoCapEnabled(this, it)
        }
    }

    // --- 5. APPEARANCE (LIGHT MODE, AUTO, DARK, BLUR GLASS + iOS EMOJI FONT) ---
    private fun buildAppearancePage() {
        tvDetailTitle.text = "Appearance"
        addSectionLabel("KEYBOARD THEME")
        val themeCard = addGroupCard()
        val cur = FrostPrefs.getThemeMode(this)
        val themes = listOf(
            "Solid" to "Solid Matte Dark (Default)",
            "Light" to "Light Mode (iOS Light · White Keys)",
            "Auto" to "Auto (Follow System Dark / Light)",
            "BlurGlass" to "iOS 27 Liquid Glass Dark (One UI Blur)",
            "BlurGlassLight" to "iOS 27 Liquid Glass Light (One UI Blur)",
            "Oled" to "OLED Pure Black",
            "Frost" to "Frost Ice Blue"
        )
        themes.forEachIndexed { idx, (key, title) ->
            if (idx > 0) addDivider(themeCard)
            addChoiceRow(themeCard, title, cur == key) {
                FrostPrefs.setThemeMode(this, key)
                renderCurrentPage()
            }
        }

        addSectionLabel("FONT & TYPOGRAPHY")
        val fontCard = addGroupCard()
        val curFont = FrostPrefs.getFontStyle(this)
        val hasCustomUiFont = FrostPrefs.getCustomUiFontPath(this).let { it.isNotBlank() && File(it).exists() }
        val bundledIosLabel = if (FrostFontHelper.hasBundledIosFont(this)) {
            "iOS Font (Bundled Inter / SF Style ✓)"
        } else {
            "iOS Style (Clean Sans)"
        }
        val fonts = listOf(
            "ios" to bundledIosLabel,
            "system" to "Android System Font",
            "custom" to if (hasCustomUiFont) "Custom Imported Font ✓" else "Custom Font (Import .ttf below)"
        )
        fonts.forEachIndexed { idx, (key, title) ->
            if (idx > 0) addDivider(fontCard)
            addChoiceRow(fontCard, title, curFont == key) {
                if (key == "custom" && !hasCustomUiFont) {
                    Toast.makeText(this, "Tap 'Import Custom Font (.ttf / .otf)' below first", Toast.LENGTH_SHORT).show()
                } else {
                    FrostPrefs.setFontStyle(this, key)
                    renderCurrentPage()
                }
            }
        }
        addDivider(fontCard)
        addSwitchRow(fontCard, "Bold Text (App & Keyboard)", FrostPrefs.isBoldTextEnabled(this)) {
            FrostPrefs.setBoldTextEnabled(this, it)
            renderCurrentPage()
        }
        addActionButton("Import Custom Font (.ttf / .otf)", isFrost = true) {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
            importUiFontLauncher.launch(intent)
        }

        addSectionLabel("iOS EMOJIS")
        val emojiCard = addGroupCard()
        val bundledAvailable = try {
            assets.list("fonts")?.contains("AppleColorEmoji.ttf") == true
        } catch (_: Exception) {
            false
        }
        val customFontExists = FrostPrefs.getCustomEmojiFontPath(this).let { it.isNotBlank() && File(it).exists() }
        val emojiStatus = when {
            !FrostPrefs.isIosEmojiEnabled(this) -> "System Emojis"
            customFontExists -> "Custom Imported iOS Emoji Font ✓"
            bundledAvailable -> "Bundled AppleColorEmoji.ttf Active ✓"
            else -> "System fallback (Import .ttf below)"
        }
        addInfoRow(emojiCard, "Active Emoji Font", emojiStatus)
        addDivider(emojiCard)
        addSwitchRow(emojiCard, "Use iOS Color Emojis in Picker", FrostPrefs.isIosEmojiEnabled(this)) {
            FrostPrefs.setIosEmojiEnabled(this, it)
            renderCurrentPage()
        }
        addActionButton("Import Custom Emoji Font (.ttf)", isFrost = true) {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
            importEmojiFontLauncher.launch(intent)
        }

        addSectionLabel("KEYBOARD SHAPE & KEY TINT")
        val shapeCard = addGroupCard()
        addSwitchRow(shapeCard, "iOS 27 Liquid Glass Specular Sheen", FrostPrefs.isIos27GlassSheenEnabled(this)) {
            FrostPrefs.setIos27GlassSheenEnabled(this, it)
        }
        addDivider(shapeCard)
        addSwitchRow(shapeCard, "Rounded Top Corners", FrostPrefs.isKbRoundedEnabled(this)) {
            FrostPrefs.setKbRoundedEnabled(this, it)
            renderCurrentPage()
        }
        if (FrostPrefs.isKbRoundedEnabled(this)) {
            addDivider(shapeCard)
            addSliderRow(shapeCard, "Top Corner Roundness", FrostPrefs.getKbCornerRadiusDp(this), 0, 36, "dp") {
                FrostPrefs.setKbCornerRadiusDp(this, it)
            }
        }
        addDivider(shapeCard)
        addSwitchRow(shapeCard, "Rounded Bottom Corners (Floating Sheet)", FrostPrefs.isKbBottomRoundedEnabled(this)) {
            FrostPrefs.setKbBottomRoundedEnabled(this, it)
            renderCurrentPage()
        }
        if (FrostPrefs.isKbBottomRoundedEnabled(this)) {
            addDivider(shapeCard)
            addSliderRow(shapeCard, "Bottom Corner Roundness", FrostPrefs.getKbBottomCornerRadiusDp(this), 0, 36, "dp") {
                FrostPrefs.setKbBottomCornerRadiusDp(this, it)
            }
        }
        addDivider(shapeCard)
        addSwitchRow(shapeCard, "Dark Smoked Keys (Off = Frosted Glass Keys)", FrostPrefs.isDarkKeyTintEnabled(this)) {
            FrostPrefs.setDarkKeyTintEnabled(this, it)
        }
        addDivider(shapeCard)
        addSliderRow(shapeCard, "Key Glass Opacity", FrostPrefs.getKeyTintOpacity(this), 25, 100, "%") {
            FrostPrefs.setKeyTintOpacity(this, it)
        }
        addDivider(shapeCard)
        addSwitchRow(shapeCard, "Subtle Glass Key Border Rim", FrostPrefs.isKeyBorderRimEnabled(this)) {
            FrostPrefs.setKeyBorderRimEnabled(this, it)
        }

        addSectionLabel("CUSTOM WALLPAPER BEHIND KEYBOARD")
        val wpCard = addGroupCard()
        val hasWp = FrostPrefs.getWallpaperPath(this).let { it.isNotBlank() && File(it).exists() }
        addInfoRow(wpCard, "Wallpaper Status", if (hasWp && FrostPrefs.isWallpaperEnabled(this)) "Active ✓" else if (hasWp) "Saved (Disabled)" else "None selected")
        addDivider(wpCard)
        addSwitchRow(wpCard, "Enable Custom Wallpaper", FrostPrefs.isWallpaperEnabled(this)) { enabled ->
            if (enabled && !hasWp) {
                Toast.makeText(this, "Tap 'Choose Wallpaper from Gallery' below first", Toast.LENGTH_SHORT).show()
                renderCurrentPage()
            } else {
                FrostPrefs.setWallpaperEnabled(this, enabled)
                renderCurrentPage()
            }
        }
        addDivider(wpCard)
        addSliderRow(wpCard, "Wallpaper Dark Dim", FrostPrefs.getWallpaperDim(this), 0, 85, "%") {
            FrostPrefs.setWallpaperDim(this, it)
        }
        addDivider(wpCard)
        addSliderRow(wpCard, "Wallpaper Blur", FrostPrefs.getWallpaperBlur(this), 0, 25, "") {
            FrostPrefs.setWallpaperBlur(this, it)
        }
        addActionButton("Choose Wallpaper from Gallery", isFrost = true) {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
            }
            importWallpaperLauncher.launch(intent)
        }
        if (hasWp) {
            addActionButton("Remove Custom Wallpaper", isDanger = true) {
                try {
                    File(FrostPrefs.getWallpaperPath(this)).delete()
                } catch (_: Exception) {
                }
                FrostPrefs.setWallpaperPath(this, "")
                FrostPrefs.setWallpaperEnabled(this, false)
                Toast.makeText(this, "Wallpaper removed", Toast.LENGTH_SHORT).show()
                renderCurrentPage()
            }
        }

        addSectionLabel("BLUR GLASS CONTROLS")
        val blurCard = addGroupCard()
        addInfoRow(blurCard, "Blur Engine Status", FrostPrefs.getLastBlurStatus(this))
        addDivider(blurCard)
        addSliderRow(blurCard, "Blur Smoothness (Default: 80)", FrostPrefs.getBlurRadius(this), 12, 160, "") {
            FrostPrefs.setBlurRadius(this, it)
        }
        addDivider(blurCard)
        addSliderRow(blurCard, "Deck Smoke Tint (Default: 34%)", FrostPrefs.getTintPercent(this), 5, 80, "%") {
            FrostPrefs.setTintPercent(this, it)
        }
    }

    // --- 5B. ANIMATIONS & MOTION (Per-Element Animation Toggles & Pickers) ---
    private fun buildAnimationsPage() {
        tvDetailTitle.text = "Animations & Motion"

        addSectionLabel("MOTION ENGINE")
        val masterCard = addGroupCard()
        val masterOn = FrostPrefs.isAnimationsMasterEnabled(this)
        addSwitchRow(masterCard, "Enable Keyboard Animations", masterOn) { enabled ->
            FrostPrefs.setAnimationsMasterEnabled(this, enabled)
            renderCurrentPage()
        }

        if (!masterOn) {
            addHintText("All animations are turned off for raw instant response. Flip the switch on to customize animations for key presses, popups, suggestions, drawers, and pills.")
            return
        }

        addSectionLabel("KEY PRESS ANIMATION")
        val kpCard = addGroupCard()
        val curKp = FrostPrefs.getKeyPressAnim(this)
        val kpStyles = listOf(
            "off" to "Off (Instant)",
            "ios_crisp" to "iOS 27 Crisp (Subtle Tactile Scale)",
            "liquid_bounce" to "Liquid Bounce (Elastic Spring Rebound)",
            "glass_glow" to "Glass Glow (Luminous Specular Flash)",
            "ripple_lift" to "Ripple Lift (Micro Floating Lift)"
        )
        kpStyles.forEachIndexed { idx, (key, title) ->
            if (idx > 0) addDivider(kpCard)
            addChoiceRow(kpCard, title, curKp == key) {
                FrostPrefs.setKeyPressAnim(this, key)
                renderCurrentPage()
            }
        }

        addSectionLabel("KEY POPUP BUBBLE ANIMATION")
        val popCard = addGroupCard()
        val curPop = FrostPrefs.getKeyPopupAnim(this)
        val popStyles = listOf(
            "instant" to "Instant Snap (Zero Motion)",
            "ios_scale" to "iOS Scale (Smooth Rise & Bloom)",
            "liquid_spring" to "Liquid Spring (Elastic Pop-Up)",
            "fade_glide" to "Fade Glide (Silky Opacity Float)"
        )
        popStyles.forEachIndexed { idx, (key, title) ->
            if (idx > 0) addDivider(popCard)
            addChoiceRow(popCard, title, curPop == key) {
                FrostPrefs.setKeyPopupAnim(this, key)
                renderCurrentPage()
            }
        }

        addSectionLabel("SUGGESTION BAR ANIMATION")
        val sugCard = addGroupCard()
        val curSug = FrostPrefs.getSuggestionsAnim(this)
        val sugStyles = listOf(
            "off" to "Off (Instant Swap)",
            "ios_slide" to "iOS Slide (Vertical Cross-Fade)",
            "liquid_morph" to "Liquid Morph (Spring Scale & Fade)",
            "horizontal_glide" to "Horizontal Glide (Side Sweep)",
            "soft_fade" to "Soft Fade (Clean Cross-Dissolve)"
        )
        sugStyles.forEachIndexed { idx, (key, title) ->
            if (idx > 0) addDivider(sugCard)
            addChoiceRow(sugCard, title, curSug == key) {
                FrostPrefs.setSuggestionsAnim(this, key)
                renderCurrentPage()
            }
        }

        addSectionLabel("DRAWER & PANEL TRANSITIONS (EMOJI / NUMPAD)")
        val drwCard = addGroupCard()
        val curDrw = FrostPrefs.getDrawersAnim(this)
        val drwStyles = listOf(
            "off" to "Off (Instant Switch)",
            "ios_smooth" to "iOS Smooth (Slide & Fade)",
            "liquid_spring" to "Liquid Spring (Elastic Sheet Reveal)",
            "zoom_fade" to "Zoom Crossfade (Subtle Depth Zoom)"
        )
        drwStyles.forEachIndexed { idx, (key, title) ->
            if (idx > 0) addDivider(drwCard)
            addChoiceRow(drwCard, title, curDrw == key) {
                FrostPrefs.setDrawersAnim(this, key)
                renderCurrentPage()
            }
        }

        addSectionLabel("CLIPBOARD & OTP PILL ANIMATION")
        val pillCard = addGroupCard()
        val curPill = FrostPrefs.getPillsAnim(this)
        val pillStyles = listOf(
            "off" to "Off (Instant)",
            "spring_pop" to "Spring Pop (Liquid Capsule Bloom)",
            "drop_in" to "Drop In (Smooth Glide From Top)",
            "liquid_fade" to "Liquid Fade (Soft Scale Dissolve)"
        )
        pillStyles.forEachIndexed { idx, (key, title) ->
            if (idx > 0) addDivider(pillCard)
            addChoiceRow(pillCard, title, curPill == key) {
                FrostPrefs.setPillsAnim(this, key)
                renderCurrentPage()
            }
        }
    }

    // --- 6. SOUND & VIBRATION ---
    private fun buildSoundPage() {
        tvDetailTitle.text = "Sound & Vibration"
        addSectionLabel("SOUND ENGINE")
        val sndCard = addGroupCard()
        addSwitchRow(sndCard, "Key Click Sound", FrostPrefs.isSoundEnabled(this)) {
            FrostPrefs.setSoundEnabled(this, it)
        }
        addDivider(sndCard)
        addSliderRow(sndCard, "Click Volume", FrostPrefs.getSoundVolume(this), 10, 100, "%") {
            FrostPrefs.setSoundVolume(this, it)
        }

        addSectionLabel("SOUND PACK")
        val packCard = addGroupCard()
        val curPack = FrostPrefs.getSoundPack(this)
        val hasCustom = FrostPrefs.getCustomSoundPath(this).let { it.isNotBlank() && File(it).exists() }
        val packs = listOf(
            "ios" to "iOS Authentic Tock (Every Key)",
            "soft" to "Soft Tactile Tap",
            "mech" to "Creamy Thock",
            "custom" to if (hasCustom) "Custom Imported Sound ✓" else "Custom Sound (Not imported yet)"
        )
        packs.forEachIndexed { idx, (key, title) ->
            if (idx > 0) addDivider(packCard)
            addChoiceRow(packCard, title, curPack == key) {
                if (key == "custom" && !hasCustom) {
                    Toast.makeText(this, "Tap 'Import Custom Sound File' below first", Toast.LENGTH_SHORT).show()
                } else {
                    FrostPrefs.setSoundPack(this, key)
                    playSoundPreview(key)
                    renderCurrentPage()
                }
            }
        }

        addActionButton("Import Letter Click Sound (.wav / .ogg / .mp3)", isFrost = true) {
            pendingSoundTarget = "letter"
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "audio/*"
            }
            importSoundLauncher.launch(intent)
        }
        addActionButton("Import Delete / Backspace Sound (.wav / .ogg / .mp3)") {
            pendingSoundTarget = "delete"
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "audio/*"
            }
            importSoundLauncher.launch(intent)
        }
        addActionButton("Import Space / Modifier Sound (.wav / .ogg / .mp3)") {
            pendingSoundTarget = "modifier"
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "audio/*"
            }
            importSoundLauncher.launch(intent)
        }
        addActionButton("Preview Current Sound") {
            playSoundPreview(FrostPrefs.getSoundPack(this))
        }

        addSectionLabel("TAPTIC VIBRATION")
        val vibCard = addGroupCard()
        addSwitchRow(vibCard, "Vibration Feedback", FrostPrefs.isHapticsEnabled(this)) {
            FrostPrefs.setHapticsEnabled(this, it)
        }
        addDivider(vibCard)
        addSliderRow(vibCard, "Vibration Duration", FrostPrefs.getVibrationMs(this), 4, 35, "ms") {
            FrostPrefs.setVibrationMs(this, it)
        }
    }

    private fun playSoundPreview(pack: String) {
        try {
            previewPool?.release()
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attrs).build()
            previewPool = pool
            val vol = FrostPrefs.getSoundVolume(this) / 100f
            pool.setOnLoadCompleteListener { sp, sampleId, status ->
                if (status == 0) sp.play(sampleId, vol, vol, 1, 0, 1.0f)
            }
            val customPath = FrostPrefs.getCustomSoundPath(this)
            when {
                pack == "custom" && customPath.isNotBlank() && File(customPath).exists() -> pool.load(customPath, 1)
                pack == "soft" -> pool.load(this, R.raw.snd_soft_letter, 1)
                pack == "mech" -> pool.load(this, R.raw.snd_mech_letter, 1)
                else -> pool.load(this, R.raw.snd_ios_letter, 1)
            }
        } catch (_: Exception) {
        }
    }

    // --- 7. VOICE INPUT ---
    private fun buildVoicePage() {
        tvDetailTitle.text = "Voice Input"
        addSectionLabel("MICROPHONE KEY")
        val card = addGroupCard()
        addSwitchRow(card, "Show Mic Button on Bottom Bar", FrostPrefs.isVoiceMicVisible(this)) {
            FrostPrefs.setVoiceMicVisible(this, it)
        }
        addDivider(card)
        addSwitchRow(card, "Direct Switch to Google Voice Typing", FrostPrefs.isVoiceDirectMode(this)) {
            FrostPrefs.setVoiceDirectMode(this, it)
        }
        addHintText("When Direct Switch is on, tapping the mic icon switches directly to your phone's enabled Voice Typing engine.")
    }

    // --- 8. CLIPBOARD ---
    private fun buildClipboardPage() {
        tvDetailTitle.text = "Clipboard"
        addSectionLabel("SUGGESTION BAR PILL")
        val card = addGroupCard()
        addSwitchRow(card, "Persistent Swipe-to-Dismiss Pill", FrostPrefs.isClipPillEnabled(this)) {
            FrostPrefs.setClipPillEnabled(this, it)
        }

        val history = FrostPrefs.getClipHistory(this)
        addSectionLabel("RECENT COPIED ITEMS (${history.size})")
        if (history.isEmpty()) {
            addHintText("Copied text will appear here automatically once you copy something while Frost Keys is active.")
        } else {
            val hCard = addGroupCard()
            history.forEachIndexed { idx, item ->
                if (idx > 0) addDivider(hCard)
                addDeletableItemRow(
                    parent = hCard,
                    title = item.replace("\n", " "),
                    subtitle = "Tap to copy back to clipboard",
                    onTap = {
                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("FrostKeys", item))
                        FrostPrefs.setDismissedClip(this, "")
                        Toast.makeText(this, "Copied to clipboard pill", Toast.LENGTH_SHORT).show()
                    },
                    onDelete = {
                        FrostPrefs.removeClipHistoryItem(this, item)
                        renderCurrentPage()
                    }
                )
            }
            addActionButton("Clear Clipboard History", isDanger = true) {
                FrostPrefs.clearClipHistory(this)
                renderCurrentPage()
            }
        }
    }

    // --- 9. SNIPPETS ---
    private fun buildSnippetsPage() {
        tvDetailTitle.text = "Snippets"
        addSectionLabel("TEXT EXPANSION")
        val optCard = addGroupCard()
        addSwitchRow(optCard, "Auto-Expand Shortcut on Space", FrostPrefs.isSnippetsAutoExpand(this)) {
            FrostPrefs.setSnippetsAutoExpand(this, it)
        }

        addSectionLabel("ADD NEW SNIPPET")
        val addCard = addGroupCard()
        val etKey = createInputField("Shortcut (e.g., omw, @@, addr)")
        val etVal = createInputField("Expanded phrase (e.g., On my way!)")
        addCard.addView(etKey)
        addCard.addView(etVal)

        addActionButton("Save Snippet", isFrost = true) {
            val k = etKey.text.toString().trim().lowercase()
            val v = etVal.text.toString().trim()
            if (k.isEmpty() || v.isEmpty()) {
                Toast.makeText(this, "Enter both shortcut and expansion", Toast.LENGTH_SHORT).show()
                return@addActionButton
            }
            val map = FrostPrefs.getSnippets(this)
            map[k] = v
            FrostPrefs.saveSnippets(this, map)
            Toast.makeText(this, "Snippet '$k' saved", Toast.LENGTH_SHORT).show()
            renderCurrentPage()
        }

        val snippets = FrostPrefs.getSnippets(this)
        addSectionLabel("SAVED SNIPPETS (${snippets.size})")
        if (snippets.isNotEmpty()) {
            val listCard = addGroupCard()
            snippets.entries.forEachIndexed { idx, (k, v) ->
                if (idx > 0) addDivider(listCard)
                addDeletableItemRow(
                    parent = listCard,
                    title = k,
                    subtitle = "→ $v",
                    onTap = {},
                    onDelete = {
                        val map = FrostPrefs.getSnippets(this)
                        map.remove(k)
                        FrostPrefs.saveSnippets(this, map)
                        renderCurrentPage()
                    }
                )
            }
        }
    }

    // --- 10. DICTIONARY & PRIVACY ---
    private fun buildPrivacyPage() {
        tvDetailTitle.text = "Dictionary & Privacy"
        addSectionLabel("PRIVACY GUARANTEE")
        val pCard = addGroupCard()
        addInfoRow(pCard, "Network Permission", "None (100% Offline)")
        addDivider(pCard)
        addSwitchRow(pCard, "Learn New Words Locally", FrostPrefs.isLearnWordsEnabled(this)) {
            FrostPrefs.setLearnWordsEnabled(this, it)
        }

        addSectionLabel("ADD WORD TO DICTIONARY")
        val addCard = addGroupCard()
        val etWord = createInputField("Add custom word (e.g., your name)")
        addCard.addView(etWord)
        addActionButton("Add Word", isFrost = true) {
            val w = etWord.text.toString().trim()
            if (w.length >= 2) {
                FrostPrefs.learnWord(this, w)
                renderCurrentPage()
            }
        }

        val words = FrostPrefs.getLearnedWords(this).sorted()
        addSectionLabel("LEARNED WORDS (${words.size})")
        if (words.isEmpty()) {
            addHintText("No custom words learned yet.")
        } else {
            val wCard = addGroupCard()
            words.forEachIndexed { idx, w ->
                if (idx > 0) addDivider(wCard)
                addDeletableItemRow(wCard, w, "Personal dictionary", {}, {
                    FrostPrefs.removeLearnedWord(this, w)
                    renderCurrentPage()
                })
            }
            addActionButton("Clear All Learned Words", isDanger = true) {
                FrostPrefs.clearLearnedWords(this)
                renderCurrentPage()
            }
        }
    }

    // --- 11. BACKUP & RESTORE ---
    private fun buildBackupPage() {
        tvDetailTitle.text = "Backup & Restore"
        addSectionLabel("LOCAL JSON BACKUP")
        addHintText("Export all your Frost Keys sizes, theme, snippets, clipboard history, and learned dictionary into a single portable .json file.")

        addActionButton("Export Settings Backup (.json)", isFrost = true) {
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/json"
                putExtra(Intent.EXTRA_TITLE, "FrostKeys-Backup.json")
            }
            exportBackupLauncher.launch(intent)
        }

        addActionButton("Restore from Backup (.json)") {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
            importBackupLauncher.launch(intent)
        }

        addSectionLabel("RESET")
        addActionButton("Factory Reset All Settings", isDanger = true) {
            FrostPrefs.factoryReset(this)
            FrostFontHelper.invalidateCache()
            Toast.makeText(this, "All settings reset to factory defaults", Toast.LENGTH_SHORT).show()
            renderCurrentPage()
        }
    }

    // --- UI Builder Helpers ---
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun isNotificationListenerEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        return enabled.contains(packageName)
    }

    private fun addSectionLabel(text: String) {
        val tv = TextView(this).apply {
            this.text = text
            textSize = 12f
            letterSpacing = 0.08f
            setTextColor(Color.parseColor("#6F829B"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(dp(12), dp(14), dp(8), dp(8))
            }
        }
        detailContent.addView(tv)
    }

    private fun addHintText(text: String) {
        val tv = TextView(this).apply {
            this.text = text
            textSize = 12.5f
            setTextColor(Color.parseColor("#7D7F8A"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(dp(10), dp(8), dp(10), dp(6))
            }
        }
        detailContent.addView(tv)
    }

    private fun addGroupCard(): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_settings_group)
            setPadding(dp(16), dp(6), dp(16), dp(6))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(10)
            }
        }
        detailContent.addView(card)
        return card
    }

    private fun addDivider(parent: LinearLayout) {
        val v = View(this).apply {
            setBackgroundColor(Color.parseColor("#1DFFFFFF"))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
        }
        parent.addView(v)
    }

    private fun addSwitchRow(parent: LinearLayout, label: String, initial: Boolean, onChange: (Boolean) -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(50)
            setPadding(0, dp(4), 0, dp(4))
        }
        val tv = TextView(this).apply {
            text = label
            textSize = 15.5f
            setTextColor(Color.parseColor("#FFFFFF"))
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
            setOnCheckedChangeListener { _, checked -> onChange(checked) }
        }
        row.setOnClickListener { sw.toggle() }
        row.addView(tv)
        row.addView(sw)
        parent.addView(row)
    }

    private fun addChoiceRow(parent: LinearLayout, label: String, selected: Boolean, onClick: () -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(52)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
        val tv = TextView(this).apply {
            text = label
            textSize = 15.5f
            setTextColor(if (selected) Color.parseColor("#0A84FF") else Color.parseColor("#E8E8EE"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val check = TextView(this).apply {
            text = if (selected) "✓" else ""
            textSize = 17f
            setTextColor(Color.parseColor("#0A84FF"))
        }
        row.addView(tv)
        row.addView(check)
        parent.addView(row)
    }

    private fun addInfoRow(parent: LinearLayout, label: String, value: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }
        val t1 = TextView(this).apply {
            text = label
            textSize = 13f
            setTextColor(Color.parseColor("#8A8A94"))
        }
        val t2 = TextView(this).apply {
            text = value
            textSize = 14.5f
            setTextColor(Color.parseColor("#0A84FF"))
        }
        row.addView(t1)
        row.addView(t2)
        parent.addView(row)
    }

    private fun addSliderRow(
        parent: LinearLayout,
        label: String,
        current: Int,
        min: Int,
        max: Int,
        unit: String,
        onChange: (Int) -> Unit
    ) {
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, dp(8))
        }
        val tv = TextView(this).apply {
            text = "$label: $current$unit"
            textSize = 14.5f
            setTextColor(Color.parseColor("#E8E8EE"))
        }
        val sb = SeekBar(this).apply {
            this.max = (max - min).coerceAtLeast(1)
            progress = (current - min).coerceIn(0, this.max)
            progressDrawable = getDrawable(R.drawable.ios_seekbar_progress)
            thumb = getDrawable(R.drawable.ios_seekbar_thumb)
            splitTrack = false
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, p: Int, fromUser: Boolean) {
                    val v = min + p
                    tv.text = "$label: $v$unit"
                    if (fromUser) onChange(v)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        wrap.addView(tv)
        wrap.addView(sb)
        parent.addView(wrap)
    }

    private fun addActionButton(text: String, isFrost: Boolean = false, isDanger: Boolean = false, onClick: () -> Unit) {
        val btn = Button(this).apply {
            this.text = text
            isAllCaps = false
            textSize = 14.5f
            setTextColor(
                when {
                    isDanger -> Color.parseColor("#FF453A")
                    isFrost -> Color.WHITE
                    else -> Color.WHITE
                }
            )
            setBackgroundResource(
                when {
                    isDanger -> R.drawable.bg_btn_danger
                    isFrost -> R.drawable.bg_btn_frost
                    else -> R.drawable.bg_btn_dark
                }
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(46)
            ).apply {
                topMargin = dp(8)
                bottomMargin = dp(4)
            }
            setOnClickListener { onClick() }
        }
        detailContent.addView(btn)
    }

    private fun createInputField(hintText: String): EditText {
        return EditText(this).apply {
            hint = hintText
            setHintTextColor(Color.parseColor("#6E707A"))
            setTextColor(Color.WHITE)
            textSize = 15f
            setBackgroundResource(R.drawable.bg_btn_dark)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8)
                bottomMargin = dp(8)
            }
        }
    }

    private fun addDeletableItemRow(
        parent: LinearLayout,
        title: String,
        subtitle: String,
        onTap: () -> Unit,
        onDelete: () -> Unit
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }
        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { onTap() }
        }
        val t1 = TextView(this).apply {
            text = title
            textSize = 15f
            maxLines = 1
            setTextColor(Color.WHITE)
        }
        val t2 = TextView(this).apply {
            text = subtitle
            textSize = 12.5f
            maxLines = 1
            setTextColor(Color.parseColor("#8A8A94"))
        }
        textCol.addView(t1)
        textCol.addView(t2)

        val delBtn = TextView(this).apply {
            text = "✕"
            textSize = 15f
            setTextColor(Color.parseColor("#FF453A"))
            setPadding(dp(12), dp(6), dp(6), dp(6))
            setOnClickListener { onDelete() }
        }
        row.addView(textCol)
        row.addView(delBtn)
        parent.addView(row)
    }
}
