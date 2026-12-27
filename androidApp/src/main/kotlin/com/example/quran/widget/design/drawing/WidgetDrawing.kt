package com.example.quran.widget.design.drawing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.toArgb
import com.example.quran.QuranApplication
import com.example.quran.core.design.scene.painted.WidgetPaintings
import com.example.quran.core.language.words.WidgetsLooksText
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.design.theme.QuranColors
import com.example.quran.widget.appearance.PaperStyle
import com.example.quran.widget.WidgetKind
import com.example.quran.widget.design.drawing.player.PlayerFace
import com.example.quran.widget.design.drawing.player.PlayerPortraits
import com.example.quran.widget.design.drawing.player.madinah
import com.example.quran.widget.design.drawing.player.playerInks
import com.example.quran.widget.design.drawing.prayer.prayer
import com.example.quran.widget.design.drawing.prayer.prayerLayout
import com.example.quran.feature.prayer.widget.PrayerWidgetState
import com.example.quran.widget.player.Control
import com.example.quran.widget.design.drawing.paper.binding
import com.example.quran.widget.design.drawing.paper.dial
import com.example.quran.widget.design.drawing.paper.olive
import com.example.quran.widget.design.drawing.paper.paperInks
import com.example.quran.widget.design.drawing.paper.paperStock
import com.example.quran.widget.appearance.Appearance
import com.example.quran.widget.appearance.Treatment
import com.example.quran.widget.appearance.TimetableLayout
import com.example.quran.widget.design.WidgetData
import com.example.quran.widget.design.drawing.personal.day
import com.example.quran.widget.design.drawing.personal.reading
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal fun Context.widgetPreview(scene: ScenePicture): Bitmap {
    val pack = checkNotNull(scene.packId) { "No preview pack for $scene" }.substringAfter(':')
    return assets.open("composeResources/com.example.quran.resources/files/background_previews/$pack.webp").use {
        checkNotNull(BitmapFactory.decodeStream(it)) { "Unreadable widget preview for $pack" }
    }
}

/** [stepAt] is set by a picture that moves on slowly, see [Page.stepAt]. */
internal class Drawing(val bitmap: Bitmap, val timer: Countdown?, val description: String, val missing: Boolean = false, val controls: List<Control> = emptyList(),
                       val stepAt: Long? = null)

/** Gallery and launcher use the same dp coordinates. Bound each host bitmap because Android keeps several orientations. */
internal class WidgetDrawing(private val app: Context) {
    val portraits = PlayerPortraits(app)
    private val type by lazy { Lettering(app.assets) }
    val paintings by lazy { WidgetPaintings((app.applicationContext as QuranApplication).downloads.store) }

    fun paperSample(canvas: Canvas, style: PaperStyle, colors: QuranColors, width: Float, height: Float) {
        if (style == PaperStyle.Plain) {
            canvas.drawColor(colors.background.toArgb())
            return
        }
        canvas.save()
        val factor = height / 110f
        canvas.scale(factor, factor)
        val page = Page(canvas, width / factor, 110f, Appearance(paper = style),
            paperInks(style, colors.isDark), type, 1f, false)
        page.paperStock()
        when (style) {
            PaperStyle.Bookplate -> page.binding(55f, 90f, true)
            PaperStyle.Meridian -> page.dial(page.w / 2, 88f, 69f)
            PaperStyle.Olive -> page.olive(page.w, page.h)
            PaperStyle.Plain -> Unit
        }
        canvas.restore()
    }

