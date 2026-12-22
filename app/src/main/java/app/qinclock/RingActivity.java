package app.qinclock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

/**
 * Full-screen, pitch-black display shown over the lock screen while an alarm or timer rings.
 * OK dismisses; Back snoozes, as do the volume keys and the power or end-call key (RingService
 * sees the screen go off).
 */
public class RingActivity extends AppCompatActivity {
    // Always the backlit palette, whatever the app theme: a ring screen should not glare.
    private static final int BLACK = 0xFF000000;
    private static final int GLOW = 0xFF7CF5D0;
    private static final int FADED = 0xFF4FAF99;

    /** Ignore OK right after appearing, so a press meant for another app does not dismiss. */
    private static final long OK_GUARD_MS = 700;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private int type;
    private int id;
    private long shownAt;
    private boolean okDown;
    private boolean backDown;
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
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().setStatusBarColor(BLACK);
        getWindow().setNavigationBarColor(BLACK);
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
        backDown = false;
    }

    private void build() {
        boolean alarm = type == Sched.TYPE_ALARM;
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

        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(Theme.dp(12), Theme.dp(12), Theme.dp(12), Theme.dp(12));
        col.setBackgroundColor(BLACK);

        TextView date = Ui.text(this, Fmt.date(), 13, FADED);
        date.setLetterSpacing(0.15f);
        col.addView(date, wrap(0));
        space(col, 1f);

        LinearLayout title = new LinearLayout(this);
        title.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_alarm);
        icon.setColorFilter(GLOW);
        title.addView(icon, new LinearLayout.LayoutParams(Theme.dp(20), Theme.dp(20)));
        kind = Ui.text(this, alarm ? "ALARM" : "TIME UP", 18, GLOW);
        kind.setPadding(Theme.dp(8), 0, 0, 0);
        kind.setSingleLine(true);
        kind.setEllipsize(TextUtils.TruncateAt.END);
        kind.setMaxWidth(getResources().getDisplayMetrics().widthPixels - Theme.dp(52));
        if (al != null && !al.name.isEmpty()) kind.setText(al.name);
        title.addView(kind);
        col.addView(title, wrap(0));

        SegView time = new SegView(this, 80, GLOW);
        time.setText(alarm ? Fmt.two(is24 ? h : Fmt.h12(h)) + ":" + Fmt.two(m) : "00:00");
        col.addView(time, wrap(14));
        if (alarm && !is24) col.addView(Ui.text(this, h < 12 ? "AM" : "PM", 14, FADED), wrap(8));
        space(col, 1.4f);

        if (alarm) {
            button(col, "SNOOZE", "BACK \u00B7 " + Store.snoozeMin(this) + " MIN", true,
                    RingService.ACTION_SNOOZE);
            button(col, "DISMISS", "OK", false, RingService.ACTION_STOP);
        } else {
            button(col, "STOP", "OK", true, RingService.ACTION_STOP);
        }

        setContentView(col);
        getWindow().getDecorView().setSystemUiVisibility(0); // light icons on black
        handler.removeCallbacks(blink);
        blink.run();
    }

    private static LinearLayout.LayoutParams wrap(float topDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = Theme.dp(topDp);
        return p;
    }

    private void space(LinearLayout parent, float weight) {
        parent.addView(new View(this), new LinearLayout.LayoutParams(0, 0, weight));
    }

    /** Big pill with its key printed underneath. Also tappable, but never focusable. */
    private void button(LinearLayout parent, String label, String key, boolean solid, String action) {
        LinearLayout b = Ui.column(this);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Theme.shape(solid ? GLOW : BLACK, FADED, solid ? 0 : 2, 30));
        TextView t = Ui.text(this, label, 20, solid ? BLACK : GLOW);
        t.setLetterSpacing(0.1f);
        TextView k = Ui.text(this, key, 10, solid ? BLACK : FADED);
        k.setPadding(0, Theme.dp(4), 0, 0);
        b.addView(t, wrap(0));
        b.addView(k, wrap(0));
        b.setOnClickListener(v -> send(action));
        b.setFocusable(false);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(58));
        p.topMargin = Theme.dp(8);
        parent.addView(b, p);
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
            case KeyEvent.KEYCODE_BACK:
                if (first) {
                    backDown = SystemClock.elapsedRealtime() - shownAt >= OK_GUARD_MS;
                } else if (!down && backDown) {
                    backDown = false;
                    send(snooze);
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
        // Back gesture or on-screen back button; the hardware key is handled above.
        send(type == Sched.TYPE_ALARM ? RingService.ACTION_SNOOZE : RingService.ACTION_STOP);
    }
}
