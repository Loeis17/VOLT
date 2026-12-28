package id.driveapp.ujitombol;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

public class SettingsActivity extends Screen {
    private VoicePanel voice;
    private TextView apps;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        TextView redo = pill("Ulangi setup", 15, p.text, 0, 24);
        redo.setBackground(cardShape(24));
        redo.setPadding(dp(18), 0, dp(18), 0);
        redo.setMinHeight(dp(48));
        press(redo, new Runnable() { @Override public void run() { open(SetupActivity.class); } });
        LinearLayout body = page("Setelan", redo);

        voice = new VoicePanel(this);
        body.addView(voice, box(-1, -2, 12));

        apps = line("", 15, p.dim, 400);
        body.addView(link("App yang dibacakan", apps, AppsActivity.class), box(-1, dp(60), 12));
        body.addView(switchRow("Nyala otomatis", "Saat TWS tersambung", Setup.auto(this), new Toggle.Change() {
            @Override public void to(boolean on) { Setup.setAuto(SettingsActivity.this, on); }
        }), box(-1, -2, 12));

        body.addView(switchRow("Peringatan earbud", "Bilang kalau earbud satunya mungkin ikut nyala, ditebak dari baterainya",
                Setup.warnBud(this), new Toggle.Change() {
            @Override public void to(boolean on) { Setup.setWarnBud(SettingsActivity.this, on); }
        }), box(-1, -2, 12));

        body.addView(new KeysPanel(this), box(-1, -2, 12));

        body.addView(link("Uji dan catatan", null, TestActivity.class), box(-1, dp(60), 12));
    }

    private LinearLayout link(String name, TextView note, final Class<?> to) {
        LinearLayout r = row();
        r.setBackground(cardShape(20));
        r.setPadding(dp(18), 0, dp(14), 0);
        r.addView(line(name, 18, p.text, 600), share(-2, 0));
        if (note != null) r.addView(note);
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(dp(20), dp(20));
        l.leftMargin = dp(8);
        r.addView(icon(R.drawable.i_more, p.dim, null), l);
        press(r, new Runnable() { @Override public void run() { open(to); } });
        return r;
    }

    @Override protected void onResume() {
        super.onResume();
        Setup.offerApps(this);
        apps.setText(AppGrid.count(this));
        voice.start();
    }

    @Override protected void onPause() {
        voice.stop();
        super.onPause();
    }

    @Override public void onBackPressed() { close(); }
}
