"""The rest of Europe."""
from kit import *

def water(s, y=4, color='#8fb8cc', a=-330, b=260, lit=.06):
    s.fill(color, smooth([(a, -60), (a + 50, y - 5), (a + 170, y), (0, y), (130, y - 1), (200, y - 14), (b, -60)]) + f'L{pt(b, -72)}L{pt(a, -72)}Z', lit)

def flat(s, y=0, color='#a9b7a6', lit=.12): s.fill(color, smooth([(-330, -60), (-280, y - 5), (-160, y), (0, y), (130, y - 1), (200, y - 14), (260, -60)]) + f'L{pt(260, -72)}L{pt(-330, -72)}Z', lit)

def lisbon():
    s = Sight('lisbon', 'Belém Tower', 38.722, -9.14, 24, 150, glow='#ffd49a')
    r = '#c96a58'; land(s, [(-330, -60), (-300, 14), (-262, 30), (-220, 24), (-170, 8), (-120, -10), (-80, -60)], '#93b19b', -.35, 2, 5)
    # The red bridge far behind.
    for x in (-238, -128): s.draw(r, 2.2, line((x - 3.4, -20), (x - 2.4, 92)) + line((x + 3.4, -20), (x + 2.4, 92)) + ''.join(line((x - 3, y), (x + 3, y)) for y in (30, 50, 70, 90)), -.1)
    c = curve(-238, 92, -128, 92, 36); s.draw(r, 1.1, line_(c) + line((-238, 92), (-330, 34)) + line((-128, 92), (-20, 34)), -.1); s.draw(r, 2.4, line((-330, 28), (-10, 28)), -.1); s.draw(r, .5, ''.join(line((x, 28), (x, at_(c, x))) for x in range(-230, -130, 8)), -.1)
    a, b, w, d = '#e6d8bb', '#bfae8c', '#f3ead6', '#7d6d57'
    # The low part that stands out into the river, then the tower.
    s.fill(a, poly((-86, 0), (-86, 30), (20, 30), (20, 0)), .9); s.fill(d, ''.join(gate(-76 + i * 13, 10, 5, 9) for i in range(7)), .2); s.window(''.join(gate(-76 + i * 13, 10, 3.4, 8) for i in range(7)), day=0); s.fill(w, mid(110, 29, 3, -33), 1)
    s.fill(w, ''.join(f'M{pt(-86 + i * 9.6, 32)}L{pt(-86 + i * 9.6, 38)}L{pt(-83 + i * 9.6, 41)}L{pt(-80 + i * 9.6, 38)}L{pt(-80 + i * 9.6, 32)}Z' for i in range(11)), 1)
    s.fill(a, rect(-14, 0, 62, 108), .96); s.fill(b, rect(24, 0, 24, 108), .7); s.fill(w, rect(-18, 56, 70, 3.4) + rect(-17, 104, 68, 4), 1); s.fill(w, rect(-9, 59, 50, 12) , .95); s.fill(d, ''.join(gate(-3.6 + i * 7.6, 60, 5, 9.6) for i in range(6)), .22); s.window(''.join(gate(-3.6 + i * 7.6, 60, 3.6, 8.8) for i in range(6)), day=0)
    s.fill(w, ''.join(f'M{pt(-17 + i * 9.7, 108)}L{pt(-17 + i * 9.7, 113)}L{pt(-14 + i * 9.7, 116)}L{pt(-11 + i * 9.7, 113)}L{pt(-11 + i * 9.7, 108)}Z' for i in range(7)), 1); s.fill(a, rect(-4, 108, 42, 22), .9); s.fill(b, rect(22, 108, 16, 22), .66); s.fill(w, ''.join(rect(-5 + i * 7.6, 130, 4.4, 5) for i in range(6)), 1)
    for x, y in ((-86, 26), (20, 26), (-15, 100), (49, 100), (-15, 50), (49, 50)): s.fill(a if x < 30 else b, mid(9, y, 13, x), .9); s.fill(w, oval(x, y + 14, 5.4, 6.2) + spire(x, y + 18, 1.6, 6), 1); s.window(rect(x - 1, y + 4, 2, 5), day=.3)
    s.fill(d, ''.join(gate(x, y, 5, 11) for x, y in ((4, 80), (30, 80), (4, 34), (30, 34), (8, 114), (28, 114))), .2); s.window(''.join(gate(x, y, 3.6, 10) for x, y in ((4, 80), (30, 80), (4, 34), (30, 34), (8, 114), (28, 114))), day=0)
    water(s, 5); s.fill('#d8c79f', poly((-104, -4), (-96, 5), (58, 5), (70, -4)), .4)
    return s

def amsterdam():
    s = Sight('amsterdam', 'Canal houses', 52.37, 4.90, 24, 128, glow='#ffc987')
    trees(s, -330, 250, 10, 40, '#86a98a', 3, .1)
    r = random.Random(11); x = -262; cs = ['#8c4f43', '#5a6377', '#b8674f', '#3f5a57', '#a5786a', '#6d4a52', '#c08a62', '#4d5d7a', '#8f5a4a', '#6f7f72', '#a85c4c', '#58505f']; i = 0
    while x < 104:
        w = r.choice((25, 28, 31)); h = r.uniform(78, 98) * (1 if x > -190 else .9); c = cs[i % len(cs)]; m = x + w / 2; k = i % 4
        s.fill(c, rect(x, -30, w, h + 30), .8)
        # Four kinds of gables: with steps, like a bell, like a neck, and pointed.
        if k == 0: s.fill(c, ''.join(rect(m - w / 2 + j * w / 9, h, w - 2 * j * w / 9, 5.4 * (j + 1)) for j in range(4)), .8); top = h + 21.6; s.fill('#efe7da', ''.join(rect(m + q * (w / 2 - j * w / 9) - (0 if q < 0 else w / 9), h + 5.4 * (j + 1) - .1 if j else h + 5.3, w / 9, 1.1) for j in range(4) for q in (-1, 1)), .9)
        elif k == 1: s.fill(c, f'M{pt(x, h)}C{pt(x + w * .12, h + 7)} {pt(x + w * .24, h + 8)} {pt(x + w * .27, h + 17)}C{pt(x + w * .34, h + 25)} {pt(x + w * .66, h + 25)} {pt(x + w * .73, h + 17)}C{pt(x + w * .76, h + 8)} {pt(x + w * .88, h + 7)} {pt(x + w, h)}Z', .8); s.draw('#efe7da', 1.5, f'M{pt(x, h)}C{pt(x + w * .12, h + 7)} {pt(x + w * .24, h + 8)} {pt(x + w * .27, h + 17)}C{pt(x + w * .34, h + 25)} {pt(x + w * .66, h + 25)} {pt(x + w * .73, h + 17)}C{pt(x + w * .76, h + 8)} {pt(x + w * .88, h + 7)} {pt(x + w, h)}', .95); top = h + 22
        elif k == 2: s.fill(c, rect(m - w * .22, h, w * .44, 19), .8); s.fill('#efe7da', f'M{pt(x, h)}L{pt(x + w * .28, h)}L{pt(x + w * .28, h + 13)}C{pt(x + w * .24, h + 5)} {pt(x + w * .1, h + 6)} {pt(x, h)}Z' + f'M{pt(x + w, h)}L{pt(x + w * .72, h)}L{pt(x + w * .72, h + 13)}C{pt(x + w * .76, h + 5)} {pt(x + w * .9, h + 6)} {pt(x + w, h)}Z' + poly((m - w * .28, h + 19), (m + w * .28, h + 19), (m, h + 25)), .95); top = h + 23
        else: s.fill(c, poly((x, h), (x + w, h), (m + 3, h + 18), (m - 3, h + 18)), .8); s.fill('#efe7da', rect(x - .6, h - 1.6, w + 1.2, 2.4) + rect(m - 3.6, h + 17, 7.2, 2), .95); top = h + 18
        s.draw('#39404d', 1, line((m, top - 5), (m, top - 5.1)), .1); n_ = 3 if w > 26 else 2; gap = w / n_; fl = 4
        q = [(x + gap * (j + .5), 22 + f * (h - 26) / fl, gap * .52, (h - 26) / fl * (.72 - f * .06)) for f in range(fl) for j in range(n_)]
        s.fill('#f2ece0', ''.join(rect(a - b / 2 - .9, y - .8, b + 1.8, z + 1.6) for a, y, b, z in q) + rect(m - 2.6, h + 3, 5.2, 7.4), .85); s.window(''.join(rect(a - b / 2, y, b, z) for a, y, b, z in q) + rect(m - 1.8, h + 3.8, 3.6, 5.8), day=.86)
        s.fill('#f2ece0', rect(x + 3, 4, w * .34, 14) + rect(x + w * .5, 6, w * .38, 11), .8); s.fill('#2f5d50', rect(x + 4, 4, w * .34 - 2, 12.6), .4); s.window(rect(x + w * .5 + .9, 7, w * .38 - 1.8, 9), day=.86); x += w + .5; i += 1
    s.fill('#8d7f74', rect(-300, -3, 430, 7), .35)
    # A bridge with lights on its arch.
    s.fill('#a06a58', f'M{pt(-196, -40)}L{pt(-196, 0)}C{pt(-170, 12)} {pt(-128, 12)} {pt(-102, 0)}L{pt(-102, -40)}Z' + f'M{pt(-126, -40)}L{pt(-126, -9)}' + arc(-149, -9, 23, 15, 0, 180, start='L') + f'L{pt(-172, -40)}Z', .5); s.light(bulbs([(-149 + 23 * math.cos(math.radians(a)), -9 + 15 * math.sin(math.radians(a))) for a in range(8, 175, 8)], 5, .8), '#ffe9bd'); s.draw('#39404d', .9, ''.join(line((x, 4), (x, 13)) for x in range(-190, -104, 9)) + line((-196, 10), (-149, 15), (-102, 10)), .1)
    water(s, -6, '#7f9fb0')
    s.fill('#3c4657', smooth([(-40, -8), (-34, -14), (30, -14), (40, -7), (28, -8), (-26, -8)], True, .7), .1); s.fill('#e9ddc6', rect(-26, -8, 44, 6), .5); s.window(''.join(rect(-24 + i * 6, -6.6, 4, 3.4) for i in range(7)), day=.7)
    return s

