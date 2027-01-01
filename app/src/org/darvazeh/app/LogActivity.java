package org.darvazeh.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class LogActivity extends Activity implements Core.Listener {
    private TextView logView;
    private ScrollView scroll;
    private boolean appliedDark;

    @Override
    protected void onCreate(Bundle saved) {
        App.applyTheme(this);
        appliedDark = App.isDark(this);
        super.onCreate(saved);
        App.applyWindow(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(App.bg(this));
        int pad = App.dp(this, 12);
        root.setPadding(pad, pad, pad, pad);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button copy = App.button(this, App.t(this, "copy_log"));
        copy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("log", logView.getText()));
                Toast.makeText(this, App.t(this, "copied"), Toast.LENGTH_SHORT).show();
            }
        });
        Button clear = App.button(this, App.t(this, "clear_log"));
        clear.setOnClickListener(v -> {
            Core.clearLog();
            try { new java.io.File(getFilesDir(), "crash.log").delete(); }
            catch (Throwable ignored) {}
            refresh();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginEnd(App.dp(this, 8));
        row.addView(copy, lp);
        row.addView(clear, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(row);

        scroll = new ScrollView(this);
        logView = new TextView(this);
        logView.setTextSize(12);
        logView.setTextColor(App.text(this));
        logView.setTypeface(Typeface.MONOSPACE);
        logView.setTextIsSelectable(true);
        scroll.addView(logView);
        root.addView(scroll, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        Core.addListener(this);
        refresh();
    }

    private void refresh() {
        StringBuilder sb = new StringBuilder();
        try {
            java.io.File crash = new java.io.File(getFilesDir(), "crash.log");
            if (crash.exists())
                sb.append(new String(App.readAll(new java.io.FileInputStream(crash)),
                    java.nio.charset.StandardCharsets.UTF_8)).append('\n');
        } catch (Throwable ignored) {}
        for (String line : Core.logSnapshot()) sb.append(line).append('\n');
        logView.setText(sb.toString());
        scroll.post(() -> scroll.fullScroll(ScrollView.FOCUS_DOWN));
    }

    @Override public void onState(int state) {}
    @Override public void onLog(String line) { runOnUiThread(this::refresh); }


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

    @Override
    protected void onDestroy() {
        Core.removeListener(this);
        super.onDestroy();
    }
}
