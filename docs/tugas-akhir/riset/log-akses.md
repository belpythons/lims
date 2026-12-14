# Log Uji Akses, Sinkronisasi Cabang, dan Setup Lingkungan (Tahap 0 / R1)

**Tanggal & Waktu Uji**: 2026-12-14 04:04:40 +08:00 (WITA) / 2026-12-13T20:04:40Z (UTC)  
**Direktori Kerja**: `<repo-root>`  
**Sistem Operasi**: Windows (`PowerShell 5.1`)

---

## 1. Sinkronisasi Git & Pemeriksaan Berkas Acuan

### 1.1 Status Awal & Sinkronisasi Cabang (`claude/amazing-goodall-adjcg3`)

- Branch awal sebelum sinkronisasi: `fix/revisi-qms-20260926` (`01468ec Refactor: decouple company branding into standalone LIMS`)
- Remote `origin`: `https://github.com/belpythons/lims.git`

**Output verbatim `git fetch origin claude/amazing-goodall-adjcg3`:**

```text
From https://github.com/belpythons/lims
 * branch            claude/amazing-goodall-adjcg3 -> FETCH_HEAD
 * [new branch]      claude/amazing-goodall-adjcg3 -> origin/claude/amazing-goodall-adjcg3
FETCH_EXIT=0
```

**Output verbatim `git checkout claude/amazing-goodall-adjcg3`:**

```text
branch 'claude/amazing-goodall-adjcg3' set up to track 'origin/claude/amazing-goodall-adjcg3'.
Switched to a new branch 'claude/amazing-goodall-adjcg3'
CHECKOUT_EXIT=0
```

**Output verbatim `git pull origin claude/amazing-goodall-adjcg3`:**

```text
From https://github.com/belpythons/lims
 * branch            claude/amazing-goodall-adjcg3 -> FETCH_HEAD
Already up to date.
PULL_EXIT=0
```

**Branch aktif & commit terbaru setelah sinkronisasi (`git branch --show-current` dan `git log -1 --oneline`):**

```text
claude/amazing-goodall-adjcg3
2f1f1d9 docs: mega prompt TA mengikuti pipeline laporan KP (acuan-kp)
```

Status sinkronisasi: **BERHASIL TANPA BLOKIR AUTENTIKASI**.

### 1.2 Keberadaan `PROMPT-EKSEKUSI.md`, `acuan-kp/`, dan `laporan.zip`

- `docs/tugas-akhir/PROMPT-EKSEKUSI.md`: **Ada** (`31.426` byte).
- `docs/tugas-akhir/acuan-kp/`: **Ada**, berisi:
  - Skrip pipeline KP: `build_laporan.py`, `cek_kepatuhan.py`, `ekstrak_naskah.py`, `gambar_laporan.py`
  - Dokumentasi kerangka & kepatuhan: `KERANGKA_LAPORAN.md`, `CEK_KEPATUHAN_PANDUAN.md`
  - Naskah markdown: `naskah/awal.md`, `bab1.md`–`bab5.md`, `lampiran.md`, `_tabel_inventaris.md`
  - Direktori referensi: `referensi/cari_pustaka.py`, `verifikasi_pustaka.py`, `CATATAN_SETUP_PUSTAKA.md`, `RINGKASAN_RELEVANSI.md`, `terverifikasi.json`, `referensi.bib`, `referensi.ris`, `referensi_web.json`, serta berkas JSON mentah di `referensi/mentah/` (Crossref, OpenAlex, DOAJ untuk 16 topik KP).
- `laporan.zip` (di root repo, diperiksa secara *read-only* via Python `zipfile`): **Ada**, memuat **196 entri** di bawah folder `laporan/`:
  - `laporan/hasil/`: salinan/versi hasil KP beserta folder `gambar/` (berisi screenshot aplikasi KP, foto kegiatan KP, logbook, logo STITEK `logo-stitek.png` & `logo-stitek-watermark.png`, serta file diagram `.drawio` dan `.png`), folder `naskah/`, folder `referensi/` (termasuk `reference_laporan.docx`), dan file kunci sementara `~$PORAN_KP_BELVA_202312066.docx`.
  - `laporan/Panduan KP Untuk Mahasiswa - Jalur Magang 2021.pdf` (`1.326.270` byte) dan `laporan/logbook.pdf` (`7.986.619` byte).
  - `laporan/SES.drawio`, `laporan/SES-LENGKAP.drawio`, contoh laporan KP lain (`KP BPS_Zulfa.docx`, `Laporan KP_Nurita Wahyuni.docx`, `Laporan PKL.docx`), serta aset foto/Excel mentah di `laporan/kegiatan/`.
  - Catatan: `laporan.zip` berstatus *untracked* di Git; tidak diekstrak atau dimodifikasi pada tahap ini.

