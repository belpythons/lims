# Ringkasan Update Besar 1 — B-LIMS

**Status: SELESAI.** Gelombang A sampai F semuanya sudah live di 8103 per
21 Agustus 2026.

Dokumen ini ringkasan singkat. Rinciannya:

| Dokumen | Isi |
|---|---|
| `PEMETAAN-UPDATE-BESAR-1.md` | Peta kerja lengkap: 74 kebutuhan R-01…R-74, transkripsi `Parameter.jpeg`, penelusuran notulensi satu per satu |
| `../STATUS.md` | Status seluruh modul B-LIMS, termasuk pekerjaan sebelum Update Besar 1 |

---

## 1. Yang sudah jadi dan live

| Gel. | Isi | Commit |
|---|---|---|
| **A** | Auto-submit sesudah Register, filter kiri bisa dilipat, pembersihan teks halaman Approval, pengalihan surel ke `fijarsatria07@gmail.com` | `3f5939e` |
| **B** | Master Substance dibangun ulang: 30 baris lama dihapus, 22 sample point Wet Lab dari `Parameter.jpeg` | `3f5939e` |
| **E** | Impor hasil GC: satu berkas = satu injeksi, senyawa jadi kolom, rata-rata dihitung di server | `a2d76f4` |
| **C** | Jadwal rutin Wet Lab — 53 baris + layar admin | `15ecdae` |
| **D** | Register Routine — halaman baru, nomor RLS rutin mulai 5001 | `15ecdae` |
| **F** | Penggantian nama field + metode uji & alat per parameter | `15ecdae` |

Semuanya ada di branch `fitur/alur-approval-register` di Gitea.

### Permintaan langsung Anda (U1–U6) — semua terpasang

1. **U1** Setelah klik Register, sample langsung masuk approval — tidak perlu scroll
   lalu submit lagi.
2. **U2** Semua filter di kiri bisa ditutup jadi batang tipis; pilihannya diingat
   per halaman.
3. **U3** Tab "Receive" di Reception and Allocation dihapus.
4. **U4** Tombol "Reception and Allocation" di Submit & Approval dihapus.
5. **U5** Teks panjang di halaman Approval dihapus, disisakan satu baris peringatan
   soal roster (sesuai pilihan Anda).
6. **U6** Semua surel approval — pertama maupun akhir — dialihkan ke
   `fijarsatria07@gmail.com`, siapa pun submitter-nya.

### Fitur baru yang lebih besar

**Impor CSV GC** (Result Entry) — unggah semua injeksi sekaligus, senyawa tampil
sebagai kolom, baris rata-rata berubah langsung waktu injeksi dicentang/dilepas.
Injeksi bertanda `Manual Mod.` diberi penanda merah. Rata-ratanya dihitung di server,
bukan diambil dari halaman. Jejak "IMPOR GC" tercatat di sample.

**Jadwal Rutin** (Maintenance → Test Maintenance → Jadwal Rutin) — 53 baris jadwal
Wet Lab, disunting lewat kisi centang 7 hari × 3 shift. Lab bisa mengubahnya sendiri
tanpa memanggil IT.

**Register Routine** (halaman baru) — tab per Plant, parameter tercentang sendiri
menurut hari + shift, sample point dicentang manual oleh analis yang tahu unit mana
hari itu beroperasi. Shift **dipilih**, bukan diambil dari jam server.

**Metode & Alat per Parameter** (Maintenance → Test Maintenance) — satu parameter
boleh punya banyak metode uji dan banyak alat. Daftar metodenya diambil dari master
QMS yang sudah ada (177 dokumen TKI/TKPA), bukan daftar baru.

---

## 2. Yang masih ditunggu dari client / Lab

Ini **bukan pekerjaan kode yang tertinggal** — semuanya sudah ada tempatnya di
aplikasi, tinggal diisi. Sengaja dikosongkan karena mengisinya sendiri berarti
mengarang data.

| # | Yang ditunggu | Di mana mengisinya |
|---|---|---|
| 1 | **Jadwal 4 pasangan** yang tidak terbaca di foto: BFW Iron & Copper, Boiler Water Iron & Sodium | Maintenance → Jadwal Rutin, sudah muncul sebagai "belum dijadwalkan" |
| 2 | **Pemeriksaan 5 baris "Perlu Konfirmasi"**: Jacket Water, A/C Fan, Cooling Tower, dua Cooling Water — dibaca di bagian foto paling melengkung | Maintenance → Jadwal Rutin, bertanda kuning |
| 3 | **Pemetaan metode uji & alat per parameter** — baru 0 dari 58 parameter | Maintenance → Metode & Alat per Parameter |
| 4 | **Satuan `G-HHV`** dan **batas spesifikasi 11 parameter gas** — tidak ada di berkas GC | Maintenance → Tests |
| 5 | **Berkas CSV "model kedua"** (nama sample berulang dalam satu berkas) — dijanjikan Pak Aul di rapat | kirim berkasnya, R-51 & R-54 menyusul |
| 6 | **Contoh LHU** dan format nomornya | dijanjikan di rapat |
| 7 | **Keputusan R-42**: kalau shift yang sama didaftarkan dua kali di hari yang sama, sistem **menolak** atau cukup **memperingatkan**? | perlu jawaban dulu |
| 8 | **Kolom Sample Type (`c6`) 22 sample point masih kosong** — akibatnya penyaring Sample Type di pemilih Substance tidak menyaring apa-apa | Maintenance → Substances |

