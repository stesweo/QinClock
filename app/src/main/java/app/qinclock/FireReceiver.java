package app.qinclock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Alarm clock / timer went off: hand over to the ringing service. */
public class FireReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        Intent s = new Intent(c, RingService.class).setAction(RingService.ACTION_RING)
                .putExtra("type", i.getIntExtra("type", Sched.TYPE_ALARM))
                .putExtra("id", i.getIntExtra("id", 0));
        c.startForegroundService(s);
    }
}
