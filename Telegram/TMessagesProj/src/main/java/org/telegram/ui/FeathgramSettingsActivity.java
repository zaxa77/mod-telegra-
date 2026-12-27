package org.telegram.ui;

import android.app.Activity;
import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FeathConfig;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/** Main screen of the Feathgram mod settings: categories and links. Everything except "General" is a stub for now. */
public class FeathgramSettingsActivity extends UniversalFragment {

    private static final int ID_GENERAL = 1;
    private static final int ID_APPEARANCE = 2;
    private static final int ID_CHATS = 3;
    private static final int ID_PARTICLES = 4;
    private static final int ID_OTHER = 5;
    private static final int ID_DEMO = 20;
    private static final int ID_DISCORD = 21;

    private static final int ID_LINK_CHANNEL = 10;
    private static final int ID_LINK_CHATS = 11;
    private static final int ID_LINK_TRANSLATION = 12;
    private static final int ID_LINK_WEBSITE = 13;

    private HeaderView headerView;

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
        return FeathConfig.str(R.string.FeathSettings);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (headerView == null) {
            headerView = new HeaderView(getContext());
        }
        items.add(UItem.asCustom(headerView, 170));

        items.add(UItem.asHeader(FeathConfig.str(R.string.FeathCategories)));
        items.add(UItem.asButton(ID_GENERAL, R.drawable.msg_settings, FeathConfig.str(R.string.FeathGeneral)));
        items.add(UItem.asButton(ID_APPEARANCE, R.drawable.msg_theme, FeathConfig.str(R.string.FeathAppearance)));
        items.add(UItem.asButton(ID_CHATS, R.drawable.msg_discussion, FeathConfig.str(R.string.FeathChats)));
        items.add(UItem.asButton(ID_PARTICLES, R.drawable.msg_fave, FeathConfig.str(R.string.FeathParticles)));
        items.add(UItem.asButton(ID_OTHER, R.drawable.msg_bots, FeathConfig.str(R.string.FeathOther)));
        items.add(UItem.asButton(ID_DEMO, R.drawable.msg_groups, FeathConfig.str(R.string.FeathDemo)));
        items.add(UItem.asShadow(null));

        items.add(UItem.asCheck(ID_DISCORD, FeathConfig.str(R.string.FeathDiscordUi)).setChecked(FeathConfig.isDiscordUi()));
        items.add(UItem.asShadow(FeathConfig.str(R.string.FeathDiscordUiInfo)));

        items.add(UItem.asHeader(FeathConfig.str(R.string.FeathLinks)));
        items.add(UItem.asButton(ID_LINK_CHANNEL, R.drawable.msg_channel, FeathConfig.str(R.string.FeathLinkChannel), "@Feathgram"));
        items.add(UItem.asButton(ID_LINK_CHATS, R.drawable.msg_groups, FeathConfig.str(R.string.FeathLinkChats), "@FeathForum"));
        items.add(UItem.asButton(ID_LINK_TRANSLATION, R.drawable.msg_translate, FeathConfig.str(R.string.FeathLinkTranslation), "Crowdin"));
        items.add(UItem.asButton(ID_LINK_WEBSITE, R.drawable.msg_language, FeathConfig.str(R.string.FeathLinkWebsite), "feathgram.app"));
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_DISCORD) {
            FeathConfig.setDiscordUi(!FeathConfig.isDiscordUi());
            ((org.telegram.ui.Cells.TextCheckCell) view).setChecked(FeathConfig.isDiscordUi());
            // rebuild the screens underneath so the main one changes right away
            if (parentLayout != null) {
                parentLayout.rebuildAllFragmentViews(false, false);
            }
            return;
        }
        if (item.id == ID_GENERAL) {
            presentFragment(new FeathgramGeneralActivity());
            return;
        }
        if (item.id == ID_APPEARANCE) {
            presentFragment(new FeathgramAppearanceActivity());
            return;
        }
        if (item.id == ID_CHATS) {
            presentFragment(new FeathgramChatsActivity());
            return;
        }
        if (item.id == ID_PARTICLES) {
            presentFragment(new FeathgramParticlesActivity());
            return;
        }
        if (item.id == ID_DEMO) {
            presentFragment(new FeathgramDemoActivity());
            return;
        }
        if (item.id == ID_OTHER) {
            presentFragment(new FeathgramOtherActivity());
            return;
        }
        switch (item.id) {
            case ID_LINK_CHANNEL:
            case ID_LINK_CHATS:
            case ID_LINK_TRANSLATION:
            case ID_LINK_WEBSITE:
                showStub();
                break;
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    private void showStub() {
        final Activity activity = getParentActivity();
        if (activity != null) {
            Toast.makeText(activity, FeathConfig.str(R.string.FeathComingSoon), Toast.LENGTH_SHORT).show();
        }
    }

    private static class HeaderView extends LinearLayout {
        HeaderView(Context context) {
            super(context);
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER_HORIZONTAL);

            final ImageView logo = new ImageView(context);
            logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
            logo.setImageResource(R.drawable.feathgram_logo);
            addView(logo, LayoutHelper.createLinear(84, 84, Gravity.CENTER_HORIZONTAL, 0, 24, 0, 0));

            final TextView title = new TextView(context);
            title.setTypeface(AndroidUtilities.bold());
            title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 26);
            title.setText("Feathgram");
            title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            addView(title, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 14, 0, 0));
        }
    }
}
