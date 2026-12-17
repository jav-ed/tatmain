package com.example.quran.feature.prayer.adhan.player.scene

import com.example.quran.feature.prayer.adhan.player.FlagLayout
import kotlin.math.min

/**
 * Where an app screen keeps its own room for the Al-Aqsa flag, as the cloth's hoist uniform: the pole's x and y and
 * the cloth's width and height, each a fraction of the screen. The rooms are AqsaFlag's: under the listener's header
 * on an upright screen, between the editor's heading and words. Null keeps the website's placement. A room too small
 * for the cloth puts it outside the picture, as AqsaFlag leaves it undrawn.
 */
internal fun flagRoom(flag: FlagLayout, width: Float, height: Float, smallestRoom: Float): FloatArray? {
    val tall = height > width
    return when (flag) {
        FlagLayout.Full -> null
        FlagLayout.Listener -> if (!tall) null else min(width * .19f, height * .099f).let { floatArrayOf(.046f, .11f, it / width, it / height) }
        is FlagLayout.Editor -> {
            val room = flag.wordsTop - flag.headingBottom
            if (flag.headingBottom <= 0f || room < smallestRoom) return OUT_OF_PICTURE
            val cloth = min(width * .19f, room / 1.6f)
            floatArrayOf(.046f, flag.headingBottom / height, cloth / width, cloth / height)
        }
    }
}

private val OUT_OF_PICTURE = floatArrayOf(-2f, -2f, .1f, .1f)
