"""The rest of Asia."""
from kit import *

def osaka():
    s = Sight('osaka', 'Osaka Castle', 34.69, 135.50, 22, 176, glow='#ffd9a0')
    town(s, -330, 260, 26, 66, '#90a4bf', 41, skip=4, ends=(120, 120))
    stone, sd = '#c9c0b0', '#a29888'
    s.fill(stone, f'M{pt(-76, -72)}C{pt(-66, -10)} {pt(-55, 24)} {pt(-52, 44)}L{pt(52, 44)}C{pt(55, 24)} {pt(66, -10)} {pt(76, -72)}Z', .75); s.fill(sd, f'M{pt(20, -72)}L{pt(20, 44)}L{pt(52, 44)}C{pt(55, 24)} {pt(66, -10)} {pt(76, -72)}Z', .55)
    r = random.Random(4); s.draw('#8e8474', .5, ''.join(line((x, y), (x + r.uniform(5, 11), y + r.uniform(-.6, .6))) + line((x, y), (x + r.uniform(-1, 1), y + 5)) for y in range(-6, 42, 6) for x in range(-52, 46, 12)), .3)
    white, wd, green, gold = '#f3f1ea', '#cfd0cd', '#5f9c86', '#e6bd55'
    y = 44
    for i, (w, h, half_, ridge, k) in enumerate(((46, 13, 54, 37, 11), (37, 11, 45, 30, 10), (30, 10, 38, 24, 9), (24, 9, 31, 17.6, 8), (17.6, 13, 27, 11, 13))):
        top = i == 4
        s.fill('#2f3238' if top else white, mid(w * 2, y, h + 1.6), .5 if top else .95); s.fill('#24272d' if top else wd, rect(w * .36, y, w * .64, h + 1.6), .4 if top else .7)
        m = [8, 6, 5, 4, 3][i]; e = 9 if top else 4; s.window(''.join(rect(-w + e + j * (2 * w - 2 * e) / m + 1, y + h * .3, (2 * w - 2 * e) / m - 2.6, h * .42) for j in range(m)), '#ffdf9f', .5)
        if top: s.fill(gold, mid(w * 2 + .6, y + h * .82, 1.1) + mid(w * 2 + .6, y + 1, .9) + ''.join(oval(x, y + h * .5, 1.7, 1.3) for x in (-13, 13)), 1)
        s.fill(green, hanok(0, y + h, half_, ridge, k, 3.6, 1.2), .72)
        if i in (0, 2): s.fill(white, poly((-13, y + h + 1.2), (13, y + h + 1.2), (0, y + h + 12)), .9); s.fill(green, poly((-16.4, y + h + .6), (0, y + h + 14.6), (16.4, y + h + .6), (12.6, y + h + .6), (0, y + h + 11.2), (-12.6, y + h + .6)), .8); s.fill(gold, oval(0, y + h + 4.6, 1.5), 1)
        if i == 1:
            for q in (-19, 19): s.fill(white, poly((q - 7, y + h + 1), (q + 7, y + h + 1), (q, y + h + 8)), .9); s.fill(green, poly((q - 9.6, y + h + .4), (q, y + h + 10), (q + 9.6, y + h + .4), (q + 6.8, y + h + .4), (q, y + h + 7), (q - 6.8, y + h + .4)), .8)
        s.fill(gold, ''.join(oval(q * half_ * .985, y + h + 4, 1.1) for q in (-1, 1)), .9); y += h + k
    for q in (-1, 1): s.fill(gold, smooth([(q * 10.6, y - .6), (q * 12.6, y + 2), (q * 11.6, y + 7.4), (q * 9.6, y + 3), (q * 8.4, y - .6)], True), 1.1)
    r = random.Random(6)
    for x, k in ((-118, 1), (-92, .8), (-150, .9), (92, .9), (122, 1), (-196, .8), (-228, .9)): s.fill('#f1b9cb', ''.join(oval(x + r.uniform(-13, 13) * k, 16 + r.uniform(-7, 12) * k, r.uniform(7, 11) * k, r.uniform(6, 9) * k) for _ in range(9)), .3)
    land(s, [(-330, -60), (-270, -10), (-200, 6), (-100, 9), (0, 5), (100, 9), (180, 2), (250, -30), (300, -60)], '#7fae8c', .1, 1.5, 3)
    return s

def kyoto():
    s = Sight('kyoto', 'Yasaka Pagoda', 35.01, 135.768, 14, 190, glow='#ffc484')
    land(s, [(-330, -60), (-290, 6), (-246, 44), (-206, 66), (-160, 80), (-110, 72), (-64, 86), (-10, 78), (50, 90), (110, 70), (170, 40), (230, -10), (270, -60)], '#7ea59b', -.35, 2.6, 8)
    # Roofs of old houses.
    r = random.Random(9); x = -300
    while x < 230:
        w = r.uniform(30, 50); h = r.uniform(16, 30) * min(1, (x + 330) / 60, (260 - x) / 60)
        s.fill('#7d604f', rect(x - 2, -72, w + 2, 72 + h - 14), .22); s.fill('#8c6c58', rect(x + 3, -72, w - 6, 72 + h), .3); s.window(''.join(rect(x + 6 + i * 5.2, h - 9, 3.4, 6) for i in range(int((w - 10) / 5.2))), '#ffc987', .3); s.fill('#5d6672', hanok(x + w / 2, h, w / 2 + 2, w * .34, 8, 1.6, 1.2), .3); x += w * .92
    y = pagoda(s, 0, 8, ((19, 14, 38, 9), (17, 12, 35, 8.6), (15.4, 11.6, 32.6, 8.4), (14, 11, 30.4, 8.2), (12.6, 11, 29, 12)), '#59626d', '#7d5745', '#b58d6b', .8, 3.6)
    s.fill('#b58a4e', mid(6, y - 1, 3), .9); s.draw('#b58a4e', 1.2, line((0, y), (0, y + 38)), .9); s.fill('#c79a58', ''.join(oval(0, y + 6 + i * 3.1, 3.4 - i * .16, .95) for i in range(9)) + oval(0, y + 36, 1.7, 2.2), .9)
    return s

def sapporo():
    s = Sight('sapporo', 'Sapporo TV Tower', 43.062, 141.354, 18, 190, glow='#ffb48c')
    m = [(-330, -60), (-290, 10), (-250, 52), (-216, 78), (-184, 70), (-148, 92), (-110, 76), (-70, 58), (-20, 66), (40, 48), (100, 58), (160, 30), (220, -14), (270, -60)]
    land(s, m, '#8ba6c2', -.5); s.fill('#f2f6fb', smooth([(-236, 62), (-216, 78), (-184, 70), (-148, 92), (-110, 76), (-92, 67)]) + 'L' + 'L'.join(pt(x, y) for x, y in ((-104, 62), (-118, 70), (-132, 60), (-146, 74), (-160, 60), (-176, 66), (-190, 58), (-206, 68), (-220, 56))) + 'Z', -.3)
    town(s, -320, 240, 20, 44, '#a2b1c4', 51, skip=4)
    red, rd = '#cf5a3e', '#a94430'
    O = [(0, 36), (20, 27), (44, 19.6), (70, 14.4), (96, 11.4)]; I = [(0, 26), (20, 18.6), (44, 12), (70, 6.8), (96, 3.4)]
    for q in (-1, 1):
        cuts = [0, 11, 22, 33, 44, 54, 64, 74, 85, 96]
        for a, b in zip(cuts, cuts[1:]):
            xa, xb, ya, yb = at_(O, a), at_(I, a), at_(O, b), at_(I, b); s.fill(red if q < 0 else rd, poly((q * xa, a), (q * xb, a), (q * yb, b), (q * ya, b)), .95); mm = ((xa + xb + ya + yb) / 4, (a + b) / 2)
            def tri(p, u, e=.3):
                g = ((p[0] + u[0] + mm[0]) / 3, (p[1] + u[1] + mm[1]) / 3); return poly(*[(q * (v[0] + (g[0] - v[0]) * e), v[1] + (g[1] - v[1]) * e) for v in (p, u, mm)])
            s.parts.append(('h', '#000000', 0, 0, tri((xa, a), (xb, a)) + tri((ya, b), (yb, b)) + tri((xa, a), (ya, b)) + tri((xb, a), (yb, b))))
    for h in (44, 74): s.fill(red, rect(-at_(I, h), h, 2 * at_(I, h), 1.6), .9)
    s.fill('#d5dae1', mid(48, -10, 26), .5); s.window(grid(-22, 1, 13, 3, 2, 2.4, 3.4, 4.6), day=.35)
    # The clock that everybody in town looks at.
    s.fill('#23262c', mid(30, 57, 14), .15); s.draw('#e8c46a', .8, 'M' + pt(-15, 57) + 'L' + pt(15, 57) + 'L' + pt(15, 71) + 'L' + pt(-15, 71) + 'Z', .6); s.digits = [(0, 64, 26, 8.6)]
    s.fill('#58a08c', both((11, 96), (15.4, 99), (15.4, 110), (13, 112)), .95); s.fill('#3f7f6e', poly((4, 96), (11, 96), (15.4, 99), (15.4, 110), (13, 112), (4, 112)), .7); s.window(mid(30, 101, 3) + mid(30, 105.6, 3), '#fff0cc', .6)
    lattice(s, 7.6, 3.2, 112, 152, 8, red); s.fill('#eceff2', mid(8.6, 151, 3), .9)
    for a, b, x, y, c in ((154, 163, 2.3, 2, '#eceff2'), (163, 172, 1.8, 1.5, red), (172, 181, 1.2, .9, '#eceff2'), (181, 190, .7, .3, red)): s.fill(c, both((x, a), (y, b)), .9)
    s.beacon(0, 190, 1.3)
    r = random.Random(3); s.fill('#eef3f9', smooth([(-330, -60), (-260, -6), (-180, 4), (-90, 0), (0, 3), (90, 0), (180, 4), (240, -20), (290, -60)]) + f'L{pt(290, -72)}L{pt(-330, -72)}Z', .2)
    return s

