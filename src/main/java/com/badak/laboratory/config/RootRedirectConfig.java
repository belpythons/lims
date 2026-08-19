package com.badak.laboratory.config;

import java.io.IOException;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.embedded.tomcat.TomcatWebServer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Mengalihkan akar server ("/") ke context-path aplikasi ("/blims/").
 *
 * Sejak Fase C, server.servlet.context-path = /blims, jadi Tomcat tidak punya
 * konteks apa pun yang cocok dengan "/" dan membalas 404 untuk
 * http://host:8103/ maupun tautan lama semacam /login atau /laboratory/...
 * Kelas ini mendaftarkan satu konteks ROOT tambahan yang isinya cuma satu
 * servlet pengalih, sehingga URL lama tetap sampai ke tujuannya.
 *
 * Catatan penerapan:
 *
 * - Pengalihan TIDAK bisa dikerjakan @Controller, Filter, atau interceptor:
 *   request ke "/" tidak pernah masuk ke konteks aplikasi, jadi tidak pernah
 *   menyentuh DispatcherServlet. Harus di tingkat konteks Tomcat.
 *
 * - Hanya berlaku saat aplikasi dijalankan dengan Tomcat embedded
 *   (java -jar, seperti instance 8103). Kalau war-nya di-deploy ke WebLogic,
 *   kelas org.apache.catalina.* tidak ada sehingga @ConditionalOnClass membuat
 *   kelas ini tidak pernah dimuat -- di sana context root memang disediakan
 *   oleh server aplikasi lewat weblogic.xml, bukan oleh kode.
 *
 * - Bisa dimatikan dengan blims.root-redirect.enabled=false.
 */
@Configuration
@ConditionalOnClass(name = "org.apache.catalina.startup.Tomcat")
@ConditionalOnProperty(name = "blims.root-redirect.enabled", havingValue = "true", matchIfMissing = true)
public class RootRedirectConfig {

    private final String contextPath;

    public RootRedirectConfig(@Value("${server.servlet.context-path:}") String contextPath) {
        String c = contextPath == null ? "" : contextPath.trim();
        while (c.endsWith("/")) {
            c = c.substring(0, c.length() - 1);
        }
        this.contextPath = c;
    }

    @Bean
    public TomcatServletWebServerFactory servletWebServerFactory() {
        final String target = this.contextPath;
        return new TomcatServletWebServerFactory() {

            @Override
            protected TomcatWebServer getTomcatWebServer(Tomcat tomcat) {
                // Tanpa context-path (deploy di akar) tidak ada yang perlu dialihkan,
                // dan menambah konteks "" akan bentrok dengan konteks aplikasi.
                if (!target.isEmpty()) {
                    // docBase wajib menunjuk direktori yang ada; konteks ini tidak
                    // pernah menyajikan berkas, jadi direktori sementara sudah cukup.
                    Context root = tomcat.addContext("", createTempDir("blims-root").getAbsolutePath());
                    Tomcat.addServlet(root, "blimsRootRedirect", new RedirectServlet(target));
                    root.addServletMappingDecoded("/*", "blimsRootRedirect");
                }
                return super.getTomcatWebServer(tomcat);
            }
        };
    }

    /**
     * Meneruskan seluruh sisa path dan query string, bukan cuma melempar ke
     * halaman depan: /login jadi /blims/login, /laboratory/register jadi
     * /blims/laboratory/register, sehingga bookmark lama tetap hidup.
     */
    private static final class RedirectServlet extends HttpServlet {

        private static final long serialVersionUID = 1L;

        private final String contextPath;

        RedirectServlet(String contextPath) {
            this.contextPath = contextPath;
        }

        @Override
        protected void service(HttpServletRequest req, HttpServletResponse res) throws IOException {
            String uri = req.getRequestURI();
            if (uri == null || uri.isEmpty()) {
                uri = "/";
            }
            // Jaring pengaman: kalau entah bagaimana request yang sudah berawalan
            // context-path sampai ke sini, jangan dialihkan lagi -- itu putaran
            // tanpa henti. Lebih baik 404 jujur daripada browser berputar.
            if (uri.equals(this.contextPath) || uri.startsWith(this.contextPath + "/")) {
                res.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            String query = req.getQueryString();
            String tujuan = this.contextPath + uri + (query != null && !query.isEmpty() ? "?" + query : "");

            // 302 mengubah POST jadi GET dan membuang body-nya, jadi form lama yang
            // masih menembak tanpa awalan /blims akan sampai dengan tangan kosong.
            // 307 mempertahankan method beserta body. Untuk GET/HEAD tetap 302 supaya
            // perilakunya sama seperti pengalihan biasa.
            //
            // Keduanya sementara, bukan permanen (301/308): context-path masih bisa
            // berubah saat pindah ke WebLogic, dan pengalihan permanen tersimpan di
            // cache browser sehingga sulit ditarik kembali.
            String method = req.getMethod();
            boolean tanpaBody = "GET".equals(method) || "HEAD".equals(method);
            res.setStatus(tanpaBody ? HttpServletResponse.SC_FOUND : 307);
            res.setHeader("Location", res.encodeRedirectURL(tujuan));
        }
    }
}
