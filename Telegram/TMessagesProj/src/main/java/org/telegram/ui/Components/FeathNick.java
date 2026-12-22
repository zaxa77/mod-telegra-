package org.telegram.ui.Components;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.text.TextPaint;
import android.os.SystemClock;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FeathConfig;

/** Drawing helpers for the Feathgram profile style: nick color / effects and avatar frames. */
public class FeathNick {

    public static final int[] COLORS = {
            0xFFE6E6E6, 0xFFFF7EB6, 0xFFFFA64D, 0xFFB57CFF, 0xFF5AA9FF, 0xFF6EE7B7, 0xFF000000
    };
    public static final int COLOR_GRADIENT = 7;

    public static final int FX_GLOW = 1;
    public static final int FX_OUTLINE = 2;
    public static final int FX_SHADOW = 4;
    public static final int FX_SHIMMER = 8;

    private static final int[] RAINBOW = {
            0xFFFF7EB6, 0xFFB57CFF, 0xFF5AA9FF, 0xFF6EE7B7, 0xFFFFD66E, 0xFFFF7EB6
    };

    private static final Matrix matrix = new Matrix();
    private static final RectF rect = new RectF();
    private static final Paint framePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private static int accentColor() {
        final int idx = FeathConfig.getNickColor();
        if (idx >= 0 && idx < COLORS.length) {
            return COLORS[idx];
        }
        return 0xFFB57CFF;
    }

    /**
     * Draws text through {@code draw} with the nick style applied to {@code paint}.
     * {@code expand} (0..1) fades the style out when the profile header is expanded over the photo.
     *
     * @return true when the style is animated and the view has to be invalidated again
     */
    public static boolean drawStyled(Canvas canvas, TextPaint paint, float textWidth, float expand, Runnable draw) {
        if (!FeathConfig.isNickStyled() || expand >= 0.5f) {
            draw.run();
            return false;
        }
        final int colorIdx = FeathConfig.getNickColor();
        final boolean fxOn = FeathConfig.isNickFxEnabled();
        final int fx = fxOn ? FeathConfig.getNickFx() : 0;

        final int origColor = paint.getColor();
        final Shader origShader = paint.getShader();
        final Paint.Style origStyle = paint.getStyle();
        final float origStroke = paint.getStrokeWidth();
        final Paint.Join origJoin = paint.getStrokeJoin();

        final int base = colorIdx >= 0 && colorIdx < COLORS.length ? COLORS[colorIdx] : origColor;
        final boolean rainbow = colorIdx == COLOR_GRADIENT;
        final boolean shimmer = rainbow || (fx & FX_SHIMMER) != 0;
        final float width = Math.max(textWidth, AndroidUtilities.dp(60));

        // shadow pass
        if ((fx & FX_SHADOW) != 0) {
            canvas.save();
            canvas.translate(AndroidUtilities.dp(1.5f), AndroidUtilities.dp(2f));
            paint.setShader(null);
            paint.setColor(0xB0000000);
            draw.run();
            canvas.restore();
        }
        // outline pass
        if ((fx & FX_OUTLINE) != 0) {
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(AndroidUtilities.dp(1.8f));
            paint.setColor(AndroidUtilities.computePerceivedBrightness(base) > 0.5f ? 0xFF000000 : 0xFFFFFFFF);
            draw.run();
            paint.setStyle(origStyle);
            paint.setStrokeWidth(origStroke);
            paint.setStrokeJoin(origJoin);
        }
        // fill pass
        paint.setColor(base);
        if (shimmer) {
            final float t = (SystemClock.uptimeMillis() % 3500L) / 3500f;
            final Shader shader;
            if (rainbow) {
                shader = new LinearGradient(0, 0, width, 0, RAINBOW, null, Shader.TileMode.REPEAT);
            } else {
                final int light = ColorUtils.blendARGB(base, Color.WHITE, 0.6f);
                final int dark = ColorUtils.blendARGB(base, Color.BLACK, 0.15f);
                shader = new LinearGradient(0, 0, width, 0, new int[]{dark, light, dark}, null, Shader.TileMode.REPEAT);
            }
            matrix.reset();
            matrix.setTranslate(t * width, 0);
            shader.setLocalMatrix(matrix);
            paint.setShader(shader);
        } else {
            paint.setShader(null);
        }
        if ((fx & FX_GLOW) != 0) {
            final int glowColor = rainbow ? 0xFFB57CFF : (shimmer ? ColorUtils.blendARGB(base, Color.WHITE, 0.3f) : base);
            paint.setShadowLayer(AndroidUtilities.dp(7), 0, 0, ColorUtils.setAlphaComponent(glowColor, 0xE0));
        }
        draw.run();

        paint.clearShadowLayer();
        paint.setShader(origShader);
        paint.setColor(origColor);
        paint.setStyle(origStyle);
        return shimmer;
    }

