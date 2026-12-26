package org.telegram.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FeathConfig;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;
import org.telegram.ui.Wallet.FeathWalletCard;
import org.telegram.ui.Wallet.WalletCard2DView;

import java.util.ArrayList;

/** Editor of the wallet card's look: color, photo and snow, with a live preview without any personal data. */
public class FeathgramCardActivity extends UniversalFragment {

    private static final int ID_PHOTO = 1;
    private static final int ID_SNOW = 2;
    private static final int PICK_PHOTO = 7302;

    private FrameLayout previewContainer;
    private WalletCard2DView preview;
    private HorizontalScrollView colors;

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        previewContainer = null;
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
        return FeathConfig.str(R.string.FeathCardEditor);
    }

    private void build(Context context) {
        previewContainer = new FrameLayout(context);
        preview = new WalletCard2DView(context);
        preview.applyFeathCard();
        previewContainer.addView(preview, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, android.view.Gravity.CENTER, 24, 0, 24, 0));

        colors = new HorizontalScrollView(context);
        colors.setHorizontalScrollBarEnabled(false);
        final LinearLayout row = new LinearLayout(context);
        row.setPadding(AndroidUtilities.dp(12), 0, AndroidUtilities.dp(12), 0);
        for (int color : FeathWalletCard.COLORS) {
            final Dot dot = new Dot(context, color);
            dot.setOnClickListener(v -> {
                FeathWalletCard.setColor(color);
                refresh();
            });
            row.addView(dot, LayoutHelper.createLinear(46, 46, android.view.Gravity.CENTER_VERTICAL, 2, 7, 2, 7));
        }
        colors.addView(row);
    }

    private void refresh() {
        if (preview != null) {
            preview.applyFeathCard();
        }
        if (colors != null) {
            final LinearLayout row = (LinearLayout) colors.getChildAt(0);
            for (int i = 0; i < row.getChildCount(); i++) {
                row.getChildAt(i).invalidate();
            }
        }
        listView.adapter.update(true);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (previewContainer == null) {
            build(getContext());
        }
        items.add(UItem.asHeader(FeathConfig.str(R.string.FeathPreview)));
        items.add(UItem.asCustom(previewContainer, 230));
        items.add(UItem.asShadow(null));
        items.add(UItem.asHeader(FeathConfig.str(R.string.FeathCardColor)));
        items.add(UItem.asCustom(colors, 60));
        items.add(UItem.asShadow(null));
        items.add(UItem.asButton(ID_PHOTO, R.drawable.msg_theme, FeathConfig.str(R.string.FeathCardPhoto)));
        items.add(UItem.asCheck(ID_SNOW, FeathConfig.str(R.string.FeathSnow)).setChecked(FeathWalletCard.isSnow()));
        items.add(UItem.asShadow(FeathConfig.str(R.string.FeathCardInfo)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_SNOW) {
            FeathWalletCard.setSnow(!FeathWalletCard.isSnow());
            refresh();
        } else if (item.id == ID_PHOTO) {
            final Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            try {
                startActivityForResult(intent, PICK_PHOTO);
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode == PICK_PHOTO && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            FeathWalletCard.savePhoto(data.getData(), this::refresh);
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    private static class Dot extends View {
        private final int color;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Dot(Context context, int color) {
            super(context);
            this.color = color;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final float cx = getWidth() / 2f, cy = getHeight() / 2f;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color == 0 ? 0xFF088FEE : color);
            canvas.drawCircle(cx, cy, AndroidUtilities.dp(16), paint);
            if (!FeathWalletCard.isPhoto() && FeathWalletCard.getColor() == color) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(AndroidUtilities.dp(2));
                paint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
                canvas.drawCircle(cx, cy, AndroidUtilities.dp(20), paint);
            }
        }
    }
}
