"""preview.py cols out.png [night] ids…  - puts the photos into the drawn scenes the way the app does, with a ruler. For placing them."""
import sys, os, re
HERE=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,os.path.join(HERE,'..','sights')); sys.path.insert(0,HERE)
import skia
from look import parse
D=os.path.join(HERE,'..','..','app','src','main','assets','sights','')
A=os.path.join(HERE,'..','..','app','src','main','assets','real','')
def spec():
    o={}
    for l in open(A+'list.txt'):
        q=l.split()
        if not q: continue
        s={'box':list(map(float,q[1:5]))}; k=None
        for t in q[5:]:
            if len(t)==1 and not t.isdigit(): k=t; s.setdefault(k,[])
            else: s[k].append(float(t) if re.fullmatch(r'-?[\d.]+',t) else t)
        o[q[0]]=s
    return o
def parts(id):
    out=[]
    for line in open(D+id+'.txt'):
        line=line.rstrip('\n')
        if len(line)<3: continue
        k=line[0]
        if k=='h': out.append(('h',0,0,0,parse(line[2:])))
        elif k in 'fswl':
            q=line.split(' ',3 if k in 'fw' else 4); out.append((k,0 if q[1]=='-' else int(q[1],16),float(q[2]),float(q[3]) if len(q)==5 else 0,parse(q[-1])))
    return out
def has(b,s):
    l,t,r,bt=s['box']; cx=(b.left()+b.right())/2
    return cx>l-3 and cx<r+3 and b.width()<(r-l+24)*1.2
def which(id,s):
    """The numbers of the parts that the photo stands in for."""
    ps=parts(id); out=[]
    if 'n' in s:
        v=list(map(int,s['n'])); return [i for i in range(len(ps)) if any(a<=i<=b for a,b in zip(v[::2],v[1::2]))]
    own=False; there=False
    for i,p in enumerate(ps):
        b=p[4].getBounds()
        if p[0] in 'fs': own=(p[2]>=.3 or there and p[2]>=.1) and has(b,s)
        if own and has(b,s): out.append(i); there=True
    return out
def scene(c,id,s,night,marks=True):
    ps=parts(id); gone=set(which(id,s)) if s else set(); there=not s; first=int(s['b'][0]) if s and 'b' in s else min(gone) if gone else -1
    own=set(); q=list(map(int,s.get('k',[]))) if s else []
    for a_,b_ in zip(q[::2],q[1::2]): own|=set(range(a_,b_+1))
    for i,p in enumerate(ps):
        if i in gone or i==first and not there:
            if i==first and not there:
                im=skia.Image.open(A+id+('-night' if night else '')+'.webp'); l,t,r,b=s['box']
                c.drawImageRect(im,skia.Rect.MakeLTRB(l,t,r,b),skia.SamplingOptions(skia.CubicResampler.Mitchell()))
                if 'x' in s: c.drawImageRect(im,skia.Rect.MakeLTRB(0,im.height()-2,im.width(),im.height()-1),skia.Rect.MakeLTRB(l,b-.2,r,b+s['x'][2]))
                there=True
            if i in gone: continue
        k,col,lit,w,path=p
        if k=='l' : continue
        pt=skia.Paint(AntiAlias=True)
        hz=(0x14,0x17,0x38) if night else (0xBF,0xE0,0xFF)
        if k=='h': pt.setColor(skia.Color(*hz)); c.drawPath(path,pt); continue
        rgb=[(col>>16)&255,(col>>8)&255,col&255] if k!='w' else ([255,216,154] if night else [0x33,0x46,0x5f])
        m=.45 if lit<0 else (.18+(.30 if s and lit>=.3 and i not in own else 0))
        if k!='w' or not night:
            if night: rgb=[v*(.25+.5*max(0,lit)) for v in rgb]
            rgb=[int(v+(h-v)*m) for v,h in zip(rgb,hz)]
        pt.setColor(skia.Color(*[max(0,min(255,int(v))) for v in rgb]))
        if k=='w': pt.setAlphaf(max(.25,lit) if not night else .9)
        if k=='s': pt.setStyle(skia.Paint.kStroke_Style); pt.setStrokeWidth(w); pt.setStrokeCap(skia.Paint.kRound_Cap); pt.setStrokeJoin(skia.Paint.kRound_Join)
        c.drawPath(path,pt)
    if s and marks:
        for i in range(0,len(s.get('o',[])),3): x,y,r=s['o'][i:i+3]; c.drawCircle(x,y,r,skia.Paint(AntiAlias=True,Style=skia.Paint.kStroke_Style,StrokeWidth=.6,Color=0xFFFF0000)); c.drawLine(x,y,x+r*.5,y-r*.3,skia.Paint(AntiAlias=True,StrokeWidth=.6,Color=0xFF202020))
        for k,cc in (('.',0xFFFF2020),('~',0xFFFFA000),('!',0xFF00C0FF),('<',0xFFFFFF00)):
            v=s.get(k,[])
            for i in range(0,len(v),3): c.drawCircle(v[i],v[i+1],2,skia.Paint(AntiAlias=True,Color=cc))
        if '#' in s: x,y,w,h=s['#']; c.drawRect(skia.Rect.MakeXYWH(x-w/2,y-h/2,w,h),skia.Paint(Style=skia.Paint.kStroke_Style,StrokeWidth=.6,Color=0xFFFFC040))
        if '>' in s:
            v=s['>']; q=skia.Path(); q.moveTo(v[0],v[1]); q.cubicTo(*v[2:8]); c.drawPath(q,skia.Paint(AntiAlias=True,Style=skia.Paint.kStroke_Style,StrokeWidth=.6,Color=0xFFFF0000))
if __name__=='__main__':
    v=sys.argv[1:]; cols=int(v[0]); out=v[1]; v=v[2:]; night=v[0]=='night'
    if night: v=v[1:]
    ruler=os.environ.get('RULER','1')=='1'; k=float(os.environ.get('K','.78'))
    ids=v[0].split(','); S=spec(); W,H=int(512*k),int(320*k); X0,Y0=336*k,256*k
    s=skia.Surface(cols*W,((len(ids)+cols-1)//cols)*H); c=s.getCanvas(); c.clear(0xFF141738 if night else 0xFFBFE0FF); f=skia.Font(skia.Typeface('Arial'),15); g=skia.Font(skia.Typeface('Arial'),10)
    for i,id in enumerate(ids):
        x,y=(i%cols)*W,(i//cols)*H; c.save(); c.clipRect(skia.Rect.MakeXYWH(x,y,W-4,H-4)); c.save(); c.translate(x+X0,y+Y0); c.scale(k,k); scene(c,id,S.get(id),night); c.restore()
        if ruler:
            for u in range(-300,151,50): X=x+X0+u*k; c.drawLine(X,y,X,y+H,skia.Paint(Color=0x44FF0000,StrokeWidth=1)); c.drawString(str(u),X+2,y+H-8,g,skia.Paint(Color=0xFFCC0000,AntiAlias=True))
            for q in range(-200,51,50): Y=y+Y0+q*k; c.drawLine(x,Y,x+W,Y,skia.Paint(Color=0x440000FF if q else 0xAA0000FF,StrokeWidth=1))
        c.drawString(id,x+6,y+16,f,skia.Paint(Color=0xFFFFFFFF if night else 0xFF000000,AntiAlias=True)); c.restore()
    s.makeImageSnapshot().save(out)
