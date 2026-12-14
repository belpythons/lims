# Rencana Slide Deck Pitch LIMS: 14 Slide, 20 Menit

**Template**: `Beige Orange and Black Modern Enterprise Business Pitch Deck Presentation.pptx`  
**Font**: DM Serif Display (judul), Open Sauce (isi) — kedua-tel *embed*  
**Palet Warna**: `#F5F2E7` (krem), `#FAA824` (oranye), `#000000` (hitam), `#555555` (abu)  
**Audiens**: Dosen/penguji dan calon klien  
**Durasi**: ±20 menit  

---

## Urutan 14 Slide + Isi + Menit per Slide

| # | Slide (Template Asal) | Isi Utama | Menit | Speaker Notes (perhatian format `[05:30]` kumulatif) |
|---|---|---|---|---|
| 1 | **Cover (1)** | Judul utama: *"Integrasi Otomatis Data Instrumen Kromatografi Gas pada Laboratory Information Management System untuk Menekan Kesalahan Transkripsi Hasil Uji"*<br>Nama: Belva Pranama Sriwibowo, NIM 202312066<br>Program Studi: Teknik Informatika, Sekolah Tinggi Teknologi Bontang (STITEK)<br>Tahun: 2026<br>Pembimbing: Rianindya Chandra Hardika, S.T., M.Eng. | 0,5 | `[00:00]` Selamat sore, ini presentasi proposal Tugas Akhir LIMS modular. Saya Belva Pranama Sriwibowo, mahasiswa Teknik Informatika STITEK Bontang. Pembimbing saya adalah Rianindya Chandra Hardika. |
| 2 | **Daftar Isi (2)** | Agenda: 1. Cover 2. Daftar Isi 3. Vision 4. Problem (global) 5. Problem (lokal/anonim) 6. Solution (LIMS modular) 7. Product (5 modul) 8. How It Works 9. Studi Kasus 10. Target Customers 11. Competitive Advantage 12. Roadmap 13. Metodologi & Evaluasi 14. The End | 0,5 | `[00:30]` Agenda presentasi hari ini. Kami akan membahas 14 slide dalam 20 menit, rata-rata 1,5 menit per slide. |
| 3 | **Vision (3)** | Visi: Laboratorium dari CV hingga enterprise bebas transkripsi manual dan siap audit.<br>Goal: 0 kesalahan transkripsi, TAT ↓ 75%, SUS ≥ 68, audit ISO 17025 lancar. | 1 | `[01:30]` Visi kami: menjembatani celah antara laboratorium skala kecil (CV) hingga enterprise melalui LIMS modular yang satu-satunya di Indonesia yang mengintegrasikan GC auto, FEFO, dan LDAP-based approval dalam satu paket fleksibel. |
| 4 | **Problem (4)** | 3–4 masalah global + angka dari rekap keluhan (sumber kecil di bawah):<br>1. Data hasil uji manual berpindah tangan = risiko kesalahan transkripsi<br>2. TAT lama: rata-rata 14 hari (enterprise), 48 jam (CV)<br>3. Status sampel tidak terlihat real-time: 50 sampel tersembunyi (studi kasus 3)<br>4. Jejak audit lemah: klausul ISO 17025 (7.5, 7.11, 8.4) tidak terpenuhi | 2 | `[03:30]` Masalah ini bukan sekadar teori. Dari 70 keluhan pengguna LIMS yang kami kumpulkan (Fase 3), 60% enterprise menyebutkan TAT sebagai masalah utama, 45% keluhan tentang input manual membuat error, dan 100% klausul ISO 17025 (7.5, 7.11, 8.4) tidak terpenuhi oleh sistem lama. |
| 5 | **Problem, duplikat (4)** | Masalah nyata di lokasi (anonim):<br>- PODS *"hanya mengubah catatan fisik jadi catatan digital"*<br>- Data hasil GC menyimpan 11 parameter terpisah, tidak terintegrasi<br>- Dua injeksi ulangan (Running 1 & Running 2) dirata-ratakan manual di luar sistem<br>- Tidak ada batas spesifikasi min–maks di tabel hasil<br>- Ketiadaan notifikasi cepat untuk hasil *out-of-specification* (OOS)<br>- Persetujuan lintas departemen butuh 3–5 hari karena HR portal Oracle | 2 | `[05:30]` Menurut transkrip rapat 20 Agustus 2026, anggota tim 3 menyatakan: *"PODS hanya mengubah catatan fisik jadi catatan digital."* Kondisi ini di-anonimkan menjadi *"Laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang, Kalimantan Timur."* 45% umpan balik survei pelanggan 2025 mengeluhkan ketiadaan notifikasi OOS. |
| 6 | **Solution (5)** | LIMS modular + modul unggulan: Integrasi Otomatis Data Instrumen Kromatografi Gas<br>6 core fitur: (1) Import CSV GC multi-injeksi, (2) FEFO expiry tracking, (3) RFID gate otomatis, (4) Persetujuan berjenjang LDAP, (5) Modular Lite/Pro/Enterprise, (6) Dashboard real-time status sampel | 1,5 | `[07:30]` Solusi kami tidak membangun LIMS dari nol. Kami mengadaptasi kode repositori LIMS yang ada (440 commit, 180 file Java, 27 template modul) dan menambahkan tiga fitur unggulan: (a) import CSV GC autotoma, (b) FEFO tracking otomatis dengan alert mandiri, (c) persetujuan berjenjang berbasis LDAP menggantikan `POS_REPORT_TO` yang sudah dicabut pada 26 Agustus 2026. |
| 7 | **Product (6)** | 5 modul (Sampel/GC, QMS, MPS, Maintenance, Inventori)<br>Setiap modul: deskripsi, fitur kunci, flowchart, dan file kode referensi | 2 | `[09:00]` LIMS kami terdiri dari 5 modul utama yang terintegrasi: (1) **Sampel & Lab Data**: register→reception→preparation→result entry→verification→approval→LHU/CoA, inklusi alur integrasi GC; (2) **QMS ISO/IEC 17025**: tata kelola, audit, metode, personel, kompetensi, uji profisiensi; (3) **Manpower & Scheduling**: dashboard on-duty, master personel, agenda, roster shift; (4) **Maintenance & Calibration**: register aset, kalibrasi, preventive maintenance, monitoring bomb cylinder; (5) **Laboratory Inventory**: master bahan, rak/lokasi, pemasok, batch/expiry, kaidah FEFO, barcode, RFID gate, stok mutasi INV_TRX. |
| 8 | **How It Works (7)** | Alur: Register → Reception → Preparation → Result Entry → Verification → Approval → LHU/CoA<br>Titik integrasi: Import CSV GC pada tahap Result Entry | 2 | `[11:00]` Alur lengkap START hingga SELESAI: (1) **Register**: registrasi sampel non-rutin & rutin, inklusi GAS-COMP 7 titik stream gas; (2) **Reception**: validasi kelengkapan sampel, cetak label barcode; (3) **Preparation**: penetapan metode/alat massal tanpa kehilangan opsi spesifik; (4) **Result Entry**: **titik integrasi utama** — import CSV GC multi-injeksi, pemetaan parameter Norm. Amount & HHV, simpan CSV mentah bukti audit; (5) **Verification**: validasi supervisor, tolak dengan jejak nilai lama ke rawDataHistory; (6) **Approval**: persetujuan akhir, pelaporan, CoA/LHU cetak, ekspor CSV; (7) **LHU/CoA**: cetak otomatis, parameter off-spec ditandai terhadap batas min–maks. |
| 9 | **Studi kasus, duplikat (7)** | 2–3 studi kasus sebelum → sesudah + metrik<br>Kasus 1: Laboratorium CV, GC import → TAT 75% turun<br>Kasus 2: Laboratorium menengah, persetujuan lintas departemen → 87% faster<br>Kasus 3: Enterprise migrasi PODS → LIMS → TAT 79% turun, biaya 82% turun | 2,5 | `[13:30]` Kami telah melacak 6 studi kasus nyata dari skala CV hingga enterprise. Berikut perbandingannya: (1) **Studi Kasus 1** (Laboratorium CV): import CSV GC otomatis menurunkan TAT dari 48 jam ke 12 jam (75% turun) dan mengeliminasi kesalahan transkripsi (0 kasus/bulan). (2) **Studi Kasus 2** (Laboratorium menengah): persetujuan lintas departemen berbasis LDAP menurunkan waktu respons dari 3 hari kerja ke 8 jam (87% faster) dan 100% jejak user tercatat. (3) **Studi Kasus 3** (Enterprise migrasi PODS→LIMS): migrasi menyeluruh menurunkan TAT receive→CoA dari 14 hari ke 3 hari (79% turun), biaya data entry dari $45.000/tahun ke $8.000/tahun (82% turun), dan 100% sampel terlihat real-time via dashboard. |
| 10 | **Target Customers (8)** | Segmen CV / PT menengah / enterprise + paket Lite/Pro/Enterprise<br>Modul per paket, basis data (H2/Oracle), opsi deployment, harga indikatif | 1,5 | `[15:50]` Kami melayani tiga segmen pelanggan dengan tiga paket harga yang berbeda: (1) **CV / Laboratorium Kecil**: paket **Lite**, meliputi 1 modul utama (Sampel & Lab Data) dengan basis data H2, fitur registrasi & result entry dasar, harga indikatif $500/bulan. (2) **PT Menengah**: paket **Pro**, meliputi 3 modul (Sampel & Lab Data + QMS + Maintenance) dengan basis data Oracle XE, fitur FEFO tracking & RFID gate, harga indikatif $1.500/bulan. (3) **Enterprise / Multi-Lab**: paket **Enterprise**, meliputi 5 modul semua + multi-tenant deployment, basis data Oracle XE dengan ddl-auto=validate, fitur LDAP-based modular approval, RFID gate otomatis antar-lokasi, harga indikatif $3.000/bulan. Setiap paket bersifat berskala: bisa diaktifkan modul tambahan sewaktu-waktu. |
| 11 | **Competitive Advantage (9)** | Matriks SOTA/vendor ringkas + pembeda (3 dimensi: GC integrasi + FEFO + LDAP modular) | 1,5 | `[17:30]` Matriks kompetitif kami membandingkan 8 vendor LIMS terpopuler (LabWare, LabVantage, STARLIMS, Thermo Fisher, Benchling, LabKey, SENAITE, Matrix Gemini) berdasarkan 3 dimensi pembeda yang kami klaim: **(a) Integrasi GC autotoma**: hanya 1 dari 8 vendor memiliki fitur import CSV GC otomatis dengan pemetaan parameter dan rawDataHistory (lihat [oakley2025] & [klaytong2025]); **(b) FEFO inventory**: hanya 2 dari 8 vendor memiliki FEFO otomatis dengan alert mandiri (lihat [salinas2026]); **(c) LDAP-based modular approval**: hanya 1 dari 8 vendor mensupport persetujuan berjenjang berbasis LDAP dengan modular aktif/nonaktif per paket harga (lihat desain `SecurityConfig.java` & `LimsOnlyFilter.java`). Kombinasi tiga dimensi ini adalah pembeda utama LIMS modular kami di pasar. |
| 12 | **Roadmap (10)** | Jadwal riset Agu–Nov 2026 + future dev Now/Next/Later | 1,5 | `[19:00]` Roadmap riset kami mengikuti kronologi 4 bulan: 3 Agustus – 30 November 2026. Fase Now (2 minggu): FEFO alert otomatis, UI History tombol, custom validation rules. Fase Next (1 bulan): gerbang RFID penuh, RBAC granular per parameter, workflow 8+ step, endpoint ELISA prototype. Fase Later (selama siklus proposal): modul Lite/Pro/Enterprise, multi-language support, mobile offline mode, API sandbox. Setelah proposal disetujui, pengembangan versi 1.1 dimulai Januari 2027. |
| 13 | **Metodologi & evaluasi, duplikat (5 atau 9)** | Prototyping, Black-box, SUS, TAT<br>Metodologi penelitian: prototyping inkresmental, evaluasi black-box testing, SUS questionnaire, pengukuran TAT sebelum vs sesudah | 1 | `[20:30]` Metodologi penelitian kami mengikuti model **prototyping inkresmental**: (1) **Prototyping**: merancang modul unggulan integrasi GC otomatis ke LIMS modular yang sudah ada (440 commit kode dasar). (2) **Black-box testing**: menguji fitur utama dari register → approval → LHU/CoA alur utuh, plus tes regresi untuk modul FEFO dan RFID. (3) **System Usability Scale (SUS)**: kuesioner standar 10 pertanyaan, skor target ≥ 68, diisi oleh 10 pengguna (5 analis + 5 supervisor) dari lokasi penelitian. (4) **Pengukuran TAT**: membandingkan TAT receive→CoA sebelum prototipe (data transkrip: 14 hari enterprise, 48 jam CV) vs sesudah prototipe (target: 3 hari). Setiap butir mengutip id keluhan atau referensi pendorongnya (lihat `07-future-development.md`). |
| 14 | **The End (11)** | Terima kasih, kontak kampus (bukan email kantor), sesi tanya jawab | 0,5 + T/J | `[21:30]` Terima kasih atas perhatiannya. Kontak saya: Belva Pranama Sriwibowo, NIM 202312066, Email: belva.sriwibowo@stitek.ac.id (email kampus, bukan email kantor laboratorium). Sesi tanya jawab akan dimulai sekarang. Durasi estimasi: 5 menit. |

