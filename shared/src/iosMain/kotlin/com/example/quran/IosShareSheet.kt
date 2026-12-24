package com.example.quran

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.UIKit.UIActivityViewController
import platform.UIKit.popoverPresentationController

/** Hands a plain text to the system's share sheet (feature P8). */
internal fun shareText(text: String) = share(text)

/** Hands the picture of an ayah or selected passage to the share sheet (feature P9), as a PNG file so it keeps its name. Only the last picture is kept, see [handOver]. */
internal suspend fun shareImage(image: ImageBitmap, fileName: String) {
    val file = withContext(Dispatchers.IO) {
        val png = checkNotNull(Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)) { "The picture $fileName could not be written as PNG" }
        handOver(fileName, png.bytes)
    }
    withContext(Dispatchers.Main) { share(file) }
}

// On an iPad the sheet is a popover and needs a view to hang from, or it stops the app.
private fun share(what: Any) {
    val top = topController()
    val sheet = UIActivityViewController(activityItems = listOf(what), applicationActivities = null)
    sheet.popoverPresentationController?.sourceView = top.view
    top.presentViewController(sheet, animated = true, completion = null)
}
