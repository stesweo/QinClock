package app.qinclock;

import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** Alarm list. OK edits, "0" flips on/off, first row adds a new alarm. */
final class AlarmsScreen extends Screen {
    private LinearLayout list;

    AlarmsScreen(MainActivity a) {
        super(a);
    }

    @Override
    View build() {
        list = Ui.column(a);
        return Ui.scroll(a, list);
    }

    @Override
    void show() {
        refresh();
    }

    @Override
    String hint() {
        return "OK: edit    0: on/off    < >: tabs";
    }

    private void refresh() {
        int focusId = -2;
        View f = list.getFocusedChild();
        if (f != null && f.getTag() instanceof Integer) focusId = (Integer) f.getTag();

        list.removeAllViews();

        list.addView(new Dial(a, 200), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(200)));

        if (SettingsScreen.missingAccess(a) != null) {
            LinearLayout warn = Ui.row(a, true);
            warn.setTag(-3);
            warn.addView(Ui.text(a, "! ALLOW RING SCREEN", 14, Theme.error));
            warn.setOnClickListener(v -> SettingsScreen.requestAccess(a));
            list.addView(warn, Ui.rowLp());
        }

        LinearLayout add = Ui.row(a, true);
        add.setTag(-1);
        add.addView(Ui.text(a, "+ NEW ALARM", 15, Theme.accent));
        add.setOnClickListener(v -> a.push(new AlarmEditScreen(a, null)));
        list.addView(add, Ui.rowLp());

        View target = add;
        List<Alarm> alarms = Store.alarms(a);
        for (Alarm al : alarms) {
            View r = alarmRow(al);
            list.addView(r, Ui.rowLp());
            if (focusId == al.id || (focusId == -2 && target == add)) target = r;
        }
        if (alarms.isEmpty()) {
            TextView empty = Ui.text(a, "No alarms yet", 13, Theme.dim);
            empty.setPadding(Theme.dp(4), Theme.dp(12), 0, 0);
            list.addView(empty);
            target = add;
        }
        target.requestFocus();
    }

    private View alarmRow(final Alarm al) {
        LinearLayout r = Ui.row(a, true);
        r.setTag(al.id);

        LinearLayout left = Ui.column(a);
        boolean is24 = Fmt.is24(a);
        int color = al.enabled ? Theme.text : Theme.dim;

        if (!al.name.isEmpty()) {
            TextView name = Ui.text(a, al.name, 13, color);
            name.setSingleLine(true);
            name.setEllipsize(TextUtils.TruncateAt.END);
            name.setPadding(0, 0, Theme.dp(8), Theme.dp(6));
            left.addView(name);
        }

        LinearLayout time = new LinearLayout(a);
        time.setGravity(Gravity.BOTTOM);
        Digits digits = new Digits(a, 30, color);
        digits.setText(Fmt.two(is24 ? al.hour : Fmt.h12(al.hour)) + ":" + Fmt.two(al.minute));
        time.addView(digits);
        if (!is24) {
            TextView ap = Ui.text(a, al.hour < 12 ? "AM" : "PM", 11, color);
            ap.setPadding(Theme.dp(4), 0, 0, 0);
            time.addView(ap);
        }
        left.addView(time);

        // Day indicators, lit like a watch: M T W T F S S, or ONCE
        SpannableStringBuilder sb = new SpannableStringBuilder(al.days == 0 ? "ONCE" : "M T W T F S S");
        if (al.days != 0) {
            for (int i = 0; i < 7; i++) {
                if ((al.days & (1 << i)) == 0) {
                    sb.setSpan(new ForegroundColorSpan(Theme.ghost(Theme.text)), i * 2, i * 2 + 1,
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            }
        }
        TextView days = Ui.text(a, sb, 12, color);
        days.setPadding(0, Theme.dp(6), 0, 0);
        left.addView(days);
        r.addView(left, Ui.weight(1f));

        TextView flag = Ui.text(a, "", 12, Theme.text);
        Ui.flag(flag, al.enabled);
        flag.setOnClickListener(v -> toggle(al));
        flag.setFocusable(false);
        r.addView(flag);

        r.setOnClickListener(v -> a.push(new AlarmEditScreen(a, al)));
        r.setOnKeyListener((v, k, e) -> {
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0
                    && k == KeyEvent.KEYCODE_0) {
                toggle(al);
                return true;
            }
            return false;
        });
        return r;
    }

    private void toggle(Alarm al) {
        Alarm fresh = Store.alarm(a, al.id);
        if (fresh == null) return;
        fresh.enabled = !fresh.enabled;
        Store.upsert(a, fresh);
        Sched.rescheduleAll(a);
        if (fresh.enabled) {
            long t = fresh.nextTrigger(System.currentTimeMillis());
            if (t > 0) {
                Toast.makeText(a, "Rings in " + Fmt.until(t - System.currentTimeMillis()),
                        Toast.LENGTH_SHORT).show();
            }
        }
        refresh();
    }
}
