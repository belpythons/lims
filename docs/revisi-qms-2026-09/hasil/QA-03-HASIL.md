# Dokumen Hasil QA-03 — Internal Audit: Tabel Temuan Persis GAMBAR 2

## 1. Ringkasan Pekerjaan
- Menata ulang tabel temuan Internal Audit agar persis sesuai referensi GAMBAR 2 dengan 9 kolom: `No`, `Uraian`, `Jenis Temuan`, `Nama Bagian`, `PIC` (menggantikan nama kolom sebelumnya), `Tgl Rencana`, `Tindakan Perbaikan Terbaru`, `Status`, dan `Aksi`.
- Menambahkan fungsionalitas pengurutan kolom (sort) sisi klien (`sortTable(n)`) pada setiap header kolom temuan dengan indikator ikon.
- Merapikan kolom Aksi menjadi tombol ikon yang sejajar dan kompak (Tindakan, Edit, Hapus).
- Menghapus baris info catatan `PM/008:` di atas tabel temuan.
- Menghapus field `Bukti Objektif / Evidence` pada modal Tambah/Ubah Temuan (`fdBg`) karena bukti objektif diunggah pada modal Tindakan Perbaikan.
- Menyeragamkan status temuan menjadi `Open`, `Dalam Tindakan`, `Memenuhi`, `Tidak Memenuhi`, `Closed` (menggantikan "In Progress" dengan "Dalam Tindakan").

## 2. Daftar File yang Diubah
- `src/main/resources/templates/blims/qms-audit-detail.html`: Penataan tabel temuan 9 kolom GAMBAR 2, penghapusan baris info PM/008, penghapusan field bukti objektif pada modal `fdBg`, perapian tombol aksi, dan penambahan fungsi `sortTable`.
- `src/main/java/com/badak/laboratory/blims/BlimsQmsAuditController.java`: Mengubah `FINDING_STATUS` menjadi 5 status standar (`Open`, `Dalam Tindakan`, `Memenuhi`, `Tidak Memenuhi`, `Closed`), normalisasi status "In Progress" -> "Dalam Tindakan", dan pembaruan `saveFinding`.
- `src/test/java/com/badak/laboratory/blims/BlimsQmsAuditControllerTest.java`: Penambahan asersi untuk kolom GAMBAR 2, tidak adanya PM/008 dan Bukti Objektif di form temuan, serta daftar status temuan standar.

## 3. Checklist Kriteria Selesai
- ✅ Urutan dan nama kolom tabel temuan sesuai persis GAMBAR 2.
- ✅ Header "PIC" menggantikan nama kolom sebelumnya.
- ✅ Baris info PM/008 di atas tabel temuan sudah dihapus.
- ✅ Field Bukti Objektif di modal Tambah/Ubah Temuan sudah dihapus.
- ✅ Status temuan konsisten dengan daftar 5 status (`Open`, `Dalam Tindakan`, `Memenuhi`, `Tidak Memenuhi`, `Closed`).
- ✅ Kolom tabel temuan dapat diurutkan (sortable).
- ⏳ Menunggu verifikasi uji visual di browser.

## 4. Hasil Test Otomatis
- `mvn -o -q test -Dtest=BlimsQmsAuditControllerTest`: Lulus (1 test passed).

## 5. Keputusan / Penyimpangan dari Planning
- Tidak ada penyimpangan. Seluruh format tabel dan modal sesuai GAMBAR 2.

## 6. Sisa Pekerjaan / Catatan untuk Kode Berikutnya
- QA-04 akan menyalin seluruh struktur ini (header editable, multi-auditor textarea, 6 slot checklist, dan tabel temuan GAMBAR 2) ke modul External Audit (`/qms/extaudit/{id}`).
