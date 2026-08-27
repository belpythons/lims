# Pemetaan Pekerjaan — Update Besar 1 B-LIMS

Disusun 21 Agustus 2026. Sumber: dua transkrip rekaman rapat 20 Agu 2026, notulensi
tulis-tangan rapat yang sama, foto `Parameter.jpeg` (Jadwal Reguler Shift Wet Lab),
dua folder hasil GC (`1150`/`1151 LCS …sirslt`), plus **pemeriksaan langsung ke server
8103 dan basis datanya** (bukan asumsi).

> Dokumen ini adalah peta kerja, bukan laporan pekerjaan selesai. Setiap baris yang
> menyebut keadaan sistem sudah dicek ke `10.10.1.187`; setiap baris yang menyebut
> permintaan client sudah dicocokkan ke minimal dua sumber (transkrip + notulensi).

---

## 0. Tiga temuan yang mengubah rencana — baca ini dulu

### 0.1 Data yang dikira dummy sebagian besar JUSTRU data asli dari gambar itu

Daftar yang disebut di chat adalah **halaman pertama** daftar Substance yang urut
abjad, bukan seluruh isinya. Isi sebenarnya di DB 8103: **30 baris**. Setelah diperiksa
satu per satu:

| Kelompok | Kode | Putusan |
|---|---|---|
| Demo bawaan Autoscribe | `FP0005`, `GC`, `MILK01`, `RAW-W01` | **dummy — hapus** |
| Sampah uji coba | `09993`, `6565`, `fgf`, `sdsd` | **sampah — hapus** |
| Wet Lab | 22 baris `WL-*` | **DATA ASLI — jangan disentuh** |

22 baris `WL-*` itu (`WL-P48-FO`, `WL-P48-SL`, `WL-P49-FI/FO/SL`, `WL-P36-AE/FO/FT/PT`,
`WL-DM-CAT/AN/PIN/POUT`, `WL-P31-CT/TG/BFW/BW`, `WL-JW`, `WL-ACF`, `WL-CT`, `WL-CW1`,
`WL-CW2`) **persis isi kolom SAMPLE di `Parameter.jpeg`**, lengkap dengan 28 parameter
`W-*` beserta satuan dan batas spesifikasinya.

Saya cocokkan seluruhnya, baris per baris, dan **hasilnya 100% sama** dengan gambar.
Contoh yang membuktikan itu bukan kebetulan:

- `W-CL2-A` = 0,3–0,7 mg/L (Free Cl₂ Supply Line) vs `W-CL2-B` = 0,2–0,5 mg/L
  (Free Cl₂ C/Water 4E-15) — dua nilai berbeda untuk parameter bernama sama, keduanya
  cocok dengan gambar.
- Lima varian pH dengan batas berbeda: `W-PH-A` 6,50–8,50, `W-PH-B` 3,00–5,00 (Cation),
  `W-PH-C` 8,30–9,00 (Polisher/BFW), `W-PH-D` 9,30–9,80 (Boiler Water),
  `W-PH-E` ≤ 8,30 (C/Water 1E-03).
- Lima varian Iron dengan batas 0,30 / 0,20 / 20 / 1,0 mg/L dan 20 µg/L.

**Kalau 12 baris itu dihapus borongan seperti bunyi permintaan awal, 8 di antaranya
adalah data client yang hilang** — melanggar aturan di `CLAUDE.md`. Jadi yang saya
kerjakan: hapus 8 baris yang benar-benar dummy/sampah, pertahankan 22 baris `WL-*`.

### 0.2 Yang BENAR-BENAR belum ada dari gambar itu: jadwal shift-nya

Gambar `Parameter.jpeg` punya dua lapis informasi:

1. **Daftar sample point + parameter + limit** → sudah masuk sistem (lihat 0.1).
2. **Matriks jadwal**: hari (Senin–Minggu) × shift (P/S/M) × parameter mana yang diukur
   → **belum ada di mana pun**.

Lapis kedua inilah yang dijanjikan Pak Paul di rapat ("Untuk jadwal shiftnya menyusul")
dan yang dipakai untuk fitur "parameter otomatis tercentang sesuai hari dan shift"
(notulensi no. 38). Transkripsinya ada di **Bagian 5** dokumen ini.

Catatan penting: tabel `lab_routine_schedule` di modul lama `/lab-data` memang berisi
399 baris jadwal, tapi isinya **seragam** — semua parameter aktif di semua hari dan
semua shift. Itu bukan pola X di gambar, dan batas spesifikasinya pun berbeda
(mis. Condensate Tank Conduct tertulis 0,2 µS/cm, padahal gambar 5,0 µmhos). Modul itu
memang legacy dan tidak dipakai; **jangan dijadikan sumber**.

### 0.3 Pengalihan surel ke email pengembang sudah aktif — tapi ada satu lubang

`/home/alfian/labcore/application.properties` di 8103 sudah memuat:

```properties
blims.approval.mail.enabled=true
blims.approval.mail.override-to=fijarsatria07@gmail.com
```

Dan `BlimsApprovalMailService` memakai `override-to` di **ketiga** jalur surel:
persetujuan atasan (tahap 2), approval akhir manajer (tahap 7), dan pemberitahuan
ke pendaftar. Jadi permintaan ini sebagian besar sudah terpenuhi.

**Lubangnya:** surel hanya terkirim kalau atasan/manajer ketemu di Oracle HR *dan*
punya alamat email di sana. Kalau tidak, fungsinya berhenti lebih dulu dan
mengembalikan `TANPA ATASAN` / `TANPA ALAMAT` — **tidak ada surel sama sekali**, juga
tidak ke alamat pengalihan. Padahal permintaannya berbunyi "pakai submitter siapa aja
itu bakal ke email saya dulu". Ini perlu perubahan kode kecil (item **U6** di Bagian 4).

---

## 1. Sumber dan cara pencocokannya

| Berkas | Isi | Peran |
|---|---|---|
| `transkrip-lengkap-meeting-1-b-lims.md` | Rapat 1 bagian 1, sudah dirapikan, 13 bagian, 173 blok | sumber utama alur & QMS |
| `Transkrip Verbatim … (Bagian 1, 2, dan 3).docx` | verbatim bagian 1 + **bagian 2 (14.03)** + **bagian 3 (14.22)** | satu-satunya sumber untuk rutin/CSV/approval manajer |
| `Notulesnsi meet.odt` | catatan langsung, 46 poin bernomor | daftar periksa; dipakai memverifikasi transkrip |
| `Parameter.jpeg` | Jadwal Reguler Shift Wet Lab | master data rutin |
| `1150`/`1151 LCS …sirslt/*.csv` | dua run GC39, metode GPA 2261, sample `LCS` | contoh format impor hasil |

Metode: tiap poin notulensi dicari padanannya di transkrip. Poin yang hanya ada di satu
sisi ditandai. Hasilnya: **46 poin notulensi, 44 terkonfirmasi di transkrip**, 2 tidak
(no. 46 "belum ada nomor LHU" dan catatan "BUTUH CEK VOICE RECORDER" — keduanya memang
catatan internal, bukan permintaan).

---

## 2. Keadaan sistem saat ini (terverifikasi 21 Agu 2026)

| Hal | Keadaan |
|---|---|
| Repo kerja | `/home/alfian/blims-live`, branch `fitur/alur-approval-register` @ `965d8b3` |
| Salinan lokal | `LIMS/B-LIMS` — **commit sama persis**, tidak ada yang tertinggal |
| Deploy | `bash scripts/deploy.sh` (build → pasang → `kill -9` → verifikasi) |
| Instance | 8103 `xlims-8103.service` hidup; 8104 hidup (**jangan disentuh**) |
| Halaman alur | register, sample-approval, reception, preparation, result-entry, validation, approval → semua **HTTP 200** |
| Isi DB | 30 SUBSTANCE, 58 TEST (28 di antaranya `W-*`), **6 sample** (5 `Prepared`, 1 `Approved by Superior`) |
| Sample yang ada | semuanya memakai substance dummy (`MILK01`, `GC`) — sisa demo rapat |
| Roster `MPS_SCHED` | **kosong** — jalur "supervisor on duty boleh melepas hasil" belum aktif |

Enam sample yang ada memakai substance dummy. Karena `substanceCode` disimpan sebagai
teks biasa (bukan foreign key), menghapus master substance-nya **tidak** merusak baris
sample — kolomnya tetap terisi, hanya nama panjangnya tidak lagi ketemu. Aman.

---

## 3. Register kebutuhan hasil pencocokan

Kode: **N** = nomor notulensi, **T** = blok transkrip. Status: `ADA` sudah jalan,
`SEBAGIAN` ada tapi belum sesuai, `BELUM` belum dikerjakan.

### 3.1 Penomoran & master data

| # | Kebutuhan | Sumber | Status |
|---|---|---|---|
| R-01 | RLS = `RLS-<tahun>-<unik 5 digit>`, nomor kontinu | N + T47–T50 | SEBAGIAN (D) — format RLS-<tahun>-<5 digit> berurut sudah dipakai; nomor NR-* lama dibiarkan sebagai riwayat |
| R-02 | Non-rutin < 5000, **rutin mulai 5001** dalam ruang nomor yang sama | Bag.3 | ADA (D) |
| R-03 | Sample Code = `<SubstanceCode>-<tahun>-<unik>`; unik sample ≠ unik RLS (1 RLS bisa 10 sample) | N + T42–T50 | ADA (G) — mis. `WL-P49-FI-2026-0001`; kode lama dibiarkan sebagai riwayat |
| R-04 | Kode digenerate sistem, user tidak pernah memilih kode | T59–T60 | ADA |
| R-05 | Di Select Substance hanya Substance Code yang wajib | N + T36 | ADA |
| R-06 | Substance terkatalog otomatis muncul di dropdown | N + T39 | ADA |
| R-07 | Lab boleh mengubah substance kalau user salah kategori | N + T43–T44 | ADA (Change Substance di Reception) |
| R-08 | Admin lab bisa CRUD parameter/plant/unit/sub unit sendiri, tanpa IT | N + T31–T33 | ADA (C) — layar Jadwal Rutin; master Plant/Unit/Sub Unit masih lewat layar master umum |
| R-09 | Label/placeholder diubah IT atas permintaan lab | T33 | — |

### 3.2 Penggantian nama field (rapat menyebutnya satu per satu)

