package app.qinclock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

/**
 * Shown over the lock screen while an alarm or timer rings. Two big focus targets, nothing to
 * aim at with a thumb: OK on "Snooze" (focused first) or Down then OK on "Dismiss".
 * Volume keys snooze, like a bedside clock.
 */
public class RingActivity extends AppCompatActivity {
    private int type;
    private int id;

    private final BroadcastReceiver ended = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            finishAndRemoveTask();
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Theme.init(this);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        registerReceiver(ended, new IntentFilter(RingService.ACTION_ENDED));
        read(getIntent());
        build();
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        read(i);
        build();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!RingService.active) finishAndRemoveTask();
    }

    @Override
    protected void onDestroy() {
        unregisterReceiver(ended);
        super.onDestroy();
    }

    private void read(Intent i) {
        type = i.getIntExtra("type", Sched.TYPE_ALARM);
        id = i.getIntExtra("id", 0);
    }

    private void build() {
        boolean alarm = type == Sched.TYPE_ALARM;

        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER);
        col.setPadding(Theme.dp(16), Theme.dp(16), Theme.dp(16), Theme.dp(16));
        col.setBackgroundColor(Theme.surface);

        TextView kind = Ui.text(this, alarm ? "ALARM" : "TIMER", 13, Theme.accent);
        kind.setLetterSpacing(0.2f);

        String big;
        if (alarm) {
            Alarm al = Store.alarm(this, id);
            if (al != null) {
                big = Fmt.time(this, al.hour, al.minute);
            } else {
                Calendar now = Calendar.getInstance();
                big = Fmt.time(this, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE));
            }
        } else {
            big = "Time's up";
        }
        TextView time = Ui.text(this, big, alarm ? 44 : 36, Theme.text);
        time.setGravity(Gravity.CENTER);
        time.setPadding(0, Theme.dp(8), 0, Theme.dp(20));

        col.addView(kind);
        col.addView(time, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View first = null;
        if (alarm) {
            first = bigRow("Snooze " + Store.snoozeMin(this) + " min", false, RingService.ACTION_SNOOZE, col);
        }
        View stop = bigRow(alarm ? "Dismiss" : "Stop", true, RingService.ACTION_STOP, col);
        if (first == null) first = stop;

        setContentView(col);
        first.requestFocus();
    }

    private View bigRow(String label, boolean strong, String action, LinearLayout parent) {
        LinearLayout r = Ui.row(this, true);
        r.setGravity(Gravity.CENTER);
        r.setPadding(Theme.dp(12), Theme.dp(16), Theme.dp(12), Theme.dp(16));
        TextView t = Ui.text(this, label, 20, strong ? Theme.accent : Theme.text);
        r.addView(t);
        r.setOnClickListener(v -> startService(new Intent(this, RingService.class).setAction(action)));
        parent.addView(r, Ui.rowLp());
        return r;
    }

    @Override
    public boolean onKeyDown(int code, KeyEvent e) {
        if (code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN) {
            if (e.getRepeatCount() == 0) {
                startService(new Intent(this, RingService.class).setAction(
                        type == Sched.TYPE_ALARM ? RingService.ACTION_SNOOZE : RingService.ACTION_STOP));
            }
            return true;
        }
        return super.onKeyDown(code, e);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        // Swallowed on purpose: a half-asleep Back press shouldn't silence the alarm.
    }
}
