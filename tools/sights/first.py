"""The first five."""
from kit import *

def paris():
    k = .62
    s = Sight('paris', 'Eiffel Tower', 48.857, 2.342, 22, 205, glow='#ffb65c')
    O = [(0, 62.4), (12, 55.6), (24, 49.6), (36, 44.2), (48, 39.4), (57, 36.2), (75, 29.5), (95, 23.6), (115, 19.2), (135, 15.6), (155, 12.8), (175, 10.7), (200, 8.6), (230, 6.6), (276, 4.7)]
    I = [(0, 37.4), (12, 33.6), (24, 30), (36, 26.6), (48, 23.4), (57, 21), (75, 16), (95, 11.6), (115, 8.2), (135, 5.2), (155, 2.6), (175, 0)]
    def at(t, h):
        for (a, x), (b, y) in zip(t, t[1:]):
            if a <= h <= b: return x + (y - x) * (h - a) / (b - a)
        return t[-1][1]
    dark, body, lite = '#7b5d48', '#97765c', '#ab886b'
    trees(s, -210, 210, -8, 13, '#7d9c78', 3, .10); roofs(s, -205, -62, 5, '#c7ccd4', '#8d98aa', 5); roofs(s, 66, 150, 4, '#c7ccd4', '#8d98aa', 8)
    for q in (-1, 1):
        # A leg: thin iron that the sky shines through, and what holds it together.
        for lo, hi in ((0, 57), (57, 115), (115, 175)):
            hs = [h for h, _ in O if lo <= h <= hi]
            leg = [(q * at(O, h) * k, h * k) for h in hs] + [(q * at(I, h) * k, h * k) for h in reversed(hs)]
            s.fill(lite if q < 0 else body, poly(*leg), 1.75)
            steps = {0: 7, 57: 7, 115: 6}[lo]
            for i in range(steps):
                a = lo + (hi - lo) * i / steps; b = lo + (hi - lo) * (i + 1) / steps
                # Holes: what's left between the crosses.
                xa, xb, ya, yb = at(O, a), at(I, a), at(O, b), at(I, b)
                m = ((xa + xb + ya + yb) / 4, (a + b) / 2)
                e = .13
                def tri(p1, p2):
                    c = ((p1[0] + p2[0] + m[0]) / 3, (p1[1] + p2[1] + m[1]) / 3)
                    return poly(*[(q * (p[0] + (c[0] - p[0]) * e * 2.1) * k, (p[1] + (c[1] - p[1]) * e * 2.1) * k) for p in (p1, p2, m)])
                s.parts.append(('h', '#000000', 0, 0, tri((xa, a), (xb, a)) + tri((ya, b), (yb, b)) + tri((xa, a), (ya, b)) + tri((xb, a), (yb, b))))
    # The one column above where they meet.
    hs = [175, 200, 230, 276]
    s.fill(body, both(*[(at(O, h) * k, h * k) for h in hs]), 2.1)
    for a, b in zip(range(176, 270, 8), range(184, 278, 8)):
        x, y = at(O, a) - 1.5, at(O, b) - 1.5
        if y > 2.2: s.parts.append(('h', '#000000', 0, 0, poly((-x * k, (a + 1) * k), (x * k, (a + 1) * k), (0, (a + 3.6) * k)) + poly((-y * k, (b - 1) * k), (y * k, (b - 1) * k), (0, (b - 3.6) * k))))
    # The arch under the first floor.
    s.draw(dark, 2.0, arc(0, 15 * k, 34.6 * k, 33 * k, 180, 0), 1.6)
    s.draw(body, .8, arc(0, 15 * k, 31.2 * k, 29.4 * k, 180, 0), 1.6)
    # Three floors.
    s.fill(dark, both((36, 55 * k), (38.6 * k, 57 * k), (38.6 * k, 63 * k), (36.6 * k, 64 * k)).replace(pt(36, 55 * k), pt(37 * k, 55 * k)).replace(pt(-36, 55 * k), pt(-37 * k, 55 * k)), 1.5)
    s.fill(lite, mid(76 * k, 60.4 * k, 1.5 * k), 2)
    s.fill(dark, both((20 * k, 112.5 * k), (22 * k, 115 * k), (22 * k, 121 * k), (20.4 * k, 122 * k)), 1.6)
    s.fill(lite, mid(43 * k, 118 * k, 1.5 * k), 2)
    s.fill(dark, both((5 * k, 271 * k), (9 * k, 275 * k), (9 * k, 280 * k), (6.4 * k, 281.5 * k), (6.4 * k, 288 * k), (4.6 * k, 290 * k), (3.6 * k, 296 * k), (1.5 * k, 299 * k), (1.1 * k, 312 * k), (.55 * k, 330 * k)), 1.7)
    # Stone feet.
    for q in (-1, 1): s.fill('#b9a894', rect(min(q * 36.6, q * 63.4) * k, -1.5, 26.8 * k, 4.6), .8)
    trees(s, -240, 240, -16, 11, '#6b8b69', 9, .06)
    s.lights = [(0, 303 * k, 1.6)]
    r = random.Random(20); s.sparks = []
    while len(s.sparks) < 220:
        h = 330 * r.random() ** 1.25 * .84; q = r.choice((-1, 1)); a, b = at(O, h), at(I, h) if h < 175 else 0
        s.sparks.append((q * (b + (a - b) * r.random()) * k, h * k))
    return s

