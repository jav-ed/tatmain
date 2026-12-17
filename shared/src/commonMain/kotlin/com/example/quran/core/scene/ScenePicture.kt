package com.example.quran.core.scene

import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.scene.drawing.OurDrawing
import com.example.quran.core.scene.painted.PaintedLandscape
import com.example.quran.core.scene.painted.pack

/**
 * The picture of a scene, chosen for the home and for the adhan screen. [usesTheme] pictures are drawn on the paper of the reader's theme with its ink and take the system bars from the theme; the others bring a sky of
 * their own. [followsLight] pictures are drawn in the light of their scene ([SceneLight], [BodyPlace]) and its movement ([SceneMovement]), so in the hour; the moon of the month is always night.
 * [hasSky] pictures have a sky with the sun and the moon on it (they can stand behind the land or in front of it, and stars and clouds belong to the sky); [sways] pictures have trees, palms or
 * plants that a breeze can move. A picture that is offered must exist (Project_Manag/Docs/Design/Home/backdrop_Layers.md): the photographic desert was taken out when the drawn dunes learned
 * to follow the hour, and a choice saved with it becomes the dunes ([com.example.quran.core.home.HomeSettingsStore]). A picture with a [drawing] is a drawn place of ours that the reader fetches from our server (the
 * courtyard): the pages of the home's picture and of the adhan offer it once it is on the phone, and a row on them fetches it ([picturesWith]). A picture that is
 * [painted] is a painting of ours with its own shader (owner, 2026-12-17): it draws its own sky, sun and weather in the hour, so it offers only the lights and movements the shader has.
 */
