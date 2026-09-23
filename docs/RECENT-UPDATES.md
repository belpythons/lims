# Pembaruan Terkini — B-LIMS

Ringkasan perubahan terakhir beserta alasannya. Dokumen ini menjawab satu
pertanyaan: *apa yang berubah, dan mengapa*. Untuk konteks pemeliharaan
sehari-hari lihat `CLAUDE.md` di akar repo.

---

## 23 September 2026 — Modul Laboratory Inventory pulih & Lab Assistant berbasis AI

### Latar belakang

Pada 22 September 2026 ke-13 template `blims/inv-*.html` sengaja dikosongkan
menjadi cangkang *Empty Shell* berukuran 1195 byte. Backend-nya
(`BlimsInvController`, 1272 baris) tidak pernah rusak, tetapi seluruh layar modul
tidak bisa dibuka. Pekerjaan ini memulihkannya sekaligus menambahkan asisten
berbasis model bahasa.

### Rancangan data: tetap milik B-LIMS

Modul ini memakai tabel terpadu `blims_master_item` dengan kode modul
`INV_ITEM`, `INV_BATCH`, `INV_TRX`, `INV_RAK`, `INV_SUPPLIER`, dan `INV_FILE`.

Sempat dicoba menggantinya dengan tabel relasional milik aplikasi referensi
`10.10.1.190:8094` (`items`, `racks`, `stock_transactions`, dan seterusnya),
lalu **dikembalikan**. Dua alasan yang terbukti di lapangan:

1. Pada model relasional, `items.current_stock` adalah angka tersimpan yang harus
   dijaga agar tidak menyimpang dari tabel mutasinya — butuh aturan tambahan dan
   uji khusus. Pada rancangan B-LIMS masalah itu tidak pernah ada: **stok tidak
   pernah disimpan, selalu dihitung dari `INV_TRX`.**
2. Rancangan referensi tidak mengenal batch/lot, sehingga kedaluwarsa per-lot,
   pengambilan berkaidah FEFO, dan label barcode per-lot akan hilang seluruhnya.

Riwayat commit sengaja menyimpan percobaan itu apa adanya, bukan dihapus.

### Lab Assistant memakai model bahasa

`BlimsInvController` kini memanggil `LabAssistantService`, yang mencoba Gemini
lebih dulu lalu **jatuh ke `BlimsChatBotService` berbasis aturan** bila model
tidak tersedia. Bentuk balasannya dibuat sama persis dengan mesin aturan, jadi
`inv-chat.html` tidak perlu tahu dari mana jawaban datang.

Fallback ini menentukan hidup-matinya fitur: B-LIMS dirancang bisa berjalan tanpa
internet, sedangkan Gemini adalah layanan awan.

`InventoryTools` menyediakan **delapan fungsi baca-saja**: `cariBarang`,
`cekStok`, `lokasiBarang`, `rekomendasiFefo`, `batchKedaluwarsa`, `isiRak`,
`stokMinimum`, `daftarRak`. Dua yang berkaitan dengan lot hanya mungkin pada
rancangan data B-LIMS. Model **tidak pernah** menerima angka lewat prompt — ia
memanggil fungsi, dan angka di layar selalu berasal dari basis data.

Bawaannya **mati** (`app.ai.enabled=false`). Kunci API hanya boleh diisi di
`config/secrets.properties`, tidak pernah di berkas yang masuk git.

### Cacat yang diperbaiki

Semuanya cacat lama yang saling menutupi, sehingga fitur tampak "ada" tetapi
tidak pernah benar-benar berfungsi:

| Cacat | Akibat sebelumnya |
|---|---|
| `inv-chat.html` merujuk fragment `blims/mnt-layout :: footer` yang tidak pernah ada | `/blims/inv/chat` **selalu** gagal dirender |
| JavaScript membaca `data.reply`, service mengirim `data.response` | Setiap jawaban muncul sebagai "tidak ada respons yang diterima" |
| Deteksi `list_rack` mencocokkan frasa utuh `"daftar rak"` | Tombol saran cepat "Daftar semua rak" selalu dijawab "tidak ditemukan" |
| `BlimsInvSeeder` mengisi lokasi hanya sebagai teks bebas (`c3`) | Rak yang dibuatnya sendiri selalu tampak kosong; layar Master Rak tidak berguna |
| `parseMarkdown` membuat `<a href>` tanpa memeriksa skema URL | Nama bahan yang disisipi markdown dapat memicu **XSS tersimpan** bagi pengguna lain |
| Penanda `Decompiled with CFR` di 54 berkas | Pembaca mengira berkas itu ditulis tangan |

### Pembersihan

- `spring-boot-starter-aop` dihapus — nol `@Aspect`/`@Around`/`@Before` di seluruh
  `src/`. Dependensi lain **dipertahankan** karena terbukti dipakai, termasuk yang
  ditarik `com.badaklng:platform` secara transitif.
- `static/img/lab/_bak_hero/` (3 berkas, 632 KB) dihapus — tidak dirujuk template
  mana pun.
- `backups/inventory-module/` dihapus — isinya sudah tergantikan `src/`, dan dua
  berkasnya justru versi lama yang masih bercacat. Riwayat git adalah backup-nya.
- `backup/` **tidak disentuh**: berisi `data-h2-lama/` dengan data client asli dan
  rekaman perubahan `application.properties` yang memang di luar git.

### Uji

82 tes, tanpa kegagalan. Dua berkas uji baru:

- `InventoryRouteFilterTest` — `BlimsOnlyFilter` meloloskan seluruh alamat modul,
  dan alias bergaya aplikasi referensi mendarat di layar yang benar.
- `LabAssistantFallbackTest` — kegagalan model tidak pernah sampai ke pengguna
  sebagai galat.

### Belum selesai

- [ ] Pustaka QuaggaJS belum dibundel; tombol pindai kamera memberi keterangan,
      input barcode manual berfungsi penuh.
- [ ] `app.ai.enabled` masih `false`; menyalakannya perlu kunci API dan akses
      internet dari server aplikasi.
- [ ] `BlimsService.masters(M_TRX)` memuat seluruh baris mutasi lalu menyaring di
      Java, dan `stok()` memanggilnya per bahan. `children(module, parentId)`
      menyaring di SQL dan merupakan penggantinya.
