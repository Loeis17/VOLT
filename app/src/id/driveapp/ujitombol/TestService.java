package id.driveapp.ujitombol;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.database.ContentObserver;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.media.VolumeProvider;
import android.media.session.MediaController;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.service.notification.StatusBarNotification;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.KeyEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Main path: a MediaSession with a VolumeProvider, so Android sends volume buttons to this app,
 * also while the screen is off. Backup path: watches music volume changes when the phone does not use the main path.
 */
public class TestService extends Service {
    static final String ACTION_STOP = "stop", ACTION_READ = "read";
    static boolean running;
    static TestService instance;
    /** Called on the main thread when starting, stopping, or when the reading state or message list changes. */
    static Runnable onChange;

    private static final String CHANNEL = "uji";
    private static final int UP = 1, DOWN = -1;
    private static final long REASSERT_MS = 3_000, RETRY_MS = 3_000;
    private static final int MAX_QUEUE = 30, MAX_CHATS = 20;
    /** A double press (or a repeating hold) within this window counts as one gesture on the backup path. */
    private static final long BACKUP_WINDOW_MS = 600;

    /** Sample messages for testing the buttons; not added to the Chat list. */
    private static final String[] SAMPLES = {
        "Pesan dari Budi. Nanti sore jadi ketemu jam lima di tempat biasa ya. "
            + "Kalau macet kabari saja, aku tunggu di dalam sambil pesan minum dulu.",
        "Pesan dari Kantor. Rapat besok pagi pindah ke jam sepuluh. "
            + "Tolong bawa laporan minggu ini, dan jangan lupa cek lagi angka penjualannya.",
        "Pesan dari Rumah. Tolong mampir beli telur, roti, dan susu sebelum pulang. "
            + "Kalau tokonya sudah tutup, besok pagi saja juga tidak apa apa.",
    };

    private final Handler handler = new Handler(Looper.getMainLooper());
    private AudioManager audio;
    private PowerManager power;
    private PowerManager.WakeLock wakeLock;
    private MediaSession session;
    private VolumeProvider provider;
    private TextToSpeech tts;
    private boolean ttsReady, speaking;
    private final List<Reader.Note> queue = new ArrayList<>();
    private final Reader reader = new Reader();
    /** Messages while the mode is on, newest first. In memory only, gone when it stops. */
    private final List<Reader.Note> chats = new ArrayList<>();
    private int current, utterance;
    private AudioFocusRequest focus;
    private Gesture gesture;

