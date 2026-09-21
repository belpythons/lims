# Build & Deploy

## Alur kerja sehari-hari

```
git pull                      ← WAJIB, ambil perubahan rekan kerja dulu
   ↓
edit kode di src/
   ↓
git add + git commit          ← ini menggantikan bikin file .bak
   ↓
ADA KOLOM ENTITY BARU?        ← kalau ya, jalankan migrasi Oracle DULU (lihat di bawah)
   ↓
bash scripts/build.sh         ← mvn clean package → menghasilkan target/blims.war
   ↓
bash scripts/deploy.sh        ← pasang ke 8103 + restart + verifikasi
   ↓
git push                      ← simpan permanen, rekan kerja bisa ambil
```

**Yang berubah dari cara lama:** tidak ada lagi langkah "backup jar ke `tpl-backups/`" dan
tidak ada lagi decompile. Kalau perlu kembali ke versi sebelumnya, pakai `git revert` /
`git checkout`, bukan menyalin file jar.

## Perintah rinci

### Migrasi skema Oracle (hanya kalau entity berubah)

Produksi 8103 berjalan di Oracle XE dengan `ddl-auto=validate`. Hibernate **tidak** mengubah
tabel — ia hanya memeriksa, lalu **menolak boot** kalau entity dan skema tidak cocok. Jadi
kolom baru harus sudah ada di database **sebelum** jar barunya dipasang.

```bash
cd /home/alfian/B-LIMS
bash scripts/sqlblims.sh @sql/migration_<tanggal>_<nama>.sql
```

Tulis skripnya idempoten — cek `user_tab_cols` dulu, baru `ALTER TABLE`, seperti
`sql/migration_20260919_inventory_location.sql`. Dengan begitu aman dijalankan ulang, dan
aman juga untuk instance lain yang skemanya sudah lebih dulu terurus.

> `sqlblims.sh` yang dipanggil dengan `@berkas.sql` **tidak keluar sendiri** kalau berkasnya
> tidak diakhiri `exit` — sesi SQL\*Plus-nya akan menggantung. Untuk kueri cepat, kirim lewat
> pipe dan sertakan `exit` di baris terakhir.

### Build

```bash
cd /home/alfian/B-LIMS
bash scripts/build.sh
```

Yang dilakukan: `mvn clean package` dengan **JDK 8**, menghasilkan
`target/blims.war` (tetap bisa dijalankan `java -jar`). Uji otomatis ikut
dijalankan; kalau ada yang gagal, artefaknya tidak jadi dibuat.

Folder `/home/alfian/blims-deps/lib/` dan `pristine.jar` **sudah tidak dipakai**.
Itu peninggalan cara lama (`javac` + `jar uf` ke jar jadi). Maven mengunduh
dependensinya sendiri; `com.badaklng:platform` diambil dari registry Gitea PTB_IT
yang sudah tertulis di `pom.xml`.

### Deploy

```bash
bash scripts/deploy.sh
```

> `/home/alfian/labcore` adalah **symlink** ke `/home/alfian/B-LIMS` — dua nama untuk
> satu folder yang sama. Path `labcore/…` di seluruh dokumen ini tetap benar; dipakai
> karena unit systemd menyebut nama itu dan menggantinya butuh sudo.

Yang dilakukan:
1. Salin `target/blims.war` → `/home/alfian/labcore/laboratory-inventory-1.0.0.jar`
2. Ambil PID lewat `systemctl show xlims-8103.service -p MainPID` — **`xlims-`**, bukan
   `blims-`: unit systemd tidak ikut berganti nama saat aplikasi jadi BLIMS (butuh sudo)
3. `kill -9 <PID>` — systemd (`Restart=on-failure`) menyalakan ulang otomatis
4. Tunggu ±32 detik, lalu `curl` untuk memastikan HTTP 200

Sesudah deploy versi ber-`platform` (cabang `standarisasi/platform`), periksa juga
baris ini di log — kalau tidak muncul, hak akses tidak tersinkron:

```
[PlatformRbacBridge] halaman module: 96 dikenal, ... baru didaftarkan
[PlatformRbacBridge] selesai: N app_user, N app_role, N app_page
```

Kalau hak akses ternyata bermasalah setelah deploy, **tidak perlu build ulang**.
Tambahkan baris ini di `/home/alfian/labcore/application.properties` lalu restart:

```properties
app.page-access.enforce=false
```

> **Kenapa `kill -9`, bukan `systemctl restart`?**
> Akun server tidak punya `sudo`, jadi `systemctl restart` tidak bisa dijalankan.
> Mematikan paksa prosesnya membuat systemd menghidupkannya kembali — hasilnya sama.
> **Jangan pernah mengusulkan `sudo`**, tidak akan jalan.

### Kembali ke versi sebelumnya (rollback)

Cara lama: cari file `.bak` yang benar lalu disalin balik (dan berharap ingat mana yang mana).

Cara sekarang:

```bash
git log --oneline                 # lihat riwayat
git revert <hash>                 # batalkan satu perubahan
bash scripts/build.sh && bash scripts/deploy.sh
```

## Konfigurasi di luar jar (mudah terlewat)

Selain yang ada di dalam jar, aplikasi juga membaca
`/home/alfian/labcore/application.properties` — berkas yang terletak **di sebelah** jar.
Spring Boot membacanya karena systemd menjalankan aplikasi dengan
`WorkingDirectory=/home/alfian/labcore`. Setelan di berkas itu **menimpa** yang ada di
dalam jar, dan isinya **tidak ikut tersimpan di git**.

Isinya: konfigurasi LDAP, `app.blims-only=true`, dan batas unggah 25 MB. Kalau server
dibangun ulang hanya dari repo ini tanpa berkas tersebut, **login LDAP mati** dan
**unggah dokumen QMS di atas 1 MB gagal**.

Contoh lengkapnya: `docs/config-produksi-contoh.properties`.

Urutan prioritas konfigurasi (yang paling atas menang):

```
1. labcore/application.properties          ← di luar jar
2. labcore/config/secrets.properties       ← kredensial (spring.config.import)
3. application.properties di dalam jar     ← dari repo ini
```

## Hal yang mudah keliru

1. **Verifikasi jar-nya, bukan cuma halaman web.** Boot Spring Boot butuh ±20–30 detik.
   Kalau mengecek terlalu cepat, yang terlihat masih versi lama.
2. **Rekan kerja memakai akun server yang sama.** Dulu mereka menimpa folder kerja lalu
   build, dan perubahan hilang. Dengan git: **selalu `git pull` sebelum mulai** dan
   `git push` setelah selesai. Kalau bentrok, git akan memberi tahu — tidak lagi diam-diam
   tertimpa.
3. **Port 8103 memuat data client asli.** Data uji diberi awalan `UJI`, dan hapus hanya
   baris itu. Jangan pernah hapus borongan.
4. **Instance lain jangan disentuh:** port 8199 (`lims-v2`) dan 8104 (`xlims-test`).
