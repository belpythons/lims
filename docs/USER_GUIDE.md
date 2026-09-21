# Panduan Menjalankan B-LIMS di Laptop

Dokumen ini menjelaskan cara menjalankan **B-LIMS (Badak Laboratory Information Management
System)** di komputer sendiri, lewat dua jalur yang sama-sama didukung:

| | Mode | Kapan dipakai |
|---|---|---|
| **Mode 1** | **H2** — database file, tertanam di aplikasi | Coba fitur, demo, kerja tanpa jaringan kantor. Tidak butuh Oracle sama sekali. |
| **Mode 2** | **Oracle** — lewat Oracle XE / Oracle SQL Developer | Menguji perilaku yang sama dengan produksi: tipe data Oracle, sequence, `ddl-auto=validate`. |

Seluruh perintah dan hasil di dokumen ini diuji pada 21 September 2026 di Windows dengan
Temurin JDK 8 (1.8.0_502) dan Maven 3.9.16.

---

## 1. Prasyarat

| Kebutuhan | Versi | Cara memeriksa |
|---|---|---|
| JDK | **8** (Temurin / OpenJDK 1.8) | `java -version` → harus `1.8.0_xxx` |
| Maven | 3.8 ke atas | `mvn -version` |
| Oracle Database + SQL Developer | 11g XE ke atas | *hanya untuk Mode 2* |

JDK 8, bukan 11 atau 17. `pom.xml` memakai `<java.version>1.8</java.version>` karena pustaka
`com.badaklng:platform` berjalan di Spring Boot 2.7.18 / `javax.*`. Build dengan JDK yang
lebih baru akan gagal atau menghasilkan artefak yang tidak jalan di server.

Kalau JDK 8 bukan yang aktif, tunjuk lewat `JAVA_HOME` untuk satu perintah saja:

```powershell
# PowerShell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-8.0.502.7-hotspot"
```

```bash
# Bash / Linux / macOS
export JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64
```

---

## 2. Build

```bash
mvn clean package -DskipTests
```

Hasilnya `target/blims.war` (±75 MB). Berkas ini **executable** — dijalankan dengan
`java -jar`, bukan di-*drop* ke Tomcat, walau ekstensinya `.war`.

Kalau `~/.m2` sudah pernah terisi dan Anda sedang tanpa jaringan, tambahkan `-o`
(offline) supaya Maven tidak mencoba menghubungi registry Gitea:

```bash
mvn -o clean package -DskipTests
```

> Dependensi `com.badaklng:platform:1.2.1` diambil dari registry Maven Gitea PTB_IT
> (`https://gitea.badaklng.com/api/packages/PTB_IT/maven`). Build pertama kali **harus**
> di jaringan kantor. Sesudah itu artefaknya tersimpan di `~/.m2` dan offline pun jalan.

---

## 3. Sebelum menjalankan: periksa folder `config/`

Spring Boot memuat `./config/` **otomatis**, tanpa diminta, dan isinya **menimpa**
konfigurasi yang dipaket di dalam war. Folder ini sengaja di luar git (`.gitignore`
mengunci `/config/`), jadi isinya berbeda-beda di tiap komputer.

Kalau di checkout Anda ada `config/` berisi setelan instance server, maka menjalankan
aplikasi di laptop akan ikut memakai setelan itu — termasuk alamat LDAP kantor, relay
surel, dan `blims.approval.mail.enabled`. Periksa dulu:

```bash
ls config/
```

| Berkas | Isinya | Dampaknya di laptop |
|---|---|---|
| `config/application.properties` | Setelan instance: LDAP, batas unggah, surel persetujuan, `app.login-success-url` | Ikut terpakai. Kalau `blims.approval.mail.enabled=true`, aplikasi akan mencoba mengirim surel sungguhan. |
| `config/secrets.properties` | `spring.datasource.password`, `hr-datasource.password`, `ldap.service-password` | Ikut terpakai, dan bisa menutupi sandi lokal yang Anda set lewat `BLIMS_ORA_PW`. |
| `config/oracle.properties` | Kredensial schema Oracle | Hanya dibaca `scripts/sqlblims.sh`, bukan aplikasi. |

**Saran untuk kerja di laptop:** pindahkan folder itu sementara (`mv config config.server`)
atau isi ulang dengan nilai lokal Anda sendiri. Jangan pernah mengarahkan
`BLIMS_ORA_URL` ke host produksi dari laptop — sandi produksi sudah tersedia di
`config/secrets.properties` dan kombinasi keduanya menulis ke data client sungguhan.

---

## 4. Mode 1 — Sepenuhnya lokal dengan H2

Mode ini tidak butuh Oracle, tidak butuh jaringan kantor, dan mengisi sendiri data
contohnya supaya semua layar ada isinya.

