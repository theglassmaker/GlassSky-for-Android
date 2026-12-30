"""The ones in Korea, apart from Seoul."""
from kit import *

def busan():
    s = Sight('busan', 'Gwangan Bridge', 35.155, 129.09, 22, 150, glow='#8fb2ff')
    land(s, [(-330, -60), (-290, -20), (-250, 20), (-214, 46), (-186, 40), (-150, 52), (-118, 34), (-84, 20), (-40, 4), (20, -30), (60, -60)], '#6f9c88', .1, 2.4, 3)
    # Marine City.
    for x, w, h, q in ((58, 13, 92, 1), (74, 12, 116, 2), (89, 13, 104, 3), (104, 12, 80, 4), (120, 14, 60, 5), (138, 14, 40, 6)):
        s.fill('#93aac6', f'M{pt(x - w / 2, -72)}L{pt(x - w / 2, h - 12)}C{pt(x - w / 2, h - 3)} {pt(x - w * .1, h + 1)} {pt(x + w / 2, h + 3)}L{pt(x + w / 2, -72)}Z', -1); s.window(grid(x - w / 2 + 1.9, 10, 4, int((h - 26) / 4.1), 1.3, 1.9, 2.8, 4.1, skip=4, seed=q), day=0)
    white, shade = '#eef1f5', '#c3cbd6'; L, R, T, D = -172, 28, 124, 40
    main = curve(L, T, R, T, 52, 40); left = curve(-268, 46, L, T, 66, 16); right = curve(R, T, 124, 46, 66, 16); all_ = left[:-1] + main + right[1:]
    s.draw(white, .55, ''.join(line((x, D + 5), (x, at_(all_, x))) for x in range(-262, 122, 7) if abs(x - L) > 4 and abs(x - R) > 4), .5)
    s.draw(white, 1.5, line_(all_), .9)
    # Two decks, one above the other.
    s.fill(shade, poly((-330, 30), (-250, D - 3), (110, D - 3), (190, 30), (190, 34), (110, D + 6), (-250, D + 6), (-330, 34)), .7)
    s.parts.append(('h', '#000000', 0, 0, ''.join(poly((x, D - .8), (x + 6, D - .8), (x + 3, D + 3.4)) + poly((x + 3.8, D + 3.8), (x + 9.4, D + 3.8), (x + 6.6, D - .4)) for x in range(-248, 104, 7))))
    s.fill(white, rect(-250, D + 5, 360, 1.7), .9)
    for x in (L, R):
        for q in (-1, 1): s.fill(white if q < 0 else shade, poly((x + q * 7.4 - 2, -60), (x + q * 7.4 + 2, -60), (x + q * 5.2 + 1.7, T), (x + q * 5.2 - 1.7, T)), .95 if q < 0 else .75)
        for y, h in ((T - 5, 5), (90, 3.4), (62, 3.4), (D - 12, 4)): s.fill(white, rect(x - 6.4, y, 12.8, h), .9)
        s.fill('#b9c2ce', rect(x - 13, -60, 26, 64), .3); s.beacon(x, T + 2, 1.2)
    s.light(bulbs(main, 5.2, .95) + bulbs(left, 5.2, .95) + bulbs(right, 5.2, .95), '#a9c4ff'); s.light(rect(-250, D + 1.2, 360, 1.1), '#c79bff', much=.9)
    return s

