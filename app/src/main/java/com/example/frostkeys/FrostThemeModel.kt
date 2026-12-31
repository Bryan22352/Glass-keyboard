package com.example.frostkeys

import android.content.Context
import android.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

data class KeyboardThemeSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val deckTop: Int,
    val deckBottom: Int,
    val deckRim: Int,
    val letterKey: Int,
    val modifierKey: Int,
    val accentKey: Int,
    val textColor: Int,
    val sugTextColor: Int,
    val isLight: Boolean,
    val isCustom: Boolean = false
)

data class AppThemeSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val bgTop: Int,
    val bgMid: Int,
    val bgBottom: Int,
    val glowPrimary: Int,
    val cardTop: Int,
    val cardBottom: Int,
    val cardStroke: Int,
    val heroTop: Int,
    val heroBottom: Int,
    val heroStroke: Int,
    val primaryText: Int,
    val secondaryText: Int,
    val sectionLabelText: Int,
    val dividerColor: Int,
    val accentColor: Int,
    val accentSoftText: Int,
    val chipFill: Int,
    val isLight: Boolean
)

object FrostThemeCatalog {

    // Rich built-in solid & aesthetic keyboard theme presets (default "Solid" matches 1000016343.jpg pixel-for-pixel!)
    val presetThemes: List<KeyboardThemeSpec> = listOf(
        KeyboardThemeSpec(
            id = "Solid",
            name = "Project X Matte",
            subtitle = "Default · Classic matte dark iOS charcoal (#212123 / #464648)",
            deckTop = Color.parseColor("#212123"),
            deckBottom = Color.parseColor("#272729"),
            deckRim = Color.parseColor("#3C3C40"),
            letterKey = Color.parseColor("#464648"),
            modifierKey = Color.parseColor("#454547"),
            accentKey = Color.parseColor("#0090FD"),
            textColor = Color.WHITE,
            sugTextColor = Color.parseColor("#B4B4BC"),
            isLight = false
        ),
        KeyboardThemeSpec(
            id = "Light",
            name = "iOS Light Clean",
            subtitle = "Bright silver deck, white keys & blue Enter",
            deckTop = Color.parseColor("#E3E6EC"),
            deckBottom = Color.parseColor("#DCE0E7"),
            deckRim = Color.parseColor("#F4F6FA"),
            letterKey = Color.WHITE,
            modifierKey = Color.parseColor("#C9CFD9"),
            accentKey = Color.parseColor("#0090FD"),
            textColor = Color.parseColor("#141518"),
            sugTextColor = Color.parseColor("#2A2C32"),
            isLight = true
        ),
        KeyboardThemeSpec(
            id = "Oled",
            name = "OLED Pure Black",
            subtitle = "True #000000 battery-saving AMOLED black",
            deckTop = Color.BLACK,
            deckBottom = Color.BLACK,
            deckRim = Color.parseColor("#242428"),
            letterKey = Color.parseColor("#222226"),
            modifierKey = Color.parseColor("#18181B"),
            accentKey = Color.parseColor("#0090FD"),
            textColor = Color.WHITE,
            sugTextColor = Color.parseColor("#B4B6BE"),
            isLight = false
        ),
        KeyboardThemeSpec(
            id = "Frost",
            name = "Frost Ice Blue",
            subtitle = "Arctic sapphire deck & cool glacier keys",
            deckTop = Color.parseColor("#152436"),
            deckBottom = Color.parseColor("#0E1824"),
            deckRim = Color.parseColor("#3D6A96"),
            letterKey = Color.parseColor("#294462"),
            modifierKey = Color.parseColor("#1F354D"),
            accentKey = Color.parseColor("#1EA0FF"),
            textColor = Color.WHITE,
            sugTextColor = Color.parseColor("#C0D7EE"),
            isLight = false
        ),
        KeyboardThemeSpec(
            id = "MidnightIndigo",
            name = "Midnight Indigo",
            subtitle = "Deep twilight navy with electric violet accent",
            deckTop = Color.parseColor("#121426"),
            deckBottom = Color.parseColor("#0D0F1D"),
            deckRim = Color.parseColor("#363B6B"),
            letterKey = Color.parseColor("#25294A"),
            modifierKey = Color.parseColor("#1C1F3A"),
            accentKey = Color.parseColor("#6C75FF"),
            textColor = Color.WHITE,
            sugTextColor = Color.parseColor("#BFC4E8"),
            isLight = false
        ),
        KeyboardThemeSpec(
            id = "EmeraldNight",
            name = "Emerald Forest",
            subtitle = "Deep pine charcoal with fresh mint Enter",
            deckTop = Color.parseColor("#0E1B16"),
            deckBottom = Color.parseColor("#0A1410"),
            deckRim = Color.parseColor("#264C3E"),
            letterKey = Color.parseColor("#1D342C"),
            modifierKey = Color.parseColor("#162922"),
            accentKey = Color.parseColor("#22C58B"),
            textColor = Color.WHITE,
            sugTextColor = Color.parseColor("#B5D8C9"),
            isLight = false
        ),
        KeyboardThemeSpec(
            id = "CrimsonVelvet",
            name = "Crimson Velvet",
            subtitle = "Warm espresso dark with ruby rose accent",
            deckTop = Color.parseColor("#1D1115"),
            deckBottom = Color.parseColor("#150C0F"),
            deckRim = Color.parseColor("#4D2B36"),
            letterKey = Color.parseColor("#382129"),
            modifierKey = Color.parseColor("#2C1920"),
            accentKey = Color.parseColor("#FF3B66"),
            textColor = Color.WHITE,
            sugTextColor = Color.parseColor("#DFBCC6"),
            isLight = false
        ),
        KeyboardThemeSpec(
            id = "SunsetAmber",
            name = "Warm Espresso",
            subtitle = "Cozy mocha tones with vibrant amber Enter",
            deckTop = Color.parseColor("#1D1611"),
            deckBottom = Color.parseColor("#15100C"),
            deckRim = Color.parseColor("#4F3B2B"),
            letterKey = Color.parseColor("#362A20"),
            modifierKey = Color.parseColor("#2A2018"),
            accentKey = Color.parseColor("#FF9500"),
            textColor = Color.WHITE,
            sugTextColor = Color.parseColor("#DCC8B6"),
            isLight = false
        ),
        KeyboardThemeSpec(
            id = "CyberMint",
            name = "Cyber Mint",
            subtitle = "Stealth teal dark with neon aqua Enter",
            deckTop = Color.parseColor("#0C1519"),
            deckBottom = Color.parseColor("#081014"),
            deckRim = Color.parseColor("#224954"),
            letterKey = Color.parseColor("#182B33"),
            modifierKey = Color.parseColor("#122128"),
            accentKey = Color.parseColor("#00D4B4"),
            textColor = Color.WHITE,
            sugTextColor = Color.parseColor("#B4D9DF"),
            isLight = false
        ),
        KeyboardThemeSpec(
            id = "NordicSlate",
            name = "Nordic Slate",
            subtitle = "Soft Scandinavian slate-blue & frost keys",
            deckTop = Color.parseColor("#242933"),
            deckBottom = Color.parseColor("#20252E"),
            deckRim = Color.parseColor("#434C5E"),
            letterKey = Color.parseColor("#3B4252"),
            modifierKey = Color.parseColor("#313745"),
            accentKey = Color.parseColor("#5E81AC"),
            textColor = Color.parseColor("#ECEFF4"),
            sugTextColor = Color.parseColor("#C7D0DF"),
            isLight = false
        ),
        KeyboardThemeSpec(
            id = "SakuraSoft",
            name = "Sakura Pastel",
            subtitle = "Minimal soft blush light deck & white keys",
            deckTop = Color.parseColor("#F7E6EC"),
            deckBottom = Color.parseColor("#F2DCE4"),
            deckRim = Color.WHITE,
            letterKey = Color.WHITE,
            modifierKey = Color.parseColor("#E9CCD7"),
            accentKey = Color.parseColor("#FF4F87"),
            textColor = Color.parseColor("#2B1A20"),
            sugTextColor = Color.parseColor("#6A4653"),
            isLight = true
        ),
        KeyboardThemeSpec(
            id = "CreamPaper",
            name = "Warm Sand Light",
            subtitle = "Minimal parchment light deck & clean stone keys",
            deckTop = Color.parseColor("#EAE5DC"),
            deckBottom = Color.parseColor("#E3DDD2"),
            deckRim = Color.parseColor("#F9F7F3"),
            letterKey = Color.parseColor("#FDFBF7"),
            modifierKey = Color.parseColor("#D6CFC2"),
            accentKey = Color.parseColor("#D97706"),
            textColor = Color.parseColor("#24201B"),
            sugTextColor = Color.parseColor("#5E564B"),
            isLight = true
        )
    )

