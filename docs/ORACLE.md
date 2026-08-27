# B-LIMS di atas Oracle XE 11.2

**Sudah pindah 24 Agustus 2026, 02:50 UTC.** Instance 8103 tidak lagi memakai H2.

> **26 Agustus 2026 — H2 dicabut seluruhnya.** Sampai tanggal itu Oracle hanya
> menang karena produksi menyetel `spring.profiles.active=oracle` dari luar jar;
> konfigurasi BAWAAN di dalam jar masih menunjuk `jdbc:h2:file:./data/laboratory_db`.
> Artinya `java -jar blims.war` tanpa profil tetap **berhasil boot** — di atas basis
> data yang salah, tanpa satu pun peringatan. Sekarang Oracle adalah bawaannya,
> `application-oracle.properties` tinggal keterangan kosong, driver H2 turun ke
> `<scope>test</scope>` sehingga **tidak ikut di dalam war**, dan konsol H2 dimatikan.
> Satu-satunya H2 yang tersisa adalah basis data di memori untuk `mvn test`, supaya
> uji otomatis tidak butuh server basis data.
>
> Akibatnya untuk kerja di laptop: profil `dev` tidak lagi punya basis data sendiri.
> Ia butuh **schema Oracle terpisah** (mis. `blims_dev`) yang diberikan lewat
> `BLIMS_ORA_URL` / `BLIMS_ORA_USER` / `BLIMS_ORA_PW`. Mengarahkannya ke schema
> `blims` di 10.10.1.187 berarti setiap percobaan menulis ke data client sungguhan —
> jangan. Schema `blims` sendiri cuma punya CONNECT + RESOURCE, jadi ia **tidak bisa
> membuat user baru**; permintaan schema dev harus lewat yang memegang DBA.

## Kenapa pindah

H2 embedded dipakai sejak awal sebagai basis data pengembangan, lalu ikut
terbawa ke produksi. Ia satu berkas di satu mesin: tidak ada backup terjadwal,
tidak bisa diakses aplikasi lain, dan tidak ada DBA yang mengawasi. Oracle XE
sudah berjalan di server yang sama (port 1521) dan dipakai selusin sistem lain
di sini.

## Bukti pemindahannya

```
HHH000400: Using dialect: org.hibernate.dialect.Oracle10gDialect
Started LaboratoryInventoryApplication in 10.305 seconds
```

`ddl-auto=validate` lolos tanpa satu pun keluhan, nol baris ERROR, delapan
halaman alur sample balas 200/302.

### Datanya cocok, dihitung dari dua sisi

| Tabel | H2 (berkas beku) | Oracle |
|---|---|---|
| `BLIMS_SAMPLE` | 8 (id tertinggi 484) | 8 |
| `BLIMS_SAMPLE_TEST` | 13 | 13 |
| `BLIMS_MASTER_ITEM` | 568 | 568 |
| `ACTIVITY_LOGS` | 17.933 | 17.933 |

Total **21.273 baris ke 56 tabel**, 59 foreign key menyala kembali dengan
`ENABLE VALIDATE` — jadi keterkaitan antar barisnya terbukti utuh, bukan
sekadar tersimpan — 43 sequence disetel ulang, **nol peringatan**.

> Angka 8 sample sempat mencurigakan karena sequence-nya di 485. Diperiksa
> ulang dengan membuka berkas H2 beku secara baca-tulis, supaya pemulihan
> MVStore ikut jalan: memang 8 baris dengan id tertinggi 484. ID-nya renggang
> karena baris uji dihapus dari waktu ke waktu, bukan karena salinannya
> terpotong.

### Uji sesudah pindah

`cek-alur`, `cek-jadwal`, `cek-register-rutin` — SEMUA LOLOS. `cek-jserror`
bersih. `cek-metode-alat` melewati tiga pemeriksaan kolom Preparation karena
instance ini kebetulan tidak punya sample di tahap itu sehingga kepala tabelnya
belum dirender; skripnya diperbaiki supaya melaporkan DILEWATI, bukan GAGAL.

`cek-gc` sengaja **tidak** dijalankan di sini — ia menulis hasil uji sungguhan.

## Jalan pulang

Masih ada dan masih murah. Berkas H2-nya **tidak disentuh sama sekali** —
tidak dihapus, tidak ditulis, hanya berhenti dipakai.

