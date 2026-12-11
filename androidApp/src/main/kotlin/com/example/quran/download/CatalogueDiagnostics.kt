package com.example.quran.download

import android.os.SystemClock
import android.util.Log
import com.example.quran.core.download.CatalogueTiming

/** Disabled unless the local diagnostic tag was enabled before process start. No analytics service or persisted log. */
fun catalogueDiagnostics(): ((CatalogueTiming) -> Unit)? {
    if (!Log.isLoggable(TAG, Log.DEBUG)) return null
    return { sample ->
        Log.d(TAG, """{"phase":"${sample.phase}","micros":${sample.micros},"packs":${sample.packs},"files":${sample.fileReferences},"uptime_ms":${SystemClock.elapsedRealtime()}}""")
    }
}

private const val TAG = "TatmainCatalogue"
