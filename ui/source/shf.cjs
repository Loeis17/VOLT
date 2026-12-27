const {chromium}=require("/opt/node-tools/node_modules/playwright-core"),fs=require("fs");

(async()=>{const px={proxy:{server:process.env.HTTPS_PROXY}};
const b=await chromium.launch({executablePath:"/opt/pw-browsers/chromium/chrome-linux/chrome",...px}).catch(()=>chromium.launch({executablePath:"/usr/bin/google-chrome",...px}));
const c=await b.newContext({viewport:{width:390,height:844},deviceScaleFactor:2.5});
for(const q of [1,2,3]){const e=JSON.parse(fs.readFileSync("e"+q+".json"));const C=new Function("DCLogic",e.js+";return Component")(class{});for(const [n0,m,sl,rd] of [["e-dark","dark",0,-1],["e-light","light",0,-1],["e-dark-sp","dark",1,-1],["e-light-chat","dark",2,0]]){
const n=n0+q;const k=new C({start:m});k.props={start:m};k.state={slide:sl,read:rd};const v=k.renderVals();
fs.writeFileSync(n+".html",`<!doctype html><meta charset=utf-8>${e.font}<style>${e.css}</style>`+e.body.replace(/\{\{ (\w+) \}\}/g,(_,x)=>{if(!(x in v))console.log("MISSING",x);return typeof v[x]=="function"?"":v[x]}));
const p=await c.newPage();await p.goto("file:///home/user/g/"+n+".html");await p.waitForTimeout(1200);
await p.evaluate(i=>{const r=document.querySelector(".rail");r.scrollLeft=i*r.clientWidth},sl);await p.waitForTimeout(300);
console.log(n,await p.evaluate(()=>[[...document.fonts].filter(f=>f.status=="loaded").length,...[...document.querySelectorAll("div:not(.rail),section,button")].filter(e=>e.scrollWidth>e.clientWidth+1||e.scrollHeight>e.clientHeight+1).map(e=>e.tagName+":"+e.textContent.slice(0,20))]));
await p.screenshot({path:n+".png"})}}await b.close()})()
