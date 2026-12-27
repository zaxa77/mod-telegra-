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

    public static final int ANIM_TELEGRAM = 0, ANIM_MATERIAL = 1, ANIM_SPRING = 2, ANIM_FADE = 3;
    private static volatile int transition = -1;
    private static volatile Boolean materialUi;

    /** Which animation opens and closes screens, ANIM_*. */
    public static int getTransition() {
        int value = transition;
        if (value < 0) {
            value = prefs().getInt("transition", ANIM_TELEGRAM);
            transition = value;
        }
        return value;
    }

    public static void setTransition(int value) {
        transition = value;
        prefs().edit().putInt("transition", value).apply();
    }

    /** Material 3 Expressive interface. Read once per process, so a change needs a restart. */
    public static boolean isMaterialUi() {
        Boolean value = materialUi;
        if (value == null) {
            value = prefs().getBoolean("material_ui", false);
            materialUi = value;
        }
        return value;
    }

    /** The saved choice; it becomes active after a restart. */
    public static boolean isMaterialUiSelected() {
        return prefs().getBoolean("material_ui", false);
    }

    public static void setMaterialUi(boolean value) {
        isMaterialUi();
        prefs().edit().putBoolean("material_ui", value).commit();
    }

    public static final int THEME_NONE = 0, THEME_BLACK = 1, THEME_BLUE = 2, THEME_GOLD = 3, THEME_PARIS = 4;
    private static volatile int colorTheme = -1;

    /** Feathgram color theme, THEME_*. */
    public static int getColorTheme() {
        int value = colorTheme;
        if (value < 0) {
            value = prefs().getInt("color_theme", isBlackThemeEnabled() ? THEME_BLACK : THEME_NONE);
            colorTheme = value;
        }
        return value;
    }

    public static void setColorTheme(int value) {
        colorTheme = value;
        prefs().edit().putInt("color_theme", value).apply();
    }

    public static boolean isDiscordUi() {
        return prefs().getBoolean("discordUi", false);
    }

    public static void setDiscordUi(boolean enabled) {
        prefs().edit().putBoolean("discordUi", enabled).apply();
    }

    public static boolean isChatBoltsEnabled() {
        return prefs().getBoolean("chat_bolts", false);
    }

    public static void setChatBoltsEnabled(boolean enabled) {
        prefs().edit().putBoolean("chat_bolts", enabled).apply();
    }

    public static boolean isStarsEnabled() {
        return prefs().getBoolean("stars", false);
    }

    public static void setStarsEnabled(boolean enabled) {
        prefs().edit().putBoolean("stars", enabled).apply();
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

    // ---- profile style: avatar frame, nick color / font / effects ----
    private static final String KEY_NICK_COLOR = "nick_color";
    private static final String KEY_NICK_FONT = "nick_font";
    private static final String KEY_NICK_FX_ON = "nick_fx_on";
    private static final String KEY_NICK_FX = "nick_fx";
    private static final String KEY_AVATAR_FRAME = "avatar_frame";

    public static final int[] NICK_FONT_RES = {
            R.font.fredoka_bold, R.font.nick_inter, R.font.nick_montserrat,
            R.font.nick_archivo, R.font.nick_rubik, R.font.nick_poppins
    };
    public static final String[] NICK_FONT_NAMES = {"Fredoka", "Inter", "Montserrat", "Archivo", "Rubik", "Poppins"};
    private static final Typeface[] nickTypefaces = new Typeface[NICK_FONT_RES.length];

    /** Index in FeathNick.COLORS, FeathNick.COLOR_GRADIENT for iridescent, or -1 for the default color. */
    public static int getNickColor() {
        return prefs().getInt(KEY_NICK_COLOR, -1);
    }

    public static void setNickColor(int value) {
        prefs().edit().putInt(KEY_NICK_COLOR, value).apply();
    }

    /** Index in NICK_FONT_NAMES or -1 for the default font. */
    public static int getNickFont() {
        return prefs().getInt(KEY_NICK_FONT, -1);
    }

    public static void setNickFont(int value) {
        prefs().edit().putInt(KEY_NICK_FONT, value).apply();
    }

    public static boolean isNickFxEnabled() {
        return prefs().getBoolean(KEY_NICK_FX_ON, false);
    }

    public static void setNickFxEnabled(boolean value) {
        prefs().edit().putBoolean(KEY_NICK_FX_ON, value).apply();
    }

    /** Bit mask of FeathNick.FX_* flags. */
    public static int getNickFx() {
        return prefs().getInt(KEY_NICK_FX, 0);
    }

    public static void setNickFx(int value) {
        prefs().edit().putInt(KEY_NICK_FX, value).apply();
    }

    public static int getAvatarFrame() {
        return prefs().getInt(KEY_AVATAR_FRAME, 0);
    }

    public static void setAvatarFrame(int value) {
        prefs().edit().putInt(KEY_AVATAR_FRAME, value).apply();
    }

    public static int getProfileBg() {
        return prefs().getInt("profile_bg", 0);
    }

    public static void setProfileBg(int value) {
        prefs().edit().putInt("profile_bg", value).apply();
    }

    /** Avatar on the left, big upper-case nick on the right. */
    public static boolean isSideProfile() {
        return prefs().getBoolean("profile_side", false);
    }

    public static void setSideProfile(boolean value) {
        prefs().edit().putBoolean("profile_side", value).apply();
    }

    public static boolean isBoltsEnabled() {
        return prefs().getBoolean("profile_bolts", false);
    }

    public static void setBoltsEnabled(boolean value) {
        prefs().edit().putBoolean("profile_bolts", value).apply();
    }

    public static boolean isNickStyled() {
        return getNickColor() >= 0 || getNickFont() >= 0 || (isNickFxEnabled() && getNickFx() != 0);
    }

    public static Typeface nickTypeface(int index) {
        if (index < 0 || index >= NICK_FONT_RES.length) {
            return null;
        }
        Typeface t = nickTypefaces[index];
        if (t == null) {
            try {
                t = ResourcesCompat.getFont(ApplicationLoader.applicationContext, NICK_FONT_RES[index]);
            } catch (Throwable ignore) {
            }
            nickTypefaces[index] = t;
        }
        return t;
    }

    private static final String KEY_CATEGORIES = "topic_categories";

    /** Discord-like categories for forum topics. */
    public static boolean isCategoriesEnabled() {
        return prefs().getBoolean(KEY_CATEGORIES, false);
    }

    public static void setCategoriesEnabled(boolean value) {
        prefs().edit().putBoolean(KEY_CATEGORIES, value).apply();
    }
}
