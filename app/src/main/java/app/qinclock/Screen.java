package app.qinclock;

import android.view.KeyEvent;
import android.view.View;

/** One page of the app. Tabs live forever once built; sub-screens are rebuilt each push. */
abstract class Screen {
    final MainActivity a;
    View root;

    Screen(MainActivity a) {
        this.a = a;
    }

    abstract View build();

    /** Visible and the activity is resumed: refresh data, start tickers. */
    void show() {}

    /** Hidden or activity paused: stop tickers. */
    void hide() {}

    /** First chance at a key press (ACTION_DOWN). Return true if consumed. */
    boolean key(int code, KeyEvent e) {
        return false;
    }

    /** Back pressed. Return true if consumed. */
    boolean back() {
        return false;
    }

    String hint() {
        return "";
    }

    /** Sub-screens hide the tab bar and show title() instead. */
    boolean sub() {
        return false;
    }

    String title() {
        return "";
    }

    void focusFirst() {
        if (root != null && root.findFocus() == null) root.requestFocus();
    }
}
