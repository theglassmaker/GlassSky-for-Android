"""The Americas, apart from New York."""
from kit import *
from north import water, flat

def washington():
    s = Sight('washington', 'United States Capitol', 38.9, -77.03, 32, 196, glow='#ffe4b4'); s.mid = 20
    # The Monument. It really has two red lights at its top.
    X = -176; s.fill('#eef0f2', poly((X - 8, -20), (X + 8, -20), (X + 5.4, 168), (X - 5.4, 168)), .9); s.fill('#c5ccd6', poly((X + 1.4, -20), (X + 8, -20), (X + 5.4, 168), (X + 1.4, 168)), .66); s.fill('#eef0f2', poly((X - 5.4, 168), (X + 5.4, 168), (X, 180)), .95); s.fill('#d8dde4', poly((X - 7.2, 48), (X + 7.2, 48), (X + 6.8, 60), (X - 6.8, 60)), .7); s.beacon(X - 2, 169, 1); s.beacon(X + 2.4, 169, 1)
    for i in range(12): a = math.radians(i * 30); s.draw('#c9ced6', .7, line((X + 26 * math.cos(a), 2), (X + 26 * math.cos(a), 22)), .3)
    w, sh, d = '#f6f4ee', '#cbd0d8', '#79828f'; X = 20
    trees(s, -330, 260, -8, 34, '#86a889', 3, .12)
    s.fill(w, rect(X - 122, 0, 244, 30), .85); s.fill(w, rect(X - 122, 29, 48, 9) + rect(X + 74, 29, 48, 9) + poly((X - 118, 38), (X - 78, 38), (X - 98, 48)) + poly((X + 78, 38), (X + 118, 38), (X + 98, 48)), .9); s.fill(sh, ''.join(rect(X + q + i * 6, 2, 3, 26) for q in (-120, 76) for i in range(8)) + ''.join(rect(X + q + i * 7, 4, 3.4, 22) for q in (-68, 40) for i in range(5)), .5); s.window(''.join(rect(X + q + i * 7 + .4, 6 + j * 11, 2.6, 7) for q in (-68, 40) for i in range(5) for j in range(2)), day=.3)
    s.fill(w, mid(74, 0, 46, X), .95); s.fill(sh, ''.join(rect(X - 30 + i * 8, 6, 3.4, 30) for i in range(8)), .5); s.fill(w, poly((X - 32, 38), (X + 32, 38), (X, 52)) + mid(60, 40, 14, X), .97); s.window(''.join(rect(X - 25.6 + i * 8, 8, 3, 12) for i in range(7)), day=.2)
    s.fill(w, mid(54, 52, 10, X) + mid(50, 62, 24, X), .97); s.fill(sh, rect(X + 12, 52, 15, 10) + rect(X + 11, 62, 14, 24), .7); s.fill(sh, ''.join(rect(X - 23 + i * 5.6, 64, 2.8, 20) for i in range(9)), .5); s.window(''.join(rect(X - 22.4 + i * 5.6, 66, 1.8, 15) for i in range(9)), day=.25); s.fill(w, mid(53, 85, 3, X) + mid(44, 88, 13, X), 1); s.window(''.join(gate(X - 18 + i * 6, 90, 2.8, 9) for i in range(7)), day=.35); s.fill(w, mid(46, 100, 2.6, X), 1)
    s.fill(w, f'M{pt(X - 21, 102)}C{pt(X - 21, 120)} {pt(X - 14, 131)} {pt(X - 6, 135)}L{pt(X + 6, 135)}C{pt(X + 14, 131)} {pt(X + 21, 120)} {pt(X + 21, 102)}Z', 1); s.fill(sh, f'M{pt(X + 6, 135)}C{pt(X + 14, 131)} {pt(X + 21, 120)} {pt(X + 21, 102)}L{pt(X + 8, 102)}C{pt(X + 9, 118)} {pt(X + 7, 129)} {pt(X + 2, 135)}Z', .75); s.draw(sh, .7, ''.join(f'M{pt(X + q, 102)}C{pt(X + q, 120)} {pt(X + q * .66, 130)} {pt(X + q * .28, 135)}' for q in (-14, -7, 0, 7, 14)), .8)
    s.fill(w, mid(11, 134, 12, X) + dome(X, 146, 5, 5), 1); s.window(''.join(gate(X + q, 135, 2, 9) for q in (-3, 0, 3)), '#fff0c4', .3); s.fill('#8fae9f', mid(2.4, 150, 9, X) + oval(X, 160.6, 1.6) + rect(X + .6, 156, 3, 1), .9)
    s.fill('#e6e3dc', ''.join(mid(150 - i * 12, -14 + i * 3.4, 3.5, X) for i in range(5)), .5); flat(s, -14, '#8fb981', .12); s.light(''.join(oval(x, -8, 1.2) for x in range(-280, 110, 22)), '#ffe2a8'); return s

def boston():
    s = Sight('boston', 'Berkeley Building', 42.355, -71.065, 30, 176, glow='#7fb0ff')
    for x, w, h, t in ((-256, 26, 78, 1), (-224, 22, 104, 2), (-196, 28, 88, 3), (-96, 34, 156, 0), (62, 30, 122, 4), (98, 28, 86, 5)): block(s, x, w, h, '#8ea6c4' if t else '#a5bdd8', poly((x - w / 2, h), (x + w / 2, h), (x + w / 2, h + 6), (x - w / 2, h)) if t == 2 else '', seed=t + 2, lit=-.35)
    # The Prudential's mast, the brick houses of Back Bay.
    s.draw('#8ea6c4', 1.6, line((-196, 88), (-196, 116)), -.3); b, bd = '#a55f4a', '#7f4536'; x = -300; r = random.Random(2)
    while x < 130:
        w = r.uniform(17, 23); h = r.uniform(25, 34); s.fill(b, rect(x, -20, w, h + 20) + f'M{pt(x + 3, -20)}L{pt(x + 3, h - 4)}L{pt(x + 6, h)}L{pt(x + w - 8, h)}L{pt(x + w - 5, h - 4)}L{pt(x + w - 5, -20)}Z', .5); s.fill('#5f5a63', poly((x, h), (x + w, h), (x + w - 2, h + 8), (x + 2, h + 8)), .2); s.window(''.join(rect(x + 4 + j * (w - 6) / 3, y, 2.8, 6) for y in (3, 14) for j in range(3)), day=.5); s.fill(bd, rect(x + w - 5, h + 6, 4, 8), .3); x += w + .3
    a, c, w = '#d9cdb8', '#ab9c84', '#ece3d2'; X = -6
    for hw, y0, y1 in ((38, -10, 46), (31, 40, 76), (24, 72, 122)): s.fill(a, mid(hw * 2, y0, y1 - y0, X), .9); s.fill(c, rect(X + hw * .34, y0, hw * .66, y1 - y0), .62); s.fill(w, mid(hw * 2 + 1.6, y1 - 2, 2.6, X), 1)
    s.window(''.join(rect(X - hw + 4 + i * 6.2, y, 2.6, 5) for hw, y0, y1 in ((38, 4, 40), (31, 50, 72), (24, 80, 116)) for i in range(int((2 * hw - 6) / 6.2)) for y in range(y0, y1, 9)), day=.4)
    s.fill(a, mid(38, 122, 8, X), .95); s.fill('#8f9aa8', poly((X - 18, 130), (X + 18, 130), (X + 5, 150), (X - 5, 150)), .55); s.fill('#77828f', poly((X + 5, 130), (X + 18, 130), (X + 5, 150), (X + 2, 150)), .4)
    # The light on top says what the weather's going to be.
    s.fill('lamp', mid(6, 150, 7, X) + poly((X - 3, 157), (X + 3, 157), (X + 1, 175), (X - 1, 175)), .9); s.light(mid(6, 150, 7, X) + poly((X - 3, 157), (X + 3, 157), (X + 1, 175), (X - 1, 175)), 'lamp'); s.glows = (X, 162, 26)
    trees(s, -330, 250, -22, 22, '#86a889', 7, .12); return s

def philadelphia():
    s = Sight('philadelphia', 'Independence Hall', 39.952, -75.16, 28, 164, glow='#ffd9a0')
    for x, w, h, t in ((-262, 24, 96, 1), (-232, 28, 128, 2), (-198, 26, 140, 3), (-166, 24, 108, 4), (-134, 26, 84, 5), (92, 26, 92, 6)): block(s, x, w, h, '#93a9c6', spire(x, h, w / 2, 26) if t in (2, 3) else '', seed=t, lit=-.4)
    b, bd, w, d = '#b5634c', '#8c4839', '#f4efe4', '#4b5a68'; X = 8
    s.fill(b, rect(X - 92, -4, 184, 44), .85); s.fill('#6f7a87', poly((X - 94, 40), (X + 94, 40), (X + 84, 54), (X - 84, 54)), .3); s.fill(w, rect(X - 93, 38.6, 186, 2.6) + rect(X - 92, 18, 184, 1.6) + ''.join(rect(X + q - 3.2, y - .8, 6.4, 10.6) for q in (-84, -70, -56, -42, 42, 56, 70, 84) for y in (4, 24)), .95); s.window(''.join(rect(X + q - 2.3, y, 4.6, 9) for q in (-84, -70, -56, -42, 42, 56, 70, 84) for y in (4, 24)), day=.8)
    s.fill(b, mid(48, -4, 74, X), .95); s.fill(bd, rect(X + 8, -4, 16, 74), .66); s.fill(w, mid(50, 40, 2.4, X) + mid(51, 69, 3, X) + gate(X, 0, 13, 24) + gate(X, 44, 14, 20) + ''.join(rect(X + q - 3, y, 6, 11) for q in (-15.6, 15.6) for y in (6, 24, 47)), 1); s.window(gate(X, 1, 10, 21) + gate(X, 45.4, 11, 17) + ''.join(rect(X + q - 2, y + 1, 4, 9) for q in (-15.6, 15.6) for y in (6, 24, 47)), day=.7)
    s.fill(w, mid(42, 72, 20, X), 1); s.fill('#cfd2d2', rect(X + 7, 72, 14, 20), .75); s.fill(w, mid(44, 91, 2.6, X) + ''.join(rect(X + q - 1.4, 93, 2.8, 7) for q in (-20, -10, 0, 10, 20)), 1); s.fill('#f7f2e4', oval(X, 82, 8.4), 1.2); s.light(oval(X, 82, 8.4), '#fff0cc', much=.7); s.dial(X, 82, 7.4)
    s.fill(w, mid(28, 94, 20, X), 1); s.fill('#cfd2d2', rect(X + 5, 94, 9, 20), .75); s.window(gate(X, 96, 8, 16) + ''.join(gate(X + q, 97, 4, 13) for q in (-9, 9)), day=.4); s.fill(w, mid(31, 113, 2.4, X), 1); s.fill('#c9cdd0', dome(X, 115, 13, 9), .85); s.fill(w, mid(12, 122, 11, X), 1); s.window(gate(X, 124, 4, 8), day=.4); s.fill('#c9cdd0', dome(X, 133, 6, 5), .85); s.fill(w, spire(X, 137, 2.8, 23), 1); s.fill('#e8b84c', oval(X, 160, 1.7) + rect(X - .5, 160, 1, 5), 1.3)
    s.fill('#c9b9a4', mid(230, -8, 6, X), .4); trees(s, -330, -80, -10, 36, '#86a889', 5, .12); trees(s, 98, 260, -10, 32, '#86a889', 6, .12); flat(s, -8, '#8fb981', .12); return s

