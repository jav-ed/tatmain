package quran.codecs;

import android.os.Debug;
import java.io.*;
import java.util.concurrent.CountDownLatch;
import org.json.JSONObject;

final class Memory implements AutoCloseable {
    private volatile boolean running = true;
    private volatile Exception failure;
    private long rssPeak, javaPeak, nativePeak, samples;
    private final JSONObject before;
    private final CountDownLatch ready = new CountDownLatch(1);
    private final Thread sampler;

    static JSONObject snapshot() throws Exception {
        long rss = -1, hwm = -1;
        try (BufferedReader reader = new BufferedReader(new FileReader("/proc/self/status"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("VmRSS:")) rss = Long.parseLong(line.split("\\s+")[1]);
                if (line.startsWith("VmHWM:")) hwm = Long.parseLong(line.split("\\s+")[1]);
            }
        }
        if (rss < 0 || hwm < 0) throw new IOException("Process RSS/high-water metrics unavailable");
        Runtime runtime = Runtime.getRuntime();
        return new JSONObject().put("rss_kib", rss).put("hwm_kib", hwm)
            .put("java_used_bytes", runtime.totalMemory() - runtime.freeMemory())
            .put("native_allocated_bytes", Debug.getNativeHeapAllocatedSize());
    }

    Memory() throws Exception {
        before = snapshot().put("pss_kib", Debug.getPss());
        sampler = new Thread(() -> {
            try {
                while (running) {
                    JSONObject row = snapshot();
                    rssPeak = Math.max(rssPeak, row.getLong("rss_kib"));
                    javaPeak = Math.max(javaPeak, row.getLong("java_used_bytes"));
                    nativePeak = Math.max(nativePeak, row.getLong("native_allocated_bytes"));
                    samples++; ready.countDown(); Thread.sleep(5);
                }
            } catch (Exception error) { failure = error; ready.countDown(); }
        }, "codec-memory-sampler");
        sampler.start(); ready.await();
        if (failure != null) throw failure;
    }

    public void close() throws Exception {
        running = false; sampler.join(5000);
        if (sampler.isAlive()) throw new IOException("Memory sampler did not stop");
        if (failure != null) throw failure;
    }

    JSONObject report() throws Exception {
        JSONObject after = snapshot().put("pss_kib", Debug.getPss());
        return new JSONObject().put("before", before).put("after", after).put("sample_interval_ms", 5)
            .put("samples", samples).put("peak_observed_rss_kib", rssPeak)
            .put("peak_observed_java_used_bytes", javaPeak).put("peak_observed_native_allocated_bytes", nativePeak);
    }
}
