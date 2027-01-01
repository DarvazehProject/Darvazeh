package org.darvazeh.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.net.Uri;
import android.net.VpnService;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.Map;

public class MainActivity extends Activity implements Core.Listener {
    private static final int REQ_VPN = 10;

    private TextView statusView;
    private Button connectBtn;
    private LinearLayout tabsRow;
    private LinearLayout configList;
    private LinearLayout subSection;
    private JSONObject store;
    private Map<String, String> pendingEnv;
    private String pendingKey;
    private boolean appliedDark;

    @Override
    protected void onCreate(Bundle saved) {
        App.applyTheme(this);
        appliedDark = App.isDark(this);
        super.onCreate(saved);
        store = App.loadStore(this);
        handleIntent(getIntent());
        buildUi();
        Core.addListener(this);
        firstLaunch();
        autoUpdateDefaultSub();
        checkForUpdate();
    }

    // Static guards: each check runs at most once per app launch (process),
    // even if the activity is recreated (e.g. theme change). No retries:
    // on no-internet or any request error the attempt is simply over and
    // cached configs stay untouched.
    private static final java.util.concurrent.atomic.AtomicBoolean
        SUB_AUTO_ATTEMPTED = new java.util.concurrent.atomic.AtomicBoolean();
    private static final java.util.concurrent.atomic.AtomicBoolean
        UPDATE_CHECK_ATTEMPTED = new java.util.concurrent.atomic.AtomicBoolean();

    /** On app launch, silently refresh the default subscription (one try). */
    private void autoUpdateDefaultSub() {
        if (!SUB_AUTO_ATTEMPTED.compareAndSet(false, true)) return;
        if (!App.hasInternet(this)) return; // offline: don't even try
        new Thread(() -> {
            final JSONArray profiles;
            try {
                // Short timeouts so a dead network cannot hang the attempt.
                profiles = App.fetchProfiles(App.DEFAULT_SUB_URL, 5000, 8000);
            } catch (Exception e) {
                return; // Silent, no retry: keep cached configs.
            }
            if (profiles == null || profiles.length() == 0) return;
            runOnUiThread(() -> {
                try {
                    // Reload the store from disk first: the in-memory copy
                    // may be stale (subs added/removed in Settings while
                    // the request was in flight) and saving it would undo
                    // those changes.
                    JSONObject fresh = App.loadStore(this);
                    JSONArray subs = fresh.getJSONArray("subs");
                    boolean replaced = false;
                    for (int i = 0; i < subs.length(); i++) {
                        JSONObject sub = subs.getJSONObject(i);
                        if (sub.optBoolean("builtin", false)
                                || App.DEFAULT_SUB_URL.equals(sub.optString("url"))) {
                            sub.put("profiles", profiles);
                            replaced = true;
                            break;
                        }
                    }
                    if (!replaced) return;
                    App.saveStore(this, fresh);
                    if (!isFinishing() && !isDestroyed()) {
                        store = fresh;
                        refreshConfigs();
                    }
                } catch (Exception ignored) {}
            });
        }, "sub-auto-update").start();
    }