def chicago():
    s = Sight('chicago', 'Willis Tower', 41.88, -87.63, 34, 212, glow='#ffd6a0'); s.mid = 0
    s.wheel(-226, 40, 36, 20, '#e3e8ee', '#5f8fd0'); s.fill('#c9d1db', poly((-226, 40), (-244, -20), (-240, -20), (-225, 36)) + poly((-226, 40), (-208, -20), (-212, -20), (-227, 36)), .3)
    for x, w, h, t in ((-172, 26, 92, 1), (-146, 22, 122, 2), (-88, 24, 116, 4), (-62, 22, 138, 5), (52, 26, 112, 7), (80, 24, 134, 8), (106, 26, 88, 9)): block(s, x, w, h, '#93abc8', poly((x - w / 2, h), (x + w / 2, h), (x, h + 12)) if t in (2, 8) else '', seed=t, lit=-.35)
    # The Hancock Center gets narrower toward its top, and has crosses all the way up.
    c = '#5f6d80'; X = -118; s.fill(c, poly((X - 19, -20), (X + 19, -20), (X + 11.4, 146), (X - 11.4, 146)), .1); s.draw('#8593a6', 1, ''.join(line((X - 19 + i * 1.5, -8 + i * 30), (X + 17.6 - i * 1.5, 22 + i * 30)) + line((X + 19 - i * 1.5, -8 + i * 30), (X - 17.6 + i * 1.5, 22 + i * 30)) for i in range(5)), .3); s.window(grid(X - 10, 2, 7, 33, 1.2, 1.8, 3, 4.3, skip=4, seed=12), day=0); s.draw('#e6eaf0', 1.3, line((X - 6, 146), (X - 6, 176)) + line((X + 6, 146), (X + 6, 172)), .7); s.beacon(X - 6, 176, 1.1); s.beacon(X + 6, 172, 1.1)
    a, b = '#4f5c70', '#3c4759'; X = 0
    for x0, w, h in ((-28, 56, 96), (-28, 37.4, 124), (-9.4, 37.4, 118), (-18.8, 37.6, 150), (-9.4, 28, 170), (-9.4, 18.8, 178)): s.fill(a, rect(X + x0, -20, w, h + 20), .22)
    s.fill(b, rect(X + 9.4, -20, 18.6, 116) + rect(X + 9.4, 96, 9.4, 54), .1); s.draw('#6d7b90', .7, ''.join(line((X + q, -20), (X + q, h)) for q, h in ((-18.8, 124), (-9.4, 178), (0, 178), (9.4, 170), (18.8, 118))), .3); s.fill('#2f3949', rect(X - 28, 58, 56, 3) + rect(X - 28, 90, 56, 3) + rect(X - 18.8, 136, 37.6, 3) + rect(X - 9.4, 166, 18.8, 3), .1)
    s.window(''.join(grid(X + x0 + 1.7, y0, 3, n_, 1.5, 2, 2.6, 4.2, skip=4, seed=int(x0 + 60)) for x0, y0, n_ in ((-28, 2, 28), (-18.8, 2, 28), (-9.4, 2, 40), (0, 2, 40), (9.4, 2, 34), (18.8, 2, 22))), day=0); s.draw('#eef1f5', 1.7, line((X - 5, 178), (X - 5, 206)) + line((X + 5, 178), (X + 5, 212)), .85); s.beacon(X - 5, 206, 1.2); s.beacon(X + 5, 212, 1.2)
    water(s, 2, '#86abc6'); return s

def sanfrancisco():
    s = Sight('sanfrancisco', 'Golden Gate Bridge', 37.79, -122.44, 30, 188, glow='#ffb58a'); s.mid = -20
    s.fill('#9db39a', smooth([(-330, -60), (-300, 30), (-262, 62), (-226, 78), (-190, 70), (-150, 46), (-110, 24), (-70, 6), (-40, -20), (0, -60)]), -.2); s.fill('#87a08a', smooth([(120, -60), (150, 10), (180, 34), (230, 40), (262, -60)]), -.2)
    r, rd = '#c8503a', '#9c3b2b'
    def tower(x, k, lit): 
        for q in (-1, 1): s.fill(r, poly((x + q * 11 * k - 3.6 * k, -40), (x + q * 11 * k + 3.6 * k, -40), (x + q * 9.4 * k + 2.4 * k, 184 * k), (x + q * 9.4 * k - 2.4 * k, 184 * k)), lit)
        s.fill(rd, poly((x + 11 * k, -40), (x + 14.6 * k, -40), (x + 11.8 * k, 184 * k), (x + 9.8 * k, 184 * k)), lit * .7)
        s.fill(r, ''.join(rect(x - 11 * k, y * k, 22 * k, h * k) for y, h in ((179, 6), (143, 7), (106, 8), (68, 9))), lit); s.draw(r, 2 * k, ''.join(line((x - 10 * k, a), (x + 10 * k, b)) + line((x + 10 * k, a), (x - 10 * k, b)) for a, b in ((-30, 4), (4, 38))), lit)
    c = curve(-252, 112, 14, 184, 58, 30); s.draw(rd, .7, ''.join(line((x, 46), (x, at_(c, x))) for x in range(-248, 12, 7)), .5); s.draw(rd, .7, ''.join(line((x, 46), (x, 184 - (x - 14) * 1.06)) for x in range(20, 130, 7) if 184 - (x - 14) * 1.06 > 47), .5)
    tower(-252, .61, .45); s.draw(r, 2.2, line_(c) + line((14, 184), (150, 40)), .9); s.fill(r, poly((-330, 40), (150, 40), (150, 47), (-330, 45)), .8); s.draw(rd, .8, ''.join(line((x, 34), (x + 5, 41)) + line((x + 5, 41), (x + 10, 34)) for x in range(-330, 150, 10)) + line((-330, 34), (150, 34)), .5); tower(14, 1, .97)
    s.light(bulbs([(-330, 48), (150, 49)], 11, .9), '#ffd9a0'); s.beacon(14, 190, 1.4); s.beacon(-252, 116, 1)
    water(s, -10, '#7fa6bd')
    # The fog that comes in below it.
    for x, y, k in ((-300, 2, 1.1), (-250, -8, 1.2), (-190, 0, 1.2), (-130, -10, 1.3), (-66, -14, 1.1), (60, -10, 1.2), (110, 0, 1.3)): s.fill('#f1f4f8', ''.join(oval(x + a * k, y + b * k, c_ * k, d * k) for a, b, c_, d in ((0, 0, 30, 9), (-20, -3, 22, 7), (22, -4, 24, 7), (6, 7, 17, 8), (-9, 5, 13, 6))), .35)
    s.fill('#f1f4f8', rect(-330, -72, 590, 58), .3); return s

def losangeles():
    s = Sight('losangeles', 'Griffith Observatory', 34.06, -118.28, 46, 150, glow='#ffd9a8'); s.mid = -30
    for x, w, h, t in ((-276, 18, 62, 1), (-256, 20, 86, 2), (-236, 18, 104, 3), (-216, 20, 92, 4), (-197, 16, 70, 5), (-300, 18, 48, 6)): block(s, x, w, h, '#a5b3c9', dome(x, h, w / 2, 6) if t == 3 else '', seed=t, lit=-.5)
    land(s, [(-330, -60), (-300, 0), (-240, 14), (-190, 20), (-150, 34), (-110, 44), (-60, 47), (40, 47), (90, 40), (140, 20), (200, -10), (262, -60)], '#a5ad84', .1, 2.4, 4)
    w, sh, g, d = '#f4efe4', '#cfc8ba', '#6fa08e', '#6b7480'; X = -22; Y = 44
    s.fill(w, rect(X - 78, Y, 156, 20), .95); s.fill(sh, rect(X + 24, Y, 54, 20), .74); s.fill(w, rect(X - 80, Y + 19, 160, 3), 1); s.fill(d, ''.join(gate(X + q, Y + 2, 7, 14) for q in (-46, -34, -22, 22, 34, 46)), .24); s.window(''.join(gate(X + q, Y + 2, 5.4, 13) for q in (-46, -34, -22, 22, 34, 46)), day=0)
    for q in (-66, 66): s.fill(w, mid(26, Y, 28, X + q), .97); s.fill(sh, rect(X + q + 4, Y, 9, 28), .72); s.fill(w, mid(28, Y + 27, 2.6, X + q), 1); s.fill(g, dome(X + q, Y + 29.6, 11.6, 12), .7); s.fill('#4f7f6f', f'M{pt(X + q + 2, Y + 41.6)}C{pt(X + q + 9, Y + 40)} {pt(X + q + 11.6, Y + 36)} {pt(X + q + 11.6, Y + 29.6)}L{pt(X + q + 5, Y + 29.6)}C{pt(X + q + 6, Y + 36)} {pt(X + q + 5, Y + 40)} {pt(X + q + 1, Y + 41.6)}Z', .5); s.window(gate(X + q, Y + 6, 5, 14), day=.3)
    s.fill(w, mid(48, Y, 38, X), .98); s.fill(sh, rect(X + 8, Y, 16, 38), .72); s.fill(w, mid(52, Y + 37, 3, X) + mid(40, Y + 40, 8, X), 1); s.fill(d, ''.join(rect(X + q - 2, Y + 14, 4, 18) for q in (-16, -8, 8, 16)) + gate(X, Y, 11, 24), .24); s.window(''.join(rect(X + q - 1.3, Y + 14.6, 2.6, 17) for q in (-16, -8, 8, 16)) + gate(X, Y, 9, 23), day=0)
    s.fill(g, dome(X, Y + 48, 20, 21), .75); s.fill('#4f7f6f', f'M{pt(X + 4, Y + 69)}C{pt(X + 15, Y + 66)} {pt(X + 20, Y + 59)} {pt(X + 20, Y + 48)}L{pt(X + 8, Y + 48)}C{pt(X + 10, Y + 60)} {pt(X + 8, Y + 66)} {pt(X + 1, Y + 69)}Z', .5); s.fill(w, mid(6, Y + 68, 4, X) , 1)
    for x, y, h, l, k in ((-196, -14, 122, -4, 1.3), (-172, -16, 98, 5, 1.1), (62, -16, 128, 5, 1.4), (88, -18, 104, -4, 1.2), (-120, -20, 82, 3, 1)): palm(s, x, y, h, l, k)
    land(s, [(-330, -60), (-280, -22), (-190, -14), (-60, -18), (60, -14), (160, -24), (262, -60)], '#8f9c70', .1, 3, 9); return s

