package app.qinclock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Large numerals of equal width; shrinks to fit a narrow parent. */
final class Digits extends View {
    private static final float CAP = 0.70f; // digit height as a share of the text size

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float height;
    private String text = "";
    private int color;
    private boolean smallSeconds;

    Digits(Context c, float heightDp, int color) {
        super(c);
        this.height = Theme.dp(heightDp);
        this.color = color;
        paint.setTypeface(Theme.font);
        paint.setFontFeatureSettings("tnum");
    }

    /** For a clock time "HH:mm:ss": draws ":ss" at half size in the dimmer grey. */
    void smallSeconds() {
        smallSeconds = true;
    }

    /** How much of the text is drawn large. */
    private int cut() {
        return smallSeconds && text.length() == 8 ? 5 : text.length();
    }

    private float width(float size) {
        paint.setTextSize(size / 2);
        float small = paint.measureText(text.substring(cut()));
        paint.setTextSize(size);
        return paint.measureText(text.substring(0, cut())) + small;
    }

    void setText(String s) {
        if (s.equals(text)) return;
        boolean resize = s.length() != text.length();
        text = s;
        setContentDescription(s);
        if (resize) requestLayout();
        invalidate();
    }

    void setColor(int c) {
        if (c != color) {
            color = c;
            invalidate();
        }
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = (int) Math.ceil(width(height / CAP)) + Theme.dp(8) + getPaddingLeft() + getPaddingRight();
        int h = (int) Math.ceil(height) + Theme.dp(8) + getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(resolveSize(w, wSpec), resolveSize(h, hSpec));
    }

    @Override
    protected void onDraw(Canvas c) {
        float size = height / CAP;
        float room = getWidth() - getPaddingLeft() - getPaddingRight() - Theme.dp(8);
        float w = width(size);
        if (w > room && w > 0) {
            size *= room / w;
            w = room;
        }
        paint.setTextAlign(Paint.Align.LEFT);
        float x = getPaddingLeft() + (getWidth() - getPaddingLeft() - getPaddingRight() - w) / 2f;
        float y = getPaddingTop() + Theme.dp(4) + (height + size * CAP) / 2f;
        String main = text.substring(0, cut());
        paint.setTextSize(size);
        paint.setColor(color);
        c.drawText(main, x, y, paint);
        float mainWidth = paint.measureText(main);
        paint.setTextSize(size / 2);
        paint.setColor(Theme.dim);
        c.drawText(text.substring(cut()), x + mainWidth, y, paint);
    }
}
