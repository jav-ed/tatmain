package com.example.quran.core.settings

import com.example.quran.core.design.theme.AppTheme

/**
 * The themes a platform's own splash is drawn in before the app can read the settings (Android: splash_themes.xml, written from [AppTheme]).
 * A reader who follows the phone has a pair, and the phone's setting at the start picks one of them.
 */
sealed interface LaunchTheme {
    data class Chosen(val theme: AppTheme) : LaunchTheme
    data class Follow(val light: AppTheme, val dark: AppTheme) : LaunchTheme
}
