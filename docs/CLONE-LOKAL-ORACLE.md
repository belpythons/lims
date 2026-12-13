# Clone Schema Oracle Produksi ke Lokal

Panduan ini untuk siapa pun yang ingin menjalankan LIMS di laptop **dengan
data produksi asli** (bukan data seeder H2 di `docs/PANDUAN-RUN-LOKAL-H2.md`).

> **Data di schema `lims` adalah data client asli LIMS, bukan dummy.**
> Setelah di-clone ke laptop, dump file dan datafile Oracle lokal berisi data
> yang sama sensitifnya. Jangan pernah commit berkas-berkas itu (sudah
> tercakup `.gitignore`: `/backup/` dan `data-lokal/`), dan hapus dump setelah
> import selesai kalau tidak perlu disimpan lama.

Oracle produksi di `10.10.1.187` adalah **instance bersama** dipakai 13
aplikasi lain di luar LIMS (lihat `docs/ORACLE.md`). Seluruh langkah di
bawah ini sengaja dibatasi ke schema `lims` saja — jangan memperluas ke
tindakan tingkat database/instance tanpa koordinasi dengan pemegang akses DBA.

## Kenapa exp/imp warisan, bukan Data Pump

Rencana awal memakai Data Pump (`expdp`/`impdp`). **Itu tidak bisa dipakai di
sini**, dan ini sudah diverifikasi langsung (23 Nov 2026):

```sql
-- sebagai user lims di produksi:
SELECT * FROM all_directories;   -- 0 baris
SELECT granted_role FROM user_role_privs;   -- hanya CONNECT, RESOURCE
```

`expdp` **wajib** menulis lewat sebuah `DIRECTORY` object. Objek itu level
database (bukan level schema), jadi membuatnya butuh `CREATE ANY DIRECTORY`
— privilese DBA yang tidak dipunyai `lims` maupun akun deploy `alfian`.
Menempuh jalur itu berarti meminta DBA mengubah instance yang dipakai 13
aplikasi produksi lain, hanya demi salinan untuk laptop.

`exp` warisan tidak punya batasan itu: ia menulis langsung ke path berkas
sebagai pengguna OS yang menjalankannya, jadi `CONNECT` + `RESOURCE` sudah
cukup. Produksi dan lokal sama-sama **Oracle XE 11.2.0.2**, yaitu persis
kasus pemakaian yang didukung `exp`/`imp` (versi sama, tanpa tipe/fitur 12c+).
Terbukti: 62 tabel, 47 sequence, 99 index, 362 constraint terbawa utuh,
`imp` selesai tanpa satu pun ORA-/IMP-, dan `ddl-auto=validate` lolos.

## Target lokal

Oracle XE 11.2 dijalankan di Docker. Versi minor **sengaja** disamakan dengan
produksi supaya dialect, sequence, dan perilaku `VARCHAR2` byte-vs-char sama
persis. Image: `gvenzl/oracle-xe:11` (tag `11` memang XE 11.2.0.2; tag
`11.2.0.2-full` tidak ada di registry).

Datafile ditaruh di **named volume** `lims-oradata`, bukan bind mount ke
`data-lokal/`. Bind mount NTFS lewat virtiofs WSL2 membuat init Oracle XE 11
lambat sampai gagal.

```bash
export ORACLE_PW_LOKAL=<sandi sys lokal>
export LIMS_PW_LOKAL=<sandi lims lokal>
docker compose -f docker/oracle-xe/docker-compose.yml up -d
docker exec lims-oracle-xe-lokal healthcheck.sh    # init pertama beberapa menit
```

Port host `1521` dipakai karena itu default `LIMS_ORA_URL` di
`application.properties` — jadi tidak perlu env var tambahan di sisi aplikasi.

## Menjalankan clone

```bash
LIMS_PW_LOKAL=<sandi lims lokal> bash scripts/clone-prod-oracle-to-local.sh
```

Skrip meminta konfirmasi dulu, lalu:

1. SSH ke server, `exp owner=lims` (hanya schema `lims`, bukan full-DB).
2. `scp` dump ke `backup/clone/`, lalu **menghapus dump di server**.
3. `docker cp` + `imp fromuser=lims touser=lims` ke Oracle lokal.
4. `DBMS_STATS.GATHER_SCHEMA_STATS` — wajib, karena `exp` dijalankan dengan
   `statistics=none` sehingga skema hasil import tidak punya statistik sama
   sekali dan optimizer jatuh ke dynamic sampling.

> **Akses SSH:** gunakan alias **`kpi-vm`**, bukan `alfian@10.10.1.187`.
> Kuncinya terdaftar di `~/.ssh/config` pada blok `Host kpi-vm`
> (`IdentityFile ~/.ssh/kpi_deploy`). Bentuk IP polos **gagal otentikasi**,
> dan otentikasi sandi ditolak server.

`exp` hanya melakukan SELECT, jadi tidak mengubah apa pun di produksi. Tetap
jalankan di luar jam sibuk: Oracle itu dipakai 13 aplikasi lain, dan sesi
tambahan ikut menghitung ke batas yang memicu `ORA-00020` di aplikasi orang.

## Prasyarat satu kali: izin DBA

**Tidak ada.** Itu justru alasan memilih `exp`. Yang dibutuhkan cuma akses SSH
ke server dan sandi schema `lims` (ada di `config/oracle.properties` server).

## Menjalankan aplikasi setelah clone selesai

Tidak perlu profil apa pun — `./config/application.properties` mengalahkan
berkas di dalam war, persis mekanisme yang dipakai `xlims-8103.service`:

```bash
cd D:/GIT/Gitea/LIMS      # WAJIB dari root repo: ./config dan ./uploads relatif
java -jar target/lims.war
```

Login memakai akun yang memang ada di data produksi. `admin`/`admin123` ikut
terbawa clone, jadi tetap bisa dipakai.

Lihat `docs/JALANKAN-LOKAL-OFFLINE.md` untuk konfigurasi lokal penuh
(Oracle lokal, Mailpit, LDAP/ePNK dimatikan) dan junction `~/labcore`.