| # | Dari | Menjadi | Sumber | Status |
|---|---|---|---|---|
| R-10 | Source Location | **Sample Type** | N1 + T68 | ADA (F) |
| R-11 | Test Code | **Parameter** | N5 + T89–T90 | ADA (F) |
| R-12 | Test Description | **Metode Uji** (dropdown) | N6 + T90 | ADA (F) |
| R-13 | Order (Sample Prep) | **Number** | N11 + T98 | ADA (F) |
| R-14 | tab Bulk Sample | **Routine** | N41 + Bag.3 | ADA (F) — jadi "Beberapa Sample Sekaligus", lihat catatan Gelombang F |
| R-15 | — | tambah kolom **Unit** (satuan) di entry hasil | N29 + Bag.3 | ADA (F) |
| R-16 | Preparation | tambah kolom **Metode Uji** di samping Instrumen | N4 + T87 | ADA (F) |
### 3.3 Parameter → metode → instrumen

| # | Kebutuhan | Sumber | Status |
|---|---|---|---|
| R-17 | Satu parameter punya banyak metode uji | N7 + T90–T91 | ADA (F) — mekanismenya; pemetaannya menunggu Lab |
| R-18 | Satu parameter punya banyak instrumen | N8 + T92 | ADA (F) — mekanismenya; pemetaannya menunggu Lab |
| R-19 | Daftar alat (foto, nomor aset, kode singkat) di QMS | N9 + T93 | SEBAGIAN |
| R-20 | Menu Maintenance & Calibration masuk ke QMS | N10 + T94–T97 | SEBAGIAN |
| R-21 | Dropdown instrumen di Preparation menarik dari daftar alat itu | N3 + T8–T10 | ADA (G) — sumbernya `MNT_ASSET`; registernya masih kosong dan layarnya bilang apa adanya |

### 3.4 Alur & persetujuan

| # | Kebutuhan | Sumber | Status |
|---|---|---|---|
| R-22 | Priority Normal / High / Critical menentukan level approval | T77–T78 | SEBAGIAN |
| R-23 | Rutin & normal cukup sampai **supervisor**; critical naik ke **manajer** | N3 + T79–T80 | SEBAGIAN |
| R-24 | Atasan ditelusuri lewat LDAP/Oracle HR | N + T2 | ADA |
| R-25 | Lab boleh **menolak** sample saat evaluasi/receive | T81 | ADA (G) — di dua status, dan sample yang sudah ada hasilnya tidak bisa ditolak |
| R-26 | Setiap Return/Reject **wajib disertai notes** | N43 + Bag.3 | ADA (G) — dijaga di layar DAN di sisi server |
| R-27 | Revisi tidak boleh menghapus jejak; berkas versi awal tetap tersimpan | N43 + Bag.3 | ADA (G) — tiap unggahan bukti jadi versi tersendiri, yang lama tetap bisa diunduh |
| R-28 | Sesudah Validation sample harus masuk ke Approval | N45 + Bag.3 | ADA — diuji ulang ujung-ke-ujung 24 Agu |
| R-29 | Tampilan Validation disamakan dengan Approval awal | N45 + Bag.3 | ADA — Validation jadi satu layar, 24 Agu (`b276ebb`) |
| R-30 | DOA saat atasan cuti (perlu konfirmasi Mas Fatur soal LDAP) | Bag.3 | BELUM — menunggu IT |
| R-31 | Semua supervisor selevel boleh approve | Bag.3 | ADA |
| R-32 | Report rutin boleh dilihat siapa saja; non-rutin hanya requester | N40 + Bag.3 | BELUM |
| R-33 | Nomor LHU | N46 + Bag.3 | BELUM |
| R-34 | Satu request = satu sample untuk non-rutin | T69–T74 | ADA |

### 3.5 Rutin / Water Routine — inti update ini

| # | Kebutuhan | Sumber | Status |
|---|---|---|---|
| R-35 | Register rutin bertab **per Plant** (48+49 / 36 / Demineralizer / 31), isi Unit → Sub Unit → checkbox parameter | N38 + Bag.3 | ADA (D) |
| R-36 | Parameter **otomatis tercentang** menurut hari + shift | N38 + Bag.3 | ADA (D) |
| R-37 | Sub unit dicentang **manual oleh user** (user yang tahu unit mana beroperasi) | Bag.3 | ADA (D) |
| R-38 | Shift dipilih sebagai profil (Pagi/Sore/Malam), **bukan** dari jam sistem | Bag.3 | ADA (D) |
| R-39 | Data rutin sudah terisi default di Register | N35 | ADA (D) |
| R-40 | Form rutin tetap bisa diedit kalau ada perubahan | N37 | ADA (D) |
| R-41 | Submitter rutin ikut di-link ke LDAP | N42 + Bag.3 | ADA (D) |
| R-42 | Rutin sekali sehari; tambahan → "extra" lewat request terpisah | Bag.3 | BELUM — perlu keputusan client: tolak, atau cukup peringatkan |
| R-43 | Bulk report rutin: formulirnya sama persis dengan form request, tinggal diisi hasil | Bag.3 | BELUM |
| R-44 | Nilai off-spec di-highlight merah + muncul di dashboard & surel | Bag.3 | BELUM |
| R-45 | Report bisa diekspor CSV/Excel, filter tanggal/plant/unit/sub unit | Bag.3 | ADA (G) — satu baris per parameter, ber-BOM UTF-8 dan `sep=,` untuk Excel |

### 3.6 CSV / GC

| # | Kebutuhan | Sumber | Status |
|---|---|---|---|
| R-46 | Fase 1: hanya GC yang pakai CSV | N32 + T140–T141 | ADA |
| R-47 | Yang diambil dari CSV: **Norm. Amount (%)** dan **HHV** | N31 + Bag.3 | ADA (E) |
| R-48 | Baris Evaluation → `=RIGHT(sel,6)` untuk HHV hasil recalculate | N28 + Bag.2 | ADA (E) |
| R-49 | Tiap upload = satu "Running"; checkbox pilih yang dipakai | N27, N30 + T143–T147 | ADA (E) |
| R-50 | Baris **rata-rata** dari yang dicentang | N34 + Bag.3 | ADA (E) |
| R-51 | CSV mentah ditampilkan penuh sebagai tabel (evidence) | T149–T152 | ADA (G) untuk GC — berkasnya tersimpan dan tampil seluruh baris/kolom; berkas non-GC menunggu contohnya |
| R-52 | Compound jadi **kolom** (dibalik dari CSV yang menurun) | Bag.3 | ADA (E) |
| R-53 | Section "Input Hasil" dan "Associated Tests" digabung | N33 + Bag.3 | ADA — sudah jadi satu kotak bernomor langkah |
| R-54 | Nama sample duplikat dalam satu CSV → dipilih lewat checkbox | T170–T171 | SEBAGIAN (E) — kolom Baris, penanda rangkap, centang dikosongkan; format model kedua menunggu berkas contoh |
| R-55 | `Manual Mod.: Yes` ditandai sebagai intervensi manual | T154–T155 | ADA (E) |

### 3.7 QMS & personel

| # | Kebutuhan | Sumber |
|---|---|---|
| R-56 | Disposisi hanya ke personel yang capable; warning kalau tidak ada yang qualified; boleh lanjut dengan catatan | N12,14,15 + T100–T107 |
| R-57 | Data personel link ke DB realtime (Oracle HR) | N16 |
| R-58 | Hapus kolom Unit Area & Supervisor; Posisi → **Jabatan** | N17 + T110–T111 |
| R-59 | Personel tidak boleh mengedit data personel lain; atasan boleh lihat bawahan, sesama tidak | N18,20 + T113–T123 |
| R-60 | Profil pelengkap → CV, bisa digenerate jadi berkas dari template | N19 + T114–T117 |
| R-61 | Kompetensi: checklist + upload evidence; evidence hanya atasan/admin | N20 + T118–T123 |
| R-62 | Roster personel punya kolom lihat CV | N21 + T125 |
| R-63 | Otorisasi diganti/dihapus | N22 + T126 |
| R-64 | Tambah informasi kontak di profil | N23 + T126 |
| R-65 | Organization chart + list personel di QMS | N13 + T104,T111 |

### 3.8 Lintas-modul

| # | Kebutuhan | Sumber |
|---|---|---|
| R-66 | Responsif HP/tablet | N24 + T128 | ADA (G) untuk seluruh alur sample — diuji 17 halaman × 3 lebar |
| R-67 | LHU lewat workflow **B-SIGN** (tanda tangan digital) | N25 + T135–T137 | menunggu tim B-SIGN |
| R-68 | PDF aman: font khusus Badak LNG, teks tidak bisa diekstrak | Catatan N1 + T130–T135 |
| R-69 | Flow diagram / workflow supaya bisa dilanjut programer lain | N6 + T24–T26 | ADA (G) — tab **Alur Kerja Sample** |
| R-70 | Menu utama dirasa terlalu banyak — pertimbangkan diringkas jadi 3–4 | T23–T24 | menunggu keputusan Pak Aul |
| R-71 | Penamaan modul menyesuaikan konten | N5 + T23 | SEBAGIAN (G) — tab Workflow Registration jadi Alur Kerja Sample |
| R-72 | User eksternal (lab luar) → **Fase 2**, bukan sekarang | T67 |
| R-73 | Bug: checkbox parameter di Result Entry hilang | N44 | BELUM — belum bisa direproduksi, lihat D8 di Bagian 9 |
| R-74 | Halaman "workflow registration" yang tidak jelas → hapus atau jadikan petunjuk alur | Bag.3 | ADA (G) — dijadikan petunjuk alur, bukan dihapus |

---

## 4. Permintaan langsung (chat 21 Agu) — rencana teknis

### U1 — Setelah Register, sample langsung masuk Approval

**Sekarang:** `POST /laboratory/register` menyimpan sample berstatus `Registered`
(`BlimsController.java:769`), lalu harus turun ke tabel Sample List dan menekan tombol
Submit per baris (`register.html:187` → `POST /laboratory/sample/submit/{id}`).
Dua langkah — persis yang dikeluhkan.

**Rencana:** di akhir `doRegister`, untuk tiap sample yang baru dibuat panggil urutan
yang sama dengan `submitSample` — `approvalMail.tetapkanAtasan(s)` →
`kirimPermintaanPersetujuan` → `svc.submitSample(...)` — sehingga sample lahir langsung
berstatus `Submitted`.

Yang harus ikut disesuaikan supaya tidak ada yang patah:
- Tombol Submit di baris Sample List otomatis hilang (syaratnya `status=='Registered'`).
- Tab **"Belum Di-submit"** di Submit & Approval akan selalu 0. Tab ini tetap
  dipertahankan sebagai jaring pengaman untuk sample yang surelnya gagal.
