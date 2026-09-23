# MS-04 — Estimasi Ketidakpastian: tabel isian admin + unggah report

**Sheet:** NO 33 · **URL:** `/qms/p/ketidakpastian` · **Bergantung:** MS-03 (controller & template yang sama)

## Permintaan
Sama persis dengan NO 32, dengan label:
1. Kolom: **Bidang Pengujian, Bahan Uji, Nama Parameter, Satuan, Metode, Report Estimasi Ketidakpastian**.
2. Diisi sendiri, **hanya admin**.
3. Report = **unggah file**.
4. Filter (centang oranye) sesuai kolom nomor 1.
5. KPI: **TOTAL PARAMETER UJI, SUDAH ADA ESTIMASI KETIDAKPASTIAN, BELUM ADA ESTIMASI KETIDAKPASTIAN**.

## Kondisi sekarang
- Route `GET /qms/p/ketidakpastian` di `BlimsQmsVvController.java:177`, template `qms-vv.html` yang sama,
  konfigurasi `JENIS` kunci `kp` :110-121. Modul lama `QMS_KP` (c1 tanggal, c2 no. dok, c3 u, c4 U, c5 k,
  c6 satuan) + `QMS_KPFILE`.
- Setelah MS-03: halaman VV sudah memakai register manual generik.

## Langkah
1. **Keputusan 24 Sep 2026 (Opsi A):** memakai register bersama `QMS_PARAMREG` dari MS-03 — **tidak ada modul
   register baru**. Parameter yang sudah didaftarkan di menu Validasi otomatis tampil di sini.
2. Tambah konfigurasi `kp` pada tampilan generik MS-03: kolom report **"Report Estimasi Ketidakpastian"** = slot
   berkas `kp` di `QMS_PARAMREGFILE` (sudah masuk whitelist di MS-03); KPI **Total Parameter Uji / Sudah Ada Estimasi
   Ketidakpastian / Belum Ada Estimasi Ketidakpastian** dihitung dari slot `kp`.
3. Hak unggah/hapus berkas per slot (admin); unggah report KP tidak mengubah report VV, dan sebaliknya.
4. Data `QMS_KP` lama dibiarkan.
5. Seeder masif: baris contoh KP.

## Kriteria selesai
- Halaman Estimasi Ketidakpastian identik dengan VV kecuali label, report, dan KPI-nya; daftar parameter sama.

## Uji
- Test render `kunci=kp`: header memuat "Report Estimasi Ketidakpastian", KPI "Belum Ada Estimasi Ketidakpastian".
- Test: parameter dengan report `vv` saja → di halaman KP terhitung "Belum Ada"; unggah `kp` tidak mengubah slot `vv`.
