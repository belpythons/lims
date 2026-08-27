# BLIMS — Laboratory Information Management System, PT Badak NGL

Source code aplikasi LIMS yang **sedang berjalan di produksi** (`10.10.1.187` port 8103).

Sebelum repo ini ada, seluruh pekerjaan dilakukan dengan mengedit jar yang sudah ter-deploy
langsung di server, dan setiap perubahan disimpan sebagai salinan jar manual
(`.bak-topbar`, `.bak-title`, `.bak-schedmove`, …). Cara itu menumpuk **±600 MB berkas
duplikat**, tidak bisa ditelusuri siapa mengubah apa, dan perubahan sempat beberapa kali
hilang tertimpa. Repo ini menggantikan semua itu — **riwayat git adalah backup-nya**.

---

## Isi repo

| Path | Isi |
|---|---|
| `src/main/java/` | 167 berkas Java — seluruh kode aplikasi |
| `src/main/resources/templates/` | 164 halaman Thymeleaf |
| `src/main/resources/static/` | CSS, JS, gambar |
| `src/main/resources/application.properties` | Konfigurasi (**tanpa kredensial** — lihat `docs/KEAMANAN.md`) |
| `src/main/resources/application-dev.properties` | Selisih konfigurasi untuk pengembangan lokal (`mvn spring-boot:run -Pdev`) |
| `src/main/webapp/WEB-INF/weblogic.xml` | Deskriptor WAR untuk WebLogic (standar perusahaan) |
| `src/test/java/` | Uji asap konteks Spring |
| `sql/` | Skema database — **dihasilkan** dari pemetaan JPA, lihat `sql/README.md` |
| `scripts/` | Skrip build & deploy, plus `sqlblims.sh` (shell SQL ke Oracle) |
| `docs/` | Dokumentasi teknis; laporan & STATUS ada di `docs/laporan/` |

Ukuran repo **±7 MB**. Yang **tidak** disimpan di sini: jar dependency, hasil build,
database, berkas unggahan, dan kredensial — semuanya bisa dibuat ulang atau memang tidak
boleh masuk git (lihat `.gitignore`).

## Folder ini di server

Sejak **27 Agustus 2026** repo dan runtime tinggal di satu folder,
`/home/alfian/B-LIMS/`, mengikuti pola aplikasi lain di server ini (B-iFAMS, mansuite).
Sebelumnya source ada di `blims-live/` dan runtime di `labcore/` — dua folder terpisah
yang gampang tertukar. `labcore` sekarang cuma **symlink** ke folder ini.

| Isi folder | Masuk git? | Keterangan |
|---|---|---|
| `src/ scripts/ sql/ docs/ pom.xml README.md` | **ya** | source |
| `target/` | tidak | hasil `mvn package` → `target/blims.war` |
| `laboratory-inventory-1.0.0.jar` | tidak | yang benar-benar dijalankan systemd |
| `config/` | tidak | konfigurasi instance 8103 (`application.properties`) + kredensial (`secrets.properties`, `oracle.properties`, mode 0600). **Seluruh folder dikunci `.gitignore`** |
| `uploads/` | tidak | **gudang dokumen yang hidup — jangan dihapus.** 31 controller menulis/membacanya dan nama berkasnya tersimpan sebagai kolom `c1` di `BLIMS_MASTER_ITEM`; menghapusnya membuat tombol unduh QMS mati sementara barisnya tetap ada |
| `backup/` | tidak | satu jar rollback, snapshot `application.properties`, dan H2 pra-Oracle (`data-h2-lama/`). Lihat `backup/BACA-INI.md` |
| `app.log` | tidak | log dari cara start manual dulu; sekarang log ada di `journalctl -u xlims-8103.service` |

### Kenapa akarnya lebih ramai dari template

Template perusahaan (`platform`, `mansuite`, `engineering`) akarnya cuma
`README.md pom.xml src/ docs/ sql/` — karena ketiganya **repo source murni**, tidak
menampung aplikasi yang sedang berjalan. Repo ini menampung keduanya, jadi ada
tambahan yang tidak bisa dihilangkan:

| Tambahan | Kenapa tidak bisa dipindah |
|---|---|
| `laboratory-inventory-1.0.0.jar` | path absolutnya ada di `ExecStart` unit systemd; menggantinya butuh sudo |
| `config/` | `application.properties` instance dipindah ke sini 27 Agu 2026 supaya akar bersih — `optional:file:./config/` adalah lokasi bawaan Spring Boot dan prioritasnya **lebih tinggi** dari `./`. Sudah dibuktikan dengan jar yang sama di folder terpisah, bukan diasumsikan. `secrets.properties` juga di sini (`spring.config.import`) |
| `uploads/` | path di-hardcode `~/labcore/uploads/…` di 12 berkas Java, dan isinya dirujuk baris basis data |
| `target/` `app.log` `scripts/` `backup/` | hasil build, log, dan skrip operasi — sama seperti `B-iFAMS/` dan `motor-overhaul/` di server yang sama |

