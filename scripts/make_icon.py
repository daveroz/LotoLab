"""LotoLab's app icon (2.01), in Nova: Worldly's crystal icon made a lottery ball.

A ball of clear crystal on deep space, as Worldly's globe: its bevel lit icy towards the top left and warm towards
the bottom right, an icy glint with an anamorphic streak at its top left and a warm one with halation at its bottom
right. Inside, LotoLab's mark: a ring chart of three shares round the ball's number disc, the shares in Nova's three
materials (the ice light, polished silver, dark glass), and a 7 in polished silver (Futura 100 Bold) on the disc.
Haze, a few out-of-focus specks and film grain, as Worldly's.

Writes the adaptive icon's two layers in every density (app/src/main/res/mipmap-*dpi/ic_launcher_{background,
foreground}.webp), the themed-icon silhouette (app/src/main/res/drawable/ic_launcher_monochrome.xml) and the master
picture (assets/icon.webp, 1024 x 1024). Run from the repository root (needs numpy, Pillow and fontTools):

    python3 scripts/make_icon.py                 writes the icon
    python3 scripts/make_icon.py preview.png     also writes a preview under three launcher masks and small sizes
"""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FONT = os.path.join(ROOT, 'app/src/main/assets/fonts/futura100-bold.otf')
RES = os.path.join(ROOT, 'app/src/main/res')

S = 1024                       # the adaptive icon's 108 dp canvas
cx = cy = S / 2
R = 0.255 * S                  # the ball (inside the 66 dp safe zone)
yy, xx = np.mgrid[0:S, 0:S].astype(np.float32) + 0.5
dx, dy = xx - cx, yy - cy
d = np.hypot(dx, dy)
th = np.arctan2(dy, dx)
ang = (np.degrees(np.arctan2(dx, -dy)) + 360) % 360   # 0 at the top, clockwise
rng = np.random.default_rng(20261202)

ICE = np.array([0.80, 0.90, 1.00]); WHITE = np.ones(3); WARM = np.array([1.0, 0.63, 0.31])
HAL = np.array([1.0, 0.35, 0.18]); STREAK = np.array([0.55, 0.78, 1.0])
KEY = np.array([0x8F, 0xCB, 0xFF]) / 255.0       # Nova's light at rest
KEY_HOT = np.array([0xE9, 0xF6, 0xFF]) / 255.0
CHROME = [(0.0, np.array([1.0, 1.0, 1.0])), (0.42, np.array([0xE6, 0xEA, 0xF0]) / 255.0),
          (1.0, np.array([0xA3, 0xAC, 0xB8]) / 255.0)]

# the mark's proportions, in radii of the ball
DISC = 0.40                     # the number disc
RING_IN, RING_OUT = 0.54, 0.74  # the ring chart
GAP = 7.0                       # degrees between shares
# the three shares (degrees, clockwise from the top): the light on the right, silver at the bottom left, glass above it
SHARES = [(0 + GAP / 2, 172 - GAP / 2, 'light'), (172 + GAP / 2, 292 - GAP / 2, 'silver'), (292 + GAP / 2, 360 - GAP / 2, 'glass')]


def g(v, s):
    return np.exp(-(v / s) ** 2)


def blur(a, s):
    """About a gaussian of sigma s: three box blurs, along both axes."""
    r = max(1, int(s * 0.9))
    out = a.copy()
    for _ in range(3):
        for ax in (0, 1):
            c = np.cumsum(np.pad(out, [(r + 1, r) if i == ax else (0, 0) for i in range(out.ndim)], mode='edge'), axis=ax)
            hi = np.take(c, np.arange(2 * r + 1, 2 * r + 1 + out.shape[ax]), axis=ax)
            lo = np.take(c, np.arange(0, out.shape[ax]), axis=ax)
            out = (hi - lo) / (2 * r + 1)
    return out


def col(mask, colour):
    return mask[..., None] * colour[None, None, :]


