# Kerangka Proposal Tugas Akhir — LIMS Modular & Integrasi Otomatis Kromatografi Gas

**Penyusun**: Belva Pranama Sriwibowo (NIM 202312066) · Program Studi Teknik Informatika, Sekolah Tinggi Teknologi Bontang (STITEK)
**Pembimbing**: Rianindya Chandra Hardika, S.T., M.Eng. (NUPTK 6861772673130322)
**Tahun Pengajuan**: 2026
**Lokasi Penelitian**: Laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang, Kalimantan Timur
**Periode Jadwal Penelitian**: 3 Agustus – 30 November 2026
**Acuan Format**: *Buku Panduan Tugas Akhir STITEK Bontang* (revisi 2021) dengan sisipan bagian Tinjauan Literatur dan Penelitian Terdahulu / *State of the Art* (SOTA)

> Dokumen ini merupakan ***gate* konfirmasi (Fase 8a)** sebelum penulisan berkas naskah per bagian (`proposal/naskah/*.md`), kompilasi `proposal/build_proposal.py`, dan verifikasi `proposal/cek_kepatuhan_proposal.py`.

---

## 1. Angka Kunci yang Sudah Diverifikasi Langsung

Seluruh angka di bawah ini diverifikasi langsung dari repositori aplikasi LIMS, himpunan pustaka `referensi/terverifikasi.json`, korpus keluhan `riset/03-keluhan-pengguna.csv`, dan dokumen riset Fase 1–7, bukan disalin tanpa sumber.

### 1.1 Metrik Kode Sumber dan Skema Aplikasi LIMS

Seluruh metrik dihitung ulang melalui Windows PowerShell 5.1 pada repositori aktual (`com.lims.laboratory.*`, tumpukan **Java 8**, **Spring Boot 2.7.18**, **Thymeleaf**, **Spring Security**, **Oracle Database 11g XE** *default* produksi dengan `ddl-auto=validate`, serta profil **H2** untuk pengembangan dan skala ringan):

```powershell
# Verifikasi jumlah berkas & distribusi kode Java utama
$javaMain = Get-ChildItem -Recurse -File src\main\java -Filter *.java
$javaMain.Count
$javaMain | Group-Object { $_.DirectoryName.Replace((Resolve-Path src\main\java\com\lims\laboratory).Path, "").TrimStart("\") } | Select-Object Name, Count | Sort-Object Name

# Verifikasi berkas uji, template Thymeleaf, dan aset statis luring
$javaTest = Get-ChildItem -Recurse -File src\test\java -Filter *.java; $javaTest.Count
$tpls = Get-ChildItem -Recurse -File src\main\resources\templates -Filter *.html; $tpls.Count
$statics = Get-ChildItem -Recurse -File src\main\resources\static; $statics.Count

# Verifikasi LOC non-kosong (Measure-Object -Line) & skema SQL Oracle
($javaMain | Get-Content | Measure-Object -Line).Lines
($javaTest | Get-Content | Measure-Object -Line).Lines
($tpls | Get-Content | Measure-Object -Line).Lines
(Get-Content sql\03_lims_oracle.sql | Select-String -Pattern "CREATE TABLE").Count
(Get-Content sql\03_lims_oracle.sql | Select-String -Pattern "CREATE SEQUENCE").Count
(Get-ChildItem -File sql\*.sql).Count

# Verifikasi kronologi commit git
git rev-list --count HEAD
git log --format="%ad" --date=format:"%Y-%m" | Group-Object | Sort-Object Name | Select-Object Name, Count
```

| Fakta Terverifikasi | Nilai | Rincian & Sumber Bukti |
|---|---|---|
| **Berkas Java Utama (`src/main/java`)** | **180** berkas `.java` | **57.892** baris total / **52.836** baris non-kosong (`root` 1, `config` 13, `controller` 3, `lims` 120, `model` 17, `repository` 16, `service` 6, `service/ai` 4) |
| **Berkas Uji Otomatis (`src/test/java`)** | **67** berkas `.java` | **10.330** baris total / **9.163** baris non-kosong (uji unit & integrasi MVC pada profil H2) |
| **Template Thymeleaf (`templates/`)** | **174** berkas `.html` | **44.707** baris total / **42.610** baris non-kosong (Bootstrap 5 lokal, 5 subdirektori) |
| **Aset Statis Lokal (`static/`)** | **41** berkas | CSS, JavaScript, ikon, dan gambar terbundel lokal (*offline-ready*) |
| **Skrip & Objek Basis Data (`sql/`)** | **9** berkas `.sql` | `sql/03_lims_oracle.sql` memuat **57** `CREATE TABLE` dan **44** `CREATE SEQUENCE` |
| **Modul Aplikasi** | **5** aktif + **2** terkunci | Aktif: Sampel/GC, QMS ISO 17025, *Manpower*, *Maintenance* (termasuk 193 *bomb cylinder*), *Inventory* (FEFO/RFID/AI). Terkunci: `/env/*` (4 *template*), `/library/*` (5 *template*) via `LimsModulKosongFilter` |
| **Kapasitas GC Seeded (`LimsGasSeeder`)** | **7** *stream* gas, **98** *chip* parameter | Induk grup `GAS-COMP` memetakan sub-parameter senyawa gas per titik *stream* |

### 1.2 Metrik Riset Terverifikasi (Fase 1–7)

