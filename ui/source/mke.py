import re,math,json,sys
from mk import I,B,ST
g=lambda n:re.search(r'<path d="([^"]+)"',open(f"/home/user/g/si/package/icons/{n}.svg").read()).group(1)
def F(d,s=24): return f'<svg width="{s}" height="{s}" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true" style="display: block; flex: none"><path d="{d}"></path></svg>'
MOON="M20.500 14.200A8.500 8.500 0 0 1 9.800 3.500a8.500 8.500 0 1 0 10.700 10.700z"
SUN="M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8M12 2.500v2M12 19.500v2M2.500 12h2M19.500 12h2M5.300 5.300l1.400 1.400M17.300 17.300l1.400 1.400M18.700 5.300l-1.400 1.400M6.700 17.300l-1.400 1.400"
PV="M7 5.500v13H5v-13zM19 5.500v13L8.500 12z"; NX="M17 5.500v13h2v-13zM5 5.500v13L15.500 12z"
TEL="M6.600 10.800a15 15 0 0 0 6.600 6.600l2.200-2.200a1 1 0 0 1 1-.250 11.400 11.400 0 0 0 3.600.570 1 1 0 0 1 1 1V20a1 1 0 0 1-1 1A17 17 0 0 1 3 4a1 1 0 0 1 1-1h3.500a1 1 0 0 1 1 1c0 1.250.200 2.450.570 3.570a1 1 0 0 1-.250 1z"
SPK="M4 9.500v5h3.500L12 18.500v-13L7.500 9.500zM15 8.800a4.500 4.500 0 0 1 0 6.400M17.500 6.300a8 8 0 0 1 0 11.400"
def b(label,inner,st,click="",extra=""):
    return f'<button type="button" aria-label="{label}" {f"onClick=~{click}~" if click else ""} {extra} style="{B}; display: flex; align-items: center; justify-content: center; {st}">{inner}</button>'.replace("onClick=~",'onClick="{{ ').replace("~",' }}"')
# gauge: 240 degree dial with ticks
def pt(r,a): return 74+r*math.sin(math.radians(a)),74-r*math.cos(math.radians(a))
def gauge(p=80):
    t="".join('M%.1f %.1fL%.1f %.1f'%(*pt(54,a),*pt(59 if i%5 else 61,a)) for i,a in enumerate([-110+i*220/30 for i in range(31)]))
    x0,y0=pt(68,-110);x1,y1=pt(68,110)
    d=f"M{x0:.1f} {y0:.1f}A68 68 0 1 1 {x1:.1f} {y1:.1f}"
    return f'<svg width="148" height="104" viewBox="0 0 148 104" fill="none" stroke-linecap="round" aria-hidden="true" style="position: absolute; left: 0; top: 0"><path d="{t}" stroke="var(--tick)" stroke-width="1"></path><path d="{d}" stroke="var(--line)" stroke-width="2.5"></path><path d="{d}" pathLength="100" stroke-dasharray="{p} 200" stroke="var(--accent)" stroke-width="2.5"></path></svg>'
bud='<path d="M10 2.500C5.800 2.500 3 5.400 3 9.200c0 2.700 1.300 4.700 3.500 5.800l.8 13a2 2 0 0 0 4 0l.5-12.500c.8-.2 1.500-.5 2.200-1l3.300 1c2-.8 3.200-2.700 3.200-5s-1.200-4.200-3.200-5l-3 .7C13 3.200 11.600 2.500 10 2.500z"></path>'
buds=f'<svg width="58" height="35" viewBox="0 0 52 32" role="img" aria-label="TWS kanan aktif" style="display: block"><g transform="translate(23 0) scale(-1 1)" fill="var(--off)">{bud}</g><g transform="translate(29 0)" fill="var(--text)">{bud}</g></svg>'
C="background: var(--card); border-radius: 20px; box-sizing: border-box; box-shadow: var(--edge)"
V=1
def ctrl(k,sz,ic,gap):
    return f"""<div style="flex: none; display: flex; align-items: center; justify-content: center; gap: {gap}px">{b("Lagu sebelumnya",F(PV,ic),f"width: {sz-8}px; height: {sz-8}px")}{b("{{ "+k+"Label }}",f'<svg width="{ic}" height="{ic}" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="{{{{ {k}Icon }}}}"></path></svg>',f"width: {sz}px; height: {sz}px; border-radius: {sz//2}px; background: var(--play); color: var(--playInk)",k+"Play")}{b("Lagu berikutnya",F(NX,ic),f"width: {sz-8}px; height: {sz-8}px")}</div>"""
