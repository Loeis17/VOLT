import re,mke
from mke import F,I,g,b,B,C,PV,NX,ROW,SW,mode,MOON,SUN,ST,TEL,gauge
mke.V=3
P="/home/user/ui/project/"
m=open(P+"Main.dc.html").read()
def between(a,z,s=m):
    i=s.index(a); return s[i:s.index(z,i)]
# ---------- old screens, recoloured
setup=between('<sc-if value="{{ isSetup }}"','\n<sc-if value="{{ isHome }}"')
notif=between('<sc-if value="{{ isNotif }}"','\n<sc-if value="{{ isSet }}"')
sett=between('<sc-if value="{{ isSet }}"','\n<sc-if value="{{ notSetup }}"')
GR="background: linear-gradient(160deg, #222937 0%, #171C26 60%); border: 1px solid #2B3342"
MAP=[(GR+"; border-radius: 26px; box-sizing: border-box; border-color: #B9D9F2","background: var(--card); border: 0; border-radius: 20px; box-sizing: border-box; box-shadow: inset 0 0 0 2px var(--accent)"),
 (GR,"background: var(--card); border: 0; box-shadow: var(--edge)"),
 ("background: linear-gradient(155deg, #14407F 0%, #1C5DAF 55%, #2674CC 100%)","background: var(--card); box-shadow: var(--edge)"),
 ("background: linear-gradient(180deg, #2E3749, #1A202B); border: 1px solid #3A4559","background: var(--card); box-shadow: var(--edge)"),
 ("1px solid #2B3342","1px solid var(--line)"),("#10141C","var(--raise)"),("#0F131B","var(--bg)"),("#1D2430","var(--card)"),("#2C3546","var(--raise)"),("#232B39","var(--card)"),
 ("#B9D9F2","var(--accent)"),("#A3AEBD","var(--dim)"),("#B6C0CD","var(--dim)"),("#FFFFFF","var(--text)"),("#F2F5F9","var(--text)"),
 ("26px","20px"),("font-weight: 500","font-weight: 600")]
def rec(s):
    for x,y in MAP: s=s.replace(x,y)
    s=re.sub(r'<svg width="(\d+)" height="\d+" viewBox="0 0 78 50".*?</svg>',lambda q:f'<svg width="{int(q[1])*.8:.0f}" height="{int(q[1])*.8*32/52:.0f}" viewBox="0 0 52 32" aria-hidden="true" style="display: block; margin: 0 auto"><g fill="var(--text)"><g transform="translate(23 0) scale(-1 1)">{mke.bud}</g><g transform="translate(29 0)">{mke.bud}</g></g></svg>',s,flags=re.S)
    assert "#" not in re.sub(r"\{\{.*?\}\}","",s),re.findall(r".{30}#\w+",s)
    return s
setup,notif,sett=map(rec,(setup,notif,sett))
back=lambda f:b("Kembali",I("M14 6l-6 6 6 6",22,2),"flex: none; width: 48px; height: 48px; border-radius: 24px; background: var(--card); box-shadow: var(--edge)",f)
def head(s,title,f):
    a=f'<h1 style="margin: 0; font-size: 30px; font-weight: 600">{title}</h1>'; assert a in s
    return s.replace(a,f'<div style="display: flex; align-items: center; gap: 14px">{back(f)}<h1 style="margin: 0; font-size: 22px; font-weight: 600; white-space: nowrap">{title}</h1></div>').replace("padding: 0 6px\"><div","padding: 0\"><div")
