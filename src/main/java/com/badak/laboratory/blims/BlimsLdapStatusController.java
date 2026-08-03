package com.badak.laboratory.blims;

import com.badak.laboratory.service.LdapService;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.naming.Context;
import javax.naming.NamingEnumeration;
import javax.naming.directory.Attributes;
import javax.naming.directory.InitialDirContext;
import javax.naming.directory.SearchControls;
import javax.naming.directory.SearchResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Diagnosa koneksi LDAP (Administration &rarr; LDAP Directory).
 *
 * KENAPA HALAMAN INI ADA
 * ---------------------
 * Pencarian pegawai (<code>/blims/laboratory/api/employees</code>, dipakai kotak cari
 * personel) memanggil {@link LdapService#searchUsers}. Kalau kredensial akun
 * service LDAP tidak diset, JNDI melakukan bind ANONIM — bind-nya BERHASIL,
 * tetapi eDirectory tidak mengizinkan [Public] membaca entri orang, jadi
 * hasilnya daftar KOSONG **tanpa exception dan tanpa satu baris log pun.**
 * Gejalanya jadi tidak bisa dibedakan dari "memang tidak ada pegawai yang cocok".
 *
 * Halaman ini membuat kegagalan itu kelihatan: menampilkan konfigurasi yang
 * sedang dipakai (tanpa pernah menampilkan password), lalu menjalankan
 * pemeriksaan berlapis — sambung TCP, baca entri basis, bind akun service, dan
 * pencarian contoh — beserta apa yang harus dilakukan bila gagal.
 *
 * Hanya untuk ROLE_ADMIN, dan MURNI BACA: tidak ada yang ditulis ke LDAP
 * maupun ke database.
 */
@Controller
public class BlimsLdapStatusController {

    @Value("${ldap.host:}")        private String host;
    @Value("${ldap.port:389}")     private int port;
    @Value("${ldap.base-dn:}")     private String baseDn;
    @Value("${ldap.service-dn:}")  private String serviceDn;
    @Value("${ldap.service-password:}") private String servicePassword;
    @Value("${ldap.bind-dn-pattern:}")  private String bindPattern;
    @Value("${ldap.search-filter:}")    private String searchFilter;

    private final LdapService ldapService;

    public BlimsLdapStatusController(LdapService ldapService) {
        this.ldapService = ldapService;
    }

    private boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    @GetMapping({"/blims/laboratory/access/ldap"})
    public String status(@RequestParam(required = false) String q,
                         Model model, Authentication auth) {
        if (!isAdmin(auth)) return "redirect:/blims/laboratory";
        model.addAttribute("active", "access-ldap");

        boolean adaDn = !nz(serviceDn).isEmpty();
        boolean adaPw = !nz(servicePassword).isEmpty();

        /* Kesimpulan diambil dari PERCOBAAN NYATA, bukan dari ada/tidaknya
           kredensial akun service.
           Pelajaran 30 Juli 2026: sempat disimpulkan direktori tidak bisa dibaca
           hanya karena service-dn/password kosong. Itu KELIRU — bind anonim bisa
           membaca 977 entri; yang membuat hasil nol adalah filter yang memuat
           atribut peracun (cn, displayName, title, ou, employeeNumber,
           workforceID, departmentNumber). Akun service TIDAK dibutuhkan untuk
           membaca direktori di sini. */
        int probe = -1;
        try {
            probe = hitung(adaDn && adaPw ? serviceDn : null, adaDn && adaPw ? servicePassword : null, 5);
        } catch (Exception e) {
            probe = -1;
        }
        boolean bisaBacaNyata = probe > 0;
        boolean bisaBaca = bisaBacaNyata;
        model.addAttribute("probe", probe);
        model.addAttribute("pakaiAkunService", adaDn && adaPw);

        Map<String, String> cfg = new LinkedHashMap<>();
        cfg.put("Host", nz(host).isEmpty() ? "(belum diset)" : host + ":" + port);
        cfg.put("Base DN", tampil(baseDn));
        cfg.put("Pola bind login", tampil(bindPattern));
        cfg.put("Filter pencarian", tampil(searchFilter));
        cfg.put("DN akun service", adaDn ? serviceDn : "(KOSONG — perlu diisi)");
        cfg.put("Password akun service", adaPw
                ? "(terisi, " + servicePassword.length() + " karakter — tidak ditampilkan)"
                : "(KOSONG — perlu diisi)");
        model.addAttribute("cfg", cfg);
        model.addAttribute("bisaBaca", bisaBaca);

        List<Map<String, String>> uji = new ArrayList<>();

        /* 1. sambungan TCP */
        long t0 = System.currentTimeMillis();
        String detil;
        boolean ok;
        try (java.net.Socket s = new java.net.Socket()) {
            s.connect(new java.net.InetSocketAddress(host, port), 4000);
            ok = true;
            detil = "Tersambung dalam " + (System.currentTimeMillis() - t0) + " ms.";
        } catch (Exception e) {
            ok = false;
            detil = "Tidak bisa menyambung: " + e.getClass().getSimpleName() + " — " + e.getMessage();
        }
        uji.add(hasil("1. Sambungan ke server LDAP", ok, detil,
                ok ? "" : "Periksa jaringan/firewall ke " + host + ":" + port + "."));
        boolean tersambung = ok;

        /* 2. baca entri basis secara anonim */
        boolean anonBaca = false;
        if (tersambung) {
            try {
                InitialDirContext ctx = ctx(null, null);
                SearchControls c = new SearchControls();
                c.setSearchScope(SearchControls.OBJECT_SCOPE);
                c.setCountLimit(1L);
                NamingEnumeration<SearchResult> r = ctx.search(baseDn, "(objectClass=*)", c);
                anonBaca = r.hasMore();
                ctx.close();
                detil = anonBaca
                        ? "Entri basis " + baseDn + " terbaca — jadi Base DN-nya benar."
                        : "Entri basis tidak terbaca.";
            } catch (Exception e) {
                detil = "Gagal: " + e.getMessage();
            }
            uji.add(hasil("2. Base DN terbaca (bind anonim)", anonBaca, detil,
                    anonBaca ? "" : "Base DN mungkin salah, atau anonim tidak boleh membacanya."));
        }

        /* 3. berapa entri orang yang terbaca ANONIM — biasanya 0 di eDirectory */
        int anonEntri = -1;
        if (tersambung) {
            try {
                anonEntri = hitung(null, null, 50);
                detil = anonEntri + " entri orang terbaca tanpa login.";
            } catch (Exception e) {
                detil = "Gagal: " + e.getMessage();
            }
            uji.add(hasil("3. Baca direktori tanpa login (anonim)", anonEntri > 0, detil,
                    anonEntri > 0 ? ""
                            : "Kalau nol, periksa FILTER-nya lebih dulu (bukan kredensial): "
                            + "filter yang memuat cn/displayName/title/ou/employeeNumber/"
                            + "workforceID/departmentNumber membuat seluruh pencarian nol pada "
                            + "eDirectory ini. Pakai sn/givenName/mail/uid."));
        }

        /* 4. bind akun service + pencarian */
        if (!adaDn || !adaPw) {
            uji.add(hasil("4. Bind akun service", false,
                    (!adaDn && !adaPw) ? "DN dan password akun service dua-duanya kosong."
                            : (!adaDn ? "DN akun service kosong (password sudah ada)."
                                      : "Password akun service kosong (DN sudah ada)."),
                    "Isi ldap.service-dn dan ldap.service-password di "
                    + "labcore/config/secrets.properties, lalu restart aplikasi. "
                    + "Selama salah satu kosong, LdapService jatuh ke bind anonim dan "
                    + "pencarian pegawai SELALU kosong."));
        } else if (tersambung) {
            int n = -1;
            try {
                InitialDirContext ctx = ctx(serviceDn, servicePassword);
                ctx.close();
                n = hitung(serviceDn, servicePassword, 50);
                detil = "Bind sebagai " + serviceDn + " berhasil, " + n + " entri terbaca (dibatasi 50).";
            } catch (Exception e) {
                detil = "Bind/pencarian gagal: " + e.getMessage();
            }
            uji.add(hasil("4. Bind akun service + pencarian", n > 0, detil,
                    n > 0 ? "" : "Pastikan DN & password benar dan akun itu punya hak baca di " + baseDn + "."));
        }

        /* 5. jalur yang benar-benar dipakai aplikasi */
        List<Map<String, String>> contoh = new ArrayList<>();
        String kw = nz(q);
        if (!kw.isEmpty()) {
            try {
                contoh = ldapService.searchUsers(kw);
            } catch (Exception e) {
                model.addAttribute("err", "Pencarian gagal: " + e.getMessage());
            }
            uji.add(hasil("5. LdapService.searchUsers(\"" + kw + "\")", !contoh.isEmpty(),
                    contoh.size() + " hasil — inilah yang dipakai kotak cari personel.",
                    contoh.isEmpty() ? "Kosong selama pemeriksaan nomor 4 belum hijau." : ""));
        }
        model.addAttribute("uji", uji);
        model.addAttribute("contoh", contoh);
        model.addAttribute("q", kw);
        return "blims/access-ldap";
    }

    /* ---------------- util ---------------- */

    private InitialDirContext ctx(String dn, String pw) throws Exception {
        Hashtable<String, Object> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.ldap.LdapCtxFactory");
        env.put(Context.PROVIDER_URL, "ldap://" + host + ":" + port);
        env.put(Context.REFERRAL, "ignore");
        env.put("com.sun.jndi.ldap.connect.timeout", "4000");
        env.put("com.sun.jndi.ldap.read.timeout", "8000");
        if (dn != null && !dn.isBlank() && pw != null && !pw.isEmpty()) {
            env.put(Context.SECURITY_AUTHENTICATION, "simple");
            env.put(Context.SECURITY_PRINCIPAL, dn);
            env.put(Context.SECURITY_CREDENTIALS, pw);
        } else {
            env.put(Context.SECURITY_AUTHENTICATION, "none");
        }
        return new InitialDirContext(env);
    }

    /** hitung entri orang yang terbaca; tidak mengambil atribut apa pun */
    private int hitung(String dn, String pw, int limit) throws Exception {
        InitialDirContext ctx = ctx(dn, pw);
        try {
            SearchControls c = new SearchControls();
            c.setSearchScope(SearchControls.SUBTREE_SCOPE);
            c.setCountLimit(limit);
            c.setReturningAttributes(new String[]{"cn"});
            String f = nz(searchFilter).isEmpty() ? "(&(objectClass=inetOrgPerson)(cn=*))" : searchFilter;
            NamingEnumeration<SearchResult> r = ctx.search(baseDn, f, c);
            int n = 0;
            try {
                while (r.hasMore()) { Attributes ignored = r.next().getAttributes(); n++; }
            } catch (javax.naming.SizeLimitExceededException batas) {
                /* WAJAR, bukan kegagalan: JNDI melempar ini begitu countLimit
                   tercapai padahal masih ada entri lain. Jumlah yang sudah
                   terkumpul tetap sah -- artinya "minimal n entri terbaca".
                   Kalau ini ikut dianggap error, direktori yang sehat justru
                   terbaca sebagai nol (pernah terjadi). */
                return n;
            }
            return n;
        } finally {
            try { ctx.close(); } catch (Exception ignored) { }
        }
    }

    private static Map<String, String> hasil(String nama, boolean ok, String detil, String saran) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("nama", nama);
        m.put("ok", ok ? "Y" : "N");
        m.put("detil", nz(detil));
        m.put("saran", nz(saran));
        return m;
    }

    private static String tampil(String s) { return nz(s).isEmpty() ? "(belum diset)" : s.trim(); }
    private static String nz(String s) { return s == null ? "" : s.trim(); }
}
