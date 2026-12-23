package app.qinclock;

import android.os.SystemClock;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/** World clock. Local time first, then saved cities. OK on a city twice removes it. */
final class WorldScreen extends Screen {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout list;
    private final List<Runnable> updaters = new ArrayList<>();
    private boolean ticking;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            for (Runnable r : updaters) r.run();
            // Tick on uptime seconds, as Android's own clocks do, so both change together.
            if (ticking) handler.postAtTime(this, (SystemClock.uptimeMillis() / 1000 + 1) * 1000);
        }
    };

    WorldScreen(MainActivity a) {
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
        ticking = true;
        handler.removeCallbacks(tick);
        tick.run();
    }

    @Override
    void hide() {
        ticking = false;
        handler.removeCallbacks(tick);
    }

    @Override
    String hint() {
        return "OK: select    < >: tabs";
    }

    private void refresh() {
        String focusTag = null;
        View f = list.getFocusedChild();
        if (f != null && f.getTag() instanceof String) focusTag = (String) f.getTag();

        list.removeAllViews();
        updaters.clear();

        LinearLayout add = Ui.row(a, true);
        add.setTag("+");
        add.addView(Ui.text(a, "+ ADD CITY", 15, Theme.accent));
        add.setOnClickListener(v -> a.push(new CityPickerScreen(a)));
        list.addView(add, Ui.rowLp());

        View target = add;
        list.addView(cityRow("Local", TimeZone.getDefault().getID(), false), Ui.rowLp());
        for (String id : Store.cities(a)) {
            View r = cityRow(Cities.nameOf(id), id, true);
            list.addView(r, Ui.rowLp());
            if (id.equals(focusTag)) target = r;
        }
        target.requestFocus();
    }

    private View cityRow(final String name, final String zoneId, final boolean removable) {
        final TimeZone tz = TimeZone.getTimeZone(zoneId);
        final LinearLayout r = Ui.row(a, true);
        r.setTag(zoneId);

        LinearLayout left = Ui.column(a);
        final TextView nameTv = Ui.text(a, name, 16, Theme.text);
        final TextView subTv = Ui.text(a, "", 12, Theme.dim);
        subTv.setPadding(0, Theme.dp(2), 0, 0);
        left.addView(nameTv);
        left.addView(subTv);
        r.addView(left, Ui.weight(1f));

        final Digits timeTv = new Digits(a, 20, Theme.text);
        r.addView(timeTv);
        final TextView apTv = Ui.text(a, "", 10, Theme.text);
        apTv.setPadding(Theme.dp(3), 0, 0, 0);
        if (!Fmt.is24(a)) r.addView(apTv);

        final boolean[] armed = {false};
        updaters.add(() -> {
            if (armed[0]) return;
            long now = System.currentTimeMillis();
            Calendar there = Calendar.getInstance(tz);
            there.setTimeInMillis(now);
            int h = there.get(Calendar.HOUR_OF_DAY);
            timeTv.setText(Fmt.digits(a, there));
            apTv.setText(h < 12 ? "AM" : "PM");
            subTv.setText(describe(tz, now));
        });

        if (removable) {
            r.setOnClickListener(v -> {
                if (!armed[0]) {
                    armed[0] = true;
                    subTv.setText("Press OK again to remove");
                    subTv.setTextColor(Theme.error);
                } else {
                    List<String> ids = Store.cities(a);
                    ids.remove(zoneId);
                    Store.saveCities(a, ids);
                    refresh();
                }
            });
            r.setOnFocusChangeListener((v, has) -> {
                if (!has && armed[0]) {
                    armed[0] = false;
                    subTv.setTextColor(Theme.dim);
                    for (Runnable u : updaters) u.run();
                }
            });
        }
        return r;
    }

    /** "Today, +5h30m" style line relative to this phone's own zone. */
    private static String describe(TimeZone tz, long now) {
        TimeZone local = TimeZone.getDefault();
        Calendar there = Calendar.getInstance(tz);
        Calendar here = Calendar.getInstance(local);
        there.setTimeInMillis(now);
        here.setTimeInMillis(now);

        int dayDiff = (there.get(Calendar.YEAR) - here.get(Calendar.YEAR)) * 366
                + (there.get(Calendar.DAY_OF_YEAR) - here.get(Calendar.DAY_OF_YEAR));
        String day = dayDiff == 0 ? "Today" : (dayDiff > 0 ? "Tomorrow" : "Yesterday");

        int diffMin = (tz.getOffset(now) - local.getOffset(now)) / 60000;
        if (diffMin == 0) return day + ", same time";
        int abs = Math.abs(diffMin);
        String off = (diffMin > 0 ? "+" : "-") + (abs / 60) + "h" + (abs % 60 != 0 ? Fmt.two(abs % 60) + "m" : "");
        return day + ", " + off;
    }
}
