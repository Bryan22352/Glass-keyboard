package com.example.frostkeys

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import java.io.File

object FrostFontHelper {

    private var regularTf: Typeface? = null
    private var mediumTf: Typeface? = null
    private var boldTf: Typeface? = null
    private var cachedKey: String = ""

    private var cachedKeyWeightTf: Typeface? = null
    private var cachedKeyWeightSig: String = ""

    fun invalidateCache() {
        cachedKey = ""
        cachedKeyWeightSig = ""
        cachedKeyWeightTf = null
    }

    private fun ensureLoaded(context: Context) {
        val style = FrostPrefs.getFontStyle(context)
        val customPath = FrostPrefs.getCustomUiFontPath(context)
        val key = "$style|$customPath"
        if (key == cachedKey && regularTf != null) return
        cachedKey = key

        if (style == "custom" && customPath.isNotBlank()) {
            val f = File(customPath)
            if (f.exists()) {
                try {
                    val base = Typeface.createFromFile(f)
                    regularTf = base
                    mediumTf = Typeface.create(base, Typeface.NORMAL)
                    boldTf = Typeface.create(base, Typeface.BOLD)
                    return
                } catch (_: Exception) {
                }
            }
        }

        if (style == "ios") {
            try {
                val assetFiles = context.assets.list("fonts")?.toSet() ?: emptySet()
                val reg = if ("ios_regular.ttf" in assetFiles) {
                    Typeface.createFromAsset(context.assets, "fonts/ios_regular.ttf")
                } else if ("ios_variable.ttf" in assetFiles) {
                    Typeface.Builder(context.assets, "fonts/ios_variable.ttf")
                        .setFontVariationSettings("'wght' 400")
                        .build()
                } else null
                val med = if ("ios_medium.ttf" in assetFiles) {
                    Typeface.createFromAsset(context.assets, "fonts/ios_medium.ttf")
                } else if ("ios_variable.ttf" in assetFiles) {
                    Typeface.Builder(context.assets, "fonts/ios_variable.ttf")
                        .setFontVariationSettings("'wght' 500")
                        .build()
                } else reg
                val bld = if ("ios_bold.ttf" in assetFiles) {
                    Typeface.createFromAsset(context.assets, "fonts/ios_bold.ttf")
                } else if ("ios_variable.ttf" in assetFiles) {
                    Typeface.Builder(context.assets, "fonts/ios_variable.ttf")
                        .setFontVariationSettings("'wght' 700")
                        .build()
                } else reg?.let { Typeface.create(it, Typeface.BOLD) }

                if (reg != null) {
                    regularTf = reg
                    mediumTf = med ?: reg
                    boldTf = bld ?: Typeface.create(reg, Typeface.BOLD)
                    return
                }
            } catch (_: Exception) {
            }
        }

        regularTf = Typeface.create("sans-serif", Typeface.NORMAL)
        mediumTf = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        boldTf = Typeface.create("sans-serif", Typeface.BOLD)
    }

    /**
     * Returns a Typeface tuned to the exact Key Letter Thickness slider value (200 ExtraLight .. 800 ExtraBold).
     * Uses InterVariable.ttf (continuous wght axis on API 26+) when available, with 6 static Inter weight files
     * and Android API 28+ Typeface.create(base, weight, false) fallback so every slider step is visibly distinct.
     */
    fun getKeyTypeface(context: Context): Typeface {
        val style = FrostPrefs.getFontStyle(context)
        val customPath = FrostPrefs.getCustomUiFontPath(context)
        val weight = FrostPrefs.getKeyFontWeight(context).coerceIn(200, 800)
        val sig = "$style|$customPath|$weight"
        val existing = cachedKeyWeightTf
        if (sig == cachedKeyWeightSig && existing != null) return existing

        ensureLoaded(context)
        val built: Typeface = buildWeightedTypeface(context, style, customPath, weight)
        cachedKeyWeightSig = sig
        cachedKeyWeightTf = built
        return built
    }

