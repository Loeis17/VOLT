package id.driveapp.ujitombol;

import android.annotation.SuppressLint;
import android.media.AudioManager;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;

/** Messages that arrived while driving mode is on, and the message being read. */
@SuppressLint("ViewConstructor")
final class ChatPage extends FrameLayout implements Pager.Drift {
    private final Screen s;
    private final LinearLayout list, rows, reader;
    private final TextView all, app, position, from, text, none;
    private final ScrollView body;
    private boolean reading;
    private Reader.Note shown;

    ChatPage(Screen s) {
        super(s);
        this.s = s;

        list = s.column();
        list.setPadding(s.dp(10), s.dp(52), s.dp(10), s.dp(14));
        FrameLayout middle = new FrameLayout(s);
        ScrollView scroll = new ScrollView(s);
        scroll.setVerticalScrollBarEnabled(false);
        rows = s.column();
        scroll.addView(rows);
        middle.addView(scroll, new LayoutParams(-1, -1));
        none = s.label("", 17, s.p.dim, 400);
        none.setGravity(Gravity.CENTER);
        none.setPadding(s.dp(24), 0, s.dp(24), s.dp(24));
        middle.addView(none, new LayoutParams(-1, -1));
        list.addView(middle, new LinearLayout.LayoutParams(-1, 0, 1));
        all = s.pill("Bacakan semua", 17, s.p.solidInk, s.p.solid, 29);
        Screen.press(all, new Runnable() {
            @Override public void run() { if (canRead()) TestService.instance.readAll(); }
        });
        LinearLayout.LayoutParams a = s.box(-1, s.dp(58), 8);
        a.leftMargin = a.rightMargin = s.dp(6);
        list.addView(all, a);
        addView(list, new LayoutParams(-1, -1));

        reader = s.column();
        reader.setPadding(s.dp(14), s.dp(60), s.dp(14), s.dp(14));
        LinearLayout top = s.row();
        top.setPadding(s.dp(4), 0, s.dp(4), 0);
        app = s.line("", 15, s.p.dim, 400);
        position = s.line("", 15, s.p.dim, 400);
        top.addView(app, s.share(-2, 0));
        top.addView(position);
        reader.addView(top);
        from = s.line("", 26, s.p.text, 600);
        from.setPadding(s.dp(4), 0, s.dp(4), 0);
        reader.addView(from, s.box(-1, -2, 8));
        body = new ScrollView(s);
        body.setVerticalScrollBarEnabled(false);
        text = s.label("", 19, s.p.text, 400);
        text.setLineSpacing(0, 1.2f);
        text.setPadding(s.dp(4), 0, s.dp(4), s.dp(8));
        body.addView(text);
        LinearLayout.LayoutParams b = new LinearLayout.LayoutParams(-1, 0, 1);
        b.topMargin = s.dp(8);
        reader.addView(body, b);
        LinearLayout keys = s.row();
        keys.addView(key(R.drawable.i_repeat, "Ulangi", false, new Runnable() {
            @Override public void run() { if (TestService.instance != null) TestService.instance.repeat(); }
        }), s.share(s.dp(68), 0));
        keys.addView(key(R.drawable.i_stop, "Stop", false, new Runnable() {
            @Override public void run() { if (TestService.instance != null) TestService.instance.stopReading(); }
        }), s.share(s.dp(68), 8));
        keys.addView(key(R.drawable.i_next, "Berikutnya", true, new Runnable() {
            @Override public void run() { if (TestService.instance != null) TestService.instance.next(); }
        }), s.share(s.dp(68), 8));
        reader.addView(keys);
        addView(reader, new LayoutParams(-1, -1));
        reader.setVisibility(GONE);
    }

    @Override public void drift(float d) {
        Pager.drift(list, d);
        Pager.drift(reader, d);
    }