    val appThemes: List<AppThemeSpec> = listOf(
        AppThemeSpec(
            id = "arctic",
            name = "Arctic Glass",
            subtitle = "Default · Deep sapphire midnight glass",
            bgTop = Color.parseColor("#0A1324"),
            bgMid = Color.parseColor("#070B14"),
            bgBottom = Color.parseColor("#04060B"),
            glowPrimary = Color.parseColor("#2E0A84FF"),
            cardTop = Color.parseColor("#E8161B26"),
            cardBottom = Color.parseColor("#EB12161F"),
            cardStroke = Color.parseColor("#26FFFFFF"),
            heroTop = Color.parseColor("#E4182336"),
            heroBottom = Color.parseColor("#EE0D1119"),
            heroStroke = Color.parseColor("#4C9AD4FF"),
            primaryText = Color.parseColor("#F4F7FB"),
            secondaryText = Color.parseColor("#8A9DB5"),
            sectionLabelText = Color.parseColor("#6F829B"),
            dividerColor = Color.parseColor("#1AFFFFFF"),
            accentColor = Color.parseColor("#0090FD"),
            accentSoftText = Color.parseColor("#98DCFF"),
            chipFill = Color.parseColor("#20FFFFFF"),
            isLight = false
        ),
        AppThemeSpec(
            id = "obsidian",
            name = "Pure Obsidian",
            subtitle = "Minimal pitch-black iOS dark mode",
            bgTop = Color.parseColor("#000000"),
            bgMid = Color.parseColor("#000000"),
            bgBottom = Color.parseColor("#000000"),
            glowPrimary = Color.parseColor("#140090FD"),
            cardTop = Color.parseColor("#1C1C1E"),
            cardBottom = Color.parseColor("#1A1A1C"),
            cardStroke = Color.parseColor("#28282C"),
            heroTop = Color.parseColor("#1E1E21"),
            heroBottom = Color.parseColor("#171719"),
            heroStroke = Color.parseColor("#343439"),
            primaryText = Color.WHITE,
            secondaryText = Color.parseColor("#8E8E93"),
            sectionLabelText = Color.parseColor("#7D7D82"),
            dividerColor = Color.parseColor("#2C2C2E"),
            accentColor = Color.parseColor("#0090FD"),
            accentSoftText = Color.parseColor("#64C0FF"),
            chipFill = Color.parseColor("#2C2C2E"),
            isLight = false
        ),
        AppThemeSpec(
            id = "ios_light",
            name = "iOS Light",
            subtitle = "Clean bright Apple Settings light UI",
            bgTop = Color.parseColor("#F2F4F8"),
            bgMid = Color.parseColor("#EEF0F5"),
            bgBottom = Color.parseColor("#E8EBF2"),
            glowPrimary = Color.parseColor("#1C0090FD"),
            cardTop = Color.WHITE,
            cardBottom = Color.WHITE,
            cardStroke = Color.parseColor("#DCE1EB"),
            heroTop = Color.WHITE,
            heroBottom = Color.parseColor("#F7F9FC"),
            heroStroke = Color.parseColor("#D4DCE8"),
            primaryText = Color.parseColor("#141518"),
            secondaryText = Color.parseColor("#686F7A"),
            sectionLabelText = Color.parseColor("#6C7380"),
            dividerColor = Color.parseColor("#E5E8EF"),
            accentColor = Color.parseColor("#007AFF"),
            accentSoftText = Color.parseColor("#007AFF"),
            chipFill = Color.parseColor("#E9EEF6"),
            isLight = true
        ),
        AppThemeSpec(
            id = "midnight_violet",
            name = "Midnight Violet",
            subtitle = "Deep plum-indigo with soft lavender accents",
            bgTop = Color.parseColor("#150E26"),
            bgMid = Color.parseColor("#0D091A"),
            bgBottom = Color.parseColor("#080510"),
            glowPrimary = Color.parseColor("#308B5CF6"),
            cardTop = Color.parseColor("#E81B162D"),
            cardBottom = Color.parseColor("#EB151124"),
            cardStroke = Color.parseColor("#32A78BFA"),
            heroTop = Color.parseColor("#E6241B3E"),
            heroBottom = Color.parseColor("#EE140F24"),
            heroStroke = Color.parseColor("#55C4B5FD"),
            primaryText = Color.parseColor("#F6F3FF"),
            secondaryText = Color.parseColor("#A59BC2"),
            sectionLabelText = Color.parseColor("#8B80AC"),
            dividerColor = Color.parseColor("#1EFFFFFF"),
            accentColor = Color.parseColor("#8B5CF6"),
            accentSoftText = Color.parseColor("#C4B5FD"),
            chipFill = Color.parseColor("#24A78BFA"),
            isLight = false
        ),
        AppThemeSpec(
            id = "emerald",
            name = "Emerald Forest",
            subtitle = "Deep pine glass with crisp mint glow",
            bgTop = Color.parseColor("#091E18"),
            bgMid = Color.parseColor("#06130F"),
            bgBottom = Color.parseColor("#040B09"),
            glowPrimary = Color.parseColor("#2E22C58B"),
            cardTop = Color.parseColor("#E811241E"),
            cardBottom = Color.parseColor("#EB0D1C17"),
            cardStroke = Color.parseColor("#3034D399"),
            heroTop = Color.parseColor("#E6142E26"),
            heroBottom = Color.parseColor("#EE0B1914"),
            heroStroke = Color.parseColor("#526EE7B7"),
            primaryText = Color.parseColor("#F0FDF8"),
            secondaryText = Color.parseColor("#8BB5A6"),
            sectionLabelText = Color.parseColor("#6D9B8B"),
            dividerColor = Color.parseColor("#1CFFFFFF"),
            accentColor = Color.parseColor("#22C58B"),
            accentSoftText = Color.parseColor("#6EE7B7"),
            chipFill = Color.parseColor("#2434D399"),
            isLight = false
        ),
        AppThemeSpec(
            id = "rose_quartz",
            name = "Rose Velvet",
            subtitle = "Warm charcoal plum with soft rose accents",
            bgTop = Color.parseColor("#210E16"),
            bgMid = Color.parseColor("#14090E"),
            bgBottom = Color.parseColor("#0B0508"),
            glowPrimary = Color.parseColor("#2EFF4F87"),
            cardTop = Color.parseColor("#E826151D"),
            cardBottom = Color.parseColor("#EB1D1016"),
            cardStroke = Color.parseColor("#30FF7AA2"),
            heroTop = Color.parseColor("#E6311924"),
            heroBottom = Color.parseColor("#EE1A0D13"),
            heroStroke = Color.parseColor("#52FF9EBC"),
            primaryText = Color.parseColor("#FFF4F7"),
            secondaryText = Color.parseColor("#BA94A2"),
            sectionLabelText = Color.parseColor("#9B7584"),
            dividerColor = Color.parseColor("#1CFFFFFF"),
            accentColor = Color.parseColor("#FF457A"),
            accentSoftText = Color.parseColor("#FF9EBC"),
            chipFill = Color.parseColor("#24FF7AA2"),
            isLight = false
        )
    )

