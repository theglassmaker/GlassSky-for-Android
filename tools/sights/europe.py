"""Europe, apart from London and Paris."""
import re
from kit import *

STONE, DARK = '#dccfb4', '#b3a386'

def rome():
    s = Sight('rome', 'Colosseum', 41.895, 12.49, 28, 108, glow='#ffc074'); s.mid = -34
    land(s, [(-330, -60), (-280, 14), (-230, 38), (-180, 44), (-120, 34), (-40, 44), (40, 52), (100, 44), (160, 20), (220, -20), (260, -60)], '#93b19b', -.4, 2.4, 4)
    a, b, c, d = '#dcc39a', '#b59a71', '#eedcb8', '#7a6348'
    X, R, H = -34, 118, 88
    # The inner wall looks out where the outer one is gone.
    s.fill(b, poly((X - 20, 0), (X + R - 6, 0), (X + R - 8, 52), (X - 20, 60)), .7)
    out = [(-R, 0), (-R + 1, H - 3), (-R + 14, H), (24, H), (28, H - 9), (34, H - 9), (37, H - 20), (44, H - 21), (47, H - 33), (55, H - 34), (58, H - 46), (67, H - 47), (70, H - 60), (78, H - 61), (80, 0)]
    s.fill(a, poly(*[(X + x, y) for x, y in out]), .95); s.fill(b, poly(*[(X + x, y) for x, y in ((40, 0), (40, H - 20.4), (44, H - 21), (47, H - 33), (55, H - 34), (58, H - 46), (67, H - 47), (70, H - 60), (78, H - 61), (80, 0))]), .62)
    def top(x): return at_([(p, q) for p, q in out[1:-1]], x)
    dk, lt = '', ''
    for tier, (y, h) in enumerate(((4, 17), (27, 16), (49, 15))):
        for i in range(-11, 12):
            t = i * 7.6; x = R * math.sin(math.radians(t)) ; w = 8.6 * math.cos(math.radians(t)) + .3
            if x < -R + 6: continue
            if x < 76 and y + h + 4 < top(max(-R + 1, min(78, x + w * .6))): dk += gate(X + x, y, w, h); lt += gate(X + x, y, max(.8, w - 1.6), h - 1)
            elif y < 40 and x > 60 and x < R - 8: dk += gate(X + x, y, w * .9, h * .8); lt += gate(X + x, y, max(.8, w * .9 - 1.6), h * .8 - 1)
    s.fill(d, dk, .16); s.window(lt, '#ffbe6e', 0)
    s.fill(c, ''.join(rect(X - R, y, min(R + 24, 0) if False else (R + e), 1.8) for y, e in ((23, 78), (45, 58), (67, 36), (H - 2, 24))), 1); s.fill(d, ''.join(rect(X + R * math.sin(math.radians(i * 7.6 + 3.8)) - 1.2, 74, 2.4 * math.cos(math.radians(i * 7.6)), 4) for i in range(-11, 2)), .2); s.draw(b, .5, line((X - R + 4, 70), (X + 34, 70)), .6)
    for x, h, w in ((-200, 62, 40), (-232, 50, 34), (74, 58, 38), (100, 46, 32)): pine(s, x, 2, h, w)
    land(s, [(-330, -60), (-270, -8), (-190, 5), (-60, 7), (60, 6), (150, 2), (220, -24), (270, -60)], '#a9b98d', .12)
    return s

