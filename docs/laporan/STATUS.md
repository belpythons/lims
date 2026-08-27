# Status Pengerjaan BLIMS (dulu xLIMS) — PT Badak NGL

Dokumen ini adalah **ringkasan kerja lengkap** untuk melanjutkan pekerjaan di proyek LIMS
tanpa bergantung pada riwayat percakapan sebelumnya. Baca ini dulu sebelum mengambil
tindakan apa pun. Aturan keras (data client, no-sudo, dll.) ada di `CLAUDE.md` di folder
ini — dokumen ini fokus pada **apa yang sudah dikerjakan, apa yang belum, dan kenapa**.

Terakhir diperbarui: 2026-08-27 (Gelombang N: "Save & Send to Validation"
akhirnya benar-benar mengirim, layar menyebut apa yang menahan sample, dan
Preparation bisa menyamakan metode/alat ke semua parameter. Gelombang M: module "Media Center" jadi
"Control Media Center", dan mengganti jenis/shift/tanggal di Register Routine
tidak lagi menghapus Submitter yang sudah diisi. Gelombang L: pindah tahap tidak lagi
melempar halaman ke bawah, menyimpan tidak lagi berkedip, komposisi GC
terlihat supervisor di Validation, sample point rutin tampil tanpa memilih
shift, dan Reporting memperlihatkan hasil analis. Gelombang K: repo dan runtime disatukan
ke satu folder `/home/alfian/B-LIMS`, mengikuti pola B-iFAMS. Gelombang J: sebelas commit dari kerja di
rumah dipasang ke 8103 di atas Oracle, dan seluruh uji yang menulis akhirnya
berpenjaga host. Gelombang I: gas routine akhirnya bisa
didaftarkan, seluruh jalur pengubah dijaga antar-analis, layar List Sample,
Allocation banyak sample sekaligus, lencana Routine/Non-Routine, label layar
disamakan jadi Inggris, **seluruh data Oracle HR dicabut dari BLIMS**, dan
**H2 berhenti jadi basis data** — Oracle XE kini bawaannya, drivernya tidak
ikut di war).

> **Kerja di rumah / tanpa VM:** baca `LANJUT-DI-RUMAH.md` di folder ini. Salinan lokal
> sudah disegarkan 20 Agu 2026 (branch `fitur/alur-approval-register` ikut masuk, repo
> `blims-gitea` ikut diklon), build offline dan boot lokal sudah diuji ulang dan berhasil.

---

## Gelombang N — Save & Send yang akhirnya mengirim (27 Agu 2026, commit `5f1ff4d`)

### "Save & Send to Validation" tidak mengirim apa pun — GC

Ditelusuri ke 8103 pada sample gas `1E-1-2026-0002`, bukan ditebak. **Dua sebab,
dan keduanya diam.**

**Sebab 1 — tombolnya tidak menepati namanya.** Pelepasan hanya mengenai
parameter yang kotak `pilih`-nya tercentang. Untuk komposisi, kotak itu
digerakkan label "Lanjutkan ke Validation" di kepala grup, dan label itu **tidak
tercentang secara bawaan**. Jadi menekan tombol bertuliskan "Save & Send to
Validation" tanpa lebih dulu menemukan dan mencentang label terpisah itu = tidak
ada yang dikirim, tanpa satu keluhan pun.

Bukti dari instance sungguhan: sebelas senyawa berstatus "Terisi" (layak
dilepas), tidak satu pun berpindah, kotak pilih tercentang **nol**. Sisi
peramban diperiksa terpisah dan ternyata benar — 14 `name="pilih"` dan
`name="lanjutkan"` memang ikut dalam kiriman *kalau* dicentang. Jadi bukan
kiriman yang hilang; memang tidak ada yang dicentang.

Sekarang: tombol ditekan tanpa satu pun centang → yang dikirim **seluruh**
parameter yang layak. Itu satu-satunya bacaan masuk akal dari kalimat di
tombolnya. Centang tetap dihormati kalau ada — itu jalannya kalau analis
sengaja mengirim sebagian.

**Sebab 2 — sample tidak pindah walau parameternya sudah dikirim.** Sample baru
berstatus `Tested` (= muncul di layar Validation) kalau **seluruh** parameternya
`Tested`. Sample gas itu punya tiga senyawa tanpa nilai (Ethylene, Neopentane,
Hexane plus) karena GC memang tidak melaporkannya. Sebelas yang lain boleh
dikirim, dan sample-nya tetap tinggal di Result Entry.

Pesan lama berhenti di "N parameter dilanjutkan" lalu diam. Sekarang dua-duanya:
pesannya menyebut sample-nya pindah atau tidak dan **parameter mana** yang
menahan (namanya, bukan jumlahnya), dan Result Entry menuliskannya **di layar**
di Langkah 3 — sebelum tombolnya ditekan. Di tabel komposisi selebar empat belas
kolom, tiga sel kosong tidak kelihatan.

> **Menunggu keputusan lab:** berapa nilai senyawa yang **tidak terdeteksi** GC —
> `0`, atau tanda "tidak terdeteksi"? Selama itu belum ditentukan, sample gas
> tetap tertahan di Result Entry. Program tidak mengisinya sendiri: itu keputusan
> mutu, bukan keputusan yang boleh diambil kode.

### Preparation: isi satu metode/alat, samakan ke semua

Tombol kecil di samping tiap dropdown; menekannya menyalin pilihan baris itu ke
seluruh baris lain pada kolom yang sama.

Yang **tidak** boleh disederhanakan: daftar opsi tiap baris **berbeda**
(`metodePerTest`/`alatPerTest` disusun per parameter). Menyalin buta ke `<select>`
yang tidak punya opsi itu mengosongkan dropdown-nya, dan waktu Simpan ditekan
metode yang tadinya **sudah benar** ikut terhapus — diam-diam, di baris yang
bahkan tidak sedang dikerjakan. Jadi tiap sasaran diperiksa dulu, dan yang
dilewati disebut namanya.

### Verifikasi di 8103 — tanpa satu pun POST

Diperiksa dengan penjaga yang menggagalkan uji kalau ada POST terjadi, supaya
data sample client tidak tersentuh: peringatan penahan muncul dan menyebut
"Ethylene, Neopentane, Hexane plus"; tombol "semua" ada di kedua kolom tiap
baris; menekannya menyalin ke baris lain dan **tidak** mengosongkan baris yang
tidak punya opsi itu.

### Susulan — dua tabrakan tata letak, dua-duanya akibat perubahan di atas

Client mengirim tangkapan layar. Keduanya benar, dan keduanya salah saya.

**Validation.** Panel komposisi disisipkan **sesudah** `</div>` penutup
`.xl-grid`, bukan di dalamnya. `.xl-body` adalah baris flex, jadi panel itu jadi
**kolom ketiga** di samping isi dan kolom aksi — dan karena tabelnya selebar 17
kolom, ia mendesak kolom kiri sampai teksnya tinggal satu kata per baris.

Ditelusuri lewat rantai leluhur, bukan dilihat sekilas: `.xl-grid` 46→246
sementara `.vk` di baris 254. Sesudah diperbaiki: `.xl-grid` 46→327, `.vk` di
dalamnya, `.xl-actions` menyusul di 333. Ditambah `min-width:0` — tanpa itu anak
flex/grid memakai `min-width:auto` (selebar isinya) dan tetap mendorong
tetangganya alih-alih menggulir di kotaknya sendiri.

**Preparation.** `.xl-table td` memakai `white-space:nowrap`. Dropdown-nya
`width:100%`, jadi tombol "semua" tidak bisa turun baris dan meluber ke sel
sebelah. Dibalik jadi `white-space:normal` **hanya** untuk sel yang memuat
dropdown (kelas `.pr-sel`); kolom Number/Parameter/Status tetap `nowrap` supaya
tidak terpotong dua baris.

**Ikonnya juga salah.** `low_priority` tidak ada di `blims-icons.js`, jadi ia
jatuh ke lambang cadangan — lingkaran bergaris, yang justru terbaca sebagai
"dilarang/nonaktif" pada tombol yang gunanya menerapkan pilihan. Jebakan yang
sama pernah kejadian waktu `check_box`/`check_box_outline_blank` belum ada:
ikon tercentang dan tidak tercentang tampak identik. Diganti `done_all`, yang
memang ada di set. **Ikon yang dipakai templat harus dipastikan ada, bukan
diasumsikan ada karena namanya masuk akal.**

Diukur di 8103 dengan membandingkan kotak tiap elemen, bukan dengan melihat
gambarnya: panel 99–1404 di dalam kolom isi 99–1404, kolom aksi mulai 1420,
lebar judul kolom kiri kembali 1305 px, halaman tidak menggulir ke samping, dan
keenam tombol "semua" berada di bawah dropdown-nya tanpa keluar dari selnya.
Tabel komposisi muat utuh pada 1680 px dan menggulir di dalam kotaknya pada 1366
dan 1024 px.

### Folder `uji/` — keputusan client: dihapus

Client memutuskan uji otomatis tidak dipertahankan. Folder `uji/` tetap tercabut
dari repo. Seluruh 43 berkasnya masih utuh di riwayat commit `33b68ec` kalau
suatu saat dibutuhkan lagi. Sejak ini, verifikasi dilakukan dengan memeriksa isi
WAR sebelum dipasang dan memeriksa layar 8103 sesudahnya — skripnya tidak
disimpan di repo.

---

## Gelombang M — nama module, dan Submitter yang berhenti terhapus (27 Agu 2026, commit `33b68ec` + `66f5dfa`)

### 1. "Media Center" jadi "Control Media Center"

Permintaan client. Namanya ternyata ada di **enam berkas**, dan mengganti satu
lalu meninggalkan yang lain adalah pola yang sudah pernah kejadian di proyek ini.
Yang diganti: judul kartu Pilih Module, `alt` gambar, `aria-label`, dan
`data-name` (yang ini bukan sekadar penanda — ia dipakai label tombol titik
navigasi dan pesan toast); judul halaman `/media` dan judul tab; header layout;
daftar module di Library dan jawaban FAQ; nama module di indeks pencarian
lintas-module; label slot foto "Card Module: …".

**Yang sengaja TIDAK ikut**, dan alasannya ditulis di kodenya:

| Tetap | Kenapa |
|---|---|
| rute `/media` | ada di bookmark orang, dan jadi tujuan redirect `/media/hr` yang dipasang waktu Data Karyawan dicabut |
| kunci slot `mod-media-center` | kunci BARIS BASIS DATA (master `MEDIA_SLOT`). Menggantinya membuat foto yang sudah diunggah admin tidak lagi ketemu — kartu module kembali kosong tanpa ada yang tahu sebabnya |
| nama berkas & prefiks `.mc-` | nama internal; menggantinya menambah risiko tanpa menambah apa pun yang dilihat pengguna |
| kutipan client di komentar | "semuanya bisa diganti/diedit di Media Center" (31 Jul 2026) adalah catatan tentang apa yang **dikatakan** waktu itu. Menulis ulang kutipan berarti memalsukannya |

### 2. Ganti jenis/shift/tanggal tidak lagi menghapus Submitter

Client: *"kalau di register routine itu kalau pilih jenis routine dan shift itu
ga ke refresh, masalahnya saya udah isi submitter, terus saya ganti malah
kehapus/refresh"*.

Sebabnya: `rrSet()` mengisi input tersembunyi lalu **men-submit formulir GET**
`#rrBar`. Itu memuat ulang seluruh halaman, dan formulir POST `#rrForm` — yang
memuat kotak Submitter — dibangun ulang dari nol. Input tanggal punya cacat yang
sama lewat `onchange="this.form.submit()"`; ikut diperbaiki, karena memperbaiki
dua dari tiga hanya menyisakan jebakannya di tempat ketiga.

Sekarang halamannya **tidak dimuat ulang**. Yang diambil ulang dari server cuma
bagian yang memang bergantung pada jenis/shift/tanggal, lalu ditukar di tempat:
`#rrBar`, `#rrNotaJadwal`, `#rrTitikArea`, `#rrKirimArea`, plus input tersembunyi
`tanggal`/`shift`/`jenis` di dalam `#rrForm`. Kotak Submitter berada **di luar**
wilayah itu (diperiksa dengan parser HTML: Submitter baris 128, wilayah 152–264).

Tiga hal yang membuatnya tidak menipu — sama seperti `xlSimpanDiTempat`:
isinya **HTML yang baru saja dirender server** (bukan susunan peramban); gagal
apa pun **jatuh kembali ke pengiriman formulir GET**, yaitu perilaku lama; dan
alamat di bilah peramban ikut disamakan sehingga F5 memberi layar yang sama.
Kalau salah satu wilayah tidak ketemu di respons, **tidak ada yang ditukar sama
sekali** — halaman setengah tertukar lebih membingungkan daripada satu muat ulang.

**Yang sengaja tidak dipertahankan:** centang sample point dan parameter.
Pilihan itu diturunkan DARI jadwal shift yang bersangkutan; membawanya ke shift
lain berarti mendaftarkan pengambilan yang tidak dijadwalkan.

Jebakan yang hampir terlewat: penangan `change` chip parameter dipasang lewat
`addEventListener`, jadi **tidak ikut** waktu DOM-nya diganti. Dipisah jadi
`rrPasangChip()` dan dipanggil ulang tiap kali bagiannya ditukar — tanpa itu chip
berhenti menyala/padam sesudah pergantian pertama, dan yang terlihat tidak lagi
sama dengan yang akan terkirim.

### Verifikasi di 8103 (Oracle, data client)

Keduanya diuji ke instance sungguhan, bukan ke laptop:

- nama module: 20 pemeriksaan lolos — termasuk bahwa rute `/media` dan kunci
  slot `mod-media-center` **tidak** ikut berpindah, dan `/media/hr` masih
  diantar, bukan 404.
- Submitter: diisi sungguhan, lalu shift/jenis/tanggal diganti sungguhan.
  Nama/email/phone tetap; halaman terbukti tidak dimuat ulang (penanda di
  `window` bertahan); dan isinya terbukti **benar-benar berganti**
  (22 → 7 sample point waktu jenis diganti, 0 → 24 parameter tercentang waktu
  shift dipilih) — tanpa itu, "Submitter tetap" akan lolos dengan sendirinya
  dan tidak membuktikan apa pun.

### Catatan: folder `uji/` dicabut dari repo

Sesi paralel mencabut folder `uji/` dalam dua commit (`cbb75c0`, lalu `4a5d07f`
yang ikut menghapus berkas uji yang baru dibuat sejam sebelumnya). Yang hilang
dari repo: 43 berkas — 37 skrip regresi, berkas contoh GC, `audit-permintaan.js`
yang memeriksa tiap permintaan client satu per satu, dan `hanya-lokal.js` yaitu
penjaga yang mencegah uji penulis menyentuh data client di 8103.

Semuanya **utuh di riwayat git** (commit `33b68ec`) dan bisa dikembalikan dengan
satu perintah. Belum dikembalikan: itu keputusan struktural yang diambil sesi
lain, dan membatalkannya diam-diam bukan wewenang sesi ini. **Menunggu keputusan
client.** Sementara itu, uji perilaku untuk kedua pekerjaan di atas disimpan di
luar repo dan tetap dijalankan; hasilnya dilampirkan di atas.

---

## Gelombang L — tidak ada lompatan, tidak ada kedipan (27 Agu 2026, commit `0e3cbd9`)

Tujuh permintaan client, semuanya diperiksa ke aplikasi yang berjalan lewat
`uji/cek-tanpa-lompat.js` — posisi gulir benar-benar **diukur**, dan yang
tersimpan **dibaca ulang dari server**, bukan disimpulkan dari layar.

### 1. Pindah tahap melempar halaman ke bawah

Terukur, bukan ditebak: Result Entry melompat **2663 px**, Approval 596 px.

Sebabnya kartu Sample Detail. Server sudah memilihkan satu baris (barisnya
dirender ber-class `sel`), penangan `window load` di `layout.html` membukanya,
dan `scrollIntoView` di akhir `xlShowDetail` menyeret halaman yang baru saja
dibuka ke kartu yang tidak diminta siapa pun.

`scrollIntoView`-nya sendiri **benar** waktu orang MENGKLIK baris di tabel
panjang. Yang salah: perlakuan yang sama diterapkan waktu kartunya terbuka
sendiri. Bedanya bukan "kartu terbuka", melainkan **siapa yang membukanya** —
jadi `xlShowDetail(id, gulir)`: klik mengirim `true`, load mengirim `false`.
Bukan dihapus; menghapusnya mematikan gunanya.

### 2 & 3. "Save instrument kayak ke refresh", begitu juga Save & Send

Jawaban sebelumnya — POST-redirect-GET memang harus memuat ulang — benar sebagai
alasan tapi **tidak menjawab keluhannya**. Yang dialami orang: layar berkedip
putih dan seluruh halaman dibangun ulang untuk mengubah satu dropdown alat.

`xlSimpanDiTempat` (layout.html), dipasang pada form yang diberi
`data-simpan-ditempat="<selector>"`. Ia **tidak mengarang keberhasilan** —
kesalahan yang di proyek ini sudah empat kali terjadi (lihat memory
`fetch-then-mengumumkan-berhasil`):

| Keadaan | Yang dilakukan |
|---|---|
| Respons bukan 2xx | form dikirim **sungguhan**; halaman galat aslinya muncul apa adanya |
| Server mengalihkan ke halaman lain | peramban **benar-benar pindah** — Save & Send ke Validation itu tujuannya, bukan refresh yang tidak perlu |
| Kembali ke halaman yang sama | wilayahnya diganti HTML yang **baru saja dirender server**; sama persis dengan hasil muat ulang, tanpa kedipannya |
| Pesan | diambil dari `#xlFlashData` milik respons — kalimat server, bukan "Berhasil" tempelan peramban |
| Galat apa pun | jatuh kembali ke pengiriman form biasa |

Terpasang di dua tempat: panel alat Preparation (`#prAlatForm`) dan seluruh
Langkah 1–3 Result Entry (`.re-hasil`). Form lain tidak tersentuh — ini bukan
perubahan menyeluruh yang diam-diam mengenai semua form.

### 4. Validation memperlihatkan komposisi GC ke supervisor

Yang dilihat supervisor sebelumnya cuma daftar tegak: empat belas baris bernama
O2, N2, CO2 … masing-masing satu angka. Itu bukan cara komposisi dibaca. Yang
diperiksa orang waktu menyetujui adalah: **jumlahnya 100 atau bukan**, **konsisten
antar-injeksi atau tidak**, dan **injeksi mana yang dipakai**. Tidak satu pun bisa
dilihat dari daftar tegak.

Sekarang senyawa jadi KOLOM, tiap injeksi jadi BARIS, baris rata-rata adalah
hasil yang tersimpan, kolom Total memperlihatkan keutuhannya. **Hanya baca** —
tidak ada satu pun kotak isian; keputusan validasi tetap lewat tombol yang sudah
ada. Memakai penyusun yang **sama** dengan Result Entry (`tambahGrupKomposisi`),
bukan susunan kedua yang bisa berbeda diam-diam — supervisor harus menyetujui
angka yang sama dengan yang dilihat analis.

### 5 & 6. Register Routine: titik tampil tanpa memilih shift

Blok "Pilih shift dulu — Pagi, Sore, atau Malam …" dibuang. Sample point
(termasuk **FEED GAS**) tampil sejak halaman dibuka.

Datanya memang **sudah** dibangun tanpa syarat shift — `perPlant` tidak pernah
bergantung padanya; yang menyembunyikan cuma `th:if` di template.

**Shift tetap tidak ditebak dari jam server.** Keputusan itu sudah ada di
controller dengan alasannya, dan alasannya masih berlaku: sample rutin yang
terdaftar di bawah shift yang salah adalah data yang salah, dan tebakan yang
terlanjur terisi di layar terbaca seperti fakta. Yang diminta client adalah
TITIKNYA muncul, bukan shift-nya diisikan. Pendaftaran ditahan `rrValidasi` dan
oleh pemeriksaan server yang memang sudah ada.

Satu penyesuaian menyusul: chip parameter untuk titik **tanpa jadwal** kini
menyala hanya SESUDAH shift dipilih. 98 chip menyala sejak halaman dibuka
terbaca seperti "ini yang dijadwalkan hari ini" — padahal titik itu justru yang
tidak punya jadwal sama sekali. Titiknya tetap tidak tercentang dan chip yang
menyala tetap dimatikan selama titiknya belum dicentang, jadi tidak ada yang
bisa terkirim diam-diam; yang diperbaiki kesan yang ditimbulkannya.

### 7. Reporting didetailkan

Layar ini dulu berhenti di daftar sample; angka hasilnya baru terlihat dengan
membuka CoA atau mengunduh CSV. Jadi orang yang memutuskan boleh-tidaknya
diterbitkan **tidak bisa melihat apa yang akan ia terbitkan**.

Memilih satu baris kini membuka hasil per parameter: metode, alat, satuan, batas
spesifikasi, nilai, penanda di luar spec, status, **diisi oleh siapa dan kapan**,
**divalidasi oleh siapa dan kapan** — plus komposisi GC melintang di bawahnya.
Master TEST juga dipetakan sekali, bukan `stream().filter()` di dalam loop
bersarang.

### Uji yang ikut dibetulkan — satu di antaranya berbahaya

**`cek-gc` akan MENGHAPUS injeksi.** Ia memakai
`document.querySelectorAll('.gc-chip form')[0].submit()` untuk "mengeluarkan satu
injeksi dari rata-rata". Waktu itu ditulis, chip memang punya form saklar. Sejak
chip diubah jadi kotak centang (e5edcaf), satu-satunya form yang tersisa di dalam
chip adalah **form hapus injeksi**. Di basis data kosong ia cuma melempar
TypeError — itulah sebabnya belum ketahuan; pada sample yang ada isinya ia akan
benar-benar menghapus. Diganti: mengubah centang lalu menyimpan.

Selain itu: `cek-gc` & `cek-impor-rangkap` tidak lagi memaku sample id `66`;
`cek-gc` membaca nilai senyawa dari tabel komposisi (tabel tegak sudah tidak
memuatnya); `cek-register-rutin` & `cek-jenis-rutin` menyebutkan jenis yang
diperiksa alih-alih menumpang "jenis dengan titik terbanyak" yang berpindah
antar basis data; `cek-alur` menerima tabel komposisi sebagai tabel hasil.
`cek-tab-result-entry` **dihapus** — seluruh isinya menguji tab By Parameter dan
Batch Entry yang dihapus atas permintaan client; `audit-permintaan` #4 sudah
menjamin kedua tab itu tidak kembali.

### Hasil verifikasi

| Di mana | Hasil |
|---|---|
| Laptop (H2) | `cek-tanpa-lompat`, `cek-gc`, `cek-komposisi`, `cek-komposisi-langkah2`, `cek-gc-tanpa-muat-ulang`, `cek-alur` — semua lolos; `mvn test` 42 lolos |
| 8103 (Oracle, data client) | seluruh uji baca-saja: **27 lolos, 10 ditahan penjaga, 0 gagal**; ketujuh permintaan diverifikasi ulang di sana |

Satu yang tidak bisa diverifikasi di 8103: panel komposisi Validation, karena
belum ada sample gas yang sampai antrean validasi di sana. Markupnya ikut
ter-deploy dan sudah dibuktikan di laptop terhadap komposisi sungguhan (15
injeksi, Total 100).

### Catatan tentang basis data laptop

Beberapa uji (`cek-jadwal`, `cek-register-rutin` bagian Wet Lab,
`cek-jenis-rutin` bagian ringkasan, `cek-daftar-sample`) **gagal di laptop tapi
lolos di 8103**. Sebabnya bukan cacat: basis data laptop hanya punya **3 sample
point Liquid** dan **nol baris jadwal rutin**, sementara 8103 punya 22 titik dan
jadwal lengkap. Diverifikasi dengan menjalankan uji yang sama terhadap kode
SEBELUM perubahan hari ini — kegagalannya identik, jadi bukan regresi.

`jalankan-lokal.sh` juga dibetulkan (ia tidak menyetel profil `h2`, sehingga
menjalankannya sesuai dokumentasi mencoba Oracle dan gagal) — tapi berkas itu
ada di `.git/info/exclude`, sengaja lokal, jadi perbaikannya tidak ikut ter-commit.

---

## Gelombang K — satu folder saja: `B-LIMS` (27 Agu 2026)

Sampai hari ini source dan runtime tinggal di dua folder berbeda di server:
`blims-live/` (repo git) dan `B-LIMS/` (`WorkingDirectory` service, diakses lewat
symlink `labcore`). Itu **kecelakaan sejarah**, bukan pola Spring Boot — folder runtime
sudah ada sejak era decompile, dan repo dibuat di sebelahnya 29 Juli. Aplikasi lain di
server yang sama (B-iFAMS, mansuite) justru menaruh repo + runtime dalam satu folder,
dan itu yang dianggap sesuai kriteria perusahaan.

Isi `blims-live/` dipindahkan **masuk** ke `B-LIMS/`, lalu `blims-live/` dihapus.

| Sebelum | Sesudah |
|---|---|
| `blims-live/{src,scripts,sql,docs,dokumen,uji,target,pom.xml,README.md,.git,.gitignore}` | pindah ke `B-LIMS/` |
| `B-LIMS/arsip-jar-lama/` | `B-LIMS/backup/` (nama B-iFAMS) |
| `blims-live/sql/` | `B-LIMS/db/` (nama B-iFAMS, lewat `git mv`) |
| `B-LIMS/application.properties.sebelum-*` | pindah ke `B-LIMS/backup/` |

Susunan akhir sejajar dengan `B-iFAMS/` (`app.log backup db pom.xml README.md scripts
src target`), ditambah berkas runtime yang memang **wajib** tinggal di
`WorkingDirectory` dan tidak boleh dipindah: `application.properties`, `config/`,
`uploads/`, `data/`, dan `laboratory-inventory-1.0.0.jar` (path absolut di
`ExecStart` systemd).

### Kenapa tidak ada downtime dan tidak ada yang rusak

- `labcore` **sudah** symlink ke `B-LIMS` sejak 6 Agu, jadi tidak ada symlink yang perlu
  ditukar dan unit systemd tidak perlu disentuh (mengubahnya butuh sudo).
- Yang dipindah cuma berkas *source* yang tidak pernah dibaca aplikasi saat berjalan.
  Jar, konfigurasi, dan data tidak bergerak sedikit pun.
- `scripts/build.sh` dan `scripts/deploy.sh` memakai `cd "$(dirname "$0")/.."`, jadi
  keduanya ikut pindah root tanpa perlu diedit.

Diverifikasi sesudahnya: `git status` bersih kecuali perubahan yang disengaja, `HEAD`
tetap `c011b35`, `mvn compile` dari lokasi baru EXIT=0, 8103 tetap HTTP 200, dan
`target/blims.war` masih sama besar dengan jar yang ter-deploy (88.707.022 byte).

### Jebakan baru yang wajib diingat

**`git clean -xdf` di `B-LIMS` = bencana.** Karena runtime kini berbagi folder dengan
repo, seluruh berkas produksi berstatus *ignored* — dan `git clean -x` justru menghapus
yang ignored: `uploads/` (dokumen QMS client asli), `config/secrets.properties`,
`application.properties`, dan jar yang sedang berjalan. Untuk membersihkan hasil build
pakai `mvn clean` (hanya `target/`). Peringatan ini sudah ditulis di `README.md` repo,
`docs/STRUKTUR.md`, dan `CLAUDE.md`.

### Dokumen yang ikut diperbarui

`README.md` (bagian baru "Folder ini di server" + baris Database dibetulkan dari H2 ke
Oracle XE), `docs/STRUKTUR.md` (peta folder ditulis ulang), `docs/DEPLOY.md`,
`docs/ORACLE.md`, `docs/STANDARISASI.md`, `docs/ROADMAP.md`, `docs/RENCANA-ORACLE.md`
(rujukan `sql/` → `db/`), `config/secrets.properties`, `backup/BACA-INI.md`, serta
`CLAUDE.md` di folder induk dan di `LIMS/`.

`docs/RENCANA-APPROVAL.md` **sengaja tidak** diubah — `sql/Minimal/*.sql` di situ milik
skema MAINTS, bukan folder kita. Begitu juga `sql/02_seed_data.sql` di `db/README.md`
yang milik pustaka `platform`.

### Belum dikerjakan

Perubahan ini belum di-commit — rekan kerja aktif di repo yang sama, jadi `git pull`
dulu. Yang menunggu commit: rename `sql/` → `db/`, `.gitignore`, `README.md`, dan enam
berkas `docs/`. Klon lokal di `LIMS/B-LIMS/` masih memakai nama `sql/`; akan ikut
menyesuaikan begitu commit-nya di-push dan di-pull.

---

## Gelombang J — e5edcaf naik ke 8103 di atas Oracle (27 Agu 2026, commit `a149f3e`)

Sebelas commit yang menumpuk selama kerja di rumah (`b3d0919..e5edcaf`) akhirnya
dipasang ke 8103. Instance-nya **sudah** Oracle sejak 26 Agu — dikonfirmasi dari
log boot, bukan dari niat: `jdbc:oracle:thin:@//localhost:1521/XE`,
`Oracle10gDialect`, `ddl-auto=validate` lolos tanpa satu pun galat skema.

### Yang diperiksa SEBELUM dipasang

`build.sh` berhasil bukan bukti bahwa isinya benar — revert diam-diam pernah
terjadi di antara patch dan build. Jadi WAR-nya dibongkar dan diperiksa lebih
dulu (`/tmp/cek-war.sh`): tombol Sample Trail, kotak `gcv_`, centang chip dan
tabel beserta penyeragamnya, jangkar `panel-alat`, dan yang harus **hilang**
(`re-jejak`, tab By Parameter). Sekaligus dipastikan bawaan di dalam WAR bukan
H2 dan `blims.seed-contoh` tidak menyala di sana.

Dua hal yang membuat pemasangan ini aman terhadap data client:

| Risiko | Kenapa tidak terjadi |
|---|---|
| Kolom/tabel baru di Oracle | `git diff b3d0919..e5edcaf -- src/main/java` tidak menyentuh satu pun entity; `ddl-auto=validate` lolos |
| Sample karangan masuk Oracle | `BlimsContohSeeder` terkunci **dua** lapis: `blims.seed-contoh=true` DAN URL basis data harus `jdbc:h2:`. Log boot 8103 tidak memuat satu pun baris `[blims.seed-contoh]` |

Jar lama diarsipkan ke `B-LIMS/arsip-jar-lama/laboratory-inventory-1.0.0.jar.sebelum-e5edcaf-20260827`
sebelum ditimpa.

### Uji terhadap data client asli: 27 lolos, 10 ditahan penjaga, 0 gagal

Seluruh uji dijalankan ke 8103. Yang ketahuan **bukan** cacat aplikasinya —
aplikasinya bersih — tapi cacat ujinya sendiri, dan dua di antaranya berbahaya.

**Tujuh skrip memanggil jalur TULIS tanpa satu pun pemeriksaan host:**
`cek-gc`, `cek-impor-rangkap`, `cek-jadwal`, `cek-peran`, `cek-tab-result-entry`,
dan dua yang ditulis paling akhir (`cek-gc-tanpa-muat-ulang`,
`cek-komposisi-langkah2`). Satu `BLIMS_BASE` yang tertinggal di shell sudah
cukup untuk menembakkannya ke data client. Dua lagi (`cek-alur`,
`cek-register-rutin`) cuma bergerbang `BLIMS_UJI_DAFTAR`, yang tidak menahan
apa pun kalau BASE-nya kebetulan 8103.

Sekarang satu berkas: **`uji/hanya-lokal.js`**. Sengaja bukan disalin ke tiap
skrip — penjaga yang disalin persis begitu cara gagalnya: yang baru dibuat lupa
ikut dijaga. Pencocokannya ke **awal** URL, bukan "mengandung localhost", supaya
tidak bisa dikelabui alamat seperti `http://10.10.1.187/?x=localhost`.

**Tiga uji terikat data laptop, dan melaporkan GAGAL untuk perilaku yang benar:**

| Uji | Anggapan yang basi | Sekarang |
|---|---|---|
| `cek-alur` | sample id `66` dipaku — nomor dari basis data laptop; di Oracle tidak menunjuk apa pun, Langkah 2 tidak digambar karena tidak ada yang bisa diisi, terbaca seolah hilang | sample diambil dari antrean di layar; tombol ke Validation dicari sebagai "Send to Validation" di Langkah 3, karena tulisan "Lanjutkan ke Validation" sudah pindah jadi kotak centang di dalam grup komposisi |
| `cek-jenis-rutin` | Gas dipatok sebagai contoh jenis kosong — sejak titik sample gas masuk, Gas punya 7 titik, **hasil pekerjaan yang diminta client** | jenis kosong dicari dari angka jumlah di layar; kalau tidak ada yang kosong itu keadaan baik, bukan kegagalan |
| `cek-validation` | menuntut tombol aksi di setiap baris "Menunggu validasi" | mengikuti aturan layarnya: tombol per baris hanya digambar kalau parameternya **lebih dari satu** (untuk parameter tunggal ia cuma menduplikasi tombol panel kanan) |

**`audit-permintaan` dapat keadaan ketiga: `n/a`.** Antrean Submit & Approval
yang kosong bukan tombol yang hilang, dan sample contoh `UJI-GAS-` memang
sengaja tidak disemai ke Oracle. Melaporkan keduanya BELUM itu menakut-nakuti
soal yang tidak rusak; melonggarkannya jadi lulus juga bohong. Ringkasannya juga
berhenti memakai `!h.lulus` (null ikut falsy, jadi yang n/a terseret ke daftar
"YANG BELUM") dan kini keluar 1 kalau ada yang BELUM — audit yang selalu keluar
0 tidak bisa dipakai sebagai penjaga di skrip mana pun.

Hasil akhir: **audit 35 ADA / 0 BELUM / 2 n/a**, `mvn test` **42 lolos**.

### Yang TIDAK dikerjakan, dan kenapa

Sample contoh gas (`UJI-GAS-01`) **tidak** dibuat di 8103. Ia alat bantu mencoba
di laptop, lahir waktu LDAP tidak terjangkau dari rumah sehingga analis tidak
bisa ditetapkan. Di 8103 LDAP tersambung, jadi sample gas sungguhan bisa
didaftarkan lewat layarnya sendiri — dan sample karangan di basis data client
bukan sesuatu yang layak ditambahkan diam-diam. Kalau memang diinginkan di sana,
itu keputusan client, bukan keputusan yang diambil sendiri.

---

## Gelombang I — gas routine, batas antar-analis, dan pencabutan data HR (26 Agu 2026)

### 1. Gas routine: "di register routine itu yang gas saya gabisa isi apa apa"

Client benar, dan sebabnya **bukan layarnya**. Tiga hal menumpuk:

| Sebab | Bukti | Perbaikan |
|---|---|---|
| Tidak ada satu pun titik sample gas | master `SUBSTANCE` di 8103 berisi 22 baris, **semuanya `WL-*`** (Wet Lab) | `BlimsGasSeeder` mentranskrip 7 titik + 14 senyawa dari lembar yang client kirim |
| Titik tanpa jadwal dibuang sebelum digambar | `jadwal.untukSubstance(kode).isEmpty()` → `continue` | jenis yang punya titik tapi **nol** baris jadwal tetap ditampilkan, dengan keterangan |
| Kartunya muncul tanpa satu chip parameter pun | chip dibangun dari BARIS JADWAL, bukan dari daftar parameter titiknya | kalau tidak ada jadwal, parameternya diambil dari kolom parameter master sample point |

Yang **tidak** ditebak, dan sengaja dibiarkan kosong menunggu Lab: Plant / Unit /
Sub Unit tiap titik, batas spesifikasi tiap senyawa, satuan HHV, dan jadwal rutin
gasnya. Titiknya juga **tidak tercentang otomatis** — tidak ada jadwal yang bisa
dipakai menentukannya, dan mencentang berdasarkan tebakan berarti mendaftarkan
sample yang tidak pernah diambil.

> `BlimsGasSeeder` **tidak berjalan sendiri**: hanya kalau `blims.seed-gas=true`
> disetel di `application.properties` di luar jar — pola yang sama dengan
> `BlimsMasterCleanup`. Baris yang kodenya sudah ada tidak ditimpa, jadi
> menjalankannya dua kali aman. Hapus propertinya sesudah log menunjukkan selesai.

Diuji `uji/cek-gas-rutin.js` — 7 titik, 98 chip parameter di layar Register.

### 2. "Analyst di result entry bisa kembalikan sample ke preparation, padahal bukan samplenya"

Penjaga antar-analis dipasang di Gelombang H, tapi hanya di jalur yang **mengisi
hasil**. Aturannya "tidak boleh mengubah pekerjaan analis lain", bukan "tidak
boleh mengisi hasil analis lain". Client menemukan satu yang bocor.

Yang dilakukan: **seluruh `@PostMapping` disisir**, bukan ditambal satu. Sembilan
jalur lain ternyata terbuka dengan cara yang sama. Sekarang **17 jalur** dijaga,
dan `uji/cek-peran.js` langkah [0] membaca SUMBERNYA — jadi endpoint baru yang
lupa dijaga ketahuan tanpa harus ada yang menemukannya di layar lebih dulu.

### 3. Layar kerja = pekerjaan sendiri; List Sample = seluruh lab

Client: *"kalau mereka udah di alocation itu, mereka cuma bisa melihat sample yang
di alocate ke mereka aja, dan dibuatkan tempat baru di samping scan samples itu
dibuatkan List sample."*

Ini **menajamkan** aturan Gelombang H, bukan membatalkannya. Dulu semua orang
melihat semua sample di layar kerja tapi hanya boleh mengubah miliknya — akibatnya
antrean Preparation seorang analis berisi belasan sample yang bukan bagiannya.

- **Preparation** dan **Result Entry** (ketiga tabnya) kini memuat sample milik
  sendiri, plus yang analisnya **belum ditetapkan** — kalau yang terakhir ikut
  disembunyikan, sample tanpa analis tidak muncul di layar siapa pun dan
  menggantung selamanya. Syaratnya sengaja sama persis dengan penjaga `tolakUbah()`.
- Kalau ada yang disaring, layarnya **mengatakannya** berikut tautan ke List Sample.
  Daftar yang diam-diam lebih pendek membuat orang mengira sample-nya hilang.
- **List Sample** (`/laboratory/samples`, ada di menu Laboratory dan sebagai tab di
  samping Scan Samples) memuat SELURUH sample per tahap, dengan penyaring
  Routine / Non-Routine dan tombol *Work on* yang mengikuti jawaban penjaga yang
  sama — jadi tidak ada tombol yang tampil lalu berujung "bukan sample Anda".

Satu halaman bersama, bukan satu salinan per tahap: isinya sama persis, yang
berbeda cuma tahap mana yang sedang dilihat.

### 4. Routine vs Non-Routine terbaca sekilas

Bukan kolom baru: dibaca dari nomor RLS-nya, yang jatahnya memang sudah dipisah
sejak awal (1..5000 non-rutin, 5001 ke atas rutin). Menambah kolom untuk sesuatu
yang sudah tersimpan berarti dua sumber kebenaran yang bisa berselisih.
Lencananya satu fragment bersama, dipakai di tujuh layar.

### 5. Allocation: satu analis untuk banyak sample sekaligus

Satu putaran rutin menghasilkan belasan sample yang analisnya satu orang.
Sekarang: centang barisnya, pilih namanya sekali. Cara lama (klik satu baris lalu
tetapkan) tetap bekerja persis seperti sebelumnya.

### 6. Preparation: tiga tombol dibuang

| Tombol | Kenapa |
|---|---|
| **Edit Sample Code** | client: *"sample code gabisa di edit"* |
| **Tests** | cuma menautkan ke Maintenance, bukan aksi Preparation |
| **Un-Receive** | **mengerjakan hal yang sama persis** dengan *Return to Reception* (`Received` → `Approved by Superior`); yang kedua lebih lengkap — alasan wajib, tercatat di jejak sample, dan menolak kalau parameternya sudah masuk antrean Validation |

Ikut ketemu waktu memeriksa: `xlChangeSubstance()` membaca `children[3]` untuk
substance yang sebenarnya ada di kolom ke-5, jadi pilihan yang tersorot **selalu
meleset satu kolom**. Sekarang dibaca dari `data-sub`.

### 7. Data Oracle HR DICABUT SELURUHNYA

Client: *"saya ingin anda menghapus yang data HR, itu ga resmi, jangan sampai
muncul di BLIMS."*

Sebelumnya view `HR_USER.PS_EMPL_ACTV_SIMPLE_V` (577 karyawan) jadi sumber utama
di lima tempat. Yang dilakukan:

| Tempat | Sesudah |
|---|---|
| Pemilih Submitter & Analis | **akun B-LIMS sendiri** (`app_user`, hanya yang aktif) + LDAP |
| Halaman Data Karyawan (HR) | dihapus; `/media/hr` mengantar ke Media Center dengan keterangan, bukan 404 putih |
| MPS Manpower — "Ambil dari HR" | dibuang; personel didaftarkan lewat *Tambah Personel* |
| Library — Personel & statistik | angka karyawan HR dibuang |
| Rantai atasan untuk surel approval | `BlimsApprovalMailService` tidak lagi menelusuri `POS_REPORT_TO` |

`BlimsHrService`, `BlimsHrController`, dan `access-hr.html` **dihapus dari repo**.

**Yang ikut hilang, dan ini disengaja:** penetapan atasan penyetuju otomatis.
`POS_REPORT_TO` satu-satunya tempat hubungan atasan-bawahan tercatat. Yang TIDAK
dilakukan sebagai gantinya: menebak atasan dari peran, atau menulis nama siapa pun
di kode — keduanya menghasilkan permintaan persetujuan yang dikirim ke orang yang
salah, dan itu lebih buruk daripada tidak ada surel sama sekali. Alur
persetujuannya sendiri **tetap jalan**: `bolehSetujuSample()` sudah punya cabang
"tanpa atasan" sejak awal, dan haknya turun ke peran (ADMIN/MANAGER/SUPERVISOR).

**Yang TIDAK dihapus:** baris `MPS_PERSON` hasil sinkron sebelumnya. Sebagiannya
mungkin sudah disunting lab (shift/crew, work time, company), dan penghapusan
borongan data personel bukan keputusan yang boleh diambil aplikasi. Kalau memang
harus bersih, hapus barisnya satu per satu di layar Manpower.

### 8. Teks penjelasan dipangkas, label disamakan jadi Inggris

Client: *"terlalu banyak teks penjelasan yang ga penting"* dan *"kenapa beberapa
menu jadi bahasa indonesia? kayak per parameter atau beberapa sample sekaligus"*.

Keduanya benar. Judul, tab, dan kolom aplikasi ini bahasa Inggris sejak awal
("Sample Preparation", "By Sample", "Substance"), lalu layar yang ditambahkan
belakangan memakai bahasa Indonesia — hasilnya satu baris tab berbunyi
*"By Sample | Per Parameter | Isi Satu Putaran"*.

- Tab: **By Parameter**, **Batch Entry**, **List Sample**.
- Tombol: Save · Save & Send to Validation · Return to Preparation / Reception ·
  Reject Sample · Assign & Receive · Approve · Export Results (CSV) · Cancel.
- Paragraf panjang jadi satu kalimat; penjelasannya pindah ke `title` kolomnya.
  Yang dihapus tidak hilang — ia muncul kalau memang ditanyakan.

Kalimat penjelasan dan komentar kode **tetap** bahasa Indonesia: itu tidak
dikeluhkan, dan menerjemahkannya cuma menambah risiko tanpa menambah kejelasan.

### 9. H2 berhenti jadi basis data; Oracle XE jadi bawaannya

Client: *"kok ini databasenya belum ke oracle, saya ingin semuanya migrasi ke
oracle XE"* dan *"intinya ganti H2, kita gapake lagi itu"*.

Yang perlu diluruskan lebih dulu: **8103 sudah berjalan di Oracle XE sejak 24 Agu
2026**. Yang masih H2 adalah **konfigurasi bawaan di dalam jar** —
`application.properties` menunjuk `jdbc:h2:file:./data/laboratory_db`, dan Oracle
cuma menang karena produksi menyetel `spring.profiles.active=oracle` dari luar jar.

Jadi keluhannya tepat sasaran, dan lebih dari sekadar tampilan berkas:
`java -jar blims.war` tanpa profil **berhasil boot — di atas basis data yang
salah, diam-diam, tanpa satu pun peringatan.**

| Sesudah | |
|---|---|
| `application.properties` | Oracle XE bawaan, batas kolam koneksi, `ddl-auto=validate` |
| `application-oracle.properties` | dikosongkan, keterangannya ditinggal (produksi masih boleh menyetel profilnya, tidak mengubah apa pun) |
| `pom.xml` | driver H2 turun ke `<scope>test</scope>` — **0 entri h2 di `blims.war`**, `ojdbc8` ada |
| konsol H2 | dimatikan |
| `migrateXlimsToBlimsTables()` | berhenti dengan kalimat untuk URL non-H2, bukan lewat `ClassNotFoundException` yang terbaca seperti kerusakan |

**Buktinya di log 8103 sesudah baris profil ikut dicabut dari produksi:**

```
No active profile set, falling back to 1 default profile: "default"
HHH000400: Using dialect: org.hibernate.dialect.Oracle10gDialect
Started LaboratoryInventoryApplication in 10.646 seconds
```

**Kerja di laptop jadi butuh schema Oracle sendiri.** Profil `dev` sengaja tidak
menyebut datasource sama sekali: mengarahkannya ke H2 berarti kembali ke keadaan
yang baru saja dibereskan, dan mengarahkannya ke schema `blims` berarti setiap
percobaan menulis ke **data client sungguhan**. Berikan lewat `BLIMS_ORA_URL` /
`BLIMS_ORA_USER` / `BLIMS_ORA_PW`. User `blims` cuma punya CONNECT + RESOURCE
sehingga **tidak bisa membuat user baru** — schema dev harus dibuat lewat
`sqlplus -S "/ as sysdba"`. Selama itu belum ada, verifikasi dilakukan dengan uji
**read-only** ke 8103.

Satu-satunya H2 yang tersisa: basis data di memori untuk `mvn test`.
`application-test.properties` kini **wajib** menyebut `H2Dialect` sendiri — tanpa
itu Hibernate memakai Oracle10gDialect warisan `application.properties`, DDL
Oracle dijalankan di atas H2, seluruh tabel gagal dibuat, dan konteks ujinya tidak
pernah hidup. Ketahuan langsung waktu uji dijalankan, bukan nanti.

### 10. Mencoba B-LIMS di laptop (tanpa Oracle)

```
git pull
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

Buka `http://localhost:8090/blims/` — **admin / admin123**.

- Basis datanya `./data-lokal/blims_lokal.mv.db`, berkas BARU dan **terpisah**
  dari `data/laboratory_db.mv.db` (salinan beku data client sebelum pindah
  Oracle). Jangan pernah mengarahkan profil ini ke berkas itu.
- Waktu pertama dijalankan, `BlimsContohSeeder` mengisi **delapan sample
  contoh** — satu di tiap tahap alur, separuh rutin separuh non-rutin — supaya
  layarnya ada isinya dan penyaring Routine/Non-Routine punya sesuatu untuk
  disaring. Semuanya berawalan `UJI-` dan boleh dihapus.
- Seeder itu punya **dua kunci**: properti `blims.seed-contoh=true` DAN basis
  datanya harus benar-benar H2. Kalau propertinya terbawa ke tempat yang basis
  datanya Oracle, ia menolak dengan kalimat dan tidak menulis apa pun.

**Ini tidak membatalkan pemindahan ke Oracle.** Yang menjaga produksi bukan
ketiadaan driver H2, melainkan BAWAANNYA: Oracle adalah default sejak `9fc52e7`,
dan H2 hanya menyala kalau profil `h2` diketik dengan sengaja. Sebelum 26 Agu
justru kebalikannya — H2 bawaan, Oracle harus diminta — dan itulah yang membuat
`java -jar blims.war` tanpa profil berhasil boot di atas basis data yang salah
tanpa satu pun peringatan.

### Verifikasi

`uji/cek-gas-rutin.js` (baru) dan `uji/cek-daftar-sample.js` (baru) — keduanya
LOLOS penuh. Seluruh uji lama ikut dijalankan ulang: `cek-peran`, `cek-alur-cepat`,
`cek-tab-result-entry`, `cek-komposisi`, `cek-alur-kerja`, `cek-responsif`,
`cek-bukti-versi`, `cek-tolak-sample`, `cek-ekspor-laporan`, `cek-gc-berkas` —
semuanya LOLOS. Unit test: 31 jalan, 0 gagal.

> Dua uji lama sempat gagal karena **ujinya sendiri** yang ketinggalan, bukan
> aplikasinya. `cek-tolak-sample` membaca kode sample dari `<td>` pertama; sejak
> Allocation punya kotak centang, kolom pertama itu kotak centang dan teksnya
> kosong — kode kosong lalu cocok dengan baris mana pun, sehingga ujinya menuduh
> sample "masih di daftar" padahal penolakannya berhasil. Sekarang dibaca dari
> `data-code`. Ikut ketemu juga: `cek-peran.js` punya dua string literal yang
> terpotong baris baru sungguhan, jadi berkasnya tidak bisa di-parse sama sekali.

---

## Gelombang H — sekumpulan keluhan alur kerja — SELESAI dan **SUDAH LIVE di 8103** (26 Agu 2026, commit `87aa2f1`)

Client mengirim satu pesan panjang berisi lebih dari lima belas hal sekaligus.
Semuanya dikerjakan; yang di bawah ini yang paling penting diketahui penerus.

### Result Entry

| Keluhan | Yang berubah |
|---|---|
| *"tombol result entry di kanan itu dihapus aja, ga guna"* | Dua dari tiga tombolnya memang tidak melakukan apa pun yang baru: **"Results Entry"** menautkan ke halaman yang sedang dibuka, **"Multi Sample Results Entry"** ke tab yang sudah ada di atasnya. Panel dibuang; Edit Sample pindah ke sebelah judul panel hasil. Tabel komposisi dapat 184px lebih lega. |
| *"kok saya harus save dulu nilai sama sebelahnya"* | Seluruh Langkah 2 jadi **satu formulir**, dua tombol: *Simpan saja* dan *Simpan & Lanjutkan ke Validation*. |
| *"input manual emang cuma bisa input nilai sama yang disebelahnya?"* | Satuan, metode uji, dan alat sekarang bisa diisi/diperbaiki langsung di sini. |
| *"terus bukti itu untuk apa?"* | Dijelaskan di layarnya, bukan cuma di tooltip. |
| *"by test itu untuk apa, multi sample itu untuk apa"* | Lihat bagian tabnya di bawah. |

**Kenapa "Save dulu" itu bukan sekadar tombol.** Kotak centang "Lanjut" hanya
muncul untuk parameter berstatus `Entered` — yaitu HANYA sesudah di-Save dan
halaman dimuat ulang. Jadi urutannya wajib: ketik → Save → tunggu muat ulang →
centang → Lanjutkan. Untuk sepuluh parameter itu sepuluh kali muat ulang sebelum
boleh mencentang apa pun.

> **Jebakan yang saya buat sendiri lalu ketemu lewat uji.** Begitu seluruh tabel
> dibungkus satu `<form>`, form unggah bukti per baris jadi form **bersarang**.
> Peramban membuang tag dalamnya, belasan `<input type="file" required>` yang
> tersembunyi di dalam label jadi milik form penyimpan, dan validasi bawaan
> peramban MEMBATALKAN pengiriman **tanpa pesan apa pun** — tombol Simpan ditekan
> dan tidak terjadi apa-apa. Persis yang diperingatkan komentar aslinya.
> Diperbaiki dengan atribut `form=` HTML5.

### Tiga tab Result Entry

| Tab | Dulu | Sekarang |
|---|---|---|
| **By Sample** | satu sample, seluruh parameternya | tidak berubah — ini jalur utama |
| **Per Parameter** (dulu *By Test*) | menampilkan SELURUH parameter belum diisi dari seluruh sample, tanpa penyaring per parameter sama sekali | parameternya dipilih dulu dari daftar chip berikut hitungan sample yang menunggunya |
| **Isi Satu Putaran** (dulu *Multi Sample*) | satu baris per pasangan sample+parameter | **grid silang**: sample jadi baris, parameter jadi kolom |

Grid silang itu bentuk lembar kerja yang client kirimkan sendiri. Yang lama: satu
putaran rutin berisi 12 titik × 7 parameter menghasilkan 84 baris berurutan —
daftar, bukan lembar kerja. Diuji: **18 sample × 21 kolom parameter**.

Sample yang tidak punya parameter tertentu mendapat sel abu-abu **tanpa kotak
isian** — bukan kotak yang bisa diketik lalu diabaikan diam-diam waktu disimpan.

### Uji ulang vs Revisi — bedanya nyata sekarang

Diperiksa: keduanya melakukan hampir **persis hal yang sama**, dan tiga bedanya
semuanya cacat:

1. Modal "Tolak" berbunyi *"Nilai yang sekarang tetap tersimpan di riwayat"*.
   **Itu tidak benar.** `validateTest(reject)` menulis `"REJECTED by <user> at
   <waktu>"` — tanpa nilainya — lalu `setResult(null)`.
2. Sesudah Tolak, status sample **tidak diturunkan**. `refreshSampleStatus` hanya
   menaikkan, jadi sample tetap `Tested`: ia tinggal di antrean Validation sebagai
   "belum divalidasi" padahal seluruh parameternya sudah kosong.
3. Revisi menghapus nilainya juga — padahal alasannya sendiri "salah ketik".

Sesudah ini: **Uji ulang** mengosongkan nilai (dicatat dulu ke riwayat berikut
angkanya) dan menurunkan sample ke Prepared; **Revisi** MEMPERTAHANKAN nilai
supaya analis tinggal membetulkannya. Bedanya ditulis di tombolnya.

### Mundur satu tahap, dan lompatan antar tahap

- Result Entry → Preparation (salah alat/metode), Preparation → Reception (salah
  analis). Alasannya wajib, tercatat di jejak sample, **nilai tidak dihapus**.
  Ditolak kalau parameternya sudah dilanjutkan ke Validation.
- Register → Submit & Approval · Assign Analyst & Receive → Preparation ·
  Prepare → Result Entry · Simpan & Lanjutkan → Validation (hanya kalau memang
  ada yang dilanjutkan — kalau tidak, orang tetap di tempat dan membaca sebabnya).

### Dashboard per peran, dan batas antar analis

Dashboard sebelumnya cuma menampilkan angka SELURUH lab. Berguna untuk manajer,
tidak menjawab pertanyaan pertama seorang analis: *"hari ini bagian saya apa, dan
sudah sampai mana?"* Analis kini melihat sample yang ditugaskan kepadanya;
supervisor ke atas melihat seluruhnya plus beban per analis. Kemajuannya dihitung
dari **parameternya**, bukan dari status sample.

Analis **boleh melihat** pekerjaan analis lain — menyembunyikannya membuat
serah-terima antar shift jadi menebak — tapi tidak boleh **mengubahnya**. Dijaga
di SISI SERVER pada lima jalur: simpan hasil, simpan grid/per-parameter, unggah
bukti, simpan alat & metode, dan Prepare. Supervisor ke atas selalu boleh: tanpa
itu sample bisa terkunci permanen pada seseorang yang sedang cuti.

> Nama analis dicocokkan dengan **nama lengkap akun**, bukan username: pemilih
> analis menyimpan nama dari HR/LDAP sementara principal berisi username login.
> Membandingkan keduanya langsung akan menolak semua orang.

### Dua bug "mengumumkan berhasil padahal belum tentu"

Pola yang sama sudah dua kali ketemu sebelumnya (`xlStatusAction`, tombol
*Setujui & Lepas Hasil*). Kali ini dua lagi:

1. **`xlAnSubmit()`** di pemilih analis: `fetch().then()` lalu mengumumkan
   berhasil untuk respons **apa pun** — termasuk 403 dan 500 — menulis nama
   analis ke barisnya sendiri dari sisi browser, dan menutup modalnya. Cabang
   `.catch()` cuma kena kalau jaringannya putus. Efek sampingnya: karena tidak
   pernah berpindah halaman, lompatan otomatis ke Preparation tidak akan pernah
   terjadi.
2. **Tombol Reject di Submit & Approval** memakai `prompt()` — dialog bawaan
   peramban yang membekukan halaman, tidak bisa diberi keterangan, dan tidak bisa
   diuji otomatis. Prompt yang dikosongkan lalu ditekan OK tetap terkirim sebagai
   penolakan tanpa alasan.

### Reporting & Invoicing

Reporting dapat ringkasan angka (dihitung dari daftar yang **sedang tampil**,
bukan dari seluruh basis data), kolom **di luar spec** per sample, dan **enam
tombol dibuang**: "Batch Report" memanggil fungsi yang sama persis dengan tombol
di atasnya, lima sisanya ber-class `disabled` sejak awal tanpa penangan apa pun.

**Invoicing dibuang.** Isinya lima daftar harga bawaan produk aslinya — *"AUS 5%
general discount"*, *"UK Best Rates"*, mata uang AUD dan GBP — yaitu fitur
laboratorium komersial yang MENJUAL jasa uji ke klien luar. Lab PT Badak menguji
sample plant sendiri. **Barisnya tidak dihapus dari basis data**: itu keputusan
client, dan Fase 2 memang menyebut user eksternal.

### Lain-lain

- **Sample Detail** dilengkapi dan dikelompokkan (Identitas / Asal & Prioritas /
  Orang / Perjalanan / Parameter). Metode & alat per parameter ikut, hasil di luar
  spesifikasi ditandai merah, warna kepalanya mengikuti tema aplikasi.
- **Pemilih analis** disamakan bentuknya dengan pemilih submitter di Register,
  berikut penanda sumber HR/LDAP.
- **Ikon progres sample** diganti. Yang lama `timeline` — garis zig-zag naik-turun,
  yaitu gambar GRAFIK TREN. Sample tidak naik-turun; ia berjalan lurus melewati
  tahap berurutan. Digambar ulang sebagai rel mendatar dengan tiga perhentian.
- **`th:onclick` menolak ekspresi String** ("Only variable expressions returning
  numbers or booleans are allowed in this context") dan penolakannya membuat
  SELURUH halaman Submit & Approval gagal render — bukan cuma barisnya.
- **Parameter kembar** pada satu sample sekarang ditolak `add-test`.

### Verifikasi

Empat skrip uji baru: `cek-alur-cepat`, `cek-peran`, `cek-tab-result-entry`, dan
`cek-komposisi` dari gelombang sebelumnya ikut disegarkan. Yang penting:
`cek-peran` bagian [3] menguji **penolakan dari sisi server** dengan memanggil
endpoint langsung, bukan dengan memeriksa ada-tidaknya tombol — tombol bisa
disembunyikan dan endpoint-nya tetap terbuka.

---

## Gelombang G — semua yang tidak menunggu siapa pun — SELESAI dan **SUDAH LIVE di 8103** (26 Agu 2026, commit `a28d95c`)

Client: *"Tolong anda kerjakan semua yang bisa dikerjakan."*

Delapan kebutuhan yang selama ini terbuka **tapi tidak terhalang siapa pun**,
dikerjakan sekaligus. Yang tersisa sesudah ini hanya paket QMS personel (R-56…R-65)
dan hal-hal yang memang menunggu data atau keputusan client — daftarnya di Bagian 9
peta kerja.

| Kebutuhan | Yang berubah |
|---|---|
| **R-27** | Tiap unggahan bukti jadi versi tersendiri; yang lama tetap bisa diunduh |
| **R-25/R-26** | Lab boleh menolak sample di dua status, alasannya wajib di layar dan di server |
| **R-03** | Kode sample jadi `WL-P49-FI-2026-0001` — substance, tahun, urut per substance |
| **R-45** | Reporting bisa disaring Plant/Unit/Sub Unit dan diekspor CSV per parameter |
| **R-21** | Dropdown alat menarik dari register alat Maintenance (`MNT_ASSET`) |
| **R-74/R-69/R-71** | Tab "Workflow Registration" jadi petunjuk alur delapan tahap |
| **R-66** | `.xl-formgrid` tidak lagi memaksa 360px di layar 390px |
| **R-51** | Berkas CSV GC tersimpan dan tampil seluruh baris/kolomnya |

### Yang paling penting dari gelombang ini

**Bukti hasil uji tidak lagi bisa hilang.** `BlimsSampleTest` cuma punya satu pasang
kolom lampiran, jadi unggahan kedua menimpa penunjuk ke yang pertama. Berkas fisiknya
memang tidak pernah saling menimpa — nama simpannya diberi cap waktu — tapi tanpa
penunjuknya tidak ada yang bisa menemukannya lagi, dan untuk bukti hasil uji itu sama
saja dengan hilang. Sekarang tiap unggahan tercatat sebagai versi lengkap dengan siapa
dan kapan, dan lampiran yang sudah ada sebelum fitur ini dinaikkan jadi v1 pada
unggahan berikutnya.

**Lencana status hijau untuk sample yang ditolak.** Fragmen `stageBadge` memakai rantai
ternary sembilan tingkat yang cabang terakhirnya `g-done` — hijau pekat, artinya
selesai. Status apa pun yang tidak dikenal tampil hijau. Begitu `Rejected by Lab` ada,
sample yang ditolak akan terlihat persis seperti sample yang beres. Diganti pencarian
tabel. Empat sel status di Fast Track juga masih memakai `class="xl-badge"` yang tidak
pernah didefinisikan di CSS mana pun; dipindah ke fragmen yang sama.

**Ekspor CSV yang menggeser kolom.** Ekspor daftar sample di Fast Track merangkai nilai
dengan `String.join(",")` apa adanya. Satu koma di dalam Lot Number menggeser SELURUH
kolom di kanannya, dan berkasnya tetap terbuka di Excel — cuma isinya salah. Dijaga
sekarang oleh `BlimsEksporCsvTest`, 8 pemeriksaan.

### Koreksi client: "GC itu instrument, bukan parameter"

`BlimsDataInitializer` menyemai `test("GC", ...)` **dan** `substance("GC", ...)`,
dua-duanya data demo produk aslinya. Sebagai parameter, GC bisa dicentang untuk sebuah
sample dan menghasilkan baris hasil uji yang tidak pernah bisa diisi angka apa pun.
Pada tiga sample di 8103 itu memang terjadi — 2608-0002, 2608-0003, 2608-0006 — dua di
antaranya bahkan sempat ditetapkan alat **"Balance #2"**, yaitu timbangan.

Kedua baris semai dibuang supaya tidak lahir lagi di basis data baru. Baris `TEST:GC`
yang sudah ada di 8103 **dinonaktifkan**, bukan dihapus: tiga hasil uji masih menunjuk
kode itu, dan menghapus masternya membuat baris-baris itu menunjuk parameter yang tidak
ada. Dilakukan lewat layar admin aplikasinya sendiri
(`/laboratory/access/parameter/23/toggle`), bukan UPDATE SQL langsung.

Sebelas parameter gas `G-*` — Methane, Ethane, Propane, CO2, HHV, i-C4, i-C5, N2,
n-C4, n-C5, O2 — **tidak tersentuh dan tetap Active**. Itulah parameter yang sebenarnya
diukur GC.

> **Masih menggantung, perlu keputusan client:** tiga sample tadi bersubstance `GC`,
> padahal tidak ada baris `SUBSTANCE:GC` — ikut terhapus waktu master Substance
> dibangun ulang dari gambar di Gelombang B. Jadi ketiganya menunjuk substance yang
> tidak ada. Tidak diapa-apakan: menebak seharusnya substance apa berarti mengarang
> data client.

### Berkas CSV GC ikut tersimpan (permintaan client 26 Agu)

`BlimsGcReader` sudah lama mengurai seluruh baris berkas ke `Run.mentah`, komentarnya
bahkan berbunyi *"untuk ditampilkan sebagai bukti"* — tapi `simpanInjeksiGc` tidak
pernah menyimpannya, jadi begitu permintaan HTTP-nya selesai bukti mentahnya hilang dan
yang tersisa cuma angka hasil uraiannya.

Sekarang **berkasnya** yang disimpan, bukan hasil uraiannya: bukti hasil uji harus bisa
dibaca ulang apa adanya, termasuk baris yang parser hari ini belum mengerti. Tiap chip
injeksi punya tautan ke layar yang menampilkan seluruh baris dan seluruh kolom seperti
di CSV-nya (Compound, RT, Peak Area, RF, Amount, Norm. Amount %, HHV), dengan baris
kepala ditandai, plus unduhan berkas asli. Disalin dengan
`Files.copy(getInputStream())` dan **bukan** `transferTo()`: `transferTo` boleh
memindahkan berkas sementaranya, dan sesudah itu berkas yang sama tidak bisa dibaca
lagi di permintaan yang sama.

### Verifikasi

Enam skrip uji baru: `cek-bukti-versi`, `cek-tolak-sample`, `cek-ekspor-laporan`,
`cek-alur-kerja`, `cek-responsif`, `cek-gc-berkas`. Semuanya menekan tombolnya
sungguhan dan memeriksa datanya benar-benar berubah, bukan cuma memeriksa elemennya
ada. `cek-gc-berkas` membandingkan **sel demi sel** dengan berkas di disk dan
memastikan unduhannya sama byte demi byte.

`cek-responsif` menguji 17 halaman × 3 lebar (390/768/1024) dan menandai elemen mana
yang menyebabkan halaman meluber, bukan cuma bilang meluber.

> **Satu kecerobohan saya:** `cek-metode-alat` sempat saya jalankan terhadap 8103,
> padahal ia MENULIS pemetaan metode. Ia berhenti sebelum menulis apa pun (parameter
> yang dipilihnya kebetulan `GC`, yang barusan dinonaktifkan) dan `PARAM_METODE`
> maupun `PARAM_ALAT` di 8103 diperiksa: tetap **0 baris**. Uji itu sekarang berhenti
> sendiri kalau `BLIMS_BASE` menunjuk ke luar localhost.

---

## Tombol "Setujui & Lepas Hasil" memang tidak pernah bekerja — SELESAI dan **SUDAH LIVE di 8103** (24 Agu 2026, commit `61a925a`)

Client: *"Kok saya belum bisa approval? setujui & lepas hasil?"* — dan ia benar.

Bukan soal peran, bukan soal roster. **Tombolnya tidak pernah mengirim apa pun.** Log
8103 menunjukkan **nol** permintaan `approval/approve` selama dua hari penuh.

### Sebabnya: jebakan DOM

Form-nya berisi `<input type="hidden" name="action" value="Accept">`, dan di HTML sebuah
kontrol bernama `action` **menutupi properti bawaan `form.action`**. Jadi:

```js
var url = document.getElementById('xlApprForm').action;   // ELEMEN input, bukan string
var id  = url.split('/').pop();                           // -> "url.split is not a function"
```

Handler-nya mati di baris kedua: `fetch` tidak pernah dipanggil, tidak ada request yang
dikirim, tidak ada apa pun yang terjadi. **Tombolnya kelihatan hidup dan sebenarnya
mati.**

Tidak terlihat dari membaca kode, dan **tidak** tertangkap `cek-jserror`: galatnya baru
muncul waktu tombolnya DITEKAN, bukan waktu halamannya dimuat. Yang menemukannya adalah
menekan tombolnya sungguhan di instance lokal sambil merekam request.

### Perbaikan

Jalur JS itu dibuang seluruhnya. Tombolnya sekarang **submit sungguhan di dalam form-nya
sendiri**, jadi tidak ada nama yang perlu dibaca dari DOM sama sekali — plus konfirmasi
sebelum hasil dilepas, karena pelepasan hasil tidak bisa dibatalkan dari layar itu.

### Sekalian: `xlStatusAction()` dibuang sampai habis

Ia melakukan `fetch` POST lalu — di dalam `.then()`, yang berjalan untuk respons **apa
pun** termasuk 403 dan 500 — mengumumkan berhasil dan menghapus baris sample dari layar.
Cabang `.catch()` hanya kena kalau jaringannya putus, bukan kalau server menolak.

Pemakai terakhirnya (tombol **Prepare / Un-Receive** di Preparation) ikut diubah jadi
submit form biasa; formulir kosong `<form id="xlPostForm" method="post">` memang sudah ada
di halaman itu, jelas dulu dipakai begini sebelum diganti fetch. Sesudah ini ketiga
pemakainya (Validation, Approval, Preparation) memakai submit sungguhan.

Di `preparation.html` action dipasang lewat `setAttribute('action', ...)`, bukan
`f.action = ...`, supaya jebakan yang sama tidak bisa kembali lewat pintu itu.

### Verifikasi

`uji/cek-approval-lepas.js` baru: bentuk tombolnya, **penyisir seluruh templat** untuk
memastikan tidak ada lagi yang MEMBACA `.action` dari form ber-`<input name="action">`,
dan penekanan sungguhan ujung-ke-ujung (hanya di instance lokal — ia mengubah data).

Dibuktikan sebelum dan sesudah: sebelum, klik = `url.split is not a function` dan nol
request; sesudah, `POST … 302` dan sample 2607-0038 pindah ke **Disetujui manager**.
Tombol Prepare juga diuji sungguhan: `POST … 302`, "Sample prepared".

---

## Tata letak seluruh alur sample dirapikan — SELESAI dan **SUDAH LIVE di 8103** (24 Agu 2026, commit `a11c294`)

Client: *"saya ingin anda kayak merapikan kembali semua layout yang berantakan dan kurang
cocok disemua section dari register sample sampai reportingnya"*.

Dikerjakan dengan **penyisir**, bukan dengan menebak. `uji/cek-tata-letak-semua.js`
menyisir sembilan halaman alur sample pada tiga lebar layar (1600 / 1280 / 1024) dan
memeriksa enam hal per halaman:

1. blok tata letak yang tumpang-tindih (elemen menempel dikecualikan — melintas di atas
   isi yang digulir memang gunanya),
2. guliran samping seluruh halaman (tabel lebar boleh digulir, tapi di dalam
   `.xl-tablewrap`-nya sendiri),
3. jumlah kolom `thead` vs `tbody`,
4. isian yang tergencet (< 40px) atau melimpah keluar induknya,
5. kepala tabel yang terpotong,
6. kontrol mati.

Ia menemukan tiga hal. Ketiganya nyata.

### 1. Sembilan kontrol filter yang tidak menyaring apa pun

`<select>` tanpa atribut `name` sama sekali di lima halaman — Reception, Preparation,
Result Entry, Approval, Reporting: **Sample Source, Source, Site, Submitter, Batch
(Completed Only)**. Tanpa `name` ia tidak pernah ikut terkirim waktu Apply Filters
ditekan. **Site** bahkan terpilih bawaan **"Lakeville"** — nama dari data demo produk
aslinya, bukan lokasi PT Badak mana pun.

Panel filter yang setengah isinya janji palsu membuat orang berhenti memercayai yang
setengahnya lagi. Dibuang. Kalau Source atau Submitter memang mau dipakai menyaring,
keduanya menunjuk kolom yang benar-benar ada di `BlimsSample` (`source`,
`submitterCode`) dan yang perlu ditambah hanya parameter di `findSamples`.

### 2. Formulir Register tergencet di 1024px

`.xl-formgrid` dua kolom **tetap**. Pada lebar jendela 1024px satu kolom hanya menyisakan
sekitar 170px untuk kotak input sesudah label 150px: "Amount of Sample" dan textarea
Description menyusut ke **23px**, sementara Container Type dan Taken by **melimpah 61px**
keluar kotaknya. Itu di ATAS kedua breakpoint responsif yang ada (900px dan 820px), jadi
tidak ada aturan yang menolongnya.

Sekarang `repeat(auto-fit, minmax(360px, 1fr))` — dua kolom selama masing-masing masih
dapat 360px, satu kolom kalau tidak. Tidak ada breakpoint baru yang harus dijaga selaras
dengan lebar label.

### 3. Kolom "Bukti" yang isinya tidak muat

Di dalam kolom selebar 86px ada tautan lampiran, teks "riwayat nilai tersimpan", satu
`<input type=file>` selebar 110px, **dan** tombol berlabel **"Up"**. Isinya melimpah
keluar kolom dan terlihat terpotong; "Up" sendiri bukan kata yang bisa dibaca siapa pun.

Sekarang ikon: unduh lampiran, riwayat nilai (isinya di tooltip), lampirkan berkas.
**Memilih berkas langsung mengunggah** — tombol kedua sesudah memilih berkas cuma
menambah satu langkah yang gampang terlupa, dan hasilnya keluhan "sudah saya pilih kok
tidak masuk". Pesannya ikut disamakan: "Bukti dilampirkan", bukan "Raw data attached".

Satu sisa nama lama ikut: pilihan pertama form Register masih berbunyi
`-- pilih source location --` padahal labelnya sudah "Sample Type" sejak R-10.

### Verifikasi

`cek-tata-letak-semua` **SEMUA LOLOS** di lokal dan di 8103. `uji/cek-bukti.js` baru
menguji bentuk kolomnya **dan** unggahan sungguhan ujung-ke-ujung; nama berkasnya dibuat
unik per jalanan karena lampiran baru MENGGANTI yang lama — jumlahnya tetap satu, jadi
yang membuktikan unggahan kali ini mendarat adalah namanya. Ia menolak jalan terhadap
alamat non-lokal kecuali dipaksa, karena ia benar-benar menulis lampiran ke sample.

Dua aturan penyisir sempat terlalu kasar dan **dipertajam**, bukan dilonggarkan begitu
saja: "select mati" sekarang berarti tanpa `name`, tanpa `id`, **dan** tanpa `onchange`
(penyaring sisi-klien di Register memang tanpa `name` tapi bekerja lewat id + onchange);
dan tabel tanpa `<thead>` dilewati (di Preparation ada satu `table.xl-table` tanpa kepala
yang dipakai semata-mata sebagai kotak pesan, dan ia hanya muncul kalau belum ada sample
yang dipilih — keadaan yang tidak terjadi di lokal tapi terjadi di 8103).

---

## Validation jadi satu layar — SELESAI dan **SUDAH LIVE di 8103** (24 Agu 2026, commit `b276ebb`)

Client: *"pas di validation itu saya ingin seperti kayak ada bisa lihat daftar yang sudah
di validasi dan belum divalidasi, dan yang bisa validasi itu cuma spv, dan kenapa ada by
sample dan by test? keknya ribet deh, kebanyakan"*.

Tab **By Sample** dan **By Test** (plus varian `by-runsheet` yang tidak punya tab tetapi
tetap bisa dicapai lewat URL) menampilkan isi yang sama dengan pengelompokan berbeda, dan
tidak satu pun menjawab pertanyaan yang sebenarnya dibawa supervisor ke layar itu: mana
yang masih menunggu saya, mana yang sudah selesai saya periksa. Daftarnya malah hanya
memuat sample berstatus `Tested`, jadi begitu sebuah sample divalidasi ia **lenyap dari
layar tanpa jejak** — satu-satunya cara memastikan pekerjaan tadi tercatat adalah pindah
menu ke Approval.

Sekarang dua daftar berdampingan, masing-masing dengan angka jumlah dan kolom **Lolos**
`x/y`:

- **Belum divalidasi** — sample berstatus `Tested`. Sample yang parameternya baru lolos
  sebagian tetap di sini; statusnya memang masih `Tested` sampai parameter terakhir lolos
  (`refreshSampleStatus`).
- **Sudah divalidasi** — `Validated`, `Approved`, `Reported`. Sekali lolos ia tidak pernah
  kembali jadi "belum", jadi yang sudah disetujui manajer dan sudah dilaporkan ikut
  tampil, berikut **divalidasi oleh siapa dan kapan**.

Keterangan siapa/kapan diturunkan dari `validatedBy` / `validatedAt` milik
**parameternya**, bukan dari kolom di sample: `BlimsSample` tidak punya kolom itu, dan
menambahkannya berarti satu perubahan skema Oracle untuk data yang sudah tersimpan
lengkap di tingkat parameter.

Kemampuan tab By Test tidak dibuang, hanya pindah ke tempat yang wajar: tombol kecil di
baris parameter yang memang sedang dibaca, dan hanya untuk parameter berstatus `Tested`.
Redirect-nya kembali ke sample yang sama.

Pembatasan peran (hanya Supervisor / Manager / Admin) sudah dipasang di sisi server pada
commit `1d41968`; sekarang peran itu juga **disebut di muka**: akun yang tidak berhak
tidak melihat tombol, ia melihat kalimat yang menyebut siapa yang berhak.

### Dua cacat yang ikut ketemu

- Aksi seluruh-sample dulu memakai `xlStatusAction()`, yang **mengumumkan berhasil pada
  respons apa pun** lalu menghapus barisnya dari layar. Untuk aksi yang baru dijaga peran
  itu justru kebalikan dari yang dibutuhkan: akun yang tidak berhak akan melihat "Sample
  divalidasi", barisnya hilang, dan tidak ada apa pun yang benar-benar terjadi. Sekarang
  form biasa.
- Status parameter tidak lagi dirender lewat fragment `stageBadge`. Fragment itu
  menerjemahkan status **sample**; status parameter yang tidak dikenalinya (`Not Started`)
  jatuh ke cabang terakhir dan tampil **hijau tua seolah selesai**.

URL baris tabel memakai nilai `from`/`to` **mentah**, bukan yang sudah diberi bawaan
setahun-terakhir oleh `addFilters` — kalau tidak, sekadar mengeklik satu baris akan
diam-diam menyempitkan daftarnya dan sample yang lebih tua ikut hilang.

Dua kolom mati di panel filter (Source dan Site, keduanya `select` tanpa `name` sehingga
tidak pernah ikut ke query) dibuang.

### Verifikasi

`uji/cek-validation.js` baru: 20 pemeriksaan, semuanya lolos di lokal **dan** di 8103.
Aksinya juga diuji sungguhan di basis data lokal: loloskan satu parameter → `Lolos` 0/2
jadi 1/2 dan sample **tetap** di daftar belum; validasi seluruh parameter → pindah ke
daftar sudah dengan `admin · 24/08/2026 13:49`; sesudah itu tombolnya hilang dan diganti
penjelasan. `cek-tata-letak` sekarang ikut memeriksa validation.

---

## Register Routine: pemilih jenis + perapihan tata letak — SELESAI dan **SUDAH LIVE di 8103** (24 Agu 2026, commit `d987ec3`)

Client: *"Saya ingin di register routine itu dibuatkan kayak pilihan kan untuk routine itu
sendiri ada gas, ada water, dan gatau ada apalagi, nanti aku tambahin deh"* dan *"untuk
tampilan di register routine itu masih jelek dan banyak tabrakan"*.

Pilihan jenis **bukan daftar tetap di dalam kode**: ia master `SAMPLETYPE` (Liquid,
Powder, Gas, Solid) dicocokkan dengan kolom Sample Type master `SUBSTANCE`. Menambah jenis
baru atau menambah sample point gas tidak perlu satu baris kode pun berubah.

**Keadaan data di 8103 sekarang: seluruh 22 sample point rutin berjenis `Liquid`. Belum
ada satu pun sample point gas.** Tidak ada yang dikarang untuk mengisinya. Jenis yang
jumlahnya 0 tetap ditampilkan dengan angkanya — kalau disembunyikan, Gas seolah tidak ada
di sistem padahal yang belum ada cuma datanya — dan layar kosongnya menyebutkan ke mana
harus pergi: **Maintenance → Substance** (kolom Sample Type diisi `Gas`), lalu
**Maintenance → Test Maintenance → Jadwal Rutin**.

Jenis bawaan adalah yang sample point-nya **terbanyak**, jadi analis Wet Lab tidak perlu
memilih apa pun sebelum bisa bekerja.

Untuk gas, pengelompokan memakai kolom **Plant** master Substance sebagai **Train**
(bentuk PODS: satu formulir per train). Asumsi itu **ditulis di layar kosongnya**, supaya
kalau lab menyimpan train di kolom lain hal itu ketahuan sekarang, bukan sesudah data
masuk.

### Tabrakan yang benar-benar ada, dan sebabnya

- Label **HARI** langsung menempel pada tombol **Pagi**: jarak antar kolom bilah atas 14px
  dan tidak ada lebar minimum per kolom. → 22px + lebar minimum sendiri.
- Kartu sample point **ditarik setinggi kartu tertinggi di barisnya**, jadi titik
  berparameter satu menyisakan lubang sebesar titik berparameter enam. →
  `align-items:start`.
- 22 kartu setinggi penuh — sebagian besar tidak dikerjakan hari itu — harus dilewati
  sebelum sampai ke yang perlu dicentang. → yang tidak terjadwal diringkas satu baris di
  dalam `<details>`, tetap bisa dibuka dan dicentang kalau unitnya ternyata beroperasi
  (R-40).
- Tombol kirim memakai `.xl-actions`, yaitu **kolom aksi 184px `position:sticky`** yang
  dirancang jadi anak `.xl-body` (baris flex tiga kolom). Halaman ini tidak punya
  `.xl-body`, jadi kolom itu jatuh sendirian di ujung halaman dan harus digulir sampai
  habis untuk ditemukan. → bilah menempel di bawah, dengan ringkasan jumlah di sebelah
  tombolnya.
- Mengganti **tanggal** diam-diam menghapus **shift**: tombol shift adalah submit button
  bernama `shift`, dan hanya yang diklik yang terkirim. → shift dan jenis pindah ke input
  tersembunyi.

Diuji tanpa tumpang-tindih pada **1600 / 1280 / 1024 px**, dan isi terakhir halaman tidak
tertutup bilah kirim sesudah digulir habis.

---

## Dua kebocoran yang saling menutupi — SELESAI dan **SUDAH LIVE di 8103** (24 Agu 2026, commit `d987ec3`)

Ketemu karena `cek-gc.js` gagal, bukan karena dicari.

### 1. `raw_data_history` tidak pernah dipangkas

Setiap penimpaan nilai menambah satu baris berisi nilai lama, satuan, pengisi, dan waktu
lengkap ke kolom `VARCHAR(2000)`. Parameter GC — yang dihitung ulang **setiap kali** satu
injeksi ditambah atau dikeluarkan — melewati 2000 dalam hitungan puluhan kali. Sesudah
itu **setiap** penyimpanan hasil untuk parameter itu gagal 500: Result Entry sample
tersebut **mati permanen**.

Kelas kesalahan yang sama seperti kolom `notes` yang diperbaiki pagi itu — waktu itu hanya
`notes` yang diperbaiki. `rapikanCatatan` sekarang menerima batas bita, dan **keempat**
penulisan riwayat melewatinya (`simpanHasil`, `enterResultDual`, `backToAnalyst`,
`validateTest`). Batasnya 1900 dari 2000, sisa 100 bita seperti `notes`.

`BlimsCatatanSampleTest`: 3 uji baru, 11 uji semuanya lolos.

### 2. Halaman 500 platform melempar galatnya sendiri

`error/500.html` di dalam jar platform `layout:decorate` ke `layout/base`, dan layout itu
membaca `${_csrf.token}` **tanpa penjaga null**. B-LIMS mematikan CSRF
(`SecurityConfig: csrf.disable()`), jadi `_csrf` selalu null → `EL1007E`.

Exception **kedua** itulah yang sampai ke browser dan ke puncak log, sehingga sebab
aslinya terkubur: `Value too long for column RAW_DATA_HISTORY` tampil sebagai galat
`_csrf`, dan butuh membaca ratusan baris log ke bawah untuk menemukannya. **404 punya
penyakit yang sama** — alamat salah ketik terlihat seperti aplikasi rusak.

Ditimpa di B-LIMS (`src/main/resources/templates/error/404.html` dan `500.html`; resource
aplikasi didahulukan atas resource di dalam jar), **bukan** diperbaiki di platform: jar
itu dipakai bersama 13 aplikasi lain di server yang sama. 403 sudah ditimpa sejak dulu,
jadi sekarang ketiganya.

Pesan exception sengaja **tidak** ditampilkan (`server.error.include-message` dibiarkan
`never`): ia bisa memuat potongan SQL dan nama kolom. Yang ditampilkan waktu dan alamat
halaman — itu yang dipakai menemukan barisnya di log.

`uji/cek-halaman-galat.js` baru: 404 memberi 404 dan bukan 500, tanpa jejak `_csrf`.

### `cek-gc.js` dibuat bisa dijalankan berulang

Ia menambah dua Running setiap kali dijalankan — **benar sesuai rancangan** — jadi jalanan
kedelapan menemukan 8 Running dan seluruh rata-rata yang dipatok tepat mustahil cocok.
Sekarang ia mengosongkan injeksi lama dulu, tetapi **hanya kalau BASE-nya localhost**; di
server sungguhan ia beralih ke pemeriksaan relatif, karena Running yang ada bisa milik
pekerjaan orang lain.

Sekaligus: setiap POST di skrip itu sekarang **menunggu halaman tujuan**.
`waitForNavigation` bisa selesai sebelum GET sesudah 302 terpasang, dan ujinya lalu
memeriksa `/result-entry/save/<id>` yang memang tidak punya kotak unggah. Dulu lolos
karena kebetulan waktunya pas.

---

## Basis data pindah dari H2 ke Oracle XE — SELESAI dan **SUDAH LIVE di 8103** (24 Agu 2026)

`spring.profiles.active=oracle`, `Oracle10gDialect`, `ddl-auto=validate` lolos,
boot 10,3 detik, nol ERROR. **21.273 baris ke 56 tabel**, 59 foreign key menyala
kembali dengan `ENABLE VALIDATE`, 43 sequence disetel, nol peringatan. Jumlah
baris dicocokkan dari dua sisi (H2 beku vs Oracle) untuk empat tabel utama.

Uji sesudah pindah: `cek-alur`, `cek-jadwal`, `cek-register-rutin` SEMUA LOLOS.

Keterangan lengkap, jalan pulang, dan enam jebakan yang sempat kena ada di
`docs/ORACLE.md`. **Berkas H2 lamanya sengaja tidak dihapus** — itu jalan pulang
satu-satunya.

---

## Kolom `notes` penuh membuat Terapkan impor GC balas 500 — SELESAI dan **SUDAH LIVE di 8103** (24 Agu 2026, commit `12f42d4` + `7522b64`)

**Gejalanya.** Tombol **Terapkan** di impor GC membalas halaman 500 dan hasil ujinya
tidak jadi tersimpan. Tidak muncul di sample mana pun kecuali yang sudah sering dipakai.

**Sebabnya.** `blims_sample.notes` selebar 2000 karakter. Satu baris jejak impor GC
memuat nama berkas keluaran alat yang panjang (~215 karakter), jadi sesudah kira-kira
**sepuluh** impor pada sample yang sama kolomnya penuh, dan `appendSampleNote` yang
menambah tanpa batas membuat `INSERT`-nya gagal:

```
org.h2.jdbc.JdbcSQLDataException: Value too long for column "NOTES CHARACTER VARYING(2000)"
```

**Kenapa sebabnya sempat tersamar.** Yang muncul pertama di log justru
`EL1007E: Property or field 'token' cannot be found on null` — halaman
`templates/error/500.html` sendiri ikut melempar karena memakai `_csrf.token`
padahal CSRF dimatikan. Jadi halaman error yang seharusnya menjelaskan masalah malah
menimpanya. **Ini masih belum diperbaiki** dan layak dikerjakan: selama begitu, setiap
error 500 di aplikasi ini akan menyembunyikan sebab aslinya.

**Perbaikannya, tiga lapis:**

| Berkas | Perubahan |
|---|---|
| `BlimsSample.java` | `@Column(length=2000)` → `8000`, dengan javadoc yang menerangkan cara gagalnya |
| `BlimsService.appendSampleNote` | isi catatan dipangkas dari baris **tertua**, baris terbaru selalu dipertahankan, dan pemangkasannya ditulis terang-terangan di baris pertama (`… (catatan lama dipangkas karena kolomnya penuh)`) — penanda lama dibuang dulu supaya tidak menumpuk |
| `BlimsSkemaMigrasi.java` (BARU) | melebarkan kolom yang sudah ada di basis data |

**Jebakan yang membuat lapis ketiga wajib ada.** `spring.jpa.hibernate.ddl-auto=update`
hanya MENAMBAH tabel dan kolom baru — ia **tidak pernah** mengubah tipe atau lebar
kolom yang sudah ada. Mengganti `@Column(length=...)` saja karena itu tidak berpengaruh
apa-apa; sesudah restart pertama kolomnya masih `VARCHAR(2000)` dan errornya persis
sama. `BlimsSkemaMigrasi` adalah `CommandLineRunner` `@Order(5)` yang memeriksa lebar
kolom lewat metadata JDBC dulu, jadi aman diulang, dan mencatat kegagalan tanpa
menggagalkan boot.

> Catatan: bean `JdbcTemplate` polos di aplikasi ini menunjuk ke **Oracle HR**, bukan
> H2 utama (`HrDataSourceConfig` sudah mendaftarkan `hrJdbcTemplate`, jadi autoconfigure
> Spring Boot tidak membuat yang bawaan). `BlimsSkemaMigrasi` karena itu meminta
> `DataSource` dengan `@Qualifier("dataSource")` secara eksplisit.

**Pengujiannya.** Aturan pemangkasannya dipisah jadi `BlimsService.rapikanCatatan()`
supaya bisa diuji tanpa basis data, lalu `src/test/.../BlimsCatatanSampleTest` menguji
**metode yang sama dengan yang dipanggil aplikasi**, bukan salinannya: 200 impor
berturut-turut tidak pernah melewati batas, penanda muncul tepat sekali, baris terbaru
bertahan walau catatan lama harus dibuang seluruhnya, catatan pendek tidak disentuh.
Lima uji, ikut jalan setiap build. Lalu ujung ke ujung: kolom `notes` sample 66 diisi 7900 karakter lewat H2 Shell, `cek-gc.js`
dijalankan, hasilnya **SEMUA LOLOS** dan isi kolomnya tinggal 480 karakter — penanda
pemangkasan di atas, baris impor terbaru di bawah.

**Sudah di-deploy ke 8103** (24 Agu 2026). Buktinya ada di log service:

```
BlimsSkemaMigrasi : [skema] blims_sample.notes dilebarkan dari 2000 ke 8000 karakter
```

Boot 11,8 detik, `/blims/login` balas 200, nol baris ERROR sesudah boot, dan enam
halaman alur sample balas 200/302. Cadangan sebelum deploy:

- `/home/alfian/xlims-work/tpl-backups/jar-sebelum-notesfix-20260824.jar`
- `/home/alfian/xlims-work/tpl-backups/laboratory_db-sebelum-notesfix-20260824.mv.db`

Rollback = salin balik jar itu lalu `kill -9` PID. Basis datanya **tidak perlu**
dikembalikan: kolom yang lebih lebar tetap bisa dipakai jar lama.

`cek-gc.js` sengaja TIDAK dijalankan di 8103 — skrip itu menulis hasil uji sungguhan.
Bukti pelebarannya diambil dari log, bukan dari menulis data ke instance client.

> **Catatan urutan deploy.** `scripts/deploy.sh` menyalin jar baru DULU baru
> `kill -9`. Di sela itu (sekitar 20 detik) JVM lama tidak bisa lagi memuat kelas
> dari berkas jar yang sudah tertimpa, dan setiap request yang masuk melempar
> `NoClassDefFoundError: ch/qos/logback/classic/spi/ThrowableProxy`. Tidak berbahaya
> (prosesnya memang mau dimatikan) tapi sela itu bisa dihilangkan kalau urutannya
> dibalik. Belum diubah karena `deploy.sh` dipakai bersama rekan kerja.

---

## Dokumen dan skrip uji masuk repo — SELESAI (24 Agu 2026)

Dulu tercecer di folder kerja pribadi laptop (`LIMS/kerja/uicheck/`,
`LIMS/Berkas Update Besar 1 B-LIMS/`). Sekarang:

- `B-LIMS/docs/laporan/` (dulu `dokumen/`) — PEMETAAN, RINGKASAN, STATUS, transkrip meeting, `Parameter.jpeg`
- `B-LIMS/uji/` — 13 skrip `cek-*.js`, `README.md`, `package.json`, dan
  `contoh-gc/` berisi dua CSV keluaran GC sungguhan yang dipakai `cek-gc.js`

Sekalian dirapikan supaya aman dipakai orang lain:

- **Semua skrip sekarang menunjuk instance LOKAL sebagai bawaan.** Sebelumnya empat
  skrip (`cek-approval`, `cek-ikon-qms`, `cek-resultentry`, `cek-register-substance`)
  memakai `http://10.10.1.187:8103` sebagai bawaan — menjalankannya tanpa berpikir
  langsung mengenai data client. Sekarang 8103 hanya tersentuh kalau `BLIMS_BASE`
  diisi sendiri.
- Akun tidak lagi ditulis mati: `BLIMS_USER` / `BLIMS_PASS` (bawaan tetap
  `admin/admin123`, yaitu akun seed yang jadi temuan audit) — jadi skripnya tidak ikut
  rusak begitu sandinya diganti.
- Jalur Chrome lewat `BLIMS_CHROME`.
- Jalur berkas contoh GC **dicari**, tidak dipatok, supaya skrip yang sama tetap jalan
  dari sandbox `LIMS/kerja/uicheck/` yang punya `node_modules` tapi tidak punya
  berkas contohnya.
- `.gitignore` menambah `node_modules/`, `package-lock.json`, dan `uji/*.png`
  (tangkapan layar hasil skrip, dibuat ulang tiap kali dijalankan).

---

## Update Besar 1 — Gelombang A SELESAI dan **SUDAH LIVE di 8103** (21 Agu 2026, commit `3f5939e`)

Cadangan jar sebelum deploy: `/home/alfian/xlims-work/tpl-backups/jar-sebelum-gelombangA-20260821.jar`.
Rollback = salin balik jar itu lalu `kill -9` PID.

Peta kerja lengkap Update Besar 1 (74 kebutuhan hasil pencocokan transkrip rapat +
notulensi, transkripsi jadwal shift dari `Parameter.jpeg`, bedah CSV GC, dan 6 gelombang
kerja) ada di **`Berkas Update Besar 1 B-LIMS/PEMETAAN-UPDATE-BESAR-1.md`**.

### Yang berubah (6 permintaan client 21 Agu)

| | |
|---|---|
| **Register langsung submit** | Sesudah Register sample langsung berstatus `Submitted` dan surel ke atasan terkirim. Dulu harus turun ke Sample List lalu tekan Submit per baris. Sakelar `blims.register.auto-submit` (bawaan `true`). |
| **Filter kiri bisa dilipat** | 219px → 40px, area kerja melebar ~180px. Pilihan disimpan di `localStorage` per halaman. Tombolnya disuntik dari `layout.html :: shell`, jadi 17 template ber-`.xl-filter` ikut tanpa diubah satu per satu. |
| **Tab Receive dihapus** | Sample Receipt tinggal Allocation (bawaan) + Scan Samples. Rute `POST /laboratory/reception/receive/{id}` **tetap hidup**. |
| **Tombol Reception & Allocation dihapus** | Dari panel kanan Submit & Approval — `workflowNav` di atas halaman sudah punya tombol yang sama. |
| **Teks penjelasan dihapus** | Blok panjang di Approval dan Submit & Approval. Disisakan satu baris peringatan saat roster MPS kosong dan saat akun belum terhubung ke nomor karyawan. |
| **Surel selalu sampai** | `override-to` kini tetap mengirim walau atasan/manajer tidak ketemu di Oracle HR. Dulu berhenti lebih dulu → **tidak ada surel ke siapa pun**, jadi sample yang di-submit seolah tidak pernah terjadi. Mode produksi (override kosong) tidak berubah. |

### Tiga cacat lama yang ikut ketemu dan diperbaiki

1. **`approval.html`: seluruh blok `<script>` mati sejak lama.** Baris
   `... + doc.innerHTML + '<style>` membuka string JavaScript berpetik tunggal dan tidak
   menutupnya di baris itu, sehingga 17 baris CSS, dua fragment, dan penutup
   `</body></html>');` ikut terbaca sebagai isi string. Petik tunggal tidak boleh
   melintasi baris → `SyntaxError: Invalid or unexpected token`, dan `xlPrintReport`,
   `xlViewResults`, `xlReport`, `xlCloseX` semuanya undefined. Ikut jadi korban:
   `.ap-note`, `.ap-mail`, `.ap-pos`, `.ap-blok`, `.xl-act.ap-lepas` tidak pernah
   bergaya, dan timeline **See Status** tidak pernah ada di halaman itu.
   **Tidak terlihat dari membaca template — hanya muncul di console browser.**
2. **`superiorNikList` tidak pernah diisi siapa pun** — setter-nya tidak dipanggil dari
   mana pun, padahal `bolehSetujuSample` membacanya. Kalau satu jabatan atasan dipegang
   lebih dari satu orang, semuanya dikirimi surel tapi hanya yang pertama secara alfabet
   yang bisa menekan Approve; sisanya ditolak "Anda bukan atasan penyetuju".
3. **Delapan nama ikon dipakai template tapi tidak ada di peta `blims-icons.js`**
   (`arrow_forward`, `done_all`, `gpp_maybe`, `cloud_download`, `pending_actions`,
   `production_quantity_limits`, `swap_vert`, `trending_down`) → tergambar sebagai
   fallback lingkaran. `arrow_forward` dipakai tombol "Lanjut ke ..." di **setiap**
   halaman alur sample.

### Verifikasi yang benar-benar dijalankan (bukan diklaim)

- Instance lokal dulu, baru produksi. 13 halaman Laboratory Data + 9 module lain **HTTP 200**,
  **0 baris ERROR** di journal.
- **Puppeteer terhadap 8103**: 8 halaman alur **nol error JavaScript** (sebelumnya Approval
  melempar `Invalid or unexpected token`); panel filter 219px → 40px dengan konten
  1045px → 1225px, bertahan sesudah reload, ikon chevron benar-benar berbalik arah;
  `arrow_forward` dan `gpp_maybe` tidak lagi jatuh ke fallback.
- **Uji auto-submit di 8103 dengan data nyata**: sample `2608-0007` berprefiks `UJI`
  didaftarkan → langsung `Submitted`, masuk tab Menunggu Persetujuan, dan journal mencatat
  `Surel persetujuan 2608-0007 terkirim ke [fijarsatria07@gmail.com]` **walaupun submitter
  ujinya tidak punya catatan di Oracle HR** — inilah yang dulu tidak mengirim apa pun.
- Baris uji itu dihapus lagi lewat `blims.hapus-sample=2608-0007`, propertinya dicabut,
  dan `application.properties` dibandingkan `diff` dengan cadangannya: **identik**.
  Isi `blims_sample` kembali ke 6 baris yang sama seperti sebelum pekerjaan dimulai.

### Status Update Besar 1

**Gelombang A, B, C, D, E, dan F semuanya selesai dan live di 8103.** Yang tersisa
bukan pekerjaan kode, melainkan **data dan keputusan yang harus datang dari client** —
daftar lengkapnya di Bagian 9 peta kerja (`PEMETAAN-UPDATE-BESAR-1.md`).

---

## Update Besar 1 — Gelombang B SELESAI (21 Agu 2026)

Master **SUBSTANCE dibangun ulang**: 30 baris lama dihapus, 22 sample point Wet Lab
dibuat dari `Parameter.jpeg`.

Keputusan client: setelah diberi tahu bahwa 22 dari 30 baris itu justru data asli
(bukan dummy seperti dikira), client tetap memilih **hapus semua lalu isi ulang** —
hasil akhirnya sama, tapi lebih bersih.

| | |
|---|---|
| Cadangan | `tpl-backups/substance-sebelum-hapus-20260821.csv` (30 baris, di luar pohon jar) |
| Penghapusan | `blims.hapus-master` — 30 kode disebut satu per satu, tiap baris tercatat di log, propertinya **sudah dicabut** dan `application.properties` `diff`-nya **identik** dengan cadangan |
| Pembangunan | `POST /laboratory/master/save` (jalur aplikasi sendiri, bukan INSERT ke H2) |
| Urutan | `orderNo` 1–22 mengikuti urutan fisik gambar: Plant 48 → 49 → 36 → Demineralizer → Plant 31 → tanpa plant. Dulu urut abjad, yang tidak berarti apa-apa buat analis. |

Dua perbaikan yang ikut masuk:

- **`c3` (Plant) sekarang terisi** — dulu `null` untuk semua 22 baris, padahal
  `substanceDetail` memang membacanya untuk mengisi form Register otomatis.
- **`W-CL2-A` dicabut dari `WL-P36-PT`** (Potable Tank): baris Free Cl₂-nya
  **dicoret tangan** di gambar, tapi masih terpasang di sistem.

`c4`/`c5` (Unit/Sub Unit) **sengaja dibiarkan kosong** — `Parameter.jpeg` tidak memuat
hierarki itu (kolom "UNIT" di gambar berisi satuan ukur, bukan unit organisasi).
Mengisinya berarti mengarang; datanya harus diambil dari PODS.

**28 parameter `W-*` tidak disentuh** — client hanya minta Substance, dan batas
spesifikasinya sudah cocok 100% dengan gambar.

### Verifikasi

- `blims_master_item` module SUBSTANCE = **22 baris**, semuanya `Active`, urut benar.
- Filter Reception merender 22 opsi + `*`, urut plant.
- `GET /laboratory/api/substance-detail?code=WL-P31-BW` → `plant: "Plant 31"` dan 7
  parameter lengkap dengan spec (pH 9.3–9.8, Conduct ≤100, Silica ≤8, Phosphate 3–10,
  Chloride ≤2, Iron ≤1, Sodium ≤0.02) — **cocok baris per baris dengan gambar**.
- `WL-P36-PT` → hanya pH 6.5–8.5, Free Cl₂ benar-benar tidak ada lagi.
- Nol error JavaScript di halaman Register.

> Enam sample lama memakai substance dummy (`MILK01`, `GC`) yang kini terhapus.
> `substanceCode` disimpan sebagai teks biasa, bukan foreign key, jadi barisnya utuh —
> hanya nama panjangnya tidak lagi ketemu. Sudah diperiksa, bukan diasumsikan.

---

## Update Besar 1 — Gelombang E SELESAI dan **SUDAH LIVE di 8103** (21 Agu 2026, commit `a2d76f4`)

**Impor hasil GC di Result Entry** (R-47…R-55). Berkas *Gas Analysis Report* dari
GC punya susunan yang tidak bisa diwakili pasangan parameter/nilai biasa, dan cara
lab memakainya juga berbeda: **satu berkas = satu INJEKSI**, dan satu hasil uji
lahir dari beberapa injeksi yang **dirata-ratakan**.

| Berkas | Isi |
|---|---|
| `BlimsGcReader.java` (baru) | Pembaca susunan Agilent OpenLab: metadata `label:` + sel berikutnya (satu baris boleh memuat dua pasang), tabel senyawa, baris `TOTAL` yang kolom Compound-nya kosong, dan baris `Evaluation`. Berkas non-GC dikembalikan ke pemanggil, tidak ditelan. |
| `BlimsController.java` | Endpoint `POST /laboratory/result-entry/gc-apply/{id}` — rata-ratanya **dihitung di server** dari nilai per injeksi, bukan diambil dari kotak tersembunyi halaman. |
| `BlimsResultImporter.java` | Nomor baris asli ikut dibawa; baris kosong tidak lagi dibuang (membuangnya menggeser nomor itu). |
| `result-entry.html` | Tabel Running 1..N dengan **senyawa sebagai kolom**, baris rata-rata yang ikut berubah waktu injeksi dicentang/dilepas, penanda MANUAL MOD., "Lihat CSV mentah", kolom **Baris** + penanda **rangkap**, dan panel **Jejak Sample**. |

Yang diambil hanya **`Norm. Amount` dan `HHV`** — dikonfirmasi client 21 Agu.

### Parameter gas baru di master TEST (11 baris)

`G-O2 G-N2 G-C1 G-CO2 G-C2 G-C3 G-IC4 G-NC4 G-IC5 G-NC5 G-HHV`. Nama senyawa
disalin apa adanya dari kolom `Compound` berkas client; satuan `%` diambil dari
judul kolom `Norm. Amount (%)`. Master TEST **58 → 69** baris; **28 parameter
`W-*` tidak tersentuh**.

> **Menunggu Lab, jangan diisi sendiri:** satuan `G-HHV` dikosongkan (judul
> kolomnya di berkas cuma `HHV`, tanpa satuan) dan **semua batas spesifikasi
> kosong** — tidak ada di berkas, mengisinya berarti mengarang. Kode `G-*` juga
> pilihan internal; kalau Lab punya kode bakunya, ganti lewat layar master.

### Verifikasi

- Lokal (puppeteer, alur seperti analis): "2 injeksi GC terbaca, 10 senyawa,
  **10 cocok**, 1 injeksi Manual Mod."; rata-rata ikut berubah waktu injeksi
  dilepas centangnya (Oxygen 0.0485 → 0.048, HHV 1090.65 → 1090.6); Terapkan
  menimpa nilai sentinel 999 dengan rata-rata yang benar; 0 error JavaScript.
- 8103 dengan satu sample berlabel `UJI` (`2608-0008`): **11 hasil tersimpan
  sebagai rata-rata dua injeksi**, satuan `%` terisi sendiri, jejak "IMPOR GC"
  tercatat. Sesudahnya sample itu dan **hanya** sample itu dihapus lewat
  `blims.hapus-sample`, propertinya dicabut, `application.properties` `diff`-nya
  **identik** dengan cadangan, dan 7 sample client kembali utuh.
- Sapuan **136 halaman GET** di 8103: 133 balas 200/302; 3 sisanya endpoint API
  yang memang butuh parameter query (400) — sama persis dengan hasil di lokal.

### Dua bug lama yang ikut ketemu dan diperbaiki

- **Catatan sample (`notes`) tidak pernah digambar di halaman mana pun** — jejak
  "IMPOR GC" dan catatan persetujuan atasan hanya ada di basis data. Jejak audit
  yang tidak bisa dibaca siapa pun bukan jejak audit; sekarang tampil hanya-baca.
- **Unggahan campuran diam-diam membuang berkas non-GC** — kodenya `return` begitu
  ada satu berkas GC, padahal komentarnya menjanjikan sebaliknya. Sekarang kedua
  pratinjau tampil berdampingan dan parser umum hanya membaca sisanya.

### Yang masih menggantung

**R-54 model kedua** (satu CSV memuat nama sample berulang — "oksigen yang di sini
atau oksigen yang di bawah", transkrip [170]–[171]) **belum ada berkas contohnya**;
client berjanji mengirim menyusul. Yang bisa dikerjakan tanpa menebak format sudah
dikerjakan: kolom **Baris**, penanda **rangkap**, dan centang yang **sengaja
dikosongkan** supaya harus dipilih sendiri. Sisa **R-51** (menampilkan CSV mentah
penuh untuk berkas non-GC) menunggu berkas yang sama.

> Skrip uji: `LIMS/kerja/uicheck/cek-gc.js` dan `cek-impor-rangkap.js`
> (keduanya menerima `BLIMS_BASE`, bawaan `http://localhost:8090/blims`).

---

## Update Besar 1 — Gelombang C, D, F SELESAI dan **SUDAH LIVE di 8103** (21 Agu 2026, commit `15ecdae`)

### Gelombang C — jadwal rutin Wet Lab (R-08)

Master **`ROUTINE_SCHED`** + layar **Maintenance → Test Maintenance → Jadwal Rutin**.
**53 baris** jadwal diisi dari `Parameter.jpeg`.

Bentuk datanya **diubah dari rencana awal, dan itu disengaja**. Rencana awal memakai
kunci `<substance>|<HARI>|<SHIFT>`, yang memecah satu kalimat jadwal ("Filter Outlet,
pH, sore, tiap hari") menjadi **tujuh baris** — admin lab yang mau menggeser jadwal
harus menyunting tujuh baris tanpa satu pun boleh terlewat. Karena syaratnya justru
"lab bisa mengubahnya sendiri tanpa memanggil IT", bentuknya jadi **satu baris per
pasangan (sample point, parameter)** dengan pola teks: `*:S`, `*:PSM`, `RABU:P`,
`RABU:S;MINGGU:S`, `*:M;SELASA:P`.

Layarnya memakai **kisi centang 7 hari × 3 shift**, bukan kotak teks pola — syaratnya
tidak tercapai kalau orang harus hafal menulis `*:M;SELASA:P`. Pola dipadatkan otomatis
dan pratinjau kalimatnya dihitung di browser dengan aturan yang sama persis dengan
server, supaya yang terlihat waktu mencentang sama dengan yang tersimpan.

> **Empat pasangan sengaja dikosongkan** (BFW Iron & Copper, BW Iron & Sodium):
> jadwalnya tidak terbaca di foto. Layarnya menampilkannya sebagai "belum dijadwalkan"
> supaya kelihatan — kalau tidak pernah ditampilkan, "belum diisi" tidak bisa dibedakan
> dari "memang tidak ada jadwalnya", selamanya. Lima baris terbawah ditandai
> **Perlu Konfirmasi**.

### Gelombang D — Register Routine (R-01, R-02, R-35…R-41)

Halaman baru **`/laboratory/register-routine`**. Tab per Plant; parameter tercentang
sendiri menurut hari + shift; sample point dicentang manual (analis yang tahu unit mana
hari itu beroperasi); **shift adalah pilihan, bukan jam sistem** — sebelum shift dipilih
tidak ada satu pun centang; submitter dari Oracle HR/LDAP dengan entri LDAP ditandai.

Nomor RLS jadi **`RLS-<tahun>-<5 digit>`** berurut dengan **satu ruang nomor**:
non-rutin 1..5000, rutin mulai 5001. Awalan `NR-` dilepas justru karena awalan berbeda
berarti ruang nomor berbeda, dan yang diminta satu. **Nomor lama pada 7 sample yang
sudah ada tidak diubah** — menomori ulang RLS yang sudah dikirim ke pemohon berarti dua
kertas menyebut nomor berbeda untuk pekerjaan yang sama.

### Gelombang F — penggantian nama & metode uji (R-10…R-18)

Source Location → **Sample Type**; Test Code → **Parameter** (isinya kini nama
parameternya, "pH", bukan kodenya — kodenya tetap tertulis kecil di bawahnya);
Test Description → **Metode Uji** (dropdown sungguhan dari `QMS_METODE`);
Order → **Number**; tab "Bulk Sample Registration" → **"Beberapa Sample Sekaligus"**;
kolom **Unit** di Result Entry; kolom **Metode Uji** di Preparation.

`BlimsParamMapping` + master `PARAM_METODE`/`PARAM_ALAT` untuk R-17/R-18, dengan layar
**Metode & Alat per Parameter**. Daftar metodenya diambil dari **`QMS_METODE`** (177
dokumen mutu milik client), bukan daftar baru — dua daftar terpisah pasti berbeda isinya
suatu saat nanti.

> **Pemetaannya sengaja kosong waktu dipasang.** Metode mana yang sah untuk parameter
> mana adalah keputusan mutu laboratorium, bukan kesimpulan dari judul dokumen.
> Parameter yang belum dipetakan menampilkan seluruh metode aktif **dan mengatakannya
> apa adanya** — pekerjaan lab tidak boleh berhenti karena data master belum lengkap.

### Verifikasi

- **5 rangkaian uji puppeteer** lolos di lokal (GC, jadwal, register rutin,
  metode/alat, impor rangkap) dan **3** lolos langsung di 8103.
- **50 uji mesin pola jadwal**, termasuk bolak-balik pola → kisi → pola.
- **137 halaman GET** di 8103: 134 balas 200/302; 3 sisanya endpoint API yang memang
  butuh parameter query.
- Satu sample rutin `UJI` didaftarkan di 8103 (RLS **`RLS-2026-05001`** — membuktikan
  jatah rutin 5001 bekerja), dijalankan sampai Received untuk menguji layar Preparation,
  lalu **hanya sample itu** dihapus lewat `blims.hapus-sample`. Propertinya dicabut dan
  `application.properties` di-`diff` dengan cadangannya: **identik**. Tujuh sample client
  kembali utuh.

> Skrip uji baru: `cek-jadwal.js`, `cek-register-rutin.js`, `cek-metode-alat.js`.
> `cek-register-rutin.js` hanya benar-benar mendaftarkan sample kalau
> `BLIMS_UJI_DAFTAR=1` — tanpa itu ia cuma memeriksa layarnya, jadi aman dijalankan
> di 8103 kapan saja.

### Jebakan baru yang ketemu (jangan diulang)

- **`sed -i` di Git Bash mengubah akhiran baris LF → CRLF.** Enam templat sempat
  terlihat "berubah seluruhnya" di `git diff` (662 baris untuk satu penggantian nama).
  Sebagian templat repo ini memang CRLF dan sebagian LF — periksa dulu dengan
  `git cat-file -p HEAD:<berkas> | wc -c` dibanding hasil `tr -d '\r'`, lalu kembalikan.
  Kalau tidak, patch-nya jadi mustahil di-merge dengan pekerjaan rekan di akun yang sama.
- **Kredensial Gitea di laptop (Windows Credential Manager) kedaluwarsa.** Push dari
  laptop gagal "Failed to authenticate user". Jalan pintas yang dipakai: `git bundle`
  → `scp` ke server → `git fetch` dari bundle → push dari server (server memakai
  `credential.helper=store` dan kredensialnya masih sah).


## Salinan kerja LOKAL sudah ada — tidak lagi wajib kerja di server (7 Agu 2026)

Repo produksi `/home/alfian/blims-live` sudah diklon ke
**`LIMS/B-LIMS/`** (git bundle → riwayat penuh, 7 branch, `main` = `0cb1dff`).
`origin` diarahkan ke `https://gitea.badaklng.com/Fijarsatria07/B-LIMS.git`
(belum pernah fetch — perlu kredensial Gitea user).

Sudah dibuktikan jalan, bukan diasumsikan: `mvn clean package` **BUILD SUCCESS**,
login `admin/admin123` **302 → /blims/modules-select** (sama seperti 8103), halaman
itu **identik teksnya** dengan 8103 (36 baris teks, nol beda), dan **9 module 200**
(`laboratory`, `qms`, `mps`, `inv`, `library`, `env`, `mnt`, `media`, `account`)
dengan data produksi nyata di tabel.

**Konfigurasi di luar jar wajib ikut dibuat.** `app.blims-only` dan
`app.login-success-url` tinggal di `labcore/application.properties`, bukan di dalam
jar. Tanpa padanannya di `LIMS/B-LIMS/config/application.properties`, login mendarat
di `/blims/home` (halaman sambutan lama yang **tidak dipakai**) alih-alih pemilih
module. Nilainya **tidak boleh** disalin mentah dari server: berkas produksi berisi
`app.login-success-url=/blims/modules-select` yang benar untuk jar 8103
(context-path masih `/`), tapi di repo pasca-Fase-C context-path sudah `/blims` dan
`defaultSuccessUrl()` menambahkannya otomatis → jadi `/blims/blims/modules-select`
(404). Yang benar: `app.login-success-url=/modules-select`. Sudah diperingatkan di
`docs/config-produksi-contoh.properties`.

Cara pakai lengkap ada di `LIMS/B-LIMS/CARA-JALAN-LOKAL.md`. Ringkasnya:

- `bash jalankan-lokal.sh` → <http://localhost:8090/blims/>
- Toolchain tanpa sudo: JDK 8 Temurin di `~/opt/jdk8u502-b07`, Maven 3.9.9 di
  `~/opt/apache-maven-3.9.9`. Java bawaan WSL adalah 25 — **tidak bisa dipakai**.
- Dependensi `com.badaklng:platform` 1.2.1 bisa diunduh **anonim** dari registry
  Gitea PTB_IT. Maven Central juga terjangkau dari jaringan kantor.

**Jebakan yang memakan waktu:** `java -jar target/blims.war` **menggantung** di
`/mnt/c`. Classloader nested-WAR Tomcat (`JarWarResourceSet`) men-scan ulang WAR
85 MB setiap kali memuat kelas; di drvfs WSL→Windows `/blims/login` tidak pernah
selesai (>180 detik, thread dump menunjukkan lock Thymeleaf dipegang oleh thread
yang membaca ZIP). Pakai `mvn spring-boot:run` — halaman yang sama jadi 4 detik.

`data/laboratory_db.mv.db` + `uploads/` di folder lokal adalah **salinan snapshot
data client produksi** per 7 Agu 2026, bukan mount — mengubahnya tidak menyentuh
8103. Keduanya sudah ter-`.gitignore`. `config/secrets.properties` (password
Oracle HR + service account LDAP) **sengaja tidak disalin** ke laptop;
`application.properties` mengimpornya sebagai `optional:` sehingga aplikasi tetap
jalan tanpa itu.

**Selisih lokal vs 8103:** jar produksi tertanggal 5 Agu 2026 dan masih melayani di
root `/`. Repo lokal sudah lewat **Fase C** (context-path pindah ke `/blims`),
**Fase B** (LdapService → `spring-boot-starter-data-ldap`), dan **Fase A**
(hygiene). Jadi lokal **lebih baru** dari yang ter-deploy — jangan kaget URL-nya
beda.

Jangan tertukar: `LIMS/BLIMS/` adalah repo **lama** yang berbeda
(`Fijarsatria07/BLIMS.git`, "refactor to engport standard", masih ada perubahan
belum di-commit). `LIMS/kerja/` adalah arsip cara kerja lama (edit template di
dalam jar).

---

## STANDARISASI ke standar web PT Badak LNG — Tahap 1, 2a, 2b, 2c + struktur SELESAI dan **SUDAH LIVE di 8103** (5 Agu 2026, cabang `standarisasi/platform` `e76c3dd`)

**Deploy 5 Agu 2026 01:59 UTC atas persetujuan user.** Cadangan sebelum deploy ada di
`/home/alfian/blims-deploy-backup/` (jar lama + salinan database). Rollback = salin balik
jar itu lalu `kill -9` PID.

Verifikasi sesudah deploy: 9 halaman **identik byte-per-byte** dengan tangkapan halaman
yang sama tepat sebelum deploy; 11 halaman (module + `/admin`) HTTP 200; **0 baris ERROR**
di journal; `[PlatformRbacBridge] halaman module: 96 dikenal, 96 baru didaftarkan` dan
`7 app_user, 7 app_role, 114 app_page`.

Cabang belum di-merge ke `main` (main masih `2984673`).

Dikerjakan di repo **`Fijarsatria07/B-LIMS`** = `/home/alfian/blims-live` (source produksi
8103). Repo `BLIMS-old` **tidak dipakai** — tampilan & fiturnya jauh berbeda.

**Aturan mati dari user: DESAIN, TAMPILAN, FITUR TIDAK BOLEH BERUBAH.** Yang berubah
hanya struktur, arsitektur, dan cara build. Tiap tahap dibuktikan `cmp` byte-per-byte
terhadap 8103, bukan diklaim.

### Yang sudah jalan

| Tahap | Cabang / commit | Isi |
|---|---|---|
| 1 | `standarisasi/maven-build` `32067fb` | `pom.xml` menggantikan `javac` + tempel ke `pristine.jar`. Framework belum disentuh. **14/14 halaman + 256/256 resource identik** |
| 2a | `standarisasi/platform` `635522e` | Turun ke **Spring Boot 2.7.18 / Java 8 / javax** (syarat memakai platform). 110 berkas. **16/16 halaman identik** |
| 2b | `c1db2e6` + `85395c7` | Pasang **`com.badaklng:platform` 1.2.1**. **15 halaman + login identik**, 11 layar `/admin` hidup |
| struktur | `ba52022` + `0defcbf` | `src/test`, `sql/01_ddl.sql`, `application-dev.properties`, `docs/STANDARISASI.md`, `docs/RENCANA-RBAC.md`, `scripts/daftar-halaman.py` |
| 2c | `d7ed555` | **Hak akses halaman dari database** (`app_role_page`). 96 halaman module didaftarkan otomatis dari `RequestMappingHandlerMapping`; `PageAccessInterceptor` menegakkan; halaman 403 bergaya aplikasi |

### Keputusan client soal role (5 Agu 2026) — sudah dijalankan

> Dari Lab: Admin, Analyst, Supervisor/Chemist, Manager. Dari dept lain: kalau
> me-request dia sebagai customer, butuh approval atasannya (manager/spv). Dept
> lain **hanya bisa akses Laboratory Data dan Library**. Hak akses lain masih ditunggu.

| Role | Hibah awal |
|---|---|
| `ADMIN` | 114 halaman (96 module + 18 layar admin) |
| `ANALYST`, `SUPERVISOR`, `MANAGER` | 96 halaman module |
| `REVIEWER`, `VIEWER` | 96 halaman module — **belum disebut client**, dibiarkan seperti hari ini |
| `CUSTOMER` (dept lain) | 23 halaman: Laboratory Data + Library |

Dua asumsi kami yang **perlu dikonfirmasi client** (ubahnya cukup lewat `/admin/role`):
`/blims/laboratory/access/**` tidak diberikan ke CUSTOMER (itu layar administrasi), dan
sisa Laboratory Data diberikan seluruhnya termasuk `result-entry`/`validation`/`approval`.

Belum dari kalimat client: **alur approval atasan** untuk permintaan dept lain
(atasan bisa diambil dari `POS_REPORT_TO` di Oracle HR).

Sakelar darurat tanpa build ulang: `app.page-access.enforce=false` di
`labcore/application.properties`.

### Tiga jebakan Tahap 2b yang mahal waktunya — jangan diulang

1. **`JdbcTemplate` menurut tipe menunjuk Oracle HR, bukan H2 aplikasi.** Aplikasi punya
   dua DataSource; karena `hrJdbcTemplate` sudah ada, auto-config Boot mundur dan tidak
   membuat `JdbcTemplate` untuk database aplikasi. `PlatformRbacBridge` sempat menjalankan
   seluruh SQL `app_*` di **database HR** (ORA-00942). Lebih berbahaya lagi: platform
   `AppJobRunner` menjalankan `jdbcTemplate.execute(job.getJobSyntax())` — SQL bebas.
   Perbaikan: bean `JdbcTemplate` `@Primary` di `PlatformIntegrationConfig` + `@Qualifier`
   eksplisit di bridge. **Ada uji regresinya** di `src/test/java`.
2. **Semua halaman `/admin` gagal render** (`EL1007E: 'token' cannot be found on null`)
   karena layout platform menulis `${_csrf.token}` sementara aplikasi `csrf().disable()`.
   Perbaikan: rantai `SecurityFilterChain` **terpisah `@Order(1)` khusus `/admin/**`**
   dengan CSRF menyala; URL lain tidak tersentuh.
3. **Membuka awalan `/admin` ikut membuka halaman lama milik aplikasi** — `/admin/cms`
   (master data) dan `/admin/user-settings`. Ditutup lewat `BLOCKED_PREFIXES` yang
   diperiksa sebelum daftar izin. `/vendor/` + `/image/` wajib dibuka atau layar admin
   tampil tanpa gaya.

### Belum

- **Penjagaan aksi tulis (POST)** lewat `requireAction(url, "CREATE"/"UPDATE"/"DELETE")`
  dan penyembunyian tombol dengan `hasAction(...)`. Halaman berparameter
  (`/blims/qms/docs/{id}`) juga belum terdaftar — perlu pencocokan per pola.
- **Alur approval atasan** untuk permintaan dari dept lain.
- **Deploy ke 8103**: masih jar lama. Menunggu review system analyst.
- Instance uji `/home/alfian/blims-t4` (port 8127) sudah dimatikan; DB-nya salinan,
  baris `UJI` sudah dihapus.

### Dijalankan dari NOL — dua cacat yang baru ketahuan

Uji yang belum pernah dilakukan: jalankan war di folder kosong + database kosong.
Aplikasi **gagal boot**. Dua sebabnya sudah diperbaiki:

1. `migrateXlimsToBlimsTables()` membaca `application.properties` dengan
   `Properties.load()`, yang **tidak** me-resolve placeholder — sandi terbaca
   harfiah `${BLIMS_DB_PASSWORD:}`. Pada DB baru koneksi itu MEMBUAT database
   ber-sandi harfiah, lalu Hikari ditolak (`Wrong user name or password [28000]`).
   Di 8103 efeknya beda tapi sama salahnya: migrasinya gagal autentikasi dan
   **diam-diam tidak pernah jalan**. Diperbaiki dengan `resolvePlaceholders()` +
   `IFEXISTS=TRUE` (migrasi tidak boleh membuat database).
2. `PlatformRbacBridge` jalan sebelum `DataInitializer` menyemai `users`/`roles`,
   jadi role ADMIN tidak dapat hibah dan `/admin/**` 403 sampai restart kedua.
   Diperbaiki: dipicu `@EventListener(ApplicationReadyEvent.class)`.

Sesudahnya, folder kosong: boot 200, login admin, module 200, `/admin/user` +
`/admin/role` **200 pada boot pertama**.

### Jebakan Tahap 2c

`PlatformRbacBridge` **tidak boleh** menyuntik `RequestMappingHandlerMapping`
langsung: konfigurasi Spring MVC butuh `WebMvcConfig` → `PageAccessInterceptor` →
bridge, jadi terbentuk lingkaran dan aplikasi menolak boot. Pakai `ObjectProvider`
dan ambil bean-nya di dalam `run()`.

---

## Library dirombak jadi pusat informasi B-LIMS + animasi scroll DICABUT TOTAL — SELESAI (4 Agu 2026, commit `4811dfa` + `2984673`, sudah di-push)

### 1. Animasi fade in/out DICABUT TOTAL (commit `4811dfa`)

Client menilai efek fade in/out saat scroll mengganggu untuk halaman kerja
(dicontohkan di module Maintenance & Calibration) dan minta **dihapus, bukan
disetel ulang**. Jadi perbaikan di commit `986d1a1` (lihat bagian bawah) sudah
tidak berlaku lagi — sistemnya dicabut seluruhnya:

- `static/js/blims-reveal.js` **dihapus** beserta tag `<script>` di `layout.html`
- seluruh blok `.blv` / `.blv-fx` / `.bd2..bd6` / `@media print` di `blims.css` dihapus

Berlaku di semua module. Sudah dipastikan tidak ada template yang menulis class
`blv` manual (grep = 0), jadi tidak ada elemen tertinggal transparan.
Diverifikasi di 82 halaman: sisa `.blv` = 0, error JS = 0.
**Landing/login page dan carousel Module Selection tidak tersentuh** (sistem sendiri).

> **JANGAN dihidupkan lagi tanpa permintaan client.**

### 2. Library: dari perpustakaan buku → pusat informasi B-LIMS (commit `2984673`)

Client: *"di lab itu ga ada buku"*. Library diarahkan untuk **departemen lain
(pengguna/"customer" laboratorium)**. Nama module **tetap "Library"** (pilihan client).

**Dihapus** (rute + template + kode): Katalog Buku, Pinjaman, Kategori, dan
`file-cover` (khusus sampul buku). Aman — saat dihapus koleksinya memang **kosong**
(0 buku, 0 kategori, 0 soft file), jadi **tidak ada data client yang hilang**.
Tersisa 2 baris `LIB_LOAN` bekas uji 31 Jul yang bukunya sudah tidak ada; baris itu
**sengaja dibiarkan** di database (tanpa penghapusan borongan), hanya tidak punya
halaman lagi. Kunci `LIB_BOOK`/`LIB_LOAN`/`LIB_CATEGORY` sudah dipastikan tidak
dipakai kelas lain.

**Isi sekarang:**

| Rute | Isi |
|---|---|
| `/blims/library` | Beranda: hero + pencarian besar ke SELURUH halaman B-LIMS + ringkasan angka + peta 8 module |
| `/blims/library/about` | Tentang B-LIMS: apa itu, siapa pengelolanya, alur kerja 7 tahap, sumber data & hak akses |
| `/blims/library/faq` | 19 pertanyaan dalam 5 kelompok, accordion + penyaring |
| `/blims/library/stats` | Data & Statistik: 16 angka + sebaran status contoh uji |
| `/blims/library/files` | Panduan & Dokumen (dulu "Soft File"), kategori dilepas |

**Tidak ada angka/fakta yang dikarang.** Semua angka dihitung saat halaman dibuka
dari `blims_master_item` / tabel sample lewat `BlimsService`, dan jumlah karyawan
dari Oracle HR lewat `BlimsHrService`. Kalau Oracle HR tidak tersambung, nilainya
tampil `—` **bukan** angka tebakan. FAQ/Tentang hanya menjelaskan yang benar-benar
ada di aplikasi — tidak ada nomor telepon, email, target waktu penyelesaian, atau
tarif. Permintaan kontak diarahkan ke Laboratory Data > Contact Person supaya tidak
ada dua daftar kontak yang bisa berbeda.

### 3. Bug ikon lama ikut ketemu & diperbaiki

- **`blims-icons.js` hanya jalan sekali** saat `DOMContentLoaded`, jadi ikon pada
  elemen yang disisipkan belakangan lewat `innerHTML` **tidak pernah** diganti SVG.
  Akibatnya ikon di dropdown saran pencarian Library selama ini cuma **kotak kosong**
  (terbukti: `innerHTML` tetap `<span class="material-icons">table_chart</span>`,
  tanpa `<svg>`). Sekarang ada `window.blimsIcons.refresh(root)`; `swap()` idempoten
  jadi aman dipanggil berulang.
- **Aplikasi TIDAK memuat webfont Material Icons** — ikon digambar sebagai SVG inline.
  Nama ikon yang tidak terdaftar jatuh ke fallback lingkaran. Ditambah 9 ikon yang
  dipakai halaman baru: `help_outline`, `shield`, `article`, `category`, `eco`,
  `campaign`, `support_agent`, `event_repeat`, `quiz`. Diverifikasi: **0 ikon
  jatuh ke fallback** di seluruh halaman Library.
- Konsekuensinya: **panah accordion FAQ digambar dengan CSS murni**, bukan
  `content:'expand_more'` + `font-family:'Material Icons'` — trik itu akan tampil
  sebagai **tulisan** di aplikasi ini.

### 4. Jawaban pertanyaan client: 19 vs 577 karyawan

Ditelusuri sampai sumbernya, bukan diperkirakan:

- **577** = seluruh karyawan aktif di view Oracle HR `HR_USER.PS_EMPL_ACTV_SIMPLE_V`.
- **19** = personel section **LAB & ENVIRONMENT CONTROL** (department TECHNICAL) —
  **bagian dari 577 yang sama**, disaring lewat `BlimsHrService.SECTION_LAB`
  (`"ENVIRONMENT CONT"`), lalu disalin ke `MPS_PERSON` oleh tombol *Sync HR*
  (`BlimsMpsController.syncHr`).
- Diverifikasi baris per baris: 19 NIK di Manpower **persis sama** dengan 19 baris
  hasil saring HR "ENVIRONMENT CONT".
- Alasan disalin ke `MPS_PERSON`: MPS menambah kolom yang tidak ada di Oracle
  (crew/shift, work time, company). Kolom dari HR selalu disegarkan; kolom lokal
  tidak ditimpa. Orang yang ada di MPS tapi tidak ada di HR tidak dihapus.

### Yang TIDAK diubah (sengaja)

- `/blims/modules-select` — carousel & efek hover-nya sendiri, tidak memuat
  `blims-reveal.js`. Satu-satunya halaman yang animasinya masih ada, dan memang
  bukan "isi module".
- Halaman **Panduan & Dokumen** dipertahankan (tidak ikut dihapus) karena itu
  satu-satunya tempat departemen pengguna bisa mengunduh sesuatu. Saat ini masih
  kosong — tinggal diisi admin.

---

## Animasi fade in/out isi section module: zona mati, cakupan tidak merata, cetak kosong — SELESAI (4 Agu 2026, commit `986d1a1`, sudah di-push)

> **CATATAN:** perbaikan di bagian ini **sudah dicabut** oleh commit `4811dfa`
> (lihat bagian paling atas) — client minta animasinya dihapus, bukan diperbaiki.
> Bagian ini disimpan sebagai catatan temuan, karena isinya menjelaskan jebakan
> teknis yang tetap berlaku (sticky, cetak, modal) kalau nanti ada efek serupa lagi.

Client minta animasi fade in/fade out **semua isi di section module** diperbaiki
(khusus isi module — **bukan** login/landing page). Sistemnya sudah ada sejak commit
`304ffc7` (`static/js/blims-reveal.js` + blok `.blv*` di `blims.css`), tapi hasil
pemeriksaan 82 halaman module menemukan **empat cacat nyata**, bukan sekadar selera.

### 1. Zona mati 12% di bawah layar — kartu terlihat tapi transparan permanen
Observer lama: satu `IntersectionObserver` dengan `rootMargin: '0px 0px -12% 0px'`.
Artinya pita setinggi 12% layar (**114px** pada layar 950px) di bagian bawah viewport
**tidak pernah** memicu reveal. Kartu yang jelas ada di layar tetap `opacity:0` —
terlihat seperti area kosong / gagal render — dan **tidak akan pernah muncul** selama
halaman tidak bisa di-scroll lebih jauh.

Terbukti pada: `/blims/laboratory/modules` (**4 kartu**), `/blims/qms` (2),
`/blims/media` (1).

Perbaikan: ambang masuk & keluar **dipisah** (histeresis, dua observer).
- MASUK `rootMargin: '0px'` → 1px menyentuh viewport sudah cukup. Secara konstruksi
  tidak mungkin lagi ada elemen terlihat-tapi-transparan.
- KELUAR `rootMargin: '30% 0px 30% 0px'` → baru fade out setelah benar-benar jauh di
  luar layar. Efek sampingnya isi tidak lagi berkedip saat scroll bolak-balik di ambang.

### 2. Cakupan tidak merata — 7 halaman tanpa animasi sama sekali
Pemilihan elemen hanya lewat pola nama class `-card/-kpi/-panel/-stat/-widget/-tile/-box`,
**dan menolak apa pun di dalam `<form>`**. Akibatnya halaman yang isinya tidak memakai
pola nama itu tidak dapat animasi apa pun, jadi terasa setengah jadi:
Register, Reporting, Trending, Contact Person, Lab Management, Lab Layout.

Perbaikan: **anak langsung `.xl-body`** ikut jadi kandidat (pembungkus isi yang ada di
SETIAP halaman module — `.xl-filter` / `.xl-grid` / `.xl-actions` / `.xl-formgrid` /
`.xl-trend` / `.xl-plan` / …), dipakai hanya kalau di dalamnya belum ada kartu bernama
pola. Larangan "di dalam `<form>`" dicabut — yang dilarang cukup isi `<table>` dan
kontrol form itu sendiri.

Hasil: halaman tanpa animasi **7 → 0**. Register 0→6, Reporting 0→3, Trending 0→2,
Contact Person 0→3, Lab Management 0→3, Lab Layout 0→3, Result Entry/Validation/
Reception/Preparation 1→3.

### 3. Kartu tercetak KOSONG
`.blv { opacity:0 }` tidak punya pasangan `@media print`, dan halaman cetak tidak pernah
di-scroll sehingga IntersectionObserver tidak pernah memunculkannya. **6 dari 16 kartu
dashboard QMS tercetak kosong.** Ditambah blok `@media print` + handler `beforeprint`.

### 4. Modal muncul kosong dulu
Kartu di dalam `.xl-modal-bg` ikut ditandai `.blv`, jadi tiap dialog dibuka isinya kosong
lalu fade in ±0.5 detik (terukur: 0.35 → 1.00 dalam 500ms). Isi `.xl-modal-bg` (juga
`.xl-side` / `.xl-topbar`) sekarang dikecualikan.

### Sticky jadi lebih aman dari sebelumnya
Dulu **hanya** elemen yang membungkus `<table>` yang ditahan di opacity-only. Padahal
`.xl-quick, .xl-actions, .xl-filter` **sendiri `position: sticky`** (`blims.css` ~351) —
`transform` pada elemen sticky membuatnya lepas. Sekarang elemen yang dirinya
sticky/fixed, **atau** membungkus elemen sticky, otomatis turun ke opacity-only juga.
`MutationObserver` kini ikut menurunkan elemen yang belakangan diisi elemen sticky
(dulu cuma `<table>`).

### Tampilan geraknya (selera, tapi ada alasannya)
- `blur(3px)` **dihapus** — pada panel padat teks/angka bikin huruf tampak berbayang
  selama transisi, dan memaksa repaint area besar tiap frame.
- `scale(.94)` **dihapus** — menskala teks bikin rendering sub-pixel goyang.
- Jarak `46px → 34px`, durasi `0.72s → 0.52s` (yang lama terasa lambat untuk halaman
  kerja yang sering di-scroll).
- Stagger (`transition-delay`) sekarang **hanya saat MASUK** — dulu berlaku saat keluar
  juga, jadi kartu hilang tidak beraturan dan terasa nyangkut saat scroll balik.
  Caranya: delay dipindah ke selector `.blv.bdN.in`, bukan `.blv.bdN`.
- `will-change` tidak lagi terpasang permanen di setiap kartu (dulu memaksa browser
  menahan belasan layer GPU terus-menerus) — hanya di `.blv-fx:not(.in)`.

### Jaring pengaman baru
- `focusin` memunculkan elemen **seketika** — supaya user tidak pernah mengetik di field
  yang sedang transparan (diuji: opacity 0.00 → 1.00 setelah fokus, di 3 halaman).
- Anchor `#id` (`hashchange` + saat load) ikut dimunculkan.

### Verifikasi (Puppeteer, 82 halaman module, dijalankan sebelum & sesudah deploy)
- Elemen terlihat-tapi-transparan: **7 → 0**.
- Halaman tanpa animasi: **7 → 0** (sisa hanya `/blims/modules-select`, yang memang
  tidak memuat `blims-reveal.js` — punya animasi carousel sendiri).
- Error JS: 0.
- Cetak: 0/16, 0/11, 0/3 kartu tersembunyi (sebelumnya 6/16).
- **Sticky thead + `.xl-filter`/`.xl-actions` di Result Entry, Validation, Approval:
  posisi setelah scroll IDENTIK dengan produksi**, tidak ada ancestor ber-`transform`/
  `filter`.
- **Posisi & ukuran elemen kunci identik dengan produksi** (uji `layoutcmp` di 5 halaman:
  layout tidak bergeser sama sekali).
- `prefers-reduced-motion`: 0 elemen tersembunyi.
- Fade out & fade in balik saat scroll: masih bekerja (1 → 0 → 1).

### Login page TIDAK tersentuh
`landing.html` hanya memuat `landing.css` dan **tidak** memuat `blims.css` maupun
`blims-reveal.js`; sistem reveal-nya sendiri (`.rv` di `landing.js`). Sudah diperiksa,
bukan diasumsikan.

### Yang TIDAK diubah (sengaja)
- `/blims/modules-select` — halaman pemilih module punya carousel + efek hover sendiri,
  tidak memuat `blims-reveal.js`. Kalau client ternyata juga ingin halaman ini disamakan,
  itu pekerjaan terpisah.
- Efek hover (sorotan cursor/tilt) tetap **tidak ada** di isi module — itu keputusan
  client di commit `304ffc7`, tidak dihidupkan lagi.

---

## RESTRUKTURISASI URL: Laboratory Data pindah ke `/blims/laboratory`, `/blims` jadi pintu depan, HR keluar total dari Laboratory Data — SELESAI (3 Agu 2026, commit `3ac2940` + `412e9ca`, sudah di-push)

**Masalahnya**: Laboratory Data menempati **akar** `/blims`, sementara semua module lain
punya foldernya sendiri (`/blims/qms`, `/blims/mps`, `/blims/inv`, `/blims/mnt`,
`/blims/env`, `/blims/library`). Laboratory Data jadi terlihat sebagai **induk** module
lain, padahal sejajar. Client: *"kayak ga setara, harusnya mereka kan sama-sama section
module"*.

### Struktur sekarang

| Alamat | Isi |
|---|---|
| `/blims` | **pintu depan** — belum login: halaman login; sudah login: Pilih Module |
| `/blims/laboratory` | Laboratory Data (dashboard) |
| `/blims/laboratory/register`, `/result-entry`, `/shift-report`, … | halaman Laboratory Data |
| `/blims/qms`, `/mps`, `/inv`, `/mnt`, `/env`, `/library` | tidak berubah |
| `/blims/account`, `/blims/modules-select`, `/blims/media*` | tetap di akar (bersama/lintas module) |

**`/blims` sengaja mengarah ke Module Selection, BUKAN langsung ke `/login`.** `/login`
tidak diizinkan bagi pengguna yang **sudah** login (`BlimsOnlyFilter.ANONYMOUS_ALLOWED`),
dan filter itu melempar semua request tak diizinkan **kembali ke `/blims`** — mengarahkan
langsung ke `/login` akan membuat pengguna yang sudah login **terjebak putaran tanpa
henti**. Lewat Module Selection, Spring Security sendiri yang melempar pengguna yang belum
login ke halaman login, jadi hasilnya tetap seperti yang diminta (dibuktikan: belum login
→ `/blims` → 302 → `/login` → 200).

### Cara pemindahannya (dan kenapa begitu)

`@RequestMapping` **tingkat-kelas di `BlimsController` DIHAPUS**, diganti path absolut per
metode. Alasannya: sebagian rute di kelas itu adalah halaman **bersama lintas module** —
`/blims/account` ditaut dari topbar **semua** module (8 berkas) — sehingga tidak boleh ikut
pindah ke bawah `/blims/laboratory`. Dengan path absolut, tiap metode ditentukan
sendiri-sendiri **tanpa memindahkan kode antar kelas** (risiko paling rendah).

`/blims/notifications` **ikut pindah** karena hanya dipakai Laboratory Data — QMS punya
rute notifikasinya sendiri (`/blims/qms/notifications`), module lain tidak menautkannya.

**Cakupan**: 66 anotasi mapping, 69 `redirect:` Java, 284 baris di 36 template, 65 URL
hardcoded di JavaScript inline, plus penjaga open-redirect `safeBack()` yang memeriksa
awalan `"/blims/"` — kalau itu tidak ikut diperbarui, penjaganya akan menerima URL module
lain.

**Diverifikasi tidak ada yang tergantikan berlebihan**: 0 kemunculan
`/blims/laboratory/{modules-select, account, media, qms, mps, inv, library, laboratory}`.

### Alamat lama tetap hidup (`BlimsLegacyRedirectController`)

Tanpa ini setiap bookmark / tautan tersebar / tab yang masih terbuka milik staf lab
langsung mati 404. Segmen didaftar **satu per satu**, bukan pola sapu-jagat `/blims/**` —
pola itu akan ikut menangkap module lain dan halaman akar bersama. `/blims/access/hr`
diarahkan ke `/blims/media/hr`, bukan ke Laboratory Data. **Hanya GET** yang dialihkan;
POST sengaja tidak (mengalihkan POST kehilangan body-nya dan berpotensi menyimpan data
setengah jadi tanpa disadari). Kelas ini **sementara** — boleh dihapus utuh kalau tautan
lama sudah tidak beredar.

### Data Karyawan (HR) benar-benar keluar dari Laboratory Data

Gelombang sebelumnya baru memindahkan **menunya**; halamannya sendiri masih merender
`~{blims/layout :: shell}` — topbar module Laboratory Data — sehingga data kepegawaian
tetap terlihat seolah bagian module laboratorium. Sekarang URL-nya **`/blims/media/hr`**
dan tampilannya memakai layout Media Center.

Dibuat **`blims/mc-layout.html`** (fragment `head`/`styles`/`shell`) karena CSS + header
Media Center sebelumnya ditulis **inline di `media-center.html`**, sehingga halaman HR
tidak punya cara memakainya tanpa menyalin. Kedua halaman kini memakai layout yang sama
(pola `lib-layout`/`mnt-layout`), dengan nav untuk berpindah antara *Foto, News & Report*
dan *Data Karyawan (HR)*. Diverifikasi: `.ld-head` (topbar Lab Data) **tidak ada**,
`.mc-head` ada, nav aktif = "Data Karyawan (HR)".

### Catatan

- **`app.login-success-url`** di `/home/alfian/labcore/application.properties` sudah
  bernilai `/blims/modules-select` — **tidak perlu diubah**. (Kalau suatu saat bernilai
  `/blims`, itu juga tetap benar karena `/blims` sekarang punya handler lagi.)
- `BlimsOnlyFilter` tetap melempar ke `/blims`; aman karena alamat itu ada handler-nya.
- Verifikasi: **98 cek Puppeteer, 0 gagal** (4 suite) + uji rute manual seluruh module.

---

## Menu admin-only, HR pindah ke Media Center, foto card Media Center, Procedure dirombak, kontrol form diseragamkan — SELESAI (3 Agu 2026, commit `06a7992`→`0e1aa87`, sudah di-push)

Enam permintaan sekaligus. Diverifikasi Puppeteer **98 cek total, 0 gagal**
(30 alur baru + 43 + 9 + 16 regresi dari gelombang sebelumnya).

### 1. Menu khusus admin disembunyikan dari non-admin

`navMenu()` sekarang menyaring submenu berdasarkan peran: **LDAP Directory** dan
**Master Parameter** hanya muncul untuk ROLE_ADMIN. Halamannya sendiri **memang sudah
menolak non-admin sejak awal** (`BlimsLdapStatusController` & `BlimsParamAdminController`
mengembalikan `redirect:/blims`) — jadi ini bukan kontrol keamanan baru, cuma
menghilangkan menu yang kalau diklik pasti ditolak. Keamanan tetap di controller.

Peran dibaca lewat `SecurityContextHolder` **di dalam** `navMenu()`, bukan lewat atribut
model: fragment `layout.html :: shell(active)` dipakai puluhan handler di banyak
controller, dan menambah `model.addAttribute("isAdmin", ...)` di semua tempat itu berarti
satu handler yang terlupa langsung membuat menunya salah secara senyap.

Dibuktikan dengan login `analyst1` sungguhan: ketiga menu hilang, 17 menu kerja lain
tetap ada, DAN akses langsung lewat URL tetap ditolak (bukan cuma disembunyikan).

### 2. Data Karyawan (HR) pindah dari Laboratory Data ke Media Center

Data kepegawaian bukan data laboratorium. Entri dihapus dari nav Laboratory Data dan
dipasang sebagai kartu tersendiri di Media Center (module yang memang admin-only).
Rute `/blims/access/hr` tidak berubah dan tetap ROLE_ADMIN. Di `BlimsSiteIndex` entrinya
pindah ke grup "Media Center" (`adminOnly=true`), plus ditambah entri **"Foto & Media
Situs"** yang ternyata selama ini belum terdaftar di pencarian global.
Halaman HR diberi tautan **"Kembali ke Media Center"** — tanpa itu halamannya jadi yatim
(topbar Laboratory Data tapi menunya sudah tidak ada di situ).

### 3. Card Media Center akhirnya punya foto

Sebelumnya satu-satunya card tanpa foto (gradient + ikon SVG), jadi terlihat beda sendiri
di antara 7 card lain. Sekarang jadi **slot media penuh** (`mod-media-center`) sehingga
admin bisa menggantinya lewat Media Center seperti 19 slot lainnya.

Foto default-nya **kolase dari foto milik situs ini sendiri** — pas, karena modul inilah
yang mengelolanya. Ketiga foto sengaja dipilih yang **terbukti foto ASLI PT Badak**
(aerial kilang, ruang kontrol, analis lab ber-badge Badak). `report-cover.webp` dan
`about-lab.webp` sempat diperiksa satu per satu dan ternyata **foto stok generik**
(formulir pajak AS dan ruang operasi rumah sakit), jadi tidak dipakai.

### 4. Halaman Procedure dirombak

Dulu cuma deretan tombol seragam, dan penjelasan tiap modul **sembunyi di dalam popup** —
tidak ada yang bisa dibaca tanpa mengklik satu per satu, dan modul yang sudah jalan tidak
bisa dibedakan dari yang masih rencana.

Sekarang 14 kartu dengan ikon berwarna, deskripsi ditampilkan langsung, dan status
ditandai jujur: **Tersedia** (7) untuk yang benar-benar punya halaman, **Belum Tersedia**
untuk yang masih rencana. Tiga entri yang ternyata **sudah dibangun sebagai module
tersendiri** (CAPA & Controlled Documents di QMS, kalibrasi alat di Maintenance) diberi
penanda "Lihat di QMS/Maintenance" + catatan kaki yang menjelaskan kenapa — bukan
dibiarkan seolah belum ada.

### 5. Kontrol form diseragamkan di SELURUH BLIMS

**Akar masalahnya ketemu, bukan ditambal per halaman.** Dari **253 `<select>`** di
aplikasi ini: **115 tidak punya kelas sama sekali**, dan **129 memakai `class="xl-field"`
LANGSUNG pada `<select>`** — padahal `.xl-field` adalah kelas **pembungkus**
(`display:flex`, blims.css:219) dan yang menata kontrolnya adalah selector turunan
`.xl-field select`. Dipasang di elemennya sendiri, **tidak ada border/radius/padding/font
yang kena sama sekali**. Itulah sebab dropdown seperti "Semua Akreditasi"/"Semua Status"
tampil sebagai kotak mentah bawaan sistem operasi.

Ditambahkan aturan dasar di `blims.css` untuk `select`, input tanggal/waktu/berkas,
checkbox/radio, dan tombol tanpa kelas — plus **panah dropdown digambar sendiri**
(`appearance:none` + SVG data-URI) supaya seragam lintas OS.

**Specificity sengaja dijaga rendah (0,1,1)** supaya aturan modul yang sudah ada tetap
menang — khususnya kotak pencarian yang **memang disengaja tanpa border**
(`.mps-search input`, `.qms-search input`, `.env-search input`, `.lib-search input`).
Karena itu `<input>` teks umum **TIDAK** disapu; yang disapu hanya jenis kontrol yang
tidak pernah sengaja dibuat polos. Tombol memakai `:not([class])` supaya tombol yang
sudah punya kelas sendiri tidak pernah tersentuh. Diverifikasi: dropdown QMS dapat
border+radius+caret, dan kotak cari MPS **tetap** `border-style:none`.

Sekalian diperbaiki:
- `.xl-flt` (register.html) dulu `#cfcfcf` radius 4px — off-theme, diselaraskan.
- **`.ei`** — kelas yang dipakai di form Add/Edit Substance/Batch tapi **tidak punya
  definisi CSS sama sekali di seluruh proyek**, akhirnya diberi gaya.
- **`.qms-btn` tidak pernah set `text-decoration:none`** padahal dipakai juga pada `<a>`
  (tombol "Reset" di ~30 halaman filter QMS), jadi tombolnya bergaris bawah seperti link.
  Empat module lain (`.mps-btn`/`.mnt-btn`/`.env-btn`/`.lib-btn`) sudah punya aturan itu
  sejak awal — QMS satu-satunya yang terlewat.

### 6. Library Soft File kosong — BUKAN bug, dan sekarang ada petunjuknya

Soft File kosong itu **memang disengaja** (`BlimsLibraryController` baris 60-61: koleksi
milik client, tidak ada satu baris contoh pun dibuat sendiri; tidak ada seeder untuk
`LIB_FILE`/`LIB_BOOK`/`LIB_CATEGORY`). Dokumen **Akta/SK/TDP** yang dicari client memang
ADA di aplikasi — tapi di module **QMS** (`QMS_DOC` + `QMS_DOCVER`, rute
`/blims/qms/p/akta-sk`, di-seed `BlimsQmsDocSeeder` dengan 4 dokumen legal termasuk Akta
Pendirian 1974) — **bukan** di Library. Empty-state Library sekarang menunjuk ke sana.
**Tidak ada dokumen yang diduplikasi antar module.**

### Jebakan baru yang tercatat

- **`<style th:replace="...">` membuang isinya.** CSS yang ditulis di dalam elemen ber-
  `th:replace` hilang senyap karena seluruh elemen diganti fragment. Harus blok `<style>`
  terpisah. (Tertangkap saat menambah CSS di `library-files.html`.)
- **`.xl-field` adalah pembungkus, bukan kelas kontrol** — lihat bagian 5 di atas.
- Puppeteer: `borderTopWidth` terbaca **pecahan piksel** (`0.847458px`, bukan `1px`)
  karena devicePixelRatio — bandingkan sebagai angka, jangan cocokkan string `"1px"`.
- `page.goto('/logout')` lalu login lagi di context yang sama bisa **menggantung 30 detik**;
  pakai `browser.createBrowserContext()` terpisah per pengguna.

---

## Shift Report (halaman BARU) + perbaikan pemilih Parameter/Substance/Submitter — SELESAI (3 Agu 2026, commit `2964551`→`3b3595f`, sudah di-push)

Tiga permintaan sekaligus. Semua diverifikasi end-to-end dengan Puppeteer
(**68 cek, 0 gagal**: 43 alur utama + 9 handover + 16 data-nyata & regresi 22 halaman).

### 1. Shift Report — `Laboratory > Shift Report`, `/blims/shift-report`

`BlimsShiftReportController` + `shift-report.html` + `shift-report-detail.html`.
Ringkasan operasional per shift Morning/Evening/Night untuk satu tanggal, plus halaman
detail per shift berisi seluruh hasil analisa + catatan serah-terima (handover).

**Semua angka dari data yang sudah ada — tidak ada satu pun nilai contoh:**

| Yang ditampilkan | Sumbernya |
|---|---|
| sample milik shift | `dateOfSampling` + `timeSampled` (fallback `registeredAt`) |
| hasil analisa shift | `BlimsSampleTest.enteredAt` |
| batas on/off-spec | master `TEST` `num1`/`num2`/`c4` — **sumber yang sama persis** dengan halaman Approval & Report, bukan logika kedua |
| supervisor & personel | roster MPS (`MPS_SCHED` kode P/S/M per tanggal) + `MPS_PERSON` c1 jabatan / c3 crew / c5 unit / c6 atasan |

- Kode shift **P/S/M sengaja disamakan dengan roster MPS** yang sudah dipakai, supaya satu
  tanggal cuma punya satu kebenaran soal siapa bertugas di shift mana. Batas jamnya
  (07:00/15:00/23:00) **ditampilkan di halaman** — kalau ternyata beda dengan praktik
  lapangan, langsung kelihatan dan cukup dikoreksi di satu konstanta `SHIFTS`.
- **Downtime & instrument health sengaja TIDAK ada** (client eksplisit tidak perlu).
- Catatan handover disimpan di `blims_master_item` modul `SHIFT_HANDOVER`
  (`code` = `yyyy-MM-dd|KODE`, c1 kode shift, c2 penulis, c3 waktu, description isi) —
  tanpa tabel baru, tanpa satu baris data contoh.
- Tautan **dua arah ke Main Dashboard** (rail Quick Tools → Shift Report, dan tombol
  Main Dashboard di halaman shift report). Terdaftar juga di `BlimsSiteIndex`
  (pencarian global Library) dan di nav `laboratory` `BlimsController.NAV_MENU`.

**Keputusan yang sengaja diambil supaya angka tidak menyesatkan:**
- **On Time Completion** hanya menilai sample yang punya Target Completion **dan** seluruh
  parameternya sudah diisi. Kalau belum ada yang bisa dinilai → tampil `—`, **bukan 0%**
  (0% berarti "semua telat" — klaim yang berbeda). Rasionya ditulis: `On Time Completion (n/m)`.
- Parameter yang belum punya batas spec dihitung terpisah sebagai **"Tanpa Batas Spec"**,
  tidak dipaksa masuk on-spec.
- Kalau tidak ada personel berjabatan Supervisor di roster hari itu, dipakai kolom
  **atasan** (hasil sync Oracle HR) **dan halaman menandai asalnya**, supaya tidak terbaca
  seolah orangnya memang terjadwal di shift itu.

**Dua bug ditemukan saat verifikasi dengan data sungguhan, bukan lewat baca kode:**
1. **Angka KPI tidak rekonsiliasi** (commit `b9e3923`) — 17 Jul 2026 menampilkan
   "8 hasil" tapi rinciannya 4 off + 10 on + 4 tanpa = 18. Penyebabnya dua rentang waktu
   berbeda di satu halaman: ringkasan per shift memakai gabungan P+S+M (07:00 → 07:00
   besok) sementara rekap spec memakai kalender 00:00–24:00; hasil yang dimasukkan pukul
   00:00–07:00 masuk kalender hari ini tapi secara shift milik Night **kemarin**.
   Sekarang keduanya memakai rentang yang sama dan rentangnya **ditulis di halaman**.
   Dibuktikan cocok di 5 tanggal (12/14/16/17 Jul + 3 Agu).
2. **Catatan handover kosong meninggalkan baris hantu** (commit `2a82e92`) — barisnya tetap
   memunculkan "Terakhir disimpan … oleh …" padahal isinya sudah tidak ada. Sekarang
   mengosongkan catatan **menghapus** barisnya. (Ini juga yang membuat data uji `UJI`
   bisa dibersihkan tuntas — dibuktikan bersih setelah tes.)

### 2. Pemilih Parameter (Register Sample) — dulu tidak ada tanda apa pun mana yang terpilih

Checkbox polos diganti kartu ber-status: border + latar teal + tanda centang saat dipilih,
plus tombol **Pilih Semua / Kosongkan** (menghormati hasil pencarian yang sedang aktif) dan
penghitung "N dipilih dari M". "Others parameter" jadi `<details>` yang rapi.

**Bug nyata yang ikut diperbaiki**: `xlLoadParams()` dan `xlLoadSubstance()` punya
**renderer sendiri-sendiri dengan markup berbeda** — yang satu bahkan tanpa indikator
terpilih sama sekali — jadi tampilannya berubah-ubah tergantung jalur mana yang kebetulan
dipakai. Sekarang keduanya memakai `xlpRender()` yang sama, dan nilai dari server
di-escape (`xlpEsc`) sebelum masuk `innerHTML`.

**Status terpilih digerakkan kelas `.on` lewat JS, BUKAN mengandalkan CSS `:has()`** —
belum ada satu pun `:has()` di codebase ini, jadi `:has()` cuma dipasang sebagai pelengkap.

### 3. Pemilih Substance / Submitter / Batch — diselaraskan ke tema BLIMS

Masih memakai biru lama `#1f6fb2` / `#153f6b` padahal seluruh aplikasi sudah teal. Diganti
ke token tema, header tabel jadi **sticky**, baris terpilih diberi tanda centang + bar teal,
dan ditambah **kotak pratinjau "Terpilih"** di panel samping — sebelumnya user harus menebak
apakah kliknya sudah kena sebelum menekan Select. Ditambah **Escape** untuk menutup dan
fokus otomatis ke kotak filter.

### Jebakan baru yang tercatat dari sesi ini

- **`.xl-legend` itu `display:flex`** (blims.css:178) — dirancang untuk deretan lencana
  kecil. Dipakai untuk paragraf, setiap `<b>`/`<span>` di dalamnya berubah jadi kolom flex
  dan kalimatnya **pecah berantakan**. Untuk prosa pakai kelas sendiri (`.shr-legend`).
  Ketahuan dari screenshot, bukan dari kode.
- **Membaca `getComputedStyle` tepat setelah ganti class = false-negative** kalau ada
  `transition` — nilainya masih warna AWAL. Terbukti: 0ms teal → 60ms `rgb(193,227,223)`
  → 260ms putih. Beri jeda melebihi durasi transisi sebelum assert.
- Ikon yang **tidak ada** di registry `blims-icons.js` dan sempat mau dipakai:
  `dashboard`, `help_outline`, `wb_sunny`, `nights_stay`, `dark_mode`, `light_mode`,
  `swap_horiz`, `pending`, `bar_chart`, `trending_up`, `done_all`, `clear`.
  Penggantinya: `home`, `help`, `sync_alt`, `hourglass_top`, `analytics`, `insights`,
  `check`, `close`. **Selalu grep dulu sebelum memakai nama ikon.**
- URL modul Inventory adalah **`/blims/inv`**, bukan `/blims/inventory` (yang tidak pernah ada).

### Catatan pra-ada yang TIDAK diperbaiki (di luar cakupan, tidak disentuh)

- `/blims/qms` punya 1 elemen ikon (`description`) yang tidak pernah diproses shim karena
  elemennya **tersembunyi** (`offsetParent: null`). Ikonnya sendiri ADA di registry dan
  tidak terlihat user — bukan berasal dari perubahan ini (tidak ada berkas QMS yang disentuh).
- Ikon `pending_actions` di `dashboard.html` **tidak ada di registry** sehingga merender
  grafik fallback. Sudah ada sebelum sesi ini; dibiarkan supaya perubahan tetap terbatas
  pada yang diminta.

---

## Revisi: judul Module Selection dipolos-kan, latar Neural Noise diperkaya ("kurang mewah") — SELESAI (31 Jul 2026, commit `29fb874`)

Dua koreksi cepat setelah entri di bawah ini live: (1) client minta efek judul
"Laboratory Information Management System" (sapuan gradient + glow berdenyut)
DIHAPUS total; (2) di tengah sesi yang sama, client menilai latar Neural Noise
"kurang mewah".

- **Judul jadi polos**: `.ms-title` sekarang cuma teks putih statis (`color:#fff`),
  seluruh `background:linear-gradient(...)` + `background-clip:text` + 2 `@keyframes`
  (`msTitleSweep`, `msTitleBreathe`) dibuang, termasuk aturan reduced-motion yang jadi
  tidak relevan lagi (`.ms-title{animation:none}` di media query lama ikut dibersihkan,
  bukan dibiarkan jadi kode mati).
- **Latar diperkaya**: palet shader dipertajam (hijau dasar nyaris hitam untuk rentang
  kontras lebih dalam, teal lebih jenuh), ditambah warna "cGlow" (cyan-putih) yang HANYA
  muncul di puncak noise lewat `smoothstep(0.87,0.99,n)` -- efek kilau/sheen di
  titik-titik tertentu, bukan wash rata, plus lapisan sparkle halus (noise frekuensi
  tinggi dikalikan mask zona terang) supaya tidak mengotori area gelap. Bentuk alur
  dibesarkan (warp .55->.75, skala dasar 1.15->1.0) supaya terasa mengalir anggun ala
  sutra, bukan ramai/berisik. Opacity kanvas dinaikkan .38->.52, vignette area judul
  ikut digelapkan (.82->.72) untuk mengimbangi supaya kontras teks tetap terjaga.
  Fallback CSS statis (no-WebGL & reduced-motion) disamakan intensitasnya.
- Diverifikasi: computed style judul (`animationName:none`, `filter:none`,
  `backgroundClip:border-box`, warna putih polos) dan screenshot visual — latar terasa
  jauh lebih berkedalaman/kontras dengan kilau di beberapa titik, teks & card tetap
  sangat terbaca. WebGL/animasi/carousel/fallback semua dites ulang: masih berfungsi
  penuh (2 screenshot 1.5 detik tetap berbeda = animasi sungguhan jalan). Sweep 20+
  halaman: 0 error, 0 overflow.

---

## Latar "Neural Noise" WebGL di Module Selection + 26 commit lama akhirnya di-push ke Gitea — SELESAI (31 Jul 2026, commit `a4bd920`)

Dua hal: (1) client minta latar animasi bergaya "Neural Noise" (referensi
OpenBackgrounds) di halaman Module Selection, warna disesuaikan tema hijau
gelap/teal/cyan; (2) baru ketahuan **26 commit dari sesi-sesi sebelumnya belum pernah
di-push ke remote Gitea** (`origin` di `/home/alfian/blims-live` sudah lama terkonfigurasi
ke `gitea.badaklng.com`, tapi kerja sebelumnya cuma commit lokal) — semua langsung
di-push sebelum lanjut kerja, dan mulai sesi ini setiap commit akan langsung di-push juga.

**Neural Noise WebGL** (`ms-noise-bg.js` baru, `modules-select.html`):
- Canvas WebGL ditaruh sebagai child di dalam `<div class="ms-bg">` yang sebelumnya
  kosong (cuma dipakai untuk `::before` glow radial dan `::after` dot-grid) -- urutan
  dokumen membuatnya terlukis PAS DI ANTARA keduanya: glow radial di paling bawah, noise
  di tengah, dot-grid tetap di atas. Layout/teks/card/carousel/fungsi lama semuanya
  TIDAK disentuh sama sekali.
- Shader: simplex noise 2D (Ashima/Gustavson, baku dipakai luas) + fbm 3 oktaf + domain
  warp tipis untuk gerakan organik, dipetakan ke palet situs (hijau gelap dasar → teal →
  cyan lembut di puncak noise) -- SEMUA warna sengaja gelap/lembut, opacity canvas cuma
  .38, plus vignette di area judul/card supaya kontras teks tetap terjaga
  ("tidak terlalu terang, tidak mengganggu keterbacaan" -- persis permintaan).
- **Ringan by design** (permintaan eksplisit "jangan lag/patah-patah"): fbm cuma 3
  oktaf (bukan 5+), resolusi render internal DIKECILKAN ke 0.6x lalu dibesarkan lewat
  CSS (shader per-piksel jauh lebih murah, hasil sedikit lembut malah cocok untuk
  noise), devicePixelRatio dibatasi maks 1.5, animasi DIJEDA TOTAL saat tab
  disembunyikan (`visibilitychange`) dan saat WebGL context loss, evolusi waktu lambat
  (`u_time * 0.09`) supaya "halus" bukan ramai.
- **Fallback statis** kalau WebGL tidak tersedia ATAU `prefers-reduced-motion: reduce`
  aktif -- kelas `.fallback` (CSS gradient statis, palet sama persis) dipasang, TIDAK
  ADA rAF loop ataupun kerja WebGL apa pun yang jalan (dikonfirmasi: `canvas.width`
  tetap default 300, artinya `resize()`/setup WebGL memang tidak pernah dipanggil).
- Diverifikasi Puppeteer: WebGL context aktif + 2 screenshot berjarak 1.5 detik BERBEDA
  (animasi sungguhan berjalan, bukan gambar beku) + resolusi internal 864×540 vs
  tampil 1440×900 = rasio 0.6 tepat sesuai desain. Kasus no-WebGL (mock
  `getContext` gagal) dan reduced-motion masing-masing dites terpisah: keduanya benar
  jatuh ke `.fallback`, 0 error. Carousel drag/klik/navigasi Next masih berfungsi
  penuh (pointer-events:none di canvas + z-index sudah benar dari awal). Screenshot
  visual dicek langsung: judul & card tetap sangat terbaca, animasi terasa mengalir
  halus dan gelap, tidak norak. Sweep 20+ halaman lain: 0 error, 0 overflow.

---

## Semua foto card module & halaman login bisa diganti admin lewat Media Center — SELESAI (31 Jul 2026, commit `02f2df1`)

Permintaan client: semua foto/media statis yang dipakai di kartu Module Selection dan
halaman login (bukan cuma News/Annual Report yang sudah bisa diedit sejak awal) supaya
bisa diganti/diedit admin lewat Media Center.

- **19 "slot" foto diinventarisasi** dari markup nyata (bukan ditebak) -- 7 kartu module
  (`mod-laboratory-data` dst.), 8 foto halaman login (hero slide ×3, foto Tentang Kami,
  latar Visi & Misi ×2, latar section Annual Report, sampul Annual Report), dan 4 foto
  Fasilitas Laboratorium (Wet/LNG/Gas/Oil). **Logo perusahaan SENGAJA dikecualikan** --
  itu identitas merek dipakai di puluhan tempat lain di luar login/module-selection,
  bukan "media konten" seperti yang dimaksud client.
- **`GET /blims/media-slot/{key}` baru** (publik, tanpa login -- perlu untuk halaman
  login pra-login): selalu mengembalikan sesuatu -- foto unggahan admin kalau ada
  (`blims_master_item` module `MEDIA_SLOT`, disimpan di
  `~/labcore/uploads/blims/media/slots/`), kalau tidak jatuh ke berkas default bawaan
  aplikasi lewat `ClassPathResource`. Ditambahkan ke `permitAll` di `SecurityConfig`
  bersama `/blims/media-file/**` yang sudah ada.
- **`BlimsLandingData.modules()`/`labAreas()` diubah**: field `image` sekarang berisi
  URL `/blims/media-slot/{key}` langsung (bukan nama file statis) -- `landing.html` dan
  `modules-select.html` tinggal render `${a.image}`/`${m.image}` apa adanya, tidak perlu
  tahu apakah sedang pakai foto kustom atau default.
- **Section baru "Foto & Media Situs" di Media Center**, dikelompokkan per konteks (Card
  Module Selection / Halaman Login / Fasilitas Laboratorium), tiap baris: thumbnail,
  badge Default/Kustom, tombol Ganti Foto (upload), dan tombol Kembalikan Default
  (hanya muncul kalau sedang kustom).
- **2 bug ikon lama ditemukan & diperbaiki sekalian** (bukan dari perubahan ini, sudah
  ada sejak Media Center pertama dibangun): `campaign` (header News) dan `image`
  (placeholder thumbnail News tanpa gambar) ternyata TIDAK ADA di registry SVG
  `blims-icons.js` -- diganti `forum` dan `grid_view` yang dikonfirmasi ada.
- **Verifikasi ketemu bug tes, bukan bug aplikasi**: siklus unggah→cek→kembalikan
  sempat terlihat "reset tidak jalan" (foto tetap 69 byte, bukan kembali ke 70202 byte
  aslinya) -- ternyata bukan bug `slotReset()`, tapi HTTP cache browser sendiri
  (`Cache-Control: max-age=3600` pada slot kustom) membuat `fetch()` di script tes
  membaca cache lama, bukan permintaan baru. Dibuktikan lewat `curl` langsung (tanpa
  cache) yang langsung menunjukkan 70202 byte (sudah benar), lalu dikonfirmasi ulang
  dengan Puppeteer `setCacheEnabled(false)` + `cache:'no-store'` — badge "Default",
  gambar di kartu Module Selection termuat sempurna (700×410, bukan gambar uji 1×1).
- Diverifikasi: 19 slot resolve HTTP 200 dengan ukuran identik berkas default (baik
  logged-out untuk halaman login maupun logged-in untuk Module Selection), 0 gambar
  patah di kedua halaman, section Media Center menampilkan 19 baris (7+8+4) semuanya
  berstatus Default di awal, siklus unggah→verifikasi→kembalikan-default untuk satu
  slot sungguhan berhasil tanpa sisa data uji. Sweep 20+ halaman: 0 error, 0 overflow.

---

## Saran pencarian langsung sambil mengetik (autocomplete) di Library — SELESAI (31 Jul 2026, commit `559ca2f` + `3f1e28d`)

Susulan dari pencarian global (entri di bawah): client ingin dropdown SARAN muncul
sambil mengetik (bukan cuma hasil setelah tekan Enter), contoh diberikan persis: ketik
"a" lalu ada "Akta" dan "Annual Report" muncul.

- **`GET /blims/library/api/suggest?q=...` baru** (`BlimsLibraryController`, JSON via
  `@ResponseBody`) -- gabungan maks 5 halaman/fitur (`BlimsSiteIndex`) + 3 buku + 2 soft
  file per query, supaya dropdown tetap ringkas. Pola `fetch(...).json()` ini sudah ada
  presedennya di app (`xlShowDetail` di `layout.html` untuk detail sample), jadi bukan
  pola baru yang asing di codebase ini.
- **Dropdown di `.lib-searchbig`** (`library-dashboard.html` + CSS baru di
  `lib-layout.html`): input diketik → debounce 180ms → fetch → render daftar dengan
  ikon+judul+sub-label. Dukung panah atas/bawah + Enter untuk navigasi via keyboard,
  Escape/klik-di-luar/blur untuk menutup. Isi teks lewat `textContent` (bukan
  `innerHTML`) supaya aman dari karakter aneh di judul buku/file yang diisi pengguna.
- **`BlimsSiteIndex` ditambah 2 entri admin-only**: "News & Pengumuman" dan "Annual
  Report", keduanya mengarah ke `/blims/media` (Media Center) -- disembunyikan dari
  pencarian untuk pengguna non-admin (tidak ada halaman terpisah untuk melihatnya
  selagi login selain Media Center yang memang admin-only), dibuktikan: `analyst1`
  mencari "annual" lewat API langsung → hasil kosong.
- **Bug UX ditemukan & diperbaiki SEBELUM dianggap selesai** (bukan cuma "sudah
  jalan"): percobaan pertama, ketik "a" cuma memunculkan 5 halaman Laboratory Data
  (module pertama di daftar) karena huruf tunggal "a" cocok di HAMPIR semua judul,
  dan filter "ambil 5 pertama sesuai urutan daftar" kebetulan menghabiskan kuota di
  situ -- "Akta"/"Annual Report" tidak pernah kelihatan. Diperbaiki dengan **ranking**:
  judul yang DIAWALI kata kunci ("Akta & SK", "Annual Report", "Approval",
  "Authorization Record" -- semua diawali "A") diprioritaskan di atas judul yang cuma
  MENGANDUNG kata kunci di tengah ("Dashboard"). Setelah perbaikan, ketik "a" persis
  menghasilkan Approval, Akta & SK, Authorization Record, Annual Report, Dashboard --
  cocok dengan contoh yang diberikan client.
- Diverifikasi Puppeteer: ketik huruf sungguhan lewat `page.type()` (bukan cuma isi
  value+trigger event), navigasi panah+Enter, klik saran, API langsung untuk kasus
  admin vs non-admin. Sweep 20+ halaman + 5 halaman Library: 0 error, 0 overflow.

---

## Pencarian global BLIMS lewat dashboard Library — SELESAI (31 Jul 2026, commit `05e6549`)

Permintaan susulan: kotak pencarian di dashboard Library diperluas supaya bisa mencari
APAPUN yang ada di BLIMS, bukan cuma buku/soft file -- contoh yang diberikan client
persis: cari "register sample" harus mengarahkan ke Register Sample di module
Laboratory Data.

- **`BlimsSiteIndex.java` baru**: direktori statis semua halaman/fitur bernavigasi di
  SELURUH module (Laboratory Data 14 halaman, Manpower & Schedule 3, Environment Control
  1, Maintenance & Calibration 5, Laboratory Inventory 4, Library 4, QMS 28) — **bukan
  data dikarang**, tiap entri di-cross-check langsung dari markup nav nyata tiap
  `*-layout.html` (di-grep dulu, bukan ditebak). Untuk QMS, SENGAJA memakai ulang
  `BlimsQmsController.menu()` yang sudah jadi satu sumber kebenaran nav+stub+search
  QMS-nya sendiri sejak awal, bukan menyalin ulang 27 submenunya secara terpisah --
  supaya tidak ada dua daftar yang bisa saling tidak sinkron di kemudian hari.
- Ini pencarian NAMA HALAMAN/FITUR (site-map search), bukan pencarian ISI DATA lintas
  module (sample/dokumen QMS/dst tetap dicari lewat pencarian masing-masing module) --
  cocok dengan contoh yang diberikan client ("register samples" adalah nama
  halaman/fitur, bukan data sample tertentu).
- `BlimsLibraryController.dashboard()` diperluas: query pencarian yang sama sekarang
  menghasilkan DUA kelompok hasil terpisah -- "Halaman & Fitur BLIMS" (dari
  `BlimsSiteIndex`) dan "Buku & Soft File" (yang sudah ada sebelumnya) -- supaya tidak
  bercampur baur dan jelas asalnya dari mana.
- Diverifikasi Puppeteer persis skenario yang diminta client: cari "register sample" di
  `/blims/library` → hasil "Register Sample · Laboratory Data" muncul → diklik → benar
  mendarat di `/blims/register` (judul halaman "Register Sample - LIMS" terkonfirmasi).
  Query lain juga dicoba lintas module (kalibrasi→Maintenance, validation→Laboratory
  Data, stok→Inventory, induk dokumen→QMS) — semua benar. Sweep 20+ halaman + 5 halaman
  Library: 0 error, 0 overflow.

---

## Revisi: transisi halaman DICABUT — client menilai jelek (31 Jul 2026, commit `98764dc`)

Segera setelah dipasang (lihat entri di bawah), client bilang efek fade masuk/keluar
antar halaman (Register Sample → Reception & Allocation, dst.) "jelek" dan minta
dihapus/dikembalikan. Dicabut total: `blims-transition.js` dihapus dari server,
referensi `<script>` di `templates/blims/layout.html` + blok CSS `.pt-enter`/`.pt-exit`
di `blims.css` dibuang. Navigasi kembali instan seperti semula (tidak ada fade). Modul
**Library TIDAK terdampak** — tetap seperti dijelaskan di entri di bawah. Diverifikasi:
sweep 20+ halaman 0 error/0 overflow, `layout.html`/`blims.css` hasil build dikonfirmasi
0 sisa referensi `pt-enter`.

---

## Transisi masuk/keluar antar halaman + modul BARU "Library" (Perpustakaan) — SELESAI (31 Jul 2026, commit `7020f18`)

Dua permintaan besar sekaligus: (1) efek transisi visual saat pindah halaman di dalam
alur kerja (mis. klik "Lanjut" dari Register Sample ke Reception & Allocation), dan
(2) modul baru "Library" -- sudah ada slot placeholder-nya di Module Selection sejak
lama (badge "TBC", `BlimsLandingData.modules()`) tapi belum pernah dibangun.

**1. Transisi halaman** (`blims-transition.js` baru, `blims.css`, `templates/blims/layout.html`):
- Aplikasi ini server-rendered klasik (multi-page, bukan SPA), jadi transisi dibuat manual:
  intersep klik `<a href>` same-origin (mengecualikan hash/mailto/tel/download/target
  baru/klik-dengan-modifier/link eksternal) → tandai `<html class="pt-exit">` → tunggu
  170ms → baru navigasi sungguhan. Halaman baru mulai dengan `<html class="pt-enter">`
  (opacity 0) yang di-fade dengan CSS animation.
- **Keputusan desain penting sama seperti kasus `.blv-fx`**: transisi HANYA memakai
  `opacity` (lewat CSS `@keyframes`, bukan `transition`+toggle class dari JS) -- `<body>`
  adalah leluhur SEMUA header/nav `position:sticky` di setiap module, jadi
  transform/filter/will-change:transform di situ akan merusak sticky di SELURUH halaman
  sekaligus kalau dipakai.
- **Dibuat tahan gagal (fail-safe) SENGAJA**: kelas `pt-enter` ditambahkan lewat
  `<script>` SINKRON (bukan `defer`) tepat di `<head>` sebelum cat pertama (supaya tidak
  ada kedipan), dan animasinya jalan otomatis lewat CSS murni begitu kelasnya ada --
  TIDAK bergantung pada `blims-transition.js` (yang `defer`) untuk menyelesaikan animasi.
  Kalau script itu gagal dimuat, halaman tetap ter-render normal (tidak pernah nyangkut
  tak-terlihat), skrip itu cuma bertugas membersihkan kelas & mengintersep klik.
- **Verifikasi awal Puppeteer sempat false-negative**: `.click()` pada elemen pertama yang
  cocok `a[href="/blims/reception"]` di halaman Register ternyata mengenai ikon panah
  breadcrumb kecil (bukan tombol hijau besar "Lanjut ke Reception and Allocation"), jadi
  laporan awal "klik tidak memicu apa-apa" ternyata salah pengujian bukan bug aplikasi --
  dibuktikan ulang dengan `dispatchEvent` manual (kelas `pt-exit` langsung terpasang) DAN
  dengan menarget tombol `.xl-wfbtn.primary` yang sebenarnya (navigasi ke `/blims/reception`
  sukses, kelas exit/enter terkonfirmasi keduanya). `body`/`html` computed `transform`
  tetap `none` sepanjang proses -- sticky header aman.

**2. Modul baru Library** (`BlimsLibraryController.java`, `lib-layout.html`,
`library-dashboard/books/book-detail/files/loans/categories.html`): modul berdiri sendiri
seperti QMS/MPS/Environment/Maintenance/Inventory (topbar+nav sendiri), memakai
`blims_master_item` (module key `LIB_CATEGORY`/`LIB_BOOK`/`LIB_FILE`/`LIB_LOAN`, TANPA
tabel baru, TANPA satu baris data contoh -- koleksi mulai kosong, milik client).
- **Katalog Buku**: cari+filter (judul/penulis/kode/kategori/status tersedia), kartu
  sampul (upload opsional, fallback ikon buku kalau kosong), detail per buku, admin
  CRUD, jumlah eksemplar total vs tersedia dihitung otomatis.
- **Soft File**: unggah+cari dokumen digital per kategori, unduh HANYA setelah login
  (beda dari Media Center yang publik -- endpoint `/blims/library/file/{id}` TIDAK
  ditambahkan ke `permitAll`, dibuktikan lewat `fetch(..., {redirect:'manual'})` dari
  context tanpa sesi login → `type:'opaqueredirect'`, dialihkan ke `/login`).
- **Peminjaman/pengembalian mandiri**: SEMUA pengguna login (bukan cuma admin) bisa
  meminjam buku tersedia untuk diri sendiri (jatuh tempo otomatis +14 hari) dan
  mengembalikannya sendiri lewat "Pinjaman Saya"; admin bisa lihat & proses SEMUA
  pinjaman aktif lintas pengguna. Stok `availableCopies` naik/turun otomatis.
- **Kategori**: admin-only, dipakai bersama oleh Buku & Soft File, tidak bisa dihapus
  kalau masih dipakai (dicegah di server, bukan cuma disembunyikan di UI).
- **Dashboard**: hero + 5 KPI (judul buku, eksemplar tersedia, soft file, sedang
  dipinjam, terlambat) + kotak pencarian besar yang mencari GABUNGAN buku & soft file
  sekaligus + kartu kategori cepat + buku terbaru ditambahkan.
- **Akses**: kelola koleksi (tambah/ubah/hapus buku, unggah/hapus soft file, kelola
  kategori) HANYA admin -- pola sama seperti Media Center (diputuskan sendiri
  mengikuti preseden yang sudah disetujui client, bukan ditanya ulang, karena client
  eksplisit mendelegasikan "kembangkan fitur lain yang memungkinkan" ke penilaian saya).
  Cari/lihat/pinjam/kembalikan bisa oleh SEMUA pengguna login -- dibuktikan: nav
  "Kategori" tidak muncul untuk user non-admin DAN akses langsung lewat URL tetap
  ditolak (redirect), bukan cuma disembunyikan di tampilan.
- **Ikon**: aplikasi ini TIDAK memakai font Material Icons -- semua nama ikon (`menu_book`,
  `assignment_turned_in`, `tag`, `picture_as_pdf`, dst.) di-grep dulu terhadap registry
  SVG curated `blims-icons.js` sebelum dipakai, menghindari jebakan glyph rusak senyap
  yang sudah beberapa kali ditemukan di sesi-sesi sebelumnya.
- **Bug HTML ditemukan & diperbaiki sebelum deploy** (bukan lewat testing, lewat review
  sendiri): sempat menaruh `<form>`/`<button>` di DALAM elemen `<a>` di daftar soft file
  (persis pola yang sudah eksplisit dicatat sebagai tidak valid HTML di `env-folders.html`)
  -- diperbaiki jadi wrapper `<div>` dengan `<a>` dan `<form>` sebagai saudara, bukan
  bersarang. Juga ditemukan tag `<b>` yang salah ditutup `</span>` pada KPI dashboard.
- **Ekspresi Thymeleaf DISENGAJA dipecah dari awal** (bukan diperbaiki setelah gagal
  seperti kasus Media Center dulu) -- kombinasi ternary+concat+entity HTML dalam satu
  `th:text` (mis. label "Buku · Penulis") langsung ditulis sebagai elemen `<span>`
  terpisah sejak draf pertama, mengikuti pelajaran gotcha yang sudah tercatat.
- Diverifikasi Puppeteer end-to-end dengan data `UJI` (tambah kategori → tambah buku →
  pinjam → muncul di "Pinjaman Saya" → kembalikan → unggah soft file → muncul di
  pencarian dashboard → cek endpoint file butuh login → hapus semua data uji → 0 sisa).
  Sweep 5 halaman Library + regresi 20+ halaman lain: 0 console/page error, 0 overflow.

---

## Susulan ke-2: hover sorotan/tilt dicabut dari isi module, reveal masuk/keluar diperkuat lagi — SELESAI (31 Jul 2026, commit `304ffc7`)

Client menegur balik lagi setelah susulan pertama: efek sorotan cursor+tilt yang baru
ditambahkan ke card/KPI/panel DI DALAM section module (bukan carousel Module Selection
atau kartu News landing page) dinilai **tidak cocok** untuk bar/elemen isi kerja — dan
efek masuk/keluar itu sendiri (scroll-reveal) masih dirasa **kurang terasa**, terutama di
Laboratory Data, dan module lain belum sempat ditinjau client.

- **`.blv-lift`/`.blv-glow` (hover sorotan+tilt) DIHAPUS TOTAL** dari `blims-reveal.js`
  dan `blims.css` — bukan cuma dimatikan, kelasnya + listener `mousemove`/`mouseleave`
  dibuang seluruhnya dari sistem reveal isi module. Efek hover semacam itu TETAP ada di
  tempat asalnya yang memang diminta ("sama persis seperti News") — kartu berita landing
  page (`.lp-ncard.hot`) dan carousel Module Selection (`.ms-card.on.hot`) — keduanya
  TIDAK disentuh, karena keluhan client spesifik soal "di dalam section module", bukan
  kedua tempat itu.
- **Gerak masuk/keluar `.blv-fx` diperkuat signifikan**: jarak translate 26px→**46px**,
  scale .97→**.94**, ditambah `filter: blur(3px)→none` (dulu dihapus total demi
  performa, sekarang dikembalikan karena elemen `.blv-fx` sudah dipastikan TIDAK
  membungkus `<table>` jadi aman dari risiko sticky-header), durasi transform
  .6s→**.72s**. Skalanya kini disamakan dengan efek `.rv` landing page yang sudah
  terbukti terasa.
- **Dibuktikan dengan angka, bukan cuma "sudah dipasang"**: Puppeteer mengambil sample
  `getComputedStyle().transform` **di tengah transisi** (90ms setelah elemen re-trigger
  masuk viewport, transisi 720ms) di 4 dashboard berbeda — Laboratory Data
  (`translateY -16.6px, scale .978`), QMS (`-16.7px/.978`), MPS (`-27.4px/.964, opacity
  .47` — tertangkap PAS di tengah fade+gerak), Maintenance (`-27.9px/.964`). Semua
  mengonfirmasi gerak nyata sedang berlangsung, bukan cuma opacity halus seperti versi
  sebelumnya. Hover juga dikonfirmasi BENAR-BENAR mati (`hasHotClass:false` di semua
  halaman yang dites, tidak ada transform yang berubah akibat mousemove).
- Sweep ulang 20+ halaman: 0 console/page error, 0 overflow, tetap aman dari regresi.

**Kenapa 2x revisi**: gelombang pertama menambah hover-glow tanpa mengecek dulu apakah
efek semacam itu memang cocok untuk KONTEN kerja (beda konteks dari carousel/kartu berita
yang memang untuk "dipamerkan"/dijelajahi) — client langsung menilai salah rasa begitu
lihat sendiri. Untuk perubahan rasa/nuansa visual seperti ini ke depannya: sebelum
menyalin pola efek dari satu konteks (landing page, carousel showcase) ke konteks lain
(bar kerja/isi module), pertimbangkan dulu apakah nuansanya memang cocok, jangan cuma
menyalin karena "diminta sama persis" tanpa memastikan cakupannya.

---

## Susulan: efek reveal/hover kurang terasa, glow judul kurang, card Annual Report belum berubah — SELESAI (31 Jul 2026, commit `98543b7` + `c410484`)

Setelah gelombang 6-bagian di bawah dianggap selesai, client menegur balik: efek masuk/
keluar di isi module (termasuk bar KPI QMS) hampir tidak terasa, card di dalam module
section tidak punya efek gerak seperti card News di landing page, glow judul Module
Selection dirasa kurang, dan card Annual Report terasa tidak berubah sama sekali. Semua
4 keluhan valid — akar masalahnya ditemukan lewat investigasi, bukan cuma dibuat "lebih
kuat":

1. **Bug nyata: KPI `<a>` tidak pernah ke-tag.** `blims-reveal.js` gelombang sebelumnya
   mengecualikan tag `<a>` dari kandidat reveal (dimaksudkan untuk link kecil/breadcrumb),
   tapi kedelapan `.qd-kpi`/`.qms-kpi` (KPI dashboard QMS yang baru dibuat bisa diklik)
   ADALAH elemen `<a>` — jadi persis bar yang paling terlihat itu tidak pernah dapat efek
   apa pun. Diperbaiki: `a` dihapus dari daftar exclude.
2. **`.blv` gelombang sebelumnya sengaja opacity-only** (demi keamanan sticky header),
   makanya efeknya nyaris tak terlihat dibanding `.rv` landing page yang pakai translate+
   scale+blur. Solusi: dipecah jadi 3 lapis di `blims-reveal.js`+`blims.css` — `.blv`
   (opacity, selalu), `.blv-fx` (+gerak translateY/scale, HANYA jika elemen tidak
   membungkus `<table>`), `.blv-lift`+`.blv-glow` (tilt+sorotan cursor saat hover, pola
   sama persis dengan `.lp-ncard.hot`/`.lp-rcard.hot` landing page — replikasi formula
   tilt `--tx/--ty` yang sama). Dites: KPI QMS sekarang ke-tag & tilt saat hover
   (`transform: matrix3d(...)` terkonfirmasi berubah saat mousemove disimulasikan).
3. **Bug race condition ditemukan saat verifikasi** (bukan cuma dites sekali lalu
   dianggap aman): panel `#xlSubCard`/`.xl-detailcard` (fragment BERSAMA di
   `layout.html`, dipakai di SEMUA halaman Lab Data termasuk Result Entry/Validation/
   Approval) kosong (`display:none`, tanpa `<table>`) saat `DOMContentLoaded`, lalu diisi
   ASYNC lewat `fetch('/blims/api/sample-detail/...')` beberapa ratus ms kemudian
   (`xlShowDetail()` di `layout.html`, dipicu klik baris ATAU otomatis lewat
   `window.addEventListener('load', ...)` kalau ada baris `.sel` terpilih). Karena
   pengecekan `hasTable` di gelombang pertama cuma sekali saat tag awal, panel ini bisa
   kadung dapat `blv-fx`/`blv-lift` (transform) padahal beberapa saat kemudian benar-benar
   berisi `<table>` — persis skenario yang tadinya coba dihindari.
   **Diperbaiki dengan `MutationObserver`** yang mengawasi `document.body` dan menurunkan
   elemen (`classList.remove('blv-fx','blv-lift','blv-hot')`) begitu `<table>` muncul di
   dalamnya, kapan pun itu terjadi — bukan cuma dicek sekali di awal. Dibuktikan lewat
   Puppeteer dengan polling per 100ms (`?selected=` dipaksa supaya auto-fetch terpicu):
   t=76.9ms `blv-fx blv-lift` sempat terpasang (tabel belum ada) → t=178.5ms (poll
   berikutnya, ~100ms kemudian) sudah diturunkan jadi `blv` polos begitu tabel muncul,
   `transform` tetap `none` seterusnya. Ini bukti nyata jaring pengaman bekerja, bukan
   cuma asumsi aman.
4. **Glow judul Module Selection diperkuat**: radius/opacity drop-shadow dinaikkan,
   ditambah lapisan drop-shadow kedua (halo lebih tebal), siklus napas dipercepat
   3.6s→2.6s, ditambah `scale(1.018)` halus di puncak napas, gradient teks dibuat lebih
   kontras (`#a6fff0`/`#2dd4bf` dari sebelumnya `#5ee9d6`).
5. **Card carousel Module Selection**: ditambah tilt ikut cursor (`.ms-card.on.hot`,
   formula sama persis `--tx/--ty` landing page) di atas efek sorotan yang sudah ada
   sebelumnya — supaya benar-benar "sama persis" seperti diminta, bukan cuma sorotan
   tanpa gerak.
6. **Card Annual Report — perubahan nyata terlihat sekarang** (bukan cuma logika
   show-more yang dorman selama data masih ≤4): ditambah `<span class="lp-kicker">Arsip
   Laporan</span>` sebelum judul (pola label kecil yang SUDAH dipakai di 6 section lain
   di landing page tapi sebelumnya tidak ada di section ini — inkonsistensi nyata,
   sekarang diseragamkan) dan ribbon "Terbaru" di card tahun terbaru (`s.index==0`,
   data asli dari urutan tahun, bukan dikarang).
7. **Sweep regresi ulang** (20+ halaman lintas modul) setelah SEMUA perubahan di atas:
   0 console/page error, 0 overflow horizontal, sticky header Result Entry tetap utuh.

**Pelajaran dicatat**: gelombang pertama terlalu konservatif (opacity-only blanket) tanpa
benar-benar mengecek APAKAH proteksinya perlu di tiap kasus, dan verifikasi awal tidak
menyimulasikan hover/klik sungguhan (cuma cek elemen ke-tag + sticky computed style
sesaat, bukan skenario race dinamis) — sehingga bug pengecualian `<a>` dan race
`#xlSubCard` lolos. Untuk perubahan reveal/hover berikutnya: selalu simulasikan interaksi
sungguhan (mousemove, klik baris yang memicu fetch async) dengan polling bertahap, bukan
cuma snapshot sekali di akhir.

---

## Enam permintaan sekaligus: KPI QMS bisa diklik, Media Center, Annual Report scalable, hover card Module Selection, judul/header Module Selection, animasi masuk-keluar semua module — SELESAI (31 Jul 2026, commit `3a56e80`→`8e22928`)

Satu permintaan besar client berisi 6 bagian, dikerjakan berurutan dan masing-masing
diverifikasi lewat Puppeteer sebelum lanjut ke bagian berikutnya.

**1. KPI dashboard QMS bisa diklik** (`qms-dashboard.html`, commit `3a56e80`): kedelapan
`.qms-kpi` (Dokumen Aktif, Perlu Revisi/Kedaluwarsa, Audit Akan Datang, Temuan Audit
Terbuka, CAPA Belum Selesai, Customer Feedback, Vendor Perlu Evaluasi, Uji Profisiensi)
dibungkus `<a>` mengarah ke halaman list masing-masing (induk-dokumen ×2, internal-audit
×2, capa, customer-feedback, vendor-evaluation, uji-profisiensi), plus efek hover angkat
+ shadow. Diverifikasi: ke-8 link HTTP 200 dengan judul halaman tujuan yang benar.

**2. Modul baru "Media Center" (admin-only)**: card module baru di Module Selection,
`th:if="${isAdmin}"` — mengelola News (yang tampil di landing page) dan Annual Report
sekaligus. Dikerjakan penuh: `BlimsMediaController` (CRUD news+report, upload gambar/PDF,
`GET /blims/media-file/{sub}/{filename}` publik dengan proteksi path-traversal), template
`media-center.html`, `BlimsMediaSeeder` (idempotent, mempertahankan 2 entri Annual Report
asli yang tadinya hardcode di Java — bukan data karangan baru). Bug DI temukan: `AuthController`
sebelumnya instantiate `BlimsLandingData` manual (`new ...()`) bukan lewat Spring DI —
diperbaiki jadi constructor injection karena `BlimsLandingData` sekarang butuh `BlimsService`.
Bug Thymeleaf lain ditemukan di `media-center.html`: ekspresi gabungan Elvis+ternary+concat
dalam satu `th:text` melempar `TemplateProcessingException` yang membuat halaman terpotong
diam-diam (HTTP 200, response sudah ke-commit sebagian) — dipisah jadi 2 `<span>` ternary
sederhana. Diverifikasi end-to-end via Puppeteer (tambah/edit/hapus News & Report,
toggle publish), data uji `UJI` dibersihkan tuntas setelahnya.

**3. Annual Report dibuat scalable**: `reports()` di `BlimsLandingData` diubah dari list
hardcode ke DB-backed (`blims_master_item` module `MEDIA_REPORT`, terurut tahun terbaru).
`landing.html`: 4 kartu pertama selalu tampil, sisanya `data-extra="true"` disembunyikan
CSS (`display:none`) sampai tombol "Lihat Semua Laporan (N)" diklik → `.expanded` class
menampilkan semuanya + teks tombol berubah "Sembunyikan Laporan Lama". Diverifikasi
Puppeteer sequential (baseline 2 kartu/tanpa tombol → tambah 3 tahun uji → 5 kartu +
tombol muncul → klik → 5 kartu terlihat → hapus data uji → kembali ke baseline) — semua lolos.

**4-5. Module Selection overhaul** (`modules-select.html`/`.js`): (a) card module dapat
efek hover cursor-spotlight identik dengan efek `.hot` di kartu berita besar landing page
(`--mx`/`--my` custom property lewat `mousemove`, radial-gradient di `::before` — dipakai
`::before` bukan `::after` karena `::after` sudah dipakai border-ring saat card `.on`).
(b) Judul "MODULE SELECTION" → "Laboratory Information Management System" besar +
gradient teks animasi (sweep kiri-kanan + "bernapas" lewat `drop-shadow` filter yang
membesar-mengecil). (c) Paragraf bawah judul diganti kata-kata motivasi kerja (bukan lagi
instruksi pemakaian — semua module sudah selesai). (d) "Masuk sebagai admin"/"Keluar" teks
diganti jadi 2 ikon SVG inline (My Account, Logout) mengarah ke `/blims/account` dan
`/blims/logout`. (e) Teks badge "Tersedia" (Laboratory Data, tidak konsisten dengan module
lain yang "Available") diseragamkan. (f) Counter "01/07" dkk di tiap card dihapus.
Diverifikasi visual via screenshot Puppeteer, hover/glow terkonfirmasi jalan.

**6. Animasi masuk & keluar viewport di semua module** (`blims-reveal.js` baru,
`blims.css`, `templates/blims/layout.html`): mereplikasi pola reveal dua-arah landing page
(`.rv`/`.in`/`IntersectionObserver`) tapi untuk SEMUA halaman module (QMS/MPS/Env/
Maintenance/Inventory/Lab Data) sekaligus, tanpa menandai elemen satu-satu di 124 template.
Ditemukan pola nama class konsisten di seluruh codebase: `<prefix>-card`/`-kpi`/`-panel`/
`-stat`/`-widget`/`-box` (mis. `qms-kpi`, `mps-stat`, `xl-panel`, `au-card`, dst — di-grep
dulu utuh sebelum menulis selector, bukan ditebak) — `blims-reveal.js` mendeteksi otomatis
lewat suffix classList-matching, mengecualikan elemen di dalam `table/thead/tbody/tr/td/th/
form/nav/header` supaya tidak menyentuh Result Entry/Validation/Approval/navigasi.
**Keputusan desain penting**: efek HANYA `opacity` (tanpa `transform`/`filter`/
`will-change:transform`) — `.xl-table th` pakai `position:sticky` untuk header tabel, dan
transform/filter/will-change:transform pada elemen pembungkus (`.xl-panel`/`.xl-box`) akan
membentuk containing block baru yang MERUSAK sticky itu. Ini beda dari efek `.rv` landing
page (yang pakai translate+scale+blur) justru karena risiko ini nyata di halaman kerja
seperti Result Entry, bukan di landing page yang tidak punya tabel sticky. Diverifikasi
Puppeteer: reveal jalan (QMS 8 KPI ter-tag, MPS 10, Env 6, terhitung masuk/keluar berubah
saat scroll) DAN `position:sticky` header tabel Result Entry dikonfirmasi utuh
(`transform`/`willChange`/`filter` computed style semuanya `none`), 0 console error.

**Deploy**: 5 commit terpisah per bagian (`3a56e80` KPI, lalu Media Center + Annual Report
+ AuthController fix, lalu Module Selection, lalu `8e22928` reveal animation) — masing-masing
di-build+deploy+verifikasi sendiri-sendiri, bukan satu commit besar di akhir.

---

## Topbar diperbesar (5 module, kecuali QMS) + dashboard QMS dapat hero & kartu KPI berikon — SELESAI (31 Jul 2026, commit `e365a46` + `2d15045`)

Permintaan client: logo Badak LNG + teks "LIMS" + nama module di pojok kiri atas topbar
dibuat lebih besar dan ditengahkan vertikal, **kecuali QMS** (nav 7 kategorinya sudah
mentok 1 baris, lihat riwayat gelombang topbar sebelumnya). Juga: dashboard QMS diminta
punya bar deskripsi seperti Manpower & Schedule/Laboratory Data/Laboratory Inventory, dan
dibuat lebih menarik ("masih jelek").

- **Topbar 5 module** (`layout.html`/Lab Data, `mps-layout.html`, `inv-layout.html`,
  `mnt-layout.html`, `env-layout.html` — **`qms-layout.html` sengaja tidak disentuh**):
  logo 42px→**50px**, judul "LIMS" 16px→**19px**, nama module 11px→**13px**, padding
  header 6px 26px→**12px 26px**. Vertical-centering otomatis dari `align-items:center` +
  padding atas/bawah simetris (sudah ada sejak gelombang sebelumnya) — jadi cukup
  perbesar ukuran, tidak perlu logika centering baru.
- **Pojok kanan (headact)** diperbesar proporsional mengikuti kiri: ikon 21px→23px,
  padding tombol bulat 8px→9px, "Pilih Module" padding 7px14px→8px16px + font eksplisit
  13px (base `.xl-modbtn` 12px dipakai banyak tempat lain, jadi override di-scope per
  module, bukan di rule dasarnya).
- **Nilai diukur dulu via Puppeteer** (inject CSS + `getBoundingClientRect`) sebelum
  dipatch, bukan ditebak — header baru **74px** persis (sebelumnya 54px), nav tetap 47px
  tak berubah. Offset yang ikut disesuaikan: `.X-nav { top: 54px→74px }` di kelima file,
  dan `.xl-quick/.xl-actions/.xl-filter { top: 110px→130px }` di `blims.css` (rail kanan
  Laboratory Data — satu-satunya tempat kelas itu dipakai, diverifikasi via grep sebelum
  ubah).
- **Regresi ditemukan & diperbaiki sebelum dianggap selesai**: sapuan mobile 390px
  menunjukkan `/blims/mnt` (judul terpanjang, "Maintenance & Calibration") meluber 14px
  — brand+headact yang diperbesar tidak muat lagi di layar sempit bersama tombol
  Account/Logout/burger. Diperbaiki dengan **`@media (max-width:480px)` tambahan** (pola
  "additive-only" yang sudah baku di codebase ini) yang mengecilkan logo→40px,
  judul→16px, subjudul→11px, gap/padding headact — ditambahkan ke kelima file topbar
  sekaligus (konsisten, bukan cuma yang meluber) supaya semuanya punya batas aman yang
  sama. Diverifikasi ulang: 0 luberan di keenam module pada 390px.
- **Dashboard QMS** (`qms-dashboard.html`): ditambah `.qms-hero` (gradient banner sama
  seperti `.mnt-hero`/`.ld-hero` — ikon "verified", judul "Quality Management System",
  tagline deskripsi ringkas mutu ISO/IEC 17025 & PM/008, kanan: `todayLabel` +
  `displayName` baru — `BlimsQmsController.dashboard()` ditambah param `Principal p`
  untuk itu). Kedelapan `.qms-kpi` diberi ikon bulat berwarna (map 1:1 ke makna KPI-nya:
  description/event_busy/fact_check/report_problem/build_circle/forum/local_shipping/
  science) dan kartu daftar (`.qms-card`) diberi ikon judul yang SAMA dengan ikon
  empty-state yang sudah ada di kartu itu (jadi bukan ikon karangan baru). Efek hover
  angkat-bayangan pada kartu.
- **Style baru SENGAJA diletakkan di `<style>` lokal dalam `qms-dashboard.html` sendiri**,
  bukan di `qms-layout.html :: styles` — karena `.qms-kpi`/`.qms-card` dipakai 40+
  halaman QMS lain (diverifikasi via grep), jadi restyle di situ berisiko pecah di
  halaman lain. Class baru (`qd-kpi`, `qd-kpi-ic`, `qd-kpi-txt`, `qd-cardic`, `.qms-hero`)
  dicek dulu belum dipakai di tempat lain. Semua ikon baru (`verified`, `event_busy`,
  `local_shipping`, `widgets`, dst.) dicek dulu ADA di `blims-icons.js` (registry SVG
  curated, ~148 nama) — `update` dan `bolt` awalnya dipilih ternyata **tidak ada**, diganti
  `event_busy`/`widgets` sebelum deploy (lihat jebakan ikon fallback senyap di atas).
  Tagline & semua angka KPI tetap dari data nyata `BlimsQmsController` — tidak ada yang
  dikarang.
- **Verifikasi**: build 179 .java bersih; jar diperiksa berisi perubahan SEBELUM deploy
  (`unzip -p ... | grep`); sweep 13 halaman lintas 6 module (dashboard + beberapa
  submenu) → 0 overflow, 0 console/page error; QMS diverifikasi tetap 54px (utuh, tak
  berubah) sementara kelima module lain persis 74px; rail kanan Laboratory Data
  (`.xl-actions`) diuji scroll sungguhan → menempel tepat di 130px tanpa tumpang tindih
  nav.

**KOREKSI cepat sama hari (commit `3cc83db`)**: client menilai header 74px di atas
membuat nav (baris menu Dashboard/Register Alat/Sample Workflow/dst) terasa "tenggelam"
— terlalu banyak spasi kosong di ATAS baris menu itu di dalam bar hijau yang sama.
Penyebabnya bukan bug centering (itu sudah benar, `align-items:center` + padding simetris
sejak awal) — melainkan rasio tinggi header:nav yang berubah dari 54:47 jadi 74:47,
membuat porsi header terasa dominan karena kedua bar menyatu tanpa garis batas.
**Perbaikan: padding header dikembalikan 12px 26px → 6px 26px** (logo/judul brand TETAP
50px/19px/13px, tidak dikecilkan lagi) di kelima file topbar — header jadi **62px**
(bukan 74px atau 54px semula). Offset yang ikut disesuaikan: `.X-nav top: 74px→62px`,
`.xl-quick/.xl-actions/.xl-filter top: 130px→118px`, breakpoint mobile
`@media(max-width:480px) { .X-head padding: 12px 14px→6px 14px }`. Diverifikasi via
injeksi CSS + screenshot dulu sebelum dipatch permanen (pola baku). Hasil akhir:
header 62px, nav tetap menempel langsung di bawahnya tanpa spasi kosong, 0 overflow di
6 module × desktop+390px, 0 console/page error, QMS tetap tidak tersentuh (54px).

**KOREKSI KEDUA sama hari (commit `0b89c2a`)**: client masih menilai header:nav 62:47
(57:43) "berat sebelah" — sempat dicurigai masalah cache browser (3x diverifikasi
server-side: raw curl bypass browser, incognito+cache-disabled, computed style — SEMUA
membuktikan server benar), tapi screenshot berikutnya dari client menunjukkan mereka
memang sudah melihat versi yang benar dan keluhannya nyata soal proporsi, bukan cache.
**Perbaikan: logo dikecilkan sedikit 50px→44px, judul 19px→17px, subjudul 13px→12px**
(padding header TETAP 6px 26px, tidak diubah lagi) — header jadi **56px**, rasio
header:nav 54:46 (mendekati rasio asli 53:47 sebelum ada perbesaran sama sekali, tapi
logo tetap sedikit lebih besar dari awal 42px sesuai permintaan awal). Offset yang
disesuaikan: `.X-nav top: 62px→56px`, `.xl-quick/.xl-actions/.xl-filter top:
118px→112px`. Diverifikasi ulang sama seperti sebelumnya (13 halaman, 6 module,
desktop+390px) → 0 overflow, 0 console/page error, QMS tetap 54px.

**KOREKSI KETIGA sama hari (commit `84da739`)**: client masih bilang "kurang naik", minta
dinaikkan lagi. Kali ini **padding header dipepetkan lebih jauh 6px→2px** (logo/judul TETAP
44px/17px/12px dari koreksi kedua, tidak dikecilkan lagi — pemangkasan difokuskan ke
padding/spasi kosongnya, bukan ukuran brand) — header jadi **48px**, nyaris sama persis
dengan tinggi nav (47px), rasio ~50.5:49.5. Offset yang disesuaikan: `.X-nav top:
56px→48px`, `.xl-quick/.xl-actions/.xl-filter top: 112px→104px`, mobile breakpoint padding
6px→2px juga. Diverifikasi ulang (13 halaman, 6 module, desktop+390px) → 0 overflow, 0
console/page error, QMS tetap 54px tak tersentuh.

**KOREKSI KEEMPAT sama hari (commit `39d5a91`)**: client minta logo+teks kiri dan
notif/help/account/dll kanan dibuat "ketengah secara vertikal" supaya bar bisa lebih
kecil lagi. Investigasi: `align-items:center` SUDAH benar sejak awal (dikonfirmasi lewat
`getBoundingClientRect` — brand & headact sudah center secara vertikal di dalam header),
jadi bukan bug centering — tinggi header dibatasi bawah oleh elemen TERTINGGI di baris
itu (logo 44px), padding sudah mentok di 2px. Satu-satunya jalan mengecilkan lebih jauh
adalah mengecilkan KONTEN itu sendiri, bukan cuma spasinya. **Logo 44px→34px, judul
17px→14px, subjudul 12px→10.5px, ikon headact 23px→19px, "Pilih Module" ikon 18px→15px
+ font 13px→12px + padding 8px16px→6px12px, gap headact 12px→10px, padding tombol bulat
9px→6px.** Header jadi **38px — lebih kecil dari nav (47px)**. Breakpoint mobile
(`@media max-width:480px`) ikut dikecilkan proporsional (logo 40→30px, dst) karena kalau
tidak, ambang mobile itu jadi LEBIH BESAR dari desktop yang sudah dikecilkan — terbalik.
Offset yang disesuaikan: `.X-nav top: 48px→38px`, `.xl-quick/.xl-actions/.xl-filter top:
104px→94px`. Diverifikasi ulang → 0 overflow, 0 console/page error, QMS tetap 54px.

**KOREKSI KELIMA & TERBESAR sama hari (commit `e5161bb` + `8efbbd9`)**: setelah header
jadi 38px (lebih pendek dari nav 47px), client curiga ada yang salah — "kek ada yang
aneh... itu top bar nya 1 top bar atau 2 top bar yang dijadikan 1 sehingga kek jadi
saling nindis" — lalu eksplisit minta brand kiri & headact kanan dibuat satu bar TUNGGAL
supaya spacingnya bagus. **Diagnosis benar**: header (row 1: brand+headact) dan nav
(row 2: menu) SELALU dua elemen terpisah yang ditumpuk (`<header>` lalu `<nav>` sebagai
sibling) — cuma dibuat SEOLAH satu bar lewat gradient warna yang menyambung tanpa garis
batas (pola ini sendiri hasil keputusan client di gelombang 30 Juli, commit `2d738b8`).
Begitu header dipangkas jauh lebih pendek dari nav (38px vs 47px), ilusi "satu bar" itu
runtuh — dua strip dengan tinggi beda jadi terlihat seperti ditumpuk paksa, persis
seperti yang dicurigai client.
- **Solusi kali ini genuinely restructural, bukan cuma re-tuning ukuran**: elemen
  `<nav>` (berisi menu Dashboard/Overview/dst) dipindah dari sibling terpisah menjadi
  ANAK di dalam `<header>`, di antara brand dan headact. Header sekarang flex row TIGA
  bagian: `.X-brand` (flex-shrink:0) — `.X-nav` (flex:1, menu di-center di ruang sisa)
  — `.X-headact` (flex-shrink:0, margin-left:auto). Padding nav item dipadatkan dari
  12px 22px → 9px 14px, font 15px→13.5px, supaya tinggi kontennya sepadan dengan brand.
  **Hasil: SATU baris tunggal ~47px** (dulu 38px + 47px = 2 baris terpisah).
- **Prototipe DOM-manipulation dulu via Puppeteer sebelum edit file** (`page.evaluate`
  memindah node `.mps-nav`/`.ld-nav` ke dalam header + `addStyleTag`), diverifikasi
  visual dan diukur, BARU diterapkan ke kelima file — termasuk skenario TERSULIT
  (Lab Data, kategori dropdown mega-menu `.ld-cat`/`.ld-catbtn`/`.ld-drop`) diuji
  duluan karena risikonya paling tinggi (dropdown butuh `position:relative` pada
  `.ld-cat` + `position:absolute` pada `.ld-drop`, harus tetap benar meski parent-nya
  sekarang di dalam header, bukan baris terpisah).
- **Mobile**: nav yang tadinya block statis di bawah header sekarang jadi PANEL
  DROPDOWN (`position:absolute; top:100%; left:0; right:0`) yang menggantung di bawah
  header saat burger diklik — karena nav bukan lagi elemen block terpisah yang bisa
  mendorong konten turun, dia anak flex row yang di-`display:none` lalu muncul sebagai
  overlay. Diverifikasi: `getElementById`-based burger toggle JS (bukan DOM-relative)
  otomatis tetap jalan tanpa perlu diubah.
- **Regresi ditemukan & diperbaiki**: Lab Data mobile meluber 20px setelah merge —
  penyebabnya tombol "Pilih Module" TIDAK PERNAH disembunyikan di mobile untuk Lab Data
  (beda dari 4 module lain yang sudah `.X-head .xl-modbtn{display:none}` di breakpoint
  masing-masing) — sekarang baris tunggal yang lebih padat tidak muat menampungnya.
  Ditambahkan `.ld-head .xl-modbtn{display:none}` di `@media(max-width:980px)`,
  konsisten dengan pola 4 module lain.
- Offset rail kanan Laboratory Data (`.xl-quick/.xl-actions/.xl-filter`) disederhanakan
  drastis dari 94px (2 baris) → **56px** (1 baris + gap).
- **Diverifikasi menyeluruh**: dropdown mega-menu Lab Data tetap buka & bisa diklik
  (submenu link berfungsi), kelima burger mobile buka panel dropdown dengan benar
  (0 overflow di semuanya termasuk Lab Data setelah fix), sweep 13 halaman → 0
  overflow/error, QMS 100% tidak tersentuh (masih 2-baris terpisah, 54px, sesuai
  permintaan awal client yang mengecualikan QMS).

**KOREKSI KEENAM sama hari (commit `9ac2b3f`)**: setelah jadi satu bar tunggal ~47px,
client minta dibesarkan lagi — referensinya ukuran QMS, tapi eksplisit bilang "ga sampe
segede qms juga gapapa" (tak perlu sama persis). QMS 2-baris totalnya 93px (header 54 +
nav 39), jadi target diambil di tengah: **logo 34px→46px, judul 14px→17px, subjudul
10.5px→12.5px, padding header 4px→10px, nav item padding 9px14px→11px18px, font
13.5px→14.5px, ikon nav 17px→19px, headact icon 19px→22px, "Pilih Module" padding
6px12px→7px14px + font 12px→13px.** Header (satu baris) jadi **66px** — signifikan lebih
besar dari 47px sebelumnya, tapi masih di bawah total 93px QMS, sesuai permintaan.
Breakpoint mobile ikut dinaikkan proporsional (logo 30→36px, dst — tetap lebih kecil
dari desktop). Rail kanan `.xl-quick/.xl-actions/.xl-filter` disesuaikan 56px→75px.
Diverifikasi via injeksi CSS dulu (dapat 66px, discreenshot, terlihat proporsional)
sebelum dipatch permanen ke keenam file. Diverifikasi ulang penuh setelah deploy:
dropdown mega-menu Lab Data & kelima burger mobile tetap berfungsi, 0 overflow, 0
console/page error, QMS tetap 54px tak tersentuh.

**Pelajaran**: perubahan topbar semacam ini SANGAT sensitif terhadap selera client dan
sudah berkali-kali bolak-balik di sesi-sesi sebelumnya (lihat riwayat gelombang topbar
di bawah — "kegedean" → kecilkan → "kekecilan" → besarkan, berulang). Jangan berasumsi
satu kali revisi sudah final; verifikasi server-side yang benar TIDAK berarti client akan
puas dengan hasil visualnya — itu dua hal terpisah. Ronde 31 Juli ini butuh **6 iterasi**
(74px → 62px → 56px → 48px → 38px → gabung jadi 1 baris ~47px → dibesarkan ke 66px) —
4 pertama cuma menggeser angka, iterasi ke-5 baru menyadari akar masalahnya STRUKTURAL
(2 elemen ditumpuk, bukan 1) bukan sekadar salah ukuran, iterasi ke-6 balik lagi ke
soal ukuran murni setelah strukturnya benar. Kalau klien mulai curiga ada "yang aneh"
pada struktur tampilan, jangan buru-buru anggap itu salah persepsi — periksa betul
apakah strukturnya memang seperti yang terlihat. Dan preferensi ukuran itu bisa
berbalik arah kapan saja (kecil → gabung 1 baris → besar lagi) — jangan anggap arah
revisi terakhir pasti berlanjut ke arah yang sama.

---

## Isi halaman diperbesar (semua module, termasuk QMS) + Environment Control dikembangkan gaya Google Drive — SELESAI (31 Jul 2026, commit `02ba9e8` + `1c93e2f`)

Dua permintaan client sekaligus: (1) isi halaman di dalam tiap module (bukan topbar,
yang barusan sudah dirapikan) terasa kecil kalau dilihat di layar 100% (tanpa zoom
browser) — dikonfirmasi lewat screenshot nyata di 1920×1080: kartu/tabel/teks memang
kecil dan `.ld-main`/`.qms-main` dkk dibatasi `max-width:1440px` sehingga sisa layar
lebar jadi abu-abu kosong. (2) Environment Control dinilai "polos banget cuma folder
dokumen", diminta dikembangkan dan dibuat mirip tampilan folder Google Drive.

**Perbesar isi halaman — pakai `zoom`, bukan ubah ratusan font-size satu-satu**:
- Alih-alih menaikkan puluhan deklarasi `font-size`/`padding` tersebar di 6 file CSS
  module berbeda (sudah pernah dicoba di gelombang lama, hasilnya cuma naik 0.5-1.5px,
  ternyata tetap dirasa kurang), dipakai `zoom: 1.18` pada elemen pembungkus ISI
  halaman tiap module: `.ld-main`, `.qms-main`, `.mps-main`, `.mnt-page` (dipakai
  bersama Maintenance & Inventory), `.env-main`. **Topbar/nav TIDAK ikut di-zoom**
  (tetap ukuran yang baru saja dikalibrasi di atas) — zoom hanya pada kontennya.
- **Diverifikasi dulu sebelum diputuskan**: `zoom` (bukan `transform:scale`) dipilih
  karena browser menghitung ulang layout pada "lebar ter-zoom", jadi tetap responsif
  secara otomatis — dites lewat injeksi CSS di 5 lebar viewport (1366/1440/1536/
  1600/1920px) semuanya 0 overflow, termasuk skenario yang tadinya dikhawatirkan
  (1440px max-width × zoom 1.18 = 1699px efektif, ternyata TIDAK meluber di layar
  1366px sekalipun karena container ikut menyempit dulu sebelum di-zoom).
  Sticky rail kanan juga diuji scroll sungguhan — `top` offset ikut ter-zoom
  proporsional (75px×1.18=88.5px terukur persis), tidak tumpang tindih header.
- **QMS ikut diperbesar kali ini** (beda dari perbesaran topbar sebelumnya yang
  eksplisit mengecualikan QMS) — client bilang "semua module" tanpa pengecualian,
  dan ini soal ISI halaman bukan nav 7-kategori yang perlu tetap 1 baris, jadi aman.
- Diverifikasi: sweep 13 halaman × 3 lebar viewport (1366/1536/1920) → 0 overflow,
  0 console/page error di semuanya.

**Environment Control — dikembangkan gaya Google Drive**:
- **Hero banner** (pola sama seperti module lain: ikon, judul, tagline, kanan
  tanggal+nama pengguna) + **4 kartu KPI berikon**: Total Folder, Total Dokumen,
  Dokumen Draft, Diperbarui 7 Hari Terakhir — semua dihitung dari data nyata
  `ENV_FOLDER`/`ENV_DOC`/`ENV_DOCVER` di `BlimsEnvController.folderGrid()`
  (ditambah `Principal p`, tanggal cutoff 7 hari pakai `LocalDateTime.now().minusDays(7)`
  dibandingkan tanggal versi terkini tiap dokumen) — sebelumnya halaman ini sama
  sekali tidak punya hero/KPI, cuma judul kartu polos.
- **Toolbar cari + urutkan** di atas grid folder (client-side JS, `data-name`/
  `data-count` di tiap kartu) + tombol "+ Folder Baru" dipindah dari ubin kotak-kotak
  putus-putus di dalam grid menjadi tombol toolbar biasa (grid jadi murni berisi
  folder saja, lebih bersih ala Drive).
- **Kartu folder didesain ulang**: ikon folder lebih besar (44px→52px) dengan
  gradient teal (bukan background datar), tombol "Arsipkan"/"Hapus" yang TADINYA
  selalu tampil di pojok kartu (mengganggu, khususnya tombol Hapus merah) sekarang
  **hanya muncul saat hover** (`opacity:0` → `1` di `:hover`) — pola persis seperti
  file/folder actions di Google Drive yang muncul saat mouse diarahkan.
- **Panel "Aktivitas Terbaru" BARU** di bawah grid folder — mengumpulkan `ENV_DOCLOG`
  lintas SEMUA folder (method baru `recentActivity()`, jalan-jalan folder→dokumen→log,
  urut terbaru, dibatasi 8), menunjukkan siapa mengunggah/merevisi apa dan kapan.
  Data 100% asli dari log yang sudah ada sejak awal (tidak pernah tampil sebelum ini
  karena tidak ada UI-nya) — bukan fitur baru yang butuh tabel baru.
- **Bug ikon ditemukan & diperbaiki saat investigasi**: ikon `eco` (dipakai di crumb
  halaman ini) dan `folder_off` (dipakai di empty-state) ternyata **tidak ada** di
  `blims-icons.js` (registry SVG curated) — sudah lama tampil sebagai glyph rusak
  tanpa error apa pun (persis jebakan yang sudah dicatat sebelumnya). Diganti
  `folder_open` (hero+crumb) dan `folder` (empty-state), keduanya dicek dulu ADA
  di registry sebelum dipakai.
- Diverifikasi: render tanpa error Thymeleaf (model attribute baru `displayName`/
  `todayLabel`/`draftCount`/`recentCount`/`activity` semua ke-resolve), pencarian
  folder via JS bekerja (query tanpa hasil menyembunyikan kartu), hover kartu
  menampilkan tombol aksi, 0 overflow di halaman folder maupun halaman isi folder
  (doclist, tidak disentuh — dipastikan tidak regresi), 0 console/page error.

**Belum disentuh (di luar scope permintaan)**: halaman daftar dokumen per-folder
(`env-doclist.html`) dan detail dokumen (`env-docdetail.html`) — permintaan client
spesifik soal "tampilan foldernya", jadi fokus di halaman grid folder. Bisa jadi
pekerjaan lanjutan kalau diminta (mis. ikon per tipe file, grid/list toggle).

---

---

## Gelombang fitur terbaru (2026-07-29 / 30) — SUDAH LIVE di 8103

**Cara kerja sudah berubah:** source 8103 kini ada di repo git `/home/alfian/blims-live`
(Gitea: `Fijarsatria07/B-LIMS`). **Tidak ada lagi decompile dan tidak ada lagi backup jar
manual.** Alurnya: edit di `blims-live` → `bash scripts/build.sh` → `bash scripts/deploy.sh`
(cp jar ke `labcore`, `kill -9` PID, tunggu 32 detik, curl verifikasi). `deploy.sh` menolak
jalan kalau masih ada perubahan yang belum di-commit, supaya jar yang berjalan selalu bisa
ditelusuri ke satu commit. Dokumentasi repo: `README.md`, `docs/STRUKTUR.md`,
`docs/DEPLOY.md`, `docs/KEAMANAN.md`, `docs/ROADMAP.md`.

Commit yang relevan: `788abec` (MPS topbar, Customer Related, Metode Uji), `5c6734c`
(Standar Acuan, Validasi & Verifikasi, Ketidakpastian, Standar Eksternal), `7731cf5`
(module Maintenance & Calibration). Ketiganya sudah ter-push dan ter-deploy.

### 1. MPS: sidebar → bar atas
`mps-layout.html` sekarang menyediakan fragment `shell(active)` (header putih + nav navy
horizontal + burger di layar kecil), fragment `sidebar`/`topbar` lama dihapus. Empat halaman
MPS (dashboard, manpower, schedule, training) memakai `<main class="mps-main">`.

### 2. QMS Customer Related = Customer Related + Survey (Form & Laporan)
- Item menu `customer-survey` **dihapus dari menu**; route-nya sekarang redirect ke
  `customer-feedback`. Label menu `customer-feedback` jadi "Customer Related".
- Halaman `customer-feedback` dapat seksi Survey Kepuasan Pelanggan berisi **dua kartu**:
  **Form** (link Google Form + spreadsheet respons hasil ekspor) dan **Laporan** (berkas
  laporan survei). Semua form-nya mengirim `back=cr` supaya kembali ke Customer Related,
  bukan ke halaman detail survey.
- Halaman detail survey lama (`/blims/qms/survey/{id}`) tetap ada untuk visualisasi Chart.js.

### 3. QMS Metode Uji (Test Method) — `/blims/qms/p/metode-uji`
- Empat kartu jenis: **TKI** (Tata Kerja Individu), **TKPA** (Tata Kerja Penggunaan Alat),
  **TKO** (Tata Kerja Organisasi), **TRA** (Task Risk Assessment), sejajar dengan kartu
  **Register**.
- TKI/TKPA/TRA → folder per laboratorium: Gas, Wet, Oil, LNG Laboratory, Environment Control.
  Di dalam folder ada **tabel register** (No. Dokumen, Judul, Revisi, Tgl Terbit, Keterangan)
  + unggah berkas per entri. **TKO** langsung unggah berkas tanpa folder.
- **Register** = PDF register per (jenis, lab); versi bertanda tangan diunggah ke situ, versi
  lama otomatis jadi `Superseded` (tetap tersimpan sebagai riwayat).
- **Isi tabel di-seed dari 6 PDF register resmi client** yang diberikan user
  (`signed_Register_TK{I,PA}_{Gas_Lab,Wet_Lab,Enviro}.pdf`) → **178 entri**: TKI Gas 30,
  TKI Wet 54, TKI Enviro 74, TKPA Gas 10, TKPA Wet 9, TKPA Enviro 1. Diparse apa adanya
  (`pdftotext -layout` + parser Python), bukan dikarang. Seeder `BlimsQmsMetodeSeeder`
  idempotent, sumbernya `src/main/resources/blims-seed/register-metode.json` + 6 PDF.

### 4. QMS Standar Acuan — `/blims/qms/p/standar-acuan`
Lima folder badan penerbit: **SNI, ASTM, SM, GPA, ISO**. Di dalamnya cukup unggah/unduh
berkas (opsional No. Standar + judul). **Mulai kosong** — daftar standar milik laboratorium.

### 5. QMS Validasi & Verifikasi Metode + Estimasi Ketidakpastian
Satu controller dipakai bersama (`BlimsQmsVvController`) karena bentuknya sama, hanya
kolomnya beda:
- Daftar parameternya **bukan data karangan** — diambil dari master parameter uji yang sudah
  dipakai Laboratory Data (`blims_master_item` kunci **`TEST`**, 58 parameter: code, name,
  c4=satuan, num1/num2=batas spesifikasi).
- **Validasi & Verifikasi**: kolom Jenis (Validasi/Verifikasi), No. Dokumen, Tanggal,
  Pelaksana, Kesimpulan (Memenuhi/Tidak Memenuhi/Dalam Proses), Metode Acuan.
- **Estimasi Ketidakpastian**: Tanggal Estimasi, No. Dokumen, u (baku gabungan),
  U (diperluas), Faktor Cakupan k, Satuan.
- Rekaman per parameter **mulai kosong**; ada tambah/ubah (`?edit={id}`)/hapus + lampiran
  berkas. Tidak ada satu pun nilai contoh — angka validasi/ketidakpastian hanya boleh
  diisi laboratorium.

### 6. QMS Daftar Standar Eksternal — `/blims/qms/p/standar-eksternal`
Kendali dokumen yang berasal dari luar (ISO/IEC 17025): No. Standar, Judul, Badan Penerbit,
Edisi/Tahun, Status Keberlakuan (Berlaku/Digantikan/Ditarik), Tanggal Verifikasi Terakhir,
Lokasi Simpan, PIC + lampiran berkas. Filter status & pencarian. **Mulai kosong.**
Bedanya dengan Standar Acuan: yang ini **daftar kendali**, Standar Acuan **penyimpan berkas**.

### 7. Module BARU: Maintenance & Calibration — `/blims/mnt`
Module berdiri sendiri (bar atas + nav sendiri di `mnt-layout.html`), kartunya di
`/blims/modules-select` **diaktifkan** dari "Coming Soon" jadi "Available".

| Halaman | Isi |
|---|---|
| Dashboard `/blims/mnt` | KPI (alat terdaftar, kalibrasi kedaluwarsa, kalibrasi ≤30 hari, PM terlewat, kerusakan belum selesai), rincian status per kelompok, **daftar pengingat** (terlewat atau jatuh tempo ≤90 hari, paling mendesak di atas), kalibrasi terbaru, kerusakan belum selesai |
| Register Alat `/blims/mnt/asset` | Kode, nama, merk/tipe, no seri, lokasi, PIC, status alat (Aktif/Dalam Perbaikan/Rusak/Non-aktif), tanggal perolehan. Filter lokasi/status/pencarian. Kode alat ditolak kalau duplikat |
| Detail Alat `/blims/mnt/asset/{id}` | Identitas + berkas alat + riwayat kalibrasi + jadwal/riwayat PM + catatan kerusakan, semua bisa ditambah dari situ |
| Kalibrasi `/blims/mnt/calibration` | Semua rekaman: sertifikat, pelaksana, tgl kalibrasi, berlaku sampai, hasil (Laik Pakai/Laik dengan Catatan/Tidak Laik Pakai), nilai/ketidakpastian, acuan, siklus. Filter keberlakuan & hasil |
| Preventive Maintenance `/blims/mnt/pm` | Jadwal & riwayat. **Tandai Selesai** → status jadi Selesai **dan jadwal siklus berikutnya dibuat otomatis** dari frekuensinya (Mingguan/Bulanan/2/3/6 Bulan/Tahunan/2 Tahun) |
| Kerusakan Alat `/blims/mnt/damage` | Laporan breakdown: no laporan, uraian, tgl lapor/selesai, **lama gangguan dihitung otomatis**, status, pelapor, teknisi/vendor, tindakan. Ada opsi (checkbox, tidak otomatis) menyesuaikan status alat mengikuti status kerusakan |

- Status jatuh tempo dihitung dari tanggal: **Terlewat/Kedaluwarsa X hari** (<0),
  **Jatuh tempo hari ini** (0), **X hari lagi** (≤7 kritis, ≤30 segera, sisanya aman),
  **Belum pernah dikalibrasi / Belum dijadwalkan** kalau tanggalnya kosong.
- Menghapus aset **ikut menghapus** kalibrasi/PM/kerusakan/berkas anaknya (tidak ada baris
  menggantung).
- **Semua daftar mulai kosong** — register alat & rekamannya adalah data client.

### Kunci penyimpanan yang ditambahkan (semuanya di `blims_master_item`, tanpa tabel baru)
`QMS_METODE`, `QMS_METODEFILE`, `QMS_METODEREG`, `QMS_ACUANFILE`, `QMS_VV`, `QMS_VVFILE`,
`QMS_KP`, `QMS_KPFILE`, `QMS_EXTSTD`, `QMS_EXTSTDFILE`, `MNT_ASSET`, `MNT_CAL`, `MNT_PM`,
`MNT_DAMAGE`, `MNT_FILE`.

> **Jebakan ikon (ditemukan 30 Jul 2026):** ikon aplikasi ini **bukan** font Material dari
> internet, melainkan **SVG inline hasil kurasi** di `static/js/blims-icons.js` (server tidak
> bisa keluar ke Google Fonts). Nama ikon yang tidak punya entri di situ jatuh ke `FALLBACK`
> — bulatan bergaris — sehingga tampak "rusak", **tanpa error apa pun di console**. Jadi
> setiap `<span class="material-icons">nama_ikon</span>` yang baru **wajib** dipastikan
> namanya ada di `blims-icons.js`. Set-nya sekarang 148 nama (sebelumnya 133): ditambahkan
> `precision_manufacturing`, `straighten`, `report_problem`, `handyman`, `event_busy`,
> `assignment_late`, `arrow_back`, `assignment`, `folder`, `health_and_safety`, `link`,
> `list`, `menu_book`, `rule_folder`, `sticky_note_2`.
> Cara memeriksanya: `kerja/uicheck/shot_new_pages.js` (Puppeteer, screenshot + cek overflow
> badan halaman + error console), lalu **lihat screenshot-nya** — pemeriksaan otomatis saja
> tidak menangkap ikon fallback.

> **Jebakan yang wajib diingat:** berkas QMS disajikan lewat `/blims/qms/docs/file/{id}` di
> `BlimsQmsDocController`, dan endpoint itu punya **allowlist kunci module**. Fitur berkas QMS
> baru **wajib** menambahkan kunci module-nya ke allowlist itu — kalau tidak, berkasnya selalu
> 404 walau tersimpan. Module Maintenance sengaja pakai endpoint sendiri
> (`/blims/mnt/file/{id}`) karena foldernya terpisah (`uploads/blims/mnt`).

### Verifikasi yang sudah dijalankan
- `scripts/build.sh` bersih (173 berkas .java), boot 8103 tanpa exception, seeder Metode Uji
  melaporkan 178 entri + 6 register signed.
- **Sweep 65 halaman** (Laboratory Data, MPS, 7 kategori QMS + 27 submenu, Maintenance):
  semuanya HTTP 200 tanpa error template. Nol regresi.
- Alur tulis diuji end-to-end dengan data berprefiks **`UJI`** lalu **dihapus kembali**
  (termasuk satu berkas uji di disk): tambah/ubah/hapus rekaman, unggah + sajikan berkas,
  PM "tandai selesai" → jadwal berikutnya benar (2026-07-25 + Bulanan = 2026-08-25),
  sinkron status alat, dan seluruh filter. Sisa data uji: **nol**.

### Gelombang 30 Juli 2026 (lanjutan) — MPS, Inventory, responsivitas

**MPS dashboard: cuti & pengganti** (`de80940`). Yang belum ada sebelumnya adalah konsep
**pengganti** — roster bisa menandai orang Cuti/Dinas/Medical, tetapi tidak ada tempat mencatat
penggantinya, sehingga tidak pernah kelihatan mana ketidakhadiran yang **belum ada
penggantinya**. Penyimpanan `MPS_GANTI` (parentId=yang absen, c1=id pengganti, c2=jenis,
c3/c4=periode, c5=nama pengganti salinan, c6=dicatat oleh).
Dashboard menggabungkan **dua sumber**: catatan `MPS_GANTI` yang mencakup hari ini, **dan** kode
roster hari ini yang berarti tidak hadir tetapi belum punya catatan pengganti — yang kedua ini
yang biasanya jadi masalah di lapangan. Kode `Off` tidak dihitung (bukan ketidakhadiran yang
perlu pengganti). Kalau pengganti belum ditentukan, ditampilkan **usulan atasannya** dari
`MPS_PERSON.c6` (asalnya `POS_REPORT_TO` Oracle HR) — usulan **tidak pernah disimpan otomatis**,
karena menentukan pengganti adalah keputusan orang. Ditambah KPI (tidak hadir / sudah ada
pengganti / **BELUM** ada pengganti / akan tidak hadir 30 hari), daftar akan-tidak-hadir, dan
tabel **ketersediaan per crew** (total/bertugas/tidak tersedia/tanpa roster).
Terverifikasi: catat cuti → 1 tidak hadir, 1 belum ada pengganti, usulan atasan muncul
(`RONGGO AHMAD WIKANSWASTO`); tentukan pengganti → status "Tertangani"; validasi pengganti-sama
dan tanggal-terbalik ditolak; data uji dibersihkan (sisa 0).

**MPS Schedule: informasi umum** (`c2d921e`). `MPS_INFO` — pemberitahuan yang tidak melekat ke
personel. **Izinnya sengaja berbeda** dari pola `canWrite` fitur lain, sesuai permintaan:
**menambah boleh semua pengguna yang login** (termasuk analis); **mengubah/menghapus hanya
pembuatnya atau ADMIN/MANAGER**, dan nama pengisi selalu dicatat + ditampilkan. Info berdurasi
>1 hari ditempel ke **setiap** tanggal dalam rentangnya (batas pengaman 120 hari), dengan kelas
warna sendiri `mps-b-info` supaya tidak tertukar dengan Business Trip di legenda.

**Module baru Laboratory Inventory** (`a41e273`) — kartunya diaktifkan.
**Keputusan rancangan terpenting: stok TIDAK PERNAH disimpan sebagai angka yang bisa diedit
bebas** — selalu dihitung dari transaksi (Masuk/Keluar/Penyesuaian/Pembuangan). Kalau stok bisa
diedit langsung, angka di layar dan riwayatnya bisa berbeda tanpa jejak; di laboratorium itu
tidak bisa dipertanggungjawabkan. Halaman: Dashboard, Master Bahan + detail, Stok & Batch (FEFO),
Transaksi. Penyimpanan `INV_ITEM` (num1=stok minimum), `INV_BATCH` (num1=jumlah diterima),
`INV_TRX`, `INV_FILE`; berkas lewat `/blims/inv/file/{id}` (folder `uploads/blims/inv`).
Pengaman: penerimaan batch **otomatis** membuat transaksi Masuk; pengeluaran **ditolak** kalau
melebihi stok dengan pesan yang mengarahkan ke Penyesuaian; jumlah negatif hanya untuk
Penyesuaian; menghapus batch ikut menghapus transaksi batch itu (jumlahnya disebutkan).
Terverifikasi: tambah bahan → stok 0 "Habis"; terima 500 mL → "Cukup" + transaksi Masuk otomatis;
keluar 450 → 50 mL "Di bawah minimum"; keluar 999 → **ditolak**, stok tetap 50; Penyesuaian −10
→ 40 mL; hapus bahan → cascade bersih (sisa 0).
Catatan: `inv-layout` memakai ulang fragment `styles` module Maintenance agar tidak menduplikasi
~250 baris CSS — **jangan hapus `mnt-layout.html`** tanpa memindahkan gayanya lebih dulu.

**Responsivitas** (`4ab5d38`, `5fc0b0c`). Diukur dulu dengan Puppeteer di **7 lebar viewport
(1600→390) × 10 halaman**. Hasilnya aplikasi inti **sudah jauh lebih baik** dari dugaan temuan
audit, karena topbar baru (`.ld-*`) dan module baru sudah punya media query sendiri. Yang benar
meluber hanya 4 halaman di ≤768: register (399px @390), qms (437px @390), result-entry &
reporting (44px @390). Penyebabnya lebar tetap yang tidak dibatalkan di layar kecil:
`.xl-filter` 186px, `.xl-actions` 184px, `.xl-quick` 235px, `.xl-field label` 150px,
`.xl-modal` min-width 420px; di QMS grid berkolom tetap + `.qms-belldrop` 330px.
**Semua perbaikan HANYA menambah `@media (max-width: …)`** — tidak satu pun aturan lama diubah,
jadi tampilan desktop tidak bergeser sedikit pun. Hasil akhir: **0 luberan di seluruh 10 halaman
× 7 lebar**. Tabel lebar tetap bisa di-scroll di dalam `.xl-tablewrap` — itu disengaja, bukan
kerusakan.

### CSRF: sengaja BELUM diaktifkan — dan ini alasannya

Inventarisasi lengkap sudah dibuat (skrip `/tmp/inventaris_post.py` di server):

| | Jumlah |
|---|---|
| Form POST memakai `th:action` → **aman**, token disuntik otomatis | **290** |
| Form POST **tanpa** `th:action` → akan **403** | **14** |
| POST lewat **JavaScript** (tidak dapat token) | **5** |

Yang tanpa `th:action`: `contact-person`, `crud`, `lab-management`, `layout` (`#xlParamForm`),
`mps-schedule`, `my-dashboard` (2), `preparation` (2), `qms-competency`, `reception` (3),
`runsheets`. Yang lewat JS: **`layout.html` → `xlStatusAction()`** (paling kritis — ini yang
memindahkan sampel antar tahap Received→…→Reported), `blims-dash.js`, autosave Monthly Report,
assign analyst di reception, dan `/chat/send`.

**Karena itu CSRF tidak diaktifkan.** Kalau diaktifkan tanpa membetulkan 19 titik itu lebih dulu,
seluruh alur kerja laboratorium berhenti dan gejalanya baru muncul saat dipakai orang — persis
yang harus dihindari. Langkah lengkap kalau nanti dilanjutkan ada di task #33; perkiraannya satu
sesi penuh khusus untuk ini. Alasan penundaan juga ditulis permanen sebagai komentar di atas bean
`securityFilterChain` dan di `docs/KEAMANAN.md`.

### Pencarian karyawan (kotak Submitter) DIPERBAIKI — SELESAI (30 Jul 2026, commit `0c402b7`, `380c7a1`, `b7c8ff6`)

Dilaporkan client: kotak **Submitter** di Laboratory Data tidak bisa lagi mencari karyawan;
dulu mencari "Erwan" memunculkan *Erwandi Akbar — IT Project*. Endpoint yang dipakai
`/blims/api/employees`, dan itu dipakai **tiga tempat**: kotak Submitter + pemilih submitter
di Register, dan pemilih analis di Reception. Ketiganya mati.

> **KOREKSI PENTING atas kesimpulan saya sendiri.** Awalnya saya simpulkan direktori LDAP
> tidak bisa dibaca karena `ldap.service-dn`/`service-password` kosong. **Itu SALAH**, dan
> sempat membuat kami mengejar kredensial yang sebenarnya **tidak dibutuhkan**.

**Penyebab sebenarnya — quirk eDirectory pada FILTER, bukan izin baca.** Dibuktikan dengan
`ldapsearch` anonim: bind anonim **bisa** membaca **977 entri** `inetOrgPerson` beserta
atributnya (`sn`, `mail`, `uid` terbaca; **nama lengkap ada di `sn`**). Yang membuat hasil nol:
kalau filter `OR` memuat predikat atas atribut tertentu, **SELURUH pencarian mengembalikan nol**
— bukan hanya cabang itu yang diabaikan.

| | Atribut |
|---|---|
| **MERACUNI** (hasil jadi 0) | `cn`, `displayName`, `title`, `ou`, `employeeNumber`, `workforceID`, `departmentNumber` |
| **AMAN** | `sn`, `givenName`, `mail`, `uid`, `badgeUser` |

Bukti: `(|(sn=*arya*))` → 10 entri; `(|(sn=*arya*)(cn=*arya*))` → **0 entri**.

`cn` memang RDN-nya (`dn: cn=itproject,o=users`) sehingga pola bind login `cn={0},o=users`
**tetap benar** dan login tidak terpengaruh — tetapi `cn` **tidak dikembalikan sebagai
atribut**, jadi `(cn=*)` cocok nol. Itu sebabnya `ldap.search-filter=(...(cn=*))` mematikan
`fetchAll()`. Nilai `uid` sama dengan nilai `cn`, jadi detail orang yang baru login diambil
dengan `(uid={0})`.

**Yang diperbaiki:**
- `LdapService.searchUsers`: OR hanya atas atribut aman.
- `LdapService.authenticate`: ambil detail dengan `(uid=...)`, tetap di dalam try/catch
  sehingga **login tidak bisa terganggu** (yang mengautentikasi adalah bind-nya).
- `ldap.search-filter`: `(cn=*)` → `(sn=*)`, **di properties dalam jar DAN di
  `labcore/application.properties`** yang menimpanya — yang kedua ini yang sering terlupa.
  Di-backup lebih dulu ke `tpl-backups/application.properties.bak-ldapfilter-20260730-021804`.
- `/blims/api/employees` sekarang menggabungkan **Oracle HR (utama) + LDAP (pelengkap)**,
  digabung berdasarkan NIK sehingga tidak dobel. Data HR selalu menang; LDAP hanya mengisi
  kolom yang kosong (mis. nomor telepon yang tidak ada di view HR).
- Halaman `/blims/access/ldap` menyimpulkan dari **percobaan baca sungguhan**, bukan dari
  ada/tidaknya kredensial, dan mencantumkan daftar atribut peracun.

**Verifikasi:** cari "Erwan" → **1 hasil: `IT Project Engineer (Erwandi Akbar)`**
(`cn=itproject,o=users`, sumber LDAP). Gabungan tanpa duplikat: `AKBAR` → 8 (4 HR + 4 LDAP),
`arya` → 13 (7 HR + 6 LDAP), `LABORATORY` → 15 (HR), `133916` → 1 (HR).

**Akun service LDAP tetap belum ada, dan itu tidak menghalangi apa pun** — hanya berguna
untuk melengkapi atribut yang tidak terbaca anonim. **Jangan jadikan alasan kalau pencarian
kosong: periksa filternya lebih dulu.**

### MPS Manpower terisi 19 personel nyata dari Oracle HR — SELESAI (30 Jul 2026, commit `dadf564` + `105b18d`)

Cakupan dikonfirmasi client: department **TECHNICAL**, section **`LAB & ENVIRONMENT CONT`**
= **19 orang**. Sebelumnya MPS_PERSON **kosong sama sekali** dan hanya bisa diisi manual.

Tombol **"Ambil dari HR"** di halaman Manpower (`POST /blims/mps/person/sync-hr`, butuh
`canWrite`). **Pembagian kepemilikan kolom** — inilah yang menjaga penyetelan manual:

| Dimiliki HR (selalu disegarkan) | Dikelola lokal (TIDAK PERNAH disentuh sinkron) |
|---|---|
| `name`, `code`/NIK, `c1` jabatan, `c5` section, `c6` atasan (dari `POS_REPORT_TO`) | `c2` company, `c3` crew/shift, `c4` work time, `status` |

- Pencocokan lewat **NIK** (`MPS_PERSON.code` = HR `empl_id`).
- **Tidak ada yang dihapus.** Personel yang ada di MPS tapi tidak ada di HR dibiarkan dan hanya
  dilaporkan jumlahnya (bisa jadi personel kontrak/pihak ketiga).
- Kalau Oracle tidak bisa dihubungi, aksinya **berhenti tanpa mengubah apa pun** dan menampilkan
  pesan ORA aslinya — bukan diam-diam menghasilkan nol.

**Bug yang ditemukan saat pengujian dan sudah ditutup (`105b18d`):** kalau sebuah baris
kehilangan NIK (mis. seseorang mengosongkan Employee No. lewat form), sinkron tidak menemukan
pasangannya lalu **membuat baris baru** → orang yang sama muncul dua kali. Sekarang kalau NIK
tidak cocok, dicoba **pencocokan nama persis di antara baris yang NIK-nya kosong**; kalau ketemu
baris itu dipulihkan (NIK diisi dari HR), bukan diduplikasi. Dibatasi hanya pada baris tanpa NIK
dan harus sama persis, supaya tidak pernah menyambungkan dua orang berbeda.

**Verifikasi:** 0 → 19 baris; sinkron ulang idempoten (0 baru / 0 diperbarui / 19 sudah sama);
`crew`/`workTime`/`company` bertanda UJI terbukti **bertahan** melewati sinkron sementara nama
tetap dari HR; reproduksi kasus NIK-kosong → tetap 19 baris, NIK dipulihkan otomatis.
Jabatan yang masuk cocok dengan struktur HR (1 Manager, 1 Day Supervisor, 5 Supervisor Shift
A–D, 10 Analyst, 2 Officer Environment Control).

> **Catatan jujur:** selama pengujian saya sempat membuat **2 baris personel sampah** karena
> `id=` terkirim kosong (sehingga `savePerson` menganggapnya personel baru) dan sempat
> mengosongkan NIK satu personel nyata. Keduanya **sudah dibersihkan/dipulihkan** dan diperiksa
> ulang: 19 baris, tanpa duplikat, tanpa sisa penanda `UJI`. Pelajarannya: kalau menguji
> `person/save` lewat curl, **selalu kirim `employeeNo`** — kalau tidak, NIK-nya terhapus.

### SUMBER DATA IDENTITAS — dikonfirmasi client 30 Jul 2026 (BACA INI SEBELUM KERJA ROLE/APPROVAL)

Informasi dari rekan pengelola sistem, lalu **diverifikasi langsung lewat JDBC**. Dua sumber
dengan peran berbeda — **jangan tertukar**:

| Sumber | Perannya |
|---|---|
| **LDAP** `ldap1.badaklng.com:389` (NetIQ eDirectory) | **HANYA login/autentikasi.** Baca direktorinya mati (butuh akun service) — dan itu **tidak memblokir** pekerjaan role management, karena bukan sumbernya. |
| **Oracle HR** `jdbc:oracle:thin:@//localhost:1521/XE`, user `hr_user` | **Data karyawan, jabatan, dan hierarki** → dipakai untuk **hak akses, approval, dan siapa-mengganti-siapa.** |

Oracle-nya **bukan** server korporat jarak jauh, melainkan **Oracle 11g Express di server
10.10.1.187 itu sendiri** (salinan data PeopleSoft). View-nya
**`HR_USER.PS_EMPL_ACTV_SIMPLE_V`** — **577 karyawan aktif, 18 department**, kolom:
`EMPL_ID`, `EMPL_NAME`, `DEPT_ID`, `DEPT_DESC`, `SECTION_ID`, `SECTION_DESC`, `POS_ID`,
`POS_DESC`, **`POS_REPORT_TO`**, `EMAIL`. Ada juga tabel `HR_USER.TBLPOSITION_TMP`.

**`POS_REPORT_TO` = POS_ID jabatan atasan.** Itu hierarkinya — kunci rantai approval dan
penentuan pengganti, bukan sekadar daftar nama.

**Masalah yang ditemukan: data itu TERSEDIA TAPI TIDAK TERPAKAI.** Koneksinya sehat
(`HikariPool-2` start tanpa error, tidak ada `ORA-`), tetapi satu-satunya pemakai
`HrEmployeeService` adalah `/admin/user-settings` dan `/lab-data/...` — **keduanya dialihkan
`BlimsOnlyFilter`** karena instance ini `app.blims-only=true`. Jadi tidak ada satu pun halaman
BLIMS yang bisa melihatnya. **Inilah sebab MPS Manpower kosong — bukan karena koneksi rusak.**

> **JEBAKAN:** koneksi Oracle ini gagal `ORA-00604 / ORA-01882 timezone region not found`
> tanpa `oracle.jdbc.timezoneAsRegion=false` (server ber-timezone UTC, Oracle 11g tidak
> mengenali region-nya). **Aplikasi sudah memasangnya** di
> `LaboratoryInventoryApplication.main()` baris 18 — **jangan dihapus**. Skrip/probe di luar
> aplikasi harus memasangnya sendiri (`java -Doracle.jdbc.timezoneAsRegion=false ...`), kalau
> tidak akan tampak seolah koneksinya rusak padahal tidak.
>
> Waspadai kegagalan senyap: `initialization-fail-timeout=-1` + `minimum-idle=0` membuat
> aplikasi tetap start walau Oracle mati, dan `HrEmployeeService` menelan **semua** exception
> lalu mengembalikan daftar kosong. "Tidak ada data karyawan" tidak pernah berarti
> "koneksinya sehat".

**Sudah dikerjakan (commit `dae030d`, LIVE):**
- **`BlimsHrService`** — service **baca-saja** di package `blims`, mengambil **10 kolom**
  (yang lama hanya 6 dan mengabaikan `POS_REPORT_TO`) plus **resolusi nama & jabatan atasan**
  lewat subquery `pos_id = pos_report_to`. Paginasi pola ROWNUM bersarang (Oracle 11g tidak
  punya `OFFSET/FETCH`). **Sengaja tidak menelan error**: `diagnosa()` melaporkan pesan ORA
  aslinya. `HrEmployeeService` lama **tidak disentuh**.
- **Halaman Administration → Data Karyawan (HR)** (`/blims/access/hr`, ROLE_ADMIN, murni
  baca): status koneksi, jumlah karyawan, pintasan per department, pencarian lintas
  NIK/nama/department/section/jabatan, dan tabel dengan **kolom Atasan**.
- Verifikasi: tersambung, 577 karyawan, 18 department, paginasi benar (51–75 dari 577),
  `q=PRODUCTION` → 21 orang, tanpa login 302, nol error console, tidak ada sel kosong.
  Pemeriksaan tampilan sengaja **metrik saja tanpa screenshot** karena halaman ini memuat
  data pribadi karyawan.
- Keamanan terkait: konsol H2 menampilkan **kedua** datasource (H2 + Oracle HR), jadi
  pembatasan `/h2-console` ke ROLE_ADMIN ikut melindungi data HR.

**Konsekuensi rencana:** kebutuhan "manajer/supervisor bisa akses, analis tidak; supervisor
cuti bisa diganti" **bisa dijawab dari data ini** (jabatan + `POS_REPORT_TO`) dan **tidak harus
menunggu porting ke platform `blims-gitea`**. Ini mengubah pertimbangan di `docs/ROADMAP.md`.

### Keamanan: 4 temuan audit ditutup — SELESAI (30 Jul 2026, commit `2ee5764` + `ccba07c`)

| Temuan | Tindakan |
|---|---|
| **`/h2-console/**` `permitAll` + `frameOptions` dimatikan** (prioritas tertinggi) | `/h2-console/**` dikeluarkan dari `permitAll` dan **digabung ke aturan `ROLE_ADMIN`** yang sudah ada. Konsolnya **tidak dimatikan** — hanya perlu login admin, supaya rekan kerja yang memakainya tidak kehilangan alat. Terbukti: tanpa login → 302 ke `/login`; sesudah login admin → 200 dengan judul "H2 Console". |
| `frameOptions().disable()` | jadi **`sameOrigin()`**. Diperiksa dulu: satu-satunya pemakai `<iframe>` adalah pratinjau dokumen QMS (`qms-docdetail`, `qms-induk-detail`, `qms-mreport-detail`) yang menunjuk ke `/blims/qms/docs/file/...` alias same-origin — jadi tetap jalan. Header sekarang `X-Frame-Options: SAMEORIGIN`, dan pratinjau PDF tetap HTTP 200. |
| Tidak ada timeout sesi | `server.servlet.session.timeout=60m` di `application.properties` **dalam jar** (terekam di git). Bisa ditimpa dari `labcore/application.properties` tanpa build ulang. |
| `User.toString()` mencetak `password` | Nilainya diganti penanda `***DISENSOR***`. Yang bocor ada di `UserBuilder.toString()`. |

**Yang sengaja BELUM:** CSRF (masih `csrf.disable()`) — menyalakannya membuat setiap POST tanpa
token gagal dan aplikasi ini punya ratusan form, jadi perlu inventarisasi seluruh POST
(termasuk yang lewat JavaScript) lebih dulu. Alasan itu ditulis permanen sebagai komentar di
atas bean `securityFilterChain` supaya tidak ada yang mengembalikannya tanpa sadar. Kontrol
sesi ganda juga belum — belum jelas diinginkan, bisa mengganggu yang membuka di dua perangkat.
Akun `admin/admin123` **sengaja dibiarkan** atas permintaan user (untuk pengembangan).

> **Perlu diberitahukan ke rekan kerja:** konsol H2 di `/h2-console` sekarang **minta login dan
> hanya bisa dibuka akun ber-role ADMIN**. Sebelumnya bisa langsung dibuka tanpa login.

Status lengkap ada di `docs/KEAMANAN.md` (tabel temuan sudah diubah jadi tabel status).

### MPS: section Training dihapus — SELESAI (30 Jul 2026, commit `f3bbab5`)

Permintaan client. Dihapus: item nav Training, halaman `GET /blims/mps/training` beserta
perakitan datanya, `POST .../save` + `.../{id}/delete`, dan template `mps-training.html`.
Nav MPS sekarang tinggal Dashboard / Manpower / Schedule.

**Sengaja dipertahankan — penting supaya tidak salah paham nanti:**
- **Data `blims_master_item` module `MPS_TRAINING` TIDAK dihapus.** Section-nya hilang,
  datanya tetap ada. Halaman + template bisa dipulihkan dari riwayat git.
- **Kode roster `T` = Training di Schedule** beserta hitungannya di dashboard tetap ada. Itu
  status **ketersediaan** orang pada hari tertentu (sejajar Cuti/Medical/Dinas), bukan bagian
  dari section Training — menghapusnya akan merusak data jadwal yang sudah memakai kode itu.
  Jadi kalau di dashboard MPS masih terlihat tulisan "Training", itu memang disengaja.
- **QMS Training Record** (kategori Personnel & Competency) sama sekali tidak disentuh.

`GET /blims/mps/training` dibiarkan hidup sebagai **pengalihan** ke `/blims/mps` supaya
tautan/bookmark lama tidak berujung 404 (terbukti 302). `POST .../save` sekarang 404.

### Master Parameter Uji: sisa data demo dinonaktifkan — SELESAI (30 Jul 2026, commit `2377865`)

User memberi izin dengan syarat "hati hati agar tidak ada data yang hilang". **Tidak ada satu
baris pun dihapus** — total tetap **58**, sekarang 47 aktif + 11 nonaktif.

**Halaman baru: Administration → Master Parameter** (`/blims/access/parameter`, ROLE_ADMIN).
Menampilkan seluruh parameter beserta **pemakaiannya** (berapa hasil uji sampel memakainya +
substance mana yang mendaftarkannya), dengan tombol Nonaktifkan/Aktifkan. **Sengaja tidak ada
tombol hapus** di controllernya.

**Kenapa nonaktifkan, bukan hapus:** pencarian nama/satuan/batas spesifikasi di seluruh
aplikasi bekerja dengan mencocokkan **kode**, dan pencarian itu tidak disaring — jadi baris
nonaktif tetap ditemukan dan sampel lama tetap menampilkan keterangannya. Kalau dihapus,
informasi itu hilang permanen.

**Penyaringan hanya di daftar pilihan** (3 tempat): dropdown Runsheet, daftar centang
parameter di Register (lewat `addMasters`), dan daftar Validasi & Verifikasi / Estimasi
Ketidakpastian. **Sengaja TIDAK disaring:** `/blims/maintenance/general?tab=tests` — itu
halaman kelola masternya sendiri, kalau disaring yang nonaktif jadi tak terjangkau. `coa.html`
dan `report.html` memakai atribut `tests` milik sendiri (hasil uji sampel, bukan master),
jadi tidak terpengaruh.

**Hasil pemeriksaan sebelum menyentuh apa pun — dan ini mengubah rencana:**

| Temuan | Tindakan |
|---|---|
| **`ABAMECTIN` ternyata dipakai 6 hasil uji nyata** (padahal disebut sebagai data demo) | **TIDAK disentuh**, tetap aktif |
| `APC`, `APPEARANCE`, `E_COLI`, `GC`, `HEAVY METALS`, `PH`, `TEMPERATURE`, `CROSS_TEST_DEST` punya hasil uji | tetap aktif |
| 35+ parameter `W-*` direferensikan substance `WL-*` (kode train P31/P36/P48/P49 — jelas milik Badak) | tetap aktif |

**11 yang dinonaktifkan** (semuanya nol pemakaian, jelas bukan parameter lab LNG):
`ALDRIN`, `ALLETHRIN`, `BLOOD-CBC`, `CANNABINOIDS`, `CAPTAN`, `CARBOFURAN`, `CYPROCONAZOLE`,
`DIELDRIN`, `MALAOXON`, `MALATHION`, `MASTITIS`.

**10 yang belum terpakai tapi SENGAJA DIBIARKAN AKTIF** karena bisa jadi kegiatan/mekanisme
lab yang sah — **butuh konfirmasi lab**: `BALVERIFY` (Balance Verification), `BOILING_RANGE`,
`COLOUR_HAZEN`, `CHLORIDE PROC`, `CHLORATE`, `WEIGH`, `DILUTION`, `CALCULATION`,
`COND_QUALIFY`, `CROSS TEST SOURCE` (yang terakhir ini pasangan `CROSS_TEST_DEST` yang
terpakai — jangan diutak-utik).

**Cara membalikkan:** buka Administration → Master Parameter, cari kodenya, klik **Aktifkan**.
Sudah diuji bolak-balik pada `MASTITIS`: diaktifkan → muncul lagi di daftar Validasi;
dinonaktifkan → hilang lagi; di halaman kelola master selalu terlihat.

**Verifikasi:** daftar Validasi & Ketidakpastian 58→47 tanpa nama demo; dropdown Runsheet
48 opsi tanpa nama demo; halaman kelola master tetap memuat semuanya; Result Entry /
Validation / Approval / Reporting / Preparation semua HTTP 200 tanpa error; dan
`/blims/api/sample-detail` untuk 4 sampel nyata tetap mengembalikan nama, satuan, batas
spesifikasi, dan hasil dengan lengkap.

### Alert deadline sampel di Lab Data — SELESAI (30 Jul 2026, commit `d6e338f`)

Menutup salah satu temuan audit yang tercatat belum ditindaklanjuti. Sebelumnya
`collectNotifications()` **hanya** menyurfacekan catatan yang memuat `REJECT` /
`BACK TO ANALYST`; Target Completion Date pada sampel tidak pernah dipakai untuk
mengingatkan apa pun, jadi keterlambatan baru ketahuan saat sampelnya dibuka satu per satu.

- `deadlineSamples(limit)` di `BlimsController`: sampel yang **belum berstatus `Reported`**
  dan batas waktunya terlewat atau tinggal ≤ 7 hari. Batas waktu dari `targetCompletionDate`;
  kalau kosong dipakai `dueDate` dan barisnya ditandai `dariDueDate` supaya jelas angkanya
  berasal dari mana. Kelas `over` / `today` / `soon` (≤3 hari) / `week` (≤7 hari), urut paling
  mendesak di atas, `highPriority` di depan bila sisa harinya sama.
- `collectNotifications()` menyisipkan baris batas waktu **sebelum** baris REJECT supaya badge
  lonceng ikut menghitungnya. **Bentuk balikan tetap `List<String>`** — lonceng di
  `layout.html` (fragment `shell`, id `ldNotifBadge`) hanya memakai `list.length`, jadi bentuk
  ini tidak boleh diubah.
- Perilaku lama dipisah ke `rejectNotes()`; halaman `/blims/notifications` memakai itu saja
  untuk daftar catatan, supaya baris batas waktu tidak tampil dua kali.
- `templates/blims/notifications.html` jadi dua bagian: tabel batas waktu (KPI Terlewat /
  Jatuh Tempo Hari Ini / Total, plus kolom Sampel, Substance, Status, Analis, Batas Waktu,
  Sisa) dan daftar catatan rejection yang sudah ada.

**Langsung berguna:** begitu di-deploy, terlihat **14 sampel client sudah melewati batas
waktu** — terlama 14 hari (bertanda PRIORITAS, status masih *Prepared*), tersebar di tahap
Prepared/Tested/Validated/Approved, banyak yang analisnya *belum ditugaskan*. Badge lonceng
naik dari 1 jadi 9+. Ini angka nyata, bukan data uji.

Verifikasi: 26 halaman disapu ulang → nol regresi; bentuk `/blims/api/notifications` tetap
array of string (15 item); nol error console/page pada pemeriksaan Puppeteer.

### Sample Workflow: tombol Back/Next antar tahap — SELESAI (30 Jul 2026, commit `1af487a` + `0b26af2`)

Permintaan client: dari satu tahap (Register Sample → Reception and Allocation →
Preparation → Result Entry → Validation → Approval → Reporting and Invoicing) bisa
langsung lanjut/kembali tanpa balik ke topbar dulu.

- `BlimsController.workflowStep(active)`: helper baru, urutan & label diambil
  **langsung** dari kategori `"workflow"` di `NAV_MENU` yang sudah ada — tidak ada
  urutan terpisah yang bisa berbeda dari topbar. Mengembalikan map berisi
  `dalamAlur`, `posisi`, `total`, `prevUrl`/`prevNama`, `nextUrl`/`nextNama`.
- Fragment baru `layout.html :: workflowNav(active)`, dipasang di bawah `.xl-title`
  di ketujuh halaman tahap. Gaya `.xl-wfnav`/`.xl-wfbtn`/`.xl-wfstep` di `blims.css`.
- **Dua bug ditemukan & dibetulkan sebelum fitur ini benar-benar tampil**:
  1. `th:if` dan `th:with` di elemen `<div>` yang sama — urutan pemrosesan atribut
     Thymeleaf baku memproses `th:if` (tier 3) **sebelum** `th:with` (tier 4), jadi
     `${wf.dalamAlur}` dievaluasi sebelum `wf` sempat terisi → fragment senyap total
     di semua halaman, tanpa error. Dibetulkan dengan memisah: `th:with` di
     `<th:block>` pembungkus, `th:if` di `<div>` anaknya.
  2. Setelah (1) dibetulkan, tahap pertama & terakhir (`register`, `reporting`)
     masih melempar `SpelEvaluationException EL1008E: Property 'prevUrl'/'nextUrl'
     cannot be found` — `workflowStep()` cuma `put()` key itu KALAU ADA, dan Spring
     `MapAccessor` (penangan sintaks titik `wf.prevUrl` untuk `Map`) menyerah kalau
     key itu memang tidak pernah di-`put()` (`containsKey()` false), lalu jatuh ke
     `ReflectivePropertyAccessor` yang tidak menemukan getter di `LinkedHashMap` →
     exception. Dibetulkan dengan selalu `put()` keempat key itu (`null` kalau
     tidak berlaku) supaya `containsKey()` selalu true.

Terverifikasi di ketujuh halaman: `register` cuma tombol Next (Tahap 1/7), 5 tahap
tengah punya Back+Next dengan label & URL tetangga yang benar, `reporting` cuma
tombol Back (Tahap 7/7). Tidak ada halaman terpotong/error setelah kedua bugfix.

### Topbar 5 modul: gradasi hijau tua + ukuran diperbesar + logo putih — SELESAI (30 Jul 2026, commit `9f487b1`)

Permintaan client: bar putih paling atas (logo, Pilih Module, dll) terlihat terpisah dari
bar menu navy/hijau tua di bawahnya, dan ukurannya kekecilan.

- `.ld-head`/`.qms-head`/`.mps-head`/`.inv-head`/`.mnt-head` (5 file layout module):
  `background` dari `#fff` jadi `linear-gradient(180deg, #1c483f 0%, #14312c 100%)` —
  titik akhir gradasi PERSIS `var(--xl-navy)` (`#14312c`, yang sebenarnya warna hijau tua
  bukan navy meski nama variabelnya begitu) supaya menyatu tanpa sambungan dengan nav bar
  di bawahnya. `border-bottom` dihapus (sudah tidak perlu, dua bar sekarang satu kesatuan
  visual). Padding `10px 18px` → `18px 28px`, logo `34px` → `46px`, judul `14px` → `17px`,
  semua teks/ikon header disesuaikan jadi putih/`rgba(255,255,255,.82)` untuk kontras di
  latar gelap (sebelumnya abu-abu `#6b7a76` untuk latar putih).
- Logo: dibuat `logo-badak-lng-white.png` (silhouette putih penuh dari logo asli,
  alpha channel dipertahankan) khusus untuk header yang sekarang gelap.
- `.ld-nav`/dst `top: 55px` → `82px` (offset sticky nav disesuaikan dengan tinggi header
  baru — diukur nyata lewat Puppeteer: head 82px + nav 44px).
- Diverifikasi di 5 halaman (`/blims`, `/blims/qms`, `/blims/mps`, `/blims/inv`,
  `/blims/mnt`): HTTP 200, nol error console, gradasi & logo tampil benar.

### Laboratory Data: panel kanan sticky supaya tidak jadi ruang kosong — SELESAI (30 Jul 2026, commit `4a3819c`)

Keluhan client: halaman Laboratory Data (dashboard dll) terasa banyak ruang kosong dan
tidak rapi. Penyebab: `.xl-body { align-items: flex-start }`, jadi panel kanan
(`.xl-quick` di dashboard "Fast Track", `.xl-actions` di 20 halaman termasuk seluruh
Sample Workflow, `.xl-filter` di 16 halaman list) selalu jauh lebih pendek daripada
konten kiri (tabel/form panjang) — sisa area di kanan jadi latar kosong sampai bawah
begitu discroll.

- `blims.css`: `.xl-quick, .xl-actions, .xl-filter { position: sticky; top: 132px; }`
  (132px = head 82px + nav 44px + sedikit jarak). Dimatikan lagi (`position: static`) di
  `@media (max-width: 900px)` karena di situ `.xl-body` sudah ditumpuk vertikal.
- Diverifikasi: rail tetap menempel benar (`top` terukur 132px) di dashboard & Register
  saat discroll 900px; disapu ke 14 halaman lain (7 tahap workflow + lab-management/
  modules/contact-person/lab-layout/access/notifications) — nol error; mobile 480px
  kembali `position: static` sesuai harapan.

### Module baru: Environment Control — SELESAI (30 Jul 2026, commit `79aa98d`+`e98c94c`+`119f8f5`)

Sebelumnya kartu "Environment Control" di halaman Module Selection berstatus
`available=false` ("Coming Soon"). Permintaan client: aktifkan sebagai tempat penyimpanan
seluruh data laboratory berbentuk kartu-kartu folder — di dalam folder bisa unggah berkas
yang direvisi bersama (riwayat versi), dan bisa diunggah versi bertanda tangan.

- `BlimsEnvController.java` (module berdiri sendiri seperti QMS/MPS/Inventory/
  Maintenance, `env-layout.html` sendiri, ikut skema gradasi topbar di atas). Tanpa tabel
  baru — 4 kunci module baru di `blims_master_item`: `ENV_FOLDER` (folder, dibuat bebas
  oleh pengguna — bukan kategori tetap, karena modul ini memang dimaksudkan sebagai
  penyimpanan umum), `ENV_DOC` (dokumen per folder), `ENV_DOCVER` (riwayat versi per
  dokumen — versi lama TIDAK PERNAH dihapus/ditimpa, ditandai Superseded), `ENV_DOCLOG`
  (log aktivitas). Pola upload/revisi/serve-file disalin persis dari
  `BlimsQmsDocController` (Akta & SK) yang sudah terbukti jalan.
- **Tanda tangan dokumen**: memakai alur B-Sign yang sama seperti QMS Monthly Report
  (bukan e-signature dalam aplikasi) — unduh berkas terbaru → tanda tangani lewat sistem
  B-Sign PT Badak NGL yang sebenarnya → unggah hasilnya kembali di `/sign-upload`, jadi
  versi aktif baru + status dokumen otomatis `Approved`.
- Folder kosong & dokumen bisa dihapus bersih (bukan cuma arsip) — folder hanya boleh
  dihapus kalau 0 dokumen di dalamnya (kalau berisi disuruh arsipkan saja), dokumen
  dihapus beserta seluruh riwayat versi + log + berkas fisik di disk. Ditambahkan bukan
  cuma untuk bersih-bersih data uji, tapi juga fitur wajar (folder/dokumen salah buat
  harus bisa dihapus).
- `BlimsLandingData.java`: `Environment Control` diaktifkan (`available=true`,
  `url=/blims/env`, badge "Available", deskripsi diperbarui sesuai isi sebenarnya).
- **Dua bug ditemukan & dibetulkan lewat pengujian end-to-end (Puppeteer, bukan cuma
  baca kode)** sebelum fitur ini dianggap selesai:
  1. `envToggle()` (buka form "Tambah Folder"/"Unggah Dokumen") memakai
     `setTimeout(() => firstField.focus(), 30)` tanpa syarat — kalau pengguna (atau
     automation) sudah pindah ke field lain sebelum 30ms itu lewat, fokus DIREBUT
     PAKSA balik ke field pertama DI TENGAH-TENGAH mengetik, membuat sisa teks yang
     sedang diketik "lompat" ke field yang salah (nama folder tercampur dengan
     deskripsinya). Dibetulkan dengan mengecek `el.contains(document.activeElement)`
     sebelum merebut fokus.
  2. Beberapa ternary Thymeleaf (`th:text="${cond} ? 'x' : folder.description"`)
     lupa membungkus cabang `false` dengan `${...}` — merender STRING LITERAL nama
     variabelnya sendiri (mis. teks "folder.description" tampil apa adanya di
     halaman) alih-alih nilai sebenarnya. Dibetulkan di 5 titik di 2 file
     (`env-doclist.html`, `env-docdetail.html`).
- Diverifikasi penuh lewat Puppeteer: buat folder → isi nama/deskripsi tampil PERSIS
  seperti yang diketik → unggah dokumen → unggah revisi → unggah PDF bertanda tangan
  (status jadi Approved) → riwayat 3 versi → preview berkas HTTP 200 `application/pdf`
  → hapus dokumen → hapus folder → kembali ke 0 folder bersih. Nol error console/page
  di seluruh alur. Kartu di Module Selection terverifikasi "Available" (4/7 modul aktif).

### Nav bar 6 modul: ditengahkan + diperbesar; elemen konten diperbesar — SELESAI (30 Jul 2026, commit `a39628a`+`97310da`)

Keluhan client (sesi lanjutan setelah gelombang gradasi topbar): nav bar (baris menu
navy/hijau tua di bawah header) terasa banyak ruang kosong di kanan karena item menu
rapat ke kiri, dan elemen di seluruh halaman module terasa kekecilan.

- **Nav bar ditengahkan** (`justify-content:center`) di keenam module: Laboratory Data
  (`.ld-cats`), QMS (`.qms-cats`), MPS (`.mps-nav`), Inventory (`.inv-nav`), Maintenance
  (`.mnt-nav`), Environment Control (`.env-nav`). Paling terasa di module dengan sedikit
  item menu (MPS 3 item, Inventory 4 item, Environment Control 1 item) — sebelumnya
  separuh bar kanan kosong total, sekarang menu duduk di tengah secara visual.
- **Ukuran nav bar diperbesar** di keenamnya: font item 12.6px → 14px, padding
  12px 14px → 16px 22px, ikon 16px → 18px — supaya sepadan dengan header yang sudah
  diperbesar di gelombang sebelumnya (logo 46px, judul 17px).
- **Elemen konten diperbesar** secara konsisten di tiap module (bukan blind find-replace
  angka px — tiap perubahan dikutip persis per blok CSS lalu di-assert unik sebelum
  diganti, supaya tidak salah kena selector lain yang kebetulan angkanya sama):
  judul kartu (`h3`/`cardhead`) ~13.5-15.5px → ~15-16.5px, teks deskripsi ~11.8-12px →
  ~12.6-12.8px, angka KPI/statistik 18-25px → 19.5-27px, label KPI ~11-11.8px → ~11.8-
  12.6px, tombol (`qms-btn`/`mps-btn`/`mnt-btn`/`env-btn`) font ~12.4-12.5px → ~13.3-
  13.4px dengan padding lebih lega, tombol aksi kecil di tabel (`*-act`) ~11.2-11.6px →
  ~12.1-12.4px, badge status ~10.5px → ~11.2px, sel tabel Maintenance/Inventory 12.2px
  → 13px. Berlaku juga di `blims.css` primitif bersama Laboratory Data: `.xl-table`
  12.8px → 13.4px, `.xl-act` 12.7px → 13.4px (padding lebih lega), `.xl-field`
  label & input 12.3-12.8px → 13-13.4px, `.xl-widget .wtitle` 13px → 14.2px, `.xl-title`
  (judul halaman) 22px → 24px.
- Karena Inventory memakai ulang design system Maintenance (`mnt-layout :: styles`),
  perbesaran `.mnt-*` otomatis ikut memperbesar tampilan Inventory tanpa patch terpisah.
- Diverifikasi: screenshot visual di kelima module + Environment Control (nav
  tertengah & lebih besar, kartu/KPI/tombol/badge terlihat lebih lega) dan disapu ke
  17 halaman (dashboard + list/detail tiap module) — HTTP 200 semua, nol error
  console/page, nol overflow horizontal (`scrollWidth - clientWidth = 0` di semua
  halaman) sehingga dipastikan tidak ada teks/tabel yang jadi kepotong akibat
  ukuran yang diperbesar. Mobile (390px) dicek ulang di 3 module — burger menu &
  tumpukan vertikal tetap berfungsi normal.

### Topbar dikecilkan lagi + QMS wajib 1 baris — SELESAI (30 Jul 2026, commit `6050cf2`+`d756eb4`)

Setelah gelombang perbesaran topbar sebelumnya, client bilang topbar jadi kegedean,
dan nav QMS (7 kategori) sampai pecah 2 baris di lebar layar umum. Diverifikasi
nyata lewat Puppeteer (bukan tebakan): pada lebar 1280-1536px, `.qms-nav` tingginya
108px (2 baris); mestinya ~39-54px (1 baris).

- Nilai baru ditentukan dengan **inject CSS langsung di browser lalu ukur
  `getBoundingClientRect()`** sebelum di-deploy — kombinasi PALING BESAR yang masih
  memuat ketujuh kategori QMS dalam 1 baris di 1280px DAN 1366px: font 12.2px,
  padding 10px 12px, gap 4px, ikon 15px. Header: padding 18px 28px → 14px 24px,
  logo 46px → 40px (lalu 38px, lihat bawah), judul 17px → 15.5px.
- Offset sticky ikut disesuaikan (diukur ulang, bukan ditebak): header+nav baru
  68px+39px, nav sticky `top` 82px→68px, panel kanan sticky (`.xl-quick`/
  `.xl-actions`/`.xl-filter`) 132px→112px.
- Diverifikasi: `.qms-nav` height = 39px (1 baris) di 1280/1366/1440/1536/1600/1920px
  semuanya; sapuan 17 halaman nol error & nol overflow horizontal.

### My Account: bug routing + halaman baru + poles header — SELESAI (30 Jul 2026, commit `51c41b0`)

Tiga temuan client sekaligus dalam satu sesi lanjutan:

1. **Topbar direvisi lagi**: client klarifikasi maunya ukuran topbar mengikuti
   header halaman login (`.lp-nav`: padding 12px 28px, logo 38px, judul 16px) dan
   halaman Module Selection (`.ms-top`: padding 16px 28px, logo 36px, judul 14.5px)
   — "cuma agak gedein sedikit, agar di QMS itu muat". Nav bar yang sudah dikecilkan
   di atas (12.2px/10px12px, muat di 1280px) ternyata SUDAH dekat dengan referensi
   ini; yang digeser lagi cuma logo header 40px→38px supaya pas dengan `.lp-brand
   img` (38px).
2. **Bug ditemukan**: tombol "My Account" di SEMUA module (QMS/MPS/Inventory/
   Maintenance/Environment Control) memakai link yang sama, `/blims/access/password`
   — halaman itu dirender dengan shell Laboratory Data, jadi klik My Account dari
   module manapun selalu "menyeret" pengguna keluar masuk ke Laboratory Data.
   **Perbaikan**: halaman account baru `blims/account.html` + `GET/POST
   /blims/account` di `BlimsController` — berdiri sendiri, TIDAK memakai shell
   module manapun (header sendiri, netral, ukuran mengikuti `.ms-top`). Isinya:
   Informasi Akun (nama lengkap, username, email, ID karyawan, departemen, telepon,
   bergabung sejak, peran — SEMUA diambil langsung dari baris `User` yang login,
   tidak ada satu pun yang dikarang) + form Ubah Kata Sandi (logika sama persis
   dengan `/blims/access/password` lama, yang TETAP ada apa adanya karena masih
   dipakai menu Administration > Access milik Laboratory Data sendiri). Link "My
   Account" di keenam module diarahkan ke `/blims/account`.
3. **Tombol "History" dihapus** dari header Laboratory Data (satu-satunya module
   yang punya tombol itu — client bilang tidak penting).
4. **Tombol header dirapikan**: notif/Help/Pilih Module/Account/Logout yang
   sebelumnya cuma ganti warna teks saat hover, sekarang punya area klik bundar
   (`padding:7px; border-radius:9px`) dengan latar `rgba(255,255,255,.12)` saat
   hover — target klik lebih besar dan lebih terlihat sebagai tombol, bukan cuma
   ikon polos.
- Diverifikasi: klik "My Account" dari keenam module semuanya mendarat di
  `/blims/account` (bukan lagi `/blims`); halaman account menampilkan data asli
  admin (Administrator Lab, EMP-001, Laboratory Management, dst) dari tabel `User`;
  tombol History terkonfirmasi hilang; screenshot hover menunjukkan latar bundar
  tampil benar; sapuan 17 halaman nol error & nol overflow horizontal.

### Topbar FINAL: kembali 2 bar (putih + hijau), menu di tengah — SELESAI (30 Jul 2026, commit `bc35988`)

Bentuk akhir topbar setelah beberapa putaran revisi client. Client minta **kembali ke
bentuk 2 bar seperti semula** — bar atas PUTIH, bar bawah HIJAU — tapi menu tetap di
TENGAH (hasil revisi sebelumnya yang dia suka), bar dibuat semenarik mungkin, tingginya
dikurangi ("kebesaran ke bawah"), dan teks nav diperbesar untuk semua module **kecuali
QMS** (QMS dibiarkan kecil karena 7 kategorinya sudah mentok agar tetap 1 baris).

Jadi gelombang "gradasi hijau tua menyatu" (commit `9f487b1`) **dibatalkan** — header
kembali putih. Yang dipertahankan dari revisi-revisi sebelumnya: menu di tengah, dan
ukuran nav QMS yang sudah dikalibrasi agar muat 1 baris.

- **Bar atas (putih)**: `padding 9px 24px`, `background #fff`, `border-bottom 1px solid
  #e8edec`, logo **kembali ke versi BERWARNA** (`logo-badak-lng.png` — versi putih hanya
  cocok di latar gelap), judul 15px navy, subjudul 10.5px abu. Tinggi terukur **55px**
  (sebelumnya 68px).
- **Bar bawah (hijau)**: `linear-gradient(180deg,#17423a,#14312c)` + `box-shadow 0 3px
  12px rgba(9,32,28,.16)` — gradasi halus + bayangan memberi kesan bertingkat terhadap
  bar putih di atasnya. Menu tetap `justify-content:center`.
- **Teks nav diperbesar** (semua kecuali QMS): 12.2px → **14px**, padding 10px 12px →
  **13px 22px**, ikon 15px → **19px**. Tinggi nav terukur **48px**. QMS tetap 12.2px /
  10px 12px → tinggi 39px.
- **Item aktif** dapat garis bawah teal + latar tipis `rgba(255,255,255,.07)`.
- **Tombol header** disesuaikan untuk latar putih: ikon abu `#5a6b66` dengan hover
  teal + latar `#eef6f5`; "Pilih Module" jadi pil teal (`#eaf5f3` + border `#cfe6e1`,
  hover jadi solid `#0e9384`). Lonceng QMS & burger juga ikut disesuaikan.
- Offset sticky nav 68px → **55px** (menyesuaikan tinggi header baru).
- Nilai-nilai di atas **diukur dulu lewat injeksi CSS di browser** (bukan tebakan)
  sebelum dipatch — memastikan QMS tetap 1 baris pada 1280/1366/1600px.
- Diverifikasi: `.qms-nav` = 39px (1 baris) di 1280/1366/1440/1536/1600/1920px;
  screenshot keenam module menunjukkan 2 bar yang rapi; sapuan 17 halaman nol error
  & nol overflow horizontal; mobile 390px (burger + tumpukan vertikal) tetap normal.

### Topbar jadi SATU bar hijau + dashboard Lab Data dikembangkan — SELESAI (30 Jul 2026, commit `2d738b8`)

**Bentuk topbar FINAL** (menggantikan bentuk 2-bar putih+hijau di commit `bc35988`).
Client: "ukuran top bar nya udah pas" — tinggi TIDAK boleh berubah — "tapi bar putihnya
jadi hijau juga, jadi cuma ada 1 top bar hijau dengan ukuran 2 top bar ini", logo Badak
LNG diperbesar, teks menu diperbesar, tombol-tombol disesuaikan.

- Header ikut hijau dengan gradasi **menyambung** ke nav (`#1e5047 → #1a463d` lalu
  `#1a463d → #14312c`) sehingga terbaca sebagai **satu bar** tanpa garis batas.
  Logo kembali ke versi PUTIH (latar gelap lagi).
- Logo **36px → 42px**, judul 15px → 16px. Header padding 9px 24px → 6px 26px sehingga
  tinggi header tetap ~54px meski logonya lebih besar.
- Teks menu **14px → 15px** (padding 13px 22px → 12px 22px, ikon 19px → 20px) untuk
  Lab Data/MPS/Inventory/Maintenance/Environment Control. **QMS tetap 12.2px** sesuai
  permintaan client (7 kategori sudah mentok).
- Tombol header disesuaikan untuk latar hijau: ikon putih transparan dengan hover
  `rgba(255,255,255,.15)`, "Pilih Module" jadi pil putih-transparan (hover solid teal),
  lonceng QMS & burger ikut menyesuaikan, dan **kotak pencarian QMS** dibuat
  putih-transparan agar terbaca di atas hijau.
- Tinggi total terukur **54 + 47 = 101px** (praktis sama dengan 55+48=103px yang client
  bilang "pas"). Offset sticky nav 55px → 54px, panel kanan sticky 112px → 110px.
- Diverifikasi: `.qms-nav` tetap **39px (1 baris)** di 1280/1366/1440/1536/1600/1920px.

**Dashboard Laboratory Data dikembangkan** — client: "kek kurang rapih gitu, dan kurang
aja gitu". Sebelumnya isinya hanya 3 tabel polos + panel tren, tanpa ringkasan apa pun,
jauh lebih miskin dari dashboard module lain.

- **Hero** (ikon + "User Dashboard" + sapaan nama + tanggal Indonesia + "N dari M sampel
  sedang diproses") — pola yang sama dengan MPS/Inventory/Maintenance.
- **Enam kartu KPI yang bisa diklik**, SEMUA angkanya dihitung dari data nyata di
  `BlimsController.dashboard()` (tidak ada angka karangan): Total Sampel, Sedang
  Diproses (`!sampelSelesai(status)`), Melewati Batas Waktu (`deadlineSamples()` kelas
  `over`), Jatuh Tempo ≤ 7 Hari (kelas selain `over`), Instrumen Tidak Beroperasi
  (master INSTRUMENT berstatus *Out of Service*), Bahan Perlu Re-Order (master MATERIAL
  berstatus *Re-Order*). Tiap kartu menautkan ke halaman terkait.
- **Panel "Perlu Perhatian — Batas Waktu Terdekat"**: 5 sampel paling mendesak dengan
  lencana sisa waktu berwarna (over/today/soon/week) + penanda PRIORITAS. Sumbernya
  `deadlineSamples()` yang sama dengan lonceng notifikasi, jadi angkanya konsisten.
  Panel ini **hanya muncul kalau memang ada** isinya.
- Judul tiap widget dikasih sub-teks jumlah baris ("56 baris", "5 tidak beroperasi",
  "5 perlu re-order") supaya jelas isinya berapa.
- Angka nyata saat deploy: 34 sampel total, 31 sedang diproses, **14 melewati batas
  waktu** (cocok dengan temuan lonceng notifikasi sebelumnya), 5 instrumen tidak
  beroperasi, 5 bahan perlu re-order.
- Diverifikasi: sapuan 17 halaman HTTP 200, nol error console, nol overflow horizontal;
  panel kanan sticky terukur tepat di 110px; mobile 390px tetap normal.

### LDAP: hasil pemeriksaan 30 Juli 2026 — pencarian direktori TIDAK berfungsi

Diperiksa atas permintaan user ("ambil data LDAP lalu integrasikan").

| | |
|---|---|
| Server | `ldap1.badaklng.com:389` = **10.10.1.1** (sama dengan `ptbmail`), **NetIQ eDirectory 8.8 SP8** |
| Base DN | `o=users` (ada dan terbaca — jadi Base DN-nya benar) |
| Pola bind login | `cn={0},o=users` |
| **Port 8082** | **Bukan LDAP.** Itu **Paperless-ngx** (Django, `/accounts/login/`). Ingatan soal "LDAP di 8082" keliru. |

**Dua hal berbeda, jangan tertukar:**

1. **Login karyawan lewat LDAP — jalan.** Bind memakai password orang yang sedang login,
   tidak butuh akun service. Bahkan `LdapAuthenticationProvider` sudah menyimpan atribut
   LDAP (nama, NIK, bagian, jabatan) ke tabel `User` + `Worker` — **tetapi hanya pada login
   pertama** (di dalam `if (user == null)`), jadi tidak pernah di-refresh.
2. **Baca direktori — MATI.** `LdapService.searchUsers` / `fetchAll` butuh
   `ldap.service-dn` + `ldap.service-password`. **Keduanya kosong**, sehingga JNDI bind
   **anonim**; bind-nya *berhasil*, tetapi eDirectory tidak mengizinkan `[Public]` membaca
   entri `inetOrgPerson` → hasil **nol entri tanpa `NamingException` dan tanpa satu baris log
   pun**. Dibuktikan langsung: `/blims/api/employees?q=...` mengembalikan `[]` untuk semua
   kata kunci, dan `ldapsearch` anonim mengembalikan `numResponses: 1` (tanpa entri).

**Ini bukan akibat pekerjaan kita.** Kedua nilai itu sudah kosong di backup konfigurasi
`application.properties.bak-20260717` — jadi pencarian direktori belum pernah berfungsi di
deployment ini. Catatan: properties **di dalam jar** menyebut `ldap.service-dn=cn=admip,o=users`
(warisan aplikasi asli, ada sejak commit awal `f979de3`), tapi ditimpa jadi kosong oleh
`labcore/application.properties`, dan passwordnya tidak pernah ada. **Jangan anggap `cn=admip`
benar sebelum dikonfirmasi pengelola LDAP.**

**Yang dibutuhkan untuk melanjutkan:** DN + password satu akun service LDAP yang punya hak
baca di `o=users`. Isikan ke `labcore/config/secrets.properties`
(`ldap.service-dn=`, `ldap.service-password=`), restart, lalu buka halaman diagnosa.

**Yang sudah dikerjakan (commit `d7d13e7`, `934a9b2` — LIVE):**
- Halaman **Administration → LDAP Directory** (`/blims/access/ldap`, khusus ROLE_ADMIN,
  **murni baca**): menampilkan konfigurasi aktif (password tidak pernah ditampilkan, hanya
  panjangnya), lalu 4–5 pemeriksaan langsung (sambungan TCP, Base DN terbaca, baca anonim,
  bind akun service + pencarian, dan pemanggilan `searchUsers` yang persis dipakai pengguna),
  masing-masing dengan saran perbaikannya. Ini alat untuk memastikan begitu kredensialnya ada.
- `LdapService` sekarang **mencatat peringatan sekali** saat jatuh ke bind anonim, supaya
  kegagalan ini tidak lagi senyap.
- `docs/config-produksi-contoh.properties` menjelaskan beda LDAP-untuk-login vs
  LDAP-untuk-baca-direktori.
- **Konfigurasi produksi tidak diubah** — menunggu DN yang benar.

**STATUS: DITAHAN (30 Jul 2026)** atas permintaan user — user menanyakan arah integrasinya ke
atasan dulu. Jangan lanjutkan sampai ada arahan. Dua hal yang menunggu keputusan:

1. **Target integrasi.** User sempat memilih **"pemilih pegawai di form"** (autocomplete untuk
   PIC alat, analis, auditor, pelaksana PM, pelapor kerusakan) sebelum menahan pekerjaan.
   Opsi lain yang ditawarkan: master personel MPS Manpower + QMS Biodata; provisioning
   user+role; halaman direktori pegawai baca-saja.
2. **Belum dijawab:** boleh atau tidak mengubah `upsertWorker` agar jalan di **setiap** login
   (bukan hanya login pertama) supaya data personel ter-refresh. Opsinya: refresh selalu /
   hanya mengisi kolom yang masih kosong / jangan diubah. **Ini jalur autentikasi** — salah
   sedikit membuat semua orang tidak bisa masuk, jadi wajib izin eksplisit.

Catatan: rangka "pemilih pegawai" sebenarnya bisa dibangun tanpa kredensial (komponen
autocomplete + pemasangannya di form), dan sumber datanya otomatis hidup begitu kredensial
masuk — tapi user belum menyetujui ini.

### Yang masih menunggu client / keputusan
- **Role management belum dikerjakan.** Kebutuhan "manajer/supervisor bisa akses, analis
  tidak; supervisor cuti bisa digantikan" **tidak bisa dipenuhi 8103 apa adanya** (hak akses
  hardcode `canWrite()` = ROLE_ADMIN/MANAGER/REVIEWER di banyak berkas). Dua jalan ada di
  `docs/ROADMAP.md`; keputusannya menunggu informasi cara integrasi dengan sistem UMS
  PT Badak. Akun `admin/admin123` tetap dipertahankan untuk pengembangan.
- Submenu **Method & Standard** masih **usulan** (pola umum ISO/IEC 17025), belum
  dikonfirmasi client — kecuali Metode Uji & Standar Acuan yang strukturnya diminta langsung.
- Isi Standar Acuan, Validasi & Verifikasi, Ketidakpastian, Standar Eksternal, dan seluruh
  Maintenance & Calibration menunggu data dari laboratorium.

---

## 0b. Laboratory Data: topbar horizontal (mirror QMS) ditambahkan (2026-07-29)

**Status: LIVE, dan sepenuhnya reversibel — klien belum memutuskan mana yang dipakai.**

- Laboratory Data (`/blims`) sekarang render dengan **navigasi topbar horizontal** (header +
  4 kategori dropdown: Overview, Sample Workflow, Laboratory, Administration), sama gayanya
  dengan QMS. Sebelumnya sidebar kiri.
- **Sidebar/topbar LAMA sengaja TIDAK dihapus** — fragment `sidebar(active)` + `topbar` di
  `templates/blims/layout.html` masih ada persis seperti semula. Fragment BARU (`shell(active)`,
  `styles`, `scripts`, class `ld-*`) ditambahkan terpisah di file yang sama.
- **Cara switch balik ke sidebar lama:** jalankan
  `python3 /home/alfian/xlims-work/revert_to_sidebar.py` (kebalikan persis dari
  `swap_to_topbar.py`, sudah diverifikasi round-trip byte-for-byte identik dengan versi
  sebelum swap) → `bash build.sh` → deploy seperti biasa. Kedua script ada di
  `/home/alfian/xlims-work/` dan disalin ke `kerja/blims-rename/` lokal.
- **Tidak ada perubahan controller per-halaman**: fragment `shell(active)` menerima `active`
  yang SAMA yang sudah dikirim tiap handler ke sidebar lama — kategori & item dihitung dari
  `BlimsController.NAV_MENU` (static, mirror pola `BlimsQmsController.MENU`) lewat 2 method
  static baru: `navMenu()` dan `activeCategoryFor(active)`, dipanggil dari Thymeleaf via
  `T(com.badak.laboratory.blims.BlimsController)`.
- **Tanpa search box** (keputusan user) — QMS punya, Laboratory Data tidak, tidak dibuatkan
  fitur baru untuk itu.
- **MPS tidak tersentuh** — `mps-layout.html` punya `sidebar`/`topbar` sendiri, terpisah dari
  `blims/layout.html`, diverifikasi visual tetap sidebar lama.
- Diverifikasi via Puppeteer (`kerja/uicheck/topbar_verify.js`): highlight kategori aktif
  benar per halaman, dropdown klik-buka berfungsi, navigasi dari dropdown berfungsi, badge
  notifikasi tetap fetch dari `/blims/api/notifications` yang sudah ada, 0 console/page error,
  MPS screenshot dikonfirmasi masih sidebar lama.
- Backup jar sebelum deploy: `tpl-backups/laboratory-inventory-1.0.0.jar.bak-topbar-20260729-000241`.

---

## 0. Rename XLIMS → BLIMS (2026-07-28)

Live app di `10.10.1.187:8103` (`labcore`) di-rename penuh dari "XLIMS" ke "BLIMS" atas
permintaan user. Semua referensi di bawah ini (section 1–9) yang masih menyebut "xLIMS" /
`/xlims` adalah catatan historis dari sebelum rename — sekarang jadi "BLIMS" / `/blims`.

**Yang diubah:**
- Package Java `com.badak.laboratory.xlims` → `com.badak.laboratory.blims`, semua 34 class
  `Xlims*` → `Blims*` (termasuk `XlimsOnlyFilter` → `BlimsOnlyFilter`,
  `XlimsMasterItem`/`XlimsSample`/`XlimsRunsheet`/`XlimsSampleTest` → `Blims*`).
- Semua URL `/xlims/...` → `/blims/...` (213 literal route di controller + ~93 template).
- Config: `app.xlims-only` → `app.blims-only`, `app.login-success-url` →
  `/blims/modules-select` (di `/home/alfian/labcore/application.properties`, file live
  di luar jar — **bukan** yang di dalam `extracted/`).
- Template folder `templates/xlims/` → `templates/blims/`, static assets `xlims.css` →
  `blims.css`, `xlims-dash.js`/`xlims-icons.js`/`xlims-trend.js` → `blims-*`.
- **Tabel database di-rename** (termasuk data client asli): `xlims_master_item` (295 baris),
  `xlims_sample` (34 baris), `xlims_sample_test` (56 baris), `xlims_runsheet` (0 baris) →
  `blims_*`. Row count sebelum/sesudah dicocokkan persis, 0 data hilang.
- Satu-satunya teks branding yang benar-benar terlihat user ("Dicetak dari xLIMS QMS" di
  footer cetak Monthly Report) → "BLIMS QMS".

**Cara migrasi tabel DB (penting kalau nanti perlu migrasi serupa lagi):** karena
`spring.jpa.hibernate.ddl-auto=update` dan `alfian` tidak punya `systemctl stop` (cuma
`kill -9`, auto-restart systemd), rename tabel **tidak** bisa lewat koneksi JDBC terpisah
setelah app jalan (H2 file lock akan bentrok) atau lewat `CommandLineRunner` (Hibernate
sudah keburu bikin tabel baru kosong duluan). Solusinya: kode rename (idempotent,
`ALTER TABLE IF EXISTS ... RENAME TO ...`) dijalankan di `main()`
(`LaboratoryInventoryApplication.java`) lewat koneksi JDBC mentah **sebelum**
`SpringApplication.run(...)` dipanggil — jadi selesai duluan sebelum Hibernate/HikariCP
sempat buka koneksi sendiri. Kode ini permanen tertinggal di `main()` (aman, no-op kalau
tabel lama sudah tidak ada).

**Gotcha yang ditemukan:** `build.sh` pakai `jar uf` (update) di atas `pristine.jar` (snapshot
lama, capture sekali) — `jar uf` **tidak pernah menghapus** entry yang sudah tidak ada di
source current. Akibatnya file/class lama yang di-rename (bukan cuma diedit) tetap
nyangkut di jar hasil build sebagai entry basi (ditemukan 43 entry `xlims` basi tersisa,
termasuk `.class` lama yang kalau ikut ke-deploy bisa bikin Spring scan 2 set controller
duplikat). Fix sekali jalan: filter jar pakai Python `zipfile` sebelum deploy (skrip di
`kerja/blims-rename/strip_stale_jar_entries.py`). **`pristine.jar` sudah di-refresh** ke
jar bersih hasil rename ini (backup lama di `tpl-backups/pristine.jar.bak-preblims`) —
supaya build berikutnya tidak menghidupkan lagi entry `xlims` basi. Kalau build.sh
menghasilkan entry basi lagi di masa depan (rename/hapus file lain), ulangi pola filter ini.

**Sengaja TIDAK diubah (keputusan user):**
- Prefix class CSS `.xl-` (dipakai 1615 kali) — bukan literally kata "XLIMS", murni hook
  styling internal, dibiarkan apa adanya.
- Nama systemd unit `xlims-8103.service` + `Description=xLIMS labcore (8103)` — **tidak
  bisa** diubah, file `/etc/systemd/system/xlims-8103.service` milik root, `alfian` tidak
  punya sudo (dikonfirmasi `Permission denied`). Murni metadata internal, tidak pernah
  terlihat user, jadi tidak masalah dibiarkan. Kalau nanti ada yang punya akses root, bisa
  di-rename manual.
- `/home/alfian/blims-gitea` (repo Gitea kolega, `Fijarsatria07/BLIMS.git`) — **tidak
  disentuh**, codebase terpisah, cuma skeleton kecil (modul Equipment saja, belum ada
  QMS/MPS/Lab Data), tidak terhubung ke app live manapun.

**Backup untuk rollback** (semua di `/home/alfian/xlims-work/tpl-backups/`, suffix
`-blimsrename-20260728-233035`): jar live sebelum rename, seluruh folder data H2
(`.mv.db`+`.trace.db`), `application.properties` live, dan `pristine.jar` lama.

**Verifikasi yang sudah dilakukan:** compile bersih (`build.sh`), jar hasil build di-grep
habis (0 residual "xlims" case-insensitive, di luar `.xl-` yang memang sengaja dibiarkan),
app boot sekali jalan tanpa crash (log migrasi row-count cocok persis), login admin + 9
halaman utama (`/blims/modules-select`, `/blims/qms`, `/blims/mps`, `/blims/register`,
`/blims/result-entry`, `/blims/validation`, `/blims/approval`, `/blims/reporting`) semua
200 tanpa error marker, data asli (QMS Akta & SK, sample list) tetap tampil.

---

## 1. Arsitektur & cara kerja (ringkas — detail penuh di `CLAUDE.md`)

- App: Spring Boot fat jar `laboratory-inventory-1.0.0.jar`, Thymeleaf, H2 file DB, di
  `10.10.1.187:8103` (systemd `xlims-8103.service`, user `alfian`, **tanpa sudo**).
- Tidak ada source Maven lokal — semua kerja lewat SSH ke `/home/alfian/xlims-work/`:
  `decompiled/` (source .java hasil CFR decompile, di-compile ulang oleh `build.sh`),
  `extracted/` (jar hasil ekstrak, template & static di sini diedit langsung).
- Alur deploy: edit lokal → backup live ke `tpl-backups/` (DI LUAR pohon jar, bukan di
  `extracted/`) → `scpx` upload → `bash build.sh` (recompile semua `decompiled/*.java` +
  copy resource) → `cp build.jar` ke jar live → `kill -9 <PID>` (systemd restart
  otomatis) → `sleep ~30` → curl verifikasi 200.
- **Ada rekan kerja lain** yang share akun `alfian` dan bisa menimpa `extracted/` +
  `decompiled/` dengan full-copy mereka sendiri — jangan full-copy template bersama,
  selalu **patch**, dan simpan salinan lokal tiap file yang diedit (folder `kerja/` di
  sini + scratchpad).
- Modul QMS/MPS pakai tabel generik `xlims_master_item` (kolom `c1`–`c6`, tanpa c7/c8)
  dengan kunci `module` — jadi fitur baru biasanya **tanpa migrasi skema**.
- Data uji WAJIB prefix `UJI` dan dihapus satu-per-satu (never `while(btn) click`) —
  8103 berisi data client asli. H2 console (`/h2-console`, permitAll, tanpa login) bisa
  dipakai untuk cleanup manual via SQL kalau UI tidak punya tombol delete.

---

## 2. Modul: Laboratory Data (`/xlims`) — Register Non-Routine Sample

**Status: selesai untuk tab Non-Routine, ditunda untuk Routine/Preventive.**

- Tab "Register Samples" di-rework jadi "Register Non-Routine Sample": Analysis Type
  (Routine/Preventive di-disable, hanya Non-Routine aktif), RLS Number auto
  `NR-yyMM-####`, Plant/Unit/Sub Unit auto-fill dari Substance, validasi target
  completion min 5 jam setelah sampling, pencarian submitter via Employee Number
  (LDAP) sudah diperbaiki.
- **DITUNDA (menunggu client):** flow Routine & Preventive — akan dapat RLS number
  dengan seri berbeda dari Non-Routine. Jangan dibangun dulu.
- **MENUNGGU DATA CLIENT:** master Plant/Unit/Sub Unit dan mapping tiap Substance
  (code/plant/unit/sub unit/sample type/parameter) — struktur & UI sudah siap
  (form Substance Add/Edit), tapi belum diisi data asli.

---

## 3. Modul: Manpower & Schedule (MPS) (`/xlims/mps`)

**Status: fungsional penuh, kosong by design (belum ada data personel/roster).**

- Bug tata letak besar sudah diperbaiki: halaman MPS dulu salah pakai class CSS milik
  Laboratory Data (`.xl-body`/`.xl-col`) yang tidak cocok → sekarang punya frame CSS
  sendiri (`.mps-page`/`.mps-card`).
- Semua menu sudah bisa input (dulu read-only): Personel, Event, Roster (per
  tanggal/rentang), Training, Reference data — semua lewat POST + validasi server.
- Filter Manpower & kalender Schedule (Monthly/Weekly/Daily) yang dulu mati sekarang
  berfungsi.
- Icon set (`static/js/xlims-icons.js`) diperluas dari 75 → 133 nama (banyak ikon MPS
  & QMS dulu tidak render / fallback glyph).
- **Belum ada data** — aturan client: jangan seed data dummy. Sumber data asli ada di
  `Lab&EC Dashboard.xlsx` (di komputer lokal user) tapi import belum dibangun (perlu
  alur preview/validate/confirm yang aman, belum dibuat).

---

## 4. Modul: Quality Management System (QMS) (`/xlims/qms`)

**Status: 6 dari 7 kategori navigasi selesai penuh (22/27 submenu fungsional).**

Navigasi horizontal 7 kategori: Governance & Management System, Quality Assurance,
Method & Standard, Personnel & Competency, Form & Record, External Laboratory &
Vendor, Uji Banding & Uji Profisiensi. Dashboard (8 KPI + 7 daftar) dan notifikasi
bell sudah tersambung ke data asli.

### 4a. Governance & Management System — LENGKAP + fitur baru besar

| Submenu | Status |
|---|---|
| Akta & SK | selesai, 4 dokumen asli client |
| Induk Dokumen | selesai, format Riwayat Revisi sudah diselaraskan ke standar PM/008 |
| Jadwal Kegiatan | selesai |
| **Monthly Report** | selesai + 2 fitur besar baru (lihat 4a-i) |
| **Kaji Ulang Manajemen** | selesai, baru diubah jadi kartu per-tahun (lihat 4a-ii) |
| **Kaji Ulang Dokumen** | **BARU** — section baru (lihat 4a-ii) |

**4a-i. Monthly Report — editor tulis-langsung + PDF + tanda tangan B-Sign**
(dikerjakan 2026-07-27, atas permintaan client)
- Bisa **menulis laporan langsung di aplikasi** (editor WYSIWYG: heading, bold/italic/
  underline, list, tabel, dll.) tanpa perlu upload file — autosave tiap 4 detik +
  tombol Simpan.
- **Unduh PDF** — render A4 dengan kop PT Badak NGL, lewat dialog cetak browser
  (Save as PDF).
- **Alur tanda tangan B-Sign**: Unduh PDF (belum signed) → tanda tangan di B-Sign
  (di luar app) → upload PDF hasil signed via tombol "Unggah PDF Bertanda Tangan".
  Otomatis: PDF signed jadi berkas utama, status → **Approved**, badge "Bertanda
  Tangan (B-Sign)" muncul, draft tulis-langsung tetap bisa diedit, versi lama masuk
  Riwayat Revisi, Audit Log mencatat perubahan.
- Fitur **upload file** lama tetap ada (bisa pilih tulis-langsung ATAU upload).
- **Catatan:** masih level prototipe — belum ada sanitasi HTML server-side untuk isi
  tulis-langsung (perlu sebelum benar-benar produksi), gambar inline belum dioptimalkan.
- Isi laporan disimpan sebagai berkas `.html` di disk (kolom DB terlalu pendek untuk
  HTML) — **tanpa tabel/kolom baru**.

**4a-ii. Kaji Ulang Manajemen (KUM) → kartu per-tahun; Kaji Ulang Dokumen (BARU)**
(dikerjakan 2026-07-27)
- **KUM**: tampilan diubah dari tabel jadi **kartu per-tahun** (mirip Monthly Report).
  Checklist 5 dokumen wajib diubah sesuai permintaan client: **MoM (Notulen), Undangan
  KUM, Laporan KUM, Absensi (Daftar Hadir), Bukti Kegiatan**. Fitur lama (agenda,
  tindak lanjut/action items, workflow persetujuan Draft→Submitted→Under Review→
  Approved) **tetap utuh**, sekarang aman diubah karena KUM sebelumnya 0 data.
- **Kaji Ulang Dokumen (section BARU)**: sama polanya dengan KUM tapi lebih sederhana
  (tanpa agenda/action/workflow) — kartu per-tahun + checklist 5 dokumen (sama seperti
  KUM) + upload + status Draft/Final/Approved.
- **Tambah Tahun** ditambahkan di ketiganya: Monthly Report, KUM, Kaji Ulang Dokumen —
  bisa menambah tahun selain 2026 (mis. untuk data lama atau tahun depan).

### 4b. Quality Assurance

| Submenu | Status |
|---|---|
| Internal Audit | selesai + aturan "maks 30 hari kerja" (PM/008) di temuan + checklist/agenda (2026-07-27) |
| External Audit | selesai + checklist/agenda/siklus 2 tahun/memo (2026-07-27) |
| Customer Related / Feedback | selesai |
| Survey Kepuasan Pelanggan | selesai (2026-07-28) — submenu baru, lihat 4b-iii |
| ~~CAPA~~ | **dihapus dari menu** (2026-07-27, permintaan user) — lihat 4b-i |

**4b-iii. Survey Kepuasan Pelanggan — submenu baru di Quality Assurance (2026-07-28)**
- Permintaan user: submenu baru terpisah dari Customer Related/Feedback yang sudah
  ada, dengan halaman detail berisi 2 card — "Form" dan "Laporan". `XlimsQmsSurveyController.java`
  (baru), `qms-survey.html` (list, grid kartu per tahun ala 4b-ii), `qms-survey-detail.html`.
  Module baru: `QMS_SURVEY` (satu baris per periode survei), `QMS_SURVEYSHEET`
  (spreadsheet respons, versioned), `QMS_SURVEYREPORT` (laporan, versioned), `QMS_SURVEYLOG`.
- **Card Form**: link Google Form (field URL, divalidasi harus http(s)://, tombol
  "Buka Form") — bukan file upload, karena Google Form secara teknis tidak bisa
  diunduh sebagai berkas utuh (dikonfirmasi ke user via `AskUserQuestion`). Plus
  upload spreadsheet respons (.xlsx/.xls via Apache POI yang **sudah terbundel** di
  jar — `poi-5.2.5`/`poi-ooxml-5.2.5` — dan .csv via parser CSV manual dengan
  dukungan quoted-field, tanpa dependency baru). Data respons dibaca ulang dari
  berkas setiap halaman detail dibuka — **tidak** diduplikasi baris-per-baris ke
  `xlims_master_item` (hanya berkas asli yang disimpan).
- **Visualisasi**: grafik bar Chart.js (CDN sama seperti `labdata/trending.html`,
  sudah terbukti dipakai di app ini) via endpoint JSON `GET /xlims/qms/survey/{id}/chart-data`
  yang di-fetch client-side (pola AJAX sama seperti `trending.html`, BUKAN
  `th:inline="javascript"` — dihindari karena tidak ada preseden pemakaiannya di
  codebase ini). Kolom dropdown dipilih otomatis: default ke kolom pertama yang
  semua nilainya numerik (kemungkinan skor/rating) supaya tidak default ke kolom
  Timestamp/Nama yang nilainya hampir semua unik dan tidak informatif.
- **Card Laporan**: upload laporan hasil survei (PDF/DOCX/XLSX), versioned + riwayat,
  pola sama persis dengan "Unggah Laporan" di Internal Audit.
- **Bug ditemukan & diperbaiki saat investigasi**: link Preview/Download checklist
  Internal/External Audit (`QMS_AUDITFILE`/`QMS_EXTAUDITFILE`, dari pekerjaan
  2026-07-27) mengarah ke endpoint bersama `XlimsQmsDocController.file()` yang
  allowlist modulenya **tidak** memasukkan kedua module itu → 404 setiap diklik.
  Sudah diperbaiki (ditambahkan ke allowlist bersama `QMS_SURVEYSHEET`/`QMS_SURVEYREPORT`)
  dan diverifikasi live (upload checklist test di audit id 841 → preview 200,
  sebelumnya 404).
- **Diverifikasi via Puppeteer** end-to-end di server live: buat survei uji
  (`UJI - Survei Kepuasan Pelanggan Verifikasi`, id 905), simpan link Google Form,
  upload spreadsheet CSV 6 baris (grafik + tabel data mentah tampil benar, kolom
  default = "Kepuasan Layanan (1-5)"), upload laporan PDF (riwayat + preview/download
  200) — 0 console/page error di semua langkah.
- **Data uji `UJI -` (id 905 "SVY-2026-01") BELUM dibersihkan** — sama seperti
  audit id 841/843 (lihat 4b-ii), tidak ada endpoint delete master-item di module
  QMS manapun; mengikuti keputusan user sebelumnya ("biarkan saja") tanpa ditanya
  ulang karena situasinya identik.
- Backup live file sebelum overwrite: `tpl-backups/*.bak-survey`. `my-changes/qms/`
  mirror & `apply_qms.py` sudah disinkronkan (qms-survey.html, qms-survey-detail.html,
  XlimsQmsSurveyController.java ditambahkan ke daftar file).

**4b-ii. Internal Audit & External Audit — tampilan checklist + agenda ala KUM (2026-07-27)**
- Permintaan user: Internal Audit & External Audit diberi tampilan mirip Kaji Ulang
  Manajemen (ring completeness + daftar dokumen + agenda), tanpa mengubah model data
  audit per-baris yang sudah ada (PM/008 §4.1.3 mengizinkan audit tambahan di luar
  jadwal tahunan, jadi tidak dipaksa jadi satu-paket-per-tahun seperti KUM).
- **Koreksi setelah teguran user (2026-07-27, sama hari)**: implementasi pertama cuma
  menambahkan ring+checklist di halaman DETAIL, tapi user maksudnya halaman LIST
  (`qms-audit.html`/`qms-extaudit.html`) yang harus jadi grid kartu ala KUM
  (`qms-kum.html`'s `ky-grid`/`ky-cell`), bukan tabel biasa — saya belum membaca
  `qms-kum.html` sebelum implementasi pertama. Ditanya via `AskUserQuestion`: karena
  1 tahun bisa >1 audit (PM/008 §4.1.3), user pilih **"kartu per audit, dikelompokkan
  per tahun"** (bukan strict 1 kartu/tahun ala KUM yang butuh redesain model data).
  List page sekarang: heading tahun (`groups` — `LinkedHashMap<year, List<row>>` baru
  dari controller `list()`) lalu grid kartu (`.ac-cell`, styling niru `.ky-cell`)
  berisi kode audit, badge status, judul (link ke detail), progress bar completeness
  (field `complete` baru = have*100/slotCount), jumlah dokumen, area/auditor/tanggal
  (Internal) atau badan/assessor+jatuh tempo (External), jumlah temuan, tombol "Buka".
  Backup: `tpl-backups/*.bak-yearcards`.
- **Internal Audit** (`XlimsQmsAuditController.java`, `qms-audit-detail.html`):
  - Checklist 5 slot bersumber dari PM/008 §4.2 & §5 Lampiran (Surat Undangan
    FL/ADK.05, Check List Internal Audit Mutu Laboratorium FL/ADK.02, Laporan Temuan
    Ketidaksesuaian FL/ADK.01, Daftar Status Tindakan Perbaikan dan Pencegahan
    FL/ADK.03, Notulen Rapat & Daftar Hadir FL/FIL.01) — module `QMS_AUDITFILE`,
    versioning sama seperti KUM (`c6`+status `Superseded`, tidak pernah dihapus).
  - Agenda (module `QMS_AUDITAGENDA`) + tombol "Isi Agenda Baku" (idempotent, dari
    PM/008 §4.2.1.3, 6 butir) di `XlimsQmsStandardController.java`.
  - Kolom "Checklist" (`have/slotCount`) ditambahkan di `qms-audit.html` (list).
- **External Audit** (`XlimsQmsExtAuditController.java`, `qms-extaudit-detail.html`):
  tidak ada dokumen client yang mengatur External Audit, jadi checklist 5 slot dibuat
  generik (Surat Pemberitahuan/Undangan Asesmen, Checklist/Kriteria Asesmen Eksternal,
  Laporan Temuan Ketidaksesuaian, Daftar Status Tindakan Perbaikan dan Pencegahan,
  Notulen Rapat Pembukaan/Penutupan & Daftar Hadir) — **tanpa nomor formulir**
  (tidak boleh mengarang nomor FL/xxx). Agenda module `QMS_EXTAUDITAGENDA` (tanpa
  seed baku, karena tidak ada dokumen acuan).
  - **Siklus asesmen ulang**: default 2 tahun, bisa disesuaikan 1–10 tahun per audit
    (module `QMS_EXTAUDITCYCLE`, satu baris per audit) — kartu "Jatuh Tempo
    Berikutnya" dihitung dari tanggal pelaksanaan + interval. Keputusan user via
    `AskUserQuestion`: representasi "reminder jatuh tempo", bukan re-audit otomatis.
  - **Memo** (module `QMS_EXTAUDITMEMO`): catatan internal terstruktur (judul + isi),
    CRUD lewat modal, bukan file upload — keputusan user via `AskUserQuestion`.
  - Kolom "Checklist" + "Jatuh Tempo Berikutnya" ditambahkan di `qms-extaudit.html`
    (list), plus KPI card baru "Audit Berikutnya (estimasi)".
- Semua fitur baru pakai module `QMS_*` baru (`QMS_AUDITFILE`, `QMS_AUDITAGENDA`,
  `QMS_EXTAUDITFILE`, `QMS_EXTAUDITAGENDA`, `QMS_EXTAUDITCYCLE`, `QMS_EXTAUDITMEMO`)
  — tidak menyentuh kolom/module lama (Temuan, status, report upload tidak berubah).
- **Diverifikasi via Puppeteer** (login admin, buat 1 record uji `UJI -` di masing-
  masing modul, id 841 & 843): checklist ring, seed-agenda (6 butir dari PM/008
  berhasil ditambahkan), simpan interval siklus (flash "Interval siklus diatur
  menjadi 3 tahun", persist terkonfirmasi), tambah memo (persist + tampil) — semua
  berhasil, 0 console/page error.
- **Data uji `UJI -` (id 841 "IA-2026-01", id 843 "EA-2026-01") BELUM dibersihkan** —
  tidak ada endpoint delete untuk master item audit di controller manapun (konsisten
  dengan module QMS lain, tidak ada delete master-item). User memutuskan
  "biarkan saja" saat ditanya (2026-07-27) karena prefix UJI jelas dan tidak
  bentrok dengan data asli. Kalau mau dibersihkan nanti: tidak ada jalur UI, perlu
  endpoint delete-audit baru ATAU akses DB langsung (H2 console `/h2-console` ada
  tapi itu temuan audit keamanan yang belum boleh dipakai sembarangan — lihat
  bagian "Temuan audit yang belum ditindaklanjuti" di `LIMS/CLAUDE.md`).
- Backup live file sebelum overwrite: `tpl-backups/*.bak-auditchecklist` (7 file:
  3 controller + 4 template). `my-changes/qms/` mirror & `apply_qms.py` sudah
  disinkronkan (`XlimsQmsStandardController.java` ditambahkan ke daftar file
  `apply_qms.py`, sebelumnya belum ada di situ).

**4b-i. CAPA dihapus dari menu Quality Assurance**
- CAPA tidak lagi tampil sebagai submenu di QA. **Data & controller CAPA TIDAK
  dihapus** — halaman `/xlims/qms/p/capa` masih ada & bisa diakses via URL langsung,
  aturan 30-hari-kerja di dalamnya masih berlaku. Mudah dikembalikan (backup
  `tpl-backups/XlimsQmsController.java.bak-nocapa`).
- **BELUM dibersihkan (menunggu keputusan user):** dashboard QMS masih menampilkan
  KPI "Open CAPA" + daftar CAPA berjalan; notifikasi bell masih bisa memunculkan CAPA
  jatuh tempo. Tanyakan user apakah mau dibersihkan total atau dibiarkan.

### 4c. Method & Standard — **DIBLOKIR, jangan bangun dulu**

5 submenu (Metode Uji, Standar Acuan, Validasi & Verifikasi Metode, Estimasi
Ketidakpastian, Daftar Standar Eksternal) masih placeholder kosong. Nama-nama ini
**usulan saya sendiri** (pola umum ISO/IEC 17025), **bukan** dari dokumen resmi
client — sengaja ditahan sampai client konfirmasi nama submenu yang sebenarnya.

### 4d. Personnel & Competency, Form & Record, External Laboratory & Vendor, Uji
Banding & Uji Profisiensi — **semua selesai** (masing-masing submenu punya
controller/table/form/detail/upload sendiri).

### 4e. Fitur lintas-modul QMS

- **Dashboard** (`/xlims/qms`): 8 KPI counter + 7 seksi daftar, semua baca data asli.
- **Notifikasi**: bell di header (`GET /xlims/qms/api/notifications`), overdue=merah,
  mendekati jatuh tempo=amber.
- **Daftar standar resmi**: tombol seeding formulir/jadwal/agenda dari dokumen client
  (PM/008, FL/ACT.03) — idempotent, terkunci `canWrite`.
- **Riwayat Revisi** (Induk Dokumen) sudah diformat ulang mengikuti layout dokumen
  terkendali client (Tanggal | Mencabut | Memasukkan | Uraian Perubahan | Paraf).
- **Aturan "maks 30 hari kerja" (PM/008)** diterapkan di CAPA & temuan Internal Audit.
- **Role QMS belum granular** — spec minta 7 role (QMS Administrator, Document
  Controller, Auditor, Auditee, Training Coordinator, Management, Employee); yang ada
  baru gate kasar Admin/Manager/Reviewer untuk tulis, baca terbuka untuk semua user
  login. **Belum dikerjakan.**

### 4f. Data real di sistem

Sangat sedikit — hanya 4 dokumen di Akta & SK (SK 2019 Expired, SK ISO 2024, Akta
1974, TDP). Modul QMS lain kosong (dashboard/notifikasi wajar tampil kosong).
**Jangan pernah seed data dummy QMS** — aturan tetap dari user.

---

## 5. Landing page — Fasilitas Laboratorium

Kartu foto lab (`landing.html #area`) sudah diganti dari stock photo absurd ke foto
asli dari Drive client "Foto Lab": Wet Lab, Gas, Oil **terverifikasi** lewat
peralatan yang terlihat di foto. **Kartu LNG masih pakai foto generik** (folder Drive
tidak punya foto khusus LNG) — perlu foto asli dari client untuk menggantinya.

---

## 6. Temuan audit keamanan — belum ditindaklanjuti (24 Juli 2026)

Menunggu keputusan user, prioritas dari atas ke bawah:
1. `/h2-console/**` `permitAll` + frame options nonaktif → konsol database H2 terbuka
   tanpa login siapa pun. **Prioritas tertinggi.**
2. Akun default `admin/admin123` aktif di produksi.
3. CSRF dinonaktifkan; tidak ada timeout sesi/kontrol sesi ganda.
4. `xlims.css` hampir tidak responsif (2 media query saja vs `landing.css` yang 17).
5. Chain of Custody, Sample Storage, Procedure masih stub (mengarah ke `/xlims/modules`).
6. Belum ada alert deadline di Lab Data (QMS sudah punya lonceng notifikasi, Lab Data
   belum meski sampel menyimpan Target Completion).

---

## 7. Kumpulan gotcha teknis (baca sebelum edit)

- Halaman baru **butuh controller handler**, template saja = 404.
- Public page pra-login butuh 2 allowlist: `XlimsOnlyFilter.ALLOWED_PREFIXES` DAN
  `SecurityConfig.permitAll`.
- Template login = `templates/landing.html`, **bukan** `login.html`.
- Icon pakai registry JS (`static/js/xlims-icons.js`, ~133 nama), **bukan** font —
  nama icon yang tidak terdaftar fallback ke glyph "⊖". Untuk toolbar/ikon baru,
  cek dulu nama ada di registry atau pakai inline SVG sendiri.
- `XlimsMasterItem` cuma punya kolom `c1`–`c6` (tanpa c7/c8) — kalau butuh field
  lebih, simpan sebagai berkas terpisah di disk (pola yang dipakai Monthly Report
  utk isi tulis-langsung) alih-alih migrasi skema.
- Backup HARUS di luar `extracted/` (mis. `tpl-backups/`) — `build.sh` mem-package
  semua non-`.class` file di bawah `extracted/BOOT-INF/classes`, jadi `.bak` di situ
  ikut ter-jar, dan yang di `static/` bahkan terlayani publik.
- Selalu verifikasi jar **sebelum** deploy (`unzip -p build.jar ... | grep -c ...`),
  bukan cuma cek halaman live — revert diam-diam bisa terjadi antara patch & build
  kalau rekan kerja menimpa `extracted/`/`decompiled/`.

---

## 8. Checklist "yang belum dikerjakan" (ringkas)

1. Method & Standard (5 submenu) — menunggu nama resmi dari client.
2. Role QMS granular (7 role sesuai spec).
3. Bersihkan referensi CAPA di dashboard & notifikasi QMS (opsional, tunggu keputusan
   user).
4. Sanitasi HTML server-side untuk editor tulis-langsung Monthly Report + optimasi
   gambar inline (sebelum benar-benar produksi).
5. Foto LNG asli untuk kartu Fasilitas Laboratorium di landing page.
6. Register Sample: flow Routine & Preventive (RLS seri berbeda) — ditunda client.
7. Master data Plant/Unit/Sub Unit + mapping Substance — menunggu data asli client.
8. Import data Manpower dari `Lab&EC Dashboard.xlsx` — perlu alur
   preview/validate/confirm yang aman, belum dibangun.
9. Temuan audit keamanan (section 6) — semua menunggu keputusan user.
10. **Alur approval berjenjang (Analis → Supervisor → Manajer), meniru mansuite** —
    belum dikerjakan sama sekali. Rancangan lengkap + catatan serah-terima ada di
    `docs/RENCANA-APPROVAL.md`. Langkah pertama bagi penerus: **temui admin/DBA
    untuk minta schema Oracle `blims` + `GRANT SELECT` ke `maints.app_position_view`**
    (daftar permintaannya sudah disiapkan di §7 dokumen itu).

---

## 9. Pekerjaan 19 Agustus 2026 — approval, checklist, dan dua regresi Fase C

Repo kerja sekarang `/home/alfian/blims-live` (branch `fitur/alur-approval-register`).
Deploy: `bash scripts/deploy.sh` (build → pasang → `kill -9` → verifikasi).

### 9.1 Akar server tidak lagi 404
Sejak Fase C context-path aplikasi = `/blims`, sehingga `http://10.10.1.187:8103/`
dan seluruh tautan lama (`/login`, `/laboratory/...`) balas 404. `RootRedirectConfig`
mendaftarkan konteks ROOT berisi servlet pengalih — **tidak bisa** dikerjakan
`@Controller`/Filter/interceptor karena request ke `/` tidak pernah masuk konteks
aplikasi. Seluruh sisa path + query diteruskan; GET pakai 302, non-GET pakai **307**
supaya body POST tidak hilang. `@ConditionalOnClass(Tomcat)` membuatnya mati di
WebLogic. Matikan dengan `blims.root-redirect.enabled=false`.

### 9.2 DUA bug awalan dobel yang terlewat Fase C  ← jebakan berulang
Spring menambahkan context-path sendiri ke target redirect. Nilai yang masih
berawalan `/blims` jadi `/blims/blims/...`:

- `app.login-success-url=/blims/modules-select` (properties produksi) → diperbaiki
  jadi `/modules-select`. Dulu login memantul 4 kali sebelum sampai.
- Nilai `back` di 14 baris template (dipakai controller sebagai `"redirect:" + back`).

Aturannya: `@{...}` dan nilai `back` **tanpa** `/blims`; `f.action = '...'` dan
`location.href = '...'` **tetap** dengan `/blims` (itu URL browser sungguhan).

### 9.3 Regresi Fase A: seluruh `/laboratory/maintenance/*` balas 500
Fase A menghapus 10 template `maintenance-*.html` sebagai "template mati". Tidak
mati — handler-nya merender nama view yang **dirakit** (`"blims/maintenance-" +
section`), jadi pencarian teks tidak menemukannya. Halaman master data (Tests,
Instruments, Substances, Submitters, Test Suites) ikut mati. Dipulihkan dari
`a9b67a0^` lalu diberi perlakuan Fase C. **Pelajaran: sebelum menghapus template,
cek juga nama view yang dirakit dari variabel.**

### 9.4 Submit & Approval (dulu "Superior Approval")
Menu diganti namanya atas permintaan client. Yang boleh approve sekarang **hanya
orang yang tercatat sebagai atasan submitter di Oracle HR**, bukan sekadar peran.
Identitas dari `User.employeeId` (diisi otomatis LDAP saat login pertama), cadangan
cocok nama persis di HR. Kolom baru `superiorNikList` menyimpan SEMUA pemegang
jabatan atasan (satu jabatan bisa >1 orang, semuanya dikirimi surel). ADMIN tetap
bisa sebagai jalan darurat; `blims.approval.hanya-atasan=false` melonggarkan.

### 9.5 Checklist parameter ke Validation
Status antara baru **`Entered`**: mengisi nilai tidak lagi langsung `Tested`.
Analis mencentang mana yang lanjut, lalu naik ke `Tested` — halaman Validation
tidak diubah dan data lama tetap utuh (tanpa migrasi). Sample baru berstatus
`Tested` kalau SEMUA parameternya dilepas; yang sebagian tetap terlihat di tab
By Test.

### 9.6 Surel persetujuan — AKTIF tapi dibelokkan
`blims.approval.mail.enabled=true` dengan
`blims.approval.mail.override-to=fijarsatria07@gmail.com`. SELURUH surel ke satu
alamat uji, subjek diberi awalan `[UJI]`, alamat asli tetap dicatat di status.
**Kosongkan `override-to` kalau sudah siap dipakai sungguhan.**

### 9.7 Mekanisme hapus data yang aman
`BlimsMasterCleanup` (saudara `BlimsSampleCleanup`): properti
`blims.hapus-master=MODUL:KODE,...` di luar jar, hanya yang disebut namanya, setiap
baris dicatat di log. Ini jalur yang dipakai untuk hapus Substance yang tertunda.

### 9.8 Masih menunggu
- Berkas ekspor asli CDS/instrumen → parser impor raw data belum bisa dibuat.
  Tab "Result Import" yang ada sekarang masih **demo palsu**.
- Keputusan halaman maintenance mana yang benar-benar dipakai lab (Plating,
  Quoting, Subcontracting, Web Portal terlihat sisa demo Autoscribe).
- `assignAnalyst` masih diam-diam menandai sample Received (dua hal yang tergabung).

### 9.9 Input hasil dirombak (19 Agu 2026, lanjutan)

- **Initial/Resampling dihapus** dari ketiga tab Result Entry atas permintaan client,
  diganti satu kotak nilai. Nilai lama tidak hilang: sebelum ditimpa dipindah ke
  Raw Data (audit) lengkap dengan siapa & kapan. Kolom DB `resultInitial`/
  `resultResampling` sengaja dibiarkan supaya sample lama tidak kehilangan data.
- **`BlimsResultImporter`** — baca CSV/TXT/Excel keluaran alat. Tidak memaksakan
  format: baris kepala dicari (berkas alat sering diawali metadata), kolom
  parameter/nilai/satuan dikenali dari sinonim. **Pemisah DICOBA satu per satu**
  sesuai skor, bukan ditebak dari baris pertama — baris pertama berkas alat
  biasanya metadata tanpa pemisah, dan menebak dari situ membuat seluruh berkas
  salah dipecah. Boleh beberapa berkas sekaligus. Hanya membaca; hasilnya jadi
  pratinjau bercentang, tidak ada nilai masuk DB tanpa persetujuan orang.
  Diuji dengan berkas gaya CDS (4 baris metadata + tabel `;`) dan berkas uji-ulang.
- **Preparation** disamakan bentuknya dengan Associated Tests; Save per baris jadi
  satu tombol Simpan Alat.
- **Notifikasi** dirombak jadi toast kartu (ikon, judul, bilah waktu yang berhenti
  saat kursor menempel). Pesan lewat `textContent`, tidak pernah jadi HTML.
- **Status sample** terlihat di Reception/Preparation/Result Entry sebagai kolom
  kedua, memakai fragmen `stageBadge` ("Submitted" → "Menunggu persetujuan atasan").
  Timeline See Status pindah ke `layout.html` (dulu terkurung di register.html,
  termasuk kelas `.xl-see` yang dipakai halaman lain).
- **Tab "Result Import" palsu dibuang** — tombolnya cuma memunculkan "0 rows
  imported (demo)".
- `sample-approval.html` ternyata tidak memuat fragmen flash sama sekali, sehingga
  hasil Approve/Reject tidak pernah memunculkan pesan. Sudah dipasang.

**Jebakan baru yang mahal:** ternary bersarang panjang di `th:classappend` sempat
kelebihan satu `)` → `SpelParseException` menggagalkan render **seluruh halaman**
Reception/Preparation/Result Entry, bukan cuma lencananya. Tidak terlihat dari
membaca kode; hanya muncul saat halamannya dibuka. Hitung kurung secara
terprogram sebelum deploy.

---

## ⚠️ WAJIB DIKERJAKAN SEBELUM DIPAKAI SUNGGUHAN (bukan uji coba lagi)

**Alihkan surel persetujuan ke atasan yang sebenarnya.** Sekarang SELURUH surel
dibelokkan ke alamat uji dan tidak satu pun sampai ke supervisor asli:

```properties
# /home/alfian/B-LIMS/application.properties
blims.approval.mail.override-to=fijarsatria07@gmail.com   <-- KOSONGKAN baris ini
```

Kosongkan nilainya (atau hapus barisnya), lalu restart. Setelah itu surel akan
dikirim ke alamat atasan hasil pencarian Oracle HR (kolom `POS_REPORT_TO`), dan
subjeknya tidak lagi berawalan `[UJI]`.

Cara memastikan sudah benar: kolom **Surel** di halaman Submit & Approval akan
berbunyi `TERKIRIM ke <alamat asli>`, bukan lagi `UJI, dialihkan ke ...`.

Selama baris itu masih ada, aman untuk uji coba — mustahil ada surel nyasar ke
supervisor asli.

### 9.10 Approval akhir — pelepasan hasil oleh manajer lab (19 Agu 2026)

Tahap sesudah Validation kini punya alur persetujuan bersurel sendiri, **berbeda**
dari persetujuan atasan di awal alur:

| | Persetujuan atasan (tahap 2) | Approval akhir (tahap 7) |
|---|---|---|
| Yang disetujui | izin sample diterima lab | **angka hasil ujinya** |
| Berwenang | atasan LANGSUNG pendaftar (1 langkah `POS_REPORT_TO`) | **manajer** di atas rantai itu |
| Isi surel | identitas sample | identitas **+ tabel hasil & spec** |
| Warna kop surel | hijau tua | **merah tua** (tidak bisa ditarik kembali) |
| Menolak | balik ke Registered | balik ke antrean Validation, **alasan wajib** |

- `HrEmployeeService.atasanBerjabatan()` menaiki `POS_REPORT_TO` bertingkat sampai
  ketemu jabatan mengandung kata kunci (`blims.approval.final.jabatan`, bawaan
  `MANAGER`, maks 5 langkah). **Tidak ada nama yang ditulis di kode.** Jejaknya
  dicatat di catatan sample.
- Terbukti dengan data nyata: RIKA MUSTIKA → LIESLI INDAH (DAY SUPERVISOR) →
  **RONGGO AHMAD WIKANSWASTO, MANAGER, LAB&ENVIRONMENT CTRL** (`ronggo@badaklng.com`).
- Pendaftar diberi tahu hasilnya (disetujui / dikembalikan + alasan) — sebelumnya
  keputusan manajer tidak pernah sampai ke orang yang mendaftarkan sample.
- `blims.approval.final.hanya-manajer=false` melonggarkan ke peran kalau perlu.

**Tiga cacat lama yang ikut diperbaiki di tahap ini:**
1. Halaman Approval mendaftar status `Validated` **atau `Tested`** — `Tested` berarti
   belum divalidasi, jadi hasil bisa dilepas tanpa pernah lewat Validation. Sekarang
   hanya `Validated`.
2. Endpoint approve **tidak punya pemeriksaan hak sama sekali** — siapa pun yang bisa
   membuka halamannya bisa melepas hasil.
3. Menolak melempar sample ke `Prepared`, membuang seluruh hasil validasi dan memaksa
   analisis diulang dari awal. Sekarang turun satu tahap ke `Tested`.

### 9.11 Approval akhir: supervisor on duty ikut berhak

Selain manajer hasil penelusuran HR, **supervisor yang sedang bertugas** juga boleh
melepas hasil (manajer tidak selalu ada, shift lab 24 jam).

`BlimsOnDutyService` membacanya dari roster MPS yang sudah ada — bukan daftar baru:

| | |
|---|---|
| `MPS_PERSON` | `code` = nomor karyawan, `c1` = posisi, `status` = Active/Inactive |
| `MPS_SCHED` | `parentId` = id personel, `code` = tanggal ISO, `c1` = kode roster |

Dihitung bertugas **hanya** kode `P`/`S`/`M`/`V` (Morning/Evening/Night/Overtime).
`O` (Off), `L` (Leave), `C` (Medical), `T` (Training) **tidak** — supervisor yang
sedang cuti tidak boleh melepas hasil hanya karena jabatannya supervisor.
Penghubung ke akun login = nomor karyawan (`User.employeeId` dari LDAP).

> **⚠️ Roster `MPS_SCHED` masih KOSONG.** 19 personel + 3 supervisor shift (A/B/C)
> sudah ada di `MPS_PERSON` lengkap dengan NIK dari Oracle HR, tapi **belum ada satu
> pun jadwal**. Jadi jalur ini belum memberi hak ke siapa pun. Keadaan itu sengaja
> **ditampilkan** di halaman Approval ("Roster hari ini belum diisi…"), bukan
> disamarkan. Isi jadwalnya di **Manpower & Schedule → Schedule** supaya aktif.

Properti: `blims.approval.final.supervisor-on-duty` (bawaan `true`),
`blims.on-duty.kata-posisi` (bawaan `SUPERVISOR`).
