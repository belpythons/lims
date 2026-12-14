@echo off
rem ===========================================================================
rem  jalankan-lims.bat - bot setup, sinkron DB, build, dan run LIMS (Windows)
rem
rem  Pemakaian (klik dua kali, atau dari Command Prompt di folder proyek):
rem    jalankan-lims.bat                  menu pilihan basis data
rem    jalankan-lims.bat h2               H2 lokal (tanpa Docker), paling cepat
rem    jalankan-lims.bat oracle           Oracle XE 11 lokal via Docker
rem
rem  Opsi tambahan (boleh digabung, setelah h2/oracle):
rem    --lewati-build   pakai target\lims.war yang sudah ada, tanpa compile ulang
rem    --tes            jalankan unit test saat build (default: dilewati)
rem    --reset-h2       hapus basis data H2 lokal lalu isi ulang dari seeder
rem
rem  Catatan sandi Oracle: hindari karakter %% ^ ! & dan tanda kutip.
rem
rem  Alurnya:
rem    1. Setup   : cek JDK, siapkan Maven (diunduh otomatis bila belum ada)
rem    2. Sinkron : H2 -> skema diperbarui otomatis saat boot (ddl-auto=update)
rem                 Oracle -> naikkan container, pasang DDL bila masih kosong,
rem                 jalankan sql\migration_*.sql yang belum pernah dijalankan
rem    3. Build   : mvn clean package -> target\lims.war
rem    4. Run     : java -jar target\lims.war, lalu browser terbuka otomatis
rem                 begitu http://localhost:8090/lims/ sudah menjawab
rem
rem  Berkas kerja skrip ini ada di .lims-run\ (diabaikan git): Maven unduhan,
rem  log SQL, dan catatan migrasi Oracle yang sudah dijalankan.
rem ===========================================================================
setlocal
cd /d "%~dp0"
title LIMS - jalankan-lims

set "APP_PORT=8090"
set "APP_URL=http://localhost:%APP_PORT%/lims/"
set "RUN_DIR=%~dp0.lims-run"
set "MVN_VER=3.9.9"
set "ORA_CONTAINER=lims-oracle-xe-lokal"
set "ORA_COMPOSE=docker\oracle-xe\docker-compose.yml"
set "ORA_ENV=config\oracle-lokal.env"
set "ORA_DONE=%RUN_DIR%\oracle-migrasi-selesai.txt"
set "TUNGGU_BROWSER_MENIT=10"

set "PROFIL="
set "LEWATI_BUILD=0"
set "DENGAN_TES=0"
set "RESET_H2=0"

:baca_argumen
if "%~1"=="" goto argumen_selesai
if /i "%~1"=="h2" set "PROFIL=h2"
if /i "%~1"=="oracle" set "PROFIL=oracle"
if /i "%~1"=="--lewati-build" set "LEWATI_BUILD=1"
if /i "%~1"=="--tes" set "DENGAN_TES=1"
if /i "%~1"=="--reset-h2" set "RESET_H2=1"
shift
goto baca_argumen
:argumen_selesai

if not exist "%RUN_DIR%" mkdir "%RUN_DIR%"
if not exist "%RUN_DIR%\log" mkdir "%RUN_DIR%\log"

echo.
echo  ==============================================================
echo   LIMS - Laboratory Information Management System
echo  ==============================================================

if defined PROFIL goto profil_ada
echo.
echo   Pilih basis data:
echo     [1] H2 lokal       - tanpa Docker, data contoh otomatis (disarankan)
echo     [2] Oracle XE lokal - lewat Docker, sama dengan produksi
echo.
choice /c 12 /n /m "  Pilihan [1/2]: "
if errorlevel 2 (set "PROFIL=oracle") else (set "PROFIL=h2")
:profil_ada
echo.
echo   Profil  : %PROFIL%
echo   Alamat  : %APP_URL%

rem ---------------------------------------------------------------------------
rem  Aplikasi sudah berjalan? Cukup buka browser.
rem ---------------------------------------------------------------------------
powershell -NoProfile -Command "try { (New-Object Net.Sockets.TcpClient('localhost', %APP_PORT%)).Close(); exit 0 } catch { exit 1 }" >nul 2>&1
if errorlevel 1 goto port_bebas
echo.
echo   [!] Port %APP_PORT% sudah dipakai. Kemungkinan LIMS sudah berjalan.
choice /c YT /n /m "  Buka browser ke %APP_URL% saja? [Y/T]: "
if errorlevel 2 (
    echo   Hentikan proses yang memakai port %APP_PORT% dulu, lalu jalankan ulang.
    goto gagal
)
start "" "%APP_URL%"
goto selesai
:port_bebas

