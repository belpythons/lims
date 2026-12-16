# Dokumentasi Tugas Akhir — Pengembangan LIMS Modular

Direktori ini memuat seluruh artefak riset ulang berbasis repositori, himpunan pustaka ilmiah terverifikasi, naskah dan berkas jadi **Proposal Tugas Akhir** (format STITEK Bontang), serta ***Pitch Deck* 14 *slide*** beserta naskah presentasi 20 menit untuk pengembangan ***Laboratory Information Management System* (LIMS) Modular**.

- **Penyusun**: Belva Pranama Sriwibowo (NIM `202312066`)
- **Program Studi**: Teknik Informatika — Sekolah Tinggi Teknologi Bontang (STITEK)
- **Pembimbing**: Rianindya Chandra Hardika, S.T., M.Eng. (NUPTK `6861772673130322`)
- **Tahun Pengajuan**: 2026
- **Lokasi Penelitian (Anonim)**: Laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang, Kalimantan Timur

---

## 1. Peta Isi Direktori `docs/tugas-akhir/`

```text
docs/tugas-akhir/
├── PROMPT-EKSEKUSI.md                 (instruksi induk kerja, read-only)
├── PEMAHAMAN.md                       (ringkasan ruang lingkup, aturan keras, hipotesis, 3 kandidat judul)
├── README.md                          (peta direktori & panduan regenerasi Windows PowerShell 5.1)
├── LAPORAN-EKSEKUSI.md                (laporan eksekusi akhir, statistik, asumsi, & daftar [BUTUH INPUT])
├── acuan-kp/                          (acuan pola pipeline Laporan Kerja Praktik, read-only)
│   ├── KERANGKA_LAPORAN.md            (pola gate kerangka sebelum penulisan)
│   ├── CEK_KEPATUHAN_PANDUAN.md       (pola pemeriksaan kepatuhan otomatis)
│   ├── build_laporan.py, cek_kepatuhan.py, ekstrak_naskah.py, gambar_laporan.py
│   ├── naskah/                        (berkas markdown acuan KP)
│   └── referensi/                     (skrip & hasil referensi acuan KP)
├── referensi/                         (korpus 46 pustaka ilmiah & standar terverifikasi 2017–2026)
│   ├── README.md                      (metodologi pengumpulan, statistik akhir, catatan 19 non-OA)
│   ├── CATATAN_SETUP_PUSTAKA.md       (pengganti Publish or Perish via API terbuka)
│   ├── RINGKASAN_RELEVANSI.md         (pemetaan 46 kunci sitasi terhadap klaim proposal)
│   ├── cari_pustaka.py                (penjaring API Crossref, OpenAlex, DOAJ ke mentah/*.json)
│   ├── verifikasi_pustaka.py          (resolusi DOI/URL, unduh PDF OA legal, ekspor sitasi)
│   ├── terverifikasi.json             (basis data 46 referensi terverifikasi + string IEEE)
│   ├── index.csv                      (indeks tabular 13 kolom)
│   ├── referensi.bib                  (ekspor BibTeX 1:1)
│   ├── referensi.ris                  (ekspor RIS 1:1)
│   ├── mentah/                        (60 berkas JSON hasil penjaringan 20 topik)
│   ├── pdf/                           (27 berkas PDF open-access legal, valid %PDF-)
│   └── metadata-only/                 (19 berkas JSON metadata + abstrak verbatim resmi)
├── riset/                             (artefak riset Fase 0–7)
│   ├── log-akses.md                   (sinkronisasi git, perkakas, & log HTTP situs/API)
│   ├── 01-peta-fitur-aplikasi.md      (audit 5 modul aktif, 2 terkunci, roadmap, & metrik kode)
│   ├── 02-tinjauan-literatur-catatan.md (catatan kritis 3–5 kalimat untuk 46 referensi)
│   ├── 03-keluhan-pengguna.csv        (68 kutipan keluhan verbatim: 22 internal + 46 publik)
│   ├── 03-keluhan-pengguna-rekap.md   (tabulasi silang kategori x skala & jawaban 3 pertanyaan)
│   ├── 03-keluhan-kategori.png        (grafik batang distribusi kategori keluhan)
│   ├── 04-pasar-vendor-segmentasi.md  (pasar global/Indonesia, 14 vendor, paket Lite/Pro/Enterprise)
│   ├── 05-matriks-keterlacakan.md     (26 kebutuhan N01–N26, gap analysis, & pemeringkatan judul)
│   ├── 06-studi-kasus.md              (7 studi kasus operasional sebelum–sesudah)
│   ├── 07-future-development.md       (peta jalan Now / Next / Later)
│   └── 08-ringkasan-eksekutif.md      (ringkasan eksekutif bahan proposal & pitch deck)
├── proposal/                          (Proposal Tugas Akhir STITEK Bontang)
│   ├── KERANGKA_PROPOSAL.md           (gate angka terverifikasi, alur argumen, & kerangka 7 bagian)
│   ├── naskah/                        (sumber kebenaran tunggal markdown per bagian)
│   │   ├── 00-judul.md                (Halaman Sampul Lampiran-1 & Usulan 3 Judul)
│   │   ├── 01-latar-belakang.md       (Latar Belakang Masalah — piramida terbalik)
│   │   ├── 02-tujuan.md               (Tujuan Penelitian & target terukur)
│   │   ├── 03-tinjauan-literatur.md   (Tinjauan Literatur 9 sub-bab + Kerangka Pemikiran)
│   │   ├── 04-sota.md                 (14 Penelitian Terdahulu, Matriks Fitur, & Kebaruan)
│   │   ├── 05-lokasi.md               (Lokasi Penelitian teranonimkan)
│   │   └── 06-jadwal.md               (Jadwal Penelitian 3 Agustus – 30 November 2026)
│   ├── gambar/                        (aset visual proposal)
│   │   ├── logo-stitek.png            (ekstraksi read-only dari laporan.zip di root)
│   │   ├── alur-sebelum-sesudah.drawio / .png
│   │   ├── alur-gc-approval.drawio / .png
│   │   ├── arsitektur-lims.drawio / .png
│   │   └── kerangka-pemikiran.drawio / .png
│   ├── build_proposal.py              (pembangun Proposal_TA_Belva_202312066.docx)
│   ├── cek_kepatuhan_proposal.py      (pemeriksa 20 kriteria panduan TA + anonimisasi)
│   ├── CEK_KEPATUHAN_PROPOSAL.md      (hasil verifikasi 20/20 PASS)
│   ├── Proposal_TA_Belva_202312066.docx (dokumen Word hasil kompilasi)
│   └── Proposal_TA_Belva_202312066.pdf  (ekspor PDF 40 halaman via LibreOffice)
└── pitch-deck/                        (Pitch Deck 14 slide & naskah 20 menit)
    ├── RENCANA-DECK.md                (pemetaan 14 slide, durasi 20 menit, & sumber data)
    ├── build_deck.py                  (pembangun PPTX dari salinan template resmi)
    ├── naskah-pitch-20-menit.md       (naskah lisan lengkap dengan penanda waktu [MM:SS])
    ├── Pitch_Deck_LIMS_Belva.pptx     (presentasi 14 slide hasil kompilasi)
    └── Pitch_Deck_LIMS_Belva.pdf      (ekspor PDF 14 slide via LibreOffice)
```

