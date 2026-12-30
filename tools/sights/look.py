"""Paints the landmarks the way the app does it, to see them before they go in. Needs skia-python and Pillow."""
import os, skia, sys, math, re
from kit import *

def rgb(h): h = h.lstrip('#'); return [int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)]
def mix(a, b, t): return [x + (y - x) * t for x, y in zip(a, b)]
def col(c, a=1): return skia.Color4f(*[max(0, min(1, v)) for v in c], a)

# amb: what the light makes of a color. haze: the color of the air, up there and at the foot. far, low: how much of it.
AIR = dict(
    clear=dict(amb=(1.0, .99, 1.0), haze='#8cbdec', foot='#b9dbf9', far=.27, low=.62, on=0, flood=0),
    cloud=dict(amb=(.78, .81, .87), haze='#aab4c3', foot='#c6cdd7', far=.32, low=.70, on=0, flood=0),
    rain=dict(amb=(.42, .52, .62), haze='#34546d', foot='#3f6079', far=.50, low=.80, on=.75, flood=.22),
    storm=dict(amb=(.32, .36, .50), haze='#2d3f5a', foot='#3b4467', far=.46, low=.78, on=.75, flood=.22),
    snow=dict(amb=(.90, .95, 1.02), haze='#b4cdea', foot='#d6e6f7', far=.36, low=.74, on=.25, flood=0),
    night=dict(amb=(.13, .15, .30), haze='#141738', foot='#1a1e46', far=.18, low=.62, on=1, flood=1),
    dawn=dict(amb=(.62, .56, .86), haze='#b79bdd', foot='#e9b0c4', far=.30, low=.62, on=.12, flood=0),
    gold=dict(amb=(.70, .44, .40), haze='#f6b98a', foot='#ffd7a0', far=.24, low=.60, on=.2, flood=0),
    glow=dict(amb=(.36, .22, .42), haze='#8f4a80', foot='#e2728a', far=.24, low=.58, on=.85, flood=.55),
)

def parse(d):
    p = skia.Path(); cmd = ''; v = []
    need = dict(M=2, L=2, C=6, Z=0, R=4, O=4)
    for tok in re.findall(r'[MLCZRO]|-?\d*\.?\d+', d):
        if tok.isalpha():
            cmd = tok; v = []
            if tok == 'Z': p.close()
            continue
        v.append(float(tok))
        if len(v) == need[cmd]:
            if cmd == 'M': p.moveTo(*v); cmd = 'L'
            elif cmd == 'L': p.lineTo(*v)
            elif cmd == 'C': p.cubicTo(*v)
            elif cmd == 'R': p.addRect(skia.Rect.MakeXYWH(*v))
            else: p.addOval(skia.Rect(v[0] - v[2], v[1] - v[3], v[0] + v[2], v[1] + v[3]))
            v = []
    return p

