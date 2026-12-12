
package com.example.petcareaisys

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import kotlin.math.min

class GrowthRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = dp(13f)
        color = 0xFFE9DCCB.toInt()
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = dp(13f)
        color = 0xFFB58B63.toInt()
    }

    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF49352A.toInt()
        textAlign = Paint.Align.CENTER
        textSize = dp(25f)
        typeface = android.graphics.Typeface.create(
            "sans-serif", android.graphics.Typeface.BOLD
        )
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF887466.toInt()
        textAlign = Paint.Align.CENTER
        textSize = dp(11f)
    }

    private var progress = 0f
    private var centerValue = "--"
    private var centerLabel = "WEIGHT CHANGE"

    fun setGrowthData(percent: Float, value: String, label: String) {
        progress = percent.coerceIn(0f, 100f)
        centerValue = value
        centerLabel = label
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val side = min(width, height).toFloat()
        val stroke = dp(13f)
        val radius = side / 2f - stroke
        val cx = width / 2f
        val cy = height / 2f
        val rect = RectF(
            cx - radius, cy - radius,
            cx + radius, cy + radius
        )

        canvas.drawArc(rect, -90f, 360f, false, trackPaint)
        canvas.drawArc(rect, -90f, progress * 3.6f, false, progressPaint)

        val valueY = cy - (valuePaint.ascent() + valuePaint.descent()) / 2f
        canvas.drawText(centerValue, cx, valueY - dp(5f), valuePaint)
        canvas.drawText(centerLabel, cx, cy + dp(27f), labelPaint)
    }

    private fun dp(value: Float): Float =
        value * resources.displayMetrics.density
}
