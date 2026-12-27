package app.qinclock;

import android.os.SystemClock;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import java.util.Calendar;

/**
 * A white analog clock, or (given a fixed time) sixty ticks that light up with the seconds around it. It schedules its next frame
 * only while being drawn, so it stops by itself when off screen.
 */
final class Dial extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float size;
    private String fixed; // null = show the current time

    Dial(Context c, float sizeDp) {
        super(c);
        size = Theme.dp(sizeDp);
        paint.setTypeface(Theme.font);
        paint.setTextAlign(Paint.Align.CENTER);
    }

    /** Show this text instead of the current time (the seconds keep running). */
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
        Calendar now = Calendar.getInstance();
        int sec = now.get(Calendar.SECOND);
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = Math.min(cx, cy) - Theme.dp(4);

        if (fixed == null) {
            face(c, now, cx, cy, r + Theme.dp(2));
            postInvalidateDelayed(1000 - SystemClock.uptimeMillis() % 1000);
            return;
        }
        paint.setStrokeWidth(Theme.dp(2));
        for (int i = 0; i < 60; i++) {
            double a = Math.toRadians(i * 6 - 90);
            float in = r * (i % 5 == 0 ? 0.84f : 0.91f);
            float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
            paint.setColor(i <= sec ? Theme.text : Theme.line);
            c.drawLine(cx + in * cos, cy + in * sin, cx + r * cos, cy + r * sin, paint);
        }

        paint.setColor(Theme.text);
        paint.setTextSize(r * 0.5f);
        c.drawText(fixed, cx, cy + r * 0.11f, paint);
        paint.setColor(Theme.dim);
        paint.setTextSize(r * 0.17f);
        c.drawText(":" + two(sec), cx, cy + r * 0.42f, paint);

        // In step with Android's own clocks, which tick on uptime seconds.
        postInvalidateDelayed(1000 - SystemClock.uptimeMillis() % 1000);
    }

    /** A white clock face with black marks and hands. */
    private void face(Canvas c, Calendar now, float cx, float cy, float r) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFFFFFF);
        c.drawCircle(cx, cy, r, paint);

        paint.setColor(0xFF000000);
        for (int i = 0; i < 60; i++) {
            boolean hour = i % 5 == 0;
            paint.setStrokeWidth(r * (hour ? 0.034f : 0.018f));
            line(c, cx, cy, i * 6, r * (hour ? 0.81f : 0.88f), r * 0.935f);
        }
        paint.setTextSize(r * 0.2f);
        String[] numbers = {"12", "3", "6", "9"};
        for (int i = 0; i < 4; i++) {
            double a = Math.toRadians(i * 90 - 90);
            c.drawText(numbers[i], cx + r * 0.65f * (float) Math.cos(a),
                    cy + r * 0.65f * (float) Math.sin(a) + r * 0.072f, paint);
        }

        int sec = now.get(Calendar.SECOND), min = now.get(Calendar.MINUTE);
        float hours = now.get(Calendar.HOUR) + min / 60f;
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(r * 0.082f);
        line(c, cx, cy, hours * 30, -r * 0.08f, r * 0.45f);
        paint.setStrokeWidth(r * 0.056f);
        line(c, cx, cy, min * 6 + sec / 10f, -r * 0.1f, r * 0.73f);
        paint.setColor(0xFF8E8E93);
        paint.setStrokeWidth(r * 0.019f);
        line(c, cx, cy, sec * 6, -r * 0.18f, r * 0.78f);
        paint.setStrokeCap(Paint.Cap.BUTT);
        paint.setColor(0xFF000000);
        c.drawCircle(cx, cy, r * 0.05f, paint);
        paint.setColor(0xFFD1D1D6);
        c.drawCircle(cx, cy, r * 0.022f, paint);
    }

    /** A stretch of the line that leaves the centre at this angle, 0 pointing at 12. */
    private void line(Canvas c, float cx, float cy, float degrees, float from, float to) {
        double a = Math.toRadians(degrees - 90);
        float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
        c.drawLine(cx + from * cos, cy + from * sin, cx + to * cos, cy + to * sin, paint);
    }

    private static String two(int v) {
        return v < 10 ? "0" + v : String.valueOf(v);
    }
}