> Soal no. 8: isinya dulu memang tidak terpakai ("112", "hhy", "W-SIO2-A" — sisa data
> demo). Tidak saya isi sendiri karena menggolongkan Plant 31 sebagai "Utilities" atau
> bukan adalah keputusan client, bukan tebakan yang boleh saya buat.

---

## 3. Dua tafsiran saya yang perlu dipastikan

**a. Label "Wujud Sample"**

Anda minta `Source Location` diganti jadi `Sample Type` (R-10). Masalahnya form
Register **sudah punya** field bernama "Sample Type" (isinya Liquid/Solid, dari
`SUBSTANCE.c1`). Kalau dua-duanya bernama sama, formnya punya dua label identik.

Jadi yang lama saya ganti jadi **"Wujud Sample"**. Transkrip rapat [68] memang
mencampuradukkan "sample type", "kategori", dan "substance", jadi ini keputusan saya.
Kalau namanya kurang cocok, tinggal bilang — penggantiannya cuma label, tidak
menyentuh data.

**b. Tab "Beberapa Sample Sekaligus"**

Notulensi menulis tab `Bulk Sample` diganti jadi `Routine`. Tapi tab itu sebenarnya
cuma mendaftarkan **beberapa salinan sample non-rutin** sekaligus, bukan pengambilan
rutin. Menamainya "Routine" akan membuat dua hal berbeda bernama sama, sekarang
setelah Register Routine benar-benar ada.

Jadi kata "Bulk" yang menyesatkan itu saya buang — di lab "bulk" berarti rutin —
tanpa menghapus fiturnya, dan pendaftaran rutin yang sebenarnya punya tab sendiri.

---

## 4. Perubahan yang perlu diketahui pemakai

**Nomor RLS berubah bentuk.** Dari `NR-2608-0001` jadi **`RLS-2026-00001`** — lima
digit, berurut, satu seri per tahun. Satu ruang nomor untuk rutin dan non-rutin:
non-rutin mengambil 1..5000, **rutin mulai 5001**.

**Nomor lama tidak diubah.** Tujuh sample yang sudah ada tetap memakai nomor
`NR-2608-xxxx`-nya. Menomori ulang RLS yang sudah pernah dikirim ke pemohon berarti
dua kertas menyebut nomor berbeda untuk pekerjaan yang sama.

**Nama kolom berubah** di Preparation, Result Entry, dan Validation:

| Dulu | Sekarang |
|---|---|
| Source Location | Sample Type |
| Test Code | Parameter — isinya **nama** parameter ("pH"), kodenya tertulis kecil di bawahnya |
| Test Description | Metode Uji — sekarang dropdown metode sungguhan |
| Order | Number |
| — | kolom **Unit** baru di Result Entry |

---

## 5. Empat bug lama yang ikut ketemu dan diperbaiki

1. **Blok `<script>` halaman Approval mati total** — ada string JavaScript yang tidak
   pernah ditutup, menelan 17 baris CSS dan dua fragment. Akibatnya gaya halaman
   Approval tidak pernah jalan. (Gelombang A)
2. **Catatan sample (`notes`) tidak pernah ditampilkan di halaman mana pun** — jejak
   audit tersimpan tapi tidak bisa dibaca siapa pun. Sekarang tampil hanya-baca di
   Result Entry. (Gelombang E)
3. **Unggahan campuran diam-diam membuang berkas non-GC** — kalau satu berkas GC ikut
   diunggah, berkas lainnya hilang tanpa pemberitahuan. Sekarang kedua pratinjau
   tampil berdampingan. (Gelombang E)
4. **Tombol Terapkan di impor GC balas 500 sesudah sample dipakai berulang kali**
   — kolom `notes` cuma selebar 2000 karakter, sedangkan satu baris jejak impor GC
   memuat nama berkas keluaran alat yang panjang (~215 karakter). Jadi sesudah
   kira-kira **sepuluh** impor pada sample yang sama, kolomnya penuh dan sejak itu
   *setiap* penekanan Terapkan gagal — hasil ujinya tidak jadi tersimpan, dan yang
   terlihat analis cuma halaman error. Diperbaiki tiga lapis:
   kolomnya dilebarkan ke 8000, isinya sekarang dipangkas dari baris tertua (dengan
   penanda terang-terangan, bukan potongan diam-diam), dan pelebarannya dijalankan
   lewat `BlimsSkemaMigrasi` karena `ddl-auto=update` **tidak pernah** mengubah lebar
   kolom yang sudah ada — mengganti `@Column(length=...)` saja tidak berpengaruh
   apa-apa pada basis data yang sudah jalan. (24 Agu 2026, sudah live di 8103)

   > Bug ini baru ketahuan waktu skrip ujinya dijalankan ulang berkali-kali —
   > persis pola pemakaian analis yang mengulang satu sample. Sekali dua kali coba,
   > semuanya tampak baik-baik saja.

