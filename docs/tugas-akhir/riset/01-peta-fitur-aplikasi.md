# Peta Fitur Aplikasi, Metrik Repositori, dan Pemetaan Roadmap

Dokumen ini menyajikan hasil inspeksi langsung terhadap kode sumber repositori LIMS (*Laboratory Information Management System*) berbasis **Java 8**, **Spring Boot 2.7.18**, **Thymeleaf**, **Spring Security**, **Oracle Database 11g XE** (*default* produksi dengan `ddl-auto=validate`), dan **H2** (profil pengembangan `h2`), yang dikemas sebagai *executable* WAR (`target/lims.war`) pada *context path* `/lims` dan *port* bawaan `8090`. Seluruh angka dan jalur berkas di bawah ini diverifikasi langsung dari kode aktual (`com.lims.laboratory.*`), *template* HTML, skrip SQL, dan riwayat *git*.

---

## 1. Metrik Proyek Terverifikasi

Seluruh metrik dihitung ulang secara langsung menggunakan perintah Windows PowerShell 5.1 (disertai penghitungan baris mentah lintas *file* untuk membedakan total baris fisik dan baris non-kosong pada `Measure-Object -Line`).

### Perintah Verifikasi (Windows PowerShell 5.1)

```powershell
# 1. Berkas Java utama & distribusi per subpaket
$javaMain = Get-ChildItem -Recurse -File src\main\java -Filter *.java
$javaMain.Count
$javaMain | Group-Object { $_.DirectoryName.Replace((Resolve-Path src\main\java\com\lims\laboratory).Path, "").TrimStart("\") } | Select-Object Name, Count | Sort-Object Name

# 2. Berkas uji otomatis & template Thymeleaf & aset statis
$javaTest = Get-ChildItem -Recurse -File src\test\java -Filter *.java; $javaTest.Count
$tpls = Get-ChildItem -Recurse -File src\main\resources\templates -Filter *.html; $tpls.Count
$statics = Get-ChildItem -Recurse -File src\main\resources\static; $statics.Count

# 3. Penghitungan LOC (baris total termasuk baris kosong via .NET/Python, serta non-kosong via Measure-Object -Line)
($javaMain | Get-Content | Measure-Object -Line).Lines
($javaTest | Get-Content | Measure-Object -Line).Lines
($tpls | Get-Content | Measure-Object -Line).Lines

# 4. Skema SQL Oracle (tabel & sequence pada sql/03_lims_oracle.sql)
(Get-Content sql\03_lims_oracle.sql | Select-String -Pattern "CREATE TABLE").Count
(Get-Content sql\03_lims_oracle.sql | Select-String -Pattern "CREATE SEQUENCE").Count
(Get-ChildItem -File sql\*.sql).Count

# 5. Kronologi commit git per bulan
git rev-list --count HEAD
git log --format="%ad" --date=format:"%Y-%m" | Group-Object | Sort-Object Name | Select-Object Name, Count
```

### Tabel Ringkasan Metrik

| Kategori | Jumlah Berkas / Objek | Total Baris (LOC) | Baris Non-Kosong (`Measure-Object -Line`) | Rincian & Keterangan |
|---|---|---|---|---|
| **Kode Java Utama (`src/main/java`)** | **180** `.java` | **57.892** | **52.836** | Root `1`, `config` `13`, `controller` `3`, `lims` `120`, `model` `17`, `repository` `16`, `service` `6`, `service/ai` `4` |
| **Kode Uji Otomatis (`src/test/java`)** | **67** `.java` | **10.330** | **9.163** | Pengujian unit dan integrasi MVC pada profil H2 *in-memory* |
| **Template Thymeleaf (`src/main/resources/templates`)** | **174** `.html` | **44.707** | **42.610** | Antarmuka Bootstrap 5 lokal untuk 5 modul aktif, admin, galat, dan modul terkunci |
| **Aset Statis (`src/main/resources/static`)** | **41** berkas | — | — | CSS, JS, ikon, dan gambar terbundel lokal (dapat berjalan *offline*) |
| **Skrip Basis Data (`sql/`)** | **9** `.sql` | — | — | `03_lims_oracle.sql` memuat **57** `CREATE TABLE` & **44** `CREATE SEQUENCE`, plus `01_ddl.sql` dan 7 skrip migrasi/pembersihan |
| **Riwayat *Commit* Git (`HEAD`)** | **440** *commit* | — | — | 2026-07: `73`, 2026-08: `123`, 2026-09: `149`, 2026-10: `88`, 2026-11: `4`, 2026-12: `3` (rentang 29 Jul – 14 Des 2026) |

