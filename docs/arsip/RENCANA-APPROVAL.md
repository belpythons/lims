# Rencana alur approval berjenjang — catatan serah-terima

> **Status: belum dikerjakan sama sekali. Ini rancangan, bukan laporan.**
>
> Ditulis 26 Agustus 2026, di akhir masa magang penulis, supaya orang berikutnya
> tidak perlu menurunkan ulang semuanya dari nol. Semua yang ditulis di sini
> sudah diperiksa langsung ke database, bukan dugaan — kecuali yang secara
> eksplisit ditandai **belum dipastikan**.
>
> Melanjutkan bagian yang digantung di
> [`RENCANA-RBAC.md`](./RENCANA-RBAC.md) §1: *"Yang belum dikerjakan dari kalimat
> client: alur approval atasan untuk permintaan dari dept lain. Itu fitur alur
> kerja, bukan hak akses halaman, dan butuh keputusan lanjutan (siapa atasannya
> diambil dari mana)."* Dokumen ini menjawab pertanyaan "diambil dari mana" itu.

## 0. Yang harus dilakukan pertama kali oleh penerus

**Temui admin/DBA dan minta schema Oracle `blims` sendiri.** Ini keputusan
Fijar (26 Agustus 2026) setelah menimbang tiga opsi di §6. Tanpa itu, pekerjaan
ini tidak bisa dimulai dengan benar.

Rinciannya ada di §7 — bawa daftar itu apa adanya ke admin.

## 1. Keputusan client

Alur approval B-LIMS **mengikuti cara kerja aplikasi mansuite** (Maintenance
Suite, repo `gitea.badaklng.com/olfatfaiz/mansuite.git`), dan penyetujunya
ditentukan **berdasarkan jabatan**: Analis → Supervisor → Manajer.

Ini konsisten dengan keputusan client 5 Agustus 2026 yang sudah dicatat di
`RENCANA-RBAC.md` ("Dari Lab: Admin, Analyst, Supervisor/Chemist, Manager").

## 2. Kenapa sumber data kepegawaian harus pindah

Hari ini B-LIMS membaca pegawai dari view PeopleSoft
`HR_USER.PS_EMPL_ACTV_SIMPLE_V` (577 karyawan) lewat `BlimsHrService` —
lihat `docs/STRUKTUR.md`. View itu punya `POS_ID` dan `POS_REPORT_TO`, jadi
sekilas sudah cukup untuk membangun rantai atasan.

**Ternyata tidak cukup.** View itu tidak punya kolom PJS (pejabat sementara).

Diperiksa 26 Agustus 2026 di sumber yang dipakai mansuite: dari 19 kursi di
section laboratorium, **3 kursi sedang dipegang PJS** — CB3200, CB3300, dan
CB3400, yaitu Supervisor Shift A, B, dan C. Artinya kalau alur approval dibangun
di atas view PeopleSoft, permintaan persetujuan hari ini akan dikirim ke **tiga
supervisor yang sedang tidak menjabat**. Bukan risiko teoretis — kondisinya
sedang begitu saat dokumen ini ditulis.

Sumber yang dipakai mansuite, `APP_POSITION_VIEW`, punya kolom `PJS_EMPL_ID` /
`PJS_EMPL_NAME` / `PJS_EMAIL` **dan** kolom `HOLDER_EMPL_ID` / `HOLDER_EMPL_NAME`
/ `HOLDER_EMAIL` yang **sudah menyelesaikan urusan PJS-nya sendiri**: untuk
ketiga kursi di atas, `HOLDER_EMPL_ID` menunjuk ke PJS-nya, bukan ke pemangku
definitif. Aplikasi cukup membaca `HOLDER_*` dan tidak perlu tahu-menahu soal
tanggal berlaku.

Kesimpulan: **alur approval memakai `APP_POSITION_VIEW`.** `BlimsHrService`
yang lama tidak perlu dibongkar — ia masih dipakai modul lain (MPS, QMS) dan
dibiarkan apa adanya.

## 3. Struktur jabatan laboratorium (sudah dipastikan)

Section lab = **`CB3000` "LAB & ENVIRONMENT CONTROL"**, 19 kursi — angka yang
sama dengan 19 personel yang selama ini dipakai modul MPS. Kolom `SUPERIOR_ID`
membentuk pohon berikut:

