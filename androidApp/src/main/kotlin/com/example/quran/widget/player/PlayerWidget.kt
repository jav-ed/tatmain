package com.example.quran.widget.player

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.example.quran.QuranApplication
import com.example.quran.adhan.AdhanStatus
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.widget.WidgetKind
import com.example.quran.widget.design.DrawnWidget
import com.example.quran.widget.redraw.KindReceiver
import com.example.quran.widget.redraw.WidgetRedraw
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal class PlayerWidget : DrawnWidget(WidgetKind.Player)

internal class PlayerWidgetReceiver : KindReceiver(WidgetKind.Player) {
    override fun onDisabled(context: Context) {
        (context.applicationContext as QuranApplication).widgetPlayback.stop()
        super.onDisabled(context)
    }
}

/** Observe the process's existing controller only while a copy is placed. */
internal class WidgetPlayback(private val app: QuranApplication) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var watch: Job? = null

    // Nested starts can arrive while a cold command is still loading its metadata.
    private var commands = 0
    val starting get() = commands > 0

    suspend fun dispatch(intent: android.content.Intent) {
        commands++
        try {
            app.handlePlayerCommand(intent)
        } finally {
            commands--
        }
    }

    fun watchIfPlaced(controller: PlaybackController) {
        if (watch?.isActive == true) return
        val ids = AppWidgetManager.getInstance(app).getAppWidgetIds(ComponentName(app, PlayerWidgetReceiver::class.java))
        if (ids.isEmpty()) return
        watch = scope.launch {
            // Keep the controller's timed ayah current even when the reader activity has been destroyed.
            launch {
                controller.state.map {
                    it is PlayerState.Playing && it.isPlaying && !it.queuedPerAyah && it.times != null
                }.distinctUntilChanged().collectLatest { timed ->
                    while (timed) {
                        delay(500)
                        controller.followPosition()
                    }
                }
            }
            combine(controller.state, AdhanStatus.state) { state, _ -> state to adhanActive() }
                .distinctUntilChanged().conflate().collect {
                    withContext(Dispatchers.IO) { WidgetRedraw.refresh(app, WidgetKind.Player) }
                }
        }
    }

    fun stop() {
        watch?.cancel()
        watch = null
    }
}
