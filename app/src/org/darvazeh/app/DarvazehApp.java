package org.darvazeh.app;

import android.app.Application;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;

/** Crash-safe logging: persist uncaught exceptions so they show in the log screen. */
public class DarvazehApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        final Thread.UncaughtExceptionHandler previous =
            Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            try {
                StringWriter sw = new StringWriter();
                error.printStackTrace(new PrintWriter(sw));
                String text = "CRASH in " + thread.getName() + ":\n" + sw;
                try (FileOutputStream out = new FileOutputStream(
                        new File(getFilesDir(), "crash.log"), true)) {
                    out.write(text.getBytes(StandardCharsets.UTF_8));
                }
                Core.log(text);
            } catch (Throwable ignored) {}
            if (previous != null) previous.uncaughtException(thread, error);
        });
    }
}
