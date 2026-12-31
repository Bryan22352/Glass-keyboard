package com.example.frostkeys

import android.content.Context
import android.content.res.Configuration
import org.json.JSONArray
import org.json.JSONObject

object FrostPrefs {
    private const val PREF_NAME = "frost_keys_prefs"

    // Languages
    private const val KEY_ACTIVE_LANGS = "active_languages"
    private const val KEY_CURRENT_LANG = "current_language"

    // Layout & Input
    private const val KEY_LAYOUT_STYLE = "layout_style" // iOS (default), Cupertino (video), Compact, NumberRow
    private const val KEY_NUMBER_ROW = "show_number_row"
    private const val KEY_COMMA_PERIOD = "show_comma_period"
    private const val KEY_DOUBLE_SPACE_PERIOD = "double_space_period"
    private const val KEY_SPACE_CURSOR = "space_cursor_swipe"
    private const val KEY_SMART_FIELD_ADAPT = "smart_field_adapt"
    private const val KEY_ACCESSORY_TOOLBAR = "accessory_toolbar_enabled"
    private const val KEY_EMOJI_ON_ROW4 = "emoji_key_on_row4"

    // Layout Editor (Resize Everything)
    private const val KEY_HEIGHT_DP = "key_height_dp"
    private const val KEY_RADIUS_DP = "key_radius_dp"
    private const val KEY_GAP_H_HALF_DP = "key_gap_h_half_dp"
    private const val KEY_ROW_GAP_V_DP = "row_gap_v_dp"
    private const val KEY_FONT_SP = "key_font_sp"
    private const val KEY_SUG_HEIGHT_DP = "sug_height_dp"
    private const val KEY_BOTTOM_HEIGHT_DP = "bottom_height_dp"
    private const val KEY_KB_ROUNDED_ENABLED = "kb_rounded_corners_enabled"
    private const val KEY_KB_CORNER_RADIUS_DP = "kb_corner_radius_dp"
    private const val KEY_KB_BOTTOM_ROUNDED_ENABLED = "kb_bottom_rounded_enabled"
    private const val KEY_KB_BOTTOM_CORNER_RADIUS_DP = "kb_bottom_corner_radius_dp"
    private const val KEY_IOS27_GLASS_SHEEN = "ios27_glass_sheen_enabled"
    private const val KEY_BLUE_ENTER_ALWAYS = "blue_enter_always_enabled"
    private const val KEY_APP_THEME_ID = "companion_app_theme_id"
    private const val KEY_CUSTOM_THEMES_JSON = "custom_keyboard_themes_json"

    // Multi-Animation Engine preferences
    private const val KEY_ANIM_MASTER = "anim_master_enabled"
    private const val KEY_ANIM_KEY_PRESS = "anim_key_press_style"       // off, ios_crisp, liquid_bounce, glass_glow, ripple_lift
    private const val KEY_ANIM_KEY_POPUP = "anim_key_popup_style"       // instant, ios_scale, liquid_spring, fade_glide
    private const val KEY_ANIM_SUGGESTIONS = "anim_suggestions_style"   // off, ios_slide, liquid_morph, horizontal_glide, soft_fade
    private const val KEY_ANIM_DRAWERS = "anim_drawers_style"           // off, ios_smooth, liquid_spring, zoom_fade
    private const val KEY_ANIM_PILLS = "anim_pills_style"               // off, spring_pop, drop_in, liquid_fade
    private const val KEY_ANIM_SPEED_PCT = "anim_speed_pct"
    private const val KEY_ANIM_KP_ENABLED = "anim_key_press_enabled"
    private const val KEY_ANIM_POP_ENABLED = "anim_key_popup_enabled"
    private const val KEY_ANIM_SUG_ENABLED = "anim_sug_enabled"
    private const val KEY_ANIM_DRW_ENABLED = "anim_drawer_enabled"
    private const val KEY_ANIM_PILL_ENABLED = "anim_pill_enabled"
    private const val KEY_ANIM_MODE_TRANS = "anim_mode_trans_enabled"
    private const val KEY_SUG_BAR_ENABLED = "sug_bar_visible_enabled"
    private const val KEY_BOTTOM_BAR_ENABLED = "bottom_utility_bar_enabled"

    // Typing & Writing + OTP
    private const val KEY_POPUPS = "popups_enabled"
    private const val KEY_AUTOCAP = "autocap_enabled"
    private const val KEY_PREDICTIONS = "predictions_enabled"
    private const val KEY_LEARN_WORDS = "learn_words_enabled"
    private const val KEY_AUTO_HIDE_SUG_BAR = "auto_hide_sug_bar"
    private const val KEY_LONG_PRESS_NUMS = "long_press_top_numbers"
    private const val KEY_SHOW_SUB_HINTS = "show_sub_key_hints"
    private const val KEY_SMART_PUNCT_SPACE = "smart_punct_space"
    private const val KEY_OTP_ENABLED = "otp_pill_enabled"
    private const val KEY_OTP_AUTO_DISMISS = "otp_auto_dismiss"
    private const val KEY_LATEST_OTP = "latest_otp_code"
    private const val KEY_LATEST_OTP_TS = "latest_otp_timestamp"

