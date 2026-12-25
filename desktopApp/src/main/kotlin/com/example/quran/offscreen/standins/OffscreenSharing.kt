package com.example.quran.offscreen.standins

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toArgb
import com.example.quran.feature.reader.share.CARD_MIN_HEIGHT_DP
import com.example.quran.feature.reader.share.CARD_DENSITY
import com.example.quran.feature.reader.share.CardLook
import com.example.quran.feature.reader.share.ImageSharer
import com.example.quran.feature.reader.share.MAX_CARD_HEIGHT_PX
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File

/** Capture an actual share export without a native chooser; never print imported text. Only the last bitmap is retained. */
class OffscreenSharing {
    private var last: Pair<ImageBitmap, String>? = null
    private var textRequests = 0

    val text: (String) -> Unit = {
        textRequests++
        println("Offscreen text-share request captured ($textRequests)")
    }
    val image: ImageSharer = { bitmap, name ->
        check(bitmap.width == 1080 && bitmap.height in (CARD_MIN_HEIGHT_DP * CARD_DENSITY).toInt()..MAX_CARD_HEIGHT_PX) {
            "Captured image $name has invalid dimensions ${bitmap.width}x${bitmap.height}"
        }
        last = bitmap to name
        println("Offscreen image-share request captured: $name, ${bitmap.width}x${bitmap.height}")
    }

    fun assertImage(value: String) {
        if (value == "none") {
            check(last == null) { "An image was shared while none was expected" }
            return
        }
        val parts = value.split(" | ")
        require(parts.size == 2) { "sharedimage takes none or filename.png | Green/Paper/Night/Sand" }
        val (bitmap, name) = checkNotNull(last) { "No image reached the captured platform sharer" }
        check(name == parts[0]) { "Image filename was $name, expected ${parts[0]}" }
        val firstPixel = IntArray(1)
        bitmap.readPixels(firstPixel, width = 1, height = 1, stride = 1)
        check(firstPixel[0] == CardLook.valueOf(parts[1]).background.toArgb()) { "Exported image $name has the wrong background for ${parts[1]}" }
    }

    fun assertText(value: String) {
        val expected = requireNotNull(value.toIntOrNull()) { "sharedtext takes the number of captured requests" }
        check(textRequests == expected) { "Captured $textRequests text-share requests, expected $expected" }
    }

    fun writeImage(file: File) {
        val (bitmap, _) = checkNotNull(last) { "There is no captured image to write" }
        file.parentFile?.let { check(it.isDirectory || it.mkdirs()) { "Cannot create image output folder $it" } }
        Image.makeFromBitmap(bitmap.asSkiaBitmap()).use { image ->
            checkNotNull(image.encodeToData(EncodedImageFormat.PNG)) { "Cannot encode the captured image as PNG" }.use { file.writeBytes(it.bytes) }
        }
        println("Wrote shared image ${file.absolutePath}")
    }
}
