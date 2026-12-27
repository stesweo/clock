package app.qinclock;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayDeque;

/**
 * Single-activity shell: a content frame, a key-hint line and a bottom bar. Navigation is
 * D-pad first: Left/Right switch tabs, Up/Down move the focus cursor, OK activates, Back
 * goes up one level.
 */
public class MainActivity extends AppCompatActivity {
    private static final int TABS = 5;
    /** Screen numbers (see create) in the order they sit on the bottom bar. */
    private static final int[] ORDER = {3, 0, 2, 1, 4};

    private final Screen[] tabs = new Screen[TABS];
    private final ArrayDeque<Screen> stack = new ArrayDeque<>();

    private FrameLayout content;
    private NavBar nav;
    private TextView title;
    private TextView hint;
    private int cur;
    private Screen shown;
    private boolean resumed;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Theme.init(this);

        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setBackgroundColor(Theme.surface);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Theme.dp(10), Theme.dp(8), Theme.dp(10), Theme.dp(2));

        title = Ui.text(this, "", 24, Theme.text);
        title.setPadding(Theme.dp(4), Theme.dp(2), 0, Theme.dp(8));

        content = new FrameLayout(this);

        hint = Ui.text(this, "", 10, Theme.dim);
        hint.setGravity(android.view.Gravity.CENTER);
        hint.setPadding(Theme.dp(2), Theme.dp(3), Theme.dp(2), Theme.dp(3));

        root.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(hint, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        screen.addView(root, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        nav = new NavBar(this, new int[]{R.drawable.nav_globe, R.drawable.nav_alarm, R.drawable.nav_watch,
                R.drawable.nav_timer, R.drawable.nav_gear},
                new String[]{"World Clock", "Alarms", "Stopwatch", "Timers", "Settings"},
                Theme.font, at -> showTab(ORDER[at]));
        screen.addView(nav, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(screen);

        showTab(b != null ? b.getInt("tab", 0) : 0);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", cur);
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        if (shown != null) shown.show();
    }

    @Override
    protected void onPause() {
        resumed = false;
        if (shown != null) shown.hide();
        super.onPause();
    }

    // ---- navigation ------------------------------------------------------------------------

    private static int place(int screen) {
        for (int i = 0; i < TABS; i++) if (ORDER[i] == screen) return i;
        return 0;
    }

    private Screen create(int i) {
        switch (i) {
            case 0: return new AlarmsScreen(this);
            case 1: return new TimerScreen(this);
            case 2: return new StopwatchScreen(this);
            case 3: return new WorldScreen(this);
            default: return new SettingsScreen(this);
        }
    }

    void showTab(int i) {
        while (!stack.isEmpty()) stack.pop();
        cur = i;
        if (tabs[i] == null) {
            tabs[i] = create(i);
            tabs[i].root = tabs[i].build();
        }
        present(tabs[i]);
    }

    void push(Screen s) {
        s.root = s.build();
        stack.push(s);
        present(s);
    }

    void pop() {
        if (stack.isEmpty()) return;
        stack.pop();
        present(stack.isEmpty() ? tabs[cur] : stack.peek());
    }

    void refreshHint() {
        if (shown == null) return;
        String text = shown.hint();
        hint.setText(text);
        hint.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void present(Screen s) {
        if (shown != null && resumed) shown.hide();
        shown = s;
        content.removeAllViews();
        content.addView(s.root, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        boolean sub = s.sub();
        nav.setVisibility(sub ? View.GONE : View.VISIBLE);
        // The alarm list is headed by the clock face, so it needs no title.
        boolean named = sub || cur != 0;
        title.setVisibility(named ? View.VISIBLE : View.GONE);
        if (sub) {
            title.setText(s.title());
        } else {
            title.setText(new String[]{"Alarms", "Timers", "Stopwatch", "World Clock", "Settings"}[cur]);
            nav.select(place(cur));
        }
        refreshHint();
        if (resumed) s.show();
        s.focusFirst();
    }

    @Override
    public boolean onKeyDown(int code, KeyEvent e) {
        if (shown != null && shown.key(code, e)) return true;
        if (stack.isEmpty() && e.getRepeatCount() == 0) {
            switch (code) {
                case KeyEvent.KEYCODE_DPAD_LEFT:
                    showTab(ORDER[(place(cur) + TABS - 1) % TABS]);
                    return true;
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                    showTab(ORDER[(place(cur) + 1) % TABS]);
                    return true;
                case KeyEvent.KEYCODE_MENU:
                    showTab(4);
                    return true;
                default:
                    break;
            }
        }
        return super.onKeyDown(code, e);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (shown != null && shown.back()) return;
        if (!stack.isEmpty()) {
            pop();
        } else if (cur != 0) {
            showTab(0);
        } else {
            super.onBackPressed();
        }
    }
}
