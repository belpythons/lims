# Laporan Eksekusi Akhir — Riset LIMS Modular, Proposal Tugas Akhir, dan *Pitch Deck*

Dokumen ini merupakan laporan pertanggungjawaban pelaksanaan seluruh fase penelitian ulang berbasis repositori, penyusunan Proposal Tugas Akhir (format STITEK Bontang 2026), dan pembuatan *Pitch Deck* 14 *slide* beserta naskah presentasi 20 menit. Seluruh angka di bawah diverifikasi langsung terhadap keluaran aktual di direktori `docs/tugas-akhir/`.

- **Mahasiswa**: Belva Pranama Sriwibowo (NIM `202312066`)
- **Program Studi**: Teknik Informatika, Sekolah Tinggi Teknologi Bontang (STITEK)
- **Pembimbing**: Rianindya Chandra Hardika, S.T., M.Eng. (NUPTK `6861772673130322`)
- **Lokasi Penelitian (Anonim)**: Laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang, Kalimantan Timur
- **Periode Jadwal Penelitian**: 3 Agustus – 30 November 2026

---

## 1. Ringkasan Eksekusi & Daftar Berkas Hasil (Fase 0–9)

| Fase | Ruang Lingkup Pekerjaan | Berkas Hasil Utama (`docs/tugas-akhir/`) | Status |
|---|---|---|---|
| **Fase 0** | Sinkronisasi *branch* kerja Git, pemeriksaan berkas acuan, uji paket Python & perkakas CLI (`soffice.exe`, `draw.io.exe`, `pdftoppm`), serta uji konektivitas API & situs | `riset/log-akses.md` | Selesai |
| **Fase 1** | Pemahaman konteks, perumusan hipotesis & kandidat judul, audit kode sumber 5 modul aktif + 2 terkunci, pemetaan `docs/ROADMAP.md`, dan hitung ulang metrik proyek | `PEMAHAMAN.md`, `riset/01-peta-fitur-aplikasi.md` | Selesai |
| **Fase 2** | Penjaringan pustaka ke API terbuka (Crossref, OpenAlex, DOAJ), resolusi DOI/URL, unduh PDF *open-access* legal (`pdf/`), arsip abstrak *verbatim* non-OA (`metadata-only/`), ekspor `.bib`/`.ris`/`.csv`, & catatan literatur | `referensi/CATATAN_SETUP_PUSTAKA.md`, `referensi/cari_pustaka.py`, `referensi/verifikasi_pustaka.py`, `referensi/mentah/*.json` (60 berkas), `referensi/terverifikasi.json`, `referensi/referensi.bib`, `referensi/referensi.ris`, `referensi/index.csv`, `referensi/RINGKASAN_RELEVANSI.md`, `referensi/README.md`, `referensi/pdf/*.pdf` (27 berkas), `referensi/metadata-only/*.json` (19 berkas), `riset/02-tinjauan-literatur-catatan.md` | Selesai |
| **Fase 3–4** | Pengumpulan keluhan pengguna LIMS *verbatim* (internal teranonimkan + publik `200 OK`), tabulasi silang & grafik kategori, analisis pasar global/Indonesia, perbandingan 14 vendor, & rancangan paket *Lite/Pro/Enterprise* | `riset/03-keluhan-pengguna.csv`, `riset/03-keluhan-pengguna-rekap.md`, `riset/03-keluhan-kategori.png`, `riset/04-pasar-vendor-segmentasi.md` | Selesai |
| **Fase 5–7** | Matriks keterlacakan 26 kebutuhan (`N01`–`N26`), *gap analysis*, pemeringkatan 3 kandidat judul, rumusan masalah & 4 pertanyaan penelitian, 7 studi kasus operasional, peta jalan *Now/Next/Later*, & ringkasan eksekutif | `riset/05-matriks-keterlacakan.md`, `riset/06-studi-kasus.md`, `riset/07-future-development.md`, `riset/08-ringkasan-eksekutif.md` | Selesai |
| **Fase 8a** | Penyusunan *gate* kerangka proposal, ekstraksi *read-only* `logo-stitek.png` dari `laporan.zip`, pembuatan 4 diagram `.drawio` & ekspor `.png` via draw.io CLI beserta inspeksi visual | `proposal/KERANGKA_PROPOSAL.md`, `proposal/gambar/logo-stitek.png`, `proposal/gambar/alur-sebelum-sesudah.{drawio,png}`, `proposal/gambar/alur-gc-approval.{drawio,png}`, `proposal/gambar/arsitektur-lims.{drawio,png}`, `proposal/gambar/kerangka-pemikiran.{drawio,png}` | Selesai |
| **Fase 8b** | Penulisan 7 berkas naskah *markdown* (`00`–`06`), pembangunan `.docx` via `build_proposal.py`, uji kepatuhan + *negative test* via `cek_kepatuhan_proposal.py`, ekspor PDF via LibreOffice, & verifikasi visual PNG | `proposal/naskah/00-judul.md` s.d. `06-jadwal.md`, `proposal/build_proposal.py`, `proposal/cek_kepatuhan_proposal.py`, `proposal/CEK_KEPATUHAN_PROPOSAL.md`, `proposal/Proposal_TA_Belva_202312066.docx`, `proposal/Proposal_TA_Belva_202312066.pdf` | Selesai |
| **Fase 9** | Perencanaan 14 *slide* (20 menit), pembangunan `.pptx` berbasis salinan templat asli via `build_deck.py`, naskah lisan berpenanda waktu `[MM:SS]`, ekspor PDF via LibreOffice, & inspeksi visual seluruh 14 *slide* PNG | `pitch-deck/RENCANA-DECK.md`, `pitch-deck/build_deck.py`, `pitch-deck/naskah-pitch-20-menit.md`, `pitch-deck/Pitch_Deck_LIMS_Belva.pptx`, `pitch-deck/Pitch_Deck_LIMS_Belva.pdf` | Selesai |
| **Fase 10** | Dokumentasi peta direktori & panduan regenerasi, penyusunan laporan eksekusi akhir, verifikasi `.gitignore`, serta audit akhir daftar hitam anonimisasi & integritas kode | `README.md`, `LAPORAN-EKSEKUSI.md` | Selesai |

