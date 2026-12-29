package id.driveapp.ujitombol;

import java.util.Locale;

/** What setup has to explain for each phone brand. Brands that add nothing of their own have no extra step. */
enum Phone {
    /** Its Driving mode can read messages too. */
    SAMSUNG(null, null),
    XIAOMI("Mulai otomatis", new String[] {"Cari VOLT di daftar Mulai otomatis, lalu nyalakan",
            "Buka info aplikasi VOLT, cari Penghemat baterai", "Pilih Tidak ada pembatasan, lalu kembali ke sini"},
            "com.miui.securitycenter/com.miui.permcenter.autostart.AutoStartManagementActivity"),
    OPPO("Mulai otomatis", new String[] {"Cari VOLT di daftar Mulai otomatis, lalu nyalakan",
            "Buka info aplikasi VOLT, cari Penggunaan baterai", "Izinkan aktivitas latar belakang, lalu kembali ke sini"},
            "com.coloros.safecenter/.startupapp.StartupAppListActivity",
            "com.coloros.safecenter/.permission.startup.StartupAppListActivity",
            "com.oppo.safe/.permission.startup.StartupAppListActivity"),
    VIVO("Mulai otomatis", new String[] {"Cari VOLT di daftar Mulai otomatis, lalu nyalakan",
            "Buka info aplikasi VOLT, cari Baterai", "Izinkan pemakaian latar belakang, lalu kembali ke sini"},
            "com.vivo.permissionmanager/.activity.BgStartUpManagerActivity",
            "com.iqoo.secure/.ui.phoneoptimize.BgStartUpManager"),
    HUAWEI("Peluncuran aplikasi", new String[] {"Cari VOLT di daftar Peluncuran aplikasi",
            "Matikan Kelola otomatis untuk VOLT", "Nyalakan semua pilihannya, lalu kembali ke sini"},
            "com.huawei.systemmanager/.startupmgr.ui.StartupNormalAppListActivity",
            "com.huawei.systemmanager/.appcontrol.activity.StartupAppControlActivity",
            "com.huawei.systemmanager/.optimize.process.ProtectActivity",
            "com.hihonor.systemmanager/.startupmgr.ui.StartupNormalAppListActivity"),
    /** Infinix, Tecno, and itel. */
    TRANSSION("Mulai otomatis", new String[] {"Cari VOLT di daftar Mulai otomatis, lalu nyalakan",
            "Buka info aplikasi VOLT, cari Baterai", "Izinkan pemakaian latar belakang, lalu kembali ke sini"},
            "com.transsion.phonemaster/com.cyin.himgr.autostart.AutoStartActivity"),
    OTHER(null, null);

    /** Name of the brand's autostart setting, or null when it has none. */
    final String autostart;
    final String[] steps;
    /** Possible settings pages, newest first. Brands move them between versions, so any of them may be missing. */
    final String[] pages;

    Phone(String autostart, String[] steps, String... pages) {
        this.autostart = autostart;
        this.steps = steps;
        this.pages = pages;
    }

    boolean hasStep() { return this != OTHER; }

    static Phone of(String manufacturer) {
        switch (manufacturer == null ? "" : manufacturer.trim().toLowerCase(Locale.ROOT)) {
            case "samsung": return SAMSUNG;
            case "xiaomi": case "redmi": case "poco": return XIAOMI;
            case "oppo": case "realme": case "oneplus": return OPPO;
            case "vivo": case "iqoo": return VIVO;
            case "huawei": case "honor": return HUAWEI;
            case "infinix": case "tecno": case "itel":
            case "infinix mobility limited": case "tecno mobile limited": case "itel mobile limited": return TRANSSION;
            default: return OTHER;
        }
    }
}
