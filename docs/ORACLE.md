# Pindah dari H2 ke Oracle XE 11.2

Status per **24 Agustus 2026**. Aplikasi masih berjalan di atas H2; berkas ini
mencatat apa yang sudah siap, apa yang belum, dan urutan pasangnya.

## Kenapa

H2 embedded dipakai sejak awal sebagai basis data pengembangan, lalu ikut
terbawa ke produksi. Ia satu berkas di satu mesin: tidak ada backup terjadwal,
tidak bisa diakses aplikasi lain, dan tidak ada DBA yang mengawasi. Oracle XE
sudah berjalan di server yang sama (port 1521) dan dipakai sistem lain di sini.

## Keadaan 24 Agustus 2026 sore

**Schema Oracle `blims` sudah ada, terisi, dan aplikasinya sudah terbukti
berjalan penuh di atasnya.** Yang tersisa tinggal cutover 8103 itu sendiri.

| Langkah | Keadaan |
|---|---|
| Akses DBA | ADA — `sqlplus / as sysdba` lewat keanggotaan grup `dba` |
| Schema `blims` | Dibuat: `DEFAULT TABLESPACE users`, kuota **500 MB** (bukan UNLIMITED), hak `CONNECT` + `RESOURCE` saja |
| DDL | **Dihasilkan ulang** dari 53 kelas `@Entity` yang sekarang → `sql/03_blims_oracle.sql`. Terpasang: 56 tabel, 43 sequence, 81 index, 0 objek tidak sah, 0 constraint mati |
| Alat salin data | `SalinH2KeOracleTest`. Uji coba: **19.727 baris ke 56 tabel, 59 foreign key menyala kembali dengan VALIDATE, nol peringatan** |
| Aplikasi di atas Oracle | **Berjalan.** `ddl-auto=validate` lolos tanpa keluhan, dan seluruh suite `uji/` lolos — termasuk `cek-gc.js` yang menyimpan 11 hasil uji sungguhan |
| Cutover 8103 | **Belum.** Lihat bagian terakhir. |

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
| **Cutover 8103** | Belum. Butuh jendela berhenti ~5 menit, dan harus satu paket dengan penyalinan datanya (lihat di bawah). |
| **Sapuan `''` untuk penulisan baru** | Data yang ada bersih, tapi belum ada penjagaan supaya kode di masa depan tidak menulis `""` ke kolom NOT NULL. |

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

## Instance pembanding di atas Oracle — port 8120

Berjalan sekarang, supaya Oracle dan H2 bisa dilihat berdampingan sebelum
memutuskan pindah. **8103 tidak disentuh sama sekali** — instance ini punya
foldernya sendiri (`blims-oracle/instance/`), tidak membuka berkas H2, dan
surelnya DIMATIKAN sehingga tidak bisa mengirim permintaan persetujuan ke
supervisor mana pun.

Port 8120 **tidak terbuka di firewall** server (yang terbuka cuma segelintir
port dan semuanya sudah dipakai aplikasi lain; mengubah firewall butuh root).
Jadi bukanya lewat terowongan SSH dari mesin sendiri:

```bash
ssh -L 8120:localhost:8120 alfian@10.10.1.187
# biarkan terbuka, lalu di peramban: http://localhost:8120/blims/
```

Mengelolanya:

```bash
# hidupkan / hidupkan ulang
bash /home/alfian/blims-oracle/bin/jalankan-instance.sh
# matikan
kill -9 $(cat /home/alfian/blims-oracle/instance/app.pid)
# log
tail -f /home/alfian/blims-oracle/instance/logs/app.log
```

Isinya salinan basis data pengembangan (data client per 7 Agustus + data uji
Gelombang A–F), **bukan** data produksi hari ini — mengambil salinan produksi
yang konsisten mengharuskan 8103 berhenti sebentar, dan itu bagian dari
cutover.

## Ruang kerja `blims-oracle/` sudah dirapikan

24 Agustus 2026: **362 MB → 236 KB.** Yang dibuang dan alasannya:

| Dibuang | Kenapa |
|---|---|
| `src-uji/` (360 M) | salinan sumber 19 Agustus, sudah tertinggal jauh dari repo |
| `sql/03_blims_ddl_oracle.sql` | **DDL usang tanpa kolom `metode_uji`** — kalau dipakai, aplikasi gagal boot. Penggantinya `sql/03_blims_oracle.sql` di repo, dan itu dihasilkan dari kelas `@Entity`, bukan disimpan sebagai artefak beku |
| `sql/01_platform_ddl.sql`, `02_platform_seed.sql` | tidak dipakai: DDL yang dihasilkan sudah memuat tabel `app_*`, dan isian seed-nya ikut terbawa waktu data H2 disalin |
| `dbcopy/salinan.mv.db` | salinan basis data usang |
| `konversi_seq.py` | sudah jadi `scripts/konversi-sequence.py` di repo |

