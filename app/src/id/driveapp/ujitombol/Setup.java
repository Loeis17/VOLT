package id.driveapp.ujitombol;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.LinkedHashMap;
import java.util.Map;

/** Choices made in the first setup. */
final class Setup {
    /** Apps offered in setup when installed; true means read aloud from the start. */
    private static final Map<String, Boolean> OFFER = new LinkedHashMap<>();
    static {
        OFFER.put("com.whatsapp", true);
        OFFER.put("com.whatsapp.w4b", true);
        OFFER.put("org.telegram.messenger", true);
        OFFER.put("jp.naver.line.android", true);
        OFFER.put("com.facebook.orca", true);
        OFFER.put("com.google.android.apps.messaging", true);
        OFFER.put("com.samsung.android.messaging", true);
        OFFER.put("com.google.android.gm", true);
        OFFER.put("com.google.android.calendar", true);
        OFFER.put("com.samsung.android.calendar", true);
        OFFER.put("com.grabtaxi.passenger", true);
        OFFER.put("com.gojek.app", true);
        OFFER.put("com.instagram.android", false);
        OFFER.put("com.shopee.id", false);
        OFFER.put("com.tokopedia.tkpd", false);
        OFFER.put("com.discord", false);
    }

    private Setup() { }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("setup", 0); }

    static boolean done(Context c) { return prefs(c).getBoolean("done", false); }
    static void finish(Context c) { prefs(c).edit().putBoolean("done", true).apply(); }

    static String address(Context c) { return prefs(c).getString("address", ""); }
    static String deviceName(Context c) { return prefs(c).getString("name", ""); }
    static void setDevice(Context c, String address, String name) {
        prefs(c).edit().putString("address", address).putString("name", name).apply();
    }

    static boolean auto(Context c) { return prefs(c).getBoolean("auto", true); }
    static void setAuto(Context c, boolean on) { prefs(c).edit().putBoolean("auto", on).apply(); }

    static boolean nameOnly(Context c) { return prefs(c).getBoolean("nameOnly", false); }
    static void setNameOnly(Context c, boolean on) { prefs(c).edit().putBoolean("nameOnly", on).apply(); }

    static boolean warnBud(Context c) { return prefs(c).getBoolean("warnBud", true); }
    static void setWarnBud(Context c, boolean on) { prefs(c).edit().putBoolean("warnBud", on).apply(); }

    /** Turned off by the user; lasts until the earbuds disconnect or the mode is turned on again. */
    static boolean paused(Context c) { return prefs(c).getBoolean("paused", false); }
    static void setPaused(Context c, boolean on) { if (paused(c) != on) prefs(c).edit().putBoolean("paused", on).apply(); }

    /** The chosen earbuds are connected but the mode is not on, for example because the app was just installed or closed by the system. */
    static boolean missedStart(Context c) {
        return !TestService.running && !paused(c) && startsWith(c, address(c))
                && Battery.earbuds(c) && Battery.level(c) != Battery.UNKNOWN;
    }

    /** Driving mode turns on and off together with these earbuds. */
    static boolean startsWith(Context c, String address) {
        return done(c) && auto(c) && !address.isEmpty() && address.equals(address(c));
    }

    /** Registers the offered apps that are installed, without changing existing choices. */
    static void offerApps(Context c) {
        for (Map.Entry<String, Boolean> e : OFFER.entrySet()) {
            if (c.getPackageManager().getLaunchIntentForPackage(e.getKey()) != null) {
                Reader.offer(c, e.getKey(), e.getValue());
            }
        }
    }
}
