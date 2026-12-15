package com.example.quran.entries

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.example.quran.feature.translation.TranslationSheet

/** Each navigation entry owns its modal state, including the first-run page above Home. */
@Composable
internal fun ScreenWiring.WithTranslationPicker(page: @Composable (open: () -> Unit) -> Unit) {
    var visible by rememberSaveable { mutableStateOf(false) }
    Box {
        Box(if (visible) Modifier.clearAndSetSemantics {} else Modifier) {
            page { visible = true }
        }
        TranslationSheet(visible, state.settings, state.translationChoices, state.downloads, actions.changeSettings) {
            visible = false
        }
    }
}
