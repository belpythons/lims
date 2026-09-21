package com.badak.laboratory.service;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.naming.NamingEnumeration;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.SearchControls;
import javax.naming.directory.SearchResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ldap.core.ContextSource;
import org.springframework.ldap.support.LdapUtils;
import org.springframework.stereotype.Service;

/**
 * Direktori pegawai eDirectory Badak.
 *
 * Fase B: sebelumnya kelas ini membangun javax.naming.directory.InitialDirContext
 * secara manual (Hashtable env per pemanggilan). Sekarang koneksi (host, port,
 * base DN, kredensial akun service, timeout) sepenuhnya dikonfigurasi lewat
 * spring.ldap.* (lihat application.properties, nilainya dicerminkan dari
 * ldap.host/ldap.port/dst yang sama seperti sebelumnya) dan disediakan oleh
 * ContextSource bawaan spring-boot-starter-data-ldap. Kelas ini hanya
 * menjalankan pencarian & percobaan bind lewat ContextSource itu - filter,
 * atribut yang diminta, dan urutan fallback semuanya PERSIS seperti versi
 * javax.naming sebelumnya, tidak ditulis ulang dari nol.
 *
 * PENCARIAN (searchUsers/fetchAll) SELALU bind ANONIM (spring.ldap.anonymous-
 * read-only=true), terlepas dari ldap.service-dn/ldap.service-password terisi
 * atau tidak. Ini SENGAJA, bukan bawaan default: pelajaran 30 Juli 2026
 * (lihat BlimsLdapStatusController) membuktikan eDirectory ini mengizinkan
 * anonim membaca 977 entri orang asal filternya bersih dari atribut peracun -
 * akun service tidak pernah benar-benar dibutuhkan untuk baca. Memakainya
 * secara kondisional (seperti versi javax.naming sebelumnya: dobel-isi baru
 * dianggap "ada akun service") berisiko mengirim DN admip dengan password
 * kosong ke server (unauthenticated bind, bukan anonymous bind menurut
 * RFC 4513 - banyak server LDAP MENOLAK ini secara default) begitu salah satu
 * dari dua properti itu terisi lebih dulu daripada yang lain - anonim penuh
 * lebih aman dan hasilnya identik. authenticate() TIDAK terpengaruh: itu bind
 * langsung sebagai DN pengguna yang login, lewat ContextSource.getContext(...)
 * eksplisit, bukan lewat getReadOnlyContext(). Diagnosa lengkap ada di halaman
 * /blims/laboratory/access/ldap.
 */
@Service
public class LdapService {

    private static final Logger log = LoggerFactory.getLogger(LdapService.class);

    /* Dicatat SEKALI saja, murni informasional: akun service (ldap.service-dn/
       ldap.service-password) tidak dipakai untuk baca (lihat Javadoc kelas) -
       kalau kosong, itu BUKAN penyebab pencarian gagal/kosong. */
    private static boolean anonimSudahDicatat = false;

    private void catatAnonim(String operasi) {
        if (anonimSudahDicatat) {
            return;
        }
        anonimSudahDicatat = true;
        log.info("LDAP {}: ldap.service-dn/ldap.service-password belum diisi. Pencarian tetap "
                + "berjalan bind anonim (sengaja, lihat Javadoc LdapService) - bukan indikasi "
                + "kegagalan. Diagnosa: /blims/laboratory/access/ldap", operasi);
    }

    @Value("${ldap.base-dn:o=users}")
    private String ldapBaseDn;
    @Value("${ldap.service-dn:}")
    private String ldapServiceDn;
    @Value("${ldap.service-password:}")
    private String ldapServicePassword;
    @Value("${ldap.bind-dn-pattern:cn={0},o=users}")
    private String bindDnPattern;

    private final ContextSource contextSource;

    public LdapService(ContextSource contextSource) {
        this.contextSource = contextSource;
    }

    private boolean adaAkunService() {
        return ldapServiceDn != null && !ldapServiceDn.trim().isEmpty()
                && ldapServicePassword != null && !ldapServicePassword.trim().isEmpty();
    }

