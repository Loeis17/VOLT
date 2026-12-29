package id.driveapp.ujitombol;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Makes chat text sound natural when spoken: "gk jd dtg" becomes "nggak jadi datang".
 * Only whole words are changed. Words with more than one common meaning (dr, km, pd, smp) are left alone on purpose.
 */
final class ChatText {
    private static final Map<String, String> WORDS = new HashMap<>();
    /** Units, only right after a number: "50rb", "10 mnt". No "mg": in "500 mg" it is a dose, not weeks. */
    private static final Map<String, String> UNITS = new HashMap<>();
    /** Words that may be doubled with a 2. Others keep it, because "kelas2" can mean class number 2. */
    private static final Set<String> DOUBLED = words("teman temen orang anak hati sama masing macam macem kadang "
            + "mana apa siapa kira buru jalan baik tiba lama pelan pagi malam malem benar bener cepat cepet "
            + "sering banyak barang kapan ibu bapak kakak adik cewek cowok bareng diam diem santai "
            + "pura jangan rata satu dua sedikit dikit kata gara moga semoga mudah");
    /** Words where a stretched letter was already double: "maaaf" is "maaf", not "maf". */
    private static final Set<String> TWINS = words("maaf saat taat manfaat jumaat good food cool too see free soon meeting");

    static {
        add(WORDS, "nggak=ga gk ngga nggk engga enggak kagak; nggak apa-apa=gpp gapapa gpapa; nggak ada=gaada gada; "
                + "nggak bisa=gabisa gbs gbisa; nggak mau=gamau; mau=mw; nggak jadi=gajadi gajd; nggak usah=gausah gausa; "
                + "nggak tahu=gatau gtau gataw; tidak=tdk tdak; "
                + "yang=yg; dan=dn; dengan=dgn dg; untuk=utk untk; karena=krn karna krna; tapi=tp tpi; "
                + "kalau=kl klo klu kalo; juga=jg jga; atau=ato atw; dari=dri; dalam=dlm; tentang=ttg tntg; "
                + "seperti=sprti; kayak=kyk kyak; sama=sm; lagi=lg lgi; saja=sj sja; aja=aj; "
                + "sudah=sdh sdah; udah=udh uda; belum=blm blom blum; masih=msh msih; sebelum=sblm sblum; "
                + "setelah=stlh stelah; nanti=nti nnti ntar ntr; sekarang=skrg skrng skrang skg; "
                + "besok=bsk bsok; kemarin=kmrn kmarin kmren; sebentar=sbntr sbentar; bentar=bntr bntar; "
                + "langsung=lgsg lgsung lngsng lgsng; terus=trs trus; selalu=sll slalu; dulu=dlu; "
                + "jangan=jgn jngn jngan; jadi=jd jdi; bisa=bs bsa; harus=hrs hrus; dapat=dpt dpat; "
                + "datang=dtg dtng datng; pulang=plg plng; ketemu=ktmu ktemu; tunggu=tggu tgg tnggu; "
                + "masuk=msk msuk; keluar=klr kluar; bilang=blg blng; pakai=pke; kirim=krm; "
                + "bukan=bkn; tolong=tlg tlong tlng pls plis; makasih=mksh mksih mkasih mksi; "
                + "terima kasih=thx tks thanks trmksh; maaf=sry sori; selamat=slmt slamat; "
                + "semua=smua smw; banyak=bnyk byk bnyak; banget=bgt bngt bngit; benar=bnr; kurang=krg krng; "
                + "sampai=smpe smpai sampe; dekat=dkt dket; "
                + "aku=aq ak; saya=sy sya; kamu=kmu; gua=gw; orang=org orng; anak=ank; teman=tmn; "
                + "bapak=bpk; mbak=mbk; tugas=tgs; kelas=kls; semester=smt; kelompok=klmpk klompok; "
                + "berapa=brp brpa brapa; kenapa=knp knpa; di mana=dmn dmna dimana; ke mana=kmn kmna kemana; "
                + "gimana=gmn gmna gimna; bagaimana=bgmn bgmana; kapan=kpn kpan; "
                + "tanggal=tgl; bulan=bln; tahun=thn; minggu=mgg mnggu; jalan=jl jln; "
                + "Jakarta=jkt; Surabaya=sby; Malang=mlg; "
                + "transfer=tf trf; WhatsApp=wa; video call=vc; matematika=mtk; "
                + "on the way=otw; ngomong-ngomong=btw; sekadar info=fyi; semoga cepat sembuh=gws; hati-hati=ati2 hati2");
        add(UNITS, "ribu=rb k; juta=jt jtan; menit=mnt mnit; jam=jm; detik=dtk; hari=hr; minggu=mgg; "
                + "bulan=bln; tahun=thn th; orang=org");
    }

    /** Short words that stay slang in capitals. Other short capitals ("BLM", "PT", "SBY") may be real acronyms. */
    private static final Set<String> SLANG_IN_CAPITALS = words("otw btw fyi gws gpp yg");

