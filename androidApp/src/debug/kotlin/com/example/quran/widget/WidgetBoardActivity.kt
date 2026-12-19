package com.example.quran.widget

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.quran.core.data.QuranRepository
import com.example.quran.core.model.AyahRef
import com.example.quran.core.calendar.DateLead
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.widget.design.drawing.WidgetDrawing
import com.example.quran.widget.design.sampleData
import com.example.quran.widget.design.samplePlace
import com.example.quran.widget.design.views
import com.example.quran.widget.appearance.Appearance
import com.example.quran.widget.appearance.PaperStyle
import com.example.quran.widget.appearance.Treatment
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

// Debug builds only: every face of a widget on one page, in one theme and one text size, drawn into the same RemoteViews the launcher gets
// and laid out at the sizes of real launcher cells. It saves placing the widget on a phone by hand for each look.
// Code/Development/Widgets/widget_pictures.py draws it on this machine with Robolectric (WidgetBoardPictures in src/testDebug), no device;
// Code/Development/Device_Checks/Widgets/widget_board.py opens it on an emulator or a phone and saves the picture:
// `adb shell am start -n com.javedab.tatmain/com.example.quran.widget.WidgetBoardActivity --es theme InkNight --ef scale 1.3`.
// The samples are the shared prayerWidgetState for two places at the phone's own moment, so the countdowns are true.
class WidgetBoardActivity : Activity() {
    private val scope = MainScope()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val theme = intent.getStringExtra("theme")?.let(::themeNamed) ?: AppTheme.Ink
        val scale = intent.getFloatExtra("scale", 1f)
        val part = intent.getStringExtra("part") ?: "times"
        val samples = checkNotNull(PARTS[part]) { "There is no part '$part' of the widget board; the parts are ${PARTS.keys}" }
        val metadata = QuranRepository()
        val scaled = createConfigurationContext(Configuration(resources.configuration).apply { fontScale = scale })
        val board = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val widest = samples.maxOf { px(it.cells.width.value) }
            val inset = ((resources.displayMetrics.widthPixels - widest) / 2).coerceIn(0, px(16))
            setPadding(inset, px(32), inset, px(32))
            // A neutral wallpaper grey between light and dark, so both kinds of theme stand out from it like on a home screen.
            setBackgroundColor(WALLPAPER)
        }
        setContentView(ScrollView(this).apply { addView(board) })
        val drawing = WidgetDrawing(applicationContext)
        scope.launch {
            board.addView(caption("${theme.displayName} · text ${scale}x · $part"))
            val quran = metadata.loadMetadata()
            samples.forEach { sample ->
                val data = if (part == "bounds") {
                    // After Isha in Dresden. Suppress ticking on this fixed date.
                    sampleData(quran, sample.place, position = sample.position, theme = theme,
                        clockStyle = ClockStyle.Hours12, now = 1797706800L).copy(exactRedraw = false)
                } else sampleData(quran,sample.place,CalendarSettings(lead = sample.lead),sample.position,theme,sample.clockStyle)
                val width = sample.cells.width.value
                val height = sample.cells.height.value
                val face = drawing.render(sample.kind,data,sample.design,width,height,sample.design.treatment != Treatment.Madinah,resources.displayMetrics.density,scale,thumbnail = sample.design.treatment == Treatment.Madinah)
                board.addView(caption("${sample.name}, ${width.toInt()} × ${height.toInt()} dp"))
                val rendered = face.views(scaled,height).apply(scaled,board)
                if (sample.rtl) rendered.layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
                board.addView(rendered,
                    LinearLayout.LayoutParams(px(width),px(height)).apply { bottomMargin = px(12) })
            }
            // widget_board.py waits for this line before it takes the picture.
            Log.i(LOG_TAG, "drawn ${theme.name} $scale $part")
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun caption(text: String) = TextView(this).apply {
        this.text = text
        setTextColor(0xFFFFFFFF.toInt())
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = px(4) }
    }

    private fun px(dp: Float): Int = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics).toInt()
    private fun px(dp: Int): Int = px(dp.toFloat())

    private fun themeNamed(name: String): AppTheme = AppTheme.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
        ?: error("There is no theme '$name' for the widget board; the themes are ${AppTheme.entries.joinToString { it.name }}")

    private class Sample(val name: String, val cells: DpSize, val kind: WidgetKind, val place: PrayerPlace? = samplePlace,
                         val lead: DateLead = DateLead.Hijri, val position: AyahRef? = null, val design: Appearance = Appearance.initial(kind),
                         val clockStyle: ClockStyle = ClockStyle.Hours24, val rtl: Boolean = false)

    private companion object {
        const val WALLPAPER = 0xFF5B6168.toInt()
        val DRESDEN = samplePlace
        val TROMSO = PrayerPlace("Tromsø","Norway",Coordinates(69.65,18.96),"Europe/Oslo")

        fun prayer(name: String, cells: DpSize, place: PrayerPlace?) = Sample(name,cells,WidgetKind.Prayer,place)
        fun date(name: String, cells: DpSize, lead: DateLead) = Sample(name,cells,WidgetKind.Date,lead=lead)
        fun reading(name: String, cells: DpSize, position: AyahRef?) = Sample(name,cells,WidgetKind.Reading,position=position)

        const val LOG_TAG = "WidgetBoard"

        // The parts, each fits one phone screen: the prayer faces with times, the smaller and the quiet prayer faces, Continue reading, the date.
        fun paper(style: PaperStyle): List<Sample> {
            val look = Appearance(paper = style)
            return listOf(
                Sample("Timetable", DpSize(360.dp,183.dp), WidgetKind.Prayer, design = look),
                Sample("Next", DpSize(170.dp,180.dp), WidgetKind.Next, design = look),
                Sample("Reading", DpSize(360.dp,183.dp), WidgetKind.Reading, position = AyahRef(36,8), design = look),
                Sample("Date", DpSize(360.dp,183.dp), WidgetKind.Date, design = look),
                Sample("Twelve hours", DpSize(320.dp,164.dp), WidgetKind.Prayer, design = look, clockStyle = ClockStyle.Hours12),
                Sample("Date square", DpSize(170.dp,180.dp), WidgetKind.Date, design = look),
                Sample("Reading strip", DpSize(360.dp,58.dp), WidgetKind.Reading, position = AyahRef(2,255), design = look),
                Sample("Next strip", DpSize(170.dp,58.dp), WidgetKind.Next, design = look),
            )
        }

        val PARTS = mapOf(
            "bounds" to listOf(
                Sample("Tomorrow", DpSize(132.dp,58.dp), WidgetKind.Next),
                Sample("Square", DpSize(146.dp,159.dp), WidgetKind.Next, design = Appearance()),
                Sample("Long place", DpSize(320.dp,164.dp), WidgetKind.Prayer,
                    DRESDEN.copy(name = "Dresden Neustadt am Albertplatz")),
                Sample("RTL place", DpSize(360.dp,183.dp), WidgetKind.Prayer,
                    DRESDEN.copy(name = "دريسدن المدينة الجديدة"), design = Appearance(paper = PaperStyle.Bookplate), rtl = true),
                Sample("Narrow reading", DpSize(152.dp,64.dp), WidgetKind.Reading, position = AyahRef(2,255)),
                Sample("Narrow date", DpSize(152.dp,64.dp), WidgetKind.Date),
            ),
            "player" to listOf(Treatment.Halo, Treatment.Madinah, Treatment.Folio).flatMap { style ->
                listOf(DpSize(360.dp, 64.dp), DpSize(320.dp, 93.dp), DpSize(170.dp, 183.dp), DpSize(360.dp, 183.dp)).map { size ->
                    Sample(style.title, size, WidgetKind.Player, design = Appearance(style))
                }
            },
            "olive" to paper(PaperStyle.Olive),
            "bookplate" to paper(PaperStyle.Bookplate),
            "meridian" to paper(PaperStyle.Meridian),
            "plain" to paper(PaperStyle.Plain),
            "times" to listOf(
                prayer("Card, 4 x 2", DpSize(360.dp, 183.dp), DRESDEN),
                prayer("Card, 3 x 2", DpSize(270.dp, 183.dp), DRESDEN),
                prayer("Square, 2 x 2", DpSize(170.dp, 183.dp), DRESDEN),
                prayer("Line, 4 x 1", DpSize(360.dp, 64.dp), DRESDEN),
            ),
            "large" to listOf(
                Sample("Arch, 4 x 3", DpSize(360.dp, 290.dp), WidgetKind.Prayer, design=Appearance(Treatment.Arch)),
                Sample("Full day, 4 x 4", DpSize(360.dp, 402.dp), WidgetKind.Prayer),
            ),
            "states" to listOf(
                prayer("Wide, a short 4 x 2", DpSize(330.dp, 130.dp), DRESDEN),
                prayer("Line, 2 x 1", DpSize(170.dp, 64.dp), DRESDEN),
                prayer("Square, no place", DpSize(170.dp, 183.dp), null),
                prayer("Wide, no times today", DpSize(330.dp, 130.dp), TROMSO),
            ),
            "reading" to listOf(
                reading("Continue reading, 4 x 1", DpSize(360.dp, 64.dp), AyahRef(2, 255)),
                reading("Continue reading, 2 x 1", DpSize(170.dp, 64.dp), AyahRef(2, 255)),
                reading("Continue reading, 4 x 2", DpSize(360.dp, 183.dp), AyahRef(18, 10)),
                reading("Continue reading, 2 x 2", DpSize(170.dp, 183.dp), AyahRef(2, 255)),
                reading("Start reading, 2 x 2", DpSize(170.dp, 183.dp), null),
            ),
            "date" to listOf(
                date("Date, 4 x 2", DpSize(360.dp, 183.dp), DateLead.Hijri),
                date("Date, 4 x 1", DpSize(360.dp, 64.dp), DateLead.Hijri),
                date("Date, 2 x 2", DpSize(170.dp, 183.dp), DateLead.Hijri),
                date("Date, Gregorian first, 4 x 2", DpSize(360.dp, 183.dp), DateLead.Gregorian),
                date("Date, a short 4 x 2", DpSize(330.dp, 130.dp), DateLead.Hijri),
            ),
        )
    }
}
