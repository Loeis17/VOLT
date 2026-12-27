package id.driveapp.ujitombol;

public class GestureTest {
    static StringBuilder out;
    static boolean twice;
    static Gesture make(boolean c) {
        out = new StringBuilder(); twice = c;
        return new Gesture(new Gesture.Listener() {
            public boolean onDown(int d) { return twice; }
            public void onDouble(int d) { out.append("D").append(d).append(' '); }
            public void onShort(int d) { out.append("S").append(d).append(' '); }
            public void onHold(int d) { out.append("H").append(d).append(' '); }
        });
    }
    static void check(String name, String want) {
        if (!out.toString().trim().equals(want)) throw new AssertionError(name + ": " + out + " != " + want);
        System.out.println("ok " + name);
    }
    public static void main(String[] a) {
        Gesture g = make(false); g.event(1, 0); g.event(0, 100); g.tick(510); check("singkat", "S1");
        g = make(false); g.event(1, 0); g.tick(510); g.event(0, 1500); check("tahan layar mati (tanpa repeat)", "H1");
        g = make(false); g.event(-1, 0); for (int t = 400; t < 2000; t += 50) g.event(-1, t); g.event(0, 2000); check("tahan layar nyala (repeat)", "H-1");
        g = make(false); g.event(1, 0); g.event(0, 80); g.event(1, 200); g.event(0, 280); check("dua singkat", "S1 S1");
        g = make(true); g.event(1, 0); g.event(0, 100); check("menunggu tekanan kedua", ""); g.tick(460); check("satu tekanan setelah menunggu", "S1");
        g = make(true); g.event(1, 0); g.event(0, 80); g.event(1, 250); g.event(0, 330); g.tick(690); check("dua kali", "D1");
        g = make(true); g.event(1, 0); g.event(0, 80); g.event(1, 250); g.tick(760); g.event(0, 1500); g.tick(1900); check("tekanan kedua ditahan", "D1");
        g = make(true); g.event(1, 0); g.event(0, 80); g.event(-1, 200); g.event(0, 280); g.tick(640); check("atas lalu bawah", "S1 S-1");
        g = make(true); g.event(1, 0); g.event(0, 80); g.event(1, 600); g.event(0, 680); g.tick(1040); check("terlalu pelan", "S1 S1");
        g = make(true); g.event(1, 0); g.tick(510); g.event(0, 900); g.tick(1300); check("tahan dengan mode dua kali", "H1");
        g = make(false); g.event(1, 0); g.tick(510); g.event(1, 3000); g.tick(3510); check("tanpa sinyal lepas", "H1 H1");
        g = make(false); g.event(1, 0); g.event(0, 700); check("timer telat", "H1");
        g = make(false); g.event(0, 5); check("lepas yatim", "");
    }
}