    // Appearance, Light Mode, Blur & iOS Emojis
    private const val KEY_THEME_MODE = "theme_mode" // Solid, Light, Auto, BlurGlass, BlurGlassLight, Oled, Frost
    private const val KEY_BLUR_RADIUS = "blur_radius"
    private const val KEY_BLUR_ENGINE_MODE = "blur_engine_mode" // auto, in_window, system
    private const val KEY_TINT_PERCENT = "tint_percent"
    private const val KEY_LAST_BLUR_STATUS = "last_blur_status"
    private const val KEY_DARK_KEY_TINT = "dark_key_tint_enabled"
    private const val KEY_KEY_TINT_OPACITY = "key_tint_opacity_pct"
    private const val KEY_KEY_BORDER_RIM = "key_border_rim_enabled"
    private const val KEY_WALLPAPER_ENABLED = "custom_wallpaper_enabled"
    private const val KEY_WALLPAPER_PATH = "custom_wallpaper_path"
    private const val KEY_WALLPAPER_DIM = "custom_wallpaper_dim_pct"
    private const val KEY_WALLPAPER_BLUR = "custom_wallpaper_blur"
    private const val KEY_IOS_EMOJI_ENABLED = "ios_emoji_enabled"
    private const val KEY_CUSTOM_EMOJI_FONT = "custom_emoji_font_path"
    private const val KEY_FONT_STYLE = "ui_font_style"
    private const val KEY_CUSTOM_UI_FONT = "custom_ui_font_path"
    private const val KEY_BOLD_TEXT = "bold_text_enabled"
    private const val KEY_FONT_WEIGHT = "key_font_weight"

    // Sound & Vibration
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_SOUND_PACK = "sound_pack"
    private const val KEY_CUSTOM_SOUND_PATH = "custom_sound_path"
    private const val KEY_CUSTOM_DELETE_SOUND_PATH = "custom_delete_sound_path"
    private const val KEY_CUSTOM_MOD_SOUND_PATH = "custom_mod_sound_path"
    private const val KEY_SOUND_VOL = "sound_volume"
    private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
    private const val KEY_VIB_MS = "vibration_ms"

    // Tools: Voice, Clipboard, Snippets
    private const val KEY_VOICE_SHOW_MIC = "voice_show_mic"
    private const val KEY_VOICE_DIRECT = "voice_direct_mode"
    private const val KEY_CLIP_PILL_ENABLED = "clip_pill_enabled"
    private const val KEY_DISMISSED_CLIP = "dismissed_clip_text"
    private const val KEY_CLIP_HISTORY = "clip_history_json"
    private const val KEY_SNIPPETS_JSON = "snippets_json"
    private const val KEY_SNIPPETS_AUTO_EXPAND = "snippets_auto_expand"

    // Dictionary & Emoji
    private const val KEY_RECENT_EMOJIS = "recent_emojis"
    private const val KEY_LEARNED_WORDS = "learned_words"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    // --- Languages ---
    fun getActiveLanguages(context: Context): MutableList<String> {
        val raw = prefs(context).getString(KEY_ACTIVE_LANGS, "EN") ?: "EN"
        val list = raw.split(",").filter { it.isNotBlank() }.toMutableList()
        if (list.isEmpty()) list.add("EN")
        return list
    }

    fun setActiveLanguages(context: Context, langs: List<String>) {
        val safe = if (langs.isEmpty()) listOf("EN") else langs.distinct()
        prefs(context).edit().putString(KEY_ACTIVE_LANGS, safe.joinToString(",")).apply()
        if (getCurrentLanguage(context) !in safe) {
            setCurrentLanguage(context, safe.first())
        }
    }

    fun getCurrentLanguage(context: Context): String {
        val active = getActiveLanguages(context)
        val cur = prefs(context).getString(KEY_CURRENT_LANG, active.first()) ?: active.first()
        return if (cur in active) cur else active.first()
    }

    fun getCurrentLanguageFullName(context: Context): String = when (getCurrentLanguage(context)) {
        "HI" -> "हिन्दी"
        "ES" -> "Español"
        "FR" -> "Français"
        "DE" -> "Deutsch"
        else -> "English (US)"
    }

    fun setCurrentLanguage(context: Context, lang: String) =
        prefs(context).edit().putString(KEY_CURRENT_LANG, lang).apply()

    fun cycleLanguage(context: Context): String {
        val active = getActiveLanguages(context)
        if (active.size <= 1) return active.first()
        val idx = active.indexOf(getCurrentLanguage(context))
        val next = active[(idx + 1) % active.size]
        setCurrentLanguage(context, next)
        return next
    }

    // --- Layout & Input ("iOSPro" matches 1000015952.jpg with sub-key hints + period key + plush squircle keys!) ---
    fun getLayoutStyle(context: Context): String = prefs(context).getString(KEY_LAYOUT_STYLE, "iOS") ?: "iOS"

    fun isIosProLayout(context: Context): Boolean = getLayoutStyle(context) == "iOSPro"

    fun isCupertinoVideoLayout(context: Context): Boolean = getLayoutStyle(context) == "Cupertino"

    fun getLayoutDisplayLabel(context: Context): String = when (getLayoutStyle(context)) {
        "iOSPro" -> "iOS Pro"
        "Cupertino" -> "Cupertino"
        "Compact" -> "Compact"
        "NumberRow" -> "Number Row"
        else -> "iOS"
    }

