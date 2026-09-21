# Struktur & Peta Folder

## 1. Folder mana yang mana? (bacaan wajib)

Dulu ada beberapa folder terpisah di server dan gampang tertukar. **Sejak 27 Agustus 2026
semuanya disatukan ke satu folder saja**, mengikuti pola aplikasi lain di server ini
(B-iFAMS, mansuite): repo git dan berkas runtime tinggal berdampingan di folder yang sama.

| Folder di server | Perannya |
|---|---|
| `/home/alfian/B-LIMS/` | **Satu-satunya folder yang dipakai.** Repo git ini sekaligus `WorkingDirectory` service 8103. Source code, hasil build, konfigurasi, dan data unggahan semuanya di sini. |
| `/home/alfian/labcore` | **Symlink** ke `B-LIMS/`. Bukan folder tersendiri. Dipertahankan karena `xlims-8103.service` dan sebagian skrip lama masih menyebut path ini. |

Yang **masuk git** hanya source: `src/ scripts/ sql/ docs/ legacy-archive/ pom.xml README.md`.
Yang **tidak** masuk git (dijaga `.gitignore`) adalah state produksi yang tinggal di folder
yang sama: `config/` (berisi `application.properties` instance + `secrets.properties`),
`uploads/`, `target/`, `laboratory-inventory-1.0.0.jar`, `backup/`, dan `*.log`.

**Aturan sederhana: edit di `B-LIMS/src`, build ke `B-LIMS/target`, deploy jadi
`B-LIMS/laboratory-inventory-1.0.0.jar`. Semua di satu tempat.**

## 2. Kenapa dulu ada "decompile"? Apakah itu normal?

**Tidak normal.** Ini penjelasannya:

Alur pengembangan Java yang **normal**:

```
source code (git)  →  compile  →  aplikasi.jar  →  deploy
```

Yang **terjadi di sini sebelum repo ini ada**:

```
                          ??? source code hilang ???
                                     │
        aplikasi.jar (sudah jadi) ───┴──→ DECOMPILE ──→ source hasil bongkaran
                                                              │
                                              edit ───────────┤
                                                              ↓
                                                          compile → jar → deploy
```

Langkah **decompile** itu = "membongkar balik" aplikasi yang sudah jadi supaya kodenya bisa
dibaca lagi. Itu langkah **darurat** karena source aslinya tidak ada. Kerugiannya:

- Nama variabel & komentar asli hilang, kode jadi lebih sulit dibaca.
- Tidak ada riwayat — makanya orang menyimpan salinan `.bak` manual.
- Rawan: kalau folder hasil bongkaran tertimpa, pekerjaan hilang (dan ini **sudah pernah
  terjadi beberapa kali**).

**Setelah repo ini ada, decompile TIDAK dibutuhkan lagi selamanya.** Source-nya sudah
tersimpan permanen di git. Yang tersisa hanya `compile` — dan itu memang wajar, semua
proyek Java melakukannya.

## 3. Susunan kode

```
src/main/java/com/badak/laboratory/
├── LaboratoryInventoryApplication.java   ← titik mulai aplikasi
│
├── blims/          (44)  ← MODUL YANG AKTIF DIPAKAI
│                          Laboratory Data, QMS, MPS,
│                          Maintenance & Calibration
├── controller/     (22)  ← controller modul lama + auth
├── service/        (19)  ← logika bisnis
├── repository/     (35)  ← akses database
├── model/          (36)  ← struktur tabel (entity)
├── config/         (15)  ← keamanan, LDAP, integrasi platform, hak akses halaman
└── dto/             (4)

src/main/resources/
├── templates/     (182)  ← halaman web (Thymeleaf), termasuk error/403.html
├── static/         (41)  ← css / js / gambar
├── application.properties       ← dipakai semua lingkungan
└── application-dev.properties   ← selisih untuk pengembangan lokal

src/test/java/com/badak/laboratory/     ← uji otomatis (mvn test)
sql/01_ddl.sql                          ← skema, DIHASILKAN dari pemetaan JPA
src/main/webapp/WEB-INF/weblogic.xml    ← deskriptor WAR untuk WebLogic
```

Empat kelas di `config/` yang datang dari standarisasi dan sering ditanyakan:

