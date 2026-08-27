# Alur Sample Gas / GC — dari Register sampai Reporting

Ditulis 26 Agustus 2026 atas permintaan client: *"tolong anda pahami dengan detail
agar semua proses dari register sampai reporting itu jelas dan detail dan benar."*

Isinya hasil pemeriksaan langsung terhadap basis data 8103, dua berkas contoh GC,
transkrip rapat Bagian 11 & 13, dan kode yang benar-benar berjalan — bukan rancangan.

---

## 1. Duduk perkaranya

Client: *"parameternya itu kayak pH dll, sedangkan komposisi itu kayak oxygen,
nitrogen dll itu **sub parameter** nya… kalau dari non routine register itu mana ada
yang kayak gitu, otomatis parameternya nggak nyambung."*

Itu benar, dan sebabnya bisa ditunjuk persis.

Sebagian pengujian menghasilkan **satu** angka. pH sebuah sample air adalah satu
nilai, satu metode, satu alat.

Sebagian lain menghasilkan **banyak** angka sekaligus. Satu injeksi GC menghasilkan
seluruh komposisi — Nitrogen, Methane, Carbon Dioxide, Ethane, dan seterusnya —
ditambah TOTAL dan HHV, semuanya dari **satu** analisa, satu metode (GPA 2261), satu
alat (GC39). Itu terlihat langsung di berkasnya: satu berkas, satu blok
`Gas Analysis Report`, satu baris per senyawa.

Yang keliru sebelum ini: tiap senyawa didaftarkan sebagai parameter tersendiri yang
**setara dengan pH**. Master `TEST` di 8103 memuat sebelas baris `G-*` — `G-N2`
Nitrogen, `G-C1` Methane, dan seterusnya — sederajat dengan `W-PH-A` dan `W-FE-A`.
Akibatnya mendaftarkan satu sample gas berarti mencentang selusin kotak senyawa satu
per satu di layar Register, berjajar dengan pH dan Iron seolah masing-masing
pengujian yang berdiri sendiri.

---

## 2. Yang diperbaiki

Senyawa **tetap** satu baris hasil uji masing-masing. Itu bukan kompromi, itu memang
yang benar: tiap senyawa punya satuannya sendiri (%), batas spesifikasinya sendiri,
penanda di luar spesifikasinya sendiri, dan muncul sebagai barisnya sendiri di LHU.
Semua itu sudah bekerja dan tidak ada alasan membongkarnya.

Yang ditambahkan cuma **induknya**. Master `TEST` sekarang bisa punya hubungan
induk–anak lewat kolom `parentId` yang memang sudah ada di `blims_master_item` dan
selama ini tidak terpakai untuk modul TEST (semua barisnya `null`):

```
TEST  "GAS-COMP"   Komposisi Gas (GC)        <- induk, INI yang dicentang orang
  ├── TEST "G-N2"    Nitrogen                <- sub-parameter
  ├── TEST "G-C1"    Methane
  ├── TEST "G-CO2"   Carbon Dioxide
  └── …
```

Tidak ada tabel baru, tidak ada kolom baru, tidak ada satu pun layar hilir yang harus
diubah kalau ia tidak mau.

**Yang mengisi hubungan itu Lab, bukan IT.** Dari judul "Nitrogen" saja tidak ada cara
mengetahui ia bagian dari komposisi gas GC atau pengujian lain. Jadi yang dibangun
mekanismenya, dan tempat mengisinya ada di **Administration → Change Access →
Parameter**, kolom **Induk (grup)**.

---

## 3. Alur lengkap sebuah sample gas

### Tahap 0 — Master (sekali saja, oleh Lab)

| Yang didaftarkan | Di mana | Keadaan sekarang di 8103 |
|---|---|---|
| Parameter induk **Komposisi Gas (GC)** | Maintenance → General, modul TEST | **belum ada** |
| Sub-parameter tiap senyawa + satuan + batas spesifikasi | idem, lalu kolom Induk di Access → Parameter | **11 baris `G-*` ada, tapi belum berinduk dan belum bersatuan/berspesifikasi** |
| Titik sample gas (stream) sebagai **Substance** | Maintenance → General, modul SUBSTANCE | **belum ada satu pun** |
| Jadwal rutin gas | Maintenance → General → Jadwal Rutin | **belum ada** |
| Metode uji GPA 2261 | QMS → Metode | ada di `QMS_METODE` |
| Alat GC39 | Maintenance → Asset | **register alat masih kosong** |

### Tahap 1 — Register

- **Rutin** (yang sebenarnya dipakai untuk gas — berkas alatnya sendiri bernama
  *"Natural Gas Routine Report"*): analis membuka **Register Routine**, memilih shift,
  mencentang titik-titik sample yang beroperasi. Parameternya ikut otomatis dari
  master Substance kolom `c2`.
