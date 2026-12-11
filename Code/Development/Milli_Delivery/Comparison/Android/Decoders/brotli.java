package quran.codecs;
import java.io.InputStream;
import java.io.IOException;
import org.brotli.dec.BrotliInputStream;
final class Decoder {
    static InputStream open(InputStream source, String nativeDirectory) throws IOException {
        // Standard Brotli only; do not enable the optional large-window extension.
        return new BrotliInputStream(source);
    }
}