---

## 2. Peta Fitur Lengkap Berdasarkan Kode Sumber

Semua rute di bawah berada pada *context path* `/lims` (mis. `/laboratory` diakses pengguna pada `/lims/laboratory`). Status diklasifikasikan sebagai **Jalan** (terimplementasi penuh dan aktif), **Parsial** (ada di kode namun sebagian mekanisme dinonaktifkan/tergantikan atau masih terbatas), dan **Rencana** (belum dibangun atau tercatat sebagai target lanjutan).

| Modul | Sub-fitur | Masalah yang Diselesaikan | Bukti (`file:baris` / *template* / URL *route*) | Status |
|---|---|---|---|---|
| **Sample & Lab Data** | Registrasi Sampel Non-Rutin & Rutin (termasuk `GAS-COMP` + 7 titik stream gas) | Menghilangkan input bebas tak terstruktur pada `PODS` dan keharusan mencentang belasan senyawa gas satu per satu | `LimsController.java:1199,1242,1473,1620`, `LimsGasSeeder.java:54-98`, `templates/lims/register.html`, `register-routine.html`, rute `/laboratory/register`, `/laboratory/register-routine` | **Jalan** |
| **Sample & Lab Data** | Persetujuan Permintaan Lintas Departemen & Notifikasi Surel | Mengontrol permintaan uji dari departemen pemohon sebelum diterima laboratorium | `LimsController.java:394-429,1809,1906,1927,1949`, `LimsApprovalMailService.java:74-206`, `templates/lims/sample-approval.html`, rute `/laboratory/sample-approval` | **Parsial** *(otorisasi berbasis peran berjalan; penentuan otomatis atasan via `POS_REPORT_TO` dicabut pasca-pemutusan Oracle HR pada 26 Agu 2026)* |
| **Sample & Lab Data** | Penerimaan Sampel & Pencetakan Label Barcode | Memvalidasi kelengkapan sampel masuk (atau menolak dengan alasan wajib) serta memberi identitas kode batang fisik | `LimsController.java:2008,2029,2043`, `LimsReceptionLabelController.java:35`, `BarcodeService.java:16`, `templates/lims/reception.html`, `reception-labels.html`, rute `/laboratory/reception`, `/laboratory/reception/labels` | **Jalan** |
| **Sample & Lab Data** | Alokasi Analis Massal & Pembatasan Akses Antar-Analis | Mencegah analis mengubah sampel milik rekan lain dan mempercepat penugasan banyak sampel rutin sekaligus | `LimsController.java:277,830,881,969`, `templates/lims/samples.html`, rute `/laboratory/samples`, `/laboratory/allocation/assign-analyst-multi` | **Jalan** |
| **Sample & Lab Data** | Preparasi Sampel & Penetapan Metode/Alat Massal | Menyederhanakan penetapan metode dan instrumen lintas parameter tanpa kehilangan opsi spesifik | `LimsController.java:2154,2263,2289,2382`, `templates/lims/preparation.html`, rute `/laboratory/preparation` | **Jalan** |
| **Sample & Lab Data** | Impor Otomatis CSV Kromatografi Gas (GC) Multi-Injeksi & Perata-rataan | Menghilangkan salin-tempel manual multi-injeksi GC, menangkap `Norm. Amount (%)` & `HHV`, menandai `Manual Mod.`, serta menyimpan CSV mentah sebagai bukti audit | `LimsGcReader.java:43-383`, `LimsGcRun.java:43`, `LimsController.java:3098-3270,3335-3415,3493,3542,3559,3711`, `templates/lims/result-entry.html`, `gc-berkas.html`, rute `/laboratory/result-entry/import/{sampleId}`, `/laboratory/result-entry/gc-run/{runId}/berkas` | **Jalan** |
| **Sample & Lab Data** | Impor Hasil Generik (CSV/TXT/XLS/XLSX) & Deteksi Baris Duplikat | Membaca keluaran berbagai alat non-GC melalui kamus sinonim kolom serta mencegah penimpaan diam-diam untuk parameter berulang | `LimsResultImporter.java:41-410`, `LimsController.java:3168-3310`, `templates/lims/result-entry.html`, rute `/laboratory/result-entry/import-apply/{sampleId}` | **Jalan** |
| **Sample & Lab Data** | Input Hasil Manual, Riwayat Bukti Versi, & Pelepasan Terkontrol | Menjaga jejak versi lampiran dan mencegah hasil belum mantap masuk ke antrean validasi | `LimsController.java:2678,2975,3028,3984`, `templates/lims/bukti-riwayat.html`, rute `/laboratory/result-entry/simpan-semua/{sampleId}`, `/laboratory/result-entry/release` | **Jalan** |
| **Sample & Lab Data** | Validasi Supervisor & Peninjauan Ulang (*Reject* dengan Jejak Nilai) | Menampilkan tabel komposisi GC melintang bagi supervisor dan merekam nilai lama ke `rawDataHistory` saat diminta uji ulang | `LimsController.java:4087,4183,4199,4235,4255`, `LimsService.java:1440-1491`, `templates/lims/validation.html`, rute `/laboratory/validation` | **Jalan** |
| **Sample & Lab Data** | Approval Akhir, Pelaporan, CoA/LHU Cetak, & Ekspor CSV | Menyediakan visibilitas hasil sebelum terbit, penanda *off-spec* terhadap batas min–maks, LHU siap cetak, dan ekspor CSV per parameter | `LimsController.java:4421,4474,4515,4600,4749-4867`, `LimsSpecTitik.java:29`, `templates/lims/approval.html`, `reporting.html`, `report.html`, `coa.html`, rute `/laboratory/approval`, `/laboratory/reporting`, `/laboratory/reporting/coa/{sampleId}` | **Jalan** *(tanda tangan digital tersertifikasi pada LHU masih direncanakan)* |
| **Sample & Lab Data** | Hasil Rutin Lintas Waktu, Tren Lube Oil 2020–2026, & Trending Parameter | Mengatasi keterbatasan `PODS` dalam melihat histori pengujian rutin multi-tanggal dan tren jangka panjang | `LimsRoutineResultController.java:47,110,115,165,332`, `LimsController.java:4912,5036`, `templates/lims/routine-result.html`, `trending.html`, rute `/laboratory/routine-result`, `/laboratory/trending` | **Jalan** |
| **Sample & Lab Data** | *My Dashboard*, Laporan Shift (*Handover*), & *Runsheet* | Mendukung serah terima shift analis serta pemantauan metrik khusus per pengguna | `LimsController.java:2420,5203`, `LimsShiftReportController.java:62,108,279`, `templates/lims/my-dashboard.html`, `shift-report.html`, `runsheets.html`, rute `/laboratory/my-dashboard`, `/laboratory/shift-report` | **Jalan** |
| **Sample & Lab Data** | Administrasi Master Parameter (`GAS-COMP` induk, TAT menit) & Jadwal Rutin | Memberi kewenangan admin lab mengelola hierarki parameter, batas spesifikasi per titik, serta target TAT (diinput menit, disimpan jam) | `LimsParamAdminController.java:52,218,788,940`, `LimsTatMenitTest.java:8`, `LimsController.java:5732`, `templates/lims/access-parameter.html`, rute `/laboratory/access/parameter` | **Jalan** |
| **Sample & Lab Data** | *Bulk Report* Satu Putaran Gas Rutin (Semua Titik dalam Satu Tabel) | Menampilkan seluruh titik gas rutin dalam satu lembar laporan terpadu seperti formulir operasi | `docs/laporan/ALUR-GAS-GC.md` §6 (menunggu kelengkapan master spesifikasi lab) | **Rencana** |
| **QMS ISO/IEC 17025** | Tata Kelola, Dokumen Induk, Akta/SK, Jadwal Kegiatan, Kaji Ulang Manajemen & Dokumen | Mendigitalkan pengendalian dokumen dan rekaman klausul 8 ISO/IEC 17025:2017 secara terpusat | `LimsQmsController.java:145`, `LimsQmsIndukController.java:96`, `LimsQmsDocController.java:106`, `LimsQmsJadwalController.java:188`, `LimsQmsKumController.java:155`, `LimsQmsKrdController.java:111`, rute `/qms`, `/qms/p/*` | **Jalan** |
| **QMS ISO/IEC 17025** | Audit Internal & Eksternal beserta Bukti Tindakan Perbaikan | Mengganti pelacakan temuan audit berbasis berkas terpisah menjadi tabel terstruktur dengan unggah multi-bukti | `LimsQmsAuditController.java:169,233,321`, `LimsQmsExtAuditController.java:220,298,387`, `templates/lims/qms-audit.html`, `qms-extaudit.html`, rute `/qms/p/internal-audit`, `/qms/p/external-audit` | **Jalan** |
| **QMS ISO/IEC 17025** | Survei Kepuasan Pelanggan (CSAT), Grafik, & Tindak Lanjut Umpan Balik | Mengimpor lembar respons survei, memetakan *voice of customer*, serta memantau rencana tindak lanjut | `LimsQmsCsatController.java:57,126,181`, `LimsQmsSurveyController.java:110,196`, `LimsQmsFeedbackController.java:93`, `templates/lims/qms-csat-tabs.html`, `qms-feedback.html`, rute `/qms/p/customer-survey`, `/qms/p/customer-feedback` | **Jalan** |
| **QMS ISO/IEC 17025** | Metode Uji, Standar Acuan/Eksternal, Validasi/Verifikasi, & Ketidakpastian | Mengelola register metode (TKI/TKPA/TKO/TRA), validasi metode, dan estimasi ketidakpastian per parameter | `LimsQmsMetodeController.java:126,149,339`, `LimsQmsAcuanController.java:219,224`, `LimsQmsVvController.java:152,157`, `templates/lims/qms-metode*.html`, `qms-vv.html`, rute `/qms/p/metode-uji`, `/qms/p/validasi-metode`, `/qms/p/ketidakpastian` | **Jalan** |
| **QMS ISO/IEC 17025** | Personel, Kompetensi, Pelatihan, DRHS, Otorisasi, & *Job Description* | Memenuhi persyaratan kompetensi personel klausul 6.2 melalui matriks kompetensi, catatan pelatihan, dan otorisasi | `LimsQmsCompetencyController.java:94,172`, `LimsQmsTrainingController.java:135,177`, `LimsQmsBiodataController.java:91`, `LimsQmsDrhsController.java:136,215`, `LimsQmsAuthController.java:98`, `LimsQmsJobDescController.java:100`, rute `/qms/p/competency-matrix`, `/qms/p/training-record` | **Jalan** |
| **QMS ISO/IEC 17025** | Uji Profisiensi/Banding, Subkontrak, Vendor, & *Monthly Report* Editor | Mengelola folder uji profisiensi, evaluasi subkontrak/vendor, dan penyusunan laporan bulanan bertanda tangan | `LimsQmsPtFolderController.java:235,245,610`, `LimsQmsSubkController.java:169`, `LimsQmsSubLabController.java:92`, `LimsQmsVendorController.java:136`, `LimsQmsMreportController.java:142,392`, rute `/qms/p/uji-profisiensi`, `/qms/p/monthly-report` | **Jalan** |
| **Manpower & Scheduling** | Dashboard *On-Duty*, Master Personel, Hari Libur, Agenda, & Roster Shift | Menggantikan jadwal kerja berbasis lembar sebar terpisah dan mendukung deteksi personel bertugas | `LimsMpsController.java:251,413,525,626,823`, `LimsOnDutyService.java:33,54,95`, `templates/lims/mps-dashboard.html`, `mps-manpower.html`, `mps-agenda.html`, rute `/mps`, `/mps/manpower`, `/mps/agenda` | **Jalan** *(sinkronisasi otomatis HR dicabut; pengelolaan personel dilakukan manual)* |
| **Maintenance & Calibration** | Register Aset Alat, Kalibrasi, *Preventive Maintenance*, & Kerusakan + Disposisi Surel | Menjaga keandalan instrumen (klausul 6.4) dan memicu tindak lanjut perbaikan peralatan | `LimsMntController.java:438,666,834,983,1205,1442`, `LimsMntDisposisiMail.java:30,68`, `templates/lims/mnt-dashboard.html`, `mnt-asset.html`, `mnt-calibration.html`, `mnt-pm.html`, `mnt-damage.html`, rute `/mnt`, `/mnt/asset`, `/mnt/calibration`, `/mnt/pm`, `/mnt/damage` | **Jalan** |
| **Maintenance & Calibration** | Monitoring *Bomb Cylinder* & Inspeksi Ketebalan/Boroskop | Melacak riwayat inspeksi ketebalan, foto boroskop, dan laporan kondisi 193 silinder sampel | `LimsMntCylinderController.java:276,310,408,428`, `LimsMntCylinderSeeder.java:32`, `templates/lims/mnt-cylinder.html`, `mnt-cylinder-detail.html`, rute `/mnt/cylinder` | **Jalan** |
| **Laboratory Inventory** | Master Bahan, Rak/Lokasi, Pemasok, Batch/Lot Kedaluwarsa, & Kaidah FEFO | Mencegah pemakaian reagen kedaluwarsa dan menyatukan pelacakan lokasi penyimpanan rak/posisi | `LimsInvController.java:532,640,703,902,1055`, `LimsInvGudangController.java:194`, `templates/lims/inv-dashboard.html`, `inv-item.html`, `inv-rak.html`, `inv-stock-in.html`, rute `/inv`, `/inv/item`, `/inv/rak` | **Jalan** |
| **Laboratory Inventory** | Stok Berbasis Mutasi (`INV_TRX`), *Stock Out*, Stok Minimum, Opname, Rusak, & Retur | Menghilangkan selisih antara stok tercatat dan mutasi transaksi serta mengirim peringatan stok rendah/kedaluwarsa | `LimsInvGudangController.java:502,593,755,847,963,1143`, `LimsInvWarningJob.java:25,38`, `templates/lims/inv-low-stock.html`, `inv-stock-out.html`, `inv-opname.html`, `inv-return.html`, rute `/inv/low-stock`, `/inv/stock-out`, `/inv/opname` | **Jalan** |
| **Laboratory Inventory** | Label Barcode Code128 & Pelacakan PNK/PR | Mempercepat identifikasi kemasan bahan dan memantau status pengadaan internal | `LimsInvController.java:1002,1017`, `BarcodeService.java:16`, `LimsInvTrackingController.java:38,165`, `LimsEpnkService.java:44`, `templates/lims/inv-label.html`, `inv-tracking.html`, rute `/inv/batch/{id}/label`, `/inv/tracking` | **Jalan** *(pemindaian kamera QuaggaJS belum dibundel; input barcode manual aktif — lihat `docs/RECENT-UPDATES.md`)* |
| **Laboratory Inventory** | Stasiun *Self-Service* RFID Kiosk & Pelacakan Barang di Luar Rak | Mencatat pengambilan/pengembalian bahan bertag EPC RFID secara mandiri dan memantau barang belum kembali | `LimsInvController.java:1365,1371,1434`, `LimsRfidService.java:39`, `templates/lims/inv-kiosk.html`, `inv-self-service.html`, rute `/inv/kiosk`, `/inv/self-service` | **Jalan** |
| **Laboratory Inventory** | Gerbang RFID Otomatis & Alarm Keluar Tanpa Izin (`/rfid`, `/api/gate/**`) | Mendeteksi pergerakan aset/bahan melewati gerbang fisik secara otomatis | `LimsInvController.java:1359-1363` (mengalihkan `/rfid` ke `/inv/self-service`), `LimsRfidService.java:424`, `SecurityConfig.java:57` | **Parsial** *(logika layanan `LimsRfidService.scan` ada, tetapi rute `/rfid` dan kendali gerbang digantikan kiosk *self-service* pada 30 Sep 2026)* |
| **Laboratory Inventory** | *Lab Assistant* AI Gemini + *Fallback* Mesin Aturan *Offline* | Menjawab pertanyaan stok, rak, batch kedaluwarsa, dan rekomendasi FEFO secara aman melalui 8 fungsi baca-saja | `LabAssistantService.java:34,47`, `GeminiLlmClient.java:32,85`, `InventoryTools.java:38,47`, `LimsChatBotService.java:24,32`, `LimsInvController.java:1904,1910`, `templates/lims/inv-chat.html`, rute `/inv/chat`, `/inv/chat/send` | **Jalan** *(mesin aturan *offline* aktif bawaan; Gemini nonaktif `app.ai.enabled=false` sampai kunci API dikonfigurasi)* |
| **Platform, Keamanan & Media** | Autentikasi Dual-Provider (DAO + LDAP Opsional), RBAC, Admin, Log Aktivitas, & *Filter* Rute | Mengamankan akses aplikasi, memisahkan peran, dan memblokir rute warisan yang sudah tidak aktif | `SecurityConfig.java:20,51`, `LdapAuthenticationProvider.java`, `LimsLdapDirektori.java:55`, `LimsOnlyFilter.java:17,41,71`, `AdminController.java:24`, `LogController.java:15`, `HrisPersonelClientBuntu.java:23` | **Jalan** *(integrasi direktori HR dinonaktifkan lewat stub `HrisPersonelClientBuntu`)* |
| **Platform, Keamanan & Media** | *Control Media Center* & *Landing Page* Area Lab | Mengelola foto kartu area/modul, berita, dan laporan tahunan tanpa mengubah kode sumber | `LimsLandingController.java:15,24,61`, `LimsLandingData.java:15,113`, `LimsMediaController.java:40,113,224,282`, `templates/landing.html`, `lims/modules-select.html`, `lims/media-center.html`, rute `/`, `/modules-select`, `/media` | **Jalan** |
| **Modul Terkunci** | *Environment Control* (`/env/*`) | Pengarsipan folder dokumen lingkungan, riwayat revisi, dan penandaan tanda tangan | `LimsEnvController.java:64,152,244,320`, `LimsModulKosongFilter.java:26,30,38`, `LimsModulKosongController.java:10`, `templates/lims/env-*.html`, `modul-belum-tersedia.html` | **Parsial** *(kode dan 4 *template* lengkap tersedia, tetapi diblokir bawaan via `lims.modul.env.aktif=false`)* |
| **Modul Terkunci** | *Library* (`/library/*`) | Pusat informasi LIMS, pencarian, FAQ, statistik, dan repositori berkas panduan bagi pengguna | `LimsLibraryController.java:72,230,322,440,517`, `LimsModulKosongFilter.java:26,33,39`, `templates/lims/library-*.html` | **Parsial** *(kode dan 5 *template* lengkap tersedia, tetapi diblokir bawaan via `lims.modul.library.aktif=false`)* |
| **Pengembangan Lanjutan** | RBAC Granular Per Aksi (`CREATE`/`UPDATE`/`DELETE`), Delegasi Peran Berbatas Waktu, Penyetuju Berjenjang Non-HR, Integrasi Instrumen Non-GC, *API/ELN*, Multi-Tenant SaaS, & Migrasi Spring Boot 3 / Java 17 | Memperketat otorisasi tingkat tombol, otomatisasi delegasi saat supervisor cuti, dan mendukung arsitektur SaaS komersial | `docs/ROADMAP.md` §3–4, `LimsModulKosongFilter.java`, `pom.xml` (`2.7.18` / Java 8) | **Rencana** *(belum diimplementasikan di `src/`)* |