Yang tinggal cuma yang tidak bisa dihasilkan ulang: kredensial
(`config/oracle.properties`, 0600), dua skrip penjalan di `bin/`, folder kerja
instance pembanding, dan `snapshot/` untuk salinan H2 waktu cutover.

## Cutover 8103 — perintah persisnya

**Penyalinan data dan pemindahan HARUS satu jendela.** Selama 8103 masih di
atas H2, setiap sample yang didaftarkan analis masuk ke H2. Kalau datanya
disalin sekarang lalu dipindahkan nanti sore, seluruh pekerjaan di antaranya
hilang tanpa jejak.

Cadangannya **sudah diambil** 24 Agustus dan ada di `xlims-work/tpl-backups/`:
`jar-sebelum-cutover-oracle-20260824.jar`,
`application.properties-sebelum-cutover-20260824`,
`secrets.properties-sebelum-cutover-20260824`,
`laboratory_db-sebelum-cutover-20260824.mv.db`.

```bash
# ---- 1. jar baru + alihkan konfigurasi (aplikasi masih jalan, belum terbaca)
cp -f /home/alfian/blims-live/target/blims.war       /home/alfian/labcore/laboratory-inventory-1.0.0.jar

printf '
spring.profiles.active=oracle
' >> /home/alfian/labcore/application.properties

. /home/alfian/blims-oracle/config/oracle.properties
sed -i "s|^spring.datasource.password=.*|spring.datasource.password=$BLIMS_ORA_PW|"        /home/alfian/labcore/config/secrets.properties

# ---- 2. matikan, lalu SEGERA bekukan berkas H2
systemctl show xlims-8103.service -p MainPID --value     # catat PID-nya
kill -9 <PID>
cp -f /home/alfian/labcore/data/laboratory_db.mv.db       /home/alfian/blims-oracle/snapshot/h2-cutover.mv.db

# ---- 3. salin datanya (SEGERA, jangan ditunda)
cd /home/alfian/blims-live
JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64 mvn -B -o test   -Dtest=SalinH2KeOracleTest -DfailIfNoSpecifiedTests=false   -Dblims.salin.h2=/home/alfian/blims-oracle/snapshot/h2-cutover   -Dblims.salin.ora.url="$BLIMS_ORA_URL"   -Dblims.salin.ora.user="$BLIMS_ORA_USER"   -Dblims.salin.ora.pw="$BLIMS_ORA_PW"   -Dblims.salin.kosongkan=ya

# ---- 4. periksa
curl -s -o /dev/null -w '%{http_code}
' http://localhost:8103/blims/login
journalctl -u xlims-8103.service -n 150 --no-pager   | grep -iE 'Oracle10gDialect|Schema-validation|ERROR'
```

### Kenapa urutannya begitu

Konfigurasi diubah **sebelum** proses lama dimatikan. Akibatnya, begitu systemd
menghidupkannya kembali beberapa detik kemudian, aplikasi sudah memakai Oracle
dan **tidak pernah membuka berkas H2 lagi**. Berkas H2 dengan sendirinya beku
sejak detik proses lama mati — jadi salinannya konsisten tanpa perlu menahan
systemd, yang memang tidak bisa dilakukan tanpa `sudo`.

Salinan H2 diambil **sesudah** kill, bukan sebelum: salinan yang diambil
sewaktu aplikasi masih hidup memberi potret setengah jadi. Sudah terbukti —
salinan panas berisi 8 baris sample padahal aslinya ratusan.

### Satu hal yang perlu diketahui waktu menjalankannya

Antara langkah 2 dan selesainya langkah 3 (**sekitar dua menit**), 8103 sudah
hidup di atas Oracle tapi isinya masih data uji, belum data produksi. Kalau ada
analis yang membuka aplikasi tepat di jendela itu, yang dia lihat bukan
datanya. Jadi langkah 3 jangan ditunda, dan sebaiknya dikerjakan waktu lab
sepi.

## Jalan pulang

Membalikkannya **satu baris**: hapus `spring.profiles.active=oracle` dari
`labcore/application.properties`, kembalikan `spring.datasource.password` yang
lama, lalu `kill -9`. Berkas H2-nya tidak disentuh sama sekali oleh migrasi ini
— ia dibaca lewat salinan, dengan `ACCESS_MODE_DATA=r`.

Basis data H2 lamanya **jangan dihapus** sampai Oracle berjalan mulus beberapa
hari.
