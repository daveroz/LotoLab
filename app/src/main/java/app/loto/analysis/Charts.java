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
 * Charts in Nova's one light: cells sit in the segmented control's recessed track; values above expectation are lit
 * in the ice light, stronger the further they are from fair, and those below it stay dark, their figures dimmer. No
 * second colour. Each view has a fixed height and fills the card's width.
 */
final class Charts {
    private Charts() {}

    /** A cell's well: the segmented control's track. */
    private static final int TRACK = 0xFF10131A;

    private abstract static class Base extends View {
        final float d;
        final int heightPx;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);

        Base(Context c, float heightDp) {
            super(c);
            d = getResources().getDisplayMetrics().density;
            heightPx = Math.round(heightDp * d);
            setLayerType(LAYER_TYPE_SOFTWARE, null); // the blur of the glow needs it
            glow.setMaskFilter(new BlurMaskFilter(4 * d, BlurMaskFilter.Blur.NORMAL));
            txt.setTypeface(Theme.monoMedium(c));
            txt.setColor(Theme.MUTED);
            txt.setTextSize(9 * d * Theme.FONT_SCALE);
            txt.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(MeasureSpec.getSize(w), heightPx);
        }

        void dashed(Canvas c, float x0, float x1, float y, int color) {
            Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(1.2f * d);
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
            txt.setTextSize(10.5f * d * Theme.FONT_SCALE);
        }

        @Override
        protected void onDraw(Canvas c) {
            int cols = cells.length;
            float w = getWidth(), head = 18 * d, labelW = 22 * d;
            float cw = (w - labelW) / cols, ch = (getHeight() - head) / 10f;
            Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
            Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
            edge.setStyle(Paint.Style.STROKE);
            edge.setStrokeWidth(Math.max(1f, 0.7f * d));
            int key = Theme.key();
            txt.setTypeface(Theme.uiBold(getContext()));
            txt.setLetterSpacing(0.12f);
            for (int col = 0; col < cols; col++) {
                txt.setColor(Theme.MUTED);
                c.drawText(Analysis.pos(col).toUpperCase(T.L), labelW + cw * col + cw / 2, 12 * d, txt);
            }
            txt.setLetterSpacing(0f);
            txt.setTypeface(Theme.monoMedium(getContext()));
            for (int v = 0; v < 10; v++) {
                txt.setColor(Theme.DIM);
                c.drawText(String.valueOf(v), labelW / 2, head + ch * v + ch / 2 + 3.5f * d, txt);
                for (int col = 0; col < cols; col++) {
                    Analysis.Cell cell = cells[col][v];
                    double z = cell.z;
                    RectF r = new RectF(labelW + cw * col + 2 * d, head + ch * v + 2 * d, labelW + cw * (col + 1) - 2 * d,
                            head + ch * (v + 1) - 2 * d);
                    fill.setColor(TRACK);
                    c.drawRoundRect(r, 6 * d, 6 * d, fill);
                    if (z > 0) { // came up more: lit, stronger the further from fair
                        float a = (float) Math.min(0.62, 0.06 + z * 0.2);
                        fill.setColor(Scene.alpha(key, a));
                        c.drawRoundRect(r, 6 * d, 6 * d, fill);
                        edge.setColor(Scene.alpha(key, Math.min(0.8f, a + 0.12f)));
                    } else {
                        edge.setColor(Scene.alpha(Stage.ICE, 0.05f));
                    }
                    c.drawRoundRect(r, 6 * d, 6 * d, edge);
                    txt.setColor(z >= 2 ? Theme.ON : z <= -1 ? Theme.DIM : Theme.TEXT_SOFT);
                    c.drawText(String.format(Locale.US, "%d", Math.round(cell.observed)), r.centerX(), r.centerY() + 3.5f * d, txt);
                }
            }
        }
    }
}