def fukuoka():
    s = Sight('fukuoka', 'Fukuoka Tower', 33.59, 130.39, 18, 200, glow='#9cc7ff')
    land(s, [(-330, -60), (-280, 4), (-240, 28), (-200, 24), (-160, 38), (-120, 26), (-60, 14), (0, 8), (60, -20), (120, -60)], '#7da596', -.3, 1.8, 3)
    town(s, -290, -40, 18, 46, '#98abc4', 61, skip=4); town(s, 40, 200, 16, 40, '#98abc4', 62, skip=4)
    s.fill('#cfd5dc', mid(50, -10, 22), .6); s.window(grid(-22, 1, 14, 2, 2, 3, 3.3, 5), day=.35)
    s.fill('#8fb7dd', poly((-11, 10), (-3, 10), (-3, 134), (-11, 126)), .9); s.fill('#c4dcf2', poly((-3, 10), (3.4, 10), (3.4, 134), (-3, 134)), 1.1); s.fill('#6a96c4', poly((3.4, 10), (11, 10), (11, 126), (3.4, 134)), .75)
    s.draw('#eaf3fb', .4, ''.join(line((-11, y), (11, y)) for y in range(16, 126, 5)) + line((-7, 10), (-7, 130)) + line((7.2, 10), (7.2, 130)), .8); s.window(rect(-10.4, 113, 20.8, 3) + rect(-10.4, 118.4, 20.8, 3), '#fff0cc', .4)
    s.light(poly((-3, 12), (3.4, 12), (3.4, 132), (-3, 132)), '#a8d2ff', much=.45); s.light(''.join(poly((0, y + 5), (4.4, y), (0, y - 5), (-4.4, y)) for y in range(26, 108, 14)), '#ffffff', much=.7)
    lattice(s, 3.6, 1.5, 134, 172, 7, '#e8ebef'); s.fill('#d8584a', both((1.5, 172), (1.1, 182)), .8); s.fill('#eceff2', both((1.1, 182), (.7, 191)), .8); s.fill('#d8584a', both((.7, 191), (.3, 200)), .8); s.beacon(0, 200, 1.4); s.beacon(0, 172, 1)
    return s

def beijing():
    s = Sight('beijing', 'Temple of Heaven', 39.90, 116.40, 30, 172, glow='#ffc27c')
    land(s, [(-330, -60), (-280, 0), (-230, 30), (-180, 46), (-130, 34), (-70, 44), (0, 34), (70, 44), (130, 30), (190, 0), (250, -60)], '#93adb8', -.6, 1.4, 4)
    trees(s, -300, 240, 10, 22, '#6d9480', 5, .12)
    m, md = '#ece8df', '#c6c1b6'
    for w, y, h in ((92, -10, 22), (78, 12, 11), (65, 23, 11)):
        s.fill(m, mid(w * 2, y, h), .9); s.fill(md, rect(w * .4, y, w * .6, h), .7); s.fill('#d8d3c8', mid(w * 2 + 3, y + h - 1.4, 1.6), 1); s.fill(m, ''.join(rect(-w + j * 6.4, y + h, 1.5, 3.4) for j in range(int(w * 2 / 6.4) + 1)) + mid(w * 2, y + h + 2.6, .9), .9); s.draw('#aaa596', .5, line((-w, y + h * .45), (w, y + h * .45)), .4)
    s.fill('#b9b4a8', poly((-13, -10), (13, -10), (9, 36), (-9, 36)), .8); s.draw('#97928a', .5, ''.join(line((-12.4 + i * .07, y), (12.4 - i * .07, y)) for i, y in enumerate(range(-6, 36, 3))), .4)
    blue, bd, red, teal, gold = '#3f66ad', '#2f4f8c', '#b9473a', '#3c948b', '#e8bb52'
    y = 34
    for w, h, r, k, n_ in ((43, 25, 58, 19, 4), (32, 11, 45, 17, 3), (22, 10, 33, 25, 2)):
        s.fill(red, mid(w * 2, y, h), .85); s.fill('#8f342b', rect(w * .4, y, w * .6, h), .6); q = max(5, int(w / 4)); s.window(''.join(rect(-w + 2 + j * (2 * w - 2) / q, y + 2, (2 * w - 2) / q - 2.2, h * .55) for j in range(q)), '#ffc670', .35); s.fill(gold, ''.join(rect(-w + .3 + j * (2 * w - 2) / q, y, 1.3, h) for j in range(q + 1)), .9); s.fill(teal, mid(w * 2 + 5, y + h - 4, 4.4), .95); s.fill(gold, mid(w * 2 + 6, y + h - .4, 1), 1)
        nx = 6 if n_ == 2 else {4: 32, 3: 22}[n_]
        L = [(r, y + h), (r * .985, y + h + 2), ((r + nx) * (.56 if n_ == 2 else .54), y + h + k * .42), (nx + (r - nx) * .27 if n_ == 2 else nx + 4, y + h + k * .72), (nx, y + h + k)]
        s.fill(blue, 'M' + pt(-L[0][0], L[0][1]) + 'L' + smooth([(-a, b) for a, b in L[1:]], t=.9)[1:] + 'L' + smooth([(a, b) for a, b in reversed(L[1:])], t=.9)[1:] + 'L' + pt(*L[0]) + 'Z', .8); s.fill(bd, 'M' + pt(r * .3, y + h) + 'L' + pt(nx * .3, y + h + k) + 'L' + smooth([(a, b) for a, b in reversed(L[1:])], t=.9)[1:] + 'L' + pt(*L[0]) + 'Z', .6)
        s.draw('#6f92cf', .45, ''.join(line((r * f, y + h + 1.2), (nx * f, y + h + k)) for f in (-.85, -.65, -.45, -.25, 0, .25, .45, .65, .85)), .6); s.fill(gold, mid(r * 2, y + h - .2, 1.2), 1); y += h + k
    s.fill(gold, both((4.6, y - 1), (3, y + 2)) + oval(0, y + 5, 4.2, 4) + both((1.4, y + 8), (.2, y + 15)), 1.2)
    return s