### 4.1 Menjalankan

```bash
# lewat Maven
mvn spring-boot:run -Dspring-boot.run.profiles=h2

# atau dari war yang sudah dibuild
java -jar target/blims.war --spring.profiles.active=h2
```

Boot pertama dari database kosong makan waktu **±70 detik** — Hibernate membuat 56 tabel
lalu belasan seeder mengisinya. Boot berikutnya jauh lebih cepat. Tunggu baris ini:

```
Started LaboratoryInventoryApplication in 67.509 seconds
```

### 4.2 Membuka aplikasi

**<http://localhost:8090/blims/login>**

Akun bawaan yang dibuat otomatis saat boot pertama:

| Username | Password | Peran |
|---|---|---|
| `admin` | `admin123` | ADMIN — akses penuh, termasuk CMS `/admin` dan H2 console |
| `analyst1` | `analyst123` | ANALYST |
| `analyst2` | `analyst123` | ANALYST |
| `reviewer` | `reviewer123` | ANALYST + REVIEWER |
| `manager` | `manager123` | MANAGER + REVIEWER |
| `supervisor1` | `supervisor123` | SUPERVISOR |
| `customer1` | `customer123` | VIEWER |

Daftar ini juga dicetak ke konsol saat boot pertama, di bawah judul `AKUN FALLBACK DIBUAT`.

> **Kenapa login tetap jalan walau LDAP kantor tidak terjangkau:** `SecurityConfig`
> mendaftarkan `DaoAuthenticationProvider` (akun di database lokal) **sebelum**
> `LdapAuthenticationProvider`. Akun di tabel di atas selalu diperiksa lebih dulu dan
> tidak pernah menyentuh jaringan. Yang melambat hanya percobaan login dengan username
> yang tidak ada di database — itu diteruskan ke LDAP dan menunggu timeout ±3 detik.

Sesudah login Anda diarahkan ke halaman Module Selection. Keempat module aktif:

| Module | URL |
|---|---|
| Laboratory Data | `/blims` |
| Quality Management System | `/blims/qms` |
| Manpower & Schedule | `/blims/mps` |
| Maintenance & Calibration | `/blims/mnt` |
| Inventory | `/blims/inv` |

### 4.3 Data contoh yang terisi otomatis

Profil `h2` menyalakan seluruh seeder. Boot pertama mengisi antara lain:

- **Gas Chromatography** — parameter induk `GAS-COMP`, 15 senyawa (N2, C1, CO2, C2, C3,
  iC4, nC4, neoC5, iC5, nC5, C6+, O2, HHV, …) dan titik sample pabrik (`1E-1` FEED GAS,
  `3C-2` SCRUB COLUMN, `3C-5` DE-ETHANIZER, `3C-7` DE-PROPANIZER, …)
- **Delapan sample contoh**, satu di tiap tahap alur, separuh Routine separuh Non-Routine
- **QMS** — dokumen, audit, CAPA, training, kompetensi, validasi & verifikasi, standar eksternal
- **MPS** — roster manpower
- **Maintenance & Calibration** — register alat, kalibrasi, PM
- **Inventory**, **Environment Control**, **Library**, **Runsheet**

Semua baris contoh berawalan `UJI-` dan boleh dihapus kapan saja. Seedernya idempoten —
baris yang kodenya sudah ada tidak ditimpa, jadi aman kalau aplikasi di-restart.

### 4.4 Melihat isi database (H2 Console)

**<http://localhost:8090/blims/h2-console>** — wajib login sebagai `admin` lebih dulu
(`SecurityConfig` membatasi `/h2-console/**` ke `ROLE_ADMIN`).

| Kolom | Isi |
|---|---|
| Saved Settings | `Generic H2 (Embedded)` |
| Driver Class | `org.h2.Driver` |
| JDBC URL | `jdbc:h2:file:./data-lokal/blims_lokal` |
| User Name | `sa` |
| Password | *(kosongkan)* |

JDBC URL harus **sama persis** dengan `spring.datasource.url` di
`application-h2.properties`, kalau tidak H2 akan membuat database baru yang kosong.

### 4.5 Mengulang dari nol

Database lokal cuma dua berkas. Hentikan aplikasi, hapus foldernya, jalankan lagi:

```bash
rm -rf data-lokal/
```

`data-lokal/` sudah masuk `.gitignore`, jadi tidak pernah ikut ter-commit.

> `data-lokal/blims_lokal.mv.db` **berbeda** dari `data/laboratory_db.mv.db`. Yang kedua
> adalah salinan beku data client sebelum pindah ke Oracle. Jangan pernah mengarahkan
> profil `h2` ke berkas itu.

### 4.6 Menjalankan di port lain

