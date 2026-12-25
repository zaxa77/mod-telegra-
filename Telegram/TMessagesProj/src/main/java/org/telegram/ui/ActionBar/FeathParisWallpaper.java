package org.telegram.ui.ActionBar;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import org.telegram.messenger.ApplicationLoader;

import java.util.Random;

/** The Paris wallpaper: an evening sky with the Eiffel tower, drawn once into a bitmap. */
class FeathParisWallpaper {

    private static final int W = 720, H = 1520;

    static Drawable create() {
        final Bitmap bitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        final Canvas c = new Canvas(bitmap);
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);

        p.setShader(new LinearGradient(0, 0, 0, H, new int[]{0xFF0C0A1A, 0xFF231B3D, 0xFF5A3559},
                new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);

        final Random random = new Random(11);
        p.setColor(0xFFFFFFFF);
        for (int i = 0; i < 90; i++) {
            p.setAlpha(50 + random.nextInt(130));
            c.drawCircle(random.nextFloat() * W, random.nextFloat() * H * 0.55f, 0.8f + random.nextFloat() * 1.6f, p);
        }
        p.setColor(0xFFF6E7C8);
        p.setAlpha(210);
        c.drawCircle(560, 250, 46, p);

        // skyline
        p.setColor(0xFF120D1F);
        float x = 0;
        while (x < W) {
            final float width = 40 + random.nextInt(60), top = 1360 + random.nextInt(70);
            c.drawRect(x, top, x + width, H, p);
            x += width;
        }

        // the tower, centred at x = 360
        final int gold = 0xFFD9A85B;
        final Path body = new Path();
        body.moveTo(354, 560);
        body.lineTo(366, 560);
        body.cubicTo(378, 900, 420, 1180, 560, 1440);
        body.lineTo(470, 1440);
        body.cubicTo(440, 1300, 400, 1260, 360, 1260);
        body.cubicTo(320, 1260, 280, 1300, 250, 1440);
        body.lineTo(160, 1440);
        body.cubicTo(300, 1180, 342, 900, 354, 560);
        body.close();
        p.setColor(0xFF0A0712);
        p.setAlpha(255);
        c.drawPath(body, p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        p.setColor(gold);
        c.save();
        c.clipPath(body);
        p.setAlpha(120);
        for (float y = 620; y < 1440; y += 46) {
            c.drawLine(140, y, 580, y + 46, p);
            c.drawLine(580, y, 140, y + 46, p);
        }
        c.restore();
        p.setAlpha(230);
        c.drawPath(body, p);
        c.drawLine(360, 560, 360, 490, p);

        p.setStyle(Paint.Style.FILL);
        c.drawRect(338, 640, 382, 656, p);
        c.drawRect(308, 930, 412, 952, p);
        c.drawRect(250, 1150, 470, 1180, p);
        c.drawCircle(360, 488, 6, p);

        return new BitmapDrawable(ApplicationLoader.applicationContext.getResources(), bitmap);
    }
}
