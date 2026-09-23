# Panduan Menjalankan B-LIMS di Lingkungan Lokal dengan H2 Database

Dokumen ini mendokumentasikan langkah-langkah lengkap dan teknis untuk menyiapkan, mem-build, dan menjalankan proyek **B-LIMS** secara lokal di web browser menggunakan basis data **H2 (Embedded)**, persis seperti yang telah dieksekusi dan diverifikasi pada sistem ini.

---

## 1. Prasyarat Lingkungan (Environment Prerequisites)

Pastikan dependensi sistem berikut telah terpasang:
- **Java**: JDK 17 (Temurin 17.0.16) atau JDK 8 (Spring Boot 2.7.18 kompatibel penuh dengan Java 8 maupun Java 17).
- **Maven**: Apache Maven 3.9+ (tersedia melalui SDKMAN di `~/.sdkman/candidates/maven/current` atau paket sistem).
- **Pustaka Platform**: `com.badaklng:platform:1.2.1` sudah terinstal di repositori lokal Maven (`~/.m2/repository/com/badaklng/platform/1.2.1`).
- **Web Browser**: Google Chrome, Mozilla Firefox, atau browser pilihan lainnya.

---

## 2. Pemeriksaan Port (Port Availability Check)

Secara bawaan konfigurasi lokal (`application-h2.properties`), B-LIMS berjalan di port `8090`. Namun jika port `8090` sudah dipakai oleh aplikasi lain (misal Apache Tomcat atau service lain), tentukan port alternatif (misalnya `8085`).

Periksa ketersediaan port:
```bash
# Periksa apakah port 8090 sedang digunakan:
ss -tuln | grep 8090
# atau
fuser 8090/tcp

# Periksa ketersediaan port alternatif 8085:
ss -tuln | grep 8085
```

---

## 3. Kompilasi & Build Proyek

Masuk ke direktori proyek B-LIMS:
```bash
cd /home/vi/Projects/pkl/MEGA_LIMS/B-LIMS
```

### Opsi A: Verifikasi Kompilasi (Cepat)
Untuk memverifikasi bahwa seluruh source code (147 file Java) dan test berhasil dikompilasi tanpa galat:
```bash
mvn test-compile
```

### Opsi B: Packaging Menjadi WAR
Untuk mem-build artefak final `target/blims.war`:
```bash
mvn clean package -DskipTests
```
Artefak `target/blims.war` (~88 MB) akan dihasilkan dan siap dijalankan dengan embedded container.

---

## 4. Menjalankan Aplikasi (Run Application)

### Cara 1: Menjalankan file WAR (Metode yang Digunakan)
Jalankan file WAR dengan mengaktifkan profil `h2`. Jika port `8090` sedang dipakai service lain, tentukan port dengan `--server.port=8085`:

```bash
cd /home/vi/Projects/pkl/MEGA_LIMS/B-LIMS

# Jika port 8090 sedang dipakai aplikasi lain (jalankan di 8085):
java -jar target/blims.war --spring.profiles.active=h2 --server.port=8085

# Atau jika port 8090 kosong/bebas:
java -jar target/blims.war --spring.profiles.active=h2
```

