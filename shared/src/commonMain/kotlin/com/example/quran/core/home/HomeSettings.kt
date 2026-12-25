package com.example.quran.core.home

import com.example.quran.core.language.words.HomeText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.scene.STARTING_SCENE
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.Atmosphere
import com.example.quran.core.scene.AtmosphereSettings
import com.example.quran.core.scene.checkEffects
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.scene.Scene
import com.example.quran.core.scene.ReadyPlaces

/**
 * What a slide can bring: a view that opens over the home (all features is one too), or nothing (the slide does nothing and the home stays quiet). [Duas] is a choice only in a build that
 * holds a duas file (Project_Manag/Docs/Dua/plan.md): the page where the reader chooses does not list it otherwise, and a saved choice that meets a build without the file stops where the view
 * would open, with the reason.
 */
enum class HomeContent {
    Prayer,
    /** The surahs with the place to continue from, named like the page it opens (owner, 2026-12-11). */
    Quran,
    Calendar,
    Yours,
    Duas,
    AllFeatures,
    Nothing;

    val label: String get() = when (this) {
        Prayer -> SharedPagesText.prayerTimes
        Quran -> SharedPagesText.allSurahs
        Calendar -> HomeText.theCalendar
        Yours -> SharedPagesText.yours
        Duas -> SharedPagesText.duas
        AllFeatures -> SharedPagesText.overview
        Nothing -> HomeText.nothing
    }
}

/**
 * What the reader chose for the home: the starting picture, the light over it ([SceneLight]) and what moves in it ([SceneMovement], which the reader can let stand still with [moving]), what each direction of the finger brings, the two quiet extras (the line that names the next prayer, and keeping the arrows at the
 * edges that show which way each slide goes: [showArrows]) and whether the home has done teaching ([hintSeen], saved under its old name from when it only meant that the hint had been
 * shown): it turns true when a finger slides the home once, or when the reader switches "Show how to slide" off in the settings, and false again when the reader switches it back on. While it is
 * false each visit teaches, with a hand that shows each slide in turn (the names under the arrows where the device asks for less motion). A content other than [HomeContent.Nothing] sits on one direction at most:
 * [assign] swaps two directions when the content chosen is already used, so the settings can never say the same view twice. The defaults are the owner's reading of the
 * slides: up the prayer times, right the Quran, left the calendar, down all features (Project_Manag/Docs/Design/Home/brainstorm_Directions_And_Scenes.md).
 */