---

## 3. Pemetaan `docs/ROADMAP.md` terhadap Kondisi Kode Aktual

`docs/ROADMAP.md` (ditulis ulang pada 5 Agustus 2026) memuat rencana transisi teknis aplikasi. Perbandingan antara butir *roadmap* tersebut dengan keadaan kode terkini per Desember 2026 dirangkum pada tabel berikut:

| Butir pada `docs/ROADMAP.md` (5 Agu 2026) | Status di `ROADMAP.md` Saat Itu | Kondisi Aktual di Kode (Desember 2026) | Status Terkini |
|---|---|---|---|
| Pembatalan migrasi ke repo terpisah dan standardisasi langsung pada repo aktif | Selesai / Diputuskan | Seluruh pengembangan (440 *commit*) berlanjut pada satu repositori terpadu (`com.lims.laboratory.*`) | **Jalan** |
| Standardisasi *build* Maven (`pom.xml`), kemasan WAR, profil `dev`/`prod`, dan Spring Boot 2.7.18 / Java 8 | Selesai | Terverifikasi di `pom.xml:7-34` (`spring-boot-starter-parent 2.7.18`, `<java.version>1.8</java.version>`, `<packaging>war</packaging>`) | **Jalan** |
| Penerapan Spring Security dan RBAC berbasis halaman/peran | Selesai | Aktif di `SecurityConfig.java`, `LimsOnlyFilter.java`, dan `AdminController.java` (terpisah dari pustaka platform lama setelah proses *decoupling*) | **Jalan** |
| Migrasi basis data dari H2 ke Oracle XE (`ddl-auto=validate`) | Belum direncanakan (`ROADMAP.md` §4.3: *"masih H2"*) | **Sudah terlaksana** sejak akhir Agustus 2026; `application.properties:16-41` menjadikan Oracle XE (`Oracle10gDialect`, `ddl-auto=validate`) sebagai *default*, sedangkan H2 hanya aktif bila profil `h2` dipilih | **Jalan** |
| Alur *approval* untuk permintaan lintas departemen memakai `POS_REPORT_TO` Oracle HR | Berikutnya (Belum) | Alur *approval* berjalan di `LimsController.java:1809-1960`, tetapi integrasi `POS_REPORT_TO` **dicabut** pada 26 Agu 2026 (`HrisPersonelClientBuntu.java`, `LimsApprovalMailService.java:74-97`), sehingga hak persetujuan turun ke peran | **Parsial** |
| Hak akses per aksi (`requireAction` / `hasAction` untuk `CREATE`/`UPDATE`/`DELETE`/`SUBMIT`) | Berikutnya (Belum) | Penjagaan antar-analis (`tolakUbahSample`) telah dipasang pada 17 jalur `POST`, namun otorisasi granular tingkat tombol (`hasAction`) belum diimplementasikan | **Parsial / Rencana** |
| Delegasi peran berbatas waktu otomatis (kasus supervisor cuti) | Berikutnya (Belum) | Penambahan/pencabutan peran ganda per pengguna masih dilakukan manual lewat `/admin/users`; masa berlaku otomatis belum ada | **Rencana** |
| Pengujian *deployment* di server aplikasi WebLogic | Belum pernah dijalankan | `src/main/webapp/WEB-INF/weblogic.xml` tersedia dan kemasan berupa `.war`, namun operasional produksi tetap memakai *executable* WAR (`java -jar`) | **Rencana** |
| Pembaruan versi Spring Boot 2.7.18 ke versi yang masih didukung resmi (Spring Boot 3 / Java 17) | Dicatatkan sebagai pertanyaan terbuka | `pom.xml:10,25` masih menggunakan Spring Boot `2.7.18` dan Java `1.8` | **Rencana** |

