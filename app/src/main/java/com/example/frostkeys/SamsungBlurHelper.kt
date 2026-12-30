package com.example.frostkeys

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowManager
import org.lsposed.hiddenapibypass.HiddenApiBypass

object SamsungBlurHelper {

    private var exemptionsDone = false

    private fun ensureHiddenApiExemption() {
        if (exemptionsDone) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                HiddenApiBypass.addHiddenApiExemptions(
                    "Landroid/view/SemBlurInfo",
                    "Landroid/view/View"
                )
            } catch (_: Throwable) {
            }
        }
        exemptionsDone = true
    }

    fun clearAllBlur(win: Window?, targetView: View) {
        ensureHiddenApiExemption()
        clearSemBlur(targetView)
        if (win != null) {
            win.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    win.setBackgroundBlurRadius(0)
                    win.attributes = win.attributes.apply { blurBehindRadius = 0 }
                } catch (_: Throwable) {
                }
            }
            win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
    }

    fun clearViewBlur(targetView: View) {
        ensureHiddenApiExemption()
        clearSemBlur(targetView)
    }

    private fun clearSemBlur(targetView: View) {
        try {
            val semBlurInfoClass = Class.forName("android.view.SemBlurInfo")
            val method = View::class.java.getMethod("semSetBlurInfo", semBlurInfoClass)
            method.invoke(targetView, null)
        } catch (_: Throwable) {
        }
    }

    /**
     * Soft top-only specular glass edge (matches Pic 2: subtle +14 luma sheen along the curved top rim,
     * fading cleanly to 100% transparent below, with NO harsh chalky side borders).
     */
    private fun buildSoftTopGlassRim(context: Context, topCornerPx: Float, isLight: Boolean): Drawable {
        val d = context.resources.displayMetrics.density
        val strokeH = (1f * d).toInt().coerceAtLeast(1)
        val innerR = if (topCornerPx <= 0f) 0f else (topCornerPx - strokeH).coerceAtLeast(0f)

        val outerHighlight = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                if (isLight) Color.argb(120, 255, 255, 255) else Color.argb(46, 255, 255, 255),
                if (isLight) Color.argb(24, 255, 255, 255) else Color.argb(10, 255, 255, 255),
                Color.TRANSPARENT
            )
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(topCornerPx, topCornerPx, topCornerPx, topCornerPx, 0f, 0f, 0f, 0f)
        }

        // Mask the interior 1dp below the top rim so ONLY a whisper-thin top lip glints
        val innerCut = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(innerR, innerR, innerR, innerR, 0f, 0f, 0f, 0f)
            setColor(Color.TRANSPARENT)
        }

        // Use a single ultra-soft top gradient overlay without heavy stroke around left/right edges
        return LayerDrawable(arrayOf(outerHighlight, innerCut)).apply {
            setLayerInset(0, 0, 0, 0, 0)
            setLayerInset(1, 0, strokeH, 0, 0)
        }
    }

    /**
     * Applies pure neutral Gaussian blur + clean smoked tint (NO One UI milky color-curve gamma lift!).
     * Matches Pic 2: rich, deep, silky smoked glass where the wallpaper's true tones shine cleanly through.
     */
    fun applyGlassBlur(
        context: Context,
        win: Window?,
        targetView: View,
        blurRadius: Int,
        tintPercent: Int,
        topCornerPx: Float,
        isLight: Boolean = false
    ): String {
        ensureHiddenApiExemption()

        val smoothRadius = blurRadius.coerceIn(12, 160)
        val tintAlpha = if (isLight) {
            ((tintPercent / 100f) * 210f).toInt().coerceIn(24, 195)
        } else {
            ((tintPercent / 100f) * 235f).toInt().coerceIn(16, 215)
        }
        val tintColor = if (isLight) {
            Color.argb(tintAlpha, 238, 241, 247)
        } else {
            // Pure deep neutral obsidian smoke — keeps wallpaper colors rich & deep without washing out!
            Color.argb(tintAlpha, 12, 14, 19)
        }

        val topRimOverlay = buildSoftTopGlassRim(context, topCornerPx, isLight)

        // Tier 1: Samsung One UI native SemBlurInfo (pure radius + neutral tint, ZERO milky curve preset!)
        if (tryApplySamsungSemBlur(targetView, smoothRadius, tintColor, topCornerPx)) {
            if (win != null) {
                win.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    try {
                        win.setBackgroundBlurRadius(0)
                        win.attributes = win.attributes.apply { blurBehindRadius = 0 }
                    } catch (_: Throwable) {
                    }
                }
                win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            }
            targetView.background = topRimOverlay
            return if (isLight) {
                "Active: One UI Light Glass Blur (radius $smoothRadius)"
            } else {
                "Active: One UI Smoked Glass Blur (radius $smoothRadius)"
            }
        }

        // Tier 2: Standard Android 12+ Cross-Window Blur
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        val crossWindowSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            wm?.isCrossWindowBlurEnabled == true

        if (crossWindowSupported && win != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            clearSemBlur(targetView)
            val loc = IntArray(2)
            targetView.getLocationInWindow(loc)
            val topOffset = loc[1].coerceAtLeast(0)

            val glassShape = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadii = floatArrayOf(topCornerPx, topCornerPx, topCornerPx, topCornerPx, 0f, 0f, 0f, 0f)
                setColor(tintColor)
            }
            val positioned = InsetDrawable(glassShape, 0, topOffset, 0, 0)
            win.setBackgroundDrawable(positioned)
            win.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            win.setBackgroundBlurRadius(smoothRadius.coerceIn(12, 130))
            try {
                win.attributes = win.attributes.apply {
                    blurBehindRadius = (smoothRadius * 0.6f).toInt().coerceIn(10, 90)
                }
            } catch (_: Throwable) {
            }
            targetView.background = topRimOverlay
            return if (isLight) {
                "Active: Android Light Glass Blur (radius $smoothRadius)"
            } else {
                "Active: Android Smoked Glass Blur (radius $smoothRadius)"
            }
        }

        // Tier 3: Clean translucent smoked glass tint fallback
        clearAllBlur(win, targetView)
        val safeAlpha = if (isLight) {
            ((tintPercent.coerceIn(45, 80) / 100f) * 235f).toInt().coerceIn(150, 224)
        } else {
            ((tintPercent.coerceIn(50, 85) / 100f) * 240f).toInt().coerceIn(155, 232)
        }
        val fallbackColors = if (isLight) {
            intArrayOf(
                Color.argb(safeAlpha, 236, 239, 246),
                Color.argb((safeAlpha + 8).coerceAtMost(236), 224, 228, 236)
            )
        } else {
            intArrayOf(
                Color.argb(safeAlpha, 22, 25, 31),
                Color.argb((safeAlpha + 10).coerceAtMost(238), 16, 18, 23)
            )
        }
        val fallbackBg = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, fallbackColors).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(topCornerPx, topCornerPx, topCornerPx, topCornerPx, 0f, 0f, 0f, 0f)
        }
        targetView.background = fallbackBg
        return if (isLight) "Light Frosted Tint (System blur off)" else "Smoked Frosted Tint (System blur off)"
    }

    fun applyFloatingPillBlur(
        context: Context,
        pillView: View,
        blurRadius: Int,
        tintPercent: Int,
        cornerPx: Float,
        isLight: Boolean
    ) {
        ensureHiddenApiExemption()
        val d = context.resources.displayMetrics.density
        val smoothRadius = blurRadius.coerceIn(12, 160)
        val tintAlpha = if (isLight) {
            ((tintPercent / 100f) * 205f).toInt().coerceIn(36, 190)
        } else {
            ((tintPercent / 100f) * 230f).toInt().coerceIn(32, 210)
        }
        val tintColor = if (isLight) {
            Color.argb(tintAlpha, 240, 243, 248)
        } else {
            Color.argb(tintAlpha, 14, 16, 21)
        }
        val strokeColor = if (isLight) Color.argb(120, 255, 255, 255) else Color.argb(40, 255, 255, 255)

        val applied = tryApplyUniformSemBlur(pillView, smoothRadius, tintColor, cornerPx)
        if (applied) {
            pillView.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = cornerPx
                setColor(Color.TRANSPARENT)
                setStroke((0.8f * d).toInt().coerceAtLeast(1), strokeColor)
            }
        } else {
            clearSemBlur(pillView)
            val safeAlpha = ((tintPercent.coerceAtLeast(58) / 100f) * 235f).toInt().coerceIn(150, 228)
            pillView.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = cornerPx
                setColor(
                    if (isLight) Color.argb(safeAlpha, 240, 243, 248)
                    else Color.argb(safeAlpha, 22, 25, 31)
                )
                setStroke((0.8f * d).toInt().coerceAtLeast(1), strokeColor)
            }
        }
    }

    private fun tryApplySamsungSemBlur(
        view: View,
        blurRadius: Int,
        tintColor: Int,
        topCornerPx: Float
    ): Boolean {
        return try {
            val semBlurInfoClass = Class.forName("android.view.SemBlurInfo")
            val builderClass = Class.forName("android.view.SemBlurInfo\$Builder")
            val ctor = builderClass.getDeclaredConstructor(Int::class.javaPrimitiveType)
            ctor.isAccessible = true
            // 0 = SemBlurInfo.BLUR_MODE_WINDOW — pure Gaussian blur without Samsung's milky brightness curve!
            val builder = ctor.newInstance(0)

            builderClass.getMethod("setRadius", Int::class.javaPrimitiveType)
                .invoke(builder, blurRadius.coerceIn(12, 160))

            try {
                builderClass.getMethod("setBackgroundColor", Int::class.javaPrimitiveType)
                    .invoke(builder, tintColor)
            } catch (_: Throwable) {
            }

            val cornerApplied = try {
                builderClass.getMethod(
                    "setBackgroundCornerRadius",
                    Float::class.javaPrimitiveType,
                    Float::class.javaPrimitiveType,
                    Float::class.javaPrimitiveType,
                    Float::class.javaPrimitiveType
                ).invoke(builder, topCornerPx, topCornerPx, 0f, 0f)
                true
            } catch (_: Throwable) {
                false
            }
            if (!cornerApplied) {
                try {
                    builderClass.getMethod("setBackgroundCornerRadius", Float::class.javaPrimitiveType)
                        .invoke(builder, topCornerPx)
                } catch (_: Throwable) {
                }
            }

            val blurInfo = builderClass.getMethod("build").invoke(builder)
            val setBlurMethod = View::class.java.getMethod("semSetBlurInfo", semBlurInfoClass)
            setBlurMethod.invoke(view, blurInfo)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun tryApplyUniformSemBlur(
        view: View,
        blurRadius: Int,
        tintColor: Int,
        cornerPx: Float
    ): Boolean {
        return try {
            val semBlurInfoClass = Class.forName("android.view.SemBlurInfo")
            val builderClass = Class.forName("android.view.SemBlurInfo\$Builder")
            val ctor = builderClass.getDeclaredConstructor(Int::class.javaPrimitiveType)
            ctor.isAccessible = true
            val builder = ctor.newInstance(0)

            builderClass.getMethod("setRadius", Int::class.javaPrimitiveType)
                .invoke(builder, blurRadius.coerceIn(12, 160))

            try {
                builderClass.getMethod("setBackgroundColor", Int::class.javaPrimitiveType)
                    .invoke(builder, tintColor)
            } catch (_: Throwable) {
            }

            try {
                builderClass.getMethod("setBackgroundCornerRadius", Float::class.javaPrimitiveType)
                    .invoke(builder, cornerPx)
            } catch (_: Throwable) {
                try {
                    builderClass.getMethod(
                        "setBackgroundCornerRadius",
                        Float::class.javaPrimitiveType,
                        Float::class.javaPrimitiveType,
                        Float::class.javaPrimitiveType,
                        Float::class.javaPrimitiveType
                    ).invoke(builder, cornerPx, cornerPx, cornerPx, cornerPx)
                } catch (_: Throwable) {
                }
            }

            val blurInfo = builderClass.getMethod("build").invoke(builder)
            val setBlurMethod = View::class.java.getMethod("semSetBlurInfo", semBlurInfoClass)
            setBlurMethod.invoke(view, blurInfo)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