rem ===========================================================================
rem  1. SETUP
rem ===========================================================================
echo.
echo  [1/4] Setup lingkungan
call :siapkan_java || goto gagal
call :siapkan_maven || goto gagal

rem ===========================================================================
rem  2. SINKRON BASIS DATA
rem ===========================================================================
echo.
echo  [2/4] Sinkron basis data (%PROFIL%)
if /i "%PROFIL%"=="oracle" (
    call :sinkron_oracle || goto gagal
) else (
    call :sinkron_h2 || goto gagal
)

rem ===========================================================================
rem  3. BUILD
rem ===========================================================================
echo.
echo  [3/4] Build aplikasi
if "%LEWATI_BUILD%"=="1" (
    if exist "target\lims.war" (
        echo   Dilewati, memakai target\lims.war yang sudah ada.
        goto build_selesai
    )
    echo   target\lims.war belum ada, build tetap dijalankan.
)
set "MVN_TES=-DskipTests"
if "%DENGAN_TES%"=="1" set "MVN_TES="
call "%MVN_CMD%" -B clean package %MVN_TES%
if errorlevel 1 (
    echo.
    echo   [X] Build gagal. Periksa pesan Maven di atas.
    goto gagal
)
if not exist "target\lims.war" (
    echo   [X] Build selesai tetapi target\lims.war tidak ditemukan.
    goto gagal
)
:build_selesai
echo   OK  target\lims.war siap.

rem ===========================================================================
rem  4. RUN + BUKA BROWSER OTOMATIS
rem ===========================================================================
echo.
echo  [4/4] Menjalankan LIMS
echo   Browser akan terbuka sendiri begitu %APP_URL% menjawab.
echo   Tekan Ctrl+C di jendela ini untuk menghentikan aplikasi.
echo.
if /i "%PROFIL%"=="h2" (
    echo   Akun contoh H2: admin/admin123, analyst1/analyst123, reviewer/reviewer123, manager/manager123
    echo.
)

rem Penjaga browser: jendela PowerShell tersembunyi yang menunggu aplikasi
rem siap (respons HTTP apa pun, termasuk redirect ke login), lalu membuka
rem browser bawaan. Berhenti sendiri setelah %TUNGGU_BROWSER_MENIT% menit.
start "LIMS - penunggu browser" /min powershell -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -Command "$u='%APP_URL%'; $batas=(Get-Date).AddMinutes(%TUNGGU_BROWSER_MENIT%); $siap=$false; while(-not $siap -and (Get-Date) -lt $batas){ try { $null=Invoke-WebRequest -Uri $u -UseBasicParsing -TimeoutSec 5 -MaximumRedirection 0 -ErrorAction Stop; $siap=$true } catch { if($_.Exception.Response){ $siap=$true } else { Start-Sleep -Seconds 3 } } }; if($siap){ Start-Process $u }"

"%JAVA_EXE%" -jar "target\lims.war" --spring.profiles.active=%PROFIL%
set "KODE_JAVA=%errorlevel%"
echo.
if "%KODE_JAVA%"=="0" (
    echo   Aplikasi berhenti.
    goto selesai
)
echo   [X] Aplikasi berhenti dengan kode %KODE_JAVA%. Baca log di atas.
if /i "%PROFIL%"=="oracle" (
    echo   Petunjuk: bila pesannya "Schema-validation", skema Oracle belum cocok
    echo   dengan entity. Untuk DB lokal boleh dicoba sekali dengan:
    echo     set LIMS_ORA_DDL_AUTO=update
    echo     jalankan-lims.bat oracle --lewati-build
)
goto gagal


rem ###########################################################################
rem  SUBRUTIN
rem ###########################################################################