| Kelas | Perannya |
|---|---|
| `PlatformIntegrationConfig` | Menyalakan pustaka `com.badaklng:platform` (layar admin, tabel `app_*`), dengan tiga kelas platform yang sengaja tidak di-scan |
| `PlatformRbacBridge` | Mengisi tabel `app_*` saat boot dan mendaftarkan halaman module ke `app_page` |
| `PageAccessInterceptor` | Menegakkan hak akses halaman dari `app_role_page` |
| `HrDataSourceConfig` | Dua DataSource: H2 aplikasi (`dataSource`) dan Oracle HR baca-saja (`hrDataSource`) |

> **Jebakan yang sudah pernah memakan waktu:** karena `hrJdbcTemplate` sudah ada,
> Spring Boot tidak membuat `JdbcTemplate` untuk database aplikasi. Meminta
> `JdbcTemplate` menurut tipe berarti diam-diam menyambung ke **Oracle HR**.
> `PlatformIntegrationConfig` menyediakan bean `@Primary` yang menutup lubang itu,
> dan ada uji regresinya di `src/test/java`.

### Mana modul yang benar-benar dipakai?

Ini sumber kebingungan yang sering terjadi — ada **dua** modul "Laboratory Data":

| | Status |
|---|---|
| `blims/` → URL `/blims` | **INI YANG DIPAKAI.** Semua fitur yang dibangun ada di sini. |
| `controller/LabDataController` + `model/Sample`, `SampleBatch` → URL `/lab-data` | **SUDAH MATI.** Sisa versi lama, tidak dipakai siapa pun. |

Jangan sampai tertukar. Kesalahan ini pernah membuat satu upaya migrasi mengerjakan modul
yang salah selama berminggu-minggu.

### Isi package `blims/` (modul aktif)

| Kelompok | Keterangan |
|---|---|
| `BlimsController`, `BlimsService` | Alur sampel: register → terima → preparasi → input hasil → validasi → approval → laporan |
| `BlimsQms*Controller` (±25 berkas) | Quality Management System: dokumen, audit, CAPA, training, kompetensi, dsb |
| `BlimsMpsController` | Manpower & Schedule — jadwal kerja / roster |
| `BlimsMntController` | Maintenance & Calibration — register alat, kalibrasi, PM, kerusakan alat |
| `BlimsMasterItem` | Satu tabel generik (`blims_master_item`) dipakai bersama banyak modul lewat kolom `module` + `c1`–`c9` (`c7`/`c8`/`c9` = Rak/Shelf/Posisi, ditambah 19 Sep 2026). Sengaja begitu sejak awal, supaya tidak perlu bikin tabel baru tiap fitur. |
| `BlimsLandingController` | Halaman depan sebelum login. `BlimsLandingData.modules()` juga yang menentukan kartu mana yang aktif di halaman Module Selection |

### Empat module yang bisa dibuka pengguna

Kartunya ada di `/blims/modules-select`. Masing-masing punya bar atas + nav sendiri.

| Module | URL | Layout | Keterangan |
|---|---|---|---|
| Laboratory Data | `/blims` | `layout.html` | Alur sampel lengkap |
| Manpower & Schedule | `/blims/mps` | `mps-layout.html` | Sejak 29 Jul 2026 pakai bar atas, bukan sidebar |
| Quality Management System | `/blims/qms` | `qms-layout.html` | 7 kategori, ±28 halaman |
| Maintenance & Calibration | `/blims/mnt` | `mnt-layout.html` | Baru 29 Jul 2026 |

Sisa kartu (Inventory, Environment Control, Library) masih `available=false`.

### Kunci module di `blims_master_item`

Tabel generik itu dipakai bersama; yang membedakan adalah kolom `module`. Daftar kunci yang
dipakai fitur-fitur baru:

| Kunci | Isi |
|---|---|
| `QMS_METODE` / `QMS_METODEFILE` / `QMS_METODEREG` | Metode Uji: entri register TKI/TKPA/TKO/TRA per laboratorium, berkas dokumen, PDF register bertanda tangan |
| `QMS_ACUANFILE` | Standar Acuan — berkas per badan penerbit (SNI/ASTM/SM/GPA/ISO) |
| `QMS_VV` / `QMS_VVFILE` | Validasi & Verifikasi Metode per parameter uji |
| `QMS_KP` / `QMS_KPFILE` | Estimasi Ketidakpastian per parameter uji |
| `QMS_EXTSTD` / `QMS_EXTSTDFILE` | Daftar Standar Eksternal (kendali dokumen asal luar) |
| `MNT_ASSET` | Register alat |
| `MNT_CAL` | Rekaman kalibrasi (anak dari aset) |
| `MNT_PM` | Jadwal & riwayat preventive maintenance (anak dari aset) |
| `MNT_DAMAGE` | Catatan kerusakan alat (anak dari aset) |
| `MNT_FILE` | Berkas lampiran module Maintenance |

