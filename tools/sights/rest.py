"""Africa, the Gulf, Australia and New Zealand, and the American cities that came last."""
from kit import *
from north import water, flat

def cairo():
    s = Sight('cairo', 'Pyramids of Giza', 30.02, 31.21, 44, 156, glow='#ffc27a'); s.mid = -40
    s.fill('#c9b18c', smooth([(-330, -50), (-300, -6), (-200, 2), (-80, 0), (60, 4), (180, -2), (262, -50)]) + f'L{pt(262, -72)}L{pt(-330, -72)}Z', -.2)
    town(s, -330, -210, 6, 16, '#c9b79a', 12, lit=-.2, skip=4, ends=(60, 60))
    a, b, c = '#e2c48f', '#b8935f', '#f0dcb2'
    def pyramid(x, w, h, m, seed, lit):
        r = random.Random(seed); s.fill(a, poly((x - w, -14), (x + m, -14), (x, h)), lit); s.fill(b, poly((x + m, -14), (x + w, -14), (x, h)), lit * .55)
        for i in range(1, int(h / 5)):
            y = i * 5 - 6; t = (h - y) / (h + 14)
            for k in range(int(3 + 7 * t)):
                q = r.uniform(-1, .98); l = r.uniform(4, 13); xa = x + (m if q > 0 else w) * q * t; xb = xa + l
                if q > 0: xa, xb = x + m * t + (w - m) * t * q * .9, x + m * t + (w - m) * t * q * .9 + l * .5
                if x - w * t < xa and xb < x + w * t: s.draw(b if q <= 0 else '#9a7a4d', .6, line((xa, y), (xb, y)), lit * .5)
    pyramid(-196, 62, 78, 16, 3, .5); pyramid(-22, 108, 156, 30, 1, .95); s.fill(c, poly((-22 - 108 * .235, 156 - 170 * .235), (-22 - 108 * .16, 156 - 170 * .2), (-22 - 108 * .08, 156 - 170 * .225), (-22 + 30 * .1, 156 - 170 * .19), (-22 + 30 * .235, 156 - 170 * .235), (-22, 156)), 1); s.fill('#c9ab78', poly((-22 + 30 * .235, 156 - 170 * .235), (-22 + 108 * .19, 156 - 170 * .2), (-22 + 108 * .21, 156 - 170 * .21), (-22, 156)), .7)
    pyramid(104, 56, 74, 16, 5, .5)
    # The Sphinx looks to the side, as it does from over there.
    X, k = -118, 1.0; f, g = '#d8b67f', '#a8854f'
    s.fill(f, 'M' + smooth([(X + 74, -14), (X + 76, 4), (X + 66, 15), (X + 40, 17), (X + 14, 16), (X + 4, 20), (X + 1, 30), (X - 3, 42), (X - 12, 46), (X - 22, 44), (X - 26, 36), (X - 26, 28), (X - 28, 22), (X - 24, 18), (X - 18, 17), (X - 20, 6), (X - 24, 0), (X - 46, -1), (X - 58, -4), (X - 58, -14)], t=.75)[1:] + 'Z', .9)
    s.fill(g, 'M' + smooth([(X + 1, 30), (X - 3, 42), (X - 12, 46), (X - 14, 36), (X - 12, 24), (X - 18, 17), (X - 16, 4), (X + 6, 2), (X + 8, 14), (X + 3, 20)], t=.7)[1:] + 'Z', .6); s.draw(g, .8, line((X - 12, 42), (X - 1, 38)) + line((X - 13, 37), (X + 0, 33)) + line((X - 13, 32), (X + 2, 28)) + line((X - 14, 27), (X + 4, 22)) + line((X - 25.6, 28), (X - 20, 28)) + line((X - 24, 36), (X - 19.6, 36.4)), .5); s.draw(g, 1, 'M' + smooth([(X + 44, -14), (X + 44, -2), (X + 54, 7), (X + 68, 4), (X + 73, -6)], t=.8)[1:], .45); s.draw(g, .8, line((X - 56, -8), (X - 20, -6)), .5)
    s.fill('#d9bf92', smooth([(-330, -60), (-290, -18), (-190, -10), (-70, -15), (60, -10), (170, -16), (262, -60)]) + f'L{pt(262, -72)}L{pt(-330, -72)}Z', .3)
    for x, y, h, l, k in ((-300, -20, 58, 6, 1.1), (-284, -20, 42, -4, .9), (64, -22, 62, -6, 1.2), (84, -24, 78, 5, 1.3)): palm(s, x, y, h, l, k)
    return s

