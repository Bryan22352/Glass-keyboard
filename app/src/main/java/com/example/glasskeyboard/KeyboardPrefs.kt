package com.example.glasskeyboard

import android.content.Context

object KeyboardPrefs {
    private const val PREF_NAME = "glass_keyboard_prefs"
    private const val KEY_POPUPS = "popups_enabled"
    private const val KEY_HAPTICS = "haptics_enabled"
    private const val KEY_SOUND = "sound_enabled"
    private const val KEY_SOUND_VOL = "sound_volume"
    private const val KEY_VIB_MS = "vibration_ms"
    private const val KEY_AUTOCAP = "autocap_enabled"

    // Transparency / One UI 8 blur
    private const val KEY_TRANSPARENCY = "transparency_enabled"
    private const val KEY_BLUR_RADIUS = "blur_radius"
    private const val KEY_TINT_PERCENT = "tint_percent"
    private const val KEY_LAST_BLUR_STATUS = "last_blur_status"

    // Resize Everything controls
    private const val KEY_HEIGHT_DP = "key_height_dp"
    private const val KEY_RADIUS_DP = "key_radius_dp"
    private const val KEY_GAP_H_HALF_DP = "key_gap_h_half_dp" // stored as 2x dp (e.g. 6 = 3.0dp)
    private const val KEY_ROW_GAP_V_DP = "row_gap_v_dp"
    private const val KEY_FONT_SP = "key_font_sp"
    private const val KEY_SUG_HEIGHT_DP = "sug_height_dp"
    private const val KEY_BOTTOM_HEIGHT_DP = "bottom_height_dp"

