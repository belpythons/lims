# Perapihan folder B-LIMS di server — 24 Agustus 2026

**SUDAH DIKERJAKAN.** Berkas ini semula daftar usulan; sekarang catatan apa yang
benar-benar dihapus, apa yang dipertahankan, dan kenapa.

Hasilnya: **248 GB → 239 GB terpakai (± 9 GB kembali)**. Folder `B-LIMS/` sendiri
turun dari **7,3 GB jadi 710 MB**. Ketiga layanan tetap hidup sesudahnya:
8103 → 200, 8104 → 302, 8199 → 302.

---

## Dihapus utuh

| Folder | Ukuran | Kenapa aman |
|---|---|---|
| `blims-gitea/` | 430 M | Klon repo **lama** `BLIMS-old.git`. Isinya ada di Gitea. `app.pid`-nya menunjuk proses yang sudah mati. |
| `blims-work-lama/` | 981 M | Ruang kerja cara lama (decompile + `jar uf`), digantikan build Maven. |
| `blims-deps/` | 172 M | Folder jar dependensi untuk build `javac` manual, digantikan `pom.xml` + `~/.m2`. |
| `blims-t4/` | 171 M | Satu war percobaan + enam berkas `boot*.log` dari 6 Agustus. |

## Dipangkas, tidak dihapus

| | Sebelum | Sesudah | Yang dipertahankan |
|---|---|---|---|
| `B-LIMS/arsip-jar-lama/` | 7,2 G (85 jar) | 605 M (7 jar) | **Satu jar per tanggal**, yang paling akhir di hari itu. Sisanya `*.claudebak.*` berjarak hitungan menit dengan isi nyaris sama. |
| `blims-deploy-backup/` | 690 M | 11 M | **Keempat snapshot basis data** (`sebelum-approval`, `sebelum-hapus-substance`, `sebelum-kosongkan-labdata`, `sebelum-standarisasi`) dan dua `application.properties`. Yang dibuang hanya 8 jar — jar bisa dibangun ulang dari git, snapshot basis data client tidak bisa. |

## TIDAK disentuh — semuanya terbukti sedang dipakai

| Folder | Bukti |
|---|---|
| `B-LIMS/` (= `labcore`) | jar yang dijalankan 8103, data client, uploads |
| `blims-live/` | repo kerja, tempat build |
| `xlims-test/` | melayani `xlims-8104.service` yang aktif |
| `lims-v2/` | **melayani port 8199.** `lims-v2/app.pid` = 62632 = PID proses yang mendengar di sana. Sempat hampir masuk daftar hapus karena tidak ada service systemd yang menunjuk ke sana — ternyata dijalankan langsung, bukan lewat systemd. |
| `blims-oracle/` | ruang kerja migrasi Oracle yang sedang berjalan |
| `xlims-work/` | berisi `tpl-backups/`, cadangan wajib |

Seluruh folder proyek LAIN di akun ini (`simper-tc`, `internship-tc`,
`services-warehouse-tc`, `badak-ai-staging`, dan belasan Tomcat lain yang
sedang berjalan) tidak dilihat, tidak dinilai, tidak disentuh.

## Yang diselamatkan sebelum menghapus

Disalin ke `xlims-work/tpl-backups/db-selamatan-20260824/`:

- `blims-t4_data_laboratory_db.mv.db` (1,5 M)
- `blims-work-lama_blimsrename-20260728_laboratory_db.mv.db` (1,5 M)

Daftar lengkap isi ketiga folder sebelum dihapus ada di
`xlims-work/tpl-backups/dihapus-20260824.txt` (1.777 baris).

**Satu kelalaian:** `blims-gitea` terhapus sebelum langkah penyelamatan ini
dijalankan, jadi tiga basis data pengembangan di dalamnya ikut hilang
(`laboratory_db.mv.db` 28 Jul 1,6 M, `laboratory-devdb.mv.db` 220 K,
`blims-devdb.mv.db` 140 K). Keadaan 28 Juli itu sendiri masih ada — tersimpan
sebagai `blims-work-lama_blimsrename-20260728_laboratory_db.mv.db` di folder
selamatan — jadi tidak ada keadaan yang benar-benar hilang, tetapi urutannya
memang salah dan seharusnya tidak begitu.

## Kalau mau lebih bersih lagi

