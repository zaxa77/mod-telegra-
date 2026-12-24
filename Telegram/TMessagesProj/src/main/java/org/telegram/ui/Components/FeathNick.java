package org.telegram.ui.Components;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.text.TextPaint;
import android.os.SystemClock;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FeathConfig;
import org.telegram.messenger.R;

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
    private static final Paint framePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Paint tintPaint = new Paint();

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

    public static final int FRAME_COUNT = 6; // none + 5

    private static final int[] FRAME_RES = {
            R.drawable.feath_frame_1, R.drawable.feath_frame_2, R.drawable.feath_frame_3,
            R.drawable.feath_frame_4, R.drawable.feath_frame_5
    };
    /** Half of the picture's side relative to the avatar radius it is drawn around. */
    private static final float[] FRAME_SCALE = {1.309f, 1.14f, 1.107f, 1.137f, 1.124f};
    private static final Bitmap[] frames = new Bitmap[FRAME_RES.length];
    private static final int DEFAULT_FRAME_COLOR = 0xFFCDCDE0;

    /**
     * Draws the frame around an avatar with center (cx, cy) and radius r; the frame sticks out of the circle.
     */
    public static void drawFrame(Canvas canvas, int type, float cx, float cy, float r, float alpha) {
        if (type <= 0 || type > FRAME_RES.length || alpha <= 0f) {
            return;
        }
        final int i = type - 1;
        if (frames[i] == null) {
            frames[i] = BitmapFactory.decodeResource(ApplicationLoader.applicationContext.getResources(), FRAME_RES[i]);
            if (frames[i] == null) {
                return;
            }
        }
        final float half = r * FRAME_SCALE[i];
        rect.set(cx - half, cy - half, cx + half, cy + half);
        final int colorIdx = FeathConfig.getNickColor();
        final int a = (int) (255 * Math.min(1f, alpha));
        framePaint.setAlpha(a);
        if (colorIdx == COLOR_GRADIENT) {
            framePaint.setColorFilter(null);
            final int save = canvas.saveLayer(rect, null);
            canvas.drawBitmap(frames[i], null, rect, framePaint);
            tintPaint.setShader(new SweepGradient(cx, cy, RAINBOW, null));
            tintPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.MULTIPLY));
            canvas.drawRect(rect, tintPaint);
            canvas.restoreToCount(save);
        } else {
            final int color = colorIdx >= 0 && colorIdx < COLORS.length ? COLORS[colorIdx] : DEFAULT_FRAME_COLOR;
            framePaint.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.MULTIPLY));
            canvas.drawBitmap(frames[i], null, rect, framePaint);
        }
    }
}
