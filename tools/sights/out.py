"""Writes the landmarks into the app: one small file for each, and a list of where they are.

    python3 out.py first korea asia europe north west rest
"""
import importlib, os, sys, re
from kit import n
from facts import AT, LAMP, SAY
APP = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'app', 'src', 'main')
A = os.path.join(APP, 'assets', 'sights', ''); os.makedirs(A, exist_ok=True)
K = os.path.join(APP, 'java', 'com', 'glasssky', 'app', 'sky', 'Everywhere.kt')
every = [f() for m in sys.argv[1:] for f in importlib.import_module(m).ALL]
for f in os.listdir(A): os.remove(A + f)
def num(v): return re.sub(r'^(-?)0\.', r'\1.', f'{v:.2f}'.rstrip('0').rstrip('.')) or '0'
for s in every:
    o = []
    for kind, color, lit, width, d in s.parts:
        c = 'ffffff' if color == 'lamp' and kind in 'fs' else '-' if color == 'lamp' else color.lstrip('#')
        o.append(' '.join(dict(f=lambda: ['f', c, num(lit)], s=lambda: ['s', c, num(lit), num(width)], h=lambda: ['h'], w=lambda: ['w', c, num(lit)], l=lambda: ['l', c, num(lit), num(width)])[kind]() + [d]))
    for x, y, r in getattr(s, 'lights', []): o.append(f'. {n(x)} {n(-y)} {n(r)}')
    for x, y, r in getattr(s, 'clocks', []) + ([s.clock] if getattr(s, 'clock', None) else []): o.append(f'o {n(x)} {n(-y)} {n(r)}')
    for x, y, r, m, color, cabin in getattr(s, 'wheels', []): o.append(f'@ {n(x)} {n(-y)} {n(r)} {m} {color[1:]} {cabin[1:]}')
    for x, y, r, at, color in getattr(s, 'rotors', []): o.append(f'+ {n(x)} {n(-y)} {n(r)} {n(at)} {color[1:]}')
    for x, y, w, h in getattr(s, 'digits', []): o.append(f'# {n(x)} {n(-y)} {n(w)} {n(h)}')
    if getattr(s, 'car', None): o.append('> ' + ' '.join(n(-v if i % 2 and i < 8 else v) for i, v in enumerate(s.car[:9])) + ' ' + s.car[9][1:])
    if getattr(s, 'beam', None): x, y, r = s.beam; o.append(f'< {n(x)} {n(-y)} {n(r)}')
    if getattr(s, 'runs', None): x, y, d, m, r = s.runs; o.append(f'^ {n(x)} {n(-y)} {n(-d)} {m} {n(r)}')
    if getattr(s, 'glows', None): x, y, r = s.glows; o.append(f'! {n(x)} {n(-y)} {n(r)}')
    if getattr(s, 'flame', None): x, y, r = s.flame; o.append(f'~ {n(x)} {n(-y)} {n(r)}')
    if getattr(s, 'sparks', None): o.append('* ' + ' '.join(f'{n(x)} {n(-y)}' for x, y in s.sparks))
    open(A + s.id + '.txt', 'w').write('\n'.join(o) + '\n')
def row(s):
    a, b = AT.get(s.id, (None, None)); q = [f'"{s.id}", "{s.name}", {s.lat}, {s.lon}, {s.km}f, {n(s.tall)}f, 0xFF{s.glow.lstrip("#").upper()}.toInt()']
    if s.id in LAMP: q.append(f'lamp = Lamp.{LAMP[s.id]}')
    if getattr(s, 'aside', 0): q.append(f'aside = {n(s.aside)}f')
    if getattr(s, 'mid', 0): q.append(f'mid = {n(s.mid)}f')
    if a is not None: q.append(f'itsLat = {a}, itsLon = {b}')
    if s.id in SAY: q.append(f'says = "{SAY[s.id]}"')
    return f'        Sight({", ".join(q)})'
rows = ',\n'.join(row(s) for s in every)
for k in (AT, LAMP, SAY): assert not set(k) - {s.id for s in every}, set(k) - {s.id for s in every}
open(K, 'w').write(f'''package com.glasssky.app.sky

/** Every city with something in it that everybody knows. Written by sights/out.py, together with what they look like. */
internal val Everywhere: List<Sight> by lazy {{
    listOf(
{rows}
    )
}}
''')
print(len(every), 'landmarks,', sum(os.path.getsize(A + f) for f in os.listdir(A)) // 1024, 'KB')
