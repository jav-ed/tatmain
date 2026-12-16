package com.example.quran.core.prayer.adhan

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Captured platform boundary for the headless host and the tests; never represents actual audio playback. Its clock stands still: a recording stays where it is until a caller moves it
 * with [seekTo], so a picture or a test can hold a preview at an exact second. [lengthOf] says how long a voice is to the reader (its catalogue length).
 */
class FixedAdhanPlayer(private val lengthOf: (String) -> Int) : AdhanPlayer {
    override val state = MutableStateFlow<AdhanPlayback>(AdhanPlayback.Idle)
    override val progress = MutableStateFlow<AdhanProgress?>(null)

    override val options = MutableStateFlow(PreviewOptions())

    override fun configurePreview(options: PreviewOptions) {
        check(state.value.isPreview) { "Preview options require a preview, got ${state.value}" }
        this.options.value = options.checkedFor(checkNotNull(progress.value).lengthMs)
    }

    override fun preview(voiceId: String) {
        options.value = PreviewOptions()
        state.value = AdhanPlayback.Playing(voiceId)
        progress.value = AdhanProgress(0, lengthOf(voiceId))
    }

    override fun replay(finished: AdhanPlayback.Finished) {
        if (state.value !== finished) return
        val notice = finished.notice
        val id = checkNotNull(notice.voiceId)
        state.value = AdhanPlayback.Playing(id, notice.prayer, notice.isTest)
        progress.value = AdhanProgress(0, lengthOf(id))
    }

    override fun pause() {
        val now = state.value
        check(now is AdhanPlayback.Playing && now.isPreview) { "Only a preview that plays can be paused, the player is $now" }
        state.value = AdhanPlayback.Paused(now.voiceId)
    }

    override fun resume() {
        val now = state.value
        check(now is AdhanPlayback.Paused) { "Only a paused preview can go on, the player is $now" }
        state.value = AdhanPlayback.Playing(now.voiceId)
    }

    override fun seekTo(positionMs: Int) {
        val now = checkNotNull(progress.value) { "Nothing is playing, so there is nowhere to seek" }
        progress.value = now.copy(positionMs = positionMs.coerceIn(0, now.lengthMs))
    }

    override fun stop() {
        state.value = AdhanPlayback.Idle
        progress.value = null
        options.value = PreviewOptions()
    }

    override fun stopPreview() { if (state.value.isPreview) stop() }
}
