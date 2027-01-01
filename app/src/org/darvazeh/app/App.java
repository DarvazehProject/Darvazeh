package org.darvazeh.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Shared helpers: language, theme, preferences, subscription store, core env. */
public final class App {
    public static final String DEFAULT_SUB_URL =
        "https://raw.githubusercontent.com/DarvazehProject/Darvazeh/refs/heads/main/Subscription/Subscription.json";
    public static final String SOURCE_URL = "https://github.com/DarvazehProject/Darvazeh";
    public static final String VERSION = "1.0.0";

    private App() {}

    // ---------- preferences ----------
    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("darvazeh", Context.MODE_PRIVATE);
    }

    // ---------- language ----------
    public static boolean isFa(Context c) {
        String lang = prefs(c).getString("lang", "auto");
        if ("fa".equals(lang)) return true;
        if ("en".equals(lang)) return false;
        return "fa".equals(Locale.getDefault().getLanguage());
    }

    public static String appName(Context c) { return isFa(c) ? "دروازه" : "Darvazeh"; }

    private static final Map<String, String[]> S = new HashMap<>();
    static {
        // key, fa, en
        String[][] rows = {
            {"connect", "اتصال", "Connect"},
            {"disconnect", "قطع اتصال", "Disconnect"},
            {"connecting", "درحال اتصال", "Connecting"},
            {"connected", "متصل", "Connected"},
            {"disconnected", "قطع است", "Disconnected"},
            {"advanced", "تنظیمات پیشرفته", "Advanced settings"},
            {"about", "درباره ما", "About"},
            {"log", "لاگ", "Log"},
            {"update_sub", "آپدیت ساب", "Update subscription"},
            {"updating", "در حال دریافت…", "Updating…"},
            {"updated", "به‌روز شد", "Updated"},
            {"update_failed", "دریافت ناموفق بود", "Update failed"},
            {"no_config", "کانفیگی نیست؛ اول ساب را آپدیت کنید", "No config; update the subscription first"},
            {"settings", "تنظیمات", "Settings"},
            {"general", "تنظیمات عمومی", "General"},
            {"language", "زبان", "Language"},
            {"theme", "حالت نمایش", "Theme"},
            {"auto", "خودکار", "Automatic"},
            {"light", "روشن", "Light"},
            {"dark", "تیره", "Dark"},
            {"subs", "ساب‌ها", "Subscriptions"},
            {"default_sub", "ساب پیش‌فرض", "Default subscription"},
            {"add_sub", "افزودن ساب", "Add subscription"},
            {"sub_name", "نام ساب", "Subscription name"},
            {"sub_url", "لینک ساب", "Subscription link"},
            {"add", "افزودن", "Add"},
            {"cancel", "لغو", "Cancel"},
            {"delete", "حذف", "Delete"},
            {"import_link", "وارد کردن لینک aether://", "Import aether:// link"},
            {"import", "وارد کردن", "Import"},
            {"imported", "وارد شد", "Imported"},
            {"invalid", "نامعتبر است", "Invalid"},
            {"reregister", "دریافت کلید تازه", "Get a new key"},
            {"registering", "در حال دریافت کلید…", "Getting key…"},
            {"registered", "کلید دریافت شد", "Key received"},
            {"register_failed", "دریافت کلید ناموفق بود", "Getting key failed"},
            {"save", "ذخیره", "Save"},
            {"saved", "ذخیره شد", "Saved"},
            {"reset_defaults", "بازگردانی پیش‌فرض‌ها", "Reset defaults"},
            {"single_piece", "اتصال یک‌تکه و بدون ساب", "Single connection without subscription"},
            {"battery_title", "مصرف باتری", "Battery usage"},
            {"battery_text", "برای استفادهٔ بهتر، مصرف باتری برنامه را روی «بدون محدودیت» (No restrictions) بگذارید.", "For better use, set the app battery usage to \"No restrictions\"."},
            {"battery_open", "تنظیمات باتری", "Battery settings"},
            {"skip", "رد کردن", "Skip"},
            {"version", "نسخه", "Version"},
            {"license", "لایسنس", "License"},
            {"source_code", "منبع کد", "Source code"},
            {"core", "هسته", "Core"},
            {"third_party", "اجزای متن‌باز همراه", "Bundled open-source components"},
            {"clear_log", "پاک کردن لاگ", "Clear log"},
            {"copy_log", "کپی لاگ", "Copy log"},
            {"copied", "کپی شد", "Copied"},
            {"vpn_permission", "اجازهٔ VPN لازم است", "VPN permission is required"},
            {"error", "خطا", "Error"},
            {"update_available", "نسخهٔ جدید موجود است", "New version available"},
            {"update_available_text", "نسخهٔ %s در گیت‌هاب منتشر شده است. برای آپدیت، صفحهٔ ریلیز را باز کنید.", "Version %s is available on GitHub. Open the release page to update."},
            {"update_now", "آپدیت", "Update"},
            {"later", "بعداً", "Later"},
            {"allow_lan", "Allow LAN", "Allow LAN"},
            {"on", "روشن", "On"},
            {"off", "خاموش", "Off"},
        };
        for (String[] r : rows) S.put(r[0], new String[]{r[1], r[2]});
    }

    public static String t(Context c, String key) {
        String[] v = S.get(key);
        if (v == null) return key;
        return isFa(c) ? v[0] : v[1];
    }

    // ---------- theme ----------
    public static boolean isDark(Context c) {
        String theme = prefs(c).getString("theme", "auto");
        if ("dark".equals(theme)) return true;
        if ("light".equals(theme)) return false;
        if (Build.VERSION.SDK_INT >= 29) {
            int mode = c.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
            return mode == Configuration.UI_MODE_NIGHT_YES;
        }
        return false;
    }

    // Old design (Material default look) with theme applied on top:
    // dark = AMOLED black background, light = white background, on every screen.
    public static int bg(Context c) { return isDark(c) ? Color.BLACK : Color.WHITE; }
    public static int surface(Context c) { return isDark(c) ? 0xFF1C1C1C : 0xFFF5F5F5; }
    public static int selectedSurface(Context c) { return isDark(c) ? 0xFF424242 : 0xFFE0E0E0; }
    public static int divider(Context c) { return isDark(c) ? 0xFF333333 : 0xFFDDDDDD; }
    public static int text(Context c) { return isDark(c) ? Color.WHITE : Color.BLACK; }
    public static int muted(Context c) { return isDark(c) ? 0xFFB0B0B0 : 0xFF666666; }
    public static final int ACCENT = 0xFF00BFB2; // logo teal only, not used for UI chrome

    /** Apply old-design Material theme matching the chosen dark/light mode. */
    public static void applyTheme(Activity a) {
        a.setTheme(isDark(a)
            ? android.R.style.Theme_Material_NoActionBar
            : android.R.style.Theme_Material_Light_NoActionBar);
    }

    public static void applyWindow(Activity a) {
        a.getWindow().getDecorView().setBackgroundColor(bg(a));
        a.getWindow().getDecorView().setLayoutDirection(
            isFa(a) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
    }

    public static int dp(Context c, int v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    /**
     * Old-design button background (rounded, grey, ripple), built fresh from
     * the chosen dark/light mode on every call. It must NOT come from the
     * activity theme: an activity created before a theme change keeps its old
     * theme, so theme-resolved button drawables stayed in the old color while
     * the rest of the screen (colored from prefs) changed.
     */
    public static Drawable buttonBackground(Context c, boolean selected) {
        boolean dark = isDark(c);
        int normal = selected ? (dark ? 0xFF424242 : 0xFFBDBDBD)
                              : (dark ? 0xFF2E2E2E : 0xFFE0E0E0);
        int pressed = dark ? 0xFF4A4A4A : 0xFFB0B0B0;
        int disabled = dark ? 0xFF1C1C1C : 0xFFF5F5F5;
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{-android.R.attr.state_enabled},
            rounded(c, disabled));
        states.addState(new int[]{android.R.attr.state_pressed},
            rounded(c, pressed));
        states.addState(new int[]{}, rounded(c, normal));
        int ripple = dark ? 0x33FFFFFF : 0x33000000;
        return new RippleDrawable(ColorStateList.valueOf(ripple), states, null);
    }

    private static GradientDrawable rounded(Context c, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(dp(c, 4));
        g.setColor(color);
        return g;
    }

    /** Old-design button: rounded grey with ripple, colored by chosen theme. */
    public static Button button(Context c, String label) {
        Button b = new Button(c);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setBackground(buttonBackground(c, false));
        b.setTextColor(new ColorStateList(
            new int[][]{{-android.R.attr.state_enabled}, {}},
            new int[]{muted(c), text(c)}));
        return b;
    }

    /** Theme a switch (text + thumb/track) from the chosen dark/light mode. */
    public static void styleSwitch(Switch sw) {
        Context c = sw.getContext();
        sw.setTextColor(text(c));
        sw.setThumbTintList(new ColorStateList(
            new int[][]{{android.R.attr.state_checked}, {}},
            new int[]{text(c), muted(c)}));
        sw.setTrackTintList(new ColorStateList(
            new int[][]{{android.R.attr.state_checked}, {}},
            new int[]{muted(c), divider(c)}));
    }

    /** Theme an edit text (text, hint, underline) from the chosen mode. */
    public static void styleEditText(EditText et) {
        Context c = et.getContext();
        et.setTextColor(text(c));
        et.setHintTextColor(muted(c));
        et.setBackgroundTintList(ColorStateList.valueOf(muted(c)));
        et.setHighlightColor(selectedSurface(c));
    }

    /** Theme a spinner underline from the chosen mode. */
    public static void styleSpinner(Spinner sp) {
        sp.setBackgroundTintList(ColorStateList.valueOf(muted(sp.getContext())));
    }

    /**
     * Show a dialog colored by the chosen dark/light mode (window surface and
     * button text), independent of the activity's possibly stale theme.
     */
    public static AlertDialog showThemedDialog(AlertDialog.Builder builder) {
        AlertDialog dialog = builder.create();
        dialog.show();
        Context c = dialog.getContext();
        try {
            if (dialog.getWindow() != null)
                dialog.getWindow().setBackgroundDrawable(
                    new ColorDrawable(surface(c)));
            int[] which = {AlertDialog.BUTTON_POSITIVE,
                           AlertDialog.BUTTON_NEGATIVE,
                           AlertDialog.BUTTON_NEUTRAL};
            for (int w : which) {
                Button b = dialog.getButton(w);
                if (b != null) b.setTextColor(text(c));
            }
        } catch (Throwable ignored) {}
        return dialog;
    }

    public static Button accentButton(Context c, String label) {
        Button b = button(c, label);
        b.setTextSize(18);
        return b;
    }

    public static TextView label(Context c, String s, float size, int color) {
        TextView tv = new TextView(c);
        tv.setText(s);
        tv.setTextSize(size);
        tv.setTextColor(color);
        return tv;
    }

    public static LinearLayout.LayoutParams matchWrap(Context c, int topMarginDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, topMarginDp);
        return lp;
    }

    // ---------- subscription store ----------
    // subs.json: {"subs":[{"name","url","builtin":bool,"profiles":[ {...} ]}], "active":0, "selected":{"0":0}}
    public static JSONObject loadStore(Context c) {
        try {
            File f = new File(c.getFilesDir(), "subs.json");
            if (f.exists()) {
                String s = new String(readAll(new FileInputStream(f)), StandardCharsets.UTF_8);
                JSONObject o = new JSONObject(s);
                if (o.has("subs")) return o;
            }
        } catch (Exception ignored) {}
        JSONObject o = new JSONObject();
        try {
            JSONArray subs = new JSONArray();
            JSONObject def = new JSONObject();
            def.put("name", t(c, "default_sub"));
            def.put("url", DEFAULT_SUB_URL);
            def.put("builtin", true);
            def.put("profiles", new JSONArray());
            subs.put(def);
            o.put("subs", subs);
            o.put("active", 0);
            o.put("selected", new JSONObject());
        } catch (Exception ignored) {}
        saveStore(c, o);
        return o;
    }

    public static void saveStore(Context c, JSONObject o) {
        try (FileOutputStream out = new FileOutputStream(new File(c.getFilesDir(), "subs.json"))) {
            out.write(o.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Exception ignored) {}
    }

    public static byte[] readAll(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return bos.toByteArray();
    }

    /** True only when an active network with internet capability exists. */
    public static boolean hasInternet(Context c) {
        try {
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager)
                c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            android.net.Network net = cm.getActiveNetwork();
            if (net == null) return false;
            android.net.NetworkCapabilities caps = cm.getNetworkCapabilities(net);
            return caps != null && caps.hasCapability(
                android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET);
        } catch (Throwable t) { return false; }
    }

    /** Fetch a subscription URL and return its profiles (JSON object/array or aether:// lines). */
    public static JSONArray fetchProfiles(String url) throws Exception {
        return fetchProfiles(url, 20000, 30000);
    }

    public static JSONArray fetchProfiles(String url, int connectMs, int readMs)
            throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        try {
            conn.setConnectTimeout(connectMs);
            conn.setReadTimeout(readMs);
            conn.setRequestProperty("User-Agent", "Darvazeh/" + VERSION);
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
            String body = new String(readAll(conn.getInputStream()),
                StandardCharsets.UTF_8).trim();
            JSONArray profiles = parseProfiles(body);
            // Never let an empty/broken response wipe cached configs.
            if (profiles == null || profiles.length() == 0)
                throw new Exception("empty");
            return profiles;
        } finally {
            conn.disconnect();
        }
    }

    // ---------- GitHub release check ----------
    public static final String RELEASES_URL =
        "https://github.com/DarvazehProject/Darvazeh/releases";
    private static final String LATEST_RELEASE_API =
        "https://api.github.com/repos/DarvazehProject/Darvazeh/releases/latest";

    /**
     * One short request to GitHub for the latest release. Returns
     * {version, url} only when it is newer than the installed version,
     * otherwise null. Throws on any network/HTTP/parse failure; the caller
     * stays silent and does not retry.
     */
    public static String[] fetchNewerRelease() throws Exception {
        HttpURLConnection conn =
            (HttpURLConnection) new URL(LATEST_RELEASE_API).openConnection();
        try {
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("User-Agent", "Darvazeh/" + VERSION);
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
            JSONObject o = new JSONObject(new String(
                readAll(conn.getInputStream()), StandardCharsets.UTF_8));
            if (o.optBoolean("draft", false) || o.optBoolean("prerelease", false))
                return null;
            String tag = o.optString("tag_name", "").trim();
            if (tag.isEmpty() || !isNewerVersion(tag, VERSION)) return null;
            String url = o.optString("html_url", "").trim();
            if (!url.startsWith("https://github.com/DarvazehProject/Darvazeh/"))
                url = RELEASES_URL;
            return new String[]{tag.replaceFirst("^[vV]", ""), url};
        } finally {
            conn.disconnect();
        }
    }

    /** Numeric dotted-version compare: is {@code candidate} newer than {@code current}? */
    public static boolean isNewerVersion(String candidate, String current) {
        int[] a = versionParts(candidate);
        int[] b = versionParts(current);
        if (a == null || b == null) return false;
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? a[i] : 0;
            int y = i < b.length ? b[i] : 0;
            if (x != y) return x > y;
        }
        return false; // equal (incl. same-number prerelease) is not newer
    }

    private static int[] versionParts(String v) {
        if (v == null) return null;
        String s = v.trim().replaceFirst("^[vV]", "");
        int cut = s.length();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (!(ch >= '0' && ch <= '9') && ch != '.') { cut = i; break; }
        }
        s = s.substring(0, cut);
        if (s.isEmpty()) return null;
        String[] parts = s.split("\\.");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty()) return null;
            try { out[i] = Integer.parseInt(parts[i]); }
            catch (NumberFormatException e) { return null; }
        }
        return out;
    }

    public static JSONArray parseProfiles(String body) throws Exception {
        body = body.trim();
        if (body.startsWith("{")) {
            JSONObject o = new JSONObject(body);
            if (o.has("profiles")) return o.getJSONArray("profiles");
            JSONArray a = new JSONArray();
            a.put(o);
            return a;
        }
        if (body.startsWith("[")) return new JSONArray(body);
        // lines of aether:// links
        JSONArray a = new JSONArray();
        for (String line : body.split("\\r?\\n")) {
            line = line.trim();
            if (line.startsWith("aether://")) a.put(parseAetherLink(line));
        }
        if (a.length() == 0) throw new Exception("empty");
        return a;
    }

    /** aether://[host][:port]?protocol=masque&scan=turbo&...#remarks */
    public static JSONObject parseAetherLink(String link) throws Exception {
        JSONObject p = new JSONObject();
        String rest = link.substring("aether://".length());
        String remarks = "";
        int hash = rest.indexOf('#');
        if (hash >= 0) {
            remarks = urlDecode(rest.substring(hash + 1));
            rest = rest.substring(0, hash);
        }
        String query = "";
        int q = rest.indexOf('?');
        if (q >= 0) {
            query = rest.substring(q + 1);
            rest = rest.substring(0, q);
        }
        rest = rest.replaceAll("/+$", "");
        if (!rest.isEmpty()) {
            if (rest.startsWith("[")) { // [ipv6]:port
                int close = rest.indexOf(']');
                p.put("address", rest.substring(1, close));
                if (close + 1 < rest.length() && rest.charAt(close + 1) == ':')
                    p.put("port", parsePort(rest.substring(close + 2)));
            } else {
                int colon = rest.lastIndexOf(':');
                if (colon > 0 && rest.substring(colon + 1).matches("\\d+")) {
                    p.put("address", rest.substring(0, colon));
                    p.put("port", parsePort(rest.substring(colon + 1)));
                } else {
                    p.put("address", rest);
                }
            }
        }
        for (String pair : query.split("&")) {
            if (pair.isEmpty()) continue;
            int eq = pair.indexOf('=');
            if (eq < 0) p.put(urlDecode(pair), "true");
            else p.put(urlDecode(pair.substring(0, eq)), urlDecode(pair.substring(eq + 1)));
        }
        if (!remarks.isEmpty() && !p.has("remarks")) p.put("remarks", remarks);
        return p;
    }

    private static Object parsePort(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return s.trim(); }
    }

    public static String urlDecode(String s) {
        try { return java.net.URLDecoder.decode(s, "UTF-8"); }
        catch (Exception e) { return s; }
    }

    // ---------- core environment ----------
    /** Known AETHER_* env names (from core cli.rs USAGE). */
    public static final String[] KNOWN_ENV = {
        "AETHER_SOCKS","AETHER_HTTP_PROXY","AETHER_UPSTREAM","AETHER_MARK","AETHER_STATS",
        "AETHER_STATS_SECS","AETHER_EXIT_LOC","AETHER_EXIT_LOC_SECS","AETHER_TOR","AETHER_TOR_BRIDGES",
        "AETHER_TOR_PT","AETHER_TOR_PT_DIR","AETHER_TOR_BIND","AETHER_TOR_HTTP","AETHER_TOR_BRIDGE_FILE",
        "AETHER_TOR_RELAYS","AETHER_TOR_RELAY_PORTS","AETHER_PSIPHON","AETHER_PSIPHON_CONFIG",
        "AETHER_PSIPHON_MODE","AETHER_PSIPHON_CDN_IPS","AETHER_PSIPHON_CDN_SNI","AETHER_PSIPHON_CDN_SETS",
        "AETHER_PSIPHON_BIND","AETHER_PSIPHON_HTTP","AETHER_PSIPHON_REGION","AETHER_PSIPHON_DIR",
        "AETHER_PSIPHON_BIN","AETHER_NATIVE_LIB_DIR","AETHER_PSIPHON_SERVER_ENTRIES",
        "AETHER_PSIPHON_READY_SECS","AETHER_TOR_DIR","AETHER_TOR_DIRECT_SECS","AETHER_TOR_STALL_SECS",
        "AETHER_TOR_BRIDGE_SECS","AETHER_TOR_COUNTRY","AETHER_TOR_CHECK","AETHER_TOR_LOG",
        "AETHER_QUICK_RECONNECT","AETHER_IP","AETHER_PEER","AETHER_WG_PEER","AETHER_PROTOCOL",
        "AETHER_GOOL_INNER","AETHER_NAT64","AETHER_GOOL_MODE","AETHER_WIW_OUTER_PEER",
        "AETHER_WIW_INNER_PEER","AETHER_WIW_PEERS","AETHER_MIM_OUTER_PEER","AETHER_MIM_INNER_PEER",
        "AETHER_MIM_PEERS","AETHER_SCAN","AETHER_NOIZE","AETHER_MASQUE_HTTP2","AETHER_HANDSHAKE_VIA",
        "AETHER_OPENER","AETHER_QUIC_V2","AETHER_MASQUE_H2_PEER","AETHER_MASQUE_NO_DATA_CHECK",
        "AETHER_WG_NO_DATA_CHECK","AETHER_MASQUE_VALIDATE_SECS","AETHER_WG_VALIDATE_SECS",
        "AETHER_MASQUE_STARTUP_SECS","AETHER_MASQUE_RECONNECT_SECS","AETHER_WG_RECONNECT_SECS",
        "AETHER_DNS","AETHER_MASQUE_H2_FRAGMENT","AETHER_MASQUE_H2_FRAGMENT_SIZE",
        "AETHER_MASQUE_H2_FRAGMENT_DELAY","AETHER_MASQUE_SNI","AETHER_TLS_VERIFY","AETHER_INSECURE",
        "AETHER_ECH","AETHER_ECH_DNS","AETHER_ECH_DOMAIN","AETHER_TLS_CIPHERS","AETHER_TLS13_CIPHERS",
        "AETHER_TLS_GROUPS","AETHER_TLS_KEY_SHARES","AETHER_DISABLE_GREASE",
        "AETHER_ENABLE_GREASE_SIGALGS","AETHER_TLS_SIGALGS","AETHER_TLS_CERT_COMPRESSION",
        "AETHER_TLS_ALPS","AETHER_TLS_TRUST_ANCHORS","AETHER_TLS_SERVER_PADDING",
        "AETHER_ENABLE_ECH_GREASE","AETHER_DISABLE_OCSP_STAPLING","AETHER_DISABLE_SCT",
        "AETHER_DISABLE_SESSION_TICKET","AETHER_DISABLE_EXTENSION_PERMUTATION",
        "AETHER_WG_KEEPALIVE","AETHER_WG_NO_PROFILE_RETRY","AETHER_CONFIG","AETHER_WG_CONFIG",
        "AETHER_MASQUE_CONFIG","AETHER_API_ADDRESS","AETHER_API_SNI","AETHER_API_HOST",
        "AETHER_TEAM","AETHER_ACCESS_CLIENT_ID","AETHER_ACCESS_CLIENT_SECRET","AETHER_ACCESS_EMAIL",
        "AETHER_ACCESS_TOKEN","AETHER_GATEWAY","AETHER_ROUTE_BLOCK","AETHER_ROUTE_DIRECT",
        "AETHER_ROUTES_FILE","AETHER_PERF_PROFILE","AETHER_LOG_LEVEL","AETHER_WG_STALE_SECS",
        "AETHER_MASQUE_H2_KEEPALIVE_SECS","AETHER_MASQUE_H2_KEEPALIVE_TIMEOUT_SECS",
        "AETHER_IRONCLAD_PORT","AETHER_MAX_CLIENTS","AETHER_HALF_CLOSE_SECS",
        "AETHER_TCP_KEEPALIVE_SECS","AETHER_TCP_CONNECT_SECS","AETHER_REPROVISION",
        "AETHER_ROUTE_SNIFF","AETHER_ROUTE_SNIFF_MS","AETHER_WG_ENDPOINT_COOLDOWN_SECS",
        "AETHER_REGISTER"
    };

    private static boolean isKnownEnv(String name) {
        for (String k : KNOWN_ENV) if (k.equals(name)) return true;
        return false;
    }

    public static File coreDir(Context c) {
        File d = new File(c.getFilesDir(), "core");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    /** Base env always set: config paths inside app storage, native lib dir, socks bind. */
    public static Map<String, String> baseEnv(Context c) {
        Map<String, String> env = new LinkedHashMap<>();
        File dir = coreDir(c);
        env.put("AETHER_CONFIG", new File(dir, "aether.toml").getAbsolutePath());
        env.put("AETHER_WG_CONFIG", new File(dir, "aether-wg.toml").getAbsolutePath());
        env.put("AETHER_MASQUE_CONFIG", new File(dir, "aether-masque.toml").getAbsolutePath());
        env.put("AETHER_CONFIG_DIR", dir.getAbsolutePath());
        env.put("AETHER_NATIVE_LIB_DIR", c.getApplicationInfo().nativeLibraryDir);
        env.put("HOME", dir.getAbsolutePath());
        env.put("TMPDIR", c.getCacheDir().getAbsolutePath());
        // Local-network section applies in both modes (sub and single-piece),
        // so the SOCKS bind is honored either way; socksPort/Host read the
        // same preference and stay consistent with the core env.
        String bind = prefs(c).getString("adv_bind", "");
        boolean allowLan = prefs(c).getBoolean("adv_allow_lan", false);
        env.put("AETHER_SOCKS", bind == null || bind.trim().isEmpty()
            ? (allowLan ? "0.0.0.0:1819" : "127.0.0.1:1819") : bind.trim());
        // Deterministic defaults (core prompts are terminal-only, but be explicit).
        env.put("AETHER_PROTOCOL", "masque");
        env.put("AETHER_SCAN", "balanced");
        env.put("AETHER_IP", "v4");
        return env;
    }

    public static int socksPort(Context c) {
        String bind = baseEnv(c).get("AETHER_SOCKS");
        try {
            int colon = bind.lastIndexOf(':');
            return Integer.parseInt(bind.substring(colon + 1).trim());
        } catch (Exception e) { return 1819; }
    }

    public static String socksHost(Context c) {
        String bind = baseEnv(c).get("AETHER_SOCKS");
        int colon = bind.lastIndexOf(':');
        String host = colon > 0 ? bind.substring(0, colon).replace("[", "").replace("]", "") : "127.0.0.1";
        if (host.equals("0.0.0.0") || host.equals("::") || host.isEmpty()) host = "127.0.0.1";
        return host;
    }

    private static String norm(Object v) {
        if (v == null) return null;
        if (v instanceof JSONArray) {
            JSONArray a = (JSONArray) v;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < a.length(); i++) {
                if (sb.length() > 0) sb.append(',');
                sb.append(String.valueOf(a.opt(i)).trim());
            }
            String joined = sb.toString().trim();
            return joined.isEmpty() ? null : joined;
        }
        if (v instanceof Boolean) return (Boolean) v ? "1" : "0";
        String s = String.valueOf(v).trim();
        return s.isEmpty() ? null : s;
    }

    /**
     * Normalize a scan-IP value to the core's AETHER_IP form
     * (cli.rs: -4 / -6 / --dual, --ip <v4|v6|both>).
     * Returns null for anything unrecognized so callers ignore it safely.
     */
    static String normalizeScanIp(String v) {
        if (v == null) return null;
        switch (v.trim().toLowerCase(Locale.US)) {
            case "ipv4": case "v4": case "4": return "v4";
            case "ipv6": case "v6": case "6": return "v6";
            case "both": case "dual": case "all": return "both";
            default: return null;
        }
    }

    /** Map one subscription profile to core env. Unknown fields ignored. */
    public static Map<String, String> profileEnv(Context c, JSONObject p) {
        Map<String, String> env = baseEnv(c);
        if (p == null) return env;
        // address/port -> peer unless auto-scan (core scans by itself then).
        String address = norm(p.opt("address"));
        if (address == null) address = norm(p.opt("endpoint"));
        if (address == null) address = norm(p.opt("host"));
        if (address == null) address = norm(p.opt("server"));
        String port = norm(p.opt("port"));
        String protoRaw = norm(p.opt("protocol"));
        String proto = protoRaw == null ? "masque" : protoRaw.toLowerCase(Locale.US);
        boolean ipLike = address != null && (address.matches("\\d+\\.\\d+\\.\\d+\\.\\d+")
                || address.contains(":"));
        if (ipLike && !"auto-scan".equalsIgnoreCase(address)
                && !"auto".equalsIgnoreCase(address)) {
            boolean ipv6 = address.contains(":")
                && address.indexOf(':') != address.lastIndexOf(':');
            String peer = ipv6 && !address.startsWith("[")
                ? "[" + address + "]" : address;
            boolean hasPort = peer.matches(".*:\\d+$")
                || (peer.startsWith("[") && peer.matches("\\[.*\\]:\\d+$"));
            if (!hasPort) {
                if (port != null && port.matches("\\d+")) peer += ":" + port;
                else peer += ":" + (proto.contains("wg") || proto.contains("wireguard")
                    || proto.contains("gool") ? "2408" : "443");
            }
            env.put("AETHER_PEER", peer);
            if (proto.contains("wg") || proto.contains("wireguard"))
                env.put("AETHER_WG_PEER", peer);
        }
        Map<String, String> map = new HashMap<>();
        map.put("protocol", "AETHER_PROTOCOL");
        map.put("scan", "AETHER_SCAN");
        map.put("scan-mode", "AETHER_SCAN");
        map.put("ip", "AETHER_IP");
        map.put("ip-version", "AETHER_IP");
        map.put("scan_ip", "AETHER_IP");
        map.put("scan-ip", "AETHER_IP");
        map.put("sni", "AETHER_MASQUE_SNI");
        map.put("masque-sni", "AETHER_MASQUE_SNI");
        map.put("opener", "AETHER_OPENER");
        map.put("obfuscation", "AETHER_NOIZE");
        map.put("obsfuscation", "AETHER_NOIZE");
        map.put("noize", "AETHER_NOIZE");
        map.put("psiphon", "AETHER_PSIPHON");
        map.put("psiphon_mode", "AETHER_PSIPHON_MODE");
        map.put("psiphon-mode", "AETHER_PSIPHON_MODE");
        map.put("region", "AETHER_PSIPHON_REGION");
        map.put("psiphon_region", "AETHER_PSIPHON_REGION");
        map.put("exit-loc", "AETHER_EXIT_LOC");
        map.put("exit_loc", "AETHER_EXIT_LOC");
        map.put("nat64", "AETHER_NAT64");
        map.put("dns", "AETHER_DNS");
        map.put("handshake-via", "AETHER_HANDSHAKE_VIA");
        map.put("handshake_via", "AETHER_HANDSHAKE_VIA");
        map.put("upstream", "AETHER_UPSTREAM");
        map.put("peer", "AETHER_PEER");
        map.put("fragment", "AETHER_MASQUE_H2_FRAGMENT");
        map.put("fragment_size", "AETHER_MASQUE_H2_FRAGMENT_SIZE");
        map.put("fragment-size", "AETHER_MASQUE_H2_FRAGMENT_SIZE");
        map.put("fragment_delay", "AETHER_MASQUE_H2_FRAGMENT_DELAY");
        map.put("fragment-delay", "AETHER_MASQUE_H2_FRAGMENT_DELAY");
        map.put("keepalive", "AETHER_WG_KEEPALIVE");
        map.put("gool_peer", "AETHER_GOOL_INNER");
        map.put("gool-peer", "AETHER_GOOL_INNER");
        map.put("gool_classic", "AETHER_GOOL_MODE");
        map.put("wiw_outer", "AETHER_WIW_OUTER_PEER");
        map.put("wiw_inner", "AETHER_WIW_INNER_PEER");
        map.put("wiw_peers", "AETHER_WIW_PEERS");
        map.put("mim_outer", "AETHER_MIM_OUTER_PEER");
        map.put("mim_inner", "AETHER_MIM_INNER_PEER");
        map.put("mim_peers", "AETHER_MIM_PEERS");
        map.put("h2_peer", "AETHER_MASQUE_H2_PEER");
        map.put("validate_secs", "AETHER_MASQUE_VALIDATE_SECS");
        map.put("reconnect_secs", "AETHER_MASQUE_RECONNECT_SECS");
        map.put("startup_secs", "AETHER_MASQUE_STARTUP_SECS");
        map.put("access_id", "AETHER_ACCESS_CLIENT_ID");
        map.put("access_secret", "AETHER_ACCESS_CLIENT_SECRET");
        map.put("route_sniff", "AETHER_ROUTE_SNIFF");
        Iterator<String> keys = p.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            String lk = key.toLowerCase(Locale.US);
            Object val = p.opt(key);
            if (lk.equals("remarks") || lk.equals("address") || lk.equals("port")
                || lk.equals("endpoint") || lk.equals("host") || lk.equals("server")
                || lk.equals("enabled") || lk.equals("priority") || lk.equals("id")
                || lk.equals("bind") || lk.equals("socks") || lk.equals("http_proxy")
                || lk.equals("config") || lk.equals("wg_config") || lk.equals("masque_config")
                || lk.equals("psiphon_bin") || lk.equals("native_lib_dir")
                || lk.equals("register") || lk.equals("mark")
                || lk.equals("tor_bind") || lk.equals("psiphon_bind")
                || lk.equals("tor_http") || lk.equals("psiphon_http")
                || lk.equals("exit-node") || lk.equals("exit_node")) {
                if ((lk.equals("exit-node") || lk.equals("exit_node"))) {
                    String v = norm(val);
                    if (v != null && v.matches("!?[A-Za-z]{2}(,[A-Za-z]{2})*"))
                        env.put("AETHER_EXIT_LOC", v.toUpperCase(Locale.US));
                }
                continue;
            }
            if (lk.equals("transport")) {
                String v = norm(val);
                if (v != null) {
                    v = v.toLowerCase(Locale.US);
                    if (v.contains("h2") || v.contains("http/2") || v.equals("http2")
                            || v.equals("tcp") || v.equals("2"))
                        env.put("AETHER_MASQUE_HTTP2", "1");
                    else if (v.contains("h3") || v.contains("http/3") || v.equals("http3")
                            || v.equals("quic") || v.equals("udp") || v.equals("3"))
                        env.put("AETHER_MASQUE_HTTP2", "0");
                }
                continue;
            }
            if (lk.equals("tor")) {
                String v = norm(val);
                if (v != null && !v.equals("0") && !v.equalsIgnoreCase("false")
                    && !v.equalsIgnoreCase("off"))
                    env.put("AETHER_TOR", v.equals("1") || v.equalsIgnoreCase("true") ? "chain" : v.toLowerCase(Locale.US));
                continue;
            }
            if (lk.equals("ech") || lk.equals("encrypted-client-hello")) {
                String v = norm(val);
                if (v != null && !v.equals("0") && !v.equalsIgnoreCase("false")
                        && !v.equalsIgnoreCase("off") && !v.equalsIgnoreCase("none"))
                    env.put("AETHER_ECH", v.equals("1") || v.equalsIgnoreCase("true") ? "auto" : v);
                continue;
            }
            if (lk.equals("fingerprint")) {
                if ("firefox".equalsIgnoreCase(norm(val))) applyFirefoxPreset(env);
                continue;
            }
            if (lk.equals("targetstrategy") || lk.equals("target_strategy")
                    || lk.equals("target-strategy")) {
                String v = norm(val);
                if (v != null) {
                    if (v.equalsIgnoreCase("ForceIPv4")) env.put("AETHER_IP", "v4");
                    else if (v.equalsIgnoreCase("ForceIPv6")) env.put("AETHER_IP", "v6");
                    else if (v.toLowerCase(Locale.US).startsWith("forceipv"))
                        env.put("AETHER_IP", "both");
                }
                continue;
            }
            String envName = map.get(lk);
            if (envName == null) {
                String candidate = "AETHER_" + lk.replace('-', '_').toUpperCase(Locale.US);
                if (isKnownEnv(candidate)) envName = candidate;
                else if (lk.startsWith("aether_") && isKnownEnv(lk.toUpperCase(Locale.US)))
                    envName = lk.toUpperCase(Locale.US);
            }
            if (envName != null) {
                String v = norm(val);
                if (v != null) {
                    // Technical values lowercase, but never corrupt case-sensitive
                    // values: TLS lists, secrets, paths, bridge lines, routes, SNI.
                    boolean preserveCase = envName.contains("TLS_")
                        || envName.contains("ACCESS_") || envName.endsWith("_CONFIG")
                        || envName.endsWith("_FILE") || envName.endsWith("_DIR")
                        || envName.endsWith("_BIN") || envName.equals("AETHER_TOR_BRIDGES")
                        || envName.startsWith("AETHER_ROUTE_")
                        || envName.equals("AETHER_MASQUE_SNI")
                        || envName.equals("AETHER_PSIPHON_CDN_SNI")
                        || envName.equals("AETHER_PSIPHON_REGION")
                        || envName.equals("AETHER_EXIT_LOC") || envName.equals("AETHER_PEER")
                        || envName.contains("_PEER") || envName.equals("AETHER_DNS")
                        || envName.equals("AETHER_UPSTREAM")
                        || envName.equals("AETHER_HANDSHAKE_VIA")
                        || envName.equals("AETHER_NAT64") || envName.startsWith("AETHER_API_")
                        || envName.equals("AETHER_TEAM") || envName.equals("AETHER_ECH");
                    if (!preserveCase) v = v.toLowerCase(Locale.US);
                    if (envName.equals("AETHER_GOOL_MODE")
                            && (v.equals("1") || v.equals("true"))) v = "classic";
                    if (envName.equals("AETHER_OPENER")
                            && !v.equals("auto") && !v.equals("stun")
                            && !v.equals("quic-v2") && !v.equals("off")) continue;
                    if (envName.equals("AETHER_NAT64")
                            && !v.equalsIgnoreCase("auto") && !v.equalsIgnoreCase("off")
                            && !v.matches("[A-Za-z]{2}(,[A-Za-z]{2})*")
                            && !v.contains("/96")) continue;
                    if (envName.equals("AETHER_TOR_BRIDGES") && val instanceof JSONArray)
                        v = v.replace(',', ';');
                    if (envName.equals("AETHER_PROTOCOL")) {
                        if (v.equals("wireguard") || v.equals("warp")) v = "wg";
                        else if (v.equals("masque-in-masque") || v.equals("m2")) v = "mim";
                        else if (v.equals("warp-in-warp") || v.equals("wiw")) v = "gool";
                        else if (v.equals("gool-classic") || v.equals("classic")) {
                            v = "gool";
                            env.put("AETHER_GOOL_MODE", "classic");
                        } else if (!v.equals("masque") && !v.equals("wg")
                                && !v.equals("gool") && !v.equals("mim")) v = "masque";
                    }
                    if (envName.equals("AETHER_SCAN")
                            && (v.equals("auto") || v.equals("automatic"))) continue;
                    if (envName.equals("AETHER_NOIZE")
                            && (v.equals("auto") || v.equals("automatic"))) continue;
                    if (envName.equals("AETHER_PSIPHON")
                            && (v.equals("1") || v.equals("true") || v.equals("on"))) v = "chain";
                    if (envName.equals("AETHER_PSIPHON")
                            && (v.equals("0") || v.equals("false") || v.equals("off"))) continue;
                    if (envName.equals("AETHER_IP")) {
                        v = normalizeScanIp(v);
                        if (v == null) continue; // invalid: ignore safely
                    }
                    if (envName.equals("AETHER_NOIZE") && v.equals("automatic")) v = "auto";
                    env.put(envName, v);
                }
            }
        }
        // "scan_ip" is the explicit scan-IP-type field and wins over the
        // generic "ip" field regardless of JSON key order. An invalid
        // value is ignored and leaves the earlier/default choice intact.
        Iterator<String> scanKeys = p.keys();
        while (scanKeys.hasNext()) {
            String key = scanKeys.next();
            String lk = key.toLowerCase(Locale.US);
            if (lk.equals("scan_ip") || lk.equals("scan-ip")) {
                String v = normalizeScanIp(norm(p.opt(key)));
                if (v != null) env.put("AETHER_IP", v);
            }
        }
        return env;
    }

    /** Firefox-like TLS fingerprint preset composed from core TLS options. */
    static void applyFirefoxPreset(Map<String, String> env) {
        applyFirefoxPreset(env, false);
    }

    static void applyFirefoxPreset(Map<String, String> env, boolean force) {
        if (force || !env.containsKey("AETHER_TLS_GROUPS"))
            env.put("AETHER_TLS_GROUPS", "X25519MLKEM768:X25519:P-256:P-384:P-521");
        if (force || !env.containsKey("AETHER_TLS_KEY_SHARES"))
            env.put("AETHER_TLS_KEY_SHARES", "X25519MLKEM768:X25519:P-256");
        if (force || !env.containsKey("AETHER_TLS_CERT_COMPRESSION"))
            env.put("AETHER_TLS_CERT_COMPRESSION", "zlib:brotli:zstd");
        env.put("AETHER_DISABLE_EXTENSION_PERMUTATION", "1");
        env.put("AETHER_ENABLE_ECH_GREASE", "1");
    }

    /** Advanced-settings env (single-piece mode), from adv_* preferences. */
    public static Map<String, String> advancedEnv(Context c) {
        Map<String, String> env = baseEnv(c);
        collectAdvanced(c, env, true);
        return env;
    }

    /**
     * Apply advanced settings on top of a subscription profile env.
     * Only the connection/protocol category is excluded (it stays inactive
     * while single-piece is off); every other section applies. Only values
     * the user actually set override the profile: an untouched field has no
     * adv_* preference and leaves the profile value alone, while a field the
     * user set back to default/empty/off explicitly removes/overrides it.
     */
    public static Map<String, String> applyAdvancedOverrides(
            Context c, Map<String, String> env) {
        collectAdvanced(c, env, false);
        return env;
    }

    private static boolean isInternalEnv(String env) {
        // App-internal paths/bind: an explicit empty must not delete the
        // base value the app itself relies on.
        return "AETHER_SOCKS".equals(env) || "AETHER_CONFIG".equals(env)
            || "AETHER_WG_CONFIG".equals(env)
            || "AETHER_MASQUE_CONFIG".equals(env);
    }

    private static void collectAdvanced(Context c, Map<String, String> env,
                                        boolean includeConnection) {
        SharedPreferences sp = prefs(c);
        java.util.List<SettingsDef.Category> cats = SettingsDef.categories();
        for (int ci = 0; ci < cats.size(); ci++) {
            if (ci == 0 && !includeConnection) continue; // connection/protocol
            for (SettingsDef.Field f : cats.get(ci).fields) {
                if (f.env == null) continue;
                String prefKey = "adv_" + f.key;
                if (f.type == SettingsDef.SWITCH) {
                    if (!sp.contains(prefKey)) continue; // untouched default
                    if (sp.getBoolean(prefKey, false)) env.put(f.env, f.onValue);
                    else if (f.offValue != null) env.put(f.env, f.offValue);
                    else if (!isInternalEnv(f.env)) env.remove(f.env);
                } else {
                    if (!sp.contains(prefKey)) continue; // untouched default
                    String v = sp.getString(prefKey, "");
                    if (v != null && !v.trim().isEmpty()
                            && !v.equals("auto-default"))
                        env.put(f.env, v.trim());
                    else if (!isInternalEnv(f.env))
                        env.remove(f.env); // explicitly back to default
                }
            }
        }
        if (includeConnection) {
            // Tor bridge lines override bridge mode (connection category).
            String bridgeLines = sp.getString("adv_tor_bridge_lines", "");
            if (bridgeLines != null && !bridgeLines.trim().isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (String line : bridgeLines.split("\\r?\\n")) {
                    if (!line.trim().isEmpty()) {
                        if (sb.length() > 0) sb.append(';');
                        sb.append(line.trim());
                    }
                }
                if (sb.length() > 0) env.put("AETHER_TOR_BRIDGES", sb.toString());
            }
            // Transport choice (connection category).
            String transport = sp.getString("adv_transport", "");
            if ("h2".equals(transport)) env.put("AETHER_MASQUE_HTTP2", "1");
            else if ("h3".equals(transport)) env.put("AETHER_MASQUE_HTTP2", "0");
            if ("classic".equals(env.get("AETHER_GOOL_MODE"))
                    && "masque".equals(env.get("AETHER_PROTOCOL")))
                env.put("AETHER_PROTOCOL", "gool");
            // Custom endpoint + port override. Empty = core auto-scan.
            String endpoint = sp.getString("adv_custom_endpoint", "");
            String customPort = sp.getString("adv_custom_port", "");
            if (endpoint != null && !endpoint.trim().isEmpty()) {
                String ep = endpoint.trim();
                String peer = ep.contains(":") && !ep.startsWith("[")
                        && ep.indexOf(':') != ep.lastIndexOf(':')
                    ? "[" + ep + "]" : ep;
                if (customPort != null && customPort.trim().matches("\\d+")
                        && !peer.matches(".*:\\d+$"))
                    peer += ":" + customPort.trim();
                env.put("AETHER_PEER", peer);
                if (!env.containsKey("AETHER_WG_PEER"))
                    env.put("AETHER_WG_PEER", peer);
            }
            // Psiphon bundled server list (connection category).
            if (sp.getBoolean("adv_psiphon_bundled", false)) {
                File entries = new File(coreDir(c),
                    "psiphon-server-entries.txt");
                if (entries.exists())
                    env.put("AETHER_PSIPHON_SERVER_ENTRIES",
                        entries.getAbsolutePath());
            }
        }
        // TLS fingerprint preset (TLS category): user choice wins over profile.
        if ("firefox".equals(sp.getString("adv_fingerprint", "")))
            applyFirefoxPreset(env, true);
        // targetStrategy (local-network category).
        String targetStrategy = sp.getString("adv_target_strategy", "");
        if ("ForceIPv4".equals(targetStrategy)) env.put("AETHER_IP", "v4");
        else if ("ForceIPv6".equals(targetStrategy)) env.put("AETHER_IP", "v6");
        else if (targetStrategy != null && targetStrategy.startsWith("ForceIPv"))
            env.put("AETHER_IP", "both");
    }

    public static List<String> extraArgs(Context c) {
        // Extra core arguments live in the general/debug section, which
        // applies in both modes (sub and single-piece).
        List<String> out = new ArrayList<>();
        String s = prefs(c).getString("adv_extra_args", "");
        if (s != null && !s.trim().isEmpty()) {
            for (String part : s.trim().split("\\s+")) out.add(part);
        }
        return out;
    }

    public static boolean singlePiece(Context c) {
        return prefs(c).getBoolean("single_piece", false);
    }

    /** Proxy mode (SOCKS5 only, no TUN); default is Full VPN. */
    public static boolean proxyMode(Context c) {
        return "proxy".equals(prefs(c).getString("adv_mode", "vpn"));
    }
}