- Pesan flash sesudah Register harus memuat status surel dan nama atasan tujuan.
- Diberi sakelar `blims.register.auto-submit` (bawaan `true`) supaya bisa dikembalikan
  tanpa build ulang kalau lab minta dua langkah lagi.

**Risiko:** Register Multiple 50 sample = 50 surel. Perlu digabung jadi satu surel per
RLS, bukan per sample.

### U2 — Filter kiri bisa ditutup

**Sekarang:** `.xl-filter` lebar tetap 186 px, `position: sticky`
(`blims.css:129` dan `:351`), dipakai **17 template**.

**Rencana:** satu perubahan di `layout.html` + `blims.css`, tanpa menyentuh 17 template
satu per satu:
- Tombol chevron kecil di pojok kanan atas panel, disuntik lewat JavaScript ke setiap
  `.xl-filter` yang ada di halaman.
- Kelas `.xl-filter.collapsed` → lebar 34 px, isi disembunyikan, judul diputar vertikal.
- Pilihan disimpan di `localStorage` per halaman supaya tidak ter-reset tiap klik.
- Di layar kecil panel memang sudah full-width (`blims.css:455`) — perilaku itu
  dipertahankan.

### U3 — Hapus tab "Receive" di Sample Receipt

**Sekarang:** tiga tab — Receive / Scan Samples / Allocation (`reception.html:11–15`),
default `tab=receive` (`BlimsController.java:1043`). Tab Receive memang nyaris sama
dengan Allocation: bedanya hanya daftar statusnya (`Approved by Superior` saja vs
ditambah `Received`) dan tombol aksinya.

**Rencana:** buang tab Receive, jadikan **Allocation** default. Ikut dibersihkan:
- tombol "Allocate & Receive" (`reception.html:77–78`, hanya muncul saat `tab=receive`);
- syarat `th:if="${tab!='receive'}"` pada tombol Print Labels;
- `@RequestParam(defaultValue="receive")` → `"allocation"`;
- rute `POST /laboratory/reception/receive/{id}` **tetap dipertahankan** — dipakai
  fungsi `xlReceive()` dan menandai sample Received; hanya tab-nya yang hilang.

### U4 — Hapus tombol "Reception and Allocation" di Submit & Approval

Ada di `sample-approval.html:166–167` (panel `.xl-actions` kanan). Betul, sudah ada
tombol "Lanjut ke Reception and Allocation" di `workflowNav` bagian atas
(`layout.html:150`). Tombolnya dihapus; karena panel `.xl-actions` jadi kosong,
panelnya sekalian dihapus supaya tidak menyisakan kotak kosong.

Tautan teks "Lanjut ke Reception and Allocation" pada tabel kosong
(`sample-approval.html:150`) **dibiarkan** — itu petunjuk saat tidak ada data, bukan
tombol ganda.

### U5 — Hapus teks penjelasan di halaman Approval

Persis blok `div.ap-note` di `approval.html:20–58` — lima paragraf tentang manajer,
POS REPORT TO, supervisor on duty, roster kosong, dan syarat Validation. Dihapus
seluruhnya beserta CSS `.ap-note` dan `.ap-duty` yang jadi tidak terpakai.

**Yang perlu diputuskan:** kalimat "Roster hari ini belum diisi…" ikut hilang.
Kalimat itu satu-satunya tanda bahwa jalur *supervisor on duty* sedang mati karena
`MPS_SCHED` kosong. Saran: ganti jadi satu baris peringatan kecil, bukan dihilangkan
total. Kalau tetap mau bersih, saya hapus semua.

Blok serupa `div.sa-note` di `sample-approval.html:26–46` juga teks penjelasan
development, dan notulensi baris 3 memang berbunyi "Hapus informasi di submit dan
Approval". Saya hapus keduanya sekalian — sesuai permintaan rapat.

### U6 — Semua surel approval dialihkan ke fijarsatria07@gmail.com

Sudah aktif (lihat 0.3). Yang perlu ditambahkan supaya benar-benar "submitter siapa
pun tetap masuk email saya":

Di `BlimsApprovalMailService`, saat `override-to` terisi, jangan berhenti pada
`TANPA ATASAN` / `TANPA ALAMAT`. Kirim tetap ke alamat pengalihan, dengan isi surel
yang menyebutkan bahwa atasan aslinya tidak ketemu. Berlaku untuk ketiga jalur:
`kirimPermintaanPersetujuan`, `kirimPermintaanApprovalAkhir`, `kirimHasilKePendaftar`.

Sifatnya aman: kalau `override-to` kosong (mode produksi), perilakunya persis seperti
sekarang — tidak ada surel nyasar.

### U7 — Hapus dummy, lengkapi data dari gambar

Sudah dijelaskan di 0.1 dan 0.2. Rinciannya:

1. **Hapus 8 baris** lewat `BlimsMasterCleanup` (mekanisme aman yang sudah ada — satu
   baris properti di luar jar, hanya yang disebut namanya, tercatat di log):

   ```
   blims.hapus-master=SUBSTANCE:FP0005,SUBSTANCE:GC,SUBSTANCE:MILK01,SUBSTANCE:RAW-W01,SUBSTANCE:09993,SUBSTANCE:6565,SUBSTANCE:fgf,SUBSTANCE:sdsd
   ```

   Baris ini **dihapus lagi** sesudah log menunjukkan berhasil.

2. **Isi Plant / Unit / Sub Unit** pada 22 substance `WL-*` — sekarang `c3`/`c4`/`c5`
   masih `null`, jadi form Register tidak bisa mengisinya otomatis padahal kodenya
   sudah menyediakan fitur itu (`BlimsController.java:551–553`).

3. **Hapus `W-CL2-A` dari `WL-P36-PT`** (Potable Tank). Di gambar baris
   "Potable Tank / Free Cl₂ / 0,3-0,7" **dicoret tangan**, tapi di DB masih terpasang.

4. **Masukkan matriks jadwal shift** (Bagian 5) sebagai master data baru.

---

## 5. Transkripsi `Parameter.jpeg` — matriks jadwal shift

Dibaca dengan menempelkan grid kolom hasil deteksi garis tabel ke fotonya, bukan
dikira-kira. **P** = Pagi, **S** = Sore, **M** = Malam.

### Plant # 48
| Sample point | Parameter | Limit | Jadwal |
|---|---|---|---|
| Filter Outlet | pH | 6,50–8,50 | **S**, tiap hari |
| Filter Outlet | Iron, mg/L | 0,30 max | **P S M**, tiap hari |
| Supply Line | pH | 6,50–8,50 | **S**, tiap hari |
| Supply Line | Iron, mg/L | 0,30 max | **P S M**, tiap hari |
| Supply Line | Free Cl₂, mg/L | 0,3–0,7 | **S**, tiap hari |

### Plant # 49
| Sample point | Parameter | Limit | Jadwal |
|---|---|---|---|
| Filter Inlet | pH | 6,50–8,50 | **S**, tiap hari |
| Filter Outlet | pH | 6,50–8,50 | **S**, tiap hari |
| Filter Outlet | Iron, mg/L | 0,30 max | **P S M**, tiap hari |
| Supply Line | pH | 6,50–8,50 | **S**, tiap hari |
| Supply Line | Iron, mg/L | 0,30 max | **P S M**, tiap hari |
| Supply Line | Free Cl₂, mg/L | 0,3–0,7 | **S**, tiap hari |

### Plant # 36
| Sample point | Parameter | Limit | Jadwal |
|---|---|---|---|
| Aerator | pH | 6,50–8,50 | **P S M**, tiap hari |
| Aerator | Bicarbonat, mg/L | 25 max | **Rabu P** saja |
| Filter Outlet | pH | 6,50–8,50 | **P S M**, tiap hari |
| Filter Outlet | Iron, mg/L | 0,20 max | **P S M**, tiap hari |
| Filter Tank | pH | 6,50–8,50 | **Rabu S**, **Minggu S** |
| Filter Tank | Iron, mg/L | 0,20 max | **S**, tiap hari |
| Potable Tank | pH | 6,50–8,50 | **Rabu S**, **Minggu S** |
| ~~Potable Tank~~ | ~~Free Cl₂, mg/L~~ | ~~0,3–0,7~~ | **DICORET di gambar — dihapus** |

### Demineralizer
| Sample point | Parameter | Limit | Jadwal |
|---|---|---|---|
| Cation | pH | 3,00–5,00 | **P S M**, tiap hari |
| Anion | pH | 6,50–8,50 | **P S M**, tiap hari |
| Anion | Conduct, µmhos | 5,0 max | **P S M**, tiap hari |
| Anion | Sodium, mg/L | 0,3 max | **P**, tiap hari |
| Anion | Silica, mg/L | 0,12 max | **P S M**, tiap hari |
| Polisher Inlet | pH | 8,30–9,00 | **Senin P** saja |
| Polisher Inlet | Conduct, µmhos | 5,0 max | **Senin P** saja |
| Polisher Inlet | Sodium, mg/L | 0,02 max | **Senin P** saja |
| Polisher Inlet | Ammonia, mg/L | 0,4 max | **Senin P** saja |
| Polisher Outlet | pH | 8,30–9,00 | **P**, tiap hari |
| Polisher Outlet | Conduct, µmhos | 5,0 max | **P**, tiap hari |
| Polisher Outlet | Sodium, mg/L | 0,01 max | **Senin P** saja |
| Polisher Outlet | Ammonia, mg/L | 0,6 max | **Senin P** saja |
| Polisher Outlet | Iron, mg/L | 20 max | **Selasa P** saja |
| Polisher Outlet | Copper, µg/L | 15 max | **Selasa P** saja |