notif=notif.replace('<span style="font-size: 16px; color: var(--dim)">{{ appCount }}','<span style="flex: none; font-size: 15px; color: var(--dim)">{{ appCount }}')
notif=head(notif.replace(">Notifikasi</h1>",">App yang dibacakan</h1>"),"App yang dibacakan","toSet"); sett=head(sett,"Setelan","toHome")
sett=sett.replace("height: 44px; padding: 0 16px; border-radius: 16px; font-size: 16px","height: 48px; padding: 0 18px; border-radius: 24px; box-shadow: var(--edge); font-size: 15px; font-weight: 600")
approw=f'''<button type="button" onClick="{{{{ toNotif }}}}" style="{B}; {C}; text-align: left; flex: 0 0 60px; padding: 0 16px 0 18px; display: flex; align-items: center; justify-content: space-between"><span style="font-size: 18px; font-weight: 600">App yang dibacakan</span><span style="display: flex; align-items: center; gap: 8px; color: var(--dim)">{{{{ appCount }}}}{I("M9.500 6l6 6-6 6",20,2)}</span></button>\n'''
a='<button type="button" role="switch" aria-checked="{{ autoSw.on }}"'; assert sett.count(a)==1; sett=sett.replace(a,approw+a)
# ---------- name: plain text, no logo; the icon is just the letter
NAME="VOLT"
def mark(w): return f'<span style="font-size: {w*1.15:.0f}px; font-weight: 600; line-height: 1">V</span>'
WORD=f'<div style="position: absolute; left: 50%; top: 0; height: 48px; transform: translateX(-50%); display: flex; align-items: center; gap: 7px; font-size: 19px; font-weight: 600; letter-spacing: 0.04em">{{{{ appName }}}}</div>'
h='<h1 style="margin: 0; font-size: 38px'; assert setup.count(h)==1
setup=setup.replace(h,'<div style="font-size: 18px; font-weight: 600; color: var(--dim); margin-bottom: 10px">{{ appName }}</div>'+h)
# ---------- home
def player(k,name,ic):
    return f'''<section aria-label="{name}" style="flex: 0 0 100%; width: 100%; min-width: 0; height: 100%; scroll-snap-align: start; box-sizing: border-box; position: relative; padding: 0 18px 18px; display: flex; flex-direction: column; justify-content: flex-end; gap: 14px; color: #FFFFFF; --accent: #FFFFFF; --play: #FFFFFF; --playInk: #0C0C0D">
<img src="{{{{ {k}.art }}}}" alt="{{{{ {k}.alt }}}}" style="position: absolute; left: 0; top: 0; width: 100%; height: 100%; object-fit: cover">
<div style="position: absolute; inset: 0; background: linear-gradient(180deg, rgba(0, 0, 0, 0.7) 0%, rgba(0, 0, 0, 0.62) 13%, rgba(0, 0, 0, 0.1) 26%, rgba(0, 0, 0, 0.12) 34%, rgba(0, 0, 0, 0.62) 49%, rgba(0, 0, 0, 0.8) 66%, rgba(0, 0, 0, 0.9) 100%)"></div>
<div style="position: relative"><div style="font-size: 26px; font-weight: 600; letter-spacing: -0.01em; white-space: nowrap; overflow: hidden; text-overflow: ellipsis">{{{{ {k}.title }}}}</div><div style="color: #EDEDEF; font-size: 16px; margin-top: 3px">{{{{ {k}.artist }}}}</div></div>
<div style="position: relative"><div style="height: 3px; border-radius: 2px; background: rgba(255, 255, 255, 0.38)"><div style="width: {{{{ {k}.pos }}}}; height: 3px; border-radius: 2px; background: #FFFFFF"></div></div><div style="display: flex; justify-content: space-between; font-size: 13px; color: #EDEDEF; margin-top: 7px; font-variant-numeric: tabular-nums"><span>{{{{ {k}.now }}}}</span><span>{{{{ {k}.end }}}}</span></div></div>
<div style="position: relative; display: flex; align-items: center; justify-content: center; gap: 34px">{b("Lagu sebelumnya",F(PV,30),"width: 60px; height: 60px",k+".skip")}{b("{{ "+k+".label }}",'<svg width="30" height="30" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="{{ '+k+'.icon }}"></path></svg>',"width: 68px; height: 68px; border-radius: 34px; background: var(--play); color: var(--playInk)",k+".play")}{b("Lagu berikutnya",F(NX,30),"width: 60px; height: 60px",k+".skip")}</div>
</section>'''
big=lambda t,f,ic,solid=0:f'<button type="button" onClick="{{{{ {f} }}}}" style="{B}; height: 68px; border-radius: 16px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 5px; font-size: 14px; font-weight: 600; background: var({"--solid" if solid else "--raise"}); color: var({"--solidInk" if solid else "--text"})">{ic}{t}</button>'
chat=f'''<section aria-label="Chat" style="flex: 0 0 100%; width: 100%; min-width: 0; height: 100%; scroll-snap-align: start; box-sizing: border-box; padding: 52px 10px 14px; display: flex; flex-direction: column">
<sc-if value="{{{{ reading }}}}" hint-placeholder-val="{{{{ false }}}}">
<div aria-live="polite" style="flex: 1 1 auto; padding: 8px 8px 0"><div style="display: flex; justify-content: space-between; font-size: 15px; color: var(--dim)"><span>{{{{ n.app }}}}</span><span>{{{{ n.pos }}}}</span></div><div style="font-size: 26px; font-weight: 600; letter-spacing: -0.01em; margin-top: 8px">{{{{ n.from }}}}</div><p style="margin: 8px 0 0; font-size: 19px; line-height: 1.4">{{{{ n.text }}}}</p></div>
<div style="flex: none; display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px; padding: 0 4px">{big("Ulangi","repeat",I("M4 12a8 8 0 1 0 3-6.200M4 4v4.500h4.500",24,2))}{big("Stop","stop",F("M6.500 6.500h11v11h-11z"))}{big("Berikutnya","skip",F(NX),1)}</div>
</sc-if>
<sc-if value="{{{{ notReading }}}}" hint-placeholder-val="{{{{ true }}}}">
<sc-for list="{{{{ chats }}}}" as="c" hint-placeholder-count="3"><button type="button" aria-label="Bacakan pesan {{{{ c.from }}}}" onClick="{{{{ c.tap }}}}" style="{B}; text-align: left; flex: 0 0 72px; display: flex; align-items: center; gap: 14px; padding: 0 12px"><span style="flex: none; width: 46px; height: 46px; border-radius: 23px; background: var(--raise); display: flex; align-items: center; justify-content: center; font-size: 18px; font-weight: 600">{{{{ c.ini }}}}</span><span style="flex: 1 1 auto; min-width: 0"><span style="display: block; font-size: 17px; font-weight: 600">{{{{ c.from }}}}</span><span style="display: block; font-size: 15px; color: var(--dim); margin-top: 3px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis">{{{{ c.text }}}}</span></span><span style="flex: none; font-size: 14px; color: var(--dim)">{{{{ c.app }}}}</span></button></sc-for>
<sc-if value="{{{{ noChat }}}}" hint-placeholder-val="{{{{ false }}}}"><p style="margin: auto 0; padding: 0 24px; text-align: center; font-size: 17px; line-height: 1.4; color: var(--dim)">{{{{ noChat }}}}</p></sc-if>
<sc-if value="{{{{ canRead }}}}" hint-placeholder-val="{{{{ true }}}}"><button type="button" onClick="{{{{ readAll }}}}" style="{B}; flex: none; margin: auto 6px 0; height: 58px; border-radius: 29px; background: var(--solid); color: var(--solidInk); font-size: 17px; font-weight: 600">Bacakan semua</button></sc-if>
</sc-if>
</section>'''
buds=mke.buds.replace("TWS kanan aktif","{{ budNote }}").replace('fill="var(--off)"','fill="{{ budL }}"').replace('fill="var(--text)"','fill="{{ budR }}"')
gau=gauge(80).replace('stroke-dasharray="80 200" stroke="var(--accent)"','stroke-dasharray="80 200" stroke="{{ batInk }}"')
apps="".join(b("Buka "+n,F(d,s)+f'<span style="font-size: 13px; font-weight: 500; color: var(--dim)">{n}</span>',f"{C}; flex-direction: column; gap: 9px; height: 100%; border-radius: 18px") for n,d,s in (("WhatsApp",g("whatsapp"),26),("Discord",g("discord"),27),("Maps",g("googlemaps"),26),("Telepon",TEL,26)))
home=f'''<sc-if value="{{{{ isHome }}}}" hint-placeholder-val="{{{{ true }}}}">
<header style="flex: 0 0 48px; position: relative; display: flex; justify-content: space-between">{WORD}<div role="group" aria-label="Tampilan" style="display: flex; padding: 4px; border-radius: 24px; background: var(--card); box-shadow: var(--edge)">{mode("dark","Gelap",MOON)}{mode("light","Terang",SUN)}</div>{b("Setelan",I(ST,22,1.9),"width: 48px; height: 48px; border-radius: 24px; background: var(--card); box-shadow: var(--edge)","toSet")}</header>
<div style="flex: 0 0 166px; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px">
<section aria-label="Tanggal dan jam" style="{C}; padding: 18px; display: flex; flex-direction: column; justify-content: space-between"><div style="font-size: 16px; font-weight: 500; color: var(--dim)">{{{{ day }}}}</div><div><div style="font-size: 54px; font-weight: 500; line-height: 1; letter-spacing: -0.03em">{{{{ clock }}}}</div><div style="font-size: 16px; font-weight: 500; margin-top: 8px">{{{{ date }}}}</div></div></section>
<section aria-label="Status TWS" style="{C}; position: relative; display: flex; justify-content: center"><div style="position: relative; width: 148px; height: 104px; margin-top: 18px">{gau}<div style="position: absolute; left: 0; right: 0; top: {{{{ budTop }}}}; display: flex; flex-direction: column; align-items: center; gap: 7px"><sc-if value="{{{{ hasBat }}}}" hint-placeholder-val="{{{{ true }}}}"><div style="font-size: 27px; font-weight: 600; line-height: 1">80%</div></sc-if>{buds}</div></div><div style="position: absolute; left: 0; right: 0; bottom: 17px; text-align: center; font-size: 15px; font-weight: 500">{{{{ budNote }}}}</div></section>
</div>
<section style="flex: 1 1 auto; min-height: 0; {C}; position: relative; overflow: hidden; display: flex; flex-direction: column">
<div style="position: absolute; left: 0; top: 0; z-index: 1; --text: {{{{ tabHi }}}}; --dim: {{{{ tabLo }}}}; display: flex; gap: 24px; padding: 0 18px">{mke.tab(0,"YT Music")}{mke.tab(1,"Spotify")}{mke.tab(2,"Chat")}</div>
<div class="rail" ref="{{{{ rail }}}}" onScroll="{{{{ onRail }}}}" style="flex: 1 1 auto; min-height: 0; display: flex; overflow-x: auto; overflow-y: hidden; scroll-snap-type: x mandatory; scrollbar-width: none">
{player("yt","YT Music","")}
{player("sp","Spotify","")}
{chat}
</div></section>
{ROW}<div style="flex: 0 0 96px; display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px">{apps}</div>
</sc-if>
'''
# ---------- logic
js=between("class Component extends DCLogic","\n</script>",m[m.index('data-dc-script'):])
def r(x,y,n=1):
    global js; assert js.count(x)==n,(js.count(x),x); js=js.replace(x,y)