def marrakesh():
    s = Sight('marrakesh', 'Koutoubia Mosque', 31.63, -7.99, 24, 172, glow='#ffc07a'); s.mid = 0
    s.fill('#b3b6d0', poly((-330, -40), (-316, 42), (-296, 58), (-276, 50), (-250, 82), (-232, 72), (-206, 102), (-186, 88), (-162, 110), (-140, 90), (-116, 98), (-88, 74), (-60, 82), (-24, 62), (20, 70), (60, 58), (110, 66), (160, 40), (210, 26), (262, -40)), -.6); s.fill('#f3f5f9', ''.join(poly(*p) for p in (((-268, 60), (-250, 82), (-232, 72), (-206, 102), (-186, 88), (-162, 110), (-140, 90), (-116, 98), (-96, 81), (-108, 84), (-118, 76), (-130, 84), (-146, 74), (-158, 88), (-170, 78), (-184, 76), (-196, 86), (-210, 80), (-224, 66), (-238, 64), (-248, 70), (-258, 60)), ((-74, 78), (-60, 82), (-42, 72), (-54, 73), (-62, 68)), ((4, 67), (20, 70), (36, 65), (20, 63)))), -.55)
    r = random.Random(5); x = -330; cs = ['#d98f6a', '#cf8260', '#e0a07a', '#c87a58']; i = 0
    while x < 240:
        w = r.uniform(18, 34); h = r.uniform(14, 34) * min(1, (x + 330) / 70 + .5); s.fill(cs[i % 4], rect(x, -20, w, h + 20) + ''.join(rect(x + j * 5, h, 2.6, 2.6) for j in range(int(w / 5))), .25); s.window(''.join(gate(x + 5 + j * 9, y, 3, 5.6) for j in range(int((w - 5) / 9)) for y in range(4, int(h - 7), 11) if r.random() < .7), day=.5); x += w; i += 1
    a, b, w, t = '#dba277', '#ad764f', '#efc79c', '#5fae9f'; X = 4
    s.fill(a, rect(X - 96, -10, 160, 26) + ''.join(poly((X - 96 + j * 8, 16), (X - 90 + j * 8, 16), (X - 93 + j * 8, 20)) for j in range(20)), .7); s.fill('#8c5d40', ''.join(gate(X + q, -10, 9, 19) for q in (-86, -72, -58, -44, -30, 28, 42, 56)), .2); s.window(''.join(gate(X + q, -10, 7, 17) for q in (-86, -72, -58, -44, -30, 28, 42, 56)), day=0)
    s.fill(a, mid(40, -10, 118, X), .97); s.fill(b, rect(X + 8, -10, 12, 118), .7); s.fill(t, mid(40, 97, 8, X), .8); s.fill('#3f8577', rect(X + 8, 97, 12, 8), .6); s.fill(w, mid(41, 95.6, 1.6, X) + mid(41, 105, 1.6, X), .95)
    # Every side of it has different arches.
    s.fill(b, ''.join(gate(X + q, y, 9, 20) for q in (-12, -1) for y in (66,)) + gate(X - 6.4, 34, 14, 22) + gate(X - 6.4, 6, 11, 17), .6); s.fill('#6f4a34', ''.join(gate(X + q, 67, 6, 16) for q in (-12, -1)) + gate(X - 6.4, 35, 9, 17) + gate(X - 6.4, 7, 7, 13), .24); s.window(''.join(gate(X + q, 67, 5, 15) for q in (-12, -1)) + gate(X - 6.4, 35, 7.6, 16) + gate(X - 6.4, 7, 5.6, 12), day=0); s.draw(w, .9, ''.join(arc(X - 17 + j * 5.5, 88, 2.75, 3.6, 180, 0) for j in range(5)) + ''.join(arc(X - 17 + j * 5.5, 60, 2.75, 3.4, 180, 0) for j in range(5)), .8)
    s.fill(a, ''.join(rect(X - 20 + j * 5.6, 107, 3.6, 5) + poly((X - 20 + j * 5.6, 112), (X - 16.4 + j * 5.6, 112), (X - 18.2 + j * 5.6, 115)) for j in range(8)), .95); s.fill(a, mid(20, 107, 28, X), .97); s.fill(b, rect(X + 4, 107, 6, 28), .7); s.fill('#6f4a34', gate(X - 3, 112, 7, 15), .24); s.window(gate(X - 3, 112.6, 5.6, 14), day=0); s.fill(w, mid(21, 131, 1.6, X), .95); s.fill(a, ''.join(poly((X - 10 + j * 5, 135), (X - 6 + j * 5, 135), (X - 8 + j * 5, 139)) for j in range(4)), .95); s.fill(a, dome(X, 135, 7.4, 9), .97); s.fill('#e8b84c', oval(X, 147, 3) + oval(X, 153.4, 2.3) + oval(X, 158.4, 1.7) + rect(X - .5, 143, 1, 24) + spire(X, 160, 1, 11), 1.25)
    for x, y, h, l, k in ((-168, -20, 84, 8, 1.4), (-146, -20, 62, -6, 1.2), (-216, -20, 70, 4, 1.2), (52, -22, 92, 7, 1.5), (76, -22, 66, -4, 1.2), (98, -24, 82, 6, 1.4)): palm(s, x, y, h, l, k)
    trees(s, -330, 262, -28, 24, '#6f9a70', 9, .16); return s

def capetown():
    s = Sight('capetown', 'Table Mountain', -33.93, 18.45, 32, 150, glow='#ffd0a0'); s.mid = -60
    g, gd, rk, rd = '#8fa88c', '#728c74', '#a59d97', '#837b78'
    s.fill(rk, 'M' + '%s' % ''.join(('L' if i else '') + pt(x, y) for i, (x, y) in enumerate([(-330, -40), (-322, 30), (-300, 58), (-288, 92), (-276, 80), (-262, 60), (-250, 66), (-236, 118), (-228, 132), (-196, 134), (-150, 133), (-100, 135), (-56, 133), (-14, 134), (4, 128), (14, 104), (28, 76), (46, 62), (66, 78), (82, 104), (92, 98), (104, 62), (130, 40), (176, 30), (230, 6), (262, -40)])) + 'Z', .12); r = random.Random(4)
    s.fill(rd, ''.join(poly((x, 132 - r.uniform(0, 4)), (x + r.uniform(5, 9), 131), (x + r.uniform(6, 12), 96 + r.uniform(-14, 8)), (x + 2, 88 + r.uniform(-10, 10))) for x in range(-226, 0, 19)) + poly((82, 104), (92, 98), (104, 62), (86, 58)), .06)
    s.fill(g, smooth([(-330, -40), (-318, 14), (-290, 40), (-262, 34), (-232, 74), (-204, 66), (-176, 82), (-148, 70), (-116, 84), (-84, 72), (-54, 82), (-24, 72), (6, 80), (30, 54), (60, 46), (92, 56), (120, 30), (180, 20), (262, -40)], t=.8), .1); s.fill(gd, ''.join('M' + smooth([(x, y), (x + 10, y - 20), (x + 26, y - 50), (x + 8, y - 44), (x - 4, y - 18)], t=.7)[1:] + 'Z' for x, y in ((-224, 72), (-172, 80), (-112, 82), (-50, 80), (8, 76), (76, 50))), .08)
    # The cloud on it that people here call the tablecloth.
    s.fill('#f6f8fb', 'M' + smooth([(-246, 126), (-232, 140), (-206, 146), (-176, 143), (-150, 149), (-116, 144), (-84, 150), (-50, 144), (-22, 147), (4, 139), (16, 122), (10, 108), (2, 118), (-10, 128), (-34, 131), (-60, 124), (-78, 130), (-112, 132), (-134, 122), (-152, 130), (-186, 131), (-212, 128), (-232, 114), (-242, 104)], t=.85)[1:] + 'Z', .14)
    town(s, -330, 262, 8, 22, '#e6e2da', 21, lit=.05, skip=4, ends=(60, 60)); s.fill('#e6e2da', ''.join(rect(x, -10, w, h + 10) for x, w, h in ((-180, 16, 42), (-160, 14, 54), (-140, 18, 38), (-116, 14, 46), (-98, 16, 34))), .02); s.window(''.join(grid(x + 2, 4, int((w - 2) / 3), int((h - 5) / 4.4), 1.4, 2, 3, 4.4, skip=3, seed=x) for x, w, h in ((-180, 16, 42), (-160, 14, 54), (-140, 18, 38), (-116, 14, 46), (-98, 16, 34))), day=.25)
    c, cd, w = '#c9503f', '#983a2e', '#f3ece0'; X = 10; s.fill('#8f8a84', rect(-30, -16, 120, 12), .4)
    P = lambda h0, h1, w0, w1: poly((X - w0, h0), (X + w0, h0), (X + w1, h1), (X - w1, h1))
    s.fill(c, P(-6, 24, 15, 13.6), .95); s.fill(cd, poly((X + 5, -6), (X + 15, -6), (X + 13.6, 24), (X + 4.6, 24)), .7); s.fill(w, mid(30, 23, 2.6, X), 1); s.fill(c, P(25, 50, 12.4, 11.4), .95); s.fill(cd, poly((X + 4.4, 25), (X + 12.4, 25), (X + 11.4, 50), (X + 4, 50)), .7); s.fill(w, mid(26, 49, 2.4, X), 1); s.fill(c, P(51, 68, 10.6, 10), .95); s.fill(cd, poly((X + 4, 51), (X + 10.6, 51), (X + 10, 68), (X + 3.6, 68)), .7); s.fill('#fbf6ea', oval(X - 1, 59.6, 6.4), 1.2); s.dial(X - 1, 59.6, 5.6); s.fill(w, mid(24, 67, 2.4, X), 1)
    s.fill(w, gate(X - 1, -6, 8, 18) + gate(X - 1, 29, 7, 14), .95); s.window(gate(X - 1, -6, 5.6, 16) + gate(X - 1, 30, 4.8, 12), day=.7); s.fill('#5f6a78', poly((X - 12, 69), (X + 12, 69), (X, 92)), .4); s.fill('#434c59', poly((X + 3.6, 69), (X + 12, 69), (X, 92)), .3); s.draw('#5f6a78', .9, line((X, 91), (X, 100)), .5)
    water(s, -12, '#7fa8bd'); s.fill('#f4f1ea', f'M{pt(-88, -14)}L{pt(-88, 14)}C{pt(-78, 4)} {pt(-75, -6)} {pt(-75, -13)}Z' + f'M{pt(-89.4, -13)}L{pt(-89.4, 9)}L{pt(-97, -13)}Z', .2); s.fill('#5f6f86', poly((-98, -14), (-73, -14), (-77, -17.6), (-95, -17.6)), .1); return s

