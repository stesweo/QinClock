package app.qinclock;

import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * One countdown timer. Idle: type digits (microwave style), Up/Down = +/-1 min, OK starts.
 * Running: OK pauses, Del or * stops. The end time is held by AlarmManager, not by this screen.
 */
final class TimerScreen extends Screen {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView disp;
    private TextView sub;
    private Bar bar;
    private int digits = 500; // HHMMSS as a number, e.g. 500 = 00:05:00
    private boolean ticking;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            render();
            if (ticking && Store.timerState(a) == 1) handler.postDelayed(this, 250);
        }
    };

    TimerScreen(MainActivity a) {
        super(a);
    }

    @Override
    View build() {
        LinearLayout col = Ui.column(a);
        col.setGravity(Gravity.CENTER);
        col.setPadding(Theme.dp(8), 0, Theme.dp(8), 0);

        disp = Ui.text(a, "00:05:00", 40, Theme.text);
        disp.setTypeface(Typeface.DEFAULT_BOLD);
        disp.setFontFeatureSettings("tnum");
        disp.setGravity(Gravity.CENTER);

        sub = Ui.text(a, "", 14, Theme.dim);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, Theme.dp(8), 0, Theme.dp(14));

        bar = new Bar(a);

        col.addView(disp, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(sub, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(8)));
        col.setOnClickListener(v -> primary());
        digits = digitsFromSecs(Store.timerTotal(a) / 1000);
        return col;
    }

    @Override
    void show() {
        if (Store.timerState(a) == 0) digits = digitsFromSecs(Store.timerTotal(a) / 1000);
        ticking = true;
        handler.removeCallbacks(tick);
        tick.run();
        a.refreshHint();
    }

    @Override
    void hide() {
        ticking = false;
        handler.removeCallbacks(tick);
    }

    @Override
    String hint() {
        switch (Store.timerState(a)) {
            case 1: return "OK: pause    Del/*: stop";
            case 2: return "OK: resume    Del/*: stop";
            default: return "0-9: time  Up/Dn: 1 min  OK: start";
        }
    }

    // ---- keys ------------------------------------------------------------------------------

    @Override
    boolean key(int k, KeyEvent e) {
        int st = Store.timerState(a);
        if (k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER) {
            if (e.getRepeatCount() == 0) primary();
            return true;
        }
        if (st == 0) {
            if (k >= KeyEvent.KEYCODE_0 && k <= KeyEvent.KEYCODE_9) {
                long v = digits * 10L + (k - KeyEvent.KEYCODE_0);
                if (v <= 999999L) digits = (int) v;
                render();
                return true;
            }
            if (k == KeyEvent.KEYCODE_DEL) {
                digits /= 10;
                render();
                return true;
            }
            if (k == KeyEvent.KEYCODE_CLEAR || k == KeyEvent.KEYCODE_STAR) {
                digits = 0;
                render();
                return true;
            }
            if (k == KeyEvent.KEYCODE_DPAD_UP || k == KeyEvent.KEYCODE_DPAD_DOWN) {
                long secs = Math.max(0, Math.min(359999, secsFromDigits(digits)
                        + (k == KeyEvent.KEYCODE_DPAD_UP ? 60 : -60)));
                digits = digitsFromSecs(secs);
                render();
                return true;
            }
        } else if (k == KeyEvent.KEYCODE_DEL || k == KeyEvent.KEYCODE_CLEAR
                || k == KeyEvent.KEYCODE_STAR) {
            stop();
            return true;
        }
        return false;
    }

    private static long secsFromDigits(int d) {
        long h = d / 10000, m = (d / 100) % 100, s = d % 100;
        return h * 3600 + m * 60 + s;
    }

    private static int digitsFromSecs(long secs) {
        long h = Math.min(99, secs / 3600), m = (secs % 3600) / 60, s = secs % 60;
        return (int) (h * 10000 + m * 100 + s);
    }

    // ---- state changes ---------------------------------------------------------------------

    private void primary() {
        switch (Store.timerState(a)) {
            case 0: start(); break;
            case 1: pause(); break;
            default: resume(); break;
        }
    }

    private void start() {
        long secs = secsFromDigits(digits);
        if (secs <= 0) {
            Toast.makeText(a, "Enter a time first", Toast.LENGTH_SHORT).show();
            return;
        }
        long end = System.currentTimeMillis() + secs * 1000L;
        Store.timerSet(a, 1, secs * 1000L, end, 0);
        Sched.timer(a, end);
        changed();
    }

    private void pause() {
        long left = Math.max(0, Store.timerEnd(a) - System.currentTimeMillis());
        Sched.cancelTimer(a);
        Store.timerSet(a, 2, Store.timerTotal(a), 0, left);
        changed();
    }

    private void resume() {
        long end = System.currentTimeMillis() + Store.timerLeft(a);
        Store.timerSet(a, 1, Store.timerTotal(a), end, 0);
        Sched.timer(a, end);
        changed();
    }

    private void stop() {
        Sched.cancelTimer(a);
        Store.timerSet(a, 0, Store.timerTotal(a), 0, 0);
        digits = digitsFromSecs(Store.timerTotal(a) / 1000);
        changed();
    }

    private void changed() {
        a.refreshHint();
        handler.removeCallbacks(tick);
        tick.run();
    }

    // ---- drawing ---------------------------------------------------------------------------

    private void render() {
        int st = Store.timerState(a);
        long total = Store.timerTotal(a);
        if (st == 0) {
            disp.setText(String.format(java.util.Locale.US, "%02d:%02d:%02d",
                    digits / 10000, (digits / 100) % 100, digits % 100));
            disp.setTextColor(Theme.text);
            sub.setText("Type a time, then OK");
            bar.setFraction(0f);
            return;
        }
        long left = st == 1 ? Math.max(0, Store.timerEnd(a) - System.currentTimeMillis())
                : Store.timerLeft(a);
        disp.setText(Fmt.hms((left + 999) / 1000));
        disp.setTextColor(st == 2 ? Theme.dim : Theme.text);
        sub.setText(st == 2 ? "Paused" : "of " + Fmt.hms(total / 1000));
        bar.setFraction(total > 0 ? 1f - (float) left / total : 0f);
    }
}
