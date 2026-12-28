package id.driveapp.ujitombol;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.view.View;

/**
 * Earbud card: battery ring, case, and status. Information only, not pressable. Earbuds do not say which side is on,
 * so the case is drawn instead of the left or right earbud. When the battery looks suspicious, the card colours invert and the case vibrates.
 */
@SuppressLint("ViewConstructor")
final class Gauge extends View {
    private static final float RADIUS = 68, FROM = 160, SWEEP = 220;
    private static final int LEVEL_MS = 500, ALERT_MS = 450, BLINK_MS = 900;
    private final Screen s;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable box, arcs;
    private final int alertCard, alertInk, alertLine, alertTick;
    private boolean connected, warn;
    private int level = Battery.UNKNOWN;
    /** arc: how full the ring is. alert: 0 normal card, 1 warning card. glow: brightness of the vibration. */
    private float arc, alert, glow = 1;
    private ValueAnimator filling, turning, blinking;

    Gauge(Screen s) {
        super(s);
        this.s = s;
        box = s.getDrawable(R.drawable.i_case).mutate();
        arcs = s.getDrawable(R.drawable.i_case_arcs).mutate();
        boolean dark = s.p.dark;
        alertCard = dark ? 0xFFFFFFFF : 0xFF141517;
        alertInk = dark ? 0xFF0C0C0D : 0xFFFFFFFF;
        alertLine = dark ? 0xFFDDDEE1 : 0xFF3A3A3E;
        alertTick = dark ? 0xFFA9ABB0 : 0xFF66666B;
        setBackground(s.cardShape(20));
        describe();
    }

    void set(boolean connected, int level, boolean warn) {
        if (!connected) level = Battery.UNKNOWN;
        warn &= connected;
        if (this.connected == connected && this.level == level && this.warn == warn) return;
        boolean turned = this.warn != warn;
        this.warn = warn;
        this.connected = connected;
        this.level = level;
        describe();
        if (filling != null) filling.cancel();
        filling = run(arc, Math.max(0, level) / 100f, LEVEL_MS, new Step() { @Override public void to(float v) { arc = v; } });
        if (turned) {
            if (turning != null) turning.cancel();
            turning = run(alert, warn ? 1 : 0, ALERT_MS, new Step() { @Override public void to(float v) { alert = v; } });
            blink();
        }
        invalidate();
    }

    private interface Step { void to(float v); }

    private ValueAnimator run(float from, float to, int ms, final Step step) {
        ValueAnimator a = ValueAnimator.ofFloat(from, to).setDuration(ms);
        a.setInterpolator(Motion.STD);
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                step.to((Float) a.getAnimatedValue());
                invalidate();
            }
        });
        a.start();
        return a;
    }

    /** The vibration runs only while the warning applies and the card is visible. */
    private void blink() {
        if (blinking != null) blinking.cancel();
        blinking = null;
        glow = 1;
        if (!warn || !isAttachedToWindow() || getWindowVisibility() != VISIBLE || !ValueAnimator.areAnimatorsEnabled()) return;
        blinking = ValueAnimator.ofFloat(0.2f, 1).setDuration(BLINK_MS);
        blinking.setRepeatMode(ValueAnimator.REVERSE);
        blinking.setRepeatCount(ValueAnimator.INFINITE);
        blinking.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                glow = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        blinking.start();
    }

    @Override protected void onWindowVisibilityChanged(int v) {
        super.onWindowVisibilityChanged(v);
        blink();
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        blink();
    }

    private String status() { return warn ? "Cek earbud satunya" : connected ? "TWS tersambung" : "Tidak aktif"; }

    private void describe() { setContentDescription(status() + (connected ? ", " + Battery.text(level) : "")); }

    @Override protected void onDraw(Canvas c) {
        float d = s.getResources().getDisplayMetrics().density;
        int ink = Palette.mix(s.p.text, alertInk, alert);
        paint.setStyle(Paint.Style.FILL);
        if (alert > 0) {
            paint.setColor(alertCard);
            paint.setAlpha(Math.round(alert * 255));
            c.drawRoundRect(0, 0, getWidth(), getHeight(), 20 * d, 20 * d, paint);
        }
        c.save();
        // Drawn on a 148 x 166 dp area, the same as the design, centred in the card.
        c.translate(getWidth() / 2f, 0);
        c.scale(d, d);
        c.translate(-74, 18);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(1);
        paint.setColor(Palette.mix(s.p.tick, alertTick, alert));
        for (int i = 0; i <= 30; i++) {
            double a = Math.toRadians(-110 + i * 220 / 30.0);
            float x = (float) Math.sin(a), y = (float) -Math.cos(a), end = i % 5 == 0 ? 61 : 59;
            c.drawLine(74 + 54 * x, 74 + 54 * y, 74 + end * x, 74 + end * y, paint);
        }
        paint.setStrokeWidth(2.5f);
        paint.setColor(Palette.mix(s.p.line, alertLine, alert));
        c.drawArc(74 - RADIUS, 74 - RADIUS, 74 + RADIUS, 74 + RADIUS, FROM, SWEEP, false, paint);
        if (arc > 0) {
            paint.setColor(Palette.mix(s.p.solid, alertInk, alert));
            c.drawArc(74 - RADIUS, 74 - RADIUS, 74 + RADIUS, 74 + RADIUS, FROM, SWEEP * arc, false, paint);
        }
        boolean known = level != Battery.UNKNOWN;
        // Without a battery number, the case moves up to the centre of the ring.
        c.translate(74 - 40.5f, known ? 58 : 45);
        box.setBounds(0, 0, 81, 37);
        box.setTint(connected ? ink : s.p.off);
        box.draw(c);
        if (alert > 0) {
            arcs.setBounds(0, 0, 81, 37);
            arcs.setTint(ink);
            arcs.setAlpha(Math.round(alert * glow * 255));
            arcs.draw(c);
        }
        c.restore();

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ink);
        paint.setTextAlign(Paint.Align.CENTER);
        if (known) {
            paint.setTypeface(s.face(600));
            paint.setTextSize(27 * d);
            c.drawText(Math.round(arc * 100) + "%", getWidth() / 2f, (18 + 27 + 23) * d, paint);
        }
        paint.setTypeface(s.face(warn ? 600 : 500));
        paint.setTextSize(s.sp(15));
        // Large text on a narrow card: shrink it, never cut it off.
        float room = getWidth() - 20 * d, wide = paint.measureText(status());
        if (wide > room) paint.setTextSize(paint.getTextSize() * room / wide);
        c.drawText(status(), getWidth() / 2f, getHeight() - 21 * d, paint);
    }
}
