package com.example.quran.core.settings

import com.example.quran.core.language.words.SettingsChoicesText

enum class AppIcon(private val labelWords: () -> String) {
    WaterDrop({ SettingsChoicesText.waterDrop }),
    Classic({ SettingsChoicesText.classic });

    val label: String get() = labelWords()
}

/** The operating system owns this device choice. Never put it in reading preferences or backups. */
interface AppIcons {
    fun current(): AppIcon

    /** A system refusal returns the reason. A successful call must be visible to [current]. */
    suspend fun apply(icon: AppIcon): String?
}