    val swatchColors: List<Int> = listOf(
        Color.parseColor("#000000"),
        Color.parseColor("#121318"),
        Color.parseColor("#202020"),
        Color.parseColor("#2C2C30"),
        Color.parseColor("#444444"),
        Color.parseColor("#62646B"),
        Color.parseColor("#E3E6EC"),
        Color.parseColor("#FFFFFF"),
        Color.parseColor("#0090FD"),
        Color.parseColor("#0A84FF"),
        Color.parseColor("#38BDF8"),
        Color.parseColor("#5E5CE6"),
        Color.parseColor("#8B5CF6"),
        Color.parseColor("#BF5AF2"),
        Color.parseColor("#FF375F"),
        Color.parseColor("#FF4F87"),
        Color.parseColor("#FF9500"),
        Color.parseColor("#F59E0B"),
        Color.parseColor("#22C58B"),
        Color.parseColor("#00D4B4"),
        Color.parseColor("#152436"),
        Color.parseColor("#1D342C"),
        Color.parseColor("#25294A"),
        Color.parseColor("#382129")
    )

    fun resolveKeyboardThemeSpec(context: Context, effectiveThemeId: String): KeyboardThemeSpec? {
        if (effectiveThemeId.startsWith("custom:")) {
            val customId = effectiveThemeId.removePrefix("custom:")
            FrostPrefs.getCustomThemes(context).firstOrNull { it.id == customId }?.let { return it }
        }
        return presetThemes.firstOrNull { it.id == effectiveThemeId }
    }

