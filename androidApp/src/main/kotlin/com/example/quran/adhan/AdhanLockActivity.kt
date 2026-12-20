package com.example.quran.adhan

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager.LayoutParams
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.key
import androidx.lifecycle.lifecycleScope
import com.example.quran.QuranApplication
import com.example.quran.BuildConfig
import com.example.quran.rememberSystemReducesMotion
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import androidx.compose.runtime.CompositionLocalProvider
import com.example.quran.core.dua.ours.Drafts
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.feature.prayer.adhan.lock.OfflineAdhanPlayer
import kotlinx.coroutines.launch

/** Private task, no navigation behind the keyguard. A stale notification must never acquire the next call. */
class AdhanLockActivity : ComponentActivity() {
    private val session = mutableLongStateOf(-1L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!attach(intent)) return
        val dark = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(dark, dark)
        val app = application as QuranApplication
        lifecycleScope.launch {
            AdhanStatus.state.collect {
                if (active() == null) finishAndRemoveTask()
            }
        }
        setContent {
            val token = session.longValue
            val progress = AdhanStatus.progress.collectAsState()
            val playing = active() ?: return@setContent
            CompositionLocalProvider(LocalSystemReducesMotion provides rememberSystemReducesMotion()) {
                key(token) {
                    BackHandler { hide(token) }
                    OfflineAdhanPlayer(app.settingsStore, app.personalData, app.downloads, playing,
                        if (BuildConfig.DEBUG) Drafts.Allowed else Drafts.Refused, { progress.value },
                        hide = { hide(token) }, stop = {
                            if (token == AdhanStatus.generation) app.adhanPlayer.stop()
                            if (token == session.longValue) finishAndRemoveTask()
                        })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getLongExtra("token", -1) != AdhanStatus.generation) return
        setIntent(intent)
        attach(intent)
    }

    private fun active() = (AdhanStatus.state.value as? AdhanPlayback.Playing)?.takeIf {
        session.longValue == AdhanStatus.generation && it.activePrayer != null && !it.testing
    }

    private fun hide(token: Long) {
        if (token != session.longValue) return
        AdhanStatus.hidden = token
        finishAndRemoveTask()
    }

    @Suppress("DEPRECATION")
    private fun attach(intent: Intent): Boolean {
        session.longValue = intent.getLongExtra("token", -1)
        if (active() == null) {
            finishAndRemoveTask()
            return false
        }
        val show = intent.getBooleanExtra("locked", false) && canShowAdhan()
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(show)
            setTurnScreenOn(show)
        } else {
            val flags = LayoutParams.FLAG_SHOW_WHEN_LOCKED or LayoutParams.FLAG_TURN_SCREEN_ON
            if (show) window.addFlags(flags) else window.clearFlags(flags)
        }
        return true
    }
}
