# FX-01 — Laboratorium Subkontrak: kolom tabel sesuai GAMBAR A

**Sheet:** NO 38 · **URL:** `/qms/subk/{id}` · **Bergantung:** – · **Sumber temuan:** TESTING (NO 38 ❌)

## GAMBAR A (acuan)
| No. | Nama Perusahaan / Instansi | Alamat | No. Telp/Fax | Keterangan | *Action* |
|---|---|---|---|---|---|
| 1. | PT Mutuagung Lestari | Jl. Raya Bogor No. 19 KM-33, Cimanggis – Depok 16953 Jakarta | (021) 8740202 | Laboratorium Penguji dan Kalibrasi | |
| 2. | Departement Perindustrian RI Balai Riset dan Standarisasi Industri Samarinda (Baristand Industri Samarinda) | Jl. Harmonika No. 03 Samarinda, Kaltim 73123 | (0541) 732274, 746218 | Laboratorium Penguji | |
| 3. | PT Unilab Perdana | Jl. Ciledug Raya No. 10 Cipulir | +62 217253322 Fax +62 62 7253323 | Laboratorium Penguji dan Kalibrasi | |
| 4. | UPTD Balai Pengujian dan Sertifikasi Mutu Barang Disperindagkop dan UKM Prov. Kaltim | Jl. MT Haryono No.45 Samarinda | (0541) 733731 | Laboratorium Penguji dan Kalibrasi | |
| 5. | PT Bisa Mandiri Strategi Investasi | Jl. Raya Serpong Batan Indah Blok F/90, Setu, Tangerang Selatan | (021) 29432095 | Laboratorium Kalibrasi | |
| 6. | PT Trusur Unggul Teknusa | Ruko Jalan Lapangan Tembak Raya No. 64G, Cibubur, Jakarta Timur | (021) 29627001 | Laboratorium Penguji dan Kalibrasi | |
| 7. | PT. TÜV NORD Indonesia | Jl. Science Tim. 1, Sertajaya, Kec. Cikarang Tim., Kabupaten Bekasi, Jawa Barat 17530 | (021) 29574720 | Laboratorium Kalibrasi | |

Baris 1–7 diisi sendiri oleh user (NO 38 butir 2) — **tabel saja**, data di atas hanya contoh untuk dummy.

## Kondisi sekarang
- `BlimsQmsSubkController.java`: `COLS` :48-51 (6 label → c1..c6), `saveRow` menerima c1..c6 + notes.
- `QMS_SUBKROW`: c1..c6 + description=Keterangan. Template `qms-subk-year.html` merender `cols` dinamis;
  modal edit mengisi `rwC1..rwC6` (JS `for i<=6`).
- Vendor Evaluation (`QMS_SUBKEVAL`) punya field Alamat & Telp sendiri (c3) — diisi ulang manual.
- Seeder `BlimsQmsMasifSubkSeeder` mengisi 6 kolom lama.

## Langkah
1. `COLS` → `{"Nama Perusahaan / Instansi", "Alamat", "No. Telp/Fax"}`; Keterangan tetap `description`.
   Kolom akhir tabel: No. · Nama Perusahaan / Instansi · Alamat · No. Telp/Fax · Keterangan · Action.
2. Modal & JS edit: jumlah input mengikuti `COLS.length` (hapus angka 6 yang ditanam di JS/`data-c*`).
   Keterangan: `<input list>` dengan saran "Laboratorium Penguji", "Laboratorium Kalibrasi",
   "Laboratorium Penguji dan Kalibrasi" (tetap bebas ketik).
3. Data lama: c1 (nama) tetap; c2 (parameter) & c3 (no. akreditasi) **tidak otomatis cocok** dengan Alamat/Telp.
   Karena ini baru data dummy (`c9='UJI-MASIF'`), cukup reseed: hapus baris `QMS_SUBK*` bertanda lalu jalankan
   seeder baru. Jangan sentuh baris tanpa penanda.
4. Vendor Evaluation: saat form evaluasi kosong, **isi awal** Alamat & Telp dari baris (c2 + " / " + c3) —
   tidak perlu ketik dua kali; print tetap memakai nilai tersimpan di evaluasi.
5. Seeder: pakai 7 baris GAMBAR A di atas untuk tahun berjalan dan tahun lalu.
6. Perbarui `BlimsQmsSubkControllerTest` (header baru).

## Kriteria selesai
- Header tabel tahun persis: No · Nama Perusahaan / Instansi · Alamat · No. Telp/Fax · Keterangan · Action.
- Teks panjang (nama Baristand, alamat TÜV NORD) wrap, tidak terpotong (lihat FX-03).

## Uji
- Test render header; browser: tambah baris ke-8, edit, hapus.
