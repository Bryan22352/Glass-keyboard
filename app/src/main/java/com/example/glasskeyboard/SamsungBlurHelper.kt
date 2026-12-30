package com.example.glasskeyboard

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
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

    private fun clearSemBlur(targetView: View) {
        try {
            val semBlurInfoClass = Class.forName("android.view.SemBlurInfo")
            val method = View::class.java.getMethod("semSetBlurInfo", semBlurInfoClass)
            method.invoke(targetView, null)
        } catch (_: Throwable) {
        }
    }

    /**
     * Applies glass blur in strict priority:
     * 1. Samsung One UI native View.semSetBlurInfo (SemBlurInfo.BLUR_MODE_WINDOW)
     * 2. Standard Android 12+ Cross-Window Blur (setBackgroundBlurRadius + blurBehindRadius)
     * 3. High-opacity safe frosted fallback (never leaves ugly raw readable bleed-through)
     *
     * Returns a short status label for the settings screen.
     */
    fun applyGlassBlur(
        context: Context,
        win: Window?,
        targetView: View,
        blurRadius: Int,
        tintPercent: Int,
        topCornerPx: Float
    ): String {
        ensureHiddenApiExemption()

        val tintAlpha = ((tintPercent / 100f) * 255f).toInt().coerceIn(55, 238)
        val tintColor = Color.argb(tintAlpha, 22, 23, 27)

        // Tier 1: Samsung One UI native SemBlurInfo (works on One UI 6/7/8 where AOSP IME blur is ignored)
        if (tryApplySamsungSemBlur(targetView, blurRadius, tintColor, topCornerPx)) {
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
            targetView.setBackgroundResource(R.drawable.bg_keyboard_glass_rim)
            return "Active: Samsung One UI Native Blur (SemBlurInfo)"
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
                cornerRadius = topCornerPx
                setColor(tintColor)
            }
            val positioned = InsetDrawable(glassShape, 0, topOffset, 0, -topCornerPx.toInt())
            win.setBackgroundDrawable(positioned)
            win.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            win.setBackgroundBlurRadius(blurRadius.coerceIn(20, 140))
            try {
                win.attributes = win.attributes.apply {
                    blurBehindRadius = (blurRadius * 0.65f).toInt().coerceIn(16, 100)
                }
            } catch (_: Throwable) {
            }
            targetView.setBackgroundResource(R.drawable.bg_keyboard_glass_rim)
            return "Active: Android Window Blur"
        }

        // Tier 3: Safe frosted dark tint fallback (respects user tint but prevents unreadable clear glass)
        clearAllBlur(win, targetView)
        val safeAlpha = ((tintPercent.coerceAtLeast(72) / 100f) * 255f).toInt().coerceIn(180, 245)
        val fallbackBg = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                Color.argb(safeAlpha, 34, 35, 40),
                Color.argb((safeAlpha + 12).coerceAtMost(248), 24, 25, 29)
            )
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(topCornerPx, topCornerPx, topCornerPx, topCornerPx, 0f, 0f, 0f, 0f)
            setStroke((1f * context.resources.displayMetrics.density).toInt().coerceAtLeast(1), Color.argb(65, 255, 255, 255))
        }
        targetView.background = fallbackBg
        return "System blur blocked (Power Saving / Device limit) — Frosted tint active"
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
            // 0 = SemBlurInfo.BLUR_MODE_WINDOW
            val builder = ctor.newInstance(0)

            // setRadius(int)
            builderClass.getMethod("setRadius", Int::class.javaPrimitiveType)
                .invoke(builder, blurRadius.coerceIn(20, 200))

            // setBackgroundColor(int)
            try {
                builderClass.getMethod("setBackgroundColor", Int::class.javaPrimitiveType)
                    .invoke(builder, tintColor)
            } catch (_: Throwable) {
            }

            // setBackgroundCornerRadius(topLeft, topRight, bottomLeft, bottomRight) or single float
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
}
