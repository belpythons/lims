# Catatan setup sumber pustaka (pengganti MCP Publish or Perish)

Dokumen ini menjawab Langkah 1: apakah ada MCP server untuk Publish or Perish (PoP),
dan jalur apa yang akhirnya dipakai. Ditulis agar langkahnya bisa diulang orang lain.

## 1. Hasil pengecekan: MCP resmi PoP tidak ada

Yang diperiksa:

1. **Konfigurasi MCP yang sudah terpasang di mesin ini** — tidak ada `.mcp.json` di repo, dan daftar
   MCP server yang aktif pada sesi ini (Canva, Claude Docs, Figma, Google Drive, draw.io,
   Claude in Chrome) tidak memuat satu pun server untuk Publish or Perish.
2. **Pencarian web** terhadap "Publish or Perish MCP server" — tidak ditemukan MCP resmi maupun pihak
   ketiga yang membungkus PoP.

Alasan teknisnya jelas: **Publish or Perish adalah aplikasi desktop tertutup** (Harzing, gratis tetapi
bukan sumber terbuka) yang **tidak menyediakan API** maupun antarmuka baris perintah untuk dipanggil
program lain. PoP sendiri bekerja sebagai klien yang menembak sumber data publik.

## 2. Jalur yang dipakai: akses langsung ke sumber yang sama dipakai PoP

Ini opsi (b) pada Langkah 1 — mengakses sumber data yang sama dipakai PoP, tanpa perantara.

| Sumber | Endpoint | Kunci API | Alasan dipilih |
|---|---|---|---|
| **Crossref** | `https://api.crossref.org/works` | tidak perlu | Katalog DOI terbesar; sumber metadata resmi penerbit. |
| **OpenAlex** | `https://api.openalex.org/works` | tidak perlu | Pengganti Microsoft Academic Graph; menyediakan jumlah sitasi dan status open access. |
| **DOAJ** | `https://doaj.org/api/search/articles` | tidak perlu | Khusus jurnal open access terindeks — menjaring jurnal nasional yang relevan. |

Google Scholar sengaja **tidak** ditembak langsung: tidak punya API publik dan scraping melanggar
ketentuan layanannya. Cakupan yang hilang sebagian besar tertutup oleh ketiga sumber di atas.

**Mengapa tidak memasang MCP pihak ketiga?** Ada beberapa MCP keyless di GitHub yang membungkus
OpenAlex/Crossref/Semantic Scholar (mis. `keyless-research-mcp`, `Academix`). Semuanya hanya
meneruskan API publik yang sama. Memasang paket pihak ketiga dari GitHub menambah dependensi dan
permukaan risiko rantai pasok tanpa menambah data baru, jadi dilewati. Kalau nanti dibutuhkan,
pemasangannya tinggal menambahkan server itu ke konfigurasi MCP — hasil pustakanya akan sama.

## 3. Dua skrip yang dipakai

Keduanya hanya memakai pustaka standar Python (`urllib`, `json`) — tidak perlu `pip install`.

### `cari_pustaka.py` — penjaringan

```bash
python cari_pustaka.py              # semua topik
python cari_pustaka.py indexing     # satu topik
```

Menembak 11 topik ke tiga sumber sekaligus, menyaring terbitan < 2016, dan menyimpan hasil mentah ke
`mentah/<topik>.<sumber>.json` supaya penjaringan bisa diaudit ulang. Topik mencakup performa web,
usability enterprise, desain/normalisasi skema, indexing Oracle, business logic di stored procedure,
design pattern, clean code, digitalisasi pencatatan manual, kontrol akses fasilitas industri,
metodologi prototyping, dan sistem izin barang masuk.

### `verifikasi_pustaka.py` — verifikasi dan pembuatan berkas sitasi

```bash
python verifikasi_pustaka.py
```

Untuk tiap DOI terpilih, skrip meresolusi `https://doi.org/<doi>` dengan
`Accept: application/vnd.citationstyles.csl+json` dan mengambil metadata resmi.
**Metadata tidak diketik tangan sama sekali.** DOI yang gagal diresolusi akan dilaporkan GAGAL dan
tidak masuk berkas keluaran.

Keluaran:

| Berkas | Isi |
|---|---|
| `referensi.bib` | BibTeX |
| `referensi.ris` | RIS (bisa diimpor ke Mendeley/Zotero/EndNote) |
| `terverifikasi.json` | Data terstruktur + entri siap-pakai gaya IEEE |

**Hasil terakhir: 24 referensi terverifikasi, 0 gagal.**

## 4. Penomoran IEEE

Panduan kampus mewajibkan gaya IEEE dengan nomor `[n]` menurut **urutan kemunculan pertama** di naskah.
Karena itu `terverifikasi.json` menyimpan entri IEEE **tanpa nomor**; naskah memakai kunci sitasi
(mis. `aniche2017`) dan `build_laporan.py` yang menetapkan nomornya saat membangun dokumen.
Cara ini menghindari kesalahan penomoran seperti yang ada di contoh laporan pembanding.

## 5. Cara mengulang dari nol

```bash
cd docs/pelaporan/lap-PKL/hasil/referensi
python cari_pustaka.py              # jaring kandidat, baca keluarannya
# sunting dict TERPILIH di verifikasi_pustaka.py bila mau menambah/mengurangi
python verifikasi_pustaka.py        # verifikasi + hasilkan .bib/.ris/.json
```

Butuh koneksi internet. Tidak butuh kunci API, Oracle client, atau pemasangan paket apa pun.

## 6. Kalau tetap ingin memakai Publish or Perish

PoP bisa dijalankan manual lalu hasilnya diekspor (CSV/RIS/BibTeX) ke folder ini; berkas RIS/BibTeX
hasil ekspor dapat digabungkan dengan `referensi.ris`. Yang perlu diingat: entri dari PoP yang
bersumber dari Google Scholar sering tidak memuat DOI, sehingga **tidak bisa diverifikasi otomatis**
oleh `verifikasi_pustaka.py` dan harus dicek satu per satu secara manual sebelum dipakai.