> **Catatan**: Berkas `Proposal_TA_Belva_202312066.docx` dan `Pitch_Deck_LIMS_Belva.pptx` di root `docs/tugas-akhir/` merupakan artefak awal repositori yang dipertahankan tanpa modifikasi; dokumen final hasil kompilasi berada pada `docs/tugas-akhir/proposal/` dan `docs/tugas-akhir/pitch-deck/`.

---

## 2. Prasyarat Perkakas (Lingkungan Windows PowerShell 5.1)

Seluruh perintah regenerasi di bawah dirancang untuk **Windows PowerShell 5.1** (gunakan pemisah perintah `;` dan pemeriksaan `$LASTEXITCODE`, bukan `&&`):

1. **Python `3.13`** beserta pustaka: `python-docx`, `python-pptx`, `requests`, `matplotlib`, `pillow`, `pypdf`.
   ```powershell
   python -m pip install python-docx python-pptx requests matplotlib pillow pypdf
   ```
2. **LibreOffice** (`soffice.exe`): `C:\Program Files\LibreOffice\program\soffice.exe`
3. **draw.io Desktop CLI** (`draw.io.exe`): `C:\Users\bb\AppData\Local\Programs\draw.io\draw.io.exe`
4. **Poppler (`pdftoppm`)**: tersedia langsung di `PATH` untuk merender halaman PDF ke PNG saat inspeksi visual.

---

## 3. Langkah-Langkah Regenerasi Artefak

### 3.1 Verifikasi Ulang Pustaka Ilmiah & Pengunduhan PDF OA (`referensi/`)

Menjalankan ulang penjaringan mentah API terbuka (opsional apabila sudah ada di `mentah/`) dan verifikasi seluruh DOI/URL serta ekspor `.json`, `.bib`, `.ris`, `.csv`:

```powershell
Push-Location docs\tugas-akhir\referensi
# Opsional: jaring ulang kandidat mentah dari Crossref, OpenAlex, dan DOAJ API
python cari_pustaka.py; if ($LASTEXITCODE -ne 0) { Pop-Location; exit $LASTEXITCODE }

# Wajib untuk memvalidasi seluruh 46 referensi, mengunduh PDF OA legal, dan membangun indeks
python verifikasi_pustaka.py; $rc = $LASTEXITCODE
Pop-Location
if ($rc -ne 0) { exit $rc }
```

Keluaran yang diperbarui: `terverifikasi.json`, `index.csv`, `referensi.bib`, `referensi.ris`, `pdf/*.pdf`, dan `metadata-only/*.json` (target: **46 terverifikasi, 0 gagal**).

---

### 3.2 Ekspor Ulang Diagram `.drawio` ke `.png` (`proposal/gambar/`)

