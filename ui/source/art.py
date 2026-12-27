import random,math
from PIL import Image,ImageDraw,ImageFilter,ImageChops
random.seed(11); N=900
def grad():
    im=Image.new("RGB",(1,N))
    for y in range(N):
        t=y/N; h=max(0,1-abs(t-.46)/.30)**2
        im.putpixel((0,y),(int(8+70*h),int(11+40*h),int(20+44*h)))
    return im.resize((N,N))
im=grad(); vx,vy=560,430
def add(layer,blur):
    global im
    im=ImageChops.add(im,layer.filter(ImageFilter.GaussianBlur(blur)) if blur else layer)
# distant city bokeh
for blur,n,r in ((14,34,(10,26)),(5,60,(3,8))):
    l=Image.new("RGB",(N,N)); d=ImageDraw.Draw(l)
    for _ in range(n):
        x=random.gauss(vx,260); y=vy-abs(random.gauss(8,46)); q=random.uniform(*r)
        c=random.choice([(150,92,44),(170,120,70),(120,46,34),(90,100,120)]); k=random.uniform(.35,.9)
        d.ellipse((x-q,y-q,x+q,y+q),fill=tuple(int(v*k) for v in c))
    add(l,blur)
# light trails to the vanishing point
def trail(x0,col,w,k,l):
    d=ImageDraw.Draw(l); pts=[]
    for i in range(80):
        t=i/79; s=(1-t)**2.6
        pts.append((vx+(x0-vx)*s+38*math.sin(t*2.6)*(1-s)*s*4, vy+(N+40-vy)*s))
    for a,b in zip(pts,pts[1:]):
        s=(a[1]-vy)/(N-vy); d.line([a,b],fill=tuple(int(v*k*(.35+.65*min(1,s*1.6))) for v in col),width=max(1,int(w*(.15+s))))
for blur,wm,km in ((26,5,.55),(6,2,.7),(0,.6,1)):
    l=Image.new("RGB",(N,N)); random.seed(5)
    for _ in range(9): trail(random.uniform(-520,300),(226,58,34),7*wm*random.uniform(.4,1),km*random.uniform(.4,1),l)
    for _ in range(8): trail(random.uniform(720,1500),(250,222,184),6*wm*random.uniform(.4,1),km*random.uniform(.4,1),l)
    add(l,blur)
im=im.filter(ImageFilter.GaussianBlur(1.1))
n=Image.effect_noise((N,N),7).convert("RGB"); im=ImageChops.add(im,n,scale=1,offset=-128)
im.save("art.jpg",quality=88)
