package org.telegram.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.text.TextPaint;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FeathConfig;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.FeathNick;
import org.telegram.ui.Components.FeathProfileBg;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/** Profile style editor: avatar frame, nick color, font and effects with a live preview. */
public class FeathgramProfileEditorActivity extends UniversalFragment {

    private static final int ID_FX_TOGGLE = 1;
    private static final int ID_SIDE_TOGGLE = 2;
    private static final int ID_BOLTS_TOGGLE = 3;
    private static final int PICK_BG = 7301;
    private static final int FRAME_COUNT = FeathNick.FRAME_COUNT;

    private PreviewView previewView;
    private HorizontalScrollView frameScroll, colorScroll, fontScroll, fxScroll, bgScroll;
    private final ArrayList<OptionView> options = new ArrayList<>();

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
        return FeathConfig.str(R.string.FeathProfileSettings);
    }

    private HorizontalScrollView buildRow(Context context, int kind, int count, int[] fixedIds) {
        final HorizontalScrollView scroll = new HorizontalScrollView(context);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        final LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(AndroidUtilities.dp(12), 0, AndroidUtilities.dp(12), 0);
        for (int i = 0; i < count; i++) {
            final int value = fixedIds != null ? fixedIds[i] : i;
            final OptionView option = new OptionView(context, kind, value);
            option.setOnClickListener(v -> onOption((OptionView) v));
            options.add(option);
            row.addView(option, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL, 4, 0, 4, 0));
        }
        scroll.addView(row, new HorizontalScrollView.LayoutParams(LayoutHelper.WRAP_CONTENT, LayoutHelper.MATCH_PARENT));
        return scroll;
    }

    private void onOption(OptionView v) {
        switch (v.kind) {
            case OptionView.BG:
                if (v.value == FeathProfileBg.PHOTO) {
                    final Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                    intent.setType("image/*");
                    try {
                        startActivityForResult(intent, PICK_BG);
                    } catch (Exception e) {
                        FileLog.e(e);
                    }
                } else {
                    FeathConfig.setProfileBg(v.value);
                }
                break;
            case OptionView.FRAME:
                FeathConfig.setAvatarFrame(v.value);
                break;
            case OptionView.COLOR:
                FeathConfig.setNickColor(FeathConfig.getNickColor() == v.value ? -1 : v.value);
                break;
            case OptionView.FONT:
                FeathConfig.setNickFont(FeathConfig.getNickFont() == v.value ? -1 : v.value);
                break;
            case OptionView.FX:
                if (FeathConfig.isNickFxEnabled()) {
                    FeathConfig.setNickFx(FeathConfig.getNickFx() ^ v.value);
                }
                break;
        }
        refreshAll();
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode == PICK_BG && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            FeathProfileBg.savePhoto(data.getData(), this::refreshAll);
        }
    }

    private void refreshAll() {
        for (int i = 0; i < options.size(); i++) {
            options.get(i).invalidate();
        }
        if (previewView != null) {
            previewView.invalidate();
        }
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        final Context context = getContext();
        if (previewView == null) {
            previewView = new PreviewView(context);
            frameScroll = buildRow(context, OptionView.FRAME, FRAME_COUNT, null);
            final int[] colorIds = new int[FeathNick.COLORS.length + 1];
            for (int i = 0; i < colorIds.length; i++) {
                colorIds[i] = i;
            }
            colorScroll = buildRow(context, OptionView.COLOR, colorIds.length, colorIds);
            fontScroll = buildRow(context, OptionView.FONT, FeathConfig.NICK_FONT_NAMES.length, null);
            fxScroll = buildRow(context, OptionView.FX, 4, new int[]{FeathNick.FX_GLOW, FeathNick.FX_OUTLINE, FeathNick.FX_SHADOW, FeathNick.FX_SHIMMER});
            bgScroll = buildRow(context, OptionView.BG, FeathProfileBg.FIRST_PRESET + FeathProfileBg.PRESETS.length, null);
        }
        items.add(UItem.asHeader(FeathConfig.str(R.string.FeathPreview)));
        items.add(UItem.asCustom(previewView, 110));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(FeathConfig.str(R.string.FeathProfileBackground)));
        items.add(UItem.asCustom(bgScroll, 60));
        items.add(UItem.asCheck(ID_SIDE_TOGGLE, FeathConfig.str(R.string.FeathSideProfile)).setChecked(FeathConfig.isSideProfile()));
        items.add(UItem.asCheck(ID_BOLTS_TOGGLE, FeathConfig.str(R.string.FeathBolts)).setChecked(FeathConfig.isBoltsEnabled()));
        items.add(UItem.asShadow(FeathConfig.str(R.string.FeathBackgroundInfo)));

        items.add(UItem.asHeader(FeathConfig.str(R.string.FeathAvatarFrame)));
        items.add(UItem.asCustom(frameScroll, 84));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(FeathConfig.str(R.string.FeathNickColor)));
        items.add(UItem.asCustom(colorScroll, 60));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(FeathConfig.str(R.string.FeathNickFont)));
        items.add(UItem.asCustom(fontScroll, 60));
        items.add(UItem.asShadow(null));

        items.add(UItem.asCheck(ID_FX_TOGGLE, FeathConfig.str(R.string.FeathNickEffects)).setChecked(FeathConfig.isNickFxEnabled()));
        items.add(UItem.asCustom(fxScroll, 60));
        items.add(UItem.asShadow(FeathConfig.str(R.string.FeathNickInfo)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_SIDE_TOGGLE) {
            FeathConfig.setSideProfile(!FeathConfig.isSideProfile());
            listView.adapter.update(true);
        } else if (item.id == ID_BOLTS_TOGGLE) {
            FeathConfig.setBoltsEnabled(!FeathConfig.isBoltsEnabled());
            listView.adapter.update(true);
        } else if (item.id == ID_FX_TOGGLE) {
            FeathConfig.setNickFxEnabled(!FeathConfig.isNickFxEnabled());
            listView.adapter.update(true);
            refreshAll();
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    private static int textColor() {
        return Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
    }

    private static int accent() {
        return Theme.getColor(Theme.key_windowBackgroundWhiteBlueText);
    }

    private static int tileColor() {
        return ColorUtils.blendARGB(Theme.getColor(Theme.key_windowBackgroundWhite), textColor(), 0.1f);
    }

    /** Preview card: avatar with the frame, the styled nick and the online line. */
    private static class PreviewView extends View {
        private final TextPaint nickPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint statusPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Paint avatarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private static final String NICK = "Feathgram";

        private final Runnable nextFrame = this::invalidate;

        PreviewView(Context context) {
            super(context);
            nickPaint.setTextSize(AndroidUtilities.dp(26));
            statusPaint.setTextSize(AndroidUtilities.dp(15));
            avatarPaint.setColor(0xFF5E5E63);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final float cy = getMeasuredHeight() / 2f;
            final float r = AndroidUtilities.dp(34);
            final float cx = AndroidUtilities.dp(24) + r;
            FeathProfileBg.draw(canvas, FeathConfig.getProfileBg(), getMeasuredWidth(), getMeasuredHeight(), 1f);
            final boolean onBg = FeathProfileBg.isSet();
            canvas.drawCircle(cx, cy, r, avatarPaint);
            if (FeathNick.drawFrame(canvas, FeathConfig.getAvatarFrame(), cx, cy, r, 1f, true)) {
                removeCallbacks(nextFrame);
                postDelayed(nextFrame, FeathNick.FRAME_DELAY);
            }

            final int font = FeathConfig.getNickFont();
            nickPaint.setTypeface(font >= 0 ? FeathConfig.nickTypeface(font) : AndroidUtilities.bold());
            nickPaint.setColor(onBg ? 0xFFFFFFFF : textColor());
            statusPaint.setColor(onBg ? 0xCCFFFFFF : Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            final float tx = cx + r + AndroidUtilities.dp(18);
            final float ty = cy - AndroidUtilities.dp(2);
            final float width = nickPaint.measureText(NICK);
            final boolean animated = FeathNick.drawStyled(canvas, nickPaint, width, 0f, () -> canvas.drawText(NICK, tx, ty, nickPaint));
            canvas.drawText(FeathConfig.str(R.string.FeathOnline), tx, cy + AndroidUtilities.dp(22), statusPaint);
            if (animated) {
                postInvalidateOnAnimation();
            }
        }
    }

    /** One selectable tile: avatar frame, color dot, font chip or effect chip. */
    private static class OptionView extends View {
        static final int FRAME = 0, COLOR = 1, FONT = 2, FX = 3, BG = 4;

        final int kind;
        final int value;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private String label;
        private int width;
        private int height;

        OptionView(Context context, int kind, int value) {
            super(context);
            this.kind = kind;
            this.value = value;
            textPaint.setTextSize(AndroidUtilities.dp(15));
            switch (kind) {
                case FRAME:
                    width = height = AndroidUtilities.dp(68);
                    break;
                case BG:
                case COLOR:
                    width = height = AndroidUtilities.dp(42);
                    break;
                case FONT:
                    label = FeathConfig.NICK_FONT_NAMES[value];
                    textPaint.setTypeface(FeathConfig.nickTypeface(value));
                    width = (int) textPaint.measureText(label) + AndroidUtilities.dp(32);
                    height = AndroidUtilities.dp(40);
                    break;
                default:
                    label = FeathConfig.str(fxLabel(value));
                    width = (int) textPaint.measureText(label) + AndroidUtilities.dp(32);
                    height = AndroidUtilities.dp(40);
                    break;
            }
        }

        private static int fxLabel(int fx) {
            switch (fx) {
                case FeathNick.FX_GLOW:
                    return R.string.FeathFxGlow;
                case FeathNick.FX_OUTLINE:
                    return R.string.FeathFxOutline;
                case FeathNick.FX_SHADOW:
                    return R.string.FeathFxShadow;
                default:
                    return R.string.FeathFxShimmer;
            }
        }

        private boolean isChosen() {
            switch (kind) {
                case BG:
                    return FeathConfig.getProfileBg() == value;
                case FRAME:
                    return FeathConfig.getAvatarFrame() == value;
                case COLOR:
                    return FeathConfig.getNickColor() == value;
                case FONT:
                    return FeathConfig.getNickFont() == value;
                default:
                    return FeathConfig.isNickFxEnabled() && (FeathConfig.getNickFx() & value) != 0;
            }
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(width, height);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            return super.onTouchEvent(event);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final boolean chosen = isChosen();
            final float w = getMeasuredWidth(), h = getMeasuredHeight();
            switch (kind) {
                case BG: {
                    rect.set(0, 0, w, h);
                    canvas.save();
                    final Path clip = new Path();
                    clip.addRoundRect(rect, AndroidUtilities.dp(12), AndroidUtilities.dp(12), Path.Direction.CW);
                    canvas.clipPath(clip);
                    canvas.drawColor(tileColor());
                    FeathProfileBg.draw(canvas, value, w, h, 1f);
                    canvas.restore();
                    if (value == FeathProfileBg.NONE || value == FeathProfileBg.PHOTO) {
                        textPaint.setColor(value == FeathProfileBg.PHOTO && FeathProfileBg.file().exists() ? 0xFFFFFFFF : textColor());
                        textPaint.setTextSize(AndroidUtilities.dp(22));
                        final String mark = value == FeathProfileBg.NONE ? "\u00d7" : "+";
                        canvas.drawText(mark, (w - textPaint.measureText(mark)) / 2f, h / 2f - (textPaint.ascent() + textPaint.descent()) / 2f, textPaint);
                    }
                    if (chosen) {
                        paint.setStyle(Paint.Style.STROKE);
                        paint.setStrokeWidth(AndroidUtilities.dp(2));
                        paint.setColor(accent());
                        rect.inset(AndroidUtilities.dp(1), AndroidUtilities.dp(1));
                        canvas.drawRoundRect(rect, AndroidUtilities.dp(11), AndroidUtilities.dp(11), paint);
                    }
                    break;
                }
                case FRAME: {
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(tileColor());
                    rect.set(0, 0, w, h);
                    canvas.drawRoundRect(rect, AndroidUtilities.dp(14), AndroidUtilities.dp(14), paint);
                    if (chosen) {
                        paint.setStyle(Paint.Style.STROKE);
                        paint.setStrokeWidth(AndroidUtilities.dp(2));
                        paint.setColor(accent());
                        rect.inset(AndroidUtilities.dp(1), AndroidUtilities.dp(1));
                        canvas.drawRoundRect(rect, AndroidUtilities.dp(13), AndroidUtilities.dp(13), paint);
                    }
                    final float r = AndroidUtilities.dp(23);
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(0xFF5E5E63);
                    canvas.drawCircle(w / 2f, h / 2f, r, paint);
                    FeathNick.drawFrame(canvas, value, w / 2f, h / 2f, r, 1f, false);
                    break;
                }
                case COLOR: {
                    final float r = AndroidUtilities.dp(15);
                    paint.setStyle(Paint.Style.FILL);
                    if (value == FeathNick.COLOR_GRADIENT) {
                        paint.setShader(new SweepGradient(w / 2f, h / 2f,
                                new int[]{0xFFFF7EB6, 0xFFB57CFF, 0xFF5AA9FF, 0xFF6EE7B7, 0xFFFFD66E, 0xFFFF7EB6}, null));
                    } else {
                        paint.setColor(FeathNick.COLORS[value]);
                    }
                    canvas.drawCircle(w / 2f, h / 2f, r, paint);
                    paint.setShader(null);
                    if (value == 6) {
                        paint.setStyle(Paint.Style.STROKE);
                        paint.setStrokeWidth(AndroidUtilities.dp(1));
                        paint.setColor(0x55FFFFFF);
                        canvas.drawCircle(w / 2f, h / 2f, r, paint);
                    }
                    if (chosen) {
                        paint.setStyle(Paint.Style.STROKE);
                        paint.setStrokeWidth(AndroidUtilities.dp(2));
                        paint.setColor(accent());
                        canvas.drawCircle(w / 2f, h / 2f, r + AndroidUtilities.dp(4), paint);
                    }
                    break;
                }
                default: {
                    final boolean enabled = kind != FX || FeathConfig.isNickFxEnabled();
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(chosen ? accent() : tileColor());
                    paint.setAlpha(enabled ? 255 : 110);
                    rect.set(0, 0, w, h);
                    canvas.drawRoundRect(rect, h / 2f, h / 2f, paint);
                    textPaint.setColor(chosen ? 0xFFFFFFFF : textColor());
                    textPaint.setAlpha(enabled ? 255 : 110);
                    final float baseline = h / 2f - (textPaint.ascent() + textPaint.descent()) / 2f;
                    canvas.drawText(label, (w - textPaint.measureText(label)) / 2f, baseline, textPaint);
                    break;
                }
            }
        }
    }
}