```
CB0000
└── CB3000  MANAGER, LAB&ENVIRONMENT CTRL
    ├── CB3200  SUPERVISOR, SHIFT A LABORATORY
    │   ├── CB3210  SHIFT ANALYST, GAS LABORATORY
    │   └── CB3220  SHIFT ANALYST, WET LABORATORY
    ├── CB3300  SUPERVISOR, SHIFT B LABORATORY
    │   ├── CB3310  SHIFT ANALYST, GAS LABORATORY
    │   └── CB3320  SHIFT ANALYST, WET LABORATORY
    ├── CB3400  SUPERVISOR, SHIFT C LABORATORY
    │   ├── CB3410  SHIFT ANALYST, GAS LABORATORY
    │   └── CB3420  SHIFT ANALYST, WET LABORATORY
    ├── CB3500  SUPERVISOR, SHIFT D LABORATORY
    │   ├── CB3510  SHIFT ANALYST, GAS LABORATORY
    │   └── CB3520  ANALYST, SHIFT WET LABORATORY
    ├── CB3600  DAY SUPERVISOR, LAB & ENV CNTR
    │   ├── CB3610  ANALYST, GAS LABORATORY
    │   ├── CB3620  ANALYST, WET LABORATORY
    │   └── CB3630  OFFICER, ENVIRONMENT CONTROL   ← 2 baris, satu kursi dua pemegang
    └── CB3700  SHIFT SUPERVISOR, LAB RELIEF
```

**Konsekuensi rancangan yang penting:** rantai Analis → Supervisor → Manajer
**keluar sendiri dari `SUPERIOR_ID`** — dua lompatan, tanpa perlu mencari
judul jabatan sama sekali.

Ini membuat dua hal jadi tidak perlu:

1. `HrEmployeeService.atasanBerjabatan(..., "MANAGER", maksLangkah)` yang ada
   sekarang — menyusuri ke atas sampai menemukan judul jabatan yang mengandung
   kata "MANAGER" — **tidak diperlukan lagi**, dan sebaiknya tidak dipakai untuk
   alur baru. Alasannya di §9 poin 1.
2. Meng-*hardcode* `pos_id` supervisor seperti yang dilakukan mansuite
   (`SUPERVISOR_POS_ID = "CA3A00"`) juga **tidak perlu ditiru**. Struktur lab
   kita lebih rapi daripada yang mereka hadapi: `SUPERIOR_ID` seorang analis
   sudah menunjuk supervisor shift-nya yang benar. Yang perlu dikonfigurasi
   paling banyak satu nilai: `CB3000` sebagai jangkar rung manajer — dan itu pun
   bisa diturunkan dari `SUPERIOR_ID` supervisor, satu lompatan lagi.

## 4. Bentuk mesin approval yang ditiru dari mansuite

Yang ditiru **bukan kode motor overhaul-nya**, melainkan paket
`com.badaklng.approvalmodule` — mesin approval generik yang tidak punya
dependensi apa pun ke tabel bisnis. Modul bisnis yang memanggilnya, bukan
sebaliknya.

Dua titik sambung berbasis `supports(requestType)`; Spring meng-inject
`List<ChainResolver>` dan service memilih bean yang cocok, jadi **tidak ada satu
pun `if (requestType.equals(...))` di kode inti**:

| SPI | Tugas |
|---|---|
| `ChainResolver` | siapa yang menyetujui & urutannya → `List<ResolvedRung>` |
| `ApprovalLinkResolver` | ke mana tombol "lihat" di inbox mengarah |

Menambah jenis dokumen baru = tambah 2 kelas + 1 baris seed, **nol perubahan di
kode bersama**.

Tiga keputusan desain mansuite yang layak ditiru apa adanya:

1. **Satu tabel approval untuk semua modul.** `request_id` sengaja **tanpa FK** —
   itulah yang membuatnya bisa melayani berapa pun modul.
2. **Kolom `description` di-denormalisasi** saat submit. Halaman "inbox approval"
   lintas modul bisa dirender tanpa join sekali pun ke tabel bisnis.
3. **Seluruh rantai ditulis sekaligus saat submit**, semua anak tangga berstatus
   `pending` sejak awal — bukan dibangun bertahap. Jadi seluruh jalur persetujuan
   sudah terlihat pengguna sejak hari pertama.

