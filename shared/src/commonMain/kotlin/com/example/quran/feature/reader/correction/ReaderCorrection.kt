package com.example.quran.feature.reader.correction

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.example.quran.core.download.kinds.TranslationPacks
import com.example.quran.core.download.model.PackState
import com.example.quran.core.updates.Update
import com.example.quran.core.updates.Updates
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

/** What the reader needs to offer a corrected translation, handed in by the app: the place for updates, how each download stands, and how large it is. */
class CorrectionSource(val updates: Updates, val states: StateFlow<Map<String, PackState>>, val bytesOf: (packId: String) -> Long)

/** How the offer of a newer version stands. */
internal sealed interface CorrectionStep {
    data object Offered : CorrectionStep
    data object Coming : CorrectionStep
    data object WaitsForWifi : CorrectionStep
    data object Failed : CorrectionStep
    data object Done : CorrectionStep
}

/**
 * The newer version of a translation the reader reads with (owner, 2026-12-24: make it clear that there is a latest version to get). It is offered while reading, because somebody who only reads never
 * opens Downloads. [take] starts it, from the card or from an ayah that is wrong, and [shown] follows it until it is in place.
 */
@Stable
internal class ReaderCorrection(private val source: CorrectionSource?) {
    var shown by mutableStateOf<Pair<Update, CorrectionStep>?>(null)
        internal set
    internal var taken by mutableStateOf<Update?>(null)
    internal var waiting by mutableStateOf<List<Update>>(emptyList())

    /** The newer version of a translation that can be taken now, or null when there is none or it is on its way. */
    private fun ofTranslation(id: String): Update? = waiting.firstOrNull { it.packId == TranslationPacks.ID_PREFIX + id }?.takeIf { it.packId != taken?.packId }

    fun canTake(translationId: String) = ofTranslation(translationId) != null

    fun take(translationId: String) = take(checkNotNull(ofTranslation(translationId)) { "$translationId has no newer version to take" })

    fun take(update: Update) {
        taken = update
        checkNotNull(source) { "An update without the place for updates" }.updates.take(update)
    }

    fun close(update: Update) {
        taken = null
        checkNotNull(source) { "An update without the place for updates" }.updates.close(update)
    }

    fun sizeOf(update: Update): Long = checkNotNull(source) { "An update without the place for updates" }.bytesOf(update.packId)
}

@Composable
internal fun rememberReaderCorrection(source: CorrectionSource?, translationIds: List<String>): ReaderCorrection {
    val correction = remember(source) { ReaderCorrection(source) }
    if (source == null) return correction
    val waiting by source.updates.waiting.collectAsState()
    val offered by source.updates.offered.collectAsState()
    val states by source.states.collectAsState()
    val read by rememberUpdatedState(translationIds.map { TranslationPacks.ID_PREFIX + it })
    val taken = correction.taken
    val update = taken ?: offered.firstOrNull { it.packId in read && states.getValue(it.packId).asksReader() }
    val step = update?.let { stepOf(states.getValue(it.packId), isTaken = taken != null, stillWaits = waiting.any { w -> w.key == it.key }) }
    // Followed as a key of its own: "coming" is said while the download runs and also for the moment after it, and only the second may let go of it.
    val rests = taken?.let { states.getValue(it.packId).rests() } ?: false
    LaunchedEffect(waiting, update, step, rests) {
        correction.waiting = waiting
        correction.shown = if (update != null && step != null) update to step else null
        // The new version is in place: the card says so and leaves. One that was stopped in Downloads is offered again.
        if (rests) {
            delay(if (step == CorrectionStep.Done) DONE_MILLIS else STOPPED_MILLIS)
            correction.taken = null
        }
    }
    return correction
}

/** Nothing runs: the held version is in use, or an app that was closed on the way kept a part of the new one. */
private fun PackState.rests() = this == PackState.Ready || this is PackState.Paused

private fun PackState.asksReader() = rests() || this is PackState.Failed

internal fun stepOf(state: PackState, isTaken: Boolean, stillWaits: Boolean): CorrectionStep = when (state) {
    PackState.WaitingForWifi -> CorrectionStep.WaitsForWifi
    is PackState.Failed -> CorrectionStep.Failed
    // Ready is also what the held version is. For a moment after the new one arrived it still counts as waiting, until the files were looked at.
    PackState.Ready, is PackState.Paused -> if (!isTaken) CorrectionStep.Offered else if (stillWaits) CorrectionStep.Coming else CorrectionStep.Done
    else -> CorrectionStep.Coming
}

private const val DONE_MILLIS = 5_000L
private const val STOPPED_MILLIS = 2_000L
