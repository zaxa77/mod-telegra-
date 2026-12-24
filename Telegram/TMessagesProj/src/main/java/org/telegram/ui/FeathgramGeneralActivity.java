package org.telegram.ui;

import android.content.Context;
import android.view.View;

import org.telegram.messenger.FeathConfig;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/** "General" category of the Feathgram settings. */
public class FeathgramGeneralActivity extends UniversalFragment {

    private static final int ID_SNOW = 1;
    private static final int ID_CATEGORIES = 2;
    private static final int ID_ICON = 3;
    private static final int ID_STARS = 4;
    private static final int ID_ANIM = 5;
    private static final int ID_UI = 6;
    private static final int ID_SNOW_SIZE = 2;
    private static final int ID_SNOW_AMOUNT = 3;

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
        items.add(UItem.asButton(ID_ANIM, FeathConfig.str(R.string.FeathAnimations), animNames()[FeathConfig.getTransition()]));
        items.add(UItem.asButton(ID_UI, FeathConfig.str(R.string.FeathInterface), uiNames()[FeathConfig.isMaterialUiSelected() ? 1 : 0]));
        items.add(UItem.asShadow(FeathConfig.str(R.string.FeathInterfaceInfo)));
        items.add(UItem.asButton(ID_ICON, R.drawable.msg_settings, FeathConfig.str(R.string.FeathIconTitle)));
        items.add(UItem.asShadow(null));
        items.add(UItem.asCheck(ID_CATEGORIES, FeathConfig.str(R.string.FeathCategoriesToggle)).setChecked(FeathConfig.isCategoriesEnabled()));
        items.add(UItem.asShadow(FeathConfig.str(R.string.FeathCategoriesInfo)));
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
    }

    private static CharSequence[] animNames() {
        return new CharSequence[]{"Telegram", "Material (Google)", FeathConfig.str(R.string.FeathAnimSpring), FeathConfig.str(R.string.FeathAnimFade)};
    }

    private static CharSequence[] uiNames() {
        return new CharSequence[]{FeathConfig.str(R.string.FeathUiDefault), "Material 3 Expressive"};
    }

    private void choose(int titleRes, CharSequence[] names, org.telegram.messenger.Utilities.Callback<Integer> done) {
        final AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle(FeathConfig.str(titleRes));
        builder.setItems(names, (dialog, which) -> {
            done.run(which);
            listView.adapter.update(true);
        });
        showDialog(builder.create());
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_ANIM) {
            choose(R.string.FeathAnimations, animNames(), FeathConfig::setTransition);
        } else if (item.id == ID_UI) {
            choose(R.string.FeathInterface, uiNames(), which -> FeathConfig.setMaterialUi(which == 1));
        } else if (item.id == ID_ICON) {
            presentFragment(new FeathgramIconActivity());
        } else if (item.id == ID_CATEGORIES) {
            FeathConfig.setCategoriesEnabled(!FeathConfig.isCategoriesEnabled());
            listView.adapter.update(true);
        } else if (item.id == ID_STARS) {
            FeathConfig.setStarsEnabled(!FeathConfig.isStarsEnabled());
            listView.adapter.update(true);
        } else if (item.id == ID_SNOW) {
            FeathConfig.setSnowEnabled(!FeathConfig.isSnowEnabled());
            listView.adapter.update(true);
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}
