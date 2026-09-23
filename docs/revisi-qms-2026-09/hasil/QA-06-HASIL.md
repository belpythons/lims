# Hasil Pengerjaan: QA-06 — Customer Related (Analisa 1 Halaman & Auto-Klasifikasi Feedback)

## Ringkasan
Menyelesaikan perbaikan alur dan tampilan analisa survei kepuasan pelanggan (CSAT) menjadi 1 halaman tanpa tab dengan alur otomatis:
1. **1 Halaman Tanpa Tab**:
   - Menghapus navigasi 4 tab dan tombol "Detail & Visualisasi".
   - Area atas: Kartu **Form** (link Google Form + unggah Excel/CSV) dan Kartu **Laporan** (laporan bertandatangan) sesuai GAMBAR 1 hijau.
   - **Total Nilai (GAMBAR 6)**: Rata-rata skor (`4.46 / 5.00`), jumlah responden, serta Kategori Mutu dengan rentang GAMBAR 7 (`Poor < 2.00`, `Moderate 2.00 - 3.00`, `Good 3.00 - 4.00`, `Excellent >= 4.00`).
   - **Grafik 1 (GAMBAR 2)**: "Satisfactory Level from all Parameters" — Horizontal Bar Chart dengan batas rentang kategori dan tombol Unduh PNG.
   - **Grafik 2 (GAMBAR 3)**: "Trend of Satisfactory Level" — Bar Chart perbandingan tahun ke tahun dengan tombol Unduh PNG.
   - **Grafik 3 (GAMBAR 4)**: "Feedback from Customer" — Pie Chart Positive vs Corrective + Doughnut Chart Corrective Breakdown dengan tombol Unduh PNG.
   - **Tabel Klasifikasi & Override RTL**: Responden, rata-rata skor, saran/keluhan, dropdown klasifikasi, sub-kategori, PIC, dan penautan No. Form RTL (`QMS_CSRTL`).
   - **Catatan Keluhan Khusus**: Seksi paling bawah halaman tahun dalam bentuk accordion yang dapat dilipat (`<details open>`).
2. **Auto-Impor & Klasifikasi Otomatis**:
   - Setelah unggah Excel/CSV, `importSheet` langsung dieksekusi secara otomatis dan me-refresh halaman tahun.
   - Klasifikasi responden dihitung otomatis: rata-rata >= 3.00 dan tanpa butir kritis (<= 2) diklasifikasikan sebagai **Positif**; rata-rata < 3.00 atau ada butir <= 2 diklasifikasikan sebagai **Korektif** dengan sub-kategori default parameter skor terendah.
   - Penanda `status = "Manual"` melindungi hasil override admin agar tidak tertimpa saat impor ulang.

## Daftar File yang Diubah / Dibuat
- `src/main/java/com/badak/laboratory/blims/BlimsQmsCsat.java`:
  - Mengubah rentang `kategori(double skor)` ke GAMBAR 7.
  - Menambahkan method `klasifikasiResponden(int[] vek, List<BlimsMasterItem> params, List<BlimsMasterItem> questions)`.
  - Mengintegrasikan klasifikasi otomatis dan fallback CSVOICE per responden saat `importSheet`.
  - Menyesuaikan tone ambang batas ke 4.00 dan 3.00.
- `src/main/java/com/badak/laboratory/blims/BlimsQmsSurveyController.java`:
  - Menginjeksi `BlimsQmsCsat`.
  - Menjalankan `importSheet` secara otomatis pada `POST /qms/survey/{id}/sheet`.
  - Menyesuaikan `backTo` agar redirect kembali ke `/qms/p/customer-feedback/year/{year}`.
- `src/main/java/com/badak/laboratory/blims/BlimsQmsCsatController.java`:
  - Mengarahkan `back` ke rute detail tahun `/qms/p/customer-feedback/year/{year}`.
  - Memperbarui `saveVoice` untuk menyimpan status `Manual` dan menautkan RTL jika dicentang wajib tindak lanjut.
- `src/main/java/com/badak/laboratory/blims/BlimsQmsFeedbackController.java`:
  - Menambahkan parameter `backYear` pada `save` catatan feedback insidental agar redirect ke halaman tahun yang bersangkutan.
- `src/main/resources/templates/blims/qms-feedback.html`:
  - Mengganti seluruh sistem tab lama dengan 1-page dashboard terpadu: Form & Laporan, Total Nilai, 3 Grafik (Chart.js) + tombol Unduh PNG, Tabel Override Feedback / RTL, dan Accordion Catatan Keluhan Khusus.
- `src/test/java/com/badak/laboratory/blims/BlimsQmsCsatTest.java`:
  - Menambahkan unit test rentang `kategoriMutu` GAMBAR 7 dan pengujian `testKlasifikasiResponden` (skor 3.2 positif, skor 3.2 dengan butir 2 korektif, skor 2.8 korektif).

## Checklist Kriteria Selesai
- [x] Unggah Excel contoh (59 respons) langsung memicu impor dan analisa tanpa klik tambahan ✅
- [x] Rentang kategori GAMBAR 7 (`Poor <2.0`, `Moderate 2.0-3.0`, `Good 3.0-4.0`, `Excellent >=4.0`) ✅
- [x] Tampilan 1-page tanpa tab: Total Nilai, Grafik 1, Grafik 2, Grafik 3 ✅
- [x] Klasifikasi otomatis (Positif vs Korektif) terisi dengan perlindungan override Manual ✅
- [x] Tombol Unduh PNG pada setiap grafik (`chart.toBase64Image()`) ✅
- [x] Seksi Catatan Keluhan Khusus di bagian bawah dapat dilipat ✅
- [ ] Pengujian visual grafik dan interaksi unduh PNG di browser ⏳ *(menunggu uji browser)*

## Hasil Test Otomatis
- `mvn -o test "-Dtest=BlimsQmsCsatTest,BlimsQmsFeedbackControllerTest"`:
  `Tests run: 10, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS`

## Keputusan / Penyimpangan dari Planning
- Sub-kategori korektif mendukung nama parameter bahasa Inggris serta kategori standar (Reporting, Communication, Timely Service, Sampling, Equipment & Tool, Response).
- Modul CAPA terpisah tidak dibangun ulang; penautan tindak lanjut memakai item RTL (`QMS_CSRTL`) dan field `c5` pada `QMS_CSVOICE`.

## Sisa Pekerjaan / Catatan untuk Kode Berikutnya
- Melanjutkan ke paket Metode Standar: **MS-01** (Metode Uji: filter No. Terbit & Status), **MS-02** (Standar Acuan 5 folder), **MS-03** & **MS-04** (Master Parameter Terpadu `QMS_PARAMREG`), dan **MS-05** (Migrasi Standar Eksternal).
