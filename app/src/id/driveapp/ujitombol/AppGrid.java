package id.driveapp.ujitombol;

import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Map;

/** Grid for choosing which apps are read aloud, used in setup and settings. */
@SuppressLint("ViewConstructor")
final class AppGrid extends LinearLayout {
    private final Screen s;
    private final Runnable changed;

    AppGrid(Screen s, Runnable changed) {
        super(s);
        this.s = s;
        this.changed = changed;
        setOrientation(VERTICAL);
        Setup.offerApps(s);
        LinearLayout line = null;
        int i = 0;
        for (Map.Entry<String, String> e : Reader.apps(s).entrySet()) {
            if (i++ % 3 == 0) {
                line = new LinearLayout(s);
                addView(line, s.box(-1, s.dp(112), i == 1 ? 0 : 12));
            }
            line.addView(tile(e.getKey(), e.getValue()), s.share(-1, line.getChildCount() == 0 ? 0 : 12));
        }
        if (line == null) addView(s.label("Belum ada app yang dikenali.", 17, s.p.dim, 400));
        else while (line.getChildCount() < 3) line.addView(new View(s), s.share(-1, 12));
    }

    /** For example "6 dari 9 app". */
    static String count(Screen s) {
        int on = 0;
        Map<String, String> all = Reader.apps(s);
        for (String pkg : all.values()) if (Reader.allowed(s, pkg)) on++;
        return on + " dari " + all.size() + " app";
    }

    private View tile(final String name, final String pkg) {
        final LinearLayout c = s.column();
        c.setGravity(Gravity.CENTER);
        c.setPadding(s.dp(6), 0, s.dp(6), 0);
        final ImageView icon = new ImageView(s);
        try {
            icon.setImageDrawable(s.getPackageManager().getApplicationIcon(pkg).mutate());
        } catch (PackageManager.NameNotFoundException e) {
            // The app has been uninstalled; show only its name.
        }
        c.addView(icon, new LayoutParams(s.dp(36), s.dp(36)));
        final TextView t = s.line(name, 16, s.p.text, 600);
        c.addView(t, s.box(-2, -2, 10));
        paint(c, icon, t, name, Reader.allowed(s, pkg));
        Screen.press(c, new Runnable() {
            @Override public void run() {
                Reader.toggle(s, pkg);
                paint(c, icon, t, name, Reader.allowed(s, pkg));
                if (changed != null) changed.run();
            }
        });
        return c;
    }

    private void paint(View c, ImageView icon, TextView t, String name, boolean on) {
        c.setBackground(on ? s.shape(s.p.solid, 20) : s.cardShape(20));
        t.setTextColor(on ? s.p.solidInk : s.p.dim);
        ColorMatrix gray = new ColorMatrix();
        gray.setSaturation(on ? 1 : 0);
        icon.setColorFilter(new ColorMatrixColorFilter(gray));
        icon.setImageAlpha(on ? 255 : 130);
        c.setContentDescription(name + (on ? ", dibacakan" : ", tidak dibacakan"));
    }
}
