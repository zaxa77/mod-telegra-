package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;

/** Discord-like category header inside the topics list: chevron, upper-case name, topic count. */
public class FeathCategoryCell extends View {

    private final TextPaint namePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint countPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arrowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrow = new Path();
    private String name = "";
    private String count = "";
    private boolean collapsed;
    public long categoryId;

    public FeathCategoryCell(Context context) {
        super(context);
        namePaint.setTypeface(AndroidUtilities.bold());
        namePaint.setTextSize(AndroidUtilities.dp(13));
        countPaint.setTextSize(AndroidUtilities.dp(13));
        arrowPaint.setStyle(Paint.Style.STROKE);
        arrowPaint.setStrokeCap(Paint.Cap.ROUND);
        arrowPaint.setStrokeJoin(Paint.Join.ROUND);
        arrowPaint.setStrokeWidth(AndroidUtilities.dp(2));
        setWillNotDraw(false);
    }

    public void set(long id, String name, int topics, boolean collapsed) {
        this.categoryId = id;
        this.name = name == null ? "" : name.toUpperCase();
        this.count = String.valueOf(topics);
        this.collapsed = collapsed;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), AndroidUtilities.dp(40));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final int w = getMeasuredWidth(), h = getMeasuredHeight();
        final int bg = Theme.getColor(Theme.key_windowBackgroundGray);
        canvas.drawColor(bg);
        final int gray = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);
        namePaint.setColor(gray);
        countPaint.setColor(gray);
        arrowPaint.setColor(gray);

        final float cx = AndroidUtilities.dp(26), cy = h / 2f;
        final float s = AndroidUtilities.dp(4);
        arrow.reset();
        if (collapsed) {
            arrow.moveTo(cx - s / 2, cy - s);
            arrow.lineTo(cx + s / 2, cy);
            arrow.lineTo(cx - s / 2, cy + s);
        } else {
            arrow.moveTo(cx - s, cy - s / 2);
            arrow.lineTo(cx, cy + s / 2);
            arrow.lineTo(cx + s, cy - s / 2);
        }
        canvas.drawPath(arrow, arrowPaint);

        final float textX = AndroidUtilities.dp(44);
        final float countW = countPaint.measureText(count);
        final float maxW = w - textX - countW - AndroidUtilities.dp(32);
        final CharSequence shown = TextUtils.ellipsize(name, namePaint, Math.max(0, maxW), TextUtils.TruncateAt.END);
        final float baseline = cy - (namePaint.ascent() + namePaint.descent()) / 2f;
        canvas.drawText(shown, 0, shown.length(), textX, baseline, namePaint);
        canvas.drawText(count, w - AndroidUtilities.dp(18) - countW, baseline, countPaint);
    }
}
