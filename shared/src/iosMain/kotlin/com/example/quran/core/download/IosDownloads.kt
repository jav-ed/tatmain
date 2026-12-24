package com.example.quran.core.download

import com.example.quran.core.audio.timing.qud.QudTimesStore
import com.example.quran.core.download.transfer.KtorFileFetcher
import com.example.quran.core.download.transfer.pace.PacedFileFetcher
import com.example.quran.core.download.transfer.pace.RequestPace
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSystemFreeSize
import platform.Foundation.NSNumber
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask

/**
 * The downloads of an iPhone: everything fetched lies in one folder of its own, away from the reader's settings and notes, so exactly that folder is left out of the
 * iCloud backup (it can be fetched again) while the reader's own data stays in it. The player reads its audio from the same [root].
 */
class IosDownloads {
    val root: String = downloadsFolder()
    private val fetcher = PacedFileFetcher(KtorFileFetcher(), RequestPace())

    /** One store for the player and the downloads, so a voice's times are fetched once. */
    val qudTimes = QudTimesStore(root, fetcher)

    // No network is passed yet, so "Download on Wi-Fi only" is not offered on an iPhone.
    val support = DownloadSupport(root, fetcher, freeBytes = { freeBytes(root) }, qudTimes = qudTimes)
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun downloadsFolder(): String = memScoped {
    val library = NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).first() as String
    val folder = "$library/Downloaded"
    val problem = alloc<ObjCObjectVar<NSError?>>()
    check(NSFileManager.defaultManager.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = problem.ptr)) {
        "The folder of the downloads cannot be made: $folder, ${problem.value?.localizedDescription}"
    }
    check(NSURL.fileURLWithPath(folder, isDirectory = true).setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = problem.ptr)) {
        "The folder of the downloads cannot be left out of the backup: $folder, ${problem.value?.localizedDescription}"
    }
    folder
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun freeBytes(folder: String): Long = memScoped {
    val problem = alloc<ObjCObjectVar<NSError?>>()
    val disk = checkNotNull(NSFileManager.defaultManager.attributesOfFileSystemForPath(folder, problem.ptr)) { "The free room cannot be read: $folder, ${problem.value?.localizedDescription}" }
    (checkNotNull(disk[NSFileSystemFreeSize]) { "The phone does not say its free room: $folder" } as NSNumber).longLongValue
}