| Sumber Riset | Metrik Terverifikasi | Sumber Bukti |
|---|---|---|
| **Korpus Literatur (`terverifikasi.json`)** | **46** referensi (2017–2026); **0 gagal** verifikasi; **42** artikel jurnal & prosiding (**91,3%**; syarat ≥ 60%); **4** standar/pedoman (**8,7%**); **13** jurnal nasional **Sinta** 2–5 (syarat ≥ 8); **27** berstatus `[PDF Penuh]` & **19** `[Metadata/Abstrak]` | `referensi/terverifikasi.json`, `referensi/RINGKASAN_RELEVANSI.md`, `riset/02-tinjauan-literatur-catatan.md` |
| **Korpus Keluhan Pengguna** | **68** kutipan *verbatim*: **46** publik (**67,6%**, dari **28 URL unik HTTP `200 OK`**) + **22** internal teranonimkan (**32,4%**). Lima kategori teratas (57,4%): *UI/UX rumit* (**10** / **14,7%**), *kinerja/lambat* (**8** / **11,8%**), *biaya/lisensi* (**7** / **10,3%**; 60% keluhan skala kecil), *integrasi instrumen* (**7** / **10,3%**), *kepatuhan/audit trail* (**7** / **10,3%**) | `riset/03-keluhan-pengguna.csv`, `riset/03-keluhan-pengguna-rekap.md` |
| **Survei Kepuasan Pelanggan Lab 2025** | **59** responden (Operasi 31, Teknik 10, Pemeliharaan 8, Rantai Pasok 4, Surveyor 3, *Sustainability* 2, EMT 1; 12 Sep–15 Okt 2025); skor rerata **4,51 / 5,00**; **55%** umpan balik positif *vs* **45%** korektif (**Pelaporan 18%**, **Komunikasi 14%**, Alat 5%, SDM 3%, *Sampling* 3%, Prioritas 2%); laporan waktu tunggu analisis *gasing-up* kapal ~**3 jam** (`K10`) | `riset/03-keluhan-pengguna-rekap.md`, `K01`–`K12` (teranonimkan) |
| **Matriks Keterlacakan (`N01`–`N26`)** | **26** kebutuhan sistem: **14** *Tercover* (**53,8%**), **6** *Parsial* (**23,1%**), **6** *Belum* (**23,1%**); total wujud kode **76,9%** (`20/26`) | `riset/05-matriks-keterlacakan.md` §2 |
| **Studi Kasus & Pemeringkatan Judul** | **7** studi kasus (5 internal teranonimkan + 2 publik skala kecil/CV & menengah/PT); Kandidat 1 (Integrasi GC) meraih skor **19,5/20** | `riset/06-studi-kasus.md`, `riset/05-matriks-keterlacakan.md` §4 |
| **Pasar & Akreditasi Indonesia** | Pasar LIMS global diproyeksikan **USD 5,19 miliar** pada 2030 (CAGR **12,5%**, *MarketsandMarkets*); Asia-Pasifik **13,7% CAGR**; **1.500** lab penguji & **342** lab kalibrasi terakreditasi KAN (data BSN Mei 2021); **90%** lab QA/QC global belum terintegrasi instrumen & **50%** memakai Excel (*1LIMS 2026*, `K68`); **47%** berencana mengganti LIMS (*Astrix*, `K67`) | `riset/04-pasar-vendor-segmentasi.md` §1 |

### 1.3 Kronologi Git Periode Penelitian (3 Agustus – 30 November 2026, Teranonimkan)

Pada `HEAD` repositori tercatat **442** *commit* (`2026-07`: 73, `2026-08`: 123, `2026-09`: 149, `2026-10`: 88, `2026-11`: 4, `2026-12`: 5; dua *commit* terakhir pada Desember merupakan penyusunan artefak tugas akhir di `docs/tugas-akhir/`, sehingga kode aplikasi tetap berada pada posisi 440 *commit* fungsional). Kronologi nyata periode Agustus–November 2026 yang menjadi dasar bukti jadwal penelitian adalah sebagai berikut:

| Periode (2026) | Aktivitas Utama dari Riwayat Git | Bukti *Commit* Perwakilan |
|---|---|---|
| **3 – 18 Agustus** | Penataan *context path* `/lims`, studi kebutuhan lapangan, perancangan ulang alur lab, dan rencana migrasi H2 ke Oracle | `412e9ca`, `40ba2ec`, `a93faf3` |
| **19 – 27 Agustus** | Antrean *Sample Approval* (`4a77244`), *parser* impor GC & rata-rata multi-injeksi (`a2d76f4`, `cb754c2`), migrasi skema produksi ke **Oracle XE** (`0ed25a7`, `9fc52e7`), pencabutan koneksi Oracle HR (`60956a3`), & pemodelan hierarki induk `GAS-COMP` (`a28d95c`, `f006a53`) | `a2d76f4`, `cb754c2`, `0ed25a7`, `60956a3`, `9fc52e7` |
| **1 – 30 September** | Pembangunan & penyempurnaan QMS ISO/IEC 17025, *Manpower & Scheduling* (`LimsMpsController`), *Maintenance & Calibration* (`LimsMntController`, `LimsMntDisposisiMail`), dan *Laboratory Inventory* berbasis mutasi `INV_TRX`, FEFO, kiosk RFID (`4407cde`), serta *Lab Assistant* AI | `1009333`, `342f66c`, `070e468`, `4407cde` |
| **1 – 27 Oktober** | Penandaan *off-spec*, kolom *Spec/On Spec*, bukti *Raw Data* wajib pada *Result Entry* & *Validation*, halaman *Routine Result* & *Trending*, cetak CoA/LHU A4, *TAT* menit, serta pemantauan 193 *bomb cylinder* | `743bd11`, `a514d92`, `5fac33a`, `1090241`, `b9237c0`, `872b0e6` |
| **2 – 5 November** | Riwayat *Lube Oil* 2020–2026 & grafik tren rutin, perbaikan detail *Bomb Cylinder*, serta konsolidasi stabilitas antarmuka | `9d59776`, `a485bf9`, `bc6add2`, `f6f8b66` |
| **6 – 30 November** | Evaluasi berkelanjutan, penyusunan dokumentasi pengujian/proposal, dan persiapan seminar | Penjadwalan evaluasi lapangan `[BUTUH INPUT]` |

### 1.4 Metrik Evaluasi yang Belum Diukur (`[BUTUH INPUT]`)

Angka berikut **tidak boleh dikarang** dan harus ditulis jujur dalam naskah proposal sebagai **target atau data uji yang akan dikumpulkan pada tahap evaluasi**:

1. **Nilai *Turnaround Time* (TAT) Riil Sebelum *vs* Sesudah**: rerata dan simpangan baku waktu proses *Result Entry → Validation → LHU* pada sampel GC maupun non-rutin di lokasi penelitian (`[BUTUH INPUT: log waktu PODS/manual vs log timestamp LIMS]`).
2. **Tingkat Kesalahan Transkripsi Lapangan**: rasio galat pengetikan angka senyawa GC sebelum penerapan *parser* CSV dibandingkan sesudah penerapan (`[BUTUH INPUT: audit sampel histori sebelum vs sesudah]`).
3. **Skor Aktual *System Usability Scale* (SUS)**: nilai survei 10 butir SUS dari analis dan supervisor laboratorium setelah mengoperasikan prototipe LIMS (ditetapkan target kelayakan $\text{SUS} \ge 68$).
4. **Berita Acara Uji *Black-Box* Pengguna**: eksekusi formal skenario *Black-box* bersama perwakilan pengguna lab dan koordinator mutu (`[BUTUH INPUT: lembar validasi pengguna]`), melengkapi 67 berkas tes otomatis di `src/test/java`.

---

## 2. Alur Argumen Proposal