    fun setLayoutStyle(context: Context, style: String) {
        prefs(context).edit().putString(KEY_LAYOUT_STYLE, style).apply()
        when (style) {
            "iOSPro" -> {
                setShowNumberRow(context, false)
                setShowCommaPeriod(context, false)
                setShowSubHintsEnabled(context, true)
                setKeyHeightDp(context, 45)
                setKeyRadiusDp(context, 11)
                setKeyGapHDp(context, 2.5f)
                setRowGapVDp(context, 9)
                setKeyFontSp(context, 22)
            }
            "iOS" -> {
                setShowNumberRow(context, false)
                setShowCommaPeriod(context, false)
                setShowSubHintsEnabled(context, false)
                setKeyHeightDp(context, 42)
                setKeyRadiusDp(context, 7)
                setKeyGapHDp(context, 2.5f)
                setRowGapVDp(context, 9)
                setKeyFontSp(context, 21)
            }
            "Cupertino" -> {
                setShowNumberRow(context, false)
                setShowCommaPeriod(context, false)
                setShowSubHintsEnabled(context, false)
                setKeyHeightDp(context, 44)
                setKeyRadiusDp(context, 11)
                setKeyGapHDp(context, 2.5f)
                setRowGapVDp(context, 10)
                setKeyFontSp(context, 22)
            }
            "Compact" -> {
                setShowNumberRow(context, false)
                setShowCommaPeriod(context, false)
                setKeyHeightDp(context, 38)
                setKeyRadiusDp(context, 6)
                setKeyGapHDp(context, 3.0f)
                setRowGapVDp(context, 8)
                setKeyFontSp(context, 20)
            }
            "NumberRow" -> {
                setShowNumberRow(context, true)
                setShowCommaPeriod(context, true)
                setShowSubHintsEnabled(context, false)
                setKeyHeightDp(context, 40)
                setKeyRadiusDp(context, 7)
                setKeyGapHDp(context, 2.5f)
                setRowGapVDp(context, 8)
                setKeyFontSp(context, 20)
            }
        }
    }

    fun isShowNumberRow(context: Context): Boolean = prefs(context).getBoolean(KEY_NUMBER_ROW, false)
    fun setShowNumberRow(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_NUMBER_ROW, v).apply()

    fun isShowCommaPeriod(context: Context): Boolean = prefs(context).getBoolean(KEY_COMMA_PERIOD, false)
    fun setShowCommaPeriod(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_COMMA_PERIOD, v).apply()

    fun isDoubleSpacePeriod(context: Context): Boolean = prefs(context).getBoolean(KEY_DOUBLE_SPACE_PERIOD, true)
    fun setDoubleSpacePeriod(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_DOUBLE_SPACE_PERIOD, v).apply()

    fun isSpaceCursorSwipe(context: Context): Boolean = prefs(context).getBoolean(KEY_SPACE_CURSOR, true)
    fun setSpaceCursorSwipe(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_SPACE_CURSOR, v).apply()