def lasvegas():
    s = Sight('lasvegas', 'The Strat', 36.16, -115.15, 32, 208, glow='#ff9ad0'); s.mid = 0
    s.fill('#a58f94', poly((-330, -40), (-310, 26), (-270, 44), (-236, 34), (-196, 58), (-150, 40), (-110, 52), (-60, 30), (0, 42), (60, 28), (130, 46), (190, 30), (262, -40)), -.6)
    s.wheel(-190, 62, 58, 28, '#e8dcf2', '#c96ad8'); s.fill('#c9d1db', poly((-190, 62), (-216, -20), (-211, -20), (-189, 58)) + poly((-190, 62), (-164, -20), (-169, -20), (-191, 58)), .3)
    # Hotels that look like other places.
    for x, w, h, c, t in ((-110, 34, 64, '#d9b06a', 1), (-76, 26, 84, '#c98a62', 2), (44, 30, 76, '#d9b06a', 3), (84, 40, 58, '#b98fc0', 4), (-276, 40, 52, '#c98a62', 5)): s.fill(c, rect(x - w / 2, -20, w, h + 20) + (f'M{pt(x - w / 2, h)}C{pt(x - w / 4, h + 8)} {pt(x + w / 4, h + 8)} {pt(x + w / 2, h)}Z' if t % 2 else ''), .5); s.window(''.join(rect(x - w / 2 + 2, 6 + j * 5, w - 4, 2.2) for j in range(int((h - 8) / 5))), '#ffd08a', .3); s.light(rect(x - w / 2, h - 1, w, 2), ('#ff6fb5', '#6fd0ff', '#ffd35f', '#8f7fff', '#ff8f5f')[t - 1])
    s.fill('#d9b98a', poly((-150, -10), (-118, 34), (-86, -10)), .5); s.fill('#b9945f', poly((-118, 34), (-86, -10), (-106, -10)), .35); s.light(oval(-118, 35, 1.8), '#e9f2ff'); s.light(poly((-119, 36), (-117, 36), (-114.6, 208), (-121.4, 208)), '#dfeaff', much=.10)
    # The tower.
    a, b = '#ece6dd', '#bfb8b2'; X = 6; s.fill(a, f'M{pt(X - 22, -20)}C{pt(X - 8, 20)} {pt(X - 4, 80)} {pt(X - 5.4, 138)}L{pt(X + 5.4, 138)}C{pt(X + 4, 80)} {pt(X + 8, 20)} {pt(X + 22, -20)}Z', .9); s.fill(b, f'M{pt(X + 3, -20)}C{pt(X + 1.4, 40)} {pt(X + 1, 90)} {pt(X + 1.4, 138)}L{pt(X + 5.4, 138)}C{pt(X + 4, 80)} {pt(X + 8, 20)} {pt(X + 22, -20)}Z', .62)
    s.fill(a, poly((X - 5, 134), (X + 5, 134), (X + 17, 150), (X - 17, 150)), .95); s.fill('#5a5f73', mid(36, 150, 6, X), .3); s.window(mid(34, 151, 4, X), '#ffd08a', .3); s.fill(a, mid(39, 156, 3, X), 1); s.fill('#5a5f73', mid(31, 159, 5, X), .3); s.window(mid(29, 160, 3.4, X), '#ffb0dc', .3); s.fill(a, mid(33, 164, 2.4, X) + poly((X - 9, 166), (X + 9, 166), (X + 5, 174), (X - 5, 174)), 1); s.light(rect(X - 19.5, 155.4, 39, 1.4) + rect(X - 16.5, 164, 33, 1.2), '#ff6fb5')
    s.fill('#d8dde4', poly((X - 2.4, 174), (X + 2.4, 174), (X + .7, 207), (X - .7, 207)), .9); s.draw('#d8584a', 1.2, line((X + 9, 166), (X + 14, 178)) + line((X - 9, 166), (X - 13, 176)), .7); s.beacon(X, 207, 1.3)
    for x, y, h, l, k in ((-52, -16, 62, 3, .9), (62, -18, 56, -3, .9), (-228, -18, 50, 2, .8), (100, -18, 66, 3, 1)): palm(s, x, y, h, l, k)
    flat(s, -12, '#c9ae8f', .2); s.light(bulbs([(-300, -20), (200, -20)], 9, 1), '#ffd9a0', much=.7); return s

def seattle():
    s = Sight('seattle', 'Space Needle', 47.61, -122.335, 32, 200, glow='#ffdca6'); s.mid = 10
    # Mount Rainier, on a day that it's out.
    s.fill('#b3c1d6', smooth([(-330, -40), (-300, 20), (-262, 44), (-232, 74), (-206, 104), (-188, 118), (-172, 122), (-158, 116), (-140, 98), (-112, 70), (-76, 42), (-30, 24), (40, 14), (110, 10), (190, 0), (262, -40)], t=.8), -.7); s.fill('#f1f5f9', f'M{pt(-236, 70)}L{pt(-206, 104)}C{pt(-196, 114)} {pt(-184, 121)} {pt(-172, 122)}C{pt(-162, 121)} {pt(-150, 110)} {pt(-140, 98)}L{pt(-112, 70)}L{pt(-122, 72)}L{pt(-134, 82)}L{pt(-142, 70)}L{pt(-156, 86)}L{pt(-168, 68)}L{pt(-182, 88)}L{pt(-196, 70)}L{pt(-208, 82)}L{pt(-218, 68)}Z', -.55)
    for x, w, h, t in ((-262, 20, 66, 1), (-240, 22, 92, 2), (-214, 24, 126, 3), (-190, 20, 104, 4), (-168, 22, 82, 5), (-144, 20, 60, 6), (78, 22, 54, 7), (102, 20, 70, 8)): block(s, x, w, h, '#8ea6c2' if t != 3 else '#647a96', '', seed=t, lit=-.35)
    a, b = '#f1efe9', '#c3c8ce'; X = 14
    for q in (-1, 1): s.fill(a if q < 0 else b, f'M{pt(X + q * 25, -20)}C{pt(X + q * 14, 20)} {pt(X + q * 5, 70)} {pt(X + q * 4.4, 104)}C{pt(X + q * 5, 124)} {pt(X + q * 9, 140)} {pt(X + q * 15, 150)}L{pt(X + q * 11, 151)}C{pt(X + q * 5, 140)} {pt(X + q * 1.4, 124)} {pt(X + q * 1, 104)}C{pt(X + q * 1.4, 70)} {pt(X + q * 9, 20)} {pt(X + q * 19, -20)}Z', .95 if q < 0 else .75)
    s.fill('#8d98a6', mid(3, -20, 172, X), .5); s.fill(a, mid(19, 40, 4, X), .8); s.window(mid(17, 41, 2, X), day=.4)
    s.fill(b, f'M{pt(X - 27, 152)}C{pt(X - 18, 146)} {pt(X + 18, 146)} {pt(X + 27, 152)}Z', .7); s.fill('#46566e', mid(48, 152, 6, X), .2); s.window(''.join(rect(X - 23 + i * 5.2, 152.8, 4, 4.4) for i in range(9)), '#ffdc9a', .3); s.fill(a, f'M{pt(X - 37, 158)}L{pt(X + 37, 158)}C{pt(X + 26, 164)} {pt(X + 18, 166)} {pt(X + 12, 169)}L{pt(X - 12, 169)}C{pt(X - 18, 166)} {pt(X - 26, 164)} {pt(X - 37, 158)}Z', 1); s.fill(b, f'M{pt(X + 6, 158)}L{pt(X + 37, 158)}C{pt(X + 26, 164)} {pt(X + 18, 166)} {pt(X + 12, 169)}L{pt(X + 3, 169)}Z', .8)
    s.fill('#46566e', mid(20, 169, 4, X), .2); s.window(mid(18, 169.8, 2.6, X), '#ffdc9a', .3); s.fill(a, poly((X - 11, 173), (X + 11, 173), (X + 2.4, 180), (X - 2.4, 180)) + poly((X - 1.6, 180), (X + 1.6, 180), (X + .4, 199), (X - .4, 199)), 1); s.beacon(X, 199, 1.3)
    r = random.Random(4); x = -310
    while x < 210: h = r.uniform(24, 44); s.fill('#5f8a72', ''.join(spire(x, -24 + h * z, h * w, h * .5) for z, w in ((0, .26), (.24, .2), (.48, .14))), .12); x += r.uniform(11, 20)
    flat(s, -18, '#86a889', .12); return s

def stlouis():
    s = Sight('stlouis', 'Gateway Arch', 38.627, -90.19, 32, 192, glow='#e9efff'); s.mid = -34
    for x, w, h, t in ((-268, 24, 48, 1), (-242, 20, 70, 2), (-150, 26, 74, 3), (-120, 22, 92, 4), (-94, 24, 62, 5), (-6, 26, 84, 6), (22, 22, 66, 7), (98, 26, 50, 8)): block(s, x, w, h, '#9fb2cb', dome(x, h, w / 2, 8) if t == 3 else '', seed=t, lit=-.5)
    s.fill('#dcd2c0', rect(-62, -10, 40, 30) + mid(18, 20, 14, -42), .3); s.fill('#6fa08e', dome(-42, 34, 11, 16), .3)
    X = -34; k = 30.0; out, inn = [], []
    for i in range(-40, 41):
        t = i / 40; x = 98 * t; y = 192 - 11.6 * (math.cosh(3.05 * t) - 1) * 192 / (11.6 * (math.cosh(3.05) - 1)); dx = 1e-3; g = -(math.sinh(3.05 * t) * 3.05 / 98) * 192 / (math.cosh(3.05) - 1); l = math.hypot(1, g); w = 3.6 + 5.4 * (1 - max(0, y) / 192); out.append((X + x - g / l * -w * -1 * -1 * 0 + (g / l) * -w, y + w / l)); inn.append((X + x + (g / l) * w, y - w / l))
    s.fill('#cfd6de', poly(*out, *reversed(inn)), .97); mid_ = [((a[0] + b[0]) / 2, (a[1] + b[1]) / 2) for a, b in zip(out, inn)]; s.fill('#f3f6f9', poly(*out[:41], *reversed(mid_[:41])), 1.1); s.fill('#9aa6b4', poly(*mid_[40:], *reversed(inn[40:])), .7); s.window(''.join(rect(X + q, 189.4, 1.4, 1.2) for q in (-6, -3, 0, 3, 6)), '#fff1cf', .4)
    trees(s, -330, 260, -22, 26, '#7fa283', 6, .12); water(s, -18, '#9fb0b0')
    # A steamboat.
    x = 40; s.fill('#f4f1e8', rect(x - 34, -20, 66, 8) + rect(x - 28, -12, 54, 8) + rect(x - 14, -4, 26, 7), .5); s.window(''.join(rect(x - 32 + i * 5.4, -18.4, 3, 4.6) for i in range(12)) + ''.join(rect(x - 26 + i * 5.4, -10.4, 3, 4.6) for i in range(9)), day=.6); s.fill('#c9483a', oval(x + 38, -16, 10), .5); s.fill('#4a4f5c', rect(x - 10, 3, 3, 17) + rect(x + 5, 3, 3, 17) + poly((x - 38, -24), (x + 36, -24), (x + 34, -20), (x - 42, -20)), .2); return s

