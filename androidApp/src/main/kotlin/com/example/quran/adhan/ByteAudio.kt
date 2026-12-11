package com.example.quran.adhan

import android.media.MediaDataSource

/** The player reads the exact bytes that passed verification, avoiding a hash/open race with file removal. Bounded by the small voice catalogue. */
internal class ByteAudio(private var bytes: ByteArray) : MediaDataSource() {
    override fun getSize(): Long = bytes.size.toLong()
    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        require(position >= 0) { "Adhan decoder requested negative source position $position" }
        if (size == 0) return 0
        if (position >= bytes.size) return -1
        val count = minOf(size, bytes.size - position.toInt())
        bytes.copyInto(buffer, offset, position.toInt(), position.toInt() + count)
        return count
    }
    override fun close() { bytes = byteArrayOf() }
}
