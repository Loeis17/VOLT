package id.driveapp.ujitombol;

/**
 * Menebak earbud satunya ikut menyala dari loncatan angka baterai. TWS hanya melaporkan satu angka, jadi ini kemungkinan,
 * bukan kepastian, dan tidak terlihat bila baterai kedua sisi mirip. Tanpa kelas Android supaya bisa diuji.
 */
final class BudWatch {
    enum Event { NONE, JOINED, LEFT }

    /** Angka sesaat setelah tersambung sering belum benar. */
    static final long SETTLE_MS = 20_000;
    /**
     * S18 melapor per 10%. Daya tahannya tidak diketahui; dengan perkiraan 4 sampai 7 jam, pemakaian biasa turun
     * satu tingkat tiap 25 sampai 40 menit. Angka ini perkiraan, belum diukur di S18.
     * Turun lebih cepat dari ini, dihitung dari perubahan sebelumnya atau sejak tersambung, dianggap mencurigakan.
     * Batasnya sengaja longgar: salah memperingatkan lebih baik daripada diam.
     */
    static final long STEP_MS = 25 * 60_000;
    /** Turun sebanyak ini sekaligus tidak pernah wajar. */
    static final int DROP = 20;
    /** Naik dari baterai yang hampir habis hampir pasti karena earbud sengaja ditukar. */
    static final int LOW = 20;
    /** Tanda dihapus setelah sekian lama, karena bisa saja tebakannya salah. */
    static final long FORGET_MS = 10 * 60_000;

    private int known = Battery.UNKNOWN, before;
    private long connectedAt = -1, joinedAt = -1, steppedAt;
    private boolean dropped;

    boolean joined(long now) { return joinedAt >= 0 && now - joinedAt < FORGET_MS; }

    void reset() {
        connectedAt = joinedAt = -1;
        known = Battery.UNKNOWN;
    }

    /** Panggil berkala dengan angka terbaru, atau UNKNOWN. */
    Event update(long now, boolean connected, int level) {
        if (!connected) {
            // Putus di tengah berarti earbud bisa saja sengaja ditukar, jadi angka lama tidak dibandingkan lagi.
            reset();
            return Event.NONE;
        }
        if (connectedAt < 0) connectedAt = steppedAt = now;
        if (level == Battery.UNKNOWN || now - connectedAt < SETTLE_MS) return Event.NONE;
        int last = known;
        known = level;
        if (last == Battery.UNKNOWN || last == level) return Event.NONE;
        long since = now - steppedAt;
        steppedAt = now;
        if (joined(now)) {
            // Angka kembali seperti semula: earbud satunya sudah mati lagi.
            if (dropped ? level < before : level > before) return Event.NONE;
            joinedAt = -1;
            return Event.LEFT;
        }
        if (level > last && last <= LOW) return Event.NONE;
        // Baterai yang sedang dipakai tidak bisa naik.
        if (level < last && last - level < DROP && since >= STEP_MS) return Event.NONE;
        dropped = level < last;
        before = last;
        joinedAt = now;
        return Event.JOINED;
    }
}