def seoul():
    s = Sight('seoul', 'N Seoul Tower', 37.553, 126.995, 21, 205, glow='#4aa8ff')
    # Namsan, with trees on its back.
    hill = [(-330, -58), (-280, -42), (-232, -22), (-190, -6), (-160, 5), (-128, 13), (-100, 25), (-74, 37), (-50, 47), (-28, 54), (-8, 57.5), (10, 58), (26, 55), (44, 48), (64, 41), (84, 36), (104, 28), (128, 16), (156, 7), (190, -6), (230, -22), (280, -44), (330, -60)]
    r = random.Random(4)
    s.fill('#5d8a72', smooth(bumpy(hill, 3.2, 3.6, r)) + f'L{pt(330, -72)}L{pt(-330, -72)}Z', .12)
    front = [(-330, -64), (-250, -44), (-190, -20), (-150, -6), (-110, 2), (-70, 14), (-30, 22), (10, 20), (50, 12), (96, 8), (140, -4), (190, -20), (260, -46), (330, -64)]
    s.fill('#4c7862', smooth(bumpy(front, 3.6, 4.4, r)) + f'L{pt(330, -72)}L{pt(-330, -72)}Z', .08)
    g = 56
    # The houses at its foot, and the plaza.
    s.fill('#c9cdd2', rect(-17, g - 2, 34, 6.5), .5); s.fill('#b3bac2', rect(-13, g + 4.5, 26, 3.2), .5); s.window(grid(-15, g + .4, 11, 1, 1.7, 2.2, 2.8, 3), day=.3)
    # The shaft.
    s.fill('#dfe3e7', both((4.3, g + 6), (3.7, g + 24), (3.5, g + 44), (4.4, g + 50)), 1)
    s.fill('#b9c1ca', poly((1.0, g + 6), (4.3, g + 6), (3.7, g + 24), (3.5, g + 44), (4.4, g + 50), (1.0, g + 50)), .72)
    s.draw('#9aa4b0', .5, ''.join(line((-3.6, g + y), (3.6, g + y)) for y in (14, 22, 30, 38)), .5)
    # The round floors.
    s.fill('#cfd5db', both((4.2, g + 48.5), (10.6, g + 55), (10.6, g + 57.4)), 1)
    s.fill('#eef1f4', both((10.6, g + 57.4), (10.9, g + 58), (10.9, g + 69.5), (10.2, g + 70.4)), .9)
    s.fill('#c4ccd4', poly((4.2, g + 57.4), (10.6, g + 57.4), (10.9, g + 58), (10.9, g + 69.5), (10.2, g + 70.4), (4.2, g + 70.4)), .8)
    for y in (59.2, 63.0, 66.8): s.window(rect(-10.6, g + y, 21.2, 2.1), '#ffe9bd', .62)
    s.fill('#dce1e6', both((8.4, g + 70.4), (8.4, g + 73.6), (7.0, g + 74.4)), .9); s.window(rect(-8.1, g + 71.4, 16.2, 1.3), '#ffe9bd', .5)
    s.fill('#b4bdc7', both((4.4, g + 74.4), (4.4, g + 78.6), (3.2, g + 79.4)), .9)
    # The mast, red and white.
    red, white = '#d8584a', '#eceff2'
    seg = [(79.4, 88, 2.5, 2.3, white), (88, 97, 2.9, 2.7, red), (97, 104, 2.0, 1.9, white), (104, 113, 1.8, 1.6, red), (113, 121, 1.4, 1.3, white), (121, 130, 1.1, .9, red), (130, 138, .8, .6, white), (138, 149, .5, .25, red)]
    for a, b, x, y, c in seg: s.fill(c, both((x, g + a), (y, g + b)), .8)
    s.draw('#8d97a3', .45, ''.join(line((-x, g + a), (y, g + b)) + line((x, g + a), (-y, g + b)) for a, b, x, y, _ in seg[:5]), .3)
    s.fill('#c9d0d7', mid(6.6, g + 90.4, 1.2) + mid(6.2, g + 94.2, 1.2) + mid(4.6, g + 107, 1), .8)
    # In the dark the shaft and the rim are in the color of the air.
    s.light(both((4.1, g + 8), (3.6, g + 24), (3.4, g + 44), (4.2, g + 49)), 'lamp')
    s.light(mid(21.8, g + 57.0, 1.3) + mid(21.8, g + 69.6, 1.0), 'lamp')
    s.light(both((4.2, g + 49), (10.6, g + 55), (10.6, g + 57)), 'lamp', much=.62); s.light(mid(21.6, g + 58.3, 11.3), 'lamp', much=.30)
    s.light(both((8.4, g + 70.6), (8.4, g + 73.6), (4.4, g + 74.4), (4.4, g + 78.6), (2.5, g + 79.4), (1.9, g + 104), (.8, g + 130), (.3, g + 149)), 'lamp', much=.5)
    s.light(rect(-17, g - 1, 34, 5.4) + rect(-13, g + 4.5, 26, 3.2), 'lamp', much=.22)
    s.lights = [(0, g + 149, 1.5), (0, g + 121, 1.1)]
    return s

