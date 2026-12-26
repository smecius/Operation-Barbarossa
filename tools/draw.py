import sys,math,csv
from PIL import Image,ImageDraw,ImageFont
rows=[l.rstrip('\n').split(';') for l in open(sys.argv[1],encoding='utf-8')]
cs=[int(r[0]) for r in rows]; ts=[int(r[1]) for r in rows]
R=18; W=int((max(cs)-min(cs))*1.5*R+3*R); H=int((max(ts)-min(ts))*R*0.866+3*R)
im=Image.new('RGB',(W,H),'white'); d=ImageDraw.Draw(im)
col={'Ocean':(70,110,170),'Coast':(120,165,205),'Grassland':(140,180,100),'Plains':(205,190,120),'Desert':(230,210,150),'Tundra':(190,190,175),'Mountain':(110,100,95)}
pos=lambda r:(1.5*R+(int(r[0])-min(cs))*1.5*R, H-1.5*R-(int(r[1])-min(ts))*R*0.866)
def hexa(x,y,s): return [(x+s*math.cos(math.radians(a)),y+s*math.sin(math.radians(a))) for a in range(0,360,60)]
for r in rows:
    x,y=pos(r); c=col.get(r[2],(200,200,200))
    if 'Forest' in r[3]: c=(75,125,70)
    if 'Marsh' in r[3]: c=(105,145,130)
    if 'Hill' in r[3]: c=tuple(int(v*.82) for v in c)
    d.polygon(hexa(x,y,R),fill=c)
    if r[4] and r[2] not in('Ocean','Coast'): d.polygon(hexa(x,y,R-3),outline=(70,70,70) if r[4]=='Germany' else (190,30,30),width=2)
f=ImageFont.truetype('DejaVuSans-Bold.ttf',15)
for r in rows:
    x,y=pos(r)
    if r[6]:
        own,u=r[6].split(':'); d.ellipse([x-8,y-8,x+8,y+8],fill=(40,40,40) if own=='Germany' else (200,30,30))
        d.text((x,y),{'Panzer':'P','Tank':'T','Infantry':'I','Great War Infantry':'i','Artillery':'A','Anti-Tank Gun':'X','Anti-Aircraft Gun':'Y','Destroyer':'D'}.get(u,'?'),fill='white',font=f,anchor='mm')
for r in rows:
    if r[5]:
        x,y=pos(r); d.rectangle([x-6,y-6,x+6,y+6],fill='white',outline='black'); d.text((x,y-17),r[5],fill='black',font=f,anchor='mm',stroke_width=3,stroke_fill='white')
im.save(sys.argv[2])
