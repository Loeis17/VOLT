package id.driveapp.ujitombol;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** One music app on the middle card: cover, title, song position, and buttons. */
@SuppressLint("ViewConstructor")
final class PlayerPage extends FrameLayout implements Pager.Drift {
    private static final int TICK_MS = 250;
    private static final int LIGHT = 0xFFFFFFFF, SOFT = 0xFFEDEDEF, INK = 0xFF0C0C0D, TRACK = 0x61FFFFFF;

    private final Screen s;
    final String pkg, name;
    private final Runnable recolored;
    private final Cover cover;
    private final LinearLayout player, empty;
    private final Slide titles, artists, nows, ends;
    private final TextView title, artist, now, end, emptyText, emptyButton;
    private final ImageView prev, play, next;
    private final GradientDrawable playShape;
    private final Bar bar;
    private MediaController music;
    private MediaMetadata song;
    private PlaybackState state;
    private boolean ticking;
    private int playIcon;

    PlayerPage(Screen s, String pkg, String name, Runnable recolored) {
        super(s);
        this.s = s;
        this.pkg = pkg;
        this.name = name;
        this.recolored = recolored;

        player = s.column();
        player.setGravity(Gravity.BOTTOM);
        player.setPadding(s.dp(18), s.dp(52), s.dp(18), s.dp(18));
        player.setClipToPadding(false); // the title slides to the card edge without being cut off
        title = s.line("", 26, s.p.text, 600);
        artist = s.line("", 16, s.p.dim, 400);
        player.addView(title);
        player.addView(artist, s.box(-1, -2, 3));
        bar = new Bar();
        player.addView(bar, s.box(-1, s.dp(3), 14));
        LinearLayout times = s.row();
        now = s.line("", 13, s.p.dim, 400);
        end = s.line("", 13, s.p.dim, 400);
        now.setFontFeatureSettings("tnum");
        end.setFontFeatureSettings("tnum");
        end.setGravity(Gravity.END);
        times.addView(now, s.share(-2, 0));
        times.addView(end, s.share(-2, 0));
        player.addView(times, s.box(-1, -2, 7));
        titles = new Slide(title, 120, 120, true);
        artists = new Slide(artist, 120, 175, true);
        nows = new Slide(now, 200, 200, false);
        ends = new Slide(end, 150, 200, false);
        LinearLayout keys = s.row();
        keys.setGravity(Gravity.CENTER);
        prev = s.round(R.drawable.i_prev, 30, 60, s.p.text, null, "Lagu sebelumnya", new Runnable() {
            @Override public void run() { skip(-1); }
        });
        playShape = s.shape(s.p.solid, 34);
        play = s.round(R.drawable.i_play, 30, 68, s.p.solidInk, playShape, "Putar", new Runnable() {
            @Override public void run() { toggle(); }
        });
        next = s.round(R.drawable.i_next, 30, 60, s.p.text, null, "Lagu berikutnya", new Runnable() {
            @Override public void run() { skip(1); }
        });
        keys.addView(prev, new LinearLayout.LayoutParams(s.dp(60), s.dp(60)));
        LinearLayout.LayoutParams mid = new LinearLayout.LayoutParams(s.dp(68), s.dp(68));
        mid.setMargins(s.dp(34), 0, s.dp(34), 0);
        keys.addView(play, mid);
        keys.addView(next, new LinearLayout.LayoutParams(s.dp(60), s.dp(60)));
        player.addView(keys, s.box(-1, -2, 14));

        empty = s.column();
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(s.dp(24), s.dp(52), s.dp(24), s.dp(24));
        emptyText = s.label("", 17, s.p.dim, 400);
        emptyText.setGravity(Gravity.CENTER);
        empty.addView(emptyText);
        emptyButton = s.pill("", 17, s.p.solidInk, s.p.solid, 29);
        emptyButton.setPadding(s.dp(28), 0, s.dp(28), 0);
        Screen.press(emptyButton, new Runnable() { @Override public void run() { emptyAction(); } });
        empty.addView(emptyButton, s.box(-2, s.dp(58), 18));

        cover = new Cover(s, new Cover.Amount() { @Override public void is(float v) { recolor(); } });
        addView(cover, new LayoutParams(-1, -1));
        addView(player, new LayoutParams(-1, -1));
        addView(empty, new LayoutParams(-1, -1));
        player.setVisibility(GONE);
        showEmpty();
    }