def brussels():
    s = Sight('brussels', 'Grand-Place', 50.847, 4.352, 21, 196, glow='#ffcd8a')
    a, b, w, d = '#ddd2be', '#b3a68f', '#f0e8d8', '#6d6153'
    # The guild houses, all gold and narrow.
    x = -282; r = random.Random(4)
    for i in range(8):
        wd = r.choice((21, 24, 27)); h = r.uniform(56, 72); m = x + wd / 2; c = ('#d9c6a4', '#cbb794', '#e3d3b4')[i % 3]; s.fill(c, rect(x, -10, wd, h + 10) + f'M{pt(x, h)}C{pt(x + wd * .1, h + 8)} {pt(x + wd * .26, h + 7)} {pt(x + wd * .28, h + 17)}C{pt(m - 3, h + 26)} {pt(m + 3, h + 26)} {pt(x + wd * .72, h + 17)}C{pt(x + wd * .74, h + 7)} {pt(x + wd * .9, h + 8)} {pt(x + wd, h)}Z', .7)
        s.fill('#e0b250', oval(m, h + 24, 2.2) + rect(x, h - 1.4, wd, 2) + rect(x, h * .64, wd, 1.4) + rect(x, h * .34, wd, 1.4), 1.1); s.window(''.join(rect(x + 2.6 + j * (wd - 3) / 3, h * f, (wd - 3) / 3 - 2, h * .2) for f in (.08, .4, .7) for j in range(3)), day=.6); x += wd + .4
    # The town hall. Its tower isn't in the middle.
    for x0, x1 in ((-70, -10), (16, 108)): s.fill(a, rect(x0, 0, x1 - x0, 58), .85); s.fill('#7f8ba0', poly((x0, 58), (x1, 58), (x1, 82), (x0, 82)), .3); s.fill(w, ''.join(rect(x0 + i * 6, 57, 3.6, 5) for i in range(int((x1 - x0) / 6))), 1); s.fill(d, ''.join(gate(x0 + 6 + i * 11, 3, 8, 15) for i in range(int((x1 - x0) / 11))) + ''.join(gate(x0 + 6 + i * 11, y, 6, 14) for y in (22, 40) for i in range(int((x1 - x0) / 11))), .25); s.window(''.join(gate(x0 + 6 + i * 11, y, 4.6, 13) for y in (22, 40) for i in range(int((x1 - x0) / 11))) + ''.join(gate(x0 + 6 + i * 11, 3, 6.4, 14) for i in range(int((x1 - x0) / 11))), day=0); s.fill('#5f6b80', ''.join(poly((x0 + 6 + i * 11 - 2, y), (x0 + 6 + i * 11 + 2, y), (x0 + 6 + i * 11, y + 4)) for y in (64, 72) for i in range(int((x1 - x0) / 11))), .2)
    for x in (-70, 107): s.fill(w, mid(6, 0, 72, x), .95); s.fill(b, spire(x, 72, 3.6, 16), .7)
    s.fill(a, mid(27, 0, 104, 3), .97); s.fill(b, rect(7, 0, 9.5, 104), .7); s.fill(d, ''.join(gate(3 + q, y, 5.4, h) for q in (-5.4, 5.4) for y, h in ((26, 20), (52, 20), (78, 22))) + gate(3, 2, 13, 20), .25); s.window(''.join(gate(3 + q, y, 4, h - 1) for q in (-5.4, 5.4) for y, h in ((26, 20), (52, 20), (78, 22))) + gate(3, 2, 11, 19), day=0); s.fill(w, mid(31, 102, 3, 3), 1)
    for q in (-13, 13): s.fill(w if q < 0 else b, mid(4.4, 104, 20, 3 + q) + spire(3 + q, 124, 3, 14), 1)
    s.fill(a, mid(19, 105, 32, 3), .97); s.fill(b, rect(5.6, 105, 7, 32), .7); s.fill(d, ''.join(gate(3 + q, 109, 5, 25) for q in (-4.4, 4.4)), .2); s.window(''.join(gate(3 + q, 109, 3.8, 24) for q in (-4.4, 4.4)), day=0)
    for q in (-9, 9): s.fill(w, spire(3 + q, 137, 2, 13), 1)
    s.fill(w, spire(3, 137, 8, 46), .97); s.fill(b, poly((4.4, 137), (11, 137), (3, 183)), .7); s.fill(d, ''.join(oval(3, 142 + i * 6.4, 2.1 - i * .32, 2.2) for i in range(5)), .3); s.fill('#e8b84c', rect(2.4, 182, 1.2, 8) + poly((1, 190), (5, 190), (5.4, 194), (2, 195)), 1.3)
    flat(s, 0, '#b9b2a4', .3); return s

def berlin():
    s = Sight('berlin', 'TV Tower', 52.52, 13.405, 30, 206, glow='#ffd8a4'); s.mid = -10
    town(s, -330, 250, 20, 44, '#a7b4c4', 41, lit=-.3, skip=4)
    a, b = '#dfe4ea', '#aeb8c4'; X = 44
    s.fill(a, poly((X - 9, -20), (X + 9, -20), (X + 4.4, 20), (X + 2.8, 122), (X - 2.8, 122), (X - 4.4, 20)), .9); s.fill(b, poly((X + 1.4, -20), (X + 9, -20), (X + 4.4, 20), (X + 2.8, 122), (X + .8, 122)), .6)
    s.fill('#c3ccd6', oval(X, 130, 13.4), 1); s.fill('#8f9cab', f'M{pt(X + 3, 143)}C{pt(X + 11, 140)} {pt(X + 13.6, 134)} {pt(X + 13.4, 130)}C{pt(X + 13, 122)} {pt(X + 8, 117.4)} {pt(X + 2, 116.8)}C{pt(X + 9, 124)} {pt(X + 9, 136)} {pt(X + 3, 143)}Z', .7); s.fill('#eef2f6', oval(X - 4.6, 135, 3.6, 4), 1); s.fill('#3f4d63', mid(26.6, 126.4, 2.2, X) + mid(26, 131, 1.8, X), .1); s.light(mid(26, 126.6, 1.8, X) + mid(25, 131.2, 1.4, X), '#ffe2ad')
    s.fill(a, mid(4.4, 143, 12, X), .9); s.fill('#d8584a', ''.join(mid(2.4, 155 + i * 14, 7, X) for i in range(4)), .8); s.fill('#f2f3f5', ''.join(mid(2.2, 162 + i * 14, 7, X) for i in range(3)), .8); s.beacon(X, 206, 1.3); s.beacon(X, 156, 1.1)
    # The gate, with four horses on it.
    g, gd, w, d = '#dccdaf', '#a99a7e', '#ece0c6', '#6f6452'; G = -108
    s.fill('#c4b596', rect(G - 78, 0, 26, 36) + rect(G + 52, 0, 26, 36), .6); s.fill(d, ''.join(gate(G + q * 65 + j * 8, 3, 5, 24) for q in (-1, 1) for j in (-1, 0, 1)), .25)
    for i in range(6): x = G - 45 + i * 18; s.fill(gd, rect(x - 3.4, 0, 9, 54), .5); s.fill(w, rect(x - 5, 0, 7, 54), .97); s.fill(gd, rect(x - .6, 0, 2.6, 54), .7); s.fill(w, rect(x - 6.4, 52, 10, 3) + rect(x - 6.4, 0, 10, 2.4), 1)
    s.light(''.join(rect(G - 42 + i * 18, 1, 9, 50) for i in range(5)), '#ffcf8a', much=.24)
    s.fill(g, rect(G - 54, 54, 108, 12), .95); s.fill(w, rect(G - 57, 65, 114, 3) + rect(G - 40, 68, 80, 11), 1); s.fill(gd, ''.join(rect(G - 50 + i * 9, 56, 1.6, 8) for i in range(12)), .4); s.fill(w, rect(G - 43, 78, 86, 2.4), 1)
    q = '#6f9c8c'; s.fill(q, ''.join(f'M{pt(G + x - 3, 80.4)}L{pt(G + x - 2.4, 88)}C{pt(G + x - 3, 92)} {pt(G + x - 1, 96)} {pt(G + x, 97)}C{pt(G + x + 1, 96)} {pt(G + x + 3, 92)} {pt(G + x + 2.4, 88)}L{pt(G + x + 3, 80.4)}Z' for x in (-12, -4.2, 4.2, 12)) + rect(G - 2, 88, 4, 16) + oval(G, 105.4, 2.4) + f'M{pt(G - 1, 102)}C{pt(G - 10, 110)} {pt(G - 12, 104)} {pt(G - 9, 94)}Z' + f'M{pt(G + 1, 102)}C{pt(G + 10, 110)} {pt(G + 12, 104)} {pt(G + 9, 94)}Z' + rect(G + 4, 100, 1, 16) + oval(G + 4.5, 116, 3, 3), .8)
    trees(s, -330, G - 80, -6, 26, '#7fa283', 4, .12); trees(s, G + 82, 250, -8, 22, '#7fa283', 5, .12); flat(s, 1, '#b7b3a8', .25); return s

