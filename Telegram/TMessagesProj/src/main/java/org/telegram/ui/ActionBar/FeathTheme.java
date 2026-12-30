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
    /** color theme number that follows FeathConfig.THEME_PARIS */
    private static final int THEME_LAVENDER = 5;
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
            } else if (type == THEME_LAVENDER) {
                wallpaper = new ColorDrawable(0xFF1B1A1F);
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
        } else if (type == THEME_LAVENDER) {
            lavender(colors);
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

    /** Lavender: black pages, graphite cards, pale outgoing bubbles with dark text. */
    private static void lavender(SparseIntArray colors) {
        final int card = 0xFF1B1A1F;
        final int bubble = 0xFF2D3037;
        final int pale = 0xFFDCE1FF;
        final int accent = 0xFF99A9E4;
        final int ink = 0xFF1B1A1F;
        tint(colors, card, 0xFF3A3D48, accent, pale);
        colors.put(Theme.key_windowBackgroundGray, BLACK);
        colors.put(Theme.key_windowBackgroundWhite, card);
        colors.put(Theme.key_actionBarDefault, card);
        colors.put(Theme.key_dialogBackground, card);
        colors.put(Theme.key_chat_messagePanelBackground, card);
        colors.put(Theme.key_chat_inBubble, bubble);
        colors.put(Theme.key_windowBackgroundWhiteBlueHeader, pale);
        colors.put(Theme.key_windowBackgroundWhiteBlueText, pale);
        colors.put(Theme.key_chats_unreadCounterText, ink);
        colors.put(Theme.key_chats_actionIcon, ink);
        colors.put(Theme.key_featuredStickers_buttonText, ink);
        colors.put(Theme.key_glass_tabSelected, accent);
        colors.put(Theme.key_glass_tabSelectedText, accent);
        // dark content on the pale outgoing bubble
        final int[] text = {
                Theme.key_chat_messageTextOut, Theme.key_chat_outForwardedNameText, Theme.key_chat_outViaBotNameText,
                Theme.key_chat_outReplyNameText, Theme.key_chat_outReplyMessageText, Theme.key_chat_outReplyMediaMessageText,
                Theme.key_chat_outReplyMediaMessageSelectedText, Theme.key_chat_outSiteNameText, Theme.key_chat_outContactNameText,
                Theme.key_chat_outContactPhoneText, Theme.key_chat_outContactPhoneSelectedText, Theme.key_chat_outAudioPerformerText,
                Theme.key_chat_outAudioPerformerSelectedText, Theme.key_chat_outAudioTitleText, Theme.key_chat_outFileNameText,
                Theme.key_chat_outFileInfoText, Theme.key_chat_outFileInfoSelectedText, Theme.key_chat_outVenueInfoText,
                Theme.key_chat_outVenueInfoSelectedText, Theme.key_chat_outAdminText, Theme.key_chat_outAdminSelectedText,
                Theme.key_chat_outPsaNameText, Theme.key_chat_outReactionButtonTextSelected
        };
        for (int key : text) {
            colors.put(key, 0xFF2E3038);
        }
        final int[] details = {
                Theme.key_chat_messageLinkOut, Theme.key_chat_outSentCheck, Theme.key_chat_outSentCheckSelected,
                Theme.key_chat_outSentCheckRead, Theme.key_chat_outSentCheckReadSelected, Theme.key_chat_outSentClock,
                Theme.key_chat_outSentClockSelected, Theme.key_chat_outTimeText, Theme.key_chat_outTimeSelectedText,
                Theme.key_chat_outAudioDurationText, Theme.key_chat_outAudioDurationSelectedText, Theme.key_chat_outViews,
                Theme.key_chat_outViewsSelected, Theme.key_chat_outMenu, Theme.key_chat_outMenuSelected,
                Theme.key_chat_outInstant, Theme.key_chat_outInstantSelected, Theme.key_chat_outPreviewInstantText,
                Theme.key_chat_outReplyLine, Theme.key_chat_outPreviewLine, Theme.key_chat_outLoader,
                Theme.key_chat_outLoaderSelected, Theme.key_chat_outAudioProgress, Theme.key_chat_outAudioSelectedProgress,
                Theme.key_chat_outAudioSeekbarFill, Theme.key_chat_outVoiceSeekbarFill, Theme.key_chat_outFileProgress,
                Theme.key_chat_outFileProgressSelected, Theme.key_chat_outFileBackground, Theme.key_chat_outFileBackgroundSelected,
                Theme.key_chat_outContactBackground
        };
        for (int key : details) {
            colors.put(key, 0xFF4D5A92);
        }
        colors.put(Theme.key_chat_outBubbleSelected, 0xFFC5CCF5);
        colors.put(Theme.key_chat_outAudioSeekbar, 0x554D5A92);
        colors.put(Theme.key_chat_outVoiceSeekbar, 0x554D5A92);
        colors.put(Theme.key_chat_outAudioCacheSeekbar, 0x774D5A92);
        colors.put(Theme.key_chat_outMediaIcon, pale);
        colors.put(Theme.key_chat_outContactIcon, pale);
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
