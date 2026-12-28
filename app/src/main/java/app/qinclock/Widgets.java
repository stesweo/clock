package app.qinclock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * The three home screen widgets. A launcher can't load this app's font, so the time, date and alarm
 * are drawn here as images. An alarm redraws them on each new minute, only while a widget is on
 * the home screen, and it never wakes the phone: a sleeping phone catches up when next woken.
 */
public final class Widgets {
    private Widgets() {}

    private static final String TICK = "app.qinclock.WIDGET_TICK";
    private static final int TEXT = 0xFFE5E5EA, DIM = 0xFF7C7C80;

    private abstract static class Base extends AppWidgetProvider {
        @Override
        public void onReceive(Context c, Intent i) {
            if (TICK.equals(i.getAction())) refresh(c);
            else super.onReceive(c, i);
        }

        @Override
        public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
            refresh(c);
        }
    }

    public static final class Large extends Base {}
    public static final class Strip extends Base {}
    public static final class Square extends Base {}

    static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        if (m == null) return;
        boolean h24 = Fmt.is24(c);
        Date now = new Date();
        String date = new SimpleDateFormat("EEE d MMM", Locale.US).format(now);
        String next = nextAlarm(c);
        Typeface bold = c.getResources().getFont(R.font.sf_bold);
        Typeface medium = c.getResources().getFont(R.font.sf_medium);
        String time = new SimpleDateFormat(h24 ? "HH:mm" : "h:mm", Locale.US).format(now);
        String ampm = h24 ? "" : " " + new SimpleDateFormat("a", Locale.US).format(now);

        RemoteViews large = views(c, R.layout.widget_large);
        image(c, large, R.id.time, time, ampm, bold, 80, TEXT);
        image(c, large, R.id.date, date, "", medium, 16, DIM);
        alarm(c, large, next, medium, 14);
        m.updateAppWidget(new ComponentName(c, Large.class), large);

        RemoteViews strip = views(c, R.layout.widget_strip);
        image(c, strip, R.id.time, time, ampm, bold, 48, TEXT);
        image(c, strip, R.id.date, date, "", medium, 14, DIM);
        alarm(c, strip, next, medium, 13);
        m.updateAppWidget(new ComponentName(c, Strip.class), strip);

        RemoteViews square = views(c, R.layout.widget_square);
        image(c, square, R.id.hours, new SimpleDateFormat(h24 ? "HH" : "hh", Locale.US).format(now), "", bold, 60, TEXT);
        image(c, square, R.id.minutes, new SimpleDateFormat("mm", Locale.US).format(now), ampm, bold, 60, DIM);
        image(c, square, R.id.date, date, "", medium, 13, DIM);
        m.updateAppWidget(new ComponentName(c, Square.class), square);

        scheduleTick(c, m);
    }

    /** Draws [text], with [tail] (AM/PM) after it at a third of the size, cut to the letters. */
    private static void image(Context c, RemoteViews v, int id, String text, String tail,
                              Typeface font, int dp, int color) {
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(font);
        p.setFontFeatureSettings("tnum");
        float size = dp * dm.density;
        p.setTextSize(size);
        float main = p.measureText(text);
        // Digits have no descenders, so large ones are cut close; words keep room for theirs.
        Paint.FontMetricsInt f = p.getFontMetricsInt();
        boolean digits = dp >= 40;
        int up = digits ? (int) Math.ceil(size * 0.76f) : -f.ascent;
        int down = digits ? (int) Math.ceil(size * 0.04f) : f.descent;
        p.setTextSize(size / 3);
        float extra = p.measureText(tail);
        Bitmap b = Bitmap.createBitmap(dm, (int) Math.ceil(main + extra) + 1, up + down,
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(b);
        p.setColor(DIM);
        canvas.drawText(tail, main, up, p);
        p.setTextSize(size);
        p.setColor(color);
        canvas.drawText(text, 0, up, p);
        v.setImageViewBitmap(id, b);
        v.setContentDescription(id, text + tail);
    }

    /** Redraws on the next minute, only while a widget is on the home screen. */
    private static void scheduleTick(Context c, AppWidgetManager m) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent pi = PendingIntent.getBroadcast(c, 0,
                new Intent(c, Large.class).setAction(TICK), PendingIntent.FLAG_IMMUTABLE);
        int count = 0;
        for (Class<?> type : new Class<?>[] {Large.class, Strip.class, Square.class}) {
            count += m.getAppWidgetIds(new ComponentName(c, type)).length;
        }
        if (count == 0) {
            am.cancel(pi);
            return;
        }
        long next = (System.currentTimeMillis() / 60000 + 1) * 60000;
        // RTC, not RTC_WAKEUP: if the phone is asleep this waits until it is next awake.
        am.setExact(AlarmManager.RTC, next, pi);
    }

    private static RemoteViews views(Context c, int layout) {
        RemoteViews v = new RemoteViews(c.getPackageName(), layout);
        v.setOnClickPendingIntent(R.id.widget, PendingIntent.getActivity(c, 0,
                new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
        return v;
    }

    private static void alarm(Context c, RemoteViews v, String next, Typeface font, int dp) {
        v.setViewVisibility(R.id.alarm, next == null ? View.GONE : View.VISIBLE);
        if (next != null) image(c, v, R.id.alarm_time, next, "", font, dp, TEXT);
    }

    /** The soonest enabled alarm of this app, with its weekday if it is over a day away. */
    private static String nextAlarm(Context c) {
        long now = System.currentTimeMillis(), best = -1;
        for (Alarm a : Store.alarms(c)) {
            if (!a.enabled) continue;
            long t = a.nextTrigger(now);
            if (t > 0 && (best < 0 || t < best)) best = t;
        }
        if (best < 0) return null;
        String pattern = Fmt.pattern(c);
        if (best - now > 24 * 60 * 60 * 1000L) pattern = "EEE " + pattern;
        return new SimpleDateFormat(pattern, Locale.US).format(new Date(best));
    }
}