```
[1. MASALAH NYATA & GLOBAL]  ──►  LATAR BELAKANG (Bagian 2)
    • Lokasi penelitian: sistem lama PODS berhenti di nomor tiket; input GC multi-injeksi manual
      (11 senyawa sejajar pH); LHU pindaian tanpa batas min–maks; 45% umpan balik CSAT 2025 korektif
      (Pelaporan 18%, Komunikasi 14%); tunggu analisis gas ~3 jam.
    • Global & Pasar: 90% lab QA/QC belum terintegrasi instrumen; 50% tetap memakai Excel; biaya lisensi
      vendor komersial menekan lab kecil/CV (60% keluhan biaya), sedangkan open-source lama (Python 2.7 EOL).
                │
                ▼
[2. AKAR MASALAH]            ──►  LATAR BELAKANG & TINJAUAN LITERATUR (Bagian 2 & 4)
    (a) Sistem lama bersifat single-step ticketing tanpa workflow state machine & tanpa master hierarki.
    (b) Tidak ada parser keluaran CSV GC & arsip raw data per injeksi (rawan galat salin & lemah audit ALCOA+).
    (c) Kesenjangan solusi pasar: vendor enterprise mahal & kaku, sedangkan solusi ringan kurang fitur mutu/GC.
                │
                ▼
[3. SOLUSI YANG DIUSULKAN]   ──►  TUJUAN, TINJAUAN LITERATUR, & SOTA (Bagian 3, 4, 5)
    • Fokus Kebaruan Utama: Integrasi otomatis CSV GC multi-injeksi (induk GAS-COMP, LimsGcReader,
      arsip baca-saja LimsGcRun, perata-rataan dinamis, penanda Manual Mod. & off-spec LimsSpecTitik,
      jejak rawDataHistory) sesuai SNI ISO/IEC 17025:2017 & ALCOA+.
    • Payung LIMS Modular (CV → Enterprise): 5 modul aktif (Sampel/GC, QMS 17025, Manpower, Maintenance,
      Inventory FEFO/RFID/AI) di atas Spring Boot 2.7.18 + Thymeleaf luring + opsi DB H2 hingga Oracle XE.
                │
                ▼
[4. METODOLOGI & PENGUJIAN]  ──►  TUJUAN, TINJAUAN LITERATUR, & JADWAL (Bagian 3, 4, 7)
    • Pengembangan iteratif model Prototyping (PAM) selama 3 Agu – 30 Nov 2026 di lokasi penelitian.
    • Evaluasi terukur: Black-box Testing, System Usability Scale (target SUS ≥ 68), serta
      perbandingan TAT, langkah manual, dan kesalahan transkripsi sebelum vs sesudah.
                │
                ▼
[5. BATASAN & KEJUJURAN]     ──►  CATATAN KEJUJURAN (Gate §5 & Naskah)
    • Status Parsial (tetapkanAtasan() pasca-HR, hasAction, QuaggaJS luring, konektor non-GC) dan
      Belum (bulk report gas, TTE LHU, Spring Boot 3/Java 17, PostgreSQL/multi-tenant) dicatat terbuka.
```

---

## 3. Kerangka Rinci 7 Bagian Proposal + Daftar Pustaka

Susunan bagian mengikuti *Buku Panduan Tugas Akhir STITEK Bontang* dengan dua sisipan wajib (`Tinjauan Literatur` dan `Penelitian Terdahulu dan State of the Art`) sesuai `PROMPT-EKSEKUSI.md` §1 & §10. Penomoran sitasi di bawah menggunakan kunci pustaka (`[@<kunci>]`) yang merujuk persis kunci di `referensi/terverifikasi.json`, disertai penanda `[PDF]` (*open-access* lengkap) atau `[Metadata]` (*terbatas abstrak/metadata resmi*).

### Bagian 1 — Halaman Judul & Usulan Judul (`00-judul.md`) — 2 halaman
- **Halaman 1 (`@@SAMPUL@@` — Lampiran-1 Panduan TA, berbingkai, tanpa nomor halaman)**:
  - `"Proposal Penelitian"` (TNR 14 pt, Bold, Tengah)
  - `"USULAN JUDUL TUGAS AKHIR"` (TNR 14 pt, Bold, Tengah)
  - Judul Utama Terpilih (TNR 12/14 pt sesuai tata letak sampul STITEK, Bold, Tengah)
  - Gambar: `gambar/logo-stitek.png` (tengah)
  - `"Disusun Oleh:"`, `"Belva Pranama Sriwibowo"`, `"202312066"` (TNR 12 pt, Bold, Tengah, tanpa garis bawah)
  - `"PROGRAM STUDI TEKNIK INFORMATIKA"`, `"SEKOLAH TINGGI TEKNOLOGI BONTANG"`, `"2026"` (TNR 14 pt, Bold, Tengah)
- **Halaman 2 (`USULAN JUDUL` — Maksimal 3 Judul, masing-masing ≤ 20 kata)**:
  - Paragraf pengantar singkat mengacu pada `riset/05-matriks-keterlacakan.md` §4 (pemeringkatan 4 kriteria dengan skor tertinggi **19,5/20** pada modul integrasi GC).
  - Tabel 3 Usulan Judul (`No | Usulan Judul | Jumlah Kata | Pembeda Utama`):
    1. **Utama (Skor 19,5/20)**: *Integrasi Otomatis Data Kromatografi Gas pada Laboratory Information Management System Modular Skala CV hingga Enterprise untuk Menekan Kesalahan Transkripsi* (**19 kata**).
    2. **Alternatif 1 (Skor 16,0/20)**: *Manajemen Inventori Laboratorium Berbasis FEFO, RFID, dan Asisten AI pada Laboratory Information Management System Modular Skala CV hingga Enterprise* (**19 kata**).
    3. **Alternatif 2 (Skor 12,0/20)**: *Alur Persetujuan Berjenjang Berbasis LDAP pada LIMS Modular Skala CV hingga Enterprise untuk Memangkas Turnaround Time Pengujian* (**17 kata**).

---

### Bagian 2 — Latar Belakang Masalah (`01-latar-belakang.md`) — 4–6 halaman

Disusun menggunakan kerangka **piramida terbalik** (umum → pasar → keluhan global → kondisi lokal teranonimkan → celah riset → gagasan solusi), seluruh paragraf faktual bersitasi IEEE:

