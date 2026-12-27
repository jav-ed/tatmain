package com.example.quran.core.scene

import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.language.words.LookScenesText
import com.example.quran.core.language.words.LookStylesText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.scene.painted.PaintedLandscape
import com.example.quran.core.scene.painted.pack
import com.example.quran.core.scene.painted.packId
import com.example.quran.core.scene.web.WebPlace

/**
 * The picture of a scene, chosen for the home and for the adhan screen. [usesTheme] pictures are drawn on the paper of the reader's theme with its ink and take the system bars from the theme; the others bring a sky of
 * their own. [followsLight] pictures are drawn in the light of their scene ([SceneLight]) and its movement ([SceneMovement]), so in the hour; the moon of the month is always night.
 * A picture that is offered must exist (Project_Manag/Docs/Design/Home/backdrop_Layers.md). Every picture that follows the light is [painted]: a painting of ours with its own shader (owner,
 * 2026-12-17), which draws its own sky, sun and weather in the hour. The hand-drawn pictures were taken out when the paintings covered them (owner, 2026-12-18), and a choice saved with one
 * becomes its painting ([fromSavedName]). A card in the gallery can fetch its picture and select it once it is ready.
 * The backgrounds of the website's adhan player ([place]) are pictures too (owner, 2026-12-18: the home and the adhan offer one list of backgrounds): each keeps its own light and moves
 * with its own scene shader, so it offers no light and the motion of its scene and the available atmosphere effects ([offers]). The plain sky is the one background that needs no download besides Ebru and the quiet page.
 */
