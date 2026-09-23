# QA-04 — External Audit: samakan dengan Internal Audit terbaru

**Sheet:** NO 27, NO 28 · **URL:** `/qms/p/external-audit`, `/qms/extaudit/{id}` ·
**Bergantung:** QA-01, QA-02, QA-03 **harus selesai dulu** (ini menyalin hasil akhirnya).

## Permintaan
- NO 27: "Bagian Audit External ini **SAMA PERSIS** seperti Audit Internal. Jadi silahkan disamakan saja dengan
  audit internal yg revisian terbaru."
- NO 28: "Hapus sj bagian ini. Sesuaikan dengan Audit Internal ya." (gambar: kartu **Memo** — "Tambah Memo",
  daftar memo dengan Edit/Hapus).

## Kondisi sekarang
- `BlimsQmsExtAuditController.java` (830 baris) + `qms-extaudit.html`, `qms-extaudit-detail.html` (687 baris).
  Hampir seluruhnya **salinan** Internal Audit; beda: label, prefix URL, tanpa PM/008, tanpa Isi Agenda Baku,
  ditambah **Status Asesmen Ulang** (template :129-158; logika `cycleRow/nextDue/dueTone` :175-211; route `/cycle` :770)
  dan **Memo** (template :337-370, modal `moBg` :547-565; route `/memo` :788, delete :811).
- Modul: `QMS_EXTAUDIT` (c3 Badan Audit, c4 Lead Assessor, c5 Skema/Standar, c6 Hasil/Rekomendasi),
  `QMS_EXTFINDING` (field sama dengan QMS_FINDING), `QMS_EXTAUDITFILE/AGENDA/VER/LOG`, `QMS_EXTAUDITCYCLE`,
  `QMS_EXTAUDITMEMO`. Tindakan & bukti memakai `QMS_FINDACTION` / `QMS_FINDFILE` yang sama.
- Slot checklist :77-83 (5 slot, label berbeda).

## Langkah
1. Terapkan hasil QA-01 ke External: Lead Assessor/Auditor jadi textarea di Buat Audit; header bisa diedit
   (route `/qms/extaudit/{id}/update`).
2. Terapkan QA-02: slot ke-6 "Agenda External Audit" (atau label yang sama "Agenda Audit"), hapus kartu Agenda
   dan Riwayat Berkas Checklist.
3. Terapkan QA-03: tabel Temuan persis GAMBAR 2 (PIC, sort, aksi rapi), tanpa Bukti Objektif di modal.
4. **Hapus kartu Memo** (NO 28): template, modal, JS, route `/memo` & delete, build di `detail()`. Data
   `QMS_EXTAUDITMEMO` lama dibiarkan di DB.
5. **Asesmen Ulang — keputusan 24 Sep 2026:**
   - **Level temuan:** status temuan External = daftar seragam QA-03 langkah 6a (`Open`, `Dalam Tindakan`,
     `Memenuhi`, `Tidak Memenuhi`, `Closed`). Tidak ada status "Asesmen Ulang" di temuan.
   - **Level header audit:** tambah dropdown **Jenis Asesmen** di Buat/Edit External Audit dengan pilihan
     `Asesmen Awal`, `Surveillance`, `Asesmen Ulang / Reakreditasi`. Simpan di `QMS_EXTAUDIT.c7` (kosong di data
     lama → tampil "-"; c9 jangan dipakai, itu penanda seeder). Tampilkan di header dan sebagai kolom/filter di
     daftar `/qms/p/external-audit` agar histori akreditasi terbaca.
   - **Kartu "Status Asesmen Ulang"** (jatuh tempo + interval tahun, template :129-158, route `/cycle` :770,
     `kNextDue` di daftar :280): *tafsiran* — kartu ini tidak ada di Internal Audit dan fungsinya kini diwakili
     Jenis Asesmen, jadi **dihapus** demi "SAMA PERSIS". Data `QMS_EXTAUDITCYCLE` dibiarkan di DB.
     Bila CAA ternyata masih butuh pengingat jatuh tempo reakreditasi, kembalikan sebagai satu baris info di
     daftar audit (bukan kartu di detail).
6. Opsional (hemat kode): bila salinan template terlalu banyak, ekstrak kartu Temuan ke fragment Thymeleaf
   bersama (`qms-audit-parts.html :: temuan(prefix, ...)`). Lakukan hanya jika tidak memperbesar risiko.

## Kriteria selesai
- Detail External Audit tampil identik dengan Internal Audit (kecuali label "External" dan field Jenis Asesmen).
  Tidak ada kartu Memo dan kartu Status Asesmen Ulang.
- Status temuan External sama persis dengan Internal.

## Uji
- Test render: header tabel temuan External sama dengan Internal; tidak memuat "Tambah Memo".
- Browser: bandingkan dua halaman detail berdampingan.