Satu rung boleh punya beberapa kandidat → **OR-group, siapa cepat dia menang**,
sisanya otomatis `cancelled`. Mansuite mengunci grupnya dengan `SELECT ... FOR
UPDATE` supaya dua klik bersamaan ter-serialisasi, bukan balapan.

Analisis lengkap mesin ini (termasuk PL/SQL `PKG_APPROVAL`, alur notifikasi,
dan temuan keamanannya) ada di berkas kerja penulis
`Magang_IT_Badak/LIMS/mansuite-approval-analysis.md` — **di luar repo ini**,
minta ke Fijar atau baca ulang langsung dari repo mansuite.

## 5. Kabar baiknya: fondasinya sudah ada

B-LIMS sudah memakai pustaka `com.badaklng:platform` **versi 1.2.1 — sama persis
dengan mansuite** (lihat `pom.xml`). Jadi `AppUser`, `AppUserRepository`,
`PageAccessGuard`, `SecurityUtils`, dan `AppMailService` semuanya sudah tersedia.
Yang belum ada cuma: entitas posisi, tabel approval, dan mesinnya.

Approval B-LIMS yang sekarang (`BlimsApprovalMailService` +
`templates/blims/approval.html`) masih ad-hoc: dua langkah, tanpa rantai
generik. Itu **tidak dihapus** sampai yang baru terbukti jalan.

## 6. Tiga opsi akses ke data jabatan, dan yang dipilih

Sumber `APP_POSITION_VIEW` ada di Oracle **ELLDEV**, schema **MAINTS** — schema
milik mansuite. Akun yang tersedia punya hak **tulis penuh** atas schema itu
(`CREATE TABLE`, `CREATE PROCEDURE`, dan DML atas semua tabel mansuite), dan
**tidak punya `CREATE USER`** — jadi kita tidak bisa membuat schema sendiri.

| | Batas pemisahnya | Butuh DBA | Kesegaran data | Koneksi saat runtime |
|---|---|---|---|---|
| A. Baca langsung dengan flag read-only | disiplin kita sendiri | tidak | selalu | ada, terus-menerus |
| B. **Schema `blims` sendiri + `GRANT SELECT`** | **dipagari dari sisi database** | **ya** | selalu | ada, tapi tidak bisa menulis |
| C. Salin sekali, jalan dari salinan sendiri | beda database | tidak | ikut jadwal sync | tidak ada |

**Yang dipilih: B.** Alasannya: pada opsi A, pagar "read-only" itu kita pasang
sendiri di sisi aplikasi — bukan pagar dari sisi mansuite. Kalau ada kode kita
yang keliru, atau kredensial itu terpakai di tempat lain, tidak ada apa pun yang
menghalangi. Opsi B memindahkan pagar itu ke sisi database, tempat yang benar.

Opsi C tetap dicatat karena masuk akal dan **B-LIMS sudah punya polanya** —
`POST /mps/person/sync-hr` menarik personel lab dari Oracle HR ke `MPS_PERSON`
lalu modul MPS bekerja dari salinan itu. Kalau permintaan schema ke admin ternyata
lama atau ditolak, **opsi C adalah rencana cadangan yang bisa dikerjakan tanpa
izin siapa pun**. Harganya: PJS baru tidak langsung terbaca, harus menunggu sync
berikutnya — mitigasinya sync terjadwal harian, tombol "Sync sekarang" manual,
dan tampilkan "terakhir disinkron" di halaman approval supaya tidak ada yang
tertipu data basi.

## 7. Yang harus diminta ke admin/DBA — bawa daftar ini apa adanya

1. **Schema Oracle `blims`** sendiri, dengan quota tablespace yang wajar.
2. **`GRANT SELECT ON maints.app_position_view TO blims`** — hanya SELECT, hanya
   view itu. Tidak perlu akses ke tabel mansuite yang lain.
3. **Synonym** supaya bisa dipanggil tanpa awalan schema:
   `CREATE SYNONYM blims.app_position_view FOR maints.app_position_view;`
   (mansuite memanggilnya sebagai nama polos tanpa schema.)
4. **Akses ke ELLPRD**, bukan cuma ELLDEV. Yang ada sekarang instance **DEV**
   (`ELLDEV`, instance `IHDEVCDB`). B-LIMS produksi berjalan di 8103 dan butuh
   sumber produksi. mansuite sendiri di prod memakai **JNDI WebLogic**, bukan
   kredensial di berkas properties.
