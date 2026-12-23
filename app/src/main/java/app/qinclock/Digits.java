package app.qinclock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;

/** Large glowing monospace numerals; shrinks to fit a narrow parent. */
final class Digits extends View {
    private static final float CAP = 0.73f; // digit height as a share of the text size

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float height;
    private String text = "";
    private int color;

    Digits(Context c, float heightDp, int color) {
        super(c);
        this.height = Theme.dp(heightDp);
        this.color = color;
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
    }

    void setText(String s) {
        if (s.equals(text)) return;
        boolean resize = s.length() != text.length();
        text = s;
        setContentDescription(s);
        if (resize) requestLayout();
        invalidate();
    }

    void setColor(int c) {
        if (c != color) {
            color = c;
            invalidate();
        }
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        paint.setTextSize(height / CAP);
        int w = (int) Math.ceil(paint.measureText(text)) + Theme.dp(8) + getPaddingLeft() + getPaddingRight();
        int h = (int) Math.ceil(height) + Theme.dp(8) + getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(resolveSize(w, wSpec), resolveSize(h, hSpec));
    }

    @Override
    protected void onDraw(Canvas c) {
        paint.setTextSize(height / CAP);
        float room = getWidth() - getPaddingLeft() - getPaddingRight() - Theme.dp(8);
        float w = paint.measureText(text);
        if (w > room && w > 0) paint.setTextSize(paint.getTextSize() * room / w);
        paint.setColor(color);
        if (color == Theme.text) paint.setShadowLayer(Theme.dp(5), 0, 0, (color & 0xFFFFFF) | 0x99000000);
        else paint.clearShadowLayer();
        paint.setTextAlign(Paint.Align.CENTER);
        float x = getPaddingLeft() + (getWidth() - getPaddingLeft() - getPaddingRight()) / 2f;
        float y = getPaddingTop() + Theme.dp(4) + (height + paint.getTextSize() * CAP) / 2f;
        c.drawText(text, x, y, paint);
    }
}
