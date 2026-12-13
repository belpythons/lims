package com.lims.laboratory.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.lims.laboratory.lims.LimsLegacyRedirectController;
import com.lims.laboratory.lims.LimsOnlyFilter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Menjaga agar modul Laboratory Inventory tetap bisa dibuka.
 *
 * <p>LIMS berjalan dengan app.lims-only, sehingga seluruh alamat disaring
 * LimsOnlyFilter berdasarkan daftar awalan. Kalau sebuah awalan terlewat,
 * layarnya memantul ke halaman depan tanpa pesan galat apa pun, dan
 * penyebabnya tidak kelihatan dari log.
 */
class InventoryRouteFilterTest {

    private final LimsOnlyFilter filter = new LimsOnlyFilter();

    /** Sepuluh layar modul, memakai rancangan alamat LIMS. */
    private static final String[] ALAMAT_MODUL = {
        "/inv", "/inv/item", "/inv/item/1", "/inv/rak", "/inv/partner",
        "/inv/stock", "/inv/stock-in", "/inv/stock-out", "/inv/trx",
        "/inv/low-stock", "/inv/chat", "/inv/chat/send", "/inv/scan"
    };

    /** Alias bergaya aplikasi referensi; harus lolos filter agar bisa dialihkan. */
    private static final String[] ALAMAT_ALIAS = {
        "/inventory/dashboard", "/items", "/items/low-stock", "/items/suppliers",
        "/items/racks", "/stock/in", "/stock/out", "/stock/history", "/chat"
    };

    @Test
    void seluruhAlamatModulDiloloskanFilter() throws Exception {
        for (String path : ALAMAT_MODUL) {
            assertNull(pantulan(path),
                    "Alamat " + path + " seharusnya lolos filter, bukan dipantulkan ke halaman depan");
        }
    }

    @Test
    void aliasGayaReferensiJugaDiloloskanFilter() throws Exception {
        for (String path : ALAMAT_ALIAS) {
            assertNull(pantulan(path),
                    "Alias " + path + " harus lolos filter supaya pengalihannya sempat berjalan");
        }
    }

    @Test
    void alamatDiLuarModulTetapDipantulkan() throws Exception {
        assertNotNull(pantulan("/bukan-modul-mana-pun"),
                "Alamat di luar daftar harus tetap dipantulkan; kalau tidak, filter kehilangan gunanya");
    }

    @Test
    void aliasGayaReferensiMendaratDiLayarYangBenar() {
        LimsLegacyRedirectController alias = new LimsLegacyRedirectController();

        assertEquals("redirect:/inv", tujuan(alias, "/inventory/dashboard"));
        assertEquals("redirect:/inv/item", tujuan(alias, "/items"));
        assertEquals("redirect:/inv/low-stock", tujuan(alias, "/items/low-stock"));
        assertEquals("redirect:/inv/partner", tujuan(alias, "/items/suppliers"));
        assertEquals("redirect:/inv/rak", tujuan(alias, "/items/racks"));
        assertEquals("redirect:/inv/stock-in", tujuan(alias, "/stock/in"));
        assertEquals("redirect:/inv/stock-out", tujuan(alias, "/stock/out"));
        assertEquals("redirect:/inv", tujuan(alias, "/stock/history")); // menu Transaksi dihapus 29-09
        assertEquals("redirect:/inv/chat", tujuan(alias, "/chat"));
        // Kategori bukan tabel tersendiri pada rancangan LIMS, jadi diantar
        // ke Master Bahan, bukan dibiarkan jadi 404.
        assertEquals("redirect:/inv/item", tujuan(alias, "/items/categories"));
    }

    @Test
    void aliasStockInTidakTertukarDenganStockOut() {
        LimsLegacyRedirectController alias = new LimsLegacyRedirectController();
        assertEquals("redirect:/inv/stock-in", tujuan(alias, "/stock/in"));
        assertEquals("redirect:/inv/stock-out", tujuan(alias, "/stock/out"));
        assertEquals("redirect:/inv", tujuan(alias, "/stock")); // menu Stok & Batch dihapus 29-09
    }

    private String pantulan(String path) throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/lims" + path);
        req.setServletPath(path);
        MockHttpServletResponse res = new MockHttpServletResponse();
        this.filter.doFilter(req, res, new MockFilterChain());
        return res.getRedirectedUrl();
    }

    private static String tujuan(LimsLegacyRedirectController alias, String path) {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/lims" + path);
        req.setContextPath("/lims");
        return alias.aliasGayaReferensi(req);
    }
}
