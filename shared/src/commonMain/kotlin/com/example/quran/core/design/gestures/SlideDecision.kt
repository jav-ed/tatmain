package com.example.quran.core.design.gestures

/**
 * What decides a view that slides in or out when the finger lifts, written once for the page sheets (SheetPull) and the swipe views (OverviewSlides) so that every view feels the same under the
 * thumb (owner, 2026-11-01: a third of the way, or a quick finger): a view that has come or gone [SHARE] of its way carries on, and a finger faster than [FLING_VELOCITY] decides by its direction alone.
 */
object SlideDecision {
    /** The share of its way a view must have moved to carry on (open, stay open, close or be dismissed) when the finger lifts: a third. */
    const val SHARE = 0.33f

    /** A finger lifted faster than this (pixels a second) decides alone, by the way it goes. */
    const val FLING_VELOCITY = 1_200f
}
