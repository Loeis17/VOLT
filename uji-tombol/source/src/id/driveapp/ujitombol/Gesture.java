package id.driveapp.ujitombol;

/** Mengubah kejadian tombol mentah menjadi tekan, tekan 2 kali, atau tahan. Tanpa kelas Android supaya bisa diuji. */
final class Gesture {
    static final long HOLD_MS = 500;
    /** Batas menunggu tekanan kedua, dihitung sejak tombol dilepas. */
    static final long DOUBLE_MS = 350;
    /** Jeda antar kejadian yang lebih panjang dari ini berarti tekanan baru, walau sinyal lepas tidak datang. */
    static final long NEW_PRESS_MS = 700;

    interface Listener {
        /** @return true bila tombol ini punya arti untuk tekan 2 kali, sehingga satu tekanan harus menunggu dulu. */
        boolean onDown(int dir);
        void onShort(int dir);
        void onDouble(int dir);
        void onHold(int dir);
    }

    private final Listener listener;
    private int pressed, waiting;
    private boolean done, twice;
    private long start, last, released;
    /** Berapa kali tekanan baru datang padahal tekanan sebelumnya belum pernah dilaporkan lepas. */
    int missedReleases;

    Gesture(Listener listener) { this.listener = listener; }

    /** dir: 1 atas, -1 bawah, 0 dilepas. */
    void event(int dir, long now) {
        if (dir == 0) {
            int d = pressed;
            pressed = 0;
            if (d == 0 || done) return;
            if (now - start >= HOLD_MS) {
                listener.onHold(d);
            } else if (twice) {
                waiting = d;
                released = now;
            } else {
                listener.onShort(d);
            }
            return;
        }
        boolean repeat = pressed == dir && now - last <= NEW_PRESS_MS;
        last = now;
        if (repeat) { tick(now); return; }
        if (pressed != 0) missedReleases++;
        boolean second = waiting == dir && now - released < DOUBLE_MS;
        if (!second) flush();
        waiting = 0;
        pressed = dir;
        start = now;
        done = second;
        // Tekanan kedua memakai arti yang dikunci pada tekanan pertama, jadi onDown tidak dipanggil lagi.
        if (second) listener.onDouble(dir); else twice = listener.onDown(dir);
    }

    /** Dipanggil timer; memicu "tahan" selagi tombol ditekan, atau satu tekanan yang tidak disusul tekanan kedua. */
    void tick(long now) {
        if (pressed != 0 && !done && now - start >= HOLD_MS) {
            done = true;
            listener.onHold(pressed);
        }
        if (waiting != 0 && now - released >= DOUBLE_MS) flush();
    }

    private void flush() {
        int d = waiting;
        waiting = 0;
        if (d != 0) listener.onShort(d);
    }

    /** Kapan tick perlu dipanggil setelah kejadian ini. */
    static long timer(int dir) { return (dir == 0 ? DOUBLE_MS : HOLD_MS) + 10; }

    boolean isPressed(long now) { return pressed != 0 && now - last <= 5000; }
    boolean isBusy(long now) { return waiting != 0 || isPressed(now); }
}
