package com.example.quran.core.settings

enum class AppIcon(val label: String) {
    WaterDrop("Water drop"),
    Classic("Classic"),
}

/** The operating system owns this device choice. Never put it in reading preferences or backups. */
interface AppIcons {
    fun current(): AppIcon

    /** A system refusal returns the reason. A successful call must be visible to [current]. */
    suspend fun apply(icon: AppIcon): String?
}