| Sub-aliran Piramida Terbalik | Pokok Bahasan & Angka Kunci | Kunci Sitasi (`[@<kunci>]` + Status Sumber) |
|---|---|---|
| **2.a Peran Laboratorium Pengujian & Tuntutan ISO/IEC 17025** | Peran strategis laboratorium pengujian & kalibrasi dalam menjamin mutu dan keselamatan industri; kewajiban SNI ISO/IEC 17025:2017 (klausul 6.2 kompetensi, 6.4 peralatan, 7.5 rekaman teknis, 7.11 kendali data); prinsip ALCOA+ dan pelestarian *raw data* instrumen; dampak akreditasi terhadap penurunan temuan ketidaksesuaian ($\chi^2 = 74$, $p = 9{,}99 \times 10^{-5}$). | `[@bsn2018]` `[Metadata]`, `[@leaman2020]` `[PDF]`, `[@fda2018]` `[PDF]`, `[@mhra2018]` `[PDF]`, `[@okezue2020]` `[PDF]`, `[@masripah2022]` `[PDF]` |
| **2.b Urgensi Digitalisasi Lab & Konteks Pasar Indonesia–Global** | Pertumbuhan pasar LIMS global (**USD 5,19 miliar** pada 2030, CAGR **12,5%**) dan Asia-Pasifik (**13,7% CAGR**); basis **1.500** lab penguji dan **342** lab kalibrasi terakreditasi KAN di Indonesia; tantangan transisi pencatatan manual/Excel menuju LIMS terintegrasi dan kesenjangan adopsi di Asia Tenggara (73% lab masih mengetik manual hasil alat otomatis). | `[@klaytong2025]` `[PDF]`, `[@saputra2020]` `[PDF]`, `[@wibisono2023]` `[PDF]`, `[@denovya2026]` `[PDF]`, `[@prabhuvenkatesh2024]` `[Metadata]` |
| **2.c Masalah Umum LIMS dari Korpus Keluhan Pengguna (68 Entri)** | Sintesis 68 kutipan keluhan (46 publik + 22 internal): dominasi keluhan UI/UX rumit (**14,7%**), kinerja lambat (**11,8%**), biaya/lisensi (**10,3%**, khususnya **60%** keluhan lab kecil), lemahnya integrasi instrumen (**10,3%**; **90%** lab QA/QC belum terhubung penuh dan **50%** memakai Excel), serta celah audit trail (**10,3%**); keterbatasan *open-source* lama (Python 2.7 EOL) dan tantangan biaya/konektivitas di negara berkembang. | `[@oakley2025]` `[PDF]`, `[@salinas2026]` `[PDF]`, `[@heinle2017]` `[Metadata]`, `[@oluwole2022]` `[PDF]`, `[@guru2025]` `[Metadata]`, `[@ayu2026]` `[PDF]` |
| **2.d Kondisi Nyata Lokasi Penelitian (Teranonimkan)** | Profil masalah di laboratorium perusahaan pengolahan LNG di Bontang: sistem lama **PODS** berhenti di penerbitan tiket tanpa rantai status (`K13`) dan mengizinkan ketikan bebas (`K14`); 11 senyawa GC terdaftar datar dan hasil multi-injeksi dirata-ratakan serta diketik ulang manual tanpa arsip *raw CSV* (`K15`, `K16`, `K19`, `K20`); hasil CSAT 2025 (**59 responden**, skor **4,51/5,00**) mencatat **45%** umpan balik korektif (**Pelaporan 18%**, **Komunikasi 14%**, waktu tunggu *gasing-up* kapal ~**3 jam** `K10`, LHU pindaian kamera `K07`, tanpa batas min–maks `K04`, gagal tarik tren multi-tanggal `K09`). Rujuk Gambar perbandingan alur (`alur-sebelum-sesudah.png`). | `[@fda2018]` `[PDF]`, `[@mhra2018]` `[PDF]`, `[@white2021]` `[Metadata]`, `[@kaushik2018]` `[Metadata]` *(ditambah bukti internal `K01`–`K22` teranonimkan)* |
| **2.e Celah yang Belum Dijawab Penelitian Terdahulu** | Penelitian GC sebelumnya berfokus pada dekonvolusi/perangkat lunak analitik atau *LabVIEW* proprietari tanpa alur persetujuan dan LHU terpadu; studi LIMS nasional belum menggabungkan *parser* GC multi-injeksi + arsip *raw CSV* ALCOA+ + QMS ISO 17025 + inventori FEFO/RFID/AI dalam satu platform yang diskalakan dari profil ringan H2 hingga Oracle XE tanpa biaya kursi. | `[@soi2020]` `[Metadata]`, `[@koga2024]` `[Metadata]`, `[@johnsen2017]` `[Metadata]`, `[@wijaya2022]` `[PDF]`, `[@azzumar2021]` `[PDF]` |
| **2.f Gagasan Solusi & Penegas Judul** | Penetapan fokus integrasi otomatis data CSV GC multi-injeksi (`LimsGcReader`, `LimsGcRun`, `GAS-COMP`, `LimsSpecTitik`, `rawDataHistory`) di dalam payung LIMS modular 5 modul (skala CV hingga *enterprise*), dikembangkan dengan *Prototyping* dan diuji dengan *Black-box*, SUS, serta perbandingan TAT/galat transkripsi. | `[@bjarnason2023]` `[PDF]`, `[@mahendra2022]` `[PDF]`, `[@yuen2025]` `[Metadata]` |

---

### Bagian 3 — Tujuan Penelitian (`02-tujuan.md`) — ±1 halaman

Disusun berpasangan langsung dengan Rumusan Masalah & 4 Pertanyaan Penelitian (`RQ1`–`RQ4` pada `riset/05-matriks-keterlacakan.md` §5):

- **Tujuan Utama**: Merancang, mengimplementasikan, dan mengevaluasi mekanisme integrasi otomatis data keluaran instrumen kromatografi gas (GC) multi-injeksi berbasis berkas CSV ke dalam *Laboratory Information Management System* (LIMS) modular yang dapat diskalakan dari laboratorium skala CV hingga *enterprise*, guna menekan risiko kesalahan transkripsi manual dan menjaga ketertelusuran audit sesuai SNI ISO/IEC 17025:2017.
- **Tujuan Khusus Terukur**:
  1. Mengimplementasikan *parser* CSV GC multi-injeksi (`LimsGcReader`), pemetaan hierarki parameter `GAS-COMP`, perata-rataan dinamis, penanda intervensi (`Manual Mod.`) dan batas spesifikasi *off-spec* (`LimsSpecTitik`), serta penyimpanan berkas mentah baca-saja (`LimsGcRun`) sebagai bukti audit ALCOA+ (`[@fda2018]` `[PDF]`, `[@mhra2018]` `[PDF]`).
  2. Memverifikasi kesesuaian fungsional alur kerja *end-to-end* pada LIMS modular (5 modul aktif: Sampel/GC, QMS ISO 17025, *Manpower*, *Maintenance*, dan *Inventory* FEFO/RFID/AI) melalui **pengujian *Black-box*** dengan target kelulusan **100%** skenario uji fungsional (`[@mahendra2022]` `[PDF]`, `[@valerian2025]` `[Metadata]`).
  3. Mengukur peningkatan efisiensi operasional melalui perbandingan **jumlah langkah manual, potensi kesalahan transkripsi, dan *turnaround time* (TAT)** sebelum *versus* sesudah penggunaan jalur impor otomatis GC pada data sampel uji (`[@kaushik2018]` `[Metadata]`, `[@white2021]` `[Metadata]`, `[@guru2025]` `[Metadata]`).
  4. Mengevaluasi tingkat penerimaan dan kemudahan penggunaan prototipe LIMS oleh analis dan supervisor laboratorium menggunakan kuesioner ***System Usability Scale* (SUS)** dengan tolok ukur kelayakan **$\text{SUS} \ge 68$** (`[@lewis2018]` `[Metadata]`, `[@lorincz2026]` `[PDF]`, `[@fachrimunandar2025]` `[PDF]`).

