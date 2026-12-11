package com.example.quran.feature.home

import com.example.quran.core.home.HomeSettings

/** What the pages of the home need from the app: the reader's choices as they are now and the way to change them (the app keeps and saves them). */
class HomeControl(
    val settings: HomeSettings,
    val change: ((HomeSettings) -> HomeSettings) -> Unit,
)
