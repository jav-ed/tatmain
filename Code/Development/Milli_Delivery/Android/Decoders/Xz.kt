package quran.delivery

import java.io.InputStream
import org.tukaani.xz.XZInputStream

/** Fixed base-host capability; the signed descriptor cannot select an arbitrary decoder. */
object PackDecoder {
    const val protocol = 2
    const val encoding = "xz"
    const val suffix = ".xz"

    // XZ's allocation-estimate ceiling is in KiB, separately from the expanded-file limit.
    fun open(input: InputStream): InputStream = XZInputStream(input, 65536)
}
