package com.example.frostkeys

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
     * Applies subtle frosted glass blur for BOTH Dark Glass and Light Glass on Samsung One UI 6/7/8
     * and Android 12+ devices.
     *
     * Light Mode fix:
     * - Applies Samsung's native light blur curve preset (when available) + crisp airy white frost tint
     *   with gentle alpha so the blurred backdrop actually shows through instead of washing out opaque.
     * - Keeps blur radius subtle (8..140, default 36) and honours dynamic topCornerPx (including 0dp flat).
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

        val subtleRadius = blurRadius.coerceIn(8, 140)
        // Light mode uses a cleaner, slightly airier white frost so blur stays clearly visible over any app!
        val tintAlpha = if (isLight) {
            ((tintPercent / 100f) * 198f).toInt().coerceIn(32, 185)
        } else {
            ((tintPercent / 100f) * 235f).toInt().coerceIn(32, 222)
        }
        val tintColor = if (isLight) {
            Color.argb(tintAlpha, 242, 245, 250)
        } else {
            Color.argb(tintAlpha, 16, 18, 22)
        }

        val d = context.resources.displayMetrics.density
        val rimDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(topCornerPx, topCornerPx, topCornerPx, topCornerPx, 0f, 0f, 0f, 0f)
            setColor(Color.TRANSPARENT)
            setStroke(
                (1f * d).toInt().coerceAtLeast(1),
                if (isLight) Color.argb(150, 255, 255, 255) else Color.argb(58, 255, 255, 255)
            )
        }

        // Tier 1: Samsung One UI native SemBlurInfo
        if (tryApplySamsungSemBlur(targetView, subtleRadius, tintColor, topCornerPx, isLight)) {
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
            targetView.background = rimDrawable
            return if (isLight) {
                "Active: One UI Light Glass Blur (radius $subtleRadius)"
            } else {
                "Active: One UI Dark Glass Blur (radius $subtleRadius)"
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
            win.setBackgroundBlurRadius(subtleRadius.coerceIn(8, 120))
            try {
                win.attributes = win.attributes.apply {
                    blurBehindRadius = (subtleRadius * 0.55f).toInt().coerceIn(8, 80)
                }
            } catch (_: Throwable) {
            }
            targetView.background = rimDrawable
            return if (isLight) {
                "Active: Android Light Glass Blur (radius $subtleRadius)"
            } else {
                "Active: Android Dark Glass Blur (radius $subtleRadius)"
            }
        }

        // Tier 3: Clean translucent frosted tint fallback (never solid opaque so light mode still feels airy)
        clearAllBlur(win, targetView)
        val safeAlpha = if (isLight) {
            ((tintPercent.coerceIn(45, 85) / 100f) * 235f).toInt().coerceIn(145, 226)
        } else {
            ((tintPercent.coerceIn(55, 90) / 100f) * 240f).toInt().coerceIn(160, 236)
        }
        val fallbackColors = if (isLight) {
            intArrayOf(
                Color.argb(safeAlpha, 236, 239, 246),
                Color.argb((safeAlpha + 8).coerceAtMost(236), 224, 228, 236)
            )
        } else {
            intArrayOf(
                Color.argb(safeAlpha, 26, 28, 34),
                Color.argb((safeAlpha + 10).coerceAtMost(242), 18, 20, 25)
            )
        }
        val fallbackBg = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, fallbackColors).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(topCornerPx, topCornerPx, topCornerPx, topCornerPx, 0f, 0f, 0f, 0f)
            setStroke(
                (1f * d).toInt().coerceAtLeast(1),
                if (isLight) Color.argb(180, 255, 255, 255) else Color.argb(60, 255, 255, 255)
            )
        }
        targetView.background = fallbackBg
        return if (isLight) "Light Frosted Tint (System blur off)" else "Dark Frosted Tint (System blur off)"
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
        val subtleRadius = blurRadius.coerceIn(8, 140)
        val tintAlpha = if (isLight) {
            ((tintPercent / 100f) * 195f).toInt().coerceIn(45, 185)
        } else {
            ((tintPercent / 100f) * 230f).toInt().coerceIn(55, 220)
        }
        val tintColor = if (isLight) {
            Color.argb(tintAlpha, 244, 246, 250)
        } else {
            Color.argb(tintAlpha, 18, 20, 25)
        }
        val strokeColor = if (isLight) Color.argb(160, 255, 255, 255) else Color.argb(64, 255, 255, 255)

        val applied = tryApplyUniformSemBlur(pillView, subtleRadius, tintColor, cornerPx, isLight)
        if (applied) {
            pillView.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = cornerPx
                setColor(Color.TRANSPARENT)
                setStroke((1f * d).toInt().coerceAtLeast(1), strokeColor)
            }
        } else {
            clearSemBlur(pillView)
            val safeAlpha = ((tintPercent.coerceAtLeast(62) / 100f) * 235f).toInt().coerceIn(155, 232)
            pillView.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = cornerPx
                setColor(
                    if (isLight) Color.argb(safeAlpha, 242, 244, 248)
                    else Color.argb(safeAlpha, 24, 26, 32)
                )
                setStroke((1f * d).toInt().coerceAtLeast(1), strokeColor)
            }
        }
    }

    private fun tryApplyColorCurvePreset(semBlurInfoClass: Class<*>, builderClass: Class<*>, builder: Any, isLight: Boolean) {
        // Safely locate Samsung's subtle light/dark color curve constants if present on this One UI version
        val candidateFields = if (isLight) {
            listOf(
                "COLOR_CURVE_PRESET_LIGHT_ULTRA_THIN",
                "COLOR_CURVE_PRESET_LIGHT_THIN",
                "COLOR_CURVE_PRESET_LIGHT",
                "BLUR_UI_LOW_THIN_LIGHT"
            )
        } else {
            listOf(
                "COLOR_CURVE_PRESET_DARK_ULTRA_THIN",
                "COLOR_CURVE_PRESET_DARK_THIN",
                "COLOR_CURVE_PRESET_DARK",
                "BLUR_UI_LOW_THIN_DARK"
            )
        }
        val setPreset = try {
            builderClass.getMethod("setColorCurvePreset", Int::class.javaPrimitiveType)
        } catch (_: Throwable) {
            return
        }
        for (fieldName in candidateFields) {
            try {
                val presetVal = semBlurInfoClass.getField(fieldName).getInt(null)
                setPreset.invoke(builder, presetVal)
                return
            } catch (_: Throwable) {
            }
        }
    }

    private fun tryApplySamsungSemBlur(
        view: View,
        blurRadius: Int,
        tintColor: Int,
        topCornerPx: Float,
        isLight: Boolean
    ): Boolean {
        return try {
            val semBlurInfoClass = Class.forName("android.view.SemBlurInfo")
            val builderClass = Class.forName("android.view.SemBlurInfo\$Builder")
            val ctor = builderClass.getDeclaredConstructor(Int::class.javaPrimitiveType)
            ctor.isAccessible = true
            val builder = ctor.newInstance(0)

            // Apply Samsung light/dark color curve preset first, then explicit subtle radius + tint color
            tryApplyColorCurvePreset(semBlurInfoClass, builderClass, builder, isLight)

            builderClass.getMethod("setRadius", Int::class.javaPrimitiveType)
                .invoke(builder, blurRadius.coerceIn(8, 140))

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
        cornerPx: Float,
        isLight: Boolean
    ): Boolean {
        return try {
            val semBlurInfoClass = Class.forName("android.view.SemBlurInfo")
            val builderClass = Class.forName("android.view.SemBlurInfo\$Builder")
            val ctor = builderClass.getDeclaredConstructor(Int::class.javaPrimitiveType)
            ctor.isAccessible = true
            val builder = ctor.newInstance(0)

            tryApplyColorCurvePreset(semBlurInfoClass, builderClass, builder, isLight)

            builderClass.getMethod("setRadius", Int::class.javaPrimitiveType)
                .invoke(builder, blurRadius.coerceIn(8, 140))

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
