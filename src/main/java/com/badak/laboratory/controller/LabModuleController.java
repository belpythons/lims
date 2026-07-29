/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.config.LabModuleRegistry;
import com.badak.laboratory.config.TestMethodRegistry;
import com.badak.laboratory.model.LabModuleRecord;
import com.badak.laboratory.service.LabModuleService;
import java.security.Principal;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping(value={"/lab/module"})
public class LabModuleController {
    private final LabModuleService service;
    private final LabModuleRegistry registry;
    private final TestMethodRegistry methodRegistry;

    public LabModuleController(LabModuleService service, LabModuleRegistry registry, TestMethodRegistry methodRegistry) {
        this.service = service;
        this.registry = registry;
        this.methodRegistry = methodRegistry;
    }

    @GetMapping(value={"/{slug}"})
    public String list(@PathVariable String slug, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate start, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate end, @RequestParam(required=false) String shift, @RequestParam(required=false) LabModuleRecord.Status status, @RequestParam(required=false) String keyword, @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size, Model model) {
        LabModuleRegistry.ModuleInfo info = this.registry.get(slug);
        if (info == null) {
            model.addAttribute("pageTitle", "Modul tidak ditemukan");
            model.addAttribute("slug", slug);
            return "lab/module_not_found";
        }
        Page<LabModuleRecord> results = this.service.search(slug, start, end, shift, status, keyword, page, size);
        Map<String, Long> statusCounts = Map.of("DRAFT", this.service.countByStatus(slug, LabModuleRecord.Status.DRAFT), "ANALYZED", this.service.countByStatus(slug, LabModuleRecord.Status.ANALYZED), "REVIEWED", this.service.countByStatus(slug, LabModuleRecord.Status.REVIEWED), "APPROVED", this.service.countByStatus(slug, LabModuleRecord.Status.APPROVED), "REPORTED", this.service.countByStatus(slug, LabModuleRecord.Status.REPORTED), "REJECTED", this.service.countByStatus(slug, LabModuleRecord.Status.REJECTED));
        model.addAttribute("module", info);
        model.addAttribute("results", results);
        model.addAttribute("statusCounts", statusCounts);
        model.addAttribute("totalCount", this.service.countBySlug(slug));
        model.addAttribute("filter_start", start);
        model.addAttribute("filter_end", end);
        model.addAttribute("filter_shift", shift);
        model.addAttribute("filter_status", (Object)status);
        model.addAttribute("filter_keyword", keyword);
        model.addAttribute("shifts", LabModuleService.SHIFTS);
        model.addAttribute("statuses", LabModuleRecord.Status.values());
        model.addAttribute("pageTitle", info.label());
        return "lab/module_list";
    }

    @GetMapping(value={"/{slug}/add"})
    public String addForm(@PathVariable String slug, Model model) {
        LabModuleRegistry.ModuleInfo info = this.registry.get(slug);
        if (info == null) {
            return "redirect:/dashboard";
        }
        LabModuleRecord r = new LabModuleRecord();
        r.setModuleSlug(slug);
        r.setShiftDate(LocalDate.now());
        r.setStatus(LabModuleRecord.Status.DRAFT);
        if (!info.defaultUnit().isEmpty()) {
            r.setValueUnit(info.defaultUnit());
        }
        model.addAttribute("module", info);
        model.addAttribute("rec", r);
        this.addRefs(model, slug);
        model.addAttribute("pageTitle", "Tambah Sample \u2014 " + info.label());
        return "lab/module_form";
    }

    @PostMapping(value={"/{slug}/add"})
    public String save(@PathVariable String slug, @ModelAttribute(value="rec") LabModuleRecord rec, @RequestParam(required=false) String action, Principal principal, RedirectAttributes ra) {
        if (!this.registry.exists(slug)) {
            return "redirect:/dashboard";
        }
        try {
            rec.setModuleSlug(slug);
            this.applyMethodReference(slug, rec);
            LabModuleRecord saved = this.service.save(rec, principal != null ? principal.getName() : "system");
            ra.addFlashAttribute("success", "Sample " + saved.getSampleCode() + " tersimpan");
            if ("submit".equals(action)) {
                this.service.submitForReview(saved.getId());
                ra.addFlashAttribute("success", "Sample " + saved.getSampleCode() + " disubmit untuk review");
            }
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", "Gagal simpan: " + e.getMessage());
        }
        return "redirect:/lab/module/" + slug;
    }

