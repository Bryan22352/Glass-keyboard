package com.example.frostkeys

import android.content.Context
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.widget.FrameLayout

class RoundedClipFrameLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val clipPath = Path()
    private val rect = RectF()
    private val radii = FloatArray(8)
    private var topR = 0f
    private var botR = 0f

    fun setCornerRadii(topPx: Float, bottomPx: Float) {
        val t = topPx.coerceAtLeast(0f)
        val b = bottomPx.coerceAtLeast(0f)
        if (t == topR && b == botR) return
        topR = t
        botR = b
        radii[0] = t; radii[1] = t
        radii[2] = t; radii[3] = t
        radii[4] = b; radii[5] = b
        radii[6] = b; radii[7] = b
        rebuildPath()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuildPath()
    }

    private fun rebuildPath() {
        clipPath.reset()
        if (width > 0 && height > 0 && (topR > 0f || botR > 0f)) {
            rect.set(0f, 0f, width.toFloat(), height.toFloat())
            clipPath.addRoundRect(rect, radii, Path.Direction.CW)
        }
    }

    override fun dispatchDraw(canvas: Canvas) {
        if (topR > 0f || botR > 0f) {
            val save = canvas.save()
            canvas.clipPath(clipPath)
            super.dispatchDraw(canvas)
            canvas.restoreToCount(save)
        } else {
            super.dispatchDraw(canvas)
        }
    }
}
