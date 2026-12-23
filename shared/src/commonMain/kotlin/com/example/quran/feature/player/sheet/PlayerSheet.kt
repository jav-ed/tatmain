package com.example.quran.feature.player.sheet

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciter
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.scene.window.SceneView
import com.example.quran.feature.player.sheet.face.AyahLens
import com.example.quran.feature.player.sheet.face.GO_TO
import com.example.quran.feature.player.sheet.face.OPTIONS
import com.example.quran.feature.player.sheet.face.PlayerFace
import com.example.quran.feature.player.sheet.pages.GoToPage
import com.example.quran.feature.player.sheet.pages.HeardPage
import com.example.quran.feature.player.sheet.pages.WHAT_YOU_HEAR
import com.example.quran.feature.player.sheet.pages.OptionsPage
import com.example.quran.feature.player.sheet.pages.PlayerOptions
import com.example.quran.feature.player.sheet.pages.SubPage
import com.example.quran.feature.player.sheet.pages.SurahSteps

/** What a screen reader offers for pulling the sheet up: the full reader at the ayah that plays. */
const val OPEN_IN_READER = "Open in the reader"

/** The pages of the sheet: its face, the two a door of the face opens, and the one behind the line under the reciter. */
internal enum class PlayerPage(val title: String) { Face(""), GoTo(GO_TO), Options(OPTIONS), Heard(WHAT_YOU_HEAR) }

// The sheet stands at this share of the height that is free, at most this high. The menu over the reader and the voices are only as tall as they need, the other pages are equally tall.
private const val SHEET_SHARE = 0.86f
private val SHEET_MAX = 780.dp

/**
 * The player in full, a sheet that opens from the player bar (feature A1). Its face ([PlayerFace]) holds everything a listener does most: the hour's band with the name of the surah and where the recitation is, in
 * whose voice, the seek bar and the transport, and under them the ayah that is recited. Two doors lead out of it: "Go to" ([GoToPage]) is the way out of the sheet (to the reader at this ayah, a skip of five or ten
 * ayat and the other surahs, any of them through "Go to a surah", which the sheet changes over to) and "Options" ([OptionsPage]) is how it plays (the reciter, speed, repeating each ayah, what happens when the
 * surah ends, the sleep timer and stopping). The way down in the corner of the face, the pull of the sheet and Back close it; Back on a page that a door opened returns to the face.
 * It acts at once and stays open, like the reading sheet, so a change can be heard behind it. With a [scene] the head stands on the land of the home's picture at this hour ([PlayerHead]).
 */
@Composable
fun PlayerSheet(
    state: PlayerState.Playing,
    surahName: String,
    reciterMark: @Composable (Reciter, Dp) -> Unit,
    ayahLens: AyahLens?,
    steps: SurahSteps,
    actions: PlayerActions,
    options: PlayerOptions,
    scene: SceneView?,
    modifier: Modifier = Modifier,
) {
    // The sheet opens on its face, every time; the face keeps its place in the scroll while a page of a door is open.
    var page by remember { mutableStateOf(PlayerPage.Face) }
    val faceScroll = rememberScrollState()
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = true, onBackCompleted = { if (page == PlayerPage.Face) actions.onClose() else page = PlayerPage.Face })
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        val height = minOf(maxHeight * SHEET_SHARE, SHEET_MAX)
        // The face's band reaches to the edges of the sheet, so the sheet pads nothing: the face and the pages place their own sides, top and foot.
        // The reader already shows the ayat. Its menu ends at Go to and Options.
        val compact = page == PlayerPage.Heard || ayahLens == null && state.following && page == PlayerPage.Face
        SheetSurface(if (compact) Modifier.heightIn(max = height) else Modifier.height(height), scrolls = false, padded = false) {
            val fade = motionSpec<Float>(Motion.QUICK_MILLIS)
            AnimatedContent(page, transitionSpec = { (fadeIn(fade) togetherWith fadeOut(fade)).using(null) }, label = "player page") { shown ->
                when (shown) {
                    PlayerPage.Face -> PlayerFace(state, surahName, reciterMark, ayahLens, actions, scene, options.heard, faceScroll) { page = it }
                    PlayerPage.GoTo -> SubPage(shown.title, { page = PlayerPage.Face }, state, surahName, actions) { GoToPage(state, surahName, steps, actions) }
                    PlayerPage.Options -> SubPage(shown.title, { page = PlayerPage.Face }, state, surahName, actions) { OptionsPage(state, options, actions) { page = PlayerPage.Heard } }
                    PlayerPage.Heard -> SubPage(shown.title, { page = PlayerPage.Face }, state, surahName, actions, low = true) { options.heard?.let { HeardPage(state, it, reciterMark) } }
                }
            }
        }
    }
}