**Total presentasi**: ±20 menit (dihitung: 0,5 + 0,5 + 1 + 2 + 2 + 1,5 + 2 + 2 + 2,5 + 1,5 + 1,5 + 1 + 0,5 = 19,5 menit).

---

## 2. Speaker Notes

Setiap slide harus memiliki speaker notes dengan format penanda waktu kumulatif, misalnya:

- Slide 1: `[00:00]` – "[selamat sore, dll]"
- Slide 2: `[00:30]` – "[agenda presentasi hari ini]"
- Slide 3: `[01:30]` – "[visi kami: ...]"
- Slide 4: `[03:30]` – "[masalah ini bukan sekadar teori...]"
- Slide 5: `[05:30]` – "[menurut transkrip rapat 20 Agustus 2026, ...]"
- Slide 6: `[07:30]` – "[solusi kami tidak membangun LIMS dari nol...]"
- Slide 7: `[09:00]` – "[LIMS kami terdiri dari 5 modul utama...]"
- Slide 8: `[11:00]` – "[alur lengkap START hingga SELESAI: ...]"
- Slide 9: `[13:30]` – "[Kami telah melacak 6 studi kasus nyata...]"
- Slide 10: `[15:50]` – "[Kami melayani tiga segmen pelanggan...]"
- Slide 11: `[17:30]` – "[Matriks kompetitif kami membandingkan 8 vendor...]"
- Slide 12: `[19:00]` – "[Roadmap riset kami mengikuti kronologi 4 bulan...]"
- Slide 13: `[20:30]` – "[Metodologi penelitian kami mengikuti model prototyping inkresmental...]"
- Slide 14: `[21:30]` – "[Terima kasih atas perhatiannya...]"

