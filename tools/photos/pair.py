"""Puts the night picture of a landmark exactly over the one by day, and writes both into the app.

    python3 cut.py sheet.png fukuoka sapporo shanghai ...      (left to right, top row first; -n for the sheet at night)
    python3 pair.py fukuoka sapporo ...                        (what's in place.py; -q leaves the night alone, to look at where things stand)
    python3 preview.py 6 look.png fukuoka,sapporo              (and "night" before the names)

It needs numpy, scipy, Pillow, opencv and skia-python."""
import numpy as np, cv2, os, sys
from PIL import Image
HERE=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,HERE)
O=os.path.join(HERE,'out',''); A=os.path.join(HERE,'..','..','app','src','main','assets','real','')
from place import P
def load(p):
    im=np.array(Image.open(O+p).convert('RGBA')).astype(np.float32)
    return im
def bleed(im):
    # The color goes on outside of the outline, or scaling would mix something else into its edge.
    a=(im[...,3]>200).astype(np.uint8); rgb=np.clip(im[...,:3],0,255).astype(np.uint8)
    d,l=cv2.distanceTransformWithLabels(1-a,cv2.DIST_L2,5,labelType=cv2.DIST_LABEL_PIXEL)
    ys,xs=np.nonzero(a); lut=np.zeros((l.max()+1,2),np.int32); lut[l[ys,xs]]=np.stack([ys,xs],1); q=lut[l]
    return rgb[q[...,0],q[...,1]].astype(np.float32)
def size(im,h):
    w=round(im.shape[1]*h/im.shape[0]); f=cv2.INTER_AREA if h<im.shape[0] else cv2.INTER_CUBIC
    a=cv2.resize(im[...,3],(w,h),interpolation=f); c=cv2.resize(bleed(im),(w,h),interpolation=f); return np.dstack([np.clip(c,0,255),np.clip(a,0,255)])
def spans(a):
    h=a.shape[0]; L=np.zeros(h); R=np.zeros(h); 
    for y in range(h):
        x=np.nonzero(a[y]>90)[0]
        if len(x): L[y],R[y]=x[0],x[-1]+1
        elif y: L[y],R[y]=L[y-1],R[y-1]
    return L,R
