package app.loto.analysis;

import android.animation.ValueAnimator;
import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Build;

/**
 * The app's picture: silk in long folds falling side by side, violet, soft yellow, then sand in their heart, swaying where they are, each at
 * its own pace, once in 15 to 26 seconds, so it never repeats. Over it a fine sprayed grain, which holds still while the silk moves: it gives the light a little
 * more or less, and a few specks of the next colour. The same silk as Budgetwise's and the trip planner's (their js/light.js), in LotoLab's colours.
 * It is alive on Android 13 and later, drawn by the graphics chip; before that, or with the phone's animations off, it is the still
 * picture (ground.webp). Both are of scripts/light.py's figures, which also says whose the grain is.
 */
final class Silk {
    static final long EVERY = 33; // ms between two pictures
    private final Bitmap picture;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private final RectF to = new RectF();
    private final Live live;

    Silk(Context c) {
        picture = load(c, R.drawable.ground);
        live = Build.VERSION.SDK_INT >= 33 ? Live.of(load(c, R.drawable.ramp), load(c, R.drawable.grain)) : null;
    }

    private static Bitmap load(Context c, int id) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        return BitmapFactory.decodeResource(c.getResources(), id, o);
    }

    /** Whether it moves on this phone, as it is set now. */
    boolean alive() { return live != null && ValueAnimator.areAnimatorsEnabled(); }

    /** Lets time pass, up to {@code now} (uptime, ms): a rest doesn't count, so it goes on from where it was. */
    void pass(long now) { if (live != null) live.pass(now); }

    /** Draws it from the canvas's origin, {@code w} wide, down to {@code h}. */
    void draw(Canvas c, float w, float h) {
        if (alive() && c.isHardwareAccelerated()) {
            live.draw(c, w, h);
            return;
        }
        to.set(0, 0, w, w * picture.getHeight() / picture.getWidth());
        c.save();
        c.clipRect(0, 0, w, h);
        c.drawBitmap(picture, null, to, paint);
        c.restore();
    }

    /** The moving silk. Its units are 390 across. */
    @TargetApi(33)
    static final class Live {
        static final String SILK =
                "uniform shader ramp, grain; uniform float wide, t;"
                + "float hash(float3 p) { p = fract(p * .1031); p += dot(p, p.zyx + 31.32); return fract((p.x + p.y) * p.z); }"
                // the folds: softly ended under each, melting longer over it
                + "float silk(float2 q) {"
                + "  float2 r = float2(q.x * .921 + q.y * .389, q.y * .921 - q.x * .389);" // x along the folds, y across them
                + "  float v = 0., first = floor(r.y / 118.);"
                + "  for (int n = -1; n < 4; n++) {" // the ones near enough to be seen here
                + "    float i = first + float(n), h = hash(float3(i + 20., 3., 7.)), g = hash(float3(i + 20., 9., 2.));"
                + "    float a = r.x * (.0085 + .003 * h) + 6.28 * g + t * (.29 + .14 * h), b = r.x * .0047 + 2.6 * i - t * .24;"
                + "    float lean = 20. * (.0085 * cos(a) + .0037 * cos(b));"
                + "    float d = (r.y - (i + .35 * (h - .5)) * 118. - 20. * (sin(a) + .8 * sin(b))) / sqrt(1. + lean * lean);"
                + "    float on = .42 + .58 * (.5 + .5 * sin(r.x * .0105 + 4. * g + 1.9 * i + t * .31));"
                + "    v = max(v, (.5 + .16 * g) * on * exp(-pow(abs(d) / (d > 0. ? 30. * (.8 + .5 * h) : 62. * (.8 + .5 * g)), d > 0. ? 1.7 : 1.4)));"
                + "  }"
                + "  return .10 + .92 * v;"
                + "}"
                + "half4 main(float2 xy) {"
                + "  float2 at = floor(xy) + .5, q = at * 390. / wide;"
                + "  float v = silk(q) + (grain.eval(at).r - .5) * .16;" // the tile is half where the grain does nothing, and goes .08 either way
                + "  half3 c = ramp.eval(float2(.5 + 255. * clamp(v, 0., 1.), .5)).rgb * half((.66 + .34 * smoothstep(14., 50., q.y)) * (.42 + .58 * smoothstep(110., 190., q.y)));" // quieter behind the clock and the logo
                + "  return half4(c, 1.);"
                + "}";
        private final RuntimeShader shader;
        private final Paint paint = new Paint();
        private final double from = Math.random() * 900; // it begins at some other moment each time
        private long clock, last;

        private Live(Bitmap ramp, Bitmap grain) {
            shader = new RuntimeShader(SILK);
            BitmapShader colours = new BitmapShader(ramp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            colours.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
            shader.setInputShader("ramp", colours);
            BitmapShader specks = new BitmapShader(grain, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
            specks.setFilterMode(BitmapShader.FILTER_MODE_NEAREST);
            shader.setInputShader("grain", specks);
        }

        /** The living silk, or none where the phone won't have it: the still picture stays. */
        static Live of(Bitmap ramp, Bitmap grain) {
            try { return new Live(ramp, grain); } catch (RuntimeException e) { return null; }
        }

        void pass(long now) {
            clock += Math.max(0, Math.min(2 * EVERY, now - last));
            last = now;
        }

        void draw(Canvas c, float w, float h) {
            shader.setFloatUniform("wide", w);
            shader.setFloatUniform("t", (float) (from + clock / 1000.0));
            paint.setShader(shader);
            c.drawRect(0, 0, w, h, paint);
        }
    }
}
