package app.qinclock;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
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
    private static float density = 2f;

    static void init(Context c) {
        density = c.getResources().getDisplayMetrics().density;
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
        return (color & 0x00FFFFFF) | 0x1C000000;
    }

    static int dp(float v) {
        return Math.round(v * density);
    }

    static GradientDrawable shape(int fill, int stroke, float strokeDp, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) g.setStroke(dp(strokeDp), stroke);
        return g;
    }

    /** LCD panel; a heavy ink frame marks the D-pad cursor. */
    static Drawable rowBg() {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, shape(cardHi, accent, 3, 4));
        s.addState(new int[]{android.R.attr.state_pressed}, shape(cardHi, accent, 3, 4));
        s.addState(new int[]{}, shape(card, ghost(text), 1, 4));
        return s;
    }
}
