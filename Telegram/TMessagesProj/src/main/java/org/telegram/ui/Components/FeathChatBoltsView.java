package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.os.PowerManager;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FeathConfig;
import org.telegram.ui.ActionBar.Theme;

/** Falling lightning behind the chat messages. */
public class FeathChatBoltsView extends View {

    private final FeathBolts bolts = new FeathBolts();
    private boolean resumed = true;

    public FeathChatBoltsView(Context context) {
        super(context);
        setVisibility(GONE);
    }

    public void setResumed(boolean resumed) {
        this.resumed = resumed;
        refresh();
    }

    /** Re-reads the switch and battery saver. */
    public void refresh() {
        boolean saving = false;
        try {
            final PowerManager pm = (PowerManager) getContext().getSystemService(Context.POWER_SERVICE);
            saving = pm != null && pm.isPowerSaveMode();
        } catch (Throwable ignore) {
        }
        setVisibility(FeathConfig.isChatBoltsEnabled() && !saving ? VISIBLE : GONE);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final float h = getHeight();
        bolts.draw(canvas, getWidth(), h, h + AndroidUtilities.dp(40), Theme.isCurrentThemeDark() ? 0xFFFFFFFF : FeathBolts.GRAY, 1f);
        if (resumed) {
            postInvalidateOnAnimation();
        }
    }
}