def chrome(t):
    """Nova's polished silver at t (0 at the top of a figure, 1 at its foot)."""
    t = np.clip(t, 0, 1)[..., None]
    a0, c0 = CHROME[0]; a1, c1 = CHROME[1]; a2, c2 = CHROME[2]
    lo = c0 + (c1 - c0) * (t / a1)
    hi = c1 + (c2 - c1) * ((t - a1) / (a2 - a1))
    return np.where(t < a1, lo, hi)


# ---------------------------------------------------------------- the background: deep space, haze, specks, grain
bg = np.zeros((S, S, 3), np.float32) + np.array([0.016, 0.021, 0.034])
bg += col(np.exp(-((dx / (0.62 * S)) ** 2 + ((dy + 0.06 * S) / (0.55 * S)) ** 2)), np.array([0.05, 0.065, 0.095]))
bg += col(np.exp(-(((dx - 0.22 * S) / (0.3 * S)) ** 2 + ((dy - 0.24 * S) / (0.3 * S)) ** 2)), np.array([0.045, 0.026, 0.014]))
for i in range(22):
    px, py = rng.uniform(0.06, 0.94, 2) * S
    rad = rng.uniform(2.5, 10)
    c = ICE if rng.random() < 0.6 else WARM
    bg += col(g(np.hypot(xx - px, yy - py), rad) * rng.uniform(0.04, 0.14), c)

# ---------------------------------------------------------------- the crystal ball
inside = np.clip(R - d + 0.5, 0, 1)
diag = (dx + dy) / (2 * R)                               # -1 at the top left, +1 at the bottom right
glass = np.array([0.12, 0.15, 0.21])[None, None, :] * (1 - (diag[..., None] + 1) / 2) \
        + np.array([0.026, 0.03, 0.045])[None, None, :] * ((diag[..., None] + 1) / 2)
body_a = 0.9 * inside
light = np.zeros((S, S, 3), np.float32)
lit = np.clip(0.3 + 0.7 * (-(dx + dy) / (1.4 * R) + 0.35), 0.15, 1)   # how much a cut faces the light (top left)
# the room reflected in it: a soft band across its upper left, and a warm glow inside its lower right
perp = (dx - dy) / (2 * R)
light += col(g(diag + 0.48, 0.13) * np.clip(1 - np.abs(perp) * 1.4, 0, 1) * inside * 0.06, ICE)
light += col(g(np.hypot(dx - 0.42 * R, dy - 0.42 * R), 0.5 * R) * inside * 0.09, WARM)
# the bevel: its outer edge and a fainter inner one, lit icy towards the top left and warm towards the bottom right
w_ice = np.clip(np.cos(th + 0.75 * np.pi), 0, 1) ** 3
w_warm = np.clip(np.cos(th - 0.25 * np.pi), 0, 1) ** 4
bev = 0.11 * R
edge = g(d - R + 1.6, 2.8)
inner = g(d - (R - bev), 2.0) * 0.55
thick = np.clip((d - (R - bev)) / bev, 0, 1) * inside
rimcol = col(0.34 + 1.3 * w_ice, ICE) + col(1.05 * w_warm, WARM)
light += rimcol * (edge + inner)[..., None]
light += rimcol * (thick ** 2 * 0.22)[..., None]

# ---------------------------------------------------------------- the number disc: a polished face, its edge cut
rd = DISC * R
disc = np.clip(rd - d + 0.5, 0, 1)
light += col(disc * (0.035 + 0.07 * np.clip(-(dx + dy) / (2 * rd) + 0.5, 0, 1)), ICE)
light += col(g(d - rd, 2.4) * lit * 0.95, ICE)                    # the cut's lit edge
glass = glass * (1 - 0.45 * g(d - (rd - 4.5), 2.4)[..., None])     # and its shadow just inside

