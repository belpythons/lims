package com.badak.laboratory.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Jembatan RBAC - menghidupkan tabel platform (app_*) di database aplikasi ini.
 *
 * Dua pekerjaan, keduanya idempoten (cek-dulu-baru-insert), aman dijalankan pada
 * setiap boot:
 *
 * 1. SEED STRUKTUR: halaman admin platform (app_page), menu Administration
 *    (app_menu), katalog (PAGE_ACTION / BOOL / JOB_SCHEDULE), dan parameter
 *    dasar. Ini murni struktur - TIDAK ada data laboratorium yang dikarang.
 *
 * 2. SINKRON PENGGUNA: menyalin users/roles/user_roles milik aplikasi ke
 *    app_user/app_role/app_user_role. users tetap SUMBER KEBENARAN untuk
 *    login (autentikasi tidak berubah); salinannya di app_user hanya untuk
 *    PageAccessGuard dan layar admin platform. Sinkron berjalan satu arah
 *    (users -> app_user) supaya tidak pernah mengubah data login.
 *
 * Catatan SQL: semua upsert ditulis portabel - SELECT COUNT dulu, baru INSERT
 * atau UPDATE - bukan `MERGE ... KEY` khas H2. Database aplikasi saat ini H2,
 * tetapi standar perusahaan memakai Oracle; SQL di sini sah di keduanya
 * sehingga pemindahan database tidak menyentuh berkas ini.
 *
 * Hanya role ADMIN yang diberi hibah penuh atas halaman admin - mencerminkan
 * aturan lama "/admin/** hasRole ADMIN" yang juga tetap berlaku di
 * SecurityConfig sebagai lapisan kedua.
 */
@Component
public class PlatformRbacBridge {

    private static final Logger log = LoggerFactory.getLogger(PlatformRbacBridge.class);

    private static final String ALL_ACTIONS = ",READ,CREATE,UPDATE,DELETE,ADD,REMOVE,SUBMIT,";

    /** {page_id, page_name, page_url, page_desc} - sama dengan seed resmi platform. */
    private static final String[][] ADMIN_PAGES = {
            {"1", "User Management", "/admin/user", "View user list"},
            {"2", "User Form", "/admin/user/form", "Create / edit / delete users"},
            {"3", "Role Management", "/admin/role", "View role list"},
            {"4", "Role Form", "/admin/role/form", "Create / edit / delete roles"},
            {"5", "Page Management", "/admin/page", "View page list"},
            {"6", "Page Form", "/admin/page/form", "Create / edit / delete pages"},
            {"7", "Menu Management", "/admin/menu", "View menu list"},
            {"8", "Menu Form", "/admin/menu/form", "Create / edit / delete menus"},
            {"9", "Activity Log", "/admin/log", "View activity log"},
            {"10", "Parameters", "/admin/parameter", "View parameter list"},
            {"11", "Parameter Form", "/admin/parameter/form", "Edit parameters"},
            {"12", "Catalog Management", "/admin/cat", "View catalog list"},
            {"13", "Catalog Form", "/admin/cat/form", "Create / edit / delete catalog entries"},
            {"14", "Error Log", "/admin/error", "View captured application errors"},
            {"15", "Job Management", "/admin/job", "View scheduled job list"},
            {"16", "Job Form", "/admin/job/form", "Create / edit / delete scheduled jobs"},
            {"17", "Scheduler Monitor", "/admin/scheduler", "Monitor and start/stop Quartz schedulers"},
            {"18", "Mail Log", "/admin/mail", "View outbound email queue and delivery status"},
            {"19", "Media Center (CMS)", "/media", "Kelola berita, laporan tahunan, dan foto konten"},
    };

    /** {menu_id, menu_name, page_id|null, icon, order, parent|null} - pohon Administration platform. */
    private static final String[][] ADMIN_MENUS = {
            {"1", "Administration", null, "bi-gear-wide-connected", "10", null},
            {"2", "System Adm.", null, "bi-sliders", "10", "1"},
            {"3", "User Management", "1", "bi-people-fill", "10", "2"},
            {"4", "Role Management", "3", "bi-shield-check", "20", "2"},
            {"5", "Page Management", "5", "bi-file-earmark", "30", "2"},
            {"6", "Menu Management", "7", "bi-layout-sidebar", "40", "2"},
            {"7", "Activity Log", "9", "bi-journal-text", "50", "2"},
            {"8", "Parameters", "10", "bi-sliders2", "60", "2"},
            {"9", "Catalog", "12", "bi-tags-fill", "70", "2"},
            {"10", "Error Log", "14", "bi-bug-fill", "80", "2"},
            {"11", "Job Management", "15", "bi-clock-history", "90", "2"},
            {"12", "Scheduler Monitor", "17", "bi-stopwatch", "100", "2"},
            {"13", "Mail Log", "18", "bi-envelope-paper", "110", "2"},
            {"20", "Content Management (CMS)", null, "bi-collection-play", "20", null},
            {"21", "Media Center", "19", "bi-images", "10", "20"},
    };

    private final JdbcTemplate jdbc;