def nairobi():
    s = Sight('nairobi', 'Nairobi National Park', -1.29, 36.82, 30, 124, glow='#ffc07a'); s.mid = -120
    s.fill('#a7b6bd', smooth([(-330, -40), (-300, 14), (-240, 26), (-170, 20), (-90, 28), (0, 20), (90, 26), (180, 14), (262, -40)]), -.6)
    for x, w, h, t in ((-256, 20, 56, 1), (-234, 22, 78, 2), (-210, 20, 64, 3), (-186, 22, 92, 4), (-134, 22, 72, 6), (-112, 24, 98, 7), (-88, 20, 60, 8), (-66, 18, 44, 9)): block(s, x, w, h, '#9fb0c6', poly((x - w / 2, h), (x + w / 2, h), (x - w / 2, h + 8)) if t == 7 else dome(x, h, w / 2, 5) if t == 2 else '', seed=t, lit=-.45)
    # The round tower with a roof like a saucer.
    X = -160; s.fill('#c49a78', mid(21, -20, 116, X), .3); s.fill('#97714f', ''.join(rect(X - 9.6 + i * 3.4, 4, 1.2, 88) for i in range(6)), .2); s.window(grid(X - 8.2, 6, 6, 20, 1.5, 2.2, 3.4, 4.3, skip=4, seed=5), day=.1); s.fill('#c49a78', poly((X - 10, 94), (X + 10, 94), (X + 18, 102), (X - 18, 102)) + mid(37, 102, 4, X) + mid(9, 106, 5, X), .35); s.draw('#c49a78', 1.1, line((X, 110), (X, 123)), .4); s.beacon(X, 123, 1)
    s.fill('#c2b27a', smooth([(-330, -60), (-296, -10), (-200, -2), (-90, -6), (30, -2), (140, -8), (262, -60)]) + f'L{pt(262, -72)}L{pt(-330, -72)}Z', .1)
    # Acacias, and somebody who's as tall as they are.
    tr, lf, ld = '#6f5844', '#7f9a5c', '#647d49'
    def acacia(x, y, h, w):
        s.draw(tr, w * .05, line((x, y), (x + w * .02, y + h * .45)), .2); s.draw(tr, w * .034, line((x + w * .02, y + h * .42), (x - w * .3, y + h * .84)) + line((x + w * .02, y + h * .44), (x + w * .28, y + h * .86)) + line((x + w * .02, y + h * .44), (x - w * .06, y + h * .88)) + line((x - w * .1, y + h * .6), (x - w * .4, y + h * .78)), .2)
        s.fill(lf, ''.join('M' + smooth([(x + (a - b) * w, y + c * h), (x + (a - b * .5) * w, y + (c + .13) * h), (x + (a + b * .4) * w, y + (c + .14) * h), (x + (a + b) * w, y + c * h), (x + a * w, y + (c - .035) * h)], True, .8)[1:] for a, b, c in ((-.3, .3, .78), (.26, .34, .82), (-.04, .36, .87))), .22); s.fill(ld, ''.join('M' + smooth([(x + (a - b) * w, y + c * h), (x + a * w, y + (c + .045) * h), (x + (a + b) * w, y + c * h), (x + a * w, y + (c - .035) * h)], True, .8)[1:] for a, b, c in ((-.3, .29, .78), (.26, .33, .82))), .16)
    acacia(64, -14, 118, 132); acacia(-292, -10, 54, 66)
    o, p = '#dba75a', '#94613a'
    def giraffe(x, y, k, flip):
        q = lambda pts: [(x + (-a if flip else a) * k, y + b * k) for a, b in pts]
        s.fill('#c4924c', poly(*q([(9, 0), (12, 0), (13, 24), (8.6, 24)])) + poly(*q([(-13, 0), (-10, 0), (-8, 24), (-13, 24)])), .3)
        s.fill(o, smooth(q([(-17, 36), (-14, 42), (-4, 44), (6, 49), (12, 56), (17, 72), (21, 88), (23, 93), (27, 94), (35, 89), (36, 86.4), (33, 85.4), (27, 86.4), (25.4, 82), (23.6, 66), (20, 48), (17, 36), (14, 27), (4, 23), (-10, 24), (-16, 29)]), True, .7), .5); s.fill(o, poly(*q([(13, 0), (16, 0), (17, 32), (12, 32)])) + poly(*q([(-17, 0), (-14, 0), (-12, 32), (-17, 32)])), .5)
        s.fill(p, ''.join(smooth(q([(a - r_, b), (a, b + r_ * .9), (a + r_, b + .4), (a + .3, b - r_ * .9)]), True, .5) for a, b, r_ in ((-12, 37, 2.2), (-6.6, 39.6, 2.3), (-1, 38, 2.4), (-10, 31, 2.3), (-4, 32.6, 2.4), (2.4, 32, 2.3), (4.4, 41, 2.3), (8.6, 35, 2.4), (13.6, 38, 2.2), (11, 45.4, 2.2), (15.4, 50, 2), (15, 57, 1.9), (18.6, 62, 1.8), (18.4, 69, 1.7), (20.8, 75, 1.5), (21, 82, 1.4), (14.6, 24, 1.3), (-14.6, 24, 1.3), (-5, 27, 1.9), (6, 27.6, 1.9))), .4); s.draw(p, .9 * k, line(*q([(22.6, 92), (21.4, 97.6)])) + line(*q([(24.6, 93), (24, 98.4)])) + line(*q([(-17, 36), (-20, 26), (-19.4, 20)])), .4); s.fill('#3a2c22', oval(*q([(27, 91)])[0], .7 * k) + ''.join(poly(*q([(a, 0), (a + 3, 0), (a + 2.9, 2.4), (a + .1, 2.4)])) for a in (13, 9, -17, -13)), .2); s.fill(p, smooth(q([(21, 91), (16.6, 92.6), (17.6, 89.6)]), True, .5), .4)
    giraffe(-22, -18, 1.12, False); giraffe(-92, -14, .74, True)
    r = random.Random(3); s.fill('#a59a5f', ''.join(poly((x, -30), (x + 1.4, -30), (x + r.uniform(-3, 4), -30 + r.uniform(9, 19))) for x in range(-320, 240, 3)) + rect(-330, -72, 592, 46), .14); return s

