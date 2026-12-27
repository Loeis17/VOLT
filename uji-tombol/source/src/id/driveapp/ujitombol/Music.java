package id.driveapp.ujitombol;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.SystemClock;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** App musik yang sedang dipakai, dibaca lewat izin akses notifikasi. */
final class Music {
    static final String SPOTIFY = "com.spotify.music";
    static final String YT_MUSIC = "com.google.android.apps.youtube.music";

    private static final long SKIP_MS = 4_000;
    private static int skipDir = 1;
    private static long skippedAt = -SKIP_MS;

    private Music() { }

    /** Catat arah pencetan: 1 lagu berikutnya, -1 lagu sebelumnya. */
    static void skipped(int dir) {
        skipDir = dir;
        skippedAt = SystemClock.elapsedRealtime();
    }

    /** Arah lagu yang baru berganti. Tanpa pencetan, misalnya lagu habis, dianggap maju. */
    static int direction() { return SystemClock.elapsedRealtime() - skippedAt < SKIP_MS ? skipDir : 1; }

    /**
     * Apakah app ini termasuk app musik di kartu. YT Music punya versi lain dengan nama paket berbeda, misalnya Morphe
     * (app.morphe.android.apps.youtube.music), yang tetap berakhiran sama. Versi dengan nama paket bebas dikenali dari nama appnya.
     */
    static boolean same(Context c, String card, String pkg) {
        if (pkg.equals(card)) return true;
        if (!card.equals(YT_MUSIC)) return false;
        if (pkg.contains(".youtube.music")) return true;
        String name = Reader.appName(c, pkg).toLowerCase(Locale.ROOT);
        return name.contains("youtube music") || name.contains("yt music");
    }

    /** Cara membuka app di kartu: versi yang terakhir memutar lagu, lalu versi selain bawaan, lalu yang bawaan. null bila tidak ada. */
    static Intent launcher(Context c, String card) {
        PackageManager pm = c.getPackageManager();
        Intent last = pm.getLaunchIntentForPackage(prefs(c).getString(card, card));
        if (last != null && prefs(c).contains(card)) return last;
        if (card.equals(YT_MUSIC)) {
            Intent all = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            for (ResolveInfo r : pm.queryIntentActivities(all, 0)) {
                String pkg = r.activityInfo.packageName;
                if (!pkg.equals(card) && same(c, card, pkg)) return pm.getLaunchIntentForPackage(pkg);
            }
        }
        return pm.getLaunchIntentForPackage(card);
    }

    static void remember(Context c, String card, String pkg) {
        if (!pkg.equals(prefs(c).getString(card, null))) prefs(c).edit().putString(card, pkg).apply();
    }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("musik", 0); }

    /** App yang sedang memutar; kalau tidak ada, app terakhir yang masih punya sesi. null bila tidak ada atau belum diizinkan. */
    static MediaController current(Context c) {
        MediaController idle = null;
        for (MediaController m : sessions(c)) {
            if (m.getPackageName().equals(c.getPackageName())) continue;
            if (playing(m)) return m;
            if (idle == null && m.getMetadata() != null) idle = m;
        }
        return idle;
    }

    /** Sesi milik satu app musik, atau null bila app itu belum punya lagu. */
    static MediaController of(Context c, String card) {
        MediaController idle = null;
        for (MediaController m : sessions(c)) {
            if (!same(c, card, m.getPackageName())) continue;
            if (playing(m)) return m;
            if (idle == null && m.getMetadata() != null) idle = m;
        }
        return idle;
    }

    private static List<MediaController> sessions(Context c) {
        if (!Listener.granted(c)) return Collections.emptyList();
        try {
            return c.getSystemService(MediaSessionManager.class).getActiveSessions(new ComponentName(c, Listener.class));
        } catch (SecurityException e) {
            return Collections.emptyList(); // izin baru saja dicabut
        }
    }

    static Bitmap cover(MediaMetadata d) {
        for (String key : new String[] {MediaMetadata.METADATA_KEY_ALBUM_ART, MediaMetadata.METADATA_KEY_ART,
                MediaMetadata.METADATA_KEY_DISPLAY_ICON}) {
            Bitmap b = d == null ? null : d.getBitmap(key);
            if (b != null) return b;
        }
        return null;
    }

    static long length(MediaMetadata d) { return d == null ? 0 : Math.max(0, d.getLong(MediaMetadata.METADATA_KEY_DURATION)); }

    /** Posisi lagu sekarang, dihitung dari laporan terakhir app musik. */
    static long position(PlaybackState s, long length) {
        if (s == null) return 0;
        long at = s.getPosition();
        if (s.getState() == PlaybackState.STATE_PLAYING && s.getLastPositionUpdateTime() > 0) {
            at += (long) ((SystemClock.elapsedRealtime() - s.getLastPositionUpdateTime()) * s.getPlaybackSpeed());
        }
        return Math.max(0, length > 0 ? Math.min(at, length) : at);
    }

    static boolean playing(MediaController m) {
        PlaybackState s = m.getPlaybackState();
        return s != null && (s.getState() == PlaybackState.STATE_PLAYING || s.getState() == PlaybackState.STATE_BUFFERING);
    }

    static String title(MediaController m) { return get(m, MediaMetadata.METADATA_KEY_TITLE); }
    static String artist(MediaController m) { return get(m, MediaMetadata.METADATA_KEY_ARTIST); }

    private static String get(MediaController m, String key) {
        MediaMetadata d = m.getMetadata();
        CharSequence s = d == null ? null : d.getText(key);
        return s == null ? "" : s.toString();
    }
}