    /**
     * DataSource-nya diminta dengan nama, BUKAN JdbcTemplate menurut tipe.
     *
     * Aplikasi ini punya dua DataSource: "dataSource" (H2, data aplikasi) dan
     * "hrDataSource" (Oracle HR, hanya baca). Menyuntik JdbcTemplate menurut
     * tipe pernah menyambungkan jembatan ini ke Oracle HR - semua SQL app_* di
     * bawah dijalankan di database HR dan gagal dengan ORA-00942. Penyebutan
     * nama di sini membuat sambungan tidak bisa salah lagi, terlepas dari bean
     * JdbcTemplate mana yang kebetulan @Primary.
     */
    /**
     * Diminta lewat ObjectProvider, BUKAN disuntik langsung.
     *
     * RequestMappingHandlerMapping dibuat oleh konfigurasi Spring MVC, yang juga
     * membutuhkan WebMvcConfig -> PageAccessInterceptor -> kelas ini. Menyuntiknya
     * langsung membentuk lingkaran dan aplikasi menolak boot
     * ("Relying upon circular references is discouraged"). ObjectProvider hanya
     * pegangan; bean-nya baru diambil di dalam run(), yaitu setelah seluruh
     * konteks selesai dibangun.
     */
    private final ObjectProvider<RequestMappingHandlerMapping> handlerMappingProvider;

    public PlatformRbacBridge(@Qualifier("dataSource") DataSource dataSource,
            ObjectProvider<RequestMappingHandlerMapping> handlerMappingProvider) {
        this.jdbc = new JdbcTemplate(dataSource);
        this.handlerMappingProvider = handlerMappingProvider;
    }

    /**
     * Dijalankan pada ApplicationReadyEvent, BUKAN sebagai ApplicationRunner.
     *
     * DataInitializer -- yang menyemai tabel users/roles -- adalah CommandLineRunner
     * tanpa @Order, jadi urutannya paling belakang. Ketika jembatan ini masih
     * ApplicationRunner @Order(50), ia berjalan LEBIH DULU: pada database yang
     * benar-benar baru, app_role masih kosong sehingga role ADMIN tidak pernah
     * dapat hibah layar admin, dan /admin/** membalas 403 sampai aplikasi
     * di-restart sekali lagi. ApplicationReadyEvent terbit setelah SEMUA runner
     * selesai, jadi tabel sumbernya dijamin sudah terisi.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void bootstrap() {
        try {
            migratePageUrlPrefix();
            cleanupDeletedItems();
            migrateMediaCenterMenuAndPage();
            seedParameters();
            seedCatalogs();
            seedAdminPages();
            seedAdminMenus();
            syncRoles();
            syncUsers();
            grantAdmin();
            registerModulePages();
            advanceSequences();
            log.info("[PlatformRbacBridge] selesai: {} app_user, {} app_role, {} app_page",
                    count("app_user"), count("app_role"), count("app_page"));
        } catch (Exception e) {
            // Jangan blokir boot: tanpa jembatan ini aplikasi tetap berjalan persis
            // seperti sebelum platform dipasang (semua pengecekan lama masih ada).
            log.error("[PlatformRbacBridge] gagal - aplikasi lanjut tanpa sinkron RBAC", e);
        }
    }

    private void cleanupDeletedItems() {
        try {
            int n = jdbc.update("DELETE FROM blims_master_item WHERE id = 263 OR parent_id = 263");
            if (n > 0) {
                log.info("[PlatformRbacBridge] Deleted {} rows for item ID 263", n);
            }
        } catch (Exception e) {
            log.warn("[PlatformRbacBridge] cleanupDeletedItems: {}", e.getMessage());
        }
    }

    private void migrateMediaCenterMenuAndPage() {
        try {
            // 1. Pastikan page_id 19 ada dan memiliki URL /media
            if (!exists("SELECT COUNT(*) FROM app_page WHERE page_id = 19")) {
                jdbc.update("INSERT INTO app_page (page_id, page_name, page_url, page_desc, active_flag, "
                        + "created_by, created_date) VALUES (19, 'Media Center (CMS)', '/media', "
                        + "'Kelola berita, laporan tahunan, dan foto konten', 'Y', 'system', CURRENT_TIMESTAMP)");
                log.info("[PlatformRbacBridge] Didaftarkan app_page 19 -> /media");
            } else {
                jdbc.update("UPDATE app_page SET page_name = 'Media Center (CMS)', page_url = '/media', "
                        + "page_desc = 'Kelola berita, laporan tahunan, dan foto konten', active_flag = 'Y' "
                        + "WHERE page_id = 19");
            }

            // Hapus duplikat /media jika pernah terdaftar di page_id lain (selain 19)
            List<Long> otherMediaIds = jdbc.queryForList(
                    "SELECT page_id FROM app_page WHERE page_url = '/media' AND page_id != 19", Long.class);
            for (Long oid : otherMediaIds) {
                jdbc.update("UPDATE app_menu SET page_id = 19 WHERE page_id = ?", oid);
                jdbc.update("DELETE FROM app_role_page WHERE page_id = ?", oid);
                jdbc.update("DELETE FROM app_page WHERE page_id = ?", oid);
            }

            // 2. Pastikan menu_id 20 (parent CMS) ada terlebih dahulu sebelum mereferensikan parent_menu_id = 20
            if (!exists("SELECT COUNT(*) FROM app_menu WHERE menu_id = 20")) {
                jdbc.update("INSERT INTO app_menu (menu_id, menu_name, page_id, menu_icon, menu_order, "
                        + "active_flag, parent_menu_id, created_by, created_date) "
                        + "VALUES (20, 'Content Management (CMS)', null, 'bi-collection-play', 20, 'Y', null, 'system', CURRENT_TIMESTAMP)");
            } else {
                jdbc.update("UPDATE app_menu SET menu_name = 'Content Management (CMS)', menu_icon = 'bi-collection-play', "
                        + "active_flag = 'Y' WHERE menu_id = 20");
            }

            // 3. Pastikan menu_id 21 mengarah ke page_id 19 di bawah menu_id 20
            if (exists("SELECT COUNT(*) FROM app_menu WHERE menu_id = 21")) {
                jdbc.update("UPDATE app_menu SET page_id = 19, menu_name = 'Media Center', menu_icon = 'bi-images', "
                        + "active_flag = 'Y', parent_menu_id = 20 WHERE menu_id = 21");
            } else {
                jdbc.update("INSERT INTO app_menu (menu_id, menu_name, page_id, menu_icon, menu_order, "
                        + "active_flag, parent_menu_id, created_by, created_date) "
                        + "VALUES (21, 'Media Center', 19, 'bi-images', 10, 'Y', 20, 'system', CURRENT_TIMESTAMP)");
            }

            // 4. Beri akses ADMIN ke page 19, menu 20, dan menu 21
            List<Long> adminRoles = jdbc.queryForList("SELECT role_id FROM app_role WHERE role_name = 'ADMIN'", Long.class);
            for (Long adminRole : adminRoles) {
                if (!exists("SELECT COUNT(*) FROM app_role_page WHERE role_id = ? AND page_id = 19", adminRole)) {
                    jdbc.update("INSERT INTO app_role_page (role_id, page_id, action_code, added_by, added_date) "
                            + "VALUES (?, 19, ?, 'system', CURRENT_TIMESTAMP)", adminRole, ALL_ACTIONS);
                }
                if (!exists("SELECT COUNT(*) FROM app_role_menu WHERE role_id = ? AND menu_id = 20", adminRole)) {
                    jdbc.update("INSERT INTO app_role_menu (role_id, menu_id, added_by, added_date) "
                            + "VALUES (?, 20, 'system', CURRENT_TIMESTAMP)", adminRole);
                }
                if (!exists("SELECT COUNT(*) FROM app_role_menu WHERE role_id = ? AND menu_id = 21", adminRole)) {
                    jdbc.update("INSERT INTO app_role_menu (role_id, menu_id, added_by, added_date) "
                            + "VALUES (?, 21, 'system', CURRENT_TIMESTAMP)", adminRole);
                }
            }
        } catch (Exception e) {
            log.warn("[PlatformRbacBridge] migrateMediaCenterMenuAndPage: {}", e.getMessage(), e);
        }
    }

    /**
     * Migrasi SATU KALI, idempoten, aman diulang tiap boot: normalkan page_url
     * lama yang masih berawalan literal "" (dari sebelum Fase C, waktu
     * context-path masih "" dan setiap @RequestMapping module ini sendiri yang
     * menulis "" di depan) supaya cocok dengan bentuk yang SEKARANG
     * dihasilkan discoverModulePageUrls() -- yang tidak lagi menulis ""
     * sama sekali (context-path yang menyediakannya).
     *
     * Tanpa ini, registerModulePages() akan mengira SETIAP halaman lama itu
     * "baru" (page_url tidak akan pernah sama persis lagi) dan mendaftarkannya
     * ULANG dengan page_id baru -- meninggalkan baris lama, beserta hibah akses
     * yang mungkin sudah diubah admin lewat /admin/role di atasnya, sebagai
     * sampah yang tidak akan pernah dicocokkan URL apa pun lagi.
     *
     * WHERE-nya sendiri yang membuat ini idempoten: begitu baris yang cocok
     * sudah dinormalkan sekali, tidak ada lagi yang di-UPDATE pada boot
     * berikutnya (0 baris terdampak, bukan error).
     */
    private void migratePageUrlPrefix() {
        int n = jdbc.update("UPDATE app_page SET page_url = SUBSTR(page_url, 7) "
                + "WHERE page_url LIKE '/blims/%'");
        if (n > 0) {
            log.info("[PlatformRbacBridge] migrasi page_url: {} baris /blims/... dinormalkan "
                    + "(context-path Fase C)", n);
        }
    }

