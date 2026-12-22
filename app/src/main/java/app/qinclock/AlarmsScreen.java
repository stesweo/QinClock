package app.qinclock;

import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.materialswitch.MaterialSwitch;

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

        LinearLayout add = Ui.row(a, true);
        add.setTag(-1);
        add.addView(Ui.text(a, "+  New alarm", 16, Theme.accent));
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
        left.addView(Ui.text(a, Fmt.time(a, al.hour, al.minute), 26,
                al.enabled ? Theme.text : Theme.dim));
        TextView days = Ui.text(a, al.daysLabel(), 12, Theme.dim);
        days.setPadding(0, Theme.dp(2), 0, 0);
        left.addView(days);
        r.addView(left, Ui.weight(1f));

        MaterialSwitch sw = new MaterialSwitch(a);
        sw.setChecked(al.enabled);
        sw.setFocusable(false);
        sw.setOnClickListener(v -> toggle(al));
        r.addView(sw);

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
