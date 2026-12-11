package quran.codecs;

import android.app.Instrumentation;
import android.os.Bundle;
import android.os.Process;
import org.json.*;

/** Numeric component benchmark only; never loads the optional engine or changes product behavior. */
public final class Probe extends Instrumentation {
    private Bundle arguments;
    public void onCreate(Bundle arguments) { super.onCreate(arguments); this.arguments = arguments; start(); }
    public void onStart() {
        try {
            String codec = arguments.getString("codec"), action = arguments.getString("action");
            android.content.Context context = getTargetContext();
            JSONObject result = new JSONObject().put("ok", true).put("codec", codec).put("action", action)
                .put("pid", Process.myPid()).put("uid", Process.myUid());
            if ("baseline".equals(codec)) {
                if (!"idle".equals(action)) throw new IllegalArgumentException("Baseline has no decoder");
                result.put("memory", Memory.snapshot());
            } else {
                Work.preflight(context, codec);
                if ("timing".equals(action)) {
                    boolean write = "write".equals(arguments.getString("mode"));
                    result.put("cold", Work.pack(context, codec, write));
                    Work.pack(context, codec, write);
                    JSONArray warm = new JSONArray();
                    for (int i = 0; i < 3; i++) warm.put(Work.pack(context, codec, write));
                    result.put("warm", warm);
                } else if ("memory".equals(action)) {
                    System.gc(); System.runFinalization(); Thread.sleep(100);
                    Memory memory = new Memory();
                    try { result.put("decode", Work.pack(context, codec, true)); }
                    finally { memory.close(); }
                    result.put("memory", memory.report());
                } else throw new IllegalArgumentException("Unknown comparison action");
            }
            Bundle output = new Bundle(); output.putString("proof", result.toString()); finish(-1, output);
        } catch (Throwable failure) {
            // Payload/parser messages can quote content. Preserve location/class without its message.
            Bundle output = new Bundle();
            try {
                JSONObject error = new JSONObject().put("ok", false).put("class", failure.getClass().getName());
                JSONArray locations = new JSONArray();
                for (StackTraceElement frame : failure.getStackTrace()) {
                    locations.put(frame.getClassName() + "." + frame.getMethodName() + ":" + frame.getLineNumber());
                    if (locations.length() == 8) break;
                }
                JSONArray causes = new JSONArray();
                for (Throwable cause = failure.getCause(); cause != null && causes.length() < 4; cause = cause.getCause()) {
                    causes.put(new JSONObject().put("class", cause.getClass().getName())
                        .put("location", cause.getStackTrace().length == 0 ? "no-frame" : cause.getStackTrace()[0].toString()));
                }
                output.putString("proof", error.put("locations", locations).put("causes", causes).toString());
            } catch (Exception error) { throw new IllegalStateException("Unable to encode codec failure", error); }
            finish(0, output);
        }
    }
}
