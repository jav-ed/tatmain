package com.example.quran.core.design.components.controls.seek.edge

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The two gears and the end zones of the reader's edge, in pixels of a phone at density 1: the track runs 0 to 700 and its end zones are its first and last 32 px, so the steering runs from 32 to 668;
 * an ayah is 8 px in the slow gear, fast from 350 px a second, slow again under 160 after 140 ms. If this is wrong a finger cannot land on the ayah it wants, or cannot reach the end of the surah, and
 * nothing on the screen says why. Al-Baqara has 286 ayat.
 */
class EdgeSteerTest {
    private fun steer(max: Int = 286) = EdgeSteer(1, max, top = 32f, bottom = 668f, finePxPerStep = 8f, fastPxPerSecond = 350f, slowPxPerSecond = 160f, settleMillis = 140L)

    // A move every 16 ms of [stepPx]: 20 px is 1250 px a second, fast from the first move.
    private fun EdgeSteer.flick(fromY: Float, stepPx: Float, moves: Int): Float {
        var y = fromY
        var millis = 0L
        repeat(moves) { y += stepPx; millis += 16; move(y, millis) }
        return y
    }

    @Test
    fun aSlowFingerGoesAyahByAyahWhereverItIs() {
        val steer = steer()
        steer.start(y = 300f, at = 100f, millis = 0)
        // 4 px every 40 ms is 100 px a second: slow. 40 px down is five ayat.
        var millis = 0L
        repeat(10) { millis += 40; steer.move(300f + (it + 1) * 4f, millis) }
        assertTrue(steer.fine)
        assertEquals(105, steer.step())
    }

    @Test
    fun aFastFingerSpreadsTheRestOfTheSurahOverTheRoomLeftAndGoesByTens() {
        val steer = steer()
        // The thumb of ayah 143 rests half way down the track; half of the room below is half of the ayat ahead.
        steer.start(y = 350f, at = 143f, millis = 0)
        steer.flick(350f, 20f, 8)
        assertFalse(steer.fine)
        assertEquals(0, steer.step() % 10)
        assertTrue(steer.step() in 200..230, "half of the room below should be about half of the ayat ahead, it was ${steer.step()}")
    }

    @Test
    fun goingAllTheWayDownReachesTheLastAyahBeforeTheEdgeInEitherGear() {
        // Fast: the foot of the steering is the last ayah, reached at the top of the end zone.
        val fast = steer()
        fast.start(y = 350f, at = 143f, millis = 0)
        fast.flick(350f, 20f, 16)
        assertEquals(286, fast.step())
        // Slow, after a long slow drag that used the room up ayah by ayah: going into the end zone is the last ayah all the same.
        val slow = steer()
        slow.start(y = 350f, at = 143f, millis = 0)
        var y = 350f
        var millis = 0L
        while (y < 680f) { y += 4f; millis += 40; slow.move(y, millis) }
        assertTrue(slow.fine)
        assertEquals(286, slow.step())
        // And up into the upper zone is the first.
        while (y > 20f) { y -= 4f; millis += 40; slow.move(y, millis) }
        assertEquals(1, slow.step())
    }

    @Test
    fun aThumbThatRestsInTheEndZoneCanStillBeMovedBack() {
        // Ayah 280 rests low on the track, inside the lower zone: a finger that takes it and goes up must not be thrown to the last ayah.
        val steer = steer()
        steer.start(y = 680f, at = 280f, millis = 0)
        var millis = 0L
        var y = 680f
        repeat(4) { millis += 40; y -= 4f; steer.move(y, millis) }
        assertEquals(278, steer.step())
    }

    @Test
    fun aShortSurahKeepsEveryAyahInTheFastGear() {
        val steer = steer(max = 7)
        steer.start(y = 140f, at = 2f, millis = 0)
        // 200 px of the 528 below is about two of the five ayat ahead; no tens in a surah of seven.
        steer.flick(140f, 20f, 10)
        assertFalse(steer.fine)
        assertEquals(4, steer.step())
    }

    @Test
    fun aFlickThatSlowsDownZoomsInOnlyAfterItHasStayedSlow() {
        val steer = steer()
        steer.start(y = 400f, at = 200f, millis = 0)
        var y = steer.flick(400f, -20f, 5)
        var millis = 80L
        assertFalse(steer.fine)
        // A short pause is not slowness yet: the speed falls, but the gear holds for the settle time.
        millis += 60; y -= 1f; steer.move(y, millis)
        assertFalse(steer.fine)
        repeat(8) { millis += 40; y -= 1f; steer.move(y, millis) }
        assertTrue(steer.fine)
        val before = steer.step()
        // In the slow gear again, 16 px up is two ayat back, from where the fast gear left it.
        repeat(4) { millis += 40; y -= 4f; steer.move(y, millis) }
        assertEquals(before - 2, steer.step())
    }
}