def munich():
    s = Sight('munich', 'Frauenkirche', 48.137, 11.575, 24, 172, glow='#ffc98e')
    s.fill('#8fa6c4', poly((-330, -40), (-316, 40), (-296, 62), (-280, 50), (-258, 84), (-238, 66), (-214, 96), (-190, 72), (-168, 88), (-140, 60), (-112, 78), (-84, 52), (-50, 66), (0, 46), (60, 62), (110, 40), (170, 50), (230, 10), (262, -40)), -.6); s.fill('#eef3f8', ''.join(poly(*p) for p in (((-268, 71), (-258, 84), (-247, 74), (-254, 74), (-259, 69)), ((-226, 82), (-214, 96), (-200, 81), (-208, 83), (-214, 78), (-219, 84)), ((-178, 80), (-168, 88), (-157, 77), (-166, 79)), ((-306, 51), (-296, 62), (-288, 55), (-296, 53)), ((-121, 71), (-112, 78), (-103, 69), (-112, 71)))), -.6)
    town(s, -330, 250, 16, 34, '#d9c3a6', 51, lit=.1, skip=4)
    a, b, w, d = '#c07a5c', '#94573f', '#e7d6bf', '#5c4438'
    # The nave with its huge roof, and the two towers.
    s.fill(a, rect(-128, 0, 88, 40), .8); s.fill('#b8684c', poly((-130, 40), (-40, 40), (-46, 78), (-122, 78)), .55); s.fill('#a05a42', ''.join(rect(-126 + i * 10.6, 41, 1, 36) for i in range(9)), .4); s.fill(d, ''.join(gate(-120 + i * 12.6, 5, 5.4, 29) for i in range(7)), .22); s.window(''.join(gate(-120 + i * 12.6, 5, 4, 28) for i in range(7)), '#ffd08a', 0)
    for x in (-22, 30):
        s.fill(a, mid(32, 0, 118, x), .95); s.fill(b, rect(x + 4, 0, 12, 118), .68); s.fill(w, ''.join(mid(33.4, y, 1.7, x) for y in (24, 47, 70, 93, 116)), 1); s.fill(d, ''.join(gate(x, y, 6, 13) for y in (29, 52, 75)) + ''.join(gate(x + q, 98, 5, 14) for q in (-6, 6)), .22); s.window(''.join(gate(x, y, 4.6, 12) for y in (29, 52, 75)) + ''.join(gate(x + q, 98, 3.6, 13) for q in (-6, 6)), day=0); s.fill('#f3ead6', oval(x, 88, 4.6), 1.1); s.dial(x, 88, 3.9)
        s.fill(a, mid(27, 118, 11, x), .9); s.fill(b, rect(x + 4, 118, 9.5, 11), .66); s.fill('#6fa393', dome(x, 129, 15, 21, 1) , .85); s.fill('#4f7f72', f'M{pt(x + 4, 150)}C{pt(x + 12, 147)} {pt(x + 15, 138)} {pt(x + 15, 128)}L{pt(x + 6, 128)}C{pt(x + 7, 138)} {pt(x + 6, 146)} {pt(x + 1, 150)}Z', .6); s.fill('#6fa393', oval(x, 153, 3.4, 4.6) + rect(x - .6, 156, 1.2, 6), .9); s.fill('#e8b84c', oval(x, 162.6, 1.9) + rect(x - .5, 163, 1, 7), 1.3)
    s.fill(w, rect(-7, 0, 22, 44), .85); s.fill('#b8684c', poly((-8, 44), (16, 44), (4, 60)), .55); s.fill(d, gate(4, 2, 11, 26), .2); s.window(gate(4, 2, 9, 25), day=0)
    trees(s, -300, -130, -8, 20, '#7fa283', 4, .12); flat(s, 0, '#bdb3a2', .3); return s

def cologne():
    s = Sight('cologne', 'Cologne Cathedral', 50.941, 6.958, 19, 190, glow='#ffe0a8')
    town(s, -330, 250, 14, 34, '#b5b9c2', 61, lit=-.2, skip=4)
    # The bridge with its three arches.
    c = '#7f9a94'
    for i in range(3):
        x = -262 + i * 58; s.draw(c, 3, arc(x, 12, 28, 27, 180, 0), .2); s.draw(c, 1.6, arc(x, 12, 28, 20, 180, 0), .2); s.draw(c, .8, ''.join(line((x + q, 12), (x + q, 12 + 27 * math.sqrt(1 - (q / 28) ** 2))) for q in range(-24, 25, 6)), .2); s.fill('#a3998c', mid(6, -30, 44, x + 29), .3)
    s.fill(c, rect(-330, 9, 210, 4.4), .2); s.light(bulbs([(-330, 14.4), (-124, 14.4)], 8, .7), '#ffe9bd')
    a, b, w, d = '#a9a294', '#7d766a', '#c4bdae', '#4f4a44'
    s.fill(b, rect(-104, 0, 74, 54), .7); s.fill('#7f8b98', poly((-106, 54), (-30, 54), (-30, 82), (-98, 82)), .3); s.fill(w, ''.join(rect(-104 + i * 9, 0, 2, 60) + spire(-103 + i * 9, 60, 1.7, 9) for i in range(9)), .8); s.window(''.join(gate(-98 + i * 9, 26, 4, 25) for i in range(8)), '#ffcf8a', .3); s.fill('#8a95a2', spire(-62, 82, 3.4, 34), .4)
    for x in (-15, 27):
        s.fill(a, mid(31, 0, 92, x), .92); s.fill(b, rect(x + 5, 0, 10.5, 92), .66); s.fill(w, ''.join(rect(x + q - 1.1, 0, 2.2, h) + spire(x + q, h, 1.9, 13) for q, h in ((-15, 84), (-5.4, 92), (5.4, 92), (15, 84))), .95); s.fill(d, ''.join(gate(x + q, y, 5.6, h) for q in (-9.8, 0, 9.8) for y, h in ((30, 24), (62, 26))), .22); s.window(''.join(gate(x + q, y, 4.2, h - 1) for q in (-9.8, 0, 9.8) for y, h in ((30, 24), (62, 26))), '#ffd694', 0)
        s.fill(a, mid(20, 92, 22, x), .95); s.fill(b, rect(x + 3.4, 92, 6.6, 22), .66); s.fill(d, gate(x, 94, 7, 19), .22); s.window(gate(x, 94, 5.4, 18), '#ffd694', 0); s.fill(w, ''.join(spire(x + q, 108, 1.9, 17) for q in (-10, 10)), 1)
        s.fill(a, spire(x, 113, 9.4, 68), .97); s.fill(b, poly((x + 2.4, 113), (x + 9.4, 113), (x, 181)), .66); s.fill(d, ''.join(oval(x + q, 119 + j * 9.6, 1.7 - j * .24, 3.2) for j in range(5) for q in ((-3.6 + j * .7, 3.6 - j * .7) if j < 3 else (0,))), .3); s.draw(w, .7, ''.join(line((x - 9.4 * (1 - j / 7), 113 + j * 9.7), (x + 9.4 * (1 - j / 7), 113 + j * 9.7)) for j in range(1, 6)), .9); s.fill(w, oval(x, 181, 2.4, 1.6) + rect(x - .7, 181, 1.4, 8) + rect(x - 2.6, 184.6, 5.2, 1.4), 1)
    s.fill(a, poly((-1, 0), (13, 0), (13, 66), (6, 84), (-1, 66)), .9); s.fill(d, gate(6, 30, 9, 30) + gate(6, 2, 10, 21) + gate(-15, 2, 10, 18) + gate(27, 2, 10, 18), .22); s.window(gate(6, 30, 7.4, 29) + gate(6, 2, 8, 20), '#ffd694', 0)
    water(s, -4, '#8aa9bd', b=-60); flat(s, 0, '#b3afa6', .3) if False else s.fill('#b3afa6', smooth([(-150, -60), (-120, -8), (-40, -1), (60, -1), (140, -4), (200, -16), (260, -60)]) + f'L{pt(260, -72)}L{pt(-150, -72)}Z', .3)
    return s

def vienna():
    s = Sight('vienna', 'Giant Ferris Wheel', 48.208, 16.373, 26, 168, glow='#ffd79c'); s.mid = -6
    town(s, -330, -110, 16, 40, '#cfc3b0', 71, lit=0, skip=4, ends=(60, 40))
    # The cathedral's one tower, far away.
    c, cd = '#b9b2a6', '#8d867a'; x = -206; s.fill('#8a7f74', poly((x + 8, 30), (x + 66, 30), (x + 60, 58), (x + 10, 58)), .1); s.fill('#d6a94e', ''.join(poly((x + 14 + i * 9, 36), (x + 18.4 + i * 9, 44), (x + 14 + i * 9, 52), (x + 9.6 + i * 9, 44)) for i in range(6)), .3); s.fill(c, rect(x + 8, 0, 58, 31) + mid(17, 0, 72, x), .4); s.fill(c, spire(x, 70, 7.6, 58), .4); s.fill(cd, poly((x + 2, 70), (x + 7.6, 70), (x, 128)) + rect(x + 3, 0, 5.5, 72), .25); s.fill(c, ''.join(spire(x + q, 66, 1.8, 18) for q in (-8, 8)), .4)
    r = '#c9584a'; X, Y, R = 0, 88, 74
    for q in (-1, 1): s.draw('#8f9aa8', 3, line((X + q * 34, -10), (X, Y)), .5); s.draw('#8f9aa8', 1, line((X + q * 25, 14), (X + q * 14, 44)), .5)
    s.draw('#8f9aa8', 1.6, line((X - 27, 16), (X + 27, 16)) + line((X - 16, 46), (X + 16, 46)), .5); s.wheel(X, Y, R, 15, '#d5dce4', '#c4463a'); s.fill('#7c8794', oval(X, Y, 5), .7)
    trees(s, -330, 250, -6, 34, '#6f9a76', 9, .14); s.fill('#c9584a', poly((-128, 6), (-84, 6), (-106, 26)), .5); s.fill('#f0e6d2', poly((-118, 6), (-110, 6), (-106, 26)) + poly((-100, 6), (-92, 6), (-106, 26)), .6); s.fill('#e8dcc4', rect(-124, -14, 36, 20), .5); s.light(bulbs([(-128, 6), (-84, 6)], 5, .9), '#ffe9bd'); flat(s, -8, '#9cb78f', .12); return s

