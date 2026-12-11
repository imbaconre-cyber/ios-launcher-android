package com.ioslauncher.home.glass

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.widget.TextView

/**
 * Text view that paints a real frosted-glass capsule behind its text. Used for
 * the iOS-style Search pill above the dock.
 */
class LiquidGlassTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : TextView(context, attrs, defStyleAttr) {

    private val location = IntArray(2)
    private val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x33FFFFFF
    }
    private var glass: Bitmap? = null
    private var glassKey: String = ""
    private var glassGeneration: Int = -1

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        glass = null
    }

    override fun onDraw(canvas: Canvas) {
        if (width > 0 && height > 0) {
            getLocationOnScreen(location)
            val key = "${width}x${height}@${location[0]},${location[1]}"
            if (glass == null || key != glassKey || glassGeneration != LiquidGlass.generation) {
                glass = LiquidGlass.renderPanel(
                    context,
                    location[0],
                    location[1],
                    width,
                    height,
                    height / 2f,
                    tint = 0x38FFFFFF
                )
                glassKey = key
                glassGeneration = LiquidGlass.generation
            }

            val panel = glass
            if (panel != null) {
                canvas.drawBitmap(panel, 0f, 0f, null)
            } else {
                canvas.drawRoundRect(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    height / 2f, height / 2f, fallbackPaint
                )
            }
        }
        super.onDraw(canvas)
    }
}
