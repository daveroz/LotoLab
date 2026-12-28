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
 * The app's picture: silk in long folds falling side by side, sand where they catch the light, swaying where they are, each at
 * its own pace, so it never repeats; over it a grain that lives as a film's does, new grains all the time, each fading into the
 * next. The same silk as Budgetwise's and the trip planner's (their js/light.js), in LotoLab's colours.
 * It is alive on Android 13 and later, drawn by the graphics chip; before that, or with the phone's animations off, it is the still
 * picture (ground.webp). Both are of scripts/light.py's figures.
 */
final class Silk {
    static final long EVERY = 33; // ms between two pictures
    private final Bitmap picture;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private final RectF to = new RectF();
    private final Live live;

    Silk(Context c) {
        picture = load(c, R.drawable.ground);
        live = Build.VERSION.SDK_INT >= 33 ? Live.of(load(c, R.drawable.ramp)) : null;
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
                "uniform shader ramp; uniform float wide, t, grain;"
                + "float hash(float3 p) { p = fract(p * .1031); p += dot(p, p.zyx + 31.32); return fract((p.x + p.y) * p.z); }"
                + "float bell(float2 p, float n) { return (hash(float3(p, n)) + hash(float3(p, n + 311.)) + hash(float3(p, n + 623.)) - 1.5) * 2.; }"
                // the folds: softly ended under each, melting longer over it
                + "float silk(float2 q) {"
                + "  float2 r = float2(q.x * .921 + q.y * .389, q.y * .921 - q.x * .389);" // x along the folds, y across them
                + "  float v = 0., first = floor(r.y / 118.);"
                + "  for (int n = -1; n < 4; n++) {" // the ones near enough to be seen here
                + "    float i = first + float(n), h = hash(float3(i + 20., 3., 7.)), g = hash(float3(i + 20., 9., 2.));"
                + "    float a = r.x * (.0085 + .003 * h) + 6.28 * g + t * (.16 + .08 * h), b = r.x * .0047 + 2.6 * i - t * .13;"
                + "    float lean = 20. * (.0085 * cos(a) + .0037 * cos(b));"
                + "    float d = (r.y - (i + .35 * (h - .5)) * 118. - 20. * (sin(a) + .8 * sin(b))) / sqrt(1. + lean * lean);"
                + "    float on = .42 + .58 * (.5 + .5 * sin(r.x * .0105 + 4. * g + 1.9 * i + t * .17));"
                + "    v = max(v, (.5 + .16 * g) * on * exp(-pow(abs(d) / (d > 0. ? 30. * (.8 + .5 * h) : 62. * (.8 + .5 * g)), d > 0. ? 1.7 : 1.4)));"
                + "  }"
                + "  return .10 + .92 * v;"
                + "}"
                + "half4 main(float2 xy) {"
                + "  float2 at = floor(xy) + .5, q = at * 390. / wide;"
                + "  float3 c = float3(ramp.eval(float2(.5 + 255. * clamp(silk(q), 0., 1.), .5)).rgb) * (.66 + .34 * smoothstep(14., 50., q.y)) * (.52 + .48 * smoothstep(110., 190., q.y));" // quieter behind the clock and the logo
                // the grain: strongest midway, faint in the dark
                + "  float n = floor(grain), k = smoothstep(0., 1., grain - n);"
                + "  float g = mix(bell(at, mod(n, 300.)), bell(at, mod(n + 1., 300.)), k) / sqrt(k * k + (1. - k) * (1. - k));"
                + "  return half4(half3(clamp(c + g * (.009 + .046 * smoothstep(.05, .42, (c.r + c.g + c.b) / 3.)), 0., 1.)), 1.);"
                + "}";
        private static final float GRAIN = 11f; // new grains a second
        private final RuntimeShader shader;
        private final Paint paint = new Paint();
        private final double from = Math.random() * 900; // it begins at some other moment each time
        private long clock, last;

        private Live(Bitmap ramp) {
            shader = new RuntimeShader(SILK);
            BitmapShader colours = new BitmapShader(ramp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            colours.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
            shader.setInputShader("ramp", colours);
        }

        /** The living silk, or none where the phone won't have it: the still picture stays. */
        static Live of(Bitmap ramp) {
            try { return new Live(ramp); } catch (RuntimeException e) { return null; }
        }

        void pass(long now) {
            clock += Math.max(0, Math.min(2 * EVERY, now - last));
            last = now;
        }

        void draw(Canvas c, float w, float h) {
            shader.setFloatUniform("wide", w);
            shader.setFloatUniform("t", (float) (from + clock / 1000.0));
            shader.setFloatUniform("grain", (float) (clock / 1000.0 * GRAIN % 300));
            paint.setShader(shader);
            c.drawRect(0, 0, w, h, paint);
        }
    }
}
