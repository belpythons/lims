# LIMS — Laboratory Information Management System

[![Java 8](https://img.shields.io/badge/Java-8-orange.svg)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-2.7.18-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Standard](https://img.shields.io/badge/Standard-ISO%2017025%3A2017-blue.svg)](https://www.iso.org/standard/67191.html)

**LIMS** is an integrated Laboratory Information Management System built with Java and Spring Boot to support chemical laboratory operations, gas chromatography, ISO/IEC 17025:2017 quality management, instrument calibration, manpower scheduling, and laboratory inventory management.

---

## 1. Core Modules

1. **Laboratory Data & Sample Management (`/lims/samples`, `/lims/reception`, `/lims/result-entry`)**
   - Routine and non-routine sample registration.
   - End-to-end sample lifecycle tracking (`Register → Reception → Preparation → Result Entry → Verification → Approval → Certificate of Analysis`).
   - Gas Chromatography (GC) and water/condensate analysis workflows.
2. **Quality Management System / QMS (`/lims/qms/*`)**
   - Governance & Management System, Internal/External Audits, Customer Satisfaction (CSAT), Method & Standard (`QMS_PARAMREG`, Uncertainty), Personnel & Competency, Forms & Records, External Lab & Vendor Tracking.
3. **Manpower & Scheduling / MPS (`/lims/mps/*`)**
   - Shift scheduling, activity calendar, and analyst utilization tracking.
4. **Maintenance & Calibration (`/lims/maintenance/*`)**
   - Laboratory instrument maintenance, routine calibration schedules, and repair tracking.
5. **Laboratory Inventory (`/lims/inv/*`)**
   - Reagent, standard, and consumable stock management with batch/lot expiry, FEFO enforcement, barcode labels, Stock In/Out audit trail, and rule/AI-assisted Lab Assistant.

---

## 2. Tech Stack

- **Backend**: Java 8+, Spring Boot 2.7.18, Spring Security, Spring Data JPA
- **Frontend**: Thymeleaf, Bootstrap 5 (bundled locally), JavaScript
- **Databases**:
  - **Local / Development**: H2 Database (`./data-lokal/lims_lokal`, web console at `/lims/h2-console`)
  - **Production / Staging**: Oracle Database 11g XE / 19c (`Oracle10gDialect`)
- **Packaging**: Executable WAR (`target/lims.war`)

---

## 3. Quick Start on Windows (`jalankan-lims.bat`)

Double-click `jalankan-lims.bat` in the project root, or run it from Command Prompt:

```bat
jalankan-lims.bat                 :: menu: H2 or Oracle
jalankan-lims.bat h2              :: local H2, no Docker (recommended)
jalankan-lims.bat oracle          :: local Oracle XE 11 via Docker
jalankan-lims.bat h2 --lewati-build   :: reuse target\lims.war, skip compile
jalankan-lims.bat h2 --reset-h2       :: wipe the local H2 database and reseed
jalankan-lims.bat h2 --tes            :: run unit tests during the build
```

The script runs four steps:

1. **Setup** - finds a JDK (offers to install Temurin JDK 8 via `winget` if none) and uses Maven from `PATH`, or downloads Maven 3.9.9 once into `.lims-run\maven`.
2. **Database sync**
   - **H2:** the schema is updated from the entities at boot (`ddl-auto=update`) and the `h2` seeders fill the sample data.
   - **Oracle:** the script starts `docker/oracle-xe`, waits until the container is healthy, installs `sql/03_lims_oracle.sql` on an empty schema, and runs each `sql/migration_*.sql` once. Applied migrations are tracked in `.lims-run\oracle-migrasi-selesai.txt` and logged in `.lims-run\log\`. The Oracle passwords come from `ORACLE_PW_LOKAL` / `LIMS_PW_LOKAL`, from `config\oracle-lokal.env` (git-ignored), or from a hidden prompt.
3. **Build** - `mvn clean package -DskipTests` produces `target\lims.war`.
4. **Run** - `java -jar target\lims.war` starts the app in the same window. A hidden watcher opens the default browser at `http://localhost:8090/lims/` as soon as the app answers. If port 8090 is already in use, the script offers to just open the browser.

## 4. Running Locally (H2 Database)

### Prerequisites
- JDK 8 or higher (compiles with `-source 1.8` / `-target 1.8`)
- Maven 3.6+

### Start with H2 Profile

**PowerShell:**
```powershell
mvn spring-boot:run '-Dspring-boot.run.profiles=h2'
```

**Bash:**
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

- **Application URL**: `http://localhost:8090/lims/`
- **H2 Console**: `http://localhost:8090/lims/h2-console`
  - JDBC URL: `jdbc:h2:file:./data-lokal/lims_lokal`
  - User: `sa` | Password: *(empty)*
- **Default Accounts** (seeded automatically in `h2` profile):
  - `admin` / `admin123` (`ADMIN`)
  - `analyst1` / `analyst123` (`ANALYST`)
  - `reviewer` / `reviewer123` (`ANALYST`, `REVIEWER`)
  - `manager` / `manager123` (`MANAGER`, `REVIEWER`)

---

## 5. Running with Oracle Database

```bash
export LIMS_ORA_URL="jdbc:oracle:thin:@//localhost:1521/XE"
export LIMS_ORA_USER="lims"
export LIMS_ORA_PW="your_password"
mvn spring-boot:run -Dspring-boot.run.profiles=oracle
```

See [sql/README.md](sql/README.md) for DDL setup.

---

## 6. Build & Test

```bash
# Run test suite
mvn test

# Package executable WAR -> target/lims.war
mvn clean package -DskipTests
```

---

## 7. Project Structure

```text
├── docker/             # Local Oracle XE Docker Compose setup
├── jalankan-lims.bat   # Windows one-click setup, DB sync, build, run
├── docs/tugas-akhir/   # Final-project report draft (Ch. I–III) and pitch deck, with their generators
├── scripts/            # Build helper scripts
├── sql/                # Oracle DDL and migration scripts
├── src/
│   ├── main/java/      # Spring Boot application (com.lims.laboratory)
│   ├── main/resources/ # Configs, static assets, Thymeleaf templates
│   └── test/java/      # Unit & integration tests
└── pom.xml             # Maven build & dependencies (com.lims:lims)
```

---

## 8. Final-Project Documents (`docs/tugas-akhir/`)

| File | Content |
|---|---|
| `Draft_Laporan_TA_Belva_202312066.docx` | Report draft, Chapters I–III (STITEK TA guide format, IEEE citations, open-access 2024–2026 references) |
| `Pitch_Deck_TA_Belva_202312066.pptx` | ±20-minute proposal pitch deck with speaker notes |
| `laporan/build_laporan_docx.js` | Regenerates the report draft (`node docs/tugas-akhir/laporan/build_laporan_docx.js`, needs the `docx` npm package) |
| `presentasi/build_deck.js` | Regenerates the pitch deck (needs `pptxgenjs`, `react-icons`, `react`, `react-dom`, `sharp`; see the header comment) |
| `aset/logo-stitek.png` | STITEK Bontang logo used on both covers |
