package id.driveapp.ujitombol;

import android.content.Context;
import android.content.SharedPreferences;

/** Volume button gestures chosen by the user. Two actions never share a gesture on the same button. */
final class Keys {
    static final int TAP = 0, DOUBLE = 1, HOLD = 2;
    enum Action { NONE, VOLUME, RAMP, SKIP, MESSAGE, STOP }

    private Keys() { }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("keys", 0); }

    /** Change song: DOUBLE or HOLD. */
    static int skip(Context c) { return prefs(c).getInt("skip", DOUBLE); }
    static void setSkip(Context c, int g) { prefs(c).edit().putInt("skip", g).apply(); }

    /** Repeat (up) and next message (down): TAP, DOUBLE, or HOLD. */
    static int message(Context c) { return prefs(c).getInt("message", TAP); }

    /** Stop all messages, always the down button: DOUBLE or HOLD. */
    static int stop(Context c) { return prefs(c).getInt("stop", HOLD); }

    /** On a conflict with stop, stop moves to the other gesture. */
    static void setMessage(Context c, int g) {
        int stop = g != stop(c) ? stop(c) : g == HOLD ? DOUBLE : HOLD;
        prefs(c).edit().putInt("message", g).putInt("stop", stop).apply();
    }

    /** On a conflict with messages, messages go back to a single press. */
    static void setStop(Context c, int g) {
        prefs(c).edit().putInt("stop", g).putInt("message", g == message(c) ? TAP : message(c)).apply();
    }

    static Action action(Context c, boolean reading, int dir, int g) {
        if (!reading) return g == skip(c) ? Action.SKIP : g == HOLD ? Action.RAMP : Action.VOLUME;
        if (g == message(c)) return Action.MESSAGE;
        if (g == stop(c) && dir < 0) return Action.STOP;
        if (g == TAP) return Action.VOLUME;
        // Holding up with no other meaning counts as a single press, so a slightly long press is not wasted.
        return g == HOLD && message(c) == TAP ? Action.MESSAGE : Action.NONE;
    }

    static boolean waitsForSecond(Context c, boolean reading, int dir) {
        return reading ? message(c) == DOUBLE || dir < 0 && stop(c) == DOUBLE : skip(c) == DOUBLE;
    }

    static String name(int g) { return g == TAP ? "Tekan" : g == DOUBLE ? "Tekan 2 kali" : "Tahan"; }
}
