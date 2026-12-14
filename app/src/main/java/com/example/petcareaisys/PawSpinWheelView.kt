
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
        "PLAY", "ZOOMIES", "PET FACT", "WALK",
        "TOY TIME", "CUDDLES", "TRAINING", "TREAT",
        "PHOTO", "GROOM", "SURPRISE", "PAW POWER"
    )

    private val colors = listOf(
        Color.rgb(129, 70, 80),
        Color.rgb(166, 109, 118),
        Color.rgb(220, 164, 145),
        Color.rgb(190, 125, 105),
        Color.rgb(117, 77, 70),
        Color.rgb(199, 145, 139),
        Color.rgb(143, 91, 95),
        Color.rgb(224, 180, 155),
        Color.rgb(157, 105, 105),
        Color.rgb(184, 131, 118),
        Color.rgb(111, 65, 75),
        Color.rgb(204, 155, 145)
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
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(248, 237, 225)
    }

    private val centerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(89, 70, 61)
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

        // IMPORTANT: Apply rotation to the complete wheel.
        canvas.save()
        canvas.rotate(rotationAngle, centerX, centerY)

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

            val angle = Math.toRadians(
                (index * sweep + sweep / 2f).toDouble()
            )

            val textRadius = radius * 0.70f

            val x = centerX +
                    (textRadius * cos(angle)).toFloat()

            val y = centerY +
                    (textRadius * sin(angle)).toFloat()

            canvas.save()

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

        textPaint.color = Color.rgb(129, 70, 80)
        textPaint.textSize = size * 0.075f

        canvas.drawText(
            "🐾",
            centerX,
            centerY + textPaint.textSize * 0.34f,
            textPaint
        )

        canvas.restore()
    }
}