---

## 2. Statistik Akhir Terverifikasi

### 2.1 Metrik Repositori & Kode Sumber Aplikasi (`src/`, `sql/`)
- **Kode Java Utama (`src/main/java`)**: **180** berkas `.java`, **57.892** baris total (**52.836** baris non-kosong via `Measure-Object -Line`), terdistribusi pada `root` (`1`), `config` (`13`), `controller` (`3`), `lims` (`120`), `model` (`17`), `repository` (`16`), `service` (`6`), dan `service/ai` (`4`).
- **Kode Uji Otomatis (`src/test/java`)**: **67** berkas `.java`, **10.330** baris total (**9.163** baris non-kosong) pada profil H2 *in-memory*.
- ***Template* Thymeleaf (`src/main/resources/templates`)**: **174** berkas `.html`, **44.707** baris total (**42.610** baris non-kosong).
- **Aset Statis Luring (`src/main/resources/static`)**: **41** berkas (CSS, JS, ikon, dan gambar terbundel lokal).
- **Skrip Basis Data (`sql/`)**: **9** berkas `.sql`; `sql/03_lims_oracle.sql` memuat **57** `CREATE TABLE` dan **44** `CREATE SEQUENCE`.
- **Riwayat *Commit* Aplikasi**: **440** *commit* fungsional hingga `01468ec` (rentang 29 Juli – 14 Desember 2026), dengan **0 perubahan** pada `src/`, `sql/`, `pom.xml`, `docs/laporan/`, `acuan-kp/`, maupun `PROMPT-EKSEKUSI.md`.
- **Cakupan Modul**: **5 modul aktif** (*Sample & Lab Data*, *QMS ISO/IEC 17025:2017*, *Manpower & Scheduling*, *Maintenance & Calibration* termasuk 193 *bomb cylinder*, dan *Laboratory Inventory* FEFO/RFID/AI) + **2 modul terkunci** via `LimsModulKosongFilter` (`/env/*` 4 *template* dan `/library/*` 5 *template*).