def bar(now,end,line="var(--line)",dim="var(--dim)"):
    return f"""<div style="flex: none"><div style="height: 3px; border-radius: 2px; background: {line}"><div style="width: 38%; height: 3px; border-radius: 2px; background: var(--accent)"></div></div><div style="display: flex; justify-content: space-between; font-size: 13px; color: {dim}; margin-top: 7px; font-variant-numeric: tabular-nums"><span>{now}</span><span>{end}</span></div></div>"""
def player(k,name,img,alt,t,a,pos,now,end):
    ic=F(g("youtubemusic" if k=="yt" else "spotify"),24)
    sec=f'<section aria-label="{name}" style="flex: 0 0 100%; width: 100%; min-width: 0; height: 100%; scroll-snap-align: start; box-sizing: border-box; display: flex; flex-direction: column; justify-content: space-between; '
    if V==1: return sec+f"""padding: 4px 18px 18px">
<div style="flex: none; display: flex; align-items: center; gap: 18px"><img src="{img}" alt="{alt}" style="flex: none; width: 128px; height: 128px; border-radius: 14px; object-fit: cover; display: block"><div style="flex: 1 1 auto; min-width: 0"><div style="font-size: 25px; font-weight: 600; line-height: 1.15; letter-spacing: -0.01em; overflow: hidden; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical">{t}</div><div style="color: var(--dim); font-size: 16px; margin-top: 6px">{a}</div></div></div>
{bar(now,end)}
{ctrl(k,72,32,34)}
</section>"""
    if V==2: return sec+f"""padding: 4px 18px 16px">
<img src="{img}" alt="{alt}" style="flex: none; width: 184px; height: 184px; align-self: center; border-radius: 14px; object-fit: cover; display: block">
<div style="flex: none; text-align: center"><div style="font-size: 23px; font-weight: 600; letter-spacing: -0.01em; white-space: nowrap; overflow: hidden; text-overflow: ellipsis">{t}</div><div style="color: var(--dim); font-size: 15px; margin-top: 3px">{a}</div></div>
{bar(now,end)}
{ctrl(k,64,28,34)}
</section>"""
    return sec+f"""position: relative; padding: 84px 18px 18px; color: #FFFFFF; --accent: #FFFFFF; --play: #FFFFFF; --playInk: #0C0C0D">
<img src="{img}" alt="{alt}" style="position: absolute; left: 0; top: 0; width: 100%; height: 100%; object-fit: cover; object-position: 50% {pos}">
<div style="position: absolute; inset: 0; background: linear-gradient(180deg, rgba(0, 0, 0, 0.62) 0%, rgba(0, 0, 0, 0.12) 30%, rgba(0, 0, 0, 0.5) 58%, rgba(0, 0, 0, 0.86) 100%)"></div>
<div style="flex: 1 1 auto"></div>
<div style="position: relative; display: flex; flex-direction: column; gap: 14px"><div><div style="font-size: 26px; font-weight: 600; letter-spacing: -0.01em; white-space: nowrap; overflow: hidden; text-overflow: ellipsis">{t}</div><div style="color: #E4E4E6; font-size: 16px; margin-top: 3px">{a}</div></div>{bar(now,end,"rgba(255, 255, 255, 0.35)","#E4E4E6")}{ctrl(k,68,30,34)}</div>
</section>"""
def row(i,n,app,t,j):
    return f'''<button type="button" aria-label="Bacakan pesan {n}" onClick="{{{{ read{i} }}}}" style="{B}; text-align: left; flex: 1 1 0; min-height: 0; display: flex; align-items: center; gap: 14px; padding: 0 14px; border-radius: 14px; background: {{{{ rowBg{i} }}}}"><span style="flex: none; width: 46px; height: 46px; border-radius: 23px; background: var(--raise); display: flex; align-items: center; justify-content: center; font-size: 18px; font-weight: 600">{n[0]}</span><span style="flex: 1 1 auto; min-width: 0"><span style="display: flex; justify-content: space-between; gap: 8px"><span style="font-size: 17px; font-weight: 600">{n}</span><span style="font-size: 14px; color: var(--dim)">{j}</span></span><span style="display: block; font-size: 15px; color: var(--dim); margin-top: 3px">{app}</span></span><span style="flex: none; color: {{{{ rowInk{i} }}}}">{I(SPK,24,1.8)}</span></button>'''
