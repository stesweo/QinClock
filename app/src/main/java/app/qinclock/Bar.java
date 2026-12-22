package app.qinclock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Tiny progress bar: one rounded track, one rounded fill. */
final class Bar extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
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

    @Override
    protected void onDraw(Canvas c) {
        float h = getHeight(), w = getWidth(), r = h / 2f;
        paint.setColor(Theme.cardHi);
        rect.set(0, 0, w, h);
        c.drawRoundRect(rect, r, r, paint);
        if (fraction > 0f) {
            paint.setColor(Theme.accent);
            rect.set(0, 0, Math.max(h, w * fraction), h);
            c.drawRoundRect(rect, r, r, paint);
        }
    }
}
