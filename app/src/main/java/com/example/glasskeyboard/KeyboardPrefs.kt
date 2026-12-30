package com.example.glasskeyboard

import android.content.Context

object KeyboardPrefs {
    private const val PREF_NAME = "glass_keyboard_prefs"
    private const val KEY_POPUPS = "popups_enabled"
    private const val KEY_HAPTICS = "haptics_enabled"
    private const val KEY_SOUND = "sound_enabled"
    private const val KEY_AUTOCAP = "autocap_enabled"
    private const val KEY_BLUR_RADIUS = "blur_radius"
    private const val KEY_TINT_PERCENT = "tint_percent"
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

    fun isSoundEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_SOUND, false)
    fun setSoundEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_SOUND, enabled).apply()

    fun isAutoCapEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_AUTOCAP, true)
    fun setAutoCapEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_AUTOCAP, enabled).apply()

    fun getBlurRadius(context: Context): Int = prefs(context).getInt(KEY_BLUR_RADIUS, 90)
    fun setBlurRadius(context: Context, radius: Int) =
        prefs(context).edit().putInt(KEY_BLUR_RADIUS, radius.coerceIn(0, 140)).apply()

    fun getTintPercent(context: Context): Int = prefs(context).getInt(KEY_TINT_PERCENT, 48)
    fun setTintPercent(context: Context, percent: Int) =
        prefs(context).edit().putInt(KEY_TINT_PERCENT, percent.coerceIn(15, 85)).apply()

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
