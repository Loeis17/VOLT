import sys
# --- shared fine-line icons
def I(d,s=24,w=1.4,c="currentColor",f="none"): return f'<svg width="{s}" height="{s}" viewBox="0 0 24 24" fill="{f}" stroke="{c}" stroke-width="{w}" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block; flex: none"><path d="{d}"></path></svg>'
WA="M4 20l1.300-4A8 8 0 1 1 8.300 19zM9.200 9c0 3.300 2.500 5.800 5.800 5.800l.500-1.800-1.900-.900-1 1c-.900-.400-1.600-1.100-2-2l1-1-.900-1.900z"
DC="M5 14v-2a7 7 0 0 1 14 0v2M5 13.500h2.500V19H5zM16.500 13.500H19V19h-2.500z"
MP="M12 21c4.500-5 7-8.300 7-11.500a7 7 0 0 0-14 0C5 12.700 7.500 16 12 21zM12 7a2.500 2.500 0 1 0 0 5 2.500 2.500 0 0 0 0-5"
TL="M5 4h4l2 5-2.500 1.500a11 11 0 0 0 5 5L15 13l5 2v4a1.500 1.500 0 0 1-1.500 1.500C10.500 20.500 3.500 13.500 3.500 5.500A1.500 1.500 0 0 1 5 4z"
HM="M4.500 10.500L12 4l7.500 6.500V20h-15z"; BL="M6 16.500V11a6 6 0 0 1 12 0v5.500l1.500 1.500h-15zM10 21h4"; ST="M4 8h9M17 8h3M4 16h3M11 16h9M15 6v4M9 14v4"
PV="M18 6v12L9 12zM6.500 6v12"; NX="M6 6v12l9-6zM17.500 6v12"; PA="M9 6v12M15 6v12"
APPS=[("WhatsApp",WA),("Discord",DC),("Maps",MP),("Telepon",TL)]
# slim earbuds, drawn as outlines: right one lit
def buds(w,on,off,sw=1.3,fill="none"):
    b='<path d="M10.200 2.600c-4 0-7 2.900-7 6.700 0 2.700 1.300 4.700 3.500 5.800l.700 13.200a1.900 1.900 0 0 0 3.800 0l.500-12.700c3.300-.700 5.600-3.200 5.600-6.500 0-3.700-3-6.500-7.100-6.500z"></path><path d="M16.300 5.200l3-.700c1.500 1 2.200 2.500 2.200 4.300s-.700 3.300-2.200 4.200l-2.700-.500"></path><path d="M9 18.500v3.600"></path>'
    return f'<svg width="{w}" height="{w*32/52:.0f}" viewBox="0 0 52 32" fill="none" stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round" role="img" aria-label="TWS kanan aktif" style="display: block"><g transform="translate(23 0) scale(-1 1)" stroke="{off}">{b}</g><g transform="translate(29 0)" stroke="{on}" fill="{fill}">{b}</g></svg>'
B='font: inherit; color: inherit; background: transparent; border: 0; padding: 0; cursor: pointer'
def btn(label,inner,st): return f'<button type="button" aria-label="{label}" style="{B}; display: flex; align-items: center; justify-content: center; {st}">{inner}</button>'
def nav(st,on,off,mark):
    return f'<nav style="{st}; display: grid; grid-template-columns: repeat(3, minmax(0, 1fr))">'+"".join(btn(n,I(d,25)+(mark if i==0 else ""),f"color: {on if i==0 else off}; position: relative; height: 100%") for i,(n,d) in enumerate((("Beranda",HM),("Notifikasi",BL),("Setelan",ST))))+'</nav>'
def arc(sz,p,c,tr,w):
    r=50; return f'<svg width="{sz}" height="{sz}" viewBox="0 0 116 116" fill="none" stroke-width="{w}" stroke-linecap="round" aria-hidden="true" style="position: absolute; inset: 0"><path d="M22.600 93.400A50 50 0 1 1 93.400 93.400" stroke="{tr}"></path><path d="M22.600 93.400A50 50 0 1 1 93.400 93.400" stroke="{c}" pathLength="100" stroke-dasharray="{p} 200"></path></svg>'