### 2.2 Statistik Pustaka Ilmiah (`referensi/`)
- **Total referensi terverifikasi**: **46** entri (rentang tahun terbit **2017–2026**, memenuhi target 35–50).
- **Komposisi artikel jurnal & prosiding**: **42 / 46 (91,3%)**, melampaui syarat minimal 60%.
- **Jurnal nasional terakreditasi Sinta**: **13** entri (`Sinta 2` hingga `Sinta 5`), melampaui syarat minimal 8.
- **Standar & pedoman resmi**: **4** entri (**8,7%**: SNI ISO/IEC 17025:2017, NIST Handbook 150, FDA Data Integrity 2018, MHRA GxP Data Integrity 2018).
- **PDF *open-access* legal di `referensi/pdf/`**: **27** berkas PDF (valid *header* `%PDF-`, total `34.882.925` byte / `~33,27 MiB`, ukuran terbesar `6.449.205` byte / `~6,15 MiB`).
- **Arsip metadata + abstrak *verbatim* di `referensi/metadata-only/`**: **19** berkas JSON (total `57.308` byte).
- **Kegagalan resolusi DOI/URL**: **0 gagal** (43 DOI diresolusi via `doi.org` CSL-JSON, 3 standar/pedoman non-DOI lulus HTTP `200 OK`).
- **Berkas dikecualikan (> 95 MB)**: **0 berkas** (berkas terbesar di seluruh `docs/tugas-akhir/` adalah `pitch-deck/Pitch_Deck_LIMS_Belva.pptx` sebesar `18.767.133` byte / `~17,90 MiB`).
- **Paritas kunci sitasi**: **46 / 46 (100%)** sinkron antar `terverifikasi.json`, `RINGKASAN_RELEVANSI.md`, `index.csv`, `referensi.bib`, `referensi.ris`, `riset/02-tinjauan-literatur-catatan.md`, dan daftar pustaka Proposal TA.

### 2.3 Statistik Riset Pengguna, Pasar, Keterlacakan, & Studi Kasus (`riset/`)
- **Korpus Keluhan Pengguna (`03-keluhan-pengguna.csv`)**: **68** kutipan *verbatim* (target ≥ 60):
  - **22** entri internal teranonimkan (**32,4%**: 12 dari 59 responden Survei Kepuasan Pelanggan Lab 2025, 6 dari transkrip rapat 20 Agu 2026, 4 dari log alur gas GC/status implementasi).
  - **46** entri publik (**67,6%**) yang dikumpulkan dari **28 URL publik unik berstatus `HTTP 200 OK`**.
  - **Sentimen**: `35` negatif (**51,5%**), `32` campuran (**47,1%**), `1` positif-kritis (**1,5%**).
  - **5 Kategori Teratas (39/68 = 57,4%)**: *UI/UX rumit* (`10` / **14,7%**), *kinerja/lambat* (`8` / **11,8%**), *biaya/lisensi* (`7` / **10,3%**; **60%** keluhan skala kecil), *integrasi instrumen* (`7` / **10,3%**), dan *kepatuhan/audit trail* (`7` / **10,3%**).
  - **Survei Kepuasan Pelanggan Lab 2025**: **59** responden dari 7 kelompok pemangku kepentingan; skor rata-rata **4,51 / 5,00**; **55%** umpan balik positif *vs* **45%** korektif (**Pelaporan 18%**, **Komunikasi 14%**, Peralatan 5%, SDM 3%, *Sampling* 3%, Prioritas 2%).