def shanghai():
    s = Sight('shanghai', 'Oriental Pearl Tower', 31.23, 121.47, 32, 208, glow='#e58bff')
    town(s, -330, 230, 22, 62, '#93a6c2', 71, skip=4, ends=(110, 80))
    # Shanghai Tower, the one with the hole in it, and Jin Mao.
    g = '#8199ba'
    s.fill(g, f'M{pt(-131, -72)}L{pt(-129, 60)}C{pt(-128, 110)} {pt(-124, 150)} {pt(-119, 172)}L{pt(-110, 178)}C{pt(-106, 150)} {pt(-103, 100)} {pt(-101, -72)}Z', -1); s.draw('#a9bdd8', .6, smooth([(-124, 4), (-114, 60), (-111, 120), (-115, 170)]), -1); s.window(grid(-126.4, 8, 8, 32, 1.2, 1.9, 2.8, 4.2, skip=5, seed=3), day=0)
    s.fill('#8ba2c1', poly((-92, -72), (-92, 40), (-86, 138), (-74, 138), (-70, 40), (-70, -72)), -1); s.parts.append(('h', '#000000', 0, 0, poly((-84.6, 126), (-75.6, 126), (-76.6, 135), (-83.6, 135)))); s.window(grid(-88.6, 8, 5, 26, 1.2, 1.9, 2.9, 4.2, skip=5, seed=4), day=0)
    s.fill('#7f94b2', poly((-62, -72), (-62, 44), (-59.4, 46), (-59.4, 76), (-57, 78), (-57, 98), (-54.6, 100), (-54.6, 110), (-52, 118), (-50, 134), (-48, 118), (-45.4, 110), (-45.4, 100), (-43, 98), (-43, 78), (-40.6, 76), (-40.6, 46), (-38, 44), (-38, -72)), -1); s.window(grid(-57.6, 8, 6, 20, 1.1, 1.8, 2.8, 4.2, skip=5, seed=6), day=0); s.light(poly((-54.6, 101), (-45.4, 101), (-48, 118), (-50, 132), (-52, 118)), '#ffdf9e', much=.9)
    st, sd, pk, pd, pl = '#d4d9e0', '#a8b1bd', '#c74c78', '#9b3259', '#e98fae'
    # Three legs, three columns, and the pearls on them.
    for q in (-1, 1): s.fill(st if q < 0 else sd, poly((q * 34, -20), (q * 39, -20), (q * 8.6, 50), (q * 4.4, 50)), .8)
    for x, c in ((-6.4, st), (0, '#c0c7d0'), (6.4, sd)): s.fill(c, mid(3.4, -20, 146, x), .9)
    s.draw('#8f9aa8', .5, ''.join(line((-8, y), (8, y)) for y in range(60, 122, 8)), .5)
    def pearl(y, r, w=0):
        s.fill(pk, oval(0, y, r), 1.0); s.fill(pd, f'M{pt(r * .2, y + r * .98)}' + arc(0, y, r, r, 78, -78, start='L')[0:] + f'C{pt(r * .62, y - r * .5)} {pt(r * .62, y + r * .5)} {pt(r * .2, y + r * .98)}Z', .75); s.fill(pl, oval(-r * .38, y + r * .4, r * .28, r * .22), 1.2)
        if w: s.fill(st, mid(r * 2.06, y - 1.2, 2.4), 1); s.window(mid(r * 1.98, y - .7, 1.4), '#ffe9f4', .5); s.draw(pl, .4, ''.join(line((-math.sqrt(r * r - d * d), y + d), (math.sqrt(r * r - d * d), y + d)) for d in (-r * .6, -r * .3, r * .3, r * .6)), .9)
    for y in (68, 80, 92, 104): pearl(y, 4.6)
    pearl(46, 17.6, 1); pearl(128, 14.4, 1)
    s.fill(st, both((3.4, 142), (2.6, 158)), .9); pearl(161, 5); s.fill(st, both((1.9, 165), (1.5, 180)), .9); s.fill(pk, both((1.5, 172), (1.4, 178)), .9); s.fill(sd, both((1, 180), (.3, 208)), .8); s.beacon(0, 208, 1.3)
    s.light(oval(0, 46, 17), '#ff7ad0', much=.28); s.light(oval(0, 128, 14), '#ff7ad0', much=.28); s.light(''.join(oval(x, y, .6) for x in (-6.4, 0, 6.4) for y in range(-16, 126, 6)), '#bfe0ff', much=.8)
    trees(s, -300, 220, -10, 12, '#7a9f8c', 9, .1)
    return s

def hongkong():
    s = Sight('hongkong', 'Victoria Harbour', 22.31, 114.17, 26, 168, glow='#a9d0ff')
    land(s, [(-330, -60), (-300, 20), (-262, 66), (-220, 92), (-180, 84), (-140, 112), (-100, 128), (-62, 118), (-20, 98), (24, 106), (66, 84), (110, 62), (160, 30), (210, -20), (250, -60)], '#7f9fa6', -.3, 2, 8)
    r = random.Random(5); x = -318
    while x < 236:
        w = r.uniform(8, 14); e = min(1, (x + 330) / 70, (250 - x) / 60); h = r.uniform(34, 92) * e
        block(s, x + w / 2, w, h, r.choice(('#8fa3bf', '#9badc7', '#859ab8')), seed=int(x), lit=-.6, skip=3); x += w + r.uniform(-1, 1)
    # Two IFC, the Bank of China, and Central Plaza.
    q = -88; s.fill('#9ab2cf', poly((q - 11, -72), (q - 11, 112), (q - 9.6, 128), (q - 7.4, 142), (q - 4.4, 150), (q + 4.4, 150), (q + 7.4, 142), (q + 9.6, 128), (q + 11, 112), (q + 11, -72)), .1); s.window(grid(q - 9, 6, 7, 30, 1.2, 1.9, 2.75, 4.2, skip=3, seed=8), day=.06); s.light(poly((q - 7.4, 142), (q - 4.4, 150), (q + 4.4, 150), (q + 7.4, 142)), '#ffffff', much=.7)
    b = 6; w = 14
    s.fill('#7fa0c8', poly((b - w, -72), (b + w, -72), (b + w, 78), (b, 104), (b, 140), (b - 2, 140), (b - w, 112)), .3); s.fill('#a9c4e2', poly((b - w, -72), (b, -72), (b, 140), (b - 2, 140), (b - w, 112)), .4); s.fill('#5f82ad', poly((b, 40), (b + w, 56), (b + w, 78), (b, 104)), .3)
    X = ''.join(line((b - w, y), (b, y + 28)) + line((b, y), (b - w, y + 28)) for y in (-4, 24, 52, 80)) + ''.join(line((b, y), (b + w, y + 28)) + line((b + w, y), (b, y + 28)) for y in (-4, 24)) + line((b, 52), (b + w, 78)) + line((b - w, 112), (b - w, -40)) + line((b, 140), (b, -40)) + line((b + w, 78), (b + w, -40)) + line((b - w, 112), (b, 140))
    s.draw('#eef4fb', 1, X, .8); s.light(X, '#ffffff', 1, much=.85); s.draw('#eef4fb', .9, line((b - 5, 132), (b - 5, 168)) + line((b - 1, 140), (b - 1, 168)), .8); s.beacon(b - 5, 168, 1.1)
    c = 66; s.fill('#b09a78', poly((c - 11, -72), (c + 11, -72), (c + 11, 108), (c, 124), (c - 11, 108)), .2); s.fill('#93805f', poly((c + 1, -72), (c + 11, -72), (c + 11, 108), (c, 124)), .15); s.window(grid(c - 9, 6, 7, 23, 1.2, 1.9, 2.75, 4.2, skip=3, seed=11), day=.06); s.draw('#d9c9a8', 1, line((c, 122), (c, 146)), .8); s.light(poly((c - 8, 110), (c + 8, 110), (c, 122)), '#ffcf7a', much=.9)
    s.fill('#a9c6d8', smooth([(-330, -60), (-270, 6), (-180, 13), (0, 14), (120, 11), (200, -8), (260, -60)]) + f'L{pt(260, -72)}L{pt(-330, -72)}Z', .06)
    # A junk with red sails.
    j = -164; s.fill('#6b4a3b', poly((j - 26, 24), (j - 30, 32), (j - 21, 28.6), (j + 18, 28.6), (j + 29, 34), (j + 22, 20), (j - 20, 20)), .3)
    for x, h, w in ((-14, 40, 17), (6, 52, 21), (22, 32, 11)): s.fill('#cf4b3c', f'M{pt(j + x - w * .5, 32)}L{pt(j + x + w * .44, 31)}C{pt(j + x + w * .74, 31 + h * .5)} {pt(j + x + w * .5, 31 + h * .86)} {pt(j + x + 1, 31 + h)}C{pt(j + x - w * .3, 31 + h * .7)} {pt(j + x - w * .5, 31 + h * .3)} {pt(j + x - w * .5, 32)}Z', .7); s.draw('#9c3227', .6, ''.join(line((j + x - w * .46, 32 + h * f), (j + x + w * (.56 - f * .3), 31.4 + h * f)) for f in (.18, .36, .54, .72)), .4); s.draw('#6b4a3b', .8, line((j + x, 28), (j + x, 33 + h)), .3)
    return s