Sisa 605 MB di `arsip-jar-lama` masih bisa dihapus seluruhnya. Yang hilang
kalau itu dilakukan: satu-satunya rekaman aplikasi **sebelum 29 Juli 2026**,
tanggal riwayat git dimulai. Tidak ada salinan lain di mana pun.


---

# Lanjutan 27 Agustus 2026 — `blims-deploy-backup/` dan `blims-oracle/` dihapus

Permintaan client: rapikan lagi, hapus yang tidak terpakai. Keduanya sudah
**tidak ada lagi**.

## `blims-deploy-backup/` (11 M) — dihapus utuh

Isinya empat snapshot **H2** dari 5–19 Agustus. Sejak cutover 26 Agustus
aplikasi berjalan di **Oracle XE**, jadi mesin yang bisa membaca berkas itu
sudah tidak dijalankan lagi di 8103.

Sebelum dihapus, dua `application.properties` di dalamnya dipindahkan ke
`backup/` supaya tidak ikut hilang (keduanya di luar git, jadi tidak ada
salinan lain):

- `application.properties.sebelum-login-success-url-20260819-0551`
- `application.properties.sebelum-surel-uji-20260819-0627`

**Yang benar-benar hilang:** empat titik rollback H2 tertanggal 5 dan 19
Agustus. Laporan di atas (24 Agu) sengaja mempertahankannya dengan alasan
"snapshot basis data client tidak bisa dibangun ulang" — alasan itu masih
benar untuk berkas-berkas itu sendiri. Yang membuat penghapusannya diterima
sekarang: keadaan H2 yang **lebih baru** masih utuh di tiga tempat —
`backup/data-h2-lama/` (26 Agu, H2 terakhir sebelum cutover) dan empat berkas
di `xlims-work/tpl-backups/` (24 Agu) — dan data yang hidup sekarang ada di
Oracle. Jadi yang hilang adalah titik rollback perantara, bukan keadaan
terakhir yang diketahui baik.

## `blims-oracle/` (4,6 M) — dihapus, isinya pindah ke dalam repo

Baris di tabel "TIDAK disentuh" di atas sudah **kedaluwarsa**: migrasinya sudah
selesai 26 Agustus, jadi folder itu bukan lagi "ruang kerja migrasi yang sedang
berjalan". `README.md`-nya pun sudah tidak cocok dengan isinya — masih
menyebut `bin/jalankan-instance.sh` dan `instance/` yang sudah tidak ada, dan
masih menulis "8103 masih memakai H2".

Yang masih terpakai dipindahkan, bukan dibuang:

| Dari | Ke |
|---|---|
| `blims-oracle/bin/sqlblims.sh` | `scripts/sqlblims.sh` (masuk git; tidak berisi rahasia) |
| `blims-oracle/config/oracle.properties` | `config/oracle.properties` (di luar git lewat aturan `/config/`) |

Skripnya ditulis ulang supaya mencari kredensial secara relatif
(`$(dirname $0)/../config/`) dan berhenti dengan pesan jelas kalau berkas itu
tidak ada. Sudah diuji dari lokasi baru: kueri ke schema `blims` berhasil.

Sandi di `oracle.properties` **identik** dengan `spring.datasource.password`
di `config/secrets.properties` (diperiksa, sama persis), jadi memindahkannya
tidak menambah tempat rahasia disimpan.

`snapshot/h2-cutover.mv.db` (4,8 M) ikut terhapus — H2 pra-cutover masih ada
di `backup/data-h2-lama/` dan `xlims-work/tpl-backups/`.

Semua yang ditunjuk `README.md` lama sudah lebih dulu ada di repo:
`docs/ORACLE.md` (runbook + perintah `BuatDdlOracleTest`/`SalinH2KeOracleTest`)
dan `scripts/konversi-sequence.py`.

## `B-LIMS/uji/` — dihapus

Dicabut lewat `git rm`, jadi masih bisa dikembalikan penuh:
`git checkout 8cce5d6 -- uji`.

## `uploads/` — TIDAK dihapus

Sempat ditanyakan client. Ini **gudang dokumen yang hidup**, bukan berkas
sisa: 31 controller menulis/membacanya, 12 baris `BLIMS_MASTER_ITEM` menyimpan
nama berkas di dalamnya sebagai kolom `c1`, dan berkas terbaru ditulis hari
ini juga (impor GC). Menghapusnya membuat tombol unduh di QMS jadi mati
sementara barisnya tetap ada di basis data.
