package com.example.quran.core.settings

import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.themes.Look

/** The switch beside the looks: which face is drawn. The words are the reader's; they differ from the names of the palettes on the same page. */
enum class ThemeMode(val label: String) { Light("Always light"), Dark("Always dark"), Follow("Follow the phone") }

val ReadingSettings.themeMode: ThemeMode
    get() = when {
        followSystem -> ThemeMode.Follow
        theme.colors.isDark -> ThemeMode.Dark
        else -> ThemeMode.Light
    }

/** The look the reader has chosen. While following the phone both faces are of one look, see [withTheme]. */
val ReadingSettings.look: Look get() = if (followSystem) lightTheme.look else theme.look

/** The same look with the switch turned. */
fun ReadingSettings.withMode(mode: ThemeMode): ReadingSettings {
    val light = face(look, dark = false)
    val dark = face(look, dark = true)
    return when (mode) {
        ThemeMode.Light -> copy(followSystem = false, theme = light)
        ThemeMode.Dark -> copy(followSystem = false, theme = dark)
        ThemeMode.Follow -> copy(followSystem = true, lightTheme = light, darkTheme = dark)
    }
}

/** The reader picked one face of a look. While following the phone the face for the other brightness comes from the same look. */
fun ReadingSettings.withTheme(picked: AppTheme): ReadingSettings {
    val dark = picked.colors.isDark
    if (!followSystem) {
        // The classic pick is also kept as the pick of its brightness, so turning the switch and back finds it again.
        val classic = picked.look == Look.Classic
        return copy(theme = picked, lightTheme = if (classic && !dark) picked else lightTheme, darkTheme = if (classic && dark) picked else darkTheme)
    }
    val other = face(picked.look, !dark)
    return if (dark) copy(darkTheme = picked, lightTheme = other) else copy(lightTheme = picked, darkTheme = other)
}

// The face of a look for a light or a dark page. A classic palette is one face: the reader's own pick of that brightness, and Light or Dark until they have picked one.
private fun ReadingSettings.face(look: Look, dark: Boolean): AppTheme = when (look) {
    Look.Ink -> if (dark) AppTheme.InkNight else AppTheme.Ink
    Look.Classic -> theme.takeIf { !followSystem && it.look == Look.Classic && it.colors.isDark == dark }
        ?: (if (dark) darkTheme else lightTheme).takeIf { it.look == Look.Classic }
        ?: if (dark) AppTheme.Dark else AppTheme.Light
}
