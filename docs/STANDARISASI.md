# Standarisasi B-LIMS ke standar pengembangan web PT Badak LNG

Dokumen ini untuk **system analyst** dan siapa pun yang mereview repo ini:
apa standarnya, apa yang sudah dikerjakan, apa yang sengaja berbeda beserta
alasannya, dan apa yang belum.

## 1. Standarnya apa

Acuan yang dipakai, semuanya nyata dan bisa dibuka:

| Acuan | Perannya |
|---|---|
| `com.badaklng:platform` (repo `platform`) | **Pustaka bersama.** Tidak boleh diubah dari sisi aplikasi. Menyediakan layar administrasi, tabel `app_*`, `PageAccessGuard`, scheduler, dan antrean surel. |
| repo `engineering` (Engineering Portal) | **Template proyek.** Bentuk `pom.xml`, profil dev/prod, `weblogic.xml`, `SecurityConfig`. |
| `http://10.10.1.187:8090/maints` (mansuite) | Contoh aplikasi jadi yang dibangun dari template itu sejak awal. |

Bentuk yang dituntut standar:

- `spring-boot-starter-parent` **2.7.18**, Java **8**
- `groupId` **com.badaklng**, `packaging` **war**, `finalName` = artifactId
- WAR di WebLogic (`SpringBootServletInitializer` + `WEB-INF/weblogic.xml`)
- Profil Maven **dev** dan **prod**
- Dependensi `platform` dari registry Maven Gitea `PTB_IT`
- Hak akses berbasis database (`app_role_page`), bukan hardcode

## 2. Kondisi awal (yang membuat review gagal)

| Temuan | Bukti |
|---|---|
| **Tidak ada `pom.xml`** | Build memakai `javac` terhadap folder berisi 100 jar lepas, lalu `jar uf` menimpa `BOOT-INF/classes` di dalam `pristine.jar` |
| Tidak ada yang mendeklarasikan dependensi | 13 jar iText dan driver PostgreSQL ikut terkirim padahal **nol** referensi di kode |
| Berkas mati ikut terkirim | `jar uf` tidak pernah menghapus entri lama — `templates/blims/mps-training.html` sudah dihapus di commit `f3bbab5` tapi tetap ada di jar produksi |
| Versi kerangka kerja tidak sesuai standar | Spring Boot 3.2.5 / Java 17 / `jakarta`, sedangkan pustaka perusahaan di 2.7.18 / Java 8 / `javax` |
| Tidak memakai pustaka bersama | Manajemen user/role ditulis sendiri, hak akses hardcode |
| Tidak ada `weblogic.xml`, profil dev/prod, `src/test`, maupun `sql/` | — |

## 3. Yang sudah dikerjakan

Dikerjakan bertahap supaya tiap langkah bisa dibuktikan sendiri-sendiri.
Semuanya di cabang, **belum di-merge ke `main`, belum di-deploy ke 8103**.

### Tahap 1 — build dengan Maven (cabang `standarisasi/maven-build`)

`pom.xml` menggantikan `javac` + tempel ke jar. Versi kerangka kerja **belum**
diubah supaya perbandingannya adil. Ditambah `weblogic.xml`, `docs/BUILD.md`;
`scripts/build.sh` memanggil `mvn`, `scripts/deploy.sh` menunjuk
`target/blims.war`.

**Bukti setara:** 256 dari 256 resource non-class identik byte-per-byte;
14 dari 14 halaman identik byte-per-byte saat diadu langsung dengan 8103.
Selisih jumlah entri (539 vs 538) adalah berkas mati yang disebut di tabel atas.

### Tahap 2a — turun ke Spring Boot 2.7.18 / Java 8 (cabang `standarisasi/platform`)

110 berkas berubah: `jakarta`→`javax` (390), `String.isBlank` (114),
`List.of` (102), `Set.of` (14), `record`→kelas (2, nama pengakses dipertahankan
persis), switch expression (2), `Map.of` berargumen→`LinkedHashMap`,
`requestMatchers`→`antMatchers`.

