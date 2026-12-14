package com.example.quran.core.design.scene.pictures.drawn

import com.example.quran.core.design.scene.SceneCamera
import com.example.quran.core.scene.drawing.OurDrawing
import com.example.quran.core.design.scene.light.BodyPath
import com.example.quran.core.design.scene.light.SHEET_HEIGHT
import com.example.quran.core.design.scene.pictures.SkyScene
import com.example.quran.core.design.scene.pictures.skyGround

/** The horizon of every drawn place as a share of the height: the sky blends from the top to here, and the drawing's line 0 stands on it (the boards place it the same). */
private const val DRAWN_HORIZON = 0.70f

/**
 * What the app must know of a drawn place before its drawing is read: the ink finder needs the ground at once. [subjectTone] is the layer of the minaret, the subject the words keep clear of,
 * and [reach] how far its cap stands above the horizon, in units of the sheet, as the drawing script of Quran_Assets builds it; a remade drawing with a taller minaret changes it. [sunFoot] is
 * how far under the horizon the sun and the moon set, so the land hides their foot.
 */
private class Place(val subjectTone: Float, val reach: Float, val sunFoot: Float)

private val PLACES = mapOf(
    OurDrawing.Town to Place(subjectTone = 0.45f, reach = 41f, sunFoot = 8f),
    OurDrawing.Valley to Place(subjectTone = 0.9f, reach = 24f, sunFoot = -6f),
    OurDrawing.Coast to Place(subjectTone = 0.45f, reach = 58f, sunFoot = 1f),
    OurDrawing.Courtyard to Place(subjectTone = 0.18f, reach = 55f, sunFoot = 4f),
)

private val SCENES: Map<OurDrawing, SkyScene> = OurDrawing.entries.associateWith { drawing ->
    val place = PLACES[drawing] ?: error("The drawing '${drawing.id}' has no place: give it its subject and reach in DrawnScenes.kt")
    // The button at the foot of the adhan screen stands on the darkest layer; the minaret is the subject the words keep clear of.
    val ground = skyGround(
        DRAWN_HORIZON,
        underPrayerLine = { tone -> layerColor(tone, FOREGROUND_TONE) },
        subject = { tone -> layerColor(tone, place.subjectTone) },
        subjectTop = DRAWN_HORIZON - place.reach / SHEET_HEIGHT,
    )
    val path = BodyPath(base = DRAWN_HORIZON + place.sunFoot / SHEET_HEIGHT, apex = 0.38f, frontBase = 0.56f)
    SkyScene(DRAWN_HORIZON, path, ground, land = { tone, _, time, _, view -> DrawnLand(drawing, DRAWN_HORIZON, tone, time, view) }, cutShare = 0.03f)
}

/** The scene of a drawn place: its sky, the path of the sun and the moon, the ground the ink finder reads and the land painted from the drawing. */
internal fun drawnScene(drawing: OurDrawing): SkyScene = SCENES.getValue(drawing)
