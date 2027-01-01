package app.loto.analysis;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.os.SystemClock;
import android.text.Layout;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.TextView;

/**
 * A figure changing as a car's speed does, as Bóveda's: in each place the old digit leaves upwards and the ones before the
 * new one switch by, soft at the edges, quick at first and slow to settle, the last place a moment ahead of the first. A
 * digit that stays the same stays still; an amount that falls rolls the other way. Those that only pass are dim, so that no
 * amount is ever read that isn't one. The view holds its new text all along, so nothing around it moves and it's read aloud
 * whole. {@link Theme.Ruled} draws it.
 */
final class Rolling {
    /** A figure that changes where it stands takes this long (ms). */
    static final long CHANGE = 600;
    /** Each place starts this long after the one to its right, a long figure's sooner (ms). */
    private static final float AHEAD = 26, SPREAD = 160;
    /** What only passes, this strong. */
    private static final float PASSING = 0.4f;
    /** A place's digits stand this far apart; the middle of a figure over its line; both in sizes of the text. */
    private static final float STEP = 1.08f, MIDDLE = 0.377f;

    private final TextView v;
    private String was = "", to = "";
    private boolean down, live;
    /** When it starts ({@link SystemClock#uptimeMillis}; -1: held, showing what it showed) and how long it lasts. */
    private long from, lasts;
    /** How long it waits from its first frame, when it was started before that (-1: it wasn't). */
    private long wait = -1;
    private char[][] places = new char[0][];
    private final Paint soft = new Paint(), whole = new Paint();
    private float softAt = Float.NaN, softFor;

    Rolling(TextView v) {
        this.v = v;
        soft.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
    }

    /** Whether the phone lets things move. */
    static boolean moves() { return ValueAnimator.areAnimatorsEnabled(); }

    boolean live() { return live; }

    /** Sets {@code to} in the view and holds {@code was} (nothing: "") on show until {@link #start}. */
    void hold(String was, String to, boolean up) {
        v.setText(to);
        this.was = was;
        this.to = to;
        down = !up;
        from = wait = -1;
        live = !was.equals(to) && moves();
        int n = to.length(), m = was.length();
        places = new char[Math.max(n, m)][];
        // both from their last place back, so ones stand over ones; what the old one had more of leaves
        for (int k = 0; k < places.length; k++) {
            places[k] = cells(k < m ? was.charAt(m - 1 - k) : 0, k < n ? to.charAt(n - 1 - k) : 0, down, Math.max(2, 4 - k));
        }
        v.invalidate();
    }

    /** Rolls what's held, {@code wait} ms from now (from its first frame, when it isn't on the page yet), for {@code lasts}. */
    void start(long wait, long lasts) {
        this.wait = Math.max(0, wait);
        from = v.isLaidOut() && v.isShown() ? SystemClock.uptimeMillis() + this.wait : -1;
        this.lasts = Math.max(1, lasts);
        // its soft edges reach a little over and under its line, and out of the row and the head it's in
        android.view.ViewParent over = v.getParent();
        for (int i = 0; i < 3 && live && over instanceof ViewGroup; i++, over = over.getParent()) {
            ((ViewGroup) over).setClipChildren(false);
            ((ViewGroup) over).setClipToPadding(false);
        }
        v.invalidate();
    }

    /** Straight to its text. */
    void end() {
        live = false;
        v.invalidate();
    }

    /** What a place shows on its way from {@code a} to {@code b} (0: nothing): at most {@code most} between, the last ones before {@code b}. */
    static char[] cells(char a, char b, boolean down, int most) {
        if (a == b) return new char[]{b};
        int by = 0, x = b - '0';
        if (digit(b)) by = digit(a) ? Math.min(most, ((down ? a - b : b - a) + 10) % 10 - 1) : most; // from an empty place, as many as it may
        char[] out = new char[by + 2];
        out[0] = a;
        out[by + 1] = b;
        for (int i = 1; i <= by; i++) out[by + 1 - i] = (char) ('0' + (x + (down ? 1 : 9) * i) % 10);
        return out;
    }

    private static boolean digit(char c) { return c >= '0' && c <= '9'; }

