package app.qinclock;

import android.content.Context;
import android.text.format.DateFormat;

final class Fmt {
    private Fmt() {}

    static boolean is24(Context c) {
        int m = Store.clockMode(c);
        if (m == 1) return false;
        if (m == 2) return true;
        return DateFormat.is24HourFormat(c);
    }

    static String two(int v) {
        return v < 10 ? "0" + v : String.valueOf(v);
    }

    static int h12(int h24) {
        int h = h24 % 12;
        return h == 0 ? 12 : h;
    }

    static String time(Context c, int h, int m) {
        if (is24(c)) return two(h) + ":" + two(m);
        return h12(h) + ":" + two(m) + (h < 12 ? " AM" : " PM");
    }

    static String pattern(Context c) {
        return is24(c) ? "HH:mm" : "h:mm a";
    }

    /** Current-time digits with seconds, e.g. "09:15:07". */
    static String digits(Context c, java.util.Calendar t) {
        int h = t.get(java.util.Calendar.HOUR_OF_DAY);
        return two(is24(c) ? h : h12(h)) + ":" + two(t.get(java.util.Calendar.MINUTE))
                + ":" + two(t.get(java.util.Calendar.SECOND));
    }

    /** Watch-face date, e.g. "TUE 22 DEC". */
    static String date() {
        return new java.text.SimpleDateFormat("EEE d MMM", java.util.Locale.US)
                .format(new java.util.Date()).toUpperCase(java.util.Locale.US);
    }

    /** "2h 5m" style, rounded up to the minute. */
    static String until(long ms) {
        long mins = (ms + 59999) / 60000;
        if (mins < 1) mins = 1;
        long d = mins / 1440, h = (mins % 1440) / 60, m = mins % 60;
        if (d > 0) return d + "d " + h + "h " + m + "m";
        if (h > 0) return h + "h " + m + "m";
        return m + "m";
    }

    static String hms(long secs) {
        long h = secs / 3600, m = (secs % 3600) / 60, s = secs % 60;
        return two((int) h) + ":" + two((int) m) + ":" + two((int) s);
    }
}
