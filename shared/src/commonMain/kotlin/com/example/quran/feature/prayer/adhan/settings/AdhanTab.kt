package com.example.quran.feature.prayer.adhan.settings

/**
 * The tabs of the adhan's settings page that are the adhan's own. The page puts the tabs of the home's picture before them (the picture, its light and its movement, chosen apart from the home;
 * the finished looks of the home are left out, so every tab fits the row at the normal text size), so the scene comes first and what is drawn over it after. The prayer that is tried stands under
 * the light ([PrayerTry]), because the hour is what the light follows.
 */
enum class AdhanTab(val label: String) {
    Effects("Effects"),
    Words("Words"),
    Sound("Sound"),
}
