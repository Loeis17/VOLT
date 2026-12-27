import random,math
from PIL import Image,ImageDraw,ImageFilter,ImageChops
W,H=780,1688; vx,vy=430,905; random.seed(4)
stops=[(0,(9,16,32)),(.25,(17,34,62)),(.42,(52,72,104)),(.5,(150,112,98)),(.536,(206,142,96)),(.54,(16,17,22)),(.7,(9,10,14)),(1,(5,6,9))]
im=Image.new("RGB",(1,H))
for y in range(H):
    t=y/H
    for (a,c),(b,d) in zip(stops,stops[1:]):
        if a<=t<=b: k=(t-a)/(b-a); im.putpixel((0,y),tuple(int(c[i]+(d[i]-c[i])*k) for i in range(3))); break
im=im.resize((W,H))
# soft cloud bands
n=Image.effect_noise((26,60),90).resize((W,H),Image.BICUBIC).filter(ImageFilter.GaussianBlur(22))
m=Image.new("L",(1,H)); [m.putpixel((0,y),int(max(0,1-abs(y/H-.36)/.2)*70)) for y in range(H)]
im=Image.composite(ImageChops.screen(im,Image.merge("RGB",[n.point(lambda v:int(v*.75)),n.point(lambda v:int(v*.62)),n.point(lambda v:int(v*.66))])),im,m.resize((W,H)))
# hills
for base,amp,col,seed in ((vy-34,30,(46,48,62),1),(vy-10,16,(24,26,35),7)):
    random.seed(seed); ph=[random.uniform(0,6) for _ in range(5)]
    l=Image.new("L",(W,H)); ImageDraw.Draw(l).polygon([(0,H)]+[(x,base-amp*sum(math.sin(x/(150/(i+1))+p)/(i+1.4) for i,p in enumerate(ph))) for x in range(0,W+6,6)]+[(W,H)],fill=255)
    im=Image.composite(Image.new("RGB",(W,H),col),im,l.filter(ImageFilter.GaussianBlur(1.6)))
g=Image.new("L",(1,H)); [g.putpixel((0,y),int(255*min(1,max(0,(y-vy)/40)))) for y in range(H)]
im=Image.composite(Image.new("RGB",(W,H),(8,9,13)),im,g.resize((W,H)))
def add(l,b):
    global im; im=ImageChops.add(im,l.filter(ImageFilter.GaussianBlur(b)) if b else l)
for b,cnt,r in ((8,26,(4,11)),(2.4,70,(1.2,3.4))):
    l=Image.new("RGB",(W,H)); d=ImageDraw.Draw(l)
    for _ in range(cnt):
        x=random.uniform(-10,W+10); y=vy+random.gauss(2,9); q=random.uniform(*r); k=random.uniform(.4,1); c=random.choice([(230,150,80),(255,200,130),(200,90,60),(150,165,200)])
        d.ellipse((x-q,y-q,x+q,y+q),fill=tuple(int(v*k) for v in c))
    add(l,b)
def trail(x0,col,w,k,l):
    d=ImageDraw.Draw(l); p=[]
    for i in range(90):
        s=(1-i/89)**2.6; p.append((vx+(x0-vx)*s+60*math.sin((1-s)*3)*s*(1-s)*3,vy+(H+60-vy)*s))
    for a,b in zip(p,p[1:]):
        s=(a[1]-vy)/(H-vy); d.line([a,b],fill=tuple(int(v*k*(.4+.6*min(1,s*2))) for v in col),width=max(1,int(w*(.15+s))))
for b,wm,km in ((24,5,.45),(5,2,.6),(0,.6,.9)):
    l=Image.new("RGB",(W,H)); random.seed(9)
    for _ in range(8): trail(random.uniform(-900,60),(214,52,34),7*wm*random.uniform(.4,1),km*random.uniform(.4,1),l)
    for _ in range(7): trail(random.uniform(700,1700),(250,224,190),6*wm*random.uniform(.4,1),km*random.uniform(.4,1),l)
    add(l,b)
im=ImageChops.add(im,Image.effect_noise((W,H),6).convert("RGB"),scale=1,offset=-128)
im.save("wall.jpg",quality=88)
a=Image.open("art.jpg").crop((120,200,620,700)).convert("HSV"); h,s,v=a.split(); a=Image.merge("HSV",(h.point(lambda x:(x+138)%256),s.point(lambda x:int(x*.8)),v.point(lambda x:min(255,int(x*1.35))))).convert("RGB").rotate(180).resize((400,400)); a.save("cover.jpg",quality=90)
