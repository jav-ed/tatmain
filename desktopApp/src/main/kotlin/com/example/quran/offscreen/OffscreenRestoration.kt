package com.example.quran.offscreen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi

/** A local registry/disposal cycle only. Desktop Compose 1.12.1 leaves platformEncodeDecode unimplemented. */
internal class OffscreenRestoration {
    private var present by mutableStateOf(true)
    private var generation by mutableIntStateOf(0)
    private var saved: Map<String, List<Any?>>? = null
    private var current: SaveableStateRegistry? = null

    @Composable
    fun Content(content: @Composable () -> Unit) {
        val parent = checkNotNull(LocalSaveableStateRegistry.current) { "The offscreen host has no saveable-state registry" }
        val registry = remember(generation) { SaveableStateRegistry(saved, parent::canBeSaved) }
        SideEffect { current = registry }
        if (present) CompositionLocalProvider(LocalSaveableStateRegistry provides registry, content = content)
    }

    @OptIn(ExperimentalTestApi::class)
    fun restoreLocal(compose: ComposeUiTest) {
        check(compose.mainClock.autoAdvance) { "restore: local requires the settled app clock, not a moving/hand-clock preview" }
        compose.runOnIdle {
            saved = checkNotNull(current) { "The app has not published its saveable-state registry" }.performSave()
            present = false
        }
        compose.waitForIdle()
        compose.runOnIdle { generation++; present = true }
        compose.waitForIdle()
    }

    /** Fresh composition and view models against the same stores; deliberately no registry restoration. */
    @OptIn(ExperimentalTestApi::class)
    fun restartFromStorage(compose: ComposeUiTest, clearViewModels: () -> Unit) {
        check(compose.mainClock.autoAdvance) { "restart: saved requires the settled app clock" }
        compose.runOnIdle { present = false }
        compose.waitForIdle()
        compose.runOnIdle {
            clearViewModels()
            saved = null
            generation++
            present = true
        }
        compose.waitForIdle()
    }
}
