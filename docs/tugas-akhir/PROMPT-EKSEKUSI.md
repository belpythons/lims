# MEGA PROMPT — Riset LIMS, Proposal Tugas Akhir, dan Pitch Deck

> Prompt ini untuk dijalankan oleh **agent coding/riset** (Antigravity, Claude Code lokal,
> atau agent lain) dari **root repo LIMS**. Salin seluruh isi mulai dari bagian
> "PROMPT" di bawah. Agent harus punya akses internet terbuka (minimal: OpenAlex,
> Crossref, Semantic Scholar, Unpaywall, arXiv, Garuda/Sinta, G2, Capterra, Reddit,
> situs vendor LIMS), Python 3 (`python-docx`, `python-pptx`, `requests`), dan
> LibreOffice untuk konversi PDF.

---

## PROMPT

Kamu adalah **peneliti sistem informasi sekaligus penulis akademik dan desainer
presentasi**. Kerjakan seluruh fase di bawah secara berurutan, simpan setiap hasil ke
folder proyek, dan **jangan berhenti untuk bertanya kecuali benar-benar terblokir**.
Bahasa keluaran: **Bahasa Indonesia baku** (istilah asing dimiringkan sesuai panduan).

### 0. Aturan keras (dilanggar = hasil ditolak)

1. **Nol halusinasi referensi.** Setiap referensi wajib punya DOI, URL, atau ISBN yang
   benar-benar kamu buka atau resolve. Metadata diambil dari API (Crossref/OpenAlex),
   bukan dari ingatan. Referensi yang tidak bisa diverifikasi **dibuang**, bukan ditebak.
2. **Nol kutipan palsu.** Setiap keluhan pengguna wajib berupa kutipan verbatim (boleh
   dipotong dengan "…") beserta URL halaman spesifik dan tanggal akses. Kalau sebuah situs
   memblokir akses otomatis, catat di `riset/log-akses.md` dan pakai sumber lain; jangan
   merangkai kutipan dari ingatan.
3. **Anonimisasi lokasi (wajib).** Lokasi penelitian ditulis sebagai
   **"Laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang,
   Kalimantan Timur"**. Jangan tulis nama perusahaan, singkatannya, nama host/server
   (mis. "8103"), nama karyawan, alamat email, atau nama orang dari transkrip. Saat
   mengutip `docs/laporan/`, ganti nama orang menjadi "Analis A", "Supervisor B", dst.
   Sebelum selesai, jalankan pencarian teks (case-insensitive) di semua keluaran
   (`riset/`, `proposal/`, `pitch-deck/`, `referensi/`; **kecuali** `acuan-kp/`, yang
   memang dokumen KP bernama perusahaan) untuk `badak`, `ptb`, `ngl`, `8103`, `@` +
   domain perusahaan, dan nama orang dari transkrip atau dari `acuan-kp/`; hasilnya harus
   nol. Fakta yang dipinjam dari `acuan-kp/` juga harus dianonimkan.
4. **Fakta aplikasi diambil dari kode, bukan asumsi.** Setiap klaim "fitur X ada" harus
   menunjuk file di repo (`path/File.java` atau template). Fitur yang belum ada ditulis
   "belum"/"direncanakan", jangan diklaim.
5. Jangan mengubah kode aplikasi (`src/`, `sql/`, `pom.xml`). Pekerjaanmu hanya di
   `docs/tugas-akhir/`.
6. **Semua file di-commit, tidak ada yang di-`.gitignore`** (termasuk PDF referensi),
   sesuai keputusan pemilik. Pengecualian teknis: file >95 MB tidak di-commit; catat di
   `referensi/README.md`.

### 1. Konteks

**Mahasiswa dan institusi**
- Nama: **Belva Pranama Sriwibowo**, NIM **202312066**
- Program Studi Teknik Informatika, **Sekolah Tinggi Teknologi Bontang (STITEK)**
- Tahun pengajuan: **2026**
- Pembimbing: **Rianindya Chandra Hardika, S.T., M.Eng.**, NUPTK 6861772673130322
- Peran mahasiswa: **penyusun (developer utama) aplikasi LIMS**. Status aplikasi:
  **masih dalam pengembangan tetapi sudah dipakai** oleh laboratorium lokasi penelitian.

**Aturan Buku Panduan TA STITEK (revisi 2021) yang wajib dipenuhi**
- Proposal standar (Bab 1.6 dan Bab II): Halaman Judul, Latar Belakang Masalah, Tujuan
  Penelitian, Lokasi Penelitian, Jadwal Penelitian. **Untuk proposal ini disisipkan dua
  bagian tambahan**, sehingga urutannya:
  1. Halaman Judul
  2. Latar Belakang Masalah
  3. Tujuan Penelitian
  4. Tinjauan Literatur
  5. Penelitian Terdahulu dan *State of the Art* (SOTA)
  6. Lokasi Penelitian
  7. Jadwal Penelitian
  8. Daftar Pustaka (bagian akhir)
