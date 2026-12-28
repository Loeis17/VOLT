package id.driveapp.ujitombol;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Album cover as the card background. When the song changes, the new cover flows in from the song's direction with a wavy edge,
 * led by its own blurred colours. All images are prepared off the main thread; each frame only computes positions.
 */
@SuppressLint("ViewConstructor")
final class Cover extends View {
    interface Amount { void is(float covered); }

    /** Music apps often send the title first and the cover later, so the old cover is held briefly. */
    static final long WAIT_MS = 600;
    static final int FLOOD_MS = 800;
    /** A press with no result: the cover returns to its place. */
    static final long RELAX_MS = 1_200;
    private static final long TURN_MS = 3_000;
    private static final int LEAD_MS = 680, LAG_MS = 110, STEP_DP = 8, BLUR = 100;
    private static final float[] STOPS = {0f, 0.13f, 0.26f, 0.34f, 0.49f, 0.66f, 1f};
    private static final int[] SHADE = {0xB3000000, 0x9E000000, 0x1A000000, 0x1F000000, 0x9E000000, 0xCC000000, 0xE6000000};
    private static final ExecutorService WORK = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    /** The cover cropped to the card size, and its small blurred copy. */
    private static final class Pic {
        final Bitmap full, blur;
        final BitmapShader sharp, soft;