def CHAT(): return f'''<section aria-label="Chat" style="flex: 0 0 100%; width: 100%; min-width: 0; height: 100%; scroll-snap-align: start; box-sizing: border-box; padding: {52 if V==3 else 0}px 10px 14px; display: flex; flex-direction: column; gap: 4px">
{row(0,"Budi","WhatsApp","","11.24")}{row(1,"Kantor","Telegram","","11.10")}{row(2,"Rumah","WhatsApp","","10.52")}
<button type="button" onClick="{{{{ readAll }}}}" style="{B}; flex: none; margin: 8px 6px 0; height: 58px; border-radius: 29px; background: var(--solid); color: var(--solidInk); font-size: 17px; font-weight: 600">{{{{ readText }}}}</button>
</section>'''
def tab(i,n): return f'<button type="button" aria-pressed="{{{{ tabOn{i} }}}}" onClick="{{{{ tab{i} }}}}" style="{B}; height: 52px; font-size: 16px; font-weight: 600; color: {{{{ tabInk{i} }}}}">{n}</button>'
def mode(k,n,d): return f'<button type="button" aria-label="Mode {n.lower()}" aria-pressed="{{{{ {k}On }}}}" onClick="{{{{ {k} }}}}" style="{B}; width: 44px; height: 40px; border-radius: 20px; display: flex; align-items: center; justify-content: center; color: {{{{ {k}Ink }}}}; background: {{{{ {k}Bg }}}}">{I(d,20,1.9)}</button>'
apps="".join(b("Buka "+n,F(d,s)+f'<span style="font-size: 13px; font-weight: 500; color: var(--dim)">{n}</span>',f"{C}; flex-direction: column; gap: 9px; height: 100%; border-radius: 18px") for n,d,s in (("WhatsApp",g("whatsapp"),26),("Discord",g("discord"),27),("Maps",g("googlemaps"),26),("Telepon",TEL,26)))
CSS='''body{margin:0}
.app{--bg:#000000;--card:#1B1B1D;--raise:#3A3A3F;--text:#FFFFFF;--dim:#A9A9AE;--off:#56565B;--line:#3A3A3E;--tick:#66666B;--accent:#FFFFFF;--play:#FFFFFF;--playInk:#0C0C0D;--solid:#FFFFFF;--solidInk:#0C0C0D;--sel:#29292C;--edge:inset 0 0 0 1px #2A2A2D}
.app[data-mode="light"]{--bg:#E9EAEC;--card:#FFFFFF;--raise:#E2E4E8;--text:#141517;--dim:#5C6066;--off:#C3C6CB;--line:#D9DBDF;--tick:#A3A7AD;--accent:#141517;--play:#141517;--playInk:#FFFFFF;--solid:#141517;--solidInk:#FFFFFF;--sel:#F1F2F4;--edge:0 0 0 1px #E1E3E6}
.app button:focus-visible{outline:2px solid var(--accent);outline-offset:2px}
.rail::-webkit-scrollbar{display:none}'''
def TABS(): return 'position: absolute; left: 0; top: 0; z-index: 1; --text: {{ tabHi }}; --dim: {{ tabLo }}; ' if V==3 else ''
SW=f'''<button type="button" role="switch" aria-checked="{{{{ drive }}}}" onClick="{{{{ driveTap }}}}" style="{B}; flex: 1 1 auto; height: 48px; padding: 0 9px 0 18px; border-radius: 24px; background: var(--card); box-shadow: var(--edge); display: flex; align-items: center; justify-content: space-between; font-size: 15px; font-weight: 600"><span>Mengemudi</span><span style="width: 48px; height: 30px; box-sizing: border-box; border-radius: 15px; padding: 4px; display: flex; justify-content: {{{{ swSide }}}}; background: {{{{ swBg }}}}"><span style="width: 22px; height: 22px; border-radius: 11px; background: {{{{ swKnob }}}}"></span></span></button>'''
ROW=f'''<section style="flex: 0 0 64px; {C}; padding: 0 14px 0 18px; display: flex; align-items: center; justify-content: space-between"><span style="font-weight: 600">Mode mengemudi</span><button type="button" role="switch" aria-label="Mode mengemudi" aria-checked="{{{{ drive }}}}" onClick="{{{{ driveTap }}}}" style="{B}; height: 48px; display: flex; align-items: center"><span style="width: 48px; height: 30px; box-sizing: border-box; border-radius: 15px; padding: 4px; display: flex; justify-content: {{{{ swSide }}}}; background: {{{{ swBg }}}}"><span style="width: 22px; height: 22px; border-radius: 11px; background: {{{{ swKnob }}}}"></span></span></button></section>
'''
def body(r,h):
    return BODY(r,h)