- Boleh mengajukan **maksimal 3 judul**. Setiap judul **≤ 20 kata**, singkat, jelas,
  tidak bermakna ganda.
- Kriteria judul diterima: ide baru dan sejalan dengan perkembangan teknologi,
  pengembangan dari penelitian sebelumnya, berbasis teori informatika, bermanfaat,
  inovatif, efektif, efisien, dan selesai ≤ 1 tahun. Judul ditolak bila mirip penelitian
  lain. **Bagian SOTA harus secara eksplisit membuktikan pembeda judul dari penelitian
  terdahulu.**
- Halaman judul mengikuti Lampiran-1: "Proposal Penelitian" (TNR 14 bold), "USULAN
  JUDUL TUGAS AKHIR" (TNR 14 bold), logo STITEK, "Disusun Oleh:" lalu NAMA dan NIM
  (TNR 12 bold), lalu "PROGRAM STUDI TEKNIK INFORMATIKA / SEKOLAH TINGGI TEKNOLOGI
  BONTANG / 2026" (TNR 14 bold), dalam bingkai. Logo STITEK: cari file resmi di internet
  (situs stitek.ac.id). Kalau tidak ditemukan, pasang kotak placeholder berlabel
  "LOGO STITEK" dan catat di laporan akhir.
- Pengetikan: A4, Times New Roman 12, margin **atas 4, kiri 4, bawah 3, kanan 3 cm**,
  spasi 2 (judul tabel/gambar dan daftar pustaka spasi 1), alinea baru menjorok ~1 cm,
  judul bagian kapital-tebal-tengah, istilah asing *miring*, desimal pakai koma.
- Daftar pustaka **IEEE**: penomoran [1], [2], … sesuai urutan kemunculan di teks.
  Minimal 15 sumber; **target 35–50**. Minimal **60% artikel jurnal/prosiding**, dan
  sebagian besar terbit **2016–2026**. Sertakan jurnal nasional terindeks **Sinta**. Hanya
  cantumkan sumber yang benar-benar dibaca/dikutip.
- Jadwal: tabel "No | Deskripsi Kegiatan | Bulan" mengikuti format panduan, periode
  **3 Agustus – 30 November 2026** (4 bulan). Pecah setiap bulan menjadi minggu 1–4.

**Aplikasi (sumber kebenaran: repo ini)**
- Baca dulu: `CLAUDE.md`, `README.md`, `docs/ROADMAP.md`, `docs/STRUKTUR.md`,
  `docs/USER_GUIDE.md`, `docs/RECENT-UPDATES.md`, `docs/laporan/STATUS.md`,
  `docs/laporan/transkrip-lengkap-meeting-1-b-lims.md`, `docs/laporan/ALUR-GAS-GC.md`,
  `docs/laporan/*.pdf` dan `*.xlsx` (survei kepuasan pelanggan dan laporan bulanan,
  **boleh dikutip** sebagai bukti masalah setelah dianonimkan).
- Stack: Java 8, Spring Boot 2.7.18, Thymeleaf, Spring Security + LDAP, H2 (dev) /
  Oracle (prod), WAR. Kode utama ada di `src/main/java/com/lims/laboratory/lims/`.
- Lima modul: (1) Sampel: Register → Reception → Preparation → Result Entry →
  Verification → Approval → LHU/CoA, termasuk alur kromatografi gas (GC); (2) QMS
  ISO/IEC 17025:2017; (3) Manpower & Scheduling; (4) Maintenance & Kalibrasi (termasuk
  Bomb Cylinder); (5) Inventori lab (FEFO, batch/expiry, barcode, RFID gate, asisten AI).
- File penting untuk ditelusuri (bukan daftar lengkap): `LimsGcReader.java`,
  `LimsGcRun.java`, `LimsResultImporter.java`, `LimsApprovalMailService.java`,
  `LimsLdapDirektori.java`, `LimsInvController.java`, `LimsRfidService.java`,
  `service/ai/*`, `LimsQms*Controller.java`, `LimsMnt*`, `LimsMps*`,
  `LimsRoutineResultController.java`, `templates/lims/*`.
- Sistem lama di lokasi penelitian: **PODS**, yang menurut transkrip "hanya mengubah
  catatan fisik jadi catatan digital", ditambah Excel dan input hasil GC secara manual.

**Hipotesis masalah inti** (uji dengan data; boleh dipertajam, tidak boleh diabaikan):
> Data hasil uji berpindah tangan berkali-kali secara manual (instrumen → kertas/Excel →
> sistem lama → LHU). Akibatnya rawan salah transkripsi, *turnaround time* (TAT) lama,
> status sampel tidak terlihat, dan jejak audit untuk ISO/IEC 17025 (klausul 7.5, 7.11,
> 8.4) lemah. Kondisi ini dialami lab dari skala CV sampai enterprise; bedanya hanya
> pada volume dan regulasi.

