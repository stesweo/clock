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

    /** The grey laid over whatever is selected. */
    static final int veil = 0x40909098;

    static int surface, card, cardHi, text, dim, accent, onAccent, accentCont, onAccentCont, error;
    /** Idle frames and unlit ticks. */
    static final int line = 0xFF38383A;
    private static float density = 2f;
    /** Inter (SIL Open Font License, see OFL.txt in assets). */
    static Typeface font = Typeface.DEFAULT_BOLD;

    static void init(Context c) {
        density = c.getResources().getDisplayMetrics().density;
        if (font == Typeface.DEFAULT_BOLD) {
            font = c.getResources().getFont(R.font.inter);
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

    /** A rounded card. A stroke of [text] means "selected" and shows as grey; [line] as a plain card. */
    static Drawable shape(int fill, int stroke, float strokeDp, float cutDp) {
        float radius = dp(Math.min(cutDp * 2.5f, 15f));
        if (stroke == text) {
            if (fill == text) return new Frame(text, 0, 0, radius);
            return new Frame(fill == 0 ? veil : cardHi, 0, 0, radius);
        }
        if (fill == 0 && stroke != line) return new Frame(0, stroke, dp(strokeDp), radius);
        return new Frame(fill == surface && stroke == line ? card : fill, 0, 0, radius);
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
