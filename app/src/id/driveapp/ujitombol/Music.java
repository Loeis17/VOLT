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

/** The music app in use, read through notification access. */
final class Music {
    static final String SPOTIFY = "com.spotify.music";
    static final String YT_MUSIC = "com.google.android.apps.youtube.music";

    private static final long SKIP_MS = 4_000;
    private static int skipDir = 1;
    private static long skippedAt = -SKIP_MS;

    private Music() { }

    /** Record the press direction: 1 next song, -1 previous song. */
    static void skipped(int dir) {
        skipDir = dir;
        skippedAt = SystemClock.elapsedRealtime();
    }

    /** Direction of the latest song change. Without a press, such as when a song ends, it counts as forward. */
    static int direction() { return SystemClock.elapsedRealtime() - skippedAt < SKIP_MS ? skipDir : 1; }

    /**
     * Whether this app belongs to the music app on the card. YT Music has other versions with different package names, such as Morphe
     * (app.morphe.android.apps.youtube.music), which keep the same ending. Versions with an unrelated package name are recognized by app name.
     */
    static boolean same(Context c, String card, String pkg) {
        if (pkg.equals(card)) return true;
        if (!card.equals(YT_MUSIC)) return false;
        if (pkg.contains(".youtube.music")) return true;
        String name = Reader.appName(c, pkg).toLowerCase(Locale.ROOT);
        return name.contains("youtube music") || name.contains("yt music");
    }

    /** How to open the app on the card: the version that last played, then a non-stock version, then the stock one. null if there is none. */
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

    /** The app that is playing; otherwise the last one that still has a session. null if there is none or access is not granted. */
    static MediaController current(Context c) {
        MediaController idle = null;
        for (MediaController m : sessions(c)) {
            if (m.getPackageName().equals(c.getPackageName())) continue;
            if (playing(m)) return m;
            if (idle == null && m.getMetadata() != null) idle = m;
        }
        return idle;
    }

    /** The session of one music app, or null if that app has no song yet. */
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
            return Collections.emptyList(); // permission was just revoked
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

    /** Current song position, computed from the music app's last report. */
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
