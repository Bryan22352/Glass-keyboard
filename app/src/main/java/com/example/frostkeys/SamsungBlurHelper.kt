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

    private fun radiiArray(topPx: Float, bottomPx: Float): FloatArray =
        floatArrayOf(topPx, topPx, topPx, topPx, bottomPx, bottomPx, bottomPx, bottomPx)

    /**
     * iOS 27 Liquid Glass specular shell: crisp luminous top refraction + soft edge sheen
     * that smoothly follows BOTH top and bottom corner radii.
     */
    private fun buildLiquidGlassRim(
        context: Context,
        topCornerPx: Float,
        bottomCornerPx: Float,
        isLight: Boolean,
        ios27Sheen: Boolean
    ): Drawable {
        val d = context.resources.displayMetrics.density
        val radii = radiiArray(topCornerPx, bottomCornerPx)

        val topSheen = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                if (isLight) Color.argb(if (ios27Sheen) 138 else 110, 255, 255, 255)
                else Color.argb(if (ios27Sheen) 62 else 42, 255, 255, 255),
                if (isLight) Color.argb(18, 255, 255, 255) else Color.argb(8, 255, 255, 255),
                if (bottomCornerPx > 0f && ios27Sheen) {
                    if (isLight) Color.argb(56, 255, 255, 255) else Color.argb(28, 255, 255, 255)
                } else {
                    Color.TRANSPARENT
                }
            )
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = radii
            if (ios27Sheen) {
                setStroke(
                    (0.95f * d).toInt().coerceAtLeast(1),
                    if (isLight) Color.argb(130, 255, 255, 255) else Color.argb(48, 255, 255, 255)
                )
            }
        }
        return topSheen
    }

    fun applyGlassBlur(
        context: Context,
        win: Window?,
        targetView: View,
        blurRadius: Int,
        tintPercent: Int,
        topCornerPx: Float,
        bottomCornerPx: Float = 0f,
        isLight: Boolean = false,
        ios27Sheen: Boolean = true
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
            Color.argb(tintAlpha, 12, 14, 19)
        }

        val rimOverlay = buildLiquidGlassRim(context, topCornerPx, bottomCornerPx, isLight, ios27Sheen)

        // Tier 1: Samsung One UI native SemBlurInfo (supports independent top & bottom corner radii!)
        if (tryApplySamsungSemBlur(targetView, smoothRadius, tintColor, topCornerPx, bottomCornerPx)) {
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
            targetView.background = rimOverlay
            return if (isLight) {
                "Active: iOS 27 Light Glass Blur (radius $smoothRadius)"
            } else {
                "Active: iOS 27 Smoked Glass Blur (radius $smoothRadius)"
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
            val leftOffset = loc[0].coerceAtLeast(0)

            val glassShape = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadii = radiiArray(topCornerPx, bottomCornerPx)
                setColor(tintColor)
            }
            val positioned = InsetDrawable(glassShape, leftOffset, topOffset, leftOffset, 0)
            win.setBackgroundDrawable(positioned)
            win.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            win.setBackgroundBlurRadius(smoothRadius.coerceIn(12, 130))
            try {
                win.attributes = win.attributes.apply {
                    blurBehindRadius = (smoothRadius * 0.6f).toInt().coerceIn(10, 90)
                }
            } catch (_: Throwable) {
            }
            targetView.background = rimOverlay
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
            cornerRadii = radiiArray(topCornerPx, bottomCornerPx)
            if (ios27Sheen) {
                val d = context.resources.displayMetrics.density
                setStroke(
                    (0.9f * d).toInt().coerceAtLeast(1),
                    if (isLight) Color.argb(145, 255, 255, 255) else Color.argb(46, 255, 255, 255)
                )
            }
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
        val strokeColor = if (isLight) Color.argb(135, 255, 255, 255) else Color.argb(48, 255, 255, 255)

        val applied = tryApplySamsungSemBlur(pillView, smoothRadius, tintColor, cornerPx, cornerPx)
        if (applied) {
            pillView.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = cornerPx
                setColor(Color.TRANSPARENT)
                setStroke((0.85f * d).toInt().coerceAtLeast(1), strokeColor)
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
                setStroke((0.85f * d).toInt().coerceAtLeast(1), strokeColor)
            }
        }
    }

    private fun tryApplySamsungSemBlur(
        view: View,
        blurRadius: Int,
        tintColor: Int,
        topCornerPx: Float,
        bottomCornerPx: Float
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

            val cornerApplied = try {
                builderClass.getMethod(
                    "setBackgroundCornerRadius",
                    Float::class.javaPrimitiveType,
                    Float::class.javaPrimitiveType,
                    Float::class.javaPrimitiveType,
                    Float::class.javaPrimitiveType
                ).invoke(builder, topCornerPx, topCornerPx, bottomCornerPx, bottomCornerPx)
                true
            } catch (_: Throwable) {
                false
            }
            if (!cornerApplied) {
                try {
                    builderClass.getMethod("setBackgroundCornerRadius", Float::class.javaPrimitiveType)
                        .invoke(builder, maxOf(topCornerPx, bottomCornerPx))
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
