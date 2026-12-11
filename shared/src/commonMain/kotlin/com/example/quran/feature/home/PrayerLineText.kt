package com.example.quran.feature.home

/**
 * The line about the next prayer, in its two tiers: [main] is the prayer with its time ("Fajr tomorrow 05:02") and [rest] the time left under it ("in 7 h 32 min"), none when there is nothing
 * more to say (no place chosen yet, no times for today). The home shows them as two lines of one ring ([PrayerPill]).
 */
class PrayerLineText(val main: String, val rest: String? = null)
