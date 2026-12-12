
package com.example.petcareaisys

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

class PawSpinWheelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    val segments = listOf(
        "PLAY",
        "ZOOMIES",
        "PET FACT",
        "WALK",
        "TOY TIME",
        "CUDDLES",
        "TRAINING",
        "TREAT",
        "PHOTO",
        "GROOM",
        "SURPRISE",
        "PAW POWER"
    )

    private val colors = listOf(
        Color.rgb(239, 112, 91),
        Color.rgb(255, 183, 77),
        Color.rgb(75, 150, 111),
        Color.rgb(91, 153, 210),
        Color.rgb(174, 123, 190),
        Color.rgb(236, 145, 173),
        Color.rgb(54, 112, 85),
        Color.rgb(220, 164, 85),
        Color.rgb(83, 157, 164),
        Color.rgb(202, 104, 77),
        Color.rgb(117, 137, 190),
        Color.rgb(143, 169, 100)
    )

    private val wheelPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(
            Typeface.DEFAULT,
            Typeface.BOLD
        )
    }

    private val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
    }

    private val centerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(36, 84, 61)
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }

    var rotationAngle = 0f
        set(value) {
            field = value
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val size = minOf(width, height).toFloat()
        val radius = size * 0.47f
        val centerX = width / 2f
        val centerY = height / 2f

        val rect = RectF(
            centerX - radius,
            centerY - radius,
            centerX + radius,
            centerY + radius
        )

        val sweep = 360f / segments.size

        // Draw wheel sections
        segments.forEachIndexed { index, label ->

            wheelPaint.color = colors[index]

            canvas.drawArc(
                rect,
                index * sweep,
                sweep,
                true,
                wheelPaint
            )

            canvas.drawArc(
                rect,
                index * sweep,
                sweep,
                true,
                linePaint
            )

            // Place each label at its own section center.
            val angle = Math.toRadians(
                (index * sweep + sweep / 2f).toDouble()
            )

            val textRadius = radius * 0.70f

            val x = centerX +
                    (textRadius * cos(angle)).toFloat()

            val y = centerY +
                    (textRadius * sin(angle)).toFloat()

            canvas.save()

            // Rotate label along its section direction.
            canvas.rotate(
                index * sweep + sweep / 2f + 90f,
                x,
                y
            )

            textPaint.color = Color.WHITE
            textPaint.textSize = size * 0.035f

            canvas.drawText(
                label,
                x,
                y + textPaint.textSize / 3f,
                textPaint
            )

            canvas.restore()
        }

        // Center circle
        canvas.drawCircle(
            centerX,
            centerY,
            radius * 0.17f,
            centerPaint
        )

        canvas.drawCircle(
            centerX,
            centerY,
            radius * 0.17f,
            centerBorderPaint
        )

        textPaint.color = Color.rgb(36, 84, 61)
        textPaint.textSize = size * 0.075f

        canvas.drawText(
            "🐾",
            centerX,
            centerY + textPaint.textSize * 0.34f,
            textPaint
        )
    }
}