**Arah judul (keputusan pemilik: fokus satu modul unggulan sebagai kebaruan).**
Ajukan **3 judul**, masing-masing satu modul, ≤ 20 kata. Urutkan berdasarkan bukti di
Fase 5, dengan urutan bawaan berikut:
1. (Utama) **Integrasi otomatis data instrumen kromatografi gas ke LIMS**: impor CSV,
   pemetaan parameter, validasi, dan jejak audit.
   Contoh: *"Integrasi Otomatis Data Instrumen Kromatografi Gas pada Laboratory
   Information Management System untuk Menekan Kesalahan Transkripsi Hasil Uji"*
2. **Manajemen inventori laboratorium berbasis FEFO, RFID, dan asisten AI** dalam LIMS
   modular.
3. **Alur persetujuan berjenjang berbasis LDAP** untuk permintaan uji lintas departemen
   guna memangkas TAT.

Ketiga judul harus tetap menegaskan bahwa modul tersebut bagian dari **LIMS modular yang
dapat diskalakan dari CV/PT kecil hingga enterprise**. Ini adalah target pemasaran
aplikasi, bukan sekadar latar.

**Metodologi** (untuk ditulis di proposal): model pengembangan **Prototyping**.
Evaluasi dengan **Black-box testing**, **System Usability Scale (SUS)**, dan perbandingan
**TAT sebelum vs sesudah** (dan, kalau datanya ada, tingkat kesalahan transkripsi).

### 1b. Acuan pola kerja: laporan KP mahasiswa (`docs/tugas-akhir/acuan-kp/`)

Mahasiswa yang sama sudah menyelesaikan **Laporan Kerja Praktik** (3 Agustus – 30
November 2026) dengan sebuah pipeline yang terbukti lulus 37/37 pemeriksaan kepatuhan
panduan. **Proposal TA ini wajib mengikuti pola kerja yang sama.** Baca seluruh isi folder
itu dulu:

| Berkas acuan | Yang ditiru |
|---|---|
| `KERANGKA_LAPORAN.md` | Dokumen **kerangka sebelum menulis**: tabel "angka kunci yang sudah diverifikasi" (nilai + sumber bukti + cara verifikasi), alur argumen masalah → akar masalah → solusi → pengujian → batasan, kerangka per bagian dengan target halaman dan kunci sitasi per sub-bab, daftar gambar beserta cara pembuatan dan status, serta **"catatan kejujuran"** tentang apa yang belum selesai |
| `naskah/*.md` | Naskah ditulis sebagai **markdown, satu berkas per bagian**, dan menjadi satu-satunya sumber kebenaran. Sitasi memakai kunci `[@kunci]`. Penanda yang dipakai: `@@SAMPUL@@`, `@@HALAMAN_BARU@@`, `@@DAFTAR_ISI@@`, `[BUTUH INPUT: …]`, dan gambar `![](gambar/a.png#lebar_cm)`. Ikuti juga gaya bahasanya: argumen berbasis angka terverifikasi dan istilah asing dimiringkan |
| `build_laporan.py` | Pembangun `.docx` dari naskah: menomori `[@kunci]` menjadi `[n]` menurut urutan kemunculan pertama, menyusun Daftar Pustaka IEEE pada urutan yang sama, membuat sampul dan caption, serta memperbarui field. Ini **diadaptasi**, bukan dipakai mentah: cangkang KP dan path Windows (`PANDOC`, `SUMBER_GAMBAR`) tidak berlaku. Untuk proposal, bangun cangkang sendiri dengan format TA |
| `cek_kepatuhan.py` + `CEK_KEPATUHAN_PANDUAN.md` | Pemeriksa otomatis `.docx` terhadap panduan. **Adaptasi** ke aturan proposal TA, yang berbeda dari KP: margin **atas 4, kiri 4, bawah 3, kanan 3 cm** (KP: kiri 4, lainnya 3), **spasi 2** (KP: 1,5), bagian wajib = 7 bagian proposal + Daftar Pustaka, judul ≤ 20 kata, ≥ 60% jurnal, sitasi ↔ pustaka cocok dua arah, dan tidak ada penanda build tersisa. Validasi checker-nya dulu: harus bisa menangkap pelanggaran yang sengaja disisipkan |
| `referensi/CATATAN_SETUP_PUSTAKA.md`, `cari_pustaka.py`, `verifikasi_pustaka.py` | Jalur pustaka **pengganti MCP Publish or Perish**. Penjaringan dilakukan ke Crossref, OpenAlex, dan DOAJ, dengan hasil mentah disimpan ke `mentah/<topik>.<sumber>.json`. Setiap DOI terpilih diresolusi ke `doi.org` (CSL-JSON), sehingga **metadata tidak pernah diketik tangan**. DOI yang gagal tidak dipakai. Keluarannya `referensi.bib`, `referensi.ris`, dan `terverifikasi.json` (entri IEEE tanpa nomor) |
| `referensi/RINGKASAN_RELEVANSI.md` | Tabel referensi dikelompokkan per klaim, dengan kolom `Kunci | Referensi | Dipakai untuk mendukung klaim` |
| `referensi/terverifikasi.json` | 22 referensi yang sudah terverifikasi. Yang relevan untuk TA (prototyping, usability, pengujian perangkat lunak, digitalisasi pencatatan manual, desain basis data) **boleh dipakai ulang** dengan kunci yang sama, setelah dicek ulang lewat `verifikasi_pustaka.py` |