    /** On app launch, check GitHub once for a newer release and notify. */
    private void checkForUpdate() {
        if (!UPDATE_CHECK_ATTEMPTED.compareAndSet(false, true)) return;
        if (!App.hasInternet(this)) return; // offline: don't even try
        new Thread(() -> {
            final String[] newer;
            try {
                newer = App.fetchNewerRelease();
            } catch (Exception e) {
                return; // Silent, no retry.
            }
            if (newer == null) return;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                String version = newer[0];
                String url = newer[1];
                App.showThemedDialog(new AlertDialog.Builder(this)
                    .setTitle(App.t(this, "update_available"))
                    .setMessage(String.format(
                        App.t(this, "update_available_text"), version))
                    .setPositiveButton(App.t(this, "update_now"), (d, w) -> {
                        try {
                            startActivity(new Intent(Intent.ACTION_VIEW,
                                Uri.parse(url)));
                        } catch (Exception ignored) {}
                    })
                    .setNegativeButton(App.t(this, "later"), null));
            });
        }, "update-check").start();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
        refreshConfigs();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Theme may have changed in Settings while this activity kept its
        // old theme; recreate so every view (buttons included) recolors.
        if (App.isDark(this) != appliedDark) { recreate(); return; }
        store = App.loadStore(this);
        buildUi();
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration cfg) {
        super.onConfigurationChanged(cfg);
        if (App.isDark(this) != appliedDark) recreate();
    }

    @Override
    protected void onDestroy() {
        Core.removeListener(this);
        super.onDestroy();
    }

    private void handleIntent(Intent intent) {
        if (intent != null && Intent.ACTION_VIEW.equals(intent.getAction())
                && intent.getData() != null
                && "aether".equals(intent.getData().getScheme())) {
            try {
                JSONObject profile = App.parseAetherLink(intent.getData().toString());
                addProfileToActiveSub(profile);
                Toast.makeText(this, App.t(this, "imported"), Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, App.t(this, "invalid"), Toast.LENGTH_SHORT).show();
            }
        }
    }

    void addProfileToActiveSub(JSONObject profile) throws Exception {
        JSONArray subs = store.getJSONArray("subs");
        int active = store.optInt("active", 0);
        JSONObject sub = subs.getJSONObject(active);
        JSONArray profiles = sub.optJSONArray("profiles");
        if (profiles == null) profiles = new JSONArray();
        profiles.put(profile);
        sub.put("profiles", profiles);
        App.saveStore(this, store);
    }

    private void firstLaunch() {
        // Automatic WARP key registration, silent, once (retried next launch on failure).
        if (!App.prefs(this).getBoolean("keys_registered", false)) {
            new Thread(() -> {
                try {
                    int code = Core.runToCompletion(this, App.baseEnv(this),
                        "--register", "all");
                    if (code == 0)
                        App.prefs(this).edit().putBoolean("keys_registered", true).apply();
                } catch (Exception ignored) {}
            }, "register").start();
        }
        // Battery prompt, once, optional.
        if (!App.prefs(this).getBoolean("battery_asked", false)) {
            App.prefs(this).edit().putBoolean("battery_asked", true).apply();
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            boolean ignoring = Build.VERSION.SDK_INT >= 23 && pm != null
                && pm.isIgnoringBatteryOptimizations(getPackageName());
            if (!ignoring) {
                App.showThemedDialog(new AlertDialog.Builder(this)
                    .setTitle(App.t(this, "battery_title"))
                    .setMessage(App.t(this, "battery_text"))
                    .setPositiveButton(App.t(this, "battery_open"), (d, w) -> {
                        try {
                            Intent i = new Intent(
                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:" + getPackageName()));
                            startActivity(i);
                        } catch (Exception e) {
                            try {
                                startActivity(new Intent(
                                    Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                            } catch (Exception ignored) {}
                        }
                    })
                    .setNegativeButton(App.t(this, "skip"), null));
            }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
    }

    private void buildUi() {
        App.applyWindow(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = App.dp(this, 16);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(App.bg(this));

        // Top row: log button
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.END);
        Button logBtn = App.button(this, App.t(this, "log"));
        logBtn.setOnClickListener(v -> startActivity(new Intent(this, LogActivity.class)));
        top.addView(logBtn);
        root.addView(top);

        // Status only (no extra texts)
        statusView = App.label(this, "", 18, App.text(this));
        statusView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusLp = App.matchWrap(this, 16);
        statusLp.bottomMargin = App.dp(this, 8);
        root.addView(statusView, statusLp);

        // Connect + advanced, same size
        connectBtn = App.accentButton(this, "");
        connectBtn.setOnClickListener(v -> onConnectClicked());
        LinearLayout.LayoutParams bigLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, App.dp(this, 56));
        bigLp.topMargin = App.dp(this, 8);
        root.addView(connectBtn, bigLp);

        Button advancedBtn = App.button(this, App.t(this, "advanced"));
        advancedBtn.setTextSize(18);
        advancedBtn.setOnClickListener(v ->
            startActivity(new Intent(this, SettingsActivity.class)));
        LinearLayout.LayoutParams advLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, App.dp(this, 56));
        advLp.topMargin = App.dp(this, 8);
        root.addView(advancedBtn, advLp);

        Button aboutBtn = App.button(this, App.t(this, "about"));
        aboutBtn.setOnClickListener(v ->
            startActivity(new Intent(this, AboutActivity.class)));
        root.addView(aboutBtn, App.matchWrap(this, 12));

        // Subscription section: tabs + update button + profile list.
        // Grayed out and disabled while single-piece connection is on.
        subSection = new LinearLayout(this);
        subSection.setOrientation(LinearLayout.VERTICAL);

        // Sub tabs (only when 2+ subs) + update button
        LinearLayout tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setGravity(Gravity.CENTER_VERTICAL);
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        tabsRow = new LinearLayout(this);
        tabsRow.setOrientation(LinearLayout.HORIZONTAL);
        hsv.addView(tabsRow);
        tabBar.addView(hsv, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button updateBtn = App.button(this, App.t(this, "update_sub"));
        updateBtn.setOnClickListener(v -> updateActiveSub(updateBtn));
        tabBar.addView(updateBtn);
        LinearLayout.LayoutParams tabLp = App.matchWrap(this, 20);
        subSection.addView(tabBar, tabLp);

        ScrollView scroll = new ScrollView(this);
        configList = new LinearLayout(this);
        configList.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(configList);
        subSection.addView(scroll, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(subSection, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        refreshState();
        refreshConfigs();
    }

    private void refreshState() {
        if (statusView == null) return;
        int s = Core.state;
        statusView.setText(s == Core.CONNECTED ? App.t(this, "connected")
            : s == Core.CONNECTING ? App.t(this, "connecting")
            : App.t(this, "disconnected"));
        connectBtn.setText(s == Core.IDLE ? App.t(this, "connect") : App.t(this, "disconnect"));
    }

    @Override public void onState(int state) { runOnUiThread(this::refreshState); }
    @Override public void onLog(String line) {}

    private void refreshConfigs() {
        if (tabsRow == null) return;
        tabsRow.removeAllViews();
        configList.removeAllViews();
        try {
            JSONArray subs = store.getJSONArray("subs");
            int active = Math.min(store.optInt("active", 0), subs.length() - 1);
            if (subs.length() >= 2) {
                for (int i = 0; i < subs.length(); i++) {
                    JSONObject sub = subs.getJSONObject(i);
                    int count = sub.optJSONArray("profiles") == null
                        ? 0 : sub.getJSONArray("profiles").length();
                    Button tab = App.button(this,
                        sub.optString("name", "") + " " + count);
                    if (i == active) {
                        tab.setTypeface(Typeface.DEFAULT_BOLD);
                        tab.setBackground(App.buttonBackground(this, true));
                    }
                    final int idx = i;
                    tab.setOnClickListener(v -> {
                        try {
                            store.put("active", idx);
                            App.saveStore(this, store);
                        } catch (Exception ignored) {}
                        refreshConfigs();
                    });
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                    lp.setMarginEnd(App.dp(this, 8));
                    tabsRow.addView(tab, lp);
                }
            }
            JSONObject sub = subs.getJSONObject(active);
            JSONArray profiles = sub.optJSONArray("profiles");
            int selected = store.optJSONObject("selected") == null ? 0
                : store.getJSONObject("selected").optInt(String.valueOf(active), 0);
            if (profiles != null) {
                for (int i = 0; i < profiles.length(); i++) {
                    JSONObject p = profiles.getJSONObject(i);
                    configList.addView(configRow(p, i, i == selected, active),
                        App.matchWrap(this, 0));
                    View divider = new View(this);
                    divider.setBackgroundColor(App.divider(this));
                    configList.addView(divider, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, App.dp(this, 1)));
                }
            }
        } catch (Exception ignored) {}
        applySubSectionState();
    }

    /**
     * Single-piece ON: the whole subscription section (tabs, update
     * button, profile list) is grayed out and non-clickable; the
     * connection then comes only from advanced settings. OFF: normal.
     * Called after every rebuild/refresh, so returning from Settings
     * (onResume -> buildUi -> refreshConfigs) reflects the toggle.
     */
    private void applySubSectionState() {
        if (subSection == null) return;
        boolean single = App.singlePiece(this);
        subSection.setAlpha(single ? 0.4f : 1f);
        setEnabledRecursive(subSection, !single);
    }

    private static void setEnabledRecursive(View v, boolean enabled) {
        v.setEnabled(enabled);
        v.setClickable(enabled && v.hasOnClickListeners());
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++)
                setEnabledRecursive(g.getChildAt(i), enabled);
        }
    }

    /** Trash-can icon drawn as a vector, colored from the current theme. */
    private class TrashView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        TrashView() {
            super(MainActivity.this);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(App.dp(MainActivity.this, 2));
            paint.setColor(App.muted(MainActivity.this));
            setContentDescription(App.t(MainActivity.this, "delete"));
            // Borderless ripple so the tap target is visible on touch.
            android.util.TypedValue tv = new android.util.TypedValue();
            if (getTheme().resolveAttribute(
                    android.R.attr.selectableItemBackgroundBorderless, tv, true))
                setBackgroundResource(tv.resourceId);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            float cx = w / 2f;
            float u = Math.min(w, h) / 24f; // 24-unit grid, icon ~20dp
            // Lid + handle
            canvas.drawLine(cx - 7 * u, h / 2f - 7 * u,
                            cx + 7 * u, h / 2f - 7 * u, paint);
            canvas.drawLine(cx - 3 * u, h / 2f - 7 * u,
                            cx - 3 * u, h / 2f - 9.5f * u, paint);
            canvas.drawLine(cx - 3 * u, h / 2f - 9.5f * u,
                            cx + 3 * u, h / 2f - 9.5f * u, paint);
            canvas.drawLine(cx + 3 * u, h / 2f - 9.5f * u,
                            cx + 3 * u, h / 2f - 7 * u, paint);
            // Bin body (slightly tapered)
            android.graphics.Path bin = new android.graphics.Path();
            bin.moveTo(cx - 5.5f * u, h / 2f - 5 * u);
            bin.lineTo(cx - 4.5f * u, h / 2f + 9 * u);
            bin.lineTo(cx + 4.5f * u, h / 2f + 9 * u);
            bin.lineTo(cx + 5.5f * u, h / 2f - 5 * u);
            canvas.drawPath(bin, paint);
            // Inner lines
            canvas.drawLine(cx - 2 * u, h / 2f - 2 * u,
                            cx - 1.6f * u, h / 2f + 6 * u, paint);
            canvas.drawLine(cx, h / 2f - 2 * u, cx, h / 2f + 6 * u, paint);
            canvas.drawLine(cx + 2 * u, h / 2f - 2 * u,
                            cx + 1.6f * u, h / 2f + 6 * u, paint);
        }
    }

    /**
     * Delete one server/profile from its subscription list and persist.
     * If it is the connected/connecting server, disconnect cleanly
     * first. A later sub update may bring default-sub profiles back;
     * that is expected.
     */
    private void deleteProfile(JSONObject p, int index, int subIndex) {
        if (App.singlePiece(this)) return; // sub section inactive
        try {
            JSONArray subs = store.getJSONArray("subs");
            if (subIndex < 0 || subIndex >= subs.length()) return;
            JSONArray profiles = subs.getJSONObject(subIndex)
                .optJSONArray("profiles");
            if (profiles == null || index < 0 || index >= profiles.length())
                return;
            // The list may have changed since this row was drawn; only
            // delete if the row still points at the same profile.
            if (!profiles.getJSONObject(index).toString().equals(p.toString())) {
                refreshConfigs();
                return;
            }
            String key = subIndex + ":" + index;
            if (key.equals(pendingKey)) { pendingEnv = null; pendingKey = null; }
            if (Core.state != Core.IDLE && key.equals(Core.activeKey)) {
                Intent stop = new Intent(this, DarvazehVpnService.class);
                stop.setAction(DarvazehVpnService.ACTION_STOP);
                try { startService(stop); } catch (Throwable ignored) {}
                Core.activeKey = null;
            } else {
                // Keep the live connection's key pointing at its server
                // after indexes shift.
                Core.activeKey = shiftedKey(Core.activeKey, subIndex, index);
            }
            pendingKey = shiftedKey(pendingKey, subIndex, index);

            profiles.remove(index);

            // Keep the selection valid after removal.
            JSONObject sel = store.optJSONObject("selected");
            if (sel != null) {
                int selected = sel.optInt(String.valueOf(subIndex), 0);
                if (index < selected) selected--;
                if (selected >= profiles.length())
                    selected = Math.max(0, profiles.length() - 1);
                sel.put(String.valueOf(subIndex), selected);
                store.put("selected", sel);
            }
            App.saveStore(this, store);
        } catch (Exception ignored) {}
        refreshConfigs();
    }

    /** Adjust a "sub:index" key after a profile before it is deleted. */
    private static String shiftedKey(String key, int subIndex, int index) {
        if (key == null) return null;
        try {
            String[] parts = key.split(":");
            if (parts.length != 2) return key;
            int sub = Integer.parseInt(parts[0]);
            int idx = Integer.parseInt(parts[1]);
            if (sub == subIndex && idx > index) idx--;
            return sub + ":" + idx;
        } catch (Exception e) { return key; }
    }

    private View configRow(JSONObject p, int index, boolean selected, int subIndex) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundColor(selected ? App.selectedSurface(this) : App.bg(this));
        int pad = App.dp(this, 12);
        row.setPadding(pad, pad, pad, pad);
        int fg = App.text(this);
        int fgMuted = App.muted(this);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);

        String remarks = p.optString("remarks", "");
        if (remarks.isEmpty()) remarks = "AETHER";
        TextView remarksView = App.label(this, remarks, 16, fg);
        if (selected) remarksView.setTypeface(Typeface.DEFAULT_BOLD);
        texts.addView(remarksView);

        String address = p.optString("address", "auto-scan");
        String port = p.has("port") ? String.valueOf(p.opt("port")) : "auto-scan";
        texts.addView(App.label(this, address + ":" + port, 13, fgMuted));

        String protocol = p.optString("protocol", "masque").toUpperCase(java.util.Locale.US);
        String tags = "AETHER / " + protocol;
        String psiphon = p.optString("psiphon", "");
        if (!psiphon.isEmpty() && !psiphon.equals("off") && !psiphon.equals("false"))
            tags += "   PSIPHON";
        String tor = p.optString("tor", "");
        if (!tor.isEmpty() && !tor.equals("off") && !tor.equals("false"))
            tags += "   TOR";
        texts.addView(App.label(this, tags, 12, fgMuted));

        // Delete (trash) icon on the physical right of the row with a
        // full 48dp touch target; tapping it deletes only this server
        // and does not trigger the row's connect click.
        TrashView trash = new TrashView();
        trash.setOnClickListener(v -> deleteProfile(p, index, subIndex));
        LinearLayout.LayoutParams trashLp = new LinearLayout.LayoutParams(
            App.dp(this, 48), App.dp(this, 48));
        LinearLayout.LayoutParams textsLp = new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (App.isFa(this)) {
            // RTL: first child sits on the right.
            row.addView(trash, trashLp);
            row.addView(texts, textsLp);
        } else {
            row.addView(texts, textsLp);
            row.addView(trash, trashLp);
        }

        row.setOnClickListener(v -> {
            if (App.singlePiece(this)) return; // sub section inactive
            // Tapping a server on the main page selects it and connects
            // to it (switching cleanly if another server is live).
            try {
                JSONObject sel = store.optJSONObject("selected");
                if (sel == null) sel = new JSONObject();
                sel.put(String.valueOf(subIndex), index);
                store.put("selected", sel);
                App.saveStore(this, store);
            } catch (Exception ignored) {}
            refreshConfigs();
            connectToProfile(p, subIndex, index);
        });
        return row;
    }

    private void updateActiveSub(Button btn) {
        final int active = store.optInt("active", 0);
        final String url;
        try {
            url = store.getJSONArray("subs").getJSONObject(active).optString("url", "");
        } catch (Exception e) { return; }
        if (url.isEmpty()) return;
        btn.setEnabled(false);
        String old = btn.getText().toString();
        btn.setText(App.t(this, "updating"));
        new Thread(() -> {
            try {
                JSONArray profiles = App.fetchProfiles(url);
                runOnUiThread(() -> {
                    try {
                        store.getJSONArray("subs").getJSONObject(active)
                            .put("profiles", profiles);
                        App.saveStore(this, store);
                    } catch (Exception ignored) {}
                    btn.setEnabled(true);
                    btn.setText(old);
                    refreshConfigs();
                    Toast.makeText(this, App.t(this, "updated"), Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    btn.setEnabled(true);
                    btn.setText(old);
                    applySubSectionState();
                    Toast.makeText(this, App.t(this, "update_failed"),
                        Toast.LENGTH_SHORT).show();
                });
            }
        }, "sub-update").start();
    }

    private void onConnectClicked() {
        try { onConnectClickedInner(); }
        catch (Throwable t) {
            Core.log("connect failed: " + t);
            Toast.makeText(this, App.t(this, "error") + ": " + t, Toast.LENGTH_LONG).show();
        }
    }

    private void onConnectClickedInner() {
        if (Core.state != Core.IDLE) {
            Intent stop = new Intent(this, DarvazehVpnService.class);
            stop.setAction(DarvazehVpnService.ACTION_STOP);
            try { startService(stop); } catch (Throwable ignored) {}
            return;
        }
        Map<String, String> env;
        String key;
        if (App.singlePiece(this)) {
            env = App.advancedEnv(this);
            key = "single";
        } else {
            JSONObject profile = selectedProfile();
            if (profile == null) {
                Toast.makeText(this, App.t(this, "no_config"), Toast.LENGTH_LONG).show();
                return;
            }
            // Advanced sections (except connection) apply on top of the
            // subscription profile; untouched defaults do not override it.
            env = App.applyAdvancedOverrides(this,
                App.profileEnv(this, profile));
            key = selectedKey();
        }
        requestVpn(env, key);
    }

    /** Connect to a tapped server; switches if another one is live. */
    private void connectToProfile(JSONObject profile, int subIndex, int index) {
        try {
            if (profile.has("enabled") && !profile.optBoolean("enabled", true)) {
                Toast.makeText(this, App.t(this, "no_config"),
                    Toast.LENGTH_LONG).show();
                return;
            }
            String key = subIndex + ":" + index;
            // Already connected/connecting to this same server: no restart.
            if (Core.state != Core.IDLE && key.equals(Core.activeKey)) return;
            Map<String, String> env = App.applyAdvancedOverrides(this,
                App.profileEnv(this, profile));
            requestVpn(env, key);
        } catch (Throwable t) {
            Core.log("connect failed: " + t);
            Toast.makeText(this, App.t(this, "error") + ": " + t,
                Toast.LENGTH_LONG).show();
        }
    }

    private void requestVpn(Map<String, String> env, String key) {
        pendingEnv = env;
        pendingKey = key;
        if (App.proxyMode(this)) {
            // Proxy mode needs no VPN permission and starts no TUN.
            startVpn(env, key);
            return;
        }
        Intent prepare = VpnService.prepare(this);
        if (prepare != null) {
            startActivityForResult(prepare, REQ_VPN);
        } else {
            startVpn(env, key);
        }
    }

    private String selectedKey() {
        try {
            JSONArray subs = store.getJSONArray("subs");
            int active = Math.min(store.optInt("active", 0), subs.length() - 1);
            int selected = store.optJSONObject("selected") == null ? 0
                : store.getJSONObject("selected").optInt(String.valueOf(active), 0);
            return active + ":" + selected;
        } catch (Exception e) { return null; }
    }

    private JSONObject selectedProfile() {
        try {
            JSONArray subs = store.getJSONArray("subs");
            int active = Math.min(store.optInt("active", 0), subs.length() - 1);
            JSONArray profiles = subs.getJSONObject(active).optJSONArray("profiles");
            if (profiles == null || profiles.length() == 0) return null;
            int selected = store.optJSONObject("selected") == null ? 0
                : store.getJSONObject("selected").optInt(String.valueOf(active), 0);
            if (selected < 0 || selected >= profiles.length()) selected = 0;
            JSONObject p = profiles.getJSONObject(selected);
            if (p.has("enabled") && !p.optBoolean("enabled", true)) return null;
            return p;
        } catch (Exception e) { return null; }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_VPN) {
            if (resultCode == RESULT_OK && pendingEnv != null)
                startVpn(pendingEnv, pendingKey);
            else Toast.makeText(this, App.t(this, "vpn_permission"),
                Toast.LENGTH_SHORT).show();
        }
    }

    private void startVpn(Map<String, String> env, String key) {
        try {
            Core.activeKey = key;
            Intent i = new Intent(this, DarvazehVpnService.class);
            i.setAction(DarvazehVpnService.ACTION_START);
            i.putExtra(DarvazehVpnService.EXTRA_ENV, new JSONObject(env).toString());
            i.putExtra(DarvazehVpnService.EXTRA_PROXY, App.proxyMode(this));
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
            else startService(i);
        } catch (Throwable t) {
            Core.activeKey = null;
            Core.log("VPN start failed: " + t);
            Toast.makeText(this, App.t(this, "error") + ": " + t, Toast.LENGTH_LONG).show();
        }
    }
}
