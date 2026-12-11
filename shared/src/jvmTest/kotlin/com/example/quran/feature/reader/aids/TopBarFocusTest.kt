package com.example.quran.feature.reader.aids

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The rule of the capsules at the top (R13): 24 px of reading forward sends them away, 12 px back brings them back, and a hand that rocks a little changes nothing. */
class TopBarFocusTest {
    private fun focus() = TopBarFocus(awayAfter = 24f, backAfter = 12f)

    @Test
    fun smallBackAndForthMovementsNeverToggleTheCapsules() {
        val focus = focus()
        repeat(20) {
            focus.moved(10f)
            focus.moved(-5f)
        }
        assertTrue(focus.shown, "20 small rocks should not have sent the capsules away")

        // Away, the same rocking does not bring them back.
        focus.moved(30f)
        assertFalse(focus.shown)
        repeat(20) {
            focus.moved(-5f)
            focus.moved(10f)
        }
        assertFalse(focus.shown, "20 small rocks should not have brought the capsules back")
    }

    @Test
    fun withTheModeTurnedOffNothingSendsThemAway() {
        val focus = focus().also { it.enabled = false }
        focus.moved(500f)
        assertTrue(focus.shown)
    }

    @Test
    fun readingForwardPastTheDistanceSendsThemAwayAndScrollingBackPastItsDistanceBringsThemBack() {
        val focus = focus()
        focus.moved(10f)
        focus.moved(10f)
        assertTrue(focus.shown)
        focus.moved(5f)
        assertFalse(focus.shown)

        focus.moved(-6f)
        focus.moved(-5f)
        assertFalse(focus.shown)
        focus.moved(-2f)
        assertTrue(focus.shown)
    }
}
