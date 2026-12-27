package id.driveapp.ujitombol;

import android.app.Notification;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Parcelable;
import android.service.notification.StatusBarNotification;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Mengubah notifikasi menjadi kalimat. Isinya hanya ada di memori, tidak pernah disimpan atau dicatat. */
final class Reader {
    /** Satu pesan: yang tampil di layar dan kalimat yang dibacakan. */
    static final class Note {
        final String app, from, text, spoken;

        Note(String app, String from, String text, String spoken) {
            this.app = app;
            this.from = from;
            this.text = text;
            this.spoken = spoken;
        }
    }

    private static final int MAX_CHARS = 300;
    /** Bacaan terakhir per notifikasi, karena app chat mengirim ulang notifikasi yang sama saat ada pesan baru. */
    private final Map<String, String> lastText = new HashMap<>();
    private final Map<String, Long> lastTime = new HashMap<>();

    /** @return pesan yang perlu dibacakan, atau null bila tidak ada yang baru. */
    Note read(Context c, StatusBarNotification sbn) {
        Notification n = sbn.getNotification();
        if (sbn.getPackageName().equals(c.getPackageName())) return null;
        if (sbn.isOngoing() || (n.flags & (Notification.FLAG_GROUP_SUMMARY | Notification.FLAG_FOREGROUND_SERVICE)) != 0) return null;
        String cat = n.category;
        if (Notification.CATEGORY_TRANSPORT.equals(cat) || Notification.CATEGORY_PROGRESS.equals(cat)
                || Notification.CATEGORY_SERVICE.equals(cat) || Notification.CATEGORY_CALL.equals(cat)) return null;

        boolean nameOnly = Setup.nameOnly(c);
        String app = appName(c, sbn.getPackageName());
        Parcelable[] raw = n.extras.getParcelableArray(Notification.EXTRA_MESSAGES);
        if (raw != null && raw.length > 0) return messages(app, sbn.getKey(), n, raw, nameOnly);
        String title = clean(n.extras.getCharSequence(Notification.EXTRA_TITLE));
        String text = clean(n.extras.getCharSequence(Notification.EXTRA_TEXT));
        String body = title.isEmpty() ? text : text.isEmpty() ? title : title + ". " + text;
        if (body.isEmpty() || body.equals(lastText.put(sbn.getKey(), body))) return null;
        if (nameOnly && !title.isEmpty()) return new Note(app, title, "", app + ". " + title);
        return new Note(app, title.isEmpty() ? app : title, text, app + ". " + body);
    }

    /** @return null bila tidak ada pesan baru di percakapan ini. */
    private Note messages(String app, String key, Notification n, Parcelable[] raw, boolean nameOnly) {
        String group = clean(n.extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE));
        Long seen = lastTime.get(key);
        long newest = seen == null ? 0 : seen;
        StringBuilder out = new StringBuilder(), shown = new StringBuilder();
        String before = "", first = "";
        for (int i = 0; i < raw.length; i++) {
            if (!(raw[i] instanceof Bundle)) continue;
            Bundle m = (Bundle) raw[i];
            long time = m.getLong("time");
            // Pertama kali terlihat: cukup pesan terakhir, supaya pesan lama tidak ikut dibacakan.
            boolean fresh = seen == null ? i == raw.length - 1 : time > seen;
            newest = Math.max(newest, time);
            String sender = clean(m.getCharSequence("sender"));
            String text = clean(m.getCharSequence("text"));
            if (!fresh || sender.isEmpty() || text.isEmpty()) continue; // tanpa pengirim berarti pesan dari kita sendiri
            if (nameOnly && sender.equals(before)) continue;
            if (first.isEmpty()) first = sender;
            // Di layar, nama hanya diulang untuk grup atau saat pengirimnya berganti.
            boolean named = !sender.equals(before) && !(group.isEmpty() && before.isEmpty());
            if (shown.length() > 0) shown.append('\n');
            if (nameOnly) shown.append(named ? sender + " mengirim pesan" : "Mengirim pesan");
            else shown.append(named ? sender + ": " : "").append(text);
            if (out.length() > 0) out.append(". ");
            if (nameOnly) out.append(sender).append(" mengirim pesan");
            else out.append(sender.equals(before) ? "" : sender + ". ").append(text);
            before = sender;
        }
        lastTime.put(key, newest);
        if (out.length() == 0) return null;
        return new Note(app, group.isEmpty() ? first : group, shown.toString(),
                app + ". " + (group.isEmpty() ? "" : "Grup " + group + ". ") + out);
    }

    static String clean(CharSequence s) {
        if (s == null) return "";
        String t = s.toString().replaceAll("https?://\\S+", "tautan").replaceAll("\\s+", " ").trim();
        return t.length() <= MAX_CHARS ? t : t.substring(0, MAX_CHARS) + ", dan seterusnya";
    }

    static String appName(Context c, String pkg) {
        PackageManager pm = c.getPackageManager();
        try {
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }

    // ---- App yang boleh dibacakan ----

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("app", 0); }

    /** Sebelum setup, app baru dibacakan sampai dimatikan. Setelah setup, hanya app pilihan yang dibacakan. */
    static boolean allowed(Context c, String pkg) {
        SharedPreferences p = prefs(c);
        if (!p.contains(pkg)) offer(c, pkg, !Setup.done(c));
        return p.getBoolean(pkg, false);
    }

    static void offer(Context c, String pkg, boolean on) {
        if (!prefs(c).contains(pkg)) prefs(c).edit().putBoolean(pkg, on).apply();
    }

    static void toggle(Context c, String pkg) { prefs(c).edit().putBoolean(pkg, !allowed(c, pkg)).apply(); }

    /** Nama app ke nama paket, urut abjad. */
    static Map<String, String> apps(Context c) {
        Map<String, String> m = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (String pkg : prefs(c).getAll().keySet()) {
            String name = appName(c, pkg);
            m.put(m.containsKey(name) ? name + " (" + pkg + ")" : name, pkg);
        }
        return m;
    }
}
