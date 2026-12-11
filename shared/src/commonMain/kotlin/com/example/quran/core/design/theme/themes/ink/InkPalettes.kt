package com.example.quran.core.design.theme.themes.ink

import androidx.compose.ui.graphics.Color
import com.example.quran.core.design.theme.OpacitySteps
import com.example.quran.core.design.theme.ThemePalette

/**
 * Ink on paper, the default look (owner, 2026-12-11): the interface is black on paper or paper on black. Its rules and washes are the ink itself, not the gold, so the only
 * colour is the sky of the moment and the gold of the ayah markers.
 */
internal object InkPalettes {
    val light = ThemePalette(
        paper = Color(0xFFF5F2EA), raised = Color(0xFFFCFAF5), ink = Color(0xFF121210), accent = Color(0xFF121210), gold = Color(0xFF82641D), isDark = false,
        highlightTint = Color(0xFF121210), lineTint = Color(0xFF121210),
        foot = Color(0xFF2E2D29), onFoot = Color(0xFFF5F2EA),
        steps = OpacitySteps(secondaryText = 0.66f, divider = 0.14f, highlight = 0.05f, scrim = 0.42f, veil = 0.80f, edge = 0.55f),
    )
    val night = ThemePalette(
        paper = Color(0xFF0B0B0B), raised = Color(0xFF151514), ink = Color(0xFFF2EFE8), accent = Color(0xFFF2EFE8), gold = Color(0xFFCFAE66), isDark = true,
        highlightTint = Color(0xFFF2EFE8), lineTint = Color(0xFFF2EFE8),
        // Full ink at night is a glaring slab, so the foot is a step above the paper.
        foot = Color(0xFF2C2C29), onFoot = Color(0xFFF2EFE8),
        steps = OpacitySteps(secondaryText = 0.62f, divider = 0.15f, highlight = 0.07f, scrim = 0.55f, veil = 0.82f, edge = 0.50f),
    )
}
