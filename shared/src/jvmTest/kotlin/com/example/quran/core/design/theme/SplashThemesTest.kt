package com.example.quran.core.design.theme

import androidx.compose.ui.graphics.toArgb
import java.io.File
import kotlin.test.Test
import kotlin.test.fail

/**
 * Android draws its splash (the drop on a plain page) before the app can read the reader's theme. The app tells the system the theme
 * for the next start (MainActivity.matchSplashTo, Android 13 and newer), and these styles give each theme its page and drop. They are
 * written from [AppTheme], the one source of the colours: when a theme is added or retuned this test fails and leaves the new files
 * in build/splash_themes, to be copied over the old ones (Design/Navigation/loading_Screen.md).
 */
class SplashThemesTest {
    private val res = File("../androidApp/src/main/res")
    private val written = File("build/splash_themes")

    @Test
    fun theSplashStylesFollowTheThemes() {
        val stale = listOf("values", "values-night").filter { folder ->
            val expected = splashThemes(night = folder == "values-night")
            val file = File(res, "$folder/splash_themes.xml")
            if (file.isFile && file.readText() == expected) return@filter false
            File(written, folder).mkdirs()
            File(written, "$folder/splash_themes.xml").writeText(expected)
            true
        }
        if (stale.isNotEmpty()) fail(
            "The splash styles in ${stale.joinToString { "$it/splash_themes.xml" }} do not match AppTheme. The right files are in " +
                "shared/${written.path}: copy them to androidApp/src/main/res/<folder>/splash_themes.xml",
        )
    }
}

private fun hex(color: androidx.compose.ui.graphics.Color) = "#%08X".format(color.toArgb())

// One style per theme for a reader who chose it, and one per pair of light and dark theme for a reader who follows the phone:
// that style is written twice, its light theme here and its dark theme in values-night, and the system picks by its own setting.
// Splash_Default is the pair of a new install (ReadingSettings), the parent of Theme.Tatmain: the splash before any choice is known.
private fun splashThemes(night: Boolean): String = buildString {
    appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
    appendLine("<!-- Written from AppTheme by SplashThemesTest (shared jvmTest), do not edit by hand. -->")
    appendLine("""<resources xmlns:tools="http://schemas.android.com/tools">""")
    if (!night) for (theme in AppTheme.entries) {
        appendLine("""    <color name="splash_paper_${theme.name}">${hex(theme.palette.paper)}</color>""")
        appendLine("""    <color name="splash_ink_${theme.name}">${hex(theme.palette.ink)}</color>""")
    }
    if (!night) for (theme in AppTheme.entries) style("Splash_${theme.name}", theme)
    val (light, dark) = AppTheme.entries.partition { !it.colors.isDark }
    for (l in light) for (d in dark) style("Splash_Follow_${l.name}_${d.name}", if (night) d else l)
    val fresh = com.example.quran.core.settings.ReadingSettings()
    style("Splash_Default", if (night) fresh.darkTheme else fresh.lightTheme)
    appendLine("</resources>")
}

private fun StringBuilder.style(name: String, theme: AppTheme) {
    appendLine("""    <style name="$name" parent="Theme.Tatmain.Window">""")
    appendLine("""        <item name="android:windowBackground">@color/splash_paper_${theme.name}</item>""")
    appendLine("""        <item name="android:windowSplashScreenBackground" tools:targetApi="s">@color/splash_paper_${theme.name}</item>""")
    appendLine("""        <item name="splashDrop">@color/splash_ink_${theme.name}</item>""")
    appendLine("    </style>")
}
