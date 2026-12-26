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
 * Nova's switch, after a car's mode selector: cells side by side on the ground (#1B1A17), no line round them, the
 * chosen one lighter (#4A463E) with its word in ecru at the same weight, the others #9C958A. A change fades over: the
 * word's colour in 480 ms, the cell's ground in 360 ms; nothing slides, no glint, no glow. 44 dp tall in 12 type.
 * Tap a word or swipe across; a change ticks ({@link Theme#feel}). Square. (Until 3.6, cells stepping
 * from black to grey inside a 1 px #3A3731 line, with a lit frame sliding to the choice and a glint through it.)
 */
final class Segmented extends LinearLayout {
    interface Listener { void picked(int index); }

    /** Chosen and not chosen, as the tab bar uses them: clay and label. (The switch's own chosen word is ecru.) */
    static final int ON = 0xFFC18B68, OFF = 0xFF9C958A;
    private static final int WORD = 0xFFE9E0D0, GROUND = 0xFF1B1A17, CHOSEN = 0xFF4A463E;
    /** How long the word's colour and the cell's ground take to change, as on the web (ms). */
    private static final long COLOUR = 480, FILL = 360;
    /** The words' size (sp): 12, or smaller where the longest wouldn't fit its cell ({@link #fit}). */
    private static final float WORDS = 12;
    /** The width the words were last fitted to. */
    private int fittedFor = -1;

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
            option.setPadding(Math.round(6 * px), 0, Math.round(6 * px), 0);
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
            t.setText(words[i].toUpperCase(java.util.Locale.getDefault())); // spaced capitals
            t.setTextSize(WORDS); // 12, as Nova's switch
            t.setTypeface(Theme.uiSemi(c)); // the chosen word changes colour, not weight
            t.setLetterSpacing(0.1f);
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
     * Amounts rather than words ($200, $1.000): figures, so tabular and not letter-spaced (Nova's rule), with less room
     * kept at the cells' sides.
     */
    Segmented figures() {
        int side = Math.round(3 * px);
        for (TextView t : labels) {
            t.setLetterSpacing(0);
            t.setFontFeatureSettings("tnum");
            ((android.view.View) t.getParent()).setPadding(side, 0, side, 0);
        }
        fittedFor = -1;
        requestLayout();
        return this;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        if (MeasureSpec.getMode(widthSpec) != MeasureSpec.UNSPECIFIED && w > 0 && w != fittedFor) {
            fittedFor = w;
            fit(w);
        }
        super.onMeasure(widthSpec, heightSpec);
    }

    /**
     * The words all at one size: {@link #WORDS}, or smaller so that the longest fits its cell whole. Never cut short with an ellipsis.
     */
    private void fit(int w) {
        android.util.DisplayMetrics m = getResources().getDisplayMetrics();
        float cell = (w - getPaddingLeft() - getPaddingRight()) / (float) labels.length;
        float base = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, WORDS, m), size = base;
        android.text.TextPaint p = new android.text.TextPaint();
        for (TextView t : labels) {
            LinearLayout option = (LinearLayout) t.getParent();
            float room = cell - option.getPaddingLeft() - option.getPaddingRight() - (option.getChildCount() > 1 ? 23 * px : 0) - px;
            p.set(t.getPaint());
            p.setTypeface(Theme.uiSemi(getContext()));
            p.setTextSize(base);
            float need = p.measureText(t.getText().toString());
            if (need > room) size = Math.min(size, base * room / need);
        }
        for (TextView t : labels) if (Math.abs(t.getTextSize() - size) > 0.1f) t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size);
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
                float ms = a.getCurrentPlayTime();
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

    /** CSS's "ease" (cubic-bezier(0.25, 0.1, 0.25, 1)), as the web's switch fades. */
    private static final android.view.animation.PathInterpolator EASE =
            new android.view.animation.PathInterpolator(0.25f, 0.1f, 0.25f, 1f);
    private static float ease(float t) { return EASE.getInterpolation(t); }

    /** The words and icons: ecru when chosen, #9C958A otherwise, blending as they change. */
    private void paintLabels() {
        for (int i = 0; i < labels.length; i++) {
            int c = Scene.mix(OFF, WORD, ink[i]);
            labels[i].setTextColor(c);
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
        int i = Math.max(0, Math.min(n - 1, (int) ((e.getX() - getPaddingLeft()) / cell)));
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
        for (int i = 0; i < n; i++) {
            android.view.View option = getChildAt(i);
            paint.setColor(Scene.mix(ground, CHOSEN, fill[i]));
            canvas.drawRect(option.getLeft(), 0, option.getRight(), h, paint);
        }
    }
}