def prague():
    s = Sight('prague', 'Charles Bridge', 50.087, 14.415, 21, 168, glow='#ffc27e')
    # The castle on its hill.
    land(s, [(-330, -60), (-300, 26), (-262, 52), (-200, 60), (-140, 58), (-90, 40), (-40, 10), (0, -60)], '#8fae93', -.2, 3, 4)
    c, cd = '#e3d3b2', '#7f8794'; s.fill(c, rect(-286, 56, 176, 24), .3); s.fill('#c2775a', poly((-288, 80), (-108, 80), (-114, 90), (-282, 90)), .2); s.window(grid(-282, 62, 24, 2, 2.4, 4.4, 7.1, 9, skip=2), day=.3)
    s.fill('#8a8f9a', rect(-214, 74, 44, 40) + rect(-218, 74, 8, 56) + rect(-206, 74, 8, 56), .4); s.fill('#6f7683', spire(-214, 130, 4.6, 30) + spire(-202, 130, 4.6, 30), .35); s.fill('#6f7683', poly((-198, 114), (-168, 114), (-172, 130), (-196, 130)), .3); s.fill('#7b8290', mid(13, 74, 66, -175), .4); s.fill('#6f7683', spire(-175, 140, 6.6, 36), .35); s.window(''.join(gate(-196 + i * 6, 86, 3, 20) for i in range(3)), day=.2)
    town(s, -330, -30, 8, 22, '#dcc7a4', 77, lit=.1, skip=4, ends=(60, 50))
    a, b, d = '#b09a78', '#87745a', '#4a4036'
    # The bridge, and those who stand on it.
    s.fill(a, rect(-330, -40, 300, 60) + ''.join(through(-306 + i * 48, -40, 37, 50) for i in range(6)), .7); s.fill(b, ''.join(poly((-287.5 + i * 48, -40), (-276.5 + i * 48, -40), (-279 + i * 48, 14), (-285 + i * 48, 14)) for i in range(6)), .5); s.fill('#c8b28e', rect(-330, 19, 300, 4), .9)
    s.fill('#4f4a44', ''.join(rect(-283.4 + i * 24, 23, 3.4, 3) + poly((-283.6 + i * 24, 26), (-279.8 + i * 24, 26), (-280.6 + i * 24, 35), (-282.8 + i * 24, 35)) + oval(-281.7 + i * 24, 36.6, 1.3) for i in range(11)), .2); s.light(''.join(oval(-270 + i * 24, 33, 1.3) for i in range(10)), '#ffe0a0'); s.draw('#39404d', .8, ''.join(line((-270 + i * 24, 23), (-270 + i * 24, 32)) for i in range(10)), .1)
    # The tower at its end.
    s.fill(a, rect(-26, -20, 56, 124), .95); s.fill(b, rect(12, -20, 18, 124), .7); s.fill(d, gate(2, -20, 26, 56), .22); s.window(gate(2, -20, 23, 54), '#ffcf8a', 0); s.fill('#d0bb95', rect(-28, 58, 60, 3) + rect(-28, 101, 60, 4), 1); s.fill(d, ''.join(gate(x, y, 6.4, 15) for y in (66, 84) for x in (-12, 2, 16)), .22); s.window(''.join(gate(x, y, 5, 14) for y in (66, 84) for x in (-12, 2, 16)), day=0); s.fill('#d0bb95', ''.join(oval(x, 51, 2.6) for x in (-13, 2, 17)), 1)
    s.fill('#4f5a6b', poly((-28, 105), (32, 105), (20, 128), (14, 142), (-10, 142), (-16, 128)), .45); s.fill('#3d4657', poly((10, 105), (32, 105), (20, 128), (14, 142), (6, 142)), .3); s.fill('#4f5a6b', ''.join(rect(x - 3, 104, 6, 20) + spire(x, 124, 3.8, 20) for x in (-26, 30)) + ''.join(spire(x, 118, 3, 20) for x in (-12, 16)), .45); s.fill('#e8b84c', ''.join(oval(x, y, 1.3) for x, y in ((-26, 144.6), (30, 144.6), (-9, 149.4), (13, 149.4), (-12, 139), (16, 139))) + rect(-9.4, 141, .9, 8) + rect(12.6, 141, .9, 8), 1.2)
    for x in (54, 78, 100): s.fill('#e2cba2', rect(x - 11, -30, 22, 62 + x % 7), .5); s.fill('#c2775a', poly((x - 12, 32 + x % 7), (x + 12, 32 + x % 7), (x, 50 + x % 7)), .3); s.window(grid(x - 7, 4, 3, 3, 2.6, 5, 5.4, 9, skip=3, seed=x), day=.3)
    water(s, -14, '#7f9fb4'); return s

def budapest():
    s = Sight('budapest', 'Parliament', 47.507, 19.045, 24, 156, glow='#ffc478'); s.mid = -40
    a, b, w, d, r = '#efe5d3', '#c4b69f', '#fbf5e8', '#7d6e5a', '#a5604c'; X = -46
    town(s, -330, 260, 10, 26, '#c9bfae', 81, lit=-.3, skip=4)
    s.fill(a, rect(X - 164, 0, 328, 34), .85); s.fill(r, poly((X - 166, 34), (X + 166, 34), (X + 158, 50), (X - 158, 50)), .3); s.fill(d, ''.join(gate(X - 159 + i * 9.1, 3, 5.6, 13) + gate(X - 159 + i * 9.1, 19, 4.6, 12) for i in range(36)), .24); s.window(''.join(gate(X - 159 + i * 9.1, 3, 4.2, 12) + gate(X - 159 + i * 9.1, 19, 3.4, 11) for i in range(36)), '#ffcf86', 0); s.fill(w, rect(X - 165, 16.4, 330, 1.8) + rect(X - 165, 33, 330, 2) + ''.join(spire(X - 164 + i * 18.2, 34, 1.3, 12) for i in range(19)), 1)
    for x in (-150, -92, 92, 150): s.fill(a, mid(26, 0, 50, X + x), .92); s.fill(r, poly((X + x - 14, 50), (X + x + 14, 50), (X + x + 8, 74), (X + x - 8, 74)), .3); s.fill(w, ''.join(rect(X + x + q - 1.6, 0, 3.2, 56) + spire(X + x + q, 56, 1.8, 17) for q in (-13, 13)), 1); s.window(''.join(gate(X + x + q, 24, 3.6, 20) for q in (-6.4, 0, 6.4)), '#ffcf86', .3)
    s.fill(a, mid(76, 0, 60, X), .95); s.fill(b, rect(X + 14, 0, 24, 60), .72); s.fill(w, ''.join(rect(X + q - 1.8, 0, 3.6, h) + spire(X + q, h, 2.1, 25) for q, h in ((-38, 66), (38, 66), (-25, 74), (25, 74))), 1); s.fill(d, ''.join(gate(X + q, 4, 7.6, 20) + gate(X + q, 30, 6, 22) for q in (-18, -6, 6, 18)), .24); s.window(''.join(gate(X + q, 4, 6, 19) + gate(X + q, 30, 4.6, 21) for q in (-18, -6, 6, 18)), '#ffcf86', 0)
    s.fill(a, mid(50, 60, 22, X), .95); s.fill(b, rect(X + 10, 60, 15, 22), .7); s.window(''.join(gate(X + q, 62, 4.4, 17) for q in (-18, -9, 0, 9, 18)), '#ffcf86', .3); s.fill(w, mid(54, 81, 2.4, X) + ''.join(spire(X + q, 82, 1.6, 12) for q in (-25, -13, 13, 25)), 1)
    s.fill(r, f'M{pt(X - 23, 83)}C{pt(X - 23, 100)} {pt(X - 14, 114)} {pt(X - 5, 120)}L{pt(X + 5, 120)}C{pt(X + 14, 114)} {pt(X + 23, 100)} {pt(X + 23, 83)}Z', .5); s.draw(w, 1.1, ''.join(f'M{pt(X + q, 83)}C{pt(X + q, 100)} {pt(X + q * .62, 113)} {pt(X + q * .2, 120)}' for q in (-23, -13, 0, 13, 23)), .95); s.fill(a, mid(9, 120, 9, X), .95); s.fill(w, spire(X, 129, 4.6, 22), 1); s.fill('#e8b84c', oval(X, 151, 1.5) + rect(X - .5, 150, 1, 7), 1.3)
    water(s, -2, '#7d9cb4'); s.light(''.join(rect(X - 150 + i * 12.6, -14 - (i * 7) % 9, 1.6, 9) for i in range(24)), '#ffcf86', much=.22); s.fill('#e9edf2', poly((30, -9), (34, -15), (92, -15), (98, -8), (84, -8), (82, -3), (44, -3), (42, -9)), .3); s.window(''.join(rect(46 + i * 5, -8, 3.2, 3) for i in range(7)), day=.6); return s

def athens():
    s = Sight('athens', 'Parthenon', 37.976, 23.73, 29, 118, glow='#ffc98a'); s.mid = -24
    land(s, [(-330, -60), (-300, 30), (-256, 46), (-220, 70), (-200, 74), (-178, 60), (-130, 46), (-60, 40), (30, 44), (90, 40), (160, 34), (220, 0), (262, -60)], '#a9b79c', -.5, 1.6, 8); town(s, -330, 260, 8, 20, '#efe7da', 91, lit=0, skip=4, ends=(50, 50))
    k, kd = '#c9b490', '#a08a68'
    s.fill(k, smooth([(-190, -60), (-176, -10), (-158, 12), (-140, 30), (-120, 40), (-60, 43), (40, 43), (74, 41), (92, 30), (108, 12), (128, -12), (150, -60)], t=.8) + f'L{pt(150, -72)}L{pt(-190, -72)}Z', .55); s.fill(kd, ''.join(poly((x, y), (x + q, y - 24), (x + q * 1.6, y - 40), (x + 4, y - 34)) for x, y, q in ((-120, 36, 10), (-88, 38, 9), (-52, 39, 12), (-18, 39, 8), (20, 39, 11), (52, 38, 9), (76, 34, 10))), .35); s.fill('#d9c7a4', poly((-146, 34), (-120, 46), (-92, 46), (-92, 40)) + rect(20, 40, 58, 6), .6)
    trees(s, -200, 180, -26, 26, '#7f9c78', 12, .12)
    a, b, w, d = '#ead9b8', '#bda683', '#f7ebd2', '#6f5e47'; Y = 43
    s.fill(b, rect(-88, Y, 128, 34), .3); s.light(rect(-84, Y + 2, 120, 32), '#ffc27a', much=.35)
    s.fill(w, rect(-94, Y, 140, 2.4) + rect(-91, Y + 2.4, 134, 2.4) + rect(-88, Y + 4.8, 128, 2.2), 1)
    for i in range(8): x = -81 + i * 16.3; s.fill(w, poly((x - 4.4, Y + 7), (x + 4.4, Y + 7), (x + 3.5, Y + 42), (x - 3.5, Y + 42)) + rect(x - 5.2, Y + 41, 10.4, 3), 1); s.fill(b, poly((x + 1, Y + 7), (x + 4.4, Y + 7), (x + 3.5, Y + 42), (x + 1, Y + 42)), .7); s.draw(b, .5, line((x - 2, Y + 8), (x - 1.6, Y + 41)) + line((x, Y + 8), (x, Y + 41)), .6)
    s.fill(a, rect(-88, Y + 44, 128, 11), .95); s.fill(b, ''.join(rect(-85 + i * 8.1, Y + 47, 2.6, 7) for i in range(16)), .5); s.fill(w, rect(-91, Y + 54.6, 134, 2.6), 1)
    # What's left of the gable.
    s.fill(a, poly((-91, Y + 57), (-91, Y + 59), (-60, Y + 67), (-46, Y + 70), (-44, Y + 66), (-34, Y + 68), (-30, Y + 57)) + poly((6, Y + 57), (10, Y + 65), (20, Y + 63), (43, Y + 59), (43, Y + 57)), .95); return s

