
package com.example.petcareaisys

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GrowthChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var points: List<Pair<Long, Double>> = emptyList()

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(36, 120, 75)
        strokeWidth = 5f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val pointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(36, 120, 75)
        style = Paint.Style.FILL
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(225, 232, 225)
        strokeWidth = 1.5f
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.DKGRAY
        textSize = 27f
    }

    private val dateFormat =
        SimpleDateFormat("dd MMM", Locale.getDefault())

    fun setWeightPoints(newPoints: List<Pair<Long, Double>>) {
        points = newPoints.sortedBy { it.first }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val data = points
        if (data.isEmpty()) return

        val left = 75f
        val right = width - 25f
        val top = 35f
        val bottom = height - 55f

        if (right <= left || bottom <= top) return

        val minWeight = data.minOf { it.second }
        val maxWeight = data.maxOf { it.second }

        val range = (maxWeight - minWeight).let {
            if (it < 0.1) 1.0 else it
        }

        for (i in 0..4) {
            val y = top + (bottom - top) * i / 4f
            canvas.drawLine(left, y, right, y, gridPaint)

            val value = maxWeight - (range * i / 4.0)

            canvas.drawText(
                String.format(Locale.getDefault(), "%.1f", value),
                3f,
                y + 8f,
                textPaint
            )
        }

        val path = Path()

        val xStep = if (data.size > 1) {
            (right - left) / (data.size - 1).toFloat()
        } else {
            0f
        }

        data.forEachIndexed { index, item ->

            val x = if (data.size == 1) {
                (left + right) / 2f
            } else {
                left + index * xStep
            }

            val y = bottom -
                    ((item.second - minWeight) / range).toFloat() *
                    (bottom - top)

            if (index == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }

            canvas.drawCircle(x, y, 9f, pointPaint)
        }

        if (data.size > 1) {
            canvas.drawPath(path, linePaint)
        }

        val firstDate = dateFormat.format(Date(data.first().first))
        val lastDate = dateFormat.format(Date(data.last().first))

        canvas.drawText(firstDate, left, height - 12f, textPaint)

        if (data.size > 1) {
            val dateWidth = textPaint.measureText(lastDate)
            canvas.drawText(
                lastDate,
                right - dateWidth,
                height - 12f,
                textPaint
            )
        } else {
            val label = "One measurement recorded"
            canvas.drawText(
                label,
                left,
                height - 12f,
                textPaint
            )
        }
    }
}
