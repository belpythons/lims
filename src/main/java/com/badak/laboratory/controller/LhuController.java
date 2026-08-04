/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.model.LhuDetail;
import com.badak.laboratory.model.LhuForm;
import com.badak.laboratory.model.User;
import com.badak.laboratory.service.ItemService;
import com.badak.laboratory.service.LhuService;
import com.badak.laboratory.service.UserService;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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
@RequestMapping(value={"/lhu"})
public class LhuController {
    private final LhuService lhuService;
    private final UserService userService;
    private final ItemService itemService;

    public LhuController(LhuService lhuService, UserService userService, ItemService itemService) {
        this.lhuService = lhuService;
        this.userService = userService;
        this.itemService = itemService;
    }

    @GetMapping
    public String list(Model model, @RequestParam(defaultValue="0") int page) {
        Page<LhuForm> forms = this.lhuService.findAll(PageRequest.of(page, 20));
        model.addAttribute("forms", forms);
        model.addAttribute("pageTitle", "Laporan Hasil Uji (LHU)");
        return "lhu/list";
    }

    @GetMapping(value={"/create"})
    public String createForm(Model model) {
        model.addAttribute("form", new LhuForm());
        model.addAttribute("analysts", this.userService.findAll());
        model.addAttribute("pageTitle", "Buat LHU Baru");
        return "lhu/form";
    }

    @PostMapping(value={"/create"})
    public String saveForm(@ModelAttribute LhuForm form, @RequestParam(required=false) Long analystId, RedirectAttributes ra) {
        try {
            LhuForm saved = this.lhuService.createForm(form, analystId);
            ra.addFlashAttribute("success", "Form LHU " + saved.getFormNumber() + " berhasil dibuat");
            return "redirect:/lhu/" + saved.getId() + "/details";
        }
        catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/lhu/create";
        }
    }

    @GetMapping(value={"/{id}"})
    public String viewForm(@PathVariable Long id, Model model) {
        LhuForm form = this.lhuService.findById(id).orElseThrow(() -> new RuntimeException("Form LHU tidak ditemukan"));
        model.addAttribute("form", form);
        model.addAttribute("pageTitle", "LHU: " + form.getFormNumber());
        return "lhu/view";
    }

    @GetMapping(value={"/{id}/edit"})
    public String editForm(@PathVariable Long id, Model model) {
        LhuForm form = this.lhuService.findById(id).orElseThrow(() -> new RuntimeException("Form LHU tidak ditemukan"));
        if (form.getStatus() != LhuForm.FormStatus.DRAFT && form.getStatus() != LhuForm.FormStatus.REVISED) {
            throw new RuntimeException("Form hanya dapat diedit saat status DRAFT atau REVISED");
        }
        model.addAttribute("form", form);
        model.addAttribute("analysts", this.userService.findAll());
        model.addAttribute("pageTitle", "Edit LHU: " + form.getFormNumber());
        return "lhu/form";
    }

    @PostMapping(value={"/{id}/edit"})
    public String updateForm(@PathVariable Long id, @ModelAttribute LhuForm form, RedirectAttributes ra) {
        try {
            this.lhuService.updateForm(id, form);
            ra.addFlashAttribute("success", "Form LHU berhasil diupdate");
        }
        catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/lhu/" + id;
    }

    @GetMapping(value={"/{id}/details"})
    public String editDetails(@PathVariable Long id, Model model) {
        LhuForm form = this.lhuService.findById(id).orElseThrow(() -> new RuntimeException("Form LHU tidak ditemukan"));
        model.addAttribute("form", form);
        model.addAttribute("pageTitle", "Parameter Uji: " + form.getFormNumber());
        return "lhu/details";
    }

    @PostMapping(value={"/{id}/details"})
    public String saveDetails(@PathVariable Long id, @RequestParam List<String> parameterCode, @RequestParam List<String> parameterName, @RequestParam List<String> testResult, @RequestParam List<String> unit, @RequestParam(required=false) List<String> standardValue, @RequestParam(required=false) List<String> minValue, @RequestParam(required=false) List<String> maxValue, RedirectAttributes ra) {
        try {
            ArrayList<LhuDetail> details = new ArrayList<LhuDetail>();
            for (int i = 0; i < parameterCode.size(); ++i) {
                LhuDetail detail = LhuDetail.builder().parameterCode(parameterCode.get(i)).parameterName(parameterName.get(i)).testResult(testResult.size() > i ? testResult.get(i) : null).unit(unit.size() > i ? unit.get(i) : null).standardValue(standardValue != null && standardValue.size() > i ? standardValue.get(i) : null).minValue(minValue != null && minValue.size() > i && !minValue.get(i).trim().isEmpty() ? new BigDecimal(minValue.get(i)) : null).maxValue(maxValue != null && maxValue.size() > i && !maxValue.get(i).trim().isEmpty() ? new BigDecimal(maxValue.get(i)) : null).sortOrder(i + 1).build();
                details.add(detail);
            }
            this.lhuService.updateDetails(id, details);
            ra.addFlashAttribute("success", "Parameter uji berhasil disimpan");
        }
        catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/lhu/" + id;
    }

    @PostMapping(value={"/{id}/submit"})
    public String submitForReview(@PathVariable Long id, RedirectAttributes ra) {
        try {
            LhuForm form = this.lhuService.submitForReview(id);
            ra.addFlashAttribute("success", "Form LHU " + form.getFormNumber() + " telah disubmit untuk direview");
        }
        catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/lhu/" + id;
    }

    @PostMapping(value={"/{id}/review"})
    public String reviewForm(@PathVariable Long id, @RequestParam boolean approved, @RequestParam(required=false) String notes, Principal principal, RedirectAttributes ra) {
        try {
            User reviewer = this.userService.findByUsername(principal.getName());
            LhuForm form = this.lhuService.reviewForm(id, reviewer.getId(), approved, notes);
            ra.addFlashAttribute("success", "Form LHU " + form.getFormNumber() + (approved ? " telah DISETUJUI" : " perlu direvisi"));
        }
        catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/lhu/" + id;
    }

    @GetMapping(value={"/search"})
    public String search(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate startDate, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate endDate, Model model) {
        if (startDate == null) {
            startDate = LocalDate.now().minusMonths(1L);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }
        List<LhuForm> forms = this.lhuService.findByDateRange(startDate, endDate);
        model.addAttribute("forms", forms);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("pageTitle", "Pencarian LHU");
        return "lhu/list";
    }

    @PostMapping(value={"/delete/{id}"})
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            this.lhuService.deleteForm(id);
            ra.addFlashAttribute("success", "Form LHU berhasil dihapus");
        }
        catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/lhu";
    }
}

