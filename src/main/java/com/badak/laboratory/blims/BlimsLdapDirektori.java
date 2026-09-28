package com.badak.laboratory.blims;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.naming.NamingEnumeration;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.SearchControls;
import javax.naming.directory.SearchResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ldap.core.support.LdapContextSource;
import org.springframework.ldap.support.LdapUtils;
import org.springframework.stereotype.Service;

/**
 * Pencarian direktori pegawai dengan konfigurasi LDAP ala TaskMan v2
 * (28 Sep 2026, dipakai pertama untuk disposisi Berita Acara Kerusakan Alat #54).
 *
 * <p>Tiga hal yang membedakannya dari {@code service.LdapService} (yang tetap
 * melayani login dan tidak disentuh):
 * <ul>
 *   <li><b>Failover server</b>: {@code ldap.urls} berisi daftar URL; JNDI mencoba
 *       berurutan, jadi server utama {@code 10.10.1.1} jatuh balik ke
 *       {@code ldap1.badaklng.com} tanpa kode tambahan.</li>
 *   <li><b>Beberapa basis</b>: {@code ldap.search-bases} (bawaan {@code o=users,o=jkt}),
 *       sehingga pegawai Jakarta ikut ditemukan.</li>
 *   <li><b>Pencocokan per kata</b>: "iskandar sobirin" dipecah dan setiap kata
 *       harus cocok di salah satu atribut - nama di direktori ini sering
 *       terbelah ({@code givenName}=Iskandar, {@code sn}=Sobirin).</li>
 * </ul>
 *
 * <p>Bind SELALU anonim (eDirectory Badak mengizinkan baca anonim). Filter hanya
 * memakai atribut yang aman: {@code uid, givenName, sn, mail, badgeUser}.
 * {@code cn} dan kawan-kawannya meracuni filter - satu predikat {@code cn} membuat
 * seluruh hasil nol (lihat catatan panjang di LdapService.searchUsers).
 *
 * <p>Akun jabatan (mis. uid {@code matersupv}) menyimpan jabatan di
 * {@code givenName} dan "(Nama Orang)" di {@code sn}; akun pribadi menyimpan nama
 * depan/belakang dan NIK di {@code badgeUser}. Keduanya dikembalikan, ditandai
 * lewat {@code jenis}.
 */
@Service
public class BlimsLdapDirektori {

    private static final Logger log = LoggerFactory.getLogger(BlimsLdapDirektori.class);

    @Value("${ldap.urls:ldap://10.10.1.1:389,ldap://ldap1.badaklng.com:389}")
    private String urls;

    @Value("${ldap.search-bases:o=users,o=jkt}")
    private String bases;

    private volatile LdapContextSource cs;

    private LdapContextSource cs() {
        LdapContextSource c = this.cs;
        if (c != null) return c;
        synchronized (this) {
            if (this.cs == null) {
                LdapContextSource n = new LdapContextSource();
                n.setUrls(daftar(urls));
                n.setBase("");
                n.setAnonymousReadOnly(true);
                Map<String, Object> env = new HashMap<String, Object>();
                env.put("java.naming.referral", "ignore");
                env.put("com.sun.jndi.ldap.connect.timeout", "3000");
                env.put("com.sun.jndi.ldap.read.timeout", "5000");
                n.setBaseEnvironmentProperties(env);
                n.afterPropertiesSet();
                this.cs = n;
            }
            return this.cs;
        }
    }

    private static String[] daftar(String s) {
        List<String> out = new ArrayList<String>();
        for (String x : (s == null ? "" : s).split("[,\\s]+")) {
            if (!x.trim().isEmpty()) out.add(x.trim());
        }
        return out.toArray(new String[0]);
    }

    /** Escape nilai filter RFC 4515. */
    static String esc(String v) {
        StringBuilder b = new StringBuilder();
        for (char ch : v.toCharArray()) {
            switch (ch) {
                case '\\': b.append("\\5c"); break;
                case '*':  b.append("\\2a"); break;
                case '(':  b.append("\\28"); break;
                case ')':  b.append("\\29"); break;
                case '\0': b.append("\\00"); break;
                default:   b.append(ch);
            }
        }
        return b.toString();
    }

