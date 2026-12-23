package app.qinclock;

import android.os.SystemClock;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayDeque;
import java.util.Calendar;

/**
 * Single-activity shell: a tab strip, a content frame and a key-hint line. Navigation is
 * D-pad first: Left/Right switch tabs, Up/Down move the focus cursor, OK activates, Back
 * goes up one level.
 */
public class MainActivity extends AppCompatActivity {
    private static final String[] TABS = {"ALM", "TMR", "STW", "WLD", "SET"};

    private final Screen[] tabs = new Screen[TABS.length];
    private final TextView[] tabViews = new TextView[TABS.length];
    private final ArrayDeque<Screen> stack = new ArrayDeque<>();

    private FrameLayout content;
    private LinearLayout tabBar;
    private TextView title;
    private TextView hint;
    private TextView date;
    private TextView amPm;
    private Digits now;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            Calendar t = Calendar.getInstance();
            date.setText(Fmt.date());
            now.setText(Fmt.digits(MainActivity.this, t));
            amPm.setText(Fmt.is24(MainActivity.this) ? "" : t.get(Calendar.AM_PM) == Calendar.AM ? "AM" : "PM");
            // Tick on uptime seconds, as Android's own clocks do, so both change together.
            handler.postAtTime(this, (SystemClock.uptimeMillis() / 1000 + 1) * 1000);
        }
    };
    private int cur;
    private Screen shown;
    private boolean resumed;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Theme.init(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Theme.dp(8), Theme.dp(6), Theme.dp(8), Theme.dp(4));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(android.view.Gravity.CENTER_VERTICAL);
        date = Ui.text(this, Fmt.date(), 11, Theme.dim);
        top.addView(date, Ui.weight(1f));
        now = new Digits(this, 20, Theme.text);
        top.addView(now);
        amPm = Ui.text(this, "", 10, Theme.text);
        amPm.setPadding(Theme.dp(3), 0, 0, 0);
        top.addView(amPm);
        top.setPadding(Theme.dp(2), 0, Theme.dp(2), Theme.dp(4));
        root.addView(top, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            TextView t = Ui.text(this, TABS[i], 12, Theme.dim);
            t.setGravity(android.view.Gravity.CENTER);
            t.setPadding(0, Theme.dp(6), 0, Theme.dp(6));
            t.setOnClickListener(v -> showTab(idx));
            tabBar.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            tabViews[i] = t;
        }

        title = Ui.text(this, "", 16, Theme.accent);
        title.setPadding(Theme.dp(4), Theme.dp(6), 0, Theme.dp(6));
        title.setVisibility(View.GONE);

        content = new FrameLayout(this);

        hint = Ui.text(this, "", 11, Theme.dim);
        hint.setGravity(android.view.Gravity.CENTER);
        hint.setPadding(Theme.dp(2), Theme.dp(4), Theme.dp(2), Theme.dp(4));
        hint.setBackground(Theme.shape(0, Theme.line, 1, 4));

        root.addView(tabBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(hint, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(root);

        showTab(b != null ? b.getInt("tab", 0) : 0);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", cur);
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        handler.removeCallbacks(clockTick);
        clockTick.run();
        if (shown != null) shown.show();
    }

    @Override
    protected void onPause() {
        resumed = false;
        handler.removeCallbacks(clockTick);
        if (shown != null) shown.hide();
        super.onPause();
    }

    // ---- navigation ------------------------------------------------------------------------

    private Screen create(int i) {
        switch (i) {
            case 0: return new AlarmsScreen(this);
            case 1: return new TimerScreen(this);
            case 2: return new StopwatchScreen(this);
            case 3: return new WorldScreen(this);
            default: return new SettingsScreen(this);
        }
    }

    void showTab(int i) {
        while (!stack.isEmpty()) stack.pop();
        cur = i;
        if (tabs[i] == null) {
            tabs[i] = create(i);
            tabs[i].root = tabs[i].build();
        }
        present(tabs[i]);
    }

    void push(Screen s) {
        s.root = s.build();
        stack.push(s);
        present(s);
    }

    void pop() {
        if (stack.isEmpty()) return;
        stack.pop();
        present(stack.isEmpty() ? tabs[cur] : stack.peek());
    }

    void refreshHint() {
        if (shown != null) hint.setText(shown.hint());
    }

    private void present(Screen s) {
        if (shown != null && resumed) shown.hide();
        shown = s;
        content.removeAllViews();
        content.addView(s.root, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        boolean sub = s.sub();
        tabBar.setVisibility(sub ? View.GONE : View.VISIBLE);
        title.setVisibility(sub ? View.VISIBLE : View.GONE);
        if (sub) {
            title.setText(s.title());
        } else {
            for (int i = 0; i < TABS.length; i++) {
                boolean sel = i == cur;
                tabViews[i].setTextColor(sel ? Theme.onAccentCont : Theme.dim);
                tabViews[i].setBackground(sel ? Theme.shape(Theme.accentCont, Theme.text, 1, 4) : null);
            }
        }
        // The alarm list has the dial, so the small header clock would only repeat it.
        int small = !sub && cur == 0 ? View.INVISIBLE : View.VISIBLE;
        now.setVisibility(small);
        amPm.setVisibility(small);
        refreshHint();
        if (resumed) s.show();
        s.focusFirst();
    }

    @Override
    public boolean onKeyDown(int code, KeyEvent e) {
        if (shown != null && shown.key(code, e)) return true;
        if (stack.isEmpty() && e.getRepeatCount() == 0) {
            switch (code) {
                case KeyEvent.KEYCODE_DPAD_LEFT:
                    showTab((cur + TABS.length - 1) % TABS.length);
                    return true;
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                    showTab((cur + 1) % TABS.length);
                    return true;
                case KeyEvent.KEYCODE_MENU:
                    showTab(TABS.length - 1);
                    return true;
                default:
                    break;
            }
        }
        return super.onKeyDown(code, e);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (shown != null && shown.back()) return;
        if (!stack.isEmpty()) {
            pop();
        } else if (cur != 0) {
            showTab(0);
        } else {
            super.onBackPressed();
        }
    }
}
