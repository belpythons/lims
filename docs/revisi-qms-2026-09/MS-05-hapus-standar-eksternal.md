# MS-05 — Hapus menu Daftar Standar Eksternal

**Sheet:** NO 34 · **URL:** `/qms/p/standar-eksternal` · **Bergantung:** MS-02 (penggantinya harus sudah ada)

## Permintaan
"NAVBAR DISINI DIHAPUS AJA KARNA UDAH DIGANTI KE STANDAR ACUAN."

## Semua yang merujuk fitur ini
1. Menu: `BlimsQmsController.java:85` `{"standar-eksternal", "Daftar Standar Eksternal", "8"}` — daftar `MENU`
   juga dipakai `INDEX` (fallback `/qms/p/{slug}` + pencarian, :118-125).
2. Controller `BlimsQmsExtStdController.java` (route :88, :138, :182, :195, :214) — memakai `BlimsQmsAcuanController.BADAN` (:129).
3. Template `qms-extstd.html`.
4. Seeder `BlimsQmsExtStdSeeder.java` (@Order 78) + properti `blims.seed-qms-extstd` di `application-h2.properties:105`.
5. `BlimsQmsMasifMethodSeeder.java`: `standarEksternal()` :405-453, pemanggilan :130, teks log :133, `LOKASI` :103-106, javadoc :16.
6. Whitelist file `BlimsQmsDocController.java:289` (`QMS_EXTSTDFILE`).
7. Komentar saja: `static/js/blims-icons.js:148-149`.
Tidak dirujuk: dashboard QMS, notifikasi, test.

## Langkah
1. Hapus entri menu (:85).
2. Hapus controller, template, seeder ExtStd, properti seeder, dan bagian `standarEksternal` di seeder masif.
3. Route lama `/qms/p/standar-eksternal` → **redirect** ke `/qms/p/standar-acuan` (satu `@GetMapping` kecil di
   `BlimsQmsAcuanController`) agar bookmark tidak jadi halaman kosong fallback.
4. **Migrasi otomatis `QMS_EXTSTD` → Standar Acuan (keputusan 24 Sep 2026)** — dikerjakan **sebelum** kode
   ExtStd dihapus, sebagai runner idempoten (pola `BlimsSkemaMigrasi`/CommandLineRunner), jalan di H2 maupun Oracle:
   - Tiap `QMS_EXTSTD` → satu `QMS_ACUAN` (model dari MS-02):
     | QMS_EXTSTD | → QMS_ACUAN |
     |---|---|
     | c1 badan | code = folder (SNI/ASTM/GPA/SM/ISO) |
     | code No. Standar | c1 No. Dokumen |
     | name Judul | name Judul |
     | c2 edisi | c2 Revisi/Edisi |
     | c3 Berlaku / Digantikan / Ditarik | status **Active** / **Withdrawn** / **Withdrawn** |
     | description, c4 tgl verifikasi, c5 lokasi, c6 PIC | description (digabung: "Verifikasi terakhir …, Lokasi …, PIC …") |
     | c9 (penanda dummy `UJI-MASIF`) | c9 disalin apa adanya |
   - Badan di luar 5 folder: tebak dari awalan No. Standar (`ASTM D…`→ASTM, `ISO …`→ISO, `SNI …`→SNI,
     `GPA …`→GPA, `SM …`→SM); bila tetap tidak cocok → **jangan migrasikan**, tulis ke log dengan id-nya dan
     laporkan jumlahnya (keputusan manual).
   - Berkas `QMS_EXTSTDFILE` → baris `QMS_ACUANFILE` baru dengan `parentId` = entri baru, **c1 (nama file
     tersimpan) disalin** — file fisik tidak disalin/dipindah.
   - Idempoten: simpan jejak sumber di entri baru (mis. `c5 = "EXTSTD:<id lama>"`; pastikan c5 tidak dipakai MS-02,
     sesuaikan bila bentrok) dan lewati sumber yang jejaknya sudah ada. Data `QMS_EXTSTD` lama **tidak dihapus**.
   - Log ringkas: jumlah dimigrasi / dilewati / tidak terpetakan.
4a. Whitelist `QMS_EXTSTDFILE` di `BlimsQmsDocController` boleh dihapus setelah migrasi (berkas kini dilayani lewat
    `QMS_ACUANFILE`); runner migrasi tetap membaca modul lama dari DB.
5. Bersihkan komentar di `blims-icons.js`.

## Kriteria selesai
- Menu Method & Standard: Metode Uji, Standar Acuan, Validasi & Verifikasi, Estimasi Ketidakpastian (4 item).
- `/qms/p/standar-eksternal` mengarah ke Standar Acuan. Build & test hijau.
- Semua data & berkas Standar Eksternal yang terpetakan muncul di folder Standar Acuan dengan status Active/Withdrawn.

## Uji
- Test: `BlimsQmsController.menu()` kategori method tidak memuat slug `standar-eksternal`.
- Test migrasi (mock/in-memory): 3 EXTSTD (ASTM Berlaku + 1 berkas, SNI Ditarik, badan "API") → 2 ACUAN
  (Active, Withdrawn) + 1 ACUANFILE, 1 tidak terpetakan; jalan kedua kali → 0 baris baru.
- Browser: berkas standar lama bisa di-Preview dari folder Standar Acuan yang benar.
- `mvn -o -q compile` + seluruh test lulus.
