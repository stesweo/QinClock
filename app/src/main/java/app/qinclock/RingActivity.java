package app.qinclock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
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
 * Shown over the lock screen while an alarm or timer rings. OK dismisses; the power or end-call
 * key snoozes (RingService sees the screen go off); volume keys snooze too.
 */
public class RingActivity extends AppCompatActivity {
    /** Ignore OK right after appearing, so a press meant for another app does not dismiss. */
    private static final long OK_GUARD_MS = 700;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private int type;
    private int id;
    private long shownAt;
    private boolean okDown;
    private TextView kind;

    private final Runnable blink = new Runnable() {
        @Override
        public void run() {
            kind.setVisibility(kind.getVisibility() == View.VISIBLE ? View.INVISIBLE : View.VISIBLE);
            handler.postDelayed(this, 500);
        }
    };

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
        int oldType = type, oldId = id;
        read(i);
        if (type != oldType || id != oldId) build();
    }

    @Override
    protected void onResume() {
        super.onResume();
        RingService.uiVisible = true;
        if (!RingService.active) finishAndRemoveTask();
    }

    @Override
    protected void onPause() {
        RingService.uiVisible = false;
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(blink);
        unregisterReceiver(ended);
        super.onDestroy();
    }

    private void read(Intent i) {
        type = i.getIntExtra("type", Sched.TYPE_ALARM);
        id = i.getIntExtra("id", 0);
        shownAt = SystemClock.elapsedRealtime();
        okDown = false;
    }

    private void build() {
        boolean alarm = type == Sched.TYPE_ALARM;

        LinearLayout col = Ui.column(this);
        col.setPadding(Theme.dp(10), Theme.dp(10), Theme.dp(10), Theme.dp(10));
        col.setBackgroundColor(Theme.surface);

        LinearLayout face = Ui.column(this);
        face.setGravity(Gravity.CENTER);
        face.setBackground(Theme.shape(Theme.card, Theme.text, 2, 6));
        face.setPadding(Theme.dp(10), Theme.dp(10), Theme.dp(10), Theme.dp(10));

        kind = Ui.text(this, alarm ? "\u25CF ALARM \u25CF" : "\u25CF TIME UP \u25CF", 18, Theme.text);
        kind.setGravity(Gravity.CENTER);

        int h = 0, m = 0;
        Alarm al = alarm ? Store.alarm(this, id) : null;
        if (al != null) {
            h = al.hour;
            m = al.minute;
        } else if (alarm) {
            Calendar now = Calendar.getInstance();
            h = now.get(Calendar.HOUR_OF_DAY);
            m = now.get(Calendar.MINUTE);
        }
        boolean is24 = Fmt.is24(this);
        SegView time = new SegView(this, 72, Theme.text);
        time.setText(alarm ? Fmt.two(is24 ? h : Fmt.h12(h)) + ":" + Fmt.two(m) : "00:00");

        TextView sub = Ui.text(this, (alarm && !is24 ? (h < 12 ? "AM   " : "PM   ") : "")
                + Fmt.date(), 14, Theme.dim);
        sub.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams wide = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        face.addView(kind, wide);
        LinearLayout.LayoutParams timeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        timeLp.topMargin = Theme.dp(18);
        timeLp.bottomMargin = Theme.dp(12);
        face.addView(time, timeLp);
        face.addView(sub, wide);
        col.addView(face, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        key(col, "OK", alarm ? "DISMISS" : "STOP", RingService.ACTION_STOP);
        key(col, "\u23FB / END", alarm ? "SNOOZE " + Store.snoozeMin(this) + " MIN" : "STOP",
                alarm ? RingService.ACTION_SNOOZE : RingService.ACTION_STOP);

        setContentView(col);
        handler.removeCallbacks(blink);
        blink.run();
    }

    /** A key legend; also tappable. Not focusable, so OK always reaches dispatchKeyEvent. */
    private void key(LinearLayout parent, String key, String label, String action) {
        LinearLayout r = Ui.row(this, true);
        TextView cap = Ui.text(this, key, 13, Theme.onAccent);
        cap.setBackground(Theme.shape(Theme.accent, 0, 0, 4));
        cap.setPadding(Theme.dp(8), Theme.dp(5), Theme.dp(8), Theme.dp(5));
        r.addView(cap);
        TextView t = Ui.text(this, label, 16, Theme.text);
        t.setGravity(Gravity.END);
        r.addView(t, Ui.weight(1f));
        r.setOnClickListener(v -> send(action));
        r.setFocusable(false);
        parent.addView(r, Ui.rowLp());
    }

    private void send(String action) {
        startService(new Intent(this, RingService.class).setAction(action));
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int code = e.getKeyCode();
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        boolean first = down && e.getRepeatCount() == 0;
        String snooze = type == Sched.TYPE_ALARM ? RingService.ACTION_SNOOZE : RingService.ACTION_STOP;
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                // Act on release, and only for a press that started on this screen.
                if (first) {
                    okDown = SystemClock.elapsedRealtime() - shownAt >= OK_GUARD_MS;
                } else if (!down && okDown) {
                    okDown = false;
                    send(RingService.ACTION_STOP);
                }
                return true;
            case KeyEvent.KEYCODE_ENDCALL:
            case KeyEvent.KEYCODE_VOLUME_UP:
            case KeyEvent.KEYCODE_VOLUME_DOWN:
                if (first) send(snooze);
                return true;
            default:
                return super.dispatchKeyEvent(e);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        // Swallowed on purpose: a half-asleep Back press shouldn't silence the alarm.
    }
}
