"""What the landmarks are drawn with. Everything stands on y = 0 and goes up; x = 0 is its middle. About 200 units are the height of a tall one."""
import math, random, re

def n(v):
    s = f'{v:.1f}'
    return s[:-2] if s.endswith('.0') else s

def pt(x, y): return f'{n(x)},{n(-y)}'

def poly(*pts): return 'M' + 'L'.join(pt(x, y) for x, y in pts) + 'Z'
def line(*pts): return 'M' + 'L'.join(pt(x, y) for x, y in pts)

def both(*pts):
    """The right half from the foot up; the left one is its mirror image."""
    p = list(pts)
    return poly(*p, *[(-x, y) for x, y in reversed(p)])

def rect(x, y, w, h): return f'R{n(x)},{n(-y - h)} {n(w)},{n(h)}'
def mid(w, y, h, x=0): return rect(x - w / 2, y, w, h)
def oval(cx, cy, rx, ry=None): return f'O{pt(cx, cy)} {n(rx)},{n(ry or rx)}'

def bow(cx, cy, rx, ry, a0, a1):
    """The corners of a piece of an oval, and what lies between them. 0 is to the right, 90 up."""
    m = max(1, math.ceil(abs(a1 - a0) / 90)); out = []
    for i in range(m):
        p, q = (math.radians(a0 + (a1 - a0) * j / m) for j in (i, i + 1)); t = 4 / 3 * math.tan((q - p) / 4)
        P, Q = (cx + rx * math.cos(p), cy + ry * math.sin(p)), (cx + rx * math.cos(q), cy + ry * math.sin(q))
        out.append((P, (P[0] - t * rx * math.sin(p), P[1] + t * ry * math.cos(p)), (Q[0] + t * rx * math.sin(q), Q[1] - t * ry * math.cos(q)), Q))
    return out

def arc(cx, cy, rx, ry, a0, a1, close=False, start='M'):
    b = bow(cx, cy, rx, ry, a0, a1)
    return start + pt(*b[0][0]) + ''.join(f'C{pt(*c)} {pt(*d)} {pt(*e)}' for _, c, d, e in b) + ('Z' if close else '')

def dome(cx, y, r, h, foot=0):
    """A round roof."""
    return arc(cx, y, r, h, 180, 0) + (f'L{pt(cx + r, y - foot)}L{pt(cx - r, y - foot)}' if foot else '') + 'Z'

def gate(cx, y, w, h):
    """An opening that's round on top."""
    r = w / 2
    return f'M{pt(cx - r, y)}L{pt(cx - r, y + h - r)}' + arc(cx, y + h - r, r, r, 180, 0, start='L') + f'L{pt(cx + r, y)}Z'

def smooth(pts, close=False, t=0.5):
    """A soft line through all of them."""
    p = list(pts)
    m = len(p)
    get = (lambda i: p[i % m]) if close else (lambda i: p[max(0, min(m - 1, i))])
    s = 'M' + pt(*p[0])
    for i in range(m if close else m - 1):
        a, b, c, d = get(i - 1), get(i), get(i + 1), get(i + 2)
        s += f'C{pt(b[0] + (c[0] - a[0]) * t / 3, b[1] + (c[1] - a[1]) * t / 3)} {pt(c[0] - (d[0] - b[0]) * t / 3, c[1] - (d[1] - b[1]) * t / 3)} {pt(*c)}'
    return s + ('Z' if close else '')

def move(path, dx=0, dy=0, k=1, flip=False):
    """The same path somewhere else, larger or smaller, or the other way round."""
    out, cmd, i = [], '', 0
    for tok in re.findall(r'[MLCZRO]|-?\d*\.?\d+', path):
        if tok.isalpha(): cmd = tok; i = 0; out.append([cmd]); continue
        out[-1].append(float(tok))
    s = ''
    for q in out:
        c, v = q[0], q[1:]
        if c == 'R':
            for j in range(0, len(v), 4):
                x, y, w, h = v[j:j + 4]; x = -x - w if flip else x
                s += f'R{n(x * k + dx)},{n(y * k - dy)} {n(w * k)},{n(h * k)}'
        elif c == 'O':
            x, y, rx, ry = v; s += f'O{n((-x if flip else x) * k + dx)},{n(y * k - dy)} {n(rx * k)},{n(ry * k)}'
        else: s += c + ' '.join(f'{n((-v[j] if flip else v[j]) * k + dx)},{n(v[j + 1] * k - dy)}' for j in range(0, len(v), 2))
    return s

