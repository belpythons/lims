# Roadmap — ke mana aplikasi ini dibawa

## Keadaan sekarang: ada DUA basis kode

| | **BLIMS 8103** (repo ini) | **blims-gitea** (repo `Fijarsatria07/BLIMS`) |
|---|---|---|
| Status | **Berjalan di produksi**, dipakai setiap hari | Kode saja, **belum pernah di-deploy** |
| Fitur | **Lengkap** — semua modul yang dibangun | ±60% (Governance, QA, CAPA belum) |
| Spring Boot | 3.2.5 / Java 17 | 2.7.18 / Java 8 |
| Package | `com.badak.laboratory` | `com.badaklng.blims` |
| Pustaka bersama | tidak ada | `com.badaklng:platform:1.2.1` |
| **Manajemen hak akses** | **hardcode di 25 berkas** | **berbasis database + UI admin** |
| Data | H2 produksi berisi data client | hanya H2 uji sekali pakai |

Keduanya bukan duplikat: yang satu **hidup tapi kaku**, yang satu **rapi tapi belum hidup**.

## Kebutuhan yang mendorong perubahan

Kebutuhan yang disampaikan:

> Manajer / supervisor bisa mengakses menu tertentu, analis tidak. Kalau supervisor cuti,
> wewenangnya bisa digantikan orang lain sementara.

Ini **tidak bisa dipenuhi oleh 8103 apa adanya**:

```
8103 sekarang:
   Mau ubah hak akses  →  edit Java  →  compile  →  deploy ulang  →  aplikasi restart
   Supervisor cuti     →  TIDAK BISA digantikan tanpa ubah kode
```

Pustaka `platform` sudah menyediakan persis yang dibutuhkan:

| Tabel | Fungsi |
|---|---|
| `app_role` | Daftar peran (Admin, Manager, Supervisor, Analyst, …) |
| `app_page` | Daftar halaman yang bisa dikontrol |
| `app_role_page` | Peran X boleh aksi apa di halaman Y — **per aksi**, bukan cuma buka/tidak (`READ`, `SUBMIT`, `DELETE`, …) |
| `app_user_role` | **Satu user boleh punya beberapa peran** ← inilah yang menyelesaikan kasus "supervisor cuti" |
| `app_menu` | Menu sidebar mengikuti hak akses otomatis |

Ditambah layar admin siap pakai (`/admin/role`, `/admin/user`, `/admin/page`, `/admin/menu`)
— **ubah hak akses cukup lewat web, tanpa sentuh kode, tanpa deploy ulang.**

Kasus "supervisor cuti" jadi sesederhana: buka `/admin/user`, tambahkan peran Supervisor ke
orang penggantinya, cabut lagi saat yang bersangkutan kembali.

## Rencana bertahap

### Tahap 1 — Amankan & rapikan yang berjalan ✅ *(repo ini)*

- Source code masuk git, tidak ada lagi backup jar manual.
- Struktur folder jelas, ada dokumentasi.
- Kredensial keluar dari kode.
- **Tidak ada perubahan pada aplikasi yang berjalan** — murni merapikan.

*Nilainya: berhenti kehilangan pekerjaan karena tertimpa, dan porting berikutnya membaca
dari source yang bersih, bukan hasil bongkaran.*

### Tahap 1b — Fitur baru atas permintaan client ✅ *(29 Juli 2026)*

Dikerjakan langsung di repo ini dan sudah ter-deploy ke 8103:

| Permintaan | Hasil |
|---|---|
| MPS pakai bar atas seperti QMS & Lab Data | Sidebar dihapus, `mps-layout` kini menyediakan fragment `shell(active)` |
| Survey Kepuasan Pelanggan masuk ke Customer Related, isinya Form + Laporan | Halaman `customer-survey` jadi redirect; kartu Form (link GForm + spreadsheet respons) dan Laporan digabung ke `customer-feedback` |
| Metode Uji: TKI, TKPA, TKO, TRA + folder per laboratorium + Register | Kartu per jenis; TKI/TKPA/TRA berisi folder Gas/Wet/Oil/LNG/Environment Control dengan tabel register; TKO unggah berkas langsung; Register menyimpan PDF bertanda tangan per jenis+lab |
| Standar Acuan: folder SNI, ASTM, SM, GPA, ISO | Lima folder, unggah/unduh berkas di dalamnya |
| Validasi & Verifikasi Metode per parameter | Daftar parameter diambil dari master parameter uji Lab Data (kunci `TEST`), rekaman per parameter |
| Estimasi Ketidakpastian | Pola sama, kolom u / U / faktor cakupan k |
| Daftar Standar Eksternal | Kendali dokumen asal luar: edisi, status keberlakuan, verifikasi terakhir, lokasi, PIC |
| Module baru Maintenance & Calibration | Dashboard pengingat + register alat + kalibrasi + PM (tandai selesai → jadwal siklus berikutnya otomatis) + kerusakan alat |

Tabel register Metode Uji di-seed dari **6 PDF register resmi client** (TKI & TKPA untuk Gas,
Wet, dan Environment Control) — 178 entri, diparse apa adanya. Selain itu **tidak ada data
contoh**: Standar Acuan, Validasi & Verifikasi, Ketidakpastian, Standar Eksternal, dan
seluruh module Maintenance mulai kosong karena isinya milik laboratorium.

### Tahap 2 — Selesaikan porting ke standar `platform`

Sisa di `blims-gitea`: Governance & Management System, Quality Assurance, CAPA
(±4.800 baris). Sumbernya dibaca dari repo ini.

### Tahap 3 — Jalankan versi standar di VM

Ini yang **belum pernah dilakukan** dan justru paling menentukan:

1. Deploy `blims-gitea` di **port terpisah** (mis. 8105) — 8103 tetap jalan normal.
2. Sambungkan ke **salinan** database produksi (jangan yang asli).
3. Bandingkan fitur satu per satu dengan 8103.
4. Susun peran & hak akses sungguhan lewat layar admin.

### Tahap 4 — Pindah, kalau sudah terbukti

Pindah hanya kalau Tahap 3 terbukti setara. Kalau tidak, 8103 tetap dipakai dan tidak ada
yang dirugikan.

## Hal yang harus jujur diakui

1. **`platform` justru pakai Spring Boot lebih lama** (2.7.18, dukungan resminya sudah
   berakhir) dibanding 8103 (3.2.5). Ini konsekuensi mengikuti standar perusahaan, bukan
   peningkatan teknis. Perlu ditanyakan ke pemilik `platform` apakah ada rencana naik versi.

2. **Kesesuaian skema database belum diuji.** `blims-gitea` memang dirancang memakai tabel
   generik `blims_master_item` yang sama, tapi belum pernah diadu dengan data produksi
   sungguhan. Ini risiko terbesar Tahap 3 dan harus diuji pakai salinan database.

3. **Alternatif yang juga masuk akal:** menambahkan RBAC berbasis database **langsung ke
   8103** tanpa pindah platform. Lebih cepat, tidak perlu porting sisa 4.800 baris, dan
   tetap di Spring Boot 3.2.5 — tapi tidak mengikuti standar perusahaan dan tidak dapat
   layar admin gratis. Layak dipertimbangkan kalau kebutuhan role management ternyata
   mendesak.