---

## 2. Pemeriksaan Python, Paket, dan Perkakas Rendering

### 2.1 Python & Instalasi Paket Wajib

- Versi Python: **`Python 3.13.0`**
- Lokasi `pip`: `pip 26.2.1` (`D:\laragon\bin\python\python-3.13\Lib\site-packages\pip`)
- Hasil `python -m pip install python-docx python-pptx requests matplotlib pillow` (`PIP_EXIT=0`): seluruh 5 paket sudah terpasang (*Requirement already satisfied*):
  - `python-docx` (`docx`): **`1.2.0`**
  - `python-pptx` (`pptx`): **`1.0.2`**
  - `requests`: **`2.34.2`**
  - `matplotlib`: **`3.11.1`**
  - `pillow` (`PIL`): **`12.3.0`**

### 2.2 Paket Python Pendukung

| Paket | Modul Import | Status | Versi |
|---|---|---|---|
| `openpyxl` | `openpyxl` | Terpasang | `3.1.5` |
| `pypdf` | `pypdf` | Terpasang | `7.2.0` |
| `pymupdf` | `fitz` | Tidak terpasang | — |
| `pdfplumber` | `pdfplumber` | Tidak terpasang | — |
| `comtypes` | `comtypes` | Tidak terpasang | — |
| `pywin32` | `win32com` | Terpasang | `312` |
| `lxml` | `lxml` | Terpasang | `6.1.1` |
| `seaborn` | `seaborn` | Terpasang | `0.13.2` |
| `graphviz` | `graphviz` | Tidak terpasang | — |

### 2.3 Perkakas CLI & Otomasi Dokumen/Diagram

| Perkakas | Status di `PATH` | Lokasi Aktual | Versi / Catatan |
|---|---|---|---|
| LibreOffice (`soffice`) | Tidak di `PATH` | `C:\Program Files\LibreOffice\program\soffice.exe` (dan `soffice.com`) | **`LibreOffice 26.8.3.1`** (`861effc5289d539f15c4c18d1ba8579ffd78728b`) |
| draw.io CLI (`draw.io`) | Tidak di `PATH` | `C:\Users\bb\AppData\Local\Programs\draw.io\draw.io.exe` | **FileVersion `32.6.10.0`** |
| Graphviz (`dot`) | Tidak di `PATH` | Tidak ditemukan di lokasi standar (`C:\Program Files\Graphviz\bin\dot.exe` tidak ada) | Tidak terpasang |
| Poppler (`pdftoppm`) | Di `PATH` | `C:\Users\bb\AppData\Local\Programs\MiKTeX\miktex\bin\x64\pdftoppm.exe` | **`pdftoppm version 24.04.0`** |
| Microsoft Word COM (`Word.Application`) | — | PowerShell COM Automation | **Tersedia (versi `16.0`)** |
| Microsoft PowerPoint COM (`PowerPoint.Application`) | — | PowerShell COM Automation | **Tersedia (versi `16.0`)** |

**Ringkasan kesiapan rendering**:
- Konversi `.docx`/`.pptx` → `.pdf`: **LibreOffice 26.8.3.1** tersedia (panggil dengan path penuh) dan **Word/PowerPoint COM 16.0** juga tersedia sebagai alternatif/verifikasi field & layout.
- Ekspor `.drawio` → `.png`: **draw.io desktop CLI (`32.6.10.0`)** tersedia di `%LOCALAPPDATA%\Programs\draw.io\draw.io.exe`.
- Konversi `.pdf` → `.png` untuk inspeksi visual halaman: **`pdftoppm 24.04.0`** tersedia langsung di `PATH`.

---

## 3. Uji Koneksi HTTPS API & Situs (Timeout 15 Detik)

Parameter uji: `requests.get(url, headers={'User-Agent': 'LIMS-Research-Checker/1.0 (mailto:research@stitek.ac.id; Academic TA Research)'}, timeout=15, allow_redirects=True)`.

