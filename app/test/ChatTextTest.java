package id.driveapp.ujitombol;

public class ChatTextTest {
    static void check(String text, String want) {
        String got = ChatText.speak(text);
        if (!got.equals(want)) throw new AssertionError(text + ": " + got + " != " + want);
        System.out.println("ok " + text);
    }
    static void same(String text) { check(text, text); }

    public static void main(String[] a) {
        // Shorthand
        check("gk jd dtg, otw ya", "nggak jadi datang, on the way ya");
        check("Yg tgs kmrn udh dikumpulin blm?", "Yang tugas kemarin udah dikumpulin belum?");
        check("gpp, bsk aja klo gabisa skrg", "nggak apa-apa, besok aja kalau nggak bisa sekarang");
        check("dmn? OTW nih", "di mana? On the way nih");
        check("gw mw ambil tgs smt 3", "gua mau ambil tugas semester 3");
        check("GK JD DTG", "Nggak Jadi Datang");
        // Words that must not change
        same("Budi pergi ke garasi, gambar bagus");
        same("rumah dr Budi 5 km");
        same("Rapat PT KAI di SBY");
        same("kirim ke gk@mail.com atau bit.ly/yg");
        same("@yg_budi cek #tgs");
        same("Bab VIII dan kelas III");
        same("www zzz");
        same("beli es krim");
        same("");
        same("?");
        // Numbers and units
        check("50rb, 1,5jt, 10 mnt, 3 org", "50 ribu, 1,5 juta, 10 menit, 3 orang");
        check("100k", "100 ribu");
        same("video 4k 720p mp3");
        same("kode 482913");
        same("minum 500 mg, 500mg");
        same("jam 19.30");
        // Doubled words
        check("temen2 hati2 org2 kira2nya", "temen-temen hati-hati orang-orang kira-kiranya");
        same("kelas2 tugas2 covid19");
        // Stretched words and laughter
        check("iyaaaa maaaaf bgttt", "iya maaf banget");
        check("wkwkwkwk hahahaha hehehe", "haha haha hehe");
        check("serius???!!", "serius?!");
        // Emoji
        check("siap \uD83D\uDC4D\uD83C\uDFFD\uD83D\uDE4F", "siap");
        check("\uD83D\uDCF7 Foto", "Foto");
        check("\uD83D\uDE02\uD83D\uDE02", "mengirim emoji");
        check("oke :) sip", "oke sip");
        // The mark that Reader adds
        check("tautan, dan seterusnya", "tautan, dan seterusnya");
    }
}