def turn(path, degrees, cx=0, cy=0):
    """The same path, leaning over."""
    a = math.radians(-degrees); co, si = math.cos(a), math.sin(a)
    def f(x, y): x -= cx; y += cy; return f'{n(cx + x * co - y * si)},{n(-cy + x * si + y * co)}'
    out, cmd = '', ''
    for c, v in re.findall(r'([MLCZRO])([^MLCZRO]*)', path):
        q = [float(t) for t in re.findall(r'-?\d*\.?\d+', v)]
        if c == 'R':
            for j in range(0, len(q), 4): x, y, w, h = q[j:j + 4]; out += 'M' + 'L'.join((f(x, y), f(x + w, y), f(x + w, y + h), f(x, y + h))) + 'Z'
        elif c == 'O':
            x, y, rx, ry = q; k = .5523; out += 'M' + f(x - rx, y) + ''.join('C' + ' '.join(f(*t) for t in z) for z in (((x - rx, y - ry * k), (x - rx * k, y - ry), (x, y - ry)), ((x + rx * k, y - ry), (x + rx, y - ry * k), (x + rx, y)), ((x + rx, y + ry * k), (x + rx * k, y + ry), (x, y + ry)), ((x - rx * k, y + ry), (x - rx, y + ry * k), (x - rx, y)))) + 'Z'
        else: out += c + ' '.join(f(q[j], q[j + 1]) for j in range(0, len(q), 2))
    return out

def grid(x, y, cols, rows, w, h, dx, dy, skip=0, seed=1):
    """Windows: a lot of small ones in one path. [skip] is how many of ten are dark."""
    import random
    r = random.Random(seed)
    return ''.join(rect(x + c * dx, y + q * dy, w, h) for q in range(rows) for c in range(cols) if r.random() * 10 >= skip)

class Sight:
    """What stands in a city: where that is and how far around it that counts, how tall this is, and what color its light has."""
    def __init__(self, id, name, lat, lon, km, tall, glow='#ffc879'):
        self.id, self.name, self.lat, self.lon, self.km, self.tall, self.glow = id, name, lat, lon, km, tall, glow
        self.parts = []
    def fill(self, color, path, lit=0.7): self.parts.append(('f', color, lit, 0, path)); return self
    def draw(self, color, width, path, lit=0.7): self.parts.append(('s', color, lit, width, path)); return self
    def window(self, path, color='#ffd89a', day=0.18): self.parts.append(('w', color, day, 0, path)); return self
    def light(self, path, color='#ffd89a', width=0, much=1): self.parts.append(('l', color, much, width, path)); return self

    def wheel(self, x, y, r, cabins, color='#e8ecf2', cabin='#d8584a'):
        """A big wheel. It turns, so the app draws it itself."""
        self.__dict__.setdefault('wheels', []).append((x, y, r, cabins, color, cabin)); return self
    def rotor(self, x, y, r, at=0, color='#f1f4f7'):
        """A windmill's wings. They turn as fast as the wind really blows there."""
        self.__dict__.setdefault('rotors', []).append((x, y, r, at, color)); return self
    def dial(self, x, y, r):
        """A clock that's right."""
        self.__dict__.setdefault('clocks', []).append((x, y, r)); return self
    def beacon(self, x, y, r=1.4): self.__dict__.setdefault('lights', []).append((x, y, r)); return self


# Things that more than one city has.

def bumpy(line, size, step, r):
    out = []
    for (x0, y0), (x1, y1) in zip(line, line[1:]):
        m = max(2, round((x1 - x0) / step))
        for i in range(m):
            t = i / m; out.append((x0 + (x1 - x0) * t, y0 + (y1 - y0) * t + (size * r.uniform(.2, 1) if i % 2 else 0)))
    return out + [line[-1]]

def land(s, line, color, lit=.1, wood=0, seed=1, soft=True):
    """Ground from one side to the other, with trees on it if there's [wood]. Its ends are below everything."""
    r = random.Random(seed); p = bumpy(line, wood, 4, r) if wood else line
    s.fill(color, (smooth(p) if soft else line_(p)) + f'L{pt(line[-1][0], -72)}L{pt(line[0][0], -72)}Z', lit)