| No | Domain / Endpoint | URL Uji | HTTP Status | Waktu (s) | Server / CDN | Catatan Error / Cloudflare / Rate-Limit |
|---|---|---|---|---:|---|---|
| 1 | Crossref API | `https://api.crossref.org/works?rows=1` | `200` | `2.02` | `Jetty(9.4.40.v20210413)` | JSON valid (`total-results: 189815294`). Lancar tanpa hambatan. |
| 2 | OpenAlex API | `https://api.openalex.org/works?per-page=1` | `200` | `1.62` | `cloudflare` (`cf-ray: a69794097964a8fd-SIN`) | JSON valid; `x-ratelimit-remaining: 999`; ada `notice` kuota harian gratis `$0.10` tanpa API key (disarankan pakai API key gratis atau `mailto` polite pool). |
| 3a | DOAJ (Web HTML) | `https://doaj.org` | `403` | `0.60` | `cloudflare` (`cf-ray: a69794131ae01184-SIN`) | Terblokir tantangan JS Cloudflare (`Just a moment...`). |
| 3b | DOAJ (REST API) | `https://doaj.org/api/search/articles/LIMS?pageSize=1` | `200` | `0.86` | `cloudflare` (`cf-ray: a6979416980a49f3-SIN`) | **Berfungsi penuh** (`application/json`, `total: 270`). Gunakan endpoint API untuk pencarian DOAJ. |
| 4 | Semantic Scholar API | `https://api.semanticscholar.org/graph/v1/paper/search?query=LIMS&limit=1` | `429` | `1.16` | — | *Rate limit* (`Too Many Requests`) untuk IP bersama tanpa API key. Perlu jeda/backoff atau API key resmi, atau fallback ke OpenAlex/Crossref. |
| 5 | Unpaywall API | `https://api.unpaywall.org/v2/10.1038/nphys1170?email=research@stitek.ac.id` | `200` | `1.30` | `Heroku` | JSON valid (`application/json`). Lancar. |
| 6 | DOI Resolver | `https://doi.org/10.1038/nphys1170` | `200` | `3.90` | `Oscar Platform 0.2581.0` | Redirect ke `https://www.nature.com/articles/nphys1170` berhasil. |
| 7 | G2 | `https://www.g2.com/` | `403` | `0.79` | `cloudflare` (`cf-ray: a69794450f55a3a6-SIN`) | Terblokir proteksi bot Cloudflare. Tidak dapat diakses langsung via `requests`. |
| 8 | Capterra | `https://www.capterra.com/` | `403` | `0.79` | `cloudflare` (`cf-ray: a6979449fc6f900c-SIN`) | Terblokir tantangan keamanan Cloudflare. Tidak dapat diakses langsung via `requests`. |
| 9a | Reddit (Web HTML) | `https://www.reddit.com/` | `200` | `0.60` | `snooserv` | HTML merespons `200`, header `x-ratelimit-remaining: 0`. |
| 9b | Reddit (Subreddit JSON) | `https://www.reddit.com/r/labrats/search.json?q=LIMS&restrict_sr=1&limit=5` | `403` | `0.99` | `snooserv` | Endpoint `.json` mengembalikan `403` (`text/html`) untuk skrip `requests` tanpa OAuth/kredensial API Reddit (`x-ratelimit-remaining: 0`). |

### Ringkasan Implikasi Teknis untuk Tahap Berikutnya

1. **Pencarian Literatur (Fase 2)**: **Crossref**, **OpenAlex**, **DOAJ API**, **Unpaywall**, dan **DOI Resolver (`doi.org`)** seluruhnya dapat diakses langsung (`200 OK`). **Semantic Scholar** terkena `429 Too Many Requests` pada IP tanpa kunci (perlu *retry/backoff* dengan jeda atau API key, sedangkan pencarian inti tetap bisa mengandalkan OpenAlex + Crossref + DOAJ API).
2. **Suara Pengguna (Fase 3)**: **G2**, **Capterra**, dan **Reddit `.json` API** memblokir permintaan otomatis via `requests` (`403`). Sesuai aturan `PROMPT-EKSEKUSI.md` bagian 0 butir 2, pemblokiran dicatat di dokumen ini; pengumpulan kutipan verbatim pada Fase 3 perlu menggunakan jalur yang dapat diakses secara sah (mis. penelusuran web/halaman yang terbuka atau *cached/search* yang dapat diverifikasi URL-nya, survei/laporan industri terbuka, artikel jurnal yang melaporkan hambatan LIMS, serta data internal lokasi penelitian yang telah dianonimkan).
