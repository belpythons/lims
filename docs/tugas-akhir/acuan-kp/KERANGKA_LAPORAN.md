# Kerangka Laporan KP — Security Suite (SES), Modul Badge & Izin Barang Masuk

**Penyusun**: Belva Pranama Sriwibowo (202312066) · Teknik Informatika STITEK Bontang
**Tempat KP**: PT Badak NGL — Dept. Business Support, Section Information Technology
**Periode**: 3 Agustus – 30 November 2026
**Acuan format**: *Panduan KP Untuk Mahasiswa — Jalur Magang 2021* (STITEK Bontang)
**Bidang pekerjaan (Lampiran 7)**: Web Programmer

> Dokumen ini adalah **gate konfirmasi**. Setelah disetujui, naskah ditulis per bab.

---

## 1. Angka kunci yang sudah diverifikasi langsung

Semua angka di bawah ditarik ulang dari sumbernya, bukan disalin dari dokumen perantara.

### Sebelum — skema lama (ELLDEV)

| Fakta | Nilai | Sumber bukti |
|---|---|---|
| Jumlah tabel | **76** | Log migrasi di DB: `APP_SCHEMA_MIGRATION` V000 — *"backup data 76 tabel ke BK_*"* (11 Nov 2026 06:47) |
| View | 14 | `docs/DB_ELLDEV_SAAT_INI.md` (dump DDL ELLDEV 2026-11-09) |
| Index | 106 | idem |
| Sequence | 42 | idem |
| **Package PL/SQL** | **0** | idem — *"Dump ELLDEV tidak memuat package"* |
| Tabel engine approval | 11 | `SES_APPROVAL_CHAIN/STEP/STEP_TASK/TASK/TASK_ASSIGNEE/ASSIGNEE/ASSIGNEE_DEF/CHKP/SIGNOFF/HISTORY/INSTANCE` |
| Baris galat produksi tercatat | 124 | tabel `APP_ERROR` pada dump |
| Tabel IMB lama `SES_MAT_*` | 12, hampir semua **0 baris** | `docs/DB_ELLDEV_SAAT_INI.md` kolom "Baris (saat dump)" |

### Sesudah — skema baru 261113 (diverifikasi langsung di Oracle XE lokal, 16 Nov 2026)

| Fakta | Nilai | Cara verifikasi |
|---|---|---|
| Tabel domain | **27** (26 tabel baru + `SES_USER_EXT` yang dipertahankan) | `user_tables` minus `APP_*` |
| View presentasi | **48** (47 `SES_V_*` + 1 `SES_BIMA_APPROVAL_V`) | `user_views` |
| Index buatan pada tabel domain | **33** (non-unique, di luar PK/UNIQUE) | `user_indexes` |
| Package produksi | **8** (+1 `PKG_SEED_DEMO` khusus data contoh lokal) | `user_objects`, semuanya `VALID` |
| Package `INVALID` | **0** | `user_objects` |
| Tanggal migrasi diterapkan | **13 Nov 2026 03:43** | `APP_SCHEMA_MIGRATION` V261113 |

> **Catatan kejujuran yang wajib masuk laporan**: migrasi `V261113` sudah berjalan di XE lokal, tetapi
> berkas `sql/local/261113-remodel/`, `sql/production/261113/` dan dokumen pendukungnya **belum
> di-commit** per 16 Nov 2026. Rilis juga **belum pernah dijalankan di ELLPRD (produksi)**.

### Hasil pengujian

| Lapisan | Hasil | Sumber |
|---|---|---|
| PL/SQL (`smoke_packages.py`) | 34/34 | `docs/HASIL_PERBAIKAN_261113.md` |
| Intranet `mvn test` | 82 lulus / 85 (3 gagal = tes usang yang menguji template terhapus) | idem |
| Internet | 13/13 | idem |
| **E2E HTTP** | **124/124** (Badge 29, Stiker 33, IMB 39, Rumah 23) | idem |
| Browser (Chrome) | 29 halaman GET tanpa error | idem |

