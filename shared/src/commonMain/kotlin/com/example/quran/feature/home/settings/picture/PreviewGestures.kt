package com.example.quran.feature.home.settings.picture

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import com.example.quran.core.language.words.HomeText
import com.example.quran.core.scene.ScenePicture

/** This layer sits below the controls and draws the picture ([render]); a tap shows or hides the controls. A drag is consumed, so letting go after it does not toggle them. */
@Composable
internal fun BoxScope.PreviewGestures(
    picture: ScenePicture,
    controls: Boolean,
    toggleControls: () -> Unit,
    render: @Composable () -> Unit,
) {
    render()
    val toggle by rememberUpdatedState(toggleControls)
    Box(Modifier.matchParentSize()
        .pointerInput(Unit) { detectDragGestures { event, _ -> event.consume() } }
        .pointerInput(Unit) { detectTapGestures { toggle() } }
        .semantics {
            contentDescription = picture.label
            onClick(if (controls) HomeText.hideControls else HomeText.showControls) { toggle(); true }
        })
}
