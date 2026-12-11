package com.ioslauncher.home.glass

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable

/**
 * Full-bleed blurred wallpaper behind the app drawer and the widgets sheet.
 * Unlike a Compose backdrop, this samples the real wallpaper so it renders the
 * same on every Android version down to API 26.
 */
class LiquidGlassBackdropDrawable(
    context: Context,
    private val scrimColor: Int
) : Drawable() {

    private val appContext = context.applicationContext

    override fun draw(canvas: Canvas) {
        LiquidGlass.drawBackdrop(canvas, appContext, bounds, scrimColor)
    }

    override fun setAlpha(alpha: Int) {
        // The scrim already carries its own alpha; the drawer never fades itself.
    }

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
