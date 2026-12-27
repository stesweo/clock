package app.qinclock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** A rounded progress bar. */
final class Bar extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float fraction;

    Bar(Context c) {
        super(c);
    }

    void setFraction(float f) {
        f = Math.max(0f, Math.min(1f, f));
        if (f != fraction) {
            fraction = f;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        float h = Theme.dp(6), top = (getHeight() - h) / 2f, w = getWidth();
        paint.setColor(Theme.cardHi);
        c.drawRoundRect(0, top, w, top + h, h / 2, h / 2, paint);
        paint.setColor(Theme.accent);
        if (fraction > 0) c.drawRoundRect(0, top, Math.max(h, w * fraction), top + h, h / 2, h / 2, paint);
    }
}
