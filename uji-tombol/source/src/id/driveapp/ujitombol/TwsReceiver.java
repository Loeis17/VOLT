package id.driveapp.ujitombol;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Menyalakan Mode Mengemudi saat TWS pilihan tersambung, dan mematikannya setelah TWS lepas. */
public class TwsReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())) {
            if (Setup.missedStart(c)) start(c);
            return;
        }
        BluetoothDevice d = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
        String action = i.getAction();
        if (d == null || action == null || !Setup.startsWith(c, d.getAddress())) return;
        boolean on = BluetoothDevice.ACTION_ACL_CONNECTED.equals(action);
        if (!on && !BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(action)) {
            int state = i.getIntExtra(BluetoothProfile.EXTRA_STATE, -1);
            if (state != BluetoothProfile.STATE_CONNECTED && state != BluetoothProfile.STATE_DISCONNECTED) return;
            on = state == BluetoothProfile.STATE_CONNECTED;
        }
        if (!on) Setup.setPaused(c, false);
        TestService s = TestService.instance;
        if (s != null) {
            s.onTws(on);
        } else if (on) {
            start(c);
        }
    }

    private static void start(Context c) {
        try {
            c.startForegroundService(new Intent(c, TestService.class));
        } catch (IllegalStateException e) {
            askToStart(c); // Android menolak app menyala sendiri, jadi minta satu ketukan
        }
    }

    private static void askToStart(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("mulai", "Ajakan mulai", NotificationManager.IMPORTANCE_HIGH));
        PendingIntent start = PendingIntent.getForegroundService(c, 2, new Intent(c, TestService.class),
                PendingIntent.FLAG_IMMUTABLE);
        nm.notify(2, new Notification.Builder(c, "mulai").setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("TWS tersambung").setContentText("Ketuk untuk mulai Mode Mengemudi")
                .setContentIntent(start).setAutoCancel(true).build());
    }
}
