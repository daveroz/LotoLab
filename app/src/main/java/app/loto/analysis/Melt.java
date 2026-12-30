package app.loto.analysis;

import android.annotation.TargetApi;
import android.graphics.RenderEffect;
import android.graphics.RuntimeShader;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;

/**
 * What goes up under the clock melts, as in Budgetwise and Worldly (Nova's melt): in a strip a little taller than the
 * status bar it is drawn out toward the top edge, runs together and sinks into the dark, each of them easing in from nothing at the
 * strip's foot, so no line shows where it starts. At rest there is none of it: it comes with the finger, all there once the page is
 * {@link #ALL} up. The graphics chip draws it on Android 13 and later; before that the strip only dims.
 */
final class Melt {
    /** How far under the status bar it reaches, and how far up the page is when all of it is there (dp). */
    static final int UNDER = 22, ALL = 56;
    /** How dark it is at the top edge. */
    private static final float DIM = 0.78f;

    /** One way of the blur, the wider the nearer to the top edge; across, each line is also taken from further down the page. */
    static final String BLUR =
            "uniform shader page; uniform float tall, much, px, down;"
            + "half4 main(float2 at) {"
            + "  float up = 1. - at.y / tall;"
            + "  if (up <= 0.) return page.eval(at);"
            + "  float wide = 15. * px * much * up * up * up;"
            + "  if (down < .5) at.y += .5 * tall * much * up * up;"
            + "  if (wide < .2) return page.eval(at);"
            + "  float2 step = (down < .5 ? float2(1., 0.) : float2(0., 1.)) * wide * .2;"
            + "  half4 sum = half4(0.); float all = 0.;"
            + "  for (int i = -13; i <= 13; i++) {"
            + "    float w = exp(-.02 * float(i * i));"
            + "    float2 q = at + step * float(i);"
            + "    sum += page.eval(float2(q.x, max(q.y, .5))) * half(w); all += w;"
            + "  }"
            + "  return sum / half(all);"
            + "}";

    private final View behind, shade;
    private final float px;
    private float tall = 1, much = -1;
    private boolean plain = Build.VERSION.SDK_INT < 33;

    /** Melts the top of {@code behind}, which {@code shade}, over it, dims. */
    Melt(View behind, View shade) {
        this.behind = behind;
        this.shade = shade;
        px = shade.getResources().getDisplayMetrics().density;
        int[] dark = new int[17];
        for (int i = 0; i <= 16; i++) dark[i] = Scene.alpha(Theme.BG, DIM * (1 - eased(i / 16f)));
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, dark));
        shade.setAlpha(0);
    }

    static float eased(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** The status bar is {@code top} pixels tall. */
    void under(int top) {
        tall = top + UNDER * px;
        shade.getLayoutParams().height = Math.round(tall);
        shade.requestLayout();
        float was = much;
        much = -1;
        if (was >= 0) show(was);
    }

    /** The page is {@code up} pixels up. */
    void scrolled(int up) { show(eased(up / (ALL * px))); }

    private void show(float now) {
        if (now == much) return;
        much = now;
        shade.setAlpha(now);
        if (plain) return;
        try {
            behind.setRenderEffect(now > 0 ? effect() : null);
        } catch (RuntimeException e) { // a phone that won't have it: it dims
            plain = true;
            behind.setRenderEffect(null);
        }
    }

    @TargetApi(33)
    private RenderEffect effect() {
        return RenderEffect.createChainEffect(RenderEffect.createRuntimeShaderEffect(way(1, tall, much, px), "page"),
                RenderEffect.createRuntimeShaderEffect(way(0, tall, much, px), "page"));
    }

    /** The blur across ({@code down} 0), then down (1). */
    @TargetApi(33)
    static RuntimeShader way(int down, float tall, float much, float px) {
        RuntimeShader s = new RuntimeShader(BLUR);
        s.setFloatUniform("tall", tall);
        s.setFloatUniform("much", much);
        s.setFloatUniform("px", px);
        s.setFloatUniform("down", down);
        return s;
    }
}