    fun resolveAppTheme(context: Context): AppThemeSpec {
        val selectedId = FrostPrefs.getAppThemeId(context)
        if (selectedId == "match_keyboard") {
            val effKb = FrostPrefs.resolveEffectiveTheme(context)
            val kbSpec = resolveKeyboardThemeSpec(context, effKb)
            if (kbSpec != null) {
                return buildAppThemeFromKeyboard(kbSpec)
            }
            if (effKb == "BlurGlassLight") return appThemes.first { it.id == "ios_light" }
            return appThemes.first()
        }
        return appThemes.firstOrNull { it.id == selectedId } ?: appThemes.first()
    }

    private fun buildAppThemeFromKeyboard(kb: KeyboardThemeSpec): AppThemeSpec {
        return if (kb.isLight) {
            AppThemeSpec(
                id = "match_keyboard",
                name = "Match Keyboard",
                subtitle = kb.name,
                bgTop = kb.deckTop,
                bgMid = kb.deckBottom,
                bgBottom = darken(kb.deckBottom, 0.94f),
                glowPrimary = Color.argb(30, Color.red(kb.accentKey), Color.green(kb.accentKey), Color.blue(kb.accentKey)),
                cardTop = Color.WHITE,
                cardBottom = Color.WHITE,
                cardStroke = Color.argb(55, Color.red(kb.textColor), Color.green(kb.textColor), Color.blue(kb.textColor)),
                heroTop = Color.WHITE,
                heroBottom = lighten(kb.deckTop, 0.6f),
                heroStroke = Color.argb(90, Color.red(kb.accentKey), Color.green(kb.accentKey), Color.blue(kb.accentKey)),
                primaryText = kb.textColor,
                secondaryText = kb.sugTextColor,
                sectionLabelText = kb.sugTextColor,
                dividerColor = Color.argb(36, Color.red(kb.textColor), Color.green(kb.textColor), Color.blue(kb.textColor)),
                accentColor = kb.accentKey,
                accentSoftText = kb.accentKey,
                chipFill = Color.argb(34, Color.red(kb.accentKey), Color.green(kb.accentKey), Color.blue(kb.accentKey)),
                isLight = true
            )
        } else {
            val darkBg = darken(kb.deckTop, 0.52f)
            val card = lighten(kb.deckTop, 0.08f)
            AppThemeSpec(
                id = "match_keyboard",
                name = "Match Keyboard",
                subtitle = kb.name,
                bgTop = darken(kb.deckTop, 0.72f),
                bgMid = darkBg,
                bgBottom = darken(kb.deckBottom, 0.35f),
                glowPrimary = Color.argb(46, Color.red(kb.accentKey), Color.green(kb.accentKey), Color.blue(kb.accentKey)),
                cardTop = Color.argb(236, Color.red(card), Color.green(card), Color.blue(card)),
                cardBottom = Color.argb(242, Color.red(kb.deckTop), Color.green(kb.deckTop), Color.blue(kb.deckTop)),
                cardStroke = Color.argb(48, 255, 255, 255),
                heroTop = Color.argb(234, Color.red(kb.modifierKey), Color.green(kb.modifierKey), Color.blue(kb.modifierKey)),
                heroBottom = Color.argb(244, Color.red(kb.deckTop), Color.green(kb.deckTop), Color.blue(kb.deckTop)),
                heroStroke = Color.argb(110, Color.red(kb.accentKey), Color.green(kb.accentKey), Color.blue(kb.accentKey)),
                primaryText = Color.WHITE,
                secondaryText = kb.sugTextColor,
                sectionLabelText = Color.argb(175, Color.red(kb.sugTextColor), Color.green(kb.sugTextColor), Color.blue(kb.sugTextColor)),
                dividerColor = Color.argb(30, 255, 255, 255),
                accentColor = kb.accentKey,
                accentSoftText = lighten(kb.accentKey, 0.45f),
                chipFill = Color.argb(40, Color.red(kb.accentKey), Color.green(kb.accentKey), Color.blue(kb.accentKey)),
                isLight = false
            )
        }
    }

