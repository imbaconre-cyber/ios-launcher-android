package com.ioslauncher.home.glass

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import org.fossify.commons.helpers.ensureBackgroundThread
import kotlin.math.max

/**
 * Native liquid-glass renderer.
 *
 * Kyant's backdrop only refracts content that is painted inside the same Compose
 * hierarchy. The launcher grid is a plain View, so that backdrop was empty on
 * device and API < 33 fell back to a flat tint. This renderer instead samples
 * the actual wallpaper behind a surface, blurs and saturates it, then bakes the
 * frosted panel (tint, sheen, rim light) into a small bitmap that can be blitted
 * every frame. Works on API 26+, no RenderEffect required.
 */
object LiquidGlass {

    /** Longest side of the cached wallpaper. Small enough to blur fast on low-end phones. */
    private const val CACHE_LONG_SIDE = 360f
    private const val DEFAULT_TINT = 0x3AFFFFFF.toInt()

    @Volatile
    private var wallpaper: Bitmap? = null
    @Volatile
    private var screenWidth = 0
    @Volatile
    private var screenHeight = 0
    private var loading = false

    @Volatile
    var generation: Int = 0
        private set

    /** Drops the cached wallpaper, e.g. after the user changes it. */
    @Synchronized
    fun invalidate() {
        wallpaper = null
        loading = false
        generation++
    }

    /** Loads and blurs the wallpaper ahead of the first draw. Safe to call repeatedly. */
    fun preload(context: Context) {
        val appContext = context.applicationContext
        synchronized(this) {
            if (wallpaper != null || loading) return
            loading = true
        }
        ensureBackgroundThread {
            build(appContext)
        }
    }

    fun isReady(): Boolean = wallpaper != null

    fun blurred(): Bitmap? = wallpaper

