# Hasil Pengerjaan MS-02 — Standar Acuan: 5 Folder Bergaya Tabel TKI

**Tanggal:** 24 September 2026  
**Status:** Selesai (menunggu uji browser)

---

## 1. Ringkasan Pengerjaan
1. Mengubah halaman awal Standar Acuan (`/qms/p/standar-acuan`) menjadi tampilan **5 kartu folder** (SNI, ASTM, GPA, SM, ISO) dengan jumlah dokumen terdaftar di masing-masing badan standar.
2. Membuat tampilan **tabel register per folder** (`/qms/acuan/{kode}`) bergaya tabel TKI (`qms-metode-tabel.html`) dengan 9 kolom:
   - No., No. Dokumen, Judul Dokumen, Revisi/Edisi, No. Terbit, Tgl Terbit, Keterangan, Status (badge Active/Withdrawn), Berkas & Aksi (Preview, Download, Edit modal, Hapus, Unggah berkas).
3. Menambahkan **baris filter kolom** (`tr.flt`) pada setiap kolom filterable dan dropdown status.
4. Memisahkan model data menjadi entri (`QMS_ACUAN`) dan berkas (`QMS_ACUANFILE` dengan `parentId`).
5. Menyediakan mekanisme migrasi idempoten `migrateLegacyAcuanFiles()` untuk memigrasikan `QMS_ACUANFILE` lama (tanpa `parentId`) ke entri `QMS_ACUAN` dengan jejak `c5 = "ACUANFILE:<id>"`.
6. Membatasi hak penambahan, pengubahan, penghapusan entri, dan pengunggahan/penghapusan berkas hanya untuk **Administrator** (`canWrite = isAdmin`).

---

## 2. Daftar File yang Diubah / Dibuat
1. `src/main/java/com/badak/laboratory/blims/BlimsQmsAcuanController.java`
   - Kontroler 5 kartu folder (`/qms/p/standar-acuan`), register per folder (`/qms/acuan/{kode}`), CRUD entri acuan (`add`, `updateEntry`, `deleteEntry`), manajemen berkas (`uploadFile`, `deleteFile`), dan migrasi idempoten data lama.
2. `src/main/resources/templates/blims/qms-acuan.html`
   - Template 5 kartu folder (SNI, ASTM, GPA, SM, ISO) dengan ikon relevan, nama panjang, deskripsi badan, dan counter dokumen.
3. `src/main/resources/templates/blims/qms-acuan-tabel.html`
   - Template tabel register per folder dengan filter row `tr.flt`, badge status, form input admin di atas, dan modal edit admin.
4. `src/test/java/com/badak/laboratory/blims/BlimsQmsAcuanControllerTest.java`
   - Unit test untuk landing 5 kartu, render tabel folder, migrasi idempoten data lama, dan otorisasi admin-only.

---

## 3. Checklist Kriteria Selesai
- [x] Halaman awal menampilkan 5 folder (SNI, ASTM, GPA, SM, ISO) dengan counter dokumen: ✅ Terbukti lewat unit test & template
- [x] Masuk ke dalam folder menampilkan tabel register bergaya TKI lengkap dengan kolom `No. Terbit`, `Status` (Active/Withdrawn), dan filter baris: ✅ Terbukti lewat unit test & template
- [x] Formulir tambah, tombol edit modal, dan hapus entri dibatasi hanya untuk admin: ✅ Terbukti lewat unit test
- [x] Migrasi idempoten data berkas acuan lama (`QMS_ACUANFILE` tanpa parentId) berjalan otomatis tanpa duplikasi: ✅ Terbukti lewat unit test
- [ ] Tampilan visual dan interaksi preview/download berkas di browser: ⏳ Menunggu uji browser

---

## 4. Hasil Test Otomatis
- **Perintah:** `mvn -o test -Dtest=BlimsQmsAcuanControllerTest`
- **Hasil:** 4/4 test lulus (`testLandingFiveCards`, `testFolderTabelAndRendering`, `testLegacyMigrationIdempotent`, `testAdminOnlyAuthorization`).

---

## 5. Keputusan & Penyimpangan dari Planning
- Sesuai instruksi MS-01 & MS-02, kolom `c5` pada `QMS_ACUAN` dicadangkan khusus untuk jejak migrasi (`ACUANFILE:<id>` dan `EXTSTD:<id>` saat MS-05).

---

## 6. Catatan untuk Kode Berikutnya
- **MS-03 (Validasi & Verifikasi Metode):** Menggunakan tabel register parameter `QMS_PARAMREG` dengan 9 kolom dan slot upload berkas `QMS_VVFILE`.
- **MS-05 (Standar Eksternal):** Saat menghapus Standar Eksternal, data yang ada akan dimigrasikan ke `QMS_ACUAN` dengan `c5 = "EXTSTD:<id>"`.
