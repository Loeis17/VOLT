import json,mke,mkapp
from mke import F,I,b,B,C,PV,NX,mode,MOON,SUN,SPK
MO=open("/home/user/g/motion.js").read().strip()
SONGS=[[("Jalan Pulang","Lagu contoh 1","rocket","4.03"),("Kopi Pagi","Lagu contoh 2","coffee","3.20"),("Kucing Oren","Lagu contoh 3","cat","2.48")],
       [("Lampu Kota","Lagu contoh 4","hubble","3.41"),("Tidur Siang","Lagu contoh 5","cat","3.05"),("Pahit Manis","Lagu contoh 6","coffee","3.36")]]
SH="linear-gradient(180deg, rgba(0, 0, 0, 0.7) 0%, rgba(0, 0, 0, 0.62) 13%, rgba(0, 0, 0, 0.1) 26%, rgba(0, 0, 0, 0.12) 34%, rgba(0, 0, 0, 0.62) 49%, rgba(0, 0, 0, 0.8) 66%, rgba(0, 0, 0, 0.9) 100%)"
FULL="position: absolute; left: 0; top: 0; width: 100%; height: 100%"
def player(k,name):
    ly="".join(f'<div data-song="{i}" style="{FULL}; overflow: hidden; border-radius: 20px; visibility: {"visible" if i==0 else "hidden"}"><img data-img="1" src="IMG[{a}]" alt="" draggable="false" style="{FULL}; object-fit: cover"><img data-blur="1" src="IMG[{a}-b]" alt="" draggable="false" style="{FULL}; object-fit: cover; opacity: 0"><div style="{FULL}; background: {SH}"></div><div data-dim="1" style="{FULL}; background: #000000; opacity: 0"></div></div>' for i,(t,r,a,e) in enumerate(SONGS[k]))
    tx="".join(f'<div data-text="{i}" style="position: absolute; left: 0; right: 0; top: 0; visibility: {"visible" if i==0 else "hidden"}"><div style="font-size: 26px; font-weight: 600; letter-spacing: -0.01em; white-space: nowrap">{t}</div><div style="color: #EDEDEF; font-size: 16px; margin-top: 3px">{r}</div><div style="position: absolute; right: 0; top: 80px; font-size: 13px; color: #EDEDEF">{e}</div></div>' for i,(t,r,a,e) in enumerate(SONGS[k]))
    return f'''<section data-page="{k}" aria-label="{name}" style="{FULL}; overflow: hidden; color: #FFFFFF; background: #000000">
<div data-deck="1" style="{FULL}">{ly}<div data-ring="1" style="position: absolute; z-index: 3; box-sizing: border-box; border: 2px solid #FFFFFF; border-radius: 50%; opacity: 0"></div></div>
<div data-body="1" style="{FULL}; z-index: 4; box-sizing: border-box; padding: 0 18px 18px; display: flex; flex-direction: column; justify-content: flex-end; gap: 14px; --accent: #FFFFFF">
<div style="position: relative; height: 56px">{tx}</div>
<div style="height: 3px; border-radius: 2px; background: rgba(255, 255, 255, 0.38); margin-bottom: 23px; position: relative"><div data-now="1" style="position: absolute; left: 0; top: 10px; font-size: 13px; color: #EDEDEF">1.32</div><div data-bar="1" style="width: 38%; height: 3px; border-radius: 2px; background: #FFFFFF"></div></div>
<div style="display: flex; align-items: center; justify-content: center; gap: 34px">{b("Lagu sebelumnya",F(PV,30),"width: 60px; height: 60px",f"prev{k}")}{b("{{ playLabel }}",'<svg width="30" height="30" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="{{ playIcon }}"></path></svg>',"width: 68px; height: 68px; border-radius: 34px; background: #FFFFFF; color: #0C0C0D","play")}{b("Lagu berikutnya",F(NX,30),"width: 60px; height: 60px",f"next{k}")}</div>
</div><div data-pagedim="1" style="{FULL}; z-index: 5; background: #000000; opacity: 0; pointer-events: none"></div></section>'''
rows="".join(f'<div style="flex: 0 0 72px; display: flex; align-items: center; gap: 14px; padding: 0 12px"><span style="flex: none; width: 46px; height: 46px; border-radius: 23px; background: var(--raise); display: flex; align-items: center; justify-content: center; font-size: 18px; font-weight: 600">{n[0]}</span><span style="flex: 1 1 auto; min-width: 0"><span style="display: block; font-size: 17px; font-weight: 600">{n}</span><span style="display: block; font-size: 15px; color: var(--dim); margin-top: 3px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis">{t}</span></span><span style="flex: none; font-size: 14px; color: var(--dim)">{a}</span></div>' for n,t,a in (("Budi","Nanti sore jadi ketemu jam lima","WhatsApp"),("Kantor","Rapat besok pagi pindah ke jam sepuluh","Telegram"),("Rumah","Tolong mampir beli telur dan roti","WhatsApp")))
chat=f'<section data-page="2" aria-label="Chat" style="{FULL}; overflow: hidden; background: var(--card)"><div data-body="1" style="{FULL}; box-sizing: border-box; padding: 52px 10px 14px; display: flex; flex-direction: column">{rows}<div style="margin: auto 6px 0; height: 58px; border-radius: 29px; background: var(--solid); color: var(--solidInk); font-size: 17px; font-weight: 600; display: flex; align-items: center; justify-content: center">Bacakan semua</div></div><div data-pagedim="1" style="{FULL}; background: #000000; opacity: 0; pointer-events: none"></div></section>'
def chips(lst,n): return f'<div style="display: grid; grid-template-columns: repeat({n}, minmax(0, 1fr)); gap: 6px"><sc-for list="{{{{ {lst} }}}}" as="c" hint-placeholder-count="{n}"><button type="button" aria-pressed="{{{{ c.on }}}}" onClick="{{{{ c.tap }}}}" style="{B}; height: 44px; border-radius: 14px; font-size: 14px; font-weight: 600; color: {{{{ c.ink }}}}; background: {{{{ c.bg }}}}">{{{{ c.name }}}}</button></sc-for></div>'
h=mkapp.home
top=h[h.index("<header"):h.index('<section style="flex: 1 1 auto; min-height: 0')]
top=top[:top.index('<button type="button" aria-label="Setelan"')]+f'<div style="width: 48px"></div>'+top[top.index("</header>"):]
top=top.replace("{{ day }}","Minggu").replace("{{ date }}","27 Desember").replace("{{ clock }}","11.28").replace("{{ budTop }}","27px").replace("{{ batInk }}","var(--accent)").replace("{{ budL }}","var(--off)").replace("{{ budR }}","var(--text)").replace("{{ budNote }}","Kanan aktif").replace("{{ appName }}","VOLT").replace('<sc-if value="{{ hasBat }}" hint-placeholder-val="{{ true }}">',"").replace("</sc-if>","")
body=mkapp.ROOT+top+f'''<section ref="{{{{ card }}}}" style="flex: 0 0 360px; {C}; position: relative; overflow: hidden">
<div style="position: absolute; left: 0; top: 0; z-index: 9; display: flex; gap: 24px; padding: 0 18px">{"".join(f'<button type="button" data-tab="{i}" onClick="{{{{ tab{i} }}}}" style="{B}; height: 52px; font-size: 16px; font-weight: 600">{n}</button>' for i,n in enumerate(("YT Music","Spotify","Chat")))}</div>
<div data-pager="1" style="{FULL}; touch-action: pan-y; user-select: none; -webkit-user-select: none">{player(0,"YT Music")}{player(1,"Spotify")}{chat}</div>
</section>
<section aria-label="Pilihan animasi" style="flex: 1 1 auto; {C}; padding: 12px 14px 14px; display: flex; flex-direction: column; justify-content: space-between">
<div style="display: flex; justify-content: space-between; font-size: 14px; color: var(--dim)"><span>Ganti lagu</span><button type="button" aria-pressed="{{{{ slowOn }}}}" onClick="{{{{ slow }}}}" style="{B}; font-size: 14px; font-weight: 600; color: var(--text); padding: 10px 0 10px 20px; margin: -10px 0">{{{{ slowText }}}}</button></div>
{chips("songs",4)}
<div style="font-size: 14px; color: var(--dim)">Swipe kartu</div>
{chips("swipes",2)}
</section>
</div>'''
JS=MO+'''
class Component extends DCLogic {
  constructor(props) { super(props); this.state = {}; }
  card = (el) => { if (el && el !== this.el) { this.el = el; if (this.m) this.m.end(); this.m = new Motion(el); this.sync(); } };
  componentDidUpdate() { this.sync(); }
  componentWillUnmount() { if (this.m) this.m.end(); }
  look() { return { mode: 'dark', song: 'tumpuk', swipe: 'paralaks', slow: false, on: true, ...this.state }; }
  sync() { const s = this.look(), m = this.m; if (!m) return; m.song = s.song; m.swipe = s.swipe; m.slow = s.slow ? 4 : 1; m.dark = s.mode === 'dark'; m.place(); }
  renderVals() {
    const s = this.look(), set = (o) => this.setState(o), m = () => this.m, v = { mode: s.mode, card: this.card };
    for (const k of ['dark', 'light']) { const on = s.mode === k; Object.assign(v, { [k]: () => set({ mode: k }), [k + 'On']: on, [k + 'Ink']: on ? 'var(--solidInk)' : 'var(--dim)', [k + 'Bg']: on ? 'var(--solid)' : 'transparent' }); }
    for (const k of [0, 1]) { v['next' + k] = () => { set({ on: true }); m().skip(k, 1); }; v['prev' + k] = () => { set({ on: true }); m().skip(k, -1); }; }
    for (const i of [0, 1, 2]) v['tab' + i] = () => m().go(i);
    v.play = () => set({ on: !s.on }); v.playLabel = s.on ? 'Jeda' : 'Putar'; v.playIcon = s.on ? 'M7 5h3.500v14H7zM13.500 5H17v14h-3.500z' : 'M7 4.500v15L19.500 12z';
    const chip = (on, name, tap) => ({ name, on, ink: on ? 'var(--solidInk)' : 'var(--text)', bg: on ? 'var(--solid)' : 'var(--raise)', tap });
    v.songs = [['tumpuk', 'Tumpuk'], ['geser', 'Geser'], ['riak', 'Riak'], ['fokus', 'Fokus']].map(([k, n]) => chip(s.song === k, n, () => { set({ song: k }); const x = m(); x.song = k; if (x.page > 1) x.go(0); else x.skip(x.page, 1); }));
    v.swipes = [['paralaks', 'Paralaks'], ['kedalaman', 'Berlapis']].map(([k, n]) => chip(s.swipe === k, n, () => { set({ swipe: k }); const x = m(); x.swipe = k; x.go(x.page ? 0 : 1); }));
    v.slowOn = s.slow; v.slowText = s.slow ? 'Gerak lambat: nyala' : 'Gerak lambat: mati'; v.slow = () => set({ slow: !s.slow });
    return v;
  }
}'''
def img(t,m):
    import re; return re.sub(r"IMG\[([\w-]+)\]",lambda q:m(q[1]),t)
def dc(m): return f'<!doctype html>\n<html lang="id">\n<head>\n<meta charset="utf-8">\n<title>Coba animasi</title>\n<script src="./support.js"></script>\n</head>\n<body>\n<x-dc>\n<helmet>\n{mke.FONT}\n<style>\n{mke.CSS}\n</style>\n</helmet>\n{img(body,m)}\n</x-dc>\n<script type="text/x-dc" data-dc-script data-props=\'{{"$preview":{{"width":390,"height":844}}}}\'>\n{JS}\n</script>\n</body>\n</html>\n'
if __name__=="__main__": json.dump({"css":mke.CSS,"font":mke.FONT,"js":JS,"motion":MO,"body":img(body,lambda n:f"ph/a-{n}.jpg")},open("anim.json","w"))
