package app.qinclock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

import java.util.Calendar;

/**
 * The large time readout, hours to seconds. It schedules its next frame only while being drawn,
 * so it stops by itself when off screen.
 */
final class Dial extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float size;
    private String fixed; // null = show the current time

    Dial(Context c, float sizeDp) {
        super(c);
        size = Theme.dp(sizeDp);
        paint.setTypeface(Theme.font);
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setFontFeatureSettings("tnum");
    }

    /** Show this text instead of the current time. */
    void setTime(String s) {
        fixed = s;
        invalidate();
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        setMeasuredDimension(resolveSize((int) size, wSpec), resolveSize((int) size, hSpec));
    }

    @Override
    protected void onDraw(Canvas c) {
        String time = fixed;
        if (time == null) {
            Calendar now = Calendar.getInstance();
            int h = now.get(Calendar.HOUR_OF_DAY);
            if (!Fmt.is24(getContext())) h = h % 12 == 0 ? 12 : h % 12;
            time = Fmt.two(h) + ":" + Fmt.two(now.get(Calendar.MINUTE)) + ":"
                    + Fmt.two(now.get(Calendar.SECOND));
        }
        // HH:mm large; ":ss" follows at half the size, in grey, on the same baseline.
        int cut = time.length() == 8 ? 5 : time.length();
        String main = time.substring(0, cut), secs = time.substring(cut);
        // As large as the width allows.
        paint.setTextSize(100);
        float perUnit = (paint.measureText(main) + paint.measureText(secs) / 2) / 100;
        float big = Math.min((getWidth() - Theme.dp(16)) / perUnit, getHeight() * 0.8f);
        paint.setTextSize(big);
        float y = getHeight() / 2f - (paint.ascent() + paint.descent()) / 2f;
        float mainWidth = paint.measureText(main);
        paint.setTextSize(big / 2);
        float x = (getWidth() - mainWidth - paint.measureText(secs)) / 2f;
        paint.setColor(0xFF8E8E93);
        c.drawText(secs, x + mainWidth, y, paint);
        paint.setTextSize(big);
        paint.setColor(0xFFFFFFFF);
        c.drawText(main, x, y, paint);
        // In step with Android's own clocks, which tick on uptime seconds.
        if (fixed == null) postInvalidateDelayed(1000 - SystemClock.uptimeMillis() % 1000);
    }
}
