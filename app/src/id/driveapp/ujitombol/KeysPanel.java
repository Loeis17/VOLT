package id.driveapp.ujitombol;

import android.annotation.SuppressLint;
import android.widget.LinearLayout;

/** Volume button cards in settings: gesture choices, then a summary of what they do. */
@SuppressLint("ViewConstructor")
final class KeysPanel extends LinearLayout {
    private static final String[] TWO = {"Tekan 2 kali", "Tahan"}, THREE = {"Tekan", "2 kali", "Tahan"};
    private final Screen s;
    private final LinearLayout music, reading;
    private Segments message, stop;

    KeysPanel(final Screen s) {
        super(s);
        this.s = s;
        setOrientation(VERTICAL);
        LinearLayout c = s.card();
        c.addView(s.label("Tombol saat musik", 19, s.p.text, 600));
        choice(c, "Ganti lagu", skip(s, new Runnable() { @Override public void run() { show(); } }));
        music = s.column();
        c.addView(music);
        addView(c);

        c = s.card();
        c.addView(s.label("Tombol saat pesan dibaca", 19, s.p.text, 600));
        message = new Segments(s, THREE, Keys.message(s), new Segments.Pick() {
            @Override public void at(int g) {
                Keys.setMessage(s, g);
                stop.select(Keys.stop(s) - 1);
                show();
            }
        });
        choice(c, "Ulangi dan pesan berikutnya", message);
        stop = new Segments(s, TWO, Keys.stop(s) - 1, new Segments.Pick() {
            @Override public void at(int i) {
                Keys.setStop(s, i + 1);
                message.select(Keys.message(s));
                show();
            }
        });
        choice(c, "Stop semua pesan", stop);
        reading = s.column();
        c.addView(reading);
        addView(c, s.box(-1, -2, 12));
        show();
    }

    /** Song change choice, also used in the setup practice. */
    static Segments skip(final Screen s, final Runnable after) {
        return new Segments(s, TWO, Keys.skip(s) - 1, new Segments.Pick() {
            @Override public void at(int i) {
                Keys.setSkip(s, i + 1);
                after.run();
            }
        });
    }

    private void choice(LinearLayout into, String title, Segments pick) {
        into.addView(s.label(title, 15, s.p.dim, 500), s.box(-1, -2, 14));
        into.addView(pick, s.box(-1, s.dp(58), 8));
    }

    private void show() {
        String skip = Keys.name(Keys.skip(s)), msg = Keys.name(Keys.message(s));
        music.removeAllViews();
        row(music, skip + " atas", "Lagu berikutnya");
        row(music, skip + " bawah", "Lagu sebelumnya");
        row(music, "Tekan", "Atur volume");
        if (Keys.skip(s) != Keys.HOLD) row(music, "Tahan", "Volume terus bergerak");
        reading.removeAllViews();
        row(reading, msg + " atas", "Ulangi");
        row(reading, msg + " bawah", "Pesan berikutnya");
        row(reading, Keys.name(Keys.stop(s)) + " bawah", "Stop semua");
        if (Keys.message(s) != Keys.TAP) row(reading, "Tekan", "Atur volume");
    }

    private void row(LinearLayout into, String gesture, String meaning) {
        LinearLayout r = s.row();
        r.addView(s.line(gesture, 16, s.p.dim, 400), s.share(-2, 0));
        r.addView(s.line(meaning, 16, s.p.text, 400));
        into.addView(r, s.box(-1, -2, into.getChildCount() == 0 ? 14 : 7));
    }
}
