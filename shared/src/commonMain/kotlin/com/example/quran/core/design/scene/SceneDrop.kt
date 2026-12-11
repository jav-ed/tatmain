package com.example.quran.core.design.scene

import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.design.scene.pictures.skyScene

/**
 * How far to lower the drawing of a picture (a share of the height, for SceneBackdrop's landDrop) so it keeps clear of words that stand in the middle of the screen and end at [wordsBottom]
 * (the phrase of the adhan screen; the home's own date stands at the top and needs none of this). The subject of the picture (the crown of the tree, the palms, the large moon) is lowered under the
 * words, and the horizon at least [ARCH_ROOM] under them, so the sun and the moon still rise in an arch between the words and the land. A picture with no sky, or on the paper of the theme, is
 * not lowered: it has no sky to fill the room above it. Lowering only takes away ground at the foot, which the screen covers least.
 */
internal fun ScenePicture.landDropUnder(wordsBottom: Float): Float {
    if (!hasSky && this != ScenePicture.Moon) return 0f
    val spec = skyScene()
    // The large moon of "Moon of the month" is its subject; on a phone it begins at this share of the height (LargeMoonLayer: its middle at 0.47, a third of the width across).
    val subjectTop = if (this == ScenePicture.Moon) LARGE_MOON_TOP else spec.ground.subjectTop
    return maxOf(0f, wordsBottom + ARCH_ROOM - spec.horizon, wordsBottom + SUBJECT_GAP - subjectTop)
}

// The least room between the words and the horizon, so the path of the sun and the moon is still an arch (its foot lies a little under the land).
private const val ARCH_ROOM = 0.18f

// The room between the foot of the words and the top of the subject.
private const val SUBJECT_GAP = 0.04f

private const val LARGE_MOON_TOP = 0.39f
