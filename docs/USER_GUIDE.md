# Panduan Pengguna & Pengembang: Menjalankan B-LIMS

Dokumen ini berisi panduan lengkap untuk menjalankan dan mengonfigurasi aplikasi **B-LIMS (Badak Laboratory Information Management System)** baik dalam mode **Lokal Mandiri (H2 Database)** maupun mode **Koneksi Oracle Database (Oracle XE / Oracle SQL Developer)**.

---

## 1. Prasyarat Lingkungan (Prerequisites)

Sebelum menjalankan aplikasi, pastikan perangkat Anda telah terinstal:
- **Java Development Kit (JDK)**: Versi 8 (OpenJDK 1.8 atau Eclipse Temurin 8).
  ```bash
  java -version
  ```
- **Apache Maven**: Versi 3.8 ke atas.
  ```bash
  mvn -version
  ```
- *(Opsional untuk mode Oracle)*: **Oracle Database 11g XE / 19c** dan client **Oracle SQL Developer**.

---

## 2. Mode 1: Menjalankan Sepenuhnya Lokal dengan H2 Database

Mode ini dirancang agar pengembang dapat langsung menjalankan seluruh fitur B-LIMS di komputer lokal tanpa memerlukan instalasi database Oracle maupun koneksi jaringan perusahaan.

### 2.1 Menjalankan Aplikasi
Gunakan profil Spring Boot `h2`:

```bash
# Menggunakan Maven Spring Boot Plugin:
mvn spring-boot:run -Dspring-boot.run.profiles=h2

# Atau jika sudah dibuild menjadi file WAR:
java -jar target/blims.war --spring.profiles.active=h2
```

