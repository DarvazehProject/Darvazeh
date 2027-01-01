package org.darvazeh.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class AboutActivity extends Activity {
    private boolean appliedDark;
    @Override
    protected void onCreate(Bundle saved) {
        App.applyTheme(this);
        appliedDark = App.isDark(this);
        super.onCreate(saved);
        App.applyWindow(this);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(App.bg(this));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = App.dp(this, 20);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);

        // Wide logo banner (16:9): full width, height follows the image
        // aspect on every screen size/density, never distorted.
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.about_logo);
        logo.setAdjustViewBounds(true);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.setContentDescription(App.appName(this));
        root.addView(logo, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView name = App.label(this, App.appName(this), 24, App.text(this));
        name.setGravity(android.view.Gravity.CENTER);
        root.addView(name, App.matchWrap(this, 16));

        addRow(root, App.t(this, "version"), App.VERSION);
        LinearLayout licenseRow = addRow(root, App.t(this, "license"), "AGPL-3.0", true);
        licenseRow.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(
                    "https://github.com/DarvazehProject/Darvazeh/blob/main/LICENSE")));
            } catch (Exception ignored) {}
        });
        LinearLayout coreRow = addRow(root, App.t(this, "core"),
            "Aether (CluvexStudio/Aether)", true);
        coreRow.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://github.com/CluvexStudio/Aether")));
            } catch (Exception ignored) {}
        });
        addRow(root, App.t(this, "third_party"),
            "quiche, Psiphon (psiphon-tunnel-core), lyrebird, hev-socks5-tunnel");

        Button source = App.button(this, App.t(this, "source_code"));
        source.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(App.SOURCE_URL)));
            } catch (Exception ignored) {}
        });
        root.addView(source, App.matchWrap(this, 20));

        TextView url = App.label(this, App.SOURCE_URL, 13, App.muted(this));
        url.setTextIsSelectable(true);
        url.setGravity(android.view.Gravity.CENTER);
        root.addView(url, App.matchWrap(this, 8));

        setContentView(scroll);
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

    private LinearLayout addRow(LinearLayout root, String title, String value) {
        return addRow(root, title, value, false);
    }

    private LinearLayout addRow(LinearLayout root, String title, String value,
                                boolean clickable) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.addView(App.label(this, title, 14, App.muted(this)),
            App.matchWrap(this, 16));
        TextView v = App.label(this, value, 16, App.text(this));
        // Selectable text would swallow the row click; clickable rows
        // (license, core) keep the whole row tappable instead.
        v.setTextIsSelectable(!clickable);
        row.addView(v);
        root.addView(row);
        return row;
    }
}