def naples():
    s = Sight('naples', 'Vesuvius', 40.85, 14.26, 24, 132, glow='#ffb27a'); s.mid = -90
    s.fill('#7f95b0', smooth([(-330, -60), (-290, -6), (-250, 18), (-216, 44), (-186, 76), (-168, 94), (-156, 97), (-146, 88), (-134, 84), (-120, 98), (-104, 118), (-92, 126), (-80, 123), (-70, 126), (-58, 117), (-38, 92), (-10, 62), (30, 38), (80, 20), (140, 4), (200, -24), (250, -60)]) + f'L{pt(250, -72)}L{pt(-330, -72)}Z', -.15)
    s.fill('#647b99', smooth([(-92, 126), (-80, 123), (-70, 126), (-58, 117), (-38, 92), (-10, 62), (30, 38), (80, 20), (140, 4), (140, -60), (-40, -60), (-60, 20), (-78, 70), (-88, 104)], True, .7), -.15); s.fill('#e9edf2', ''.join(oval(-76 + i * 5, 134 + i * 6, 6 + i * 2.6, 4 + i * 1.4) for i in range(5)), -.3)
    town(s, -320, 220, 16, 34, '#e0c3a4', 181, lit=.2, skip=4, ends=(60, 60))
    # The castle on its rock in the sea.
    s.fill('#d3b98f', poly((18, 0), (18, 44), (40, 44), (40, 52), (66, 52), (66, 38), (96, 38), (96, 0)), .7); s.fill('#a98f68', poly((56, 0), (56, 52), (66, 52), (66, 38), (96, 38), (96, 0)), .5); s.window(''.join(rect(x, y, 2.4, 3.6) for x, y in ((24, 28), (32, 28), (46, 36), (60, 36), (72, 24), (82, 24), (90, 24), (24, 14), (36, 14), (50, 16), (70, 10), (84, 10))), day=.4); s.fill('#d3b98f', ''.join(rect(x, y, 3, 2.6) for x, y in [(18 + i * 5.4, 44) for i in range(4)] + [(41 + i * 5.4, 52) for i in range(5)] + [(68 + i * 5.4, 38) for i in range(5)]), .7)
    s.fill('#8db4cc', smooth([(-330, -60), (-270, 6), (-150, 14), (0, 14), (130, 9), (200, -10), (260, -60)]) + f'L{pt(260, -72)}L{pt(-330, -72)}Z', .06)
    pine(s, -206, 4, 74, 52)
    for x, k in ((-60, 1), (-22, .7)): s.fill('#f4f1ea', f'M{pt(x, 14)}L{pt(x, 14 + 30 * k)}C{pt(x + 10 * k, 14 + 18 * k)} {pt(x + 13 * k, 14 + 8 * k)} {pt(x + 14 * k, 14)}Z' + f'M{pt(x - 1.4, 14)}L{pt(x - 1.4, 14 + 25 * k)}L{pt(x - 9 * k, 14)}Z', .2); s.fill('#6b5546', poly((x - 11 * k, 12.6), (x + 16 * k, 12.6), (x + 12 * k, 8.4), (x - 7 * k, 8.4)), .1)
    return s

