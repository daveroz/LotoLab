package app.loto.analysis;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Nova's switch: a track on the ground, and inside it, 4 dp in on every side, the chosen piece, lighter, its word in ecru
 * at the same weight. A page's leading switch ({@link #named}) says what it is of, small, first in its track, and has its
 * piece in the accent. A change fades over: the word's colour in 480 ms, the piece in 360 ms. 44 dp tall in 14 type. Tap a
 * word or swipe across; a change ticks ({@link Theme#feel}).
 */
final class Segmented extends LinearLayout {
    interface Listener { void picked(int index); }

    /** Chosen and not chosen, as the tab bar uses them: the accent and label. (The switch's own chosen word is ecru.) */
    static final int ON = 0xFFB5A18A, OFF = 0xFF9C958A;
    private static final int WORD = 0xFFE9E0D0, GROUND = Theme.GROUND;
    static final int CHOSEN = Theme.PICKED;
    /** How long the word's colour and the cell's ground take to change, as on the web (ms). */
    private static final long COLOUR = 480;
    static final long FILL = 360;

    private final float px;
    private final TextView[] labels;
    private final Glyph[] icons;
    private final Listener listener;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** What the cells sit on: the ground, a step lighter inside a card, where the ground would hardly show. */
    private int ground = GROUND;
    private final int slop;
    private int selected;
    /** How chosen each cell looks (0 to 1): its ground ({@link #fill}) and its word ({@link #ink}). */
    private final float[] fill, ink;
    private ValueAnimator change;
    private float downX;
    private boolean swiping;

    /**
     * Options {@code words} (with {@code glyphs}, {@link Glyph} shapes, or null for words alone), {@code selected}
     * picked; {@code listener} hears when another is picked.
     */
    Segmented(Context c, String[] words, int[] glyphs, int selected, Listener listener) {
        this(c, words, glyphs, null, selected, listener);
    }

    /** As above with a small picture before each word ({@code images}). */
    Segmented(Context c, String[] words, android.graphics.Bitmap[] images, int selected, Listener listener) {
        this(c, words, null, images, selected, listener);
    }

    private Segmented(Context c, String[] words, int[] glyphs, android.graphics.Bitmap[] images, int selected,
                      Listener listener) {
        super(c);
        this.listener = listener;
        this.selected = selected;
        px = c.getResources().getDisplayMetrics().density;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        setOrientation(HORIZONTAL);
        setWillNotDraw(false);
        labels = new TextView[words.length];
        icons = new Glyph[words.length];
        fill = new float[words.length];
        ink = new float[words.length];
        for (int i = 0; i < words.length; i++) {
            final int index = i;
            fill[i] = ink[i] = i == selected ? 1 : 0;
            LinearLayout option = new LinearLayout(c);
            option.setOrientation(HORIZONTAL);
            option.setGravity(Gravity.CENTER);
            option.setMinimumHeight(Math.round(44 * px));
            option.setPadding(Math.round(8 * px), 0, Math.round(8 * px), 0);
            if (glyphs != null) {
                ImageView icon = new ImageView(c);
                icons[i] = new Glyph(glyphs[i], i == selected ? WORD : OFF, false, 1.5f);
                icon.setImageDrawable(icons[i]);
                LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(Math.round(16 * px), Math.round(16 * px));
                ip.rightMargin = Math.round(7 * px);
                option.addView(icon, ip);
            } else if (images != null && images[i] != null) {
                ImageView pic = new ImageView(c);
                pic.setImageBitmap(images[i]);
                LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(Math.round(16 * px), Math.round(16 * px));
                ip.rightMargin = Math.round(7 * px);
                option.addView(pic, ip);
            }
            TextView t = new Theme.FringeText(c);
            t.setText(words[i]);
            t.setTextSize(14f / Theme.FONT_SCALE); // 14, as Nova's switch
            t.setTypeface(i == selected ? Theme.uiDemi(c) : Theme.uiMedium(c)); // the chosen word is Demibold
            t.setTextColor(i == selected ? WORD : OFF);
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            labels[i] = t;
            option.addView(t);
            option.setClickable(true);
            option.setOnClickListener(v -> select(index, true));
            addView(option, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        }
    }

    /**
     * Words that don't fit their cells close up (12, 2 dp each side), as {@code .seg.tight} does on
     * the web. Call once laid out.
     */
    void fit() {
        boolean tight = false;
        for (TextView t : labels) {
            // measured as if each were chosen (bold), so the size is the same whichever is
            LinearLayout cell = (LinearLayout) t.getParent();
            android.text.TextPaint p = new android.text.TextPaint(t.getPaint());
            p.setTypeface(Theme.uiDemi(getContext()));
            float room = cell.getWidth() - cell.getPaddingLeft() - cell.getPaddingRight() - (cell.getChildCount() > 1 ? 23 * px : 0);
            if (cell.getWidth() > 0 && p.measureText(t.getText().toString()) > room) tight = true;
        }
        if (!tight) return;
        for (int i = 0; i < labels.length; i++) {
            labels[i].setTextSize(12f / Theme.FONT_SCALE);
            ((android.view.View) labels[i].getParent()).setPadding(Math.round(2 * px), 0, Math.round(2 * px), 0);
        }
    }

    /**
     * Picks option {@code index}, the old cell darkening and its word fading back as the new one lightens and its word
     * turns ecru (or at once, without {@code animate}). Tapping the chosen one again does nothing.
     */
    void select(int index, boolean animate) {
        if (index == selected) return;
        selected = index;
        if (change != null) change.cancel();
        if (animate && isAttachedToWindow()) {
            Theme.feel(this, Theme.SWITCH);
            Theme.stillAt = Math.max(Theme.stillAt, android.os.SystemClock.uptimeMillis() + FILL);
            final float[] fillFrom = fill.clone(), inkFrom = ink.clone();
            change = ValueAnimator.ofFloat(0f, 1f);
            change.setDuration(COLOUR);
            change.setInterpolator(new android.view.animation.LinearInterpolator()); // each part eases itself below
            change.addUpdateListener(a -> {
                float ms = a.getAnimatedFraction() * COLOUR; // not the play time, which stays 0 with the phone's animations off
                // the CSS "ease" curve, over each part's own time
                float f = ease(Math.min(1f, ms / FILL)), k = ease(Math.min(1f, ms / (float) COLOUR));
                for (int i = 0; i < fill.length; i++) {
                    float to = i == selected ? 1 : 0;
                    fill[i] = fillFrom[i] + (to - fillFrom[i]) * f;
                    ink[i] = inkFrom[i] + (to - inkFrom[i]) * k;
                }
                paintLabels();
                invalidate();
            });
            change.start();
        } else {
            for (int i = 0; i < fill.length; i++) fill[i] = ink[i] = i == index ? 1 : 0;
            paintLabels();
            invalidate();
        }
        if (listener != null && animate) listener.picked(index);
    }

    int selected() { return selected; }

    /** What the switch is of, small, first in its track; and a page's leading switch, its piece in the accent. */
    Segmented named(String name) {
        TextView t = new Theme.FringeText(getContext());
        t.setText(name);
        t.setTextSize(14f / Theme.FONT_SCALE);
        t.setTypeface(Theme.uiMedium(getContext()));
        t.setTextColor(OFF);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(Math.round(12 * px), 0, Math.round(10 * px), 0);
        addView(t, 0, new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));
        first = 1;
        lead = true;
        return this;
    }

    /** A page's leading switch, on the picture's foot: its piece in the accent. */
    Segmented leading() {
        lead = true;
        return this;
    }

    /** Amounts rather than words ($200, $1.000): figures, so tabular, with less room kept at the cells' sides. */
    Segmented figures() {
        for (TextView t : labels) {
            t.setFontFeatureSettings("tnum");
            ((android.view.View) t.getParent()).setPadding(Math.round(3 * px), 0, Math.round(3 * px), 0);
        }
        return this;
    }

    private int first;
    private boolean lead;

    /** CSS's "ease" (cubic-bezier(0.25, 0.1, 0.25, 1)), as the web's switch fades. */
    private static final android.view.animation.PathInterpolator EASE =
            new android.view.animation.PathInterpolator(0.25f, 0.1f, 0.25f, 1f);
    private static float ease(float t) { return EASE.getInterpolation(t); }

    /** The words and icons: ecru when chosen, #9C958A otherwise, blending as they change. */
    private void paintLabels() {
        for (int i = 0; i < labels.length; i++) {
            int c = Scene.mix(OFF, WORD, ink[i]);
            labels[i].setTextColor(c);
            labels[i].setTypeface(i == selected ? Theme.uiDemi(getContext()) : Theme.uiMedium(getContext())); // the cells keep their width, so nothing moves
            if (icons[i] != null) icons[i].setColour(c);
        }
    }

    /** A swipe across the switch moves the choice with the finger. */
    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                swiping = false;
                return false;
            case MotionEvent.ACTION_MOVE:
                if (!swiping && Math.abs(e.getX() - downX) > slop) {
                    swiping = true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                return swiping;
            default:
                return false;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!swiping) return super.onTouchEvent(e);
        int n = labels.length;
        float cell = (getWidth() - getPaddingLeft() - getPaddingRight()) / (float) n;
        float x0 = getChildAt(first).getLeft();
        cell = (getWidth() - x0) / n;
        int i = Math.max(0, Math.min(n - 1, (int) ((e.getX() - x0) / cell)));
        if (i != selected) select(i, true);
        if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) swiping = false;
        return true;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        ground = GROUND;
        for (android.view.ViewParent p = getParent(); p instanceof android.view.View; p = p.getParent()) {
            if (((android.view.View) p).getBackground() instanceof Theme.Card) ground = Theme.RAISED;
        }
    }

    /** Each cell on the ground, lighter as it is chosen. */
    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight(), n = labels.length;
        if (w <= 0 || h <= 0 || n == 0) return;
        paint.setStyle(Paint.Style.FILL);
        float r = (ground == GROUND ? Theme.R : Theme.INSIDE) * px, in = 4 * px, piece = Math.max(r - in, 4 * px);
        paint.setColor(ground);
        canvas.drawRoundRect(0, 0, w, h, r, r, paint);
        for (int i = 0; i < n; i++) {
            if (fill[i] <= 0) continue;
            android.view.View option = getChildAt(i + first);
            paint.setColor(Scene.mix(ground, lead ? Theme.FILL : CHOSEN, fill[i]));
            canvas.drawRoundRect(option.getLeft() + (i == 0 && first == 0 ? in : 0), in, option.getRight() - (i == n - 1 ? in : 0), h - in, piece, piece, paint);
        }
    }
}
