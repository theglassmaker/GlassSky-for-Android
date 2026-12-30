#!/usr/bin/env python3
"""Cuts landmarks out of a sheet with a magenta background.

cut.py sheet.png id id id ...   (left to right, top row first)

Writes out/<id>.png for each, cropped to what's there, with everything that
shines through its ironwork see-through as well.
"""
import sys, os
import numpy as np
from PIL import Image
from scipy import ndimage

HERE = os.path.dirname(os.path.abspath(__file__))

def key(im):
    """The picture without its magenta: colors as they'd be without it, and how much of each pixel is there."""
    c = np.asarray(im.convert('RGB')).astype(np.float32)
    h, w, _ = c.shape
    edge = np.concatenate([c[:6].reshape(-1, 3), c[-3:].reshape(-1, 3), c[:, :6].reshape(-1, 3), c[:, -6:].reshape(-1, 3)])
    back = np.median(edge, axis=0)
    r, g, b = c[..., 0], c[..., 1], c[..., 2]
    pink = np.minimum(r, b) - g
    most = min(back[0], back[2]) - back[1]
    # Nothing that's really there is pinker than this, apart from a little light from around it.
    a = 1 - np.clip((pink - 14) / (most * 0.96 - 14), 0, 1)
    a = np.where(a < 0.035, 0, a)
    f = (c - (1 - a[..., None]) * back) / np.maximum(a[..., None], 0.04)
    f = np.clip(f, 0, 255)
    # What's left of the pink at the edges: neither red nor blue may be stronger than green by more than the weaker of them allows.
    r, g, b = f[..., 0], f[..., 1], f[..., 2]
    over = np.maximum(np.minimum(r, b) - g, 0)
    f = np.stack([r - over, g, b - over], -1)
    return np.clip(f, 0, 255), a, back

def grow(f, a):
    """Gives what's see-through the color of what's next to it, so that nothing dark or pink comes in when it's made smaller."""
    solid = a > 0.6
    i = ndimage.distance_transform_edt(~solid, return_distances=False, return_indices=True)
    near = f[i[0], i[1]]
    k = np.clip((a - 0.25) / 0.5, 0, 1)[..., None]
    return f * k + near * (1 - k)

def pieces(a, n):
    """Where each of the [n] is: rows of them first, and then what's next to each other in a row."""
    solid = a > 0.3
    def runs(line, gap):
        out, i = [], 0
        idx = np.flatnonzero(line)
        if len(idx) == 0: return out
        s = p = idx[0]
        for x in idx[1:]:
            if x - p > gap: out.append((s, p + 1)); s = x
            p = x
        out.append((s, p + 1))
        return out
    rows = [r for r in runs(solid.sum(1) > 1, 3) if r[1] - r[0] > 60]
    out = []
    for y0, y1 in rows:
        cols = [c for c in runs(solid[y0:y1].sum(0) > 1, 6) if c[1] - c[0] > 20]
        for x0, x1 in cols:
            ys = np.flatnonzero(solid[y0:y1, x0:x1].sum(1) > 0)
            out.append((x0, y0 + ys[0], x1, y0 + ys[-1] + 1))
    if len(out) != n: print('!! found', len(out), 'instead of', n, out)
    return out

def cut(path, names, suffix=''):
    im = Image.open(path)
    f, a, back = key(im)
    f = grow(f, a)
    for name, (x0, y0, x1, y1) in zip(names, pieces(a, len(names))):
        m = 2
        x0, y0, x1 = max(0, x0 - m), max(0, y0 - m), min(a.shape[1], x1 + m)
        # Flat at the bottom: the last row that's really full.
        full = a[y0:y1, x0:x1].sum(1)
        while y1 - y0 > 20 and full[y1 - y0 - 1] < full[y1 - y0 - 6] * 0.9: y1 -= 1
        o = np.concatenate([f[y0:y1, x0:x1], a[y0:y1, x0:x1, None] * 255], -1)
        Image.fromarray(np.clip(o + 0.5, 0, 255).astype(np.uint8), 'RGBA').save(f'{HERE}/out/{name}{suffix}.png')
        print(name, (x1 - x0, y1 - y0))

if __name__ == '__main__':
    s = ''
    v = sys.argv[1:]
    if v[0] == '-n': s = '-night'; v = v[1:]
    if v[0] == '-s': s = v[1]; v = v[2:]
    cut(v[0], v[1:], s)
