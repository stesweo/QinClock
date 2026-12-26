package app.qinclock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

/**
 * Every wake-up goes through AlarmManager.setAlarmClock(): exact, survives Doze, and needs no
 * extra permission. Nothing in this app runs in the background between alarms.
 */
final class Sched {
    private Sched() {}

    static final String ACTION_FIRE = "app.qinclock.FIRE";
    static final int TYPE_ALARM = 0;
    static final int TYPE_TIMER = 1;

    private static final int SNOOZE_BASE = 100000;
    private static final int TIMER_REQ = 99999;

    private static AlarmManager am(Context c) {
        return c.getSystemService(AlarmManager.class);
    }

    private static PendingIntent fire(Context c, int req, int type, int id, boolean create) {
        Intent i = new Intent(c, FireReceiver.class).setAction(ACTION_FIRE)
                .putExtra("type", type).putExtra("id", id);
        int flags = PendingIntent.FLAG_IMMUTABLE
                | (create ? PendingIntent.FLAG_UPDATE_CURRENT : PendingIntent.FLAG_NO_CREATE);
        return PendingIntent.getBroadcast(c, req, i, flags);
    }

    private static PendingIntent showIntent(Context c) {
        return PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
    }

    private static void set(Context c, long when, PendingIntent op) {
        am(c).setAlarmClock(new AlarmManager.AlarmClockInfo(when, showIntent(c)), op);
    }

    private static void cancel(Context c, PendingIntent p) {
        if (p != null) {
            am(c).cancel(p);
            p.cancel();
        }
    }

    static void schedule(Context c, Alarm a) {
        long t = a.nextTrigger(System.currentTimeMillis());
        if (t < 0) {
            cancelAlarm(c, a.id);
            return;
        }
        set(c, t, fire(c, a.id, TYPE_ALARM, a.id, true));
    }

    static void cancelAlarm(Context c, int id) {
        cancel(c, fire(c, id, TYPE_ALARM, id, false));
    }

    static void rescheduleAll(Context c) {
        for (Alarm a : Store.alarms(c)) {
            if (a.enabled) schedule(c, a);
            else cancelAlarm(c, a.id);
        }
        Widgets.refresh(c);
    }

    static void snooze(Context c, int alarmId, long when) {
        set(c, when, fire(c, SNOOZE_BASE + alarmId, TYPE_ALARM, alarmId, true));
    }

    static void timer(Context c, long when) {
        set(c, when, fire(c, TIMER_REQ, TYPE_TIMER, 0, true));
    }

    static void cancelTimer(Context c) {
        cancel(c, fire(c, TIMER_REQ, TYPE_TIMER, 0, false));
    }
}