```bash
sed -i '/^spring.profiles.active=oracle/d' /home/alfian/labcore/application.properties
cp -f /home/alfian/xlims-work/tpl-backups/secrets.properties-sebelum-cutover-20260824 \
      /home/alfian/labcore/config/secrets.properties
cp -f /home/alfian/xlims-work/tpl-backups/jar-sebelum-cutover-oracle-20260824.jar \
      /home/alfian/labcore/laboratory-inventory-1.0.0.jar
kill -9 $(systemctl show xlims-8103.service -p MainPID --value)
```

**Jangan hapus `labcore/data/laboratory_db.mv.db`** sampai Oracle berjalan
mulus beberapa hari. Salinan beku H2 pra-cutover masih ada di
`backup/data-h2-lama/` dan di `/home/alfian/xlims-work/tpl-backups/`.
(`blims-oracle/snapshot/h2-cutover.mv.db` sudah dihapus 27 Agu 2026 bersama
seluruh folder `blims-oracle/` — lihat bagian berikutnya.)

## Bentuknya sekarang

| | |
|---|---|
| Schema | `blims`, `DEFAULT TABLESPACE users`, kuota **500 MB** (terpakai ~12 MB), hak `CONNECT` + `RESOURCE` saja |
| Dialect | `Oracle10gDialect` — XE 11.2 belum punya identity column maupun `OFFSET/FETCH` |
| `ddl-auto` | `validate`, bukan `update`: skema dibangun dari DDL yang ditinjau, bukan ditebak Hibernate saat boot |
| Kolam koneksi | maksimum 10, leak detection menyala |
| DDL | `sql/03_blims_oracle.sql` — **dihasilkan**, jangan disunting tangan |
| Kredensial | `labcore/config/secrets.properties` (0600). **Satu definisi saja** — profil `oracle` sengaja tidak menyebut `spring.datasource.password`, supaya pemenangnya tidak bergantung pada aturan prioritas config-data Spring Boot |

Membuat ulang DDL-nya sesudah kelas `@Entity` berubah:

```bash
mvn -o test -Dtest=BuatDdlOracleTest -DfailIfNoSpecifiedTests=false \
    -Dblims.buat-ddl=/tmp/blims_oracle_ddl.sql
```

Menyalin data H2 ke Oracle lagi kalau perlu mengulang:

```bash
mvn -o test -Dtest=SalinH2KeOracleTest -DfailIfNoSpecifiedTests=false \
    -DargLine="-Doracle.jdbc.timezoneAsRegion=false" \
    -Dblims.salin.h2=<jalur-salinan-tanpa-.mv.db> \
    -Dblims.salin.ora.url=... -Dblims.salin.ora.user=... -Dblims.salin.ora.pw=... \
    -Dblims.salin.kosongkan=ya
```

## Akses DBA

Akun `alfian` anggota grup `dba`, dan itulah yang dipakai Oracle untuk
autentikasi sistem operasi:

```bash
export ORACLE_HOME=/u01/app/oracle/product/11.2.0/xe
export ORACLE_SID=XE
export PATH=$ORACLE_HOME/bin:$PATH
export LD_LIBRARY_PATH=$ORACLE_HOME/lib
sqlplus -S "/ as sysdba"
```

Tidak perlu sandi, tidak perlu `sudo`. Untuk masuk sebagai user aplikasi:

```bash
bash /home/alfian/B-LIMS/scripts/sqlblims.sh            # interaktif
bash /home/alfian/B-LIMS/scripts/sqlblims.sh @kueri.sql # jalankan berkas
```

**Pindah 27 Agu 2026.** Dulu letaknya `/home/alfian/blims-oracle/bin/sqlblims.sh`;
folder `blims-oracle/` sudah dihapus dan isinya yang masih terpakai pindah ke
dalam repo: skripnya ke `scripts/`, kredensial schema `blims` ke
`config/oracle.properties` (tetap di luar git lewat aturan `/config/` di
`.gitignore`, sama seperti `secrets.properties`). Sandi di berkas itu identik
dengan `spring.datasource.password`, jadi tidak ada rahasia yang hilang.

## Jebakan yang sudah kena, semuanya sekali

### `ORA-01882: timezone region not found`

Penyalinan pertama gagal di sini. Driver Oracle menolak zona waktu JVM-nya.
Penawarnya `-Doracle.jdbc.timezoneAsRegion=false` — dan ternyata seluruh
aplikasi Tomcat lain di server ini sudah memasangnya sejak lama. Aplikasi
B-LIMS sendiri tidak terkena karena systemd menjalankannya dengan zona waktu
bawaan; yang terkena JVM fork milik Maven Surefire.

### `VARCHAR2` dibatasi 4000 **bita**, bukan karakter

