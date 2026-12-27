# TWS card: charging case (Loeis's pick, 2026-12-27)

Pictures: `app-tws-normal.png`, `app-tws-peringatan.png`. Replaces the earbuds. Ring, battery number and text positions stay as in SPEC.md.

Icon: viewport 72 x 33, drawn at 81 x 37 dp, centred where the earbuds were (7 dp under the number). Flat fill.
- Lid (fill): `M19 14.5V13A10 10 0 0 1 29 3H43A10 10 0 0 1 53 13V14.5Z`
- Body with a hole for the light (fill, even-odd): `M19 16.5H53V20A10 10 0 0 1 43 30H29A10 10 0 0 1 19 20ZM36 19.7A1.8 1.8 0 1 0 36 23.3A1.8 1.8 0 1 0 36 19.7Z`
- Warning arcs (stroke 2.2, round caps, no fill): `M57.5 11.5A9.5 9.5 0 0 1 57.5 21.5M62 7.5A16.5 16.5 0 0 1 62 25.5M14.5 11.5A9.5 9.5 0 0 0 14.5 21.5M10 7.5A16.5 16.5 0 0 0 10 25.5`

| | Normal | Warning, dark mode | Warning, light mode |
|---|---|---|---|
| Card | as SPEC.md | #FFFFFF | #141517 |
| Case, arcs, number, text, ring | text colour | #0C0C0D | #FFFFFF |
| Ring track | as SPEC.md | #DDDEE1 | #3A3A3E |
| Ticks | as SPEC.md | #A9ABB0 | #66666B |
| Text | TWS tersambung, 500 | Cek earbud satunya, 600 | same |
| Arcs | hidden | shown | shown |

Motion: card colours crossfade 450 ms (.2,0,0,1), number and ring run to the new value in 500 ms. Arcs blink alpha 0.2 to 1 and back every 900 ms (sine). Animations off in Android: arcs stay solid. Not connected: grey case (off colour), no arcs, no number.
The light mode warning colours are the dark ones mirrored; only the dark version was rendered.