5. Tanyakan juga: **siapa/apa yang me-refresh `APP_POSITION_DUMMY`**, dan
   seberapa sering (lihat §9 poin 3).

Kredensial ELLDEV yang dipakai penulis untuk memeriksa **tidak ditulis di repo
ini** — ikuti pola `docs/KEAMANAN.md` dan `docs/config-produksi-contoh.properties`:
password hanya dari `labcore/config/secrets.properties` (mode 0600, di luar git).
Mintalah ke Fijar atau ke Mas Olfat (pemilik mansuite). Password yang beredar
lewat percakapan sebaiknya **dirotasi** sebelum dipakai permanen.

## 8. Urutan kerja yang disarankan

1. Pastikan §7 nomor 1–3 sudah jadi, lalu uji satu `SELECT` sederhana dari
   schema `blims` ke `app_position_view`.
2. Salin paket `approvalmodule` dari mansuite, ganti prefiks nama tabel
   `overhaul_*` → `blims_*` (kalau dibiarkan, namanya menyesatkan).
3. Salin PL/SQL `PKG_APPROVAL` + `PKG_NOTIFICATION`. **Catatan:** paket-paket ini
   **belum ter-deploy di ELLDEV** — acuannya berkas SQL di repo mansuite
   (`sql/Minimal/08_transaction_packages.sql`), bukan isi schema MAINTS.
4. Tambahkan **dua kolom sejak awal**, jauh lebih murah sekarang daripada
   ditambal belakangan:
   - `candidate_type VARCHAR2(20) DEFAULT 'POSITION' NOT NULL` — mansuite sendiri
     merekomendasikan ini di dokumen rancangan mereka tapi belum mengerjakannya.
     Tanpa kolom ini, approval hanya bisa ditujukan ke jabatan; orang yang tidak
     punya kursi di org-chart tidak bisa jadi penyetuju selamanya.
   - **Kolom komentar/alasan per langkah.** mansuite tidak punya ini — alasan
     penolakan mereka simpan di tabel bisnis. Untuk laboratorium yang butuh jejak
     audit per langkah, ini kemungkinan besar wajib.
5. Tulis `ChainResolver` untuk jenis dokumen B-LIMS, memakai `SUPERIOR_ID`
   seperti §3 — **jangan** meniru hardcode `pos_id` ala mansuite.
6. Uji end-to-end dengan menjalankan UI sungguhan (isi form, submit, screenshot),
   bukan cuma membaca kode. Wajib menguji **kursi ber-PJS** (CB3200/CB3300/CB3400)
   dan **kursi berpemegang ganda** (CB3630) — dua kasus itu yang paling gampang
   salah dan paling tidak kelihatan dari membaca kode.

## 9. Jebakan yang sudah diketahui — mahal kalau diulang

1. **Jangan menyusuri org-chart mencari kecocokan judul jabatan.** Cara
   `atasanBerjabatan(..., "MANAGER")` yang ada di B-LIMS sekarang persis
   pendekatan yang **dibuang mansuite** di commit `9b3329a` karena rapuh:
   satu perubahan penulisan judul jabatan di HR bisa memutus rantai **diam-diam**,
   tanpa error. Pakai `SUPERIOR_ID`, bukan pencocokan teks.

2. **`POS_ID` tidak unik.** `CB3630` muncul dua baris — satu kursi, dua pemegang.
   Jangan pernah memakai `findById()` bawaan JPA pada entitas posisi; ia
   mengasumsikan satu baris per id dan akan melempar `NonUniqueResultException`.
   Pakai metode yang mengembalikan `List`.

3. **Di ELLDEV, `APP_POSITION_VIEW` cuma view tipis di atas tabel
   `APP_POSITION_DUMMY`** (607 baris = 607 baris) — jadi **salinan statis**, bukan
   view SHEQSUITE yang hidup. Datanya asli, tapi tidak ikut berubah sendiri kalau
   ada rotasi jabatan atau PJS baru. Di produksi (ELLPRD), nama yang sama menunjuk
   view SHEQSUITE asli. Jangan berasumsi perilaku dev = perilaku prod.