def BODY(r,h): return f'''<div class="app" data-mode="{{{{ mode }}}}" style="width: 390px; height: 844px; box-sizing: border-box; padding: 34px 16px 28px; background: var(--bg); color: var(--text); font-family: Figtree, 'Segoe UI', sans-serif; font-size: 16px; line-height: 1.25; display: flex; flex-direction: column; gap: 12px; overflow: hidden">
<header style="flex: 0 0 48px; display: flex; justify-content: space-between; gap: 8px">{SW if V==2 else ''}<div role="group" aria-label="Tampilan" style="display: flex; padding: 4px; border-radius: 24px; background: var(--card); box-shadow: var(--edge)">{mode("dark","Gelap",MOON)}{mode("light","Terang",SUN)}</div>{b("Setelan",I(ST,22,1.9),"width: 48px; height: 48px; border-radius: 24px; background: var(--card); box-shadow: var(--edge)")}</header>
<div style="flex: 0 0 {152 if V==2 else 166}px; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px">
<section style="{C}; padding: 18px; display: flex; flex-direction: column; justify-content: space-between"><div style="font-size: 16px; font-weight: 500; color: var(--dim)">Minggu</div><div><div style="font-size: 54px; font-weight: 500; line-height: 1; letter-spacing: -0.03em">11.28</div><div style="font-size: 16px; font-weight: 500; margin-top: 8px">27 Desember</div></div></section>
<section style="{C}; position: relative; display: flex; justify-content: center"><div style="position: relative; width: 148px; height: 104px; margin-top: {12 if V==2 else 18}px">{gauge()}<div style="position: absolute; left: 0; right: 0; top: 27px; display: flex; flex-direction: column; align-items: center; gap: 7px"><div style="font-size: 27px; font-weight: 600; line-height: 1">80%</div>{buds}</div></div><div style="position: absolute; left: 0; right: 0; bottom: {12 if V==2 else 17}px; text-align: center; font-size: 15px; font-weight: 500">Kanan aktif</div></section>
</div>
<section style="flex: 1 1 auto; min-height: 0; {C}; position: relative; overflow: hidden; display: flex; flex-direction: column">
<div style="flex: none; {TABS()}display: flex; gap: 24px; padding: 0 18px">{tab(0,"YT Music")}{tab(1,"Spotify")}{tab(2,"Chat")}</div>
<div class="rail" ref="{{{{ rail }}}}" onScroll="{{{{ onRail }}}}" style="flex: 1 1 auto; min-height: 0; display: flex; overflow-x: auto; overflow-y: hidden; scroll-snap-type: x mandatory; scrollbar-width: none">
{player("yt","YT Music",r,"Sampul album: roket meluncur malam hari","Jalan Pulang","Lagu contoh 1","72%","1.32","4.03")}
{player("sp","Spotify",h,"Sampul album: foto galaksi","Lampu Kota","Lagu contoh 2","50%","1.24","3.41")}
{CHAT()}
</div></section>
{'' if V==2 else ROW}<div style="flex: 0 0 {84 if V==2 else 96}px; display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px">{apps}</div>
</div>'''
JS='''class Component extends DCLogic {
  constructor(props) { super(props); this.state = {}; }
  rail = (el) => { this.el = el; };
  onRail = () => { const el = this.el; if (!el) return; const i = Math.round(el.scrollLeft / el.clientWidth); if (i !== this.at) { this.at = i; this.setState({ slide: i }); } };
  renderVals() {
    const s = { mode: (this.props && this.props.start) || 'dark', slide: 0, drive: true, playing: 'yt', read: -1, ...this.state };
    const set = (o) => this.setState(o), v = { mode: s.mode, rail: this.rail, onRail: this.onRail, drive: s.drive };
    for (const k of ['dark', 'light']) {
      const on = s.mode === k;
      Object.assign(v, { [k]: () => set({ mode: k }), [k + 'On']: on, [k + 'Ink']: on ? 'var(--solidInk)' : 'var(--dim)', [k + 'Bg']: on ? 'var(--solid)' : 'transparent' });
    }
    for (const k of ['yt', 'sp']) {
      const on = s.playing === k;
      Object.assign(v, { [k + 'Play']: () => set({ playing: on ? '' : k }), [k + 'Label']: on ? 'Jeda' : 'Putar', [k + 'Icon']: on ? 'M7 5h3.500v14H7zM13.500 5H17v14h-3.500z' : 'M7 4.500v15L19.500 12z' });
    }
    for (const i of [0, 1, 2]) {
      const on = s.slide === i, r = s.read === i;
      v['tabOn' + i] = on; v['tabInk' + i] = on ? 'var(--text)' : 'var(--dim)';
      v['tab' + i] = () => { const el = this.el; if (el) el.scrollTo({ left: i * el.clientWidth, behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth' }); };
      v['read' + i] = () => set({ read: r ? -1 : i });
      v['rowBg' + i] = r ? 'var(--sel)' : 'transparent'; v['rowInk' + i] = r ? 'var(--text)' : 'var(--off)';
    }
    v.readAll = () => set({ read: s.read < 0 ? 0 : -1 }); v.readText = s.read < 0 ? 'Bacakan semua' : 'Berhenti membaca';
    const over = s.slide < 2; v.tabHi = over ? '#FFFFFF' : s.mode === 'dark' ? '#FFFFFF' : '#141517'; v.tabLo = over ? '#D2D2D6' : s.mode === 'dark' ? '#A9A9AE' : '#5C6066';
    v.driveTap = () => set({ drive: !s.drive }); v.driveText = s.drive ? 'Aktif selama TWS tersambung' : 'Dimatikan';
    v.swSide = s.drive ? 'flex-end' : 'flex-start'; v.swBg = s.drive ? 'var(--solid)' : 'var(--line)'; v.swKnob = s.drive ? 'var(--solidInk)' : 'var(--dim)';
    return v;
  }
}'''
FONT='<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Figtree:wght@400;500;600&display=swap">'
def dc(r,h):
    return f'''<!doctype html>
<html lang="id">
<head>
<meta charset="utf-8">
<title>Beranda</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
{FONT}
<style>
{CSS}
</style>
</helmet>
{body(r,h)}
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{{"start":{{"editor":"enum","options":["dark","light"],"default":"dark"}},"$preview":{{"width":390,"height":844}}}}'>
{JS}
</script>
</body>
</html>
'''
if __name__=="__main__":
    for V in (1,2,3): json.dump({"css":CSS,"font":FONT,"js":JS,"body":body("ph/rocket-c.jpg","ph/hubble_deep_field-c.jpg")},open(f"e{V}.json","w"))