### 2.2 Mengakses Aplikasi
- **URL Aplikasi**: [http://localhost:8090/blims/](http://localhost:8090/blims/)
- **Akun Bawaan (Default Accounts)**:
  | Username | Password | Role / Hak Akses |
  |---|---|---|
  | `admin` | `admin123` | Administrator (Akses Penuh CMS, Konfigurasi, Master, & Modul) |
  | `analyst1` | `password` | Lab Analyst (Input Hasil Uji, Sample Verification) |
  | `supervisor1` | `password` | Lab Supervisor (Approval & Validasi Sample) |

### 2.3 Mengakses H2 Console (Database GUI)
Aplikasi menyediakan konsol berbasis web untuk melihat dan memanipulasi data lokal secara langsung:
- **URL Konsol**: [http://localhost:8090/blims/h2-console](http://localhost:8090/blims/h2-console)
- **Konfigurasi Login H2 Console**:
  - **Saved Settings**: `Generic H2 (Embedded)`
  - **Driver Class**: `org.h2.Driver`
  - **JDBC URL**: `jdbc:h2:file:./data-lokal/blims_lokal`
  - **User Name**: `sa`
  - **Password**: *(kosongkan)*
- Klik tombol **Connect**.

### 2.4 Karakteristik Mode H2
- Database disimpan dalam file lokal `./data-lokal/blims_lokal.mv.db` (otomatis diabaikan oleh `.gitignore`).
- Hibernate secara otomatis membangun dan memperbarui skema (`ddl-auto=update`).
- Data awal (seeder) secara otomatis terisi saat pertama kali dijalankan (Master item, modul QMS, MPS Manpower, gas chromatography, dan sampel pengujian).
- Koneksi HR eksternal dan scheduler otomatis diisolasi sehingga tidak menyebabkan error jika koneksi perusahaan tidak tersedia.

---

## 3. Mode 2: Menjalankan dengan Database Oracle / Oracle SQL Developer

Mode ini digunakan saat menguji integrasi dengan database Oracle XE atau server database staging/produksi.

### 3.1 Persiapan Schema di Oracle SQL Developer
1. Buka **Oracle SQL Developer**.
2. Buat koneksi administratif (misalnya via user `SYSTEM` atau DBA).
3. Buat user/schema untuk B-LIMS (jika belum ada):
   ```sql
   CREATE USER blims IDENTIFIED BY sandi_anda;
   GRANT CONNECT, RESOURCE TO blims;
   ALTER USER blims QUOTA UNLIMITED ON users;
   ```
4. Hubungkan SQL Developer menggunakan user `blims`:
   - **Connection Name**: `BLIMS_LOCAL`
   - **Username**: `blims`
   - **Password**: `sandi_anda`
   - **Hostname**: `localhost` (atau IP server database)
   - **Port**: `1521`
   - **SID / Service Name**: `XE`
5. Eksekusi skrip DDL pendukung secara bertahap pada schema `blims`:
   - `sql/01_ddl.sql` (seluruh sequence, tabel, constraint, dan index aplikasi)
   - `sql/03_blims_oracle.sql` (varian DDL yang sama untuk dialek Oracle)
   - `sql/migration_20260919_inventory_location.sql` (kolom lokasi rak inventory)

   Tabel RBAC platform (`app_page`, `app_menu`, `app_cat`, `app_parameter`) **tidak** punya
   berkas SQL: isiannya dikerjakan saat boot oleh `PlatformRbacBridge`. Alasannya ada di
   `sql/README.md`.

### 3.2 Konfigurasi Parameter Koneksi
Kredensial database tidak disimpan di dalam repositori Git. Anda dapat memberikannya melalui **Environment Variables** atau **CLI Arguments**:

#### Opsi A: Menggunakan Environment Variables
- **PowerShell (Windows)**:
  ```powershell
  $env:BLIMS_ORA_URL = "jdbc:oracle:thin:@//localhost:1521/XE"
  $env:BLIMS_ORA_USER = "blims"
  $env:BLIMS_ORA_PW = "sandi_anda"
  mvn spring-boot:run -Dspring-boot.run.profiles=oracle
  ```
- **Bash / Linux / macOS**:
  ```bash
  export BLIMS_ORA_URL=jdbc:oracle:thin:@//localhost:1521/XE
  export BLIMS_ORA_USER=blims
  export BLIMS_ORA_PW=sandi_anda
  mvn spring-boot:run -Dspring-boot.run.profiles=oracle
  ```

#### Opsi B: Menggunakan CLI Arguments Langsung
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=oracle -Dspring-boot.run.arguments="--BLIMS_ORA_URL=jdbc:oracle:thin:@//localhost:1521/XE --BLIMS_ORA_USER=blims --BLIMS_ORA_PW=sandi_anda"
```

#### Opsi C: Menggunakan File Rahasia Lokal (`config/secrets.properties`)
Buat file `config/secrets.properties` di folder proyek (file ini otomatis diabaikan oleh `.gitignore`):
```properties
spring.datasource.url=jdbc:oracle:thin:@//localhost:1521/XE
spring.datasource.username=blims
spring.datasource.password=sandi_anda
```
Lalu jalankan aplikasi seperti biasa:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=oracle
```

### 3.3 Karakteristik Mode Oracle
- Menggunakan `Oracle10gDialect` yang kompatibel dengan Oracle Database 11g XE ke atas.
- Menggunakan skema validasi ketat (`spring.jpa.hibernate.ddl-auto=validate`) untuk menjamin konsistensi data produksi.
- Pool koneksi dibatasi (HikariCP max 10 koneksi) dengan proteksi kebocoran koneksi (`leak-detection-threshold`).
- Konsol H2 otomatis dimatikan.

---

## 4. Perbandingan Konfigurasi (Reference Matrix)

| Aspek | Mode Lokal H2 (`-Dspring-boot.run.profiles=h2`) | Mode Oracle (`-Dspring-boot.run.profiles=oracle`) |
|---|---|---|
| **Driver Class** | `org.h2.Driver` | `oracle.jdbc.OracleDriver` |
| **URL Default** | `jdbc:h2:file:./data-lokal/blims_lokal` | `jdbc:oracle:thin:@//localhost:1521/XE` |
| **Username Default** | `sa` | `blims` |
| **Password Default** | *(kosong)* | Mengambil dari `BLIMS_ORA_PW` |
| **Hibernate Dialect** | `org.hibernate.dialect.H2Dialect` | `org.hibernate.dialect.Oracle10gDialect` |
| **DDL Mode** | `update` (otomatis dibuat/diperbarui) | `validate` (skema wajib sesuai DDL) |
| **H2 Web Console** | Aktif di `/blims/h2-console` | Nonaktif |
| **Ketergantungan Eksternal**| Nol (bisa dijalankan offline) | Membutuhkan Oracle Database Server |

---

## 5. Build dan Pengemasan (Packaging)

Untuk menghasilkan artefak pengiriman (WAR):
```bash
mvn clean package -DskipTests
```
Hasil file WAR akan berada di `target/blims.war`. File ini dapat dijalankan langsung menggunakan perintah:
```bash
java -jar target/blims.war --spring.profiles.active=h2
```
atau di-deploy ke servlet container / application server standar (Apache Tomcat / Oracle WebLogic).
