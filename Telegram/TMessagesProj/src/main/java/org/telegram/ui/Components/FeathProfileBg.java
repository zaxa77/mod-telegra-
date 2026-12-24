package org.telegram.ui.Components;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.net.Uri;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FeathConfig;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.ImageLoader;
import org.telegram.messenger.Utilities;

import java.io.File;
import java.io.FileOutputStream;

/** The background of the own profile header: a picked photo or one of the gradient presets. Local only. */
public class FeathProfileBg {

    public static final int NONE = 0, PHOTO = 1, FIRST_PRESET = 2;
    public static final int[][] PRESETS = {
            {0xFFE2002B, 0xFF8E0000},
            {0xFF5B4BD6, 0xFF1C1650},
            {0xFF0F8F8A, 0xFF06302F},
            {0xFF3A3A42, 0xFF050506},
    };

    private static final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Matrix matrix = new Matrix();
    private static Bitmap bitmap;
    private static BitmapShader bitmapShader;
    private static boolean loaded;

    public static File file() {
        return new File(ApplicationLoader.getFilesDirFixed(), "feath_profile_bg.jpg");
    }

    private static Bitmap photo() {
        if (!loaded) {
            loaded = true;
            try {
                bitmap = file().exists() ? android.graphics.BitmapFactory.decodeFile(file().getAbsolutePath()) : null;
                bitmapShader = bitmap == null ? null : new BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            } catch (Throwable e) {
                FileLog.e(e);
            }
        }
        return bitmap;
    }

    public static boolean isSet() {
        final int type = FeathConfig.getProfileBg();
        return type >= FIRST_PRESET || type == PHOTO && photo() != null;
    }

    /** Fills the rectangle (0, 0, w, h); the photo is center-cropped and slightly dimmed for the text. */
    public static void draw(Canvas canvas, int type, float w, float h, float alpha) {
        if (type == NONE || w <= 0 || h <= 0 || alpha <= 0) {
            return;
        }
        if (type == PHOTO) {
            final Bitmap b = photo();
            if (b == null) {
                return;
            }
            final float scale = Math.max(w / b.getWidth(), h / b.getHeight());
            matrix.setScale(scale, scale);
            matrix.postTranslate((w - b.getWidth() * scale) / 2f, (h - b.getHeight() * scale) / 2f);
            bitmapShader.setLocalMatrix(matrix);
            paint.setShader(bitmapShader);
            paint.setAlpha((int) (255 * alpha));
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
            paint.setColor(0xFF000000);
            paint.setAlpha((int) (70 * alpha));
            canvas.drawRect(0, 0, w, h, paint);
        } else {
            final int[] c = PRESETS[Math.max(0, Math.min(PRESETS.length - 1, type - FIRST_PRESET))];
            paint.setShader(new LinearGradient(0, 0, 0, h, c[0], c[1], Shader.TileMode.CLAMP));
            paint.setAlpha((int) (255 * alpha));
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
        }
    }

    /** Copies a downscaled version of the picked image into the app files. */
    public static void savePhoto(Uri uri, Runnable done) {
        Utilities.globalQueue.postRunnable(() -> {
            boolean ok = false;
            try {
                final Bitmap b = ImageLoader.loadBitmap(null, uri, 1600, 1600, false);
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
                    FeathConfig.setProfileBg(PHOTO);
                }
                done.run();
            });
        });
    }
}