**Bukti:** 16 dari 16 halaman tetap identik byte-per-byte dengan 8103.

### Tahap 2b — memasang `com.badaklng:platform`

- `platform` 1.2.1 + starter quartz + mail di `pom.xml`
- `@EntityScan` / `@EnableJpaRepositories` diperluas ke `com.badaklng.platform`
- `PlatformIntegrationConfig` — component scan platform dengan tiga pengecualian
  (`HomeController`, `PasswordEncoderConfig`, `GlobalExceptionHandler`), plus
  bean `JdbcTemplate` `@Primary` (alasannya di bagian 5)
- `PlatformRbacBridge` — mengisi `app_page`/`app_menu`/`app_cat`/`app_parameter`
  dengan isian resmi platform, dan menyalin `users`/`roles`/`user_roles` ke
  `app_user`/`app_role`/`app_user_role` **satu arah**
- `BlimsOnlyFilter` — `/admin`, `/vendor/`, `/image/` dibuka; `/admin/cms`,
  `/admin/user-settings` (halaman lama milik aplikasi), dan `/profile` ditutup
- `SecurityConfig` — rantai filter terpisah `@Order(1)` untuk `/admin/**`,
  satu-satunya tempat CSRF menyala

**Bukti:** 15 halaman + halaman login identik byte-per-byte dengan 8103;
pengalihan `/`, `/login`, `/blims` sama persis; 11 layar `/admin` HTTP 200
beserta seluruh asetnya; POST tanpa token CSRF ditolak 403.

### Tahap 2c — hak akses halaman pindah ke database

- `PlatformRbacBridge.registerModulePages()` mendaftarkan **96 halaman module**
  ke `app_page`, diambil dari `RequestMappingHandlerMapping` (rute yang benar-benar
  dikenal aplikasi), bukan daftar tulisan tangan.
- `PageAccessInterceptor` menegakkan `app_role_page` pada setiap GET `/blims/**`
  yang URL-nya terdaftar. Bisa dimatikan tanpa build ulang lewat
  `app.page-access.enforce=false`.
- Hibah awal mengikuti **keputusan client 5 Agustus 2026**: role laboratorium
  (Admin, Analyst, Supervisor/Chemist, Manager) mendapat seluruh halaman module;
  role `CUSTOMER` untuk orang dept lain hanya **Laboratory Data + Library**.
  Rinciannya di `docs/RENCANA-RBAC.md`.
- `templates/error/403.html` — halaman "Akses ditolak" bergaya aplikasi,
  menggantikan halaman error bawaan Spring Boot.

**Bukti:** 15 halaman + login sebagai admin tetap identik byte-per-byte dengan
8103; pengguna uji ber-role CUSTOMER 200 di Laboratory Data & Library, **403** di
QMS/MPS/Maintenance/Inventory dan di layar administrasi akses.

### Dijalankan dari nol

Yang selama ini belum pernah diuji: menjalankan artefaknya di folder kosong
dengan database kosong — persis yang akan dilakukan orang lain yang menerima
repo ini. Ternyata **gagal boot**, dan dua sebabnya diperbaiki:

1. Migrasi pra-Spring membaca `application.properties` dengan `Properties.load()`,
   yang tidak menyentuh placeholder, sehingga sandi terbaca harfiah
   `${BLIMS_DB_PASSWORD:}`. Pada database baru koneksi itu **membuat** database
   dengan sandi harfiah tersebut, lalu HikariCP ditolak
   (`Wrong user name or password [28000]`). Di 8103 efeknya berbeda dan juga
   salah: migrasinya gagal autentikasi dan diam-diam tidak pernah berjalan.
2. `PlatformRbacBridge` berjalan sebelum `DataInitializer` menyemai tabel
   `users`/`roles`, sehingga role ADMIN tidak dapat hibah layar admin dan
   `/admin/**` membalas 403 sampai restart kedua.

Sesudah diperbaiki, di folder kosong: boot 200, login `admin` berhasil, halaman
module 200, dan `/admin/user` + `/admin/role` **200 pada boot pertama**.

### Kelengkapan struktur

