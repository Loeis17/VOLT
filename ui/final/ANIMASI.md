# Animasi VOLT (picked by Loeis 2026-12-27: Cairan + Paralaks)

Reference: `/mnt/project-files/ui/source/motion.js` (`cairan`, `wave`, `press`, `words`, `place`, `go`, `drag`), video `ui/animasi/volt-cairan.mp4`; Paralaks is near the end of `volt-animasi.mp4`.
1 px = 1 dp on a 358 x 360 dp card. W = 358 (use the real card width). `dir` = +1 next, -1 previous. Unknown direction (song ended, changed in the music app): use +1.
Easings (cubic bezier / PathInterpolator): DEC .05,.7,.1,1 / STD .2,0,0,1 / ACC .3,0,.8,.15 / SOFT .42,0,.18,1 / OUT .22,.8,.2,1. Progress is always clamped to 0..1.

## Cairan (song change)

1. On press, at once, 180 ms DEC (p): old cover x = -dir*8*p dp, scale 1 + 0.05p. Old title and artist alpha 1 to 0.65. Hold there until the new song arrives. If nothing changes, ease back. A change without a press starts at step 2.
2. When the new cover is ready, total 800 ms, t from 0. p = SOFT(t/680), q = SOFT((t-110)/690).

Layers, bottom to top:
- Old cover: x = -dir*(8 + 50p) dp, scale 1.05, black overlay alpha 0.4p.
- Lead layer: BLURRED new cover, same dark gradient, clipped to wave(p, phase 0.6 + 2.6p).
- New cover, sharp, clipped to wave(q, phase 2.2 + 2.4q); picture x = dir*46*(1-q) dp, scale 1.14 - 0.14q. The dark gradient does not move or scale.
- Text and buttons are above and never clipped.

wave(p, phase), next = region to the RIGHT of the edge (previous: mirror x to W - x):
- E = W + 70 - (W + 140)*p
- amp = 44*sin(pi*p)
- edgeX(y) = E + amp*sin(y/62 + phase) + 0.45*amp*sin(y/27 - 1.4*phase), y in dp from the card top, a point every 8 dp.
- Region = edge points top to bottom, closed at x = W + 200. At p = 0 it is fully off the card, at p = 1 it covers it.

Blur: in the example the cover is scaled to 100 x 100, Gaussian radius 5, drawn stretched to the card. Make it once per cover off the main thread, no live blur.

Text, same t:
- Old title + artist: 120 ms ACC, x 0 to -dir*24 dp, alpha 0.65 to 0.
- New title: starts at 120 ms, x dir*44 to 0 in 380 ms DEC, alpha 0 to 1 in 200 ms linear. New artist: same, starts at 175 ms.
- Duration label: old fades out 0-150 ms, new in 200-400 ms.
- Progress bar empties to 0 in 260 ms STD, position label fades 200 ms.

Pressed again mid-way: jump to the end state of the running change, then start the new one.
Title before cover: text may run first, the wave waits for the cover (existing 600 ms cap). No cover: use the placeholder as the new cover.
Animations turned off in Android: 200 ms crossfade only.

## Paralaks (YT Music / Spotify / Chat)

pos = scroll position in pages (float), d = pageIndex - pos, |d| < 1:
- Page: x = d*W, clipped to its own bounds.
- Cover inside the page: extra x = -d*0.4*W, so it moves at 60% of the finger. No scaling needed, the gap stays outside the visible part.
- Title, bar, buttons (Chat: the list): extra x = +d*90 dp, alpha = max(0, 1 - 1.5*|d|).
- Tab names: colour blends with 1 - |i - pos|. The tab row itself stays still.
- Drag past the first or last page: 0.33 of the finger.
- Release: fling above 300 dp/s goes to the next page in that direction, otherwise the nearest one. Easing OUT. Fling duration = clamp(2.4 * distance / velocity, 240, 420) ms, otherwise 420 ms. Tab tapped: 420 ms STD.
- Touching during the settle takes over from the current position.

Smoothness on the phone is unmeasured. The heaviest part is two path clips with full-card bitmaps; drawing a path with a BitmapShader paint gives the same look with smooth edges. If frames drop, use a point every 16 dp first.
