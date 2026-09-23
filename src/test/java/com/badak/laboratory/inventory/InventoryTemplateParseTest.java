package com.badak.laboratory.inventory;

import static org.junit.jupiter.api.Assertions.fail;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.context.ActiveProfiles;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.exceptions.TemplateInputException;
import org.thymeleaf.spring5.SpringTemplateEngine;

/**
 * Menjaga agar setiap template modul Laboratory Inventory benar-benar bisa
 * di-parse Thymeleaf.
 *
 * <p>Uji ini lahir dari dua cacat yang lolos berturut-turut dan baru ketahuan
 * setelah dipasang di server:
 *
 * <ol>
 *   <li>inv-chat.html merujuk fragment "blims/mnt-layout :: footer" yang tidak
 *       pernah ada;</li>
 *   <li>regex JavaScript pada parseMarkdown memuat urutan "[(" dan ")]", yang di
 *       dalam blok th:inline="javascript" dibaca Thymeleaf sebagai ekspresi lalu
 *       gagal di-parse.</li>
 * </ol>
 *
 * <p>Keduanya tidak terlihat oleh uji unit maupun pemeriksaan kode status HTTP:
 * galatnya baru muncul saat template dirender, dan hanya untuk pengguna yang
 * sudah login. Pengguna pun hanya melihat halaman kosong, karena sebagian
 * respons sudah terkirim sebelum galatnya terjadi.
 *
 * <p>Yang diperiksa HANYA kegagalan parsing. Galat evaluasi karena atribut model
 * tidak tersedia memang wajar di sini dan sengaja diabaikan - konteksnya kosong.
 */
@SpringBootTest
@ActiveProfiles("test")
class InventoryTemplateParseTest {

    @Autowired
    private SpringTemplateEngine templateEngine;

    /**
     * Template modul ini memakai @{...} yang menghasilkan alamat relatif terhadap
     * context-path, dan Thymeleaf menolak memprosesnya tanpa konteks web. Karena
     * itu dipakai konteks tiruan, bukan Context biasa.
     */
    private WebContext konteksWebTiruan() {
        MockServletContext sc = new MockServletContext();
        MockHttpServletRequest req = new MockHttpServletRequest(sc);
        req.setContextPath("/blims");
        return new WebContext(req, new MockHttpServletResponse(), sc);
    }

    @Test
    void seluruhTemplateInventoryBisaDiParse() {
        File dir = new File("src/main/resources/templates/blims");
        // Selain modul inventory, layar folder Uji Profisiensi/Uji Banding ikut
        // diperiksa: keduanya memakai pola blok skrip dan fragment yang sama,
        // jadi rawan cacat sejenis.
        String[] berkas = dir.list((d, n) -> n.endsWith(".html")
                && (n.startsWith("inv-") || n.startsWith("qms-pt-")));
        if (berkas == null || berkas.length == 0) {
            fail("Template yang diperiksa tidak ditemukan di " + dir.getAbsolutePath());
        }
        Arrays.sort(berkas);

        List<String> gagal = new ArrayList<>();
        for (String f : berkas) {
            String nama = "blims/" + f.substring(0, f.length() - ".html".length());
            try {
                this.templateEngine.process(nama, konteksWebTiruan());
            } catch (TemplateInputException e) {
                // TemplateInputException juga membungkus galat evaluasi SpEL
                // karena konteks di sini kosong (mis. "Cannot get list size of
                // null"). Yang dicari hanya kegagalan MEMBACA template: ekspresi
                // yang tidak bisa di-parse, atau fragmen yang tidak ada.
                String pesan = akarPenyebab(e);
                if (pesan != null && (pesan.contains("Could not parse as expression")
                        || pesan.contains("could not be resolved")
                        || pesan.contains("cannot be resolved"))) {
                    gagal.add(nama + " -> " + pesan);
                }
            } catch (RuntimeException e) {
                // Galat lain (atribut model kosong, dll.) bukan urusan uji ini.
            }
        }

        if (!gagal.isEmpty()) {
            fail("Template berikut gagal di-parse Thymeleaf:\n  " + String.join("\n  ", gagal));
        }
    }

    private static String akarPenyebab(Throwable t) {
        Throwable akar = t;
        while (akar.getCause() != null && akar.getCause() != akar) {
            akar = akar.getCause();
        }
        return akar.getMessage();
    }
}