    private fun buildWeightedTypeface(context: Context, style: String, customPath: String, weight: Int): Typeface {
        if (style == "custom" && customPath.isNotBlank()) {
            val f = File(customPath)
            if (f.exists()) {
                try {
                    val varTf = Typeface.Builder(f)
                        .setFontVariationSettings("'wght' $weight")
                        .build()
                    if (varTf != null) {
                        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            Typeface.create(varTf, weight, false)
                        } else {
                            varTf
                        }
                    }
                } catch (_: Exception) {
                }
                val base = regularTf ?: Typeface.SANS_SERIF
                return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    Typeface.create(base, weight, false)
                } else {
                    if (weight >= 600) Typeface.create(base, Typeface.BOLD) else base
                }
            }
        }

        if (style == "ios") {
            try {
                val assetFiles = context.assets.list("fonts")?.toSet() ?: emptySet()
                // Priority 1: True continuous variable font (every 25-unit slider step renders natively!)
                if ("ios_variable.ttf" in assetFiles) {
                    val varTf = Typeface.Builder(context.assets, "fonts/ios_variable.ttf")
                        .setFontVariationSettings("'wght' $weight")
                        .build()
                    if (varTf != null) return varTf
                }
                // Priority 2: Closest bundled static Inter weight file
                val staticFile = when {
                    weight <= 340 && "ios_light.ttf" in assetFiles -> "fonts/ios_light.ttf"
                    weight <= 440 && "ios_regular.ttf" in assetFiles -> "fonts/ios_regular.ttf"
                    weight <= 540 && "ios_medium.ttf" in assetFiles -> "fonts/ios_medium.ttf"
                    weight <= 640 && "ios_semibold.ttf" in assetFiles -> "fonts/ios_semibold.ttf"
                    weight <= 740 && "ios_bold.ttf" in assetFiles -> "fonts/ios_bold.ttf"
                    "ios_extrabold.ttf" in assetFiles -> "fonts/ios_extrabold.ttf"
                    "ios_bold.ttf" in assetFiles -> "fonts/ios_bold.ttf"
                    else -> null
                }
                if (staticFile != null) {
                    val baseStatic = Typeface.createFromAsset(context.assets, staticFile)
                    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        Typeface.create(baseStatic, weight, false)
                    } else {
                        baseStatic
                    }
                }
            } catch (_: Exception) {
            }
        }

        // System font weight support (Android 9+ supports continuous weights 200..800 natively!)
        val sysBase = Typeface.SANS_SERIF
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(sysBase, weight, false)
        } else {
            when {
                weight >= 650 -> Typeface.create("sans-serif", Typeface.BOLD)
                weight >= 500 -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
                weight <= 325 -> Typeface.create("sans-serif-light", Typeface.NORMAL)
                else -> Typeface.create("sans-serif", Typeface.NORMAL)
            }
        }
    }

    fun getRegular(context: Context): Typeface {
        ensureLoaded(context)
        return if (FrostPrefs.isBoldTextEnabled(context)) {
            boldTf ?: Typeface.DEFAULT_BOLD
        } else {
            regularTf ?: Typeface.SANS_SERIF
        }
    }

    fun getMedium(context: Context): Typeface {
        ensureLoaded(context)
        return if (FrostPrefs.isBoldTextEnabled(context)) {
            boldTf ?: Typeface.DEFAULT_BOLD
        } else {
            mediumTf ?: regularTf ?: Typeface.SANS_SERIF
        }
    }

    fun getBold(context: Context): Typeface {
        ensureLoaded(context)
        return boldTf ?: Typeface.DEFAULT_BOLD
    }

    fun hasBundledIosFont(context: Context): Boolean {
        return try {
            val list = context.assets.list("fonts")?.toSet() ?: emptySet()
            "ios_regular.ttf" in list || "ios_variable.ttf" in list
        } catch (_: Exception) {
            false
        }
    }

    fun weightLabel(weight: Int): String = when {
        weight <= 250 -> "ExtraLight"
        weight <= 340 -> "Light"
        weight <= 440 -> "Regular"
        weight <= 540 -> "Medium"
        weight <= 640 -> "SemiBold"
        weight <= 740 -> "Bold"
        else -> "ExtraBold"
    }

    fun applyToHierarchy(view: View, context: Context) {
        val reg = getRegular(context)
        val bld = getBold(context)
        val forceBold = FrostPrefs.isBoldTextEnabled(context)
        applyRecursive(view, reg, bld, forceBold)
    }

    private fun applyRecursive(view: View, reg: Typeface, bld: Typeface, forceBold: Boolean) {
        if (view is TextView) {
            val isAlreadyBold = view.typeface?.isBold == true
            view.typeface = if (forceBold || isAlreadyBold) bld else reg
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                applyRecursive(view.getChildAt(i), reg, bld, forceBold)
            }
        }
    }
}