def sydney():
    s = Sight('sydney', 'Harbour Bridge', -33.87, 151.21, 36, 152, glow='#ffdfae'); s.mid = -60
    for x, w, h, t in ((56, 20, 96, 1), (78, 24, 128, 2), (102, 22, 108, 3), (126, 24, 140, 4), (150, 22, 92, 5)): block(s, x, w, h, '#93a9c6', dome(x, h, w / 2, 6) if t == 3 else poly((x - w / 2, h), (x + w / 2, h), (x + w / 2, h + 9)) if t == 2 else '', seed=t, lit=-.4)
    c = '#c9a45a'; s.fill('#b6a27c', mid(4, 60, 68, 66), .35); s.fill(c, poly((59, 124), (73, 124), (77.5, 131), (54.5, 131)), .5); s.fill('#5f564a', mid(23, 131, 5, 66), .2); s.window(mid(21, 131.8, 3.4, 66), '#ffdc9a', .3); s.fill(c, mid(25, 136, 3, 66) + mid(19, 139, 4, 66) + mid(8, 143, 4, 66), .6); s.draw(c, 1, line((66, 146), (66, 170)), .5); s.beacon(66, 170, 1)
    town(s, -330, -240, 10, 26, '#b6c3cf', 23, lit=-.2, skip=4, ends=(50, 40)); trees(s, -330, -230, -8, 20, '#7fa283', 6, .1); trees(s, 20, 262, -8, 18, '#7fa283', 7, .1)
    m, md = '#5d6b7a', '#47535f'; C, H = -104, 118.0
    up = lambda t: 72 + (152 - 72) * (1 - abs(t) ** 2.1); lo = lambda t: 8 + (134 - 8) * (1 - t * t)
    N = 28; U = [(C + H * (2 * i / N - 1), up(2 * i / N - 1)) for i in range(N + 1)]; L = [(C + H * (2 * i / N - 1), lo(2 * i / N - 1)) for i in range(N + 1)]
    s.draw(md, .9, ''.join(line((x, 48), (x, y)) for x, y in L[4:-4]), .5); s.draw(m, 1.2, ''.join(line(u, l) for u, l in zip(U, L)) + ''.join(line(U[i], L[i + 1]) if i < N / 2 else line(U[i + 1], L[i]) for i in range(N)), .7); s.draw(m, 3.2, line_(U) + line_(L), .85)
    s.fill(m, rect(-330, 41, 592, 7), .75); s.draw(md, .9, ''.join(line((x, 36), (x + 5, 41)) + line((x + 5, 41), (x + 10, 36)) for x in range(-330, 150, 10)) + line((-330, 36), (150, 36)), .5)
    a, b = '#dccbab', '#ac9a7a'
    for q in (-1, 1):
        for d in (0, 24): x = C + q * (H + 7 + d); s.fill(a, poly((x - 9, -14), (x + 9, -14), (x + 7.4, 78), (x - 7.4, 78)), .9); s.fill(b, poly((x + 2.6, -14), (x + 9, -14), (x + 7.4, 78), (x + 2, 78)), .64); s.fill(a, mid(17.6, 76, 3, x) + mid(13, 79, 5, x), .97); s.fill('#6f6350', gate(x - 1, 52, 4, 13), .24); s.window(gate(x - 1, 52.4, 3, 12), day=0)
    s.light(bulbs([(-330, 49), (150, 49)], 12, .9) + ''.join(oval(x, y + 1, .8) for x, y in U[::2]), '#ffe2ad'); s.beacon(C, 154, 1.4)
    water(s, -10, '#6f9fbf')
    # A ferry on its way to Manly.
    x = -128; s.fill('#3f7a5f', poly((x - 34, -8), (x + 36, -8), (x + 30, -17), (x - 28, -17)), .5); s.fill('#f3e7c4', rect(x - 27, -8, 54, 7) + rect(x - 20, -1, 40, 6.4) + rect(x - 11, 5.4, 8, 4), .7); s.window(''.join(rect(x - 25 + i * 5.2, -6.4, 3.4, 3.8) for i in range(10)) + ''.join(rect(x - 18 + i * 5.2, .6, 3.4, 3.4) for i in range(7)), day=.7); s.fill('#3f7a5f', rect(x + 5, 5.4, 5.4, 8), .5); s.fill('#e8b84c', rect(x + 5, 10.6, 5.4, 2.8), .6); s.fill('#f4f8fa', smooth([(x - 60, -16), (x - 40, -13.6), (x - 26, -16.6), (x + 34, -16.4), (x + 46, -14.6), (x + 54, -17), (x, -18.6)], True, .8), .2); return s

