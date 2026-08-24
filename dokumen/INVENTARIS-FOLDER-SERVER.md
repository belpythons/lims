# Inventaris folder B-LIMS di server — 24 Agustus 2026

Diminta: "rapikan semua file/folder, yang tidak berguna hapus saja". Ini
**daftarnya, belum ada yang dihapus.** Setiap baris disertai alasan dan bukti,
supaya keputusannya bisa diambil tanpa harus membuka servernya sendiri.

`/home/alfian` berisi **124 entri**, dan sebagian besar milik proyek lain
(`simper-tc`, `internship-tc`, `services-warehouse-tc`, `badak-ai-staging`,
`spark-tc`, `dms`, dan belasan Tomcat lain yang **sedang berjalan**). Yang
didaftar di sini **hanya yang jelas milik B-LIMS/xLIMS**. Sisanya tidak saya
sentuh dan tidak saya nilai.

Disk sekarang: **247 GB terpakai dari 490 GB (53%)**. Tidak ada tekanan ruang,
jadi tidak ada yang perlu dihapus karena terpaksa.

---

## JANGAN DISENTUH

| Folder | Ukuran | Alasan |
|---|---|---|
| `B-LIMS/` (= `labcore/`) | 7,3 G | **Folder runtime 8103.** `labcore` adalah symlink ke sini. Isinya jar yang sedang dijalankan, `data/laboratory_db.mv.db` (data client), `uploads/`, dan `application.properties`. |
| `blims-live/` | 380 M | **Repo kerja**, `git@gitea .../B-LIMS.git`, HEAD `9002996`. Tempat build dilakukan. |
| `xlims-test/` | 88 M | Melayani **`xlims-8104.service` yang SEDANG AKTIF** (port 8104 benar-benar mendengar). Bukan sisa. |
| `blims-oracle/` | 362 M | Ruang kerja migrasi Oracle yang sedang dipakai sekarang — DDL, konverter sequence, salinan basis data. |

---

## KANDIDAT HAPUS — menunggu keputusan Anda

Diurutkan dari yang paling besar.

### 1. `B-LIMS/arsip-jar-lama/` — 7,2 GB, 88 berkas

Salinan jar dari **setiap kali deploy sebelum proyek ini memakai git**
(15 Juli – 19 Agustus). Folder ini punya `BACA-INI.md` sendiri yang sudah
menuliskan kapan boleh dihapus:

> "Setelah beberapa bulan berjalan dengan git dan tidak pernah sekali pun
> dibutuhkan."

Riwayat git dimulai **29 Juli 2026**; sekarang 24 Agustus — **baru 4 minggu**,
belum "beberapa bulan". Tapi ini juga **satu-satunya rekaman kondisi aplikasi
sebelum 29 Juli**.

**Saran saya: jangan dihapus seluruhnya, dipangkas saja.** 88 berkas itu
sebagian besar `*.claudebak.*` yang jaraknya hitungan menit — enam jar dari
16 Juli 05:20 sampai 05:59, isinya nyaris sama. Menyisakan **satu jar per hari**
(9 tanggal) sudah cukup menjawab pertanyaan "kok dulu jalan sekarang tidak",
dan ukurannya turun dari 7,2 GB ke sekitar 800 MB.

Kalau Anda memilih hapus total, hilangnya rekaman 16–28 Juli itu **permanen** —
tidak ada di git.

### 2. `blims-work-lama/` — 981 MB, terakhir disentuh 29 Juli

Ruang kerja cara lama (decompile + `jar uf`) yang sudah digantikan build Maven
`scripts/build.sh`. Bukan repo git. Perlu **satu pemeriksaan** sebelum dihapus:
apakah ada berkas di dalamnya yang belum pernah masuk repo. Saya belum
memeriksanya satu per satu — itu bagian dari langkah berikutnya kalau Anda
setuju arah ini.

### 3. `blims-deploy-backup/` — 690 MB, 19 Agustus

Cadangan deploy. Perlu diperiksa apakah isinya jar (sudah terwakili git +
`tpl-backups/`) atau ada yang lain.

### 4. `blims-gitea/` — 430 MB

Klon repo **`BLIMS-old.git`** — repositori LAMA, bukan yang sekarang dipakai.
HEAD-nya `1df2a60`. Isinya ada di Gitea, jadi menghapus klon lokalnya tidak
menghilangkan apa pun yang tidak bisa diambil lagi.
**Kandidat paling aman dari semuanya.**

### 5. `blims-deps/` — 172 MB, 29 Juli

Folder jar dependensi untuk cara build lama (`javac` manual). Sejak `pom.xml`
ada, dependensinya diambil Maven dari `~/.m2`. `scripts/build.sh` sendiri
menuliskan folder ini sebagai "cara lama" yang digantikan.

### 6. `blims-t4/` — 171 MB, 6 Agustus

Belum jelas isinya apa. Perlu diperiksa dulu.

### 7. `xlims-work/` — 175 MB

Berisi **`tpl-backups/`**, tempat cadangan wajib menurut CLAUDE.md — termasuk
cadangan jar dan basis data sebelum deploy kemarin. **Foldernya jangan dihapus**;
yang bisa dipangkas hanya isi `tpl-backups/` yang sudah sangat lama.

### 8. `lims-v2/` — 172 MB, 13 Agustus

Instance lain yang menurut CLAUDE.md "jangan disentuh" (dulu di port 8199).
Perlu dipastikan dulu apakah masih dipakai — saat ini tidak ada service systemd
yang menunjuk ke sana.

---

## Ringkasan angka

| Kalau disetujui | Ruang yang kembali |
|---|---|
| Pangkas `arsip-jar-lama` jadi satu jar per hari | ± 6,4 GB |
| `blims-gitea` (klon repo lama) | 430 MB |
| `blims-deps` (cara build lama) | 172 MB |
| `blims-work-lama` (sesudah diperiksa) | 981 MB |
| `blims-deploy-backup` (sesudah diperiksa) | 690 MB |
| **Total** | **± 8,7 GB** |

Perlu diingat: **ada rekan kerja lain di akun `alfian` yang sama** (SSH dari
10.131.23.10). `blims-t4` dan `blims-deploy-backup` bisa saja milik mereka.
Sebelum menghapus keduanya sebaiknya dipastikan dulu ke yang bersangkutan.

## Cara saya akan menghapusnya kalau disetujui

1. `tar` seluruh yang akan dihapus ke satu arsip di luar pohon aplikasi,
   dengan daftar isinya dicatat.
2. Hapus per folder, satu per satu, dengan `ls` sebelum dan sesudah.
3. Verifikasi 8103 dan 8104 masih balas HTTP 200.
4. Arsipnya baru dihapus setelah Anda bilang tidak ada yang hilang.

Tidak ada `rm -rf` borongan tanpa langkah 1.
