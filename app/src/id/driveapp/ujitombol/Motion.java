package id.driveapp.ujitombol;

import android.os.Build;
import android.view.View;
import android.view.animation.PathInterpolator;

/** Motion timing shared by the cover, titles, and card swipes. */
final class Motion {
    static final PathInterpolator DEC = new PathInterpolator(0.05f, 0.7f, 0.1f, 1);
    static final PathInterpolator STD = new PathInterpolator(0.2f, 0, 0, 1);
    static final PathInterpolator ACC = new PathInterpolator(0.3f, 0, 0.8f, 0.15f);
    static final PathInterpolator SOFT = new PathInterpolator(0.42f, 0, 0.18f, 1);
    static final PathInterpolator OUT = new PathInterpolator(0.22f, 0.8f, 0.2f, 1);

    private Motion() { }

    static float clamp(float v) { return Math.max(0, Math.min(1, v)); }

    static float at(PathInterpolator curve, float t) { return curve.getInterpolation(clamp(t)); }

    /** Ask the screen to run at its highest rate while moving. Only in Android 15 and up, so it is looked up at run time. */
    static void fast(View v, boolean on) {
        if (Build.VERSION.SDK_INT < 35) return;
        try {
            float rate = View.class.getField(on ? "REQUESTED_FRAME_RATE_CATEGORY_HIGH" : "REQUESTED_FRAME_RATE_CATEGORY_DEFAULT").getFloat(null);
            View.class.getMethod("setRequestedFrameRate", float.class).invoke(v, rate);
        } catch (ReflectiveOperationException e) {
            // Not on this phone: the screen rate follows the system's choice.
        }
    }
}
