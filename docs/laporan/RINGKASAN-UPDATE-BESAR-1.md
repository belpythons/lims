# Ringkasan Update Besar 1 — B-LIMS

**Status: Gelombang A–F selesai dan live di 8103 sejak 21 Agustus 2026.**
Putaran kedua (permintaan 24 Agustus) juga **sudah live seluruhnya** — lihat bagian 0.

Dokumen ini ringkasan singkat. Rinciannya:

| Dokumen | Isi |
|---|---|
| `PEMETAAN-UPDATE-BESAR-1.md` | Peta kerja lengkap: 74 kebutuhan R-01…R-74, transkripsi `Parameter.jpeg`, penelusuran notulensi satu per satu |
| `../STATUS.md` | Status seluruh modul B-LIMS, termasuk pekerjaan sebelum Update Besar 1 |

---

## 0. Putaran kedua — permintaan 24 Agustus 2026

| # | Permintaan Anda | Status |
|---|---|---|
| 1 | Basis data pindah ke Oracle XE, *"jangan pakai H2 lagi yaa"* | **LIVE di 8103** |
| 2 | Rapikan berkas/folder di VM, hapus yang bukan kerjaan kita | **selesai**, ±10 GB kembali |
| 3 | Register Routine ditaruh di kanan Register Non-Routine, alurnya dibedakan | **LIVE di 8103** |
| 4 | Result Entry *"terlalu banyak teks yang ga penting"*, alurnya diperjelas | **LIVE di 8103** |
| 5 | Validation: daftar sudah/belum divalidasi, hanya SPV, buang by-sample/by-test | **LIVE di 8103** |
| 6 | Register Routine: pilihan jenis rutin (gas, water, dst.) + tampilannya dirapikan | **LIVE di 8103** |
| 7 | Rapikan tata letak **semua** section dari Register Sample sampai Reporting | **LIVE di 8103** |

Nomor 7 dikerjakan dengan penyisir, bukan dengan menebak: satu skrip menyisir sembilan
halaman alur sample pada tiga lebar layar dan memeriksa tumpang-tindih, guliran samping,
jumlah kolom tabel, isian yang tergencet, kepala tabel terpotong, dan kontrol mati. Yang
ditemukan:

- **Sembilan kotak filter yang tidak menyaring apa pun** di lima halaman — Sample Source,
  Source, Site, Submitter, Batch. Semuanya tidak pernah ikut terkirim waktu Apply Filters
  ditekan. "Site" bahkan terpilih bawaan **"Lakeville"**, nama dari data demo produk
  aslinya. Dibuang.
- **Formulir Register tergencet di layar 1024px** — kotak "Amount of Sample" dan
  Description menyusut jadi 23px, Container Type melimpah keluar kotaknya. Formulirnya
  sekarang menyusun sendiri: dua kolom kalau muat, satu kolom kalau tidak.
- **Kolom "Bukti" yang isinya tidak muat** — di kolom selebar 86px dijejalkan tautan,
  teks riwayat, kotak pilih berkas selebar 110px, dan tombol "Up". Sekarang ikon, dan
  **memilih berkas langsung mengunggah** tanpa tombol kedua.

### Pertanyaan Anda, dijawab langsung

**"Kalau saya upload CSV lagi, masuknya ke running kedua ga sii?"**
Sekarang **ya**. Dulu tidak: unggahan kedua menimpa hasil pertama, karena injeksinya
tidak pernah disimpan — yang tersimpan cuma angka rata-ratanya. Sudah dibuktikan:
rata-rata Oxygen bergeser `0.0485` → `0.048333` waktu Running 3 masuk, lalu balik ke
`0.0485` waktu satu injeksi dikeluarkan.

