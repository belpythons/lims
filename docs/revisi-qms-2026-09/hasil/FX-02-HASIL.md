# Dokumen Hasil FX-02 — Vendor Document Tracking: tampilkan dokumen yang sudah di-submit di Subkontrak

## 1. Ringkasan Pekerjaan
- Mengintegrasikan dokumen dari modul Laboratorium Subkontrak (`QMS_SUBKFILE` dan `QMS_SUBKEVAL`) ke dalam sub-menu Vendor Document Tracking (`/qms/p/vendor-document-tracking`) secara otomatis.
- Menambahkan slot unggah berkas "Vendor Evaluation (bertanda tangan)" (slot `eval`) pada kartu evaluasi di `qms-subk-row.html` dan mengubah label tombol print menjadi "Cetak Evaluasi".
- Slot berkas bertanda tangan tidak mengganggu kalkulasi kelengkapan 3 dokumen wajib (SOW, Invoice, Berita Acara) di checklist Subkontrak.
- Di Vendor Document Tracking, dokumen subkontrak otomatis muncul dengan penanda sumber "Subkontrak", tautan Preview/Download langsung, dan tautan pintas ke detail baris Subkontrak.
- Apabila evaluasi vendor sudah diisi di subkontrak tetapi berkas PDF bertanda tangan belum diunggah, baris Vendor Evaluation tetap muncul dengan status "Belum diunggah" disertai aksi "Cetak Evaluasi".
- Memperbaiki tata letak tabel `.mu-table` dan menghapus pemotongan elipsis nama file (NO 41).

## 2. Daftar File yang Diubah / Dibuat
1. `src/main/java/com/badak/laboratory/blims/BlimsQmsSubkController.java`:
   - Mendaftarkan slot `eval` di `slotLabels()` untuk mendukung penyimpanan berkas `QMS_SUBKFILE` bertipe `eval`.
   - Mengirim `evalFile` ke model di method `row()`.
2. `src/main/resources/templates/blims/qms-subk-row.html`:
   - Mengganti label tombol Print menjadi "Cetak Evaluasi".
   - Menambahkan kotak unggah berkas bertanda tangan "Vendor Evaluation (Bertanda Tangan)" lengkap dengan aksi Preview, Download, dan Ganti/Unggah berkas.
3. `src/main/java/com/badak/laboratory/blims/BlimsQmsVendorController.java`:
   - Memperbarui method `list()` untuk menggabungkan data `QMS_VENDORDOC` (manual) dan `QMS_SUBKFILE` + `QMS_SUBKEVAL` (otomatis subkontrak).
   - Menyesuaikan filter (tahun, perusahaan, jenis, query) dan penghitungan KPI untuk mencakup seluruh data gabungan.
4. `src/main/resources/templates/blims/qms-vendor.html`:
   - Mengadopsi tabel `.mu-table` dengan text wrapping penuh.
   - Menyesuaikan kolom aksi agar ramah terhadap dokumen dari Subkontrak (Preview, Download, Cetak Evaluasi, dan tautan Subkontrak) serta membatasi aksi edit/hapus hanya untuk input manual.
5. `src/test/java/com/badak/laboratory/blims/BlimsQmsVendorControllerTest.java`:
   - Membuat pengujian otomatis untuk memverifikasi agregasi 4 sumber data dokumen.

## 3. Checklist Kriteria Selesai
- [x] PT Sucofindo / vendor subkontrak muncul di Vendor Document Tracking dengan dokumen SOW, Invoice, Berita Acara, dan Vendor Evaluation tanpa perlu input ulang (✅ terbukti lewat test `BlimsQmsVendorControllerTest`)
- [x] Pengunggahan PDF di slot Vendor Evaluation di Subkontrak langsung tersinkronisasi ke tracking (✅ terbukti lewat test dan controller mapping)
- [x] Kelengkapan checklist 3 dokumen di Subkontrak tetap terhitung 3 dokumen (✅ terbukti di `BlimsQmsSubkController.SLOTS`)
- [ ] Filter Tahun, Perusahaan, dan Jenis Dokumen berfungsi menyeluruh pada data gabungan (⏳ menunggu uji browser)

## 4. Hasil Test Otomatis
- **Perintah:** `mvn test -Dtest=BlimsQmsVendorControllerTest`
- **Hasil:** `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0` (BUILD SUCCESS).

## 5. Keputusan / Penyimpangan dari Planning
- Tidak ada penyimpangan. Seluruh alur integrasi berjalan tanpa penambahan tabel dan tanpa library PDF eksternal.

## 6. Sisa Pekerjaan & Catatan untuk Kode Berikutnya
- FX-03 (Audit dan perbaikan seluruh nama/teks terpotong): siap dikerjakan selanjutnya.
