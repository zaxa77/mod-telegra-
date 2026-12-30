package org.telegram.ui;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.Toast;

import org.telegram.messenger.FeathConfig;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/** "Chats" category of the Feathgram settings: color theme and the Fredoka font. */
public class FeathgramChatsActivity extends UniversalFragment {

    private static final int ID_THEME = 1;
    private static final int ID_FONT = 2;

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        fragmentView = super.createView(context);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        return fragmentView;
    }

    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return listView;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    protected CharSequence getTitle() {
        return FeathConfig.str(R.string.FeathChats);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asButton(ID_THEME, FeathConfig.str(R.string.FeathColorTheme), themeNames()[FeathConfig.getColorTheme()]));
        items.add(UItem.asShadow(FeathConfig.str(R.string.FeathColorThemeInfo)));
        items.add(UItem.asCheck(ID_FONT, FeathConfig.str(R.string.FeathFredoka)).setChecked(FeathConfig.isFredokaSelected()));
        items.add(UItem.asShadow(FeathConfig.str(R.string.FeathFredokaInfo)));
    }

    private static CharSequence[] themeNames() {
        return new CharSequence[]{
                FeathConfig.str(R.string.FeathUiDefault), FeathConfig.str(R.string.FeathThemeBlack),
                FeathConfig.str(R.string.FeathThemeBlue), FeathConfig.str(R.string.FeathThemeGold),
                FeathConfig.str(R.string.FeathThemeParis), FeathConfig.str(R.string.FeathThemeLavender)
        };
    }

    private void applyColorTheme(int value) {
        FeathConfig.setColorTheme(value);
        final Theme.ThemeInfo active = Theme.getActiveTheme();
        final Theme.ThemeInfo night = Theme.getTheme("Night");
        if (value != FeathConfig.THEME_NONE && (active == null || !active.isDark()) && night != null) {
            // the color themes are built on a dark one
            Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_NONE;
            Theme.saveAutoNightThemeConfig();
            Theme.applyTheme(night);
        } else {
            Theme.refreshThemeColors();
        }
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.didSetNewWallpapper);
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_THEME) {
            final AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
            builder.setTitle(FeathConfig.str(R.string.FeathColorTheme));
            builder.setItems(themeNames(), (dialog, which) -> {
                applyColorTheme(which);
                listView.adapter.update(true);
            });
            showDialog(builder.create());
        } else if (item.id == ID_FONT) {
            FeathConfig.setFredokaEnabled(!FeathConfig.isFredokaSelected());
            final Activity activity = getParentActivity();
            if (activity != null) {
                Toast.makeText(activity, FeathConfig.str(R.string.FeathRestartNeeded), Toast.LENGTH_LONG).show();
            }
            listView.adapter.update(true);
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}