def copenhagen():
    s = Sight('copenhagen', 'Nyhavn', 55.68, 12.58, 24, 132, glow='#ffcb8c')
    r = random.Random(5); cs = ['#e0a648', '#c96a4c', '#5f87ad', '#e9d9b6', '#b4574a', '#6f9f8b', '#e3b978', '#d98566', '#8fa9bf']; x = -290; i = 0
    while x < 112:
        w = r.uniform(27, 39); h = r.uniform(56, 82); c = cs[i % len(cs)]; s.fill(c, rect(x, -20, w, h + 20), .8); s.fill('#a5583f' if i % 3 else '#5f6877', poly((x - 1, h), (x + w + 1, h), (x + w - 4, h + 17), (x + 4, h + 17)), .35); n_ = 3 if w < 33 else 4; g = w / n_
        s.fill('#f5efe2', ''.join(rect(x + g * (j + .5) - 2.9, y - .7, 5.8, 9.4) for y in range(18, int(h) - 9, 14) for j in range(n_)) + ''.join(rect(x + w * q - 3.4, h + 2, 6.8, 9) + poly((x + w * q - 4.4, h + 11), (x + w * q + 4.4, h + 11), (x + w * q, h + 15)) for q in ((.3, .7) if w > 31 else (.5,))) + rect(x, h - 1.4, w, 2.4), .85); s.window(''.join(rect(x + g * (j + .5) - 2.1, y, 4.2, 8) for y in range(18, int(h) - 9, 14) for j in range(n_)) + ''.join(rect(x + w * q - 2.3, h + 3, 4.6, 6.8) for q in ((.3, .7) if w > 31 else (.5,))), day=.8)
        s.fill('#8a5a48', rect(x + w * .8, h + 12, 4, 10), .3); s.fill('#3f4a55', rect(x + 3, 0, w * .4, 11) + rect(x + w * .55, 0, w * .36, 11), .3); s.window(rect(x + 4, 2, w * .4 - 2, 8) + rect(x + w * .55 + 1, 2, w * .36 - 2, 8), day=.7); x += w + .4; i += 1
    s.fill('#f0ebdf', ''.join(f'M{pt(-280 + j * 26, 9)}L{pt(-256 + j * 26, 9)}L{pt(-259 + j * 26, 14)}L{pt(-277 + j * 26, 14)}Z' for j in range(15)), .7); s.fill('#a3978a', rect(-300, -8, 420, 8), .4)
    # Old wooden ships.
    for X, k, c in ((-150, .9, '#7a4b38'), (8, 1.12, '#5b3d33')):
        s.draw('#6b4c3a', 2, line((X - 24 * k, 0), (X - 24 * k, 92 * k)) + line((X + 20 * k, 0), (X + 20 * k, 104 * k)), .5); s.draw('#6b4c3a', 1.2, line((X - 24 * k, 30 * k), (X + 14 * k, 34 * k)) + line((X + 20 * k, 30 * k), (X + 52 * k, 33 * k)) + line((X - 40 * k, 74 * k), (X - 10 * k, 76 * k)) + line((X + 44 * k, 8 * k), (X + 74 * k, 22 * k)), .5); s.draw('#8f7a66', .5, ''.join(line((X + a * k, 104 * k * q), (X + e * k, 6 * k)) for a, e, q in ((20, 74, 1), (20, 46, 1), (20, -6, 1), (-24, -52, .88), (-24, 4, .88), (-24, -40, .88))), .4)
        s.draw('#efe3cc', 3.6 * k, line((X - 20 * k, 33 * k), (X + 12 * k, 36.4 * k)) + line((X + 24 * k, 33 * k), (X + 50 * k, 35.4 * k)) + line((X + 48 * k, 11.4 * k), (X + 66 * k, 21 * k)), .6); s.fill(c, f'M{pt(X - 58 * k, 12 * k)}C{pt(X - 30 * k, 4 * k)} {pt(X + 24 * k, 4 * k)} {pt(X + 56 * k, 13 * k)}C{pt(X + 48 * k, -8 * k)} {pt(X + 40 * k, -16 * k)} {pt(X + 28 * k, -18 * k)}L{pt(X - 42 * k, -18 * k)}C{pt(X - 52 * k, -10 * k)} {pt(X - 56 * k, 0)} {pt(X - 58 * k, 12 * k)}Z', .3); s.draw('#e9dcc2', 1.4, f'M{pt(X - 57 * k, 9 * k)}C{pt(X - 30 * k, 1 * k)} {pt(X + 24 * k, 1 * k)} {pt(X + 54 * k, 10 * k)}', .6); s.light(oval(X - 24 * k, 60 * k, 1.5) + oval(X + 20 * k, 66 * k, 1.5), '#ffe2ad')
    water(s, -10, '#7f9fb4'); return s

def stockholm():
    s = Sight('stockholm', 'City Hall', 59.33, 18.055, 26, 168, glow='#ffc489'); s.mid = -10
    # The old town across the water.
    x = -330; r = random.Random(9); cs = ['#dba95c', '#c77a55', '#e3c48b', '#b9634b', '#d8b27a']; i = 0
    while x < -92:
        w = r.uniform(16, 27); h = r.uniform(26, 40); s.fill(cs[i % 5], rect(x, -10, w, h + 10), .3); s.fill('#7a5b52', poly((x - .6, h), (x + w + .6, h), (x + w - 3, h + 9), (x + 3, h + 9)), .1); s.window(grid(x + 3, 6, int((w - 3) / 5.4), int((h - 6) / 9), 2.4, 4.4, 5.4, 9, skip=3, seed=i), day=.4); x += w; i += 1
    s.fill('#b9634b', mid(13, 30, 40, -210), .3); s.fill('#5f8a7c', spire(-210, 70, 7, 40), .2); s.fill('#8a5a48', mid(12, 30, 34, -150), .3); s.fill('#4f5a66', spire(-150, 64, 6, 46), .2)
    a, b, w, d, g = '#a8573f', '#7d3f30', '#d8b48c', '#4c2f28', '#6fa893'
    s.fill(a, rect(-74, 0, 100, 48), .85); s.fill('#7fa79a', poly((-76, 48), (28, 48), (24, 58), (-72, 58)), .4); s.fill(d, ''.join(gate(-67 + i * 10.6, 2, 7.4, 17) + gate(-67 + i * 10.6, 26, 4.6, 15) for i in range(9)), .22); s.window(''.join(gate(-67 + i * 10.6, 2, 6, 16) + gate(-67 + i * 10.6, 26, 3.4, 14) for i in range(9)), day=0); s.fill(a, mid(16, 40, 28, -66), .85); s.fill(g, onion(-66, 68, 8, 16), .7); s.fill('#e8b84c', oval(-66, 85, 1.4), 1.2)
    # The tower, and the three crowns.
    s.fill(a, poly((24, 0), (66, 0), (62, 118), (28, 118)), .95); s.fill(b, poly((50, 0), (66, 0), (62, 118), (50, 118)), .7); s.fill(d, ''.join(gate(x_, 104, 4.4, 10) for x_ in (34, 42, 50, 57)), .22); s.window(''.join(gate(x_, 104, 3.4, 9) for x_ in (34, 42, 50, 57)) + ''.join(rect(44, y, 2, 6) for y in (24, 50, 76)), day=.2); s.fill(w, mid(38, 117, 2.6, 45) + ''.join(rect(27.4 + j * 5.2, 119, 3, 4) for j in range(7)), 1)
    s.fill(g, poly((30, 121), (60, 121), (54, 132), (36, 132)), .7); s.fill(g, ''.join(rect(x_, 131, 1.8, 17) for x_ in (37, 44, 51.4)) + poly((35, 148), (55.4, 148), (50, 157), (40.4, 157)), .75); s.window(rect(39.4, 133, 11, 14), day=.1); s.fill(g, mid(2, 156, 9, 45.2), .8); s.fill('#e8b84c', ''.join(poly((x_ - 3.6, y), (x_ - 4.2, y + 6), (x_ - 1.6, y + 3), (x_, y + 6.6), (x_ + 1.6, y + 3), (x_ + 4.2, y + 6), (x_ + 3.6, y)) for x_, y in ((45.2, 165), (37.6, 159), (52.8, 159))), 1.35)
    trees(s, 70, 230, -6, 26, '#7fa283', 4, .12); s.fill('#a59a8b', rect(-84, -6, 250, 7), .4); water(s, -6, '#7d9fba'); return s

def helsinki():
    s = Sight('helsinki', 'Helsinki Cathedral', 60.17, 24.95, 24, 150, glow='#ffe7bd'); s.mid = -8
    town(s, -330, 260, 24, 40, '#dccfb2', 95, lit=.05, skip=4)
    w, sh, g, gd, d = '#f7f5f0', '#cdd3da', '#5f9a86', '#46796a', '#6b7683'; X = -6
    for i in range(9): s.fill('#d3cbc0' if i % 2 else '#c4bbae', rect(X - 96 + i * 2.4, i * 3, 192 - i * 4.8, 3.1), .5)
    Y = 26; s.fill(w, rect(X - 66, Y, 132, 34), .95); s.fill(sh, rect(X + 30, Y, 36, 34), .75); s.fill(d, ''.join(rect(X + q - 2.4, Y + 6, 4.8, 13) for q in (-58, -46, -34, 34, 46, 58)), .3); s.window(''.join(rect(X + q - 1.8, Y + 6.6, 3.6, 12) for q in (-58, -46, -34, 34, 46, 58)), day=0); s.fill(w, rect(X - 68, Y + 33, 136, 3), 1)
    s.fill(sh, rect(X - 23, Y, 46, 34), .6); s.fill(w, ''.join(rect(X - 24 + i * 9, Y, 4, 32) for i in range(6)) + rect(X - 27, Y + 31, 54, 6) + poly((X - 29, Y + 37), (X + 29, Y + 37), (X, Y + 50)), 1); s.window(rect(X - 3, Y + 1, 6, 17), day=.4)
    for x in (-52, 52): s.fill(w, mid(17, Y + 34, 17, X + x), .95); s.fill(sh, rect(X + x + 3, Y + 34, 5.5, 17), .7); s.window(gate(X + x, Y + 37, 4, 11), day=.3); s.fill(g, dome(X + x, Y + 51, 9.6, 12), .7); s.fill(w, mid(3.4, Y + 62, 4, X + x), 1); s.fill('#e8b84c', oval(X + x, Y + 67.6, 1.5) + rect(X + x - .4, Y + 68, .8, 5), 1.3)
    s.fill(w, mid(50, Y + 36, 14, X), .95); s.fill(w, mid(40, Y + 50, 26, X), .97); s.fill(sh, rect(X + 9, Y + 50, 11, 26), .72); s.fill(d, ''.join(gate(X + q, Y + 53, 4.6, 19) for q in (-14, -7, 0, 7, 14)), .3); s.window(''.join(gate(X + q, Y + 53, 3.4, 18) for q in (-14, -7, 0, 7, 14)), day=0); s.fill(w, mid(44, Y + 75, 3, X), 1)
    s.fill(g, f'M{pt(X - 20, Y + 78)}C{pt(X - 20, Y + 96)} {pt(X - 11, Y + 104)} {pt(X - 4, Y + 106)}L{pt(X + 4, Y + 106)}C{pt(X + 11, Y + 104)} {pt(X + 20, Y + 96)} {pt(X + 20, Y + 78)}Z', .75); s.fill(gd, f'M{pt(X + 4, Y + 106)}C{pt(X + 11, Y + 104)} {pt(X + 20, Y + 96)} {pt(X + 20, Y + 78)}L{pt(X + 8, Y + 78)}C{pt(X + 9, Y + 94)} {pt(X + 7, Y + 102)} {pt(X + 1, Y + 106)}Z', .5); s.fill('#e8b84c', ''.join(oval(X + q, Y + 86 + abs(q) * -.1, .9) + oval(X + q * .7, Y + 97, .8) for q in (-15, -8, 0, 8, 15)), .8); s.fill(w, mid(7, Y + 105, 8, X), 1); s.fill(g, dome(X, Y + 113, 4.4, 5), .7); s.fill('#e8b84c', oval(X, Y + 119, 1.6) + rect(X - .5, Y + 119, 1, 8) + rect(X - 2, Y + 123.4, 4, 1), 1.3)
    s.draw('#8a4f45', 1.4, line((-196, 0), (-196, 0)), .1); s.fill('#4f8a5c', rect(-226, 0, 58, 17), .4); s.fill('#e9dfc4', rect(-226, 9, 58, 5), .5); s.window(''.join(rect(-222 + i * 9, 8, 6.4, 6.4) for i in range(6)), day=.8); flat(s, 0, '#b9b3a8', .3); return s