def neworleans():
    s = Sight('neworleans', 'St. Louis Cathedral', 29.955, -90.07, 27, 152, glow='#ffd29a')
    # Iron balconies on both sides of the square.
    for x0, x1, c in ((-300, -84, '#b5654c'), (92, 210, '#c98a62')):
        s.fill(c, rect(x0, -14, x1 - x0, 64), .6); s.fill('#5f6470', poly((x0 - 1, 50), (x1 + 1, 50), (x1 - 8, 62), (x0 + 8, 62)), .2); n_ = int((x1 - x0) / 13); s.fill('#efe6d6', ''.join(rect(x0 + 3.4 + i * 13, y, 6.6, 12) for i in range(n_) for y in (0, 17, 34)), .5); s.window(''.join(rect(x0 + 4.4 + i * 13, y + .8, 4.6, 10.4) for i in range(n_) for y in (0, 17, 34)), day=.6)
        s.draw('#3f4a55', .9, ''.join(line((x0, y), (x1, y)) + line((x0, y + 5), (x1, y + 5)) for y in (14, 31)) + ''.join(line((x0 + i * 3.25, y), (x0 + i * 3.25, y + 5)) for i in range(int((x1 - x0) / 3.25) + 1) for y in (14, 31)) + ''.join(line((x0 + i * 26, -14), (x0 + i * 26, 47)) for i in range(int((x1 - x0) / 26) + 1)), .1); s.fill('#6f9f6c', ''.join(oval(x0 + 9 + i * 26, y + 3, 3.4, 2.6) for i in range(int((x1 - x0) / 26)) for y in (14, 31)), .2); s.fill('#d98aa0', ''.join(oval(x0 + 10 + i * 52, 18, 1.4) for i in range(int((x1 - x0) / 52))), .3)
    w, sh, sl, d = '#f3efe4', '#cbcac6', '#5d6877', '#6b7380'; X = 4
    s.fill(w, rect(X - 54, -6, 108, 56), .92); s.fill(sh, rect(X + 20, -6, 34, 56), .74); s.fill(sh, ''.join(rect(X + q - 1.6, y, 3.2, 21) for q in (-49, -31, -13, 13, 31, 49) for y in (0, 25)), .6); s.fill(w, rect(X - 56, 22, 112, 2.6) + rect(X - 56, 48, 112, 3) + poly((X - 26, 51), (X + 26, 51), (X, 66)), 1); s.fill(d, gate(X, -6, 11, 22) + ''.join(gate(X + q, -6, 8, 18) + gate(X + q, 28, 6, 15) for q in (-40, -22, 22, 40)) + gate(X, 28, 8, 17), .24); s.window(gate(X, -6, 9, 21) + ''.join(gate(X + q, -6, 6.4, 17) + gate(X + q, 28, 4.6, 14) for q in (-40, -22, 22, 40)) + gate(X, 28, 6.4, 16), day=0)
    for q in (-42, 42): s.fill(w, mid(20, 50, 22, X + q), .95); s.fill(sh, rect(X + q + 3, 50, 7, 22), .72); s.fill(w, mid(22, 71, 2.2, X + q), 1); s.window(gate(X + q, 53, 5, 14), day=.3); s.fill(sl, spire(X + q, 73, 11, 34), .5); s.fill('#3f4857', poly((X + q + 2.6, 73), (X + q + 11, 73), (X + q, 107)), .3); s.fill('#e8b84c', rect(X + q - .5, 106, 1, 9) + rect(X + q - 2.4, 110, 4.8, 1), 1.2)
    s.fill(w, mid(24, 58, 30, X), .97); s.fill(sh, rect(X + 4, 58, 8, 30), .72); s.fill('#f7f2e4', oval(X, 72, 6.4), 1.2); s.dial(X, 72, 5.6); s.fill(w, mid(27, 87, 2.4, X), 1); s.window(''.join(gate(X + q, 90, 3.4, 9) for q in (-5, 0, 5)), day=.3); s.fill(w, mid(18, 89, 13, X), .9); s.window(''.join(gate(X + q, 90, 3.4, 9) for q in (-5, 0, 5)), day=.3); s.fill(sl, spire(X, 102, 11, 40), .55); s.fill('#3f4857', poly((X + 2.6, 102), (X + 11, 102), (X, 142)), .3); s.fill('#e8b84c', rect(X - .6, 141, 1.2, 11) + rect(X - 3, 146, 6, 1.2), 1.3)
    trees(s, -96, -52, -14, 40, '#6f9a70', 4, .14); trees(s, 56, 104, -14, 38, '#6f9a70', 5, .14); flat(s, -10, '#a9b694', .2); return s

def miami():
    s = Sight('miami', 'Ocean Drive', 25.77, -80.19, 30, 124, glow='#ff9ac8'); s.mid = -40
    for x, w, h, t in ((-286, 22, 84, 1), (-260, 20, 112, 2), (-236, 24, 128, 3), (-210, 20, 98, 4), (-186, 22, 76, 5), (-60, 20, 104, 6), (-36, 18, 88, 7), (94, 22, 96, 8), (120, 20, 80, 9)): block(s, x, w, h, '#a9bdd6', f'M{pt(x - w / 2, h)}C{pt(x - w / 4, h + 7)} {pt(x + w / 4, h + 7)} {pt(x + w / 2, h)}Z' if t % 3 == 0 else '', seed=t, lit=-.6)
    # Hotels from the thirties, each in a pastel of its own and with neon along its edges.
    for x, w, h, c, n, t in ((-262, 62, 46, '#f3c9c4', '#ff6fa8', 0), (-196, 58, 54, '#cfe6dc', '#5fe0d0', 1), (-134, 70, 50, '#f7e3b0', '#ffb04f', 0), (-60, 66, 60, '#f4f0e8', '#6fb8ff', 1), (10, 64, 48, '#d9c9ea', '#c07fff', 0), (78, 66, 56, '#f8cfb0', '#ff7f5f', 1)):
        m = x + w / 2; s.fill(c, rect(x, -14, w, h + 14), .85); s.fill('#ffffff', rect(x - 1, h - 1.4, w + 2, 3) + ''.join(rect(x, y, w * .3, 1.6) + rect(x + w * .7, y, w * .3, 1.6) for y in (14, 28, 42) if y < h - 6), .9); s.fill('#ffffff', ''.join(rect(m - w * .17 + i * w * .057, 12, w * .02, h + 8 - abs(i - 3) * 3) for i in range(7)) if t else rect(m - w * .16, 10, w * .32, h + 6) , .7); s.fill(c, rect(m - w * .11, 10, w * .22, h + (16 if t else 12)), .95)
        s.fill('#ffffff', ''.join(rect(m - w * .16 + i * w * .04, h + 1 + i * 3, w * .32 - i * w * .08, 3) for i in range(3)), .8) if not t else None; s.window(''.join(rect(x + 4 + q, y, 8, 6.4) for y in (17, 31, 45) if y < h - 7 for q in (0, 10)) + ''.join(rect(x + w - 22 + q, y, 8, 6.4) for y in (17, 31, 45) if y < h - 7 for q in (0, 10)), '#ffd9a0', .7); s.window(rect(x + 5, -8, w - 10, 14), '#ffe2b0', .5); s.fill('#ffffff', rect(x - 2, 6, w + 4, 3.4), .95)
        s.light(rect(x - 1, h - .6, w + 2, 1.5) + rect(x - 2, 7, w + 4, 1.4) + rect(m - w * .11 - .7, 10, 1.4, h + 6) + rect(m + w * .11 - .7, 10, 1.4, h + 6), n)
    for x, y, h, l, k in ((-232, -18, 74, 4, 1.1), (-160, -20, 88, -4, 1.2), (-96, -18, 70, 3, 1), (-20, -22, 96, 5, 1.3), (52, -20, 78, -4, 1.1), (106, -22, 90, 3, 1.2)): palm(s, x, y, h, l, k)
    s.fill('#ecdcb8', smooth([(-330, -60), (-280, -16), (-160, -13), (0, -14), (130, -14), (200, -24), (260, -60)]) + f'L{pt(260, -72)}L{pt(-330, -72)}Z', .15); return s