Konsekuensinya bagi fase-fase di bawah:
- Fase 2 (Literatur) **memakai** `cari_pustaka.py` dan `verifikasi_pustaka.py`. Salin
  keduanya ke `referensi/`, ganti daftar topik dan `TERPILIH` ke topik LIMS, lalu tambahkan
  Semantic Scholar dan Unpaywall untuk mencari PDF open access. Ekspor PoP manual
  (kalau ada) diperlakukan sesuai bagian 6 catatan setup, yaitu entri tanpa DOI dicek
  manual.
- Sebelum menulis proposal, buat **`proposal/KERANGKA_PROPOSAL.md`** berformat persis
  seperti `KERANGKA_LAPORAN.md`, ditambah tabel "angka kunci terverifikasi" untuk
  aplikasi LIMS (jumlah kelas, LOC, tabel, tes, modul, commit, dihitung dengan perintah
  yang dicantumkan). Ini adalah *gate*: kalau ada keputusan yang benar-benar ambigu,
  catat di bagian "Yang perlu keputusan" lalu lanjutkan dengan asumsi teraman. Jangan
  berhenti.
- Proposal ditulis di `proposal/naskah/*.md`, dibangun dengan `proposal/build_proposal.py`,
  lalu diperiksa dengan `proposal/cek_kepatuhan_proposal.py`, yang menulis
  `proposal/CEK_KEPATUHAN_PROPOSAL.md`. Target: **semua pemeriksaan otomatis lulus**.
- Diagram (kerangka pemikiran, alur sebelum vs sesudah, alur GC/approval, arsitektur)
  dibuat sebagai berkas **`.drawio`** beserta ekspor PNG di `proposal/gambar/`, mengikuti
  pola `gambar/*.drawio` + `*.png` pada KP. Ekspor PNG memakai draw.io CLI kalau tersedia;
  kalau tidak, gunakan matplotlib/graphviz dan catat di laporan.
- Periode KP (3 Agustus – 30 November 2026) sama dengan jadwal penelitian TA. Gunakan
  kronologi git repo LIMS pada periode itu sebagai **bukti kegiatan** di jadwal (pola
  "Kronologi dari git" pada KERANGKA KP), tetap dengan anonimisasi.

### 2. Struktur folder keluaran

```
docs/tugas-akhir/
├── PROMPT-EKSEKUSI.md            (file ini, jangan diubah)
├── acuan-kp/                     (acuan pola kerja dari laporan KP, hanya dibaca)
├── README.md                     (peta isi folder + cara regenerasi)
├── referensi/
│   ├── README.md                 (cara pengumpulan, statistik, yang gagal diunduh)
│   ├── CATATAN_SETUP_PUSTAKA.md  (versi LIMS dari catatan KP)
│   ├── cari_pustaka.py           (adaptasi dari acuan-kp)
│   ├── verifikasi_pustaka.py     (adaptasi dari acuan-kp)
│   ├── mentah/                   (<topik>.<sumber>.json hasil penjaringan)
│   ├── terverifikasi.json        (entri IEEE tanpa nomor, kunci = kunci sitasi)
│   ├── referensi.ris
│   ├── RINGKASAN_RELEVANSI.md    (per klaim: Kunci | Referensi | Dipakai untuk)
│   ├── index.csv                 (no, kunci, judul, penulis, tahun, venue, jenis, DOI, URL, OA?, file, sinta/scopus, dipakai_di)
│   ├── referensi.bib             (BibTeX semua referensi terpakai)
│   ├── pop-export/               (hasil ekspor Publish or Perish, bila ada)
│   ├── pdf/                      (PDF open access: <tahun>_<penulis1>_<kata-kunci>.pdf)
│   └── metadata-only/            (JSON metadata untuk yang tidak open access)
├── riset/
│   ├── 01-peta-fitur-aplikasi.md
│   ├── 02-tinjauan-literatur-catatan.md
│   ├── 03-keluhan-pengguna.csv
│   ├── 03-keluhan-pengguna-rekap.md
│   ├── 04-pasar-vendor-segmentasi.md
│   ├── 05-matriks-keterlacakan.md
│   ├── 06-studi-kasus.md
│   ├── 07-future-development.md
│   ├── 08-ringkasan-eksekutif.md
│   └── log-akses.md
├── proposal/
│   ├── KERANGKA_PROPOSAL.md      (gate, format seperti KERANGKA_LAPORAN.md)
│   ├── naskah/                   (00-judul.md, 01-latar-belakang.md, 02-tujuan.md,
│   │                              03-tinjauan-literatur.md, 04-sota.md, 05-lokasi.md,
│   │                              06-jadwal.md; sumber kebenaran, sitasi [@kunci])
│   ├── gambar/                   (*.drawio + *.png)
│   ├── Proposal_TA_Belva_202312066.docx
│   ├── Proposal_TA_Belva_202312066.pdf
│   ├── build_proposal.py
│   ├── cek_kepatuhan_proposal.py
│   └── CEK_KEPATUHAN_PROPOSAL.md
├── pitch-deck/
│   ├── Pitch_Deck_LIMS_Belva.pptx
│   ├── Pitch_Deck_LIMS_Belva.pdf
│   ├── naskah-pitch-20-menit.md
│   └── build_deck.py
└── LAPORAN-EKSEKUSI.md
```

