package org.telegram.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;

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

/** Pick the launcher icon of the app. */
public class FeathgramIconActivity extends UniversalFragment {

    private LinearLayout grid;
    private final ArrayList<IconCell> cells = new ArrayList<>();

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
        return FeathConfig.str(R.string.FeathIconTitle);
    }

    private void buildGrid(Context context) {
        grid = new LinearLayout(context);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(8), AndroidUtilities.dp(8), AndroidUtilities.dp(8));
        final int perRow = 4;
        for (int r = 0; r < FeathIcons.COUNT / perRow; r++) {
            final LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < perRow; c++) {
                final int index = r * perRow + c;
                final IconCell cell = new IconCell(context, index);
                cell.setOnClickListener(v -> {
                    if (FeathIcons.current() != index) {
                        FeathIcons.set(index);
                        android.widget.Toast.makeText(context, FeathConfig.str(R.string.FeathIconChanged), android.widget.Toast.LENGTH_SHORT).show();
                    }
                    for (IconCell other : cells) {
                        other.invalidate();
                    }
                });
                cells.add(cell);
                row.addView(cell, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
            }
            grid.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (grid == null) {
            buildGrid(getContext());
        }
        items.add(UItem.asCustom(grid, FeathIcons.COUNT / 4 * 112 + 16));
        items.add(UItem.asShadow(FeathConfig.str(R.string.FeathIconInfo)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    /** Icon preview with its name; a ring marks the active one. */
    private static class IconCell extends View {
        private final int index;
        private final Drawable icon;
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final String name;

        IconCell(Context context, int index) {
            super(context);
            this.index = index;
            icon = ContextCompat.getDrawable(context, FeathIcons.PREVIEWS[index]);
            name = FeathConfig.str(FeathIcons.NAMES[index]);
            text.setTextSize(AndroidUtilities.dp(12));
            text.setTextAlign(Paint.Align.CENTER);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(AndroidUtilities.dp(2.5f));
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), AndroidUtilities.dp(112));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final float w = getMeasuredWidth();
            final int size = AndroidUtilities.dp(64);
            final int left = (int) (w - size) / 2, top = AndroidUtilities.dp(10);
            if (icon != null) {
                icon.setBounds(left, top, left + size, top + size);
                icon.draw(canvas);
            }
            if (FeathIcons.current() == index) {
                ring.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
                final float pad = AndroidUtilities.dp(5);
                rect.set(left - pad, top - pad, left + size + pad, top + size + pad);
                canvas.drawRoundRect(rect, AndroidUtilities.dp(20), AndroidUtilities.dp(20), ring);
            }
            text.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            final CharSequence shown = TextUtils.ellipsize(name, text, w - AndroidUtilities.dp(8), TextUtils.TruncateAt.END);
            canvas.drawText(shown, 0, shown.length(), w / 2f, top + size + AndroidUtilities.dp(26), text);
        }
    }
}
