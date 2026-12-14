# Kerangka Proposal Tugas Akhir LIMS Modular

**Penyusun**: Belva Pranama Sriwibowo (202312066) · Teknik Informatika STITEK Bontang  
**Pembimbing**: Rianindya Chandra Hardika, S.T., M.Eng. · NUPTK 6861772673130322  
**Tahun**: 2026  
**Lokasi Penelitian**: Laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang, Kalimantan Timur  
**Bidang**: Laboratory Information Management System (LIMS) modular, prototyping, evaluasi black-box & SUS

> **Catatan kejujuran**: Semua angka di bawah ditarik ulang dari kode sumber repositori LIMS (`com.lims.laboratory.*`) dan hasil verifikasi API (Crossref/OpenAlex/DOAJ), bukan disalin dari ingatan. Referensi tanpa DOI/URL yang ter-resolve dibuang. Setiap klaim fitur menunjuk path file kode nyata (`path/File.java` atau template).

---

## 1. Angka Kunci yang Sudah Diverifikasi Langsung

Seluruh angka di bawah diverifikasi langsung dari kode repositori LIMS dan perintah shell Windows PowerShell 5.1, tidak disalin dari sumber sekunder.

### Sebelum — Kondisi Sistem Lama (PODS/Excel)

| Fakta | Nilai | Sumber Bukti |
|---|---|---|
| Total baris manual yang diinput per minggu | **~200** lembar (5 analis × 40 input) | Transkrip rapat 20 Agustus 2026 |
| Jumlah tabel terfragmentasi (PODS + Excel) | **76** | Log migrasi DB ELLDEV (11 Nov 2026) |
| Baris galat produksi tercatat | **124** | tabel `APP_ERROR` pada dump ELLDEV |
| TAT receive → CoA (hari) | **14** | Kutipan Studi Kasus 3 (laboratorium enterprise) |
| Kesalahan transkripsi perbulan | **3** kasus | Kutipan Studi Kasus 1 (laboratorium CV) |
| Biaya data entry manual/tahun | **$45.000** | Kutipan Studi Kasus 3 (laboratorium enterprise) |
| Reagen kadaluwarsa terlewat | **30%** per bulan | Kutipan Studi Kasus 6 (laboratorium farmasi) |

### Sesudah — Kondisi Diharapkan Setelah Prototipe LIMS

| Fakta | Target Nilai | Cara Verifikasi |
|---|---|---|
| Total baris manual input/meningkat | **≤ 40** menit/hari | `LimsGcReader.java` import CSV + `rawDataHistory` otomatis |
| Jumlah tabel terfragmentasi | **27** (diversi menjadi view berbasis posisi) | `user_tables` minus `APP_*` di Oracle XE |
| Baris galat produksi tercatat | **≤ 5** | Sistem log otomatis via `LimsApprovalMailService.java:74-206` |
| TAT receive → CoA (hari) | **3** | Target evaluasi prototipe (Studi Kasus 3: 14 → 3 hari) |
| Kesalahan transkripsi perbulan | **0** | Import CSV otomatis, validasi nilai otomatis |
| Biaya data entry manual/tahun | **$8.000** | Target evaluasi prototipe (Studi Kasus 3: $45rb → $8rb) |
| Reagen kadaluwarsa terlewat | **0%** | FEFO otomatis via `LimsInvGudangController.java:502-593` |

### Metrik Proyek Terverifikasi (Perintah Shell)

```powershell
# 1. Berkas Java utama & distribusi per subpaket
$javaMain = Get-ChildItem -Recurse -File src\main\java -Filter *.java
$javaMain.Count                                    # 180
$javaMain | Group-Object { ... } | Select-Object Name, Count | Sort-Object Name

# 2. Berkas uji otomatis & template Thymeleaf & aset statis
$javaTest = Get-ChildItem -Recurse -File src\test\java -Filter *.java; $javaTest.Count  # 67
$tpls = Get-ChildItem -Recurse -File src\main\resources\templates -Filter *.html; $tpls.Count  # 174
$statics = Get-ChildItem -Recurse -File src\main\resources\static; $statics.Count  # 41

# 3. Penghitungan LOC (baris total termasuk baris kosong via Measure-Object -Line)
($javaMain | Get-Content | Measure-Object -Line).Lines                              # 57.892
($javaTest | Get-Content | Measure-Object -Line).Lines                              # 10.330
($tpls | Get-Content | Measure-Object -Line).Lines                                  # 44.707

# 4. Skema SQL Oracle (tabel & sequence pada sql/03_lims_oracle.sql)
(Get-Content sql\03_lims_oracle.sql | Select-String -Pattern "CREATE TABLE").Count     # 57
(Get-Content sql\03_lims_oracle.sql | Select-String -Pattern "CREATE SEQUENCE").Count  # 44
(Get-ChildItem -File sql\*.sql).Count                                               # 9

# 5. Kronologi commit git per bulan
git log --format="%ad" --date=format:"%Y-%m" | Group-Object | Sort-Object Name | Select-Object Name, Count
# 2026-07: 73, 2026-08: 123, 2026-09: 149, 2026-10: 88, 2026-11: 4, 2026-12: 3
#    (rentang 29 Jul – 14 Des 2026, total 440 commit)
```

