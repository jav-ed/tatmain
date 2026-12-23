package com.example.quran.core.audio.sleep

/** The sleep timer of the player (feature A11): off, counting down to a pause, or waiting for the end of the surah. */
sealed interface SleepTimer {
    data object Off : SleepTimer

    /** Set to [minutes] minutes. The player pauses when [secondsLeft] reaches zero, after a fade over the last [SLEEP_FADE_SECONDS] seconds. */
    data class Counting(val secondsLeft: Int, val minutes: Int) : SleepTimer

    /** The player stops at the end of the surah that plays, whatever it does after a surah otherwise. */
    data object AtEndOfSurah : SleepTimer
}

/** The seconds before the end of a countdown over which the sound fades out. */
const val SLEEP_FADE_SECONDS = 10