r("w * (el.clientWidth + 12)","w * el.clientWidth"); r("el.scrollLeft / (el.clientWidth + 12)","el.scrollLeft / el.clientWidth"); r("left: i * (el.clientWidth + 12)","left: i * el.clientWidth")
js=re.sub(r"\n    const TEAL = .*?\n    const notes = \[","\n    const notes = [",js,flags=re.S)
r("off: { Instagram: 1","mode: this.props.mode ?? 'dark', off: { Instagram: 1")
r("reading, notReading: !reading, players, rail","reading, notReading: !reading, rail")
for x,y in (("'#0F1722'","'var(--solidInk)'"),("'#14202E'","'var(--solidInk)'"),("'#B9D9F2'","'var(--solid)'"),("'#A3AEBD'","'var(--dim)'"),("'#323C4E'","'var(--line)'"),("'#2C3546'","'var(--line)'"),("'#232B39'","'var(--raise)'"),("'#1B212C'","'var(--card)'"),("'rgba(8, 22, 48, 0.45)'","'var(--raise)'"),("'#FFFFFF'","'var(--text)'")): js=js.replace(x,y)
js=re.sub(r"\n      (driveOn|slides|shortcuts|tabs|buds|date|budTitle|hasBat|toggleDrive|sides,|isHome).*?(?=\n      \w|\n    \};)","",js,flags=re.S)
js=re.sub(r"\n    const bud = \(k.*?\n    \};","",js,flags=re.S)
r("chats: notes.map((x, i) => ({","chats: notes.map((x, i) => ({ ini: x[1][0],")
r("    return {\n      isSetup","    const v = {\n      isSetup")
i=js.rindex("    };\n  }\n}")
js=js[:i].rstrip().rstrip(",")+r'''
    };
    v.isHome = s.view === 'home'; v.isNotif = s.view === 'notif'; v.isSet = s.view === 'set';
    v.toHome = () => { this.want = 0; this.at = 0; set({ view: 'home', slide: 0 }); }; v.toSet = () => set({ view: 'set' }); v.toNotif = () => set({ view: 'notif' });
    v.mode = s.mode; v.appName = this.props.name ?? 'VOLT';
    for (const k of ['dark', 'light']) {
      const on = s.mode === k;
      Object.assign(v, { [k]: () => set({ mode: k }), [k + 'On']: on, [k + 'Ink']: on ? 'var(--solidInk)' : 'var(--dim)', [k + 'Bg']: on ? 'var(--solid)' : 'transparent' });
    }
    v.day = ['Minggu', 'Senin', 'Selasa', 'Rabu', 'Kamis', 'Jumat', 'Sabtu'][now.getDay()];
    v.date = now.getDate() + ' ' + ['Januari', 'Februari', 'Maret', 'April', 'Mei', 'Juni', 'Juli', 'Agustus', 'September', 'Oktober', 'November', 'Desember'][now.getMonth()];
    v.hasBat = any && sides; v.batInk = v.hasBat ? 'var(--accent)' : 'transparent'; v.budTop = v.hasBat ? '27px' : '42px';
    v.budL = s.L ? 'var(--text)' : 'var(--off)'; v.budR = s.R ? 'var(--text)' : 'var(--off)';
    const songs = {
      yt: [{ title: 'Jalan Pulang', artist: 'Lagu contoh 1', art: 'IMG_ROCKET', alt: 'Sampul album: roket saat senja', pos: '38%', now: '1.32', end: '4.03' }, { title: 'Kopi Pagi', artist: 'Lagu contoh 2', art: 'IMG_COFFEE', alt: 'Sampul album: secangkir kopi', pos: '6%', now: '0.12', end: '3.20' }],
      sp: [{ title: 'Lampu Kota', artist: 'Lagu contoh 3', art: 'IMG_HUBBLE', alt: 'Sampul album: foto galaksi', pos: '24%', now: '0.52', end: '3.41' }, { title: 'Langit Malam', artist: 'Lagu contoh 4', art: 'IMG_ROCKET', alt: 'Sampul album: roket saat senja', pos: '6%', now: '0.13', end: '3.36' }]
    };
    for (const k of ['yt', 'sp']) {
      const on = s.playing && s.app === k;
      v[k] = { ...songs[k][s.idx[k]], label: on ? 'Jeda' : 'Putar', icon: on ? 'M7 5h3.500v14H7zM13.500 5H17v14h-3.500z' : 'M7 4.500v15L19.500 12z', play: () => set({ app: k, playing: !on }), skip: () => set({ app: k, playing: true, idx: { ...s.idx, [k]: 1 - s.idx[k] } }) };
    }
    for (const i of [0, 1, 2]) { v['tabOn' + i] = s.slide === i; v['tabInk' + i] = s.slide === i ? 'var(--text)' : 'var(--dim)'; v['tab' + i] = () => this.slideTo(i); }
    const over = s.slide < 2, dk = s.mode === 'dark';
    v.tabHi = over || dk ? '#FFFFFF' : '#141517'; v.tabLo = over ? '#DCDCE0' : dk ? '#A9A9AE' : '#5C6066';
    v.canRead = notes.length > 0 && allowed; v.readAll = () => set({ read: 0 });
    v.drive = s.drive; v.driveTap = () => set({ drive: !s.drive, read: -1 });
    v.swSide = s.drive ? 'flex-end' : 'flex-start'; v.swBg = s.drive ? 'var(--solid)' : 'var(--line)'; v.swKnob = s.drive ? 'var(--solidInk)' : 'var(--dim)';
    return v;
  }
}'''
ROOT='<div class="app" data-mode="{{ mode }}" style="width: 390px; height: 844px; box-sizing: border-box; padding: 34px 16px 28px; background: var(--bg); color: var(--text); font-family: Figtree, \'Segoe UI\', sans-serif; font-size: 16px; line-height: 1.25; display: flex; flex-direction: column; gap: 12px; overflow: hidden">\n'
body=ROOT+setup+"\n"+home+notif+"\n"+sett+"\n</div>"
def build(ro,co,hu): return body,js.replace("IMG_ROCKET",ro).replace("IMG_COFFEE",co).replace("IMG_HUBBLE",hu)
def dc(*u):
    bo,j=build(*u)
    pr='{"start":{"editor":"enum","options":["kanan","kiri","keduanya","tersambung","putus","baca","notif","setelan","setup0","setup1","setup2","setup3","setup4","setup5","setup6"],"default":"kanan"},"mode":{"editor":"enum","options":["dark","light"],"default":"dark"},"name":{"editor":"text","default":"VOLT"},"$preview":{"width":390,"height":844}}'
    return f'<!doctype html>\n<html lang="id">\n<head>\n<meta charset="utf-8">\n<title>App mengemudi</title>\n<script src="./support.js"></script>\n</head>\n<body>\n<x-dc>\n<helmet>\n{mke.FONT}\n<style>\n{mke.CSS}\n</style>\n</helmet>\n{bo}\n</x-dc>\n<script type="text/x-dc" data-dc-script data-props=\'{pr}\'>\n{j}\n</script>\n</body>\n</html>\n'
