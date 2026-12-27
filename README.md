# VOLT

**Volume-Operated Listening Tool.** App Android untuk dipakai saat mengemudi: musik dan notifikasi yang dibacakan, diatur dari tombol volume supaya HP bisa tetap di saku.

> Proyek santai, versi 0.9.8, masih dalam pengujian. Dibuat dan dicoba untuk HP Samsung dengan TWS.

<p>
  <img src="ui/final/app-tws-normal.png" width="200" alt="Beranda VOLT">
  <img src="ui/final/chat.png" width="200" alt="Daftar pesan">
  <img src="ui/final/dibacakan.png" width="200" alt="Pesan sedang dibacakan">
  <img src="ui/final/setup5.png" width="200" alt="Pilihan suara">
</p>

Gambar di atas adalah rancangan dengan data contoh, bukan tangkapan layar HP. Beberapa detail di app bisa berbeda.

## Fitur

- **Tombol volume jadi pengendali.** Ganti lagu, atur volume, ulangi atau lewati pesan. Gerakannya bisa diubah di Setelan.
- **Notifikasi dibacakan** lewat text-to-speech bahasa Indonesia, dari app yang kamu pilih saja. Bisa nama dan isi, atau nama saja. Kecepatan dan suara bisa dipilih.
- **Hanya dibacakan ke earphone atau headset.** Kalau tidak ada yang tersambung, pesan masuk ke daftar Chat tanpa dibacakan.
- **Menghormati Jangan Ganggu** dan notifikasi senyap, dan menunggu sampai telepon selesai.
- **Nyala otomatis** saat TWS pilihan tersambung, berhenti sendiri setelah TWS lepas.
- **Satu layar beranda**: jam, baterai TWS, kartu YT Music, Spotify dan Chat, serta pintasan WhatsApp, Discord, Maps dan Telepon. Ada mode gelap dan terang.
- **Peringatan earbud.** Menebak dari loncatan angka baterai kalau earbud satunya ikut menyala. Ini perkiraan, bukan kepastian.

## Tombol volume

Setelan bawaan:

| Saat | Gerakan | Hasil |
|---|---|---|
| Musik | Tekan | Atur volume |
| Musik | Tekan 2 kali atas / bawah | Lagu berikutnya / sebelumnya |
| Musik | Tahan | Volume terus bergerak |
| Pesan dibacakan | Tekan atas | Ulangi pesan |
| Pesan dibacakan | Tekan bawah | Pesan berikutnya |
| Pesan dibacakan | Tahan bawah | Stop semua pesan |

## Status

Belum dipastikan di HP:

- tekan 2 kali saat layar mati
- pembacaan pesan chat sungguhan

Batasan yang diketahui:

- Android hanya memberi satu angka baterai untuk sepasang TWS, bukan kiri dan kanan. Di sebagian HP angkanya bisa tidak terbaca.
- Kalau HP tidak meneruskan tombol volume ke app, VOLT memakai jalur cadangan yang tidak bisa membedakan tekan 2 kali dari tahan.
- Mesin suara Samsung bisa menolak app lain. VOLT lalu memakai mesin suara Google.

## Pasang

Butuh Android 8.0 (API 26) ke atas.

1. Unduh [volt-v0.9.8.apk](uji-tombol/volt-v0.9.8.apk) dan buka di HP. Izinkan pemasangan dari sumber ini kalau diminta.
2. Ikuti setup di app: izin, pilih TWS, pilih app, suara, lalu latihan tombol.
3. Kalau izin baca notifikasi ditolak karena "setelan terbatas", buka info app, ketuk titik tiga di kanan atas, lalu izinkan setelan terbatas.
4. Kalau Mode Mengemudi Samsung juga membacakan notifikasi, matikan di sana supaya pesan tidak dibacakan dua kali.

## Izin dan privasi

| Izin | Untuk |
|---|---|
| Akses notifikasi | Membacakan pesan dan mengenali lagu yang diputar |
| Bluetooth | Tahu kapan TWS tersambung dan membaca baterainya |
| Jalan di latar belakang | Tetap bekerja saat layar mati |
| Notifikasi | Menampilkan status Mode mengemudi |

App ini tidak meminta izin internet. Isi pesan hanya ada di memori selama Mode mengemudi menyala, tidak disimpan dan tidak masuk catatan uji.

## Build

Tanpa Gradle dan tanpa pustaka luar. Butuh Bash, JDK, `aapt`, `dalvik-exchange`, `zipalign`, `apksigner`, dan `android.jar` API 34.

```bash
cd uji-tombol/source
export ANDROID_JAR=/path/ke/android.jar
export KS_PASS=sandi-kunci-kamu
./build.sh
```

Kunci tanda tangan tidak ada di repo. Kalau `uji.keystore` belum ada, script membuat kunci baru dengan sandi dari `KS_PASS`. APK dengan kunci berbeda tidak bisa menimpa versi yang sudah terpasang, jadi copot dulu versi lamanya.

`build.sh` juga menjalankan tes gerakan tombol (`test/GestureTest.java`). `test/AppTest.java` memakai Robolectric, dan script-nya (`run.sh`, `one.sh`) masih berisi path komputer pembuatnya.

## Isi repo

| Folder | Isi |
|---|---|
| `uji-tombol/source` | Kode app (Java), aset, dan tes |
| `uji-tombol/volt-v0.9.8.apk` | Build terbaru |
| `ui/final` | Rancangan akhir dan spesifikasinya |
| `ui/animasi` | Contoh animasi |
| `ui/source` | Sumber rancangan |
| `ui/*.png` | Versi rancangan sebelumnya |

## Kredit

- Font [Figtree](https://github.com/erikdkennedy/figtree), SIL Open Font License 1.1 ([teks lisensi](uji-tombol/source/assets/figtree-OFL.txt)).
- Ikon app dari [Simple Icons](https://simpleicons.org). Nama dan logo app milik pemiliknya masing-masing. VOLT tidak berafiliasi dengan mereka.
- Foto contoh di rancangan: roket (SpaceX), kopi (Rachel Michetti, CC0), dan Hubble eXtreme Deep Field (NASA), dari data contoh [scikit-image](https://github.com/scikit-image/scikit-image). Foto ini tidak ada di dalam app.
