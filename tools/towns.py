# towns.py: the places the app knows by itself -> app/src/main/assets/places.bin
# From GeoNames (CC BY 4.0), with English names for the big ones from Natural Earth.
#
# It needs these in a folder called geo next to it, from download.geonames.org/export/dump:
#   admin1CodesASCII.txt, countryInfo.txt
#   pick.tsv: the lines of allCountries.txt that are worth having. Towns with at least 1,000 people and every
#             capital and county seat, areas (ADM1 to ADM4) with at least 15,000, and in South Korea all of the
#             areas, neighborhoods (PPLX) and stations (RSTN).
#   towns.tsv: people, English name, Korean name, latitude, longitude, from Natural Earth's populated places.
import os
HERE=os.path.dirname(os.path.abspath(__file__))
import re,math,struct,unicodedata,collections,sys,zlib
G=HERE+'/geo/'
A=HERE+'/../app/src/main/assets/'
strip=lambda s:''.join(c for c in unicodedata.normalize('NFD',s) if unicodedata.category(c)!='Mn')
X=str.maketrans({'ß':'ss','ø':'o','Ø':'O','đ':'d','Đ':'D','ł':'l','Ł':'L','æ':'ae','Æ':'AE','œ':'oe','ð':'d','Ð':'D','þ':'th','Þ':'Th','ı':'i','’':"'",'‘':"'",'ʻ':"'",'ŏ':'o','ŭ':'u'})
def key(s): return re.sub(r"['`´.]",'',strip(s.translate(X)).lower()).replace('ß','ss').strip() if not re.search('[\uac00-\ud7a3]',s) else unicodedata.normalize('NFC',s).lower()
V='ㅏ ㅐ ㅑ ㅒ ㅓ ㅔ ㅕ ㅖ ㅗ ㅗㅏ ㅗㅐ ㅗㅣ ㅛ ㅜ ㅜㅓ ㅜㅔ ㅜㅣ ㅠ ㅡ ㅡㅣ ㅣ'.split()
I='ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ'
F=['']+'ㄱ ㄲ ㄱㅅ ㄴ ㄴㅈ ㄴㅎ ㄷ ㄹ ㄹㄱ ㄹㅁ ㄹㅂ ㄹㅅ ㄹㅌ ㄹㅍ ㄹㅎ ㅁ ㅂ ㅂㅅ ㅅ ㅆ ㅇ ㅈ ㅊ ㅋ ㅌ ㅍ ㅎ'.split()
def enc(k):
    b=bytearray()
    for c in k:
        o=ord(c)
        if 0xac00<=o<=0xd7a3:
            o-=0xac00
            for j in I[o//588]+V[o//28%21]+F[o%28]: b.append(0x80+ord(j)-0x3131)
        elif 0x3131<=o<=0x3163: b.append(0x80+o-0x3131)
        else: b+=c.encode()
    return bytes(b)
R={}
for l in open(G+'admin1CodesASCII.txt',encoding='utf8'):
    c,n,_,_=l.rstrip('\n').split('\t'); R[c]=n
C={}
for l in open(G+'countryInfo.txt',encoding='utf8'):
    if l[0]!='#':
        p=l.split('\t'); C[p[0]]=p[4]
C.update({'KR':'South Korea','KP':'North Korea','CZ':'Czechia','CD':'DR Congo','CG':'Congo','MM':'Myanmar','TR':'Türkiye','PS':'Palestine','NL':'Netherlands','PH':'Philippines','BS':'Bahamas','GM':'Gambia'})
def far(a,b):
    r=math.pi/180; h=math.sin((b[0]-a[0])*r/2)**2+math.cos(a[0]*r)*math.cos(b[0]*r)*math.sin((b[1]-a[1])*r/2)**2; return 12742*math.asin(math.sqrt(min(1,h)))
class P: __slots__='name alt lat lon cl cd cc a1 a2 a3 pop region city kind keys id'.split()
L=[]
for l in open(G+'pick.tsv',encoding='utf8'):
    q=l.rstrip('\n').split('\t'); p=P(); p.id=int(q[0]); p.name=q[1]; p.alt=q[3].split(',') if q[3] else []; p.lat=float(q[4]); p.lon=float(q[5]); p.cl=q[6]; p.cd=q[7]; p.cc=q[8]; p.a1=q[10]; p.a2=q[11]; p.a3=q[12]; p.pop=int(q[14] or 0); p.region=''; p.city=''; p.kind=0; p.keys=[]; L.append(p)
print(len(L),'picked')
HAN=re.compile('^[\u4e00-\u9fff\u3040-\u30ff]+$'); HANGUL=re.compile('^[\uac00-\ud7a30-9·]+$')
def local(p):
    # its name in its own letters, for whoever types that
    t={'KR':HANGUL,'KP':HANGUL,'JP':HAN,'CN':HAN,'TW':HAN,'HK':HAN,'MO':HAN,'RU':re.compile('^[\u0400-\u04ff -]+$'),'UA':re.compile('^[\u0400-\u04ff -]+$'),'BG':re.compile('^[\u0400-\u04ff -]+$'),'BY':re.compile('^[\u0400-\u04ff -]+$'),'GR':re.compile('^[\u0370-\u03ff\u1f00-\u1fff -]+$'),'IL':re.compile('^[\u0590-\u05ff -]+$'),'TH':re.compile('^[\u0e00-\u0e7f]+$')}.get(p.cc) or (re.compile('^[\u0600-\u06ff -]+$') if p.cc in 'SA AE EG IQ JO KW LB LY MA OM QA SY TN YE BH DZ SD IR PK'.split() else None)
    if not t: return []
    a=[x for x in p.alt if t.match(x)]
    # the shortest is the plain one, and in Korean every one of them is worth having
    a=sorted(set(a),key=len); return a[:3] if p.cc=='KR' else a[:2]
OLD={'Pusan','Inchon','Taegu','Kwangju','Taejon','Cheju','Kyongju','Chonju','Chongju','Songnam','Puchon','Koyang','Uijongbu','Kumi','Chunchon','Chinju','Kimhae','Wonju'}
ONE={'jung','dong','seo','nam','buk'}
def root(n):
    n=strip(n).replace(' District','').replace(' City','')
    m=re.match(r'^(.*?)-?(si|gun|gu)$',n) if re.search(r'-(si|gun|gu)$',n) else None
    if not m: return n
    return n if m.group(2)=='gu' and m.group(1).lower() in ONE else m.group(1)
out=[]; adm={}
KR=[p for p in L if p.cc=='KR']; REST=[p for p in L if p.cc!='KR']
METRO={'11':'Seoul','10':'Busan','15':'Daegu','12':'Incheon','18':'Gwangju','19':'Daejeon','21':'Ulsan','22':'Sejong'}
PROV={k[3:]:re.sub('-(do|si)$','',v).replace(' State','') for k,v in R.items() if k.startswith('KR.')}
PROV.update({'01':'Jeju','03':'North Jeolla','05':'North Chungcheong','06':'Gangwon','13':'Gyeonggi','14':'North Gyeongsang','16':'South Jeolla','17':'South Chungcheong','20':'South Gyeongsang'})
hroot=lambda p:[re.sub('(특별시|광역시|특별자치시|시|군|구)$','',x) for x in p.alt if HANGUL.match(x)]
two={}
for p in KR:
    if p.cd=='ADM2': two[p.a2]=root(p.name)
seen=collections.defaultdict(list)
def add(p,name,region,city,kind,pop=None,more=()):
    p.keys=[]; n=strip(name) if p.cc=='KR' else name
    for k in [key(n)]+[key(x) for x in more]+[key(x) for x in local(p)]:
        if k and k not in p.keys: p.keys.append(k)
    p.name=n; p.region=region; p.city=city; p.kind=kind
    if pop is not None: p.pop=pop
    out.append(p)
# Korea: cities by what they're called today, then their districts, neighborhoods and stations
for p in KR:
    if not p.a1 and p.a2: p.a1=p.a2[:2]
cities=[p for p in KR if p.cl=='P' and p.cd!='PPLX' and p.pop>=1000]
a2=[p for p in KR if p.cd=='ADM2']
done=set()
for p in a2:
    metro=p.a1 in METRO; r=root(p.name)
    if metro and re.search(r'gu$|District',p.name) : add(p,r,'',METRO[p.a1],1,more=(p.name.replace(' ','-'),)); continue
    h=set(hroot(p)); m=[c for c in cities if c.id not in done and far((c.lat,c.lon),(p.lat,p.lon))<25 and (h&set(hroot(c)) or root(c.name)==r)]
    if m:
        c=max(m,key=lambda c:c.pop); done.add(c.id); p.lat,p.lon=c.lat,c.lon; p.pop=max(p.pop,c.pop); p.alt+=c.alt; more=(p.name,c.name,strip(c.name))+tuple(x for x in c.alt if x in OLD)
    else: more=(p.name,)
    add(p,r,PROV.get(p.a1,'') if not metro else METRO[p.a1],'',0,pop=max(p.pop,20000),more=more)
for c in cities:
    if c.id in done: continue
    n=root(c.name)
    if any(q.kind==0 and q.name==strip(n) and far((q.lat,q.lon),(c.lat,c.lon))<25 for q in out): continue
    if re.search(r'-?(dong|ri|ni)$',strip(n)) and c.pop<250000: continue
    metro=METRO.get(c.a1); add(c,n,'' if n==metro else metro or PROV.get(c.a1,''),'',0,more=(c.name,)+tuple(x for x in c.alt if x in OLD))
g=collections.OrderedDict()
for p in KR:
    if p.cd in('ADM3','PPLX') and p.name:
        n=strip(p.name); n=re.sub(r'(?<=[a-z])(dong)$',r'-dong',n) if '-' not in n and n.endswith('dong') else n
        g.setdefault((n,p.a1,p.a2),[]).append(p)
for (n,a1,a_2),q in g.items():
    p=q[0]; p.lat=sum(x.lat for x in q)/len(q); p.lon=sum(x.lon for x in q)/len(q); p.alt=[re.sub(r'[0-9]+(?=동$)','',x) for y in q for x in y.alt if HANGUL.match(x)]
    t=two.get(a_2,''); metro=METRO.get(a1)
    gu=n.endswith('-gu'); add(p,root(n) if gu else n,'' if metro else PROV.get(a1,''),', '.join(x for x in ((t if t!=metro else ''),metro or '') if x) if metro else t,1 if gu else 2,pop=max([x.pop for x in q]+[120000 if gu else 9000]))
sub={}
for p in KR:
    if p.cd=='RSTN':
        n=re.sub(r'-?yeok$','',strip(p.name)).strip('- '); n=re.sub('ipgu$',' Univ' if 0 else '',n) if 0 else n
        if 'Yeok' in n or len(n)>22: continue
        if len(n)<2 or re.search(r'[0-9(]',n) or n.lower().endswith('station'): n=re.sub(r' ?[Ss]tation$','',n)
        k=(n.lower(),p.a1,p.a2)
        if k in sub: continue
        sub[k]=1; t=two.get(p.a2,''); metro=METRO.get(p.a1); add(p,n+' Station',''if metro else PROV.get(p.a1,''),', '.join(x for x in ((t if t!=metro else ''),metro or '') if x) if metro else t,3,pop=12000,more=())
# What an area's called, where that's neither a district nor a neighborhood.
for n,h,la,lo,c in (('Hongdae','홍대',37.5563,126.9236,'Mapo, Seoul'),('Myeongdong','명동',37.5636,126.9850,'Jung-gu, Seoul'),('Garosu-gil','가로수길',37.5209,127.0230,'Gangnam, Seoul'),('Yeouido','여의도',37.5216,126.9243,'Yeongdeungpo, Seoul'),('Insadong','인사동',37.5740,126.9855,'Jongno, Seoul'),('Songdo','송도',37.3830,126.6560,'Incheon'),('Haeundae Beach','해운대해수욕장',35.1587,129.1604,'Busan'),('Pangyo','판교',37.3948,127.1112,'Seongnam')):
    p=P(); p.id=0; p.alt=[h]; p.lat=la; p.lon=lo; p.cc='KR'; p.a1=p.a2=p.a3=''; p.pop=0; p.cl='P'; p.cd='PPLX'; add(p,n,'',c,2,pop=40000,more=('Hongik University',) if n=='Hongdae' else ())
print(len(out),'in Korea')
# everywhere else
NE=[]
for l in open(G+'towns.tsv',encoding='utf8'):
    q=l.rstrip('\n').split('\t'); NE.append((int(q[0]),q[1],q[2],float(q[3]),float(q[4])))
grid=collections.defaultdict(list)
big=[p for p in REST if p.cl=='P' and p.cd not in('PPLX',) and p.pop>=1000 or p.cd=='PPLC']
for p in big: grid[(int(p.lat),int(p.lon))].append(p)
def around(la,lo,k,d=1):
    for i in range(int(la)-d,int(la)+d+1):
        for j in range(int(lo)-d,int(lo)+d+1): yield from grid.get((i,j),())
EX=set('DE AT CH IT ES PT FR BE NL DK SE NO PL CZ GR RO RU HU RS FI TR EG CN MM VN BR MX'.split())
eng={}; kor={}; also={}
for pop,en,ko,la,lo in NE:
    c=[p for p in around(la,lo,0) if far((p.lat,p.lon),(la,lo))<18 and p.pop>=pop*.08]
    if not c: continue
    c=max(c,key=lambda p:p.pop/(1+far((p.lat,p.lon),(la,lo))/6))
    if ko and HANGUL.match(ko.replace(' ','')): kor.setdefault(c.id,ko)
    if key(en)!=key(c.name) and key(en) in {key(x) for x in c.alt} and len(en)>2:
        if c.cc in('ES','MX') or c.name in('Köln','Hannover','Frankfurt am Main','Nay Pyi Taw'): eng.setdefault(c.id,en)
        else: also.setdefault(c.id,en)
print('English names:',', '.join(f'{p.name}>{eng[p.id]}' for p in big if p.id in eng)[:1500])
major=[p for p in big if p.pop>=400000]
mg=collections.defaultdict(list)
for p in major: mg[(int(p.lat),int(p.lon))].append(p)
def parent(p):
    # the city that it's a part of
    best=None
    for i in range(int(p.lat)-1,int(p.lat)+2):
        for j in range(int(p.lon)-1,int(p.lon)+2):
            for c in mg.get((i,j),()):
                if c is p or c.cc!=p.cc or c.pop<=p.pop: continue
                d=far((c.lat,c.lon),(p.lat,p.lon)); r=26 if c.pop>5e6 else 17 if c.pop>2e6 else 12 if c.pop>9e5 else 8
                if d<r and c.a1==p.a1 and (best is None or c.pop/(1+d)>best[0]): best=(c.pop/(1+d),c)
    return best[1] if best else None
BORO={'Manhattan','Brooklyn','Queens','The Bronx','Bronx','Staten Island'}
shown=lambda p:'New York' if p.name=='New York City' else eng.get(p.id,p.name)
used=collections.defaultdict(list)
def region(p): return re.sub(r' (Sheng|Shi|Oblast|Province|Region|State)$','',R.get(f'{p.cc}.{p.a1}',''))
for p in sorted(big,key=lambda p:-p.pop):
    c=parent(p) if (p.cc=='US' and p.a1=='NY' and p.name in BORO) else None
    if re.match(r'(Marseille|Lyon) \d',p.name): continue
    n='Bronx' if p.name=='The Bronx' else shown(p); r=region(p)
    if re.match(r'Paris \d+ ',p.name): n=re.sub(r'^Paris \d+ ','',p.name); c=next(q for q in big if q.name=='Paris' and q.cc=='FR'); r=''
    if p.pop<3000 and p.cd not in('PPLC','PPLA','PPLA2'): continue
    m=[x for x in (p.name if n!=p.name else None,also.get(p.id),kor.get(p.id),'NYC' if p.name=='New York City' else None) if x]
    add(p,n,r if key(r)!=key(n) else '',shown(c) if c else '',1 if c else 0,more=m); used[key(n)].append(p)
for p in REST:
    if p.cd=='PPLX' and p.pop>=8000 or p.cl=='A' and p.cd in('ADM2','ADM3','ADM4') and p.pop>=30000 and p.cc in('GB','JP','TW','CN','HK','TH','VN','PH','ID','MY','TR','DE','FR','AU','IN'):
        n=re.sub(r"[- ](ku|Ku|Shi|shi|Qu|qu|District|Subdistrict|Chome)$",'',re.sub(r"^(Bezirk|London Borough of|Royal Borough of|City of|Khet|Quận|Arrondissement de|Kecamatan) ",'',p.name))
        k=key(n)
        if any(q.cc==p.cc and far((q.lat,q.lon),(p.lat,p.lon))<14 for q in used.get(k,())): continue
        c=parent(p)
        if c is None or key(shown(c))==k: 
            if p.cl=='A': continue
        add(p,n,region(p) if key(region(p))!=k else '',shown(c) if c else '',1,more=(p.name,) if p.name!=n else ()); used[k].append(p)
out.sort(key=lambda p:(-p.pop,p.kind))
print(len(out),'places; kinds',collections.Counter(p.kind for p in out))
regs=[''] ; ri={'':0}
def reg(s):
    if s not in ri: ri[s]=len(regs); regs.append(s)
    return ri[s]
cs=sorted({p.cc for p in out}); ci={c:i for i,c in enumerate(cs)}
body=bytearray()
def b24(v): v&=0xffffff; return bytes((v>>16,v>>8&255,v&255))
for p in out:
    n=p.name.encode()[:80]; ks=b'\n'.join(dict.fromkeys(enc(k) for k in p.keys if len(enc(k))<90))[:250]
    size=min(255,max(0,round(math.log10(max(p.pop,1))*32)))
    if p.region and p.city and key(p.region)==key(p.city.split(', ')[-1]): p.region=''
    body+=bytes((len(n),len(ks)))+n+ks+struct.pack('>HH',reg(p.region),reg(p.city))+bytes((ci[p.cc],p.kind,size))+b24(round(p.lat*10000)+0x800000)+b24(round(p.lon*10000)+0x800000)
head=bytearray(b'GSP1')+struct.pack('>IHB',len(out),len(regs),len(cs))
for s in regs: e=s.encode()[:120]; head+=bytes((len(e),))+e
for c in cs: e=C.get(c,c).encode(); head+=c.encode()+bytes((len(e),))+e
data=bytes(head+body); open(A+'places.bin','wb').write(data); print(len(data)//1024,'KB,',len(zlib.compress(data,9))//1024,'packed;',len(regs),'regions')