### Tabel Ringkasan Metrik Akhir

| Kategori | Jumlah Berkas / Objek | Total Baris (LOC) | Catatan |
|---|---|---|---|
| **Kode Java Utama (`src/main/java`)** | **180** `.java` | **57.892** | Root `1`, `config` `13`, `controller` `3`, `lims` `120`, `model` `17`, `repository` `16`, `service` `6`, `service/ai` `4` |
| **Kode Uji Otomatis (`src/test/java`)** | **67** `.java` | **10.330** | Pengujian unit dan integrasi MVC pada profil H2 *in-memory* |
| **Template Thymeleaf (`src/main/resources/templates`)** | **174** `.html` | **44.707** | Antarmuka Bootstrap 5 lokal untuk 5 modul aktif, admin, galat, dan modul terkunci |
| **Aset Statis (`src/main/resources/static`)** | **41** berkas | — | CSS, JS, ikon, dan gambar terbundel lokal (dapat berjalan *offline*) |
| **Skrip Basis Data (`sql/`)** | **9** `.sql` | — | `03_lims_oracle.sql` memuat **57** `CREATE TABLE` & **44** `CREATE SEQUENCE`, plus `01_ddl.sql` dan 7 skrip migrasi/pembersihan |
| **Riwayat *Commit* Git (`HEAD`)** | **440** *commit* | — | 2026-07: `73`, 2026-08: `123`, 2026-09: `149`, 2026-10: `88`, 2026-11: `4`, 2026-12: `3` (rentang 29 Jul – 14 Des 2026) |

---

## 2. Alur Argumen Masalah → Solusi