    // Clipboard & dictionary
    private const val KEY_DISMISSED_CLIP = "dismissed_clip_text"
    private const val KEY_RECENT_EMOJIS = "recent_emojis"
    private const val KEY_LEARNED_WORDS = "learned_words"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isPopupsEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_POPUPS, true)
    fun setPopupsEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_POPUPS, enabled).apply()

    fun isHapticsEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_HAPTICS, true)
    fun setHapticsEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_HAPTICS, enabled).apply()

    fun isSoundEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_SOUND, true)
    fun setSoundEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_SOUND, enabled).apply()

    fun getSoundVolume(context: Context): Int = prefs(context).getInt(KEY_SOUND_VOL, 80).coerceIn(10, 100)
    fun setSoundVolume(context: Context, vol: Int) =
        prefs(context).edit().putInt(KEY_SOUND_VOL, vol.coerceIn(10, 100)).apply()

    fun getVibrationMs(context: Context): Int = prefs(context).getInt(KEY_VIB_MS, 12).coerceIn(5, 35)
    fun setVibrationMs(context: Context, ms: Int) =
        prefs(context).edit().putInt(KEY_VIB_MS, ms.coerceIn(5, 35)).apply()

    fun isAutoCapEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_AUTOCAP, true)
    fun setAutoCapEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_AUTOCAP, enabled).apply()

    // Transparency & Blur
    fun isTransparencyEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_TRANSPARENCY, false)
    fun setTransparencyEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_TRANSPARENCY, enabled).apply()

    fun getBlurRadius(context: Context): Int = prefs(context).getInt(KEY_BLUR_RADIUS, 120).coerceIn(20, 200)
    fun setBlurRadius(context: Context, radius: Int) =
        prefs(context).edit().putInt(KEY_BLUR_RADIUS, radius.coerceIn(20, 200)).apply()

    fun getTintPercent(context: Context): Int = prefs(context).getInt(KEY_TINT_PERCENT, 55).coerceIn(25, 92)
    fun setTintPercent(context: Context, percent: Int) =
        prefs(context).edit().putInt(KEY_TINT_PERCENT, percent.coerceIn(25, 92)).apply()

    fun getLastBlurStatus(context: Context): String =
        prefs(context).getString(KEY_LAST_BLUR_STATUS, "Open keyboard once to detect blur engine") ?: ""
    fun setLastBlurStatus(context: Context, status: String) =
        prefs(context).edit().putString(KEY_LAST_BLUR_STATUS, status).apply()

    // Sizing
    fun getKeyHeightDp(context: Context): Int = prefs(context).getInt(KEY_HEIGHT_DP, 42).coerceIn(32, 58)
    fun setKeyHeightDp(context: Context, dp: Int) =
        prefs(context).edit().putInt(KEY_HEIGHT_DP, dp.coerceIn(32, 58)).apply()

    fun getKeyRadiusDp(context: Context): Int = prefs(context).getInt(KEY_RADIUS_DP, 7).coerceIn(2, 14)
    fun setKeyRadiusDp(context: Context, dp: Int) =
        prefs(context).edit().putInt(KEY_RADIUS_DP, dp.coerceIn(2, 14)).apply()

    fun getKeyGapHDp(context: Context): Float = prefs(context).getInt(KEY_GAP_H_HALF_DP, 6).coerceIn(2, 12) / 2f
    fun setKeyGapHDp(context: Context, dp: Float) =
        prefs(context).edit().putInt(KEY_GAP_H_HALF_DP, (dp * 2f).toInt().coerceIn(2, 12)).apply()

    fun getRowGapVDp(context: Context): Int = prefs(context).getInt(KEY_ROW_GAP_V_DP, 9).coerceIn(4, 14)
    fun setRowGapVDp(context: Context, dp: Int) =
        prefs(context).edit().putInt(KEY_ROW_GAP_V_DP, dp.coerceIn(4, 14)).apply()

    fun getKeyFontSp(context: Context): Int = prefs(context).getInt(KEY_FONT_SP, 21).coerceIn(15, 27)
    fun setKeyFontSp(context: Context, sp: Int) =
        prefs(context).edit().putInt(KEY_FONT_SP, sp.coerceIn(15, 27)).apply()

    fun getSugHeightDp(context: Context): Int = prefs(context).getInt(KEY_SUG_HEIGHT_DP, 38).coerceIn(28, 48)
    fun setSugHeightDp(context: Context, dp: Int) =
        prefs(context).edit().putInt(KEY_SUG_HEIGHT_DP, dp.coerceIn(28, 48)).apply()

    fun getBottomHeightDp(context: Context): Int = prefs(context).getInt(KEY_BOTTOM_HEIGHT_DP, 36).coerceIn(24, 54)
    fun setBottomHeightDp(context: Context, dp: Int) =
        prefs(context).edit().putInt(KEY_BOTTOM_HEIGHT_DP, dp.coerceIn(24, 54)).apply()

    fun resetSizesToDefault(context: Context) {
        prefs(context).edit()
            .putInt(KEY_HEIGHT_DP, 42)
            .putInt(KEY_RADIUS_DP, 7)
            .putInt(KEY_GAP_H_HALF_DP, 6)
            .putInt(KEY_ROW_GAP_V_DP, 9)
            .putInt(KEY_FONT_SP, 21)
            .putInt(KEY_SUG_HEIGHT_DP, 38)
            .putInt(KEY_BOTTOM_HEIGHT_DP, 36)
            .apply()
    }

    fun getDismissedClip(context: Context): String = prefs(context).getString(KEY_DISMISSED_CLIP, "") ?: ""
    fun setDismissedClip(context: Context, clip: String) =
        prefs(context).edit().putString(KEY_DISMISSED_CLIP, clip).apply()

    fun getRecentEmojis(context: Context): MutableList<String> {
        val raw = prefs(context).getString(KEY_RECENT_EMOJIS, "") ?: ""
        if (raw.isBlank()) {
            return mutableListOf("😂", "❤️", "😍", "🔥", "😭", "🙏", "👍", "✨", "😊", "🥰", "🤣", "😎", "🎉", "💯", "🙌", "🤔")
        }
        return raw.split("|").filter { it.isNotBlank() }.toMutableList()
    }

    fun addRecentEmoji(context: Context, emoji: String) {
        val list = getRecentEmojis(context)
        list.remove(emoji)
        list.add(0, emoji)
        val trimmed = list.take(32)
        prefs(context).edit().putString(KEY_RECENT_EMOJIS, trimmed.joinToString("|")).apply()
    }

    fun getLearnedWords(context: Context): MutableSet<String> {
        val raw = prefs(context).getString(KEY_LEARNED_WORDS, "") ?: ""
        if (raw.isBlank()) return mutableSetOf()
        return raw.split("|").filter { it.length >= 2 }.toMutableSet()
    }

    fun learnWord(context: Context, word: String) {
        val clean = word.trim()
        if (clean.length < 2 || clean.length > 24) return
        if (!clean.all { it.isLetter() || it == '\'' }) return
        val words = getLearnedWords(context)
        if (words.add(clean)) {
            val capped = words.toList().takeLast(300)
            prefs(context).edit().putString(KEY_LEARNED_WORDS, capped.joinToString("|")).apply()
        }
    }
}