    /** How far place {@code k} (from the last) has rolled, {@code ms} in, of {@code n} places in {@code lasts} ms. */
    static float turn(int k, int n, long ms, long lasts) {
        float late = Math.min(AHEAD, SPREAD / Math.max(1, n)) * k;
        float t = Math.max(0, Math.min(1, (ms - late) / Math.max(200, lasts - late)));
        return (float) (1 - Math.pow(1 - t, 3.5));
    }

    /** Draws it where the view has its text, if it's rolling; false when the view is to draw itself. */
    boolean draw(Canvas c) {
        Layout l = v.getLayout();
        if (!live || l == null || l.getLineCount() == 0) return false;
        float left = v.getCompoundPaddingLeft(), base = l.getLineBaseline(0) + v.getExtendedPaddingTop();
        int room = v.getHeight() - v.getExtendedPaddingTop() - v.getExtendedPaddingBottom() - l.getHeight();
        int at = v.getGravity() & Gravity.VERTICAL_GRAVITY_MASK;
        if (room > 0) base += at == Gravity.BOTTOM ? room : at == Gravity.CENTER_VERTICAL ? room / 2f : 0;
        return draw(c, left + l.getLineLeft(0), base);
    }

    /** As {@link #draw(Canvas)}, the new text starting at {@code x} on the line {@code base}. */
    boolean draw(Canvas c, float x, float base) {
        if (!live) return false;
        if (from < 0 && wait >= 0) from = SystemClock.uptimeMillis() + wait;
        long ms = from < 0 ? -1 : SystemClock.uptimeMillis() - from;
        if (from >= 0 && ms >= lasts || !to.contentEquals(v.getText())) { // settled, or the view was told something else
            live = false;
            return false;
        }
        Paint p = v.getPaint();
        p.setColor(v.getCurrentTextColor());
        p.setTextAlign(Paint.Align.LEFT);
        float size = p.getTextSize(), step = STEP * size, mid = base - MIDDLE * size;
        float[] now = starts(p, to), old = starts(p, was);
        int n = to.length(), m = was.length();
        // a figure of another width keeps the edge the page sets it by
        int side = Gravity.getAbsoluteGravity(v.getGravity(), v.getLayoutDirection()) & Gravity.HORIZONTAL_GRAVITY_MASK;
        float shift = side == Gravity.RIGHT ? now[n] - old[m] : side == Gravity.CENTER_HORIZONTAL ? (now[n] - old[m]) / 2 : 0;
        float top = mid - 0.61f * size, foot = mid + 0.61f * size;
        float l = x + Math.min(0, shift) - size / 2, r = x + Math.max(now[n], shift + old[m]) + size / 2;
        int layer = c.saveLayer(l, top, r, foot, whole);
        int ink = p.getAlpha();
        char[] one = new char[1];
        for (int k = 0; k < places.length; k++) {
            float t = turn(k, places.length, ms, lasts);
            int i = n - 1 - k, j = m - 1 - k;
            float here = i >= 0 ? now[i] : shift + old[j], there = j >= 0 ? shift + old[j] : here;
            float at = x + here + (there - here) * (1 - t); // the amount grew or lost a place: the others stand elsewhere now
            char[] cells = places[k];
            int steps = cells.length - 1;
            for (int q = 0; q <= steps; q++) {
                if (cells[q] == 0) continue;
                float y = (down ? t * steps - q : q - t * steps) * step;
                if (Math.abs(y) >= step) continue;
                p.setAlpha(q > 0 && q < steps ? Math.round(ink * PASSING) : ink);
                one[0] = cells[q];
                c.drawText(one, 0, 1, at, base + y, p);
            }
        }
        p.setAlpha(ink);
        if (softAt != mid || softFor != size) {
            softAt = mid;
            softFor = size;
            soft.setShader(new LinearGradient(0, top, 0, foot, new int[]{0, 0xFF000000, 0xFF000000, 0},
                    new float[]{0, 0.18f / 1.22f, 1.04f / 1.22f, 1}, Shader.TileMode.CLAMP));
        }
        c.drawPaint(soft);
        c.restoreToCount(layer);
        if (from >= 0) v.postInvalidateOnAnimation();
        return true;
    }

    /** Where each character of {@code s} starts, and, last, how wide it is. */
    private static float[] starts(Paint p, String s) {
        float[] wide = new float[s.length()], out = new float[s.length() + 1];
        p.getTextWidths(s, wide);
        for (int i = 0; i < wide.length; i++) out[i + 1] = out[i] + wide[i];
        return out;
    }
}