    /* ---------------- util upsert portabel ---------------- */

    private boolean exists(String sql, Object... params) {
        Integer n = jdbc.queryForObject(sql, Integer.class, params);
        return n != null && n > 0;
    }

    /* ---------------- seed struktur ---------------- */

    private void seedParameters() {
        // insert-jika-belum-ada; nilai yang sudah diubah admin lewat UI tidak ditimpa
        insertParamIfMissing("APP_NAME", "B-LIMS", "Application display name");
        insertParamIfMissing("APP_OWNER", "PT Badak NGL", "Owning organization");
        insertParamIfMissing("APP_PHOTO_URL", "", "Base URL for user profile photos; empty = anonymous fallback");
        insertParamIfMissing("MAIL_FROM", "noreply@badaklng.com", "Default From: address used by MailJob");
        insertParamIfMissing("ADMIN_MAIL", "", "Recipient(s) for unhandled-exception notifications. Empty = disabled");
        insertParamIfMissing("MAIL_SERVER", "host=10.10.1.5,port=25,user=,password=,starttls=false",
                "SMTP relay used by MailJob");
    }

    private void insertParamIfMissing(String id, String value, String desc) {
        if (!exists("SELECT COUNT(*) FROM app_parameter WHERE param_id = ?", id)) {
            jdbc.update("INSERT INTO app_parameter (param_id, param_value, param_desc) VALUES (?, ?, ?)",
                    id, value, desc);
        }
    }