---

### Bagian 4 — Tinjauan Literatur (`03-tinjauan-literatur.md`) — 5–8 halaman

Memuat landasan teori terstruktur pada 9 sub-bab berikut plus **Diagram Kerangka Pemikiran (`gambar/kerangka-pemikiran.png`)** dan **Diagram Arsitektur Modular (`gambar/arsitektur-lims.png`)**:

| Sub-bab | Topik Bahasan | Kunci Sitasi (`[@<kunci>]` + Status Sumber) |
|---|---|---|
| **4.1 LIMS: Definisi, Evolusi, dan Skalabilitas Lintas Segmen** | Evolusi LIMS dari pencatatan sampel dasar hingga LIMS modular *open-source*/web ringan untuk skala kecil/CV hingga multi-lokasi *enterprise*; tantangan adopsi di negara berkembang dan Asia Tenggara. | `[@heinle2017]` `[Metadata]`, `[@bendou2017]` `[Metadata]`, `[@oakley2025]` `[PDF]`, `[@oluwole2022]` `[PDF]`, `[@klaytong2025]` `[PDF]`, `[@saputra2020]` `[PDF]`, `[@wibisono2023]` `[PDF]` |
| **4.2 SNI ISO/IEC 17025:2017 dan Prinsip *Data Integrity* (ALCOA+)** | Klausul 6.2 (kompetensi), 6.4 (kalibrasi), 7.5 (rekaman teknis), 7.11 (kendali data dan validasi perangkat lunak); prinsip ALCOA/ALCOA+ (pelestarian *raw data*, kerentanan sistem hibrida); FMEA berbasis risiko; tinjauan *audit trail* FDA 21 CFR Part 11 vs Annex 11. | `[@bsn2018]` `[Metadata]`, `[@leaman2020]` `[PDF]`, `[@fda2018]` `[PDF]`, `[@mhra2018]` `[PDF]`, `[@blasko2023]` `[PDF]`, `[@tziakou2023]` `[PDF]`, `[@okezue2020]` `[PDF]`, `[@upendra2025]` `[Metadata]`, `[@masripah2022]` `[PDF]`, `[@wijaya2022]` `[PDF]`, `[@azzumar2021]` `[PDF]` |
| **4.3 Integrasi Instrumen, Kromatografi Gas (GC), dan *Turnaround Time*** | Tantangan pengolahan data puncak GC dan perangkat lunak bawaan manufaktur yang kaku; arsitektur pemisah lapisan eksekusi LES vs BPMS; integrasi kueri lintas-modul; dampak otomatisasi terhadap penurunan galat transkripsi dan pemangkasan TAT. *(Rujuk `gambar/alur-gc-approval.png`)*. | `[@koga2024]` `[Metadata]`, `[@johnsen2017]` `[Metadata]`, `[@neubert2017]` `[Metadata]`, `[@grand2019]` `[Metadata]`, `[@soi2020]` `[Metadata]`, `[@kaushik2018]` `[Metadata]`, `[@white2021]` `[Metadata]`, `[@guru2025]` `[Metadata]`, `[@ayu2026]` `[PDF]`, `[@prabhuvenkatesh2024]` `[Metadata]` |
| **4.4 Manajemen Inventori Laboratorium (FEFO, *Barcode*, dan RFID)** | Keterbatasan inventori berbasis *spreadsheet* awan; penerapan metode *First Expired First Out* (FEFO) pada bahan/reagen; pelacakan *barcode*; serta analisis kelayakan ekonomi (ROI) dan akurasi stok *real-time* berbasis RFID. | `[@salinas2026]` `[PDF]`, `[@denovya2026]` `[PDF]`, `[@alberto2024]` `[PDF]`, `[@sriwulandarisamsul2023]` `[PDF]`, `[@asmar2021]` `[Metadata]` |
| **4.5 *Workflow* Persetujuan Berjenjang, RBAC, dan Direktori LDAP** | Pemodelan *Authorising Workflow Task-Role-Based Access Control* (AW-TRBAC) dengan *Dynamic Segregation of Duties* (SoD) pada level tugas; integrasi alur persetujuan dokumen dengan direktori identitas perusahaan untuk memangkas waktu siklus persetujuan. | `[@uddin2019]` `[PDF]`, `[@marian2026]` `[PDF]` |
| **4.6 *Laboratory 4.0* dan Asisten Kecerdasan Buatan di Laboratorium** | Konsep konseptual **LIMS 4.0** dan pendekatan berpusat pada manusia (*Industry 5.0*); kerangka *"perangkat keras + perangkat lunak + AI"* dengan mekanisme verifikasi manusia dan kueri baca-saja yang aman. | `[@yuen2025]` `[Metadata]`, `[@li2024]` `[Metadata]`, `[@li2025]` `[PDF]` |
| **4.7 Arsitektur Perangkat Lunak Web dan Evolusi Skema Basis Data** | Arsitektur berlapis berbasis Spring Boot, MVC, dan *server-rendered* Thymeleaf luring; evolusi skema basis data relasional terstruktur untuk mendukung skalabilitas lingkungan ringan (H2) hingga *enterprise* (Oracle XE / PostgreSQL). *(Rujuk `gambar/arsitektur-lims.png`)*. | `[@chillon2024]` `[PDF]` |
| **4.8 Metode *Prototyping*, Pengujian *Black-Box*, dan *System Usability Scale*** | Kerangka empiris *Prototyping Aspects Model* (PAM) untuk iterasi bersama pengguna; pengujian bertingkat *unit/integration/black-box*; serta evaluasi persepsi kegunaan dengan instrumen SUS (ambang standar $\text{SUS} \ge 68$) pada sistem produksi nyata. | `[@bjarnason2023]` `[PDF]`, `[@lewis2018]` `[Metadata]`, `[@lorincz2026]` `[PDF]`, `[@mahendra2022]` `[PDF]`, `[@valerian2025]` `[Metadata]`, `[@fachrimunandar2025]` `[PDF]`, `[@syahrohim2026]` `[Metadata]` |
| **4.9 Kerangka Pemikiran** | Uraian sintesis alur logis penelitian yang mengaitkan masalah empiris/global, pendekatan *Prototyping* + ISO 17025/ALCOA+, solusi integrasi GC & LIMS modular, dan evaluasi terukur, disertai **`gambar/kerangka-pemikiran.png`**. | *(Sintesis seluruh klaster di atas)* |