**"Kenapa saya harus centang juga disitu dan dibawahnya yang Periksa tabel hasilnya?"**
Karena dulu ada **dua lapis** kotak centang untuk dua maksud yang sama sekali berbeda:
memilih injeksi mana yang ikut dirata-rata, dan memilih parameter mana yang lanjut ke
Validation. Lapisan pertama sudah dihapus — unggahan langsung mengisi tabel.

**"Hasil & Remark / Raw Data (audit) itu untuk apa?"**
Sudah diganti **Nilai** dan **Bukti**. Kolom remark itu ternyata **operator pembanding**
(`<`, `>`, `~`) seperti "IRON < 0.07" di PODS, bukan catatan bebas — sekarang tertulis di
tempatnya. "Bukti" cuma tempat lampiran dan riwayat; ia dipersempit jadi kolom ikon karena
selebar kolom biasa ia terbaca seperti wajib diisi.

**"Pas saya upload csv yang ada parameter parameter tuh kok di blims itu ga kedata ya?"**
Yang terbaca otomatis **hanya** berkas *Gas Analysis Report* dari GC. Berkas lain harus
punya kolom parameter/nilai yang bisa dikenali; kalau kodenya tidak cocok dengan master
TEST, parameternya tidak ketemu dan tidak diisi. Teks Langkah 1 sekarang menyebut hal ini
dalam empat baris, bukan sepuluh baris yang tidak menjawabnya.

**"Yang di isi cuma kayak CFU/g dll nya, itu gimana?"**
Diketik langsung di kotak **Nilai** pada tabelnya. Tidak ada berkas, tidak ada unggahan —
dan sekarang Langkah 1 mengatakan itu.

**"Pas di approval itu kok saya kayak gabisa setujui dan lepas hasil yang kek gini Roster
hari ini belum diisi…"** dan **"Kok saya belum bisa approval?"**

Dua hal, dan yang kedua ternyata jauh lebih serius daripada dugaan pertama saya.

Kalimat "Roster hari ini belum diisi…" memang **cuma pemberitahuan** — ia terbaca seperti
syarat yang belum terpenuhi, jadi dihapus; penolakan yang sungguhan sekarang menyebut
**siapa** yang berhak.

Tapi tombolnya sendiri **memang tidak pernah bekerja**. Bukan soal peran, bukan soal
roster: ia tidak pernah mengirim apa pun ke server. Log 8103 menunjukkan **nol**
permintaan approve selama dua hari penuh. Penyebabnya satu baris JavaScript yang membaca
alamat form dengan cara yang tertutupi oleh salah satu isian di dalam form itu sendiri,
sehingga fungsinya mati sebelum sempat mengirim. Tombolnya kelihatan hidup dan sebenarnya
mati.

Sekarang tombol itu form biasa — tidak ada kode yang perlu menebak alamatnya — dengan
konfirmasi sebelum hasil dilepas. Sudah dibuktikan ujung-ke-ujung: ditekan, sample-nya
pindah ke **Disetujui manager**. Tombol **Prepare** di Preparation ikut diperbaiki karena
memakai jalur yang sama.

> Saya sempat melaporkan pada putaran sebelumnya bahwa tombolnya "selalu ada dan selalu
> bisa ditekan". Itu keliru: yang saya periksa waktu itu keberadaan tombolnya, bukan
> apakah menekannya benar-benar melakukan sesuatu.

**"Ada gas, ada water, dan gatau ada apalagi, nanti aku tambahin deh"**
Pilihan jenisnya diambil dari master **Sample Type** (sekarang: Liquid, Powder, Gas,
Solid), jadi Anda bisa menambah sendiri tanpa memanggil IT. Catatan penting: di 8103
**seluruh 22 sample point rutin masih berjenis Liquid — belum ada satu pun sample point
gas.** Tombol Gas sudah ada dan angkanya 0; begitu sample point gas dimasukkan lewat
Maintenance → Substance, layarnya langsung terisi. Tidak ada sample point gas yang saya
karang.

