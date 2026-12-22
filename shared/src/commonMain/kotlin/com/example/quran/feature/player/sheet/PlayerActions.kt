package com.example.quran.feature.player.sheet

import com.example.quran.core.audio.engine.RecordingTime
import com.example.quran.core.model.SurahInfo

/** What the seek bar and the buttons under it do, in the sheet and in the full view alike. */
open class TransportActions(
    val onToggle: () -> Unit,
    val recordingTime: () -> RecordingTime?,
    val seekRecording: (Int) -> Unit,
    /** A step of this many ayat, back when it is below zero. */
    val onSkipBy: (Int) -> Unit,
    val onGoToAyah: (Int) -> Unit,
)

/** What a touch in the full player does, handed in as one object so the sheet and its pages stay small. */
class PlayerActions(
    transport: TransportActions,
    /** The way back to what plays, from whichever screen the sheet was opened over (feature A20). */
    val onShowInReader: () -> Unit,
    val onGoToSurah: (SurahInfo) -> Unit,
    /** Changes the sheet over to "Go to a surah". */
    val onGoToASurah: () -> Unit,
    val onOpenReciters: () -> Unit,
    val onStop: () -> Unit,
    /** The sheet goes down to the player bar and the recitation goes on: the way down in the corner of the face. */
    val onClose: () -> Unit,
    /** Opens the full view: one ayah at a time over the whole scene. */
    val onFullScreen: () -> Unit,
) : TransportActions(transport.onToggle, transport.recordingTime, transport.seekRecording, transport.onSkipBy, transport.onGoToAyah)
