package id.driveapp.ujitombol;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

/** Sakelar hidup/mati. */
@SuppressLint("ViewConstructor")
final class Toggle extends View {
    interface Change { void to(boolean on); }

    private final Palette p;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private boolean on;
    private float at;
    private ValueAnimator move;

    Toggle(Screen s, String name, boolean on, final Change change) {
        super(s);
        p = s.p;
        density = s.getResources().getDisplayMetrics().density;
        this.on = on;
        at = on ? 1 : 0;
        setContentDescription(name);
        setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                set(!Toggle.this.on);
                change.to(Toggle.this.on);
            }
        });
    }

    boolean isOn() { return on; }

    void set(boolean to) {
        if (on == to) return;
        on = to;
        if (move != null) move.cancel();
        move = ValueAnimator.ofFloat(at, to ? 1 : 0).setDuration(150);
        move.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                at = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        move.start();
    }

    @Override protected void onDraw(Canvas c) {
        float h = getHeight(), r = h / 2, gap = 4 * density;
        paint.setColor(Palette.mix(p.line, p.solid, at));
        c.drawRoundRect(0, 0, getWidth(), h, r, r, paint);
        paint.setColor(Palette.mix(p.dim, p.solidInk, at));
        c.drawCircle(r + (getWidth() - h) * at, r, r - gap, paint);
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo i) {
        super.onInitializeAccessibilityNodeInfo(i);
        i.setClassName("android.widget.Switch");
        i.setCheckable(true);
        i.setChecked(on);
    }
}
