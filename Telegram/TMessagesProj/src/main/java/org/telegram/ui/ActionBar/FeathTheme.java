package org.telegram.ui.ActionBar;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.util.SparseIntArray;

import org.telegram.messenger.FeathConfig;

/**
 * Feathgram "fully black" mode: every dark surface of a dark theme becomes pure black and the chat
 * wallpaper is a solid black. Incoming message bubbles keep their dark gray so messages stay readable.
 */
public class FeathTheme {

    private static final int BLACK = 0xFF000000;
    /** surfaces darker than this (per channel) are turned black; lighter grays (switches, icons) stay */
    private static final int DARK_LIMIT = 0x26;

    private static ColorDrawable wallpaper;

    private FeathTheme() {
    }

    public static boolean isActive(Theme.ThemeInfo theme) {
        return FeathConfig.isBlackThemeEnabled() && theme != null && theme.isDark();
    }

    public static synchronized Drawable blackWallpaper() {
        if (wallpaper == null) {
            wallpaper = new ColorDrawable(BLACK);
        }
        return wallpaper;
    }

    /** Called on a not yet published color table. */
    public static void apply(SparseIntArray colors, Theme.ThemeInfo theme) {
        if (!isActive(theme)) {
            return;
        }
        final int size = colors.size();
        final int[] keys = new int[size];
        for (int i = 0; i < size; i++) {
            keys[i] = colors.keyAt(i);
        }
        for (int i = 0; i < size; i++) {
            final int key = keys[i];
            if (key == Theme.key_chat_inBubble
                    || key == Theme.key_chat_inBubbleSelected
                    || key == Theme.key_chat_inBubbleSelectedOverlay
                    || key == Theme.key_chat_inBubbleLocationPlaceholder) {
                continue;
            }
            final int color = colors.get(key);
            if ((color >>> 24) != 0xFF) {
                continue;
            }
            if (Math.max(Color.red(color), Math.max(Color.green(color), Color.blue(color))) <= DARK_LIMIT) {
                colors.put(key, BLACK);
            }
        }
        colors.put(Theme.key_windowBackgroundWhite, BLACK);
        colors.put(Theme.key_windowBackgroundGray, BLACK);
        colors.put(Theme.key_dialogBackground, BLACK);
        colors.put(Theme.key_actionBarDefault, BLACK);
        colors.put(Theme.key_chat_messagePanelBackground, BLACK);
        colors.put(Theme.key_chat_wallpaper, BLACK);
        colors.put(Theme.key_chat_wallpaper_gradient_to1, BLACK);
        colors.put(Theme.key_chat_wallpaper_gradient_to2, BLACK);
        colors.put(Theme.key_chat_wallpaper_gradient_to3, BLACK);
    }
}
