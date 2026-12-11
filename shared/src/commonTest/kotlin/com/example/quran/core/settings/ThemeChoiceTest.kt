package com.example.quran.core.settings

import com.example.quran.core.design.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// What a tap on the theme page does to the saved choice: a wrong mapping would change a reader's look without a word.
class ThemeChoiceTest {
    @Test
    fun turningTheSwitchKeepsTheLook() {
        val following = ReadingSettings()
        assertEquals(AppTheme.InkNight, following.withMode(ThemeMode.Dark).theme)
        assertEquals(AppTheme.Ink, following.withMode(ThemeMode.Dark).withMode(ThemeMode.Light).theme)
    }

    @Test
    fun aClassicPaletteKeepsItsBrightnessAndIsFoundAgain() {
        val sepia = ReadingSettings().withMode(ThemeMode.Light).withTheme(AppTheme.Sepia)
        val night = sepia.withMode(ThemeMode.Dark)
        // No dark palette picked yet: Dark, never Sepia drawn dark.
        assertEquals(AppTheme.Dark, night.theme)
        assertEquals(AppTheme.Sepia, night.withMode(ThemeMode.Light).theme)
        val following = sepia.withMode(ThemeMode.Follow)
        assertEquals(AppTheme.Sepia to AppTheme.Dark, following.lightTheme to following.darkTheme)
    }

    @Test
    fun whileFollowingThePhoneBothFacesAreOfOneLook() {
        val olive = ReadingSettings().withTheme(AppTheme.Olive)
        assertEquals(AppTheme.Olive to AppTheme.Dark, olive.lightTheme to olive.darkTheme)
        val ink = olive.withTheme(AppTheme.InkNight)
        assertEquals(AppTheme.Ink to AppTheme.InkNight, ink.lightTheme to ink.darkTheme)
    }
}
