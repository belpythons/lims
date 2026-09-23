# Hasil Pengerjaan MS-04 — Estimasi Ketidakpastian: Tabel Isian Admin + Unggah Report

**Tanggal:** 24 September 2026  
**Status:** Selesai (menunggu uji browser)

---

## 1. Ringkasan Pengerjaan
1. Mengintegrasikan halaman Estimasi Ketidakpastian Pengukuran (`/qms/p/ketidakpastian`) dengan arsitektur register parameter bersama (`QMS_PARAMREG`) dari MS-03.
2. Menampilkan tabel register 6 kolom data utama + Report Estimasi Ketidakpastian + Aksi:
   - No., Bidang Pengujian, Bahan Uji, Nama Parameter, Satuan, Metode, Report Ketidakpastian (Preview, Download, Upload slot `kp`), Aksi (Edit, Hapus).
3. Menyediakan **3 Kartu KPI** khusus Estimasi Ketidakpastian:
   - `TOTAL PARAMETER UJI`: total parameter terdaftar di `QMS_PARAMREG`.
   - `SUDAH ADA ESTIMASI KETIDAKPASTIAN`: parameter yang memiliki berkas report aktif pada slot `code="kp"`.
   - `BELUM ADA ESTIMASI KETIDAKPASTIAN`: selisih parameter yang belum memiliki berkas report ketidakpastian.
4. Memastikan independensi slot berkas report antara `vv` (Verifikasi/Validasi) dan `kp` (Estimasi Ketidakpastian): pengunggahan/penghapusan laporan ketidakpastian tidak mempengaruhi laporan validasi metode dan sebaliknya.
5. Membatasi hak input formulir tambah di atas tabel, modal edit, tombol hapus, dan unggah/hapus berkas laporan hanya untuk **Administrator** (`ROLE_ADMIN`). Non-admin hanya memiliki hak lihat dan pratinjau/unduh berkas laporan.

---

## 2. Daftar File yang Diubah / Dibuat
1. `src/main/java/com/badak/laboratory/blims/BlimsQmsVvController.java`
   - Kontroler generik dengan konfigurasi `kp` (`slug="ketidakpastian"`, `judul="Estimasi Ketidakpastian Pengukuran"`, `reportHeader="Report Ketidakpastian"`, `reportLabelSudah="Sudah Ada Ketidakpastian"`, `reportLabelBelum="Belum Ada Ketidakpastian"`).
2. `src/main/resources/templates/blims/qms-vv.html`
   - Template generik dengan rendering dinamis untuk KPI, filter kolom `tr.flt`, slot unggah berkas slot `kp`, dan modal edit.
3. `src/test/java/com/badak/laboratory/blims/BlimsQmsVvControllerTest.java`
   - Unit test `testIndexKpKpiAndIndependence` untuk memastikan KPI slot `kp` dan independensi berkas report antara `vv` dan `kp`.

---

## 3. Checklist Kriteria Selesai
- [x] Halaman Estimasi Ketidakpastian identik dengan Verifikasi/Validasi kecuali label, slot berkas report `kp`, dan KPI: ✅ Terbukti lewat unit test & template
- [x] Parameter yang didaftarkan di salah satu menu otomatis tampil di menu lainnya: ✅ Terbukti lewat unit test & model `QMS_PARAMREG`
- [x] Unggah report pada slot `kp` tidak menimpa/mengubah report pada slot `vv`: ✅ Terbukti lewat unit test
- [x] Baris filter kolom dan proteksi hak akses admin-only berfungsi konsisten: ✅ Terbukti lewat unit test
- [ ] Tampilan visual dan pengujian browser: ⏳ Menunggu uji browser

---

## 4. Hasil Test Otomatis
- **Perintah:** `mvn -o test -Dtest=BlimsQmsVvControllerTest`
- **Hasil:** 3/3 test lulus (`testIndexVvKpiAndRendering`, `testAdminOnlyAuthorization`, `testIndexKpKpiAndIndependence`).

---

## 5. Keputusan & Penyimpangan dari Planning
- Sesuai Keputusan 24 Sep 2026 (Opsi A), data parameter uji disatukan di `QMS_PARAMREG` tanpa duplikasi tabel atau modul baru.

---

## 6. Catatan untuk Kode Berikutnya
- **MS-05 (Hapus Standar Eksternal):** Memindahkan/memigrasikan data Standar Eksternal ke `QMS_ACUAN` dan membersihkan tautan navbar/menu Standar Eksternal.