Berguna kalau 8090 sudah dipakai:

```bash
java -jar target/blims.war --spring.profiles.active=h2 --server.port=8099
```

---

## 5. Mode 2 — Oracle lewat Oracle SQL Developer

Produksi berjalan di Oracle XE, jadi mode ini yang paling mendekati keadaan sebenarnya:
tipe `VARCHAR2`, sequence Oracle, dan `ddl-auto=validate`.

### 5.1 Siapkan schema

Di **Oracle SQL Developer**, sambung sebagai `SYSTEM` (atau DBA lain), lalu:

```sql
CREATE USER blims_lokal IDENTIFIED BY sandi_anda;
GRANT CONNECT, RESOURCE TO blims_lokal;
ALTER USER blims_lokal QUOTA UNLIMITED ON users;
```

Beri nama yang jelas-jelas bukan produksi (`blims_lokal`, bukan `blims`) supaya tidak ada
kemungkinan salah sambung. Lalu buat koneksi baru di SQL Developer:

| Kolom | Isi |
|---|---|
| Connection Name | `BLIMS_LOKAL` |
| Username | `blims_lokal` |
| Password | `sandi_anda` |
| Hostname | `localhost` |
| Port | `1521` |
| SID / Service Name | `XE` |

### 5.2 Bangun tabelnya — pilih salah satu

**Cara A — jalankan DDL yang sudah ditinjau (sama persis dengan produksi).**

Sambung sebagai `blims_lokal`, lalu jalankan dua berkas ini **berurutan**:

```
sql/03_blims_oracle.sql                          ← 57 tabel + 44 sequence, termasuk app_*
sql/migration_20260919_inventory_location.sql    ← kolom c7/c8/c9 (Rak/Shelf/Posisi)
```

> **Jangan menjalankan `sql/01_ddl.sql` di Oracle.** Berkas itu memakai `VARCHAR`
> (dialek generik/H2), sedangkan Oracle butuh `VARCHAR2` — yang dipakai
> `03_blims_oracle.sql`. Keduanya menggambarkan skema yang sama, bedanya cuma dialek.

Tabel RBAC platform (`app_page`, `app_menu`, `app_cat`, `app_parameter`) ikut dibuat oleh
`03_blims_oracle.sql`; **isinya** diisi saat boot oleh `PlatformRbacBridge`, bukan oleh
skrip SQL. Alasannya ada di `sql/README.md`.

**Cara B — biarkan Hibernate yang membuat (hanya untuk schema sekali pakai).**

Lebih cepat kalau Anda cuma ingin melihat aplikasinya hidup di atas Oracle:

```bash
export BLIMS_ORA_DDL_AUTO=update
```

Profil `oracle` memang menyediakan tombol ini
(`spring.jpa.hibernate.ddl-auto=${BLIMS_ORA_DDL_AUTO:validate}`). **Hanya untuk schema
lokal sekali pakai** — skema hasil tebakan Hibernate tidak identik dengan DDL yang
ditinjau, jadi jangan pernah dipakai untuk menyimpulkan sesuatu tentang produksi, dan
jangan pernah diarahkan ke schema berisi data client.

### 5.3 Menjalankan

Kredensial tidak disimpan di git. Tiga cara memberikannya:

**Opsi A — variabel lingkungan**

```powershell
# PowerShell
$env:BLIMS_ORA_URL  = "jdbc:oracle:thin:@//localhost:1521/XE"
$env:BLIMS_ORA_USER = "blims_lokal"
$env:BLIMS_ORA_PW   = "sandi_anda"
mvn spring-boot:run -Dspring-boot.run.profiles=oracle
```

```bash
# Bash / Linux / macOS
export BLIMS_ORA_URL=jdbc:oracle:thin:@//localhost:1521/XE
export BLIMS_ORA_USER=blims_lokal
export BLIMS_ORA_PW=sandi_anda
mvn spring-boot:run -Dspring-boot.run.profiles=oracle
```

**Opsi B — argumen CLI**

```bash
java -jar target/blims.war --spring.profiles.active=oracle \
  --BLIMS_ORA_URL=jdbc:oracle:thin:@//localhost:1521/XE \
  --BLIMS_ORA_USER=blims_lokal \
  --BLIMS_ORA_PW=sandi_anda
```

**Opsi C — berkas `config/secrets.properties`**

```properties
spring.datasource.url=jdbc:oracle:thin:@//localhost:1521/XE
spring.datasource.username=blims_lokal
spring.datasource.password=sandi_anda
```

Perhatikan peringatan di **bagian 3**: berkas ini dimuat otomatis di **semua** profil,
jadi kalau checkout Anda sudah punya versi milik server, nilai itu yang menang.

### 5.4 Yang berbeda dari Mode 1

