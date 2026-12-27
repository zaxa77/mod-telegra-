package org.telegram.ui.Wallet;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.net.Uri;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.ImageLoader;
import org.telegram.messenger.Utilities;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Random;

/** Feathgram: how the own wallet card looks (color, photo, snow). Only the look, on this device. */
public class FeathWalletCard {

    /** 0 keeps the standard blue. */
    public static final int[] COLORS = {0, 0xFFE0364C, 0xFFF08A24, 0xFF1FA35B, 0xFF12A5A5, 0xFF7B4DE0, 0xFFE0559A, 0xFFC9962C, 0xFF303036};

    private static Bitmap photo;
    private static boolean loaded;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("feathconfig", Context.MODE_PRIVATE);
    }

    public static int getColor() {
        return prefs().getInt("card_color", 0);
    }

    public static void setColor(int color) {
        prefs().edit().putInt("card_color", color).putBoolean("card_photo", false).apply();
    }

    public static boolean isPhoto() {
        return prefs().getBoolean("card_photo", false);
    }

    public static boolean isSnow() {
        return prefs().getBoolean("card_snow", false);
    }

    public static void setSnow(boolean snow) {
        prefs().edit().putBoolean("card_snow", snow).apply();
    }

    private static File file() {
        return new File(ApplicationLoader.getFilesDirFixed(), "feath_card_bg.jpg");
    }

    /** The card's own recoloring: {hue shift, chroma, lightness} against the stock blue. Null: stock. */
    static float[] style() {
        final int color = isPhoto() ? 0xFF7C7F86 : getColor();
        if (color == 0) {
            return null;
        }
        final float[] to = WalletGiftPalette.lch(color), stock = WalletGiftPalette.lch(0xFF088FEE);
        // this style colors the texts on the card: keep them pale so they read on a face of the same color
        final float hue = to[2] - stock[2], chroma = .3f * Math.min(1f, to[1] / stock[1]), light = 1.08f;
        return new float[]{hue, chroma, light, hue, chroma, light, .5f, .5f, 0, 0};
    }

    private static Shader face, gloss;
    private static int faceColor;

    /** Paints the face itself with the picked photo or color, in card space. */
    static void drawFace(Canvas canvas, float w, float h, Paint paint) {
        if (!isPhoto()) {
            final int color = getColor();
            if (color == 0) {
                return;
            }
            if (face == null || faceColor != color) {
                faceColor = color;
                face = new LinearGradient(0, 0, w, h, new int[]{
                        ColorUtils.blendARGB(color, 0xFFFFFFFF, .18f), color, ColorUtils.blendARGB(color, 0xFF000000, .38f)
                }, new float[]{0f, .45f, 1f}, Shader.TileMode.CLAMP);
                gloss = new LinearGradient(w * .1f, 0, w * .75f, h, new int[]{0x00FFFFFF, 0x24FFFFFF, 0x00FFFFFF},
                        new float[]{.25f, .45f, .65f}, Shader.TileMode.CLAMP);
            }
            paint.setColor(0xFFFFFFFF);
            paint.setShader(face);
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(gloss);
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
            return;
        }
        if (!loaded) {
            loaded = true;
            photo = file().exists() ? BitmapFactory.decodeFile(file().getAbsolutePath()) : null;
        }
        if (photo == null) {
            return;
        }
        final float scale = Math.max(w / photo.getWidth(), h / photo.getHeight());
        final int cw = (int) (w / scale), ch = (int) (h / scale);
        final int x = (photo.getWidth() - cw) / 2, y = (photo.getHeight() - ch) / 2;
        paint.setColor(0xFFFFFFFF);
        canvas.drawBitmap(photo, new Rect(x, y, x + cw, y + ch), new RectF(0, 0, w, h), paint);
        paint.setColor(0x40000000);
        canvas.drawRect(0, 0, w, h, paint);
    }

    public static void savePhoto(Uri uri, Runnable done) {
        Utilities.globalQueue.postRunnable(() -> {
            boolean ok = false;
            try {
                final Bitmap b = ImageLoader.loadBitmap(null, uri, 1200, 1200, false);
                if (b != null) {
                    try (FileOutputStream out = new FileOutputStream(file())) {
                        ok = b.compress(Bitmap.CompressFormat.JPEG, 90, out);
                    }
                }
            } catch (Throwable e) {
                FileLog.e(e);
            }
            final boolean saved = ok;
            AndroidUtilities.runOnUIThread(() -> {
                if (saved) {
                    loaded = false;
                    prefs().edit().putBoolean("card_photo", true).apply();
                }
                done.run();
            });
        });
    }

    /** A few flakes drawn with two drawPoints() calls, nothing is allocated per frame. */
    static class Snow {
        private static final int COUNT = 26;
        private final float[] seeds = new float[COUNT * 3];
        private final float[] points = new float[COUNT * 2];
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Snow() {
            final Random random = new Random(5);
            for (int i = 0; i < seeds.length; i++) {
                seeds[i] = random.nextFloat();
            }
            paint.setStrokeCap(Paint.Cap.ROUND);
        }

        void draw(Canvas canvas, long time) {
            final float t = (time % 3_600_000L) / 1000f;
            for (int i = 0; i < COUNT; i++) {
                final float speed = i < COUNT / 2 ? 14 + 8 * seeds[i * 3 + 2] : 24 + 12 * seeds[i * 3 + 2];
                points[i * 2] = seeds[i * 3] * 336 + (float) Math.sin(t + seeds[i * 3 + 2] * 6.28f) * 6;
                points[i * 2 + 1] = (seeds[i * 3 + 1] * 215 + t * speed) % 215 - 5;
            }
            paint.setColor(0x99FFFFFF);
            paint.setStrokeWidth(2.2f);
            canvas.drawPoints(points, 0, COUNT, paint);
            paint.setColor(0xDDFFFFFF);
            paint.setStrokeWidth(3.6f);
            canvas.drawPoints(points, COUNT, COUNT, paint);
        }
    }
}
