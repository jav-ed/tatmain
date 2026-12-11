package com.example.quran.audio.streaming

import android.content.Context
import java.io.File

/** Where the temporary listening cache lives. Kept apart from [RecitationCache] so the downloads center can size it without Media3's opt-in or starting the cache. */
internal fun listeningCacheFolder(context: Context): File = File(context.applicationContext.cacheDir, "recitation-audio")

/**
 * The recorded audio on disk (Media3's `.v3.exo` files, the same count the streaming audit makes), read without opening the cache's database. Its small index
 * file stays after the cache is cleared and is not audio the reader listened to, so it is not counted. Reads the disk, so call it off the main thread.
 */
internal fun listeningCacheBytes(context: Context): Long = listeningCacheFolder(context).walkTopDown().filter { it.isFile && it.name.endsWith(".v3.exo") }.sumOf { it.length() }
