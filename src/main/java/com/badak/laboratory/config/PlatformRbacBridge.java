package com.badak.laboratory.config;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Jembatan RBAC — menghidupkan tabel platform (app_*) di database aplikasi ini.
 *
 * Dua pekerjaan, keduanya idempoten (cek-dulu-baru-insert), aman dijalankan pada
 * setiap boot:
 *
 * 1. SEED STRUKTUR: halaman admin platform (app_page), menu Administration
 *    (app_menu), katalog (PAGE_ACTION / BOOL / JOB_SCHEDULE), dan parameter
 *    dasar. Ini murni struktur — TIDAK ada data laboratorium yang dikarang.
 *
 * 2. SINKRON PENGGUNA: menyalin users/roles/user_roles milik aplikasi ke
 *    app_user/app_role/app_user_role. users tetap SUMBER KEBENARAN untuk
 *    login (autentikasi tidak berubah); salinannya di app_user hanya untuk
 *    PageAccessGuard dan layar admin platform. Sinkron berjalan satu arah
 *    (users -> app_user) supaya tidak pernah mengubah data login.
 *
 * Catatan SQL: semua upsert ditulis portabel — SELECT COUNT dulu, baru INSERT
 * atau UPDATE — bukan `MERGE ... KEY` khas H2. Database aplikasi saat ini H2,
 * tetapi standar perusahaan memakai Oracle; SQL di sini sah di keduanya
 * sehingga pemindahan database tidak menyentuh berkas ini.
 *
 * Hanya role ADMIN yang diberi hibah penuh atas halaman admin — mencerminkan
 * aturan lama "/admin/** hasRole ADMIN" yang juga tetap berlaku di
 * SecurityConfig sebagai lapisan kedua.
 */
@Component
@Order(50)
public class PlatformRbacBridge implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PlatformRbacBridge.class);

    private static final String ALL_ACTIONS = ",READ,CREATE,UPDATE,DELETE,ADD,REMOVE,SUBMIT,";

    /** {page_id, page_name, page_url, page_desc} — sama dengan seed resmi platform. */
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
    };

    /** {menu_id, menu_name, page_id|null, icon, order, parent|null} — pohon Administration platform. */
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
    };

    private final JdbcTemplate jdbc;

    /**
     * DataSource-nya diminta dengan nama, BUKAN JdbcTemplate menurut tipe.
     *
     * Aplikasi ini punya dua DataSource: "dataSource" (H2, data aplikasi) dan
     * "hrDataSource" (Oracle HR, hanya baca). Menyuntik JdbcTemplate menurut
     * tipe pernah menyambungkan jembatan ini ke Oracle HR — semua SQL app_* di
     * bawah dijalankan di database HR dan gagal dengan ORA-00942. Penyebutan
     * nama di sini membuat sambungan tidak bisa salah lagi, terlepas dari bean
     * JdbcTemplate mana yang kebetulan @Primary.
     */
    public PlatformRbacBridge(@Qualifier("dataSource") DataSource dataSource) {
        this.jdbc = new JdbcTemplate(dataSource);
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            seedParameters();
            seedCatalogs();
            seedAdminPages();
            seedAdminMenus();
            syncRoles();
            syncUsers();
            grantAdmin();
            advanceSequences();
            log.info("[PlatformRbacBridge] selesai: {} app_user, {} app_role, {} app_page",
                    count("app_user"), count("app_role"), count("app_page"));
        } catch (Exception e) {
            // Jangan blokir boot: tanpa jembatan ini aplikasi tetap berjalan persis
            // seperti sebelum platform dipasang (semua pengecekan lama masih ada).
            log.error("[PlatformRbacBridge] gagal — aplikasi lanjut tanpa sinkron RBAC", e);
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
        for (String[] m : ADMIN_MENUS) {
            if (!exists("SELECT COUNT(*) FROM app_menu WHERE menu_id = ?", Long.parseLong(m[0]))) {
                jdbc.update("INSERT INTO app_menu (menu_id, menu_name, page_id, menu_icon, menu_order, "
                        + "active_flag, parent_menu_id, created_by, created_date) "
                        + "VALUES (?, ?, ?, ?, ?, 'Y', ?, 'system', CURRENT_TIMESTAMP)",
                        Long.parseLong(m[0]), m[1], m[2] == null ? null : Long.parseLong(m[2]), m[3],
                        Integer.parseInt(m[4]), m[5] == null ? null : Long.parseLong(m[5]));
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
        Long adminRole = jdbc.queryForObject(
                "SELECT role_id FROM app_role WHERE role_name = 'ADMIN'", Long.class);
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

    private void advance(String seq, String table, String idCol) {
        Long max = jdbc.queryForObject("SELECT COALESCE(MAX(" + idCol + "), 0) FROM " + table, Long.class);
        try {
            jdbc.execute("ALTER SEQUENCE " + seq + " RESTART WITH " + (max + 1));
        } catch (Exception e) {
            log.warn("[PlatformRbacBridge] tidak bisa memajukan {}: {}", seq, e.getMessage());
        }
    }

    private long count(String table) {
        Long n = jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
        return n == null ? 0 : n;
    }
}
