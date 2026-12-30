package com.example.frostkeys

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatTextView

/**
 * Lightweight single-view keycap that draws crisp top-right sub-key hints (1–0, À, SS, Ł, Ž, Ç, Ñ, ,)
 * directly onto the keycap canvas with zero extra child views or layout overhead.
 */
class FrostKeyView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatTextView(context, attrs, defStyleAttr) {

    var subHint: String? = null
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var hintInsetRightPx: Float = 0f
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8D9097")
        textAlign = Paint.Align.RIGHT
    }

    fun updateHintStyle(color: Int, textSizePx: Float, typeface: Typeface) {
        hintPaint.color = color
        hintPaint.textSize = textSizePx
        hintPaint.typeface = typeface
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val hint = subHint
        if (!hint.isNullOrEmpty()) {
            val d = resources.displayMetrics.density
            val x = width - hintInsetRightPx - (4.6f * d)
            val y = (3.4f * d) - hintPaint.ascent()
            canvas.drawText(hint, x, y, hintPaint)
        }
    }
}