def line_(p): return 'M' + 'L'.join(pt(x, y) for x, y in p)

def trees(s, a, b, y, h, color, seed, lit=.1):
    """A row of treetops, lower at both of its ends."""
    r = random.Random(seed); d = ''; x = a; edge = [(a - 40, y - 60)]
    while x < b:
        e = min(1, (x - a) / 60 + .1, (b - x) / 60 + .1); q = r.uniform(.55, 1) * max(6.5, h * .5); t = y + h * e * r.uniform(.62, 1) - q * .8; d += oval(x, t, q, q * r.uniform(.78, .95)); edge.append((x, t - q * .1)); x += q * r.uniform(.8, 1.3)
    s.fill(color, 'M' + 'L'.join(pt(*p) for p in edge + [(b + 40, y - 60)]) + f'L{pt(b + 40, -72)}L{pt(a - 40, -72)}Z' + d, lit)

def through(cx, y, w, h):
    """The same as a gate, but cut out of what it's added to, so that one can look through it."""
    r = w / 2; return f'M{pt(cx + r, y)}L{pt(cx + r, y + h - r)}' + arc(cx, y + h - r, r, r, 0, 180, start='L') + f'L{pt(cx - r, y)}Z'

def roofs(s, a, b, y, wall, roof, seed):
    """Houses of one height, more or less, with slate on top and their windows lit."""
    r = random.Random(seed); x = a
    while x < b:
        w = r.uniform(13, 24); h = y + r.uniform(9, 16)
        s.fill(wall, rect(x, -60, w, 60 + h), .22); s.fill(roof, poly((x - .4, h), (x + w + .4, h), (x + w - 1.6, h + 4.4), (x + 1.6, h + 4.4)), .1)
        c = x + r.uniform(3, w - 5); s.fill(roof, rect(c, h + 4, 2.4, 2.8), .1)
        n_ = max(2, int((w - 2) / 3.4)); s.window(grid(x + (w - n_ * 3.4 + 1.9) / 2, h - 10.4, n_, 2, 1.5, 2.7, 3.4, 5, skip=4, seed=seed + int(x)), day=.22); x += w

def town(s, a, b, lo, hi, color, seed, lit=-1, skip=5, ends=(90, 60)):
    """Ordinary houses, some taller than others, that get lower toward the ends."""
    r = random.Random(seed); x = a
    while x < b:
        w = r.uniform(8, 17); e = min(1, (x - a) / ends[0] + .15, (b - x) / ends[1] + .3); h = r.uniform(lo, hi) * e
        s.fill(color, rect(x, -72, w, 72 + h) + (rect(x + w * .3, h, w * .3, 2.2) if r.random() < .4 else ''), lit)
        s.window(grid(x + 1.7, 1.5, max(1, int((w - 2) / 2.7)), max(1, int(h / 4)), 1.2, 1.6, 2.7, 4, skip=skip, seed=seed + int(x)), day=0); x += w + r.uniform(-1, 1.6)

def block(s, x, w, h, color='#7f93ad', top='', seed=1, lit=-1, skip=4, day=0):
    """One high-rise. [top] is whatever is on its roof."""
    s.fill(color, rect(x - w / 2, -72, w, 72 + h) + top, lit); n_ = max(1, int((w - 1.6) / 2.7)); s.window(grid(x - n_ * 2.7 / 2 + .75, 3, n_, max(1, int((h - 4) / 4.1)), 1.2, 1.9, 2.7, 4.1, skip=skip, seed=seed), day=day)

def curve(x0, y0, x1, y1, low, n_=24):
    """A cable that hangs from one to the other, with its lowest point at [low]."""
    out = []
    for i in range(n_ + 1):
        t = i / n_; u = 2 * t - 1; base = y0 + (y1 - y0) * t; sag = (y0 + y1) / 2 - low; out.append((x0 + (x1 - x0) * t, base - sag * (1 - u * u)))
    return out

def at_(points, x):
    for (a, p), (b, q) in zip(points, points[1:]):
        if a <= x <= b: return p + (q - p) * (x - a) / (b - a)