    suspend fun render(kind: WidgetKind, data: WidgetData, look: Appearance, width: Float, height: Float,
                       live: Boolean, density: Float, fontScale: Float, maxPixels: Int = 820000, thumbnail: Boolean = false): Drawing = withContext(Dispatchers.Default) {
        require(width > 0 && height > 0) { "Invalid ${kind.name} widget dimensions $width × $height" }
        val ratio = min(density, sqrt(maxPixels / (width * height)))
        val bitmap = Bitmap.createBitmap((width*ratio).roundToInt(), (height*ratio).roundToInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(ratio, ratio)
        val corners = min(28f,height/2)
        canvas.clipPath(Path().apply { addRoundRect(0f,0f,width,height,corners,corners,Path.Direction.CW) })
        val scene = look.scene(data.home)
        val arch = look.treatment == Treatment.Arch
        val colors = data.colors
        val inks = when {
            kind == WidgetKind.Player -> playerInks(look.treatment)
            look.printedPaper -> paperInks(look.paper, colors.isDark)
            arch -> Inks(0xfffff6e3.toInt(),0xffd5e0dc.toInt(),0xffffda93.toInt(),0xff134340.toInt())
            scene == ScenePicture.OliveTree -> Inks(0xff19251c.toInt(),0xff414235.toInt(),0xff66460e.toInt(),0xfffff4d8.toInt())
            scene != null && scene != ScenePicture.Quiet -> Inks(0xfffff8eb.toInt(),0xffdce2ed.toInt(),0xffffd78d.toInt(),0xff09182c.toInt())
            else -> Inks(colors.text.toArgb(),colors.textSecondary.toArgb(),colors.ornamentText.toArgb(),colors.background.toArgb())
        }
        // A launcher Chronometer keeps counting below zero until the host receives the next view.
        val shown = if (data.exactRedraw) look else look.copy(countdown = false)
        val page = Page(canvas,width,height,shown,inks,type,fontScale.coerceAtLeast(1f),live)
        val times = (data.prayer as? PrayerWidgetState.Ready)?.takeIf { kind == WidgetKind.Prayer || kind == WidgetKind.Next }
        val layout = times?.let { prayerLayout(width,height,page.scale,shown,it.next.clock,alone = kind == WidgetKind.Next) }
        val onlyTimes = layout?.onlyTimes == true
        canvas.drawColor(inks.ground)
        if (arch) page.arch(flat = onlyTimes)
        if (look.printedPaper) page.paperStock()
        if (scene != null && scene != ScenePicture.Quiet && scene != ScenePicture.PlainSky) {
            val art = if (thumbnail) {
                check(!live) { "A placed widget must use the installed scene, never a gallery thumbnail" }
                app.widgetPreview(scene)
            } else paintings.still(scene,data.sky,bitmap.width,bitmap.height)
            if (art == null) {
                val words = WidgetsLooksText.getScene(scene.label)
                page.center(words, height / 2, 16f, width-20, inks.text, type.sans)
                return@withContext Drawing(bitmap,null,words,missing = true)
            }
            if (kind == WidgetKind.Player) page.madinah(art) else page.landscape(art,scene,kind,onlyTimes)
        }
        val description = when (kind) {
            WidgetKind.Player -> {
                val card = checkNotNull(data.player) { "A player widget needs a recitation snapshot" }
                val face = card.reading?.let { portraits.letters(it.sign, type.serif) } ?: portraits.picture(card.reciter)
                val controls = PlayerFace(page, card, face).draw()
                return@withContext Drawing(bitmap, null, card.spoken, controls = controls)
            }
            WidgetKind.Next, WidgetKind.Prayer -> page.prayer(data.prayer, layout)
            WidgetKind.Date -> page.day(data.day)
            WidgetKind.Reading -> page.reading(checkNotNull(data.reading) { "The reading widget needs the saved reading position" })
        }
        Drawing(bitmap,page.timer,description,stepAt = page.stepAt)
    }
}

private fun Page.landscape(art: Bitmap, scene: ScenePicture, kind: WidgetKind, onlyTimes: Boolean) {
    val light = scene == ScenePicture.OliveTree
    val height = if (h > 249 && w > 248 && !light && kind == WidgetKind.Prayer && look.layout != TimetableLayout.Focus) min(h,w*.71f) else h
    val size = max(w/art.width,height/art.height)
    val focus = scene.place?.focus(false)
    val x = (w-art.width*size) * (if (scene.place?.aqsa == true) .76f else focus?.first ?: .5f)
    val y = (height-art.height*size) * (if (height < 100) .6f else .45f)
    canvas.drawBitmap(art,null,RectF(x,y,x+art.width*size,y+art.height*size),paint)
    val personal = kind == WidgetKind.Date || kind == WidgetKind.Reading
    val narrow = w < 246 || personal || onlyTimes || kind == WidgetKind.Next || look.layout == TimetableLayout.Focus
    val c = inks.ground
    fun tint(alpha: Int) = (c and 0xffffff) or (alpha shl 24)
    paint.shader = if (narrow) LinearGradient(0f,0f,0f,h,
        intArrayOf(tint(212),tint(191),tint(172),tint(if (personal || onlyTimes || h<96 || w>=246) 185 else 34)),floatArrayOf(0f,.45f,.69f,1f),Shader.TileMode.CLAMP)
        else LinearGradient(0f,0f,w,0f,intArrayOf(tint(237),tint(if(light) 197 else 158),tint(12)),floatArrayOf(0f,.38f,.84f),Shader.TileMode.CLAMP)
    canvas.drawRect(0f,0f,w,h,paint)
    if (!narrow) {
        paint.shader = LinearGradient(0f,0f,0f,height,
            intArrayOf(tint(163),tint(18),tint(10),tint(230),c),floatArrayOf(0f,.26f,.57f,.82f,1f),Shader.TileMode.CLAMP)
        canvas.drawRect(0f,0f,w,h,paint)
        canvas.drawRect(0f,height,w,h,Paint().apply { color = c })
    }
    paint.shader = null
}
