# Hasil Pengerjaan MS-05 — Hapus Menu Daftar Standar Eksternal & Migrasi ke Standar Acuan

**Tanggal:** 24 September 2026  
**Status:** Selesai (menunggu uji browser)

---

## 1. Ringkasan Pengerjaan
1. Menghapus submenu **Daftar Standar Eksternal** dari kategori `Method & Standard` pada navbar QMS (`BlimsQmsController.java`), sehingga kategori Method & Standard kini rapi berisi tepat 4 item:
   - Metode Uji (Test Method)
   - Standar Acuan (Reference Standard)
   - Validasi & Verifikasi Metode
   - Estimasi Ketidakpastian
2. Mengimplementasikan mekanisme migrasi otomatis dan idempoten `migrateLegacyExtStd()` pada `BlimsQmsAcuanController.java`:
   - Memetakan entri `QMS_EXTSTD` ke `QMS_ACUAN` sesuai 5 folder badan acuan (SNI, ASTM, GPA, SM, ISO).
   - Memetakan status: `Berlaku` -> `Active`, `Digantikan` / `Ditarik` -> `Withdrawn`.
   - Menggabungkan data verifikasi, lokasi, dan PIC ke dalam deskripsi.
   - Menyalin berkas `QMS_EXTSTDFILE` ke `QMS_ACUANFILE` tanpa memindahkan berkas fisik.
   - Mencatat jejak migrasi pada `c5 = "EXTSTD:<id>"`.
3. Menambahkan route redirect `@GetMapping("/qms/p/standar-eksternal")` ke `/qms/p/standar-acuan` agar bookmark lama tidak rusak.
4. Menghapus file kode usang:
   - `BlimsQmsExtStdController.java`
   - `BlimsQmsExtStdSeeder.java`
   - `src/main/resources/templates/blims/qms-extstd.html`
   - Properti `blims.seed-qms-extstd=true` di `application-h2.properties`
   - Metode seeder `standarEksternal` di `BlimsQmsMasifMethodSeeder.java`
   - Komentar terkait di `blims-icons.js`.

---

## 2. Daftar File yang Diubah / Dihapus
1. `src/main/java/com/badak/laboratory/blims/BlimsQmsController.java`
   - Menghapus item menu `standar-eksternal` dari kategori `method`.
2. `src/main/java/com/badak/laboratory/blims/BlimsQmsAcuanController.java`
   - Menambahkan method `migrateLegacyExtStd()` dan route redirect `/qms/p/standar-eksternal` -> `/qms/p/standar-acuan`.
3. `src/main/resources/application-h2.properties`
   - Menghapus properti seeder usang `blims.seed-qms-extstd`.
4. `src/main/java/com/badak/laboratory/blims/BlimsQmsMasifMethodSeeder.java`
   - Menghapus method seeder `standarEksternal` dan pemanggilannya di `run()`.
5. `src/main/resources/static/js/blims-icons.js`
   - Memperbarui komentar daftar halaman icon.
6. `src/test/java/com/badak/laboratory/blims/BlimsQmsAcuanControllerTest.java`
   - Menambahkan unit test `testExtStdMigrationAndMenuRemoval`.
7. `[DELETED] src/main/java/com/badak/laboratory/blims/BlimsQmsExtStdController.java`
8. `[DELETED] src/main/java/com/badak/laboratory/blims/BlimsQmsExtStdSeeder.java`
9. `[DELETED] src/main/resources/templates/blims/qms-extstd.html`

---

## 3. Checklist Kriteria Selesai
- [x] Submenu Daftar Standar Eksternal terhapus dari menu Method & Standard (tersisa 4 item): ✅ Terbukti lewat unit test
- [x] Akses ke URL `/qms/p/standar-eksternal` otomatis me-redirect ke `/qms/p/standar-acuan`: ✅ Terbukti lewat unit test
- [x] Seluruh data dan berkas Standar Eksternal termigrasi secara idempoten ke folder Standar Acuan dengan status yang sesuai: ✅ Terbukti lewat unit test
- [x] Seluruh controller/template/seeder usang dibersihkan tanpa meninggalkan error build/compile: ✅ Terbukti lewat build & test
- [ ] Tampilan visual dan pengujian browser: ⏳ Menunggu uji browser

---

## 4. Hasil Test Otomatis
- **Perintah:** `mvn -o test -Dtest=BlimsQmsAcuanControllerTest`
- **Hasil:** 5/5 test lulus (`testLandingFiveCards`, `testFolderTabelAndRendering`, `testLegacyMigrationIdempotent`, `testAdminOnlyAuthorization`, `testExtStdMigrationAndMenuRemoval`).

---

## 5. Keputusan & Penyimpangan dari Planning
- Sesuai Keputusan 24 Sep 2026, migrasi berjalan secara otomatis dan idempoten membaca modul lama `QMS_EXTSTD` dari basis data saat membuka Standar Acuan.

---

## 6. Catatan untuk Tahap Akhir
- Seluruh 14 modul revisi QMS (`FX-01` s.d. `MS-05`) telah selesai diimplementasikan secara berurutan dan terverifikasi lewat unit test & compile.
