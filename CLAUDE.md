# CLAUDE.md — LIMS Maintenance Context

Working notes for maintaining **LIMS** (`com.lims:lims`).

---

## 1. Application Shape

- **Stack**: Java 8 (source/target 1.8), Spring Boot 2.7.18, Thymeleaf, **WAR** packaging (`target/lims.war`).
- **Context path**: `/lims` for the entire application. Controllers must not hardcode `/lims`, and templates must use `@{...}` rather than absolute paths. URLs inside `<script>` blocks require `th:inline="javascript"` with `/*[[@{/path}]]*/ '/path'`.
- **Dual database**: H2 for local/dev (`h2` profile), Oracle XE 11.2 (`Oracle10gDialect`, `ddl-auto=validate`) for production.
- **Authentication & RBAC**: Standalone Spring Security (`SecurityConfig`) backed by local `users` and `roles` tables (plus optional configurable LDAP).
- **`app.lims-only=true`**: `LimsOnlyFilter` filters routes based on an allowlist of prefixes. Adding a new module requires adding its prefix there.

---

## 2. Running Locally (H2)

```powershell
mvn -o spring-boot:run '-Dspring-boot.run.profiles=h2'
```

- Open `http://localhost:8090/lims/` — login `admin` / `admin123`.
- H2 console: `/lims/h2-console`, JDBC `jdbc:h2:file:./data-lokal/lims_lokal`, user `sa`, empty password (`ROLE_ADMIN` only).
- H2 file mode allows only one process at a time. To start fresh, delete `data-lokal/*.mv.db` and restart.

---

## 3. Laboratory Inventory (`/lims/inv/*`)

- Stock is never stored as a mutable number; it is always computed from `INV_TRX` mutations.
- All `lims_master_item` module mappings (`INV_ITEM`, `INV_BATCH`, `INV_TRX`, `INV_RAK`, `INV_SUPPLIER`) live in `lims_master_item`.

---

## 4. Build

```bash
mvn -B clean package          # -> target/lims.war
```