def incheon():
    s = Sight('incheon', 'Incheon Bridge', 37.452, 126.68, 19, 172, glow='#bcd4ff')
    land(s, [(-330, -60), (-280, 0), (-230, 18), (-190, 12), (-150, 22), (-110, 10), (-60, 14), (-10, 4), (40, 10), (90, 2), (140, -30), (180, -60)], '#7ea392', .08, 1.6, 4)
    white, shade = '#eef1f5', '#c0c9d4'; L, R, T, D = -170, 26, 142, 42
    deck = [(-330, 30), (-262, 35), (-172, 41), (-72, 44), (26, 41), (118, 35), (190, 30)]
    for x in (L, R):
        s.draw(white, .55, ''.join(line((x, T - 6 - i * 3.1), (x + q * (12 + i * 8.4), at_(deck, x + q * (12 + i * 8.4)) + 1.5)) for i in range(10) for q in (-1, 1)), .7)
    s.fill(shade, smooth([(x, y + 2.6) for x, y in deck]) + 'L' + smooth([(x, y - 1.6) for x, y in reversed(deck)])[1:] + 'Z', .8); s.draw(white, 1.1, smooth([(x, y + 2.8) for x, y in deck]), .9)
    s.fill('#b9c2ce', ''.join(mid(3.4, -60, 60 + at_(deck, x) - 1, x) for x in range(-324, 188, 27) if min(abs(x - L), abs(x - R)) > 34), .4)
    for x in (L, R):
        # Two legs that come together, with one needle on top.
        for q in (-1, 1): s.fill(white if q < 0 else shade, poly((x + q * 10 - 2.2, -60), (x + q * 10 + 2.2, -60), (x + q * 15.2 + 1.9, D - 4), (x + q * 2.6 + 1.6, 98), (x + q * 2.6 - 1.6, 98), (x + q * 15.2 - 1.9, D - 4)), .95 if q < 0 else .7)
        s.fill(white, poly((x - 4.2, 97), (x + 4.2, 97), (x + 2.2, T), (x - 2.2, T)), .95); s.fill(shade, poly((x + .4, 97), (x + 4.2, 97), (x + 2.2, T), (x + .4, T)), .7); s.fill(white, rect(x - 14.6, D - 6, 29.2, 3), .8); s.beacon(x, T + 2, 1.3)
    s.light(bulbs([(x, y + 4.2) for x, y in deck], 7.2, .8), '#ffe0a6')
    plane(s, -72, 152, 1.25)
    return s

def daejeon():
    s = Sight('daejeon', 'Hanbit Tower', 36.35, 127.385, 17, 196, glow='#9fd0ff')
    land(s, [(-330, -60), (-280, -4), (-240, 26), (-196, 38), (-150, 26), (-100, 34), (-50, 22), (10, 30), (60, 24), (110, 34), (170, 10), (230, -30), (280, -60)], '#86a9a0', -.6, 1.6, 6)
    # The bridge from the Expo: one arch is red and the other one blue.
    red, blue = '#e0604f', '#4a7fd6'
    A, B = arc(-164, 30, 64, 62, 180, 0), arc(-100, 30, 52, 44, 180, 0)
    def hang(cx, rx, ry, c): s.draw(c, .5, ''.join(line((cx + rx * math.cos(math.radians(a)), 32), (cx + rx * math.cos(math.radians(a)), 30 + ry * math.sin(math.radians(a)))) for a in range(20, 170, 10)), .5)
    hang(-164, 64, 62, '#d98a80'); hang(-100, 52, 44, '#8fb0e2'); s.draw(red, 3.4, A, 1.0); s.draw(blue, 3.4, B, 1.0)
    s.fill('#dfe4ea', rect(-262, 27, 232, 4.6), .6); s.fill('#aeb8c4', ''.join(rect(x, -60, 5, 88) for x in (-232, -166, -100, -44)), .3)
    s.light(bulbs([(x, 32.4) for x in range(-258, -30, 4)], 7, .8), '#fff0c8')
    trees(s, -300, 250, 4, 14, '#6f9a82', 11, .1)
    # The lower part looks like Cheomseongdae in Gyeongju, and above that it's a flame of glass.
    st, sd = '#d9d5cc', '#b5b0a6'
    body = [(-22, 2), (-21.4, 14), (-18.6, 30), (-15.2, 44), (-13.2, 56), (-12.6, 66)]
    s.fill('#c9ccd0', mid(74, -10, 15), .5); s.fill('#b1b6bc', mid(60, 5, 3), .5)
    s.fill(st, smooth(body) + 'L' + smooth([(-x, y) for x, y in reversed(body)])[1:] + 'Z', .95); s.fill(sd, 'M' + pt(5, 2) + 'L' + smooth([(-x, y) for x, y in body])[1:] + f'L{pt(4, 66)}Z', .72)
    s.draw('#a49f94', .5, ''.join(line((-at_([(y, x) for x, y in body], y) * -1, y), (-at_([(y, x) for x, y in body], y), y)) for y in range(8, 66, 6)), .4)
    s.window(rect(-3.4, 34, 6.8, 7.4), '#ffe3a8', .5)
    s.fill('#e9edf1', both((12.4, 64), (24, 71), (25.6, 74), (25.6, 81), (22, 84), (9, 85)), .95); s.fill('#c2cad3', poly((6, 64), (12.4, 64), (24, 71), (25.6, 74), (25.6, 81), (22, 84), (9, 85), (6, 85)), .75); s.window(rect(-25, 75, 50, 4.6), '#fff0c4', .6)
    s.fill('#b8d3ec', both((9.4, 85), (8.6, 98), (6.2, 124), (3.6, 152), (1.4, 176), (.3, 192)), .95); s.fill('#8fb3d6', poly((1, 85), (9.4, 85), (8.6, 98), (6.2, 124), (3.6, 152), (1.4, 176), (.3, 192), (.1, 192)), .75)
    s.draw('#f4f8fc', .7, ''.join(line((-w, y), (w, y)) for y, w in ((92, 8.8), (100, 8.3), (108, 7.6), (116, 6.9), (124, 6.1), (132, 5.4), (140, 4.7), (148, 3.9), (156, 3.2), (164, 2.5), (172, 1.7))), .9)
    s.light(both((9.2, 85.4), (8.4, 98), (6, 124), (3.4, 152), (1.2, 176), (.2, 191)), '#9ad4ff', much=.55); s.beacon(0, 193, 1.2)
    return s