ART="{{ART}}"
# ================= A: black, hairlines, one cool accent
L="#23272C"; M="#9198A1"; AC="#A9C7DB"
P=f"border: 1px solid {L}; border-radius: 16px; background: #0B0D0F; box-sizing: border-box"
A=f'''<div style="width: 390px; height: 844px; box-sizing: border-box; padding: 20px 20px 10px; background: #050607; color: #ECEEF0; font-family: 'Hanken Grotesk', 'Segoe UI', sans-serif; font-size: 16px; line-height: 1.25; display: flex; flex-direction: column; overflow: hidden">
<div style="flex: 0 0 164px; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px">
<section style="{P}; padding: 18px; display: flex; flex-direction: column; justify-content: space-between"><div style="font-size: 16px; color: {M}">Min, 27 Des</div><div style="font-size: 54px; font-weight: 300; line-height: 0.9; letter-spacing: -0.02em">11.28</div></section>
<section style="{P}; padding: 18px; display: flex; flex-direction: column; justify-content: space-between"><div style="display: flex; justify-content: space-between; align-items: flex-start"><div style="font-size: 16px; color: {M}">Kanan aktif</div>{buds(42,"#ECEEF0","#5A626B")}</div><div><div style="font-size: 32px; font-weight: 300; line-height: 1">80%</div><div style="height: 2px; background: {L}; margin-top: 12px"><div style="width: 80%; height: 2px; background: {AC}"></div></div></div></section>
</div>
<div style="flex: 0 0 66px; display: flex; align-items: center; justify-content: space-between"><span style="font-size: 18px">Mode Mengemudi</span><button type="button" role="switch" aria-checked="true" aria-label="Mode Mengemudi" style="{B}; width: 48px; height: 28px; box-sizing: border-box; border: 1px solid {AC}; border-radius: 14px; padding: 4px; display: flex; justify-content: flex-end"><span style="width: 18px; height: 18px; border-radius: 9px; background: {AC}"></span></button></div>
<section style="flex: 1 1 auto; {P}; display: flex; flex-direction: column; padding: 0 18px 8px">
<div style="flex: 0 0 52px; display: flex; gap: 26px; border-bottom: 1px solid {L}; margin: 0 -18px; padding: 0 18px"><button type="button" aria-pressed="true" style="{B}; font-size: 16px; border-bottom: 1px solid #ECEEF0; margin-bottom: -1px">YT Music</button><button type="button" style="{B}; font-size: 16px; color: {M}">Spotify</button><button type="button" style="{B}; font-size: 16px; color: {M}">Chat</button></div>
<div style="flex: 1 1 auto; display: flex; align-items: center; gap: 18px"><img src="{ART}" alt="Sampul album" style="width: 132px; height: 132px; border-radius: 8px; object-fit: cover; flex: none"><div><div style="font-size: 25px; font-weight: 500; line-height: 1.15">Jalan Pulang</div><div style="color: {M}; margin-top: 6px">Lagu contoh 1</div></div></div>
<div style="height: 2px; background: {L}"><div style="width: 38%; height: 2px; background: #ECEEF0"></div></div>
<div style="display: flex; justify-content: space-between; font-size: 14px; color: {M}; margin-top: 8px"><span>1.32</span><span>4.03</span></div>
<div style="flex: 0 0 72px; display: flex; align-items: center; justify-content: space-between; padding: 0 22px">{btn("Lagu sebelumnya",I(PV,30,1.3),"width: 60px; height: 60px")}{btn("Jeda",I(PA,34,1.6),"width: 60px; height: 60px")}{btn("Lagu berikutnya",I(NX,30,1.3),"width: 60px; height: 60px")}</div>
</section>
<div style="flex: 0 0 106px; display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); align-items: center">{"".join(btn("Buka "+n,I(d,27,1.3)+f'<span style="font-size: 14px; color: {M}">{n}</span>',"flex-direction: column; gap: 9px; height: 80px") for n,d in APPS)}</div>
{nav(f"flex: 0 0 60px; border-top: 1px solid {L}","#ECEEF0","#737B84",f'<span style="position: absolute; top: -1px; left: 50%; width: 28px; margin-left: -14px; height: 1px; background: #ECEEF0"></span>')}
</div>'''
# ================= B: the cover lights the whole screen
G="background: rgba(20, 17, 20, 0.52); border: 1px solid rgba(255, 255, 255, 0.11); border-radius: 22px; box-sizing: border-box"
m="#C9C1C2"
Bm=f'''<div style="width: 390px; height: 844px; box-sizing: border-box; padding: 16px 16px 8px; background: #0B090B; color: #FFFFFF; font-family: 'Plus Jakarta Sans', 'Segoe UI', sans-serif; font-size: 16px; line-height: 1.25; display: flex; flex-direction: column; gap: 12px; overflow: hidden; position: relative">
<img src="{ART}" alt="" style="position: absolute; left: -200px; top: -120px; width: 1000px; height: 1000px; object-fit: cover; filter: blur(46px) saturate(1.25) brightness(1.25)">
<div style="position: absolute; inset: 0; background: linear-gradient(180deg, rgba(8, 6, 8, 0.35) 0%, rgba(8, 6, 8, 0.2) 45%, rgba(8, 6, 8, 0.72) 100%)"></div>
<div style="flex: 0 0 150px; position: relative; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px">
<section style="{G}; padding: 18px; display: flex; flex-direction: column; justify-content: flex-end; gap: 6px"><div style="font-size: 50px; font-weight: 300; line-height: 1; letter-spacing: -0.03em">11.28</div><div style="color: {m}">Min, 27 Des</div></section>
<section style="{G}; padding: 18px; display: flex; flex-direction: column; justify-content: space-between"><div style="display: flex; align-items: center; justify-content: space-between">{buds(58,"#FFFFFF","rgba(255, 255, 255, 0.34)",1.3,"rgba(255, 255, 255, 0.16)")}<span style="font-size: 22px; font-weight: 400">80%</span></div><div><div style="font-weight: 500">Kanan aktif</div><div style="font-size: 14px; color: {m}; margin-top: 2px">Soundtech S18</div></div></section>
</div>
<section style="flex: 1 1 auto; position: relative; border-radius: 22px; overflow: hidden; border: 1px solid rgba(255, 255, 255, 0.11); display: flex; flex-direction: column; justify-content: space-between">
<img src="{ART}" alt="Sampul album" style="position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; object-position: 58% 50%">
<div style="position: absolute; inset: 0; background: linear-gradient(180deg, rgba(8, 6, 8, 0.45) 0%, rgba(8, 6, 8, 0) 24%, rgba(8, 6, 8, 0) 42%, rgba(8, 6, 8, 0.88) 82%)"></div>
<div style="position: relative; display: flex; gap: 22px; padding: 6px 20px 0"><button type="button" aria-pressed="true" style="{B}; height: 48px; font-size: 16px; font-weight: 600">YT Music</button><button type="button" style="{B}; height: 48px; font-size: 16px; color: #D6CFD0">Spotify</button><button type="button" style="{B}; height: 48px; font-size: 16px; color: #D6CFD0">Chat</button></div>
<div style="position: relative; padding: 0 20px 10px"><div style="font-size: 30px; font-weight: 500; line-height: 1.1; letter-spacing: -0.02em">Jalan Pulang</div><div style="color: #D6CFD0; margin-top: 5px">Lagu contoh 1</div>
<div style="height: 2px; background: rgba(255, 255, 255, 0.26); margin-top: 18px"><div style="width: 38%; height: 2px; background: #FFFFFF"></div></div>
<div style="height: 70px; display: flex; align-items: center; justify-content: space-between; padding: 0 26px">{btn("Lagu sebelumnya",I(PV,30,1.2,f="currentColor"),"width: 60px; height: 60px")}{btn("Jeda",I(PA,36,2.2),"width: 60px; height: 60px")}{btn("Lagu berikutnya",I(NX,30,1.2,f="currentColor"),"width: 60px; height: 60px")}</div></div>
</section>
<div style="flex: 0 0 58px; position: relative; {G}; padding: 0 18px; display: flex; align-items: center; justify-content: space-between"><span style="font-size: 17px; font-weight: 500">Mode Mengemudi</span><button type="button" role="switch" aria-checked="true" aria-label="Mode Mengemudi" style="{B}; width: 48px; height: 28px; box-sizing: border-box; background: #FFFFFF; border-radius: 14px; padding: 3px; display: flex; justify-content: flex-end"><span style="width: 22px; height: 22px; border-radius: 11px; background: #1A1518"></span></button></div>
<div style="flex: 0 0 92px; position: relative; {G}; display: grid; grid-template-columns: repeat(4, minmax(0, 1fr))">{"".join(btn("Buka "+n,I(d,27,1.4)+f'<span style="font-size: 14px; color: #E3DDDE">{n}</span>',"flex-direction: column; gap: 8px; height: 90px") for n,d in APPS)}</div>
{nav("flex: 0 0 52px; position: relative","#FFFFFF","#A9A0A2",'<span style="position: absolute; bottom: 4px; left: 50%; width: 4px; height: 4px; margin-left: -2px; border-radius: 2px; background: #FFFFFF"></span>')}
</div>'''
# ================= C: instrument panel, one ruled grid
R="#34373A"; q="#A2A5A6"; O="#E4572E"
ticks="".join(f'<span style="flex: 1 1 0; height: {14 if i%5==0 else 9}px; background: {"#ECEBE6" if i<16 else "#44484B"}; max-width: 2px"></span>' for i in range(21))
C=f'''<div style="width: 390px; height: 844px; box-sizing: border-box; background: #141617; color: #ECEBE6; font-family: 'Barlow', 'Segoe UI', sans-serif; font-size: 17px; line-height: 1.2; display: flex; flex-direction: column; overflow: hidden">
<div style="flex: 0 0 176px; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); border-bottom: 1px solid {R}">
<section style="padding: 20px; box-sizing: border-box; border-right: 1px solid {R}; display: flex; flex-direction: column; justify-content: space-between"><div style="color: {q}">Min, 27 Des</div><div style="font-family: 'Barlow Condensed', 'Arial Narrow', sans-serif; font-size: 86px; font-weight: 400; line-height: 0.78">11.28</div></section>
<section style="padding: 20px; box-sizing: border-box; display: flex; flex-direction: column; justify-content: space-between"><div style="display: flex; justify-content: space-between"><span style="color: {q}">Kanan aktif</span>{buds(48,"#ECEBE6","#5A5F62")}</div><div><div style="font-family: 'Barlow Condensed', 'Arial Narrow', sans-serif; font-size: 48px; line-height: 0.8">80<span style="font-size: 25px; color: {q}"> %</span></div><div aria-hidden="true" style="display: flex; justify-content: space-between; align-items: flex-end; margin-top: 14px">{ticks}</div></div></section>
</div>
<button type="button" role="switch" aria-checked="true" style="{B}; flex: 0 0 58px; border-bottom: 1px solid {R}; padding: 0 20px; display: flex; align-items: center; justify-content: space-between; font-size: 19px; font-weight: 500"><span>Mode Mengemudi</span><span style="display: flex; align-items: center; gap: 10px; font-weight: 400">Aktif<span style="width: 9px; height: 9px; border-radius: 5px; background: {O}"></span></span></button>
<div style="flex: 0 0 50px; display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); border-bottom: 1px solid {R}; font-size: 17px"><button type="button" aria-pressed="true" style="{B}; border-bottom: 2px solid {O}; font-weight: 500">YT Music</button><button type="button" style="{B}; color: {q}; border-left: 1px solid {R}">Spotify</button><button type="button" style="{B}; color: {q}; border-left: 1px solid {R}">Chat</button></div>
<section style="flex: 1 1 auto; min-height: 0; display: flex; flex-direction: column">
<div style="flex: 1 1 auto; min-height: 0; position: relative"><img src="{ART}" alt="Sampul album" style="position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; object-position: 50% 58%; filter: grayscale(1) contrast(1.15) brightness(1.15)"><div style="position: absolute; inset: 0; background: linear-gradient(180deg, rgba(20, 22, 23, 0) 30%, rgba(20, 22, 23, 0.9) 100%)"></div>
<div style="position: absolute; left: 20px; right: 20px; bottom: 16px; display: flex; justify-content: space-between; align-items: flex-end"><div><div style="font-family: 'Barlow Condensed', 'Arial Narrow', sans-serif; font-size: 42px; font-weight: 500; line-height: 0.95">Jalan Pulang</div><div style="margin-top: 6px; color: #D0D1CE">Lagu contoh 1</div></div><div style="font-size: 16px; color: #D0D1CE">1.32 / 4.03</div></div></div>
<div style="height: 2px; background: {R}"><div style="width: 38%; height: 2px; background: {O}"></div></div>
<div style="flex: 0 0 74px; display: grid; grid-template-columns: 1fr 1.300fr 1fr; border-bottom: 1px solid {R}">{btn("Lagu sebelumnya",I(PV,28,1.3,f="currentColor"),"")}{btn("Jeda",I(PA,34,2),f"border-left: 1px solid {R}; border-right: 1px solid {R}")}{btn("Lagu berikutnya",I(NX,28,1.3,f="currentColor"),"")}</div>
</section>
<div style="flex: 0 0 96px; display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); border-bottom: 1px solid {R}">{"".join(btn("Buka "+n,I(d,27,1.4)+f'<span style="font-size: 15px; color: #D0D1CE">{n}</span>',"flex-direction: column; gap: 8px"+(f"; border-left: 1px solid {R}" if i else "")) for i,(n,d) in enumerate(APPS))}</div>
{nav("flex: 0 0 64px","#ECEBE6","#7D8284","")}
</div>'''
S={"GayaA":("Gaya A: hitam, garis tipis",A,"Hanken+Grotesk:wght@300;400;500"),"GayaB":("Gaya B: suasana sampul album",Bm,"Plus+Jakarta+Sans:wght@300;400;500;600"),"GayaC":("Gaya C: panel instrumen",C,"Barlow:wght@400;500&family=Barlow+Condensed:wght@400;500")}
def page(n,url,local=False):
    t,h,f=S[n]; h=h.replace("{{ART}}",url); fl=f'<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family={f}&display=swap">'
    if local: return f'<!doctype html><meta charset="utf-8">{fl}<style>body{{margin:0}}</style>{h}'
    return f'''<!doctype html>
<html lang="id">
<head>
<meta charset="utf-8">
<title>{t}</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
{fl}
<style>
body{{margin:0}}
</style>
</helmet>
{h}
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{{"$preview":{{"width":390,"height":844}}}}'>
class Component extends DCLogic {{
  renderVals() {{ return {{}}; }}
}}
</script>
</body>
</html>
'''
if __name__=="__main__":
    for n in S: open(n+".html","w").write(page(n,"art.jpg",True))
