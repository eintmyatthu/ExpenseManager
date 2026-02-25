package com.example.expensemanager.ui.xml

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class AnalysisBarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    data class Group(val label: String, val income: Double, val expense: Double)

    private val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D1D5DB")
        strokeWidth = dp(1f)
    }
    private val incomePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#16A34A") }
    private val expensePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EF4444") }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#374151")
        textSize = dp(11f)
        textAlign = Paint.Align.CENTER
    }

    private var groups: List<Group> = emptyList()

    fun setGroups(newGroups: List<Group>) {
        groups = newGroups
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        val left = paddingLeft + dp(10f)
        val right = width - paddingRight - dp(10f)
        val top = paddingTop + dp(10f)
        val bottom = height - paddingBottom - dp(28f)

        canvas.drawLine(left, bottom, right, bottom, axisPaint)

        if (groups.isEmpty()) return

        val maxValue = groups.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1.0) ?: 1.0
        val chartWidth = (right - left).coerceAtLeast(dp(60f))
        val groupSpace = chartWidth / groups.size
        val barGap = dp(6f)
        val barWidth = ((groupSpace - barGap * 3f) / 2f).coerceAtLeast(dp(6f))

        groups.forEachIndexed { index, group ->
            val groupStart = left + index * groupSpace
            val incomeLeft = groupStart + barGap
            val incomeRight = incomeLeft + barWidth
            val expenseLeft = incomeRight + barGap
            val expenseRight = expenseLeft + barWidth

            val incomeTop = bottom - ((group.income / maxValue).toFloat() * (bottom - top))
            val expenseTop = bottom - ((group.expense / maxValue).toFloat() * (bottom - top))

            canvas.drawRoundRect(incomeLeft, incomeTop, incomeRight, bottom, dp(3f), dp(3f), incomePaint)
            canvas.drawRoundRect(expenseLeft, expenseTop, expenseRight, bottom, dp(3f), dp(3f), expensePaint)

            val labelX = (incomeLeft + expenseRight) / 2f
            canvas.drawText(group.label, labelX, height - dp(8f), labelPaint)
        }
    }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
}