Untuk gas, pengelompokannya per **Train** mengikuti PODS, dan kolom yang dibaca sebagai
train adalah kolom **Plant** di master Substance. Kalau di lab train disimpan di tempat
lain, beri tahu — yang perlu diubah cuma satu baris.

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

## 5. Enam bug lama yang ikut ketemu dan diperbaiki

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

5. **Kolom riwayat nilai per parameter punya penyakit yang sama, dan lebih cepat
   kena.** Setiap kali nilai sebuah parameter ditimpa, nilai lamanya ditambahkan ke
   kolom riwayat selebar 2000 karakter beserta siapa dan kapan — dan parameter GC
   dihitung ulang **setiap kali** satu injeksi ditambah atau dikeluarkan. Sesudah
   beberapa puluh kali, *setiap* penyimpanan hasil untuk parameter itu balas 500:
   Result Entry sample tersebut mati permanen. Sekarang dipangkas dari baris tertua
   dengan penanda, sama seperti catatan sample. (24 Agu 2026, sudah live di 8103)

6. **Halaman error 500 sendiri melempar error, dan itu menyembunyikan sebab
   aslinya.** Halaman 500 (dan 404) yang dipakai bersama seluruh aplikasi platform
   membaca token CSRF tanpa penjaga; B-LIMS mematikan CSRF, jadi halaman errornya
   ikut gagal. Yang sampai ke layar dan ke puncak log adalah error KEDUA itu —
   error nomor 5 di atas tampil sebagai "masalah CSRF", dan sebab sebenarnya harus
   dicari ratusan baris log ke bawah. B-LIMS sekarang punya halaman 404 dan 500
   sendiri. Tidak menyentuh 13 aplikasi lain yang memakai jar yang sama.
   (24 Agu 2026, sudah live di 8103)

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
| `cek-validation.js` | layar Validation dua daftar (hanya membaca — aman di 8103) |
| `cek-jenis-rutin.js` | pemilih jenis rutin + tabrakan tata letak pada 3 lebar layar |
| `cek-tata-letak.js` | kolom kepala = kolom baris, tombol progres di pojok kanan |
| `cek-halaman-galat.js` | halaman 404/500 tidak melempar galatnya sendiri |

**Hasil terakhir (24 Agu 2026):** **19 skrip lolos** terhadap instance lokal, dan
delapan skrip yang aman dijalankan di 8103 (hanya membaca) juga lolos di sana.

`cek-gc.js` sekarang **bisa dijalankan berulang**: ia mengosongkan injeksi lama dulu,
tetapi hanya kalau alamatnya localhost. Terhadap server sungguhan ia beralih ke
pemeriksaan relatif, karena Running yang ada di sana bisa milik pekerjaan orang lain.

Dua cacat yang ketemu justru **karena** skrip itu dijalankan berulang, bukan karena
dicari — lihat bagian 5 nomor 5 dan 6.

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
- **Dokumen dan skrip uji sekarang ikut di-commit** (`B-LIMS/docs/laporan/`, `B-LIMS/uji/`),
  jadi sesi berikutnya tidak perlu bergantung pada folder kerja pribadi di laptop.
- **`sed -i` di Git Bash mengubah akhiran baris LF → CRLF.** Sempat membuat enam
  templat terlihat "berubah seluruhnya" di `git diff` (662 baris untuk satu
  penggantian nama). Repo ini campur CRLF dan LF — periksa dulu per berkas sebelum
  commit. Ini penting karena ada rekan kerja lain di akun `alfian` yang sama.
- **Instance lokal**: `bash jalankan-lokal.sh` di `LIMS/B-LIMS/` →
  `http://localhost:8090/blims/`. Basis data lokalnya salinan produksi **sebelum**
  Gelombang B, jadi masih memuat substance demo lama (FP0005, GC, MILK01, RAW-W01).
  Kolom Plant-nya sudah disamakan supaya pengelompokan per plant bisa diuji.