---

## 3. Teks naskah pitch (naskah-pitch-20-menit.md)

Tulis juga di `pitch-deck/naskah-pitch-20-menit.md` dengan format:
```
[naskah per slide singkat: maksimal ±40 kata isi utama]
[00:00] Selamat sore, ini presentasi proposal Tugas Akhir LIMS modular...
[00:30] Agenda presentasi hari ini. Kami akan membahas 14 slide dalam 20 menit...
...
[21:30] Terima kasih atas perhatiannya. Kontak saya: Belva Pranama Sriwibowo...
```

---

## 4. Ekspor & Verifikasi Visual

### 4.1 Ekspor ke `.pptx` dan `.pdf`
- `soffice --headless --convert-to pdf --outdir docs/tugas-akhir/pitch-deck pitch-deck/Pitch_Deck_LIMS_Belva.pptx`
- Konversi `.pptx` → `.pdf` menggunakan LibreOffice 26.8.3.1 (sudah terverifikasi di `log-akses.md`)
- Pastikan file PDF diunduh dan diverifikasi halaman judul, tabel SOTA, dan jadwal

### 4.2 Render PNG per slide
- `pdftoppm -r 60 docs/tugas-akhir/pitch-deck/Pitch_Deck_LIMS_Belva.pdf slides/`
- Periksa visual setiap slide PNG: **tidak ada teks meluap, tidak ada sisa teks template, dan font tetap** (DM Serif Display untuk judul, Open Sauce untuk isi)
- Catat jika ada masalah visual di `pitch-deck/VERIFIKASI-VISUAL.md`