def paint(c, s, air, lamp=None, drawn=False):
    """On a canvas where y = 0 is the ground and 1 is a unit."""
    a = AIR[air]; amb = a['amb']; haze = rgb(a['haze']); foot = rgb(a['foot'])
    P = parse
    glow = rgb(lamp or s.glow)
    if a['on'] > .5 and s.glow:
        r = s.tall * .72
        m0 = getattr(s, 'mid', 0); c.drawCircle(m0, -s.tall * .5, r, skia.Paint(Shader=skia.GradientShader.MakeRadial((m0, -s.tall * .5), r, [col(glow, .26 * a['on']).toColor(), col(glow, .09 * a['on']).toColor(), col(glow, 0).toColor()], [0, .5, 1])))
    box = skia.Rect(-420, -s.tall - 60, 420, 120)
    c.saveLayer(box)
    for kind, color, lit, width, d in s.parts:
        path = P(d); base = rgb('#ffffff' if color == 'lamp' else color)
        if kind == 'h':
            c.drawPath(path, skia.Paint(AntiAlias=True, BlendMode=skia.BlendMode.kDstOut, Color4f=col((0, 0, 0), .74))); continue
        p = skia.Paint(AntiAlias=True)
        if kind == 's' or (kind == 'l' and width): p.setStyle(skia.Paint.kStroke_Style); p.setStrokeWidth(width); p.setStrokeJoin(skia.Paint.kRound_Join); p.setStrokeCap(skia.Paint.kRound_Cap)
        if kind in 'fs':
            far = a['far'] + (.0 if lit >= 0 else .26)
            q = [b * m for b, m in zip(base, amb)]
            f = a['flood'] * max(0, lit)
            q = [x + b * g * f for x, b, g in zip(q, base, [.42, .40, .38] if any(z[1] == 'lamp' for z in s.parts) else mix([1, .86, .66], glow, .75))]
            q = mix(q, haze, far * (1 - .55 * f))
            p.setColor4f(col(q))
        elif kind == 'w':
            q = mix([b * m for b, m in zip(rgb('#22324d'), amb)], haze, a['far'])
            on = a['on']
            p.setColor4f(col(mix(q, base, on), lit + (1 - lit) * on * .96))
        else:
            if a['on'] <= 0: continue
            p.setColor4f(col(glow if color == 'lamp' else base, a['on'] * lit))
        c.drawPath(path, p)
    for x, y, r, at, color in getattr(s, 'rotors', []):
        q = skia.Paint(AntiAlias=True, Style=skia.Paint.kStroke_Style, StrokeWidth=r * .055, StrokeCap=skia.Paint.kRound_Cap, Color4f=col(mix([b * m_ for b, m_ in zip(rgb(color), amb)], haze, a['far'])))
        for i in range(3): z = math.radians(at + i * 120); c.drawLine(x, -y, x + math.cos(z) * r, -y - math.sin(z) * r, q)
    if getattr(s, 'car', None):
        x0, y0, x1, y1, x2, y2, x3, y3, k, color = s.car; t = .42; u = 1 - t; x, y = (u ** 3 * p + 3 * u * u * t * q + 3 * u * t * t * r + t ** 3 * v for p, q, r, v in ((x0, x1, x2, x3), (y0, y1, y2, y3)))
        c.drawPath(P(f'M{pt(x - k, y - 5)}L{pt(x + k, y - 5)}C{pt(x + k + 2, y - 9)} {pt(x + k + 1, y - 13)} {pt(x + k - 2, y - 14)}L{pt(x - k + 2, y - 14)}C{pt(x - k - 1, y - 13)} {pt(x - k - 2, y - 9)} {pt(x - k, y - 5)}Z' + rect(x - .5, y - 5, 1, 5)), skia.Paint(AntiAlias=True, Color4f=col(mix([b * m_ for b, m_ in zip(rgb(color), amb)], haze, a['far']) if a['on'] < .5 else rgb(color))))
    if getattr(s, 'beam', None) and a['on'] > .5:
        x, y, r = s.beam
        for q in (-1, .8): c.drawPath(P(poly((x, y + 1), (x + r * q, y + 26), (x + r * q, y - 18), (x, y - 1))), skia.Paint(AntiAlias=True, Shader=skia.GradientShader.MakeLinear([(x, 0), (x + r * q, 0)], [0x55FFF3CF, 0x00FFF3CF])))
    if getattr(s, 'runs', None) and a['on'] > .5:
        x, y, d, m, r = s.runs
        for i in range(m): c.drawCircle(x, -y - i * d, r, skia.Paint(AntiAlias=True, Color=0xFFFFF3D0))
    for x, y, w, h in getattr(s, 'digits', []):
        f = skia.Font(skia.Typeface.MakeFromFile(os.path.join(R, '..', 'font', 'google_sans_600.ttf')), h * 1.3); c.drawString('9:14', x - w * .42, -y + h * .46, f, skia.Paint(AntiAlias=True, Color=0xFFFFC24A))
    for x, y, r, m, color, cabin in getattr(s, 'wheels', []):
        q = skia.Paint(AntiAlias=True, Style=skia.Paint.kStroke_Style); t = lambda h: col(mix([b * m_ for b, m_ in zip(rgb(h), amb)], haze, a['far']) if a['on'] < .5 else rgb(h), .95)
        q.setColor4f(t(color)); q.setStrokeWidth(1.3); c.drawCircle(x, -y, r, q); q.setStrokeWidth(.7); c.drawCircle(x, -y, r * .88, q); q.setStrokeWidth(.4)
        for i in range(m): z = i * 2 * math.pi / m; c.drawLine(x, -y, x + math.cos(z) * r, -y + math.sin(z) * r, q)
        q = skia.Paint(AntiAlias=True, Color4f=t(cabin))
        for i in range(m): z = i * 2 * math.pi / m; c.drawRoundRect(skia.Rect.MakeXYWH(x + math.cos(z) * r - r * .055, -y + math.sin(z) * r, r * .11, r * .1), r * .03, r * .03, q)
    for x, y, r in getattr(s, 'clocks', []) + ([s.clock] if getattr(s, 'clock', None) else []):
        q = skia.Paint(AntiAlias=True, Style=skia.Paint.kStroke_Style, StrokeCap=skia.Paint.kRound_Cap, Color=0xFF2A2620)
        for turn, l, w in ((10.15 / 12, .55, 1.25), (9 / 60, .86, .85)):
            q.setStrokeWidth(w * r / 7.07); t = turn * 2 * math.pi; c.drawLine(x, -y, x + math.sin(t) * r * l, -y - math.cos(t) * r * l, q)
    # The air gets thicker toward the ground, and in the end there's nothing but that.
    p = skia.Paint(BlendMode=skia.BlendMode.kSrcATop, Shader=skia.GradientShader.MakeLinear([(0, -s.tall * .62), (0, 0)], [col(foot, 0).toColor(), col(foot, a['low']).toColor()]))
    c.drawRect(box, p)
    p = skia.Paint(BlendMode=skia.BlendMode.kDstIn, Shader=skia.GradientShader.MakeLinear([(0, 0), (0, 62)], [0xFF000000, 0x00000000]))
    c.drawRect(box, p)
    c.restore()
    if a['on'] > .5:
        for x, y, r in getattr(s, 'lights', []):
            q = skia.Paint(AntiAlias=True, Shader=skia.GradientShader.MakeRadial((x, -y), r * 6, [0xE0FF5A4A, 0x50FF4A3A, 0x00FF4A3A], [0, .28, 1])); c.drawCircle(x, -y, r * 6, q); c.drawCircle(x, -y, r * .8, skia.Paint(AntiAlias=True, Color=0xFFFFC9BF))
        if getattr(s, 'flame', None):
            x, y, r = s.flame; c.drawCircle(x, -y, r * 2.2, skia.Paint(AntiAlias=True, Shader=skia.GradientShader.MakeRadial((x, -y), r * 2.2, [0xB0FFD070, 0x38FFB840, 0x00FFB840], [0, .4, 1])))