def taipei():
    s = Sight('taipei', 'Taipei 101', 25.04, 121.55, 18, 208, glow='#4aa8ff')
    land(s, [(-330, -60), (-290, 14), (-250, 50), (-206, 66), (-160, 56), (-112, 74), (-64, 62), (-16, 48), (40, 58), (90, 66), (140, 44), (190, 6), (240, -60)], '#7fa79b', -.45, 2.6, 6)
    town(s, -330, 240, 16, 42, '#9aabc3', 81, skip=4)
    a, b, li = '#86b5b0', '#638f8d', '#b4d6d1'
    s.fill(a, both((25, -30), (19.6, 40), (19.6, 43)), .5); s.fill(b, poly((4, -30), (25, -30), (19.6, 40), (19.6, 43), (4, 43)), .35); s.window(grid(-16, 0, 12, 8, 1.4, 2, 2.75, 4.8, skip=3, seed=2), '#dff6ee', .25)
    y = 43
    for i in range(8):
        h = 13.4; w0, w1 = 14.6 - i * .16, 18.2 - i * .2
        s.fill(a, both((w0, y), (w1, y + h - 1.4), (w1, y + h)), .55); s.fill(b, poly((3.4, y), (w0, y), (w1, y + h - 1.4), (w1, y + h), (3.4, y + h)), .38); s.fill(li, mid(w1 * 2 + 1.2, y + h - 1.6, 1.6), .9); s.draw('#cfe6e2', .35, ''.join(line((w0 * f, y + .6), (w1 * f, y + h - 1.8)) for f in (-.8, -.6, -.4, -.2, 0, .2, .4, .6, .8)), .5); s.fill('#d9c27a', oval(0, y + h - 2.4, 1.5), .9)
        s.window(''.join(rect(-w0 + 1.4 + j * 2.9, y + 2.4 + q * 3, 1.4, 1.5) for q in range(3) for j in range(int((2 * w0 - 2) / 2.9)) if (j * 7 + q * 5 + i * 3) % 4), '#e9fff8', .2); s.light(mid(w1 * 2 + 1.2, y + h - 1.6, 1.6), 'lamp'); s.light(both((w0, y), (w1, y + h - 1.4)), 'lamp', much=.16); y += h
    s.fill(a, both((11.4, y), (10, y + 6), (8.4, y + 6.6), (7.4, y + 14)), .6); s.fill(b, poly((2, y), (11.4, y), (10, y + 6), (8.4, y + 6.6), (7.4, y + 14), (2, y + 14)), .4); s.light(both((11.4, y), (10, y + 6), (8.4, y + 6.6), (7.4, y + 14)), 'lamp', much=.75)
    y += 14; s.fill(li, both((4.6, y), (4, y + 10), (3, y + 11)), .8); s.fill('#c9d3d6', both((1.9, y + 11), (1.3, y + 26), (.3, 208)), .9); s.light(both((4.4, y), (3.8, y + 10), (1.9, y + 11), (1.3, y + 26), (.3, 206)), 'lamp', much=.8); s.beacon(0, 208, 1.3)
    return s

def bangkok():
    s = Sight('bangkok', 'Wat Arun', 13.75, 100.51, 30, 190, glow='#ffc566')
    town(s, -330, 240, 20, 58, '#a6b3c4', 91, skip=4, ends=(120, 70))
    a, b, c, g = '#e9e2d2', '#c3b9a4', '#d2a98f', '#e2b24c'
    trees(s, -300, 240, 4, 18, '#6f9a7c', 6, .12)
    def prang(cx, y, k, top, lit):
        L = [(56, 0), (54, 5), (46, 7), (44, 14), (37, 16), (35, 24), (28, 27), (26, 36), (20.4, 39), (18.4, 50), (14.6, 54), (12.6, 66), (11.8, 74), (12.2, 84), (11.4, 98), (9.0, 111), (5.6, 120), (2.2, 126)]
        s.fill(a, poly(*[(cx + x * k, y + v * k) for x, v in L], *[(cx - x * k, y + v * k) for x, v in reversed(L)]), lit); s.fill(b, poly(*[(cx + x * k, y + v * k) for x, v in L], *[(cx + x * k * .3, y + v * k) for x, v in reversed(L)]), lit * .72)
        for v, w in ((5, 54), (14, 44.6), (24, 35.8), (36, 26.8), (50, 19), (66, 13.4)): s.fill(c, mid(w * 2.04 * k, y + v * k - .7 * k, 1.5 * k, cx), lit); s.fill(g, ''.join(oval(cx + w * k * (-1 + 2 * (j + .5) / max(3, int(w / 4))), y + (v - 3.6) * k, .85 * k) for j in range(max(3, int(w / 4)))), lit)
        s.draw(b, .5 * k, ''.join(line((cx - x * k * .96, y + v * k), (cx + x * k * .96, y + v * k)) for v, x in ((78, 12), (84, 12.2), (90, 12), (96, 11.6), (102, 10.7), (108, 9.6), (114, 7.8))) + ''.join(line((cx + f * 12 * k, y + 72 * k), (cx + f * 7.4 * k, y + 113 * k)) for f in (-.66, -.33, 0, .33, .66)), lit * .5)
        s.fill('#6d5a45', gate(cx, y + 53 * k, 7 * k, 11 * k), .2); s.window(gate(cx, y + 53 * k, 5.4 * k, 10 * k), '#ffce7a', .0); s.fill(g, both((1.3 * k, 0), (.7 * k, top * k)).replace('M', 'M') if False else poly((cx - 1.3 * k, y + 125 * k), (cx + 1.3 * k, y + 125 * k), (cx + .5 * k, y + (125 + top) * k), (cx - .5 * k, y + (125 + top) * k)), lit)
        s.draw(g, .9 * k, ''.join(line((cx, y + v * k), (cx - w * k, y + (v + 3.6) * k), (cx - w * k, y + (v + 7) * k)) + line((cx, y + v * k), (cx + w * k, y + (v + 3.6) * k), (cx + w * k, y + (v + 7) * k)) for v, w in ((129, 4.4), (134, 3))), lit)
    prang(-66, 2, .56, 18, .7); prang(66, 2, .56, 18, .7); prang(0, -4, 1.22, 20, 1)
    s.fill('#9fc0cf', smooth([(-330, -60), (-260, 0), (-150, 6), (0, 7), (130, 4), (200, -14), (260, -60)]) + f'L{pt(260, -72)}L{pt(-330, -72)}Z', .06)
    # A long-tail boat.
    s.fill('#7b5a45', smooth([(-214, 12), (-206, 6.6), (-180, 5), (-150, 6), (-132, 12), (-121, 21), (-129, 15), (-140, 11.4), (-180, 10), (-206, 11.4)], True), .3); s.fill('#d66a4e', poly((-198, 17), (-154, 17), (-157, 21), (-195, 21)), .4); s.draw('#7b5a45', .8, ''.join(line((x, 10), (x, 18)) for x in (-192, -176, -160)), .2)
    return s

def singapore():
    s = Sight('singapore', 'Marina Bay Sands', 1.30, 103.84, 26, 150, glow='#c9b8ff')
    town(s, -330, -80, 40, 104, '#8fa4c2', 101, skip=3, ends=(60, 70)); s.wheel(-196, 74, 48, 28, '#dfe6ee', '#bcd2ea'); s.fill('#c9d1db', poly((-196, 74), (-214, -30), (-209, -30), (-195, 70)) + poly((-196, 74), (-178, -30), (-183, -30), (-197, 70)), .5)
    a, b, g = '#dfe5ec', '#aab6c5', '#8fb0d2'
    for x in (-84, -14, 56):
        # Two slabs that lean against each other.
        L = lambda t: 5 * (1 - t) ** 2
        s.fill(b, smooth([(x + 9 + 13 * (1 - v / 118) ** 2.2, v) for v in range(-60, 119, 12)]) + 'L' + smooth([(x + 22 + 3 * (1 - v / 118) ** 2, v) for v in range(118, -61, -12)])[1:] + 'Z', .5)
        s.fill(a, smooth([(x - 20 - 7 * (1 - v / 118) ** 2, v) for v in range(-60, 119, 12)]) + 'L' + smooth([(x + 8 - 5 * (1 - v / 118) ** 2, v) for v in range(118, -61, -12)])[1:] + 'Z', .7)
        s.draw(g, .6, ''.join(line((x - 20 - 6.4 * (1 - v / 118) ** 2, v), (x + 7.4 - 5 * (1 - v / 118) ** 2, v)) for v in range(-4, 116, 5)), .5); s.window(''.join(rect(x - 18 + j * 3.4 - 5 * (1 - v / 118) ** 2, v + 1.2, 1.9, 2.4) for v in range(1, 112, 5) for j in range(7) if (j * 13 + v * 7) % 10 > 2), '#ffe2ae', .16)
    s.fill(a, smooth([(-112, 121.6), (-60, 119), (0, 118.4), (60, 119.4), (100, 122.6), (112, 127), (96, 129.4), (0, 128.4), (-100, 128.4), (-116, 126)], True, .8), 1); s.fill(b, smooth([(-112, 121.6), (-60, 119), (0, 118.4), (60, 119.4), (100, 122.6), (112, 127), (100, 125.4), (0, 122.4), (-100, 123.6)], True, .8), .7)
    r = random.Random(4); s.fill('#6fa07f', ''.join(oval(x + r.uniform(-1, 1), 130.6, r.uniform(2.4, 4), r.uniform(1.8, 3.2)) for x in range(-100, 92, 7)), .5); s.light(rect(-108, 124.4, 210, 1), '#e6d8ff', much=.9)
    # The museum that looks like a flower.
    f = -48
    for i, (d, h) in enumerate(((-26, 26), (-18, 34), (-9, 39), (0, 41), (9, 39), (18, 34), (26, 26))): s.fill('#f0f2f5' if i % 2 else '#d3dae3', smooth([(f + d * .2 - 3, 6), (f + d * .7 - 5, 6 + h * .5), (f + d, 6 + h), (f + d * .7 + 6, 6 + h * .5), (f + d * .2 + 3, 6)], True, .8), .8)
    s.fill('#9fbfd0', smooth([(-330, -60), (-260, 6), (-150, 12), (0, 13), (130, 10), (200, -10), (260, -60)]) + f'L{pt(260, -72)}L{pt(-330, -72)}Z', .08)
    return s

