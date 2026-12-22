package app.qinclock;

import android.app.NotificationManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatDelegate;

/** Few settings, all cycled with OK. */
final class SettingsScreen extends Screen {
    private static final String[] THEMES = {"Dark", "Light", "System"};
    private static final String[] CLOCKS = {"System", "12-hour", "24-hour"};
    private static final int[] SNOOZE = {5, 10, 15, 20};
    private static final int[] SILENCE = {1, 5, 10, 15};

    private TextView vTheme;
    private TextView vClock;
    private TextView vSnooze;
    private TextView vSilence;
    private TextView vVibrate;
    private TextView vAccess;

    SettingsScreen(MainActivity a) {
        super(a);
    }

    @Override
    String hint() {
        return "OK: change    < >: tabs";
    }

    @Override
    View build() {
        LinearLayout col = Ui.column(a);
        vTheme = setting(col, "Theme", v -> {
            Store.setTheme(a, (Store.theme(a) + 1) % THEMES.length);
            AppCompatDelegate.setDefaultNightMode(Store.nightMode(a)); // recreates the activity
        });
        vClock = setting(col, "Clock format", v -> {
            Store.setClockMode(a, (Store.clockMode(a) + 1) % CLOCKS.length);
            render();
        });
        vSnooze = setting(col, "Snooze length", v -> {
            Store.setSnoozeMin(a, next(SNOOZE, Store.snoozeMin(a)));
            render();
        });
        vSilence = setting(col, "Silence after", v -> {
            Store.setSilenceMin(a, next(SILENCE, Store.silenceMin(a)));
            render();
        });
        vVibrate = setting(col, "Vibrate", v -> {
            Store.setVibrate(a, !Store.vibrate(a));
            render();
        });

        vAccess = setting(col, "Ring screen", v -> requestAccess(a));

        TextView about = Ui.text(a, "Qin Clock 1.0\nOK select  Up/Down move\n< > tabs  Menu: setup", 12, Theme.dim);
        about.setPadding(Theme.dp(6), Theme.dp(14), 0, 0);
        col.addView(about);

        render();
        return Ui.scroll(a, col);
    }

    @Override
    void show() {
        render();
    }

    private TextView setting(LinearLayout parent, String label, View.OnClickListener click) {
        LinearLayout r = Ui.row(a, true);
        r.addView(Ui.text(a, label, 15, Theme.text), Ui.weight(1f));
        TextView value = Ui.text(a, "", 15, Theme.accent);
        r.addView(value);
        r.setOnClickListener(click);
        parent.addView(r, Ui.rowLp());
        return value;
    }

    /** The first permission still missing for the ring screen, or null. */
    static Intent missingAccess(Context a) {
        NotificationManager nm = a.getSystemService(NotificationManager.class);
        Uri pkg = Uri.parse("package:" + a.getPackageName());
        if (!nm.areNotificationsEnabled()) {
            return new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, a.getPackageName());
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !nm.canUseFullScreenIntent()) {
            return new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg);
        }
        if (!Settings.canDrawOverlays(a)) {
            return new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg);
        }
        return null;
    }

    static void requestAccess(Context a) {
        Intent i = missingAccess(a);
        if (i == null) return;
        try {
            a.startActivity(i);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(a, "Allow it in Android Settings > Apps", Toast.LENGTH_LONG).show();
        }
    }

    private static int next(int[] values, int cur) {
        for (int i = 0; i < values.length; i++) if (values[i] == cur) return values[(i + 1) % values.length];
        return values[0];
    }

    private void render() {
        vTheme.setText(THEMES[Store.theme(a)]);
        vClock.setText(CLOCKS[Store.clockMode(a)]);
        vSnooze.setText(Store.snoozeMin(a) + " min");
        vSilence.setText(Store.silenceMin(a) + " min");
        vVibrate.setText(Store.vibrate(a) ? "On" : "Off");
        vAccess.setText(missingAccess(a) == null ? "Ready" : "Allow");
    }
}
