package com.example.quran.core.scene

import com.example.quran.core.scene.drawing.OurDrawing
import com.example.quran.core.scene.painted.PaintedLandscape

/**
 * The places of ours that are on the phone and can be drawn: the drawn places read from their files ([drawn]) and the painted landscapes whose files are
 * installed ([painted]). Every page that offers or draws a picture asks [has], so a picture that waits for its download is never shown half made.
 */
data class ReadyPlaces(val drawn: Set<OurDrawing>, val painted: Set<PaintedLandscape>) {
    fun has(picture: ScenePicture): Boolean = picture.drawing?.let { it in drawn } ?: picture.painted?.let { it.painting == null || it in painted } ?: true

    companion object {
        /** No download is here: only the pictures inside the app. */
        val None = ReadyPlaces(emptySet(), emptySet())
    }
}