- **Matriks Keterlacakan (`05-matriks-keterlacakan.md`)**: **26** kebutuhan sistem (`N01`–`N26`):
  - **`Tercover`**: **14** butir (**53,8%** — `N01`–`N14`).
  - **`Parsial`**: **6** butir (**23,1%** — `N15`–`N20`).
  - **`Belum`**: **6** butir (**23,1%** — `N21`–`N26`).
  - Secara kumulatif **76,9%** (`20/26`) kebutuhan telah terwujud sebagian atau penuh di kode aktual.
- **Studi Kasus (`06-studi-kasus.md`)**: **7** studi kasus terperinci (5 kasus internal teranonimkan + 2 kasus publik skala kecil/CV dan skala menengah/PT), seluruhnya mencakup 8 komponen analisis baku.
- **Penelitian Terdahulu & SOTA (`04-sota.md`)**: **14** studi kunci (2017–2026), tabel perbandingan terstruktur, matriks fitur (`✓`/`✗`/`Parsial`), dan pernyataan kebaruan (*novelty statement*).

### 2.4 Statistik Proposal TA (`proposal/`) & *Pitch Deck* (`pitch-deck/`)
- **Proposal Tugas Akhir**:
  - `Proposal_TA_Belva_202312066.docx` (`3.473.073` byte) dan `Proposal_TA_Belva_202312066.pdf` (**40 halaman**, `2.158.968` byte; 9 *section* Word: Sampul Lampiran-1 berbingkai tanpa nomor halaman + 7 bagian isi + Daftar Pustaka IEEE).
  - **Pemeriksaan Kepatuhan (`CEK_KEPATUHAN_PROPOSAL.md`)**: **20 dari 20 pemeriksaan otomatis PASS** (A4, margin 4-4-3-3 cm, TNR 12 pt, spasi 2,0 isi & 1,0 tabel/caption/pustaka, indent 1,0 cm, penomoran halaman STITEK, 3 judul ≤ 20 kata, 14 studi SOTA, jadwal Agt–Nov 2026 dengan 32 sel arsir abu, 46 pustaka IEEE 91,3% jurnal/prosiding & 13 Sinta, kecocokan dua arah 46/46, 0 sisa penanda/karakter `*` mentah, 2 penanda `[BUTUH INPUT: ...]` tersorot kuning, dan 0 temuan daftar hitam anonimisasi).
  - **Validasi *Negative Test***: skrip `cek_kepatuhan_proposal.py` telah diuji dengan penyisipan pelanggaran sementara sebelum verifikasi bersih dan berhasil mendeteksi kegagalan sesuai rancangan.
  - **Inspeksi Visual**: halaman sampul, tabel SOTA, jadwal penelitian, serta ke-4 diagram (`alur-sebelum-sesudah.png`, `alur-gc-approval.png`, `arsitektur-lims.png`, `kerangka-pemikiran.png`) telah dirender ke PNG (`pdftoppm -r 60`) dan diperiksa secara visual.
- ***Pitch Deck* 14 *Slide***:
  - `Pitch_Deck_LIMS_Belva.pptx` (`18.767.133` byte) dan `Pitch_Deck_LIMS_Belva.pdf` (**14 *slide***, `5.715.211` byte, ukuran *widescreen* 16:9 `20,00 × 11,25 in`, huruf tersemat *DM Serif Display* & *Open Sauce* serta palet `#F5F2E7` / `#FAA824` / `#000000` terjaga).
  - `naskah-pitch-20-menit.md`: naskah lisan lengkap untuk seluruh **14 *slide*** dengan total alokasi waktu **20,0 menit** bertanda waktu kumulatif `[MM:SS]` serta tersinkron ke *speaker notes* di `.pptx`.
  - **Inspeksi Visual**: seluruh **14 *slide*** telah dirender ke PNG (`pdftoppm -r 100`) dan diperiksa satu per satu (0 teks meluap/terpotong, 0 sisa teks templat bawaan).

---

## 3. Judul Terpilih & Alasannya

