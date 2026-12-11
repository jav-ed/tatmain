package com.example.quran.feature.player.sheet

import com.example.quran.core.model.SurahInfo

/** What a touch in the full player does, handed in as one object so the sheet and its pages stay small. */
class PlayerActions(
    val onToggle: () -> Unit,
    /** A step of this many ayat, back when it is below zero. */
    val onSkipBy: (Int) -> Unit,
    val onGoToAyah: (Int) -> Unit,
    /** The way back to what plays, from whichever screen the sheet was opened over (feature A20). */
    val onShowInReader: () -> Unit,
    val onShowAllSurahs: () -> Unit,
    val onGoToSurah: (SurahInfo) -> Unit,
    /** Changes the sheet over to "Go to a surah". */
    val onGoToASurah: () -> Unit,
    val onOpenReciters: () -> Unit,
    val onStop: () -> Unit,
    val onClose: () -> Unit,
)