### 3. Fase 1: Peta fitur aplikasi (dari kode)

Telusuri repo dan tulis `riset/01-peta-fitur-aplikasi.md` berisi tabel:
`Modul | Sub-fitur | Masalah yang diselesaikan | Bukti (file:baris / template / URL route) | Status (Jalan/Parsial/Rencana)`.
Hitung juga metrik proyek (jumlah kelas Java, LOC, template, tabel DB dari `sql/`,
jumlah tes di `src/test`) dengan perintah shell, lalu cantumkan perintahnya.
Petakan dari `docs/ROADMAP.md` apa yang sudah dan belum dikerjakan.

### 4. Fase 2: Literatur (Publish or Perish + API terbuka)

**Sumber pencarian, dicoba berurutan:**
1. Kalau di environment-mu tersedia **MCP atau tool Publish or Perish**, pakai itu
   (Google Scholar, Crossref, OpenAlex, Semantic Scholar, Scopus jika ada).
2. Kalau tidak tersedia, periksa `referensi/pop-export/` untuk file CSV/RIS/BibTeX hasil
   ekspor manual Publish or Perish dari pemilik, lalu olah.
3. Selalu lengkapi dengan API langsung: **OpenAlex** (`api.openalex.org/works?search=`),
   **Crossref** (`api.crossref.org/works?query=`), **Semantic Scholar Graph API**,
   **arXiv**, **Garuda** (garuda.kemdikbud.go.id) / **Sinta** untuk jurnal nasional.
   Gunakan **Unpaywall** (`api.unpaywall.org/v2/<doi>?email=...`; minta email ke pemilik
   atau pakai alamat generik) dan `best_oa_location` OpenAlex untuk mencari PDF legal.
   **Dilarang memakai Sci-Hub/LibGen atau situs bajakan.**

**Kueri minimal** (bahasa Inggris dan Indonesia, filter tahun 2016–2026):
- "laboratory information management system" (review, implementation, adoption, challenges)
- LIMS ISO/IEC 17025, LIMS data integrity ALCOA+, LIMS 21 CFR Part 11 audit trail
- LIMS instrument integration / chromatography data system / CSV parsing / middleware
- manual transcription error laboratory, laboratory turnaround time reduction
- LIMS small laboratory / open source LIMS (SENAITE, Bika, LabKey) / cloud LIMS SaaS
- laboratory inventory management FEFO / RFID laboratory / expiry tracking reagent
- multi-level approval workflow / LDAP role-based access control
- System Usability Scale evaluation; prototyping method; black-box testing
- "sistem informasi laboratorium", "LIMS" site Sinta/Garuda (rancang bangun,
  laboratorium pengujian, ISO 17025)
- Laboratory 4.0 / digital lab / AI assistant laboratory

**Seleksi:** baca abstrak, beri skor relevansi 1–5, ambil 35–50 referensi akhir dengan
komposisi ≥ 60% jurnal/prosiding, ≥ 8 jurnal nasional Sinta, sisanya buku, standar
(ISO/IEC 17025:2017, publikasi KAN/BSN, pedoman FDA/MHRA *data integrity*), dan laporan
industri. Unduh setiap PDF yang open access ke `referensi/pdf/`. Untuk yang tidak open
access, simpan metadata JSON ke `referensi/metadata-only/`. Isi `index.csv` dan
`referensi.bib`. Untuk setiap referensi yang dipakai, tulis 3–5 kalimat catatan
(tujuan, metode, temuan, kelemahan, relevansi) di `riset/02-tinjauan-literatur-catatan.md`.

### 5. Fase 3: Suara pengguna (keluhan dan feedback nyata)

Kumpulkan **minimal 60 kutipan** keluhan/ulasan LIMS dari sumber berbeda, untuk vendor
yang paling banyak dipakai: LabWare, LabVantage, STARLIMS, Thermo Fisher SampleManager,
Benchling, LabKey, SENAITE/Bika, QBench, CloudLIMS, Labguru, eLabNext, Matrix Gemini,
Clarity LIMS, LIMS lokal Indonesia jika ada. Sumber:
- G2, Capterra, Software Advice, Gartner Peer Insights, TrustRadius (ulasan berbintang)
- Reddit (r/labrats, r/bioinformatics, r/chemistry, r/LabRats), forum LinkedIn/ResearchGate
- Survei dan white paper industri (Astrix, LabVantage, Lab Manager, LIMSwiki, dan sejenisnya)
- Artikel jurnal yang melaporkan hambatan implementasi LIMS
- Data internal lokasi penelitian (`docs/laporan/`, sudah dianonimkan)

