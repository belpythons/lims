# QA-06 — Customer Related: 1 halaman — unggah, 3 grafik langsung, Total Nilai

**Sheet:** NO 29 butir 3–5 · **URL:** halaman tahun hasil QA-05 · **Bergantung:** QA-05 disarankan dulu

## Permintaan (ringkas)
3. Dari GAMBAR 1 yang benar hanya bagian bergaris hijau (kartu **Form** kiri: link G-Form + unggah Excel;
   kartu **Laporan** kanan). Alurnya:
   - a. Data mentah customer = **1 link G-Form + 1 Excel**.
   - b. Setelah unggah Excel/G-Form dan klik OK, **di bawahnya langsung tampil analisa** seperti GAMBAR 2, 3, 4
     (ketiga grafik ini dipakai di laporan). Contoh laporan: <https://drive.google.com/file/d/1wxulqAqjGxZ76o_WCyikfjegLr5RZHSx/view>
   - c. Contoh G-Form: <https://docs.google.com/forms/d/e/1FAIpQLSdMyzoPLAXlom-4cKJmTU2xTe3LhvGnwudouSVq4z-vVGc3SA/viewform>
   - d. Spreadsheet hasil: <https://docs.google.com/spreadsheets/d/1ZIV17DYpAxeORKJZfz8fV8ChPAjVFtlt0cqBeTtqh0Q/edit>
   - e. Hanya **7 item utama**: Complain & Unconformity s.d. Validity & Accuracy of Results.
4. Jadikan **1 page**: 3 grafik langsung di bawah area unggah. **Tab-tab (GAMBAR 5) dihapus**, tombol
   "Detail & Visualisasi" juga (dilingkari di GAMBAR 5). Detail analitik tidak perlu.
5. Tambah **Total Nilai** seperti GAMBAR 6 (kartu: `4.46 / 5 · Rata-rata (N responden)` dan `Excellent · Kategori`)
   dengan rentang GAMBAR 7.

## Referensi gambar
- **GAMBAR 2 — "Satisfactory Level from all Parameters"**: bar horizontal per parameter (7 baris), sumbu 1.00–5.00
  dengan pita kategori Poor/Moderate/Good/Excellent, label nilai di ujung bar (mis. 4.45, 4.54 …).
- **GAMBAR 3 — "Trend of Satisfactory Level" (Customer Satisfaction Level 2021–2025)**: bar berkelompok per tahun,
  satu warna per parameter.
- **GAMBAR 4 — "Feedback from Customer"**: pie Positive vs Corrective (mis. 55% / 45%) + pie rincian kategori
  korektif (Reporting, Communication, Timely Service, Sampling, Equipment & Tool, Response).
- **GAMBAR 6** kartu Total Nilai; **GAMBAR 7** rentang: **Poor 1.00–2.00 · Moderate 2.00–3.00 · Good 3.00–4.00 ·
  Excellent 4.00–5.00**.

## Struktur data sumber (spreadsheet hasil, 59 respons)
Kolom: 0 Timestamp · 1 Nama Perusahaan · 2 Name/Badge · 3 Department/Section · 4 Visi-Misi (Ya/Tidak) ·
5 Frekuensi · 6 Jenis layanan · **7–29 butir Likert** dengan header `Nama Item (English) [pernyataan]` ·
30 "Apa yang perlu diperbaiki" · 31 "Saran".
7 item (nama English di dalam kurung pada header):
1. Impartiality and Confidentiality (kolom 7–10)
2. Validity & Accuracy of Results (11–13)
3. Service Conformity (14–16)
4. Complain & Unconformity (17–19)
5. Personnel Competence & Attitude (20–23)
6. Equipment Reliability (24–26)
7. Communication & Responsive (27–29)
Jawaban: Sangat Setuju/Setuju/… dan Sangat Sesuai/Sesuai/… (skala 1–5).

## Kondisi sekarang (yang dipakai ulang)
- Unggah Excel `POST /qms/survey/{id}/sheet` (`BlimsQmsSurveyController` :238), link G-Form `/form-link` :218,
  laporan `/report` :292. Parser POI `readSpreadsheet` :351-391 (catatan: `cell()` :414 mengembalikan teks formula).
- Impor jawaban `csat.importSheet` (`BlimsQmsCsat.java` :605-877) — **terpisah** dari unggah (tombol "Impor Jawaban").
  Kolom Likert dikenali dari `" ["` di header; modul hasil: `QMS_CSPARAM`, `QMS_CSQ`, `QMS_CSRESP` (c7 = vektor
  jawaban), `QMS_CSVOICE` (c1 Positif/Korektif, c2 sub-kategori).
- Skor: `skorParameter` :930, `keseluruhan` :967. **Kategori sekarang** `kategori` :76 = Excellent ≥4.20,
  Good ≥3.40, Fair ≥2.60, Poor — **tidak sesuai GAMBAR 7**.
- Tren lintas tahun :356-410 (+ entri manual `/qms/csat/trend` untuk tahun lama). Chart.js lokal
  `static/js/chart.umd.js` sudah dipakai di `qms-feedback.html:308-379`.
- Tampilan sekarang: 4 tab (`qms-feedback.html:63-72`, fragment `qms-csat-tabs.html`).