---

### Bagian 5 — Penelitian Terdahulu dan *State of the Art* (SOTA) (`04-sota.md`) — 3–4 halaman

Memenuhi ketentuan panduan: **10–15 penelitian terdahulu** (dipilih **14 studi** kunci terverifikasi lintas topik) + **Matriks Fitur SOTA (`✓`/`✗`)** + **Pernyataan Kebaruan (*Novelty Statement*)** yang membuktikan pembeda judul utama secara eksplisit:

1. **Tabel 14 Penelitian Terdahulu (2017–2026)**:
   - Kolom: `No | Peneliti (Tahun) [ref] | Judul Ringkas / Fokus | Metode / Teknologi | Hasil Utama | Kekurangan / Celah | Pembeda Penelitian Ini`.
   - Daftar 14 studi terpilih dari `terverifikasi.json` (selaras dengan `proposal/naskah/04-sota.md`):
     1) `[@heinle2017]` `[Metadata]` (*MetaLIMS*, 2017) — LIMS ringan lab kecil.
     2) `[@bendou2017]` `[Metadata]` (*Baobab LIMS*, 2017) — Kustomisasi *Bika/Plone*.
     3) `[@saputra2020]` `[PDF]` (Sinta 3, 2020) — Perancangan LIMS metode TAS pengganti Excel.
     4) `[@soi2020]` `[Metadata]` (Sinta 5, 2020) — Pelaporan data GC berbasis *LabVIEW* nirkabel.
     5) `[@azzumar2021]` `[PDF]` (Sinta 3, 2021) — LIMS di SNSU-BSN berbasis *OwnCloud* 7.0 (klausul 7.11).
     6) `[@wijaya2022]` `[PDF]` (Sinta 3, 2022) — Adopsi SNI ISO/IEC 17025:2017 memakai metode FAST.
     7) `[@wibisono2023]` `[PDF]` (Sinta 3, 2023) — *SILab* terintegrasi 64+ lab universitas (uji kelayakan 87,2%).
     8) `[@sriwulandarisamsul2023]` `[PDF]` (Sinta 2, 2023) — Sistem inventori FEFO berbasis web.
     9) `[@koga2024]` `[Metadata]` (2024) — Sistem identifikasi-kuantifikasi otomatis GC-MS (*AIQS-GC*).
     10) `[@oakley2025]` `[PDF]` (2025) — Evaluasi tantangan & adopsi LIMS pada kapasitas terbatas.
     11) `[@yuen2025]` `[Metadata]` (2025) — Model konseptual **LIMS 4.0** untuk lab pengujian komersial.
     12) `[@li2025]` `[PDF]` (2025) — Laboratorium cerdas berbasis AI (*"perangkat keras + perangkat lunak + AI"*).
     13) `[@salinas2026]` `[PDF]` (2026) — *LIME* inventori *barcode* + *spreadsheet* awan otomatis.
     14) `[@denovya2026]` `[PDF]` (2026) — Inventori laboratorium kimia web memakai model *Prototype*.
   - *(Opsional pembanding metodologi pengujian: `[@mahendra2022]` / `[@fachrimunandar2025]` dibahas di Tinjauan Literatur §4.8 dan disinggung sebagai rujukan metode evaluasi).*

2. **Matriks Fitur SOTA (Penelitian Terdahulu + Vendor Pembanding vs Penelitian Ini)**:
   - Kolom fitur kunci (`✓`/`✗`/`Parsial`):
     1. Alur Sampel *End-to-End* (Register→LHU)
     2. Impor CSV GC Multi-Injeksi + Arsip *Raw CSV* (ALCOA+)
     3. Modul QMS SNI ISO/IEC 17025:2017 Terintegrasi
     4. Inventori FEFO + *Barcode*/RFID + Asisten AI *Offline-Fallback*
     5. Skalabilitas Biaya CV→*Enterprise* (H2/Oracle, Tanpa Biaya/Kursi)
     6. Autentikasi LDAP & Aset Statis Luring (*Intranet-Ready*)
     7. Evaluasi Fungsional + SUS + TAT

3. **Pernyataan Kebaruan (*Novelty Statement*)**:
   - Menegaskan posisi unik penelitian: penelitian ini tidak sekadar membangun portal pencatatan sampel generik (`saputra2020`, `wibisono2023`), repositori dokumen pasif (`azzumar2021`), atau pelaporan GC berbasis perangkat lunak berlisensi proprietari (`soi2020`), melainkan **menyatukan *parser* keluaran CSV kromatografi gas multi-injeksi (`LimsGcReader`, `LimsGcRun`, hierarki `GAS-COMP`, penanda `Manual Mod.`, dan batas `LimsSpecTitik`) yang menyimpan berkas mentah baca-saja sesuai ALCOA+ ke dalam LIMS modular lima modul (Sampel, QMS ISO/IEC 17025:2017, *Manpower*, *Maintenance*, dan *Inventory* FEFO/RFID/AI) yang dapat berjalan luring dengan pilihan basis data ringan hingga *enterprise* tanpa biaya lisensi per pengguna**.

---

### Bagian 6 — Lokasi Penelitian (`05-lokasi.md`) — ±1 halaman

- **Pernyataan Lokasi Anonim Baku** (wajib persis aturan anonimisasi):
  > **"Laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang, Kalimantan Timur."**
- **Profil Singkat Objek Tanpa Identitas Terlarang**:
  - Laboratorium pengujian dan kalibrasi terakreditasi SNI ISO/IEC 17025:2017 yang mendukung pengendalian mutu proses pengolahan LNG, analisis komposisi gas alam/LNG menggunakan instrumen kromatografi gas (GC), pemantauan pelumas dan air proses, manajemen 193 *bomb cylinder* bertekanan, serta pelayanan permintaan uji rutin dan non-rutin dari departemen Operasi, Teknik, Pemeliharaan, dan Rantai Pasok.
- **Alasan Pemilihan Lokasi**:
  1. Mempunyai kebutuhan nyata integrasi instrumen GC multi-injeksi dan penggantian sistem tiket terputus (`PODS`) yang terdokumentasi dalam rapat perencanaan 20 Agustus 2026 dan Survei Kepuasan Pelanggan 2025 (59 responden; 45% umpan balik korektif).
  2. Penulis berperan sebagai pengembang utama aplikasi LIMS selama masa kerja praktik/penelitian (3 Agustus – 30 November 2026) sehingga memiliki akses langsung terhadap skenario uji nyata, berkas CSV GC teranonimkan, serta umpan balik analis dan supervisor untuk evaluasi *Prototyping*, *Black-box*, SUS, dan TAT.

