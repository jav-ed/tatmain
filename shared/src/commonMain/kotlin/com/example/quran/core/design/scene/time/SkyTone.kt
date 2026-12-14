package com.example.quran.core.design.scene.time

import androidx.compose.ui.graphics.Color

/**
 * The light of one moment: the colors of the sky and of the two lands, the sun or the moon, and two numbers that say what the light does to a picture. [night] is 1 in the dark of the
 * night (the stars show) and 0 from the dawn on; [lit] is how much daylight the land receives, 0 at night and 1 at noon. The scene is drawn in these colors, never in the theme's, because
 * the picture is the one thing the reader's theme does not change: a dusk is a dusk in Light and in Dark.
 */
class SkyTone(
    /** The sky at the top of the screen and, further down, at the horizon: the sky is a vertical blend of the two. */
    val top: Color,
    val horizon: Color,
    /** The two lands, the far one lighter than the near one (the two dunes of the desert). */
    val farLand: Color,
    val nearLand: Color,
    /** The sun, and the moon too. */
    val body: Color,
    val night: Float,
    val lit: Float,
    /** How much of the stars shows: the night, less what a cloudy sky hides ([overcast]). */
    val stars: Float = night,
    internal val cloudCover: Float = 0f,
    private val middle: Color? = null,
    private val lowerSky: Color? = null,
) {
    // A band of rose at twilight, blue haze by day. The ink finder samples the same stops as the canvas.
    internal val haze: Color by lazy {
        if (middle != null) return@lazy middle
        val warmth = ((horizon.red - horizon.blue) * 2f).coerceIn(0f, 1f)
        val glow = mixed(Color(0xff91d8eb), Color(0xffed8593), warmth)
        mixed(mixed(top, horizon, .60f), glow, (.16f + .27f * warmth) * (1f - night) * (1f - cloudCover))
    }

    internal val afterglow: Color by lazy { lowerSky ?: mixed(haze, horizon, .5f) }

    /** The color of the sky [share] of the way down the screen, for a picture whose horizon is at [horizonShare]: the sky blends from [top] at the top to [horizon] there. */
    fun skyAt(share: Float, horizonShare: Float): Color {
        val at = (share / horizonShare).coerceIn(0f, 1f)
        return if (at <= HAZE_STOP) mixed(top, haze, at / HAZE_STOP)
        else if (at <= GLOW_STOP) mixed(haze, afterglow, (at - HAZE_STOP) / (GLOW_STOP - HAZE_STOP))
        else mixed(afterglow, horizon, (at - GLOW_STOP) / (1f - GLOW_STOP))
    }

    /**
     * A color of a picture's own (a tree, a hill) under this light: the less lit the day, the more it sinks toward the near land, and a little of the horizon's glow lies over it while
     * it is not night. The dunes and the oasis take their land colors from the tone itself and need no shading.
     */
    fun shade(color: Color): Color = mixed(mixed(color, nearLand, DARKEN_TOWARDS_NEAR * (1f - lit)), horizon, GLOW_FROM_HORIZON * (1f - night))

    /**
     * The same light under a sky of weather ([grayness], 0 to 1): the color goes out of the sky and the lands and they sink toward a blue grey, the stars are hidden, and the sun and the moon keep
     * their color (the picture dims them). Rain and snow bring their own sky this way, so they never fall under a bright one.
     */
    fun overcast(grayness: Float): SkyTone {
        if (grayness <= 0f) return this
        fun grey(color: Color): Color {
            val luma = LUMA_RED * color.red + LUMA_GREEN * color.green + LUMA_BLUE * color.blue
            return mixed(mixed(color, Color(luma, luma, luma), GRAY_SHARE * grayness), OVERCAST_BLUE, BLUE_SHARE * grayness * (1f - night))
        }
        return SkyTone(grey(top), grey(horizon), grey(farLand), grey(nearLand), body, night, lit, stars * (1f - grayness), cloudCover = grayness, middle = middle?.let(::grey), lowerSky = lowerSky?.let(::grey))
    }

    companion object {
        val Night = SkyTone(Color(0xFF040C22), Color(0xFF527897), Color(0xFF284464), Color(0xFF0C1C33),
            Color(0xFFFFE9B3), night = 1f, lit = 0f, middle = Color(0xFF172F60), lowerSky = Color(0xFF2C5081))
        val Dawn = SkyTone(Color(0xFF1F2C4C), Color(0xFFC98A74), Color(0xFF5A4C6A), Color(0xFF33304F), Color(0xFFF3C98B), night = 0f, lit = 0.5f)
        val Day = SkyTone(Color(0xFF6FA8D0), Color(0xFFEAF1EA), Color(0xFFD8C493), Color(0xFFC4A56B), Color(0xFFFFF6D2), night = 0f, lit = 1f)
        val Afternoon = SkyTone(Color(0xFF7DA6C9), Color(0xFFF0DDB2), Color(0xFFD3B070), Color(0xFFBC9552), Color(0xFFFFE7A8), night = 0f, lit = 0.95f)
        val Dusk = SkyTone(Color(0xFF171E3D), Color(0xFFFFD294), Color(0xFF92526A), Color(0xFF2B243D),
            Color(0xFFFFF2BA), night = 0f, lit = .42f, middle = Color(0xFF84618A), lowerSky = Color(0xFFF69072))

        /** The calm sky of a reader whose prayer times are not known: it is no hour of the day, so it has no stars and the land is half lit. */
        val Unset = SkyTone(Color(0xFF2A3944), Color(0xFF5E727B), Color(0xFF42555D), Color(0xFF2B3C44), Color(0xFFE4D9B4), night = 0f, lit = 0.5f)
    }
}

internal fun mixed(a: SkyTone, b: SkyTone, share: Float): SkyTone = SkyTone(
    top = mixed(a.top, b.top, share),
    horizon = mixed(a.horizon, b.horizon, share),
    farLand = mixed(a.farLand, b.farLand, share),
    nearLand = mixed(a.nearLand, b.nearLand, share),
    body = mixed(a.body, b.body, share),
    night = a.night + (b.night - a.night) * share,
    lit = a.lit + (b.lit - a.lit) * share,
    stars = a.stars + (b.stars - a.stars) * share,
    cloudCover = a.cloudCover + (b.cloudCover - a.cloudCover) * share,
    middle = mixed(a.haze, b.haze, share),
    lowerSky = mixed(a.afterglow, b.afterglow, share),
)

internal const val HAZE_STOP = .50f
internal const val GLOW_STOP = .72f
private const val DARKEN_TOWARDS_NEAR = 0.8f
private const val GLOW_FROM_HORIZON = 0.15f

// The grey of a cloudy sky: the share of the color that becomes a grey of the same lightness, the share that sinks toward a blue grey (less at night, when the sky is dark anyway), and the weights of the lightness.
private const val GRAY_SHARE = 0.7f
private const val BLUE_SHARE = 0.2f
private const val LUMA_RED = 0.3f
private const val LUMA_GREEN = 0.59f
private const val LUMA_BLUE = 0.11f
private val OVERCAST_BLUE = Color(0xFF586270)
