package app.qinclock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Re-arms everything after boot, time/zone changes and app updates. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        Sched.rescheduleAll(c);
        if (Store.timerState(c) == 1) {
            long end = Store.timerEnd(c);
            if (end > System.currentTimeMillis()) {
                Sched.timer(c, end);
            } else {
                // It expired while the phone was off: ring now.
                c.startForegroundService(new Intent(c, RingService.class)
                        .setAction(RingService.ACTION_RING)
                        .putExtra("type", Sched.TYPE_TIMER).putExtra("id", 0));
            }
        }
    }
}