Pemeringkatan objektif pada `riset/05-matriks-keterlacakan.md` §4 menggunakan empat kriteria berbobot setara (masing-masing skala 1–5, total maksimal 20): **(a)** frekuensi masalah di riset, **(b)** kematangan modul di kode aktual, **(c)** ketersediaan data evaluasi, dan **(d)** kebaruan terhadap *State of the Art*.

| Peringkat | Rumusan Usulan Judul | Kata | (a) | (b) | (c) | (d) | Skor |
|---|---|---:|---:|---:|---:|---:|---:|
| **1 (Utama)** | *Integrasi Otomatis Data Kromatografi Gas pada Laboratory Information Management System Modular Skala CV hingga Enterprise untuk Menekan Kesalahan Transkripsi* | **19** | 5,0 | 5,0 | 5,0 | 4,5 | **19,5 / 20** |
| **2 (Alternatif 1)** | *Manajemen Inventori Laboratorium Berbasis FEFO, RFID, dan Asisten AI pada Laboratory Information Management System Modular Skala CV hingga Enterprise* | **19** | 3,5 | 4,0 | 4,0 | 4,5 | **16,0 / 20** |
| **3 (Alternatif 2)** | *Alur Persetujuan Berjenjang Berbasis LDAP pada LIMS Modular Skala CV hingga Enterprise untuk Memangkas Turnaround Time Pengujian* | **17** | 3,0 | 2,5 | 3,0 | 3,5 | **12,0 / 20** |

**Alasan Penetapan Judul Utama**:
1. **Relevansi Empiris Tertinggi**: ketidakterhubungan instrumen, penyalinan manual, dan celah jejak audit menyumbang `18/68` (**26,5%**) entri keluhan serta sejalan dengan temuan global bahwa **90%** lab QA/QC belum terintegrasi penuh dengan instrumennya (`K68`), **73%** lab di studi Asia Tenggara masih mengetik ulang hasil alat otomatis (`[@klaytong2025]`), dan proses analisis gas/LNG di lokasi penelitian sebelumnya memisahkan 11 senyawa tanpa arsip *raw CSV* (`K15`, `K16`, `K19`, `K20`).
2. **Kematangan Kode Penuh (`Jalan`)**: seluruh rantai pemrosesan GC—hierarki `GAS-COMP` (`LimsGasSeeder`), *parser* multi-injeksi CSV (`LimsGcReader`), arsip baca-saja per injeksi (`LimsGcRun`), penanda `Manual Mod.`, batas spesifikasi (`LimsSpecTitik`), serta validasi komposisi melintang—berjalan penuh di produksi tanpa ada komponen yang dicabut (berbeda dengan persetujuan atasan HR yang berstatus *Parsial* pasca-pencabutan `POS_REPORT_TO`, maupun pemindaian kamera *QuaggaJS* yang belum dibundel).
3. **Kesiapan Evaluasi Terkuat**: tersedia berkas uji CSV GC multi-injeksi nyata, pemetaan jumlah langkah manual sebelum *vs* sesudah yang terukur jelas, skenario *Black-box*, serta instrumen evaluasi SUS ($\ge 68$) dan perbandingan TAT bersama analis/supervisor.

---

## 4. Status Sinkronisasi Git, Berkas Acuan, & Blokir Akses Situs

### 4.1 Status Sinkronisasi Git & Pemeriksaan `.gitignore`
- **Branch aktif**: `claude/amazing-goodall-adjcg3`, tersinkronisasi bersih dengan `origin/claude/amazing-goodall-adjcg3` tanpa hambatan autentikasi (riwayat *log* awal tercatat di `riset/log-akses.md`).
- **Pemeriksaan `.gitignore`**: hasil perintah `git status --ignored docs/tugas-akhir` menghasilkan **0 berkas terabaikan**, karena aturan abaian pada `.gitignore` (`docs/laporan/`, `/*.png`, `/*.pdf`, `/*.xlsx` di root) tidak menyentuh `docs/tugas-akhir/`. Dengan demikian, **tidak diperlukan aturan negasi baru dan `.gitignore` dibiarkan tidak berubah**.
- **Pemeriksaan ukuran berkas**: **0 berkas** di `docs/tugas-akhir/` melebihi batas 95 MB (maksimum `18,77 MB` pada `Pitch_Deck_LIMS_Belva.pptx` dan `6,45 MB` pada PDF pustaka).