    fun isColorLight(color: Int): Boolean {
        val lum = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0
        return lum > 0.62
    }

    fun darken(color: Int, factor: Float): Int {
        return Color.argb(
            Color.alpha(color),
            (Color.red(color) * factor).toInt().coerceIn(0, 255),
            (Color.green(color) * factor).toInt().coerceIn(0, 255),
            (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        )
    }

    fun lighten(color: Int, amount: Float): Int {
        val r = (Color.red(color) + (255 - Color.red(color)) * amount).toInt().coerceIn(0, 255)
        val g = (Color.green(color) + (255 - Color.green(color)) * amount).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) + (255 - Color.blue(color)) * amount).toInt().coerceIn(0, 255)
        return Color.argb(Color.alpha(color), r, g, b)
    }

    fun colorToHex(color: Int): String = String.format("#%06X", 0xFFFFFF and color)

    fun parseHexColor(hex: String, fallback: Int): Int {
        return try {
            val clean = hex.trim().let { if (it.startsWith("#")) it else "#$it" }
            Color.parseColor(clean)
        } catch (_: Exception) {
            fallback
        }
    }

    fun serializeCustomThemes(list: List<KeyboardThemeSpec>): String {
        val arr = JSONArray()
        list.forEach { t ->
            val o = JSONObject()
            o.put("id", t.id)
            o.put("name", t.name)
            o.put("deckTop", t.deckTop)
            o.put("deckBottom", t.deckBottom)
            o.put("deckRim", t.deckRim)
            o.put("letterKey", t.letterKey)
            o.put("modifierKey", t.modifierKey)
            o.put("accentKey", t.accentKey)
            o.put("textColor", t.textColor)
            o.put("isLight", t.isLight)
            arr.put(o)
        }
        return arr.toString()
    }

    fun deserializeCustomThemes(json: String): MutableList<KeyboardThemeSpec> {
        val out = mutableListOf<KeyboardThemeSpec>()
        try {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val deckTop = o.getInt("deckTop")
                val textColor = o.getInt("textColor")
                val isLight = o.optBoolean("isLight", isColorLight(deckTop))
                out.add(
                    KeyboardThemeSpec(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        subtitle = "Custom Theme",
                        deckTop = deckTop,
                        deckBottom = o.optInt("deckBottom", deckTop),
                        deckRim = o.optInt("deckRim", lighten(deckTop, 0.16f)),
                        letterKey = o.getInt("letterKey"),
                        modifierKey = o.optInt("modifierKey", o.getInt("letterKey")),
                        accentKey = o.optInt("accentKey", Color.parseColor("#0090FD")),
                        textColor = textColor,
                        sugTextColor = Color.argb(200, Color.red(textColor), Color.green(textColor), Color.blue(textColor)),
                        isLight = isLight,
                        isCustom = true
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }
}
