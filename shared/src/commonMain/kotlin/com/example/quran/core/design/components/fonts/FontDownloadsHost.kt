package com.example.quran.core.design.components.fonts

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.downloads.pack.PackSheetLayer
import com.example.quran.core.design.typography.LatinFont
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.PackState
import com.example.quran.core.fonts.FontCatalog
import com.example.quran.core.fonts.LocalDownloadedFonts
import com.example.quran.core.language.words.DownloadsFontsText
import com.example.quran.core.settings.ReadingSettings

/** True selects the translation face, false the interface, null restores an existing saved choice without changing it. */
class FontDownloads(val center: DownloadCenter, val open: (LatinFont, Boolean?) -> Unit) {
    fun action(font: LatinFont, forTranslation: Boolean) {
        val id = FontCatalog.ID_PREFIX + font.name
        when (center.stateOf(id)) {
            PackState.Waiting, PackState.WaitingForWifi, is PackState.Working -> center.pause(id)
            is PackState.Paused, is PackState.Failed -> center.get(id)
            else -> open(font, forTranslation)
        }
    }
}

val LocalFontDownloads = staticCompositionLocalOf<FontDownloads?> { null }

/** One full-screen sheet layer serves nested font controls too; an inner settings column must not constrain its size. */
@Composable
fun FontDownloadsHost(center: DownloadCenter?, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit, content: @Composable () -> Unit) {
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var translation by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val access = remember(center) { center?.let { FontDownloads(it) { font, target -> translation = target; openId = FontCatalog.ID_PREFIX + font.name } } }
    val fonts = LocalDownloadedFonts.current
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalFontDownloads provides access, content = content)
        if (center != null) {
            // A receipt is published before its verified platform family is constructed off the main thread.
            val states = if (openId != null) center.states.collectAsState().value else emptyMap()
            val removing by center.removalState.collectAsState()
            val usable = openId?.let { fonts.available(FontCatalog.fontOf(it)) && states[it] == PackState.Ready && it !in removing?.ids.orEmpty() } == true
            val use: ((com.example.quran.core.download.model.DownloadPack) -> Unit)? = if (!usable || translation == null) null else { pack ->
                val font = FontCatalog.fontOf(pack.id)
                onChange { if (translation == true) it.copy(translationFont = font) else it.copy(interfaceFont = font) }
            }
            PackSheetLayer(center, openId, onClose = { openId = null }, onUse = use, useWords = if (translation == true) DownloadsFontsText.useForTranslations else DownloadsFontsText.useForInterface)
        }
    }
}
