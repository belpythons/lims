# FX-02 — Vendor Document Tracking: tampilkan dokumen yang sudah di-submit di Subkontrak

**Sheet:** NO 40 · **URL:** `/qms/p/vendor-document-tracking` · **Bergantung:** FX-01 disarankan dulu ·
**Sumber temuan:** TESTING (NO 40 ⚠️)

## Permintaan
"Isinya adalah **trackingan dokumen yg udh di submit dr tahun berapa-berapa** itu. Tabelnya: Tahun · Nama
Perusahaan · Nama Dokumen (mis. SOW/Invoice/Berita Acara/**Vendor Evaluation yg udh di-pdf-in** itu) · Dokumennya."

## Kondisi sekarang
- `BlimsQmsVendorController.java` — modul `QMS_VENDORDOC` (c1 tahun, c2 perusahaan, name nama dokumen, c3 jenis,
  c5 file tersimpan, c4 nama asli, c6 tanggal…) diisi **manual** lewat `POST /qms/vendor-document/save` :213.
  List `GET /qms/p/vendor-document-tracking` :115 (filter tahun/perusahaan/jenis/q).
- Dokumen Subkontrak: `QMS_SUBKFILE` (parentId=baris `QMS_SUBKROW`, code=sow|invoice|ba, c6=Y aktif);
  tahun = `QMS_SUBK.c1` (induk baris); perusahaan = `QMS_SUBKROW.c1`.
- Vendor Evaluation hanya dirender HTML (`/qms/subk/row/{id}/print`), **tidak ada PDF tersimpan**.

## Langkah
1. Di `list()`, gabungkan dua sumber menjadi satu daftar baris tampilan:
   - baris manual `QMS_VENDORDOC` (seperti sekarang);
   - baris otomatis dari setiap `QMS_SUBKFILE` aktif: Tahun (dari QMS_SUBK), Nama Perusahaan, Nama Dokumen =
     label slot (Scope of Work (SOW) / Invoice / Berita Acara), Dokumennya = nama file + Preview/Download via
     `/qms/docs/file/{id}` (sudah di whitelist), Tanggal = c4. Tandai sumber "Subkontrak" dan tautkan ke
     `/qms/subk/row/{rowId}`. Baris otomatis **tidak bisa diedit/hapus** di halaman ini (kelola dari Subkontrak).
   - baris otomatis **Vendor Evaluation** (lihat langkah 2).
2. **Vendor Evaluation — keputusan 24 Sep 2026: halaman cetak web + slot unggah berkas final** (tanpa library PDF baru):
   1. Di kartu Vendor Evaluation (`qms-subk-row.html`), tombol "Print" diganti label **"Cetak Evaluasi"**
      (tetap membuka `/qms/subk/row/{id}/print` — sudah A4 sesuai format FL/CTR.03).
   2. Tambah slot unggah **"Vendor Evaluation (bertanda tangan)"** — slot `eval` di `BlimsQmsSubkController.SLOTS`
      memakai mekanisme `QMS_SUBKFILE` + versi yang sama. Tampilkan slot ini **di kartu Vendor Evaluation** (di bawah
      tombol Cetak), bukan di checklist, dan **tidak dihitung** dalam kelengkapan 3 dokumen NO 39
      (buat `SLOTS` checklist dan slot eval terpisah, atau beri flag).
   3. Vendor Document Tracking menampilkan evaluasi dari berkas slot `eval` yang diunggah. Bila evaluasi sudah diisi
      tetapi berkas bertanda tangan belum diunggah, tampilkan baris dengan status "Belum diunggah" + tautan
      "Cetak Evaluasi", agar kekurangan terlihat.
3. Filter (tahun, perusahaan, jenis) berlaku untuk kedua sumber. Jenis dokumen otomatis dipetakan:
   sow→SOW, invoice→Invoice, ba→Berita Acara, eval→Vendor Evaluation.
4. KPI/jumlah di halaman menghitung gabungan.
5. Nama file tidak dipotong (hapus `max-width:180px…ellipsis` di `qms-vendor.html:128`, lihat FX-03).

## Kriteria selesai
- PT Sucofindo 2026 (data dummy) muncul dengan 3 dokumen + 1 Vendor Evaluation tanpa unggah ulang.
- Unggah PDF bertanda tangan di slot Vendor Evaluation → langsung muncul di tracking; kelengkapan checklist tetap /3.
- Filter Tahun 2025 → hanya dokumen 2025 dari kedua sumber.

## Uji
- Test controller dengan mock: 1 VENDORDOC + 2 SUBKFILE + 1 SUBKEVAL → 4 baris, jenis benar.
