# LAMPIRAN

Lampiran 1. Surat Keterangan Telah Melaksanakan Kerja Praktek

**[BUTUH INPUT]** Sisipkan surat keterangan resmi dari PT Badak NGL yang menyatakan bahwa penulis telah melaksanakan Kerja Praktek pada 3 Agustus sampai 30 November 2026.

@@HALAMAN_BARU@@

Lampiran 2. Form Kehadiran dan Aktivitas Kerja Praktek

Form Kehadiran dan Aktivitas Kerja Praktek berikut mencatat kegiatan harian penulis sepanjang 3 Agustus sampai 30 November 2026, diparaf Pembimbing Lapangan pada tiap halaman.

![](gambar/logbook-01.jpg#13)

Gambar L.1. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-1 dari 21

![](gambar/logbook-02.jpg#13)

Gambar L.2. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-2 dari 21

![](gambar/logbook-03.jpg#13)

Gambar L.3. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-3 dari 21

![](gambar/logbook-04.jpg#13)

Gambar L.4. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-4 dari 21

![](gambar/logbook-05.jpg#13)

Gambar L.5. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-5 dari 21

![](gambar/logbook-06.jpg#13)

Gambar L.6. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-6 dari 21

![](gambar/logbook-07.jpg#13)

Gambar L.7. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-7 dari 21

![](gambar/logbook-08.jpg#13)

Gambar L.8. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-8 dari 21

![](gambar/logbook-09.jpg#13)

Gambar L.9. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-9 dari 21

![](gambar/logbook-10.jpg#13)

Gambar L.10. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-10 dari 21

![](gambar/logbook-11.jpg#13)

Gambar L.11. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-11 dari 21

![](gambar/logbook-12.jpg#13)

Gambar L.12. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-12 dari 21

![](gambar/logbook-13.jpg#13)

Gambar L.13. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-13 dari 21

![](gambar/logbook-14.jpg#13)

Gambar L.14. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-14 dari 21

![](gambar/logbook-15.jpg#13)

Gambar L.15. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-15 dari 21

![](gambar/logbook-16.jpg#13)

Gambar L.16. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-16 dari 21

![](gambar/logbook-17.jpg#13)

Gambar L.17. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-17 dari 21

![](gambar/logbook-18.jpg#13)

Gambar L.18. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-18 dari 21

![](gambar/logbook-19.jpg#13)

Gambar L.19. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-19 dari 21

![](gambar/logbook-20.jpg#13)

Gambar L.20. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-20 dari 21

![](gambar/logbook-21.jpg#13)

Gambar L.21. Form Kehadiran dan Aktivitas Kerja Praktek, halaman ke-21 dari 21

@@HALAMAN_BARU@@

Lampiran 3. Form Penilaian Lapangan

**[BUTUH INPUT]** Sisipkan Form Penilaian Lapangan (TI-SOP-17/FM-02) dari Pembimbing Lapangan.

@@HALAMAN_BARU@@

Lampiran 4. Foto Kegiatan Kerja Praktek

![](gambar/kegiatan-kp-01.jpg#7)

Gambar L.22. Pembahasan hasil sementara aplikasi web dan aplikasi gerbang

![](gambar/kegiatan-kp-02.jpg#7)

Gambar L.23. Pembahasan alur pengajuan di papan tulis bersama tim IT

![](gambar/kegiatan-kp-03.jpg#10)

Gambar L.24. Mengikuti kegiatan daring perusahaan bersama rekan kerja di ruang rapat

![](gambar/kegiatan-kp-04.jpg#7)

Gambar L.25. Peninjauan struktur basis data

![](gambar/kegiatan-kp-05.jpg#10)

Gambar L.26. Sketsa alur proses bisnis aplikasi Security Suite pada papan tulis

![](gambar/kegiatan-kp-06.jpg#7)

Gambar L.27. Rincian sketsa alur proses modul Badge

![](gambar/kegiatan-kp-07.jpg#6)

Gambar L.28. Mengikuti SHEQ Talk di lingkungan perusahaan

![](gambar/kegiatan-kp-08.jpg#10)

Gambar L.29. Presentasi perbandingan skema basis data kepada tim IT

![](gambar/kegiatan-kp-09.jpg#7)

Gambar L.30. Pengerjaan bersama tim di ruang kerja

@@HALAMAN_BARU@@

Lampiran 5. Potongan Kode Sumber

```
@Transactional
public Long saveWorker(Long reqId, BadgeWorkerInput w,
                       String actor) {
    return pkg.num("PKG_BADGE.save_worker", reqId, actor,
            w.getWorkerId(), w.getIdType(), w.getWorkerName(),
            w.getBirthDate(), w.getGender(), w.getJabatan(),
            w.getZoneCode(), w.getBadgeType(), w.getDeptId(),
            w.getSectionId());
}

/** @return status sesudah kirim: WAITING_UPLOAD/IN_REVIEW */
@Transactional
public String submit(Long reqId, String actor) {
    return pkg.str("PKG_BADGE.submit", reqId, actor);
}

@Transactional
public String finalizeUpload(String token) {
    return pkg.str("PKG_BADGE.finalize_upload", token);
}
```

Modul Program L.1. Pemanggilan package PKG_BADGE pada kelas BadgeService

```
IF logged_action(p_action_id) IS NOT NULL THEN RETURN; END IF;
s := gate_state(p_req_id);
IF p_driver_id IS NOT NULL OR p_vehicle_id IS NOT NULL THEN
    c := pair_state(p_req_id, p_driver_id, p_vehicle_id);
    v_inside := c.INSIDE_FLAG;
ELSE
    v_inside := CASE WHEN s.LAST_IO_EVENT = 'CHECKIN'
                     THEN 'Y' ELSE 'N' END;
END IF;
IF v_inside <> 'Y' THEN
    PKG_APPROVAL.fail(-20004,
        'Kendaraan tidak tercatat di dalam area.');
END IF;
last_checkin_identity(p_req_id, p_driver_id, p_vehicle_id,
                      v_name, v_plate);
v_plate := NVL(UPPER(TRIM(p_plate)), v_plate);
v_id := log_event(p_req_id, p_actor, p_post, 'CHECKOUT',
          p_vehicle_id, v_plate,
          CASE WHEN p_driver_id IS NULL THEN v_name END,
          'N', NULL, NULL, NULL, NULL, p_notes,
          p_driver_id => p_driver_id,
          p_ktp_returned => p_ktp_returned,
          p_badge_returned => p_badge_returned,
          p_action_id => p_action_id,
          p_officer_badge => p_officer_badge);
```

Modul Program L.2. Isi prosedur gate_checkout pada PKG_IMB

@@HALAMAN_BARU@@

Lampiran 6. Diagram Sistem Lengkap

![](gambar/dfd-2-p3.png)

Gambar L.31. DFD level 2 proses 3.0 Stiker Kendaraan

![](gambar/dfd-2-p6.png)

Gambar L.32. DFD level 2 proses 6.0 Perizinan Rumah Kosong

![](gambar/dfd-2-p7.png)

Gambar L.33. DFD level 2 proses 7.0 Persetujuan, Pembayaran, Notifikasi, dan Pemantauan

![](gambar/uc-persona.png)

Gambar L.34. Persona pengguna dan perannya

![](gambar/uc-stiker.png)

Gambar L.35. Use case diagram modul Stiker Kendaraan

![](gambar/uc-rumah.png)

Gambar L.36. Use case diagram Perizinan Rumah

![](gambar/uc-lintas.png)

Gambar L.37. Use case diagram fitur lintas modul

![](gambar/fod-stiker.png)

Gambar L.38. Flow of document modul Stiker Kendaraan

![](gambar/fod-rumah.png)

Gambar L.39. Flow of document Perizinan Rumah

![](gambar/erd-bersama.png)

Gambar L.40. ERD lengkap tabel bersama

![](gambar/erd-badge.png#putar)

Gambar L.41. ERD lengkap modul Badge

![](gambar/erd-imb.png)

Gambar L.42. ERD lengkap pengajuan Izin Barang Masuk

![](gambar/erd-master.png#putar)

Gambar L.43. ERD lengkap data induk vendor, pengemudi, kendaraan, dan PO

![](gambar/erd-gerbang.png)

Gambar L.44. ERD lengkap gerbang dan perangkat pos

![](gambar/erd-stiker.png)

Gambar L.45. ERD modul Stiker Kendaraan

![](gambar/erd-rumah.png)

Gambar L.46. ERD Perizinan Rumah

![](gambar/erd-platform.png#putar)

Gambar L.47. ERD tabel pustaka platform

![](gambar/erd-eksternal.png)

Gambar L.48. Objek basis data eksternal yang dibaca aplikasi

@@HALAMAN_BARU@@

Lampiran 7. Tangkapan Layar Aplikasi

![](gambar/login.png)

Gambar L.49. Halaman login aplikasi intranet

![](gambar/dashboard.png)

Gambar L.50. Dasbor pengguna

![](gambar/kalender.png)

Gambar L.51. Kalender kegiatan

![](gambar/badge-detail-alur.png#11)

Gambar L.52. Alur persetujuan pada detail pengajuan Badge

![](gambar/pos-1.png)

Gambar L.53. Antrean Pos Berkas

![](gambar/badge-board.png)

Gambar L.54. Papan pemantauan Badge

![](gambar/stiker-daftar.png)

Gambar L.55. Daftar pengajuan Stiker Kendaraan

![](gambar/stiker-form.png#11)

Gambar L.56. Formulir pengajuan Stiker Kendaraan

![](gambar/stiker-pos-dokumen.png)

Gambar L.57. Pos Stiker bagian dokumen

![](gambar/rumah-saya.png)

Gambar L.58. Daftar laporan rumah kosong milik pemohon

![](gambar/rumah-katalog.png)

Gambar L.59. Katalog rumah

![](gambar/bayar-saya.png)

Gambar L.60. Daftar pembayaran pemohon

![](gambar/riwayat.png)

Gambar L.61. Riwayat pengajuan

![](gambar/admin-jenis.png)

Gambar L.62. Administrasi jenis pengajuan

![](gambar/switch-user.png)

Gambar L.63. Pergantian pengguna untuk administrator

![](gambar/vendor-login.png)

Gambar L.64. Halaman login portal vendor

![](gambar/vendor-izin.png)

Gambar L.65. Daftar izin pada portal vendor

![](gambar/vendor-pengemudi.png)

Gambar L.66. Data pengemudi pada portal vendor

![](gambar/imb-verifikasi.png)

Gambar L.67. Verifikasi data pengemudi dan kendaraan

![](gambar/imb-gate-state.png)

Gambar L.68. Status kendaraan di gerbang

![](gambar/imb-gate-log.png)

Gambar L.69. Log kejadian gerbang

![](gambar/imb-rute.png)

Gambar L.70. Rute persetujuan izin barang masuk

![](gambar/imb-surat.png#11)

Gambar L.71. Surat izin barang masuk berkode QR

![](gambar/admin-jenis-form.png#11)

Gambar L.72. Formulir rute persetujuan dan dokumen wajib pada administrasi jenis pengajuan

![](gambar/stiker-detail.png#11)

Gambar L.73. Detail pengajuan Stiker Kendaraan

![](gambar/rumah-admin.png)

Gambar L.74. Administrasi laporan Perizinan Rumah

![](gambar/vendor-detail.png#11)

Gambar L.75. Detail izin pada portal vendor

![](gambar/badge-detail-info.png#11)

Gambar L.76. Informasi umum pada detail pengajuan Badge

![](gambar/hp-checkout.png#5)

Gambar L.77. Layar aksi check-out pada aplikasi gerbang

@@HALAMAN_BARU@@

Lampiran 8. Daftar Tabel Modul

Tabel L.1. Daftar tabel modul beserta jumlah kolom dan kunci utama

| **Tabel** | **Kolom** | **Kunci utama** |
|--------------------------|--------|-----------------------------------|
| REQ_TYPE | 18 | REQ_TYPE_ID |
| REQ_TYPE_APPRV_CFG | 11 | APPRV_CFG_ID |
| REQ_TYPE_DOC_CFG | 6 | REQ_TYPE_DOC_CFG_ID |
| REQ_UNIT_LOG | 9 | LOG_ID |
| SES_USER_EXT | 4 | USER_ID |
| BADGE_REQ | 33 | BADGE_REQ_ID |
| BADGE_REQ_APPRV | 14 | BADGE_APPRV_ID |
| BADGE_REQ_WORKER | 35 | BADGE_REQ_WORKER_ID |
| BADGE_REQ_WORKER_DOC | 10 | BADGE_REQ_WORKER_DOC_ID |
| STICKER_REQ | 19 | STICKER_REQ_ID |
| STICKER_REQ_APPRV | 14 | STICKER_APPRV_ID |
| STICKER_REQ_VEHICLE | 30 | STICKER_REQ_VEHICLE_ID |
| STICKER_REQ_VEHICLE_DOC | 9 | STICKER_VEH_DOC_ID |
| IMB_GATE_LOG | 30 | IMB_GATE_LOG_ID |
| IMB_GATE_LOG_ITEM | 9 | LOG_ITEM_ID |
| IMB_GATE_SHIFT | 8 | SHIFT_ID |
| IMB_REQ_APPRV | 14 | IMB_APPRV_ID |
| IMB_REQ_DRIVER | 2 | IMB_REQ_ID, DRIVER_ID |
| IMB_REQ_HEADER | 24 | IMB_REQ_ID |
| IMB_REQ_ITEM | 14 | IMB_REQ_ITEM_ID |
| IMB_REQ_VEHICLE | 2 | IMB_REQ_ID, VEHICLE_ID |
| MST_DOC | 10 | DOC_ID |
| MST_DRIVER | 20 | DRIVER_ID |
| MST_DRIVER_CHANGE | 16 | DRIVER_ID |
| MST_GATE_DEVICE | 10 | DEVICE_ID |
| MST_HOUSE | 14 | HOUSE_ID |
| MST_MASTER_RENEWAL | 8 | RENEWAL_ID |
| MST_PO | 10 | PO_NO |
| MST_PO_DO | 3 | PO_NO, DO_NO |
| MST_PO_DO_ITEM | 4 | PO_NO, DO_NO, LINE_NO |
| MST_PO_ITEM | 6 | PO_NO, LINE_NO |
| MST_VEHICLE | 23 | VEHICLE_ID |
| MST_VEHICLE_CHANGE | 19 | VEHICLE_ID |
| MST_VENDOR | 10 | VENDOR_ID |
| MST_WORKER | 13 | MST_WORKER_ID |
| HOUSE_CHECKLIST | 10 | HOUSE_CHECKLIST_ID |
| HOUSE_REQ | 16 | HOUSE_REQ_ID |
| HOUSE_REQ_CHECK | 5 | HOUSE_REQ_CHECK_ID |
| HOUSE_REQ_CONTACT | 6 | HOUSE_REQ_CONTACT_ID |

@@HALAMAN_BARU@@

Lampiran 9. Berkas Pendukung di Repositori

Tabel L.2. Lokasi berkas pendukung pekerjaan

| **Isi** | **Lokasi di repositori** |
|--------------------------------------|----------------------------------------------------------|
| Paket rilis perombakan skema | sql/production/261113/ |
| Paket rilis terakhir | sql/production/261214/ |
| Jalur tulis ke basis data | intranet/src/main/java/com/badaklng/db/PkgCaller.java |
| Aplikasi intranet | intranet/ |
| Aplikasi internet dan portal vendor | internet/ |
| Aplikasi gerbang | mobile_apk/ |
| Lingkungan pengembangan lokal | localdev/docker-compose.yml |
| Pengujian antarmuka | intranet/e2e/ |
| Kamus data | docs/DATABASE.md |
| Rute persetujuan per modul | docs/APPROVAL_PER_MODUL.md |
| Peran dan persona pengguna | docs/ROLE_DAN_PERSONA.md |
| Catatan program pengerjaan | docs/perbaikan/ |