def reykjavik():
    s = Sight('reykjavik', 'Hallgrímskirkja', 64.142, -21.927, 26, 178, glow='#ffe3b0')
    s.fill('#8fa6c0', poly((-330, -40), (-300, 40), (-262, 56), (-200, 60), (-150, 66), (-96, 58), (-40, 48), (20, 56), (90, 44), (160, 46), (230, 10), (262, -40)), -.6); s.fill('#e9f0f6', poly((-296, 42), (-262, 56), (-200, 60), (-150, 66), (-96, 58), (-60, 51), (-100, 52), (-130, 58), (-160, 54), (-200, 52), (-240, 48)), -.6)
    a, b, w, d = '#dcdcd6', '#b0b2b0', '#efefea', '#707a84'; X = 0
    for i in range(9): h = 28 + i * i * .62 + i * 3.4; q = 72 - i * 6.6; s.fill(a, rect(X - q, -10, 6.7, h + 10), .85 + i * .012); s.fill(b, rect(X + q - 6.7, -10, 6.7, h + 10), .62 + i * .03); s.fill(w, rect(X - q, h - 2, 2, 2) + rect(X - q, -10, 1.3, h + 10), 1)
    for i in range(3): q = 13 - i * 3.6; h = 118 + i * 15; s.fill(a, rect(X - q, 0, q, h), .97); s.fill(b, rect(X, 0, q, h), .74); s.fill(w, rect(X - q, 0, 1.3, h), 1)
    s.fill(w, poly((X - 5.4, 146), (X + 5.4, 146), (X, 162)), 1); s.fill(b, poly((X, 146), (X + 5.4, 146), (X, 162)), .7); s.fill(w, rect(X - .8, 160, 1.6, 15) + rect(X - 4, 167, 8, 1.6), 1.1)
    s.fill(d, gate(X, 122, 7, 17) + gate(X, 34, 12, 60) + gate(X, 0, 16, 22), .25); s.window(gate(X, 122, 5.4, 16) + gate(X, 34, 10, 58) + gate(X, 0, 13, 20), day=0); s.draw(w, .9, line((X, 34), (X, 92)) + line((X - 5, 56), (X + 5, 56)) + line((X - 5, 74), (X + 5, 74)), 1); s.dial(X, 108, 5.4); s.fill(w, oval(X, 108, 6), 1.1)
    # Houses of tin in every color.
    r = random.Random(3); cs = ['#c9584a', '#e3b34f', '#5f8fbf', '#f0ece2', '#5f9a86', '#d98566', '#6f7fa8']; x = -312; i = 0
    while x < 180:
        q = r.uniform(17, 26); h = r.uniform(11, 19); c = cs[i % 7]; y = -14 if i % 2 else -9; s.fill(c, rect(x, y - 20, q, h + 20), .5); s.fill('#5a6474' if i % 3 else '#a5483c', poly((x - 1.4, y + h), (x + q + 1.4, y + h), (x + q / 2, y + h + q * .46)), .25); s.window(rect(x + q * .2, y + 4, 3.6, 5) + rect(x + q * .6, y + 4, 3.6, 5), day=.5); x += q + 2.4; i += 1
    flat(s, -24, '#b8c4bd', .2); return s

def edinburgh():
    s = Sight('edinburgh', 'Edinburgh Castle', 55.95, -3.19, 24, 128, glow='#ffc98e'); s.mid = -30
    land(s, [(-330, -60), (-306, 20), (-280, 44), (-262, 74), (-244, 62), (-222, 56), (-200, 34), (-160, 12), (-110, 4), (-60, -60)], '#8fa98c', -.4, 1.4, 8)
    k, kd = '#8d8a86', '#6b6966'
    s.fill(k, smooth([(-190, -60), (-168, -20), (-150, 6), (-128, 34), (-110, 52), (-60, 60), (0, 66), (52, 64), (74, 50), (92, 20), (112, -10), (140, -60)], t=.8) + f'L{pt(140, -72)}L{pt(-190, -72)}Z', .5); s.fill(kd, ''.join(poly((x, y), (x + q, y - 30), (x + q * 1.7, y - 52), (x + 5, y - 44)) for x, y, q in ((-118, 44, 8), (-88, 54, 11), (-54, 58, 8), (-20, 60, 12), (14, 62, 9), (44, 60, 12), (70, 50, 9))), .32); s.fill('#7f9f78', ''.join(poly((x, y), (x + 14, y - 8), (x + 30, y - 30), (x + 6, y - 24)) for x, y in ((-140, 20), (-100, 36), (-34, 40), (28, 42), (60, 26))), .2)
    a, b, w, d = '#c2b299', '#978872', '#d8cab1', '#57504a'
    s.fill(a, poly((-112, 48), (-112, 66), (-40, 72), (-40, 56)) + rect(-40, 58, 104, 18), .8); s.fill(w, ''.join(rect(-110 + i * 7, 66 + i * .6, 4, 3.4) for i in range(10)) + ''.join(rect(-39 + i * 7, 76, 4, 3.4) for i in range(15)), .9); s.fill(b, rect(36, 58, 28, 18), .6)
    s.fill(a, f'M{pt(-60, 58)}L{pt(-60, 82)}C{pt(-58, 92)} {pt(-22, 92)} {pt(-18, 82)}L{pt(-18, 58)}Z', .92); s.fill(d, ''.join(rect(-55 + i * 8, 74, 3.4, 5) for i in range(5)), .2); s.window(''.join(rect(-54.4 + i * 8, 74.5, 2.2, 4) for i in range(5)), day=0)
    s.fill(a, rect(-14, 70, 62, 26), .95); s.fill(b, rect(24, 70, 24, 26), .66); s.fill('#6c7683', poly((-16, 96), (50, 96), (44, 110), (-10, 110)), .35); s.window(grid(-9, 76, 8, 2, 2.6, 5, 6.8, 9, skip=1), day=.5); s.fill(w, ''.join(rect(x, 104, 5, 9) for x in (-4, 14, 32)), .8)
    s.fill(a, rect(42, 66, 20, 42), .95); s.fill(b, rect(53, 66, 9, 42), .66); s.fill(w, ''.join(rect(41 + i * 5, 108, 3.4, 4) for i in range(5)), 1); s.fill(a, rect(47, 108, 9, 10), .9); s.draw('#7a828c', .9, line((51.5, 118), (51.5, 134)), .5); s.fill('#4f78b8', poly((51.8, 134), (64, 132.6), (64, 125.4), (51.8, 126.4)), .8); s.draw('#f4f6f8', 1.2, line((52.4, 133.4), (63.6, 126)) + line((52.4, 127), (63.6, 132)), .9)
    s.fill(a, rect(-34, 72, 18, 24), .9); s.fill('#6c7683', spire(-25, 96, 11, 16), .3); s.window(rect(-27, 80, 3, 6), day=.5)
    town(s, -330, -110, 10, 24, '#b8a78f', 33, lit=.1, skip=4, ends=(50, 60)); trees(s, -260, 200, -30, 26, '#789b72', 12, .12); return s

