# Direktori Referensi Tugas Akhir — LIMS Modular

Direktori ini memuat seluruh pustaka ilmiah, standar, pedoman regulatori, skrip pengumpulan dan verifikasi otomatis, berkas sitasi terstandar, serta salinan PDF *open-access* legal untuk Proposal Tugas Akhir **Pengembangan LIMS Modular**.

---

## 1. Metodologi Pengumpulan & Verifikasi

1. **Penjaringan Kandidat (`cari_pustaka.py`)**: Menembak 20 topik pencarian terbitan **2016–2026** ke tiga API publik terbuka (**Crossref**, **OpenAlex**, dan **DOAJ REST API**) menggunakan *polite pool* `research@stitek.ac.id`. Seluruh hasil mentah tersimpan di `mentah/<topik>.<sumber>.json` untuk keperluan audit.
2. **Verifikasi Jurnal Sinta**: Status akreditasi jurnal nasional Indonesia (`Sinta 2` hingga `Sinta 5`) diverifikasi melalui indeks Sinta Kemendikbudristek/Kemdiktisaintek dan laman resmi masing-masing jurnal (BSN, UMN, UIN Sunan Kalijaga, Unika Soegijapranata, UBB, ITN Malang, Unila, ISTN, dll.).
3. **Verifikasi Metadata & Resolusi (`verifikasi_pustaka.py`)**:
   - Setiap entri ber-DOI (43 entri) diresolusi ulang ke `https://doi.org/<doi>` (`Accept: application/vnd.citationstyles.csl+json`).
   - Standar dan pedoman resmi non-DOI (3 entri: SNI ISO/IEC 17025:2017 portal BSN, FDA Data Integrity 2018, MHRA GxP Data Integrity 2018) diverifikasi langsung dengan uji HTTP `200 OK` ke URL resmi penerbit.
   - Kunci sitasi `<penulis1><tahun>` dibentuk dalam ASCII huruf kecil dengan deduplikasi otomatis `[a-z]`.
4. **Pengunduhan PDF *Open-Access* Legal vs `metadata-only/`**:
   - Tautan PDF *open-access* legal diambil melalui **Unpaywall**, **OpenAlex `best_oa_location`**, **DOAJ**, dan URL PDF resmi lembaga standar (NIST, FDA, MHRA). **Tidak ada penggunaan Sci-Hub, LibGen, atau situs bajakan.**
   - Setiap PDF yang diunduh divalidasi memiliki *header* `%PDF-`, ukuran `> 1.000 byte`, serta batas `≤ 95 MB` (agar aman di-commit ke Git).
   - Untuk artikel berbayar/tertutup atau PDF penerbit yang memblokir unduhan otomatis (misalnya tantangan Cloudflare `403` atau halaman HTML pada OJS/ScienceDirect/Sage/PMC), metadata lengkap API + teks abstrak *verbatim* resmi + alasan non-OA disimpan ke `metadata-only/<kunci>.json`. Dalam penulisan akademik, klaim untuk entri `metadata-only/` dibatasi ketat pada informasi yang eksplisit terverifikasi di abstrak/metadata resmi tersebut.

---

## 2. Statistik Akhir (Terverifikasi `verifikasi_pustaka.py`)

| Metrik | Nilai | Target / Syarat | Status |
|---|---:|---|---|
| **Total referensi terverifikasi** | **46** | 35–50 referensi | Memenuhi |
| **Kegagalan resolusi DOI/URL** | **0** | 0 gagal | Memenuhi |
| **Artikel jurnal / prosiding** | **42 / 46 (91,3%)** | ≥ 60% | Memenuhi |
| **Jurnal nasional terindeks Sinta** | **13** (`Sinta 2`–`Sinta 5`) | ≥ 8 | Memenuhi |
| **Standar & pedoman resmi** | **4** (`standar` & `laporan`) | Ada | Memenuhi |
| **Rentang tahun terbit** | **2017–2026** | 2016–2026 | Memenuhi |
| **PDF *open-access* legal di `pdf/`** | **27 berkas** | Valid `%PDF-`, > 0 B, ≤ 95 MB | Memenuhi |
| **Entri `metadata-only/*.json`** | **19 berkas** | Lengkap dengan abstrak *verbatim* | Memenuhi |
| **Berkas dikecualikan (> 95 MB)** | **0 berkas** | Dicatat jika ada | Aman (maks. 6,15 MB) |
| **Paritas kunci `terverifikasi.json` ↔ `RINGKASAN_RELEVANSI.md`** | **46 / 46 (100%)** | 100% | Memenuhi |

---

## 3. Catatan Berkas Non-OA / Gagal Unduh PDF Otomatis (19 Entri `metadata-only/`)

Seluruh 19 entri berikut tetap terverifikasi 100% metadata-nya (DOI/URL `200 OK`) dan dilengkapi abstrak *verbatim* atau cakupan resmi di `metadata-only/<kunci>.json`, tetapi PDF lengkapnya tidak tersimpan di `pdf/` karena salah satu alasan sah berikut:

1. **Akses Berbayar / *Closed Access* (4 entri)**: `bsn2018` (standar SNI berhak cipta BSN), `lewis2018` (Taylor & Francis), `li2024` (IEEE Xplore prosiding), dan `koga2024` / `johnsen2017` / `neubert2017` (terindeks berbayar/blokir akses).
2. **Proteksi Bot / Cloudflare `403` / Redirect HTML pada Situs Penerbit OA (15 entri)**: `heinle2017` (OUP GigaScience `403`), `bendou2017` (Liebert `403`), `prabhuvenkatesh2024` & `guru2025` (Cureus/PMC HTML redirect), `upendra2025` (timeout koneksi), `grand2019` (OUP Database `403`), `kaushik2018` (DovePress `404` pada URL lama Unpaywall), `white2021` (BMJ `403`), `yuen2025` (Sage `403`), `asmar2021` (OJS UBB `415` HTML), `valerian2025` (OJS ITN Malang tanpa `url_for_pdf` langsung), `syahrohim2026` (OJS Unila `403`), `soi2020` (SSL/timeout OJS ISTN), serta `johnsen2017` (ScienceDirect `403`) & `neubert2017` (Sage `403`) & `koga2024` (Elsevier).

---

## 4. Peta Berkas di Direktori Ini

- `CATATAN_SETUP_PUSTAKA.md` — Dokumentasi jalur API pengganti Publish or Perish.
- `cari_pustaka.py` — Skrip penjaringan kandidat ke `mentah/*.json`.
- `verifikasi_pustaka.py` — Skrip verifikasi DOI/URL, pengunduhan PDF OA legal, dan pembangkitan artefak.
- `terverifikasi.json` — Basis data pustaka terverifikasi (46 entri, dilengkapi string IEEE tanpa `[n]`).
- `referensi.bib` & `referensi.ris` — Berkas ekspor BibTeX dan RIS sinkron 1:1.
- `index.csv` — Indeks tabular 13 kolom (`no,kunci,judul,penulis,tahun,venue,jenis,DOI,URL,OA?,file,sinta/scopus,dipakai_di`).
- `RINGKASAN_RELEVANSI.md` — Pemetaan 46 kunci sitasi terhadap klaim di proposal.
- `pdf/` — 27 PDF *open-access* legal (`<tahun>_<penulis1>_<kata-kunci>.pdf`).
- `metadata-only/` — 19 JSON metadata + abstrak *verbatim* resmi.
- `mentah/` — JSON mentah hasil pencarian 20 topik dari Crossref, OpenAlex, dan DOAJ.