### Plant # 31
| Sample point | Parameter | Limit | Jadwal |
|---|---|---|---|
| Condensate Tank | pH | 6,50–8,50 | **Senin M**, **Kamis M** |
| Condensate Tank | Conduct, µmhos | 5,0 max | **Senin M**, **Kamis M** |
| Condensate Tank | Sodium, mg/L | 0,3 max | **Senin M**, **Kamis M** |
| Condensate Tank | Silica, mg/L | 0,12 max | **Senin M**, **Kamis M** |
| Turbin Generator | pH | 8,30–9,00 | **Rabu P**, **Minggu P** |
| Turbin Generator | Conduct, µmhos | 5,0 max | **P**, tiap hari |
| Boiler Feed Water | pH | 8,30–9,00 | **P S M**, tiap hari |
| Boiler Feed Water | Conduct, µmhos | 5,0 max | **P**, tiap hari |
| Boiler Feed Water | Silica, mg/L | 0,02 max | **P S M**, tiap hari |
| Boiler Feed Water | D.oxygen, µg/L | 10 max | **P**, tiap hari — S dan M **dicoret tangan** |
| Boiler Feed Water | Iron, µg/L | 20 max | ❓ **perlu konfirmasi Lab** |
| Boiler Feed Water | Copper, µg/L | 15 max | ❓ **perlu konfirmasi Lab** |
| Boiler Water | pH | 9,30–9,80 | **P S M**, tiap hari |
| Boiler Water | Conduct, µmhos | 100 max | **Senin P**, **Kamis P** |
| Boiler Water | Silica, mg/L | 8 max | **Senin P**, **Kamis P** |
| Boiler Water | Phosphate, mg/L | 3,00–10,00 | **P S M**, tiap hari |
| Boiler Water | Chloride, mg/L | 2,00 max | **P**, tiap hari |
| Boiler Water | Iron, mg/L | 1,0 max | **M** tiap hari **+ Selasa P** — ❓ konfirmasi |
| Boiler Water | Sodium, mg/L | 0,02 max | **Rabu M** saja — ❓ konfirmasi |

### Tanpa kelompok plant
| Sample point | Parameter | Limit | Jadwal |
|---|---|---|---|
| Jacket Water | Mo, mg/L | – | **Jumat P** |
| A/C Fan | Mo, mg/L | – | **Jumat P** |
| Cooling Tower | Mo, mg/L | – | **Jumat P** |
| C/Water (4E-15) | Free Cl₂, mg/L | 0,2–0,5 | **Rabu S**, **Sabtu S** |
| C/Water (1E-03) | pH | 8,30 max | **Sabtu P** |

**Enam baris bertanda ❓ jangan dimasukkan sebelum Lab mengonfirmasi.** Lima baris
terakhir dibaca di bagian foto yang paling melengkung, jadi ada risiko geser satu
kolom; mohon dicek juga. Sisanya sudah dicocokkan ulang dan konsisten.

Catatan bagus: seluruh limit di tabel ini **sama persis** dengan `num1`/`num2`
parameter `W-*` yang sudah ada di DB. Itu bukti silang bahwa gambar ini memang sumber
yang sama dengan data yang sudah masuk.

---

## 6. Bentuk data CSV GC (dari dua folder contoh)

Dua berkas `…_2_3 Decimal.csv` adalah **dua injeksi sample yang sama** (`LCS`,
20 Agu 2026 07:57 dan 08:16), metode GPA 2261, instrumen GC39. Susunannya:

```
Sample name:,LCS
Testing Methods:,GPA 2261,Data file:,1150 ….dx
Instrument:,GC39,Type:,Sample
Acq. method:,LNG GC39 ULTRA FAST.amx,Injection Date:,8/20/2026 7:57
Last Calibration Date:,8/20/2026,Manual Mod.:,Yes        <-- penanda intervensi manual
Gas Analysis Report
Compound,RT (min),Peak Area,RF (e-5),Amount,Norm. Amount (%),HHV
Oxygen,16.547,902,5.3631,0.048,0.048,0
… 10 senyawa …
,,,TOTAL,99.716,100,1090.6                               <-- kolom Compound KOSONG
Peak Area in this chromatogram was multiply by 10
Evaluation:,PASS
Evaluation:,Adjust Methane +0. HHV Recalculate to1090.6  <-- RIGHT(sel,6) = "1090.6"
Analyst:,1090.6,Approved By:,
```

Konsekuensi untuk parser:

1. **6 baris metadata** sebelum baris kepala — parser sekarang sudah menanganinya.
2. Yang diambil hanya **`Norm. Amount (%)`** dan **`HHV`** (R-47), bukan `Amount`.
3. Baris `TOTAL` kolom Compound-nya kosong → **terlewat parser sekarang**, padahal
   HHV total ada di situ.
4. `Evaluation:` baris kedua → `RIGHT(sel,6)` (R-48). Rapat menegaskan jangan mematok
   sel `B22`, karena posisinya bergeser mengikuti jumlah senyawa.
5. `Manual Mod.: Yes` pada berkas 1150 → harus ditandai (R-55). Berkas 1151 `No`.
6. Kedua berkas punya nama sample yang **sama** → inilah kasus "Running 1 / Running 2"
   yang harus dipilih lewat checkbox lalu dirata-ratakan (R-49, R-50).

Perbandingan nyata kedua run — inilah yang harus muncul sebagai dua kolom + rata-rata:

| Compound | Norm. Amount run-1 | run-2 | HHV run-1 | run-2 |
|---|---|---|---|---|
| Methane | 93,205 | 93,205 | 941,3 | 941,4 |
| Ethane | 3,455 | 3,453 | 61,1 | 61,1 |
| Propane | 1,969 | 1,970 | 49,6 | 49,6 |
| **TOTAL** | **100** | **100,000** | **1090,6** | **1090,7** |

---

## 7. Rencana kerja bertahap

Diurutkan supaya yang berisiko rendah dan cepat terasa lebih dulu, dan supaya tiap
gelombang bisa dideploy sendiri.

### Gelombang A — permintaan langsung — **SELESAI, LIVE di 8103 (21 Agu, `3f5939e`)**
`U1` sampai `U6` semuanya terpasang. Rinciannya di `LIMS/STATUS.md`.

Ikut ketemu dan diperbaiki saat mengerjakannya: blok `<script>` halaman Approval yang
mati total karena string JavaScript tak tertutup, `superiorNikList` yang tidak pernah
diisi siapa pun, dan 8 nama ikon yang hilang dari peta `blims-icons.js`.

Terbukti di 8103, bukan diklaim: sample uji `2608-0007` langsung `Submitted` dan
journal mencatat surelnya **terkirim ke fijarsatria07@gmail.com** walaupun submitter
ujinya tidak ada di Oracle HR. Baris uji itu sudah dihapus lagi; `blims_sample` kembali
ke 6 baris yang sama seperti sebelum pekerjaan dimulai.

### Gelombang B — bersih-bersih & bangun ulang master Substance — **SELESAI (21 Agu)**

**Keputusan client 21 Agu 2026:** sesudah temuan di 0.1 disampaikan, client tetap minta
**seluruh 30 baris SUBSTANCE dihapus**, lalu diisi ulang dari `Parameter.jpeg`. Jadi
bukan "hapus 8 saja" seperti saran awal, melainkan **bersihkan lalu bangun ulang**.
Hasil akhirnya sama-sama 22 baris `WL-*`, dengan tiga keuntungan: Plant terisi sejak
awal, `W-CL2-A` yang dicoret di gambar tidak ikut terbawa, dan tidak ada sisa demo.

Urutannya:

1. **Cadangkan dulu** seluruh 30 baris `SUBSTANCE` ke
   `/home/alfian/xlims-work/tpl-backups/substance-sebelum-hapus-20260821.csv`
   (di luar pohon jar). Tanpa ini penghapusan tidak bisa dibatalkan.
2. Hapus 30 baris lewat `blims.hapus-master` — satu per satu disebut namanya, tercatat
   di log, propertinya dicabut lagi sesudah selesai.
3. Bangun ulang 22 `WL-*` dari gambar: `c1` sample type, `c2` daftar parameter,
   **`c3` Plant** (48 / 49 / 36 / Demineralizer / 31; lima baris terakhir tanpa plant).
4. **`c4` Unit dan `c5` Sub Unit dibiarkan kosong** — gambar itu tidak memuat hierarki
   Unit/Sub Unit (kolom "UNIT" di gambar berisi satuan, bukan unit organisasi).
   Mengisinya berarti mengarang. Datanya harus diambil dari PODS.
5. 28 parameter `W-*` **tidak disentuh** — client hanya minta Substance yang dihapus,
   dan limitnya sudah cocok 100% dengan gambar.

**Hasil (terverifikasi di 8103, bukan diklaim):** `SUBSTANCE` = 22 baris, semuanya
`Active`, urut `orderNo` mengikuti urutan fisik gambar. Filter Reception merender 22
opsi + `*`. `substance-detail?code=WL-P31-BW` mengembalikan `plant: "Plant 31"` dan 7
parameter lengkap dengan spec yang cocok baris per baris dengan gambar.
`WL-P36-PT` tinggal pH saja — Free Cl₂ yang dicoret benar-benar tidak ada lagi.
Nol error JavaScript di halaman Register.

> Enam sample lama memakai substance dummy (`MILK01`, `GC`). `substanceCode` disimpan
> sebagai teks biasa, bukan foreign key, jadi barisnya tidak rusak — hanya nama
> panjangnya tidak lagi ketemu. Sudah diperiksa, bukan diasumsikan.

### Gelombang C — jadwal shift rutin — **SELESAI dan SUDAH LIVE di 8103** (21 Agu 2026, commit `15ecdae`)

Master `ROUTINE_SCHED` di `blims_master_item` (bukan tabel baru) + layar admin
**Maintenance → Test Maintenance → Jadwal Rutin** (R-08).

**Bentuk datanya diubah dari rencana awal, dan ini disengaja.** Rencana awal memakai
kunci `<substanceCode>|<HARI>|<SHIFT>`. Bentuk itu memecah satu kalimat jadwal yang di
formulir lab cuma sebaris — "Filter Outlet, pH, sore, tiap hari" — menjadi **tujuh
baris** di basis data, dan admin lab yang mau menggeser jadwal harus menyunting tujuh
baris tanpa satu pun boleh terlewat. Karena syarat R-08 justru "lab bisa mengubahnya
sendiri tanpa memanggil IT", bentuknya diganti jadi **satu baris per pasangan
(sample point, parameter)** dengan pola hari/shift sebagai teks:

| pola | artinya |
|---|---|
| `*:S` | sore, tiap hari |
| `*:PSM` | pagi, sore, malam, tiap hari |
| `RABU:P` | Rabu pagi saja |
| `RABU:S;MINGGU:S` | Rabu sore dan Minggu sore |
| `*:M;SELASA:P` | malam tiap hari, ditambah Selasa pagi |

Jumlahnya jadi **53 baris**, bukan ratusan, dan tiap baris terbaca seperti kalimat
aslinya di formulir. Layar adminnya memakai **kisi centang 7 hari × 3 shift**, bukan
kotak teks pola — syaratnya tidak tercapai kalau orang harus hafal menulis
`*:M;SELASA:P`. Polanya dipadatkan otomatis (shift yang tercentang di ketujuh hari
ditulis sekali sebagai `*`), dan pratinjau kalimatnya dihitung di browser dengan
aturan yang **sama persis** dengan server.

