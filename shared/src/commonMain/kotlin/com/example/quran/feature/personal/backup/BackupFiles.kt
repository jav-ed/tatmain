package com.example.quran.feature.personal.backup

import com.example.quran.resources.Res
import com.example.quran.resources.overview_dusk

/**
 * The backup as a file on the phone (feature P10): where the reader keeps it is the system's own file chooser, so the app needs no storage
 * permission and sees only the one file the reader picks. A platform that has no such chooser passes null and the page offers only the text.
 * Both calls wait for the reader, who may cancel.
 */
fun interface PortableBackup {
    @androidx.compose.runtime.Composable
    fun Page(
        metadata: com.example.quran.core.model.QuranMetadata,
        downloads: com.example.quran.core.download.install.DownloadCenter?,
        back: () -> Unit,
        legacy: @androidx.compose.runtime.Composable (() -> Unit) -> Unit,
    )
}

class BackupFiles(
    /** Asks the reader where to keep a file called [fileName] and writes [text] into it. */
    val save: suspend (fileName: String, text: String) -> SaveResult,
    /** Asks the reader for a file and gives back its text. */
    val open: suspend () -> OpenResult,
    val portable: PortableBackup? = null,
)

sealed interface SaveResult {
    data object Saved : SaveResult

    data object Cancelled : SaveResult

    /** The file could not be written. [reason] is a short phrase for the reader. */
    data class Failed(val reason: String) : SaveResult
}

sealed interface OpenResult {
    data class Opened(val text: String) : OpenResult

    data object Cancelled : OpenResult

    /** The file could not be read. [reason] is a sentence for the reader. */
    data class Failed(val reason: String) : OpenResult
}

@androidx.compose.runtime.Composable
fun backupLandscape() = org.jetbrains.compose.resources.painterResource(Res.drawable.overview_dusk)
