package com.example.quran.core.design.layout

import androidx.compose.ui.unit.dp

/** Reuse the scale for layout. Keep one-off drawing geometry with the drawing. */
object Spacing {
    // Half a grid step keeps a caption visually attached to its title.
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp

    /** The margin at the sides of a page that is laid out in the calm way of the main menu: a wide margin, so nothing sits near the edge. */
    val pageSide = xl

    /** Existing compact rows reserve this much room. Use [touchTarget] for a new control. */
    val compactTarget = 44.dp

    /** Minimum interactive area for choices and field actions. The mark inside can be smaller. */
    val touchTarget = 48.dp

    /** Fields and primary actions line up when they stand together. */
    val controlHeight = 56.dp

    /** The size of the star that numbers a surah in the list. */
    val badge = 46.dp

    /** The width that reading text never exceeds, so lines stay comfortable on tablets and desktop windows. */
    val readingColumn = 640.dp

    /** From this window width on a screen counts as wide, and the side by side view is offered. */
    val wideScreenFrom = 600.dp

    /** Below this window width a screen counts as narrow: the phones of 320 dp, the narrowest the app is checked on (the bar of the reader, with three tools and a name, has no room for the name in one row there). */
    val narrowScreenBelow = 360.dp

    /** The reading column when Arabic and translation sit side by side: each half is as wide as a phone screen. */
    val sideBySideColumn = 960.dp
}
