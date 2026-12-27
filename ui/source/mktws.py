# Home screen with a TWS card that names no side, stepped by draw(ms) for the warning video.
import re,json,mke,mkapp,mkanim
b=mkanim.body; h=mkapp.home
rest=h[h.index('<section style="flex: 0 0 64px'):]
b=b[:b.index('<section aria-label="Pilihan animasi"')]+rest
b=re.sub(r'<header.*?</header>',lambda m:re.search(r'<header.*?</header>',h,re.S)[0],b,flags=re.S)
b=b.replace('flex: 0 0 360px','flex: 1 1 auto')
i=b.index('<section aria-label="Status TWS"') if '<section aria-label="Status TWS"' in b else b.rindex('<section',0,b.index('aria-label="Status TWS"'))
j=b.index('</section>',i)+10; card=b[i:j]
BUD=re.search(r'<path d="M10 2\.500C[^>]*></path>',card)[0]
s=card.index('<svg width="58"'); e=card.index('</svg>',s)+6
CASE='<path d="M19 14.5V13A10 10 0 0 1 29 3H43A10 10 0 0 1 53 13V14.500Z"></path><path fill-rule="evenodd" d="M19 16.500H53V20A10 10 0 0 1 43 30H29A10 10 0 0 1 19 20ZM36 19.700A1.800 1.800 0 1 0 36 23.300A1.800 1.800 0 1 0 36 19.700Z"></path>'
ARC='<path d="M57.500 11.500A9.500 9.500 0 0 1 57.500 21.500M62 7.500A16.500 16.500 0 0 1 62 25.500M14.500 11.500A9.500 9.500 0 0 0 14.500 21.500M10 7.500A16.500 16.500 0 0 0 10 25.500"></path>'
card=card[:s]+f'<svg width="81" height="37" viewBox="0 0 72 33" style="display: block"><g fill="var(--text)">{CASE}</g><g class="b2" fill="none" stroke="var(--text)" stroke-width="2.2" stroke-linecap="round">{ARC}</g></svg>'+card[e:]
card=card.replace('>80%<','><span class="pct">80</span>%<').replace('stroke-dasharray="80 200"','class="arc" stroke-dasharray="80 200"').replace('Kanan aktif</div>','<span class="n1" style="position:absolute;left:0;right:0;bottom:0">TWS tersambung</span><span class="n2" style="position:absolute;left:0;right:0;bottom:0;font-weight:600">Cek earbud satunya</span></div>')
assert 'n1' in card and 'arc' in card and 'pct' in card
card=card.replace("position: relative; display: flex; justify-content: center","height: 100%; position: relative; display: flex; justify-content: center",1)
assert "height: 100%; position" in card
lite=card.replace('<section','<section data-lite="1"',1).replace("height: 100%; position: relative","",1).replace('style="background','style="position:absolute;left:0;top:0;width:100%;height:100%;--card:#FFFFFF;--text:#0C0C0D;--line:#DDDEE1;--tick:#A9ABB0;--accent:#0C0C0D;color:#0C0C0D;background',1)
b=b[:i]+f'<div style="position: relative; display: grid">{card}{lite}</div>'+b[j:]
val=dict(appName="VOLT",darkBg="var(--solid)",darkInk="var(--solidInk)",lightBg="transparent",lightInk="var(--dim)",mode="dark",playLabel="Jeda",playIcon="M7 5h3.500v14H7zM13.500 5H17v14h-3.500z",drive="true",driveTap="",card="",swSide="flex-end",swBg="var(--solid)",swKnob="var(--solidInk)")
b=mkanim.img(b,lambda n:f"ph/a-{n}.jpg")
b=re.sub(r"\{\{ (\w+) \}\}",lambda m:val.get(m[1],""),b)
JS='''
const M_=new Motion(document.querySelector("[data-pager]").parentNode);
const $=(s)=>[...document.querySelectorAll(s)],cl=(x)=>Math.max(0,Math.min(1,x)),E=Motion.STD,sg=(t,a,d)=>E(cl((t-a)/d));
const CAP=[[0,"Kamu pakai satu earbud","Kiri atau kanan sama saja"],[2300,"Earbud satunya ikut menyala","Angka baterainya tiba-tiba berubah"],[4100,"\\u201CCek earbud satunya, sepertinya ikut menyala.\\u201D","VOLT bicara di TWS"],[8300,"Earbud satunya kamu matikan","Kartunya kembali normal"]];
function draw(t){
  const p=Math.round(80-20*sg(t,2500,500)+20*sg(t,8900,500)),on=sg(t,3000,450)*(1-sg(t,9300,450));
  $(".pct").forEach(e=>e.textContent=p);$(".arc").forEach(e=>e.setAttribute("stroke-dasharray",p+" 200"));
  
  const bl=.6+.4*Math.cos((t-3450)/900*2*Math.PI);
  $(".b2").forEach(e=>e.style.opacity=on*bl);
  $(".n1").forEach(e=>e.style.opacity=cl(1-2*on));$(".n2").forEach(e=>e.style.opacity=cl(2*on-1));
  $("[data-lite]").forEach(e=>e.style.opacity=on);
  $("[data-page='0'] [data-bar]").forEach(e=>e.style.width=(38+t/2430)+"%");const s=92+Math.floor(t/1000);$("[data-page='0'] [data-now]").forEach(e=>e.textContent=Math.floor(s/60)+"."+String(s%60).padStart(2,"0"));
  let k=0;CAP.forEach((c,i)=>{if(t>=c[0])k=i});const a=cl((t-CAP[k][0])/220)*(k<3?1-cl((t-CAP[k+1][0]+180)/180):1);
  cap.style.opacity=k||t>220?a:1;c1.textContent=CAP[k][1];c2.textContent=CAP[k][2];
  const v=k==2&&t<7700;$("#wv i").forEach((e,i)=>{e.style.height=(v?6+16*Math.abs(Math.sin(t/130+i*1.3)*Math.sin(t/310+i)):4)+"px"});wv.style.display=k==2?"flex":"none";
}'''
html=f'''<!doctype html><meta charset=utf-8>{mke.FONT}<style>{mke.CSS}
body{{margin:0;background:#000}}#cap{{position:absolute;left:0;top:844px;width:390px;height:136px;box-sizing:border-box;padding:14px 24px;text-align:center;color:#fff;font-family:Figtree;border-top:1px solid #3A3A3E;display:flex;flex-direction:column;justify-content:center;gap:6px}}
#c1{{font-size:21px;font-weight:600;line-height:1.25;text-wrap:balance}}#row{{display:flex;justify-content:center;align-items:center;gap:8px;font-size:16px;color:#A9A9AE}}#wv{{gap:3px;align-items:center;height:22px}}#wv i{{width:3px;border-radius:2px;background:#fff}}</style>
{b}<div id="cap"><div id="c1"></div><div id="row"><span id="wv"><i></i><i></i><i></i><i></i><i></i></span><span id="c2"></span></div></div><script>{mkanim.MO}
{JS}</script>'''
open("tws.html","w").write(html)