def dublin():
    s = Sight('dublin', 'Ha’penny Bridge', 53.346, -6.263, 25, 92, glow='#ffe2ad'); s.mid = -60
    r = random.Random(8); cs = ['#b5654f', '#c98a62', '#8f5a4a', '#d9c39a', '#a5574a', '#6f8296', '#c77f5a']; x = -300; i = 0
    while x < 130:
        w = r.uniform(24, 32); h = r.uniform(48, 64); s.fill(cs[i % 7], rect(x, -20, w, h + 20), .55); s.fill('#5f6877', rect(x, h, w, 3), .2); s.fill('#8f6a55', rect(x + w * .7, h + 2, 6, 9) + rect(x + w * .1, h + 2, 6, 7), .3); n_ = 3; g = w / n_; s.fill('#efe6d6', ''.join(rect(x + g * (j + .5) - 2.6, y - .8, 5.2, 9) for y in (22, 36) for j in range(n_)), .6); s.window(''.join(rect(x + g * (j + .5) - 1.9, y, 3.8, 7.6) for y in (22, 36) for j in range(n_)), day=.75); s.fill(('#4f7f6b', '#b8493f', '#3f5a7d', '#d9a548')[i % 4], rect(x + 1.4, 11, w - 2.8, 4), .5); s.window(rect(x + 2.6, 2, w - 5.2, 8.6), day=.6); x += w + .3; i += 1
    s.fill('#a59c8f', rect(-310, -26, 450, 27), .35); s.fill('#8f877b', ''.join(rect(-310, y, 450, 1) for y in (-6, -13)), .2)
    # White iron, and three arches with lamps over it.
    w, sh = '#f3f1ea', '#c6cbd0'; X, R = -62, 124; top = [(X + R * math.cos(math.radians(a)), -14 + 46 * math.sin(math.radians(a))) for a in range(180, -1, -6)]; low = [(X + (R - 8) * math.cos(math.radians(a)), -24 + 46 * math.sin(math.radians(a))) for a in range(180, -1, -6)]
    s.fill(w, poly(*top, *reversed(low)), .95); s.draw(w, 1.4, line_([(a, b + 14) for a, b in top]) + line_([(a, b + 7.4) for a, b in top]), .95); s.draw(w, .7, ''.join(line((a, b), (a, b + 14)) for a, b in [(X + R * math.cos(math.radians(t)), -14 + 46 * math.sin(math.radians(t))) for t in range(178, 0, -2)]), .9); s.draw(sh, .8, ''.join(line(p, q) for p, q in zip(top[::2], low[1::2])) + ''.join(line(p, q) for p, q in zip(low[::2], top[1::2])), .6)
    for q in (-.62, 0, .62):
        x = X + R * q; y = -14 + 46 * math.sqrt(1 - q * q); s.draw(w, 1.7, line((x - 9, y), (x - 9, y + 26)) + line((x + 9, y), (x + 9, y + 26)) + arc(x, y + 26, 9, 10, 180, 0), .95); s.draw(w, 1, line((x, y + 36), (x, y + 41)), .95); s.fill(w, poly((x - 3.4, y + 50), (x + 3.4, y + 50), (x, y + 54)), .95); s.window(poly((x - 2, y + 41), (x + 2, y + 41), (x + 3.2, y + 50), (x - 3.2, y + 50)), '#ffe8b8', .4); s.light(oval(x, y + 45.6, 8), '#ffd98f', much=.24)
    s.fill('#a59c8f', rect(X - R - 26, -40, 28, 32) + rect(X + R - 2, -40, 28, 32), .4); water(s, -20, '#7f9aa8'); return s

def moscow():
    s = Sight('moscow', 'St. Basil’s Cathedral', 55.7525, 37.623, 34, 172, glow='#ffcf9a')
    # The wall behind it, and one of its towers.
    c = '#a5524a'; s.fill(c, rect(-330, -10, 270, 40), .2); s.fill(c, ''.join(poly((-328 + i * 8, 30), (-323 + i * 8, 30), (-323 + i * 8, 36), (-325.5 + i * 8, 33.6), (-328 + i * 8, 36)) for i in range(33)), .2); s.fill(c, mid(36, -10, 74, -196) + mid(26, 64, 26, -196) + mid(18, 90, 14, -196), .35); s.fill('#7e3c38', rect(-184, -10, 6, 74), .2); s.fill('#5f8f7c', spire(-196, 104, 8, 42) + poly((-214, 64), (-178, 64), (-183, 74), (-209, 74)), .3); st = ''.join('ML'[i > 0] + pt(-196 + math.sin(math.radians(i * 36)) * (5 if i % 2 == 0 else 2), 149 + math.cos(math.radians(i * 36)) * (5 if i % 2 == 0 else 2)) for i in range(10)) + 'Z'; s.fill('#d8483f', st, 1); s.light(st, '#ff6a5a'); s.fill('#e9dcc0', oval(-196, 77, 7.4), .7); s.dial(-196, 77, 6.2); trees(s, -330, -80, -16, 26, '#7f9f82', 3, .12)
    a, b, w = '#b5533f', '#8a3b2f', '#f1e7d6'
    def tower(x, y, half_, h, r_, dome_h, colors, kind):
        s.fill(a, mid(half_ * 2, y, h, x), .9); s.fill(b, rect(x + half_ * .3, y, half_ * .7, h), .66); s.fill(w, mid(half_ * 2.2, y + h - 2, 2, x) + mid(half_ * 2.2, y + h * .5, 1.6, x), 1); s.fill(w, ''.join(gate(x + q * half_, y + h * .56, half_ * .4, h * .32) for q in (-.56, 0, .56)), .9); s.fill('#3f3a40', ''.join(gate(x + q * half_, y + h * .58, half_ * .22, h * .26) for q in (-.56, 0, .56)), .2); s.window(''.join(gate(x + q * half_, y + h * .58, half_ * .2, h * .24) for q in (-.56, 0, .56)), day=0)
        s.fill(w, ''.join(f'M{pt(x + q * half_ - half_ * .3, y + h)}C{pt(x + q * half_ - half_ * .3, y + h + half_ * .3)} {pt(x + q * half_, y + h + half_ * .34)} {pt(x + q * half_, y + h + half_ * .56)}C{pt(x + q * half_, y + h + half_ * .34)} {pt(x + q * half_ + half_ * .3, y + h + half_ * .3)} {pt(x + q * half_ + half_ * .3, y + h)}Z' for q in (-.66, 0, .66)), .95); s.fill(a, mid(r_ * 1.5, y + h, 6, x), .8)
        Y = y + h + 5; s.fill(colors[0], onion(x, Y, r_, dome_h), .9); prof = [(.92, 0), (1.12, .2), (1.13, .38), (.92, .56), (.42, .74), (.12, .88)]
        if kind == 'v':
            for k in range(-3, 4): s.draw(colors[1], r_ * .2, 'M' + smooth([(x + r_ * p * math.sin(math.radians(k * 26)), Y + dome_h * q) for p, q in prof])[1:], .9)
        elif kind == 't':
            for k in range(-4, 6): s.draw(colors[1], r_ * .19, smooth([(x + r_ * p * math.sin(math.radians(k * 24 + q * 62 - 30)), Y + dome_h * q) for p, q in prof if abs(k * 24 + q * 62 - 30) < 92] or [(x, Y), (x, Y)]), .9)
        else:
            for j, (p, q) in enumerate(prof[:5]): s.fill(colors[1], ''.join(poly((x + r_ * p * math.sin(math.radians(k * 30 + (15 if j % 2 else 0))) - r_ * .13, Y + dome_h * q + 1), (x + r_ * p * math.sin(math.radians(k * 30 + (15 if j % 2 else 0))) + r_ * .13, Y + dome_h * q + 1), (x + r_ * p * math.sin(math.radians(k * 30 + (15 if j % 2 else 0))), Y + dome_h * (q + .13))) for k in range(-2, 3) if abs(k * 30 + (15 if j % 2 else 0)) < 74), .9)
        t = Y + dome_h; s.fill('#e8b84c', rect(x - .6, t - 2, 1.2, 10) + rect(x - 2.6, t + 3, 5.2, 1.1) + oval(x, t - 1, 1.4), 1.3)
    s.fill(a, rect(-62, -10, 124, 26), .7); s.fill(w, ''.join(gate(-55 + i * 11.4, -8, 8, 17) for i in range(10)), .85); s.fill('#6b2f28', ''.join(gate(-55 + i * 11.4, -8, 5.4, 15) for i in range(10)), .2); s.window(''.join(gate(-55 + i * 11.4, -8, 4.6, 14) for i in range(10)), '#ffcf8a', 0); s.fill('#5f8f7c', poly((-64, 16), (64, 16), (56, 24), (-56, 24)), .5)
    # The one in the middle has a tent instead of an onion, and a small gold one on top.
    s.fill(a, mid(30, 20, 66, 0), .95); s.fill(b, rect(5, 20, 10, 66), .7); s.fill(w, mid(33, 84, 2.4) + mid(33, 60, 2) + ''.join(gate(q, 64, 5, 17) for q in (-9, 0, 9)), 1); s.fill(a, poly((-15, 87), (15, 87), (5, 134), (-5, 134)), .97); s.fill(b, poly((4, 87), (15, 87), (5, 134), (1.6, 134)), .7); s.draw(w, 1.1, line((-5, 87), (-1.8, 134)) + line((5, 87), (1.8, 134)) + ''.join(line((-15 + i * 2.5, 87 + i * 11.7), (15 - i * 2.5, 87 + i * 11.7)) for i in range(1, 4)), .9); s.fill(a, mid(7, 133, 8), .9); s.fill('#edbe58', onion(0, 140, 5.4, 16), 1.2); s.fill('#edbe58', rect(-.6, 154, 1.2, 13) + rect(-3, 161, 6, 1.2), 1.3)
    tower(-24, 16, 10, 46, 11, 25, ('#4f8f6f', '#e8b84c'), 't'); tower(25, 16, 10, 42, 11, 25, ('#3f74b8', '#f1efe6'), 'v'); tower(-47, 10, 11, 32, 12.6, 28, ('#c94f40', '#4f8f6f'), 'd'); tower(48, 10, 11, 30, 12.6, 28, ('#e2b04c', '#3f8f8a'), 't'); tower(0, 8, 9.4, 34, 9, 20, ('#c94f40', '#f1efe6'), 't')
    flat(s, -10, '#a59d95', .3); return s

def warsaw():
    s = Sight('warsaw', 'Palace of Culture', 52.232, 21.006, 28, 208, glow='#ffd19a'); s.mid = -4
    town(s, -330, 260, 18, 50, '#a9b6c6', 88, lit=-.3, skip=4)
    for x, w, h, t in ((-206, 24, 112, 0), (-172, 20, 92, 1), (-124, 22, 122, 2), (84, 20, 104, 1)): block(s, x, w, h, '#8fa6c4', '' if t == 0 else poly((x - w / 2, h), (x + w / 2, h), (x + w / 2, h + 10)) if t == 1 else rect(x - w * .3, h, w * .6, 8) + rect(x - .7, h + 8, 1.4, 24), seed=t + 3, lit=-.4)
    a, b, w, d = '#ddd0b8', '#b09f85', '#eee4d0', '#6d6153'; X = -6
    for hw, y0, y1 in ((70, -10, 26), (50, -10, 40)): s.fill(a, mid(hw * 2, y0, y1 - y0, X), .8); s.fill(b, rect(X + hw * .4, y0, hw * .6, y1 - y0), .6); s.fill(w, mid(hw * 2 + 2, y1 - 1.6, 2.4, X) + ''.join(rect(X - hw + i * hw / 5 - 1.4, y1, 2.8, 4) for i in range(11)), 1)
    s.window(''.join(rect(X - 66 + i * 6.2, 4, 2.6, 17) for i in range(22)), day=.4)
    for q in (-40, 40): s.fill(a, mid(16, 38, 28, X + q), .85); s.fill(w, mid(18, 65, 2.4, X + q) + ''.join(spire(X + q + z, 66, 1.4, 7) for z in (-7, 0, 7)), 1); s.window(''.join(rect(X + q - 5 + i * 4, 43, 1.8, 19) for i in range(3)), day=.4)
    s.fill(a, mid(38, 36, 76, X), .95); s.fill(b, rect(X + 6, 36, 13, 76), .68); s.window(''.join(rect(X - 15.6 + i * 4.6, 42 + j * 9.6, 2.2, 7.4) for i in range(7) for j in range(7)), day=.45); s.fill(w, mid(41, 111, 2.8, X) + ''.join(rect(X - 20 + i * 6.4, 113, 2.6, 5) for i in range(7)), 1)
    s.fill(a, mid(27, 113, 25, X), .97); s.fill(b, rect(X + 4.6, 113, 9, 25), .7); s.fill('#f4ecd8', oval(X, 125.4, 8.4), 1.2); s.light(oval(X, 125.4, 8.4), '#fff1cf', much=.7); s.dial(X, 125.4, 7.6); s.fill(w, mid(30, 137, 2.6, X) + ''.join(rect(X - 14.6 + i * 6.6, 139, 2.4, 4.4) for i in range(5)), 1)
    s.fill(a, mid(17, 139, 14, X), .97); s.fill(b, rect(X + 2.8, 139, 5.7, 14), .7); s.window(''.join(gate(X + q, 141, 2.6, 10) for q in (-4.6, 0, 4.6)), day=.3); s.fill(w, mid(20, 152, 2, X), 1); s.fill(a, poly((X - 7, 154), (X + 7, 154), (X + 3, 168), (X - 3, 168)), .97); s.fill(b, poly((X + 1.6, 154), (X + 7, 154), (X + 3, 168), (X + 1, 168)), .7); s.fill('#c3ccd6', poly((X - 1.6, 168), (X + 1.6, 168), (X + .4, 207), (X - .4, 207)), 1); s.beacon(X, 207, 1.2); trees(s, -300, 230, -20, 24, '#7fa283', 5, .12); return s

