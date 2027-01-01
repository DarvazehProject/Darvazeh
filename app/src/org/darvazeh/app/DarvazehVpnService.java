package org.darvazeh.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.BitmapFactory;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import hev.htproxy.TProxyService;

/**
 * Starts the Aether core first; only when its log says SOCKS5 is listening
 * on 127.0.0.1:1819 (or the configured bind) is the TUN interface created
 * and tun2socks (hev-socks5-tunnel) started.
 */
public class DarvazehVpnService extends VpnService {
    public static final String ACTION_START = "org.darvazeh.app.START";
    public static final String ACTION_STOP = "org.darvazeh.app.STOP";
    public static final String EXTRA_ENV = "env";
    public static final String EXTRA_PROXY = "proxy";
    private static final int NOTIF_ID = 1;
    private static final String CHANNEL = "darvazeh";

    private ParcelFileDescriptor tun;
    private String envDns;
    private boolean proxyMode;

    private volatile boolean shuttingDown = false;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            return onStartCommandInner(intent);
        } catch (Throwable t) {
            // Never crash on connect: log and stop cleanly.
            try { Core.log("VPN start failed: " + t); } catch (Throwable ignored) {}
            try { shutdown(); } catch (Throwable ignored) {}
            return START_NOT_STICKY;
        }
    }

    private int onStartCommandInner(Intent intent) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            shutdown();
            return START_NOT_STICKY;
        }
        shuttingDown = false;
        // Mode is snapshotted at connect time; changing it in settings
        // while connected applies on the next connect, never mid-flight.
        proxyMode = intent != null
            && intent.getBooleanExtra(EXTRA_PROXY, false);
        // Android 14+ requires a foreground-service type (specialUse, declared
        // in the manifest); without it startForeground throws and the app crashes.
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, buildNotification(), 0x40000000 /* SPECIAL_USE */);
        } else {
            startForeground(NOTIF_ID, buildNotification());
        }
        Map<String, String> env = new LinkedHashMap<>();
        List<String> extra = App.extraArgs(this);
        try {
            String envJson = intent == null ? null : intent.getStringExtra(EXTRA_ENV);
            if (envJson != null) {
                JSONObject o = new JSONObject(envJson);
                Iterator<String> keys = o.keys();
                while (keys.hasNext()) {
                    String k = keys.next();
                    env.put(k, o.getString(k));
                }
            }
        } catch (Exception ignored) {}
        if (env.isEmpty()) env = App.baseEnv(this);
        envDns = env.get("AETHER_DNS");

        // Server switch while connected/connecting: drop the old TUN and
        // tun2socks first; Core.start stops the old core process. The new
        // TUN is established only when the new core reports SOCKS ready.
        teardownTun();
        Core.start(this, env, extra, new Core.ReadyCallback() {
            @Override public void onReady() {
                if (proxyMode) {
                    // Proxy mode: core SOCKS5 only, no VPN/TUN at all.
                    Core.setState(Core.CONNECTED);
                    updateNotification();
                } else if (establishTun()) {
                    Core.setState(Core.CONNECTED);
                    updateNotification();
                } else {
                    Core.log("VPN establish failed");
                    shutdown();
                }
            }
            @Override public void onExit(int code) {
                if (Core.state != Core.IDLE || tun != null) {
                    Core.log("core exited: " + code);
                    shutdown();
                }
            }
        });
        return START_STICKY;
    }

    private boolean establishTun() {
        try {
            teardownTun();
            Builder b = new Builder();
            b.setSession(App.appName(this));
            b.setMtu(1500);
            b.addAddress("198.18.0.1", 32);
            // Local-network section applies in both modes.
            boolean allowLan =
                App.prefs(this).getBoolean("adv_allow_lan", false);
            if (allowLan) {
                for (String[] route : routesExcludingPrivate())
                    b.addRoute(route[0], Integer.parseInt(route[1]));
            } else {
                b.addRoute("0.0.0.0", 0);
            }
            try {
                b.addAddress("fd00::1", 128);
                b.addRoute("::", 0);
            } catch (Exception ignored) {}
            // envDns already reflects profile DNS with any advanced
            // override applied on top.
            String dnsServer = "1.1.1.1";
            if (envDns != null && !envDns.trim().isEmpty())
                dnsServer = envDns.split(",")[0].trim();
            try { b.addDnsServer(dnsServer); } catch (Exception ignored) {}
            try { b.addDisallowedApplication(getPackageName()); } catch (Exception ignored) {}
            if (Build.VERSION.SDK_INT >= 29) b.setMetered(false);
            tun = b.establish();
            if (tun == null) return false;

            File cfg = new File(getFilesDir(), "hev.yml");
            String yaml = "tunnel:\n"
                + "  mtu: 1500\n"
                + "  ipv4: 198.18.0.1\n"
                + "  ipv6: 'fd00::1'\n"
                + "  icmp: 'off'\n"
                + "socks5:\n"
                + "  port: " + App.socksPort(this) + "\n"
                + "  address: " + App.socksHost(this) + "\n"
                + "  udp: 'udp'\n"
                + "misc:\n"
                + "  log-level: warn\n";
            try (FileOutputStream out = new FileOutputStream(cfg)) {
                out.write(yaml.getBytes(StandardCharsets.UTF_8));
            }
            return TProxyService.TProxyStartService(cfg.getAbsolutePath(), tun.getFd());
        } catch (Throwable e) {
            // Includes UnsatisfiedLinkError from the tun2socks native library.
            Core.log("tun failed: " + e);
            return false;
        }
    }

    /** IPv4 routes covering everything except private/LAN ranges (Allow LAN). */
    static List<String[]> routesExcludingPrivate() {
        // Start with 0.0.0.0/0 and subtract private ranges via CIDR splitting.
        List<long[]> ranges = new ArrayList<>();
        ranges.add(new long[]{0, 0xFFFFFFFFL});
        long[][] priv = {
            {0x0A000000L, 0x0AFFFFFFL},   // 10.0.0.0/8
            {0xAC100000L, 0xAC1FFFFFL},   // 172.16.0.0/12
            {0xC0A80000L, 0xC0A8FFFFL},   // 192.168.0.0/16
            {0xA9FE0000L, 0xA9FEFFFFL},   // 169.254.0.0/16
            {0x7F000000L, 0x7FFFFFFFL},   // 127.0.0.0/8
        };
        for (long[] p : priv) {
            List<long[]> next = new ArrayList<>();
            for (long[] r : ranges) {
                if (p[1] < r[0] || p[0] > r[1]) { next.add(r); continue; }
                if (p[0] > r[0]) next.add(new long[]{r[0], p[0] - 1});
                if (p[1] < r[1]) next.add(new long[]{p[1] + 1, r[1]});
            }
            ranges = next;
        }
        List<String[]> out = new ArrayList<>();
        for (long[] r : ranges) {
            long start = r[0], end = r[1];
            while (start <= end) {
                long maxSize = Long.lowestOneBit(start == 0 ? 0x100000000L : start);
                long remaining = end - start + 1;
                while (maxSize > remaining) maxSize >>= 1;
                int prefix = 32 - Long.numberOfTrailingZeros(maxSize);
                out.add(new String[]{ip(start), String.valueOf(prefix)});
                start += maxSize;
            }
        }
        return out;
    }

    private static String ip(long v) {
        return ((v >> 24) & 255) + "." + ((v >> 16) & 255) + "." + ((v >> 8) & 255) + "." + (v & 255);
    }

    private void teardownTun() {
        try { TProxyService.TProxyStopService(); } catch (Throwable ignored) {}
        if (tun != null) {
            try { tun.close(); } catch (Throwable ignored) {}
            tun = null;
        }
    }

    private void shutdown() {
        if (shuttingDown) return;
        shuttingDown = true;
        teardownTun();
        try { Core.stop(); } catch (Throwable ignored) {}
        try { stopForeground(true); } catch (Throwable ignored) {}
        try { stopSelf(); } catch (Throwable ignored) {}
    }

    @Override
    public void onRevoke() {
        shutdown();
        super.onRevoke();
    }

    @Override
    public void onDestroy() {
        try { TProxyService.TProxyStopService(); } catch (Throwable ignored) {}
        if (tun != null) {
            try { tun.close(); } catch (Throwable ignored) {}
            tun = null;
        }
        try { Core.stop(); } catch (Throwable ignored) {}
        super.onDestroy();
    }

    private Notification buildNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm != null
                && nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(new NotificationChannel(
                CHANNEL, App.appName(this), NotificationManager.IMPORTANCE_LOW));
        }
        Intent open = new Intent(this, MainActivity.class);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT
            | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, piFlags);
        // Disconnect action: same clean shutdown as the in-app button.
        Intent stop = new Intent(this, DarvazehVpnService.class);
        stop.setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(this, 1, stop, piFlags);
        String status = Core.state == Core.CONNECTED
            ? App.t(this, "connected") : App.t(this, "connecting");
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL)
            : new Notification.Builder(this);
        return nb.setContentTitle(App.appName(this))
            .setContentText(status)
            .setSmallIcon(R.drawable.ic_stat_darvazeh)
            .setLargeIcon(BitmapFactory.decodeResource(getResources(), R.mipmap.ic_launcher))
            .setContentIntent(pi)
            .addAction(R.drawable.ic_stat_darvazeh,
                App.t(this, "disconnect"), stopPi)
            .setOngoing(true)
            .build();
    }

    private void updateNotification() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(NOTIF_ID, buildNotification());
        } catch (Throwable ignored) {}
    }
}
