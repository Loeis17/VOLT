package id.driveapp.ujitombol;

import android.animation.ValueAnimator;
import android.widget.TextView;

/** One text whose content changes: the old one leaves, then the new one enters from the song's direction. */
final class Slide {
    private final TextView v;
    private final int out, in, length;
    private final float away, from;
    private String target = "";
    private ValueAnimator anim;
    private boolean swapped;

    /** @param moves true for a title that also slides, false for numbers that only fade */
    Slide(TextView v, int out, int in, boolean moves) {
        this.v = v;
        this.out = out;
        this.in = in;
        length = in + (moves ? 380 : 200);
        float d = v.getResources().getDisplayMetrics().density;
        away = moves ? 24 * d : 0;
        from = moves ? 44 * d : 0;
    }

    String text() { return target; }

    /** Change without motion. If the old text is still leaving, the new content appears when its turn comes. */
    void put(String text) {
        target = text;
        if (!leaving() && !text.contentEquals(v.getText())) v.setText(text);
    }

    /** Go straight to the new content and stop the motion. */
    void jump(String text) {
        if (anim != null) anim.cancel();
        anim = null;
        v.animate().cancel();
        v.setAlpha(1);
        v.setTranslationX(0);
        put(text);
    }

    void change(String text, final int dir) {
        target = text;
        if (leaving()) return;
        if (anim != null) anim.cancel();
        v.animate().cancel();
        swapped = false;
        final float alpha = v.getAlpha(), x = v.getTranslationX();
        anim = ValueAnimator.ofFloat(0, length).setDuration(length);
        anim.setInterpolator(null);
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                float t = (Float) a.getAnimatedValue();
                if (t < out) {
                    float p = Motion.at(Motion.ACC, t / out);
                    v.setAlpha(alpha * (1 - p));
                    v.setTranslationX(x - dir * away * p);
                    return;
                }
                if (!swapped) {
                    swapped = true;
                    if (!target.contentEquals(v.getText())) v.setText(target);
                }
                v.setAlpha(Motion.clamp((t - in) / 200));
                v.setTranslationX(dir * from * (1 - Motion.at(Motion.DEC, (t - in) / 380)));
            }
        });
        anim.start();
    }

    /** Dim while waiting for the next song, or back to full brightness. */
    void dim(boolean on) {
        if (anim != null && anim.isRunning()) return;
        v.animate().alpha(on ? 0.65f : 1).setDuration(180).setInterpolator(Motion.DEC);
    }

    private boolean leaving() { return anim != null && anim.isRunning() && !swapped; }
}
