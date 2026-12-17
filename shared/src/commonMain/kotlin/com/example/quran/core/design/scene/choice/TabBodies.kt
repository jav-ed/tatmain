package com.example.quran.core.design.scene.choice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.scene.BodyPlace
import com.example.quran.core.scene.FINISHED_LOOKS
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.ScenePicture

/** What the reader's choices become: the way to change them, which the app keeps and saves. */
internal typealias Change = ((HomeSettings) -> HomeSettings) -> Unit

/**
 * The body of the sheet for [tab], the same for the home and the adhan: a row of cards for each part and no line that repeats them (owner, 2026-12-17: a card shows its choice and its name says
 * which). [sky] is the one the home is drawn in, so every card shows the same moment.
 * [pictures] are the pictures offered: those in the app and the drawn places that are on the phone ([com.example.quran.core.scene.picturesWith]).
 */
@Composable
internal fun TabBody(tab: PictureTab, settings: HomeSettings, sky: SkyNow, change: Change, hour: HourTry, pictures: List<ScenePicture>, active: Boolean = true) {
    when (tab) {
        PictureTab.Looks -> LooksBody(settings, sky, change, pictures)
        PictureTab.Picture -> PicturesBody(pictures, settings, sky, change, active)
        PictureTab.Light -> LightBody(settings, sky, change)
        PictureTab.Movement -> MovementBody(settings, sky, change)
        PictureTab.Hour -> HourPanel(hour)
    }
}

/** The line under a row of cards, or the words of a panel: quiet, on the margin of the sheet. */
@Composable
internal fun Caption(text: String) {
    QuranText(text, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary, modifier = Modifier.padding(horizontal = Spacing.l))
}

// The finished looks, each a picture, a light, a place of the sun and a movement chosen together. A look is only a way to start: it sets the four choices, and the reader changes each of them
// afterwards in the other tabs. The look that the choices are now is ringed, and a custom combination has no ring.
@Composable
private fun LooksBody(settings: HomeSettings, sky: SkyNow, change: Change, pictures: List<ScenePicture>) {
    // A look whose picture waits for its download is offered once it is here, like the picture itself.
    val looks = FINISHED_LOOKS.filter { it.scene.picture in pictures }
    val current = looks.firstOrNull { it.scene == settings.scene }
    ChoiceCards(looks, current, { it.label }, { look -> change { it.withScene(look.scene) } }) { look, modifier -> PicturePreview(look.scene, sky, modifier, CARD_CORNER) }
}

// Every picture, drawn in the light and the place of the sun the reader chose (a picture that cannot show that light is drawn in the light of sun and moon, as it will be once chosen), standing still.
// No line under this row (owner, 2026-11-07): the card is the picture and its name stands under it, while the lines of the other tabs say what a still cannot show. The line of a picture
// ([ScenePicture.line]) names the choice on the row of the Home page.
@Composable
private fun PicturesBody(pictures: List<ScenePicture>, settings: HomeSettings, sky: SkyNow, change: Change, active: Boolean) {
    ChoiceCards(pictures, settings.picture.takeIf { active }, { it.label }, { picture -> change { it.withPicture(picture) } }) { picture, modifier ->
        PicturePreview(settings.withPicture(picture).scene.still(), sky, modifier, CARD_CORNER)
    }
}

// The light of the picture, and where the sun and the moon stand when the light has them. Only the lights the picture can show are listed (a picture without a sky has no stars to turn), and the
// place of the sun is only offered with a light that has a sun on a picture that has a sky, so nothing in the sheet does nothing. No line under the cards (owner, 2026-12-17): the card and
// its name say the choice, a line repeating them is clutter.
@Composable
private fun LightBody(settings: HomeSettings, sky: SkyNow, change: Change) {
    val lights = SceneLight.entries.filter { settings.picture.offers(it) }
    ChoiceCards(lights, settings.light, { it.label }, { light -> change { it.copy(light = light) } }) { light, modifier -> PicturePreview(settings.scene.copy(light = light).still(), sky, modifier, CARD_CORNER) }
    if (settings.light == SceneLight.Fixed || !settings.picture.hasSky) return
    // Behind and in front are a difference of what stands over what, so each is drawn: the horizon of the picture at dawn, with the sun half hidden by the land or whole above it.
    Caption("Where the sun and moon sit")
    PlaceCards(settings, sky, change)
}

// The two places side by side, each half of the row: a window onto the horizon of the chosen picture in the chosen light, standing still, with the place as it would be drawn.
@Composable
private fun PlaceCards(settings: HomeSettings, sky: SkyNow, change: Change) {
    Row(Modifier.padding(horizontal = Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        BodyPlace.entries.forEach { place ->
            PreviewCard(place.label, selected = settings.bodyPlace == place, onClick = { change { it.copy(bodyPlace = place) } }, modifier = Modifier.weight(1f), ratio = HORIZON_RATIO) { modifier ->
                HorizonPreview(settings.scene.copy(place = place).still(), sky, modifier)
            }
        }
    }
}

// What moves in the picture: the movements the picture can show (clouds need a sky, a breeze needs something that sways) drawn as the one frame they stand still in. None is the one way to a
// still picture, on the home as in the adhan editor (owner, 2026-12-17: no Moving and Still buttons and no line under the cards); choosing a movement sets it moving. A phone that asks for
// less motion keeps the picture still whatever is chosen here, and the sheet says so.
@Composable
private fun MovementBody(settings: HomeSettings, sky: SkyNow, change: Change) {
    val movements = SceneMovement.entries.filter { settings.picture.offers(it) }
    // A reader who once chose Still with the old buttons sees None chosen, which is what the picture shows.
    val selected = if (!settings.moving) SceneMovement.None else settings.movement
    ChoiceCards(movements, selected, { it.label }, { movement ->
        change { it.copy(movement = movement, moving = true) }
    }) { movement, modifier ->
        PicturePreview(settings.scene.copy(movement = movement), sky, modifier, CARD_CORNER)
    }
    if (LocalSystemReducesMotion.current && selected != SceneMovement.None) Caption("Reduced motion is on.")
}
