package com.example.frostkeys

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.provider.Settings
import android.view.View
import android.view.Window
import android.view.WindowManager
import org.lsposed.hiddenapibypass.HiddenApiBypass

object SamsungBlurHelper {

    data class BlurApplyResult(
        val statusText: String,
        val useInWindowBlur: Boolean
    )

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

    /**
     * Checks whether the current phone truly supports live transparent cross-window blur.
     * On devices where transparent windows / window blurs are unsupported (e.g. Samsung Galaxy A/M/F,
     * One UI Core, Android 8-11, or when "Reduce transparency and blur" is enabled), returns false so
     * Project X Next seamlessly engages its In-Window GPU iOS 27 Frosted Blur with zero glitches.
     */
    fun supportsRealWindowBlur(context: Context): Boolean {
        val cr = context.contentResolver
        val windowBlursDisabled = try {
            Settings.Global.getInt(cr, "disable_window_blurs", 0) != 0
        } catch (_: Throwable) {
            false
        }
        if (windowBlursDisabled) return false

        val reduceTransparency = try {
            Settings.System.getInt(cr, "accessibility_reduce_transparency", 0) != 0
        } catch (_: Throwable) {
            false
        }
        if (reduceTransparency) return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            return wm?.isCrossWindowBlurEnabled == true
        }

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (am?.isLowRamDevice == true) return false
        return try {
            Class.forName("android.view.SemBlurInfo")
            true
        } catch (_: Throwable) {
            false
        }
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
     * Exact iOS 27 curved top specular glass rim matching 1000015794_5.jpg:
     * whisper-thin luminous rim along the curved top edge fading cleanly down into the smoked deck.
     */
    fun buildIos27TopGlassRim(
        context: Context,
        topCornerPx: Float,
        bottomCornerPx: Float,
        isLight: Boolean,
        softBorder: Boolean
    ): Drawable {
        val d = context.resources.displayMetrics.density
        val strokeH = (1f * d).toInt().coerceAtLeast(1)
        val radii = radiiArray(topCornerPx, bottomCornerPx)

        val sheen = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                if (isLight) Color.argb(128, 255, 255, 255) else Color.argb(if (softBorder) 52 else 28, 255, 255, 255),
                if (isLight) Color.argb(20, 255, 255, 255) else Color.argb(8, 255, 255, 255),
                Color.TRANSPARENT
            )
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = radii
            if (softBorder) {
                setStroke(
                    strokeH,
                    if (isLight) Color.argb(115, 255, 255, 255) else Color.argb(38, 255, 255, 255)
                )
            }
        }
        return sheen
    }

    /**
     * Generates an organic iOS 27 smoked-glass ambient backdrop bitmap matching the diffused optical
     * depth in 1000015794_5.jpg (deep charcoal base with soft blurred emerald-teal & warm dark-umber
     * ambient depth pools + ultra-fine frosted glass micro-grain).
     * Rendered 100% INSIDE the keyboard window via GPU RenderEffect (Android 12+) or Gaussian pass (API 26-30),
     * so EVERY phone gets the identical iOS 27 frosted look even when transparent IME windows are unsupported.
     */
    fun generateIos27BackdropBitmap(isLight: Boolean): Bitmap {
        val w = 200
        val h = 124
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Base smoked charcoal / airy light-frost gradient
        p.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            if (isLight) intArrayOf(Color.parseColor("#E9EDF3"), Color.parseColor("#DCE2EB"), Color.parseColor("#D4DBE6"))
            else intArrayOf(Color.parseColor("#232426"), Color.parseColor("#1D1E20"), Color.parseColor("#191A1C")),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)

        // Subtle top-right & bottom-right diffused emerald/pine depth glow (mirrors 1000015794_5.jpg softly!)
        p.shader = RadialGradient(
            w * 0.72f, h * 0.14f, w * 0.52f,
            if (isLight) Color.argb(95, 255, 255, 255) else Color.argb(72, 34, 68, 56),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)

        p.shader = RadialGradient(
            w * 0.86f, h * 0.88f, w * 0.44f,
            if (isLight) Color.argb(65, 210, 224, 240) else Color.argb(68, 36, 74, 52),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)

        // Soft upper-left & lower-left warm smoked-umber optical tone (balances cool right side naturally)
        p.shader = RadialGradient(
            w * 0.18f, h * 0.22f, w * 0.48f,
            if (isLight) Color.argb(70, 245, 240, 232) else Color.argb(54, 66, 52, 38),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)

        p.shader = RadialGradient(
            w * 0.26f, h * 0.86f, w * 0.42f,
            if (isLight) Color.argb(55, 235, 238, 244) else Color.argb(50, 62, 54, 42),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)

        // Ultra-fine frosted glass micro-grain (deterministic LCG)
        p.shader = null
        var seed = 0x51A7F3
        for (y in 0 until h step 2) {
            for (x in 0 until w step 2) {
                seed = seed * 1664525 + 1013904223
                val v = (seed ushr 24) and 0xFF
                if (v > 188) {
                    p.color = if (isLight) Color.argb(14, 255, 255, 255) else Color.argb(11, 255, 255, 255)
                    c.drawRect(x.toFloat(), y.toFloat(), (x + 2).toFloat(), (y + 2).toFloat(), p)
                } else if (v < 62) {
                    p.color = if (isLight) Color.argb(10, 0, 0, 0) else Color.argb(15, 0, 0, 0)
                    c.drawRect(x.toFloat(), y.toFloat(), (x + 2).toFloat(), (y + 2).toFloat(), p)
                }
            }
        }
        return bmp
    }

    /**
     * Universal iOS 27 Blur Engine:
     * - Tier 1: Samsung One UI native SemBlurInfo (when real hardware blur is active)
     * - Tier 2: Android 12+ standard Window cross-window blur (Pixel, Xiaomi, OnePlus, etc.)
     * - Tier 3: In-Window GPU iOS 27 Frosted Blur (every Samsung A/M/F, One UI Core, Android 8-11 phone!)
     */
    fun applyIos27Blur(
        context: Context,
        win: Window?,
        targetView: View,
        blurRadius: Int,
        tintPercent: Int,
        topCornerPx: Float,
        bottomCornerPx: Float = 0f,
        isLight: Boolean = false,
        softBorder: Boolean = true,
        engineMode: String = "auto"
    ): BlurApplyResult {
        ensureHiddenApiExemption()

        val radius = blurRadius.coerceIn(8, 120)
        val tintAlpha = if (isLight) {
            ((tintPercent / 100f) * 228f).toInt().coerceIn(55, 236)
        } else {
            ((tintPercent / 100f) * 238f).toInt().coerceIn(50, 238)
        }
        val tintColor = if (isLight) {
            Color.argb(tintAlpha, 238, 241, 247)
        } else {
            Color.argb(tintAlpha, 20, 21, 23)
        }

        val rimDrawable = buildIos27TopGlassRim(context, topCornerPx, bottomCornerPx, isLight, softBorder)

        if (engineMode == "in_window") {
            clearAllBlur(win, targetView)
            targetView.background = rimDrawable
            return BlurApplyResult(
                statusText = if (isLight) "Active: Universal In-Window iOS 27 Light Blur" else "Active: Universal In-Window iOS 27 Blur",
                useInWindowBlur = true
            )
        }

        val hwSupported = supportsRealWindowBlur(context)
        if (engineMode == "auto" && !hwSupported) {
            clearAllBlur(win, targetView)
            targetView.background = rimDrawable
            return BlurApplyResult(
                statusText = if (isLight) "Universal iOS 27 Light Blur (In-Window GPU)" else "Universal iOS 27 Blur (In-Window GPU)",
                useInWindowBlur = true
            )
        }

        // Tier 1: Samsung One UI native SemBlurInfo
        if (tryApplySamsungSemBlur(targetView, radius, tintColor, topCornerPx, bottomCornerPx)) {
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
            return BlurApplyResult(
                statusText = if (isLight) "Active: iOS 27 Live Light Blur (radius $radius)" else "Active: iOS 27 Live Blur (radius $radius · tint $tintPercent%)",
                useInWindowBlur = false
            )
        }

        // Tier 2: Android 12+ Cross-Window Blur
        if (hwSupported && win != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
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
            win.setBackgroundBlurRadius(radius.coerceIn(10, 100))
            try {
                win.attributes = win.attributes.apply {
                    blurBehindRadius = (radius * 0.58f).toInt().coerceIn(8, 72)
                }
            } catch (_: Throwable) {
            }
            targetView.background = rimDrawable
            return BlurApplyResult(
                statusText = if (isLight) "Active: Android iOS 27 Light Blur (radius $radius)" else "Active: Android iOS 27 Blur (radius $radius)",
                useInWindowBlur = false
            )
        }

        // Tier 3: Guaranteed Universal In-Window iOS 27 Blur Fallback
        clearAllBlur(win, targetView)
        targetView.background = rimDrawable
        return BlurApplyResult(
            statusText = if (isLight) "Universal iOS 27 Light Blur (In-Window)" else "Universal iOS 27 Blur (In-Window)",
            useInWindowBlur = true
        )
    }

    fun applyFloatingPillBlur(
        context: Context,
        pillView: View,
        blurRadius: Int,
        tintPercent: Int,
        cornerPx: Float,
        isLight: Boolean,
        engineMode: String = "auto"
    ) {
        ensureHiddenApiExemption()
        val d = context.resources.displayMetrics.density
        val radius = blurRadius.coerceIn(8, 120)
        val tintAlpha = if (isLight) {
            ((tintPercent / 100f) * 230f).toInt().coerceIn(135, 238)
        } else {
            ((tintPercent / 100f) * 236f).toInt().coerceIn(145, 240)
        }
        val tintColor = if (isLight) {
            Color.argb(tintAlpha, 238, 241, 246)
        } else {
            Color.argb(tintAlpha, 22, 23, 26)
        }
        val strokeColor = if (isLight) Color.argb(46, 0, 0, 0) else Color.argb(44, 255, 255, 255)

        val allowWindowBlur = engineMode == "system" || (engineMode == "auto" && supportsRealWindowBlur(context))
        val applied = allowWindowBlur && tryApplySamsungSemBlur(pillView, radius, tintColor, cornerPx, cornerPx)
        if (applied) {
            pillView.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = cornerPx
                setColor(Color.TRANSPARENT)
                setStroke((0.85f * d).toInt().coerceAtLeast(1), strokeColor)
            }
        } else {
            clearSemBlur(pillView)
            pillView.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = cornerPx
                setColor(tintColor)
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
                .invoke(builder, blurRadius.coerceIn(8, 120))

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
