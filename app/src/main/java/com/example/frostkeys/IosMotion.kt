package com.example.frostkeys

import android.animation.TimeInterpolator
import android.annotation.SuppressLint
import android.app.Activity
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Analytical Apple CASpringAnimation / SwiftUI .spring(response, dampingFraction) physics engine.
 * Zero external library risk, zero per-frame allocations, silky 120Hz motion across Android API 26-35.
 */
class AppleSpringInterpolator(
    private val dampingRatio: Float = 0.76f,
    private val angularFreq: Float = 13.5f
) : TimeInterpolator {

    private val endVal: Float = rawSpring(1f)

    private fun rawSpring(t: Float): Float {
        if (t <= 0f) return 0f
        val z = dampingRatio.coerceIn(0.25f, 0.99f)
        val wd = angularFreq * sqrt(1f - z * z)
        val decay = exp((-z * angularFreq * t).toDouble()).toFloat()
        val cosPart = cos((wd * t).toDouble()).toFloat()
        val sinPart = (z / sqrt(1f - z * z)) * sin((wd * t).toDouble()).toFloat()
        return 1f - decay * (cosPart + sinPart)
    }

    override fun getInterpolation(input: Float): Float {
        if (input <= 0f) return 0f
        if (input >= 1f) return 1f
        val v = rawSpring(input)
        // Smoothly lock endpoint to exact 1.0 so views never snap on animation end
        return if (endVal != 0f) v + (1f - endVal) * input * input else v
    }
}

object IosMotion {

    // Pre-allocated singleton Apple iOS 27 spring & bezier curves (zero GC churn!)
    val APPLE_SNAPPY = AppleSpringInterpolator(dampingRatio = 0.78f, angularFreq = 16.5f)
    val APPLE_FLUID = AppleSpringInterpolator(dampingRatio = 0.74f, angularFreq = 12.8f)
    val APPLE_BOUNCY = AppleSpringInterpolator(dampingRatio = 0.58f, angularFreq = 14.5f)
    val APPLE_SHEET = AppleSpringInterpolator(dampingRatio = 0.86f, angularFreq = 11.2f)
    val APPLE_EASE_OUT = PathInterpolator(0.22f, 1.0f, 0.36f, 1.0f)

    /**
     * Attaches Apple iOS 27 tactile press-down compression + spring rebound to any clickable UI view
     * without interfering with its OnClickListener.
     */
    @SuppressLint("ClickableViewAccessibility")
    fun attachApplePress(
        view: View,
        pressScale: Float = 0.965f,
        pressAlpha: Float = 0.88f,
        haptic: Boolean = true
    ) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate().cancel()
                    v.animate()
                        .scaleX(pressScale)
                        .scaleY(pressScale)
                        .alpha(pressAlpha)
                        .setDuration(75L)
                        .setInterpolator(APPLE_EASE_OUT)
                        .start()
                    if (haptic) {
                        try {
                            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        } catch (_: Exception) {
                        }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate().cancel()
                    v.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .alpha(1f)
                        .setDuration(230L)
                        .setInterpolator(APPLE_FLUID)
                        .start()
                }
            }
            false // Preserve click & scroll behavior
        }
    }

    /**
     * Staggered Apple iOS 27 fluid card cascade for tab switches and detail screens.
     */
    fun cascadeEntrance(container: ViewGroup, slideDirX: Float = 0f) {
        val d = container.resources.displayMetrics.density
        val count = container.childCount.coerceAtMost(14)
        for (i in 0 until count) {
            val child = container.getChildAt(i)
            if (child.visibility != View.VISIBLE) continue
            child.animate().cancel()
            child.alpha = 0f
            child.translationY = 14f * d
            child.translationX = slideDirX * 16f * d
            child.scaleX = 0.975f
            child.scaleY = 0.975f
            child.animate()
                .alpha(1f)
                .translationY(0f)
                .translationX(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay((i * 26L).coerceAtMost(210L))
                .setDuration(300L)
                .setInterpolator(APPLE_SHEET)
                .start()
        }
    }

    /**
     * Apple iOS 27 liquid jelly stretch when flipping an iOS toggle switch.
     */
    fun bounceSwitch(view: View) {
        view.animate().cancel()
        view.scaleX = 1.12f
        view.scaleY = 0.90f
        view.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(260L)
            .setInterpolator(APPLE_BOUNCY)
            .start()
    }

    /**
     * Crisp spring pop for icons, checkmarks, Shift arrow state changes, and active badges.
     */
    fun popSpring(view: View, startScale: Float = 0.78f, durationMs: Long = 220L) {
        view.animate().cancel()
        view.scaleX = startScale
        view.scaleY = startScale
        view.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(durationMs)
            .setInterpolator(APPLE_BOUNCY)
            .start()
    }

    /**
     * Authentic iOS UINavigationController Push Transition.
     */
    fun applyPushTransition(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            activity.overrideActivityTransition(
                Activity.OVERRIDE_TRANSITION_OPEN,
                R.anim.ios_push_enter,
                R.anim.ios_push_exit
            )
        } else {
            @Suppress("DEPRECATION")
            activity.overridePendingTransition(R.anim.ios_push_enter, R.anim.ios_push_exit)
        }
    }

    /**
     * Authentic iOS UINavigationController Pop Transition.
     */
    fun applyPopTransition(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            activity.overrideActivityTransition(
                Activity.OVERRIDE_TRANSITION_CLOSE,
                R.anim.ios_pop_enter,
                R.anim.ios_pop_exit
            )
        } else {
            @Suppress("DEPRECATION")
            activity.overridePendingTransition(R.anim.ios_pop_enter, R.anim.ios_pop_exit)
        }
    }
}
