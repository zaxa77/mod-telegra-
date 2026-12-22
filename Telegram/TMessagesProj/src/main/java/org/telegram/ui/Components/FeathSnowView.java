package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.PowerManager;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FeathConfig;
import org.telegram.messenger.SharedConfig;

import java.util.Random;

/**
 * Lightweight snowfall overlay for chats. It is placed behind the message list,
 * so flakes fall over the wallpaper and never cover message bubbles.
 *
 * Performance notes:
 *  - a small pooled set of flakes, no allocations while drawing (arrays are rebuilt only when settings change);
 *  - flakes are drawn with three drawPoints() calls (one per size class);
 *  - frames are driven by vsync (postInvalidateOnAnimation), motion is time based, so it is smooth;
 *  - the view does not intercept touches;
 *  - nothing runs (and the view is GONE) when snow is disabled, the screen is not visible,
 *    or battery saver is on.
 */
public class FeathSnowView extends View {

    private static final int CLASSES = 3;
    private static final float[] SIZE_DP = {1.6f, 2.6f, 3.8f};
    private static final int[] ALPHA = {120, 170, 220};
    private static final float[] SPEED_MIN = {26f, 40f, 58f};
    private static final float[] SPEED_MAX = {40f, 58f, 84f};

    private final Paint[] paints = new Paint[CLASSES];
    private final Random random = new Random();
    private final int[] classStart = new int[CLASSES + 1];
    private final int[] baseCount = new int[CLASSES];

    private int total;
    private float[] baseX = new float[0];
    private float[] y = new float[0];
    private float[] speed = new float[0];
    private float[] drift = new float[0];
    private float[] phase = new float[0];
    private float[] phaseSpeed = new float[0];
    private float[] pts = new float[0];

    private int appliedSize = -1;
    private int appliedAmount = -1;

    private int viewW, viewH;
    private long lastTime;
    private boolean attached;
    private boolean resumed = true;
    private boolean windowVisible = true;
    private boolean running;

    public FeathSnowView(Context context) {
        super(context);

        final int perf = SharedConfig.getDevicePerformanceClass();
        if (perf == SharedConfig.PERFORMANCE_CLASS_LOW) {
            baseCount[0] = 8; baseCount[1] = 6; baseCount[2] = 4;
        } else if (perf == SharedConfig.PERFORMANCE_CLASS_AVERAGE) {
            baseCount[0] = 14; baseCount[1] = 10; baseCount[2] = 6;
        } else {
            baseCount[0] = 20; baseCount[1] = 14; baseCount[2] = 8;
        }
        for (int c = 0; c < CLASSES; c++) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xFFFFFFFF);
            p.setAlpha(ALPHA[c]);
            paints[c] = p;
        }
        applySettings();
        setVisibility(GONE);
    }

    /** Rebuilds the flakes when the size / amount settings changed. */
    private void applySettings() {
        final int size = FeathConfig.getSnowSize();
        final int amount = FeathConfig.getSnowAmount();
        if (size == appliedSize && amount == appliedAmount) {
            return;
        }
        appliedSize = size;
        appliedAmount = amount;

        // 50% = normal; 1% = a few; 100% = about twice as many / 1.6x bigger
        final float amountMul = 0.2f + 1.6f * (amount / 100f);
        final float sizeMul = 0.4f + 1.2f * (size / 100f);

        classStart[0] = 0;
        for (int c = 0; c < CLASSES; c++) {
            final int count = Math.max(1, Math.round(baseCount[c] * amountMul));
            classStart[c + 1] = classStart[c] + count;
            paints[c].setStrokeWidth(AndroidUtilities.dpf2(SIZE_DP[c] * sizeMul));
        }
        total = classStart[CLASSES];

        baseX = new float[total];
        y = new float[total];
        speed = new float[total];
        drift = new float[total];
        phase = new float[total];
        phaseSpeed = new float[total];
        pts = new float[total * 2];

        for (int c = 0; c < CLASSES; c++) {
            for (int i = classStart[c]; i < classStart[c + 1]; i++) {
                speed[i] = AndroidUtilities.dpf2(SPEED_MIN[c] + random.nextFloat() * (SPEED_MAX[c] - SPEED_MIN[c]));
                drift[i] = AndroidUtilities.dpf2(6f + random.nextFloat() * 14f);
                phase[i] = random.nextFloat() * (float) (Math.PI * 2);
                phaseSpeed[i] = 0.6f + random.nextFloat() * 1.2f;
            }
        }
        scatter();
    }

    private void scatter() {
        if (viewW <= 0 || viewH <= 0) {
            return;
        }
        for (int i = 0; i < total; i++) {
            baseX[i] = random.nextFloat() * viewW;
            y[i] = random.nextFloat() * viewH;
        }
    }

    /** Re-reads the settings; call when the chat resumes or the settings may have changed. */
    public void refresh() {
        applySettings();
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
        scatter();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!running || viewW <= 0 || viewH <= 0) {
            return;
        }
        // getDrawingTime() is the vsync frame time, so motion stays even when draw calls jitter
        final long now = getDrawingTime();
        final float dt = lastTime == 0 ? 0f : Math.max(0f, Math.min(0.05f, (now - lastTime) / 1000f));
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

        // next frame on the next vsync: steady motion at the display refresh rate
        postInvalidateOnAnimation();
    }
}
