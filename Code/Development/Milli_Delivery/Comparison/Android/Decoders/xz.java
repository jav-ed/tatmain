package quran.codecs;
import java.io.InputStream;
import java.io.IOException;
import org.tukaani.xz.XZInputStream;
final class Decoder {
    static InputStream open(InputStream source, String nativeDirectory) throws IOException {
        return new XZInputStream(source, 65536);
    }
}
