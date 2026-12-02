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
 * Building blocks of every screen, in Nova (Worldly's language): a quiet heading in spaced capitals over each group,
 * the group in a card of navy glass that reads by its edges, hairlines between rows, a segmented control for a few
 * choices, dark glass buttons, a dot (green: fine, amber: needs a look) for status, and numbers on tiles of dark glass
 * in polished silver, the extra number lit.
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

    /** Text in Futura, its size as tuned for Carbon+ (drawn at the same capital height, {@link Theme#FONT_SCALE}). */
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

    /** Big figures in polished silver ({@link Theme.Chrome}). */
    TextView chrome(String s, float sp) {
        TextView t = new Theme.Chrome(a);
        t.setText(s);
        t.setTextSize(sp);
        t.setTypeface(Theme.uiMedium(a));
        t.setTextColor(0xFFFFFFFF);
        t.setIncludeFontPadding(false);
        return t;
    }

    // Text sizes (sp, as tuned for Carbon+), set for small phones: readable without crowding.
    static final float BODY = 14.5f, NOTE = 13f, LABEL = 11f, SMALL = 12f;

    /** Body copy. */
    TextView body(String s) {
        TextView t = text(s, BODY, Theme.uiMedium(a), Theme.TEXT_SOFT);
        t.setLineSpacing(0, 1.14f);
        return t;
    }

    /** Quiet explanatory text. */
    TextView note(String s) {
        TextView t = text(s, NOTE, Theme.uiMedium(a), Theme.MUTED);
        t.setLineSpacing(0, 1.12f);
        return t;
    }

    /** A note under a group, small and dim. */
    TextView hint(LinearLayout parent, String s) {
        TextView t = text(s, 12.5f, Theme.uiMedium(a), Theme.DIM);
        t.setPadding(dp(4), dp(10), dp(4), 0);
        t.setLineSpacing(dp(2), 1f);
        parent.addView(t, matchWrap(0));
        return t;
    }

    TextView label(String s, int color) {
        TextView t = text(s, LABEL, Theme.uiBold(a), color);
        Theme.label(a, t);
        t.setTextSize(LABEL);
        return t;
    }

    // ---------------------------------------------------------------- cards

    /** Card corners, as Nova's list cards. */
    static final float CARD_RADIUS = 22;

    /** A quiet heading over a group: small spaced capitals, muted. */
    private TextView sectionTitle(String title) {
        TextView t = text(title.toUpperCase(T.L), 11.5f, Theme.uiBold(a), Theme.MUTED);
        t.setLetterSpacing(0.2f);
        t.setMaxLines(1);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return t;
    }

    /** A heading over a group, 30 dp above it and 12 dp below, with what kind of figures it holds on the right. */
    void section(LinearLayout parent, String title, String kind) {
        LinearLayout head = hbox();
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(4), dp(30), dp(2), dp(12));
        head.addView(sectionTitle(title), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (kind != null) head.addView(tag(kind, Theme.MUTED), wrap(8));
        parent.addView(head, matchWrap(0));
    }

    /** A card of glass with its heading above it. Returns the card to fill. */
    LinearLayout card(LinearLayout parent, String title) {
        return card(parent, title, null);
    }

    /** A card whose heading carries what kind of figures it holds: descriptive, theoretical or predictive evidence. */
    LinearLayout card(LinearLayout parent, String title, String kind) {
        if (title != null) section(parent, title, kind);
        LinearLayout c = vbox();
        c.setBackground(Theme.card(a, CARD_RADIUS));
        c.setPadding(dp(18), dp(16), dp(18), dp(16));
        parent.addView(c, matchWrap(title == null ? 14 : 0));
        return c;
    }

    /** A card holding rows ({@link #listRow}), hairlines between them, with its heading above. */
    LinearLayout listCard(LinearLayout parent, String title, String kind) {
        if (title != null) section(parent, title, kind);
        LinearLayout c = vbox();
        c.setBackground(Theme.card(a, CARD_RADIUS));
        c.setPadding(0, dp(4), 0, dp(4));
        parent.addView(c, matchWrap(title == null ? 14 : 0));
        return c;
    }

    /** A row in a list card, a hairline 18 dp in from each side over it unless it's the {@code first}. */
    LinearLayout listRow(LinearLayout card, boolean first) {
        if (!first) card.addView(hairline(18));
        LinearLayout row = hbox();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), dp(14), dp(16), dp(14));
        card.addView(row, matchWrap(0));
        return row;
    }

    /** A hairline, ice at 7%, {@code inDp} in from each side. */
    View hairline(int inDp) {
        View line = new View(a);
        line.setBackgroundColor(Theme.hairline());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.7f)));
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
        TextView t = text(title, 13.5f, Theme.uiMedium(a), Theme.TEXT_SOFT);
        head.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final ImageView chevron = new ImageView(a);
        chevron.setImageDrawable(new Glyph(Glyph.CHEVRON, Theme.OFF, false, 1.8f));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(18), dp(18));
        cp.leftMargin = dp(10);
        head.addView(chevron, cp);
        head.setClickable(true);
        head.setOnClickListener(v -> {
            boolean open = box.getVisibility() != View.VISIBLE;
            box.setVisibility(open ? View.VISIBLE : View.GONE);
            chevron.animate().rotation(open ? 90 : 0).setDuration(200).start();
        });
        parent.addView(head, matchWrap(0));
        parent.addView(box, matchWrap(0));
        return box;
    }

    // ---------------------------------------------------------------- choices

    /**
     * A choice of a few options ({@link Segmented}): a recessed track, the chosen one white on a raised pill that
     * slides to whatever is picked. {@code onPick} hears the new choice.
     */
    Segmented segmented(LinearLayout parent, String[] options, int selected, java.util.function.IntConsumer onPick, int topDp) {
        Segmented s = new Segmented(a, options, (int[]) null, selected, onPick::accept);
        parent.addView(s, matchWrap(topDp));
        return s;
    }

    /** A choice among amounts: a segmented control too (the same for every choice of a few). */
    Segmented chips(LinearLayout parent, String[] options, int selected, java.util.function.IntConsumer onPick, int topDp) {
        return segmented(parent, options, Math.max(0, selected), onPick, topDp);
    }

    // ---------------------------------------------------------------- buttons

    /** A quieter action: navy glass with an icy rim, its label in white capitals, a glyph before it. */
    TextView secondaryButton(String label, int glyph, View.OnClickListener l) {
        TextView b = new Centred(a);
        b.setText(label);
        b.setTextColor(Theme.ON);
        Theme.label(a, b);
        b.setTextSize(12);
        b.setLetterSpacing(0.16f);
        b.setMaxLines(1);
        if (glyph >= 0) {
            Glyph g = new Glyph(glyph, Theme.ON, false, 2f);
            g.setBounds(0, 0, dp(17), dp(17));
            b.setCompoundDrawablesRelative(g, null, null, null);
            b.setCompoundDrawablePadding(dp(9));
        }
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(48));
        b.setPadding(dp(16), 0, dp(16), 0);
        b.setBackground(Theme.pressable(Theme.dark(a, 14, false), Theme.dark(a, 14, true)));
        b.setClickable(true);
        b.setFocusable(true);
        b.setOnClickListener(l);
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
     * A setting that's just on or off, as a list card's row under its heading: a glyph, what it is, and a two-option
     * segmented control (Off, On) at its end. {@code l} hears when it's flipped; {@code description} is what it's for.
     */
    LinearLayout switchRow(LinearLayout parent, String title, String description, boolean on, View.OnClickListener l) {
        LinearLayout card = listCard(parent, title, null);
        LinearLayout row = listRow(card, true);
        ImageView icon = new ImageView(a);
        icon.setImageDrawable(new Glyph(Glyph.BELL, Theme.TEXT_SOFT, false, 1.7f));
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(dp(22), dp(22));
        ip.rightMargin = dp(14);
        row.addView(icon, ip);
        TextView name = text(description, 15, Theme.uiMedium(a), Theme.TEXT);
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
                t = text(cells[i].toUpperCase(T.L), 10, Theme.uiBold(a), Theme.DIM);
                t.setLetterSpacing(0.16f);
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
        LinearLayout box = vbox();
        box.setPadding(0, dp(6), 0, dp(6));
        LinearLayout row = hbox();
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView n = text(name, 14.5f, Theme.uiMedium(a), Theme.TEXT);
        row.addView(n, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView v = text(value, 14.5f, Theme.monoMedium(a), valueColor);
        v.setGravity(Gravity.END);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vp.leftMargin = dp(10);
        row.addView(v, vp);
        box.addView(row);
        if (note != null && !note.isEmpty()) {
            TextView t = note(note);
            t.setPadding(0, dp(3), 0, 0);
            box.addView(t);
        }
        return box;
    }

    /** A status line: a dot (green: fine, amber: needs a look), its name and what's happening. */
    LinearLayout status(int color, String title, String detail) {
        LinearLayout row = hbox();
        row.setPadding(0, dp(8), 0, dp(8));
        View dot = new View(a);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        dot.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(8), dp(8));
        lp.rightMargin = dp(14);
        lp.leftMargin = dp(2);
        lp.topMargin = dp(6);
        row.addView(dot, lp);
        LinearLayout txt = vbox();
        txt.addView(text(title, 15, Theme.uiMedium(a), Theme.TEXT));
        if (detail != null && !detail.isEmpty()) {
            TextView d = text(detail, 12.5f, Theme.uiMedium(a), Theme.MUTED);
            d.setLineSpacing(0, 1.12f);
            d.setPadding(0, dp(2), 0, 0);
            txt.addView(d);
        }
        row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    /** A small tag ("ORDINARY · 100", "DESCRIPTIVE"): a pill washed in its colour, spaced capitals. */
    TextView tag(String s, int color) {
        TextView t = text(s.toUpperCase(T.L), 10, Theme.uiBold(a), color);
        t.setLetterSpacing(0.14f);
        t.setMaxLines(1);
        t.setPadding(dp(9), dp(4), dp(9), dp(4));
        t.setBackground(Theme.tag(a, color));
        return t;
    }

    // ---------------------------------------------------------------- numbers

    /** The three number sizes used everywhere (dp): large for the headline result and pick, medium, small for lists. */
    static final float NUM_L = 44, NUM_M = 36, NUM_S = 30;

    /** A combination as tiles of dark glass, the figures in polished silver; the extra number lit. */
    LinearLayout balls(Game g, int[] nums, int extra, float sizeDp) {
        return balls(g, nums, extra, sizeDp, sizeDp >= NUM_M ? 6 : 5);
    }

    LinearLayout balls(Game g, int[] nums, int extra, float sizeDp, int gapDp) {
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
        float avail = m.widthPixels / m.density - 72; // screen minus the page and card margins
        float gaps = (n - 1) * gapDp + gapDp;            // the extra number has a double gap
        return Math.max(22, Math.min(sizeDp, (avail - gaps) / n));
    }

    private LinearLayout.LayoutParams sized(float sizeDp, int leftDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp));
        lp.leftMargin = dp(leftDp);
        return lp;
    }

    /** A number's tile: dark glass with the figure in silver, or ({@code lit}) solid in the light with dark ink. */
    TextView ball(String s, boolean lit, float sizeDp) {
        TextView t = lit ? ink(s, sizeDp * 0.44f, Theme.monoBold(a)) : chrome(s, sizeDp * 0.44f);
        t.setTypeface(Theme.monoBold(a));
        t.setGravity(Gravity.CENTER);
        float r = sizeDp * 0.3f;
        t.setBackground(lit ? Theme.lit(a, r, false) : Theme.dark(a, r, false));
        t.setIncludeFontPadding(false);
        return t;
    }

    /**
     * Colour for how far a value is from fair (z, in standard deviations): lit in the light when it came up more,
     * fading to dim when it came up less; white-ish when it's as expected. One light, no second colour.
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
