package com.example.quran

import android.content.ClipData
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Hands the picture of an ayah or selected passage (feature P9) to the system's share sheet. The picture is written as a PNG into the app's cache folder, which
 * is not backed up, and given to the chosen app through a [FileProvider] with the right to read that one file. Only the last picture is kept:
 * the folder is emptied before the next one is written, so it never holds more than one.
 */
class ShareImage(private val activity: ComponentActivity) {
    suspend fun share(image: ImageBitmap, fileName: String) {
        val file = withContext(Dispatchers.IO) {
            val folder = File(activity.cacheDir, FOLDER).apply { mkdirs() }
            folder.listFiles()?.forEach { it.delete() }
            File(folder, fileName).also { target ->
                target.outputStream().use { check(image.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)) { "The picture could not be written as PNG" } }
            }
        }
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        // The right to read goes with the clip, which is what the chooser passes on to the app that is picked.
        send.clipData = ClipData.newRawUri(null, uri)
        activity.startActivity(Intent.createChooser(send, null))
    }

    private companion object {
        // The folder named in res/xml/file_paths.xml.
        const val FOLDER = "shared"
    }
}