---

## 4. Ringkasan Ekstraksi *Template Pitch Deck*

Sebagai bahan awal penyusunan presentasi pada fase selanjutnya, berkas `Beige Orange and Black Modern Enterprise Business Pitch Deck Presentation.pptx` telah diinspeksi menggunakan `python-pptx`:

- **Dimensi & Tata Letak**: `50,8 cm × 28,575 cm` (rasio layar lebar 16:9), terdiri atas **11 *slide*** yang seluruhnya memakai tata letak `Blank`.
- **Tipografi Tertanam**: *DM Serif Display* untuk judul utama dan tajuk kartu (144 pt pada sampul dan penutup, 72 pt pada *slide* solusi, 63,99 pt pada penanda kuartal Q1–Q4, 27,99 pt pada subjudul kartu), serta keluarga *Open Sauce* (*Bold*, *Medium*, *Regular*, *Light*) untuk label seksi (27,99 pt), subjudul pernyataan (24–32 pt), isi utama (18–21 pt), dan label kecil (15 pt).
- **Palet Warna**: krem latar `#F5F2E7`, oranye aksen `#FAA824`, hitam `#000000`, serta abu-abu `#555555`.
- **Struktur 11 *Slide* Asal**: (1) *Cover*, (2) *Table of Contents*, (3) *Vision*, (4) *Problem*, (5) *Solution*, (6) *Product*, (7) *How It Works*, (8) *Target Customers*, (9) *Competitive Advantage*, (10) *Roadmap*, dan (11) *The End*.
- **Catatan Teknis Pengolahan**: sebagian besar kotak teks memiliki fragmen *run* terpecah (mis. `"Visi"` + `"on"` atau per huruf), sehingga skrip pembangun wajib menggabungkan teks ke *run* pertama (`p.runs[0]`) agar gaya tetap terjaga, serta menghapus seluruh teks contoh bawaan sebelum mengisi konten LIMS pada target 14 *slide*.