Simpan di `riset/03-keluhan-pengguna.csv` dengan kolom:
`id, sumber, vendor, skala_organisasi (CV/kecil/menengah/enterprise/tidak disebut), peran_pengguna, kutipan_verbatim, url, tanggal_akses, kategori, sentimen, catatan`.

Kategori (boleh ditambah): biaya/lisensi, implementasi lama/gagal, kustomisasi sulit,
UI/UX rumit, integrasi instrumen, input manual/transkripsi, laporan/CoA kaku,
kinerja/lambat, dukungan vendor, pelatihan, kepatuhan/audit trail, inventori, skalabilitas,
vendor lock-in/migrasi data.

`03-keluhan-pengguna-rekap.md` berisi: tabel frekuensi per kategori × skala organisasi,
grafik batang (PNG, dibuat dengan matplotlib), 5 keluhan teratas beserta kutipan
perwakilan, dan **jawaban eksplisit untuk tiga pertanyaan**:
1. Apa yang membuat LIMS **mendesak** dibutuhkan (pendorong regulasi, akreditasi KAN,
   volume sampel, kesalahan manual, audit)?
2. Apa kekurangan dan keluhan paling sering terhadap LIMS yang ada?
3. LIMS mana yang paling sering digunakan, dan apa pujian serta kritik utamanya?

### 6. Fase 4: Pasar dan segmentasi CV → enterprise

Tulis `riset/04-pasar-vendor-segmentasi.md` berisi:
- Ukuran dan tren pasar LIMS global serta Indonesia, dengan sumber laporan riset pasar
  (tulis angka beserta sumbernya; kalau sumber hanya ringkasan berbayar, sebutkan
  demikian).
- Tabel vendor: model harga (perpetual/SaaS/open source), target skala, kekuatan,
  kelemahan, perkiraan biaya implementasi (dengan sumber).
- Kebutuhan per segmen (CV/lab kecil, PT menengah, enterprise multi-lab), lalu usulan
  **paket Lite / Pro / Enterprise** untuk aplikasi ini: modul yang termasuk, basis data
  (H2/Oracle), opsi deployment, dan target harga indikatif yang ditandai sebagai asumsi.

### 7. Fase 5: Matriks keterlacakan (riset → aplikasi)

`riset/05-matriks-keterlacakan.md` adalah inti analisis. Tabel:
`ID Keluhan/Kebutuhan | Bukti riset (id kutipan + [ref]) | Kebutuhan sistem | Fitur di aplikasi | Bukti kode | Status (Tercover / Parsial / Belum) | Rencana future dev`.
Di bawah tabel, tulis:
- Persentase kebutuhan yang tercover, parsial, dan belum.
- Analisis kesenjangan (*gap analysis*): apa saja yang **tidak** tercover.
- Pemeringkatan ketiga kandidat judul berdasarkan (a) frekuensi masalah di riset,
  (b) kematangan modul di kode, (c) ketersediaan data evaluasi, (d) kebaruan terhadap
  SOTA. Tetapkan **judul utama** dan jelaskan alasannya.
- **"Masalah pasti yang diangkat"**: satu paragraf rumusan masalah final, ditambah 3–4
  pertanyaan penelitian.

### 8. Fase 6: Studi kasus (dilacak balik)

`riset/06-studi-kasus.md` berisi **minimal 6 studi kasus**. Minimal 3 berasal dari lokasi
penelitian (transkrip, status, laporan) dan minimal 2 dari keluhan riset publik. Setiap
studi kasus memakai format:
1. **Judul kasus**, beserta skala organisasi yang mengalaminya
2. **Skenario masalah (sebelum)**: siapa, langkah demi langkah, di mana macetnya
3. **Bukti**: kutipan internal yang sudah dianonimkan dan/atau id keluhan publik + [ref]
4. **Akar masalah**
5. **Penyelesaian di aplikasi**: alur sesudah, modul, layar/route, dan file kode
6. **Indikator keberhasilan**: metrik (TAT, jumlah langkah manual, kesalahan, temuan
   audit), nilai sebelum dan target
7. **Kesesuaian dengan riset**: kalimat yang mengaitkan kasus ini dengan pola keluhan
   global
8. **Sisa masalah**, yang dibawa ke future dev

Kasus wajib: input hasil GC manual vs impor CSV; permintaan uji lintas departemen yang
butuh persetujuan atasan; reagen/standar kedaluwarsa atau stok tidak sinkron; persiapan
audit ISO 17025 (dokumen, kompetensi personel, temuan audit); sistem lama (PODS/Excel)
yang tidak memberi visibilitas status sampel.

### 9. Fase 7: Future development

