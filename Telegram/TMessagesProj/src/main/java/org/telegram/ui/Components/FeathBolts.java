package org.telegram.ui.Components;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;

import org.telegram.messenger.AndroidUtilities;

import java.util.Random;

/** The falling lightning bolts, shared by the profile header and the chats. */
class FeathBolts {

    static final int GRAY = 0xFF6E6F74;
    private static final int BOLTS = 16;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path bolt = new Path();
    private final float[] seeds = new float[BOLTS * 4];

    FeathBolts() {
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

    /** area: the length of one fall; only what is above height gets drawn. */
    void draw(Canvas canvas, float width, float height, float area, int color, float alpha) {
        final float time = (SystemClock.elapsedRealtime() % 3_600_000L) / 1000f;
        paint.setColor(color);
        for (int i = 0; i < BOLTS; i++) {
            final float size = AndroidUtilities.dp(12 + 16 * seeds[i * 4 + 1]);
            final float speed = AndroidUtilities.dp(70 + 110 * seeds[i * 4 + 2]);
            final float y = (seeds[i * 4 + 3] * area + time * speed) % area - size;
            if (y - size > height) {
                continue;
            }
            paint.setAlpha((int) ((90 + 120 * seeds[i * 4 + 1]) * alpha));
            canvas.save();
            canvas.translate(width * (i + seeds[i * 4]) / BOLTS, y);
            canvas.scale(size, size);
            canvas.drawPath(bolt, paint);
            canvas.restore();
        }
    }
}
