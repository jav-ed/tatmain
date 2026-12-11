package com.example.quran.core.prayer.adhan.look

import com.example.quran.core.scene.ScenePicture

/**
 * The effects of the adhan screen that belong to the call itself: drawn over the picture it stands on and chosen apart from it, so the reader can combine them (owner, 2026-12-03: "let him combine
 * these effects"). The picture, its light and its movement are the drawn scenes of the home (core/home); these are the adhan's own.
 */
enum class AdhanEffect(val label: String, val line: String, val forDrawnPlaces: Boolean = false) {
    LightFromTheCall("Light from the call", "Soft rings of light go out as the phrases are called"),

    /** Only the drawn places have windows and a minaret, so the effect is offered only with them (owner, 2026-12-03: the town's windows light as the call goes on; by day doves circle the minaret). */
    LightsAnswer("The lights answer the call", "Windows light one by one as the call goes on, and by day doves circle the minaret", forDrawnPlaces = true);

    /** Whether the effect can be seen on [picture]; null is the home's own picture, which is never a drawn place. */
    fun offeredOn(picture: ScenePicture?): Boolean = !forDrawnPlaces || picture?.drawing != null
}
