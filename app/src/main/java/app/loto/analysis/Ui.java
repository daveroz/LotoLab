package app.loto.analysis;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/**
 * Building blocks of every screen, in Nova (the driver display): a section heading in spaced capitals over each group,
 * the group in a flat #111 card, #262626 hairlines between rows, a switch for a few choices, square buttons with a 1 px
 * line, a square dot (sage: fine, clay: needs a look) for status, and numbers in square cells with a 1 px frame, the
 * extra number framed in clay. The latest draw's frames trace themselves in, as the display's start-up.
 */
final class Ui {
    final Activity a;

    Ui(Activity a) { this.a = a; }

    int dp(float v) { return Math.round(Theme.dp(a, v)); }

    LinearLayout vbox() {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout hbox() {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.HORIZONTAL);
        return l;
    }

    LinearLayout.LayoutParams matchWrap(int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topDp);
        return lp;
    }

    LinearLayout.LayoutParams wrap(int leftDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(leftDp);
        return lp;
    }

    /** Text in Jost at {@code sp} (Budgetwise's sizes). */
    TextView text(String s, float sp, Typeface tf, int color) {
        TextView t = new Theme.FringeText(a);
        t.setText(s);
        t.setTextSize(sp);
        t.setTypeface(tf);
        t.setTextColor(color);
        return t;
    }

    /** Dark text on something light (the light pill, a lit tile). */
    TextView ink(String s, float sp, Typeface tf) {
        return text(s, sp, tf, Theme.INK);
    }

    /** Big figures in ink ({@link Theme.Chrome}): Jost Medium, as Budgetwise's. */
    TextView chrome(String s, float sp) {
        TextView t = new Theme.Chrome(a);
        t.setText(s);
        t.setTextSize(sp);
        t.setTypeface(Theme.uiSemi(a));
        if (sp >= 24) t.setLetterSpacing(-0.02f); // a card's figure, drawn a shade closer, as Budgetwise's
        t.setTextColor(0xFFFFFFFF);
        t.setIncludeFontPadding(false);
        return t;
    }

    /**
     * Text sizes (sp) and weights, Budgetwise's (css/app.css): a row's name 16 and its figure 16 in Regular, what you
     * read 14, notes, details and times 13, small notes 12; kickers 12 and a table's heads 12 in Medium capitals; tags 9
     * in Medium capitals, as Budgetwise's "TRACKED". Nothing you read is under 12.
     */
    static final float NAME = 16, FIGURE = 16, BODY = 14, NOTE = 13, SMALL = 12, LABEL = 12, TAG = 9, HEAD = 12;
    /** A section's heading: 13, Bold capitals, as Budgetwise's. */
    static final float SECTION = 13;

    /** Body copy: 14, soft, lines 1.45 apart. */
    TextView body(String s) {
        TextView t = text(s, BODY, Theme.uiMedium(a), Theme.TEXT_SOFT);
        Theme.lines(t, 1.45f);
        return t;
    }

    /**
     * {@code s} with no-break spaces where a line shouldn't break: between a word and the number after it ("Quinta 5",
     * "lunes 14"), inside a time ("11:00 a. m.", "23 h 53 min") and before a "·", so a wrapped note never leaves a
     * number, half a time or a dot on its own.
     */
    static String keep(String s) {
        return s.replaceAll(" (?=\\d)", "\u00A0")
                .replaceAll("(?<=\\d) (?=[ap]\\.|h\\b|min\\b)", "\u00A0")
                .replaceAll("(?<=[ap]\\.) (?=m\\.)", "\u00A0")
                .replace(" ·", "\u00A0·");
    }

    /** A note, a time or a detail: 13, label grey, lines 1.4 apart, kept from breaking badly ({@link #keep}). */
    TextView note(String s) {
        TextView t = text(keep(s), NOTE, Theme.uiMedium(a), Theme.MUTED);
        Theme.lines(t, 1.4f);
        return t;
    }

    /** A note under a group: 13, label grey, lines 1.5 apart, as Budgetwise's hint. */
    TextView hint(LinearLayout parent, String s) {
        TextView t = text(s, NOTE, Theme.uiMedium(a), Theme.MUTED);
        t.setPadding(dp(2), dp(12), dp(2), 0);
        Theme.lines(t, 1.5f);
        parent.addView(t, matchWrap(0));
        return t;
    }

    /** A kicker: 12 Medium capitals, spaced. */
    TextView label(String s, int color) {
        TextView t = text(s, LABEL, Theme.uiSemi(a), color);
        Theme.label(a, t);
        return t;
    }

    // ---------------------------------------------------------------- cards

    /** The page's margin (dp): 5.6% of the screen's width, 16 to 24, as Budgetwise's. */
    float page() {
        android.util.DisplayMetrics m = a.getResources().getDisplayMetrics();
        return Math.max(16, Math.min(24, Math.round(m.widthPixels / m.density * 0.056f)));
    }

    /** Card corners: square, as everything in Nova. */
    static final float CARD_RADIUS = 0;

    /**
     * A section heading over a group: 13 ({@link #SECTION}), Bold, spaced capitals, soft; on two lines where it's long,
     * never cut short.
     */
    private TextView sectionTitle(String title) {
        TextView t = text(title.toUpperCase(T.L), SECTION, Theme.uiBold(a), Theme.TEXT_SOFT);
        t.setLetterSpacing(0.1f);
        Theme.lines(t, 1.35f);
        return t;
    }

    /** A heading over a group, 30 dp above it and 12 dp below (Budgetwise's), with what kind of figures it holds on the right. */
    void section(LinearLayout parent, String title, String kind) {
        LinearLayout head = hbox();
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(0, dp(30), 0, dp(12));
        head.addView(sectionTitle(title), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (kind != null) head.addView(tag(kind, Theme.MUTED), wrap(8));
        parent.addView(head, matchWrap(0));
    }

    /** A card with its heading above it. Returns the card to fill. */
    LinearLayout card(LinearLayout parent, String title) {
        return card(parent, title, null);
    }

    /** A card whose heading carries what kind of figures it holds: descriptive, theoretical or predictive evidence. */
    LinearLayout card(LinearLayout parent, String title, String kind) {
        if (title != null) section(parent, title, kind);
        LinearLayout c = vbox();
        c.setBackground(Theme.card(a, CARD_RADIUS));
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        parent.addView(c, matchWrap(title == null ? 12 : 0));
        return c;
    }

    /** A card holding rows ({@link #listRow}), hairlines between them, with its heading above. */
    LinearLayout listCard(LinearLayout parent, String title, String kind) {
        if (title != null) section(parent, title, kind);
        LinearLayout c = vbox();
        c.setBackground(Theme.card(a, CARD_RADIUS));
        c.setPadding(0, 0, 0, 0);
        parent.addView(c, matchWrap(title == null ? 12 : 0));
        return c;
    }

    /** A row in a list card, 56 dp at least, a hairline 16 dp in from each side over it unless it's the {@code first}. */
    LinearLayout listRow(LinearLayout card, boolean first) {
        if (!first) card.addView(hairline(16));
        LinearLayout row = hbox();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(56));
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        card.addView(row, matchWrap(0));
        return row;
    }

    /** A hairline, #262626, 1 px, {@code inDp} in from each side. */
    View hairline(int inDp) {
        View line = new View(a);
        line.setBackgroundColor(Theme.hairline());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        lp.leftMargin = dp(inDp);
        lp.rightMargin = dp(inDp);
        line.setLayoutParams(lp);
        return line;
    }

    /**
     * Details that stay folded until tapped, so a card shows its key finding first and keeps the depth one tap away:
     * a hairline, the title, and a chevron at the end that turns down when open. Returns the container to fill.
     */
    LinearLayout details(LinearLayout parent, String title) {
        final LinearLayout box = vbox();
        box.setVisibility(View.GONE);
        View line = hairline(0);
        ((LinearLayout.LayoutParams) line.getLayoutParams()).topMargin = dp(12);
        parent.addView(line);
        LinearLayout head = hbox();
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(0, dp(12), 0, dp(4));
        TextView t = text(title, 15, Theme.uiMedium(a), Theme.TEXT_SOFT);
        head.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final ImageView chevron = new ImageView(a);
        chevron.setImageDrawable(new Glyph(Glyph.CHEVRON, Theme.OFF, false, 1.5f));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(18), dp(18));
        cp.leftMargin = dp(10);
        head.addView(chevron, cp);
        head.setClickable(true);
        head.setOnClickListener(v -> {
            Theme.feel(v, Theme.TAP);
            boolean open = box.getVisibility() != View.VISIBLE;
            box.setVisibility(open ? View.VISIBLE : View.GONE);
            if (open) afterLayout(box, this::scrolled); // what was folded inside moves now it's seen
            chevron.animate().rotation(open ? 90 : 0).setDuration(200).start();
        });
        parent.addView(head, matchWrap(0));
        parent.addView(box, matchWrap(0));
        return box;
    }

    /** Runs {@code r} once, just before {@code v}'s next frame is drawn (its layout done). */
    static void afterLayout(View v, Runnable r) {
        v.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                v.getViewTreeObserver().removeOnPreDrawListener(this);
                r.run();
                return true;
            }
        });
    }

    // ---------------------------------------------------------------- choices

    /**
     * A choice of a few options ({@link Segmented}): cells stepping black to grey, the lit frame sliding to whatever is
     * picked, its word in clay. {@code onPick} hears the new choice.
     */
    Segmented segmented(LinearLayout parent, String[] options, int selected, java.util.function.IntConsumer onPick, int topDp) {
        Segmented s = new Segmented(a, options, (int[]) null, selected, onPick::accept);
        parent.addView(s, matchWrap(topDp));
        return s;
    }

    /** A choice among amounts: a switch too (the same for every choice of a few), its words figures ({@link Segmented#figures}). */
    Segmented chips(LinearLayout parent, String[] options, int selected, java.util.function.IntConsumer onPick, int topDp) {
        return segmented(parent, options, Math.max(0, selected), onPick, topDp).figures();
    }

    // ---------------------------------------------------------------- buttons

    /** A quieter action: square, a 1 px #333 line, its label in ink capitals (12, Bold), a glyph before it. It ticks. */
    TextView secondaryButton(String label, int glyph, View.OnClickListener l) {
        TextView b = new Centred(a);
        b.setText(label);
        b.setTextColor(Theme.TEXT);
        b.setAllCaps(true);
        b.setTypeface(Theme.uiBold(a));
        b.setTextSize(12);
        b.setLetterSpacing(0.1f);
        b.setMaxLines(1);
        if (glyph >= 0) {
            Glyph g = new Glyph(glyph, Theme.TEXT, false, 1.5f);
            g.setBounds(0, 0, dp(17), dp(17));
            b.setCompoundDrawablesRelative(g, null, null, null);
            b.setCompoundDrawablePadding(dp(10));
        }
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(44));
        b.setPadding(dp(18), 0, dp(18), 0);
        b.setBackground(Theme.pressable(Theme.dark(a, 0, false), Theme.dark(a, 0, true)));
        b.setClickable(true);
        b.setFocusable(true);
        b.setOnClickListener(v -> {
            Theme.feel(v, Theme.TAP);
            l.onClick(v);
        });
        return b;
    }

    /** A button's label with its icon beside it, the two centred together (a plain TextView keeps the icon at the edge). */
    static final class Centred extends Theme.FringeText {
        private final int least;

        Centred(android.content.Context c) {
            super(c);
            least = Math.round(Theme.dp(c, 16));
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            super.onLayout(changed, l, t, r, b);
            android.graphics.drawable.Drawable icon = getCompoundDrawablesRelative()[0];
            if (icon == null) return;
            CharSequence shown = getTransformationMethod() != null ? getTransformationMethod().getTransformation(getText(), this) : getText();
            float text = getPaint().measureText(shown, 0, shown.length());
            int content = icon.getBounds().width() + getCompoundDrawablePadding() + Math.round(text);
            int side = Math.max(least, (getWidth() - content) / 2 - least / 4); // a little slack, so the label never has to shrink
            if (Math.abs(getPaddingLeft() - side) > 1) post(() -> setPaddingRelative(side, getPaddingTop(), side, getPaddingBottom()));
        }
    }

    /**
     * A setting that's just on or off, as a list card's row under its heading: a glyph, what it is, and a two-cell
     * switch (Off, On) at its end. {@code l} hears when it's flipped; {@code description} is what it's for.
     */
    LinearLayout switchRow(LinearLayout parent, String title, String description, boolean on, View.OnClickListener l) {
        LinearLayout card = listCard(parent, title, null);
        LinearLayout row = listRow(card, true);
        ImageView icon = new ImageView(a);
        icon.setImageDrawable(new Glyph(Glyph.BELL, Theme.TEXT_SOFT, false, 1.5f));
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(dp(22), dp(22));
        ip.rightMargin = dp(14);
        row.addView(icon, ip);
        TextView name = text(description, NAME, Theme.uiMedium(a), Theme.TEXT);
        row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Segmented s = new Segmented(a, new String[]{T.t("Off"), T.t("On")}, (int[]) null, on ? 1 : 0, i -> l.onClick(row));
        s.setContentDescription(description);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(128), ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.leftMargin = dp(10);
        row.addView(s, sp);
        return row;
    }

    void addWeighted(LinearLayout row, View v, int leftMarginDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = dp(leftMarginDp);
        row.addView(v, lp);
    }

    /**
     * One row of a small table: equal-height cells with the given weights; the first cell left-aligned, the rest
     * right-aligned figures. Header rows are dim spaced capitals.
     */
    LinearLayout row(String[] cells, float[] weights, boolean header, int[] colors) {
        LinearLayout r = hbox();
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(header ? 2 : 6), 0, dp(header ? 6 : 6));
        for (int i = 0; i < cells.length; i++) {
            TextView t;
            if (header) {
                t = text(cells[i].toUpperCase(T.L), HEAD, Theme.uiSemi(a), Theme.MUTED);
                t.setLetterSpacing(0.08f);
            } else {
                t = text(cells[i], NOTE, Theme.uiMedium(a),
                        colors != null && colors[i] != 0 ? colors[i] : i == 0 ? Theme.TEXT_SOFT : Theme.TEXT);
            }
            t.setGravity(i == 0 ? Gravity.START : Gravity.END);
            r.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weights[i]));
        }
        return r;
    }

    /** A hairline between rows inside a card. */
    View divider() {
        View v = hairline(0);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
        lp.topMargin = dp(10);
        lp.bottomMargin = dp(10);
        return v;
    }

    /** Name on the left, figure on the right, optional note below. */
    LinearLayout kv(String name, String value, int valueColor, String note) {
        return kv(name, value(value, valueColor), note);
    }

    /**
     * A row's figure: Jost Regular 16, as Budgetwise's, tabular, right-aligned, on one line (for {@link #kv}; {@link
     * #count} makes it count).
     */
    TextView value(String value, int color) {
        Figure v = new Figure(a);
        v.setText(value);
        v.setTextSize(FIGURE);
        v.setTypeface(Theme.figures(a));
        v.setTextColor(color);
        v.setFontFeatureSettings("tnum");
        v.setGravity(Gravity.END);
        v.setSingleLine(true);
        return v;
    }

    /** A row's figure ({@link #value}): it knows the widest it will show while it counts, so its row can make room. */
    static final class Figure extends Theme.FringeText {
        private String[] ends = new String[0];

        Figure(android.content.Context c) {
            super(c);
        }

        /** What a count starts and ends on. */
        void ends(String... texts) {
            ends = texts;
            requestLayout();
        }

        float widest(android.text.TextPaint p) {
            float w = p.measureText(getText().toString());
            for (String e : ends) w = Math.max(w, p.measureText(e));
            return w;
        }
    }

    /**
     * A row's name and its figure on one baseline (two sizes sit at different heights in their lines, so centring them
     * would set one higher than the other). The figure shrinks where the name's longest word wouldn't
     * fit beside it, so no word is broken in two (a small phone with large text): figures shrink, never cut short.
     */
    private final class KvRow extends LinearLayout {
        private final TextView name, value;
        private final float full;

        KvRow(TextView name, TextView value) {
            super(a);
            this.name = name;
            this.value = value;
            this.full = value.getTextSize();
            setOrientation(HORIZONTAL);
            setGravity(Gravity.TOP); // with the children's baselines aligned (LinearLayout's own)
            setBaselineAligned(true);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            int w = MeasureSpec.getSize(widthSpec) - getPaddingLeft() - getPaddingRight();
            if (MeasureSpec.getMode(widthSpec) != MeasureSpec.UNSPECIFIED && w > 0 && value.getLayoutParams() != null) {
                float word = 0;
                android.text.TextPaint np = name.getPaint();
                for (String part : name.getText().toString().split(" ")) word = Math.max(word, np.measureText(part));
                float room = w - ((LayoutParams) value.getLayoutParams()).leftMargin - (float) Math.ceil(word) - 1;
                android.text.TextPaint p = new android.text.TextPaint(value.getPaint());
                p.setTextSize(full);
                float need = (value instanceof Figure ? ((Figure) value).widest(p) : p.measureText(value.getText().toString()))
                        + value.getPaddingLeft() + value.getPaddingRight();
                float least = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, SMALL,
                        getResources().getDisplayMetrics());
                float size = need > room ? Math.max(least, (float) Math.floor(full * Math.max(0, room) / need)) : full;
                if (Math.abs(value.getTextSize() - size) > 0.1f) value.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size);
            }
            super.onMeasure(widthSpec, heightSpec);
        }
    }

    /**
     * Name on the left (16), figure {@code v} on the right ({@link KvRow}), optional note below (13): 12 dp above and
     * below, 56 dp at least, as Budgetwise's rows.
     */
    LinearLayout kv(String name, TextView v, String note) {
        LinearLayout box = vbox();
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setMinimumHeight(dp(56));
        box.setPadding(0, dp(12), 0, dp(12));
        TextView n = text(name, NAME, Theme.uiMedium(a), Theme.TEXT);
        LinearLayout row = new KvRow(n, v);
        row.addView(n, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vp.leftMargin = dp(10);
        row.addView(v, vp);
        box.addView(row);
        if (note != null && !note.isEmpty()) {
            TextView t = note(note);
            t.setPadding(0, dp(4), 0, 0);
            box.addView(t);
        }
        return box;
    }

    // ---------------------------------------------------------------- counting

    /** What each counted figure last showed, by its key, so a page drawn again in place counts on from there. */
    private final java.util.Map<String, Double> shown = new java.util.HashMap<>();
    /** Set while a page is drawn again in place (a choice made inside it, new results): figures count on from what they showed. */
    boolean inPlace;
    /** A count's length when no touch is waiting for it, and once a figure held below the fold scrolls into view (ms). */
    static final long COUNT = 900, COUNT_LATER = 700;
    /** A count for a choice made inside a page ({@link #recount}) lands this long after the touch, as Budgetwise's do when
     *  another month is picked (ms). */
    static final long CHOICE = 700;
    /** A count started by a touch lands this long before {@link Theme#SETTLED}, as Budgetwise's (ms). */
    private static final long EARLY = 40;
    /** One frame: an animator starts on the frame after it's asked to, so a count's length leaves it out (ms). */
    private static final long FRAME = 16;

    /**
     * Makes {@code t} count up to {@code value}, written by {@code format}, as Budgetwise's and the trip planner's main
     * figures do: from 0, or, when the page is drawn again in place, from what the figure under {@code key} showed last.
     * On an ease-out (1 - (1 - t)²) it lands {@link Theme#SETTLED} after the touch that asked for it; a figure below the
     * fold (the tab bar's top) holds until half of it has scrolled into view, then counts in 700 ms.
     */
    TextView count(TextView t, String key, double value, java.util.function.DoubleFunction<String> format) {
        Double was = key == null ? null : shown.get(key);
        double from = inPlace && was != null ? was : 0;
        t.setFontFeatureSettings("tnum");
        if (Math.abs(value - from) < 0.5) {
            t.setText(format.apply(value));
            if (key != null) shown.put(key, value);
            return t;
        }
        if (t instanceof Figure) ((Figure) t).ends(format.apply(from), format.apply(value));
        new Counter(t, key, from, value, format, false).show(from);
        return t;
    }

    /**
     * A choice made inside the page (another amount): {@code t} counts on from what it shows to {@code value} at once,
     * starting on the next frame and landing {@link #CHOICE} after the touch, as Budgetwise's figures do when another
     * month is picked. Nothing is built again, so nothing waits for the switch's glint.
     */
    void recount(TextView t, String key, double value, java.util.function.DoubleFunction<String> format) {
        Double was = shown.get(key);
        double from = was == null ? value : was; // mid-count, what it shows now
        if (Math.abs(value - from) < 0.5) {
            Counter old = live.remove(t);
            if (old != null) old.stop();
            t.setText(format.apply(value));
            if (t instanceof Figure) ((Figure) t).ends(format.apply(value));
            shown.put(key, value);
            return;
        }
        if (t instanceof Figure) ((Figure) t).ends(format.apply(from), format.apply(value));
        new Counter(t, key, from, value, format, true).show(from);
    }

    /** The count running on each figure, so a new one takes over from it. */
    private final java.util.Map<TextView, Counter> live = new java.util.WeakHashMap<>();

    /** Figures and reels held below the fold, waiting for the page to scroll them into view. */
    private final java.util.List<Waiter> held = new java.util.ArrayList<>();

    /** The page scrolled, or something folded opened: what's held below the fold and now half in view moves. */
    void scrolled() {
        if (!held.isEmpty()) for (Waiter w : new java.util.ArrayList<>(held)) w.check();
    }

    /** The bottom of what's in view, in the window: the tab bar's top. */
    private int floor() {
        return a instanceof MainActivity ? ((MainActivity) a).floor() : Integer.MAX_VALUE;
    }

    /**
     * Something that moves once, when it's seen (a figure counting, a number's reels rolling): it waits for its first
     * frame, then starts at once if half of it is in view, else once the page has scrolled it there.
     */
    private abstract class Waiter implements View.OnAttachStateChangeListener, android.view.ViewTreeObserver.OnPreDrawListener {
        final View v;
        android.animation.ValueAnimator run;
        private boolean drawing, waiting;
        boolean stopped;

        Waiter(View v) {
            this.v = v;
        }

        /** Starts watching for its first frame (once the subclass is ready). */
        void watch() {
            v.addOnAttachStateChangeListener(this);
            if (v.isAttachedToWindow()) onViewAttachedToWindow(v);
        }

        /** Moves: {@code later} once it was held below the fold. */
        abstract void start(boolean later);

        /** The view left the window: it goes to where it was heading. */
        void detached() {
            if (run != null) run.cancel();
        }

        /**
         * How long a movement takes: landing {@code after} the touch that asked for it when the touch was recent, else
         * {@link #COUNT} ({@link #COUNT_LATER} once held below the fold).
         */
        long length(boolean later, long after) {
            long now = android.os.SystemClock.uptimeMillis(), length = later ? COUNT_LATER : COUNT;
            if (!later && Theme.touchedAt >= 0 && now - Theme.touchedAt < Theme.SETTLED) {
                length = Math.max(240, Theme.touchedAt + after - EARLY - FRAME - now);
            }
            return length;
        }

        @Override
        public void onViewAttachedToWindow(View view) {
            if (run != null || drawing) return;
            drawing = true;
            v.getViewTreeObserver().addOnPreDrawListener(this);
        }

        @Override
        public void onViewDetachedFromWindow(View view) {
            quiet();
            unhold();
            detached();
        }

        /** Another has taken over: this one goes quiet without showing where it was heading. */
        void stop() {
            stopped = true;
            quiet();
            unhold();
            v.removeOnAttachStateChangeListener(this);
            if (run != null) run.cancel();
        }

        /** Its first frame: it moves now if half of it is in view, else it waits for the page to scroll ({@link #scrolled}). */
        @Override
        public boolean onPreDraw() {
            quiet();
            if (run != null || waiting) return true;
            if (inView()) start(false);
            else {
                waiting = true;
                held.add(this);
            }
            return true;
        }

        /** Held below the fold: it moves once half of it has scrolled into view. */
        void check() {
            if (!v.isAttachedToWindow()) unhold();
            else if (inView()) {
                unhold();
                start(true);
            }
        }

        private void unhold() {
            if (waiting) held.remove(this);
            waiting = false;
        }

        private void quiet() {
            if (drawing) v.getViewTreeObserver().removeOnPreDrawListener(this);
            drawing = false;
        }

        private boolean inView() {
            if (!v.isShown() || v.getHeight() <= 0) return false;
            android.graphics.Rect r = new android.graphics.Rect();
            if (!v.getGlobalVisibleRect(r)) return false;
            return Math.min(r.bottom, floor()) - r.top >= v.getHeight() / 2f;
        }
    }

    /** A figure counting: it waits for its first frame, then counts at once if half of it is in view, else once it is. */
    private final class Counter extends Waiter {
        private final TextView t;
        private final String key;
        private final double from, to;
        private final java.util.function.DoubleFunction<String> format;
        /** For a choice made inside the page: lands {@link #CHOICE} after the touch. */
        private final boolean choice;

        Counter(TextView t, String key, double from, double to, java.util.function.DoubleFunction<String> format, boolean choice) {
            super(t);
            this.t = t;
            this.key = key;
            this.from = from;
            this.to = to;
            this.format = format;
            this.choice = choice;
            Counter old = live.put(t, this);
            if (old != null) old.stop(); // this one counts on from where that one got to
            watch();
        }

        void show(double v) {
            t.setText(format.apply(v));
            if (key != null) shown.put(key, v);
        }

        @Override
        void detached() {
            super.detached();
            live.remove(t, this);
        }

        /**
         * Counts: landing by {@link Theme#SETTLED} after a recent touch ({@link #CHOICE} for a choice made inside the
         * page), else in {@link #COUNT} ({@link #COUNT_LATER} after a wait).
         */
        @Override
        void start(boolean later) {
            long length = choice && !later ? Math.min(CHOICE, length(false, CHOICE)) : length(later, Theme.SETTLED);
            run = android.animation.ValueAnimator.ofFloat(0f, 1f);
            run.setDuration(length);
            run.setInterpolator(COUNTING);
            run.addUpdateListener(an -> show(from + (to - from) * (float) an.getAnimatedValue()));
            run.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator an) {
                    if (stopped) return;
                    show(to);
                    if (t instanceof Figure) ((Figure) t).ends(format.apply(to));
                    live.remove(t, Counter.this);
                }
            });
            run.start();
        }
    }

    /** A count's ease-out, 1 - (1 - t)²: quick out of the gate, landing without a long tail. */
    private static final android.animation.TimeInterpolator COUNTING = f -> 1 - (1 - f) * (1 - f);

    /** A cell's reels start this long after the cell before's, as the frames trace in ({@link #ballsTraced}) (ms). */
    static final long STAGGER = 45;

    /**
     * A number's reels rolling from 0 to it ({@link Reel}), as the figures count: on the count's ease, the row's last
     * cell landing {@link Theme#SETTLED} after the touch that asked for the page, each cell {@link #STAGGER} after the
     * one before; a row below the fold rolls once half of it has scrolled into view.
     */
    private final class Roll extends Waiter {
        private final Reel r;
        private final int index, count;

        Roll(Reel r, int index, int count) {
            super(r);
            this.r = r;
            this.index = index;
            this.count = count;
            r.at(0f);
            watch();
        }

        @Override
        void detached() {
            super.detached();
            r.at(1f);
        }

        @Override
        void start(boolean later) {
            long length = length(later, Theme.SETTLED);
            // the cells' starts spread over the row's time, leaving each at least 240 ms to roll
            long gap = count > 1 ? Math.min(STAGGER, Math.max(0, (length - 240) / (count - 1))) : 0;
            run = android.animation.ValueAnimator.ofFloat(0f, 1f);
            run.setStartDelay(gap * index);
            run.setDuration(length - gap * (count - 1));
            run.setInterpolator(COUNTING);
            run.addUpdateListener(an -> r.at((float) an.getAnimatedValue()));
            run.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator an) {
                    r.at(1f);
                }
            });
            run.start();
        }
    }

    /**
     * Sets {@code t}'s size to {@code sp}, or smaller, so that {@code longest} (the figure it ends on) fits across a card
     * on this screen.
     */
    void fitSize(TextView t, String longest, float sp) {
        android.util.DisplayMetrics m = a.getResources().getDisplayMetrics();
        float room = (m.widthPixels / m.density - 2 * page() - 32) * m.density;
        // in pixels: the phone's font size setting scales large text less than small (Android 14), so not by sp
        float px = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, sp, m);
        android.text.TextPaint p = new android.text.TextPaint(t.getPaint());
        p.setTextSize(px);
        float need = p.measureText(longest);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, need > room ? (float) Math.floor(px * room / need) : px);
    }

    /** A status line: a square dot (sage: fine, clay: needs a look), its name and what's happening. */
    LinearLayout status(int color, String title, String detail) {
        LinearLayout row = hbox();
        row.setPadding(0, dp(8), 0, dp(8));
        View dot = new View(a);
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        dot.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(8), dp(8));
        lp.rightMargin = dp(14);
        lp.leftMargin = dp(2);
        lp.topMargin = dp(7);
        row.addView(dot, lp);
        LinearLayout txt = vbox();
        txt.addView(text(title, NAME, Theme.uiMedium(a), Theme.TEXT));
        if (detail != null && !detail.isEmpty()) {
            TextView d = text(detail, NOTE, Theme.uiMedium(a), Theme.MUTED);
            Theme.lines(d, 1.4f);
            d.setPadding(0, dp(4), 0, 0);
            txt.addView(d);
        }
        row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    /**
     * A small tag ("ORDINARY · 100", "DESCRIPTIVE"), as Budgetwise's "TRACKED": square, a 1 px #333 line, Medium
     * capitals (9) spaced +0.08em, its words in {@code color}.
     */
    TextView tag(String s, int color) {
        TextView t = text(s.toUpperCase(T.L), TAG, Theme.uiSemi(a), color == Theme.MUTED ? Theme.TEXT_SOFT : color);
        t.setLetterSpacing(0.08f);
        t.setMaxLines(1);
        // Budgetwise's padding 3/6/2 round a line as tall as the size (line-height 1): Jost's own line is 1.445 of it,
        // so a dp less above and below sets the capitals where they sit there, 16 dp tall in all
        t.setIncludeFontPadding(false);
        t.setPadding(dp(6), dp(2), dp(6), dp(1));
        t.setBackground(Theme.tag(a, color));
        return t;
    }

    // ---------------------------------------------------------------- numbers

    /** The three number sizes used everywhere (dp): large for the headline result and pick, medium, small for lists. */
    static final float NUM_L = 48, NUM_M = 40, NUM_S = 34;
    /** A number's figures, as a share of its cell's side. */
    private static final float FIGURES = 0.38f;

    /** A combination as square cells with a 1 px frame, the figures in ink; the extra number framed in clay. */
    LinearLayout balls(Game g, int[] nums, int extra, float sizeDp) {
        return balls(g, nums, extra, sizeDp, sizeDp >= NUM_M ? 6 : 5);
    }

    /** As {@link #balls}, the frames tracing themselves in one after another: the latest draw's start-up. */
    LinearLayout ballsTraced(Game g, int[] nums, int extra, float sizeDp) {
        tracing = true;
        try {
            return balls(g, nums, extra, sizeDp);
        } finally {
            tracing = false;
        }
    }

    /** While {@link #ballsTraced} builds its cells. */
    private boolean tracing;
    /** The cell being built, for its place in the start-up, and how many its row has. */
    private int cellIndex, cellCount;

    LinearLayout balls(Game g, int[] nums, int extra, float sizeDp, int gapDp) {
        cellIndex = 0;
        cellCount = nums.length + (extra >= 0 ? 1 : 0);
        sizeDp = fit(sizeDp, nums.length + (extra >= 0 ? 1 : 0), gapDp);
        LinearLayout row = hbox();
        row.setGravity(Gravity.CENTER_VERTICAL);
        for (int i = 0; i < nums.length; i++) {
            String s = g.digits() ? String.valueOf(nums[i]) : String.format(Locale.US, "%02d", nums[i]);
            row.addView(ball(s, false, sizeDp), sized(sizeDp, i == 0 ? 0 : gapDp));
        }
        if (extra >= 0) {
            String s = g.digits() ? String.valueOf(extra) : String.format(Locale.US, "%02d", extra);
            row.addView(ball(s, true, sizeDp), sized(sizeDp, gapDp * 2));
        }
        return row;
    }

    /** The largest tile size up to `sizeDp` that lets `n` tiles fit the card's width on this screen. */
    float fit(float sizeDp, int n, int gapDp) {
        android.util.DisplayMetrics m = a.getResources().getDisplayMetrics();
        float avail = m.widthPixels / m.density - 2 * page() - 32; // screen minus the page's and the card's margins
        float gaps = (n - 1) * gapDp + gapDp;            // the extra number has a double gap
        return Math.max(22, Math.min(sizeDp, (avail - gaps) / n));
    }

    private LinearLayout.LayoutParams sized(float sizeDp, int leftDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp));
        lp.leftMargin = dp(leftDp);
        return lp;
    }

    /**
     * A number's cell: square, a 1 px #4D4D4D frame, the figure in ink and Medium, as Budgetwise's figures; the extra
     * number ({@code lit}) framed in clay. Its figures roll up from 0 on reels as the page comes in ({@link Roll}), not
     * when the page is drawn again in place. While {@link #ballsTraced} builds them, each frame traces itself in,
     * {@link #STAGGER} after the one before, as the reels start.
     */
    TextView ball(String s, boolean lit, float sizeDp) {
        Reel t = new Reel(a);
        t.setText(s);
        t.setTextSize(sizeDp * FIGURES);
        t.setTypeface(Theme.uiSemi(a));
        t.setTextColor(0xFFFFFFFF); // white, as the big figures
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        int frame = lit ? Theme.CLAY : Theme.RING;
        t.setBackground(tracing ? new Theme.Frame(a, frame, 0, STAGGER * cellIndex, 560) : Theme.box(a, 0, frame, 0));
        if (!inPlace) new Roll(t, cellIndex, cellCount);
        cellIndex++;
        return t;
    }

    /**
     * Colour for how far a value is from fair (z, in standard deviations): clay when it came up more, fading to dim
     * when it came up less; soft when it's as expected. One accent, no second colour.
     */
    static int zColor(double z) {
        int key = Theme.key();
        if (z >= 2) return key;
        if (z >= 1) return Scene.mix(key, Theme.TEXT, 0.5f);
        if (z <= -2) return Theme.DIM;
        if (z <= -1) return Theme.MUTED;
        return Theme.TEXT_SOFT;
    }
}
