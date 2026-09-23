# Hasil Pengerjaan: MS-01 — Metode Uji (Filter Kolom, No. Terbit, Status, Input Admin Saja)

## Ringkasan
Menyelesaikan pembaruan fitur Metode Uji (`/qms/p/metode-uji` dan `/qms/metode/{jenis}/{lab}`):
1. **Pembaruan Kolom Tabel**:
   - Menambahkan kolom **No. Terbit** (`c5` pada `QMS_METODE`).
   - Menambahkan kolom **Status** (`Active` / `Withdrawn`) dengan badge penanda (`.st-active` hijau dan `.st-withdrawn` merah).
   - Susunan kolom: No. · No. Dokumen · Judul Dokumen · Revisi · No. Terbit · Tgl Terbit · Keterangan · Status · Berkas & Aksi.
2. **Baris Filter Kolom (`tr.flt`)**:
   - Menambahkan input filter pada setiap kolom tabel (No. Dokumen, Judul, Revisi, No. Terbit, Tgl Terbit, Keterangan, serta dropdown Status: Semua / Active / Withdrawn).
   - Filter dilakukan di sisi klien (JS instan) tanpa reload halaman.
3. **Pembatasan Hak Akses (Hanya Admin)**:
   - Form tambah dokumen, tombol edit, tombol hapus, dan form unggah berkas hanya ditampilkan jika login sebagai Administrator (`ROLE_ADMIN`).
   - Semua route POST (`add`, `update`, `delete`, `upload`) memvalidasi `isAdmin(auth)` dan menolak akses non-admin dengan pesan error izin.
4. **Modal Edit Dokumen**:
   - Menambahkan modal edit dan route `POST /qms/metode/entry/{id}/update` bagi Admin untuk memperbarui data metode uji termasuk mengubah status menjadi `Withdrawn`.

## Daftar File yang Diubah / Dibuat
- `src/main/java/com/badak/laboratory/blims/BlimsQmsMetodeController.java`:
  - Menambahkan method `isAdmin(Authentication auth)`.
  - Memperbarui `tabel` untuk memetakan `noTerbit` (`c5`) dan `status`.
  - Menambahkan parameter `noTerbit` dan `status` pada `POST /qms/metode/{jenis}/{lab}/add`.
  - Menambahkan endpoint `POST /qms/metode/entry/{id}/update`.
  - Memproteksi seluruh aksi write/delete/upload dengan `isAdmin(auth)`.
- `src/main/resources/templates/blims/qms-metode-tabel.html`:
  - Menambahkan kolom No. Terbit dan Status.
  - Menambahkan baris filter kolom (`<tr class="flt">`) dan script filter JavaScript.
  - Menambahkan modal edit metode uji (hanya Admin).
- `src/main/resources/templates/blims/qms-metode-tko.html`:
  - Menambahkan baris filter kolom untuk berkas TKO.
- `src/test/java/com/badak/laboratory/blims/BlimsQmsMetodeControllerTest.java` (BARU):
  - Unit test pengujian rendering model tabel (No. Terbit, Status, `tr.flt`) dan penolakan hak akses non-admin.

## Checklist Kriteria Selesai
- [x] Semua tabel folder punya baris filter kolom ✅
- [x] No. Terbit & Status tampil dan bisa diisi/diubah ✅
- [x] Login non-admin: tidak ada form input/edit/hapus/unggah; POST langsung ditolak ✅
- [ ] Pengujian filter dan interaksi edit di browser ⏳ *(menunggu uji browser)*

## Hasil Test Otomatis
- `mvn -o test "-Dtest=BlimsQmsMetodeControllerTest"`:
  `Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS`

## Keputusan / Penyimpangan dari Planning
- Sesuai instruksi planning, field `c5` dipakai khusus untuk No. Terbit pada modul `QMS_METODE`, tanpa mengganggu modul lain.

## Sisa Pekerjaan / Catatan untuk Kode Berikutnya
- Pola tabel metode uji dengan filter baris dan badge status ini dijadikan acuan untuk **MS-02** (Standar Acuan 5 folder), **MS-03** & **MS-04** (Validasi/Verifikasi & Estimasi Ketidakpastian), serta pembersihan **MS-05**.
