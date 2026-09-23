# MS-03 — Verifikasi & Validasi Metode: tabel isian admin + unggah report

**Sheet:** NO 32 · **URL:** `/qms/p/validasi-metode` · **Bergantung:** – (MS-04 memakai hasil ini)

## Permintaan
1. "Bagian ini dibuat tabel yg isi tabelnya adalah **Bidang Pengujian, Bahan Uji, Nama Parameter, Satuan, Metode,
   Report Verifikasi/Validasi**."
2. "Poin 1 ini nanti dibuat untuk **ngisi sendiri** aja jadi yg bisa isi **hanya admin**."
3. "Jangan lupa kalo Report itu berarti **unggah file**."
4. "Bagian centang oranye itu nanti di **filter sesuai nomor 1**." (gambar: kotak pencarian "Cari kode atau nama" + Cari)
5. "Bagian centang biru nanti dibuat aja **TOTAL PARAMETER UJI, SUDAH ADA VERIFIKASI/VALIDASI, BELUM ADA
   VERIFIKASI/VALIDASI**." (gambar: 3 kartu KPI — 61 Parameter Uji, 0 Parameter Sudah Ada Rekaman, 0 Total Rekaman)

## Kondisi sekarang (`BlimsQmsVvController.java`, `qms-vv.html`, `qms-vv-detail.html`)
- **Satu controller untuk VV dan KP** — konfigurasi per jenis di peta statis `JENIS` :95-122 (`kunci` vv/kp).
- Route: `GET /qms/p/validasi-metode?q=` :172 → `index()` :182-222; detail `/qms/vv/{kunci}/{kode}` :225;
  save :271; delete rec :310; file :326; delete file :348.
- Baris tabel = **parameter dari master `TEST`** (`svc.masters("TEST")` :188, yang aktif). Kolom: Kode, Nama,
  Satuan (TEST.c4), Rekaman, Terakhir, Kesimpulan, Aksi. Rekaman `QMS_VV` per parameter (c1 Validasi/Verifikasi,
  c2 No. Dokumen, c3 Tanggal, c4 Pelaksana, c5 Kesimpulan, c6 Metode Acuan), berkas `QMS_VVFILE`.
- KPI :34-38 (totalParam, paramBerekaman, totalRekaman). canWrite = ADMIN/MANAGER/REVIEWER.
- **Bidang Pengujian / Bahan Uji / Metode tidak ada** di TEST (terdekat: `SUBSTANCE`, `PARAM_METODE` — kosong).

## Keputusan desain
- Sheet minta "ngisi sendiri" → tabel menjadi **register manual** yang diisi admin, **bukan** diturunkan otomatis
  dari master TEST (data Bidang/Bahan/Metode belum ada di master).
- **Keputusan 24 Sep 2026 (Opsi A): satu register parameter bersama untuk VV dan KP**, dengan **dua slot berkas
  terpisah** dan **dua tampilan terpisah**. Parameter cukup didaftarkan sekali; menu Validasi menampilkan report
  VV + KPI VV, menu Ketidakpastian (MS-04) menampilkan report KP + KPI KP.

## Langkah
1. Modul baru **`QMS_PARAMREG`** (register bersama, satu baris = satu parameter uji):
   c1=Bidang Pengujian, c2=Bahan Uji, name=Nama Parameter, c3=Satuan, c4=Metode, description=Keterangan (opsional),
   status Active, orderNo.
   Berkas report: **`QMS_PARAMREGFILE`** (parentId=baris, **code = slot `vv` | `kp`**, name=file asli, c1=tersimpan,
   c3=oleh, c4=waktu, c6=Y/N aktif per slot — versi lama tidak dihapus).
   **Tambahkan `QMS_PARAMREGFILE` ke whitelist file endpoint.**
2. Tabel: No · Bidang Pengujian · Bahan Uji · Nama Parameter · Satuan · Metode · **Report Verifikasi/Validasi**
   (Preview/Download bila ada, tombol Unggah/Ganti untuk admin; "Belum ada" bila kosong) · Aksi (Edit/Hapus, admin).
3. Input baris (admin saja): form di atas tabel atau modal, pola MS-01. `isAdmin` di controller + template.
4. **Filter** menggantikan kotak cari lama: baris filter per kolom 1 (Bidang, Bahan, Parameter, Satuan, Metode) +
   select "Status report: Semua / Sudah / Belum". Pakai `qmsTableFilter` dari MS-01 bila sudah ada.
5. KPI (3 kartu): **Total Parameter Uji** = jumlah baris; **Sudah Ada Verifikasi/Validasi** = baris dengan report
   aktif; **Belum Ada Verifikasi/Validasi** = selisihnya.
6. Buat tampilan **generik per `kunci`** (`vv`/`kp`): label kolom report, label KPI, dan **slot berkas** (`vv`/`kp`)
   diambil dari konfigurasi `JENIS` — datanya sama (`QMS_PARAMREG`). Di MS-03 cukup konfigurasi `vv` yang aktif;
   MS-04 menambah `kp`. Tambah/Edit/Hapus parameter dari menu mana pun mengubah register bersama; **konfirmasi hapus
   wajib menyebut** "parameter ini juga hilang dari Estimasi Ketidakpastian beserta report-nya". Halaman lama per-parameter (`/qms/vv/{kunci}/{kode}`) dan data `QMS_VV` lama dibiarkan
   (tidak ditautkan) — jangan hapus data.
7. Nama parameter/metode panjang wrap (NO 41).
8. Seeder masif: isi ±20 baris contoh (Bidang: Gas/Wet/Environment; Bahan: LNG, Air Limbah, …), sebagian dengan report PDF.

## Kriteria selesai
- Tabel 6 kolom data sesuai permintaan + Report berupa unggah file; filter per kolom; 3 KPI sesuai definisi.
- Non-admin: hanya lihat & unduh.

## Uji
- Test controller: KPI (3 baris, 1 punya report slot vv, 1 punya slot kp saja → VV 3 / 1 / 2); non-admin POST ditolak.
- Browser: tambah baris → unggah PDF → KPI "Sudah" naik; filter Bahan Uji "LNG".