Kolom `notes` sempat dibuat 8000 dan Hibernate memetakannya ke tipe `LONG` —
tipe usang yang cuma boleh satu per tabel dan tidak bisa dipakai di kebanyakan
ekspresi SQL. Diturunkan ke 4000.

Dan batas itu **bita**: basis datanya AL32UTF8, em-dash di setiap baris jejak
makan 3 bita, jadi 4000 karakter bisa jadi jauh lebih dari 4000 bita dan gagal
`ORA-12899` padahal lolos di H2. `BlimsService.rapikanCatatan` memangkas
berdasarkan panjang UTF-8 dengan sisa 100 bita sebagai pengaman, dan memotong
per karakter supaya tidak membelah rangkaian UTF-8.

### Identifier maksimum 30 karakter

`uk_number_sequence_group_period` panjangnya 31. Dipendekkan jadi
`uk_numseq_group_period`. Sesudahnya: 0 identifier > 30 karakter, terpanjang 28.

### Strategi penamaan Spring Boot wajib ikut waktu membuat DDL

Tanpa `SpringPhysicalNamingStrategy` dan `SpringImplicitNamingStrategy`,
`sampleCode` jadi kolom `sampleCode`, bukan `sample_code`. DDL-nya terlihat
wajar, jalan tanpa error, lalu gagal `validate` dengan "missing column" untuk
hampir setiap tabel.

### `ddl-auto=update` tidak pernah mengubah kolom yang sudah ada

Ia hanya MENAMBAH. Karena itu profil Oracle memakai `validate` — supaya
ketidakcocokan berhenti dengan pesan jelas, bukan diam-diam jadi tabel setengah
jadi.

### Sequence baru mulai dari 1

Relevan untuk H2, bukan Oracle. `BlimsSkemaMigrasi.selaraskanSequence()`
menggeser setiap `SEQ_*` ke `MAX(kunci) + 1` saat boot, dan **melewatinya di
Oracle** — di sana sequence-nya sudah disetel alat migrasi. Kunci primernya
dibaca dari metadata JDBC, bukan ditebak `"id"`: tabel `app_*` milik pustaka
platform memakai nama lain.

### Bean `JdbcTemplate` polos menunjuk ke Oracle HR

`HrDataSourceConfig` sudah mendaftarkan `hrJdbcTemplate`, sehingga autoconfigure
Spring Boot tidak membuat yang bawaan. Kode yang butuh JDBC langsung ke basis
data utama harus meminta `DataSource` dengan `@Qualifier("dataSource")`.

## Instance ini berbagi Oracle dengan selusin aplikasi lain

MOTOR_OVERHAUL, DOR, BADAKLNG_CLONE, BADAK_UTIL, SIMPER, SES_USER, BGUEST,
WHOUSE, INTERN, BIFAMS, BIFAMS_FS, SHEQADMIN, HR_USER.

Sesudah B-LIMS ikut masuk: `processes` 92/300, `sessions` 95/500 — dan jumlah
sesi aplikasi lain **tidak berubah sama sekali**. Kuota 500 MB dan kolam koneksi
10 dipatok justru supaya tetap begitu: batas `processes`/`sessions` milik
seluruh instance, dan kolam yang membengkak akan muncul sebagai `ORA-00020` di
aplikasi orang lain, bukan di sini.

> **Peringatan yang bukan urusan B-LIMS tapi perlu diketahui.** Sebelas aplikasi
> itu menyimpan datanya di tablespace **SYSTEM**, bukan USERS. SYSTEM cuma bisa
> tumbuh sampai 600 MB, sudah terpakai 380 MB, dan ruang bebas di dalam
> datafile-nya tinggal 2 MB. Sisa pertumbuhannya ±220 MB untuk sebelas aplikasi
> bersama-sama. B-LIMS sengaja memakai USERS, jadi tidak menambah tekanan itu.

## Yang masih terbuka

- **Penjagaan `''` untuk penulisan baru.** Data yang pindah bersih — nol dari 98
  kolom `NOT NULL` bertipe teks berisi string kosong — tapi belum ada yang
  mencegah kode di masa depan menulis `""` ke kolom itu. Di Oracle `''` sama
  dengan NULL, jadi akan gagal `ORA-01400`. Ulangi auditnya dengan
  `scripts/audit-notnull.py`.
- **Cadangan terjadwal.** Salah satu alasan pindah adalah supaya ada DBA dan
  backup yang mengawasi; itu belum diatur.
- **Arsipkan H2** setelah Oracle mulus beberapa hari.
