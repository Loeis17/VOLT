package id.driveapp.ujitombol;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Choice of apps that are read aloud. */
public class AppsActivity extends Screen {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Setup.offerApps(this);
        final TextView count = line(AppGrid.count(this), 15, p.dim, 400);
        LinearLayout body = page("App yang dibacakan", count);
        body.addView(new AppGrid(this, new Runnable() {
            @Override public void run() { count.setText(AppGrid.count(AppsActivity.this)); }
        }), box(-1, -2, 12));
        body.addView(label("App lain muncul di sini setelah mengirim notifikasi saat Mode mengemudi menyala.", 15, p.dim, 400), box(-1, -2, 16));
    }

    @Override public void onBackPressed() { close(); }
}