- **Non-rutin**: pemohon memilih Substance = stream gasnya; daftar parameternya
  terisi sendiri dari Substance yang sama.

Dua-duanya **tidak lagi** menuntut siapa pun mencentang selusin senyawa satu per satu.

Kode sample: `<SubstanceCode>-<tahun>-<urut>`, mis. `1E-1-2026-0001`.

### Tahap 2 — Submit & Approval *(non-rutin saja)*
Atasan pemohon menyetujui. Rutin melewati tahap ini — pengambilannya memang sudah
dijadwalkan lab sendiri.

### Tahap 3 — Reception & Allocation
Lab menerima dan menunjuk analis, atau **menolak** dengan alasan wajib.

### Tahap 4 — Preparation
Metode uji dan alat ditetapkan. Untuk komposisi, cukup **sekali untuk seluruh grup** —
bukan dua belas kali untuk dua belas senyawa.

### Tahap 5 — Result Entry ← **inilah yang berubah tampilannya**

Analis mengunggah berkas CSV keluaran GC. Tiap unggahan jadi satu **Running**;
mengunggah lagi menambah Running berikutnya. Tampilannya sekarang satu tabel
melintang:

| Baris | C1 | C2 | C3 | CO2 | … | HHV | Total | Dipakai |
|---|---|---|---|---|---|---|---|---|
| **Running 1** 20/08 07:57 | 93.205 | 3.455 | 1.969 | 0.1 | … | 1090.6 | 100 | ☑ |
| **Running 2** 20/08 08:16 | 93.205 | 3.453 | 1.970 | 0.1 | … | 1090.7 | 100.000 | ☑ |
| **Rata-rata** | `93.205` | `3.454` | `1.9695` | `0.1` | … | `1090.65` | 100 | |

- Baris **Running** = nilai **mentah** dari berkasnya, hanya-baca. Nama Running-nya
  menautkan ke isi CSV lengkap — seluruh baris, seluruh kolom, apa adanya — dan ke
  unduhan berkas aslinya.
- Baris **Rata-rata** = yang benar-benar tersimpan sebagai hasil uji, satu kotak per
  senyawa, boleh disunting. **Inilah yang dibaca Validation, Approval, dan Report.**
- Melepas centang sebuah Running langsung menghitung ulang rata-ratanya.
- **Total** ditampilkan apa adanya dari berkas (bukan dihitung ulang) supaya
  ketidakcocokan tidak tersembunyi; pada baris rata-rata ia jumlah seluruh senyawa —
  komposisi yang utuh berjumlah 100.
- Satu kotak **"Lanjutkan ke Validation"** untuk seluruh komposisi. Satu injeksi
  menghasilkan seluruh senyawa, jadi melanjutkan sebagiannya berarti mengirim
  potongan analisa yang jumlahnya tidak lagi 100.

### Tahap 6–8 — Validation → Approval → Reporting
Tidak berubah. Karena tiap senyawa tetap satu baris hasil uji, batas spesifikasi,
penanda merah di luar spesifikasi, validasi, LHU, dan ekspor CSV bekerja per senyawa
persis seperti pH.

---

## 4. Soal rata-rata — ada perbedaan pendapat di rapat, dan ini keputusannya

Transkrip [147], Anggota Tim 3:
> *"Dua injection kan harus dirata-ratain. Nah cara ngerata-ratainnya **bukan pakai
> upload di sini**. Jadi dari software-nya itu ng-combine dua injection jadi satu
> value… sehingga yang kebaca di sini cuma satu value rata-rata tadi."*

Transkrip [152], Anggota Tim 1:
> *"Gimana caranya aku tahu file itu udah benar rata-rata dari yang bijis-nya?…
> file raw-nya yang sebelum dirata-rata itu kan dua tadi itu yang mana file-nya
> **sebagai evidence** aja kok itu rata-ratanya rata-rata dari ini loh."*

Yang terpasang menjawab keduanya sekaligus: B-LIMS **boleh** merata-ratakan sendiri
(R-49/R-50, dan itu yang diminta client 26 Agu), **dan** tiap berkas mentahnya tetap
tersimpan utuh serta bisa dibuka dan diunduh sebagai bukti. Kalau alat sudah
merata-ratakan sendiri dan yang diunggah cuma satu berkas, tabelnya cukup menampilkan
satu Running — tidak ada yang perlu diubah.

Dua berkas contoh yang ada (`1150` dan `1151`, injeksi 07:57 dan 08:16 hari yang sama)
justru **contoh kasus dua Running**, dan itulah yang dipakai menguji fitur ini.

---

## 5. Yang masih perlu jawaban Lab

Ini bukan pekerjaan yang tertunda — ini data yang tidak boleh ditebak IT.