    /** Filter: setiap kata harus cocok di salah satu atribut aman. Diekstrak supaya bisa diuji. */
    static String filterCari(String q) {
        StringBuilder f = new StringBuilder("(&(objectClass=inetOrgPerson)");
        for (String w : q.trim().split("\\s+")) {
            if (w.isEmpty()) continue;
            String k = esc(w);
            f.append("(|(uid=*").append(k).append("*)(givenName=*").append(k)
             .append("*)(sn=*").append(k).append("*)(mail=*").append(k)
             .append("*)(badgeUser=*").append(k).append("*))");
        }
        return f.append(")").toString();
    }

    public List<Map<String, String>> cari(String q, int maks) {
        List<Map<String, String>> out = new ArrayList<Map<String, String>>();
        if (q == null || q.trim().length() < 2) return out;
        return jalankan(filterCari(q), maks);
    }

    /** Satu entri tepat berdasarkan uid - dipakai server untuk memastikan data disposisi. */
    public Map<String, String> cariUid(String uid) {
        if (uid == null || uid.trim().isEmpty()) return null;
        List<Map<String, String>> r = jalankan(
                "(&(objectClass=inetOrgPerson)(uid=" + esc(uid.trim()) + "))", 1);
        return r.isEmpty() ? null : r.get(0);
    }

    private List<Map<String, String>> jalankan(String filter, int maks) {
        List<Map<String, String>> out = new ArrayList<Map<String, String>>();
        Set<String> sudah = new LinkedHashSet<String>();
        DirContext ctx = null;
        try {
            ctx = cs().getReadOnlyContext();
            SearchControls sc = new SearchControls();
            sc.setSearchScope(SearchControls.SUBTREE_SCOPE);
            sc.setCountLimit(Math.max(1, maks));
            sc.setReturningAttributes(new String[]{"uid", "givenName", "sn", "mail", "badgeUser"});
            for (String base : daftar(bases)) {
                if (out.size() >= maks) break;
                try {
                    NamingEnumeration<SearchResult> rs = ctx.search(base, filter, sc);
                    while (rs.hasMore() && out.size() < maks) {
                        Map<String, String> m = baris(rs.next().getAttributes(), base);
                        if (m != null && sudah.add(m.get("uid").toLowerCase(Locale.ROOT))) out.add(m);
                    }
                } catch (javax.naming.SizeLimitExceededException e) {
                    /* batas hasil tercapai - yang sudah terkumpul tetap dipakai */
                } catch (javax.naming.NameNotFoundException e) {
                    log.debug("LDAP basis {} tidak ada", base);
                }
            }
        } catch (Exception e) {
            log.warn("LDAP direktori gagal (urls={}): {}", urls, e.toString());
        } finally {
            LdapUtils.closeContext(ctx);
        }
        return out;
    }

    private static Map<String, String> baris(Attributes a, String base) {
        String uid = attr(a, "uid");
        if (uid.isEmpty()) return null;
        String gn = attr(a, "givenName");
        String sn = attr(a, "sn");
        boolean jabatan = sn.startsWith("(") && sn.endsWith(")");
        String nama = (gn + " " + sn).trim();
        if (nama.isEmpty()) nama = uid;
        String mail = attr(a, "mail");
        Map<String, String> m = new LinkedHashMap<String, String>();
        m.put("uid", uid);
        m.put("nama", nama);
        m.put("email", mail.isEmpty() ? uid + "@badaklng.com" : mail);
        m.put("nik", attr(a, "badgeUser"));
        m.put("jenis", jabatan ? "Akun jabatan" : "Pribadi");
        m.put("basis", base);
        return m;
    }

    private static String attr(Attributes a, String n) {
        try {
            Attribute at = a.get(n);
            return at != null && at.get() != null ? at.get().toString().trim() : "";
        } catch (Exception e) {
            return "";
        }
    }

    /** Untuk halaman diagnosa/uji: URL dan basis yang sedang dipakai. */
    public List<String> konfigurasi() {
        return Arrays.asList("urls=" + urls, "bases=" + bases);
    }
}