def bulbs(points, step, r=.7):
    """Lights on a string."""
    out, d = '', 0
    for (x0, y0), (x1, y1) in zip(points, points[1:]):
        l = math.hypot(x1 - x0, y1 - y0)
        while d < l: out += oval(x0 + (x1 - x0) * d / l, y0 + (y1 - y0) * d / l, r); d += step
        d -= l
    return out

def pine(s, x, y, h, w, trunk='#8c6f5a', leaf='#5f8a66', lit=.2):
    """One of the umbrellas that stand around in Rome."""
    s.draw(trunk, 1.8, line((x, y), (x + 1, y + h * .8)) + line((x + .6, y + h * .55), (x - w * .3, y + h * .82)) + line((x + .8, y + h * .6), (x + w * .34, y + h * .84)), lit)
    s.fill(leaf, ''.join(oval(x + a * w, y + h * b, w * c, w * c * .5) for a, b, c in ((-.3, .86, .34), (.28, .87, .34), (0, .93, .42), (-.12, .84, .3), (.14, .84, .3))), lit)

def cypress(s, x, y, h, color='#5a8264', lit=.15):
    w = h * .13; s.fill(color, f'M{pt(x - w * .6, y)}C{pt(x - w * 1.3, y + h * .3)} {pt(x - w * .8, y + h * .75)} {pt(x, y + h)}C{pt(x + w * .8, y + h * .75)} {pt(x + w * 1.3, y + h * .3)} {pt(x + w * .6, y)}Z', lit)

def spire(x, y, w, h): return poly((x - w, y), (x + w, y), (x, y + h))

def palm(s, x, y, h, lean=0, k=1, trunk='#8a765c', leaf='#4f8a66', lit=.35):
    """A palm tree."""
    top = (x + lean, y + h); s.draw(trunk, 1.9 * k, 'M' + pt(x, y) + f'C{pt(x + lean * .1, y + h * .4)} {pt(x + lean * .6, y + h * .75)} {pt(*top)}', lit)
    for a, l in ((8, 15), (38, 13), (70, 10), (112, 10), (142, 13), (172, 15), (-18, 12), (198, 12)):
        q = math.radians(a); c = (top[0] + math.cos(q) * l * .55 * k, top[1] + (math.sin(q) * l * .55 + 3.4) * k); e = (top[0] + math.cos(q) * l * k, top[1] + (math.sin(q) * l - 3.6) * k)
        s.fill(leaf, f'M{pt(*top)}C{pt(c[0], c[1] + 1.8 * k)} {pt(c[0], c[1] + 1.8 * k)} {pt(*e)}C{pt(c[0], c[1] - 1.6 * k)} {pt(c[0], c[1] - 1.6 * k)} {pt(*top)}Z', lit)

def hanok(cx, y, half, ridge, h, lift=5, thick=1.6):
    """A tiled roof whose corners go up: its outline, seen from the front."""
    L = [(-half, y + lift), (-half * .72, y + lift * .22), (-half * .3, y), (half * .3, y), (half * .72, y + lift * .22), (half, y + lift)]
    p = smooth([(cx + a, b) for a, b in L], t=1)
    p += f'L{pt(cx + half * .985, y + lift + thick)}C{pt(cx + (half * .72 + ridge * .28), y + lift * .6 + h * .16)} {pt(cx + (half * .22 + ridge * .78), y + h * .52)} {pt(cx + ridge, y + h)}'
    p += f'C{pt(cx + ridge * .4, y + h - lift * .34)} {pt(cx - ridge * .4, y + h - lift * .34)} {pt(cx - ridge, y + h)}'
    return p + f'C{pt(cx - (half * .22 + ridge * .78), y + h * .52)} {pt(cx - (half * .72 + ridge * .28), y + lift * .6 + h * .16)} {pt(cx - half * .985, y + lift + thick)}Z'