# ---------------------------------------------------------------- the ring chart: three shares in Nova's materials
r_in, r_out = RING_IN * R, RING_OUT * R
post = []   # (mask, colour) laid over the toned picture: the silver share and the 7, solid
for a0, a1, kind in SHARES:
    span = np.clip(np.minimum(ang - a0, a1 - ang) * math.pi / 180 * d + 0.5, 0, 1)
    band = np.clip(d - r_in + 0.5, 0, 1) * np.clip(r_out - d + 0.5, 0, 1)
    m = span * band
    # distance to the share's outline, inside it (for its cut edge)
    sd = np.minimum(np.minimum(d - r_in, r_out - d), np.minimum(ang - a0, a1 - ang) * math.pi / 180 * d)
    rim = g(sd - 1.4, 2.0) * (span > 0) * (band > 0)
    if kind == 'light':     # the ice light, solid as Nova's lit things: paler where it faces the light, its rim hot
        t = np.clip((-(dx + dy) / (2 * r_out) + 0.5), 0, 1)                 # 1 towards the top left
        base = KEY[None, None, :] * (0.9 + 0.1 * t[..., None]) + (KEY_HOT - KEY)[None, None, :] * (0.3 * t[..., None])
        hot = np.clip(rim * (0.45 + 0.5 * lit), 0, 1)[..., None]
        post.append((m * 0.97, base * (1 - hot) + KEY_HOT[None, None, :] * hot))
        light += blur(col(m, KEY), 14) * 0.35                               # its glow in the glass round it
    elif kind == 'silver':  # polished silver, white at the top of the ball to cool silver at its foot
        t = (yy - (cy - r_out)) / (2 * r_out)
        post.append((m * 0.96, chrome(t) * (0.9 + 0.1 * lit[..., None])))
        light += col(rim * 0.25 * lit, ICE)
    else:                   # dark glass: a breath of ice in it and its cut edge
        light += col(m * (0.05 + 0.05 * lit), ICE)
        light += col(rim * (0.3 + 0.5 * lit), ICE)
        glass = glass * (1 - 0.25 * m[..., None])

# ---------------------------------------------------------------- the 7, in polished silver, with a shadow under it
big = 4
cap = 1.0 * rd                                        # the figure's height
font = ImageFont.truetype(FONT, int(round(cap / 0.754 * big)))
mask = Image.new('L', (S * big, S * big), 0)
ImageDraw.Draw(mask).text((0, 0), '7', font=font, fill=255)
box = mask.getbbox()
mask = mask.crop(box)
w7, h7 = mask.size[0] / big, mask.size[1] / big
x7, y7 = cx - w7 / 2 - 0.02 * rd, cy - h7 / 2          # a touch left: a 7's weight is at its top right
seven = Image.new('L', (S * big, S * big), 0)
seven.paste(mask, (int(round(x7 * big)), int(round(y7 * big))))
seven = np.asarray(seven.resize((S, S), Image.LANCZOS), np.float32) / 255.0
shadow = blur(np.roll(seven, 5, axis=0), 4) * 0.7
glass = glass * (1 - shadow[..., None] * disc[..., None])
post.append((seven, chrome((yy - y7) / h7)))

# ---------------------------------------------------------------- the glints, as Worldly's
def star(x0, y0, core, halo, spikes_h, spikes_v, tint, halo_col, strength):
    out = np.zeros((S, S, 3), np.float32)
    rr = np.hypot(xx - x0, yy - y0)
    out += col(g(rr, core) * 2.2 * strength, WHITE)
    out += col(g(rr, halo) * 0.55 * strength, halo_col)
    out += col(g(rr, halo * 3.4) * 0.12 * strength, halo_col)
    ax, ay = np.abs(xx - x0), np.abs(yy - y0)
    out += col(g(yy - y0, 1.6) * np.exp(-ax / spikes_h) * 0.9 * strength, tint)
    out += col(g(xx - x0, 1.4) * np.exp(-ay / spikes_v) * 0.6 * strength, halo_col)
    return out


k = 0.7071
ix, iy = cx - R * k, cy - R * k
wx, wy = cx + R * k, cy + R * k
light += star(ix, iy, 6, 28, 270, 55, STREAK, ICE, 1.0)
light += col(g(yy - iy, 2.2) * np.exp(-np.abs(xx - ix) / 640) * 0.22, STREAK)   # the anamorphic streak
light += star(wx, wy, 6, 26, 180, 42, WARM, WARM, 0.85)
light += col(g(np.hypot(xx - wx, yy - wy) - 58, 13) * 0.07, HAL)                 # halation round the warm one
light += col(g(np.hypot(xx - wx, yy - wy), 95) * 0.08, WARM)

