package com.example.quran

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.example.quran.core.language.words.PersonalBackupText
import com.example.quran.feature.personal.backup.BackupFiles
import com.example.quran.feature.personal.backup.OpenResult
import com.example.quran.feature.personal.backup.SaveResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

/**
 * Keeps the backup in a file the reader chooses and reads one back (feature P10), through the system's own file chooser (the Storage Access
 * Framework). The app asks for no storage permission: it gets to write the one file the reader names and to read the one the reader picks, in
 * the phone's storage or in an account the reader has there. It must be made while the activity is being created, because the activity wants to
 * know its result handlers before it starts. A turn of the phone while the chooser is open loses that answer, and the reader presses the button again.
 */
class BackupFileChooser(private val activity: ComponentActivity) {
    // The answer of the chooser that is open now: the file the reader chose, or null when they cancelled.
    private var answer: CompletableDeferred<Uri?>? = null

    private val createDocument = activity.registerForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_TYPE)) { answer?.complete(it) }
    private val openDocument = activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { answer?.complete(it) }

    val files = BackupFiles(save = ::save, open = ::open,
        portable = if (android.os.Build.VERSION.SDK_INT >= 26) com.example.quran.backup.PortablePage else null)

    private suspend fun save(fileName: String, text: String): SaveResult {
        val uri = ask { createDocument.launch(fileName) } ?: return SaveResult.Cancelled
        return try {
            withContext(Dispatchers.IO) {
                // "wt" empties the file first, so a file that was there before does not keep a tail of its old content.
                val output = activity.contentResolver.openOutputStream(uri, "wt") ?: return@withContext SaveResult.Failed(PersonalBackupText.placeNotWritable)
                output.use { it.write(text.encodeToByteArray()) }
                SaveResult.Saved
            }
        } catch (failed: IOException) {
            SaveResult.Failed(failed.message ?: PersonalBackupText.phoneRefused)
        }
    }

    private suspend fun open(): OpenResult {
        // Any kind of file can be picked, because a backup kept in a notes app or mailed to oneself comes back with whatever type that app gave it.
        val uri = ask { openDocument.launch(arrayOf("*/*")) } ?: return OpenResult.Cancelled
        return try {
            withContext(Dispatchers.IO) { read(uri) }
        } catch (failed: IOException) {
            OpenResult.Failed(PersonalBackupText.notRead(failed.message ?: PersonalBackupText.phoneRefused))
        }
    }

    // A backup is a few hundred kilobytes at most, so a file past this size is something else, and reading it all could fill the memory.
    private fun read(uri: Uri): OpenResult {
        val input = activity.contentResolver.openInputStream(uri) ?: return OpenResult.Failed(PersonalBackupText.notOpened)
        val bytes = ByteArrayOutputStream()
        input.use {
            val chunk = ByteArray(CHUNK_BYTES)
            while (true) {
                val read = it.read(chunk)
                if (read < 0) break
                bytes.write(chunk, 0, read)
                if (bytes.size() > MAX_FILE_BYTES) return OpenResult.Failed(PersonalBackupText.tooBig)
            }
        }
        // Bytes that are not text turn into replacement marks, and the restore then refuses the text as no backup. A real backup is exact UTF-8.
        return OpenResult.Opened(bytes.toString(Charsets.UTF_8.name()))
    }

    private suspend fun ask(launch: () -> Unit): Uri? {
        val pending = CompletableDeferred<Uri?>()
        answer = pending
        launch()
        return pending.await()
    }

    private companion object {
        const val BACKUP_TYPE = "application/json"
        const val MAX_FILE_BYTES = 20 * 1024 * 1024
        const val CHUNK_BYTES = 8 * 1024
    }
}
