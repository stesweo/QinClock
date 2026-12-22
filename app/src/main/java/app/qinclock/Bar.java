package app.qinclock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Progress bar made of LCD blocks. */
final class Bar extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float fraction;

    Bar(Context c) {
        super(c);
    }

    void setFraction(float f) {
        f = Math.max(0f, Math.min(1f, f));
        if (f != fraction) {
            fraction = f;
            invalidate();
        }
    }

    private static final int BLOCKS = 20;

    @Override
    protected void onDraw(Canvas c) {
        float h = getHeight(), step = getWidth() / (float) BLOCKS, gap = Theme.dp(2);
        int lit = (int) Math.ceil(fraction * BLOCKS);
        for (int i = 0; i < BLOCKS; i++) {
            paint.setColor(i < lit ? Theme.accent : Theme.ghost(Theme.text));
            c.drawRect(i * step, 0, (i + 1) * step - gap, h, paint);
        }
    }
}
