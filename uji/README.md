# Skrip uji tampilan B-LIMS

Uji ujung-ke-ujung lewat browser sungguhan (puppeteer-core + Chrome sistem).
Bukan unit test — yang diperiksa adalah **apa yang benar-benar terlihat dan
tersimpan**, karena sebagian besar jebakan di aplikasi ini (ternary Thymeleaf,
`th:if` vs `th:with`, `MapAccessor`) **tidak melempar error apa pun** dan hanya
ketahuan lewat pengujian sungguhan.

## Menjalankan

```bash
cd uji
npm install                 # sekali saja, mengambil puppeteer-core
node cek-jadwal.js
```

Chrome dipakai dari instalasi sistem
(`C:/Program Files/Google/Chrome/Application/chrome.exe`) — puppeteer-core tidak
mengunduh browser sendiri. Kalau Chrome Anda di tempat lain, set `BLIMS_CHROME`.

**Semua skrip di sini menunjuk ke instance LOKAL sebagai bawaan.** Produksi 8103
hanya tersentuh kalau `BLIMS_BASE` diisi sendiri — sengaja, supaya menjalankan
skrip tanpa berpikir tidak pernah mengenai data client.

### Variabel lingkungan

| Variabel | Bawaan | Guna |
|---|---|---|
| `BLIMS_BASE` | `http://localhost:8090/blims` | alamat instance yang diuji |
| `BLIMS_SAMPLE` | `66` | id sample yang dipakai uji Result Entry |
| `BLIMS_CSV_DIR` | dicari sendiri | folder berkas contoh GC |
| `BLIMS_UJI_DAFTAR` | tidak diset | `1` = `cek-register-rutin.js` benar-benar mendaftarkan sample |
| `BLIMS_USER` | `admin` | akun yang dipakai skrip untuk masuk |
| `BLIMS_PASS` | `admin123` | sandinya |
| `BLIMS_CHROME` | Chrome sistem Windows | jalur berkas Chrome |

> Bawaan `admin/admin123` adalah akun yang di-seed `DataInitializer` dan
> tercatat sebagai temuan audit. Begitu sandinya diganti, skrip di sini tidak
> ikut rusak — cukup set `BLIMS_USER`/`BLIMS_PASS`.

Menguji instance produksi:

```bash
BLIMS_BASE=http://10.10.1.187:8103/blims node cek-jadwal.js
```

## Daftar skrip

| Skrip | Yang diperiksa | Aman di 8103? |
|---|---|---|
| `cek-alur.js` | letak tab Register Routine, gabungan panel Hasil Uji, dan sample rutin mendarat di Reception | ya **kecuali** `BLIMS_UJI_DAFTAR=1` |
| `cek-tata-letak.js` | filter tertutup bawaan, tombol progres di kolom paling kanan, catatan roster hilang | ya, hanya membaca |
| `cek-approval-tombol.js` | kenapa Approval terasa tidak bisa menyetujui — hanya membaca, tidak menekan apa pun | ya |
| `cek-jserror.js` | error JavaScript di delapan halaman alur sample | ya, hanya membaca |
| `cek-jadwal.js` | layar Jadwal Rutin, kisi hari × shift, pemadatan pola | ya, baris ujinya dihapus lagi |
| `cek-register-rutin.js` | Register Routine: centang otomatis, shift sebagai pilihan | ya **kecuali** `BLIMS_UJI_DAFTAR=1` |
| `cek-metode-alat.js` | pemetaan metode/alat per parameter + penggantian nama kolom | ya, pemetaannya dikembalikan |
| `cek-impor-rangkap.js` | impor berkas biasa, penanganan nama parameter rangkap | ya, tidak pernah menerapkan hasil |
| `cek-gc.js` | impor GC ujung-ke-ujung: nilai langsung tersimpan, unggahan kedua jadi Running berikutnya, injeksi bisa dikeluarkan | **TIDAK** — menulis hasil uji |
| `cek-filter-lipat.js` | filter kiri bisa dilipat, pilihannya diingat | ya |
| `cek-apnote.js` | pembersihan teks halaman Approval | ya |
| `cek-approval.js`, `cek-resultentry.js`, `cek-ikon-lipat.js`, `cek-ikon-qms.js`, `cek-register-substance.js` | pemeriksaan dari gelombang sebelumnya | ya |

> **Aturan yang dipegang semua skrip di sini:** data uji yang dibuat harus
> dihapus lagi oleh skrip yang sama, dan tidak boleh ada penghapusan borongan.
> 8103 berisi data client asli.

## Berkas contoh

`contoh-gc/` memuat dua berkas CSV keluaran GC yang dipakai `cek-gc.js` dan
`cek-impor-rangkap.js` — dua injeksi sample `LCS` yang sama (20 Agu 2026 07:57 dan
08:16), metode GPA 2261, instrumen GC39. Berkas 1150 bertanda `Manual Mod.: Yes`
dan 1151 `No`, jadi keduanya sekaligus menguji penanda intervensi manual.

Jalurnya **dicari**, tidak dipatok: skrip yang sama juga dipakai dari sandbox
`LIMS/kerja/uicheck/` (yang punya `node_modules` tapi tidak punya berkas
contohnya). Kalau tidak ketemu, skripnya berhenti dengan menyebut semua tempat
yang sudah dicoba — supaya kegagalannya terbaca sebagai "berkas contoh tidak ada",
bukan "fitur GC-nya rusak".