---

## 6. Cara memeriksa sendiri

Skrip ujinya sekarang **ikut di dalam repo**, di `B-LIMS/uji/`, lengkap dengan dua
berkas contoh keluaran GC — jadi tidak lagi tercecer di folder kerja pribadi.
Petunjuk lengkapnya di `uji/README.md`.

```bash
cd B-LIMS/uji
npm install                 # sekali saja, mengambil puppeteer-core
node cek-jadwal.js          # bawaannya instance LOKAL :8090
```

Semua skrip menerima `BLIMS_BASE`, dan **bawaannya instance lokal** — 8103 hanya
tersentuh kalau alamatnya diisi sendiri:

```bash
BLIMS_BASE=http://10.10.1.187:8103/blims node cek-jadwal.js
```

Akun dan jalur Chrome juga bisa diganti lewat `BLIMS_USER` / `BLIMS_PASS` /
`BLIMS_CHROME`, supaya skripnya tidak ikut rusak begitu sandi bawaan `admin/admin123`
(salah satu temuan audit) diganti.

| Skrip | Yang diperiksa |
|---|---|
| `cek-gc.js` | impor GC ujung-ke-ujung (mendaftarkan hasil — jangan di 8103) |
| `cek-jadwal.js` | layar Jadwal Rutin; baris ujinya dihapus lagi di akhir |
| `cek-register-rutin.js` | Register Routine; **hanya mendaftarkan** kalau `BLIMS_UJI_DAFTAR=1` |
| `cek-metode-alat.js` | pemetaan metode/alat + penggantian nama kolom |
| `cek-impor-rangkap.js` | impor berkas biasa, penanganan nama parameter rangkap |
| `cek-jserror.js` | error JavaScript di delapan halaman alur sample |

**Hasil terakhir (24 Agu 2026):** semuanya lolos terhadap instance lokal, termasuk
`cek-gc.js` yang dijalankan sekali lagi dengan kolom `notes` sengaja diisi sampai
hampir penuh — untuk membuktikan jalur pemangkasannya benar-benar jalan, bukan cuma
lolos di uji unit.

---

## 7. Catatan teknis untuk sesi berikutnya

- **Push ke Gitea dari laptop gagal** — token Windows Credential Manager kedaluwarsa
  (`remote: Failed to authenticate user`). Jalan pintas yang dipakai: `git bundle` →
  `scp` ke server → `git fetch` dari bundle → push dari `/home/alfian/blims-live`
  (server pakai `credential.helper=store`, kredensialnya masih sah).
- **`ddl-auto=update` tidak pernah melebarkan kolom yang sudah ada.** Ia hanya
  MENAMBAH tabel dan kolom baru. Mengubah `@Column(length=...)` di kelas entity
  karena itu tidak berpengaruh apa-apa pada basis data yang sudah jalan — kolomnya
  tetap selebar waktu pertama kali dibuat. Pelebarannya harus dijalankan sendiri;
  di repo ini lewat `BlimsSkemaMigrasi` (aman diulang, memeriksa lebar dulu lewat
  metadata JDBC, dan mencatat kalau gagal tanpa menggagalkan boot).
- **Bean `JdbcTemplate` yang polos di aplikasi ini menunjuk ke Oracle HR**, bukan ke
  H2 utama: `HrDataSourceConfig` sudah mendefinisikan bean `hrJdbcTemplate`, jadi
  autoconfigure Spring Boot tidak membuat yang bawaan. Kalau perlu JDBC langsung ke
  basis data utama, minta `DataSource` dengan `@Qualifier("dataSource")` secara
  eksplisit.
- **Dokumen dan skrip uji sekarang ikut di-commit** (`B-LIMS/dokumen/`, `B-LIMS/uji/`),
  jadi sesi berikutnya tidak perlu bergantung pada folder kerja pribadi di laptop.
- **`sed -i` di Git Bash mengubah akhiran baris LF → CRLF.** Sempat membuat enam
  templat terlihat "berubah seluruhnya" di `git diff` (662 baris untuk satu
  penggantian nama). Repo ini campur CRLF dan LF — periksa dulu per berkas sebelum
  commit. Ini penting karena ada rekan kerja lain di akun `alfian` yang sama.
- **Instance lokal**: `bash jalankan-lokal.sh` di `LIMS/B-LIMS/` →
  `http://localhost:8090/blims/`. Basis data lokalnya salinan produksi **sebelum**
  Gelombang B, jadi masih memuat substance demo lama (FP0005, GC, MILK01, RAW-W01).
  Kolom Plant-nya sudah disamakan supaya pengelompokan per plant bisa diuji.