### Kronologi dari git (atribusi apa adanya)

| Periode | Isi | Bukti |
|---|---|---|
| 3 Agt – 9 Sep | Onboarding, observasi masalah, pengumpulan kebutuhan — **belum menghasilkan commit** | tidak ada commit atas nama penulis sebelum 10 Sep |
| 10 – 30 Sep | Penyelarasan LDAP/KPI, perpanjangan badge/stiker, redesain alur approval | `7ba474f`, `2d673a7`, `175b2d0`, `50268a7`, `c2cf0c5` |
| **1 Okt** | **Modul Izin Barang Masuk lahir** | `f971ca7` "feat(goods): add goods entry permit module…" |
| 13–21 Okt | Pemisahan build intranet/internet, dokumen izin + QR, rilis produksi 261019 | `39eea7c`, `be40458`, `c014c44` |
| 23–28 Okt | Optimasi performa (LCP sub-detik), caching bertingkat, PDF splitter | `5a7a740`, `72502f5`, `b86f1af` |
| 29 Okt – 5 Nov | **Perbaikan bug produksi** ORA-01795, ORA-00933, dialect Oracle 11g | `2761c70`, `8ed7cf4`, `434c166` |
| 9–13 Nov | **Audit & perombakan skema**, rilis 261113 | `c21cf23`, `6425a7c`, migrasi `V261113` |

Kontributor lain yang disebut apa adanya: repo di-bootstrap 28 Agt oleh **Olfat Faiz**;
**umrhkm** menyumbang perbaikan independen (`8e26837` paginasi ROWNUM BIMA, `434c166` dialect Oracle,
`d07a224` kredensial contoh keluar dari WAR).

---

## 2. Alur argumen laporan

```
Masalah nyata pasca-launching          →  BAB I.1, BAB IV.2.1
  aplikasi lambat, banyak error, UI membingungkan
          ↓
Riset akar masalah                      →  BAB IV.2.2
  (a) skema terfragmentasi 76 tabel; engine approval menyimpan ORANG bukan POSISI
  (b) aturan bisnis tersebar di Java, cache dipakai sebagai penambal
  (c) celah index pada query panas
          ↓
Solusi                                  →  BAB IV.2.3 – 2.5
  1. skema dirancang ulang (26 tabel, approval berbasis posisi, tahap diturunkan di view)
  2. aturan bisnis pindah ke package PL/SQL; Java jadi tipis (MVC + Service + Repository atas view)
  3. modul Izin Barang Masuk dibangun sebagai pencatatan alur yang sebelumnya tidak ada
          ↓
Pengujian & hasil terukur               →  BAB IV.2.6
          ↓
Batasan jujur + saran                   →  BAB IV.2.7, BAB V
```

---

## 3. Kerangka rinci + target halaman

### Bagian awal (romawi i–xii) — ±12 halaman
Sampul · Halaman Persetujuan Dosen Pembimbing `[BUTUH INPUT]` · Halaman Pengesahan `[BUTUH INPUT]` ·
Pernyataan Keaslian (materai) `[BUTUH INPUT]` · Kata Pengantar · Daftar Isi · Daftar Tabel ·
Daftar Gambar · Daftar Modul Program · Daftar Lampiran

### BAB I PENDAHULUAN — ±5 halaman
| Sub-bab | Isi | Sitasi |
|---|---|---|
| 1.1 Latar Belakang | PT Badak NGL sebagai objek vital nasional → kebutuhan kontrol akses orang & barang; SES diluncurkan lalu bermasalah (lambat, error, UI membingungkan); 124 baris `APP_ERROR` sebagai bukti | `tuptuk2018`, `velas2024`, `turetken2017`, `sunyaev2023` |
| 1.2 Tujuan dan Manfaat | Tujuan: merombak skema, memindahkan aturan ke DB, membangun modul IMB. Manfaat bagi perusahaan & penulis | — |
| 1.3 Lingkup Pekerjaan | **Dibatasi pada modul Badge dan Izin Barang Masuk**; modul Stiker & Perizinan Rumah dikecualikan | — |
| 1.4 Waktu dan Tempat | 3 Agt – 30 Nov 2026, Section IT, Dept. Business Support | — |

