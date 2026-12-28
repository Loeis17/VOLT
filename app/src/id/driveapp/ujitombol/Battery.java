package id.driveapp.ujitombol;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;

/** Earbud battery as the phone knows it: one number for the pair, not left and right. */
final class Battery {
    static final int UNKNOWN = -1;

    private Battery() { }

    /** Bluetooth earbuds or a headset are currently an audio output. */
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

    /** This method is not in the public SDK, so some Android versions may refuse it. */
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
