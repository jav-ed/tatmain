package com.example.quran.feature.settings.reading.controls

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.settings.ReadingSettings

/** How the app answers the reader's touch: the light vibration (see [com.example.quran.core.design.feedback.Ticks]). */
@Composable
internal fun FeedbackControls(settings: ReadingSettings, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit) {
    Column {
        SwitchRow(
            "Light vibration",
            settings.touchFeedback,
            { on -> onChange { it.copy(touchFeedback = on) } },
            description = "A small tick when you hold an ayah, save one, when something you wrote is taken away after you said yes, and when a download is done. Nothing while you read or scroll. Your phone's own setting for touch feedback applies too.",
        )
        HairlineDivider()
        SwitchRow(
            "Celebrate a finished reading day",
            settings.celebration,
            { on -> onChange { it.copy(celebration = on) } },
            description = "When you mark today's portion of your reading goal as read, or finish the goal, the rosette of the app fills and sends out its rings, quietly and for a moment. It is off unless you want it, because the goal is a gentle one.",
        )
    }
}
