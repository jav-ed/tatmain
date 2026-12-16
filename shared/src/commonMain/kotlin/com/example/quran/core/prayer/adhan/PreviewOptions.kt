package com.example.quran.core.prayer.adhan

/** Temporary listening controls belong to one preview. Never save them as prayer preferences. */
enum class PreviewRate(val speed: Float, val label: String) {
    Normal(1f, "1×"), Gentle(.85f, "0.85×"), Slow(.75f, "0.75×"), Half(.5f, "0.5×");

    fun next(): PreviewRate = entries[(ordinal + 1) % entries.size]
}

data class PreviewLoop(val startMs: Int, val endMs: Int) {
    init {
        require(startMs in 0 until endMs) { "Invalid preview loop $startMs..$endMs ms" }
    }
    operator fun contains(positionMs: Int): Boolean = positionMs in startMs until endMs
}

data class PreviewOptions(val rate: PreviewRate = PreviewRate.Normal, val loop: PreviewLoop? = null) {
    fun checkedFor(lengthMs: Int): PreviewOptions {
        require(loop == null || loop.endMs <= lengthMs) { "Preview loop $loop exceeds the audible length of $lengthMs ms" }
        return this
    }
}