    private int knownVolume, backupBase, backupSteps, backupDir;
    private boolean backupReading;
    private long ignoreVolumeUntil;
    private ContentObserver observer;
    private BroadcastReceiver receiver, screenReceiver;
    private int keysThisScreenOff;
    private AudioManager.AudioPlaybackCallback playbackCallback;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        Setup.setPaused(this, ACTION_STOP.equals(action));
        if (!running) {
            if (ACTION_STOP.equals(action)) { stopSelf(); return START_NOT_STICKY; }
            begin();
        }
        if (ACTION_STOP.equals(action)) stopSelf();
        else if (ACTION_READ.equals(action)) for (String t : SAMPLES) enqueue(new Reader.Note("Contoh", "Contoh", t, t));
        return START_NOT_STICKY;
    }

    private void begin() {
        running = true;
        instance = this;
        audio = getSystemService(AudioManager.class);
        power = getSystemService(PowerManager.class);
        showForeground();
        wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ujitombol:uji");
        wakeLock.acquire(3 * 60 * 60 * 1000L);

        gesture = new Gesture(new Gesture.Listener() {
            // The button's meaning is locked when the press starts, even if reading ends before the release.
            private boolean forNotification;

            @Override public boolean onDown(int dir) {
                forNotification = speaking;
                return Keys.waitsForSecond(TestService.this, speaking, dir);
            }
            @Override public void onShort(int dir) { act(dir, Keys.TAP); }
            @Override public void onDouble(int dir) { act(dir, Keys.DOUBLE); }
            @Override public void onHold(int dir) { act(dir, Keys.HOLD); }

            private void act(int dir, int g) {
                Keys.Action a = Keys.action(TestService.this, forNotification, dir, g);
                if (a == Keys.Action.VOLUME) changeVolume(dir);
                else if (a == Keys.Action.RAMP) startRamp(dir);
                else if (a == Keys.Action.SKIP) changeTrack(dir, "utama");
                else if (a == Keys.Action.MESSAGE && speaking) notificationAction(dir, "utama");
                else if (a == Keys.Action.STOP && speaking) stopAll("utama");
            }
        });

        startSession();
        startBackupPath();
        watchScreen();
        startTts();
        playbackCallback = new AudioManager.AudioPlaybackCallback() {
            @Override public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> c) { reassertSoon(300); }
        };
        handler.postDelayed(logBattery, BATTERY_MS);
        handler.postDelayed(watchBattery, BATTERY_CHECK_MS);
        audio.registerAudioPlaybackCallback(playbackCallback, handler);
        handler.postDelayed(reassertLoop, REASSERT_MS);
        Results.log(this, (Listener.granted(this) ? "" : "Izin akses notifikasi belum ada. ") + "Mode mengemudi dimulai, volume " + knownVolume + "/" + maxVolume()
                + ", ganti lagu: " + Keys.name(Keys.skip(this)).toLowerCase(java.util.Locale.ROOT));
        changed();
    }

    private static void changed() { if (onChange != null) onChange.run(); }

    // ---- For the screens ----

    List<Reader.Note> chats() { return chats; }

    /** @return the message being read, or null. */
    Reader.Note reading() { return speaking && current < queue.size() ? queue.get(current) : null; }

    int readingIndex() { return current; }
    int readingCount() { return queue.size(); }

    void read(Reader.Note n) { enqueue(n); }

    /** From the oldest message to the newest. */
    void readAll() { for (int i = chats.size() - 1; i >= 0; i--) enqueue(chats.get(i)); }

    void repeat() { if (speaking) notificationAction(UP, "layar"); }
    void next() { if (speaking) notificationAction(DOWN, "layar"); }
    void stopReading() { if (speaking) stopAll("layar"); }

    // ---- Main path ----

    private void startSession() {
        session = new MediaSession(this, "UjiTombol");
        session.setCallback(new MediaSession.Callback() {
            @Override public boolean onMediaButtonEvent(Intent i) {
                KeyEvent e = i.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                if (e != null && e.getAction() == KeyEvent.ACTION_DOWN) {
                    Results.log(TestService.this, "PERHATIAN: perintah musik masuk ke app uji, bukan ke app musik");
                }
                return true;
            }
        }, handler);
        provider = new VolumeProvider(VolumeProvider.VOLUME_CONTROL_ABSOLUTE, maxVolume(), volume()) {
            @Override public void onAdjustVolume(final int direction) {
                handler.post(new Runnable() { @Override public void run() { mainKey(direction); } });
            }
            @Override public void onSetVolumeTo(final int v) {
                handler.post(new Runnable() { @Override public void run() { setVolume(v); } });
            }
        };
        session.setPlaybackToRemote(provider);
        session.setPlaybackState(state(PlaybackState.STATE_PLAYING));
        session.setActive(true);
    }

    private static PlaybackState state(int s) {
        return new PlaybackState.Builder().setState(s, 0, 1f).build();
    }

    /** The session that most recently became "playing" receives the volume buttons, so take them back after the music app changes. */
    private void reassert() {
        if (session == null || gesture.isBusy(SystemClock.uptimeMillis())) return;
        session.setPlaybackState(state(PlaybackState.STATE_PAUSED));
        session.setPlaybackState(state(PlaybackState.STATE_PLAYING));
    }

    private final Runnable reassertOnce = new Runnable() { @Override public void run() { reassert(); } };

    private void reassertSoon(long ms) {
        handler.removeCallbacks(reassertOnce);
        handler.postDelayed(reassertOnce, ms);
    }

    private final Runnable reassertLoop = new Runnable() {
        @Override public void run() { reassert(); handler.postDelayed(this, REASSERT_MS); }
    };

    private final Runnable holdTimer = new Runnable() {
        @Override public void run() { gesture.tick(SystemClock.uptimeMillis()); }
    };

    private void mainKey(int direction) {
        if (session == null) return;
        if (direction < -1 || direction > 1) return;
        if (direction != 0) { Results.viaMain++; countRawKey(); }
        int missed = gesture.missedReleases;
        gesture.event(direction, SystemClock.uptimeMillis());
        Results.noRelease += gesture.missedReleases - missed;
        handler.removeCallbacks(holdTimer);
        handler.postDelayed(holdTimer, Gesture.timer(direction));
    }

    // ---- Backup path ----

    private void startBackupPath() {
        knownVolume = volume();
        observer = new ContentObserver(handler) {
            @Override public void onChange(boolean self) { checkVolume(); }
        };
        getContentResolver().registerContentObserver(Settings.System.CONTENT_URI, true, observer);
        receiver = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) { checkVolume(); }
        };
        IntentFilter f = new IntentFilter("android.media.VOLUME_CHANGED_ACTION");
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, f, Context.RECEIVER_EXPORTED);
        else registerReceiver(receiver, f);
    }

    private void checkVolume() {
        if (session == null) return;
        int v = volume();
        if (v == knownVolume) return;
        if (SystemClock.uptimeMillis() < ignoreVolumeUntil) { knownVolume = v; return; }
        int dir = v > knownVolume ? UP : DOWN;
        if (backupSteps == 0 || dir != backupDir) { backupBase = knownVolume; backupSteps = 0; backupDir = dir; }
        backupSteps++;
        Results.viaBackup++;
        countRawKey();
        knownVolume = v;
        provider.setCurrentVolume(v);
        handler.removeCallbacks(backupDone);
        if (backupSteps == 1) backupReading = speaking;
        if (speaking && Keys.message(this) == Keys.TAP) {
            backupSteps = 0;
            setVolume(backupBase);
            notificationAction(dir, "cadangan");
        } else {
            handler.postDelayed(backupDone, BACKUP_WINDOW_MS);
        }
    }

    private final Runnable backupDone = new Runnable() {
        @Override public void run() {
            int steps = backupSteps;
            backupSteps = 0;
            if (steps >= 2) {
                setVolume(backupBase);
                // This path cannot tell a double press from a hold, so both are treated the same.
                if (!backupReading) changeTrack(backupDir, "cadangan");
                else if (speaking) notificationAction(backupDir, "cadangan");
            } else {
                count(Results.VOL);
                Results.log(TestService.this, where() + "volume " + knownVolume + " (cadangan)");
            }
        }
    };

    // ---- Screen ----

    private void watchScreen() {
        screenReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                if (Intent.ACTION_SCREEN_OFF.equals(i.getAction())) {
                    keysThisScreenOff = 0;
                    Results.screenOffTimes++;
                    Results.log(TestService.this, "---- layar mati, musik " + (audio.isMusicActive() ? "jalan" : "tidak jalan"));
                    reassert();
                } else {
                    Results.log(TestService.this, "---- layar nyala lagi, tombol masuk selama mati: " + keysThisScreenOff);
                }
            }
        };
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(screenReceiver, f, Context.RECEIVER_EXPORTED);
        else registerReceiver(screenReceiver, f);
    }

    private void countRawKey() { if (!power.isInteractive()) keysThisScreenOff++; }

    // ---- Actions ----

    private void changeTrack(int dir, String path) {
        boolean next = dir == UP;
        count(next ? Results.NEXT : Results.PREV);
        Results.log(this, where() + (next ? "lagu berikutnya" : "lagu sebelumnya") + " (" + path + ")"
                + (audio.isMusicActive() ? "" : ", tidak ada musik yang jalan"));
        final MediaController before = Music.current(this);
        final String song = before == null ? "" : Music.title(before);
        if (!song.isEmpty()) {
            // The title is only compared, not logged.
            handler.postDelayed(new Runnable() {
                @Override public void run() {
                    Results.log(TestService.this, "    " + Reader.appName(TestService.this, before.getPackageName())
                            + (song.equals(Music.title(before)) ? ": lagu TIDAK berganti" : ": lagu berganti"));
                }
            }, 2500);
        }
        int code = next ? KeyEvent.KEYCODE_MEDIA_NEXT : KeyEvent.KEYCODE_MEDIA_PREVIOUS;
        Music.skipped(next ? 1 : -1);
        long t = SystemClock.uptimeMillis();
        audio.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0));
        audio.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0));
        feedback(dir);
        reassertSoon(700);
    }

    private void notificationAction(int dir, String path) {
        boolean repeat = dir == UP;
        count(repeat ? Results.REPEAT : Results.SKIP);
        Results.log(this, where() + (repeat ? "ulangi notifikasi " : "lewati notifikasi ") + (current + 1) + " (" + path + ")");
        vibrate();
        if (repeat) speakCurrent(); else nextNotification(true);
    }

    private void stopAll(String path) {
        count(Results.STOP);
        Results.log(this, where() + "stop semua notifikasi (" + path + ")");
        vibrate();
        tts.stop();
        finishSpeaking();
        earcon(DOWN);
    }

    /** Continue to the next notification in the queue, or finish after the last one. */
    private void nextNotification(boolean pressed) {
        if (current + 1 < queue.size()) {
            current++;
            speakCurrent();
            return;
        }
        if (pressed) tts.stop();
        finishSpeaking();
        if (pressed) earcon(DOWN);
    }

    private void changeVolume(int dir) {
        ignoreVolumeUntil = SystemClock.uptimeMillis() + 400;
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                dir == UP ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, 0);
        knownVolume = volume();
        provider.setCurrentVolume(knownVolume);
        count(Results.VOL);
        Results.log(this, where() + "volume " + knownVolume + " (utama)");
    }

    /** The volume keeps changing while the button is held. Going up is limited so it does not suddenly get loud. */
    private void startRamp(int dir) {
        rampDir = dir;
        rampLeft = dir == UP ? RAMP_UP_STEPS : maxVolume();
        ramp.run();
    }

    private static final int RAMP_MS = 180, RAMP_UP_STEPS = 5;
    private int rampDir, rampLeft;
    private final Runnable ramp = new Runnable() {
        @Override public void run() {
            handler.removeCallbacks(this);
            if (session == null || rampLeft-- <= 0 || !gesture.isPressed(SystemClock.uptimeMillis())) return;
            changeVolume(rampDir);
            handler.postDelayed(this, RAMP_MS);
        }
    };

    private void setVolume(int v) {
        ignoreVolumeUntil = SystemClock.uptimeMillis() + 400;
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, Math.max(0, Math.min(maxVolume(), v)), 0);
        knownVolume = volume();
        provider.setCurrentVolume(knownVolume);
    }

    private int volume() { return audio.getStreamVolume(AudioManager.STREAM_MUSIC); }
    private int maxVolume() { return audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC); }
    private void count(int what) { if (!power.isInteractive()) Results.screenOff[what]++; }
    private String where() { return power.isInteractive() ? "[layar nyala] " : "[LAYAR MATI] "; }

    private void feedback(int dir) { vibrate(); earcon(dir); }

    private void vibrate() {
        Vibrator v = getSystemService(Vibrator.class);
        if (v != null && v.hasVibrator()) {
            v.vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE));
        }
    }

    // Sounds play through the TTS engine, not this app, so media commands keep going to the music app.
    private void earcon(int dir) {
        if (ttsReady) tts.playEarcon(dir == UP ? "[naik]" : "[turun]", TextToSpeech.QUEUE_FLUSH, null, "bunyi");
    }

    // ---- Reading notifications ----

    private void startTts() {
        focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(speechAttributes()).build();
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override public void onInit(final int status) {
                handler.post(new Runnable() { @Override public void run() { ttsInit(status); } });
            }
        }, Voices.engine(this));
    }

    private static AudioAttributes speechAttributes() {
        return new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();
    }

    private void ttsInit(int status) {
        if (session == null) return;
        if (status != TextToSpeech.SUCCESS && !Voices.GOOGLE.equals(Voices.engine(this))) {
            Results.log(this, "Mesin suara menolak app ini, memakai suara Google");
            Voices.setEngine(this, Voices.GOOGLE);
            tts.shutdown();
            startTts();
            return;
        }
        if (status != TextToSpeech.SUCCESS) {
            Results.log(this, "Suara (TTS) tidak tersedia di HP ini");
            return;
        }
        ttsReady = true;
        if (!Voices.apply(this, tts)) {
            Results.log(this, "Suara bahasa Indonesia belum ada, memakai suara bawaan");
        }
        tts.setAudioAttributes(speechAttributes());
        tts.addEarcon("[naik]", getPackageName(), R.raw.naik);
        tts.addEarcon("[turun]", getPackageName(), R.raw.turun);
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) { }
            @Override public void onDone(String id) { ended(id); }
            @Override public void onError(String id) { ended(id); }
            @Override public void onStop(String id, boolean interrupted) { ended(id); }
        });
    }

    private void ended(final String id) {
        handler.post(new Runnable() {
            @Override public void run() { if (speaking && ("n" + utterance).equals(id)) nextNotification(false); }
        });
    }

    /** Called by Listener for every phone notification. The content is not written to the log. */
    void onNotification(StatusBarNotification sbn) {
        if (session == null) return;
        Reader.Note note = reader.read(this, sbn);
        if (note == null || !Reader.allowed(this, sbn.getPackageName())) return;
        String app = Reader.appName(this, sbn.getPackageName());
        chats.add(0, note);
        if (chats.size() > MAX_CHATS) chats.remove(MAX_CHATS);
        changed();
        if (!headsetConnected()) {
            Results.log(this, "Notifikasi " + app + " tidak dibacakan: TWS tidak tersambung");
            return;
        }
        Results.log(this, "Notifikasi " + app + " masuk antrean");
        enqueue(note);
    }

    private void enqueue(Reader.Note n) {
        if (queue.size() >= MAX_QUEUE) return;
        queue.add(n);
        if (!speaking) startReading(); else changed();
    }

    /** Start at the front of the queue; during a phone call, wait until it ends. */
    private void startReading() {
        handler.removeCallbacks(retryReading);
        if (queue.isEmpty() || speaking) return;
        if (!ttsReady || audio.getMode() != AudioManager.MODE_NORMAL) {
            handler.postDelayed(retryReading, RETRY_MS);
            return;
        }
        current = 0;
        speakCurrent();
    }

    /** The phone learns the earbud battery only a few seconds after connecting. */
    private static final long BATTERY_MS = 15_000;

    private final Runnable logBattery = new Runnable() {
        @Override public void run() {
            Results.log(TestService.this, "TWS " + (headsetConnected() ? "tersambung, " : "tidak tersambung, ")
                    + Battery.text(Battery.level(TestService.this)));
        }
    };

    private static final long BATTERY_CHECK_MS = 5_000;
    private int knownBattery = Battery.UNKNOWN;

    private final BudWatch budWatch = new BudWatch();

    boolean otherBudOn() { return budWatch.joined(SystemClock.elapsedRealtime()); }

    private final Runnable watchBattery = new Runnable() {
        @Override public void run() {
            boolean on = Battery.earbuds(TestService.this);
            int level = on ? Battery.level(TestService.this) : Battery.UNKNOWN;
            if (level != Battery.UNKNOWN && knownBattery != Battery.UNKNOWN && level != knownBattery) {
                Results.log(TestService.this, "Baterai TWS " + knownBattery + "% jadi " + level + "%");
            }
            if (level != Battery.UNKNOWN) knownBattery = level;
            BudWatch.Event e = budWatch.update(SystemClock.elapsedRealtime(), on, level);
            if (e == BudWatch.Event.JOINED) otherBudJoined();
            else if (e == BudWatch.Event.LEFT) changed();
            handler.postDelayed(this, BATTERY_CHECK_MS);
        }
    };

    /** Spoken through the earbuds because the phone is in a pocket. Joins the queue, so it does not cut off a message or a call. */
    private void otherBudJoined() {
        if (!Setup.warnBud(this)) return;
        Results.log(this, "Peringatan: earbud satunya mungkin menyala");
        String text = "Cek earbud satunya, sepertinya ikut menyala.";
        enqueue(new Reader.Note("VOLT", "Cek earbud", text, text));
        changed();
    }

    private final Runnable retryReading = new Runnable() { @Override public void run() { startReading(); } };

    private boolean headsetConnected() { return headsetConnected(audio); }

    static boolean headsetConnected(AudioManager audio) {
        for (AudioDeviceInfo i : audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
            switch (i.getType()) {
                case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP:
                case AudioDeviceInfo.TYPE_BLUETOOTH_SCO:
                case AudioDeviceInfo.TYPE_WIRED_HEADSET:
                case AudioDeviceInfo.TYPE_WIRED_HEADPHONES:
                case AudioDeviceInfo.TYPE_USB_HEADSET:
                case AudioDeviceInfo.TYPE_HEARING_AID:
                case AudioDeviceInfo.TYPE_BLE_HEADSET:
                case AudioDeviceInfo.TYPE_BLE_SPEAKER:
                    return true;
                default:
            }
        }
        return false;
    }

    private void speakCurrent() {
        utterance++;
        Voices.apply(this, tts);
        audio.requestAudioFocus(focus);
        speaking = tts.speak(queue.get(current).spoken, TextToSpeech.QUEUE_FLUSH, new Bundle(), "n" + utterance)
                == TextToSpeech.SUCCESS;
        if (speaking) changed(); else finishSpeaking();
    }

    private void finishSpeaking() {
        speaking = false;
        queue.clear();
        utterance++;
        audio.abandonAudioFocusRequest(focus);
        changed();
    }

    // ---- Turning on and off with the earbuds ----

    /** Earbuds often drop briefly when swapped, so wait before stopping. */
    static final long TWS_GONE_MS = 20_000;

    void onTws(boolean on) {
        handler.removeCallbacks(twsGone);
        if (on) return;
        budWatch.reset(); // the regular check can miss a brief disconnect
        handler.postDelayed(twsGone, TWS_GONE_MS);
    }

    private final Runnable twsGone = new Runnable() {
        @Override public void run() {
            if (headsetConnected()) return;
            Results.log(TestService.this, "TWS lepas, berhenti sendiri");
            stopSelf();
        }
    };

    // ---- Service ----

    private void showForeground() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Mode Mengemudi", NotificationManager.IMPORTANCE_LOW));
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop = PendingIntent.getService(this, 1,
                new Intent(this, TestService.class).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("Mode Mengemudi aktif")
                .setContentText("Tombol volume mengatur lagu dan pesan")
                .setContentIntent(open).setOngoing(true)
                .addAction(new Notification.Action.Builder(null, "Berhenti", stop).build())
                .build();
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(1, n);
        }
    }

    @Override public void onDestroy() {
        if (running && session != null) {
            handler.removeCallbacksAndMessages(null);
            session.setActive(false);
            session.release();
            session = null;
            audio.unregisterAudioPlaybackCallback(playbackCallback);
            getContentResolver().unregisterContentObserver(observer);
            unregisterReceiver(receiver);
            unregisterReceiver(screenReceiver);
            audio.abandonAudioFocusRequest(focus);
            tts.stop();
            tts.shutdown();
            if (wakeLock.isHeld()) wakeLock.release();
            running = false;
            instance = null;
            Results.log(this, "Mode mengemudi berhenti");
            changed();
        }
        super.onDestroy();
    }
}