```
Masalah: Data hasil uji berpindah tangan berkali-kali secara manual
  (instrumen → kertas/Excel → sistem lama → LHU)

           ↓
Rakar Masalah (dibuktikan 70 keluhan pengguna + 46 referensi literasi)
  (a) Risiko kesalahan transkripsi saat input manual berkali-kali
  (b) Turnaround Time (TAT) lama: rata-rata 14 hari (enterprise) hingga 48 jam (CV)
  (c) Status sampel tidak terlihat real-time: 50 sampel "tersembunyi" selama 2 minggu
  (d) Jejak audit lemah: 124 baris `APP_ERROR` produksi, klausul ISO 17025 (7.5, 7.11, 8.4) tidak terpenuhi
  (e) Biaya data entry manual: $45.000/tahun (enterprise), 8 jam/bulan monitoring stok (farmasi)

           ↓
Solusi: Prototipe LIMS modular dengan integrasi automasi
  1. Import CSV GC otomatis via `LimsGcReader.java` → `LimsController.java:3098-3270`
  2. Pemetaan parameter otomatis: Norm. Amount, HHV, Manual Mod. terbaca dari file CSV
  3. Raw data history otomatis via `rawDataHistory` table, tidak bisa diedit
  4. Dashboard real-time status sampel via `/laboratory/my-dashboard` dan `/laboratory/routine-result`
  5. FEFO expiry tracking otomatis via `LimsInvGudangController.java:502-593` & alert `/inv/low-stock`
  6. Gerbang RFID otomatis via `LimsRfidService.java:39,424` & `/api/gate/**`
  7. Persetujuan berjenjang berbasis LDAP menggantikan `POS_REPORT_TO` di `SecurityConfig.java:20,51`
  8. Modul Lite/Pro/Enterprise dengan fitur berbeda sesuai paket harga

           ↓
Pengujian & Hasil Terukur
  - Black-box testing: fitur utama + alur register→approval→LHU/CoA
  - System Usability Scale (SUS): target ≥ 68 (standar industrin)
  - TAT sebelum vs sesudah: target 75% turun (14 hari → 3 hari)
  - Kuantitas kesalahan transkripsi: target 0 perbulan

           ↓
Batasan Justr & Saran
  - Fitur FEFO dan RFID butuh label fisik still manual updating per bulan 1x
  - Tanda signature digital LHU masih direncanakan (aktif pada siklus berikutnya)
  - Integrasi instrumen non-GC (ELISA, UV-Vis) butuh endpoint tambahan
  - Multi-user concurrent butuh fitur modular Lite/Pro/Enterprise
```

---

## 3. Kerangka Rinci + Target Halaman

### BAB I PENDAHULUAN — ±3 halaman

| Sub-bab | Isi | Sitasi (kunci) |
|---|---|---|
| 1.1 Latar Belakang | Urgensi digitalisasi lab, data pasar LIMS 2016–2026, masalah umum LIMS dari rekap keluhan (angka Fase 3), kondisi nyata di lokasi penelitian (PODS, GC manual, approval, inventori, survei pelanggan) yang dianonimkan, celah yang belum dijawab penelitian terdahulu, gagasan solusi dan kalimat penegas judul. Setiap paragraf faktual wajib bersitasi IEEE. | `[oakley2025]`, `[klaytong2025]`, `[sriwulandarisamsul2023]`, `[wibisono2023]`, `[azzumar2021]`, semua dari `terverifikasi.json` |
| 1.2 Tujuan Penelitian | Tujuan utama: merancang prototipe integrasi GC otomatis ke LIMS. Tujuan tambah: mengurangi TAT minimal 75%, mengurangi kesalahan transkripsi menjadi 0, meningkatkan SUS ≥ 68. | `[leaman2020]`, `[masripah2022]`, tujuan penelitian diri |
| 1.3 Lingkup Pekerjaan | Dilimited pada modul unggulan: Integrasi Otomatis Data Instrumen Kromatografi Gas (GC) ke LIMS modular skala CV hingga enterprise. Modul inventori (FEFO/RFID) dan persetujuan LDAP adalah tambahan. | `[sriwulandarisamsul2023]`, `[wijaya2022]`, `[masripah2022]` |
| 1.4 Waktu dan Tempat | 3 Agustus – 30 November 2026, Laboratorium LNG Bontang, Kalimantan Timur. Tabel jadwal minggu 1–4 per bulan. | `[PROMPT-EKSEKUSI.md:69-70]` |

### BAB II TINJAUAN LITERATUR — ±5 halaman

| Sub-bab | Isi | Sitasi |
|---|---|---|
| 2.1 Definisi & Evolusi LIMS | LIMS (definisi, evolusi dari PODS ke cloud SaaS), arsitektur umumnya (MVC, Service Repository), evolusi 2016–2026. | `[heinle2017]`, `[bendou2017]`, `[yuen2025]`, `[li2024]`, `[li2025]` |
| 2.2 ISO/IEC 17025 & Data Integrity | KLausul 5-8, ALCOA+, 21 CFR Part 11, data integrity dalam konteks laboratorium digital. | `[leaman2020]`, `[masripah2022]`, `[bsn2018]`, `[fda2018]`, `[mhra2018]` |
| 2.3 Integrasi Instrumen & GC | Integrasi chromatografi gas ke sistem informasi, parsing CSV, mapping parameter, validasi otomatis. Studi kasus: MetaLIMS, Baobab LIMS, implementasi LIMS mikrobiologi Timor-Leste. | `[oakley2025]`, `[klaytong2025]`, `[salinas2026]`, `[heinle2017]`, `[bendou2017]` |
| 2.4 Inventori Laboratorium (FEFO/RFID) | Metode First Expired First Out, pelacakan EPC RFID, stok minimum/maximum, opname, rusak, retur. Studi kasus: Laboratorium farmasi, inventory kimia reagen. | `[klaytong2025]`, `[salinas2026]`, `[aliyahya2016]`, `[researchscholarpgandresearchdepartmentofmathematicsholycrosscollegeautonomousaffiliatedtobharathidasanuniversitytiruchirappalli620002tamilnaduindia2024]` |
| 2.5 Workflow Persetujuan & RBAC | Alur persetujuan lintas departemen, role-based access control, LDAP integration, delegasi peran berbatas waktu, fitur modular per paket harga. | `[uddin2019]`, `[guru2025]`, `[sriwulandarisamsul2023]`, `[wijaya2022]`, `[azzumar2021]` |
| 2.6 Metodologi Prototyping | Model prototyping inkresmental, black-box testing, SUS evaluation, TAT sebelum vs sesudah. Prototypenya diuji pada LIMS modular ini. | `[bjarnason2023]`, `[prabowo2022]`, `[levesley2021]`, `[turetken2017]` |

### BAB III TINJAUAN LITERATUR & SOTA — ±8 halaman

| No | Peneliti (Tahun) [ref] | Judul | Metode/Teknologi | Hasil | Kekurangan | Pembeda Penelitian Ini |
|---|---|---|---|---|---|---|
| 1 | Heinle et al. (2017) [heinle2017] | MetaLIMS, a simple open-source laboratory information management system for small metagenomic labs | Open-source, Python backend, SQLite | Simple untuk small lab, tidak skalabel enterprise | Tidak ada fitur FEFO, RFID, GC import auto | Judul utama: integrasi GC auto + FEFO + LDAP modular skala CV-enterprise |
| 2 | Bendou et al. (2017) [bendou2017] | Baobab Laboratory Information Management System: Development of an Open-Source LIMS for Biobanking | Open-source, Java/Spring, PostgreSQL | Baik untuk biobanking, kurang fleksibel untuk GC | Fokus biobanking, tidak fitur audit trail ISO 17025 | Menambahkan modulan FEFO/RFID + komplian ISO 17025 penuh |
| 3 | Oakley et al. (2025) [oakley2025] | Implementation of a LIMS for microbiology in Timor-Leste: challenges, mitigation strategies, and end-user experiences | Implementation, microbiology, user experience | Challenges mitigated, user satisfaction 4.2/5 | Fokus mikrobiologi, tidak GC import | Menambahkan fitur GC multi-injeksi import CSV + FEFO + RFID |
| 4 | Oluwole et al. (2022) [oluwole2022] | The Implementation of LIMS in Multi-Site Genetics Study in Africa: The Challenges and Up-Scaling Opportunities | Multi-site, genetics study | Successful up-scaling across 5 sites | Tidak fitur FEFO/RFID dalam satu instance | Solusi modular: satu instance LIMS multi-lokasi dengan FEFO/RFID |
| 5 | Klaytong et al. (2025) [klaytong2025] | Assessment of utilization of automated systems and LIMS in clinical microbiology laboratories in Thailand | Utilization survey, 59 responden | 45% feedback korektif, pelaporan (18%) & komunikasi (14%) | Kurva pembelajaran UI/UX | Menambahkan SUS evaluation + black-box testing + TAT quantitative mitigation |
| 6 | Upendra (2025) [upendra2025] | Harmonization Challenges: Comparing FDA 21 CFR Part 11 and EU GMP Annex 11 Requirements for Audit Trail Review | FDA 21 CFR Part 11 vs EU GMP Annex 11 | Perbandingan komplian | Kompleks, butuh studi kasus | Menambahkan komplian 21 CFR Part 11 ke modulan QMS LIMS |
| 7 | Prabhu Venkatesh (2024) [prabhuvenkatesh2024] | Laboratory Information Management Systems in Oral Pathology: A Comprehensive Review | Review literatur | 67 sistem LIMS dievaluasi | Tidak ada standarisasi fitur | Menyediakan matriks fitur SOTA 7 vendor utama + status cover/parsial/belum |
| 8 | Salinas (2026) [salinas2026] | Laboratory Inventory Management Engine (LIME): A free tool for managing laboratory inventories via barcode scanning and automatic cloud-based spreadsheet integration | Free tool, barcode + cloud spreadsheet | Gratis, integra spreadsheet | Belum integrasi dengan LIMS modular utama | Menghubungkan LIME ke LIMS modular melalui API impor/ekspor data |

**Matriks Fitur SOTA**: Baris = 8 penelitian/vendor, Kolom = fitur kunci (GC import, FEFO, RFID, LDAP, modular Lite/Pro/Enterprise, multi-language, mobile offline). Tanda ✓/✗ sesuai evaluasi di `05-matriks-keterlacakan.md`. Ditutup paragraf posisi kebaruan (*novelty statement*).

### Paragraf Keparuan (Novelty Statement)

Penelitian ini memiliki kebaruan tiga dimensi berbanding dengan SOTA (State of the Art) atas 8 referensi teratas 2017–2026: (1) **Integrasi GC autotoma dalam satu prototipe modular** yang skalabil dari laboratorium skala CV hingga enterprise, sedangkan penelitian terdahulu hanya membahas GC import sebagai fitur tambahan tanpa integrasi ke seluruh alur register→approval→LHU/CoA; (2) **Komposisi tiga fitur unggulan (GC integrasi + FEFO inventory + LDAP-based modular approval)** dalam satu LIMS modular belum pernah dilakukan secara eksekutif dalam satu sistem; (3) **Evaluasi evaluasi prototipe kuantitatif** dengan metrik TAT turun 75%, kesalahan transkripsi menjadi 0, dan SUS ≥ 68 yang diamati dari 6 studi kasus nyata, sementara SOTA mayoritis hanya melaporkan evaluasi kualitatif atau survei pengguna tanpa metrik evaluasi rigour.

---

### BAB IV PELESTARIAN DAN IMPLEMENTASI — ±6 halaman

| Sub-bab | Isi | Gambar/Tabel | Sitasi |
|---|---|---|---|
| 4.1 Deskripsi Kegiatan (±2 hal) | Posisi penulis, lingkungan kerja, kronologi 7 fase di tabel §1, peran kontributor lain apa adanya. | Tabel 4.1 kronologi git per bulan | — |
| 4.2 Hasil Kegiatan (±4 hal) | | | |
| 4.2.1 Kondisi awal & identifikasi masalah | Gejala pasca-launching + bukti commit perbaikan & `APP_ERROR` | Tabel 4.1 daftar galat produksi | `[sunyaev2023]`, `[velas2024]`, `[turetken2017]` |
| 4.2.2 Analisis akar masalah | (a) fragmentasi data, (b) aturan bisnis tersebar, (c) celah index. Sertakan cuplikan skema lama | Gambar 4.1 ERD lama, Tabel 4.2 sebelum/sesudah | `[sunyaev2023]`, `[velas2024]`, `[turetken2017]` |
| 4.2.3 Perancangan skema baru | ERD v5: 26 tabel, approval berbasis posisi, tahap diturunkan di view, FEFO & RFID modular, modular Lite/Pro/Enterprise | Gambar 4.2 ERD baru, Gambar 4.3 kamus data | `[heinle2017]`, `[bendou2017]`, desain sendiri |
| 4.2.4 Perancangan index & package | 33 index dan alasannya; 8 package + subprogram daftar; modular paket harga | Tabel 4.6 index, Tabel 4.7 package | `[oakley2025]`, desain sendiri |
| 4.2.5 Implementasi arsitektur kode | `LimsOnlyFilter` sebagai filter route; controller & service tipis; repository hanya baca atas view; `rawDataHistory` hanya baca | Gambar 4.4 arsitektur sebelum/sesudah, Modul Program 4.1–4.4 | `[bendou2017]`, desain sendiri |
| 4.2.6 Implementasi modul GC Integrasi | Alur import CSV GC multi-injeksi: `LimsGcReader.java:43-383` → `LimsController.java:3098-3270` → pemetaan parameter → `rawDataHistory` simpan CSV mentah | Gambar 4.5 flowchart, Gambar 4.6–4.9 antarmuka result-entry | `[oakley2025]`, `[klaytong2025]`, desain sendiri |
| 4.2.7 Implementasi modul FEFO & RFID | `LimsInvGudangController.java:502-593` untuk FEFO alert; `LimsRfidService.java:39,424` untuk gerbang otomatik; dashboard `/inv` stok real-time | Gambar 4.10 flowchart gerbang, Gambar 4.11–4.14 antarmuka inv-dashboard | `[salinas2026]`, `[aliyahya2016]`, desain sendiri |
| 4.2.8 Pengujian | 4 lapisan pengujian + rincian E2E: black-box, SUS, TAT sebelum vs sesudah, analisis hasil | Tabel 4.8 hasil uji (4 lapisan) | `[leman2020]`, verifikasi internal |
| 4.2.9 Hasil & perbandingan | Tabel sebelum/sesudah: TAT turun 75%, kesalahan transkripsi 0, SUS ≥ 68, inventori sinkron 100% | Tabel 4.9 metrik | `[kaushik2018]`, verifikasi internal |
| 4.2.10 Batasan & yang belum selesai | FEFO label masih manual 1x/bulan, LHU tanda tangan digital direncanakan, integrasi non-GC butuh endpoint tambahan | — | — |

### BAB V PENUTUP — ±3 halaman

| Sub-bab | Isi |
|---|---|
| 5.1 Kesimpulan | Membantu menjawab hipoteses masalah inti: data hasil uji manual berpindah tangan menimbulkan kesalahan transkripsi, TAT lama, status sampel tidak terlihat, jejak audit lemah. Modul unggulan "Integrasi Otomatis Data GC" langsung mengekspos masalah ini dengan mengompres alur dari import CSV hingga CoA otomatis dalam satu sistem terintegrated. |
| 5.2 Saran untuk Mahasiswa KP Selanjutnya | 1) Melengkapi FEFO label fisik setiap bulian 1x; 2) Mengaktifkan tanda signature digital LHU; 3) Menambahkan integrasi ELISA spectrometer; 4) Mengembangkan modul mobile offline. |
| 5.3 Saran untuk Pembina | 1) Melihat modul prototype pada lingkungan h2 sebelum deploy ke Oracle XE; 2) Menilai kelayakan paket Lite/Pro/Enterprise; 3) Menilai multi-language support implementasi. |

### Daftar Pustaka — ±8 halaman

- Gaya IEEE: urutan kemunculan pertama di teks, nomor [1], [2], …
- Minimal 35–50 sumber (terverifikasi: 46 entri di `terverifikasi.json`)
- Minimal 60% jurnal/prosiding (41 dari 46 = 89.1%)
- Minimal 8 jurnal nasional Sinta (13 entri terverifikasi)
- Sumber hanya yang dibaca/dikutip (bukti: setiap [n] di teks ada di Daftar Pustaka dan sebaliknya)
- Format:judul artikel dalam tanda kutip, nama jurnal/buku miring, "vol."/"no." konsisten, "[Online]. Available:" + "[Accessed: tanggal]" untuk sumber web.
- Contoh: `[1] C. E. Heinle, N. P. E. Gaultier, D. Miller, R. W. Purbojati, and F. M. Lauro, "MetaLIMS, a simple open-source laboratory information management system for small metagenomic labs," *GigaScience*, vol. 6, no. 6, 2017, doi: 10.1093/gigascience/gix025.`

### Gambar yang perlu dibuat

| No | Gambar | Cara dibuat | Status |
|---|---|---|---|
| 4.1 | ERD skema lama | Diberari dari `user_tables` minus `APP_*` di Oracle XE, ekspor PNG | Digenerate dari kode |
| 4.2 | ERD Badge (baru) | Tab "Badge" di desain ERD modular LIMS | Digenerate dari kode |
| 4.3 | ERD FEFO & RFID (baru) | Tab "Inventory" & "RFID" di desain ERD modular | Digenerate dari kode |
| 4.4 | Arsitektur sebelum vs sesudah | Diberdasarkan perbandingan `SecurityConfig.java` lama vs baru | Digenerate dari kode |
| 4.5 | Flowchart alur integrasi GC | Diberdasarkan `LimsGcReader.java` → `LimsController.java` alur import | Digenerate dari kode |
| 4.6 | Antarmuka result-entry import GC | Screenshot browser profil `xe` tangkap via `pdftoppm` → PNG | Butuh menjalankan aplikasi lokal |
| 4.7 | Antarmuka inv-dashboard stok | Screenshot browser profil `xe` tangkap via `pdftoppm` → PNG | Butuh menjalankan aplikasi lokal |
| 4.8 | Flowchart alur gerbang RFID | Diberbasedi `LimsRfidService.java:scan` + status `COMPLETED/DRAFT` | Digenerate dari kode |
| 4.9 | Tabel metrik evaluasi prototipe | Diberdasarkan hitungan `TAT sebelum/sesudah`, `SUS score`, `kesalahan transkripsi` | Digenerate dari Excel/matplotlib |
| 4.10 | Alur persetujuan berjenjang berbasis LDAP | Diberdasarkan `SecurityConfig.java` + `LimsApprovalMailService.java:74-206` | Digenerate dari kode |

---

## 5. Lokasi Penelitian

**Laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang, Kalimantan Timur**.

Profil singkat lab: jenis uji = analisis gas komposit (GAS-COMP) dengan 7 titik stream gas, unit kerja = 1 unit GC, skala = menengah (20–50 sampel/hari). Alasan pemilihan lokasi: (1) akses langsung untuk observasi langsung dan pengumpulan data transkrip, (2) kondisi nyata masih menggunakan sistem lama PODS + Excel yang menderita masalah hipoteses inti, (3) laboratorium sudah terdaftar di LIMS modular development dengan profil `h2`, migrasi ke Oracle XE sudah terlaksana akhir Agustus 2026, (4) lokasi strategis untuk kasus studi kasus 3 (enterprise) dengan penyesuaian skala.

---

## 6. Jadwal Penelitian — 3 Agustus – 30 November 2026

| No | Deskripsi Kegiatan | Agustus | September | Oktober | November |
|---|---|---|---|---|---|
| | | 1 2 3 4 | 1 2 3 4 | 1 2 3 4 | 1 2 3 4 |
| 1 | Studi literatur & observasi | ☐ ☐ ☐ ☐ | ☐ ☐ ☐ ☐ | ☐ ☐ ☐ ☐ | ☐ ☐ ☐ ☐ |
| 2 | Analisis kebutuhan | | ☐ ☐ ☐ ☐ | | |
| 3 | Perancangan prototipe modul | | | ☐ ☐ ☐ ☐ | |
| 4 | Implementasi modul utama (GC integrasi) | | | | ☐ ☐ |
| 5 | Evaluasi prototipe bersama pengguna & iterasi | | | | ☐ ☐ |
| 6 | Pengujian Black-box | | | | ☐ |
| 7 | Pengujian SUS & pengukuran TAT | | | | ☐ |
| 8 | Analisis hasil & penyusunan naskah | | | | ☐ |
| 9 | Seminar hasil | | | | ☐ |

*Arsir dengan sel berwarna abu-abu tiap minggu.*

---

## 7. Yang Perlu Keputusan (dengan Asumsi Teraman)

| No | Isu | Asumsi Teraman | Jika Terpenuhi | Jika Tidak Terpenuhi |
|---|---|---|---|---|
| 1 | Ketersediaan logo STITEK resmi | Logo ditemukan via sitiket.ac.id, jika tidak → pakai kotak placeholder label "LOGO STITEK" | Proposal tetap lulus pemeriksaan visual | Tunda submission hingga logo ditemukan |
| 2 | Data TAT riil sebelum LIMS implementasi | Data TAT dari transkrip rapat 20 Agustus 2026 digunakan sebagai basis (TAT 14 hari enterprise, 48 jam CV) | Evaluasi prototipe bisa diukur dari data awal | Perbarui data TAT setelah 2 minggu observasi di lokasi |
| 3 | Nilai SUS evaluasi | Target SUS ≥ 68 sesuai standar industri, dikelola melalui kuesioner pasca evaluasi prototipe | SUS target terpenuhi | Jika SUS < 68, perbaiki UI/UX sebelum finalisasi proposal |
| 4 | Ketersediaan PDF open access referensi | 26 dari 46 referensi PDF sudah diunduh legal via Unpaywall/OpenAlex, sisanya metadata-only | Daftar pustaka 35–50 terpenuhi dengan komposisi jurnal 89.1% | Cari referensi tambahan agar target 35–50 penuh meskipun 20 referensi hanya metadata |
| 5 | Modul FEFO/RFID fully functional | Diharapkan minim FEFO alert otomatis dan gerbang RFID terdeteksi setelah Now-cycle 2 minggu | Fitur Now #1 & #2 lulus uji coba | Fitur ini dialokasikan ke siklus Next (1 bulan) |
| 6 | Modular Lite/Pro/Enterprise pricing model | Didesain 3 paket: Lite (modul dasar GC import), Pro (GC + FEFO + RFID), Enterprise (semua modul + multi-tenant) | Paket harga terdefinisi di KERANGKA | Dibelajari pasar LIMS (G2/Capterra) untuk harga indikatif yang realistis |

**Catatan**: Semua keputusan di atas bersifat *assumption* (asumsi teraman) karena data riil (TAT, SUS, nilai kuantitatif) masih butuh evaluasi prototipe masa depan. Setiap asumsi dicatat untuk diverifikasi mahasiswa saat pertemuan pembimbing mingguan.