rem ---------------------------------------------------------------------------
rem  JDK: wajib JDK (bukan JRE) karena Maven perlu javac. Produksi memakai
rem  Java 8; JDK 8 atau 17 sama-sama bisa meng-compile proyek ini.
rem ---------------------------------------------------------------------------
:siapkan_java
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" goto java_dari_home
where java >nul 2>&1
if errorlevel 1 goto java_tidak_ada
rem Lokasi JDK diambil dari properti java.home, bukan dari "where", karena
rem penginstal Oracle menaruh salinan java.exe di folder javapath.
set "JH="
for /f "tokens=1,* delims==" %%a in ('java -XshowSettings:properties -version 2^>^&1 ^| findstr /c:"java.home"') do set "JH=%%b"
if not defined JH goto java_tidak_ada
set "JH=%JH:~1%"
if exist "%JH%\bin\javac.exe" (
    set "JAVA_HOME=%JH%"
    goto java_dari_home
)
rem JDK 8: java.home menunjuk ke subfolder jre di dalam JDK.
if exist "%JH%\..\bin\javac.exe" (
    set "JAVA_HOME=%JH%\.."
    goto java_dari_home
)
echo   [X] Java yang terpasang hanya JRE, tanpa javac: %JH%
goto java_tidak_ada
:java_dari_home
for %%h in ("%JAVA_HOME%") do set "JAVA_HOME=%%~fh"
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
for /f "tokens=*" %%v in ('java -version 2^>^&1 ^| findstr /i "version"') do echo   OK  JDK: %%v
echo       JAVA_HOME=%JAVA_HOME%
exit /b 0

:java_tidak_ada
echo   [X] JDK tidak ditemukan (perintah javac tidak ada dan JAVA_HOME kosong).
where winget >nul 2>&1
if errorlevel 1 goto java_petunjuk
choice /c YT /n /m "  Pasang Eclipse Temurin JDK 8 lewat winget sekarang? [Y/T]: "
if errorlevel 2 goto java_petunjuk
winget install --id EclipseAdoptium.Temurin.8.JDK -e --accept-package-agreements --accept-source-agreements
echo.
echo   JDK terpasang. Tutup jendela ini, buka Command Prompt baru, lalu
echo   jalankan jalankan-lims.bat lagi supaya PATH yang baru terbaca.
exit /b 1
:java_petunjuk
echo   Pasang JDK 8 atau 17, misalnya Eclipse Temurin dari https://adoptium.net
echo   lalu set JAVA_HOME ke folder JDK tersebut dan jalankan ulang skrip ini.
exit /b 1