def kualalumpur():
    s = Sight('kualalumpur', 'Petronas Towers', 3.15, 101.70, 24, 206, glow='#e7ecff')
    land(s, [(-330, -60), (-280, 6), (-230, 34), (-180, 44), (-130, 32), (-80, 40), (-20, 26), (60, 34), (130, 18), (200, -20), (250, -60)], '#86ab9f', -.5, 2, 4); town(s, -330, 240, 22, 66, '#94a7c1', 111, skip=4, ends=(120, 70))
    # The other tower, on its hill.
    k = -172; s.fill('#b9c3cf', poly((k - 3.6, -20), (k + 3.6, -20), (k + 2.2, 104), (k - 2.2, 104)), .2); s.fill('#c9d2dc', poly((k - 2.4, 104), (k + 2.4, 104), (k + 10, 113), (k + 10, 119), (k + 5, 123), (k - 5, 123), (k - 10, 119), (k - 10, 113)), .3); s.window(mid(19, 114, 3, k), '#ffe9bd', .4); s.fill('#d8584a', poly((k - 1.6, 123), (k + 1.6, 123), (k + .4, 156), (k - .4, 156)), .3); s.beacon(k, 156, 1)
    a, b, c = '#dbe2ea', '#a3b0bf', '#8fa0b4'
    for q in (-1, 1):
        x = q * 21 - 6
        L = [(12.6, -60), (12.6, 92), (11.2, 94), (11.2, 122), (9.4, 124), (9.4, 141), (7.4, 143), (7.4, 156), (5, 158), (5, 166), (2.9, 170)]
        s.fill(a, poly(*[(x + w, y) for w, y in L], *[(x - w, y) for w, y in reversed(L)]), .95); s.fill(b, poly(*[(x + w, y) for w, y in L], *[(x + w * .3, y) for w, y in reversed(L)]), .7); s.fill(c, ''.join(mid(2 * w, y, h, x) for w, y, h in ((12.7, 90, 1.6), (11.3, 120, 1.5), (9.5, 139, 1.4), (7.5, 154, 1.3))), .8)
        s.draw(c, .5, ''.join(line((x - at_([(v, w) for w, v in L], y), y), (x + at_([(v, w) for w, v in L], y), y)) for y in range(0, 164, 4)), .6); s.window(''.join(rect(x - at_([(v, w) for w, v in L], y + 1) + 1.4 + j * 2.6, y + 1.2, 1.5, 1.7) for y in range(0, 160, 4) for j in range(int((2 * at_([(v, w) for w, v in L], y + 1) - 2) / 2.6)) if (j * 11 + y * 3) % 10 > 1), '#fff1cf', .16)
        s.fill('#e9eef4', poly((x - 2.9, 170), (x + 2.9, 170), (x + 1.2, 180), (x + .4, 206), (x - .4, 206), (x - 1.2, 180)), 1); s.fill('#e9eef4', oval(x, 184, 2.1), 1); s.draw('#cfd8e2', .5, ''.join(line((x - 2.4 + i * .2, 172 + i * 2), (x + 2.4 - i * .2, 172 + i * 2)) for i in range(5)), .7); s.beacon(x, 206, 1.1)
        s.light(poly((x - 7.4, 143), (x + 7.4, 143), (x + 7.4, 156), (x + 5, 158), (x + 5, 166), (x + 2.9, 170), (x - 2.9, 170), (x - 5, 166), (x - 5, 158), (x - 7.4, 156)), '#ffffff', much=.38)
    # What joins them.
    s.fill(a, rect(-15, 77, 18, 5.4), .95); s.window(rect(-14.6, 78.4, 17.2, 2.4), '#fff1cf', .4); s.draw(a, 1.3, line((-6, 77), (-14.4, 53)) + line((-6, 77), (2.4, 53)), .9)
    trees(s, -300, 230, -6, 16, '#6d9b7b', 7, .12)
    return s

def hanoi():
    s = Sight('hanoi', 'Turtle Tower', 21.03, 105.85, 24, 112, glow='#ffd089')
    town(s, -330, 250, 40, 78, '#a3b0c0', 121, skip=5, ends=(100, 70)); trees(s, -330, 260, 22, 30, '#7ba58b', 5, .1)
    a, b, d = '#cbbd9f', '#a2947a', '#6b5f4c'
    s.fill('#9ebecb', smooth([(-330, -60), (-280, 6), (-160, 14), (0, 15), (150, 12), (220, -8), (290, -60)]) + f'L{pt(290, -72)}L{pt(-330, -72)}Z', .08)
    # The red bridge.
    r = '#cf4f3c'; A = arc(-176, -4, 82, 46, 172, 8); B = [(-257, 2), (-230, 24), (-200, 38), (-176, 42), (-152, 38), (-122, 24), (-95, 2)]
    s.draw(r, 2.6, smooth(B), .8); s.draw(r, 1.1, smooth([(x, y + 7) for x, y in B]), .8); s.draw(r, .9, ''.join(line((x, at_(B, x)), (x, at_(B, x) + 7)) for x in range(-250, -98, 9)), .7); s.draw('#a93e2f', 1.7, ''.join(line((x, -20), (x, at_(B, x))) for x in range(-244, -100, 16)), .5)
    # An island with grass on it, and the tower.
    s.fill('#7fa873', smooth([(-62, 8), (-48, 17), (-20, 20), (20, 20), (48, 17), (62, 8), (30, 4), (-30, 4)], True), .3); s.fill('#8f836d', mid(78, 16, 5), .6)
    def storey(y, w, h, n_, r_):
        s.fill(a, mid(w * 2, y, h), .95); s.fill(b, rect(w * .42, y, w * .58, h), .7); step = 2 * w / n_
        s.fill(d, ''.join(gate(-w + step * (i + .5), y + 2, r_, h * .68) for i in range(n_)), .2); s.window(''.join(gate(-w + step * (i + .5), y + 2, r_ - 1, h * .66) for i in range(n_)), '#ffce82', .0)
        s.fill('#ddd0b3', mid(w * 2 + 5, y + h - 1, 2.6), 1); s.fill(b, mid(w * 2 + 2, y + h + 1.6, 1.6), .8)
    storey(20, 31, 26, 4, 9); storey(49, 23, 20, 3, 8); s.fill(a, mid(26, 72, 15), .95); s.fill(b, rect(5, 72, 8, 15), .7); s.fill(d, oval(0, 80, 4.2), .2); s.window(oval(0, 80, 3.4), '#ffce82', 0)
    s.fill('#7d7263', hanok(0, 87, 21, 8.4, 13, 5, 1.2), .6); s.fill('#ddd0b3', mid(19, 99.4, 1.8) + oval(0, 103.4, 2.6), 1)
    r = random.Random(3); s.fill('#6e9d6a', ''.join(oval(x, y, z, z * .8) for x, y, z in ((-52, 22, 7), (-44, 26, 6), (46, 23, 8), (55, 20, 6), (-58, 17, 6))), .25)
    return s