    /** Carries over the old card's content when the view is rebuilt after a theme change. */
    void take(PlayerPage old) {
        cover.take(old.cover);
        song = old.song;
        state = old.state;
        if (song != null) showSong(true);
    }

    @Override public void drift(float d) {
        // The cover moves at 60% of the finger, its content runs ahead.
        cover.setTranslationX(-0.4f * d * getWidth());
        Pager.drift(player, d);
        Pager.drift(empty, d);
    }

    // ---- Link to the music app ----

    private final MediaController.Callback callback = new MediaController.Callback() {
        @Override public void onMetadataChanged(MediaMetadata m) {
            song = m;
            showSong(false);
        }
        @Override public void onPlaybackStateChanged(PlaybackState st) {
            state = st;
            showState();
        }
        @Override public void onSessionDestroyed() { bind(null); }
    };

    /** Permissions or apps can change while the screen is away. */
    void recheck() { if (song == null) showEmpty(); }

    void bind(MediaController m) {
        if (m == null && music == null && song == null) return; // still empty, no need to look for the app again
        if (m != null && music != null && m.getSessionToken().equals(music.getSessionToken())) return;
        release();
        music = m;
        song = m == null ? null : m.getMetadata();
        state = m == null ? null : m.getPlaybackState();
        if (m != null) m.registerCallback(callback);
        showSong(true);
    }

    void release() {
        if (music != null) music.unregisterCallback(callback);
        music = null;
        ticking = false;
        removeCallbacks(tick);
        removeCallbacks(relax);
        titles.dim(false);
        artists.dim(false);
    }

    boolean playing() { return music != null && Music.playing(music); }

    private void toggle() {
        if (music == null) return;
        if (Music.playing(music)) music.getTransportControls().pause(); else music.getTransportControls().play();
    }

    /** The card responds at once, the new song follows when the music app is ready. */
    private void skip(int dir) {
        if (music == null) return;
        Music.skipped(dir);
        cover.press(dir);
        titles.dim(true);
        artists.dim(true);
        removeCallbacks(relax);
        postDelayed(relax, Cover.RELAX_MS);
        if (dir > 0) music.getTransportControls().skipToNext(); else music.getTransportControls().skipToPrevious();
    }

    private final Runnable relax = new Runnable() {
        @Override public void run() {
            titles.dim(false);
            artists.dim(false);
        }
    };

    // ---- Display ----

    /** @param calm true when the card has just opened: content appears at once, without the song change animation */
    private void showSong(boolean calm) {
        String t = text(MediaMetadata.METADATA_KEY_TITLE);
        boolean has = !t.isEmpty();
        player.setVisibility(has ? VISIBLE : GONE);
        empty.setVisibility(has ? GONE : VISIBLE);
        String a = text(MediaMetadata.METADATA_KEY_ARTIST);
        if (a.isEmpty()) a = name;
        String was = titles.text();
        if (calm || !has || was.isEmpty()) {
            titles.jump(t);
            artists.jump(a);
        } else {
            int dir = Music.direction();
            if (!t.equals(was)) {
                titles.change(t, dir);
                nows.change(nows.text(), dir);
                ends.change(ends.text(), dir);
                bar.empty();
                cover.turn(dir);
            }
            if (!t.equals(was) || !a.equals(artists.text())) artists.change(a, dir);
        }
        cover.set(has ? Music.cover(song) : null);
        if (!has) showEmpty();
        showState();
    }

    private String text(String key) {
        CharSequence c = song == null ? null : song.getText(key);
        return c == null ? "" : c.toString();
    }

