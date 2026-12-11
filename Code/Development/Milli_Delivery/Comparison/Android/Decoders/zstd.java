package quran.codecs;
import java.io.InputStream;
import java.io.IOException;
import com.github.luben.zstd.ZstdInputStream;
final class Decoder {
    static InputStream open(InputStream source, String nativeDirectory) throws IOException {
        // Pin the base APK's actual ABI library, bypassing upstream extraction/discovery fallbacks.
        System.setProperty("ZstdNativePath", nativeDirectory + "/libzstd-jni-1.5.7-24.so");
        return new ZstdInputStream(source).setLongMax(23);
    }
}
