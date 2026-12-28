"""Draws the app's picture: silk falling in long folds, grainy, out of near black and violet, sand where they catch the light.

    python3 scripts/light.py            (needs numpy and Pillow)

    app/src/main/res/drawable-nodpi/ground.webp   the picture, still, for phones where Silk.java can't draw it moving
    app/src/main/res/drawable-nodpi/ramp.png      its order of colours, for Silk.java

The rules: most of it stays near black; the colours keep one order, as heat has; the grain is strongest midway and faint in the
dark."""
import os

import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'app/src/main/res/drawable-nodpi')
K = 3                        # pixels to each of its units (a phone's px)
HEAT = [(0, '#070609'), (.18, '#15131F'), (.34, '#38325A'), (.5, '#6E6590'), (.62, '#B5A18A'), (.75, '#F3EBDD'), (.9, '#6F5D44'), (1, '#1E1911')]
MOMENT = 20                  # of the silk's time, in seconds: one that looks well still
rng = np.random.default_rng(4)


def ease(x, a, b):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def ramp(t, stops):
    """The stops as one continuous blend, smoothed, so that none of them leaves a ring."""
    g = np.linspace(-.2, 1.2, 1024)
    k = np.exp(-.5 * (np.arange(-120, 121) / 26) ** 2)
    k /= k.sum()
    cols = np.array([[int(c[i:i + 2], 16) / 255 for i in (1, 3, 5)] for _, c in stops])
    return np.stack([np.interp(t, g, np.convolve(np.pad(np.interp(g, [p for p, _ in stops], cols[:, i]), 120, 'edge'), k, 'valid'))
                     for i in range(3)], -1)



def save(name, rgb):
    lum = rgb.mean(-1)
    grain = (.010 + .052 * ease(lum, .05, .42) * (1 - .45 * ease(lum, .6, .95)))[..., None]
    rgb = rgb + rng.normal(size=lum.shape)[..., None] * grain + rng.normal(size=rgb.shape) * grain * .25
    Image.fromarray((np.clip(rgb, 0, 1) * 255 + .5).astype(np.uint8)).save(os.path.join(OUT, name), quality=80, method=6)


def ground():
    """A moment of the living silk (Silk.java), by the same figures."""
    w, h, t = 390, 850, MOMENT
    line = np.linspace(0, 1, 256)
    Image.fromarray((np.clip(ramp(line, HEAT)[None], 0, 1) * 255 + .5).astype(np.uint8)).save(os.path.join(OUT, 'ramp.png'), optimize=True)
    y, x = (np.mgrid[0:h * K, 0:w * K] + .5) / K

    def chance(*p):                                                                                    # the shader's hash
        p = np.array(p) * .1031 % 1
        p = p + p @ (p[::-1] + 31.32)
        return (p[0] + p[1]) * p[2] % 1

    rx, ry, v = x * .921 + y * .389, y * .921 - x * .389, 0                                             # along the folds, across them
    for i in range(-3, 10):
        own, g = chance(i + 20, 3, 7), chance(i + 20, 9, 2)
        a, b = rx * (.0085 + .003 * own) + 6.28 * g + t * (.16 + .08 * own), rx * .0047 + 2.6 * i - t * .13
        lean = 20 * (.0085 * np.cos(a) + .0037 * np.cos(b))
        d = (ry - (i + .35 * (own - .5)) * 118 - 20 * (np.sin(a) + .8 * np.sin(b))) / np.sqrt(1 + lean ** 2)
        on = .42 + .58 * (.5 + .5 * np.sin(rx * .0105 + 4 * g + 1.9 * i + t * .17))
        v = np.maximum(v, (.5 + .16 * g) * on * np.where(d > 0, np.exp(-(np.abs(d) / (30 * (.8 + .5 * own))) ** 1.7), np.exp(-(np.abs(d) / (62 * (.8 + .5 * g))) ** 1.4)))
    save('ground.webp', ramp(.10 + .92 * v, HEAT) * ((.66 + .34 * ease(y, 14, 50)) * (.52 + .48 * ease(y, 110, 190)))[..., None])            # quieter behind the clock and the logo



ground()
