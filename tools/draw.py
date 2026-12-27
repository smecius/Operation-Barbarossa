# Draws a picture of the map from tools/work/out/tiles.csv (needs Pillow).
import sys, math
from PIL import Image, ImageDraw, ImageFont
rows=[l.rstrip('\n').split(';') for l in open(sys.argv[1],encoding='utf-8')]
cs=[int(r[0]) for r in rows]; ts=[int(r[1]) for r in rows]
R=14; W=int((max(cs)-min(cs))*1.5*R+3*R); H=int((max(ts)-min(ts))*R*0.866+3*R)
im=Image.new('RGB',(W,H),'white'); d=ImageDraw.Draw(im)
col={'Ocean':(60,100,165),'Coast':(95,160,215),'Grassland':(140,180,100),'Plains':(205,190,120),'Desert':(230,210,150),'Tundra':(190,190,175),'Mountain':(110,100,95)}
def pos(r): return (1.5*R+(int(r[0])-min(cs))*1.5*R, H-1.5*R-(int(r[1])-min(ts))*R*0.866)
def hexa(x,y,s): return [(x+s*math.cos(math.radians(a)),y+s*math.sin(math.radians(a))) for a in range(0,360,60)]
def font(n):
    try: return ImageFont.truetype('DejaVuSans-Bold.ttf',n)
    except OSError: return ImageFont.load_default()
for r in rows:
    x,y=pos(r); c=col.get(r[2],(200,200,200))
    if 'Forest' in r[3]: c=(85,135,80)
    if 'Marsh' in r[3]: c=(105,145,130)
    if 'Hill' in r[3]: c=tuple(int(v*.82) for v in c)
    d.polygon(hexa(x,y,R+.5),fill=c)
    if r[4] and r[2] not in('Ocean','Coast'): d.polygon(hexa(x,y,R-2),outline=(90,90,90) if r[4]=='Germany' else (175,45,45))
if len(rows[0])>7:
    rail={(int(r[0]),int(r[1])):pos(r) for r in rows if r[7]=='Railroad'}
    for (c,t),p in rail.items():
        for dc,dt in ((0,2),(1,1),(1,-1)):
            if (c+dc,t+dt) in rail: d.line([p,rail[(c+dc,t+dt)]],fill=(40,20,20),width=3)
if len(rows[0])>8:
    at={(int(r[0]),int(r[1])):pos(r) for r in rows}
    for r in rows:
        for o in filter(None,r[8].split(',')):
            c,t=map(int,o.split(':')); a,b=pos(r),at[(c,t)]
            mx,my,dx,dy=(a[0]+b[0])/2,(a[1]+b[1])/2,b[0]-a[0],b[1]-a[1]
            d.line([(mx-dy*.3,my+dx*.3),(mx+dy*.3,my-dx*.3)],fill=(20,110,235),width=4)
TYPES={'Barracks':'B','Tank Works':'T','Air Works':'A','Arsenal':'R','Shipyard':'S','Airfield':'F','Oil':'O','Town':'M','Fortress':'X','Bridge':'=','Laboratory':'L','Ammunition':'K','Station':'J'}
hubs={}
for r in rows:
    x,y=pos(r)
    if r[6]:
        own,u=r[6].split(':'); d.ellipse([x-5,y-5,x+5,y+5],fill=(20,20,20) if own=='Germany' else (210,20,20))
for r in rows:
    if not r[5]: continue
    x,y=pos(r); name=r[5]; kind='M'; hub=name
    base=name.rstrip(' 0123456789')
    for k,v in TYPES.items():
        if base.endswith(' '+k): kind=v; hub=base[:-len(k)-1]; break
    if hub==name and name not in ('Berlin','Moscow'):
        d.ellipse([x-6,y-6,x+6,y+6],fill=(245,190,40),outline='black',width=2)
        d.text((x,y+13),name,fill=(60,40,0),font=font(11),anchor='mm',stroke_width=2,stroke_fill='white'); continue
    fill=(150,110,60) if kind=='=' else (125,60,170) if kind=='J' else (60,60,60) if r[4]=='Germany' else (170,30,30)
    d.rectangle([x-9,y-9,x+9,y+9],fill=fill,outline='white',width=2); d.text((x,y),kind,fill='white',font=font(13),anchor='mm')
    if kind not in ('=','J'): hubs.setdefault(hub,[]).append((x,y))
for h,p in hubs.items():
    if len(p)<2: continue
    x=sum(a for a,_ in p)/len(p); y=min(b for _,b in p)-19
    d.text((x,y),h,fill='black',font=font(17),anchor='mm',stroke_width=3,stroke_fill='white')
items=['B barracks','T tanks','A aircraft','R arsenal','S shipyard','F airfield','O oil','M town','X fortress','L lab','K ammo','J station','= bridge','yellow dot: small town','blue line: small river']
lines=['']
for t in items:
    n=(lines[-1]+'  '+t).strip()
    if d.textlength(n,font=font(15))>W-40 and lines[-1]: lines.append(t)
    else: lines[-1]=n
top=H-14-20*len(lines)
d.rectangle([8,top,28+max(d.textlength(l,font=font(15)) for l in lines),H-8],fill='white',outline='black')
for i,l in enumerate(lines): d.text((18,top+13+20*i),l,fill='black',font=font(15),anchor='lm')
im.save(sys.argv[2])
