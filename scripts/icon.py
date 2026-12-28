"""LotoLab's icon: a four-leaf clover, for luck, in sand on the violet of the page, lines like the silk's folds behind.

    python3 scripts/icon.py [<file.png>]      writes the app's icons, or one 512 px picture of it (needs numpy, Pillow, shapely)

Placed on the adaptive icon's 108 dp grid, of which launchers show about the middle 72. The mark stands where the eye puts
its middle, not where its box does: the stem sticks out but weighs little."""
import os
import sys

import numpy as np
from PIL import Image, ImageChops, ImageDraw
from shapely.affinity import rotate, scale, translate
from shapely.geometry import Point
from shapely.ops import unary_union

DARK, LINE = '#12101D', '#25203A'
LIGHT = [(0, '#F6E9D2'), (0.45, '#BFA278'), (1, '#7468A8')]  # across the mark, from the upper right to the lower left
SIZE = 0.9
MIDDLE = (54, 50)       # where the leaves meet, before the mark is put in its place


def disc(x, y, r):
    return Point(x, y).buffer(r, quad_segs=48)


def heart():
    """A leaf pointing up from the middle: two round lobes over a point, its corners a little soft."""
    x, y = MIDDLE
    point = disc(x, y - 3.5, 1.5)
    leaf = unary_union([unary_union([disc(x + a, y - 18.4, 7.3), point]).convex_hull for a in (-6.1, 6.1)])
    leaf = leaf.buffer(-1.2, quad_segs=32).buffer(1.2, quad_segs=32)
    return leaf.buffer(1.1, quad_segs=48).buffer(-1.1, quad_segs=48)


def mark():
    """Four leaves and, behind them, the end of a short curved stem; the whole leaning 16 degrees to the right at its foot."""
    x, y = MIDDLE
    leaves = unary_union([rotate(heart(), 45 + 90 * i, origin=MIDDLE) for i in range(4)])
    stem = unary_union([disc(x + 7 * t * t, y + 6 + 23 * t, 2.3 + 1.5 * t * t) for t in (i / 40 for i in range(41))])
    stem = stem.difference(leaves.buffer(2.4, quad_segs=48))
    shape = unary_union([q for q in unary_union([leaves, stem]).geoms if q.area > 6])
    l, t, r, b = shape.bounds
    k = 59 / max(r - l, b - t)
    shape = scale(translate(shape, 54 - (l + r) / 2, 54 - (t + b) / 2), k, k, origin=(54, 54))
    return rotate(shape, -16, origin=(54, 54))


def balanced(shape):
    """The mark at its size, its middle for the eye on the icon's: more than half way from its box's middle to its weight's,
    and half a dp lower, as its light top draws the eye up."""
    shape = scale(shape, SIZE, SIZE, origin=(54, 54))
    l, t, r, b = shape.bounds
    w = shape.centroid
    return translate(shape, 54 - (0.6 * w.x + 0.4 * (l + r) / 2), 54.5 - (0.6 * w.y + 0.4 * (t + b) / 2))


MARK = balanced(mark())
PARTS = list(MARK.geoms) if hasattr(MARK, 'geoms') else [MARK]


def ground(n, view):
    """The dark of the page, and the lines of the app's picture on it, thicker toward the bottom."""
    a, b = view
    y, x = np.mgrid[0:n, 0:n]
    x, y = a + (x + 0.5) / n * (b - a), a + (y + 0.5) / n * (b - a)
    u, v = (x - 18) / 72, (y - 18) / 72
    at = y + x * 0.95 + 7 * np.sin(x / 72 * 2 * np.pi * 0.55 + 0.6)
    step, wide = 7.6, np.clip(u * 0.4 + v * 0.8 - 0.05, 0, 1) * 2.6 + 0.15
    gy, gx = np.gradient(at)
    g = np.hypot(gx, gy)
    on = np.clip(wide / 2 / g - np.abs(at / step - np.round(at / step)) * step / g + 0.5, 0, 1)[..., None]
    rgb = lambda c: (np.array([int(c[i:i + 2], 16) for i in (1, 3, 5)]) / 255) ** 2.2
    img = (rgb(DARK) + (rgb(LINE) - rgb(DARK)) * on) ** (1 / 2.2)
    return Image.fromarray((img * 255 + 0.5).astype(np.uint8)).convert('RGBA')


def draw(px, mark=True, back=True, view=(0, 108), shape=None):
    n, (a, b) = px * 4, view
    k = n / (b - a)
    img = ground(n, view) if back else Image.new('RGBA', (n, n), (0, 0, 0, 0))
    if mark:
        on = Image.new('L', (n, n), 0)
        d = ImageDraw.Draw(on)
        for p in PARTS:
            d.polygon([((x - a) * k, (y - a) * k) for x, y in p.exterior.coords], fill=255)
            for h in p.interiors:
                d.polygon([((x - a) * k, (y - a) * k) for x, y in h.coords], fill=0)
        l, t, r, e = MARK.bounds
        y, x = np.mgrid[0:n, 0:n]
        x, y = a + (x + 0.5) / k, a + (y + 0.5) / k
        s = np.clip((r - x) / (r - l) * 0.38 + (y - t) / (e - t) * 0.62, 0, 1)
        lit = np.dstack([np.interp(s, [q for q, _ in LIGHT], [int(c[i:i + 2], 16) for _, c in LIGHT]) for i in (1, 3, 5)])
        img.paste(Image.fromarray((lit + 0.5).astype(np.uint8)), (0, 0), on)
        if not back:                                    # its colour runs on under the clear, so its edge stays clean
            img = Image.merge('RGBA', (*Image.fromarray((lit + 0.5).astype(np.uint8)).split(), on))
    if shape is not None:
        cut = Image.new('L', (n, n), 0)
        ImageDraw.Draw(cut).rounded_rectangle([0, 0, n - 1, n - 1], radius=shape * n, fill=255)
        img.putalpha(ImageChops.multiply(img.getchannel('A'), cut))
    return img.resize((px, px), Image.LANCZOS)


SHOWN = (18, 90)


def main():
    if len(sys.argv) > 1:
        return draw(512, view=SHOWN, shape=0.22).save(sys.argv[1])
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
    res = os.path.join(root, 'app/src/main/res')
    for dpi, k in (('mdpi', 1), ('hdpi', 1.5), ('xhdpi', 2), ('xxhdpi', 3), ('xxxhdpi', 4)):
        to = lambda name: os.path.join(res, f'mipmap-{dpi}', name + '.webp')
        draw(round(108 * k), back=False).save(to('ic_launcher_foreground'), lossless=True)
        draw(round(108 * k), mark=False).convert('RGB').save(to('ic_launcher_background'), lossless=True)
    draw(1024).convert('RGB').save(os.path.join(root, 'assets/icon.webp'), quality=92)
    rings = [q.simplify(0.01) for p in PARTS for q in [p.exterior, *p.interiors]]
    path = ''.join('M' + 'L'.join(f'{x:.2f},{y:.2f}' for x, y in list(q.coords)[:-1]) + 'Z' for q in rings)
    with open(os.path.join(res, 'drawable/ic_launcher_monochrome.xml'), 'w') as f:
        f.write(f'''<?xml version="1.0" encoding="utf-8"?>
<!-- The themed icon's silhouette: the clover, drawn by scripts/icon.py -->
<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#FFFFFFFF" android:fillType="evenOdd" android:pathData="{path}" />
</vector>
''')


if __name__ == '__main__':
    main()
