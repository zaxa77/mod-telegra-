package org.telegram.ui;

import android.content.Context;
import android.view.View;

import org.telegram.messenger.FeathCategories;
import org.telegram.messenger.FeathConfig;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/** Rename / delete one category and choose which topics of the group live in it. */
public class FeathgramCategoryEditActivity extends UniversalFragment {

    private static final int ID_RENAME = 1;
    private static final int ID_DELETE = 2;
    private static final int ID_TOPIC_BASE = 100000;

    private final long chatId;
    private final long categoryId;

    public FeathgramCategoryEditActivity(long chatId, long categoryId) {
        this.chatId = chatId;
        this.categoryId = categoryId;
    }

    private FeathCategories.Category find() {
        for (FeathCategories.Category c : FeathCategories.get(currentAccount, chatId)) {
            if (c.id == categoryId) {
                return c;
            }
        }
        return null;
    }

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
        final FeathCategories.Category c = find();
        return c != null ? c.name : FeathConfig.str(R.string.FeathCategoriesTitle);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        final FeathCategories.Category c = find();
        if (c == null) {
            return;
        }
        items.add(UItem.asButton(ID_RENAME, R.drawable.msg_edit, FeathConfig.str(R.string.FeathCategoryRename), c.name));
        items.add(UItem.asButton(ID_DELETE, R.drawable.msg_delete, FeathConfig.str(R.string.FeathCategoryDelete)));
        items.add(UItem.asShadow(null));
        items.add(UItem.asHeader(FeathConfig.str(R.string.FeathCategoryChannels)));
        final ArrayList<TLRPC.TL_forumTopic> topics = getMessagesController().getTopicsController().getTopics(chatId);
        if (topics != null) {
            for (TLRPC.TL_forumTopic topic : topics) {
                items.add(UItem.asCheck(ID_TOPIC_BASE + topic.id, topic.title).setChecked(c.topics.contains(topic.id)));
            }
        }
        items.add(UItem.asShadow(FeathConfig.str(R.string.FeathCategoryHint)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        final FeathCategories.Category c = find();
        if (c == null) {
            return;
        }
        if (item.id == ID_RENAME) {
            FeathgramCategoriesActivity.showNameDialog(this, FeathConfig.str(R.string.FeathCategoryRename), c.name, FeathConfig.str(R.string.FeathCategorySave), name -> {
                FeathCategories.rename(currentAccount, chatId, categoryId, name);
                if (actionBar != null) {
                    actionBar.setTitle(name);
                }
                listView.adapter.update(true);
            });
        } else if (item.id == ID_DELETE) {
            FeathCategories.delete(currentAccount, chatId, categoryId);
            finishFragment();
        } else if (item.id >= ID_TOPIC_BASE) {
            final int topicId = item.id - ID_TOPIC_BASE;
            FeathCategories.assign(currentAccount, chatId, topicId, categoryId, !c.topics.contains(topicId));
            listView.adapter.update(true);
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}