    private static final Pattern CHUNK = Pattern.compile("\\S+");
    private static final Pattern TOKEN = Pattern.compile("[\\p{L}\\p{M}\\p{Nd}]+");
    /** Mentions, tags, mail and web addresses are read as written. */
    private static final Pattern ADDRESS = Pattern.compile("(?i).*(@|#|_|://|\\.(com|id|me|co|net|org|ly|gl|be|io)\\b).*");
    private static final Pattern NUMBER_UNIT = Pattern.compile("(\\d+)(\\p{L}+)");
    private static final Pattern NUMBER_BEFORE = Pattern.compile(".*\\d\\s?$", Pattern.DOTALL);
    private static final Pattern TWICE = Pattern.compile("(\\p{L}+)2(nya|an|ku|mu)?");
    private static final Pattern ROMAN = Pattern.compile("[IVXLCDM]+");
    private static final Pattern STRETCHED = Pattern.compile("(\\p{L})\\1{2,}", Pattern.CASE_INSENSITIVE);
    private static final Pattern SMILEY = Pattern.compile("(?<!\\S)[;:=]['-]?[()DdPpOo3*|/]+(?!\\S)");

    private ChatText() { }

    /** @return the text to speak. The text on screen stays as the sender wrote it. */
    static String speak(String text) {
        String t = SMILEY.matcher(withoutEmoji(text)).replaceAll(" ").replaceAll("([!?])[!?]*\\1", "$1")
                .replaceAll("\\s+", " ").trim();
        if (t.isEmpty()) return text.trim().isEmpty() ? "" : "mengirim emoji";
        boolean shouting = t.equals(t.toUpperCase(Locale.ROOT));
        StringBuffer out = new StringBuffer();
        Matcher m = CHUNK.matcher(t);
        while (m.find()) {
            String chunk = m.group();
            String said = ADDRESS.matcher(chunk).matches() ? chunk : chunk(chunk, t.substring(0, m.start()), shouting);
            m.appendReplacement(out, Matcher.quoteReplacement(said));
        }
        return m.appendTail(out).toString();
    }

    private static String chunk(String chunk, String before, boolean shouting) {
        StringBuffer out = new StringBuffer();
        Matcher m = TOKEN.matcher(chunk);
        while (m.find()) {
            boolean afterNumber = NUMBER_BEFORE.matcher(before + chunk.substring(0, m.start())).matches();
            m.appendReplacement(out, Matcher.quoteReplacement(word(m.group(), afterNumber, shouting)));
        }
        return m.appendTail(out).toString();
    }

    private static String word(String w, boolean afterNumber, boolean shouting) {
        String low = w.toLowerCase(Locale.ROOT);
        Matcher number = NUMBER_UNIT.matcher(low);
        if (number.matches()) {
            String unit = UNITS.get(number.group(2));
            // "50k" is money, but "4k" is more likely a video size.
            boolean size = number.group(2).equals("k") && number.group(1).length() < 2;
            return unit == null || size ? w : number.group(1) + " " + unit;
        }
        boolean capitals = w.equals(w.toUpperCase(Locale.ROOT));
        if (capitals && !shouting && w.length() <= 3 && !SLANG_IN_CAPITALS.contains(low)) return w;
        if (afterNumber && low.length() > 1 && UNITS.containsKey(low)) return UNITS.get(low);

        String known = WORDS.get(low);
        if (known != null) return likeFirst(w, known);
        if (low.matches("(wk){2,}w?|(ha){2,}h?|a?(ha){3,}h?")) return "haha";
        if (low.matches("(he){2,}h?")) return "hehe";
        if (low.matches("(hi){2,}h?|(xi){2,}")) return "hihi";

        Matcher twice = TWICE.matcher(low);
        if (twice.matches()) {
            String base = WORDS.containsKey(twice.group(1)) ? WORDS.get(twice.group(1)) : twice.group(1);
            if (!DOUBLED.contains(base)) return w;
            return likeFirst(w, base + "-" + base + (twice.group(2) == null ? "" : twice.group(2)));
        }
        return capitals && ROMAN.matcher(w).matches() ? w : shorten(w);
    }

    /** "iyaaaa" becomes "iya", and "bgttt" becomes "banget". */
    private static String shorten(String w) {
        String one = STRETCHED.matcher(w).replaceAll("$1");
        if (one.equals(w) || one.length() == 1) return w; // "www" and "zzz" are not stretched words
        String two = STRETCHED.matcher(w).replaceAll("$1$1");
        if (TWINS.contains(two.toLowerCase(Locale.ROOT))) return two;
        String known = WORDS.get(one.toLowerCase(Locale.ROOT));
        return known == null ? one : likeFirst(w, known);
    }

    private static String likeFirst(String from, String to) {
        return Character.isUpperCase(from.charAt(0)) ? Character.toUpperCase(to.charAt(0)) + to.substring(1) : to;
    }

    private static String withoutEmoji(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); ) {
            int c = s.codePointAt(i);
            i += Character.charCount(c);
            if (c == 0xFE0F || c == 0x20E3) continue; // keeps the digit of a keycap
            boolean emoji = c >= 0x1F000 && c <= 0x1FAFF || c >= 0x2600 && c <= 0x27BF || c >= 0x2B00 && c <= 0x2BFF
                    || c >= 0x2300 && c <= 0x23FF || c >= 0xE0020 && c <= 0xE007F || c == 0x200D;
            if (emoji) out.append(' '); else out.appendCodePoint(c);
        }
        return out.toString();
    }

    /** Fills the map from "meaning=short short; meaning=short". */
    private static void add(Map<String, String> map, String list) {
        for (String entry : list.split("; ")) {
            String[] e = entry.split("=");
            for (String shortened : e[1].split(" ")) map.put(shortened, e[0]);
        }
    }

    private static Set<String> words(String list) { return new HashSet<>(Arrays.asList(list.split(" "))); }
}
