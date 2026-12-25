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

/** Falling snow, stars and lightning in chats. */
public class FeathgramParticlesActivity extends UniversalFragment {

    private static final int ID_SNOW = 1;
    private static final int ID_STARS = 2;
    private static final int ID_BOLTS = 3;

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
        return FeathConfig.str(R.string.FeathParticles);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asCheck(ID_SNOW, FeathConfig.str(R.string.FeathSnow)).setChecked(FeathConfig.isSnowEnabled()));
        items.add(UItem.asShadow(FeathConfig.str(R.string.FeathSnowInfo)));
        if (FeathConfig.isSnowEnabled()) {
            items.add(UItem.asHeader(FeathConfig.str(R.string.FeathSnowSize)));
            items.add(UItem.asIntSlideView(
                0,
                1, FeathConfig.getSnowSize(), 100,
                val -> val + "%",
                val -> FeathConfig.setSnowSize(val)
            ));
            items.add(UItem.asShadow(null));
            items.add(UItem.asHeader(FeathConfig.str(R.string.FeathSnowAmount)));
            items.add(UItem.asIntSlideView(
                0,
                1, FeathConfig.getSnowAmount(), 100,
                val -> val + "%",
                val -> FeathConfig.setSnowAmount(val)
            ));
            items.add(UItem.asShadow(null));
        }
        items.add(UItem.asCheck(ID_STARS, FeathConfig.str(R.string.FeathStars)).setChecked(FeathConfig.isStarsEnabled()));
        items.add(UItem.asShadow(FeathConfig.str(R.string.FeathStarsInfo)));
        items.add(UItem.asCheck(ID_BOLTS, FeathConfig.str(R.string.FeathBolts)).setChecked(FeathConfig.isChatBoltsEnabled()));
        items.add(UItem.asShadow(FeathConfig.str(R.string.FeathChatBoltsInfo)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_SNOW) {
            FeathConfig.setSnowEnabled(!FeathConfig.isSnowEnabled());
        } else if (item.id == ID_STARS) {
            FeathConfig.setStarsEnabled(!FeathConfig.isStarsEnabled());
        } else if (item.id == ID_BOLTS) {
            FeathConfig.setChatBoltsEnabled(!FeathConfig.isChatBoltsEnabled());
        }
        listView.adapter.update(true);
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}