def saigon():
    s = Sight('saigon', 'Notre-Dame of Saigon', 10.78, 106.70, 28, 158, glow='#ffc98a')
    town(s, -330, 240, 26, 66, '#96a8c1', 131, skip=4, ends=(110, 70))
    # Bitexco with its landing pad, and Landmark 81.
    x = -150; s.fill('#87a0bf', f'M{pt(x - 13, -72)}C{pt(x - 17, 60)} {pt(x - 13, 120)} {pt(x + 2, 158)}C{pt(x + 12, 120)} {pt(x + 15, 60)} {pt(x + 12, -72)}Z', -.4); s.fill('#a9bdd6', smooth([(x + 6, 118), (x + 24, 119), (x + 26, 121.4), (x + 6, 122.6)], True, .8), -.2); s.window(grid(x - 11, 6, 8, 27, 1.2, 1.9, 2.75, 4.2, skip=3, seed=4), day=0)
    x = -92; s.fill('#8ca3c2', ''.join(rect(x + d - w / 2, -72, w, 72 + h) for d, w, h in ((-9, 6, 84), (-4.6, 6, 116), (0, 6, 144), (4.6, 6, 126), (9, 6, 96))) + poly((x - 1, 144), (x + 1, 144), (x, 166)), -.4); s.window(grid(x - 10.4, 6, 8, 19, 1.2, 1.9, 2.75, 4.2, skip=4, seed=6), day=0)
    a, b, w, d = '#c9775c', '#9f5642', '#ecdcc6', '#5b3a30'
    trees(s, -300, 230, 8, 22, '#6d9b78', 8, .12)
    s.fill(b, mid(50, -40, 118), .7); s.fill(a, poly((-25, 78), (25, 78), (0, 100)), .9); s.fill(w, poly((-25, 78), (25, 78), (25, 80), (-25, 80)), .9)
    s.fill(w, oval(0, 60, 10.6), .9); s.fill(d, oval(0, 60, 9), .2); s.window(oval(0, 60, 8.2), '#ffcf80', 0); s.draw(w, .8, ''.join(line((0, 60), (math.cos(t * math.pi / 4) * 9, 60 + math.sin(t * math.pi / 4) * 9)) for t in range(8)) + oval(0, 60, 4), .8); s.fill(d, gate(0, -20, 15, 58), .2); s.window(gate(0, -20, 12, 56), '#ffcf80', 0); s.draw(w, 1, gate(0, -20, 18, 60), .8)
    for q in (-1, 1):
        x = q * 34
        s.fill(a, mid(25, -40, 156, x), .95); s.fill(b, rect(x + 3.4, -40, 9.1, 156), .7); s.fill(w, ''.join(mid(26.4, y, 1.8, x) for y in (40, 78, 113)), .9)
        for y, h in ((8, 24), (46, 24)): s.fill(d, gate(x, y, 9.4, h), .2); s.window(gate(x, y, 7.4, h - 1.4), '#ffcf80', 0); s.draw(w, .8, gate(x, y, 11.4, h + 1.4), .8)
        s.fill(d, ''.join(gate(x + e, 84, 6.4, 24) for e in (-5.4, 5.4)), .2); s.window(''.join(gate(x + e, 84, 5, 23) for e in (-5.4, 5.4)), '#ffcf80', 0)
        s.fill('#8d97a3', poly((x - 13, 116), (x + 13, 116), (x + 8, 122), (x, 150), (x - 8, 122)), .7); s.fill('#6d7784', poly((x + 2, 116), (x + 13, 116), (x + 8, 122), (x, 150)), .5); s.draw('#e4d8b8', .9, line((x, 149), (x, 158)) + line((x - 2.4, 155), (x + 2.4, 155)), 1)
    return s

def jakarta():
    s = Sight('jakarta', 'Monas', -6.18, 106.83, 34, 196, glow='#ffc35a')
    town(s, -330, 240, 34, 104, '#93a6c2', 141, skip=4, ends=(90, 70)); trees(s, -310, 240, 4, 22, '#6f9d7c', 5, .12)
    a, b, g = '#eeece6', '#c4c2bb', '#e6b03e'
    s.fill('#d5d2ca', mid(120, -20, 24), .5); s.fill('#b7b4ac', mid(120, 3, 1.4), .6)
    # A cup, and what grows out of it.
    s.fill(a, both((9, 4), (10.4, 14), (17, 24), (33, 33), (46, 38), (46, 44)), .95); s.fill(b, poly((4, 4), (9, 4), (10.4, 14), (17, 24), (33, 33), (46, 38), (46, 44), (12, 44)), .7); s.fill('#d9d6ce', mid(92, 42.4, 1.8), 1)
    L = [(11, 44), (8.4, 56), (6.6, 76), (5.4, 104), (4.6, 136), (4.4, 160)]; s.fill(a, both(*L), 1); s.fill(b, poly((1.4, 44), *L, (1.4, 160)), .72)
    s.fill(a, both((4.4, 158), (9.6, 162), (9.6, 166), (7.4, 167)), 1); s.window(mid(17, 163, 1.8), '#ffe9bd', .5)
    s.fill(g, smooth([(-6.4, 167), (-8, 173), (-5.4, 179), (-4.4, 186), (-.4, 196), (2.6, 188), (6, 181), (8, 174), (6.4, 167)], True, .8), 1.15); s.fill('#f4d27a', smooth([(-3, 168), (-4, 174), (-1.4, 181), (0, 188), (2, 180), (4, 173), (3, 168)], True, .8), 1.05); s.flame = (0, 180, 9)
    return s

def bali():
    s = Sight('bali', 'Ulun Danu Beratan', -8.60, 115.19, 40, 158, glow='#ffc27c')
    land(s, [(-330, -60), (-290, 10), (-240, 62), (-196, 98), (-160, 112), (-124, 100), (-80, 74), (-34, 60), (20, 78), (70, 88), (120, 60), (180, 12), (240, -60)], '#7da49b', -.45, 2.4, 6); s.fill('#e9f0f6', smooth([(-280, 44), (-230, 50), (-170, 46), (-110, 52), (-50, 45), (20, 50), (90, 44), (150, 48), (110, 38), (20, 36), (-80, 39), (-180, 36), (-260, 37)], True), -.2)
    th, td, wa, g = '#4d463e', '#38332d', '#b98556', '#e2b452'
    s.fill('#9bbcc9', smooth([(-330, -60), (-290, 12), (-160, 22), (0, 23), (140, 20), (210, -4), (270, -60)]) + f'L{pt(270, -72)}L{pt(-330, -72)}Z', .06)
    def meru(cx, y, n_, w, k, base):
        s.fill('#a89b86', mid(base * 2, y - 14, 18, cx), .5); s.fill('#c9b99c', mid(base * 1.7, y + 4, 4, cx), .7); y += 8
        s.fill(wa, mid(w * .9, y, 11 * k, cx), .9); s.fill(g, ''.join(rect(cx - w * .45 + i * w * .9 / 3 - .5, y, 1, 11 * k) for i in range(4)), 1); s.window(rect(cx - w * .16, y + 1, w * .32, 8 * k), '#ffc670', .3); y += 11 * k
        for i in range(n_):
            t = 1 - i / (n_ + 1.2); r_ = w * t; h = (8.6 if i < n_ - 1 else 13) * k
            s.fill(th, f'M{pt(cx - r_, y - 1)}C{pt(cx - r_ * .7, y + h * .35)} {pt(cx - r_ * .5, y + h * .6)} {pt(cx - r_ * .4, y + h)}L{pt(cx + r_ * .4, y + h)}C{pt(cx + r_ * .5, y + h * .6)} {pt(cx + r_ * .7, y + h * .35)} {pt(cx + r_, y - 1)}Z', 1.7); s.fill(td, f'M{pt(cx + r_ * .2, y - 1)}L{pt(cx + r_ * .12, y + h)}L{pt(cx + r_ * .4, y + h)}C{pt(cx + r_ * .5, y + h * .6)} {pt(cx + r_ * .7, y + h * .35)} {pt(cx + r_, y - 1)}Z', 1.1); s.fill('#a9835a', mid(r_ * 2, y - 2, 1.4, cx), 1.2)
            y += h
            if i < n_ - 1: s.fill(wa, mid(r_ * .62, y - .6, 2.4 * k, cx), .9); y += 1.7 * k
        s.fill(g, both((1.4, 0), (.5, 7)).replace('M', 'M') if False else poly((cx - 1.4, y - .5), (cx + 1.4, y - .5), (cx, y + 7)), 1.2)
    meru(0, 14, 11, 28, 1.0, 34); meru(-96, 14, 3, 25, 1.05, 30)
    s.fill('#6e9c6c', ''.join(oval(x, y, z, z * .7) for x, y, z in ((-34, 17, 8), (-26, 19, 6), (36, 17, 9), (-126, 16, 8), (-66, 16, 7), (46, 15, 6))), .3)
    return s

