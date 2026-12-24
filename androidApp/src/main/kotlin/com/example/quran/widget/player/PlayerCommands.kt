package com.example.quran.widget.player

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.quran.QuranApplication
import com.example.quran.audio.PlaybackService
import com.example.quran.core.audio.*
import com.example.quran.core.audio.resting.ListeningPlace
import com.example.quran.core.audio.resting.resting
import com.example.quran.core.model.AyahRef
import com.example.quran.core.settings.SavedState
import com.example.quran.widget.WidgetKind
import com.example.quran.widget.reading.Metadata
import com.example.quran.widget.redraw.WidgetRedraw

internal const val PLAYER_COMMAND = "com.example.quran.widget.RECITATION"

internal fun playerCommand(context: Context, id: Int, card: PlayerCard, command: Command): PendingIntent {
    val intent = Intent(context, PlaybackService::class.java).setAction(PLAYER_COMMAND)
        .setData(Uri.Builder().scheme("tatmain-widget").authority("recitation")
            .appendPath(id.toString()).appendPath(command.name).build())
        .putExtra("reciter", card.reciter.id).putExtra("surah", card.ref.surah).putExtra("ayah", card.ref.ayah)
    val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    return if (Build.VERSION.SDK_INT >= 26) PendingIntent.getForegroundService(context, id, intent, flags)
    else PendingIntent.getService(context, id, intent, flags)
}

/** What the widget offers while nothing is loaded: the recitation where it stopped, or without one the surah from the ayah the reader is at. */
internal suspend fun QuranApplication.restingPlace(saved: SavedState): ListeningPlace =
    settingsStore.listening.load() ?: ListeningPlace(saved.lastPosition ?: AyahRef(1, 1))

// Called on the service's main scope. Never toggle blindly on a second tap or restart from a stale pause.
internal suspend fun QuranApplication.handlePlayerCommand(intent: Intent) {
    val paths = requireNotNull(intent.data).pathSegments
    val id = paths.first().toInt()
    val command = Command.valueOf(paths.last())
    if (AppWidgetManager.getInstance(this).getAppWidgetInfo(id)?.provider != ComponentName(this, PlayerWidgetReceiver::class.java)) return
    val controller = player
    val state = controller.state.value
    val shown = PlayerCard.current(this, state)
    if (adhanActive() || state != controller.state.value || shown.reciter.id != intent.getStringExtra("reciter") ||
        shown.ref.surah != intent.getIntExtra("surah", -1)) {
        WidgetRedraw.refresh(this, WidgetKind.Player)
        return
    }
    val step = when (command) {
        Command.Previous -> if (shown.previous) -1 else return
        Command.Next -> if (shown.next) 1 else return
        else -> if (shown.action == command) 0 else return
    }
    when (state) {
        is PlayerState.Playing -> when (command) {
            Command.Play -> controller.resume()
            Command.Pause -> controller.pause()
            Command.Previous -> controller.skipToPrevious()
            Command.Next -> controller.skipToNext()
            else -> error("Invalid playback action $command for a loaded recitation")
        }
        is PlayerState.Preparing -> controller.stop()
        is PlayerState.Problem -> controller.retry()
        PlayerState.Idle, is PlayerState.Resting -> {
            val saved = settingsStore.load()
            val settings = saved.settings
            val metadata = Metadata.get()
            if (controller.state.value != state || adhanActive() || shown.ref.ayah != intent.getIntExtra("ayah", -1)) {
                WidgetRedraw.refresh(this, WidgetKind.Player)
                return
            }
            prepareWidgetPlayback(metadata)
            controller.surahLookup = SurahLookup { number ->
                metadata.surah(number).let { SurahSummary(it.transliteratedName, it.ayahCount) }
            }
            controller.setMode(settings.playMode)
            // Without the app open nothing rests in the player yet: put there what the card shows, then start it as the bar does.
            if (state is PlayerState.Idle) controller.rest(metadata.resting(restingPlace(saved), settings.reciter))
            if (step == 0) controller.resume() else controller.skipBy(step)
        }
    }
}