rem ---------------------------------------------------------------------------
rem  Maven: pakai mvn di PATH bila ada; kalau tidak, unduh Maven %MVN_VER%
rem  sekali ke .lims-run\maven dan pakai dari sana.
rem ---------------------------------------------------------------------------
:siapkan_maven
set "MVN_LOKAL=%RUN_DIR%\maven\apache-maven-%MVN_VER%\bin\mvn.cmd"
where mvn >nul 2>&1
if errorlevel 1 goto maven_lokal
for /f "delims=" %%m in ('where mvn.cmd 2^>nul') do (
    set "MVN_CMD=%%m"
    goto maven_ada
)
set "MVN_CMD=mvn"
goto maven_ada
:maven_lokal
if exist "%MVN_LOKAL%" (
    set "MVN_CMD=%MVN_LOKAL%"
    goto maven_ada
)
echo   Maven belum ada, mengunduh Apache Maven %MVN_VER% ...
if not exist "%RUN_DIR%\maven" mkdir "%RUN_DIR%\maven"
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; [Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; $zip='%RUN_DIR%\maven\maven.zip'; Invoke-WebRequest -UseBasicParsing -Uri 'https://archive.apache.org/dist/maven/maven-3/%MVN_VER%/binaries/apache-maven-%MVN_VER%-bin.zip' -OutFile $zip; Expand-Archive -Path $zip -DestinationPath '%RUN_DIR%\maven' -Force; Remove-Item $zip"
if not exist "%MVN_LOKAL%" (
    echo   [X] Gagal mengunduh Maven. Periksa koneksi internet atau pasang Maven
    echo       manual dari https://maven.apache.org lalu tambahkan ke PATH.
    exit /b 1
)
set "MVN_CMD=%MVN_LOKAL%"
:maven_ada
echo   OK  Maven: %MVN_CMD%
exit /b 0

rem ---------------------------------------------------------------------------
rem  Sinkron H2: Hibernate ddl-auto=update menyamakan skema dengan entity, dan
rem  seeder profil h2 mengisi data contoh saat boot. Di sini cukup menyiapkan
rem  folder dan, bila diminta, mengosongkan basis data lama.
rem ---------------------------------------------------------------------------
:sinkron_h2
if not exist "data-lokal" mkdir "data-lokal"
if not "%RESET_H2%"=="1" goto h2_tanpa_reset
echo   --reset-h2: basis data H2 lokal akan DIHAPUS dan diisi ulang.
choice /c YT /n /m "  Yakin hapus data-lokal\lims_lokal*? [Y/T]: "
if errorlevel 2 goto h2_tanpa_reset
del /q "data-lokal\lims_lokal.*" 2>nul
echo   OK  Basis data H2 lama dihapus.
:h2_tanpa_reset
if exist "data-lokal\lims_lokal.mv.db" (
    echo   OK  Basis data H2 ditemukan: data-lokal\lims_lokal.mv.db
) else (
    echo   OK  Basis data H2 baru akan dibuat dan diisi seeder saat boot pertama.
)
echo   OK  Skema disamakan otomatis dengan entity saat aplikasi start.
exit /b 0

rem ---------------------------------------------------------------------------
rem  Sinkron Oracle XE (Docker):
rem    a. sandi dari variabel lingkungan, config\oracle-lokal.env, atau ditanya
rem    b. docker compose up -d, tunggu status container "healthy"
rem    c. skema kosong -> jalankan sql\03_lims_oracle.sql
rem    d. jalankan sql\migration_*.sql yang belum tercatat di .lims-run
rem ---------------------------------------------------------------------------
:sinkron_oracle
where docker >nul 2>&1
if errorlevel 1 (
    echo   [X] Docker tidak ditemukan. Pasang Docker Desktop, atau pilih profil h2.
    exit /b 1
)
docker info >nul 2>&1
if errorlevel 1 (
    echo   [X] Docker belum berjalan. Buka Docker Desktop dulu, lalu ulangi.
    exit /b 1
)
set "COMPOSE=docker compose"
docker compose version >nul 2>&1
if errorlevel 1 set "COMPOSE=docker-compose"

if exist "%ORA_ENV%" (
    for /f "usebackq eol=# tokens=1,* delims==" %%a in ("%ORA_ENV%") do set "%%a=%%b"
)
set "SANDI_BARU=0"
if not defined ORACLE_PW_LOKAL (
    call :tanya_sandi ORACLE_PW_LOKAL "Sandi SYSTEM Oracle lokal"
    set "SANDI_BARU=1"
)
if not defined LIMS_PW_LOKAL (
    call :tanya_sandi LIMS_PW_LOKAL "Sandi user lims Oracle lokal"
    set "SANDI_BARU=1"
)
if not defined ORACLE_PW_LOKAL exit /b 1
if not defined LIMS_PW_LOKAL exit /b 1
if "%SANDI_BARU%"=="1" call :simpan_sandi

echo   Menyalakan container %ORA_CONTAINER% ...
%COMPOSE% -f "%ORA_COMPOSE%" up -d
if errorlevel 1 (
    echo   [X] docker compose gagal menyalakan Oracle XE.
    exit /b 1
)
call :tunggu_oracle || exit /b 1

set "ORA_CONN=lims/%LIMS_PW_LOKAL%@//localhost:1521/XE"
set "LIMS_ORA_URL=jdbc:oracle:thin:@//localhost:1521/XE"
set "LIMS_ORA_USER=lims"
set "LIMS_ORA_PW=%LIMS_PW_LOKAL%"

rem c. Skema sudah ada?
> "%RUN_DIR%\cek-skema.sql" (
    echo set heading off feedback off pagesize 0 verify off
    echo select count^(*^) from user_tables where table_name = 'LIMS_MASTER_ITEM';
    echo exit
)
set "JML_TABEL="
for /f "usebackq tokens=1" %%n in (`docker exec -i %ORA_CONTAINER% sqlplus -s -L "%ORA_CONN%" ^< "%RUN_DIR%\cek-skema.sql"`) do (
    if not defined JML_TABEL set "JML_TABEL=%%n"
)
echo %JML_TABEL%| findstr /r "^[0-9][0-9]*$" >nul
if errorlevel 1 (
    echo   [X] Tidak bisa masuk sebagai user lims. Jawaban Oracle: %JML_TABEL%
    echo       Bila sandi salah, hapus %ORA_ENV% lalu jalankan ulang.
    exit /b 1
)
if "%JML_TABEL%"=="0" (
    echo   Skema masih kosong, memasang sql\03_lims_oracle.sql ...
    call :jalankan_sql "sql\03_lims_oracle.sql" "ddl-awal"
) else (
    echo   OK  Skema lims sudah ada.
)

rem d. Migrasi berurutan menurut nama berkas (tanggal ada di nama).
if not exist "%ORA_DONE%" type nul > "%ORA_DONE%"
set "JML_MIGRASI=0"
for /f "delims=" %%f in ('dir /b /on "sql\migration_*.sql"') do call :migrasi_satu "%%f"
echo   OK  Migrasi baru dijalankan: %JML_MIGRASI%
exit /b 0

:tanya_sandi
set "%~1="
for /f "usebackq delims=" %%p in (`powershell -NoProfile -Command "$s=Read-Host '  %~2' -AsSecureString; [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($s))"`) do set "%~1=%%p"
if not defined %~1 echo   [X] Sandi tidak boleh kosong.
exit /b 0

:simpan_sandi
choice /c YT /n /m "  Simpan sandi ke %ORA_ENV% (diabaikan git) supaya tidak ditanya lagi? [Y/T]: "
if errorlevel 2 exit /b 0
if not exist "config" mkdir "config"
> "%ORA_ENV%" (
    echo # Sandi Oracle XE lokal untuk jalankan-lims.bat. Jangan di-commit.
    echo ORACLE_PW_LOKAL=%ORACLE_PW_LOKAL%
    echo LIMS_PW_LOKAL=%LIMS_PW_LOKAL%
)
echo   OK  Tersimpan di %ORA_ENV%
exit /b 0

:tunggu_oracle
echo   Menunggu Oracle siap (inisialisasi pertama bisa sampai 5-10 menit) ...
set /a "PUTARAN=0"
:tunggu_oracle_ulang
set "STATUS_ORA="
for /f "delims=" %%s in ('docker inspect -f "{{.State.Health.Status}}" %ORA_CONTAINER% 2^>nul') do set "STATUS_ORA=%%s"
if /i "%STATUS_ORA%"=="healthy" (
    echo   OK  Oracle XE siap.
    exit /b 0
)
set /a "PUTARAN+=1"
if %PUTARAN% GEQ 72 (
    echo   [X] Oracle belum siap setelah 12 menit. Status terakhir: %STATUS_ORA%
    echo       Lihat log: docker logs %ORA_CONTAINER%
    exit /b 1
)
echo       ... status: %STATUS_ORA%, cek lagi 10 detik
timeout /t 10 /nobreak >nul
goto tunggu_oracle_ulang

:migrasi_satu
findstr /x /c:"%~1" "%ORA_DONE%" >nul 2>&1
if not errorlevel 1 exit /b 0
echo   Migrasi %~1 ...
call :jalankan_sql "sql\%~1" "%~n1"
>> "%ORA_DONE%" echo %~1
set /a "JML_MIGRASI+=1"
exit /b 0

rem  jalankan_sql <berkas> <nama-log>: kirim berkas ke sqlplus di dalam
rem  container. Galat Oracle tidak menghentikan skrip (beberapa migrasi
rem  memang menolak bila kolomnya sudah ada); semuanya dicatat di log.
:jalankan_sql
set "SQL_TMP=%RUN_DIR%\sql-kirim.sql"
set "SQL_LOG=%RUN_DIR%\log\%~2.log"
> "%SQL_TMP%" (
    echo WHENEVER SQLERROR CONTINUE
    echo SET DEFINE OFF
    type "%~1"
    echo.
    echo EXIT
)
docker exec -i %ORA_CONTAINER% sqlplus -s -L "%ORA_CONN%" < "%SQL_TMP%" > "%SQL_LOG%" 2>&1
findstr /c:"ORA-" /c:"SP2-" "%SQL_LOG%" >nul
if errorlevel 1 (
    echo       OK
) else (
    echo       [!] Ada pesan galat Oracle, lihat %SQL_LOG%
    for /f "delims=" %%e in ('findstr /c:"ORA-" /c:"SP2-" "%SQL_LOG%"') do echo           %%e
)
exit /b 0


:gagal
echo.
echo  Proses berhenti. Perbaiki masalah di atas lalu jalankan ulang.
pause
endlocal
exit /b 1

:selesai
endlocal
exit /b 0
