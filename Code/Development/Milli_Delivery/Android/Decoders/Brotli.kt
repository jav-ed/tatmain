package quran.delivery

import java.io.InputStream
import org.brotli.dec.BrotliInputStream

/** Only this adapter is compiled into the Brotli base host; no native decoder bootstrap. */
object PackDecoder {
    const val protocol = 3
    const val encoding = "brotli"
    const val suffix = ".br"

    // Standard-window decoding only; enableLargeWindow is deliberately never called.
    fun open(input: InputStream): InputStream = BrotliInputStream(input, 65536)
}