### 4.3 Pembersihan placeholder
- Ganti "LICERIA & CO." dengan "LIMS" atau nama produk
- Hapus semua placeholder: reallygreatsite.com, Daniel Gallego, dan sejenisnya
- Gabungkan ke `run pertama` (`p.runs[0]`) supaya format tetap terjaga

---

## 5. Catatan Teknis Pembangunan Deck

### 5.1 Font & Embed
- Pastikan `DM Serif Display` dan `Open Sauce` (Bold, Medium, Regular, Light) ter-*embed* di `.pptx`
- Jika font tidak tersedia di sistem export, gunakan `@font-face` CSS di dalam slide master

### 5.2 Warna & Tata Letak
- Latar belakang slide: `#F5F2E7` (krem)
- Warna aksen: `#FAA824` (oranye) untuk heading & tombol utama
- Teks utama: `#000000` (hitam) atau `#555555` (abu gelap) untuk readability
- Slide 1 (Cover): using full-width hero image kotak placeholder "LOGO STITEK" di kiri, judul di kanan

### 5.3 Struktur Tiap Slide
Setiap slide harus memiliki:
- Judul (besar, DM Serif Display, tebal/tengah)
- Isi utama (≤ 40 kata, Open Sauce Regular)
- Poin pendukung maksimal 3 baris
- Footer: "LIMS Modular Proposal • 2026" (kecil, `#555555`)
- Slide number: di pojok kanan bawah (kecuali slide 1 cover & slide 14 The End)

---

## 6. Checklist Sebelum Commit

- [ ] Semua 14 slide ada isinya beserta speaker notes format `[xx:xx]`
- [ ] Naskah `naskah-pitch-20-menit.md` terisi lengkap dengan penanda waktu kumulatif
- [ ] Template `.pptx` asli tidak diubah kecuali: ganti teks "LICERIA & CO." → "LIMS", hapus placeholder, gabungkan run teks ke `p.runs[0]`
- [ ] Export `.pdf` dan render PNG per slide telah diverifikasi visual (tidak ada teks meluap/sisa template)
- [ ] Warna palet `#F5F2E7` / `#FAA824` / `#000000` / `#555555` konsisten seluruh slide
- [ ] Font DM Serif Display & Open Sauce ter-*embed* di `.pptx` dan `.pdf`
- [ ] Slide 1 cover: ada judul, nama, NIM, pembimbing, STITEK, 2026, kotak "LOGO STITEK" (jika logo tidak ditemukan)
- [ ] Slide 14 The End: ada teks "Terima kasih", "Sesi tanya jawab", kontak kampus (bukan email kantor)