    /**
     * Draws an avatar frame inside the circle with center (cx, cy) and outer radius r.
     * Types: 0 none, 1 ring, 2 double ring, 3 laurel, 4 flowers, 5 clover badge.
     */
    public static void drawFrame(Canvas canvas, int type, float cx, float cy, float r) {
        if (type <= 0) {
            return;
        }
        final int colorIdx = FeathConfig.getNickColor();
        final int color = colorIdx >= 0 && colorIdx < COLORS.length ? COLORS[colorIdx] : 0xFFFFFFFF;
        final boolean rainbow = colorIdx == COLOR_GRADIENT;
        framePaint.setShader(null);
        framePaint.setStyle(Paint.Style.STROKE);
        framePaint.setColor(color);
        if (rainbow) {
            final SweepGradient sweep = new SweepGradient(cx, cy, RAINBOW, null);
            framePaint.setShader(sweep);
        }
        final float unit = r / 32f; // geometry is designed for a 32 unit radius

        switch (type) {
            case 1: {
                framePaint.setStrokeWidth(3f * unit);
                canvas.drawCircle(cx, cy, r - 1.5f * unit, framePaint);
                break;
            }
            case 2: {
                framePaint.setStrokeWidth(2f * unit);
                canvas.drawCircle(cx, cy, r - 1f * unit, framePaint);
                canvas.drawCircle(cx, cy, r - 6f * unit, framePaint);
                break;
            }
            case 3: {
                framePaint.setStrokeWidth(1.5f * unit);
                canvas.drawCircle(cx, cy, r - 0.75f * unit, framePaint);
                framePaint.setStyle(Paint.Style.FILL);
                // leaves climb both sides from the bottom
                for (int side = -1; side <= 1; side += 2) {
                    for (int i = 0; i < 7; i++) {
                        final double a = Math.toRadians(90 + side * (14 + i * 20));
                        final float lx = cx + (float) Math.cos(a) * (r - 5f * unit);
                        final float ly = cy + (float) Math.sin(a) * (r - 5f * unit);
                        canvas.save();
                        canvas.rotate((float) Math.toDegrees(a) + 90 + side * 35, lx, ly);
                        rect.set(lx - 2.6f * unit, ly - 5.5f * unit, lx + 2.6f * unit, ly + 5.5f * unit);
                        canvas.drawOval(rect, framePaint);
                        canvas.restore();
                    }
                }
                break;
            }
            case 4: {
                framePaint.setStrokeWidth(1.2f * unit);
                canvas.drawCircle(cx, cy, r - 0.6f * unit, framePaint);
                framePaint.setStyle(Paint.Style.FILL);
                final int n = 12;
                for (int i = 0; i < n; i++) {
                    final double a = Math.PI * 2 * i / n;
                    final float fx = cx + (float) Math.cos(a) * (r - 4.2f * unit);
                    final float fy = cy + (float) Math.sin(a) * (r - 4.2f * unit);
                    for (int p = 0; p < 5; p++) {
                        final double pa = a + Math.PI * 2 * p / 5;
                        canvas.drawCircle(fx + (float) Math.cos(pa) * 1.7f * unit, fy + (float) Math.sin(pa) * 1.7f * unit, 1.5f * unit, framePaint);
                    }
                }
                break;
            }
            case 5: {
                framePaint.setStrokeWidth(3f * unit);
                canvas.drawCircle(cx, cy, r - 1.5f * unit, framePaint);
                // clover badge in the bottom right corner
                final double a = Math.toRadians(45);
                final float bx = cx + (float) Math.cos(a) * (r - 4f * unit);
                final float by = cy + (float) Math.sin(a) * (r - 4f * unit);
                framePaint.setShader(null);
                framePaint.setStyle(Paint.Style.FILL);
                framePaint.setColor(0xFF1C1C1E);
                canvas.drawCircle(bx, by, 8f * unit, framePaint);
                framePaint.setColor(0xFF4CD964);
                for (int p = 0; p < 4; p++) {
                    final double pa = Math.PI / 2 * p + Math.PI / 4;
                    canvas.drawCircle(bx + (float) Math.cos(pa) * 3f * unit, by + (float) Math.sin(pa) * 3f * unit, 2.8f * unit, framePaint);
                }
                framePaint.setStyle(Paint.Style.STROKE);
                framePaint.setStrokeWidth(1.2f * unit);
                canvas.drawLine(bx, by, bx + 2.5f * unit, by + 6f * unit, framePaint);
                break;
            }
        }
        framePaint.setShader(null);
    }
}
