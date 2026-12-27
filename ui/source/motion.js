class Motion {
  // One card: pages that follow the finger, and a deck of covers on each music page.
  constructor(card) {
    const q = (el, s) => [...el.querySelectorAll(s)];
    this.card = card; this.W = 358; this.pos = 0; this.page = 0; this.song = 'tumpuk'; this.swipe = 'paralaks'; this.slow = 1; this.dark = true; this.runs = {};
    this.pages = q(card, '[data-page]').map((el) => ({ el, cover: el.querySelector('[data-deck]'), body: el.querySelector('[data-body]'), dim: el.querySelector('[data-pagedim]') }));
    this.tabs = q(card, '[data-tab]');
    this.decks = this.pages.filter((p) => p.cover).map((p) => ({
      layers: q(p.el, '[data-song]').map((el) => ({ el, img: el.querySelector('[data-img]'), blur: el.querySelector('[data-blur]'), dim: el.querySelector('[data-dim]'), shade: el.children[2] })), deck: p.cover, extras: [],
      texts: q(p.el, '[data-text]').map((el) => ({ el, a: el.children[0], b: el.children[1], c: el.children[2] })),
      ring: p.el.querySelector('[data-ring]'), bar: p.el.querySelector('[data-bar]'), now: p.el.querySelector('[data-now]'), at: 0.38, i: 0, busy: false
    }));
    this.decks.forEach((d) => this.rest(d));
    this.drag(card.querySelector('[data-pager]'));
    this.place();
  }
  static bez(x1, y1, x2, y2) {
    const c = (a, b, t) => ((1 - 3 * b + 3 * a) * t + (3 * b - 6 * a)) * t * t + 3 * a * t;
    return (x) => { if (x <= 0) return 0; if (x >= 1) return 1; let lo = 0, hi = 1, t = x; for (let i = 0; i < 22; i++) { t = (lo + hi) / 2; if (c(x1, x2, t) < x) lo = t; else hi = t; } return c(y1, y2, t); };
  }
  still() { return matchMedia('(prefers-reduced-motion: reduce)').matches; }
  clock() { return performance.now(); }
  run(key, ms, draw, done) {
    this.stop(key);
    const r = this.runs[key] = { from: this.clock() };
    const step = () => {
      if (this.runs[key] !== r) return;
      const t = Math.min(ms, (this.clock() - r.from) / this.slow);
      draw(t);
      if (t < ms) r.id = requestAnimationFrame(step); else { delete this.runs[key]; if (done) done(); }
    };
    step();
  }
  stop(key) { const r = this.runs[key]; if (r) { cancelAnimationFrame(r.id); delete this.runs[key]; } }

  // ---- song change
  rest(d) {
    d.busy = false; d.extras.forEach((e) => e.remove()); d.extras = [];
    d.layers.forEach((l, j) => { const on = j === d.i; Object.assign(l.el.style, { visibility: on ? 'visible' : 'hidden', zIndex: on ? 1 : 0, transform: 'none', opacity: 1, clipPath: 'none', boxShadow: 'none' }); l.img.style.transform = 'none'; l.img.style.transformOrigin = ''; l.shade.style.opacity = 1; l.blur.style.transform = 'none'; l.blur.style.opacity = 0; l.dim.style.opacity = 0; });
    d.texts.forEach((x, j) => { x.el.style.visibility = j === d.i ? 'visible' : 'hidden'; for (const e of [x.a, x.b, x.c]) { e.style.transform = 'none'; e.style.opacity = 1; } });
    d.ring.style.opacity = 0;
    d.bar.style.width = d.at * 100 + '%';
    d.now.style.opacity = 1; if (!d.at) d.now.textContent = '0.00';
  }
  skip(k, dir) {
    const d = this.decks[k], n = d.layers.length;
    if (d.busy) { this.stop('song' + k); d.i = d.to; d.at = 0; this.rest(d); }
    d.busy = true; d.to = (d.i + dir + n) % n;
    const style = this.still() ? 'pudar' : this.song, A = d.layers[d.i], B = d.layers[d.to], S = d.texts[d.i], T = d.texts[d.to], from = d.at;
    // The music app needs a moment: the old song reacts at once, the new one enters when it is ready.
    const WAIT = 240, ms = { geser: 560, tumpuk: 520, fokus: 640, riak: 620, piringan: 860, kubus: 760, cairan: 800, papan: 640, pudar: 200 }[style];
    this.run('song' + k, WAIT, (t) => { this.press(style, dir, Motion.DEC(t / 180), A, S, d, t); }, () => {
      B.el.style.visibility = T.el.style.visibility = 'visible';
      this.run('song' + k, ms, (t) => { this[style](t, dir, A, B, d); this.words(style, t, dir, S, T); d.bar.style.width = from * (1 - Motion.STD(t / 260)) * 100 + '%'; if (from) d.now.style.opacity = 1 - Math.min(1, t / 200); }, () => { d.i = d.to; d.at = 0; this.rest(d); });
    });
  }
  press(style, dir, p, A, S, d, t) {
    if (style === 'piringan') { this.disc(d, A, 0, Motion.STD(t / 230), 0, -dir * 40 * p); S.a.style.opacity = S.b.style.opacity = 1 - p; return; }
    if (style === 'kubus') this.face(A, -dir * 5 * p, 0);
    if (style === 'cairan') A.img.style.transform = `translateX(${-dir * 8 * p}px) scale(${1 + 0.05 * p})`;
    if (style === 'papan') A.dim.style.opacity = 0.15 * p;
    if (style === 'geser') A.el.style.transform = `translateX(${-dir * 14 * p}px)`;
    if (style === 'tumpuk') A.el.style.transform = dir > 0 ? `translateX(${-12 * p}px) rotate(${-1.6 * p}deg)` : `scale(${1 - 0.03 * p})`;
    if (style === 'fokus') { A.blur.style.opacity = 0.45 * p; A.img.style.transform = A.blur.style.transform = `scale(${1 + 0.03 * p})`; }
    if (style === 'riak') this.circle(d, dir, 30 + 14 * p, 0.55 * p);
    S.a.style.opacity = S.b.style.opacity = 1 - 0.35 * p;
  }
  words(style, t, dir, S, T) {
    const disc = style === 'piringan'; if (disc) { t -= 400; dir = -1; }
    const up = style === 'fokus' || style === 'papan' || disc, still = style === 'pudar', out = Motion.ACC(t / 120), ax = up ? 'Y' : 'X', s = up ? (style === 'papan' ? -dir : 1) : dir;
    S.a.style.opacity = S.b.style.opacity = disc ? 0 : 0.65 * (1 - out);
    if (!still) S.a.style.transform = S.b.style.transform = `translate${ax}(${-s * (up ? 10 : 24) * out}px)`;
    S.c.style.opacity = 1 - Math.min(1, t / 150); T.c.style.opacity = Math.max(0, Math.min(1, (t - 200) / 200));
    [[T.a, 120], [T.b, 175]].forEach(([e, wait]) => { const p = (t - wait) / 380; e.style.opacity = Math.max(0, Math.min(1, still ? t / 200 : (t - wait) / 200)); if (!still) e.style.transform = `translate${ax}(${s * (up ? 18 : 44) * (1 - Motion.DEC(p))}px)`; });
  }
  geser(t, dir, A, B) {
    const p = Motion.OUT(t / 560), W = this.W;
    A.el.style.transform = `translateX(${-dir * (14 + (0.32 * W - 14) * p)}px)`; A.dim.style.opacity = 0.55 * p;
    B.el.style.zIndex = 2; B.el.style.transform = `translateX(${dir * W * (1 - p)}px)`; B.el.style.boxShadow = '0 0 36px rgba(0, 0, 0, 0.7)';
    B.img.style.transform = `translateX(${-dir * 0.3 * W * (1 - p)}px)`;
  }
  tumpuk(t, dir, A, B) {
    const W = this.W, p = Motion.STD(t / 520), q = Motion.DEC(t / 520);
    const top = dir > 0 ? A : B, low = dir > 0 ? B : A, away = dir > 0 ? p : 1 - q, deep = dir > 0 ? 1 - q : p;
    const x0 = dir > 0 ? 12 : 0, r0 = dir > 0 ? 1.6 : 0, s0 = dir > 0 ? 0 : 0.03;
    top.el.style.zIndex = 2; low.el.style.zIndex = 1; top.el.style.boxShadow = '0 10px 40px rgba(0, 0, 0, 0.75)';
    top.el.style.transform = `translate(${-(x0 + (1.2 * W - x0) * away)}px, ${26 * away}px) rotate(${-(r0 + (11 - r0) * away)}deg)`;
    low.el.style.transform = `scale(${1 - s0 - (0.14 - s0) * deep})`; low.dim.style.opacity = 0.65 * deep;
  }
  fokus(t, dir, A, B) {
    const a = Motion.STD(t / 330), mix = Math.max(0, Math.min(1, (t - 110) / 200)), b = Motion.DEC((t - 110) / 530);
    A.img.style.transform = A.blur.style.transform = `scale(${1.03 + 0.13 * a})`; A.blur.style.opacity = 0.45 + 0.55 * Math.min(1, t / 130);
    B.el.style.zIndex = 2; B.el.style.opacity = mix; B.img.style.transform = B.blur.style.transform = `scale(${1.16 - 0.16 * b})`;
    B.blur.style.opacity = 1 - Motion.STD((t - 200) / 380);
  }
  circle(d, dir, r, a) { const x = this.origin(dir); Object.assign(d.ring.style, { left: x[0] - r + 'px', top: x[1] - r + 'px', width: 2 * r + 'px', height: 2 * r + 'px', opacity: a }); }
  origin(dir) { return [179 + (dir || 0) * 98, 308]; }
  riak(t, dir, A, B, d) {
    const p = Motion.STD(t / 620), x = this.origin(dir), far = Math.hypot(Math.max(x[0], this.W - x[0]), x[1]) + 4, r = 44 + (far - 44) * p;
    B.el.style.zIndex = 2; B.el.style.clipPath = `circle(${r}px at ${x[0]}px ${x[1]}px)`; B.img.style.transform = `scale(${1.22 - 0.22 * Motion.OUT(t / 620)})`;
    A.dim.style.opacity = 0.35 * p; this.circle(d, dir, r, 0.55 * (1 - p));
  }
  extra(d, node, z) { Object.assign(node.style, { visibility: 'visible', zIndex: z }); d.deck.append(node); d.extras.push(node); return node; }

  // Piringan: the cover closes into a record, keeps turning until the next song is ready, then opens again.
  disc(d, L, x, closed, open, turn) {
    const CX = 179, CY = 146, far = Math.hypot(179, 212) + 4, c = closed * (1 - open), r = far + (82 - far) * c;
    if (!L.rec || !L.rec.isConnected) {
      const e = document.createElement('div');
      e.style.cssText = `position:absolute;left:${CX - 106}px;top:${CY - 106}px;width:212px;height:212px;border-radius:50%;background:conic-gradient(from 20deg,rgba(255,255,255,0) 0 8%,rgba(255,255,255,.2) 13%,rgba(255,255,255,0) 19% 57%,rgba(255,255,255,.2) 63%,rgba(255,255,255,0) 69%),repeating-radial-gradient(circle,#1d1d1f 0 1.5px,#101011 1.5px 4px)`;
      L.rec = this.extra(d, e, 1);
    }
    L.rec.style.opacity = Math.min(1, closed * 1.6); L.rec.style.transform = `translateX(${x}px)`;
    L.el.style.zIndex = 2; L.el.style.transform = `translateX(${x}px)`; L.el.style.clipPath = `circle(${r}px at ${CX}px ${CY}px)`;
    L.img.style.transformOrigin = `${CX}px ${CY}px`; L.img.style.transform = `rotate(${turn}deg) scale(${Math.min(1, Math.max(0.64, r / 144))})`; L.shade.style.opacity = 1 - 0.75 * c;
  }
  piringan(t, dir, A, B, d) {
    const q = Motion.ACC(t / 330), p = Motion.DEC((t - 130) / 420);
    this.disc(d, A, -dir * 320 * q, 1, 0, -dir * (40 + 160 * q));
    this.disc(d, B, dir * 320 * (1 - p), 1, Motion.STD((t - 420) / 440), dir * 220 * (1 - p));
  }

  // Kubus: both covers are sides of one box.
  face(L, a, dim, s = 1) { L.el.style.transform = `perspective(900px) scale(${s}) translateZ(-179px) rotateY(${a}deg) translateZ(179px)`; L.el.style.zIndex = Math.abs(a) < 45 ? 2 : 1; L.dim.style.opacity = dim; }
  kubus(t, dir, A, B) {
    const p = Motion.SOFT(t / 760), a = 5 + 85 * p, s = 1 - 0.14 * Math.sin(Math.PI * p);
    this.face(A, -dir * a, 0.7 * p, s); this.face(B, dir * (90 - a), 0.7 * (1 - p), s);
  }

  // Cairan: the new cover floods in with a wavy edge; its own blurred colours run ahead.
  wave(p, dir, phase) {
    const W = this.W, E = W + 70 - (W + 140) * p, amp = 44 * Math.sin(Math.PI * Math.max(0, Math.min(1, p))), X = (x) => (dir > 0 ? x : W - x).toFixed(1), pts = [];
    for (let y = 0; y <= 360; y += 8) pts.push(`L${X(E + amp * Math.sin(y / 62 + phase) + amp * 0.45 * Math.sin(y / 27 - phase * 1.4))} ${y}`);
    return `path("M${X(W + 200)} 0 ${pts.join(' ')} L${X(W + 200)} 360 Z")`;
  }
  cairan(t, dir, A, B, d) {
    if (!d.extras.length) this.extra(d, B.el.cloneNode(true), 2).querySelector('[data-blur]').style.opacity = 1;
    const p = Motion.SOFT(t / 680), q = Motion.SOFT((t - 110) / 690);
    d.extras[0].style.clipPath = this.wave(p, dir, 0.6 + 2.6 * p); B.el.style.zIndex = 3; B.el.style.clipPath = this.wave(q, dir, 2.2 + 2.4 * q);
    A.img.style.transform = `translateX(${-dir * (8 + 50 * p)}px) scale(1.05)`; A.dim.style.opacity = 0.4 * p;
    B.img.style.transform = `translateX(${dir * 46 * (1 - q)}px) scale(${1.14 - 0.14 * q})`;
  }

  // Papan: a split-flap board. Next falls down, previous flips up.
  papan(t, dir, A, B, d) {
    const top = 'inset(0 0 50% 0 round 20px 20px 0 0)', low = 'inset(50% 0 0 0 round 0 0 20px 20px)', on = dir > 0;
    if (!d.extras.length) { this.extra(d, A.el.cloneNode(true), 3).style.clipPath = on ? top : low; this.extra(d, B.el.cloneNode(true), 3).style.clipPath = on ? low : top; }
    const [f, g] = d.extras, a = 90 * Math.min(1, Math.pow(t / 270, 1.9)), u = Math.max(0, Math.min(1, (t - 270) / 370)), b = u < 0.55 ? 90 * (1 - Math.pow(u / 0.55, 1.7)) : 7 * Math.sin(Math.PI * (u - 0.55) / 0.45), s = on ? -1 : 1;
    const lay = (e, ang, shade, show) => { e.style.visibility = show ? 'visible' : 'hidden'; e.style.transform = `perspective(900px) rotateX(${ang}deg)`; e.querySelector('[data-dim]').style.opacity = shade; };
    A.el.style.zIndex = 2; A.el.style.clipPath = on ? low : top; B.el.style.zIndex = 1;
    lay(f, s * a, 0.15 + 0.5 * a / 90, t < 270); lay(g, -s * b, 0.6 * b / 90, t >= 270);
    A.dim.style.opacity = 0.15 + 0.5 * Math.min(1, t / 470); B.dim.style.opacity = 0.55 * (1 - Math.min(1, t / 300));
  }
  pudar(t, dir, A, B) { B.el.style.zIndex = 2; B.el.style.opacity = t / 200; }

  // ---- swipe between YT Music, Spotify and Chat
  place() {
    const W = this.W, deep = this.swipe === 'kedalaman';
    this.pages.forEach((p, i) => {
      const d = i - this.pos, off = Math.abs(d) >= 1, back = deep && d < 0;
      p.el.style.visibility = off ? 'hidden' : 'visible';
      p.el.style.transform = back ? `translateX(${d * W * 0.22}px) scale(${1 + 0.12 * d})` : `translateX(${d * W}px)`;
      p.el.style.boxShadow = deep && d > 0 ? '0 0 40px rgba(0, 0, 0, 0.7)' : 'none';
      p.el.style.borderRadius = deep && d ? '20px' : '0';
      p.dim.style.opacity = back ? -0.6 * d : 0;
      if (p.cover) p.cover.style.transform = deep ? 'none' : `translateX(${-d * 0.4 * W}px)`;
      p.body.style.transform = deep ? 'none' : `translateX(${d * 90}px)`;
      p.body.style.opacity = deep ? 1 : Math.max(0, 1 - 1.5 * Math.abs(d));
    });
    const c = Math.max(0, Math.min(1, this.pos - 1)), mix = (a, b, t) => a.map((v, i) => Math.round(v + (b[i] - v) * t));
    const hi = this.dark ? [255, 255, 255] : mix([255, 255, 255], [20, 21, 23], c), lo = mix([220, 220, 224], this.dark ? [169, 169, 174] : [92, 96, 102], c);
    this.tabs.forEach((el, i) => { el.style.color = `rgb(${mix(lo, hi, Math.max(0, 1 - Math.abs(i - this.pos)))})`; });
  }
  go(to, v) {
    this.page = to = Math.max(0, Math.min(this.pages.length - 1, to));
    const from = this.pos; if (from === to) return this.place();
    const ease = v === undefined ? Motion.STD : Motion.OUT;
    const ms = this.still() ? 1 : v ? Math.max(240, Math.min(420, Math.abs(to - from) * this.W / Math.abs(v) * 2.4)) : 420;
    this.run('page', ms, (t) => { this.pos = from + (to - from) * ease(t / ms); this.place(); });
  }
  drag(el) {
    let id = null, x0 = 0, y0 = 0, last = 0, on = false, v = 0, at = 0;
    el.addEventListener('pointerdown', (e) => { id = e.pointerId; x0 = last = e.clientX; y0 = e.clientY; at = e.timeStamp; v = 0; on = !!this.runs.page; if (on) this.stop('page'); this.k = el.getBoundingClientRect().width / this.W || 1; });
    const move = (e) => {
      if (e.pointerId !== id) return;
      const dx = e.clientX - x0;
      if (!on) { if (Math.abs(dx) < 8 || Math.abs(dx) < Math.abs(e.clientY - y0)) return; on = true; last = e.clientX; try { el.setPointerCapture(id); } catch (x) {} }
      const step = (e.clientX - last) / this.k, dt = Math.max(1, e.timeStamp - at); last = e.clientX; at = e.timeStamp; v = 0.6 * (step / dt) + 0.4 * v;
      const past = this.pos < 0 || this.pos > this.pages.length - 1; this.pos -= step / this.W * (past ? 0.33 : 1); this.place(); this.moved = true;
    };
    const up = (e) => { if (e.pointerId !== id) return; id = null; if (!on) return; on = false; const fling = Math.abs(v) > 0.3; this.go(fling ? (v < 0 ? Math.floor(this.pos) + 1 : Math.ceil(this.pos) - 1) : Math.round(this.pos), fling ? v : 0); setTimeout(() => { this.moved = false; }, 0); };
    el.addEventListener('pointermove', move); el.addEventListener('pointerup', up); el.addEventListener('pointercancel', up);
    el.addEventListener('click', (e) => { if (this.moved) { e.stopPropagation(); e.preventDefault(); } }, true);
    el.addEventListener('dragstart', (e) => e.preventDefault());
  }
  end() { Object.keys(this.runs).forEach((k) => this.stop(k)); }
}
Motion.DEC = Motion.bez(0.05, 0.7, 0.1, 1); Motion.STD = Motion.bez(0.2, 0, 0, 1); Motion.ACC = Motion.bez(0.3, 0, 0.8, 0.15); Motion.SOFT = Motion.bez(0.42, 0, 0.18, 1); Motion.OUT = Motion.bez(0.22, 0.8, 0.2, 1);