        Pic(Bitmap full, Bitmap blur) {
            this.full = full;
            this.blur = blur;
            sharp = new BitmapShader(full, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            soft = new BitmapShader(blur, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        }
    }

    private final Paint flat = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint fluid = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint shade = new Paint(Paint.DITHER_FLAG);
    private final Matrix matrix = new Matrix();
    private final Path wave = new Path();
    private final Rect area = new Rect();
    private final float dp;
    private final Amount listener;
    private Bitmap source;
    private Pic shown, old, waiting;
    private int job;

    /** Plain fade, used when either side has no cover. */
    private float fade = 1, covered;
    private ValueAnimator fading;
    /** Flow of the new cover: elapsed time in milliseconds, or -1 when not flowing. */
    private float flood = -1;
    private ValueAnimator flooding;
    private int dir = 1, waitingDir;
    private int turn;
    private long turnedAt;
    /** The cover shifts slightly when a button is pressed. leftX and leftScale: its last position when it starts to leave. */
    private float lean, leftX, leftScale = 1;
    private int leanDir = 1;
    private ValueAnimator leaning;

    Cover(Context c, Amount listener) {
        super(c);
        this.listener = listener;
        dp = c.getResources().getDisplayMetrics().density;
    }

    void set(Bitmap b) {
        MAIN.removeCallbacks(clear);
        if (b == null) {
            job++;
            if (source != null) MAIN.postDelayed(clear, WAIT_MS);
        } else {
            render(b);
        }
    }

    /** The song changed in this direction: the next cover to arrive flows in, once only. */
    void turn(int dir) {
        turn = dir;
        turnedAt = SystemClock.uptimeMillis();
    }

    /** Instant response when a song button is pressed, before the music app sends the new song. */
    void press(int dir) {
        if (shown == null) return;
        leanDir = dir;
        lean(1);
        MAIN.removeCallbacks(relax);
        MAIN.postDelayed(relax, RELAX_MS);
    }

    private final Runnable relax = new Runnable() { @Override public void run() { lean(0); } };

    private void lean(float to) {
        if (leaning != null) leaning.cancel();
        if (lean == to) return;
        leaning = ValueAnimator.ofFloat(lean, to).setDuration(180);
        leaning.setInterpolator(Motion.DEC);
        leaning.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                lean = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        leaning.start();
    }

    /** Moves the cover from the old card when the view is rebuilt, without drawing it again. */
    void take(Cover other) {
        source = other.source;
        shown = other.waiting != null ? other.waiting : other.shown;
        covered = shown == null ? 0 : 1;
        listener.is(covered);
    }

    float covered() { return covered; }
    boolean flooding() { return flood >= 0; }

    private final Runnable clear = new Runnable() {
        @Override public void run() {
            source = null;
            stopFlood();
            fadeTo(null);
        }
    };

    private void render(final Bitmap src) {
        final int id = ++job, w = getWidth(), h = getHeight();
        final Bitmap before = source;
        final Pic ready = waiting != null ? waiting : shown;
        if (w == 0 || h == 0) {
            source = src; // drawn once the size is known
            return;
        }
        WORK.execute(new Runnable() {
            @Override public void run() {
                final Pic done;
                final boolean same;
                try {
                    same = before != null && ready != null && (src == before || src.sameAs(before));
                    done = same && ready.full.getWidth() == w && ready.full.getHeight() == h ? ready : bake(src, w, h);
                } catch (RuntimeException e) {
                    return; // the image is broken or already recycled by the music app: keep the current cover
                }
                MAIN.post(new Runnable() {
                    @Override public void run() {
                        if (id != job) return;
                        source = src;
                        if (done == ready) return;
                        if (same) resized(done); else swap(done);
                    }
                });
            }
        });
    }

    private static Pic bake(Bitmap src, int w, int h) {
        if (src.getConfig() == Bitmap.Config.HARDWARE) src = src.copy(Bitmap.Config.ARGB_8888, false);
        Bitmap full = crop(src, w, h), blur = Bitmap.createBitmap(BLUR, BLUR, Bitmap.Config.ARGB_8888);
        new Canvas(blur).drawBitmap(crop(src, BLUR * 2, BLUR * 2 * h / w), null, new Rect(0, 0, BLUR, BLUR), new Paint(Paint.FILTER_BITMAP_FLAG));
        soften(blur);
        full.setHasAlpha(false);
        blur.setHasAlpha(false);
        full.prepareToDraw();
        blur.prepareToDraw();
        return new Pic(full, blur);
    }

    private static Bitmap crop(Bitmap src, int w, int h) {
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(0xFF1B1B1D);
        float k = Math.max(w / (float) src.getWidth(), h / (float) src.getHeight());
        Matrix m = new Matrix();
        m.setScale(k, k);
        m.postTranslate((w - src.getWidth() * k) / 2, (h - src.getHeight() * k) / 2);
        c.drawBitmap(src, m, new Paint(Paint.FILTER_BITMAP_FLAG));
        return out;
    }

    /** Three box blurs in both directions, very close to a Gaussian blur. */
    private static void soften(Bitmap b) {
        int[] a = new int[BLUR * BLUR], t = new int[BLUR * BLUR];
        b.getPixels(a, 0, BLUR, 0, 0, BLUR, BLUR);
        for (int pass = 0; pass < 3; pass++) {
            average(a, t);
            average(t, a);
        }
        b.setPixels(a, 0, BLUR, 0, 0, BLUR, BLUR);
    }

    /** Horizontal average whose result is written sideways, so the second call handles the vertical direction. */
    private static void average(int[] in, int[] out) {
        final int r = 5, n = 2 * r + 1;
        for (int y = 0; y < BLUR; y++) {
            for (int x = 0; x < BLUR; x++) {
                int red = 0, green = 0, blue = 0;
                for (int i = -r; i <= r; i++) {
                    int c = in[y * BLUR + Math.max(0, Math.min(BLUR - 1, x + i))];
                    red += c >> 16 & 255;
                    green += c >> 8 & 255;
                    blue += c & 255;
                }
                out[x * BLUR + y] = 0xFF000000 | red / n << 16 | green / n << 8 | blue / n;
            }
        }
    }

    // ---- Transitions ----

    private void resized(Pic next) {
        if (waiting != null) waiting = next; else shown = next;
        if (covered < 1 && fading == null) fadeTo(next);
        invalidate();
    }

    private void swap(Pic next) {
        int way = SystemClock.uptimeMillis() - turnedAt < TURN_MS ? turn : 0;
        turn = 0;
        if (flooding()) {
            // Pressed quickly: finish this flow faster, then continue to the latest cover.
            waiting = next;
            waitingDir = way == 0 ? dir : way;
            run(flood, Math.max(1, Math.round((FLOOD_MS - flood) / 3)));
        } else if (way != 0 && shown != null && covered >= 1 && ValueAnimator.areAnimatorsEnabled()) {
            flow(next, way);
        } else {
            fadeTo(next);
        }
    }

    private void flow(Pic next, int way) {
        if (fading != null) fading.cancel();
        fade = 1;
        leave(next);
        dir = way;
        Motion.fast(this, true);
        run(0, FLOOD_MS);
    }

    /** The old cover leaves from its last position, the new one starts from rest. */
    private void leave(Pic next) {
        MAIN.removeCallbacks(relax);
        if (leaning != null) leaning.cancel();
        leftX = leanX();
        leftScale = leanScale();
        lean = 0;
        old = shown;
        shown = next;
    }

    private float leanX() { return -leanDir * 8 * dp * lean; }
    private float leanScale() { return 1 + 0.05f * lean; }

    private void run(float from, int ms) {
        if (flooding != null) flooding.cancel();
        flood = from;
        flooding = ValueAnimator.ofFloat(from, FLOOD_MS).setDuration(ms);
        flooding.setInterpolator(null);
        flooding.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                flood = (Float) a.getAnimatedValue();
                if (flood >= FLOOD_MS) arrived();
                invalidate();
            }
        });
        flooding.start();
    }

    private void arrived() {
        flood = -1;
        old = null;
        Motion.fast(this, false);
        final Pic next = waiting;
        waiting = null;
        if (next == null) return;
        final int way = waitingDir;
        post(new Runnable() {
            @Override public void run() {
                if (shown != null && !flooding()) flow(next, way);
            }
        });
    }

    private void stopFlood() {
        if (flooding != null) flooding.cancel();
        flood = -1;
        waiting = null;
        Motion.fast(this, false);
    }

    private void fadeTo(Pic next) {
        if (fading != null) fading.cancel();
        leave(next);
        fade = 0;
        final float from = covered, to = next == null ? 0 : 1;
        fading = ValueAnimator.ofFloat(0, 1).setDuration(Screen.FADE_MS);
        fading.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                fade = a.getAnimatedFraction();
                if (fade >= 1) old = null;
                covered = from + (to - from) * fade;
                listener.is(covered);
                invalidate();
            }
        });
        fading.start();
    }

    // ---- Drawing ----

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        area.set(0, 0, w, h);
        shade.setShader(new LinearGradient(0, 0, 0, h, SHADE, STOPS, Shader.TileMode.CLAMP));
        if (source != null && w > 0 && h > 0) render(source);
    }

    @Override protected void onDraw(Canvas c) {
        if (flooding()) {
            drawFlood(c);
        } else {
            if (old != null) picture(c, old, leftX, leftScale, shown == null ? 1 - fade : 1);
            if (shown != null) picture(c, shown, leanX(), leanScale(), old == null && covered >= 1 ? 1 : fade);
        }
        // The dark layer behind the text stays still, only the image below it moves.
        if (covered <= 0) return;
        shade.setAlpha(Math.round(covered * 255));
        c.drawRect(area, shade);
    }

    private void drawFlood(Canvas c) {
        float w = getWidth(), p = Motion.at(Motion.SOFT, flood / LEAD_MS), q = Motion.at(Motion.SOFT, (flood - LAG_MS) / (FLOOD_MS - LAG_MS));
        if (p < 1) {
            picture(c, old, leftX - dir * 50 * dp * p, leftScale, 1);
            c.drawColor(Math.round(0.4f * p * 255) << 24);
        }
        if (q < 1) {
            place(shown.soft, shown.blur, 0, 1);
            shape(p, 0.6f + 2.6f * p, w);
            c.drawPath(wave, fluid);
        }
        place(shown.sharp, shown.full, dir * 46 * dp * (1 - q) + leanX(), 1.14f - 0.14f * q + leanScale() - 1);
        if (q < 1) {
            shape(q, 2.2f + 2.4f * q, w);
            c.drawPath(wave, fluid);
        } else {
            c.drawRect(area, fluid);
        }
    }

    /** The area behind the wavy edge. p 0: fully outside the card, p 1: covers the card. */
    private void shape(float p, float phase, float w) {
        float edge = w + (70 - (w / dp + 140) * p) * dp, amp = 44 * dp * (float) Math.sin(Math.PI * p);
        float side = dir > 0 ? w + 200 * dp : -200 * dp;
        int last = (int) Math.ceil(getHeight() / (STEP_DP * dp));
        wave.rewind();
        wave.moveTo(side, 0);
        float px = 0, py = 0;
        for (int i = 0; i <= last; i++) {
            float y = i * STEP_DP;
            float x = edge + amp * (float) (Math.sin(y / 62 + phase) + 0.45 * Math.sin(y / 27 - 1.4 * phase));
            if (dir < 0) x = w - x;
            y *= dp;
            // Curve through the midpoints, so the edge is smooth without corners.
            if (i == 0) wave.lineTo(x, y); else wave.quadTo(px, py, (px + x) / 2, (py + y) / 2);
            px = x;
            py = y;
        }
        wave.lineTo(px, py);
        wave.lineTo(side, py);
        wave.close();
    }

    private void picture(Canvas c, Pic pic, float x, float scale, float alpha) {
        if (x == 0 && scale == 1) {
            flat.setAlpha(Math.round(alpha * 255));
            c.drawBitmap(pic.full, null, area, flat);
            return;
        }
        place(pic.sharp, pic.full, x, scale);
        fluid.setAlpha(Math.round(alpha * 255));
        c.drawRect(area, fluid);
        fluid.setAlpha(255);
    }

    /** The image fills the card, then is scaled from the centre and shifted. Exposed edges are filled with the outermost pixels. */
    private void place(BitmapShader s, Bitmap b, float x, float scale) {
        float w = getWidth(), h = getHeight();
        matrix.setScale(w / b.getWidth(), h / b.getHeight());
        matrix.postScale(scale, scale, w / 2, h / 2);
        matrix.postTranslate(x, 0);
        s.setLocalMatrix(matrix);
        fluid.setShader(s);
    }
}
