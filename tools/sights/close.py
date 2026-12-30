"""A few of them in a few skies, side by side in close.png:

    python3 close.py north prague,vienna clear,night 1.35 340 235 4
"""
import sys, look, skia, importlib
from PIL import Image
mod = importlib.import_module(sys.argv[1]); names = sys.argv[2].split(','); airs = sys.argv[3].split(','); k = float(sys.argv[4]); w = float(sys.argv[5]) if len(sys.argv) > 5 else 250; h = float(sys.argv[6]) if len(sys.argv) > 6 else 250
al = {f.__name__: f for f in mod.ALL}; im = []
SKY = dict(clear=('#7fbdf0', '#c4e0fa'), cloud=('#b9c1cd', '#d3d8e0'), night=('#0b0c25', '#15163a'), glow=('#7a4585', '#ea7488'), dawn=('#a9a0f5', '#f5bcb8'), gold=('#fbc492', '#ffdba2'), rain=('#27455e', '#3d5f78'), storm=('#2c4158', '#3f4a70'), snow=('#cfe1f5', '#e2eefb'))
for n in names:
    for a in airs:
        s = al[n](); f = skia.Surface(int(w * k), int(h * k)); c = f.getCanvas(); t, b = SKY[a]
        c.drawPaint(skia.Paint(Shader=skia.GradientShader.MakeLinear([(0, 0), (0, h * k)], [look.col(look.rgb(t)).toColor(), look.col(look.rgb(b)).toColor()])))
        c.scale(k, k); c.translate(w * .71, h - 24); look.paint(c, s, a); im.append(f.makeImageSnapshot())
look.sheet(im, int(sys.argv[7]) if len(sys.argv) > 7 else len(airs), 'close.png')