def london():
    k = 2.08
    s = Sight('london', 'Big Ben', 51.507, -.118, 28, 200, glow='#ffce7a')
    stone, shade, roof, roofd, gold = '#c9ab79', '#a88a5d', '#5e6672', '#474e5a', '#e3bd66'
    # Westminster next to it, with its many small towers.
    s.fill('#b89c70', poly((-88, -60), (-88, 40), (-14, 40), (-14, -60)), .55)
    s.fill('#6b7079', poly((-88, 40), (-84, 50), (-18, 50), (-14, 40)), .3)
    for i in range(9):
        x = -86 + i * 8.6
        s.fill('#a88c62', rect(x - 1.1, 0, 2.2, 46) + poly((x - 1.4, 46), (x + 1.4, 46), (x, 54)), .5)
    s.window(grid(-83.6, 6, 8, 3, 3.6, 7, 8.6, 11.4), day=.34)
    H = lambda *p: [(x * k, y * k) for x, y in p]
    # The shaft.
    s.fill(stone, mid(12.4 * k, 0, 47 * k), .85)
    s.fill(shade, rect(1.8 * k, 0, 4.4 * k, 47 * k), .62)
    for x in (-6.2, 5.0): s.fill('#d9bd8c' if x < 0 else '#94784f', rect(x * k, 0, 1.2 * k, 48 * k), .8 if x < 0 else .55)
    s.draw('#8d7149', .7, ''.join(line((x * k, 2), (x * k, 46 * k)) for x in (-3.6, -1.8, 0, 1.8, 3.6)), .4)
    s.window(''.join(rect((x - .42) * k, y * k, .84 * k, 3.4 * k) for y in (4, 10, 16, 22, 28, 34, 40) for x in (-2.7, -.9, .9, 2.7)), '#ffdf9f', .4)
    s.draw('#dcc190', .8, ''.join(line((-6.2 * k, y * k), (6.2 * k, y * k)) for y in (9, 15, 21, 27, 33, 39, 45)), .6)
    # Where the clock is.
    s.fill(stone, both(*H((6.4, 46.4), (7.3, 48), (7.3, 61.4), (7.9, 62.4))), 1)
    s.fill(shade, poly(*H((3.9, 48), (7.3, 48), (7.3, 61.4), (3.9, 61.4))), .75)
    s.fill(gold, mid(9.2 * k, 50.4 * k, 9.2 * k), 1); s.fill('#3b3f4a', mid(8.5 * k, 50.75 * k, 8.5 * k), .4)
    s.fill('#f4efe0', oval(0, 55 * k, 3.75 * k), 1); s.light(oval(0, 55 * k, 3.75 * k), '#fff3cf')
    s.draw('#3a3428', .75, oval(0, 55 * k, 3.6 * k) + oval(0, 55 * k, 2.6 * k), .1)
    s.draw('#3a3428', .8, ''.join(line((math.sin(i * math.pi / 6) * 2.7 * k, 55 * k + math.cos(i * math.pi / 6) * 2.7 * k), (math.sin(i * math.pi / 6) * 3.5 * k, 55 * k + math.cos(i * math.pi / 6) * 3.5 * k)) for i in range(12)), .1)
    s.clock = (0, 55 * k, 3.4 * k)
    # The bells.
    s.fill(stone, mid(13.4 * k, 62.4 * k, 6.6 * k), .95); s.fill(shade, rect(2 * k, 62.4 * k, 4.7 * k, 6.6 * k), .7)
    s.window(''.join(rect((x - .5) * k, 63.4 * k, 1.0 * k, 4 * k) + oval(x * k, 67.4 * k, .5 * k) for x in (-5, -3.33, -1.67, 0, 1.67, 3.33, 5)), '#ffcf80', .6)
    s.fill('#dcc190', both(*H((6.8, 69), (8.0, 70), (8.0, 70.9), (7.2, 71.2))), 1)
    for x in (-7.3, 7.3): s.fill(gold, poly(*H((x - .6, 71), (x + .6, 71), (x, 76.6))), 1)
    # The roof, the lantern and the spire.
    s.fill(roof, both(*H((7, 71.2), (5.2, 75.4), (3.9, 79.4), (3.1, 82.6))), .5); s.fill(roofd, poly(*H((1.6, 71.2), (7, 71.2), (5.2, 75.4), (3.9, 79.4), (3.1, 82.6), (.8, 82.6))), .35)
    s.fill(gold, ''.join(poly(*H((x - .7, 73), (x + .7, 73), (x, 75.4))) for x in (-3.6, 0, 3.6)) + ''.join(poly(*H((x - .5, 77), (x + .5, 77), (x, 78.9))) for x in (-1.8, 1.8)), .9)
    s.fill(gold, mid(7 * k, 82.4 * k, .9 * k), 1); s.fill(stone, mid(5.6 * k, 83.3 * k, 3.6 * k), 1)
    s.window(''.join(rect((x - .45) * k, 83.8 * k, .9 * k, 2.6 * k) for x in (-1.9, -.65, .65, 1.9)), '#d9ffd6', .6)
    s.fill(gold, mid(7 * k, 86.9 * k, .8 * k), 1)
    s.fill(roof, both(*H((3.1, 87.7), (1.5, 91), (.5, 94.4))), .5); s.fill(roofd, poly(*H((.5, 87.7), (3.1, 87.7), (1.5, 91), (.5, 94.4), (0, 94.4))), .35)
    s.fill(gold, both(*H((.28, 94), (.22, 97.6))) + oval(0, 95.4 * k, .7 * k), 1)
    s.lights = []
    return s

