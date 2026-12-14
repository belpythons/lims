# Catatan Setup Sumber Pustaka — Tugas Akhir LIMS Modular

Dokumen ini menjelaskan jalur pengumpulan, verifikasi, pengunduhan PDF *open-access* (OA) legal, dan pembangkitan berkas sitasi untuk Proposal Tugas Akhir LIMS (*Laboratory Information Management System*) Modular. Penulisan disusun agar seluruh proses dapat diaudit dan diulang kembali secara deterministik.

---

## 1. Hasil Pengecekan: Pengganti MCP Publish or Perish

Pada lingkungan kerja penelitian ini tidak terdapat MCP server resmi untuk **Publish or Perish (PoP)** karena PoP adalah aplikasi desktop tertutup yang tidak menyediakan antarmuka API publik. Sebagai pengganti yang setara dan dapat diaudit ulang, pengumpulan kandidat dilakukan langsung ke API terbuka yang juga menjadi sumber data PoP:

| Sumber | Endpoint | Kunci API | Keterangan |
|---|---|---|---|
| **Crossref** | `https://api.crossref.org/works` | Tidak perlu (`mailto` *polite pool*) | Katalog DOI lintas penerbit global dan abstrak resmi penerbit. |
| **OpenAlex** | `https://api.openalex.org/works` | Tidak perlu (`mailto` *polite pool*) | Indeks karya ilmiah global, sitasi, filter jurnal Indonesia (`country_code:ID`), serta `best_oa_location` & `abstract_inverted_index`. |
| **DOAJ REST API** | `https://doaj.org/api/search/articles` | Tidak perlu | Jurnal *open-access* terindeks (termasuk jurnal nasional terakreditasi Sinta); memakai endpoint REST API karena halaman web HTML DOAJ dilindungi Cloudflare (`403`). |
| **Unpaywall** | `https://api.unpaywall.org/v2/<doi>` | Email akademik (`research@stitek.ac.id`) | Penemuan tautan PDF *open-access* legal (`url_for_pdf` / `oa_locations`). |
| **DOI Resolver** | `https://doi.org/<doi>` | Tidak perlu | Resolusi metadata resmi CSL-JSON (`Accept: application/vnd.citationstyles.csl+json`). |

Google Scholar tidak di-*scrape* langsung karena melanggar ketentuan layanan dan tidak memiliki API publik. **Semantic Scholar Graph API** mengalami pembatasan laju (*rate-limit* HTTP `429`) tanpa kunci API sebagaimana tercatat pada `riset/log-akses.md`, sehingga penjaringan inti mengandalkan Crossref, OpenAlex, dan DOAJ API, serta verifikasi jurnal Sinta melalui portal Sinta dan laman resmi jurnal. **Penggunaan Sci-Hub, LibGen, atau repositori ilegal lainnya dilarang keras.**

---

## 2. Dua Skrip Otomasi (`cari_pustaka.py` & `verifikasi_pustaka.py`)

### 2.1 `cari_pustaka.py` — Penjaringan Kandidat

```powershell
python cari_pustaka.py                 # menjaring seluruh 17 topik LIMS
python cari_pustaka.py lims-review     # menjaring satu topik tertentu
```

Skrip menjaring kandidat publikasi tahun **2016–2026** across topik LIMS umum, LIMS *open-source*/awan, ISO/IEC 17025:2017, *data integrity* (ALCOA+, 21 CFR Part 11), integrasi instrumen dan kromatografi gas (GC), kesalahan transkripsi dan *turnaround time* (TAT), inventori laboratorium (FEFO, barcode, RFID), alur persetujuan dan RBAC/LDAP, *Laboratory 4.0* & AI asisten, metodologi Prototyping/SUS/*Black-box testing*, serta kueri jurnal nasional Indonesia terindeks Sinta. Seluruh hasil mentah disimpan ke `mentah/<topik>.<sumber>.json`.

### 2.2 `verifikasi_pustaka.py` — Verifikasi Metadata, PDF OA, & Ekspor Sitasi

```powershell
python verifikasi_pustaka.py
```

Alur kerja skrip:
1. **Resolusi DOI Resmi**: Setiap DOI pada `TERPILIH` diresolusi ke `https://doi.org/<doi>` (`Accept: application/vnd.citationstyles.csl+json`). Metadata tidak diketik tangan dari ingatan.
2. **Verifikasi Non-DOI Resmi**: Untuk standar dan pedoman lembaga resmi tanpa DOI (misalnya pedoman FDA, MHRA, dan portal SNI BSN), skrip melakukan uji HTTP `200 OK` langsung ke URL resmi penerbit.
3. **Deduplikasi Kunci Sitasi**: Membentuk kunci ASCII `<penulis1><tahun>` secara otomatis dan menambahkan sufiks `[a-z]` bila terjadi tabrakan kunci.
4. **Pengunduhan PDF OA Legal & Penyimpanan `metadata-only/`**:
   - Mencari tautan PDF legal dari Unpaywall (`best_oa_location` & `oa_locations`), OpenAlex `best_oa_location`, DOAJ, serta URL PDF resmi lembaga standar.
   - Memvalidasi setiap PDF hasil unduhan memiliki *header* `%PDF-`, ukuran `> 1.000 byte`, dan ukuran `≤ 95 MB` sebelum disimpan ke `pdf/<tahun>_<penulis1>_<kata-kunci>.pdf`.
   - Untuk artikel berbayar/tertutup atau PDF penerbit yang memblokir unduhan otomatis, skrip menyimpan metadata API lengkap beserta teks abstrak *verbatim* (dari OpenAlex/Crossref/DOAJ) dan alasan non-OA ke `metadata-only/<kunci>.json` agar penulisan akademik tetap patuh pada larangan fabrikasi di luar abstrak.
5. **Keluaran Terpadu**:
   - `terverifikasi.json` (berisi kunci, metadata lengkap, status `oa`, jalur `pdf_file`, string IEEE tanpa nomor `[n]`, `metode_verifikasi`, dan `akses_terakhir`)
   - `referensi.bib` (BibTeX sinkron 1:1)
   - `referensi.ris` (RIS sinkron 1:1)
   - `index.csv` (13 kolom sesuai kontrak: `no,kunci,judul,penulis,tahun,venue,jenis,DOI,URL,OA?,file,sinta/scopus,dipakai_di`)

---

## 3. Penomoran IEEE pada Proposal

Panduan Tugas Akhir STITEK Bontang mewajibkan daftar pustaka gaya **IEEE** dengan penomoran `[1]`, `[2]`, … berdasarkan **urutan kemunculan pertama** di dalam naskah. Oleh karena itu:
- `terverifikasi.json` menyimpan string `ieee` **tanpa prefix `[n]`** dan menandai judul jurnal/prosiding dengan `*...*`.
- Naskah di `proposal/naskah/*.md` mengutip memakai kunci sitasi `[@kunci]`.
- Skrip pembangun dokumen (`proposal/build_proposal.py`) menetapkan nomor urut `[n]` otomatis dan mengonversi `*...*` menjadi huruf miring (*italic*) pada Word.

---

## 4. Cara Mengulang dari Nol

```powershell
cd docs\tugas-akhir\referensi
python cari_pustaka.py
python verifikasi_pustaka.py
```

Ketergantungan Python: `requests` (terpasang di lingkungan Python 3.13.0). Tidak diperlukan kunci API berbayar.
