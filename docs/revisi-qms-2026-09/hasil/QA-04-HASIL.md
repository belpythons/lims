# Hasil Pengerjaan: QA-04 — External Audit (Samakan dengan Internal Audit Terbaru)

## Ringkasan
Menyelaraskan modul External Audit (`/qms/p/external-audit` dan `/qms/extaudit/{id}`) agar sama persis dengan modul Internal Audit (QA-01, QA-02, QA-03):
1. **Metadata & Form**: Menambahkan textarea multi-assessor di modal Buat Audit dan modal Edit Metadata (`POST /qms/extaudit/{id}/update`), serta menambahkan dropdown `Jenis Asesmen` (`Asesmen Awal`, `Surveillance`, `Asesmen Ulang / Reakreditasi`) yang disimpan pada field `c7`.
2. **Checklist Dokumen**: Menstandarkan `SLOTS` menjadi 6 dokumen (menambahkan slot `agenda` — *Agenda External Audit*). Menghapus kartu *Riwayat Berkas Checklist*.
3. **Pembersihan Kartu & Endpoint Tidak Perlu**: Menghapus kartu *Siklus Asesmen Ulang* dan kartu *Memo* (NO 28) dari halaman detail beserta dead routes (`/cycle`, `/memo`, `/agenda`).
4. **Tabel Temuan GAMBAR 2**: Menerapkan 9 kolom tabel temuan standar dengan header PIC, tombol sortir interaktif (`sortTable`), action buttons (Tindakan, Edit, Hapus), modal tanpa field Bukti Objektif, dan penyeragaman status temuan (`Open`, `Dalam Tindakan`, `Memenuhi`, `Tidak Memenuhi`, `Closed`).

## Daftar File yang Diubah / Dibuat
- `src/main/java/com/badak/laboratory/blims/BlimsQmsExtAuditController.java`:
  - Standarisasi `SLOTS` (6 item termasuk `agenda`).
  - Standarisasi `FINDING_STATUS` (5 status terpadu, konversi otomatis `In Progress` -> `Dalam Tindakan`).
  - Penambahan field `jenisAsesmen` pada `create`, `update`, dan filter `list`.
  - Endpoint baru `POST /qms/extaudit/{id}/update` untuk update metadata audit eksternal.
  - Pembersihan handler tidak terpakai (`/agenda`, `/cycle`, `/memo`).
- `src/main/resources/templates/blims/qms-extaudit.html`:
  - Modal Buat Audit: textarea multi-baris `assessor` dan dropdown `jenisAsesmen`.
  - Filter list: filter dropdown `Jenis Asesmen`.
  - Kartu ringkasan audit: menampilkan badge `jenisAsesmen` dan progres `0/6 dokumen checklist`.
- `src/main/resources/templates/blims/qms-extaudit-detail.html`:
  - Tombol & modal Edit Metadata (`#auEditBg`).
  - Tampilan metadata: `Jenis Asesmen` dan Lead Assessor / Tim Asesor multi-baris (`white-space: pre-line`).
  - Checklist 6 slot dengan progres persentase.
  - Tabel temuan GAMBAR 2 (9 kolom terurut, header PIC, tombol aksi seragam).
  - Modal tambah/edit temuan (`#fdBg`) tanpa field Bukti Objektif.
  - Penghapusan kartu Memo, kartu Siklus Asesmen Ulang, kartu Agenda, dan kartu Riwayat Berkas Checklist.
- `src/test/java/com/badak/laboratory/blims/BlimsQmsExtAuditControllerTest.java` (BARU):
  - Unit test pengujian endpoint update metadata `c7` (Jenis Asesmen) dan rendering Thymeleaf untuk detail dan checklist external audit.

## Checklist Kriteria Selesai
- [x] Detail External Audit tampil identik dengan Internal Audit (kecuali label External dan field Jenis Asesmen) ✅
- [x] Tidak ada kartu Memo dan kartu Status Asesmen Ulang di halaman detail ✅
- [x] Status temuan External sama persis dengan Internal (`Open`, `Dalam Tindakan`, `Memenuhi`, `Tidak Memenuhi`, `Closed`) ✅
- [ ] Tampilan halaman detail dan list bebas teks terpotong di browser ⏳ *(menunggu uji browser)*

## Hasil Test Otomatis
- `mvn -o test -Dtest=BlimsQmsExtAuditControllerTest`:
  `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS`
- `mvn -o test -Dtest=BlimsQmsAuditControllerTest`:
  `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS`

## Keputusan / Penyimpangan dari Planning
- Sesuai keputusan 24 Sep 2026, status asesmen ulang diintegrasikan ke level audit melalui metadata `Jenis Asesmen` (`QMS_EXTAUDIT.c7`) dan kartu siklus lama dihapus demi konsistensi tampilan dengan Audit Internal.

## Sisa Pekerjaan / Catatan untuk Kode Berikutnya
- QA-04 telah menyalin seluruh standardisasi dari QA-01, QA-02, dan QA-03.
- Siap melanjutkan ke QA-05 (Customer Related - Kartu per Tahun).
