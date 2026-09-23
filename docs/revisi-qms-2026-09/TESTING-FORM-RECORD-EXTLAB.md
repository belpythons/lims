# Hasil Uji — FORM & RECORD dan EXTERNAL LABORATORY & VENDOR

**Tanggal:** 24 Sep 2026 · **Lingkungan:** profil H2, `http://localhost:8099/blims`, login admin, data dummy
seeder masif · **Metode:** baca kode + render halaman nyata (fetch HTML, cek header tabel, computed style) +
screenshot. Tidak ada kode yang diubah selama pengujian.

## Ringkasan

| NO | Sub navbar | Permintaan | Hasil | Tindak lanjut |
|---|---|---|---|---|
| 35 | Forms | Tabel gaya TKI + No. Terbit + Status | ✅ Sesuai | Catatan A |
| 36 | Records | Sama + No. Rekaman | ✅ Sesuai | Catatan A |
| 37 | Template | Sama + judul hanya "TEMPLATE" | ✅ Sesuai | Catatan B |
| 38 | Laboratorium Subkontrak | Kartu per tahun → tabel GAMBAR A + kolom Action | ❌ **Kolom tidak sesuai GAMBAR A** | [FX-01](FX-01-subkontrak-kolom-gambar-a.md) |
| 39 | Laboratorium Subkontrak | Action → Submit Dokumen (SOW/Invoice/BA) + Vendor Evaluation + Print format FL/CTR.03 | ✅ Sesuai | FX-03 (nama file terpotong) |
| 40 | Vendor Document Tracking | Ganti nama menu; tabel Tahun/Nama Perusahaan/Nama Dokumen/Dokumennya berisi dokumen yang sudah di-submit | ⚠️ Sebagian | [FX-02](FX-02-vendor-tracking-tarik-subkontrak.md) |
| 41 | Umum | Nama dokumen tidak boleh terpotong | ❌ Ditemukan elipsis | [FX-03](FX-03-teks-terpotong.md) |

## Detail

### NO 35 — Forms (`/qms/p/forms`) ✅
- HTTP 200, 60 baris. Header: No. · No. Formulir · Judul Formulir · Revisi · **No. Terbit** · Tgl Terbit ·
  Keterangan · **Status** · Berkas.
- Filter: cari (q), kategori, status. Judul wrap (`.mu-table`, tidak terpotong).
- **Catatan A:** pilihan status = Berlaku/Draft/Ditarik (Forms, Templates) dan Aktif/Diarsipkan/Dimusnahkan
  (Records), sedangkan sheet NO 30/31 memakai istilah **Active / Withdrawn**. Tidak diminta di NO 35–37, tapi
  sebaiknya diseragamkan setelah MS-01 selesai — konfirmasi ke CAA.

### NO 36 — Records (`/qms/p/records`) ✅
- HTTP 200, 55 baris. Header: No. · **No. Rekaman** · Judul Rekaman · Revisi · No. Terbit · Tgl Terbit ·
  Keterangan · Status · Berkas. Filter: q, jenis, status.
- Temuan kecil (dokumentasi kode): javadoc `BlimsQmsRecordController` :32-34 dan `BlimsQmsTemplateController`
  :32-33 masih menyebut c4=Lokasi/c5=PIC, padahal kode menyimpan c4=No. Terbit, c5=Tgl Terbit.

### NO 37 — Template (`/qms/p/templates`) ✅
- HTTP 200, 35 baris, judul kartu **TEMPLATE**, menu **TEMPLATE**. Header sama dengan Forms.
- **Catatan B:** teks keadaan kosong `qms-templates.html:169` masih "Daftarkan template dokumen terkendali…"
  (hanya muncul bila tabel kosong). Opsional diganti menjadi "Daftarkan template…".

### NO 38 — Laboratorium Subkontrak, tabel per tahun ❌
- `/qms/p/subkontrak` menampilkan kartu 2026/2025/2024 ✅; buka tahun → tabel 7 baris dengan kolom Action ✅.
- **Kolom tidak sesuai GAMBAR A.** GAMBAR A: **No. · Nama Perusahaan / Instansi · Alamat · No. Telp/Fax ·
  Keterangan** (Keterangan berisi "Laboratorium Penguji dan Kalibrasi" / "Laboratorium Kalibrasi" / …).
  Sekarang: No · Nama Laboratorium Subkontrak · Parameter / Ruang Lingkup Uji · No. Akreditasi · No. Kontrak / PO ·
  Periode Pelaksanaan · Nilai Kontrak · Keterangan · Action. (Penyebab: GAMBAR A belum terlihat saat implementasi.)
- Daftar lab lama tetap bisa dibuka di `/qms/p/subkontrak/lab` (tombol "Daftar Lab").

### NO 39 — Action: dokumen kelengkapan & Vendor Evaluation ✅
- `/qms/subk/row/8017`: 3 slot **Scope of Work (SOW), Invoice, Berita Acara** dengan ring kelengkapan, Preview
  (HTTP 200 `application/pdf`), Download, Ganti.
- Vendor Evaluation: 6 uraian penilaian FL/CTR.03, skor A(5)–E(1), rata-rata & kategori otomatis
  (contoh: 3.7 → "Baik & Mampu").
- **Print** `/qms/subk/row/8017/print`: header Badak LNG + kotak No. Formulir FL/CTR 3, 6 tanda "X" di kolom
  yang benar, rata-rata, kotak keterangan, tanda tangan "Bontang, <tanggal>" — sesuai contoh PDF Google Drive.
- Kekurangan: nama file di checklist memakai elipsis (lihat NO 41).

### NO 40 — Vendor Document Tracking ⚠️
- Menu sudah **Vendor Document Tracking**; `/qms/p/vendor-evaluation` lama tetap diarahkan ke halaman yang sama ✅.
- Kolom: Tahun · Nama Perusahaan · Nama Dokumen · Dokumennya · Tanggal Submit · Action ✅. Filter tahun,
  perusahaan, jenis, q ✅.
- **Belum sesuai makna permintaan:** isinya register **unggah manual terpisah** (`QMS_VENDORDOC`). Dokumen yang
  sudah di-submit di Subkontrak (SOW/Invoice/BA) dan PDF Vendor Evaluation **tidak muncul** (dicek: PT Sucofindo
  2026 yang punya 3 dokumen tidak ada di tabel). Pengguna harus mengunggah dua kali.
- Nama file di kolom Dokumennya dipotong elipsis `max-width:180px` (`qms-vendor.html:128`).

### NO 41 — Teks terpotong ❌ (bagian yang diuji)
- Tabel tahun Subkontrak (`qms-subk-year.html`): sel memakai `white-space:nowrap; text-overflow:ellipsis` dari
  gaya bawaan `.xl-table` → "PT Sucofindo (Perse…" (terbukti `scrollWidth > clientWidth`).
- Checklist dokumen Subkontrak (`qms-subk-row.html`, `.km-meta .fn`) → elipsis nama file.
- Vendor Document Tracking (`qms-vendor.html:128`) → elipsis nama file.
- Forms/Records/Templates aman (`.mu-table`).

## Bukti
Screenshot diambil selama uji (tabel tahun Subkontrak dengan teks terpotong; halaman print FL/CTR.03).
Ulangi cek otomatis di konsol browser (login dulu):
```js
const d=new DOMParser().parseFromString(await (await fetch('/blims/qms/p/forms')).text(),'text/html');
[...d.querySelectorAll('main table thead th')].map(x=>x.textContent.trim())
```
