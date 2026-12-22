package app.qinclock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/**
 * Seven-segment LCD digits, drawn in code. Unlit segments stay faintly visible, like a real
 * digital watch. Understands 0-9, ':', '.' and space; shrinks to fit a narrow parent.
 */
final class SegView extends View {
    // bits: a=1 (top), b=2, c=4, d=8 (bottom), e=16, f=32, g=64 (middle)
    private static final int[] DIGITS = {63, 6, 91, 79, 102, 109, 125, 7, 127, 111};
    private static final float W = 0.54f, THICK = 0.12f, GAP = 0.12f, PUNCT = 0.14f, SLANT = 0.06f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float height;
    private String text = "";
    private int color;

    SegView(Context c, float heightDp, int color) {
        super(c);
        this.height = Theme.dp(heightDp);
        this.color = color;
    }

    void setText(String s) {
        if (s.equals(text)) return;
        boolean resize = units(s) != units(text);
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

    /** Width of the string as a multiple of the digit height. */
    private static float units(String s) {
        float u = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            u += (c == ':' || c == '.' ? PUNCT : W) + (i > 0 ? GAP : 0);
        }
        return u + SLANT;
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = (int) Math.ceil(units(text) * height) + getPaddingLeft() + getPaddingRight();
        int h = (int) Math.ceil(height) + getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(resolveSize(w, wSpec), resolveSize(h, hSpec));
    }

    @Override
    protected void onDraw(Canvas c) {
        float u = units(text);
        if (u <= SLANT) return;
        float availW = getWidth() - getPaddingLeft() - getPaddingRight();
        float h = Math.min(height, availW / u);
        float x = getPaddingLeft() + (availW - u * h) / 2f;
        float y = getPaddingTop();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == ':' || ch == '.') {
                paint.setColor(color);
                if (ch == ':') {
                    dot(c, x, y, h, 0.30f);
                    dot(c, x, y, h, 0.68f);
                } else {
                    dot(c, x, y, h, 1f - PUNCT);
                }
                x += (PUNCT + GAP) * h;
            } else {
                int mask = ch >= '0' && ch <= '9' ? DIGITS[ch - '0'] : 0;
                for (int s = 0; s < 7; s++) {
                    paint.setColor((mask & (1 << s)) != 0 ? color : Theme.ghost(color));
                    segment(c, s, x, y, h);
                }
                x += (W + GAP) * h;
            }
        }
    }

    private void dot(Canvas c, float x, float y, float h, float at) {
        float left = x + slant(at + PUNCT / 2f) * h;
        c.drawRect(left, y + at * h, left + PUNCT * h, y + (at + PUNCT) * h, paint);
    }

    private static float slant(float yFraction) {
        return SLANT * (1f - yFraction);
    }

    private void segment(Canvas c, int s, float x, float y, float h) {
        float t = THICK, half = t / 2f, g = 0.012f;
        float left = half, right = W - half, top = half, mid = 0.5f, bottom = 1f - half;
        switch (s) {
            case 0: across(c, x, y, h, left + g, right - g, top, half); break;
            case 1: down(c, x, y, h, right, top + g, mid - g, half); break;
            case 2: down(c, x, y, h, right, mid + g, bottom - g, half); break;
            case 3: across(c, x, y, h, left + g, right - g, bottom, half); break;
            case 4: down(c, x, y, h, left, mid + g, bottom - g, half); break;
            case 5: down(c, x, y, h, left, top + g, mid - g, half); break;
            default: across(c, x, y, h, left + g, right - g, mid, half); break;
        }
    }

    private void across(Canvas c, float x, float y, float h, float x0, float x1, float cy, float k) {
        hexagon(c, x, y, h, new float[]{x0, cy, x0 + k, cy - k, x1 - k, cy - k,
                x1, cy, x1 - k, cy + k, x0 + k, cy + k});
    }

    private void down(Canvas c, float x, float y, float h, float cx, float y0, float y1, float k) {
        hexagon(c, x, y, h, new float[]{cx, y0, cx + k, y0 + k, cx + k, y1 - k,
                cx, y1, cx - k, y1 - k, cx - k, y0 + k});
    }

    private void hexagon(Canvas c, float x, float y, float h, float[] p) {
        path.rewind();
        for (int i = 0; i < p.length; i += 2) {
            float px = x + (p[i] + slant(p[i + 1])) * h, py = y + p[i + 1] * h;
            if (i == 0) path.moveTo(px, py);
            else path.lineTo(px, py);
        }
        path.close();
        c.drawPath(path, paint);
    }
}
