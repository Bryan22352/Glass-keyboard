package com.example.frostkeys

import android.content.Context
import android.graphics.Color
import android.os.Build
import androidx.core.content.ContextCompat

object MaterialExpressiveHelper {

    data class ExpressivePalette(
        val deckTop: Int,
        val deckBottom: Int,
        val deckRim: Int,
        val letterKeyTop: Int,
        val letterKeyBottom: Int,
        val letterKeyShadow: Int,
        val actionKeyBg: Int,
        val actionKeyPressed: Int,
        val letterKeyPressed: Int,
        val accentBg: Int,
        val accentPressed: Int,
        val accentShadow: Int,
        val accentText: Int,
        val chipBg: Int,
        val fgText: Int,
        val mutedText: Int
    )

    fun getAccentColor(context: Context): Int {
        if (FrostPrefs.isM3ExpressiveEnabled(context) && FrostPrefs.isDynamicColorAppEnabled(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return try {
                ContextCompat.getColor(context, android.R.color.system_accent1_500)
            } catch (_: Exception) {
                Color.parseColor("#0A84FF")
            }
        }
        return Color.parseColor("#0A84FF")
    }

    fun getAccentSoftTint(context: Context): Int {
        if (FrostPrefs.isM3ExpressiveEnabled(context) && FrostPrefs.isDynamicColorAppEnabled(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return try {
                ContextCompat.getColor(context, android.R.color.system_accent1_200)
            } catch (_: Exception) {
                Color.parseColor("#6EC6FF")
            }
        }
        return Color.parseColor("#6EC6FF")
    }

    fun getAccentContainerDark(context: Context): Int {
        if (FrostPrefs.isM3ExpressiveEnabled(context) && FrostPrefs.isDynamicColorAppEnabled(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return try {
                ContextCompat.getColor(context, android.R.color.system_accent1_800)
            } catch (_: Exception) {
                Color.parseColor("#1A3652")
            }
        }
        return Color.parseColor("#1A3652")
    }

    fun getPalette(context: Context, isLight: Boolean): ExpressivePalette {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return try {
                if (isLight) {
                    val deck = ContextCompat.getColor(context, android.R.color.system_neutral1_100)
                    val deckBot = ContextCompat.getColor(context, android.R.color.system_neutral2_100)
                    val rim = ContextCompat.getColor(context, android.R.color.system_neutral1_0)
                    val action = ContextCompat.getColor(context, android.R.color.system_accent2_100)
                    val actionPress = ContextCompat.getColor(context, android.R.color.system_accent2_200)
                    val accent = ContextCompat.getColor(context, android.R.color.system_accent1_600)
                    val accentPress = ContextCompat.getColor(context, android.R.color.system_accent1_700)
                    val accentShadow = ContextCompat.getColor(context, android.R.color.system_accent1_800)
                    val chip = ContextCompat.getColor(context, android.R.color.system_accent2_50)
                    val fg = ContextCompat.getColor(context, android.R.color.system_neutral1_900)
                    val muted = ContextCompat.getColor(context, android.R.color.system_neutral2_600)
                    ExpressivePalette(
                        deckTop = deck,
                        deckBottom = deckBot,
                        deckRim = rim,
                        letterKeyTop = Color.WHITE,
                        letterKeyBottom = Color.parseColor("#FAFBFE"),
                        letterKeyShadow = Color.parseColor("#C2C7D2"),
                        actionKeyBg = action,
                        actionKeyPressed = actionPress,
                        letterKeyPressed = action,
                        accentBg = accent,
                        accentPressed = accentPress,
                        accentShadow = accentShadow,
                        accentText = Color.WHITE,
                        chipBg = chip,
                        fgText = fg,
                        mutedText = muted
                    )
                } else {
                    val deck = ContextCompat.getColor(context, android.R.color.system_neutral1_900)
                    val deckBot = Color.parseColor("#111216")
                    val rim = ContextCompat.getColor(context, android.R.color.system_accent2_700)
                    val keyFace = ContextCompat.getColor(context, android.R.color.system_neutral1_800)
                    val action = ContextCompat.getColor(context, android.R.color.system_accent2_800)
                    val actionPress = ContextCompat.getColor(context, android.R.color.system_accent2_600)
                    val accent = ContextCompat.getColor(context, android.R.color.system_accent1_200)
                    val accentPress = ContextCompat.getColor(context, android.R.color.system_accent1_300)
                    val accentShadow = ContextCompat.getColor(context, android.R.color.system_accent1_700)
                    val accentText = ContextCompat.getColor(context, android.R.color.system_accent1_900)
                    val chip = ContextCompat.getColor(context, android.R.color.system_neutral2_800)
                    val fg = ContextCompat.getColor(context, android.R.color.system_neutral1_50)
                    val muted = ContextCompat.getColor(context, android.R.color.system_neutral2_300)
                    ExpressivePalette(
                        deckTop = deck,
                        deckBottom = deckBot,
                        deckRim = rim,
                        letterKeyTop = keyFace,
                        letterKeyBottom = keyFace,
                        letterKeyShadow = Color.parseColor("#0B0C0F"),
                        actionKeyBg = action,
                        actionKeyPressed = actionPress,
                        letterKeyPressed = actionPress,
                        accentBg = accent,
                        accentPressed = accentPress,
                        accentShadow = accentShadow,
                        accentText = accentText,
                        chipBg = chip,
                        fgText = fg,
                        mutedText = muted
                    )
                }
            } catch (_: Exception) {
                fallbackPalette(isLight)
            }
        }
        return fallbackPalette(isLight)
    }

    private fun fallbackPalette(isLight: Boolean): ExpressivePalette {
        return if (isLight) {
            ExpressivePalette(
                deckTop = Color.parseColor("#ECEAF5"),
                deckBottom = Color.parseColor("#E3E0F0"),
                deckRim = Color.WHITE,
                letterKeyTop = Color.WHITE,
                letterKeyBottom = Color.WHITE,
                letterKeyShadow = Color.parseColor("#C2BED6"),
                actionKeyBg = Color.parseColor("#DCD6F4"),
                actionKeyPressed = Color.parseColor("#C7BEEA"),
                letterKeyPressed = Color.parseColor("#E2DDF6"),
                accentBg = Color.parseColor("#5B4BDF"),
                accentPressed = Color.parseColor("#4738C4"),
                accentShadow = Color.parseColor("#2E228F"),
                accentText = Color.WHITE,
                chipBg = Color.parseColor("#F5F3FC"),
                fgText = Color.parseColor("#181624"),
                mutedText = Color.parseColor("#5D5875")
            )
        } else {
            ExpressivePalette(
                deckTop = Color.parseColor("#1B1926"),
                deckBottom = Color.parseColor("#13111C"),
                deckRim = Color.parseColor("#463F66"),
                letterKeyTop = Color.parseColor("#2E2B3E"),
                letterKeyBottom = Color.parseColor("#2A2738"),
                letterKeyShadow = Color.parseColor("#0D0B14"),
                actionKeyBg = Color.parseColor("#3D3659"),
                actionKeyPressed = Color.parseColor("#534A78"),
                letterKeyPressed = Color.parseColor("#4A4369"),
                accentBg = Color.parseColor("#C9BFFF"),
                accentPressed = Color.parseColor("#B0A2FA"),
                accentShadow = Color.parseColor("#392E70"),
                accentText = Color.parseColor("#211654"),
                chipBg = Color.parseColor("#2B283A"),
                fgText = Color.parseColor("#F4F2FA"),
                mutedText = Color.parseColor("#B7B2CC")
            )
        }
    }
}