### Cara 2: Menjalankan Langsung via Maven
```bash
cd /home/vi/Projects/pkl/MEGA_LIMS/B-LIMS

# Dengan override port:
mvn spring-boot:run -Dspring-boot.run.profiles=h2 -Dspring-boot.run.arguments="--server.port=8085"

# Pada port bawaan (8090):
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

---

## 5. Karakteristik Profil `h2`

Profil `h2` (`application-h2.properties`) mengkonfigurasi aplikasi dengan perilaku khusus untuk pengujian lokal tanpa memerlukan server Oracle eksternal:

| Konfigurasi | Nilai | Penjelasan |
| :--- | :--- | :--- |
| **JDBC URL** | `jdbc:h2:file:./data-lokal/blims_lokal;DB_CLOSE_ON_EXIT=FALSE;AUTO_RECONNECT=TRUE` | Database berbasis file lokal di folder `data-lokal/` |
| **Driver** | `org.h2.Driver` | Driver H2 runtime |
| **Dialect** | `org.hibernate.dialect.H2Dialect` | Dialek Hibernate untuk H2 |
| **DDL Auto** | `update` | Hibernate otomatis membuat dan memperbarui tabel |
| **H2 Console** | `enabled=true`, path: `/h2-console` | Web UI untuk menginspeksi tabel dan query SQL |
| **Seeder Data** | `blims.seed-contoh=true`, `blims.seed-gas=true`, `blims.seed-mps=true`, dll. | Otomatis menginjeksi sample data pengujian dan master data |
| **Quartz Scheduler** | `spring.quartz.auto-startup=false` | Mematikan background scheduler saat testing lokal |
| **HR Oracle Datasource** | `hr-datasource.initialization-fail-timeout=-1` | Mencegah error jika koneksi HR Oracle offline |

---

## 6. Mengakses Aplikasi di Browser

Setelah startup selesai (ditandai dengan log `Tomcat started on port(s): 8085 (http) with context path '/blims'` dan `Started LaboratoryInventoryApplication`):

### 1. Buka Aplikasi di Browser
Buka browser dan arahkan ke alamat:
👉 **[http://localhost:8085/blims/](http://localhost:8085/blims/)**

Atau buka langsung via terminal Linux:
```bash
xdg-open http://localhost:8085/blims/
```

Sistem akan otomatis mengarahkan ke halaman pilihan modul (`/blims/modules-select`) atau halaman login (`/blims/login`).

### 2. Kredensial Login Bawaan (Default Credentials)

| Username | Password | Peran (Role) | Akses Utama |
| :--- | :--- | :--- | :--- |
| `admin` | `admin123` | Administrator | Seluruh Modul + Menu Admin + H2 Console |
| `analyst1` | `password` | Lab Analyst | Modul Sample, GC, Result Entry |
| `supervisor1` | `password` | Supervisor | Review & Approval Alur Sampel |

---

## 7. Mengakses H2 Database Console

H2 Database Console memungkinkan inspeksi data, tabel, dan eksekusi query SQL langsung dari browser.

1. Pastikan Anda sudah login ke aplikasi sebagai **`admin`** di browser yang sama.
2. Buka URL:
   👉 **[http://localhost:8085/blims/h2-console](http://localhost:8085/blims/h2-console)**
3. Pada form login H2 Console, masukkan parameter persis berikut:
   - **Saved Settings**: `Generic H2 (Embedded)`
   - **Driver Class**: `org.h2.Driver`
   - **JDBC URL**: `jdbc:h2:file:./data-lokal/blims_lokal`
   - **User Name**: `sa`
   - **Password**: *(kosongkan / biarkan kosong)*
4. Klik tombol **Connect**. Anda dapat langsung melihat tabel `SAMPLE`, `SAMPLE_TEST_RESULT`, `APP_USER`, `APP_ROLE`, dll.

---

## 8. Verifikasi Otomatis Melalui Terminal (Opsional)

Jika ingin memverifikasi status aplikasi tanpa membuka browser:

```bash
# 1. Tes redirect landing page:
curl -i http://localhost:8085/blims/

# 2. Tes login dengan akun admin dan simpan cookie session:
curl -i -c /tmp/cookies.txt -d "username=admin&password=admin123" -X POST http://localhost:8085/blims/login

# 3. Akses H2 console menggunakan session cookie yang valid:
curl -i -b /tmp/cookies.txt http://localhost:8085/blims/h2-console/
```

---

## 9. Menghentikan Aplikasi (Shutdown)

- Jika dijalankan di terminal foreground: tekan `Ctrl + C`.
- Jika dijalankan sebagai background process / daemon:
  ```bash
  # Cari PID proses:
  fuser 8085/tcp
  # Hentikan proses:
  kill <PID>
  ```
File database lokal tersimpan aman di `./data-lokal/blims_lokal.mv.db` dan akan dimuat kembali pada startup berikutnya.
