package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.os.PowerManager;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FeathConfig;
import org.telegram.messenger.SharedConfig;

import java.util.Random;

/**
 * Slow falling stars behind the chat messages.
 *
 * Performance: one star with its tail is rendered into a small bitmap once, every frame only draws
 * that bitmap a few times; no allocations while drawing; nothing runs when the effect is off,
 * the chat is not visible or battery saver is on.
 */
public class FeathStarsView extends View {

    /** The flight direction, degrees from vertical. */
    private static final float ANGLE = 28f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Random random = new Random();
    private final Bitmap sprite;
    private final int count;
    private final float[] x, y, speed, scale;
    private final float dx = (float) Math.sin(Math.toRadians(ANGLE));
    private final float dy = (float) Math.cos(Math.toRadians(ANGLE));

    private int viewW, viewH;
    private long lastTime;
    private boolean attached;
    private boolean resumed = true;
    private boolean windowVisible = true;
    private boolean running;

    public FeathStarsView(Context context) {
        super(context);
        final int perf = SharedConfig.getDevicePerformanceClass();
        count = perf == SharedConfig.PERFORMANCE_CLASS_LOW ? 5 : perf == SharedConfig.PERFORMANCE_CLASS_AVERAGE ? 8 : 11;
        x = new float[count];
        y = new float[count];
        speed = new float[count];
        scale = new float[count];
        sprite = createSprite();
        setVisibility(GONE);
    }

    /** A four-pointed star at the bottom with a fading tail above it. */
    private static Bitmap createSprite() {
        final int w = AndroidUtilities.dp(14), h = AndroidUtilities.dp(64);
        final Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        final Canvas canvas = new Canvas(bitmap);
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final float cx = w / 2f, r = w / 2f, cy = h - r;

        final Path tail = new Path();
        tail.moveTo(cx - r * 0.22f, cy);
        tail.lineTo(cx, 0);
        tail.lineTo(cx + r * 0.22f, cy);
        tail.close();
        p.setShader(new LinearGradient(0, 0, 0, cy, 0x00FFFFFF, 0xCCFFF2C4, Shader.TileMode.CLAMP));
        canvas.drawPath(tail, p);
        p.setShader(null);

        final float in = r * 0.16f;
        final Path star = new Path();
        star.moveTo(cx, cy - r);
        star.quadTo(cx + in, cy - in, cx + r, cy);
        star.quadTo(cx + in, cy + in, cx, cy + r);
        star.quadTo(cx - in, cy + in, cx - r, cy);
        star.quadTo(cx - in, cy - in, cx, cy - r);
        star.close();
        p.setColor(0xFFFFF6D5);
        canvas.drawPath(star, p);
        return bitmap;
    }

    private void respawn(int i, boolean anywhere) {
        // stars drift to the left, so they start to the right of where they should cross the screen
        x[i] = random.nextFloat() * (viewW + viewH * dx / dy);
        y[i] = anywhere ? random.nextFloat() * viewH : -sprite.getHeight() - random.nextFloat() * viewH * 0.4f;
        speed[i] = AndroidUtilities.dpf2(34f + random.nextFloat() * 30f);
        scale[i] = 0.55f + random.nextFloat() * 0.55f;
    }

    private void scatter() {
        if (viewW <= 0 || viewH <= 0) {
            return;
        }
        for (int i = 0; i < count; i++) {
            respawn(i, true);
        }
    }

    public void refresh() {
        updateState();
    }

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
        final boolean enabled = FeathConfig.isStarsEnabled() && !isPowerSaving();
        final int visibility = enabled ? VISIBLE : GONE;
        if (getVisibility() != visibility) {
            setVisibility(visibility);
        }
        final boolean shouldRun = enabled && attached && resumed && windowVisible;
        if (shouldRun && !running) {
            running = true;
            lastTime = 0;
            invalidate();
        } else if (!shouldRun) {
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
        final boolean widthChanged = w != viewW;
        viewW = w;
        viewH = h;
        // the keyboard only changes the height: keep the stars where they are
        if (widthChanged) {
            scatter();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!running || viewW <= 0 || viewH <= 0) {
            return;
        }
        final long now = getDrawingTime();
        final float dt = lastTime == 0 ? 0f : Math.max(0f, Math.min(0.05f, (now - lastTime) / 1000f));
        lastTime = now;

        for (int i = 0; i < count; i++) {
            x[i] -= speed[i] * dx * dt;
            y[i] += speed[i] * dy * dt;
            if (y[i] > viewH || x[i] < -sprite.getHeight()) {
                respawn(i, false);
            }
            canvas.save();
            canvas.translate(x[i], y[i]);
            canvas.rotate(ANGLE);
            canvas.scale(scale[i], scale[i]);
            paint.setAlpha((int) (110 + 120 * (scale[i] - 0.55f) / 0.55f));
            canvas.drawBitmap(sprite, -sprite.getWidth() / 2f, 0, paint);
            canvas.restore();
        }
        postInvalidateOnAnimation();
    }
}
