import re,mk
from mk import B,btn,I,PV,NX,PA,ST,TL,buds
g=lambda n:re.search(r'<path d="([^"]+)"',open(f"/home/user/g/si/package/icons/{n}.svg").read()).group(1)
def app(name,bg,d,s=30,stroke=False):
    ic=f'<svg width="{s}" height="{s}" viewBox="0 0 24 24" aria-hidden="true" fill="#FFFFFF"><path d="{d}"></path></svg>' if not stroke else f'<svg width="{s}" height="{s}" viewBox="0 0 24 24" aria-hidden="true" fill="#FFFFFF" stroke="#FFFFFF" stroke-width="1" stroke-linejoin="round"><path d="{d}"></path></svg>'
    return f'<button type="button" aria-label="Buka {name}" style="{B}; display: flex; flex-direction: column; align-items: center; gap: 8px; font-size: 14px"><span style="width: 60px; height: 60px; border-radius: 20px; background: {bg}; display: flex; align-items: center; justify-content: center">{ic}</span>{name}</button>'
W="background: rgba(11, 18, 30, 0.86); border-radius: 30px; box-sizing: border-box"
S="#B4BCC9"
D=f'''<div style="width: 390px; height: 844px; box-sizing: border-box; padding: 26px 22px 26px; background: #06070A; color: #FFFFFF; font-family: Inter, 'Segoe UI', sans-serif; font-size: 16px; line-height: 1.25; display: flex; flex-direction: column; overflow: hidden; position: relative">
<img src="WALL" alt="" style="position: absolute; left: 0; top: 0; width: 390px; height: 844px; object-fit: cover">
<div style="flex: 0 0 172px; position: relative; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 18px">
<section style="{W}; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 8px"><div style="font-size: 17px; font-weight: 500">Min, 27 Des</div><div style="font-size: 44px; font-weight: 600; line-height: 1; letter-spacing: -0.03em">11.28</div></section>
<section style="{W}; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 8px"><div style="position: relative; width: 96px; height: 92px">{mk.arc(96,80,"#5BC27A","rgba(255, 255, 255, 0.16)",8)}<div style="position: absolute; left: 25px; top: 27px">{buds(46,"#FFFFFF","#525C6E",1.2,"#FFFFFF").replace(chr(34)+"#525C6E"+chr(34),chr(34)+"#525C6E"+chr(34)+" fill="+chr(34)+"#525C6E"+chr(34))}</div><div style="position: absolute; left: 0; right: 0; bottom: 0; text-align: center; font-size: 16px; font-weight: 600; line-height: 1">80</div></div><div style="font-size: 15px; font-weight: 500">Kanan aktif</div></section>
</div>
<div style="flex: 1 1 auto"></div>
<section style="flex: 0 0 218px; position: relative; {W}; padding: 18px 20px 8px; display: flex; flex-direction: column; justify-content: space-between">
<div style="display: flex; align-items: center; gap: 16px"><img src="COVER" alt="Sampul album" style="width: 84px; height: 84px; border-radius: 14px; object-fit: cover; flex: none"><div style="flex: 1 1 auto; min-width: 0"><div style="font-size: 21px; font-weight: 600; letter-spacing: -0.02em">Jalan Pulang</div><div style="color: {S}; margin-top: 4px">Lagu contoh 1</div></div><span role="img" aria-label="YT Music" style="align-self: flex-start"><svg width="24" height="24" viewBox="0 0 24 24" fill="#FF3B3B" aria-hidden="true"><path d="{g("youtubemusic")}"></path></svg></span></div>
<div style="height: 3px; border-radius: 2px; background: rgba(255, 255, 255, 0.2)"><div style="width: 38%; height: 3px; border-radius: 2px; background: #FFFFFF"></div></div>
<div style="height: 62px; display: flex; align-items: center; justify-content: space-between; padding: 0 34px">{btn("Lagu sebelumnya",I(PV,30,1.2,f="currentColor"),"width: 60px; height: 60px")}{btn("Jeda",I(PA,34,3.2),"width: 60px; height: 60px")}{btn("Lagu berikutnya",I(NX,30,1.2,f="currentColor"),"width: 60px; height: 60px")}</div>
</section>
<div role="img" aria-label="Kartu 1 dari 3: YT Music, Spotify, Chat" style="flex: 0 0 30px; position: relative; display: flex; align-items: center; justify-content: center; gap: 8px"><span style="width: 18px; height: 6px; border-radius: 3px; background: #FFFFFF"></span><span style="width: 6px; height: 6px; border-radius: 3px; background: rgba(255, 255, 255, 0.4)"></span><span style="width: 6px; height: 6px; border-radius: 3px; background: rgba(255, 255, 255, 0.4)"></span></div>
<div style="flex: 0 0 56px; position: relative; display: grid; grid-template-columns: minmax(0, 1fr) 56px; gap: 12px"><button type="button" role="switch" aria-checked="true" style="{B}; {W}; border-radius: 28px; background: rgba(11, 18, 30, 0.86); padding: 0 20px; display: flex; align-items: center; justify-content: space-between; font-weight: 600"><span>Mode Mengemudi</span><span style="color: #7FD69A; font-weight: 500">Aktif</span></button>{btn("Setelan",I(ST,24,1.7),"border-radius: 28px; background: rgba(11, 18, 30, 0.86)")}</div>
<div style="flex: 0 0 auto; margin-top: 24px; position: relative; display: grid; grid-template-columns: repeat(4, minmax(0, 1fr))">{app("WhatsApp","#1FAF55",g("whatsapp"),33)}{app("Discord","#5865F2",g("discord"),33)}{app("Maps","#2F7DE1",g("googlemaps"),30)}{app("Telepon","#2FA84F",TL,28,True)}</div>
</div>'''
mk.S.clear(); mk.S["GayaD"]=("Gaya D: menyatu dengan Samsung",D,"Inter:wght@400;500;600")
def page(w,c,local=False): return mk.page("GayaD","",local).replace("WALL",w).replace("COVER",c)
if __name__=="__main__": open("GayaD.html","w").write(page("wall.jpg","cover.jpg",True))
