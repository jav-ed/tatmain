package com.example.quran.core.scene

import com.example.quran.core.scene.painted.PaintedLandscape
import com.example.quran.core.scene.web.WebPlace

/**
 * The painted landscapes ([painted]) and the website backgrounds ([places]) whose files are installed on the phone. Every page that offers or draws a picture asks [has], so a picture that
 * waits for its download is never shown half made.
 */
data class ReadyPlaces(val painted: Set<PaintedLandscape>, val places: Set<WebPlace>) {
    fun has(picture: ScenePicture): Boolean = when {
        picture.painted != null -> picture.painted.painting == null || picture.painted in painted
        picture.place != null -> picture.place in places
        else -> true
    }

    companion object {
        /** No download is here: only the pictures inside the app. */
        val None = ReadyPlaces(emptySet(), emptySet())

        /** Every download is here: for a choice that is kept while its picture is not on the phone. */
        val All = ReadyPlaces(PaintedLandscape.entries.toSet(), WebPlace.entries.toSet())
    }
}
