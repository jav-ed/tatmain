package com.example.quran.core.design.scene.painted

import androidx.compose.ui.graphics.Color
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.mixed

/**
 * What stands behind the words of every painted landscape, for the ink finder ([com.example.quran.core.design.scene.time.SceneInk]). Each shader calms itself behind the date and the
 * prayer line (`home` 1): it caps the luma there at about 0.38, and the darker the hour, the darker the painting. So what stands behind the words is never brighter than the grey of that
 * cap, deepened toward the night sky as the light goes, and the ink stays light, as in the designer's frames at every hour.
 */
internal fun paintedBehindWords(tone: SkyTone): Color = mixed(SkyTone.Night.top, CAPPED, NIGHT_SHARE + (1f - NIGHT_SHARE) * tone.lit)

// The grey of the shaders' cap behind the words (luma .38 in display values), and how much of it stays in the dark of the night.
private val CAPPED = Color(0xFF616161)
private const val NIGHT_SHARE = .35f
