package app.loto.analysis;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.text.TextPaint;

/**
 * A number's figures on reels, as an old counting machine's: each digit on a wheel of its own that rolls from 0 up to
 * it, the figures sliding down through the cell (the next one coming in at the top as the last leaves at the foot),
 * flat, inside the cell's frame. {@link Ui#ball} makes one and rolls it; at rest it shows its number, centred.
 */
final class Reel extends Theme.Chrome {
    /** How far the wheels have rolled: 0 shows every digit at 0, 1 the number. */
    private float at = 1f;
    /** The figures' ink, top to bottom, at the size they were measured for. */
    private final Rect ink = new Rect();
    private float inkFor = -1;
    /** The frame's line, which the figures stay inside. */
    private final int line;

    Reel(Context c) {
        super(c);
        line = Math.max(1, Math.round(c.getResources().getDisplayMetrics().density));
    }

    /** Rolls the wheels to {@code k} (0: all at 0; 1: the number). */
    void at(float k) {
        if (k == at) return;
        at = k;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        CharSequence s = getText();
        int n = s.length();
        if (n == 0) return;
        TextPaint p = getPaint();
        p.setColor(getCurrentTextColor());
        p.setTextAlign(android.graphics.Paint.Align.LEFT);
        if (inkFor != p.getTextSize()) {
            p.getTextBounds("0123456789", 0, 10, ink);
            inkFor = p.getTextSize();
        }
        float w = getWidth(), h = getHeight();
        // the figures' middle on the cell's middle; a figure a cell's height after the one before on its wheel
        float base = h / 2f - (ink.top + ink.bottom) / 2f, step = h;
        float x = (w - p.measureText(s, 0, n)) / 2f;
        c.save();
        c.clipRect(line, line, w - line, h - line);
        for (int i = 0; i < n; i++) {
            char ch = s.charAt(i);
            float advance = p.measureText(s, i, i + 1);
            if (at < 1f && ch >= '0' && ch <= '9') {
                float pos = (ch - '0') * at;
                int k = (int) Math.floor(pos);
                float f = pos - k;
                c.drawText(String.valueOf(k), x, base + f * step, p);
                if (f > 0) c.drawText(String.valueOf(k + 1), x, base + (f - 1) * step, p);
            } else {
                c.drawText(s, i, i + 1, x, base, p);
            }
            x += advance;
        }
        c.restore();
    }
}
