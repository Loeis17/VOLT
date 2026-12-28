package id.driveapp.ujitombol;

/** Turns raw button events into a press, double press, or hold. Free of Android classes so it can be tested. */
final class Gesture {
    static final long HOLD_MS = 500;
    /** How long to wait for a second press, counted from the button release. */
    static final long DOUBLE_MS = 350;
    /** A gap between events longer than this means a new press, even if no release signal arrived. */
    static final long NEW_PRESS_MS = 700;

    interface Listener {
        /** @return true when a double press means something for this button, so a single press has to wait first. */
        boolean onDown(int dir);
        void onShort(int dir);
        void onDouble(int dir);
        void onHold(int dir);
    }

    private final Listener listener;
    private int pressed, waiting;
    private boolean done, twice;
    private long start, last, released;
    /** How many times a new press arrived although the previous one was never reported as released. */
    int missedReleases;

    Gesture(Listener listener) { this.listener = listener; }

    /** dir: 1 up, -1 down, 0 released. */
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
        // The second press uses the meaning locked in by the first, so onDown is not called again.
        if (second) listener.onDouble(dir); else twice = listener.onDown(dir);
    }

    /** Called by a timer; triggers "hold" while the button is down, or a single press that no second press followed. */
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

    /** When tick must be called after this event. */
    static long timer(int dir) { return (dir == 0 ? DOUBLE_MS : HOLD_MS) + 10; }

    boolean isPressed(long now) { return pressed != 0 && now - last <= 5000; }
    boolean isBusy(long now) { return waiting != 0 || isPressed(now); }
}
