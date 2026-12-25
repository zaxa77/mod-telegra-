package org.telegram.ui.ActionBar;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.SparseIntArray;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FeathConfig;
import org.telegram.messenger.R;

/** Feathgram color themes on top of a dark theme: fully black, dark blue, gold and Paris, with their wallpapers. */
public class FeathTheme {

    private static final int BLACK = 0xFF000000;
    /** surfaces darker than this (per channel) are turned black; lighter grays (switches, icons) stay */
    private static final int DARK_LIMIT = 0x26;

    private static Drawable wallpaper;
    private static int wallpaperType = -1;

    private FeathTheme() {
    }

    public static boolean isActive(Theme.ThemeInfo theme) {
        return FeathConfig.getColorTheme() != FeathConfig.THEME_NONE && theme != null && theme.isDark();
    }

    public static synchronized Drawable wallpaper() {
        final int type = FeathConfig.getColorTheme();
        if (wallpaper == null || wallpaperType != type) {
            wallpaperType = type;
            if (type == FeathConfig.THEME_BLUE) {
                wallpaper = gradient(0xFF13234A, 0xFF060B17);
            } else if (type == FeathConfig.THEME_GOLD) {
                wallpaper = gradient(0xFF2B210C, 0xFF080602);
            } else if (type == FeathConfig.THEME_PARIS) {
                wallpaper = new BitmapDrawable(ApplicationLoader.applicationContext.getResources(),
                        BitmapFactory.decodeResource(ApplicationLoader.applicationContext.getResources(), R.drawable.feath_paris));
            } else {
                wallpaper = new ColorDrawable(BLACK);
            }
        }
        return wallpaper;
    }

    private static Drawable gradient(int top, int bottom) {
        final Bitmap bitmap = Bitmap.createBitmap(90, 200, Bitmap.Config.ARGB_8888);
        final Paint paint = new Paint(Paint.DITHER_FLAG);
        paint.setShader(new LinearGradient(0, 0, 0, 200, top, bottom, Shader.TileMode.CLAMP));
        new Canvas(bitmap).drawRect(0, 0, 90, 200, paint);
        return new BitmapDrawable(ApplicationLoader.applicationContext.getResources(), bitmap);
    }

    /** Material 3 Expressive interface: the accent follows the system wallpaper (Android 12+). */
    private static void applyMaterialYou(SparseIntArray colors, boolean dark) {
        if (!FeathConfig.isMaterialUi() || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return;
        }
        final int accent = ApplicationLoader.applicationContext.getColor(android.R.color.system_accent1_500);
        final int[] keys = {
                Theme.key_windowBackgroundWhiteBlueText, Theme.key_windowBackgroundWhiteBlueHeader,
                Theme.key_switchTrackChecked, Theme.key_chats_actionBackground, Theme.key_chats_unreadCounter,
                Theme.key_featuredStickers_addButton, Theme.key_chat_messagePanelSend,
                Theme.key_radioBackgroundChecked
        };
        for (int key : keys) {
            colors.put(key, accent);
        }
        // tinted surfaces from the same wallpaper palette
        final int page = system(dark ? android.R.color.system_neutral1_900 : android.R.color.system_neutral1_50);
        final int card = system(dark ? android.R.color.system_neutral1_800 : android.R.color.system_neutral1_10);
        final int[] pages = {Theme.key_windowBackgroundGray, Theme.key_actionBarDefault};
        for (int key : pages) {
            colors.put(key, page);
        }
        final int[] cards = {Theme.key_windowBackgroundWhite, Theme.key_dialogBackground, Theme.key_chat_messagePanelBackground,
                Theme.key_chats_menuBackground, Theme.key_actionBarDefaultSubmenuBackground, Theme.key_chat_inBubble};
        for (int key : cards) {
            colors.put(key, card);
        }
        colors.put(Theme.key_chat_outBubble, system(dark ? android.R.color.system_accent1_700 : android.R.color.system_accent1_100));
    }

    private static int system(int res) {
        return ApplicationLoader.applicationContext.getColor(res);
    }

