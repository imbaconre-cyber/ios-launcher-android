package com.ioslauncher.home.extensions

import android.graphics.Color
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import com.ioslauncher.home.glass.LiquidGlassBackdropDrawable
import org.fossify.commons.extensions.getProperBackgroundColor

fun View.animateScale(
    from: Float,
    to: Float,
    duration: Long,
) = animate()
    .scaleX(to)
    .scaleY(to)
    .setDuration(duration)
    .setInterpolator(AccelerateDecelerateInterpolator())
    .withStartAction {
        scaleX = from
        scaleY = from
    }

/**
 * iOS-style app drawer background: the real wallpaper, blurred and saturated,
 * with a theme-coloured scrim so labels stay readable in both light and dark
 * themes. Replaces the old flat fill (and the empty Compose backdrop).
 */
fun View.setupDrawerBackground() {
    val themeBackground = context.getProperBackgroundColor()
    val scrim = Color.argb(
        0x8A,
        Color.red(themeBackground),
        Color.green(themeBackground),
        Color.blue(themeBackground)
    )
    background = LiquidGlassBackdropDrawable(context, scrim)
}
