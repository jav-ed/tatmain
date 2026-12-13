package com.example.quran

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.settings.ReadingSettings

// Debug builds only (this folder is not in the release build): the gallery of the emblems of the duas on a real phone or emulator, so the drawing, the colours and the drawing-on are seen on the screen
// they are made for, next to the offscreen pictures of the same page (EmblemsPreview, `emblems: on`). Open it with
// `adb shell am start -n com.javedab.tatmain/com.example.quran.EmblemsPreviewActivity --es theme Night`, where the theme is any of the nine of the app (AppTheme) and Light when none is given. Nothing here is for the reader,
// and no page of the app links to it.
class EmblemsPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val theme = themeNamed(intent.getStringExtra("theme"))
        // The bars follow the theme that is drawn, like the app's own (MainActivity.matchSystemBarsTo): the icons are light on a dark theme and dark on a light one, whatever the system is set to.
        val bars = if (theme.colors.isDark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        // The system's own motion setting is read like the app reads it, so a phone with "remove animations" shows the finished emblems at once, as it shows every mark.
        val platform = PlatformServices(systemReducesMotion = { rememberSystemReducesMotion() })
        setContent { EmblemsPreview(ReadingSettings(theme = theme), platform) }
    }

    private fun themeNamed(name: String?): AppTheme {
        if (name == null) return AppTheme.Light
        return AppTheme.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?: error("There is no theme '$name' for the emblems page; the themes are ${AppTheme.entries.joinToString { it.name }}")
    }
}
