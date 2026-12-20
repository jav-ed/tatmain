package com.example.quran.core.prayer.adhan.look

import kotlinx.coroutines.flow.StateFlow

/** Choices and Android grants are independent. Neither one alone may open a player. */
data class AdhanDisplay(val locked: Boolean = false, val overApps: Boolean = false)

interface AdhanDisplayAccess {
    val allowed: StateFlow<AdhanDisplay>
    fun openLockSettings()
    fun openOverAppsSettings()
}