    public List<Map<String, String>> searchUsers(String keyword) {
        List<Map<String, String>> out = new ArrayList<>();
        if (keyword == null || keyword.trim().length() < 2) {
            return out;
        }
        if (!adaAkunService()) {
            catatAnonim("searchUsers");
        }
        DirContext ctx = null;
        try {
            ctx = contextSource.getReadOnlyContext();
            String kw = keyword.trim().replace("*", "\\2a").replace("(", "\\28").replace(")", "\\29");
            // Cari lintas atribut termasuk Employee Number (employeeNumber/workforceID),
            // bukan hanya badgeUser - memperbaiki cari-by-Employee-Number yang dulu tidak ketemu.
            /* ATRIBUT YANG MERACUNI FILTER (jangan dimasukkan ke OR ini):
                 cn, displayName, title, ou, employeeNumber, workforceID,
                 departmentNumber.
               Pada eDirectory ini, satu saja predikat atas atribut tersebut
               membuat SELURUH pencarian mengembalikan nol entri -- bukan hanya
               cabang itu yang diabaikan. Terbukti:
                 (|(sn=*arya*))              -> 10 entri
                 (|(sn=*arya*)(cn=*arya*))   ->  0 entri
               Yang aman: sn, givenName, mail, uid, badgeUser. Nama lengkap
               karyawan ada di 'sn', jadi pencarian nama tetap tepat. */
            String filter = "(&(objectClass=inetOrgPerson)(|(sn=*" + kw + "*)(givenName=*" + kw
                    + "*)(mail=*" + kw + "*)(uid=*" + kw + "*)(badgeUser=*" + kw + "*)))";
            SearchControls controls = new SearchControls();
            controls.setSearchScope(SearchControls.SUBTREE_SCOPE);
            controls.setCountLimit(50L);
            controls.setReturningAttributes(new String[]{"cn", "sn", "givenName", "displayName",
                    "badgeUser", "employeeNumber", "workforceID", "departmentNumber", "uid", "title",
                    "ou", "mail", "telephoneNumber", "mobile"});
            // "" bukan ldapBaseDn: ContextSource sudah dikonfigurasi dengan spring.ldap.base
            // (lihat application.properties), jadi DirContext yang dikembalikan sudah "berakar"
            // di ldapBaseDn -- mengirim ldapBaseDn lagi di sini berarti mencari ldapBaseDn DI
            // DALAM ldapBaseDn dan gagal dengan NameNotFoundException.
            NamingEnumeration<SearchResult> results = ctx.search("", filter, controls);
            while (results.hasMore()) {
                Attributes a = results.next().getAttributes();
                String uid = attr(a, "uid", "");
                String gn = attr(a, "givenName", "");
                String snv = attr(a, "sn", "");
                String name = (gn + " " + snv).trim();
                if (name.isEmpty()) {
                    name = attr(a, "displayName", attr(a, "cn", uid));
                }
                if (name.trim().isEmpty()) {
                    continue;
                }
                String email = attr(a, "mail", uid.trim().isEmpty() ? "" : uid + "@badaklng.com");
                Map<String, String> m = new LinkedHashMap<>();
                m.put("nik", attr(a, "badgeUser", attr(a, "employeeNumber", attr(a, "workforceID", uid))));
                m.put("name", name);
                m.put("dept", attr(a, "departmentNumber", attr(a, "ou", "")));
                m.put("jabatan", attr(a, "title", ""));
                m.put("section", attr(a, "ou", ""));
                m.put("email", email);
                m.put("phone", attr(a, "telephoneNumber", attr(a, "mobile", "")));
                out.add(m);
            }
        } catch (Exception e) {
            // ContextSource melempar org.springframework.ldap.NamingException (RuntimeException),
            // sedangkan ctx.search(...) langsung melempar javax.naming.NamingException (checked) --
            // dua hierarki berbeda, ditangkap luas di sini supaya perilakunya tetap "gagal senyap,
            // log peringatan" persis seperti versi javax.naming sebelumnya.
            log.warn("LDAP searchUsers failed (base={}, bindDn={}): {}", ldapBaseDn, ldapServiceDn, e.toString());
        } finally {
            LdapUtils.closeContext(ctx);
        }
        return out;
    }