R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'app', 'src', 'main', 'res', 'drawable-nodpi', '')
def scene(s, air, w=411, h=897, k=2.0, x=292, ground=598, size=1, strip=True, lamp=None):
    f = skia.Surface(int(w * k), int(h * k)); c = f.getCanvas(); c.scale(k, k)
    i = skia.Image.open(R + f'sky_{air}.webp'); q = skia.SamplingOptions(skia.FilterMode.kLinear, skia.MipmapMode.kLinear)
    hh = max(h, w * i.height() / i.width()); ww = hh * i.width() / i.height()
    c.drawImageRect(i, skia.Rect.MakeXYWH((w - ww) / 2, h - hh, ww, hh), q)
    c.save(); c.translate(x, ground); c.scale(size, size); paint(c, s, air, lamp); c.restore()
    try:
        j = skia.Image.open(R + f'sky_{air}_front.webp'); jh = ww * j.height() / j.width()
        c.drawImageRect(j, skia.Rect.MakeXYWH((w - ww) / 2, h - jh, ww, jh), q)
    except Exception: pass
    if strip:
        dark = air in ('rain', 'storm', 'night', 'glow')
        for y0, y1 in ((574, 735), (741, 787)):
            r = skia.RRect.MakeRectXY(skia.Rect(16, y0, w - 16, y1), 28, 28)
            c.save(); c.clipRRect(r, True)
            c.saveLayer(None, None, skia.ImageFilters.Blur(9, 9), 0) if False else None
            c.restore()
            c.drawRRect(r, skia.Paint(AntiAlias=True, Color=0x992B2C60 if dark else 0xB8F2F6FC))
        ink = 0xFFFFFFFF if dark else 0xFF0B2B55
        font = skia.Font(skia.Typeface.MakeFromFile(os.path.join(R, '..', 'font', 'google_sans_600.ttf')), 138); c.drawString('−4°', 26, 168, font, skia.Paint(AntiAlias=True, Color=ink))
        font.setSize(32); c.drawString('Sunny all day', 24, 255, font, skia.Paint(AntiAlias=True, Color=ink)); font.setSize(17); c.drawString('Gloves and a warm coat.', 24, 290, font, skia.Paint(AntiAlias=True, Color=ink))
        c.drawRRect(skia.RRect.MakeRectXY(skia.Rect(24, 326, 160, 366), 20, 20), skia.Paint(AntiAlias=True, Color=0x992B2C60 if dark else 0xB8F2F6FC))
    return f.makeImageSnapshot()

def sheet(images, cols, out, gap=6):
    from PIL import Image
    a = [Image.fromarray(i.toarray(colorType=skia.kRGBA_8888_ColorType)).convert('RGB') for i in images]
    w, h = a[0].size; rows = -(-len(a) // cols); o = Image.new('RGB', (cols * (w + gap) - gap, rows * (h + gap) - gap), 'white')
    for n_, i in enumerate(a): o.paste(i, (n_ % cols * (w + gap), n_ // cols * (h + gap)))
    o.save(out); print(o.size)