def daegu():
    s = Sight('daegu', '83 Tower', 35.868, 128.58, 19, 196, glow='#c7a4ff')
    land(s, [(-330, -60), (-280, 10), (-236, 46), (-190, 60), (-146, 44), (-100, 52), (-56, 34), (0, 40), (60, 30), (110, 40), (170, 16), (230, -24), (280, -60)], '#8aa9a4', -.6, 1.8, 7)
    s.wheel(-126, 46, 31, 16, '#dfe6ee', '#e0604f'); s.fill('#c9d1db', poly((-126, 46), (-141, -20), (-137, -20), (-125, 42)) + poly((-126, 46), (-111, -20), (-115, -20), (-127, 42)), .5)
    land(s, [(-250, -60), (-200, -20), (-140, 6), (-90, 18), (-40, 30), (0, 34), (40, 31), (84, 20), (130, 4), (180, -24), (230, -60)], '#6c9a7d', .1, 3, 9)
    a, b = '#e3e5e8', '#b9bfc7'
    s.fill('#cdd1d6', both((31, 24), (27, 34), (20, 36), (15, 44), (9, 48)), .6); s.window(grid(-25, 27.4, 17, 1, 1.7, 3, 3, 4), day=.3)
    s.fill(a, both((8.6, 44), (6.4, 60), (5.8, 84), (6.2, 100)), .95); s.fill(b, poly((1.4, 44), (8.6, 44), (6.4, 60), (5.8, 84), (6.2, 100), (1.4, 100)), .7); s.draw('#98a1ac', .5, ''.join(line((x * 1.25, 46), (x, 62), (x, 100)) for x in (-3.4, 0, 3.4)), .4)
    # Its floors are stacked like the ones of Dabotap.
    for y, w, h, up in ((100, 20.5, 9, 9), (118.4, 16, 6, 4.4), (129.4, 11.6, 5, 3.6)):
        s.fill(b, both((w * .34, y), (w * .92, y + up), (w, y + up + .8)), .85); s.fill(a, mid(w * 2, y + up + .8, h), .95); s.fill(b, rect(w * .34, y + up + .8, w * .66, h), .72); s.window(mid(w * 1.92, y + up + 2.2, h - 3), '#ffe9bd', .55); s.fill('#d4d8dd', mid(w * 2.1, y + up + h + .4, 1), 1)
    s.fill(b, both((6.6, 138), (6.6, 143), (4, 146)), .8)
    for y0, y1, p, q, c in ((146, 156, 2.8, 2.5, '#eceff2'), (156, 166, 2.3, 2, '#d8584a'), (166, 175, 1.8, 1.5, '#eceff2'), (175, 184, 1.2, .9, '#d8584a'), (184, 195, .6, .3, '#eceff2')): s.fill(c, both((p, y0), (q, y1)), .8)
    s.light(both((6.4, 50), (6, 62), (5.6, 84), (5.8, 99)), '#c7a4ff', much=.42); s.beacon(0, 195, 1.3)
    return s

