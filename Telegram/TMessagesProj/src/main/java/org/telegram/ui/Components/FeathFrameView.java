package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewTreeObserver;

import org.telegram.messenger.FeathConfig;

/**
 * The avatar frame as a layer of its own: the frames stick out of the avatar, which clips its own drawing.
 * Follows the avatar on every frame and fades out smoothly when the avatar stretches or hides.
 */
public class FeathFrameView extends View implements ViewTreeObserver.OnPreDrawListener {

    public interface Circle {
        /** 1 while the avatar is a circle, towards 0 as it turns into the full screen photo. */
        float roundness();
    }

    private final View container;
    private final View avatar;
    private final Circle circle;
    private final int[] own = new int[2];
    private final int[] target = new int[2];
    private float cx, cy, radius, alpha;
    private int type;
    private final Runnable nextFrame = this::invalidate;

    public FeathFrameView(Context context, View container, View avatar, Circle circle) {
        super(context);
        this.container = container;
        this.avatar = avatar;
        this.circle = circle;
        setClickable(false);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(this);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(this);
        removeCallbacks(nextFrame);
        super.onDetachedFromWindow();
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    @Override
    public boolean onPreDraw() {
        final int newType = FeathConfig.getAvatarFrame();
        float newAlpha = 0f, newCx = cx, newCy = cy, newRadius = radius;
        if (newType > 0 && container.getWidth() > 0) {
            newAlpha = 1f;
            View view = avatar;
            while (view != null && view != getParent()) {
                if (view.getVisibility() != VISIBLE) {
                    newAlpha = 0f;
                    break;
                }
                newAlpha *= view.getAlpha();
                view = view.getParent() instanceof View ? (View) view.getParent() : null;
            }
            final float scale = container.getScaleX();
            // gone before the photo gets noticeably square
            newAlpha *= clamp((circle.roundness() - 0.75f) / 0.25f);
            // and as the avatar shrinks away on scroll
            newAlpha *= clamp((scale - 0.6f) / 0.3f);
            getLocationInWindow(own);
            container.getLocationInWindow(target);
            final float w = container.getWidth() * scale, h = container.getHeight() * container.getScaleY();
            newCx = target[0] - own[0] + w / 2f;
            newCy = target[1] - own[1] + h / 2f;
            newRadius = Math.min(w, h) / 2f;
        }
        if (newType != type || newAlpha != alpha || newCx != cx || newCy != cy || newRadius != radius) {
            type = newType;
            alpha = newAlpha;
            cx = newCx;
            cy = newCy;
            radius = newRadius;
            invalidate();
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (type > 0 && alpha > 0f) {
            if (FeathNick.drawFrame(canvas, type, cx, cy, radius, alpha, true)) {
                // one pending redraw at most, about 16 a second
                removeCallbacks(nextFrame);
                postDelayed(nextFrame, FeathNick.FRAME_DELAY);
            }
        }
    }
}
