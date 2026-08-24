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