### BAB II GAMBARAN UMUM — ±6 halaman
2.1 Sejarah · 2.2 Struktur Organisasi `[BUTUH INPUT: bagan Business Support / Section IT]` ·
2.3 Visi dan Misi · 2.4 Budaya Kerja dan Filosofi · 2.5 Logo Perusahaan dan Maknanya
`[BUTUH INPUT: berkas logo resmi]` · 2.6 Deskripsi Penggunaan Teknologi Informasi
(platform internal 1.5.8, Oracle, Spring Boot, WebLogic, ekosistem aplikasi termasuk SES & BIMA).
Sumber: situs resmi publik; yang internal ditandai jelas.

### BAB III METODOLOGI — ±9 halaman
| Sub-bab | Isi | Sitasi |
|---|---|---|
| 3.1.1 Sistem informasi enterprise & usability | definisi, karakteristik antarmuka | `turetken2017`, `sunyaev2023`, `fachrimunandar2025` |
| 3.1.2 Basis data relasional & normalisasi | bentuk normal, evolusi skema | `efendy2018`, `chillon2024`, `eckwert2025` |
| 3.1.3 Index dan tuning Oracle | jenis index, biaya, tuning Oracle 11g | `almeida2019`, `samidi2023`, `maesaroh2022`, `mozaffari2024` |
| 3.1.4 Aturan bisnis di basis data | package/stored procedure vs logika di aplikasi; view sebagai lapisan baca | `septiadi2020`, `aulia2023`, `izah2025` |
| 3.1.5 Design pattern & keterbacaan | MVC, Service Layer, Repository; code smell; maintainability | `aniche2017`, `ikhaleel2023`, `halepmollasi2022` |
| 3.1.6 Kontrol akses & pencatatan barang | badge, QR, RFID, sistem barang masuk | `velas2024`, `alsawi2026`, `sarjan2017` |
| 3.2 Metode Pengumpulan Informasi | observasi langsung, analisis dump DB, telaah git log, pengujian E2E, diskusi pengguna | — |
| 3.3 Metode Pengembangan Perangkat Lunak | **Prototyping inkremental** — dibuktikan prototipe HTML (`Badge Request Portal`, `Goods_Entry_Permit_Portal_v2`, `Gate_Security_App_v2`) + rilis beruntun 261019→261113 + siklus QA/E2E | `bjarnason2023`, `prabowo2022`, `prasetyo2024` |

### BAB IV HASIL DAN KEGIATAN — ±25 halaman (inti)

**4.1 Deskripsi Kegiatan** (±4 hal) — posisi penulis, lingkungan kerja, kronologi 7 fase di tabel §1,
peran kontributor lain apa adanya.

**4.2 Hasil Kegiatan** (±21 hal):

