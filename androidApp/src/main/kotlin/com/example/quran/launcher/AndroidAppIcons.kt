package com.example.quran.launcher

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DEFAULT as DEFAULT
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED as DISABLED
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED as ENABLED
import android.content.pm.PackageManager.DONT_KILL_APP
import android.os.Build
import androidx.annotation.RequiresApi
import com.example.quran.core.language.words.SettingsIconText
import com.example.quran.core.settings.AppIcon
import com.example.quran.core.settings.AppIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidAppIcons(context: Context) : AppIcons {
    private val manager = context.packageManager
    // Manifest component names use the Kotlin namespace, which differs from the application id.
    private val drop = ComponentName(context, "com.example.quran.launcher.WaterDrop")
    private val star = ComponentName(context, "com.example.quran.launcher.Classic")

    override fun current(): AppIcon = synchronized(lock) {
        val water = manager.getComponentEnabledSetting(drop)
        val classic = manager.getComponentEnabledSetting(star)
        when {
            water == DEFAULT && classic == DEFAULT -> AppIcon.WaterDrop
            water == DISABLED && classic == ENABLED -> AppIcon.Classic
            // Pre-33 can be interrupted between component changes. Explicitly enabling the drop marks the return trip.
            water == ENABLED && classic in listOf(ENABLED, DEFAULT) -> {
                if (classic != DEFAULT) set(star, DEFAULT)
                set(drop, DEFAULT)
                AppIcon.WaterDrop
            }
            water == DEFAULT && classic == ENABLED -> {
                set(drop, DISABLED)
                AppIcon.Classic
            }
            else -> error("Invalid launcher components for ${drop.packageName}: WaterDrop=$water, Classic=$classic")
        }
    }

    override suspend fun apply(icon: AppIcon): String? = withContext(Dispatchers.IO) {
        synchronized(lock) {
            if (current() == icon) return@synchronized null
            try {
                if (Build.VERSION.SDK_INT >= 33) switchTogether(icon) else switchInOrder(icon)
            } catch (e: SecurityException) {
                return@synchronized SettingsIconText.failed(e.message.orEmpty())
            }
            check(current() == icon) { "Android did not apply the requested launcher icon $icon" }
            null
        }
    }

    @RequiresApi(33)
    private fun switchTogether(icon: AppIcon) {
        val classic = icon == AppIcon.Classic
        manager.setComponentEnabledSettings(listOf(
            PackageManager.ComponentEnabledSetting(drop, if (classic) DISABLED else DEFAULT, DONT_KILL_APP),
            PackageManager.ComponentEnabledSetting(star, if (classic) ENABLED else DEFAULT, DONT_KILL_APP),
        ))
    }

    // Always enable the destination first. Even if interrupted there is a way back into the app.
    private fun switchInOrder(icon: AppIcon) {
        if (icon == AppIcon.Classic) {
            set(star, ENABLED)
            set(drop, DISABLED)
        } else {
            set(drop, ENABLED)
            set(star, DEFAULT)
            set(drop, DEFAULT)
        }
    }

    private fun set(component: ComponentName, state: Int) =
        manager.setComponentEnabledSetting(component, state, DONT_KILL_APP)

    private companion object {
        val lock = Any()
    }
}
