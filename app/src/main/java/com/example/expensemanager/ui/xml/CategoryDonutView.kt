package com.example.expensemanager.ui.xml

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

class CategoryDonutView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    data class Segment(
        val value: Double,
        val colorHex: String?,
    )

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
    }
    private val arcRect = RectF()
    private var segments: List<Segment> = emptyList()

    fun setSegments(newSegments: List<Segment>) {
        segments = newSegments.filter { it.value > 0.0 }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val size = min(width, height).toFloat()
        if (size <= 0f) return
        val stroke = (size * 0.18f).coerceAtLeast(10f)
        ringPaint.strokeWidth = stroke

        val inset = stroke / 2f + 2f
        arcRect.set(inset, inset, width - inset, height - inset)

        val total = segments.sumOf { it.value }
        if (total <= 0.0) {
            ringPaint.color = Color.parseColor("#C7CCD5")
            canvas.drawArc(arcRect, 0f, 360f, false, ringPaint)
            return
        }

        val gap = 2f
        var start = -90f
        segments.forEach { segment ->
            val rawSweep = (segment.value / total * 360.0).toFloat()
            val sweep = (rawSweep - gap).coerceAtLeast(1f)
            ringPaint.color = runCatching {
                Color.parseColor(segment.colorHex ?: "#C7CCD5")
            }.getOrDefault(Color.parseColor("#C7CCD5"))
            canvas.drawArc(arcRect, start, sweep, false, ringPaint)
            start += rawSweep
        }
    }
}

