package app.qinclock;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;

import com.google.android.material.color.MaterialColors;

/**
 * Bridge from the Material 3 theme (see the themes.xml files under res) to the programmatic UI. Colors are
 * resolved once per Activity from theme attributes, so day/night switching and any future
 * palette change only needs touching the XML themes.
 */
final class Theme {
    private Theme() {}

    static int surface, card, cardHi, text, dim, accent, onAccent, accentCont, onAccentCont, error;
    /** Idle frames and unlit ticks. */
    static final int line = 0xFF1B6E62;
    private static float density = 2f;
    /** Cascadia Mono Bold, bundled in assets (SIL Open Font License, see OFL.txt beside it). */
    static Typeface font = Typeface.DEFAULT_BOLD;

    static void init(Context c) {
        density = c.getResources().getDisplayMetrics().density;
        if (font == Typeface.DEFAULT_BOLD) {
            font = new Typeface.Builder(c.getApplicationContext().getAssets(), "CascadiaMono.ttf")
                    .setFontVariationSettings("'wght' 700")
                    .setWeight(700)
                    .setFallback("monospace")
                    .build();
        }
        surface = col(c, com.google.android.material.R.attr.colorSurface);
        card = col(c, com.google.android.material.R.attr.colorSurfaceContainerHigh);
        cardHi = col(c, com.google.android.material.R.attr.colorSurfaceContainerHighest);
        text = col(c, com.google.android.material.R.attr.colorOnSurface);
        dim = col(c, com.google.android.material.R.attr.colorOnSurfaceVariant);
        accent = col(c, com.google.android.material.R.attr.colorPrimary);
        onAccent = col(c, com.google.android.material.R.attr.colorOnPrimary);
        accentCont = col(c, com.google.android.material.R.attr.colorPrimaryContainer);
        onAccentCont = col(c, com.google.android.material.R.attr.colorOnPrimaryContainer);
        error = col(c, com.google.android.material.R.attr.colorError);
    }

    private static int col(Context c, int attr) {
        return MaterialColors.getColor(c, attr, Color.MAGENTA);
    }

    /** The faint "unlit" shade of an LCD element. */
    static int ghost(int color) {
        return (color & 0x00FFFFFF) | 0x38000000;
    }

    /** For views the system builds, such as a dialog's title and buttons. */
    static void applyFont(View v) {
        if (v instanceof TextView) ((TextView) v).setTypeface(font);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) applyFont(g.getChildAt(i));
        }
    }

    static int dp(float v) {
        return Math.round(v * density);
    }

    /** A cut-corner panel. */
    static Drawable shape(int fill, int stroke, float strokeDp, float cutDp) {
        return new Frame(fill, stroke, dp(strokeDp), dp(Math.min(cutDp * 2f, 14f)));
    }

    /** Terminal panel; a bright heavy frame marks the D-pad cursor. */
    static Drawable rowBg() {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, shape(cardHi, text, 2.5f, 6));
        s.addState(new int[]{android.R.attr.state_pressed}, shape(cardHi, text, 2.5f, 6));
        s.addState(new int[]{}, shape(card, line, 1, 6));
        return s;
    }
}