def honolulu():
    s = Sight('honolulu', 'Diamond Head', 21.29, -157.83, 26, 116, glow='#ffc98e'); s.mid = -60
    s.fill('#8fa58c', smooth([(-330, -40), (-316, 6), (-290, 34), (-262, 58), (-246, 66), (-232, 64), (-206, 70), (-180, 78), (-150, 84), (-118, 92), (-88, 98), (-66, 104), (-52, 100), (-34, 80), (-6, 50), (30, 24), (70, 10), (120, 2), (180, -10), (240, -40)], t=.8), -.1); s.fill('#77907a', ''.join(poly((x, y), (x + 7, y - 4), (x + 22, y - 44), (x + 12, y - 40)) for x, y in ((-246, 60), (-216, 62), (-186, 70), (-154, 78), (-122, 86), (-90, 92), (-62, 96), (-40, 78))), -.1); s.fill('#c5b48f', ''.join(poly((x, y), (x + 3, y - 2), (x + 12, y - 24), (x + 7, y - 22)) for x, y in ((-232, 60), (-170, 72), (-106, 88), (-76, 94))), -.1)
    for x, w, h, t in ((-300, 22, 52, 1), (-274, 24, 70, 2), (-246, 22, 58, 3), (-220, 24, 44, 4), (-194, 22, 54, 5), (-168, 24, 38, 6)): block(s, x, w, h, '#e9e4d8', '', seed=t, lit=.05, day=.2)
    trees(s, -330, 40, -8, 26, '#6f9f78', 5, .12); water(s, -8, '#6fbcc8'); s.fill('#f4f8fa', ''.join(smooth([(x, -14), (x + 14, -11.6), (x + 30, -13), (x + 14, -13.4)], True, .8) for x in (-210, -120, -40, 40)), .2)
    x = -74; s.fill('#f7f3ea', f'M{pt(x, -13)}L{pt(x, 26)}C{pt(x + 12, 12)} {pt(x + 15, 0)} {pt(x + 15, -10)}Z', .3); s.fill('#e0604f', f'M{pt(x - 1.4, -11)}L{pt(x - 1.4, 18)}C{pt(x - 9, 8)} {pt(x - 11, -2)} {pt(x - 11, -11)}Z', .4); s.fill('#7a5a48', smooth([(x - 17, -11), (x - 13, -15), (x + 14, -15), (x + 19, -10.6), (x + 12, -12.6), (x - 12, -12.6)], True, .8), .2)
    for x, y, h, l, k in ((36, -26, 128, -16, 1.6), (62, -28, 108, 8, 1.5), (92, -28, 132, 10, 1.7)): palm(s, x, y, h, l, k)
    s.fill('#ecdcb4', smooth([(0, -60), (24, -28), (70, -22), (130, -20), (200, -26), (260, -60)]) + f'L{pt(260, -72)}L{pt(0, -72)}Z', .15); s.light(''.join(oval(x, y, 1.5) for x, y in ((30, -20), (52, -17), (78, -16), (102, -15), (-120, -5), (-160, -5), (-200, -5), (-240, -5))), '#ffb45f'); return s

def toronto():
    s = Sight('toronto', 'CN Tower', 43.65, -79.383, 34, 212, glow='#ff8f7a')
    for x, w, h, t in ((-286, 22, 84, 1), (-262, 26, 112, 2), (-234, 24, 138, 3), (-208, 26, 122, 4), (-182, 22, 150, 5), (-104, 24, 96, 7), (-80, 22, 72, 8), (74, 22, 88, 9), (98, 24, 66, 10)): block(s, x, w, h, '#8fa6c3' if t % 2 else '#b9a58f' if t == 4 else '#8fa6c3', poly((x - w / 2, h), (x + w / 2, h), (x + w / 2, h + 8)) if t == 5 else '', seed=t, lit=-.35)
    # Canada Life's old building. Its light says what the next hours bring.
    c, cd, w = '#d3c7b0', '#a99c84', '#ebe2d0'; X = -144; s.fill(c, mid(46, -20, 88, X) + mid(34, 68, 18, X) + mid(24, 86, 12, X), .7); s.fill(cd, rect(X + 7, -20, 16, 88) + rect(X + 5, 68, 12, 18) + rect(X + 4, 86, 8, 12), .5); s.fill(w, mid(48, 66, 2.4, X) + mid(36, 84, 2.4, X) + mid(26, 97, 2.2, X), .9); s.window(''.join(rect(X - 19.6 + i * 5.6, 2 + j * 8, 2.4, 5) for i in range(8) for j in range(8)), day=.4); s.fill('#8a94a2', poly((X - 3, 99), (X + 3, 99), (X + 1, 130), (X - 1, 130)), .5); s.draw('#8a94a2', .6, ''.join(line((X - 3 + i * .5, 102 + i * 6), (X + 3 - i * .5, 102 + i * 6)) for i in range(5)), .5)
    s.runs = (X, 104, 6, 5, 1.3); s.fill('lamp', oval(X, 133, 4.2), .9); s.light(oval(X, 133, 4.2), 'lamp'); s.glows = (X, 133, 17)
    # The white dome next to the tower.
    s.fill('#e9edf1', f'M{pt(-66, -10)}L{pt(-66, 10)}C{pt(-58, 34)} {pt(-20, 38)} {pt(-6, 12)}L{pt(-6, -10)}Z', .5); s.draw('#b9c3cf', 1, f'M{pt(-60, 18)}C{pt(-50, 30)} {pt(-24, 30)} {pt(-12, 18)}' + line((-66, 8), (-6, 8)), .5)
    a, b = '#d3d6da', '#a4abb5'; X = 22; s.fill(a, f'M{pt(X - 17, -20)}C{pt(X - 7, 14)} {pt(X - 4.4, 60)} {pt(X - 3.4, 138)}L{pt(X + 3.4, 138)}C{pt(X + 4.4, 60)} {pt(X + 7, 14)} {pt(X + 17, -20)}Z', .9); s.fill(b, f'M{pt(X + 1.4, -20)}L{pt(X + 1, 138)}L{pt(X + 3.4, 138)}C{pt(X + 4.4, 60)} {pt(X + 7, 14)} {pt(X + 17, -20)}Z', .62)
    s.fill('#eef1f4', f'M{pt(X - 8, 124)}C{pt(X - 18, 124)} {pt(X - 18, 131)} {pt(X - 8, 131)}L{pt(X + 8, 131)}C{pt(X + 18, 131)} {pt(X + 18, 124)} {pt(X + 8, 124)}Z', 1); s.fill('#4a5870', mid(28, 131, 5, X), .2); s.window(mid(26, 131.8, 3.4, X), '#ffdc9a', .3); s.fill(a, poly((X - 14, 136), (X + 14, 136), (X + 9, 142), (X - 9, 142)), .95); s.light(rect(X - 14, 130, 28, 1.3), '#ff5f5a'); s.fill(a, poly((X - 3, 142), (X + 3, 142), (X + 2, 170), (X - 2, 170)) + oval(X, 172, 4.4, 3), .9); s.window(mid(7, 171.4, 1.4, X), day=.4); s.fill('#e9edf1', poly((X - 1.6, 175), (X + 1.6, 175), (X + .5, 211), (X - .5, 211)), 1); s.fill('#d8584a', mid(2.4, 184, 5, X) + mid(1.8, 196, 5, X), .9); s.beacon(X, 211, 1.3)
    trees(s, -330, 260, -26, 22, '#86a889', 7, .12); water(s, -16, '#86abc6'); return s

def montreal():
    s = Sight('montreal', 'Montréal Clock Tower', 45.5, -73.57, 30, 164, glow='#ffe0ad')
    s.fill('#8fae93', smooth([(-330, -40), (-310, 10), (-268, 26), (-220, 34), (-170, 56), (-124, 68), (-84, 64), (-44, 44), (10, 28), (80, 20), (170, 12), (262, -40)]), -.5); s.draw('#e9edf1', 1.3, line((-118, 66), (-118, 84)) + line((-123, 79), (-113, 79)), .4); s.light(line((-118, 67), (-118, 84)) + line((-123, 79), (-113, 79)), '#ffffff', 1.4)
    for x, w, h, t in ((-178, 24, 88, 1), (-152, 22, 104, 2), (-96, 24, 96, 3), (-70, 26, 116, 4), (-44, 22, 82, 5), (62, 22, 74, 6), (86, 24, 92, 7), (112, 22, 66, 8)): block(s, x, w, h, '#93a9c4', poly((x - w / 2, h), (x + w / 2, h), (x, h + 13)) if t == 4 else poly((x - w / 2, h), (x + w / 2, h), (x - w / 2, h + 7)) if t == 2 else '', seed=t + 1, lit=-.4)
    s.wheel(-206, 58, 52, 26, '#eef1f5', '#f4f6f8'); s.fill('#c9d1db', poly((-206, 58), (-230, -10), (-225, -10), (-205, 54)) + poly((-206, 58), (-182, -10), (-187, -10), (-207, 54)), .3)
    a, b, w, d = '#ece2cd', '#bfb39b', '#f7f0e0', '#5f6470'; X = 4
    s.fill(a, rect(X - 74, -8, 148, 24), .8); s.fill(w, rect(X - 76, 15, 152, 2.6), .95); s.fill('#7f8ba0', ''.join(gate(X + q, -8, 10, 19) for q in (-62, -46, -30, 30, 46, 62)), .2); s.window(''.join(gate(X + q, -8, 8, 17) for q in (-62, -46, -30, 30, 46, 62)), day=0)
    s.fill(a, mid(42, -8, 34, X), .9); s.fill(b, rect(X + 9, -8, 12, 34), .66); s.fill(w, mid(45, 25, 3, X), 1); s.fill(a, mid(31, 26, 66, X), .95); s.fill(b, rect(X + 6, 26, 9.5, 66), .68); s.fill(b, rect(X - 10.6, 32, 2, 50) + rect(X + 1.6, 32, 2, 50), .6); s.fill(d, ''.join(rect(X - 5.6, y, 4, 9) for y in (34, 50, 66)), .22); s.window(''.join(rect(X - 5, y + .6, 2.8, 7.8) for y in (34, 50, 66)), day=0); s.fill(d, gate(X, -8, 11, 24), .22); s.window(gate(X, -8, 9, 23), day=0)
    s.fill(w, mid(35, 91, 3, X), 1); s.fill('#f7f2e4', oval(X, 102, 9.4) , 1.2); s.fill(a, mid(29, 93, 20, X), .97); s.fill(b, rect(X + 6, 93, 8.5, 20), .7); s.fill('#fbf6ea', oval(X, 103, 8.6), 1.2); s.light(oval(X, 103, 8.6), '#fff0cc', much=.75); s.dial(X, 103, 7.8); s.fill(w, mid(33, 112, 2.8, X), 1)
    s.fill(a, mid(25, 114, 21, X), .9); s.window(''.join(gate(X + q, 116, 5, 16) for q in (-7, 0, 7)), '#ffdf9f', .4); s.fill(w, mid(29, 134, 2.8, X) + ''.join(spire(X + q, 136, 1.8, 6) for q in (-12.6, 12.6)), 1); s.fill(a, dome(X, 136, 11, 12), .95); s.fill(b, f'M{pt(X + 2, 148)}C{pt(X + 8, 147)} {pt(X + 11, 143)} {pt(X + 11, 136)}L{pt(X + 4, 136)}C{pt(X + 5, 142)} {pt(X + 4, 146)} {pt(X, 148)}Z', .7); s.fill(w, mid(5, 147, 7, X) + spire(X, 154, 2, 8), 1); s.light(oval(X, 151, 2.4), '#fff0cc')
    water(s, -8, '#86abc6'); return s