**Empat pasangan sengaja dikosongkan** karena jadwalnya tidak terbaca di foto:
BFW Iron & Copper, Boiler Water Iron & Sodium. Layar admin menampilkannya sebagai
"belum dijadwalkan" supaya kelihatan — kalau tidak pernah ditampilkan, "belum diisi"
tidak bisa dibedakan dari "memang tidak ada jadwalnya", selamanya. Lima baris terbawah
(Jacket Water, A/C Fan, Cooling Tower, dua Cooling Water) ditandai **Perlu Konfirmasi**
karena dibaca di bagian foto yang paling melengkung; tetap dipakai supaya pekerjaan
Jumat tidak diam-diam hilang, tapi ditandai supaya Lab memeriksanya.

Diuji: 50 uji mesin pola (termasuk bolak-balik pola → kisi → pola), dan uji layar
ujung-ke-ujung yang membuat satu baris jadwal lalu menghapusnya lagi.

### Gelombang D — Register Routine — **SELESAI dan SUDAH LIVE di 8103** (21 Agu 2026, commit `15ecdae`)

Halaman baru **`/laboratory/register-routine`**, bukan tab di Register Sample:
isiannya memang berbeda jenis. Non-rutin mendaftarkan satu sample yang dibawa orang;
rutin mendaftarkan sekelompok sample point yang sudah dijadwalkan hari itu, dan yang
diisi analis bukan "apa yang mau diuji" melainkan "yang mana yang hari ini beroperasi".

| # | Yang dikerjakan |
|---|---|
| R-35 | Tab per Plant, dikelompokkan dari kolom Plant master Substance apa adanya — tidak ada daftar plant yang di-hardcode |
| R-36 | Parameter tercentang sendiri menurut hari + shift, **per parameter** (bukan "semua parameter titik itu") |
| R-37 | Sample point dicentang manual; parameternya ikut nonaktif kalau titiknya dilepas, jadi yang terkirim selalu sama dengan yang terlihat |
| R-38 | Shift adalah **pilihan**, bukan jam sistem. Sebelum shift dipilih tidak ada satu pun centang |
| R-39/R-40 | Terisi default dari jadwal, tetap bisa disunting; yang disimpan centangan layar, bukan hasil hitung ulang |
| R-41 | Submitter dari Oracle HR/LDAP; entri LDAP ditandai karena atasan penyetujunya tidak bisa ditentukan otomatis |
| R-01/R-02 | Nomor RLS `RLS-<tahun>-<5 digit>` berurut, satu ruang nomor: non-rutin 1..5000, **rutin mulai 5001** |

**Kenapa awalan `NR-` dilepas.** R-02 meminta satu ruang nomor bersama. Awalan yang
berbeda berarti dua ruang nomor yang berbeda, jadi `NR-yyMM-####` diganti
`RLS-<tahun>-#####` (lima digit, berurut — sesuai rapat [48]). **Nomor lama pada tujuh
sample yang sudah ada tidak diubah**: menomori ulang RLS yang sudah pernah dikirim ke
pemohon berarti dua kertas menyebut nomor berbeda untuk pekerjaan yang sama. Yang lama
jadi riwayat, yang baru pakai seri baru.

> Kalau jatah 1..5000 habis dalam satu tahun, penomoran **diteruskan** di atas nomor
> tertinggi seri itu dan dicatat sebagai `WARN` di log — nomor yang bentrok jauh lebih
> berbahaya daripada nomor yang keluar dari jatahnya. Dengan ~7 sample non-rutin per
> bulan, jatah itu cukup untuk puluhan tahun.

**R-42 belum dikerjakan** (rutin sekali sehari; tambahan → "extra" lewat request
terpisah). Perlu keputusan client dulu: apakah sistem harus **menolak** pendaftaran
rutin kedua di hari+shift yang sama, atau cukup memperingatkan. Menolak secara diam-diam
bisa memblokir pengambilan ulang yang sah.

### Gelombang E — impor CSV GC — **SELESAI dan SUDAH LIVE di 8103** (21 Agu 2026, commit `a2d76f4`)
R-47 sampai R-55. **Client mengonfirmasi 21 Agu: kolom yang dipakai `Norm. Amount`
dan `HHV`.**

| Berkas | Isi |
|---|---|
| `BlimsGcReader.java` (baru) | Pembaca "Gas Analysis Report" GC. **Diuji terhadap dua berkas asli** 1150 & 1151: 10 senyawa, Norm. Amount + HHV, baris `TOTAL`, metadata, `Manual Mod.`, dan HHV hitung ulang dari baris Evaluation semuanya terbaca benar. Berkas yang bukan GC dikembalikan ke pemanggil, tidak ditelan diam-diam. |
| `BlimsController.java` | Berkas GC dipisah dari parser umum; endpoint `POST .../result-entry/gc-apply/{id}` yang **menghitung rata-rata di server**, bukan menerima angka dari browser; jejak "IMPOR GC" ditulis ke catatan sample. |
| `BlimsResultImporter.java` | Nomor baris asli ikut dibawa (baris kosong tidak lagi dibuang, karena membuangnya menggeser nomor itu). |
| `result-entry.html` | Tabel Running 1..N dengan senyawa **sebagai kolom**, checkbox per injeksi, baris rata-rata yang berubah langsung, baris "Nilai sekarang", penanda MANUAL MOD., tombol "Lihat CSV mentah" per injeksi, kolom **Baris** + penanda **rangkap** pada impor biasa, dan panel **Jejak Sample**. |

**Parameter gas di master TEST — sudah dibuat, 11 baris** (`G-O2 G-N2 G-C1 G-CO2
G-C2 G-C3 G-IC4 G-NC4 G-IC5 G-NC5 G-HHV`). Nama senyawa disalin apa adanya dari
kolom `Compound` berkas client; satuan `%` diambil dari judul kolom
`Norm. Amount (%)`. Master TEST 58 → 69 baris; 28 parameter `W-*` tidak tersentuh.

> **Masih menunggu Lab, jangan diisi sendiri:** satuan `G-HHV` dikosongkan
> (judul kolomnya di berkas cuma `HHV`, tanpa satuan), dan **semua batas
> spesifikasi (`num1`/`num2`) kosong** untuk kesebelas parameter — tidak ada di
> berkas, jadi mengisinya berarti mengarang. Kode `G-*` juga pilihan internal;
> kalau Lab punya kode bakunya sendiri, tinggal diganti lewat layar master.

**Hasil uji ujung-ke-ujung**

Di lokal (puppeteer, alur seperti analis sungguhan): unggah dua CSV → "2 injeksi
GC terbaca, 10 senyawa, **10 cocok**, 1 injeksi bertanda Manual Mod."; baris
rata-rata ikut berubah waktu injeksi dilepas centangnya (Oxygen 0.0485 → 0.048,
HHV 1090.65 → 1090.6); tombol Terapkan menimpa nilai sentinel 999 dengan
rata-rata yang benar; 0 error JavaScript.

Di 8103 dengan satu sample berlabel `UJI` (`2608-0008`, sudah dihapus sesudahnya):
**11 hasil tersimpan sebagai rata-rata dua injeksi** — Oxygen 0.0485, Nitrogen
0.052, Methane 93.205, Carbon Dioxide 0.1, Ethane 3.454, Propane 1.9695,
Isobutane 0.556, n-Butane 0.587, Isopentane 0.02, n-Pentane 0.008, HHV 1090.65 —
satuan `%` terisi sendiri, jejak "IMPOR GC" tercatat. Sesudah uji, sample itu dan
**hanya** sample itu dihapus lewat `blims.hapus-sample`, propertinya dicabut lagi,
dan `application.properties` dipastikan identik dengan cadangannya. Sisa 7 sample
client tetap utuh, SUBSTANCE tetap 22.

Sapuan 136 halaman GET di 8103: 133 balas 200/302, 3 sisanya endpoint API yang
memang butuh parameter query (400) — sama persis dengan hasil di lokal.

**Perbaikan yang ikut ketemu waktu mengerjakan**

- **Catatan sample (`notes`) tidak pernah digambar di halaman mana pun.** Jejak
  "IMPOR GC" dan catatan persetujuan atasan hanya ada di basis data. Jejak audit
  yang tidak bisa dibaca siapa pun bukan jejak audit → sekarang tampil hanya-baca
  di Result Entry.
- **Unggahan campuran diam-diam membuang berkas non-GC.** Kodenya `return` begitu
  ada satu berkas GC, padahal komentarnya menjanjikan sebaliknya. Sekarang kedua
  pratinjau tampil berdampingan dan parser umum hanya membaca sisanya, supaya
  senyawa GC tidak ditawarkan dua kali dengan angka berbeda.

**R-54 — sebagian**

Bentuk kedua yang disebut Pak Aul ([170]–[171]: satu CSV memuat nama sample
berulang, "oksigen yang di sini atau oksigen yang di bawah") **belum ada contoh
berkasnya** — client berjanji mengirimkan menyusul. Yang sudah bisa dikerjakan
tanpa menebak formatnya sudah dikerjakan: kolom **Baris** (nomor baris asli di
berkas) untuk membedakan baris bernama sama, penanda **rangkap**, dan centangnya
**sengaja dikosongkan** supaya harus dipilih sendiri. Sebelumnya semua tercentang
dan yang tersimpan adalah baris terakhir yang kebetulan diproses, tanpa ada yang
memutuskan. Sisa R-51 (menampilkan CSV mentah penuh untuk berkas non-GC) menunggu
berkas contohnya.

> Jebakan yang sudah ketemu dan diperbaiki, jangan diulang:
> label metadata GC ditulis `Manual Mod.:` — kalau hanya ":" yang dibuang, kuncinya
> jadi "manual mod." dan penanda intervensi manual **selalu terbaca false**;
> baris `TOTAL` kolom Compound-nya kosong sehingga parser umum melewatinya, padahal
> HHV total ada di baris itu; dan tag `<input>` di templat ditulis memanjang ke
> beberapa baris, jadi `name` dan `value` **tidak berada di baris yang sama** —
> pemeriksaan lewat `grep`/`sed` per baris akan mengira nilainya kosong.

### Gelombang F — penggantian nama & metode uji — **SELESAI dan SUDAH LIVE di 8103** (21 Agu 2026, commit `15ecdae`)

Dikerjakan paling belakang **dengan sengaja**: mengganti nama field menyentuh banyak
template sekaligus, dan kalau dilakukan lebih dulu, setiap gelombang sesudahnya harus
mengejar nama yang berubah.

