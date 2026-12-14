package com.javedab.motionlab

import android.animation.ValueAnimator
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.rive.Result
import app.rive.Rive
import app.rive.RiveFileSource
import app.rive.rememberArtboardResult
import app.rive.rememberRiveFile
import app.rive.rememberRiveWorker
import app.rive.rememberStateMachineResult

private fun <T> Result<T>.loaded(resource: String): T? = when (this) {
    Result.Loading -> null
    is Result.Error -> throw IllegalStateException("Rive could not open $resource", throwable)
    is Result.Success -> value
}

// Deliberately isolated from the lab clock. The current API plays the authored state machine.
@Composable
internal fun RivePlayback(bytes: ByteArray) {
    val worker = rememberRiveWorker()
    val result = rememberRiveFile(RiveFileSource.Bytes(bytes), worker)
    val file = result.loaded("dawn.riv") ?: return Label("Loading Dawn…", 16)
    var running by rememberSaveable { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    var run by remember { mutableIntStateOf(0) }
    val palette = Colors.current
    Column(
        Modifier.widthIn(max = 590.dp).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Label("Dawn", 30, title = true)
        key(run) { Sky(file, running) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.size(86.dp, 48.dp).clip(CircleShape).background(palette.accent)
                .clickable(role = Role.Button) { running = !running }, contentAlignment = Alignment.Center) {
                Label(if (running) "Pause" else "Play", 15, palette.paper)
            }
            Box(Modifier.height(48.dp).clickable(role = Role.Button) {
                run++
                running = false
            }, contentAlignment = Alignment.Center) {
                Label("Reset", 15, palette.accent)
            }
            Spacer(Modifier.weight(1f))
            Label("Rive  /  Sky", 13, palette.accent)
        }
    }
}

@Composable
private fun Sky(file: app.rive.RiveFile, running: Boolean) {
    val board = rememberArtboardResult(file, "Dawn").loaded("artboard Dawn") ?: return
    val machine = rememberStateMachineResult(board, "Sky").loaded("state machine Sky") ?: return
    Rive(
        file = file,
        artboard = board,
        stateMachine = machine,
        playing = running,
        modifier = Modifier.fillMaxWidth().aspectRatio(900f / 504f).clip(RoundedCornerShape(18.dp))
    )
}
