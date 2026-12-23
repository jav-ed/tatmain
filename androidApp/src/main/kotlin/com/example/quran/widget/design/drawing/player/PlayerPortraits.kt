package com.example.quran.widget.design.drawing.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.example.quran.QuranApplication
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.ReciterPictures
import com.example.quran.core.design.marks.drawMark
import com.example.quran.core.design.marks.markKindOf
import com.example.quran.core.design.marks.markOf
import com.example.quran.core.design.marks.shadeOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Share one decoded portrait across the sizes of the widget and the media panel. Installed picture packs can change while the player is open. */
internal class PlayerPortraits(private val context: Context) {
    private val lock = Mutex()
    private var revision: Long? = null
    private var catalogue: ReciterPictures? = null
    private var last: Pair<String, Bitmap?>? = null
    private var mark: Pair<String, Bitmap>? = null

    /** The photograph, or the mark of a reciter without one. */
    suspend fun picture(reciter: Reciter): Bitmap = photo(reciter) ?: withContext(Dispatchers.IO) {
        lock.withLock { mark?.takeIf { it.first == reciter.id }?.second ?: mark(reciter).also { mark = reciter.id to it } }
    }

    /** Null for a reciter whose photograph is not on the phone. */
    suspend fun photo(reciter: Reciter): Bitmap? = withContext(Dispatchers.IO) {
        lock.withLock {
            // The off-device preview board has no download store.
            val store = (context.applicationContext as? QuranApplication)?.downloads?.store
            val version = catalogue?.changes?.value
            if (catalogue == null || revision != version) {
                catalogue = ReciterPictures.load(store)
                revision = checkNotNull(catalogue).changes.value
                last = null
            }
            last?.takeIf { it.first == reciter.id }?.let { return@withLock it.second }
            val pictures = checkNotNull(catalogue)
            val photo = pictures.credits[reciter.id]?.let { pictures.availableBitmap(it) }
            photo?.asAndroidBitmap().also { last = reciter.id to it }
        }
    }

    /** The two letters of a language in the place of a face, as in the player of the app (LanguageMark): a translation is heard alone and nobody recites. */
    fun letters(sign: String, face: Typeface): Bitmap = Bitmap.createBitmap(MARK_SIDE, MARK_SIDE, Bitmap.Config.ARGB_8888).also {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = face; textSize = MARK_SIDE * .42f; textAlign = Paint.Align.CENTER; color = MARK_GOLD.toArgb() }
        val canvas = android.graphics.Canvas(it)
        canvas.drawColor(MARK_GROUND.toArgb())
        canvas.drawText(sign, MARK_SIDE / 2f, (MARK_SIDE - paint.descent() - paint.ascent()) / 2f, paint)
    }

    private fun mark(reciter: Reciter): Bitmap {
        val image = ImageBitmap(MARK_SIDE, MARK_SIDE)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(MARK_SIDE.toFloat(), MARK_SIDE.toFloat())) {
            drawRect(MARK_GROUND)
            drawMark(markOf(markKindOf(reciter)), shadeOf(MARK_GOLD), MARK_GOLD)
        }
        return image.asAndroidBitmap()
    }

    private companion object {
        const val MARK_SIDE = 216
        val MARK_GROUND = Color(0xff17433d)
        val MARK_GOLD = Color(0xfff1cc86)
    }
}