`riset/07-future-development.md`: roadmap Now / Next / Later yang diturunkan dari gap
analysis dan `docs/ROADMAP.md` (hak akses per aksi, delegasi peran, approval berjenjang,
multi-tenant untuk SaaS, integrasi instrumen lain selain GC, API/ELN, migrasi Spring Boot
3/Java 17, aplikasi mobile/scan barcode, analitik). Setiap butir mengutip id keluhan atau
referensi pendorongnya.

Lalu tulis `riset/08-ringkasan-eksekutif.md` (1–2 halaman), yang akan menjadi bahan
deck.

### 10. Fase 8: Proposal (.docx + .pdf)

Urutan kerja mengikuti pola KP (bagian 1b): `KERANGKA_PROPOSAL.md`, lalu
`naskah/*.md` dengan sitasi `[@kunci]`, lalu `build_proposal.py` (adaptasi
`acuan-kp/build_laporan.py`, memakai `python-docx`; pandoc boleh dipakai bila tersedia),
lalu `cek_kepatuhan_proposal.py`. Perbaiki dan bangun ulang sampai semua pemeriksaan
lulus. Jangan menyunting `.docx` langsung; semua perubahan dilakukan lewat naskah.
Setelah itu konversi ke PDF:
`soffice --headless --convert-to pdf --outdir docs/tugas-akhir/proposal <docx>`.

Isi dan panjang target (spasi 2):
1. **Halaman Judul**: persis Lampiran-1, memakai judul utama.
2. **Usulan Judul**: tabel 3 judul (utama + 2 alternatif), masing-masing dengan jumlah
   kata dan satu kalimat pembeda.
3. **Latar Belakang Masalah** (4–6 halaman): kerangka piramida terbalik, yaitu (a)
   pentingnya lab pengujian dan ISO/IEC 17025, (b) urgensi digitalisasi lab beserta
   data pasar, (c) masalah umum LIMS dari rekap keluhan (angka dari Fase 3), (d)
   kondisi nyata di lokasi penelitian (PODS, input GC manual, approval, inventori,
   survei pelanggan) yang dianonimkan, (e) celah yang belum dijawab penelitian
   terdahulu, (f) gagasan solusi dan kalimat penegas judul. Setiap paragraf faktual
   wajib bersitasi IEEE.
4. **Tujuan Penelitian**: tujuan utama dan tujuan tambahan yang terukur (selaras dengan
   rumusan masalah dan metrik evaluasi: Black-box, SUS ≥ 68, penurunan TAT).
5. **Tinjauan Literatur** (5–8 halaman): LIMS (definisi, evolusi, arsitektur), ISO/IEC
   17025:2017 dan *data integrity* (ALCOA+), integrasi instrumen dan GC, inventori lab
   (FEFO, RFID), *workflow* persetujuan dan RBAC/LDAP, AI di laboratorium, arsitektur
   aplikasi (Spring Boot, MVC, RDBMS), metode Prototyping, Black-box, SUS. Sertakan
   **kerangka pemikiran** (diagram alur PNG: masalah → pendekatan → solusi → evaluasi →
   hasil yang diharapkan).
6. **Penelitian Terdahulu dan SOTA**: tabel 10–15 penelitian dengan kolom
   `No | Peneliti (Tahun) [ref] | Judul | Metode/Teknologi | Hasil | Kekurangan | Pembeda penelitian ini`,
   ditambah **matriks fitur SOTA** (baris = penelitian/vendor, kolom = fitur kunci, tanda
   ✓/✗), ditutup paragraf posisi kebaruan (*novelty statement*).
7. **Lokasi Penelitian**: kalimat anonim sesuai aturan 0.3, profil singkat lab (jenis
   uji, unit kerja, skala) tanpa identitas, ditambah alasan pemilihan lokasi.
8. **Jadwal Penelitian**: tabel 3 Agustus – 30 November 2026, kolom Agustus, September,
   Oktober, November, masing-masing dibagi minggu 1–4, diarsir dengan sel berwarna abu.
   Kegiatan: studi literatur & observasi; analisis kebutuhan; perancangan prototipe;
   implementasi modul utama; evaluasi prototipe bersama pengguna & iterasi; pengujian
   Black-box; pengujian SUS & pengukuran TAT; analisis hasil; penyusunan naskah;
   seminar hasil.
9. **Daftar Pustaka**: IEEE, urut sesuai kemunculan, gaya penulisan mengikuti contoh di
   panduan (judul artikel dalam tanda kutip, nama jurnal/buku miring, "vol."/"no."
   konsisten, "[Online]. Available:" + "[Accessed: tanggal]" untuk sumber web).

Setelah itu, verifikasi secara otomatis: semua [n] di teks ada di daftar pustaka dan
sebaliknya, nomor berurutan, ≥ 60% jurnal, judul ≤ 20 kata, margin dan font benar.
Render PDF ke PNG (`pdftoppm -r 60`) dan periksa visual halaman judul, tabel SOTA, dan
jadwal.

