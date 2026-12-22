package app.qinclock;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** All persistence lives here: one SharedPreferences file, no database. */
final class Store {
    private Store() {}

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("qc", Context.MODE_PRIVATE);
    }

    // ---- alarms ----------------------------------------------------------------------------

    static List<Alarm> alarms(Context c) {
        List<Alarm> out = new ArrayList<>();
        String s = sp(c).getString("alarms", "");
        if (!s.isEmpty()) {
            for (String part : s.split(";")) {
                try {
                    out.add(Alarm.decode(part));
                } catch (Exception ignored) {
                    // skip corrupt entry
                }
            }
        }
        Collections.sort(out, (x, y) -> (x.hour * 60 + x.minute) - (y.hour * 60 + y.minute));
        return out;
    }

    static void saveAlarms(Context c, List<Alarm> list) {
        StringBuilder sb = new StringBuilder();
        for (Alarm a : list) {
            if (sb.length() > 0) sb.append(';');
            sb.append(a.encode());
        }
        sp(c).edit().putString("alarms", sb.toString()).apply();
    }

    static Alarm alarm(Context c, int id) {
        for (Alarm a : alarms(c)) if (a.id == id) return a;
        return null;
    }

    static void upsert(Context c, Alarm alarm) {
        List<Alarm> list = alarms(c);
        boolean found = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == alarm.id) {
                list.set(i, alarm);
                found = true;
            }
        }
        if (!found) list.add(alarm);
        saveAlarms(c, list);
    }

    static void delete(Context c, int id) {
        List<Alarm> list = alarms(c);
        for (int i = list.size() - 1; i >= 0; i--) if (list.get(i).id == id) list.remove(i);
        saveAlarms(c, list);
    }

    static int newId(Context c) {
        SharedPreferences p = sp(c);
        int id = p.getInt("next_id", 1);
        p.edit().putInt("next_id", id + 1).apply();
        return id;
    }

    // ---- settings --------------------------------------------------------------------------

    /** 0 = dark, 1 = light, 2 = follow system. */
    static int theme(Context c) { return sp(c).getInt("theme", 0); }
    static void setTheme(Context c, int v) { sp(c).edit().putInt("theme", v).apply(); }

    static int nightMode(Context c) {
        switch (theme(c)) {
            case 1: return AppCompatDelegate.MODE_NIGHT_NO;
            case 2: return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            default: return AppCompatDelegate.MODE_NIGHT_YES;
        }
    }

    /** 0 = follow system, 1 = 12-hour, 2 = 24-hour. */
    static int clockMode(Context c) { return sp(c).getInt("clock", 0); }
    static void setClockMode(Context c, int v) { sp(c).edit().putInt("clock", v).apply(); }

    static int snoozeMin(Context c) { return sp(c).getInt("snooze", 10); }
    static void setSnoozeMin(Context c, int v) { sp(c).edit().putInt("snooze", v).apply(); }

    static int silenceMin(Context c) { return sp(c).getInt("silence", 5); }
    static void setSilenceMin(Context c, int v) { sp(c).edit().putInt("silence", v).apply(); }

    static boolean vibrate(Context c) { return sp(c).getBoolean("vibrate", true); }
    static void setVibrate(Context c, boolean v) { sp(c).edit().putBoolean("vibrate", v).apply(); }

    // ---- timer -----------------------------------------------------------------------------
    // state: 0 idle, 1 running, 2 paused

    static int timerState(Context c) { return sp(c).getInt("t_state", 0); }
    static long timerTotal(Context c) { return sp(c).getLong("t_total", 300000L); }
    static long timerEnd(Context c) { return sp(c).getLong("t_end", 0); }
    static long timerLeft(Context c) { return sp(c).getLong("t_left", 0); }

    static void timerSet(Context c, int state, long total, long end, long left) {
        sp(c).edit().putInt("t_state", state).putLong("t_total", total)
                .putLong("t_end", end).putLong("t_left", left).apply();
    }

    // ---- stopwatch -------------------------------------------------------------------------
    // state: 0 idle, 1 running, 2 stopped

    static int swState(Context c) { return sp(c).getInt("s_state", 0); }
    static long swBase(Context c) { return sp(c).getLong("s_base", 0); }
    static long swAcc(Context c) { return sp(c).getLong("s_acc", 0); }

    static void swSet(Context c, int state, long base, long acc) {
        sp(c).edit().putInt("s_state", state).putLong("s_base", base).putLong("s_acc", acc).apply();
    }

    static List<Long> swLaps(Context c) {
        List<Long> out = new ArrayList<>();
        String s = sp(c).getString("s_laps", "");
        if (!s.isEmpty()) {
            for (String p : s.split(",")) {
                try {
                    out.add(Long.parseLong(p));
                } catch (NumberFormatException ignored) {
                    // skip
                }
            }
        }
        return out;
    }

    static void swSetLaps(Context c, List<Long> laps) {
        StringBuilder sb = new StringBuilder();
        for (long l : laps) {
            if (sb.length() > 0) sb.append(',');
            sb.append(l);
        }
        sp(c).edit().putString("s_laps", sb.toString()).apply();
    }

    // ---- world clock -----------------------------------------------------------------------

    static List<String> cities(Context c) {
        List<String> out = new ArrayList<>();
        String s = sp(c).getString("cities", "");
        if (!s.isEmpty()) Collections.addAll(out, s.split(","));
        return out;
    }

    static void saveCities(Context c, List<String> ids) {
        StringBuilder sb = new StringBuilder();
        for (String id : ids) {
            if (sb.length() > 0) sb.append(',');
            sb.append(id);
        }
        sp(c).edit().putString("cities", sb.toString()).apply();
    }
}
