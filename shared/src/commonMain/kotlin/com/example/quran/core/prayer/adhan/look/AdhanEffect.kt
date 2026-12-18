package com.example.quran.core.prayer.adhan.look


/**
 * The effects of the adhan screen that belong to the call itself: drawn over the picture it stands on and chosen apart from it, so the reader can combine them (owner, 2026-12-03: "let him combine
 * these effects"). The picture, its light and its movement are the drawn scenes of the home (core/home); these are the adhan's own.
 */
enum class AdhanEffect(val label: String, val line: String) {
    LightFromTheCall("Light from the call", "Soft rings of light go out as the phrases are called");

    companion object {
        // "The lights answer the call" lit the windows of the drawn places, which left with them (owner, 2026-12-18): a choice saved with it is dropped.
        internal fun savedOrNull(name: String): AdhanEffect? = if (name == "LightsAnswer") null else valueOf(name)
    }
}
