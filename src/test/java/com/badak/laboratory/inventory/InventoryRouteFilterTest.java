package com.badak.laboratory.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badak.laboratory.blims.BlimsLegacyRedirectController;
import com.badak.laboratory.blims.BlimsOnlyFilter;
import javax.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Menjaga agar modul Laboratory Inventory tetap bisa dibuka.
 *
 * <p>B-LIMS berjalan dengan app.blims-only, sehingga seluruh alamat disaring
 * BlimsOnlyFilter berdasarkan daftar awalan. Saat modul ini dipindahkan dari
 * /inv ke alamat aplikasi referensi (/inventory, /items, /stock, /chat),
 * awalan-awalan itu harus ikut didaftarkan - kalau terlewat, seluruh layar
 * modul memantul ke halaman depan tanpa pesan galat apa pun, dan penyebabnya
 * tidak kelihatan dari log.
 */
class InventoryRouteFilterTest {

    private final BlimsOnlyFilter filter = new BlimsOnlyFilter();

    private static final String[] ALAMAT_MODUL = {
        "/inventory/dashboard",
        "/items", "/items/add", "/items/edit/1", "/items/view/1",
        "/items/low-stock", "/items/categories", "/items/racks", "/items/suppliers",
        "/stock/in", "/stock/out", "/stock/history", "/stock/api/item-by-barcode",
        "/reports", "/reports/low-stock", "/reports/stock-movement",
        "/chat", "/chat/send"
    };

    @Test
    void seluruhAlamatModulInventoryDiloloskanFilter() throws Exception {
        for (String path : ALAMAT_MODUL) {
            MockHttpServletRequest req = new MockHttpServletRequest("GET", "/blims" + path);
            req.setServletPath(path);
            MockHttpServletResponse res = new MockHttpServletResponse();
            FilterChain chain = new MockFilterChain();

            this.filter.doFilter(req, res, chain);

            assertNull(res.getRedirectedUrl(),
                    "Alamat " + path + " seharusnya lolos filter, bukan dipantulkan ke halaman depan");
            assertEquals(200, res.getStatus(), "Alamat " + path + " tidak boleh dipantulkan");
        }
    }

    @Test
    void alamatDiLuarModulTetapDipantulkan() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/blims/bukan-modul-mana-pun");
        req.setServletPath("/bukan-modul-mana-pun");
        MockHttpServletResponse res = new MockHttpServletResponse();

        this.filter.doFilter(req, res, new MockFilterChain());

        assertNotNull(res.getRedirectedUrl(),
                "Alamat di luar daftar harus tetap dipantulkan; kalau tidak, filter kehilangan gunanya");
    }

    @Test
    void alamatLamaInvDiantarKeAlamatBaru() {
        BlimsLegacyRedirectController redirect = new BlimsLegacyRedirectController();

        assertEquals("redirect:/inventory/dashboard", tujuan(redirect, "/inv"));
        assertEquals("redirect:/stock/in", tujuan(redirect, "/inv/stock-in"));
        assertEquals("redirect:/stock/out", tujuan(redirect, "/inv/stock-out"));
        assertEquals("redirect:/stock/history", tujuan(redirect, "/inv/trx"));
        assertEquals("redirect:/items/low-stock", tujuan(redirect, "/inv/low-stock"));
        assertEquals("redirect:/items/suppliers", tujuan(redirect, "/inv/partner"));
        assertEquals("redirect:/items/racks", tujuan(redirect, "/inv/rak"));
        assertEquals("redirect:/chat", tujuan(redirect, "/inv/chat"));
        // Id pada skema lama tidak menunjuk barang yang sama di skema baru,
        // jadi detail bahan lama sengaja diantar ke daftar barang.
        assertEquals("redirect:/items", tujuan(redirect, "/inv/item/42"));
    }

    @Test
    void alamatStockInTidakTertangkapSebagaiStockOut() {
        BlimsLegacyRedirectController redirect = new BlimsLegacyRedirectController();
        assertTrue(tujuan(redirect, "/inv/stock-in").endsWith("/stock/in"));
        assertTrue(tujuan(redirect, "/inv/stock").endsWith("/items"));
    }

    private static String tujuan(BlimsLegacyRedirectController redirect, String path) {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/blims" + path);
        req.setContextPath("/blims");
        return redirect.alamatInventoryLama(req);
    }
}