    private void seedCatalogs() {
        String[][] actions = {{"READ", "Read", "10"}, {"CREATE", "Create", "20"}, {"UPDATE", "Update", "30"},
                {"DELETE", "Delete", "40"}, {"ADD", "Add", "50"}, {"REMOVE", "Remove", "60"}, {"SUBMIT", "Submit", "70"}};
        for (String[] a : actions) {
            insertCatIfMissing("PAGE_ACTION", a[0], a[1], null, a[2]);
        }
        insertCatIfMissing("BOOL", "Y", "Yes", null, "1");
        insertCatIfMissing("BOOL", "N", "No", null, "2");
        String[][] sched = {{"MIN", "Every Minute", "0 * * * * ?", "1"}, {"HOUR", "Hourly", "0 0 * * * ?", "2"},
                {"DAILY", "Daily", "0 0 0 * * ?", "3"}, {"WEEKLY", "Weekly", "0 0 0 ? * MON", "4"},
                {"MONTHLY", "Monthly", "0 0 0 1 * ?", "5"}, {"YEARLY", "Yearly", "0 0 0 1 1 ?", "6"},
                {"MAIL", "Mail Sender", "0 * * * * ?", "7"}};
        for (String[] s : sched) {
            insertCatIfMissing("JOB_SCHEDULE", s[0], s[1], s[2], s[3]);
        }
    }

    private void insertCatIfMissing(String type, String value, String label, String other1, String order) {
        if (!exists("SELECT COUNT(*) FROM app_cat WHERE cat_type = ? AND cat_value = ?", type, value)) {
            jdbc.update("INSERT INTO app_cat (cat_type, cat_value, cat_label, cat_other1, is_active, order_by) "
                    + "VALUES (?, ?, ?, ?, 'Y', ?)", type, value, label, other1, Integer.parseInt(order));
        }
    }

    private void seedAdminPages() {
        for (String[] p : ADMIN_PAGES) {
            if (!exists("SELECT COUNT(*) FROM app_page WHERE page_url = ?", p[2])) {
                jdbc.update("INSERT INTO app_page (page_id, page_name, page_url, page_desc, active_flag, "
                        + "created_by, created_date) VALUES (?, ?, ?, ?, 'Y', 'system', CURRENT_TIMESTAMP)",
                        Long.parseLong(p[0]), p[1], p[2], p[3]);
            }
        }
    }

    private void seedAdminMenus() {
        if (exists("SELECT COUNT(*) FROM app_menu WHERE menu_id = 14 AND parent_menu_id = 2")) {
            jdbc.update("DELETE FROM app_role_menu WHERE menu_id = 14");
            jdbc.update("DELETE FROM app_menu WHERE menu_id = 14");
        }
        for (String[] m : ADMIN_MENUS) {
            Long pid = m[2] == null ? null : Long.parseLong(m[2]);
            Long parentId = m[5] == null ? null : Long.parseLong(m[5]);
            if (!exists("SELECT COUNT(*) FROM app_menu WHERE menu_id = ?", Long.parseLong(m[0]))) {
                jdbc.update("INSERT INTO app_menu (menu_id, menu_name, page_id, menu_icon, menu_order, "
                        + "active_flag, parent_menu_id, created_by, created_date) "
                        + "VALUES (?, ?, ?, ?, ?, 'Y', ?, 'system', CURRENT_TIMESTAMP)",
                        Long.parseLong(m[0]), m[1], pid, m[3],
                        Integer.parseInt(m[4]), parentId);
            } else {
                jdbc.update("UPDATE app_menu SET menu_name = ?, page_id = ?, menu_icon = ?, menu_order = ?, parent_menu_id = ? WHERE menu_id = ?",
                        m[1], pid, m[3], Integer.parseInt(m[4]), parentId, Long.parseLong(m[0]));
            }
        }
    }

    /* ---------------- sinkron pengguna ---------------- */

    private void syncRoles() {
        List<Map<String, Object>> roles = jdbc.queryForList("SELECT name, description FROM roles");
        for (Map<String, Object> r : roles) {
            String name = String.valueOf(r.get("name"));
            if (!exists("SELECT COUNT(*) FROM app_role WHERE role_name = ?", name)) {
                Long next = jdbc.queryForObject(
                        "SELECT COALESCE(MAX(role_id), 0) + 1 FROM app_role", Long.class);
                jdbc.update("INSERT INTO app_role (role_id, role_name, role_desc, active_flag, "
                        + "created_by, created_date) VALUES (?, ?, ?, 'Y', 'system', CURRENT_TIMESTAMP)",
                        next, name, (String) r.get("description"));
                // Role yang BARU pertama kali terlihat langsung diberi halaman module
                // sesuai jangkauannya (lihat ROLE_SCOPE). Tanpa ini, role yang lahir
                // belakangan -- misalnya CUSTOMER yang dibuat LdapAuthenticationProvider
                // saat orang dept lain login pertama kali -- akan terkunci dari semua
                // halaman. Pencabutan oleh admin lewat /admin/role TIDAK pernah ditimpa,
                // karena hibah hanya diberikan saat baris role-nya pertama kali dibuat.
                grantRoleAllModulePages(next, name);
            }
        }
    }