def tokyo():
    k = .612
    s = Sight('tokyo', 'Tokyo Tower', 35.676, 139.70, 26, 204, glow='#ff8a3c')
    # Fuji, far behind.
    f = lambda x, y: (-86 + x, y)
    s.fill('#7d96bb', smooth([f(-190, -62), f(-140, -34), f(-104, -14), f(-74, 6), f(-46, 30), f(-24, 53), f(-13, 65), f(-6, 66.4), f(3, 65), f(10, 66.6), f(17, 64), f(30, 50), f(54, 29), f(84, 8), f(112, -14), f(150, -36), f(204, -62)]) + f'L{pt(118, -72)}L{pt(-276, -72)}Z', -1)
    s.fill('#ffffff', smooth([f(-28.6, 48), f(-24, 53), f(-13, 65), f(-6, 66.4), f(3, 65), f(10, 66.6), f(17, 64), f(30.4, 49.6)]) + 'L' + 'L'.join(pt(*f(x, y)) for x, y in ((24, 47), (18, 52), (12, 44), (6, 50), (0, 42), (-6, 50), (-12, 44), (-18, 50), (-24, 45))) + 'Z', -1)
    O = [(0, 44), (14, 38.2), (30, 32.6), (50, 27), (72, 22), (96, 17.6), (120, 14.2), (146, 11.6), (157, 8.6), (180, 7.2), (205, 5.8), (230, 4.7), (246, 4.1)]
    I = [(0, 33), (14, 28.6), (30, 24), (50, 18.6), (72, 13.4), (96, 8.6), (120, 5.0), (146, 2.2)]
    def at(t, h):
        for (a, x), (b, y) in zip(t, t[1:]):
            if a <= h <= b: return x + (y - x) * (h - a) / (b - a)
        return t[-1][1]
    red, redd, white, whited = '#e9573a', '#c9432c', '#f3f1ee', '#cfd2d6'
    band = lambda h: (white, whited) if 58 <= h < 80 or 186 <= h < 208 else (red, redd)
    for q in (-1, 1):
        cuts = [0, 12, 24, 36, 47, 58, 69, 80, 91, 102, 113, 124, 135, 146]
        for a, b in zip(cuts, cuts[1:]):
            c = band(a)[0 if q < 0 else 1]
            s.fill(c, poly((q * at(O, a) * k, a * k), (q * at(I, a) * k, a * k), (q * at(I, b) * k, b * k), (q * at(O, b) * k, b * k)), .95)
            xa, xb, ya, yb = at(O, a), at(I, a), at(O, b), at(I, b); m = ((xa + xb + ya + yb) / 4, (a + b) / 2)
            def tri(p1, p2, e=.3):
                c_ = ((p1[0] + p2[0] + m[0]) / 3, (p1[1] + p2[1] + m[1]) / 3)
                return poly(*[(q * (p[0] + (c_[0] - p[0]) * e) * k, (p[1] + (c_[1] - p[1]) * e) * k) for p in (p1, p2, m)])
            s.parts.append(('h', '#000000', 0, 0, tri((xa, a), (xb, a)) + tri((ya, b), (yb, b)) + tri((xa, a), (ya, b)) + tri((xb, a), (yb, b))))
    # What ties the legs together.
    for h in (36, 58, 80, 102, 124): s.fill(band(h)[0], rect(-at(I, h) * k, h * k, 2 * at(I, h) * k, 2.2 * k), .9)
    s.draw(red, 1.3, arc(0, 14 * k, 28.7 * k, 21.5 * k, 180, 0), .9)
    town(s, -330, -34, 9, 24, '#8d9bb0', 21); town(s, 34, 150, 8, 22, '#8d9bb0', 22)
    # The building between its feet.
    s.fill('#d9dce0', rect(-26 * k, -4, 52 * k, 17 * k + 4), .6); s.window(grid(-24.4 * k, 2.2, 13, 3, 1.6, 1.5, 2.38, 3), day=.35)
    # The two decks.
    s.fill(white, both((12 * k, 144 * k), (15.4 * k, 147 * k), (15.4 * k, 158 * k), (13.6 * k, 160 * k)), 1); s.fill(whited, poly((5 * k, 144 * k), (12 * k, 144 * k), (15.4 * k, 147 * k), (15.4 * k, 158 * k), (13.6 * k, 160 * k), (5 * k, 160 * k)), .85)
    s.window(rect(-15 * k, 148.6 * k, 30 * k, 3 * k) + rect(-15 * k, 153.8 * k, 30 * k, 3 * k), '#fff0cc', .6)
    cuts = [160, 173, 186, 197, 208, 220, 233, 246]
    for a, b in zip(cuts, cuts[1:]):
        c, d = band(a); s.fill(c, both((at(O, a) * k, a * k), (at(O, b) * k, b * k)), .95); s.fill(d, poly((.2 * at(O, a) * k, a * k), (at(O, a) * k, a * k), (at(O, b) * k, b * k), (.2 * at(O, b) * k, b * k)), .8)
        x, y = at(O, a) - 1.7, at(O, b) - 1.7
        s.parts.append(('h', '#000000', 0, 0, poly((-x * k, (a + 1.4) * k), (x * k, (a + 1.4) * k), (0, (a + 5.4) * k)) + poly((-y * k, (b - 1.4) * k), (y * k, (b - 1.4) * k), (0, (b - 5.4) * k))))
    s.fill(white, both((4.4 * k, 244 * k), (6 * k, 246.4 * k), (6 * k, 251.6 * k), (4.8 * k, 253 * k)), 1); s.window(rect(-5.7 * k, 247.8 * k, 11.4 * k, 2.4 * k), '#fff0cc', .6)
    for a, b, x, y, c in ((253, 266, 2.9, 2.7, red), (266, 281, 2.4, 2.2, white), (281, 298, 1.9, 1.6, red), (298, 314, 1.3, 1, white), (314, 333, .8, .4, red)): s.fill(c, both((x * k, a * k), (y * k, b * k)), .9)
    s.lights = [(0, 333 * k, 1.4), (0, 253 * k, 1)]
    return s

