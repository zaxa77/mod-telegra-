package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

/**
 * Feathgram start animation, drawn over the app while it loads underneath.
 * Keyframes are measured from the reference video (a 1080x1920 frame, center 540x960).
 */
public class FeathSplashView extends View {

    private static final int BACKGROUND = 0xFF1E1F22;
    private static final int TILE = 0xFF414245;
    private static final float FADE_START = 2800f;
    private static final float FADE_END = 3100f;

    // time, size, alpha
    private static final float[][] TILE_KEYS = {
            {0f, 0f, 0f},
            {33f, 126f, 0.17f},
            {67f, 230f, 0.26f},
            {100f, 316f, 0.4f},
            {133f, 384f, 0.57f},
            {167f, 437f, 0.66f},
            {200f, 476f, 0.8f},
            {233f, 503f, 0.97f},
            {267f, 519f, 1f},
            {300f, 526f, 1f},
            {333f, 527f, 1f},
            {367f, 522f, 1f},
            {400f, 514f, 1f},
            {433f, 504f, 1f},
            {467f, 494f, 1f},
            {500f, 485f, 1f},
            {533f, 480f, 1f},
            {1200f, 480f, 1f},
            {1400f, 485f, 1f},
            {1550f, 488f, 1f},
            {1700f, 487f, 1f},
            {1850f, 484f, 1f},
            {2000f, 479f, 1f},
            {2100f, 479f, 1f},
            {2150f, 454f, 1f},
            {2200f, 434f, 1f},
            {2267f, 422f, 1f},
            {2300f, 423f, 1f},
            {2367f, 440f, 1f},
            {2400f, 455f, 1f},
            {2467f, 480f, 1f},
            {2533f, 482f, 1f},
            {2600f, 493f, 0.86f},
            {2667f, 525f, 0.66f},
            {2733f, 584f, 0.51f},
            {2800f, 677f, 0.31f},
            {2867f, 813f, 0.11f},
            {2917f, 860f, 0f}
    };

    // time, center x, center y, scale, alpha
    private static final float[][] TOP_KEYS = {
            {233f, 780f, 775f, 0.35f, 0f},
            {267f, 735f, 812f, 0.6f, 0.15f},
            {300f, 717f, 833f, 0.73f, 0.43f},
            {333f, 669f, 858f, 0.82f, 0.62f},
            {367f, 630f, 879f, 0.88f, 0.77f},
            {400f, 598f, 895f, 0.93f, 0.88f},
            {433f, 573f, 909f, 0.96f, 0.95f},
            {467f, 554f, 918f, 1f, 0.98f},
            {500f, 540f, 926f, 1.02f, 1f},
            {533f, 532f, 930f, 1.03f, 1f},
            {567f, 528f, 933f, 1.04f, 1f},
            {600f, 526f, 934f, 1.04f, 1f},
            {667f, 531f, 931f, 1.03f, 1f},
            {700f, 535f, 929f, 1.03f, 1f},
            {900f, 552f, 920f, 1f, 1f},
            {2200f, 552f, 920f, 1f, 1f},
            {2300f, 556f, 916f, 0.94f, 1f},
            {2333f, 564f, 908f, 0.92f, 1f},
            {2367f, 576f, 893f, 0.89f, 1f},
            {2400f, 593f, 872f, 0.87f, 1f},
            {2433f, 618f, 842f, 0.85f, 1f},
            {2467f, 652f, 802f, 0.83f, 1f},
            {2500f, 695f, 749f, 0.81f, 1f},
            {2533f, 749f, 684f, 0.79f, 1f},
            {2567f, 815f, 604f, 0.77f, 1f},
            {2600f, 894f, 507f, 0.74f, 1f},
            {2633f, 980f, 393f, 0.7f, 1f},
            {2667f, 1070f, 275f, 0.66f, 1f},
            {2700f, 1165f, 150f, 0.62f, 1f},
            {2750f, 1300f, -20f, 0.55f, 1f}
    };

    private static final float[][] BOTTOM_KEYS = {
            {333f, 320f, 1143f, 0.35f, 0f},
            {367f, 337f, 1125f, 0.5f, 0.15f},
            {400f, 361f, 1096f, 0.73f, 0.43f},
            {433f, 409f, 1072f, 0.81f, 0.61f},
            {467f, 447f, 1052f, 0.875f, 0.76f},
            {500f, 480f, 1037f, 0.92f, 0.87f},
            {533f, 505f, 1024f, 0.96f, 0.94f},
            {567f, 524f, 1015f, 0.99f, 0.98f},
            {600f, 538f, 1008f, 1.01f, 1f},
            {633f, 546f, 1003f, 1.02f, 1f},
            {667f, 551f, 1001f, 1.03f, 1f},
            {700f, 552f, 1001f, 1.03f, 1f},
            {900f, 527f, 1012f, 1f, 1f},
            {2200f, 527f, 1012f, 1f, 1f},
            {2333f, 529f, 1008f, 0.95f, 1f},
            {2400f, 543f, 990f, 0.91f, 1f},
            {2433f, 556f, 973f, 0.885f, 1f},
            {2467f, 576f, 947f, 0.865f, 1f},
            {2500f, 602f, 913f, 0.85f, 1f},
            {2533f, 639f, 869f, 0.83f, 1f},
            {2567f, 685f, 811f, 0.8f, 1f},
            {2600f, 742f, 742f, 0.78f, 1f},
            {2633f, 810f, 656f, 0.76f, 1f},
            {2667f, 893f, 554f, 0.74f, 1f},
            {2700f, 984f, 437f, 0.66f, 1f},
            {2733f, 1085f, 305f, 0.62f, 1f},
            {2767f, 1200f, 160f, 0.58f, 1f},
            {2800f, 1320f, 0f, 0.55f, 1f}
    };