    /** Called on a not yet published color table. */
    public static void apply(SparseIntArray colors, Theme.ThemeInfo theme) {
        applyMaterialYou(colors, theme != null && theme.isDark());
        if (!isActive(theme)) {
            return;
        }
        final int type = FeathConfig.getColorTheme();
        if (type == FeathConfig.THEME_BLUE) {
            tint(colors, 0xFF0B1426, 0xFF293B62, 0xFF4C8DFF, 0xFF24529E);
        } else if (type == FeathConfig.THEME_GOLD) {
            tint(colors, 0xFF100C05, 0xFF3D3016, 0xFFD6A93F, 0xFF6B5218);
        } else if (type == FeathConfig.THEME_PARIS) {
            tint(colors, 0xFF15111F, 0xFF3B3252, 0xFFE59BB8, 0xFF7A3F5C);
        } else {
            black(colors);
        }
    }

    /**
     * Recolors a dark theme: dark surfaces go onto the scale base..light, saturated colors
     * (the accents, whatever they were) take the hue of the theme's accent. Text stays.
     */
    private static void tint(SparseIntArray colors, int base, int light, int accent, int outBubble) {
        final float[] hsv = new float[3];
        final float[] target = new float[3];
        Color.colorToHSV(accent, target);
        for (int i = 0, size = colors.size(); i < size; i++) {
            final int color = colors.valueAt(i);
            final int alpha = color >>> 24;
            if (alpha == 0) {
                continue;
            }
            final int max = Math.max(Color.red(color), Math.max(Color.green(color), Color.blue(color)));
            Color.colorToHSV(color, hsv);
            if (max <= 0x50 && alpha == 0xFF) {
                colors.put(colors.keyAt(i), ColorUtils.blendARGB(base, light, Math.max(0f, (max - 0x10) / (float) 0x40)));
            } else if (hsv[1] > 0.35f && hsv[0] >= 180 && hsv[0] <= 250) {
                hsv[0] = target[0];
                hsv[1] = target[1];
                colors.put(colors.keyAt(i), Color.HSVToColor(alpha, hsv));
            }
        }
        colors.put(Theme.key_windowBackgroundWhite, ColorUtils.blendARGB(base, light, 0.3f));
        colors.put(Theme.key_windowBackgroundGray, base);
        colors.put(Theme.key_actionBarDefault, base);
        colors.put(Theme.key_dialogBackground, ColorUtils.blendARGB(base, light, 0.4f));
        colors.put(Theme.key_chat_messagePanelBackground, base);
        colors.put(Theme.key_chat_inBubble, ColorUtils.blendARGB(base, light, 0.65f));
        colors.put(Theme.key_chat_outBubble, outBubble);
        colors.delete(Theme.key_chat_outBubbleGradient1);
        colors.delete(Theme.key_chat_outBubbleGradient2);
        colors.delete(Theme.key_chat_outBubbleGradient3);
        final int[] accents = {
                Theme.key_windowBackgroundWhiteBlueText, Theme.key_windowBackgroundWhiteBlueHeader,
                Theme.key_switchTrackChecked, Theme.key_chats_actionBackground, Theme.key_chats_unreadCounter,
                Theme.key_featuredStickers_addButton, Theme.key_chat_messagePanelSend,
                Theme.key_radioBackgroundChecked
        };
        for (int key : accents) {
            colors.put(key, accent);
        }
        wallpaperKeys(colors, base);
    }

    private static void wallpaperKeys(SparseIntArray colors, int color) {
        colors.put(Theme.key_chat_wallpaper, color);
        colors.put(Theme.key_chat_wallpaper_gradient_to1, color);
        colors.put(Theme.key_chat_wallpaper_gradient_to2, color);
        colors.put(Theme.key_chat_wallpaper_gradient_to3, color);
    }

    private static void black(SparseIntArray colors) {
        for (int i = 0, size = colors.size(); i < size; i++) {
            final int key = colors.keyAt(i);
            if (key == Theme.key_chat_inBubble
                    || key == Theme.key_chat_inBubbleSelected
                    || key == Theme.key_chat_inBubbleSelectedOverlay
                    || key == Theme.key_chat_inBubbleLocationPlaceholder) {
                continue;
            }
            final int color = colors.valueAt(i);
            if ((color >>> 24) == 0xFF && Math.max(Color.red(color), Math.max(Color.green(color), Color.blue(color))) <= DARK_LIMIT) {
                colors.put(key, BLACK);
            }
        }
        colors.put(Theme.key_windowBackgroundWhite, BLACK);
        colors.put(Theme.key_windowBackgroundGray, BLACK);
        colors.put(Theme.key_dialogBackground, BLACK);
        colors.put(Theme.key_actionBarDefault, BLACK);
        colors.put(Theme.key_chat_messagePanelBackground, BLACK);
        wallpaperKeys(colors, BLACK);
    }
}
