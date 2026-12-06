package ru.lab.studyplanner.ui;

import android.content.Context;
import android.content.res.Configuration;

import androidx.appcompat.app.AppCompatDelegate;

public final class ThemeMode {
    private static final String PREFS = "planner";
    private static final String KEY = "night_mode";

    private ThemeMode() {
    }

    public static void apply(Context context) {
        AppCompatDelegate.setDefaultNightMode(stored(context));
    }

    public static void choose(Context context, boolean dark) {
        int mode = dark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
        context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY, mode)
                .apply();
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    public static boolean darkActive(Context context) {
        return isDark(context);
    }

    private static int stored(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(KEY, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    private static boolean isDark(Context context) {
        int mode = stored(context);
        if (mode == AppCompatDelegate.MODE_NIGHT_YES) {
            return true;
        }
        if (mode == AppCompatDelegate.MODE_NIGHT_NO) {
            return false;
        }
        int night = context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return night == Configuration.UI_MODE_NIGHT_YES;
    }
}