def melbourne():
    s = Sight('melbourne', 'Flinders Street Station', -37.815, 144.965, 34, 128, glow='#ffd08a'); s.mid = -10
    for x, w, h, t in ((-292, 24, 98, 1), (-264, 24, 140, 2), (-236, 26, 116, 3), (-206, 24, 168, 4), (-178, 26, 128, 5), (-148, 22, 104, 6), (72, 24, 122, 7), (98, 26, 150, 8), (124, 24, 110, 9)): block(s, x, w, h, '#93a9c6', poly((x - w / 2, h), (x + w / 2, h), (x - w / 2, h + 9)) if t == 2 else rect(x - .7, h, 1.4, 20) if t == 8 else '', seed=t, lit=-.4)
    s.fill('#d9b45f', mid(24, 154, 12, -206), .3)
    a, b, w, d, g = '#e3b352', '#b4853a', '#f4e4bd', '#6b5844', '#5f9a84'; X = 10
    s.fill(a, rect(-330, -8, 292, 46), .85); s.fill('#a8503c', rect(-330, -8, 292, 12), .5); s.fill(w, rect(-330, 37, 292, 3) + rect(-330, 14, 292, 1.8), 1); s.fill('#6f7c88', poly((-330, 40), (-40, 40), (-46, 48), (-330, 48)), .3); s.fill(d, ''.join(gate(x, 17, 7, 16) for x in range(-322, -44, 12)) + ''.join(gate(x, -8, 9, 18) for x in range(-318, -44, 18)), .22); s.window(''.join(gate(x, 17.4, 5.6, 15) for x in range(-322, -44, 12)) + ''.join(gate(x, -8, 7.6, 17) for x in range(-318, -44, 18)), day=0)
    # The other end has a tower, too.
    x = -236; s.fill(a, mid(24, 38, 34, x), .9); s.fill(b, rect(x + 4, 38, 8, 34), .64); s.fill(w, mid(27, 71, 2.6, x), 1); s.fill('#fbf6ea', oval(x, 60, 7.4), 1.2); s.dial(x, 60, 6.6); s.fill(g, dome(x, 73.6, 11, 14) + mid(3, 86, 6, x), .7)
    s.fill(a, mid(104, -8, 58, X), .95); s.fill(b, rect(X + 24, -8, 28, 58), .64); s.fill(w, mid(107, 49, 3, X), 1)
    for q in (-42, 42): s.fill(a, mid(22, 48, 26, X + q), .95); s.fill(b, rect(X + q + 4, 48, 7, 26), .64); s.fill(w, mid(25, 73, 2.6, X + q), 1); s.fill(d, gate(X + q, 52, 8, 17), .24); s.window(gate(X + q, 52.4, 6.4, 16), day=0); s.fill(g, dome(X + q, 75.6, 10.4, 13) + mid(2.6, 88, 5, X + q), .75); s.fill('#437a66', f'M{pt(X + q + 1, 88.6)}C{pt(X + q + 8, 87)} {pt(X + q + 10.4, 82)} {pt(X + q + 10.4, 75.6)}L{pt(X + q + 4.4, 75.6)}C{pt(X + q + 5, 82)} {pt(X + q + 4, 86)} {pt(X + q + 1, 88.6)}Z', .5)
    s.fill(w, f'M{pt(X - 31, 26)}' + arc(X, 26, 31, 31, 180, 0, start='L') + 'Z', 1); s.fill(d, arc(X, 28, 27, 27, 180, 0) + 'Z', .24); s.window(arc(X, 28, 26, 26, 180, 0) + 'Z', '#ffcf7f', .5); s.draw(w, 1.4, ''.join(line((X + 9 * math.cos(math.radians(q)), 28 + 9 * math.sin(math.radians(q))), (X + 26 * math.cos(math.radians(q)), 28 + 26 * math.sin(math.radians(q)))) for q in range(20, 180, 20)) + arc(X, 28, 9, 9, 180, 0), 1)
    # The clocks above the entrance, under which everybody meets.
    s.fill('#a8503c', mid(66, -8, 28, X), .6); s.fill(d, ''.join(rect(X + q - 6, -8, 12, 19) for q in (-22, -7.4, 7.4, 22)), .24); s.window(''.join(rect(X + q - 5, -8, 10, 18) for q in (-22, -7.4, 7.4, 22)), day=.3); s.fill(w, mid(70, 11.4, 1.6, X) + mid(70, 20, 1.8, X), 1); s.fill('#fbf6ea', ''.join(oval(X + q, 16.2, 3.6) for q in (-28, -20, -12, -4, 4, 12, 20, 28)), 1.2)
    for q in (-28, -20, -12, -4, 4, 12, 20, 28): s.dial(X + q, 16.2, 3)
    s.fill(w, mid(46, 52, 9, X), .97); s.fill(a, mid(44, 60, 14, X), .95); s.fill(b, rect(X + 8, 60, 14, 14), .64); s.fill(w, mid(48, 73, 3, X), 1); s.window(''.join(gate(X - 17 + i * 6.8, 61, 4, 10) for i in range(6)), day=.3); s.fill(g, dome(X, 76, 24, 28), .82); s.fill('#437a66', f'M{pt(X + 4, 104)}C{pt(X + 18, 101)} {pt(X + 24, 90)} {pt(X + 24, 76)}L{pt(X + 12, 76)}C{pt(X + 13, 90)} {pt(X + 10, 100)} {pt(X + 2, 104)}Z', .5); s.draw(w, 1, ''.join(f'M{pt(X + q, 76)}C{pt(X + q, 91)} {pt(X + q * .6, 100)} {pt(X + q * .2, 104)}' for q in (-20, -10, 0, 10, 20)), .8); s.fill(w, mid(9, 103, 8, X), 1); s.window(mid(5, 104, 5.4, X), day=.4); s.fill(g, dome(X, 111, 5, 6) + mid(1.2, 116, 11, X), .8)
    flat(s, -7, '#9ea6b0', .25)
    # A tram.
    x = -122; s.fill('#3f7a5f', f'M{pt(x - 44, -18)}L{pt(x + 44, -18)}L{pt(x + 44, 6)}C{pt(x + 40, 11)} {pt(x - 40, 11)} {pt(x - 44, 6)}Z', .6); s.fill('#f1dfae', rect(x - 44, -7, 88, 11), .8); s.window(''.join(rect(x - 41 + i * 9.4, -5.6, 7.6, 8.4) for i in range(9)), '#ffe7b0', .8); s.fill('#2f3947', oval(x - 24, -18, 4) + oval(x + 24, -18, 4) + oval(x - 15, -18, 4) + oval(x + 33, -18, 4), .1); s.draw('#2f3947', .8, line((x + 6, 9.6), (x + 22, 26)) + line((-330, 26), (262, 26)), .1); return s

