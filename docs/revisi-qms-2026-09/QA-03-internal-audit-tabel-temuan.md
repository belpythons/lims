# QA-03 — Internal Audit: tabel Temuan persis GAMBAR 2

**Sheet:** NO 25, NO 26 (baris pertama) · **URL:** `/qms/audit/{id}` · **Bergantung:** –

## Permintaan
- NO 25:
  1. "Ini masih berantakan bgt. Sebagai referensi lihat GAMBAR 2."
  2. "Tabelnya persis seperti GAMBAR 2. Cuma bagian **Wakil LPK diganti menjadi PIC**."
  3. "Bagian aksi nya silahkan dirapikan." (gambar: tombol Tindakan/Edit/Hapus berantakan, dilingkari merah)
  4. "Bagian yg saya centang merah (**PM 008 lalala**) hapus aja." (baris info di atas tabel)
- NO 26 (ke-1): "**Bukti objektif** yg disini hapus aja, kan udah ada di button tindakan." (gambar: modal
  Tambah Temuan, field "Bukti Objektif / Evidence").

## GAMBAR 2 (referensi tabel)
Kolom berurutan, tiap header punya ikon urut (sort):

| No | Uraian | Jenis Temuan | Nama Bagian | **PIC** (dulu Wakil LPK) | Tgl Rencana | Tindakan Perbaikan Terbaru | Status | Aksi |
|---|---|---|---|---|---|---|---|---|

- **Uraian**: teks temuan, lalu di bawahnya daftar kecil `Kategori : 2`, `Klausul : 5.3 dan 8.4`, `Auditor : Ratu Uffiah`.
- **Nama Bagian**: mis. "Ruang Lingkup".
- **PIC**: mis. "Aulia dan Ferry".
- **Tindakan Perbaikan Terbaru**: tiga blok berlabel — *Analisis Penyebab*, *Koreksi*, *Tindakan Korektif* —
  lalu tautan *Bukti* dengan ikon unduh.
- **Status**: mis. "Memenuhi".
- **Aksi**: satu ikon kecil (pensil) — rapi, bukan deretan tombol.

## Kondisi sekarang
- Kartu Temuan: `qms-audit-detail.html:201-305`; chip ringkasan :206-212; tombol Tambah :215;
  **info PM/008 :220-224**; header :228-237; Uraian :241-251; PIC dari tindakan terbaru; Tgl :254-260;
  Tindakan Terbaru :261-279; Aksi :283-296 (Tindakan :285-287 `fdActOpen`, Edit :288-290 `fdEdit`, Hapus :291-294).
- Modal Tambah/Ubah Temuan `fdBg` :374-418; **Bukti Objektif textarea :411** → disimpan di `QMS_FINDING.description`.
- Modal Tindakan `fdaBg` :487-518 (tgl, pic, sebab, koreksi, korektif, file bukti).
- Modul: `QMS_FINDING` (code F-nn, name=uraian, c1 klasifikasi, c2 klausul, c3 area/proses, c4 status, c5 target,
  c6 kategori, c7 asesor, c8 jenis, description=bukti objektif); `QMS_FINDACTION` (c2 PIC, c3 analisis, c4 koreksi,
  c5 korektif, c6 Y/N current); `QMS_FINDFILE` (bukti file).
- Bug kecil: handler Escape :608 tidak menutup `fdaBg`.

## Langkah
1. Hapus blok info PM/008 (:220-224). Jangan sentuh logika 30 hari kerja lain tanpa perlu (hint target di modal boleh tetap).
2. Susun ulang header & sel sesuai GAMBAR 2:
   - Uraian + sub-daftar Kategori (c6), Klausul (c2), Auditor (c7). Badge klasifikasi boleh tetap kecil.
   - Jenis Temuan (c8) · Nama Bagian (c3) · **PIC** (c2 tindakan terbaru; header teks "PIC") · Tgl Rencana (c5)
     · Tindakan Perbaikan Terbaru (3 blok berlabel + tautan Bukti) · Status (c4) · Aksi.
3. Tambah ikon sort per header: urut sisi klien (JS kecil di template, tanpa library baru).
4. Aksi: satu tombol ikon (mis. `more_vert`/`edit`) yang membuka menu kecil berisi **Tindakan**, **Edit**, **Hapus**
   — atau tiga ikon kecil sejajar rata; pilih satu, konsisten, tidak turun baris berantakan.
5. Modal Tambah/Ubah Temuan: hapus field Bukti Objektif (:411) dan parameter terkaitnya di `POST .../finding` (:395).
   Data `description` lama dibiarkan; tidak ditampilkan lagi.
6. Perbaiki Escape agar juga menutup `fdaBg`.
6a. **Status temuan diseragamkan** (keputusan 24 Sep, berlaku juga untuk External di QA-04):
    `Open` · `Dalam Tindakan` · `Memenuhi` · `Tidak Memenuhi` · `Closed`. Tidak ada status lain (mis. "Asesmen Ulang")
    di level temuan. "In Progress" lama ditampilkan & disimpan ulang sebagai "Dalam Tindakan": ubah daftar status di
    controller, lalu migrasi idempoten `QMS_FINDING.c4 'In Progress' → 'Dalam Tindakan'`. Periksa semua pembaca c4
    (hitung temuan terbuka `temuanSelesai`, chip ringkasan :206-212, blokir status Closed audit :374) agar
    "Dalam Tindakan" tetap dihitung terbuka.
7. Semua teks boleh turun baris, tidak ada elipsis (NO 41).

## Kriteria selesai
- Urutan dan nama kolom sama persis dengan tabel di atas; header "Wakil LPK" tidak ada, "PIC" ada.
- Tidak ada baris PM/008 dan field Bukti Objektif; bukti tetap bisa diunggah lewat Tindakan.
- Kolom bisa diurutkan dengan klik header.

## Uji
- Test render: header persis `[No, Uraian, Jenis Temuan, Nama Bagian, PIC, Tgl Rencana, Tindakan Perbaikan Terbaru, Status, Aksi]`;
  tidak memuat "PM/008" dan "Bukti Objektif".
- Browser: temuan dengan 3 tindakan → hanya yang terbaru tampil; klik header Tgl Rencana → urutan berubah.
