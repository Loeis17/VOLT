package id.driveapp.ujitombol;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Test tools: button counts with the screen off, left/right earbud test, sample messages, and the log. */
public class TestActivity extends Screen {
    private static final int ASK_BLUETOOTH = 2;
    private final TextView[] modes = new TextView[TwsTest.MODES.length];
    private TwsTest twsTest;
    private int askedMode;
    private TextView summary, log;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Results.load(this);
        LinearLayout body = page("Uji dan catatan", null);

        LinearLayout keys = card();
        keys.addView(label("Terdeteksi saat layar mati", 18, p.text, 600));
        summary = label("", 16, p.dim, 400);
        summary.setLineSpacing(0, 1.3f);
        keys.addView(summary, box(-1, -2, 10));
        keys.addView(button("Bacakan pesan contoh", new Runnable() {
            @Override public void run() {
                if (TestService.running) startService(new Intent(TestActivity.this, TestService.class).setAction(TestService.ACTION_READ));
                else toast("Nyalakan Mode mengemudi dulu");
            }
        }), box(-1, dp(52), 14));
        body.addView(keys, box(-1, -2, 12));

        if (Build.VERSION.SDK_INT >= 31) body.addView(twsCard(), box(-1, -2, 12));

        LinearLayout notes = card();
        notes.addView(label("Catatan", 18, p.text, 600));
        notes.addView(label("Isi pesan tidak pernah dicatat.", 15, p.dim, 400), box(-1, -2, 4));
        notes.addView(button("Salin hasil", new Runnable() {
            @Override public void run() { copy("Hasil uji", Results.report()); }
        }), box(-1, dp(52), 14));
        notes.addView(button("Hapus catatan", new Runnable() {
            @Override public void run() { Results.clear(TestActivity.this); }
        }), box(-1, dp(52), 8));
        log = label("", 13, p.dim, 400);
        log.setTypeface(Typeface.MONOSPACE);
        notes.addView(log, box(-1, -2, 14));
        body.addView(notes, box(-1, -2, 12));
    }

    private TextView button(String name, Runnable action) {
        TextView t = pill(name, 16, p.text, p.raise, 18);
        press(t, action);
        return t;
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private void copy(String name, String text) {
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText(name, text));
        toast("Hasil disalin");
    }

    private void refresh() {
        summary.setText(Results.summary());
        StringBuilder b = new StringBuilder();
        for (int i = Results.lines.size() - 1; i >= 0; i--) b.append(Results.lines.get(i)).append('\n');
        log.setText(b.length() == 0 ? "Belum ada catatan." : b);
    }

    @Override protected void onResume() {
        super.onResume();
        Results.onChange = new Runnable() { @Override public void run() { refresh(); } };
        refresh();
    }

    @Override protected void onPause() {
        Results.onChange = null;
        if (twsTest != null) twsTest.stop();
        twsTest = null;
        refreshTws(-1);
        super.onPause();
    }

    @Override public void onBackPressed() { close(); }

    // ---- Earbud test ----

    private View twsCard() {
        LinearLayout c = card();
        c.addView(label("TWS kiri atau kanan", 18, p.text, 600));
        c.addView(label("Pakai earbud sesuai tombolnya, simpan yang lain di case tertutup, tunggu tersambung, lalu ketuk. "
                + "Lakukan ketiganya, lalu salin hasilnya.", 15, p.dim, 400), box(-1, -2, 6));
        for (int i = 0; i < modes.length; i++) {
            final int mode = i;
            modes[i] = button("", new Runnable() { @Override public void run() { recordTws(mode); } });
            c.addView(modes[i], box(-1, dp(52), i == 0 ? 14 : 8));
        }
        c.addView(button("Salin hasil TWS", new Runnable() {
            @Override public void run() { copy("Hasil uji TWS", TwsTest.report()); }
        }), box(-1, dp(52), 8));
        refreshTws(-1);
        return c;
    }

    private boolean hasBluetooth() {
        return checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED;
    }

    private void recordTws(int mode) {
        if (twsTest != null) return;
        if (!hasBluetooth()) {
            askedMode = mode;
            requestPermissions(new String[] {Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN},
                    ASK_BLUETOOTH);
            return;
        }
        twsTest = new TwsTest(this);
        boolean started = twsTest.record(mode, new TwsTest.Done() {
            @Override public void done() {
                twsTest = null;
                refreshTws(-1);
            }
        });
        if (!started) {
            twsTest = null;
            Toast.makeText(this, "Nyalakan Bluetooth dulu", Toast.LENGTH_SHORT).show();
            return;
        }
        refreshTws(mode);
    }

    private void refreshTws(int recording) {
        for (int i = 0; i < modes.length; i++) {
            if (modes[i] == null) return;
            modes[i].setText(TwsTest.MODES[i] + (i == recording ? ": merekam 20 detik..."
                    : TwsTest.results[i] != null ? ": sudah direkam" : ": rekam"));
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        if (code != ASK_BLUETOOTH) return;
        if (hasBluetooth()) recordTws(askedMode);
        else Toast.makeText(this, "Uji TWS butuh izin Perangkat di sekitar", Toast.LENGTH_LONG).show();
    }
}