**G1. Daftar senyawa yang sah untuk laporan gas rutin.**
Lembar Anda memuat 12 kolom: `N2, C1, CO2, C2, C2H4, C3, IC4, NC4, NEO C5, IC5, NC5,
C6+`. Berkas CSV contoh memuat 10 dan **berbeda**: ada `Oxygen` (yang tidak ada di
lembar Anda), dan tidak ada `C2H4`, `NEO C5`, maupun `C6+`. Sebelas baris `G-*` yang
sekarang ada di 8103 dibuat dari berkas contoh itu, jadi **daftarnya belum cocok
dengan lembar Anda**. Mana yang sah?

**G2. Satuan dan batas spesifikasi tiap senyawa, plus satuan HHV.** Ini yang membuat
penanda merah "di luar spesifikasi" bisa bekerja. Sudah lama tercatat sebagai D4 dan
masih kosong.

**G3. Titik sample gas.** Lembar Anda menyebut `1E-1 FEED GAS`, `3C-2 SCRUB COLUMN`,
`3C-5 DE-ETHANIZER`, `3C-7 DE-PROPANIZER`, `3C-9 DE-BUTANIZER`, `4C-8 M.C.R`,
`5G-1 LNG PRODUCT`. Di 8103 **tidak ada satu pun** — 22 titik yang terdaftar semuanya
Wet Lab. Apakah tujuh itu daftar lengkapnya, dan masing-masing masuk Plant/Unit/Sub
Unit yang mana?

**G4. Apakah gas rutin dijadwalkan seperti Wet Lab?** Berkas alatnya bernama *Natural
Gas Routine Report*, jadi dugaan saya ya — tapi jadwal shift-nya belum ada.

**G5. Total dan HHV: parameter atau hitungan?** Sekarang HHV diperlakukan sebagai
sub-parameter (punya kotak nilai sendiri, ikut tersimpan) sementara Total cuma
ditampilkan. Apakah itu benar?

---

## 6. Yang masih belum dikerjakan, dan alasannya

**Tabel satu layar untuk SELURUH titik sample sekaligus** — persis seperti lembar yang
Anda kirim, dengan `1E-1`, `3C-2`, `3C-5` … sebagai baris. Itu bentuk **laporan satu
putaran rutin**, bukan satu sample, dan bersinggungan dengan R-43 (*bulk report rutin:
formulirnya sama persis dengan form request, tinggal diisi hasil*).

Belum dibangun karena barisnya adalah titik sample gas, dan titik sample gas belum ada
satu pun di sistem (G3). Membangunnya sekarang menghasilkan tabel tanpa baris dengan
kolom yang belum tentu benar (G1). Begitu G1 dan G3 terjawab, yang tersisa tinggal
menyusun barisnya — tabel melintangnya, perata-rataan Running-nya, dan penanda
off-spec-nya sudah jadi dan sudah diuji.

---

## 7. Apa yang SUDAH dikerjakan sesudah dokumen ini ditulis (26 Agu 2026)

**G3 dijawab sebagian, dari lembar Anda sendiri.** Tujuh titik sample gas dan dua
belas senyawanya sudah masuk master B-LIMS — ditranskrip dari lembar yang Anda
kirim, bukan dikarang. Tab **Gas** di Register Routine sekarang benar-benar
menampilkan ketujuhnya, masing-masing berikut chip parameternya (7 × 14 = 98 chip),
dan sample gas sudah bisa didaftarkan.

Sumbernya `BlimsGasSeeder`, dan ia **tidak berjalan sendiri** — hanya kalau
`blims.seed-gas=true` disetel sekali di luar jar. Baris yang kodenya sudah ada
tidak ditimpa, jadi kalau Lab memperbaiki nama atau satuan senyawa, perbaikan itu
tetap seperti apa adanya.

**Yang tetap KOSONG karena lembar Anda memang tidak menyebutnya:**

| Kosong | Pertanyaannya |
|---|---|
| Plant / Unit / Sub Unit tiap titik | G3 |
| Batas spesifikasi tiap senyawa | D4 |
| Satuan HHV | D4 |
| Jadwal rutin gas (hari & shift) | G4 |

Mengisinya dengan tebakan akan menghasilkan penanda merah "di luar spesifikasi"
yang tidak pernah dihitung siapa pun, dan Plant yang salah di laporan resmi.

**Karena jadwalnya belum ada**, tab Gas menampilkan seluruh titiknya **tanpa satu
pun tercentang otomatis**, dan layarnya mengatakan apa adanya: *"Jadwal rutin Gas
belum dibuat … centang sendiri titik yang memang diambil shift ini."* Analis tahu
titik mana yang ia ambil hari ini; yang belum diketahui sistem cuma jadwalnya.
Begitu jadwalnya dibuat di **Maintenance → Jadwal Rutin**, parameternya akan
tercentang sendiri menurut hari dan shift, persis seperti Wet Lab.

**G1, G2, G5 masih menunggu jawaban** dan tidak ada yang ditebak untuk menutupinya.

Diverifikasi ujung-ke-ujung oleh `uji/cek-gas-rutin.js`.
