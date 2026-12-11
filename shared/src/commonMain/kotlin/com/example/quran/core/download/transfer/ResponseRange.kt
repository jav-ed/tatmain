package com.example.quran.core.download.transfer

/** Only a strong entity tag can establish that separately received ranges belong to the same file (RFC 9110, 14.4 and 15.3.7.3). */
internal fun isStrongEtag(value: String?): Boolean = value != null && value.length >= 2 && value.first() == '"' && value.last() == '"' &&
    value.substring(1, value.lastIndex).all { it == '\u0021' || it in '\u0023'..'\u007e' || it in '\u0080'..'\u00ff' }

/** Validate before opening the output: an incorrect 206 must never be appended to the retained bytes. This fetcher expects the complete remaining range. */
internal fun FetchRequest.checkedResume(status: Int, range: String?, length: String?, encoding: String?, etag: String?): Boolean {
    fun responseCheck(valid: Boolean, reason: String) = check(valid) { "Invalid file response: url=$url, status=$status, offset=$resumeFrom, expected=$expectedBytes; $reason" }
    responseCheck(status == 200 || status == 206, "unsupported file status")
    responseCheck(encoding == null || encoding.trim().equals("identity", ignoreCase = true), "unexpected Content-Encoding=$encoding")
    val resumed = status == 206
    if (resumed) {
        responseCheck(resumeFrom > 0, "unsolicited partial response")
        val match = RANGE.matchEntire(range?.trim().orEmpty())
        responseCheck(match != null, "missing or unsupported Content-Range=$range")
        val numbers = checkNotNull(match).groupValues.drop(1).map { it.toLongOrNull() }
        responseCheck(numbers.all { it != null }, "Content-Range exceeds the supported byte count: $range")
        val (first, last, total) = numbers.map { checkNotNull(it) }
        responseCheck(first == resumeFrom && total == expectedBytes && last == total - 1, "Content-Range does not cover the requested remainder: $range")
        responseCheck(etag == null || etag == ifRange, "resumed ETag=$etag differs from requested If-Range=$ifRange")
    }
    if (length != null) {
        val count = length.takeIf { it.isNotEmpty() && it.all { char -> char in '0'..'9' } }?.toLongOrNull()
        if (sizeIsHint) {
            responseCheck(count != null && count in 1..limitBytes, "Content-Length=$length is not a size this file may have (at most $limitBytes bytes)")
        } else {
            val wanted = expectedBytes - if (resumed) resumeFrom else 0
            responseCheck(count == wanted, "Content-Length=$length differs from expected response bytes=$wanted")
        }
    }
    return resumed
}

private val RANGE = Regex("bytes ([0-9]+)-([0-9]+)/([0-9]+)", RegexOption.IGNORE_CASE)
