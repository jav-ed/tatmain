package com.example.quran

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.Foundation.NSData
import platform.Foundation.NSDataWritingAtomic
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Foundation.writeToURL
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController

/** Writes [bytes] as a file that a system sheet can take away. The folder is emptied first, so it never holds more than one, and iOS clears it by itself. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun handOver(fileName: String, bytes: ByteArray): NSURL = memScoped {
    require(bytes.isNotEmpty()) { "Nothing to hand over as $fileName" }
    val problem = alloc<ObjCObjectVar<NSError?>>()
    val folder = "${NSTemporaryDirectory()}handed-over"
    val files = NSFileManager.defaultManager
    if (files.fileExistsAtPath(folder)) check(files.removeItemAtPath(folder, problem.ptr)) { "The last file cannot be removed: $folder, ${problem.value?.localizedDescription}" }
    check(files.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = problem.ptr)) {
        "The folder for $fileName cannot be made: $folder, ${problem.value?.localizedDescription}"
    }
    val file = NSURL.fileURLWithPath("$folder/$fileName")
    val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
    check(data.writeToURL(file, NSDataWritingAtomic, problem.ptr)) { "$fileName cannot be written: ${problem.value?.localizedDescription}" }
    file
}

/** The controller on top, because one that already shows a sheet refuses to show a second. */
@Suppress("DEPRECATION")
internal fun topController(): UIViewController {
    var top = checkNotNull(UIApplication.sharedApplication.keyWindow?.rootViewController) { "There is no window to show a system sheet over" }
    while (true) top = top.presentedViewController ?: return top
}
