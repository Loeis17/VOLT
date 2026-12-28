package id.driveapp.ujitombol;

import android.content.Context;

/** Colours for dark (default) and light mode. */
final class Palette {
    final boolean dark;
    final int bg, card, edge, raise, text, dim, off, line, tick, solid, solidInk;

    private Palette(boolean dark, int bg, int card, int edge, int raise, int text, int dim, int off, int line, int tick,
            int solid, int solidInk) {
        this.dark = dark;
        this.bg = bg;
        this.card = card;
        this.edge = edge;
        this.raise = raise;
        this.text = text;
        this.dim = dim;
        this.off = off;
        this.line = line;
        this.tick = tick;
        this.solid = solid;
        this.solidInk = solidInk;
    }

    static final Palette DARK = new Palette(true, 0xFF000000, 0xFF1B1B1D, 0xFF2A2A2D, 0xFF3A3A3F, 0xFFFFFFFF, 0xFFA9A9AE,
            0xFF56565B, 0xFF3A3A3E, 0xFF66666B, 0xFFFFFFFF, 0xFF0C0C0D);
    static final Palette LIGHT = new Palette(false, 0xFFE9EAEC, 0xFFFFFFFF, 0xFFE1E3E6, 0xFFE2E4E8, 0xFF141517, 0xFF5C6066,
            0xFFC3C6CB, 0xFFD9DBDF, 0xFFA3A7AD, 0xFF141517, 0xFFFFFFFF);

    static Palette get(Context c) { return c.getSharedPreferences("tampilan", 0).getBoolean("dark", true) ? DARK : LIGHT; }

    static void setDark(Context c, boolean dark) {
        c.getSharedPreferences("tampilan", 0).edit().putBoolean("dark", dark).apply();
    }

    static int mix(int a, int b, float t) {
        if (t <= 0) return a;
        if (t >= 1) return b;
        int out = 0;
        for (int s = 0; s <= 24; s += 8) {
            int x = a >>> s & 255, y = b >>> s & 255;
            out |= Math.round(x + (y - x) * t) << s;
        }
        return out;
    }
}
