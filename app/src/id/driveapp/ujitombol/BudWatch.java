package id.driveapp.ujitombol;

/**
 * Guesses from jumps in the battery level that the other earbud has turned on. Earbuds report only one number, so this is
 * likely, not certain, and invisible when both sides have a similar charge. Free of Android classes so it can be tested.
 */
final class BudWatch {
    enum Event { NONE, JOINED, LEFT }

    /** The number right after connecting is often still wrong. */
    static final long SETTLE_MS = 20_000;
    /**
     * The S18 reports in steps of 10%. Its battery life is unknown; assuming 4 to 7 hours, normal use drops
     * one step every 25 to 40 minutes. This is an estimate, not measured on the S18.
     * A faster drop, counted from the previous change or from connecting, is treated as suspicious.
     * The limit is loose on purpose: a false warning is better than silence.
     */
    static final long STEP_MS = 25 * 60_000;
    /** A drop this large in one go is never normal. */
    static final int DROP = 20;
    /** A rise from a nearly empty battery almost certainly means the earbuds were swapped on purpose. */
    static final int LOW = 20;
    /** The mark is cleared after this long, because the guess may be wrong. */
    static final long FORGET_MS = 10 * 60_000;

    private int known = Battery.UNKNOWN, before;
    private long connectedAt = -1, joinedAt = -1, steppedAt;
    private boolean dropped;

    boolean joined(long now) { return joinedAt >= 0 && now - joinedAt < FORGET_MS; }

    void reset() {
        connectedAt = joinedAt = -1;
        known = Battery.UNKNOWN;
    }

    /** Call regularly with the latest number, or UNKNOWN. */
    Event update(long now, boolean connected, int level) {
        if (!connected) {
            // A disconnect may mean the earbuds were swapped on purpose, so the old number is no longer compared.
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
            // The number is back to what it was: the other earbud is off again.
            if (dropped ? level < before : level > before) return Event.NONE;
            joinedAt = -1;
            return Event.LEFT;
        }
        if (level > last && last <= LOW) return Event.NONE;
        // A battery in use cannot go up.
        if (level < last && last - level < DROP && since >= STEP_MS) return Event.NONE;
        dropped = level < last;
        before = last;
        joinedAt = now;
        return Event.JOINED;
    }
}
