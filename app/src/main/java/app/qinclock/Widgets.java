package app.qinclock;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.View;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * The three home screen widgets. The time is a TextClock, which the launcher ticks itself, so
 * this app only runs to redraw them when an alarm or the clock format changes.
 */
public final class Widgets {
    private Widgets() {}

    private abstract static class Base extends AppWidgetProvider {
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
        String date = h24 ? "EEE d MMM" : "EEE d MMM a";
        String next = nextAlarm(c);

        // Large: "08:02 37" with the seconds small and dim.
        String digits = h24 ? "HH:mm ss" : "h:mm ss";
        SpannableString seconds = new SpannableString(digits);
        int from = digits.length() - 3;
        seconds.setSpan(new RelativeSizeSpan(0.34f), from, digits.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        seconds.setSpan(new ForegroundColorSpan(0xFF43B8A6), from, digits.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        RemoteViews large = views(c, R.layout.widget_large);
        format(large, R.id.time, seconds);
        format(large, R.id.date, date);
        alarm(large, next);
        m.updateAppWidget(new ComponentName(c, Large.class), large);

        RemoteViews strip = views(c, R.layout.widget_strip);
        format(strip, R.id.time, h24 ? "HH:mm" : "h:mm");
        format(strip, R.id.date, date);
        alarm(strip, next);
        m.updateAppWidget(new ComponentName(c, Strip.class), strip);

        RemoteViews square = views(c, R.layout.widget_square);
        format(square, R.id.hours, h24 ? "HH" : "hh");
        format(square, R.id.minutes, "mm");
        format(square, R.id.date, date);
        m.updateAppWidget(new ComponentName(c, Square.class), square);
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

    private static void alarm(RemoteViews v, String next) {
        v.setViewVisibility(R.id.alarm, next == null ? View.GONE : View.VISIBLE);
        if (next != null) v.setTextViewText(R.id.alarm_time, next);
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