def delhi():
    s = Sight('delhi', 'India Gate', 28.62, 77.22, 34, 136, glow='#ffbf78')
    trees(s, -330, 270, 22, 34, '#86a98c', 5, .1); trees(s, -330, 260, 6, 26, '#6d977a', 8, .12)
    a, b, c = '#e0b98c', '#b98f66', '#f0cfa6'
    s.fill('#c9a27a', mid(120, -20, 28), .6)
    s.fill(b, mid(46, 6, 80) + through(0, 6, 30, 69), .55); s.fill(a, mid(88, 6, 88) + through(0, 6, 36, 72), .95); s.fill(b, rect(24, 6, 20, 88), .7); s.fill(c, rect(-47, 6, 29, 7) + rect(18, 6, 29, 7), .9); s.light(gate(0, 6, 30, 69), '#ffc277', much=.13); s.fill(c, mid(93, 90, 3), 1); s.fill(b, mid(90, 93, 2), .8)
    s.draw(c, 1.6, gate(0, 6, 40, 75), .9)
    s.draw(b, .6, ''.join(line((-44, y), (-21, y)) + line((21, y), (44, y)) for y in range(18, 90, 8)), .5); s.fill(b, ''.join(gate(x, 20, 9, 30) for x in (-33, 33)), .55); s.fill(c, ''.join(oval(x, 68, 4.6) for x in (-33, 33)), .8)
    s.fill(a, mid(82, 95, 12), .95); s.fill(b, rect(22, 95, 19, 12), .7); s.fill(c, mid(88, 106, 3), 1); s.draw('#8f6c4b', 1, ''.join(line((x, 99), (x + 3.6, 99)) for x in range(-28, 28, 6)), .3)
    for w, y, h in ((64, 109, 7), (48, 116, 6), (34, 122, 5)): s.fill(a, mid(w, y, h), .95); s.fill(b, rect(w * .26, y, w * .24, h), .7); s.fill(c, mid(w + 1.6, y + h - 1, 1.2), 1)
    s.fill(b, arc(0, 127, 12, 7, 180, 360, True), .8)
    return s

def agra():
    s = Sight('agra', 'Taj Mahal', 27.18, 78.03, 24, 150, glow='#ffe6c0')
    trees(s, -330, 260, 10, 22, '#86aa90', 5, .1)
    a, b, c, d = '#f4f1ea', '#cfcabf', '#fffdf8', '#a9a294'
    X = -34
    s.fill('#d9a58a', mid(330, -60, 66, X), .5); s.fill(a, mid(236, 4, 14, X), .9); s.fill(b, mid(236, 4, 2, X) + mid(236, 16, 1.4, X), .7); s.fill(b, ''.join(gate(X + x, 5, 5.6, 10) for x in range(-112, 114, 9)), .6)
    for x in (-110, 110):
        s.fill(a, poly((X + x - 5.4, 18), (X + x + 5.4, 18), (X + x + 3.8, 104), (X + x - 3.8, 104)), .95); s.fill(b, poly((X + x + 1, 18), (X + x + 5.4, 18), (X + x + 3.8, 104), (X + x + 1, 104)), .7); s.fill(c, ''.join(mid(w, y, 2.2, X + x) for y, w in ((44, 13), (72, 12), (102, 12))), 1); s.fill(a, mid(6, 104, 7, X + x) + dome(X + x, 111, 4.4, 6), 1); s.draw('#c9a65a', .8, line((X + x, 116), (X + x, 122)), 1)
    s.fill(a, poly((X - 62, 18), (X - 52, 18), (X + 52, 18), (X + 62, 18), (X + 62, 68), (X - 62, 68)), .97); s.fill(b, rect(X + 46, 18, 16, 50), .72); s.fill(c, mid(126, 67, 1.8, X), 1)
    for x in (-37, 37):
        for y in (22, 45): s.fill(d, gate(X + x, y, 11, 19), .5); s.fill(b, gate(X + x, y, 8.4, 17), .7); s.window(gate(X + x, y + 1, 6, 13), '#ffd693', .1)
    for x in (-54.6, 54.6):
        for y in (22, 45): s.fill(d, gate(X + x, y, 7, 19), .45); s.window(gate(X + x, y + 1, 4.4, 14), '#ffd693', .1)
    s.fill(a, mid(44, 18, 60, X), 1); s.fill(c, mid(46, 77, 1.8, X), 1); s.fill(d, gate(X, 18, 31, 50), .5); s.fill(b, gate(X, 18, 27.4, 46), .75); s.fill(a, gate(X, 18, 14, 24), .85); s.window(gate(X, 18, 11, 22), '#ffd693', .15); s.draw(d, .6, rect(X - 19.4, 20, 38.8, 55), .5)
    for x in (-38, 38): s.fill(a, ''.join(rect(X + x + e - .8, 68, 1.6, 11) for e in (-8, -3, 3, 8)) + mid(20, 78, 2.4, X + x), .95); s.fill(a, onion(X + x, 80, 9, 17), .97); s.fill(b, f'M{pt(X + x + 2, 80)}L{pt(X + x + 1, 96)}C{pt(X + x + 6, 92)} {pt(X + x + 12, 88)} {pt(X + x + 8.2, 80)}Z', .7); s.draw('#c9a65a', .8, line((X + x, 96), (X + x, 102)), 1)
    s.fill(a, mid(46, 78, 12, X), .97); s.fill(b, rect(X + 10, 78, 13, 12), .72); s.fill(d, mid(47, 88.6, 1.4, X), .6); s.fill(a, onion(X, 90, 24, 50), 1); s.fill(b, f'M{pt(X + 6, 90)}C{pt(X + 12, 108)} {pt(X + 10, 124)} {pt(X + 1, 138)}C{pt(X + 6, 130)} {pt(X + 25, 118)} {pt(X + 27, 104)}C{pt(X + 27.6, 98)} {pt(X + 25, 93)} {pt(X + 22, 90)}Z', .75); s.draw('#c9a65a', 1.2, line((X, 138), (X, 152)), 1.1); s.fill('#c9a65a', oval(X, 143, 1.7) + oval(X, 147, 1.2), 1.1)
    s.fill('#a9c9da', mid(44, -60, 62, X), .2); s.fill('#7fa680', ''.join(both((0, 0), (0, 0)) if False else f'M{pt(X + x - 3.6, 2)}C{pt(X + x - 4.4, 14)} {pt(X + x - 2, 24)} {pt(X + x, 29)}C{pt(X + x + 2, 24)} {pt(X + x + 4.4, 14)} {pt(X + x + 3.6, 2)}Z' for x in (-92, -74, -56, 56, 74, 92)), .25)
    return s

def mumbai():
    s = Sight('mumbai', 'Gateway of India', 19.02, 72.86, 30, 124, glow='#ffc27a')
    town(s, -330, 240, 34, 92, '#97a9c1', 151, skip=4, ends=(90, 70))
    a, b, c, d = '#d9b27f', '#ae875a', '#ecca9c', '#5a4330'
    s.fill('#c4a077', mid(190, -20, 28), .6); s.fill('#a5835c', mid(190, 6.6, 1.4), .7)
    s.fill(b, ''.join(rect(x, 8, 38, 52) for x in (-65, 27)) + ''.join(through(x, 8, 17, 39) for x in (-46, 46)), .5); s.fill(a, ''.join(rect(x, 8, 50, 56) for x in (-70, 20)) + ''.join(through(x, 8, 21, 42) for x in (-46, 46)), .92); s.fill(b, rect(57, 8, 13, 56), .7); s.fill(c, mid(145, 62, 3), 1); s.fill(b, ''.join(rect(-69 + i * 6.3, 65, 3.4, 3.6) for i in range(22)), .8)
    for x in (-46, 46): s.light(gate(x, 8, 17, 39), '#ffc277', much=.14); s.draw(c, 1.3, gate(x, 8, 25, 45), .9)
    s.fill(b, rect(-20, 8, 40, 70) + through(0, 8, 26, 57), .5); s.fill(a, mid(56, 8, 76) + through(0, 8, 31, 61), .97); s.fill(b, rect(17, 8, 11, 76), .72); s.light(gate(0, 8, 26, 57), '#ffc277', much=.14); s.draw(c, 1.6, gate(0, 8, 35, 64), .95); s.fill(c, mid(61, 82, 3), 1); s.fill(b, ''.join(rect(-29 + i * 6.3, 85, 3.6, 3.8) for i in range(10)), .8)
    s.fill(b, mid(40, 84, 6), .6); s.fill(a, dome(0, 90, 19, 13), .9); s.fill(b, arc(0, 90, 19, 13, 70, 0) + f'L{pt(4, 90)}Z', .65)
    for x in (-27.4, 27.4, -70, 70):
        big = abs(x) < 30; y = 84 if big else 62; k = 1 if big else .8
        s.fill(a, mid(10.6 * k, 8, y + 14 * k - 8, x), .97); s.fill(b, rect(x + 1.6 * k, 8, 3.7 * k, y + 14 * k - 8), .72); s.fill(c, mid(13.6 * k, y + 13 * k, 2.2 * k, x), 1); s.fill(d, ''.join(gate(x + e * k, y + 15.4 * k, 2.7 * k, 7 * k) for e in (-3, 0, 3)), .2); s.fill(a, mid(11 * k, y + 22 * k, 2 * k, x) + dome(x, y + 24 * k, 5.8 * k, 7 * k), 1); s.draw(c, .9, line((x, y + 30 * k), (x, y + 37 * k)), 1)
    s.fill('#9fbfcd', smooth([(-330, -60), (-260, -2), (-150, 3), (0, 4), (130, 2), (200, -18), (260, -60)]) + f'L{pt(260, -72)}L{pt(-330, -72)}Z', .06)
    s.fill('#e9edf1', smooth([(-210, 20), (-204, 11), (-150, 10), (-136, 20)], True, .3), .4); s.fill('#d8584a', rect(-206, 14.4, 66, 1.6), .3); s.fill('#e9edf1', rect(-192, 20, 40, 8), .4); s.window(''.join(rect(x, 22, 4, 3.4) for x in range(-190, -156, 6)), day=.35); s.draw('#8b97a5', .8, line((-172, 28), (-172, 40)), .2)
    return s

