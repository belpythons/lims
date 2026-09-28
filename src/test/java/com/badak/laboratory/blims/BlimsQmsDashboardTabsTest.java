package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Dua pengklasifikasi Tab Dokumen pada dashboard QMS.
 *
 * <p>Keduanya sengaja {@code static} dan bebas basis data supaya bisa diuji
 * tanpa Spring context. Yang dijaga di sini bukan tampilannya, melainkan dua
 * sifat yang kalau rusak menghasilkan layar yang BERBOHONG dengan meyakinkan:
 * keempat irisan donut harus saling lepas dan jumlahnya sama dengan total, dan
 * batas keranjang jatuh tempo harus tepat.
 */
class BlimsQmsDashboardTabsTest {

    private static final LocalDate HARI_INI = LocalDate.of(2026, 9, 23);

    /* ------------------------------------------------------ statusBucket */

    @Test
    @DisplayName("keempat keranjang status saling lepas dan menjumlah ke total")
    void keranjangStatusMenjumlahKeTotal() {
        /* {module, status, tgl kaji ulang} - campuran yang mewakili kedua module */
        String[][] contoh = {
            {"QMS_DOC",   "Active",           "2027-01-01"},
            {"QMS_DOC",   "Draft",            ""},
            {"QMS_DOC",   "Under Review",     "2027-01-01"},
            {"QMS_DOC",   "Superseded",       "2020-01-01"},
            {"QMS_DOC",   "Obsolete",         ""},
            {"QMS_DOC",   "Expired",          "2027-01-01"},
            {"QMS_DOC",   "Archived",         ""},
            {"QMS_DOC",   "Active",           "2026-01-01"},
            {"QMS_INDUK", "Berlaku",          "2027-01-01"},
            {"QMS_INDUK", "Berlaku",          "2026-01-01"},
            {"QMS_INDUK", "Dalam Peninjauan", ""},
            {"QMS_INDUK", "Draft",            "2027-05-05"},
            {"QMS_INDUK", "Kadaluarsa",       "2026-01-01"},
            {"QMS_INDUK", "Ditarik",          ""},
            {"QMS_INDUK", "Berlaku",          ""},
        };

        int aktif = 0;
        int review = 0;
        int overdue = 0;
        int obsolete = 0;
        for (String[] c : contoh) {
            LocalDate r = c[2].isEmpty() ? null : LocalDate.parse(c[2]);
            String b = BlimsQmsDashboardTabs.statusBucket(c[0], c[1], r, HARI_INI);
            if ("Active / Released".equals(b)) {
                aktif++;
            } else if ("Under Review".equals(b)) {
                review++;
            } else if ("Overdue".equals(b)) {
                overdue++;
            } else if ("Obsolete".equals(b)) {
                obsolete++;
            } else {
                throw new AssertionError("keranjang tak dikenal: " + b);
            }
        }
        assertEquals(contoh.length, aktif + review + overdue + obsolete,
                "jumlah keempat keranjang harus sama dengan jumlah dokumen");
    }

    @Test
    @DisplayName("dokumen Berlaku yang tgl kaji ulangnya lewat masuk Overdue, bukan Active")
    void berlakuTapiLewatMasukOverdue() {
        String b = BlimsQmsDashboardTabs.statusBucket(
                "QMS_INDUK", "Berlaku", LocalDate.of(2026, 1, 1), HARI_INI);
        assertEquals("Overdue", b);
        assertNotEquals("Active / Released", b);
    }

    @Test
    @DisplayName("dokumen mati tetap Obsolete walau tgl kaji ulangnya lewat")
    void obsoleteMenangAtasOverdue() {
        /* Urutan evaluasi penting: dokumen yang sudah ditarik TIDAK boleh ikut
           menghitung sebagai terlambat ditinjau - ia memang tidak perlu ditinjau. */
        assertEquals("Obsolete", BlimsQmsDashboardTabs.statusBucket(
                "QMS_INDUK", "Ditarik", LocalDate.of(2020, 1, 1), HARI_INI));
        assertEquals("Obsolete", BlimsQmsDashboardTabs.statusBucket(
                "QMS_DOC", "Superseded", LocalDate.of(2020, 1, 1), HARI_INI));
    }

    @Test
    @DisplayName("dokumen tanpa tgl kaji ulang tidak pernah jadi Overdue")
    void tanpaTanggalBukanOverdue() {
        assertEquals("Active / Released",
                BlimsQmsDashboardTabs.statusBucket("QMS_INDUK", "Berlaku", null, HARI_INI));
    }

    /* --------------------------------------------------------- dueBucket */

    @Test
    @DisplayName("batas keranjang jatuh tempo: 0 / 7 / 8 / 30 / 31")
    void batasKeranjangJatuhTempo() {
        assertEquals(-1, BlimsQmsDashboardTabs.dueBucket(null, HARI_INI),
                "tanpa tanggal tidak masuk keranjang mana pun");
        assertEquals(0, BlimsQmsDashboardTabs.dueBucket(HARI_INI.minusDays(1), HARI_INI));
        assertEquals(1, BlimsQmsDashboardTabs.dueBucket(HARI_INI, HARI_INI),
                "jatuh tempo hari ini belum terlewat");
        assertEquals(1, BlimsQmsDashboardTabs.dueBucket(HARI_INI.plusDays(7), HARI_INI));
        assertEquals(2, BlimsQmsDashboardTabs.dueBucket(HARI_INI.plusDays(8), HARI_INI));
        assertEquals(2, BlimsQmsDashboardTabs.dueBucket(HARI_INI.plusDays(30), HARI_INI));
        assertEquals(3, BlimsQmsDashboardTabs.dueBucket(HARI_INI.plusDays(31), HARI_INI));
    }

    @Test
    @DisplayName("keranjang jatuh tempo tidak pernah bertumpang tindih")
    void keranjangJatuhTempoTidakBertumpangTindih() {
        List<Integer> terlihat = new ArrayList<Integer>();
        for (int hari = -30; hari <= 400; hari++) {
            int b = BlimsQmsDashboardTabs.dueBucket(HARI_INI.plusDays(hari), HARI_INI);
            if (!terlihat.contains(Integer.valueOf(b))) {
                terlihat.add(Integer.valueOf(b));
            }
            if (b < 0 || b > 3) {
                throw new AssertionError("keranjang di luar rentang: " + b + " pada hari " + hari);
            }
        }
        assertEquals(4, terlihat.size(), "keempat keranjang harus terpakai");
    }

    @Test
    void irisanControlCenterMenggabungSisaJadiLainnya() {
        java.util.Map<String, Integer> h = new java.util.LinkedHashMap<String, Integer>();
        h.put("A", 1); h.put("B", 5); h.put("C", 3); h.put("D", 2); h.put("E", 4);
        java.util.List<java.util.Map<String, Object>> r = BlimsQmsDashboardTabs.keIrisan(h, 3);
        org.junit.jupiter.api.Assertions.assertEquals(3, r.size());
        org.junit.jupiter.api.Assertions.assertEquals("B", r.get(0).get("label"));
        org.junit.jupiter.api.Assertions.assertEquals("E", r.get(1).get("label"));
        org.junit.jupiter.api.Assertions.assertEquals("Lainnya", r.get(2).get("label"));
        org.junit.jupiter.api.Assertions.assertEquals(6, r.get(2).get("count"));
        /* muat seluruhnya: tidak ada irisan Lainnya */
        org.junit.jupiter.api.Assertions.assertEquals(5, BlimsQmsDashboardTabs.keIrisan(h, 5).size());
    }
}
