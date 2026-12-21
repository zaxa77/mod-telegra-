package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

/** Feathgram mod settings, stored in their own preferences file. */
public class FeathConfig {
    private static final String PREFS = "feathconfig";
    private static final String KEY_SNOW = "snow";

    private static volatile Boolean snowEnabled;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isSnowEnabled() {
        Boolean value = snowEnabled;
        if (value == null) {
            value = prefs().getBoolean(KEY_SNOW, false);
            snowEnabled = value;
        }
        return value;
    }

    public static void setSnowEnabled(boolean enabled) {
        snowEnabled = enabled;
        prefs().edit().putBoolean(KEY_SNOW, enabled).apply();
    }
}
