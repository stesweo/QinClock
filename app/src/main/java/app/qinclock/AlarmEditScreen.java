package app.qinclock;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.materialswitch.MaterialSwitch;

/**
 * Edit one alarm. Up/Down move between rows. On the time row: Left/Right change the highlighted
 * field, digits type it (auto-advance), OK moves to the next field. On the repeat row: Left/Right
 * move the cursor, OK or digits 1-7 toggle a day. Back saves.
 */
final class AlarmEditScreen extends Screen {
    private static final String[] DAY1 = {"M", "T", "W", "T", "F", "S", "S"};

    private final Alarm al;
    private final boolean isNew;
    private final boolean is24;
    private int hour;
    private int minute;
    private int days;
    private boolean enabled;

    private int field;
    private int typedCount;
    private int typedVal;
    private int dayCur;
    private boolean deleteArmed;
    private boolean skipSave;
    private boolean touched; // a new alarm is only created if the user changed something

    private LinearLayout timeRow;
    private LinearLayout daysRow;
    private TextView tvH;
    private TextView tvM;
    private TextView tvAp;
    private TextView daysLabel;
    private TextView enabledLabel;
    private MaterialSwitch enabledSwitch;
    private TextView deleteLabel;
    private final TextView[] dayTv = new TextView[7];

    AlarmEditScreen(MainActivity a, Alarm existing) {
        super(a);
        isNew = existing == null;
        al = isNew ? new Alarm(0, 7, 0, 0, true) : existing.copy();
        is24 = Fmt.is24(a);
        hour = al.hour;
        minute = al.minute;
        days = al.days;
        enabled = al.enabled;
    }

    @Override
    boolean sub() {
        return true;
    }

    @Override
    String title() {
        return isNew ? "New alarm" : "Edit alarm";
    }

    @Override
    String hint() {
        return "Up/Down: row   Back: save";
    }

    private int fields() {
        return is24 ? 2 : 3;
    }

