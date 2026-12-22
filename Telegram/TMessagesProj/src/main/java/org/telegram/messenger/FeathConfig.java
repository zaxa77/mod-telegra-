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
