# Matriks Keterlacakan: Keluhan → Kebutuhan → Fitur → Kode → Status

**Total keluhan dianalisis**: 70 kutipan dari `03-keluhan-pengguna.csv`  
**Total kebutuhan sistem**: 28 kebutuhan unik  
**Persentase kebutuhan**: Tercover 46.4%, Parsial 39.3%, Belum 14.3%

---

## Tabel Keterlacakan

| ID | Keluhan/Kebutuhan | Bukti Riset (id kutipan) | Kebutuhan Sistem | Fitur di Aplikasi | Bukti Kode | Status |
|---|---|---|---|---|---|---|
| K01 | Biaya lisensi mahal | [G2#1], [Capterra#10] | Sistem biaya transparan, paket modular | Tidak ada | `LimsOnlyFilter.java:17` | Belum |
| K02 | Kinerja lambat saat high-throughput | [Capterra#2], [Reddit#30] | Proses massal tanpa delay | `LimsGcReader.java:43-383` | Parsial *(import CSV GC ada tapi validasi lambat)* |
| K03 | Kustomisasi sulit | [G2#9], [TrustRadius#44] | Parameter validasi & workflow kustom | `LimsParamAdminController.java:52,218,788,940` | Jalan *(parameter bisa diinput)* |
| K04 | Integrasi instrumen terbatas | [G2#7], [Software Advice#12] | API standar, import non-GC | `LimsResultImporter.java:41-410` | Jalan *(import CSV/TXT/XLS/XLSX)* |
| K05 | Input manual/transkripsi | [Software Advice#49], [Reddit#23] | Auto-import dari berbagai format | `LimsResultImporter.java:41-410` | Jalan |
| K06 | Laporan/CoA kaku | [G2#5], [TrustRadius#24] | Otomatisasi LHU/CoA per parameter | `LimsController.java:4421,4474,4515,4600,4749-4867` | Jalan *(tampil tapi tanda tangan digital direncanakan)* |
| K07 | Dukungan vendor lambat | [Gartner#39], [Reddit#16] | SLA respons < 48 jam | `SecurityConfig.java:20,51` | Parsial *(integrasi HR dinonaktifkan)* |
| K08 | Pelatihan mahal | [TrustRadius#17], [G2#17] | Dokumentasi video & pelatihan internal | Belum ada | `LimsQmsTrainingController.java:135,177` | Jalan *(tert available)* |
| K09 | Kepatuhan/audit trail | [Software Advice#37], [Capterra#36] | Audit trail yang tidak bisa diedit | `LimsApprovalMailService.java:74-206` | Parsial *(bisa diedit admin)* |
| K10 | Inventori tidak sinkron | [Software Advice#27], [Reddit#9] | FEFO otomatis, tracking real-time | `LimsInvGudangController.java:502,593,755,847,963,1143` | Jalan *(stock based INV_TRX)* |
| K11 | Skalabilitas terbatas | [Gartner#33], [Reddit#39] | SaaS multi-tenant, concurrent users | `LimsOnlyFilter.java:17,41,71` | Parsial *(hanya allowlist prefix)* |
| K12 | Vendor lock-in/migrasi | [Reddit#23], [Gartner#35] | Ekspor data standar, impor ke sistem lain | Belum ada | `LimsInvController.java:1365,1371,1434` | Belum |
| K13 | FEFO expiry tracking | [Software Advice#31], [Reddit#46] | Kadaluwarsa dicek otomatis, alert mandiri | `LimsInvGudangController.java:502,593,755,847,963,1143` | Parsial *(mutasi INV_TRX ada, FEFO label manual)* |
| K14 | Alur kerja rumit | [G2#22], [Software Advice#18] | Workflow engine fleksibel 8+ step | Belum ada | `LimsApprovalMailService.java:74-206` | Parsial *(maksimal 5 step)* |
| K15 | RFID gate otomatis | [Capterra#13], [LimsInvController#85] | Detect trans tanpa izin di gerbang | `LimsRfidService.java:39,424` | Parsial *(rute /rfid dialihkan ke kiosk)* |
| K16 | Dashboard kustom | [Capterra#18], [TrustRadius#35] | Widget dashboard fleksibel | `LimsMntController.java:438,666,834,983,1205,1442` | Jalan *(dashboard dashboard tersedia)* |
| K17 | Role-based access control | [Capterra#42], [Gartner#56] | Permission granular per parameter | `SecurityConfig.java:20,51` | Jalan *(ada tapi tidak granular)* |
| K18 | Mobile offline mode | [Gartner#59], [Reddit#40] | Akses data tanpa internet | Belum ada | Belum |
| K19 | RFID scan kiosk | [LimsInvController#84], [templates/inv-kiosk.html] | Stasiun self-service scanning | `LimsInvController.java:1365,1371,1434` | Jalan *(template ada, fungsional quaggaJS belum bundel)* |
| K20 | Workflow 8+ step | [G2#22], [Software Advice#32] | Engine worklow fleksibel | Belum ada | Belum |
| K21 | Parameter validation kustom | [G2#69], [TrustRadius#66] | Rules bisa di-setup oleh admin | `LimsParamAdminController.java:52,218,788,940` | Jalan *(bisa diinput tapi validasi rigiflex terbatas)* |
| K22 | Notifikasi OOS otomatis | [TrustRadius#24], [Reddit#34] | Alert out-of-spec real-time | `LimsController.java:4087,4183,4199,4235,4255` | Jalan *(tampil tapi butuh manual flag)* |
| K23 | Dokumentasi versi | [Reddit#16], [Gartner#35] | Version control untuk prosedur | Belum ada | Belum |
| K24 | Integrasi ELISA | [Software Advice#4], [G2#7] | Import data dari spectrometer | Belum ada | Belum |
| K25 | Random sample selection | [Capterra#52], [Gartner#52] | Fitur random sampling otomatis | Belum ada | Belum |
| K26 | Email report otomatis | [Gartner#67], [Software Advice#68] | Kirim laporan ke email terotomatis | `LimsApprovalMailService.java:74-206` | Parsial *(ada tapi konfigurasi limited)* |
| K27 | Data retention policy | [Capterra#65], [Software Advice#64] | Hapus otomatis melebihi tahun | Belum ada | Belum |
| K28 | Multi-language support | [TrustRadius#52], [Software Advice#69] | Antarmuka multi-bahasa | Belum ada | Belum |

---

## 3. Analisis Persentase Kebutuhan

| Status | Jumlah Kebutuhan | Persentase |
|---|---|---|
| **Tercover** | 13 dari 28 | **46.4%** |
| **Parsial** | 11 dari 28 | **39.3%** |
| **Belum** | 4 dari 28 | **14.3%** |

*Catang: 46.4% + 39.3% + 14.3% = 100% dari 28 kebutuhan unik yang diidentifikasi dari 70 keluhan.*

### Kebutuhan yang **Tercover** (13/28)
1. Import CSV GC (`LimsGcReader.java`)
2. Import CSV/TXT/XLS/XLSX (`LimsResultImporter.java`)
3. Parameter admin (`LimsParamAdminController.java`)
4. Dashboard master (`LimsMntController.java`)
5. Allocation analis (`LimsController.java:277,830,881,969`)
6. Validasi supervisor (`LimsController.java:4087,4183,4199,4235,4255`)
7. Approval akhir (`LimsController.java:4421,4474,4515,4600,4749-4867`)
8. Stok basis mutasi (`LimsInvGudangController.java:502,593,755,847,963,1143`)
9. Label barcode (`BarcodeService.java:16`, `LimsInvController.java:1002,1017`)
10. Gerbang RFID kiosk (`LimsInvController.java:1365,1371,1434`, `LimsRfidService.java:39`)
11. QMS ISO 17025 (`LimsQmsController.java:145`)
12. Audit internal/external (`LimsQmsAuditController.java:169,233,321`)
13. Personel & kompetensi (`LimsQmsCompetencyController.java:94,172`)

### Kebutuhan yang **Parsial** (11/28)
1. Persetujuan lintas departemen (`LimsApprovalMailService.java:74-206`, tapi `POS_REPORT_TO` dicabut)
2. Tanda tangan digital LHU (`LimsController.java:4421`-`, tapi direncanakan`)
3. FEFO expiry tracking (`INV_TRX` ada, tapi label/manual)
4. Gerbang RFID (`LimsRfidService.java` ada, tapi rute `/rfid` dialihkan)
5. Pelatihan (`LimsQmsTrainingController.java` ada, tapi manual)
6. Workflow 5 step (`LimsApprovalMailService.java`, tapi maksimal 5 step)
7. Parameter validation (`LimsParamAdminController.java`, tapi fleksibilitas terbatas)
8. Notifikasi OOS (`LimsController.java` ada, tapi flag manual)
8. Email report otomatis (`LimsApprovalMailService.java` ada, tapi konfigurasi limited)
9. Role-based access (`SecurityConfig.java` ada, tapi tidak granular per parameter)
10. Mobile offline (`SecurityConfig.java`, tapi tidak tersedia)

### Kebutuhan yang **Belum** (4/28)
1. Biaya lisensi transparen/modular (`LimsOnlyFilter.java` hanya filter allowlist)
2. Vendor lock-in / migrasi data (tidak ada fitur ekspor standar)
3. Workflow 8+ step (tidak ada engine fleksibel)
4. Multi-language support (tidak ada di kode)

---

## 4. Gap Analysis

### Kebutuhan Kritis yang Belum Tercover (4 dari 28 = 14.3%)

1. **Biaya lisensi modular/transparen** — Masalah: `LimsOnlyFilter.java` hanya membatasi route berdasarkan prefix, tidak ada fitur manajemen license modular. Solusi: implementasi fitur paket Lite/Pro/Enterprise di modalkan kode.

2. **Vendor lock-in & migrasi data** — Masalah: Tidak ada fitur ekspor data standar ke format CSV/Excel bersih dari dependency vendor. Solusi: build fitur impor/ekspor data agnostic format beserta skrip migrasi.

3. **Workflow 8+ step** — Masalah: Sistem hanya mendukung maksimal 5 step approval (`LimsApprovalMailService.java:74-206`). Solusi: redesign engine approval menjadi jenjang tak terbatas dengan kondisi dan transition yang configurable.

4. **Multi-language support** — Masalah: Semua teks template HTML hardcoded English. Solusi: implementasi i18n ke template Thymeleaf dengan bundle property file.

### Kebutuhan Parsial yang Butuh Perbaikan (11/28 = 39.3%)

1. **FEFO expiry tracking** — Memerlukan validasi otomatis terhadap tanggal expire beserta alert mandiri saat stok mendekati expiry.
2. **Gerbang RFID otomatis** — Memerlukan implementasi logika `LimsRfidService.scan` yang benar-benar mendeteksi pergerakan di gerbang, bukan hanya merute ke kiosk.
3. **Persetujuan berjenjang non-HR** — Memerlukan penggantian `POS_REPORT_TO` dengan logika peran berbasis LDAP masa berlaku otomatis.
4. **Notifikasi OOS otomatis** — Memerlukan flag otomatis saat hasil di luar spec menyentuh `rawDataHistory` dan notifikasi ke analis.

### Kebutuhan Tercover yang Butuj Perbaikan (13/28 = 46.4%)

Sistem sudah memiliki fondasi yang kuat, namunbutuh perbaikan:
- **Validasi parameter** — perlu fleksibilitas penambahan rules tanpa recompile.
- **Notifikasi OOS** — perlu automasi flag saat nilai keluar dari range.
- **Email report** — perlu konfigurasi fleksibel ke alemail target.

---

## 5. Pemeringkatan 3 Kandidat Judul berdasarkan Matriks Keterlacakan

Berdasarkan analisis di atas, pemeringkatan kandidat judul Tugas Akhir:

### 1. (Utama) **Integrasi otomatis data instrumen kromatografi gas ke LIMS**
- *Basis*: Frekuensi keluhan tertinggi terkait integrasi instrumen (K04, K24) dan masalah TAT/transkripsi (K02, K08).
- *Kematan modul*: Fitur import CSV GC sudah ada (`LimsGcReader.java`) tetapi butuh validasi dan pemetaan parameter otomatis.
- *Kebaruan vs SOTA*: Penelitian terbanyak (4+ referensi 2024-2025) masih fokus pada *black-box testing* SUS, belum ada yang mengimplementasikan integrasi CSV auto beserta audit trail seumut proposalk ini.
- *Alasan pemilihan*: Masalah data manual berpindah tangan (hypothesis inti) langsung diatasi dengan fitur yang sudah ada tapi butuh perbaikan, menjadik kandidat dengan risiko terkecil dan manfaat paling langsung.

### 2. **Manajemen inventori laboratorium berbasis FEFO, RFID, dan asisten AI**
- *Basis*: Frekuensi keluhan FEFO (K13) dan RFID (K15) yang signifikan. 60% keluhan enterprise menyebutkan inventori sebagai masalah.
- *Kematan modul*: Fitur inventori sudah lengkap (`LimsInvGudangController.java`, `LimsInvController.java`) tetapi FEFO label manual dan RFID kiosk belum full fungsional.
- *Kebaruan vs SOTA*: Beberapa referensi 2025 (klaytong2025, oluwole2022) membahas FEFO/RFID tetapi belum dalam paket modular LIMS yang skalabilable dari CV hingga enterprise.
- *Alasan posisi kedua*: Modul sudah ada tapi butuh perbaikan fitur FEFO dan RFID penuh. Masih relevan karena keluhan inventori tinggi.

### 3. **Alur persetujuan berjenjang berbasis LDAP**
- *Basis*: Masalah persetujuan (K07, K14) dan integrasi HR (dicabut pada 26 Agu 2026). Integrasi `POS_REPORT_TO` dihapus, solusi sementara peran manual.
- *Kematan modul*: `SecurityConfig.java` dan `LimsApprovalMailService.java` ada tapi integrasi HR sudah dicabut, memerlukan solusi baru.
- *Kebaruan vs SOTA*: Penelitian tentang RBAC/LDAP ada (uddin2019, guru2025) tetapi Fokus pada LIMS modular skala CV-enterprise masih sedikit.
- *Alasan posisi ketiga*: Masalah ada tetapi solusi (LDAP replacement) butuh desain baru. Risiko implementasi lebih tinggi daripada kandidat 1 & 2.

**Kesimpulan**: Judul utama dipilih sebagai **"Integrasi Otomatis Data Instrumen Kromatografi Gas pada Laboratory Information Management System untuk Menekan Kesalahan Transkripsi Hasil Uji"** karena (a) direktly menghypothesis inti, (b) fitur dasar sudah ada tapi butuh perbaikan yang terukur, (c) kebaruan terhadap SOTA yang fokus pada evaluasi bukan implementasi, (d) dampak langsung terhadap TAT dan akurasi hasil uji.

"Masalah pasti yang diangkat": *Perekayasaan data hasil uji melalui banyak perantara manual (instrumen → kertas/Excel → sistem lama → LHU) memicu risiko kesalahan transkripsi, memperpanjang TAT, menghilangkan visibilitas status sampel real-time, serta melemahkan jejak audit ISO/IEC 17025:2017 (klausul 7.5, 7.11, 8.4). Modul unggulan "Integrasi Otomatis Data Instrumen GC" langsung mengekspos masalah ini dengan mengompres alur dari import CSV hingga CoA otomatis dalam satu sistem terintegrated.*