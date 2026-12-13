package app.loto.analysis;

import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import java.util.Locale;

/**
 * Charts in Nova's one accent: square cells in the switch's greys; values above expectation are washed in clay,
 * stronger the further they are from fair, and those below it stay dark, their figures dimmer. No second colour. Each
 * view has a fixed height and fills the card's width.
 */
final class Charts {
    private Charts() {}

    /** A cell's fill: the switch's first grey. */
    private static final int TRACK = 0xFF141414;

    private abstract static class Base extends View {
        /** A dp and an sp, in pixels. */
        final float d, sp;
        final int heightPx;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);

        Base(Context c, float heightDp) {
            super(c);
            d = getResources().getDisplayMetrics().density;
            heightPx = Math.round(heightDp * d);
            sp = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, 1, getResources().getDisplayMetrics());
            txt.setTypeface(Theme.monoMedium(c));
            txt.setFontFeatureSettings("tnum");
            txt.setColor(Theme.MUTED);
            txt.setTextSize(10 * sp);
            txt.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(MeasureSpec.getSize(w), heightPx);
        }

        void dashed(Canvas c, float x0, float x1, float y, int color) {
            Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(Math.max(1f, d));
            line.setColor(color);
            line.setPathEffect(new DashPathEffect(new float[]{4 * d, 3 * d}, 0));
            c.drawLine(x0, y, x1, y, line);
        }
    }

    /** Chance: the four positions side by side, one cell per digit, warm or cool by how far from fair. */
    static final class Heat extends Base {
        private final Analysis.Cell[][] cells;

        Heat(Context c, Analysis.Cell[][] cells) {
            super(c, 10 * 25 + 22);
            this.cells = cells;
        }

        /** The baseline that centres figures (Futura's capitals and figures are 0.754 of the size) on {@code y}. */
        private float mid(float y) {
            return y + txt.getTextSize() * 0.377f;
        }

        @Override
        protected void onDraw(Canvas c) {
            int cols = cells.length;
            float w = getWidth(), head = 18 * d, labelW = 22 * d;
            float cw = (w - labelW) / cols, ch = (getHeight() - head) / 10f;
            Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
            Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
            edge.setStyle(Paint.Style.STROKE);
            edge.setStrokeWidth(Math.max(1f, Math.round(d)));
            int key = Theme.key();
            // the positions' heads: 10, Bold, spaced capitals; the digits down the side 12; the counts in the cells 13
            txt.setTypeface(Theme.uiBold(getContext()));
            txt.setLetterSpacing(0.1f);
            txt.setTextSize(10 * sp);
            for (int col = 0; col < cols; col++) {
                txt.setColor(Theme.MUTED);
                c.drawText(Analysis.pos(col).toUpperCase(T.L), labelW + cw * col + cw / 2, mid(head / 2 - d), txt);
            }
            txt.setLetterSpacing(0f);
            txt.setTypeface(Theme.monoMedium(getContext()));
            for (int v = 0; v < 10; v++) {
                txt.setColor(Theme.MUTED);
                txt.setTextSize(12 * sp);
                c.drawText(String.valueOf(v), labelW / 2, mid(head + ch * v + ch / 2), txt);
                txt.setTextSize(13 * sp);
                for (int col = 0; col < cols; col++) {
                    Analysis.Cell cell = cells[col][v];
                    double z = cell.z;
                    RectF r = new RectF(labelW + cw * col + 2 * d, head + ch * v + 2 * d, labelW + cw * (col + 1) - 2 * d,
                            head + ch * (v + 1) - 2 * d);
                    fill.setColor(TRACK);
                    c.drawRect(r, fill);
                    if (z > 0) { // came up more: lit, stronger the further from fair
                        float a = (float) Math.min(0.55, 0.06 + z * 0.18);
                        fill.setColor(Scene.alpha(key, a));
                        c.drawRect(r, fill);
                        if (z >= 2) { // far above: framed in clay too
                            float in = edge.getStrokeWidth() / 2;
                            edge.setColor(key);
                            c.drawRect(r.left + in, r.top + in, r.right - in, r.bottom - in, edge);
                        }
                    }
                    txt.setColor(z >= 2 ? Theme.TEXT : z <= -1 ? Theme.DIM : Theme.TEXT_SOFT);
                    c.drawText(String.format(Locale.US, "%d", Math.round(cell.observed)), r.centerX(), mid(r.centerY()), txt);
                }
            }
        }
    }
}
