package id.driveapp.ujitombol;

import android.content.Context;
import android.content.SharedPreferences;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Pilihan mesin, suara, dan kecepatan. Dipakai bersama oleh layar dan service. */
final class Voices {
    /** Mesin Samsung bisa menolak app lain sejak One UI 7, jadi mesin Google dipakai sebagai cadangan. */
    static final String GOOGLE = "com.google.android.tts";
    static final float[] SPEEDS = {0.85f, 1f, 1.15f, 1.3f, 1.5f};

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("suara", 0); }

    /** null berarti mesin bawaan HP. */
    static String engine(Context c) { return prefs(c).getString("engine", null); }

    static void setEngine(Context c, String pkg) {
        prefs(c).edit().putString("engine", pkg).remove("voice").apply();
    }

    static int speed(Context c) {
        return Math.max(0, Math.min(SPEEDS.length - 1, prefs(c).getInt("speed", 1)));
    }

    static void setSpeed(Context c, int i) { prefs(c).edit().putInt("speed", i).apply(); }
    static void setVoice(Context c, String name) { prefs(c).edit().putString("voice", name).apply(); }

    static void nextSpeed(Context c) {
        prefs(c).edit().putInt("speed", (speed(c) + 1) % SPEEDS.length).apply();
    }

    /** Nama suara bahasa Indonesia yang sudah ada di HP, tanpa yang butuh internet. */
    static List<String> indonesian(TextToSpeech tts) {
        List<String> names = new ArrayList<>();
        for (Voice v : all(tts)) {
            String lang = v.getLocale() == null ? "" : v.getLocale().getLanguage();
            if (!lang.equals(new Locale("in").getLanguage()) && !lang.equals("id") && !lang.equals("ind")) continue;
            if (v.isNetworkConnectionRequired()) continue;
            Set<String> f = v.getFeatures();
            if (f != null && f.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) continue;
            names.add(v.getName());
        }
        Collections.sort(names);
        return names;
    }

    /** Posisi suara terpilih, atau -1 bila masih suara bawaan. */
    static int chosen(Context c, List<String> names) { return names.indexOf(prefs(c).getString("voice", "")); }

    static void nextVoice(Context c, List<String> names) {
        if (names.isEmpty()) return;
        prefs(c).edit().putString("voice", names.get((chosen(c, names) + 1) % names.size())).apply();
    }

    /** @return false bila bahasa Indonesia tidak tersedia. */
    static boolean apply(Context c, TextToSpeech tts) {
        boolean ok = tts.setLanguage(new Locale("in", "ID")) >= TextToSpeech.LANG_AVAILABLE;
        String want = prefs(c).getString("voice", "");
        for (Voice v : all(tts)) if (v.getName().equals(want)) tts.setVoice(v);
        tts.setSpeechRate(SPEEDS[speed(c)]);
        return ok;
    }

    private static Set<Voice> all(TextToSpeech tts) {
        try {
            Set<Voice> v = tts.getVoices();
            if (v != null) return v;
        } catch (RuntimeException e) {
            // Sebagian mesin gagal saat ditanya daftar suara; pakai suara bawaannya.
        }
        return Collections.emptySet();
    }
}
