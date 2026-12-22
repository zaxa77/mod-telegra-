package org.telegram.ui;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.Toast;

import org.telegram.messenger.FeathConfig;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/** "Chats" category of the Feathgram settings: black theme and the Fredoka font. */
public class FeathgramChatsActivity extends UniversalFragment {

    private static final int ID_BLACK = 1;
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
        items.add(UItem.asCheck(ID_BLACK, FeathConfig.str(R.string.FeathBlackTheme)).setChecked(FeathConfig.isBlackThemeEnabled()));
        items.add(UItem.asShadow(FeathConfig.str(R.string.FeathBlackThemeInfo)));
        items.add(UItem.asCheck(ID_FONT, FeathConfig.str(R.string.FeathFredoka)).setChecked(FeathConfig.isFredokaSelected()));
        items.add(UItem.asShadow(FeathConfig.str(R.string.FeathFredokaInfo)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_BLACK) {
            final boolean enable = !FeathConfig.isBlackThemeEnabled();
            FeathConfig.setBlackThemeEnabled(enable);
            final Theme.ThemeInfo active = Theme.getActiveTheme();
            if (enable && (active == null || !active.isDark())) {
                // the black mode needs a dark theme: switch to the built-in Night theme
                final Theme.ThemeInfo night = Theme.getTheme("Night");
                if (night != null) {
                    Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_NONE;
                    Theme.saveAutoNightThemeConfig();
                    Theme.applyTheme(night);
                } else {
                    Theme.refreshThemeColors();
                }
            } else {
                Theme.refreshThemeColors();
            }
            listView.adapter.update(true);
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