def lattice(s, foot, top, y0, y1, n_, color, lit=.9, hole=.3, cx=0):
    """A mast made of iron: straight sides, and crosses between them that one can see through."""
    s.fill(color, poly((cx - foot, y0), (cx + foot, y0), (cx + top, y1), (cx - top, y1)), lit); holes = ''
    for i in range(n_):
        a, b = y0 + (y1 - y0) * i / n_, y0 + (y1 - y0) * (i + 1) / n_; p, q = (foot + (top - foot) * (z - y0) / (y1 - y0) for z in (a, b)); m = (0, (a + b) / 2)
        for t in (((-p, a), (p, a)), ((-q, b), (q, b)), ((-p, a), (-q, b)), ((p, a), (q, b))):
            c = ((t[0][0] + t[1][0]) / 3, (t[0][1] + t[1][1] + m[1]) / 3); holes += poly(*[(cx + v[0] + (c[0] - v[0]) * hole, v[1] + (c[1] - v[1]) * hole) for v in (*t, m)])
    s.parts.append(('h', '#000000', 0, 0, holes))

def plane(s, x, y, k=1, up=9):
    """On its way somewhere."""
    a = math.radians(up); f = lambda *p: poly(*[(x + (u * math.cos(a) - v * math.sin(a)) * k, y + (u * math.sin(a) + v * math.cos(a)) * k) for u, v in p])
    s.fill('#e8edf3', f((-9, 0), (-8, 1.1), (7, 1.2), (9.6, .3), (7.4, -.9), (-7.6, -.7)), .2); s.fill('#c3ccd8', f((1.6, -.2), (-4.2, -3.9), (-5.6, -3.9), (-2, -.2)), .1); s.fill('#5f86c9', f((-9, .6), (-10.8, 4), (-9.2, 4), (-6.6, 1)), .1)

def onion(cx, y, r, h, bulge=1.14, neck=.92):
    """A dome that's wider than what it sits on, and comes to a point."""
    return (f'M{pt(cx - r * neck, y)}C{pt(cx - r * bulge * 1.18, y + h * .26)} {pt(cx - r * bulge * .92, y + h * .52)} {pt(cx - r * .42, y + h * .74)}C{pt(cx - r * .16, y + h * .84)} {pt(cx - r * .05, y + h * .92)} {pt(cx, y + h)}'
            f'C{pt(cx + r * .05, y + h * .92)} {pt(cx + r * .16, y + h * .84)} {pt(cx + r * .42, y + h * .74)}C{pt(cx + r * bulge * .92, y + h * .52)} {pt(cx + r * bulge * 1.18, y + h * .26)} {pt(cx + r * neck, y)}Z')

def right(path_left, path_right): return path_left + path_right

def half(points, y0=None):
    """The right side of something that's the same on both sides, for the shade."""
    p = [(0, points[0][1])] + list(points) + [(0, points[-1][1])]
    return poly(*p)

def minaret(s, x, y, h, w, color, shade, tip='#8a97a8', lit=.9, rings=2):
    s.fill(color, poly((x - w, y), (x + w, y), (x + w * .78, y + h * .8), (x - w * .78, y + h * .8)), lit); s.fill(shade, poly((x + w * .15, y), (x + w, y), (x + w * .78, y + h * .8), (x + w * .15, y + h * .8)), lit * .7)
    for i in range(rings): z = y + h * (.8 - i * .24); s.fill(color, mid(w * 3.3, z - 1.2, 2.2, x), lit); s.light(mid(w * 3.1, z + .9, .7, x), '#ffe6b0', much=.8)
    s.fill(tip, poly((x - w * .95, y + h * .8), (x + w * .95, y + h * .8), (x, y + h)), lit * .5)

def pagoda(s, cx, y, tiers, roof, wall, trim, lit=.8, up=3, window='#ffcf8a'):
    """Floors with a roof each. A tier is: how wide its wall is, how high that is, how wide its roof is, and how high that is."""
    for i, (w, h, r, k) in enumerate(tiers):
        nxt = tiers[i + 1][0] if i + 1 < len(tiers) else w * .3
        s.fill(wall, mid(w * 2, y, h + 1.4, cx), lit); n_ = max(3, int(w / 3.4)); s.window(''.join(rect(cx - w + 1.5 + j * (2 * w - 1.4) / n_, y + h * .22, (2 * w - 1.4) / n_ - 1.7, h * .56) for j in range(n_)), window, .35); s.fill(trim, mid(w * 2 + 3, y + h - .6, 1.7, cx), lit)
        s.fill(roof, hanok(cx, y + h, r, nxt, k, up, .9), lit * .62); y += h + k
    return y
