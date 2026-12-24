package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewTreeObserver;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FeathConfig;

import java.util.Random;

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
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path bolt = new Path();
    private final float[] seeds = new float[BOLTS * 4];
    private float height, alpha;
    private int bg;
    private boolean bolts;

    public FeathProfileBackView(Context context, Header header) {
        super(context);
        this.header = header;
        final Random random = new Random(7);
        for (int i = 0; i < seeds.length; i++) {
            seeds[i] = random.nextFloat();
        }
        // the shape of the picture the user sent, centred, one unit high
        final float[] p = {717, 493, 708, 541, 751, 543, 687, 619, 696, 571, 654, 569};
        for (int i = 0; i < p.length; i += 2) {
            final float x = (p[i] - 702.5f) / 126f, y = (p[i + 1] - 556f) / 126f;
            if (i == 0) {
                bolt.moveTo(x, y);
            } else {
                bolt.lineTo(x, y);
            }
        }
        bolt.close();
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
            final boolean onBg = FeathProfileBg.isSet();
            final float time = (SystemClock.elapsedRealtime() % 3_600_000L) / 1000f;
            final float area = AndroidUtilities.dp(420);
            paint.setColor(onBg ? 0xFFFFFFFF : 0xFF6E6F74);
            for (int i = 0; i < BOLTS; i++) {
                final float size = AndroidUtilities.dp(12 + 16 * seeds[i * 4 + 1]);
                final float speed = AndroidUtilities.dp(70 + 110 * seeds[i * 4 + 2]);
                final float y = (seeds[i * 4 + 3] * area + time * speed) % area - size;
                if (y - size > height) {
                    continue;
                }
                paint.setAlpha((int) ((90 + 120 * seeds[i * 4 + 1]) * alpha));
                canvas.save();
                canvas.translate(w * (i + seeds[i * 4]) / BOLTS, y);
                canvas.scale(size, size);
                canvas.drawPath(bolt, paint);
                canvas.restore();
            }
            postInvalidateOnAnimation();
        }
        canvas.restore();
    }
}