### 4.2 Keberadaan Berkas Acuan
Seluruh berkas acuan tersedia utuh dan tidak dimodifikasi:
- `docs/tugas-akhir/PROMPT-EKSEKUSI.md` (`31.426` byte)
- `docs/tugas-akhir/acuan-kp/` (lengkap: `KERANGKA_LAPORAN.md`, `CEK_KEPATUHAN_PANDUAN.md`, `build_laporan.py`, `cek_kepatuhan.py`, `naskah/*.md`, dan `referensi/`)
- `Salinan Buku_Panduan_TA_docx 3.pdf` di root repositori (55 halaman)
- `Beige Orange and Black Modern Enterprise Business Pitch Deck Presentation.pptx` di root repositori (11 *slide* templat dasar)
- `laporan.zip` di root repositori (196 entri, diperiksa *read-only*)
- Catatan khusus berkas internal `docs/laporan/Monthly Report May.pdf`: merupakan dokumen pindaian gambar (23 halaman, **0 karakter teks** terekstrak via `pypdf`) sehingga tidak ada angka yang dikutip dari berkas tersebut tanpa verifikasi visual manual.

### 4.3 Daftar Situs/API yang Diblokir atau Dibatasi & Solusi Sah yang Digunakan

| Kategori | Domain / Endpoint | Respons HTTP / Kendala | Solusi Sah yang Diterapkan |
|---|---|---|---|
| **API Literatur** | DOAJ Web HTML (`https://doaj.org`) | `403` tantangan JS Cloudflare | Menggunakan **DOAJ REST API** (`https://doaj.org/api/search/articles/...`) yang merespons **`200 OK`**. |
| **API Literatur** | Semantic Scholar Graph API | `429 Too Many Requests` (batas laju IP tanpa API key) | Mengandalkan **Crossref API**, **OpenAlex API**, **DOAJ REST API**, **Unpaywall**, dan **DOI Resolver (`doi.org`)** (`200 OK`). |
| **Unduh PDF Pustaka** | Situs penerbit berbayar & proteksi bot (OUP, ScienceDirect, Sage, Taylor & Francis, Liebert, BMJ, DovePress, IEEE Xplore, portal BSN, OJS tertentu, Cureus/PMC HTML redirect) | `403` / `404` / `415` / *timeout* / *paywall* (19 entri) | Tidak menggunakan Sci-Hub/LibGen. Metadata & **abstrak *verbatim* resmi** disimpan ke `metadata-only/<kunci>.json`, dan klaim sitasi di naskah dibatasi ketat pada abstrak/metadata tersebut. |
| **Ulasan Pengguna** | G2 (`g2.com`), Capterra (`capterra.com`), TrustRadius (`trustradius.com`), Reddit `.json` API | `403` proteksi bot Cloudflare / blokir API tanpa OAuth | Digantikan **28 URL publik unik `200 OK`**, mencakup profil agregasi terverifikasi (`thebestlims.com`, `1lims.com`, `labsoftwareguide.com`, `softwareconnect.com`, `softwaresuggest.com`, `rfp.wiki`), isu GitHub SENAITE, catatan rilis resmi vendor, survei terbuka (`astrixinc.com`, `bikalabs.com`), 4 artikel jurnal OA (`doi.org/*`), serta **22 keluhan internal teranonimkan**. |
| **Riset Pasar & Media Lab** | Grand View Research, Fortune Business Insights, MarketsandMarkets PressRelease, Zenodo; Lab Manager; FeaturedCustomers | `403` Cloudflare / laporan berbayar; `202` tantangan JS; `429` *rate-limit* | Mengutip hanya ringkasan eksekutif & siaran pers resmi yang merespons **`200 OK`** (`prnewswire.com`, `marketsandmarkets.com/.../Asia-Pacific`, `mordorintelligence.com`, `ugm.ac.id`, `itworks.id`) dan menandai laporan penuh berbayar secara transparan. |