    private static boolean shownInThisProcess;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path top = new Path();
    private final Path bottom = new Path();
    private final RectF rect = new RectF();
    private final float[] value = new float[4];
    private float time;
    private long lastFrame;

    /** True only once per process, so the animation plays on a cold start. */
    public static boolean shouldShow() {
        if (shownInThisProcess) {
            return false;
        }
        shownInThisProcess = true;
        return true;
    }

    public FeathSplashView(Context context) {
        super(context);
        buildPaths();
    }

    private void buildPaths() {
        top.moveTo(-134.7f, 74.6f);
        top.cubicTo(-101.8f, 46f, -56.5f, 28.6f, 12.9f, 17.9f);
        top.cubicTo(49.2f, 12.4f, 68.1f, 8.1f, 80.2f, 2.6f);
        top.cubicTo(82.5f, 1.6f, 87.1f, -0.4f, 90.2f, -1.8f);
        top.cubicTo(109.2f, -10.2f, 128.5f, -31.6f, 139.4f, -56.5f);
        top.cubicTo(142.8f, -64.1f, 146.9f, -77.8f, 147f, -81.3f);
        top.cubicTo(147f, -83.1f, 11.4f, -82.4f, 3f, -80.6f);
        top.cubicTo(-15.2f, -76.6f, -37.1f, -66.7f, -51.5f, -55.9f);
        top.cubicTo(-68.1f, -43.6f, -105.4f, -4.5f, -118.2f, 14f);
        top.cubicTo(-130.7f, 32f, -142.3f, 59f, -144.5f, 75f);
        top.cubicTo(-144.9f, 77.8f, -145.4f, 80.8f, -145.7f, 81.8f);
        top.cubicTo(-146.4f, 84.6f, -145.4f, 83.9f, -134.7f, 74.6f);
        top.close();
        bottom.moveTo(6.7f, 75.5f);
        bottom.cubicTo(32.9f, 71f, 50.8f, 61f, 73f, 38.6f);
        bottom.cubicTo(102.2f, 9f, 117f, -10f, 128f, -32.4f);
        bottom.cubicTo(136f, -48.7f, 144.7f, -74.2f, 142.6f, -75.4f);
        bottom.cubicTo(142.3f, -75.6f, 138.6f, -74.7f, 134.5f, -73.3f);
        bottom.cubicTo(117.9f, -67.9f, 91.4f, -62.5f, 37.5f, -53.5f);
        bottom.cubicTo(-14.4f, -44.9f, -36.5f, -39f, -59f, -27.8f);
        bottom.cubicTo(-89f, -12.8f, -116.5f, 14.2f, -130.9f, 42.8f);
        bottom.cubicTo(-134.6f, 50.1f, -140.7f, 67.5f, -141.9f, 73.8f);
        bottom.lineTo(-142.4f, 77f);
        bottom.lineTo(-72.1f, 77f);
        bottom.cubicTo(-14.7f, 77f, -0.2f, 76.7f, 6.7f, 75.5f);
        bottom.close();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // a tap skips to the fade out; touches never reach the app underneath
        if (event.getAction() == MotionEvent.ACTION_UP && time < FADE_START) {
            time = FADE_START;
        }
        return true;
    }

    private boolean sample(float[][] keys, float t) {
        if (t < keys[0][0] || t > keys[keys.length - 1][0]) {
            return false;
        }
        int i = 1;
        while (i < keys.length - 1 && keys[i][0] < t) {
            i++;
        }
        final float[] a = keys[i - 1], b = keys[i];
        final float p = (t - a[0]) / (b[0] - a[0]);
        for (int k = 1; k < a.length; k++) {
            value[k - 1] = a[k] + (b[k] - a[k]) * p;
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final long now = SystemClock.uptimeMillis();
        if (lastFrame != 0) {
            // the app is busy starting: slow down on a long frame instead of jumping
            time += Math.min(now - lastFrame, 34);
        }
        lastFrame = now;

        final float fade = time <= FADE_START ? 1f : Math.max(0f, 1f - (time - FADE_START) / (FADE_END - FADE_START));
        paint.setColor(BACKGROUND);
        paint.setAlpha((int) (255 * fade));
        canvas.drawRect(0, 0, getWidth(), getHeight(), paint);

        final float unit = Math.min(getWidth(), getHeight()) / 1080f;
        final float cx = getWidth() / 2f, cy = getHeight() / 2f;

        if (sample(TILE_KEYS, time)) {
            final float half = value[0] * unit / 2f;
            rect.set(cx - half, cy - half, cx + half, cy + half);
            paint.setColor(TILE);
            paint.setAlpha((int) (255 * value[1] * fade));
            canvas.drawRoundRect(rect, half * 0.5f, half * 0.5f, paint);
        }
        drawLeaf(canvas, top, TOP_KEYS, cx, cy, unit, fade);
        drawLeaf(canvas, bottom, BOTTOM_KEYS, cx, cy, unit, fade);

        if (time < FADE_END) {
            postInvalidateOnAnimation();
        } else {
            post(() -> {
                if (getParent() instanceof ViewGroup) {
                    ((ViewGroup) getParent()).removeView(this);
                }
            });
        }
    }

    private void drawLeaf(Canvas canvas, Path path, float[][] keys, float cx, float cy, float unit, float fade) {
        if (!sample(keys, time)) {
            return;
        }
        canvas.save();
        canvas.translate(cx + (value[0] - 540) * unit, cy + (value[1] - 960) * unit);
        canvas.scale(value[2] * unit, value[2] * unit);
        paint.setColor(0xFFFFFFFF);
        paint.setAlpha((int) (255 * value[3] * fade));
        canvas.drawPath(path, paint);
        canvas.restore();
    }
}
