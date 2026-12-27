package id.driveapp.ujitombol;

import android.animation.ValueAnimator;
import android.widget.TextView;

/** Satu tulisan yang berganti isi: yang lama keluar, lalu yang baru masuk dari arah lagu. */
final class Slide {
    private final TextView v;
    private final int out, in, length;
    private final float away, from;
    private String target = "";
    private ValueAnimator anim;
    private boolean swapped;

    /** @param moves true untuk judul yang ikut bergeser, false untuk angka yang hanya memudar */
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

    /** Ganti tanpa gerakan. Bila tulisan lama masih keluar, isi baru muncul pada gilirannya. */
    void put(String text) {
        target = text;
        if (!leaving() && !text.contentEquals(v.getText())) v.setText(text);
    }

    /** Langsung ke isi baru dan hentikan gerakan. */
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

    /** Redup selagi menunggu lagu berikutnya, atau kembali terang. */
    void dim(boolean on) {
        if (anim != null && anim.isRunning()) return;
        v.animate().alpha(on ? 0.65f : 1).setDuration(180).setInterpolator(Motion.DEC);
    }

    private boolean leaving() { return anim != null && anim.isRunning() && !swapped; }
}
