/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.service;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Hashtable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.naming.NamingEnumeration;
import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.InitialDirContext;
import javax.naming.directory.SearchControls;
import javax.naming.directory.SearchResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class LdapService {
    private static final Logger log = LoggerFactory.getLogger(LdapService.class);
    /* Dicatat SEKALI saja: tanpa kredensial akun service, bind jatuh ke anonim dan
       eDirectory tidak mengizinkan anonim membaca entri orang, sehingga pencarian
       pegawai selalu KOSONG tanpa exception apa pun. Tanpa log ini, gejalanya tidak
       bisa dibedakan dari "tidak ada pegawai yang cocok".
       Diagnosa lengkap ada di halaman /blims/laboratory/access/ldap. */
    private static boolean anonimSudahDicatat = false;

    private void catatAnonim(String operasi) {
        if (anonimSudahDicatat) {
            return;
        }
        anonimSudahDicatat = true;
        log.warn("LDAP {}: ldap.service-dn / ldap.service-password kosong, bind dilakukan ANONIM. "
                + "Direktori tidak akan terbaca dan hasil pencarian selalu kosong tanpa error. "
                + "Isi keduanya di labcore/config/secrets.properties lalu restart. "
                + "Diagnosa: /blims/laboratory/access/ldap", operasi);
    }
    @Value(value="${ldap.host:ldap1.badaklng.com}")
    private String ldapHost;
    @Value(value="${ldap.port:389}")
    private int ldapPort;
    @Value(value="${ldap.base-dn:o=users}")
    private String ldapBaseDn;
    @Value(value="${ldap.service-dn:}")
    private String ldapServiceDn;
    @Value(value="${ldap.service-password:}")
    private String ldapServicePassword;
    @Value(value="${ldap.bind-dn-pattern:cn={0},o=users}")
    private String bindDnPattern;

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public List<Map<String, String>> searchUsers(String keyword) {
        ArrayList<Map<String, String>> out = new ArrayList<Map<String, String>>();
        if (keyword == null || keyword.trim().length() < 2) {
            return out;
        }
        Hashtable<String, Object> env = new Hashtable<String, Object>();
        env.put("java.naming.factory.initial", "com.sun.jndi.ldap.LdapCtxFactory");
        env.put("java.naming.provider.url", "ldap://" + this.ldapHost + ":" + this.ldapPort);
        env.put("java.naming.referral", "ignore");
        env.put("com.sun.jndi.ldap.connect.timeout", "3000");
        env.put("com.sun.jndi.ldap.read.timeout", "5000");
        if (this.ldapServiceDn != null && !this.ldapServiceDn.isBlank() && this.ldapServicePassword != null && !this.ldapServicePassword.isBlank()) {
            env.put("java.naming.security.authentication", "simple");
            env.put("java.naming.security.principal", this.ldapServiceDn);
            env.put("java.naming.security.credentials", this.ldapServicePassword);
        } else {
            env.put("java.naming.security.authentication", "none");
            this.catatAnonim("searchUsers");
        }
        InitialDirContext ctx = null;
        try {
            ctx = new InitialDirContext(env);
            String kw = keyword.trim().replace("*", "\\2a").replace("(", "\\28").replace(")", "\\29");
            // Cari lintas atribut termasuk Employee Number (employeeNumber/workforceID),
            // bukan hanya badgeUser — memperbaiki cari-by-Employee-Number yang dulu tidak ketemu.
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
            String filter = "(&(objectClass=inetOrgPerson)(|(sn=*" + kw + "*)(givenName=*" + kw + "*)(mail=*" + kw + "*)(uid=*" + kw + "*)(badgeUser=*" + kw + "*)))";
            SearchControls controls = new SearchControls();
            controls.setSearchScope(2);
            controls.setCountLimit(50L);
            controls.setReturningAttributes(new String[]{"cn", "sn", "givenName", "displayName", "badgeUser", "employeeNumber", "workforceID", "departmentNumber", "uid", "title", "ou", "mail", "telephoneNumber", "mobile"});
            NamingEnumeration<SearchResult> results = ctx.search(this.ldapBaseDn, filter, controls);
            while (results.hasMore()) {
                Attributes a = results.next().getAttributes();
                LinkedHashMap<String, String> m = new LinkedHashMap<String, String>();
                String uid = this.attr(a, "uid", "");
                String gn = this.attr(a, "givenName", "");
                String snv = this.attr(a, "sn", "");
                String name = (gn + " " + snv).trim();
                if (name.isBlank()) {
                    name = this.attr(a, "displayName", this.attr(a, "cn", uid));
                }
                String email = this.attr(a, "mail", uid.isBlank() ? "" : uid + "@badaklng.com");
                m.put("nik", this.attr(a, "badgeUser", this.attr(a, "employeeNumber", this.attr(a, "workforceID", uid))));
                m.put("name", name);
                m.put("dept", this.attr(a, "departmentNumber", this.attr(a, "ou", "")));
                m.put("jabatan", this.attr(a, "title", ""));
                m.put("section", this.attr(a, "ou", ""));
                m.put("email", email);
                m.put("phone", this.attr(a, "telephoneNumber", this.attr(a, "mobile", "")));
                if (name.isBlank()) continue;
                out.add(m);
            }
        }
        catch (NamingException e) {
            log.warn("LDAP searchUsers failed (host={}, base={}, bindDn={}): {}", this.ldapHost, this.ldapBaseDn, this.ldapServiceDn, e.toString());
        }
        finally {
            if (ctx != null) {
                try {
                    ctx.close();
                }
                catch (NamingException namingException) {}
            }
        }
        return out;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public Map<String, String> authenticate(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            return null;
        }
        String bindDn = MessageFormat.format(this.bindDnPattern, username);
        Hashtable<String, Object> env = new Hashtable<String, Object>();
        env.put("java.naming.factory.initial", "com.sun.jndi.ldap.LdapCtxFactory");
        env.put("java.naming.provider.url", "ldap://" + this.ldapHost + ":" + this.ldapPort);
        env.put("java.naming.security.authentication", "simple");
        env.put("java.naming.security.principal", bindDn);
        env.put("java.naming.security.credentials", password);
        env.put("com.sun.jndi.ldap.connect.timeout", "3000");
        env.put("com.sun.jndi.ldap.read.timeout", "5000");
        InitialDirContext ctx = null;
        try {
            ctx = new InitialDirContext(env);
            LinkedHashMap<String, String> m = new LinkedHashMap<String, String>();
            m.put("name", username);
            try {
                /* 'cn' adalah RDN tetapi TIDAK dikembalikan sebagai atribut, jadi
                   (cn=...) cocok nol. Nilai uid sama dengan nilai cn pada
                   direktori ini (dn: cn=itproject -> uid: itproject), sehingga
                   uid dipakai untuk mengambil detail orang yang baru login.
                   Tetap di dalam try/catch: kalau gagal, login tidak terganggu
                   karena yang mengautentikasi adalah bind-nya, bukan pencarian ini. */
                String filter = "(&(objectClass=inetOrgPerson)(uid=" + username + "))";
                SearchControls c = new SearchControls();
                c.setSearchScope(2);
                c.setCountLimit(1L);
                NamingEnumeration<SearchResult> r = ctx.search(this.ldapBaseDn, filter, c);
                if (r.hasMore()) {
                    Attributes a = r.next().getAttributes();
                    String name = this.attr(a, "displayName", this.attr(a, "cn", username));
                    m.put("name", name);
                    m.put("nik", this.attr(a, "employeeNumber", this.attr(a, "uid", "")));
                    m.put("dept", this.attr(a, "departmentNumber", this.attr(a, "ou", "")));
                    m.put("section", this.attr(a, "ou", ""));
                    m.put("jabatan", this.attr(a, "title", ""));
                    m.put("email", this.attr(a, "mail", ""));
                }
            }
            catch (Exception exception) {
                // empty catch block
            }
            LinkedHashMap<String, String> linkedHashMap = m;
            return linkedHashMap;
        }
        catch (NamingException e) {
            log.debug("LDAP authenticate failed for {}: {}", (Object)bindDn, (Object)e.getMessage());
            Map<String, String> map = null;
            return map;
        }
        finally {
            if (ctx != null) {
                try {
                    ctx.close();
                }
                catch (NamingException namingException) {}
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public List<Map<String, String>> fetchAll(int limit) {
        ArrayList<Map<String, String>> out = new ArrayList<Map<String, String>>();
        Hashtable<String, Object> env = new Hashtable<String, Object>();
        env.put("java.naming.factory.initial", "com.sun.jndi.ldap.LdapCtxFactory");
        env.put("java.naming.provider.url", "ldap://" + this.ldapHost + ":" + this.ldapPort);
        env.put("com.sun.jndi.ldap.connect.timeout", "3000");
        env.put("com.sun.jndi.ldap.read.timeout", "8000");
        if (this.ldapServiceDn != null && !this.ldapServiceDn.isBlank()) {
            env.put("java.naming.security.authentication", "simple");
            env.put("java.naming.security.principal", this.ldapServiceDn);
            env.put("java.naming.security.credentials", this.ldapServicePassword == null ? "" : this.ldapServicePassword);
        } else {
            env.put("java.naming.security.authentication", "none");
            this.catatAnonim("fetchAll");
        }
        InitialDirContext ctx = null;
        try {
            ctx = new InitialDirContext(env);
            SearchControls controls = new SearchControls();
            controls.setSearchScope(2);
            controls.setCountLimit(limit > 0 ? (long)limit : 1000L);
            controls.setReturningAttributes(new String[]{"cn", "displayName", "employeeNumber", "departmentNumber", "uid", "title", "ou", "mail"});
            NamingEnumeration<SearchResult> results = ctx.search(this.ldapBaseDn, "(&(objectClass=inetOrgPerson)(cn=*))", controls);
            while (results.hasMore()) {
                Attributes a = results.next().getAttributes();
                String name = this.attr(a, "displayName", this.attr(a, "cn", ""));
                if (name.isBlank()) continue;
                LinkedHashMap<String, String> m = new LinkedHashMap<String, String>();
                m.put("nik", this.attr(a, "employeeNumber", this.attr(a, "uid", "")));
                m.put("name", name);
                m.put("dept", this.attr(a, "departmentNumber", this.attr(a, "ou", "")));
                m.put("jabatan", this.attr(a, "title", ""));
                m.put("section", this.attr(a, "ou", ""));
                m.put("email", this.attr(a, "mail", ""));
                out.add(m);
            }
        }
        catch (Exception e) {
            log.warn("LDAP fetchAll failed (host={}, base={}, bindDn={}): {}", this.ldapHost, this.ldapBaseDn, this.ldapServiceDn, e.toString());
        }
        finally {
            if (ctx != null) {
                try {
                    ctx.close();
                }
                catch (NamingException namingException) {}
            }
        }
        out.sort(Comparator.comparing(x -> x.getOrDefault("name", "")));
        return out;
    }

    private String attr(Attributes attrs, String name, String dflt) {
        try {
            Attribute at = attrs.get(name);
            return at != null && at.get() != null ? at.get().toString() : dflt;
        }
        catch (Exception e) {
            return dflt;
        }
    }
}