def newyork():
    s = Sight('newyork', 'Statue of Liberty', 40.722, -73.95, 28, 189, glow='#cfe6d8')
    r = random.Random(12)
    # Manhattan, over the water.
    def tower(x, w, h, top=0, lit=-1, color='#7f93ad', seed=1):
        d = rect(x, -60, w, h + 60)
        s.fill(color, d + (poly((x + w * .2, h), (x + w * .8, h), (x + w / 2, h + top)) if top else ''), lit)
        s.window(grid(x + 1.6, 6, max(1, int((w - 2) / 2.7)), int(h / 4.2), 1.2, 1.7, 2.7, 4.2, skip=5, seed=seed), day=.0)
    x = -178
    while x < -20:
        w = r.uniform(9, 17); h = 26 + 26 * math.exp(-((x + 100) / 52) ** 2) * r.uniform(.6, 1.5) + r.uniform(0, 14)
        tower(x, w, h, seed=int(x)); x += w + r.uniform(-1.5, 2)
    # One World Trade Center, the Empire State and the Chrysler Building.
    e = -72
    s.fill('#74879f', poly((e - 13, -60), (e + 13, -60), (e + 13, 34), (e + 10, 34), (e + 10, 56), (e + 7.6, 56), (e + 7.6, 92), (e + 5.6, 92), (e + 5.6, 99), (e + 3, 99), (e + 3, 105), (e + 1.6, 108), (e + .9, 112), (e + .5, 126), (e - .5, 126), (e - .9, 112), (e - 1.6, 108), (e - 3, 105), (e - 3, 99), (e - 5.6, 99), (e - 5.6, 92), (e - 7.6, 92), (e - 7.6, 56), (e - 10, 56), (e - 10, 34), (e - 13, 34)), -1)
    s.window(grid(e - 6.4, 38, 5, 13, 1.1, 1.9, 2.95, 4.1, skip=3, seed=3) + grid(e - 11, 6, 8, 7, 1.1, 1.9, 2.95, 4.1, skip=4, seed=5), day=0)
    s.light(poly((e - 5.6, 92), (e + 5.6, 92), (e + 5.6, 99), (e + 3, 99), (e + 3, 105), (e - 3, 105), (e - 3, 99), (e - 5.6, 99)), '#ffe9c4')
    h = -122
    s.fill('#8597b0', poly((h - 9, -60), (h + 9, -60), (h + 9, 48), (h + 6.4, 48), (h + 6.4, 66), (h + 4.4, 75), (h + 2.4, 82), (h + .5, 86), (h, 98), (h - .5, 86), (h - 2.4, 82), (h - 4.4, 75), (h - 6.4, 66), (h - 6.4, 48), (h - 9, 48)), -1)
    s.window(grid(h - 5.4, 8, 4, 13, 1.1, 1.9, 3, 4.1, skip=4, seed=8), day=0)
    s.light(''.join(poly((h - a, y), (h + a, y), (h, y + 3.4)) for a, y in ((4.6, 68), (3.6, 73), (2.4, 78))), '#fff1d0')
    # The island, the fort and the pedestal.
    s.fill('#6f8f74', smooth([(-64, -10), (-44, -1), (0, 2), (44, -1), (64, -10)]) + f'L{pt(64, -60)}L{pt(-64, -60)}Z', .15)
    st, sd = '#cdbb9b', '#a9977a'
    s.fill('#b7a587', poly((-40, 0), (-34, 14), (-18, 14), (-13, 20), (13, 20), (18, 14), (34, 14), (40, 0)), .6); s.fill('#998769', poly((6, 0), (40, 0), (34, 14), (18, 14), (13, 20), (6, 20)), .45)
    s.fill(st, both((16.5, 20), (14.6, 27), (14.6, 30), (12.6, 31), (11.4, 58), (13.4, 60), (13.4, 63.6), (11.6, 65), (11.2, 71), (12.6, 72.4), (12.6, 76)), .9)
    s.fill(sd, poly((4, 20), (16.5, 20), (14.6, 27), (14.6, 30), (12.6, 31), (11.4, 58), (13.4, 60), (13.4, 63.6), (11.6, 65), (11.2, 71), (12.6, 72.4), (12.6, 76), (4, 76)), .66)
    s.window(''.join(rect(x - 1.1, 38, 2.2, 15) for x in (-6.4, -2.1, 2.1, 6.4)), '#ffdf9f', .5)
    # She herself.
    g, gl, gd = '#7fb3a0', '#9fcdb9', '#5b9383'
    b = 76
    body = [(-11.6, 0), (-11.9, 10), (-11.2, 22), (-10.2, 34), (-9.4, 44), (-9.2, 52), (-9.8, 58), (-11.2, 63), (-12.8, 70), (-14.6, 78), (-16.3, 86), (-17.4, 92.5),
            (-13.9, 93.6), (-12.2, 87), (-10, 80), (-7.4, 73), (-4.6, 69.4), (-2.6, 68.6), (2.6, 68.6), (5.4, 67.4), (9.2, 64.4), (12, 58.6), (13.6, 51), (13.6, 44), (15, 36), (14.4, 27), (12.8, 18), (12.4, 8), (12.8, 0)]
    s.fill(g, smooth([(x, y + b) for x, y in body], True, .8), 1)
    s.fill(gd, smooth([(x, y + b) for x, y in ((4.6, 0), (4.0, 14), (3.2, 28), (2.6, 42), (3.6, 54), (4.2, 64), (5.4, 67.2), (9.2, 64.2), (12, 58.4), (13.6, 51), (13.6, 44), (15, 36), (14.4, 27), (12.8, 18), (12.4, 8), (12.8, 0))], True, .8), .68)
    s.fill(gl, smooth([(x, y + b) for x, y in ((-11.4, 1), (-11.6, 12), (-10.6, 26), (-9.2, 44), (-9.0, 53), (-10.8, 62), (-14.2, 78), (-16.6, 90), (-14.9, 91), (-11.4, 80), (-7.4, 69), (-6.4, 56), (-6.8, 42), (-7.8, 24), (-8, 8), (-7.6, 1))], True, .8), 1)
    s.draw('#4c8073', .8, ''.join(smooth([(x, y + b) for x, y in q]) for q in (
        [(-5, 2), (-4.6, 18), (-5.4, 36), (-4.6, 50)], [(-1.2, 2), (-.6, 20), (-2.2, 38), (-1.6, 48)], [(2.4, 1), (3, 16), (1.4, 32), (1.6, 44)], [(7.4, 1), (7.8, 16), (6.8, 30), (7.6, 40)],
        [(-8.6, 52), (-3, 46), (4, 43), (12, 44)], [(-7, 62), (-2, 55), (5, 50), (12.6, 50)], [(-4, 67), (0, 61), (5, 57), (11, 56)])), .3)
    # The tablet.
    s.fill(gl, poly((9.6, 44 + b), (17.6, 47.4 + b), (15.0, 65.4 + b), (7.6, 62 + b)), .95); s.fill(gd, poly((17.6, 47.4 + b), (18.9, 46.8 + b), (16.2, 64.8 + b), (15.0, 65.4 + b)), .6)
    s.fill(g, smooth([(8, 50 + b), (12, 48.4 + b), (15.4, 50 + b), (15, 53 + b), (11, 53.4 + b)], True), .9)
    # Her head, and the crown.
    s.fill(g, rect(-2.5, 66 + b, 5, 5), .9); s.fill(g, oval(0, 74.6 + b, 4.5, 5.6), 1); s.fill(gd, arc(0, 74.6 + b, 4.5, 5.6, 77, -77, True), .68)
    s.fill(gd, smooth([(-4.4, 76 + b), (-5.4, 72 + b), (-4.6, 68.6 + b), (-3.2, 69 + b), (-3.9, 73 + b)], True) + smooth([(4.4, 76 + b), (5.4, 72 + b), (4.6, 68.6 + b), (3.2, 69 + b), (3.9, 73 + b)], True), .6)
    s.fill(gl, both((5.3, 77.0 + b), (5.6, 79.2 + b), (4.3, 80.6 + b)), 1)
    for i in range(7):
        a = math.radians(-66 + i * 22); c, q = (math.sin(a), math.cos(a)); o = (0, 77.6 + b)
        s.fill(gl, poly((o[0] + c * 4.4 - q * .62, o[1] + q * 4.4 + c * .62), (o[0] + c * 4.4 + q * .62, o[1] + q * 4.4 - c * .62), (o[0] + c * 12.4, o[1] + q * 12.4)), 1)
    # The torch.
    t = -15.7
    s.fill(g, oval(t, 93.4 + b, 2.3), 1)
    s.fill(gl, move(both((1.0, 91), (1.2, 97.5), (3.6, 99.6), (3.6, 101.2), (2.2, 101.8)), t, b), 1)
    s.fill('#e8b64c', move(smooth([(0, 101.6), (2.5, 103.6), (2.4, 106.4), (.8, 109), (.3, 112.4), (-1.5, 109.6), (-2.5, 106.4), (-2.4, 103.6)], True), t, b), 1)
    s.light(move(smooth([(0, 101.6), (2.5, 103.6), (2.4, 106.4), (.8, 109), (.3, 112.4), (-1.5, 109.6), (-2.5, 106.4), (-2.4, 103.6)], True), t, b), '#ffd675')
    s.flame = (t, 105.5 + b, 9)
    s.lights = []
    return s

ALL = [seoul, newyork, paris, london, tokyo]