data class HomeSettings(
    val picture: ScenePicture = STARTING_SCENE.picture,
    val up: HomeContent = HomeContent.Prayer,
    val right: HomeContent = HomeContent.Quran,
    val left: HomeContent = HomeContent.Calendar,
    val down: HomeContent = HomeContent.AllFeatures,
    val showPrayerLine: Boolean = true,
    /** The arrows stay at the edges also after the reader has slid. Off, they are there only while the home is being learned ([arrowsShown]; owner, 2026-12-11: shown all the time they were ugly). */
    val showArrows: Boolean = false,
    val hintSeen: Boolean = false,
    /** Two quick taps on the bare home open the reader where the reading stopped (owner, 2026-12-22). A switch and no list of views as for the slides: those already bring every view. */
    val doubleTapReads: Boolean = true,
    val light: SceneLight = SceneLight.SunAndMoon,
    val movement: SceneMovement = if (picture == STARTING_SCENE.picture) STARTING_SCENE.movement else SceneMovement.None,
    val moving: Boolean = true,
    val tuning: AtmosphereSettings = AtmosphereSettings(),
    val effects: Set<Atmosphere> = emptySet(),
) {
    init {
        val used = FingerDirection.entries.map(::contentOf).filter { it != HomeContent.Nothing }
        require(used.size == used.toSet().size) { "A content sits on one direction at most, but the directions say up=$up right=$right left=$left down=$down" }
        picture.checkEffects(effects, movement)
        require(picture.offers(movement)) { "The picture $picture cannot show the movement $movement; a picture is chosen with withPicture, which drops what the new one cannot show" }
    }

    /** Whether the arrows stand at the edges: until a finger has slid the home once ([hintSeen]), and from then on only where the reader keeps them ([showArrows]). */
    val arrowsShown: Boolean get() = showArrows || !hintSeen

    /** The three choices that draw the picture. */
    val scene: Scene get() = Scene(picture, light, movement, tuning, effects)

    /** The scene the home draws: with its movement only when the reader lets it move ([moving]) and the phone does not ask for less motion ([systemStill]). */
    fun sceneShown(systemStill: Boolean): Scene = if (moving && !systemStill) scene else scene.still()

    /**
     * [chosen] is the starting picture from now on, with its own movement ([ScenePicture.ownMovement]), as a finished look brought it before the looks were folded into the pictures
     * (owner, 2026-12-18). The light stays.
     */
    fun withPicture(chosen: ScenePicture): HomeSettings {
        if (chosen == picture) return this
        val kept = effects.filterTo(mutableSetOf()) { it.availableOn(chosen) }
        val motion = when {
            kept.isEmpty() -> chosen.ownMovement
            movement == SceneMovement.None -> SceneMovement.None
            else -> SceneMovement.Breeze
        }
        return copy(picture = chosen, movement = motion, effects = kept)
    }

    /** A whole scene: its picture, light and movement, all at once. */
    fun withScene(chosen: Scene): HomeSettings = copy(picture = chosen.picture, light = chosen.light, movement = chosen.movement, tuning = chosen.tuning, effects = chosen.effects)

    /**
     * What the home can draw with the paintings of [ready]: these choices, or, while the chosen painting is not on the phone (not fetched yet, or taken off it because it changed at our
     * server, and the picture page offers it again), the starting scene, Ebru, which is in the app. The choice stays saved, so the painting comes back once it is fetched.
     */
    fun drawableWith(ready: ReadyPlaces): HomeSettings = if (ready.has(picture)) this else withScene(STARTING_SCENE)

    fun contentOf(direction: FingerDirection): HomeContent = when (direction) {
        FingerDirection.Up -> up
        FingerDirection.Right -> right
        FingerDirection.Left -> left
        FingerDirection.Down -> down
    }

    /** The view a slide this way brings, or null when the reader chose Nothing for it: the slide then does nothing at all. */
    fun bringing(direction: FingerDirection): HomeContent? = contentOf(direction).takeIf { it != HomeContent.Nothing }

    /** The direction that brings [content], or null when none does (the prayer times may be left off the slides, then the line at the bottom opens their page). */
    fun directionOf(content: HomeContent): FingerDirection? {
        require(content != HomeContent.Nothing) { "Nothing sits on any number of directions, so it has no direction" }
        return FingerDirection.entries.firstOrNull { contentOf(it) == content }
    }

    /** [direction] brings [content] from now on. A content that another direction brings changes places with this direction's old one. */
    fun assign(direction: FingerDirection, content: HomeContent): HomeSettings {
        val now = FingerDirection.entries.associateWith(::contentOf).toMutableMap()
        val holder = if (content == HomeContent.Nothing) null else FingerDirection.entries.firstOrNull { it != direction && now.getValue(it) == content }
        // Both places are set before the settings are built, so the uniqueness check never sees the content twice.
        if (holder != null) now[holder] = now.getValue(direction)
        now[direction] = content
        return copy(up = now.getValue(FingerDirection.Up), right = now.getValue(FingerDirection.Right), left = now.getValue(FingerDirection.Left), down = now.getValue(FingerDirection.Down))
    }

    /** How many directions bring something, for the line of the settings row ("3 slides"). */
    val slideCount: Int get() = FingerDirection.entries.count { contentOf(it) != HomeContent.Nothing }
}
