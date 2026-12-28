package id.driveapp.ujitombol;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.StateListAnimator;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Base of every screen: colours, fonts, view pieces, and transitions between screens. */
abstract class Screen extends Activity {
    static final int FADE_MS = 200;
    private static final float MAX_FONT_SCALE = 1.15f;
    private static Typeface regular, medium, semibold;
    Palette p;

    @Override protected void onCreate(Bundle b) {
        p = Palette.get(this);
        setTheme(p.dark ? R.style.Dark : R.style.Light);
        super.onCreate(b);
        if (regular == null) {
            regular = Typeface.createFromAsset(getAssets(), "figtree400.ttf");
            medium = Typeface.createFromAsset(getAssets(), "figtree500.ttf");
            semibold = Typeface.createFromAsset(getAssets(), "figtree600.ttf");
        }
        paintBars();
    }

    /** Status and navigation bar colours follow the theme, including the splash screen on the next launch. */
    void paintBars() {
        getWindow().setStatusBarColor(p.bg);
        getWindow().setNavigationBarColor(p.bg);
        getWindow().getDecorView().setBackgroundColor(p.bg);
        int light = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(p.dark ? 0 : light);
        if (Build.VERSION.SDK_INT >= 31) getSplashScreen().setSplashScreenTheme(p.dark ? R.style.Dark : R.style.Light);
    }

    void open(Class<?> screen) {
        startActivity(new Intent(this, screen));
        overridePendingTransition(R.anim.in_right, R.anim.out_left);
    }

    void close() {
        finish();
        overridePendingTransition(R.anim.in_left, R.anim.out_right);
    }

    // ---- View pieces ----

    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    /** Text follows the phone's font size, but is capped so the home page still fits on one screen. */
    float sp(float v) {
        return v * getResources().getDisplayMetrics().density * Math.min(MAX_FONT_SCALE, getResources().getConfiguration().fontScale);
    }

    Typeface face(int weight) { return weight >= 600 ? semibold : weight >= 500 ? medium : regular; }

    TextView label(CharSequence s, float size, int color, int weight) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(size));
        t.setTextColor(color);
        t.setTypeface(face(weight));
        t.setIncludeFontPadding(false);
        t.setLineSpacing(0, 1.1f);
        return t;
    }

    TextView line(CharSequence s, float size, int color, int weight) {
        TextView t = label(s, size, color, weight);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    TextView pill(CharSequence s, float size, int ink, int bg, int radius) {
        TextView t = label(s, size, ink, 600);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), 0, dp(8), 0);
        t.setBackground(shape(bg, radius));
        return t;
    }

    ImageView icon(int res, int color, String label) {
        ImageView v = new ImageView(this);
        v.setImageResource(res);
        v.setColorFilter(color);
        v.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        v.setContentDescription(label);
        if (label == null) v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return v;
    }

    /** Round button; its icon is always centred at the requested size. */
    ImageView round(int res, int size, int box, int ink, GradientDrawable bg, String label, Runnable action) {
        ImageView v = icon(res, ink, label);
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int pad = dp((box - size) / 2f);
        v.setPadding(pad, pad, pad, pad);
        v.setBackground(bg);
        press(v, action);
        return v;
    }

    GradientDrawable shape(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    GradientDrawable cardShape(float radius) {
        GradientDrawable d = shape(p.card, radius);
        d.setStroke(dp(1), p.edge);
        return d;
    }

    LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    LinearLayout card() {
        LinearLayout c = column();
        c.setBackground(cardShape(20));
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        return c;
    }

    LinearLayout.LayoutParams box(int w, int h, float topMargin) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(w, h);
        l.topMargin = dp(topMargin);
        return l;
    }

    LinearLayout.LayoutParams share(int h, float leftMargin) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, h, 1);
        l.leftMargin = dp(leftMargin);
        return l;
    }

    /** Scrolling screen with a back button and title. @return the container for its content. */
    LinearLayout page(String title, View end) {
        LinearLayout root = column();
        root.setPadding(dp(16), dp(8), dp(16), 0);
        LinearLayout head = row();
        head.addView(round(R.drawable.i_back, 22, 48, p.text, cardShape(24), "Kembali", new Runnable() {
            @Override public void run() { onBackPressed(); }
        }), new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView t = line(title, 22, p.text, 600);
        head.addView(t, share(-2, 14));
        if (end != null) head.addView(end);
        root.addView(head, box(-1, dp(48), 0));
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = column();
        body.setPadding(0, dp(2), 0, dp(20));
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        return body;
    }

    /** Title row with a switch; the whole row can be tapped. */
    LinearLayout switchRow(String name, String note, boolean on, final Toggle.Change change) {
        LinearLayout c = row();
        c.setBackground(cardShape(20));
        c.setPadding(dp(18), dp(14), dp(18), dp(14));
        LinearLayout words = column();
        words.addView(label(name, 18, p.text, 600));
        if (note != null) words.addView(label(note, 15, p.dim, 400), box(-1, -2, 3));
        c.addView(words, share(-2, 0));
        final Toggle t = new Toggle(this, name, on, change);
        c.addView(t, new LinearLayout.LayoutParams(dp(56), dp(32)));
        click(c, new Runnable() { @Override public void run() { t.performClick(); } });
        c.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return c;
    }

    static void click(View v, final Runnable r) {
        v.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { r.run(); } });
    }

    /** Tap with a slight shrink, so it feels pressed. */
    static void press(View v, Runnable r) {
        click(v, r);
        StateListAnimator s = new StateListAnimator();
        s.addState(new int[] {android.R.attr.state_pressed}, scale(v, 0.94f, 80));
        s.addState(new int[0], scale(v, 1f, 160));
        v.setStateListAnimator(s);
    }

    private static AnimatorSet scale(View v, float to, long ms) {
        AnimatorSet s = new AnimatorSet();
        s.playTogether(ObjectAnimator.ofFloat(v, View.SCALE_X, to), ObjectAnimator.ofFloat(v, View.SCALE_Y, to));
        s.setDuration(ms);
        return s;
    }
}