    private void syncUsers() {
        List<Map<String, Object>> users = jdbc.queryForList(
                "SELECT id, username, password, full_name, email, enabled FROM users");
        for (Map<String, Object> u : users) {
            String username = String.valueOf(u.get("username"));
            boolean enabled = Boolean.TRUE.equals(u.get("enabled"))
                    || "1".equals(String.valueOf(u.get("enabled"))) || "TRUE".equalsIgnoreCase(String.valueOf(u.get("enabled")));
            if (!exists("SELECT COUNT(*) FROM app_user WHERE username = ?", username)) {
                // UUID deterministik dari username supaya boot berulang tidak menggandakan baris
                String uid = UUID.nameUUIDFromBytes(("blims-user:" + username).getBytes()).toString();
                jdbc.update("INSERT INTO app_user (user_id, username, password, full_name, email, auth_type, "
                        + "active_flag, created_by, created_date) VALUES (?, ?, ?, ?, ?, 'LOCAL', ?, "
                        + "'system', CURRENT_TIMESTAMP)",
                        uid, username, (String) u.get("password"), (String) u.get("full_name"),
                        (String) u.get("email"), enabled ? "Y" : "N");
            } else {
                // jaga sandi & status tetap sinkron dengan sumber kebenaran (tabel users)
                jdbc.update("UPDATE app_user SET password = ?, full_name = ?, email = ?, active_flag = ? "
                        + "WHERE username = ?",
                        (String) u.get("password"), (String) u.get("full_name"), (String) u.get("email"),
                        enabled ? "Y" : "N", username);
            }
            String uid = jdbc.queryForObject(
                    "SELECT user_id FROM app_user WHERE username = ?", String.class, username);
            List<String> roleNames = jdbc.queryForList(
                    "SELECT r.name FROM roles r JOIN user_roles ur ON ur.role_id = r.id WHERE ur.user_id = ?",
                    String.class, u.get("id"));
            for (String rn : roleNames) {
                Long rid = jdbc.queryForObject(
                        "SELECT role_id FROM app_role WHERE role_name = ?", Long.class, rn);
                if (!exists("SELECT COUNT(*) FROM app_user_role WHERE user_id = ? AND role_id = ?", uid, rid)) {
                    jdbc.update("INSERT INTO app_user_role (user_id, role_id, added_by, added_date) "
                            + "VALUES (?, ?, 'system', CURRENT_TIMESTAMP)", uid, rid);
                }
            }
        }
    }

    private void grantAdmin() {
        // queryForObject melempar EmptyResultDataAccessException kalau role ADMIN
        // belum ada -- terjadi pada database yang benar-benar kosong (mis. saat uji
        // otomatis, sebelum DataInitializer sempat mengisi). Itu keadaan wajar,
        // bukan kegagalan, jadi jangan dilempar sebagai error.
        List<Long> adminRoles = jdbc.queryForList(
                "SELECT role_id FROM app_role WHERE role_name = 'ADMIN'", Long.class);
        if (adminRoles.isEmpty()) {
            log.info("[PlatformRbacBridge] role ADMIN belum ada - hibah layar admin dilewati");
            return;
        }
        Long adminRole = adminRoles.get(0);
        for (String[] p : ADMIN_PAGES) {
            long pageId = Long.parseLong(p[0]);
            if (!exists("SELECT COUNT(*) FROM app_role_page WHERE role_id = ? AND page_id = ?", adminRole, pageId)) {
                jdbc.update("INSERT INTO app_role_page (role_id, page_id, action_code, added_by, added_date) "
                        + "VALUES (?, ?, ?, 'system', CURRENT_TIMESTAMP)", adminRole, pageId, ALL_ACTIONS);
            }
        }
        for (String[] m : ADMIN_MENUS) {
            long menuId = Long.parseLong(m[0]);
            if (!exists("SELECT COUNT(*) FROM app_role_menu WHERE role_id = ? AND menu_id = ?", adminRole, menuId)) {
                jdbc.update("INSERT INTO app_role_menu (role_id, menu_id, added_by, added_date) "
                        + "VALUES (?, ?, 'system', CURRENT_TIMESTAMP)", adminRole, menuId);
            }
        }
    }

    /** Majukan sequence melewati ID hasil seed supaya baris baru dari UI tidak tabrakan. */
    private void advanceSequences() {
        advance("seq_app_page", "app_page", "page_id");
        advance("seq_app_menu", "app_menu", "menu_id");
        advance("seq_app_role", "app_role", "role_id");
    }

    /**
     * Naikkan satu sequence ke atas ID tertinggi yang sudah ada di tabel-nya.
     *
     * <p><b>Oracle tidak punya {@code ALTER SEQUENCE ... RESTART WITH}</b> -
     * sintaks itu H2/PostgreSQL. Di Oracle ia gagal dengan
     * {@code ORA-02286: no options specified for ALTER SEQUENCE}, dan sebelum
     * ini kegagalannya cuma jadi baris WARN di setiap boot. Peringatan yang
     * muncul setiap kali dan tidak pernah bisa ditindaklanjuti akan berhenti
     * dibaca orang, lalu peringatan berikutnya yang benar-benar penting ikut
     * terlewat.
     *
     * <p>Caranya di Oracle: majukan dengan {@code INCREMENT BY} sekali lompat
     * lalu kembalikan ke 1. Bukan drop-lalu-buat-lagi - itu akan menghapus hak
     * akses yang menempel pada sequence-nya dan membatalkan cache-nya.
     */
    private void advance(String seq, String table, String idCol) {
        Long max = jdbc.queryForObject("SELECT COALESCE(MAX(" + idCol + "), 0) FROM " + table, Long.class);
        long sasaran = (max == null ? 0L : max.longValue()) + 1L;
        try {
            if (this.oracle()) {
                this.advanceOracle(seq, sasaran);
            } else {
                jdbc.execute("ALTER SEQUENCE " + seq + " RESTART WITH " + sasaran);
            }
        } catch (Exception e) {
            log.warn("[PlatformRbacBridge] tidak bisa memajukan {}: {}", seq, e.getMessage());
        }
    }