def auckland():
    s = Sight('auckland', 'Sky Tower', -36.85, 174.763, 32, 210, glow='#a9d8ff'); s.mid = 6
    s.fill('#8fa9a8', smooth([(-330, -40), (-312, 8), (-286, 14), (-250, 34), (-214, 58), (-196, 62), (-188, 58), (-180, 62), (-162, 58), (-124, 34), (-86, 14), (-40, 8), (40, 8), (160, 6), (262, -40)], t=.8), -.45)
    for x, w, h, t in ((-66, 22, 62, 1), (-42, 24, 88, 2), (-18, 20, 74, 3), (48, 24, 96, 4), (74, 26, 80, 5), (102, 24, 104, 6), (128, 22, 72, 7)): block(s, x, w, h, '#93abc6', poly((x - w / 2, h), (x + w / 2, h), (x + w / 2, h + 7)) if t == 4 else '', seed=t, lit=-.35)
    town(s, -120, 220, 10, 30, '#a3b8cc', 45, lit=-.1, skip=4, ends=(50, 50))
    a, b, g = '#dfe4ea', '#aeb7c4', '#6fa3a8'; X = 14
    s.fill(a, f'M{pt(X - 10, -20)}C{pt(X - 6.4, 10)} {pt(X - 5.4, 50)} {pt(X - 5, 118)}L{pt(X + 5, 118)}C{pt(X + 5.4, 50)} {pt(X + 6.4, 10)} {pt(X + 10, -20)}Z', .95); s.fill(b, f'M{pt(X + 1.6, -20)}L{pt(X + 1.4, 118)}L{pt(X + 5, 118)}C{pt(X + 5.4, 50)} {pt(X + 6.4, 10)} {pt(X + 10, -20)}Z', .66); s.fill(a, ''.join(poly((X + q * 5, 0), (X + q * 17, -20), (X + q * 13, -20), (X + q * 5, -6)) for q in (-1, 1)), .8)
    s.fill(b, poly((X - 5, 112), (X + 5, 112), (X + 15, 122), (X - 15, 122)), .8); s.fill(g, mid(33, 122, 5, X), .5); s.window(mid(31, 122.8, 3.4, X), '#cfeaff', .3); s.fill(a, mid(36, 127, 2.4, X), 1); s.fill(g, mid(30, 129.4, 5, X), .5); s.window(mid(28, 130.2, 3.4, X), '#cfeaff', .3); s.fill(a, mid(33, 134.4, 2.2, X), 1); s.fill(g, mid(25, 136.6, 5, X), .5); s.window(mid(23, 137.4, 3.4, X), '#cfeaff', .3); s.fill(a, mid(27, 141.6, 2, X) + poly((X - 9, 143.6), (X + 9, 143.6), (X + 5.4, 151), (X - 5.4, 151)), 1); s.light(rect(X - 18, 127, 36, 1.4) + rect(X - 16.5, 134.4, 33, 1.3) + rect(X - 13.5, 141.6, 27, 1.3), '#8fd0ff')
    s.fill(a, poly((X - 3.4, 151), (X + 3.4, 151), (X + 2.4, 176), (X - 2.4, 176)) + poly((X - 1.6, 176), (X + 1.6, 176), (X + .5, 209), (X - .5, 209)), 1); s.fill(b, ''.join(mid(8.4 - i * .7, 155 + i * 6, 1.4, X) for i in range(4)), .8); s.beacon(X, 209, 1.3)
    water(s, -8, '#6f9fb8')
    for x, k, c in ((-206, 1.5, '#f7f5ef'), (-158, 1.1, '#f7f5ef'), (-110, 1.7, '#e8705a'), (-246, .9, '#f7f5ef')): s.fill('#f7f5ef', f'M{pt(x, -10)}L{pt(x, -10 + 38 * k)}C{pt(x + 11 * k, -10 + 24 * k)} {pt(x + 15 * k, 8 * k - 10)} {pt(x + 16 * k, -8)}Z', .3); s.fill(c, f'M{pt(x - 1.4, -8)}L{pt(x - 1.4, -10 + 32 * k)}C{pt(x - 5 * k, -10 + 18 * k)} {pt(x - 9 * k, 4 * k - 8)} {pt(x - 12 * k, -8)}Z', .35); s.fill('#4f627c', f'M{pt(x - 14 * k, -9)}L{pt(x + 19 * k, -9)}L{pt(x + 14 * k, -9 - 4 * k)}L{pt(x - 10 * k, -9 - 4 * k)}Z', .1)
    return s