| # | Dari | Menjadi |
|---|---|---|
| R-10 | Source Location | **Sample Type** |
| R-11 | Test Code | **Parameter** — dan isinya kini **nama** parameternya ("pH"), bukan kodenya, sesuai rapat [90]. Kodenya tetap tertulis kecil di bawahnya supaya bisa ditelusuri. |
| R-12 | Test Description | **Metode Uji** — dan kini benar-benar metode: dropdown dari master `QMS_METODE`, bukan deskripsi parameter |
| R-13 | Order | **Number** di Preparation, Result Entry, dan Validation |
| R-14 | tab Bulk Sample Registration | **Beberapa Sample Sekaligus** |
| R-15 | — | kolom **Unit** tersendiri di Result Entry |
| R-16 | — | kolom **Metode Uji** di Preparation, di samping Instrumen |
**Kolom `Order` di Workflow Steps sengaja TIDAK diganti** — di situ artinya memang
urutan langkah, bukan nomor parameter.

**Kenapa R-14 tidak jadi "Routine".** Peta kerja menulis "tab Bulk Sample → Routine".
Tapi tab itu sebenarnya cuma mendaftarkan **beberapa salinan sample non-rutin**
sekaligus (`copies`), bukan pengambilan rutin. Menamainya "Routine" akan membuat dua
hal berbeda bernama sama, sekarang setelah Register Routine benar-benar ada. Jadi kata
"Bulk" yang menyesatkan itu dibuang — di lab "bulk" berarti rutin — tanpa menghapus
fiturnya, dan pendaftaran rutin yang sebenarnya punya tabnya sendiri.

### R-17 & R-18 — metode dan alat per parameter

`BlimsParamMapping` + master `PARAM_METODE` / `PARAM_ALAT`, dengan layar
**Maintenance → Test Maintenance → Metode & Alat per Parameter**.

Daftar metodenya **diambil dari `QMS_METODE`** — 177 dokumen TKI/TKPA milik client,
lengkap dengan nomor dan tanggal terbitnya — bukan daftar baru. Metode uji adalah
dokumen mutu terkendali; membuat daftar kedua di modul lain berarti dua daftar yang
pasti berbeda isinya suatu saat nanti.

> **Pemetaannya sengaja DIKOSONGKAN waktu dipasang.** Metode mana yang sah untuk
> parameter mana adalah keputusan mutu laboratorium, bukan sesuatu yang bisa
> disimpulkan dari judul dokumen. Selama sebuah parameter belum dipetakan,
> dropdown-nya menampilkan **seluruh** metode aktif dan layarnya mengatakan apa adanya
> bahwa parameter itu belum dipetakan — lebih baik daripada daftar pendek hasil
> tebakan yang terlihat seperti sudah benar. Baru **0 dari 58** parameter yang
> dipetakan; ini pekerjaan Lab, bukan IT.

Kolom baru `metodeUji` pada `blims_sample_test`: metodenya melekat pada **hasil uji**,
bukan pada definisi parameter, karena dua sample dengan parameter yang sama boleh
diukur dengan metode berbeda.

> **Satu tafsiran yang perlu dikonfirmasi client.** Label "Sample Type" yang lama
> (Liquid/Solid, dari `SUBSTANCE.c1`) diganti jadi **"Wujud Sample"**. Kalau tidak,
> form Register punya dua field bernama "Sample Type" setelah R-10 dijalankan. Ini
> keputusan saya, bukan permintaan langsung — transkrip [68] memang mencampuradukkan
> "sample type", "kategori", dan "substance".

### Belum dijadwalkan (menunggu keputusan / pihak lain)
R-30 DOA (menunggu Mas Fatur), R-67 B-SIGN (menunggu tim B-SIGN), R-68 font aman
(urusan IT internal), R-57 personel realtime Oracle HR (menunggu akses), R-70
perampingan menu (perlu keputusan Pak Aul).

### Masih terbuka tapi TIDAK menunggu siapa pun

Sesudah **Gelombang G** (26 Agu 2026, commit `a28d95c`) daftar ini tinggal satu baris.

| # | Pekerjaan | Keadaan sekarang | Perkiraan |
|---|---|---|---|
| R-56…R-65 | **Paket QMS personel** — disposisi menurut kompetensi, CV dari template, evidence yang hanya atasan boleh lihat, org chart | Paket besar tersendiri, belum disentuh | Terbesar dari semuanya, jauh melebihi sisanya digabung |

Yang sudah selesai di Gelombang G: R-03, R-25, R-26, R-27, R-45, R-21, R-51 (untuk GC),
R-66, R-69, R-74, dan sebagian R-71. Rinciannya di bawah.

### Gelombang G — sisa pekerjaan yang tidak menunggu siapa pun — **SELESAI dan SUDAH LIVE di 8103** (26 Agu 2026, commit `a28d95c`)

**R-27 — bukti yang ditimpa tidak lagi hilang jejaknya.**
`BlimsSampleTest` hanya punya SATU pasang kolom `attachmentName`/`attachmentPath`,
jadi unggahan kedua menimpa penunjuk ke yang pertama. Berkas fisiknya sebenarnya
masih ada di disk — nama simpannya diberi cap waktu sehingga tidak pernah saling
menimpa — yang hilang adalah satu-satunya jalan untuk menemukannya lagi. Untuk
berkas bukti hasil uji itu sama saja dengan hilang. Sekarang tiap unggahan tercatat
sebagai versi lengkap dengan siapa dan kapan, semuanya tetap bisa diunduh, dan
lampiran yang sudah ada sebelum fitur ini dinaikkan jadi **v1** pada unggahan
berikutnya. Disimpan di tabel generik `blims_master_item` (modul `TEST_ATT`),
BUKAN tabel baru: Oracle XE dipakai bersama 13 aplikasi lain dan `ddl-auto` memang
sengaja `validate`.

**R-25 + R-26 — Lab boleh menolak sample, alasannya wajib.**
Berlaku untuk DUA status, sesuai transkrip [81]: `Approved by Superior` (ditolak saat
dievaluasi) dan `Received` (sudah diterima, baru ketahuan tidak sanggup atau tidak
cukup). Sample yang parameternya **sudah punya hasil** tidak bisa ditolak — menolak
pekerjaan yang sudah dikerjakan akan mengambangkan hasil uji yang sudah tercatat:
tetap ada di basis data tapi tidak di antrean mana pun. Alasannya dijaga di layar
(`required`) **dan** di sisi server; kotak required hanya menjaga orang yang memakai
formulirnya.

**R-03 — kode sample `<SubstanceCode>-<tahun>-<unik>`.**
Mis. `WL-P49-FI-2026-0001`, urut per substance per tahun, dan nomor uniknya lepas
sepenuhnya dari nomor RLS — transkrip [50]: *"unik dari sampel code sama RLS number
itu beda dong"*. Kode lama berbentuk `yyMM-####` dibiarkan sebagai riwayat, alasannya
sama dengan nomor RLS: menomori ulang identitas yang sudah tercetak di kertas berarti
dua dokumen menyebut nomor berbeda untuk benda yang sama.

**R-45 — Reporting bisa disaring dan diekspor.**
Panel filter Reporting dulu memuat `<select>` **tanpa atribut name sama sekali**, jadi
tidak pernah ikut terkirim: kontrol yang terlihat menyaring tapi tidak menyaring apa
pun. Sekarang Plant/Unit/Sub Unit benar-benar menyaring, isinya diambil dari nilai yang
memang ada pada sample (bukan dari master — daftar pilihan berisi nilai tak terpakai
membuat orang menyaring lalu mendapat tabel kosong tanpa tahu sebabnya). Ekspornya
**satu baris per parameter**, mengikuti penyaring yang aktif, ber-BOM UTF-8 dan
berbaris pertama `sep=,` supaya Excel dengan setelan wilayah Indonesia tidak menaruh
seluruh baris di satu kolom.

> Ekspor lama di Fast Track ikut diperbaiki. Ia merangkai nilai dengan
> `String.join(",")` apa adanya, jadi satu koma di dalam Lot Number atau Site
> menggeser SELURUH kolom di kanannya — dan berkasnya tetap terbuka di Excel, cuma
> isinya salah. Delapan pemeriksaan pengutipan CSV dipasang sebagai unit test.

**R-21 — dropdown alat menarik dari register alat Maintenance.**
Sumbernya `MNT_ASSET`, daftar yang memuat merk, nomor seri, lokasi, penanggung jawab,
dan jadwal kalibrasi. Master `INSTRUMENT` lama tetap ditawarkan di urutan belakang
bertanda **(lama)**: sembilan hasil uji sudah menunjuk ke sana, dan pilihan yang hilang
dari dropdown-nya sendiri akan tersimpan diam-diam jadi kosong pada penyimpanan
berikutnya. Alat berstatus Rusak/Non-aktif tidak ditawarkan. **Registernya masih
kosong**, dan layarnya mengatakan itu apa adanya beserta jalan menuju layarnya — mengisi
register alat adalah pekerjaan Lab.

**R-74 + R-69 + R-71 — tab "Alur Kerja Sample".**
Isinya dulu: tabel empat baris data demo produk aslinya (*Test Example*, *BSR Sample
Registration*, *Dry Samples*), kalimat *"Samples are created automatically by the
workflow steps"* yang tidak pernah benar di B-LIMS, dan tombol **Start Workflow** yang
cuma menautkan balik ke halaman yang sama. Tidak ada satu pun bagiannya yang melakukan
sesuatu. Client memberi dua pilihan (Bag.3): hapus, atau jadikan petunjuk alur —
dipilih yang kedua karena sekaligus menjawab R-69. Isinya delapan tahap: siapa
mengerjakan, layar mana, status apa yang tersimpan sesudahnya, dibaca dari kode yang
benar-benar berjalan.

**R-66 — satu cacat responsif yang sungguhan.**
`.xl-formgrid` memakai `minmax(360px, 1fr)`. Di layar 390px badan halaman hanya
menyisakan ~330px, tapi jalur grid selebar 360px tetap dipaksa 360px — sehingga halaman
Register meluber ke samping justru di layar yang paling sempit. Diganti
`minmax(min(360px, 100%), 1fr)`. Diuji di **17 halaman × 3 lebar** (390/768/1024);
sisanya sudah tertangani lapisan responsif 30 Juli.

**Tiga cacat yang ikut ketemu:**

