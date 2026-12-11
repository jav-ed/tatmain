package quran.codecs;

import android.content.Context;
import android.os.Debug;
import java.io.*;
import java.security.MessageDigest;
import org.json.*;

final class Work {
    static JSONArray entries(Context context) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (InputStream input = context.getAssets().open("payloads.json")) {
            byte[] block = new byte[4096]; int size;
            while ((size = input.read(block)) != -1) bytes.write(block, 0, size);
        }
        return new JSONArray(new String(bytes.toByteArray(), "UTF-8"));
    }

    static String hex(byte[] bytes) {
        char[] output = new char[bytes.length * 2];
        char[] digits = "0123456789abcdef".toCharArray();
        for (int i = 0; i < bytes.length; i++) {
            output[i * 2] = digits[(bytes[i] & 255) >>> 4]; output[i * 2 + 1] = digits[bytes[i] & 15];
        }
        return new String(output);
    }

    static void preflight(Context context, String codec) throws Exception {
        JSONArray rows = entries(context); int found = 0;
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (!row.getString("codec").equals(codec)) continue;
            File file = new File(context.getFilesDir(), "inputs/" + row.getString("name"));
            if (file.length() != row.getLong("encoded_bytes")) throw new IOException("Encoded length mismatch");
            MessageDigest digest = MessageDigest.getInstance("SHA-256"); byte[] block = new byte[65536];
            try (InputStream input = new FileInputStream(file)) {
                int size; while ((size = input.read(block)) != -1) digest.update(block, 0, size);
            }
            if (!hex(digest.digest()).equals(row.getString("encoded_sha256"))) throw new IOException("Encoded digest mismatch");
            found++;
        }
        if (found != 3) throw new IOException("Expected exactly three measured inputs");
    }

    static JSONObject pack(Context context, String codec, boolean write) throws Exception {
        JSONArray rows = entries(context); JSONArray results = new JSONArray();
        long started = System.nanoTime(), cpu = Debug.threadCpuTimeNanos();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (!row.getString("codec").equals(codec)) continue;
            long fileStart = System.nanoTime(), count = 0;
            MessageDigest digest = MessageDigest.getInstance("SHA-256"); byte[] block = new byte[65536];
            File target = new File(context.getFilesDir(), "decoded.tmp");
            try (InputStream raw = new FileInputStream(new File(context.getFilesDir(), "inputs/" + row.getString("name")));
                 InputStream input = Decoder.open(raw, context.getApplicationInfo().nativeLibraryDir);
                 FileOutputStream output = write ? new FileOutputStream(target) : null) {
                int size;
                while ((size = input.read(block)) != -1) {
                    count += size;
                    if (count > row.getLong("decoded_bytes")) throw new IOException("Decoded output exceeded bound");
                    digest.update(block, 0, size);
                    if (output != null) output.write(block, 0, size);
                }
                if (output != null) output.getFD().sync();
            }
            String hash = hex(digest.digest());
            if (count != row.getLong("decoded_bytes") || !hash.equals(row.getString("decoded_sha256"))) throw new IOException("Decoded identity differs");
            if (write && !target.delete()) throw new IOException("Decoded temporary output was not removed");
            results.put(new JSONObject().put("name", row.getString("name")).put("decoded_bytes", count)
                .put("sha256", hash).put("ms", (System.nanoTime() - fileStart) / 1e6));
        }
        if (results.length() != 3) throw new IOException("Unexpected decoded input count");
        return new JSONObject().put("ms", (System.nanoTime() - started) / 1e6)
            .put("cpu_ms", (Debug.threadCpuTimeNanos() - cpu) / 1e6).put("write_fsync", write).put("files", results);
    }
}
