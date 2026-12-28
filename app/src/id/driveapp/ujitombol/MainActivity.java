package id.driveapp.ujitombol;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Calendar;
import java.util.List;

/** Home: clock, earbuds, swipeable YT Music / Spotify / Chat card, driving mode, and app shortcuts. */
public class MainActivity extends Screen {
    private static final String[] DAYS = {"Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"};
    private static final String[] MONTHS = {"Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus",
            "September", "Oktober", "November", "Desember"};
    private static final String[] TABS = {"YT Music", "Spotify", "Chat"};
    private static final int CHAT = 2, BATTERY_MS = 10_000, MUSIC_MS = 2_000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final PlayerPage[] players = new PlayerPage[2];
    private final TextView[] tabs = new TextView[3];
    private TextView day, clock, date;
    private Gauge gauge;
    private Pager pager;
    private ChatPage chat;
    private Toggle drive;
    private float at;
    /** caughtUp: turning the mode on has already been tried since this screen was opened. */
    private boolean opened, watching, caughtUp;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Results.load(this);
        if (!Setup.done(this)) {
            startActivity(new Intent(this, SetupActivity.class));
            finish();
            return;
        }
        if (b != null) {
            at = b.getInt("page");
            opened = true;
        }
        build();
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        if (pager != null) b.putInt("page", pager.page());
    }

    // ---- Screen layout ----

    private void build() {
        LinearLayout root = column();
        root.setPadding(dp(16), dp(8), dp(16), dp(14));
        root.addView(header(), new LinearLayout.LayoutParams(-1, dp(48)));

        LinearLayout top = new LinearLayout(this);
        top.addView(dateCard(), share(-1, 0));
        gauge = new Gauge(this);
        top.addView(gauge, share(-1, 12));
        root.addView(top, box(-1, dp(166), 12));

        LinearLayout.LayoutParams mid = new LinearLayout.LayoutParams(-1, 0, 1);
        mid.topMargin = dp(12);
        root.addView(cards(), mid);

        LinearLayout mode = row();
        mode.setBackground(cardShape(20));
        mode.setPadding(dp(18), 0, dp(14), 0);
        mode.addView(line("Mode mengemudi", 16, p.text, 600), share(-2, 0));
        drive = new Toggle(this, "Mode mengemudi", TestService.running, new Toggle.Change() {
            @Override public void to(boolean on) { setDriving(on); }
        });
        mode.addView(drive, new LinearLayout.LayoutParams(dp(48), dp(30)));
        click(mode, new Runnable() { @Override public void run() { drive.performClick(); } });
        mode.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        root.addView(mode, box(-1, dp(64), 12));

        LinearLayout apps = new LinearLayout(this);
        apps.addView(shortcut(R.drawable.i_whatsapp, "WhatsApp", "com.whatsapp", "com.whatsapp.w4b"), share(-1, 0));
        apps.addView(shortcut(R.drawable.i_discord, "Discord", "com.discord"), share(-1, 10));
        apps.addView(shortcut(R.drawable.i_maps, "Maps", "com.google.android.apps.maps"), share(-1, 10));
        apps.addView(shortcut(R.drawable.i_phone, "Telepon"), share(-1, 10));
        root.addView(apps, box(-1, dp(96), 12));

        // On short screens the home page scrolls; on normal ones the middle card fills the remaining height.
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(root);
        setContentView(scroll);
        showTime();
        paintTabs();
    }

    private View header() {
        FrameLayout h = new FrameLayout(this);
        LinearLayout look = row();
        look.setPadding(dp(4), dp(4), dp(4), dp(4));
        look.setBackground(cardShape(24));
        look.addView(lookButton(R.drawable.i_moon, "Mode gelap", true), new LinearLayout.LayoutParams(dp(44), dp(40)));
        look.addView(lookButton(R.drawable.i_sun, "Mode terang", false), new LinearLayout.LayoutParams(dp(44), dp(40)));
        h.addView(look, new FrameLayout.LayoutParams(-2, -1, Gravity.START));
        TextView name = line(getString(R.string.app_name), 19, p.text, 600);
        name.setLetterSpacing(0.04f);
        h.addView(name, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        h.addView(round(R.drawable.i_settings, 22, 48, p.text, cardShape(24), "Setelan", new Runnable() {
            @Override public void run() { open(SettingsActivity.class); }
        }), new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.END));
        return h;
    }

    private View lookButton(int res, String label, final boolean dark) {
        boolean on = p.dark == dark;
        ImageView v = icon(res, on ? p.solidInk : p.dim, label);
        v.setBackground(shape(on ? p.solid : 0, 20));
        v.setSelected(on);
        click(v, new Runnable() { @Override public void run() { setDark(dark); } });
        return v;
    }

    private View dateCard() {
        LinearLayout c = column();
        c.setBackground(cardShape(20));
        c.setPadding(dp(18), dp(18), dp(12), dp(18));
        day = line("", 16, p.dim, 500);
        clock = label("", 54, p.text, 500);
        clock.setMaxLines(1);
        clock.setLetterSpacing(-0.03f);
        // The clock shrinks slightly on a narrow card and is never cut off.
        clock.setAutoSizeTextTypeUniformWithConfiguration(dp(30), Math.round(sp(54)), dp(1), android.util.TypedValue.COMPLEX_UNIT_PX);
        clock.setGravity(Gravity.BOTTOM);
        date = line("", 16, p.text, 500);
        c.addView(day);
        c.addView(clock, new LinearLayout.LayoutParams(-1, 0, 1));
        c.addView(date, box(-1, -2, 8));
        return c;
    }

    private View cards() {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(cardShape(20));
        pager = new Pager(this, dp(20), dp(310), Math.round(at), new Pager.Scroll() {
            @Override public void at(float page) {
                at = page;
                paintTabs();
            }
        });
        Runnable paint = new Runnable() { @Override public void run() { paintTabs(); } };
        PlayerPage[] old = players.clone();
        String[] pkgs = {Music.YT_MUSIC, Music.SPOTIFY};
        for (int i = 0; i < 2; i++) {
            players[i] = new PlayerPage(this, pkgs[i], TABS[i], paint);
            if (old[i] != null) players[i].take(old[i]);
            pager.addView(players[i]);
        }
        chat = new ChatPage(this);
        chat.refresh(false);
        pager.addView(chat);
        f.addView(pager, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout t = row();
        t.setPadding(dp(6), 0, dp(6), 0);
        for (int i = 0; i < 3; i++) {
            final int to = i;
            tabs[i] = line(TABS[i], 16, p.text, 600);
            tabs[i].setGravity(Gravity.CENTER);
            tabs[i].setPadding(dp(12), 0, dp(12), 0);
            click(tabs[i], new Runnable() { @Override public void run() { pager.show(to); } });
            t.addView(tabs[i], new LinearLayout.LayoutParams(-2, dp(52)));
        }
        f.addView(t, new FrameLayout.LayoutParams(-2, dp(52), Gravity.TOP | Gravity.START));
        return f;
    }

    /** Page name colours follow the swipe position, and so does the background below them. */
    private void paintTabs() {
        if (tabs[2] == null || chat == null) return;
        int from = Math.max(0, Math.min(1, (int) at));
        float t = Math.max(0, Math.min(1, at - from));
        int hi = Palette.mix(ink(from), ink(from + 1), t), lo = Palette.mix(faint(from), faint(from + 1), t);
        int now = Math.round(at);
        for (int i = 0; i < 3; i++) {
            tabs[i].setTextColor(Palette.mix(lo, hi, 1 - Math.min(1, Math.abs(at - i))));
            tabs[i].setSelected(i == now);
        }
        pager.focusOnly(now);
    }

    private int ink(int page) { return page == CHAT || players[page] == null ? p.text : players[page].ink(); }
    private int faint(int page) { return page == CHAT || players[page] == null ? p.dim : players[page].faint(); }

    private View shortcut(int res, final String name, final String... pkgs) {
        LinearLayout c = column();
        c.setGravity(Gravity.CENTER);
        c.setBackground(cardShape(18));
        c.addView(icon(res, p.text, null), new LinearLayout.LayoutParams(dp(26), dp(26)));
        ((ImageView) c.getChildAt(0)).setScaleType(ImageView.ScaleType.FIT_CENTER);
        c.addView(line(name, 13, p.dim, 500), box(-2, -2, 9));
        c.setContentDescription("Buka " + name);
        press(c, new Runnable() { @Override public void run() { launch(name, pkgs); } });
        return c;
    }

    private void launch(String name, String[] pkgs) {
        Intent i = pkgs.length == 0 ? new Intent(Intent.ACTION_DIAL, Uri.parse("tel:")) : null;
        for (String pkg : pkgs) if (i == null) i = getPackageManager().getLaunchIntentForPackage(pkg);
        try {
            if (i != null) {
                startActivity(i);
                return;
            }
        } catch (android.content.ActivityNotFoundException e) {
            // A phone without a dialer app: fall through to the message below.
        }
        Toast.makeText(this, name + " belum terpasang", Toast.LENGTH_SHORT).show();
    }

    // ---- Dark and light ----

    void setDark(boolean dark) {
        if (p.dark == dark) return;
        final ViewGroup decor = (ViewGroup) getWindow().getDecorView();
        final ImageView before = snapshot(decor);
        Palette.setDark(this, dark);
        p = Palette.get(this);
        at = pager.page();
        for (PlayerPage x : players) x.release();
        paintBars();
        build();
        if (watching) refreshAll();
        if (before == null) return;
        decor.addView(before, new ViewGroup.LayoutParams(-1, -1));
        before.animate().alpha(0).setDuration(FADE_MS).withEndAction(new Runnable() {
            @Override public void run() { decor.removeView(before); }
        });
    }

    /** Picture of the old screen, faded out over the new one so the theme change feels smooth. */
    private ImageView snapshot(View decor) {
        if (decor.getWidth() == 0 || decor.getHeight() == 0) return null;
        Bitmap b = Bitmap.createBitmap(decor.getWidth(), decor.getHeight(), Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(b));
        ImageView v = new ImageView(this);
        v.setScaleType(ImageView.ScaleType.FIT_XY);
        v.setImageBitmap(b);
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return v;
    }

    // ---- Data ----

    private final MediaSessionManager.OnActiveSessionsChangedListener sessions =
            new MediaSessionManager.OnActiveSessionsChangedListener() {
        @Override public void onActiveSessionsChanged(List<MediaController> all) { refreshMusic(); }
    };

    private final AudioDeviceCallback devices = new AudioDeviceCallback() {
        @Override public void onAudioDevicesAdded(AudioDeviceInfo[] d) { refreshTws(); }
        @Override public void onAudioDevicesRemoved(AudioDeviceInfo[] d) { refreshTws(); }
    };

    private final BroadcastReceiver time = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { showTime(); }
    };

    private final Runnable batteryLoop = new Runnable() {
        @Override public void run() {
            refreshTws();
            handler.postDelayed(this, BATTERY_MS);
        }
    };

    /** Android does not always report when an existing session starts playing, so check again while the screen is open. */
    private final Runnable musicLoop = new Runnable() {
        @Override public void run() {
            refreshMusic();
            handler.postDelayed(this, MUSIC_MS);
        }
    };

    private final Runnable driving = new Runnable() {
        @Override public void run() {
            drive.set(TestService.running);
            chat.refresh(true);
            refreshTws();
        }
    };

    @Override protected void onResume() {
        super.onResume();
        if (isFinishing()) return;
        watching = true;
        caughtUp = false;
        TestService.onChange = driving;
        if (Listener.granted(this)) {
            try {
                getSystemService(MediaSessionManager.class)
                        .addOnActiveSessionsChangedListener(sessions, new ComponentName(this, Listener.class));
            } catch (SecurityException e) {
                // Permission was just revoked; the music card will ask for it again.
            }
        }
        getSystemService(AudioManager.class).registerAudioDeviceCallback(devices, handler);
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(time, f, Context.RECEIVER_EXPORTED);
        else registerReceiver(time, f);
        refreshAll();
        handler.postDelayed(batteryLoop, BATTERY_MS);
        handler.postDelayed(musicLoop, MUSIC_MS);
        // On first open, start at the app that is playing; otherwise stay on YT Music.
        if (!opened && !players[0].playing() && players[1].playing()) pager.show(1);
        opened = true;
    }

    @Override protected void onPause() {
        if (watching) {
            watching = false;
            TestService.onChange = null;
            getSystemService(MediaSessionManager.class).removeOnActiveSessionsChangedListener(sessions);
            getSystemService(AudioManager.class).unregisterAudioDeviceCallback(devices);
            unregisterReceiver(time);
            handler.removeCallbacksAndMessages(null);
            for (PlayerPage x : players) x.release();
        }
        super.onPause();
    }

    private void refreshAll() {
        showTime();
        refreshTws();
        refreshMusic();
        for (PlayerPage x : players) x.recheck();
        drive.set(TestService.running);
        chat.refresh(false);
    }

    private void refreshMusic() { for (PlayerPage x : players) x.bind(Music.of(this, x.pkg)); }

    private void refreshTws() {
        boolean on = Battery.earbuds(this);
        gauge.set(on, on ? Battery.level(this) : Battery.UNKNOWN,
                TestService.instance != null && Setup.warnBud(this) && TestService.instance.otherBudOn());
        if (caughtUp || !Setup.missedStart(this)) return;
        caughtUp = true;
        startForegroundService(new Intent(this, TestService.class));
    }

    private void showTime() {
        Calendar c = Calendar.getInstance();
        day.setText(DAYS[c.get(Calendar.DAY_OF_WEEK) - 1]);
        int h = c.get(Calendar.HOUR_OF_DAY), m = c.get(Calendar.MINUTE);
        clock.setText((h < 10 ? "0" : "") + h + "." + (m < 10 ? "0" : "") + m);
        date.setText(c.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[c.get(Calendar.MONTH)]);
    }

    // ---- Driving mode ----

    private void setDriving(boolean on) {
        if (!on) {
            startService(new Intent(this, TestService.class).setAction(TestService.ACTION_STOP));
            return;
        }
        // This permission is only for the status notification; the mode still runs if it is denied.
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                && !getPreferences(0).getBoolean("asked", false)) {
            getPreferences(0).edit().putBoolean("asked", true).apply();
            requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, 1);
            return;
        }
        startForegroundService(new Intent(this, TestService.class));
    }

    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        if (!TestService.running) startForegroundService(new Intent(this, TestService.class));
    }
}
