package com.example.quran.core.fonts

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import androidx.compose.ui.text.font.AndroidFont
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontLoadingStrategy
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import java.io.File
import java.io.RandomAccessFile

internal actual fun memoryFont(identity: String, bytes: ByteArray, weight: FontWeight, variable: Boolean, storageRoot: String): Font =
    VerifiedMemoryFont(identity, bytes, weight, variable, storageRoot)

/** Built off the main thread from verified bytes in the app's private cache. The downloaded path is never reopened by the text renderer. */
private class VerifiedMemoryFont(
    private val identity: String,
    bytes: ByteArray,
    override val weight: FontWeight,
    variable: Boolean,
    storageRoot: String,
) : AndroidFont(FontLoadingStrategy.Blocking, VerifiedLoader, FontVariation.Settings()) {
    override val style: FontStyle = FontStyle.Normal
    val typeface: Typeface = loadTypeface(identity, bytes, weight, variable, storageRoot)

    private fun loadTypeface(identity: String, bytes: ByteArray, weight: FontWeight, variable: Boolean, storageRoot: String): Typeface {
        val folder = File(storageRoot, "Downloads/.font-loading")
        check(folder.isDirectory || folder.mkdirs()) { "Cannot create the font-loading folder $folder" }
        val temporary = File.createTempFile("verified-", ".ttf", folder)
        try {
            return RandomAccessFile(temporary, "rw").use { file ->
                file.setLength(0)
                file.write(bytes)
                file.seek(0)
                // Android 7 reads the private cache copy. From Android 8 the original descriptor also supports variable weights.
                val loaded = if (Build.VERSION.SDK_INT >= 26) {
                    check(temporary.delete()) { "Cannot unlink the temporary font $temporary before loading" }
                    Typeface.Builder(file.fd).setWeight(weight.weight).setItalic(false)
                        .apply { if (variable) setFontVariationSettings("'wght' ${weight.weight}") }.build()
                } else Typeface.createFromFile(temporary)
                checkNotNull(loaded) {
                    "Android refused verified font $identity at weight ${weight.weight}; no replacement font is permitted"
                }
            }
        } finally {
            if (temporary.exists()) check(temporary.delete()) { "Cannot remove temporary font $temporary" }
        }
    }

    override fun equals(other: Any?): Boolean = other is VerifiedMemoryFont && other.identity == identity && other.weight == weight
    override fun hashCode(): Int = 31 * identity.hashCode() + weight.hashCode()
}

private object VerifiedLoader : AndroidFont.TypefaceLoader {
    override fun loadBlocking(context: Context, font: AndroidFont): Typeface = (font as VerifiedMemoryFont).typeface
    override suspend fun awaitLoad(context: Context, font: AndroidFont): Typeface = error("Verified local fonts must load synchronously: $font")
}
