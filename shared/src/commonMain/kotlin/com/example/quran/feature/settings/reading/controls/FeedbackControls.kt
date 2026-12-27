package com.example.quran.feature.settings.reading.controls

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.language.words.SettingsReadingText
import com.example.quran.core.settings.ReadingSettings

/** How the app answers the reader's touch: the light vibration (see [com.example.quran.core.design.feedback.Ticks]). */
@Composable
internal fun FeedbackControls(settings: ReadingSettings, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit) {
    Column {
        SwitchRow(
            SettingsReadingText.vibration,
            settings.touchFeedback,
            { on -> onChange { it.copy(touchFeedback = on) } },
            description = SettingsReadingText.vibrationLine,
        )
        HairlineDivider()
        SwitchRow(
            SettingsReadingText.celebrate,
            settings.celebration,
            { on -> onChange { it.copy(celebration = on) } },
            description = SettingsReadingText.celebrateLine,
        )
    }
}