def venice():
    s = Sight('venice', 'St Mark’s Campanile', 45.437, 12.335, 17, 196, glow='#ffcf94')
    p, q, w, g = '#d58a6b', '#ab6a4f', '#f0e6d6', '#5f9a86'
    # The Doge's Palace, white below and pink above.
    s.fill('#e8c9b8', rect(-206, 38, 160, 34), .7); s.draw('#d8ab98', .5, ''.join(line((-206 + i * 8, 38), (-206 + min(160, i * 8 + 34), 38 + min(34, 160 - i * 8 if i * 8 > 126 else 34))) for i in range(20)), .5); s.fill(w, rect(-206, 4, 160, 34.6), .8)
    s.fill('#8a7462', ''.join(gate(-201 + i * 7.4, 23, 5, 12) for i in range(21)) + ''.join(gate(-198.6 + i * 11.4, 4, 8, 15) for i in range(14)), .25); s.window(''.join(gate(-198.6 + i * 11.4, 4, 6.4, 14) for i in range(14)) + ''.join(gate(-190 + i * 24, 46, 8, 17) for i in range(6)), '#ffcf8a', .25); s.fill(w, ''.join(poly((-206 + i * 5.7, 72), (-203.4 + i * 5.7, 72), (-204.7 + i * 5.7, 78)) for i in range(28)) + rect(-206, 71, 160, 1.6), .9)
    # The library on the other side.
    s.fill(w, rect(36, 4, 110, 38), .7); s.fill('#8a7462', ''.join(gate(41 + i * 9, 6, 6, 14) for i in range(12)) + ''.join(gate(41 + i * 9, 25, 5, 11) for i in range(12)), .25); s.window(''.join(gate(41 + i * 9, 6, 4.6, 13) for i in range(12)), '#ffcf8a', .1)
    # The tower.
    s.fill(p, mid(30, 0, 116), .95); s.fill(q, rect(5, 0, 10, 116), .68); s.draw(q, .8, ''.join(line((x, 6), (x, 108)) for x in (-9, -3, 3, 9)), .5); s.fill(w, mid(33, 114, 3), 1); s.window(''.join(rect(-1, y, 2, 4) for y in (20, 42, 64, 86)), day=.4)
    s.fill(w, mid(30, 117, 22), 1); s.fill('#cfc3af', rect(5, 117, 10, 22), .72); s.fill('#5e4b3f', ''.join(gate(x, 119, 4.4, 15) for x in (-10, -3.4, 3.4, 10)), .2); s.window(''.join(gate(x, 119, 3.4, 14) for x in (-10, -3.4, 3.4, 10)), '#ffcf8a', 0); s.fill(w, mid(34, 138, 3), 1); s.fill(p, mid(28, 141, 15), .95); s.fill(q, rect(5, 141, 9, 15), .68); s.fill('#e8b85c', oval(0, 148.6, 3.6), .9); s.fill(w, mid(31, 155, 2), 1)
    s.fill(g, spire(0, 157, 14, 33), .8); s.fill('#46796a', poly((2, 157), (14, 157), (0, 190)), .6); s.fill('#edbe58', both((1.4, 188), (1.8, 192), (.4, 197)) + poly((-4.4, 194), (0, 191), (4.4, 194), (0, 192.6)), 1.3)
    s.fill('#8fb8c6', smooth([(-330, -60), (-280, 0), (-160, 5), (0, 5), (130, 4), (200, -12), (260, -60)]) + f'L{pt(260, -72)}L{pt(-330, -72)}Z', .06)
    # A gondola, and the poles for others.
    s.draw('#4a4f58', 1.3, ''.join(line((x, -10), (x + .8, 26 + i % 3 * 4)) for i, x in enumerate((-236, -222, -40, -30, 26, 60, 78))), .2); s.draw('#d8584a', .8, ''.join(line((x + .5, 14 + j * 5), (x + .8, 16.4 + j * 5)) for x in (-236, -222, 60) for j in range(2)), .2)
    g0 = -118; s.fill('#2f3440', smooth([(g0 - 46, 22), (g0 - 42, 13), (g0 - 24, 7.6), (g0, 6.4), (g0 + 24, 7.4), (g0 + 42, 12), (g0 + 51, 25), (g0 + 53, 25), (g0 + 46, 9), (g0 + 26, 2.6), (g0, 1), (g0 - 26, 2.6), (g0 - 45, 9)], True, .8), .15); s.fill('#c23f3a', rect(g0 - 10, 7, 14, 3), .3); s.fill('#2f3440', oval(g0 + 26, 31.4, 2.4) + poly((g0 + 23.4, 8), (g0 + 28.6, 8), (g0 + 28, 28.6), (g0 + 24, 28.6)), .15); s.fill('#eef0f3', rect(g0 + 23.8, 18, 4.4, 9), .2); s.draw('#7b6a58', .9, line((g0 + 20, 36), (g0 + 40, -2)), .2); s.fill('#e3c37a', oval(g0 + 26, 34, 4.4, 1.2), .2)
    return s

