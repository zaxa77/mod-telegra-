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

/** "Appearance" category of the Feathgram settings. */
public class FeathgramAppearanceActivity extends UniversalFragment {

    private static final int ID_CARD = 100;
    private static final int ID_PROFILE = 1;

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
        return FeathConfig.str(R.string.FeathAppearance);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(FeathConfig.str(R.string.FeathProfileSection)));
        items.add(UItem.asButton(ID_PROFILE, R.drawable.msg_settings, FeathConfig.str(R.string.FeathProfileSettings)));
        items.add(UItem.asButton(ID_CARD, R.drawable.msg_theme, FeathConfig.str(R.string.FeathCardEditor)));
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_CARD) {
            presentFragment(new FeathgramCardActivity());
        } else if (item.id == ID_PROFILE) {
            presentFragment(new FeathgramProfileEditorActivity());
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}
