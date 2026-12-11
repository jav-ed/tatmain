package com.example.quran.core.download.storage

import com.example.quran.core.download.DownloadSupport

/**
 * The two room facts that come from the disk and take a moment, so a screen shows its figures at once and fills these in when they are read.
 * A platform that cannot say a fact leaves it null, and the screen then says nothing about it (no guessed number). The listening cache is temporary
 * and is never part of the downloads' total.
 */
class DiskRoom(val listeningCache: Long?, val free: Long?)

/** Reads the cache folder and the free room from the disk, so call it off the main thread. */
fun DownloadSupport.readDiskRoom(): DiskRoom = DiskRoom(listeningCacheBytes?.invoke(), freeBytes())
