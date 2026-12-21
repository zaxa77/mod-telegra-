package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FeathConfig;
import org.telegram.messenger.SharedConfig;

import java.util.Random;

/**
 * Lightweight snowfall overlay for chats.
 *
 * Performance notes:
 *  - a small fixed pool of flakes, no allocations while drawing;
 *  - flakes are drawn with three drawPoints() calls (one per size class);
 *  - the frame rate is capped (30 fps and lower on weak devices);
 *  - the view does not intercept touches;
 *  - nothing runs (and the view is GONE) when snow is disabled, the screen is not visible,
 *    or battery saver is on.
 */
public class FeathSnowView extends View {

    private static final int CLASSES = 3;

    private final Paint[] paints = new Paint[CLASSES];
    private final Random random = new Random();
    private final int[] classStart = new int[CLASSES + 1];

    private final int total;
    private final int frameDelay;

    private final float[] baseX;
    private final float[] y;
    private final float[] speed;
    private final float[] drift;
    private final float[] phase;
    private final float[] phaseSpeed;
    private final float[] pts;

    private int viewW, viewH;
    private long lastTime;
    private boolean attached;
    private boolean resumed = true;
    private boolean windowVisible = true;
    private boolean running;
    private boolean tickScheduled;

    private final Runnable tick = () -> {
        tickScheduled = false;
        if (running) {
            invalidate();
        }
    };

    public FeathSnowView(Context context) {
        super(context);

        final int perf = SharedConfig.getDevicePerformanceClass();
        final int small, mid, big;
        if (perf == SharedConfig.PERFORMANCE_CLASS_LOW) {
            small = 8; mid = 6; big = 4;
            frameDelay = 50;
        } else if (perf == SharedConfig.PERFORMANCE_CLASS_AVERAGE) {
            small = 14; mid = 10; big = 6;
            frameDelay = 40;
        } else {
            small = 20; mid = 14; big = 8;
            frameDelay = 33;
        }
        total = small + mid + big;
        classStart[0] = 0;
        classStart[1] = small;
        classStart[2] = small + mid;
        classStart[3] = total;

        baseX = new float[total];
        y = new float[total];
        speed = new float[total];
        drift = new float[total];
        phase = new float[total];
        phaseSpeed = new float[total];
        pts = new float[total * 2];

        final float[] sizeDp = {1.6f, 2.6f, 3.8f};
        final int[] alpha = {120, 170, 220};
        for (int c = 0; c < CLASSES; c++) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(AndroidUtilities.dpf2(sizeDp[c]));
            p.setColor(0xFFFFFFFF);
            p.setAlpha(alpha[c]);
            paints[c] = p;
        }
        final float[] speedMin = {26f, 40f, 58f};
        final float[] speedMax = {40f, 58f, 84f};
        for (int c = 0; c < CLASSES; c++) {
            for (int i = classStart[c]; i < classStart[c + 1]; i++) {
                speed[i] = AndroidUtilities.dpf2(speedMin[c] + random.nextFloat() * (speedMax[c] - speedMin[c]));
                drift[i] = AndroidUtilities.dpf2(6f + random.nextFloat() * 14f);
                phase[i] = random.nextFloat() * (float) (Math.PI * 2);
                phaseSpeed[i] = 0.6f + random.nextFloat() * 1.2f;
            }
        }
        setVisibility(GONE);
    }

    /** Re-reads the setting; call when the chat resumes or the setting may have changed. */
    public void refresh() {
        updateState();
    }

    /** Called by the owner on resume/pause so nothing runs under another screen. */
    public void setResumed(boolean resumed) {
        this.resumed = resumed;
        updateState();
    }

    private boolean isPowerSaving() {
        try {
            final PowerManager pm = (PowerManager) getContext().getSystemService(Context.POWER_SERVICE);
            return pm != null && pm.isPowerSaveMode();
        } catch (Throwable ignore) {
            return false;
        }
    }

    private void updateState() {
        final boolean enabled = FeathConfig.isSnowEnabled() && !isPowerSaving();
        final int visibility = enabled ? VISIBLE : GONE;
        if (getVisibility() != visibility) {
            setVisibility(visibility);
        }
        final boolean shouldRun = enabled && attached && resumed && windowVisible;
        if (shouldRun && !running) {
            running = true;
            lastTime = 0;
            invalidate();
        } else if (!shouldRun && running) {
            running = false;
            removeCallbacks(tick);
            tickScheduled = false;
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        attached = true;
        updateState();
    }

    @Override
    protected void onDetachedFromWindow() {
        attached = false;
        updateState();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        windowVisible = visibility == VISIBLE;
        updateState();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        viewW = w;
        viewH = h;
        if (w <= 0 || h <= 0) {
            return;
        }
        for (int i = 0; i < total; i++) {
            baseX[i] = random.nextFloat() * w;
            y[i] = random.nextFloat() * h;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!running || viewW <= 0 || viewH <= 0) {
            return;
        }
        final long now = SystemClock.uptimeMillis();
        final float dt = lastTime == 0 ? 0f : Math.min(0.05f, (now - lastTime) / 1000f);
        lastTime = now;

        final float margin = AndroidUtilities.dpf2(6);
        for (int i = 0; i < total; i++) {
            y[i] += speed[i] * dt;
            phase[i] += phaseSpeed[i] * dt;
            if (y[i] > viewH + margin) {
                y[i] = -margin;
                baseX[i] = random.nextFloat() * viewW;
            }
            pts[i * 2] = baseX[i] + (float) Math.sin(phase[i]) * drift[i];
            pts[i * 2 + 1] = y[i];
        }
        for (int c = 0; c < CLASSES; c++) {
            final int count = classStart[c + 1] - classStart[c];
            canvas.drawPoints(pts, classStart[c] * 2, count * 2, paints[c]);
        }

        if (!tickScheduled) {
            tickScheduled = true;
            postDelayed(tick, frameDelay);
        }
    }
}
