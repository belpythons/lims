# MS-02 — Standar Acuan: 5 folder (SNI, ASTM, GPA, SM, ISO) bergaya tabel TKI

**Sheet:** NO 31 · **URL:** `/qms/p/standar-acuan` · **Bergantung:** MS-01 disarankan dulu (pola tabel + filter + status)

## Permintaan
1. "Silahkan dibuat folder-folder seperti `/qms/p/metode-uji` yang isinya **5 folder**: **SNI, ASTM, GPA, SM, ISO**."
2. "Kemudian di dalam masing-masing foldernya dibuat seperti `/qms/metode/TKI/gas`."
3. "Poin 2 ditambah tabelnya untuk tabel **status (Active / Withdrawn)**."

## Kondisi sekarang (`BlimsQmsAcuanController.java`, `qms-acuan.html`)
- **Satu tabel datar** (kartu folder dihapus 23 Sep, lihat komentar :92-105) + chip badan, pencarian, baris unggah.
- Satu modul `QMS_ACUANFILE`: code=badan, c2=No. Dokumen Eksternal, name=nama file asli, c1=file tersimpan,
  description=Nama Dokumen, c3=pengunggah, c4=waktu, status "Active". **Satu baris = satu file** (tidak bisa baris tanpa file).
- `BADAN` :45-57 (SNI, ASTM, SM, GPA, ISO) — juga dipakai `BlimsQmsExtStdController:129`.
- Route: list :106, `/qms/acuan/{kode}` :148 (redirect folder lama), upload :158, delete :181. Tidak ada edit.
- Seeder `BlimsQmsMasifMethodSeeder.standarAcuan` ±:235-290.

## Langkah
1. `GET /qms/p/standar-acuan` → **5 kartu folder** (gaya `qms-metode.html`) dengan jumlah dokumen per folder,
   urutan: SNI, ASTM, GPA, SM, ISO.
2. `GET /qms/acuan/{kode}` → **tabel folder** gaya `qms-metode-tabel.html` hasil MS-01:
   No. · No. Dokumen · Judul Dokumen · Revisi/Edisi · No. Terbit · Tgl Terbit · Keterangan · **Status** · Berkas,
   dengan baris filter kolom dan input di atas (admin saja, sama dengan MS-01).
3. Model data: pisahkan **entri** dan **berkas** seperti Metode:
   - `QMS_ACUAN` (baru): code=badan, c1=No. Dokumen, name=Judul, c2=Revisi/Edisi, c3=No. Terbit, c4=Tgl Terbit,
     description=Keterangan, status Active/Withdrawn, orderNo. **c5 dicadangkan** untuk jejak migrasi
     (`EXTSTD:<id>` dari MS-05, `ACUANFILE:<id>` dari langkah 4) — jangan dipakai untuk data lain.
   - `QMS_ACUANFILE` tetap untuk berkas, `parentId` = entri. Whitelist file endpoint sudah memuat `QMS_ACUANFILE`.
4. **Migrasi data lama** (idempoten, jalan sekali saat start, H2 & Oracle): untuk tiap `QMS_ACUANFILE` tanpa
   parentId → buat `QMS_ACUAN` dari code/c2/description lalu set parentId. Taruh di `BlimsSkemaMigrasi` atau
   runner kecil; log jumlah baris yang dimigrasi. Jangan hapus data.
5. Perbarui seeder masif agar membuat entri + berkas.
6. Hak input: ikut MS-01 (**admin saja**). Sheet tidak menyebut khusus; ubah bila CAA meminta lain.

## Kriteria selesai
- Halaman awal: 5 folder. Masuk folder: tabel bergaya TKI + No. Terbit + Status + filter kolom.
- Data lama tetap muncul di folder yang benar dengan berkasnya.

## Uji
- Test migrasi: 2 `QMS_ACUANFILE` lama → 2 `QMS_ACUAN` + parentId terisi; jalan kedua kali tidak menggandakan.
- Browser: folder ASTM → filter "D1945" → Preview berkas.
