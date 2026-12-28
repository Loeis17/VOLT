package id.driveapp.ujitombol;

import android.annotation.SuppressLint;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Side-by-side choices with a marker that slides to the new choice. */
@SuppressLint("ViewConstructor")
final class Segments extends FrameLayout {
    interface Pick { void at(int i); }

    private final Palette p;
    private final View thumb;
    private final TextView[] names;
    private int chosen;

    Segments(Screen s, String[] labels, int chosen, final Pick pick) {
        super(s);
        p = s.p;
        this.chosen = chosen;
        setBackground(s.shape(p.bg, 20));
        setPadding(s.dp(4), s.dp(4), s.dp(4), s.dp(4));
        thumb = new View(s);
        thumb.setBackground(s.shape(p.solid, 16));
        addView(thumb, new LayoutParams(0, -1));
        LinearLayout row = s.row();
        names = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final int at = i;
            names[i] = s.pill(labels[i], 16, i == chosen ? p.solidInk : p.text, 0, 16);
            Screen.click(names[i], new Runnable() {
                @Override public void run() {
                    select(at);
                    pick.at(at);
                }
            });
            row.addView(names[i], s.share(-1, 0));
        }
        names[chosen].setSelected(true);
        addView(row, new LayoutParams(-1, -1));
    }

    void select(int i) {
        chosen = i;
        for (int k = 0; k < names.length; k++) {
            names[k].setTextColor(k == i ? p.solidInk : p.text);
            names[k].setSelected(k == i);
        }
        thumb.animate().translationX(thumb.getWidth() * i).setDuration(180);
    }

    @Override protected void onMeasure(int w, int h) {
        thumb.getLayoutParams().width = (MeasureSpec.getSize(w) - getPaddingLeft() - getPaddingRight()) / names.length;
        super.onMeasure(w, h);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        thumb.animate().cancel();
        thumb.setTranslationX(thumb.getMeasuredWidth() * chosen);
    }
}
