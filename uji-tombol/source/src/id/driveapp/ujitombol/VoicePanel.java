package id.driveapp.ujitombol;

import android.annotation.SuppressLint;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** Suara, kecepatan, dan isi yang dibacakan, dengan contoh suara tiap kali diganti. Dipakai di setup dan setelan. */
@SuppressLint("ViewConstructor")
final class VoicePanel extends LinearLayout {
    private static final int[] SPEEDS = {0, 1, 3};
    private final Screen s;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final LinearLayout choices;
    private final TextView engine;
    private final List<TextView> options = new ArrayList<>();
    private List<String> names = new ArrayList<>();
    private TextToSpeech tts;
    private boolean ready;

    VoicePanel(final Screen s) {
        super(s);
        this.s = s;
        setOrientation(VERTICAL);
        LinearLayout c = s.card();
        LinearLayout head = s.row();
        head.addView(s.label("Suara pembaca", 19, s.p.text, 600), s.share(-2, 0));
        head.addView(s.icon(R.drawable.i_voice, s.p.text, null), new LayoutParams(s.dp(32), s.dp(32)));
        c.addView(head);
        choices = s.column();
        c.addView(choices);
        engine = s.pill("", 15, s.p.text, s.p.raise, 16);
        engine.setVisibility(GONE);
        Screen.press(engine, new Runnable() { @Override public void run() { nextEngine(); } });
        c.addView(engine, s.box(-1, s.dp(48), 10));
        addView(c);

        int speed = 0;
        for (int i = 0; i < SPEEDS.length; i++) if (Voices.speed(s) >= SPEEDS[i]) speed = i;
        segments("Kecepatan baca", new String[] {"Pelan", "Normal", "Cepat"}, speed, new Segments.Pick() {
            @Override public void at(int i) {
                Voices.setSpeed(s, SPEEDS[i]);
                preview();
            }
        });
        segments("Isi yang dibacakan", new String[] {"Nama dan isi", "Nama saja"}, Setup.nameOnly(s) ? 1 : 0, new Segments.Pick() {
            @Override public void at(int i) {
                Setup.setNameOnly(s, i == 1);
                preview();
            }
        });
        showVoices();
    }

    private void segments(String title, String[] labels, int chosen, Segments.Pick pick) {
        LinearLayout c = s.card();
        c.addView(s.label(title, 19, s.p.text, 600));
        c.addView(new Segments(s, labels, chosen, pick), s.box(-1, s.dp(58), 14));
        addView(c, s.box(-1, -2, 12));
    }

    // ---- Mesin suara ----

    void start() {
        stop();
        tts = new TextToSpeech(s, new TextToSpeech.OnInitListener() {
            @Override public void onInit(final int status) {
                handler.post(new Runnable() { @Override public void run() { ready(status); } });
            }
        }, Voices.engine(s));
    }

    void stop() {
        handler.removeCallbacksAndMessages(null);
        if (tts != null) tts.shutdown();
        tts = null;
        ready = false;
    }

    private void ready(int status) {
        if (tts == null) return;
        if (status != TextToSpeech.SUCCESS) {
            // Mesin Samsung menolak app lain; kembali ke mesin Google.
            if (Voices.GOOGLE.equals(Voices.engine(s))) return;
            Voices.setEngine(s, Voices.GOOGLE);
            start();
            return;
        }
        ready = true;
        names = Voices.indonesian(tts);
        showVoices();
        List<TextToSpeech.EngineInfo> all = tts.getEngines();
        engine.setVisibility(all.size() > 1 ? VISIBLE : GONE);
        for (TextToSpeech.EngineInfo e : all) if (e.name.equals(currentEngine())) engine.setText("Mesin suara: " + e.label);
    }

    private String currentEngine() {
        String e = Voices.engine(s);
        return e != null ? e : tts.getDefaultEngine();
    }

    private void nextEngine() {
        if (tts == null) return;
        List<TextToSpeech.EngineInfo> all = tts.getEngines();
        int next = 0;
        for (int i = 0; i < all.size(); i++) if (all.get(i).name.equals(currentEngine())) next = (i + 1) % all.size();
        if (all.isEmpty()) return;
        Voices.setEngine(s, all.get(next).name);
        start();
    }

    // ---- Pilihan suara ----

    private void showVoices() {
        choices.removeAllViews();
        options.clear();
        if (names.isEmpty()) {
            choices.addView(s.label(ready ? "Hanya ada suara bawaan HP." : "Menyiapkan suara...", 16, s.p.dim, 400), s.box(-1, -2, 12));
            return;
        }
        LinearLayout line = null;
        for (int i = 0; i < names.size(); i++) {
            if (i % 3 == 0) {
                line = new LinearLayout(s);
                choices.addView(line, s.box(-1, s.dp(60), i == 0 ? 14 : 8));
            }
            final String voice = names.get(i);
            TextView t = s.pill("Suara " + (i + 1), 16, s.p.text, s.p.raise, 18);
            Screen.press(t, new Runnable() {
                @Override public void run() {
                    Voices.setVoice(s, voice);
                    paint();
                    preview();
                }
            });
            options.add(t);
            line.addView(t, s.share(-1, i % 3 == 0 ? 0 : 8));
        }
        while (line.getChildCount() < 3) line.addView(new View(s), s.share(-1, 8));
        paint();
    }

    private void paint() {
        int chosen = Voices.chosen(s, names);
        for (int i = 0; i < options.size(); i++) {
            TextView t = options.get(i);
            t.setTextColor(i == chosen ? s.p.solidInk : s.p.text);
            t.setBackground(s.shape(i == chosen ? s.p.solid : s.p.raise, 18));
            t.setSelected(i == chosen);
        }
    }

    private void preview() {
        if (!ready) return;
        Voices.apply(s, tts);
        tts.speak(Setup.nameOnly(s) ? "WhatsApp. Budi mengirim pesan." : "WhatsApp. Budi. Nanti sore jadi ketemu jam lima ya.",
                TextToSpeech.QUEUE_FLUSH, null, "contoh");
    }
}