    /** true kalau basis datanya Oracle. */
    private boolean oracle() {
        try {
            String produk = jdbc.getDataSource().getConnection().getMetaData().getDatabaseProductName();
            return produk != null && produk.toUpperCase().indexOf("ORACLE") >= 0;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Memajukan sequence Oracle ke {@code sasaran} tanpa membuangnya.
     *
     * <p>Kalau ia sudah berada di atas sasaran, tidak ada yang dilakukan -
     * memundurkan sequence justru yang berbahaya, karena id yang sudah terpakai
     * akan dikeluarkan lagi.
     */
    private void advanceOracle(String seq, long sasaran) {
        Long sekarang = jdbc.queryForObject(
                "SELECT last_number FROM user_sequences WHERE sequence_name = UPPER('" + seq + "')",
                Long.class);
        if (sekarang == null || sekarang >= sasaran) {
            return;
        }
        long lompat = sasaran - sekarang;
        jdbc.execute("ALTER SEQUENCE " + seq + " INCREMENT BY " + lompat);
        jdbc.queryForObject("SELECT " + seq + ".NEXTVAL FROM dual", Long.class);
        jdbc.execute("ALTER SEQUENCE " + seq + " INCREMENT BY 1");
        log.info("[PlatformRbacBridge] {} dimajukan dari {} ke {}", seq, sekarang, sasaran);
    }

    /* ---------------- pendaftaran halaman module (Tahap 2c) ---------------- */

    /**
     * Fase C: paket controller module ini sendiri -- dulu "halaman module" cukup
     * dikenali dari pattern @RequestMapping yang berawalan literal ""
     * (isModulePage), tapi sejak prefiks itu dibuang (context-path yang
     * menyediakannya) pattern-nya sendiri tidak lagi punya penanda bersama.
     * Dikenali dari paket kelas controller-nya sebagai gantinya -- sinyal yang
     * SEBENARNYA lebih tepat dari awalnya, karena itu memang arti "module
     * B-LIMS" yang sesungguhnya (bukan kebetulan sama-sama menulis "").
     */
    private static final String MODULE_PACKAGE = "com.badak.laboratory.blims";

    /**
     * URL yang TIDAK pernah didaftarkan sebagai halaman berhak-akses. Semuanya
     * pintu masuk yang harus bisa dibuka siapa pun yang sudah login;
     * mendaftarkannya berisiko mengunci orang dari halaman pertamanya sendiri.
     *
     * Fase C: "" mewakili landing module ({"","/"} dulu, sekarang
     * {"",  "/"} -- stripTrailingSlash menormalkan keduanya jadi "").
     */
    private static final Set<String> PAGE_NEVER = new LinkedHashSet<String>(Arrays.asList(
            "", "/modules-select", "/account", "/media"));

    /** Potongan URL yang menandakan endpoint data/berkas, bukan halaman. */
    private static final String[] PAGE_SKIP_PARTS = {
            "/api", "/export", "/download", "/print", "/file", "/media-file", "/media-slot",
            "/suggest", "/search-json", "/json", "/chart"
    };

    /**
     * Mendaftarkan halaman module B-LIMS ke app_page supaya hak aksesnya bisa
     * diatur dari /admin/role tanpa build ulang.
     *
     * Daftarnya TIDAK ditulis tangan: diambil dari RequestMappingHandlerMapping,
     * yaitu rute yang benar-benar dikenal aplikasi saat itu. Rute baru otomatis
     * muncul di layar admin pada boot berikutnya, dan tidak ada URL karangan.
     *
     * Yang diambil: GET, dari controller di paket MODULE_PACKAGE, tanpa path
     * variable, bukan endpoint data/berkas. Halaman dengan path variable
     * (mis. /blims/qms/docs/{id}) sengaja belum didaftarkan -- pencocokannya
     * harus per pola, bukan per URL, dan itu langkah tersendiri.
     *
     * Hibah awal: SETIAP role yang ada saat halaman itu pertama didaftarkan
     * mendapat seluruh aksi. Itu membuat pemasangan ini TIDAK mengubah perilaku
     * apa pun -- hari ini semua orang yang login memang bisa membuka semua
     * module. Pengetatan dilakukan client lewat /admin/role, dan karena hibah
     * hanya diberikan sekali (saat baris halamannya dibuat), pencabutan tidak
     * akan dikembalikan lagi oleh boot berikutnya.
     */
    private void registerModulePages() {
        List<String> urls = discoverModulePageUrls();
        int baru = 0;
        for (String url : urls) {
            if (exists("SELECT COUNT(*) FROM app_page WHERE page_url = ?", url)) {
                continue;
            }
            Long pageId = jdbc.queryForObject(
                    "SELECT COALESCE(MAX(page_id), 0) + 1 FROM app_page", Long.class);
            jdbc.update("INSERT INTO app_page (page_id, page_name, page_url, page_desc, active_flag, "
                    + "created_by, created_date) VALUES (?, ?, ?, ?, 'Y', 'system', CURRENT_TIMESTAMP)",
                    pageId, pageName(url), url, "Halaman module B-LIMS");
            grantAllRoles(pageId, url);
            baru++;
        }
        log.info("[PlatformRbacBridge] halaman module: {} dikenal, {} baru didaftarkan",
                urls.size(), baru);
    }

    /** Rute GET yang layak jadi halaman, dibaca dari pemetaan Spring MVC sendiri. */
    private List<String> discoverModulePageUrls() {
        Set<String> urls = new LinkedHashSet<String>();
        RequestMappingHandlerMapping handlerMapping = handlerMappingProvider.getIfAvailable();
        if (handlerMapping == null) {
            log.warn("[PlatformRbacBridge] RequestMappingHandlerMapping tidak tersedia - "
                    + "pendaftaran halaman module dilewati");
            return java.util.Collections.emptyList();
        }
        for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : handlerMapping.getHandlerMethods().entrySet()) {
            HandlerMethod handlerMethod = entry.getValue();
            if (!MODULE_PACKAGE.equals(handlerMethod.getBeanType().getPackage().getName())) {
                continue;
            }
            RequestMappingInfo info = entry.getKey();
            Set<RequestMethod> methods = info.getMethodsCondition().getMethods();
            if (!methods.isEmpty() && !methods.contains(RequestMethod.GET)) {
                continue;
            }
            for (String pattern : patternsOf(info)) {
                String url = stripTrailingSlash(pattern);
                if (isModulePage(url)) {
                    urls.add(url);
                }
            }
        }
        List<String> sorted = new ArrayList<String>(urls);
        Collections.sort(sorted);
        return sorted;
    }

    /**
     * Spring Boot 2.7 bisa memakai PatternsRequestCondition (AntPathMatcher) atau
     * PathPatternsRequestCondition tergantung konfigurasi, jadi keduanya dibaca.
     */
    private static List<String> patternsOf(RequestMappingInfo info) {
        List<String> out = new ArrayList<String>();
        if (info.getPatternsCondition() != null) {
            out.addAll(info.getPatternsCondition().getPatterns());
        }
        if (info.getPathPatternsCondition() != null) {
            for (Object pattern : info.getPathPatternsCondition().getPatterns()) {
                out.add(pattern.toString());
            }
        }
        return out;
    }

    /**
     * Buang garis miring di ujung. Controller sering memetakan {"", "/"} untuk
     * URL yang sama, dan tanpa ini app_page akan berisi dua baris kembar
     * (/library dan /library/) yang membingungkan di layar admin.
     *
     * Fase C: batasnya length() &gt; 0, bukan &gt; 1 -- landing module sekarang
     * memetakan {"","/"} (dulu {"","/"}). Batas lama (&gt;1) tidak
     * pernah menyentuh "/" (length()==1), jadi "" dan "/" akan lolos sebagai DUA
     * baris berbeda alih-alih dinormalkan jadi satu "" seperti seharusnya.
     */
    private static String stripTrailingSlash(String pattern) {
        if (pattern != null && pattern.length() > 0 && pattern.endsWith("/")) {
            return pattern.substring(0, pattern.length() - 1);
        }
        return pattern;
    }

    /**
     * Layak didaftarkan sebagai halaman module: tanpa path variable/wildcard,
     * bukan salah satu PAGE_NEVER, dan bukan endpoint data/berkas
     * (PAGE_SKIP_PARTS). Pemeriksaan "milik paket module ini" sudah dilakukan
     * pemanggilnya (discoverModulePageUrls, lewat MODULE_PACKAGE) -- pattern-nya
     * sendiri sejak Fase C tidak lagi punya penanda "" untuk dicek di sini.
     */
    private static boolean isModulePage(String pattern) {
        if (pattern == null) {
            return false;
        }
        if (pattern.indexOf('{') >= 0 || pattern.indexOf('*') >= 0) {
            return false;
        }
        if (PAGE_NEVER.contains(pattern)) {
            return false;
        }
        for (String part : PAGE_SKIP_PARTS) {
            if (pattern.contains(part + "/") || pattern.endsWith(part)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Nama halaman diturunkan mekanis dari URL-nya (bukan dikarang): tiap ruas,
     * ruas satu huruf seperti "p" dibuang, tanda hubung jadi spasi, tiap
     * kata berhuruf besar di depan. Admin bebas menggantinya lewat /admin/page --
     * nama tidak pernah ditimpa lagi setelah barisnya ada.
     */
    static String pageName(String url) {
        StringBuilder sb = new StringBuilder();
        for (String seg : url.split("/")) {
            if (seg.isEmpty() || seg.length() == 1) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(" / ");
            }
            String[] kata = seg.split("-");
            for (int i = 0; i < kata.length; i++) {
                if (kata[i].isEmpty()) {
                    continue;
                }
                if (i > 0) {
                    sb.append(' ');
                }
                sb.append(Character.toUpperCase(kata[i].charAt(0))).append(kata[i].substring(1));
            }
        }
        return sb.length() == 0 ? "B-LIMS" : sb.toString();
    }

    /* ---------------- jangkauan per role ---------------- */

    /**
     * Jangkauan halaman per role, sejauh yang SUDAH diputuskan client
     * (5 Agustus 2026):
     *
     *   Dari Lab      : Admin, Analyst, Supervisor/Chemist, Manager
     *   Dari dept lain: berperan sebagai customer, dan "hanya bisa akses
     *                   Laboratory Data dan Library"
     *
     * Jadi hanya CUSTOMER yang dibatasi di sini. Role lain (ADMIN, ANALYST,
     * SUPERVISOR, MANAGER, dan dua role lama REVIEWER + VIEWER yang belum
     * disebut client) untuk sementara tetap mendapat seluruh halaman module,
     * yaitu persis perilaku hari ini -- sisa hak aksesnya "masih ditunggu".
     *
     * Ini hanya HIBAH AWAL saat baris role/halaman pertama kali dibuat. Setelah
     * itu semua penyesuaian dilakukan client lewat /admin/role tanpa build ulang,
     * dan tidak pernah ditimpa oleh boot berikutnya.
     */
    private static final String[] CUSTOMER_BOLEH = {"/laboratory", "/library"};

    /**
     * Bagian Laboratory Data yang TETAP tertutup untuk customer: layar
     * administrasi akses (ganti sistem login, LDAP, parameter, sandi). Ini
     * kesimpulan kami, bukan kalimat client -- kalau ternyata salah, cukup ubah
     * lewat /admin/role.
     */
    private static final String[] CUSTOMER_KECUALI = {"/laboratory/access"};

    /** Terapkan CUSTOMER_KECUALI/CUSTOMER_BOLEH di atas; role selain CUSTOMER selalu boleh. */
    static boolean isRoleAllowedPage(String roleName, String pageUrl) {
        if ("/media".equals(pageUrl) || pageUrl.startsWith("/media/")) {
            return "ADMIN".equalsIgnoreCase(roleName);
        }
        if (!"CUSTOMER".equalsIgnoreCase(roleName)) {
            return true;
        }
        for (String kecuali : CUSTOMER_KECUALI) {
            if (pageUrl.equals(kecuali) || pageUrl.startsWith(kecuali + "/")) {
                return false;
            }
        }
        for (String boleh : CUSTOMER_BOLEH) {
            if (pageUrl.equals(boleh) || pageUrl.startsWith(boleh + "/")) {
                return true;
            }
        }
        return false;
    }

    /** Halaman BARU → hibahkan ke setiap role yang berhak (dipanggil dari registerModulePages). */
    private void grantAllRoles(long pageId, String pageUrl) {
        List<Map<String, Object>> roles = jdbc.queryForList("SELECT role_id, role_name FROM app_role");
        for (Map<String, Object> r : roles) {
            String name = String.valueOf(r.get("role_name"));
            if (isRoleAllowedPage(name, pageUrl)) {
                insertGrant(((Number) r.get("role_id")).longValue(), pageId);
            }
        }
    }

    /**
     * Role BARU → hibahkan seluruh halaman module yang berhak (dipanggil dari syncRoles).
     *
     * Fase C: app_page berisi DUA jenis baris -- 18 halaman admin platform
     * (seedAdminPages, page_url "/admin/...", TIDAK pernah lewat sini, itu
     * urusan grantAdmin()) dan halaman module (registerModulePages). Dulu
     * keduanya gampang dipisah lewat "page_url LIKE '/blims%'" karena hanya
     * halaman module yang menulisnya; sejak awalan itu dibuang dari halaman
     * module, "/admin%" (yang TIDAK berubah -- ADMIN_PAGES memang menulisnya
     * literal, bukan dari context-path) jadi penanda yang stabil untuk
     * membedakan keduanya, dibalik jadi NOT LIKE.
     */
    private void grantRoleAllModulePages(long roleId, String roleName) {
        List<Map<String, Object>> pages = jdbc.queryForList(
                "SELECT page_id, page_url FROM app_page WHERE page_url NOT LIKE '/admin%' AND page_url != '/media'");
        for (Map<String, Object> p : pages) {
            if (isRoleAllowedPage(roleName, String.valueOf(p.get("page_url")))) {
                insertGrant(roleId, ((Number) p.get("page_id")).longValue());
            }
        }
    }

    private void insertGrant(long roleId, long pageId) {
        if (!exists("SELECT COUNT(*) FROM app_role_page WHERE role_id = ? AND page_id = ?",
                roleId, pageId)) {
            jdbc.update("INSERT INTO app_role_page (role_id, page_id, action_code, added_by, added_date) "
                    + "VALUES (?, ?, ?, 'system', CURRENT_TIMESTAMP)", roleId, pageId, ALL_ACTIONS);
        }
    }

    /* ---------------- dipakai PageAccessInterceptor ---------------- */

    /**
     * Memastikan satu pengguna punya baris di app_user beserta role-nya.
     *
     * Dibutuhkan karena LdapAuthenticationProvider membuat baris `users` baru saat
     * orang login pertama kali. Tanpa ini pengguna semacam itu tidak punya baris
     * app_user sampai aplikasi di-restart, dan semua halaman akan tertutup
     * baginya. Mengembalikan false kalau memang tidak ada di tabel users.
     */
    public boolean ensureUser(String username) {
        try {
            if (exists("SELECT COUNT(*) FROM app_user WHERE username = ?", username)) {
                return true;
            }
            if (!exists("SELECT COUNT(*) FROM users WHERE username = ?", username)) {
                return false;
            }
            syncRoles();
            syncUsers();
            return exists("SELECT COUNT(*) FROM app_user WHERE username = ?", username);
        } catch (Exception e) {
            log.warn("[PlatformRbacBridge] gagal menyinkronkan pengguna {}: {}", username, e.getMessage());
            return false;
        }
    }

    /**
     * URL halaman module yang terdaftar dan aktif - dipakai interceptor.
     * Fase C: lihat komentar grantRoleAllModulePages soal NOT LIKE '/admin%'
     * menggantikan LIKE '/blims%' untuk memisahkan halaman module dari 18
     * halaman admin platform yang berbagi tabel app_page yang sama.
     */
    public Set<String> registeredPageUrls() {
        return new LinkedHashSet<String>(jdbc.queryForList(
                "SELECT page_url FROM app_page WHERE active_flag = 'Y' AND page_url NOT LIKE '/admin%' AND page_url != '/media'",
                String.class));
    }

    private long count(String table) {
        Long n = jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
        return n == null ? 0 : n;
    }
}
