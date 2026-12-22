package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Typeface;

import androidx.annotation.StringRes;
import androidx.core.content.res.ResourcesCompat;

import java.util.Locale;

/** Feathgram mod settings, stored in their own preferences file. */
public class FeathConfig {
    private static final String PREFS = "feathconfig";
    private static final String KEY_SNOW = "snow";
    private static final String KEY_BLACK_THEME = "black_theme";
    private static final String KEY_FREDOKA = "fredoka";
    private static final String KEY_SNOW_SIZE = "snow_size";
    private static final String KEY_SNOW_AMOUNT = "snow_amount";
    public static final int SNOW_DEFAULT = 50;

    private static volatile Boolean snowEnabled;
    private static volatile Boolean blackTheme;
    private static volatile Boolean fredoka;
    private static Typeface fredokaRegular, fredokaMedium, fredokaBold;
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

    /** Fully black theme: pure black UI surfaces and pure black chat wallpaper (dark themes only). */
    public static boolean isBlackThemeEnabled() {
        Boolean value = blackTheme;
        if (value == null) {
            value = prefs().getBoolean(KEY_BLACK_THEME, false);
            blackTheme = value;
        }
        return value;
    }

    public static void setBlackThemeEnabled(boolean enabled) {
        blackTheme = enabled;
        prefs().edit().putBoolean(KEY_BLACK_THEME, enabled).apply();
    }

    /** Fredoka font. The value is read when the app starts, so changing it needs a restart. */
    public static boolean isFredokaEnabled() {
        Boolean value = fredoka;
        if (value == null) {
            value = prefs().getBoolean(KEY_FREDOKA, false);
            fredoka = value;
        }
        return value;
    }

    /** The saved choice (what the switch shows); it becomes active after a restart. */
    public static boolean isFredokaSelected() {
        return prefs().getBoolean(KEY_FREDOKA, false);
    }

    public static void setFredokaEnabled(boolean enabled) {
        // the value used by this process is kept until restart, so the UI does not end up half-switched
        prefs().edit().putBoolean(KEY_FREDOKA, enabled).commit();
    }

    private static Typeface font(int res) {
        try {
            return ResourcesCompat.getFont(ApplicationLoader.applicationContext, res);
        } catch (Throwable ignore) {
            return null;
        }
    }

    public static synchronized Typeface fredokaRegular() {
        if (fredokaRegular == null) {
            fredokaRegular = font(R.font.fredoka_regular);
        }
        return fredokaRegular;
    }

    public static synchronized Typeface fredokaMedium() {
        if (fredokaMedium == null) {
            fredokaMedium = font(R.font.fredoka_medium);
        }
        return fredokaMedium;
    }

    public static synchronized Typeface fredokaBold() {
        if (fredokaBold == null) {
            fredokaBold = font(R.font.fredoka_bold);
        }
        return fredokaBold;
    }

    /**
     * Fredoka replacement for one of the app's built-in font assets, or null to keep the original
     * (monospace, Merriweather, number and icon fonts stay as they are).
     */
    public static Typeface fredokaFor(String assetPath) {
        if (assetPath == null || assetPath.contains("rmono") || assetPath.contains("mw_") || assetPath.contains("num") || assetPath.contains("gram")) {
            return null;
        }
        final boolean italic = assetPath.contains("italic");
        final Typeface base;
        if (assetPath.contains("extrabold") || assetPath.contains("condensedbold") || assetPath.contains("rbold")) {
            base = fredokaBold();
        } else if (assetPath.contains("medium")) {
            base = fredokaMedium();
        } else {
            base = fredokaRegular();
        }
        if (base == null) {
            return null;
        }
        return italic ? Typeface.create(base, Typeface.ITALIC) : base;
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
