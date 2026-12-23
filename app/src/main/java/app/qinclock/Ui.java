package app.qinclock;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.util.TypedValue;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class Ui {
    private Ui() {}

    static TextView text(Context c, CharSequence s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        if (color == Theme.text) t.setShadowLayer(Theme.dp(3), 0, 0, (color & 0xFFFFFF) | 0x80000000);
        return t;
    }

    /** A focusable, clickable card: DPAD_CENTER / Enter triggers its click listener. */
    static LinearLayout row(Context c, boolean horizontal) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(horizontal ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        l.setFocusable(true);
        l.setClickable(true);
        l.setBackground(Theme.rowBg());
        l.setPadding(Theme.dp(12), Theme.dp(8), Theme.dp(12), Theme.dp(8));
        if (horizontal) l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static LinearLayout.LayoutParams rowLp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = Theme.dp(4);
        return p;
    }

    static LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w);
    }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    /** Small boxed ON/OFF indicator, solid when on. */
    static void flag(TextView t, boolean on) {
        t.setText(on ? "ON" : "OFF");
        t.setTextColor(on ? Theme.onAccent : Theme.dim);
        t.setBackground(Theme.shape(on ? Theme.accent : 0, Theme.dim, on ? 0 : 1, 3));
        t.setPadding(Theme.dp(6), Theme.dp(4), Theme.dp(6), Theme.dp(4));
    }

    static ScrollView scroll(Context c, View content) {
        ScrollView s = new ScrollView(c);
        s.setVerticalScrollBarEnabled(false);
        s.setPadding(Theme.dp(2), Theme.dp(2), Theme.dp(2), Theme.dp(2));
        s.setClipToPadding(false);
        s.addView(content);
        return s;
    }
}
