package com.example.quran.widget.player

import android.app.PendingIntent
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.unit.DpSize
import com.example.quran.R
import com.example.quran.launcher.openTatmain
import com.example.quran.widget.design.drawing.Drawing
import kotlin.math.roundToInt

internal data class Control(val command: Command, val x: Float, val y: Float, val radius: Float)

internal fun Drawing.playerViews(context: Context, id: Int, card: PlayerCard, size: DpSize): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_player)
    views.setImageViewBitmap(R.id.player_face, bitmap)
    views.setContentDescription(R.id.player_face, description)
    views.setOnClickPendingIntent(R.id.player_face, PendingIntent.getActivity(context, id,
        openTatmain(context), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
    val density = context.resources.displayMetrics.density
    fun px(dp: Float) = (dp.coerceAtLeast(0f)*density).roundToInt()
    // Launchers reapply RemoteViews in place. A disabled control must lose its old tap target.
    for (slot in listOf(R.id.player_previous_slot, R.id.player_next_slot, R.id.player_action_slot)) {
        views.setViewVisibility(slot, View.GONE)
    }
    for (control in controls) {
        val (frame, button) = when (control.command) {
            Command.Previous -> R.id.player_previous_slot to R.id.player_previous
            Command.Next -> R.id.player_next_slot to R.id.player_next
            else -> R.id.player_action_slot to R.id.player_action
        }
        val r = control.radius.coerceAtLeast(24f)
        views.setViewVisibility(frame, View.VISIBLE)
        views.setViewPadding(frame, px(control.x-r), px(control.y-r),
            px(size.width.value-control.x-r), px(size.height.value-control.y-r))
        views.setContentDescription(button, control.command.label)
        views.setOnClickPendingIntent(button, playerCommand(context, id, card, control.command))
    }
    return views
}
