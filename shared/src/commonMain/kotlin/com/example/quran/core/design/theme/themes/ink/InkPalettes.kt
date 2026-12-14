package com.example.quran.core.design.theme.themes.ink

import androidx.compose.ui.graphics.Color
import com.example.quran.core.design.theme.OpacitySteps
import com.example.quran.core.design.theme.ThemePalette

/**
 * Ink on paper, the default look (owner, 2026-12-11): the interface is black on paper or paper on black. Its rules and washes are the ink itself, not the gold, so the only
 * colour is the sky of the moment and the gold of the ayah markers.
 */
internal object InkPalettes {
    val light = palette(
        paper = Color(0xFFF5F2EA), raised = Color(0xFFFCFAF5), ink = Color(0xFF121210), gold = Color(0xFF82641D), isDark = false,
        foot = Color(0xFF2E2D29),
        steps = OpacitySteps(secondaryText = 0.66f, divider = 0.14f, highlight = 0.05f, scrim = 0.42f, veil = 0.80f, edge = 0.55f),
    )
    val night = palette(
        paper = Color(0xFF0B0B0B), raised = Color(0xFF151514), ink = Color(0xFFF2EFE8), gold = Color(0xFFCFAE66), isDark = true,
        // Full ink at night is a glaring slab, so the foot is a step above the paper.
        foot = Color(0xFF2C2C29),
        steps = OpacitySteps(secondaryText = 0.62f, divider = 0.15f, highlight = 0.07f, scrim = 0.55f, veil = 0.82f, edge = 0.50f),
    )

    // Change the ink once. Both faces use it for controls, rules and highlights.
    private fun palette(paper: Color, raised: Color, ink: Color, gold: Color, foot: Color, isDark: Boolean, steps: OpacitySteps) =
        ThemePalette(
            paper = paper, raised = raised, ink = ink, accent = ink, gold = gold, isDark = isDark,
            highlightTint = ink, lineTint = ink, foot = foot, onFoot = if (isDark) ink else paper, steps = steps,
        )
}