Mengekspor keempat diagram `.drawio` pada skala `2x` dan batas tepi `6 px` menggunakan draw.io CLI:

```powershell
$drawio = "C:\Users\bb\AppData\Local\Programs\draw.io\draw.io.exe"
$gambarDir = "docs\tugas-akhir\proposal\gambar"
$diagrams = @(
    "alur-sebelum-sesudah",
    "alur-gc-approval",
    "arsitektur-lims",
    "kerangka-pemikiran"
)
foreach ($d in $diagrams) {
    $src = Join-Path $gambarDir "$d.drawio"
    $dst = Join-Path $gambarDir "$d.png"
    & $drawio -x -f png -s 2 -b 6 -o $dst $src
    if ($LASTEXITCODE -ne 0) { Write-Error "Gagal ekspor $d"; exit $LASTEXITCODE }
}
```

---

### 3.3 Kompilasi Proposal TA, Uji Kepatuhan, & Ekspor PDF/PNG (`proposal/`)

Jangan menyunting `Proposal_TA_Belva_202312066.docx` secara langsung; seluruh suntingan dilakukan di `proposal/naskah/*.md` lalu dibangun ulang dengan skrip berikut:

```powershell
Push-Location docs\tugas-akhir\proposal

# 1. Bangun DOCX dari naskah/*.md dan referensi/terverifikasi.json
python build_proposal.py; if ($LASTEXITCODE -ne 0) { Pop-Location; exit $LASTEXITCODE }

# 2. Jalankan pemeriksaan kepatuhan Panduan TA STITEK & anonimisasi (20/20 PASS)
python cek_kepatuhan_proposal.py; if ($LASTEXITCODE -ne 0) { Pop-Location; exit $LASTEXITCODE }

# 3. Konversi DOCX -> PDF via LibreOffice headless
$soffice = "C:\Program Files\LibreOffice\program\soffice.exe"
& $soffice --headless --convert-to pdf --outdir . Proposal_TA_Belva_202312066.docx
if ($LASTEXITCODE -ne 0) { Pop-Location; exit $LASTEXITCODE }

# 4. (Opsional) Render PDF ke PNG sementara di %TEMP% untuk inspeksi visual halaman
$tmpImg = Join-Path $env:TEMP "lims_proposal_png"
New-Item -ItemType Directory -Force -Path $tmpImg | Out-Null
pdftoppm -png -r 60 Proposal_TA_Belva_202312066.pdf (Join-Path $tmpImg "hal")

Pop-Location
```

Untuk memeriksa berkas `.docx` lain (misalnya pengujian negatif atau salinan sementara) tanpa menimpa `CEK_KEPATUHAN_PROPOSAL.md`:

```powershell
python docs\tugas-akhir\proposal\cek_kepatuhan_proposal.py --diam <path_berkas.docx>
```

---

### 3.4 Kompilasi *Pitch Deck* 14 *Slide* & Ekspor PDF/PNG (`pitch-deck/`)

Skrip `build_deck.py` membaca templat asli di root repositori (`Beige Orange and Black Modern Enterprise Business Pitch Deck Presentation.pptx`), menduplikasi *slide* secara aman, menyinkronkan *speaker notes* dari `naskah-pitch-20-menit.md`, dan menghasilkan `Pitch_Deck_LIMS_Belva.pptx`:

```powershell
Push-Location docs\tugas-akhir\pitch-deck

# 1. Bangun PPTX 14 slide
python build_deck.py; if ($LASTEXITCODE -ne 0) { Pop-Location; exit $LASTEXITCODE }

# 2. Konversi PPTX -> PDF via LibreOffice headless
$soffice = "C:\Program Files\LibreOffice\program\soffice.exe"
& $soffice --headless --convert-to pdf --outdir . Pitch_Deck_LIMS_Belva.pptx
if ($LASTEXITCODE -ne 0) { Pop-Location; exit $LASTEXITCODE }

# 3. (Opsional) Render 14 slide PDF ke PNG sementara di %TEMP% untuk inspeksi visual
$tmpSlide = Join-Path $env:TEMP "lims_deck_png"
New-Item -ItemType Directory -Force -Path $tmpSlide | Out-Null
pdftoppm -png -r 100 Pitch_Deck_LIMS_Belva.pdf (Join-Path $tmpSlide "slide")

Pop-Location
```

---

### 3.5 Pemeriksaan Integritas Git & Daftar Hitam Anonimisasi

Pastikan tidak ada berkas kode aplikasi (`src/`, `sql/`, `pom.xml`) yang berubah dan tidak ada artefak hasil di `docs/tugas-akhir/` yang terabaikan oleh `.gitignore`:

```powershell
# Periksa perubahan di luar docs/tugas-akhir/
git diff --name-only -- src sql pom.xml docs/laporan

# Periksa berkas terabaikan di docs/tugas-akhir/
git status --ignored docs/tugas-akhir

# Periksa ukuran berkas > 95 MB
Get-ChildItem -Recurse -File docs\tugas-akhir | Where-Object { $_.Length -gt 95MB }
```