def gwangju():
    s = Sight('gwangju', 'Mudeungsan', 35.155, 126.88, 19, 132, glow='#ffd9a0')
    land(s, [(-330, -60), (-286, 4), (-240, 40), (-196, 58), (-150, 50), (-104, 74), (-60, 62), (-20, 50), (40, 40), (96, 52), (150, 24), (210, -16), (260, -60)], '#93adb6', -.7, 1.4, 5)
    land(s, [(-330, -60), (-280, -20), (-230, 8), (-180, 28), (-136, 52), (-98, 78), (-66, 100), (-44, 112), (-20, 119), (4, 118), (26, 110), (48, 96), (78, 78), (110, 56), (146, 28), (190, -4), (240, -34), (300, -60)], '#7b9f8f', .06, 1.6, 6)
    # The stone columns near its top.
    r = random.Random(8); st, x = '', -34
    while x < 34:
        w = r.uniform(2.6, 4.4); h = 20 * (1 - (x / 44) ** 2) + r.uniform(-4, 6); y = 113 - (x / 9) ** 2 * .9 - 11; st += poly((x, y), (x + w - .5, y), (x + w - .7, y + h), (x + w * .5, y + h + 1.5), (x + .2, y + h - .4)); x += w
    s.fill('#c4bfb4', st, .5); r = random.Random(8); sh, x = '', -34
    while x < 34:
        w = r.uniform(2.6, 4.4); h = 20 * (1 - (x / 44) ** 2) + r.uniform(-4, 6); y = 113 - (x / 9) ** 2 * .9 - 11; sh += rect(x + w * .58, y, w * .42 - .5, h); x += w
    s.fill('#98938a', sh, .3)
    land(s, [(-330, -60), (-270, -28), (-200, -2), (-150, 22), (-104, 46), (-66, 74), (-40, 93), (-20, 102), (0, 105.4), (20, 102.4), (42, 92), (70, 72), (110, 44), (156, 12), (210, -20), (270, -60)], '#688f7a', .06, 2.8, 12)
    town(s, -300, 210, 14, 40, '#a4b3c2', 31, lit=-.5, skip=4)
    return s

def suwon():
    s = Sight('suwon', 'Paldalmun', 37.275, 127.01, 13, 118, glow='#ffc987')
    land(s, [(-330, -60), (-280, 0), (-236, 34), (-190, 50), (-146, 40), (-96, 28), (-40, 36), (40, 26), (100, 36), (160, 10), (220, -30), (260, -60)], '#86ab98', -.5, 2.2, 5)
    stone, dark, tile, tiled = '#cfc6b6', '#a69c8b', '#5b6673', '#454f5b'
    # The wall goes on to both sides.
    for q in (-1, 1):
        top = [(q * 58, 40), (q * 96, 35), (q * 140, 28), (q * 190, 16), (q * 250, -10), (q * 300, -60)]
        s.fill('#bfb5a3' if q < 0 else '#ab9f8c', line_(top) + f'L{pt(q * 58, -72)}Z', .55); s.fill('#d6cdbd' if q < 0 else '#bdb29f', ''.join(poly((x, y - .6), (x + 6.4, y + d * 6.4 - .6), (x + 6.4, y + d * 6.4 + 5), (x, y + 5)) for i in range(18) for x in [q * 60 + (i * 9 if q > 0 else -i * 9 - 6.4)] if abs(x) < 246 for y in [at_(sorted(top), x)] for d in [(at_(sorted(top), x + 6.4) - y) / 6.4]), .7)
    # The round wall in front of the gate, made of brick.
    s.fill('#b98f76', poly((-60, -60), (60, -60), (57, 40), (-57, 40)), .8); s.fill('#966f59', poly((16, -60), (60, -60), (57, 40), (16, 40)), .6)
    s.draw('#8d6853', .4, ''.join(line((-58.5, y), (58.5, y)) for y in range(4, 40, 4)), .4); s.fill('#c9a48b', ''.join(rect(x, 40, 6.2, 5.6) for x in range(-56, 52, 9)), .9)
    s.fill('#d9cfbe', gate(0, -20, 31, 50), .8); s.fill('#4a3b34', gate(0, -20, 25, 46), .2); s.window(gate(0, -20, 23.5, 45), '#ffbf73', .0)
    # The two floors of the gatehouse.
    wood, green, red = '#a8543f', '#3f8873', '#c3523f'
    s.fill(stone, mid(84, 44, 6), .8)
    for y, w, m in ((50, 34, 7), (77, 27, 5)):
        s.fill('#7a4636', mid(w * 2, y, 12), .5); s.window(''.join(rect(-w + 2.4 + i * (2 * w - 2) / m, y + 1.6, (2 * w - 2) / m - 2.8, 8) for i in range(m)), '#ffc474', .5); s.fill(red, ''.join(rect(-w - .4 + i * (2 * w - .8) / m, y, 1.7, 12) for i in range(m + 1)), .9); s.fill(green, mid(w * 2 + 9, y + 10.4, 2.6), .9)
    for y, half, ridge, h in ((61.5, 55, 37, 15), (88, 48, 27, 21)):
        s.fill(tile, hanok(0, y, half, ridge, h, 6), .5); s.draw('#7b8794', .5, ''.join(line((x * .98, y + 2.2 + (abs(x) / half) ** 3 * 4), (x * (ridge / half) * 1.02, y + h - 1.6)) for x in [half * j / 7 for j in range(-6, 7)]), .5); s.draw('#d5dade', 1.1, smooth([(-ridge, y + h), (-ridge * .4, y + h - 1.6), (ridge * .4, y + h - 1.6), (ridge, y + h)], t=1), .9)
    for q in (-1, 1): s.fill('#d5dade', poly((q * 25, 107), (q * 29.6, 107), (q * 29, 113.4), (q * 26.8, 111)), .9)
    return s

