package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import androidx.annotation.StringRes;

import java.util.Locale;

/** Feathgram mod settings, stored in their own preferences file. */
public class FeathConfig {
    private static final String PREFS = "feathconfig";
    private static final String KEY_SNOW = "snow";
    private static final String KEY_SNOW_SIZE = "snow_size";
    private static final String KEY_SNOW_AMOUNT = "snow_amount";
    public static final int SNOW_DEFAULT = 50;

    private static volatile Boolean snowEnabled;
    private static volatile int snowSize = -1;
    private static volatile int snowAmount = -1;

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

    /** Snow flake size, 1..100 (50 = normal). */
    public static int getSnowSize() {
        int value = snowSize;
        if (value < 0) {
            value = prefs().getInt(KEY_SNOW_SIZE, SNOW_DEFAULT);
            snowSize = value;
        }
        return value;
    }

    public static void setSnowSize(int value) {
        value = Math.max(1, Math.min(100, value));
        snowSize = value;
        prefs().edit().putInt(KEY_SNOW_SIZE, value).apply();
    }

    /** Amount of flakes, 1..100 (50 = normal). */
    public static int getSnowAmount() {
        int value = snowAmount;
        if (value < 0) {
            value = prefs().getInt(KEY_SNOW_AMOUNT, SNOW_DEFAULT);
            snowAmount = value;
        }
        return value;
    }

    public static void setSnowAmount(int value) {
        value = Math.max(1, Math.min(100, value));
        snowAmount = value;
        prefs().edit().putInt(KEY_SNOW_AMOUNT, value).apply();
    }

    /**
     * Feathgram strings live in regular Android resources (this fork's LocaleController
     * does not know about them), resolved for the language currently selected in the app.
     */
    public static String str(@StringRes int res) {
        final Context context = ApplicationLoader.applicationContext;
        try {
            final Locale locale = LocaleController.getInstance().getCurrentLocale();
            if (locale != null) {
                final Configuration configuration = new Configuration(context.getResources().getConfiguration());
                configuration.setLocale(locale);
                return context.createConfigurationContext(configuration).getString(res);
            }
        } catch (Throwable ignore) {
        }
        return context.getString(res);
    }
}