---

### Bagian 7 — Jadwal Penelitian (`06-jadwal.md`) — ±1 halaman

- **Format Tabel Panduan TA STITEK**: Kolom `No | Deskripsi Kegiatan | Agustus (1–4) | September (1–4) | Oktober (1–4) | November (1–4)` untuk periode **3 Agustus – 30 November 2026**, dengan sel periode aktif diarsir **abu-abu** (`#D9D9D9`), spasi 1 di dalam tabel.
- **10 Butir Kegiatan** (diselaraskan dengan `PROMPT-EKSEKUSI.md` §10 item 8 dan dibuktikan lewat kronologi git §1.3):
  1. Studi literatur & observasi sistem lama (`PODS`, survei CSAT, rapat kebutuhan) — *Agt M1–M2*
  2. Analisis kebutuhan & pemodelan basis data/alur GC (`GAS-COMP`, Oracle XE) — *Agt M2–M3*
  3. Perancangan prototipe antarmuka & arsitektur 5 modul — *Agt M3–M4*
  4. Implementasi modul utama (Sampel/GC CSV `LimsGcReader`, QMS, *Manpower*, *Maintenance*, *Inventory* FEFO/RFID/AI) — *Agt M4 – Okt M2*
  5. Evaluasi prototipe bersama pengguna & iterasi perbaikan (*Prototyping*) — *Sep M2 – Okt M4*
  6. Pengujian fungsional (*Black-box testing* & verifikasi 67 kelas uji otomatis) — *Okt M3 – Nov M1*
  7. Pengujian kegunaan (*System Usability Scale*/SUS) & pengukuran komparatif TAT/galat transkripsi — *Nov M1 – Nov M2*
  8. Analisis hasil pengujian & evaluasi ketercapaian tujuan — *Nov M2 – Nov M3*
  9. Penyusunan naskah proposal & laporan hasil penelitian — *Nov M1 – Nov M4*
  10. Seminar hasil / pengajuan proposal Tugas Akhir — *Nov M4*

---

### Bagian 8 — Daftar Pustaka (Otomatis oleh `build_proposal.py`) — ±3–4 halaman

- Seluruh **46 referensi terverifikasi** di `referensi/terverifikasi.json` akan diurutkan otomatis oleh `proposal/build_proposal.py` berdasarkan urutan kemunculan pertama penanda kunci sitasi pada naskah, diformat menurut gaya **IEEE** spasi 1 (`[1]`, `[2]`, …; judul artikel dalam tanda kutip, nama jurnal/prosiding/buku *italic* Word tanpa asterisk mentah, `vol.`/`no.` konsisten, `[Online]. Available:` + `[Accessed: ...]` untuk tautan daring).
- Komposisi: **42/46 artikel jurnal & prosiding (91,3% ≥ 60%)**, **13 jurnal Sinta (≥ 8)**, seluruhnya terbitan **2017–2026** (dalam rentang 10 tahun terakhir).

---

## 4. Daftar Gambar yang Sudah Disiapkan

Seluruh berkas sumber dan ekspor berada pada `docs/tugas-akhir/proposal/gambar/`. Seluruh PNG telah diekspor dari `.drawio` melalui `draw.io.exe -x -f png -s 2 -b 6` (atau diekstrak *read-only* dari `laporan.zip` untuk logo) dan **telah diperiksa secara visual** melalui `read_file`:

| No | Berkas PNG Target | Sumber / Cara Pembuatan | Lebar Target (Word) | Posisi di Naskah | *Caption* Resmi (Bahasa Indonesia Baku) | Status Visual PNG |
|---|---|---|---|---|---|---|
| **Sampul** | `gambar/logo-stitek.png` | Ekstraksi *read-only* dari `laporan.zip` (`laporan/hasil/gambar/logo-stitek.png`, `395 × 385 px`, `70.214 byte`) | `3,5 cm` | Bagian 1 (`00-judul.md`, Halaman Sampul) | *(Tanpa caption; logo resmi institusi di tengah Halaman Judul sesuai Lampiran-1)* | **Terverifikasi Visual** (tajam, transparan) |
| **Gambar 1** | `gambar/alur-sebelum-sesudah.png` | `gambar/alur-sebelum-sesudah.drawio` (`2230 × 1230 px`, `668.483 byte`) | `14,0 cm` | Bagian 2 (`01-latar-belakang.md` §2.d) | Perbandingan alur pengujian sebelum (*PODS*, *Excel*, dan entri GC manual) dan sesudah penerapan LIMS modular terintegrasi | **Terverifikasi Visual** (bebas tumpang-tindih, tanpa bocoran anonimisasi) |
| **Gambar 2** | `gambar/alur-gc-approval.png` | `gambar/alur-gc-approval.drawio` (`2270 × 1430 px`, `854.351 byte`) | `14,0 cm` | Bagian 4 (`03-tinjauan-literatur.md` §4.3 / §4.5) | Alur teknis impor CSV kromatografi gas multi-injeksi serta mekanisme persetujuan lintas departemen aktual pada kode aplikasi | **Terverifikasi Visual** (alur terbaca jelas, status parsial HR ditandai jujur) |
| **Gambar 3** | `gambar/arsitektur-lims.png` | `gambar/arsitektur-lims.drawio` (`2190 × 1474 px`, `875.059 byte`) | `14,0 cm` | Bagian 4 (`03-tinjauan-literatur.md` §4.7) | Arsitektur berlapis LIMS modular untuk skalabilitas laboratorium skala CV hingga *enterprise* | **Terverifikasi Visual** (4 lapisan sejajar, nol teks terpotong) |
| **Gambar 4** | `gambar/kerangka-pemikiran.png` | `gambar/kerangka-pemikiran.drawio` (`2030 × 1521 px`, `962.292 byte`) | `14,0 cm` | Bagian 4 (`03-tinjauan-literatur.md` §4.9) | Kerangka pemikiran penelitian pengembangan LIMS modular dengan integrasi otomatis data kromatografi gas | **Terverifikasi Visual** (panah antarkontainer diperbaiki dan bersih dari tumpang-tindih judul) |

---

## 5. Catatan Kejujuran (Keterbukaan Teknis, Metodologis, & Batasan Sumber)

Sesuai aturan integritas riset (`SPEC.md` §1.1 & `PROMPT-EKSEKUSI.md` §0), hal-hal berikut wajib disampaikan apa adanya di seluruh naskah proposal dan tidak boleh diklaim selesai atau dikarang:

