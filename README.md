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
| `scripts/` | Skrip build & deploy |
| `docs/` | Dokumentasi teknis |

Ukuran repo **±7 MB**. Yang **tidak** disimpan di sini: jar dependency, hasil build,
database, berkas unggahan, dan kredensial — semuanya bisa dibuat ulang atau memang tidak
boleh masuk git (lihat `.gitignore`).

## Aplikasi ini apa

| | |
|---|---|
| Framework | Spring Boot 3.2.5, Java 17 |
| Database | H2 file (`data/laboratory_db`) + Oracle HR (baca-saja) + LDAP untuk login |
| Package utama | `com.badak.laboratory` |
| Kelas utama | `LaboratoryInventoryApplication` |

Modul yang aktif dipakai ada di package `com.badak.laboratory.blims` (38 berkas):
**Laboratory Data**, **QMS** (Quality Management System), dan **MPS** (Manpower & Schedule).

> **Penting:** package `controller/LabDataController` beserta `Sample`/`SampleBatch`
> adalah **modul lama yang sudah tidak dipakai**. Modul Laboratory Data yang asli ada di
> `blims/`, dilayani pada URL `/blims`. Jangan tertukar — lihat `docs/STRUKTUR.md`.

---

## Mulai dari mana

- **Mau paham susunan kode** → `docs/STRUKTUR.md`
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
| **`B-LIMS`** (repo ini) | Source aplikasi yang **berjalan di produksi** 8103. Spring Boot 3.2.5 / Java 17, package `com.badak.laboratory`. | **Aktif dipakai** |
| `BLIMS-old` | Porting ke pustaka `platform` (Spring Boot 2.7.18, package `com.badaklng.blims`) untuk mendapat role management berbasis database. ±60% selesai. | **Belum pernah di-deploy** |

Keduanya **bukan duplikat**: yang ini hidup tapi hak aksesnya kaku (hardcode di 25 berkas),
yang satu rapi tapi belum jalan di mana pun. Rencana penyatuannya ada di `docs/ROADMAP.md`.

> Repo `BLIMS-old` dulu bernama `BLIMS` dan di-rename pada 29 Juli 2026. URL lama masih
> redirect, tapi pakai nama baru untuk menghindari kebingungan.
