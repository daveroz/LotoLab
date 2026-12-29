"""Draws the app's picture: silk falling in long folds, near black and violet, a line of soft yellow, sand in the heart of each fold.

    python3 scripts/light.py            (needs numpy and Pillow)

    app/src/main/res/drawable-nodpi/ground.webp   the picture, still, for phones where Silk.java can't draw it moving
    app/src/main/res/drawable-nodpi/ramp.png      its order of colours, for Silk.java
    app/src/main/res/drawable-nodpi/grain.png     its grain, for Silk.java

The rules: most of it stays near black; the colours keep one order, as heat has; the two opposite ones, as vivid, meet only through a
soft yellow; the grain moves the light a little along those colours, so a speck has the one that comes next, and never a black one."""
import os

import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'app/src/main/res/drawable-nodpi')
K = 3                        # pixels to each of its units (a phone's px)
HEAT = [(0, '#070609'), (.20, '#130A24'), (.31, '#422876'), (.395, '#8A62CC'), (.43, '#CDACB8'), (.47, '#FFE3A0'), (.55, '#F0CE9A'), (.635, '#B58D5E'), (.74, '#574026'), (.85, '#130E08')]
MOMENT = 20                  # of the silk's time, in seconds: one that looks well still
FINE, REACH = 1.25, .08     # how fine the grain is (more is finer), and the furthest it moves the light


def ease(x, a, b):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def ramp(t, stops):
    """The stops as one continuous blend, smoothed, so that none of them leaves a ring."""
    g = np.linspace(-.2, 1.2, 1024)
    k = np.exp(-.5 * (np.arange(-120, 121) / 22.6) ** 2)
    k /= k.sum()
    cols = np.array([[int(c[i:i + 2], 16) / 255 for i in (1, 3, 5)] for _, c in stops])
    return np.stack([np.interp(t, g, np.convolve(np.pad(np.interp(g, [p for p, _ in stops], cols[:, i]), 120, 'edge'), k, 'valid'))
                     for i in range(3)], -1)


def grain():
    """The grain's tile, for Silk.java too: how much more or less light each place has, half for none.

    It is the grain of Paper Shaders 0.0.84's Grain Gradient (https://github.com/paper-design/shaders), Copyright 2026 Paper, Apache
    License 2.0 (app/src/main/assets/paper/LICENSE). Changed here: written with numpy, once, into a tile; its random numbers are
    sums, not a picture; its widest changes, too wide to be seen, are left out."""
    n = 1024
    y, x = (np.mgrid[0:n, 0:n] + .5) / K * FINE

    def chance(x, y):
        h = (x.astype(np.int64) * 374761393 + y.astype(np.int64) * 668265263) & 0xFFFFFFFF
        h = ((h ^ h >> 13) * 1274126177) & 0xFFFFFFFF
        return ((h ^ h >> 16) & 0xFFFF) / 65535

    def soft(x, y):
        i, j = np.floor(x), np.floor(y)
        u, v = ((f * f * (3 - 2 * f)) for f in (x - i, y - j))
        return (chance(i, j) * (1 - u) + chance(i + 1, j) * u) * (1 - v) + (chance(i, j + 1) * (1 - u) + chance(i + 1, j + 1) * u) * v

    def turn(x, y, a):
        return np.cos(a) * x - np.sin(a) * y, np.sin(a) * x + np.cos(a) * y

    def cloudy(x, y):
        out, much = 0, .2
        for _ in range(3):
            x, y = turn(x, y, -.3)
            out, x, y, much = out + much * soft(x, y), x * 1.99, y * 1.99, much * .6
        return out

    def simplex(x, y):
        s = (x + y) * .366025403784439
        i, j = np.floor(x + s), np.floor(y + s)
        back = (i + j) * .211324865405187
        x0, y0 = x - i + back, y - j + back
        a = (x0 > y0).astype(float)
        out = 0
        for di, dj, dx, dy in ((0, 0, 0, 0), (a, 1 - a, .211324865405187, .211324865405187), (1, 1, .422649730810374, .422649730810374)):
            cx, cy = x0 - di + dx, y0 - dj + dy
            p = ((((j + dj) % 289 * 34 + 1) * ((j + dj) % 289)) % 289 + (i + di) % 289)
            p = (p * 34 + 1) * p % 289
            g = 2 * (p * .024390243902439 % 1) - 1
            h = np.abs(g) - .5
            g = g - np.floor(g + .5)
            out = out + np.clip(.5 - cx * cx - cy * cy, 0, None) ** 4 * (1.79284291400159 - .85373472095314 * (g * g + h * h)) * (g * cx + h * cy)
        return 130 * out

    base = simplex(x * .5, y * .5)
    by = .06 * base * simplex(x * .2, y * .2) + .2 * np.clip(.75 * base - .2 - cloudy(*turn(.4 * x, .4 * y, 2)), 0, 1)
    tile = np.round(np.clip(.5 + (by - by.mean()) / (2 * REACH), 0, 1) * 30) / 30                          # 31 steps are plenty, and a smaller file
    Image.fromarray((tile * 255 + .5).astype(np.uint8)).save(os.path.join(OUT, 'grain.png'), optimize=True)
    return (tile - .5) * 2 * REACH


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
    by = np.tile(grain(), (h * K // 1024 + 1, w * K // 1024 + 1))[:h * K, :w * K]
    rgb = ramp(.10 + .92 * v + by, HEAT) * ((.66 + .34 * ease(y, 14, 50)) * (.42 + .58 * ease(y, 110, 190)))[..., None]            # quieter behind the clock and the logo
    Image.fromarray((np.clip(rgb, 0, 1) * 255 + .5).astype(np.uint8)).save(os.path.join(OUT, 'ground.webp'), quality=80, method=4)


ground()
