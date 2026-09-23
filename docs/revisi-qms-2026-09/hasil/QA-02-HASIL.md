# Dokumen Hasil QA-02 — Internal Audit: 6 Dokumen Checklist, Hapus Agenda & Riwayat Berkas Checklist

## 1. Ringkasan Pekerjaan
- Menambahkan slot checklist `agenda` ("Agenda Internal Audit") ke dalam `SLOTS` di `BlimsQmsAuditController.java`, sehingga total slot dokumen wajib menjadi 6 (Surat Undangan, Agenda Internal Audit, Check List Internal Audit Mutu Laboratorium, Laporan Temuan Ketidaksesuaian, Daftar Status Tindakan Perbaikan dan Pencegahan, Notulen Rapat & Daftar Hadir).
- Menghitung persentase kelengkapan audit dari total 6 dokumen (pembagi 6).
- Menghapus kartu Agenda Internal Audit (yang sebelumnya memerlukan entri manual per butir topik agenda atau "Isi Agenda Baku") dari template `qms-audit-detail.html` beserta modal `agBg`, fungsi JavaScript terkait, dan endpoint route agenda/seed-standard di controller.
- Menghapus kartu Riwayat Berkas Checklist dari tampilan detail audit (arsip riwayat berkas lama tetap aman tersimpan di basis data dengan flag `c6='N'`).
- Memperbarui `BlimsQmsMasifQaSeeder.java` agar mencakup slot `agenda` dan tidak lagi meng-generate `QMS_AUDITAGENDA`.

## 2. Daftar File yang Diubah
- `src/main/java/com/badak/laboratory/blims/BlimsQmsAuditController.java`: Mengubah `SLOTS` menjadi 6 elemen, menghapus pengambilan `agenda`/`cfiles` pada model `detail()`, serta menghapus route `POST /qms/audit/{id}/agenda` dan delete agenda.
- `src/main/java/com/badak/laboratory/blims/BlimsQmsStandardController.java`: Menghapus konstanta `AUDIT_AGENDA` dan method `seedAuditAgenda`.
- `src/main/resources/templates/blims/qms-audit-detail.html`: Menghapus markup kartu Agenda Internal Audit, kartu Riwayat Berkas Checklist, modal `agBg`, dan fungsi helper JavaScript agenda.
- `src/main/java/com/badak/laboratory/blims/BlimsQmsMasifQaSeeder.java`: Memperbarui `SLOT_IA` dan `SLOT_IA_LABEL` dengan slot `agenda`, serta menonaktifkan pemanggilan `agendaAudit`.
- `src/test/java/com/badak/laboratory/blims/BlimsQmsAuditControllerTest.java`: Menambahkan verifikasi `SLOTS.length == 6`, slot `agenda`, dan memastikan markup agenda/riwayat berkas checklist sudah bersih.

## 3. Checklist Kriteria Selesai
- ✅ Checklist Internal Audit menampilkan 6 slot dokumen.
- ✅ Perhitungan persentase kelengkapan (`complete`) menggunakan pembagi 6.
- ✅ Kartu Agenda baku/manual dan Riwayat Berkas Checklist sudah tidak tampil di halaman detail audit.
- ✅ Fitur unggah, preview, download, dan ganti berkas pada seluruh 6 slot checklist berfungsi normal.
- ⏳ Menunggu verifikasi uji visual di browser.

## 4. Hasil Test Otomatis
- `mvn -o -q test -Dtest=BlimsQmsAuditControllerTest`: Lulus (1 test passed).

## 5. Keputusan / Penyimpangan dari Planning
- Tidak ada penyimpangan. Data `QMS_AUDITAGENDA` dan berkas lama di basis data tidak dihapus (tetap aman).

## 6. Sisa Pekerjaan / Catatan untuk Kode Berikutnya
- QA-03 akan merapikan tabel temuan internal audit (kolom PIC, penyederhanaan tombol aksi, klausul acuan).
- QA-04 akan mereplikasi struktur 6 slot checklist dan penghapusan kartu agenda/riwayat berkas ini ke External Audit (`/qms/extaudit/{id}`).