def icon():
    def tile(bg,fg,sz): return f'<div style="width: {sz}px; height: {sz}px; border-radius: {sz*.27:.0f}px; background: {bg}; color: {fg}; display: flex; align-items: center; justify-content: center">{mark(round(sz*.56))}</div>'
    def half(bg,tx,a,c): return f'<div style="flex: 1 1 0; background: {bg}; color: {tx}; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 34px">{tile(a,c,168)}<div style="display: flex; flex-direction: column; align-items: center; gap: 8px; font-size: 14px; font-weight: 500">{tile(a,c,60)}{NAME}</div></div>'
    return '<div style="width: 390px; height: 844px; display: flex; flex-direction: column; overflow: hidden; font-family: Figtree, sans-serif">'+half("#E9EAEC","#141517","#0C0C0D","#FFFFFF")+half("#000000","#FFFFFF","#FFFFFF","#0C0C0D")+"</div>"
def icondc(): return f'<!doctype html>\n<html lang="id">\n<head>\n<meta charset="utf-8">\n<title>Ikon app</title>\n<script src="./support.js"></script>\n</head>\n<body>\n<x-dc>\n<helmet>\n{mke.FONT}\n<style>\nbody{{margin:0}}\n</style>\n</helmet>\n{icon()}\n</x-dc>\n<script type="text/x-dc" data-dc-script data-props=\'{{"$preview":{{"width":390,"height":844}}}}\'>\nclass Component extends DCLogic {{ renderVals() {{ return {{}}; }} }}\n</script>\n</body>\n</html>\n'
if __name__=="__main__":
    import json; bo,j=build("ph/rocket-sq.jpg","ph/coffee-c.jpg","ph/hubble_deep_field-c.jpg"); json.dump({"css":mke.CSS,"font":mke.FONT,"js":j,"body":bo,"icon":icon()},open("app.json","w"))