    @GetMapping(value={"/{slug}/edit/{id}"})
    public String editForm(@PathVariable String slug, @PathVariable Long id, Model model) {
        LabModuleRegistry.ModuleInfo info = this.registry.get(slug);
        if (info == null) {
            return "redirect:/dashboard";
        }
        LabModuleRecord r = this.service.findById(id).orElseThrow(() -> new RuntimeException("Record tidak ditemukan: id=" + id));
        model.addAttribute("module", info);
        model.addAttribute("rec", r);
        this.addRefs(model, slug);
        model.addAttribute("pageTitle", "Edit \u2014 " + (String)(r.getSampleCode() != null ? r.getSampleCode() : "#" + id));
        return "lab/module_form";
    }

    @PostMapping(value={"/{slug}/edit/{id}"})
    public String update(@PathVariable String slug, @PathVariable Long id, @ModelAttribute(value="rec") LabModuleRecord rec, @RequestParam(required=false) String action, RedirectAttributes ra) {
        if (!this.registry.exists(slug)) {
            return "redirect:/dashboard";
        }
        try {
            rec.setModuleSlug(slug);
            this.applyMethodReference(slug, rec);
            this.service.update(id, rec);
            ra.addFlashAttribute("success", "Sample diupdate");
            if ("submit".equals(action)) {
                this.service.submitForReview(id);
                ra.addFlashAttribute("success", "Sample disubmit untuk review");
            }
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", "Gagal update: " + e.getMessage());
        }
        return "redirect:/lab/module/" + slug;
    }

    @PostMapping(value={"/{slug}/submit/{id}"})
    public String submit(@PathVariable String slug, @PathVariable Long id, RedirectAttributes ra) {
        try {
            this.service.submitForReview(id);
            ra.addFlashAttribute("success", "Sample disubmit untuk review");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/lab/module/" + slug;
    }

    @PostMapping(value={"/{slug}/approve/{id}"})
    public String approve(@PathVariable String slug, @PathVariable Long id, Principal principal, RedirectAttributes ra) {
        try {
            String approver = principal != null ? principal.getName() : "system";
            this.service.approve(id, approver);
            ra.addFlashAttribute("success", "Sample di-APPROVE oleh " + approver);
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/lab/module/" + slug;
    }

    @PostMapping(value={"/{slug}/reject/{id}"})
    public String reject(@PathVariable String slug, @PathVariable Long id, @RequestParam(required=false) String reason, Principal principal, RedirectAttributes ra) {
        try {
            String reviewer = principal != null ? principal.getName() : "system";
            this.service.reject(id, reviewer, reason);
            ra.addFlashAttribute("warning", "Sample di-REJECT");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/lab/module/" + slug;
    }

    @PostMapping(value={"/{slug}/report/{id}"})
    public String markReported(@PathVariable String slug, @PathVariable Long id, RedirectAttributes ra) {
        try {
            this.service.markReported(id);
            ra.addFlashAttribute("success", "Sample di-mark REPORTED");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/lab/module/" + slug;
    }

    @GetMapping(value={"/{slug}/coa/{id}"})
    public String coa(@PathVariable String slug, @PathVariable Long id, Model model) {
        LabModuleRegistry.ModuleInfo info = this.registry.get(slug);
        LabModuleRecord r = this.service.findById(id).orElseThrow(() -> new RuntimeException("Record tidak ditemukan: id=" + id));
        model.addAttribute("module", info);
        model.addAttribute("rec", r);
        model.addAttribute("pageTitle", "Certificate of Analysis \u2014 " + r.getSampleCode());
        return "lab/module_coa";
    }

    @GetMapping(value={"/{slug}/delete/{id}"})
    public String delete(@PathVariable String slug, @PathVariable Long id, RedirectAttributes ra) {
        try {
            this.service.delete(id);
            ra.addFlashAttribute("success", "Record #" + id + " dihapus");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", "Gagal hapus: " + e.getMessage());
        }
        return "redirect:/lab/module/" + slug;
    }

    private void addRefs(Model model, String slug) {
        model.addAttribute("shifts", LabModuleService.SHIFTS);
        model.addAttribute("trains", LabModuleService.TRAINS);
        model.addAttribute("valueUnits", LabModuleService.VALUE_UNITS);
        model.addAttribute("methods", this.methodRegistry.forModule(slug));
    }

    private void applyMethodReference(String slug, LabModuleRecord rec) {
        TestMethodRegistry.TestMethod tm;
        if (rec.getTestMethod() != null && !rec.getTestMethod().isBlank() && (rec.getMethodReference() == null || rec.getMethodReference().isBlank()) && (tm = this.methodRegistry.findByCode(slug, rec.getTestMethod())) != null) {
            rec.setMethodReference(tm.reference());
        }
    }
}