def atlanta():
    s = Sight('atlanta', 'Bank of America Plaza', 33.755, -84.39, 34, 206, glow='#ffc27a'); s.mid = 4
    s.wheel(-222, 38, 40, 20, '#eef1f5', '#6fa8e0'); s.fill('#c9d1db', poly((-222, 38), (-240, -20), (-236, -20), (-221, 34)) + poly((-222, 38), (-204, -20), (-208, -20), (-223, 34)), .3)
    for x, w, h, t in ((-300, 24, 74, 1), (-274, 22, 58, 2), (-160, 26, 92, 3), (-132, 22, 74, 5), (-40, 22, 86, 8), (54, 24, 118, 9), (82, 24, 88, 10), (108, 24, 104, 11)): block(s, x, w, h, '#93a9c6', poly((x - w / 2, h), (x + w / 2, h), (x + w / 2, h + 9)) if t == 5 else '', seed=t, lit=-.4)
    # A tower with a copper pyramid, and one that's round.
    X = -96; s.fill('#b8a596', mid(26, -20, 128, X), .3); s.fill('#8f7d70', rect(X + 4.6, -20, 8.4, 128), .2); s.window(grid(X - 11, 3, 8, 24, 1.4, 2.2, 2.8, 4.3, skip=4, seed=31), day=.1); s.fill('#6fa08e', poly((X - 13, 108), (X, 108), (X, 134)), .7); s.fill('#4f7f6f', poly((X, 108), (X + 13, 108), (X, 134)), .5); s.draw('#6fa08e', .9, line((X, 133), (X, 143)), .7)
    X = -62; s.fill('#7f97b5', mid(23, -20, 146, X) + mid(26, 120, 9, X) + mid(5, 126, 8, X), .1); s.fill('#637a98', rect(X + 3.6, -20, 7.9, 146), .1); s.window(grid(X - 9.6, 3, 7, 27, 1.5, 2.2, 2.8, 4.3, skip=4, seed=32), day=.1); s.window(mid(24, 122.4, 3.4, X), '#ffe0a8', .3)
    # The tallest one: its top is a lattice, and glows at night.
    a, b, g = '#a9806f', '#7f5c50', '#e0a45f'; X = 8
    s.fill(a, poly((X - 19, -20), (X, -20), (X, 150), (X - 19, 150)), .4); s.fill(b, poly((X, -20), (X + 19, -20), (X + 19, 150), (X, 150)), .25); s.fill('#c29a88', ''.join(rect(X + q, -20, 1.2, 170) for q in (-19, -12.6, -6.4, -.6, 5.6, 12, 17.8)), .35); s.window(''.join(grid(X + q, 3, 2, 33, 1.5, 2.3, 2.7, 4.3, skip=3, seed=int(q + 40)) for q in (-17.4, -11, -4.8, 1.2, 7.4, 13.6)), day=.12)
    s.fill(a, mid(33, 150, 4, X), .6); s.fill(g, poly((X - 16, 154), (X, 154), (X, 192)), .55); s.fill('#b87c45', poly((X, 154), (X + 16, 154), (X, 192)), .4); s.draw('#f6dcae', .8, ''.join(line((X - 16 + i * 2.67, 154 + i * 6.33), (X + 16 - i * 2.67, 154 + i * 6.33)) for i in range(6)) + ''.join(line((X + q, 154), (X, 192)) for q in (-16, -8, 0, 8, 16)), .9); s.light(poly((X - 16, 154), (X + 16, 154), (X, 192)), '#ffb45f', much=.5); s.light(''.join(line((X - 16 + i * 2.67, 154 + i * 6.33), (X + 16 - i * 2.67, 154 + i * 6.33)) for i in range(6)), '#ffe6bd', 1); s.fill('#f0d6a4', poly((X - 1, 190), (X + 1, 190), (X + .4, 205), (X - .4, 205)), .9); s.beacon(X, 205, 1.2)
    # The Capitol's gold dome.
    X = -186; s.fill('#ece6d8', mid(60, -10, 26, X) + mid(22, 16, 12, X) + mid(18, 28, 9, X), .5); s.fill('#c2bcae', ''.join(rect(X - 27 + i * 6, -8, 2, 20) for i in range(10)), .35); s.fill('#e3b04c', dome(X, 37, 9.4, 12) + mid(3, 48, 5, X) + spire(X, 53, 1.4, 5), 1.1); s.fill('#b8853a', f'M{pt(X + 1, 49)}C{pt(X + 7, 48)} {pt(X + 9.4, 43)} {pt(X + 9.4, 37)}L{pt(X + 4, 37)}C{pt(X + 5, 43)} {pt(X + 4, 47)} {pt(X + 1, 49)}Z', .8)
    trees(s, -330, 262, -16, 38, '#6f9a70', 3, .14); trees(s, -330, 262, -34, 32, '#5f8a62', 8, .12); return s

def dallas():
    s = Sight('dallas', 'Reunion Tower', 32.78, -96.8, 36, 178, glow='#a9c4ff'); s.mid = 10
    for x, w, h, t in ((-300, 24, 72, 1), (-272, 26, 104, 2), (-122, 24, 98, 5), (-94, 26, 120, 6), (-66, 22, 82, 7), (60, 24, 70, 8), (88, 26, 92, 9), (114, 22, 62, 10)): block(s, x, w, h, '#93a9c6', f'M{pt(x - w / 2, h)}C{pt(x - w / 2, h + 8)} {pt(x - 4, h + 12)} {pt(x, h + 12)}C{pt(x + 4, h + 12)} {pt(x + w / 2, h + 8)} {pt(x + w / 2, h)}Z' if t == 6 else '', seed=t, lit=-.4)
    # The one with green lines all along its edges.
    X = -156; s.fill('#6f8aa8', mid(38, -20, 172, X) + mid(26, 150, 14, X) + mid(14, 162, 12, X), .1); s.fill('#546c88', rect(X + 7, -20, 12, 172) + rect(X + 5, 150, 8, 14), .1); s.window(grid(X - 16, 3, 12, 34, 1.4, 2.2, 2.7, 4.3, skip=5, seed=33), day=.1); s.light(line((X - 19, -10), (X - 19, 152), (X + 19, 152), (X + 19, -10)) + line((X - 13, 152), (X - 13, 164), (X + 13, 164), (X + 13, 152)) + line((X - 7, 164), (X - 7, 174), (X + 7, 174), (X + 7, 164)), '#5fffa8', 1.3, .9)
    X = -216; s.fill('#7fa3b8', poly((X - 20, -20), (X + 20, -20), (X + 20, 86), (X + 2, 140), (X - 20, 108)), .1); s.fill('#5f8299', poly((X + 2, 140), (X + 20, 86), (X + 20, -20), (X + 6, -20), (X + 6, 90)), .1); s.window(grid(X - 17, 3, 12, 19, 1.4, 2.2, 2.7, 4.3, skip=5, seed=34), day=.1)
    a, b = '#d3cfc8', '#a39f99'; X = 10
    for q, w in ((-11, 5), (11, 5), (0, 8)): s.fill(a, mid(w, -20, 126, X + q), .9); s.fill(b, rect(X + q + w * .1, -20, w * .4, 126), .62)
    s.fill(a, ''.join(mid(28, y, 2.4, X) for y in (20, 54, 88)), .8)
    # A ball of lights.
    Y, R = 126, 27; s.fill('#5f6d80', oval(X, Y, R - 5), .15); s.fill('#c9ced6', rect(X - R + 4, Y - 3, 2 * R - 8, 2.4) + rect(X - R + 5, Y + 6, 2 * R - 10, 2.2) + rect(X - R + 6, Y - 11, 2 * R - 12, 2.2), .6); s.window(rect(X - R + 6, Y - .6, 2 * R - 12, 6.4) + rect(X - R + 7, Y - 8.8, 2 * R - 14, 5.6), '#ffdc9a', .25)
    s.draw('#dfe4ea', .8, ''.join(f'M{pt(X, Y + R)}C{pt(X + q * 1.34, Y + R * .6)} {pt(X + q * 1.34, Y - R * .6)} {pt(X, Y - R)}' for q in (-R, -R * .6, -R * .2, R * .2, R * .6, R)) + ''.join(arc(X, Y + R * math.sin(math.radians(u)), R * math.cos(math.radians(u)), R * .16 * math.cos(math.radians(u)), 180, 360) for u in (-60, -36, -12, 12, 36, 60)), .7)
    s.light(''.join(oval(X + R * math.cos(math.radians(u)) * math.sin(math.radians(v)), Y + R * math.sin(math.radians(u)) - R * .1 * math.cos(math.radians(u)) * math.cos(math.radians(v)), 1.35) for u in (-72, -54, -36, -18, 0, 18, 36, 54, 72) for v in range(-80, 81, 20)), '#cfe0ff'); s.draw('#dfe4ea', .9, line((X, Y + R), (X, Y + R + 12)), .7); s.beacon(X, Y + R + 12, 1.1)
    trees(s, -330, 262, -24, 28, '#86a37a', 4, .12); return s