---

## 5. Asumsi yang Dibuat

1. **Penggunaan `logo-stitek.png` dari `laporan.zip`**: berkas `laporan/hasil/gambar/logo-stitek.png` (`395 × 385 px`, RGBA, `70.214 byte`) diekstrak secara *read-only* ke `proposal/gambar/logo-stitek.png` karena terbukti merupakan logo resmi kampus yang dipakai pada Laporan Kerja Praktik mahasiswa (dibandingkan membuat kotak *placeholder*).
2. **Harga Komersial Paket `Lite / Pro / Enterprise` (`[Asumsi]`)**: estimasi tarif *LIMS Lite* (`Rp 15–30 juta/tahun`), *LIMS Pro* (`Rp 45–95 juta/tahun`), dan *LIMS Enterprise* (`Rp 180–450 juta/proyek tahun-1`) pada `riset/04-pasar-vendor-segmentasi.md` §4, `08-ringkasan-eksekutif.md`, `proposal/naskah/04-sota.md`, dan *Pitch Deck* *Slide* 10 merupakan estimasi indikatif untuk memosisikan produk terhadap tarif vendor SaaS global dan seluruhnya ditandai eksplisit sebagai **`[Asumsi]`**.
3. **Penetapan Angka Korektif Komunikasi CSAT 2025 (`14%` *vs* `43%`)**: pada halaman 4 dokumen PDF laporan survei kepuasan pelanggan 2025, teks Bahasa Indonesia dan grafik *Figure-3* mencantumkan porsi umpan balik korektif aspek Komunikasi sebesar **14%**, sedangkan paragraf terjemahan Bahasa Inggris di halaman yang sama tertulis `43%`. Nilai **14%** dipilih karena konsisten dengan visualisasi grafik serta penjumlahan total **45%** umpan balik korektif (`18% + 14% + 5% + 3% + 3% + 2% = 45%`).
4. **Ambang Target Evaluasi Penelitian**: target kelulusan **100%** pada skenario uji *Black-box*, ambang kelayakan *System Usability Scale* ($\text{SUS} \ge 68$, merujuk `[@lewis2018]`), serta target penekanan kesalahan transkripsi menjadi `0%` pada jalur impor otomatis CSV GC ditetapkan sebagai sasaran evaluasi pasca-uji tanpa mengarang nilai hasil pengukuran lapangan.
5. **Konfigurasi Teknis Pembangunan Dokumen**: judul utama ditetapkan pada **Kandidat 1** (`19,5/20`), seluruh **46 referensi** terverifikasi disitasi dalam naskah, lebar keempat diagram diatur `14,0 cm` mengikuti lebar area cetak A4 STITEK (`21 - 4 - 3 = 14 cm`), dan alamat surel *polite pool* API pustaka memakai `research@stitek.ac.id` menggantikan alamat internal pada `acuan-kp/`.

---

## 6. Daftar `[BUTUH INPUT]` & Pemeriksaan Manual Mahasiswa

Seluruh penanda `[BUTUH INPUT: ...]` pada berkas proposal dan *pitch deck* beserta butir data lapangan/keputusan yang wajib diverifikasi atau dilengkapi langsung oleh mahasiswa sebelum seminar/implementasi lanjutan dirangkum pada tabel berikut:

