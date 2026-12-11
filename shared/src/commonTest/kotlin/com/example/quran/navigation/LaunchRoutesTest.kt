package com.example.quran.navigation

import com.example.quran.core.model.AyahRef
import kotlin.test.Test
import kotlin.test.assertEquals

/** Where the app opens: the first-run page on the very first launch, the place the reader stopped at after that, the main menu otherwise. The main menu is under all of them. */
class LaunchRoutesTest {
    @Test
    fun theVeryFirstLaunchShowsTheWelcomeOverTheHome() {
        assertEquals(listOf(HomePage, Welcome), routesAfterLaunch(lastPosition = null, firstRun = true))
    }

    @Test
    fun aReaderWhoSawTheWelcomeOpensTheHome() {
        assertEquals(listOf(HomePage), routesAfterLaunch(lastPosition = null, firstRun = false))
    }

    @Test
    fun aReaderWhoStoppedSomewhereOpensThereWithTheHomeUnderIt() {
        assertEquals(listOf(HomePage, Reader(2, 34)), routesAfterLaunch(AyahRef(2, 34), firstRun = false))
    }
}