4. **Persilangan identitas.** Di mansuite berlaku
   `app_position_view.holder_empl_id == APP_USER.username`, **bukan** `user_id`
   (yang tetap UUID acak). Mereka pernah kena bug ini dua kali — ada dua tempat
   di kode mereka bertanda *"same bug as..."*. Di B-LIMS, persilangannya
   `User.employeeId` (NIK, diisi dari atribut LDAP saat login pertama, dengan
   cadangan cocok-nama-persis ke HR — lihat `BlimsController.nikSaya()`).
   Pastikan pemetaan ini benar **sebelum** membangun di atasnya.

5. **Jangan menjalankan ETL massal milik mansuite**
   (`sql/Minimal/04_maintenance_scripts.sql`). Skrip itu membuat akun untuk
   **setiap** pekerja dengan **satu hash bcrypt yang sama** dan `auth_type='LOCAL'` —
   artinya satu password yang diketahui berlaku untuk seluruh akun pekerja.
   Skripnya sendiri memperingatkan hal ini. Pakai pola `AppUserSyncService`
   (`auth_type=LDAP`, tanpa password, tanpa role — role tetap diberikan manual).
   Per 26 Agustus 2026 skrip itu **belum pernah dijalankan** di ELLDEV
   (`APP_USER` baru berisi 12 akun), dan sebaiknya tetap begitu.

## 10. Yang masih butuh jawaban client

1. **Analis itu pengaju saja, atau ikut menyetujui?** Di mansuite, rung pertama
   adalah *verificator* — rekan sejawat yang memeriksa lebih dulu, siapa cepat dia
   menang, dan si pengaju dikecualikan dari daftar kandidat. Kalau di B-LIMS
   analis hanya mendaftarkan, rantainya 2 anak tangga (Supervisor → Manajer);
   kalau ada verifikasi antar-analis dulu, jadi 3 dan bentuknya sama persis
   dengan mansuite.

2. **Supervisor & Manajer ditentukan dari `SUPERIOR_ID` si pengaju (dinamis),
   atau dari kursi lab yang tetap?** Yang pertama mengikuti siapa yang submit —
   analis Shift A ke Supervisor Shift A. Yang kedua selalu kursi yang sama siapa
   pun pengajunya. mansuite sengaja memilih yang kedua; struktur lab kita membuat
   yang pertama lebih masuk akal, tapi ini keputusan client.

3. **Rung yang punya beberapa kandidat: "siapa cepat dia menang" atau "semua
   harus setuju"?** Mesin mansuite **hanya** mendukung yang pertama. Kalau
   laboratorium butuh verifikasi ganda (mis. dua analis harus sama-sama
   menyetujui satu hasil uji), itu pekerjaan tambahan di `ResolvedRung` dan di
   `PKG_APPROVAL.resolve_group_for_actor` — bukan konfigurasi.

4. **Permintaan dari departemen lain** (kalimat client 5 Agustus 2026: *"kalau dia
   me-request, dia sebagai customer — butuh approval atasannya, entah manager atau
   spv-nya"*). Orang dept lain **tidak** ada di section `CB3000`, jadi rantainya
   berbeda: atasannya diambil dari `SUPERIOR_ID` di section mereka sendiri. Perlu
   dipastikan apakah cukup atasan langsung, atau harus manajer dept-nya.

## 11. Referensi

- [`RENCANA-RBAC.md`](./RENCANA-RBAC.md) — hak akses halaman; §1 memuat kalimat
  client yang jadi asal-usul kebutuhan approval ini
- [`STRUKTUR.md`](./STRUKTUR.md) — sumber data kepegawaian yang dipakai hari ini
- [`ORACLE.md`](./ORACLE.md) · [`RENCANA-ORACLE.md`](./RENCANA-ORACLE.md) —
  rencana pemindahan penyimpanan B-LIMS ke Oracle; berkaitan tapi **terpisah**
  dari dokumen ini, dan tidak memblokirnya
- [`KEAMANAN.md`](./KEAMANAN.md) — aturan penyimpanan kredensial
- Repo mansuite: `gitea.badaklng.com/olfatfaiz/mansuite.git` — baca
  `docs/approval-module-extension-guide.md` (cara menyambung jenis permintaan
  baru) dan `docs/approval-chain-user-dept-targeting-proposal.md` (rancangan
  `candidate_type` yang belum mereka kerjakan)