def zurich():
    s = Sight('zurich', 'Grossmünster', 47.37, 8.544, 22, 138, glow='#ffd6a0')
    s.fill('#8fa6c4', poly((-330, -40), (-318, 46), (-296, 70), (-276, 56), (-250, 96), (-228, 74), (-204, 108), (-182, 78), (-156, 98), (-126, 64), (-96, 84), (-60, 54), (-20, 72), (40, 50), (100, 66), (170, 40), (230, 10), (262, -40)), -.6); s.fill('#eef3f8', ''.join(poly(*p) for p in (((-262, 79), (-250, 96), (-238, 82), (-246, 82), (-252, 76)), ((-218, 89), (-204, 108), (-190, 88), (-198, 91), (-205, 84), (-211, 92)), ((-168, 88), (-156, 98), (-143, 83), (-153, 86), (-160, 82)), ((-307, 58), (-296, 70), (-285, 62), (-295, 60)), ((-108, 76), (-96, 84), (-84, 72), (-95, 75)))), -.6)
    x = -300; r = random.Random(6); cs = ['#e3d6bb', '#d9b99a', '#c9cfc0', '#eadfca', '#d3c3a8', '#c5a58a']; i = 0
    while x < 116:
        w = r.uniform(20, 30); h = r.uniform(28, 46); s.fill(cs[i % 6], rect(x, -16, w, h + 16), .5); s.fill('#a5654e', poly((x - 1, h), (x + w + 1, h), (x + w - 3, h + 12), (x + 3, h + 12)), .25); s.window(grid(x + 3.4, 6, int((w - 3) / 6.2), max(1, int((h - 6) / 10)), 2.8, 5, 6.2, 10, skip=3, seed=i), day=.5); s.fill('#5f7f6b', ''.join(rect(x + 2.4 + j * 6.2, 6, .9, 5) + rect(x + 6.2 + j * 6.2, 6, .9, 5) for j in range(int((w - 3) / 6.2))), .3); x += w; i += 1
    a, b, w, d = '#d6cab4', '#a89a83', '#e9dfcb', '#5f564b'
    s.fill(a, rect(20, -6, 62, 52), .8); s.fill('#a5654e', poly((18, 46), (84, 46), (76, 64), (22, 64)), .35); s.fill(d, ''.join(gate(32 + i * 12, 20, 5, 19) for i in range(4)), .22); s.window(''.join(gate(32 + i * 12, 20, 3.8, 18) for i in range(4)), day=0)
    for x in (-24, 10):
        s.fill(a, mid(25, -6, 92, x), .95); s.fill(b, rect(x + 3.6, -6, 8.9, 92), .68); s.fill(w, ''.join(mid(27, y, 2, x) for y in (30, 56, 84)), 1); s.fill(d, ''.join(gate(x + q, y, 5, 14) for q in (-5, 5) for y in (36, 63)), .22); s.window(''.join(gate(x + q, y, 3.8, 13) for q in (-5, 5) for y in (36, 63)), day=0); s.fill('#f1ead9', oval(x, 24, 5.4), 1.1); s.dial(x, 24, 4.8)
        s.fill(a, mid(19, 86, 13, x), .95); s.fill(b, rect(x + 2.6, 86, 6.9, 13), .68); s.fill(w, ''.join(spire(x + q, 86, 1.7, 15) for q in (-11, 11)), 1); s.window(''.join(gate(x + q, 88, 3.4, 9) for q in (-4, 4)), day=.3); s.fill('#7d8f98', f'M{pt(x - 10.4, 99)}C{pt(x - 10.4, 112)} {pt(x - 5, 119)} {pt(x, 122)}C{pt(x + 5, 119)} {pt(x + 10.4, 112)} {pt(x + 10.4, 99)}Z', .6); s.fill('#5f707a', f'M{pt(x, 122)}C{pt(x + 5, 119)} {pt(x + 10.4, 112)} {pt(x + 10.4, 99)}L{pt(x + 3.6, 99)}C{pt(x + 4, 110)} {pt(x + 2.6, 118)} {pt(x, 122)}Z', .4); s.fill('#7d8f98', spire(x, 121, 1.6, 13), .7); s.fill('#e8b84c', oval(x, 134, 1.3), 1.3)
    water(s, -8, '#7fa8bd'); s.fill('#f4f1ea', ''.join(f'M{pt(x_, -9)}C{pt(x_ - 5 * k, -11)} {pt(x_ - 9 * k, -9)} {pt(x_ - 9 * k, -5 * k - 5)}L{pt(x_ - 12 * k, -4 * k - 4)}C{pt(x_ - 7 * k, -14)} {pt(x_ - 2 * k, -15)} {pt(x_, -14)}Z' for x_, k in ((-120, 1), (-150, .8))), .3); return s

def geneva():
    s = Sight('geneva', 'Jet d’Eau', 46.205, 6.15, 20, 196, glow='#eaf2ff')
    s.fill('#8fa6c4', poly((-330, -40), (-312, 50), (-286, 66), (-262, 60), (-236, 84), (-212, 80), (-186, 112), (-166, 100), (-146, 116), (-120, 88), (-96, 92), (-60, 66), (0, 58), (60, 70), (120, 46), (180, 40), (230, 10), (262, -40)), -.6); s.fill('#f1f5f9', poly((-222, 82), (-212, 80), (-186, 112), (-166, 100), (-146, 116), (-126, 94), (-136, 92), (-142, 100), (-150, 92), (-160, 90), (-168, 84), (-180, 96), (-192, 88), (-204, 78)), -.55)
    land(s, [(-330, -60), (-300, 20), (-250, 34), (-180, 28), (-100, 32), (-20, 24), (60, 28), (140, 20), (210, -10), (262, -60)], '#8fae93', -.2, 2, 4); town(s, -300, 220, 10, 24, '#e3d9c6', 92, lit=.05, skip=4, ends=(60, 60)); s.fill('#d3cabb', rect(-222, 10, 34, 24) + mid(9, 10, 46, -218) + mid(9, 10, 46, -196), .3); s.fill('#6f9a8c', spire(-207, 30, 4, 36) + spire(-218, 56, 5, 9) + spire(-196, 56, 5, 9), .3)
    # Half a ton of water a second, 140 meters up. The wind takes some of it.
    r = random.Random(12); near, far = '', ''
    for i in range(64):
        t = i / 63; top = 100 + 92 * t ** .55 + r.uniform(-3, 3); x0 = 25.4 - 1.6 * t; reach = 5 + 74 * t ** 1.5 * r.uniform(.72, 1.06); fall = r.uniform(-4, 58) * (1 - t * .45)
        d = f'M{pt(x0, top - 16)}C{pt(x0 - .6, top - 2)} {pt(x0 - reach * .16, top + 3)} {pt(x0 - reach * .32, top - 7)}C{pt(x0 - reach * .62, top * .78)} {pt(x0 - reach * .9, top * .42)} {pt(x0 - reach, fall)}'
        if i % 3: near += d
        else: far += d
    s.draw('#d5e4f3', 2.2, far, .4); s.draw('#eef4fa', .8, near, .9); s.light(near, '#dfeaff', .7, .4)
    s.fill('#ffffff', poly((23.2, -4), (29.6, -4), (26.4, 172), (25, 184), (23.4, 172)), 1.1); s.light(poly((23.2, -4), (29.6, -4), (26.4, 172), (25, 184), (23.4, 172)), '#ffffff', much=.6)
    s.fill('#8f979f', rect(-10, -8, 116, 7), .4); s.fill('#e8e4da', mid(7, -4, 26, 78), .9); s.fill('#d8584a', mid(8.4, 21, 5, 78) + spire(78, 26, 4.4, 5), .8); s.window(mid(5, 22, 3, 78), '#fff0b8', .5); water(s, -4, '#7fa8c4')
    for x, k in ((-164, 1), (-128, .7), (-206, .8)): s.fill('#f7f5ef', f'M{pt(x, -4)}L{pt(x, -4 + 36 * k)}C{pt(x + 11 * k, -4 + 22 * k)} {pt(x + 15 * k, 6 * k - 4)} {pt(x + 16 * k, -4)}Z' + f'M{pt(x - 1.4, -4)}L{pt(x - 1.4, -4 + 30 * k)}L{pt(x - 10 * k, -4)}Z', .2); s.fill('#5f6f86', f'M{pt(x - 12 * k, -5)}L{pt(x + 18 * k, -5)}L{pt(x + 13 * k, -9)}L{pt(x - 9 * k, -9)}Z', .1)
    return s

ALL = [lisbon, amsterdam, brussels, berlin, munich, cologne, vienna, prague, budapest, athens, copenhagen, stockholm, helsinki, reykjavik, edinburgh, dublin, moscow, warsaw, zurich, geneva]
