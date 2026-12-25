package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewTreeObserver;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FeathConfig;

/** Behind the profile header: the custom background and the falling lightning bolts. */
public class FeathProfileBackView extends View implements ViewTreeObserver.OnPreDrawListener {

    public interface Header {
        /** Height of the header from the top of the screen. */
        float height();
        /** 1 with the header shown, 0 when it is collapsed or covered by other content. */
        float alpha();
    }

    private static final int BOLTS = 16;

    private final Header header;
    private final FeathBolts falling = new FeathBolts();
    private float height, alpha;
    private int bg;
    private boolean bolts;

    public FeathProfileBackView(Context context, Header header) {
        super(context);
        this.header = header;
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
        final float h = header.height(), a = header.alpha();
        final int newBg = FeathConfig.getProfileBg();
        final boolean newBolts = FeathConfig.isBoltsEnabled();
        if (h != height || a != alpha || newBg != bg || newBolts != bolts) {
            height = h;
            alpha = a;
            bg = newBg;
            bolts = newBolts;
            invalidate();
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (alpha <= 0 || height <= 0) {
            return;
        }
        final float w = getWidth();
        canvas.save();
        canvas.clipRect(0, 0, w, height);
        FeathProfileBg.draw(canvas, bg, w, height, alpha);
        if (bolts) {
            falling.draw(canvas, w, height, AndroidUtilities.dp(420), FeathProfileBg.isSet() ? 0xFFFFFFFF : FeathBolts.GRAY, alpha);
            postInvalidateOnAnimation();
        }
        canvas.restore();
    }
}