def vancouver():
    s = Sight('vancouver', 'Lions Gate Bridge', 49.27, -123.12, 30, 164, glow='#cfe6ff'); s.mid = -40
    s.fill('#8ea5c2', poly((-330, -40), (-314, 70), (-292, 96), (-272, 88), (-246, 120), (-226, 100), (-206, 112), (-184, 138), (-174, 122), (-160, 142), (-142, 114), (-116, 104), (-88, 122), (-56, 96), (-24, 104), (14, 84), (52, 96), (90, 74), (140, 66), (200, 30), (262, -40)), -.6); s.fill('#f1f5f9', ''.join(poly(*p) for p in (((-260, 106), (-246, 120), (-229, 103), (-238, 104), (-246, 96), (-252, 104)), ((-197, 122), (-184, 138), (-174, 122), (-160, 142), (-144, 117), (-152, 118), (-160, 110), (-168, 116), (-176, 106), (-184, 120), (-190, 114)), ((-102, 112), (-88, 122), (-70, 107), (-80, 108), (-88, 101), (-95, 109)), ((-304, 83), (-292, 96), (-277, 90), (-286, 88), (-292, 80)), ((38, 92), (52, 96), (66, 87), (52, 86)), ((-38, 101), (-24, 104), (-8, 96), (-22, 94)))), -.55)
    s.fill('#6f9480', smooth([(-330, -40), (-300, 26), (-240, 44), (-170, 38), (-100, 50), (-30, 40), (50, 46), (120, 34), (200, 14), (262, -40)]), -.2)
    g, gd = '#9ec2ac', '#6f9682'
    def tower(x, k, lit):
        for q in (-1, 1): s.fill(g, poly((x + q * 12 * k - 2.6 * k, -40), (x + q * 12 * k + 2.6 * k, -40), (x + q * 7.4 * k + 1.7 * k, 152 * k), (x + q * 7.4 * k - 1.7 * k, 152 * k)), lit)
        s.fill(g, ''.join(rect(x - w_ * k, y * k, 2 * w_ * k, 4 * k) for y, w_ in ((148, 8.4), (112, 8.6), (76, 9.4), (40, 10.4))), lit); s.draw(g, 1.5 * k, ''.join(line((x - p * k, a * k), (x + q * k, b * k)) + line((x + p * k, a * k), (x - q * k, b * k)) for a, b, p, q in ((-30, 4, 12, 11), (4, 40, 11, 10), (44, 76, 10, 9), (80, 112, 9, 8.2), (116, 148, 8, 7.4))), lit); s.fill(g, spire(x - 7.4 * k, 152 * k, 1.7 * k, 9 * k) + spire(x + 7.4 * k, 152 * k, 1.7 * k, 9 * k), lit)
    c = curve(-246, 106, 12, 152, 52, 30); c2 = [(12 + i * 9, 152 - i * 9.2) for i in range(14)]; s.draw(gd, .7, ''.join(line((x, 40), (x, at_(c, x))) for x in range(-242, 10, 7)) + ''.join(line((x, 40), (x, at_(c2, x))) for x in range(18, 118, 7)), .5)
    tower(-246, .7, .5); s.draw(g, 1.8, line_(c) + line_(c2) + line((-246, 106), (-330, 34)), .9); s.fill(g, poly((-330, 33), (150, 35), (150, 41), (-330, 38)), .85); s.draw(gd, .8, ''.join(line((x, 28), (x + 5, 34)) + line((x + 5, 34), (x + 10, 28)) for x in range(-330, 150, 10)) + line((-330, 28), (150, 28)), .5); tower(12, 1, .97)
    s.light(bulbs(c, 9, 1.1) + bulbs(c2, 9, 1.1) + bulbs([(-330, 40), (-246, 106)], 9, 1), '#f2f7ff'); s.beacon(12, 161, 1.3)
    water(s, -8, '#7fa3bd'); s.fill('#f7f5ef', f'M{pt(-124, -10)}L{pt(-124, 18)}C{pt(-114, 8)} {pt(-111, -2)} {pt(-111, -9)}Z' + f'M{pt(-125.4, -9)}L{pt(-125.4, 13)}L{pt(-133, -9)}Z', .2); s.fill('#5f6f86', f'M{pt(-134, -10)}L{pt(-109, -10)}L{pt(-113, -13.6)}L{pt(-131, -13.6)}Z', .1)
    r = random.Random(9); x = -320
    for a_, b_ in ((-320, -190), (40, 210)):
        x = a_
        while x < b_: h = r.uniform(34, 62) * min(1, (x - a_) / 50 + .5, (b_ - x) / 50 + .5); s.fill('#4f7a66', ''.join(spire(x, -34 + h * z, h * w, h * .5) for z, w in ((0, .24), (.22, .19), (.44, .14), (.62, .09))), .12); x += r.uniform(10, 17)
    s.fill('#4f7a66', smooth([(-330, -60), (-300, -22), (-240, -20), (-190, -28), (-160, -60)]) + 'Z' + smooth([(10, -60), (50, -26), (120, -20), (200, -24), (250, -60)]) + 'Z', .12); return s

def mexicocity():
    s = Sight('mexicocity', 'Palace of Fine Arts', 19.43, -99.13, 34, 190, glow='#ffd29a'); s.mid = -10
    s.fill('#a9b8d0', smooth([(-330, -40), (-306, 40), (-280, 60), (-252, 92), (-234, 108), (-222, 108), (-206, 92), (-178, 66), (-146, 58), (-112, 72), (-84, 62), (-40, 46), (30, 40), (120, 30), (200, 10), (262, -40)], t=.8), -.65); s.fill('#f1f5f9', poly((-250, 93), (-234, 108), (-222, 108), (-207, 93), (-214, 95), (-220, 88), (-228, 96), (-236, 87), (-242, 94)), -.55); s.fill('#e3e8ef', smooth([(-228, 109), (-224, 119), (-212, 127), (-196, 129), (-182, 136), (-196, 137), (-212, 134), (-226, 124), (-231, 112)], True), -.6)
    for x, w, h, t in ((-290, 24, 48, 1), (-112, 24, 76, 2), (-88, 22, 58, 3), (74, 24, 70, 4), (100, 26, 88, 5)): block(s, x, w, h, '#a5b3c8', '', seed=t, lit=-.4)
    c, cd = '#7f9cc0', '#5f7ba3'; X = -158
    for hw, y0, y1 in ((23, -20, 66), (16.5, 60, 142), (10, 142, 152)): s.fill(c, mid(hw * 2, y0, y1 - y0, X), .1); s.fill(cd, rect(X + hw * .36, y0, hw * .64, y1 - y0), .1); s.window(grid(X - hw + 1.8, max(3, y0 + 3), int((hw * 2 - 2) / 2.7), int((y1 - max(3, y0 + 3)) / 4.2), 1.6, 2.4, 2.7, 4.2, skip=3, seed=int(hw)), day=.12)
    s.fill('#e6eaef', mid(24, 151, 2, X), .7); s.draw('#e6eaef', 1.5, line((X, 153), (X, 189)) + line((X - 3, 153), (X - 1, 172)) + line((X + 3, 153), (X + 1, 172)), .7); s.beacon(X, 189, 1.3)
    w, sh, d = '#f6f1e6', '#cfc9bd', '#7f8794'; X = 4
    s.fill(w, rect(X - 88, -6, 176, 34), .9); s.fill(sh, rect(X + 34, -6, 54, 34), .72); s.fill(w, rect(X - 90, 27, 180, 3) + rect(X - 88, -8, 176, 3), 1)
    for q in (-68, 68): s.fill(w, mid(34, -6, 44, X + q), .95); s.fill(sh, rect(X + q + 7, -6, 10, 44), .74); s.fill(w, mid(37, 37, 3, X + q) + f'M{pt(X + q - 15, 40)}C{pt(X + q - 8, 49)} {pt(X + q + 8, 49)} {pt(X + q + 15, 40)}Z', 1); s.fill(d, gate(X + q, -4, 14, 32), .26); s.window(gate(X + q, -4, 12, 31), day=0); s.fill(w, ''.join(rect(X + q + z - .7, -4, 1.4, 27) for z in (-3, 3)), .9)
    s.fill(d, ''.join(rect(X + z, 0, 6, 20) for z in (-47, -37, 31, 41)), .24); s.window(''.join(rect(X + z + .8, .6, 4.4, 18.6) for z in (-47, -37, 31, 41)), day=0)
    s.fill(w, mid(58, -6, 46, X) + f'M{pt(X - 29, 40)}C{pt(X - 27, 60)} {pt(X - 14, 66)} {pt(X, 66)}C{pt(X + 14, 66)} {pt(X + 27, 60)} {pt(X + 29, 40)}Z', .97); s.fill(sh, f'M{pt(X + 14, -6)}L{pt(X + 29, -6)}L{pt(X + 29, 40)}C{pt(X + 27, 54)} {pt(X + 21, 61)} {pt(X + 14, 63.6)}Z', .74); s.fill(d, gate(X, 8, 38, 46) + ''.join(rect(X + q - 4, -6, 8, 12) for q in (-13, 0, 13)), .26); s.window(gate(X, 9, 35, 43) + ''.join(rect(X + q - 3.2, -6, 6.4, 11) for q in (-13, 0, 13)), day=0); s.fill(w, ''.join(rect(X + q - 1.1, 8, 2.2, 40) for q in (-6.4, 6.4)) + mid(38, 26, 2.2, X), 1); s.fill(w, spire(X, 66, 3, 6) + ''.join(spire(X + q, 40, 2, 9) for q in (-31, 31)), 1)
    # The dome: orange and yellow, between white ribs.
    s.fill(w, mid(52, 58, 12, X), .8); s.window(''.join(rect(X - 23 + i * 5.4, 60, 2.8, 7) for i in range(9)), day=.3); o1, o2, o3 = '#e79a4c', '#f3c765', '#c9743a'
    s.fill(o1, dome(X, 70, 26, 34), .92); s.fill(o2, f'M{pt(X - 24.6, 80)}C{pt(X - 20, 95)} {pt(X - 10, 103)} {pt(X, 104)}C{pt(X + 10, 103)} {pt(X + 20, 95)} {pt(X + 24.6, 80)}L{pt(X + 21.6, 87)}L{pt(X - 21.6, 87)}Z' if False else f'M{pt(X - 24.8, 79.6)}C{pt(X - 23.6, 83)} {pt(X - 22.4, 86)} {pt(X - 20.8, 88.6)}L{pt(X + 20.8, 88.6)}C{pt(X + 22.4, 86)} {pt(X + 23.6, 83)} {pt(X + 24.8, 79.6)}Z', .95); s.fill(o3, f'M{pt(X + 3, 104)}C{pt(X + 17, 102)} {pt(X + 26, 88)} {pt(X + 26, 70)}L{pt(X + 14, 70)}C{pt(X + 15, 88)} {pt(X + 10, 100)} {pt(X + 1, 104)}Z', .4); s.draw(w, 1.3, ''.join(f'M{pt(X + q, 70)}C{pt(X + q, 88)} {pt(X + q * .6, 99)} {pt(X + q * .16, 104)}' for q in (-24.6, -14.6, 0, 14.6, 24.6)), 1); s.fill(w, mid(11, 103, 8, X), 1); s.window(''.join(rect(X + q - .9, 104.6, 1.8, 5) for q in (-3, 0, 3)), day=.4); s.fill(o1, dome(X, 111, 5.4, 6), .95); s.fill('#8f7a4f', mid(1.4, 116, 6, X) + f'M{pt(X - 5, 123)}C{pt(X - 2, 121)} {pt(X + 2, 121)} {pt(X + 5, 123)}L{pt(X, 118)}Z', .9)
    trees(s, -330, -100, -12, 30, '#a98fc4', 6, .16); trees(s, 100, 260, -12, 26, '#86a889', 8, .12); flat(s, -8, '#b9b7ae', .3); return s

