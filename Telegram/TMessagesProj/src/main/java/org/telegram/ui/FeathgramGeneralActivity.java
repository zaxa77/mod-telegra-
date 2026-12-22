package org.telegram.ui;

import android.content.Context;
import android.view.View;

import org.telegram.messenger.FeathConfig;
import org.telegram.messenger.R;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/** "General" category of the Feathgram settings. */
public class FeathgramGeneralActivity extends UniversalFragment {

    private static final int ID_SNOW = 1;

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
        return FeathConfig.str(R.string.FeathGeneral);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asCheck(ID_SNOW, FeathConfig.str(R.string.FeathSnow)).setChecked(FeathConfig.isSnowEnabled()));
        items.add(UItem.asShadow(FeathConfig.str(R.string.FeathSnowInfo)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_SNOW) {
            FeathConfig.setSnowEnabled(!FeathConfig.isSnowEnabled());
            listView.adapter.update(true);
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}
