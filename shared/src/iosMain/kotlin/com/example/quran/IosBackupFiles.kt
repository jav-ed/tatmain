package com.example.quran

import com.example.quran.feature.personal.backup.BackupFiles
import com.example.quran.feature.personal.backup.OpenResult
import com.example.quran.feature.personal.backup.SaveResult
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfURL
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UniformTypeIdentifiers.UTTypeItem
import platform.darwin.NSObject
import platform.posix.memcpy

/**
 * Keeps the backup in a file the reader chooses and reads one back (feature P10), through the Files sheet of iOS, as BackupFileChooser does on Android. The app sees
 * only the one file the reader names or picks.
 */
internal val iosBackupFiles = BackupFiles(save = ::save, open = ::open)

// UIKit holds a delegate only weakly, so the one of the sheet that is open is kept here until it has answered.
private var asked: PickerAnswer? = null

private suspend fun save(fileName: String, text: String): SaveResult {
    val file = withContext(Dispatchers.IO) { handOver(fileName, text.encodeToByteArray()) }
    return if (ask { UIDocumentPickerViewController(forExportingURLs = listOf(file), asCopy = true) } == null) SaveResult.Cancelled else SaveResult.Saved
}

// Any kind of file can be picked, because a backup mailed to oneself comes back with whatever type that app gave it.
private suspend fun open(): OpenResult {
    val file = ask { UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeItem), asCopy = true) } ?: return OpenResult.Cancelled
    return withContext(Dispatchers.IO) { read(file) }
}

private suspend fun ask(sheet: () -> UIDocumentPickerViewController): NSURL? = withContext(Dispatchers.Main) {
    val answer = PickerAnswer()
    asked = answer
    val picker = sheet()
    picker.delegate = answer
    topController().presentViewController(picker, animated = true, completion = null)
    try {
        answer.file.await()
    } finally {
        if (asked === answer) asked = null
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun read(file: NSURL): OpenResult = memScoped {
    val problem = alloc<ObjCObjectVar<NSError?>>()
    val data = NSData.dataWithContentsOfURL(file, options = 0u, error = problem.ptr)
        ?: return OpenResult.Failed("This file could not be read: ${problem.value?.localizedDescription ?: "the phone refused it"}.")
    val size = data.length.toLong()
    if (size > MAX_FILE_BYTES) return OpenResult.Failed("This file is too big to be a backup.")
    val bytes = ByteArray(size.toInt())
    if (bytes.isNotEmpty()) bytes.usePinned { memcpy(it.addressOf(0), data.bytes, data.length) }
    // Bytes that are not text turn into replacement marks, and the restore then refuses the text as no backup.
    OpenResult.Opened(bytes.decodeToString())
}

private class PickerAnswer : NSObject(), UIDocumentPickerDelegateProtocol {
    /** The file the reader chose, null when they closed the sheet. */
    val file = CompletableDeferred<NSURL?>()

    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        file.complete(checkNotNull(didPickDocumentsAtURLs.firstOrNull() as? NSURL) { "The Files sheet answered without a file" })
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        file.complete(null)
    }
}

private const val MAX_FILE_BYTES = 20L * 1024 * 1024
