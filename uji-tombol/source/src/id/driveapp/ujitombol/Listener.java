package id.driveapp.ujitombol;

import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/** Menerima notifikasi HP. Hanya diteruskan selagi app sedang berjalan. */
public class Listener extends NotificationListenerService {
    static boolean connected;

    static boolean granted(Context c) {
        String all = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
        if (all == null) return false;
        ComponentName me = new ComponentName(c, Listener.class);
        for (String s : all.split(":")) if (me.equals(ComponentName.unflattenFromString(s))) return true;
        return false;
    }

    @Override public void onListenerConnected() { connected = true; }
    @Override public void onListenerDisconnected() { connected = false; }

    @Override public void onNotificationPosted(StatusBarNotification sbn, RankingMap map) {
        TestService s = TestService.instance;
        if (s == null) return;
        Ranking r = new Ranking();
        // Hormati mode Jangan Ganggu dan notifikasi senyap.
        if (map != null && map.getRanking(sbn.getKey(), r)
                && (!r.matchesInterruptionFilter() || r.getImportance() < NotificationManager.IMPORTANCE_DEFAULT)) return;
        s.onNotification(sbn);
    }
}
