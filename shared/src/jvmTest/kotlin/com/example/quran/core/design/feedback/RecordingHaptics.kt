package com.example.quran.core.design.feedback

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/** Stands in for the phone's vibration in a check and writes down what was asked of it. */
class RecordingHaptics : HapticFeedback {
    val given = mutableListOf<HapticFeedbackType>()

    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        given += hapticFeedbackType
    }
}
