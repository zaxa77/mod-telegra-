package org.telegram.ui;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;

/** Feathgram launcher icons: index 0 is the default alias, 1..11 are FeathIcon1..11. */
public class FeathIcons {

    public static final int COUNT = 12;

    public static final int[] PREVIEWS = {
            R.drawable.feathgram_settings_icon,
            R.drawable.feath_icon_1_preview, R.drawable.feath_icon_2_preview, R.drawable.feath_icon_3_preview,
            R.drawable.feath_icon_4_preview, R.drawable.feath_icon_5_preview, R.drawable.feath_icon_6_preview,
            R.drawable.feath_icon_7_preview, R.drawable.feath_icon_8_preview, R.drawable.feath_icon_9_preview,
            R.drawable.feath_icon_10_preview, R.drawable.feath_icon_11_preview
    };

    public static final int[] NAMES = {
            R.string.FeathIconName0, R.string.FeathIconName1, R.string.FeathIconName2, R.string.FeathIconName3,
            R.string.FeathIconName4, R.string.FeathIconName5, R.string.FeathIconName6, R.string.FeathIconName7,
            R.string.FeathIconName8, R.string.FeathIconName9, R.string.FeathIconName10, R.string.FeathIconName11
    };

    private static ComponentName component(Context ctx, int index) {
        return new ComponentName(ctx.getPackageName(), "org.telegram.messenger." + (index == 0 ? "DefaultIcon" : "FeathIcon" + index));
    }

    private static boolean enabledExplicitly(Context ctx, int index) {
        return ctx.getPackageManager().getComponentEnabledSetting(component(ctx, index)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
    }

    /** True when one of the FeathIcon1..11 aliases is the active launcher icon. */
    public static boolean anyFeathEnabled() {
        final Context ctx = ApplicationLoader.applicationContext;
        for (int i = 1; i < COUNT; i++) {
            if (enabledExplicitly(ctx, i)) {
                return true;
            }
        }
        return false;
    }

    public static int current() {
        final Context ctx = ApplicationLoader.applicationContext;
        for (int i = 1; i < COUNT; i++) {
            if (enabledExplicitly(ctx, i)) {
                return i;
            }
        }
        return 0;
    }

    public static void set(int index) {
        final Context ctx = ApplicationLoader.applicationContext;
        final PackageManager pm = ctx.getPackageManager();
        // enable the new alias first so there is always a launcher entry
        pm.setComponentEnabledSetting(component(ctx, index), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
        for (int i = 0; i < COUNT; i++) {
            if (i != index) {
                pm.setComponentEnabledSetting(component(ctx, i), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
            }
        }
        // Telegram's own alternative icons must be off too
        for (LauncherIconController.LauncherIcon icon : LauncherIconController.LauncherIcon.values()) {
            if (icon != LauncherIconController.LauncherIcon.DEFAULT) {
                pm.setComponentEnabledSetting(icon.getComponentName(ctx), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
            }
        }
    }
}
