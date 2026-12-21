package com.example.quran.core.design.components.downloads.pack

import com.example.quran.core.design.components.loading.MarkKind
import com.example.quran.core.design.components.loading.RosetteMood
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.InstallProgress
import com.example.quran.core.download.model.PackState

/*
 * What a pack's state looks like: the state of a row (`MarkKind`: its line, its word and its tick), the part of the work that is done and the mood of the rosette in the install sheet.
 * One place, so a row and the sheet never disagree about the same pack.
 */

/** How much of the pack has arrived, from 0 to 1, while that is a thing to show: the bytes of a running install, or what a paused one kept. */
internal fun PackState.fraction(pack: DownloadPack): Float? = when (this) {
    is PackState.Working -> (progress as? InstallProgress.Fetching)?.let { if (it.total == 0L) 0f else it.done.toFloat() / it.total }
    is PackState.Paused -> if (keptBytes > 0 && pack.bytes > 0) (keptBytes.toFloat() / pack.bytes).coerceIn(0f, 1f) else null
    else -> null
}

internal fun PackState.mark(pack: DownloadPack): MarkKind = when (this) {
    PackState.NotYet -> MarkKind.Offer
    PackState.Waiting, PackState.WaitingForWifi -> MarkKind.Waiting
    is PackState.Working -> MarkKind.Busy(fraction(pack))
    is PackState.Paused -> MarkKind.Paused
    PackState.Ready -> MarkKind.Done
    is PackState.Failed -> MarkKind.Failed
}

internal fun PackState.rosetteMood(): RosetteMood = when (this) {
    PackState.NotYet, PackState.Waiting, PackState.WaitingForWifi -> RosetteMood.Waiting
    is PackState.Working -> when (progress) {
        InstallProgress.Starting, is InstallProgress.TryingAgain, is InstallProgress.Fetching -> RosetteMood.Tracing
        is InstallProgress.Checking, is InstallProgress.Processing -> RosetteMood.Turning
        InstallProgress.Placing -> RosetteMood.Pulsing
    }
    is PackState.Paused -> RosetteMood.Tracing
    PackState.Ready -> RosetteMood.Done
    is PackState.Failed -> RosetteMood.Settled
}