| | Mode 1 (H2) | Mode 2 (Oracle) |
|---|---|---|
| Data contoh | **Terisi otomatis** | **Kosong.** Semua layar module mulai dari nol. |
| Skema | Dibuat Hibernate (`ddl-auto=update`) | Dari skrip DDL, diperiksa (`ddl-auto=validate`) |
| Kolom entity baru | Otomatis ditambahkan | **Aplikasi gagal boot** sampai DDL-nya dijalankan |

**Seeder sengaja tidak pernah jalan di Oracle.** Tiap seeder punya dua kunci: propertinya
harus menyala **dan** basis datanya harus benar-benar H2. Kalau dijalankan di atas Oracle
ia mencetak `[blims.seed-xxx] DILEWATI: basis datanya bukan H2 (...)` dan tidak menulis
apa pun. Penjaga ini yang mencegah baris `UJI-` masuk ke data client, dan sengaja
dipertahankan. Untuk mencoba fiturnya, pakai Mode 1; untuk memeriksa perilaku Oracle,
daftarkan sendiri beberapa data lewat layarnya.

---

## 6. Ringkasan perbandingan

| Aspek | Mode 1 — H2 | Mode 2 — Oracle |
|---|---|---|
| Profil | `h2` | `oracle` |
| Driver | `org.h2.Driver` | `oracle.jdbc.OracleDriver` |
| URL bawaan | `jdbc:h2:file:./data-lokal/blims_lokal` | `jdbc:oracle:thin:@//localhost:1521/XE` |
| User bawaan | `sa` (sandi kosong) | `blims`, dari `BLIMS_ORA_USER` |
| Dialect | `H2Dialect` | `Oracle10gDialect` |
| `ddl-auto` | `update` | `validate`, bisa ditimpa `BLIMS_ORA_DDL_AUTO` |
| Data contoh | Ada, otomatis | Tidak ada |
| H2 Console | Aktif di `/blims/h2-console` | Nonaktif |
| Quartz scheduler | Dimatikan | Hidup (in-memory, tidak perlu tabel `QRTZ_*`) |
| Butuh jaringan | Tidak | Butuh server Oracle |
| Port bawaan | 8090 | 8090 |

Yang **sama** di kedua mode: context path `/blims`, port 8090, koneksi HR Oracle
(`hr-datasource`) dibuat malas sehingga tidak menghalangi boot walau tidak terjangkau,
dan LDAP hanya dipakai kalau username tidak ditemukan di database lokal.

---

## 7. Kalau gagal jalan

| Gejala di log | Artinya | Jalan keluar |
|---|---|---|
| `IO Error: The Network Adapter could not establish the connection` / `Connection refused` | Profil `oracle` aktif tapi tidak ada Oracle di alamat itu | Periksa `BLIMS_ORA_URL`, pastikan listener 1521 hidup. Atau pakai Mode 1. |
| `SchemaManagementException` / `missing table` / `missing column` | `ddl-auto=validate` menemukan skema tidak cocok dengan entity | Jalankan `sql/03_blims_oracle.sql` + `sql/migration_*.sql` di schema itu |
| `ORA-01017: invalid username/password` | Sandi dari `config/secrets.properties` menutupi `BLIMS_ORA_PW` | Lihat bagian 3 — pindahkan `config/` server, atau isi ulang dengan nilai lokal |
| `Port 8090 was already in use` | Sudah ada instance lain jalan | `--server.port=8099` |
| `invalid target release: 1.8` atau kelas tidak kompatibel | Build memakai JDK 11/17 | Set `JAVA_HOME` ke JDK 8 (bagian 1) |
| `Could not resolve dependencies ... com.badaklng:platform` | Belum pernah build di jaringan kantor | Build sekali di jaringan kantor, sesudah itu boleh `-o` |
| Login benar tapi ditolak | Akun dicari di LDAP karena tidak ada di database lokal | Pakai salah satu akun di tabel bagian 4.2 |
| Layar module kosong di Mode 2 | Wajar — seeder tidak jalan di Oracle | Lihat bagian 5.4 |

---

## 8. Dokumen lain

| Berkas | Isi |
|---|---|
| `README.md` | Ikhtisar project, teknologi, susunan folder |
| `docs/BUILD.md` | Rincian build Maven |
| `docs/DEPLOY.md` | Deploy ke server 8103, termasuk urutan migrasi Oracle |
| `docs/ORACLE.md` | Cutover Oracle XE, regenerasi DDL |
| `docs/STRUKTUR.md` | Peta folder, susunan kode, module mana yang aktif |
| `sql/README.md` | Isi folder `sql/`, cara membuat ulang DDL |
| `docs/KEAMANAN.md` | Penanganan kredensial |
