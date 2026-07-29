# Struktur & Peta Folder

## 1. Folder mana yang mana? (bacaan wajib)

Dulu ada 3 folder di server tanpa penjelasan, dan gampang tertukar. Ini peta jelasnya:

| Folder di server | Perannya | Boleh diedit? |
|---|---|---|
| `/home/alfian/labcore/` | **Tempat aplikasi BERJALAN.** Isinya jar yang sudah jadi + folder `data/` berisi database client asli. Ibarat "ruang server". | **JANGAN.** Hanya diisi hasil deploy. |
| `/home/alfian/blims-live/` | **Tempat KERJA — repo git ini.** Semua source code ada di sini. Ibarat "meja kerja". | **YA.** Semua perubahan dimulai di sini. |
| `/home/alfian/xlims-work/` | **Cara kerja LAMA** (decompile + edit jar + backup manual). Dipertahankan sementara sebagai jaring pengaman, akan dipensiunkan. | Tidak perlu lagi. |

**Aturan sederhana: edit di `blims-live`, hasilnya masuk ke `labcore`. Titik.**

## 2. Kenapa dulu ada "decompile"? Apakah itu normal?

**Tidak normal.** Ini penjelasannya:

Alur pengembangan Java yang **normal**:

```
source code (git)  →  compile  →  aplikasi.jar  →  deploy
```

Yang **terjadi di sini sebelum repo ini ada**:

```
                          ??? source code hilang ???
                                     │
        aplikasi.jar (sudah jadi) ───┴──→ DECOMPILE ──→ source hasil bongkaran
                                                              │
                                              edit ───────────┤
                                                              ↓
                                                          compile → jar → deploy
```

Langkah **decompile** itu = "membongkar balik" aplikasi yang sudah jadi supaya kodenya bisa
dibaca lagi. Itu langkah **darurat** karena source aslinya tidak ada. Kerugiannya:

- Nama variabel & komentar asli hilang, kode jadi lebih sulit dibaca.
- Tidak ada riwayat — makanya orang menyimpan salinan `.bak` manual.
- Rawan: kalau folder hasil bongkaran tertimpa, pekerjaan hilang (dan ini **sudah pernah
  terjadi beberapa kali**).

**Setelah repo ini ada, decompile TIDAK dibutuhkan lagi selamanya.** Source-nya sudah
tersimpan permanen di git. Yang tersisa hanya `compile` — dan itu memang wajar, semua
proyek Java melakukannya.

## 3. Susunan kode

```
src/main/java/com/badak/laboratory/
├── LaboratoryInventoryApplication.java   ← titik mulai aplikasi
│
├── blims/          (38)  ← MODUL YANG AKTIF DIPAKAI
│                          Laboratory Data, QMS, MPS
├── controller/     (22)  ← controller modul lama + auth
├── service/        (19)  ← logika bisnis
├── repository/     (35)  ← akses database
├── model/          (36)  ← struktur tabel (entity)
├── config/         (12)  ← keamanan, LDAP, dll
└── dto/             (4)

src/main/resources/
├── templates/     (164)  ← halaman web (Thymeleaf)
├── static/         (41)  ← css / js / gambar
└── application.properties
```

### Mana modul yang benar-benar dipakai?

Ini sumber kebingungan yang sering terjadi — ada **dua** modul "Laboratory Data":

| | Status |
|---|---|
| `blims/` → URL `/blims` | **INI YANG DIPAKAI.** Semua fitur yang dibangun ada di sini. |
| `controller/LabDataController` + `model/Sample`, `SampleBatch` → URL `/lab-data` | **SUDAH MATI.** Sisa versi lama, tidak dipakai siapa pun. |

Jangan sampai tertukar. Kesalahan ini pernah membuat satu upaya migrasi mengerjakan modul
yang salah selama berminggu-minggu.

### Isi package `blims/` (modul aktif)

| Kelompok | Keterangan |
|---|---|
| `BlimsController`, `BlimsService` | Alur sampel: register → terima → preparasi → input hasil → validasi → approval → laporan |
| `BlimsQms*Controller` (±25 berkas) | Quality Management System: dokumen, audit, CAPA, training, kompetensi, dsb |
| `BlimsMpsController` | Manpower & Schedule — jadwal kerja / roster |
| `BlimsMasterItem` | Satu tabel generik (`blims_master_item`) dipakai bersama banyak modul lewat kolom `module` + `c1`–`c6`. Sengaja begitu sejak awal, supaya tidak perlu bikin tabel baru tiap fitur. |
| `BlimsLandingController` | Halaman depan sebelum login |

## 4. Database

| Datasource | Isi |
|---|---|
| H2 file `data/laboratory_db` | **Data client asli** — seluruh data aplikasi |
| Oracle `hr-datasource` | Data kepegawaian (baca-saja, sistem HR perusahaan) |
| LDAP | Autentikasi login karyawan |

`ddl-auto=update` → Hibernate menyesuaikan struktur tabel otomatis saat aplikasi start.
Artinya **mengubah kelas entity akan mengubah tabel di database produksi.** Hati-hati.
