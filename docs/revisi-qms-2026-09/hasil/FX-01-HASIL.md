# Dokumen Hasil FX-01 — Laboratorium Subkontrak: kolom tabel sesuai GAMBAR A

## 1. Ringkasan Pekerjaan
- Mengubah kolom tabel tahunan Laboratorium Subkontrak (`/qms/subk/{id}`) agar persis sesuai referensi GAMBAR A: `No.`, `Nama Perusahaan / Instansi`, `Alamat`, `No. Telp/Fax`, `Keterangan`, `Action`.
- Menyesuaikan form tambah/ubah baris dan script modal JS agar mendukung 3 kolom data baru secara dinamis serta menambahkan datalist pilihan keterangan standar.
- Menambahkan pre-fill otomatis Alamat & No. Telp/Fax pada form Vendor Evaluation dari baris terpilih (`c2` dan `c3`).
- Memperbarui seeder `BlimsQmsMasifSubkSeeder` dengan 7 entitas data riil GAMBAR A.
- Mengatur tata letak tabel `.mu-table` dengan `table-layout: fixed` dan `overflow-wrap: break-word` agar teks panjang tidak terpotong (NO 41).

## 2. Daftar File yang Diubah / Dibuat
1. `src/main/java/com/badak/laboratory/blims/BlimsQmsSubkController.java`:
   - Mengubah `COLS` menjadi 3 kolom: `Nama Perusahaan / Instansi`, `Alamat`, `No. Telp/Fax`.
   - Menyesuaikan pemetaan data baris pada `year()`, `saveRow()`, dan `row()`.
   - Mengisi `defaultAddress` dari baris ke model untuk pre-fill form evaluasi vendor.
2. `src/main/resources/templates/blims/qms-subk-year.html`:
   - Menyesuaikan header tabel, lebar kolom (`<colgroup>`), dan field modal edit.
   - Menambahkan `.mu-table` styling untuk text wrapping dan datalist keterangan.
3. `src/main/resources/templates/blims/qms-subk-row.html`:
   - Menghubungkan pre-fill alamat dan nomor telp dari `defaultAddress` jika `ev.c3` kosong.
4. `src/main/java/com/badak/laboratory/blims/BlimsQmsMasifSubkSeeder.java`:
   - Memperbarui array data seeder `LAB` dengan 7 data instansi/lab dari GAMBAR A.
5. `src/test/java/com/badak/laboratory/blims/BlimsQmsSubkControllerTest.java`:
   - Memperbarui mock data dan assertion verifikasi header tabel baru.

## 3. Checklist Kriteria Selesai
- [x] Header tabel tahun persis: No · Nama Perusahaan / Instansi · Alamat · No. Telp/Fax · Keterangan · Action (✅ terbukti lewat test `BlimsQmsSubkControllerTest`)
- [ ] Teks panjang (nama Baristand, alamat TÜV NORD) wrap, tidak terpotong (⏳ menunggu uji browser)
- [ ] Tambah baris baru, edit baris, dan hapus baris berfungsi normal (⏳ menunggu uji browser)

## 4. Hasil Test Otomatis
- **Perintah:** `mvn test -Dtest=BlimsQmsSubkControllerTest`
- **Hasil:** `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0` (BUILD SUCCESS).

## 5. Keputusan / Penyimpangan dari Planning
- Tidak ada penyimpangan. Seluruh instruksi planning terpenuhi tanpa penambahan tabel baru.

## 6. Sisa Pekerjaan & Catatan untuk Kode Berikutnya
- FX-02 (Vendor Document Tracking menarik dokumen subkontrak): siap dikerjakan selanjutnya dengan memanfaatkan data `QMS_SUBKROW`, `QMS_SUBKFILE`, dan `QMS_SUBKEVAL`.
