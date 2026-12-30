package com.example.frostkeys

import android.content.Context
import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import java.io.File

object FrostFontHelper {

    private var regularTf: Typeface? = null
    private var mediumTf: Typeface? = null
    private var boldTf: Typeface? = null
    private var cachedKey: String = ""

    fun invalidateCache() {
        cachedKey = ""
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
                } else null
                val med = if ("ios_medium.ttf" in assetFiles) {
                    Typeface.createFromAsset(context.assets, "fonts/ios_medium.ttf")
                } else reg
                val bld = if ("ios_bold.ttf" in assetFiles) {
                    Typeface.createFromAsset(context.assets, "fonts/ios_bold.ttf")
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

        // Clean system sans-serif fallback
        regularTf = Typeface.create("sans-serif", Typeface.NORMAL)
        mediumTf = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        boldTf = Typeface.create("sans-serif", Typeface.BOLD)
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
            context.assets.list("fonts")?.contains("ios_regular.ttf") == true
        } catch (_: Exception) {
            false
        }
    }

    /** Recursively applies the active iOS font & Bold Text option to an entire Activity layout tree. */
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
