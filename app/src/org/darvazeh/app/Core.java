package org.darvazeh.app;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/** Runs the Aether core binary (libaether.so) and collects its log. */
public final class Core {
    public static final int IDLE = 0, CONNECTING = 1, CONNECTED = 2;
    public static volatile int state = IDLE;
    public static volatile String lastError = null;
    /** Identity ("subIndex:profileIndex" or "single") of the live connection. */
    public static volatile String activeKey = null;
    // Incremented on every start/stop so callbacks from a replaced core
    // process (server switch) cannot kill or mark ready the new one.
    private static volatile int generation = 0;

    public interface Listener { void onState(int state); void onLog(String line); }
    private static final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private static final List<String> logLines = new ArrayList<>();
    private static final int MAX_LOG = 600;
    private static Process process;

    private Core() {}

    public static void addListener(Listener l) { listeners.add(l); }
    public static void removeListener(Listener l) { listeners.remove(l); }

    public static synchronized List<String> logSnapshot() {
        return new ArrayList<>(logLines);
    }

    public static synchronized void clearLog() { logLines.clear(); }

    public static void log(String line) {
        synchronized (Core.class) {
            logLines.add(line);
            while (logLines.size() > MAX_LOG) logLines.remove(0);
        }
        for (Listener l : listeners) { try { l.onLog(line); } catch (Throwable ignored) {} }
    }

    public static void setState(int s) {
        state = s;
        for (Listener l : listeners) { try { l.onState(s); } catch (Throwable ignored) {} }
    }

    public static File coreBinary(Context c) {
        return new File(c.getApplicationInfo().nativeLibraryDir, "libaether.so");
    }

    public interface ReadyCallback { void onReady(); void onExit(int code); }

    /** Start core; onReady fires when its log says SOCKS5 is listening. */
    public static synchronized void start(Context c, Map<String, String> env,
                                          List<String> extraArgs, ReadyCallback cb) {
        stopLocked();
        final int gen = ++generation;
        lastError = null;
        setState(CONNECTING);
        List<String> cmd = new ArrayList<>();
        cmd.add(coreBinary(c).getAbsolutePath());
        if (extraArgs != null) cmd.addAll(extraArgs);
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(App.coreDir(c));
        pb.redirectErrorStream(true);
        pb.environment().putAll(env);
        try {
            process = pb.start();
        } catch (Throwable e) {
            lastError = String.valueOf(e);
            log("core start failed: " + e);
            setState(IDLE);
            if (cb != null) { try { cb.onExit(-1); } catch (Throwable ignored) {} }
            return;
        }
        final Process p = process;
        final String portMark = ":" + App.socksPort(c);
        Thread reader = new Thread(() -> {
            boolean readyFired = false;
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    log(line);
                    if (!readyFired && gen == generation
                            && line.contains("socks5 server listening on")
                            && (line.trim().endsWith(portMark)
                                || line.contains(portMark + " "))) {
                        readyFired = true;
                        if (cb != null) { try { cb.onReady(); } catch (Throwable t) { log("ready handler failed: " + t); } }
                    }
                }
            } catch (Exception ignored) {}
            int code;
            try { code = p.waitFor(); } catch (Exception e) { code = -1; }
            synchronized (Core.class) {
                if (process == p) process = null;
            }
            // A replaced process (server switch / explicit stop) must not
            // tear down the connection that superseded it.
            if (gen != generation) return;
            activeKey = null;
            if (state != IDLE) setState(IDLE);
            if (cb != null) { try { cb.onExit(code); } catch (Throwable ignored) {} }
        }, "core-log");
        reader.setDaemon(true);
        reader.start();
    }

    private static void stopLocked() {
        if (process != null) {
            Process p = process;
            process = null;
            try { p.destroy(); } catch (Throwable ignored) {}
            try {
                if (android.os.Build.VERSION.SDK_INT >= 26 && p.isAlive())
                    p.destroyForcibly();
            } catch (Throwable ignored) {}
            // Wait briefly for exit so the SOCKS port is free before a
            // replacement core (server switch) tries to bind it.
            try {
                if (android.os.Build.VERSION.SDK_INT >= 26)
                    p.waitFor(2, java.util.concurrent.TimeUnit.SECONDS);
            } catch (Throwable ignored) {}
        }
    }

    public static synchronized void stop() {
        generation++;
        activeKey = null;
        stopLocked();
        setState(IDLE);
    }

    public static boolean isRunning() { return process != null; }

    /** Run core with arguments to completion (key registration). Returns exit code. */
    public static int runToCompletion(Context c, Map<String, String> env,
                                      String... args) throws Exception {
        List<String> cmd = new ArrayList<>();
        cmd.add(coreBinary(c).getAbsolutePath());
        for (String a : args) cmd.add(a);
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(App.coreDir(c));
        pb.redirectErrorStream(true);
        pb.environment().putAll(env);
        Process p = pb.start();
        Thread reader = new Thread(() -> {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) log(line);
            } catch (Exception ignored) {}
        }, "core-register-log");
        reader.setDaemon(true);
        reader.start();
        return p.waitFor();
    }
}