enum class ScenePicture(
    private val labelWords: () -> String,
    private val lineWords: () -> String,
    val usesTheme: Boolean,
    val followsLight: Boolean,
    val painted: PaintedLandscape? = null,
    val place: WebPlace? = null,
) {
    Dunes({ LookScenesText.dunes }, { LookScenesText.dunesLine }, usesTheme = false, followsLight = true, painted = PaintedLandscape.Dunes),
    Oasis({ LookScenesText.oasis }, { LookScenesText.oasisLine }, usesTheme = false, followsLight = true, painted = PaintedLandscape.Oasis),
    OliveTree({ LookScenesText.oliveTree }, { LookScenesText.oliveTreeLine }, usesTheme = false, followsLight = true, painted = PaintedLandscape.Olive),
    Coast({ LookScenesText.sea }, { LookScenesText.seaLine }, usesTheme = false, followsLight = true, painted = PaintedLandscape.Coast),
    MountainLake({ LookScenesText.lake }, { LookScenesText.lakeLine }, usesTheme = false, followsLight = true, painted = PaintedLandscape.Stillwater),
    SunlitCourtyard({ LookScenesText.courtyard }, { LookScenesText.courtyardLine }, usesTheme = false, followsLight = true, painted = PaintedLandscape.Courtyard),
    DistantStorm({ LookScenesText.storm }, { LookScenesText.stormLine }, usesTheme = false, followsLight = true, painted = PaintedLandscape.Tornado),
    Grotto({ LookScenesText.grotto }, { LookScenesText.grottoLine }, usesTheme = false, followsLight = true, painted = PaintedLandscape.Grotto),
    RainOnGlass({ LookScenesText.glass }, { LookScenesText.glassLine }, usesTheme = false, followsLight = true, painted = PaintedLandscape.Rain),
    Lattice({ LookScenesText.lattice }, { LookScenesText.latticeLine }, usesTheme = false, followsLight = true, painted = PaintedLandscape.Lattice),
    Moon({ LookScenesText.moon }, { LookScenesText.moonLine }, usesTheme = false, followsLight = true, painted = PaintedLandscape.Moon),
    // Marbling drawn by its shader alone: in the app, no download, so it is the picture of the home while a chosen painting is not on the phone
    // (the first finished look). Its shader has no weather, so Breeze only runs the marbling and a still picture stands still.
    Ebru({ LookScenesText.ebru }, { LookScenesText.ebruLine }, usesTheme = false, followsLight = true, painted = PaintedLandscape.Ebru),
    AqsaSunset({ LookScenesText.aqsaSunset }, { LookScenesText.aqsaSunsetLine }, usesTheme = false, followsLight = false, place = WebPlace.Aqsa),
    AqsaBlue({ LookScenesText.aqsaBlue }, { LookScenesText.aqsaBlueLine }, usesTheme = false, followsLight = false, place = WebPlace.AqsaBlue),
    Makkah({ SharedPlacesText.makkah }, { LookScenesText.makkahLine }, usesTheme = false, followsLight = false, place = WebPlace.Makkah),
    Madinah({ SharedPlacesText.madinah }, { LookScenesText.madinahLine }, usesTheme = false, followsLight = false, place = WebPlace.Madinah),
    Java({ LookScenesText.java }, { LookScenesText.javaLine }, usesTheme = false, followsLight = false, place = WebPlace.Java),
    Sahel({ LookScenesText.sahel }, { LookScenesText.sahelLine }, usesTheme = false, followsLight = false, place = WebPlace.Sahel),
    Andalusia({ LookScenesText.andalusia }, { LookScenesText.andalusiaLine }, usesTheme = false, followsLight = false, place = WebPlace.Andalusia),
    Dusk({ LookStylesText.dusk }, { LookScenesText.mosqueLine }, usesTheme = false, followsLight = false, place = WebPlace.Dusk),
    Fjord({ LookScenesText.fjord }, { LookScenesText.fjordLine }, usesTheme = false, followsLight = false, place = WebPlace.Fjord),
    PlainSky({ LookScenesText.plainSky }, { LookScenesText.plainSkyLine }, usesTheme = false, followsLight = false),
    Quiet({ LookScenesText.quietPage }, { LookScenesText.quietPageLine }, usesTheme = true, followsLight = false);

    val label: String get() = labelWords()
    val line: String get() = lineWords()

    companion object {
        // Both stores save names. A picture taken out of the app opens the one that took its place: the photograph the dunes (owner, 2026-11), the tree, the town,
        // the valley and the sundial the drawn lake (2026-12-17), and the hand-drawn pictures their paintings, or the quiet page for the two on the theme's paper (2026-12-18).
        internal fun fromSavedName(name: String): ScenePicture = when (name) {
            "Photograph", "Poster" -> Dunes
            "Plant", "Tree", "Town", "Valley", "Sundial", "Stillwater" -> MountainLake
            "Courtyard" -> SunlitCourtyard
            "Grove", "Pattern" -> Quiet
            else -> valueOf(name)
        }

        // The lights of the drawn sky (turning stars, light only) went with it (2026-12-18): a choice saved with one is the sun and moon, which every painting shows.
        internal fun savedLight(name: String): SceneLight = when (name) {
            "TurningSky", "LightOnly" -> SceneLight.SunAndMoon
            else -> SceneLight.valueOf(name)
        }

        // The movements drawn over a picture went with the hand-drawn pictures (2026-12-18); a choice saved with one stands still. Breeze and rain are the shaders' own.
        internal fun savedMovement(name: String): SceneMovement = when (name) {
            "Rainfall" -> SceneMovement.Breeze
            "Clouds", "Leaves", "Snow", "Fireflies" -> SceneMovement.None
            else -> SceneMovement.valueOf(name)
        }
    }

    /** The download that brings this picture, a painting of ours, or null for a picture inside the app and for a background of the website, whose pack comes from its catalogue ([packId]). */
    val pack: DownloadPack? get() = painted?.pack

    /** The id of the download that brings this picture, a painting's or a website background's, or null for a picture inside the app. */
    val packId: String? get() = painted?.takeIf { it.painting != null }?.packId ?: place?.pack

    /**
     * Whether the picture can show [movement]: a painting's shader draws its own breeze and weather; Ebru's has no weather, so Breeze only runs its marbling (designer, 2026-12-17).
     * A website background moves as its scene does, which is offered as Breeze; the plain sky and the quiet page move nothing.
     */
    fun offers(movement: SceneMovement): Boolean = when {
        movement == SceneMovement.None -> true
        painted == PaintedLandscape.Ebru -> movement == SceneMovement.Breeze
        painted != null -> true
        place != null -> movement == SceneMovement.Breeze
        else -> false
    }

    /** The movements the reader can choose for this picture, None first. */
    val movements: List<SceneMovement> get() = SceneMovement.entries.filter(::offers)

    /**
     * The movement a picture is chosen with, which was a finished look of its own before the looks were folded into the pictures (owner, 2026-12-18: presets and scenes are the same thing):
     * the olive tree in its rain, every other picture that moves in its breeze, the others still.
     */
    val ownMovement: SceneMovement get() = when {
        this == OliveTree -> SceneMovement.Rain
        SceneMovement.Breeze in movements -> SceneMovement.Breeze
        else -> SceneMovement.None
    }

    /**
     * A movement saved for this picture. Until 2026-12-18 a picture that moves nothing (the quiet page) took any movement and ignored it, so such a saved movement is now None; a picture that
     * moves keeps what was saved, and one it cannot show stops the load where the settings are made.
     */
    internal fun loaded(movement: SceneMovement): SceneMovement = if (movements.size == 1) SceneMovement.None else movement
}

/** The pictures offered with the downloads of [ready] on the phone: those in the app and the drawn and painted places that are here, in their order. */
fun picturesWith(ready: ReadyPlaces): List<ScenePicture> = ScenePicture.entries.filter(ready::has)

/** What the light of a picture does with the hour. The fixed light stays a bright day; sun and moon cross the sky and the sky takes the colors of the hour. */
enum class SceneLight(private val labelWords: () -> String, private val lineWords: () -> String) {
    Fixed({ LookScenesText.fixedLight }, { LookScenesText.fixedLightLine }),
    SunAndMoon({ LookScenesText.followDay }, { LookScenesText.followDayLine });

    val label: String get() = labelWords()
    val line: String get() = lineWords()
}
