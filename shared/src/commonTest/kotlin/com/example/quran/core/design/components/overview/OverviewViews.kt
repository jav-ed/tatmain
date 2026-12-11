package com.example.quran.core.design.components.overview

import com.example.quran.core.design.gestures.FingerDirection

/** The views of the screen in the tests of the overviews, named for what the home puts on its four ways. [Saved] has no full page, as Yours has none on the home. */
internal enum class Shown { Times, Surahs, Months, Menu, Saved }

/** What each way brings on the screen of these tests: the choice of the home as it is set at first. */
internal val bringsByDefault: (FingerDirection) -> Shown? = { direction ->
    when (direction) {
        FingerDirection.Up -> Shown.Times
        FingerDirection.Right -> Shown.Surahs
        FingerDirection.Left -> Shown.Months
        FingerDirection.Down -> Shown.Menu
    }
}