def florence():
    s = Sight('florence', 'Florence Cathedral', 43.77, 11.256, 17, 158, glow='#ffca8c')
    land(s, [(-330, -60), (-290, 20), (-246, 50), (-200, 58), (-150, 74), (-100, 62), (-50, 76), (10, 66), (70, 80), (120, 60), (180, 22), (230, -20), (270, -60)], '#94b094', -.4, 2.2, 5)
    for x, h in ((-262, 34), (-250, 40), (-238, 32), (108, 40), (120, 34), (132, 42)): cypress(s, x, 40 if x < 0 else 34, h)
    roofs(s, -320, 220, 12, '#e6cda6', '#c27757', 21)
    w, sh, gr, red, rd = '#f2ece0', '#cfc6b5', '#7fa08c', '#c96b47', '#9f4f33'
    s.fill(w, rect(-66, 0, 60, 56), .9); s.fill(red, poly((-68, 56), (-6, 56), (-6, 72), (-60, 72)), .7); s.fill(gr, ''.join(rect(-64 + i * 9.6, 8, 1, 46) for i in range(7)) + rect(-66, 28, 60, 1.2) + rect(-66, 48, 60, 1.2), .6); s.fill('#6d5b4c', ''.join(oval(-52 + i * 18, 42, 4) for i in range(3)), .25); s.window(''.join(oval(-52 + i * 18, 42, 3.2) for i in range(3)) + ''.join(gate(-52 + i * 18, 8, 4, 17) for i in range(3)), '#ffcf8a', .2)
    # The drum, and the dome that nobody knew how to build.
    s.fill(w, mid(82, 0, 62, 16), .95); s.fill(sh, rect(36, 0, 21, 62), .7); s.fill(gr, mid(82, 30, 1.2, 16) + mid(82, 58, 1.4, 16) + ''.join(rect(16 + x, 4, 1.1, 54) for x in (-40, -22, -4, 14, 32)), .6); s.fill('#6d5b4c', ''.join(oval(16 + x, 45, 6.2) for x in (-31, -1, 28)), .25); s.window(''.join(oval(16 + x, 45, 5) for x in (-31, -1, 28)), '#ffcf8a', 0); s.fill(w, mid(88, 61, 3, 16), 1)
    D = f'M{pt(-25, 64)}C{pt(-25, 94)} {pt(-8, 122)} {pt(10, 133)}L{pt(22, 133)}C{pt(40, 122)} {pt(57, 94)} {pt(57, 64)}Z'; s.fill(red, D, .95); s.fill(rd, f'M{pt(30, 64)}C{pt(31, 94)} {pt(26, 122)} {pt(19, 133)}L{pt(22, 133)}C{pt(40, 122)} {pt(57, 94)} {pt(57, 64)}Z', .72)
    s.draw(w, 1.5, f'M{pt(-25, 64)}C{pt(-25, 94)} {pt(-8, 122)} {pt(10, 133)}' + f'M{pt(1, 64)}C{pt(1, 94)} {pt(7, 122)} {pt(13.4, 133)}' + f'M{pt(30, 64)}C{pt(31, 94)} {pt(26, 122)} {pt(18.6, 133)}' + f'M{pt(57, 64)}C{pt(57, 94)} {pt(40, 122)} {pt(22, 133)}', .95)
    s.fill(w, mid(15, 132, 3, 16) + mid(9, 135, 10, 16), 1); s.fill('#6d5b4c', ''.join(gate(16 + x, 136, 1.6, 7) for x in (-2.6, 0, 2.6)), .2); s.fill(w, spire(16, 145, 5.4, 9), 1); s.fill('#e8b85c', oval(16, 156, 2.3), 1.3); s.draw('#e8b85c', .8, line((16, 157), (16, 163)) + line((14, 160.6), (18, 160.6)), 1.3)
    # Giotto's tower.
    x = -86; s.fill(w, mid(27, 0, 126, x), .97); s.fill(sh, rect(x + 5, 0, 8.5, 126), .7); s.fill(gr, ''.join(mid(27, y, 1.2, x) for y in (22, 44, 66, 90)) + rect(x - 11.4, 4, 1, 118) + rect(x + 2.6, 4, .9, 118), .6); s.fill('#c98f78', ''.join(mid(24, y, .8, x) for y in (30, 52, 74, 98)), .6); s.fill('#6d5b4c', ''.join(gate(x + e, y, 4.6, 15) for y in (48, 70) for e in (-5.4, 5.4)) + gate(x, 95, 10, 24), .2); s.window(''.join(gate(x + e, y, 3.6, 14) for y in (48, 70) for e in (-5.4, 5.4)) + gate(x, 95, 8.6, 23), '#ffcf8a', 0); s.fill(w, mid(32, 125, 3.4, x) + ''.join(rect(x - 16 + i * 4.4, 128, 2.6, 3) for i in range(8)), 1); s.fill(red, poly((x - 13, 131), (x + 13, 131), (x, 138)), .8)
    return s