| Bagian | Isi | Gambar/Tabel |
|---|---|---|
| 4.2.1 Kondisi awal & identifikasi masalah | gejala pasca-launching + bukti commit perbaikan & `APP_ERROR` | Tabel 4.1 daftar galat produksi |
| 4.2.2 Analisis akar masalah | (a) fragmentasi 76 tabel & approval berbasis orang; (b) aturan bisnis di Java + cache penambal; (c) celah index. Sertakan cuplikan skema lama | Gambar 4.1 ERD lama, Tabel 4.2 sebelum/sesudah |
| 4.2.3 Perancangan skema baru | ERD v5 Badge & IMB, kamus data, keputusan desain (tahap diturunkan di view, approval berbasis posisi, pembayaran digabung ke header) | Gambar 4.2 ERD Badge, Gambar 4.3 ERD IMB, Tabel 4.3–4.5 kamus data |
| 4.2.4 Perancangan index & package | 33 index dan alasannya; 8 package + daftar subprogram | Tabel 4.6 index, Tabel 4.7 package |
| 4.2.5 Implementasi arsitektur kode | `PkgCaller` sebagai satu-satunya jalur tulis; terjemahan ORA-20001/3/4; controller & service tipis; repository hanya baca atas view | Gambar 4.4 arsitektur sebelum/sesudah, Modul Program 4.1–4.4 |
| 4.2.6 Implementasi modul Badge | alur `DRAFT→…→COMPLETED`, token unggah vendor, tahap POS | Gambar 4.5 flowchart, Gambar 4.6–4.9 antarmuka |
| 4.2.7 Implementasi modul Izin Barang Masuk | alur izin, master vendor/sopir/kendaraan, aturan gerbang (Traffic/check-in/check-out/keputusan Perwira), QR | Gambar 4.10 flowchart gerbang, Gambar 4.11–4.14 antarmuka |
| 4.2.8 Pengujian | 4 lapisan pengujian + rincian E2E 124/124 | Tabel 4.8 hasil uji |
| 4.2.9 Hasil & perbandingan | tabel sebelum/sesudah; apa yang membaik dan **mengapa** | Tabel 4.9 metrik |
| 4.2.10 Batasan & yang belum selesai | ELLPRD belum dijalankan; email approval belum di-port; celah DB di `port-notes`; rilis belum di-commit | — |

### BAB V PENUTUP — ±3 halaman
5.1 Kesimpulan (jawab tujuan 1.2) · 5.2 Saran **untuk mahasiswa KP berikutnya**
(bukan untuk perusahaan — sesuai panduan).

### Daftar Pustaka — ±3 halaman
24 referensi IEEE, dinomori otomatis menurut urutan kemunculan pertama.

### Lampiran (L1, L2, …)
Surat keterangan KP `[BUTUH INPUT]` · Form Kehadiran & Aktivitas `[BUTUH INPUT]` ·
Foto kegiatan `[BUTUH INPUT]` · Potongan source code (Courier New 10pt + border)

**Total bagian isi: ±48 halaman** (syarat minimum 40 ✓)

---

## 4. Daftar gambar yang perlu dibuat

| No | Gambar | Cara dibuat | Status |
|---|---|---|---|
| 4.1 | ERD skema lama | `docs/reference/ERD_ELLDEV_SAAT_INI.drawio` | perlu ekspor PNG |
| 4.2 | ERD Badge (baru) | tab "Badge" di `ERD_MAIN (1).drawio` | perlu ekspor PNG |
| 4.3 | ERD Izin Barang Masuk (baru) | tab "Izin Barang Masuk" | perlu ekspor PNG |
| 4.4 | Arsitektur sebelum vs sesudah | dibuat baru | saya buat |
| 4.5 | Flowchart alur Badge | dibuat baru dari `PKG_BADGE` + status | saya buat |
| 4.10 | Flowchart alur gerbang IMB | dibuat baru dari `PKG_IMB.GATE_*` | saya buat |
| 4.6–4.9, 4.11–4.14 | Screenshot antarmuka | jalankan `intranet` profil `xe`, tangkap via browser | perlu persetujuan |
| 2.1 | Struktur organisasi | — | `[BUTUH INPUT]` |
| 2.2 | Logo PT Badak NGL | — | `[BUTUH INPUT]` |

---

## 5. Yang perlu keputusan sebelum menulis

1. **Ekspor ERD**: saya ekspor sendiri lewat browser (app.diagrams.net), atau kamu ekspor manual 3 tab ke PNG?
2. **Screenshot**: boleh saya jalankan aplikasi `intranet` lokal untuk menangkap antarmuka Badge & IMB?
3. **Kerangka ini**: ada bagian yang perlu ditambah, dikurangi, atau digeser penekanannya?
