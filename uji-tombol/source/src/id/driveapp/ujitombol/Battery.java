package id.driveapp.ujitombol;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;

/** Baterai TWS seperti yang diketahui HP: satu angka untuk sepasang, bukan kiri dan kanan. */
final class Battery {
    static final int UNKNOWN = -1;

    private Battery() { }

    /** Ada earbud atau headset Bluetooth yang sedang jadi keluaran suara. */
    static boolean earbuds(Context c) {
        for (AudioDeviceInfo d : c.getSystemService(AudioManager.class).getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
            int t = d.getType();
            if (t == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || t == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                    || t == AudioDeviceInfo.TYPE_BLE_HEADSET) return true;
        }
        return false;
    }

    static int level(Context c) {
        BluetoothAdapter a = c.getSystemService(BluetoothManager.class).getAdapter();
        String address = Setup.address(c);
        if (a == null || !BluetoothAdapter.checkBluetoothAddress(address)) return UNKNOWN;
        return level(a.getRemoteDevice(address));
    }

    /** Metode ini tidak ada di SDK publik, jadi bisa saja ditolak di versi Android tertentu. */
    @SuppressLint("DiscouragedPrivateApi")
    static int level(BluetoothDevice d) {
        try {
            int v = (Integer) BluetoothDevice.class.getMethod("getBatteryLevel").invoke(d);
            return v >= 0 && v <= 100 ? v : UNKNOWN;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return UNKNOWN;
        }
    }

    static String text(int level) { return level == UNKNOWN ? "baterai tidak terbaca" : "baterai " + level + "%"; }
}