def pisa():
    s = Sight('pisa', 'Leaning Tower', 43.716, 10.40, 13, 178, glow='#ffdba6')
    land(s, [(-330, -60), (-290, 20), (-240, 48), (-190, 60), (-140, 48), (-80, 60), (-20, 46), (50, 58), (110, 40), (170, 10), (230, -30), (270, -60)], '#93b19c', -.5, 2, 5)
    w, sh, d, le = '#f2ebdd', '#cdc3b0', '#8f8371', '#b9c4cf'
    # The cathedral, with the dome at its back.
    s.fill(w, rect(-214, 0, 116, 44), .8); s.fill('#a9b4bf', poly((-216, 44), (-96, 44), (-104, 58), (-206, 58)), .5); s.fill(w, rect(-194, 52, 84, 14), .8); s.fill('#a9b4bf', poly((-196, 66), (-108, 66), (-116, 76), (-190, 76)), .5); s.fill(d, ''.join(gate(-208 + i * 8.6, 4, 5, 16) for i in range(13)) + ''.join(gate(-208 + i * 8.6, 25, 5, 14) for i in range(13)), .35); s.window(''.join(gate(-208 + i * 8.6, 4, 3.6, 15) for i in range(13)), '#ffd694', .1)
    s.fill(w, mid(36, 60, 20, -170), .8); s.fill('#9fb0bf', f'M{pt(-189, 79)}C{pt(-188, 96)} {pt(-180, 104)} {pt(-170, 108)}C{pt(-160, 104)} {pt(-152, 96)} {pt(-151, 79)}Z', .6); s.draw('#e3c37a', .9, line((-170, 107), (-170, 114)), .9)
    s.fill('#8fb981', smooth([(-330, -60), (-280, -2), (-180, 3), (0, 4), (120, 3), (190, -10), (260, -60)]) + f'L{pt(260, -72)}L{pt(-330, -72)}Z', .12)
    # Everything in it leans, but the ground doesn't.
    T = lambda path: turn(path, 5.2, 0, 4)
    s.fill(w, T(mid(50, 2, 21)), .95); s.fill(sh, T(rect(8, 2, 17, 21)), .7); s.fill(d, T(''.join(gate(x, 3, 4.4 * c, 15) for x, c in ((-20, .6), (-12, .9), (-3, 1), (6.4, 1), (14.6, .9), (21.4, .6)))), .4); s.fill(w, T(mid(54, 22, 3)), 1)
    for i in range(6):
        y = 25 + i * 20.4
        s.fill(sh, T(mid(41, y, 19)), .5); s.fill(d, T(''.join(gate(R_ * math.sin(math.radians(t)), y + 1, max(1, 5.6 * math.cos(math.radians(t))), 15) for R_ in (23,) for t in range(-72, 80, 16))), .28); s.window(T(''.join(gate(23 * math.sin(math.radians(t)), y + 1, max(.8, 4.4 * math.cos(math.radians(t))), 14) for t in range(-72, 80, 16))), '#ffd08a', 0)
        s.fill(w, T(''.join(rect(23.6 * math.sin(math.radians(t + 8)) - .7, y, 1.5, 14.6) for t in range(-88, 84, 16))), 1); s.fill(w, T(mid(49.4, y + 16.6, 3.8)), 1); s.fill(sh, T(rect(8, y + 16.6, 16.7, 3.8)), .75)
    y = 25 + 6 * 20.4; s.fill(w, T(mid(36, y, 20)), .97); s.fill(sh, T(rect(6, y, 12, 20)), .7); s.fill(d, T(''.join(gate(x, y + 2, 5, 14) for x in (-11, -1, 9))), .25); s.window(T(''.join(gate(x, y + 2, 4, 13) for x in (-11, -1, 9))), '#ffd08a', 0); s.fill(w, T(mid(39, y + 19, 2.6)), 1); s.draw('#7b8794', .8, T(line((0, y + 21), (0, y + 33))), .3); s.fill('#d8584a', T(poly((0, y + 33), (11, y + 30.4), (0, y + 27))), .5)
    # From where most people stand it leans to the right. It was drawn the other way round.
    def flip(d):
        d = re.sub(r'R(-?[\d.]+),(-?[\d.]+) ([\d.]+),', lambda m: f'R{n(-float(m[1]) - float(m[3]))}|{m[2]} {m[3]}|', d)
        return re.sub(r'(-?[\d.]+),(-?[\d.]+)', lambda m: f'{n(-float(m[1]))},{m[2]}', d).replace('|', ',')
    s.parts = [(k, c, l, t, flip(d)) for k, c, l, t, d in s.parts]
    return s

