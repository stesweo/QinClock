package app.qinclock;

import android.net.Uri;

import java.util.Calendar;

/** One alarm. days is a bitmask: bit0 = Monday ... bit6 = Sunday; 0 = one-shot. */
final class Alarm {
    static final String[] DAY_SHORT = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

    int id;
    int hour;
    int minute;
    int days;
    boolean enabled;
    String name = ""; // optional, "" = unnamed

    Alarm(int id, int hour, int minute, int days, boolean enabled) {
        this.id = id;
        this.hour = hour;
        this.minute = minute;
        this.days = days;
        this.enabled = enabled;
    }

    Alarm copy() {
        Alarm c = new Alarm(id, hour, minute, days, enabled);
        c.name = name;
        return c;
    }

    /** Next trigger strictly after {@code now}, or -1 if none. */
    long nextTrigger(long now) {
        Calendar base = Calendar.getInstance();
        base.setTimeInMillis(now);
        for (int i = 0; i <= 7; i++) {
            Calendar t = (Calendar) base.clone();
            t.add(Calendar.DAY_OF_YEAR, i);
            t.set(Calendar.HOUR_OF_DAY, hour);
            t.set(Calendar.MINUTE, minute);
            t.set(Calendar.SECOND, 0);
            t.set(Calendar.MILLISECOND, 0);
            if (t.getTimeInMillis() <= now) continue;
            if (days != 0) {
                int bit = (t.get(Calendar.DAY_OF_WEEK) + 5) % 7; // Mon=0 ... Sun=6
                if ((days & (1 << bit)) == 0) continue;
            }
            return t.getTimeInMillis();
        }
        return -1;
    }

    String daysLabel() {
        if (days == 0) return "Once";
        if (days == 127) return "Every day";
        if (days == 31) return "Weekdays";
        if (days == 96) return "Weekends";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            if ((days & (1 << i)) != 0) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(DAY_SHORT[i]);
            }
        }
        return sb.toString();
    }

    String encode() {
        return id + "," + hour + "," + minute + "," + days + "," + (enabled ? 1 : 0)
                + "," + Uri.encode(name); // escapes the , and ; separators
    }

    static Alarm decode(String s) {
        String[] p = s.split(",");
        Alarm a = new Alarm(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                Integer.parseInt(p[3]), p[4].equals("1"));
        if (p.length > 5) a.name = Uri.decode(p[5]); // alarms saved before names have 5 parts
        return a;
    }
}
