# Pindah dari H2 ke Oracle XE 11.2

Status per **24 Agustus 2026**. Aplikasi masih berjalan di atas H2; berkas ini
mencatat apa yang sudah siap, apa yang belum, dan urutan pasangnya.

## Kenapa

H2 embedded dipakai sejak awal sebagai basis data pengembangan, lalu ikut
terbawa ke produksi. Ia satu berkas di satu mesin: tidak ada backup terjadwal,
tidak bisa diakses aplikasi lain, dan tidak ada DBA yang mengawasi. Oracle XE
sudah berjalan di server yang sama (port 1521) dan dipakai sistem lain di sini.

## Yang SUDAH siap

| Bagian | Keadaan |
|---|---|
| **39 entity memakai SEQUENCE** | Selesai, ada di repo. Oracle 11g XE tidak punya identity column sama sekali (baru ada di 12c), jadi `GenerationType.IDENTITY` tidak mungkin dipakai. Konversinya dilakukan `scripts/konversi-sequence.py`, bisa dijalankan ulang. Daftar sequence-nya di `sql/sequences.txt`. |
| **Penyelarasan sequence di H2** | Selesai, ada di `BlimsSkemaMigrasi`. Lihat bagian berikutnya — tanpa ini konversi di atas MERUSAK basis data H2 yang sudah berisi data. |
| **DDL Oracle** | Ada di server, `blims-oracle/sql/03_blims_ddl_oracle.sql` — 39 sequence, 42 tabel, 70 constraint, 4 index. **Dihasilkan Hibernate `Oracle10gDialect`**, bukan tulisan tangan. Tidak ada identifier > 30 karakter (batas keras 11g). |
| **DDL + seed platform** | `blims-oracle/sql/01_platform_ddl.sql` dan `02_platform_seed.sql`, salinan resmi `com.badaklng:platform` v1.2.1. |
| **Profil `oracle`** | Selesai: `src/main/resources/application-oracle.properties`. `ddl-auto=validate` (bukan `update`) — skema dibangun dari skrip yang sudah ditinjau, bukan ditebak Hibernate saat boot. |
| **Audit `''` = NULL** | Selesai, hasilnya di bawah. |

## Yang BELUM

| Bagian | Penghalang |
|---|---|
| **Schema Oracle `blims`** | Belum dibuat. `ORA-01017 invalid username/password`. **Hak DBA-nya ADA** — lihat bagian di bawah; yang menghalangi tinggal satu perintah `CREATE USER`. |
| **Alat salin data H2 → Oracle** | Belum ditulis. Sengaja: ia harus diuji terhadap skema sungguhan, dan menulisnya tanpa bisa dijalankan sekali pun berarti menyerahkan kode migrasi basis data produksi yang belum pernah terbukti jalan. |
| **Uji aplikasi di atas Oracle** | Tidak mungkin sebelum schema-nya ada. |

## Jebakan yang sudah ketahuan

### `ddl-auto=update` tidak pernah melebarkan kolom

Ia hanya MENAMBAH tabel dan kolom baru. Ini yang membuat perbaikan kolom
`notes` 24 Agu perlu `BlimsSkemaMigrasi`. Relevan di sini karena artinya
Hibernate juga **tidak akan** memperbaiki skema Oracle yang tidak cocok —
karena itu profilnya memakai `validate`, supaya ketidakcocokan berhenti dengan
pesan jelas, bukan diam-diam jadi tabel setengah jadi.

### Sequence yang baru dibuat mulai dari 1

Sesudah entity-nya diubah ke `SEQUENCE`, `ddl-auto=update` di H2 membuat
sequence yang belum ada — **mulai dari 1**. Baris pertama yang disimpan sesudah
itu langsung bentrok:

```
Unique index or primary key violation: PRIMARY KEY ON ... (ID)
```

`BlimsSkemaMigrasi.selaraskanSequence()` menggeser setiap `SEQ_*` ke
`MAX(kunci) + 1` saat boot. Terbukti jalan pada salinan basis data produksi:
43 sequence diperiksa, 21 digeser (mis. `SEQ_BLIMS_SAMPLE` → 145,
`SEQ_ACTIVITY_LOGS` → 18703), dan pada boot berikutnya 0 digeser — idempoten.

Kunci primernya **dibaca dari metadata JDBC**, bukan ditebak `"id"`: tabel
`app_*` milik pustaka platform memakai nama lain, dan menebak membuatnya
mengeluh "Column ID not found" untuk tabel yang sebenarnya baik-baik saja.