| Item standar | Status |
|---|---|
| `pom.xml` pola engineering | Ada |
| Profil `dev` / `prod` | Ada (`application-dev.properties`) |
| `weblogic.xml` | Ada |
| `src/test/java` | Ada — 2 uji, `mvn test` hijau |
| `sql/01_ddl.sql` | Ada — **dihasilkan** dari pemetaan JPA, bukan ditulis tangan |
| Registry Gitea PTB_IT | Ada (`<repositories>` + `<distributionManagement>`) |

## 4. Cara membuktikan "desain tidak berubah"

Aturan dari pemilik pekerjaan: **desain, tampilan, dan fitur tidak boleh
berubah; yang berubah hanya struktur dan arsitektur.** Karena itu setiap tahap
diuji begini, bukan diklaim:

1. Salin database produksi ke folder uji (`/home/alfian/blims-t4/data/`).
2. Jalankan war di port lain (8127).
3. Login ke kedua instance, ambil halaman yang sama, `cmp` byte-per-byte.

Database asli dan instance 8103 tidak pernah disentuh. Skrip pembandingnya
`/tmp/paritas.sh` (ada di catatan kerja, bukan di repo karena berisi alamat
lokal).

## 5. Yang sengaja berbeda dari template, dengan alasannya

| Beda | Alasan |
|---|---|
| Tidak memakai `spring-boot-starter-data-ldap` | `service/LdapService` memakai `javax.naming` (JNDI) bawaan JDK, bukan `LdapTemplate`. Menambah dependensi yang tidak dipakai justru menyalahi maksud standar. |
| Tidak memakai actuator + Prometheus | Belum ada sistem pemantauan yang menunjuk instance ini, dan `BlimsOnlyFilter` menutup `/actuator`. Ditambahkan kalau nanti dipantau. |
| Tidak memakai Lombok | Tidak ada kelas aplikasi yang memakainya. |
| `context-path` tetap `/`, bukan `/blims` | Seluruh route aplikasi **sudah** membawa awalan `/blims` di dalam kodenya. Memindahkannya ke `context-path` akan menggandakan awalan (`/blims/blims/...`) dan mengubah semua URL yang sudah dipakai client. |
| Autentikasi tidak memakai `CustomAuthenticationProvider` platform | Aplikasi ini punya `DaoAuthenticationProvider` + `LdapAuthenticationProvider` sendiri yang sudah berjalan di produksi dengan direktori eDirectory Badak. Menggantinya = mengubah perilaku login. Ditinjau ulang saat Tahap 2c. |
| CSRF hanya menyala di `/admin/**` | Menyalakannya global membuat ratusan form lama gagal POST. Bertahap, bukan sekaligus. |
| Bean `JdbcTemplate` `@Primary` ditambahkan | Aplikasi punya **dua** DataSource. Karena `hrJdbcTemplate` (Oracle HR, baca-saja) sudah ada, auto-configuration Boot mundur dan tidak membuat `JdbcTemplate` untuk database aplikasi — sehingga permintaan `JdbcTemplate` menurut tipe diam-diam menerima koneksi HR. `AppJobRunner` milik platform menjalankan SQL bebas lewat `JdbcTemplate`; tanpa bean ini SQL itu akan jalan di database HR. Ada uji regresinya di `src/test/java`. |

## 6. Yang belum

1. **Penjagaan aksi tulis (POST)** dengan `requireAction(url, "CREATE"/...)`,
   plus penyembunyian tombol di template dengan `hasAction(...)`. Halaman
   berparameter (`/blims/qms/docs/{id}`) juga belum terdaftar.
2. **Alur approval atasan** untuk permintaan dari dept lain, dan keputusan
   client untuk role `REVIEWER` + `VIEWER` — lihat `docs/RENCANA-RBAC.md`.
3. **Deploy ke 8103.** Masih menjalankan jar lama. Menunggu review.
4. Temuan keamanan lama yang belum ditutup: `/h2-console` masih dapat dibuka
   admin, akun bawaan `admin/admin123`, CSRF global. Lihat `docs/KEAMANAN.md`.
