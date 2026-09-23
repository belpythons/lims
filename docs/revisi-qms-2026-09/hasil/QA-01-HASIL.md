# Dokumen Hasil QA-01 — Internal Audit: Auditor Isian Panjang & Header Bisa Diedit

## 1. Ringkasan Pekerjaan
- Mengubah isian Auditor pada modal Buat Audit (`qms-audit.html`) menjadi `<textarea>` multi-baris agar dapat menampung daftar asesor/auditor (mis. 4 nama asesor).
- Menampilkan daftar Auditor di kartu header halaman detail audit (`qms-audit-detail.html`) dengan styling `white-space: pre-line` agar setiap baris asesor tampil terpisah dan rapi.
- Menambahkan endpoint `POST /qms/audit/{id}/update` pada `BlimsQmsAuditController.java` untuk mengizinkan pengguna berwenang (`canWrite`) memperbarui seluruh metadata audit (judul, No. Audit, tahun, tanggal, auditee, auditor, standar acuan, status, dan catatan).
- Menambahkan tombol "Edit Metadata" dan modal edit metadata di `qms-audit-detail.html`.
- Mencatat seluruh pembaruan metadata ke `QMS_AUDITLOG`.

## 2. Daftar File yang Diubah / Dibuat
- `src/main/resources/templates/blims/qms-audit.html`: Mengganti input auditor satu baris menjadi textarea multi-baris.
- `src/main/resources/templates/blims/qms-audit-detail.html`: Menambahkan styling `white-space: pre-line` pada auditor, tombol "Edit Metadata", modal `#auEditBg`, dan handler JS terkait.
- `src/main/java/com/badak/laboratory/blims/BlimsQmsAuditController.java`: Menambahkan endpoint `POST /qms/audit/{id}/update` lengkap dengan validasi dan logging.
- `src/test/java/com/badak/laboratory/blims/BlimsQmsAuditControllerTest.java`: Unit test untuk update metadata audit dan verifikasi render template.

## 3. Checklist Kriteria Selesai
- ✅ Buat Audit: isian auditor multi-baris tersimpan utuh di field `c4`.
- ✅ Detail Audit: tombol Edit Metadata berfungsi memperbarui judul, No. Audit, tahun, tanggal, area, auditor multi-baris, standar, dan catatan.
- ✅ Perubahan metadata tercatat di log audit (`QMS_AUDITLOG`).
- ✅ Pengguna non-canWrite tidak melihat tombol Edit Metadata dan ditolak jika mengakses endpoint POST update.
- ⏳ Menunggu verifikasi uji browser pada alur UI penuh.

## 4. Hasil Test Otomatis
- `mvn -o -q test -Dtest=BlimsQmsAuditControllerTest`: Lulus (1 test passed).

## 5. Keputusan / Penyimpangan dari Planning
- Tidak ada penyimpangan. Seluruh field metadata dapat diedit secara konsisten.

## 6. Sisa Pekerjaan / Catatan untuk Kode Berikutnya
- QA-02 akan menangani checklist dokumen wajib dan agenda audit di internal audit.
- QA-04 akan mereplikasi fitur multi-asesor dan edit metadata ini ke External Audit (`/qms/extaudit/{id}`).
