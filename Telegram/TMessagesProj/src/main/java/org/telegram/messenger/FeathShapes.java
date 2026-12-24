package org.telegram.messenger;

import android.graphics.Path;
import android.graphics.RectF;

/** Soft "cookie" and "clover" shapes in the spirit of Material 3 Expressive. */
public class FeathShapes {

    private static final int[] LOBES = {12, 9, 4, 7};
    private static final float[] DEPTH = {0.075f, 0.09f, 0.13f, 0.10f};
    private static final int STEPS = 144;
    private static final Path[] units = new Path[LOBES.length];
    private static final android.graphics.Matrix matrix = new android.graphics.Matrix();
    private static final Path out = new Path();

    public static int count() {
        return LOBES.length;
    }

    /** The shape fitted into the rectangle. UI thread only, the returned path is reused. */
    public static Path path(int shape, RectF rect) {
        final int i = Math.abs(shape % LOBES.length);
        Path unit = units[i];
        if (unit == null) {
            unit = units[i] = new Path();
            for (int s = 0; s < STEPS; s++) {
                final double a = Math.PI * 2 * s / STEPS - Math.PI / 2;
                final double r = 1 - DEPTH[i] * (1 - Math.cos(LOBES[i] * (a + Math.PI / 2))) / 2;
                final float x = (float) (Math.cos(a) * r), y = (float) (Math.sin(a) * r);
                if (s == 0) {
                    unit.moveTo(x, y);
                } else {
                    unit.lineTo(x, y);
                }
            }
            unit.close();
        }
        matrix.setScale(rect.width() / 2f, rect.height() / 2f);
        matrix.postTranslate(rect.centerX(), rect.centerY());
        unit.transform(matrix, out);
        return out;
    }
}
