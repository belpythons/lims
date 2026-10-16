package com.badak.laboratory.blims;

import com.badak.laboratory.model.User;
import com.badak.laboratory.repository.UserRepository;
import com.badak.laboratory.service.LdapService;
import com.badak.laboratory.blims.BlimsMasterItem;
import com.badak.laboratory.blims.BlimsRunsheet;
import com.badak.laboratory.blims.BlimsSample;
import com.badak.laboratory.blims.BlimsSampleTest;
import com.badak.laboratory.blims.BlimsService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;

@Controller
/* Tidak ada @RequestMapping tingkat-kelas: sebagian rute di kelas ini adalah
   halaman BERSAMA lintas module (/blims/account dipakai topbar SEMUA module),
   jadi tiap metode memakai path absolut supaya bisa dibedakan mana yang milik
   module Laboratory Data (/blims/laboratory/...) dan mana yang milik akar. */
public class BlimsController {
    private final BlimsService svc;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final LdapService ldapService;
    /** Data karyawan Oracle HR - SUMBER UTAMA pencarian karyawan.
     *  LDAP hanya untuk login, dan pembacaan direktorinya belum aktif. */
    /** Pencarian atasan (POS_REPORT_TO) + surel permintaan persetujuan. */
    private final BlimsApprovalMailService approvalMail;
    private final BlimsResultImporter importer;
    /** Pembaca khusus laporan "Gas Analysis Report" keluaran GC. */
    private final BlimsGcReader gcReader;
    private final BlimsOnDutyService onDuty;
    /** Jadwal pengambilan sample rutin Wet Lab (hari + shift per parameter). */
    private final BlimsRoutineSchedule jadwal;
    /** Metode uji dan alat yang boleh dipakai per parameter (R-17, R-18). */
    private final BlimsParamMapping petaParam;
    /** Spesifikasi &amp; TAT per sample point (13 Okt 2026), menimpa spesifikasi umum TEST. */
    private final BlimsSpecTitik specTitik;

    /**
     * Kalau true (bawaan), yang boleh menyetujui sebuah sample HANYA orang yang
     * memang tercatat sebagai atasan submitter-nya di Oracle HR â€” peran
     * MANAGER/SUPERVISOR saja tidak cukup. ADMIN tetap bisa sebagai jalan darurat.
     *
     * <p>Bisa dilonggarkan jadi false kalau ternyata ada akun atasan yang NIK-nya
     * belum terpetakan, supaya persetujuan tidak macet total sambil pemetaannya
     * dibereskan.
     */
    @Value("${blims.approval.hanya-atasan:true}")
    private boolean hanyaAtasan;

    /**
     * Sesudah Register, sample langsung di-submit ke atasan (permintaan client
     * 21 Agu 2026). Sebelumnya pendaftar harus turun ke tabel Sample List dan
     * menekan tombol Submit per baris - dua langkah untuk satu maksud.
     *
     * <p>Sengaja dibuat sebagai sakelar, bukan perilaku mati: kalau lab ternyata
     * ingin memeriksa dulu sebelum surel terkirim ke atasan, cukup set
     * {@code blims.register.auto-submit=false} di properties luar jar dan tombol
     * Submit manual berfungsi lagi seperti semula - tanpa build ulang.
     */
    @Value("${blims.register.auto-submit:true}")
    private boolean autoSubmitSesudahRegister;

    private static final List<String> MENU_STATUSES = Arrays.asList("Registered", "Received", "Prepared", "Tested", "Validated", "Approved", "Reported");

    /*
     * Struktur navigasi topbar horizontal (mirror pola BlimsQmsController.MENU),
     * dipakai oleh layout.html :: shell(active). String[] tiap item = {slug, nama, url} -
     * url eksplisit (bukan diturunkan dari slug) karena beberapa rute Laboratory Data
     * tidak mengikuti pola "/{slug}" (mis. access-system/access-password).
     * Reuse BlimsQmsController.Cat murni untuk bentuk data - tidak ada ketergantungan
     * ke data/isi QMS.
     */
    private static final List<BlimsQmsController.Cat> NAV_MENU = new ArrayList<BlimsQmsController.Cat>();
    static {
        BlimsQmsController.Cat overview = new BlimsQmsController.Cat("overview", "Overview");
        overview.items.add(new String[]{"dashboard", "Dashboard", "/laboratory"});
        overview.items.add(new String[]{"trending", "Trending Data", "/laboratory/trending"});
        overview.items.add(new String[]{"my-dashboard", "Your Own Dashboard", "/laboratory/my-dashboard"});
        /* 16-10: Routine Result - daftar hasil analisa rutin per jenis sampel.
           Elemen ke-4 = gaya baris di dropdown (grup / sub). */
        overview.items.add(new String[]{"routine-result", "Routine Result", "/laboratory/routine-result", "grup"});
        for (String[] j : BlimsRoutineResultController.JENIS) {
            overview.items.add(new String[]{"rr-" + j[0], j[1], "/laboratory/routine-result/" + j[0], "sub"});
        }

        BlimsQmsController.Cat workflow = new BlimsQmsController.Cat("workflow", "Sample Workflow");
        /* Pendaftaran rutin BUKAN entri menu sendiri. Ia satu tahap alur dengan
           Register Sample - menaruhnya sebagai baris terpisah di bawah "Register
           Sample" membuat Sample Workflow terbaca seolah ada dua tahap pendaftaran
           berurutan, padahal keduanya pintu masuk yang saling menggantikan.
           Halamannya tetap ada di /laboratory/register-routine dan dicapai lewat
           tab di sebelah kanan "Register Non-Routine Sample". */
        workflow.items.add(new String[]{"register", "Register Sample", "/laboratory/register"});
        /* Tahap persetujuan atasan submitter, DI ANTARA Register dan Reception:
           sample hanya boleh diterima Lab & EC setelah atasan menyetujui.
           Slug-nya "sample-approval" - jangan tertukar dengan "approval" di bawah,
           yang adalah persetujuan HASIL oleh Manager Lab & EC di ujung alur. */
        workflow.items.add(new String[]{"sample-approval", "Submit & Approval", "/laboratory/sample-approval"});
        workflow.items.add(new String[]{"reception", "Reception and Allocation", "/laboratory/reception"});
        workflow.items.add(new String[]{"preparation", "Preparation", "/laboratory/preparation"});
        workflow.items.add(new String[]{"result-entry", "Result Entry", "/laboratory/result-entry"});
        workflow.items.add(new String[]{"validation", "Validation", "/laboratory/validation"});
        workflow.items.add(new String[]{"approval", "Approval", "/laboratory/approval"});
        /* Namanya "Reporting" saja: tab Invoicing dibuang karena isinya daftar
           harga klien luar bawaan produk aslinya (AUD/GBP), dan nama menu yang
           menjanjikan fitur yang tidak ada adalah bentuk lain dari tombol mati. */
        workflow.items.add(new String[]{"reporting", "Reporting", "/laboratory/reporting"});

        BlimsQmsController.Cat laboratory = new BlimsQmsController.Cat("laboratory", "Laboratory");
        /* Seluruh sample lab per tahap. Layar kerja (Preparation, Result Entry)
           memuat pekerjaan sendiri sejak 26 Agu; gambaran menyeluruh -- yang tetap
           perlu, terutama untuk serah-terima antar shift -- ada di sini. */
        laboratory.items.add(new String[]{"samples", "List Sample", "/laboratory/samples"});
        laboratory.items.add(new String[]{"lab-management", "Fast Track", "/laboratory/lab-management"});
        laboratory.items.add(new String[]{"modules", "Procedure", "/laboratory/modules"});
        laboratory.items.add(new String[]{"shift-report", "Shift Report", "/laboratory/shift-report"});

        BlimsQmsController.Cat administration = new BlimsQmsController.Cat("administration", "Administration");
        administration.items.add(new String[]{"access-system", "Change System", "/laboratory/access/change-system"});
        administration.items.add(new String[]{"access-password", "Modify Password", "/laboratory/access/password"});
        administration.items.add(new String[]{"contact-person", "Contact Person", "/laboratory/contact-person"});
        administration.items.add(new String[]{"lab-layout", "Laboratory Layout", "/laboratory/lab-layout"});
        administration.items.add(new String[]{"access-ldap", "LDAP Directory", "/laboratory/access/ldap"});
        administration.items.add(new String[]{"access-parameter", "Master Parameter", "/laboratory/access/parameter"});
        // "Data Karyawan (HR)" DICABUT SELURUHNYA 26 Agu 2026 atas permintaan
        // client ("data HR itu ga resmi, jangan sampai muncul di BLIMS"). Halaman,
        // service, dan rutenya sudah tidak ada; /blims/media/hr sekarang mengantar
        // ke Media Center dengan keterangan, bukan 404 putih.

        NAV_MENU.add(overview);
        NAV_MENU.add(workflow);
        NAV_MENU.add(laboratory);
        NAV_MENU.add(administration);
    }

    /**
     * Submenu yang hanya boleh DILIHAT oleh ROLE_ADMIN.
     *
     * <p>Halaman-halamannya sendiri sudah menolak non-admin sejak awal
     * ({@code BlimsLdapStatusController} dan {@code BlimsParamAdminController}
     * mengembalikan {@code redirect:/blims}) - jadi ini bukan kontrol keamanan
     * baru, melainkan supaya menunya tidak lagi memancing klik yang pasti ditolak.
     * Keamanan tetap ditegakkan di controller, bukan di menu.
     */
    private static final Set<String> NAV_ADMIN_ONLY = new HashSet<>(Arrays.asList("access-ldap", "access-parameter"));

    /** dipakai template layout.html :: shell(active) untuk merender navigasi topbar. */
    public static List<BlimsQmsController.Cat> navMenu() {
        if (adminSekarang()) return NAV_MENU;
        List<BlimsQmsController.Cat> out = new ArrayList<BlimsQmsController.Cat>();
        for (BlimsQmsController.Cat c : NAV_MENU) {
            BlimsQmsController.Cat salinan = new BlimsQmsController.Cat(c.slug, c.name);
            for (String[] it : c.items) {
                // 14-10: editor Master Parameter (akun LDAP Lab) boleh melihat menunya walau bukan admin
                if (!NAV_ADMIN_ONLY.contains(it[0])
                        || ("access-parameter".equals(it[0]) && BlimsParamAdminController.editorSekarang())) salinan.items.add(it);
            }
            // kategori yang jadi kosong seluruhnya tidak perlu ditampilkan
            if (!salinan.items.isEmpty()) out.add(salinan);
        }
        return out;
    }

    /**
     * Peran pengguna yang sedang login, dibaca dari SecurityContextHolder.
     *
     * <p>Sengaja dibaca di sini, bukan lewat atribut model: fragment
     * {@code layout.html :: shell(active)} dipakai oleh PULUHAN handler di banyak
     * controller, dan menambah {@code model.addAttribute("isAdmin", ...)} di semua
     * tempat itu berarti satu handler yang terlupa langsung membuat menunya salah
     * secara senyap.
     */
    private static boolean adminSekarang() {
        org.springframework.security.core.Authentication a =
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.isAuthenticated() && a.getAuthorities().stream()
                .anyMatch(x -> "ROLE_ADMIN".equals(x.getAuthority()));
    }

    /**
     * Boleh menyetujui/menolak sample atas nama atasan pengguna.
     *
     * <p>Belum ada tabel hubungan atasan-bawahan di aplikasi ini (rencananya dari
     * kolom POS_REPORT_TO milik Oracle HR), jadi untuk sekarang haknya memakai
     * peran yang sudah dikenal SecurityConfig: ADMIN, MANAGER, SUPERVISOR.
     * Begitu RBAC berbasis HR terpasang, cukup ganti isi method ini.
     */
    private static boolean bolehSetujuAtasan() {
        org.springframework.security.core.Authentication a =
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !a.isAuthenticated()) return false;
        return a.getAuthorities().stream().anyMatch(x ->
                "ROLE_ADMIN".equals(x.getAuthority())
             || "ROLE_MANAGER".equals(x.getAuthority())
             || "ROLE_SUPERVISOR".equals(x.getAuthority()));
    }

    /* ==================================================================
       SIAPA BOLEH MENGUBAH PEKERJAAN SIAPA  (client 26 Agu 2026)

       "tiap analyst itu gabisa ... otak atik kerjaan para analyst lainnya,
       bisa lihat tapi gabisa otak atik gitu."

       Melihat tetap bebas: analis perlu tahu antrean lab secara keseluruhan,
       dan menyembunyikan pekerjaan orang lain justru membuat serah-terima
       antar shift jadi menebak. Yang dibatasi MENGUBAH.

       Aturannya satu kalimat: sample yang analisnya sudah ditetapkan hanya
       boleh diubah oleh analis itu sendiri, atau oleh supervisor ke atas.
       Sample yang belum punya analis boleh dikerjakan siapa saja -- kalau
       tidak, sample tanpa analis jadi tidak bisa disentuh siapa pun.

       Nama analis dicocokkan dengan NAMA LENGKAP akun, bukan username:
       pemilih analis menyimpan e.name dari data HR/LDAP, sementara principal
       berisi username login. Membandingkan keduanya langsung akan menolak
       semua orang.
       ================================================================== */

    /** Nama lengkap akun yang sedang login, atau username-nya kalau tidak ada. */
    private String namaSaya(Principal principal) {
        if (principal == null || principal.getName() == null) {
            return null;
        }
        User u = this.userRepository.findByUsername(principal.getName()).orElse(null);
        if (u != null && u.getFullName() != null && !u.getFullName().trim().isEmpty()) {
            return u.getFullName().trim();
        }
        return principal.getName();
    }

    /**
     * Boleh mengubah pekerjaan pada sample ini?
     *
     * @return null kalau boleh; kalau tidak, kalimat sebabnya
     */
    /** Sama seperti {@link #tolakUbahSample}, tapi dari id HASIL UJI. */
    private String tolakUbahTest(Long testId, Principal principal) {
        BlimsSampleTest x = this.svc.sampleTest(testId);
        if (x == null) {
            return "Parameter tidak ditemukan.";
        }
        return this.tolakUbah(x.getSample(), principal);
    }

    private String tolakUbahSample(Long sampleId, Principal principal) {
        BlimsSample s = this.svc.sample(sampleId);
        if (s == null) {
            return "Sample tidak ditemukan.";
        }
        return this.tolakUbah(s, principal);
    }

    private String tolakUbah(BlimsSample s, Principal principal) {
        if (s == null) {
            return "Sample tidak ditemukan.";
        }
        /* Supervisor ke atas selalu boleh: merekalah yang membereskan kalau
           analisnya berhalangan, dan tanpa jalan itu sample bisa terkunci
           permanen pada seseorang yang sedang cuti. */
        if (BlimsController.bolehSetujuAtasan()) {
            return null;
        }
        String analis = s.getAnalyst();
        if (analis == null || analis.trim().isEmpty()) {
            return null;   // belum ada yang ditunjuk
        }
        String saya = this.namaSaya(principal);
        if (saya != null && analis.trim().equalsIgnoreCase(saya)) {
            return null;
        }
        return "Sample " + s.getSampleCode() + " ditugaskan ke " + analis.trim()
                + ". Anda boleh melihatnya, tapi hanya analis itu atau supervisor"
                + " yang bisa mengubah hasilnya.";
    }

    /**
     * Menyisakan sample yang jadi urusan pengguna ini: miliknya sendiri, plus
     * yang analisnya belum ditetapkan. Supervisor ke atas melihat semuanya.
     *
     * <p>Syaratnya SENGAJA sama persis dengan {@link #tolakUbah}: layar kerja
     * yang memuat baris yang tidak boleh disentuh sama menyesatkannya dengan
     * layar yang menyembunyikan baris yang boleh.
     */
    private List<BlimsSample> punyaSaya(List<BlimsSample> semua, Principal principal) {
        if (BlimsController.bolehSetujuAtasan()) {
            return semua;
        }
        String saya = this.namaSaya(principal);
        List<BlimsSample> milik = new ArrayList<>();
        for (BlimsSample s : semua) {
            String a = s.getAnalyst();
            if (a == null || a.trim().isEmpty()
                    || (saya != null && a.trim().equalsIgnoreCase(saya))) {
                milik.add(s);
            }
        }
        return milik;
    }

    /** Satu kalimat penolakan untuk seluruh aksi Validation, supaya tidak berbeda-beda. */
    private static final String TOLAK_VALIDASI =
            "Hanya supervisor ke atas yang boleh memvalidasi hasil uji.";

    /**
     * Boleh MEMVALIDASI hasil uji (tahap Validation).
     *
     * <p>Sebelum ini tahap Validation sama sekali tidak memeriksa peran: siapa pun
     * yang bisa masuk aplikasi bisa memvalidasi hasil orang lain, termasuk analis
     * yang mengerjakannya sendiri. Untuk laboratorium yang hasilnya dipakai
     * mengambil keputusan operasi, itu bukan kelalaian kecil.
     *
     * <p>Aturannya: <b>semua supervisor</b> boleh memvalidasi - tidak harus
     * supervisor tertentu, tidak harus atasan si analis. Manajer dan admin ikut
     * boleh karena menutup pintu untuk peran yang lebih tinggi tidak masuk akal.
     * Pelepasan hasil di ujung alur ({@link #bolehLepasHasil}) tetap lebih ketat:
     * itu wilayah manajer.
     *
     * <p>Dipisah dari {@link #bolehSetujuAtasan()} walau isinya kebetulan sama
     * sekarang: keduanya menjawab pertanyaan yang berbeda ("boleh menyetujui
     * PERMINTAAN sample" vs "boleh memvalidasi HASIL"), dan begitu RBAC berbasis
     * Oracle HR terpasang keduanya hampir pasti berpisah.
     */
    private static boolean bolehValidasi() {
        return BlimsController.bolehSetujuAtasan();
    }

    /**
     * NIK karyawan milik akun yang sedang login, atau null kalau tidak bisa
     * ditentukan.
     *
     * <p>Untuk akun LDAP nilainya sudah terisi sendiri: {@code
     * LdapAuthenticationProvider} menyalin atribut NIK ke {@code User.employeeId}
     * saat login pertama. Akun lokal (mis. {@code admin}) tidak punya itu.
     */
    private String nikSaya(Principal principal) {
        if (principal == null || principal.getName() == null) {
            return null;
        }
        User u = this.userRepository.findByUsername(principal.getName()).orElse(null);
        if (u == null) {
            return null;
        }
        String nik = u.getEmployeeId();
        if (nik != null && !nik.trim().isEmpty()) {
            return nik.trim();
        }
        /* Cadangan "cocokkan nama persis di Oracle HR" DIBUANG bersama seluruh
           data HR. Akun lokal tanpa Employee Number sekarang memang tidak punya
           NIK, dan itu keadaan yang jujur -- NIK-nya diisi di Administration >
           Users kalau memang dibutuhkan. */
        return null;
    }

    /**
     * Boleh menyetujui/menolak SAMPLE INI.
     *
     * <p>Berbeda dari {@link #bolehSetujuAtasan()} yang cuma melihat peran:
     * di sini yang dicocokkan adalah orangnya. Sample menyimpan daftar NIK
     * atasan yang dibekukan saat submit ({@code superiorNikList}); siapa pun
     * dalam daftar itu berhak, karena mereka semua juga yang dikirimi surel.
     */
    private boolean bolehSetujuSample(BlimsSample s, String nikSaya) {
        if (s == null) {
            return false;
        }
        if (BlimsController.adminSekarang()) {
            return true;   // jalan darurat administratif
        }
        if (nikSaya != null && !nikSaya.isEmpty()) {
            if (nikSaya.equals(s.getSuperiorNik())) {
                return true;
            }
            String daftar = s.getSuperiorNikList();
            if (daftar != null) {
                for (String n : daftar.split(",")) {
                    if (nikSaya.equals(n.trim())) {
                        return true;
                    }
                }
            }
        }
        /* Kalau atasannya TIDAK KETEMU sama sekali, aturan ketat akan membuat
           sample menggantung selamanya menunggu orang yang tidak pernah ada.
           Terjadi untuk submitter yang cuma punya akun LDAP tanpa catatan di
           Oracle HR -- LDAP dipakai untuk login, tapi POS_REPORT_TO (dasar
           rantai persetujuan) hanya ada di HR. Untuk kasus itu haknya turun ke
           peran, bukan buntu. */
        if (BlimsController.tanpaAtasan(s)) {
            return BlimsController.bolehSetujuAtasan();
        }
        return !this.hanyaAtasan && BlimsController.bolehSetujuAtasan();
    }

    /** Atasan sample ini tidak berhasil ditentukan dari Oracle HR. */
    private static boolean tanpaAtasan(BlimsSample s) {
        return (s.getSuperiorNik() == null || s.getSuperiorNik().trim().isEmpty())
            && (s.getSuperiorNikList() == null || s.getSuperiorNikList().trim().isEmpty());
    }

    /** High Priority dan Critical sama-sama dianggap prioritas tinggi oleh kode lama. */
    private static boolean prioritasTinggi(String priority) {
        return "High Priority".equals(priority) || "Critical".equals(priority);
    }

    /**
     * Info tombol Back/Next untuk kategori "Sample Workflow" (Register Sample -&gt;
     * ... -&gt; Reporting and Invoicing), dipakai fragment layout.html ::
     * workflowNav(active) di bawah judul tiap halaman tahap.
     *
     * Urutannya diambil langsung dari kategori "workflow" di {@link #NAV_MENU} --
     * tidak ada urutan terpisah yang harus disinkronkan manual. Mengembalikan
     * peta dengan "dalamAlur"=false kalau {@code active} bukan bagian dari
     * kategori ini (mis. halaman Overview/Laboratory/Administration), sehingga
     * fragment-nya tahu harus menyembunyikan tombol.
     */
    public static Map<String, Object> workflowStep(String active) {
        java.util.LinkedHashMap<String, Object> out = new java.util.LinkedHashMap<String, Object>();
        out.put("dalamAlur", Boolean.FALSE);
        if (active == null || active.isEmpty()) return out;

        BlimsQmsController.Cat workflow = null;
        for (BlimsQmsController.Cat c : NAV_MENU) {
            if ("workflow".equals(c.slug)) { workflow = c; break; }
        }
        if (workflow == null) return out;

        int idx = -1;
        for (int i = 0; i < workflow.items.size(); i++) {
            if (workflow.items.get(i)[0].equals(active)) { idx = i; break; }
        }
        if (idx < 0) return out;

        out.put("dalamAlur", Boolean.TRUE);
        out.put("posisi", idx + 1);
        out.put("total", workflow.items.size());
        // Selalu isi keempat key ini (null kalau tidak berlaku) -- kalau key
        // sama sekali tidak ada, Spring MapAccessor.canRead() (yang memeriksa
        // containsKey) menyerah dan jatuh ke ReflectivePropertyAccessor yang
        // melempar EL1008E untuk "wf.prevUrl"/"wf.nextUrl" di template.
        out.put("prevUrl", null);
        out.put("prevNama", null);
        out.put("nextUrl", null);
        out.put("nextNama", null);
        if (idx > 0) {
            String[] p = workflow.items.get(idx - 1);
            out.put("prevUrl", p[2]);
            out.put("prevNama", p[1]);
        }
        if (idx < workflow.items.size() - 1) {
            String[] n = workflow.items.get(idx + 1);
            out.put("nextUrl", n[2]);
            out.put("nextNama", n[1]);
        }
        return out;
    }

    /** cari slug kategori yang memuat item {@code active}; dipakai untuk highlight tab kategori di topbar. */
    public static String activeCategoryFor(String active) {
        if (active == null) {
            return "";
        }
        for (BlimsQmsController.Cat c : NAV_MENU) {
            for (String[] it : c.items) {
                if (it[0].equals(active)) {
                    return c.slug;
                }
            }
        }
        return "";
    }

    /**
     * Pencarian orang untuk kotak Submitter (Register) dan pemilih Analis
     * (Allocation).
     *
     * <p><b>Oracle HR DICABUT 26 Agu 2026</b> atas permintaan client: <i>"data
     * HR itu ga resmi, jangan sampai muncul di BLIMS"</i>. Sebelum ini view
     * {@code HR_USER.PS_EMPL_ACTV_SIMPLE_V} jadi sumber utama, dan 577 nama
     * karyawan bisa muncul di layar tanpa ada seorang pun di lab yang pernah
     * memasukkannya ke aplikasi ini.
     *
     * <p>Sumbernya sekarang dua, keduanya milik aplikasi ini sendiri:
     * <ul>
     *   <li><b>Akun BLIMS</b> ({@code app_user}) - dibuat dan dinonaktifkan
     *       lewat Administration &gt; Users. Akun yang dinonaktifkan tidak ikut:
     *       menugaskan sample ke orang yang sudah tidak boleh masuk sama saja
     *       dengan menggantungkannya.</li>
     *   <li><b>LDAP</b> - sumber login resmi. Tidak menghasilkan apa-apa
     *       selama akun service-nya belum diisi, dan itu bukan kegagalan
     *       melainkan keadaan yang memang belum disiapkan.</li>
     * </ul>
     * Digabung lewat NIK supaya satu orang tidak muncul dua kali.
     */
    @GetMapping(value={"/laboratory/api/employees"})
    @ResponseBody
    public List<Map<String, String>> employees(@RequestParam(value="q") String q) {
        java.util.List<Map<String, String>> out = new java.util.ArrayList<>();
        java.util.Map<String, Map<String, String>> perNik = new java.util.LinkedHashMap<>();
        String cari = q == null ? "" : q.trim().toLowerCase(java.util.Locale.ROOT);
        if (cari.isEmpty()) {
            return out;
        }

        for (User u : this.userRepository.findAll()) {
            if (!u.isEnabled()) {
                continue;
            }
            String nama = u.getFullName() == null || u.getFullName().trim().isEmpty()
                    ? u.getUsername() : u.getFullName().trim();
            String nik = u.getEmployeeId() == null ? "" : u.getEmployeeId().trim();
            if (nama == null
                    || (!nama.toLowerCase(java.util.Locale.ROOT).contains(cari)
                        && !nik.toLowerCase(java.util.Locale.ROOT).contains(cari)
                        && !String.valueOf(u.getUsername()).toLowerCase(java.util.Locale.ROOT).contains(cari))) {
                continue;
            }
            Map<String, String> m = new java.util.LinkedHashMap<>();
            m.put("name", nama);
            m.put("nik", nik);
            m.put("email", u.getEmail() == null ? "" : u.getEmail());
            m.put("phone", u.getPhone() == null ? "" : u.getPhone());
            m.put("dept", u.getDepartment() == null ? "" : u.getDepartment());
            m.put("jabatan", "");
            m.put("section", "");
            out.add(m);
            if (!nik.isEmpty()) {
                perNik.put(nik.toUpperCase(java.util.Locale.ROOT), m);
            }
        }

        for (Map<String, String> l : this.ldapService.searchUsers(q)) {
            String nik = l.get("nik");
            String kunci = nik == null ? "" : nik.trim().toUpperCase(java.util.Locale.ROOT);
            Map<String, String> sudah = kunci.isEmpty() ? null : perNik.get(kunci);
            if (sudah != null) {
                /* hanya mengisi yang kosong -- akun BLIMS tetap yang menang */
                for (String k : new String[]{"phone", "email", "jabatan", "dept", "section"}) {
                    String v = l.get(k);
                    if (v != null && !v.trim().isEmpty()
                            && (sudah.get(k) == null || sudah.get(k).trim().isEmpty())) {
                        sudah.put(k, v);
                    }
                }
            } else {
                Map<String, String> m = new java.util.LinkedHashMap<>(l);
                m.putIfAbsent("phone", "");
                out.add(m);
                if (!kunci.isEmpty()) {
                    perNik.put(kunci, m);
                }
            }
        }
        return out;
    }

    @GetMapping(value={"/laboratory/api/notifications"})
    @ResponseBody
    public List<String> apiNotifications() {
        return this.collectNotifications(30L);
    }

    /**
     * Isi panel dropdown lonceng (static/js/blims-notif.js). Sumbernya SAMA
     * dengan {@link #apiNotifications()} - batas waktu sampel lalu catatan
     * REJECT / BACK TO ANALYST, maksimal 30 - hanya bentuknya terstruktur
     * supaya tiap baris bisa diberi warna dan tautan ke sampelnya.
     */
    @GetMapping(value={"/laboratory/api/notifications/panel"})
    @ResponseBody
    public Map<String, Object> apiNotificationPanel() {
        final long batas = 30L;
        java.util.ArrayList<Map<String, Object>> items = new java.util.ArrayList<Map<String, Object>>();
        int over = 0;
        for (Map<String, Object> d : this.deadlineSamples(batas)) {
            if ((long) items.size() >= batas) break;
            if ("over".equals(d.get("kelas"))) ++over;
            String kode = String.valueOf(d.get("sampleCode"));
            Map<String, Object> m = new java.util.LinkedHashMap<String, Object>();
            m.put("kelas", d.get("kelas"));
            m.put("badge", d.get("label"));
            m.put("title", kode);
            m.put("prioritas", d.get("prioritas"));
            m.put("meta", d.get("status") + " \u00b7 target " + d.get("target"));
            m.put("href", notifHref(kode));
            items.add(m);
        }
        for (String ln : this.rejectNotes(batas)) {
            if ((long) items.size() >= batas) break;
            int i = ln.indexOf(" \u2014 ");
            String kode = i > 0 ? ln.substring(0, i) : "";
            Map<String, Object> m = new java.util.LinkedHashMap<String, Object>();
            m.put("kelas", "reject");
            m.put("badge", "Dikembalikan");
            m.put("title", kode.isEmpty() ? "Catatan sampel" : kode);
            m.put("prioritas", Boolean.FALSE);
            m.put("meta", i > 0 ? ln.substring(i + 3) : ln);
            m.put("href", notifHref(kode));
            items.add(m);
        }
        Map<String, Object> out = new java.util.LinkedHashMap<String, Object>();
        out.put("count", items.size());
        out.put("over", over);
        out.put("items", items);
        return out;
    }

    /** tautan baris notifikasi: Fast Track tersaring pada kode sampelnya. */
    private static String notifHref(String kode) {
        if (kode == null || kode.isEmpty()) return "/blims/laboratory/notifications";
        try {
            return "/blims/laboratory/lab-management?sampleCode=" + java.net.URLEncoder.encode(kode, "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) {
            return "/blims/laboratory/notifications";
        }
    }

    @GetMapping(value={"/laboratory/notifications"})
    public String notificationsPage(Model model) {
        model.addAttribute("active", "notifications");
        /* hanya catatan REJECT / BACK TO ANALYST di sini; baris batas waktu
           dikirim terpisah sebagai "deadlines" supaya tidak tampil dua kali. */
        model.addAttribute("notifications", this.rejectNotes(200L));
        /* daftar batas waktu dikirim terpisah dalam bentuk terstruktur supaya
           halamannya bisa menampilkan tabel, bukan hanya baris teks. */
        List<Map<String, Object>> dl = this.deadlineSamples(200L);
        model.addAttribute("deadlines", dl);
        int over = 0, today = 0;
        for (Map<String, Object> d : dl) {
            if ("over".equals(d.get("kelas"))) ++over;
            else if ("today".equals(d.get("kelas"))) ++today;
        }
        model.addAttribute("dlOver", over);
        model.addAttribute("dlToday", today);
        model.addAttribute("dlTotal", dl.size());
        return "blims/notifications";
    }

    /**
     * Isi lonceng notifikasi Laboratory Data.
     *
     * Dua sumber, batas waktu lebih dulu karena paling mendesak:
     *   1. sampel yang batas penyelesaiannya terlewat / tinggal <= 7 hari,
     *   2. catatan REJECT / BACK TO ANALYST pada kolom notes (perilaku lama).
     *
     * Balikannya tetap List<String>: lonceng di layout.html hanya memakai
     * list.length untuk badge, jadi bentuk ini TIDAK boleh diubah.
     */
    private List<String> collectNotifications(long limit) {
        java.util.ArrayList<String> out = new java.util.ArrayList<String>();
        for (Map<String, Object> d : this.deadlineSamples(limit)) {
            if ((long)out.size() >= limit) break;
            out.add(String.valueOf(d.get("label")) + " \u2014 " + String.valueOf(d.get("sampleCode"))
                    + " (" + String.valueOf(d.get("status")) + ")"
                    + (Boolean.TRUE.equals(d.get("prioritas")) ? " [PRIORITAS]" : "")
                    + ", target " + String.valueOf(d.get("target")));
        }
        for (String ln : this.rejectNotes(limit)) {
            if ((long)out.size() >= limit) break;
            out.add(ln);
        }
        return out;
    }

    /** perilaku lama: baris catatan yang memuat REJECT / BACK TO ANALYST */
    private List<String> rejectNotes(long limit) {
        return this.svc.findSamples(null, null, null, null, null, null, null, null).stream().filter(s -> s.getNotes() != null && (s.getNotes().contains("REJECT") || s.getNotes().contains("BACK TO ANALYST"))).flatMap(s -> java.util.Arrays.stream(s.getNotes().split("\n")).filter(ln -> ln.contains("REJECT") || ln.contains("BACK TO ANALYST")).map(ln -> s.getSampleCode() + " \u2014 " + ln.trim())).limit(limit).collect(Collectors.toList());
    }

    /* ==================================================================
       Peringatan batas waktu penyelesaian sampel.

       Sampel menyimpan Target Completion Date (dan Due Date) sejak lama, tetapi
       sebelum ini tidak ada satu pun tempat yang mengingatkan kalau batasnya
       terlewat -- lonceng hanya berisi catatan REJECT. Akibatnya keterlambatan
       baru ketahuan saat orang membuka sampelnya satu per satu.
       ================================================================== */

    /** Reported = akhir siklus; sesudah itu tidak perlu diingatkan lagi. */
    private static boolean sampelSelesai(String status) {
        return status != null && status.trim().equalsIgnoreCase("Reported");
    }

    /**
     * Sampel yang batas waktunya terlewat atau tinggal <= 7 hari, paling
     * mendesak di atas. Batas waktu diambil dari Target Completion Date; kalau
     * kosong dipakai Due Date (ditandai lewat flag dariDueDate supaya jelas
     * angkanya berasal dari mana).
     */
    private List<Map<String, Object>> deadlineSamples(long limit) {
        java.util.ArrayList<Map<String, Object>> out = new java.util.ArrayList<Map<String, Object>>();
        LocalDate hariIni = LocalDate.now();
        for (BlimsSample s : this.svc.findSamples(null, null, null, null, null, null, null, null)) {
            if (sampelSelesai(s.getStatus())) continue;
            LocalDate target = s.getTargetCompletionDate() != null ? s.getTargetCompletionDate() : s.getDueDate();
            if (target == null) continue;
            long sisa = java.time.temporal.ChronoUnit.DAYS.between(hariIni, target);
            if (sisa > 7L) continue;
            String kelas;
            String label;
            if (sisa < 0L) {
                kelas = "over";
                label = "Terlewat " + -sisa + " hari";
            } else if (sisa == 0L) {
                kelas = "today";
                label = "Jatuh tempo hari ini";
            } else if (sisa <= 3L) {
                kelas = "soon";
                label = sisa + " hari lagi";
            } else {
                kelas = "week";
                label = sisa + " hari lagi";
            }
            java.util.LinkedHashMap<String, Object> m = new java.util.LinkedHashMap<String, Object>();
            m.put("sampleCode", txt(s.getSampleCode()));
            m.put("batchCode", txt(s.getBatchCode()));
            m.put("substance", txt(s.getSubstanceCode()));
            m.put("submitter", txt(s.getSubmitterCode()));
            m.put("status", txt(s.getStatus()));
            m.put("analyst", txt(s.getAnalyst()));
            m.put("target", target.toString());
            m.put("targetTime", txt(s.getTargetCompletionTime()));
            m.put("dariDueDate", s.getTargetCompletionDate() == null);
            m.put("prioritas", s.isHighPriority());
            m.put("sisa", sisa);
            m.put("kelas", kelas);
            m.put("label", label);
            out.add(m);
        }
        /* paling mendesak di atas; kalau sisa harinya sama, prioritas tinggi dulu */
        out.sort(java.util.Comparator.comparingLong((Map<String, Object> x) -> (Long)x.get("sisa")).thenComparingInt(x -> Boolean.TRUE.equals(x.get("prioritas")) ? 0 : 1));
        if ((long)out.size() > limit && limit > 0L) {
            return new java.util.ArrayList<Map<String, Object>>(out.subList(0, (int)limit));
        }
        return out;
    }

    private static String txt(String v) {
        return v == null ? "" : v.trim();
    }

    @GetMapping(value={"/laboratory/api/substance-params"})
    @ResponseBody
    public List<Map<String, String>> substanceParams(@RequestParam(value="code") String code) {
        java.util.ArrayList<Map<String, String>> out = new java.util.ArrayList<Map<String, String>>();
        String c2 = this.svc.masters("SUBSTANCE").stream().filter(m -> Objects.equals(m.getCode(), code)).map(BlimsMasterItem::getC2).findFirst().orElse(null);
        if (c2 == null || c2.trim().isEmpty()) {
            return out;
        }
        for (String raw : c2.split(",")) {
            String c = raw.trim();
            if (c.isEmpty()) continue;
            String name = this.svc.masters("TEST").stream().filter(t -> Objects.equals(t.getCode(), c)).map(BlimsMasterItem::getName).findFirst().orElse(c);
            java.util.LinkedHashMap<String, String> m = new java.util.LinkedHashMap<String, String>();
            m.put("code", c);
            m.put("name", name);
            out.add(m);
        }
        return out;
    }

    @GetMapping(value={"/laboratory/api/substance-detail"})
    @ResponseBody
    public Map<String, Object> substanceDetail(@RequestParam(value="code") String code) {
        java.util.LinkedHashMap<String, Object> res = new java.util.LinkedHashMap<String, Object>();
        BlimsMasterItem sub = this.svc.masters("SUBSTANCE").stream().filter(m -> Objects.equals(m.getCode(), code)).findFirst().orElse(null);
        res.put("code", code);
        res.put("name", sub != null && sub.getName() != null ? sub.getName() : "");
        res.put("sampleType", sub != null && sub.getC1() != null ? sub.getC1() : "");
        // Plant/Unit/Sub Unit melekat di master Substance (c3/c4/c5) - auto-isi ke form.
        res.put("plant", sub != null && sub.getC3() != null ? sub.getC3() : "");
        res.put("unit", sub != null && sub.getC4() != null ? sub.getC4() : "");
        res.put("subUnit", sub != null && sub.getC5() != null ? sub.getC5() : "");
        java.util.ArrayList<Map<String, String>> params = new java.util.ArrayList<Map<String, String>>();
        String c2 = sub != null ? sub.getC2() : null;
        if (c2 != null && !c2.trim().isEmpty()) {
            List<BlimsMasterItem> testMasters = this.svc.masters("TEST");
            for (String raw : c2.split(",")) {
                String c = raw.trim();
                if (c.isEmpty()) continue;
                BlimsMasterItem t = this.specTitik.efektif(testMasters.stream().filter(x -> Objects.equals(x.getCode(), c)).findFirst().orElse(null), sub == null ? null : sub.getCode());
                java.util.LinkedHashMap<String, String> m = new java.util.LinkedHashMap<String, String>();
                m.put("code", c);
                m.put("name", t != null && t.getName() != null ? t.getName() : c);
                m.put("unit", t != null && t.getC4() != null ? t.getC4() : "");
                String spec = "";
                Double tmn = t != null ? t.getNum1() : null, tmx = t != null ? t.getNum2() : null;
                if (tmn != null && tmx != null) spec = fmtNum(tmn) + " – " + fmtNum(tmx);
                else if (tmn != null) spec = "≥ " + fmtNum(tmn);
                else if (tmx != null) spec = "≤ " + fmtNum(tmx);
                m.put("spec", spec);
                params.add(m);
            }
        }
        res.put("params", params);
        return res;
    }

    @PostMapping(value={"/laboratory/allocation/assign-analyst/{id}"})
    public String assignAnalyst(@PathVariable Long id, @RequestParam(required=false) String analyst, RedirectAttributes ra) {
        this.svc.assignAnalyst(id, analyst);
        boolean ada = analyst != null && !analyst.trim().isEmpty();
        ra.addFlashAttribute("flash", ada
                ? "Analis ditetapkan: " + analyst.trim() + ". Sample sudah masuk antrean Preparation."
                : "Analis dikosongkan.");
        /* Sesudah analisnya ditetapkan, pekerjaannya memang berlanjut di
           Preparation -- itu tahap berikutnya, dan analis yang ditunjuk tidak
           punya urusan lagi di layar Reception. Kalau analisnya justru
           dikosongkan, tetap di Reception karena penetapannya belum selesai. */
        return ada ? "redirect:/laboratory/preparation?selected=" + id
                   : "redirect:/laboratory/reception?tab=allocation";
    }

    /**
     * Menetapkan SATU analis untuk beberapa sample sekaligus.
     *
     * <p>Rute lama per-sample tetap hidup: ia masih dipakai dari layar lain, dan
     * menghapus rute yang mungkin masih dipanggil adalah cara membuat tombol
     * mati diam-diam.
     */
    /** Tahap yang bisa dilihat di List Sample: nama layar -> status penyusunnya. */
    private static final Map<String, List<String>> TAHAP_DAFTAR;
    /** Tahap -> layar kerja tempat sample itu benar-benar dikerjakan. */
    private static final Map<String, String> TAHAP_LAYAR;
    static {
        Map<String, List<String>> d = new LinkedHashMap<>();
        d.put("Registration", Arrays.asList("Registered"));
        d.put("Submit & Approval", Arrays.asList("Submitted"));
        d.put("Reception & Allocation", Arrays.asList("Approved by Superior"));
        d.put("Preparation", Arrays.asList("Received"));
        d.put("Result Entry", Arrays.asList("Prepared"));
        d.put("Validation", Arrays.asList("Tested"));
        d.put("Approval", Arrays.asList("Validated"));
        d.put("Reporting", Arrays.asList("Approved", "Reported"));
        d.put("Rejected", Arrays.asList("Rejected by Lab", "Rejected"));
        TAHAP_DAFTAR = Collections.unmodifiableMap(d);
        Map<String, String> l = new LinkedHashMap<>();
        l.put("Registration", "/laboratory/register");
        l.put("Submit & Approval", "/laboratory/sample-approval");
        l.put("Reception & Allocation", "/laboratory/reception");
        l.put("Preparation", "/laboratory/preparation");
        l.put("Result Entry", "/laboratory/result-entry");
        l.put("Validation", "/laboratory/validation");
        l.put("Approval", "/laboratory/approval");
        l.put("Reporting", "/laboratory/reporting");
        l.put("Rejected", "/laboratory/reception");
        TAHAP_LAYAR = Collections.unmodifiableMap(l);
    }

    @GetMapping(value={"/laboratory/samples"})
    public String daftarSample(@RequestParam(required=false) String tahap,
                               @RequestParam(required=false) String dari,
                               @RequestParam(required=false) String sampleCode,
                               @RequestParam(required=false) String substance,
                               @RequestParam(required=false) String analyst,
                               @RequestParam(required=false, defaultValue="semua") String jenis,
                               @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
                               @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
                               Principal principal, Model model) {
        model.addAttribute("active", "samples");
        this.addMasters(model);
        this.addFilters(model, sampleCode, substance, null, from, to, jenis);

        String dipakai = tahap != null && TAHAP_DAFTAR.containsKey(tahap.trim())
                ? tahap.trim() : "Preparation";

        /* Angka di tiap tombol tahap dihitung dari SELURUH lab, bukan dari
           daftar yang sedang tampil: layar ini justru dibuat supaya orang bisa
           melihat keadaan lab seluruhnya. */
        Map<String, Integer> jumlahTahap = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> e : TAHAP_DAFTAR.entrySet()) {
            jumlahTahap.put(e.getKey(), Integer.valueOf(
                    this.svc.findSamples(null, null, null, e.getValue(), null, null, null, null).size()));
        }
        model.addAttribute("jumlahTahap", jumlahTahap);
        model.addAttribute("tahap", dipakai);
        model.addAttribute("layarTahap", TAHAP_LAYAR.get(dipakai));

        /* Tombol kembali ke layar ASAL. Client: "misalkan saya buka di
           preparation, yahh kembali ke preparation gitu. jangan malah pindah ke
           section lain."

           Yang dikirim NAMA TAHAP, bukan URL, dan alamatnya dicari sendiri di
           TAHAP_LAYAR. Menerima URL dari parameter berarti alamat mana pun bisa
           dititipkan lewat tautan -- termasuk alamat di luar aplikasi ini.
           Nama tahap yang tidak dikenal diperlakukan sebagai tidak ada asal,
           bukan sebagai kesalahan: halaman ini juga bisa dibuka langsung dari
           menu Laboratory, dan waktu itu memang tidak ada tempat untuk kembali. */
        String asal = dari != null && TAHAP_LAYAR.containsKey(dari.trim()) ? dari.trim() : null;
        model.addAttribute("dari", asal);
        model.addAttribute("kembaliUrl", asal == null ? null : TAHAP_LAYAR.get(asal));
        model.addAttribute("kembaliNama", asal);

        List<BlimsSample> daftar = this.svc.findSamples(sampleCode, substance, null,
                TAHAP_DAFTAR.get(dipakai), null, from, to, null);

        /* Rutin / non-rutin: penyaringnya di sini, bukan di query, karena
           "rutin" dibaca dari nomor RLS dan bukan kolom tersendiri. */
        String jenisDipakai = jenis == null ? "semua" : jenis.trim().toLowerCase(java.util.Locale.ROOT);
        if ("rutin".equals(jenisDipakai) || "non".equals(jenisDipakai)) {
            boolean mauRutin = "rutin".equals(jenisDipakai);
            List<BlimsSample> saring = new ArrayList<>();
            for (BlimsSample s : daftar) {
                if (s.isRutin() == mauRutin) {
                    saring.add(s);
                }
            }
            daftar = saring;
        }
        if (analyst != null && !analyst.trim().isEmpty()) {
            List<BlimsSample> saring = new ArrayList<>();
            for (BlimsSample s : daftar) {
                if (s.getAnalyst() != null
                        && s.getAnalyst().toLowerCase(java.util.Locale.ROOT)
                            .contains(analyst.trim().toLowerCase(java.util.Locale.ROOT))) {
                    saring.add(s);
                }
            }
            daftar = saring;
        }
        model.addAttribute("jenis", jenisDipakai);
        model.addAttribute("fAnalyst", analyst == null ? "" : analyst);
        model.addAttribute("samples", daftar);

        /* Sample mana yang boleh DIKERJAKAN pengguna ini. Dihitung sekali di
           sini, bukan ditebak template dari peran: jawabannya persis jawaban
           penjaga yang akan menolak nanti, jadi tombol yang tampil selalu
           tombol yang benar-benar bekerja. */
        Map<Long, Boolean> bolehKerja = new LinkedHashMap<>();
        for (BlimsSample s : daftar) {
            bolehKerja.put(s.getId(), Boolean.valueOf(this.tolakUbah(s, principal) == null));
        }
        model.addAttribute("bolehKerja", bolehKerja);
        model.addAttribute("lihatSemua", Boolean.valueOf(BlimsController.bolehSetujuAtasan()));
        return "blims/samples";
    }

    @PostMapping(value={"/laboratory/allocation/assign-analyst-multi"})
    public String assignAnalystMulti(@RequestParam(required=false) List<Long> ids,
                                     @RequestParam(required=false) String analyst,
                                     RedirectAttributes ra) {
        if (ids == null || ids.isEmpty()) {
            ra.addFlashAttribute("flashError", "Belum ada sample yang dicentang.");
            return "redirect:/laboratory/reception?tab=allocation";
        }
        boolean ada = analyst != null && !analyst.trim().isEmpty();
        for (Long id : ids) {
            this.svc.assignAnalyst(id, analyst);
        }
        if (!ada) {
            ra.addFlashAttribute("flash", "Analis dikosongkan untuk " + ids.size() + " sample.");
            return "redirect:/laboratory/reception?tab=allocation";
        }
        ra.addFlashAttribute("flash", ids.size() + " sample ditetapkan ke " + analyst.trim()
                + " dan sudah masuk antrean Preparation.");
        /* Satu sample -> langsung ke sample itu. Banyak sample -> ke daftar
           Preparation tanpa memilih salah satunya: memilihkan yang pertama
           berarti menebak mana yang mau dikerjakan lebih dulu. */
        return ids.size() == 1
                ? "redirect:/laboratory/preparation?selected=" + ids.get(0)
                : "redirect:/laboratory/preparation";
    }

    @GetMapping(value={"/laboratory/api/sample-detail/{id}"})
    @ResponseBody
    public Map<String, Object> sampleDetail(@PathVariable Long id) {
        java.util.LinkedHashMap<String, Object> r = new java.util.LinkedHashMap<String, Object>();
        BlimsSample s = this.svc.sample(id);
        if (s == null) {
            return r;
        }
        String subName = this.svc.masters("SUBSTANCE").stream().filter(m -> Objects.equals(m.getCode(), s.getSubstanceCode())).map(BlimsMasterItem::getName).findFirst().orElse("");
        r.put("sampleCode", s.getSampleCode() == null ? "" : s.getSampleCode());
        r.put("status", s.getStatus() == null ? "" : s.getStatus());
        r.put("batchCode", s.getBatchCode() == null ? "" : s.getBatchCode());
        r.put("submitter", s.getSubmitterCode() == null ? "" : s.getSubmitterCode());
        r.put("analyst", s.getAnalyst() == null ? "" : s.getAnalyst());
        r.put("submitterEmail", s.getSubmitterEmail() == null ? "" : s.getSubmitterEmail());
        r.put("submitterPhone", s.getSubmitterPhone() == null ? "" : s.getSubmitterPhone());
        r.put("substanceCode", s.getSubstanceCode() == null ? "" : s.getSubstanceCode());
        r.put("substanceName", subName == null ? "" : subName);
        r.put("sampleType", s.getSampleType() == null ? "" : s.getSampleType());
        r.put("sampleSize", s.getSampleSize() == null ? "" : s.getSampleSize() + " " + (s.getSizeUnit() == null ? "" : s.getSizeUnit()));
        r.put("containerType", s.getContainerType() == null ? "" : s.getContainerType());
        r.put("site", s.getSite() == null ? "" : s.getSite());
        r.put("lotNumber", s.getLotNumber() == null ? "" : s.getLotNumber());
        r.put("dateOfSampling", s.getDateOfSampling() == null ? "" : s.getDateOfSampling().toString());
        r.put("dueDate", s.getDueDate() == null ? "" : s.getDueDate().toString());
        r.put("description", s.getDescription() == null ? "" : s.getDescription());

        /* Ditambahkan 26 Agu 2026 (client: "di sample detail itu kayak kurang
           menurutku, kayak ga detail dan kurang update"). Yang hilang sebelumnya
           justru yang paling sering ditanyakan orang tentang sebuah sample:
           dari plant mana, sepenting apa, kapan harus selesai, dan sudah lewat
           tangan siapa saja. Semua di-put walau kosong -- sisi JS membacanya
           tanpa syarat. */
        r.put("plant", n(s.getPlant()));
        r.put("unit", n(s.getUnitName()));
        r.put("subUnit", n(s.getSubUnit()));
        r.put("priority", n(s.getPriority()));
        r.put("analysisType", n(s.getAnalysisType()));
        r.put("source", n(s.getSource()));
        r.put("targetCompletion", (s.getTargetCompletionDate() == null ? ""
                : s.getTargetCompletionDate().toString())
                + (s.getTargetCompletionTime() == null ? "" : " " + s.getTargetCompletionTime()));
        r.put("timeSampled", n(s.getTimeSampled()));
        r.put("registeredAt", s.getRegisteredAt() == null ? "" : waktuRingkas(s.getRegisteredAt()));
        r.put("registeredBy", n(s.getRegisteredBy()));
        r.put("submittedAt", s.getSubmittedAt() == null ? "" : waktuRingkas(s.getSubmittedAt()));
        r.put("superiorApprovedAt", s.getSuperiorApprovedAt() == null ? "" : waktuRingkas(s.getSuperiorApprovedAt()));
        r.put("superiorName", n(s.getSuperiorName()));
        r.put("receivedAt", s.getReceivedAt() == null ? "" : waktuRingkas(s.getReceivedAt()));
        r.put("preparedAt", s.getPreparedAt() == null ? "" : waktuRingkas(s.getPreparedAt()));
        r.put("approvedAt", s.getApprovedAt() == null ? "" : waktuRingkas(s.getApprovedAt()));
        r.put("approvedBy", n(s.getApprovedBy()));
        List<BlimsSampleTest> tests = this.svc.testsOf(id);
        List<BlimsMasterItem> tm = this.svc.masters("TEST");
        java.util.ArrayList<Map<String, String>> params = new java.util.ArrayList<Map<String, String>>();
        for (BlimsSampleTest t : tests) {
            BlimsMasterItem m = this.specTitik.efektif(tm.stream().filter(x -> Objects.equals(x.getCode(), t.getTestCode())).findFirst().orElse(null), t);
            java.util.LinkedHashMap<String, String> p = new java.util.LinkedHashMap<String, String>();
            p.put("code", t.getTestCode() == null ? "" : t.getTestCode());
            p.put("name", t.getDescription() != null ? t.getDescription() : (m != null && m.getName() != null ? m.getName() : (t.getTestCode() == null ? "" : t.getTestCode())));
            p.put("unit", m != null && m.getC4() != null ? m.getC4() : (t.getResultUnits() != null ? t.getResultUnits() : ""));
            String spec = "";
            Double smn = m != null ? m.getNum1() : null, smx = m != null ? m.getNum2() : null;
            if (smn != null && smx != null) spec = fmtNum(smn) + " – " + fmtNum(smx);
            else if (smn != null) spec = "≥ " + fmtNum(smn);
            else if (smx != null) spec = "≤ " + fmtNum(smx);
            p.put("spec", spec);
            p.put("result", t.getResult() != null ? t.getResult() : "");
            p.put("tstatus", t.getStatus() != null ? t.getStatus() : "");
            /* Metode, alat, dan penanda di luar spesifikasi. Sebuah hasil uji
               tanpa keterangan metode dan alatnya bukan hasil uji yang bisa
               dipertanggungjawabkan, dan angka di luar batas yang tidak ditandai
               harus dihitung ulang sendiri oleh yang membacanya. */
            p.put("metode", n(t.getMetodeUji()));
            p.put("alat", n(t.getInstrument()));
            p.put("remark", n(t.getRemark()));
            p.put("olehIsi", n(t.getEnteredBy()));
            p.put("olehValidasi", n(t.getValidatedBy()));
            Double v = parseNum(t.getResult());
            p.put("off", String.valueOf(v != null
                    && ((smn != null && v < smn) || (smx != null && v > smx))));
            params.add(p);
        }
        r.put("params", params);
        return r;
    }

    @GetMapping(value={"/laboratory/api/sample-params/{id}"})
    @ResponseBody
    public List<Map<String, Object>> sampleParams(@PathVariable Long id) {
        java.util.ArrayList<Map<String, Object>> out = new java.util.ArrayList<Map<String, Object>>();
        BlimsSample s = this.svc.sample(id);
        if (s == null) {
            return out;
        }
        List<BlimsSampleTest> tests = this.svc.testsOf(id);
        java.util.LinkedHashSet<String> codes = new java.util.LinkedHashSet<String>();
        String c2 = this.svc.masters("SUBSTANCE").stream().filter(m -> Objects.equals(m.getCode(), s.getSubstanceCode())).map(BlimsMasterItem::getC2).findFirst().orElse(null);
        if (c2 != null) {
            for (String c : c2.split(",")) {
                String t = c.trim();
                if (!t.isEmpty()) codes.add(t);
            }
        }
        for (BlimsSampleTest t : tests) {
            codes.add(t.getTestCode());
        }
        for (String code : codes) {
            BlimsSampleTest ex = tests.stream().filter(t -> Objects.equals(t.getTestCode(), code)).findFirst().orElse(null);
            String name = this.svc.masters("TEST").stream().filter(t -> Objects.equals(t.getCode(), code)).map(BlimsMasterItem::getName).findFirst().orElse(code);
            java.util.LinkedHashMap<String, Object> m = new java.util.LinkedHashMap<String, Object>();
            m.put("code", code);
            m.put("name", name);
            m.put("checked", ex != null);
            m.put("locked", ex != null && ex.getResult() != null && !ex.getResult().trim().isEmpty());
            m.put("other", false);
            out.add(m);
        }
        for (BlimsMasterItem tm : this.svc.masters("TEST")) {
            if (codes.contains(tm.getCode())) continue;
            java.util.LinkedHashMap<String, Object> m = new java.util.LinkedHashMap<String, Object>();
            m.put("code", tm.getCode());
            m.put("name", tm.getName());
            m.put("checked", false);
            m.put("locked", false);
            m.put("other", true);
            out.add(m);
        }
        return out;
    }

    @PostMapping(value={"/laboratory/sample/params/{id}"})
    public String saveSampleParams(@PathVariable Long id, @RequestParam(required=false) List<String> parameters, @RequestParam(required=false) String back, Principal principal, RedirectAttributes ra) {
        String tolakParam = this.tolakUbahSample(id, principal);
        if (tolakParam != null) {
            ra.addFlashAttribute("flashError", tolakParam);
            return "redirect:" + BlimsController.safeBack(back);
        }
        this.svc.syncSampleTests(id, parameters != null ? parameters : Collections.emptyList());
        ra.addFlashAttribute("flash", "Sample parameters updated");
        return "redirect:" + BlimsController.safeBack(back);
    }

    private void attachSelectedTests(BlimsSample s, List<String> codes) {
        int order = 1;
        java.util.Set<String> seen = new java.util.HashSet<String>();
        for (String raw : codes) {
            String c = raw.trim();
            if (c.isEmpty() || !seen.add(c.toUpperCase())) continue;
            Optional<BlimsMasterItem> tm = this.svc.masters("TEST").stream().filter(t -> Objects.equals(t.getCode(), c)).findFirst();
            String desc = tm.map(BlimsMasterItem::getName).orElse(c);
            String unit = tm.map(BlimsMasterItem::getC4).orElse(null);
            this.svc.save(BlimsSampleTest.builder().sample(s).testCode(c).description(desc).resultUnits(unit).orderNo(order++).build());
        }
    }

    @GetMapping(value={"/laboratory"})
    public String dashboard(Model model, Principal principal) {
        model.addAttribute("active", "dashboard");
        model.addAttribute("displayName", principal != null ? principal.getName() : "Administrator Account");
        this.tambahPekerjaanSaya(model, principal);
        model.addAttribute("assignedTests", this.svc.allTests());
        model.addAttribute("testCodes", this.trendTestCodes());
        model.addAttribute("sampleCodes", this.trendSampleCodes());
        model.addAttribute("instruments", this.svc.masters("INSTRUMENT"));
        model.addAttribute("materials", this.svc.masters("MATERIAL"));

        /* ---- ringkasan angka untuk kartu KPI dashboard ----
           SEMUANYA dihitung dari data nyata yang sudah ada (sampel, instrumen,
           bahan). Tidak ada angka contoh yang dikarang di sini. */
        List<BlimsSample> semuaSampel = this.svc.findSamples(null, null, null, null, null, null, null, null);
        int aktif = 0;
        for (BlimsSample sp : semuaSampel) {
            if (!sampelSelesai(sp.getStatus())) aktif++;
        }
        List<Map<String, Object>> dl = this.deadlineSamples(0L);
        int terlewat = 0;
        int segera = 0;
        for (Map<String, Object> d : dl) {
            if ("over".equals(d.get("kelas"))) terlewat++;
            else segera++;
        }
        int instrumenMati = 0;
        for (BlimsMasterItem it : this.svc.masters("INSTRUMENT")) {
            String st = it.getStatus() == null ? "" : it.getStatus().toLowerCase(java.util.Locale.ROOT);
            if (st.contains("out of service") || st.contains("rusak")) instrumenMati++;
        }
        int bahanReorder = 0;
        for (BlimsMasterItem mt : this.svc.masters("MATERIAL")) {
            String st = mt.getStatus() == null ? "" : mt.getStatus().toLowerCase(java.util.Locale.ROOT);
            if (st.contains("re-order") || st.contains("reorder")) bahanReorder++;
        }
        model.addAttribute("kpiTotal", semuaSampel.size());
        model.addAttribute("kpiAktif", aktif);
        model.addAttribute("kpiTerlewat", terlewat);
        model.addAttribute("kpiSegera", segera);
        model.addAttribute("kpiInstrumenMati", instrumenMati);
        model.addAttribute("kpiBahanReorder", bahanReorder);
        model.addAttribute("deadlineTop", dl.size() > 5 ? dl.subList(0, 5) : dl);
        model.addAttribute("todayLabel", LocalDate.now().format(
                java.time.format.DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", new java.util.Locale("id", "ID"))));
        return "blims/dashboard";
    }

    @GetMapping(value={"/laboratory/register"})
    public String register(@RequestParam(defaultValue="single") String tab, @RequestParam(required=false) String batch, Model model) {
        model.addAttribute("active", "register");
        model.addAttribute("tab", tab);
        model.addAttribute("batch", batch);
        /* Selalu di-put walau nilainya false: strip tab yang sama dipakai dua
           halaman, dan atribut yang kadang ada kadang tidak adalah cara paling
           mudah membuat fragment diam-diam salah. */
        model.addAttribute("aktifRutin", Boolean.FALSE);
        // Tombol Approve/Reject di kolom Action hanya untuk yang berhak.
        model.addAttribute("canApprove", BlimsController.bolehSetujuAtasan());
        this.addMasters(model);
        // Peta substanceCode -> description untuk kolom Sample List
        java.util.LinkedHashMap<String, String> substNames = new java.util.LinkedHashMap<String, String>();
        for (BlimsMasterItem sm : this.svc.masters("SUBSTANCE")) {
            substNames.put(sm.getCode(), sm.getName());
        }
        model.addAttribute("substNames", substNames);
        model.addAttribute("batchSamples", batch != null && !batch.trim().isEmpty() ? this.svc.samplesByBatch(batch) : this.svc.findSamples(null, null, null, null, null, null, null, null).stream().sorted(java.util.Comparator.comparing(BlimsSample::getId, java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder()))).limit(50L).collect(Collectors.toList()));
        /* master WORKFLOW tidak lagi dibaca di sini: tab yang memakainya sudah
           jadi petunjuk alur (R-74), dan isinya empat baris data demo produk
           aslinya. Layar Maintenance > Workflows masih membacanya. */
        model.addAttribute("batches", this.svc.findSamples(null, null, null, null, null, null, null, null).stream().map(BlimsSample::getBatchCode).filter(b -> b != null && !b.trim().isEmpty()).distinct().sorted().collect(Collectors.toList()));
        model.addAttribute("batchMasters", this.svc.masters("BATCH"));
        return "blims/register";
    }

    /* ==================================================================
       REGISTER ROUTINE  (Gelombang D, 21 Agu 2026)

       Halaman terpisah dari Register Non-Routine, bukan tab tambahan di
       register.html: isiannya memang berbeda jenis. Non-rutin mendaftarkan
       SATU sample yang dibawa orang; rutin mendaftarkan SEKELOMPOK sample
       point yang memang sudah dijadwalkan hari itu, dan yang diisi analis
       bukan "apa yang mau diuji" melainkan "yang mana yang hari ini memang
       beroperasi" (R-37).

       Shift adalah PILIHAN, bukan jam sistem (R-38). Analis shift malam bisa
       mendaftarkan pekerjaan shift sore yang tertinggal, dan pergantian shift
       tidak pernah tepat di jam bulat -- jam dinding server bukan sumber
       kebenaran soal siapa sedang bertugas.
       ================================================================== */

    @GetMapping(value={"/laboratory/register-routine"})
    public String registerRoutine(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate tanggal,
                                  @RequestParam(required=false) String shift,
                                  @RequestParam(required=false) String jenis,
                                  @RequestParam(required=false) String batch,
                                  Model model) {
        model.addAttribute("active", "register");
        /* Halaman ini satu tahap alur dengan Register Sample, jadi menunya tetap
           menyorot "Register Sample" dan strip tab-nya sama persis. */
        model.addAttribute("tab", "routine");
        model.addAttribute("aktifRutin", Boolean.TRUE);
        this.addMasters(model);

        LocalDate hariIni = tanggal != null ? tanggal : LocalDate.now();
        String hari = BlimsRoutineSchedule.hariDari(hariIni);
        /* Shift TIDAK ditebak dari jam server. Kalau belum dipilih, yang muncul
           adalah "belum dipilih" -- bukan tebakan yang kelihatan seperti fakta. */
        String shiftDipakai = shift != null && BlimsRoutineSchedule.SHIFT.contains(shift.trim().toUpperCase())
                ? shift.trim().toUpperCase() : null;

        model.addAttribute("tanggal", hariIni);
        model.addAttribute("hari", hari);
        model.addAttribute("shift", shiftDipakai);
        model.addAttribute("jadwalShift", BlimsRoutineSchedule.SHIFT);

        /* Sample point dikelompokkan per Plant (R-35). Kelompoknya diambil dari
           kolom Plant master Substance apa adanya -- tidak ada daftar plant yang
           di-hardcode, supaya menambah plant baru cukup lewat layar master. */
        Map<String, String> namaTest = new LinkedHashMap<>();
        Map<String, String> satuanTest = new LinkedHashMap<>();
        for (BlimsMasterItem t : this.svc.masters("TEST")) {
            namaTest.put(t.getCode(), t.getName());
            satuanTest.put(t.getCode(), t.getC4());
        }

        /* ---------------- JENIS rutin ----------------
           Pilihannya BUKAN daftar tetap di dalam kode, melainkan master
           SAMPLETYPE (sekarang: Liquid, Powder, Gas, Solid) dicocokkan dengan
           kolom sample type milik master Substance. Jadi begitu lab menambah
           jenis baru atau menambah sample point gas, layar ini ikut tanpa satu
           baris kode pun berubah -- persis yang diminta ("ada gas, ada water,
           dan nanti aku tambahin").

           Jenis yang belum punya sample point sekali pun TETAP ditampilkan,
           lengkap dengan angka 0. Menyembunyikannya berarti Gas seolah tidak
           ada di sistem, padahal yang belum ada cuma datanya. */
        Map<String, Integer> jumlahPerJenis = new LinkedHashMap<>();
        for (BlimsMasterItem st : this.svc.masters("SAMPLETYPE")) {
            String nm = st.getName() == null ? "" : st.getName().trim();
            if (!nm.isEmpty() && !"Inactive".equalsIgnoreCase(st.getStatus())) {
                jumlahPerJenis.put(nm, Integer.valueOf(0));
            }
        }
        /* Dua daftar: yang punya jadwal, dan SELURUH titik per jenis. Angka di
           tombol jenis memakai yang kedua -- "Gas 0" padahal tujuh titiknya ada
           di master cuma memberi tahu bahwa jadwalnya belum dibuat, dan itu
           bukan yang ditanyakan orang waktu melihat angka di sebelah nama jenis. */
        List<BlimsMasterItem> substansiRutin = new ArrayList<>();
        Map<String, List<BlimsMasterItem>> titikPerJenis = new LinkedHashMap<>();
        for (BlimsMasterItem sub : this.svc.masters("SUBSTANCE")) {
            if ("Inactive".equalsIgnoreCase(sub.getStatus())) {
                continue;
            }
            String j = sub.getC1() == null || sub.getC1().trim().isEmpty()
                    ? "Tanpa jenis" : sub.getC1().trim();
            titikPerJenis.computeIfAbsent(j, k -> new ArrayList<BlimsMasterItem>()).add(sub);
            if (this.jadwal.untukSubstance(sub.getCode()).isEmpty()) {
                continue;   // belum punya jadwal rutin
            }
            substansiRutin.add(sub);
        }
        for (Map.Entry<String, List<BlimsMasterItem>> e : titikPerJenis.entrySet()) {
            jumlahPerJenis.put(e.getKey(), Integer.valueOf(e.getValue().size()));
        }

        /* Bawaan: jenis yang punya sample point rutin TERBANYAK. Dengan begitu
           perilaku hari ini tidak berubah bagi analis Wet Lab, dan tidak ada
           layar kosong yang harus diisi dulu sebelum bisa bekerja. */
        String jenisDipakai = null;
        if (jenis != null && jumlahPerJenis.containsKey(jenis.trim())) {
            jenisDipakai = jenis.trim();
        } else {
            int terbanyak = -1;
            for (Map.Entry<String, Integer> e : jumlahPerJenis.entrySet()) {
                if (e.getValue().intValue() > terbanyak) {
                    terbanyak = e.getValue().intValue();
                    jenisDipakai = e.getKey();
                }
            }
        }
        /* Jenis yang punya titik tapi BELUM punya satu pun baris jadwal: titiknya
           tetap ditampilkan supaya tabnya bisa dipakai. Tidak ada yang tercentang
           otomatis -- memang tidak ada jadwal yang bisa dipakai menentukannya, dan
           mencentang berdasarkan tebakan berarti mendaftarkan sample yang tidak
           pernah diambil. */
        boolean adaJadwalJenisIni = false;
        for (BlimsMasterItem sub : substansiRutin) {
            String j = sub.getC1() == null || sub.getC1().trim().isEmpty()
                    ? "Tanpa jenis" : sub.getC1().trim();
            if (j.equals(jenisDipakai)) {
                adaJadwalJenisIni = true;
                break;
            }
        }
        boolean tanpaJadwal = !adaJadwalJenisIni
                && titikPerJenis.containsKey(jenisDipakai)
                && !titikPerJenis.get(jenisDipakai).isEmpty();
        if (tanpaJadwal) {
            substansiRutin = new ArrayList<>(titikPerJenis.get(jenisDipakai));
        }
        model.addAttribute("tanpaJadwal", Boolean.valueOf(tanpaJadwal));
        model.addAttribute("jenisPilihan", jumlahPerJenis);
        model.addAttribute("jenis", jenisDipakai);
        /* Gas dikelompokkan per TRAIN, bukan per Plant (bentuk PODS). Kolom yang
           dibaca kolom Train master Substance (c7, sejak 13-10) atau Plant -- di situlah lab
           mencatat train-nya; yang berubah cuma namanya di layar. Kalau ternyata
           train disimpan di kolom lain, yang perlu diubah cuma baris ini. */
        boolean gas = jenisDipakai != null && jenisDipakai.toLowerCase().contains("gas");
        model.addAttribute("labelKelompok", gas ? "Train" : "Plant");
        model.addAttribute("gasMode", Boolean.valueOf(gas));

        Map<String, Map<String, Object>> perPlant = new LinkedHashMap<>();
        int totalTerjadwal = 0;
        int totalTitik = 0;
        for (BlimsMasterItem sub : substansiRutin) {
            String jenisnya = sub.getC1() == null || sub.getC1().trim().isEmpty()
                    ? "Tanpa jenis" : sub.getC1().trim();
            if (jenisDipakai != null && !jenisDipakai.equals(jenisnya)) {
                continue;
            }
            List<BlimsMasterItem> jadwalnya = this.jadwal.untukSubstance(sub.getCode());
            List<String> terjadwal = shiftDipakai == null
                    ? new ArrayList<>()
                    : this.jadwal.parameterUntuk(sub.getCode(), hari, shiftDipakai);

            List<Map<String, String>> param = new ArrayList<>();
            for (BlimsMasterItem j : jadwalnya) {
                String kode = j.getC2() == null ? "" : j.getC2().trim();
                if (kode.isEmpty()) {
                    continue;
                }
                Map<String, String> p = new LinkedHashMap<>();
                p.put("kode", kode);
                p.put("nama", namaTest.containsKey(kode) ? namaTest.get(kode) : kode);
                p.put("satuan", satuanTest.get(kode) == null ? "" : satuanTest.get(kode));
                p.put("jadwal", BlimsRoutineSchedule.bacaPola(j.getC3()));
                p.put("terjadwal", terjadwal.contains(kode) ? "ya" : "tidak");
                param.add(p);
            }
            /* Titik yang belum punya baris jadwal: parameternya diambil dari
               daftar parameter milik sample point itu sendiri. Tanpa ini
               kartunya muncul tanpa satu chip pun, dicentang pun POST menolak
               dengan "tidak ada parameter yang dicentang" -- yaitu persis
               "gabisa isi apa apa". Sumbernya master, bukan tebakan. */
            if (param.isEmpty() && sub.getC2() != null) {
                for (String kode : sub.getC2().split(",")) {
                    kode = kode.trim();
                    if (kode.isEmpty()) {
                        continue;
                    }
                    Map<String, String> p = new LinkedHashMap<>();
                    p.put("kode", kode);
                    p.put("nama", namaTest.containsKey(kode) ? namaTest.get(kode) : kode);
                    p.put("satuan", satuanTest.get(kode) == null ? "" : satuanTest.get(kode));
                    p.put("jadwal", "belum ada jadwal rutin");
                    /* Menyala hanya SESUDAH shift dipilih. Sejak sample point
                       tampil tanpa memilih shift (permintaan client), chip yang
                       menyala sejak halaman dibuka terbaca seperti "ini yang
                       dijadwalkan hari ini" -- padahal titik ini justru yang
                       TIDAK punya jadwal sama sekali.

                       Titiknya sendiri tetap tidak tercentang, dan chip yang
                       menyala tetap dimatikan selama titiknya belum dicentang,
                       jadi tidak ada yang bisa terkirim diam-diam. Yang
                       diperbaiki di sini kesan yang ditimbulkannya. */
                    p.put("terjadwal", shiftDipakai == null ? "tidak" : "ya");
                    param.add(p);
                }
            }

            Map<String, Object> baris = new LinkedHashMap<>();
            baris.put("kode", sub.getCode());
            baris.put("nama", sub.getName());
            baris.put("unit", sub.getC4() == null ? "" : sub.getC4());
            baris.put("subUnit", sub.getC5() == null ? "" : sub.getC5());
            baris.put("sampleType", sub.getC1() == null ? "" : sub.getC1());
            baris.put("parameter", param);
            baris.put("jumlahTerjadwal", Integer.valueOf(terjadwal.size()));
            /* Dua hal berbeda yang dulu satu: kartu mana yang tampil di grid
               utama, dan kartu mana yang TERCENTANG. Untuk jenis berjadwal
               keduanya sama. Untuk jenis tanpa jadwal kartunya tampil (supaya
               bisa dipakai) tapi tidak tercentang (tidak ada jadwal yang bisa
               dipakai menentukannya). */
            baris.put("adaJadwal", tanpaJadwal || !terjadwal.isEmpty() ? "ya" : "tidak");
            baris.put("pilih", !tanpaJadwal && !terjadwal.isEmpty() ? "ya" : "tidak");
            totalTerjadwal += tanpaJadwal ? param.size() : terjadwal.size();
            totalTitik++;

            /* 13-10: master kini punya kolom Train sendiri (SUBSTANCE c7, diisi di
               Master Parameter). Gas memakai Train bila terisi, selain itu Plant. */
            String kolom = gas && sub.getC7() != null && !sub.getC7().trim().isEmpty() ? sub.getC7() : sub.getC3();
            String plant = kolom == null || kolom.trim().isEmpty()
                    ? ("Tanpa " + (gas ? "Train" : "Plant")) : kolom.trim();
            if (!perPlant.containsKey(plant)) {
                Map<String, Object> kel = new LinkedHashMap<>();
                /* SEMUA kunci diisi di sini, tidak ada yang di-put() bersyarat:
                   MapAccessor Spring hanya menangani kunci yang benar-benar ada,
                   dan kunci yang tidak pernah di-put() melempar EL1008E di
                   template, bukan menghasilkan null. */
                kel.put("terjadwal", new ArrayList<Map<String, Object>>());
                kel.put("tidak", new ArrayList<Map<String, Object>>());
                perPlant.put(plant, kel);
            }
            Map<String, Object> kel = perPlant.get(plant);
            ((List<Map<String, Object>>) kel.get("ya".equals(baris.get("adaJadwal")) ? "terjadwal" : "tidak"))
                    .add(baris);
        }

        model.addAttribute("perPlant", perPlant);
        model.addAttribute("totalTerjadwal", Integer.valueOf(totalTerjadwal));
        model.addAttribute("totalTitik", Integer.valueOf(totalTitik));
        model.addAttribute("batch", batch);
        model.addAttribute("batchSamples", batch != null && !batch.trim().isEmpty()
                ? this.svc.samplesByBatch(batch) : Collections.emptyList());
        return "blims/register-routine";
    }

    /**
     * Mendaftarkan sekelompok sample rutin: satu sample per sample point yang
     * dicentang, semuanya di bawah SATU nomor RLS rutin.
     */
    @PostMapping(value={"/laboratory/register-routine"})
    public String doRegisterRoutine(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate tanggal,
                                    @RequestParam(required=false) String shift,
                                    @RequestParam(required=false) String jenis,
                                    @RequestParam String submitterCode,
                                    @RequestParam(required=false) String submitterNik,
                                    @RequestParam(required=false) String submitterEmail,
                                    @RequestParam(required=false) String submitterPhone,
                                    @RequestParam(required=false) List<String> titik,
                                    @RequestParam Map<String, String> semua,
                                    Principal principal, RedirectAttributes ra) {
        LocalDate hariIni = tanggal != null ? tanggal : LocalDate.now();
        String shiftDipakai = shift == null ? "" : shift.trim().toUpperCase();
        String bawaJenis = jenis == null || jenis.trim().isEmpty()
                ? "" : "&jenis=" + BlimsController.urlAman(jenis.trim());
        String balik = "redirect:/laboratory/register-routine?tanggal=" + hariIni
                + (shiftDipakai.isEmpty() ? "" : "&shift=" + shiftDipakai) + bawaJenis;

        if (!BlimsRoutineSchedule.SHIFT.contains(shiftDipakai)) {
            ra.addFlashAttribute("flashError", "Pilih shift dulu (Pagi / Sore / Malam).");
            return balik;
        }
        if (titik == null || titik.isEmpty()) {
            ra.addFlashAttribute("flashError",
                    "Belum ada sample point yang dicentang. Centang unit yang hari ini beroperasi.");
            return balik;
        }

        String user = principal != null ? principal.getName() : "admin";
        String rls = this.svc.nextRlsNumber(true);
        String hari = BlimsRoutineSchedule.hariDari(hariIni);
        String namaShift = "P".equals(shiftDipakai) ? "Pagi" : ("S".equals(shiftDipakai) ? "Sore" : "Malam");

        List<BlimsMasterItem> daftarSub = this.svc.masters("SUBSTANCE");
        int dibuat = 0;
        int nSubmit = 0;
        String statusSurel = null;
        String kepadaAtasan = null;
        String kodePertama = null;
        List<String> dilewati = new ArrayList<>();

        for (String kodeSub : titik) {
            String sub = kodeSub == null ? "" : kodeSub.trim();
            if (sub.isEmpty()) {
                continue;
            }
            BlimsMasterItem master = null;
            for (BlimsMasterItem m : daftarSub) {
                if (sub.equalsIgnoreCase(m.getCode())) {
                    master = m;
                    break;
                }
            }
            if (master == null) {
                dilewati.add(sub + " (sample point tidak ada)");
                continue;
            }

            /* Parameter diambil dari centangan layar, BUKAN dihitung ulang dari
               jadwal: analis boleh menambah atau mengurangi (R-40), dan kalau
               di sini dihitung ulang, suntingannya hilang tanpa pemberitahuan. */
            List<String> param = new ArrayList<>();
            String awalan = "p_" + sub + "_";
            for (Map.Entry<String, String> e : semua.entrySet()) {
                if (e.getKey().startsWith(awalan) && e.getValue() != null
                        && !e.getValue().trim().isEmpty()) {
                    param.add(e.getValue().trim());
                }
            }
            if (param.isEmpty()) {
                /* Sample tanpa satu pun parameter tidak bisa dikerjakan siapa pun.
                   Dilewati dengan laporan, bukan dibuat lalu menggantung. */
                dilewati.add(sub + " (tidak ada parameter yang dicentang)");
                continue;
            }

            BlimsSample s = BlimsSample.builder()
                    .sampleCode(BlimsSample.kodeSementara())
                    .batchCode(rls)
                    .substanceCode(master.getCode())
                    .sampleType(BlimsController.emptyToNull(master.getC1()))
                    .submitterCode(submitterCode)
                    .sampleSize(Double.valueOf(100.0))
                    .sizeUnit("ml")
                    .site(BlimsController.emptyToNull(master.getC6()))
                    .dateOfSampling(hariIni)
                    .description("Rutin " + hari + " " + namaShift + " - " + master.getName())
                    .highPriority(false)
                    .selectiveTesting(false)
                    .status("Registered")
                    .registeredAt(LocalDateTime.now())
                    .registeredBy(user)
                    .source("Routine")
                    .build();
            s.setSubmitterNik(BlimsController.emptyToNull(submitterNik));
            s.setSubmitterEmail(BlimsController.emptyToNull(submitterEmail));
            s.setSubmitterPhone(BlimsController.emptyToNull(submitterPhone));
            s.setAnalysisType("ROUTINE");
            s.setPlant(BlimsController.emptyToNull(master.getC3()));
            s.setUnitName(BlimsController.emptyToNull(master.getC4()));
            s.setSubUnit(BlimsController.emptyToNull(master.getC5()));
            s.setIssueDate(LocalDate.now());
            s.setPriority("Normal");
            s = this.svc.save(s);
            /* Hari dan shift dicatat di jejak sample, bukan cuma di deskripsi:
               inilah satu-satunya bukti shift mana yang mengambil sample itu, dan
               deskripsi masih bisa disunting orang lewat Edit Sample. */
            this.svc.appendSampleNote(s.getId(), "REGISTER RUTIN: " + hari + " shift " + namaShift
                    + " (" + shiftDipakai + "), RLS " + rls + ", oleh " + user);
            this.attachSelectedTests(s, param);

            if (kodePertama == null) {
                kodePertama = s.getSampleCode();
            }
            dibuat++;
            /* Rutin TIDAK lewat Submit & persetujuan atasan - alurnya memang beda
               dari non-rutin. Non-rutin adalah permintaan unit lain, jadi atasan
               pemohon harus setuju dulu. Rutin sudah dijadwalkan lab sendiri, jadi
               sample langsung masuk antrean Reception & Allocation: Lab menerima
               dan supervisor menetapkan analisnya di sana. */
            this.svc.masukAntreanLabRutin(s.getId());
            nSubmit++;
        }

        if (dibuat == 0) {
            ra.addFlashAttribute("flashError",
                    "Tidak ada sample yang dibuat. " + String.join(", ", dilewati));
            return balik;
        }

        StringBuilder pesan = new StringBuilder("Register Routine berhasil - RLS ").append(rls)
                .append(" · ").append(dibuat).append(" sample (")
                .append(hari).append(" shift ").append(namaShift).append(")");
        if (!dilewati.isEmpty()) {
            pesan.append(" · ").append(dilewati.size()).append(" dilewati: ")
                 .append(String.join(", ", dilewati));
        }
        if (nSubmit > 0) {
            pesan.append(" · langsung masuk Reception & Allocation")
                 .append(" (rutin tidak perlu persetujuan atasan)");
        }
        ra.addFlashAttribute("flash", pesan.toString());
        ra.addFlashAttribute("lastCode", rls);
        return "redirect:/laboratory/register-routine?tanggal=" + hariIni + bawaJenis
                + "&shift=" + shiftDipakai + "&batch=" + rls;
    }

    @PostMapping(value={"/laboratory/register"})
    public String doRegister(@RequestParam(required=false) String batchCode, @RequestParam String substanceCode, @RequestParam(required=false) String sampleType, @RequestParam String submitterCode, @RequestParam(required=false) String submitterPhone, @RequestParam(required=false) String submitterEmail, @RequestParam(required=false) String submitterNik, @RequestParam(required=false, defaultValue="100") Double sampleSize, @RequestParam(required=false, defaultValue="ml") String sizeUnit, @RequestParam(required=false) String containerType, @RequestParam(required=false) String storageLocation, @RequestParam(required=false, defaultValue="Lakeville") String site, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate dateOfSampling, @RequestParam(required=false) String timeSampled, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate dueDate, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate availableDate, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate targetCompletionDate, @RequestParam(required=false) String courier, @RequestParam(required=false) String lotNumber, @RequestParam(required=false) String description, @RequestParam(required=false) String quoteReference, @RequestParam(required=false, defaultValue="Normal") String priority, @RequestParam(required=false) MultipartFile attachment, @RequestParam(required=false) List<String> parameters, @RequestParam(required=false, defaultValue="1") Integer copies, @RequestParam(required=false) Integer amountOfSample, @RequestParam(required=false) String plant, @RequestParam(required=false) String unit, @RequestParam(required=false) String subUnit, @RequestParam(required=false) String targetCompletionTime, @RequestParam(required=false) String analysisType, Principal principal, RedirectAttributes ra) {
        String user = principal != null ? principal.getName() : "admin";
        /* 14-10: isian Target Completion dihapus dari form (permintaan Lab).
           Bila tidak dikirim, target = waktu sampling + TAT terpanjang dari
           parameter terpilih (TAT per sample point di Master Parameter). Tanpa
           TAT, target dibiarkan kosong. */
        boolean targetOtomatis = false;
        if (targetCompletionDate == null && dateOfSampling != null && timeSampled != null
                && !timeSampled.trim().isEmpty() && parameters != null) {
            double jam = 0;
            for (String p : parameters) {
                BlimsMasterItem sp = this.specTitik.baris(substanceCode, p);
                if (sp != null && sp.getC2() != null) {
                    try { jam = Math.max(jam, Double.parseDouble(sp.getC2().trim())); } catch (NumberFormatException ignore) { }
                }
            }
            if (jam > 0) {
                try {
                    LocalDateTime target = LocalDateTime.of(dateOfSampling, java.time.LocalTime.parse(timeSampled))
                            .plusMinutes(Math.round(jam * 60));
                    targetCompletionDate = target.toLocalDate();
                    targetCompletionTime = String.format("%02d:%02d", target.getHour(), target.getMinute());
                    targetOtomatis = true;
                } catch (Exception ignore) {
                    // jam sampling tidak terbaca - target dibiarkan kosong
                }
            }
        }
        // Validasi server-side: Target Completion minimal 5 jam setelah Sampling Date & Time.
        if (!targetOtomatis && dateOfSampling != null && timeSampled != null && !timeSampled.trim().isEmpty() && targetCompletionDate != null && targetCompletionTime != null && !targetCompletionTime.trim().isEmpty()) {
            try {
                LocalDateTime samplingDT = LocalDateTime.of(dateOfSampling, java.time.LocalTime.parse(timeSampled));
                LocalDateTime targetDT = LocalDateTime.of(targetCompletionDate, java.time.LocalTime.parse(targetCompletionTime));
                if (targetDT.isBefore(samplingDT.plusHours(5L))) {
                    ra.addFlashAttribute("flashError", "Target Completion Date minimal 5 jam setelah Sampling Date & Time.");
                    return "redirect:/laboratory/register";
                }
            }
            catch (Exception ignore) {
                // format waktu tidak valid - lewati validasi ini
            }
        }
        // RLS Number otomatis (Non-Routine). Bila Register Multiple, semua sample berbagi 1 RLS.
        String rls = batchCode != null && !batchCode.trim().isEmpty() ? batchCode.trim() : this.svc.nextRlsNumber();
        String firstCode = null;
        String attName = null;
        String attPath = null;
        /* Ringkasan auto-submit untuk pesan flash. Seluruh copy dalam satu Register
           berbagi submitter yang sama, jadi atasan tujuannya juga sama - cukup
           simpan yang terakhir, ditambah jumlahnya. */
        String statusSurel = null;
        String kepadaAtasan = null;
        int nSubmit = 0;
        if (attachment != null && !attachment.isEmpty()) {
            String origChk = attachment.getOriginalFilename() == null ? "file" : attachment.getOriginalFilename();
            origChk = origChk.replaceAll(".*[/\\\\]", "");
            String ext = origChk.contains(".") ? origChk.substring(origChk.lastIndexOf(46) + 1).toLowerCase() : "";
            java.util.Set<String> allowedExt = new java.util.HashSet<>(Arrays.asList("pdf", "jpg", "jpeg", "png", "doc", "docx", "xls", "xlsx", "csv", "txt"));
            if (!allowedExt.contains(ext)) {
                ra.addFlashAttribute("flashError", "Tipe lampiran tidak diizinkan (" + ext + "). Gunakan PDF, gambar, atau dokumen Office.");
                return "redirect:/laboratory/register";
            }
            if (attachment.getSize() > 0x1900000L) {
                ra.addFlashAttribute("flashError", "Ukuran lampiran melebihi 25 MB.");
                return "redirect:/laboratory/register";
            }
            try {
                Path dir = Paths.get("uploads", "blims").toAbsolutePath();
                Files.createDirectories(dir);
                String orig = attachment.getOriginalFilename() == null ? "file" : attachment.getOriginalFilename();
                orig = orig.replaceAll(".*[/\\\\]", "");
                String stored = System.currentTimeMillis() + "_" + orig.replaceAll("[^A-Za-z0-9._-]", "_");
                Path dest = dir.resolve(stored);
                attachment.transferTo(dest);
                attName = orig;
                attPath = dest.toString();
            }
            catch (Exception e) {
                ra.addFlashAttribute("flashError", "Attachment upload failed: " + e.getMessage());
            }
        }
        for (int i = 0; i < Math.max(1, Math.min(copies, 50)); ++i) {
            BlimsSample s = BlimsSample.builder().sampleCode(BlimsSample.kodeSementara()).batchCode(rls).substanceCode(substanceCode).sampleType(sampleType).submitterCode(submitterCode).sampleSize(sampleSize).sizeUnit(sizeUnit).containerType(BlimsController.emptyToNull(containerType)).storageLocation(BlimsController.emptyToNull(storageLocation)).site(site).dateOfSampling(dateOfSampling).timeSampled(BlimsController.emptyToNull(timeSampled)).dueDate(dueDate).availableDate(availableDate).targetCompletionDate(targetCompletionDate).courier(BlimsController.emptyToNull(courier)).lotNumber(BlimsController.emptyToNull(lotNumber)).description(BlimsController.emptyToNull(description)).quoteReference(BlimsController.emptyToNull(quoteReference)).highPriority(prioritasTinggi(priority)).selectiveTesting(false).status("Registered").registeredAt(LocalDateTime.now()).registeredBy(user).source("Manual").build();
            s.setSubmitterPhone(BlimsController.emptyToNull(submitterPhone));
            s.setSubmitterEmail(BlimsController.emptyToNull(submitterEmail));
            /* Employee Number submitter - disimpan apa adanya
               (POS_REPORT_TO). Diisi otomatis oleh pemilih karyawan di form. */
            s.setSubmitterNik(BlimsController.emptyToNull(submitterNik));
            s.setAttachmentName(attName);
            s.setAttachmentPath(attPath);
            // Field baru Register Non-Routine
            s.setAnalysisType(analysisType != null && !analysisType.trim().isEmpty() ? analysisType : "NON_ROUTINE");
            s.setAmountOfSample(amountOfSample);
            s.setPlant(BlimsController.emptyToNull(plant));
            s.setUnitName(BlimsController.emptyToNull(unit));
            s.setSubUnit(BlimsController.emptyToNull(subUnit));
            s.setIssueDate(LocalDate.now());
            s.setTargetCompletionTime(BlimsController.emptyToNull(targetCompletionTime));
            /* Kotak centang Auto Receive & Auto Prepare DIHAPUS. Dulu keduanya
               melompati Submit, persetujuan atasan, dan penerimaan Lab & EC -
               sample langsung berstatus Received/Prepared begitu didaftarkan.
               Sekarang setiap sample selalu mulai dari "Registered". */
            s.setPriority(priority == null || priority.trim().isEmpty() ? "Normal" : priority.trim());
            s = this.svc.save(s);
            if (firstCode == null) {
                firstCode = s.getSampleCode();
            }
            /* Parameter dipasang SEBELUM submit: begitu statusnya "Submitted",
               sample sudah masuk antrean persetujuan dan atasannya bisa membukanya
               kapan saja - jangan sampai yang dibuka masih tanpa parameter. */
            if (parameters != null && !parameters.isEmpty()) {
                this.attachSelectedTests(s, parameters);
            } else {
                this.attachDefaultTests(s);
            }
            if (this.autoSubmitSesudahRegister) {
                statusSurel = this.submitDanKirimSurel(s, user);
                kepadaAtasan = BlimsController.tujuanPersetujuan(s);
                nSubmit++;
            }
        }

        StringBuilder pesan = new StringBuilder("Register Non-Routine berhasil - RLS ")
                .append(rls).append(" · sample code dibuat saat diterima lab");
        if (copies != null && copies > 1) {
            pesan.append(" (").append(copies).append(" samples)");
        }
        if (nSubmit > 0) {
            pesan.append(" · langsung di-submit, menunggu persetujuan ").append(kepadaAtasan)
                 .append(". Surel: ").append(statusSurel);
            if (nSubmit > 1) {
                pesan.append(" (").append(nSubmit).append(" surel, satu per sample)");
            }
        }
        ra.addFlashAttribute("flash", pesan.toString());
        ra.addFlashAttribute("lastCode", rls);
        /* Langsung ke Submit & Approval, bukan kembali ke Register (permintaan
           client: "biar kita gausah klik 2 kali"). Nomor RLS-nya TIDAK ikut
           sebagai parameter: layar Submit & Approval tidak punya penyaring
           batch, dan parameter yang tidak dikenali diam-diam diabaikan Spring --
           tautan yang terlihat menyaring padahal tidak. Nomornya sudah disebut
           di pesan flash. Halaman Register tetap bisa dibuka lagi dari tabnya
           untuk mendaftarkan sample berikutnya. */
        return "redirect:/laboratory/sample-approval";
    }

    /**
     * Langkah Submit: bekukan atasan dari Oracle HR, kirim surel permintaan
     * persetujuan, lalu naikkan status Registered -> Submitted.
     *
     * <p>Dipakai bersama oleh tombol Submit manual dan auto-submit sesudah
     * Register, supaya tidak ada dua jalan berbeda menuju status "Submitted"
     * yang bisa berbeda perlakuan tanpa ketahuan.
     *
     * @return teks status surel, layak ditampilkan apa adanya ke pengguna
     */
    private String submitDanKirimSurel(BlimsSample s, String user) {
        /* Atasan dicari SEKARANG lalu dibekukan di sample, supaya riwayat
           persetujuan tetap terbaca walaupun nanti orangnya pindah jabatan
           atau Oracle HR sedang tidak terjangkau. */
        List<Map<String, String>> atasan = this.approvalMail.tetapkanAtasan(s);
        String statusSurel = this.approvalMail.kirimPermintaanPersetujuan(s, atasan);
        s.setApprovalMailStatus(statusSurel);
        this.svc.save(s);
        this.svc.submitSample(s.getId(), user);
        return statusSurel;
    }

    /** Nama atasan tujuan persetujuan, untuk ditulis di pesan ke pengguna. */
    private static String tujuanPersetujuan(BlimsSample s) {
        if (s.getSuperiorName() == null) {
            return "atasan belum dikenali dari data HR - bisa disetujui manual oleh Supervisor/Manager";
        }
        return s.getSuperiorName()
                + (s.getSuperiorPosition() == null ? "" : " (" + s.getSuperiorPosition() + ")");
    }

    /* ==================================================================
       Alur sebelum sample boleh diterima Lab & EC:
           Registered -> Submitted -> Approved by Superior -> Received
       Sebelum ini tidak ada dua tahap tengahnya sama sekali: begitu
       Register selesai, sample langsung muncul di halaman Reception.
       ================================================================== */

    /** Status yang berarti "persetujuan atasan sudah lewat" (termasuk tahap sesudahnya). */
    private static final List<String> STATUS_SUDAH_DISETUJUI = Arrays.asList(
            "Approved by Superior", "Received", "Prepared", "Tested", "Validated", "Approved", "Reported");

    @GetMapping(value={"/laboratory/sample-approval"})
    public String sampleApproval(@RequestParam(required=false) String jenis,@RequestParam(defaultValue="waiting") String tab,
                                 @RequestParam(required=false) Long selected,
                                 @RequestParam(required=false) String sampleCode,
                                 @RequestParam(required=false) String substance,
                                 @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
                                 @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
                                 Principal principal, Model model) {
        model.addAttribute("active", "sample-approval");
        model.addAttribute("tab", tab);
        this.addMasters(model);
        this.addFilters(model, sampleCode, substance, null, from, to, jenis);
        model.addAttribute("canApprove", BlimsController.bolehSetujuAtasan());

        List<String> status;
        if ("approved".equals(tab))      status = STATUS_SUDAH_DISETUJUI;
        else if ("draft".equals(tab))    status = Arrays.asList("Registered");
        else if ("all".equals(tab))      status = null;
        else                             status = Arrays.asList("Submitted");
        model.addAttribute("samples", BlimsController.saringJenis(
                this.svc.findSamples(sampleCode, substance, null, status, null, from, to, null), jenis));

        /* Angka di tab - dihitung dari data nyata, bukan ditulis tangan. */
        model.addAttribute("nWaiting",  this.svc.findSamples(null, null, "Submitted", null, null, null, null, null).size());
        model.addAttribute("nApproved", this.svc.findSamples(null, null, null, STATUS_SUDAH_DISETUJUI, null, null, null, null).size());
        model.addAttribute("nDraft",    this.svc.findSamples(null, null, "Registered", null, null, null, null, null).size());

        java.util.LinkedHashMap<String, String> substNames = new java.util.LinkedHashMap<>();
        for (BlimsMasterItem sm : this.svc.masters("SUBSTANCE")) {
            substNames.put(sm.getCode(), sm.getName());
        }
        model.addAttribute("substNames", substNames);

        /* Hak menyetujui dihitung PER BARIS, bukan sekali untuk seluruh halaman:
           seorang supervisor adalah atasan bagi sebagian submitter saja. Dipakai
           template lewat idBolehSetuju.contains(s.id) â€” Set, bukan Map, supaya
           tidak kena jebakan MapAccessor pada key yang tidak pernah di-put. */
        String nikSaya = this.nikSaya(principal);
        java.util.Set<Long> idBolehSetuju = new HashSet<>();
        for (BlimsSample s : (List<BlimsSample>) model.getAttribute("samples")) {
            if (this.bolehSetujuSample(s, nikSaya)) {
                idBolehSetuju.add(s.getId());
            }
        }
        model.addAttribute("idBolehSetuju", idBolehSetuju);

        /* Baris yang atasannya tidak ketemu di HR: disetujui lewat peran, bukan
           lewat rantai atasan. Ditandai supaya tidak terlihat seolah aturan
           ketatnya bocor. */
        java.util.Set<Long> idTanpaAtasan = new HashSet<>();
        for (BlimsSample s : (List<BlimsSample>) model.getAttribute("samples")) {
            if (BlimsController.tanpaAtasan(s)) {
                idTanpaAtasan.add(s.getId());
            }
        }
        model.addAttribute("idTanpaAtasan", idTanpaAtasan);
        model.addAttribute("nikSaya", nikSaya);
        model.addAttribute("adminSekarang", BlimsController.adminSekarang());
        model.addAttribute("hanyaAtasan", this.hanyaAtasan);

        /* Sample terpilih untuk panel aksi kanan (permintaan client 26 Agu:
           bentuknya disamakan dengan Approval akhir). Bawaannya baris pertama,
           supaya panelnya tidak selalu dibuka dalam keadaan kosong.

           SEMUA atribut di-put walau null: atribut yang kadang ada kadang tidak
           membuat SpEL jatuh ke ReflectivePropertyAccessor dan melempar EL1008E
           di tengah render. */
        List<BlimsSample> daftar = (List<BlimsSample>) model.getAttribute("samples");
        Long sel = selected;
        if (sel == null && daftar != null && !daftar.isEmpty()) {
            sel = daftar.get(0).getId();
        }
        BlimsSample sSel = sel != null ? this.svc.sample(sel) : null;
        /* Hanya sample yang memang ada di daftar tab ini: id dari query string
           boleh dikarang siapa pun, dan panel aksi yang menunjuk sample di luar
           daftar akan menawarkan aksi yang tidak masuk akal untuk tab itu. */
        boolean adaDiDaftar = false;
        if (sSel != null && daftar != null) {
            for (BlimsSample x : daftar) {
                if (x.getId().equals(sSel.getId())) {
                    adaDiDaftar = true;
                    break;
                }
            }
        }
        if (!adaDiDaftar) {
            sSel = null;
            sel = null;
        }
        model.addAttribute("selectedId", sel);
        model.addAttribute("selectedSample", sSel);
        model.addAttribute("selectedStatus", sSel == null ? null : sSel.getStatus());
        model.addAttribute("bolehSetujuTerpilih",
                Boolean.valueOf(sSel != null && idBolehSetuju.contains(sSel.getId())));
        return "blims/sample-approval";
    }

    @PostMapping(value={"/laboratory/sample/submit/{id}"})
    public String submitSample(@PathVariable Long id, @RequestParam(required=false) String back,
                               Principal principal, RedirectAttributes ra) {
        String kembali = BlimsController.balikPersetujuan(back);
        BlimsSample s = this.svc.sample(id);
        if (s == null) {
            ra.addFlashAttribute("flashError", "Sample tidak ditemukan.");
            return "redirect:" + kembali;
        }
        if (!"Registered".equals(s.getStatus())) {
            ra.addFlashAttribute("flashError", "Sample " + s.getSampleCode()
                    + " tidak bisa di-submit karena statusnya sudah \"" + s.getStatus() + "\".");
            return "redirect:" + kembali;
        }

        String statusSurel = this.submitDanKirimSurel(s, principal != null ? principal.getName() : "admin");
        ra.addFlashAttribute("flash", "Sample " + s.getSampleCode() + " di-submit - menunggu persetujuan "
                + BlimsController.tujuanPersetujuan(s) + ". Surel: " + statusSurel);
        return "redirect:" + kembali;
    }

    @PostMapping(value={"/laboratory/sample/superior-approve/{id}"})
    public String superiorApprove(@PathVariable Long id, @RequestParam(required=false) String back,
                                  Principal principal, RedirectAttributes ra) {
        String kembali = BlimsController.balikPersetujuan(back);
        BlimsSample s = this.svc.sample(id);
        if (s == null || !"Submitted".equals(s.getStatus())) {
            ra.addFlashAttribute("flashError", "Hanya sample berstatus \"Submitted\" yang bisa disetujui.");
            return "redirect:" + kembali;
        }
        if (!this.bolehSetujuSample(s, this.nikSaya(principal))) {
            ra.addFlashAttribute("flashError", "Anda bukan atasan penyetuju sample "
                    + s.getSampleCode() + ". Yang berhak: "
                    + (s.getSuperiorName() != null ? s.getSuperiorName() : "belum ditentukan")
                    + (s.getSuperiorPosition() != null ? " (" + s.getSuperiorPosition() + ")" : "") + ".");
            return "redirect:" + kembali;
        }
        this.svc.superiorApprove(id, principal != null ? principal.getName() : "admin");
        ra.addFlashAttribute("flash", "Sample " + s.getSampleCode()
                + " disetujui - sekarang bisa diterima di Reception and Allocation.");
        return "redirect:" + kembali;
    }

    @PostMapping(value={"/laboratory/sample/superior-reject/{id}"})
    public String superiorReject(@PathVariable Long id, @RequestParam(required=false) String note,
                                 @RequestParam(required=false) String back,
                                 Principal principal, RedirectAttributes ra) {
        String kembali = BlimsController.balikPersetujuan(back);
        BlimsSample s = this.svc.sample(id);
        if (s == null || !"Submitted".equals(s.getStatus())) {
            ra.addFlashAttribute("flashError", "Hanya sample berstatus \"Submitted\" yang bisa ditolak.");
            return "redirect:" + kembali;
        }
        if (!this.bolehSetujuSample(s, this.nikSaya(principal))) {
            ra.addFlashAttribute("flashError", "Anda bukan atasan penyetuju sample "
                    + s.getSampleCode() + ". Yang berhak: "
                    + (s.getSuperiorName() != null ? s.getSuperiorName() : "belum ditentukan")
                    + (s.getSuperiorPosition() != null ? " (" + s.getSuperiorPosition() + ")" : "") + ".");
            return "redirect:" + kembali;
        }
        this.svc.superiorReject(id, principal != null ? principal.getName() : "admin", note);
        ra.addFlashAttribute("flash", "Sample " + s.getSampleCode()
                + " dikembalikan ke status Registered - pendaftar bisa memperbaiki lalu submit ulang.");
        return "redirect:" + kembali;
    }

    /** Hanya mengizinkan balik ke halaman Laboratory Data, mencegah redirect terbuka. */
    private static String balikPersetujuan(String back) {
        return back != null && back.startsWith("/laboratory/") ? back : "/laboratory/sample-approval";
    }

    @GetMapping(value={"/laboratory/attachment/{id}"})
    public ResponseEntity<byte[]> attachment(@PathVariable Long id) throws IOException {
        BlimsSample s = this.svc.sample(id);
        if (s == null || s.getAttachmentPath() == null) {
            return ResponseEntity.notFound().build();
        }
        Path p = Paths.get(s.getAttachmentPath());
        if (!Files.exists(p)) {
            return ResponseEntity.notFound().build();
        }
        String name = s.getAttachmentName() != null ? s.getAttachmentName() : p.getFileName().toString();
        return ((ResponseEntity.BodyBuilder)ResponseEntity.ok().header("Content-Disposition", "attachment; filename=\"" + name + "\"")).contentType(MediaType.APPLICATION_OCTET_STREAM).body(Files.readAllBytes(p));
    }

    private void attachDefaultTests(BlimsSample s) {
        Optional<BlimsMasterItem> sub = this.svc.masters("SUBSTANCE").stream().filter(m -> Objects.equals(m.getCode(), s.getSubstanceCode())).findFirst();
        String tests = sub.map(BlimsMasterItem::getC2).orElse(null);
        if (tests == null || tests.trim().isEmpty()) {
            return;
        }
        int order = 1;
        for (String code : tests.split(",")) {
            String c = code.trim();
            if (c.isEmpty()) continue;
            Optional<BlimsMasterItem> tm = this.svc.masters("TEST").stream().filter(t -> Objects.equals(t.getCode(), c)).findFirst();
            String desc = tm.map(BlimsMasterItem::getName).orElse(c);
            String unit = tm.map(BlimsMasterItem::getC4).orElse(null);
            this.svc.save(BlimsSampleTest.builder().sample(s).testCode(c).description(desc).resultUnits(unit).orderNo(order++).build());
        }
    }

    @GetMapping(value={"/laboratory/reception"})
    public String reception(@RequestParam(defaultValue="allocation") String tab, @RequestParam(required=false) String jenis, @RequestParam(required=false) String sampleCode, @RequestParam(required=false) String substance, @RequestParam(required=false) String lotNumber, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to, Model model) {
        model.addAttribute("active", "reception");
        model.addAttribute("tab", tab);
        this.addMasters(model);
        this.addFilters(model, sampleCode, substance, lotNumber, from, to, jenis);
        /* Hanya sample yang SUDAH disetujui atasan yang boleh muncul di sini.
           Sebelumnya daftarnya memakai "Registered", sehingga sample yang baru
           didaftarkan langsung bisa di-Receive tanpa submit & persetujuan.

           Tab "receive" DIHAPUS 21 Agu 2026 (permintaan client: isinya terlihat
           sama saja dengan Allocation), jadi bawaannya sekarang "allocation".
           Tab Scan ikut memakai daftar status yang sama -- dulu ia berbagi
           cabang dengan tab receive, dan kalau dibiarkan, sample yang sudah
           Received tidak akan ketemu waktu barcode-nya dipindai. */
        List<String> statuses = Arrays.asList("Approved by Superior", "Received");
        model.addAttribute("samples", BlimsController.saringJenis(
                this.svc.findSamples(sampleCode, substance, null, statuses, lotNumber, from, to, null), jenis));
        return "blims/reception";
    }

    @PostMapping(value={"/laboratory/reception/receive/{id}"})
    public String receive(@PathVariable Long id, RedirectAttributes ra) {
        this.svc.receive(id, false);
        ra.addFlashAttribute("flash", "Sample received");
        return "redirect:/laboratory/reception";
    }

    /**
     * Lab menolak sample (R-25, transkrip [81]).
     *
     * <p>Alasannya WAJIB (R-26). Dijaga di dua tempat: layar menandai kotaknya
     * required, dan {@link BlimsService#tolakOlehLab} menolak alasan kosong lagi
     * -- kotak required cuma menjaga orang yang memakai formulirnya.
     */
    @PostMapping(value={"/laboratory/reception/reject/{id}"})
    public String tolakSampleLab(@PathVariable Long id, @RequestParam(required=false) String reason,
                                 Principal principal, RedirectAttributes ra) {
        BlimsSample s = this.svc.sample(id);
        String user = principal != null ? principal.getName() : "admin";
        String gagal = this.svc.tolakOlehLab(id, user, reason);
        if (gagal != null) {
            ra.addFlashAttribute("flashError", gagal);
            return "redirect:/laboratory/reception";
        }
        String surel = s == null ? "TANPA ALAMAT"
                : this.approvalMail.kirimPenolakanLab(s, reason, user, s.getSubmitterEmail());
        /* Hasil pengiriman surel ikut ditulis apa adanya. Penolakan yang tidak
           sampai ke pemohon sama saja dengan sample yang hilang tanpa kabar,
           dan itu harus terlihat saat itu juga -- bukan cuma di log. */
        ra.addFlashAttribute("flash", "Sample ditolak. Pemberitahuan ke pemohon: " + surel);
        return "redirect:/laboratory/reception";
    }

    @PostMapping(value={"/laboratory/sample/edit/{id}"})
    public String editSample(@PathVariable Long id, @RequestParam String sampleCode, @RequestParam(required=false) String description, @RequestParam(required=false) String lotNumber, @RequestParam(required=false) String back, RedirectAttributes ra) {
        BlimsSample s = this.svc.sample(id);
        if (s != null && sampleCode != null && !sampleCode.trim().isEmpty()) {
            try {
                s.setSampleCode(sampleCode.trim());
                if (description != null) {
                    s.setDescription(BlimsController.emptyToNull(description));
                }
                if (lotNumber != null) {
                    s.setLotNumber(BlimsController.emptyToNull(lotNumber));
                }
                this.svc.save(s);
                ra.addFlashAttribute("flash", "Sample updated");
            }
            catch (Exception e) {
                ra.addFlashAttribute("flashError", "Cannot update sample (code must be unique)");
            }
        }
        return "redirect:" + BlimsController.safeBack(back);
    }

    /**
     * Edit Sample (Reception & Preparation, permintaan Lab 14-10): sample point
     * dipilih dari master (Jenis Sampel > Sub Unit) -- ikut memperbarui jenis,
     * site, plant, unit, sub unit -- plus Size, Container, dan parameter.
     * Parameter yang sudah ada hasilnya tidak pernah dihapus (syncSampleTests).
     */
    @PostMapping(value={"/laboratory/reception/edit/{id}"})
    public String editSampleMaster(@PathVariable Long id, @RequestParam(required=false) String substanceCode,
                             @RequestParam(required=false) String sampleSize, @RequestParam(required=false) String sizeUnit,
                             @RequestParam(required=false) String containerType,
                             @RequestParam(required=false) List<String> parameters,
                             @RequestParam(required=false) String adaParam,
                             @RequestParam(required=false) String back, Principal principal, RedirectAttributes ra) {
        String balik = "redirect:" + BlimsController.safeBack(back);
        String tolak = this.tolakUbahSample(id, principal);
        if (tolak != null) {
            ra.addFlashAttribute("flashError", tolak);
            return balik;
        }
        BlimsSample s = this.svc.sample(id);
        Double size = null;
        if (sampleSize != null && !sampleSize.trim().isEmpty()) {
            try {
                size = Double.valueOf(sampleSize.trim().replace(',', '.'));
            } catch (NumberFormatException e) {
                ra.addFlashAttribute("flashError", "Size harus berupa angka.");
                return balik;
            }
        }
        String kode = substanceCode == null ? "" : substanceCode.trim();
        if (!kode.isEmpty() && !kode.equalsIgnoreCase(n(s.getSubstanceCode()))) {
            BlimsMasterItem titik = this.svc.masters("SUBSTANCE").stream()
                    .filter(m -> m.getCode() != null && m.getCode().trim().equalsIgnoreCase(kode)).findFirst().orElse(null);
            if (titik == null) {
                ra.addFlashAttribute("flashError", "Sample point " + kode + " tidak ditemukan di master.");
                return balik;
            }
            s.setSubstanceCode(titik.getCode());
            s.setSampleType(BlimsController.emptyToNull(titik.getC1()));
            s.setSite(BlimsController.emptyToNull(titik.getC6()));
            s.setPlant(BlimsController.emptyToNull(titik.getC3()));
            s.setUnitName(BlimsController.emptyToNull(titik.getC4()));
            s.setSubUnit(BlimsController.emptyToNull(titik.getC5()));
        }
        s.setSampleSize(size);
        s.setSizeUnit(BlimsController.emptyToNull(sizeUnit));
        s.setContainerType(BlimsController.emptyToNull(containerType));
        this.svc.save(s);
        if ("1".equals(adaParam) && parameters != null && !parameters.isEmpty()) {
            this.svc.syncSampleTests(id, parameters);
        }
        ra.addFlashAttribute("flash", "Sample " + (s.isKodeSementara() ? n(s.getBatchCode()) : s.getSampleCode()) + " diperbarui.");
        return balik;
    }

    @PostMapping(value={"/laboratory/sample/change-substance/{id}"})
    public String changeSubstance(@PathVariable Long id, @RequestParam String substanceCode, @RequestParam(required=false) String back, RedirectAttributes ra) {
        BlimsSample s = this.svc.sample(id);
        if (s != null && substanceCode != null && !substanceCode.trim().isEmpty()) {
            s.setSubstanceCode(substanceCode);
            this.svc.save(s);
            ra.addFlashAttribute("flash", "Substance changed to " + substanceCode);
        }
        return "redirect:" + BlimsController.safeBack(back);
    }

    private static String safeBack(String back) {
        return back != null && back.startsWith("/laboratory/") ? back : "/laboratory/reception";
    }

    @GetMapping(value={"/laboratory/preparation"})
    public String preparation(@RequestParam(defaultValue="preparation") String tab, @RequestParam(required=false) String jenis, @RequestParam(required=false) String sampleCode, @RequestParam(required=false) String substance, @RequestParam(required=false) String lotNumber, @RequestParam(required=false) Long selected, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to, Principal principal, Model model) {
        model.addAttribute("active", "preparation");
        model.addAttribute("tab", tab);
        this.addMasters(model);
        this.addFilters(model, sampleCode, substance, lotNumber, from, to, jenis);
        List<BlimsSample> semua = BlimsController.saringJenis(
                this.svc.findSamples(sampleCode, substance, null, Arrays.asList("Received"), lotNumber, from, to, null), jenis);
        List<BlimsSample> samples = this.punyaSaya(semua, principal);
        model.addAttribute("samples", samples);
        model.addAttribute("lihatSemua", Boolean.valueOf(BlimsController.bolehSetujuAtasan()));
        model.addAttribute("disembunyikan", Integer.valueOf(semua.size() - samples.size()));
        /* Panel parameter untuk sample terpilih: di sinilah analis menetapkan
           ALAT yang dipakai per parameter (mis. E-COLI pakai inkubator A atau B)
           sebelum sample masuk Result Entry. Pola pemilihan barisnya sama dengan
           halaman Result Entry supaya kebiasaan pemakainya tidak berubah. */
        Long sel = selected != null ? selected : (samples.isEmpty() ? null : samples.get(0).getId());
        model.addAttribute("selectedId", sel);
        model.addAttribute("selectedSample", sel != null ? this.svc.sample(sel) : null);
        model.addAttribute("associatedTests", sel != null ? this.svc.testsOf(sel) : Collections.emptyList());
        this.tambahPilihanMetode(model, sel);
        return "blims/preparation";
    }

    /**
     * Pilihan metode uji dan alat PER PARAMETER untuk sample yang sedang dibuka
     * (R-17, R-18).
     *
     * <p>Dikirim sebagai peta {@code testId -> daftar pilihan}, bukan satu
     * daftar global: yang boleh dipakai untuk pH berbeda dari yang boleh dipakai
     * untuk e.coli, dan satu dropdown berisi 177 dokumen untuk semua parameter
     * sama saja dengan tidak ada pemetaan.
     */
    private void tambahPilihanMetode(Model model, Long sampleId) {
        Map<String, List<Map<String, String>>> metodePerTest = new LinkedHashMap<>();
        Map<String, List<Map<String, String>>> alatPerTest = new LinkedHashMap<>();
        Map<String, String> belumDipetakan = new LinkedHashMap<>();
        if (sampleId != null) {
            /* 14-10 (permintaan Lab): pilihan Method = metode yang DITAUTKAN di
               Master Parameter untuk sample point + parameter ini (SPSPEC c3),
               bukan seluruh register TKI/TKPA/TKO/TRA. Belum ditautkan -> kosong.
               Metode yang sudah tersimpan di hasil uji tetap ikut ditampilkan
               supaya pilihan lama tidak hilang diam-diam saat disimpan ulang. */
            Map<String, BlimsMasterItem> metodePerKode = new LinkedHashMap<>();
            for (BlimsMasterItem m : this.svc.masters(BlimsParamMapping.MODUL_SUMBER_METODE)) {
                if (m.getCode() != null) metodePerKode.put(m.getCode(), m);
            }
            for (BlimsSampleTest t : this.svc.testsOf(sampleId)) {
                String kunci = String.valueOf(t.getId());
                List<Map<String, String>> metode = new ArrayList<>();
                List<String> tautan = BlimsSpecTitik.daftarMetode(this.specTitik.baris(
                        t.getSample() == null ? null : t.getSample().getSubstanceCode(), t.getTestCode()));
                if (t.getMetodeUji() != null && !t.getMetodeUji().trim().isEmpty() && !tautan.contains(t.getMetodeUji())) {
                    tautan.add(t.getMetodeUji());
                }
                for (String kode : tautan) {
                    BlimsMasterItem m = metodePerKode.get(kode);
                    Map<String, String> p = new LinkedHashMap<>();
                    p.put("kode", kode);
                    p.put("nama", m == null || m.getName() == null ? kode : m.getName());
                    metode.add(p);
                }
                List<Map<String, String>> alat = new ArrayList<>();
                for (BlimsMasterItem m : this.petaParam.alatUntuk(t.getTestCode())) {
                    Map<String, String> p = new LinkedHashMap<>();
                    p.put("kode", m.getCode());
                    p.put("nama", m.getName() == null ? m.getCode() : m.getName());
                    /* Dari register alat Maintenance atau dari master INSTRUMENT
                       lama. Dibedakan di layar supaya terlihat mana yang punya
                       nomor seri, lokasi, dan jadwal kalibrasi -- dan mana yang
                       cuma nama tanpa riwayat apa pun. */
                    p.put("sumber", "MNT_ASSET".equals(m.getModule()) ? "aset" : "lama");
                    alat.add(p);
                }
                metodePerTest.put(kunci, metode);
                alatPerTest.put(kunci, alat);
                belumDipetakan.put(kunci, metode.isEmpty() ? "ya" : "tidak");
            }
        }
        model.addAttribute("metodePerTest", metodePerTest);
        model.addAttribute("alatPerTest", alatPerTest);
        model.addAttribute("metodeBelumDipetakan", belumDipetakan);
        /* Nol berarti register alat Maintenance masih kosong. Ditampilkan apa
           adanya di Preparation bersama jalan menuju layarnya -- register alat
           adalah data client, bukan sesuatu yang boleh diisi sendiri di sini. */
        model.addAttribute("jumlahAset", Integer.valueOf(this.petaParam.jumlahAsetTerdaftar()));
    }

    /**
     * Menetapkan alat untuk satu parameter. Kolom {@code instrument} sudah lama
     * ada di BlimsSampleTest dan ditampilkan di Result Entry, tapi sebelum ini
     * tidak ada satu pun layar yang bisa mengisinya - jadi selalu kosong.
     */
    /**
     * Menyimpan alat untuk SEMUA parameter sebuah sample sekaligus.
     *
     * <p>Menggantikan tombol Save per baris: satu sample bisa punya belasan
     * parameter dan menyimpannya satu per satu berarti belasan kali muat ulang
     * halaman. Parameter milik sample lain diabaikan, jadi nama field yang
     * dikarang tidak bisa dipakai menyentuh data sample lain.
     */
    /**
     * Mengembalikan sample dari Preparation ke Reception &amp; Allocation.
     *
     * <p>Client: <i>"di preparation bisa kembali karena salah assign analyst"</i>.
     * Analis ditetapkan waktu sample diterima, dan sebelum ini penetapan yang
     * keliru hanya bisa diperbaiki dengan menyuruh orangnya mengerjakan sample
     * yang bukan bagiannya.
     */
    @PostMapping(value={"/laboratory/preparation/kembali-reception/{sampleId}"})
    public String kembaliKeReception(@PathVariable Long sampleId,
                                     @RequestParam(required=false) String reason,
                                     Principal principal, RedirectAttributes ra) {
        /* Batas antar analis berlaku di sini juga. TERLEWAT waktu penjaga
           dipasang 26 Agu: yang dijaga cuma jalur yang MENGISI hasil, padahal
           memundurkan sample orang lain justru lebih mengganggu -- pekerjaannya
           hilang dari antreannya tanpa ia melakukan apa pun. Client
           menemukannya. */
        String tolakMundur = this.tolakUbahSample(sampleId, principal);
        if (tolakMundur != null) {
            ra.addFlashAttribute("flashError", tolakMundur);
            return "redirect:/laboratory/preparation?selected=" + sampleId;
        }
        String user = principal != null ? principal.getName() : "admin";
        String gagal = this.svc.kembaliKeTahap(sampleId, "Received", "Approved by Superior",
                reason, user, "dikembalikan ke Reception");
        if (gagal != null) {
            ra.addFlashAttribute("flashError", gagal);
            return "redirect:/laboratory/preparation?selected=" + sampleId;
        }
        ra.addFlashAttribute("flash", "Sample dikembalikan ke Reception & Allocation. "
                + "Analisnya bisa ditetapkan ulang di sana.");
        return "redirect:/laboratory/reception";
    }

    @PostMapping(value={"/laboratory/preparation/instrument-multi/{sampleId}"})
    public String simpanAlatSekaligus(@PathVariable Long sampleId,
                                      @RequestParam Map<String, String> semua,
                                      Principal principal, RedirectAttributes ra) {
        String tolakSimpan = this.tolakUbahSample(sampleId, principal);
        if (tolakSimpan != null) {
            ra.addFlashAttribute("flashError", tolakSimpan);
            return "redirect:/laboratory/preparation?selected=" + sampleId;
        }
        /* Alat DAN metode uji disimpan dalam satu tombol. Dulu hanya alat.
           Dipisah jadi dua tombol berarti analis bisa mengganti metodenya lalu
           menekan tombol yang salah dan kehilangan suntingannya tanpa tanda. */
        int nAlat = 0;
        int nMetode = 0;
        for (BlimsSampleTest t : this.svc.testsOf(sampleId)) {
            boolean berubah = false;

            String nilai = semua.get("alat_" + t.getId());
            if (nilai != null) {
                String bersih = nilai.trim().isEmpty() ? null : nilai.trim();
                if (!java.util.Objects.equals(bersih, t.getInstrument())) {
                    t.setInstrument(bersih);
                    berubah = true;
                    nAlat++;
                }
            }

            String metode = semua.get("metode_" + t.getId());
            if (metode != null) {
                String bersih = metode.trim().isEmpty() ? null : metode.trim();
                if (!java.util.Objects.equals(bersih, t.getMetodeUji())) {
                    t.setMetodeUji(bersih);
                    berubah = true;
                    nMetode++;
                }
            }

            if (berubah) {
                this.svc.save(t);
            }
        }
        int n = nAlat + nMetode;
        ra.addFlashAttribute(n > 0 ? "flash" : "flashError", n > 0
                ? "Tersimpan: " + nAlat + " perubahan alat, " + nMetode + " perubahan metode uji."
                : "Tidak ada perubahan untuk disimpan.");
        /* #panel-alat: menyimpan memang HARUS memuat ulang -- ini POST lalu
           redirect, pola yang membuat tombol refresh peramban tidak mengirim
           ulang kiriman yang sama. Yang mengganggu bukan muat ulangnya,
           melainkan terlempar ke ATAS halaman: panel alat ada jauh di bawah
           tabel sample, jadi sesudah menyimpan orang harus menggulir turun
           lagi setiap kali. Client menyebutnya "kayak refresh".

           Jangkar ini mengembalikannya ke panel yang tadi dikerjakan. */
        return "redirect:/laboratory/preparation?selected=" + sampleId + "#panel-alat";
    }

    @PostMapping(value={"/laboratory/preparation/instrument/{testId}"})
    public String setInstrument(@PathVariable Long testId, @RequestParam(required=false) String instrument,
                                @RequestParam(required=false) Long selected,
                                Principal principal, RedirectAttributes ra) {
        String tolakAlat = this.tolakUbahTest(testId, principal);
        if (tolakAlat != null) {
            ra.addFlashAttribute("flashError", tolakAlat);
            return "redirect:/laboratory/preparation" + (selected != null ? "?selected=" + selected : "");
        }
        BlimsSampleTest t = this.svc.sampleTest(testId);
        if (t == null) {
            ra.addFlashAttribute("flashError", "Parameter tidak ditemukan.");
            return "redirect:/laboratory/preparation";
        }
        t.setInstrument(BlimsController.emptyToNull(instrument));
        this.svc.save(t);
        ra.addFlashAttribute("flash", "Alat untuk " + t.getTestCode() + " disimpan"
                + (t.getInstrument() == null ? " (dikosongkan)." : ": " + t.getInstrument() + "."));
        return "redirect:/laboratory/preparation" + (selected != null ? "?selected=" + selected : "");
    }

    @PostMapping(value={"/laboratory/preparation/prepare/{id}"})
    public String prepare(@PathVariable Long id, Principal principal, RedirectAttributes ra) {
        String tolakPrep = this.tolakUbahSample(id, principal);
        if (tolakPrep != null) {
            ra.addFlashAttribute("flashError", tolakPrep);
            return "redirect:/laboratory/preparation?selected=" + id;
        }
        this.svc.prepare(id);
        ra.addFlashAttribute("flash", "Sample siap diuji. Isi hasilnya di sini.");
        /* Langsung ke Result Entry dengan sample-nya sudah terpilih: sesudah
           menekan Prepare, satu-satunya hal berikutnya yang dilakukan analis
           memang mengisi hasil sample itu. */
        return "redirect:/laboratory/result-entry?selected=" + id;
    }

    /** Prepare beberapa sample tercentang sekaligus (checklist Preparation, 14-10). */
    @PostMapping(value={"/laboratory/preparation/prepare-banyak"})
    public String prepareBanyak(@RequestParam(required=false) List<Long> ids, Principal principal, RedirectAttributes ra) {
        if (ids == null || ids.isEmpty()) {
            ra.addFlashAttribute("flashError", "Centang sample yang mau di-Prepare.");
            return "redirect:/laboratory/preparation";
        }
        int ok = 0;
        List<String> ditolak = new ArrayList<>();
        for (Long id : ids) {
            String tolak = this.tolakUbahSample(id, principal);
            if (tolak != null) {
                BlimsSample s = this.svc.sample(id);
                ditolak.add((s == null ? String.valueOf(id) : s.getSampleCode()) + ": " + tolak);
                continue;
            }
            this.svc.prepare(id);
            ok++;
        }
        if (ok > 0) {
            ra.addFlashAttribute("flash", ok + " sample siap diuji." + (ditolak.isEmpty() ? "" : " Dilewati: " + String.join("; ", ditolak)));
        } else {
            ra.addFlashAttribute("flashError", "Tidak ada sample yang di-Prepare. " + String.join("; ", ditolak));
        }
        return ok > 0 ? "redirect:/laboratory/result-entry" : "redirect:/laboratory/preparation";
    }

    @PostMapping(value={"/laboratory/preparation/unreceive/{id}"})
    public String unreceive(@PathVariable Long id, Principal principal, RedirectAttributes ra) {
        String tolakUn = this.tolakUbahSample(id, principal);
        if (tolakUn != null) {
            ra.addFlashAttribute("flashError", tolakUn);
            return "redirect:/laboratory/preparation?selected=" + id;
        }
        this.svc.receive(id, true);
        ra.addFlashAttribute("flash", "Sample un-received");
        return "redirect:/laboratory/preparation";
    }

    @GetMapping(value={"/laboratory/runsheets"})
    public String runsheets(Model model) {
        model.addAttribute("active", "runsheets");
        model.addAttribute("runs", this.svc.runsheets());
        model.addAttribute("analysts", this.svc.masters("RESOURCE"));
        model.addAttribute("instruments", this.svc.masters("INSTRUMENT"));
        /* daftar pilihan: parameter nonaktif disembunyikan */
        model.addAttribute("tests", this.svc.masters("TEST").stream().filter(BlimsParamAdminController::aktif).collect(Collectors.toList()));
        return "blims/runsheets";
    }

    @PostMapping(value={"/laboratory/runsheets/create"})
    public String createRun(@RequestParam(required=false) String analyst, @RequestParam(required=false) String instrument, @RequestParam(required=false) String testCode, @RequestParam(required=false, defaultValue="Manual") String runsheetType, Principal principal, RedirectAttributes ra) {
        BlimsRunsheet r = BlimsRunsheet.builder().runCode(this.svc.nextRunCode()).analyst(analyst == null || analyst.trim().isEmpty() ? (principal != null ? principal.getName() : "admin") : analyst).instrument(BlimsController.emptyToNull(instrument)).testCode(BlimsController.emptyToNull(testCode)).dateCreated(LocalDate.now()).runsheetType(runsheetType).status("Not Started").build();
        this.svc.save(r);
        ra.addFlashAttribute("flash", "Runsheet " + r.getRunCode() + " created");
        return "redirect:/laboratory/runsheets";
    }

    @PostMapping(value={"/laboratory/runsheets/delete/{id}"})
    public String deleteRun(@PathVariable Long id, RedirectAttributes ra) {
        this.svc.deleteRunsheet(id);
        ra.addFlashAttribute("flash", "Runsheet deleted");
        return "redirect:/laboratory/runsheets";
    }

    @GetMapping(value={"/laboratory/result-entry"})
    public String resultEntry(@RequestParam(defaultValue="by-sample") String tab, @RequestParam(required=false) String jenis, @RequestParam(required=false) String param, @RequestParam(required=false) String sampleCode, @RequestParam(required=false) String substance, @RequestParam(required=false) String lotNumber, @RequestParam(required=false) Long selected, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to, Principal principal, Model model) {
        model.addAttribute("active", "result-entry");
        model.addAttribute("tab", tab);
        this.addMasters(model);
        this.addFilters(model, sampleCode, substance, lotNumber, from, to, jenis);
        model.addAttribute("unitByTest", this.svc.masters("TEST").stream().filter(m -> m.getC4() != null && !m.getC4().trim().isEmpty()).collect(Collectors.toMap(BlimsMasterItem::getCode, BlimsMasterItem::getC4, (a, b) -> a)));
        model.addAttribute("lihatSemua", Boolean.valueOf(BlimsController.bolehSetujuAtasan()));
        model.addAttribute("disembunyikan", Integer.valueOf(0));
        if ("multi".equals(tab)) {
            this.tambahGridPutaran(model,
                    this.punyaSaya(BlimsController.saringJenis(this.svc.findSamples(sampleCode, substance, null,
                            Arrays.asList("Prepared", "Received", "Tested"), lotNumber, from, to, null), jenis),
                            principal));
        } else if ("by-test".equals(tab)) {
            /* Parameternya DIPILIH lebih dulu. Tanpa itu daftarnya cuma "semua
               yang belum dikerjakan" disusun acak -- tab yang namanya menjanjikan
               penyaringan per parameter tapi tidak pernah menyaring apa pun. */
            /* Disaring dengan aturan yang sama dengan tab By Sample: tab ini
               memakai daftar HASIL UJI, bukan daftar sample, jadi tanpa
               penyaringan sendiri ia jadi pintu belakang yang menampilkan
               seluruh pekerjaan lab di layar kerja seorang analis. */
            List<BlimsSampleTest> menunggu = new ArrayList<>();
            for (BlimsSampleTest x : this.svc.testsByStatus(Arrays.asList("Not Started", "Entered"))) {
                if (this.tolakUbah(x.getSample(), principal) == null) {
                    menunggu.add(x);
                }
            }
            java.util.LinkedHashMap<String, Integer> pilihan = new LinkedHashMap<>();
            for (BlimsSampleTest x : menunggu) {
                String k = n(x.getTestCode());
                if (!k.isEmpty()) {
                    pilihan.merge(k, Integer.valueOf(1), Integer::sum);
                }
            }
            List<Map<String, Object>> daftarParam = new ArrayList<>();
            for (Map.Entry<String, Integer> e : pilihan.entrySet()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("kode", e.getKey());
                m.put("jumlah", e.getValue());
                daftarParam.add(m);
            }
            daftarParam.sort((a, b) -> String.valueOf(a.get("kode")).compareToIgnoreCase(String.valueOf(b.get("kode"))));
            model.addAttribute("paramPilihan", daftarParam);

            String dipilih = param == null || param.trim().isEmpty() ? null : param.trim();
            model.addAttribute("fParam", dipilih);
            List<BlimsSampleTest> tampil = new ArrayList<>();
            if (dipilih != null) {
                for (BlimsSampleTest x : menunggu) {
                    if (dipilih.equalsIgnoreCase(x.getTestCode())) {
                        tampil.add(x);
                    }
                }
            }
            model.addAttribute("pendingTests", tampil);
        } else {
            List<BlimsSample> semua = BlimsController.saringJenis(
                    this.svc.findSamples(sampleCode, substance, null, Arrays.asList("Prepared", "Received", "Tested"), lotNumber, from, to, null), jenis);
            List<BlimsSample> samples = this.punyaSaya(semua, principal);
            model.addAttribute("samples", samples);
            model.addAttribute("disembunyikan", Integer.valueOf(semua.size() - samples.size()));
            Long sel = selected != null ? selected : (samples.isEmpty() ? null : samples.get(0).getId());
            model.addAttribute("selectedId", sel);
            model.addAttribute("selectedSample", sel != null ? this.svc.sample(sel) : null);
            model.addAttribute("associatedTests", sel != null ? this.svc.testsOf(sel) : Collections.emptyList());
            /* Injeksi GC yang TERSIMPAN untuk sample ini. Selalu di-put walau
               kosong: fragment yang membacanya berjalan tanpa syarat, dan atribut
               yang kadang ada kadang tidak adalah cara paling mudah membuat
               halaman diam-diam gagal render. */
            model.addAttribute("gcRunsTersimpan",
                    sel != null ? this.svc.gcRuns(sel) : Collections.emptyList());
            /* Berapa versi bukti per parameter, untuk lencana angka di kolom
               Bukti. Semua id di-put termasuk yang nol, supaya SpEL tidak jatuh
               ke ReflectivePropertyAccessor waktu key-nya tidak ada. */
            java.util.Map<Long, Integer> versiBukti = new java.util.LinkedHashMap<Long, Integer>();
            if (sel != null) {
                for (BlimsSampleTest bt : this.svc.testsOf(sel)) {
                    versiBukti.put(bt.getId(),
                            Integer.valueOf(this.svc.jumlahVersiLampiran(BlimsService.ATT_TEST, bt.getId())));
                }
            }
            model.addAttribute("versiBukti", versiBukti);
            /* Injeksi GC mana yang berkas mentahnya tersimpan. Injeksi lama
               (sebelum penyimpanan berkas dipasang) tidak punya, dan tautan
               yang menjanjikan berkas lalu berujung halaman kosong lebih buruk
               daripada tidak ada tautan sama sekali. */
            java.util.Map<Long, Boolean> berkasGcAda = new java.util.LinkedHashMap<Long, Boolean>();
            if (sel != null) {
                for (BlimsGcRun g : this.svc.gcRuns(sel)) {
                    berkasGcAda.put(g.getId(), Boolean.valueOf(
                            !this.svc.versiLampiran(BlimsService.ATT_GC, g.getId()).isEmpty()));
                }
            }
            model.addAttribute("berkasGcAda", berkasGcAda);
            /* Komposisi (parameter ber-induk) dipisah dari parameter tunggal:
               yang pertama tampil sebagai satu tabel melintang, yang kedua tetap
               sebagai tabel tegak seperti biasa. */
            this.tambahGrupKomposisi(model, sel,
                    sel != null ? this.svc.testsOf(sel) : Collections.<BlimsSampleTest>emptyList());

            /* Parameter yang belum ada nilainya -- inilah satu-satunya hal yang
               menahan sample berpindah ke Validation (refreshSampleStatus minta
               SELURUH parameter sudah Tested).

               Ditampilkan di layar, bukan cuma di pesan sesudah tombol ditekan:
               di tabel komposisi selebar empat belas kolom, tiga sel kosong tidak
               kelihatan, dan analis tidak punya cara menebak mana yang menahan.

               SELALU di-put walau kosong: atribut yang kadang ada kadang tidak
               membuat SpEL melempar EL1008E di tengah render. */
            List<String> belumTerisi = new ArrayList<>();
            if (sel != null) {
                Map<String, BlimsMasterItem> namaT = new LinkedHashMap<>();
                for (BlimsMasterItem m : this.svc.masters("TEST")) {
                    if (m.getCode() != null) {
                        namaT.put(m.getCode(), m);
                    }
                }
                for (BlimsSampleTest x : this.svc.testsOf(sel)) {
                    if (x.getResult() != null && !x.getResult().trim().isEmpty()) {
                        continue;
                    }
                    BlimsMasterItem m = namaT.get(x.getTestCode());
                    belumTerisi.add(m != null && m.getName() != null && !m.getName().trim().isEmpty()
                            ? m.getName() : n(x.getTestCode()));
                }
            }
            model.addAttribute("belumTerisi", belumTerisi);
            /* Pilihan metode & alat per parameter. Sejak keduanya bisa diperbaiki
               langsung di Result Entry, layar ini butuh daftar yang sama dengan
               Preparation -- tanpa ini metodePerTest bernilai null dan seluruh
               halaman gagal render dengan EL1011E. */
            this.tambahPilihanMetode(model, sel);
        }
        return "blims/result-entry";
    }

    @PostMapping(value={"/laboratory/result-entry/save/{testId}"})
    public String saveResult(@PathVariable Long testId, @RequestParam(required=false) String value, @RequestParam(required=false) String remark, @RequestParam(required=false) Long selected, @RequestParam(required=false) String tab, Principal principal, RedirectAttributes ra) {
        String tolakSatu = this.tolakUbahTest(testId, principal);
        if (tolakSatu != null) {
            ra.addFlashAttribute("flashError", tolakSatu);
            return "redirect:/laboratory/result-entry" + (selected != null ? "?selected=" + selected : "");
        }
        this.svc.simpanHasil(testId, value, remark, principal != null ? principal.getName() : "admin");
        ra.addFlashAttribute("flash", "Hasil tersimpan.");
        if ("by-test".equals(tab)) {
            return "redirect:/laboratory/result-entry?tab=by-test";
        }
        return "redirect:/laboratory/result-entry" + (String)(selected != null ? "?selected=" + selected : "");
    }

    @PostMapping(value={"/laboratory/result-entry/save-multi"})
    public String saveMulti(@RequestParam Map<String, String> params,
                            @RequestParam(required=false) String tab,
                            @RequestParam(required=false) String param,
                            Principal principal, RedirectAttributes ra) {
        String user = principal != null ? principal.getName() : "admin";
        int count = 0;
        java.util.LinkedHashSet<String> ditolak = new java.util.LinkedHashSet<>();
        for (String key : params.keySet()) {
            if (!key.startsWith("v_")) continue;
            String idStr = key.substring(2);
            Long testId;
            try {
                testId = Long.valueOf(idStr);
            }
            catch (NumberFormatException e) {
                continue;
            }
            String v = params.get("v_" + idStr);
            String rm = params.get("rm_" + idStr);
            boolean has = v != null && !v.trim().isEmpty() || rm != null && !rm.trim().isEmpty();
            if (!has) {
                continue;
            }
            /* Batas antar analis berlaku di SINI juga. Layar ini menampilkan
               sample milik banyak orang sekaligus, jadi tanpa penjagaan yang
               sama, satu tombol Simpan bisa menulis ke pekerjaan seluruh lab --
               justru jalan yang paling mudah untuk menembus aturannya. */
            BlimsSampleTest tt = this.svc.sampleTest(testId);
            String tolak = tt == null ? null : this.tolakUbah(tt.getSample(), principal);
            if (tolak != null) {
                ditolak.add(tt.getSample() == null ? "?" : n(tt.getSample().getSampleCode()));
                continue;
            }
            this.svc.simpanHasil(testId, v, rm, user);
            ++count;
        }
        StringBuilder pesan = new StringBuilder(count + " nilai tersimpan");
        if (!ditolak.isEmpty()) {
            pesan.append(" \u00b7 dilewati karena ditugaskan ke analis lain: ")
                    .append(String.join(", ", ditolak));
        }
        ra.addFlashAttribute(ditolak.isEmpty() ? "flash" : "flashError", pesan.toString() + ".");
        /* Kembali ke tab ASALNYA. Sebelumnya selalu ke tab multi, jadi menyimpan
           dari tab Per Parameter melemparkan orang ke layar lain tanpa sebab. */
        if ("by-test".equals(tab)) {
            return "redirect:/laboratory/result-entry?tab=by-test"
                    + (param == null || param.trim().isEmpty() ? "" : "&param=" + urlAman(param.trim()));
        }
        return "redirect:/laboratory/result-entry?tab=multi";
    }

    /**
     * Melampirkan bukti mentah pada satu parameter uji.
     *
     * <p>R-27 (notulensi 43): unggahan kedua TIDAK lagi menghapus jejak yang
     * pertama. Berkas fisiknya memang sejak dulu tidak pernah saling menimpa
     * (nama simpannya diberi cap waktu), tapi penunjuk di basis data cuma satu,
     * jadi begitu ditimpa berkas lamanya tidak bisa ditemukan siapa pun lagi.
     * Sekarang tiap unggahan dicatat sebagai satu versi, lengkap dengan siapa
     * dan kapan, dan semuanya tetap bisa diunduh.
     */
    /**
     * Menyimpan SELURUH isian satu sample sekaligus, dan - kalau diminta -
     * langsung melanjutkan yang tercentang ke Validation.
     *
     * <p>Sebelum ini tiap parameter punya tombol Save-nya sendiri, dan mengisi
     * sepuluh parameter berarti sepuluh kali muat ulang halaman sebelum boleh
     * mencentang apa pun. Yang lebih buruk: nilai yang sudah diketik tapi belum
     * di-Save tidak punya kotak centang (kotaknya cuma muncul untuk parameter
     * berstatus "Entered"), jadi urutannya WAJIB ketik &rarr; Save &rarr; muat
     * ulang &rarr; centang &rarr; Lanjutkan. Client menyebutnya apa adanya:
     * "kok saya harus save dulu".
     *
     * <p>Sekarang satu formulir memuat nilai, tanda pembanding, satuan, metode
     * uji, dan alat untuk semua parameter sekaligus. Menyimpan dulu baru
     * melepas, dalam satu permintaan, sehingga parameter yang baru diisi
     * detik itu juga sudah boleh dilanjutkan.
     */
    @PostMapping(value={"/laboratory/result-entry/simpan-semua/{sampleId}"})
    public String simpanSemuaHasil(@PathVariable Long sampleId,
                                   @RequestParam Map<String, String> semua,
                                   @RequestParam(required=false) List<String> pilih,
                                   @RequestParam(required=false) List<Long> gcpakai,
                                   @RequestParam(required=false) String lanjutkan,
                                   Principal principal, RedirectAttributes ra) {
        String tolak = this.tolakUbahSample(sampleId, principal);
        if (tolak != null) {
            ra.addFlashAttribute("flashError", tolak);
            return "redirect:/laboratory/result-entry?selected=" + sampleId;
        }
        String user = principal != null ? principal.getName() : "admin";

        /* Centang "Pakai" di tabel komposisi ikut tersimpan di sini, bukan lewat
           kiriman tersendiri per klik. Yang dulu: satu klik = satu POST = seluruh
           halaman digambar ulang ("kayak ke refresh", kata client) dan posisi
           gulirnya hilang.

           Kotak centang yang TIDAK tercentang memang tidak ikut terkirim -- itu
           perilaku HTML, bukan kelalaian. Jadi yang benar bukan "setel yang
           terkirim", melainkan menyetel SELURUH injeksi sample ini menurut ada
           atau tidaknya id-nya di daftar. Kalau tidak, mengosongkan centang
           terakhir tidak akan pernah tersimpan. */
        List<BlimsGcRun> injeksi = this.svc.gcRuns(sampleId);

        /* Nilai per senyawa di baris Running boleh dibetulkan (permintaan client:
           "angkanya juga tetap bisa diubah ... running 1 N2 itu 0.052, saya mau
           ganti jadi 0,53"). Kotaknya bernama gcv_<runId>_<index>.

           BERKAS ASLINYA TIDAK DISENTUH: ia tetap tersimpan utuh sebagai bukti
           dan tetap bisa diunduh. Itu yang membuat penyuntingan ini boleh ada --
           angka yang dipakai B-LIMS boleh dibetulkan justru karena angka
           aslinya tidak ikut hilang. */
        /* testId -> nama senyawa, dengan nama yang SAMA PERSIS dengan yang
           dipakai waktu tabelnya digambar (nama master TEST, atau deskripsi
           parameter kalau masternya tidak ada). Kalau keduanya berbeda, nilai
           yang disimpan tidak akan pernah ketemu lagi waktu dibaca. */
        Map<String, BlimsMasterItem> masterTest = new LinkedHashMap<>();
        for (BlimsMasterItem m : this.svc.masters("TEST")) {
            if (m.getCode() != null) {
                masterTest.put(m.getCode(), m);
            }
        }
        Map<Long, String> senyawaDariTest = new LinkedHashMap<>();
        for (BlimsSampleTest x : this.svc.testsOf(sampleId)) {
            BlimsMasterItem m = masterTest.get(x.getTestCode());
            String nama = m != null && m.getName() != null ? m.getName() : n(x.getDescription());
            if (nama != null && !nama.trim().isEmpty()) {
                senyawaDariTest.put(x.getId(), nama);
            }
        }

        int nGc = 0;
        for (BlimsGcRun r : injeksi) {
            Map<String, String> peta = r.nilaiSebagaiPeta();
            boolean ubah = false;
            String awalan = "gcv_" + r.getId() + "_";
            for (Map.Entry<String, String> e : semua.entrySet()) {
                if (e.getKey() == null || !e.getKey().startsWith(awalan)) {
                    continue;
                }
                Long testId;
                try {
                    testId = Long.valueOf(e.getKey().substring(awalan.length()));
                }
                catch (NumberFormatException ex) {
                    continue;
                }
                String nama = senyawaDariTest.get(testId);
                if (nama == null) {
                    continue;
                }
                /* Koma diterima sebagai pemisah desimal: itu yang diketik orang
                   di sini, dan menolaknya diam-diam menghasilkan sel kosong. */
                String baruNilai = e.getValue() == null ? "" : e.getValue().trim().replace(',', '.');
                String lamaNilai = peta.get(nama) == null ? "" : peta.get(nama);
                if (!baruNilai.equals(lamaNilai)) {
                    if (baruNilai.isEmpty()) {
                        peta.remove(nama);
                    } else {
                        peta.put(nama, baruNilai);
                    }
                    ubah = true;
                }
            }
            if (ubah) {
                r.setNilaiDariPeta(peta);
                this.svc.simpanGcRun(r);
                nGc++;
            }
        }
        if (nGc > 0) {
            this.svc.appendSampleNote(sampleId, "NILAI INJEKSI GC dibetulkan tangan pada "
                    + nGc + " injeksi oleh " + user
                    + " (berkas asli tetap tersimpan sebagai bukti)");
        }

        if (!injeksi.isEmpty()) {
            java.util.Set<Long> dipakai = gcpakai == null
                    ? new java.util.HashSet<Long>() : new java.util.HashSet<>(gcpakai);
            for (BlimsGcRun r : injeksi) {
                boolean mau = dipakai.contains(r.getId());
                if (r.isDipakai() != mau) {
                    this.svc.setGcRunDipakai(r.getId(), mau);
                }
            }
        }
        int nNilai = 0;
        int nLain = 0;
        for (BlimsSampleTest t : this.svc.testsOf(sampleId)) {
            String id = String.valueOf(t.getId());

            /* Satuan, metode, dan alat disimpan LEBIH DULU: simpanHasil menulis
               satuan lama ke riwayat waktu nilainya berubah, jadi kalau satuannya
               ikut diperbaiki di layar yang sama, riwayatnya harus sudah memakai
               satuan yang benar. */
            String satuan = semua.get("st_" + id);
            if (satuan != null && !java.util.Objects.equals(emptyToNull(satuan), t.getResultUnits())) {
                t.setResultUnits(emptyToNull(satuan));
                nLain++;
            }
            String metode = semua.get("metode_" + id);
            if (metode != null && !java.util.Objects.equals(emptyToNull(metode), t.getMetodeUji())) {
                t.setMetodeUji(emptyToNull(metode));
                nLain++;
            }
            String alat = semua.get("alat_" + id);
            if (alat != null && !java.util.Objects.equals(emptyToNull(alat), t.getInstrument())) {
                t.setInstrument(emptyToNull(alat));
                nLain++;
            }
            this.svc.save(t);

            String nilai = semua.get("v_" + id);
            String remark = semua.get("rm_" + id);
            if (nilai != null || remark != null) {
                String lama = t.getResult();
                this.svc.simpanHasil(t.getId(), nilai, remark, user);
                BlimsSampleTest sesudah = this.svc.sampleTest(t.getId());
                if (sesudah != null && !java.util.Objects.equals(lama, sesudah.getResult())) {
                    nNilai++;
                }
            }
        }

        StringBuilder pesan = new StringBuilder();
        pesan.append(nNilai).append(" nilai tersimpan");
        if (nLain > 0) {
            pesan.append(", ").append(nLain).append(" perubahan satuan/metode/alat");
        }

        if (lanjutkan != null) {
            /* Tombolnya bertuliskan "Save & Send to Validation". Kalau tidak ada
               satu pun centang, yang dimaksud orang jelas: kirim SEMUANYA.
               Sebelum ini permintaan itu dijawab dengan diam -- tidak ada yang
               dikirim, tidak ada yang dikatakan.

               Centang tetap dihormati kalau ada: itu jalannya kalau analis
               memang sengaja mengirim sebagian saja. */
            List<String> dipilih = pilih;
            boolean semuanya = dipilih == null || dipilih.isEmpty();
            if (semuanya) {
                dipilih = new ArrayList<>();
                for (BlimsSampleTest x : this.svc.testsOf(sampleId)) {
                    dipilih.add(String.valueOf(x.getId()));
                }
            }
            /* Dibaca ULANG sesudah penyimpanan di atas: parameter yang baru diisi
               detik ini statusnya sudah "Entered", dan itulah inti perubahannya. */
            List<Long> ids = new ArrayList<>();
            List<String> ditolak = new ArrayList<>();
            List<String> tanpaBukti = new ArrayList<>();
            for (String raw : dipilih) {
                Long testId;
                try {
                    testId = Long.valueOf(raw.trim());
                }
                catch (NumberFormatException e) {
                    continue;
                }
                BlimsSampleTest t = this.svc.sampleTest(testId);
                /* Milik sample INI saja: nama field boleh dikarang siapa pun, dan
                   tanpa penjagaan ini satu permintaan bisa melepas hasil sample lain. */
                if (t == null || t.getSample() == null
                        || !sampleId.equals(t.getSample().getId())) {
                    continue;
                }
                if (t.getResult() == null || t.getResult().trim().isEmpty()) {
                    ditolak.add(t.getTestCode());
                    continue;
                }
                /* 15-10 (permintaan Lab): nilai yang diketik WAJIB punya Evidence Raw
                   Data sebelum dikirim ke Validation. Parameter komposisi GC sudah
                   punya berkas injeksinya sendiri (gcRuns), jadi tidak ditahan. */
                if ((t.getAttachmentName() == null || t.getAttachmentName().trim().isEmpty())
                        && injeksi.isEmpty()) {
                    tanpaBukti.add(t.getDescription() == null ? t.getTestCode() : t.getDescription());
                    continue;
                }
                ids.add(testId);
            }
            int nLanjut = this.svc.lepasKeValidasi(ids, user);
            pesan.append(" \u00b7 ").append(nLanjut).append(" parameter dilanjutkan ke Validation");

            /* SAMPLE-nya pindah ke Validation hanya kalau SELURUH parameternya
               sudah Tested (lihat refreshSampleStatus). Pesan lama berhenti di
               "N parameter dilanjutkan" lalu diam: analis membaca angkanya,
               mencari sample-nya di Validation, dan tidak menemukannya tanpa satu
               kalimat pun yang menjelaskan kenapa.

               Jadi yang menahan disebut NAMANYA, bukan cuma jumlahnya. */
            List<String> menahan = new ArrayList<>();
            BlimsSample sesudah = this.svc.sample(sampleId);
            /* "Tested" = muncul di layar Validation (itu status yang dicari
               query-nya). Validated/Approved/Reported berarti sudah melewatinya. */
            boolean pindah = sesudah != null
                    && ("Tested".equals(sesudah.getStatus())
                        || STATUS_SUDAH_VALIDASI.contains(sesudah.getStatus()));
            if (!pindah) {
                Map<String, BlimsMasterItem> namaTest = new LinkedHashMap<>();
                for (BlimsMasterItem m : this.svc.masters("TEST")) {
                    if (m.getCode() != null) {
                        namaTest.put(m.getCode(), m);
                    }
                }
                for (BlimsSampleTest x : this.svc.testsOf(sampleId)) {
                    String st = x.getStatus();
                    if ("Tested".equals(st) || "Validated".equals(st) || "Approved".equals(st)) {
                        continue;
                    }
                    BlimsMasterItem m = namaTest.get(x.getTestCode());
                    String nm = m != null && m.getName() != null && !m.getName().trim().isEmpty()
                            ? m.getName() : n(x.getTestCode());
                    menahan.add(nm);
                }
            }
            if (!ditolak.isEmpty()) {
                pesan.append(" \u00b7 dilewati karena belum ada nilainya: ")
                        .append(String.join(", ", ditolak));
            }
            if (!tanpaBukti.isEmpty()) {
                pesan.append(" · BELUM dikirim karena belum ada Evidence Raw Data: ")
                        .append(String.join(", ", tanpaBukti));
            }
            if (!pindah) {
                pesan.append(" \u00b7 SAMPLE BELUM MASUK VALIDATION: sample baru pindah "
                        + "kalau SELURUH parameternya sudah terisi dan dilanjutkan. "
                        + "Yang masih menahan (").append(menahan.size()).append("): ")
                        .append(String.join(", ", menahan));
                ra.addFlashAttribute("flashError", pesan.toString() + ".");
                return "redirect:/laboratory/result-entry?selected=" + sampleId;
            }
            ra.addFlashAttribute("flash", pesan.toString() + ".");
            return "redirect:/laboratory/validation?selected=" + sampleId;
        }
        ra.addFlashAttribute("flash", pesan.toString() + ".");
        return "redirect:/laboratory/result-entry?selected=" + sampleId;
    }

    /**
     * Mengembalikan sample dari Result Entry ke Preparation.
     *
     * <p>Client: <i>"misal di result entry saya mau kembaliin samplenya ke
     * preparation karena salah instrument"</i>. Metode uji dan alat memang
     * ditetapkan di Preparation, dan sebelum ini satu-satunya jalan memperbaikinya
     * adalah lewat Validation - yaitu sesudah hasilnya terlanjur diisi dan
     * dikirim ke supervisor.
     *
     * <p>Nilai yang sudah diisi TIDAK dihapus. Yang salah alatnya, bukan angkanya;
     * kalau pengukurannya memang harus diulang, itu keputusan analis sesudah
     * alatnya betul, bukan efek samping menekan tombol ini.
     */
    @PostMapping(value={"/laboratory/result-entry/kembali-preparation/{sampleId}"})
    public String kembaliKePreparation(@PathVariable Long sampleId,
                                       @RequestParam(required=false) String reason,
                                       Principal principal, RedirectAttributes ra) {
        /* Lihat catatan di kembaliKeReception: penjaga ini TERLEWAT waktu batas
           antar analis dipasang, dan client menemukannya -- "analyst di result
           entry bisa kembalikan sample ke preparation, padahal bukan samplenya". */
        String tolakMundur = this.tolakUbahSample(sampleId, principal);
        if (tolakMundur != null) {
            ra.addFlashAttribute("flashError", tolakMundur);
            return "redirect:/laboratory/result-entry?selected=" + sampleId;
        }
        String user = principal != null ? principal.getName() : "admin";
        String gagal = this.svc.kembaliKeTahap(sampleId, "Prepared", "Received", reason, user,
                "dikembalikan ke Preparation");
        if (gagal != null) {
            ra.addFlashAttribute("flashError", gagal);
            return "redirect:/laboratory/result-entry?selected=" + sampleId;
        }
        ra.addFlashAttribute("flash", "Sample dikembalikan ke Preparation. "
                + "Nilai yang sudah diisi tetap tersimpan.");
        return "redirect:/laboratory/preparation?selected=" + sampleId;
    }

    @PostMapping(value={"/laboratory/result-entry/test-attachment/{testId}"})
    public String uploadTestAttachment(@PathVariable Long testId, @RequestParam(required=false) MultipartFile file, @RequestParam(required=false) Long selected, @RequestParam(required=false) String tab, Principal principal, RedirectAttributes ra) {
        BlimsSampleTest t = this.svc.sampleTest(testId);
        String tolakUnggah = t == null ? null : this.tolakUbah(t.getSample(), principal);
        if (tolakUnggah != null) {
            ra.addFlashAttribute("flashError", tolakUnggah);
            return "redirect:/laboratory/result-entry" + (selected != null ? "?selected=" + selected : "");
        }
        if (t != null && file != null && !file.isEmpty()) {
            try {
                Path dir = Paths.get("uploads", "blims-rawdata").toAbsolutePath();
                Files.createDirectories(dir);
                String orig = file.getOriginalFilename() == null ? "rawdata" : file.getOriginalFilename();
                orig = orig.replaceAll(".*[/\\\\]", "");
                String stored = System.currentTimeMillis() + "_t" + testId + "_" + orig.replaceAll("[^A-Za-z0-9._-]", "_");
                Path dest = dir.resolve(stored);
                file.transferTo(dest);
                /* Lampiran yang sudah ada SEBELUM fitur versi ini dipasang
                   dinaikkan dulu jadi v1. Tanpa langkah ini ia jadi satu-satunya
                   berkas yang tetap hilang jejaknya - persis cacat yang sedang
                   diperbaiki, cuma sekali saja. */
                this.svc.pastikanVersiAwal(BlimsService.ATT_TEST, testId,
                        t.getAttachmentName(), t.getAttachmentPath());
                t.setAttachmentName(orig);
                t.setAttachmentPath(dest.toString());
                this.svc.save(t);
                this.svc.catatVersiLampiran(BlimsService.ATT_TEST, testId, orig, dest.toString(),
                        principal != null ? principal.getName() : null,
                        Long.valueOf(file.getSize()));
                int jml = this.svc.jumlahVersiLampiran(BlimsService.ATT_TEST, testId);
                ra.addFlashAttribute("flash", "Bukti dilampirkan: " + orig
                        + (jml > 1 ? " (versi " + jml + " \u2014 versi sebelumnya tetap tersimpan)" : ""));
            }
            catch (Exception e) {
                ra.addFlashAttribute("flashError", "Upload failed: " + e.getMessage());
            }
        }
        if ("by-test".equals(tab)) {
            return "redirect:/laboratory/result-entry?tab=by-test";
        }
        if ("multi".equals(tab)) {
            return "redirect:/laboratory/result-entry?tab=multi";
        }
        return "redirect:/laboratory/result-entry" + (String)(selected != null ? "?selected=" + selected : "");
    }

    /**
     * Riwayat lengkap bukti yang pernah dilampirkan pada satu parameter.
     *
     * <p>Halaman tersendiri, bukan modal: isinya tautan unduh yang harus tetap
     * bisa dibuka di tab baru, dan daftar begini tidak muat di dalam sel tabel
     * selebar 74px.
     */
    @GetMapping(value={"/laboratory/result-entry/bukti/{testId}"})
    public String riwayatBukti(@PathVariable Long testId, Model model) {
        BlimsSampleTest t = this.svc.sampleTest(testId);
        model.addAttribute("active", "result-entry");
        model.addAttribute("test", t);
        model.addAttribute("sample", t != null ? t.getSample() : null);
        /* Selalu di-put, walau kosong: atribut yang kadang ada kadang tidak
           adalah cara termudah membuat halaman Thymeleaf gagal senyap. */
        model.addAttribute("versi", t == null
                ? Collections.emptyList()
                : this.svc.versiLampiran(BlimsService.ATT_TEST, testId));
        return "blims/bukti-riwayat";
    }

    /** Mengunduh SATU versi lampiran menurut baris riwayatnya. */
    @GetMapping(value={"/laboratory/result-entry/bukti-versi/{versiId}"})
    public ResponseEntity<byte[]> unduhVersiBukti(@PathVariable Long versiId) throws IOException {
        BlimsMasterItem v = this.svc.master(versiId);
        if (v == null || !BlimsService.ATT_TEST.equals(v.getModule()) || v.getDescription() == null) {
            return ResponseEntity.notFound().build();
        }
        Path p = Paths.get(v.getDescription());
        if (!Files.exists(p)) {
            return ResponseEntity.notFound().build();
        }
        String name = v.getName() != null ? v.getName() : p.getFileName().toString();
        return ((ResponseEntity.BodyBuilder)ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"" + name + "\""))
                .contentType(MediaType.APPLICATION_OCTET_STREAM).body(Files.readAllBytes(p));
    }

    @GetMapping(value={"/laboratory/test-attachment/{testId}"})
    public ResponseEntity<byte[]> downloadTestAttachment(@PathVariable Long testId, @RequestParam(required=false) String inline) throws IOException {
        BlimsSampleTest t = this.svc.sampleTest(testId);
        if (t == null || t.getAttachmentPath() == null) {
            return ResponseEntity.notFound().build();
        }
        Path p = Paths.get(t.getAttachmentPath());
        if (!Files.exists(p)) {
            return ResponseEntity.notFound().build();
        }
        String name = t.getAttachmentName() != null ? t.getAttachmentName() : p.getFileName().toString();
        if ("1".equals(inline)) {   // 15-10: pratinjau Evidence Raw Data di pop up Validation
            return ResponseEntity.ok().header("Content-Disposition", "inline; filename=\"" + name.replace("\"", "") + "\"")
                    .contentType(org.springframework.http.MediaTypeFactory.getMediaType(name).orElse(MediaType.APPLICATION_OCTET_STREAM))
                    .body(Files.readAllBytes(p));
        }
        return ((ResponseEntity.BodyBuilder)ResponseEntity.ok().header("Content-Disposition", "attachment; filename=\"" + name + "\"")).contentType(MediaType.APPLICATION_OCTET_STREAM).body(Files.readAllBytes(p));
    }

    /**
     * Analis mencentang parameter mana yang dilanjutkan ke Validation.
     *
     * <p>Permintaan client: setelah data diisi (otomatis dari berkas alat maupun
     * manual), tidak semua parameter otomatis lanjut â€” analis memilih dulu mana
     * yang sudah mantap. Yang tidak dicentang tetap tersimpan lengkap dengan
     * nilainya, cuma belum masuk antrean Validation, dan bisa dicentang nanti.
     */
    /**
     * Membaca berkas hasil dari alat lalu MENAMPILKANNYA sebagai pratinjau.
     *
     * <p>Sengaja tidak langsung menyimpan. Susunan berkas tiap software instrumen
     * berbeda dan pencocokan nama parameter tidak pernah 100% pasti, jadi analis
     * harus melihat dulu apa yang terbaca dan mencentang mana yang dipakai.
     * Hasil lab tidak boleh berubah tanpa ada orang yang menyetujuinya.
     *
     * <p>Boleh lebih dari satu berkas sekaligus: satu berkas berisi lima
     * parameter, lalu berkas kedua berisi satu parameter hasil uji ulang, akan
     * terbaca bersama dan yang terbaru tinggal dicentang untuk menimpa.
     */
    @PostMapping(value={"/laboratory/result-entry/import/{sampleId}"})
    public String imporHasil(@PathVariable Long sampleId,
                             @RequestParam(required=false) MultipartFile[] files,
                             Principal principal,
                             RedirectAttributes ra) {
        String tolakImpor = this.tolakUbahSample(sampleId, principal);
        if (tolakImpor != null) {
            ra.addFlashAttribute("flashError", tolakImpor);
            return "redirect:/laboratory/result-entry?selected=" + sampleId;
        }
        List<String> catatan = new ArrayList<>();

        /* Berkas GC dipisahkan lebih dulu. Susunannya TETAP dan memuat hal yang
           tidak bisa diwakili pasangan parameter/nilai biasa: beberapa injeksi
           yang harus dirata-ratakan, baris TOTAL yang kolom Compound-nya kosong,
           dan penanda Manual Mod. Berkas yang bukan GC diteruskan ke parser umum,
           jadi satu unggahan campuran tetap terbaca dua-duanya. */
        List<MultipartFile> bukanGc = new ArrayList<>();
        List<BlimsGcReader.Run> gcRuns = this.gcReader.baca(files, catatan, bukanGc);

        /* Berkas GC-nya DISIMPAN, bukan cuma hasil uraiannya. Bukti hasil uji
           harus bisa dibaca ulang apa adanya berbulan-bulan kemudian, termasuk
           baris yang parser hari ini belum mengerti. Disalin lewat
           Files.copy(getInputStream()), BUKAN transferTo(): transferTo boleh
           MEMINDAHKAN berkas sementaranya, dan sesudah itu berkas yang sama
           tidak bisa dibaca lagi di permintaan ini. */
        Map<String, String> berkasGcTersimpan = new java.util.LinkedHashMap<>();
        if (!gcRuns.isEmpty() && files != null) {
            java.util.Set<String> namaGc = new HashSet<>();
            for (BlimsGcReader.Run r : gcRuns) {
                if (r.getBerkas() != null) {
                    namaGc.add(r.getBerkas());
                }
            }
            for (MultipartFile f : files) {
                if (f == null || f.isEmpty()) {
                    continue;
                }
                String asli = f.getOriginalFilename() == null ? "gc.csv" : f.getOriginalFilename();
                if (!namaGc.contains(asli)) {
                    continue;
                }
                try {
                    Path dir = Paths.get("uploads", "blims-gc").toAbsolutePath();
                    Files.createDirectories(dir);
                    String bersih = asli.replaceAll(".*[/\\\\]", "").replaceAll("[^A-Za-z0-9._-]", "_");
                    Path dest = dir.resolve(System.currentTimeMillis() + "_s" + sampleId + "_" + bersih);
                    Files.copy(f.getInputStream(), dest);
                    berkasGcTersimpan.put(asli, dest.toString());
                }
                catch (Exception e) {
                    catatan.add(asli + ": berkas mentahnya gagal disimpan (" + e.getClass().getSimpleName()
                            + "), nilainya tetap terbaca tapi buktinya tidak bisa dilihat lagi.");
                }
            }
        }
        /* TIDAK ada layar pratinjau lagi. Injeksinya disimpan sebagai Running
           dan nilainya langsung mendarat di tabel hasil. Sebelumnya unggahan
           cuma menghasilkan pratinjau sesaat yang harus di-Terapkan, dan itu
           melahirkan tiga kebingungan sekaligus: dua lapis kotak centang untuk
           dua maksud berbeda, unggahan kedua yang MENIMPA yang pertama alih-alih
           jadi Running 2, dan tabel hasil di bawah yang terbaca seperti
           pekerjaan kedua yang terpisah. */
        String pesanGc = gcRuns.isEmpty() ? null
                : this.simpanInjeksiGc(sampleId, gcRuns, principal, berkasGcTersimpan);

        /* Yang dibaca parser umum adalah SISANYA, bukan seluruh unggahan: kalau
           berkas GC ikut dibaca dua kali, senyawanya muncul lagi sebagai baris
           parameter/nilai biasa tanpa rata-rata, dan analis melihat dua tawaran
           berbeda untuk angka yang sama. */
        List<Map<String, String>> terbaca = this.importer.baca(
                bukanGc.toArray(new MultipartFile[0]), catatan);

        List<BlimsSampleTest> parameter = this.svc.testsOf(sampleId);
        List<Map<String, String>> pratinjau = new ArrayList<>();
        int cocok = 0;
        for (Map<String, String> r : terbaca) {
            String kode = r.get("kode");
            BlimsSampleTest t = null;
            for (BlimsSampleTest x : parameter) {
                if (x.getTestCode() != null && x.getTestCode().equalsIgnoreCase(kode)) {
                    t = x;
                    break;
                }
            }
            if (t == null) {
                for (BlimsSampleTest x : parameter) {
                    if (x.getDescription() != null && x.getDescription().equalsIgnoreCase(kode)) {
                        t = x;
                        break;
                    }
                }
            }
            /* Semua key SELALU di-put, termasuk yang kosong: Map yang key-nya
               kadang ada kadang tidak membuat SpEL jatuh ke reflective access
               dan melempar EL1008E di tengah render. */
            Map<String, String> b = new java.util.LinkedHashMap<>();
            b.put("berkas", r.get("berkas"));
            b.put("baris", r.get("baris") == null ? "" : r.get("baris"));
            b.put("kode", kode);
            b.put("nilai", r.get("nilai"));
            b.put("satuan", r.get("satuan"));
            b.put("testId", t == null ? "" : String.valueOf(t.getId()));
            b.put("testCode", t == null ? "" : t.getTestCode());
            b.put("deskripsi", t == null ? "" : (t.getDescription() == null ? "" : t.getDescription()));
            b.put("nilaiLama", t == null || t.getResult() == null ? "" : t.getResult());
            b.put("cocok", t == null ? "tidak" : "ya");
            b.put("duplikat", "tidak");     // diisi ulang di bawah, setelah semua baris terkumpul
            pratinjau.add(b);
            if (t != null) {
                cocok++;
            }
        }

        /* Nama parameter yang muncul lebih dari sekali (R-54).
           Satu berkas boleh memuat nama yang sama berkali-kali -- pH dari atas,
           tengah, dan bawah tangki, atau pengukuran ulang karena yang pertama
           ngawur. Kalau semuanya dicentang otomatis, yang tersimpan adalah baris
           TERAKHIR yang kebetulan diproses, dan analis tidak pernah tahu ada
           pilihan. Jadi baris rangkap sengaja DIBIARKAN KOSONG centangnya:
           harus dipilih sendiri, satu per satu. */
        Map<String, Integer> jumlahPerParameter = new java.util.HashMap<>();
        for (Map<String, String> b : pratinjau) {
            String kunci = b.get("testId");
            if (kunci == null || kunci.isEmpty()) {
                continue;
            }
            Integer ada = jumlahPerParameter.get(kunci);
            jumlahPerParameter.put(kunci, ada == null ? 1 : ada + 1);
        }
        int rangkap = 0;
        for (Map<String, String> b : pratinjau) {
            Integer n = jumlahPerParameter.get(b.get("testId"));
            if (n != null && n > 1) {
                b.put("duplikat", "ya");
                rangkap++;
            }
        }

        if (pratinjau.isEmpty() && pesanGc == null && catatan.isEmpty()) {
            catatan.add("Tidak ada berkas yang diunggah.");
        }
        if (rangkap > 0) {
            catatan.add(rangkap + " baris memakai nama parameter yang sama dengan baris lain. "
                    + "Centangnya sengaja dikosongkan - pilih sendiri baris mana yang dipakai "
                    + "(lihat kolom Baris untuk membedakannya).");
        }
        if (!pratinjau.isEmpty()) {
            ra.addFlashAttribute("imporBaris", pratinjau);
        }
        ra.addFlashAttribute("imporCatatan", catatan);

        /* Satu unggahan boleh memuat berkas GC dan berkas biasa sekaligus, dan
           kedua pratinjaunya memang tampil berdampingan. Pesannya digabung, bukan
           salah satu menang: kalau hanya satu yang dilaporkan, berkas yang lain
           seolah-olah tidak pernah terbaca. */
        String pesanUmum = pratinjau.isEmpty()
                ? (pesanGc == null ? "Tidak ada baris hasil yang terbaca dari berkas." : null)
                : (terbaca.size() + " baris terbaca, " + cocok + " cocok dengan parameter sample ini. "
                   + (rangkap > 0 ? rangkap + " di antaranya rangkap dan belum dicentang. " : "")
                   + "Centang yang mau dipakai lalu tekan Terapkan.");
        StringBuilder pesan = new StringBuilder();
        if (pesanGc != null) {
            pesan.append(pesanGc);
        }
        if (pesanUmum != null) {
            if (pesan.length() > 0) {
                pesan.append("  •  ");
            }
            pesan.append(pesanUmum);
        }
        ra.addFlashAttribute("flash", pesan.toString());
        return "redirect:/laboratory/result-entry?selected=" + sampleId;
    }

    /** Menuliskan baris pratinjau yang dicentang ke parameter yang bersangkutan. */
    @PostMapping(value={"/laboratory/result-entry/import-apply/{sampleId}"})
    public String terapkanImpor(@PathVariable Long sampleId,
                                @RequestParam(required=false) List<Integer> pilih,
                                @RequestParam Map<String, String> semua,
                                Principal principal, RedirectAttributes ra) {
        String tolakTerap = this.tolakUbahSample(sampleId, principal);
        if (tolakTerap != null) {
            ra.addFlashAttribute("flashError", tolakTerap);
            return "redirect:/laboratory/result-entry?selected=" + sampleId;
        }
        if (pilih == null || pilih.isEmpty()) {
            ra.addFlashAttribute("flashError", "Centang dulu baris yang mau diterapkan.");
            return "redirect:/laboratory/result-entry?selected=" + sampleId;
        }
        String user = principal != null ? principal.getName() : "admin";
        int n = 0;
        for (Integer i : pilih) {
            String testId = semua.get("rTest" + i);
            String nilai = semua.get("rNilai" + i);
            if (testId == null || testId.trim().isEmpty() || nilai == null || nilai.trim().isEmpty()) {
                continue;
            }
            Long id;
            try {
                id = Long.valueOf(testId.trim());
            }
            catch (NumberFormatException e) {
                continue;
            }
            this.svc.setSatuanBilaKosong(id, semua.get("rSatuan" + i));
            this.svc.simpanHasil(id, nilai, null, user);
            n++;
        }
        ra.addFlashAttribute(n > 0 ? "flash" : "flashError", n > 0
                ? n + " hasil diterapkan dari berkas. Centang kolom Lanjut untuk mengirimnya ke Validation."
                : "Tidak ada baris yang bisa diterapkan.");
        return "redirect:/laboratory/result-entry?selected=" + sampleId;
    }

    /* ==================================================================
       IMPOR HASIL GC  (Gelombang E, 21 Agu 2026)

       Bentuknya sengaja BEDA dari impor umum di atas, mengikuti cara kerja
       lab yang diceritakan di rapat 20 Agu: satu berkas GC = satu INJEKSI,
       dan satu hasil uji lahir dari beberapa injeksi yang dirata-ratakan.
       Jadi yang ditampilkan bukan daftar parameter/nilai, melainkan tabel
       Running 1..N dengan senyawa sebagai KOLOM, plus satu baris rata-rata
       yang dihitung dari injeksi yang dicentang saja.

       Yang diambil hanya Norm. Amount (%) dan HHV -- dikonfirmasi client
       21 Agu 2026. Kolom Amount, Peak Area, dan RF sengaja tidak dipakai.
       ================================================================== */

    /** Parameter sample yang namanya (lalu kodenya) sama dengan {@code nama}. */
    /**
     * Menyimpan injeksi GC yang baru diunggah, lalu menghitung ulang hasilnya.
     *
     * <p>Tiap berkas jadi satu Running. Mengunggah lagi MENAMBAH Running
     * berikutnya, tidak menimpa - itu yang diharapkan analis, karena satu hasil
     * gas memang lahir dari beberapa injeksi.
     */
    private String simpanInjeksiGc(Long sampleId, List<BlimsGcReader.Run> runs, Principal principal,
                                   Map<String, String> berkasTersimpan) {
        String user = principal != null ? principal.getName() : "admin";
        int urutan = this.svc.gcRunBerikutnya(sampleId);
        List<String> nomor = new ArrayList<>();
        for (BlimsGcReader.Run r : runs) {
            BlimsGcRun g = new BlimsGcRun();
            g.setSampleId(sampleId);
            g.setUrutan(Integer.valueOf(urutan));
            g.setDipakai(true);
            g.setBerkas(r.getBerkas());
            g.setNamaSample(r.getNamaSample());
            g.setMetode(r.getMetode());
            g.setInstrumen(r.getInstrumen());
            g.setTanggalInjeksi(r.getTanggalInjeksi());
            g.setKalibrasiTerakhir(r.getKalibrasiTerakhir());
            g.setManualMod(r.isManualMod());
            g.setEvaluasi(r.getEvaluasi());
            g.setEvaluasiCatatan(r.getEvaluasiCatatan());
            g.setTotalNorm(r.getTotalNorm());
            g.setTotalHhv(r.getTotalHhv());
            g.setHhvHitungUlang(r.getHhvHitungUlang());
            g.setNilaiDariPeta(r.getNorm());
            g.setDiunggahOleh(user);
            g.setDiunggahPada(LocalDateTime.now());
            this.svc.simpanGcRun(g);
            /* Berkas mentahnya ditautkan ke Running ini. Satu berkas boleh
               memuat beberapa injeksi, jadi beberapa Running bisa menunjuk
               berkas yang sama -- itu memang keadaannya, bukan penggandaan. */
            String path = berkasTersimpan == null ? null : berkasTersimpan.get(r.getBerkas());
            if (path != null && g.getId() != null) {
                long ukuran = 0L;
                try {
                    ukuran = Files.size(Paths.get(path));
                }
                catch (Exception ignored) {
                    // ukuran cuma untuk ditampilkan; gagal membacanya bukan alasan gagal
                }
                this.svc.catatVersiLampiran(BlimsService.ATT_GC, g.getId(), r.getBerkas(), path,
                        user, Long.valueOf(ukuran));
            }
            nomor.add("Running " + urutan);
            urutan++;
        }
        String hasil = this.hitungUlangGc(sampleId, user);
        return String.join(", ", nomor) + " ditambahkan. " + hasil;
    }

    /**
     * Menghitung ulang seluruh hasil uji gas dari injeksi yang DIPAKAI.
     *
     * <p>Dipanggil setiap kali daftar injeksi berubah: sesudah unggahan baru,
     * sesudah satu injeksi dikeluarkan, dan sesudah satu injeksi dihapus.
     * Nilainya selalu turunan dari injeksi yang ada - tidak pernah ada angka
     * yang "sudah terlanjur diterapkan" lalu tidak cocok lagi dengan sumbernya.
     *
     * <p>Kalau tidak ada satu pun injeksi yang dipakai, hasilnya TIDAK dikosongkan.
     * Mengosongkan hasil yang sudah divalidasi karena orang iseng melepas centang
     * jauh lebih merugikan daripada meninggalkan angka terakhir apa adanya; yang
     * dilakukan cuma memberitahu.
     */
    private String hitungUlangGc(Long sampleId, String user) {
        List<BlimsGcRun> dipakai = this.svc.gcRunsDipakai(sampleId);
        if (dipakai.isEmpty()) {
            return "Tidak ada injeksi yang dipakai, jadi hasilnya dibiarkan seperti terakhir kali.";
        }
        List<BlimsSampleTest> parameter = this.svc.testsOf(sampleId);
        List<BlimsMasterItem> testMasters = this.svc.masters("TEST");

        /* Senyawa dikumpulkan menurut URUTAN KEMUNCULAN di injeksi pertama,
           supaya pesan dan jejaknya terbaca sama dengan berkas aslinya. */
        java.util.Map<String, List<Double>> per = new java.util.LinkedHashMap<>();
        for (BlimsGcRun g : dipakai) {
            for (java.util.Map.Entry<String, String> e : g.nilaiSebagaiPeta().entrySet()) {
                Double d = angka(e.getValue());
                if (d == null) {
                    continue;
                }
                List<Double> daftar = per.get(e.getKey());
                if (daftar == null) {
                    daftar = new ArrayList<>();
                    per.put(e.getKey(), daftar);
                }
                daftar.add(d);
            }
        }

        int terisi = 0;
        List<String> tanpaParameter = new ArrayList<>();
        for (java.util.Map.Entry<String, List<Double>> e : per.entrySet()) {
            BlimsSampleTest t = cariParameter(parameter, testMasters, e.getKey());
            if (t == null) {
                tanpaParameter.add(e.getKey());
                continue;
            }
            this.svc.setSatuanBilaKosong(t.getId(), "%");
            this.svc.simpanHasil(t.getId(), rerata(e.getValue()), null, user);
            terisi++;
        }

        /* HHV total: satu angka per injeksi. Yang dipakai hasil hitung ulang alat
           kalau ada (baris Evaluation), baru jatuh ke baris TOTAL. */
        BlimsSampleTest tHhv = cariParameter(parameter, testMasters, "HHV");
        if (tHhv != null) {
            List<Double> hhv = new ArrayList<>();
            for (BlimsGcRun g : dipakai) {
                Double d = angka(g.getHhvHitungUlang());
                if (d == null) {
                    d = angka(g.getTotalHhv());
                }
                if (d != null) {
                    hhv.add(d);
                }
            }
            if (!hhv.isEmpty()) {
                this.svc.simpanHasil(tHhv.getId(), rerata(hhv), null, user);
                terisi++;
            }
        }

        StringBuilder jejak = new StringBuilder("HASIL GC dihitung dari ")
                .append(dipakai.size()).append(" injeksi (");
        List<String> nama = new ArrayList<>();
        boolean adaManual = false;
        for (BlimsGcRun g : dipakai) {
            nama.add("Running " + g.getUrutan());
            adaManual = adaManual || g.isManualMod();
        }
        jejak.append(String.join(", ", nama)).append("), ").append(terisi).append(" parameter terisi");
        if (adaManual) {
            jejak.append(" | ADA injeksi bertanda Manual Mod.");
        }
        jejak.append(" | oleh ").append(user);
        this.svc.appendSampleNote(sampleId, jejak.toString());

        StringBuilder pesan = new StringBuilder();
        pesan.append(terisi).append(" parameter terisi dari rata-rata ")
             .append(dipakai.size()).append(" injeksi");
        if (!tanpaParameter.isEmpty()) {
            pesan.append(". ").append(tanpaParameter.size())
                 .append(" senyawa tidak punya parameter di sample ini dan dilewati: ")
                 .append(String.join(", ", tanpaParameter));
        }
        if (adaManual) {
            pesan.append(". PERHATIAN: ada injeksi bertanda Manual Mod.");
        }
        return pesan.toString();
    }

    /** Mengeluarkan atau memasukkan satu injeksi, lalu menghitung ulang. */
    /**
     * Menampilkan berkas CSV mentah sebuah injeksi GC, apa adanya, lengkap
     * dengan kolom-kolomnya seperti di berkasnya (R-51).
     *
     * <p>Diurai ulang dari BERKASNYA setiap kali dibuka, bukan dari hasil
     * uraian yang tersimpan: yang harus bisa dipertanggungjawabkan sebagai
     * bukti adalah isi berkasnya, bukan tafsiran parser terhadapnya.
     */
    @GetMapping(value={"/laboratory/result-entry/gc-run/{runId}/berkas"})
    public String berkasGc(@PathVariable Long runId, Model model) {
        model.addAttribute("active", "result-entry");
        BlimsGcRun g = this.svc.gcRun(runId);
        model.addAttribute("run", g);
        model.addAttribute("sample", g != null ? this.svc.sample(g.getSampleId()) : null);
        /* Semua atribut SELALU di-put walau kosong. */
        model.addAttribute("baris", Collections.emptyList());
        model.addAttribute("barisKepala", Integer.valueOf(-1));
        model.addAttribute("lebarKolom", Integer.valueOf(0));
        model.addAttribute("adaBerkas", Boolean.FALSE);
        model.addAttribute("namaBerkas", g != null ? g.getBerkas() : null);
        model.addAttribute("sebab", null);

        List<BlimsMasterItem> lampiran = g == null
                ? Collections.<BlimsMasterItem>emptyList()
                : this.svc.versiLampiran(BlimsService.ATT_GC, runId);
        if (lampiran.isEmpty()) {
            model.addAttribute("sebab", "Berkas mentahnya tidak tersimpan. Injeksi ini diunggah"
                    + " sebelum penyimpanan berkas mentah dipasang; nilainya tetap sah,"
                    + " tapi berkas aslinya tidak ada lagi di sistem.");
            return "blims/gc-berkas";
        }
        BlimsMasterItem v = lampiran.get(0);
        model.addAttribute("namaBerkas", v.getName());
        model.addAttribute("ukuran", v.getC4());
        Path p = Paths.get(v.getDescription() == null ? "" : v.getDescription());
        if (!Files.exists(p)) {
            model.addAttribute("sebab", "Berkasnya tercatat tapi tidak ada lagi di penyimpanan.");
            return "blims/gc-berkas";
        }
        try {
            List<List<String>> tabel = this.gcReader.muatDariBerkas(p);
            int lebar = 0;
            for (List<String> b : tabel) {
                lebar = Math.max(lebar, b.size());
            }
            model.addAttribute("baris", tabel);
            model.addAttribute("barisKepala", Integer.valueOf(this.gcReader.nomorBarisKepala(tabel)));
            model.addAttribute("lebarKolom", Integer.valueOf(lebar));
            model.addAttribute("adaBerkas", Boolean.TRUE);
        }
        catch (Exception e) {
            model.addAttribute("sebab", "Berkasnya ada tapi gagal dibaca: " + e.getClass().getSimpleName());
        }
        return "blims/gc-berkas";
    }

    /** Mengunduh berkas CSV mentah sebuah injeksi GC apa adanya. */
    @GetMapping(value={"/laboratory/result-entry/gc-run/{runId}/berkas/unduh"})
    public ResponseEntity<byte[]> unduhBerkasGc(@PathVariable Long runId) throws IOException {
        List<BlimsMasterItem> lampiran = this.svc.versiLampiran(BlimsService.ATT_GC, runId);
        if (lampiran.isEmpty() || lampiran.get(0).getDescription() == null) {
            return ResponseEntity.notFound().build();
        }
        Path p = Paths.get(lampiran.get(0).getDescription());
        if (!Files.exists(p)) {
            return ResponseEntity.notFound().build();
        }
        String nama = lampiran.get(0).getName() != null
                ? lampiran.get(0).getName() : p.getFileName().toString();
        return ((ResponseEntity.BodyBuilder)ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"" + nama + "\""))
                .contentType(MediaType.APPLICATION_OCTET_STREAM).body(Files.readAllBytes(p));
    }

    @PostMapping(value={"/laboratory/result-entry/gc-run/{runId}/pakai"})
    public String gcRunPakai(@PathVariable Long runId, @RequestParam boolean dipakai,
                             Principal principal, RedirectAttributes ra) {
        String tolakGc = this.svc.gcRun(runId) == null ? "Injeksi tidak ditemukan."
                : this.tolakUbahSample(this.svc.gcRun(runId).getSampleId(), principal);
        if (tolakGc != null) {
            ra.addFlashAttribute("flashError", tolakGc);
            return "redirect:/laboratory/result-entry";
        }
        BlimsGcRun g = this.svc.gcRun(runId);
        if (g == null) {
            ra.addFlashAttribute("flashError", "Injeksi itu sudah tidak ada.");
            return "redirect:/laboratory/result-entry";
        }
        this.svc.setGcRunDipakai(runId, dipakai);
        String pesan = this.hitungUlangGc(g.getSampleId(),
                principal != null ? principal.getName() : "admin");
        ra.addFlashAttribute("flash", "Running " + g.getUrutan()
                + (dipakai ? " dipakai lagi. " : " dikeluarkan. ") + pesan);
        return "redirect:/laboratory/result-entry?selected=" + g.getSampleId();
    }

    /** Menghapus satu injeksi (salah unggah), lalu menghitung ulang. */
    @PostMapping(value={"/laboratory/result-entry/gc-run/{runId}/hapus"})
    public String gcRunHapus(@PathVariable Long runId, Principal principal, RedirectAttributes ra) {
        String tolakGc = this.svc.gcRun(runId) == null ? "Injeksi tidak ditemukan."
                : this.tolakUbahSample(this.svc.gcRun(runId).getSampleId(), principal);
        if (tolakGc != null) {
            ra.addFlashAttribute("flashError", tolakGc);
            return "redirect:/laboratory/result-entry";
        }
        BlimsGcRun g = this.svc.gcRun(runId);
        if (g == null) {
            ra.addFlashAttribute("flashError", "Injeksi itu sudah tidak ada.");
            return "redirect:/laboratory/result-entry";
        }
        Long sampleId = g.getSampleId();
        Integer urutan = g.getUrutan();
        this.svc.hapusGcRun(runId);
        String pesan = this.hitungUlangGc(sampleId,
                principal != null ? principal.getName() : "admin");
        ra.addFlashAttribute("flash", "Running " + urutan + " dihapus. " + pesan);
        return "redirect:/laboratory/result-entry?selected=" + sampleId;
    }

    /**
     * Grid satu putaran: sample jadi BARIS, parameter jadi KOLOM.
     *
     * <p>Bentuk yang dipakai orang lab untuk mengisi hasil satu putaran rutin
     * sekaligus - lembar yang dikirim client persis begini: titik sample
     * menurun di kiri, parameter menyamping di atas, satu kotak nilai di tiap
     * persilangan.
     *
     * <p>Yang lama satu baris per pasangan sample+parameter, jadi satu putaran
     * berisi 12 titik &times; 7 parameter jadi 84 baris berurutan: daftar, bukan
     * lembar kerja.
     *
     * <p>Kolomnya adalah GABUNGAN parameter dari seluruh sample di daftar, urut
     * kemunculan. Sample yang tidak punya parameter tertentu mendapat sel kosong
     * yang tidak bisa diisi - bukan kotak kosong yang bisa diketik lalu
     * hilang tanpa pemberitahuan waktu disimpan.
     */
    private void tambahGridPutaran(Model model, List<BlimsSample> samples) {
        List<Map<String, Object>> kolom = new ArrayList<>();
        List<Map<String, Object>> baris = new ArrayList<>();
        java.util.LinkedHashMap<String, Integer> indeks = new LinkedHashMap<>();
        List<BlimsMasterItem> testMasters = this.svc.masters("TEST");

        /* Dua lintasan: yang pertama menetapkan susunan kolom dari seluruh
           sample, yang kedua mengisi selnya. Sekali lintasan tidak cukup --
           sample pertama belum tentu punya semua parameter. */
        for (BlimsSample s : samples) {
            for (BlimsSampleTest x : this.svc.testsOf(s.getId())) {
                String kode = n(x.getTestCode());
                if (kode.isEmpty() || indeks.containsKey(kode)) {
                    continue;
                }
                BlimsMasterItem m = this.specTitik.efektif(testMasters.stream()
                        .filter(y -> Objects.equals(y.getCode(), x.getTestCode())).findFirst().orElse(null), x);
                Map<String, Object> k = new LinkedHashMap<>();
                k.put("kode", kode);
                k.put("judul", ringkasKodeSenyawa(kode));
                k.put("nama", m != null && m.getName() != null ? m.getName() : n(x.getDescription()));
                k.put("satuan", m != null && m.getC4() != null ? m.getC4() : n(x.getResultUnits()));
                k.put("min", m == null ? null : m.getNum1());
                k.put("max", m == null ? null : m.getNum2());
                indeks.put(kode, Integer.valueOf(kolom.size()));
                kolom.add(k);
            }
        }

        for (BlimsSample s : samples) {
            List<Map<String, Object>> sel = new ArrayList<>();
            for (int i = 0; i < kolom.size(); i++) {
                Map<String, Object> kosong = new LinkedHashMap<>();
                kosong.put("ada", Boolean.FALSE);
                kosong.put("testId", null);
                kosong.put("nilai", "");
                kosong.put("off", Boolean.FALSE);
                kosong.put("kunci", Boolean.FALSE);
                sel.add(kosong);
            }
            for (BlimsSampleTest x : this.svc.testsOf(s.getId())) {
                Integer i = indeks.get(n(x.getTestCode()));
                if (i == null) {
                    continue;
                }
                Map<String, Object> k = kolom.get(i.intValue());
                Double min = (Double) k.get("min");
                Double max = (Double) k.get("max");
                Double v = parseNum(x.getResult());
                Map<String, Object> c = new LinkedHashMap<>();
                c.put("ada", Boolean.TRUE);
                c.put("testId", x.getId());
                c.put("nilai", n(x.getResult()));
                c.put("off", Boolean.valueOf(v != null
                        && ((min != null && v < min) || (max != null && v > max))));
                /* Parameter yang sudah dilanjutkan ke Validation tidak boleh
                   diubah dari sini: ia sudah jadi pekerjaan supervisor. */
                c.put("kunci", Boolean.valueOf(!"Not Started".equals(x.getStatus())
                        && !"Entered".equals(x.getStatus())));
                sel.set(i.intValue(), c);
            }
            Map<String, Object> b = new LinkedHashMap<>();
            b.put("id", s.getId());
            b.put("kode", n(s.getSampleCode()));
            b.put("substance", n(s.getSubstanceCode()));
            b.put("plant", n(s.getPlant()));
            b.put("unit", n(s.getUnitName()));
            b.put("status", n(s.getStatus()));
            b.put("analis", n(s.getAnalyst()));
            b.put("sel", sel);
            baris.add(b);
        }

        model.addAttribute("gridKolom", kolom);
        model.addAttribute("gridBaris", baris);
    }

    /**
     * Menyusun parameter sebuah sample jadi GRUP komposisi + sisanya.
     *
     * <p>Pengujian yang menghasilkan banyak angka sekaligus - komposisi gas
     * dari satu injeksi GC - ditampilkan sebagai satu tabel melintang:
     * senyawanya jadi KOLOM, tiap Running jadi BARIS, dan baris terakhir adalah
     * rata-rata yang benar-benar tersimpan sebagai hasil uji. Sebelas baris
     * tegak yang masing-masing bernama satu senyawa tidak terbaca sebagai satu
     * analisa, padahal memang satu analisa.
     *
     * <p>Yang menentukan senyawa mana masuk grup mana adalah master TEST
     * (parentId), bukan tebakan dari nama atau awalan kode.
     */
    private void tambahGrupKomposisi(Model model, Long sampleId, List<BlimsSampleTest> tests) {
        List<Map<String, Object>> grup = new ArrayList<>();
        List<BlimsSampleTest> sisa = new ArrayList<>();
        /* Semua atribut SELALU di-put walau kosong. */
        if (sampleId == null || tests == null || tests.isEmpty()) {
            model.addAttribute("grupKomposisi", grup);
            model.addAttribute("testTunggal", sisa);
            model.addAttribute("specPerTest", new LinkedHashMap<Long, Map<String, String>>());
            return;
        }

        Map<String, String> indukDari = this.svc.petaIndukParameter();
        List<BlimsMasterItem> testMasters = this.svc.masters("TEST");
        Map<String, BlimsMasterItem> masterKode = new LinkedHashMap<>();
        for (BlimsMasterItem m : testMasters) {
            if (m.getCode() != null) {
                masterKode.put(m.getCode(), m);
            }
        }

        /* Kelompokkan sambil MENJAGA URUTAN kemunculan parameter di sample,
           supaya susunan kolomnya sama dengan susunan di berkas alat. */
        Map<String, List<BlimsSampleTest>> perInduk = new LinkedHashMap<>();
        for (BlimsSampleTest x : tests) {
            String induk = x.getTestCode() == null ? null : indukDari.get(x.getTestCode());
            if (induk == null) {
                sisa.add(x);
                continue;
            }
            perInduk.computeIfAbsent(induk, k -> new ArrayList<BlimsSampleTest>()).add(x);
        }

        List<BlimsGcRun> runs = this.svc.gcRuns(sampleId);
        for (Map.Entry<String, List<BlimsSampleTest>> e : perInduk.entrySet()) {
            BlimsMasterItem mInduk = masterKode.get(e.getKey());
            List<BlimsSampleTest> anak = e.getValue();

            List<Map<String, Object>> kolom = new ArrayList<>();
            for (BlimsSampleTest x : anak) {
                BlimsMasterItem m = this.specTitik.efektif(masterKode.get(x.getTestCode()), x);
                Double min = m != null ? m.getNum1() : null;
                Double max = m != null ? m.getNum2() : null;
                Double v = parseNum(x.getResult());
                Map<String, Object> k = new LinkedHashMap<>();
                k.put("testId", x.getId());
                k.put("kode", n(x.getTestCode()));
                /* Judul kolom: kode pendek kalau ada, karena tabel melintang
                   dengan judul "Carbon Dioxide" jadi selebar layar sendiri. */
                k.put("judul", ringkasKodeSenyawa(x.getTestCode()));
                k.put("nama", m != null && m.getName() != null ? m.getName() : n(x.getDescription()));
                k.put("satuan", m != null && m.getC4() != null ? m.getC4() : n(x.getResultUnits()));
                k.put("nilai", n(x.getResult()));
                k.put("status", n(x.getStatus()));
                String spec = "";
                if (min != null && max != null) {
                    spec = fmtNum(min) + " – " + fmtNum(max);
                } else if (min != null) {
                    spec = "≥ " + fmtNum(min);
                } else if (max != null) {
                    spec = "≤ " + fmtNum(max);
                }
                k.put("spec", spec);
                k.put("off", Boolean.valueOf(v != null
                        && ((min != null && v < min) || (max != null && v > max))));
                kolom.add(k);
            }

            /* Baris per Running. Nilainya dibaca dari injeksi yang tersimpan dan
               DISEJAJARKAN dengan urutan kolom di atas, supaya template cukup
               berjalan menurut indeks tanpa mencocokkan nama lagi. */
            List<Map<String, Object>> baris = new ArrayList<>();
            for (BlimsGcRun g : runs) {
                Map<String, String> nilai = g.nilaiSebagaiPeta();
                List<String> sel = new ArrayList<>();
                for (Map<String, Object> k : kolom) {
                    String cari = String.valueOf(k.get("nama"));
                    /* HHV bukan senyawa: berkas alat menaruhnya sebagai SATU angka
                       per injeksi di baris TOTAL (atau di baris Evaluation kalau
                       alat menghitungnya ulang), bukan sebagai baris Compound.
                       Tanpa cabang ini kolom HHV kosong di tiap baris Running
                       sementara baris rata-rata terisi -- terbaca seperti angka
                       yang muncul entah dari mana. */
                    if ("HHV".equalsIgnoreCase(cari) || "HHV".equalsIgnoreCase(String.valueOf(k.get("judul")))) {
                        String h = g.getHhvHitungUlang() != null && !g.getHhvHitungUlang().trim().isEmpty()
                                ? g.getHhvHitungUlang() : g.getTotalHhv();
                        sel.add(h == null ? "" : h);
                        continue;
                    }
                    String v = nilai.get(cari);
                    if (v == null) {
                        /* Nama senyawa di berkas alat tidak selalu persis sama
                           dengan nama parameter; dicocokkan tanpa peduli besar
                           kecil huruf sebelum menyerah. */
                        for (Map.Entry<String, String> n : nilai.entrySet()) {
                            if (n.getKey() != null && n.getKey().trim().equalsIgnoreCase(cari)) {
                                v = n.getValue();
                                break;
                            }
                        }
                    }
                    sel.add(v == null ? "" : v);
                }
                Map<String, Object> b = new LinkedHashMap<>();
                b.put("id", g.getId());
                b.put("urutan", g.getUrutan());
                b.put("dipakai", Boolean.valueOf(g.isDipakai()));
                b.put("manual", Boolean.valueOf(g.isManualMod()));
                b.put("tanggal", n(g.getTanggalInjeksi()));
                b.put("berkas", n(g.getBerkas()));
                b.put("total", n(g.getTotalNorm()));
                b.put("hhv", g.getHhvHitungUlang() != null && !g.getHhvHitungUlang().trim().isEmpty()
                        ? g.getHhvHitungUlang() : n(g.getTotalHhv()));
                b.put("adaBerkas", Boolean.valueOf(
                        !this.svc.versiLampiran(BlimsService.ATT_GC, g.getId()).isEmpty()));
                b.put("sel", sel);
                baris.add(b);
            }

            /* Jumlah seluruh senyawa pada baris rata-rata. Berkas alat menyebutnya
               TOTAL dan nilainya harus 100 -- itu pemeriksaan yang dipakai analis
               untuk tahu komposisinya utuh, jadi ditampilkan di sini juga.
               HHV dikecualikan: ia bukan bagian dari komposisi, satuannya lain. */
            double jml = 0.0;
            boolean adaAngka = false;
            for (Map<String, Object> k : kolom) {
                if ("HHV".equalsIgnoreCase(String.valueOf(k.get("nama")))
                        || "HHV".equalsIgnoreCase(String.valueOf(k.get("judul")))) {
                    continue;
                }
                Double v = parseNum(String.valueOf(k.get("nilai")));
                if (v != null) {
                    jml += v.doubleValue();
                    adaAngka = true;
                }
            }

            Map<String, Object> gr = new LinkedHashMap<>();
            gr.put("totalRata", adaAngka ? fmtNum(Double.valueOf(Math.round(jml * 1000.0) / 1000.0)) : "");
            gr.put("kode", e.getKey());
            gr.put("nama", mInduk != null && mInduk.getName() != null ? mInduk.getName() : e.getKey());
            gr.put("metode", n(anak.get(0).getMetodeUji()));
            gr.put("alat", n(anak.get(0).getInstrument()));
            gr.put("kolom", kolom);
            gr.put("running", baris);
            gr.put("adaRunning", Boolean.valueOf(!baris.isEmpty()));
            /* Bisa dilanjutkan kalau ADA senyawa yang sudah terisi dan belum
               pernah dikirim; sudah dilanjutkan kalau tidak ada satu pun yang
               tersisa dan memang sudah ada yang lewat. */
            boolean bisa = false;
            boolean sudah = false;
            for (BlimsSampleTest x : anak) {
                if ("Entered".equals(x.getStatus())) bisa = true;
                if ("Tested".equals(x.getStatus()) || "Validated".equals(x.getStatus())
                        || "Approved".equals(x.getStatus())) sudah = true;
            }
            gr.put("bisaLanjut", Boolean.valueOf(bisa));
            gr.put("sudahLanjut", Boolean.valueOf(!bisa && sudah));
            /* Belum diisi sama sekali: kotak "Lanjutkan" tetap ditampilkan supaya
               nilai yang baru diketik detik ini bisa langsung dicentang, tanpa
               harus disimpan dan halaman dimuat ulang lebih dulu. */
            boolean belum = false;
            for (BlimsSampleTest x : anak) {
                if ("Not Started".equals(x.getStatus())) belum = true;
            }
            gr.put("belumDiisi", Boolean.valueOf(belum));
            grup.add(gr);
        }

        model.addAttribute("grupKomposisi", grup);
        model.addAttribute("testTunggal", sisa);
        model.addAttribute("specPerTest", this.specPerTest(sisa));
    }

    /** testId -> {teks, min, max}: spesifikasi yang berlaku (titik > umum), untuk kolom Spec & penanda merah (15-10). */
    Map<Long, Map<String, String>> specPerTest(List<BlimsSampleTest> tests) {
        Map<String, BlimsMasterItem> tm = new LinkedHashMap<>();
        for (BlimsMasterItem m : this.svc.masters("TEST")) {
            if (m.getCode() != null) tm.put(m.getCode(), m);
        }
        Map<Long, Map<String, String>> out = new LinkedHashMap<>();
        for (BlimsSampleTest t : tests) {
            BlimsMasterItem m = this.specTitik.efektif(tm.get(t.getTestCode()), t);
            Double mn = m == null ? null : m.getNum1(), mx = m == null ? null : m.getNum2();
            Map<String, String> sp = new LinkedHashMap<>();
            sp.put("teks", mn != null && mx != null ? fmtNum(mn) + " – " + fmtNum(mx)
                    : mn != null ? "≥ " + fmtNum(mn) : mx != null ? "≤ " + fmtNum(mx) : "");
            sp.put("min", mn == null ? "" : String.valueOf(mn));
            sp.put("max", mx == null ? "" : String.valueOf(mx));
            Double v = parseNum(t.getResult());
            sp.put("hasil", v == null || (mn == null && mx == null) ? "" : ((mn != null && v < mn) || (mx != null && v > mx) ? "off" : "on"));
            out.put(t.getId(), sp);
        }
        return out;
    }

    /**
     * Judul kolom pendek untuk sebuah senyawa: "G-CO2" jadi "CO2".
     *
     * <p>Hanya membuang awalan "G-" yang memang dipakai menandai parameter gas.
     * Kalau kodenya bukan bentuk itu, dipakai apa adanya -- menebak singkatan
     * dari nama senyawa akan melahirkan judul kolom yang tidak dikenal siapa pun
     * di lab.
     */
    static String ringkasKodeSenyawa(String kode) {
        if (kode == null) {
            return "";
        }
        String k = kode.trim();
        return k.toUpperCase(java.util.Locale.ROOT).startsWith("G-") && k.length() > 2
                ? k.substring(2) : k;
    }

    private static BlimsSampleTest cariParameter(List<BlimsSampleTest> parameter,
                                                 List<BlimsMasterItem> testMasters, String nama) {
        if (nama == null || nama.trim().isEmpty()) {
            return null;
        }
        String cari = nama.trim();
        for (BlimsSampleTest t : parameter) {
            if (t.getDescription() != null && t.getDescription().trim().equalsIgnoreCase(cari)) {
                return t;
            }
        }
        for (BlimsSampleTest t : parameter) {
            for (BlimsMasterItem m : testMasters) {
                if (Objects.equals(m.getCode(), t.getTestCode())
                        && m.getName() != null && m.getName().trim().equalsIgnoreCase(cari)) {
                    return t;
                }
            }
        }
        for (BlimsSampleTest t : parameter) {
            if (t.getTestCode() != null && t.getTestCode().trim().equalsIgnoreCase(cari)) {
                return t;
            }
        }
        return null;
    }

    /** Angka dari teks berkas alat; koma desimal ikut diterima. */
    private static Double angka(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim().replace(',', '.');
        if (t.isEmpty()) {
            return null;
        }
        try {
            return Double.valueOf(t);
        }
        catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Rerata, ditulis tanpa ekor nol yang tidak perlu.
     *
     * <p>BigDecimal, bukan {@code String.valueOf(double)}: hasil bagi biner
     * gampang keluar sebagai 3.4539999999999997 dan angka seperti itu tidak
     * boleh muncul di lembar hasil uji.
     */
    private static String rerata(List<Double> nilai) {
        java.math.BigDecimal jumlah = java.math.BigDecimal.ZERO;
        for (Double d : nilai) {
            jumlah = jumlah.add(java.math.BigDecimal.valueOf(d));
        }
        java.math.BigDecimal r = jumlah.divide(
                java.math.BigDecimal.valueOf(nilai.size()), 6, java.math.RoundingMode.HALF_UP);
        return r.stripTrailingZeros().toPlainString();
    }

    @PostMapping(value={"/laboratory/result-entry/release"})
    public String lepasKeValidasi(@RequestParam(required=false) List<Long> testIds,
                                  @RequestParam(required=false) Long selected,
                                  @RequestParam(required=false) String tab,
                                  Principal principal, RedirectAttributes ra) {
        String kembali = "redirect:/laboratory/result-entry"
                + ("by-test".equals(tab) ? "?tab=by-test"
                                         : (selected != null ? "?selected=" + selected : ""));
        if (testIds == null || testIds.isEmpty()) {
            ra.addFlashAttribute("flashError", "Centang dulu parameter yang mau dilanjutkan ke Validation.");
            return kembali;
        }
        /* Batas antar analis berlaku di sini juga: melanjutkan hasil orang lain ke
           Validation berarti menyatakan pekerjaan itu sudah mantap atas namanya. */
        List<Long> boleh = new ArrayList<>();
        java.util.LinkedHashSet<String> ditolak = new java.util.LinkedHashSet<>();
        for (Long id : testIds) {
            BlimsSampleTest x = id == null ? null : this.svc.sampleTest(id);
            if (x == null) {
                continue;
            }
            if (this.tolakUbah(x.getSample(), principal) != null) {
                ditolak.add(x.getSample() == null ? "?" : n(x.getSample().getSampleCode()));
                continue;
            }
            boleh.add(id);
        }
        if (!ditolak.isEmpty()) {
            ra.addFlashAttribute("flashError", "Dilewati karena ditugaskan ke analis lain: "
                    + String.join(", ", ditolak) + ".");
        }
        int n = this.svc.lepasKeValidasi(boleh, principal != null ? principal.getName() : "admin");
        if (n == 0) {
            ra.addFlashAttribute("flashError",
                    "Tidak ada yang dilanjutkan â€” parameter yang dicentang belum ada hasilnya "
                  + "atau sudah pernah dilanjutkan sebelumnya.");
        } else {
            ra.addFlashAttribute("flash", n + " parameter dilanjutkan ke Validation.");
        }
        return kembali;
    }

    @PostMapping(value={"/laboratory/result-entry/add-test/{sampleId}"})
    public String addTest(@PathVariable Long sampleId, @RequestParam String testCode, Principal principal, RedirectAttributes ra) {
        String tolakTambah = this.tolakUbahSample(sampleId, principal);
        if (tolakTambah != null) {
            ra.addFlashAttribute("flashError", tolakTambah);
            return "redirect:/laboratory/result-entry?selected=" + sampleId;
        }
        BlimsSample s = this.svc.sample(sampleId);
        if (s != null) {
            /* Parameter yang SAMA tidak boleh terpasang dua kali pada satu sample.
               Dulu bisa, dan akibatnya bukan sekadar baris kembar: satu besaran
               yang diukur sekali punya DUA kotak nilai, pengisi berkas alat cuma
               mengisi salah satunya (cariParameter berhenti di kecocokan pertama),
               dan yang satunya tinggal memegang angka lama tanpa ada yang tahu
               mana yang sah. Baru kelihatan waktu komposisi ditampilkan melintang:
               kolom senyawanya muncul dua kali berjajar. */
            for (BlimsSampleTest ada : this.svc.testsOf(sampleId)) {
                if (ada.getTestCode() != null && ada.getTestCode().equalsIgnoreCase(testCode.trim())) {
                    ra.addFlashAttribute("flashError", "Parameter " + testCode
                            + " sudah ada di sample ini, jadi tidak ditambahkan lagi.");
                    return "redirect:/laboratory/result-entry?selected=" + sampleId;
                }
            }
            String desc = this.svc.masters("TEST").stream().filter(t -> Objects.equals(t.getCode(), testCode)).map(BlimsMasterItem::getName).findFirst().orElse(testCode);
            int next = this.svc.testsOf(sampleId).size() + 1;
            this.svc.save(BlimsSampleTest.builder().sample(s).testCode(testCode).description(desc).orderNo(next).build());
            ra.addFlashAttribute("flash", "Test " + testCode + " added");
        }
        return "redirect:/laboratory/result-entry?selected=" + sampleId;
    }

    /** Status sample yang berarti hasilnya SUDAH lolos pemeriksaan supervisor. */
    private static final List<String> STATUS_SUDAH_VALIDASI =
            Collections.unmodifiableList(Arrays.asList("Validated", "Approved", "Reported"));

    /**
     * Layar Validation: satu layar, dua daftar.
     *
     * <p>Sebelum ini ada TIGA bentuk untuk pekerjaan yang sama - tab "By Sample",
     * tab "By Test", dan varian {@code by-runsheet} yang tidak punya tab tapi
     * tetap bisa dicapai lewat URL. Ketiganya menampilkan isi yang sama dengan
     * pengelompokan berbeda, dan tidak satu pun menjawab pertanyaan yang
     * sebenarnya dibawa supervisor ke layar ini: <b>mana yang masih menunggu
     * saya, dan mana yang sudah selesai saya periksa</b>. Yang lama malah
     * menyembunyikan jawabannya: tab By Sample hanya memuat sample berstatus
     * {@code Tested}, jadi begitu sebuah sample divalidasi ia lenyap dari layar
     * tanpa jejak - tidak ada cara memastikan pekerjaan tadi tercatat selain
     * pindah menu ke Approval.
     *
     * <p>Sekarang: daftar <b>belum divalidasi</b> ({@code Tested}) dan daftar
     * <b>sudah divalidasi</b> ({@code Validated} ke atas, termasuk yang sudah
     * disetujui dan dilaporkan - sekali lolos ia tidak pernah kembali jadi
     * "belum"). Pemeriksaan per parameter tidak hilang, hanya pindah ke tempat
     * yang wajar: tombol kecil di setiap baris tabel parameter, bukan tab
     * tersendiri.
     *
     * <p>Sample yang parameternya baru lolos sebagian tetap berada di daftar
     * "belum" - statusnya masih {@code Tested} sampai parameter terakhir lolos
     * ({@code refreshSampleStatus}) - dan kolom "Lolos" menunjukkan sudah berapa
     * dari berapa.
     */
    @GetMapping(value={"/laboratory/validation"})
    public String validation(@RequestParam(required=false) String jenis,@RequestParam(required=false) String sampleCode, @RequestParam(required=false) String substance, @RequestParam(required=false) String lotNumber, @RequestParam(required=false) Long selected, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to, Model model) {
        model.addAttribute("active", "validation");
        model.addAttribute("canValidate", BlimsController.bolehValidasi());
        model.addAttribute("tolakValidasi", TOLAK_VALIDASI);
        this.addMasters(model);
        this.addFilters(model, sampleCode, substance, lotNumber, from, to, jenis);
        /* Nilai MENTAH dari/sampai, bukan yang sudah diberi bawaan oleh
           addFilters. URL yang dipasang pada setiap baris tabel memakai ini:
           kalau yang dipakai nilai berbawaan (setahun terakhir), sekadar
           mengeklik satu baris akan diam-diam MENYEMPITKAN daftarnya, dan
           sample yang lebih tua ikut hilang. */
        model.addAttribute("fFromParam", from);
        model.addAttribute("fToParam", to);
        model.addAttribute("unitByTest", this.svc.masters("TEST").stream().filter(m -> m.getC4() != null && !m.getC4().trim().isEmpty()).collect(Collectors.toMap(BlimsMasterItem::getCode, BlimsMasterItem::getC4, (a, b) -> a)));

        List<BlimsSample> belum = BlimsController.saringJenis(
                this.svc.findSamples(sampleCode, substance, "Tested", null, lotNumber, from, to, null), jenis);
        List<BlimsSample> sudah = BlimsController.saringJenis(
                this.svc.findSamples(sampleCode, substance, null, STATUS_SUDAH_VALIDASI, lotNumber, from, to, null), jenis);
        model.addAttribute("belum", belum);
        model.addAttribute("sudah", sudah);

        /* "x/y parameter lolos" dan "divalidasi oleh siapa, kapan" untuk KEDUA
           daftar, dengan satu query saja - bukan satu query per baris.

           Keterangan siapa/kapan diturunkan dari parameternya, bukan dari kolom
           di sample: BlimsSample tidak punya validatedBy/validatedAt, dan
           menambahkannya berarti satu perubahan skema Oracle untuk data yang
           sudah tersimpan lengkap di tingkat parameter. */
        List<Long> ids = new ArrayList<Long>();
        for (BlimsSample s : belum) { ids.add(s.getId()); }
        for (BlimsSample s : sudah) { ids.add(s.getId()); }
        Map<Long, List<BlimsSampleTest>> perSample = this.svc.testsOfSamples(ids);
        Map<Long, String> lolosDari = new LinkedHashMap<Long, String>();
        Map<Long, String> validatorInfo = new LinkedHashMap<Long, String>();
        java.time.format.DateTimeFormatter fmt =
                java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        /* Kolom "On Spec" (13-10, dulu "Lolos" = jumlah parameter tervalidasi):
           parameter yang hasilnya di dalam batas spesifikasi -- spesifikasi titik
           bila ada (BlimsSpecTitik), selain itu spesifikasi umum. Parameter tanpa
           batas atau tanpa hasil angka dihitung on spec (tidak ada yang dilanggar). */
        Map<String, BlimsMasterItem> testPerKode = new LinkedHashMap<String, BlimsMasterItem>();
        for (BlimsMasterItem m : this.svc.masters("TEST")) {
            if (m.getCode() != null) testPerKode.put(m.getCode(), m);
        }
        Map<Long, Boolean> adaOffSpec = new LinkedHashMap<Long, Boolean>();
        for (Map.Entry<Long, List<BlimsSampleTest>> e : perSample.entrySet()) {
            int lolos = 0;
            int onSpec = 0;
            String oleh = null;
            LocalDateTime pada = null;
            for (BlimsSampleTest t : e.getValue()) {
                BlimsMasterItem tm = this.specTitik.efektif(testPerKode.get(t.getTestCode()), t);
                Double v = parseNum(t.getResult());
                Double mn = tm == null ? null : tm.getNum1(), mx = tm == null ? null : tm.getNum2();
                if (v == null || !((mn != null && v < mn) || (mx != null && v > mx))) { ++onSpec; }
            }
            lolosDari.put(e.getKey(), onSpec + "/" + e.getValue().size());
            adaOffSpec.put(e.getKey(), Boolean.valueOf(onSpec < e.getValue().size()));
            for (BlimsSampleTest t : e.getValue()) {
                if (!"Validated".equals(t.getStatus()) && !"Approved".equals(t.getStatus())) { continue; }
                ++lolos;
                if (t.getValidatedAt() != null && (pada == null || t.getValidatedAt().isAfter(pada))) {
                    pada = t.getValidatedAt();
                    oleh = t.getValidatedBy();
                }
            }
            String info = "";
            if (oleh != null && !oleh.trim().isEmpty()) { info = oleh.trim(); }
            if (pada != null) { info = (info.isEmpty() ? "" : info + " \u00b7 ") + fmt.format(pada); }
            validatorInfo.put(e.getKey(), info);
        }
        model.addAttribute("lolosDari", lolosDari);
        model.addAttribute("adaOffSpec", adaOffSpec);
        model.addAttribute("validatorInfo", validatorInfo);

        /* Bawaan: baris pertama daftar "belum", karena di situ pekerjaannya. */
        Long sel = selected != null ? selected : (belum.isEmpty() ? null : belum.get(0).getId());
        BlimsSample ss = sel != null ? this.svc.sample(sel) : null;
        model.addAttribute("selectedId", sel);
        model.addAttribute("selectedSample", ss);
        List<BlimsSampleTest> paramSel = sel != null ? this.svc.testsOf(sel) : Collections.<BlimsSampleTest>emptyList();
        model.addAttribute("associatedTests", paramSel);
        model.addAttribute("specVal", this.specPerTest(paramSel));   // semua parameter, termasuk sub-parameter GC
        /* Komposisi (mis. gas dari satu injeksi GC) ikut disusun MELINTANG untuk
           supervisor: senyawa jadi kolom, tiap Running jadi baris, baris terakhir
           rata-rata yang benar-benar tersimpan. Empat belas baris tegak bernama
           O2/N2/CO2 tidak memperlihatkan hal yang justru diperiksa orang --
           apakah jumlahnya 100, apakah antar-injeksi konsisten, dan injeksi mana
           yang dipakai.

           Memakai penyusun yang SAMA dengan Result Entry, bukan menyusun ulang di
           sini: dua susunan untuk data yang sama akan berbeda diam-diam begitu
           salah satunya diperbaiki, dan supervisor akan menyetujui angka yang
           bukan angka yang dilihat analis. */
        this.tambahGrupKomposisi(model, sel, paramSel);
        model.addAttribute("selectedSudah", ss != null && STATUS_SUDAH_VALIDASI.contains(ss.getStatus()));
        /* Berapa parameter yang SUDAH lolos, untuk kartu detail di bawah tabel.
           Dihitung di sini, bukan di template: menghitung isi daftar lewat SpEL
           menghasilkan ekspresi panjang yang gagal senyap kalau satu statusnya null. */
        int lolos = 0;
        for (BlimsSampleTest x : paramSel) {
            String st = x.getStatus();
            if ("Validated".equals(st) || "Approved".equals(st) || "Published".equals(st)) {
                lolos++;
            }
        }
        model.addAttribute("lolosValidasi", Integer.valueOf(lolos));
        return "blims/validation";
    }

    @PostMapping(value={"/laboratory/validation/validate/{sampleId}"})
    public String validateSample(@PathVariable Long sampleId, @RequestParam(required=false) String reject, @RequestParam(required=false) String reason, Principal principal, RedirectAttributes ra) {
        if (!BlimsController.bolehValidasi()) {
            ra.addFlashAttribute("flashError", TOLAK_VALIDASI);
            return "redirect:/laboratory/validation";
        }
        String user = principal != null ? principal.getName() : "admin";
        for (BlimsSampleTest t : this.svc.testsOf(sampleId)) {
            if (!"Tested".equals(t.getStatus())) continue;
            this.svc.validateTest(t.getId(), reject != null, user);
        }
        if (reject != null) {
            if (reason != null && !reason.trim().isEmpty()) {
                this.svc.appendSampleNote(sampleId, "UJI ULANG diminta oleh " + user
                        + ": " + reason.trim() + " (nilai lama tercatat di riwayat parameter)");
            }
            /* Status sample ikut TURUN. refreshSampleStatus hanya menaikkan, jadi
               tanpa ini sample tetap berstatus "Tested" dan tinggal di antrean
               Validation padahal seluruh parameternya sudah dikosongkan --
               supervisor melihat pekerjaan yang tidak bisa dikerjakan siapa pun. */
            this.svc.turunkanKePrepared(sampleId);
        }
        boolean rutinLepas = false;
        if (reject == null) {
            /* Baru dipanggil di sini, bukan di dalam perulangan di atas: sample
               berstatus Validated hanya kalau SELURUH parameternya sudah lolos. */
            rutinLepas = this.lepasRutinOtomatis(sampleId, user);
            if (!rutinLepas) this.mintaApprovalAkhir(sampleId);
        }
        ra.addFlashAttribute("flash", reject != null
                ? "Sample dikembalikan untuk UJI ULANG \u2014 nilainya dikosongkan dan tercatat di riwayat, dan sample kembali ke Preparation."
                : rutinLepas ? "Sample rutin divalidasi dan langsung masuk Reporting (tanpa approval manajer)."
                : "Sample divalidasi. Sekarang menunggu approval manajer.");
        return "redirect:/laboratory/validation";
    }

    @PostMapping(value={"/laboratory/validation/back-to-analyst/{sampleId}"})
    public String backToAnalyst(@PathVariable Long sampleId, @RequestParam(required=false) String reason, Principal principal, RedirectAttributes ra) {
        if (!BlimsController.bolehValidasi()) {
            ra.addFlashAttribute("flashError", TOLAK_VALIDASI);
            return "redirect:/laboratory/validation";
        }
        String user = principal != null ? principal.getName() : "admin";
        this.svc.backToAnalyst(sampleId, reason, user);
        ra.addFlashAttribute("flash", "Sample dikembalikan untuk REVISI \u2014 nilainya "
                + "DIPERTAHANKAN supaya analis tinggal membetulkannya di Result Entry.");
        return "redirect:/laboratory/validation";
    }

    /**
     * Memvalidasi (atau menolak) SATU parameter saja.
     *
     * <p>Dulu ini alat tab "By Test"; sekarang dipanggil dari tombol kecil di
     * baris parameter, dan kembali ke sample yang sama supaya supervisor tidak
     * kehilangan tempatnya di tengah memeriksa satu sample.
     */
    @PostMapping(value={"/laboratory/validation/validate-test/{testId}"})
    public String validateTest(@PathVariable Long testId, @RequestParam(required=false) String reject, Principal principal, RedirectAttributes ra) {
        BlimsSampleTest t = this.svc.sampleTest(testId);
        String balik = "redirect:/laboratory/validation"
                + (t != null && t.getSample() != null ? "?selected=" + t.getSample().getId() : "");
        if (!BlimsController.bolehValidasi()) {
            ra.addFlashAttribute("flashError", TOLAK_VALIDASI);
            return balik;
        }
        String user = principal != null ? principal.getName() : "admin";
        this.svc.validateTest(testId, reject != null, user);
        /* 16-10: validasi kini HANYA lewat ✓ per parameter (tombol "Validasi
           seluruh parameter" dihapus), jadi parameter terakhir yang lolos di sini
           yang menuntaskan sample: rutin -> langsung Reporting, non-rutin ->
           minta approval manajer (dulu jalur ini tidak pernah mengirimnya). */
        boolean rutinLepas = false;
        if (reject == null && t != null && t.getSample() != null) {
            Long sid = t.getSample().getId();
            rutinLepas = this.lepasRutinOtomatis(sid, user);
            if (!rutinLepas) this.mintaApprovalAkhir(sid);
        }
        ra.addFlashAttribute("flash", reject != null
                ? "Parameter dikembalikan ke analis untuk dikerjakan ulang."
                : rutinLepas ? "Parameter divalidasi. Semua parameter sudah lolos — sample rutin langsung masuk Reporting."
                : "Parameter divalidasi.");
        return balik;
    }

    /**
     * 16-10 (permintaan Lab): sample RUTIN tidak perlu approval manajer. Begitu
     * seluruh parameternya tervalidasi (status sample Validated), hasilnya
     * langsung dilepas ke Reporting. Tahap Sample Approval hanya untuk non-rutin.
     */
    boolean lepasRutinOtomatis(Long sampleId, String user) {
        BlimsSample s = this.svc.sample(sampleId);
        if (s == null || !s.isRutin() || !"Validated".equals(s.getStatus())) {
            return false;
        }
        this.svc.approveSample(sampleId, "Approve", user);
        this.svc.appendSampleNote(sampleId, "Sample RUTIN: hasil dilepas otomatis ke Reporting setelah divalidasi oleh "
                + user + " (tanpa approval manajer).");
        return true;
    }


    /* ==================================================================
       APPROVAL AKHIR - pelepasan hasil uji oleh manajer laboratorium.
       ================================================================== */

    /**
     * Kalau true (bawaan), yang boleh melepas hasil HANYA manajer yang tercatat
     * di rantai atasan pendaftar. ADMIN tetap bisa sebagai jalan darurat.
     */
    /**
     * Supervisor yang sedang bertugas menurut roster MPS ikut berhak melepas
     * hasil. Permintaan client: manajer tidak selalu ada di tempat, sementara
     * shift lab berjalan 24 jam.
     */
    @Value("${blims.approval.final.supervisor-on-duty:true}")
    private boolean supervisorOnDutyBoleh;

    @Value("${blims.approval.final.hanya-manajer:true}")
    private boolean hanyaManajer;

    /** Ringkasan hasil uji sebuah sample, untuk ditempelkan di surel approval. */
    private List<Map<String, String>> ringkasanHasil(Long sampleId) {
        List<BlimsMasterItem> testMasters = this.svc.masters("TEST");
        List<Map<String, String>> keluar = new ArrayList<>();
        for (BlimsSampleTest t : this.svc.testsOf(sampleId)) {
            BlimsMasterItem tm = this.specTitik.efektif(testMasters.stream()
                    .filter(m -> Objects.equals(m.getCode(), t.getTestCode()))
                    .findFirst().orElse(null), t);
            Double min = tm != null ? tm.getNum1() : null;
            Double max = tm != null ? tm.getNum2() : null;
            String spec = "";
            if (min != null && max != null) {
                spec = BlimsController.fmtNum(min) + " - " + BlimsController.fmtNum(max);
            } else if (min != null) {
                spec = ">= " + BlimsController.fmtNum(min);
            } else if (max != null) {
                spec = "<= " + BlimsController.fmtNum(max);
            }
            String satuan = t.getResultUnits();
            if ((satuan == null || satuan.trim().isEmpty()) && tm != null) {
                satuan = tm.getC4();
            }
            Map<String, String> b = new java.util.LinkedHashMap<>();
            b.put("kode", t.getTestCode());
            b.put("deskripsi", t.getDescription() == null ? "" : t.getDescription());
            b.put("nilai", t.getResult() == null ? "" : t.getResult());
            b.put("satuan", satuan == null ? "" : satuan);
            b.put("spec", spec);
            keluar.add(b);
        }
        return keluar;
    }

    /**
     * Dipanggil sesudah validasi: kalau sample-nya kini benar-benar "Validated",
     * cari manajer yang berwenang melepas hasil lalu kirimi surel.
     *
     * <p>Dipisah jadi method sendiri karena sample baru berstatus Validated kalau
     * SELURUH parameternya sudah divalidasi -- jadi tidak bisa diletakkan begitu
     * saja di dalam perulangan validasi per parameter.
     */
    private void mintaApprovalAkhir(Long sampleId) {
        BlimsSample s = this.svc.sample(sampleId);
        if (s == null || !"Validated".equals(s.getStatus())) {
            return;
        }
        if (s.getFinalApproverNik() != null || s.getFinalMailStatus() != null) {
            return;   // sudah pernah diminta, jangan mengirim ulang tiap kali halaman disentuh
        }
        List<String> jejak = new ArrayList<>();
        List<Map<String, String>> manajer = this.approvalMail.tetapkanPenyetujuAkhir(s, jejak);
        String status = this.approvalMail.kirimPermintaanApprovalAkhir(
                s, manajer, this.ringkasanHasil(sampleId));
        s.setFinalMailStatus(status);
        this.svc.save(s);
        this.svc.appendSampleNote(sampleId, "APPROVAL AKHIR diminta ke "
                + (s.getFinalApproverName() == null ? "(manajer tidak ketemu)" : s.getFinalApproverName())
                + " -- surel: " + status
                + (jejak.isEmpty() ? "" : " | jejak: " + String.join(" > ", jejak)));
    }

    /** Boleh melepas hasil sample ini. Pola sama dengan persetujuan atasan. */
    private boolean bolehLepasHasil(BlimsSample s, String nikSaya) {
        if (s == null) {
            return false;
        }
        if (BlimsController.adminSekarang()) {
            return true;
        }
        if (nikSaya != null && !nikSaya.isEmpty()) {
            if (nikSaya.equals(s.getFinalApproverNik())) {
                return true;
            }
            String daftar = s.getFinalApproverNikList();
            if (daftar != null) {
                for (String n : daftar.split(",")) {
                    if (nikSaya.equals(n.trim())) {
                        return true;
                    }
                }
            }
        }
        /* Supervisor yang SEDANG BERTUGAS menurut roster MPS. Dicek dari kode
           shift hari ini, bukan dari jabatannya saja -- supervisor yang sedang
           cuti atau off tidak boleh ikut melepas hasil. */
        if (this.supervisorOnDutyBoleh
                && this.onDuty.sedangBertugas(nikSaya, java.time.LocalDate.now())) {
            return true;
        }
        /* Manajernya tidak ketemu sama sekali -> jangan buntu; turun ke peran,
           sama seperti persetujuan atasan. */
        if (BlimsController.tanpaManajer(s)) {
            return BlimsController.bolehSetujuAtasan();
        }
        return !this.hanyaManajer && BlimsController.bolehSetujuAtasan();
    }

    private static boolean tanpaManajer(BlimsSample s) {
        return (s.getFinalApproverNik() == null || s.getFinalApproverNik().trim().isEmpty())
            && (s.getFinalApproverNikList() == null || s.getFinalApproverNikList().trim().isEmpty());
    }

    @GetMapping(value={"/laboratory/approval"})
    public String approval(@RequestParam(required=false) String jenis,Principal principal, @RequestParam(defaultValue="sample") String tab, @RequestParam(required=false) String sampleCode, @RequestParam(required=false) String substance, @RequestParam(required=false) Long selected, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to, Model model) {
        model.addAttribute("active", "approval");
        model.addAttribute("tab", tab);
        this.addMasters(model);
        this.addFilters(model, sampleCode, substance, null, from, to, jenis);
        /* Dulu "Validated" ATAU "Tested". "Tested" berarti BELUM divalidasi --
           memasukkannya ke sini berarti hasil bisa dilepas tanpa pernah melewati
           Validation, dan justru tahap ini yang paling tidak boleh dilewati. */
        List<BlimsSample> samples = new ArrayList<>();
        /* 16-10: Sample Approval hanya untuk NON-RUTIN. Sample rutin yang masih
           tertahan di sini (divalidasi sebelum aturan ini berlaku) dilepas ke
           Reporting saat halaman dibuka. */
        for (BlimsSample x : BlimsController.saringJenis(
                this.svc.findSamples(sampleCode, substance, null, Arrays.asList("Validated"), null, from, to, null), jenis)) {
            if (x.isRutin()) {
                this.lepasRutinOtomatis(x.getId(), "sistem");
            } else {
                samples.add(x);
            }
        }
        model.addAttribute("samples", samples);
        final Long dipilih = selected;
        boolean adaDiDaftar = dipilih != null && samples.stream().anyMatch(x -> x.getId().equals(dipilih));
        Long sel = adaDiDaftar ? dipilih : (samples.isEmpty() ? null : samples.get(0).getId());
        model.addAttribute("selectedId", sel);
        model.addAttribute("selectedSample", sel != null ? this.svc.sample(sel) : null);
        List<BlimsSampleTest> atests = sel != null ? this.svc.testsOf(sel) : Collections.emptyList();
        model.addAttribute("associatedTests", atests);
        this.addSpecMaps(model, atests);

        String nikSaya = this.nikSaya(principal);
        java.util.Set<Long> idBolehLepas = new HashSet<>();
        java.util.Set<Long> idTanpaManajer = new HashSet<>();
        for (BlimsSample x : samples) {
            if (this.bolehLepasHasil(x, nikSaya)) {
                idBolehLepas.add(x.getId());
            }
            if (BlimsController.tanpaManajer(x)) {
                idTanpaManajer.add(x.getId());
            }
        }
        model.addAttribute("idBolehLepas", idBolehLepas);
        model.addAttribute("idTanpaManajer", idTanpaManajer);
        model.addAttribute("nikSaya", nikSaya);
        model.addAttribute("adminSekarang", BlimsController.adminSekarang());
        model.addAttribute("hanyaManajer", this.hanyaManajer);
        model.addAttribute("supervisorOnDutyBoleh", this.supervisorOnDutyBoleh);
        model.addAttribute("supervisorBertugas",
                this.onDuty.supervisorBertugas(java.time.LocalDate.now()));
        return "blims/approval";
    }

    @PostMapping(value={"/laboratory/approval/approve/{sampleId}"})
    public String approve(@PathVariable Long sampleId, @RequestParam(defaultValue="Accept") String action, @RequestParam(required=false) String reason, Principal principal, RedirectAttributes ra) {
        String user = principal != null ? principal.getName() : "admin";
        BlimsSample s = this.svc.sample(sampleId);
        if (s == null || !"Validated".equals(s.getStatus())) {
            ra.addFlashAttribute("flashError",
                    "Hanya sample yang sudah selesai divalidasi yang bisa dilepas hasilnya.");
            return "redirect:/laboratory/approval";
        }
        if (!this.bolehLepasHasil(s, this.nikSaya(principal))) {
            ra.addFlashAttribute("flashError", "Anda bukan manajer penyetuju sample "
                    + s.getSampleCode() + ". Yang berhak: "
                    + (s.getFinalApproverName() != null ? s.getFinalApproverName() : "belum ditentukan")
                    + (s.getFinalApproverPosition() != null ? " (" + s.getFinalApproverPosition() + ")" : "") + ".");
            return "redirect:/laboratory/approval";
        }
        boolean tolak = "Reject".equalsIgnoreCase(action);
        if (tolak && (reason == null || reason.trim().isEmpty())) {
            /* Alasan WAJIB di tahap ini: mengembalikan hasil yang sudah divalidasi
               berarti ada yang dianggap keliru, dan analis perlu tahu apanya. */
            ra.addFlashAttribute("flashError",
                    "Alasan wajib diisi kalau hasil dikembalikan untuk ditinjau ulang.");
            return "redirect:/laboratory/approval?selected=" + sampleId;
        }
        this.svc.approveSample(sampleId, action, user);
        String surel = this.approvalMail.kirimHasilKePendaftar(
                s, !tolak, reason, s.getSubmitterEmail());
        if (tolak) {
            this.svc.appendSampleNote(sampleId, "APPROVAL AKHIR DITOLAK oleh " + user
                    + ": " + reason.trim() + " -- pemberitahuan pendaftar: " + surel);
            ra.addFlashAttribute("flash", "Hasil sample " + s.getSampleCode()
                    + " dikembalikan untuk ditinjau ulang. Pendaftar diberitahu: " + surel);
        } else {
            this.svc.appendSampleNote(sampleId, "APPROVAL AKHIR oleh " + user
                    + " -- hasil dilepas, pemberitahuan pendaftar: " + surel);
            ra.addFlashAttribute("flash", "Hasil sample " + s.getSampleCode()
                    + " disetujui dan dilepas ke tahap Reporting. Pendaftar diberitahu: " + surel);
        }
        return "redirect:/laboratory/approval";
    }

    @GetMapping(value={"/laboratory/report/{sampleId}"})
    public String viewReport(@PathVariable Long sampleId, Model model) {
        model.addAttribute("active", "approval");
        BlimsSample s = this.svc.sample(sampleId);
        model.addAttribute("sample", s);
        List<BlimsSampleTest> tests = this.svc.testsOf(sampleId);
        model.addAttribute("tests", tests);
        this.addSpecMaps(model, tests);
        /* 16-10: format laporan mengikuti template Lab - rutin = SUMMARY OF REPORT,
           non-rutin = LAPORAN HASIL UJI (+ tanda tangan manajer & distribusi).
           Tanggal analisis = pengisian hasil pertama..terakhir; Pengawas = validator. */
        java.time.LocalDate awal = null, akhir = null;
        java.util.LinkedHashSet<String> pengawas = new java.util.LinkedHashSet<>();
        for (BlimsSampleTest t : tests) {
            if (t.getEnteredAt() != null) {
                java.time.LocalDate d = t.getEnteredAt().toLocalDate();
                if (awal == null || d.isBefore(awal)) awal = d;
                if (akhir == null || d.isAfter(akhir)) akhir = d;
            }
            if (t.getValidatedBy() != null && !t.getValidatedBy().trim().isEmpty()) pengawas.add(t.getValidatedBy().trim());
        }
        java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("dd MMMM yyyy", new java.util.Locale("id", "ID"));
        model.addAttribute("tglAnalisis", awal == null ? "-"
                : awal.equals(akhir) ? awal.format(fmt) : awal.format(fmt) + " s.d. " + akhir.format(fmt));
        model.addAttribute("pengawas", pengawas.isEmpty() ? "-" : String.join(", ", pengawas));
        model.addAttribute("tglTerbit", (s != null && s.getApprovedAt() != null ? s.getApprovedAt().toLocalDate()
                : java.time.LocalDate.now()).format(fmt));
        model.addAttribute("noLhu", s == null ? "-" : s.getKodeTampil() + "/BP32/"
                + (s.getApprovedAt() != null ? s.getApprovedAt().getYear() : java.time.LocalDate.now().getYear()));
        model.addAttribute("tglSampling", s != null && s.getDateOfSampling() != null ? s.getDateOfSampling().format(fmt) : "-");
        return "blims/report";
    }

    private void addSpecMaps(Model model, List<BlimsSampleTest> tests) {
        List<BlimsMasterItem> testMasters = this.svc.masters("TEST");
        java.util.LinkedHashMap<Long, String> specByTest = new java.util.LinkedHashMap<Long, String>();
        java.util.LinkedHashMap<Long, Boolean> offSpecByTest = new java.util.LinkedHashMap<Long, Boolean>();
        for (BlimsSampleTest t : tests) {
            BlimsMasterItem tm = this.specTitik.efektif(testMasters.stream().filter(m -> Objects.equals(m.getCode(), t.getTestCode())).findFirst().orElse(null), t);
            Double min = tm != null ? tm.getNum1() : null;
            Double max = tm != null ? tm.getNum2() : null;
            String spec = "";
            if (min != null && max != null) {
                spec = BlimsController.fmtNum(min) + " – " + BlimsController.fmtNum(max);
            } else if (min != null) {
                spec = "≥ " + BlimsController.fmtNum(min);
            } else if (max != null) {
                spec = "≤ " + BlimsController.fmtNum(max);
            }
            specByTest.put(t.getId(), spec);
            boolean off = false;
            Double v = BlimsController.parseNum(t.getResult());
            if (v != null) {
                if (min != null && v < min) off = true;
                if (max != null && v > max) off = true;
            }
            offSpecByTest.put(t.getId(), off);
        }
        model.addAttribute("specByTest", specByTest);
        model.addAttribute("offSpecByTest", offSpecByTest);
        model.addAttribute("unitByTest", testMasters.stream().filter(m -> m.getC4() != null && !m.getC4().trim().isEmpty()).collect(Collectors.toMap(BlimsMasterItem::getCode, BlimsMasterItem::getC4, (a, b) -> a)));
    }

    private static String fmtNum(Double d) {
        if (d == null) return "";
        if (d == Math.floor(d) && !Double.isInfinite(d)) return String.valueOf(d.longValue());
        return String.valueOf(d);
    }

    private static Double parseNum(String s) {
        if (s == null) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("[-+]?[0-9]*\\.?[0-9]+").matcher(s);
        if (m.find()) {
            try {
                return Double.parseDouble(m.group());
            }
            catch (NumberFormatException numberFormatException) {}
        }
        return null;
    }

    /** Status yang isinya sudah sah dilaporkan. */
    private static final List<String> STATUS_LAPORAN =
            Collections.unmodifiableList(Arrays.asList("Approved", "Reported"));

    @GetMapping(value={"/laboratory/reporting"})
    public String reporting(@RequestParam(defaultValue="reporting") String tab, @RequestParam(required=false) String jenis, @RequestParam(required=false) String sampleCode, @RequestParam(required=false) String substance, @RequestParam(required=false) String plant, @RequestParam(required=false) String unit, @RequestParam(required=false) String subUnit, @RequestParam(required=false) Long selected, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to, Model model) {
        model.addAttribute("active", "reporting");
        model.addAttribute("tab", tab);
        this.addMasters(model);
        this.addFilters(model, sampleCode, substance, null, from, to, jenis);
        this.addFilterLaporan(model, plant, unit, subUnit);
        List<BlimsSample> daftar = BlimsController.saringJenis(this.svc.findSamplesLaporan(sampleCode, substance,
                STATUS_LAPORAN, from, to, plant, unit, subUnit), jenis);
        model.addAttribute("samples", daftar);

        /* Ringkasan dihitung dari daftar yang SEDANG tampil, bukan dari seluruh
           basis data: angka yang tidak berubah waktu penyaringnya diubah membuat
           orang mengira filternya tidak jalan.

           Sample terpilih dan peta off-spec SELALU di-put walau kosong -- atribut
           yang kadang ada kadang tidak membuat SpEL melempar EL1008E saat render. */
        /* Master TEST dipetakan SEKALI. Yang lama memanggil stream().filter()
           di dalam loop bersarang -- sekali untuk tiap parameter dari tiap
           sample. Petanya juga dipakai panel detail di bawah, jadi sekalian
           satu peta untuk keduanya. */
        Map<String, BlimsMasterItem> masterTest = new LinkedHashMap<>();
        for (BlimsMasterItem m : this.svc.masters("TEST")) {
            if (m.getCode() != null) {
                masterTest.put(m.getCode(), m);
            }
        }
        java.util.Map<Long, Integer> offPerSample = new java.util.LinkedHashMap<>();
        int totalOff = 0;
        int totalParam = 0;
        int belumTerbit = 0;
        for (BlimsSample s : daftar) {
            if (!"Reported".equals(s.getStatus())) {
                belumTerbit++;
            }
            int off = 0;
            for (BlimsSampleTest x : this.svc.testsOf(s.getId())) {
                totalParam++;
                BlimsMasterItem m = this.specTitik.efektif(masterTest.get(x.getTestCode()), x);
                Double min = m != null ? m.getNum1() : null;
                Double max = m != null ? m.getNum2() : null;
                Double v = parseNum(x.getResult());
                if (v != null && ((min != null && v < min) || (max != null && v > max))) {
                    off++;
                }
            }
            offPerSample.put(s.getId(), Integer.valueOf(off));
            totalOff += off;
        }
        model.addAttribute("rpOffPerSample", offPerSample);
        model.addAttribute("rpOffSpec", Integer.valueOf(totalOff));
        model.addAttribute("rpParameter", Integer.valueOf(totalParam));
        model.addAttribute("rpBelumTerbit", Integer.valueOf(belumTerbit));

        /* ---- Hasil analis untuk sample terpilih ----
           Sebelum ini layar ini berhenti di daftar: angka hasilnya baru terlihat
           dengan membuka CoA atau mengunduh CSV. Jadi orang yang memutuskan
           "boleh diterbitkan atau belum" tidak bisa melihat apa yang akan ia
           terbitkan.

           Sample terpilih dibatasi pada DAFTAR YANG SEDANG TAMPIL. Menerima id
           apa pun dari query string berarti layar Reporting bisa dipakai
           membaca hasil sample yang tersaring keluar -- termasuk yang belum
           disetujui. */
        Long selId = null;
        for (BlimsSample s : daftar) {
            if (selected != null && selected.equals(s.getId())) {
                selId = s.getId();
                break;
            }
        }
        if (selId == null) {
            selId = daftar.isEmpty() ? null : daftar.get(0).getId();
        }
        model.addAttribute("selectedId", selId);
        BlimsSample sampleTerpilih = selId != null ? this.svc.sample(selId) : null;
        model.addAttribute("selectedSample", sampleTerpilih);

        List<BlimsSampleTest> paramLap = selId != null
                ? this.svc.testsOf(selId) : Collections.<BlimsSampleTest>emptyList();
        java.time.format.DateTimeFormatter fmtLap =
                java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        List<Map<String, Object>> hasilLap = new ArrayList<>();
        for (BlimsSampleTest x : paramLap) {
            BlimsMasterItem m = this.specTitik.efektif(masterTest.get(x.getTestCode()), x);
            Double min = m != null ? m.getNum1() : null;
            Double max = m != null ? m.getNum2() : null;
            Double v = parseNum(x.getResult());
            String spec = "";
            if (min != null && max != null) {
                spec = fmtNum(min) + " \u2013 " + fmtNum(max);
            } else if (min != null) {
                spec = "\u2265 " + fmtNum(min);
            } else if (max != null) {
                spec = "\u2264 " + fmtNum(max);
            }
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("kode", n(x.getTestCode()));
            r.put("nama", m != null && m.getName() != null ? m.getName() : n(x.getDescription()));
            r.put("metode", n(x.getMetodeUji()));
            r.put("alat", n(x.getInstrument()));
            r.put("satuan", m != null && m.getC4() != null && !m.getC4().trim().isEmpty()
                    ? m.getC4() : n(x.getResultUnits()));
            r.put("spec", spec);
            r.put("nilai", n(x.getResult()));
            r.put("off", Boolean.valueOf(v != null
                    && ((min != null && v < min) || (max != null && v > max))));
            r.put("status", n(x.getStatus()));
            r.put("catatan", n(x.getRemark()));
            /* SIAPA dan KAPAN. Inilah yang membuat angka bisa dipertanggung-
               jawabkan waktu laporan sudah keluar dan ada yang mempertanyakan. */
            r.put("diisiOleh", n(x.getEnteredBy()));
            r.put("diisiPada", x.getEnteredAt() == null ? "" : fmtLap.format(x.getEnteredAt()));
            r.put("divalidasiOleh", n(x.getValidatedBy()));
            r.put("divalidasiPada", x.getValidatedAt() == null ? "" : fmtLap.format(x.getValidatedAt()));
            hasilLap.add(r);
        }
        model.addAttribute("hasilLaporan", hasilLap);
        /* Komposisi GC ikut, dengan penyusun yang SAMA seperti Result Entry dan
           Validation -- supaya angka di laporan bisa ditelusuri ke injeksi yang
           menghasilkannya, bukan cuma muncul sebagai satu baris rata-rata. */
        this.tambahGrupKomposisi(model, selId, paramLap);
        return "blims/reporting";
    }

    /**
     * Nilai terpilih dan daftar pilihan Plant/Unit/Sub Unit (R-45).
     *
     * <p>Semua key selalu di-put walau kosong. Atribut yang kadang ada kadang
     * tidak membuat Thymeleaf jatuh ke ReflectivePropertyAccessor dan melempar
     * EL1008E di tengah render, bukan memberi nilai kosong.
     */
    private void addFilterLaporan(Model model, String plant, String unit, String subUnit) {
        model.addAttribute("fPlant", plant);
        model.addAttribute("fUnit", unit);
        model.addAttribute("fSubUnit", subUnit);
        model.addAttribute("plantList", this.svc.nilaiSampleUnik("plant"));
        model.addAttribute("unitList", this.svc.nilaiSampleUnik("unitName"));
        model.addAttribute("subUnitList", this.svc.nilaiSampleUnik("subUnit"));
    }

    /**
     * Ekspor hasil uji ke CSV, memakai penyaring yang sedang aktif (R-45,
     * "report bisa diekspor CSV/Excel, filter tanggal/plant/unit/sub unit").
     *
     * <p>SATU BARIS PER PARAMETER, bukan per sample. Laporan rutin dibaca
     * per parameter ("semua Iron di Boiler Water bulan lalu"), dan satu baris
     * per sample memaksa orang membongkarnya sendiri di Excel.
     */
    @GetMapping(value={"/laboratory/reporting/export"})
    public ResponseEntity<byte[]> exportLaporan(@RequestParam(required=false) String sampleCode,
                                                @RequestParam(required=false) String substance,
                                                @RequestParam(required=false) String plant,
                                                @RequestParam(required=false) String unit,
                                                @RequestParam(required=false) String subUnit,
                                                @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
                                                @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to) {
        List<BlimsSample> samples = this.svc.findSamplesLaporan(sampleCode, substance,
                STATUS_LAPORAN, from, to, plant, unit, subUnit);
        List<BlimsMasterItem> testMasters = this.svc.masters("TEST");

        StringBuilder b = new StringBuilder();
        /* "sep=," adalah petunjuk yang dibaca Excel dan LibreOffice sebelum
           membaca isinya. Tanpa itu, Excel dengan setelan wilayah Indonesia
           memakai titik-koma sebagai pemisah daftar dan seluruh baris mendarat
           di satu kolom. Berkasnya tetap CSV biasa buat pembaca lain, cuma
           dengan satu baris pertama yang aneh. */
        b.append("sep=,\n");
        b.append("Sample Code,No. RLS,Substance,Plant,Unit,Sub Unit,Wujud,Tanggal Sampling,")
         .append("Status Sample,Parameter,Deskripsi,Metode Uji,Instrumen,Nilai,Tanda,Satuan,")
         .append("Batas Spesifikasi,Di Luar Spesifikasi,Diisi Oleh,Waktu Diisi,")
         .append("Divalidasi Oleh,Waktu Validasi,Disetujui Oleh,Waktu Approval\n");

        for (BlimsSample s : samples) {
            for (BlimsSampleTest x : this.svc.testsOf(s.getId())) {
                BlimsMasterItem tm = this.specTitik.efektif(testMasters.stream()
                        .filter(m -> Objects.equals(m.getCode(), x.getTestCode())).findFirst().orElse(null), x);
                Double min = tm != null ? tm.getNum1() : null;
                Double max = tm != null ? tm.getNum2() : null;
                String spec = "";
                if (min != null && max != null) {
                    spec = fmtNum(min) + " - " + fmtNum(max);
                } else if (min != null) {
                    spec = ">= " + fmtNum(min);
                } else if (max != null) {
                    spec = "<= " + fmtNum(max);
                }
                Double v = parseNum(x.getResult());
                boolean off = v != null && ((min != null && v < min) || (max != null && v > max));
                String satuan = tm != null && tm.getC4() != null && !tm.getC4().trim().isEmpty()
                        ? tm.getC4() : n(x.getResultUnits());

                csv(b, s.getSampleCode()); csv(b, s.getBatchCode()); csv(b, s.getSubstanceCode());
                csv(b, s.getPlant()); csv(b, s.getUnitName()); csv(b, s.getSubUnit());
                csv(b, s.getSampleType());
                csv(b, s.getDateOfSampling() == null ? "" : s.getDateOfSampling().toString());
                csv(b, s.getStatus());
                csv(b, x.getTestCode()); csv(b, x.getDescription()); csv(b, x.getMetodeUji());
                csv(b, x.getInstrument()); csv(b, x.getResult()); csv(b, x.getRemark()); csv(b, satuan);
                csv(b, spec);
                /* Kosong, bukan "tidak": parameter yang belum ada nilainya atau
                   yang batasnya belum diisi Lab BUKAN parameter yang di dalam
                   spesifikasi, dan menulis "tidak" di situ adalah kesimpulan
                   yang tidak pernah dihitung siapa pun. */
                csv(b, v == null || spec.isEmpty() ? "" : (off ? "YA" : "tidak"));
                csv(b, x.getEnteredBy());
                csv(b, x.getEnteredAt() == null ? "" : x.getEnteredAt().toString());
                csv(b, x.getValidatedBy());
                csv(b, x.getValidatedAt() == null ? "" : x.getValidatedAt().toString());
                csv(b, s.getApprovedBy());
                csvAkhir(b, s.getApprovedAt() == null ? "" : s.getApprovedAt().toString());
            }
        }

        String nama = "blims-hasil-uji-" + LocalDate.now() + ".csv";
        /* BOM UTF-8 supaya Excel tidak membaca "µS/cm" jadi "ÂµS/cm". */
        byte[] isi;
        try {
            byte[] teks = b.toString().getBytes("UTF-8");
            isi = new byte[teks.length + 3];
            isi[0] = (byte) 0xEF; isi[1] = (byte) 0xBB; isi[2] = (byte) 0xBF;
            System.arraycopy(teks, 0, isi, 3, teks.length);
        }
        catch (java.io.UnsupportedEncodingException e) {
            isi = b.toString().getBytes();
        }
        return ((ResponseEntity.BodyBuilder)ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=" + nama))
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8")).body(isi);
    }

    /** Satu sel CSV plus koma pemisah. */
    private static void csv(StringBuilder b, String nilai) {
        b.append(selCsv(nilai)).append(',');
    }

    /** Sel CSV terakhir pada baris: diakhiri newline, bukan koma. */
    private static void csvAkhir(StringBuilder b, String nilai) {
        b.append(selCsv(nilai)).append('\n');
    }

    /**
     * Mengutip satu sel CSV.
     *
     * <p>Deskripsi parameter dan catatan analis memang boleh berisi koma, tanda
     * kutip, dan ganti baris. Tanpa pengutipan, satu koma di dalam deskripsi
     * menggeser SELURUH kolom di sebelah kanannya satu langkah -- dan berkasnya
     * tetap terbuka di Excel, cuma isinya salah.
     */
    static String selCsv(String nilai) {
        if (nilai == null) {
            return "";
        }
        String v = nilai.replace("\r\n", " ").replace("\n", " ").replace("\r", " ");
        if (v.indexOf(',') < 0 && v.indexOf('"') < 0) {
            return v;
        }
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }

    @GetMapping(value={"/laboratory/reporting/coa/{sampleId}"})
    public String coa(@PathVariable Long sampleId, Model model) {
        BlimsSample s = this.svc.sample(sampleId);
        model.addAttribute("sample", s);
        model.addAttribute("tests", this.svc.testsOf(sampleId));
        this.svc.markReported(sampleId);
        return "blims/coa";
    }

    @GetMapping(value={"/laboratory/lab-management"})
    public String labManagement(@RequestParam(defaultValue="samples") String tab, @RequestParam(required=false) String jenis, @RequestParam(required=false) String sampleCode, @RequestParam(required=false) String substance, @RequestParam(required=false) String status, @RequestParam(required=false) String lotNumber, @RequestParam(required=false) String batchCode, @RequestParam(required=false) Long selected, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to, Model model) {
        model.addAttribute("active", "lab-management");
        model.addAttribute("tab", tab);
        this.addMasters(model);
        this.addFilters(model, sampleCode, substance, lotNumber, from, to, jenis);
        model.addAttribute("statusFilter", status);
        model.addAttribute("batchCode", batchCode);
        model.addAttribute("allStatuses", MENU_STATUSES);
        List<BlimsSample> samples = BlimsController.saringJenis(
                this.svc.findSamples(sampleCode, substance, status, null, lotNumber, from, to, batchCode), jenis);
        model.addAttribute("samples", samples);
        Long sel = selected != null ? selected : (samples.isEmpty() ? null : samples.get(0).getId());
        model.addAttribute("selectedId", sel);
        model.addAttribute("associatedTests", sel != null ? this.svc.testsOf(sel) : Collections.emptyList());
        model.addAttribute("runs", this.svc.runsheets());
        return "blims/lab-management";
    }

    @PostMapping(value={"/laboratory/lab-management/delete/{id}"})
    public String deleteSample(@PathVariable Long id, RedirectAttributes ra) {
        this.svc.deleteSample(id);
        ra.addFlashAttribute("flash", "Sample deleted");
        return "redirect:/laboratory/lab-management";
    }

    @GetMapping(value={"/laboratory/lab-management/export"})
    public ResponseEntity<String> exportSamples() {
        /* Nilainya dikutip lewat selCsv. Sebelumnya dirangkai dengan
           String.join(",") apa adanya, jadi satu koma di dalam Lot Number atau
           Site menggeser seluruh kolom di kanannya -- berkasnya tetap terbuka,
           cuma isinya salah, dan itu tidak kelihatan sampai ada yang memakainya. */
        String csv = this.svc.findSamples(null, null, null, null, null, null, null, null).stream().map(s -> String.join((CharSequence)",", selCsv(s.getSampleCode()), selCsv(s.getSubstanceCode()), selCsv(s.getSubmitterCode()), selCsv(s.getStatus()), s.getDueDate() != null ? s.getDueDate().toString() : "", selCsv(s.getLotNumber()), selCsv(s.getSource()), selCsv(s.getBatchCode()), selCsv(s.getSite()))).collect(Collectors.joining("\n", "SampleCode,Substance,Submitter,Status,DueDate,LotNumber,Source,Batch,Site\n", "\n"));
        return ((ResponseEntity.BodyBuilder)ResponseEntity.ok().header("Content-Disposition", "attachment; filename=blims-samples.csv")).contentType(MediaType.parseMediaType("text/csv")).body(csv);
    }

    /**
     * Trending Data (remake 16-10, permintaan Lab): engineer men-trend SATU
     * parameter rutin di sample point tertentu, mis. pH di Inlet Filter.
     * Saringan bertingkat Jenis Sampel > Unit > Sub Unit > Parameter dari
     * Master Parameter (titik c8=MP); data dari {@code /laboratory/api/trend-titik}.
     * Panel trend lama (blims/trend + blims-trend.js) tetap dipakai Your Own Dashboard.
     */
    @GetMapping(value={"/laboratory/trending"})
    public String trending(Model model) {
        model.addAttribute("active", "trending");
        model.addAttribute("titikTrend", this.titikTrendList());
        return "blims/trending";
    }

    /** Sample point Master Parameter (c8=MP) + parameternya, untuk saringan Trending & Your Own Dashboard. */
    java.util.List<java.util.Map<String, Object>> titikTrendList() {
        java.util.Map<String, String> namaTest = new java.util.HashMap<>();
        for (BlimsMasterItem t : this.svc.masters("TEST")) {
            if (t.getCode() != null) namaTest.put(t.getCode(), t.getName() == null ? t.getCode() : t.getName());
        }
        java.util.List<java.util.Map<String, Object>> titik = new java.util.ArrayList<>();
        for (BlimsMasterItem s : this.svc.masters("SUBSTANCE")) {
            if (!BlimsParamAdminController.TANDA_MP.equals(s.getC8()) || "Inactive".equalsIgnoreCase(s.getStatus())) continue;
            java.util.List<String[]> param = new java.util.ArrayList<>();
            for (String c : BlimsController.xlSplitCsv(s.getC2())) param.add(new String[]{c, namaTest.getOrDefault(c, c)});
            java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("code", s.getCode());
            m.put("type", s.getC1() == null ? "" : s.getC1());
            m.put("plant", s.getC3() == null ? "" : s.getC3());
            m.put("train", s.getC7() == null ? "" : s.getC7());
            m.put("unit", s.getC4() == null ? "" : s.getC4());
            m.put("sub", s.getC5() == null || s.getC5().trim().isEmpty() ? (s.getName() == null ? s.getCode() : s.getName()) : s.getC5());
            m.put("param", param);
            titik.add(m);
        }
        titik.sort(java.util.Comparator.comparing((java.util.Map<String, Object> m) -> String.valueOf(m.get("sub")), String.CASE_INSENSITIVE_ORDER));
        return titik;
    }

    /** Data Trending Data: satu parameter di satu/lebih sample point. Waktu = tanggal + jam sampling. */
    @GetMapping(value={"/laboratory/api/trend-titik"})
    @ResponseBody
    public java.util.Map<String, Object> apiTrendTitik(@RequestParam(required=false) String titik,
                                                       @RequestParam(required=false) String param,
                                                       @RequestParam(required=false) String from,
                                                       @RequestParam(required=false) String to) {
        java.util.Set<String> pts = new java.util.HashSet<>(BlimsController.xlSplitCsv(titik));
        java.util.Map<String, Object> out = new java.util.LinkedHashMap<>();
        java.util.List<java.util.Map<String, Object>> rows = new java.util.ArrayList<>();
        out.put("rows", rows);
        if (pts.isEmpty() || param == null || param.trim().isEmpty()) return out;
        LocalDate fromD = from == null || from.trim().isEmpty() ? null : LocalDate.parse(from);
        LocalDate toD = to == null || to.trim().isEmpty() ? null : LocalDate.parse(to);
        java.util.List<Long> ids = new java.util.ArrayList<>();
        java.util.Map<Long, BlimsSample> peta = new java.util.HashMap<>();
        for (BlimsSample s : this.svc.findSamples(null, null, null, null, null, fromD, toD, null)) {
            if (s.getSubstanceCode() != null && pts.contains(s.getSubstanceCode())) { ids.add(s.getId()); peta.put(s.getId(), s); }
        }
        if (!ids.isEmpty()) {
            for (java.util.Map.Entry<Long, List<BlimsSampleTest>> e : this.svc.testsOfSamples(ids).entrySet()) {
                BlimsSample s = peta.get(e.getKey());
                for (BlimsSampleTest t : e.getValue()) {
                    if (!param.equals(t.getTestCode())) continue;
                    Double v = BlimsController.xlTrendNum(t.getResult());
                    if (v == null) continue;
                    LocalDate d = s.getDateOfSampling() != null ? s.getDateOfSampling()
                            : (t.getEnteredAt() != null ? t.getEnteredAt().toLocalDate() : null);
                    if (d == null) continue;
                    String jam = s.getTimeSampled() != null && s.getTimeSampled().trim().matches("\\d{1,2}:\\d{2}.*")
                            ? s.getTimeSampled().trim().substring(0, s.getTimeSampled().trim().indexOf(':') + 3) : "00:00";
                    if (jam.length() == 4) jam = "0" + jam;
                    java.util.Map<String, Object> r = new java.util.LinkedHashMap<>();
                    r.put("d", d + "T" + jam);
                    r.put("v", v);
                    r.put("s", s.getKodeTampil());
                    r.put("p", s.getSubstanceCode());
                    r.put("st", t.getStatus());
                    r.put("id", s.getId());
                    rows.add(r);
                }
            }
        }
        rows.sort(java.util.Comparator.comparing(a -> (String) a.get("d")));
        /* spesifikasi per titik (SPSPEC) atau umum (TEST) + satuan */
        BlimsMasterItem tm = null;
        for (BlimsMasterItem m : this.svc.masters("TEST")) if (param.equals(m.getCode())) { tm = m; break; }
        java.util.Map<String, Object> spec = new java.util.LinkedHashMap<>();
        for (String p : pts) {
            BlimsMasterItem e = this.specTitik.efektif(tm, p);
            if (e != null && (e.getNum1() != null || e.getNum2() != null)) {
                java.util.Map<String, Object> mm = new java.util.HashMap<>();
                mm.put("min", e.getNum1());
                mm.put("max", e.getNum2());
                spec.put(p, mm);
            }
        }
        out.put("spec", spec);
        out.put("unit", tm == null || tm.getC4() == null ? "" : tm.getC4());
        out.put("nama", tm == null || tm.getName() == null ? param : tm.getName());
        return out;
    }

    private java.util.List<String> trendTestCodes() {
        return this.svc.allTests().stream().map(BlimsSampleTest::getTestCode)
                .filter(c -> c != null && !c.trim().isEmpty()).distinct().sorted().collect(Collectors.toList());
    }

    private java.util.List<String> trendSampleCodes() {
        return this.svc.allTests().stream().filter(t -> t.getSample() != null)
                .map(t -> t.getSample().getSampleCode())
                .filter(c -> c != null && !c.trim().isEmpty()).distinct().sorted().collect(Collectors.toList());
    }

    private static java.util.List<String> xlSplitCsv(String v) {
        if (v == null || v.trim().isEmpty()) return java.util.Collections.emptyList();
        return java.util.Arrays.stream(v.split(",")).map(String::trim)
                .filter(x -> !x.isEmpty()).collect(Collectors.toList());
    }

    private static Double xlTrendNum(String v) {
        if (v == null) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("-?\\d+(?:[.,]\\d+)?").matcher(v.trim());
        if (!m.find()) return null;
        try {
            return Double.valueOf(m.group().replace(",", "."));
        } catch (Exception e) {
            return null;
        }
    }

    @GetMapping(value={"/laboratory/api/trend"})
    @ResponseBody
    public java.util.Map<String, Object> apiTrend(@RequestParam(required=false) String tests,
                                                  @RequestParam(required=false) String samples,
                                                  @RequestParam(required=false) String from,
                                                  @RequestParam(required=false) String to) {
        java.util.List<String> tf = BlimsController.xlSplitCsv(tests);
        java.util.List<String> sf = BlimsController.xlSplitCsv(samples);
        LocalDate fromD = from == null || from.trim().isEmpty() ? null : LocalDate.parse(from);
        LocalDate toD = to == null || to.trim().isEmpty() ? null : LocalDate.parse(to);
        java.util.List<java.util.Map<String, Object>> rows = new java.util.ArrayList<>();
        for (BlimsSampleTest t : this.svc.allTests()) {
            if (t.getSample() == null) continue;
            String tc = t.getTestCode();
            String sc = t.getSample().getSampleCode();
            if (tc == null || sc == null) continue;
            if (!tf.isEmpty() && !tf.contains(tc)) continue;
            /* 16-10: entri berawalan "@" = sample point (Your Own Dashboard per Sub Unit) */
            if (!sf.isEmpty() && !sf.contains(sc) && !sf.contains("@" + t.getSample().getSubstanceCode())) continue;
            Double v = BlimsController.xlTrendNum(t.getResult());
            if (v == null) continue;
            LocalDate d = t.getSample().getDateOfSampling();
            if (d == null && t.getEnteredAt() != null) d = t.getEnteredAt().toLocalDate();
            if (d == null) continue;
            if (fromD != null && d.isBefore(fromD)) continue;
            if (toD != null && d.isAfter(toD)) continue;
            java.util.Map<String, Object> r = new java.util.LinkedHashMap<>();
            r.put("t", tc);
            r.put("s", sc);
            r.put("v", v);
            r.put("u", t.getResultUnits() == null ? "" : t.getResultUnits());
            r.put("d", d.toString());
            rows.add(r);
        }
        rows.sort(java.util.Comparator.comparing(a -> (String)a.get("d")));
        java.util.Map<String, Object> out = new java.util.LinkedHashMap<>();
        out.put("rows", rows);
        return out;
    }

    // ==== XL_OWNDASH_BEGIN (jangan hapus marker ini) ====
    private static final int XL_MAX_DASH = 3;

    private String xlUser(Principal p) {
        return p != null && p.getName() != null && !p.getName().trim().isEmpty() ? p.getName() : "admin";
    }

    private java.util.List<BlimsMasterItem> xlMyDash(String u) {
        return this.svc.masters("DASHBOARD").stream()
                .filter(d -> u.equals(d.getC1())).collect(Collectors.toList());
    }

    private java.util.List<BlimsMasterItem> xlSharesTo(String u, String st) {
        return this.svc.masters("DASHSHARE").stream()
                .filter(x -> u.equals(x.getC1()) && st.equals(x.getStatus()))
                .collect(Collectors.toList());
    }

    private java.util.List<BlimsMasterItem> xlReceived(String u) {
        java.util.List<BlimsMasterItem> out = new java.util.ArrayList<>();
        for (BlimsMasterItem x : this.xlSharesTo(u, "Approved")) {
            BlimsMasterItem d = this.svc.master(x.getParentId());
            if (d != null) out.add(d);
        }
        return out;
    }

    /* 3 slot tab: milik sendiri + hasil sharing, urut id, sisanya null (slot kosong) */
    private java.util.List<BlimsMasterItem> xlSlots(String u) {
        java.util.List<BlimsMasterItem> all = new java.util.ArrayList<>(this.xlMyDash(u));
        all.addAll(this.xlReceived(u));
        all.sort(java.util.Comparator.comparing(BlimsMasterItem::getId));
        java.util.List<BlimsMasterItem> slots = new java.util.ArrayList<>();
        for (int i = 0; i < XL_MAX_DASH; ++i) {
            slots.add(i < all.size() ? all.get(i) : null);
        }
        return slots;
    }

    private int xlSlotOf(String u, Long dashId) {
        java.util.List<BlimsMasterItem> slots = this.xlSlots(u);
        for (int i = 0; i < slots.size(); ++i) {
            if (slots.get(i) != null && java.util.Objects.equals(slots.get(i).getId(), dashId)) return i + 1;
        }
        return 1;
    }

    /* ---- geometri grid: c6 = "x,y,w,h" (x/y kosong = Gridstack yang menaruh otomatis) ---- */
    private static Integer[] xlGeom(String c6) {
        Integer[] g = new Integer[]{null, null, 6, 4};
        if (c6 == null || c6.trim().isEmpty()) return g;
        String[] p = c6.split(",", -1);
        for (int i = 0; i < 4 && i < p.length; ++i) {
            String v = p[i].trim();
            if (v.isEmpty()) continue;
            try { g[i] = Integer.valueOf(v); } catch (Exception e) { }
        }
        if (g[2] == null || g[2] < 1) g[2] = 6;
        if (g[3] == null || g[3] < 1) g[3] = 4;
        return g;
    }

    private static int xlDefW(String t) {
        if ("kpi".equals(t) || "gauge".equals(t)) return 3;
        if ("pie".equals(t) || "doughnut".equals(t)) return 4;
        return 6;
    }

    private static int xlDefH(String t) {
        if ("kpi".equals(t)) return 2;
        if ("gauge".equals(t)) return 3;
        return 4;
    }

    private static String xlOptsJson(String legend, String labels, String unit, String agg, String xmode) {
        return "{\"legend\":" + (legend != null) + ",\"labels\":" + (labels != null)
                + ",\"unit\":" + (unit != null)
                + ",\"agg\":\"" + (agg == null || agg.trim().isEmpty() ? "avg" : agg) + "\""
                + ",\"x\":\"" + (xmode == null || xmode.trim().isEmpty() ? "date" : xmode) + "\"}";
    }

    /* widget -> Map supaya template bisa membaca koordinat grid */
    private java.util.List<java.util.Map<String, Object>> xlWidgetViews(Long dashId) {
        java.util.List<java.util.Map<String, Object>> out = new java.util.ArrayList<>();
        for (BlimsMasterItem x : this.svc.children("DASHWIDGET", dashId)) {
            java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("id", x.getId());
            m.put("name", x.getName());
            m.put("c1", x.getC1());
            m.put("c2", x.getC2());
            m.put("c3", x.getC3());
            m.put("c4", x.getC4());
            m.put("c5", x.getC5());
            m.put("description", x.getDescription() == null || x.getDescription().trim().isEmpty()
                    ? "{}" : x.getDescription());
            Integer[] g = BlimsController.xlGeom(x.getC6());
            m.put("gx", g[0]);
            m.put("gy", g[1]);
            m.put("gw", g[2]);
            m.put("gh", g[3]);
            out.add(m);
        }
        return out;
    }

    /* kuota = dashboard yang BENAR-BENAR ada (sharing yatim tidak dihitung) */
    private int xlQuota(String u) {
        return this.xlMyDash(u).size() + this.xlReceived(u).size();
    }

    /* buang baris sharing yang dashboard-nya sudah dihapus, biar tidak jadi hantu */
    private void xlCleanShares() {
        for (BlimsMasterItem x : this.svc.masters("DASHSHARE")) {
            if (x.getParentId() == null || this.svc.master(x.getParentId()) == null) {
                this.svc.deleteMaster(x.getId());
            }
        }
    }

    private boolean xlCanView(BlimsMasterItem d, String u) {
        if (d == null) return false;
        if (u.equals(d.getC1())) return true;
        return this.svc.masters("DASHSHARE").stream().anyMatch(x -> u.equals(x.getC1())
                && "Approved".equals(x.getStatus())
                && java.util.Objects.equals(x.getParentId(), d.getId()));
    }

    @GetMapping(value={"/laboratory/my-dashboard"})
    public String myDash(@RequestParam(required=false) Integer slot, Model model, Principal principal) {
        String u = this.xlUser(principal);
        this.xlCleanShares();
        java.util.List<BlimsMasterItem> mine = this.xlMyDash(u);
        java.util.List<BlimsMasterItem> received = this.xlReceived(u);
        java.util.List<BlimsMasterItem> slots = this.xlSlots(u);
        int sl = slot == null || slot < 1 ? 1 : (slot > XL_MAX_DASH ? XL_MAX_DASH : slot);
        BlimsMasterItem sel = slots.get(sl - 1);

        java.util.List<java.util.Map<String, Object>> widgets = sel == null
                ? new java.util.ArrayList<>() : this.xlWidgetViews(sel.getId());

        java.util.List<BlimsMasterItem> incoming = this.svc.masters("DASHSHARE").stream()
                .filter(x -> u.equals(x.getC2()) && "Pending".equals(x.getStatus()))
                .collect(Collectors.toList());
        java.util.List<BlimsMasterItem> outgoing = this.svc.masters("DASHSHARE").stream()
                .filter(x -> u.equals(x.getC1()) && "Pending".equals(x.getStatus()))
                .collect(Collectors.toList());
        java.util.List<Long> known = new java.util.ArrayList<>();
        for (BlimsMasterItem d : mine) known.add(d.getId());
        for (BlimsMasterItem d : received) known.add(d.getId());
        for (BlimsMasterItem x : outgoing) known.add(x.getParentId());
        java.util.List<BlimsMasterItem> others = this.svc.masters("DASHBOARD").stream()
                .filter(d -> !u.equals(d.getC1()) && !known.contains(d.getId()))
                .collect(Collectors.toList());

        model.addAttribute("active", "my-dashboard");
        model.addAttribute("me", u);
        model.addAttribute("slot", sl);
        model.addAttribute("slots", slots);
        model.addAttribute("sel", sel);
        model.addAttribute("owner", sel != null && u.equals(sel.getC1()));
        model.addAttribute("widgets", widgets);
        java.util.List<java.util.Map<String, Object>> titikDash = this.titikTrendList();
        model.addAttribute("titikTrend", titikDash);
        /* 16-10: kartu "Parameter Tersedia" = parameter Master Parameter {kode, nama}, urut nama */
        java.util.LinkedHashMap<String, String> paramDash = new java.util.LinkedHashMap<>();
        for (java.util.Map<String, Object> m : titikDash) {
            for (Object o : (java.util.List<?>) m.get("param")) {
                String[] p = (String[]) o;
                paramDash.putIfAbsent(p[0], p[1]);
            }
        }
        java.util.List<String[]> daftarParamDash = new java.util.ArrayList<>();
        for (java.util.Map.Entry<String, String> e : paramDash.entrySet()) daftarParamDash.add(new String[]{e.getKey(), e.getValue()});
        daftarParamDash.sort((a, b) -> a[1].compareToIgnoreCase(b[1]));
        model.addAttribute("paramDash", daftarParamDash);
        model.addAttribute("mine", mine);
        model.addAttribute("received", received);
        model.addAttribute("incoming", incoming);
        model.addAttribute("outgoing", outgoing);
        model.addAttribute("others", others);
        model.addAttribute("quota", this.xlQuota(u));
        model.addAttribute("maxDash", XL_MAX_DASH);
        model.addAttribute("testCodes", this.trendTestCodes());
        model.addAttribute("sampleCodes", this.trendSampleCodes());
        return "blims/my-dashboard";
    }

    /* link lama -> arahkan ke tab slot yang sesuai */
    @GetMapping(value={"/laboratory/my-dashboard/view/{id}"})
    public String dashView(@PathVariable Long id, Principal principal, RedirectAttributes ra) {
        String u = this.xlUser(principal);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"DASHBOARD".equals(d.getModule()) || !this.xlCanView(d, u)) {
            ra.addFlashAttribute("flashError", "Anda belum punya akses ke dashboard tersebut.");
            return "redirect:/laboratory/my-dashboard";
        }
        return "redirect:/laboratory/my-dashboard?slot=" + this.xlSlotOf(u, id);
    }

    @PostMapping(value={"/laboratory/my-dashboard/create"})
    public String dashCreate(@RequestParam(required=false) String title, Principal principal, RedirectAttributes ra) {
        String u = this.xlUser(principal);
        if (this.xlQuota(u) >= XL_MAX_DASH) {
            ra.addFlashAttribute("flashError", "Kuota penuh: maksimal " + XL_MAX_DASH + " dashboard (termasuk hasil sharing).");
            return "redirect:/laboratory/my-dashboard";
        }
        BlimsMasterItem d = new BlimsMasterItem();
        d.setModule("DASHBOARD");
        d.setName(title == null || title.trim().isEmpty() ? "Dashboard Saya" : title.trim());
        d.setC1(u);
        d.setStatus("Active");
        this.svc.save(d);
        ra.addFlashAttribute("flash", "Dashboard berhasil dibuat.");
        return "redirect:/laboratory/my-dashboard?slot=" + this.xlSlotOf(u, d.getId());
    }

    @PostMapping(value={"/laboratory/my-dashboard/delete/{id}"})
    public String dashDelete(@PathVariable Long id, Principal principal, RedirectAttributes ra) {
        String u = this.xlUser(principal);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !u.equals(d.getC1())) {
            ra.addFlashAttribute("flashError", "Tidak diizinkan.");
            return "redirect:/laboratory/my-dashboard";
        }
        for (BlimsMasterItem x : this.svc.children("DASHWIDGET", id)) this.svc.deleteMaster(x.getId());
        for (BlimsMasterItem x : this.svc.masters("DASHSHARE")) {
            if (java.util.Objects.equals(x.getParentId(), id)) this.svc.deleteMaster(x.getId());
        }
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("flash", "Dashboard dihapus. Slot kembali kosong.");
        return "redirect:/laboratory/my-dashboard";
    }

    @PostMapping(value={"/laboratory/my-dashboard/widget/add/{id}"})
    public String widgetAdd(@PathVariable Long id, @RequestParam(required=false) String type,
                            @RequestParam(required=false) String title, @RequestParam(required=false) String tests,
                            @RequestParam(required=false) String samples, @RequestParam(required=false) String from,
                            @RequestParam(required=false) String to, @RequestParam(required=false) String xmode,
                            @RequestParam(required=false) String agg, @RequestParam(required=false) String legend,
                            @RequestParam(required=false) String labels, @RequestParam(required=false) String unit,
                            @RequestParam(required=false) Integer gx, @RequestParam(required=false) Integer gy,
                            @RequestParam(required=false) Integer gw, @RequestParam(required=false) Integer gh,
                            Principal principal, RedirectAttributes ra) {
        String u = this.xlUser(principal);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !u.equals(d.getC1())) {
            ra.addFlashAttribute("flashError", "Hanya pemilik dashboard yang dapat menambah visualisasi.");
            return "redirect:/laboratory/my-dashboard";
        }
        String t = type == null || type.trim().isEmpty() ? "line" : type.trim();
        String tc = BlimsController.emptyToNull(tests);
        BlimsMasterItem x = new BlimsMasterItem();
        x.setModule("DASHWIDGET");
        x.setParentId(id);
        x.setName(title == null || title.trim().isEmpty()
                ? (tc == null ? "Visualisasi" : tc.replace(",", ", ")) : title.trim());
        x.setC1(t);
        x.setC2(tc);
        x.setC3(BlimsController.emptyToNull(samples));
        x.setC4(BlimsController.emptyToNull(from));
        x.setC5(BlimsController.emptyToNull(to));
        int W = gw != null && gw > 0 ? gw : BlimsController.xlDefW(t);
        int H = gh != null && gh > 0 ? gh : BlimsController.xlDefH(t);
        x.setC6((gx == null ? "" : String.valueOf(gx)) + "," + (gy == null ? "" : String.valueOf(gy))
                + "," + W + "," + H);
        x.setDescription(BlimsController.xlOptsJson(legend, labels, unit, agg, xmode));
        x.setOrderNo(this.svc.children("DASHWIDGET", id).size());
        this.svc.save(x);
        ra.addFlashAttribute("flash", "Visualisasi ditambahkan.");
        return "redirect:/laboratory/my-dashboard?slot=" + this.xlSlotOf(u, id);
    }

    @PostMapping(value={"/laboratory/my-dashboard/widget/update/{wid}"})
    public String widgetUpdate(@PathVariable Long wid, @RequestParam(required=false) String type,
                               @RequestParam(required=false) String title, @RequestParam(required=false) String tests,
                               @RequestParam(required=false) String samples, @RequestParam(required=false) String from,
                               @RequestParam(required=false) String to, @RequestParam(required=false) String xmode,
                               @RequestParam(required=false) String agg, @RequestParam(required=false) String legend,
                               @RequestParam(required=false) String labels, @RequestParam(required=false) String unit,
                               Principal principal, RedirectAttributes ra) {
        String u = this.xlUser(principal);
        BlimsMasterItem x = this.svc.master(wid);
        if (x == null || x.getParentId() == null || !"DASHWIDGET".equals(x.getModule())) {
            return "redirect:/laboratory/my-dashboard";
        }
        BlimsMasterItem d = this.svc.master(x.getParentId());
        if (d == null || !u.equals(d.getC1())) {
            ra.addFlashAttribute("flashError", "Tidak diizinkan.");
            return "redirect:/laboratory/my-dashboard";
        }
        String tc = BlimsController.emptyToNull(tests);
        if (title != null && !title.trim().isEmpty()) {
            x.setName(title.trim());
        } else if (tc != null) {
            x.setName(tc.replace(",", ", "));
        }
        if (type != null && !type.trim().isEmpty()) x.setC1(type.trim());
        x.setC2(tc);
        x.setC3(BlimsController.emptyToNull(samples));
        x.setC4(BlimsController.emptyToNull(from));
        x.setC5(BlimsController.emptyToNull(to));
        x.setDescription(BlimsController.xlOptsJson(legend, labels, unit, agg, xmode));
        this.svc.save(x);
        ra.addFlashAttribute("flash", "Visualisasi diperbarui.");
        return "redirect:/laboratory/my-dashboard?slot=" + this.xlSlotOf(u, d.getId());
    }

    /* simpan posisi & ukuran grid (auto-save dari browser) */
    @PostMapping(value={"/laboratory/my-dashboard/layout/{id}"})
    @ResponseBody
    public String dashLayout(@PathVariable Long id, @RequestParam String layout, Principal principal) {
        String u = this.xlUser(principal);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !u.equals(d.getC1())) return "denied";
        try {
            com.fasterxml.jackson.databind.JsonNode arr =
                    new com.fasterxml.jackson.databind.ObjectMapper().readTree(layout);
            for (com.fasterxml.jackson.databind.JsonNode n : arr) {
                BlimsMasterItem x = this.svc.master(n.get("id").asLong());
                if (x == null || !"DASHWIDGET".equals(x.getModule())
                        || !java.util.Objects.equals(x.getParentId(), id)) continue;
                x.setC6(n.get("x").asInt() + "," + n.get("y").asInt() + ","
                        + n.get("w").asInt() + "," + n.get("h").asInt());
                this.svc.save(x);
            }
        } catch (Exception e) {
            return "error: " + e.getMessage();
        }
        return "ok";
    }

    @PostMapping(value={"/laboratory/my-dashboard/widget/delete/{wid}"})
    public String widgetDelete(@PathVariable Long wid, Principal principal, RedirectAttributes ra) {
        String u = this.xlUser(principal);
        BlimsMasterItem x = this.svc.master(wid);
        if (x == null || x.getParentId() == null) return "redirect:/laboratory/my-dashboard";
        BlimsMasterItem d = this.svc.master(x.getParentId());
        if (d == null || !u.equals(d.getC1())) {
            ra.addFlashAttribute("flashError", "Tidak diizinkan.");
            return "redirect:/laboratory/my-dashboard";
        }
        Long did = d.getId();
        this.svc.deleteMaster(wid);
        ra.addFlashAttribute("flash", "Widget dihapus.");
        return "redirect:/laboratory/my-dashboard?slot=" + this.xlSlotOf(u, did);
    }

    @PostMapping(value={"/laboratory/my-dashboard/request/{id}"})
    public String dashRequest(@PathVariable Long id, Principal principal, RedirectAttributes ra) {
        String u = this.xlUser(principal);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"DASHBOARD".equals(d.getModule()) || u.equals(d.getC1())) {
            ra.addFlashAttribute("flashError", "Request tidak valid.");
            return "redirect:/laboratory/my-dashboard";
        }
        boolean dup = this.svc.masters("DASHSHARE").stream().anyMatch(x -> u.equals(x.getC1())
                && java.util.Objects.equals(x.getParentId(), id) && !"Rejected".equals(x.getStatus()));
        if (dup) {
            ra.addFlashAttribute("flashError", "Request untuk dashboard ini sudah pernah dikirim.");
            return "redirect:/laboratory/my-dashboard";
        }
        if (this.xlQuota(u) >= XL_MAX_DASH) {
            ra.addFlashAttribute("flashError", "Kuota Anda penuh: maksimal " + XL_MAX_DASH + " dashboard.");
            return "redirect:/laboratory/my-dashboard";
        }
        BlimsMasterItem x = new BlimsMasterItem();
        x.setModule("DASHSHARE");
        x.setParentId(id);
        x.setName(d.getName());
        x.setC1(u);
        x.setC2(d.getC1());
        x.setStatus("Pending");
        this.svc.save(x);
        ra.addFlashAttribute("flash", "Request access dikirim ke " + d.getC1() + ".");
        return "redirect:/laboratory/my-dashboard";
    }

    @PostMapping(value={"/laboratory/my-dashboard/approve/{sid}"})
    public String dashApprove(@PathVariable Long sid, Principal principal, RedirectAttributes ra) {
        String u = this.xlUser(principal);
        BlimsMasterItem x = this.svc.master(sid);
        if (x == null || !"DASHSHARE".equals(x.getModule()) || !u.equals(x.getC2())) {
            ra.addFlashAttribute("flashError", "Tidak diizinkan.");
            return "redirect:/laboratory/my-dashboard";
        }
        if (this.xlQuota(x.getC1()) >= XL_MAX_DASH) {
            ra.addFlashAttribute("flashError", "Kuota " + x.getC1() + " sudah penuh (maks " + XL_MAX_DASH + " dashboard). Request belum dapat disetujui.");
            return "redirect:/laboratory/my-dashboard";
        }
        x.setStatus("Approved");
        this.svc.save(x);
        ra.addFlashAttribute("flash", "Akses disetujui untuk " + x.getC1() + ".");
        return "redirect:/laboratory/my-dashboard";
    }

    @PostMapping(value={"/laboratory/my-dashboard/reject/{sid}"})
    public String dashReject(@PathVariable Long sid, Principal principal, RedirectAttributes ra) {
        String u = this.xlUser(principal);
        BlimsMasterItem x = this.svc.master(sid);
        if (x == null || !"DASHSHARE".equals(x.getModule()) || !u.equals(x.getC2())) {
            ra.addFlashAttribute("flashError", "Tidak diizinkan.");
            return "redirect:/laboratory/my-dashboard";
        }
        x.setStatus("Rejected");
        this.svc.save(x);
        ra.addFlashAttribute("flash", "Request ditolak.");
        return "redirect:/laboratory/my-dashboard";
    }

    // ==== XL_OWNDASH_END ====

    @GetMapping(value={"/laboratory/contact-person"})
    public String contactPerson(Model model) {
        model.addAttribute("active", "contact-person");
        model.addAttribute("contacts", this.svc.masters("CONTACT"));
        return "blims/contact-person";
    }

    @GetMapping(value={"/laboratory/lab-layout"})
    public String labLayout(Model model) {
        model.addAttribute("active", "lab-layout");
        return "blims/lab-layout";
    }

    @GetMapping(value={"/laboratory/maintenance/{section}"})
    public String maintenance(@PathVariable String section, @RequestParam(required=false) String tab, @RequestParam(required=false) Long selected, Model model) {
        model.addAttribute("active", "maintenance-" + section);
        model.addAttribute("section", section);
        model.addAttribute("tab", tab);
        model.addAttribute("selected", selected);
        switch (section) {
            case "general": {
                model.addAttribute("tab", tab == null ? "tests" : tab);
                model.addAttribute("tests", this.svc.masters("TEST"));
                model.addAttribute("instruments", this.svc.masters("INSTRUMENT"));
                model.addAttribute("substances", this.svc.masters("SUBSTANCE"));
                model.addAttribute("submitters", this.svc.masters("SUBMITTER"));
                model.addAttribute("testSuites", this.svc.masters("TESTSUITE"));
                this.tambahJadwalRutin(model);
                this.tambahPetaParameter(model);
                break;
            }
            case "locations": {
                model.addAttribute("tab", tab == null ? "locations" : tab);
                model.addAttribute("locations", this.svc.masters("LOCATION"));
                model.addAttribute("sampleTypes", this.svc.masters("SAMPLETYPE"));
                model.addAttribute("containers", this.svc.masters("CONTAINER"));
                break;
            }
            case "inventory": {
                model.addAttribute("tab", tab == null ? "suppliers" : tab);
                model.addAttribute("suppliers", this.svc.masters("SUPPLIER"));
                model.addAttribute("materials", this.svc.masters("MATERIAL"));
                break;
            }
            case "staff": {
                model.addAttribute("tab", tab == null ? "resources" : tab);
                model.addAttribute("resources", this.svc.masters("RESOURCE"));
                break;
            }
            case "workflows": {
                model.addAttribute("tab", tab == null ? "templates" : tab);
                List<BlimsMasterItem> wfs = this.svc.masters("WORKFLOW");
                model.addAttribute("workflows", wfs);
                Long sel = selected != null ? selected : (wfs.isEmpty() ? null : wfs.get(0).getId());
                model.addAttribute("selected", sel);
                model.addAttribute("steps", sel != null ? this.svc.children("WFSTEP", sel) : Collections.emptyList());
                break;
            }
            case "subcontracting": {
                model.addAttribute("tab", tab == null ? "subcontractors" : tab);
                model.addAttribute("subcontractors", this.svc.masters("SUBCONTRACTOR"));
                break;
            }
            case "web-portal": {
                model.addAttribute("tab", tab == null ? "test-assignment" : tab);
                model.addAttribute("assignments", this.svc.masters("TESTASSIGN"));
                model.addAttribute("substances", this.svc.masters("SUBSTANCE"));
                break;
            }
            case "plating": {
                model.addAttribute("tab", tab == null ? "plate-templates" : tab);
                model.addAttribute("plates", this.svc.masters("PLATE"));
                break;
            }
            case "quoting": {
                model.addAttribute("tab", tab == null ? "price-list" : tab);
                model.addAttribute("priceLists", this.svc.masters("PRICELIST"));
                break;
            }
            case "technical": {
                model.addAttribute("tab", tab == null ? "statuses" : tab);
                model.addAttribute("statuses", this.svc.masters("STATUSDEF"));
                break;
            }
            default: {
                return "redirect:/laboratory/maintenance/general";
            }
        }
        return "blims/maintenance-" + section;
    }

    /* ==================================================================
       JADWAL RUTIN WET LAB  (Gelombang C, 21 Agu 2026)

       Sumbernya formulir jadwal Wet Lab (Parameter.jpeg): sample point mana,
       parameter apa, hari dan shift ke berapa. Disimpan sebagai master biasa
       modul ROUTINE_SCHED supaya admin lab bisa mengubahnya sendiri (R-08) --
       satu baris per pasangan (sample point, parameter), dengan pola hari/shift
       sebagai teks. Alasan bentuknya begitu ditulis di BlimsRoutineSchedule.

       Layarnya memakai kisi centang 7 hari x 3 shift, BUKAN kotak teks pola:
       syaratnya lab bisa mengubah jadwal tanpa memanggil IT, dan itu tidak
       tercapai kalau orang harus hafal menulis "*:M;SELASA:P".
       ================================================================== */

    /** Baris jadwal + daftar pasangan yang belum punya jadwal, untuk layar admin. */
    private void tambahJadwalRutin(Model model) {
        Map<String, String> namaSub = new LinkedHashMap<>();
        for (BlimsMasterItem m : this.svc.masters("SUBSTANCE")) {
            namaSub.put(m.getCode(), m.getName());
        }
        Map<String, String> namaTest = new LinkedHashMap<>();
        Map<String, String> satuanTest = new LinkedHashMap<>();
        for (BlimsMasterItem m : this.svc.masters("TEST")) {
            namaTest.put(m.getCode(), m.getName());
            satuanTest.put(m.getCode(), m.getC4());
        }

        List<Map<String, Object>> baris = new ArrayList<>();
        for (BlimsMasterItem m : this.jadwal.semua()) {
            String sub = m.getC1() == null ? "" : m.getC1();
            String par = m.getC2() == null ? "" : m.getC2();
            /* Semua key SELALU di-put, termasuk yang kosong -- Map yang key-nya
               kadang ada kadang tidak membuat SpEL jatuh ke reflective access
               dan melempar EL1008E di tengah render. */
            Map<String, Object> b = new LinkedHashMap<>();
            b.put("id", m.getId());
            b.put("kode", m.getCode() == null ? "" : m.getCode());
            b.put("substance", sub);
            b.put("substanceNama", namaSub.containsKey(sub) ? namaSub.get(sub) : "(sample point sudah tidak ada)");
            b.put("parameter", par);
            b.put("parameterNama", namaTest.containsKey(par) ? namaTest.get(par) : "(parameter sudah tidak ada)");
            b.put("satuan", satuanTest.get(par) == null ? "" : satuanTest.get(par));
            b.put("pola", m.getC3() == null ? "" : m.getC3());
            b.put("polaBaca", BlimsRoutineSchedule.bacaPola(m.getC3()));
            b.put("status", m.getStatus() == null ? "" : m.getStatus());
            b.put("perluKonfirmasi", "Perlu Konfirmasi".equalsIgnoreCase(m.getStatus()) ? "ya" : "tidak");
            /* Kisi hari x shift dirender di server, bukan dihitung JS: kalau
               dihitung di browser, tabel jadwal jadi kosong di halaman cetak dan
               di mesin yang JS-nya gagal jalan. */
            Map<String, String> kisi = new LinkedHashMap<>();
            for (String hari : BlimsRoutineSchedule.HARI) {
                for (String shift : BlimsRoutineSchedule.SHIFT) {
                    kisi.put(hari + ":" + shift,
                            BlimsRoutineSchedule.cocok(m.getC3(), hari, shift) ? "ya" : "tidak");
                }
            }
            b.put("kisi", kisi);
            baris.add(b);
        }

        List<Map<String, String>> belum = new ArrayList<>();
        for (String[] p : this.jadwal.belumPunyaJadwal()) {
            Map<String, String> b = new LinkedHashMap<>();
            b.put("substance", p[0]);
            b.put("substanceNama", p[1] == null ? "" : p[1]);
            b.put("parameter", p[2]);
            b.put("parameterNama", namaTest.containsKey(p[2]) ? namaTest.get(p[2]) : "");
            belum.add(b);
        }

        model.addAttribute("jadwalRutin", baris);
        model.addAttribute("jadwalBelum", belum);
        model.addAttribute("jadwalHari", BlimsRoutineSchedule.HARI);
        model.addAttribute("jadwalShift", BlimsRoutineSchedule.SHIFT);
    }

    /* ==================================================================
       METODE UJI & ALAT PER PARAMETER  (R-17, R-18 - Gelombang F)

       Daftar metodenya diambil dari QMS_METODE (177 dokumen TKI/TKPA milik
       client), bukan daftar baru: metode uji adalah dokumen mutu terkendali,
       dan dua daftar terpisah pasti berbeda isinya suatu saat nanti.

       Pemetaannya dibiarkan KOSONG waktu dipasang -- lihat BlimsParamMapping.
       ================================================================== */

    private void tambahPetaParameter(Model model) {
        List<Map<String, Object>> baris = new ArrayList<>();
        for (BlimsMasterItem t : this.svc.masters("TEST")) {
            if ("Inactive".equalsIgnoreCase(t.getStatus())) {
                continue;
            }
            boolean adaMetode = this.petaParam.metodeDipetakan(t.getCode());
            boolean adaAlat = this.petaParam.alatDipetakan(t.getCode());
            List<String> metode = new ArrayList<>();
            if (adaMetode) {
                for (BlimsMasterItem m : this.petaParam.metodeUntuk(t.getCode())) {
                    metode.add(m.getCode());
                }
            }
            List<String> alat = new ArrayList<>();
            if (adaAlat) {
                for (BlimsMasterItem m : this.petaParam.alatUntuk(t.getCode())) {
                    alat.add(m.getCode());
                }
            }
            Map<String, Object> b = new LinkedHashMap<>();
            b.put("kode", t.getCode());
            b.put("nama", t.getName() == null ? t.getCode() : t.getName());
            b.put("satuan", t.getC4() == null ? "" : t.getC4());
            b.put("metode", metode);
            b.put("alat", alat);
            b.put("metodeDipetakan", adaMetode ? "ya" : "tidak");
            b.put("alatDipetakan", adaAlat ? "ya" : "tidak");
            baris.add(b);
        }
        model.addAttribute("petaParam", baris);
        model.addAttribute("daftarMetode", this.svc.masters(BlimsParamMapping.MODUL_SUMBER_METODE));
        model.addAttribute("petaMetodeTerpetakan",
                Integer.valueOf(this.petaParam.jumlahParameterTerpetakan(BlimsParamMapping.MODUL_METODE)));
        model.addAttribute("petaAlatTerpetakan",
                Integer.valueOf(this.petaParam.jumlahParameterTerpetakan(BlimsParamMapping.MODUL_ALAT)));
    }

    /** Mengganti daftar metode uji / alat yang sah untuk satu parameter. */
    @PostMapping(value={"/laboratory/param-mapping/save"})
    public String simpanPetaParameter(@RequestParam String parameter,
                                      @RequestParam(required=false) List<String> metode,
                                      @RequestParam(required=false) List<String> alat,
                                      RedirectAttributes ra) {
        String balik = "redirect:/laboratory/maintenance/general?tab=param-mapping";
        String par = parameter == null ? "" : parameter.trim();
        if (par.isEmpty()) {
            ra.addFlashAttribute("flashError", "Parameter belum dipilih.");
            return balik;
        }
        int nMetode = this.petaParam.ganti(BlimsParamMapping.MODUL_METODE, par, metode);
        int nAlat = this.petaParam.ganti(BlimsParamMapping.MODUL_ALAT, par, alat);
        ra.addFlashAttribute("flash", "Pemetaan " + par + " disimpan: "
                + (nMetode == 0 ? "metode dikosongkan (semua metode boleh dipakai)" : nMetode + " metode")
                + ", "
                + (nAlat == 0 ? "alat dikosongkan (semua alat boleh dipakai)" : nAlat + " alat")
                + ".");
        return balik;
    }

    /**
     * Menyimpan satu baris jadwal rutin.
     *
     * <p>Menerima dua bentuk masukan: {@code hs} (centangan kisi, satu entri per
     * hari+shift) dari layar admin, atau {@code pola} langsung untuk pengisian
     * massal. Kalau {@code hs} ada, itu yang menang -- layar adalah sumber
     * kebenaran bagi orang yang sedang menatapnya.
     */
    @PostMapping(value={"/laboratory/routine-schedule/save"})
    public String simpanJadwalRutin(@RequestParam String substance,
                                    @RequestParam String parameter,
                                    @RequestParam(required=false) List<String> hs,
                                    @RequestParam(required=false) String pola,
                                    @RequestParam(required=false) String status,
                                    @RequestParam(required=false) Integer orderNo,
                                    RedirectAttributes ra) {
        String balik = "redirect:/laboratory/maintenance/general?tab=routine-schedule";
        String sub = substance == null ? "" : substance.trim();
        String par = parameter == null ? "" : parameter.trim();
        if (sub.isEmpty() || par.isEmpty()) {
            ra.addFlashAttribute("flashError", "Sample point dan parameter wajib diisi.");
            return balik;
        }

        String polaBaku = hs != null && !hs.isEmpty()
                ? BlimsRoutineSchedule.polaDariGrid(hs)
                : BlimsRoutineSchedule.rapikanPola(pola);
        if (polaBaku == null) {
            ra.addFlashAttribute("flashError",
                    "Belum ada hari/shift yang dicentang, jadi jadwalnya tidak disimpan. "
                    + "Baris tanpa jadwal sama saja dengan parameter yang tidak pernah muncul di Register.");
            return balik;
        }

        /* Satu pasangan hanya boleh punya satu baris. Kalau tidak, dua jadwal
           yang bertentangan bisa hidup berdampingan tanpa ada yang tahu mana
           yang dipakai. */
        String kode = BlimsRoutineSchedule.kunci(sub, par);
        BlimsMasterItem m = null;
        for (BlimsMasterItem x : this.jadwal.semua()) {
            if (kode.equalsIgnoreCase(x.getCode())) {
                m = x;
                break;
            }
        }
        boolean baru = m == null;
        if (baru) {
            m = new BlimsMasterItem();
            m.setModule(BlimsRoutineSchedule.MODUL);
            m.setOrderNo(orderNo != null ? orderNo : this.jadwal.semua().size() + 1);
        } else if (orderNo != null) {
            m.setOrderNo(orderNo);
        }
        m.setCode(kode);
        m.setC1(sub);
        m.setC2(par);
        m.setC3(polaBaku);
        /* name SELALU diturunkan dari pola, tidak pernah diketik orang -- supaya
           tulisan yang dibaca manusia tidak bisa melenceng dari jadwal aslinya. */
        m.setName(BlimsRoutineSchedule.bacaPola(polaBaku));
        m.setStatus(status == null || status.trim().isEmpty() ? "Active" : status.trim());
        this.svc.save(m);

        ra.addFlashAttribute("flash", (baru ? "Jadwal ditambahkan: " : "Jadwal diperbarui: ")
                + sub + " / " + par + " - " + BlimsRoutineSchedule.bacaPola(polaBaku));
        return balik;
    }

    /** Menghapus satu baris jadwal rutin. Yang dihapus ditulis di pesannya. */
    @PostMapping(value={"/laboratory/routine-schedule/delete"})
    public String hapusJadwalRutin(@RequestParam Long id, RedirectAttributes ra) {
        BlimsMasterItem m = this.svc.master(id);
        if (m == null || !BlimsRoutineSchedule.MODUL.equals(m.getModule())) {
            /* Penjagaan modul disengaja: endpoint ini hanya boleh menghapus baris
               jadwal. Tanpa itu, satu id nyasar bisa menghapus parameter atau
               sample point lewat layar jadwal. */
            ra.addFlashAttribute("flashError", "Baris jadwal itu tidak ada (atau bukan baris jadwal).");
            return "redirect:/laboratory/maintenance/general?tab=routine-schedule";
        }
        String keterangan = m.getC1() + " / " + m.getC2() + " - " + BlimsRoutineSchedule.bacaPola(m.getC3());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("flash", "Jadwal dihapus: " + keterangan);
        return "redirect:/laboratory/maintenance/general?tab=routine-schedule";
    }

    /* Sample point (SUBSTANCE), parameter (TEST) dan spesifikasi per titik
       (SPSPEC) didaftarkan TERPUSAT di Administration > Master Parameter, khusus
       admin (permintaan Lab 13 Okt 2026). Endpoint master generik ini menolaknya
       -- termasuk mengganti module baris lama lewat id -- supaya tidak ada jalan
       pintas dari layar lain. */
    static final String PESAN_TERPUSAT = "Sample point & parameter kini didaftarkan terpusat di "
            + "Administration > Master Parameter (khusus admin).";

    static boolean masterTerpusat(String module) {
        String x = module == null ? "" : module.trim();
        return "SUBSTANCE".equalsIgnoreCase(x) || "TEST".equalsIgnoreCase(x)
                || BlimsSpecTitik.MOD.equalsIgnoreCase(x) || BlimsService.MOD_KODE_SAMPEL.equalsIgnoreCase(x);
    }

    @PostMapping(value={"/laboratory/master/save"})
    public String saveMaster(@RequestParam String module, @RequestParam(required=false) Long id, @RequestParam(required=false) String code, @RequestParam(required=false) String name, @RequestParam(required=false) String description, @RequestParam(required=false) String c1, @RequestParam(required=false) String c2, @RequestParam(required=false) String c3, @RequestParam(required=false) String c4, @RequestParam(required=false) String c5, @RequestParam(required=false) String c6, @RequestParam(required=false) Double num1, @RequestParam(required=false) Double num2, @RequestParam(required=false) Long parentId, @RequestParam(required=false) Integer orderNo, @RequestParam(required=false) String status, @RequestParam String back, RedirectAttributes ra) {
        BlimsMasterItem m;
        BlimsMasterItem blimsMasterItem = m = id != null ? this.svc.master(id) : new BlimsMasterItem();
        if (masterTerpusat(module) || (m != null && masterTerpusat(m.getModule()))) {
            ra.addFlashAttribute("flashError", PESAN_TERPUSAT);
            return "redirect:" + back;
        }
        if (m == null) {
            m = new BlimsMasterItem();
        }
        m.setModule(module);
        if (code != null) {
            m.setCode(code);
        }
        if (name != null) {
            m.setName(name);
        }
        if (description != null) {
            m.setDescription(description);
        }
        if (c1 != null) {
            m.setC1(BlimsController.emptyToNull(c1));
        }
        if (c2 != null) {
            m.setC2(BlimsController.emptyToNull(c2));
        }
        if (c3 != null) {
            m.setC3(BlimsController.emptyToNull(c3));
        }
        if (c4 != null) {
            m.setC4(BlimsController.emptyToNull(c4));
        }
        if (c5 != null) {
            m.setC5(BlimsController.emptyToNull(c5));
        }
        if (c6 != null) {
            m.setC6(BlimsController.emptyToNull(c6));
        }
        if (num1 != null) {
            m.setNum1(num1);
        }
        if (num2 != null) {
            m.setNum2(num2);
        }
        if (parentId != null) {
            m.setParentId(parentId);
        }
        if (orderNo != null) {
            m.setOrderNo(orderNo);
        }
        if (status != null && !status.trim().isEmpty()) {
            m.setStatus(status);
        }
        this.svc.save(m);
        ra.addFlashAttribute("flash", (id == null ? "Added" : "Updated") + " successfully");
        return "redirect:" + back;
    }

    @PostMapping(value={"/laboratory/master/delete/{id}"})
    public String deleteMaster(@PathVariable Long id, @RequestParam String back, RedirectAttributes ra) {
        BlimsMasterItem lama = this.svc.master(id);
        if (lama != null && masterTerpusat(lama.getModule())) {
            ra.addFlashAttribute("flashError", PESAN_TERPUSAT);
            return "redirect:" + back;
        }
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("flash", "Deleted successfully");
        return "redirect:" + back;
    }

    @GetMapping(value={"/laboratory/configuration"})
    public String configuration(@RequestParam(defaultValue="counters") String tab, Model model) {
        model.addAttribute("active", "configuration");
        model.addAttribute("tab", tab);
        model.addAttribute("counters", this.svc.masters("COUNTER"));
        model.addAttribute("lists", this.svc.masters("LISTDEF"));
        return "blims/configuration";
    }

    /**
     * Landing rute induk /laboratory/access.
     * Mengarahkan ke menu akses pertama (Change System) agar tidak 404.
     */
    @GetMapping(value = {"/laboratory/access", "/laboratory/access/"})
    public String accessIndex() {
        return "redirect:/laboratory/access/change-system";
    }

    @GetMapping(value={"/laboratory/access/password"})
    public String password(Model model) {
        model.addAttribute("active", "access-password");
        return "blims/access-password";
    }

    /* Halaman akun bersama, netral terhadap module manapun (perbaikan bug: "My
       Account" dari module lain sebelumnya selalu membawa masuk ke Laboratory
       Data karena memakai shell Lab Data). Semua data personal diambil
       langsung dari baris User yang login -- tidak ada yang dikarang. */
    @GetMapping(value={"/account"})
    public String account(Model model, Principal principal) {
        Optional<User> u = principal == null ? Optional.empty() : this.userRepository.findByUsername(principal.getName());
        model.addAttribute("u", u.orElse(null));
        return "blims/account";
    }

    @PostMapping(value={"/account/password"})
    public String accountChangePassword(@RequestParam String currentPassword, @RequestParam String newPassword,
                                        @RequestParam String confirmPassword, Principal principal, RedirectAttributes ra) {
        if (principal == null) {
            return "redirect:/account";
        }
        Optional<User> u = this.userRepository.findByUsername(principal.getName());
        if (!u.isPresent() || !this.passwordEncoder.matches(currentPassword, u.get().getPassword())) {
            ra.addFlashAttribute("err", "Kata sandi saat ini salah.");
        } else if (!newPassword.equals(confirmPassword)) {
            ra.addFlashAttribute("err", "Konfirmasi kata sandi baru tidak cocok.");
        } else {
            u.get().setPassword(this.passwordEncoder.encode(newPassword));
            this.userRepository.save(u.get());
            ra.addFlashAttribute("msg", "Kata sandi berhasil diubah.");
        }
        return "redirect:/account";
    }

    @PostMapping(value={"/laboratory/access/password"})
    public String changePassword(@RequestParam String currentPassword, @RequestParam String newPassword, @RequestParam String confirmPassword, Principal principal, RedirectAttributes ra) {
        if (principal == null) {
            return "redirect:/laboratory/access/password";
        }
        Optional<User> u = this.userRepository.findByUsername(principal.getName());
        if (!u.isPresent() || !this.passwordEncoder.matches(currentPassword, u.get().getPassword())) {
            ra.addFlashAttribute("flashError", "Current password is incorrect");
        } else if (!newPassword.equals(confirmPassword)) {
            ra.addFlashAttribute("flashError", "New passwords do not match");
        } else {
            u.get().setPassword(this.passwordEncoder.encode(newPassword));
            this.userRepository.save(u.get());
            ra.addFlashAttribute("flash", "Password modified successfully");
        }
        return "redirect:/laboratory/access/password";
    }

    @GetMapping(value={"/laboratory/access/change-system"})
    public String changeSystem(Model model) {
        model.addAttribute("active", "access-system");
        model.addAttribute("sites", this.svc.masters("SITE"));
        return "blims/access-system";
    }

    // Pastikan master Source Location (SITE) terisi 4 nilai standar bila masih kosong.
    private void ensureSites() {
        if (this.svc.masters("SITE").isEmpty()) {
            String[] names = new String[]{"Process Train", "Utilities", "Storage, Loading & Marine", "Others"};
            int i = 1;
            for (String n : names) {
                BlimsMasterItem m = new BlimsMasterItem();
                m.setModule("SITE");
                m.setName(n);
                m.setOrderNo(Integer.valueOf(i++));
                this.svc.save(m);
            }
        }
    }

    /* ==================================================================
       PEKERJAAN SAYA  (client 26 Agu 2026)

       Dashboard sebelumnya cuma menampilkan angka SELURUH lab: total sampel,
       yang sedang diproses, yang lewat batas waktu. Berguna untuk manajer,
       tidak menjawab pertanyaan pertama seorang analis waktu membuka aplikasi:
       "hari ini bagian saya apa, dan sudah sampai mana?"

       Analis melihat sample yang DITUGASKAN kepadanya; supervisor, manajer, dan
       admin melihat seluruhnya berikut rinciannya per analis. Pembedanya peran,
       bukan tombol -- supaya tidak ada yang perlu diingat untuk menyalakannya.
       ================================================================== */
    private void tambahPekerjaanSaya(Model model, Principal principal) {
        boolean semua = BlimsController.bolehSetujuAtasan();
        String saya = this.namaSaya(principal);

        /* Tahap yang masih jadi pekerjaan lab. Sample yang sudah "Approved" atau
           "Reported" tidak lagi menunggu siapa pun, jadi tidak ikut. */
        List<BlimsSample> aktif = this.svc.findSamples(null, null, null,
                Arrays.asList("Approved by Superior", "Received", "Prepared", "Tested", "Validated"),
                null, null, null, null);

        List<Map<String, Object>> baris = new ArrayList<>();
        int nMenunggu = 0, nPreparation = 0, nHasil = 0, nValidasi = 0;
        java.util.Map<String, int[]> perAnalis = new LinkedHashMap<>();

        for (BlimsSample s : aktif) {
            String analis = s.getAnalyst() == null ? "" : s.getAnalyst().trim();
            boolean punyaSaya = !analis.isEmpty() && saya != null && analis.equalsIgnoreCase(saya);
            if (!semua && !punyaSaya) {
                continue;
            }

            /* Kolom "sudah sampai mana" dihitung dari parameternya, bukan dari
               status sample: status cuma bilang tahapnya, sementara yang ingin
               diketahui analis adalah berapa dari sekian parameter yang sudah
               ia isi. */
            List<BlimsSampleTest> tests = this.svc.testsOf(s.getId());
            int total = tests.size();
            int terisi = 0;
            for (BlimsSampleTest x : tests) {
                if (x.getResult() != null && !x.getResult().trim().isEmpty()) {
                    terisi++;
                }
            }

            String st = s.getStatus();
            String tahap;
            if ("Approved by Superior".equals(st))      { tahap = "Menunggu diterima lab"; nMenunggu++; }
            else if ("Received".equals(st))             { tahap = "Preparation";           nPreparation++; }
            else if ("Prepared".equals(st))             { tahap = "Result Entry";          nHasil++; }
            else                                        { tahap = "Menunggu validasi";     nValidasi++; }

            Map<String, Object> b = new LinkedHashMap<>();
            b.put("id", s.getId());
            b.put("kode", n(s.getSampleCode()));
            b.put("substance", n(s.getSubstanceCode()));
            b.put("status", n(s.getStatus()));
            b.put("tahap", tahap);
            b.put("analis", analis.isEmpty() ? "" : analis);
            b.put("total", Integer.valueOf(total));
            b.put("terisi", Integer.valueOf(terisi));
            b.put("persen", Integer.valueOf(total == 0 ? 0 : (terisi * 100 / total)));
            b.put("target", s.getTargetCompletionDate() == null ? "" : s.getTargetCompletionDate().toString());
            b.put("milikSaya", Boolean.valueOf(punyaSaya));
            baris.add(b);

            if (semua) {
                String kunci = analis.isEmpty() ? "(belum ditugaskan)" : analis;
                int[] c = perAnalis.get(kunci);
                if (c == null) {
                    c = new int[]{0, 0, 0};
                    perAnalis.put(kunci, c);
                }
                c[0]++;
                c[1] += total;
                c[2] += terisi;
            }
        }

        List<Map<String, Object>> ringkasAnalis = new ArrayList<>();
        for (Map.Entry<String, int[]> e : perAnalis.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("analis", e.getKey());
            m.put("sample", Integer.valueOf(e.getValue()[0]));
            m.put("parameter", Integer.valueOf(e.getValue()[1]));
            m.put("terisi", Integer.valueOf(e.getValue()[2]));
            m.put("persen", Integer.valueOf(e.getValue()[1] == 0 ? 0
                    : (e.getValue()[2] * 100 / e.getValue()[1])));
            ringkasAnalis.add(m);
        }

        /* SEMUA atribut selalu di-put walau kosong. */
        model.addAttribute("kerjaSemua", Boolean.valueOf(semua));
        model.addAttribute("kerjaNama", saya == null ? "" : saya);
        model.addAttribute("kerjaBaris", baris);
        model.addAttribute("kerjaPerAnalis", ringkasAnalis);
        model.addAttribute("kerjaMenunggu", Integer.valueOf(nMenunggu));
        model.addAttribute("kerjaPreparation", Integer.valueOf(nPreparation));
        model.addAttribute("kerjaHasil", Integer.valueOf(nHasil));
        model.addAttribute("kerjaValidasi", Integer.valueOf(nValidasi));
    }

    private void addMasters(Model model) {
        List<BlimsMasterItem> titik = this.svc.masters("SUBSTANCE");
        model.addAttribute("substances", titik);
        model.addAttribute("submitters", this.svc.masters("SUBMITTER"));
        model.addAttribute("sampleTypes", this.svc.masters("SAMPLETYPE"));
        model.addAttribute("containers", this.svc.masters("CONTAINER"));
        model.addAttribute("sites", this.svc.masters("SITE"));
        /* Dropdown Sample Area di Register = nilai yang diisi admin di Master
           Parameter (SUBSTANCE c6), bukan daftar tetap di template (13-10).
           Belum ada satu pun -> pilihan bawaan lama. */
        java.util.TreeSet<String> area = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (BlimsMasterItem s : titik) {
            if (s.getC6() != null && !s.getC6().trim().isEmpty() && !"Inactive".equalsIgnoreCase(s.getStatus())) {
                area.add(s.getC6().trim());
            }
        }
        model.addAttribute("opsiArea", area.isEmpty()
                ? new ArrayList<>(BlimsParamAdminController.AREA_BAWAAN) : new ArrayList<>(area));
        /* Sample point dari Master Parameter (c8 = MP, aktif) untuk dropdown
           bertingkat Register: Sample Type > Sample Area > Plant > Train > Unit >
           Sub Unit (permintaan Lab 14-10). */
        model.addAttribute("titikMaster", titik.stream()
                .filter(s -> BlimsParamAdminController.TANDA_MP.equals(s.getC8())
                        && !"Inactive".equalsIgnoreCase(s.getStatus()))
                .collect(Collectors.toList()));
        /* daftar pilihan: parameter nonaktif disembunyikan. Halaman kelola
           master (/maintenance/general) sengaja TIDAK disaring. */
        model.addAttribute("tests", this.svc.masters("TEST").stream().filter(BlimsParamAdminController::aktif).collect(Collectors.toList()));
        model.addAttribute("locations", this.svc.masters("LOCATION"));
        /* Dipakai pemilih alat per parameter di halaman Preparation. */
        model.addAttribute("instrumentList", this.svc.masters("INSTRUMENT"));
    }

    private void addFilters(Model model, String sampleCode, String substance, String lotNumber, LocalDate from, LocalDate to) {
        this.addFilters(model, sampleCode, substance, lotNumber, from, to, null);
    }

    private void addFilters(Model model, String sampleCode, String substance, String lotNumber, LocalDate from, LocalDate to, String jenis) {
        model.addAttribute("fSampleCode", sampleCode);
        model.addAttribute("fSubstance", substance);
        model.addAttribute("fLotNumber", lotNumber);
        model.addAttribute("fFrom", from != null ? from : LocalDate.now().minusYears(1L));
        model.addAttribute("fTo", to != null ? to : LocalDate.now());
        /* SELALU di-put, walau null: fragment penyaringnya berjalan tanpa syarat,
           dan atribut yang kadang ada kadang tidak adalah cara paling mudah
           membuat halaman gagal render dengan EL1008E. */
        model.addAttribute("fJenis", BlimsController.jenisDipakai(jenis));
    }

    /* ==================================================================
       ROUTINE vs NON-ROUTINE

       "Rutin" BUKAN kolom: ia dibaca dari jatah nomor RLS-nya (1..5000
       non-rutin, 5001 ke atas rutin -- lihat BlimsService.nextRlsNumber).
       Karena itu penyaringnya di sini, bukan di query: menyaringnya di basis
       data berarti lebih dulu menambah kolom, yaitu menambah sumber kebenaran
       KEDUA untuk sesuatu yang sudah tersimpan dan bisa berselisih dengannya.

       Daftar sample satu layar paling banyak ratusan baris, jadi menyaringnya
       di Java tidak menimbulkan masalah yang perlu ditukar dengan itu.
       ================================================================== */

    /** "semua" | "rutin" | "non" -- nilai lain diperlakukan sebagai "semua". */
    static String jenisDipakai(String jenis) {
        if (jenis == null) {
            return "semua";
        }
        String j = jenis.trim().toLowerCase(java.util.Locale.ROOT);
        return "rutin".equals(j) || "non".equals(j) ? j : "semua";
    }

    /**
     * Mengurutkan daftar sample: yang RUTIN lebih dulu, lalu yang non-rutin.
     *
     * <p>Client: <i>"saya ingin anda memisahkan atau membagi Routine sample dan
     * Non-routine sample gitunah di preparation dan seterusnya gitu biar lebih
     * enak pemisahannya"</i>. Penyaring saja tidak cukup: penyaring menuntut
     * orang memilih dulu, sedangkan yang diminta adalah melihat keduanya
     * SEKALIGUS tapi tidak tercampur.
     *
     * <p>Urutannya STABIL - urutan asli di dalam tiap kelompok tidak
     * berubah, jadi pengurutan yang sudah dilakukan query (mis. terbaru dulu)
     * tetap berlaku di dalam kelompoknya.
     */
    static List<BlimsSample> urutRutinDulu(List<BlimsSample> daftar) {
        if (daftar == null || daftar.size() < 2) {
            return daftar;
        }
        List<BlimsSample> rutin = new ArrayList<>();
        List<BlimsSample> non = new ArrayList<>();
        for (BlimsSample s : daftar) {
            (s.isRutin() ? rutin : non).add(s);
        }
        rutin.addAll(non);
        return rutin;
    }

    /** Menyaring daftar sample menurut rutin/non-rutin. "semua" mengembalikan daftar apa adanya. */
    static List<BlimsSample> saringJenis(List<BlimsSample> daftar, String jenis) {
        String j = BlimsController.jenisDipakai(jenis);
        if ("semua".equals(j) || daftar == null || daftar.isEmpty()) {
            /* Tidak menyaring bukan berarti tidak mengelompokkan: "All" justru
               saat kedua jenis muncul bersama, dan di situlah pemisahannya
               paling dibutuhkan. */
            return BlimsController.urutRutinDulu(daftar);
        }
        boolean mauRutin = "rutin".equals(j);
        List<BlimsSample> hasil = new ArrayList<>();
        for (BlimsSample s : daftar) {
            if (s.isRutin() == mauRutin) {
                hasil.add(s);
            }
        }
        return hasil;
    }

    /**
     * Menyandikan satu nilai untuk ditempel di query string redirect.
     *
     * <p>Nama jenis datang dari master, jadi bisa berisi spasi ("Gas Alam") dan
     * di kemudian hari mungkin karakter lain. Tanpa ini, redirect-nya diam-diam
     * terpotong di spasi pertama.
     */
    private static String urlAman(String v) {
        try {
            return java.net.URLEncoder.encode(v, "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) {
            return v;   // UTF-8 selalu ada; cabang ini cuma menyenangkan compiler
        }
    }

    private static String emptyToNull(String v) {
        return v == null || v.trim().isEmpty() ? null : v;
    }

    /** "26/08/2026 09:14" -- cukup untuk dibaca manusia, tanpa detik dan zona. */
    private static String waktuRingkas(LocalDateTime w) {
        return w == null ? "" : w.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }

    private static String n(String v) {
        return v == null ? "" : v.replace(",", " ");
    }

    public BlimsController(BlimsService svc, UserRepository userRepository, PasswordEncoder passwordEncoder, LdapService ldapService, BlimsApprovalMailService approvalMail, BlimsResultImporter importer, BlimsGcReader gcReader, BlimsOnDutyService onDuty, BlimsRoutineSchedule jadwal, BlimsParamMapping petaParam, BlimsSpecTitik specTitik) {
        this.specTitik = specTitik;
        this.svc = svc;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.ldapService = ldapService;
        this.approvalMail = approvalMail;
        this.importer = importer;
        this.gcReader = gcReader;
        this.onDuty = onDuty;
        this.jadwal = jadwal;
        this.petaParam = petaParam;
    }
}