    public Map<String, String> authenticate(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            return null;
        }
        String bindDn = MessageFormat.format(bindDnPattern, username);
        DirContext ctx = null;
        try {
            // Bind langsung sebagai bindDn/password (bukan search-then-bind): kalau kredensialnya
            // salah, getContext() melempar exception di sini dan authenticate() mengembalikan null.
            ctx = contextSource.getContext(bindDn, password);
            Map<String, String> m = new LinkedHashMap<>();
            m.put("name", username);
            try {
                /* 'cn' adalah RDN tetapi TIDAK dikembalikan sebagai atribut, jadi
                   (cn=...) cocok nol. Nilai uid sama dengan nilai cn pada
                   direktori ini (dn: cn=itproject -> uid: itproject), sehingga
                   uid dipakai untuk mengambil detail orang yang baru login.
                   Tetap di dalam try/catch: kalau gagal, login tidak terganggu
                   karena yang mengautentikasi adalah bind-nya, bukan pencarian ini.
                   Pencarian ini memakai ctx yang SAMA (terikat sebagai pengguna yang
                   baru login, bukan akun service) -- persis seperti versi sebelumnya. */
                String filter = "(&(objectClass=inetOrgPerson)(uid=" + username + "))";
                SearchControls c = new SearchControls();
                c.setSearchScope(SearchControls.SUBTREE_SCOPE);
                c.setCountLimit(1L);
                NamingEnumeration<SearchResult> r = ctx.search("", filter, c);
                if (r.hasMore()) {
                    Attributes a = r.next().getAttributes();
                    String name = attr(a, "displayName", attr(a, "cn", username));
                    m.put("name", name);
                    m.put("nik", attr(a, "employeeNumber", attr(a, "uid", "")));
                    m.put("dept", attr(a, "departmentNumber", attr(a, "ou", "")));
                    m.put("section", attr(a, "ou", ""));
                    m.put("jabatan", attr(a, "title", ""));
                    m.put("email", attr(a, "mail", ""));
                }
            } catch (Exception ignored) {
                // lihat komentar di atas: kegagalan lookup detail tidak menggagalkan login
            }
            return m;
        } catch (Exception e) {
            log.debug("LDAP authenticate failed for {}: {}", bindDn, e.getMessage());
            return null;
        } finally {
            LdapUtils.closeContext(ctx);
        }
    }

    /** Tidak dipakai controller mana pun saat ini (dipertahankan dari versi javax.naming). */
    public List<Map<String, String>> fetchAll(int limit) {
        List<Map<String, String>> out = new ArrayList<>();
        if (!adaAkunService()) {
            catatAnonim("fetchAll");
        }
        DirContext ctx = null;
        try {
            ctx = contextSource.getReadOnlyContext();
            SearchControls controls = new SearchControls();
            controls.setSearchScope(SearchControls.SUBTREE_SCOPE);
            controls.setCountLimit(limit > 0 ? (long) limit : 1000L);
            controls.setReturningAttributes(new String[]{"cn", "displayName", "employeeNumber",
                    "departmentNumber", "uid", "title", "ou", "mail"});
            NamingEnumeration<SearchResult> results = ctx.search("",
                    "(&(objectClass=inetOrgPerson)(cn=*))", controls);
            while (results.hasMore()) {
                Attributes a = results.next().getAttributes();
                String name = attr(a, "displayName", attr(a, "cn", ""));
                if (name.trim().isEmpty()) {
                    continue;
                }
                Map<String, String> m = new LinkedHashMap<>();
                m.put("nik", attr(a, "employeeNumber", attr(a, "uid", "")));
                m.put("name", name);
                m.put("dept", attr(a, "departmentNumber", attr(a, "ou", "")));
                m.put("jabatan", attr(a, "title", ""));
                m.put("section", attr(a, "ou", ""));
                m.put("email", attr(a, "mail", ""));
                out.add(m);
            }
        } catch (Exception e) {
            log.warn("LDAP fetchAll failed (base={}, bindDn={}): {}", ldapBaseDn, ldapServiceDn, e.toString());
        } finally {
            LdapUtils.closeContext(ctx);
        }
        out.sort(Comparator.comparing(x -> x.getOrDefault("name", "")));
        return out;
    }

    private String attr(Attributes attrs, String name, String dflt) {
        try {
            Attribute at = attrs.get(name);
            return at != null && at.get() != null ? at.get().toString() : dflt;
        } catch (Exception e) {
            return dflt;
        }
    }
}
