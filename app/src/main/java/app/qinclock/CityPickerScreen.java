package app.qinclock;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;
import java.util.TimeZone;

/** Pick a city to add: Up/Down to browse, OK to add, Back to cancel. */
final class CityPickerScreen extends Screen {
    CityPickerScreen(MainActivity a) {
        super(a);
    }

    @Override
    boolean sub() {
        return true;
    }

    @Override
    String title() {
        return "Add city";
    }

    @Override
    String hint() {
        return "Up/Down: browse   OK: add   Back: cancel";
    }

    @Override
    View build() {
        LinearLayout list = Ui.column(a);
        List<String> have = Store.cities(a);
        for (String[] c : Cities.ALL) {
            final String id = c[1];
            if (have.contains(id)) continue;
            LinearLayout r = Ui.row(a, true);
            r.addView(Ui.text(a, c[0], 16, Theme.text), Ui.weight(1f));
            TextView off = Ui.text(a, offset(id), 12, Theme.dim);
            r.addView(off);
            r.setOnClickListener(v -> {
                List<String> ids = Store.cities(a);
                ids.add(id);
                Store.saveCities(a, ids);
                a.pop();
            });
            list.addView(r, Ui.rowLp());
        }
        return Ui.scroll(a, list);
    }

    private static String offset(String id) {
        long now = System.currentTimeMillis();
        int min = TimeZone.getTimeZone(id).getOffset(now) / 60000;
        int abs = Math.abs(min);
        return "UTC" + (min < 0 ? "-" : "+") + (abs / 60) + (abs % 60 != 0 ? ":" + Fmt.two(abs % 60) : "");
    }
}
