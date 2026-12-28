package id.driveapp.ujitombol;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothHeadset;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.BluetoothSocket;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanRecord;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;
import android.util.SparseArray;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Looks for a signal that differs when only the left, only the right, or both earbuds are in use.
 * Android does not give that information to normal apps, so the only way is what the earbuds send themselves.
 */
@SuppressLint("MissingPermission")
final class TwsTest {
    static final String[] MODES = {"Kiri saja", "Kanan saja", "Keduanya"};
    static final long RECORD_MS = 20_000;
    /** Only very close signals, so other people's devices are not recorded. */
    static final int NEAR_DBM = -55;
    static final String[] results = new String[3];

    /** Apple, Plantronics, Google, Samsung: the only vendor-specific headset commands Android passes to apps. */
    private static final int[] VENDORS = {76, 85, 224, 117};
    private static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb");

    interface Done { void done(); }

    private final Context context;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final TreeSet<String> connected = new TreeSet<>();
    private final TreeSet<String> events = new TreeSet<>();
    private final Map<String, Integer> adverts = new TreeMap<>();
    private BluetoothLeScanner scanner;
    private Serial serial;
    private BroadcastReceiver receiver;
    private Runnable finish;

    TwsTest(Context c) { context = c.getApplicationContext(); }

    /** @return false when Bluetooth is off. */
    boolean record(final int mode, final Done done) {
        BluetoothAdapter a = context.getSystemService(BluetoothManager.class).getAdapter();
        if (a == null || !a.isEnabled()) return false;
        profile(a, BluetoothProfile.A2DP, "musik");
        profile(a, BluetoothProfile.HEADSET, "telepon");

        receiver = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                String command = i.getStringExtra(BluetoothHeadset.EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_CMD);
                if (command != null) {
                    Object[] args = (Object[]) i.getSerializableExtra(BluetoothHeadset.EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_ARGS);
                    events.add("perintah " + command + " " + java.util.Arrays.toString(args));
                    return;
                }
                int level = i.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1);
                if (level >= 0) events.add("baterai " + level + "%");
            }
        };
        context.registerReceiver(receiver, new IntentFilter("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"),
                Context.RECEIVER_EXPORTED);
        IntentFilter vendor = new IntentFilter(BluetoothHeadset.ACTION_VENDOR_SPECIFIC_HEADSET_EVENT);
        for (int id : VENDORS) {
            vendor.addCategory(BluetoothHeadset.VENDOR_SPECIFIC_HEADSET_EVENT_COMPANY_ID_CATEGORY + "." + id);
        }
        context.registerReceiver(receiver, vendor, Context.RECEIVER_EXPORTED);

        scanner = a.getBluetoothLeScanner();
        if (scanner != null) {
            scanner.startScan(null, new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), scan);
        }
        finish = new Runnable() {
            @Override public void run() {
                String line = serial == null ? "" : "  serial: " + serial.heard() + "\n";
                stop();
                results[mode] = describe(line);
                done.done();
            }
        };
        handler.postDelayed(finish, RECORD_MS);
        return true;
    }

    void stop() {
        if (finish != null) handler.removeCallbacks(finish);
        finish = null;
        if (scanner != null) {
            try {
                scanner.stopScan(scan);
            } catch (IllegalStateException e) {
                // Bluetooth was turned off while recording.
            }
        }
        scanner = null;
        if (serial != null) serial.close();
        serial = null;
        if (receiver != null) context.unregisterReceiver(receiver);
        receiver = null;
    }

    private void profile(final BluetoothAdapter a, int which, final String label) {
        a.getProfileProxy(context, new BluetoothProfile.ServiceListener() {
            @Override public void onServiceConnected(int p, BluetoothProfile proxy) {
                for (BluetoothDevice d : proxy.getConnectedDevices()) {
                    BluetoothClass k = d.getBluetoothClass();
                    connected.add(label + ": " + d.getName() + " #" + tag(d.getAddress())
                            + (k == null ? "" : " kelas " + Integer.toHexString(k.getDeviceClass()))
                            + " " + Battery.text(Battery.level(d)));
                    services(d);
                }
                a.closeProfileProxy(p, proxy);
            }
            @Override public void onServiceDisconnected(int p) { }
        }, which);
    }

    /** The earbuds' service list shows the chip type and whether there is a dedicated channel for a companion app. */
    private void services(BluetoothDevice d) {
        ParcelUuid[] all = d.getUuids();
        if (all == null) return;
        if (serial == null && finish != null && java.util.Arrays.asList(all).contains(new ParcelUuid(SPP))) {
            serial = new Serial(d);
            serial.start();
        }
        for (ParcelUuid u : all) {
            String s = u.toString();
            events.add("layanan " + (s.endsWith("-0000-1000-8000-00805f9b34fb") ? s.substring(4, 8) : s));
        }
    }

    /** Opens the earbuds' serial channel and only listens. Never sends anything, so the earbuds are not changed. */
    static final class Serial extends Thread {
        private static final int MAX_BYTES = 200;
        private final BluetoothDevice device;
        private final StringBuffer data = new StringBuffer();
        private volatile BluetoothSocket socket;
        private volatile String status = "belum tersambung";
        private volatile boolean closed;

        Serial(BluetoothDevice d) {
            super("tws-serial");
            device = d;
        }

        @Override public void run() {
            try {
                socket = device.createRfcommSocketToServiceRecord(SPP);
                if (closed) {
                    socket.close();
                    return;
                }
                socket.connect();
                status = "tersambung";
                InputStream in = socket.getInputStream();
                byte[] b = new byte[64];
                for (int total = 0, n; total < MAX_BYTES && (n = in.read(b)) > 0; total += n) {
                    data.append(hex(java.util.Arrays.copyOf(b, n))).append(' ');
                }
            } catch (IOException | RuntimeException e) {
                if (!closed && data.length() == 0) status += ", putus: " + e.getMessage();
            }
        }

        String heard() { return status + (data.length() == 0 ? ", tidak ada data" : ", data " + data.toString().trim()); }

        void close() {
            closed = true;
            try {
                if (socket != null) socket.close();
            } catch (IOException e) {
                // Already disconnected.
            }
        }
    }

    private final ScanCallback scan = new ScanCallback() {
        @Override public void onScanResult(int type, ScanResult r) {
            if (r.getRssi() < NEAR_DBM || r.getScanRecord() == null) return;
            String s = advert(r.getScanRecord());
            if (s.isEmpty() || (adverts.size() >= 40 && !adverts.containsKey(s))) return;
            Integer n = adverts.get(s);
            adverts.put(s, n == null ? 1 : n + 1);
        }
    };

    static String advert(ScanRecord r) {
        StringBuilder b = new StringBuilder();
        if (r.getDeviceName() != null) b.append(r.getDeviceName()).append(' ');
        SparseArray<byte[]> m = r.getManufacturerSpecificData();
        for (int i = 0; m != null && i < m.size(); i++) {
            b.append(String.format("%04x:", m.keyAt(i))).append(hex(m.valueAt(i))).append(' ');
        }
        for (Map.Entry<?, byte[]> e : r.getServiceData().entrySet()) {
            b.append(e.getKey().toString().substring(4, 8)).append('=').append(hex(e.getValue())).append(' ');
        }
        return b.toString().trim();
    }

    static String hex(byte[] d) {
        StringBuilder b = new StringBuilder();
        for (byte x : d) b.append(String.format("%02x", x));
        return b.toString();
    }

    /** Short tag in place of the Bluetooth address: enough to tell same from different. */
    static String tag(String address) { return String.format("%04x", address.hashCode() & 0xffff); }

    private String describe(String serial) {
        StringBuilder b = new StringBuilder();
        for (String s : connected) b.append("  ").append(s).append('\n');
        if (connected.isEmpty()) b.append("  tidak ada TWS tersambung\n");
        b.append(serial);
        for (String s : events) b.append("  ").append(s).append('\n');
        for (Map.Entry<String, Integer> e : adverts.entrySet()) {
            b.append("  ").append(e.getValue()).append("x ").append(e.getKey()).append('\n');
        }
        if (adverts.isEmpty()) b.append("  tidak ada sinyal dekat\n");
        return b.toString();
    }

    static String report() {
        StringBuilder b = new StringBuilder("HASIL UJI TWS v0.9.8\n");
        for (int i = 0; i < MODES.length; i++) {
            b.append(MODES[i]).append(":\n").append(results[i] == null ? "  belum direkam\n" : results[i]);
        }
        return b.toString();
    }
}
