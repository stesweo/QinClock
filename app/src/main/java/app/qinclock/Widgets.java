package app.qinclock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * The three home screen widgets. The time is a TextClock, which the launcher ticks itself. The
 * launcher can't load this app's font, so the TextClock uses the system monospace, while the date
 * and alarm time are drawn here as images in Cascadia Mono. They are redrawn when an alarm or the
 * clock settings change, and at midnight by an alarm that doesn't wake the phone.
 */
public final class Widgets {
    private Widgets() {}

    private static final String NEW_DAY = "app.qinclock.WIDGET_NEW_DAY";
    private static final int TEXT = 0xFF6EFAE1, DIM = 0xFF43B8A6;

    private abstract static class Base extends AppWidgetProvider {
        @Override
        public void onReceive(Context c, Intent i) {
            if (NEW_DAY.equals(i.getAction())) refresh(c);
            else super.onReceive(c, i);
        }

        @Override
        public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
            refresh(c);
        }
    }

    public static final class Large extends Base {}
    public static final class Strip extends Base {}
    public static final class Square extends Base {}

    static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        if (m == null) return;
        boolean h24 = Fmt.is24(c);
        String date = new SimpleDateFormat("EEE d MMM", Locale.US).format(new Date()).toUpperCase(Locale.US);
        String next = nextAlarm(c);
        Typeface font = c.getResources().getFont(R.font.cascadia);

        // Large: "08:02 37" with the seconds (and AM/PM) small and dim.
        RemoteViews large = views(c, R.layout.widget_large);
        format(large, R.id.time, h24 ? small("HH:mm ss", 3) : small("h:mm ss a", 5));
        image(c, large, R.id.date, date, font, 15, DIM);
        alarm(c, large, next, font, 13);
        m.updateAppWidget(new ComponentName(c, Large.class), large);

        RemoteViews strip = views(c, R.layout.widget_strip);
        format(strip, R.id.time, h24 ? "HH:mm" : small("h:mm a", 2));
        image(c, strip, R.id.date, date, font, 13, DIM);
        alarm(c, strip, next, font, 12);
        m.updateAppWidget(new ComponentName(c, Strip.class), strip);

        RemoteViews square = views(c, R.layout.widget_square);
        format(square, R.id.hours, h24 ? "HH" : "hh");
        format(square, R.id.minutes, h24 ? "mm" : small("mm a", 2));
        image(c, square, R.id.date, date, font, 12, TEXT);
        m.updateAppWidget(new ComponentName(c, Square.class), square);

        scheduleNewDay(c, m);
    }

    /** A TextClock pattern whose last {@code tail} characters are small and dim. */
    private static CharSequence small(String pattern, int tail) {
        SpannableString s = new SpannableString(pattern);
        int from = pattern.length() - tail;
        s.setSpan(new RelativeSizeSpan(0.34f), from, pattern.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.setSpan(new ForegroundColorSpan(DIM), from, pattern.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    private static void image(Context c, RemoteViews v, int id, String text, Typeface font, int dp, int color) {
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(font);
        p.setTextSize(dp * dm.density);
        p.setColor(color);
        Paint.FontMetricsInt f = p.getFontMetricsInt();
        Bitmap b = Bitmap.createBitmap(dm, (int) Math.ceil(p.measureText(text)),
                f.descent - f.ascent, Bitmap.Config.ARGB_8888);
        new Canvas(b).drawText(text, 0, -f.ascent, p);
        v.setImageViewBitmap(id, b);
        v.setContentDescription(id, text);
    }

    /** Redraws the date after midnight, only while a widget is on the home screen. */
    private static void scheduleNewDay(Context c, AppWidgetManager m) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent pi = PendingIntent.getBroadcast(c, 0,
                new Intent(c, Large.class).setAction(NEW_DAY), PendingIntent.FLAG_IMMUTABLE);
        int count = 0;
        for (Class<?> type : new Class<?>[] {Large.class, Strip.class, Square.class}) {
            count += m.getAppWidgetIds(new ComponentName(c, type)).length;
        }
        if (count == 0) {
            am.cancel(pi);
            return;
        }
        Calendar day = Calendar.getInstance();
        day.add(Calendar.DAY_OF_MONTH, 1);
        day.set(Calendar.HOUR_OF_DAY, 0);
        day.set(Calendar.MINUTE, 0);
        day.set(Calendar.SECOND, 1);
        // RTC, not RTC_WAKEUP: if the phone is asleep this waits until it is next awake.
        am.setExact(AlarmManager.RTC, day.getTimeInMillis(), pi);
    }

    private static RemoteViews views(Context c, int layout) {
        RemoteViews v = new RemoteViews(c.getPackageName(), layout);
        v.setOnClickPendingIntent(R.id.widget, PendingIntent.getActivity(c, 0,
                new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
        return v;
    }

    /** The app's own 12/24-hour setting wins over the system's, so both patterns are set. */
    private static void format(RemoteViews v, int id, CharSequence pattern) {
        v.setCharSequence(id, "setFormat12Hour", pattern);
        v.setCharSequence(id, "setFormat24Hour", pattern);
    }

    private static void alarm(Context c, RemoteViews v, String next, Typeface font, int dp) {
        v.setViewVisibility(R.id.alarm, next == null ? View.GONE : View.VISIBLE);
        if (next != null) image(c, v, R.id.alarm_time, next, font, dp, TEXT);
    }

    /** The soonest enabled alarm of this app, with its weekday if it is over a day away. */
    private static String nextAlarm(Context c) {
        long now = System.currentTimeMillis(), best = -1;
        for (Alarm a : Store.alarms(c)) {
            if (!a.enabled) continue;
            long t = a.nextTrigger(now);
            if (t > 0 && (best < 0 || t < best)) best = t;
        }
        if (best < 0) return null;
        String pattern = Fmt.pattern(c);
        if (best - now > 24 * 60 * 60 * 1000L) pattern = "EEE " + pattern;
        return new SimpleDateFormat(pattern, Locale.US).format(new Date(best)).toUpperCase(Locale.US);
    }
}