def milan():
    s = Sight('milan', 'Milan Cathedral', 45.465, 9.19, 25, 168, glow='#ffdfb4')
    town(s, -330, 240, 24, 56, '#a3b1c4', 191, skip=4, ends=(100, 70))
    # What's new in town.
    s.fill('#8fa6c4', f'M{pt(-196, -72)}L{pt(-194, 96)}C{pt(-190, 108)} {pt(-180, 114)} {pt(-172, 116)}L{pt(-168, -72)}Z' + poly((-172, 100), (-169, 100), (-170, 146)), -.3); s.window(grid(-192, 6, 8, 21, 1.2, 1.9, 2.75, 4.2, skip=4, seed=3), day=0)
    w, sh, d = '#f1e9e2', '#cbc0ba', '#93867f'; X = -14
    # Spires behind spires.
    s.fill(sh, ''.join(rect(X + x - 1.2, 0, 2.4, h - 14) + spire(X + x, h - 14, 1.9, 14) for x, h in ((-70, 82), (-54, 96), (-40, 104), (-26, 118), (26, 118), (40, 104), (54, 96), (70, 82), (-12, 120), (12, 120))), .75)
    s.fill(w, both((9, 90), (7, 104), (4.6, 118), (2.4, 138), (1, 152), (.5, 158)).replace('M', 'M') if False else poly(*[(X + a, b) for a, b in ((-10, 80), (10, 80), (7.4, 104), (4.6, 118), (2.2, 138), (.9, 156), (-.9, 156), (-2.2, 138), (-4.6, 118), (-7.4, 104))]), .95); s.fill(sh, poly(*[(X + a, b) for a, b in ((1.6, 80), (10, 80), (7.4, 104), (4.6, 118), (2.2, 138), (.9, 156), (.2, 156))]), .7); s.draw(d, .5, ''.join(line((X - a, b), (X + a, b)) for a, b in ((8, 98), (6, 111), (4, 124), (2.4, 137))), .5)
    s.fill('#edbe58', poly((X - 1.6, 156), (X + 1.6, 156), (X + 1, 163), (X - 1, 163)) + oval(X, 164.4, 1.5), 1.4); s.draw('#edbe58', .7, line((X + 1, 161), (X + 3.4, 166)), 1.4)
    # The front.
    F = [(-82, 0), (-82, 52), (-62, 58), (-62, 68), (-40, 77), (-40, 84), (-20, 92), (0, 99), (20, 92), (40, 84), (40, 77), (62, 68), (62, 58), (82, 52), (82, 0)]
    s.fill(w, poly(*[(X + a, b) for a, b in F]), .97); s.fill(sh, poly(*[(X + a, b) for a, b in ((30, 0), (30, 88), (40, 84), (40, 77), (62, 68), (62, 58), (82, 52), (82, 0))]), .7)
    for x, h in ((-82, 74), (-62, 88), (-40, 104), (-20, 114), (20, 114), (40, 104), (62, 88), (82, 74)): s.fill(w if x < 25 else sh, rect(X + x - 2.8, 0, 5.6, h - 20) + rect(X + x - 1.6, h - 20, 3.2, 8) + spire(X + x, h - 12, 2.2, 14), 1 if x < 25 else .8); s.draw(d, .5, line((X + x, 4), (X + x, h - 24)), .4)
    s.fill(d, ''.join(gate(X + x, 4, w_, h) for x, w_, h in ((0, 15, 28), (-30, 11, 22), (30, 11, 22), (-51, 9, 19), (51, 9, 19), (-72, 8, 17), (72, 8, 17))) + ''.join(gate(X + x, y, w_, h) for x, y, w_, h in ((0, 42, 14, 34), (-30, 38, 8, 24), (30, 38, 8, 24), (-51, 32, 7, 18), (51, 32, 7, 18), (-72, 28, 6, 14), (72, 28, 6, 14))), .25); s.window(''.join(gate(X + x, y, w_ - 1.6, h - 1.4) for x, y, w_, h in ((0, 42, 14, 34), (-30, 38, 8, 24), (30, 38, 8, 24), (-51, 32, 7, 18), (51, 32, 7, 18), (-72, 28, 6, 14), (72, 28, 6, 14))) + gate(X, 4, 12, 26), '#ffcf8a', .06)
    s.draw(w, .8, line((X, 42), (X, 74)) + ''.join(line((X + x, 38), (X + x, 60)) for x in (-30, 30)), .9)
    s.fill('#c9c0b9', rect(-120, -8, 214, 10), .5)
    return s