    private View key(int icon, String name, boolean strong, Runnable action) {
        LinearLayout k = s.column();
        k.setGravity(Gravity.CENTER);
        k.setBackground(s.shape(strong ? s.p.solid : s.p.raise, 16));
        int ink = strong ? s.p.solidInk : s.p.text;
        k.addView(s.icon(icon, ink, null), new LinearLayout.LayoutParams(s.dp(24), s.dp(24)));
        k.addView(s.line(name, 14, ink, 600), s.box(-2, -2, 5));
        Screen.press(k, action);
        return k;
    }

    /** @return false, after telling the user why, when messages cannot be read yet. */
    private boolean canRead() {
        if (TestService.instance == null) return false;
        if (TestService.headsetConnected(s.getSystemService(AudioManager.class))) return true;
        Toast.makeText(s, "Sambungkan TWS dulu", Toast.LENGTH_SHORT).show();
        return false;
    }

    void refresh(boolean animate) {
        TestService t = TestService.instance;
        Reader.Note n = t == null ? null : t.reading();
        if (n != null) {
            app.setText(n.app);
            position.setText(t.readingCount() > 1 ? t.readingIndex() + 1 + " dari " + t.readingCount() : "");
            if (n != shown) {
                from.setText(n.from);
                text.setText(n.text);
                body.scrollTo(0, 0);
                if (reading && animate) {
                    fadeIn(from);
                    fadeIn(text);
                }
            }
        } else {
            showList(t);
        }
        shown = n;
        if (reading != (n != null)) {
            reading = n != null;
            swap(reading ? list : reader, reading ? reader : list, animate);
        }
    }

    private static void fadeIn(View v) {
        v.setAlpha(0);
        v.animate().alpha(1).setDuration(Screen.FADE_MS);
    }

    private static void swap(final View out, View in, boolean animate) {
        out.animate().cancel();
        in.animate().cancel();
        in.setVisibility(VISIBLE);
        if (!animate) {
            in.setAlpha(1);
            out.setVisibility(GONE);
            return;
        }
        fadeIn(in);
        out.animate().alpha(0).setDuration(Screen.FADE_MS / 2).withEndAction(new Runnable() {
            @Override public void run() { out.setVisibility(GONE); }
        });
    }

    private void showList(TestService t) {
        rows.removeAllViews();
        boolean any = t != null && !t.chats().isEmpty();
        all.setVisibility(any ? VISIBLE : GONE);
        none.setVisibility(any ? GONE : VISIBLE);
        none.setText(t == null ? "Nyalakan Mode mengemudi supaya pesan masuk ke sini"
                : Listener.granted(s) ? "Belum ada pesan" : "Beri izin baca notifikasi dulu supaya pesan masuk ke sini");
        if (!any) return;
        List<Reader.Note> notes = t.chats();
        for (int i = 0; i < notes.size(); i++) rows.addView(row(notes.get(i)), new LinearLayout.LayoutParams(-1, s.dp(72)));
    }

    private View row(final Reader.Note n) {
        LinearLayout r = s.row();
        r.setPadding(s.dp(12), 0, s.dp(12), 0);
        String initial = n.from.substring(0, n.from.offsetByCodePoints(0, 1)).toUpperCase(java.util.Locale.ROOT);
        TextView face = s.pill(initial, 18, s.p.text, s.p.raise, 23);
        face.setPadding(0, 0, 0, 0);
        r.addView(face, new LinearLayout.LayoutParams(s.dp(46), s.dp(46)));
        LinearLayout words = s.column();
        words.addView(s.line(n.from, 17, s.p.text, 600));
        if (!n.text.isEmpty()) words.addView(s.line(n.text.replace('\n', ' '), 15, s.p.dim, 400), s.box(-1, -2, 3));
        r.addView(words, s.share(-2, 14));
        TextView where = s.line(n.app, 14, s.p.dim, 400);
        where.setMaxWidth(s.dp(90));
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, -2);
        l.leftMargin = s.dp(10);
        r.addView(where, l);
        r.setContentDescription("Bacakan pesan " + n.from + " dari " + n.app);
        Screen.press(r, new Runnable() {
            @Override public void run() { if (canRead()) TestService.instance.read(n); }
        });
        return r;
    }
}
