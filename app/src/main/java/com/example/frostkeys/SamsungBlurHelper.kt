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

    private fun clearSemBlur(targetView: View) {
        try {
            val semBlurInfoClass = Class.forName("android.view.SemBlurInfo")
            val method = View::class.java.getMethod("semSetBlurInfo", semBlurInfoClass)
            method.invoke(targetView, null)
        } catch (_: Throwable) {
        }
    }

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

        val tintAlpha = ((tintPercent / 100f) * 255f).toInt().coerceIn(55, 238)
        val tintColor = if (isLight) {
            Color.argb(tintAlpha, 236, 239, 245)
        } else {
            Color.argb(tintAlpha, 22, 23, 27)
        }

        val rimDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(topCornerPx, topCornerPx, topCornerPx, topCornerPx, 0f, 0f, 0f, 0f)
            setColor(Color.TRANSPARENT)
            setStroke(
                (1f * context.resources.displayMetrics.density).toInt().coerceAtLeast(1),
                if (isLight) Color.argb(140, 255, 255, 255) else Color.argb(72, 255, 255, 255)
            )
        }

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
            targetView.background = rimDrawable
            return if (isLight) "Active: Samsung One UI Light Glass Blur" else "Active: Samsung One UI Native Blur (SemBlurInfo)"
        }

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
            targetView.background = rimDrawable
            return if (isLight) "Active: Android Light Window Blur" else "Active: Android Window Blur"
        }

        clearAllBlur(win, targetView)
        val safeAlpha = ((tintPercent.coerceAtLeast(78) / 100f) * 255f).toInt().coerceIn(195, 248)
        val fallbackColors = if (isLight) {
            intArrayOf(
                Color.argb(safeAlpha, 232, 235, 241),
                Color.argb((safeAlpha + 8).coerceAtMost(250), 220, 224, 232)
            )
        } else {
            intArrayOf(
                Color.argb(safeAlpha, 34, 35, 40),
                Color.argb((safeAlpha + 12).coerceAtMost(248), 24, 25, 29)
            )
        }
        val fallbackBg = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, fallbackColors).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(topCornerPx, topCornerPx, topCornerPx, topCornerPx, 0f, 0f, 0f, 0f)
            setStroke(
                (1f * context.resources.displayMetrics.density).toInt().coerceAtLeast(1),
                if (isLight) Color.argb(180, 255, 255, 255) else Color.argb(65, 255, 255, 255)
            )
        }
        targetView.background = fallbackBg
        return "System blur blocked — Frosted tint active"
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
            val builder = ctor.newInstance(0)

            builderClass.getMethod("setRadius", Int::class.javaPrimitiveType)
                .invoke(builder, blurRadius.coerceIn(20, 200))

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

    fun clearViewBlur(targetView: View) {
        ensureHiddenApiExemption()
        clearSemBlur(targetView)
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
        val tintAlpha = ((tintPercent / 100f) * 255f).toInt().coerceIn(65, 235)
        val tintColor = if (isLight) {
            Color.argb(tintAlpha, 244, 246, 250)
        } else {
            Color.argb(tintAlpha, 22, 24, 30)
        }
        val strokeColor = if (isLight) Color.argb(155, 255, 255, 255) else Color.argb(72, 255, 255, 255)

        val applied = tryApplyUniformSemBlur(pillView, blurRadius, tintColor, cornerPx)
        if (applied) {
            pillView.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = cornerPx
                setColor(Color.TRANSPARENT)
                setStroke((1f * d).toInt().coerceAtLeast(1), strokeColor)
            }
        } else {
            clearSemBlur(pillView)
            val safeAlpha = ((tintPercent.coerceAtLeast(80) / 100f) * 255f).toInt().coerceIn(195, 248)
            pillView.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = cornerPx
                setColor(
                    if (isLight) Color.argb(safeAlpha, 242, 244, 248)
                    else Color.argb(safeAlpha, 28, 30, 36)
                )
                setStroke((1f * d).toInt().coerceAtLeast(1), strokeColor)
            }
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
                .invoke(builder, blurRadius.coerceIn(20, 200))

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
