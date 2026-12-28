package id.driveapp.ujitombol;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;

/** Pages that follow the finger and settle on exactly one page. Corners are rounded like the other cards. */
@SuppressLint("ViewConstructor")
final class Pager extends ViewGroup {
    interface Scroll { void at(float page); }

    /** A page whose content moves at a different rate. d: its distance from the centre, -1 to 1. */
    interface Drift { void drift(float d); }

    private static final int SETTLE_MS = 420, FLING_MIN_MS = 240;
    private final int slop, flingSpeed, maxSpeed, minHeight;
    private final float radius;
    private final Path clip = new Path();
    private final Scroll listener;
    private VelocityTracker speed;
    private float downX, downY, lastX;
    private boolean dragging;
    private int page;
    private ValueAnimator settle;

    Pager(Context c, float radius, int minHeight, int page, Scroll listener) {
        super(c);
        this.radius = radius;
        this.minHeight = minHeight;
        this.page = page;
        this.listener = listener;
        ViewConfiguration v = ViewConfiguration.get(c);
        slop = v.getScaledTouchSlop();
        flingSpeed = Math.round(300 * c.getResources().getDisplayMetrics().density);
        maxSpeed = v.getScaledMaximumFlingVelocity();
    }

    int page() { return page; }

    void show(int to) { settle(to, SETTLE_MS, Motion.STD); }

    private void settle(int to, int ms, PathInterpolator curve) {
        page = Math.max(0, Math.min(getChildCount() - 1, to));
        halt();
        if (getScrollX() == page * getWidth()) return;
        settle = ValueAnimator.ofInt(getScrollX(), page * getWidth()).setDuration(ms);
        settle.setInterpolator(curve);
        settle.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) { 
                scrollTo((Integer) a.getAnimatedValue(), 0);
                if (a.getAnimatedFraction() >= 1) Motion.fast(Pager.this, false);
            }
        });
        Motion.fast(this, true);
        settle.start();
    }

    /** @return true when the card is really moving. */
    private boolean halt() {
        boolean moving = settle != null && settle.isRunning();
        if (moving) settle.cancel();
        settle = null;
        return moving;
    }

    @Override protected void onScrollChanged(int x, int y, int ox, int oy) {
        super.onScrollChanged(x, y, ox, oy);
        if (getWidth() == 0) return;
        listener.at(x / (float) getWidth());
        drift();
    }

    private void drift() {
        float at = getScrollX() / (float) Math.max(1, getWidth());
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v instanceof Drift) ((Drift) v).drift(Math.max(-1, Math.min(1, i - at)));
        }
    }

    // ---- Touch ----

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        track(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                down(e);
                break;
            case MotionEvent.ACTION_MOVE:
                startDrag(e);
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                endDrag(false);
                break;
            default:
        }
        return dragging;
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent e) {
        track(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                down(e);
                break;
            case MotionEvent.ACTION_MOVE:
                if (!dragging) startDrag(e);
                if (dragging) drag(e.getX());
                break;
            case MotionEvent.ACTION_UP:
                endDrag(true);
                break;
            case MotionEvent.ACTION_CANCEL:
                endDrag(false);
                break;
            default:
        }
        return true;
    }

    private void track(MotionEvent e) {
        if (speed == null) speed = VelocityTracker.obtain();
        speed.addMovement(e);
    }

    private void down(MotionEvent e) {
        downX = lastX = e.getX();
        downY = e.getY();
        // A card that is still moving is caught by the finger right away.
        if (halt()) {
            dragging = true;
            getParent().requestDisallowInterceptTouchEvent(true);
        }
    }

    private void startDrag(MotionEvent e) {
        float dx = Math.abs(e.getX() - downX);
        if (dx <= slop || dx <= Math.abs(e.getY() - downY)) return;
        dragging = true;
        lastX = e.getX();
        getParent().requestDisallowInterceptTouchEvent(true);
    }

    private void drag(float x) {
        float dx = lastX - x;
        lastX = x;
        int end = (getChildCount() - 1) * getWidth();
        boolean past = getScrollX() + dx < 0 || getScrollX() + dx > end;
        scrollBy(Math.round(past ? dx / 3 : dx), 0);
    }

    private void endDrag(boolean released) {
        if (dragging) {
            int to = Math.round(getScrollX() / (float) Math.max(1, getWidth())), ms = SETTLE_MS;
            if (released) {
                speed.computeCurrentVelocity(1000, maxSpeed);
                float v = speed.getXVelocity();
                // A quick flick moves one page in the finger's direction.
                if (Math.abs(v) > flingSpeed) {
                    float at = getScrollX() / (float) Math.max(1, getWidth());
                    to = v < 0 ? (int) Math.floor(at) + 1 : (int) Math.ceil(at) - 1;
                    to = Math.max(0, Math.min(getChildCount() - 1, to));
                    ms = Math.round(2400 * Math.abs(to - at) * getWidth() / Math.abs(v));
                    ms = Math.max(FLING_MIN_MS, Math.min(SETTLE_MS, ms));
                }
            }
            settle(to, ms, Motion.OUT);
        }
        dragging = false;
        if (speed != null) speed.recycle();
        speed = null;
    }

    @Override public boolean shouldDelayChildPressedState() { return true; }

    // ---- Layout ----

    @Override protected void onMeasure(int ws, int hs) {
        int w = MeasureSpec.getSize(ws);
        int h = MeasureSpec.getMode(hs) == MeasureSpec.UNSPECIFIED ? minHeight : MeasureSpec.getSize(hs);
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
        }
        setMeasuredDimension(w, h);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).layout(i * (r - l), 0, (i + 1) * (r - l), b - t);
        drift();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        clip.reset();
        clip.addRoundRect(0, 0, w, h, radius, radius, Path.Direction.CW);
        halt();
        scrollTo(page * w, 0);
    }

    @Override protected void dispatchDraw(Canvas c) {
        c.save();
        c.translate(getScrollX(), 0);
        c.clipPath(clip);
        c.translate(-getScrollX(), 0);
        super.dispatchDraw(c);
        c.restore();
    }

    /** Text and buttons on top of the page: they move further than the finger while fading. */
    static void drift(View body, float d) {
        boolean moving = d != 0 && Math.abs(d) < 1;
        body.setTranslationX(d * 90 * body.getResources().getDisplayMetrics().density);
        body.setAlpha(Math.max(0, 1 - 1.5f * Math.abs(d)));
        // While moving, the page content is kept as one image, so it is not redrawn every frame.
        int layer = moving ? View.LAYER_TYPE_HARDWARE : View.LAYER_TYPE_NONE;
        if (body.getLayerType() != layer) body.setLayerType(layer, null);
    }

    /** Other pages must not be readable by a screen reader before they are swiped to. */
    void focusOnly(int shown) {
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).setImportantForAccessibility(i == shown
                    ? View.IMPORTANT_FOR_ACCESSIBILITY_AUTO : View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        }
    }
}
