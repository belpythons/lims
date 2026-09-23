# CLAUDE.md — Konteks Pemeliharaan B-LIMS

Catatan kerja untuk sesi berikutnya. Isinya hal-hal yang **tidak terbaca dari
kode**: alasan di balik keputusan, dan jebakan yang sudah terbukti memakan waktu.
Untuk ringkasan perubahan terakhir lihat `docs/RECENT-UPDATES.md`.

---

## 1. Bentuk aplikasi

- **Stack**: Java 8 (source/target 1.8), Spring Boot 2.7.18, Thymeleaf, kemasan **WAR**
  (`target/blims.war`). JDK 17 bisa mengompilasinya dengan `-source 8`.
- **Context path**: `/blims` untuk **seluruh** aplikasi. Controller **tidak boleh**
  menulis `/blims` sendiri, dan template **wajib** memakai `@{...}`, bukan path
  absolut. URL di dalam blok `<script>` perlu `th:inline="javascript"` dengan pola
  `/*[[@{/path}]]*/ '/path'` — tanpa itu Thymeleaf tidak memprosesnya.
- **Basis data ganda**: H2 untuk lokal/dev, Oracle XE 11.2 untuk produksi
  (`Oracle10gDialect`, `ddl-auto=validate`).
- **Platform bersama**: `com.badaklng:platform` menyediakan RBAC, audit log, menu,
  dan penjadwal mail. Ia menarik Quartz, Mail, dan Validation **secara transitif** —
  jangan simpulkan sebuah dependensi tidak terpakai hanya dari grep atas `src/`.
- **`app.blims-only=true`**: `BlimsOnlyFilter` menyaring seluruh alamat berdasarkan
  daftar awalan. **Menambah modul berarti menambah awalannya di sana.** Kalau
  terlewat, layarnya memantul ke halaman depan tanpa pesan galat apa pun, dan
  penyebabnya tidak kelihatan di log.

---

## 2. Menjalankan secara lokal (H2)

```bash
mvn -o spring-boot:run -Dspring-boot.run.profiles=h2
```

- Buka `http://localhost:8090/blims/` — login `admin` / `admin123`.
- H2 console: `/blims/h2-console`, JDBC `jdbc:h2:file:./data-lokal/blims_lokal`,
  user `sa`, password kosong. Hanya `ROLE_ADMIN`.
- Port alternatif 8099 ada di `.claude/launch.json`.
- Profil `h2` menyalakan seluruh seeder data contoh. Semua seeder berpengaman
  **ganda**: properti `blims.seed-*` **dan** `spring.datasource.url` harus berawalan
  `jdbc:h2:`. Jadi seeder mustahil menyentuh Oracle.
- Mulai benar-benar bersih: hapus `data-lokal/*.mv.db` lalu jalankan lagi.

> **Jebakan:** H2 mode file hanya boleh dibuka **satu proses**. Kalau muncul
> `The file is locked: ... blims_lokal.mv.db`, ada instance lain yang masih hidup.
> Jangan matikan instance orang lain — jalankan dengan berkas DB berbeda lewat
> `--spring.datasource.url=jdbc:h2:file:./data-lokal/nama_lain`.

---

## 3. Modul Laboratory Inventory (`/blims/inv/*`)

### Aturan rancangan yang paling penting

**Stok tidak pernah disimpan sebagai angka.** Stok selalu dihitung dari mutasi
`INV_TRX`. Penyesuaian pun harus lewat transaksi berjenis `Penyesuaian` agar tetap
tercatat. Jangan pernah menambahkan kolom "stok" yang bisa diedit — itu langsung
menciptakan dua sumber kebenaran.

### Pemetaan kolom pada `blims_master_item`

Satu tabel generik dipakai bersama 16+ modul, dibedakan kolom `module`.

| Modul | Pemetaan |
|---|---|
| `INV_ITEM` | `code`=kode (sekaligus nilai barcode), `name`, `c1`=kategori, `c2`=satuan, `c3`=lokasi teks bebas (cadangan), `c4`=pemasok, `c5`=CAS/spesifikasi, `c6`=PIC, **`c7`=id baris INV_RAK, `c8`=shelf, `c9`=posisi**, `num1`=stok minimum, `num2`=stok maksimum |
| `INV_BATCH` | `parentId`=item, `code`=no lot, `c1`=tgl terima, `c2`=**tgl kedaluwarsa**, `c3`=no CoA, `c4`=diterima oleh, `num1`=jumlah diterima |
| `INV_TRX` | `parentId`=item, `c1`=jenis (Masuk/Keluar/Penyesuaian/Pembuangan), `c2`=tanggal ISO, `c3`=**id batch**, `c4`=oleh, `c5`=keperluan, `num1`=jumlah |
| `INV_RAK` | `code`, `name`, `c1`=ruangan |
| `INV_SUPPLIER` | `code`, `name`, `c1`=kontak, `c2`=telepon, `c3`=email, `c4`=alamat |

`c7/c8/c9` ditambahkan lewat `sql/migration_20260919_inventory_location.sql`.
**Bahan tanpa `c7` tidak akan muncul di layar Master Rak** — hanya `c3` saja tidak
cukup. Ini pernah membuat rak tampak kosong padahal bahannya ada.

### Lab Assistant

