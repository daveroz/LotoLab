package app.loto.analysis;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.text.TextPaint;

/** A number on its tile, its figures in the middle of it ({@link Ui#ball} makes one); they roll in digit by digit ({@link Rolling}). */
final class Ball extends Theme.Chrome {
    /** The figures' ink, top to bottom, at the size they were measured for. */
    private final Rect ink = new Rect();
    private float inkFor = -1;

    Ball(Context c) {
        super(c);
    }

    @Override
    protected void onDraw(Canvas c) {
        String s = getText().toString();
        if (s.isEmpty()) return;
        TextPaint p = getPaint();
        p.setColor(getCurrentTextColor());
        p.setTextAlign(android.graphics.Paint.Align.LEFT);
        if (inkFor != p.getTextSize()) {
            p.getTextBounds("0123456789", 0, 10, ink);
            inkFor = p.getTextSize();
        }
        float x = (getWidth() - p.measureText(s)) / 2f, base = getHeight() / 2f - (ink.top + ink.bottom) / 2f;
        if (!rolling().draw(c, x, base)) c.drawText(s, x, base, p);
    }
}