Penamaan **`sql/`** — bukan `db/` — mengikuti `platform/sql/01_ddl.sql` dan
`mansuite/sql/`. `B-iFAMS/db/` adalah pengecualian, bukan acuan.

> **PERINGATAN — jangan pernah menjalankan `git clean -xdf` di folder ini.**
> Karena runtime berbagi folder dengan repo, semua berkas produksi di tabel atas
> berstatus *ignored*, dan `git clean -x` menghapus justru berkas ignored:
> `uploads/` (dokumen client), seluruh `config/`, `backup/`, dan jar yang sedang
> berjalan ikut hilang. Kalau perlu membersihkan hasil build,
> pakai `mvn clean` — itu hanya menyentuh `target/`.

## Aplikasi ini apa

| | |
|---|---|
| Framework | Spring Boot 2.7.18, Java 8 |
| Pustaka bersama | `com.badaklng:platform` 1.2.1 — layar admin, tabel `app_*`, `PageAccessGuard` |
| Build | Maven (`mvn clean package`) → `target/blims.war` |
| Database | Oracle XE 11.2 (sejak 26 Agu 2026; sebelumnya H2 file `data/laboratory_db`) + LDAP untuk login |
| Package utama | `com.badak.laboratory` |
| Kelas utama | `LaboratoryInventoryApplication` |

Versi kerangka kerja **diturunkan** dari Spring Boot 3.2.5 / Java 17 pada
standarisasi Tahap 2a. Itu prasyarat, bukan selera: `com.badaklng:platform`
berjalan di Spring Boot 2.7.18 / `javax`, dan `javax` tidak bisa hidup
berdampingan dengan `jakarta`. Seluruh halaman dibuktikan tetap identik
byte-per-byte dengan produksi setelah penurunan itu.

Modul yang aktif dipakai ada di package `com.badak.laboratory.blims` (38 berkas):
**Laboratory Data**, **QMS** (Quality Management System), dan **MPS** (Manpower & Schedule).

> **Penting:** package `controller/LabDataController` beserta `Sample`/`SampleBatch`
> adalah **modul lama yang sudah tidak dipakai**. Modul Laboratory Data yang asli ada di
> `blims/`, dilayani pada URL `/blims`. Jangan tertukar — lihat `docs/STRUKTUR.md`.

---

## Mulai dari mana

- **Mau paham susunan kode** → `docs/STRUKTUR.md`
- **Mau tahu apa yang berubah karena standarisasi** → `docs/STANDARISASI.md`
- **Mau build & deploy** → `docs/DEPLOY.md`
- **Soal kredensial / keamanan** → `docs/KEAMANAN.md`
- **Rencana ke depan (role management, dll)** → `docs/ROADMAP.md`

## Aturan kerja

1. **Jangan pernah commit** database (`data/`), berkas unggahan (`uploads/`), atau
   kredensial. Sudah dicegah lewat `.gitignore`, tapi tetap periksa `git status` sebelum
   commit.
2. **Jangan bikin berkas `.bak` lagi.** Itu gunanya git — `git log`, `git diff`,
   `git revert` menggantikan seluruhnya.
3. Port 8103 memuat **data client asli**. Kalau perlu data uji, beri awalan `UJI` dan
   hapus hanya baris itu.
4. Server tidak punya akses `sudo`. Restart aplikasi lewat `kill -9` pada PID
   (systemd akan menghidupkannya kembali) — lihat `docs/DEPLOY.md`.
5. Ada rekan kerja lain memakai akun server yang sama. **Selalu `git pull` sebelum mulai**
   dan `git push` setelah selesai, supaya perubahan tidak saling tertimpa seperti dulu.

---

## Hubungan dengan repo lain di Gitea

| Repo | Isi | Status |
|---|---|---|
| **`B-LIMS`** (repo ini) | Source aplikasi yang **berjalan di produksi** 8103. Spring Boot 2.7.18 / Java 8, package `com.badak.laboratory`, memakai pustaka `platform`. | **Aktif dipakai** |
| `BLIMS-old` | Percobaan porting terpisah ke pustaka `platform` (package `com.badaklng.blims`). Tampilan dan fiturnya jauh berbeda dari produksi. | **Ditinggalkan** |

Sejak standarisasi Tahap 2b, repo inilah yang memakai `platform`, jadi tidak ada lagi
alasan menyatukan keduanya — `BLIMS-old` tidak dipakai. Lihat `docs/STANDARISASI.md`.

> Repo `BLIMS-old` dulu bernama `BLIMS` dan di-rename pada 29 Juli 2026. URL lama masih
> redirect, tapi pakai nama baru untuk menghindari kebingungan.