enum class ScenePicture(
    val label: String,
    val line: String,
    val usesTheme: Boolean,
    val followsLight: Boolean,
    val hasSky: Boolean = false,
    val sways: Boolean = false,
    val drawing: OurDrawing? = null,
    val painted: PaintedLandscape? = null,
) {
    Stillwater("Stillwater", "Firs and mountains reflected in a lake", usesTheme = false, followsLight = true, hasSky = true, sways = true),
    Dunes("Dunes by the hour", "The sun and the sky follow the hour", usesTheme = false, followsLight = true, sways = true, painted = PaintedLandscape.Dunes),
    Oasis("Oasis", "Palms by still water, in the light of the hour", usesTheme = false, followsLight = true, sways = true, painted = PaintedLandscape.Oasis),
    OliveTree("Olive tree", "An old olive tree on pale hills", usesTheme = false, followsLight = true, sways = true, painted = PaintedLandscape.Olive),
    Coast("By the sea", "A boat on the sea, its light on the water", usesTheme = false, followsLight = true, sways = true, painted = PaintedLandscape.Coast),
    Courtyard("Courtyard", "A mosque's courtyard seen from under its arches", usesTheme = false, followsLight = true, hasSky = true, drawing = OurDrawing.Courtyard),
    MountainLake("Mountain lake", "A painted lake under mountains, in the light of the hour", usesTheme = false, followsLight = true, sways = true, painted = PaintedLandscape.Stillwater),
    SunlitCourtyard("Sunlit courtyard", "A painted courtyard; the sun crosses its tiles with the hour", usesTheme = false, followsLight = true, sways = true, painted = PaintedLandscape.Courtyard),
    DistantStorm("Distant storm", "A painted plain with a storm turning far away", usesTheme = false, followsLight = true, sways = true, painted = PaintedLandscape.Tornado),
    Grotto("Blue grotto", "Light falls into a cave over clear water", usesTheme = false, followsLight = true, sways = true, painted = PaintedLandscape.Grotto),
    RainOnGlass("Rain on glass", "A garden seen through a window in the rain", usesTheme = false, followsLight = true, sways = true, painted = PaintedLandscape.Rain),
    Lattice("Lattice light", "Light through a lattice moves across a wall with the hour", usesTheme = false, followsLight = true, sways = true, painted = PaintedLandscape.Lattice),
    Moon("Moon of the month", "A night with the moon of the day", usesTheme = false, followsLight = true, sways = true, painted = PaintedLandscape.Moon),
    // Marbling drawn by its shader alone: in the app, no download; its shader has no weather, so it takes only the movements laid over it.
    Ebru("Ebru", "Combed marbling that slowly moves", usesTheme = false, followsLight = true, painted = PaintedLandscape.Ebru),
    Grove("Olive grove", "Branches on the paper of your theme", usesTheme = true, followsLight = false),
    Pattern("Faint pattern", "A quiet lattice on your theme", usesTheme = true, followsLight = false),
    Quiet("Quiet page", "No picture, only the day", usesTheme = true, followsLight = false);

    companion object {
        // Both stores save names. Replacements accept all the old light, placement and motion settings: the lake has a sky and sways, so it takes whatever the tree, the town, the
        // valley and the sundial were saved with (taken out, owner 2026-12-17, when the paintings came).
        internal fun fromSavedName(name: String): ScenePicture = when (name) {
            "Photograph", "Poster" -> Dunes
            "Plant", "Tree", "Town", "Valley", "Sundial" -> Stillwater
            else -> valueOf(name)
        }

        // The drawn pictures that became paintings keep their names (owner, 2026-12-17), so a saved choice opens the painting. A painting has no drawn sky, so a light or a movement
        // saved for the drawing that it cannot show is dropped as choosing the picture drops it; for any other picture a mismatch is still broken data and stops the load.
        private val REPAINTED = setOf(Dunes, Oasis, OliveTree, Coast, Lattice, Moon)

        internal fun savedLight(picture: ScenePicture, light: SceneLight): SceneLight =
            if (picture in REPAINTED && !picture.offers(light)) SceneLight.SunAndMoon else light

        internal fun savedMovement(picture: ScenePicture, movement: SceneMovement): SceneMovement =
            if (picture in REPAINTED && !picture.offers(movement)) SceneMovement.None else movement
    }

    /** The download that brings this picture, a drawn place or a painting of ours, or null for a picture inside the app. */
    val pack: DownloadPack? get() = drawing?.pack ?: painted?.pack

    /** Whether the picture can be drawn in [light]: the pictures that have no sky have no stars to turn and no sky for a glow. A picture that ignores the light takes any. */
    fun offers(light: SceneLight): Boolean = !followsLight || hasSky || !light.needsSky

    /** Whether the picture can show [movement]: clouds need a sky and a breeze needs something that sways. A picture that ignores the light takes any. */
    fun offers(movement: SceneMovement): Boolean = when {
        !followsLight -> true
        // The shader's own weather is breeze and rain (only where it [sways]: Ebru has none); the app's leaves, snow and fireflies fall over the
        // painting, and it has no sky for drawn clouds.
        painted != null -> movement != SceneMovement.Clouds && (sways || (movement != SceneMovement.Breeze && movement != SceneMovement.Rain))
        else -> (hasSky || !movement.needsSky) && (sways || !movement.needsSway)
    }
}

/** The pictures offered with the downloads of [ready] on the phone: those in the app and the drawn and painted places that are here, in their order. */
fun picturesWith(ready: ReadyPlaces): List<ScenePicture> = ScenePicture.entries.filter(ready::has)

/**
 * What the light of a drawn picture does with the hour. The fixed light stays a bright day; sun and moon cross the sky and the sky takes the colors of the hour; the turning sky does that
 * and turns the stars through the night; light only gives the sun and the moon as one wide glow with only a small core in it. [needsSky] lights need a picture with a sky.
 */
enum class SceneLight(val label: String, val line: String, val needsSky: Boolean = false) {
    Fixed("Fixed light", "A bright sky that stays as it is"),
    SunAndMoon("Sun and moon", "They cross the sky with the hour"),
    TurningSky("Turning sky", "Sun and moon, and the stars turn through the night", needsSky = true),
    LightOnly("Light only", "A soft glow where the sun and the moon stand", needsSky = true),
}

/** Where the sun and the moon stand: behind the land and the trees of the picture, so they set behind them, or in front of everything. */
enum class BodyPlace(val label: String, val line: String) {
    Behind("Behind the picture", "They rise and set behind the land"),
    InFront("In front of it", "They stay in the sky above everything"),
}
