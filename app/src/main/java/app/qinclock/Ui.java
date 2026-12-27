package app.qinclock;

import android.content.Context;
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
        t.setTypeface(Theme.font);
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

    /** The on/off switch of an alarm. */
    static void flag(TextView t, boolean on) {
        t.setText("");
        t.setContentDescription(on ? "On" : "Off");
        t.setWidth(Theme.dp(36));
        t.setHeight(Theme.dp(21));
        t.setBackground(Kit.switchDrawable(on));
    }

    /** A round touch button; the keys do the same, so it never takes the cursor. */
    static TextView round(Context c, String label, boolean solid, Runnable action) {
        TextView t = text(c, label, 13, solid ? Theme.onAccent : Theme.text);
        t.setGravity(Gravity.CENTER);
        t.setBackground(new Frame(solid ? Theme.text : Theme.cardHi, 0, 0, Theme.dp(34)));
        t.setOnClickListener(v -> action.run());
        t.setFocusable(false);
        return t;
    }

    /** Two round buttons at opposite ends of a row. */
    static LinearLayout pair(Context c, TextView left, TextView right) {
        LinearLayout l = new LinearLayout(c);
        l.setPadding(Theme.dp(14), Theme.dp(12), Theme.dp(14), 0);
        l.addView(left, new LinearLayout.LayoutParams(Theme.dp(68), Theme.dp(68)));
        l.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1f));
        l.addView(right, new LinearLayout.LayoutParams(Theme.dp(68), Theme.dp(68)));
        return l;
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
