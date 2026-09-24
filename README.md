# B-LIMS — Badak Laboratory Information Management System

[![Java 8](https://img.shields.io/badge/Java-8-orange.svg)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-2.7.18-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Standard](https://img.shields.io/badge/Standard-ISO%2017025%3A2017-blue.svg)](https://www.iso.org/standard/67191.html)

**B-LIMS** adalah sistem manajemen informasi laboratorium terintegrasi untuk **PT Badak NGL** yang dirancang untuk mendukung operasional laboratorium kimia, gas chromatography, pengendalian mutu, kalibrasi instrumen, dan manajemen inventaris laboratorium sesuai standar kepatuhan **ISO/IEC 17025:2017**.

---

## 1. Modul Utama Sistem

1. **Laboratory Data & Sample Management (`/blims/samples`, `/blims/reception`, `/blims/result-entry`)**
   - Pendaftaran sampel rutin dan non-rutin.
   - Pelacakan alur hidup sampel (Register → Reception → Preparation → Result Entry → Verification → Approval → Certificate of Analysis).
   - Pengujian Gas Chromatography (GC) dan analisis sampel air/kondensat.
2. **Quality Management System / QMS (`/blims/qms/*`)**
   - **Governance & Management System**: Akta & SK, Induk Dokumen, Jadwal Kegiatan, Monthly Report, Kaji Ulang Manajemen (KUM), Kaji Ulang Dokumen (KRD), Uji Banding & Uji Profisiensi (PT).
   - **Quality Assurance**: Internal Audit & External Audit (metadata editable, tim asesor multi-baris, 6 slot checklist, dan tabel temuan GAMBAR 2 dengan 5 status baku), Customer Related (analisis CSAT 1 halaman, 3 grafik interaktif, dan auto-klasifikasi feedback RTL).
   - **Method & Standard**: Metode Uji (filter baris kolom, No. Terbit, Status Active/Withdrawn), Standar Acuan (5 folder: SNI, ASTM, GPA, SM, ISO), Validasi & Verifikasi Metode (`QMS_PARAMREG`), dan Estimasi Ketidakpastian Pengukuran.
   - **Personnel & Competency**: Biodata Personil, Job Description, Training Record, Competency Matrix, Authorization Record, serta Manpower & Schedule.
   - **Form & Record**: Pengendalian Formulir (Forms), Rekaman Mutu (Records), dan Template Dokumen Mutu (TEMPLATE).
   - **External Laboratory & Vendor**: Laboratorium Subkontrak (register tahunan, GAMBAR A, form evaluasi FL/CTR.03) dan Vendor Document Tracking (tracking dokumen otomatis dan manual).
3. **Manpower & Scheduling / MPS (`/blims/mps/*`)**
   - Penjadwalan giliran kerja (shift), agenda kegiatan, dan monitoring utilisasi tenaga analis lab.
4. **Maintenance & Calibration (`/blims/maintenance/*`)**
   - Pemeliharaan instrumen laboratorium, kalibrasi rutin, dan tracking status perbaikan alat.
5. **Laboratory Inventory (`/blims/inv/*`)**
   - Manajemen stok reagen, standar, dan bahan habis pakai: master bahan, rak, dan pemasok.
   - Batch/lot dengan tanggal kedaluwarsa, pengambilan berkaidah FEFO, label barcode per-lot, Stock In/Out, riwayat transaksi, dan peringatan batas minimum stok.
   - Stok tidak pernah disimpan sebagai angka; selalu dihitung dari mutasi, sehingga penyesuaian pun tetap tercatat.
   - Lab Assistant: menjawab pertanyaan lokasi, stok, isi rak, dan rekomendasi FEFO. Memakai model bahasa bila dinyalakan, dan jatuh ke mesin berbasis aturan saat tidak tersedia.
   - Alamat bergaya aplikasi referensi (`/blims/items`, `/blims/stock/in`, ...) tetap dialihkan ke layar yang benar.

---

## 2. Arsitektur & Teknologi

- **Backend**: Java 8, Spring Boot 2.7.18, Spring Security, Spring Data JPA.
- **Frontend**: Thymeleaf, Bootstrap 5 (terbundel lokal / offline-ready), JavaScript.
- **Basis Data Ganda (Dual-Database Flexibility)**:
  - **Lokal / Development**: H2 Database (file embedded `./data-lokal/blims_lokal`, console web aktif di `/blims/h2-console`).
  - **Produksi / Staging**: Oracle Database 11g XE / 19c (`Oracle10gDialect`).
- **Integrasi Platform**: `com.badaklng:platform` (RBAC, Audit Log, User & Menu Management).
- **Format Artefak**: Web Application Archive (`WAR`), kompatibel dengan Apache Tomcat dan Oracle WebLogic.

---

## 3. Menjalankan Aplikasi

Aplikasi dirancang fleksibel dan dapat dijalankan dalam dua mode:

### Mode A: Sepenuhnya Lokal dengan H2 Database (Disarankan untuk Dev Lokal)

Mode ini **tanpa dependensi ke server Oracle eksternal** dan otomatis menyemai data contoh untuk semua modul.

```bash
# Menjalankan langsung via Maven:
mvn spring-boot:run -Dspring-boot.run.profiles=h2

# Atau menjalankan berkas WAR hasil build:
java -jar target/blims.war --spring.profiles.active=h2
```

- **Akses Aplikasi**: [http://localhost:8090/blims/](http://localhost:8090/blims/)
- **Akses H2 Console**: [http://localhost:8090/blims/h2-console](http://localhost:8090/blims/h2-console)
  - JDBC URL: `jdbc:h2:file:./data-lokal/blims_lokal`
  - User: `sa` | Password: *(kosong)*
- **Akun Login Bawaan**:
  - `admin` / `admin123` (Administrator)
  - `analyst1` / `password` (Lab Analyst)
  - `supervisor1` / `password` (Supervisor)

---

### Mode B: Menggunakan Koneksi Oracle Database / Oracle SQL Developer

Mode ini menghubungkan B-LIMS ke database Oracle XE atau remote Oracle instance:

```bash
# Set Environment Variables (PowerShell):
$env:BLIMS_ORA_URL = "jdbc:oracle:thin:@//localhost:1521/XE"
$env:BLIMS_ORA_USER = "blims"
$env:BLIMS_ORA_PW = "sandi_anda"
mvn spring-boot:run -Dspring-boot.run.profiles=oracle

# Atau langsung via CLI arguments:
mvn spring-boot:run -Dspring-boot.run.profiles=oracle -Dspring-boot.run.arguments="--BLIMS_ORA_URL=jdbc:oracle:thin:@//localhost:1521/XE --BLIMS_ORA_USER=blims --BLIMS_ORA_PW=sandi_anda"
```

Panduan lengkap setup schema Oracle, eksekusi DDL, dan konfigurasi koneksi Oracle SQL Developer dapat dibaca di:
👉 **[docs/USER_GUIDE.md](docs/USER_GUIDE.md)**

---

## 4. Build & Pengemasan (Packaging)

Untuk membuild aplikasi menjadi file WAR yang siap didistribusikan:

```bash
# Kompilasi dan pengemasan WAR
mvn clean package -DskipTests
```

File output akan berada di `target/blims.war`.

---

## 5. Struktur Repositori

```text
B-LIMS/
├── config/                 # Konfigurasi rahasia & runtime lokal (diabaikan oleh git)
├── docs/
│   ├── USER_GUIDE.md       # Panduan lengkap pengguna & pengembang
│   └── revisi-qms-2026-09/ # Dokumentasi, planning, hasil, & uji browser revisi QMS Sep 2026
├── legacy-archive/         # Arsip modul pra-blims yang telah dipensiunkan
├── scripts/
│   ├── build.sh            # mvn clean package (JDK 8) -> target/blims.war
│   ├── deploy.sh           # pasang ke instance 8103 + restart + verifikasi
│   └── sqlblims.sh         # shell SQL*Plus ke schema Oracle BLIMS
├── sql/
│   ├── 01_ddl.sql          # DDL seluruh tabel, dihasilkan dari pemetaan JPA
│   ├── 03_blims_oracle.sql # DDL skema B-LIMS untuk Oracle, dihasilkan
│   ├── migration_*.sql     # Skrip migrasi kolom, idempoten
│   └── sequences.txt       # Daftar sequence
├── src/
│   ├── main/java/          # Kode sumber Java (controller, model, service, seeder)
│   ├── main/resources/
│   │   ├── application.properties        # Konfigurasi dasar
│   │   ├── application-h2.properties     # Profil lokal H2
│   │   ├── application-oracle.properties # Profil Oracle XE / SQL Developer
│   │   ├── static/                       # Aset offline (CSS, JS, Fonts Bootstrap)
│   │   └── templates/                    # Template Thymeleaf (blims, admin, error)
│   └── test/java/          # Pengujian integrasi & unit tests
└── pom.xml                 # Definisi dependensi & build Maven
```