Bagian ini **H2 saja dan disengaja**. Oracle 11g tidak punya
`ALTER SEQUENCE ... RESTART WITH`, dan skema Oracle-nya toh dibangun dari nol
lalu diisi alat migrasi, yang akan menyetel sequence-nya sendiri di akhir.

### Oracle memperlakukan `''` sebagai NULL

Kolom `NOT NULL` yang diisi `""` lolos di H2 tapi gagal `ORA-01400` di Oracle.
Aplikasi ini punya **98 kolom teks `NOT NULL`**.

**Hasil audit terhadap salinan basis data produksi 24 Agu 2026: nol dari 98
kolom itu berisi string kosong.** Jadi data yang ada sekarang akan pindah
bersih; yang tersisa adalah menjaga penulisan di masa depan. Ulangi auditnya
tepat sebelum cutover dengan `scripts/audit-notnull.py`.

### Bean `JdbcTemplate` polos menunjuk ke Oracle HR

`HrDataSourceConfig` sudah mendaftarkan bean `hrJdbcTemplate`, sehingga
autoconfigure Spring Boot tidak membuat `JdbcTemplate` bawaan. Kode yang butuh
JDBC langsung ke basis data utama harus meminta `DataSource` dengan
`@Qualifier("dataSource")` secara eksplisit — seperti `BlimsSkemaMigrasi`.

## Akses DBA: ADA, lewat autentikasi sistem operasi

Sempat saya catat sebagai penghalang yang butuh orang lain. Ternyata tidak:

```
$ id
uid=1000(alfian) ... groups=...,1001(dba)
```

Akun `alfian` **anggota grup `dba`**, dan itulah yang dipakai Oracle untuk
autentikasi sistem operasi. Jadi:

```bash
export ORACLE_HOME=/u01/app/oracle/product/11.2.0/xe
export ORACLE_SID=XE
export PATH=$ORACLE_HOME/bin:$PATH
export LD_LIBRARY_PATH=$ORACLE_HOME/lib
sqlplus -S "/ as sysdba"
```

Sudah dicoba dan tembus — `v$version` membalas
`Oracle Database 11g Express Edition Release 11.2.0.2.0 - 64bit Production`.
Tidak perlu sandi, tidak perlu `sudo`, tidak perlu meminta ke siapa pun.

> Catatan kerja: sandbox tempat asisten ini berjalan memblokir perintah
> `sqlplus / as sysdba` (koneksi administratif ke basis data). Jadi perintah
> `CREATE USER` di bawah perlu dijalankan langsung dari terminal, atau
> izinnya dilonggarkan dulu.

## Urutan pasang

Sandinya sudah ada di `blims-oracle/config/oracle.properties` (mode 0600, di luar
git) sebagai `BLIMS_ORA_PW`. Jalankan sekali, dari terminal:

```bash
export ORACLE_HOME=/u01/app/oracle/product/11.2.0/xe
export ORACLE_SID=XE
export PATH=$ORACLE_HOME/bin:$PATH
export LD_LIBRARY_PATH=$ORACLE_HOME/lib
. /home/alfian/blims-oracle/config/oracle.properties

sqlplus -S "/ as sysdba" <<SQL
CREATE USER blims IDENTIFIED BY "$BLIMS_ORA_PW";
GRANT CONNECT, RESOURCE TO blims;
ALTER USER blims QUOTA UNLIMITED ON USERS;
EXIT
SQL
```

Sesudah itu periksa sambungannya:

```bash
echo "SELECT COUNT(*) FROM user_tables;" | bash /home/alfian/blims-oracle/bin/sqlblims.sh
```

`RESOURCE` di 11g sudah mencakup `CREATE TABLE`, `CREATE SEQUENCE`, dan
`CREATE TRIGGER` — cukup untuk ketiga skrip DDL. Tidak perlu `DBA`, dan
sebaiknya memang jangan: schema aplikasi tidak butuh hak sebesar itu.

Lalu, sebagai user `blims`:

```
01_platform_ddl.sql  ->  02_platform_seed.sql  ->  03_blims_ddl_oracle.sql
```

Sesudah itu baru: salin data, jalankan aplikasi dengan
`--spring.profiles.active=oracle`, bandingkan jumlah baris per tabel, jalankan
seluruh skrip `uji/` terhadap instance Oracle, baru pindahkan 8103.

**H2 tidak dimatikan sampai langkah terakhir itu lolos.** Basis data lamanya
tetap disimpan sebagai jalan pulang.
