# VOLT, final UI (Loeis approved 2026-12-27: "yes, now build smooth ya")
Source of truth: `../source/App.dc.html` (generator `../source/mkapp.py` + `mke.py` + `mk.py`; icon `../source/IkonApp.dc.html`). Pictures of every screen are in this folder. Files named v1 to v3, `Gaya*`, `Sampul*`, `Main*`, `Beranda*` are history.

Units: artboard is 390 x 844; read px as dp for heights and text, let widths stretch.

## Colours (dark is default, light is chosen with the moon/sun button)
| role | dark | light |
|---|---|---|
| background | #000000 | #E9EAEC |
| card | #1B1B1D | #FFFFFF |
| card edge, 1dp | #2A2A2D inside | #E1E3E6 outside |
| raised (avatar, unselected button) | #3A3A3F | #E2E4E8 |
| text | #FFFFFF | #141517 |
| dim text | #A9A9AE | #5C6066 |
| inactive earbud | #56565B | #C3C6CB |
| track / switch off | #3A3A3E | #D9DBDF |
| gauge ticks | #66666B | #A3A7AD |
| accent, gauge arc | #FFFFFF | #141517 |
| filled button / its ink | #FFFFFF / #0C0C0D | #141517 / #FFFFFF |

Font: Figtree 400/500/600 (OFL, bundle it).

## Home, top to bottom (side padding 16, gap 12, content below the status bar and above the nav bar)
- Header 48: moon/sun pill (two 44 x 40 halves, radius 20, padding 4), "VOLT" 19/600 centred, settings circle 48.
- Two cards, height 166, radius 20, not pressable. Date: day 16/500 dim, time 54/500, date 16/500. TWS: arc of 220 degrees, radius 68, stroke 2.5, 31 ticks, battery 27/600, two buds (off side grey), label 15/500.
- Battery unknown: no number, no arc fill, buds centred (`tanpa-baterai.png`). Side unknown: both buds lit, "Tersambung". Do not invent a side or a percentage.
- Music card, radius 20, takes the remaining height (360 here). Tabs YT Music / Spotify / Chat 16/600 on top of it, page swipes horizontally; default YT Music. Nothing here controls volume.
  - Cover fills the card, centre crop. Black overlay by height: 0% .70, 13% .62, 26% .10, 34% .12, 49% .62, 66% .80, 100% .90. Text on it is always white, in light mode too (checked against a pure white cover).
  - Title 26/600 one line with ellipsis, artist 16 #EDEDEF, progress 3dp, times 13, play 68 circle white with black icon, previous/next 60 touch area.
- Chat: rows 72 (avatar 46), tap reads that one; "Bacakan semua" 58 high. While reading: app, "1 dari 3", sender 26/600, text 19, then Ulangi / Stop / Berikutnya 68 high.
- "Mode mengemudi" row 64 with switch 48 x 30.
- Four shortcuts 96 high, radius 18: WhatsApp, Discord, Maps, Telepon.

## Other screens
Settings opens from the header circle; "App yang dibacakan" opens from settings; back returns one level. No bottom navigation. Setup keeps the seven steps already approved, new look only.

## Not designed yet, use judgement in the same style
No cover art: plain card colour, normal theme text. Music app without an active session: same card with one filled button "Buka YT Music" / "Buka Spotify".

## Motion (suggestion, not shown to Loeis)
"Smooth" was Loeis's word. Card pages follow the finger and settle in about 250 ms; tab text colour follows the page; cover changes crossfade in about 200 ms; theme change crossfades in about 200 ms; switches 150 ms; screens slide 250 ms. Decode covers off the main thread at card size. Respect the system "remove animations" setting.

## Samples, do not ship
Song names, messages, 80% and the rocket, coffee and galaxy photos. App icons are from simple-icons.