1. **Fitur Berstatus `Parsial` di Kode Aktual**:
   - **Rantai atasan persetujuan (`N15`)**: integrasi view *Oracle HR* (`POS_REPORT_TO`) dicabut atas instruksi klien pada 26 Agustus 2026 (`HrisPersonelClientBuntu.java:23`). Metode `LimsApprovalMailService.tetapkanAtasan()` kini sengaja mengosongkan identitas atasan dan menurunkan otorisasi persetujuan ke peran `ADMIN`/`MANAGER`/`SUPERVISOR` via `bolehSetujuSample()`.
   - **Hak akses granular & CSRF (`N16`)**: otorisasi bekerja di level halaman (`app_role_page`) dan isolasi pemilik sampel (`tolakUbah` pada 17 jalur `POST`), namun mekanisme tombol `requireAction` / `hasAction` dan proteksi CSRF global (`SecurityConfig.java:46`) belum diaktifkan.
   - **Pemindaian kamera *QuaggaJS* & gerbang RFID (`N17`)**: cetak *barcode* Code128 dan kiosk *self-service* RFID berjalan, tetapi pustaka kamera *QuaggaJS* belum dibundel luring dan rute `/rfid` dialihkan ke kiosk `/inv/self-service` sejak 30 September 2026 (`LimsInvController.java:1359-1363`).
   - **Tautan kompetensi pada alokasi analis (`N18`)**: modul matriks kompetensi QMS dan alokasi analis sudah berjalan masing-masing, tetapi belum terhubung otomatis sebagai peringatan/penapis saat penugasan sampel.
   - **Integrasi instrumen non-GC (`N19`)**: impor multi-format CSV/TXT/XLS/XLSX generik (`LimsResultImporter`) sudah aktif, tetapi konektor serial/TCP langsung atau *parser* khusus instrumen non-GC belum dibuat.
   - **Modul terkunci `/env/*` dan `/library/*` (`N20`)**: pengontrol dan 9 *template* telah lengkap, namun diblokir bawaan oleh `LimsModulKosongFilter` (`lims.modul.env.aktif=false`, `lims.modul.library.aktif=false`).
2. **Fitur Berstatus `Belum` / Direncanakan (`N21`–`N26`)**:
   - Delegasi peran berbatas waktu otomatis saat supervisor cuti (`N21`).
   - *Bulk report* satu putaran 7 titik *stream* gas rutin (`N22`, masih menunggu penetapan master spesifikasi, satuan HHV, dan jadwal resmi lab).
   - Tanda tangan elektronik tersertifikasi (BSrE/PSrE) dan enkripsi PDF anti-sunting pada LHU (`N23`).
   - Adaptor skema **PostgreSQL** terkelola dan isolasi *multi-tenant* SaaS untuk komersialisasi paket *Lite/Pro* (`N24`).
   - Pemutakhiran tumpukan **Spring Boot 2.7.18 / Java 8** (yang sudah melewati masa dukungan sumber terbuka resmi / *EOL*) ke **Spring Boot 3.x / Java 17+** (`N25`).
   - REST API terdokumentasi (OpenAPI) untuk ELN/ERP eksternal dan uji *deployment* `.war` pada server **WebLogic** (`N26`).
3. **Batasan Sumber Pustaka `metadata-only/` (19 dari 46 Entri)**:
   - Untuk 19 referensi yang PDF lengkapnya berbayar atau diblokir proteksi penerbit (`heinle2017`, `bendou2017`, `prabhuvenkatesh2024`, `bsn2018`, `upendra2025`, `koga2024`, `johnsen2017`, `neubert2017`, `grand2019`, `soi2020`, `kaushik2018`, `white2021`, `guru2025`, `asmar2021`, `yuen2025`, `li2024`, `lewis2018`, `valerian2025`, `syahrohim2026`), penulisan di naskah wajib dibatasi secara ketat hanya pada temuan/konsep yang eksplisit tercantum dalam abstrak dan metadata resmi penerbit (`metadata-only/<kunci>.json`).
4. **Data Lapangan yang Belum Diukur (`[BUTUH INPUT]`)**:
   - Nilai TAT sebelum–sesudah, penurunan kesalahan transkripsi riil di lapangan, berita acara uji *Black-box* bersama pengguna, serta skor aktual kuesioner SUS belum tersedia di repositori sehingga ditulis sebagai **rencana evaluasi dan target terukur** (dengan penanda `[BUTUH INPUT: ...]` bila diperlukan lembar pengisian pasca-uji).

---

## 6. Yang Perlu Keputusan (Ditetapkan dengan Asumsi Teraman untuk Fase 8b)

Agar penyusunan naskah (`proposal/naskah/*.md`) dan kompilasi `Proposal_TA_Belva_202312066.docx` berjalan langsung tanpa terhenti:

1. **Judul Utama Proposal**: Ditetapkan **Kandidat 1** (*Integrasi Otomatis Data Kromatografi Gas pada Laboratory Information Management System Modular Skala CV hingga Enterprise untuk Menekan Kesalahan Transkripsi* — **19 kata**, skor tertinggi 19,5/20), dengan Alternatif 1 (Inventori, 19 kata) dan Alternatif 2 (*Approval* LDAP, 17 kata) tetap disajikan di tabel Halaman 2 (`00-judul.md`).
2. **Jumlah Referensi dalam Naskah**: Seluruh **46 referensi terverifikasi** di `referensi/terverifikasi.json` akan disitasi secara merata dan relevan di `01-latar-belakang.md`, `02-tujuan.md`, `03-tinjauan-literatur.md`, dan `04-sota.md` sehingga target 35–50 sumber terpenuhi (91,3% jurnal/prosiding, 13 jurnal Sinta, paritas dua arah 100%).
3. **Penggunaan Keempat Diagram & Logo**: Keempat diagram `.png` (`alur-sebelum-sesudah.png`, `alur-gc-approval.png`, `arsitektur-lims.png`, `kerangka-pemikiran.png`) dipasang pada lebar `14,0 cm` (muat rapi di area teks `21 - 4 - 3 = 14 cm` kertas A4 margin STITEK), sedangkan `logo-stitek.png` dipasang pada lebar `3,5 cm` di Halaman Sampul berbingkai.
4. **Penandaan Data Pasca-Uji yang Belum Tersedia**: Seluruh angka rencana evaluasi (TAT sesudah, galat transkripsi sesudah, skor SUS pasca-survei) tetap dibiarkan sebagai target terukur atau `[BUTUH INPUT: ...]` (disorot kuning oleh `build_proposal.py`) agar mudah diisi mahasiswa setelah pengambilan data akhir.
