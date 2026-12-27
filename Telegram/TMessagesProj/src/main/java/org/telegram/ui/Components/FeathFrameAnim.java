package org.telegram.ui.Components;

import android.graphics.Bitmap;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;

import java.io.DataInputStream;
import java.nio.ByteBuffer;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Frames of the animated avatar frames. Each one is a gzip file: side, count, then the alpha masks.
 * The masks are kept as ALPHA_8 (about 5 MB per animation) and only the last two animations stay in memory.
 * All methods are called on the UI thread.
 */
final class FeathFrameAnim {

    static final int FRAME_MS = 60;

    private static final int[] RES = {
            R.raw.feath_frame_anim_1, R.raw.feath_frame_anim_2, R.raw.feath_frame_anim_3,
            R.raw.feath_frame_anim_4, R.raw.feath_frame_anim_5
    };

    private static final Bitmap[] stills = new Bitmap[RES.length];
    private static final boolean[] loading = new boolean[RES.length];
    private static final LinkedHashMap<Integer, Bitmap[]> animations = new LinkedHashMap<Integer, Bitmap[]>(4, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, Bitmap[]> eldest) {
            // no recycle(): a display list may still hold the bitmap
            return size() > 2;
        }
    };

    /** The first picture, read right away; used by the picker and while the animation is loading. */
    static Bitmap still(int i) {
        if (stills[i] == null) {
            final Bitmap[] one = read(i, 1);
            if (one != null) {
                stills[i] = one[0];
            }
        }
        return stills[i];
    }

    /** The picture for the current moment; the first one until the animation is read in the background. */
    static Bitmap current(int i, long time) {
        final Bitmap[] all = animations.get(i);
        if (all != null) {
            return all[(int) ((time / FRAME_MS) % all.length)];
        }
        if (!loading[i]) {
            loading[i] = true;
            Utilities.globalQueue.postRunnable(() -> {
                final Bitmap[] read = read(i, Integer.MAX_VALUE);
                AndroidUtilities.runOnUIThread(() -> {
                    if (read != null) {
                        animations.put(i, read);
                        loading[i] = false;
                    }
                });
            });
        }
        return still(i);
    }

    private static Bitmap[] read(int i, int limit) {
        try (DataInputStream in = new DataInputStream(new java.util.zip.GZIPInputStream(
                ApplicationLoader.applicationContext.getResources().openRawResource(RES[i]), 16 * 1024))) {
            final int side = in.readUnsignedShort();
            final int count = Math.min(in.readUnsignedShort(), limit);
            final byte[] pixels = new byte[side * side];
            final Bitmap[] result = new Bitmap[count];
            for (int f = 0; f < count; f++) {
                in.readFully(pixels);
                final Bitmap bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ALPHA_8);
                final int row = bitmap.getRowBytes();
                final ByteBuffer buffer = ByteBuffer.allocate(row * side);
                for (int y = 0; y < side; y++) {
                    buffer.position(y * row);
                    buffer.put(pixels, y * side, side);
                }
                buffer.rewind();
                bitmap.copyPixelsFromBuffer(buffer);
                result[f] = bitmap;
            }
            return result;
        } catch (Throwable e) {
            FileLog.e(e);
            return null;
        }
    }
}
