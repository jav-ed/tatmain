package com.example.quran.core.scene

import com.example.quran.core.scene.drawing.OurDrawing

/**
 * The picture of a scene, chosen for the home and for the adhan screen. [usesTheme] pictures are drawn on the paper of the reader's theme with its ink and take the system bars from the theme; the others bring a sky of
 * their own. [followsLight] pictures are drawn in the light of their scene ([SceneLight], [BodyPlace]) and its movement ([SceneMovement]), so in the hour; the moon of the month is always night.
 * [hasSky] pictures have a sky with the sun and the moon on it (they can stand behind the land or in front of it, and stars and clouds belong to the sky); [sways] pictures have trees, palms or
 * plants that a breeze can move. A picture that is offered must exist (Project_Manag/Docs/Design/Home/backdrop_Layers.md): the photographic desert was taken out when the drawn dunes learned
 * to follow the hour, and a choice saved with it becomes the dunes ([com.example.quran.core.home.HomeSettingsStore]). A picture with a [drawing] is a drawn place of ours that the reader fetches from our server (the
 * town, the valley, the coast, the courtyard): the pages of the home's picture and of the adhan offer it once it is on the phone, and a row on them fetches it ([picturesWith]).
 */
enum class ScenePicture(
    val label: String,
    val line: String,
    val usesTheme: Boolean,
    val followsLight: Boolean,
    val hasSky: Boolean = false,
    val sways: Boolean = false,
    val drawing: OurDrawing? = null,
) {
    Stillwater("Stillwater", "Firs and mountains reflected in a lake", usesTheme = false, followsLight = true, hasSky = true, sways = true),
    Dunes("Dunes by the hour", "The sun and the sky follow the hour", usesTheme = false, followsLight = true, hasSky = true),
    Oasis("Oasis", "Palms by still water, in the light of the hour", usesTheme = false, followsLight = true, hasSky = true, sways = true),
    Tree("Tree", "One tree on green hills, in the light of the hour", usesTheme = false, followsLight = true, hasSky = true, sways = true),
    OliveTree("Olive tree", "An old olive tree on pale hills", usesTheme = false, followsLight = true, hasSky = true, sways = true),
    Town("Town", "A hillside town with a minaret", usesTheme = false, followsLight = true, hasSky = true, drawing = OurDrawing.Town),
    Valley("Valley", "A village and its minaret between mountains", usesTheme = false, followsLight = true, hasSky = true, drawing = OurDrawing.Valley),
    Coast("By the sea", "A town on the shore, its lights on the water", usesTheme = false, followsLight = true, hasSky = true, drawing = OurDrawing.Coast),
    Courtyard("Courtyard", "A mosque's courtyard seen from under its arches", usesTheme = false, followsLight = true, hasSky = true, drawing = OurDrawing.Courtyard),
    Sundial("Sundial", "The shadow of a stone dial turns with the hour", usesTheme = false, followsLight = true),
    Lattice("Lattice light", "Light through a lattice moves across a wall with the hour", usesTheme = false, followsLight = true),
    Moon("Moon of the month", "A night with the moon of the day", usesTheme = false, followsLight = false),
    Grove("Olive grove", "Branches on the paper of your theme", usesTheme = true, followsLight = false),
    Pattern("Faint pattern", "A quiet lattice on your theme", usesTheme = true, followsLight = false),
    Quiet("Quiet page", "No picture, only the day", usesTheme = true, followsLight = false);

    companion object {
        // Both stores save names. Replacements accept all the old light, placement and motion settings.
        internal fun fromSavedName(name: String): ScenePicture = when (name) {
            "Photograph", "Poster" -> Dunes
            "Plant" -> Stillwater
            else -> valueOf(name)
        }
    }

    /** Whether the picture can be drawn in [light]: the pictures that have no sky have no stars to turn and no sky for a glow. A picture that ignores the light takes any. */
    fun offers(light: SceneLight): Boolean = !followsLight || hasSky || !light.needsSky

    /** Whether the picture can show [movement]: clouds need a sky and a breeze needs something that sways. A picture that ignores the light takes any. */
    fun offers(movement: SceneMovement): Boolean = !followsLight || ((hasSky || !movement.needsSky) && (sways || !movement.needsSway))
}

/** The pictures offered where the drawn places of [ready] are on the phone: those in the app and the drawn places that are here, in their order. */
fun picturesWith(ready: Set<OurDrawing>): List<ScenePicture> = ScenePicture.entries.filter { it.drawing == null || it.drawing in ready }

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
