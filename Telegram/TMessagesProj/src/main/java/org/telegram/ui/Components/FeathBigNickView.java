package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewTreeObserver;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Emoji;
import org.telegram.messenger.FeathConfig;

import java.util.Locale;

/** Big upper-case nick to the right of the avatar, filling the rest of the screen width. */
public class FeathBigNickView extends View implements ViewTreeObserver.OnPreDrawListener {

    public interface Source {
        /** 0..1: how much of the side layout is shown. */
        float factor();
        CharSequence name();
        CharSequence status();
        /** Text color when there is no custom background. */
        int textColor();
    }

    private final View avatar;
    private final Source source;
    private final TextPaint namePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint statusPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final int[] own = new int[2];
    private final int[] target = new int[2];
    private float factor, left, centerY;
    private String name = "", status = "";

    public FeathBigNickView(Context context, View avatar, Source source) {
        super(context);
        this.avatar = avatar;
        this.source = source;
        statusPaint.setTextSize(AndroidUtilities.dp(14));
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(this);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(this);
        super.onDetachedFromWindow();
    }

    @Override
    public boolean onPreDraw() {
        final float f = source.factor();
        float newLeft = left, newCenter = centerY;
        String newName = name, newStatus = status;
        if (f > 0) {
            getLocationInWindow(own);
            avatar.getLocationInWindow(target);
            final float scale = avatar.getScaleX();
            newLeft = target[0] - own[0] + avatar.getWidth() * scale + AndroidUtilities.dp(18);
            newCenter = target[1] - own[1] + avatar.getHeight() * avatar.getScaleY() / 2f;
            final CharSequence n = source.name(), s = source.status();
            newName = n == null ? "" : n.toString().toUpperCase(Locale.getDefault());
            newStatus = s == null ? "" : s.toString();
        }
        if (f != factor || newLeft != left || newCenter != centerY || !TextUtils.equals(newName, name) || !TextUtils.equals(newStatus, status)) {
            factor = f;
            left = newLeft;
            centerY = newCenter;
            name = newName;
            status = newStatus;
            invalidate();
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final float available = getWidth() - left - AndroidUtilities.dp(12);
        if (factor <= 0 || available <= 0 || name.isEmpty()) {
            return;
        }
        final int font = FeathConfig.getNickFont();
        namePaint.setTypeface(font >= 0 ? FeathConfig.nickTypeface(font) : AndroidUtilities.bold());
        namePaint.setTextSize(AndroidUtilities.dp(100));
        final float at100 = Math.max(1f, namePaint.measureText(name));
        final float size = Math.max(AndroidUtilities.dp(24), Math.min(AndroidUtilities.dp(54), AndroidUtilities.dp(100) * available / at100));
        namePaint.setTextSize(size);
        final boolean onBg = FeathProfileBg.isSet();
        namePaint.setColor(onBg ? 0xFFFFFFFF : source.textColor());
        statusPaint.setColor(onBg ? 0xFFFFFFFF : source.textColor());

        CharSequence text = TextUtils.ellipsize(name, namePaint, available, TextUtils.TruncateAt.END);
        text = Emoji.replaceEmoji(text, namePaint.getFontMetricsInt(), false);
        final android.text.StaticLayout layout = new android.text.StaticLayout(text, namePaint, (int) Math.ceil(namePaint.measureText(name) + size), android.text.Layout.Alignment.ALIGN_NORMAL, 1f, 0f, false);
        final float width = Math.min(available, layout.getLineWidth(0));
        final float top = centerY - layout.getHeight() / 2f - AndroidUtilities.dp(8);

        canvas.saveLayerAlpha(0, 0, getWidth(), getHeight(), (int) (255 * factor), Canvas.ALL_SAVE_FLAG);
        canvas.save();
        canvas.translate(left, top);
        final boolean animated = FeathNick.drawStyled(canvas, layout.getPaint(), width, 0f, () -> layout.draw(canvas));
        canvas.restore();
        statusPaint.setAlpha(170);
        final CharSequence line = TextUtils.ellipsize(status, statusPaint, available, TextUtils.TruncateAt.END);
        canvas.drawText(line, 0, line.length(), left, top + layout.getHeight() + AndroidUtilities.dp(14), statusPaint);
        canvas.restore();
        if (animated) {
            postInvalidateOnAnimation();
        }
    }
}