## Langkah
1. Halaman tahun (1 page), urutan:
   1. Kartu **Form** (link G-Form + unggah Excel) dan kartu **Laporan** — seperti area hijau GAMBAR 1.
   2. **Total Nilai** (GAMBAR 6): rata-rata keseluruhan `x.xx / 5`, jumlah responden, kategori.
   3. **Grafik 1** (GAMBAR 2) bar horizontal 7 parameter + pita kategori.
   4. **Grafik 2** (GAMBAR 3) tren per tahun (semua survey sampai tahun ini + data tren manual).
   5. **Grafik 3** (GAMBAR 4) pie Positive vs Corrective + pie sub-kategori korektif.
2. Setelah unggah Excel berhasil, **langsung jalankan impor** (panggil `csat.importSheet` di akhir handler
   `/sheet`), lalu redirect ke halaman tahun — pengguna tidak perlu tombol terpisah.
3. Ubah `kategori()` ke rentang GAMBAR 7: `>=4.0 Excellent`, `>=3.0 Good`, `>=2.0 Moderate`, selain itu Poor.
   Cek semua pemanggil (dashboard `indeksTerkini`, tone 4.2/3.4) dan samakan ambangnya.
4. Batasi parameter ke **7 item** di atas; kolom non-Likert (0–6, 30–31) bukan parameter.
5. **Klasifikasi Positif/Korektif — keputusan 24 Sep 2026: otomatis dari skor, admin boleh override.**
   - Per responden (`QMS_CSRESP` Included), dari rata-rata 7 parameter (skala 1–5, `num1`):
     - rata-rata **≥ 3.0** (Good/Excellent) **dan** tidak ada butir kritis → **Positif**;
     - rata-rata **< 3.0** (Poor/Moderate) **atau** ada butir bernilai **≤ 2** (definisi "item kritis bernilai
       rendah" — konstanta di satu tempat) → **Perlu Tindakan Korektif**.
   - Simpan hasil di `QMS_CSVOICE.c1` untuk responden tsb (buat CSVOICE bila responden tidak menulis saran), dengan
     penanda sumber: `status`/field kecil "Auto" vs "Manual". Import ulang **tidak menimpa** klasifikasi yang sudah
     di-override admin (import sekarang sudah menyimpan snapshot review — pakai mekanisme yang sama).
   - Sub-kategori korektif (pie kanan GAMBAR 4): default = **parameter dengan skor terendah** responden tsb
     (nama English); admin boleh mengganti ke kategori lain (Reporting, Communication, Timely Service, Sampling,
     Equipment & Tool, Response …).
   - **Override admin**: tabel ringkas di bawah Grafik 3 (hanya admin): responden, rata-rata, saran/keluhan (kolom
     30–31), klasifikasi (dropdown), sub-kategori, centang **"Wajib tindak lanjut"** + isian **No. Form Tindak
     Lanjut**. Catatan: modul CAPA terpisah sudah dihapus (lihat `docs/PLANNING-PERBAIKAN-MODUL-QMS-2026.md` §2.1),
     jadi tindak lanjut memakai item RTL yang sudah ada (`QMS_CSRTL`: name, c1 PIC, c2 target, c3 realisasi) —
     centang wajib tindak lanjut membuat/menautkan satu RTL; No. Form disimpan di field kosong RTL (cek c4..c6).
     **Jangan membangun ulang modul CAPA.**
5a. **Catatan Keluhan Khusus** (keputusan QA-05): seksi paling bawah halaman tahun (bukan tab — NO 29 butir 4
    melarang tab), bisa dilipat. Isi = `QMS_FEEDBACK` dengan tahun `c1` = tahun halaman; tombol "Catat Keluhan"
    memakai modal & route yang sudah ada (`BlimsQmsFeedbackController` save :193, status :237, response :250).
6. Hapus tab dan tombol "Detail & Visualisasi" dari alur utama. Route lama `/qms/survey/{id}` boleh tetap ada
   (tidak ditautkan) agar bookmark tidak mati.
7. Tambah tombol **Unduh PNG** per grafik (`chart.toBase64Image()`) karena grafik dipakai di laporan.
8. Gaya grafik mengikuti gambar: warna konsisten per parameter di Grafik 2, label nilai 2 desimal.

## Kriteria selesai
- Unggah Excel contoh (59 respons) → tanpa klik lain, 3 grafik + Total Nilai tampil di halaman yang sama.
- Kategori sesuai GAMBAR 7; 7 parameter saja.
- Tidak ada tab. Klasifikasi otomatis terisi setelah unggah; admin bisa override; Catatan Keluhan Khusus di bawah.

## Uji
- Test unit `kategori(4.0)=Excellent, (3.99)=Good, (2.0)=Moderate, (1.99)=Poor`.
- Test klasifikasi: rata-rata 3.2 tanpa butir ≤2 → Positif; 3.2 dengan satu butir 2 → Korektif; 2.9 → Korektif;
  override Manual tidak berubah setelah import ulang.
- Test import dengan CSV kecil 3 responden → skor per parameter benar.
- Browser: unggah spreadsheet hasil (export xlsx) → cocokkan rata-rata dengan perhitungan manual.