def smooth(v,k=5): return np.convolve(np.pad(v,k//2,'edge'),np.ones(k)/k,'valid')
def rows(D,N,reach):
    """Which row of the night picture belongs to every row of the other one: where it's as wide at the same place."""
    (l,r),(m,s)=D,N; h=len(l); w=max(r-l); f=lambda a,b:np.stack([(a-(l.mean()+r.mean())/2)/w,(b-(l.mean()+r.mean())/2)/w])
    d=np.stack([smooth(r-l)/w, np.gradient(smooth(r-l,9))/w*3]); n=np.stack([smooth(s-m)/max(s-m), np.gradient(smooth(s-m,9))/max(s-m)*3])
    k=2*reach+1; cost=np.full((h,k),1e9); back=np.zeros((h,k),int)
    def c(y,j):
        q=y+j-reach
        return 1e6 if q<0 or q>=h else float(np.abs(d[:,y]-n[:,q]).sum())+0.0009*abs(j-reach)
    cost[0]=[c(0,j)+0.02*abs(j-reach) for j in range(k)]
    for y in range(1,h):
        for j in range(k):
            best=min(((cost[y-1,i]+0.012*abs(i-j),i) for i in (j-1,j,j+1) if 0<=i<k)); cost[y,j]=best[0]+c(y,j); back[y,j]=best[1]
    j=int(np.argmin(cost[-1]+0.02*np.abs(np.arange(k)-reach))); out=np.zeros(h)
    for y in range(h-1,-1,-1): out[y]=y+j-reach; j=back[y,j]
    return smooth(out,9)
def over(day,night,reach=26):
    h,w=day.shape[:2]; D=spans(day[...,3]); N=spans(night[...,3]); q=rows(D,N,reach)
    # A single row that sticks out mustn't pull all of it along.
    l,r=smooth(D[0],15),smooth(D[1],15); m,s=smooth(N[0],15),smooth(N[1],15)
    ys=np.clip(q,0,h-1); mm=np.interp(ys,np.arange(h),m); ss=np.interp(ys,np.arange(h),s)
    X=np.arange(w)[None,:].repeat(h,0); t=(X+0.5-l[:,None])/np.maximum(r-l,1)[:,None]
    mx=(mm[:,None]+t*(ss-mm)[:,None]-0.5).astype(np.float32); my=ys[:,None].repeat(w,1).astype(np.float32)
    return cv2.remap(night[...,:3],mx,my,cv2.INTER_CUBIC,borderMode=cv2.BORDER_REPLICATE), np.abs(q-np.arange(h)).max()
MOST=4.0
def lanczos(im,w,h):
    f=cv2.INTER_AREA if h<im.shape[0] else cv2.INTER_LANCZOS4
    a=cv2.resize(im[...,3],(w,h),interpolation=f); c=cv2.resize(bleed(im),(w,h),interpolation=f)
    if h>im.shape[0]*1.02: b=cv2.GaussianBlur(c,(0,0),1.2); c=c+(c-b)*.5
    return np.dstack([np.clip(c,0,255),np.clip(a,0,255)])
def edges(im):
    g=cv2.cvtColor(np.clip(im[...,:3],0,255).astype(np.uint8),cv2.COLOR_RGB2GRAY).astype(np.float32); a=im[...,3]/255
    g=g*a; m=cv2.GaussianBlur(g,(0,0),9); s=np.sqrt(cv2.GaussianBlur((g-m)**2,(0,0),9))+6; q=(g-m)/s
    e=np.hypot(cv2.Sobel(q,cv2.CV_32F,1,0),cv2.Sobel(q,cv2.CV_32F,0,1)); return cv2.GaussianBlur(e+4*np.hypot(cv2.Sobel(a,cv2.CV_32F,1,0),cv2.Sobel(a,cv2.CV_32F,0,1)),(0,0),1.5)
def alike(a,b,m): a,b=a[m],b[m]; a=a-a.mean(); b=b-b.mean(); return float((a*b).sum()/np.sqrt((a*a).sum()*(b*b).sum()+1e-6))
def calm(f,e,m,far):
    # Only where there's something to go by, and nothing in it that bends a straight line.
    w=(np.clip(e/np.percentile(e[m],90),0,1)*m).astype(np.float32)+1e-4; b=lambda q:cv2.GaussianBlur(q,(0,0),far)
    med=np.dstack([cv2.medianBlur(f[...,i],5) for i in (0,1)]); q=b(w); return np.dstack([b(med[...,i]*w)/q for i in (0,1)])
def rows2(D,N,reach):
    """Which row of the night picture belongs to every row of the other one, by how wide it is there and how that changes."""
    (l,r),(m,s)=D,N; h=len(l); w=max(r-l); z=max(s-m); c0=(l.mean()+r.mean())/2; c1=(m.mean()+s.mean())/2
    f=lambda a,b,c,z:np.stack([smooth(b-a)/z, np.clip(np.gradient(smooth(b-a,7))/z*4,-.5,.5), ((a+b)/2-c)/z*.6])
    d=f(l,r,c0,w); n=f(m,s,c1,z); k=2*reach+1; J=np.arange(k); off=np.abs(J-reach); q=np.arange(h)[:,None]+J[None]-reach; ok=(q>=0)&(q<h)
    C=np.where(ok,np.abs(d[:,:,None]-n[:,np.clip(q,0,h-1)]).sum(0),1e6)+.00025*off*26/reach
    cost=C[0]+.02*off; back=np.zeros((h,k),np.int32)
    for y in range(1,h):
        up=np.concatenate([[1e9],cost[:-1]])+.010; dn=np.concatenate([cost[1:],[1e9]])+.010; A=np.stack([up,cost,dn]); i=A.argmin(0); back[y]=J+i-1; cost=A.min(0)+C[y]
    j=int(np.argmin(cost+.02*off)); out=np.zeros(h)
    for y in range(h-1,-1,-1): out[y]=y+j-reach; j=back[y,j]
    return smooth(out,9)
def by_rows(d,n0,na,q):
    h,w=d.shape[:2]; D=spans(d[...,3]); N=spans(na); l,r=smooth(D[0],9),smooth(D[1],9); m,s=smooth(N[0],9),smooth(N[1],9)
    ys=np.clip(q,0,h-1); mm=np.interp(ys,np.arange(h),m); ss=np.interp(ys,np.arange(h),s); X=np.arange(w)[None,:].repeat(h,0); t=(X+.5-l[:,None])/np.maximum(r-l,1)[:,None]
    return (mm[:,None]+t*(ss-mm)[:,None]-.5).astype(np.float32), ys[:,None].repeat(w,1).astype(np.float32)
def by_pins(d,na,pins,straight=False):
    """The same with a few heights that belong to each other, by day and at night, from 0 at the top to 1."""
    h,w=d.shape[:2]; v=np.array(pins,float); Y=(np.arange(h)+.5)/h; q=np.interp(Y,v[:,0],v[:,1]); k=max(3,int(h*.02))|1; q=np.convolve(np.pad(q,k//2,'reflect',reflect_type='odd'),np.ones(k)/k,'valid')*h-.5; q=np.clip(q,2,h-4)
    D=spans(d[...,3]); N=spans(na); g=lambda u:cv2.GaussianBlur(u.reshape(-1,1).astype(np.float32),(0,0),h*.010).ravel()
    l,r_=g(D[0]),g(D[1]); m=np.interp(q,np.arange(h),g(N[0])); e=np.interp(q,np.arange(h),g(N[1])); c0,c1=(l+r_)/2,(m+e)/2; z=np.clip((e-m)/np.maximum(r_-l,1),.75,1.33)
    if straight: z=np.ones(h); c1=c0+np.mean(c1-c0)
    X=np.arange(w)[None,:].repeat(h,0); return (c1[:,None]+(X+.5-c0[:,None])*z[:,None]-.5).astype(np.float32), q[:,None].repeat(w,1).astype(np.float32)
def register(d,n,how=None):
    """The night over the day. The one that fits best: moved as a whole, or row by row; and then what's left of a difference inside of it."""
    h,w=d.shape[:2]; ed=edges(d); m=d[...,3]>128; n0=np.dstack([bleed(n),n[...,3]]); en=edges(n0); yy,xx=np.mgrid[0:h,0:w].astype(np.float32); na=n[...,3]; cand=[('as is',xx,yy)]
    try:
        M=np.eye(2,3,dtype=np.float32); r,M=cv2.findTransformECC(ed,en,M,cv2.MOTION_AFFINE,(3,120,1e-5),None,7); cand.append(('moved',M[0,0]*xx+M[0,1]*yy+M[0,2],M[1,0]*xx+M[1,1]*yy+M[1,2]))
    except cv2.error: pass
    for reach in (max(8,int(h*.03)),max(20,int(h*.17))): cand.append((f'rows{reach}',)+by_rows(d,n0,na,rows2(spans(d[...,3]),spans(na),reach)))
    if isinstance(how,(list,tuple)): cand=[('pins',)+by_pins(d,na,list(how),isinstance(how,tuple))]; how='pins'
    # Its first and last rows are a little ragged.
    full=na.sum(1); good=np.nonzero(full>full.max()*.02)[0]; cand=[(k,x.astype(np.float32),np.clip(y,good[0]+1,good[-1]-3).astype(np.float32)) for k,x,y in cand]
    take=lambda x,y:cv2.remap(n0[...,:3],x,y,cv2.INTER_CUBIC,borderMode=cv2.BORDER_REPLICATE)
    def score(x,y,c):
        a=cv2.remap(na,x,y,cv2.INTER_LINEAR,borderMode=cv2.BORDER_CONSTANT,borderValue=0); return alike(ed,edges(np.dstack([c,d[...,3]])),m)-1.6*float((a[m]<100).mean())
    S=[]
    for k,x,y in cand:
        if how and not k.startswith(how): continue
        c=take(x,y); S.append((score(x,y,c),k,x,y,c))
    S.sort(key=lambda t:-t[0]); v,k,x,y,c=S[0]
    to=lambda e:np.clip(e/np.percentile(e[m],98)*255,0,255).astype(np.uint8)
    dis=cv2.DISOpticalFlow_create(cv2.DISOPTICAL_FLOW_PRESET_MEDIUM); dis.setVariationalRefinementAlpha(60.)
    f=dis.calc(to(ed),to(edges(np.dstack([c,d[...,3]]))),None); f=calm(f,ed,m,max(16,h*.045)); l=np.hypot(f[...,0],f[...,1])[...,None]; f=f*np.minimum(1,h*.02/np.maximum(l,1e-3))
    x2=cv2.remap(x,xx+f[...,0],yy+f[...,1],cv2.INTER_LINEAR,borderMode=cv2.BORDER_REPLICATE); y2=cv2.remap(y,xx+f[...,0],yy+f[...,1],cv2.INTER_LINEAR,borderMode=cv2.BORDER_REPLICATE); c2=take(x2,y2); v2=score(x2,y2,c2)
    if v2>v+.012: return c2,k+'+flow',v,v2
    return c,k,v,v2
TINT={'budapest':(.98,1.02,.985),'athens':(.985,1.015,.94),'madrid':(.985,1.02,.96),'rome':(.99,1.015,.96),'havana':(.96,1.03,.90),'milan':(.99,1.01,.97)}
def clean(id,im):
    # Some of them had caught a little of the pink that was behind them.
    if id in TINT: im[...,:3]=np.clip(im[...,:3]*np.array(TINT[id],np.float32),0,255)
    if id in('havana','nairobi'): im[...,2]=np.minimum(im[...,2],im[...,1]*(.93 if id=='havana' else .80)); im[...,0]=np.minimum(im[...,0],im[...,1]*(1.24 if id=='havana' else 1.32))
    if id=='nairobi':
        y=int(im.shape[0]*.90); g=im[y:,:,:3]; v=g.mean(2,keepdims=True)/140; im[y:,:,:3]=g*.45+np.array([166,156,98],np.float32)*v*.55
    return im
def ranges(id,s,box):
    """The drawn parts that it stands in for."""
    if 'n' in s: return list(s['n'])
    from preview import which
    w=which(id,{'box':box}); out=[]
    for i in w:
        if out and out[-1]==i-1: out[-1]=i
        else: out+=[i,i]
    return out
def lit(im,dials):
    """A clock is round at night as well, and it's lit from behind."""
    h,w=im.shape[:2]; yy,xx=np.mgrid[0:h,0:w]
    for fx,fy,fr in dials:
        x,y,r=fx*w-.5,fy*h-.5,fr*h; q=np.hypot(xx-x,yy-y); ring=im[(q>r*1.45)&(q<r*1.9)]; c=np.median(ring,0); over=np.clip((r*1.36-q)/(r*.14),0,1)[...,None]
        im=im*(1-over)+c*over; rim=np.clip(r*1.16-q+.5,0,1)[...,None]; im=im*(1-rim)+c*.42*rim; k=np.clip(r*1.02-q+.5,0,1)[...,None]; im=im*(1-k)+np.array([255,245,220],np.float32)*(1-.06*np.clip(q/r,0,1)[...,None]**2)*k
    return im
def main(ids,quick):
    lines=[]
    for id in ids:
        s=P[id]; d0=clean(id,load(id+'.png')); n0=load(id+'-night.png') if id!='geneva' else d0
        if s.get('flip'): d0=d0[:,::-1].copy(); n0=n0[:,::-1].copy()
        part=s.get('part',1); u=(s['foot']-s['top'])/part; h=round(min(d0.shape[0],u*MOST) if d0.shape[0]>u*3.2 else min(d0.shape[0]*1.35,u*3.2)); w=round(d0.shape[1]*h/d0.shape[0])
        d=lanczos(d0,w,h); n=lanczos(n0,w,h); a=d[...,3]
        if quick: rgb,how,v,v2=d[...,:3]*np.array([.35,.35,.5]),'-',0,0
        else: rgb,how,v,v2=register(d,n,s.get('how'))
        if not quick: rgb=lit(np.clip(rgb,0,255).astype(np.float32),s.get('o',[]))
        t=np.nonzero(a[max(2,int(h*.006))]>90)[0]; ax=s['at'] if s['at']!='tip' else (t.mean()+.5)/w if len(t) else .5
        if part<1: y0=int(h*part); t=np.clip((np.arange(h)-y0)/(h-y0),0,1); a=a*(1-t*t*(3-2*t))[:,None]
        W=w*u/h; l=s['x']-ax*W; r=l+W
        if s.get('loop'):
            i,j=(round(v*w) for v in s['loop']); d,rgb,a=(np.concatenate([q[:,i:j],q[:,i:]],1) for q in (d,rgb,a)); l+=(i-(j-i))*u/h
        if s.get('again'):
            # The front one stands over a bit of the other, so that there's no gap between two houses.
            k=round(w*s['again']); o=round(w*s.get('lap',.006)); t=k-o; W2=t+w; d2=np.zeros((h,W2,4),np.float32); r2=np.zeros((h,W2,3),np.float32); a2=np.zeros((h,W2),np.float32)
            d2[:,:k]=d[:,w-k:]; r2[:,:k]=rgb[:,w-k:]; a2[:,:k]=a[:,w-k:]; q=(a/255)[...,None]
            d2[:,t:,:3]=d2[:,t:,:3]*(1-q)+d[...,:3]*q; r2[:,t:]=r2[:,t:]*(1-q)+rgb*q; a2[:,t:]=255-(255-a2[:,t:])*(1-a/255)
            bare=a2<8; d2[...,:3][bare]=np.concatenate([d[:,w-k:w-k+t],d],1)[...,:3][bare]; r2[bare]=np.concatenate([rgb[:,w-k:w-k+t],rgb],1)[bare]; d,rgb,a=d2,r2,a2; l-=t*u/h
        if s.get('ends'):   # it goes on over there, and gets lost in the air
            for side,far in enumerate(s['ends']):
                if not far: continue
                k=round(far*h/u); t=np.clip(np.arange(a.shape[1])/k,0,1); t=t if side==0 else t[::-1]; a=a*(t*t*(3-2*t))[None,:]
        q=int(s.get('q',84))
        Image.fromarray(np.dstack([np.clip(d[...,:3],0,255),a]).astype(np.uint8),'RGBA').save(A+id+'.webp',quality=q,method=6 if not quick else 2,alpha_quality=88)
        Image.fromarray(np.dstack([np.clip(rgb,0,255),a]).astype(np.uint8),'RGBA').save(A+id+'-night.webp',quality=q-2,method=6 if not quick else 2,alpha_quality=88)
        line=[id,round(l,2),s['top'],round(r,2),round(s['top']+u,2)]+list(s.get('more',[]))
        for fx,fy,fr in s.get('o',[]): line+=['o',round(r-W+fx*W,2),round(s['top']+fy*u,2),round(fr*u,2)]
        if 'digits' in s: fx,fy,fw,fh=s['digits']; line+=['#',round(r-W+fx*W,2),round(s['top']+fy*u,2),round(fw*W,2),round(fw*W*.9/5/.6/1.28,2)]
        line+=['n']+ranges(id,s,[l,s['top'],r,s['top']+u])
        for q in 'bk':
            if q in s: line+=[q]+(s[q] if isinstance(s[q],list) else [s[q]])
        lines.append(' '.join(map(str,line))); print(lines[-1][:150],'|',how,round(v,2),round(v2,2),'|',(a.shape[1],h),os.path.getsize(A+id+'.webp')//1024,'+',os.path.getsize(A+id+'-night.webp')//1024,'KB',flush=True)
    old={l.split()[0]:l for l in open(A+'list.txt').read().splitlines() if l}
    old.update({l.split()[0]:l for l in lines}); open(A+'list.txt','w').write('\n'.join(old[k] for k in sorted(old))+'\n')
if __name__=='__main__': ARGS=sys.argv[1:]; q='-q' in ARGS; main([a for a in ARGS if a!='-q'],q)
