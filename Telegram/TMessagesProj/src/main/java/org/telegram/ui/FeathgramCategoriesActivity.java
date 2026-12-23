package org.telegram.ui;

import android.content.Context;
import android.text.InputType;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FeathCategories;
import org.telegram.messenger.FeathConfig;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/** Manage the Discord-like categories of one forum group. */
public class FeathgramCategoriesActivity extends UniversalFragment {

    private static final int ID_NEW = 1;
    private static final int ID_CATEGORY_BASE = 1000;

    private final long chatId;
    private ArrayList<FeathCategories.Category> categories = new ArrayList<>();

    public FeathgramCategoriesActivity(long chatId) {
        this.chatId = chatId;
    }

    /** Small text input dialog shared by the category screens. */
    public static void showNameDialog(BaseFragment fragment, String title, String initial, String positive, androidx.core.util.Consumer<String> callback) {
        final Context context = fragment.getParentActivity();
        if (context == null) {
            return;
        }
        final EditTextBoldCursor edit = new EditTextBoldCursor(context);
        edit.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        edit.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        edit.setHint(FeathConfig.str(R.string.FeathCategoryName));
        edit.setSingleLine(true);
        edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        edit.setText(initial);
        edit.setSelection(edit.length());
        edit.setPadding(0, AndroidUtilities.dp(8), 0, AndroidUtilities.dp(8));
        final AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(title);
        builder.setView(edit);
        builder.setPositiveButton(positive, (dialog, which) -> {
            final String text = edit.getText().toString().trim();
            if (!text.isEmpty()) {
                callback.accept(text);
            }
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        fragment.showDialog(builder.create());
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
        return FeathConfig.str(R.string.FeathCategoriesTitle);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        categories = FeathCategories.get(currentAccount, chatId);
        items.add(UItem.asButton(ID_NEW, R.drawable.msg_add, FeathConfig.str(R.string.FeathCategoryNew)));
        items.add(UItem.asShadow(null));
        if (!categories.isEmpty()) {
            items.add(UItem.asHeader(FeathConfig.str(R.string.FeathCategoryList)));
            for (int i = 0; i < categories.size(); i++) {
                final FeathCategories.Category c = categories.get(i);
                items.add(UItem.asButton(ID_CATEGORY_BASE + i, R.drawable.msg_folders, c.name,
                        String.format(FeathConfig.str(R.string.FeathCategoryCount), c.topics.size())));
            }
        }
        items.add(UItem.asShadow(FeathConfig.str(categories.isEmpty() ? R.string.FeathCategoryEmpty : R.string.FeathCategoryHint)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_NEW) {
            showNameDialog(this, FeathConfig.str(R.string.FeathCategoryNew), "", FeathConfig.str(R.string.FeathCategoryCreate), name -> {
                final FeathCategories.Category c = FeathCategories.create(currentAccount, chatId, name);
                listView.adapter.update(true);
                presentFragment(new FeathgramCategoryEditActivity(chatId, c.id));
            });
        } else if (item.id >= ID_CATEGORY_BASE) {
            final int index = item.id - ID_CATEGORY_BASE;
            if (index < categories.size()) {
                presentFragment(new FeathgramCategoryEditActivity(chatId, categories.get(index).id));
            }
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}
