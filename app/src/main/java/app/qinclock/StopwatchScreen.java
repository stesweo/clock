package app.qinclock;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

/**
 * Stopwatch. OK start/stop, Up or # = lap while running, Down or * = reset while stopped.
 * Ticks (20 per second) only while this tab is on screen.
 */
final class StopwatchScreen extends Screen {
    private static final int MAX_LAPS = 50;
    private static final int SHOWN_LAPS = 4;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Digits disp;
    private LinearLayout lapBox;
    private TextView left, right;
    private boolean ticking;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            disp.setText(format(elapsed()));
            if (ticking && Store.swState(a) == 1) handler.postDelayed(this, 50);
        }
    };

    StopwatchScreen(MainActivity a) {
        super(a);
    }

    @Override
    View build() {
        LinearLayout col = Ui.column(a);
        col.setPadding(Theme.dp(8), Theme.dp(10), Theme.dp(8), 0);

        disp = new Digits(a, 50, Theme.text);
        disp.setText("00:00.00");
        col.addView(disp, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        left = Ui.round(a, "Reset", false, () -> {
            if (Store.swState(a) == 1) lap();
            else if (Store.swState(a) == 2) reset();
        });
        right = Ui.round(a, "Start", true, this::toggle);
        col.addView(Ui.pair(a, left, right));

        lapBox = Ui.column(a);
        lapBox.setPadding(Theme.dp(12), Theme.dp(8), Theme.dp(12), Theme.dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Theme.dp(10);
        col.addView(lapBox, lp);
        col.setOnClickListener(v -> toggle());
        return col;
    }

    @Override
    void show() {
        renderLaps();
        ticking = true;
        handler.removeCallbacks(tick);
        tick.run();
        a.refreshHint();
    }

    @Override
    void hide() {
        ticking = false;
        handler.removeCallbacks(tick);
    }

    @Override
    String hint() {
        switch (Store.swState(a)) {
            case 1: return "OK: stop    Up/#: lap";
            case 2: return "OK: resume    Down/*: reset";
            default: return "OK: start";
        }
    }

    @Override
    boolean key(int k, KeyEvent e) {
        int st = Store.swState(a);
        boolean first = e.getRepeatCount() == 0;
        if (k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER) {
            if (first) toggle();
            return true;
        }
        if (st == 1 && (k == KeyEvent.KEYCODE_DPAD_UP || k == KeyEvent.KEYCODE_POUND)) {
            if (first) lap();
            return true;
        }
        if (st == 2 && (k == KeyEvent.KEYCODE_DPAD_DOWN || k == KeyEvent.KEYCODE_STAR
                || k == KeyEvent.KEYCODE_DEL || k == KeyEvent.KEYCODE_CLEAR)) {
            if (first) reset();
            return true;
        }
        return st != 0 && (k == KeyEvent.KEYCODE_DPAD_UP || k == KeyEvent.KEYCODE_DPAD_DOWN);
    }

    private long elapsed() {
        int st = Store.swState(a);
        if (st == 1) {
            long now = SystemClock.elapsedRealtime();
            long base = Store.swBase(a);
            if (now < base) { // rebooted while running: the clock restarted, so start over
                Store.swSet(a, 0, 0, 0);
                Store.swSetLaps(a, new java.util.ArrayList<>());
                return 0;
            }
            return Store.swAcc(a) + (now - base);
        }
        return Store.swAcc(a);
    }

    private void toggle() {
        int st = Store.swState(a);
        long now = SystemClock.elapsedRealtime();
        if (st == 1) {
            Store.swSet(a, 2, 0, elapsed());
        } else {
            Store.swSet(a, 1, now, Store.swAcc(a));
        }
        changed();
    }

    private void lap() {
        List<Long> laps = Store.swLaps(a);
        laps.add(elapsed());
        while (laps.size() > MAX_LAPS) laps.remove(0);
        Store.swSetLaps(a, laps);
        renderLaps();
    }

    private void reset() {
        Store.swSet(a, 0, 0, 0);
        Store.swSetLaps(a, new java.util.ArrayList<>());
        changed();
    }

    private void changed() {
        renderLaps();
        a.refreshHint();
        handler.removeCallbacks(tick);
        tick.run();
    }

    private void renderLaps() {
        int state = Store.swState(a);
        left.setText(state == 1 ? "Lap" : "Reset");
        right.setText(state == 1 ? "Stop" : "Start");
        lapBox.removeAllViews();
        List<Long> laps = Store.swLaps(a);
        lapBox.setBackground(laps.isEmpty() ? null : new Frame(Theme.card, 0, 0, Theme.dp(12)));
        int from = Math.max(0, laps.size() - SHOWN_LAPS);
        for (int i = laps.size() - 1; i >= from; i--) {
            long t = laps.get(i);
            long split = t - (i > 0 ? laps.get(i - 1) : 0);
            TextView row = Ui.text(a, String.format(Locale.US, "#%d   %s   +%s",
                    i + 1, format(t), format(split)), 13, i == laps.size() - 1 ? Theme.text : Theme.dim);
            row.setFontFeatureSettings("tnum");
            row.setPadding(0, Theme.dp(2), 0, Theme.dp(2));
            lapBox.addView(row);
        }
    }

    private static String format(long ms) {
        long cs = (ms / 10) % 100, s = (ms / 1000) % 60, m = (ms / 60000) % 60, h = ms / 3600000;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
        return String.format(Locale.US, "%02d:%02d.%02d", m, s, cs);
    }
}
