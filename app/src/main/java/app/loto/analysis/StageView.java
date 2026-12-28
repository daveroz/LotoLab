package app.loto.analysis;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.View;
import android.widget.ScrollView;

/**
 * The room behind the app's pages: the picture ({@link Silk}) corner to corner from the top of the
 * screen, down to 22 dp over the foot of the page's seam (halfway of its switch, or the first card where there is none), where the solid ground rises over it with
 * Nova's one curve. Scrolled, the page goes up over it and the picture drifts after it a fifth as far. It
 * moves only while it can be seen: not in the background, not scrolled away, not under a dialog.
 */
final class StageView extends View {
    private final Silk silk;
    private final Paint solid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int[] at = new int[2], mine = new int[2];
    private ScrollView page;
    private View seam;
    private boolean running, going;
    private long last;
    private final Runnable frame = this::frame;

    StageView(Context context) {
        super(context);
        silk = new Silk(context);
        solid.setColor(Theme.BG);
    }

    /** The page in front and what its picture ends behind. */
    void follow(ScrollView page, View seam) {
        this.page = page;
        this.seam = seam;
        invalidate();
    }

    /** Whether the screen is in front: it rests while it isn't. */
    void setRunning(boolean run) {
        running = run;
        go();
    }

    @Override
    public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        go();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(frame);
        going = false;
    }

    private void go() {
        if (going || !running || !hasWindowFocus() || !silk.alive()) return;
        going = true;
        postOnAnimation(frame);
    }

    private void frame() {
        going = false;
        if (!running || !hasWindowFocus() || foot() <= 0) return; // drawn again (scrolled back, another page), it goes on
        long now = SystemClock.uptimeMillis();
        if (now - last >= Silk.EVERY - 4) {
            last = now;
            silk.pass(now);
            invalidate();
        }
        go();
    }

    /** Where the picture ends, down the screen; 0 or less when it is out of sight. */
    private float foot() {
        if (page == null || seam == null || seam.getHeight() == 0) return 0;
        Rect b = new Rect();
        seam.getDrawingRect(b);
        page.offsetDescendantRectToMyCoords(seam, b);
        return b.bottom - 22 * getResources().getDisplayMetrics().density - page.getScrollY();
    }

    @Override
    protected void onDraw(Canvas c) {
        c.drawColor(Theme.BG);
        float foot = foot(), r = Theme.R * getResources().getDisplayMetrics().density;
        if (foot <= 0) return;
        int up = Math.round(page.getScrollY() / 5f);
        c.save();
        c.translate(0, -up);
        silk.draw(c, getWidth(), foot + r + up);
        c.restore();
        c.drawRoundRect(0, foot, getWidth(), foot + 4 * r, r, r, solid);
        go();
    }
}