**Catatan penting soal berkas:** berkas QMS disajikan lewat `/blims/qms/docs/file/{id}` di
`BlimsQmsDocController`, dan endpoint itu punya **allowlist kunci module**. Menambah fitur
berkas QMS baru berarti kunci module-nya **wajib** ditambahkan ke allowlist itu, kalau tidak
berkasnya selalu 404. Module Maintenance sengaja memakai endpoint sendiri
(`/blims/mnt/file/{id}`) karena folder unggahannya terpisah (`uploads/blims/mnt`).

## 4. Database

| Datasource | Isi |
|---|---|
| Oracle XE schema `blims` (di 10.10.1.187:1521/XE) | **Data client asli** — seluruh data aplikasi. Menggantikan H2 sejak cutover 26 Agu 2026; snapshot H2 terakhir ada di `backup/data-h2-lama/` |
| Oracle `hr-datasource` | Data kepegawaian (baca-saja, sistem HR perusahaan) |
| LDAP | Autentikasi login karyawan |
| H2 file `data-lokal/blims_lokal` | **Hanya laptop**, dan hanya kalau profil `h2` diminta secara sengaja. Tidak pernah aktif di 8103 |

`ddl-auto=validate` → Hibernate **tidak** mengubah tabel; ia hanya memeriksa bahwa skema
Oracle cocok dengan entity, lalu menolak boot kalau tidak. Artinya **menambah kolom di kelas
entity tidak cukup** — DDL-nya harus dijalankan lebih dulu ke schema Oracle, kalau tidak
aplikasi gagal start setelah deploy.

Alurnya: regenerasi `sql/03_blims_oracle.sql` dari entity, tulis satu skrip migrasi idempoten
di `sql/` (contoh: `sql/migration_20260919_inventory_location.sql`), jalankan dengan
`bash scripts/sqlblims.sh @sql/<berkas>.sql`, **baru** `scripts/build.sh` + `scripts/deploy.sh`.

## 5. Sisa nama "xlims" — yang mana boleh diganti, yang mana JANGAN

Aplikasi ini dulu bernama **xLIMS**, lalu berganti jadi **BLIMS**. Nama folder sudah
diseragamkan (29 Juli 2026), tapi ada 3 tempat yang **sengaja masih memakai `xlims`**.
Jangan diganti — mengganti justru merusak.

| Lokasi | Contoh | Kenapa WAJIB tetap |
|---|---|---|
| `LaboratoryInventoryApplication.java` (8 kemunculan) | `{"xlims_master_item", "blims_master_item"}` | Ini fungsi **migrasi** yang mengganti nama tabel lama `xlims_*` jadi `blims_*`. Kalau sisi kirinya diubah jadi `blims`, migrasinya jadi `blims -> blims` alias tidak ada artinya, dan database lama tidak akan pernah ikut termigrasi. |
| `scripts/deploy.sh` | `xlims-8103.service` | Nama unit systemd. Menggantinya butuh `sudo`, yang tidak tersedia. Kalau nilainya diubah, skrip deploy tidak akan menemukan service dan gagal restart. |
| `docs/DEPLOY.md` | `xlims-test` | Nama folder instance 8104 yang sedang berjalan. Diganti = service 8104 mati. |

### Status migrasi tabel (sudah selesai)

Sudah dikonfirmasi dari log aplikasi dan isi database produksi — semua tabel sudah `blims_*`:

```
blims_master_item   295 baris
blims_sample         34 baris
blims_sample_test    56 baris
blims_runsheet        0 baris
```

Fungsi migrasinya **idempotent** (aman dijalankan berulang kali; sekali selesai jadi no-op),
jadi biarkan saja di kode — dia yang menjamin database lama mana pun ikut ter-upgrade.

### Nama folder di server sesudah dirapikan

| Sekarang | Dulu |
|---|---|
| `B-LIMS/` | `labcore/` (runtime) + `blims-live/` (repo) — digabung 27 Agu 2026 |
| `xlims-work/` | **masih ada** — sisa cara kerja lama; `tpl-backups/` di dalamnya menyimpan snapshot H2 pra-cutover 24 Agu. Belum dipensiunkan |
| `blims-my-changes-lama/` | `xlims-my-changes/` |
| `blims-pub-lama/` | `xlims-pub/` |
| `xlims-test/` | **tidak diubah** — dipakai service 8104 yang berjalan |
