package com.badak.laboratory.blims;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Daftar Riwayat Hidup Singkat (DRHS) personil laboratorium - revisi #42.
 *
 * <p>Identitas personil TIDAK diduplikasi: pemiliknya tetap MPS_PERSON milik
 * Manpower &amp; Schedule. Yang disimpan di sini hanya isi DRHS-nya.
 *
 * <p>TANPA tabel baru - memakai blims_master_item:
 * <pre>
 *   QMS_DRHS      : parentId=id MPS_PERSON, code=NIP/No. Pegawai, name=Nama,
 *                   c1=Tempat &amp; Tanggal Lahir, c2=Jenis Kelamin, c3=Alamat,
 *                   c4=Telepon/Email, c5=Jabatan, c6=Unit Kerja,
 *                   c7=Tanggal Mulai Bekerja, c8=username LIMS pemilik,
 *                   c9=jejak: "hris=<waktu>;upd=<waktu>;oleh=<username>"
 *                      (bentuk lama "HRIS|<waktu>" tetap terbaca),
 *                   description=Ringkasan Keahlian, status=Active
 *   QMS_DRHSITEM  : parentId=id QMS_DRHS, c1=bagian, name=uraian, c2=mulai,
 *                   c3=selesai, c4=institusi/tempat, c5=keterangan, orderNo
 *   QMS_DRHSAKSES : parentId=id QMS_DRHS, c1=username yang diberi akses,
 *                   name=catatan pemberian akses
 * </pre>
 *
 * <p><b>Hak akses (revisi #42 butir 5).</b> Admin melihat seluruh DRHS. Pekerja
 * lain hanya melihat DRHS-nya sendiri -- kecuali admin memberinya akses lewat
 * QMS_DRHSAKSES. Pencocokan "DRHS-nya sendiri" memakai c8 (username LIMS) lebih
 * dulu, baru jatuh balik ke nomor pegawai dan nama; c8 ada supaya pencocokannya
 * bisa dibuat pasti oleh admin, tidak bergantung kebetulan nama yang sama.
 *
 * <p><b>HRIS.</b> Penarikannya lewat {@link HrisPersonelClient}, yang saat ini
 * masih buntu. Layar tetap berfungsi penuh: DRHS bisa diisi dan disunting manual.
 */
@Controller
public class BlimsQmsDrhsController {

    /** Bagian riwayat pada DRHS, urutannya mengikuti formulir DRHS. */
    static final List<String> BAGIAN = Arrays.asList(
            "Pendidikan", "Pekerjaan", "Pelatihan", "Keahlian");

    private final BlimsService svc;
    private final HrisPersonelClient hris;

    public BlimsQmsDrhsController(BlimsService svc, HrisPersonelClient hris) {
        this.svc = svc;
        this.hris = hris;
    }

    static boolean isAdmin(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private void shell(Model model, Authentication auth) {
        model.addAttribute("menu", BlimsQmsController.menu());
        model.addAttribute("activeCat", "personnel");
        model.addAttribute("isAdmin", isAdmin(auth));
        model.addAttribute("hrisSiap", this.hris.tersedia());
        model.addAttribute("hrisKeterangan", this.hris.keterangan());
    }

    /* ================= data ================= */

    private BlimsMasterItem person(Long id) {
        BlimsMasterItem d = id == null ? null : this.svc.master(id);
        return d != null && "MPS_PERSON".equals(d.getModule()) ? d : null;
    }

    /** DRHS milik seorang personel, atau null kalau belum pernah dibuat. */
    BlimsMasterItem drhs(Long personId) {
        for (BlimsMasterItem d : this.svc.children("QMS_DRHS", personId)) {
            if ("QMS_DRHS".equals(d.getModule())) return d;
        }
        return null;
    }

    private List<BlimsMasterItem> butir(Long drhsId) {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.children("QMS_DRHSITEM", drhsId));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        return l;
    }

    private List<BlimsMasterItem> akses(Long drhsId) {
        return new ArrayList<>(this.svc.children("QMS_DRHSAKSES", drhsId));
    }

    /**
     * Apakah pengguna ini boleh melihat DRHS milik personel tersebut.
     *
     * <p>Admin selalu boleh. Selain itu hanya pemiliknya sendiri, atau siapa pun
     * yang sudah diberi akses oleh admin.
     */
    boolean bolehLihat(BlimsMasterItem person, BlimsMasterItem d, Authentication auth) {
        if (isAdmin(auth)) return true;
        if (auth == null) return false;
        String user = nz(auth.getName());
        if (user.isEmpty()) return false;

        if (d != null) {
            if (user.equalsIgnoreCase(nz(d.getC8()))) return true;
            for (BlimsMasterItem a : akses(d.getId())) {
                if (user.equalsIgnoreCase(nz(a.getC1()))) return true;
            }
        }
        if (person != null) {
            /* jatuh balik: nomor pegawai atau nama, untuk personel yang username
               LIMS-nya belum pernah dipasangkan admin */
            if (user.equalsIgnoreCase(nz(person.getCode()))) return true;
            if (user.equalsIgnoreCase(nz(person.getName()))) return true;
        }
        return false;
    }

    /* ================= 1. Halaman DRHS satu personel ================= */
    @GetMapping({"/qms/drhs/{personId}"})
    public String lihat(@PathVariable Long personId, Model model, Authentication auth,
                        RedirectAttributes ra) {
        BlimsMasterItem person = person(personId);
        if (person == null) return "redirect:/qms/p/biodata";
        BlimsMasterItem d = drhs(personId);
        if (!bolehLihat(person, d, auth)) {
            ra.addFlashAttribute("err", "Anda hanya dapat melihat DRHS milik Anda sendiri. "
                    + "Hubungi Administrator bila memerlukan akses ke data personil lain.");
            return "redirect:/qms/p/biodata";
        }
        shell(model, auth);
        isiModel(model, person, d, auth);
        return "blims/qms-drhs";
    }

    private void isiModel(Model model, BlimsMasterItem person, BlimsMasterItem d,
                          Authentication auth) {
        model.addAttribute("person", person);
        model.addAttribute("d", d);
        model.addAttribute("bagianList", BAGIAN);
        /* revisi42-25sep: jejak dibaca DI SINI, bukan lewat substringAfter di
           template - c9 kini memuat beberapa kunci, dan memotongnya di layar
           akan menampilkan kunci yang salah begitu urutannya berubah. */
        model.addAttribute("hrisTerakhir", waktuHris(d));
        model.addAttribute("updTerakhir", waktuPembaruan(d));
        model.addAttribute("updOleh", pelakuPembaruan(d));
        /* hanya admin yang boleh menyunting DRHS orang lain; pemiliknya sendiri
           boleh memperbarui datanya (revisi #42 butir 2) */
        boolean milikSendiri = auth != null && d != null
                && nz(auth.getName()).equalsIgnoreCase(nz(d.getC8()));
        model.addAttribute("canWrite", isAdmin(auth) || milikSendiri);

        Map<String, List<Map<String, Object>>> grup = new LinkedHashMap<>();
        for (String b : BAGIAN) grup.put(b, new ArrayList<>());
        if (d != null) {
            for (BlimsMasterItem it : butir(d.getId())) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", it.getId());
                m.put("bagian", nz(it.getC1()));
                m.put("uraian", nz(it.getName()));
                m.put("mulai", nz(it.getC2()));
                m.put("selesai", nz(it.getC3()));
                m.put("institusi", nz(it.getC4()));
                m.put("ket", nz(it.getC5()));
                String b = nz(it.getC1());
                grup.computeIfAbsent(BAGIAN.contains(b) ? b : BAGIAN.get(0),
                        k -> new ArrayList<>()).add(m);
            }
        }
        model.addAttribute("grup", grup);

        List<Map<String, Object>> daftarAkses = new ArrayList<>();
        if (d != null) {
            for (BlimsMasterItem a : akses(d.getId())) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", a.getId());
                m.put("user", nz(a.getC1()));
                m.put("catatan", nz(a.getName()));
                daftarAkses.add(m);
            }
        }
        model.addAttribute("daftarAkses", daftarAkses);
    }

    /* ============ 1b. Kumpulan seluruh DRHS - khusus admin ============ */

    /**
     * Daftar DRHS seluruh personel dalam satu tempat.
     *
     * <p>revisi42-25sep: sebelum ini DRHS hanya bisa dibuka satu per satu lewat
     * roster Biodata, sehingga admin tidak punya cara melihat "siapa saja yang
     * sudah mengisi" selain membuka 18 halaman satu-satu.
     *
     * <p><b>Khusus admin, dijaga di sini - bukan di template.</b> Menyembunyikan
     * tautannya saja tidak cukup: alamatnya bisa diketik langsung, dan halaman
     * ini merangkum data pribadi SELURUH personel sekaligus. Karena itu
     * penolakannya terjadi sebelum satu baris pun dibaca.
     */
    @GetMapping({"/qms/p/drhs"})
    public String semua(Model model, Authentication auth, RedirectAttributes ra) {
        if (!isAdmin(auth)) {
            ra.addFlashAttribute("err",
                    "Daftar seluruh DRHS hanya dapat dibuka Administrator.");
            return "redirect:/qms/p/biodata";
        }
        shell(model, auth);

        List<BlimsMasterItem> orang = new ArrayList<>(this.svc.masters("MPS_PERSON"));
        orang.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getName()).toLowerCase()));

        List<Map<String, Object>> baris = new ArrayList<>();
        int terisi = 0;
        for (BlimsMasterItem p : orang) {
            BlimsMasterItem d = drhs(p.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("personId", p.getId());
            m.put("nama", nz(p.getName()));
            m.put("nip", d != null && !nz(d.getCode()).isEmpty() ? nz(d.getCode()) : nz(p.getCode()));
            m.put("jabatan", d != null && !nz(d.getC5()).isEmpty() ? nz(d.getC5()) : nz(p.getC1()));
            m.put("unit", d != null && !nz(d.getC6()).isEmpty() ? nz(d.getC6()) : nz(p.getC5()));
            m.put("pemilik", d == null ? "" : nz(d.getC8()));
            m.put("ada", Boolean.valueOf(d != null));
            m.put("butir", Integer.valueOf(d == null ? 0 : butir(d.getId()).size()));
            m.put("akses", Integer.valueOf(d == null ? 0 : akses(d.getId()).size()));
            m.put("diperbarui", waktuPembaruan(d));
            m.put("oleh", pelakuPembaruan(d));
            if (d != null) {
                terisi++;
            }
            baris.add(m);
        }
        /* Yang paling baru diperbarui di atas - itulah yang dicari admin sesudah
           seseorang menekan Update. Yang belum pernah diisi jatuh ke bawah. */
        baris.sort(Comparator.comparing((Map<String, Object> m) ->
                String.valueOf(m.get("diperbarui"))).reversed());

        model.addAttribute("rows", baris);
        model.addAttribute("jmlPersonel", Integer.valueOf(orang.size()));
        model.addAttribute("jmlTerisi", Integer.valueOf(terisi));
        return "blims/qms-drhs-semua";
    }

    /* ================= 2. Simpan isi DRHS ================= */
    @PostMapping({"/qms/drhs/{personId}/save"})
    public String simpan(@PathVariable Long personId,
                         @RequestParam(required = false) String nip,
                         @RequestParam(required = false) String nama,
                         @RequestParam(required = false) String ttl,
                         @RequestParam(required = false) String kelamin,
                         @RequestParam(required = false) String alamat,
                         @RequestParam(required = false) String kontak,
                         @RequestParam(required = false) String jabatan,
                         @RequestParam(required = false) String unit,
                         @RequestParam(required = false) String mulai,
                         @RequestParam(required = false) String username,
                         @RequestParam(required = false) String ringkasan,
                         Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/drhs/" + personId;
        BlimsMasterItem person = person(personId);
        if (person == null) return "redirect:/qms/p/biodata";
        BlimsMasterItem d = drhs(personId);
        if (!bolehSunting(person, d, auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin mengubah DRHS ini.");
            return back;
        }
        if (d == null) d = baru(person);
        d.setCode(nz(nip));
        d.setName(nz(nama).isEmpty() ? nz(person.getName()) : nz(nama));
        d.setC1(nz(ttl)); d.setC2(nz(kelamin)); d.setC3(nz(alamat)); d.setC4(nz(kontak));
        d.setC5(nz(jabatan)); d.setC6(nz(unit)); d.setC7(nz(mulai));
        /* username pemilik hanya boleh dipasang admin: ia menentukan siapa yang
           berhak membuka data ini */
        if (isAdmin(auth)) d.setC8(nz(username));
        d.setDescription(nz(ringkasan));
        tandaiDiperbarui(d, auth);
        this.svc.save(d);
        ra.addFlashAttribute("msg", "DRHS disimpan.");
        return back;
    }

    /**
     * Mencatat kapan dan oleh siapa DRHS ini terakhir diperbarui.
     *
     * <p>revisi42-25sep: dibutuhkan daftar DRHS milik admin. Tanpa jejak ini
     * daftar itu tidak bisa membedakan DRHS yang baru diisi dari yang sudah lama
     * tidak disentuh - padahal justru "hasil update" yang ingin dilihat admin.
     *
     * <p>Disimpan di {@code c9} bersama jejak tarik HRIS - lihat {@link #jejak}.
     * Menambah kolom pada {@code blims_master_item} berarti migrasi Oracle untuk
     * 16+ modul lain yang ikut memakainya, biaya yang jauh lebih besar daripada
     * satu kolom berisi beberapa kunci.
     */
    private void tandaiDiperbarui(BlimsMasterItem d, Authentication auth) {
        Map<String, String> j = jejak(d);
        j.put("upd", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        j.put("oleh", auth == null ? "" : nz(auth.getName()));
        simpanJejak(d, j);
    }

    /**
     * Isi kolom {@code c9} sebagai pasangan {@code kunci=nilai} dipisah {@code ;}.
     *
     * <p>Kuncinya: {@code hris} (kapan terakhir ditarik dari HRIS), {@code upd}
     * (kapan terakhir disunting), {@code oleh} (siapa penyuntingnya).
     *
     * <p><b>Bentuk lama tetap terbaca.</b> Sebelum 25 Sep 2026 kolom ini diisi
     * {@code "HRIS|<waktu>"} begitu saja, dan baris seperti itu sudah ada di
     * produksi. Tanpa penanganan di bawah, jejak HRIS mereka akan terbaca sebagai
     * kunci yang tidak dikenal lalu hilang dari layar.
     */
    static Map<String, String> jejak(BlimsMasterItem d) {
        Map<String, String> m = new LinkedHashMap<>();
        String raw = d == null ? "" : nz(d.getC9());
        if (raw.isEmpty()) return m;
        if (raw.startsWith("HRIS|")) {
            m.put("hris", raw.substring(5).trim());
            return m;
        }
        for (String bagian : raw.split(";")) {
            int p = bagian.indexOf('=');
            if (p > 0) m.put(bagian.substring(0, p).trim(), bagian.substring(p + 1).trim());
        }
        return m;
    }

    /**
     * Menulis kembali jejak ke {@code c9}.
     *
     * <p>{@code ;} dan {@code =} di dalam nilai diganti spasi: keduanya pemisah,
     * dan username yang kebetulan memuatnya akan memecah jejak jadi kunci palsu.
     */
    private static void simpanJejak(BlimsMasterItem d, Map<String, String> j) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : j.entrySet()) {
            String v = nz(e.getValue());
            if (v.isEmpty()) continue;
            if (sb.length() > 0) sb.append(';');
            sb.append(e.getKey()).append('=').append(v.replace(';', ' ').replace('=', ' '));
        }
        d.setC9(sb.toString());
    }

    /** Waktu pembaruan terakhir, atau kosong bila belum pernah. */
    static String waktuPembaruan(BlimsMasterItem d) {
        return nz(jejak(d).get("upd"));
    }

    /** Pelaku pembaruan terakhir, atau kosong bila belum pernah. */
    static String pelakuPembaruan(BlimsMasterItem d) {
        return nz(jejak(d).get("oleh"));
    }

    /** Waktu penarikan HRIS terakhir, atau kosong bila belum pernah. */
    static String waktuHris(BlimsMasterItem d) {
        return nz(jejak(d).get("hris"));
    }

    private boolean bolehSunting(BlimsMasterItem person, BlimsMasterItem d, Authentication auth) {
        if (isAdmin(auth)) return true;
        if (auth == null || d == null) return false;
        return nz(auth.getName()).equalsIgnoreCase(nz(d.getC8()));
    }

    private BlimsMasterItem baru(BlimsMasterItem person) {
        return BlimsMasterItem.builder()
                .module("QMS_DRHS").parentId(person.getId())
                .code(nz(person.getCode())).name(nz(person.getName()))
                .c5(nz(person.getC1())).c6(nz(person.getC5()))
                .status("Active").build();
    }

    /* ================= 3. Butir riwayat ================= */
    @PostMapping({"/qms/drhs/{personId}/butir"})
    public String simpanButir(@PathVariable Long personId,
                              @RequestParam(required = false) Long itemId,
                              @RequestParam String bagian,
                              @RequestParam String uraian,
                              @RequestParam(required = false) String mulai,
                              @RequestParam(required = false) String selesai,
                              @RequestParam(required = false) String institusi,
                              @RequestParam(required = false) String ket,
                              Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/drhs/" + personId;
        BlimsMasterItem person = person(personId);
        if (person == null) return "redirect:/qms/p/biodata";
        BlimsMasterItem d = drhs(personId);
        if (!bolehSunting(person, d, auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin mengubah DRHS ini.");
            return back;
        }
        if (d == null) { d = baru(person); this.svc.save(d); }
        if (nz(uraian).isEmpty()) {
            ra.addFlashAttribute("err", "Uraian wajib diisi.");
            return back;
        }
        BlimsMasterItem it;
        if (itemId != null) {
            it = this.svc.master(itemId);
            /* modul dan induk WAJIB diperiksa: blims_master_item dipakai bersama
               16+ modul, dan tanpa ini sebuah id acak bisa menimpa baris modul lain */
            if (it == null || !"QMS_DRHSITEM".equals(it.getModule())
                    || !d.getId().equals(it.getParentId())) {
                ra.addFlashAttribute("err", "Butir riwayat tidak ditemukan.");
                return back;
            }
        } else {
            it = BlimsMasterItem.builder().module("QMS_DRHSITEM").parentId(d.getId())
                    .orderNo(butir(d.getId()).size() + 1).status("Active").build();
        }
        it.setC1(BAGIAN.contains(nz(bagian)) ? nz(bagian) : BAGIAN.get(0));
        it.setName(nz(uraian));
        it.setC2(nz(mulai)); it.setC3(nz(selesai));
        it.setC4(nz(institusi)); it.setC5(nz(ket));
        this.svc.save(it);
        ra.addFlashAttribute("msg", itemId != null ? "Butir riwayat diperbarui."
                : "Butir riwayat ditambahkan.");
        return back;
    }

    @PostMapping({"/qms/drhs/{personId}/butir/{itemId}/delete"})
    public String hapusButir(@PathVariable Long personId, @PathVariable Long itemId,
                             Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/drhs/" + personId;
        BlimsMasterItem person = person(personId);
        if (person == null) return "redirect:/qms/p/biodata";
        BlimsMasterItem d = drhs(personId);
        if (!bolehSunting(person, d, auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin mengubah DRHS ini.");
            return back;
        }
        BlimsMasterItem it = this.svc.master(itemId);
        if (it == null || !"QMS_DRHSITEM".equals(it.getModule())
                || d == null || !d.getId().equals(it.getParentId())) {
            ra.addFlashAttribute("err", "Butir riwayat tidak ditemukan pada DRHS ini.");
            return back;
        }
        this.svc.deleteMaster(itemId);
        ra.addFlashAttribute("msg", "Butir riwayat dihapus.");
        return back;
    }

    /* ================= 4. Update from HRIS ================= */
    @PostMapping({"/qms/drhs/{personId}/hris"})
    public String tarikHris(@PathVariable Long personId, Authentication auth,
                            RedirectAttributes ra) {
        String back = "redirect:/qms/drhs/" + personId;
        BlimsMasterItem person = person(personId);
        if (person == null) return "redirect:/qms/p/biodata";
        BlimsMasterItem d = drhs(personId);
        if (!bolehSunting(person, d, auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin memperbarui DRHS ini.");
            return back;
        }
        if (!this.hris.tersedia()) {
            ra.addFlashAttribute("err", this.hris.keterangan());
            return back;
        }
        HrisPersonelClient.Personel p = this.hris.ambil(nz(person.getCode()));
        if (p == null) {
            ra.addFlashAttribute("err", "Data pekerja dengan nomor "
                    + nz(person.getCode()) + " tidak ditemukan di HRIS.");
            return back;
        }
        if (d == null) d = baru(person);
        /* Tarikan HRIS hanya MENGISI yang masih kosong. Suntingan manual di LIMS
           tidak boleh tertimpa: justru itulah gunanya DRHS bisa diedit di sini
           saat data HRIS belum diperbarui (revisi #42 butir 2). */
        d.setCode(pilih(d.getCode(), p.employeeNo));
        d.setName(pilih(d.getName(), p.nama));
        d.setC1(pilih(d.getC1(), p.tempatTanggalLahir));
        d.setC2(pilih(d.getC2(), p.jenisKelamin));
        d.setC3(pilih(d.getC3(), p.alamat));
        d.setC4(pilih(d.getC4(), p.kontak));
        d.setC5(pilih(d.getC5(), p.jabatan));
        d.setC6(pilih(d.getC6(), p.unitKerja));
        d.setC7(pilih(d.getC7(), p.mulaiBekerja));
        d.setDescription(pilih(d.getDescription(), p.ringkasan));
        /* revisi42-25sep: jejak HRIS kini satu kunci di antara kunci lain pada
           c9, bukan seluruh isi kolom - kalau ditulis utuh seperti dulu, jejak
           pembaruan manual yang ada di sana akan terhapus setiap kali HRIS
           ditarik, dan sebaliknya. */
        Map<String, String> jj = jejak(d);
        jj.put("hris", LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        simpanJejak(d, jj);
        d = this.svc.save(d);

        int baru = 0;
        List<BlimsMasterItem> ada = butir(d.getId());
        for (HrisPersonelClient.Riwayat r : p.riwayat) {
            if (r == null || nz(r.uraian).isEmpty()) continue;
            boolean sudah = false;
            for (BlimsMasterItem it : ada) {
                if (nz(it.getName()).equalsIgnoreCase(nz(r.uraian))
                        && nz(it.getC1()).equalsIgnoreCase(nz(r.bagian))) { sudah = true; break; }
            }
            if (sudah) continue;   /* idempoten: menarik dua kali tidak menggandakan */
            this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_DRHSITEM").parentId(d.getId())
                    .c1(BAGIAN.contains(nz(r.bagian)) ? nz(r.bagian) : BAGIAN.get(0))
                    .name(nz(r.uraian)).c2(nz(r.mulai)).c3(nz(r.selesai))
                    .c4(nz(r.institusi)).c5(nz(r.keterangan))
                    .orderNo(ada.size() + (++baru)).status("Active").build());
        }
        ra.addFlashAttribute("msg", "DRHS diperbarui dari HRIS. " + baru
                + " butir riwayat baru ditambahkan; isian yang sudah Anda sunting "
                + "di LIMS tidak ditimpa.");
        return back;
    }

    /** Nilai lama dipertahankan kalau sudah terisi; HRIS hanya mengisi yang kosong. */
    private static String pilih(String lama, String dariHris) {
        return nz(lama).isEmpty() ? nz(dariHris) : nz(lama);
    }

    /* ================= 5. Hak akses (admin) ================= */
    @PostMapping({"/qms/drhs/{personId}/akses"})
    public String beriAkses(@PathVariable Long personId,
                            @RequestParam String username,
                            @RequestParam(required = false) String catatan,
                            Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/drhs/" + personId;
        if (!isAdmin(auth)) {
            ra.addFlashAttribute("err", "Hanya Administrator yang dapat memberikan akses DRHS.");
            return back;
        }
        BlimsMasterItem person = person(personId);
        if (person == null) return "redirect:/qms/p/biodata";
        BlimsMasterItem d = drhs(personId);
        if (d == null) { d = this.svc.save(baru(person)); }
        String u = nz(username);
        if (u.isEmpty()) {
            ra.addFlashAttribute("err", "Nama pengguna wajib diisi.");
            return back;
        }
        for (BlimsMasterItem a : akses(d.getId())) {
            if (u.equalsIgnoreCase(nz(a.getC1()))) {
                ra.addFlashAttribute("err", "Pengguna " + u + " sudah memiliki akses.");
                return back;
            }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_DRHSAKSES").parentId(d.getId())
                .c1(u).name(nz(catatan)).status("Active").build());
        ra.addFlashAttribute("msg", "Akses DRHS diberikan kepada " + u + ".");
        return back;
    }

    @PostMapping({"/qms/drhs/{personId}/akses/{aksesId}/delete"})
    public String cabutAkses(@PathVariable Long personId, @PathVariable Long aksesId,
                             Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/drhs/" + personId;
        if (!isAdmin(auth)) {
            ra.addFlashAttribute("err", "Hanya Administrator yang dapat mencabut akses DRHS.");
            return back;
        }
        BlimsMasterItem d = drhs(personId);
        BlimsMasterItem a = this.svc.master(aksesId);
        if (a == null || !"QMS_DRHSAKSES".equals(a.getModule())
                || d == null || !d.getId().equals(a.getParentId())) {
            ra.addFlashAttribute("err", "Pemberian akses tidak ditemukan pada DRHS ini.");
            return back;
        }
        this.svc.deleteMaster(aksesId);
        ra.addFlashAttribute("msg", "Akses DRHS dicabut.");
        return back;
    }

    /* ================= 6. Export PDF (lewat cetak peramban) ================= */
    @GetMapping({"/qms/drhs/{personId}/print"})
    public String cetak(@PathVariable Long personId, Model model, Authentication auth,
                        RedirectAttributes ra) {
        BlimsMasterItem person = person(personId);
        if (person == null) return "redirect:/qms/p/biodata";
        BlimsMasterItem d = drhs(personId);
        if (!bolehLihat(person, d, auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin membuka DRHS ini.");
            return "redirect:/qms/p/biodata";
        }
        if (d == null) {
            ra.addFlashAttribute("err", "DRHS personil ini belum diisi.");
            return "redirect:/qms/drhs/" + personId;
        }
        isiModel(model, person, d, auth);
        model.addAttribute("dicetakPada", LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("d MMMM yyyy", new Locale("id", "ID"))));
        return "blims/qms-drhs-print";
    }

    /* ================= 6. Export DRHS ke berkas PDF ================= */

    /**
     * Mengunduh DRHS seorang personel sebagai berkas PDF berformat HRA03.
     *
     * <p>revisi42-25sep. Menggantikan jalur lama yang hanya membuka halaman HTML
     * lalu mengandalkan {@code window.print()}: hasilnya bergantung pada
     * pengaturan cetak tiap peramban, sehingga lembar dua orang bisa berbeda
     * margin dan skalanya. Berkas dibuat di server, jadi seragam antar personel.
     *
     * <p>Izinnya SAMA PERSIS dengan membuka halaman DRHS-nya - {@link #bolehLihat}.
     * Ini penting: berkas PDF memuat seluruh isi DRHS sekaligus, jadi rute ini
     * tidak boleh jadi pintu belakang yang lebih longgar daripada halamannya.
     *
     * <p>Kegagalan penyusunan ditangkap dan dijelaskan, bukan dibiarkan menjadi
     * galat 500: satu baris data yang aneh tidak boleh membuat pengguna melihat
     * layar galat tanpa keterangan.
     */
    @GetMapping({"/qms/drhs/{personId}/pdf"})
    public Object pdf(@PathVariable Long personId, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem person = person(personId);
        if (person == null) {
            return "redirect:/qms/p/biodata";
        }
        BlimsMasterItem d = drhs(personId);
        if (!bolehLihat(person, d, auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin membuka DRHS ini.");
            return "redirect:/qms/p/biodata";
        }
        if (d == null) {
            ra.addFlashAttribute("err", "DRHS personil ini belum diisi.");
            return "redirect:/qms/drhs/" + personId;
        }

        byte[] isi;
        try {
            isi = DrhsPdf.buat(person, d, butir(d.getId()));
        } catch (Exception e) {
            ra.addFlashAttribute("err", "Berkas PDF gagal disusun: " + e.getMessage());
            return "redirect:/qms/drhs/" + personId;
        }

        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_PDF);
        h.setContentLength(isi.length);
        h.set(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + namaBerkas(person, d) + "\"");
        return new ResponseEntity<byte[]>(isi, h, HttpStatus.OK);
    }

    /**
     * Nama berkas unduhan: {@code DRHS-<nama>-<nip>.pdf}.
     *
     * <p>Hanya huruf, angka, titik, dan tanda hubung yang dipertahankan. Nama
     * orang bisa memuat spasi, koma, bahkan garis miring, dan karakter seperti
     * itu di dalam header Content-Disposition membuat sebagian peramban memotong
     * nama berkasnya - atau lebih buruk, menafsirkannya sebagai jalur.
     */
    static String namaBerkas(BlimsMasterItem person, BlimsMasterItem d) {
        String nama = nz(d == null ? null : d.getName());
        if (nama.isEmpty()) {
            nama = nz(person == null ? null : person.getName());
        }
        String nip = nz(d == null ? null : d.getCode());
        if (nip.isEmpty()) {
            nip = nz(person == null ? null : person.getCode());
        }
        String gabung = ("DRHS-" + nama + (nip.isEmpty() ? "" : "-" + nip))
                .replaceAll("[^A-Za-z0-9.\\-]+", "-")
                .replaceAll("-{2,}", "-")
                .replaceAll("^-|-$", "");
        return (gabung.isEmpty() ? "DRHS" : gabung) + ".pdf";
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
}