    @Override
    View build() {
        LinearLayout col = Ui.column(a);

        // ---- time row
        timeRow = Ui.row(a, true);
        timeRow.setGravity(Gravity.CENTER);
        timeRow.setPadding(Theme.dp(8), Theme.dp(14), Theme.dp(8), Theme.dp(14));
        tvH = timeField();
        tvM = timeField();
        tvAp = Ui.text(a, "", 20, Theme.text);
        tvAp.setPadding(Theme.dp(8), Theme.dp(6), Theme.dp(8), Theme.dp(6));
        TextView colon = Ui.text(a, ":", 40, Theme.dim);
        timeRow.addView(tvH);
        timeRow.addView(colon);
        timeRow.addView(tvM);
        if (!is24) timeRow.addView(tvAp);
        timeRow.setOnClickListener(v -> nextField());
        timeRow.setOnFocusChangeListener((v, has) -> {
            field = 0;
            typedCount = 0;
            renderTime();
        });
        timeRow.setOnKeyListener((v, k, e) -> {
            if (e.getAction() != KeyEvent.ACTION_DOWN) return false;
            if (k == KeyEvent.KEYCODE_DPAD_LEFT) {
                change(-1);
                return true;
            }
            if (k == KeyEvent.KEYCODE_DPAD_RIGHT) {
                change(1);
                return true;
            }
            if (k >= KeyEvent.KEYCODE_0 && k <= KeyEvent.KEYCODE_9) {
                if (e.getRepeatCount() == 0) typeDigit(k - KeyEvent.KEYCODE_0);
                return true;
            }
            return false;
        });
        col.addView(timeRow, Ui.rowLp());

        // ---- repeat row
        daysRow = Ui.row(a, false);
        LinearLayout chips = new LinearLayout(a);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 7; i++) {
            TextView t = Ui.text(a, DAY1[i], 15, Theme.text);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Theme.dp(7), 0, Theme.dp(7));
            LinearLayout.LayoutParams lp = Ui.weight(1f);
            lp.leftMargin = Theme.dp(1);
            lp.rightMargin = Theme.dp(1);
            chips.addView(t, lp);
            dayTv[i] = t;
        }
        daysLabel = Ui.text(a, "", 12, Theme.dim);
        daysLabel.setGravity(Gravity.CENTER);
        daysLabel.setPadding(0, Theme.dp(6), 0, 0);
        daysRow.addView(chips);
        daysRow.addView(daysLabel);
        daysRow.setOnClickListener(v -> toggleDay(dayCur));
        daysRow.setOnFocusChangeListener((v, has) -> renderDays());
        daysRow.setOnKeyListener((v, k, e) -> {
            if (e.getAction() != KeyEvent.ACTION_DOWN) return false;
            if (k == KeyEvent.KEYCODE_DPAD_LEFT) {
                dayCur = Math.max(0, dayCur - 1);
                renderDays();
                return true;
            }
            if (k == KeyEvent.KEYCODE_DPAD_RIGHT) {
                dayCur = Math.min(6, dayCur + 1);
                renderDays();
                return true;
            }
            if (k >= KeyEvent.KEYCODE_1 && k <= KeyEvent.KEYCODE_7) {
                if (e.getRepeatCount() == 0) {
                    dayCur = k - KeyEvent.KEYCODE_1;
                    toggleDay(dayCur);
                }
                return true;
            }
            return false;
        });
        col.addView(daysRow, Ui.rowLp());

        // ---- enabled row
        LinearLayout en = Ui.row(a, true);
        enabledLabel = Ui.text(a, "", 16, Theme.text);
        en.addView(enabledLabel, Ui.weight(1f));
        enabledSwitch = new MaterialSwitch(a);
        enabledSwitch.setFocusable(false);
        enabledSwitch.setChecked(enabled);
        enabledSwitch.setOnClickListener(v -> toggleEnabled());
        en.addView(enabledSwitch);
        en.setOnClickListener(v -> toggleEnabled());
        col.addView(en, Ui.rowLp());

        // ---- delete row
        if (!isNew) {
            LinearLayout del = Ui.row(a, true);
            deleteLabel = Ui.text(a, "Delete alarm", 16, Theme.error);
            del.addView(deleteLabel);
            del.setOnClickListener(v -> {
                if (!deleteArmed) {
                    deleteArmed = true;
                    deleteLabel.setText("Press OK again to delete");
                } else {
                    Store.delete(a, al.id);
                    Sched.cancelAlarm(a, al.id);
                    skipSave = true;
                    a.pop();
                }
            });
            del.setOnFocusChangeListener((v, has) -> {
                if (!has) {
                    deleteArmed = false;
                    deleteLabel.setText("Delete alarm");
                }
            });
            col.addView(del, Ui.rowLp());
        }

        renderTime();
        renderDays();
        renderEnabled();
        return Ui.scroll(a, col);
    }

    @Override
    void focusFirst() {
        timeRow.requestFocus();
    }

    // ---- time editing ----------------------------------------------------------------------

    private TextView timeField() {
        TextView t = Ui.text(a, "00", 40, Theme.text);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Theme.dp(6), Theme.dp(2), Theme.dp(6), Theme.dp(2));
        return t;
    }

    private void style(TextView t, boolean selected) {
        t.setBackground(selected ? Theme.shape(Theme.accent, 0, 0, 10) : null);
        t.setTextColor(selected ? Theme.onAccent : Theme.text);
    }

    private void renderTime() {
        boolean f = timeRow.hasFocus();
        tvH.setText(Fmt.two(is24 ? hour : Fmt.h12(hour)));
        tvM.setText(Fmt.two(minute));
        tvAp.setText(hour < 12 ? "AM" : "PM");
        style(tvH, f && field == 0);
        style(tvM, f && field == 1);
        tvAp.setBackground(f && field == 2 ? Theme.shape(Theme.accent, 0, 0, 10) : null);
        tvAp.setTextColor(f && field == 2 ? Theme.onAccent : Theme.text);
    }

    private void nextField() {
        touched = true;
        typedCount = 0;
        if (field < fields() - 1) {
            field++;
            renderTime();
        } else {
            View n = timeRow.focusSearch(View.FOCUS_DOWN);
            if (n != null) n.requestFocus();
        }
    }

    private void setHour12(int h12) {
        hour = (h12 % 12) + (hour >= 12 ? 12 : 0);
    }

    private void change(int dir) {
        touched = true;
        typedCount = 0;
        if (field == 0) {
            if (is24) hour = (hour + dir + 24) % 24;
            else setHour12(((Fmt.h12(hour) - 1 + dir + 12) % 12) + 1);
        } else if (field == 1) {
            minute = (minute + dir + 60) % 60;
        } else {
            hour = (hour + 12) % 24;
        }
        renderTime();
    }

    private void typeDigit(int d) {
        touched = true;
        if (field == 2) {
            if (d == 2) hour = hour % 12;
            else if (d == 7) hour = hour % 12 + 12;
            renderTime();
            return;
        }
        int firstMax = field == 1 ? 5 : (is24 ? 2 : 1);
        if (typedCount == 0) {
            typedVal = d;
            typedCount = 1;
            applyValue(d, true);
            if (d > firstMax) advanceAfterType();
        } else {
            int v = typedVal * 10 + d;
            int max = field == 1 ? 59 : (is24 ? 23 : 12);
            if (v > max) v = d;
            applyValue(v, false);
            advanceAfterType();
        }
        renderTime();
    }

    private void applyValue(int v, boolean partial) {
        if (field == 1) {
            minute = v;
        } else if (is24) {
            hour = v;
        } else if (v >= 1 && v <= 12) {
            setHour12(v);
        } else if (!partial) {
            // "00" in 12-hour mode is meaningless; keep the previous hour
            return;
        }
    }

    private void advanceAfterType() {
        typedCount = 0;
        if (field < fields() - 1) field++;
    }

    // ---- repeat days -----------------------------------------------------------------------

    private void toggleDay(int i) {
        touched = true;
        days ^= (1 << i);
        renderDays();
    }

    private void renderDays() {
        boolean f = daysRow.hasFocus();
        for (int i = 0; i < 7; i++) {
            boolean on = (days & (1 << i)) != 0;
            int fill = on ? Theme.accent : Theme.cardHi;
            int stroke = Theme.text;
            dayTv[i].setBackground(Theme.shape(fill, stroke, f && i == dayCur ? 2f : 0f, 8));
            dayTv[i].setTextColor(on ? Theme.onAccent : Theme.dim);
        }
        daysLabel.setText(new Alarm(0, 0, 0, days, true).daysLabel());
    }

    // ---- enabled ---------------------------------------------------------------------------

    private void toggleEnabled() {
        touched = true;
        enabled = !enabled;
        renderEnabled();
    }

    private void renderEnabled() {
        enabledLabel.setText(enabled ? "Alarm on" : "Alarm off");
        enabledLabel.setTextColor(enabled ? Theme.text : Theme.dim);
        enabledSwitch.setChecked(enabled);
    }

    // ---- save ------------------------------------------------------------------------------

    @Override
    boolean back() {
        if (!skipSave && (!isNew || touched)) save();
        a.pop();
        return true;
    }

    private void save() {
        al.hour = hour;
        al.minute = minute;
        al.days = days;
        al.enabled = enabled;
        if (isNew) al.id = Store.newId(a);
        Store.upsert(a, al);
        Sched.rescheduleAll(a);
        if (al.enabled) {
            long t = al.nextTrigger(System.currentTimeMillis());
            if (t > 0) {
                Toast.makeText(a, "Rings in " + Fmt.until(t - System.currentTimeMillis()),
                        Toast.LENGTH_SHORT).show();
            }
        }
    }
}
