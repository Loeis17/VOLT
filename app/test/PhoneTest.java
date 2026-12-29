package id.driveapp.ujitombol;

public class PhoneTest {
    static void check(String manufacturer, Phone want) {
        Phone got = Phone.of(manufacturer);
        if (got != want) throw new AssertionError(manufacturer + ": " + got + " != " + want);
        System.out.println("ok " + manufacturer);
    }

    public static void main(String[] a) {
        check("samsung", Phone.SAMSUNG);
        check("Xiaomi", Phone.XIAOMI);
        check("POCO", Phone.XIAOMI);
        check("realme", Phone.OPPO);
        check("vivo", Phone.VIVO);
        check("HONOR", Phone.HUAWEI);
        check("INFINIX MOBILITY LIMITED", Phone.TRANSSION);
        check("Google", Phone.OTHER);
        check(null, Phone.OTHER);
        for (Phone p : Phone.values()) {
            boolean guide = p.autostart != null;
            if (guide != (p.steps != null) || guide != (p.pages.length > 0)) throw new AssertionError(p + ": incomplete guide");
            for (String page : p.pages) if (page.split("/").length != 2) throw new AssertionError(p + ": " + page);
        }
        System.out.println("ok guides");
    }
}