def havana():
    s = Sight('havana', 'El Morro', 23.13, -82.38, 26, 158, glow='#ffd9a0'); s.mid = 10
    # The old town across the harbor, and the Capitolio's dome.
    r = random.Random(3); x = -320; cs = ['#e9b7a0', '#f0d99a', '#a9cfc4', '#e6c9d6', '#c9d9e6', '#f0c987']; i = 0
    while x < -84:
        w = r.uniform(13, 21); h = r.uniform(12, 25) * min(1, (-84 - x) / 40 + .4); s.fill(cs[i % 6], rect(x, -20, w, h + 20), -.1); s.window(grid(x + 2.4, 1, max(1, int((w - 2) / 4)), max(1, int(h / 6.4)), 1.9, 3.4, 4, 6.4, skip=3, seed=i), day=.3); x += w; i += 1
    s.fill('#ece6da', mid(66, 12, 22, -206) + mid(30, 34, 12, -206) + mid(24, 46, 12, -206) + dome(-206, 58, 12.4, 16) + mid(4, 73, 6, -206) + spire(-206, 78, 2, 6), .5); s.fill('#c2bdb4', ''.join(rect(-237 + i * 6, 14, 2, 17) for i in range(11)) + rect(-200, 46, 6, 12) + f'M{pt(-203, 74)}C{pt(-197, 72)} {pt(-193.6, 66)} {pt(-193.6, 58)}L{pt(-199, 58)}C{pt(-199, 66)} {pt(-201, 71)} {pt(-204, 74)}Z', .35)
    # The rock, the walls on it, and the lighthouse.
    s.fill('#8f8a7f', smooth([(-104, -60), (-84, -14), (-62, 2), (-40, 12), (-10, 16), (40, 20), (100, 22), (170, 18), (230, 0), (262, -50)], t=.6) + f'L{pt(262, -72)}L{pt(-104, -72)}Z', .35); s.fill('#6f6b64', ''.join(poly((x, y), (x + 8, y), (x + 14, y - 18), (x + 2, y - 14)) for x, y in ((-70, -2), (-46, 8), (-20, 12), (14, 15), (52, 17), (88, 18))), .2)
    a, b, w = '#cdbb98', '#a08d6c', '#dccdae'
    s.fill(a, poly((-62, 2), (-54, 40), (-14, 44), (-10, 10)), .8); s.fill(b, poly((-14, 44), (-10, 10), (26, 14), (24, 38)), .6); s.fill(a, poly((24, 14), (26, 50), (150, 54), (156, 16)), .8); s.fill(b, poly((70, 52), (74, 16), (156, 16), (150, 54)), .62); s.fill(w, poly((-55, 39), (-55, 42.4), (-13, 46.6), (-13, 43)) + poly((25, 49), (25, 52.6), (151, 56.6), (151, 53)), .95); s.fill(b, ''.join(rect(-50 + i * 9, 43 + i, 4, 3) for i in range(4)) + ''.join(rect(30 + i * 9, 52.6 + i * .3, 4, 3) for i in range(13)), .6); s.window(''.join(rect(x, y, 2.6, 4) for x, y in ((36, 30), (52, 30), (90, 32), (108, 32))), day=.4); s.fill(a, mid(8, 42, 9, -52) + dome(-52, 51, 4.6, 5), .85)
    X = 4; s.fill('#ede3cb', poly((X - 14, 14), (X + 14, 14), (X + 8, 118), (X - 8, 118)), .97); s.fill('#bcae90', poly((X + 4, 14), (X + 14, 14), (X + 8, 118), (X + 2.4, 118)), .7); s.fill('#6b6253', ''.join(gate(X - 3, y, 3.6, 8) for y in (34, 62, 90)), .24); s.window(''.join(gate(X - 3, y + .4, 2.6, 7) for y in (34, 62, 90)), day=0); s.fill('#f5edda', mid(24, 117, 3.4, X) + mid(20, 120, 3, X), 1); s.draw('#6b7480', .8, line((X - 11, 124), (X + 11, 124)) + ''.join(line((X + q, 120), (X + q, 124)) for q in range(-11, 12, 4)), .5); s.fill('#ede3cb', mid(12, 123, 7, X), .97); s.fill('#4a5566', mid(11, 130, 10, X), .2); s.window(mid(9.4, 131, 8.2, X), '#fff3cf', .5); s.fill('#7d8b99', dome(X, 140, 7, 8) + mid(1, 147, 9, X), .6)
    s.light(oval(X, 135, 5), '#fff6d8'); s.beam = (X, 135, 300)
    water(s, -8, '#6fb0c4'); s.fill('#f4f8fa', ''.join(oval(x, y, w_, h_) for x, y, w_, h_ in ((-92, -9, 12, 3), (-78, -7, 9, 4), (-106, -11, 10, 2.4), (-64, -12, 14, 3))), .3); return s

def rio():
    s = Sight('rio', 'Sugarloaf Mountain', -22.92, -43.2, 34, 172, glow='#ffc98e'); s.mid = -10
    s.fill('#9db4c9', smooth([(-330, -40), (-312, 40), (-290, 62), (-268, 50), (-244, 84), (-228, 96), (-214, 78), (-190, 54), (-160, 66), (-130, 48), (-80, 40), (30, 46), (90, 72), (112, 80), (134, 62), (170, 40), (220, 20), (262, -40)], t=.8), -.6)
    town(s, -330, -110, 8, 22, '#dfe3e6', 41, lit=.05, skip=3, ends=(60, 40))
    g, gd, rk, rd = '#6f9a72', '#567f5f', '#9a8f88', '#7a716c'
    s.fill(rk, smooth([(-178, -40), (-166, 10), (-150, 40), (-128, 62), (-104, 68), (-80, 62), (-62, 44), (-46, 20), (-30, -40)], t=.9) + 'Z', .35); s.fill(g, smooth([(-178, -40), (-168, 6), (-154, 30), (-140, 22), (-128, 40), (-112, 34), (-98, 50), (-84, 34), (-70, 38), (-56, 20), (-44, 14), (-30, -40)], t=.8) + 'Z', .3); s.fill(g, oval(-104, 67, 17, 3.4), .3)
    s.fill(rk, f'M{pt(-52, -40)}C{pt(-46, 40)} {pt(-40, 96)} {pt(-26, 130)}C{pt(-16, 154)} {pt(2, 164)} {pt(18, 160)}C{pt(40, 154)} {pt(52, 124)} {pt(60, 84)}C{pt(66, 54)} {pt(72, 20)} {pt(86, -40)}Z', .4); s.fill(rd, f'M{pt(18, 160)}C{pt(40, 154)} {pt(52, 124)} {pt(60, 84)}C{pt(66, 54)} {pt(72, 20)} {pt(86, -40)}L{pt(36, -40)}C{pt(34, 40)} {pt(38, 110)} {pt(18, 160)}Z', .22); s.fill('#b3a79e', f'M{pt(-20, 128)}C{pt(-26, 96)} {pt(-28, 60)} {pt(-26, 30)}C{pt(-18, 60)} {pt(-14, 100)} {pt(-8, 140)}Z' + f'M{pt(4, 150)}C{pt(-2, 120)} {pt(-2, 86)} {pt(2, 56)}C{pt(8, 90)} {pt(12, 126)} {pt(14, 152)}Z', .3); s.fill(g, smooth([(-56, -40), (-50, 14), (-36, 30), (-20, 20), (-4, 38), (14, 26), (32, 44), (50, 30), (66, 34), (78, 10), (90, -40)], t=.8) + 'Z', .3); s.fill(gd, smooth([(30, -40), (40, 30), (52, 26), (66, 32), (78, 10), (90, -40)], t=.8) + 'Z', .2); s.fill(g, f'M{pt(-10, 150)}C{pt(-2, 162)} {pt(20, 164)} {pt(32, 150)}C{pt(20, 157)} {pt(4, 157)} {pt(-10, 150)}Z', .3)
    # The cable car goes from one to the other.
    s.fill('#e6e8ea', rect(-110, 68, 14, 5) + rect(4, 160, 14, 5), .7); s.window(rect(-108, 69.4, 10, 2.4) + rect(6, 161.4, 10, 2.4), day=.4); s.draw('#5b6470', .8, f'M{pt(-97, 72)}C{pt(-66, 84)} {pt(-26, 116)} {pt(6, 163)}' + f'M{pt(-97, 73.6)}C{pt(-66, 86)} {pt(-26, 118)} {pt(6, 164.6)}' + line((-109, 72), (-230, -8)), .2); s.car = (-97, 72, -66, 84, -26, 116, 6, 163, 7, '#d8584a')
    s.light(''.join(oval(x, 1 + (i % 3) * 2, 1) for i, x in enumerate(range(-44, 84, 9))), '#ffd48a'); water(s, -6, '#6fb0c4'); s.fill('#ecdcb8', smooth([(-330, -60), (-300, -16), (-230, -10), (-150, -14), (-90, -24), (-50, -60)]) + 'Z', .2)
    for x, k in ((-92, 1), (-20, .7), (36, .8)): s.fill('#f7f5ef', f'M{pt(x, -8)}L{pt(x, -8 + 26 * k)}C{pt(x + 9 * k, -8 + 15 * k)} {pt(x + 12 * k, 4 * k - 8)} {pt(x + 12 * k, -8)}Z' + f'M{pt(x - 1.3, -8)}L{pt(x - 1.3, -8 + 21 * k)}L{pt(x - 8 * k, -8)}Z', .2); s.fill('#5f6f86', f'M{pt(x - 10 * k, -8.6)}L{pt(x + 14 * k, -8.6)}L{pt(x + 10 * k, -12)}L{pt(x - 8 * k, -12)}Z', .1)
    for x, y, h, l, k in ((-236, -20, 74, 8, 1.2), (-212, -20, 56, -5, 1), (112, -30, 92, -10, 1.4)): palm(s, x, y, h, l, k)
    return s

