package com.example.quran.feature.prayer.adhan.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.downloads.PackSheetLayer
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.PackState
import com.example.quran.core.prayer.adhan.background.PlayerBackgrounds
import com.example.quran.feature.prayer.adhan.player.scene.canvas.PresetArt

@Composable
internal fun BackgroundPicker(center: DownloadCenter, close: () -> Unit) {
    var details by rememberSaveable { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Presets(center, { details = it }, dark = true, onSelected = close)
        }
        PresetDownload(center, details, { details = null }, close)
    }
}

@Composable
internal fun BoxScope.PresetDownload(center: DownloadCenter, id: String?, dismiss: () -> Unit, onSelected: () -> Unit = {}) {
    PackSheetLayer(center, id, onClose = dismiss, onUse = {
        checkNotNull(center.backgrounds).choose(it.id)
        onSelected()
    })
}

/** One catalogue for the editor and player. Swatches convey the light without fetching nine paintings to browse. */
@Composable
internal fun Presets(center: DownloadCenter, details: (String) -> Unit, dark: Boolean = false, onSelected: () -> Unit = {}) {
    val art = checkNotNull(center.backgrounds)
    val packs = center.packsByKind[AssetKind.Background].orEmpty()
    val states by center.states.collectAsState()
    val chosen by art.selection.collectAsState()
    val issue by art.problem.collectAsState()
    val loading by art.loading.collectAsState()
    val current = chosen?.takeIf { it == PlayerBackgrounds.CUSTOM || states[it] == PackState.Ready } ?: PlayerBackgrounds.PLAIN
    val type = QuranTheme.typography
    val colors = QuranTheme.colors
    val ink = if (dark) Dusk.ink else colors.text
    val soft = if (dark) Dusk.quiet else colors.textSecondary
    val selectedInk = if (dark) Dusk.gold else colors.accent
    val cardWidth = 106.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.65f)
    fun select(id: String) {
        art.choose(id)
        onSelected()
    }
    @Composable fun Choice(id: String, title: String, status: String, onClick: () -> Unit) {
        val active = current == id
        if (!dark) {
            Column(Modifier.width(cardWidth)
                .semantics { selected = active }.clip(ControlStyle.standard)
                .clickable(role = Role.RadioButton, onClick = onClick), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Box(Modifier.fillMaxWidth().height(98.dp).clip(ControlStyle.standard)
                    .border(if (active) 2.dp else 0.dp, if (active) colors.ornament else Color.Transparent, ControlStyle.standard)) {
                    PresetArt(id, Modifier.fillMaxSize())
                    if (active) LucideIcon(LucideIcons.Check, Dusk.lake, Modifier.align(Alignment.TopEnd)
                        .padding(Spacing.s).background(Dusk.gold, androidx.compose.foundation.shape.CircleShape)
                        .padding(Spacing.xs), size = IconSize.inline)
                }
                QuranText(title, type.label, color = ink)
                QuranText(status, type.caption, color = soft)
            }
            return
        }
        Row(Modifier.fillMaxWidth().semantics { selected = active }.clip(ControlStyle.standard)
            .clickable(role = Role.RadioButton, onClick = onClick).heightIn(min = Spacing.touchTarget)
            .padding(vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            PresetArt(id, Modifier.size(46.dp, 54.dp).clip(ControlStyle.standard))
            Column(Modifier.weight(1f)) {
                QuranText(title, type.body, color = if (active) selectedInk else ink)
                if (status.isNotEmpty()) QuranText(status, type.caption, color = soft)
            }
            LucideIcon(if (active) LucideIcons.Check else LucideIcons.ChevronRight,
                if (active) selectedInk else soft, size = IconSize.regular)
        }
    }
    Column {
        if (packs.isEmpty() || issue != null) {
            val label = if (loading) "Checking backgrounds…" else issue ?: "Loading backgrounds…"
            QuranText(if (loading) label else "$label · Retry", type.label,
                Modifier.fillMaxWidth().clickable(enabled = !loading, role = Role.Button) { art.open(center) }
                    .heightIn(min = Spacing.touchTarget).padding(horizontal = if (dark) 0.dp else Spacing.l, vertical = Spacing.m), color = soft)
        }
    }
    val choices: @Composable () -> Unit = {
        for (pack in packs) {
            val state = states[pack.id]
            val status = when (state) {
                PackState.Ready -> if (current == pack.id) "Selected" else "On this phone"
                PackState.Waiting -> "Queued"
                PackState.WaitingForWifi -> "Waiting for Wi-Fi"
                is PackState.Working -> "Downloading…"
                is PackState.Failed -> "Retry"
                is PackState.Paused -> "Continue"
                else -> formatBytes(pack.bytes)
            }
            Choice(pack.id, pack.title, status) {
                if (state == PackState.Ready) select(pack.id) else details(pack.id)
            }
        }
        Choice(PlayerBackgrounds.PLAIN, "Plain sky", "No download") { select(PlayerBackgrounds.PLAIN) }
        if (dark) Choice(PlayerBackgrounds.CUSTOM, "My scene", "From Adhan screen") { select(PlayerBackgrounds.CUSTOM) }
    }
    if (dark) Column { choices() }
    else {
        val density = LocalDensity.current
        val initial = with(density) {
            val at = if (current == PlayerBackgrounds.PLAIN) packs.size else packs.indexOfFirst { it.id == current }
            ((cardWidth + Spacing.m) * (at-1).coerceAtLeast(0)).roundToPx()
        }
        Row(Modifier.horizontalScroll(rememberScrollState(initial)).padding(horizontal = Spacing.l),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m)) { choices() }
    }
}
