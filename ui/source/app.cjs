const {chromium}=require("/opt/node-tools/node_modules/playwright-core"),fs=require("fs");
const e=JSON.parse(fs.readFileSync("app.json"));const T0=new Date("2026-12-27T11:28:00").getTime();
const C=new Function("DCLogic","Date",e.js+";return Component")(class{constructor(p){this.props=p}},class extends Date{constructor(){super(T0)}});
const get=(o,k)=>k.split(".").reduce((a,x)=>a==null?a:a[x],o);const miss=new Set();
function ex(t,v){let o="";const re=/<sc-(if|for) ([^>]*)>/g;let m;let p=0;while((m=re.exec(t))){const k=m[1];o+=sub(t.slice(p,m.index),v);let d=1,q=re.lastIndex;const r2=new RegExp(`<(/?)sc-${k}\\b[^>]*>`,"g");r2.lastIndex=q;let n;while((n=r2.exec(t))){d+=n[1]?-1:1;if(!d)break}
const inner=t.slice(q,n.index);if(k=="if"){const x=get(v,/value="\{\{ (\S+) \}\}"/.exec(m[2])[1]);if(x)o+=ex(inner,v)}else{const a=/as="(\w+)"/.exec(m[2])[1];const L=get(v,/list="\{\{ (\S+) \}\}"/.exec(m[2])[1]);if(!L)miss.add(m[2]);for(const x of L||[])o+=ex(inner,{...v,[a]:x})}
p=re.lastIndex=r2.lastIndex}return o+sub(t.slice(p),v)}
const sub=(t,v)=>t.replace(/\{\{ ([\w.]+) \}\}/g,(_,k)=>{const x=get(v,k);if(x===undefined)miss.add(k);return typeof x=="function"?"":x});
(async()=>{const px={proxy:{server:process.env.HTTPS_PROXY}};const b=await chromium.launch({executablePath:"/opt/pw-browsers/chromium/chrome-linux/chrome",...px}).catch(()=>chromium.launch({executablePath:"/usr/bin/google-chrome",...px}));
const c=await b.newContext({viewport:{width:390,height:844},deviceScaleFactor:2.5});
const shots=process.argv[2]?JSON.parse(process.argv[2]):[..."0123456"].map(i=>["s"+i,{start:"setup"+i},{}]).concat([["set",{start:"setelan"},{}],["notif",{start:"notif"},{}],["home",{start:"kanan"},{}],["homeL",{start:"kanan",mode:"light"},{idx:{yt:1,sp:0}}],["white",{start:"kanan"},{white:1}],["baca",{start:"baca",mode:"light"},{}],["chat",{start:"kanan"},{slide:2}],["nobat",{start:"tersambung"},{slide:1}]]);
for(const [n,p,s] of shots){const k=new C(p);k.props=p;k.state={...s};const v=k.renderVals();if(s.white)v.yt.art="data:image/svg+xml,<svg xmlns='http://www.w3.org/2000/svg' width='9' height='9'><rect width='9' height='9' fill='white'/></svg>";
fs.writeFileSync("app-"+n+".html",`<!doctype html><meta charset=utf-8>${e.font}<style>${e.css}</style>`+(s.icon?e.icon:ex(e.body,v)));
const g=await c.newPage();await g.goto("file:///home/user/g/app-"+n+".html");await g.waitForTimeout(700);
const i=s.slide??(p.start=="baca"?2:0);await g.evaluate(i=>{const r=document.querySelector(".rail");if(r)r.scrollLeft=i*r.clientWidth},i);await g.waitForTimeout(200);
console.log(n,JSON.stringify(await g.evaluate(()=>[document.querySelector(".rail")?.clientHeight,...[...document.querySelectorAll("div:not(.rail),section,button")].filter(e=>e.scrollWidth>e.clientWidth+1||e.scrollHeight>e.clientHeight+2).map(e=>e.tagName+":"+e.textContent.trim().slice(0,20))])));
await g.screenshot({path:"app-"+n+".png"})}console.log("missing",[...miss]);await b.close()})()
