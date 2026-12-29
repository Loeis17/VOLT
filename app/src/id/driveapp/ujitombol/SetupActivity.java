package id.driveapp.ujitombol;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.animation.PathInterpolator;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** First setup: permissions, earbuds, a step for this phone's brand, app choice, voice, and button practice. */
public class SetupActivity extends Screen {
    static final int LAST = 6;
    private static final int BRAND = 3;
    private static final int SLIDE_MS = 280;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private FrameLayout stage;
    private LinearLayout page, footer, progress;
    private final View[] bars = new View[LAST];
    private VoicePanel voice;
    private int step;
    private boolean askedAccess, openedBrand;
    private final Phone phone = Phone.of(Build.MANUFACTURER);
    private final Set<String> connected = new HashSet<>();
    private int drilled;
    private Gesture gesture;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null) {
            step = b.getInt("step");
            askedAccess = b.getBoolean("askedAccess");
            openedBrand = b.getBoolean("openedBrand");
        }
        gesture = new Gesture(new Gesture.Listener() {
            @Override public boolean onDown(int dir) { return Keys.waitsForSecond(SetupActivity.this, false, dir); }
            @Override public void onShort(int dir) {
                getSystemService(AudioManager.class).adjustStreamVolume(AudioManager.STREAM_MUSIC,
                        dir > 0 ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, 0);
                drill(dir > 0 ? 4 : 0);
            }
            @Override public void onDouble(int dir) { skip(dir, Keys.DOUBLE); }
            @Override public void onHold(int dir) { skip(dir, Keys.HOLD); }

            private void skip(int dir, int g) { if (g == Keys.skip(SetupActivity.this)) drill(dir > 0 ? 1 : 2); }
        });

        LinearLayout root = column();
        root.setPadding(dp(16), dp(8), dp(16), dp(14));
        root.addView(progress(), new LinearLayout.LayoutParams(-1, dp(44)));
        stage = new FrameLayout(this);
        root.addView(stage, new LinearLayout.LayoutParams(-1, 0, 1));
        footer = column();
        root.addView(footer);
        setContentView(root);
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putInt("step", step);
        b.putBoolean("askedAccess", askedAccess);
        b.putBoolean("openedBrand", openedBrand);
    }

    @Override protected void onResume() {
        super.onResume();
        show(step);
        if (voice != null) voice.start();
    }

    @Override protected void onPause() {
        if (voice != null) voice.stop();
        handler.removeCallbacksAndMessages(null);
        super.onPause();
    }

    @Override public void onBackPressed() {
        if (step > 0) show(step - 1); else close();
    }

    /** The same step is only redrawn; another step slides in. */
    void show(int n) {
        if (n == BRAND && !phone.hasStep()) n = step > BRAND ? BRAND - 1 : BRAND + 1;
        final int from = step;
        final View before = stage.getChildCount() == 0 ? null : stage.getChildAt(stage.getChildCount() - 1);
        step = n;
        if (voice != null) voice.stop();
        voice = null;
        if (before == null || from != n) {
            ScrollView scroll = new ScrollView(this);
            scroll.setFillViewport(true);
            scroll.setVerticalScrollBarEnabled(false);
            page = column();
            page.setPadding(0, 0, 0, dp(8));
            scroll.addView(page, new FrameLayout.LayoutParams(-1, -2));
            stage.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
            if (before != null) slide(before, scroll, n > from ? 1 : -1);
        } else {
            page.removeAllViews();
        }
        footer.removeAllViews();
        progress.setVisibility(step > 0 ? View.VISIBLE : View.INVISIBLE);
        for (int i = 0; i < LAST; i++) bars[i].setBackground(shape(i < step ? p.solid : p.line, 2));
        switch (step) {
            case 0: welcome(); break;
            case 1: permissions(); break;
            case 2: device(); break;
            case BRAND: if (phone == Phone.SAMSUNG) samsung(); else autostart(); break;
            case 4: apps(); break;
            case 5: speech(); break;
            default: practice();
        }
    }

    private void slide(final View out, View in, int side) {
        // Quick taps: drop pages that are still sliding out.
        while (stage.getChildCount() > 2) stage.removeViewAt(0);
        PathInterpolator ease = new PathInterpolator(0.2f, 0f, 0f, 1f);
        float w = stage.getWidth();
        in.setTranslationX(side * w);
        in.animate().translationX(0).setDuration(SLIDE_MS).setInterpolator(ease);
        out.animate().translationX(-side * w).setDuration(SLIDE_MS).setInterpolator(ease).withEndAction(new Runnable() {
            @Override public void run() { stage.removeView(out); }
        });
    }

    // ---- 0: welcome ----

    private void welcome() {
        page.addView(buds(162), new LinearLayout.LayoutParams(-1, 0, 1));
        TextView app = label(getString(R.string.app_name), 18, p.dim, 600);
        app.setPadding(dp(6), 0, dp(6), dp(10));
        page.addView(app);
        TextView h = label("Pasang TWS, langsung jalan", 38, p.text, 600);
        h.setPadding(dp(6), 0, dp(6), 0);
        page.addView(h);
        TextView note = label("Musik dan pesan diatur dari tombol volume. HP tetap di saku.", 18, p.dim, 400);
        note.setPadding(dp(6), dp(12), dp(6), dp(14));
        page.addView(note);
        go("Mulai setup", true, new Runnable() { @Override public void run() { show(1); } });
        skip("Lewati, pakai setelan bawaan", new Runnable() { @Override public void run() { finishSetup(); } });
    }

    // ---- 1: permissions ----

    static void openAccess(Activity a) {
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                a.startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                        .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                                new ComponentName(a, Listener.class).flattenToString()));
                return;
            } catch (ActivityNotFoundException e) {
                // Some phones have no direct page; open the list instead.
            }
        }
        a.startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
    }

    private boolean canListen() { return Listener.granted(this); }

    private boolean canBluetooth() {
        return Build.VERSION.SDK_INT < 31
                || checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean canBackground() {
        return getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());
    }

    private void permissions() {
        heading("Beri izin dulu", "Supaya app bisa bekerja saat layar mati.");
        page.addView(permission("Baca notifikasi", "Untuk membacakan pesan dan mengenali lagu yang diputar.", canListen(),
                new Runnable() { @Override public void run() { askedAccess = true; openAccess(SetupActivity.this); } }));
        // Android 13 and newer block this for apps installed from an APK, and only show the way around after one try.
        if (askedAccess && !canListen() && Build.VERSION.SDK_INT >= 33) {
            LinearLayout c = numbered("Buka info aplikasi VOLT lewat tombol di bawah",
                    "Ketuk titik tiga di kanan atas, atau cari di bagian bawah halaman", "Pilih Izinkan setelan terbatas, lalu coba lagi");
            c.addView(label("Ditolak karena setelan terbatas?", 17, p.text, 600), 0, box(-1, -2, 12));
            TextView info = pill("Buka info aplikasi", 16, p.solidInk, p.solid, 18);
            press(info, new Runnable() { @Override public void run() { openAppInfo(); } });
            LinearLayout.LayoutParams l = box(-1, dp(52), 4);
            l.bottomMargin = dp(12);
            c.addView(info, l);
            page.addView(c);
        }
        page.addView(permission("Bluetooth", "Untuk tahu kapan TWS kamu tersambung.", canBluetooth(),
                new Runnable() { @Override public void run() { askBluetooth(); } }));
        page.addView(permission("Jalan di latar belakang", "Supaya tidak dimatikan HP saat ada di saku.", canBackground(),
                new Runnable() { @Override public void run() { askBackground(); } }));
        boolean all = canListen() && canBluetooth() && canBackground();
        go(all ? "Lanjut" : "Izinkan ketiganya dulu", all, next());
    }

    private View permission(String name, String note, boolean on, Runnable ask) {
        LinearLayout c = step();
        LinearLayout top = row();
        top.addView(label(name, 19, p.text, 600), share(-2, 0));
        TextView b = pill(on ? "Diizinkan" : "Izinkan", 16, on ? p.text : p.solidInk, on ? p.raise : p.solid, 16);
        if (!on) press(b, ask);
        top.addView(b, new LinearLayout.LayoutParams(dp(104), dp(44)));
        c.addView(top);
        c.addView(label(note, 16, p.dim, 400), box(-1, -2, 10));
        return c;
    }

    private LinearLayout step() {
        LinearLayout c = card();
        c.setLayoutParams(box(-1, -2, 14));
        return c;
    }

    private void askBluetooth() {
        List<String> want = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 31) want.add(Manifest.permission.BLUETOOTH_CONNECT);
        if (Build.VERSION.SDK_INT >= 33) want.add(Manifest.permission.POST_NOTIFICATIONS); // for the status notification
        requestPermissions(want.toArray(new String[0]), 1);
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        // After two denials Android stops asking, so point to the app info page.
        if (r.length > 0 && !canBluetooth() && !shouldShowRequestPermissionRationale(Manifest.permission.BLUETOOTH_CONNECT)) {
            Toast.makeText(this, "Nyalakan izin Perangkat di sekitar", Toast.LENGTH_LONG).show();
            openAppInfo();
        }
        show(step);
    }

    @SuppressLint("BatteryLife")
    private void askBackground() {
        open(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.fromParts("package", getPackageName(), null)),
                new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
    }

    private void openAppInfo() {
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getPackageName(), null)));
    }

    private void open(Intent first, Intent fallback) {
        try {
            startActivity(first);
        } catch (ActivityNotFoundException e) {
            startActivity(fallback);
        }
    }

    // ---- 2: earbuds ----

    @SuppressLint("MissingPermission")
    private void device() {
        heading("TWS yang dipakai", "Pilih dari perangkat yang sudah pernah disambungkan ke HP.");
        final BluetoothAdapter a = getSystemService(BluetoothManager.class).getAdapter();
        List<BluetoothDevice> list = new ArrayList<>();
        if (a != null && canBluetooth()) {
            for (BluetoothDevice d : a.getBondedDevices()) if (isAudio(d)) list.add(d);
        }
        if (Setup.address(this).isEmpty()) {
            for (BluetoothDevice d : list) {
                if (connected.contains(d.getAddress()) || name(d).toLowerCase(java.util.Locale.ROOT).contains("s18")) choose(d);
            }
        }
        LinearLayout c = step();
        c.addView(buds(135), box(-1, dp(100), 4));
        for (final BluetoothDevice d : list) {
            final boolean on = d.getAddress().equals(Setup.address(this));
            boolean linked = connected.contains(d.getAddress());
            LinearLayout t = row();
            t.setPadding(dp(16), 0, dp(16), 0);
            t.setBackground(shape(on ? p.solid : p.raise, 18));
            t.addView(line(name(d), 18, on ? p.solidInk : p.text, 600), share(-2, 0));
            if (linked) t.addView(line("Tersambung", 15, on ? p.solidInk : p.dim, 400));
            t.setContentDescription(name(d) + (linked ? ", tersambung" : "") + (on ? ", dipilih" : ""));
            press(t, new Runnable() { @Override public void run() { choose(d); show(step); } });
            c.addView(t, box(-1, dp(56), 8));
        }
        if (list.isEmpty()) {
            c.addView(label("Belum ada TWS. Nyalakan Bluetooth, sambungkan TWS dari setelan HP, lalu kembali ke sini.", 16, p.dim, 400), box(-1, -2, 8));
            TextView t = pill("Buka setelan Bluetooth", 16, p.solidInk, p.solid, 18);
            press(t, new Runnable() {
                @Override public void run() { startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); }
            });
            c.addView(t, box(-1, dp(52), 14));
        }
        page.addView(c);
        page.addView(switchRow("Nyala otomatis", "Mode mengemudi mulai saat TWS tersambung", Setup.auto(this), new Toggle.Change() {
            @Override public void to(boolean on) { Setup.setAuto(SetupActivity.this, on); }
        }), box(-1, -2, 14));
        go("Lanjut", true, next());
        if (a != null && canBluetooth() && connected.isEmpty()) findConnected(a);
    }

    private void choose(BluetoothDevice d) { Setup.setDevice(this, d.getAddress(), name(d)); }

    @SuppressLint("MissingPermission")
    private static String name(BluetoothDevice d) { return d.getName() == null ? "Perangkat tanpa nama" : d.getName(); }

    @SuppressLint("MissingPermission")
    private static boolean isAudio(BluetoothDevice d) {
        BluetoothClass k = d.getBluetoothClass();
        return k == null || k.getMajorDeviceClass() == BluetoothClass.Device.Major.AUDIO_VIDEO;
    }

    private void findConnected(final BluetoothAdapter a) {
        a.getProfileProxy(this, new BluetoothProfile.ServiceListener() {
            @SuppressLint("MissingPermission")
            @Override public void onServiceConnected(int p, BluetoothProfile proxy) {
                for (BluetoothDevice d : proxy.getConnectedDevices()) connected.add(d.getAddress());
                a.closeProfileProxy(p, proxy);
                if (!connected.isEmpty() && step == 2 && !isFinishing()) show(step);
            }
            @Override public void onServiceDisconnected(int p) { }
        }, BluetoothProfile.A2DP);
    }

    // ---- 3: this phone's brand ----

    private void samsung() {
        heading("Matikan pembaca Samsung",
                "Kalau Mode Mengemudi Samsung masih membacakan WhatsApp, pesan akan dibacakan dua kali.");
        page.addView(numbered("Buka Mode dan Rutinitas, lalu pilih Mengemudi", "Cari Bacakan notifikasi dengan keras",
                "Matikan untuk WhatsApp, lalu kembali ke sini"));
        if (openedBrand) {
            TextView t = label("Sudah dimatikan? Lanjut ke pilihan app.", 16, p.text, 400);
            t.setPadding(dp(6), dp(14), dp(6), 0);
            page.addView(t);
            go("Lanjut", true, next());
        } else {
            go("Buka setelan Samsung", true, new Runnable() {
                @Override public void run() {
                    openedBrand = true;
                    Intent modes = getPackageManager().getLaunchIntentForPackage("com.samsung.android.app.routines");
                    Intent all = new Intent(Settings.ACTION_SETTINGS);
                    open(modes == null ? all : modes, all);
                }
            });
        }
        skip("Aku tidak pakai mode Samsung", next());
    }

    /** Some brands stop apps in the background even after Android's own battery permission is given. */
    private void autostart() {
        heading("Biar tidak dimatikan HP", "HP ini punya pengaturan sendiri untuk app di latar belakang. "
                + "Tanpa ini, VOLT bisa berhenti saat layar mati. Nama menunya bisa sedikit berbeda.");
        page.addView(numbered(phone.steps));
        if (!openedBrand) {
            go("Buka " + phone.autostart, true, new Runnable() { @Override public void run() { openAutostart(); } });
            skip("Lewati", next());
            return;
        }
        TextView info = pill("Buka info aplikasi", 16, p.text, p.raise, 18);
        press(info, new Runnable() { @Override public void run() { openAppInfo(); } });
        page.addView(info, box(-1, dp(52), 14));
        go("Lanjut", true, next());
        skip("Buka " + phone.autostart + " lagi", new Runnable() { @Override public void run() { openAutostart(); } });
    }

    private void openAutostart() {
        openedBrand = true;
        for (String s : phone.pages) {
            try {
                startActivity(new Intent().setComponent(ComponentName.unflattenFromString(s)));
                return;
            } catch (ActivityNotFoundException | SecurityException e) {
                // Missing or closed to other apps in this version; try the next one.
            }
        }
        Toast.makeText(this, "Cari " + phone.autostart + " di setelan HP", Toast.LENGTH_LONG).show();
        openAppInfo();
    }

    /** A card with numbered steps. */
    private LinearLayout numbered(String... steps) {
        LinearLayout c = step();
        c.setPadding(dp(18), dp(6), dp(18), dp(6));
        for (int i = 0; i < steps.length; i++) {
            if (i > 0) {
                View rule = new View(this);
                rule.setBackgroundColor(p.line);
                c.addView(rule, new LinearLayout.LayoutParams(-1, dp(1)));
            }
            LinearLayout r = row();
            r.setMinimumHeight(dp(82));
            TextView n = pill(String.valueOf(i + 1), 17, p.text, p.raise, 19);
            n.setPadding(0, 0, 0, 0);
            r.addView(n, new LinearLayout.LayoutParams(dp(38), dp(38)));
            r.addView(label(steps[i], 18, p.text, 400), share(-2, 16));
            c.addView(r);
        }
        return c;
    }

    // ---- 4: apps ----

    private void apps() {
        heading("App yang dibacakan", "Sisanya tetap diam selama kamu di jalan.");
        page.addView(new AppGrid(this, null), box(-1, -2, 14));
        go("Lanjut", true, next());
    }

    // ---- 5: voice ----

    private void speech() {
        heading("Cara membacakan", "Bisa diubah lagi kapan saja di Setelan.");
        voice = new VoicePanel(this);
        page.addView(voice, box(-1, -2, 14));
        voice.start();
        go("Lanjut", true, next());
    }

    // ---- 6: practice ----

    private void practice() {
        heading("Coba tombol volume", "Pilih cara yang enak buat ganti lagu, lalu coba di samping HP kamu.");
        FrameLayout dial = new FrameLayout(this);
        dial.setBackground(cardShape(95));
        TextView v = pill(String.valueOf(getSystemService(AudioManager.class).getStreamVolume(AudioManager.STREAM_MUSIC)),
                27, p.text, p.raise, 36);
        dial.addView(v, new FrameLayout.LayoutParams(dp(72), dp(72), Gravity.CENTER));
        FrameLayout.LayoutParams up = new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        up.topMargin = dp(18);
        dial.addView(icon(R.drawable.i_plus, p.text, null), up);
        FrameLayout.LayoutParams down = new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        down.bottomMargin = dp(18);
        dial.addView(icon(R.drawable.i_minus, p.text, null), down);
        LinearLayout.LayoutParams middle = box(dp(190), dp(190), 14);
        middle.gravity = Gravity.CENTER_HORIZONTAL;
        page.addView(dial, middle);
        Segments pick = KeysPanel.skip(this, new Runnable() {
            @Override public void run() {
                drilled &= 4; // a new gesture is practised from the start
                show(step);
            }
        });
        pick.setBackground(cardShape(20));
        page.addView(pick, box(-1, dp(58), 14));
        LinearLayout c = step();
        c.setPadding(dp(18), dp(4), dp(18), dp(4));
        String skip = Keys.name(Keys.skip(this));
        String[][] rows = {{skip + " atas", "Lagu berikutnya"}, {skip + " bawah", "Lagu sebelumnya"}, {"Tekan atas", "Volume naik"}};
        int[] bits = {1, 2, 4};
        for (int i = 0; i < rows.length; i++) {
            boolean ok = (drilled & bits[i]) != 0;
            LinearLayout r = row();
            r.setMinimumHeight(dp(58));
            r.addView(label(rows[i][0], 16, p.text, 400), share(-2, 0));
            r.addView(label(rows[i][1], 16, ok ? p.text : p.dim, 400));
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(dp(24), dp(24));
            l.leftMargin = dp(10);
            r.addView(icon(ok ? R.drawable.i_check : R.drawable.i_dash, ok ? p.text : p.dim, ok ? "Berhasil" : null), l);
            c.addView(r);
        }
        page.addView(c);
        go("Selesai, mulai jalan", true, new Runnable() { @Override public void run() { finishSetup(); } });
    }

    private void drill(int bit) {
        drilled |= bit;
        if (step == LAST) show(step);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int dir = e.getKeyCode() == KeyEvent.KEYCODE_VOLUME_UP ? 1 : e.getKeyCode() == KeyEvent.KEYCODE_VOLUME_DOWN ? -1 : 0;
        if (step != LAST || dir == 0) return super.dispatchKeyEvent(e);
        if (e.getAction() != KeyEvent.ACTION_DOWN) dir = 0;
        gesture.event(dir, SystemClock.uptimeMillis());
        handler.removeCallbacks(holdTimer);
        handler.postDelayed(holdTimer, Gesture.timer(dir));
        return true;
    }

    private final Runnable holdTimer = new Runnable() {
        @Override public void run() { gesture.tick(SystemClock.uptimeMillis()); }
    };

    private void finishSetup() {
        Setup.offerApps(this);
        Setup.finish(this);
        if (!TestService.running) startForegroundService(new Intent(this, TestService.class));
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    // ---- View pieces ----

    private Runnable next() { return new Runnable() { @Override public void run() { show(step + 1); } }; }

    private View progress() {
        progress = row();
        progress.addView(round(R.drawable.i_back, 22, 44, p.text, cardShape(22), "Kembali", new Runnable() {
            @Override public void run() { onBackPressed(); }
        }), new LinearLayout.LayoutParams(dp(44), dp(44)));
        for (int i = 0; i < LAST; i++) {
            bars[i] = new View(this);
            progress.addView(bars[i], share(dp(4), i == 0 ? 12 : 5));
            if (i == BRAND - 1 && !phone.hasStep()) bars[i].setVisibility(View.GONE);
        }
        return progress;
    }

    private void heading(String title, String note) {
        TextView h = label(title, 30, p.text, 600);
        h.setPadding(dp(6), dp(14), dp(6), 0);
        page.addView(h);
        TextView n = label(note, 17, p.dim, 400);
        n.setPadding(dp(6), dp(8), dp(6), 0);
        page.addView(n);
    }

    /** A pair of earbuds; the left one mirrors the right. */
    private View buds(int width) {
        LinearLayout r = row();
        r.setGravity(Gravity.CENTER);
        int w = dp(width * 23 / 52f), h = dp(width * 32 / 52f);
        for (int i = 0; i < 2; i++) {
            android.widget.ImageView v = icon(R.drawable.i_bud, p.text, null);
            v.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
            if (i == 0) v.setScaleX(-1);
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(w, h);
            l.leftMargin = i == 0 ? 0 : dp(width * 6 / 52f);
            r.addView(v, l);
        }
        return r;
    }

    private void go(String name, boolean enabled, Runnable action) {
        TextView t = pill(name, 19, enabled ? p.solidInk : p.dim, enabled ? p.solid : p.raise, 22);
        t.setEnabled(enabled);
        if (enabled) press(t, action);
        footer.addView(t, box(-1, dp(60), 12));
    }

    private void skip(String name, Runnable action) {
        TextView t = pill(name, 16, p.dim, 0, 16);
        t.setTypeface(face(400));
        press(t, action);
        footer.addView(t, box(-1, dp(44), 8));
    }
}
