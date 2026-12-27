package id.driveapp.ujitombol;

import android.content.Context;
import android.os.Build;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Catatan hasil uji. Hanya diakses dari main thread. */
final class Results {
    static final int NEXT = 0, PREV = 1, SKIP = 2, REPEAT = 3, VOL = 4, STOP = 5, KINDS = 6;
    private static final String PREFS = "hasil";
    static int[] screenOff = new int[KINDS];
    static int viaMain, viaBackup, noRelease, screenOffTimes;
    static final List<String> lines = new ArrayList<>();
    static Runnable onChange;
    private static boolean loaded;

    static void load(Context c) {
        if (loaded) return;
        loaded = true;
        android.content.SharedPreferences p = c.getSharedPreferences(PREFS, 0);
        for (int i = 0; i < KINDS; i++) screenOff[i] = p.getInt("c" + i, 0);
        viaMain = p.getInt("main", 0);
        viaBackup = p.getInt("backup", 0);
        noRelease = p.getInt("norel", 0);
        screenOffTimes = p.getInt("off", 0);
        String s = p.getString("log", "");
        if (!s.isEmpty()) for (String l : s.split("\n")) lines.add(l);
    }

    static void log(Context c, String text) {
        load(c);
        lines.add(new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()) + "  " + text);
        while (lines.size() > 150) lines.remove(0);
        save(c);
    }

    static void clear(Context c) {
        screenOff = new int[KINDS];
        viaMain = viaBackup = noRelease = screenOffTimes = 0;
        lines.clear();
        save(c);
    }

    private static void save(Context c) {
        android.content.SharedPreferences.Editor e = c.getSharedPreferences(PREFS, 0).edit();
        for (int i = 0; i < KINDS; i++) e.putInt("c" + i, screenOff[i]);
        e.putInt("main", viaMain).putInt("backup", viaBackup).putInt("norel", noRelease).putInt("off", screenOffTimes);
        e.putString("log", join()).apply();
        if (onChange != null) onChange.run();
    }

    static String join() {
        StringBuilder b = new StringBuilder();
        for (String l : lines) b.append(l).append('\n');
        return b.toString();
    }

    static String summary() {
        return "Layar dimatikan: " + screenOffTimes + "x\n"
                + "Lagu berikutnya: " + screenOff[NEXT] + "x\n"
                + "Lagu sebelumnya: " + screenOff[PREV] + "x\n"
                + "Notifikasi berikutnya: " + screenOff[SKIP] + "x\n"
                + "Ulangi notifikasi: " + screenOff[REPEAT] + "x\n"
                + "Stop semua notifikasi: " + screenOff[STOP] + "x\n"
                + "Volume biasa: " + screenOff[VOL] + "x";
    }

    static String report() {
        return "HASIL UJI VOLT v0.9.8\n" + Build.MANUFACTURER + " " + Build.MODEL
                + ", Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                + "Saat layar mati:\n" + summary() + "\n"
                + "Jalur utama: " + viaMain + ", jalur cadangan: " + viaBackup
                + ", tanpa sinyal lepas: " + noRelease + "\n\n" + join();
    }
}