    private void showState() {
        boolean on = state != null && (state.getState() == PlaybackState.STATE_PLAYING || state.getState() == PlaybackState.STATE_BUFFERING);
        int icon = on ? R.drawable.i_pause : R.drawable.i_play;
        if (icon != playIcon) {
            playIcon = icon;
            play.setImageResource(icon);
            play.setContentDescription(on ? "Jeda" : "Putar");
        }
        showTime();
        boolean run = on && song != null && music != null;
        if (run) Music.remember(s, pkg, music.getPackageName());
        if (run && !ticking) postDelayed(tick, TICK_MS);
        if (!run) removeCallbacks(tick);
        ticking = run;
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            showTime();
            postDelayed(this, TICK_MS);
        }
    };

    private void showTime() {
        long length = Music.length(song), at = Music.position(state, length);
        bar.set(length > 0 ? at / (float) length : 0);
        nows.put(length > 0 ? clock(at) : "");
        ends.put(length > 0 ? clock(length) : "");
    }

    private static void put(TextView v, String t) { if (!t.contentEquals(v.getText())) v.setText(t); }

    static String clock(long ms) {
        long sec = ms / 1000;
        return sec / 60 + "." + (sec % 60 < 10 ? "0" : "") + sec % 60;
    }

    private void showEmpty() {
        boolean allowed = Listener.granted(s);
        boolean installed = Music.launcher(s, pkg) != null;
        put(emptyText, !allowed ? "Lagu belum bisa dikenali. Beri izin baca notifikasi dulu."
                : installed ? "Belum ada lagu di " + name : name + " belum terpasang di HP ini");
        put(emptyButton, allowed ? "Buka " + name : "Beri izin");
        emptyButton.setVisibility(!allowed || installed ? VISIBLE : GONE);
    }

    private void emptyAction() {
        if (!Listener.granted(s)) {
            SetupActivity.openAccess(s);
            return;
        }
        Intent open = Music.launcher(s, pkg);
        if (open != null) s.startActivity(open);
        else Toast.makeText(s, name + " belum terpasang", Toast.LENGTH_SHORT).show();
    }

    // ---- Colours: white on top of a cover, normal colours on a plain card ----

    int ink() { return Palette.mix(s.p.text, LIGHT, cover == null ? 0 : cover.covered()); }
    int faint() { return Palette.mix(s.p.dim, 0xFFDCDCE0, cover == null ? 0 : cover.covered()); }

    private void recolor() {
        float v = cover == null ? 0 : cover.covered();
        int soft = Palette.mix(s.p.dim, SOFT, v);
        title.setTextColor(ink());
        artist.setTextColor(soft);
        now.setTextColor(soft);
        end.setTextColor(soft);
        prev.setColorFilter(ink());
        next.setColorFilter(ink());
        playShape.setColor(Palette.mix(s.p.solid, LIGHT, v));
        play.setColorFilter(Palette.mix(s.p.solidInk, INK, v));
        bar.color(Palette.mix(s.p.line, TRACK, v), ink());
        recolored.run();
    }

    private final class Bar extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int track = s.p.line, fill = s.p.solid;
        private float at, live;
        private ValueAnimator emptying;

        Bar() { super(s); }

        void color(int track, int fill) {
            this.track = track;
            this.fill = fill;
            invalidate();
        }

        /** The song changed: the old content recedes first, then follows the new song. */
        void empty() {
            if (emptying != null) emptying.cancel();
            emptying = ValueAnimator.ofFloat(at, 0).setDuration(260);
            emptying.setInterpolator(Motion.STD);
            emptying.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator a) {
                    at = (Float) a.getAnimatedValue();
                    invalidate();
                    if (a.getAnimatedFraction() < 1) return;
                    emptying = null;
                    set(live);
                }
            });
            emptying.start();
        }

        void set(float to) {
            live = to;
            if (emptying != null) return;
            // Skip a redraw when the shift is less than half a pixel.
            if (getWidth() > 0 && Math.abs(to - at) * getWidth() < 0.5f && to != 0) return;
            at = to;
            invalidate();
        }

        @Override protected void onDraw(Canvas c) {
            float h = getHeight(), r = h / 2;
            paint.setColor(track);
            c.drawRoundRect(0, 0, getWidth(), h, r, r, paint);
            if (at <= 0) return;
            paint.setColor(fill);
            c.drawRoundRect(0, 0, Math.max(h, getWidth() * at), h, r, r, paint);
        }
    }
}