# bloom: the brightest light spreads a little into the haze
lum = light.max(axis=2)
light += blur(light * np.clip(lum - 0.6, 0, None)[..., None], 18) * 0.6

# ---------------------------------------------------------------- the two layers
def tone(x):
    return 1 - np.exp(-1.3 * x)


grain = rng.normal(0, 1, (S, S)).astype(np.float32)
bg_t = tone(bg) + grain[..., None] * 0.011
fg_p = glass * body_a[..., None] + light                     # premultiplied light over the glass
fg_p = tone(fg_p) + grain[..., None] * 0.008 * inside[..., None]
fg_a = np.clip(body_a + (1 - body_a) * np.clip(tone(light).max(axis=2), 0, 1), 0, 1)
for m, c in post:                                            # the solid silver, over everything in the ball
    fg_p = fg_p * (1 - m[..., None]) + c * m[..., None]
    fg_a = fg_a * (1 - m) + m


def chroma(img, amt=0.0022):
    """A touch of colour fringe: red a hair outward, blue a hair inward, from the centre."""
    out = img.copy()
    for ch, s in ((0, 1 + amt), (2, 1 - amt)):
        sx = np.clip(cx + (xx - cx) / s - 0.5, 0, S - 1.001)
        sy = np.clip(cy + (yy - cy) / s - 0.5, 0, S - 1.001)
        x0, y0 = sx.astype(int), sy.astype(int)
        fx, fy = sx - x0, sy - y0
        a = img[..., ch]
        out[..., ch] = (a[y0, x0] * (1 - fx) * (1 - fy) + a[y0, x0 + 1] * fx * (1 - fy)
                        + a[y0 + 1, x0] * (1 - fx) * fy + a[y0 + 1, x0 + 1] * fx * fy)
    return out


fg_p = chroma(fg_p)
comp = bg_t * (1 - fg_a[..., None]) + fg_p


def img(a):
    return Image.fromarray((np.clip(a, 0, 1) * 255 + 0.5).astype(np.uint8))


fg_c = np.where(fg_a[..., None] > 1e-4, fg_p / np.maximum(fg_a[..., None], 1e-4), 0)
fg_img = Image.fromarray((np.clip(np.dstack([np.clip(fg_c, 0, 1), fg_a]), 0, 1) * 255 + 0.5).astype(np.uint8), 'RGBA')
bg_img, comp_img = img(bg_t), img(comp)

for name, f in {'mdpi': 1, 'hdpi': 1.5, 'xhdpi': 2, 'xxhdpi': 3, 'xxxhdpi': 4}.items():
    n = int(round(108 * f))
    folder = os.path.join(RES, 'mipmap-' + name)
    os.makedirs(folder, exist_ok=True)
    bg_img.resize((n, n), Image.LANCZOS).save(os.path.join(folder, 'ic_launcher_background.webp'), lossless=True, method=6)  # keeps the grain
    fg_img.resize((n, n), Image.LANCZOS).save(os.path.join(folder, 'ic_launcher_foreground.webp'), quality=94, method=6)
comp_img.save(os.path.join(ROOT, 'assets/icon.webp'), quality=95, method=6)