`BlimsInvController` → `LabAssistantService` → coba `GeminiLlmClient`, gagal/mati
→ `BlimsChatBotService` (berbasis aturan). Bentuk balasan keduanya **wajib sama**:
`{message, response, intent, sender, timestamp}`.

`InventoryTools` hanya **baca**. Jangan pernah menambahkan fungsi tulis: mutasi
stok harus lewat layar yang mencatat pelaku dan waktunya.

Menyalakan AI: isi `app.ai.enabled=true` dan `app.ai.gemini.api-key` **di
`config/secrets.properties`**, tidak pernah di `application.properties` yang masuk
git. Saat mati, modul tetap berfungsi penuh lewat mesin aturan.

---

## 4. Jebakan yang sudah terbukti

1. **Template merujuk fragment yang tidak ada.** Sudah terjadi dua kali
   (`nz(batchId)` di `inv-trx`, `mnt-layout :: footer` di `inv-chat`). Gejalanya
   halaman menggantung/`ERR_INCOMPLETE_CHUNKED_ENCODING`, bukan galat yang jelas.
   Seluruh `inv-*.html` menutup dengan `~{blims/inv-layout :: scripts}` dan
   meminjam `~{blims/mnt-layout :: styles}` dari modul Maintenance.
2. **`mvn compile` tanpa `clean` menyisakan kelas basi.** Menghapus sebuah kelas
   dari `src/` tidak menghapus `.class`-nya di `target/classes`, dan Spring tetap
   men-scan-nya. Pernah membuat seeder yang sudah diarsipkan tetap berjalan.
   Pakai `mvn clean` saat memindah/menghapus kelas.
3. **Berkas dengan akhiran baris CRLF** tidak tertangkap regex yang mengasumsikan
   `\n` (mis. `BlimsMasterItem.java`, `SecurityConfig.java`).
4. **Spring Security memantulkan semua alamat tak terautentikasi ke `/login`**,
   termasuk yang 404. Jadi menebak keberadaan rute lewat kode status HTTP tanpa
   sesi login **tidak berguna** — semuanya membalas 302.
5. **Sebagian besar `src/` berasal dari dekompilasi.** Nama parameter bisa hilang
   (`var1`, `var2`). Kalau menyentuh berkas seperti itu, beri nama yang bermakna.
6. **Urutan wajib saat skema Oracle berubah**: regenerasi DDL → tulis migrasi
   idempoten → jalankan `bash scripts/sqlblims.sh @sql/x.sql` → **baru** build &
   deploy. Membalik langkah 3 dan 4 membuat aplikasi gagal start
   (`ddl-auto=validate`).
7. **DDL Oracle memuat tabel `items`/`racks`/dll. tetapi tidak memuat sequence-nya.**
   Tabel itu sengaja dibiarkan kosong. Kalau suatu saat dihidupkan, buat dulu
   `SEQ_ITEMS` dan kerabatnya, atau penyimpanan gagal dengan ORA-02289.

---

## 5. Build & deploy

```bash
mvn -B clean package          # -> target/blims.war
bash scripts/deploy.sh        # dijalankan DI SERVER, bukan dari laptop
```

- Server: `alfian@10.10.1.187`, repo di `/home/alfian/B-LIMS`
  (`~/labcore` adalah symlink ke sana). SSH sudah berbasis key.
- Service: `xlims-8103.service` (utama, Oracle produksi) dan `xlims-8104.service`
  (uji). Nama unit masih berawalan `xlims-` sejak sebelum aplikasi berganti nama;
  menggantinya butuh sudo yang tidak tersedia.
- `deploy.sh` merestart dengan `kill -9` pada PID, **bukan** `systemctl restart` —
  akun server tidak punya sudo, dan systemd menyalakannya kembali. Jangan
  menambahkan `sudo` di sana.
- Ia menyimpan **tepat satu** jar rollback di `backup/`. Jangan menyalin jar
  cadangan manual; aturannya ada di `backup/BACA-INI.md`.
- **Uji di 8104 dulu** sebelum menyentuh 8103 — 8103 memakai data lab sungguhan.

---

## 6. Yang jangan disentuh

| Lokasi | Alasan |
|---|---|
| `backup/data-h2-lama/` | Snapshot H2 terakhir sebelum pindah Oracle, berisi **data client asli** |
| `backup/application.properties.sebelum-*` | `application.properties` sengaja di luar git; ini satu-satunya rekaman riwayatnya |
| `dummy file/` (298 MB) | Kumpulan PDF untuk `blims.seed-qms-masif.pdf-dir` |
| `platform-app-starter/` | Repo git terpisah, milik proyek lain |
| `uploads/` | Unggahan pengguna |
| `config/secrets.properties` | Kredensial; diabaikan git dan harus tetap begitu |

---

## 7. Aturan kerja

- **Kredensial tidak pernah masuk git.** Hanya placeholder di berkas terlacak,
  nilai sebenarnya di `config/secrets.properties`. Lihat `docs/KEAMANAN.md`.
- **Satu commit satu topik**, pesan berbahasa Indonesia mengikuti Conventional
  Commits (`feat(inventory):`, `fix(security):`, `chore(deps):`).
- **Jangan menyapu berkas orang lain ke dalam commit.** `git add -A <folder>`
  pernah ikut menyeret 34 template QMS milik orang lain. Sebut path secara
  eksplisit, lalu periksa `git diff --cached --name-only` sebelum commit.
