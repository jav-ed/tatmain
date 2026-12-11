package com.example.quran.core.app

import com.example.quran.core.model.AyahRef
import com.example.quran.core.personal.AyahCollection
import com.example.quran.core.personal.HighlightColor
import com.example.quran.core.personal.Note
import com.example.quran.core.personal.ReadingGoal

/**
 * What the reader owns besides the saved places, as the screens see it: it follows the database, so a change made anywhere shows
 * everywhere. It is kept apart from [AppState] because it changes on its own, while the Quran and the settings are read once.
 */
class PersonalState(
    /** The highlighted ayat and their colours (feature P5). */
    val highlights: Map<AyahRef, HighlightColor> = emptyMap(),
    /** The reader's notes in reading order (feature P4). */
    val notes: List<Note> = emptyList(),
    /** The collections the reader made, the oldest first (feature P2). */
    val collections: List<AyahCollection> = emptyList(),
    /** The reading goal, or null (feature P6), and the ayat marked as read on each day of it, by day. */
    val goal: ReadingGoal? = null,
    val readingDays: Map<Long, Int> = emptyMap(),
    /** The ids of the duas the reader saved, the newest first, including ids of a list this build does not hold (block Z-D14 of the duas redesign). */
    val savedDuas: List<String> = emptyList(),
)
