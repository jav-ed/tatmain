package com.example.quran.core.design.scene.time

/**
 * The smooth step from 0 to 1: slow at both ends, so a blend or a fade eases in and out instead of starting and stopping at once. A [share] outside 0 to 1 is held at the nearer end. The
 * colors of the sky, the stars under the date, the things that fall in under it and the shadow of the sundial all ease the same way.
 */
internal fun smoothStep(share: Float): Float {
    val s = share.coerceIn(0f, 1f)
    return s * s * (3f - 2f * s)
}
