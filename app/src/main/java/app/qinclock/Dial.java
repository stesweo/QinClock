package app.qinclock;

import android.os.SystemClock;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;

import java.util.Calendar;

/**
 * Sixty ticks that light up with the seconds around a time readout. It schedules its next frame
 * only while being drawn, so it stops by itself when off screen.
 */
final class Dial extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float size;
    private String fixed; // null = show the current time

    Dial(Context c, float sizeDp) {
        super(c);
        size = Theme.dp(sizeDp);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
    }

    /** Show this text instead of the current time (the seconds keep running). */
    void setTime(String s) {
        fixed = s;
        invalidate();
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        setMeasuredDimension(resolveSize((int) size, wSpec), resolveSize((int) size, hSpec));
    }

    @Override
    protected void onDraw(Canvas c) {
        Calendar now = Calendar.getInstance();
        int sec = now.get(Calendar.SECOND);
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = Math.min(cx, cy) - Theme.dp(4);

        paint.clearShadowLayer();
        paint.setStrokeWidth(Theme.dp(2));
        for (int i = 0; i < 60; i++) {
            double a = Math.toRadians(i * 6 - 90);
            float in = r * (i % 5 == 0 ? 0.84f : 0.91f);
            float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
            paint.setColor(i <= sec ? Theme.text : Theme.line);
            c.drawLine(cx + in * cos, cy + in * sin, cx + r * cos, cy + r * sin, paint);
        }

        String time = fixed;
        if (time == null) {
            int h = now.get(Calendar.HOUR_OF_DAY);
            if (!Fmt.is24(getContext())) {
                h = h % 12 == 0 ? 12 : h % 12;
            }
            time = two(h) + ":" + two(now.get(Calendar.MINUTE));
        }
        paint.setColor(Theme.text);
        paint.setShadowLayer(Theme.dp(6), 0, 0, (Theme.text & 0xFFFFFF) | 0x99000000);
        paint.setTextSize(r * 0.46f);
        c.drawText(time, cx, cy + r * 0.11f, paint);
        paint.clearShadowLayer();
        paint.setColor(Theme.dim);
        paint.setTextSize(r * 0.17f);
        c.drawText(":" + two(sec), cx, cy + r * 0.42f, paint);

        // In step with Android's own clocks, which tick on uptime seconds.
        postInvalidateDelayed(1000 - SystemClock.uptimeMillis() % 1000);
    }

    private static String two(int v) {
        return v < 10 ? "0" + v : String.valueOf(v);
    }
}
