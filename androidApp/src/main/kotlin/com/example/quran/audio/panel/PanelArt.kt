package com.example.quran.audio.panel

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import kotlin.math.max
import kotlin.math.pow

/** Every byte travels to the system's process with each new title, so the square is no larger than Android keeps it (320 dp, three times as dense). Smaller, the photograph turned soft. */
internal const val PANEL_SIDE = 960

private const val GOLD = 0xffd9b45a.toInt()
private const val GROUND_TOP = 0xff102c28.toInt()
private const val GROUND_FOOT = 0xff091412.toInt()

// Against the shadow of a Samsung, tried on its measured values with Andalusia by night.
private const val LIFT_TOP = 3f
private const val LIFT_FOOT = 5f
private const val LIFT_PHOTO = 1.35f
private const val BAND_TOP = .29f
private const val OPAQUE = 0xff000000.toInt()

/**
 * Where the photograph stands in the square, as shares of its side. The phone puts its words and buttons over the picture and cuts the square to a band through its middle, so the free place is
 * another one on each design. Seen on a Galaxy S24+ (Android 17) and on Google's own Android 14, 2026-12-22.
 */
internal enum class PhotoPlace(val x: Float, val y: Float, val radius: Float, val shadow: Boolean = false) {
    /**
     * Samsung centres its title and its three buttons: above the title, on the same axis. It lays a shadow over every picture that leaves a third of the light at the top of the card and an eighth
     * at its foot, so the free corner beside the buttons, where the photograph stood first, made a white garment nearly black. [shadow] has the picture lifted beforehand ([lifted]).
     */
    AboveTheTitle(.5f, .344f, .038f, shadow = true),

    /** Google's card, which most other makers keep: left of the pause button, right of the title. */
    BeforePause(.735f, .51f, .066f);

    companion object {
        fun here(): PhotoPlace = if (Build.MANUFACTURER.equals("samsung", ignoreCase = true)) AboveTheTitle else BeforePause
    }
}

/**
 * The square behind the words and buttons of the media panel: the scene, and the photograph in a gold ring at its [place] (owner, 2026-12-22, option C). The photograph is only 300 pixels wide:
 * filling the card it turned soft, and the title ran across the face.
 *
 * [focus] is the part of a wide [landscape] that must stay in the square, null for its middle. No landscape gives the app's own dark green.
 */
internal fun panelArt(landscape: Bitmap?, focus: Pair<Float, Float>?, photo: Bitmap?, place: PhotoPlace = PhotoPlace.here()): Bitmap {
    val side = PANEL_SIDE.toFloat()
    val art = Bitmap.createBitmap(PANEL_SIDE, PANEL_SIDE, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(art)
    if (landscape == null) {
        canvas.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 0f, side, GROUND_TOP, GROUND_FOOT, Shader.TileMode.CLAMP) })
    } else {
        val zoom = max(side / landscape.width, side / landscape.height)
        val x = (side - landscape.width * zoom) * (focus?.first ?: .5f)
        val y = (side - landscape.height * zoom) * (focus?.second ?: .5f)
        canvas.drawBitmap(landscape, null, RectF(x, y, x + landscape.width * zoom, y + landscape.height * zoom), smooth())
    }
    if (place.shadow) art.lift(LIFT_TOP, LIFT_FOOT)
    if (photo != null) {
        val shown = if (place.shadow) photo.copy(Bitmap.Config.ARGB_8888, true).apply { lift(LIFT_PHOTO, LIFT_PHOTO) } else photo
        canvas.ringed(shown, side * place.x, side * place.y, side * place.radius)
        if (shown !== photo) shown.recycle()
    }
    return art
}

private fun Canvas.ringed(photo: Bitmap, x: Float, y: Float, radius: Float) {
    drawCircle(x, y, radius * 1.11f, smooth().apply { color = GOLD })
    drawCircle(x, y, radius * 1.055f, smooth().apply { color = GROUND_FOOT })
    save()
    clipPath(Path().apply { addCircle(x, y, radius, Path.Direction.CW) })
    drawBitmap(photo, null, RectF(x - radius, y - radius, x + radius, y + radius), smooth())
    restore()
}

/**
 * Brightens the picture by the light it will lose: dark parts rise most, white stays white and every colour keeps its tone. [top] and [foot] are the strengths at the upper and lower edge of the band the
 * phone shows; 1 changes nothing.
 */
private fun Bitmap.lift(top: Float, foot: Float) {
    val row = IntArray(width)
    val gains = FloatArray(256)
    for (y in 0 until height) {
        val share = ((y / height.toFloat() - BAND_TOP) / (1 - 2 * BAND_TOP)).coerceIn(0f, 1f)
        val power = top + (foot - top) * share
        for (level in 1..255) gains[level] = (1 - (1 - level / 255f).pow(power)) * 255f / level
        getPixels(row, 0, width, 0, y, width, 1)
        for (x in row.indices) {
            val pixel = row[x]
            val red = pixel shr 16 and 255
            val green = pixel shr 8 and 255
            val blue = pixel and 255
            val gain = gains[max(red, max(green, blue))]
            row[x] = (pixel and OPAQUE) or ((red * gain).toInt() shl 16) or ((green * gain).toInt() shl 8) or (blue * gain).toInt()
        }
        setPixels(row, 0, width, 0, y, width, 1)
    }
}

private fun smooth() = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