def barcelona():
    s = Sight('barcelona', 'Sagrada Família', 41.39, 2.17, 24, 202, glow='#ffca86')
    land(s, [(-330, -60), (-290, 16), (-250, 50), (-206, 74), (-160, 64), (-110, 82), (-60, 66), (0, 54), (60, 64), (120, 44), (180, 10), (230, -30), (270, -60)], '#8dac9a', -.45, 2.2, 6)
    town(s, -330, 240, 18, 36, '#cbbca8', 201, lit=-.1, skip=4, ends=(80, 70))
    a, b, c, d = '#d8bd92', '#ac9067', '#ecd7b2', '#75603f'
    def horn(x, y, w, h, top, holes=True, col_=(a, b)):
        P = [(1, 0), (.98, .15), (.93, .32), (.85, .5), (.72, .68), (.55, .84), (.36, .96), (.3, 1)]
        s.fill(col_[0], smooth([(x - w * p, y + h * q) for p, q in P]) + 'L' + smooth([(x + w * p, y + h * q) for p, q in reversed(P)])[1:] + 'Z', .97); s.fill(col_[1], 'M' + pt(x + w * .2, y) + 'L' + smooth([(x + w * p, y + h * q) for p, q in P])[1:] + f'L{pt(x + w * .05, y + h)}Z', .68)
        if holes: s.fill(d, ''.join(rect(x + w * p * (-1 + 2 * (i + .5) / 4) * .84 - w * .07, y + h * q, w * .14, h * .035) for q, p in ((.3, .93), (.37, .9), (.44, .87), (.51, .83), (.58, .79), (.65, .74), (.72, .68), (.79, .6), (.86, .52)) for i in range(4)), .2); s.window(''.join(rect(x + w * p * (-1 + 2 * (i + .5) / 4) * .84 - w * .07, y + h * q, w * .14, h * .035) for q, p in ((.3, .93), (.37, .9), (.44, .87), (.51, .83), (.58, .79), (.65, .74), (.72, .68), (.79, .6), (.86, .52)) for i in range(4)), '#ffd08a', 0)
        s.fill(c, spire(x, y + h, w * .3, top * .55), 1); s.fill(('#d8584a', '#e8b84c', '#5f9fc8', '#6fae86')[int(abs(x)) % 4], oval(x, y + h + top * .5, w * .24, w * .3), 1.1); s.draw(c, .8, line((x, y + h + top * .5), (x, y + h + top)), 1)
    # The tallest one in the middle, and the star next to it.
    horn(0, 20, 15, 142, 12, False); s.fill(c, rect(-1.4, 172, 2.8, 26) + rect(-6.6, 184, 13.2, 2.8), 1.2); s.light(rect(-1.4, 172, 2.8, 26) + rect(-6.6, 184, 13.2, 2.8), '#fff3cf', much=.9); s.draw(b, .6, ''.join(line((-14 * k, y), (14 * k, y)) for y, k in ((60, .95), (80, .9), (100, .83), (120, .72), (140, .56))), .5)
    horn(-27, 14, 11, 116, 8, False); st = ''.join('ML'[i > 0] + pt(-27 + math.sin(math.radians(i * 36)) * (7.4 if i % 2 == 0 else 3), 142 + math.cos(math.radians(i * 36)) * (7.4 if i % 2 == 0 else 3)) for i in range(10)) + 'Z'; s.fill('#f3e6c4', st, 1.2); s.light(st, '#fff3cf')
    horn(26, 14, 10, 104, 8, False)
    for x, h in ((-49, 88), (-33, 102), (16, 102), (32, 88), (46, 76)): horn(x, 0, 8.4, h, 15)
    # The front they've been building since 1882.
    s.fill(a, f'M{pt(-60, -40)}L{pt(-60, 30)}C{pt(-48, 40)} {pt(-40, 60)} {pt(-10, 72)}C{pt(20, 60)} {pt(36, 40)} {pt(54, 30)}L{pt(54, -40)}Z', .9); s.fill(b, f'M{pt(18, -40)}L{pt(16, 58)}C{pt(30, 46)} {pt(40, 36)} {pt(54, 30)}L{pt(54, -40)}Z', .65)
    s.fill(d, ''.join(f'M{pt(x - w, 0)}L{pt(x - w, h * .5)}C{pt(x - w * .8, h * .8)} {pt(x - w * .3, h * .95)} {pt(x, h)}C{pt(x + w * .3, h * .95)} {pt(x + w * .8, h * .8)} {pt(x + w, h * .5)}L{pt(x + w, 0)}Z' for x, w, h in ((-10, 11, 44), (-38, 8, 31), (30, 8, 31))), .25); s.window(''.join(f'M{pt(x - w, 0)}L{pt(x - w, h * .5)}C{pt(x - w * .8, h * .8)} {pt(x - w * .3, h * .95)} {pt(x, h)}C{pt(x + w * .3, h * .95)} {pt(x + w * .8, h * .8)} {pt(x + w, h * .5)}L{pt(x + w, 0)}Z' for x, w, h in ((-10, 9.4, 42), (-38, 6.6, 29), (30, 6.6, 29))), '#ffc06e', 0)
    s.fill('#6f9c6c', spire(-10, 62, 7, 22) + oval(-10, 62, 7, 3), .6); s.fill('#f4f1ea', ''.join(oval(-10 + x, y, 1, .8) for x, y in ((-3, 65), (3, 67), (0, 72), (-1.6, 76))), .8)
    trees(s, -290, 230, -10, 16, '#789f7c', 8, .12)
    return s

