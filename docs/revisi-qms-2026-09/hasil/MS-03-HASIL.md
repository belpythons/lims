# Hasil Pengerjaan MS-03 — Verifikasi & Validasi Metode: Tabel Isian Admin + Unggah Report

**Tanggal:** 24 September 2026  
**Status:** Selesai (menunggu uji browser)

---

## 1. Ringkasan Pengerjaan
1. Mengubah halaman Verifikasi & Validasi Metode (`/qms/p/validasi-metode`) menjadi **tabel register parameter** mandiri yang diisi oleh Administrator (bukan diturunkan otomatis dari master TEST) dengan 6 kolom data utama + Report + Aksi:
   - No., Bidang Pengujian, Bahan Uji, Nama Parameter, Satuan, Metode, Report Verifikasi/Validasi, Aksi.
2. Menerapkan arsitektur **register parameter bersama (`QMS_PARAMREG`)** dengan slot berkas terpisah (`QMS_PARAMREGFILE`, slot `vv` untuk Verifikasi/Validasi dan `kp` untuk Estimasi Ketidakpastian) sesuai Keputusan Desain (Opsi A).
3. Menambahkan **baris filter kolom (`tr.flt`)** untuk menyaring instan Bidang, Bahan, Nama Parameter, Satuan, Metode, dan dropdown status report (Semua / Sudah Ada Report / Belum Ada Report).
4. Menyediakan **3 Kartu KPI**:
   - `TOTAL PARAMETER UJI`: total parameter terdaftar di register.
   - `SUDAH ADA VERIFIKASI/VALIDASI`: jumlah parameter yang sudah memiliki berkas laporan aktif (`slot="vv"`).
   - `BELUM ADA VERIFIKASI/VALIDASI`: selisih parameter yang belum memiliki berkas laporan.
5. Membatasi hak input formulir tambah di atas tabel, modal edit, tombol hapus, dan unggah/hapus berkas laporan hanya untuk **Administrator** (`ROLE_ADMIN`). Non-admin hanya memiliki hak lihat dan pratinjau/unduh berkas laporan.
6. Menambahkan modul `QMS_PARAMREGFILE` ke whitelist file endpoint di `BlimsQmsDocController.java`.
7. Menambahkan seeder masif 20 parameter uji contoh beserta lampiran report di `BlimsQmsMasifMethodSeeder.java`.

---

## 2. Daftar File yang Diubah / Dibuat
1. `src/main/java/com/badak/laboratory/blims/BlimsQmsVvController.java`
   - Kontroler generik untuk `vv` (Verifikasi & Validasi Metode) dan `kp` (Estimasi Ketidakpastian) menggunakan entri bersama `QMS_PARAMREG`, CRUD parameter admin, dan upload report per slot `vv`/`kp`.
2. `src/main/java/com/badak/laboratory/blims/BlimsQmsDocController.java`
   - Menambahkan whitelist `QMS_PARAMREGFILE` pada endpoint `/qms/docs/file/{verId}`.
3. `src/main/resources/templates/blims/qms-vv.html`
   - Template register parameter dengan 3 kartu KPI, filter kolom `tr.flt`, form input admin di atas, slot report (Preview, Download, Upload), dan modal edit parameter.
4. `src/main/java/com/badak/laboratory/blims/BlimsQmsMasifMethodSeeder.java`
   - Menambahkan seeder masif `parameterRegister` untuk menginisialisasi 20 entri parameter uji dan berkas laporan.
5. `src/test/java/com/badak/laboratory/blims/BlimsQmsVvControllerTest.java`
   - Unit test untuk perhitungan 3 kartu KPI, rendering tabel register dan template Thymeleaf, serta otorisasi admin-only.

---

## 3. Checklist Kriteria Selesai
- [x] Tabel memuat kolom Bidang Pengujian, Bahan Uji, Nama Parameter, Satuan, Metode, Report Verifikasi/Validasi: ✅ Terbukti lewat unit test & template
- [x] Formulir input mandiri di atas tabel dibatasi hanya untuk Administrator: ✅ Terbukti lewat unit test
- [x] Report berupa unggah file dengan dukungan Preview dan Download: ✅ Terbukti lewat controller & template
- [x] Baris filter kolom untuk seluruh kolom data dan status report: ✅ Terbukti lewat unit test & template
- [x] 3 Kartu KPI (Total Parameter Uji, Sudah Ada Verifikasi/Validasi, Belum Ada Verifikasi/Validasi) menghitung akurat: ✅ Terbukti lewat unit test
- [ ] Tampilan visual dan pengujian browser: ⏳ Menunggu uji browser

---

## 4. Hasil Test Otomatis
- **Perintah:** `mvn -o test -Dtest=BlimsQmsVvControllerTest`
- **Hasil:** 2/2 test lulus (`testIndexVvKpiAndRendering`, `testAdminOnlyAuthorization`).

---

## 5. Keputusan & Penyimpangan dari Planning
- Menggunakan arsitektur Opsi A (satu register `QMS_PARAMREG` bersama) dengan controller dan template generik, sehingga MS-04 (Estimasi Ketidakpastian) langsung terintegrasi secara modular.

---

## 6. Catatan untuk Kode Berikutnya
- **MS-04 (Estimasi Ketidakpastian):** Memanfaatkan controller generik `BlimsQmsVvController` dan template `qms-vv.html` dengan konfigurasi `kunci="kp"`, slot berkas `kp`, dan KPI `Sudah Ada Ketidakpastian`.