def saopaulo():
    s = Sight('saopaulo', 'Luz Station', -23.55, -46.63, 34, 176, glow='#ffd29a'); s.mid = 0
    for x, w, h, t in ((-292, 24, 84, 1), (-266, 26, 108, 2), (-238, 24, 92, 3), (-212, 26, 126, 4), (-184, 22, 102, 5), (-116, 26, 96, 6), (-88, 24, 114, 7), (-62, 22, 88, 8), (64, 24, 104, 9), (90, 26, 122, 10), (116, 24, 90, 11)): block(s, x, w, h, '#a9b7ca', '', seed=t, lit=-.45)
    a, b = '#e6e0d3', '#bdb6a8'; X = -150
    for hw, y0, y1 in ((21, -20, 104), (16, 100, 130), (11, 128, 146), (7, 144, 156)): s.fill(a, mid(hw * 2, y0, y1 - y0, X), .5); s.fill(b, rect(X + hw * .34, y0, hw * .66, y1 - y0), .35); s.window(''.join(rect(X - hw + 3 + i * 4.4, y, 1.9, 4) for i in range(int((hw * 2 - 4) / 4.4)) for y in range(max(8, y0 + 3), y1 - 5, 7)), day=.4)
    s.draw('#e6e0d3', 1.2, line((X, 156), (X, 176)), .5); s.fill('#d8584a', poly((X + .6, 176), (X + 13, 174.4), (X + 13, 167), (X + .6, 168)), .6)
    c, cd, w, d = '#c98f5f', '#9c6b46', '#f1e4cc', '#5f5a5e'; X = 6
    s.fill(c, rect(X - 112, -8, 224, 34), .8); s.fill('#6f7c88', rect(X - 114, 26, 228, 3) + poly((X - 112, 29), (X - 40, 29), (X - 46, 40), (X - 106, 40)) + poly((X + 40, 29), (X + 112, 29), (X + 106, 40), (X + 46, 40)), .4); s.fill(w, rect(X - 113, 24, 226, 2.4) + rect(X - 112, 8, 224, 1.8), .95); s.fill(w, ''.join(gate(X + q, -8, 11, 15.6) + gate(X + q, 10.4, 7.6, 12.6) for q in list(range(-104, -36, 13)) + list(range(39, 108, 13))), .9); s.fill(d, ''.join(gate(X + q, -8, 8.4, 14) + gate(X + q, 11, 5.4, 11) for q in list(range(-104, -36, 13)) + list(range(39, 108, 13))), .22); s.window(''.join(gate(X + q, -8, 7.4, 13.4) + gate(X + q, 11, 4.6, 10.4) for q in list(range(-104, -36, 13)) + list(range(39, 108, 13))), day=0)
    s.fill(c, mid(62, -8, 52, X), .92); s.fill(cd, rect(X + 14, -8, 17, 52), .6); s.fill(w, mid(64, 43, 3, X) + poly((X - 30, 46), (X + 30, 46), (X, 60)), .97); s.fill(d, gate(X, -8, 32, 34), .22); s.window(gate(X, -8, 29, 32) + ''.join(gate(X + q, 28, 5, 12) for q in (-22, 0, 22)), day=.2); s.fill(w, ''.join(rect(X + q - .9, -8, 1.8, 30) for q in (-6, 6)), .9)
    for q in (-33, 33): s.fill(c, mid(11, -8, 62, X + q), .92); s.fill(w, mid(13, 53, 2.4, X + q), 1); s.fill('#6f7c88', dome(X + q, 55, 6, 9) + mid(1, 63, 6, X + q), .5)
    # The clock tower. Its clock's the one that everybody in town used to go by.
    s.fill(c, mid(23, 54, 48, X), .97); s.fill(cd, rect(X + 4, 54, 7.5, 48), .68); s.fill(w, ''.join(rect(X + q - 1, 56, 2, 44) for q in (-10.6, 10.6)) + mid(25, 78, 2, X) + mid(27, 101, 3, X), 1); s.window(gate(X, 58, 7, 16), day=.4); s.fill('#fbf6ea', oval(X, 90, 8.6), 1.2); s.light(oval(X, 90, 8.6), '#fff0cc', much=.75); s.dial(X, 90, 7.8); s.fill(c, mid(20, 103, 14, X), .97); s.window(''.join(gate(X + q, 104, 4, 11) for q in (-5.4, 0, 5.4)), day=.3); s.fill(w, mid(24, 116, 2.6, X) + ''.join(spire(X + q, 118, 1.6, 9) for q in (-10.4, 10.4)), 1); s.fill('#6f7c88', f'M{pt(X - 10, 118)}C{pt(X - 9, 132)} {pt(X - 4, 138)} {pt(X, 144)}C{pt(X + 4, 138)} {pt(X + 9, 132)} {pt(X + 10, 118)}Z', .6); s.draw('#6f7c88', 1, line((X, 143), (X, 154)), .7)
    trees(s, -330, -100, -14, 28, '#7fa283', 6, .12); trees(s, 110, 262, -14, 28, '#7fa283', 9, .12); flat(s, -10, '#aab5a5', .25); return s

def buenosaires():
    s = Sight('buenosaires', 'Obelisco', -34.6, -58.4, 32, 178, glow='#ffe6c0'); s.mid = 0
    def house(x, w, h, c, roof, top, seed, lit):
        s.fill(c, rect(x, -16, w, h + 16), lit); s.fill('#ffffff', rect(x - 1, h - 1.4, w + 2, 2.6) + rect(x, 12, w, 1.6), lit); n_ = max(2, int((w - 4) / 8)); g = (w - 4) / n_; s.fill('#6f7c90', ''.join(rect(x + 2 + g * (j + .5) - 2, y, 4, 7) for y in range(17, int(h - 8), 12) for j in range(n_)), lit * .3); s.window(''.join(rect(x + 2 + g * (j + .5) - 1.7, y + .4, 3.4, 6.2) for y in range(17, int(h - 8), 12) for j in range(n_)), day=0); s.window(''.join(rect(x + 2 + g * (j + .5) - 2.8, -6, 5.6, 14) for j in range(n_)), day=.6)
        if top == 'd': m = x + w - 13 if x < -100 else x + 13; s.fill(c, mid(20, h, 10, m), lit); s.window(''.join(gate(m + q, h + 1, 3.4, 7) for q in (-5, 0, 5)), day=.3); s.fill(roof, dome(m, h + 10, 11, 16) + mid(4, h + 25, 5, m) + spire(m, h + 30, 1.8, 10), lit * .8)
        elif top == 'm': s.fill(roof, poly((x, h + 1), (x + w, h + 1), (x + w - 4, h + 14), (x + 4, h + 14)), lit * .6); s.window(''.join(rect(x + 7 + j * 9, h + 4, 3.4, 5.6) for j in range(int((w - 10) / 9))), day=.4)
    for x, w, h, t in ((-300, 24, 92, 1), (-240, 24, 118, 2), (-128, 26, 104, 3), (58, 22, 98, 4), (110, 24, 112, 5)): block(s, x, w, h, '#a5b4c9', '', seed=t, lit=-.5)
    house(-320, 58, 58, '#d9cbb2', '#6f7c8a', 'm', 1, .35); house(-262, 66, 72, '#e6dac2', '#5f7f86', 'd', 2, .5); house(-196, 46, 60, '#cfc2ae', '#6f7c8a', 'm', 3, .4); house(-150, 62, 78, '#e9dfca', '#6b7785', 'd', 4, .55); house(74, 62, 74, '#e6dac2', '#5f7f86', 'd', 5, .5); house(136, 58, 58, '#d9cbb2', '#6f7c8a', 'm', 6, .4)
    # Neon on the corner, as on every corner around here.
    s.fill('#3a4250', rect(-146, 80, 30, 15), .1); s.light(rect(-144, 82, 26, 1.4) + rect(-144, 91.6, 26, 1.4), '#ff6f8a'); s.light(rect(-141, 85.4, 20, 4), '#7fd0ff')
    a, b = '#f4f1e9', '#c3c6cb'; X = 0; s.fill('#8fb981', oval(X, -10, 62, 8), .3); s.fill('#dcd6c9', rect(X - 21, -10, 42, 6) + rect(X - 17, -5, 34, 6), .8); s.fill(a, poly((X - 13, 0), (X + 13, 0), (X + 9, 152), (X - 9, 152)), 1); s.fill(b, poly((X + 2.6, 0), (X + 13, 0), (X + 9, 152), (X + 1.8, 152)), .72); s.fill(a, poly((X - 9, 152), (X + 9, 152), (X, 176)), 1); s.fill(b, poly((X + 1.8, 152), (X + 9, 152), (X, 176)), .72); s.fill('#5f6a78', rect(X - 5.4, 140, 3, 7) + rect(X + 3.6, 140, 3, 7) + gate(X - 5, 0, 7, 13), .24); s.window(rect(X - 5, 140.6, 2.2, 5.8) + rect(X + 4, 140.6, 2.2, 5.8), day=0); s.draw(b, .6, line((X - 11.6, 36), (X + 11.6, 36)) + line((X - 10.6, 74), (X + 10.6, 74)) + line((X - 9.8, 112), (X + 9.8, 112)), .7); s.beacon(X, 176, 1.2)
    r = random.Random(2)
    for x, h in ((-292, 40), (-252, 46), (-208, 40), (-166, 46), (-116, 42), (-74, 34), (56, 34), (92, 44), (134, 40), (180, 34)): s.draw('#7a6a66', 1.7, line((x, -14), (x, h * .5)) + line((x, h * .2), (x - 6, h * .52)) + line((x, h * .25), (x + 7, h * .55)), .2); s.fill('#a48acb', ''.join(oval(x + r.uniform(-12, 12), h * .62 + r.uniform(-6, 9), r.uniform(7, 11), r.uniform(5, 8)) for _ in range(6)), .22)
    flat(s, -8, '#a3a9b3', .25); s.light(''.join(oval(x, -14 - (i % 2) * 5, 1.4, .9) for i, x in enumerate(range(-300, -30, 17))), '#ff7a6a', much=.8); s.light(''.join(oval(x, -14 - (i % 2) * 5, 1.4, .9) for i, x in enumerate(range(34, 200, 17))), '#fff0cc', much=.8); return s

ALL = [washington, boston, philadelphia, chicago, sanfrancisco, losangeles, lasvegas, seattle, stlouis, neworleans, miami, honolulu, toronto, montreal, vancouver, mexicocity, havana, rio, saopaulo, buenosaires]