    fun isSmartFieldAdaptEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_SMART_FIELD_ADAPT, true)
    fun setSmartFieldAdaptEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_SMART_FIELD_ADAPT, v).apply()

    fun isAccessoryToolbarEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ACCESSORY_TOOLBAR, false)
    fun setAccessoryToolbarEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_ACCESSORY_TOOLBAR, v).apply()

    fun isEmojiKeyOnRow4Enabled(context: Context): Boolean = prefs(context).getBoolean(KEY_EMOJI_ON_ROW4, false)
    fun setEmojiKeyOnRow4Enabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_EMOJI_ON_ROW4, v).apply()

    // --- Layout Editor (Resize Everything) ---
    fun getKeyHeightDp(context: Context): Int = prefs(context).getInt(KEY_HEIGHT_DP, 42).coerceIn(32, 58)
    fun setKeyHeightDp(context: Context, dp: Int) = prefs(context).edit().putInt(KEY_HEIGHT_DP, dp.coerceIn(32, 58)).apply()

    fun getKeyRadiusDp(context: Context): Int = prefs(context).getInt(KEY_RADIUS_DP, 7).coerceIn(2, 16)
    fun setKeyRadiusDp(context: Context, dp: Int) = prefs(context).edit().putInt(KEY_RADIUS_DP, dp.coerceIn(2, 16)).apply()

    fun getKeyGapHDp(context: Context): Float = prefs(context).getInt(KEY_GAP_H_HALF_DP, 5).coerceIn(2, 12) / 2f
    fun setKeyGapHDp(context: Context, dp: Float) = prefs(context).edit().putInt(KEY_GAP_H_HALF_DP, (dp * 2f).toInt().coerceIn(2, 12)).apply()

    fun getRowGapVDp(context: Context): Int = prefs(context).getInt(KEY_ROW_GAP_V_DP, 9).coerceIn(4, 16)
    fun setRowGapVDp(context: Context, dp: Int) = prefs(context).edit().putInt(KEY_ROW_GAP_V_DP, dp.coerceIn(4, 16)).apply()

    fun getKeyFontSp(context: Context): Int = prefs(context).getInt(KEY_FONT_SP, 21).coerceIn(15, 27)
    fun setKeyFontSp(context: Context, sp: Int) = prefs(context).edit().putInt(KEY_FONT_SP, sp.coerceIn(15, 27)).apply()

    fun getSugHeightDp(context: Context): Int = prefs(context).getInt(KEY_SUG_HEIGHT_DP, 38).coerceIn(28, 54)
    fun setSugHeightDp(context: Context, dp: Int) = prefs(context).edit().putInt(KEY_SUG_HEIGHT_DP, dp.coerceIn(28, 54)).apply()

    fun getBottomHeightDp(context: Context): Int = prefs(context).getInt(KEY_BOTTOM_HEIGHT_DP, 36).coerceIn(24, 58)
    fun setBottomHeightDp(context: Context, dp: Int) = prefs(context).edit().putInt(KEY_BOTTOM_HEIGHT_DP, dp.coerceIn(24, 58)).apply()

    fun isKbRoundedEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_KB_ROUNDED_ENABLED, true)
    fun setKbRoundedEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_KB_ROUNDED_ENABLED, v).apply()

    fun getKbCornerRadiusDp(context: Context): Int = prefs(context).getInt(KEY_KB_CORNER_RADIUS_DP, 20).coerceIn(0, 36)
    fun setKbCornerRadiusDp(context: Context, dp: Int) = prefs(context).edit().putInt(KEY_KB_CORNER_RADIUS_DP, dp.coerceIn(0, 36)).apply()

    fun getEffectiveKbCornerRadiusDp(context: Context): Int =
        if (isKbRoundedEnabled(context)) getKbCornerRadiusDp(context) else 0

    fun isKbBottomRoundedEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_KB_BOTTOM_ROUNDED_ENABLED, false)
    fun setKbBottomRoundedEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_KB_BOTTOM_ROUNDED_ENABLED, v).apply()

    fun getKbBottomCornerRadiusDp(context: Context): Int = prefs(context).getInt(KEY_KB_BOTTOM_CORNER_RADIUS_DP, 28).coerceIn(0, 36)
    fun setKbBottomCornerRadiusDp(context: Context, dp: Int) = prefs(context).edit().putInt(KEY_KB_BOTTOM_CORNER_RADIUS_DP, dp.coerceIn(0, 36)).apply()

    fun getEffectiveKbBottomCornerRadiusDp(context: Context): Int =
        if (isKbBottomRoundedEnabled(context)) getKbBottomCornerRadiusDp(context) else 0

    fun isIos27GlassSheenEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_IOS27_GLASS_SHEEN, true)
    fun setIos27GlassSheenEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_IOS27_GLASS_SHEEN, v).apply()

    // --- Animations & Motion ---
    fun isAnimationsMasterEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ANIM_MASTER, true)
    fun setAnimationsMasterEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_ANIM_MASTER, v).apply()

    fun getKeyPressAnim(context: Context): String = prefs(context).getString(KEY_ANIM_KEY_PRESS, "ios_crisp") ?: "ios_crisp"
    fun setKeyPressAnim(context: Context, style: String) = prefs(context).edit().putString(KEY_ANIM_KEY_PRESS, style).apply()

    fun getKeyPopupAnim(context: Context): String = prefs(context).getString(KEY_ANIM_KEY_POPUP, "ios_scale") ?: "ios_scale"
    fun setKeyPopupAnim(context: Context, style: String) = prefs(context).edit().putString(KEY_ANIM_KEY_POPUP, style).apply()

    fun getSuggestionsAnim(context: Context): String = prefs(context).getString(KEY_ANIM_SUGGESTIONS, "ios_slide") ?: "ios_slide"
    fun setSuggestionsAnim(context: Context, style: String) = prefs(context).edit().putString(KEY_ANIM_SUGGESTIONS, style).apply()

    fun getDrawersAnim(context: Context): String = prefs(context).getString(KEY_ANIM_DRAWERS, "ios_smooth") ?: "ios_smooth"
    fun setDrawersAnim(context: Context, style: String) = prefs(context).edit().putString(KEY_ANIM_DRAWERS, style).apply()

    fun getPillsAnim(context: Context): String = prefs(context).getString(KEY_ANIM_PILLS, "spring_pop") ?: "spring_pop"
    fun setPillsAnim(context: Context, style: String) = prefs(context).edit().putString(KEY_ANIM_PILLS, style).apply()

    fun getAnimSpeedPct(context: Context): Int = prefs(context).getInt(KEY_ANIM_SPEED_PCT, 100).coerceIn(50, 180)
    fun setAnimSpeedPct(context: Context, pct: Int) = prefs(context).edit().putInt(KEY_ANIM_SPEED_PCT, pct.coerceIn(50, 180)).apply()

    fun isKeyPressAnimEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ANIM_KP_ENABLED, true)
    fun setKeyPressAnimEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_ANIM_KP_ENABLED, v).apply()

    fun isKeyPopupAnimEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ANIM_POP_ENABLED, true)
    fun setKeyPopupAnimEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_ANIM_POP_ENABLED, v).apply()

    fun isSugAnimEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ANIM_SUG_ENABLED, true)
    fun setSugAnimEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_ANIM_SUG_ENABLED, v).apply()

    fun isDrawerAnimEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ANIM_DRW_ENABLED, true)
    fun setDrawerAnimEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_ANIM_DRW_ENABLED, v).apply()

    fun isPillAnimEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ANIM_PILL_ENABLED, true)
    fun setPillAnimEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_ANIM_PILL_ENABLED, v).apply()

    fun isModeTransAnimEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ANIM_MODE_TRANS, true)
    fun setModeTransAnimEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_ANIM_MODE_TRANS, v).apply()

    fun isSugBarVisibleEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_SUG_BAR_ENABLED, true)
    fun setSugBarVisibleEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_SUG_BAR_ENABLED, v).apply()

    fun isBottomUtilityBarEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_BOTTOM_BAR_ENABLED, true)
    fun setBottomUtilityBarEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_BOTTOM_BAR_ENABLED, v).apply()

    fun getAnimationSummaryLabel(context: Context): String {
        if (!isAnimationsMasterEnabled(context)) return "Off"
        return when (getKeyPressAnim(context)) {
            "liquid_bounce" -> "Spring Bounce"
            "glass_glow" -> "Soft Glow"
            "ripple_lift" -> "Ripple Lift"
            "off" -> "Minimal"
            else -> "Apple Fluid"
        }
    }

    fun resetSizesToDefault(context: Context) {
        prefs(context).edit()
            .putInt(KEY_HEIGHT_DP, 42)
            .putInt(KEY_RADIUS_DP, 7)
            .putInt(KEY_GAP_H_HALF_DP, 5)
            .putInt(KEY_ROW_GAP_V_DP, 9)
            .putInt(KEY_FONT_SP, 21)
            .putInt(KEY_SUG_HEIGHT_DP, 38)
            .putInt(KEY_BOTTOM_HEIGHT_DP, 36)
            .putBoolean(KEY_KB_ROUNDED_ENABLED, true)
            .putInt(KEY_KB_CORNER_RADIUS_DP, 20)
            .putBoolean(KEY_KB_BOTTOM_ROUNDED_ENABLED, false)
            .putInt(KEY_KB_BOTTOM_CORNER_RADIUS_DP, 22)
            .putInt(KEY_FONT_WEIGHT, 400)
            .apply()
    }

    // --- Typing, Writing & OTP ---
    fun isPopupsEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_POPUPS, true)
    fun setPopupsEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_POPUPS, v).apply()

    fun isAutoCapEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_AUTOCAP, true)
    fun setAutoCapEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_AUTOCAP, v).apply()

    fun isPredictionsEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_PREDICTIONS, true)
    fun setPredictionsEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_PREDICTIONS, v).apply()

    fun isLearnWordsEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_LEARN_WORDS, true)
    fun setLearnWordsEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_LEARN_WORDS, v).apply()

    fun isAutoHideSugBarEnabled(context: Context): Boolean = false
    fun setAutoHideSugBarEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_AUTO_HIDE_SUG_BAR, v).apply()

    fun isLongPressNumbersEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_LONG_PRESS_NUMS, true)
    fun setLongPressNumbersEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_LONG_PRESS_NUMS, v).apply()

    fun isShowSubHintsEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_SHOW_SUB_HINTS, false)
    fun setShowSubHintsEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_SHOW_SUB_HINTS, v).apply()

    fun isSmartPunctSpaceEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_SMART_PUNCT_SPACE, true)
    fun setSmartPunctSpaceEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_SMART_PUNCT_SPACE, v).apply()

    fun isOtpEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_OTP_ENABLED, true)
    fun setOtpEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_OTP_ENABLED, v).apply()

    fun isOtpAutoDismiss(context: Context): Boolean = prefs(context).getBoolean(KEY_OTP_AUTO_DISMISS, true)
    fun setOtpAutoDismiss(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_OTP_AUTO_DISMISS, v).apply()

    fun saveIncomingOtp(context: Context, code: String) {
        prefs(context).edit()
            .putString(KEY_LATEST_OTP, code.trim())
            .putLong(KEY_LATEST_OTP_TS, System.currentTimeMillis())
            .apply()
    }

    fun getActiveOtp(context: Context): String? {
        if (!isOtpEnabled(context)) return null
        val code = prefs(context).getString(KEY_LATEST_OTP, "") ?: ""
        val ts = prefs(context).getLong(KEY_LATEST_OTP_TS, 0L)
        if (code.isBlank()) return null
        if (System.currentTimeMillis() - ts > 5 * 60 * 1000L) {
            clearActiveOtp(context)
            return null
        }
        return code
    }

    fun clearActiveOtp(context: Context) {
        prefs(context).edit().remove(KEY_LATEST_OTP).remove(KEY_LATEST_OTP_TS).apply()
    }

    // --- Appearance & Light Mode ---
    fun getThemeMode(context: Context): String = prefs(context).getString(KEY_THEME_MODE, "BlurGlass") ?: "BlurGlass"
    fun setThemeMode(context: Context, mode: String) = prefs(context).edit().putString(KEY_THEME_MODE, mode).apply()

    fun resolveEffectiveTheme(context: Context): String {
        val raw = getThemeMode(context)
        if (raw == "Auto") {
            val nightFlags = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            return if (nightFlags == Configuration.UI_MODE_NIGHT_YES) "Solid" else "Light"
        }
        return raw
    }

    fun isLightTheme(context: Context): Boolean {
        val eff = resolveEffectiveTheme(context)
        if (eff == "Light" || eff == "BlurGlassLight") return true
        return FrostThemeCatalog.resolveKeyboardThemeSpec(context, eff)?.isLight == true
    }

    fun isTransparencyEnabled(context: Context): Boolean {
        val eff = resolveEffectiveTheme(context)
        return eff == "BlurGlass" || eff == "BlurGlassLight"
    }

    fun getThemeDisplayLabel(context: Context): String {
        val mode = getThemeMode(context)
        return when (mode) {
            "Auto" -> "Auto (System)"
            "BlurGlass" -> "iOS 27 Blur"
            "BlurGlassLight" -> "iOS 27 Light Blur"
            else -> FrostThemeCatalog.resolveKeyboardThemeSpec(context, mode)?.name ?: "Project X Matte"
        }
    }

    // --- Blue Enter Button, App UI Themes & Custom Theme Maker ---
    fun isBlueEnterAlwaysEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_BLUE_ENTER_ALWAYS, false)
    fun setBlueEnterAlwaysEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_BLUE_ENTER_ALWAYS, v).apply()

    fun getAppThemeId(context: Context): String = prefs(context).getString(KEY_APP_THEME_ID, "obsidian") ?: "obsidian"
    fun setAppThemeId(context: Context, id: String) = prefs(context).edit().putString(KEY_APP_THEME_ID, id).apply()

    fun getAppThemeDisplayLabel(context: Context): String {
        val id = getAppThemeId(context)
        if (id == "match_keyboard") return "Match Keyboard"
        return FrostThemeCatalog.appThemes.firstOrNull { it.id == id }?.name ?: "Pure Obsidian"
    }

    fun getCustomThemes(context: Context): MutableList<KeyboardThemeSpec> {
        val raw = prefs(context).getString(KEY_CUSTOM_THEMES_JSON, "[]") ?: "[]"
        return FrostThemeCatalog.deserializeCustomThemes(raw)
    }

    fun saveCustomTheme(context: Context, theme: KeyboardThemeSpec) {
        val list = getCustomThemes(context)
        val idx = list.indexOfFirst { it.id == theme.id }
        if (idx >= 0) list[idx] = theme else list.add(0, theme)
        prefs(context).edit().putString(KEY_CUSTOM_THEMES_JSON, FrostThemeCatalog.serializeCustomThemes(list)).apply()
    }

    fun deleteCustomTheme(context: Context, customId: String) {
        val list = getCustomThemes(context)
        list.removeAll { it.id == customId }
        prefs(context).edit().putString(KEY_CUSTOM_THEMES_JSON, FrostThemeCatalog.serializeCustomThemes(list)).apply()
        if (getThemeMode(context) == "custom:$customId") {
            setThemeMode(context, "Solid")
        }
    }

    fun getBlurRadius(context: Context): Int = prefs(context).getInt(KEY_BLUR_RADIUS, 54).coerceIn(8, 120)
    fun setBlurRadius(context: Context, r: Int) = prefs(context).edit().putInt(KEY_BLUR_RADIUS, r.coerceIn(8, 120)).apply()

    fun getTintPercent(context: Context): Int = prefs(context).getInt(KEY_TINT_PERCENT, 56).coerceIn(20, 92)
    fun setTintPercent(context: Context, p: Int) = prefs(context).edit().putInt(KEY_TINT_PERCENT, p.coerceIn(20, 92)).apply()

    fun getLastBlurStatus(context: Context): String =
        prefs(context).getString(KEY_LAST_BLUR_STATUS, "Solid Matte Mode") ?: ""
    fun setLastBlurStatus(context: Context, s: String) = prefs(context).edit().putString(KEY_LAST_BLUR_STATUS, s).apply()

    fun getBlurEngineMode(context: Context): String = prefs(context).getString(KEY_BLUR_ENGINE_MODE, "auto") ?: "auto"
    fun setBlurEngineMode(context: Context, mode: String) = prefs(context).edit().putString(KEY_BLUR_ENGINE_MODE, mode).apply()

    // --- Key Tint & Custom Wallpaper ---
    fun isDarkKeyTintEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_DARK_KEY_TINT, true)
    fun setDarkKeyTintEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_DARK_KEY_TINT, v).apply()

    fun getKeyTintOpacity(context: Context): Int = prefs(context).getInt(KEY_KEY_TINT_OPACITY, 78).coerceIn(35, 100)
    fun setKeyTintOpacity(context: Context, pct: Int) = prefs(context).edit().putInt(KEY_KEY_TINT_OPACITY, pct.coerceIn(35, 100)).apply()

    fun isKeyBorderRimEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_KEY_BORDER_RIM, true)
    fun setKeyBorderRimEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_KEY_BORDER_RIM, v).apply()

    fun isWallpaperEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_WALLPAPER_ENABLED, false)
    fun setWallpaperEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_WALLPAPER_ENABLED, v).apply()

    fun getWallpaperPath(context: Context): String = prefs(context).getString(KEY_WALLPAPER_PATH, "") ?: ""
    fun setWallpaperPath(context: Context, path: String) = prefs(context).edit().putString(KEY_WALLPAPER_PATH, path).apply()

    fun getWallpaperDim(context: Context): Int = prefs(context).getInt(KEY_WALLPAPER_DIM, 40).coerceIn(0, 85)
    fun setWallpaperDim(context: Context, pct: Int) = prefs(context).edit().putInt(KEY_WALLPAPER_DIM, pct.coerceIn(0, 85)).apply()

    fun getWallpaperBlur(context: Context): Int = prefs(context).getInt(KEY_WALLPAPER_BLUR, 6).coerceIn(0, 25)
    fun setWallpaperBlur(context: Context, r: Int) = prefs(context).edit().putInt(KEY_WALLPAPER_BLUR, r.coerceIn(0, 25)).apply()

    fun isIosEmojiEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_IOS_EMOJI_ENABLED, true)
    fun setIosEmojiEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_IOS_EMOJI_ENABLED, v).apply()

    fun getCustomEmojiFontPath(context: Context): String = prefs(context).getString(KEY_CUSTOM_EMOJI_FONT, "") ?: ""
    fun setCustomEmojiFontPath(context: Context, path: String) = prefs(context).edit().putString(KEY_CUSTOM_EMOJI_FONT, path).apply()

    fun getFontStyle(context: Context): String = prefs(context).getString(KEY_FONT_STYLE, "ios") ?: "ios"
    fun setFontStyle(context: Context, style: String) {
        prefs(context).edit().putString(KEY_FONT_STYLE, style).apply()
        FrostFontHelper.invalidateCache()
    }

    fun getCustomUiFontPath(context: Context): String = prefs(context).getString(KEY_CUSTOM_UI_FONT, "") ?: ""
    fun setCustomUiFontPath(context: Context, path: String) {
        prefs(context).edit().putString(KEY_CUSTOM_UI_FONT, path).apply()
        FrostFontHelper.invalidateCache()
    }

    fun isBoldTextEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_BOLD_TEXT, false)
    fun setBoldTextEnabled(context: Context, v: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_BOLD_TEXT, v)
            .putInt(KEY_FONT_WEIGHT, if (v) 700 else 400)
            .apply()
        FrostFontHelper.invalidateCache()
    }

    fun getKeyFontWeight(context: Context): Int {
        val fallback = if (isBoldTextEnabled(context)) 700 else 400
        return prefs(context).getInt(KEY_FONT_WEIGHT, fallback).coerceIn(200, 800)
    }

    fun setKeyFontWeight(context: Context, weight: Int) {
        val clamped = weight.coerceIn(200, 800)
        prefs(context).edit().putInt(KEY_FONT_WEIGHT, clamped).apply()
        FrostFontHelper.invalidateCache()
    }

    // --- Sound & Vibration ---
    fun isSoundEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_SOUND_ENABLED, true)
    fun setSoundEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_SOUND_ENABLED, v).apply()

    fun getSoundPack(context: Context): String = prefs(context).getString(KEY_SOUND_PACK, "ios") ?: "ios"
    fun setSoundPack(context: Context, pack: String) = prefs(context).edit().putString(KEY_SOUND_PACK, pack).apply()

    fun getSoundPackLabel(context: Context): String = when (getSoundPack(context)) {
        "soft" -> "Soft Tactile"
        "mech" -> "Creamy Thock"
        "custom" -> "Custom Audio"
        else -> "iOS Crisp"
    }

    fun getCustomSoundPath(context: Context): String = prefs(context).getString(KEY_CUSTOM_SOUND_PATH, "") ?: ""
    fun setCustomSoundPath(context: Context, path: String) = prefs(context).edit().putString(KEY_CUSTOM_SOUND_PATH, path).apply()

    fun getCustomDeleteSoundPath(context: Context): String = prefs(context).getString(KEY_CUSTOM_DELETE_SOUND_PATH, "") ?: ""
    fun setCustomDeleteSoundPath(context: Context, path: String) = prefs(context).edit().putString(KEY_CUSTOM_DELETE_SOUND_PATH, path).apply()

    fun getCustomModSoundPath(context: Context): String = prefs(context).getString(KEY_CUSTOM_MOD_SOUND_PATH, "") ?: ""
    fun setCustomModSoundPath(context: Context, path: String) = prefs(context).edit().putString(KEY_CUSTOM_MOD_SOUND_PATH, path).apply()

    fun getSoundVolume(context: Context): Int = prefs(context).getInt(KEY_SOUND_VOL, 28).coerceIn(5, 100)
    fun setSoundVolume(context: Context, vol: Int) = prefs(context).edit().putInt(KEY_SOUND_VOL, vol.coerceIn(5, 100)).apply()

    fun isHapticsEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_HAPTICS_ENABLED, true)
    fun setHapticsEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_HAPTICS_ENABLED, v).apply()

    fun getVibrationMs(context: Context): Int = prefs(context).getInt(KEY_VIB_MS, 10).coerceIn(4, 35)
    fun setVibrationMs(context: Context, ms: Int) = prefs(context).edit().putInt(KEY_VIB_MS, ms.coerceIn(4, 35)).apply()

    // --- Tools: Voice, Clipboard, Snippets ---
    fun isVoiceMicVisible(context: Context): Boolean = prefs(context).getBoolean(KEY_VOICE_SHOW_MIC, true)
    fun setVoiceMicVisible(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_VOICE_SHOW_MIC, v).apply()

    fun isVoiceDirectMode(context: Context): Boolean = prefs(context).getBoolean(KEY_VOICE_DIRECT, true)
    fun setVoiceDirectMode(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_VOICE_DIRECT, v).apply()

    fun isClipPillEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_CLIP_PILL_ENABLED, true)
    fun setClipPillEnabled(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_CLIP_PILL_ENABLED, v).apply()

    fun clipSignature(clip: String): String {
        if (clip.isEmpty()) return ""
        return "${clip.length}:${clip.hashCode()}:${clip.take(32)}"
    }

    fun isClipDismissed(context: Context, clip: String): Boolean {
        val saved = prefs(context).getString(KEY_DISMISSED_CLIP, "") ?: ""
        if (saved.isEmpty()) return false
        return saved == clipSignature(clip) || saved == clip
    }

    fun setDismissedClip(context: Context, clip: String) {
        val sig = if (clip.isEmpty()) "" else clipSignature(clip)
        prefs(context).edit().putString(KEY_DISMISSED_CLIP, sig).apply()
    }

    fun getClipHistory(context: Context): MutableList<String> {
        val raw = prefs(context).getString(KEY_CLIP_HISTORY, "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            MutableList(arr.length()) { i -> arr.getString(i) }
        } catch (_: Exception) {
            mutableListOf()
        }
    }

    fun addClipHistory(context: Context, text: String) {
        val clean = text.trim().take(4000)
        if (clean.isEmpty()) return
        val list = getClipHistory(context)
        list.remove(clean)
        list.add(0, clean)
        val trimmed = list.take(25)
        val arr = JSONArray()
        trimmed.forEach { arr.put(it) }
        prefs(context).edit().putString(KEY_CLIP_HISTORY, arr.toString()).apply()
    }

    fun removeClipHistoryItem(context: Context, text: String) {
        val list = getClipHistory(context)
        list.remove(text)
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs(context).edit().putString(KEY_CLIP_HISTORY, arr.toString()).apply()
    }

    fun clearClipHistory(context: Context) {
        prefs(context).edit().putString(KEY_CLIP_HISTORY, "[]").apply()
    }

    fun getSnippets(context: Context): LinkedHashMap<String, String> {
        val raw = prefs(context).getString(KEY_SNIPPETS_JSON, null)
        if (raw == null) {
            val defaults = linkedMapOf(
                "omw" to "On my way!",
                "ty" to "Thank you so much!",
                "brb" to "Be right back!"
            )
            saveSnippets(context, defaults)
            return defaults
        }
        val map = LinkedHashMap<String, String>()
        try {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.getString(k)
            }
        } catch (_: Exception) {
        }
        return map
    }

    fun saveSnippets(context: Context, map: Map<String, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs(context).edit().putString(KEY_SNIPPETS_JSON, obj.toString()).apply()
    }

    fun isSnippetsAutoExpand(context: Context): Boolean = prefs(context).getBoolean(KEY_SNIPPETS_AUTO_EXPAND, true)
    fun setSnippetsAutoExpand(context: Context, v: Boolean) = prefs(context).edit().putBoolean(KEY_SNIPPETS_AUTO_EXPAND, v).apply()

    // --- Dictionary & Emoji ---
    fun getRecentEmojis(context: Context): MutableList<String> {
        val raw = prefs(context).getString(KEY_RECENT_EMOJIS, "") ?: ""
        if (raw.isBlank()) {
            return mutableListOf("😀", "💌", "✨", "😜", "👀", "😂", "❤️", "😍", "🔥", "😭", "🙏", "👍", "🌈", "👋", "😊", "🥰")
        }
        return raw.split("|").filter { it.isNotBlank() }.toMutableList()
    }

    fun addRecentEmoji(context: Context, emoji: String) {
        val list = getRecentEmojis(context)
        list.remove(emoji)
        list.add(0, emoji)
        prefs(context).edit().putString(KEY_RECENT_EMOJIS, list.take(32).joinToString("|")).apply()
    }

    fun getLearnedWords(context: Context): MutableSet<String> {
        val raw = prefs(context).getString(KEY_LEARNED_WORDS, "") ?: ""
        if (raw.isBlank()) return mutableSetOf()
        return raw.split("|").filter { it.length >= 2 }.toMutableSet()
    }

    fun learnWord(context: Context, word: String) {
        if (!isLearnWordsEnabled(context)) return
        val clean = word.trim()
        if (clean.length < 2 || clean.length > 24) return
        if (!clean.all { it.isLetter() || it == '\'' }) return
        val words = getLearnedWords(context)
        if (words.add(clean)) {
            prefs(context).edit().putString(KEY_LEARNED_WORDS, words.toList().takeLast(300).joinToString("|")).apply()
        }
    }

    fun removeLearnedWord(context: Context, word: String) {
        val words = getLearnedWords(context)
        words.remove(word)
        prefs(context).edit().putString(KEY_LEARNED_WORDS, words.joinToString("|")).apply()
    }

    fun clearLearnedWords(context: Context) {
        prefs(context).edit().remove(KEY_LEARNED_WORDS).apply()
    }

    fun exportBackupJson(context: Context): String {
        val all = prefs(context).all
        val root = JSONObject()
        val data = JSONObject()
        all.forEach { (k, v) ->
            if (k != KEY_LATEST_OTP && k != KEY_LATEST_OTP_TS && k != KEY_CUSTOM_SOUND_PATH && k != KEY_CUSTOM_EMOJI_FONT && k != KEY_CUSTOM_UI_FONT && k != KEY_CUSTOM_DELETE_SOUND_PATH && k != KEY_CUSTOM_MOD_SOUND_PATH && k != KEY_WALLPAPER_PATH) {
                val entry = JSONObject()
                when (v) {
                    is Boolean -> { entry.put("t", "b"); entry.put("v", v) }
                    is Int -> { entry.put("t", "i"); entry.put("v", v) }
                    is Long -> { entry.put("t", "l"); entry.put("v", v) }
                    is String -> { entry.put("t", "s"); entry.put("v", v) }
                }
                if (entry.has("t")) data.put(k, entry)
            }
        }
        root.put("app", "ProjectXNext")
        root.put("version", 27)
        root.put("data", data)
        return root.toString(2)
    }

    fun importBackupJson(context: Context, jsonStr: String): Boolean {
        return try {
            val root = JSONObject(jsonStr)
            val data = root.getJSONObject("data")
            val editor = prefs(context).edit()
            val keys = data.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val entry = data.getJSONObject(k)
                when (entry.getString("t")) {
                    "b" -> editor.putBoolean(k, entry.getBoolean("v"))
                    "i" -> editor.putInt(k, entry.getInt("v"))
                    "l" -> editor.putLong(k, entry.getLong("v"))
                    "s" -> editor.putString(k, entry.getString("v"))
                }
            }
            editor.apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun factoryReset(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