# ---------------------------------------------------------------- the themed icon: the ball, the ring chart, the 7
def monochrome():
    from fontTools.pens.boundsPen import BoundsPen
    from fontTools.pens.svgPathPen import SVGPathPen
    from fontTools.pens.transformPen import TransformPen
    from fontTools.ttLib import TTFont
    u = 108 / S                                   # dp per pixel
    c, rb = 54.0, R * u
    tt = TTFont(FONT)
    gs = tt.getGlyphSet()
    name = tt.getBestCmap()[ord('7')]
    bp = BoundsPen(gs)
    gs[name].draw(bp)
    x0, y0, x1, y1 = bp.bounds
    scale = cap * u / (y1 - y0)
    ox = c - (x1 - x0) * scale / 2 - 0.02 * rd * u - x0 * scale
    oy = c + (y1 - y0) * scale / 2 + y0 * scale      # font units point up: flipped
    sp = SVGPathPen(gs, ntos=lambda v: ('%.2f' % v).rstrip('0').rstrip('.'))
    gs[name].draw(TransformPen(sp, (scale, 0, 0, -scale, ox, oy)))
    rdd = rd * u
    disc_path = 'M%.2f,%.2fa%.2f,%.2f 0,1 1,%.2f,0a%.2f,%.2f 0,1 1,%.2f,0z' % (c - rdd, c, rdd, rdd, 2 * rdd, rdd, rdd, -2 * rdd)
    rm, sw = (RING_IN + RING_OUT) / 2 * rb, (RING_OUT - RING_IN) * rb

    def arc(a0, a1):
        p0 = (c + rm * math.sin(math.radians(a0)), c - rm * math.cos(math.radians(a0)))
        p1 = (c + rm * math.sin(math.radians(a1)), c - rm * math.cos(math.radians(a1)))
        return 'M%.2f,%.2fA%.2f,%.2f 0 %d 1 %.2f,%.2f' % (p0[0], p0[1], rm, rm, 1 if a1 - a0 > 180 else 0, p1[0], p1[1])

    arcs = ''.join(arc(a0, a1) for a0, a1, _ in SHARES)
    ball = rb - 1.0
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- The themed-icon silhouette (generated by scripts/make_icon.py): the ball, the ring chart of three shares, the 7 -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#00000000" android:strokeColor="#FFFFFFFF" android:strokeWidth="1.6"
        android:pathData="M{c - ball:.2f},{c:.2f}a{ball:.2f},{ball:.2f} 0,1 1,{2 * ball:.2f},0a{ball:.2f},{ball:.2f} 0,1 1,{-2 * ball:.2f},0z" />
    <path android:fillColor="#00000000" android:strokeColor="#FFFFFFFF" android:strokeWidth="{sw:.2f}"
        android:pathData="{arcs}" />
    <path android:fillColor="#FFFFFFFF" android:fillType="evenOdd"
        android:pathData="{disc_path}{sp.getCommands()}" />
</vector>
'''


with open(os.path.join(RES, 'drawable/ic_launcher_monochrome.xml'), 'w') as f:
    f.write(monochrome())

# ---------------------------------------------------------------- a preview, if asked
if len(sys.argv) > 1:
    P = 512
    c = comp_img.resize((P, P), Image.LANCZOS)
    tiles = []
    for shape in ('circle', 'squircle', 'rounded'):
        m = Image.new('L', (P * 4, P * 4), 0)
        dr = ImageDraw.Draw(m)
        inset = int(P * 4 * 18 / 108)
        box = (inset, inset, P * 4 - inset, P * 4 - inset)
        if shape == 'circle':
            dr.ellipse(box, fill=255)
        elif shape == 'squircle':
            dr.rounded_rectangle(box, radius=int((box[2] - box[0]) * 0.36), fill=255)
        else:
            dr.rounded_rectangle(box, radius=int((box[2] - box[0]) * 0.18), fill=255)
        m = m.resize((P, P), Image.LANCZOS)
        t = Image.new('RGB', (P, P), (236, 236, 238))
        t.paste(c, (0, 0), m)
        tiles.append(t)
    small = [comp_img.crop((int(S * 18 / 108),) * 2 + (int(S * 90 / 108),) * 2).resize((s, s), Image.LANCZOS) for s in (48, 72, 96, 144)]
    sheet = Image.new('RGB', (P * 3 + 40, P + 180), (236, 236, 238))
    for i, t in enumerate(tiles):
        sheet.paste(t, (i * (P + 20), 0))
    x = 20
    for s in small:
        sheet.paste(s, (x, P + 20))
        x += s.width + 30
    sheet.save(sys.argv[1])
print('ok')
