package com.badak.laboratory.blims;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Layar modul RFID Gate & Movement. Pola mengikuti BlimsInvController:
 * tanpa @RequestMapping di kelas (path penuh di tiap handler), helper shell()
 * untuk atribut bersama, dan canWrite() untuk menjaga semua POST.
 *
 * Seluruh layar di bawah /rfid/** tetap WAJIB LOGIN (SecurityConfig
 * anyRequest().authenticated()); yang dibuka tanpa sesi hanya endpoint
 * hardware /api/gate/** (lihat BlimsRfidGateApiController).
 */
@Controller
public class BlimsRfidController {

    private static final int UKURAN_HALAMAN = 20;

    private final BlimsRfidService svc;

    public BlimsRfidController(BlimsRfidService svc) {
        this.svc = svc;
    }

    private boolean canWrite(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_MANAGER")
                        || a.getAuthority().equals("ROLE_SUPERVISOR")
                        || a.getAuthority().equals("ROLE_REVIEWER"));
    }

    private void shell(Model model, Authentication auth, String active) {
        model.addAttribute("active", active);
        model.addAttribute("canWrite", canWrite(auth));
        model.addAttribute("displayName", auth != null ? auth.getName() : "Pengguna");
    }

    private static int halaman(Integer page) {
        return page != null && page > 0 ? page : 0;
    }

    /* ==================================================================
       dashboard
       ================================================================== */

    @GetMapping({"/rfid", "/rfid/"})
    public String dashboard(Model model, Authentication auth) {
        shell(model, auth, "dashboard");
        model.addAttribute("loanCount", svc.activeCount());
        model.addAttribute("alarmCount", svc.openAlarmCount());
        model.addAttribute("tagCount", svc.tagCount());
        model.addAttribute("eventToday", svc.eventHariIni());
        model.addAttribute("terbaru", svc.gateTerbaru(10));
        return "blims/rfid-dashboard";
    }

    /* ==================================================================
       registry tag
       ================================================================== */

    @GetMapping({"/rfid/tag"})
    public String tagList(@RequestParam(required = false) String q,
                          Model model, Authentication auth) {
        shell(model, auth, "tag");
        model.addAttribute("rows", svc.tags(q));
        model.addAttribute("q", q != null ? q : "");
        model.addAttribute("tipeList", BlimsRfidTag.Tipe.values());
        return "blims/rfid-tag";
    }

    /** Autocomplete objek jangkar untuk formulir penugasan tag (JSON). */
    @GetMapping({"/rfid/tag/cari"})
    @ResponseBody
    public List<Map<String, Object>> cariObjek(@RequestParam String tipe,
                                               @RequestParam(required = false) String q) {
        try {
            return svc.cariObjek(tipe, q);
        } catch (Exception ex) {
            return java.util.Collections.emptyList();
        }
    }

    @PostMapping({"/rfid/tag/save"})
    public String tagSave(@RequestParam String epc,
                          @RequestParam String objectType,
                          @RequestParam Long objectId,
                          @RequestParam(required = false) String note,
                          Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/rfid/tag"; }
        try {
            svc.simpanTag(epc, objectType, objectId, note, auth.getName());
            ra.addFlashAttribute("msg", "Tag " + epc.trim() + " berhasil didaftarkan.");
        } catch (Exception ex) {
            ra.addFlashAttribute("err", ex.getMessage());
        }
        return "redirect:/rfid/tag";
    }

    @PostMapping({"/rfid/tag/{id}/nonaktif"})
    public String tagNonaktif(@PathVariable Long id,
                              Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/rfid/tag"; }
        try {
            svc.nonaktifkanTag(id, auth.getName());
            ra.addFlashAttribute("msg", "Tag dinonaktifkan.");
        } catch (Exception ex) {
            ra.addFlashAttribute("err", ex.getMessage());
        }
        return "redirect:/rfid/tag";
    }

    /* ==================================================================
       movement (keluar/masuk)
       ================================================================== */

    @GetMapping({"/rfid/movement"})
    public String movement(@RequestParam(required = false) Integer page,
                           Model model, Authentication auth) {
        shell(model, auth, "movement");
        int p = halaman(page);
        long total = svc.riwayatCount();
        model.addAttribute("aktif", svc.loansAktif());
        model.addAttribute("riwayat", svc.riwayat(p, UKURAN_HALAMAN));
        model.addAttribute("page", p);
        model.addAttribute("pages", (int) ((total + UKURAN_HALAMAN - 1) / UKURAN_HALAMAN));
        return "blims/rfid-movement";
    }

    @GetMapping({"/rfid/movement/checkout"})
    public String checkoutForm(@RequestParam(required = false) Long tagId,
                               @RequestParam(required = false) String q,
                               Model model, Authentication auth) {
        shell(model, auth, "movement");
        model.addAttribute("tags", svc.tagAktif(q));
        model.addAttribute("selectedTagId", tagId);
        model.addAttribute("q", q != null ? q : "");
        return "blims/rfid-checkout";
    }

    @PostMapping({"/rfid/movement/checkout"})
    public String checkoutSave(@RequestParam Long tagId,
                               @RequestParam String holderName,
                               @RequestParam(required = false) String holderBadge,
                               @RequestParam(required = false) String purpose,
                               @RequestParam(required = false) String expectedReturn,
                               @RequestParam(required = false) String notes,
                               Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/rfid/movement"; }
        try {
            LocalDate estimasi = (expectedReturn == null || expectedReturn.trim().isEmpty())
                    ? null : LocalDate.parse(expectedReturn.trim());
            svc.checkOut(tagId, holderName, holderBadge, purpose, estimasi, notes, auth.getName());
            ra.addFlashAttribute("msg", "Check-out tercatat.");
        } catch (Exception ex) {
            ra.addFlashAttribute("err", ex.getMessage());
            return "redirect:/rfid/movement/checkout?tagId=" + tagId;
        }
        return "redirect:/rfid/movement";
    }

    @PostMapping({"/rfid/movement/{id}/checkin"})
    public String checkin(@PathVariable Long id,
                          Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/rfid/movement"; }
        try {
            svc.checkIn(id, auth.getName());
            ra.addFlashAttribute("msg", "Barang tercatat kembali.");
        } catch (Exception ex) {
            ra.addFlashAttribute("err", ex.getMessage());
        }
        return "redirect:/rfid/movement";
    }

    /* ==================================================================
       alarm gerbang
       ================================================================== */

    @GetMapping({"/rfid/alarm"})
    public String alarm(@RequestParam(required = false) Integer page,
                        Model model, Authentication auth) {
        shell(model, auth, "alarm");
        int p = halaman(page);
        long total = svc.gateLogCount();
        model.addAttribute("open", svc.openAlarms());
        model.addAttribute("log", svc.gateLog(p, UKURAN_HALAMAN));
        model.addAttribute("page", p);
        model.addAttribute("pages", (int) ((total + UKURAN_HALAMAN - 1) / UKURAN_HALAMAN));
        return "blims/rfid-alarm";
    }

    /**
     * Dipoll browser tiap beberapa detik oleh static/js/rfid-siren.js untuk
     * membunyikan sirene selama ada alarm terbuka (gerbang-stockout-29sep).
     * Hanya baca; wajib login seperti seluruh /rfid/**.
     */
    @GetMapping({"/rfid/alarm/status"})
    @ResponseBody
    public Map<String, Object> alarmStatus() {
        return svc.statusAlarm();
    }

    /**
     * Uji gerbang tanpa perangkat reader: petugas mengetik EPC lalu sistem
     * memperlakukannya persis seperti pembacaan reader (arah KELUAR).
     * Kejadian tercatat dengan reader "SIMULASI" supaya terbedakan di log.
     */
    @PostMapping({"/rfid/simulasi"})
    public String simulasi(@RequestParam String epc,
                           @RequestParam(required = false, defaultValue = "EXIT") String arah,
                           Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/rfid"; }
        try {
            BlimsRfidGateEvent.Arah a = "ENTRY".equalsIgnoreCase(arah)
                    ? BlimsRfidGateEvent.Arah.ENTRY : BlimsRfidGateEvent.Arah.EXIT;
            BlimsRfidGateEvent e = svc.scan(epc, a, "SIMULASI");
            if (e.isAlarm()) {
                ra.addFlashAttribute("err", "ALARM: " + e.getResult().getLabel()
                        + (e.getObjectLabel() != null ? " - " + e.getObjectLabel() : " - EPC " + e.getEpc()));
            } else {
                ra.addFlashAttribute("msg", "Gerbang: " + e.getResult().getLabel()
                        + (e.getObjectLabel() != null ? " - " + e.getObjectLabel() : ""));
            }
        } catch (Exception ex) {
            ra.addFlashAttribute("err", ex.getMessage());
        }
        return "redirect:/rfid";
    }

    @PostMapping({"/rfid/alarm/{id}/ack"})
    public String ack(@PathVariable Long id,
                      @RequestParam(required = false) String note,
                      Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/rfid/alarm"; }
        try {
            svc.acknowledge(id, auth.getName(), note);
            ra.addFlashAttribute("msg", "Alarm ditandai selesai.");
        } catch (Exception ex) {
            ra.addFlashAttribute("err", ex.getMessage());
        }
        return "redirect:/rfid/alarm";
    }
}