def denver():
    s = Sight('denver', 'Colorado State Capitol', 39.74, -104.99, 36, 152, glow='#ffd48a'); s.mid = 0
    s.fill('#9db0cb', poly((-330, -40), (-316, 46), (-300, 60), (-282, 54), (-256, 88), (-240, 80), (-214, 108), (-196, 98), (-176, 118), (-156, 104), (-134, 112), (-112, 90), (-90, 98), (-64, 78), (-36, 88), (-8, 70), (24, 80), (56, 66), (86, 74), (124, 52), (170, 44), (220, 18), (262, -40)), -.62); s.fill('#f3f6fa', ''.join(poly(*p) for p in (((-272, 67), (-256, 88), (-240, 80), (-214, 108), (-196, 98), (-176, 118), (-156, 104), (-134, 112), (-116, 94), (-126, 96), (-138, 90), (-148, 96), (-160, 88), (-174, 98), (-186, 86), (-198, 88), (-212, 90), (-224, 80), (-238, 72), (-250, 76), (-262, 66)), ((-103, 93.5), (-90, 98), (-74, 86), (-86, 87), (-94, 84)), ((-50, 83), (-36, 88), (-20, 78), (-34, 78)), ((10, 76), (24, 80), (40, 73), (26, 73)))), -.58); s.fill('#7f9a94', smooth([(-330, -40), (-300, 26), (-240, 40), (-170, 34), (-90, 44), (0, 36), (90, 40), (180, 22), (262, -40)]), -.3)
    for x, w, h, t in ((-284, 24, 72, 1), (-256, 26, 98, 2), (-228, 24, 84, 3), (-164, 24, 104, 5), (-136, 26, 86, 6), (-108, 22, 66, 7), (92, 24, 60, 8), (118, 24, 78, 9)): block(s, x, w, h, '#93a9c6', '', seed=t, lit=-.4)
    X = -196; s.fill('#a3806f', rect(X - 16, -20, 32, 132) + f'M{pt(X - 16, 112)}C{pt(X - 14, 126)} {pt(X - 2, 130)} {pt(X + 6, 126)}C{pt(X + 13, 122)} {pt(X + 16, 116)} {pt(X + 16, 110)}Z', .15); s.window(grid(X - 13.6, 3, 10, 25, 1.4, 2.2, 2.8, 4.3, skip=4, seed=35), day=.1)
    w, sh, d, g = '#d9d9d6', '#abaeb2', '#737c88', '#e9b84f'; X = 6
    s.fill(w, rect(X - 92, -8, 184, 36), .85); s.fill(sh, rect(X + 30, -8, 62, 36), .66); s.fill(w, rect(X - 94, 27, 188, 3.4) + rect(X - 92, 9, 184, 1.8), 1); s.window(''.join(rect(X + q, y, 3.6, 9.6) for q in list(range(-86, -28, 9)) + list(range(33, 88, 9)) for y in (-5, 14)), day=.55)
    s.fill(w, mid(54, -8, 46, X), .95); s.fill(sh, ''.join(rect(X - 21 + i * 8, 0, 3, 28) for i in range(6)), .5); s.fill(w, poly((X - 29, 38), (X + 29, 38), (X, 51)) + mid(60, 30, 3, X), 1); s.window(''.join(rect(X - 16.6 + i * 8, 1, 3, 11) for i in range(5)), day=.3); s.fill(w, ''.join(mid(66 - i * 5, -12 + i * 2.6, 2.7, X) for i in range(4)), .6)
    s.fill(w, mid(42, 46, 13, X) + mid(36, 59, 25, X), .97); s.fill(sh, rect(X + 8, 46, 13, 13) + rect(X + 7, 59, 11, 25), .68); s.fill(sh, ''.join(rect(X - 16.4 + i * 5.2, 61, 2.4, 20) for i in range(7)), .5); s.window(''.join(rect(X - 13.6 + i * 5.2, 62, 2.2, 16) for i in range(6)), day=.3); s.fill(w, mid(40, 83, 3, X) + mid(31, 86, 11, X), 1); s.window(''.join(gate(X - 11 + i * 5.5, 87, 2.8, 8) for i in range(5)), day=.3); s.fill(w, mid(34, 96, 2.4, X), 1)
    s.fill(g, f'M{pt(X - 15, 98)}C{pt(X - 15, 112)} {pt(X - 10, 122)} {pt(X - 4, 126)}L{pt(X + 4, 126)}C{pt(X + 10, 122)} {pt(X + 15, 112)} {pt(X + 15, 98)}Z', 1.2); s.fill('#b98632', f'M{pt(X + 4, 126)}C{pt(X + 10, 122)} {pt(X + 15, 112)} {pt(X + 15, 98)}L{pt(X + 6, 98)}C{pt(X + 6.4, 110)} {pt(X + 5, 120)} {pt(X + 1, 126)}Z', .8); s.draw('#c9973f', .7, ''.join(f'M{pt(X + q, 98)}C{pt(X + q, 112)} {pt(X + q * .7, 121)} {pt(X + q * .28, 126)}' for q in (-10, -5, 0, 5)), .9); s.fill(w, mid(8, 125, 10, X), 1); s.window(''.join(gate(X + q, 126, 2, 7) for q in (-2, 2)), '#fff0c4', .3); s.fill(g, dome(X, 135, 3.8, 5) + mid(1, 139, 7, X) + oval(X, 147.4, 1.8), 1.25); s.light(oval(X, 147.4, 1.8), '#fff0c4')
    trees(s, -330, -78, -14, 30, '#86a889', 5, .12); trees(s, 92, 262, -14, 28, '#86a889', 6, .12); flat(s, -10, '#8fb981', .12); return s

ALL = [cairo, marrakesh, capetown, nairobi, sydney, melbourne, auckland, atlanta, dallas, denver]