def madrid():
    s = Sight('madrid', 'Puerta de Alcalá', 40.417, -3.70, 28, 112, glow='#ffd39a')
    land(s, [(-330, -60), (-290, 10), (-240, 38), (-190, 56), (-130, 48), (-70, 64), (-10, 50), (60, 60), (120, 40), (180, 8), (230, -30), (270, -60)], '#9fb3bd', -.6, 1.4, 5)
    # The four towers in the north.
    for x, w, h, q in ((-214, 13, 112, 1), (-194, 12, 104, 2), (-176, 13, 118, 3), (-157, 12, 100, 4)): block(s, x, w, h, '#93a8c4', poly((x - w / 2, h), (x + w / 2, h), (x + w / 2, h + 5)) if q % 2 else '', seed=q, lit=-.4)
    trees(s, -320, 260, 8, 26, '#7fa283', 6, .12)
    g, gd, w, d = '#c9c3b8', '#a19a8e', '#eee8da', '#6d655a'; X = -14
    s.fill('#b8b1a5', mid(214, -12, 16, X), .5)
    for q in (-1, 1): s.fill(g if q < 0 else gd, rect(X + (q * 94 if q < 0 else 66), 4, 28, 46) + ''.join(through(x, 4, 12, 0) for x in ()), .8 if q < 0 else .65); s.fill(d, rect(X + q * 80 - 6.4, 4, 12.8, 25), .25); s.window(rect(X + q * 80 - 5, 4, 10, 24), '#ffcf8a', 0); s.fill(w, rect(X + (q * 95 if q < 0 else 65), 49, 30, 3.4), .95)
    body = ''.join(through(X + x, 4, 23, 45) for x in (-43, 0, 43)); s.fill(gd, ''.join(rect(X + x - 17, 4, 34, 54) + through(X + x, 4, 19, 42) for x in (-43, 0, 43)), .55); s.fill(g, ''.join(rect(X + a_, 4, b_ - a_, 58) for a_, b_ in ((-66, -21.5), (-21.5, 21.5), (21.5, 66))) + body, .92); s.light(''.join(gate(X + x, 4, 19, 42) for x in (-43, 0, 43)), '#ffc987', much=.14)
    s.fill(w, ''.join(rect(X + x, 6, 4, 50) for x in (-65, -29, -20.4, -15.4 - 9 + 7, 16.4 - 1, 25, 61) if x not in (-17.4,)) + ''.join(rect(X + x - 1, 54, 6, 3) for x in (-65, -29, 25, 61)), .97); s.draw(w, 1.5, ''.join(gate(X + x, 4, 26, 47) for x in (-43, 0, 43)), .95); s.fill(w, rect(X - 69, 58, 138, 4.4) + rect(X - 71, 62, 142, 2.2), 1); s.fill(gd, rect(X + 48, 58, 21, 4.4), .7)
    # What's on top of it.
    s.fill(g, rect(X - 26, 64, 52, 20), .92); s.fill(gd, rect(X + 12, 64, 14, 20), .7); s.fill(w, rect(X - 28, 83, 56, 2.6), 1); s.fill(w, f'M{pt(X - 27, 85.6)}C{pt(X - 16, 96)} {pt(X + 16, 96)} {pt(X + 27, 85.6)}Z', .95); s.draw(d, .8, ''.join(line((X + x, y), (X + x + 5, y)) for y in (77, 73, 69) for x in range(-18, 14, 7)), .3)
    s.fill(w, oval(X, 97, 5.4, 6.4) + ''.join(poly((X + x - 3, 64.4), (X + x + 3, 64.4), (X + x + 2, 71), (X + x - 2, 71)) + oval(X + x, 72.6, 1.9) for x in (-61, -38, 38, 61)) + poly((X - 15, 88), (X - 9, 91), (X - 11, 101), (X - 13, 101)) + oval(X - 12, 103, 2.1) + poly((X + 15, 88), (X + 9, 91), (X + 11, 101), (X + 13, 101)) + oval(X + 12, 103, 2.1), 1); s.fill('#d8584a', oval(X, 97, 2.6, 3.2), .8)
    s.fill('#d98aa0', ''.join(oval(-130 + i * 7, -4 + (i % 3), 4.4, 3.4) for i in range(35)), .3); land(s, [(-330, -60), (-260, -14), (-160, -6), (0, -5), (120, -7), (190, -20), (250, -60)], '#8fb07d', .12)
    return s

ALL = [rome, naples, venice, florence, pisa, milan, barcelona, madrid]
