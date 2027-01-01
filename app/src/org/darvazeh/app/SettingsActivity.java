package org.darvazeh.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ArrayAdapter;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.AdapterView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class SettingsActivity extends Activity {
    private final List<View> connectionViews = new ArrayList<>();
    private final List<View> psiphonViews = new ArrayList<>();
    private final List<View> torViews = new ArrayList<>();
    private Switch singlePieceSwitch;
    private boolean appliedDark;

    @Override
    protected void onCreate(Bundle saved) {
        App.applyTheme(this);
        appliedDark = App.isDark(this);
        super.onCreate(saved);
        buildUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (App.isDark(this) != appliedDark) recreate();
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration cfg) {
        super.onConfigurationChanged(cfg);
        if (App.isDark(this) != appliedDark) recreate();
    }

    private void buildUi() {
        connectionViews.clear();
        psiphonViews.clear();
        torViews.clear();
        App.applyWindow(this);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(App.bg(this));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = App.dp(this, 16);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);

        TextView title = App.label(this, App.t(this, "advanced"), 22, App.text(this));
        title.setGravity(android.view.Gravity.CENTER);
        root.addView(title);

        // ---- General (always active) ----
        LinearLayout general = category(root, App.t(this, "general"), true);
        addChoice(general, App.t(this, "language"),
            new String[][]{{"auto", App.t(this, "auto")}, {"fa", "فارسی"}, {"en", "English"}},
            App.prefs(this).getString("lang", "auto"),
            v -> { App.prefs(this).edit().putString("lang", v).apply(); recreate(); });
        addChoice(general, App.t(this, "theme"),
            new String[][]{{"auto", App.t(this, "auto")},
                           {"light", App.t(this, "light")},
                           {"dark", App.t(this, "dark")}},
            App.prefs(this).getString("theme", "auto"),
            v -> { App.prefs(this).edit().putString("theme", v).apply(); recreate(); });

        // Subscriptions management
        general.addView(App.label(this, App.t(this, "subs"), 16, App.text(this)),
            App.matchWrap(this, 16));
        LinearLayout subsBox = new LinearLayout(this);
        subsBox.setOrientation(LinearLayout.VERTICAL);
        general.addView(subsBox);
        refreshSubs(subsBox);
        Button addSub = App.button(this, App.t(this, "add_sub"));
        addSub.setOnClickListener(v -> showAddSub(subsBox));
        general.addView(addSub, App.matchWrap(this, 8));

        Button importBtn = App.button(this, App.t(this, "import_link"));
        importBtn.setOnClickListener(v -> showImport());
        general.addView(importBtn, App.matchWrap(this, 8));

        Button reRegister = App.button(this, App.t(this, "reregister"));
        reRegister.setOnClickListener(v -> reRegister(reRegister));
        general.addView(reRegister, App.matchWrap(this, 8));

        // Default subscription stays functional (auto-update on launch)
        // but is not displayed here.

        // ---- Advanced categories (inactive unless single-piece) ----
        java.util.List<SettingsDef.Category> cats = SettingsDef.categories();
        for (int ci = 0; ci < cats.size(); ci++) {
            SettingsDef.Category cat = cats.get(ci);
            boolean isConnection = ci == 0;
            LinearLayout box = category(root, App.isFa(this) ? cat.fa : cat.en, false);
            if (isConnection) {
                // Single-piece switch lives in connection/protocol, always enabled.
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                TextView label = App.label(this, App.t(this, "single_piece"), 16, App.text(this));
                row.addView(label, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                singlePieceSwitch = new Switch(this);
                App.styleSwitch(singlePieceSwitch);
                singlePieceSwitch.setChecked(App.singlePiece(this));
                singlePieceSwitch.setOnCheckedChangeListener((b, checked) -> {
                    App.prefs(this).edit().putBoolean("single_piece", checked).apply();
                    applyAdvancedEnabled();
                });
                row.addView(singlePieceSwitch);
                box.addView(row, App.matchWrap(this, 8));
            }
            for (SettingsDef.Field f : cat.fields) addField(box, f, isConnection);
        }

        Button save = App.button(this, App.t(this, "save"));
        save.setTextSize(17);
        save.setOnClickListener(v ->
            Toast.makeText(this, App.t(this, "saved"), Toast.LENGTH_SHORT).show());
        root.addView(save, App.matchWrap(this, 24));

        Button reset = App.button(this, App.t(this, "reset_defaults"));
        reset.setOnClickListener(v -> {
            SharedPreferences.Editor e = App.prefs(this).edit();
            for (String k : new ArrayList<>(App.prefs(this).getAll().keySet()))
                if (k.startsWith("adv_")) e.remove(k);
            e.apply();
            recreate();
        });
        root.addView(reset, App.matchWrap(this, 8));

        setContentView(scroll);
        applyAdvancedEnabled();
    }

    private LinearLayout category(LinearLayout root, String title, boolean expanded) {
        // Old design: plain section header (18sp), collapsible, no card/button chrome.
        TextView header = App.label(this, (expanded ? "\u25be " : "\u25b8 ") + title,
            18, App.text(this));
        header.setPadding(0, App.dp(this, 20), 0, App.dp(this, 6));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setVisibility(expanded ? View.VISIBLE : View.GONE);
        header.setOnClickListener(v -> {
            boolean show = box.getVisibility() != View.VISIBLE;
            box.setVisibility(show ? View.VISIBLE : View.GONE);
            header.setText((show ? "\u25be " : "\u25b8 ") + title);
        });
        root.addView(header);
        root.addView(box);
        return box;
    }

    private interface ChoiceCallback { void onChoice(String value); }

    /** Spinner adapter colored by the chosen theme, dropdown included. */
    private ArrayAdapter<String> themedAdapter(java.util.List<String> labels) {
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_item, labels) {
            @Override public View getView(int pos, View convert, ViewGroup parent) {
                View v = super.getView(pos, convert, parent);
                if (v instanceof TextView)
                    ((TextView) v).setTextColor(App.text(SettingsActivity.this));
                return v;
            }
            @Override public View getDropDownView(int pos, View convert,
                                                  ViewGroup parent) {
                View v = super.getDropDownView(pos, convert, parent);
                v.setBackgroundColor(App.surface(SettingsActivity.this));
                if (v instanceof TextView)
                    ((TextView) v).setTextColor(App.text(SettingsActivity.this));
                return v;
            }
        };
        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item);
        return adapter;
    }

    private void addChoice(LinearLayout box, String title, String[][] options,
                           String current, ChoiceCallback cb) {
        box.addView(App.label(this, title, 14, App.muted(this)), App.matchWrap(this, 12));
        Spinner spinner = new Spinner(this);
        java.util.List<String> labels = new ArrayList<>();
        int selected = 0;
        for (int i = 0; i < options.length; i++) {
            labels.add(options[i][1]);
            if (options[i][0].equals(current)) selected = i;
        }
        spinner.setAdapter(themedAdapter(labels));
        App.styleSpinner(spinner);
        spinner.setSelection(selected);
        final boolean[] first = {true};
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view,
                                                 int position, long id) {
                if (first[0]) { first[0] = false; return; }
                cb.onChoice(options[position][0]);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        box.addView(spinner, App.matchWrap(this, 4));
    }

    private void addField(LinearLayout box, SettingsDef.Field f,
                          boolean isConnection) {
        String title = App.isFa(this) ? f.fa : f.en;
        SharedPreferences sp = App.prefs(this);
        if (f.type == SettingsDef.SWITCH) {
            Switch sw = new Switch(this);
            sw.setText(title);
            sw.setTextSize(15);
            App.styleSwitch(sw);
            sw.setPadding(0, App.dp(this, 6), 0, App.dp(this, 6));
            sw.setChecked(sp.getBoolean("adv_" + f.key, false));
            sw.setOnCheckedChangeListener((b, checked) ->
                App.prefs(this).edit().putBoolean("adv_" + f.key, checked).apply());
            box.addView(sw, App.matchWrap(this, 4));
            track(sw, f, isConnection);
        } else if (f.type == SettingsDef.CHOICE) {
            TextView choiceLabel = App.label(this, title, 14, App.muted(this));
            box.addView(choiceLabel, App.matchWrap(this, 12));
            track(choiceLabel, f, isConnection);
            String current = sp.getString("adv_" + f.key, "");
            Spinner spinner = new Spinner(this);
            java.util.List<String> labels = new ArrayList<>();
            java.util.List<String> values = new ArrayList<>();
            int selected = 0;
            for (int i = 0; i + 2 < f.choices.length; i += 3) {
                values.add(f.choices[i]);
                labels.add(App.isFa(this) ? f.choices[i + 1] : f.choices[i + 2]);
                if (f.choices[i].equals(current)) selected = values.size() - 1;
            }
            spinner.setAdapter(themedAdapter(labels));
            App.styleSpinner(spinner);
            spinner.setSelection(selected);
            final boolean[] first = {true};
            spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(AdapterView<?> parent, View view,
                                                     int position, long id) {
                    if (first[0]) { first[0] = false; return; }
                    App.prefs(SettingsActivity.this).edit()
                        .putString("adv_" + f.key, values.get(position)).apply();
                    if (f.key.equals("psiphon") || f.key.equals("tor"))
                        applyAdvancedEnabled();
                }
                @Override public void onNothingSelected(AdapterView<?> parent) {}
            });
            box.addView(spinner, App.matchWrap(this, 4));
            track(spinner, f, isConnection);
        } else {
            TextView textLabel = App.label(this, title, 14, App.muted(this));
            box.addView(textLabel, App.matchWrap(this, 12));
            track(textLabel, f, isConnection);
            EditText et = new EditText(this);
            et.setText(sp.getString("adv_" + f.key, ""));
            App.styleEditText(et);
            et.setSingleLine(!f.key.contains("lines"));
            if (f.key.contains("secret") || f.key.contains("token"))
                et.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                    | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
            et.addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                public void onTextChanged(CharSequence s, int a, int b, int c) {}
                public void afterTextChanged(android.text.Editable s) {
                    App.prefs(SettingsActivity.this).edit()
                        .putString("adv_" + f.key, s.toString()).apply();
                }
            });
            box.addView(et, App.matchWrap(this, 2));
            track(et, f, isConnection);
        }
    }

    private void track(View v, SettingsDef.Field f, boolean isConnection) {
        if (isConnection) connectionViews.add(v);
        if (f.key.equals("psiphon") || f.key.startsWith("psiphon_"))
            psiphonViews.add(v);
        else if (f.key.equals("tor") || f.key.startsWith("tor_"))
            torViews.add(v);
    }

    private void applyAdvancedEnabled() {
        // Only the connection/protocol section is inactive while
        // single-piece is off; every other advanced section stays enabled
        // and applies on top of the subscription profile.
        boolean enabled = App.singlePiece(this);
        for (View v : connectionViews) setEnabledRecursive(v, enabled);
        if (!enabled) return;
        // Single-piece on: Psiphon and Tor are mutually exclusive in the
        // UI. Whichever is enabled grays out the other section entirely
        // (selector + all its settings); both off leaves both normal.
        // If both were somehow left on, keep both usable so the user
        // can turn one off.
        SharedPreferences sp = App.prefs(this);
        boolean psiphonOn = !sp.getString("adv_psiphon", "").isEmpty();
        boolean torOn = !sp.getString("adv_tor", "").isEmpty();
        if (psiphonOn && !torOn)
            for (View v : torViews) setEnabledRecursive(v, false);
        else if (torOn && !psiphonOn)
            for (View v : psiphonViews) setEnabledRecursive(v, false);
    }

    private void setEnabledRecursive(View v, boolean enabled) {
        v.setEnabled(enabled);
        v.setAlpha(enabled ? 1f : 0.4f);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++)
                setEnabledRecursive(g.getChildAt(i), enabled);
        }
    }

    private void refreshSubs(LinearLayout subsBox) {
        subsBox.removeAllViews();
        JSONObject store = App.loadStore(this);
        try {
            JSONArray subs = store.getJSONArray("subs");
            for (int i = 0; i < subs.length(); i++) {
                JSONObject sub = subs.getJSONObject(i);
                // Default subscription row is not displayed (functionality
                // and auto-update are unchanged).
                if (sub.optBoolean("builtin", false)) continue;
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                String name = sub.optString("name", "");
                int count = sub.optJSONArray("profiles") == null
                    ? 0 : sub.getJSONArray("profiles").length();
                row.addView(App.label(this, name + " (" + count + ")", 15, App.text(this)),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                if (!sub.optBoolean("builtin", false)) {
                    Button del = App.button(this, App.t(this, "delete"));
                    final int idx = i;
                    del.setOnClickListener(v -> {
                        try {
                            JSONObject s = App.loadStore(this);
                            JSONArray arr = s.getJSONArray("subs");
                            JSONArray next = new JSONArray();
                            for (int j = 0; j < arr.length(); j++)
                                if (j != idx) next.put(arr.get(j));
                            s.put("subs", next);
                            if (s.optInt("active", 0) >= next.length())
                                s.put("active", 0);
                            App.saveStore(this, s);
                        } catch (Exception ignored) {}
                        refreshSubs(subsBox);
                    });
                    row.addView(del);
                }
                subsBox.addView(row, App.matchWrap(this, 6));
            }
        } catch (Exception ignored) {}
    }

    private void showAddSub(LinearLayout subsBox) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        EditText nameEt = new EditText(this);
        nameEt.setHint(App.t(this, "sub_name"));
        App.styleEditText(nameEt);
        EditText urlEt = new EditText(this);
        urlEt.setHint(App.t(this, "sub_url"));
        App.styleEditText(urlEt);
        form.addView(nameEt);
        form.addView(urlEt);
        App.showThemedDialog(new AlertDialog.Builder(this)
            .setTitle(App.t(this, "add_sub"))
            .setView(form)
            .setPositiveButton(App.t(this, "add"), (d, w) -> {
                String url = urlEt.getText().toString().trim();
                if (url.isEmpty()) return;
                try {
                    JSONObject store = App.loadStore(this);
                    JSONObject sub = new JSONObject();
                    String name = nameEt.getText().toString().trim();
                    sub.put("name", name.isEmpty() ? url : name);
                    sub.put("url", url);
                    sub.put("builtin", false);
                    sub.put("profiles", new JSONArray());
                    store.getJSONArray("subs").put(sub);
                    App.saveStore(this, store);
                } catch (Exception ignored) {}
                refreshSubs(subsBox);
            })
            .setNegativeButton(App.t(this, "cancel"), null));
    }

    private void showImport() {
        EditText et = new EditText(this);
        et.setHint("aether://\u2026");
        App.styleEditText(et);
        App.showThemedDialog(new AlertDialog.Builder(this)
            .setTitle(App.t(this, "import_link"))
            .setView(et)
            .setPositiveButton(App.t(this, "import"), (d, w) -> {
                String link = et.getText().toString().trim();
                try {
                    JSONObject profile = App.parseAetherLink(link);
                    JSONObject store = App.loadStore(this);
                    int active = store.optInt("active", 0);
                    JSONObject sub = store.getJSONArray("subs").getJSONObject(active);
                    JSONArray profiles = sub.optJSONArray("profiles");
                    if (profiles == null) profiles = new JSONArray();
                    profiles.put(profile);
                    sub.put("profiles", profiles);
                    App.saveStore(this, store);
                    Toast.makeText(this, App.t(this, "imported"), Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, App.t(this, "invalid"), Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton(App.t(this, "cancel"), null));
    }

    private void reRegister(Button btn) {
        btn.setEnabled(false);
        btn.setText(App.t(this, "registering"));
        new Thread(() -> {
            boolean ok = false;
            try {
                // Move existing identities aside so fresh keys are registered.
                File dir = App.coreDir(this);
                long ts = System.currentTimeMillis();
                File[] files = dir.listFiles();
                if (files != null) {
                    for (File f : files) {
                        if (f.getName().endsWith(".toml"))
                            f.renameTo(new File(dir, f.getName() + ".bak-" + ts));
                    }
                }
                int code = Core.runToCompletion(this, App.baseEnv(this), "--register", "all");
                ok = code == 0;
                if (ok) App.prefs(this).edit().putBoolean("keys_registered", true).apply();
            } catch (Exception ignored) {}
            final boolean success = ok;
            runOnUiThread(() -> {
                btn.setEnabled(true);
                btn.setText(App.t(this, "reregister"));
                Toast.makeText(this,
                    App.t(this, success ? "registered" : "register_failed"),
                    Toast.LENGTH_SHORT).show();
            });
        }, "reregister").start();
    }
}
