package com.example.quran.widget.design

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import com.example.quran.MainActivity
import com.example.quran.OPEN_NOTICE_ACTION
import com.example.quran.R
import com.example.quran.START_ROUTE_EXTRA
import com.example.quran.core.language.words.WidgetsLooksText
import com.example.quran.navigation.readerLink
import com.example.quran.widget.WidgetKind
import com.example.quran.widget.design.drawing.Drawing
import kotlin.math.roundToInt

// The system's pin dialog chooses its own aspect ratio. Preserve the proportions of the suggested face.
internal fun Drawing.pickerViews(context: Context) = RemoteViews(context.packageName, R.layout.widget_preview).apply {
    setImageViewBitmap(R.id.widget_art, bitmap)
    setContentDescription(R.id.widget_art, description)
}

internal fun Drawing.views(context: Context, height: Float): RemoteViews = RemoteViews(context.packageName, R.layout.widget_art).apply {
    setImageViewBitmap(R.id.widget_art, bitmap)
    setContentDescription(R.id.widget_art, description)
    val id = R.id.widget_clock
    val slot = timer
    val now = System.currentTimeMillis()
    if (slot != null && slot.target * 1000 > now) {
        val density = context.resources.displayMetrics.density
        fun px(value: Float) = (value.coerceAtLeast(0f)*density).roundToInt()
        setViewVisibility(id, View.VISIBLE)
        setInt(id,"setGravity", if (slot.center) Gravity.CENTER else Gravity.CENTER_VERTICAL or Gravity.LEFT)
        // A centred dial may occupy only the left column. Keep the live timer in the same box as its preview.
        val width = height * bitmap.width / bitmap.height
        val left = if (slot.center) slot.x - slot.width / 2 else slot.x
        setViewPadding(id, px(left), px(slot.y-slot.size), px(width-left-slot.width), px(height-slot.y-slot.size))
        setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_PX, density * slot.size)
        setTextColor(id,slot.color)
        setChronometer(id,SystemClock.elapsedRealtime() + slot.target * 1000 - now,WidgetsLooksText.inTime("%s"),true)
        setChronometerCountDown(id,true)
    } else {
        setViewVisibility(id,View.GONE)
    }
}

internal fun openWidget(context: Context, kind: WidgetKind, data: WidgetData): Intent =
    when (kind) {
        WidgetKind.Player -> com.example.quran.launcher.openTatmain(context)
        WidgetKind.Reading -> Intent(Intent.ACTION_VIEW,Uri.parse(readerLink(checkNotNull(data.reading).place)),context,MainActivity::class.java)
        else -> Intent(context,MainActivity::class.java).setAction(OPEN_NOTICE_ACTION)
            .putExtra(START_ROUTE_EXTRA, if (kind == WidgetKind.Date) "calendar" else "prayer")
    }
