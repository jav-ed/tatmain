package com.example.quran.feature.settings.reading

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.animateBounds
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.zIndex
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.RingButton
import com.example.quran.core.design.components.controls.buttons.SYMBOL_BUTTON_SIZE
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SettingsReadingText
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.withTranslationMovedUp
import com.example.quran.core.settings.withTranslationRemoved

/** Move the names between measured positions. Keep the buttons in their slots so a quick reversal lands. */
@Composable
internal fun ReadingOrder(
    shown: List<String>,
    translations: List<TranslationChoice>,
    onChange: ((ReadingSettings) -> ReadingSettings) -> Unit,
) {
    val reduced = LocalSystemReducesMotion.current
    val move = motionSpec<Rect>(Motion.FOLLOW_MILLIS)
    val fade = motionSpec<Float>(Motion.DONE_MILLIS)
    val colors = QuranTheme.colors
    var lifted by remember { mutableStateOf<String?>(null) }
    val emphasis = remember { Animatable(0f) }
    LaunchedEffect(shown, reduced) {
        if (!reduced && lifted in shown) {
            emphasis.snapTo(1f)
            emphasis.animateTo(0f, fade)
        }
        lifted = null
    }
    LookaheadScope {
        Column {
            shown.forEachIndexed { index, id ->
                key(id) {
                    val label = translations.first { it.id == id }.label
                    val raised = lifted == id && !reduced
                    val motion = if (reduced) Modifier else Modifier.animateBounds(
                        this@LookaheadScope, boundsTransform = BoundsTransform { _, _ -> move },
                    )
                    Column(Modifier.zIndex(if (raised) 1f else 0f)) {
                        if (index > 0) HairlineDivider()
                        val surface = if (!raised) Modifier else Modifier.drawBehind {
                            // Mask the crossing label while the selected source passes over it.
                            val room = Spacing.s.toPx()
                            drawRoundRect(
                                lerp(colors.background, colors.accent, .12f * emphasis.value),
                                topLeft = Offset(-room, 0f),
                                size = Size(size.width + room * 2, size.height),
                                cornerRadius = CornerRadius(room),
                            )
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.weight(1f).then(motion).then(surface).heightIn(min = Spacing.controlHeight),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                QuranText("${index + 1}. $label", QuranTheme.typography.body, Modifier.padding(vertical = Spacing.s))
                            }
                            if (index > 0) {
                                RingButton(LucideIcons.ChevronUp, SettingsReadingText.moveUp(label), {
                                    lifted = id
                                    onChange { it.withTranslationMovedUp(id) }
                                })
                            } else {
                                // Keep the label width unchanged as the first place trades with the second.
                                Spacer(Modifier.width(SYMBOL_BUTTON_SIZE))
                            }
                            RingButton(LucideIcons.X, SettingsReadingText.remove(label), {
                                lifted = null
                                onChange { it.withTranslationRemoved(id) }
                            }, atEnd = true)
                        }
                    }
                }
            }
        }
    }
}