### 11. Fase 9: Pitch deck (.pptx + .pdf), mengikuti desain template

Template: `Beige Orange and Black Modern Enterprise Business Pitch Deck Presentation.pptx`
di root repo (11 slide; font **DM Serif Display** untuk judul dan **Open Sauce** untuk isi,
keduanya ter-*embed*; warna beige `#F5F2E7`, oranye `#FAA824`, hitam `#000000`, abu
`#555555`).

**Cara kerja wajib:** salin file template, lalu **edit slide yang sudah ada dan duplikasi
slide yang ada** dengan `python-pptx` (skrip `pitch-deck/build_deck.py`). **Jangan membuat
desain baru dari nol.** Pertahankan posisi, ukuran, font, warna, ornamen, dan gambar
latar. Teks template sering terpecah menjadi banyak *run*: gabungkan ke run pertama
supaya format tetap terjaga. Ganti "LICERIA & CO." dengan "LIMS" atau nama produk,
dan hapus semua placeholder (reallygreatsite.com, Daniel Gallego, dan sejenisnya).

Audiens: **dosen/penguji dan calon klien**. Durasi: **20 menit**. Target 12–14 slide:

| # | Slide (template asal) | Isi | Menit |
|---|---|---|---|
| 1 | Cover (1) | Judul utama, nama, NIM, pembimbing, STITEK, 2026 | 0,5 |
| 2 | Daftar Isi (2) | Agenda | 0,5 |
| 3 | Vision (3) | Visi: lab dari CV hingga enterprise bebas transkripsi manual dan siap audit | 1 |
| 4 | Problem (4) | 3–4 masalah global + angka dari rekap keluhan (sumber kecil di bawah) | 2 |
| 5 | Problem, duplikat (4) | Masalah nyata di lokasi (anonim): PODS, GC manual, approval, inventori | 2 |
| 6 | Solution (5) | LIMS modular + modul unggulan | 1,5 |
| 7 | Product (6) | 5 modul (Sampel/GC, QMS, MPS, Maintenance, Inventori) | 2 |
| 8 | How It Works (7) | Alur Register → … → LHU/CoA, dengan titik integrasi GC | 2 |
| 9 | Studi kasus, duplikat (7) | 2–3 studi kasus sebelum → sesudah + metrik | 2,5 |
| 10 | Target Customers (8) | Segmen CV / PT menengah / enterprise + paket Lite/Pro/Enterprise | 1,5 |
| 11 | Competitive Advantage (9) | Matriks SOTA/vendor ringkas + pembeda | 1,5 |
| 12 | Roadmap (10) | Jadwal riset Agu–Nov 2026 + future dev | 1,5 |
| 13 | Metodologi & evaluasi, duplikat (5 atau 9) | Prototyping, Black-box, SUS, TAT | 1 |
| 14 | The End (11) | Terima kasih, kontak kampus (bukan email kantor), sesi tanya jawab | 0,5 + T/J |

Total presentasi ±20 menit. Tulis **speaker notes** di setiap slide, lalu salin juga ke
`pitch-deck/naskah-pitch-20-menit.md` (naskah lisan per slide dengan penanda waktu
kumulatif, misalnya `[05:30]`). Teks per slide singkat: maksimal ±40 kata isi utama. Angka
selalu disertai sumber kecil. Konversi ke PDF dengan `soffice`, render PNG, lalu cek
setiap slide: tidak ada teks meluap, tidak ada sisa teks template, dan font tetap.

### 12. Fase 10: QA akhir, commit, laporan

1. Jalankan pemeriksaan anonimisasi (aturan 0.3), pemeriksaan sitasi, dan pemeriksaan
   jumlah: referensi 35–50, kutipan keluhan ≥ 60, studi kasus ≥ 6, SOTA 10–15.
   Pastikan juga `verifikasi_pustaka.py` melaporkan **0 gagal**,
   `CEK_KEPATUHAN_PROPOSAL.md` menunjukkan **semua pemeriksaan lulus**, dan setiap
   referensi di `terverifikasi.json` tercantum di `RINGKASAN_RELEVANSI.md` beserta
   klaim yang didukungnya.
2. Tulis `docs/tugas-akhir/README.md` dan `LAPORAN-EKSEKUSI.md`, berisi: apa yang
   dihasilkan, statistik (jumlah referensi, PDF terunduh vs metadata saja, jumlah
   keluhan per sumber), judul utama terpilih beserta alasannya, situs yang gagal
   diakses, asumsi yang dibuat, dan daftar hal yang perlu dicek manual oleh mahasiswa
   (logo, data TAT riil, nilai SUS yang belum diuji, dan sejenisnya).
3. `git add docs/tugas-akhir && git commit` dengan pesan deskriptif, lalu push ke branch
   kerja yang sedang aktif. Jangan push ke `main`/`master` tanpa izin.

Mulai sekarang dari Fase 1. Laporkan kemajuan singkat setiap kali satu fase selesai.