1. Fragmen `stageBadge` memakai rantai ternary sembilan tingkat yang cabang terakhirnya
   `g-done` — **hijau pekat, artinya selesai**. Status apa pun yang tidak dikenal tampil
   sebagai lencana hijau. Begitu `Rejected by Lab` ada, sample yang ditolak akan terlihat
   persis seperti sample yang beres. Diganti pencarian tabel dengan cabang tak-dikenal
   yang netral (abu-abu bergaris).
2. Empat sel status di Fast Track memakai `class="xl-badge"` yang **tidak pernah
   didefinisikan di CSS mana pun**, dengan `th:classappend="${s.status}"` yang
   menempelkan status berisi spasi sehingga jadi tiga kelas omong kosong. Hasilnya teks
   polos berbahasa Inggris. Dipindah ke `stageBadge`.
3. `xlReceive()` di Reception sudah tidak punya pemanggil sejak tombol *Allocate &
   Receive* dihapus 21 Agu, sementara komentarnya masih mengaku dipakai. Dibuang.

**Koreksi client 26 Agu: "GC itu instrument, bukan parameter".**
`BlimsDataInitializer` menyemai `test("GC", ...)` **dan** `substance("GC", ...)`,
dua-duanya data demo produk aslinya. Sebagai parameter, GC bisa dicentang untuk sebuah
sample dan menghasilkan baris hasil uji yang tidak pernah bisa diisi angka apa pun —
pada **tiga sample di 8103** itu memang terjadi (2608-0002, 2608-0003, 2608-0006), dua
di antaranya bahkan sempat ditetapkan alat *"Balance #2"*. Kedua baris semai dibuang
supaya tidak lahir lagi di basis data baru, dan baris `TEST:GC` yang sudah ada di 8103
**dinonaktifkan** lewat layar admin aplikasinya sendiri — bukan dihapus, karena tiga
hasil uji masih menunjuk kode itu. Sebelas parameter gas `G-*` (Methane, Ethane, …,
HHV) tidak tersentuh; itulah parameter yang sebenarnya diukur GC. GC yang benar tetap
ada sebagai INSTRUMENT.

**Berkas CSV GC sekarang ikut tersimpan dan bisa dilihat.**
`BlimsGcReader` sudah lama mengurai seluruh baris berkas ke `Run.mentah` — komentarnya
bahkan berbunyi *"untuk ditampilkan sebagai bukti"* — tapi `simpanInjeksiGc` tidak
pernah menyimpannya, jadi begitu permintaan HTTP-nya selesai bukti mentahnya hilang.
Sekarang **berkasnya** yang disimpan, bukan hasil uraiannya: bukti hasil uji harus bisa
dibaca ulang apa adanya, termasuk baris yang parser hari ini belum mengerti. Tiap chip
injeksi punya tautan ke layar yang menampilkan seluruh baris dan seluruh kolom seperti
di CSV-nya, dengan baris kepala tabel senyawa ditandai, plus unduhan berkas asli.

**Verifikasi.** Enam skrip uji baru — `cek-bukti-versi`, `cek-tolak-sample`,
`cek-ekspor-laporan`, `cek-alur-kerja`, `cek-responsif`, `cek-gc-berkas` — plus
`BlimsEksporCsvTest` (8 pemeriksaan). Semuanya dijalankan ujung-ke-ujung terhadap
instance lokal, dan bagian yang tidak mengubah data juga terhadap 8103.

> Tiga uji lama ikut diperbaiki karena **harapannya** yang usang, bukan produknya:
> ambang lebar kolom Bukti (sekarang ada ikon keempat), selektor `.pr-catat` yang kini
> mengenai dua catatan berbeda, dan antrean approval kosong yang dilaporkan GAGAL
> padahal itu keadaan data. `cek-metode-alat` juga diberi penjaga: ia MENULIS pemetaan
> metode, jadi sekarang berhenti kalau `BLIMS_BASE` menunjuk ke luar localhost.


### Sisa urusan operasional (bukan permintaan rapat)

- **Akun bawaan `admin/admin123` masih di-seed `DataInitializer`** dan aktif di 8103.
  `/h2-console/**` sudah **tidak** lagi `permitAll` (sekarang `hasRole('ADMIN')`), dan
  timeout sesi sudah dipasang 60 menit — dua dari tiga temuan audit lama sudah tertutup.
- **CSRF masih `disable()`** — sengaja, dan alasannya ditulis di `SecurityConfig`:
  menyalakannya mematahkan halaman-halaman platform lama yang dipakai 13 aplikasi lain.
  Menyalakannya adalah pekerjaan tersendiri, bukan satu baris.
- **Hikari mencatat "Apparent connection leak detected" 3× sekitar semenit sesudah tiap
  boot 8103.** Muncul karena `leak-detection-threshold=60000` yang saya pasang sendiri
  waktu pindah ke Oracle. Belum ditelusuri; belum pernah berujung kehabisan koneksi.
- **Berkas H2 lama `labcore/data/laboratory_db.mv.db` masih di tempatnya** — sengaja,
  itu satu-satunya jalan pulang kalau Oracle bermasalah. Diarsipkan setelah Oracle
  berjalan mulus beberapa hari, **jangan dihapus**.

---

## 8. Risiko dan pengaman

1. **8103 berisi data client asli.** Setiap data uji diberi prefiks `UJI` dan dihapus
   satu per satu. Tidak ada penghapusan borongan.
2. **Ada rekan kerja lain di akun `alfian` yang sama.** Mereka pernah menimpa hasil
   kerja. Setiap gelombang: `git pull` dulu, commit kecil-kecil, push ke Gitea.
3. **Jangan hapus template hanya karena tidak ketemu di pencarian teks.** Fase A pernah
   mematikan seluruh `/laboratory/maintenance/*` karena nama view-nya dirakit dari
   variabel (`STATUS.md` 9.3).
4. **Hitung tanda kurung ternary Thymeleaf secara terprogram sebelum deploy.** Satu
   kurung berlebih pernah menggagalkan render tiga halaman sekaligus, dan itu tidak
   terlihat dari membaca kode.
5. **`th:if` jalan sebelum `th:with`** kalau keduanya di satu elemen — pisahkan.
6. **Variabel di cabang ternary wajib dibungkus `${...}` sendiri-sendiri.**
7. Boot Spring Boot ±30 detik. Verifikasi isi jar **sebelum** deploy, bukan hanya
   halaman live.
8. Backup di `/home/alfian/xlims-work/tpl-backups/`, **di luar** pohon jar.

---

## 9. Yang saya butuhkan sebelum lanjut

Dikelompokkan menurut **siapa yang bisa menjawabnya**, supaya daftar ini bisa dibawa apa
adanya ke Lab. Tidak ada satu pun yang memblokir pekerjaan kode: yang bisa dikerjakan
tanpa menebak sudah dikerjakan, dan yang belum terjawab dibiarkan **kosong secara
terbuka** — layarnya mengatakan apa adanya bahwa isinya belum ada, bukan diisi tebakan
yang terlihat seperti sudah benar.

### 9.1 Data yang hanya Lab yang punya

| # | Yang ditanyakan | Kenapa perlu | Akibat kalau belum ada |
|---|---|---|---|
| D1 | Jadwal **BFW Iron & Copper** dan **Boiler Water Iron & Sodium** — hari + shift | Empat pasangan ini melengkung di foto `Parameter.jpeg` dan tidak terbaca | Sudah muncul di layar Jadwal Rutin sebagai "belum dijadwalkan"; parameternya tidak pernah tercentang otomatis |
| D2 | Pemeriksaan 5 baris **"Perlu Konfirmasi"** — Jacket Water, A/C Fan, Cooling Tower, dua Cooling Water | Dibaca di bagian foto yang paling melengkung | Tetap dipakai tapi ditandai; kalau salah, jadwalnya salah tanpa ada yang tahu |
| D3 | **Metode uji dan alat yang sah untuk tiap parameter** (R-17/R-18) | Keputusan mutu laboratorium, tidak bisa disimpulkan dari judul dokumen | Baru **0 dari 58** parameter terpetakan; dropdown-nya menampilkan SELURUH 177 metode TKI/TKPA |
| D4 | **Satuan `G-HHV`** dan **batas spesifikasi 11 parameter gas** (`G-*`) | Tidak ada di berkas CSV GC mana pun | Kolom satuan dan spec kosong; penanda off-spec tidak bisa jalan untuk parameter gas |
| D5 | **Berkas CSV "model kedua"** — satu berkas memuat nama sample berulang (transkrip [170]–[171]) | Dijanjikan di rapat, belum diterima | R-51 dan R-54 berhenti di tengah: kolom Baris + penanda rangkap sudah ada, format keduanya belum bisa diurai |
| D6 | **Contoh LHU** dan **format nomornya** (R-33) | Dijanjikan di rapat, belum diterima | B-LIMS belum menerbitkan LHU sama sekali |
| D7 | **Sample Type tiap sample point** (`SUBSTANCE.c6`, 22 baris) | Isinya dulu memang sampah ("112", "hhy") lalu dikosongkan | Penyaring Sample Type di pemilih Substance tidak menyaring apa-apa |
| D8 | **Bug checkbox parameter hilang di Result Entry** (notulensi 44 / R-73) — sample mana, halaman mana, langkahnya apa | Belum bisa direproduksi; checkbox-nya ada dan berfungsi di semua percobaan | Tidak bisa diperbaiki tanpa tahu keadaan yang memunculkannya |

> D7 tidak diisi sendiri karena menggolongkan Plant 31 sebagai "Utilities" atau bukan
> adalah keputusan client, bukan tebakan yang boleh diambil IT.

### 9.2 Keputusan yang harus datang dari client