    /**
     * Bakes a frosted glass panel of [width] x [height] px. [screenX]/[screenY]
     * are the panel's position on screen so the correct slice of wallpaper is
     * sampled. Returns null while the wallpaper is still being prepared.
     */
    fun renderPanel(
        context: Context,
        screenX: Int,
        screenY: Int,
        width: Int,
        height: Int,
        radius: Float,
        tint: Int = DEFAULT_TINT
    ): Bitmap? {
        val bmp = ensureBitmap(context) ?: return null
        if (width <= 0 || height <= 0) return null

        val density = context.resources.displayMetrics.density
        val out = createBitmap(width, height)
        val canvas = Canvas(out)
        val panel = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val path = Path().apply { addRoundRect(panel, radius, radius, Path.Direction.CW) }

        canvas.save()
        canvas.clipPath(path)

        // 1. Blurred, saturated wallpaper behind the surface.
        val sw = screenWidth.coerceAtLeast(1)
        val sh = screenHeight.coerceAtLeast(1)
        val kx = bmp.width / sw.toFloat()
        val ky = bmp.height / sh.toFloat()
        val src = Rect(
            (screenX * kx).toInt(),
            (screenY * ky).toInt(),
            ((screenX + width) * kx).toInt().coerceAtMost(bmp.width),
            ((screenY + height) * ky).toInt().coerceAtMost(bmp.height)
        )
        val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        if (src.width() > 0 && src.height() > 0) {
            canvas.drawBitmap(bmp, src, Rect(0, 0, width, height), bmpPaint)
        }

        // 2. Frosted white tint, brighter at the top like iOS glass.
        val tintAlpha = (tint ushr 24 and 0xFF).coerceIn(0, 255)
        val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        tintPaint.shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(
                Color.argb((tintAlpha * 1.15f).toInt().coerceAtMost(255), 0xFF, 0xFF, 0xFF),
                Color.argb((tintAlpha * 0.4f).toInt(), 0xFF, 0xFF, 0xFF)
            ),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(panel, tintPaint)

        // 3. Soft specular highlight in the upper-left corner.
        val glow = Paint(Paint.ANTI_ALIAS_FLAG)
        glow.shader = RadialGradient(
            width * 0.30f,
            height * 0.02f,
            max(width, height) * 0.75f,
            Color.argb(0x3A, 0xFF, 0xFF, 0xFF),
            Color.argb(0x00, 0xFF, 0xFF, 0xFF),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(panel, glow)

        // 4. Bottom inner shade gives the surface depth.
        val shade = Paint(Paint.ANTI_ALIAS_FLAG)
        shade.shader = LinearGradient(
            0f, height * 0.72f, 0f, height.toFloat(),
            intArrayOf(
                Color.argb(0x00, 0x00, 0x00, 0x00),
                Color.argb(0x12, 0x00, 0x00, 0x00)
            ),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(panel, shade)
        canvas.restore()

        // 5. Rim light: bright hairline at the top, fading to nearly nothing at
        //    the bottom. This is what reads as "glass" over any wallpaper.
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1f, density * 1.15f)
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(
                    Color.argb(0xB0, 0xFF, 0xFF, 0xFF),
                    Color.argb(0x38, 0xFF, 0xFF, 0xFF),
                    Color.argb(0x10, 0xFF, 0xFF, 0xFF)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val inset = rim.strokeWidth / 2f
        val rimRadius = (radius - inset).coerceAtLeast(0f)
        canvas.drawRoundRect(
            RectF(inset, inset, width - inset, height - inset),
            rimRadius,
            rimRadius,
            rim
        )

        return out
    }

    /** Draws the cached wallpaper as a full-bleed blurred background (app drawer). */
    fun drawBackdrop(canvas: Canvas, context: Context, bounds: Rect, scrimColor: Int) {
        val bmp = ensureBitmap(context)
        if (bmp != null) {
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
            canvas.drawBitmap(bmp, null, bounds, paint)
        } else {
            fallbackGradient(canvas, context, bounds)
        }
        canvas.drawColor(scrimColor)
    }

    @Synchronized
    private fun ensureBitmap(context: Context): Bitmap? {
        wallpaper?.let { return it }
        // Block until preload finishes (single wallpaper-sized blur), instead of
        // returning an empty panel and leaving the dock without glass.
        loading = true
        val bmp = build(context.applicationContext)
        loading = false
        return bmp
    }

    @Synchronized
    private fun build(context: Context): Bitmap? {
        wallpaper?.let { return it }
        val metrics = context.resources.displayMetrics
        screenWidth = max(metrics.widthPixels, 1)
        screenHeight = max(metrics.heightPixels, 1)
        val scale = CACHE_LONG_SIDE / max(screenWidth, screenHeight).toFloat()
        val targetW = max((screenWidth * scale).toInt(), 1)
        val targetH = max((screenHeight * scale).toInt(), 1)

        val source = runCatching {
            val wm = WallpaperManager.getInstance(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                wm.getBitmap()
            } else {
                wm.drawable?.toBitmap()
            }
        }.getOrNull()

        val out = createBitmap(targetW, targetH)
        val canvas = Canvas(out)
        if (source != null && source.width > 0 && source.height > 0) {
            // Center-crop the wallpaper onto the screen-shaped cache bitmap.
            val cover = max(
                targetW / source.width.toFloat(),
                targetH / source.height.toFloat()
            )
            val drawW = source.width * cover
            val drawH = source.height * cover
            val left = (targetW - drawW) / 2f
            val top = (targetH - drawH) / 2f

            val vibrance = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(vibrancyMatrix())
            }
            canvas.drawBitmap(
                source,
                null,
                RectF(left, top, left + drawW, top + drawH),
                vibrance
            )
            boxBlur(out, max((targetW * 0.028f).toInt(), 4))
        } else {
            fallbackGradient(canvas, context, Rect(0, 0, targetW, targetH))
        }

        wallpaper = out
        return out
    }

    private fun vibrancyMatrix(): ColorMatrix {
        val saturation = ColorMatrix().apply { setSaturation(1.75f) }
        val lift = ColorMatrix(
            floatArrayOf(
                1.05f, 0f, 0f, 0f, 4f,
                0f, 1.05f, 0f, 0f, 4f,
                0f, 0f, 1.05f, 0f, 4f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        saturation.postConcat(lift)
        return saturation
    }

    private fun fallbackGradient(canvas: Canvas, context: Context, bounds: Rect) {
        val primary = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                WallpaperManager.getInstance(context)
                    .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)?.primaryColor
            } else {
                null
            }
        }.getOrNull() ?: 0xFF3A4A6B.toInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            bounds.left.toFloat(), bounds.top.toFloat(),
            bounds.left.toFloat(), bounds.bottom.toFloat(),
            intArrayOf(
                lighten(primary, 1.25f),
                primary,
                darken(primary, 0.55f)
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(bounds, paint)
    }

    private fun lighten(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt().coerceAtMost(255),
        (Color.green(color) * factor).toInt().coerceAtMost(255),
        (Color.blue(color) * factor).toInt().coerceAtMost(255)
    )

    private fun darken(color: Int, factor: Float): Int = lighten(color, factor)

    /**
     * Two-pass box blur (a decent Gaussian approximation) done on the small
     * cached bitmap, not on the full-resolution wallpaper.
     */
    private fun boxBlur(bitmap: Bitmap, radius: Int) {
        if (radius < 1) return
        val w = bitmap.width
        val h = bitmap.height
        if (w < 2 || h < 2) return
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val temp = IntArray(w * h)
        repeat(2) {
            blurHorizontal(pixels, temp, w, h, radius)
            blurVertical(temp, pixels, w, h, radius)
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun blurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
        val div = radius * 2 + 1
        for (y in 0 until h) {
            val row = y * w
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            for (i in -radius..radius) {
                val c = src[row + i.coerceIn(0, w - 1)]
                a += c ushr 24 and 0xFF
                r += c ushr 16 and 0xFF
                g += c ushr 8 and 0xFF
                b += c and 0xFF
            }
            for (x in 0 until w) {
                dst[row + x] = ((a / div) shl 24) or
                        ((r / div) shl 16) or
                        ((g / div) shl 8) or
                        (b / div)
                val out = src[row + (x - radius).coerceAtLeast(0)]
                val incoming = src[row + (x + radius + 1).coerceAtMost(w - 1)]
                a += (incoming ushr 24 and 0xFF) - (out ushr 24 and 0xFF)
                r += (incoming ushr 16 and 0xFF) - (out ushr 16 and 0xFF)
                g += (incoming ushr 8 and 0xFF) - (out ushr 8 and 0xFF)
                b += (incoming and 0xFF) - (out and 0xFF)
            }
        }
    }

    private fun blurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
        val div = radius * 2 + 1
        for (x in 0 until w) {
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            for (i in -radius..radius) {
                val c = src[i.coerceIn(0, h - 1) * w + x]
                a += c ushr 24 and 0xFF
                r += c ushr 16 and 0xFF
                g += c ushr 8 and 0xFF
                b += c and 0xFF
            }
            for (y in 0 until h) {
                dst[y * w + x] = ((a / div) shl 24) or
                        ((r / div) shl 16) or
                        ((g / div) shl 8) or
                        (b / div)
                val out = src[(y - radius).coerceAtLeast(0) * w + x]
                val incoming = src[(y + radius + 1).coerceAtMost(h - 1) * w + x]
                a += (incoming ushr 24 and 0xFF) - (out ushr 24 and 0xFF)
                r += (incoming ushr 16 and 0xFF) - (out ushr 16 and 0xFF)
                g += (incoming ushr 8 and 0xFF) - (out ushr 8 and 0xFF)
                b += (incoming and 0xFF) - (out and 0xFF)
            }
        }
    }
}