def gyeongju():
    s = Sight('gyeongju', 'Cheomseongdae', 35.84, 129.21, 17, 126, glow='#ffd08a')
    land(s, [(-330, -60), (-286, 0), (-240, 34), (-196, 52), (-150, 60), (-106, 48), (-50, 40), (10, 52), (70, 60), (126, 40), (180, 6), (230, -30), (270, -60)], '#93adb0', -.7, 1.4, 9)
    # Where the kings lie.
    for x, w, h, c in ((-196, 78, 58, '#8fb57c'), (-104, 60, 47, '#83ab72'), (96, 74, 46, '#8fb57c')): s.fill(c, f'M{pt(x - w, -72)}L{pt(x - w, -6)}C{pt(x - w * .66, 2)} {pt(x - w * .5, h)} {pt(x, h)}C{pt(x + w * .5, h)} {pt(x + w * .66, 2)} {pt(x + w, -6)}L{pt(x + w, -72)}Z', .12)
    land(s, [(-330, -60), (-250, -10), (-170, 5), (-80, 9), (0, 10), (80, 9), (170, 2), (250, -20), (320, -60)], '#79a26a', .12)
    st, sd, jo = '#cdbfa6', '#a4967d', '#8d8069'
    P = [(-31, 12), (-31.4, 18), (-30.2, 30), (-27.4, 44), (-23.6, 60), (-20.2, 76), (-18, 90), (-17.4, 104)]; W = lambda y: -at_([(b, a) for a, b in P], y)
    s.fill('#b7a98f', mid(76, 4, 5), .8); s.fill(st, mid(70, 9, 4), .9)
    s.fill(st, smooth(P) + 'L' + smooth([(-x, y) for x, y in reversed(P)])[1:] + 'Z', 1); s.fill(sd, 'M' + pt(7, 12) + 'L' + smooth([(-x, y) for x, y in P])[1:] + f'L{pt(5, 104)}Z', .7)
    r = random.Random(3); s.draw(jo, .55, ''.join(line((-W(y), y), (W(y), y)) for y in range(16, 104, 4)) + ''.join(line((x, y), (x, y + 4)) for y in range(12, 104, 4) for x in [q * 8 + (4 if (y // 4) % 2 else 0) for q in range(-4, 5)] if abs(x) < W(max(12, min(103, y + 2))) - 1), .45)
    s.fill('#3d352b', rect(-5.4, 52, 10.8, 11), .1); s.window(rect(-5.4, 52, 10.8, 11), '#ffca7d', 0); s.fill('#ddd0b8', rect(-6.8, 50.4, 13.6, 1.7) + rect(-6.8, 63, 13.6, 1.7), .9)
    s.fill(st, mid(42, 104, 4.6) + mid(36, 109, 4.6), 1); s.fill(sd, rect(6, 104, 15, 4.6) + rect(6, 109, 12, 4.6), .7); s.draw(jo, .5, line((-21, 104), (21, 104)) + line((-20, 108.8), (20, 108.8)), .4)
    return s

def jeju():
    s = Sight('jeju', 'Dol hareubang', 33.42, 126.54, 34, 128, glow='#ffcf94')
    # Hallasan, which goes on forever.
    land(s, [(-330, -60), (-290, -8), (-240, 18), (-190, 42), (-150, 66), (-128, 80), (-116, 87), (-104, 84), (-94, 88), (-80, 80), (-56, 64), (-20, 46), (30, 26), (90, 6), (160, -20), (230, -60)], '#7fa0b4', -.55)
    s.fill('#eef4fa', smooth([(-140, 72.4), (-128, 80), (-116, 87), (-104, 84), (-94, 88), (-80, 80), (-68, 72)]) + 'L' + 'L'.join(pt(x, y) for x, y in ((-74, 70), (-80, 74), (-87, 68), (-95, 76), (-103, 70), (-111, 77), (-118, 69), (-126, 74), (-132, 68))) + 'Z', -.4)
    land(s, [(-330, -60), (-280, -6), (-230, 12), (-180, 22), (-130, 18), (-80, 26), (-30, 18), (30, 22), (90, 14), (150, 18), (210, -10), (270, -60)], '#6f9f7d', .1, 2.6, 4)
    # Windmills, because it's always windy.
    for x, y, h, a in ((-212, 18, 46, 20), (-176, 20, 38, 65)):
        s.draw('#f1f4f7', 1.1, line((x, y), (x, y + h)), .5); s.rotor(x, y + h, h * .46, a)
    # A wall of black stones.
    r = random.Random(2); s.fill('#6d7076', ''.join(oval(x + r.uniform(-1, 1), y + r.uniform(-1, 1), r.uniform(4, 6.4), r.uniform(3.2, 4.6)) for y in (-6, 1, 8, 14.4) for x in range(-262, 150, 9) if abs(x - 0) > 30), .3)
    # He stands at every gate.
    b, l, d = '#83868b', '#a3a6aa', '#62656b'
    s.fill(b, smooth([(-26, -10), (-27, 8), (-26, 30), (-24, 48), (-20, 58), (-12, 62), (12, 62), (20, 58), (24, 48), (26, 30), (27, 8), (26, -10)], t=.8) + 'Z', .95)
    s.fill(d, smooth([(8, -10), (9, 20), (8, 44), (9, 61), (20, 58), (24, 48), (26, 30), (27, 8), (26, -10)], t=.8) + 'Z', .65)
    s.fill(b, smooth([(-17.6, 58), (-19, 70), (-18.4, 86), (-16, 98), (16, 98), (18.4, 86), (19, 70), (17.6, 58)], t=.8) + 'Z', 1); s.fill(d, smooth([(8, 57), (9.4, 74), (8, 98), (16, 98), (18.4, 86), (19, 70), (17.6, 58)], t=.8) + 'Z', .68)
    # The hat.
    s.fill(l, smooth([(-22.6, 95), (-22.8, 99.4), (-17, 101.6), (-14.8, 110), (-9, 117), (0, 119), (9, 117), (14.8, 110), (17, 101.6), (22.8, 99.4), (22.6, 95), (10, 93.4), (-10, 93.4)], True, .8), 1); s.fill(b, smooth([(8, 93.6), (9, 101), (8, 110), (6, 118), (9, 117), (14.8, 110), (17, 101.6), (22.8, 99.4), (22.6, 95)], True, .8), .75)
    # Big eyes, a big nose and a mouth that doesn't say anything.
    for q in (-1, 1): s.fill(l, oval(q * 8.2, 84.4, 5.4, 4.6), 1); s.fill(d, oval(q * 8.2, 84.2, 3.3, 2.7), .4); s.fill(l, smooth([(q * 19, 88), (q * 21.6, 82), (q * 20.6, 74), (q * 18, 72)], True), .9)
    s.fill(l, smooth([(-2.6, 88), (-3.4, 80), (-6.4, 73.4), (-4, 70.8), (0, 70.4), (4, 70.8), (6.4, 73.4), (3.4, 80), (2.6, 88)], True, .8), 1); s.draw(d, 1.3, smooth([(-7, 65.4), (0, 64), (7, 65.4)]), .4)
    # His hands, one above the other.
    s.fill(l, smooth([(-24, 40), (-16, 44), (-2, 42.6), (5, 38.4), (3, 33.6), (-8, 34), (-20, 33)], True, .8), 1); s.fill(l, smooth([(24, 27), (15, 31), (2, 29.6), (-5, 25.4), (-3, 20.8), (8, 21), (20, 20)], True, .8), .9)
    s.draw(d, .7, ''.join(line((x, 34.6), (x + 1.4, 41)) for x in (-6, -2.4, 1)) + ''.join(line((x, 21.6), (x - 1.4, 28)) for x in (6, 2.4, -1)), .4)
    r = random.Random(5); s.fill('#5b5e64', ''.join(oval(x * (.92 if y < 54 else .62), y, r.uniform(.5, 1.0)) for _ in range(58) for x, y in [(r.uniform(-23, 23), r.uniform(-4, 94))]), .3)
    return s

ALL = [busan, incheon, daejeon, daegu, gwangju, suwon, gyeongju, jeju]