| # | Pertanyaan | Kenapa tidak bisa saya putuskan sendiri |
|---|---|---|
| K1 | **R-42** — kalau shift yang sama didaftarkan dua kali di hari yang sama, sistem harus **menolak** atau cukup **memperingatkan**? | Menolak diam-diam bisa memblokir pengambilan ulang yang sah |
| K2 | **R-32** — report **rutin** boleh dilihat siapa saja, **non-rutin** hanya requester. Siapa persisnya "siapa saja": semua user B-LIMS, atau hanya orang lab? | Ini aturan akses data hasil uji, bukan preferensi tampilan |
| K3 | **R-22/R-23** — matriks lengkap Priority → level approval. Rutin + Normal cukup supervisor, Critical naik ke manajer. **High** yang mana? | Rapat menyebut tiga tingkat priority tapi hanya dua tingkat approval |
| K4 | **R-26** — Return sudah wajib notes. **Reject** juga wajib? | Notulensi 43 menyebut "return/reject wajib notes"; Reject sekarang belum mewajibkan |
| K5 | **R-43** — bentuk bulk report rutin: formulirnya sama persis dengan form request, tinggal diisi hasil. Satu layar per shift, atau per plant? | Bentuk layarnya menentukan seluruh rancangannya |
| K6 | **R-44** — penanda off-spec sekarang ada di **Approval**, **Report**, dan **Shift Report** (lengkap dengan hitungannya). Perlu ditambah di **Result Entry** (supaya analis tahu saat itu juga), di **dashboard**, dan/atau dikirim lewat **surel**? | Menambah surel otomatis punya konsekuensi ke inbox orang lain |
| K7 | **R-70** — menu utama dirasa terlalu banyak, mau diringkas jadi 3–4. Pengelompokannya seperti apa? | Perlu keputusan Pak Aul; salah kelompok = semua orang kehilangan jalan yang sudah hafal |
| K8 | Konfirmasi label **"Wujud Sample"** — nama lama `Sample Type` (Liquid/Solid) diganti supaya tidak bertabrakan dengan R-10 | Ini tafsiran saya, bukan permintaan langsung; transkrip [68] mencampuradukkan "sample type", "kategori", dan "substance" |

### 9.3 Menunggu pihak lain, bukan Lab

- **R-30 DOA saat atasan cuti** — menunggu konfirmasi Mas Fatur soal apa yang bisa
  dibaca dari LDAP.
- **R-67 LHU lewat B-SIGN** — menunggu tim B-SIGN; tergantung D6 juga.
- **R-68 PDF aman** (font khusus Badak LNG, teks tidak bisa diekstrak) — urusan IT
  internal.
- **R-57 personel realtime dari Oracle HR** — menunggu akses; sekarang personel masih
  dari basis data B-LIMS sendiri.

**Sudah dijawab**

- ~~Putusan soal U5~~ — 21 Agu: disisakan satu baris peringatan. Terpasang.
- ~~Register Multiple + auto-submit~~ — 21 Agu: satu surel per sample. Terpasang.
- ~~Konfirmasi 8 baris dummy~~ — 21 Agu: hapus seluruh 30 baris SUBSTANCE lalu isi
  ulang dari gambar. Lihat Gelombang B.
- ~~Kolom mana yang jadi hasil resmi GC~~ — 21 Agu: `Norm. Amount` dan `HHV`. Terpasang.
- ~~Tampilan Validation disamakan dengan Approval~~ (R-29) — 24 Agu: jadi satu layar
  "belum divalidasi" / "sudah divalidasi". Terpasang.
- ~~Sesudah Validation masuk ke Approval~~ (R-28) — 24 Agu: diuji ulang ujung-ke-ujung.

---

## Lampiran A — Penelusuran notulensi 1–46, satu per satu

Kolom **Transkrip** = tempat poin itu dibicarakan (blok `[n]` di transkrip rapat 1
bagian 1, atau Bag.2 / Bag.3 untuk rekaman 14.03 dan 14.22). Kolom **Jadi** = nomor
kebutuhan di Bagian 3, supaya tidak ada poin mentah yang hilang tanpa jejak.

| Notulensi | Isi ringkas | Transkrip | Jadi | Catatan pencocokan |
|---|---|---|---|---|
| baris 2 | Approval pakai LDAP untuk cari atasan | [2] | R-24 | Sudah jalan lewat Oracle HR `POS_REPORT_TO` |
| baris 3 | Hapus informasi di Submit dan Approval | [6] | U4, U5 | Cocok; "informasi development doang sih" |
| baris 4 | Admin bisa menambah barang lab lewat Maintenance & Calibration | [8]–[10] | R-21 | Cocok |
| baris 6 | Penamaan modul bisa diganti sesuai konten | [23] | R-71 | Pak Aul: "semuanya tuh data" |
| baris 7 | Perlu flow diagram supaya bisa dilanjut programer lain | [24]–[26] | R-69 | Cocok |
| baris 8 | Admin (dari lab) bisa update data seperti parameter | [31]–[32] | R-08 | Cocok |
| baris 9 | Penamaan placeholder menyesuaikan lab, IT yang mengubah | [33] | R-09 | Cocok |
| 1 | Source Location → Sample Type | [68] | R-10 | Cocok |
| 2 | Request sample pakai RLS | [47]–[48] | R-01 | Cocok |
| 3 | Routine cukup supervisor, critical sampai manager | [79]–[80] | R-23 | Cocok |
| 4 | Preparation tambah kolom metode uji di samping instrumen | [87] | R-16 | Cocok |
| 5 | Test Code → Parameter | [89]–[90] | R-11 | Cocok |
| 6 | Test Description → Metode Uji (dropdown) | [90] | R-12 | Cocok |
| 7 | Tiap parameter punya metode uji sendiri | [90]–[91] | R-17 | Cocok |
| 8 | Tiap parameter punya instrumen berbeda | [92] | R-18 | Cocok |
| 9 | QMS punya daftar peralatan + nomor aset + kode singkat | [93] | R-19 | Cocok |
| 10 | Tambah menu ke Maintenance & Calibration di QMS | [94]–[97] | R-20 | Cocok |
| 11 | Sample Prep: Order → Number | [98] | R-13 | Cocok |
| 12 | Disposisi hanya ke orang yang capable | [100]–[101] | R-56 | Cocok |
| 13 | Chart organization + list personel di QMS | [104], [111] | R-65 | Cocok |
| 14 | Warning kalau tidak ada personel qualified | [105]–[106] | R-56 | Cocok |
| 15 | Boleh lanjut walau belum qualified, dengan catatan | [106]–[107] | R-56 | "kalau nama belum bintang itu dilanjutkan dengan catatan" |
| 16 | Data personel link ke DB realtime | [109] | R-57 | Cocok |
| 17 | Unit Area hapus, Posisi → Jabatan, Supervisor hapus | [110]–[111] | R-58 | Cocok |
| 18 | Personel tidak boleh edit data personel lain | [113]–[114] | R-59 | Cocok |
| 19 | Profil pelengkap bisa isi CV, bisa generate file | [114]–[117] | R-60 | Termasuk catatan "cek form rekrutmen Pertamina" |
| 20 | Kompetensi: training + kompetensi, checkmark + upload evidence | [118]–[123] | R-61 | Evidence hanya atasan/admin |
| 21 | Roster personil lab punya kolom lihat CV | [125] | R-62 | Cocok |
| 22 | Otorisasi ganti menu lain atau hapus | [126] | R-63 | Cocok |
| 23 | Tambah informasi kontak di profil | [126]–[127] | R-64 | Cocok |
| 24 | Dibuat HP/Tablet friendly | [128] | R-66 | Cocok |
| 25 | Generate LHU lewat workflow B-SIGN | [135]–[137] | R-67 | Transkrip menuliskannya "desain" — itu salah dengar dari **B-SIGN** |
| 26 | Preparation link dengan capability personel | [138]–[139] | R-56 | Cocok |
| 27 | CSV diupload, muncul checkbox untuk memilih sample | [143] | R-49 | Cocok |
| 28 | Baris Evaluation tambahkan `=RIGHT(sel,6)` | Bag.2 | R-48 | Pak Paul menegaskan jangan pakai `B22` |
| 29 | PODS punya form input water routine; Associated Test dibuat mirip; tambah kolom unit | Bag.3 | R-15, R-43 | Cocok |
| 30 | Tabel untuk sample sama yang muncul beberapa run | [166]–[169] | R-49 | Cocok |
| 31 | Yang diambil dari CSV: normal amount dan HHV | Bag.3 | R-47 | Cocok |
| 32 | Tahap 1 prioritas upload CSV untuk GC | [140]–[141] | R-46 | Cocok |
| 33 | Section Upload CSV dan Associated Test digabung | Bag.3 | R-53 | Cocok |
| 34 | Tambahkan rata-rata untuk compound yang tercentang | Bag.3 | R-50 | Cocok |
| 35 | Routine: register sample sudah ada default sesuai hari | Bag.3 | R-39 | Cocok |
| 36 | Approve → Register → Approval (normal: supervisor) | Bag.3 | R-23 | Cocok |
| 37 | Kalau routine berubah, form tetap bisa diedit | Bag.3 | R-40 | Cocok |
| 38 | Tab per plant, checkbox parameter menyesuaikan shift; jadwal shift menyusul | Bag.3 | R-35, R-36 | **Jadwal shift itu = `Parameter.jpeg`** yang baru diberikan sekarang |
| 39 | Bulk Report: satu kolom datanya dari CSV | Bag.3 | R-43 | Cocok |
| 40 | Routine report bisa dilihat siapa saja, non-routine ke requester | Bag.3 | R-32 | Cocok |
| 41 | Tab Bulk Sample → Routine | Bag.3 | R-14 | Cocok |
| 42 | Submitter routine di-link ke LDAP | Bag.3 | R-41 | Cocok |
| 43 | Tiap revisi tidak boleh hilang jejaknya; return/reject wajib notes | Bag.3 | R-26, R-27 | Cocok |
| 44 | Bug: checkbox parameter di Result Entry hilang | Bag.3 | R-73 | **Perlu direproduksi ulang** — belum ketemu penyebabnya |
| 45 | Validation dibuat seperti approval awal; setelah divalidasi masuk approval | Bag.3 | R-28, R-29 | Keduanya selesai 24 Agu — Validation jadi satu layar, alur ke Approval diuji ulang |
| 46 | Belum ada nomor LHU | Bag.3 | R-33 | Contoh LHU dijanjikan, belum diterima |
| catatan 1 | Pakai PDF secure, bisa dengan font khusus BADAK LNG | [130]–[135] | R-68 | Cocok |

**Dua poin notulensi yang TIDAK punya padanan permintaan** dan memang bukan pekerjaan:
blok "BUTUH CEK VOICE RECORDER" (catatan internal notulen) dan poin 47 yang kosong.

**Empat hal yang ada di transkrip tapi TIDAK tercatat di notulensi** — jangan sampai
hilang karena hanya terekam di suara:

| Isi | Transkrip | Jadi |
|---|---|---|
| Format nomor: unique number RLS **5 digit, kontinu**; non-rutin < 5000, rutin ≥ 5001 | [48]–[50], Bag.3 | R-01, R-02 |
| Satu request = satu sample untuk non-rutin (alasannya: kalau satu sample rusak, sisanya tidak ikut tertolak) | [69]–[74] | R-34 |
| User eksternal (lab luar) ditunda ke **Fase 2** | [67] | R-72 |
| Pak Aul menilai menu utama terlalu banyak, minta diringkas jadi 3–4 | [23]–[24] | R-70 |