def dubai():
    s = Sight('dubai', 'Burj Khalifa', 25.17, 55.28, 34, 222, glow='#d6e4ff')
    land(s, [(-330, -60), (-280, -4), (-220, 10), (-150, 6), (-80, 12), (0, 8), (80, 12), (150, 0), (210, -30), (250, -60)], '#e3cfae', .05)
    town(s, -320, 240, 26, 84, '#9db0c8', 161, skip=3, ends=(90, 80))
    # The sail, out in the sea.
    x = -196; s.fill('#eaf0f6', f'M{pt(x - 3, -10)}L{pt(x - 3, 88)}L{pt(x, 96)}C{pt(x + 26, 78)} {pt(x + 34, 40)} {pt(x + 33, -10)}Z', .6); s.fill('#a9c2dc', f'M{pt(x + 2, -6)}L{pt(x + 2, 84)}C{pt(x + 20, 70)} {pt(x + 27, 36)} {pt(x + 27, -6)}Z', .5); s.draw('#eaf0f6', 1.4, ''.join(line((x + 2, y), (x + 27 - ((y - 6) / 84) ** 2 * 18, y)) for y in range(8, 76, 11)) + line((x - 1, 90), (x - 1, 112)), .7); s.fill('#eaf0f6', oval(x + 12, 88, 6.6, 1.5), .7); s.beacon(x - 1, 112, .9)
    a, b, c = '#d3dde8', '#97a9be', '#eef3f8'
    # It gets narrower one step at a time, and never on both sides at once.
    S = [(-24, 22, 26), (-24, 18, 40), (-19.6, 18, 56), (-19.6, 14.4, 70), (-15.6, 14.4, 84), (-15.6, 11.2, 97), (-12.2, 11.2, 110), (-12.2, 8.4, 122), (-9.2, 8.4, 133), (-9.2, 6.2, 143), (-6.6, 6.2, 152), (-6.6, 4.4, 160), (-4.4, 4.4, 168), (-4.4, 2.8, 175), (-2.6, 2.8, 182), (-2.6, 1.6, 189), (-1.4, 1.4, 198)]
    y = -30
    for l, r, t in S:
        s.fill(a, rect(l, y, r - l, t - y), .9); s.fill(b, rect(r - (r - l) * .34, y, (r - l) * .34, t - y), .65); s.fill(c, rect(l, y, (r - l) * .12, t - y), 1); s.fill('#7f93ab', rect(l, t - 1.6, r - l, 1.2), .6)
        m = max(1, int((r - l - 1) / 2.6)); s.window(''.join(rect(l + 1.1 + j * 2.6, v, 1.1, 1.9) for v in range(int(max(y, 0)) + 2, int(t) - 2, 4) for j in range(m) if (j * 7 + v * 5) % 11 > 2), '#fff0cf', .14); y = t
    s.draw(b, .5, ''.join(line((x, -20), (x, t)) for x, t in ((-8, 150), (-3, 182), (2.4, 172), (7, 130), (12, 90), (-14, 100), (-19, 60))), .5)
    s.fill(c, both((1, 198), (.35, 222)), 1); s.light(''.join(rect(l, t - 1.4, r - l, .8) for l, r, t in S), '#ffffff', much=.75); s.beacon(0, 222, 1.4); s.beacon(-24, 41, .8)
    for x, h in ((-128, 30), (-110, 25), (52, 28), (74, 32), (90, 26), (-62, 24)): palm(s, x, 2, h, 3 if x > 0 else -3)
    return s

def istanbul():
    s = Sight('istanbul', 'Blue Mosque', 41.01, 28.97, 34, 152, glow='#ffcf8a')
    r = random.Random(4)
    land(s, [(-330, -60), (-280, -6), (-230, 12), (-170, 24), (-100, 32), (-20, 34), (60, 30), (120, 18), (180, -6), (240, -60)], '#86a88f', .1, 3, 6)
    town(s, -320, 230, 12, 26, '#c4b3a4', 171, lit=.1, skip=4, ends=(80, 80))
    a, b, c, d = '#cfd6dd', '#9facba', '#8496ab', '#6a7c92'
    X = -40
    for x, h in ((-104, 116), (104, 116), (-72, 132), (72, 132)): minaret(s, X + x, 14, h, 2.7, a, b, d, rings=3 if abs(x) < 80 else 2)
    s.fill(a, mid(150, 8, 34, X), .85); s.fill(b, rect(X + 34, 8, 41, 34), .65); s.window(''.join(gate(X + x, 24, 4, 9) for x in range(-68, 72, 8)) + ''.join(gate(X + x, 11, 4, 9) for x in range(-68, 72, 8)), '#ffd48c', .4); s.fill('#dde3e9', mid(152, 41, 1.8, X), 1)
    def cup(x, y, r_, h, k=1): s.fill(a, mid(r_ * 2 + 1.6, y - 5, 6, X + x), .85 * k); s.window(''.join(rect(X + x - r_ + 1 + i * 3.4, y - 3.6, 1.7, 3) for i in range(int((2 * r_ - 1) / 3.4))), '#ffd48c', .4); s.fill(c, dome(X + x, y, r_, h), .75 * k); s.fill(d, arc(X + x, y, r_, h, 66, 0) + f'L{pt(X + x + r_ * .2, y)}Z', .55 * k); s.draw('#e3c06a', .8, line((X + x, y + h), (X + x, y + h + 5)), 1.1)
    for x, y, r_, h in ((-62, 47, 9, 8), (62, 47, 9, 8), (-46, 52, 11, 10), (46, 52, 11, 10)): cup(x, y, r_, h)
    s.fill(a, mid(74, 42, 22, X), .9); s.fill(b, rect(X + 16, 42, 21, 22), .7); s.window(''.join(gate(X + x, 46, 4, 10) for x in range(-32, 36, 8)), '#ffd48c', .4)
    cup(-29, 66, 15, 13); cup(29, 66, 15, 13); cup(0, 68, 23, 17)
    s.fill(a, mid(52, 78, 9, X), .95); s.fill(b, rect(X + 10, 78, 16, 9), .7); s.window(''.join(gate(X + x, 79, 2.6, 6.6) for x in range(-23, 26, 5)), '#ffd48c', .4); s.fill(c, dome(X, 87, 25, 23), .85); s.fill(d, arc(X, 87, 25, 23, 66, 0) + f'L{pt(X + 5, 87)}Z', .6); s.fill('#e3c06a', mid(1.4, 109, 10, X) + oval(X, 113, 1.7) + oval(X, 117, 1.2), 1.2)
    for x in (-27.4, 27.4): s.fill(a, mid(7, 78, 13, X + x), .95); s.fill(c, dome(X + x, 91, 4, 6), .8)
    s.fill('#8fb4c6', smooth([(-330, -60), (-270, -14), (-180, 0), (0, 4), (130, 0), (200, -16), (260, -60)]) + f'L{pt(260, -72)}L{pt(-330, -72)}Z', .06)
    # Seagulls.
    s.draw('#f0f4f8', .9, ''.join(smooth([(x - 6 * k, y + 1.6 * k), (x - 2.6 * k, y + 3 * k), (x, y), (x + 2.6 * k, y + 3 * k), (x + 6 * k, y + 1.6 * k)]) for x, y, k in ((-196, 92, 1), (-176, 104, .8), (-214, 112, .7), (40, 130, .8))), .1)
    return s

ALL = [osaka, kyoto, sapporo, fukuoka, beijing, shanghai, hongkong, taipei, bangkok, singapore, kualalumpur, hanoi, saigon, jakarta, bali, delhi, agra, mumbai, dubai, istanbul]