| No | Lokasi Berkas / Konteks | Penanda / Butir yang Perlu Tindakan Mahasiswa | Keterangan & Tindak Lanjut |
|---|---|---|---|
| **1** | `proposal/naskah/02-tujuan.md` (baris 9; disorot kuning di `.docx`) | `[BUTUH INPUT: log waktu PODS/manual dan audit galat sampel histori vs log timestamp LIMS setelah evaluasi lapangan]` | Kumpulkan data riil waktu penyelesaian layanan (*Result Entry → Validation → LHU*) dan catatan galat penyalinan senyawa GC sebelum *vs* sesudah penerapan impor otomatis CSV GC untuk menggantikan penanda kuning saat laporan hasil akhir disusun. |
| **2** | `proposal/naskah/02-tujuan.md` (baris 10; disorot kuning di `.docx`) | `[BUTUH INPUT: skor aktual SUS dari responden analis dan supervisor pasca-uji]` | Sebarkan kuesioner 10 butir *System Usability Scale* (SUS) kepada analis dan supervisor laboratorium setelah uji operasional prototipe, hitung skor rata-rata aktual, lalu bandingkan dengan ambang batas $\text{SUS} \ge 68$. |
| **3** | `proposal/KERANGKA_PROPOSAL.md` §1.4 (baris 87) | `[BUTUH INPUT: lembar validasi pengguna]` (*Berita Acara Uji Black-Box Pengguna*) | Laksanakan pengujian fungsional *Black-box* formal bersama perwakilan analis, supervisor, dan koordinator mutu dengan lembar pengesahan resmi (melengkapi 67 berkas tes otomatis di `src/test/java`). |
| **4** | `proposal/KERANGKA_PROPOSAL.md` §1.3 (baris 78) | `Penjadwalan evaluasi lapangan [BUTUH INPUT]` (periode 6–30 November 2026) | Dokumentasikan tanggal riil pelaksanaan evaluasi lapangan, rekap kuesioner, serta berita acara seminar proposal/hasil pada jadwal penelitian. |
| **5** | `pitch-deck/build_deck.py` (baris 889) & `Pitch_Deck_LIMS_Belva.pptx` (*Slide* 14) | `[BUTUH INPUT: email akademik mahasiswa]` | Ganti penanda pada *Slide* 14 (*TextBox 7*, sisi kanan bawah) dengan alamat surel akademik resmi mahasiswa (`@stitek.ac.id`, bukan surel perusahaan) lalu jalankan ulang `pitch-deck/build_deck.py`. |
| **6** | `proposal/gambar/logo-stitek.png` | **Konfirmasi Versi Resmi Logo STITEK Bontang** | Pastikan logo hasil ekstraksi *read-only* dari `laporan.zip` masih merupakan logo resmi terbaru Program Studi Teknik Informatika STITEK Bontang sebelum dicetak atau diajukan. |
| **7** | Operasional Modul Gas/GC (`ALUR-GAS-GC.md` §5–7; `N22`) | **Penetapan Master Senyawa Gas, Batas Spesifikasi, & Satuan `G-HHV`** | Mintakan konfirmasi resmi pihak laboratorium atas: (a) daftar senyawa sah laporan gas rutin (`G1`), (b) batas spesifikasi min–maks tiap senyawa & satuan `G-HHV` (`G2`/`D4`), (c) penempatan Plant/Unit/Sub-Unit 7 titik *stream* gas (`G3`), (d) jadwal shift gas rutin (`G4`), (e) perlakuan `Total` & `HHV` (`G5`), serta (f) aturan pengisian nilai senyawa tidak terdeteksi—agar penanda *off-spec* akurat dan *bulk report* gas rutin dapat diselesaikan. |
| **8** | `riset/04-pasar-vendor-segmentasi.md` §4 & *Pitch Deck* *Slide* 10 | **Validasi Tarif Komersial `[Asumsi]` Paket *Lite / Pro / Enterprise*** | Tinjau ulang angka harga indikatif (`Rp 15–30 jt/thn`, `Rp 45–95 jt/thn`, `Rp 180–450 jt`) bersama pembimbing atau calon mitra sebelum presentasi komersial ke pelanggan luar kampus. |
| **9** | `docs/laporan/Monthly Report May.pdf` | **Inspeksi Manual Laporan Bulanan (Opsional)** | Karena berkas PDF tersebut berupa pindaian gambar (0 karakter teks), lakukan pembacaan visual manual apabila di tahap skripsi lanjutan diperlukan angka statistik operasional bulan Mei. |
